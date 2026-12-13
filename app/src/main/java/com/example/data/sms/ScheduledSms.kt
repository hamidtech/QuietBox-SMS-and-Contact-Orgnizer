package com.example.data.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.app.KeyguardManager
import com.example.R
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
    val status: ScheduledSmsStatus = ScheduledSmsStatus.PENDING,
    val revision: Long = 0,
    val attemptId: Long? = null,
    val attemptDate: Long? = null
)

@Serializable
enum class ScheduledSmsStatus {
    PENDING, SUBMITTING, FAILED, OVERDUE, UNKNOWN, REVIEW
}

object SmsSchedule {
    private const val STORE = "scheduled_sms"
    internal const val ID = "sms_id"
    internal const val EXPECTED_TIME = "scheduled_time"
    internal const val REVISION = "schedule_revision"
    internal const val CHECK_SUBMISSION = "check_submission"
    internal const val SEND_NOW = "com.example.quietbox.SCHEDULE_SEND_NOW"
    internal const val DELETE_OVERDUE = "com.example.quietbox.SCHEDULE_DELETE_OVERDUE"

    // Provisional conservative tolerance for ordinary WorkManager latency.
    // Product approval of the release tolerance remains an explicit gate.
    internal const val DISPATCH_TOLERANCE_MILLIS = 120_000L

    internal fun missedDeadline(sendAt: Long, now: Long): Boolean =
        now >= sendAt && now - sendAt > DISPATCH_TOLERANCE_MILLIS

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
    internal fun restoreForReview(context: Context, schedules: List<ScheduledSms>) {
        val store = prefs(context)
        val edit = store.edit()
        for (schedule in schedules) {
            if (store.contains(schedule.id)) continue
            val review = schedule.copy(status = ScheduledSmsStatus.REVIEW, subscriptionId = null,
                revision = 0, attemptId = null, attemptDate = null)
            edit.putString(review.id, Json.encodeToString(review))
        }
        check(edit.commit()) { "Could not restore schedules for review." }
    }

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
            .setInputData(workDataOf(ID to sms.id, EXPECTED_TIME to sms.sendAt, REVISION to sms.revision))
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
    fun cancel(context: Context, id: String, expectedTime: Long? = null, overdueOnly: Boolean = false,
        revision: Long? = null): Boolean {
        val sms = decode(prefs(context).getString(id, null)) ?: return false
        if ((expectedTime != null && sms.sendAt != expectedTime) ||
            (revision != null && sms.revision != revision) ||
            sms.status == ScheduledSmsStatus.SUBMITTING ||
            (overdueOnly && sms.status != ScheduledSmsStatus.OVERDUE)) return false
        remove(context, id)
        WorkManager.getInstance(context).cancelUniqueWork(STORE + id)
        LocalNotificationHelper(context).clearOverdueSms(id)
        return true
    }

    @Synchronized
    fun edit(context: Context, item: ScheduledSms, body: String, sendAt: Long, reviewLine: Int? = null) {
        check(DeviceSms.isDefault(context)) { "Set QuietBox as your default SMS app first." }
        val id = item.id
        val original = checkNotNull(decode(prefs(context).getString(id, null))) { "Scheduled SMS no longer exists." }
        check(original.revision == item.revision && original.sendAt == item.sendAt &&
            original.status in setOf(ScheduledSmsStatus.PENDING, ScheduledSmsStatus.OVERDUE, ScheduledSmsStatus.REVIEW)) {
            "The scheduled SMS has changed. Open it again."
        }
        require(body.isNotBlank() && sendAt > System.currentTimeMillis()) { "Enter a message and future time." }
        val line = if (original.status == ScheduledSmsStatus.REVIEW) {
            require(reviewLine != null && DeviceSms.activeLines(context).any { it.id == reviewLine }) {
                context.getString(R.string.audit_schedule_choose_active_sim)
            }
            reviewLine
        } else original.subscriptionId
        val next = original.copy(sendAt = sendAt, body = body, subscriptionId = line,
            status = ScheduledSmsStatus.PENDING, revision = original.revision + 1)
        save(context, next)
        try {
            arm(context, next, replace = true)
        } catch (error: RuntimeException) {
            save(context, original)
            throw error
        }
        LocalNotificationHelper(context).clearOverdueSms(id)
    }

    private fun checkSubmissionLater(context: Context, sms: ScheduledSms) {
        val date = checkNotNull(sms.attemptDate)
        val delay = (date + DeviceSmsMessage.SEND_CONFIRMATION_TIMEOUT_MILLIS - System.currentTimeMillis()).coerceAtLeast(0)
        val request = OneTimeWorkRequestBuilder<ScheduledSmsWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(ID to sms.id, REVISION to sms.revision, CHECK_SUBMISSION to true))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("$STORE-check-${sms.id}", ExistingWorkPolicy.KEEP, request)
    }

    @Synchronized
    internal fun reconcileAttempt(context: Context, id: String, revision: Long) {
        val sms = decode(prefs(context).getString(id, null)) ?: return
        if (sms.revision != revision || sms.status !in setOf(ScheduledSmsStatus.SUBMITTING, ScheduledSmsStatus.UNKNOWN)) return
        val attempt = sms.attemptId
        val date = sms.attemptDate
        if (attempt == null || date == null) {
            if (sms.id !in submitting) save(context, sms.copy(status = ScheduledSmsStatus.UNKNOWN))
            return
        }
        if (!DeviceSms.canRead(context)) return
        val type = context.contentResolver.query(DeviceSms.uri(attempt), arrayOf(android.provider.Telephony.Sms.TYPE),
            "${android.provider.Telephony.Sms.DATE} = ?", arrayOf(date.toString()), null)
            ?.use { if (it.moveToFirst()) it.getInt(0) else null }
        when (type) {
            android.provider.Telephony.Sms.MESSAGE_TYPE_SENT -> remove(context, id)
            android.provider.Telephony.Sms.MESSAGE_TYPE_FAILED -> {
                save(context, sms.copy(status = ScheduledSmsStatus.FAILED))
                LocalNotificationHelper(context).showSmsNotice("Scheduled SMS needs attention",
                    "Open QuietBox to check the scheduled message.")
            }
            else -> if (sms.status == ScheduledSmsStatus.SUBMITTING &&
                System.currentTimeMillis() - date >= DeviceSmsMessage.SEND_CONFIRMATION_TIMEOUT_MILLIS) {
                save(context, sms.copy(status = ScheduledSmsStatus.UNKNOWN))
            }
        }
    }

    internal fun reconcileProviderResult(context: Context, attemptId: Long?, date: Long?) {
        if (attemptId == null || date == null) return
        list(context).filter { it.attemptId == attemptId && it.attemptDate == date }
            .forEach { reconcileAttempt(context, it.id, it.revision) }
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
                    missedDeadline(sms.sendAt, System.currentTimeMillis()) -> markOverdue(context, sms)
                sms.status == ScheduledSmsStatus.PENDING -> arm(context, sms)
                sms.status in setOf(ScheduledSmsStatus.SUBMITTING, ScheduledSmsStatus.UNKNOWN) -> {
                    reconcileAttempt(context, sms.id, sms.revision)
                    if (sms.status == ScheduledSmsStatus.SUBMITTING && sms.attemptDate != null) {
                        checkSubmissionLater(context, sms)
                    }
                }
                // No repeated alert on every app launch. Boot restoration can recreate the notice.
                sms.status == ScheduledSmsStatus.OVERDUE && afterBoot ->
                    LocalNotificationHelper(context).showOverdueSms(sms)
            }
        }
    }

    @Synchronized
    private fun claim(context: Context, id: String, expectedTime: Long?, revision: Long, manual: Boolean,
        overdueOnly: Boolean): ScheduledSms? {
        val sms = decode(prefs(context).getString(id, null)) ?: return null
        if (sms.revision != revision || (expectedTime != null && sms.sendAt != expectedTime)) return null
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

    private fun isPendingInFuture(context: Context, id: String, expectedTime: Long?, revision: Long): Boolean {
        val sms = decode(prefs(context).getString(id, null)) ?: return false
        return sms.revision == revision && (expectedTime == null || sms.sendAt == expectedTime) &&
            sms.status == ScheduledSmsStatus.PENDING && sms.sendAt > System.currentTimeMillis()
    }

    internal suspend fun dispatch(context: Context, id: String, expectedTime: Long? = null, revision: Long = 0,
        manual: Boolean = false, overdueOnly: Boolean = false): Boolean {
        val sms = claim(context, id, expectedTime, revision, manual, overdueOnly)
            ?: return !manual && !isPendingInFuture(context, id, expectedTime, revision)
        var attempt: ScheduledSms? = null
        try {
            LocalNotificationHelper(context).clearOverdueSms(id)
            DeviceSms.send(context, sms.recipient, sms.body, subscriptionId = sms.subscriptionId,
                onPrepared = { row, date ->
                    val prepared = sms.copy(status = ScheduledSmsStatus.SUBMITTING, attemptId = row, attemptDate = date)
                    save(context, prepared)
                    attempt = prepared
                    checkSubmissionLater(context, prepared)
                })
            reconcileAttempt(context, id, revision)
            return true
        } catch (error: RuntimeException) {
            synchronized(this) {
                if (attempt == null) {
                    save(context, sms.copy(status = ScheduledSmsStatus.FAILED))
                } else {
                    reconcileAttempt(context, id, revision)
                }
            }
            if (error is CancellationException) throw error
            LocalNotificationHelper(context).showSmsNotice("Scheduled SMS needs attention",
                "Open QuietBox to check the scheduled message.")
            return true
        } finally {
            synchronized(this) { submitting.remove(id) }
        }
    }

    suspend fun sendNow(context: Context, id: String, expectedTime: Long, revision: Long = 0,
        overdueOnly: Boolean = false): Boolean =
        dispatch(context, id, expectedTime, revision, manual = true, overdueOnly = overdueOnly)

}

class ScheduledSmsWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getString(SmsSchedule.ID) ?: return Result.failure()
        val expected = inputData.getLong(SmsSchedule.EXPECTED_TIME, -1L).takeIf { it >= 0 }
        val revision = inputData.getLong(SmsSchedule.REVISION, 0)
        if (inputData.getBoolean(SmsSchedule.CHECK_SUBMISSION, false)) {
            SmsSchedule.reconcileAttempt(applicationContext, id, revision)
            return Result.success()
        }
        return if (SmsSchedule.dispatch(applicationContext, id, expected, revision)) Result.success() else Result.retry()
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
                    if (!DeviceSms.isDefault(app) || com.example.ui.components.requiresQuietBoxAuthentication(app)) return@launch
                    val id = intent.data?.lastPathSegment ?: return@launch
                    val time = intent.data?.getQueryParameter("time")?.toLongOrNull() ?: return@launch
                    val revision = intent.data?.getQueryParameter("revision")?.toLongOrNull() ?: 0
                    if (intent.action == SmsSchedule.SEND_NOW) SmsSchedule.sendNow(app, id, time, revision, overdueOnly = true)
                    else SmsSchedule.cancel(app, id, time, overdueOnly = true, revision = revision)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: RuntimeException) {
                if (DeviceSms.isDefault(context)) LocalNotificationHelper(context).showSmsNotice(
                    "Scheduled SMS needs attention", "Open QuietBox to check your scheduled messages.")
            } finally {
                result.finish()
            }
        }
    }
}
