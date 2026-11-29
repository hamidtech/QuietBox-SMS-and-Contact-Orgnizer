package com.example.data.sms

import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.data.local.QuietBoxDatabase
import com.example.data.local.QuietBoxRepository
import com.example.data.local.UserPreferencesRepository
import com.example.util.LocalNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsIncomingReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION || !DeviceSms.isDefault(context)) return
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (parts.isNullOrEmpty()) return

        val app = context.applicationContext
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            val alerts = LocalNotificationHelper(app)
            try {
                val first = parts.first()
                val sender = first.displayOriginatingAddress ?: first.originatingAddress.orEmpty()
                val body = parts.joinToString("") { it.displayMessageBody ?: it.messageBody.orEmpty() }
                val now = System.currentTimeMillis()
                val saved = app.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, ContentValues().apply {
                    put(Telephony.Sms.ADDRESS, sender)
                    put(Telephony.Sms.BODY, body)
                    put(Telephony.Sms.DATE, now)
                    put(Telephony.Sms.DATE_SENT, first.timestampMillis)
                    put(Telephony.Sms.READ, 0)
                    put(Telephony.Sms.SEEN, 0)
                    put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
                    val subscription = intent.getIntExtra("subscription", -1)
                    if (subscription >= 0) put(Telephony.Sms.SUBSCRIPTION_ID, subscription)
                })
                if (saved == null) {
                    alerts.showSmsNotice("Incoming SMS could not be saved", sender)
                    return@launch
                }
                val repo = QuietBoxRepository(
                    dao = QuietBoxDatabase.getInstance(app).quietBoxDao(),
                    prefsRepo = UserPreferencesRepository(app),
                    notificationHelper = alerts,
                    context = app
                )
                repo.ensureStarterRulesSeeded()
                val senderName = SmsSyncRepository(app).resolveContactName(sender)
                repo.notifyIncomingSms(ContentUris.parseId(saved), senderName, sender, body, now)
            } catch (_: RuntimeException) {
                alerts.showSmsNotice("Incoming SMS processing did not finish", "Open QuietBox to check your messages.")
            } finally {
                result.finish()
            }
        }
    }
}
