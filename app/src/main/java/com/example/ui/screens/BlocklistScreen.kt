package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.FilterRuleEntity
import com.example.domain.MessagePlatform
import com.example.domain.MessagePriority
import com.example.domain.RuleAction
import com.example.domain.RuleTarget
import com.example.ui.components.PlatformPill
import com.example.ui.components.PriorityBadge
import com.example.ui.theme.LocalQuietBoxColors

private enum class BlocklistTypeTab(val label: String) {
    ALL("All Blocked"),
    KEYWORDS("Keywords"),
    SENDERS("Senders")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlocklistScreen(
    rules: List<FilterRuleEntity>,
    onAddBlocklistEntry: (
        target: RuleTarget,
        pattern: String,
        label: String,
        isRegex: Boolean,
        platformScope: MessagePlatform?,
        action: RuleAction
    ) -> Unit,
    onToggleRule: (FilterRuleEntity, Boolean) -> Unit,
    onDeleteRule: (FilterRuleEntity) -> Unit,
    onBulkSetEnabled: (Set<Long>, Boolean) -> Unit,
    onBulkDelete: (Set<Long>) -> Unit,
    onBuildExportJson: () -> String,
    onExportJsonToUri: (Uri, String, String) -> Unit,
    onOpenSmartRules: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalQuietBoxColors.current

    var entryTarget by remember { mutableStateOf(RuleTarget.KEYWORD) }
    var entryPattern by remember { mutableStateOf("") }
    var entryLabel by remember { mutableStateOf("") }
    var entryRegex by remember { mutableStateOf(false) }
    var entryPlatformScope by remember { mutableStateOf<MessagePlatform?>(null) }
    var entryAction by remember { mutableStateOf(RuleAction.BLOCK_DROP) }

    var selectedTab by remember { mutableStateOf(BlocklistTypeTab.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportJsonToUri(uri, onBuildExportJson(), "Exported blocklist JSON")
        }
    }

    val blockRules = remember(rules) {
        rules.filter {
            val action = RuleAction.fromNameOrDefault(it.action)
            action == RuleAction.BLOCK_DROP || action == RuleAction.MARK_SPAM
        }
    }

    val visibleRules = remember(blockRules, selectedTab, searchQuery) {
        blockRules.filter { rule ->
            val target = RuleTarget.fromNameOrDefault(rule.target)
            val tabOk = when (selectedTab) {
                BlocklistTypeTab.ALL -> true
                BlocklistTypeTab.KEYWORDS -> target == RuleTarget.KEYWORD
                BlocklistTypeTab.SENDERS -> target == RuleTarget.SENDER
            }
            val q = searchQuery.trim()
            val queryOk = if (q.isEmpty()) {
                true
            } else {
                rule.name.contains(q, ignoreCase = true) ||
                    rule.pattern.contains(q, ignoreCase = true)
            }
            tabOk && queryOk
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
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
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Blocklist",
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Text(
                                text = "${blockRules.count { it.isEnabled }} active keyword & sender blocks",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { exportJsonLauncher.launch("quietbox_blocklist.json") },
                                modifier = Modifier.testTag("export_blocklist_json_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FileDownload,
                                    contentDescription = "Export blocklist JSON"
                                )
                            }
                            TextButton(
                                onClick = onOpenSmartRules,
                                modifier = Modifier.testTag("open_smart_rules_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FilterAlt,
                                    contentDescription = "All Smart Rules",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.size(4.dp))
                                Text("Smart Rules")
                            }
                        }
                    }
                }

                // Add Keyword / Sender Card
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ext.cardBorder, RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Add to Blocklist",
                                style = MaterialTheme.typography.titleMedium
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = entryTarget == RuleTarget.KEYWORD,
                                    onClick = { entryTarget = RuleTarget.KEYWORD },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.TextFields,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text("Keyword") },
                                    modifier = Modifier.testTag("blocklist_target_keyword")
                                )
                                FilterChip(
                                    selected = entryTarget == RuleTarget.SENDER,
                                    onClick = { entryTarget = RuleTarget.SENDER },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.PersonOff,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text("Sender Name / #") },
                                    modifier = Modifier.testTag("blocklist_target_sender")
                                )
                            }

                            OutlinedTextField(
                                value = entryPattern,
                                onValueChange = { entryPattern = it },
                                label = {
                                    Text(
                                        if (entryTarget == RuleTarget.KEYWORD) {
                                            "Blocked keywords (comma-separated)"
                                        } else {
                                            "Sender name or phone number"
                                        }
                                    )
                                },
                                placeholder = {
                                    Text(
                                        if (entryTarget == RuleTarget.KEYWORD) {
                                            "e.g., giveaway, promo, loan"
                                        } else {
                                            "e.g., SpamCaller or +18005550199"
                                        }
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("blocklist_pattern_input")
                            )

                            OutlinedTextField(
                                value = entryLabel,
                                onValueChange = { entryLabel = it },
                                label = { Text("Label (optional)") },
                                placeholder = { Text("Auto-generated if left blank") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("blocklist_label_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = entryAction == RuleAction.BLOCK_DROP,
                                        onClick = { entryAction = RuleAction.BLOCK_DROP },
                                        label = { Text("Auto-Block") },
                                        modifier = Modifier.testTag("blocklist_action_block")
                                    )
                                    FilterChip(
                                        selected = entryAction == RuleAction.MARK_SPAM,
                                        onClick = { entryAction = RuleAction.MARK_SPAM },
                                        label = { Text("Mark Spam") },
                                        modifier = Modifier.testTag("blocklist_action_spam")
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Regex", style = MaterialTheme.typography.labelMedium)
                                    Spacer(Modifier.size(6.dp))
                                    Switch(
                                        checked = entryRegex,
                                        onCheckedChange = { entryRegex = it },
                                        modifier = Modifier.testTag("blocklist_regex_switch")
                                    )
                                }
                            }

                            // Platform scope horizontal strip
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = entryPlatformScope == null,
                                    onClick = { entryPlatformScope = null },
                                    label = { Text("All Apps") }
                                )
                                listOf(
                                    MessagePlatform.GOOGLE_MESSAGES,
                                    MessagePlatform.SAMSUNG_MESSAGES,
                                    MessagePlatform.TRUECALLER,
                                    MessagePlatform.WHATSAPP,
                                    MessagePlatform.INSTAGRAM,
                                    MessagePlatform.TELEGRAM
                                ).forEach { plat ->
                                    FilterChip(
                                        selected = entryPlatformScope == plat,
                                        onClick = {
                                            entryPlatformScope = if (entryPlatformScope == plat) null else plat
                                        },
                                        label = { Text(plat.shortLabel) }
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    onAddBlocklistEntry(
                                        entryTarget,
                                        entryPattern,
                                        entryLabel,
                                        entryRegex,
                                        entryPlatformScope,
                                        entryAction
                                    )
                                    entryPattern = ""
                                    entryLabel = ""
                                    entryRegex = false
                                },
                                enabled = entryPattern.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("blocklist_add_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.size(8.dp))
                                Text("Add to Blocklist")
                            }

                            if (entryTarget == RuleTarget.KEYWORD) {
                                Text(
                                    text = "Quick suggestions",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf("otp", "promo", "lottery", "loan", "crypto", "unsubscribe").forEach { kw ->
                                        SuggestionChip(
                                            onClick = {
                                                onAddBlocklistEntry(
                                                    RuleTarget.KEYWORD,
                                                    kw,
                                                    "Block \"$kw\"",
                                                    false,
                                                    entryPlatformScope,
                                                    RuleAction.BLOCK_DROP
                                                )
                                            },
                                            label = { Text("+ $kw") },
                                            modifier = Modifier.testTag("quick_block_chip_$kw")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Filter Tabs & Search
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BlocklistTypeTab.entries.forEach { tab ->
                                    FilterChip(
                                        selected = selectedTab == tab,
                                        onClick = { selectedTab = tab },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag("blocklist_tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    val visibleIds = visibleRules.map { it.id }.toSet()
                                    selectedIds = if (selectedIds == visibleIds && visibleIds.isNotEmpty()) {
                                        emptySet()
                                    } else {
                                        visibleIds
                                    }
                                },
                                modifier = Modifier.testTag("blocklist_select_all_button")
                            ) {
                                Icon(
                                    imageVector = if (selectedIds.isNotEmpty() &&
                                        selectedIds.size == visibleRules.size
                                    ) {
                                        Icons.Filled.CheckBox
                                    } else {
                                        Icons.Filled.CheckBoxOutlineBlank
                                    },
                                    contentDescription = "Select all blocklist entries"
                                )
                            }
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search blocked keywords or senders...") },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("blocklist_search_input")
                        )
                    }
                }

                // Bulk Action Bar when items selected
                item {
                    AnimatedVisibility(visible = selectedIds.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${selectedIds.size} selected",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(
                                        onClick = {
                                            onBulkSetEnabled(selectedIds, true)
                                            selectedIds = emptySet()
                                        }
                                    ) { Text("Enable") }
                                    TextButton(
                                        onClick = {
                                            onBulkSetEnabled(selectedIds, false)
                                            selectedIds = emptySet()
                                        }
                                    ) { Text("Pause") }
                                    TextButton(
                                        onClick = {
                                            onBulkDelete(selectedIds)
                                            selectedIds = emptySet()
                                        },
                                        modifier = Modifier.testTag("blocklist_bulk_delete_button")
                                    ) {
                                        Text("Remove", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                if (visibleRules.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Block,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "No blocklist entries match",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Add a keyword or sender above to automatically filter unwanted messages.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(items = visibleRules, key = { it.id }) { rule ->
                        val isSelected = rule.id in selectedIds
                        val action = RuleAction.fromNameOrDefault(rule.action)
                        val target = RuleTarget.fromNameOrDefault(rule.target)
                        val badgePriority = if (action == RuleAction.BLOCK_DROP) {
                            MessagePriority.BLOCKED
                        } else {
                            MessagePriority.SPAM
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else ext.cardBorder,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    selectedIds = if (isSelected) selectedIds - rule.id else selectedIds + rule.id
                                }
                                .testTag("blocklist_rule_card_${rule.id}"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = { checked ->
                                                selectedIds = if (checked) selectedIds + rule.id else selectedIds - rule.id
                                            }
                                        )
                                        Column {
                                            Text(
                                                text = rule.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = "${target.label} • ${rule.hitCount} blocked",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = rule.isEnabled,
                                        onCheckedChange = { onToggleRule(rule, it) },
                                        modifier = Modifier.testTag("blocklist_switch_${rule.id}")
                                    )
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (rule.isRegex) "REGEX: ${rule.pattern}" else rule.pattern,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PriorityBadge(priority = badgePriority)
                                        if (!rule.platformScope.isNullOrBlank()) {
                                            PlatformPill(platform = MessagePlatform.fromNameOrDefault(rule.platformScope))
                                        }
                                    }
                                    IconButton(
                                        onClick = { onDeleteRule(rule) },
                                        modifier = Modifier.testTag("blocklist_delete_${rule.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete blocklist rule",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
