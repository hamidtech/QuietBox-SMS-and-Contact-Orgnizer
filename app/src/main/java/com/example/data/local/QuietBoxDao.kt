package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface QuietBoxDao {

    @Query("SELECT * FROM inbox_messages WHERE isArchived = 0 AND externalSmsId IS NOT NULL ORDER BY receivedAtMillis DESC")
    fun observeActiveMessages(): Flow<List<InboxMessageEntity>>

    @Query("SELECT * FROM inbox_messages WHERE externalSmsId IS NOT NULL ORDER BY receivedAtMillis DESC")
    fun observeAllMessages(): Flow<List<InboxMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: InboxMessageEntity): Long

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

    @Query("SELECT * FROM inbox_messages WHERE id = :id LIMIT 1")
    suspend fun getMessageById(id: Long): InboxMessageEntity?

    @Update
    suspend fun updateMessage(message: InboxMessageEntity)

    @Query("UPDATE inbox_messages SET priority = :priority, filterReason = :reason WHERE id = :id")
    suspend fun updateMessagePriority(id: Long, priority: String, reason: String)

    @Query("UPDATE inbox_messages SET isRead = 1 WHERE id = :id")
    suspend fun markAsRead(id: Long)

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

    @Query("""
        SELECT id FROM inbox_messages
        WHERE priority IN ('BLOCKED', 'SPAM') AND receivedAtMillis < :cutoffMillis
    """)
    suspend fun oldFilteredMessageIds(cutoffMillis: Long): List<Long>

    @Transaction
    suspend fun purgeOldFilteredMessages(cutoffMillis: Long): Int =
        deleteSmsMessages(oldFilteredMessageIds(cutoffMillis))

    @Query("DELETE FROM dismissed_sms")
    suspend fun deleteDismissedSmsIds()

    @Query("DELETE FROM inbox_messages")
    suspend fun deleteAllMessages()

    // Filter Rules
    @Query("SELECT * FROM filter_rules ORDER BY createdAtMillis DESC")
    fun observeFilterRules(): Flow<List<FilterRuleEntity>>

    @Query("SELECT * FROM filter_rules ORDER BY createdAtMillis DESC")
    suspend fun getAllFilterRulesOnce(): List<FilterRuleEntity>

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

    @Query("DELETE FROM filter_rules WHERE id = :id")
    suspend fun deleteRuleById(id: Long)

    // Focus Sessions
    @Query("SELECT * FROM focus_sessions ORDER BY completedAtMillis DESC")
    fun observeFocusSessions(): Flow<List<FocusSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSessionEntity): Long

    @Query("DELETE FROM focus_sessions")
    suspend fun deleteAllFocusSessions()
}
