package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "inbox_messages")
data class InboxMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sender: String,
    val senderHandle: String,
    val platform: String,
    val subject: String,
    val body: String,
    val priority: String,
    val matchedRuleId: Long?,
    val matchedRuleName: String?,
    val filterReason: String,
    val isRead: Boolean = false,
    val isArchived: Boolean = false,
    val blockedDuringFocus: Boolean = false,
    val receivedAtMillis: Long = System.currentTimeMillis(),
    val externalSmsId: Long? = null
)

@kotlinx.serialization.Serializable
@Entity(tableName = "filter_rules")
data class FilterRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val target: String,
    val pattern: String,
    val isRegex: Boolean = false,
    val platformScope: String? = null,
    val action: String,
    val isEnabled: Boolean = true,
    val hitCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "filter_rule_changes")
data class FilterRuleChange(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ruleId: Long,
    val previous: String?,
    val current: String?,
    val changedAt: Long = System.currentTimeMillis()
) {
    fun oldRule(): FilterRuleEntity? = previous?.let { kotlinx.serialization.json.Json.decodeFromString<FilterRuleEntity>(it) }
    fun newRule(): FilterRuleEntity? = current?.let { kotlinx.serialization.json.Json.decodeFromString<FilterRuleEntity>(it) }
}

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val plannedMinutes: Int,
    val actualFocusedSeconds: Int,
    val blockedCount: Int,
    val strictMode: Boolean,
    val startedAtMillis: Long,
    val completedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "dismissed_sms")
data class DismissedSmsEntity(@PrimaryKey val externalSmsId: Long)


@Entity(tableName = "pending_sms_deletions", indices = [androidx.room.Index("batchId")])
data class PendingSmsDeletion(
    @PrimaryKey val externalSmsId: Long,
    val batchId: String,
    val address: String,
    val receivedAtMillis: Long,
    val undoUntilMillis: Long
)

@Entity(tableName = "spam_feedback")
data class SpamFeedback(
    @PrimaryKey val messageId: Long,
    val features: String,
    val isSpam: Boolean,
    val recordedAtMillis: Long
)

data class SpamFeedbackCounts(val spam: Int, val clean: Int)
