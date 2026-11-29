package com.example.ui.components

import android.provider.Telephony
import android.text.format.DateFormat
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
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
    onDismiss: () -> Unit
) {
    var recipient by rememberSaveable(initialRecipient) { mutableStateOf(initialRecipient) }
    var body by rememberSaveable(initialRecipient, initialBody) { mutableStateOf(initialBody) }
    val contact = contacts.singleOrNull { entry -> entry.phones.any { DeviceSms.numberKey(it) == DeviceSms.numberKey(initialRecipient) } }
    val list = rememberLazyListState()
    val latest = history.firstOrNull()?.id
    LaunchedEffect(latest) { if (latest != null) list.scrollToItem(0) }
    val context = LocalContext.current

    Column(Modifier.fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDismiss, enabled = !sending) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(Modifier.weight(1f)) {
                Text(contact?.displayName ?: initialRecipient.ifEmpty { "New message" }, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleLarge)
                if (contact != null) {
                    Text(initialRecipient, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        HorizontalDivider()
        if (initialRecipient.isEmpty()) {
            OutlinedTextField(
                recipient, { recipient = it }, Modifier.fillMaxWidth().padding(16.dp),
                label = { Text("Phone number") }, enabled = !sending,
                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(), state = list, reverseLayout = true,
            verticalArrangement = Arrangement.spacedBy(7.dp), contentPadding = PaddingValues(16.dp)
        ) {
            items(history, key = { it.id }) { message ->
                val inbox = message.type == Telephony.Sms.MESSAGE_TYPE_INBOX
                val status = when (message.type) {
                    Telephony.Sms.MESSAGE_TYPE_INBOX -> ""
                    Telephony.Sms.MESSAGE_TYPE_SENT -> "Sent · "
                    Telephony.Sms.MESSAGE_TYPE_FAILED -> "Failed · "
                    Telephony.Sms.MESSAGE_TYPE_DRAFT -> "Draft · "
                    else -> "Sending · "
                }
                val date = Date(message.dateMillis)
                Box(Modifier.fillMaxWidth(), contentAlignment = if (inbox) Alignment.TopStart else Alignment.TopEnd) {
                    Column(Modifier.fillMaxWidth(.85f), horizontalAlignment = if (inbox) Alignment.Start else Alignment.End) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (inbox) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(message.body, Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                        }
                        Text(
                            status + DateFormat.getDateFormat(context).format(date) + " " + DateFormat.getTimeFormat(context).format(date),
                            Modifier.padding(horizontal = 4.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        if (error != null) Text(error, Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.error)
        if (initialRecipient.isBlank() || DeviceSms.canSendTo(initialRecipient)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(body, { body = it }, Modifier.weight(1f), label = { Text("Message") },
                    enabled = !sending, maxLines = 4)
                Button(enabled = !sending && DeviceSms.canSendTo(recipient.trim()) && body.isNotBlank(),
                    onClick = { onSend(recipient, body) { body = "" } }) { Text("Send SMS") }
            }
        } else {
            Text("This sender cannot receive replies.", Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall)
        }
    }
}
