package com.example.widget

import android.Manifest
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.R
import androidx.compose.ui.unit.dp
import com.example.data.contacts.ContactRepository
import com.example.data.sms.DeviceSms
import com.example.ui.components.AppLockGate
import com.example.ui.theme.QuietBoxTheme

class QuickMessageWidgetSetup : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        setResult(Activity.RESULT_CANCELED, result)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID ||
            AppWidgetManager.getInstance(this).getAppWidgetInfo(id)?.provider != ComponentName(this, QuickMessageWidget::class.java)) {
            finish(); return
        }
        if (intent.action == QuickMessageWidget.OPEN_CONFIGURED) {
            lifecycleScope.launch {
                val target = withContext(Dispatchers.IO) { QuickMessageWidget.openIntent(this@QuickMessageWidgetSetup, id) }
                if (target != null) {
                    startActivity(target)
                    finish()
                } else {
                    showSetup(id, result, changed = true)
                }
            }
        } else showSetup(id, result)
    }

    private fun showSetup(id: Int, result: Intent, changed: Boolean = false) {
        setContent {
            QuietBoxTheme {
                AppLockGate(this@QuickMessageWidgetSetup) {
                    var number by remember { mutableStateOf("") }
                    var name by remember { mutableStateOf("") }
                    var contactId by remember { mutableStateOf<Long?>(null) }
                    var privateLabel by remember { mutableStateOf(false) }
                    var saving by remember { mutableStateOf(false) }
                    val scope = rememberCoroutineScope()
                    var error by remember { mutableStateOf<String?>(null) }
                    var refresh by remember { mutableIntStateOf(0) }
                    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
                    val contacts by produceState(emptyList<com.example.domain.DeviceContact>(), refresh) {
                        value = try {
                            ContactRepository(this@QuickMessageWidgetSetup).loadAllContacts()
                        } catch (e: Exception) {
                            if (e is kotlinx.coroutines.CancellationException) throw e
                            emptyList()
                        }
                    }
                    val moved = remember { com.example.data.privacy.MovedConversations(this@QuickMessageWidgetSetup) }
                    val movedContacts by moved.changes.collectAsState(initial = moved.contacts())
                    val hiddenKeys = remember(movedContacts) {
                        movedContacts.flatMap { it.addresses }.mapTo(hashSetOf(), DeviceSms::numberKey)
                    }
                    val favorites = remember(contacts, hiddenKeys) {
                        contacts.filter { it.isStarred && it.phones.isNotEmpty() &&
                            it.phones.none { phone -> DeviceSms.numberKey(phone) in hiddenKeys } }
                    }
                    LaunchedEffect(hiddenKeys, number) {
                        if (DeviceSms.numberKey(number) in hiddenKeys) {
                            number = ""; name = ""; contactId = null
                        }
                    }
                    Surface(Modifier.fillMaxSize()) {
                        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.audit_widget_title), style = MaterialTheme.typography.headlineSmall)
                            Text(stringResource(R.string.audit_widget_explanation))
                            if (changed) Text(stringResource(R.string.qb_widget_contact_changed))
                            OutlinedTextField(number, { number = it; contactId = null }, label = { Text(stringResource(R.string.audit_widget_number)) }, singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone))
                            OutlinedTextField(name, { name = it.take(80) }, label = { Text(stringResource(R.string.audit_widget_name)) }, singleLine = true)
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Checkbox(privateLabel, { privateLabel = it })
                                Text(stringResource(R.string.qb_widget_hide_recipient))
                            }
                            TextButton(onClick = { permission.launch(Manifest.permission.READ_CONTACTS) }) { Text(stringResource(R.string.audit_widget_favorites)) }
                            LazyColumn(Modifier.weight(1f)) {
                                items(favorites) { contact ->
                                    contact.phones.distinct().filter(DeviceSms::canSendTo).forEach { phone ->
                                        TextButton(onClick = { number = phone; name = contact.displayName; contactId = contact.id }) {
                                            Column { Text(contact.displayName); Text(phone, style = MaterialTheme.typography.bodySmall) }
                                        }
                                    }
                                }
                            }
                            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                            Button(enabled = !saving && DeviceSms.canSendTo(number) && DeviceSms.numberKey(number) !in hiddenKeys, modifier = Modifier.fillMaxWidth(), onClick = {
                                val selected = number.trim()
                                val label = name.trim()
                                val favorite = contactId
                                val redact = privateLabel
                                saving = true
                                scope.launch {
                                    try {
                                        withContext(Dispatchers.IO) {
                                            QuickMessageWidget.save(this@QuickMessageWidgetSetup, id, selected, label, favorite, redact)
                                        }
                                        setResult(Activity.RESULT_OK, result)
                                        finish()
                                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                        throw cancelled
                                    } catch (_: RuntimeException) {
                                        error = getString(R.string.audit_widget_error)
                                        saving = false
                                    }
                                }
                            }) { Text(stringResource(R.string.audit_widget_add)) }
                            TextButton(onClick = { finish() }) { Text(stringResource(R.string.tutorial_cancel)) }
                        }
                    }
                }
            }
        }
    }
}
