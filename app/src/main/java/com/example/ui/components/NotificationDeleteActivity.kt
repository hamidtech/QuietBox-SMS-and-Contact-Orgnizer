package com.example.ui.components

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import com.example.data.sms.DeviceSms
import com.example.data.sms.ReadTarget
import com.example.data.sms.stageNotificationDeletes
import com.example.ui.theme.QuietBoxTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class NotificationDeleteActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!DeviceSms.isDefault(this) || getSystemService(KeyguardManager::class.java).isDeviceLocked) {
            finish(); return
        }
        val ids = (intent.getLongArrayExtra("ids") ?: longArrayOf())
        val dates = (intent.getLongArrayExtra("dates") ?: longArrayOf())
        val addresses = intent.getStringArrayListExtra("addresses").orEmpty()
        if (ids.size !in 1..25 || dates.size != ids.size || addresses.size != ids.size) {
            finish(); return
        }
        val snapshot = ids.indices.map { ReadTarget(ids[it], addresses[it], dates[it]) }
        setContent {
            QuietBoxTheme {
                AppLockGate(this@NotificationDeleteActivity) {
                var busy by remember { mutableStateOf(false) }
                var error by remember { mutableStateOf<String?>(null) }
                fun stage(all: Boolean) {
                    if (busy) return
                    busy = true
                    lifecycleScope.launch {
                        try {
                            val count = stageNotificationDeletes(this@NotificationDeleteActivity,
                                if (all) snapshot else listOf(snapshot.last()))
                            if (count > 0) finish()
                            else error = "No matching messages remain."
                        } catch (e: Exception) {
                            if (e is CancellationException) throw e
                            error = "Could not move messages to Trash."
                        } finally { busy = false }
                    }
                }
                AlertDialog(
                    onDismissRequest = { if (!busy) finish() },
                    title = { Text("Move messages to Trash") },
                    text = { Column {
                        Text(if (snapshot.size == 1) "Move this SMS to Trash? You can restore it within five minutes."
                            else "Delete the latest SMS or all ${snapshot.size} messages shown in this notification? You can restore them within five minutes.")
                        error?.let { Text(it) }
                    } },
                    confirmButton = { Button(enabled = !busy, onClick = { stage(true) }) {
                        Text(if (snapshot.size == 1) "Delete" else "Delete all ${snapshot.size}")
                    } },
                    dismissButton = { Column {
                        if (snapshot.size > 1) {
                            TextButton(enabled = !busy, onClick = { stage(false) }) { Text("Delete latest") }
                        }
                        TextButton(enabled = !busy, onClick = { finish() }) { Text("Cancel") }
                    } }
                )
                }
            }
        }
    }

    companion object {
        internal fun intent(context: Context, entries: List<ReadTarget>): Intent =
            Intent(context, NotificationDeleteActivity::class.java).apply {
                // PendingIntent identity includes every represented ID/date, not only the latest.
                data = Uri.Builder().scheme("quietbox-sms").authority("delete-review")
                    .appendPath(entries.joinToString(",") { "${it.id}:${it.date}" }).build()
                putExtra("ids", entries.map { it.id }.toLongArray())
                putExtra("dates", entries.map { it.date }.toLongArray())
                putStringArrayListExtra("addresses", ArrayList(entries.map { it.address }))
            }
    }
}
