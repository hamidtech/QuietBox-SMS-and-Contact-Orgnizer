package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.ReportGmailerrorred
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.local.InboxMessageEntity
import com.example.domain.InboxBucket
import com.example.domain.MessagePlatform
import com.example.domain.MessagePriority
import com.example.ui.InboxUiState
import com.example.ui.components.PlatformPill
import com.example.ui.components.PriorityBadge
import com.example.ui.theme.LocalQuietBoxColors
import com.example.util.PlatformIntents
import java.util.Date

@Composable
fun InboxScreen(
    uiState: InboxUiState,
    onSelectBucket: (InboxBucket) -> Unit,
    onSelectPlatform: (MessagePlatform?) -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenCapture: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenFocusTab: () -> Unit,
    onSmsPermissionResult: () -> Unit,
    onSyncSms: () -> Unit,
    onMarkPriority: (InboxMessageEntity, MessagePriority) -> Unit,
    onBlockSender: (InboxMessageEntity) -> Unit,
    onArchiveMessage: (InboxMessageEntity) -> Unit,
    onDeleteMessage: (InboxMessageEntity) -> Unit,
    onShowToastMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val ext = LocalQuietBoxColors.current

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onSmsPermissionResult()
    }

    val requestSmsPermissions: () -> Unit = {
        smsPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.READ_SMS,
                Manifest.permission.RECEIVE_SMS
            )
        )
    }

    DisposableEffect(lifecycleOwner, uiState.hasReadSmsPermission) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && !uiState.hasReadSmsPermission) {
                val grantedNow = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_SMS
                ) == PackageManager.PERMISSION_GRANTED
                if (grantedNow) {
                    onSmsPermissionResult()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onOpenCapture,
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Import message"
                    )
                },
                text = { Text("Import") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("inbox_import_fab")
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "QuietBox",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = when {
                                uiState.hasReadSmsPermission && uiState.hasReceiveSmsPermission ->
                                    "Direct SMS triage • Live shield"
                                uiState.hasReadSmsPermission ->
                                    "Direct SMS inbox sync active"
                                else ->
                                    "Direct SMS & local triage"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (uiState.hasReadSmsPermission) {
                            Surface(
                                onClick = onSyncSms,
                                enabled = !uiState.isSyncingSms,
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.testTag("sync_sms_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (uiState.isSyncingSms) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.Sync,
                                            contentDescription = "Sync SMS inbox",
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = if (uiState.isSyncingSms) "Syncing" else "Sync SMS",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = onOpenPrivacy,
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.testTag("privacy_shield_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = "Local privacy status",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Local",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        IconButton(
                            onClick = onToggleSearch,
                            modifier = Modifier.testTag("inbox_search_toggle")
                        ) {
                            Icon(
                                imageVector = if (uiState.filterState.showSearchBar) {
                                    Icons.Filled.Close
                                } else {
                                    Icons.Filled.Search
                                },
                                contentDescription = "Search messages"
                            )
                        }
                    }
                }

                // Direct SMS Permission Card (when READ_SMS or RECEIVE_SMS is not yet granted)
                AnimatedVisibility(visible = !uiState.hasReadSmsPermission || !uiState.hasReceiveSmsPermission) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 10.dp)
                            .testTag("sms_permission_banner_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Sms,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (!uiState.hasReadSmsPermission) {
                                            "Read & Filter Device SMS Directly"
                                        } else {
                                            "Enable Live Incoming SMS Shield"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = if (!uiState.hasReadSmsPermission) {
                                            "Automatically reads your SMS inbox and filters incoming texts locally—no manual paste needed."
                                        } else {
                                            "Allow Receive SMS so QuietBox catches and filters new incoming texts in real time."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Button(
                                onClick = requestSmsPermissions,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("enable_sms_access_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Sms,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    if (!uiState.hasReadSmsPermission) {
                                        "Enable Direct SMS Access"
                                    } else {
                                        "Allow Live Incoming SMS"
                                    }
                                )
                            }
                        }
                    }
                }

                // Active Focus Shield Banner
                AnimatedVisibility(visible = uiState.isFocusActive) {
                    val mins = uiState.focusRemainingSeconds / 60
                    val secs = uiState.focusRemainingSeconds % 60
                    Surface(
                        onClick = onOpenFocusTab,
                        color = ext.focusContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 10.dp)
                            .testTag("inbox_focus_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Shield,
                                    contentDescription = "Focus Shield active",
                                    tint = ext.onFocusContainer
                                )
                                Column {
                                    Text(
                                        text = "Focus Shield Active",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ext.onFocusContainer
                                    )
                                    Text(
                                        text = "Distraction keywords blocked • Tap to manage",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.onFocusContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Text(
                                text = String.format("%02d:%02d", mins, secs),
                                style = MaterialTheme.typography.titleMedium,
                                color = ext.onFocusContainer
                            )
                        }
                    }
                }

                // Search bar
                AnimatedVisibility(visible = uiState.filterState.showSearchBar) {
                    OutlinedTextField(
                        value = uiState.filterState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Search sender, keyword, or filter rule...") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (uiState.filterState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 10.dp)
                            .testTag("inbox_search_input")
                    )
                }

                // Triage Bucket Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InboxBucket.entries.forEach { bucket ->
                        val count = uiState.bucketCounts[bucket] ?: 0
                        val selected = uiState.filterState.selectedBucket == bucket
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectBucket(bucket) },
                            label = {
                                Text(
                                    text = if (count > 0) "${bucket.label} ($count)" else bucket.label
                                )
                            },
                            modifier = Modifier.testTag("bucket_chip_${bucket.name.lowercase()}")
                        )
                    }
                }

                // Platform Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.filterState.selectedPlatform == null,
                        onClick = { onSelectPlatform(null) },
                        label = { Text("All Apps") },
                        modifier = Modifier.testTag("platform_filter_all")
                    )
                    MessagePlatform.entries.filter { it != MessagePlatform.OTHER }.forEach { platform ->
                        FilterChip(
                            selected = uiState.filterState.selectedPlatform == platform,
                            onClick = {
                                onSelectPlatform(
                                    if (uiState.filterState.selectedPlatform == platform) null else platform
                                )
                            },
                            label = { Text(platform.shortLabel) },
                            modifier = Modifier.testTag("platform_filter_${platform.name.lowercase()}")
                        )
                    }
                }

                // Message List or Empty State
                if (uiState.visibleMessages.isEmpty()) {
                    val hasAnyMessages = uiState.bucketCounts.values.sum() > 0
                    InboxEmptyState(
                        hasAnyMessages = hasAnyMessages,
                        selectedBucket = uiState.filterState.selectedBucket,
                        hasReadSmsPermission = uiState.hasReadSmsPermission,
                        isSyncingSms = uiState.isSyncingSms,
                        onRequestSmsPermission = requestSmsPermissions,
                        onSyncSms = onSyncSms,
                        onOpenCapture = onOpenCapture,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 8.dp,
                            bottom = 92.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = uiState.visibleMessages,
                            key = { it.id }
                        ) { message ->
                            MessageTriageCard(
                                message = message,
                                onMarkPriority = { priority -> onMarkPriority(message, priority) },
                                onBlockSender = { onBlockSender(message) },
                                onArchive = { onArchiveMessage(message) },
                                onDelete = { onDeleteMessage(message) },
                                onReplyOrOpen = {
                                    val platform = MessagePlatform.fromNameOrDefault(message.platform)
                                    val recipient = message.senderHandle.ifBlank { message.sender }
                                    val launched = when {
                                        platform.supportsSmsReply && recipient.any { it.isDigit() } -> {
                                            PlatformIntents.openSmsReply(context, recipient)
                                        }
                                        platform == MessagePlatform.TRUECALLER && recipient.any { it.isDigit() } -> {
                                            PlatformIntents.openDialer(context, recipient)
                                        }
                                        else -> {
                                            PlatformIntents.launchPlatformApp(context, platform)
                                        }
                                    }
                                    if (!launched) {
                                        onShowToastMessage("${platform.displayName} is not installed on this device")
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageTriageCard(
    message: InboxMessageEntity,
    onMarkPriority: (MessagePriority) -> Unit,
    onBlockSender: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onReplyOrOpen: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalQuietBoxColors.current
    val platform = MessagePlatform.fromNameOrDefault(message.platform)
    val priority = MessagePriority.fromNameOrDefault(message.priority)
    var expanded by remember { mutableStateOf(false) }

    val timeLabel = remember(message.receivedAtMillis) {
        DateFormat.format("MMM d • h:mm a", Date(message.receivedAtMillis)).toString()
    }

    val borderColor = if (priority == MessagePriority.URGENT) {
        ext.urgent.copy(alpha = 0.55f)
    } else {
        ext.cardBorder
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable { expanded = !expanded }
            .testTag("message_card_${message.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlatformPill(platform = platform)
                    PriorityBadge(priority = priority)
                }
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = message.sender,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (message.senderHandle.isNotBlank() && message.senderHandle != message.sender) {
                    Text(
                        text = message.senderHandle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (message.subject.isNotBlank()) {
                Text(
                    text = message.subject,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = message.body,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = if (expanded) 20 else 3,
                overflow = TextOverflow.Ellipsis
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = message.filterReason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (priority != MessagePriority.URGENT) {
                        IconButton(
                            onClick = { onMarkPriority(MessagePriority.URGENT) },
                            modifier = Modifier.testTag("mark_urgent_${message.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PriorityHigh,
                                contentDescription = "Mark urgent",
                                tint = ext.urgent
                            )
                        }
                    } else {
                        IconButton(
                            onClick = { onMarkPriority(MessagePriority.NORMAL) },
                            modifier = Modifier.testTag("mark_clean_${message.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MarkEmailRead,
                                contentDescription = "Move to clean inbox",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (priority != MessagePriority.SPAM) {
                        IconButton(
                            onClick = { onMarkPriority(MessagePriority.SPAM) },
                            modifier = Modifier.testTag("mark_spam_${message.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ReportGmailerrorred,
                                contentDescription = "Mark as spam",
                                tint = ext.spam
                            )
                        }
                    }

                    if (priority != MessagePriority.BLOCKED) {
                        IconButton(
                            onClick = onBlockSender,
                            modifier = Modifier.testTag("block_sender_${message.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Block,
                                contentDescription = "Block sender permanently",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = if (priority == MessagePriority.BLOCKED || priority == MessagePriority.SPAM) {
                            onDelete
                        } else {
                            onArchive
                        },
                        modifier = Modifier.testTag("archive_or_delete_${message.id}")
                    ) {
                        Icon(
                            imageVector = if (priority == MessagePriority.BLOCKED || priority == MessagePriority.SPAM) {
                                Icons.Filled.DeleteOutline
                            } else {
                                Icons.Filled.Archive
                            },
                            contentDescription = "Archive or delete message",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                TextButton(
                    onClick = onReplyOrOpen,
                    modifier = Modifier.testTag("handoff_open_${message.id}")
                ) {
                    val hasDigits = message.senderHandle.ifBlank { message.sender }.any { it.isDigit() }
                    val icon = when {
                        platform == MessagePlatform.TRUECALLER && hasDigits -> Icons.Filled.Call
                        platform.supportsSmsReply && hasDigits -> Icons.AutoMirrored.Filled.Reply
                        else -> Icons.Filled.OpenInNew
                    }
                    val label = when {
                        platform == MessagePlatform.TRUECALLER && hasDigits -> "Dial"
                        platform.supportsSmsReply && hasDigits -> "Reply SMS"
                        else -> "Open ${platform.shortLabel}"
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(label)
                }
            }
        }
    }
}

@Composable
private fun InboxEmptyState(
    hasAnyMessages: Boolean,
    selectedBucket: InboxBucket,
    hasReadSmsPermission: Boolean,
    isSyncingSms: Boolean,
    onRequestSmsPermission: () -> Unit,
    onSyncSms: () -> Unit,
    onOpenCapture: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_inbox),
            contentDescription = "Calm filtered inbox illustration",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .height(176.dp)
                .clip(RoundedCornerShape(22.dp))
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = if (hasAnyMessages) {
                "No ${selectedBucket.label.lowercase()} messages"
            } else {
                "Your inbox is calm and clear"
            },
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = when {
                hasAnyMessages ->
                    "Messages triaged into ${selectedBucket.label} will appear here automatically."
                !hasReadSmsPermission ->
                    "Enable SMS access to read and filter your device SMS inbox directly—blocking spam and prioritizing urgent alerts 100% locally."
                else ->
                    "Sync your device SMS inbox to inspect and filter existing texts, or new incoming SMS will be triaged automatically."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        if (!hasAnyMessages && !hasReadSmsPermission) {
            Button(
                onClick = onRequestSmsPermission,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_state_enable_sms_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Sms,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text("Enable Direct SMS Access")
            }
            Spacer(Modifier.height(6.dp))
            TextButton(
                onClick = onOpenCapture,
                modifier = Modifier.testTag("empty_state_import_button")
            ) {
                Text("Or Import / Paste Message")
            }
        } else if (!hasAnyMessages && hasReadSmsPermission) {
            Button(
                onClick = onSyncSms,
                enabled = !isSyncingSms,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_state_sync_sms_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Sync,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text(if (isSyncingSms) "Syncing Device SMS..." else "Sync Device SMS")
            }
            Spacer(Modifier.height(6.dp))
            TextButton(
                onClick = onOpenCapture,
                modifier = Modifier.testTag("empty_state_import_button")
            ) {
                Text("Or Import / Paste Message")
            }
        } else {
            Button(
                onClick = onOpenCapture,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_state_import_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text("Import or Paste Message")
            }
        }
    }
}
