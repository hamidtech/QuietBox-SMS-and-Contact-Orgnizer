package com.example.data.local

import androidx.room.Embedded
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Transaction
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow

/** Read-only Room projection; no second persisted copy of SMS bodies. */
data class InboxSenderSummary(
    @Embedded val message: InboxMessageEntity,
    val unreadCount: Int
)

@Dao
interface QuietBoxDao {

    @Query("SELECT * FROM inbox_messages WHERE isArchived = 0 AND externalSmsId IS NOT NULL AND externalSmsId NOT IN (SELECT externalSmsId FROM pending_sms_deletions) ORDER BY receivedAtMillis DESC")
    fun observeActiveMessages(): Flow<List<InboxMessageEntity>>

    @Query("""
        WITH eligible AS (
            SELECT id, senderHandle, receivedAtMillis, isRead FROM inbox_messages
            WHERE isArchived = 0 AND externalSmsId IS NOT NULL
              AND externalSmsId NOT IN (SELECT externalSmsId FROM pending_sms_deletions)
              AND (priority != 'SPAM' OR filterReason IN
                  ('Classified by the offline Persian spam model', 'Spam candidate from notification'))
        ), grouped AS (
            SELECT senderHandle, MAX(receivedAtMillis) AS latest,
                   SUM(CASE WHEN isRead = 0 THEN 1 ELSE 0 END) AS unreadCount
            FROM eligible GROUP BY senderHandle
        ), chosen AS (
            SELECT e.senderHandle, MIN(e.id) AS id FROM eligible e
            JOIN grouped g ON g.senderHandle = e.senderHandle AND g.latest = e.receivedAtMillis
            GROUP BY e.senderHandle
        )
        SELECT m.*, g.unreadCount FROM inbox_messages m
        JOIN chosen c ON c.id = m.id JOIN grouped g ON g.senderHandle = c.senderHandle
        ORDER BY m.receivedAtMillis DESC, m.id ASC
    """)
    fun observeInboxSenderSummaries(): Flow<List<InboxSenderSummary>>

    @Query("SELECT * FROM inbox_messages WHERE externalSmsId IS NOT NULL ORDER BY receivedAtMillis DESC")
    fun observeAllMessages(): Flow<List<InboxMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: InboxMessageEntity): Long

    @Transaction
    suspend fun insertSmsIfMissing(message: InboxMessageEntity): Boolean {
        val smsId = requireNotNull(message.externalSmsId)
        if (existsByExternalSmsId(smsId)) return false
        insertMessage(message)
        return true
    }

    @Query("""
        UPDATE inbox_messages
        SET priority = 'SPAM', filterReason = 'Spam candidate from notification',
            matchedRuleId = NULL, matchedRuleName = NULL
        WHERE externalSmsId = :smsId
    """)
    suspend fun markSpamCandidate(smsId: Long): Int

    @Transaction
    suspend fun keepSpamCandidate(message: InboxMessageEntity) {
        insertSmsIfMissing(message)
        markSpamCandidate(requireNotNull(message.externalSmsId))
    }

    @Query("SELECT * FROM inbox_messages WHERE priority = 'NORMAL' AND filterReason = 'Passed local filter check' AND externalSmsId IS NOT NULL")
    suspend fun getUnreviewedNormalSms(): List<InboxMessageEntity>

    @Query("""
        SELECT * FROM inbox_messages WHERE externalSmsId IS NOT NULL AND isArchived = 0
            AND receivedAtMillis > :since AND receivedAtMillis <= :until
            AND externalSmsId NOT IN (SELECT externalSmsId FROM pending_sms_deletions)
            AND (priority = 'NORMAL' OR filterReason = :modelReason)
        ORDER BY receivedAtMillis DESC
    """)
    suspend fun weeklySpamScan(since: Long, until: Long, modelReason: String): List<InboxMessageEntity>

    @Query("""
        UPDATE inbox_messages SET priority = :priority, filterReason = :newReason,
            matchedRuleId = NULL, matchedRuleName = NULL
        WHERE id = :id AND externalSmsId = :smsId AND senderHandle = :address AND receivedAtMillis = :date
            AND filterReason = :oldReason AND isArchived = 0
            AND :smsId NOT IN (SELECT externalSmsId FROM pending_sms_deletions)
    """)
    suspend fun finishWeeklySpamReview(
        id: Long, smsId: Long, address: String, date: Long, oldReason: String, priority: String, newReason: String
    ): Int

    @Query("UPDATE inbox_messages SET filterReason = :reason WHERE id = :id AND priority = 'NORMAL' AND filterReason = 'Passed local filter check'")
    suspend fun markModelSpam(id: Long, reason: String)

    @Query("SELECT externalSmsId FROM inbox_messages WHERE externalSmsId IS NOT NULL UNION SELECT externalSmsId FROM dismissed_sms")
    suspend fun getSyncedExternalSmsIds(): List<Long>

    @Query("SELECT externalSmsId FROM inbox_messages WHERE externalSmsId IS NOT NULL")
    suspend fun getIndexedSmsIds(): List<Long>

    @Query("DELETE FROM inbox_messages WHERE externalSmsId IN (:ids)")
    suspend fun deleteIndexedSms(ids: List<Long>)

    @Query("SELECT * FROM inbox_messages WHERE id IN (:ids) AND externalSmsId IS NOT NULL")
    suspend fun indexedSmsByLocalIds(ids: List<Long>): List<InboxMessageEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM inbox_messages WHERE externalSmsId = :smsId)")
    suspend fun existsByExternalSmsId(smsId: Long): Boolean

    @Query("SELECT * FROM inbox_messages WHERE externalSmsId = :id LIMIT 1")
    suspend fun findIndexedMessage(id: Long): InboxMessageEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM pending_sms_deletions WHERE externalSmsId = :id)")
    suspend fun isPendingDeletion(id: Long): Boolean

    @Query("""
        UPDATE inbox_messages SET priority = :priority, filterReason = :reason, isRead = :read,
            matchedRuleId = :ruleId, matchedRuleName = :ruleName
        WHERE externalSmsId = :smsId AND filterReason = :expectedReason
            AND externalSmsId NOT IN (SELECT externalSmsId FROM pending_sms_deletions)
    """)
    suspend fun applyCandidateReview(smsId: Long, expectedReason: String, priority: String, reason: String,
        read: Boolean, ruleId: Long?, ruleName: String?): Int

    @Query("""
        DELETE FROM filter_rules WHERE name = :name AND target = :target AND pattern = :pattern AND action = :action
            AND createdAtMillis = :createdAt AND isEnabled = 1 AND hitCount = 0
    """)
    suspend fun removeCandidateRule(name: String, target: String, pattern: String, action: String, createdAt: Long): Int

    @Query("SELECT * FROM inbox_messages WHERE id = :id LIMIT 1")
    suspend fun getMessageById(id: Long): InboxMessageEntity?

    @Query("""
        UPDATE inbox_messages SET priority = 'BLOCKED', filterReason = :reason,
            matchedRuleId = :ruleId, matchedRuleName = :ruleName WHERE id = :id
    """)
    suspend fun markSmsBlocked(id: Long, reason: String, ruleId: Long, ruleName: String)

    @Query("""
        SELECT * FROM filter_rules WHERE target = 'EXACT_SENDER' AND pattern = :pattern
            AND action = 'BLOCK_DROP' AND isEnabled = 1 AND isRegex = 0 AND platformScope IS NULL
        ORDER BY id LIMIT 1
    """)
    suspend fun findExactSenderBlock(pattern: String): FilterRuleEntity?

    @Transaction
    suspend fun blockSmsSender(message: InboxMessageEntity, rule: FilterRuleEntity): Long? {
        val smsId = message.externalSmsId ?: return null
        val current = getMessageById(message.id) ?: return null
        if (current.externalSmsId != smsId || current.senderHandle != message.senderHandle ||
            current.receivedAtMillis != message.receivedAtMillis || isPendingDeletion(smsId)) return null

        val existing = findExactSenderBlock(rule.pattern)
        val ruleId = existing?.id ?: saveTrackedRule(rule)
        markSmsBlocked(current.id, "Blocked sender manually", ruleId, existing?.name ?: rule.name)
        return smsId
    }

    @Query("UPDATE inbox_messages SET isRead = 1 WHERE id = :id")
    suspend fun markAsRead(id: Long)

    @Query("UPDATE inbox_messages SET isRead = 1 WHERE externalSmsId = :externalId")
    suspend fun markDeviceSmsRead(externalId: Long)

    @Query("SELECT externalSmsId FROM inbox_messages WHERE externalSmsId IS NOT NULL AND isRead = 1")
    suspend fun getReadSmsIds(): List<Long>

    @Query("UPDATE inbox_messages SET isRead = :isRead WHERE externalSmsId IN (:ids) AND isRead != :isRead")
    suspend fun reconcileSmsRead(ids: List<Long>, isRead: Boolean)

    @Transaction
    suspend fun reconcileSmsRead(read: List<Long>, unread: List<Long>) {
        read.chunked(400).forEach { reconcileSmsRead(it, true) }
        unread.chunked(400).forEach { reconcileSmsRead(it, false) }
    }

    @Query("UPDATE inbox_messages SET isRead = 0 WHERE externalSmsId = :externalId")
    suspend fun markDeviceSmsUnread(externalId: Long)

    @Query("UPDATE inbox_messages SET isArchived = :archived WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean)

    @Query("""
        INSERT OR IGNORE INTO dismissed_sms (externalSmsId)
        SELECT externalSmsId FROM inbox_messages WHERE externalSmsId IS NOT NULL AND id IN (:ids)
    """)
    suspend fun retainDismissedSmsIds(ids: List<Long>)

    @Query("DELETE FROM inbox_messages WHERE externalSmsId IS NOT NULL AND id IN (:ids)")
    suspend fun deleteSmsByIds(ids: List<Long>): Int

    @Transaction
    suspend fun deleteSmsMessages(ids: List<Long>): Int {
        return ids.chunked(500).sumOf { batch ->
            retainDismissedSmsIds(batch)
            deleteSmsByIds(batch)
        }
    }

    @Query("""
        UPDATE inbox_messages
        SET priority = :priority, filterReason = :reason, matchedRuleId = NULL, matchedRuleName = NULL
        WHERE externalSmsId IS NOT NULL AND id IN (:ids)
    """)
    suspend fun categorizeSmsByIds(ids: List<Long>, priority: String, reason: String): Int

    @Transaction
    suspend fun categorizeSmsMessages(ids: List<Long>, priority: String, reason: String): Int =
        ids.chunked(500).sumOf { categorizeSmsByIds(it, priority, reason) }

    @Query("DELETE FROM dismissed_sms")
    suspend fun deleteDismissedSmsIds()

    @Query("DELETE FROM inbox_messages")
    suspend fun deleteAllMessages()

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPendingSms(rows: List<PendingSmsDeletion>): List<Long>

    @Query("SELECT * FROM pending_sms_deletions ORDER BY undoUntilMillis DESC")
    fun observePendingSms(): Flow<List<PendingSmsDeletion>>

    @Query("SELECT * FROM pending_sms_deletions")
    suspend fun getAllPendingSms(): List<PendingSmsDeletion>

    @Query("SELECT * FROM pending_sms_deletions WHERE batchId = :batch")
    suspend fun getPendingSms(batch: String): List<PendingSmsDeletion>

    @Query("SELECT EXISTS(SELECT 1 FROM pending_sms_deletions WHERE externalSmsId = :smsId)")
    suspend fun isPendingSmsDeletion(smsId: Long): Boolean

    @Query("DELETE FROM pending_sms_deletions WHERE batchId = :batch AND undoUntilMillis > :now")
    suspend fun undoPendingSms(batch: String, now: Long): Int

    @Query("DELETE FROM pending_sms_deletions WHERE batchId = :batch")
    suspend fun clearPendingSms(batch: String)

    @Query("DELETE FROM inbox_messages WHERE externalSmsId = :smsId AND senderHandle = :address AND receivedAtMillis = :receivedAt")
    suspend fun deleteIndexedSmsIdentity(smsId: Long, address: String, receivedAt: Long)

    @Query("DELETE FROM pending_sms_deletions WHERE externalSmsId = :smsId AND batchId = :batch")
    suspend fun clearPendingSmsEntry(smsId: Long, batch: String)

    @Transaction
    suspend fun finishPendingSms(entry: PendingSmsDeletion) {
        deleteIndexedSmsIdentity(entry.externalSmsId, entry.address, entry.receivedAtMillis)
        clearPendingSmsEntry(entry.externalSmsId, entry.batchId)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordSpamFeedback(feedback: SpamFeedback)

    @Query("SELECT * FROM spam_feedback ORDER BY recordedAtMillis DESC LIMIT 200")
    suspend fun getSpamFeedback(): List<SpamFeedback>

    @Query("""
        SELECT COUNT(CASE WHEN isSpam = 1 THEN 1 END) AS spam,
               COUNT(CASE WHEN isSpam = 0 THEN 1 END) AS clean
        FROM (SELECT isSpam FROM spam_feedback ORDER BY recordedAtMillis DESC LIMIT 200)
    """)
    fun observeSpamFeedbackCounts(): Flow<SpamFeedbackCounts>

    @Query("DELETE FROM spam_feedback WHERE messageId NOT IN (SELECT messageId FROM spam_feedback ORDER BY recordedAtMillis DESC LIMIT 200)")
    suspend fun trimSpamFeedback()

    @Query("DELETE FROM spam_feedback")
    suspend fun clearSpamFeedback()

    @Transaction
    suspend fun updateSpamFeedback(feedback: SpamFeedback) {
        recordSpamFeedback(feedback)
        trimSpamFeedback()
    }

    // Filter Rules
    @Query("SELECT * FROM filter_rules ORDER BY createdAtMillis DESC")
    fun observeFilterRules(): Flow<List<FilterRuleEntity>>

    @Query("SELECT * FROM filter_rules ORDER BY createdAtMillis DESC")
    suspend fun getAllFilterRulesOnce(): List<FilterRuleEntity>

    @Query("SELECT * FROM filter_rule_changes ORDER BY id DESC")
    fun observeRuleChanges(): Flow<List<FilterRuleChange>>

    @Query("SELECT * FROM filter_rule_changes WHERE ruleId = :ruleId ORDER BY id DESC LIMIT 1")
    suspend fun latestRuleChange(ruleId: Long): FilterRuleChange?

    @Query("SELECT * FROM filter_rules WHERE id = :id LIMIT 1")
    suspend fun getRule(id: Long): FilterRuleEntity?

    @Insert
    suspend fun insertRuleChange(change: FilterRuleChange)

    @Query("DELETE FROM filter_rule_changes WHERE id NOT IN (SELECT id FROM filter_rule_changes ORDER BY id DESC LIMIT 100)")
    suspend fun trimRuleChanges()

    @Query("DELETE FROM filter_rule_changes")
    suspend fun clearRuleChanges()

    suspend fun recordRuleChange(previous: FilterRuleEntity?, current: FilterRuleEntity?) {
        val ruleId = (current ?: previous)?.id ?: return
        val json = kotlinx.serialization.json.Json
        insertRuleChange(FilterRuleChange(ruleId = ruleId, previous = previous?.let { json.encodeToString(it) },
            current = current?.let { json.encodeToString(it) }))
        trimRuleChanges()
    }

    @Transaction
    suspend fun saveTrackedRule(rule: FilterRuleEntity): Long {
        val old = rule.id.takeIf { it > 0 }?.let { getRule(it) }
        val id = insertRule(rule)
        recordRuleChange(old, rule.copy(id = id))
        return id
    }

    @Transaction
    suspend fun setTrackedRuleEnabled(id: Long, enabled: Boolean) {
        val old = getRule(id) ?: return
        if (old.isEnabled == enabled) return
        setRuleEnabled(id, enabled)
        recordRuleChange(old, old.copy(isEnabled = enabled))
    }

    @Transaction
    suspend fun deleteTrackedRule(id: Long) {
        val old = getRule(id) ?: return
        deleteRuleById(id)
        recordRuleChange(old, null)
    }

    @Transaction
    suspend fun rollbackRuleChange(change: FilterRuleChange): Boolean {
        if (latestRuleChange(change.ruleId)?.id != change.id) return false
        val current = getRule(change.ruleId)
        if (current?.copy(hitCount = 0) != change.newRule()?.copy(hitCount = 0)) return false
        val previous = change.oldRule()?.let {
            it.copy(hitCount = current?.hitCount ?: it.hitCount)
        }
        if (previous == null) deleteRuleById(change.ruleId)
        else insertRule(previous)
        recordRuleChange(current, previous)
        return true
    }

    @Query("SELECT COUNT(*) FROM filter_rules")
    suspend fun countFilterRules(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: FilterRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRules(rules: List<FilterRuleEntity>)

    @Update
    suspend fun updateRule(rule: FilterRuleEntity)

    @Query("UPDATE filter_rules SET isEnabled = :enabled WHERE id = :id")
    suspend fun setRuleEnabled(id: Long, enabled: Boolean)

    @Query("UPDATE filter_rules SET hitCount = hitCount + 1 WHERE id = :id")
    suspend fun incrementRuleHitCount(id: Long)

    @Query("""
        UPDATE inbox_messages
        SET priority = :priority, filterReason = :reason, matchedRuleId = :ruleId, matchedRuleName = :ruleName
        WHERE id = :id AND externalSmsId IS :providerId
            AND priority = :previousPriority AND filterReason = :previousReason
            AND matchedRuleId IS :previousRuleId AND matchedRuleName IS :previousRuleName
            AND externalSmsId NOT IN (SELECT externalSmsId FROM pending_sms_deletions)
            AND filterReason NOT LIKE '%manually%' AND filterReason NOT LIKE 'Spam candidate%'
    """)
    suspend fun updateCatalogClassification(
        id: Long, providerId: Long?, previousPriority: String, previousReason: String, previousRuleId: Long?,
        previousRuleName: String?, priority: String, reason: String, ruleId: Long?, ruleName: String?
    )

    @Transaction
    suspend fun applyCatalogClassifications(updates: List<CatalogClassificationUpdate>) {
        for ((sms, result) in updates) {
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            updateCatalogClassification(sms.id, sms.externalSmsId, sms.priority, sms.filterReason, sms.matchedRuleId,
                sms.matchedRuleName, result.priority.name, result.reason, result.matchedRuleId, result.matchedRuleName)
        }
    }

    @Transaction
    suspend fun installCatalogRules(
        incoming: List<FilterRuleEntity>, baseline: Map<String, FilterRuleEntity>, preserve: Boolean,
        persistSettings: suspend () -> Unit
    ) {
        val replacements = incoming.associateBy { it.name }
        val current = getAllFilterRulesOnce().groupBy { it.name }
        for ((name, original) in baseline) {
            current[name].orEmpty().forEach { row ->
                val unchanged = row.copy(id = 0, hitCount = 0, createdAtMillis = original.createdAtMillis) == original
                if (unchanged || !preserve) {
                    val updated = replacements[name]
                    if (updated == null) deleteRuleById(row.id)
                    else updateRule(updated.copy(id = row.id, hitCount = row.hitCount, createdAtMillis = row.createdAtMillis))
                }
            }
        }
        insertRules(incoming.filter { !current.containsKey(it.name) && (!preserve || !baseline.containsKey(it.name)) })
        persistSettings()
    }

    @Transaction
    suspend fun mergeBackupRules(rules: List<FilterRuleEntity>, persistSettings: suspend () -> Unit) {
        val existing = getAllFilterRulesOnce()
            .filter { it.platformScope == null }
            .associateBy { Triple(it.name, it.target, it.pattern) }.toMutableMap()
        rules.forEach { rule ->
            val key = Triple(rule.name, rule.target, rule.pattern)
            val previous = existing[key]
            if (previous == null) {
                val created = rule.copy(id = insertRule(rule))
                existing[key] = created
            } else {
                val updated = previous.copy(action = rule.action, isEnabled = rule.isEnabled, isRegex = rule.isRegex)
                updateRule(updated)
                existing[key] = updated
            }
        }
        persistSettings()
    }

    @Query("DELETE FROM filter_rules WHERE id = :id")
    suspend fun deleteRuleById(id: Long)

    // Focus Sessions
    @Query("SELECT * FROM focus_sessions ORDER BY completedAtMillis DESC")
    fun observeFocusSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM focus_sessions WHERE startedAtMillis = :startedAt)")
    suspend fun hasFocusSession(startedAt: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSessionEntity): Long

    @Query("DELETE FROM focus_sessions")
    suspend fun deleteAllFocusSessions()
}

data class CatalogClassificationUpdate(
    val message: InboxMessageEntity,
    val result: com.example.domain.FilterEvaluationResult
)
