package com.example.ui.components

import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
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
        if (ids.size !in 1..25 || dates.size != ids.size || addresses.size != ids.size ||
            addresses.any(com.example.data.privacy.MovedConversations(this)::contains)) {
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
                            else error = getString(R.string.audit_trash_no_matches)
                        } catch (e: Exception) {
                            if (e is CancellationException) throw e
                            error = getString(R.string.audit_trash_error)
                        } finally { busy = false }
                    }
                }
                AlertDialog(
                    onDismissRequest = { if (!busy) finish() },
                    title = { Text(stringResource(R.string.audit_trash)) },
                    text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                        Text(if (snapshot.size == 1) stringResource(R.string.audit_trash_recover)
                            else stringResource(R.string.audit_trash_scope, snapshot.size))
                        error?.let { Text(it) }
                    } },
                    confirmButton = { Button(enabled = !busy, onClick = { stage(true) }) {
                        Text(if (snapshot.size == 1) stringResource(R.string.audit_trash) else stringResource(R.string.audit_trash_all, snapshot.size))
                    } },
                    dismissButton = { Column {
                        if (snapshot.size > 1) {
                            TextButton(enabled = !busy, onClick = { stage(false) }) { Text(stringResource(R.string.audit_trash_latest)) }
                        }
                        TextButton(enabled = !busy, onClick = { finish() }) { Text(stringResource(R.string.tutorial_cancel)) }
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
