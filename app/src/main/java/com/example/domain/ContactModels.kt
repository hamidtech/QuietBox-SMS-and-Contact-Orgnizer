package com.example.domain

import com.example.data.local.FilterRuleEntity
import com.example.data.local.InboxMessageEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class ContactSourceCategory(val label: String) {
    GOOGLE("Google"),
    SAMSUNG("Samsung"),
    DEVICE_LOCAL("Device"),
    SIM("SIM"),
    WHATSAPP("WhatsApp"),
    TELEGRAM("Telegram"),
    OTHER("Other");

    companion object {
        fun classify(accountType: String?, accountName: String?): ContactSourceCategory {
            val type = accountType.orEmpty().lowercase()
            val name = accountName.orEmpty().lowercase()
            return when {
                type.contains("google") -> GOOGLE
                type.contains("samsung") || type.contains("osp.signin") -> SAMSUNG
                type.contains("whatsapp") -> WHATSAPP
                type.contains("telegram") -> TELEGRAM
                type.contains("sim") || type.contains("icc") || name.contains("sim") -> SIM
                type.isBlank() || type.contains("local") || type.contains("phone") || type.contains("device") -> DEVICE_LOCAL
                else -> OTHER
            }
        }
    }
}

enum class ContactIssueFilter(val label: String) {
    ALL("All"),
    NO_PHONE("No Phone"),
    NO_EMAIL("No Email"),
    INCOMPLETE("No Phone & Email"),
    DUPLICATES("Duplicates")
}

enum class StaleInactivityThreshold(val months: Int, val days: Long, val label: String) {
    THREE_MONTHS(3, 90L, "3+ Months"),
    SIX_MONTHS(6, 180L, "6+ Months"),
    TWELVE_MONTHS(12, 365L, "12+ Months")
}

data class DeviceContact(
    val id: Long,
    val primaryRawContactId: Long?,
    val displayName: String,
    val phones: List<String>,
    val emails: List<String>,
    val organization: String,
    val sourceCategory: ContactSourceCategory,
    val sourceAccountName: String,
    val sourceAccountType: String,
    val isDuplicateName: Boolean = false,
    val isDuplicatePhone: Boolean = false,
    val isStarred: Boolean = false,
    val lastTimeContactedMillis: Long = 0L,
    val timesContacted: Int = 0,
    val lastUpdatedMillis: Long = 0L,
    val photoUri: String? = null
) {
    val hasPhone: Boolean get() = phones.any { it.isNotBlank() }
    val hasEmail: Boolean get() = emails.any { it.isNotBlank() }
    val isIncomplete: Boolean get() = !hasPhone && !hasEmail
    val isDuplicate: Boolean get() = isDuplicateName || isDuplicatePhone

    val sourceDisplayLabel: String
        get() = if (sourceAccountName.isNotBlank() &&
            !sourceAccountName.equals(sourceCategory.label, ignoreCase = true)
        ) {
            "${sourceCategory.label} ($sourceAccountName)"
        } else {
            sourceCategory.label
        }

    val issueTags: List<String>
        get() = buildList {
            if (!hasPhone) add("No Phone")
            if (!hasEmail) add("No Email")
            if (isDuplicate) add("Duplicate")
        }
}

data class StaleCleanupSuggestion(
    val contact: DeviceContact,
    val confidenceScore: Int,
    val isHighConfidence: Boolean,
    val inactivityDays: Long?,
    val lastActivityMillis: Long?,
    val reasons: List<String>
)

data class StaleCleanupReport(
    val threshold: StaleInactivityThreshold = StaleInactivityThreshold.SIX_MONTHS,
    val suggestions: List<StaleCleanupSuggestion> = emptyList(),
    val protectedVipCount: Int = 0
) {
    val highConfidenceCount: Int get() = suggestions.count { it.isHighConfidence }
}

object StaleContactAnalyzer {
    private const val DAY_MS = 86_400_000L

    fun analyze(
        contacts: List<DeviceContact>,
        messages: List<InboxMessageEntity>,
        rules: List<FilterRuleEntity>,
        threshold: StaleInactivityThreshold,
        nowMillis: Long = System.currentTimeMillis(),
        smsActivityByPhone: Map<String, Long> = emptyMap()
    ): StaleCleanupReport {
        val thresholdMillis = threshold.days * DAY_MS

        // Build activity lookup from local QuietBox message history + device SMS history
        val lastMsgByPhone = smsActivityByPhone.toMutableMap()
        val lastMsgByName = mutableMapOf<String, Long>()

        for (msg in messages) {
            val ts = msg.receivedAtMillis
            val senderName = msg.sender.trim().lowercase()
            if (senderName.isNotEmpty() && senderName != "unknown sender" && senderName != "shared contact") {
                val prev = lastMsgByName[senderName] ?: 0L
                if (ts > prev) lastMsgByName[senderName] = ts
            }
            val phoneDigits = normalizePhone(msg.senderHandle.ifBlank { msg.sender })
            if (phoneDigits.length >= 7) {
                val prev = lastMsgByPhone[phoneDigits] ?: 0L
                if (ts > prev) lastMsgByPhone[phoneDigits] = ts
            }
        }

        val urgentSenderPatterns = rules
            .filter {
                it.isEnabled &&
                    RuleAction.fromNameOrDefault(it.action) == RuleAction.PRIORITIZE_URGENT &&
                    RuleTarget.fromNameOrDefault(it.target) == RuleTarget.SENDER
            }
            .flatMap { it.pattern.split(',', ';') }
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }

        var protectedVipCount = 0
        val suggestions = mutableListOf<StaleCleanupSuggestion>()

        for (contact in contacts) {
            val matchesUrgentRule = urgentSenderPatterns.any { pat ->
                contact.displayName.lowercase().contains(pat) ||
                    contact.phones.any { it.lowercase().contains(pat) }
            }

            if (contact.isStarred || matchesUrgentRule) {
                protectedVipCount++
                continue
            }

            val quietBoxByName = lastMsgByName[contact.displayName.trim().lowercase()] ?: 0L
            val quietBoxByPhone = contact.phones
                .map { normalizePhone(it) }
                .filter { it.length >= 7 }
                .maxOfOrNull { lastMsgByPhone[it] ?: 0L } ?: 0L
            val lastQuietBoxMsg = maxOf(quietBoxByName, quietBoxByPhone)

            val lastInteraction = maxOf(lastQuietBoxMsg, contact.lastTimeContactedMillis)
            val hasRecentActivity = lastInteraction > 0L && (nowMillis - lastInteraction) < thresholdMillis

            if (hasRecentActivity) {
                // Active contact within the threshold window — do not flag as stale
                continue
            }

            val reasons = mutableListOf<String>()
            var score = 0

            val referenceTimestamp = when {
                lastInteraction > 0L -> lastInteraction
                contact.lastUpdatedMillis > 0L -> contact.lastUpdatedMillis
                else -> 0L
            }

            val inactivityDays = if (referenceTimestamp > 0L) {
                ((nowMillis - referenceTimestamp) / DAY_MS).coerceAtLeast(0L)
            } else {
                null
            }

            if (lastInteraction > 0L) {
                val daysIdle = (nowMillis - lastInteraction) / DAY_MS
                reasons.add("No SMS or interactions in ${daysIdle}d (${threshold.label})")
                score += 55
            } else if (contact.lastUpdatedMillis > 0L && (nowMillis - contact.lastUpdatedMillis) >= thresholdMillis) {
                val daysIdle = (nowMillis - contact.lastUpdatedMillis) / DAY_MS
                reasons.add("No SMS • Untouched for ${daysIdle}d")
                score += 55
            } else {
                reasons.add("0 SMS or messages sent/received")
                score += 30
            }

            if (contact.timesContacted == 0 && lastQuietBoxMsg == 0L) {
                score += 15
            }

            if (contact.isIncomplete) {
                reasons.add("No phone & no email")
                score += 35
            } else {
                if (!contact.hasPhone) {
                    reasons.add("Missing phone")
                    score += 15
                }
                if (!contact.hasEmail) {
                    reasons.add("Missing email")
                    score += 10
                }
            }

            if (contact.isDuplicate) {
                reasons.add("Duplicate entry")
                score += 25
            }

            val boundedScore = score.coerceIn(0, 100)
            val isHighConfidence = boundedScore >= 60

            // Include if genuinely stale by timestamp OR has 0 recorded messages/interactions
            suggestions.add(
                StaleCleanupSuggestion(
                    contact = contact,
                    confidenceScore = boundedScore,
                    isHighConfidence = isHighConfidence,
                    inactivityDays = inactivityDays,
                    lastActivityMillis = if (lastInteraction > 0L) lastInteraction else null,
                    reasons = reasons
                )
            )
        }

        val sorted = suggestions.sortedWith(
            compareByDescending<StaleCleanupSuggestion> { it.isHighConfidence }
                .thenByDescending { it.confidenceScore }
                .thenByDescending { it.inactivityDays ?: Long.MAX_VALUE }
        )

        return StaleCleanupReport(
            threshold = threshold,
            suggestions = sorted,
            protectedVipCount = protectedVipCount
        )
    }

    private fun normalizePhone(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        return if (digits.length > 10) digits.takeLast(10) else digits
    }
}

data class ContactSourceBreakdown(
    val category: ContactSourceCategory,
    val sourceKey: String,
    val sourceLabel: String,
    val totalCount: Int,
    val noPhoneCount: Int,
    val noEmailCount: Int,
    val incompleteCount: Int
)

data class ContactDashboardSummary(
    val totalContacts: Int = 0,
    val noPhoneCount: Int = 0,
    val noEmailCount: Int = 0,
    val incompleteCount: Int = 0,
    val duplicateCount: Int = 0,
    val sourceBreakdowns: List<ContactSourceBreakdown> = emptyList()
)

@Serializable
data class ContactExportItem(
    val id: Long,
    val displayName: String,
    val phones: List<String>,
    val emails: List<String>,
    val organization: String,
    val sourceCategory: String,
    val sourceAccountName: String,
    val sourceAccountType: String,
    val issues: List<String>
)

@Serializable
data class ContactExportDocument(
    val exportedAtMillis: Long,
    val app: String = "QuietBox",
    val totalContacts: Int,
    val contacts: List<ContactExportItem>
)

@Serializable
data class BlocklistExportItem(
    val id: Long,
    val name: String,
    val target: String,
    val pattern: String,
    val isRegex: Boolean,
    val platformScope: String?,
    val action: String,
    val isEnabled: Boolean,
    val hitCount: Int
)

@Serializable
data class BlocklistExportDocument(
    val exportedAtMillis: Long,
    val app: String = "QuietBox",
    val totalRules: Int,
    val rules: List<BlocklistExportItem>
)

object QuietBoxJsonExporter {
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    fun exportContacts(contacts: List<DeviceContact>): String {
        val doc = ContactExportDocument(
            exportedAtMillis = System.currentTimeMillis(),
            totalContacts = contacts.size,
            contacts = contacts.map { c ->
                ContactExportItem(
                    id = c.id,
                    displayName = c.displayName,
                    phones = c.phones,
                    emails = c.emails,
                    organization = c.organization,
                    sourceCategory = c.sourceCategory.label,
                    sourceAccountName = c.sourceAccountName,
                    sourceAccountType = c.sourceAccountType,
                    issues = c.issueTags
                )
            }
        )
        return json.encodeToString(doc)
    }

    fun exportBlocklist(rules: List<BlocklistExportItem>): String {
        val doc = BlocklistExportDocument(
            exportedAtMillis = System.currentTimeMillis(),
            totalRules = rules.size,
            rules = rules
        )
        return json.encodeToString(doc)
    }
}
