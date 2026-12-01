package com.example.domain

enum class MessagePlatform(
    val displayName: String,
    val shortLabel: String,
    val packageName: String?,
    val supportsSmsReply: Boolean,
    val supportsDialer: Boolean
) {
    GOOGLE_MESSAGES(
        displayName = "Google Messages",
        shortLabel = "G Messages",
        packageName = "com.google.android.apps.messaging",
        supportsSmsReply = true,
        supportsDialer = true
    ),
    SAMSUNG_MESSAGES(
        displayName = "Samsung Messages",
        shortLabel = "Samsung",
        packageName = "com.samsung.android.messaging",
        supportsSmsReply = true,
        supportsDialer = true
    ),
    TRUECALLER(
        displayName = "Truecaller",
        shortLabel = "Truecaller",
        packageName = "com.truecaller",
        supportsSmsReply = true,
        supportsDialer = true
    ),
    WHATSAPP(
        displayName = "WhatsApp",
        shortLabel = "WhatsApp",
        packageName = "com.whatsapp",
        supportsSmsReply = false,
        supportsDialer = false
    ),
    TELEGRAM(
        displayName = "Telegram",
        shortLabel = "Telegram",
        packageName = "org.telegram.messenger",
        supportsSmsReply = false,
        supportsDialer = false
    ),
    INSTAGRAM(
        displayName = "Instagram",
        shortLabel = "Instagram",
        packageName = "com.instagram.android",
        supportsSmsReply = false,
        supportsDialer = false
    ),
    SLACK(
        displayName = "Slack",
        shortLabel = "Slack",
        packageName = "com.Slack",
        supportsSmsReply = false,
        supportsDialer = false
    ),
    X_TWITTER(
        displayName = "X",
        shortLabel = "X",
        packageName = "com.twitter.android",
        supportsSmsReply = false,
        supportsDialer = false
    ),
    OTHER(
        displayName = "Other App",
        shortLabel = "Other",
        packageName = null,
        supportsSmsReply = false,
        supportsDialer = false
    );

    companion object {
        fun fromNameOrDefault(value: String?): MessagePlatform {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: OTHER
        }
    }
}

enum class MessagePriority(val label: String) {
    URGENT("Urgent"),
    NORMAL("Clean"),
    DIGEST("Digest"),
    SPAM("Spam"),
    BLOCKED("Blocked");

    companion object {
        fun fromNameOrDefault(value: String?): MessagePriority {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NORMAL
        }
    }
}

enum class RuleTarget(val label: String) {
    KEYWORD("Keyword"),
    KEYWORDS_ALL("All keywords"),
    SENDER("Sender"),
    EXACT_SENDER("Exact sender"),
    PLATFORM("Platform");

    companion object {
        fun fromNameOrDefault(value: String?): RuleTarget {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: KEYWORD
        }
    }
}

enum class RuleAction(val label: String) {
    PRIORITIZE_URGENT("Prioritize Urgent"),
    BLOCK_DROP("Block & Hide"),
    MARK_SPAM("Mark as Spam"),
    ASSIGN_CATEGORY("Assign category"),
    MUTE_DIGEST("Hold in Digest");

    companion object {
        fun fromNameOrDefault(value: String?): RuleAction {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: BLOCK_DROP
        }
    }
}

enum class InboxBucket(val label: String) {
    CLEAN("Clean"),
    URGENT("Urgent"),
    DIGEST("Digest"),
    SPAM("Spam"),
    BLOCKED("Blocked")
}

data class FilterEvaluationResult(
    val priority: MessagePriority,
    val matchedRuleId: Long?,
    val matchedRuleName: String?,
    val reason: String,
    val blockedDuringFocus: Boolean
)

data class ParsedSharePayload(
    val sender: String,
    val senderHandle: String,
    val subject: String,
    val body: String,
    val platformHint: MessagePlatform
)

data class HourlyBucket(
    val hour: Int,
    val cleanCount: Int,
    val urgentCount: Int,
    val filteredCount: Int
) {
    val total: Int get() = cleanCount + urgentCount + filteredCount
}

data class PlatformStat(
    val platform: MessagePlatform,
    val totalCount: Int,
    val urgentCount: Int,
    val filteredCount: Int
)

data class MessagingAnalyticsSnapshot(
    val totalMessages: Int = 0,
    val cleanCount: Int = 0,
    val urgentCount: Int = 0,
    val digestCount: Int = 0,
    val spamCount: Int = 0,
    val blockedCount: Int = 0,
    val distractionShieldPercent: Int = 0,
    val peakBottleneckHour: Int? = null,
    val topNoisyPlatform: MessagePlatform? = null,
    val totalFocusMinutes: Int = 0,
    val focusInterruptionsDeflected: Int = 0,
    val hourlyBuckets: List<HourlyBucket> = (0..23).map { HourlyBucket(it, 0, 0, 0) },
    val platformStats: List<PlatformStat> = emptyList(),
    val organizationCounts: List<SmsOrganizationCount> = emptyList(),
    val bottleneckSummary: String = "Import or share messages to uncover when and where distractions interrupt your day."
)
