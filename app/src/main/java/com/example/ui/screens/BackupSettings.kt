package com.example.ui.screens

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalResources
import androidx.core.content.FileProvider
import com.example.data.local.LocalBackup
import com.example.data.local.QuietBoxBackup
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BackupSettings(snackbarHostState: SnackbarHostState) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val storage = remember(context) { LocalBackup(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var working by remember { mutableStateOf(false) }
    var file by remember { mutableStateOf<File?>(null) }
    var preview by remember { mutableStateOf<QuietBoxBackup?>(null) }
    val interruptedNotice = stringResource(R.string.audit_backup_interrupted)
    var notice by remember(storage) {
        mutableStateOf(if (storage.interruptedRestore()) interruptedNotice else null)
    }
    var includeSms by remember { mutableStateOf(false) }
    var includeMoved by remember { mutableStateOf(false) }
    var authorizeMoved by remember { mutableStateOf(false) }
    val pinReady = com.example.data.privacy.AppLock.hasPin(context)
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_STOP) {
        includeMoved = false
        authorizeMoved = false
    }
    if (authorizeMoved) com.example.ui.components.PrivacyAuthenticationDialog(
        onDismiss = { authorizeMoved = false },
        onAuthenticated = { authorizeMoved = false; includeMoved = true }
    )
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
                notice = resources.getString(R.string.audit_backup_error)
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
            notice = resources.getString(R.string.audit_backup_saved)
        }
    }
    BackupSection(R.string.qb_backup_export_title, R.string.qb_backup_export_description) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(includeSms, { includeSms = it; if (!it) includeMoved = false }, enabled = !working)
            Text(stringResource(R.string.audit_backup_include))
        }
        if (includeSms) Text(stringResource(R.string.audit_backup_private))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(encrypt, { encrypt = it; if (!it) includeMoved = false }, enabled = !working)
            Text(stringResource(R.string.audit_backup_encrypt))
        }
        if (encrypt && includeSms) Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(includeMoved, {
                if (it) authorizeMoved = true else includeMoved = false
            }, enabled = !working && pinReady)
            Text(stringResource(R.string.privacy_moved_backup))
        }
        if (encrypt) {
            OutlinedTextField(password, { password = it }, label = { Text(stringResource(R.string.audit_backup_password)) },
                visualTransformation = PasswordVisualTransformation(), singleLine = true)
            Text(stringResource(R.string.audit_backup_keep_password))
        } else if (includeSms) Text(stringResource(R.string.audit_backup_unencrypted))
        Button(enabled = !working && (!encrypt || password.length >= 8), onClick = {
            val secret = if (encrypt) password.toCharArray() else null
            val full = includeSms
            val moved = includeMoved
            password = ""
            run {
                try { file = storage.create(full, secret, includeMoved = moved); fileContainsSms = full; notice = resources.getString(R.string.audit_backup_ready) }
                finally { secret?.fill('\u0000') }
            }
        }) { Text(stringResource(R.string.audit_backup_create)) }
        if (file != null) {
            TextButton(enabled = !working, onClick = { save.launch("QuietBox-backup.${file?.extension ?: "json"}") }) { Text(stringResource(R.string.audit_backup_save)) }
            if (!fileContainsSms) TextButton(enabled = !working, onClick = {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", requireNotNull(file))
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = if (file?.extension == "qbe") "application/octet-stream" else "application/json"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = ClipData.newUri(context.contentResolver, "QuietBox backup", uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(share, "Share QuietBox backup"))
            }) { Text(stringResource(R.string.audit_backup_share)) }
        }
    }
    HorizontalDivider(Modifier.fillMaxWidth())
    BackupSection(R.string.qb_backup_import_title, R.string.qb_backup_import_description) {
        OutlinedTextField(importPassword, { importPassword = it }, label = { Text(stringResource(R.string.audit_backup_import_password)) },
            visualTransformation = PasswordVisualTransformation(), singleLine = true)
        OutlinedButton(enabled = !working, onClick = { import.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) {
            Text(stringResource(R.string.audit_backup_import))
        }
    }
    if (working) LinearProgressIndicator()
    LaunchedEffect(notice) { notice?.let { snackbarHostState.showSnackbar(it) } }
    preview?.let { backup ->
        AlertDialog(
            onDismissRequest = { preview = null },
            title = { Text(stringResource(R.string.audit_backup_restore_title)) },
            text = { Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(stringResource(R.string.audit_backup_scope, backup.rules.size))
                backup.sms?.let { rows ->
                    Text(stringResource(R.string.audit_backup_messages, rows.count { it.restorable }, rows.count { !it.restorable }))
                    Text(stringResource(R.string.audit_backup_restore_retry))
                    Text(stringResource(R.string.audit_backup_drafts, backup.drafts?.messages?.size ?: 0, backup.schedules?.size ?: 0))
                }
            } },
            confirmButton = {
                TextButton(onClick = {
                    preview = null
                    run {
                        val result = storage.restoreDetailed(backup)
                        notice = resources.getString(R.string.audit_backup_restored, result.inserted, result.matched, result.archiveOnly, result.stars)
                    }
                }) { Text(stringResource(R.string.audit_backup_restore)) }
            },
            dismissButton = { TextButton(onClick = { preview = null }) { Text(stringResource(R.string.tutorial_cancel)) } }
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
