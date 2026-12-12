package com.example.data.sms

import com.example.data.local.FilterRuleEntity
import com.example.domain.ConversationOrganization
import com.example.domain.MessagePlatform
import com.example.domain.RuleTarget
import com.example.domain.SmsCategory
import com.example.domain.SmsCategoryMatcher
import com.example.domain.normalizedSmsSender

/**
 * Known identity is based on explicit sender evidence. Keyword classifications,
 * model predictions and fallback gateway prefixes alone do not identify a sender.
 */
internal fun isKnownNotificationSender(
    address: String,
    receivedAt: Long,
    organization: ConversationOrganization,
    categories: List<SmsCategory>,
    allowedSenders: List<String>,
    rules: List<FilterRuleEntity>,
    directoryKnown: Boolean,
    now: Long = System.currentTimeMillis()
): Boolean {
    val canonical = normalizedSmsSender(address)
    if (canonical.isBlank()) return false
    val key = DeviceSms.numberKey(address)
    val categoryIds = categories.mapTo(hashSetOf()) { it.id }
    val assigned = sequenceOf(
        organization.futureCategoryMoves[key]?.filter { receivedAt > it.after }?.maxByOrNull { it.after }?.category,
        organization.categorySenderRules[key],
        organization.categoryOverrides[key],
        organization.categoryMoves[key]?.takeIf { receivedAt <= it.beforeOrAt }?.category
    ).filterNotNull().any { it in categoryIds }
    if (assigned || directoryKnown ||
        categories.any { SmsCategoryMatcher(it).matchesSender(canonical) } ||
        allowedSenders.any { normalizedSmsSender(it) == canonical }) return true

    return rules.any { rule ->
        if (!rule.isEnabled || rule.isRegex || rule.createdAtMillis > now ||
            (rule.platformScope != null && rule.platformScope != MessagePlatform.GOOGLE_MESSAGES.name)) {
            return@any false
        }
        when (rule.target) {
            RuleTarget.EXACT_SENDER.name -> normalizedSmsSender(rule.pattern) == canonical
            // SENDER rules can be substring-based. Only an exact explicit token
            // is considered evidence of a known identity; do not broaden a match.
            RuleTarget.SENDER.name -> rule.pattern.split(',', ';').any {
                normalizedSmsSender(it.trim()) == canonical
            }
            else -> false
        }
    }
}
