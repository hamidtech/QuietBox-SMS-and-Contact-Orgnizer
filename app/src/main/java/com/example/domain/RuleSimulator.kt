package com.example.domain

import com.example.data.local.FilterRuleEntity
import com.example.data.local.InboxMessageEntity
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

data class RuleOverlap(val name: String, val action: String, val count: Int)
data class RuleSimulation(val scanned: Int, val matched: Int, val truncated: Boolean, val conflicts: List<RuleOverlap>)

/** Read-only matching evidence; does not decide precedence or write state. */
object RuleSimulator {
    suspend fun simulate(candidate: FilterRuleEntity, messages: List<InboxMessageEntity>,
        rules: List<FilterRuleEntity>, limit: Int = 10_000): RuleSimulation {
        require(limit > 0)
        val now = System.currentTimeMillis()
        val sample = messages.sortedByDescending { it.receivedAtMillis }.take(limit)
        val others = rules.filter {
            it.isEnabled && (candidate.id == 0L || candidate.id != it.id) &&
                (!it.name.startsWith(CandidateClassification.RULE_PREFIX) || it.createdAtMillis <= now) &&
                (it.action != candidate.action ||
                    (it.action == RuleAction.ASSIGN_CATEGORY.name &&
                        CandidateClassification.ruleCategory(it) != CandidateClassification.ruleCategory(candidate)))
        }
        var matched = 0
        val overlaps = mutableMapOf<FilterRuleEntity, Int>()
        val coroutine = currentCoroutineContext()
        for (row in sample) {
            coroutine.ensureActive()
            val text = listOf(row.subject, row.body).filter { it.isNotBlank() }.joinToString(" ")
            val platform = MessagePlatform.fromNameOrDefault(row.platform)
            if (!FilterEngine.matchesRule(candidate, row.sender, row.senderHandle, text, platform)) continue
            matched++
            for (other in others) {
                coroutine.ensureActive()
                if (FilterEngine.matchesRule(other, row.sender, row.senderHandle, text, platform))
                    overlaps[other] = (overlaps[other] ?: 0) + 1
            }
        }
        return RuleSimulation(sample.size, matched, messages.size > sample.size, overlaps.entries
            .sortedByDescending { it.value }.take(30).map { (rule, count) ->
                RuleOverlap(rule.name, RuleAction.fromNameOrDefault(rule.action).label, count)
            })
    }
}
