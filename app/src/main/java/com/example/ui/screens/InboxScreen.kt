package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import com.example.data.local.InboxLayout
import com.example.data.local.SwipeDelete
import com.example.domain.DeviceContact
import com.example.ui.components.SmsAccessGuide
import kotlin.math.abs
import kotlin.math.roundToInt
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ExpandLess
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
    onEnableAllSms: () -> Unit,
    inboxLayout: InboxLayout,
    swipeDelete: SwipeDelete,
    contacts: List<DeviceContact>,
    onOpenContacts: () -> Unit
) {
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        onSmsPermissionResult()
    }
    val smsPermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        onSmsPermissionResult()
    }
    var notificationsGranted by remember { mutableStateOf<Boolean?>(null) }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsGranted = granted
    }

    var deleteIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var activeMessageId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showCategories by remember { mutableStateOf(false) }
    var showBuckets by remember { mutableStateOf(false) }
    val messages = uiState.visibleMessages
    val context = LocalContext.current
    val keywordActive = uiState.filterState.searchQuery.isNotBlank()
    var selected by remember(uiState.filterState) { mutableStateOf<Set<Long>>(emptySet()) }
    var selecting by remember(uiState.filterState) { mutableStateOf(false) }
    var expandedGroup by remember(uiState.filterState, inboxLayout) { mutableStateOf<String?>(null) }
    val selectedIds = messages.mapNotNull { it.id.takeIf(selected::contains) }
    val contactByNumber = remember(contacts) {
        contacts.flatMap { contact -> contact.phones.map { DeviceSms.numberKey(it) to contact } }
            .groupBy({ it.first }, { it.second }).mapNotNull { (number, matches) ->
                matches.distinctBy { it.id }.singleOrNull()?.let { number to it }
            }.toMap()
    }
    val displayLayout = if (keywordActive || selecting) InboxLayout.MESSAGE else inboxLayout
    val groups = remember(messages, displayLayout, contactByNumber) {
        messages.groupBy { sms ->
            val number = DeviceSms.numberKey(sms.senderHandle)
            when (displayLayout) {
                InboxLayout.MESSAGE -> "sms:${sms.id}"
                InboxLayout.NUMBER -> "number:$number"
                InboxLayout.CONTACT -> contactByNumber[number]?.let { "contact:${it.id}" } ?: "number:$number"
            }
        }
    }
    fun toggle(id: Long) {
        selecting = true
        selected = if (id in selected) selected - id else selected + id
    }
    fun closeSelection() {
        selecting = false
        selected = emptySet()
    }
    BackHandler(selecting) { closeSelection() }
    if (!uiState.isDefaultSmsApp || !uiState.hasReadSmsPermission) {
        SmsAccessGuide(
            isDefault = uiState.isDefaultSmsApp,
            onSetDefault = { roleLauncher.launch(it) },
            onAllowSms = {
                smsPermissions.launch(arrayOf(
                    android.Manifest.permission.READ_SMS,
                    android.Manifest.permission.RECEIVE_SMS,
                    android.Manifest.permission.SEND_SMS
                ))
            }
        )
        return
    }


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

        if (inboxLayout == InboxLayout.CONTACT && contacts.isEmpty()) {
            TextButton(onClick = onOpenContacts) { Text("Enable contact grouping") }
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

        if (messages.isNotEmpty() && (keywordActive || selecting)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = {
                    selecting = true
                    selected = if (selectedIds.size == messages.size) emptySet() else messages.map { it.id }.toSet()
                }) { Text(if (selectedIds.size == messages.size) "Deselect all" else "Select all") }
                if (selecting) {
                    Text("${selectedIds.size} selected", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                    TextButton(onClick = ::closeSelection) { Text("Done") }
                }
            }
            if (selecting) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        OutlinedButton(enabled = selectedIds.isNotEmpty(), onClick = { showCategories = true }) {
                            Text("Categorize")
                        }
                        DropdownMenu(expanded = showCategories, onDismissRequest = { showCategories = false }) {
                            MessagePriority.entries.forEach { priority ->
                                DropdownMenuItem(text = { Text(priority.label) }, onClick = {
                                    showCategories = false
                                    onCategorizeMessages(selectedIds, priority)
                                    closeSelection()
                                })
                            }
                        }
                    }
                    TextButton(enabled = selectedIds.isNotEmpty(), onClick = { deleteIds = selectedIds }) { Text("Delete selected") }
                }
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
            groups.forEach { (key, rows) ->
                val latest = rows.maxBy { it.receivedAtMillis }
                if (displayLayout != InboxLayout.MESSAGE) {
                    item(key) {
                        val contact = contactByNumber[DeviceSms.numberKey(latest.senderHandle)]
                            .takeIf { displayLayout == InboxLayout.CONTACT }
                        val name = contact?.displayName ?: latest.sender
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "$name · ${rows.size} SMS · ${latest.body.oneLine()}",
                                Modifier.weight(1f).heightIn(min = 52.dp)
                                    .combinedClickable(onClick = {
                                        if (displayLayout == InboxLayout.NUMBER && DeviceSms.canSendTo(latest.senderHandle)) {
                                            rows.filterNot { it.isRead }.forEach { onReadSms(it.externalSmsId) }
                                            onCompose(latest.senderHandle)
                                        } else {
                                            expandedGroup = if (expandedGroup == key) null else key
                                        }
                                    },
                                        onLongClick = { toggle(latest.id) })
                                    .wrapContentHeight(Alignment.CenterVertically),
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                            IconButton(onClick = { expandedGroup = if (expandedGroup == key) null else key }) {
                                Icon(
                                    if (expandedGroup == key) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = if (expandedGroup == key) "Collapse messages" else "Show individual messages"
                                )
                            }
                        }
                        HorizontalDivider()
                    }
                }
                if (displayLayout == InboxLayout.MESSAGE || expandedGroup == key) {
                    items(rows, key = { "message:${it.id}" }) { message ->
                        val open = {
                            if (selecting) toggle(message.id) else {
                                activeMessageId = message.id
                                onReadSms(message.externalSmsId)
                            }
                        }
                        SwipeSmsRow(
                            message, selecting, message.id in selected,
                            if (selecting) SwipeDelete.OFF else swipeDelete,
                            open, { toggle(message.id) }, { onDeleteMessages(listOf(message.id)) }
                        )
                    }
                }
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
                        }) { Text("Categorize as ${priority.label}") }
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
                        }) { Text("Archive in QuietBox") }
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
            text = { Text("These SMS will be removed from your phone after 5 minutes. You can restore them in Cleanup before then.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteMessages(deleteIds)
                    deleteIds = emptyList()
                    closeSelection()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteIds = emptyList() }) { Text("Cancel") } }
        )
    }
}


private fun String.oneLine(): String = lineSequence().joinToString(" ") { it.trim() }

@Composable
private fun SwipeSmsRow(
    message: InboxMessageEntity,
    selecting: Boolean,
    checked: Boolean,
    direction: SwipeDelete,
    onOpen: () -> Unit,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    var offset by remember(message.id, direction) { mutableFloatStateOf(0f) }
    val limit = with(LocalDensity.current) { 84.dp.toPx() }
    val drag = if (direction == SwipeDelete.OFF) Modifier else Modifier.pointerInput(direction, message.id, limit) {
        detectHorizontalDragGestures(
            onDragCancel = { offset = 0f },
            onDragEnd = {
                val remove = abs(offset) >= limit
                offset = 0f
                if (remove) onDelete()
            }
        ) { change, amount ->
            change.consume()
            val next = (offset + amount).coerceIn(-limit * 1.4f, limit * 1.4f)
            offset = when (direction) {
                SwipeDelete.LEFT -> next.coerceAtMost(0f)
                SwipeDelete.RIGHT -> next.coerceAtLeast(0f)
                SwipeDelete.BOTH -> next
                SwipeDelete.OFF -> 0f
            }
        }
    }
    Box(Modifier.fillMaxWidth()) {
        if (offset != 0f) {
            Text("Delete", Modifier.align(if (offset > 0) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 8.dp), color = MaterialTheme.colorScheme.error)
        }
        Row(
            Modifier.fillMaxWidth().then(drag).absoluteOffset { IntOffset(offset.roundToInt(), 0) }
                .background(MaterialTheme.colorScheme.background),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selecting) Checkbox(checked = checked, onCheckedChange = { onOpen() })
            Text(
                "${message.sender} · ${message.body.oneLine()}",
                Modifier.weight(1f).heightIn(min = 48.dp)
                    .combinedClickable(onClick = onOpen, onLongClick = onSelect)
                    .wrapContentHeight(Alignment.CenterVertically),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = if (MessagePriority.fromNameOrDefault(message.priority) == MessagePriority.URGENT)
                    MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium
            )
            if (!selecting) IconButton(onClick = onOpen) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Actions for ${message.sender}")
            }
        }
    }
    HorizontalDivider()
}
