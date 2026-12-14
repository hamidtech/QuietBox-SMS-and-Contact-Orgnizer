package com.example.data.sms

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import android.provider.Telephony
import androidx.core.content.ContextCompat
import androidx.room.withTransaction
import com.example.data.local.FilterRuleEntity
import com.example.data.local.QuietBoxDatabase
import com.example.data.local.QuietBoxRepository
import com.example.data.local.UserPreferencesRepository
import com.example.domain.CandidateClassification
import com.example.domain.FilterEvaluationResult
import com.example.domain.MessagePriority
import com.example.domain.RuleAction
import com.example.domain.RuleTarget
import com.example.domain.SmsDirectory
import com.example.domain.isConfirmedSpam
import com.example.domain.normalizedSmsSender
import com.example.domain.normalizedSmsWords
import com.example.util.LocalNotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID

object SpamCandidateWorkflow {
    const val NOTIFICATION_UNDO_MILLIS = 5_000L
    private val changes = Mutex()

    data class Source(val id: Long, val address: String, val body: String, val receivedAt: Long, val read: Boolean, val seen: Boolean)
    data class Result(val operationId: String, val deadline: Long)

    @Serializable
    private data class Undo(
        val smsId: Long, val address: String, val date: Long, val read: Boolean, val seen: Boolean,
        val priority: String, val reason: String, val ruleId: Long?, val ruleName: String?,
        val assignedReason: String, val newRuleName: String, val ruleTarget: String, val rulePattern: String,
        val ruleAction: String, val deadline: Long
    )

    private fun journal(context: Context) = context.getSharedPreferences("spam_review_undo", Context.MODE_PRIVATE)

    suspend fun isEligible(context: Context, address: String): Boolean = withContext(Dispatchers.IO) {
        if (com.example.data.privacy.MovedConversations(context).contains(address)) return@withContext false
        val canonical = normalizedSmsSender(address)
        if (canonical.isBlank() || ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) !=
            PackageManager.PERMISSION_GRANTED) return@withContext false
        try {
            DeviceSms.addressVariants(address).filter(String::isNotBlank).all { variant ->
                val uri = android.net.Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                    android.net.Uri.encode(variant))
                context.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup._ID), null, null, null)
                    ?.use { !it.moveToFirst() } == true
            }
        } catch (_: SecurityException) { false }
    }

    /**
     * Notification suggestions are intentionally narrower than manual chat review.
     * Recheck at display and apply time because contacts and category rules can change.
     */
    suspend fun isNotificationEligible(
        context: Context, id: Long, address: String, receivedAt: Long
    ): Boolean = withContext(Dispatchers.IO) {
        if (!DeviceSms.isDefault(context) || !isEligible(context, address)) return@withContext false
        val dao = QuietBoxDatabase.getInstance(context).quietBoxDao()
        val indexed = dao.findIndexedMessage(id) ?: return@withContext false
        if (indexed.receivedAtMillis != receivedAt ||
            normalizedSmsSender(indexed.senderHandle) != normalizedSmsSender(address) ||
            isConfirmedSpam(indexed.priority, indexed.filterReason) ||
            indexed.priority == MessagePriority.BLOCKED.name ||
            indexed.priority == MessagePriority.DIGEST.name ||
            indexed.filterReason.startsWith(CandidateClassification.MANUAL_PREFIX) ||
            dao.isPendingDeletion(id)) return@withContext false

        val prefs = UserPreferencesRepository(context)
        !isKnownNotificationSender(
            address = address,
            receivedAt = receivedAt,
            organization = prefs.organization.first(),
            categories = prefs.categoriesFlow.first(),
            allowedSenders = prefs.filterCatalog.first()?.allowedSenders.orEmpty(),
            rules = dao.getAllFilterRulesOnce(),
            directoryKnown = SmsDirectory.get(context).identify(address) != null
        )
    }

    fun senderType(context: Context, address: String): String {
        val canonical = normalizedSmsSender(address)
        val source = SmsDirectory.get(context).identify(address)
        val digits = canonical.trimStart('+')
        return when {
            source != null -> "Service or business sender · ${source.second}"
            canonical.any(Char::isLetter) -> "Alphanumeric sender ID"
            digits.isNotBlank() && digits.all(Char::isDigit) && digits.length <= 6 -> "Short code"
            canonical.matches(Regex("09[0-9]{9}")) -> "Unknown mobile number"
            canonical.matches(Regex("0[1-8][0-9]{9}")) -> "Unknown landline number"
            canonical.isNotBlank() && canonical == address && Regex("[+][0-9]{7,15}").matches(address) ->
                "International number · number type unknown"
            else -> "Unknown sender type"
        }
    }

    suspend fun readIncoming(context: Context, id: Long): Source? = withContext(Dispatchers.IO) {
        if (!DeviceSms.isDefault(context)) return@withContext null
        val projection = arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE,
            Telephony.Sms.READ, Telephony.Sms.SEEN)
        context.contentResolver.query(DeviceSms.uri(id), projection, "${Telephony.Sms.TYPE} = ?",
            arrayOf(Telephony.Sms.MESSAGE_TYPE_INBOX.toString()), null)?.use { cursor ->
            if (!cursor.moveToFirst()) null else Source(id, cursor.getString(0).orEmpty(),
                cursor.getString(1).orEmpty(), cursor.getLong(2), cursor.getInt(3) != 0, cursor.getInt(4) != 0)
        }
    }

    suspend fun apply(
        context: Context, expected: Source, keywords: List<String>?, category: String, fromNotification: Boolean
    ): Result? = withContext(Dispatchers.IO) {
        changes.withLock {
            val source = readIncoming(context, expected.id)?.takeIf {
                it.address == expected.address && it.receivedAt == expected.receivedAt && it.body == expected.body
            } ?: return@withLock null
            val eligible = if (fromNotification) {
                isNotificationEligible(context, source.id, source.address, source.receivedAt)
            } else isEligible(context, source.address)
            if (!eligible) return@withLock null
            if (category != "spam" && UserPreferencesRepository(context).categoriesFlow.first().none { it.id == category }) return@withLock null
            if (keywords == null && category != "spam") return@withLock null
            if (keywords != null && !CandidateClassification.validKeywords(keywords, source.body)) return@withLock null
            val db = QuietBoxDatabase.getInstance(context)
            val dao = db.quietBoxDao()
            val before = dao.findIndexedMessage(source.id) ?: return@withLock null
            if (isConfirmedSpam(before.priority, before.filterReason) ||
                before.filterReason.startsWith(CandidateClassification.MANUAL_PREFIX) ||
                dao.isPendingDeletion(source.id)) return@withLock null

            val operation = UUID.randomUUID().toString()
            val deadline = System.currentTimeMillis() + if (fromNotification) NOTIFICATION_UNDO_MILLIS else 0L
            val target = if (keywords == null) RuleTarget.EXACT_SENDER else RuleTarget.KEYWORDS_ALL
            val rule = FilterRuleEntity(
                name = CandidateClassification.categoryRule(category, operation),
                target = target.name,
                pattern = keywords?.map(::normalizedSmsWords)?.distinct()?.joinToString("|") ?: normalizedSmsSender(source.address),
                action = (if (category == "spam") RuleAction.MARK_SPAM else RuleAction.ASSIGN_CATEGORY).name,
                createdAtMillis = deadline
            )
            val assigned = "${CandidateClassification.MANUAL_PREFIX}$category:$operation"
            val undo = Undo(source.id, source.address, source.receivedAt, source.read, source.seen, before.priority,
                before.filterReason, before.matchedRuleId, before.matchedRuleName,
                assigned, rule.name, rule.target, rule.pattern, rule.action, deadline)
            val store = journal(context)
            if (fromNotification) {
                val edit = store.edit()
                store.all.forEach { (key, value) ->
                    val old = (value as? String)?.let { runCatching { Json.decodeFromString<Undo>(it) }.getOrNull() }
                    if (old == null || old.deadline <= System.currentTimeMillis()) edit.remove(key)
                }
                if (!edit.putString(operation, Json.encodeToString(undo)).commit()) return@withLock null
            }
            try {
                db.withTransaction {
                    check(writeReadState(context, source, read = true, seen = true))
                    val ruleId = dao.insertRule(rule)
                    val priority = if (category == "spam") MessagePriority.SPAM else MessagePriority.NORMAL
                    check(dao.applyCandidateReview(source.id, before.filterReason, priority.name, assigned, true,
                        ruleId, rule.name) == 1)
                }
            } catch (error: Exception) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                    val committed = dao.findIndexedMessage(source.id)?.filterReason == assigned
                    if (!committed) {
                        runCatching { writeReadState(context, source, source.read, source.seen) }
                        store.edit().remove(operation).apply()
                    }
                }
                if (error is kotlinx.coroutines.CancellationException) throw error
                return@withLock null
            }
            val helper = LocalNotificationHelper(context)
            helper.cancelIncomingSms(source.id)
            if (fromNotification && category == "spam") helper.showSpamUndo(operation, source.address)
            Result(operation, deadline)
        }
    }

    suspend fun undo(context: Context, operationId: String): Boolean = withContext(Dispatchers.IO) {
        changes.withLock {
            val store = journal(context)
            val saved = store.getString(operationId, null) ?: return@withLock false
            val job = runCatching { Json.decodeFromString<Undo>(saved) }.getOrNull() ?: return@withLock false
            if (job.deadline <= System.currentTimeMillis()) return@withLock false
            val current = readIncoming(context, job.smsId)?.takeIf { it.address == job.address && it.receivedAt == job.date }
                ?: return@withLock false
            val db = QuietBoxDatabase.getInstance(context)
            val dao = db.quietBoxDao()
            val changed = db.withTransaction {
                val row = dao.findIndexedMessage(job.smsId)
                if (row?.filterReason != job.assignedReason || !writeReadState(context, current, job.read, job.seen)) return@withTransaction false
                val restored = dao.applyCandidateReview(job.smsId, job.assignedReason, job.priority, job.reason,
                    job.read, job.ruleId, job.ruleName) == 1
                if (restored) dao.removeCandidateRule(job.newRuleName, job.ruleTarget, job.rulePattern, job.ruleAction, job.deadline)
                restored
            }
            if (changed) {
                store.edit().remove(operationId).apply()
                if (!job.read) {
                    val priority = runCatching { MessagePriority.valueOf(job.priority) }.getOrDefault(MessagePriority.NORMAL)
                    QuietBoxRepository(dao, UserPreferencesRepository(context), LocalNotificationHelper(context), context)
                        .notifyIncomingSms(current.id, SmsSyncRepository(context).resolveContactName(current.address),
                            current.address, current.body, current.receivedAt,
                            FilterEvaluationResult(priority, job.ruleId, job.ruleName, job.reason, false), alert = false)
                }
            }
            changed
        }
    }

    suspend fun restoreMessage(context: Context, smsId: Long): Boolean = withContext(Dispatchers.IO) {
        changes.withLock {
            if (!DeviceSms.isDefault(context)) return@withLock false
            val dao = QuietBoxDatabase.getInstance(context).quietBoxDao()
            val message = dao.findIndexedMessage(smsId) ?: return@withLock false
            if (!isConfirmedSpam(message.priority, message.filterReason)) return@withLock false
            val source = readIncoming(context, smsId)?.takeIf {
                it.address == message.senderHandle && it.receivedAt == message.receivedAtMillis
            } ?: return@withLock false
            if (!writeReadState(context, source, read = true, seen = true)) return@withLock false
            dao.applyCandidateReview(smsId, message.filterReason, MessagePriority.NORMAL.name,
                "Restored from spam manually", true, null, null) == 1
        }
    }

    private fun writeReadState(context: Context, source: Source, read: Boolean, seen: Boolean): Boolean =
        context.contentResolver.update(DeviceSms.uri(source.id), ContentValues().apply {
            put(Telephony.Sms.READ, if (read) 1 else 0)
            put(Telephony.Sms.SEEN, if (seen) 1 else 0)
        }, "${Telephony.Sms.DATE} = ? AND ${Telephony.Sms.ADDRESS} = ? AND ${Telephony.Sms.TYPE} = ?",
            arrayOf(source.receivedAt.toString(), source.address, Telephony.Sms.MESSAGE_TYPE_INBOX.toString())) > 0
}
