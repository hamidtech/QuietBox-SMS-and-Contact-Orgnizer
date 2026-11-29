package com.example.ui.components

import android.provider.Telephony
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.sms.DeviceSms
import com.example.data.sms.DeviceSmsMessage
import java.util.Date

@Composable
fun SmsComposer(
    initialRecipient: String,
    initialBody: String,
    history: List<DeviceSmsMessage>,
    sending: Boolean,
    error: String?,
    onSend: (String, String, () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var recipient by rememberSaveable(initialRecipient) { mutableStateOf(initialRecipient) }
    var body by rememberSaveable(initialBody) { mutableStateOf(initialBody) }
    val historyState = rememberLazyListState()
    val newestSmsId = history.firstOrNull()?.id
    LaunchedEffect(newestSmsId) {
        if (newestSmsId != null) historyState.scrollToItem(0)
    }
    AlertDialog(
        onDismissRequest = { if (!sending) onDismiss() },
        title = { Text(if (initialRecipient.isEmpty()) "New SMS" else "SMS conversation") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = recipient,
                    onValueChange = { recipient = it },
                    label = { Text("Phone number") },
                    enabled = !sending && initialRecipient.isEmpty(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (history.isNotEmpty()) {
                    LazyColumn(
                        state = historyState,
                        modifier = Modifier.heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(history, key = { it.id }) { SmsHistoryItem(it) }
                    }
                }
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Message") },
                    enabled = !sending,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(
                enabled = !sending && DeviceSms.canSendTo(recipient.trim()) && body.isNotBlank(),
                onClick = { onSend(recipient, body) { body = "" } }
            ) { Text(if (sending) "Queuing…" else "Send SMS") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !sending) { Text("Close") } }
    )
}

@Composable
fun SmsHistoryItem(message: DeviceSmsMessage) {
    val context = LocalContext.current
    val status = when (message.type) {
        Telephony.Sms.MESSAGE_TYPE_INBOX -> "Received"
        Telephony.Sms.MESSAGE_TYPE_SENT -> "Sent"
        Telephony.Sms.MESSAGE_TYPE_FAILED -> "Failed"
        else -> "Sending"
    }
    Column {
        val date = Date(message.dateMillis)
        Text(
            "$status · ${DateFormat.getDateFormat(context).format(date)} ${DateFormat.getTimeFormat(context).format(date)}",
            style = MaterialTheme.typography.labelSmall
        )
        Text(message.body, style = MaterialTheme.typography.bodyMedium)
    }
}
