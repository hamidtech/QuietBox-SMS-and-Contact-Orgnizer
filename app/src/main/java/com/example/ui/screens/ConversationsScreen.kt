package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import com.example.domain.ConversationFlag
import com.example.data.local.InboxSwipe
import androidx.compose.foundation.background
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.domain.ConversationOrganization
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CategoryColor
import com.example.domain.SmsCategory
import com.example.ui.components.ContactAvatar
import com.example.ui.components.SmsAccessGuide
import com.example.ui.components.SmsNotificationAccess

import com.example.ui.ConversationIndex
import com.example.ui.ConversationPreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConversationsScreen(
    index: ConversationIndex?,
    minute: Long,
    unreadAtLaunch: Boolean,
    categoryAtLaunch: String?,
    leftSwipe: InboxSwipe,
    rightSwipe: InboxSwipe,
    onRead: (String) -> Unit,
    onDelete: (String, Boolean) -> Unit,
    onMove: (String, String?) -> Unit,
    organization: ConversationOrganization,
    onFlag: (String, ConversationFlag) -> Unit,
    onUnread: (String) -> Unit,
    categories: List<SmsCategory>,
    canRead: Boolean,
    isDefault: Boolean,
    onPermissionResult: () -> Unit,
    onOpenChat: (String) -> Unit,
    onSettings: () -> Unit
) {
    val role = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { onPermissionResult() }
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { onPermissionResult() }
    var search by rememberSaveable { mutableStateOf("") }
    var categoryId by rememberSaveable(categoryAtLaunch) { mutableStateOf(categoryAtLaunch) }
    val activeCategory = categories.firstOrNull { it.id == categoryId }
    val selectedId = if (categoryId == "spam") categoryId else activeCategory?.id
    val query = search.trim()
    val overrides = remember(organization.categoryOverrides, categories) {
        val ids = categories.map { it.id }.toSet()
        organization.categoryOverrides.filterValues { it in ids }
    }
    val searched by produceState<Pair<ConversationSearch, List<ConversationPreview>>?>(
        null, index, selectedId, query, overrides
    ) {
        if (query.isNotEmpty() && index != null) {
            delay(120)
            value = ConversationSearch(index, selectedId, query, overrides) to withContext(Dispatchers.Default) {
                index.search(selectedId, query, overrides)
            }
        }
    }
    val categoryPreviews = if (query.isEmpty()) remember(index, selectedId, overrides) { index?.categoryRows(selectedId, overrides) }
        else searched?.takeIf { it.first == ConversationSearch(index, selectedId, query, overrides) }?.second
    var archive by rememberSaveable { mutableStateOf(false) }
    var unreadOnly by rememberSaveable(unreadAtLaunch) { mutableStateOf(unreadAtLaunch) }
    var trashAddress by rememberSaveable { mutableStateOf<String?>(null) }
    var moveAddress by rememberSaveable { mutableStateOf<String?>(null) }
    val direction = LocalLayoutDirection.current
    val startToEnd = if (direction == LayoutDirection.Ltr) rightSwipe else leftSwipe
    val endToStart = if (direction == LayoutDirection.Ltr) leftSwipe else rightSwipe
    val counts = remember(index, categories, overrides, organization.archived, archive) {
        (listOf(null, "spam") + categories.map { it.id }).associateWith { id ->
            index?.categoryRows(id, overrides).orEmpty().sumOf {
                if ((it.key in organization.archived) == archive) it.unreadCount else 0
            }
        }
    }
    var menuKey by remember { mutableStateOf<String?>(null) }
    val previews = remember(categoryPreviews, organization, archive, unreadOnly) {
        val rows = if (!archive && !unreadOnly && organization.archived.isEmpty()) categoryPreviews
            else categoryPreviews?.filter { (it.key in organization.archived) == archive && (!unreadOnly || it.unread) }
        if (organization.pinned.isEmpty()) rows else rows?.sortedByDescending { it.key in organization.pinned }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Messages", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
            if (canRead && isDefault) {
                IconButton(onClick = { onOpenChat("") }) {
                    Icon(Icons.Default.Edit, contentDescription = "New message")
                }
            }
            IconButton(onClick = onSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Settings")
            }
        }
        if (!canRead || !isDefault) {
            SmsAccessGuide(isDefault, { role.launch(it) }, {
                permissions.launch(arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS, Manifest.permission.SEND_SMS))
            })
            return
        }
        SmsNotificationAccess(Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        OutlinedTextField(
            search, { search = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            label = { Text("Search conversations") }, singleLine = true,
            trailingIcon = if (search.isNotEmpty()) { { TextButton(onClick = { search = "" }) { Text("Clear") } } } else null
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedId == null && !unreadOnly && !archive,
                    onClick = { categoryId = null; unreadOnly = false; archive = false },
                    label = { CategoryLabel("All", counts[null] ?: 0) }
                )
            }
            item {
                FilterChip(selected = unreadOnly, onClick = { categoryId = null; unreadOnly = !unreadOnly },
                    label = { CategoryLabel("Unread", counts[null] ?: 0) })
            }
            item {
                FilterChip(
                    selected = categoryId == "spam", onClick = { categoryId = "spam"; unreadOnly = false },
                    label = { CategoryLabel("Spam", counts["spam"] ?: 0) }, colors = categoryChipColors(CategoryColor.AMBER)
                )
            }
            items(categories, key = { it.id }) { category ->
                FilterChip(
                    selected = activeCategory?.id == category.id,
                    onClick = { categoryId = category.id; unreadOnly = false },
                    label = { CategoryLabel(category.name, counts[category.id] ?: 0) }, colors = categoryChipColors(category.color)
                )
            }
            item {
                FilterChip(selected = archive, onClick = { archive = !archive }, label = { Text("Archived") })
            }
        }
        if (previews == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(28.dp))
            }
        } else if (previews.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (search.isBlank() && categoryId != "spam" && activeCategory == null) "No conversations yet" else "No matching conversations")
            }
        } else {
            LazyColumn(Modifier.fillMaxWidth()) {
                items(previews, key = { it.key }) { preview ->
                    val swipe = rememberUpdatedState<(InboxSwipe) -> Unit> { action ->
                        when (action) {
                            InboxSwipe.TRASH -> trashAddress = preview.address
                            InboxSwipe.READ -> onRead(preview.address)
                            InboxSwipe.OFF -> Unit
                        }
                    }
                    val state = rememberSwipeToDismissBoxState(confirmValueChange = { value ->
                        if (value == SwipeToDismissBoxValue.StartToEnd) swipe.value(startToEnd)
                        if (value == SwipeToDismissBoxValue.EndToStart) swipe.value(endToStart)
                        false
                    })
                    SwipeToDismissBox(
                        state = state,
                        enableDismissFromStartToEnd = startToEnd != InboxSwipe.OFF,
                        enableDismissFromEndToStart = endToStart != InboxSwipe.OFF,
                        backgroundContent = {
                            val leading = state.dismissDirection == SwipeToDismissBoxValue.StartToEnd
                            val action = if (leading) startToEnd else endToStart
                            Box(Modifier.fillMaxSize().background(if (action == InboxSwipe.TRASH)
                                MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer)
                                .padding(horizontal = 20.dp),
                                contentAlignment = if (leading) Alignment.CenterStart else Alignment.CenterEnd) {
                                Text(action.label)
                            }
                        }
                    ) {
                    Row(
                        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).combinedClickable(
                            onClick = { onOpenChat(preview.address) },
                            onLongClick = { menuKey = preview.key },
                            onLongClickLabel = "Conversation options"
                        )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ContactAvatar(
                            preview.name, preview.photoUri, Modifier.size(44.dp)
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(preview.name, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (preview.unread) FontWeight.Bold else FontWeight.Medium)
                            Text(preview.body.lineSequence().joinToString(" "), maxLines = 1,
                                overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(android.text.format.DateUtils.getRelativeTimeSpanString(
                            preview.time, maxOf(minute * 60_000, System.currentTimeMillis()), android.text.format.DateUtils.MINUTE_IN_MILLIS
                        ).toString(), style = MaterialTheme.typography.labelSmall)
                    }
                    }
                    Box {
                        DropdownMenu(menuKey == preview.key, onDismissRequest = { menuKey = null }) {
                            listOf(
                                Triple(ConversationFlag.PINNED, organization.pinned, "Pin" to "Unpin"),
                                Triple(ConversationFlag.MUTED, organization.muted, "Mute" to "Unmute"),
                                Triple(ConversationFlag.ARCHIVED, organization.archived, "Archive" to "Restore")
                            ).forEach { (flag, values, labels) ->
                                DropdownMenuItem(text = { Text(if (preview.key in values) labels.second else labels.first) }, onClick = {
                                    menuKey = null
                                    onFlag(preview.address, flag)
                                })
                            }
                            DropdownMenuItem(text = { Text("Move to category") }, onClick = {
                                menuKey = null; moveAddress = preview.address
                            })
                            DropdownMenuItem(text = { Text("Delete…") }, onClick = {
                                menuKey = null; trashAddress = preview.address
                            })
                            if (preview.unread) DropdownMenuItem(text = { Text("Mark read") }, onClick = {
                                menuKey = null; onRead(preview.address)
                            })
                            DropdownMenuItem(text = { Text("Mark unread") }, onClick = {
                                menuKey = null
                                onUnread(preview.address)
                            })
                        }
                    }
                    HorizontalDivider(Modifier.padding(start = 72.dp))
                }
            }
        }
    }
    trashAddress?.let { address ->
        AlertDialog(onDismissRequest = { trashAddress = null }, title = { Text("Move to Trash") },
            text = { Text("Choose what to remove from this conversation.") },
            confirmButton = { TextButton(onClick = { trashAddress = null; onDelete(address, false) }) { Text("Latest message") } },
            dismissButton = {
                Row {
                    TextButton(onClick = { trashAddress = null }) { Text("Cancel") }
                    TextButton(onClick = { trashAddress = null; onDelete(address, true) }) { Text("Whole conversation") }
                }
            })
    }
    moveAddress?.let { address ->
        AlertDialog(onDismissRequest = { moveAddress = null }, title = { Text("Move to category") },
            text = {
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    item { TextButton(onClick = { moveAddress = null; onMove(address, null) }) { Text("Automatic") } }
                    items(categories, key = { it.id }) { category ->
                        TextButton(onClick = { moveAddress = null; onMove(address, category.id) }) { Text(category.name) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { moveAddress = null }) { Text("Cancel") } })
    }

}

@Composable
private fun CategoryLabel(label: String, count: Int) {
    BadgedBox(badge = {
        if (count > 0) Badge { Text(if (count > 99) "99+" else count.toString()) }
    }) { Text(label, Modifier.padding(end = if (count > 0) 6.dp else 0.dp)) }
}

private data class ConversationSearch(val index: ConversationIndex?, val category: String?, val query: String, val overrides: Map<String, String>)
