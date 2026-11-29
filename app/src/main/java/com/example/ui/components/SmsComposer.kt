package com.example.ui.components

import android.provider.Telephony
import android.text.format.DateFormat
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.sms.DeviceSms
import com.example.data.sms.DeviceSmsMessage
import com.example.domain.DeviceContact
import java.util.Date

@Composable
fun SmsComposer(
    initialRecipient: String,
    initialBody: String,
    history: List<DeviceSmsMessage>,
    contacts: List<DeviceContact>,
    sending: Boolean,
    error: String?,
    onSend: (String, String, () -> Unit) -> Unit,
    onLike: (DeviceSmsMessage) -> Unit,
    onDismiss: () -> Unit
) {
    var recipient by rememberSaveable(initialRecipient) { mutableStateOf(initialRecipient) }
    var body by rememberSaveable(initialRecipient, initialBody) { mutableStateOf(initialBody) }
    val contact = remember(contacts, initialRecipient) {
        contacts.singleOrNull { entry ->
            entry.phones.any { DeviceSms.numberKey(it) == DeviceSms.numberKey(initialRecipient) }
        }
    }
    val (messages, likes) = remember(history) {
        val incomingIds = history.asSequence().filter { it.isIncoming }.map { it.id }.toSet()
        val reactions = history.filter { !it.isFailed && it.reactionTo in incomingIds }
        val reactionIds = reactions.map { it.id }.toSet()
        history.filterNot { it.id in reactionIds } to reactions.associateBy { it.reactionTo }
    }
    val list = rememberLazyListState()
    val latest = messages.firstOrNull()?.id
    LaunchedEffect(latest) {
        if (latest != null) list.scrollToItem(0)
    }
    val context = LocalContext.current
    val dates = DateFormat.getDateFormat(context)
    val times = DateFormat.getTimeFormat(context)
    val colors = MaterialTheme.colorScheme
    val canReply = initialRecipient.isBlank() || DeviceSms.canSendTo(initialRecipient)

    // The activity's Scaffold applies the keyboard inset to this route.
    Surface(Modifier.fillMaxSize(), color = colors.surface) {
        Column {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(end = 16.dp, top = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss, enabled = !sending) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Surface(Modifier.size(36.dp), shape = CircleShape, color = colors.secondaryContainer) {
                    Box(contentAlignment = Alignment.Center) {
                        if (contact != null && contact.displayName.isNotBlank()) {
                            Text(contact.displayName.trim().take(1), style = MaterialTheme.typography.titleSmall)
                        } else {
                            Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        contact?.displayName ?: initialRecipient.ifBlank { "New message" },
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (initialRecipient.isNotBlank()) {
                        Text(
                            if (contact != null) initialRecipient else "SMS",
                            style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
                        )
                    }
                }
            }
            HorizontalDivider(color = colors.outlineVariant)
            if (initialRecipient.isBlank()) {
                OutlinedTextField(
                    recipient, { recipient = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    label = { Text("Phone number") }, enabled = !sending, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
            }
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(), state = list, reverseLayout = true,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                itemsIndexed(messages, key = { _, message -> message.id }) { index, message ->
                    val date = Date(message.dateMillis)
                    val day = dates.format(date)
                    val older = messages.getOrNull(index + 1)
                    if (older == null || dates.format(Date(older.dateMillis)) != day) {
                        Text(
                            day, Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant
                        )
                    }
                    val like = likes[message.id]
                    MessageBubble(
                        message, times.format(date), like,
                        onLike = if (!sending && like == null && message.isIncoming &&
                            message.body.isNotBlank() && DeviceSms.canSendTo(message.address)
                        ) ({ onLike(message) }) else null
                    )
                }
            }
            if (error != null) {
                Text(error, Modifier.padding(horizontal = 16.dp), color = colors.error, style = MaterialTheme.typography.bodySmall)
            }
            if (canReply) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom
                ) {
                    TextField(
                        body, { body = it }, Modifier.weight(1f),
                        placeholder = { Text("Message") },
                        enabled = !sending, maxLines = 4, shape = RoundedCornerShape(24.dp),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = colors.surfaceContainerHigh,
                            unfocusedContainerColor = colors.surfaceContainerHigh,
                            disabledContainerColor = colors.surfaceContainerHigh,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent
                        )
                    )
                    FilledIconButton(
                        enabled = !sending && DeviceSms.canSendTo(recipient.trim()) && body.isNotBlank(),
                        onClick = { onSend(recipient, body) { body = "" } },
                        modifier = Modifier.padding(bottom = 4.dp).size(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send SMS")
                    }
                }
            } else {
                Text("This sender cannot receive replies.", Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: DeviceSmsMessage,
    time: String,
    like: DeviceSmsMessage?,
    onLike: (() -> Unit)?
) {
    val colors = MaterialTheme.colorScheme
    val incoming = message.isIncoming
    val status = when (message.type) {
        Telephony.Sms.MESSAGE_TYPE_INBOX -> ""
        Telephony.Sms.MESSAGE_TYPE_SENT -> "Sent · "
        Telephony.Sms.MESSAGE_TYPE_FAILED -> "Failed · "
        Telephony.Sms.MESSAGE_TYPE_DRAFT -> "Draft · "
        else -> "Sending · "
    }
    val currentOnLike by rememberUpdatedState(onLike)
    val actions = if (onLike != null) Modifier
        .pointerInput(message.id) { detectTapGestures(onDoubleTap = { currentOnLike?.invoke() }) }
        .semantics {
            customActions = listOf(CustomAccessibilityAction("Like message by SMS") {
                currentOnLike?.invoke()
                true
            })
        } else Modifier
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = if (incoming) Alignment.TopStart else Alignment.TopEnd) {
        Column(
            Modifier.widthIn(max = minOf(maxWidth * .86f, 560.dp)),
            horizontalAlignment = if (incoming) Alignment.Start else Alignment.End
        ) {
            Surface(
                modifier = actions,
                shape = RoundedCornerShape(
                    topStart = 18.dp, topEnd = 18.dp,
                    bottomStart = if (incoming) 5.dp else 18.dp,
                    bottomEnd = if (incoming) 18.dp else 5.dp
                ),
                color = if (incoming) colors.surfaceContainerHigh else colors.primaryContainer,
                contentColor = if (incoming) colors.onSurface else colors.onPrimaryContainer
            ) {
                Text(
                    message.body, Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            Row(
                Modifier.padding(start = 3.dp, end = 3.dp, top = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                if (like != null) {
                    val label = if (like.type == Telephony.Sms.MESSAGE_TYPE_SENT) "Like sent" else "Sending like"
                    Surface(shape = CircleShape, color = colors.secondaryContainer) {
                        Text(
                            "👍", Modifier.padding(horizontal = 6.dp, vertical = 1.dp).semantics {
                                contentDescription = label
                            }, style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                Text(
                    status + time, style = MaterialTheme.typography.labelSmall,
                    color = if (message.isFailed) colors.error else colors.onSurfaceVariant
                )
            }
        }
    }
}
