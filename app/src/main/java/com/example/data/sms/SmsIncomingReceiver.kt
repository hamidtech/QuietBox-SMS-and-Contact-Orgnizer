package com.example.data.sms

import android.content.BroadcastReceiver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.data.local.QuietBoxDatabase
import com.example.data.local.QuietBoxRepository
import com.example.data.local.UserPreferencesRepository
import com.example.domain.MessagePlatform
import com.example.domain.isConfirmedSpam
import com.example.util.LocalNotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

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
                val sync = SmsSyncRepository(app)
                val senderName = sync.resolveContactName(sender)
                val repo = QuietBoxRepository(
                    dao = QuietBoxDatabase.getInstance(app).quietBoxDao(),
                    prefsRepo = UserPreferencesRepository(app),
                    notificationHelper = alerts,
                    context = app
                )
                val classification = try {
                    withTimeoutOrNull(2_000) {
                        repo.ensureStarterRulesSeeded()
                        repo.classifyIncomingSms(senderName, sender, body, now)
                    }
                } catch (error: Exception) {
                    if (error is CancellationException) throw error
                    null
                }
                val read = classification?.let { isConfirmedSpam(it.priority.name, it.reason) } == true
                val saved = app.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, ContentValues().apply {
                    put(Telephony.Sms.ADDRESS, sender)
                    put(Telephony.Sms.BODY, body)
                    put(Telephony.Sms.DATE, now)
                    put(Telephony.Sms.DATE_SENT, first.timestampMillis)
                    put(Telephony.Sms.READ, if (read) 1 else 0)
                    put(Telephony.Sms.SEEN, if (read) 1 else 0)
                    put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
                    val subscription = intent.getIntExtra("subscription", -1)
                    if (subscription >= 0) put(Telephony.Sms.SUBSCRIPTION_ID, subscription)
                })
                if (saved == null) {
                    alerts.showSmsNotice("Incoming SMS could not be saved", sender)
                    return@launch
                }
                if (classification == null) return@launch // The next Inbox refresh can index the safely stored SMS.
                val id = ContentUris.parseId(saved)
                repo.ingestMessage(senderName, sender, "", body, MessagePlatform.GOOGLE_MESSAGES,
                    now, externalSmsId = id, isRead = read, evaluated = classification)
                val reaction = com.example.domain.SmsReaction.parseQuoted(body)
                val emoji = reaction?.takeIf {
                    withTimeoutOrNull(1_250) {
                        val history = sync.loadConversation(sender)
                        val incoming = DeviceSmsMessage(id, body, now, Telephony.Sms.MESSAGE_TYPE_INBOX, sender, read)
                        SmsTapbacks.links(history, listOf(incoming))[id]
                    } != null
                }?.emoji
                repo.notifyIncomingSms(id, senderName, sender, body, now, classification, reactionEmoji = emoji)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                alerts.showSmsNotice("Incoming SMS processing did not finish", "Open QuietBox to check your messages.")
            } finally {
                result.finish()
            }
        }
    }
}
