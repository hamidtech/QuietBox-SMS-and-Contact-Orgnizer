package com.example.data.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.data.local.QuietBoxDatabase
import com.example.data.local.QuietBoxRepository
import com.example.data.local.UserPreferencesRepository
import com.example.util.LocalNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class SmsIncomingReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val appContext = context.applicationContext
        val sms = SmsSyncRepository(appContext)
        if (!sms.hasReadSmsPermission()) return
        val notifyAfter = System.currentTimeMillis() - 30_000
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(7_000) {
                    val repository = QuietBoxRepository(
                        dao = QuietBoxDatabase.getInstance(appContext).quietBoxDao(),
                        prefsRepo = UserPreferencesRepository(appContext),
                        notificationHelper = LocalNotificationHelper(appContext)
                    )
                    repository.ensureStarterRulesSeeded()
                    // Give the default SMS app time to persist the incoming message.
                    repeat(3) {
                        delay(700)
                        if (sms.syncInboxSms(repository, limit = 40, notifyAfterMillis = notifyAfter)
                                .newlyImportedCount > 0
                        ) return@withTimeoutOrNull
                    }
                }
            } catch (_: SecurityException) {
                // SMS access can be revoked while the broadcast is being handled.
            } finally {
                pendingResult.finish()
            }
        }
    }
}
