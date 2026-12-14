package com.example.data.sms

import android.content.Context
import android.content.SharedPreferences
import androidx.room.withTransaction
import com.example.data.privacy.MovedConversations
import com.example.data.privacy.numberKeys
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.InboxMessageEntity
import com.example.data.local.QuietBoxDatabase
import com.example.data.local.QuietBoxRepository
import com.example.data.local.UserPreferencesRepository
import com.example.domain.MessagePriority
import com.example.domain.PersianSpamModel
import com.example.util.LocalNotificationHelper
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class WeeklySpamReview(context: Context) {
    private val app = context.applicationContext
    private val store = app.getSharedPreferences(WORK_NAME, Context.MODE_PRIVATE)
    private val database = QuietBoxDatabase.getInstance(app)
    private val dao = database.quietBoxDao()
    private val prefs = UserPreferencesRepository(app)
    private val notifications = LocalNotificationHelper(app)
    private val repo = QuietBoxRepository(dao, prefs, notifications, app)

    data class Candidate(val message: InboxMessageEntity, val skipped: Boolean)
    data class State(val enabled: Boolean, val candidates: List<Candidate> = emptyList()) {
        val newCount: Int get() = candidates.count { !it.skipped }
    }

    private val moved = MovedConversations(app)

    private fun snapshot() = Snapshot(enabled(), keys(PENDING), keys(SKIPPED))
    private fun enabled() = store.getBoolean(ENABLED, true)
    private fun keys(name: String): Set<String> = store.getStringSet(name, emptySet()).orEmpty().toSet()
    private data class Snapshot(val enabled: Boolean, val pending: Set<String>, val skipped: Set<String>)

    private val preferenceState = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> trySend(snapshot()) }
        store.registerOnSharedPreferenceChangeListener(listener)
        trySend(snapshot())
        awaitClose { store.unregisterOnSharedPreferenceChangeListener(listener) }
    }.distinctUntilChanged()

    val state = combine(preferenceState, dao.observeActiveMessages(), moved.changes) { s, messages, movedContacts ->
        val hidden = movedContacts.numberKeys()
        State(s.enabled, messages.mapNotNull { message ->
            if (DeviceSms.numberKey(message.senderHandle) in hidden) return@mapNotNull null
            val key = message.weeklyKey() ?: return@mapNotNull null
            when {
                key in s.pending && message.isEligible() -> Candidate(message, false)
                key in s.skipped && message.isEligible() -> Candidate(message, true)
                else -> null
            }
        })
    }

    fun schedule() {
        val manager = WorkManager.getInstance(app)
        if (enabled()) {
            manager.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<WeeklySpamReviewWorker>(7, TimeUnit.DAYS).build())
        } else manager.cancelUniqueWork(WORK_NAME)
    }

    fun setEnabled(enabled: Boolean) {
        store.edit().putBoolean(ENABLED, enabled).apply()
        schedule()
    }

    suspend fun scan(until: Long = System.currentTimeMillis()): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!enabled()) return@withLock true
            if (!DeviceSms.canRead(app)) return@withLock false
            val since = store.getLong(LAST_SCAN, initialSince(until))
            if (since >= until) return@withLock true
            val skipped = keys(SKIPPED)
            val pending = keys(PENDING)
            val hidden = moved.contacts().numberKeys()
            val candidates = dao.weeklySpamScan(since, until, PersianSpamModel.FLAG_REASON).asSequence()
                .filter { DeviceSms.numberKey(it.senderHandle) !in hidden && it.isEligible() && it.weeklyKey() !in skipped && it.weeklyKey() !in pending }
            val found = repo.weeklySpamSuggestions(candidates).mapNotNull { it.weeklyKey() }
            if (!enabled() || !DeviceSms.canRead(app)) return@withLock false
            store.edit().putStringSet(PENDING, (pending + found))
                .putLong(LAST_SCAN, until).commit()
        }
    }

    enum class Action { KEEP, SPAM, CATEGORIZE, SKIP }

    suspend fun apply(selected: List<Candidate>, action: Action, category: String?): Int = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!DeviceSms.canRead(app)) return@withLock 0
            if (action == Action.CATEGORIZE && prefs.categoriesFlow.first().none { it.id == category }) return@withLock 0
            val pending = keys(PENDING).toMutableSet()
            val skipped = keys(SKIPPED).toMutableSet()
            var applied = 0
            for (item in selected.distinctBy { it.message.externalSmsId }) {
                val snapshot = item.message
                if (moved.contains(snapshot.senderHandle)) continue
                val id = snapshot.externalSmsId ?: continue
                val key = snapshot.weeklyKey() ?: continue
                if (key !in pending && key !in skipped) continue
                val current = dao.findIndexedMessage(id) ?: continue
                val source = SpamCandidateWorkflow.readIncoming(app, id) ?: continue
                if (current != snapshot || !current.isEligible() || dao.isPendingDeletion(id) ||
                    source.address != current.senderHandle || source.receivedAt != current.receivedAtMillis ||
                    source.body != current.body) continue
                if (action == Action.SKIP) {
                    skipped.add(key)
                } else {
                    val reason = when (action) {
                        Action.SPAM -> "Reviewed as Spam manually"
                        Action.CATEGORIZE -> "Categorized after weekly review manually"
                        else -> "Kept after weekly review manually"
                    }
                    val priority = if (action == Action.SPAM) MessagePriority.SPAM else MessagePriority.NORMAL
                    val saved = database.withTransaction {
                        val updated = dao.finishWeeklySpamReview(current.id, id, source.address, source.receivedAt,
                            current.filterReason, priority.name, reason) == 1
                        if (updated && action == Action.CATEGORIZE) {
                            prefs.assignMessageCategory(DeviceSmsMessage(id, source.body, source.receivedAt,
                                android.provider.Telephony.Sms.MESSAGE_TYPE_INBOX, source.address, source.read), category)
                        }
                        updated
                    }
                    if (!saved) continue
                    if (action == Action.SPAM) notifications.cancelIncomingSms(id)
                    skipped.remove(key)
                }
                pending.remove(key)
                applied++
            }
            check(store.edit().putStringSet(PENDING, pending).putStringSet(SKIPPED, skipped).commit()) {
                "Could not save weekly review progress."
            }
            applied
        }
    }

    private fun InboxMessageEntity.weeklyKey() = externalSmsId?.let { "$it:$receivedAtMillis:$senderHandle" }

    companion object {
        private const val WORK_NAME = "weekly-sms-spam-review"
        private const val ENABLED = "enabled"
        private const val LAST_SCAN = "last_scan"
        private const val PENDING = "pending"
        private const val SKIPPED = "skipped"
        private val mutex = Mutex()

        internal fun initialSince(until: Long): Long = (until - TimeUnit.DAYS.toMillis(30)).coerceAtLeast(0)
    }
}

private fun InboxMessageEntity.isEligible(): Boolean =
    filterReason == "Passed local filter check" || filterReason == PersianSpamModel.FLAG_REASON

class WeeklySpamReviewWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = try {
        if (WeeklySpamReview(applicationContext).scan()) Result.success() else Result.retry()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        Result.retry()
    }
}
