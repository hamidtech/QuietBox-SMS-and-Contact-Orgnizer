package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.FilterRuleEntity
import com.example.data.local.PendingSmsDeletion
import com.example.domain.MessagePlatform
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
    val blockRules = remember(rules, query) {
        rules.filter {
            it.action in listOf(RuleAction.BLOCK_DROP.name, RuleAction.MARK_SPAM.name) &&
                (it.name.contains(query.trim(), true) || it.pattern.contains(query.trim(), true))
        }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) onExportJsonToUri(uri, onBuildExportJson(), "Exported blocklist JSON")
    }

    LazyColumn(
        Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("Back") }
                Text("Cleanup", style = MaterialTheme.typography.headlineSmall)
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onShowSpam) { Text("Spam inbox") }
                TextButton(onClick = onReviewSpam) { Text("Scan for Persian spam") }
            }
        }
        if (pending.isNotEmpty()) {
            item { Text("Pending deletions", style = MaterialTheme.typography.titleMedium) }
            items(pending.groupBy { it.batchId }.values.toList(), key = { it.first().batchId }) { batch ->
                PendingDeletionRow(batch, now, onUndo)
            }
        }
        item { TextButton(onClick = onManageSms) { Text("Manage individual SMS") } }
        item { HorizontalDivider() }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Blocklist", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Button(onClick = { showAdd = true }) { Text("Add rule") }
                IconButton(onClick = { export.launch("quietbox_blocklist.json") }) {
                    Icon(Icons.Filled.FileDownload, contentDescription = "Export blocklist")
                }
            }
        }
        item {
            OutlinedTextField(
                query, { query = it; selected = emptySet() }, Modifier.fillMaxWidth(),
                label = { Text("Search rules") }, singleLine = true
            )
        }
        if (selected.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${selected.size} selected")
                    TextButton(onClick = { onBulkSetEnabled(selected, true); selected = emptySet() }) { Text("Enable") }
                    TextButton(onClick = { onBulkSetEnabled(selected, false); selected = emptySet() }) { Text("Disable") }
                    TextButton(onClick = { onBulkDelete(selected); selected = emptySet() }) { Text("Delete") }
                }
            }
        }
        if (blockRules.isEmpty()) item { Text("No matching rules.") }
        items(blockRules, key = { it.id }) { rule ->
            val checked = rule.id in selected
            val toggleSelection = { selected = if (checked) selected - rule.id else selected + rule.id }
            Row(
                Modifier.fillMaxWidth()
                    .combinedClickable(onClick = {
                        if (selected.isEmpty()) onToggleRule(rule, !rule.isEnabled) else toggleSelection()
                    }, onLongClick = toggleSelection)
                    .padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(if (checked) "✓ ${rule.name}" else rule.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(rule.pattern, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                }
                Switch(rule.isEnabled, onCheckedChange = { onToggleRule(rule, it) })
                IconButton(onClick = { onDeleteRule(rule); selected = selected - rule.id }) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete rule ${rule.name}")
                }
            }
            HorizontalDivider()
        }
        item { TextButton(onClick = onOpenSmartRules) { Text("All filter rules") } }
    }

    if (showAdd) {
        ModalBottomSheet(onDismissRequest = { showAdd = false }) {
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
                OutlinedTextField(pattern, { pattern = it }, Modifier.fillMaxWidth(), label = { Text(target.label) })
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Rule name (optional)") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(RuleAction.MARK_SPAM, RuleAction.BLOCK_DROP).forEach {
                        FilterChip(action == it, { action = it }, { Text(it.label) })
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Regular expression", Modifier.weight(1f))
                    Switch(regex, onCheckedChange = { regex = it })
                }
                val valid = pattern.isNotBlank() && (!regex || runCatching { Regex(pattern) }.isSuccess)
                Button(
                    onClick = {
                        onAddBlocklistEntry(target, pattern, name, regex, null, action)
                        showAdd = false
                    },
                    enabled = valid, modifier = Modifier.fillMaxWidth()
                ) { Text("Save rule") }
            }
        }
    }
}
