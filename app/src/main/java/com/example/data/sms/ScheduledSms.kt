package com.example.data.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.app.KeyguardManager
import com.example.util.LocalNotificationHelper
import kotlinx.coroutines.CancellationException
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
    PENDING, SUBMITTING, FAILED, OVERDUE
}

object SmsSchedule {
    private const val STORE = "scheduled_sms"
    internal const val ID = "sms_id"
    internal const val EXPECTED_TIME = "scheduled_time"
    internal const val SEND_NOW = "com.example.quietbox.SCHEDULE_SEND_NOW"
    internal const val DELETE_OVERDUE = "com.example.quietbox.SCHEDULE_DELETE_OVERDUE"

    // Provisional conservative tolerance for ordinary WorkManager latency.
    // Product approval of the release tolerance remains an explicit gate.
    internal const val DISPATCH_TOLERANCE_MILLIS = 120_000L

    internal fun missedDeadline(sendAt: Long, now: Long, afterBoot: Boolean = false): Boolean =
        now >= sendAt && (afterBoot || now - sendAt > DISPATCH_TOLERANCE_MILLIS)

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

    private fun arm(context: Context, sms: ScheduledSms, replace: Boolean = false) {
        val delay = (sms.sendAt - System.currentTimeMillis()).coerceAtLeast(0)
        val request = OneTimeWorkRequestBuilder<ScheduledSmsWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(ID to sms.id, EXPECTED_TIME to sms.sendAt))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(STORE + sms.id,
            if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP, request)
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
    fun cancel(context: Context, id: String, expectedTime: Long? = null, overdueOnly: Boolean = false) {
        val sms = decode(prefs(context).getString(id, null)) ?: return
        if (expectedTime != null && sms.sendAt != expectedTime) return
        if (sms.status == ScheduledSmsStatus.SUBMITTING ||
            (overdueOnly && sms.status != ScheduledSmsStatus.OVERDUE)) return
        remove(context, id)
        WorkManager.getInstance(context).cancelUniqueWork(STORE + id)
        LocalNotificationHelper(context).clearOverdueSms(id)
    }

    @Synchronized
    fun edit(context: Context, id: String, expectedTime: Long, body: String, sendAt: Long) {
        check(DeviceSms.isDefault(context)) { "Set QuietBox as your default SMS app first." }
        val original = checkNotNull(decode(prefs(context).getString(id, null))) { "Scheduled SMS no longer exists." }
        check(original.sendAt == expectedTime &&
            original.status in setOf(ScheduledSmsStatus.PENDING, ScheduledSmsStatus.OVERDUE)) {
            "The scheduled SMS has changed. Open it again."
        }
        require(body.isNotBlank() && sendAt > System.currentTimeMillis()) { "Enter a message and future time." }
        // A new work identity also invalidates actions on the previous overdue notification.
        val next = original.copy(sendAt = sendAt, body = body, status = ScheduledSmsStatus.PENDING)
        save(context, next)
        try {
            arm(context, next, replace = true)
        } catch (error: RuntimeException) {
            save(context, original)
            throw error
        }
        LocalNotificationHelper(context).clearOverdueSms(id)
    }

    private fun markOverdue(context: Context, sms: ScheduledSms) {
        val overdue = sms.copy(status = ScheduledSmsStatus.OVERDUE)
        save(context, overdue)
        LocalNotificationHelper(context).showOverdueSms(overdue)
    }

    @Synchronized
    internal fun restore(context: Context, afterBoot: Boolean = false) {
        list(context).forEach { sms ->
            when {
                sms.status == ScheduledSmsStatus.PENDING &&
                    missedDeadline(sms.sendAt, System.currentTimeMillis(), afterBoot) -> markOverdue(context, sms)
                sms.status == ScheduledSmsStatus.PENDING -> arm(context, sms)
                sms.status == ScheduledSmsStatus.SUBMITTING && sms.id !in submitting ->
                    save(context, sms.copy(status = ScheduledSmsStatus.FAILED))
                // No repeated alert on every app launch. Boot restoration can recreate the notice.
                sms.status == ScheduledSmsStatus.OVERDUE && afterBoot ->
                    LocalNotificationHelper(context).showOverdueSms(sms)
            }
        }
    }

    @Synchronized
    private fun claim(context: Context, id: String, expectedTime: Long?, manual: Boolean,
        overdueOnly: Boolean): ScheduledSms? {
        val sms = decode(prefs(context).getString(id, null)) ?: return null
        if (expectedTime != null && sms.sendAt != expectedTime) return null
        if (overdueOnly && sms.status != ScheduledSmsStatus.OVERDUE) return null
        if (sms.status != ScheduledSmsStatus.PENDING && !(manual && sms.status == ScheduledSmsStatus.OVERDUE)) return null
        if (!manual) {
            val now = System.currentTimeMillis()
            if (sms.sendAt > now) return null
            if (missedDeadline(sms.sendAt, now)) {
                markOverdue(context, sms)
                return null
            }
        }
        save(context, sms.copy(status = ScheduledSmsStatus.SUBMITTING))
        submitting.add(id)
        return sms
    }

    private fun isPendingInFuture(context: Context, id: String, expectedTime: Long?): Boolean {
        val sms = decode(prefs(context).getString(id, null)) ?: return false
        return (expectedTime == null || sms.sendAt == expectedTime) &&
            sms.status == ScheduledSmsStatus.PENDING && sms.sendAt > System.currentTimeMillis()
    }

    internal suspend fun dispatch(context: Context, id: String, expectedTime: Long? = null,
        manual: Boolean = false, overdueOnly: Boolean = false): Boolean {
        val sms = claim(context, id, expectedTime, manual, overdueOnly)
            ?: return !isPendingInFuture(context, id, expectedTime)
        try {
            LocalNotificationHelper(context).clearOverdueSms(id)
            try {
                DeviceSms.send(context, sms.recipient, sms.body, subscriptionId = sms.subscriptionId)
            } catch (error: CancellationException) {
                // A submission might have occurred. Never let a worker retry this message automatically.
                save(context, sms.copy(status = ScheduledSmsStatus.FAILED))
                throw error
            } catch (_: RuntimeException) {
                save(context, sms.copy(status = ScheduledSmsStatus.FAILED))
                LocalNotificationHelper(context).showSmsNotice("Scheduled SMS needs attention",
                    "Open QuietBox to check the scheduled message.")
                return true
            }
            remove(context, id)
            return true
        } finally {
            synchronized(this) { submitting.remove(id) }
        }
    }

    suspend fun sendNow(context: Context, id: String, expectedTime: Long, overdueOnly: Boolean = false): Boolean =
        dispatch(context, id, expectedTime, manual = true, overdueOnly = overdueOnly)
}

class ScheduledSmsWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getString(SmsSchedule.ID) ?: return Result.failure()
        val expected = inputData.getLong(SmsSchedule.EXPECTED_TIME, -1L).takeIf { it >= 0 }
        return if (SmsSchedule.dispatch(applicationContext, id, expected)) Result.success() else Result.retry()
    }
}

class ScheduledSmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext
                if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
                    SmsSchedule.restore(app, afterBoot = true)
                } else if (intent.action in setOf(SmsSchedule.SEND_NOW, SmsSchedule.DELETE_OVERDUE)) {
                    if (app.getSystemService(KeyguardManager::class.java).isDeviceLocked) return@launch
                    if (!DeviceSms.isDefault(app)) return@launch
                    val id = intent.data?.lastPathSegment ?: return@launch
                    val time = intent.data?.getQueryParameter("time")?.toLongOrNull() ?: return@launch
                    if (intent.action == SmsSchedule.SEND_NOW) SmsSchedule.sendNow(app, id, time, overdueOnly = true)
                    else SmsSchedule.cancel(app, id, time, overdueOnly = true)
                }
            } finally {
                result.finish()
            }
        }
    }
}
