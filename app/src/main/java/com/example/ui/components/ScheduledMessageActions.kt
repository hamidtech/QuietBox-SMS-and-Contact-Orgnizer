package com.example.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import android.text.format.DateFormat
import com.example.data.sms.ScheduledSms
import com.example.data.sms.ScheduledSmsStatus
import java.util.Date

@Composable
fun ScheduledMessageActions(item: ScheduledSms, onCancel: (ScheduledSms) -> Unit,
    onEdit: (ScheduledSms, String, Long) -> Unit, onSendNow: (ScheduledSms) -> Unit) {
    var edit by remember(item.id, item.revision) { mutableStateOf(false) }
    var chooseTime by remember(item.id, item.revision) { mutableStateOf(false) }
    var draft by remember(item.id, item.revision) { mutableStateOf(item.body) }
    var confirmSend by remember(item.id, item.revision) { mutableStateOf(false) }
    val context = LocalContext.current
    if (edit) AlertDialog(
        onDismissRequest = { edit = false },
        title = { Text("Edit scheduled SMS") },
        text = {
            Column {
                Text("To: ${item.recipient}")
                OutlinedTextField(draft, { draft = it }, label = { Text("Message") })
            }
        },
        confirmButton = { TextButton(enabled = draft.isNotBlank(), onClick = {
            edit = false; chooseTime = true
        }) { Text("Choose time") } },
        dismissButton = { TextButton(onClick = { edit = false }) { Text("Cancel") } }
    )
    if (chooseTime) ScheduleSmsDialog(onDismiss = { chooseTime = false }, initialTime = item.sendAt) { time ->
        chooseTime = false
        onEdit(item, draft, time)
    }
    if (confirmSend) AlertDialog(
        onDismissRequest = { confirmSend = false },
        title = { Text("Send scheduled SMS now?") },
        text = { Text("To: ${item.recipient}\nPlanned: ${DateFormat.getDateFormat(context).format(Date(item.sendAt))} ${DateFormat.getTimeFormat(context).format(Date(item.sendAt))}\n${item.body}") },
        confirmButton = { TextButton(onClick = { confirmSend = false; onSendNow(item) }) { Text("Send Now") } },
        dismissButton = { TextButton(onClick = { confirmSend = false }) { Text("Cancel") } }
    )
    if (item.status != ScheduledSmsStatus.SUBMITTING) Column {
        if (item.status in setOf(ScheduledSmsStatus.PENDING, ScheduledSmsStatus.OVERDUE, ScheduledSmsStatus.REVIEW)) {
            if (item.status != ScheduledSmsStatus.REVIEW) {
                TextButton(onClick = { confirmSend = true }) { Text("Send Now") }
            }
            TextButton(onClick = { draft = item.body; edit = true }) { Text("Edit") }
        }
        TextButton(onClick = { onCancel(item) }) {
            Text(when (item.status) {
                ScheduledSmsStatus.PENDING -> "Cancel"
                ScheduledSmsStatus.OVERDUE -> "Delete"
                else -> "Dismiss"
            })
        }
    }
}
