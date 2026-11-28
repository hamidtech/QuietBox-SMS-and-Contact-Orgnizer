package com.example.data.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.data.local.QuietBoxDatabase
import com.example.data.local.QuietBoxRepository
import com.example.data.local.UserPreferencesRepository
import com.example.domain.MessagePlatform
import com.example.util.LocalNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsIncomingReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        // Group multipart SMS chunks by originating sender address
        val grouped = linkedMapOf<String, StringBuilder>()
        var timestamp = System.currentTimeMillis()
        for (sms in messages) {
            val address = sms.displayOriginatingAddress ?: sms.originatingAddress ?: "Unknown"
            val body = sms.displayMessageBody ?: sms.messageBody ?: ""
            grouped.getOrPut(address) { StringBuilder() }.append(body)
            if (sms.timestampMillis > 0L) {
                timestamp = sms.timestampMillis
            }
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = QuietBoxDatabase.getInstance(appContext)
                val repo = QuietBoxRepository(
                    dao = db.quietBoxDao(),
                    prefsRepo = UserPreferencesRepository(appContext),
                    notificationHelper = LocalNotificationHelper(appContext)
                )
                repo.ensureStarterRulesSeeded()
                val smsHelper = SmsSyncRepository(appContext)

                for ((address, bodyBuilder) in grouped) {
                    val body = bodyBuilder.toString().trim()
                    if (body.isEmpty()) continue
                    val senderName = smsHelper.resolveContactName(address)
                    repo.ingestMessage(
                        sender = senderName,
                        senderHandle = address,
                        subject = "",
                        body = body,
                        platform = MessagePlatform.GOOGLE_MESSAGES,
                        receivedAtMillis = timestamp,
                        externalSmsId = null,
                        isRead = false,
                        triggerNotification = true
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
