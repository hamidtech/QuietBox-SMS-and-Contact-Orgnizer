package com.example.ui.screens

import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.ui.components.QuietBoxSearch
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Checkbox
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import com.example.ui.components.QuietBoxFormInput
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.annotation.DrawableRes
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.FilterRuleEntity
import com.example.data.local.PendingSmsDeletion
import com.example.domain.CandidateClassification
import com.example.domain.FilterEngine
import com.example.domain.MessagePlatform
import com.example.ui.components.QuietBoxControls
import com.example.domain.RuleAction
import com.example.domain.RuleTarget
import com.example.ui.components.PendingDeletionRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlocklistScreen(
    onBack: () -> Unit,
    rules: List<FilterRuleEntity>,
    onAddBlocklistEntry: (RuleTarget, String, String, Boolean, MessagePlatform?, RuleAction) -> Unit,
    onToggleRule: (FilterRuleEntity, Boolean) -> Unit,
    onDeleteRule: (FilterRuleEntity) -> Unit,
    onBulkSetEnabled: (Set<Long>, Boolean) -> Unit,
    onBulkDelete: (Set<Long>) -> Unit,
    onBuildExportJson: () -> String,
    onExportJsonToUri: (Uri, String, String) -> Unit,
    onOpenSmartRules: () -> Unit,
    pending: List<PendingSmsDeletion>,
    now: Long,
    onUndo: (String) -> Unit,
    onReviewSpam: () -> Unit,
    onShowSpam: () -> Unit,
    onManageSms: () -> Unit
) {
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var selected by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selecting by rememberSaveable { mutableStateOf(false) }
    var detailRuleId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingRuleDelete by remember { mutableStateOf<Set<Long>>(emptySet()) }
    fun clearSelection() {
        selected = emptySet()
        selecting = false
    }
    BackHandler(enabled = selecting) { clearSelection() }
    val blockRules = remember(rules, query) {
        rules.filter {
            it.action in listOf(RuleAction.BLOCK_DROP.name, RuleAction.MARK_SPAM.name) &&
                (displayBlockRuleName(it).contains(query.trim(), true) || it.pattern.contains(query.trim(), true))
        }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) onExportJsonToUri(uri, onBuildExportJson(), "Exported blocklist JSON")
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = QuietBoxControls.inset, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(QuietBoxControls.gap)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (selecting) clearSelection() else onBack() },
                    modifier = Modifier.size(QuietBoxControls.touch)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                }
                Text(stringResource(R.string.qb_cleanup), style = MaterialTheme.typography.headlineSmall)
            }
        }
        if (pending.isNotEmpty()) {
            item { Text(stringResource(R.string.finish_pending_delete), style = MaterialTheme.typography.titleMedium) }
            items(pending.groupBy { it.batchId }.values.toList(), key = { "pending-${it.first().batchId}" }) { batch ->
                PendingDeletionRow(batch, now, onUndo)
            }
        }
        item {
            Text(stringResource(R.string.finish_review_messages), Modifier.padding(top = 8.dp, bottom = 4.dp),
                style = MaterialTheme.typography.titleMedium)
            Card(shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                CleanupDestination(stringResource(R.string.finish_spam_inbox), stringResource(R.string.finish_spam_inbox_detail), R.drawable.qb_feature_spam, onShowSpam)
                HorizontalDivider(Modifier.padding(horizontal = QuietBoxControls.inset))
                CleanupDestination(stringResource(R.string.finish_scan_spam), stringResource(R.string.finish_scan_detail), R.drawable.qb_feature_review, onReviewSpam)
                HorizontalDivider(Modifier.padding(horizontal = QuietBoxControls.inset))
                CleanupDestination(stringResource(R.string.finish_manage_sms), stringResource(R.string.finish_manage_sms_detail), R.drawable.qb_feature_cleanup, onManageSms)
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(QuietBoxControls.gap)) {
                Icon(painterResource(R.drawable.qb_feature_blocklist), null, Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.finish_blocklist), style = MaterialTheme.typography.titleMedium)
                    Text("Rules for incoming SMS", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(onClick = { showAdd = true }) { Text(stringResource(R.string.finish_add_rule)) }
                IconButton(onClick = { export.launch("quietbox_blocklist.json") },
                    modifier = Modifier.size(QuietBoxControls.touch)) {
                    Icon(Icons.Filled.FileDownload, contentDescription = "Export blocklist")
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onOpenSmartRules) {
                    Icon(painterResource(R.drawable.qb_feature_smart_filters), null, Modifier.size(18.dp))
                    Text(stringResource(R.string.finish_all_rules), Modifier.padding(start = QuietBoxControls.gap))
                }
                if (!selecting && blockRules.isNotEmpty()) TextButton(onClick = { selecting = true }) { Text(stringResource(R.string.finish_select_rules)) }
            }
        }
        if (blockRules.isNotEmpty() || query.isNotBlank()) item {
            QuietBoxSearch(query, { query = it; clearSelection() }, "Search rules", Modifier.fillMaxWidth())
        }
        if (selecting) item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${selected.size} selected", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                TextButton(enabled = selected.isNotEmpty(), onClick = {
                    onBulkSetEnabled(selected, true)
                    clearSelection()
                }) { Text("Enable") }
                TextButton(enabled = selected.isNotEmpty(), onClick = {
                    onBulkSetEnabled(selected, false)
                    clearSelection()
                }) { Text("Disable") }
                IconButton(enabled = selected.isNotEmpty(), onClick = { pendingRuleDelete = selected }) {
                    Icon(Icons.Default.DeleteOutline, "Delete selected rules")
                }
            }
        }
        if (blockRules.isEmpty()) item {
            Text(if (query.isBlank()) "Add a rule to filter by sender or keyword." else "No rules match this search.",
                Modifier.padding(vertical = QuietBoxControls.gap), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(blockRules, key = { it.id }) { rule ->
            val title = displayBlockRuleName(rule)
            val checked = rule.id in selected
            val toggleSelection = { selected = if (checked) selected - rule.id else selected + rule.id }
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.medium) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 64.dp)
                        .combinedClickable(
                            onClick = { if (selecting) toggleSelection() else detailRuleId = rule.id },
                            onLongClickLabel = "Select rules",
                            onLongClick = { selecting = true; toggleSelection() }
                        )
                        .padding(start = QuietBoxControls.inset, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selecting) Checkbox(checked, onCheckedChange = { toggleSelection() })
                    Column(Modifier.weight(1f).padding(end = QuietBoxControls.gap)) {
                        Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyLarge)
                        Text(rule.pattern, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(if (rule.action == RuleAction.BLOCK_DROP.name) "Block matching SMS" else "Move matches to spam",
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    if (!selecting) {
                        Switch(rule.isEnabled, onCheckedChange = { onToggleRule(rule, it) },
                            modifier = Modifier.semantics { contentDescription = "Enable rule $title" })
                        IconButton(onClick = { pendingRuleDelete = setOf(rule.id) }) {
                            Icon(Icons.Default.DeleteOutline, "Delete rule $title")
                        }
                    }
                }
            }
        }
    }

    rules.firstOrNull { it.id == detailRuleId }?.let { rule ->
        AlertDialog(
            onDismissRequest = { detailRuleId = null },
            title = { Text(displayBlockRuleName(rule)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(QuietBoxControls.gap)) {
                    Text("Match", style = MaterialTheme.typography.labelLarge)
                    Text(rule.pattern)
                    Text(if (rule.action == RuleAction.BLOCK_DROP.name) "Block matching SMS" else "Move matches to spam")
                    Text(if (rule.isEnabled) "Rule enabled" else "Rule disabled",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = { TextButton(onClick = { detailRuleId = null }) { Text(stringResource(R.string.polish_done)) } }
        )
    }

    if (pendingRuleDelete.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { pendingRuleDelete = emptySet() },
            title = { Text(if (pendingRuleDelete.size == 1) "Delete rule?" else "Delete selected rules?") },
            text = { Text("Deleted rules stop filtering future messages.") },
            confirmButton = {
                TextButton(onClick = {
                    val ids = pendingRuleDelete
                    if (ids.size == 1) rules.firstOrNull { it.id in ids }?.let(onDeleteRule)
                    else onBulkDelete(ids)
                    pendingRuleDelete = emptySet()
                    clearSelection()
                }) { Text(stringResource(R.string.audit_notif_delete)) }
            },
            dismissButton = { TextButton(onClick = { pendingRuleDelete = emptySet() }) { Text(stringResource(R.string.tutorial_cancel)) } }
        )
    }

    if (showAdd) {
        ModalBottomSheet(onDismissRequest = { showAdd = false },
            modifier = Modifier.imePadding(), sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            var target by rememberSaveable { mutableStateOf(RuleTarget.KEYWORD) }
            var action by rememberSaveable { mutableStateOf(RuleAction.MARK_SPAM) }
            var pattern by rememberSaveable { mutableStateOf("") }
            var name by rememberSaveable { mutableStateOf("") }
            var regex by rememberSaveable { mutableStateOf(false) }
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Add blocklist rule", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(RuleTarget.KEYWORD, RuleTarget.SENDER).forEach {
                        FilterChip(target == it, { target = it }, { Text(it.label) })
                    }
                }
                QuietBoxFormInput(pattern, { pattern = it }, target.label, Modifier.fillMaxWidth(), singleLine = false)
                QuietBoxFormInput(name, { name = it }, "Rule name (optional)", Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(RuleAction.MARK_SPAM, RuleAction.BLOCK_DROP).forEach {
                        FilterChip(action == it, { action = it }, { Text(it.label) })
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Regular expression", Modifier.weight(1f))
                    Switch(regex, onCheckedChange = { regex = it })
                }
                val invalidRegex = regex && pattern.isNotBlank() && !FilterEngine.supportsRuleRegex(pattern.trim())
                if (invalidRegex) Text("Enter a supported regular expression.", color = MaterialTheme.colorScheme.error)
                val valid = pattern.isNotBlank() && !invalidRegex
                Button(
                    onClick = {
                        onAddBlocklistEntry(target, pattern, name, regex, null, action)
                        showAdd = false
                    },
                    enabled = valid, modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.finish_save_rule)) }
            }
        }
    }
}

private fun displayBlockRuleName(rule: FilterRuleEntity): String =
    if (rule.name.startsWith("${CandidateClassification.RULE_PREFIX} [")) "Spam review rule" else rule.name

@Composable
private fun CleanupDestination(title: String, detail: String, @DrawableRes icon: Int, onClick: () -> Unit) {
    Surface(onClick = onClick, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        ListItem(
            headlineContent = { Text(title) },
            supportingContent = { Text(detail) },
            leadingContent = { Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.primary) },
            trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) },
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        )
    }
}
