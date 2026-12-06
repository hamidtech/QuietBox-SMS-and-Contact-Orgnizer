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
    onNavigateBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showCreateSheet by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (!categoriesOnly) ExtendedFloatingActionButton(
                onClick = { showCreateSheet = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = "Add filter rule") },
                text = { Text("New Rule") },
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
                                        contentDescription = "Back"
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

                if (categoriesOnly && rules.isEmpty()) {
                    item { Text(stringResource(R.string.qb_category_assignment_rules_empty)) }
                }
                items(items = rules, key = { it.id }) { rule ->
                    FilterRuleCard(
                        rule = rule,
                        categoryName = CandidateClassification.savedRule(rule)?.categoryId?.let { categoryNames[it] },
                        onToggle = { enabled -> onToggleRule(rule, enabled) },
                        onDelete = { onDeleteRule(rule) }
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        label = if (target == RuleTarget.KEYWORD) "Keywords (comma-separated)" else "Sender name or number",
                        hint = if (target == RuleTarget.KEYWORD) "e.g., invoice, deadline, urgent" else "e.g., +1555 or PromoBot",
                        singleLine = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rule_pattern_input")
                    )

                    Row(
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

                val regexSupported = !isRegex || com.example.domain.FilterEngine.supportsRuleRegex(pattern)
                if (isRegex && pattern.isNotBlank() && !regexSupported) {
                    Text("This expression is not supported.", color = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = {
                        onSaveRule(
                            ruleName,
                            target,
                            pattern,
                            isRegex,
                            null,
                            action
                        )
                        showCreateSheet = false
                    },
                    enabled = ruleName.isNotBlank() && pattern.isNotBlank() && regexSupported,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_rule_button")
                ) {
                    Text("Save Filter Rule")
                }
            }
        }
    }
}

@Composable
private fun FilterRuleCard(
    rule: FilterRuleEntity,
    categoryName: String?,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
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
        RuleAction.ASSIGN_CATEGORY -> MessagePriority.NORMAL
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
