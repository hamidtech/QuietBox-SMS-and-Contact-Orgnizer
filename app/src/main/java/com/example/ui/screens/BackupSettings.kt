package com.example.ui.screens

import android.content.ClipData
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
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
    var notice by remember { mutableStateOf<String?>(null) }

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
        if (uri != null) run { preview = storage.read(uri) }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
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
    Text("Back up settings, rules, categories, pins, and stars. SMS, drafts, and contacts stay on this phone.")
    Button(enabled = !working, onClick = { run { file = storage.create(); notice = "Backup ready." } }) {
        Text("Create local backup")
    }
    if (file != null) {
        TextButton(enabled = !working, onClick = { save.launch("QuietBox-backup.json") }) { Text("Save to Files") }
        TextButton(enabled = !working, onClick = {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", requireNotNull(file))
            val share = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newUri(context.contentResolver, "QuietBox backup", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(share, "Share QuietBox backup"))
        }) { Text("Share backup") }
    }
    OutlinedButton(enabled = !working, onClick = { import.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) {
        Text("Import backup")
    }
    if (working) LinearProgressIndicator()
    notice?.let { Text(it) }
    preview?.let { backup ->
        AlertDialog(
            onDismissRequest = { preview = null },
            title = { Text("Restore QuietBox backup?") },
            text = { Text("Restore settings and categories, and merge ${backup.rules.size} filter rules. Message stars are restored when the original SMS exists on this phone.") },
            confirmButton = {
                TextButton(onClick = {
                    preview = null
                    run { notice = "Backup restored. ${storage.restore(backup)} message stars matched." }
                }) { Text("Restore") }
            },
            dismissButton = { TextButton(onClick = { preview = null }) { Text("Cancel") } }
        )
    }
}
