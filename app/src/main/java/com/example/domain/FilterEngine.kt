package com.example.domain

import com.example.data.local.FilterRuleEntity
import com.google.re2j.Pattern
import com.google.re2j.PatternSyntaxException

object FilterEngine {
    private val compiledRules = LinkedHashMap<String, Pattern?>(128, .75f, true)

    @Synchronized
    private fun compiledRule(pattern: String): Pattern? {
        if (pattern.length !in 1..512) return null
        if (compiledRules.containsKey(pattern)) return compiledRules[pattern]
        val result = try { Pattern.compile(pattern, Pattern.CASE_INSENSITIVE) }
        catch (_: PatternSyntaxException) { null }
        compiledRules[pattern] = result
        if (compiledRules.size > 128) compiledRules.remove(compiledRules.keys.first())
        return result
    }

    fun supportsRuleRegex(pattern: String): Boolean = compiledRule(pattern.trim()) != null


    fun evaluate(
        sender: String,
        senderHandle: String,
        subject: String,
        body: String,
        platform: MessagePlatform,
        rules: List<FilterRuleEntity>,
        isFocusActive: Boolean,
        focusStrictMode: Boolean,
        focusAllowUrgentVip: Boolean,
        focusDistractionKeywords: Set<String>
    ): FilterEvaluationResult {
        val now = System.currentTimeMillis()
        val activeRules = rules.filter { it.isEnabled &&
            (!it.name.startsWith(CandidateClassification.RULE_PREFIX) || it.createdAtMillis <= now) }
        val combinedText = buildString {
            if (subject.isNotBlank()) append(subject).append(' ')
            append(body)
        }
        val senderCombined = "$sender $senderHandle".trim()

        // 1. Urgent rules always evaluate first so critical alerts can punch through Focus Mode if allowed
        val urgentMatch = activeRules
            .filter { RuleAction.fromNameOrDefault(it.action) == RuleAction.PRIORITIZE_URGENT }
            .firstOrNull { matchesRule(it, sender, senderHandle, combinedText, platform) }

        if (urgentMatch != null) {
            if (!isFocusActive || focusAllowUrgentVip) {
                return FilterEvaluationResult(
                    priority = MessagePriority.URGENT,
                    matchedRuleId = urgentMatch.id,
                    matchedRuleName = urgentMatch.name,
                    reason = "Prioritized by rule \"${urgentMatch.name}\"",
                    blockedDuringFocus = false
                )
            }
        }

        // 2. Hard block & spam rules next
        val blockOrSpamMatch = activeRules
            .filter {
                val action = RuleAction.fromNameOrDefault(it.action)
                action == RuleAction.BLOCK_DROP || action == RuleAction.MARK_SPAM
            }
            .firstOrNull { matchesRule(it, sender, senderHandle, combinedText, platform) }

        if (blockOrSpamMatch != null) {
            val action = RuleAction.fromNameOrDefault(blockOrSpamMatch.action)
            val priority = if (action == RuleAction.BLOCK_DROP) {
                MessagePriority.BLOCKED
            } else {
                MessagePriority.SPAM
            }
            return FilterEvaluationResult(
                priority = priority,
                matchedRuleId = blockOrSpamMatch.id,
                matchedRuleName = blockOrSpamMatch.name,
                reason = "${action.label} via \"${blockOrSpamMatch.name}\"",
                blockedDuringFocus = isFocusActive
            )
        }

        // 3. Focus Mode keyword shield & strict mode
        if (isFocusActive) {
            val matchedFocusKeyword = focusDistractionKeywords
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .firstOrNull { keyword ->
                    combinedText.contains(keyword, ignoreCase = true) ||
                        senderCombined.contains(keyword, ignoreCase = true)
                }

            if (matchedFocusKeyword != null) {
                return FilterEvaluationResult(
                    priority = MessagePriority.BLOCKED,
                    matchedRuleId = null,
                    matchedRuleName = "Focus Keyword Shield",
                    reason = "Blocked during Focus Mode (keyword: \"$matchedFocusKeyword\")",
                    blockedDuringFocus = true
                )
            }
        }

        // 4. Mute / Digest rules
        val digestMatch = activeRules
            .filter { RuleAction.fromNameOrDefault(it.action) == RuleAction.MUTE_DIGEST }
            .firstOrNull { matchesRule(it, sender, senderHandle, combinedText, platform) }

        if (digestMatch != null) {
            return FilterEvaluationResult(
                priority = MessagePriority.DIGEST,
                matchedRuleId = digestMatch.id,
                matchedRuleName = digestMatch.name,
                reason = "Held in Digest by \"${digestMatch.name}\"",
                blockedDuringFocus = false
            )
        }

        // 5. Focus strict mode catches remaining non-urgent traffic
        if (isFocusActive && focusStrictMode) {
            return FilterEvaluationResult(
                priority = MessagePriority.DIGEST,
                matchedRuleId = null,
                matchedRuleName = "Focus Shield",
                reason = "Held quietly while Focus Session is active",
                blockedDuringFocus = true
            )
        }

        val categoryRule = activeRules.firstOrNull { rule ->
            rule.action == RuleAction.ASSIGN_CATEGORY.name && CandidateClassification.ruleCategory(rule) != null &&
                matchesRule(rule, sender, senderHandle, combinedText, platform)
        }
        if (categoryRule != null) return FilterEvaluationResult(
            MessagePriority.NORMAL, categoryRule.id, categoryRule.name,
            CandidateClassification.categoryReason(requireNotNull(CandidateClassification.ruleCategory(categoryRule))), false
        )

        return FilterEvaluationResult(
            priority = MessagePriority.NORMAL,
            matchedRuleId = null,
            matchedRuleName = null,
            reason = "Passed local filter check",
            blockedDuringFocus = false
        )
    }

    fun matchesRule(
        rule: FilterRuleEntity,
        sender: String,
        senderHandle: String,
        combinedText: String,
        platform: MessagePlatform
    ): Boolean {
        val scope = rule.platformScope
        if (!scope.isNullOrBlank()) {
            val scopedPlatform = MessagePlatform.fromNameOrDefault(scope)
            if (scopedPlatform != platform) return false
        }

        val target = RuleTarget.fromNameOrDefault(rule.target)
        val rawPattern = rule.pattern.trim()
        if (target == RuleTarget.PLATFORM) {
            return if (rawPattern.isEmpty()) {
                true
            } else {
                platform.displayName.contains(rawPattern, ignoreCase = true) ||
                    platform.name.equals(rawPattern, ignoreCase = true)
            }
        }

        if (rawPattern.isEmpty()) return false
        if (target == RuleTarget.EXACT_SENDER) return normalizedSmsSender(senderHandle) == rawPattern
        if (target == RuleTarget.KEYWORDS_ALL) return CandidateClassification.matchesKeywords(rawPattern, combinedText)

        val candidates = when (target) {
            RuleTarget.KEYWORD -> listOf(combinedText)
            RuleTarget.SENDER -> listOf(sender.trim(), senderHandle.trim(), "$sender $senderHandle".trim())
                .filter { it.isNotEmpty() }
            RuleTarget.PLATFORM, RuleTarget.EXACT_SENDER, RuleTarget.KEYWORDS_ALL -> emptyList()
        }

        if (rule.isRegex) {
            val compiled = compiledRule(rawPattern) ?: return false
            return candidates.any { compiled.matcher(it).find() }
        }

        val tokens = rawPattern.split(',', ';')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        return tokens.any { token ->
            candidates.any { candidate -> candidate.contains(token, ignoreCase = true) }
        }
    }
}
