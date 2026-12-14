package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Telephony
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.privacy.MovedContact
import com.example.data.sms.DeviceSmsMessage
import com.example.ui.QuietBoxViewModel
import com.example.ui.components.ContactAvatar
import kotlinx.coroutines.CancellationException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MovedScreen(viewModel: QuietBoxViewModel, manage: Boolean, onClose: () -> Unit) {
    val contacts by viewModel.moved.changes.collectAsStateWithLifecycle(initialValue = emptyList())
    var selected by remember { mutableStateOf<MovedContact?>(null) }
    var selectedForRestore by remember { mutableStateOf(emptySet<MovedContact>()) }
    var silent by remember { mutableStateOf(viewModel.moved.silent()) }
    var restoreFailed by remember { mutableStateOf(false) }
    val contact = selected
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { onClose() }
    Dialog(
        onDismissRequest = { if (contact == null) onClose() else selected = null },
        properties = DialogProperties(usePlatformDefaultWidth = false, securePolicy = SecureFlagPolicy.SecureOn)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(title = {
                    Text(contact?.name ?: stringResource(if (manage) R.string.privacy_moved_manage else R.string.privacy_moved))
                }, navigationIcon = {
                    IconButton(onClick = { if (contact == null) onClose() else selected = null }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.tutorial_cancel))
                    }
                })
            }
        ) { padding ->
            if (contact != null) {
                MovedHistory(viewModel, contact, Modifier.padding(padding))
            } else {
                LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(12.dp)) {
                    if (manage) item {
                        SettingToggle(stringResource(R.string.privacy_moved_silent),
                            stringResource(R.string.privacy_moved_silent_summary), silent,
                            Icons.Outlined.NotificationsOff) {
                            viewModel.moved.setSilent(it)
                            silent = it
                        }
                    }
                    if (manage && selectedForRestore.isNotEmpty()) item {
                        Button(onClick = {
                            restoreFailed = !viewModel.moved.restore(selectedForRestore)
                            if (!restoreFailed) selectedForRestore = emptySet()
                        }) { Text(stringResource(R.string.privacy_moved_restore)) }
                    }
                    if (restoreFailed) item {
                        Text(stringResource(R.string.privacy_save_failed), color = MaterialTheme.colorScheme.error)
                    }
                    if (contacts.isEmpty()) item {
                        Text(stringResource(R.string.privacy_moved_empty), Modifier.padding(12.dp))
                    }
                    items(contacts, key = { it.addresses.first() }) { entry ->
                        ListItem(
                            headlineContent = { Text(entry.name) },
                            supportingContent = { Text(
                                if (manage) entry.addresses.joinToString(" · ") else entry.addresses.first()
                            ) },
                            leadingContent = { ContactAvatar(entry.name, null, Modifier.size(40.dp)) },
                            trailingContent = if (manage) {
                                { Checkbox(checked = entry in selectedForRestore, onCheckedChange = { checked ->
                                    selectedForRestore = if (checked) selectedForRestore + entry else selectedForRestore - entry
                                }) }
                            } else null,
                            modifier = Modifier.clickable { selected = entry }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MovedHistory(viewModel: QuietBoxViewModel, contact: MovedContact, modifier: Modifier) {
    val resolver = LocalContext.current.contentResolver
    var revision by remember(contact) { mutableIntStateOf(0) }
    DisposableEffect(resolver, contact) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { revision++ }
        }
        val observing = runCatching {
            resolver.registerContentObserver(Telephony.Sms.CONTENT_URI, true, observer)
        }.isSuccess
        onDispose { if (observing) resolver.unregisterContentObserver(observer) }
    }
    var limit by remember(contact) { mutableIntStateOf(100) }
    var messages by remember(contact) { mutableStateOf<List<DeviceSmsMessage>?>(null) }
    var error by remember(contact) { mutableStateOf(false) }
    LaunchedEffect(contact, limit, revision) {
        try {
            if (revision > 0) kotlinx.coroutines.delay(150)
            error = false
            messages = viewModel.loadMovedConversation(contact, limit)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            error = true
        }
    }
    val history = messages
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp)) {
        if (error) item { Text(stringResource(R.string.privacy_moved_failed)) }
        else if (history == null) item { CircularProgressIndicator() }
        else if (history.isEmpty()) item { Text(stringResource(R.string.privacy_moved_no_messages)) }
        else {
            items(history.sortedByDescending { it.dateMillis }, key = { it.id }) { message ->
                ListItem(headlineContent = { Text(message.body) }, supportingContent = {
                    Text(android.text.format.DateUtils.formatDateTime(
                        LocalContext.current, message.dateMillis,
                        android.text.format.DateUtils.FORMAT_SHOW_DATE or android.text.format.DateUtils.FORMAT_SHOW_TIME))
                })
            }
            if (history.size >= limit) item {
                TextButton(onClick = { limit += 100 }) { Text(stringResource(R.string.privacy_moved_older)) }
            }
        }
    }
}
