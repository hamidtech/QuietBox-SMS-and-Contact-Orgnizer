package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CallLog
import android.provider.Settings
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.data.sms.DeviceSms
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun dialNumber(context: Context, number: String) {
    val intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))
    try { context.startActivity(intent) } catch (_: android.content.ActivityNotFoundException) {
        android.widget.Toast.makeText(context, "No phone app available.", android.widget.Toast.LENGTH_SHORT).show()
    }
}

private data class CallRow(val id: Long, val number: String, val name: String, val date: Long, val type: Int)

@Composable
fun CallsScreen(onSettings: () -> Unit, onMessage: (String) -> Unit) {
    val context = LocalContext.current
    var reload by remember { mutableIntStateOf(0) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { reload++ }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { reload++ }
    val granted = remember(reload) {
        context.checkSelfPermission(Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED
    }
    val calls by produceState<List<CallRow>?>(null, reload, granted) {
        value = if (granted) withContext(Dispatchers.IO) {
            try {
                context.contentResolver.query(
                    CallLog.Calls.CONTENT_URI,
                    arrayOf(CallLog.Calls._ID, CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.DATE, CallLog.Calls.TYPE),
                    null, null, "${CallLog.Calls.DATE} DESC"
                )?.use { cursor ->
                    buildList {
                        while (size < 250 && cursor.moveToNext()) {
                            val number = cursor.getString(1).orEmpty()
                            add(CallRow(cursor.getLong(0), number, cursor.getString(2).orEmpty(), cursor.getLong(3), cursor.getInt(4)))
                        }
                    }
                }
            } catch (_: SecurityException) { null }
        } else null
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Calls", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
            IconButton(onClick = { dialNumber(context, "") }) { Icon(Icons.Default.Call, "Open dialer") }
            IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "Settings") }
        }
        if (!granted) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Call history needs your permission.")
                Button(onClick = { permission.launch(Manifest.permission.READ_CALL_LOG) }) { Text("Allow call history") }
                TextButton(onClick = {
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
                }) { Text("Android app settings") }
                TextButton(onClick = {
                    try { context.startActivity(Intent(Intent.ACTION_VIEW, CallLog.Calls.CONTENT_URI)) }
                    catch (_: android.content.ActivityNotFoundException) { dialNumber(context, "") }
                    catch (_: SecurityException) { dialNumber(context, "") }
                }) { Text("Open phone app") }
            }
        } else if (calls.isNullOrEmpty()) {
            Text("No call history available", Modifier.padding(20.dp))
        } else {
            LazyColumn {
                items(calls.orEmpty(), key = { it.id }) { call ->
                    val type = when (call.type) {
                        CallLog.Calls.INCOMING_TYPE -> "Incoming"
                        CallLog.Calls.OUTGOING_TYPE -> "Outgoing"
                        CallLog.Calls.MISSED_TYPE -> "Missed"
                        CallLog.Calls.REJECTED_TYPE -> "Rejected"
                        else -> "Call"
                    }
                    ListItem(
                        headlineContent = { Text(call.name.ifBlank { call.number.ifBlank { "Unknown number" } }) },
                        supportingContent = {
                            Text("$type · ${DateUtils.getRelativeTimeSpanString(call.date)}")
                        },
                        trailingContent = {
                            if (DeviceSms.canSendTo(call.number)) Row {
                                IconButton(onClick = { dialNumber(context, call.number) }) { Icon(Icons.Default.Call, "Call") }
                                IconButton(onClick = { onMessage(call.number) }) { Icon(Icons.Default.Message, "Message") }
                            }
                        }
                    )
                }
            }
        }
    }
}
