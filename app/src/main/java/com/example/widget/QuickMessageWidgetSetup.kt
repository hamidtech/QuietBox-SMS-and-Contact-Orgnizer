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
        setContent {
            QuietBoxTheme {
                AppLockGate(this@QuickMessageWidgetSetup) {
                    var number by remember { mutableStateOf("") }
                    var name by remember { mutableStateOf("") }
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
                    val favorites = remember(contacts) { contacts.filter { it.isStarred && it.phones.isNotEmpty() } }
                    Surface(Modifier.fillMaxSize()) {
                        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Quick Message widget", style = MaterialTheme.typography.headlineSmall)
                            Text("Pick an exact recipient. The widget opens the conversation; it never sends a message.")
                            OutlinedTextField(number, { number = it }, label = { Text("Phone number") }, singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone))
                            OutlinedTextField(name, { name = it.take(80) }, label = { Text("Widget name (optional)") }, singleLine = true)
                            TextButton(onClick = { permission.launch(Manifest.permission.READ_CONTACTS) }) { Text("Load favorite contacts") }
                            LazyColumn(Modifier.weight(1f)) {
                                items(favorites) { contact ->
                                    contact.phones.distinct().filter(DeviceSms::canSendTo).forEach { phone ->
                                        TextButton(onClick = { number = phone; name = contact.displayName }) {
                                            Column { Text(contact.displayName); Text(phone, style = MaterialTheme.typography.bodySmall) }
                                        }
                                    }
                                }
                            }
                            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                            Button(enabled = DeviceSms.canSendTo(number), modifier = Modifier.fillMaxWidth(), onClick = {
                                try {
                                    QuickMessageWidget.save(this@QuickMessageWidgetSetup, id, number.trim(), name.trim())
                                    setResult(Activity.RESULT_OK, result); finish()
                                } catch (_: Exception) { error = "Could not configure this widget." }
                            }) { Text("Add widget") }
                            TextButton(onClick = { finish() }) { Text("Cancel") }
                        }
                    }
                }
            }
        }
    }
}
