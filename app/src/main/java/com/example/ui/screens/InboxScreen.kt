package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Edit
import androidx.compose.ui.platform.LocalContext
import com.example.data.sms.DeviceSms
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.data.local.InboxMessageEntity
import com.example.domain.InboxBucket
import com.example.domain.MessagePriority
import com.example.ui.InboxUiState

@Composable
fun InboxScreen(
    uiState: InboxUiState,
    onSelectBucket: (InboxBucket) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenPrivacy: () -> Unit,
    onSmsPermissionResult: () -> Unit,
    onCompose: (String) -> Unit,
    onReadSms: (Long?) -> Unit,
    onOutgoing: () -> Unit,
    onBlockSender: (InboxMessageEntity) -> Unit,
    onArchiveMessage: (InboxMessageEntity) -> Unit,
    onDeleteMessages: (List<Long>) -> Unit,
    onCategorizeMessages: (List<Long>, MessagePriority) -> Unit,
    onEnableAllSms: () -> Unit
) {
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        onSmsPermissionResult()
    }
    var notificationsGranted by remember { mutableStateOf<Boolean?>(null) }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsGranted = granted
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onSmsPermissionResult() }

    var explainRole by rememberSaveable { mutableStateOf(false) }
    var deleteIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var activeMessageId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showCategories by remember { mutableStateOf(false) }
    var showBuckets by remember { mutableStateOf(false) }
    val messages = uiState.visibleMessages
    val context = LocalContext.current
    val keywordActive = uiState.filterState.searchQuery.isNotBlank()

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("SMS", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            if (uiState.isDefaultSmsApp && uiState.hasReadSmsPermission) {
                TextButton(onClick = onOutgoing) { Text("Sent") }
                IconButton(onClick = { onCompose("") }) {
                    Icon(Icons.Filled.Edit, contentDescription = "New SMS")
                }
            }
            IconButton(onClick = onOpenPrivacy) {
                Icon(Icons.Filled.Settings, contentDescription = "Privacy settings")
            }
        }

        if (!uiState.isDefaultSmsApp || !uiState.hasReadSmsPermission) {
            Text("Choose QuietBox as the default SMS app to send, receive, and delete messages on this phone.")
            Button(onClick = { explainRole = true }, enabled = DeviceSms.roleIntent(context) != null) {
                Text("Set as default SMS app")
            }
            if (explainRole) {
                AlertDialog(
                    onDismissRequest = { explainRole = false },
                    title = { Text("Make QuietBox your SMS app?") },
                    text = { Text("QuietBox handles text SMS. Picture messages, MMS group messages and RCS are unsupported. SMS you delete here are removed from the phone.") },
                    confirmButton = {
                        TextButton(onClick = {
                            explainRole = false
                            DeviceSms.roleIntent(context)?.let(roleLauncher::launch)
                        }) { Text("Continue") }
                    },
                    dismissButton = { TextButton(onClick = { explainRole = false }) { Text("Cancel") } }
                )
            }
            return
        }

        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            !(notificationsGranted ?: (androidx.core.content.ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED))
        ) {
            TextButton(onClick = { notifications.launch(android.Manifest.permission.POST_NOTIFICATIONS) }) {
                Text("Enable SMS notifications")
            }
        }

        OutlinedTextField(
            value = uiState.filterState.searchQuery,
            onValueChange = onSearchQueryChange,
            label = { Text("Filter by keyword") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                if (keywordActive) TextButton(onClick = { onSearchQueryChange("") }) { Text("Clear") }
            }
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                TextButton(onClick = { showBuckets = true }) {
                    Text(uiState.filterState.selectedBucket?.label ?: "All SMS")
                }
                DropdownMenu(expanded = showBuckets, onDismissRequest = { showBuckets = false }) {
                    DropdownMenuItem(text = { Text("All SMS") }, onClick = {
                        showBuckets = false
                        onEnableAllSms()
                    })
                    InboxBucket.entries.forEach { bucket ->
                        DropdownMenuItem(
                            text = { Text("${bucket.label} (${uiState.bucketCounts[bucket] ?: 0})") },
                            onClick = {
                                showBuckets = false
                                onSelectBucket(bucket)
                            }
                        )
                    }
                }
            }
            Text(
                if (keywordActive) "${messages.size} matches" else "${messages.size} messages",
                style = MaterialTheme.typography.labelMedium
            )
        }

        if (keywordActive && messages.isNotEmpty()) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box {
                    OutlinedButton(onClick = { showCategories = true }) { Text("Move matches") }
                    DropdownMenu(expanded = showCategories, onDismissRequest = { showCategories = false }) {
                        MessagePriority.entries.forEach { priority ->
                            DropdownMenuItem(text = { Text(priority.label) }, onClick = {
                                showCategories = false
                                onCategorizeMessages(messages.map { it.id }, priority)
                            })
                        }
                    }
                }
                TextButton(onClick = { deleteIds = messages.map { it.id } }) { Text("Delete matches") }
            }
        }

        if (uiState.isSyncingSms) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (messages.isEmpty() && !uiState.isSyncingSms) {
            Text(
                if (keywordActive) "No SMS match this keyword." else "No SMS in this category.",
                Modifier.padding(vertical = 16.dp)
            )
        }

        LazyColumn(Modifier.weight(1f)) {
            items(messages, key = { it.id }) { message ->
                val preview = message.body.lineSequence().joinToString(" ") { it.trim() }
                val priority = MessagePriority.fromNameOrDefault(message.priority)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${message.sender} · $preview",
                        Modifier.weight(1f).heightIn(min = 48.dp).clickable { activeMessageId = message.id; onReadSms(message.externalSmsId) }
                            .wrapContentHeight(Alignment.CenterVertically),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = if (priority == MessagePriority.URGENT) MaterialTheme.typography.titleSmall
                            else MaterialTheme.typography.bodyMedium
                    )
                    IconButton(onClick = { activeMessageId = message.id; onReadSms(message.externalSmsId) }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Actions for ${message.sender}")
                    }
                }
                HorizontalDivider()
            }
        }
    }

    val activeMessage = messages.firstOrNull { it.id == activeMessageId }
    if (activeMessage != null) {
        AlertDialog(
            onDismissRequest = { activeMessageId = null },
            title = { Text(activeMessage.sender) },
            text = {
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    item { Text(activeMessage.body) }
                    items(MessagePriority.entries) { priority ->
                        TextButton(onClick = {
                            activeMessageId = null
                            onCategorizeMessages(listOf(activeMessage.id), priority)
                        }) { Text("Move to ${priority.label}") }
                    }
                    item {
                        if (DeviceSms.canSendTo(activeMessage.senderHandle)) {
                            TextButton(onClick = {
                                activeMessageId = null
                                onCompose(activeMessage.senderHandle)
                            }) { Text("Conversation & reply") }
                        }
                        TextButton(onClick = {
                            activeMessageId = null
                            onBlockSender(activeMessage)
                        }) { Text("Block sender") }
                        TextButton(onClick = {
                            activeMessageId = null
                            onArchiveMessage(activeMessage)
                        }) { Text("Archive") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    activeMessageId = null
                    deleteIds = listOf(activeMessage.id)
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { activeMessageId = null }) { Text("Close") } }
        )
    }

    if (deleteIds.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { deleteIds = emptyList() },
            title = { Text("Delete ${deleteIds.size} SMS from your phone?") },
            text = { Text("This permanently removes the selected messages from the phone’s SMS inbox.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteMessages(deleteIds)
                    deleteIds = emptyList()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteIds = emptyList() }) { Text("Cancel") } }
        )
    }
}
