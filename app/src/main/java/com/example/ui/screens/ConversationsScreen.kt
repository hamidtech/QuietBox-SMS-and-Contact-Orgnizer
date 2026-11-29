package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import com.example.data.local.InboxMessageEntity
import com.example.data.sms.DeviceSms
import com.example.data.sms.DeviceSmsMessage
import com.example.domain.DeviceContact
import com.example.domain.CategoryColor
import com.example.domain.MessagePriority
import com.example.domain.SmsCategory
import com.example.domain.SmsCategoryMatcher
import com.example.ui.components.ContactAvatar
import com.example.domain.PersianSpamModel
import com.example.ui.components.SmsAccessGuide

private data class Preview(
    val address: String,
    val name: String,
    val body: String,
    val time: Long,
    val unread: Boolean,
    val spam: Boolean = false
)

@Composable
fun ConversationsScreen(
    messages: List<InboxMessageEntity>,
    outgoing: List<DeviceSmsMessage>,
    contacts: List<DeviceContact>,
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
    val matcher = remember(activeCategory) { activeCategory?.let(::SmsCategoryMatcher) }
    val contactsByNumber = remember(contacts) {
        contacts.flatMap { contact -> contact.phones.map { DeviceSms.numberKey(it) to contact } }
            .groupBy({ it.first }, { it.second }).mapValues { (_, matches) ->
                matches.maxWithOrNull(compareBy<DeviceContact> { it.isStarred }.thenBy { it.photoUri != null })
            }
    }
    val previews = remember(messages, outgoing, contactsByNumber, search, categoryId, matcher) {
        val needle = PersianSpamModel.normalize(search.trim())
        val candidates = messages.map {
            Preview(it.senderHandle, it.sender, it.body, it.receivedAtMillis, !it.isRead, it.priority == MessagePriority.SPAM.name)
        } + outgoing.map {
            Preview(it.address, it.address, it.body, it.dateMillis, false)
        }
        candidates.groupBy { DeviceSms.numberKey(it.address) }
            .mapNotNull { (number, sms) ->
                val latest = sms.maxBy { it.time }
                val categoryMatches = when {
                    categoryId == "spam" -> sms.filter { it.spam }
                    matcher != null -> sms.filter { matcher.matches(it.address, it.body) }
                    else -> sms
                }
                if (categoryMatches.isEmpty()) return@mapNotNull null
                val name = contactsByNumber[number]?.displayName ?: sms.firstOrNull { it.name.isNotBlank() && it.name != it.address }?.name
                    ?: latest.address.ifBlank { "Unknown sender" }
                if (needle.isNotEmpty() && !PersianSpamModel.normalize(name).contains(needle) &&
                    !number.contains(needle) && sms.none { PersianSpamModel.normalize(it.body).contains(needle) }
                ) null else categoryMatches.maxBy { it.time }.copy(name = name, unread = sms.any { it.unread })
            }.sortedByDescending { it.time }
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
        }
        if (previews.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (search.isBlank() && categoryId != "spam" && activeCategory == null) "No conversations yet" else "No matching conversations")
            }
        } else {
            LazyColumn(Modifier.fillMaxWidth()) {
                items(previews, key = { DeviceSms.numberKey(it.address) }) { preview ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onOpenChat(preview.address) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ContactAvatar(
                            preview.name, contactsByNumber[DeviceSms.numberKey(preview.address)]?.photoUri, Modifier.size(44.dp)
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
                    HorizontalDivider(Modifier.padding(start = 72.dp))
                }
            }
        }
    }
}
