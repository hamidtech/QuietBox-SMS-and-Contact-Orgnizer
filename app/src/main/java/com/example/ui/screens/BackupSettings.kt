package com.example.ui.screens

import android.content.ClipData
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.annotation.StringRes
import com.example.R
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.example.data.local.LocalBackup
import com.example.data.local.QuietBoxBackup
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BackupSettings() {
    val context = LocalContext.current
    val storage = remember(context) { LocalBackup(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var working by remember { mutableStateOf(false) }
    var file by remember { mutableStateOf<File?>(null) }
    var preview by remember { mutableStateOf<QuietBoxBackup?>(null) }
    var notice by remember {
        mutableStateOf(if (storage.interruptedRestore()) "Restore was interrupted. Import the same file to reconcile." else null)
    }
    var includeSms by remember { mutableStateOf(false) }
    var encrypt by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var importPassword by remember { mutableStateOf("") }
    var fileContainsSms by remember { mutableStateOf(false) }
    DisposableEffect(file) {
        val temporary = file
        onDispose { temporary?.delete() }
    }

    fun run(action: suspend () -> Unit) {
        scope.launch {
            working = true
            notice = null
            try { action() } catch (error: Exception) {
                if (error is CancellationException) throw error
                notice = error.message ?: "Backup operation failed."
            } finally {
                working = false
            }
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) run {
            val secret = importPassword.takeIf { it.isNotEmpty() }?.toCharArray()
            importPassword = ""
            try { preview = storage.read(uri, secret) } finally { secret?.fill('\u0000') }
        }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val source = file
        if (source != null && uri != null) run {
            withContext(Dispatchers.IO) {
                checkNotNull(context.contentResolver.openOutputStream(uri, "wt")) { "Could not save the file." }.use { output ->
                    source.inputStream().use { it.copyTo(output) }
                }
            }
            notice = "Backup saved."
        }
    }
    BackupSection(R.string.qb_backup_export_title, R.string.qb_backup_export_description) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(includeSms, { includeSms = it }, enabled = !working)
            Text("Include SMS history, drafts and schedules")
        }
        if (includeSms) Text("The file contains private SMS content. Inbox, sent and failed SMS can be restored. Queued, outbox and provider draft rows are archive-only. QuietBox drafts are merged and restored schedules require review.")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(encrypt, { encrypt = it }, enabled = !working)
            Text("Encrypt with password")
        }
        if (encrypt) {
            OutlinedTextField(password, { password = it }, label = { Text("Backup password (8+ characters)") },
                visualTransformation = PasswordVisualTransformation(), singleLine = true)
            Text("Without this password the encrypted backup cannot be recovered.")
        } else if (includeSms) Text("This SMS backup will be unencrypted. Store it privately.")
        Button(enabled = !working && (!encrypt || password.length >= 8), onClick = {
            val secret = if (encrypt) password.toCharArray() else null
            val full = includeSms
            password = ""
            run {
                try { file = storage.create(full, secret); fileContainsSms = full; notice = "Backup ready." }
                finally { secret?.fill('\u0000') }
            }
        }) { Text("Create local backup") }
        if (file != null) {
            TextButton(enabled = !working, onClick = { save.launch("QuietBox-backup.${file?.extension ?: "json"}") }) { Text("Save to Files") }
            if (!fileContainsSms) TextButton(enabled = !working, onClick = {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", requireNotNull(file))
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = if (file?.extension == "qbe") "application/octet-stream" else "application/json"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = ClipData.newUri(context.contentResolver, "QuietBox backup", uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(share, "Share QuietBox backup"))
            }) { Text("Share backup") }
        }
    }
    HorizontalDivider(Modifier.fillMaxWidth())
    BackupSection(R.string.qb_backup_import_title, R.string.qb_backup_import_description) {
        OutlinedTextField(importPassword, { importPassword = it }, label = { Text("Import password (if encrypted)") },
            visualTransformation = PasswordVisualTransformation(), singleLine = true)
        OutlinedButton(enabled = !working, onClick = { import.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) {
            Text("Import backup")
        }
    }
    if (working) LinearProgressIndicator()
    notice?.let { Text(it) }
    preview?.let { backup ->
        AlertDialog(
            onDismissRequest = { preview = null },
            title = { Text("Restore QuietBox backup?") },
            text = { Column {
                Text("Replace settings and categories, merge ${backup.rules.size} rules, and match message stars. Fixed SIM preferences require reselection after restoring.")
                backup.sms?.let { rows ->
                    Text("${rows.count { it.restorable }} restorable SMS; ${rows.count { !it.restorable }} archive-only. Existing matching messages are retained. Nothing is sent.")
                    Text("Restore is incremental. Import the same file after an interruption to keep the messages already restored.")
                    Text("${backup.drafts?.messages?.size ?: 0} drafts and ${backup.schedules?.size ?: 0} schedules. Existing drafts and schedules are retained. Restored schedules require review before sending.")
                }
            } },
            confirmButton = {
                TextButton(onClick = {
                    preview = null
                    run {
                        val result = storage.restoreDetailed(backup)
                        notice = "Backup restored. ${result.inserted} SMS inserted; ${result.matched} matched; ${result.archiveOnly} archive-only; ${result.stars} stars."
                    }
                }) { Text("Restore") }
            },
            dismissButton = { TextButton(onClick = { preview = null }) { Text("Cancel") } }
        )
    }
}


@Composable
private fun BackupSection(@StringRes title: Int, @StringRes description: Int, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(title), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        Text(stringResource(description), color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium)
        content()
    }
}
