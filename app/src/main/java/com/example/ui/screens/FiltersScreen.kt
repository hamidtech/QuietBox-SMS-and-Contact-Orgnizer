package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.Science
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
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.FilterRuleEntity
import com.example.domain.FilterEvaluationResult
import com.example.domain.MessagePlatform
import com.example.domain.MessagePriority
import com.example.domain.RuleAction
import com.example.domain.RuleTarget
import com.example.ui.components.PlatformPill
import com.example.ui.components.PriorityBadge
import com.example.ui.theme.LocalQuietBoxColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FiltersScreen(
    rules: List<FilterRuleEntity>,
    evaluatePreview: (String, String, String, String, MessagePlatform) -> FilterEvaluationResult,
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
    var showCreateSheet by remember { mutableStateOf(false) }
    var showSandbox by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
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
                                        contentDescription = "Back to Blocklist"
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Smart Filters",
                                    style = MaterialTheme.typography.headlineMedium
                                )
                                Text(
                                    text = "${rules.count { it.isEnabled }} active local rules • Evaluated on-device",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(
                            onClick = { showSandbox = !showSandbox },
                            modifier = Modifier.testTag("toggle_filter_sandbox_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Science,
                                contentDescription = "Toggle live rule tester",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(if (showSandbox) "Hide Tester" else "Test Rules")
                        }
                    }
                }

                item {
                    AnimatedVisibility(visible = showSandbox) {
                        FilterSandboxCard(evaluatePreview = evaluatePreview)
                    }
                }

                items(items = rules, key = { it.id }) { rule ->
                    FilterRuleCard(
                        rule = rule,
                        onToggle = { enabled -> onToggleRule(rule, enabled) },
                        onDelete = { onDeleteRule(rule) }
                    )
                }
            }
        }
    }

    if (showCreateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var ruleName by remember { mutableStateOf("") }
        var target by remember { mutableStateOf(RuleTarget.KEYWORD) }
        var pattern by remember { mutableStateOf("") }
        var isRegex by remember { mutableStateOf(false) }
        var scopedPlatform by remember { mutableStateOf<MessagePlatform?>(null) }
        var action by remember { mutableStateOf(RuleAction.BLOCK_DROP) }

        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            sheetState = sheetState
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

                OutlinedTextField(
                    value = ruleName,
                    onValueChange = { ruleName = it },
                    label = { Text("Rule Name") },
                    placeholder = { Text("e.g., VIP Client Urgent or Block Promo") },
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
                    RuleAction.entries.forEach { item ->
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
                    RuleTarget.entries.forEach { item ->
                        FilterChip(
                            selected = target == item,
                            onClick = { target = item },
                            label = { Text(item.label) },
                            modifier = Modifier.testTag("rule_target_${item.name.lowercase()}")
                        )
                    }
                }

                if (target != RuleTarget.PLATFORM) {
                    OutlinedTextField(
                        value = pattern,
                        onValueChange = { pattern = it },
                        label = {
                            Text(
                                if (target == RuleTarget.KEYWORD) {
                                    "Keywords (comma-separated)"
                                } else {
                                    "Sender Name or Phone Pattern"
                                }
                            )
                        },
                        placeholder = {
                            Text(
                                if (target == RuleTarget.KEYWORD) {
                                    "e.g., invoice, deadline, urgent"
                                } else {
                                    "e.g., +1555 or PromoBot"
                                }
                            )
                        },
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
                                text = "Use advanced pattern matching",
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

                Text("Platform Scope", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = scopedPlatform == null,
                        onClick = { scopedPlatform = null },
                        label = { Text("All Platforms") }
                    )
                    MessagePlatform.entries.filter { it != MessagePlatform.OTHER }.forEach { plat ->
                        FilterChip(
                            selected = scopedPlatform == plat,
                            onClick = { scopedPlatform = plat },
                            label = { Text(plat.shortLabel) }
                        )
                    }
                }

                val canSave = ruleName.isNotBlank() &&
                    (target == RuleTarget.PLATFORM && scopedPlatform != null || pattern.isNotBlank())

                Button(
                    onClick = {
                        onSaveRule(
                            ruleName,
                            target,
                            if (target == RuleTarget.PLATFORM && pattern.isBlank()) {
                                scopedPlatform?.name.orEmpty()
                            } else {
                                pattern
                            },
                            isRegex,
                            scopedPlatform,
                            action
                        )
                        showCreateSheet = false
                    },
                    enabled = canSave,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSandboxCard(
    evaluatePreview: (String, String, String, String, MessagePlatform) -> FilterEvaluationResult
) {
    var testSender by remember { mutableStateOf("") }
    var testBody by remember { mutableStateOf("") }
    var testPlatform by remember { mutableStateOf(MessagePlatform.GOOGLE_MESSAGES) }

    val preview = remember(testSender, testBody, testPlatform) {
        evaluatePreview(testSender, testSender, "", testBody, testPlatform)
    }

    OutlinedCard(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Live Filter Sandbox",
                style = MaterialTheme.typography.titleMedium
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    MessagePlatform.GOOGLE_MESSAGES,
                    MessagePlatform.SAMSUNG_MESSAGES,
                    MessagePlatform.TRUECALLER,
                    MessagePlatform.WHATSAPP
                ).forEach { plat ->
                    FilterChip(
                        selected = testPlatform == plat,
                        onClick = { testPlatform = plat },
                        label = { Text(plat.shortLabel) }
                    )
                }
            }
            OutlinedTextField(
                value = testSender,
                onValueChange = { testSender = it },
                label = { Text("Sample Sender") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sandbox_sender_input")
            )
            OutlinedTextField(
                value = testBody,
                onValueChange = { testBody = it },
                label = { Text("Sample Message Text") },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sandbox_body_input")
            )
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Result",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = preview.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PriorityBadge(priority = preview.priority)
                }
            }
        }
    }
}

@Composable
private fun FilterRuleCard(
    rule: FilterRuleEntity,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val ext = LocalQuietBoxColors.current
    val action = RuleAction.fromNameOrDefault(rule.action)
    val target = RuleTarget.fromNameOrDefault(rule.target)

    val actionPriority = when (action) {
        RuleAction.PRIORITIZE_URGENT -> MessagePriority.URGENT
        RuleAction.BLOCK_DROP -> MessagePriority.BLOCKED
        RuleAction.MARK_SPAM -> MessagePriority.SPAM
        RuleAction.MUTE_DIGEST -> MessagePriority.DIGEST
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
                        text = rule.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${target.label} • ${action.label}",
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
                        text = if (rule.isRegex) "REGEX: ${rule.pattern}" else rule.pattern,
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
                    if (!rule.platformScope.isNullOrBlank()) {
                        PlatformPill(platform = MessagePlatform.fromNameOrDefault(rule.platformScope))
                    }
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
