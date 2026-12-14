package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import com.example.ui.components.QuietBoxFormInput
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.domain.CandidateClassification
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.FilterRuleEntity
import com.example.domain.MessagePlatform
import com.example.domain.MessagePriority
import com.example.domain.RuleAction
import com.example.domain.RuleTarget
import com.example.ui.components.PriorityBadge
import com.example.ui.theme.LocalQuietBoxColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FiltersScreen(
    rules: List<FilterRuleEntity>,
    categoryNames: Map<String, String> = emptyMap(),
    categoriesOnly: Boolean = false,
    onSaveRule: (
        name: String,
        target: RuleTarget,
        pattern: String,
        isRegex: Boolean,
        platformScope: MessagePlatform?,
        action: RuleAction
    ) -> Unit,
    onToggleRule: (FilterRuleEntity, Boolean) -> Unit,
    onDeleteRule: (FilterRuleEntity) -> Unit,
    onSimulate: suspend (FilterRuleEntity) -> com.example.domain.RuleSimulation,
    onNavigateBack: (() -> Unit)? = null,
    ruleChanges: List<com.example.data.local.FilterRuleChange> = emptyList(),
    onRollback: ((com.example.data.local.FilterRuleChange) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showCreateSheet by rememberSaveable { mutableStateOf(false) }
    var advanced by rememberSaveable { mutableStateOf(false) }
    val ruleConflicts = remember(rules) {
        val restrictive = rules.filter {
            it.isEnabled && it.action in setOf(RuleAction.BLOCK_DROP.name, RuleAction.MARK_SPAM.name)
        }
        buildMap<Long, String> {
            rules.filter { it.isEnabled && it.action == RuleAction.ALLOW_SENDER.name }.forEach { allow ->
                val blocking = restrictive.firstOrNull {
                    com.example.domain.FilterEngine.matchesRule(it, allow.pattern, allow.pattern, "",
                        com.example.domain.MessagePlatform.GOOGLE_MESSAGES)
                }
                if (blocking != null) {
                    put(allow.id, blocking.name)
                    put(blocking.id, blocking.name)
                }
            }
        }
    }
    var simulate by remember { mutableStateOf<FilterRuleEntity?>(null) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var selectedChange by remember { mutableStateOf<com.example.data.local.FilterRuleChange?>(null) }
    if (showHistory) AlertDialog(
        onDismissRequest = { showHistory = false },
        title = { Text(stringResource(R.string.finish_recent_rules)) },
        text = {
            LazyColumn(Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (ruleChanges.isEmpty()) item { Text(stringResource(R.string.finish_no_rule_history)) }
                items(ruleChanges, key = { it.id }) { change ->
                    val before = change.oldRule()
                    val after = change.newRule()
                    val action = when {
                        before == null -> "Added"
                        after == null -> "Removed"
                        after.isEnabled -> "Enabled"
                        else -> "Paused"
                    }
                    val latest = ruleChanges.firstOrNull { it.ruleId == change.ruleId }?.id == change.id
                    TextButton(onClick = { selectedChange = change; showHistory = false }, enabled = latest) {
                        Text("$action · ${(after ?: before)?.name.orEmpty()}")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { showHistory = false }) { Text(stringResource(R.string.polish_done)) } }
    )
    selectedChange?.let { change ->
        val before = change.oldRule()
        AlertDialog(
            onDismissRequest = { selectedChange = null },
            title = { Text("Undo this rule change?") },
            text = { Text(if (before == null) "Remove the newly added rule. Existing messages keep their current classification."
                else "Restore ${before.name} (${if (before.isEnabled) "enabled" else "paused"}). Existing messages keep their current classification.") },
            confirmButton = { TextButton(onClick = {
                selectedChange = null
                onRollback?.invoke(change)
            }) { Text("Undo rule change") } },
            dismissButton = { TextButton(onClick = { selectedChange = null }) { Text(stringResource(R.string.tutorial_cancel)) } }
        )
    }
    simulate?.let { rule ->
        RuleSimulationDialog(rule, onSimulate, onDismiss = { simulate = null })
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (!categoriesOnly) ExtendedFloatingActionButton(
                onClick = { showCreateSheet = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = "Add filter rule") },
                text = { Text(stringResource(R.string.finish_new_rule)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_filter_rule_fab")
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 12.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onNavigateBack != null) {
                                IconButton(
                                    onClick = onNavigateBack,
                                    modifier = Modifier.testTag("filters_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(R.string.qbc_back)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = if (!categoriesOnly) "Smart Filters"
                                        else stringResource(R.string.qb_category_assignment_rules),
                                    style = MaterialTheme.typography.headlineMedium
                                )
                                Text(
                                    text = if (!categoriesOnly)
                                        "${rules.count { it.isEnabled }} active local rules • Evaluated on-device"
                                    else stringResource(R.string.qb_category_assignment_rules_detail),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !advanced, onClick = { advanced = false }, label = { Text(stringResource(R.string.finish_basic)) })
                        FilterChip(selected = advanced, onClick = { advanced = true }, label = { Text(stringResource(R.string.finish_advanced)) })
                    }
                    if (advanced) Text("Dry-run rules and inspect overlapping actions without changing messages.",
                        style = MaterialTheme.typography.bodySmall)
                    if (advanced && onRollback != null) {
                        TextButton(onClick = { showHistory = true }) { Text(stringResource(R.string.finish_history)) }
                    }
                }
                if (categoriesOnly && rules.isEmpty()) {
                    item { Text(stringResource(R.string.qb_category_assignment_rules_empty)) }
                }
                items(items = rules, key = { it.id }) { rule ->
                    FilterRuleCard(
                        conflictWinner = ruleConflicts[rule.id],
                        rule = rule,
                        categoryName = CandidateClassification.savedRule(rule)?.categoryId?.let { categoryNames[it] },
                        onToggle = { enabled -> onToggleRule(rule, enabled) },
                        onDelete = { onDeleteRule(rule) },
                        onSimulate = if (advanced) ({ simulate = rule }) else null
                    )
                }
            }
        }
    }

    if (showCreateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var ruleName by rememberSaveable { mutableStateOf("") }
        var target by rememberSaveable { mutableStateOf(RuleTarget.KEYWORD) }
        var pattern by rememberSaveable { mutableStateOf("") }
        var isRegex by rememberSaveable { mutableStateOf(false) }
        var action by rememberSaveable { mutableStateOf(RuleAction.BLOCK_DROP) }

        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            sheetState = sheetState,
            modifier = Modifier.imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Create Custom Filter Rule",
                    style = MaterialTheme.typography.headlineSmall
                )

                QuietBoxFormInput(
                    value = ruleName,
                    onValueChange = { ruleName = it },
                    label = "Rule name",
                    hint = "e.g., VIP Client Urgent or Block Promo",
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rule_name_input")
                )

                Text("Action", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RuleAction.entries.filterNot { it == RuleAction.ASSIGN_CATEGORY }.forEach { item ->
                        FilterChip(
                            selected = action == item,
                            onClick = { action = item },
                            label = { Text(item.label) },
                            modifier = Modifier.testTag("rule_action_${item.name.lowercase()}")
                        )
                    }
                }

                Text("Match By", style = MaterialTheme.typography.labelLarge)
                if (action == RuleAction.ALLOW_SENDER) Text("Exact sender")
                else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(RuleTarget.KEYWORD, RuleTarget.SENDER).forEach { item ->
                        FilterChip(
                            selected = target == item,
                            onClick = { target = item },
                            label = { Text(item.label) },
                            modifier = Modifier.testTag("rule_target_${item.name.lowercase()}")
                        )
                    }
                }

                if (target != RuleTarget.PLATFORM) {
                    QuietBoxFormInput(
                        value = pattern,
                        onValueChange = { pattern = it },
                        label = if (action != RuleAction.ALLOW_SENDER && target == RuleTarget.KEYWORD) "Keywords (comma-separated)" else "Sender name or number",
                        hint = if (action != RuleAction.ALLOW_SENDER && target == RuleTarget.KEYWORD) "e.g., invoice, deadline, urgent" else "e.g., +1555 or PromoBot",
                        singleLine = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rule_pattern_input")
                    )

                    if (action != RuleAction.ALLOW_SENDER) Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Regular Expression (Regex)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Use RE2 patterns (up to 512 characters)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isRegex,
                            onCheckedChange = { isRegex = it },
                            modifier = Modifier.testTag("rule_regex_switch")
                        )
                    }
                }

                val exactAllow = action == RuleAction.ALLOW_SENDER
                val effectiveTarget = if (exactAllow) RuleTarget.EXACT_SENDER else target
                val effectivePattern = if (exactAllow) com.example.domain.normalizedSmsSender(pattern) else pattern.trim()
                val effectiveRegex = !exactAllow && isRegex
                val regexSupported = !effectiveRegex || com.example.domain.FilterEngine.supportsRuleRegex(effectivePattern)
                if (isRegex && pattern.isNotBlank() && !regexSupported) {
                    Text(stringResource(R.string.finish_expression), color = MaterialTheme.colorScheme.error)
                }
                if (advanced) TextButton(enabled = ruleName.isNotBlank() && effectivePattern.isNotBlank() && regexSupported,
                    onClick = {
                        simulate = FilterRuleEntity(name = ruleName.trim(), target = effectiveTarget.name,
                            pattern = effectivePattern, isRegex = effectiveRegex, action = action.name)
                    }) { Text(stringResource(R.string.finish_preview_impact)) }
                Button(
                    onClick = {
                        onSaveRule(
                            ruleName,
                            effectiveTarget,
                            effectivePattern,
                            effectiveRegex,
                            null,
                            action
                        )
                        showCreateSheet = false
                    },
                    enabled = ruleName.isNotBlank() && effectivePattern.isNotBlank() && regexSupported,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_rule_button")
                ) {
                    Text(stringResource(R.string.finish_save_filter))
                }
            }
        }
    }
}

@Composable
private fun FilterRuleCard(
    conflictWinner: String?,
    rule: FilterRuleEntity,
    categoryName: String?,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onSimulate: (() -> Unit)? = null
) {
    val ext = LocalQuietBoxColors.current
    val action = RuleAction.fromNameOrDefault(rule.action)
    val target = RuleTarget.fromNameOrDefault(rule.target)
    val review = CandidateClassification.savedRule(rule)

    val actionPriority = when (action) {
        RuleAction.PRIORITIZE_URGENT -> MessagePriority.URGENT
        RuleAction.BLOCK_DROP -> MessagePriority.BLOCKED
        RuleAction.MARK_SPAM -> MessagePriority.SPAM
        RuleAction.MUTE_DIGEST -> MessagePriority.DIGEST
        RuleAction.ASSIGN_CATEGORY, RuleAction.ALLOW_SENDER -> MessagePriority.NORMAL
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ext.cardBorder, RoundedCornerShape(18.dp))
            .testTag("filter_rule_card_${rule.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = when {
                            review == null -> rule.name
                            review.categoryId != null -> categoryName
                                ?: stringResource(R.string.qb_category_assignment_target_unknown, review.categoryId)
                            target == RuleTarget.EXACT_SENDER -> stringResource(R.string.qb_spam_exact_sender)
                            else -> stringResource(R.string.qb_spam_all_terms)
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = if (review != null) stringResource(R.string.qb_spam_rule_origin)
                            else "${target.label} • ${action.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = rule.isEnabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag("rule_switch_${rule.id}")
                )
            }

            conflictWinner?.let {
                Text(stringResource(R.string.qb_rule_allow_conflict, it), color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall)
            }
            onSimulate?.let { preview ->
                TextButton(onClick = preview) { Text(stringResource(R.string.finish_preview_impact)) }
                Text("Created: " + android.text.format.DateFormat.getDateFormat(androidx.compose.ui.platform.LocalContext.current)
                    .format(java.util.Date(rule.createdAtMillis)), style = MaterialTheme.typography.bodySmall)
            }
            if (rule.pattern.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = when {
                            review != null -> review.terms.joinToString(" · ")
                            !rule.isRegex -> rule.pattern
                            com.example.domain.FilterEngine.supportsRuleRegex(rule.pattern) -> "REGEX: ${rule.pattern}"
                            else -> "REGEX · inactive (unsupported): ${rule.pattern}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PriorityBadge(priority = actionPriority)

                    Text(
                        text = "${rule.hitCount} hits",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_rule_${rule.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete rule",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun RuleSimulationDialog(rule: FilterRuleEntity,
    simulate: suspend (FilterRuleEntity) -> com.example.domain.RuleSimulation, onDismiss: () -> Unit) {
    var result by remember(rule) { mutableStateOf<com.example.domain.RuleSimulation?>(null) }
    var error by remember(rule) { mutableStateOf<String?>(null) }
    androidx.compose.runtime.LaunchedEffect(rule) {
        try { result = simulate(rule) }
        catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            error = "Could not complete local preview."
        }
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.finish_rule_impact)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(rule.name, style = MaterialTheme.typography.titleMedium)
                val report = result
                if (report != null) {
                    Text("${report.matched} of ${report.scanned} messages match.")
                    Text(stringResource(R.string.qb_rule_preview_changes, report.changes.disposition,
                        report.changes.category, report.changes.urgency))
                    Text(stringResource(R.string.qb_rule_preview_scope), style = MaterialTheme.typography.bodySmall)
                    if (report.truncated) Text("Preview covers the latest 10,000 indexed messages.")
                    if (report.conflicts.isEmpty()) Text("No different-action overlaps in this sample.")
                    else {
                        Text("Potential overlaps with other active rules:")
                        report.conflicts.forEach { conflict -> Text("${conflict.name} · ${conflict.action} · ${conflict.count} messages") }
                    }
                } else if (error != null) Text(error.orEmpty()) else androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.polish_done)) } }
    )
}
