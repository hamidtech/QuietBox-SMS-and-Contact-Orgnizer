package com.example.domain

import com.example.data.local.FilterRuleEntity
import com.example.data.local.InboxMessageEntity
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

data class RuleOverlap(val name: String, val action: String, val count: Int)
data class RuleSimulation(
    val scanned: Int,
    val matched: Int,
    val truncated: Boolean,
    val conflicts: List<RuleOverlap>,
    val changes: RuleSimulationChanges
)

data class RuleSimulationChanges(val disposition: Int, val category: Int, val urgency: Int)

/** Estimates changes in the local rule engine without changing persisted classifications. */
object RuleSimulator {
    suspend fun simulate(candidate: FilterRuleEntity, messages: List<InboxMessageEntity>,
        rules: List<FilterRuleEntity>, limit: Int = 10_000): RuleSimulation {
        require(limit > 0)
        val now = System.currentTimeMillis()
        val sample = messages.sortedByDescending { it.receivedAtMillis }.take(limit)
        val proposed = candidate.copy(isEnabled = true)
        val replaced = rules.firstOrNull { candidate.id != 0L && it.id == candidate.id }
        val afterRules = if (replaced == null) rules + proposed
            else rules.map { if (it.id == candidate.id) proposed else it }
        val others = rules.filter {
            it.isEnabled && (candidate.id == 0L || candidate.id != it.id) &&
                (!it.name.startsWith(CandidateClassification.RULE_PREFIX) || it.createdAtMillis <= now) &&
                (it.action != candidate.action ||
                    (it.action == RuleAction.ASSIGN_CATEGORY.name &&
                        CandidateClassification.ruleCategory(it) != CandidateClassification.ruleCategory(candidate)))
        }
        var matched = 0
        var dispositionChanges = 0
        var categoryChanges = 0
        var urgencyChanges = 0
        val overlaps = mutableMapOf<FilterRuleEntity, Int>()
        val coroutine = currentCoroutineContext()
        for (row in sample) {
            coroutine.ensureActive()
            val text = listOf(row.subject, row.body).filter { it.isNotBlank() }.joinToString(" ")
            val platform = MessagePlatform.fromNameOrDefault(row.platform)
            val matches = FilterEngine.matchesRule(candidate, row.sender, row.senderHandle, text, platform)
            val previouslyMatched = replaced?.takeIf { it.isEnabled }?.let {
                FilterEngine.matchesRule(it, row.sender, row.senderHandle, text, platform)
            } == true
            if (!matches && !previouslyMatched) continue
            if (matches) matched++
            fun evaluate(ruleSet: List<FilterRuleEntity>) = FilterEngine.evaluate(
                row.sender, row.senderHandle, row.subject, row.body, platform, ruleSet,
                isFocusActive = false, focusStrictMode = false, focusAllowUrgentVip = false,
                focusDistractionKeywords = emptySet()
            )
            val before = evaluate(rules)
            val after = evaluate(afterRules)
            if (before.priority != after.priority) dispositionChanges++
            if (CandidateClassification.assignedCategory(before.reason) !=
                CandidateClassification.assignedCategory(after.reason)) categoryChanges++
            if (before.urgentAlert != after.urgentAlert) urgencyChanges++
            if (!matches) continue
            for (other in others) {
                coroutine.ensureActive()
                if (FilterEngine.matchesRule(other, row.sender, row.senderHandle, text, platform))
                    overlaps[other] = (overlaps[other] ?: 0) + 1
            }
        }
        return RuleSimulation(sample.size, matched, messages.size > sample.size, overlaps.entries
            .sortedByDescending { it.value }.take(30).map { (rule, count) ->
                RuleOverlap(rule.name, RuleAction.fromNameOrDefault(rule.action).label, count)
            }, RuleSimulationChanges(dispositionChanges, categoryChanges, urgencyChanges))
    }
}
