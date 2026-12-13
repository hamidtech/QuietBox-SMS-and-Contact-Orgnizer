package com.example.domain

import com.example.data.local.FilterRuleEntity

fun isConfirmedSpam(priority: String, reason: String): Boolean =
    priority == MessagePriority.SPAM.name && reason != PersianSpamModel.FLAG_REASON &&
        reason != "Spam candidate from notification"

data class SavedReviewRule(val target: RuleTarget, val terms: List<String>, val categoryId: String?)

object CandidateClassification {
    const val RULE_PREFIX = "Spam review"
    const val MANUAL_PREFIX = "Spam candidate reviewed:"
    private const val CATEGORY_PREFIX = "Classified as category:"
    private val common = setOf(
        "این", "برای", "شما", "است", "بود", "شد", "شود", "با", "در", "از", "که", "را", "های", "یک",
        "your", "the", "and", "you", "for", "with", "this", "from", "are", "our", "www", "https", "http"
    )

    fun words(body: String): List<String> = normalizedSmsWords(body).split(' ')
        .filter { it.length in 3..30 && it.all(Char::isLetter) && it !in common }
        .distinct()

    fun validKeywords(terms: List<String>, body: String): Boolean {
        val normalized = terms.map(::normalizedSmsWords).distinct()
        val bodyWords = " ${normalizedSmsWords(body)} "
        return normalized.size in 1..5 && normalized.all {
            it.length in 3..60 && words(it).isNotEmpty() && " $it " in bodyWords
        } && normalized.sumOf { it.count(Char::isLetter) } >= 6
    }

    fun matchesKeywords(pattern: String, body: String): Boolean {
        val words = " ${normalizedSmsWords(body)} "
        val terms = pattern.split('|').map(::normalizedSmsWords)
        return terms.isNotEmpty() && terms.all { it.isNotBlank() && " $it " in words }
    }

    fun categoryRule(category: String, operation: String): String = "$RULE_PREFIX [$category] $operation"
    fun ruleCategory(rule: FilterRuleEntity): String? = rule.name.takeIf { it.startsWith("$RULE_PREFIX [") }
        ?.substringAfter('[')?.substringBefore(']')?.takeIf(String::isNotBlank)

    fun savedRule(rule: FilterRuleEntity): SavedReviewRule? {
        val category = ruleCategory(rule) ?: return null
        if (rule.isRegex) return null
        val target = when (rule.target) {
            RuleTarget.EXACT_SENDER.name -> RuleTarget.EXACT_SENDER
            RuleTarget.KEYWORDS_ALL.name -> RuleTarget.KEYWORDS_ALL
            else -> return null
        }
        val categoryId = when {
            category == "spam" && rule.action == RuleAction.MARK_SPAM.name -> null
            category != "spam" && rule.action == RuleAction.ASSIGN_CATEGORY.name &&
                target == RuleTarget.KEYWORDS_ALL -> category
            else -> return null
        }
        val terms = if (target == RuleTarget.KEYWORDS_ALL) rule.pattern.split('|') else listOf(rule.pattern)
        if (terms.any(String::isBlank)) return null
        return SavedReviewRule(target, terms, categoryId)
    }

    fun categoryReason(category: String): String = "$CATEGORY_PREFIX$category"
    fun assignedCategory(reason: String): String? =
        when {
            reason.startsWith(CATEGORY_PREFIX) -> reason.removePrefix(CATEGORY_PREFIX)
            reason.startsWith(MANUAL_PREFIX) -> reason.removePrefix(MANUAL_PREFIX).substringBefore(':')
            else -> null
        }?.takeUnless { it.isBlank() || it == "spam" }
}
