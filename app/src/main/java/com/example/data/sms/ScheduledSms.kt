package com.example.data.sms

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID
import java.util.concurrent.TimeUnit

@Serializable
data class ScheduledSms(
    val id: String,
    val recipient: String,
    val body: String,
    val sendAt: Long,
    val subscriptionId: Int? = null,
    val status: ScheduledSmsStatus = ScheduledSmsStatus.PENDING
)

@Serializable
enum class ScheduledSmsStatus {
    PENDING, SUBMITTING, FAILED
}

object SmsSchedule {
    private const val STORE = "scheduled_sms"
    internal const val SEND = "com.example.quietbox.SEND_SCHEDULED_SMS"
    internal const val ID = "sms_id"

    private val submitting = mutableSetOf<String>()

    fun observe(context: Context) = callbackFlow {
        val store = prefs(context)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> trySend(list(context)) }
        store.registerOnSharedPreferenceChangeListener(listener)
        trySend(list(context))
        awaitClose { store.unregisterOnSharedPreferenceChangeListener(listener) }
    }.flowOn(Dispatchers.IO)

    private fun prefs(context: Context) = context.getSharedPreferences(STORE, Context.MODE_PRIVATE)
    private fun decode(value: Any?): ScheduledSms? = (value as? String)?.let {
        runCatching { Json.decodeFromString<ScheduledSms>(it) }.getOrNull()
    }

    fun list(context: Context): List<ScheduledSms> =
        prefs(context).all.values.mapNotNull(::decode).sortedBy { it.sendAt }

    fun exactAvailable(context: Context): Boolean =
        Build.VERSION.SDK_INT < 31 || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    @Synchronized
    fun schedule(context: Context, recipient: String, body: String, whenMillis: Long, subscriptionId: Int? = null): String {
        check(DeviceSms.isDefault(context)) { "Set QuietBox as your default SMS app first." }
        require(DeviceSms.canSendTo(recipient) && body.isNotBlank()) { "Enter a phone number and a message." }
        require(whenMillis > System.currentTimeMillis()) { "Choose a time in the future." }
        val sms = ScheduledSms(UUID.randomUUID().toString(), recipient, body, whenMillis, subscriptionId)
        save(context, sms)
        try {
            arm(context, sms)
        } catch (error: RuntimeException) {
            remove(context, sms.id)
            throw error
        }
        return sms.id
    }

    private fun alarmIntent(context: Context, id: String): PendingIntent =
        PendingIntent.getBroadcast(
            context, 0,
            Intent(context, ScheduledSmsReceiver::class.java)
                .setAction(SEND).setData(Uri.parse("quietbox-scheduled://sms/$id")),
            PendingIntent.FLAG_IMMUTABLE
        )

    private fun arm(context: Context, sms: ScheduledSms) {
        val delay = (sms.sendAt - System.currentTimeMillis()).coerceAtLeast(0)
        val request = OneTimeWorkRequestBuilder<ScheduledSmsWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(ID to sms.id))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(STORE + sms.id, ExistingWorkPolicy.KEEP, request)
        if (exactAvailable(context)) {
            try {
                context.getSystemService(AlarmManager::class.java)
                    .setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, sms.sendAt, alarmIntent(context, sms.id))
            } catch (_: SecurityException) {
                // A just-revoked alarm permission leaves the durable worker in place.
            }
        }
    }

    private fun save(context: Context, sms: ScheduledSms) {
        check(prefs(context).edit().putString(sms.id, Json.encodeToString(sms)).commit()) {
            "Could not save the scheduled message."
        }
    }

    private fun remove(context: Context, id: String) {
        check(prefs(context).edit().remove(id).commit()) { "Could not remove the scheduled message." }
    }

    @Synchronized
    fun cancel(context: Context, id: String) {
        if (decode(prefs(context).getString(id, null))?.status == ScheduledSmsStatus.SUBMITTING) return
        remove(context, id)
        context.getSystemService(AlarmManager::class.java).cancel(alarmIntent(context, id))
        WorkManager.getInstance(context).cancelUniqueWork(STORE + id)
    }

    @Synchronized
    internal fun restore(context: Context) {
        list(context).forEach { sms ->
            when {
                sms.status == ScheduledSmsStatus.PENDING -> arm(context, sms)
                sms.status == ScheduledSmsStatus.SUBMITTING && sms.id !in submitting ->
                    save(context, sms.copy(status = ScheduledSmsStatus.FAILED))
            }
        }
    }

    @Synchronized
    private fun claim(context: Context, id: String): ScheduledSms? {
        val sms = decode(prefs(context).getString(id, null)) ?: return null
        if (sms.status != ScheduledSmsStatus.PENDING || sms.sendAt > System.currentTimeMillis()) return null
        save(context, sms.copy(status = ScheduledSmsStatus.SUBMITTING))
        submitting.add(id)
        return sms
    }

    private fun isPendingInFuture(context: Context, id: String): Boolean {
        val sms = decode(prefs(context).getString(id, null)) ?: return false
        return sms.status == ScheduledSmsStatus.PENDING && sms.sendAt > System.currentTimeMillis()
    }

    internal suspend fun dispatch(context: Context, id: String): Boolean {
        val sms = claim(context, id) ?: return !isPendingInFuture(context, id)
        try {
            try {
                DeviceSms.send(context, sms.recipient, sms.body, subscriptionId = sms.subscriptionId)
            } catch (_: RuntimeException) {
                save(context, sms.copy(status = ScheduledSmsStatus.FAILED))
                return true
            }
            remove(context, id)
            return true
        } finally {
            synchronized(this) { submitting.remove(id) }
        }
    }
}

class ScheduledSmsWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getString(SmsSchedule.ID) ?: return Result.failure()
        return if (SmsSchedule.dispatch(applicationContext, id)) Result.success() else Result.retry()
    }
}

class ScheduledSmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    SmsSchedule.SEND -> intent.data?.lastPathSegment?.let { SmsSchedule.dispatch(context, it) }
                    Intent.ACTION_BOOT_COMPLETED -> SmsSchedule.restore(context)
                    AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> SmsSchedule.restore(context)
                }
            } finally {
                result.finish()
            }
        }
    }
}
