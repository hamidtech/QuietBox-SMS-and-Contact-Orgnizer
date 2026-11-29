package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import com.example.domain.ConversationFlag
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
    var categoryId by rememberSaveable { mutableStateOf<String?>(null) }
    val activeCategory = categories.firstOrNull { it.id == categoryId }
    val selectedId = if (categoryId == "spam") categoryId else activeCategory?.id
    val query = search.trim()
    val searched by produceState<Pair<ConversationSearch, List<ConversationPreview>>?>(
        null, index, selectedId, query
    ) {
        if (query.isNotEmpty() && index != null) {
            delay(120)
            value = ConversationSearch(index, selectedId, query) to withContext(Dispatchers.Default) {
                index.search(selectedId, query)
            }
        }
    }
    val categoryPreviews = if (query.isEmpty()) index?.previews(selectedId)
        else searched?.takeIf { it.first == ConversationSearch(index, selectedId, query) }?.second
    var archive by rememberSaveable { mutableStateOf(false) }
    var unreadOnly by rememberSaveable { mutableStateOf(false) }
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
                    selected = categoryId != "spam" && activeCategory == null,
                    onClick = { categoryId = null }, label = { Text("All") }
                )
            }
            item {
                FilterChip(
                    selected = categoryId == "spam", onClick = { categoryId = "spam" },
                    label = { Text("Spam") }, colors = categoryChipColors(CategoryColor.AMBER)
                )
            }
            items(categories, key = { it.id }) { category ->
                FilterChip(
                    selected = activeCategory?.id == category.id,
                    onClick = { categoryId = category.id },
                    label = { Text(category.name) }, colors = categoryChipColors(category.color)
                )
            }
            item {
                FilterChip(selected = unreadOnly, onClick = { unreadOnly = !unreadOnly }, label = { Text("Unread") })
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
                    Row(
                        Modifier.fillMaxWidth().combinedClickable(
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
                            preview.time, System.currentTimeMillis(), android.text.format.DateUtils.MINUTE_IN_MILLIS
                        ).toString(), style = MaterialTheme.typography.labelSmall)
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
}

private data class ConversationSearch(val index: ConversationIndex?, val category: String?, val query: String)
