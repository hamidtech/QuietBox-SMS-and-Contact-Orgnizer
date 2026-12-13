package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.R
import com.example.data.sms.DeviceSms
import androidx.compose.ui.res.stringResource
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
    onEdit: (ScheduledSms, String, Long, Int?) -> Unit, onSendNow: (ScheduledSms) -> Unit) {
    var edit by remember(item.id, item.revision) { mutableStateOf(false) }
    var chooseTime by remember(item.id, item.revision) { mutableStateOf(false) }
    var draft by remember(item.id, item.revision) { mutableStateOf(item.body) }
    var confirmSend by remember(item.id, item.revision) { mutableStateOf(false) }
    val context = LocalContext.current
    val review = item.status == ScheduledSmsStatus.REVIEW
    var reviewLine by remember(item.id, item.revision) { mutableStateOf<Int?>(null) }
    var refreshLines by remember { mutableIntStateOf(0) }
    val requestPhonePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        refreshLines++
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refreshLines++ }
    val lines by produceState(emptyList<DeviceSms.Line>(), edit, review, refreshLines) {
        value = if (edit && review) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            DeviceSms.activeLines(context)
        } else emptyList()
    }
    if (edit) AlertDialog(
        onDismissRequest = { edit = false },
        title = { Text(stringResource(R.string.polish_edit_scheduled)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("To: ${item.recipient}")
                OutlinedTextField(draft, { draft = it }, label = { Text(stringResource(R.string.polish_schedule_message)) })
                if (review) {
                    Text(stringResource(R.string.audit_schedule_choose_active_sim))
                    Column(Modifier.selectableGroup()) {
                        lines.forEach { line ->
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(
                                    selected = reviewLine == line.id, role = Role.RadioButton,
                                    onClick = { reviewLine = line.id }
                                ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = reviewLine == line.id, onClick = null)
                                Text(line.label)
                            }
                        }
                    }
                    if (lines.isEmpty()) {
                        if (context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
                            TextButton(onClick = {
                                requestOrOpenPermissionSettings(context, Manifest.permission.READ_PHONE_STATE) {
                                    requestPhonePermission.launch(Manifest.permission.READ_PHONE_STATE)
                                }
                            }) { Text(stringResource(R.string.audit_schedule_sim_access)) }
                        } else Text(stringResource(R.string.audit_schedule_no_sim))
                    }
                }
            }
        },
        confirmButton = { TextButton(enabled = draft.isNotBlank() && (!review || lines.any { it.id == reviewLine }), onClick = {
            edit = false; chooseTime = true
        }) { Text(stringResource(R.string.polish_choose_time)) } },
        dismissButton = { TextButton(onClick = { edit = false }) { Text(stringResource(R.string.tutorial_cancel)) } }
    )
    if (chooseTime) ScheduleSmsDialog(onDismiss = { chooseTime = false }, initialTime = item.sendAt) { time ->
        chooseTime = false
        onEdit(item, draft, time, reviewLine)
    }
    if (confirmSend) AlertDialog(
        onDismissRequest = { confirmSend = false },
        title = { Text(stringResource(R.string.polish_send_scheduled_title)) },
        text = { Text("To: ${item.recipient}\nPlanned: ${DateFormat.getDateFormat(context).format(Date(item.sendAt))} ${DateFormat.getTimeFormat(context).format(Date(item.sendAt))}\n${item.body}") },
        confirmButton = { TextButton(onClick = { confirmSend = false; onSendNow(item) }) { Text(stringResource(R.string.polish_send_now)) } },
        dismissButton = { TextButton(onClick = { confirmSend = false }) { Text(stringResource(R.string.tutorial_cancel)) } }
    )
    if (item.status != ScheduledSmsStatus.SUBMITTING) Column {
        if (item.status in setOf(ScheduledSmsStatus.PENDING, ScheduledSmsStatus.OVERDUE, ScheduledSmsStatus.REVIEW)) {
            if (item.status != ScheduledSmsStatus.REVIEW) {
                TextButton(onClick = { confirmSend = true }) { Text(stringResource(R.string.polish_send_now)) }
            }
            TextButton(onClick = { draft = item.body; reviewLine = null; edit = true }) { Text(stringResource(R.string.polish_edit)) }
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
