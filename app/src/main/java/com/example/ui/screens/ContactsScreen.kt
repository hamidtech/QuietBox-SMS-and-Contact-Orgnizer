package com.example.ui.screens

import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.example.R
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoDelete
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Message
import com.example.data.sms.DeviceSms
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.ContactIssueFilter
import com.example.domain.ContactSourceBreakdown
import com.example.domain.DeviceContact
import com.example.domain.StaleInactivityThreshold
import com.example.ui.ContactsUiState
import com.example.ui.components.StaleCleanupSheet
import com.example.ui.components.openContactEditor
import androidx.compose.material.icons.filled.PersonAdd
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import com.example.ui.components.requestOrOpenPermissionSettings
import com.example.ui.theme.LocalQuietBoxColors
import com.example.util.PlatformIntents

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContactsScreen(
    uiState: ContactsUiState,
    onPermissionResult: () -> Unit,
    onRefresh: () -> Unit,
    onSelectIssueFilter: (ContactIssueFilter) -> Unit,
    onSelectSource: (String?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleSelect: (Long) -> Unit,
    onSelectAllVisible: () -> Unit,
    onSelectSourceIssueBulk: (String, ContactIssueFilter) -> Unit,
    onClearSelection: () -> Unit,
    onBulkEditSelected: (phonePrefix: String, organization: String, fallbackEmailDomain: String) -> Unit,
    onBulkDeleteSelected: (Set<Long>) -> Unit,
    onBlockContactSender: (DeviceContact) -> Unit,
    onOpenSms: (String) -> Unit,
    onLinkContacts: (DeviceContact, DeviceContact) -> Unit,
    onBuildExportJson: suspend () -> String,
    onExportJsonToUri: (Uri, String, String) -> Unit,
    onSelectStaleThreshold: (StaleInactivityThreshold) -> Unit,
    onToggleStaleChecklistItem: (Long) -> Unit,
    onSelectHighConfidenceStale: () -> Unit,
    onSelectAllStale: () -> Unit,
    onClearStaleSelection: () -> Unit,
    onBuildStaleBackupJson: suspend () -> String,
    onExecuteOneClickCleanup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ext = LocalQuietBoxColors.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onRefresh() }
    var sourceHealthExpanded by rememberSaveable { mutableStateOf(false) }
    var showBulkEditSheet by remember { mutableStateOf(false) }
    var deleteReview by remember { mutableStateOf<List<DeviceContact>?>(null) }
    val visibleIds = remember(uiState.visibleContacts) { uiState.visibleContacts.map { it.id }.toSet() }
    val allVisibleSelected = visibleIds.isNotEmpty() && uiState.selectedContactIds.containsAll(visibleIds)
    var showStaleCleanupSheet by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        onPermissionResult()
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) scope.launch {
            onExportJsonToUri(
                uri,
                onBuildExportJson(),
                "Saved contacts JSON export"
            )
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
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
                ContactsPermissionOnboarding(
                    onRequestPermission = {
                        requestOrOpenPermissionSettings(context, Manifest.permission.READ_CONTACTS) {
                            permissionLauncher.launch(arrayOf(Manifest.permission.READ_CONTACTS))
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 560.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 12.dp,
                        bottom = 36.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        ContactMergeSuggestions(uiState.allContacts, uiState.hasWritePermission,
                            onRequestWrite = {
                                requestOrOpenPermissionSettings(context, Manifest.permission.WRITE_CONTACTS) {
                                    permissionLauncher.launch(arrayOf(Manifest.permission.WRITE_CONTACTS))
                                }
                            }, onLink = onLinkContacts)
                    }
                    // Header
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Contact Cleaner",
                                    style = MaterialTheme.typography.headlineMedium
                                )
                                Text(
                                    text = "${uiState.dashboard.totalContacts} contacts across ${uiState.dashboard.sourceBreakdowns.size} source(s)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(onClick = { openContactEditor(context, null, "") }) {
                                    Icon(Icons.Filled.PersonAdd, "Add contact")
                                }
                                IconButton(
                                    onClick = {
                                        exportJsonLauncher.launch("quietbox_contacts.json")
                                    },
                                    modifier = Modifier.testTag("export_contacts_json_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.FileDownload,
                                        contentDescription = "Export contacts JSON"
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            if (!PlatformIntents.shareJsonFile(context, "QuietBox Contacts JSON", onBuildExportJson())) {
                                                android.widget.Toast.makeText(context, "Could not share contacts.", android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("share_contacts_json_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = "Share contacts JSON"
                                    )
                                }
                                IconButton(
                                    onClick = onRefresh,
                                    modifier = Modifier.testTag("refresh_contacts_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Refresh contacts"
                                    )
                                }
                            }
                        }
                    }

                    // Write permission prompt if user granted READ but not WRITE
                    if (!uiState.hasWritePermission) {
                        item {
                            Surface(
                                color = ext.spamContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Grant Write Contacts access to enable bulk edits & deletions.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.onSpamContainer,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    )
                                    TextButton(
                                        onClick = {
                                            requestOrOpenPermissionSettings(context, Manifest.permission.WRITE_CONTACTS) {
                                                permissionLauncher.launch(arrayOf(Manifest.permission.WRITE_CONTACTS))
                                            }
                                        }
                                    ) { Text("Grant") }
                                }
                            }
                        }
                    }

                    // Contact Health KPI Dashboard
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ContactDashboardKpi(
                                    title = "Total Contacts",
                                    count = uiState.dashboard.totalContacts,
                                    accent = MaterialTheme.colorScheme.primary,
                                    selected = uiState.issueFilter == ContactIssueFilter.ALL,
                                    onClick = { onSelectIssueFilter(ContactIssueFilter.ALL) },
                                    modifier = Modifier.weight(1f)
                                )
                                ContactDashboardKpi(
                                    title = "No Phone",
                                    count = uiState.dashboard.noPhoneCount,
                                    accent = ext.urgent,
                                    selected = uiState.issueFilter == ContactIssueFilter.NO_PHONE,
                                    onClick = { onSelectIssueFilter(ContactIssueFilter.NO_PHONE) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ContactDashboardKpi(
                                    title = "No Email",
                                    count = uiState.dashboard.noEmailCount,
                                    accent = ext.spam,
                                    selected = uiState.issueFilter == ContactIssueFilter.NO_EMAIL,
                                    onClick = { onSelectIssueFilter(ContactIssueFilter.NO_EMAIL) },
                                    modifier = Modifier.weight(1f)
                                )
                                ContactDashboardKpi(
                                    title = "No Phone & Email",
                                    count = uiState.dashboard.incompleteCount,
                                    accent = ext.focus,
                                    selected = uiState.issueFilter == ContactIssueFilter.INCOMPLETE,
                                    onClick = { onSelectIssueFilter(ContactIssueFilter.INCOMPLETE) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Stale Contact Scan & One-Click Cleanup Suggestion Banner
                    item {
                        val staleCount = uiState.staleReport.suggestions.size
                        val highConf = uiState.staleReport.highConfidenceCount
                        Surface(
                            color = ext.urgentContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ext.urgent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoDelete,
                                        contentDescription = "Stale contact scan",
                                        tint = ext.onUrgentContainer
                                    )
                                    Column {
                                        Text(
                                            text = "Stale Contact Scan (${uiState.staleReport.threshold.label})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = ext.onUrgentContainer
                                        )
                                        Text(
                                            text = if (staleCount > 0) {
                                                "$staleCount inactive candidate(s) • $highConf high-confidence"
                                            } else {
                                                "All contacts look active"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ext.onUrgentContainer.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                                Button(
                                    onClick = { showStaleCleanupSheet = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ext.urgent,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("open_stale_cleanup_button")
                                ) {
                                    Text("Cleanup")
                                }
                            }
                        }
                    }

                    // Sources Breakdown Dashboard
                    if (uiState.dashboard.sourceBreakdowns.isNotEmpty()) {
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, ext.cardBorder, RoundedCornerShape(18.dp)),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val summary = uiState.dashboard
                                    val hasIssues = summary.incompleteCount > 0 || summary.duplicateCount > 0
                                    Row(
                                        modifier = Modifier.fillMaxWidth().semantics {
                                            stateDescription = if (sourceHealthExpanded) "Expanded" else "Collapsed"
                                        }.clickable(role = Role.Button) { sourceHealthExpanded = !sourceHealthExpanded }
                                            .heightIn(min = 48.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("Source health", style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${summary.sourceBreakdowns.size} sources · ${summary.totalContacts} contacts",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                if (hasIssues) "${summary.incompleteCount} incomplete · ${summary.duplicateCount} possible duplicates"
                                                else "No incomplete or duplicate contacts found",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (hasIssues) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Icon(if (sourceHealthExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = null)
                                    }
                                    if (sourceHealthExpanded && uiState.selectedSourceKey != null) {
                                        TextButton(onClick = { onSelectSource(null) }) { Text("Show all sources") }
                                    }

                                    if (sourceHealthExpanded) uiState.dashboard.sourceBreakdowns.forEach { breakdown ->
                                        SourceBreakdownRow(
                                            breakdown = breakdown,
                                            isSelected = uiState.selectedSourceKey == breakdown.sourceKey,
                                            onFilterSource = {
                                                onSelectSource(
                                                    if (uiState.selectedSourceKey == breakdown.sourceKey) {
                                                        null
                                                    } else {
                                                        breakdown.sourceKey
                                                    }
                                                )
                                            },
                                            onBulkDecisionIncomplete = {
                                                onSelectSourceIssueBulk(
                                                    breakdown.sourceKey,
                                                    if (breakdown.incompleteCount > 0) {
                                                        ContactIssueFilter.INCOMPLETE
                                                    } else {
                                                        ContactIssueFilter.NO_EMAIL
                                                    }
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Filter Chips + Search + Select All
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ContactIssueFilter.entries.forEach { filter ->
                                    val count = when (filter) {
                                        ContactIssueFilter.ALL -> uiState.dashboard.totalContacts
                                        ContactIssueFilter.NO_PHONE -> uiState.dashboard.noPhoneCount
                                        ContactIssueFilter.NO_EMAIL -> uiState.dashboard.noEmailCount
                                        ContactIssueFilter.INCOMPLETE -> uiState.dashboard.incompleteCount
                                        ContactIssueFilter.DUPLICATES -> uiState.dashboard.duplicateCount
                                    }
                                    FilterChip(
                                        selected = uiState.issueFilter == filter,
                                        onClick = { onSelectIssueFilter(filter) },
                                        label = { Text("${filter.label} ($count)") },
                                        modifier = Modifier.testTag("contact_issue_${filter.name.lowercase()}")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = uiState.searchQuery,
                                    onValueChange = onSearchQueryChange,
                                    label = { Text("Search contacts", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    textStyle = MaterialTheme.typography.bodyMedium,
                                    shape = MaterialTheme.shapes.large,
                                    singleLine = true,
                                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (uiState.searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { onSearchQueryChange("") }) {
                                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("contacts_search_input")
                                )

                                IconButton(
                                    onClick = {
                                        if (allVisibleSelected
                                        ) {
                                            onClearSelection()
                                        } else {
                                            onSelectAllVisible()
                                        }
                                    },
                                    modifier = Modifier.testTag("contacts_select_all_button")
                                ) {
                                    Icon(
                                        imageVector = if (allVisibleSelected
                                        ) {
                                            Icons.Filled.CheckBox
                                        } else {
                                            Icons.Filled.CheckBoxOutlineBlank
                                        },
                                        contentDescription = "Select all visible contacts"
                                    )
                                }
                            }
                        }
                    }

                    // Bulk Action Toolbar
                    item {
                        AnimatedVisibility(visible = uiState.selectedContactIds.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("contacts_bulk_toolbar")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${uiState.selectedContactIds.size} contact(s) selected",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        TextButton(onClick = onClearSelection) {
                                            Text("Clear")
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Button(
                                            onClick = { showBulkEditSheet = true },
                                            modifier = Modifier.testTag("contacts_bulk_edit_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.size(6.dp))
                                            Text("Bulk Edit")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                exportJsonLauncher.launch("quietbox_contacts_selected.json")
                                            },
                                            modifier = Modifier.testTag("contacts_bulk_export_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.FileDownload,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.size(6.dp))
                                            Text("Export JSON")
                                        }
                                        Button(
                                            onClick = { deleteReview = uiState.allContacts.filter { it.id in uiState.selectedContactIds } },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.error
                                            ),
                                            modifier = Modifier.testTag("contacts_bulk_delete_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteSweep,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.size(6.dp))
                                            Text("Bulk Remove")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.isLoading) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    } else if (uiState.visibleContacts.isEmpty()) {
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
                                        imageVector = Icons.Filled.Contacts,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Text(
                                        text = "No matching contacts found",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Try switching your issue or source filter, or refresh device contacts.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(items = uiState.visibleContacts, key = { it.id }) { contact ->
                            val isSelected = contact.id in uiState.selectedContactIds
                            ContactCleanerCard(
                                contact = contact,
                                isSelected = isSelected,
                                onToggleSelect = { onToggleSelect(contact.id) },
                                onEdit = { openContactEditor(context, contact, "") },
                                onBlockSender = { onBlockContactSender(contact) },
                                onOpenSms = onOpenSms
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBulkEditSheet) {
        BulkEditContactsSheet(
            selectedCount = uiState.selectedContactIds.size,
            onDismiss = { showBulkEditSheet = false },
            onApply = { prefix, org, domain ->
                onBulkEditSelected(prefix, org, domain)
                showBulkEditSheet = false
            }
        )
    }

    if (showStaleCleanupSheet) {
        StaleCleanupSheet(
            report = uiState.staleReport,
            checkedIds = uiState.staleCheckedIds,
            hasWritePermission = uiState.hasWritePermission,
            onSelectThreshold = onSelectStaleThreshold,
            onToggleItem = onToggleStaleChecklistItem,
            onSelectHighConfidence = onSelectHighConfidenceStale,
            onSelectAll = onSelectAllStale,
            onClearSelection = onClearStaleSelection,
            onBuildBackupJson = onBuildStaleBackupJson,
            onBackupJsonToUri = onExportJsonToUri,
            onExecuteCleanup = onExecuteOneClickCleanup,
            onDismiss = { showStaleCleanupSheet = false }
        )
    }

    deleteReview?.let { contacts ->
        val hidden = contacts.filterNot { it.id in visibleIds }
        var includeHidden by remember(contacts) { mutableStateOf(false) }
        val confirmed = contacts.filter { includeHidden || it.id in visibleIds }
        AlertDialog(
            onDismissRequest = { deleteReview = null },
            title = { Text(stringResource(R.string.qb_review_contacts)) },
            text = {
                Column {
                    Text("${contacts.size - hidden.size} visible · ${hidden.size} hidden by filters")
                    if (hidden.isNotEmpty()) {
                        Row(
                            Modifier.toggleable(value = includeHidden, role = Role.Checkbox, onValueChange = { includeHidden = it }),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = includeHidden, onCheckedChange = null)
                            Text(stringResource(R.string.qb_include_hidden))
                        }
                    }
                    LazyColumn(Modifier.heightIn(max = 240.dp)) {
                        items(confirmed, key = { it.id }) { contact ->
                            Column(Modifier.padding(vertical = 6.dp)) {
                                Text(contact.displayName)
                                Text(contact.sourceDisplayLabel, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = confirmed.isNotEmpty(),
                    onClick = {
                        deleteReview = null
                        onBulkDeleteSelected(confirmed.map { it.id }.toSet())
                    },
                    modifier = Modifier.testTag("confirm_bulk_delete_contacts")
                ) { Text("Permanently remove ${confirmed.size}", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteReview = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ContactsPermissionOnboarding(
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = CircleShape,
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Contacts,
                    contentDescription = "Contacts Cleaner",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = "Contact Cleaner & Source Audit",
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Inspect contacts across Google, Samsung, Device, and SIM sources locally. Find contacts missing emails or phone numbers, bulk edit or remove clutter, and export clean JSON backups.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onRequestPermission,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("grant_contacts_permission_button")
        ) {
            Text("Enable Local Contacts Access")
        }
    }
}

@Composable
private fun ContactDashboardKpi(
    title: String,
    count: Int,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalQuietBoxColors.current
    Card(
        modifier = modifier
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accent else ext.cardBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$count",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
    }
}

@Composable
private fun SourceBreakdownRow(
    breakdown: ContactSourceBreakdown,
    isSelected: Boolean,
    onFilterSource: () -> Unit,
    onBulkDecisionIncomplete: () -> Unit
) {
    Surface(
        onClick = onFilterSource,
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "${breakdown.sourceLabel} (${breakdown.totalCount})",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${breakdown.noPhoneCount} no phone • ${breakdown.noEmailCount} no email • ${breakdown.incompleteCount} empty",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (breakdown.incompleteCount > 0 || breakdown.noEmailCount > 0) {
                TextButton(
                    onClick = onBulkDecisionIncomplete,
                    modifier = Modifier.testTag("source_bulk_select_${breakdown.category.name.lowercase()}")
                ) {
                    Text(
                        if (breakdown.incompleteCount > 0) "Select Empty" else "Select No Email"
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContactCleanerCard(
    contact: DeviceContact,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onEdit: () -> Unit,
    onBlockSender: () -> Unit,
    onOpenSms: (String) -> Unit
) {
    val ext = LocalQuietBoxColors.current
    var chooseNumber by remember { mutableStateOf(false) }
    val numbers = contact.phones.filter(DeviceSms::canSendTo).distinctBy(DeviceSms::numberKey)
    if (chooseNumber) {
        AlertDialog(
            onDismissRequest = { chooseNumber = false },
            title = { Text(contact.displayName) },
            text = { Column { numbers.forEach { number ->
                TextButton(onClick = { chooseNumber = false; onOpenSms(number) }) { Text(number) }
            } } },
            confirmButton = { TextButton(onClick = { chooseNumber = false }) { Text("Cancel") } }
        )
    }
    val initial = contact.displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "?"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else ext.cardBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onToggleSelect)
            .testTag("contact_card_${contact.id}"),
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
                    modifier = Modifier.weight(1f).toggleable(
                        value = isSelected, role = Role.Checkbox, onValueChange = { onToggleSelect() }
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(checked = isSelected, onCheckedChange = null)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = contact.displayName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = contact.sourceDisplayLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row {
                    IconButton(
                        onClick = onBlockSender,
                        modifier = Modifier.testTag("contact_block_${contact.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Block,
                            contentDescription = "Add contact to message blocklist",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (numbers.isNotEmpty()) {
                        IconButton(onClick = {
                            if (numbers.size == 1) onOpenSms(numbers.first()) else chooseNumber = true
                        }) { Icon(Icons.Filled.Message, contentDescription = "Message ${contact.displayName}") }
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("contact_edit_${contact.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit contact",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (contact.hasPhone || contact.hasEmail) {
                Column(
                    modifier = Modifier.padding(start = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (contact.hasPhone) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Phone,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = contact.phones.joinToString(", "),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    if (contact.hasEmail) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Email,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = contact.emails.joinToString(", "),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            if (contact.issueTags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    contact.issueTags.forEach { tag ->
                        val (bg, fg) = when (tag) {
                            "No Phone" -> ext.urgentContainer to ext.onUrgentContainer
                            "No Email" -> ext.spamContainer to ext.onSpamContainer
                            else -> ext.focusContainer to ext.onFocusContainer
                        }
                        Surface(color = bg, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = fg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BulkEditContactsSheet(
    selectedCount: Int,
    onDismiss: () -> Unit,
    onApply: (phonePrefix: String, organization: String, fallbackEmailDomain: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var phonePrefix by remember { mutableStateOf("") }
    var organization by remember { mutableStateOf("") }
    var emailDomain by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Text("Bulk Edit $selectedCount Contact(s)", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Leave any field blank to keep existing values unchanged.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = phonePrefix,
                onValueChange = { phonePrefix = it },
                label = { Text("Prepend Country Code (if missing +)") },
                placeholder = { Text("e.g., +1") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bulk_edit_prefix_input")
            )
            OutlinedTextField(
                value = organization,
                onValueChange = { organization = it },
                label = { Text("Set Organization / Tag") },
                placeholder = { Text("e.g., Acme Corp") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bulk_edit_org_input")
            )
            OutlinedTextField(
                value = emailDomain,
                onValueChange = { emailDomain = it },
                label = { Text("Fill Missing Emails With Domain") },
                placeholder = { Text("e.g., company.com") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bulk_edit_domain_input")
            )

            Button(
                onClick = { onApply(phonePrefix, organization, emailDomain) },
                enabled = phonePrefix.isNotBlank() || organization.isNotBlank() || emailDomain.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("bulk_edit_apply_button")
            ) {
                Text("Apply Bulk Changes")
            }
        }
    }
}
