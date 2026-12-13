package com.example.data.sms

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.app.Service
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Telephony
import android.telephony.PhoneNumberUtils
import android.telephony.SmsManager
import android.telephony.SmsMessage
import android.telephony.SubscriptionManager
import com.example.util.LocalNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import com.example.domain.SimPreference
import com.example.domain.SimMode
import com.example.data.local.UserPreferencesRepository

internal class SmsHandoffUnconfirmed(val smsId: Long, cause: RuntimeException) :
    IllegalStateException("SMS submission could not be confirmed. Check the conversation before retrying.", cause)

object DeviceSms {
    fun isDefault(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_SMS) == true
        } else {
            Telephony.Sms.getDefaultSmsPackage(context) == context.packageName
        }

    fun canRead(context: Context): Boolean =
        isDefault(context) && context.checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED

    fun roleIntent(context: Context): Intent? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val manager = context.getSystemService(RoleManager::class.java) ?: return null
            return if (manager.isRoleAvailable(RoleManager.ROLE_SMS)) {
                manager.createRequestRoleIntent(RoleManager.ROLE_SMS)
            } else null
        }
        @Suppress("DEPRECATION")
        return Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT)
            .putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, context.packageName)
    }

    fun recipient(data: Uri?): String =
        data?.schemeSpecificPart.orEmpty().substringBefore('?').trim()

    fun replyAddress(recipient: String): String? {
        val normalized = com.example.domain.IranianMobileOperators.normalizeDialAddress(recipient) ?: return null
        if (normalized.count(Char::isDigit) !in 7..15) return null
        val networkAddress = if (normalized.startsWith("0098")) "+98" + normalized.drop(4) else normalized
        return networkAddress.takeIf(PhoneNumberUtils::isGlobalPhoneNumber)
    }

    fun canSendTo(recipient: String): Boolean = replyAddress(recipient) != null

    internal fun deliveryTimes(context: Context) =
        context.getSharedPreferences("sms_confirmed_delivery", Context.MODE_PRIVATE)

    fun numberKey(address: String): String {
        if (address.any(Char::isLetter)) return address.trim().lowercase()
        val number = com.example.domain.IranianMobileOperators.normalizeDialAddress(address)
            ?: PhoneNumberUtils.normalizeNumber(address)
        return when {
            number.startsWith("+98") && number.length == 13 -> "0" + number.drop(3)
            number.startsWith("0098") && number.length == 14 -> "0" + number.drop(4)
            number.startsWith("98") && number.length == 12 -> "0" + number.drop(2)
            else -> number.ifEmpty { address.trim() }
        }
    }

    fun addressVariants(address: String): Set<String> {
        if (address.any(Char::isLetter)) return setOf(address)
        val number = numberKey(address)
        val variants = linkedSetOf(address, number)
        if (number.length == 11 && number.startsWith('0')) {
            variants += "+98" + number.drop(1)
            variants += "0098" + number.drop(1)
            variants += "98" + number.drop(1)
        }
        return variants
    }

    internal fun reactionLinks(context: Context) =
        context.getSharedPreferences("sms_reaction_links", Context.MODE_PRIVATE)

    data class Line(val id: Int, val label: String)

    @android.annotation.SuppressLint("MissingPermission")
    fun activeLines(context: Context): List<Line> {
        if (context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) return emptyList()
        return try {
            context.getSystemService(SubscriptionManager::class.java)?.activeSubscriptionInfoList.orEmpty().map {
                Line(it.subscriptionId, "SIM ${it.simSlotIndex + 1} · ${it.displayName}")
            }
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    suspend fun simPreference(context: Context, address: String): SimPreference =
        UserPreferencesRepository(context).organization.first().simPreferences[numberKey(address)] ?: SimPreference()

    internal suspend fun preferredSubscription(context: Context, address: String): Int? {
        val policy = simPreference(context, address)
        if (policy.mode == SimMode.DEFAULT) return null
        if (policy.mode == SimMode.ASK) error("Choose a SIM in the conversation before sending.")
        if (policy.mode == SimMode.FIXED) return checkNotNull(policy.fixedLine) { "Choose an active SIM." }
        val numbers = ContactNotificationRead(context).resolveKeys(address).flatMap(::addressVariants).distinct()
        val chosen = if (numbers.isEmpty()) null else context.contentResolver.query(
            Telephony.Sms.Sent.CONTENT_URI, arrayOf(Telephony.Sms.SUBSCRIPTION_ID),
            "${Telephony.Sms.ADDRESS} IN (${numbers.joinToString(",") { "?" }}) AND ${Telephony.Sms.SUBSCRIPTION_ID} >= 0",
            numbers.toTypedArray(), "${Telephony.Sms.DATE} DESC, ${Telephony.Sms._ID} DESC"
        )?.use { if (it.moveToFirst()) it.getInt(0) else null }
        return checkNotNull(chosen) { "No previous SIM is available. Select a SIM before sending." }
    }

    suspend fun send(
        context: Context, recipient: String, body: String, reactionTo: Long? = null,
        subscriptionId: Int? = null, reportFailure: Boolean = false,
        onPrepared: (Long, Long) -> Unit = { _, _ -> }
    ) = withContext(Dispatchers.IO) {
        check(isDefault(context)) { "Set QuietBox as your default SMS app first." }
        check(context.checkSelfPermission(Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED) {
            "Grant QuietBox permission to send SMS."
        }
        val target = replyAddress(recipient)
        require(target != null && body.isNotBlank()) { "Enter a phone number and a message." }

        // A caller-selected subscription is a contract, not a hint. Never fall back
        // to another SIM if this line disappeared or can no longer be verified.
        val selected = subscriptionId ?: preferredSubscription(context, recipient)
        if (selected != null) {
            check(activeLines(context).any { it.id == selected }) {
                "The selected SIM is unavailable. Choose an active SIM before sending."
            }
        }
        val outgoingLine = selected ?: SubscriptionManager.getDefaultSmsSubscriptionId().takeIf { it >= 0 }
        val resolver = context.contentResolver
        val createdAt = System.currentTimeMillis()
        val inserted = checkNotNull(resolver.insert(Telephony.Sms.Outbox.CONTENT_URI, ContentValues().apply {
            put(Telephony.Sms.ADDRESS, target)
            put(Telephony.Sms.BODY, body)
            put(Telephony.Sms.DATE, createdAt)
            put(Telephony.Sms.READ, 1)
            put(Telephony.Sms.SEEN, 1)
            put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_OUTBOX)
            put(Telephony.Sms.STATUS, Telephony.Sms.STATUS_NONE)
            outgoingLine?.let { put(Telephony.Sms.SUBSCRIPTION_ID, it) }
        })) { "Could not save this SMS to the phone." }

        val id = ContentUris.parseId(inserted)
        val uri = uri(id)
        var submitting = false
        try {
            if (reactionTo != null) {
                check(reactionLinks(context).edit().putLong(id.toString(), reactionTo).commit()) {
                    "Could not save the reaction."
                }
            }
            @Suppress("DEPRECATION")
            val manager = when {
                outgoingLine == null -> SmsManager.getDefault()
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                    context.getSystemService(SmsManager::class.java).createForSubscriptionId(outgoingLine)
                else -> SmsManager.getSmsManagerForSubscriptionId(outgoingLine)
            }
            val parts = manager.divideMessage(body)
            val callbacks = ArrayList(parts.indices.map { part ->
                val callback = Intent(context, SmsSendResultReceiver::class.java)
                    .setData(uri.buildUpon().appendQueryParameter("part", part.toString())
                        .appendQueryParameter("total", parts.size.toString())
                        .appendQueryParameter("created", createdAt.toString()).build())
                    .putExtra("notify_failure", reportFailure)
                PendingIntent.getBroadcast(context, 0, callback, PendingIntent.FLAG_IMMUTABLE)
            })
            val delivery = ArrayList(parts.indices.map { part ->
                val callback = Intent(context, SmsDeliveryReceiver::class.java)
                    .setData(uri.buildUpon().appendQueryParameter("part", part.toString())
                        .appendQueryParameter("total", parts.size.toString())
                        .appendQueryParameter("created", createdAt.toString()).build())
                PendingIntent.getBroadcast(context, 0, callback, PendingIntent.FLAG_MUTABLE)
            })
            SendProgress.register(context, uri, parts.size, createdAt)
            onPrepared(id, createdAt)
            submitting = true
            if (parts.size == 1) {
                manager.sendTextMessage(target, null, parts.single(), callbacks.single(), delivery.single())
            } else {
                manager.sendMultipartTextMessage(target, null, parts, callbacks, delivery)
            }
        } catch (e: RuntimeException) {
            if (submitting) {
                // A binder failure at handoff may still leave callbacks outstanding.
                throw SmsHandoffUnconfirmed(id, e)
            }
            SendProgress.remove(context, uri)
            resolver.update(uri, messageType(Telephony.Sms.MESSAGE_TYPE_FAILED),
                "${Telephony.Sms.DATE} = ?", arrayOf(createdAt.toString()))
            throw e
        }
        // Retain the previous attempt for audit and delivery reconciliation.
        id
    }

    suspend fun recoverSendResults(context: Context) = withContext(Dispatchers.IO) {
        if (isDefault(context)) SendProgress.recover(context)
    }

    fun messageType(type: Int) = ContentValues().apply { put(Telephony.Sms.TYPE, type) }
    fun uri(id: Long): Uri = ContentUris.withAppendedId(Telephony.Sms.CONTENT_URI, id)
}

internal data class SmsSendParts(
    val total: Int,
    val acknowledged: Set<Int> = emptySet(),
    val failed: Boolean = false,
    val failedParts: Set<Int> = emptySet(),
    val createdAt: Long? = null
) {
    val terminalType: Int? get() = when {
        failed || failedParts.isNotEmpty() -> Telephony.Sms.MESSAGE_TYPE_FAILED
        acknowledged.size == total -> Telephony.Sms.MESSAGE_TYPE_SENT
        else -> null
    }

    fun record(part: Int, success: Boolean): SmsSendParts {
        if (part !in 0 until total || part in acknowledged || part in failedParts) return this
        return if (success) copy(acknowledged = acknowledged + part)
        else copy(failedParts = failedParts + part)
    }

    fun encode(): String =
        "$total:${if (failed) 1 else 0}:${acknowledged.joinToString(",")}:" +
            "${failedParts.joinToString(",")}:${createdAt ?: ""}"

    companion object {
        fun decode(value: String): SmsSendParts? {
            val fields = value.split(':')
            if (fields.size != 3 && fields.size != 5) return null
            val total = fields[0].toIntOrNull()?.takeIf { it in 1..255 } ?: return null
            fun parts(field: Int) = fields.getOrNull(field).orEmpty().split(',')
                .mapNotNull(String::toIntOrNull).filter { it in 0 until total }.toSet()
            return SmsSendParts(total, parts(2), fields[1] == "1", parts(3), fields.getOrNull(4)?.toLongOrNull())
        }
    }
}

internal object SendProgress {
    private fun store(context: Context) =
        context.getSharedPreferences("sms_send_progress", Context.MODE_PRIVATE)

    fun state(context: Context, uri: Uri): SmsSendParts? =
        store(context).getString(uri.toString(), null)?.let(SmsSendParts::decode)

    @Synchronized fun register(context: Context, uri: Uri, parts: Int, createdAt: Long) {
        check(store(context).edit().putString(uri.toString(), SmsSendParts(parts, createdAt = createdAt).encode()).commit()) {
            "Could not store SMS send state."
        }
    }

    @Synchronized fun remove(context: Context, uri: Uri) {
        store(context).edit().remove(uri.toString()).commit()
    }

    @Synchronized fun recover(context: Context) {
        store(context).all.forEach { (key, value) ->
            val state = (value as? String)?.let(SmsSendParts::decode) ?: return@forEach
            val uri = Uri.parse(key)
            runCatching { reconcile(context, uri, state) }
        }
    }

    @Synchronized
    fun completePart(context: Context, uri: Uri, part: Int, total: Int?, createdAt: Long?, success: Boolean): Int {
        val previous = state(context, uri)
        if (previous == null) {
            // Callbacks before durable per-part state may report a failure, but cannot prove success.
            if (total != null || success) return 0
            return reconcile(context, uri, SmsSendParts(1, failed = true))
        }
        if (previous.total != total || previous.createdAt != createdAt || part !in 0 until previous.total) return 0
        val next = previous.record(part, success)
        if (next != previous && !store(context).edit().putString(uri.toString(), next.encode()).commit()) return 0
        return reconcile(context, uri, next)
    }

    private fun reconcile(context: Context, uri: Uri, state: SmsSendParts): Int {
        val resolver = context.contentResolver
        val row = resolver.query(uri, arrayOf(Telephony.Sms.TYPE, Telephony.Sms.DATE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) to cursor.getLong(1) else -1 to -1L
            } ?: return 0
        val (existingType, date) = row
        if (existingType == -1 || (state.createdAt != null && date != state.createdAt)) {
            remove(context, uri)
            return 0
        }
        val type = state.terminalType ?: return 0
        if (existingType != Telephony.Sms.MESSAGE_TYPE_OUTBOX) {
            if (existingType != Telephony.Sms.MESSAGE_TYPE_FAILED) remove(context, uri)
            return 0
        }
        val values = DeviceSms.messageType(type).apply {
            if (type == Telephony.Sms.MESSAGE_TYPE_SENT) put(Telephony.Sms.DATE_SENT, System.currentTimeMillis())
        }
        val updated = resolver.update(uri, values,
            "${Telephony.Sms.TYPE} = ? AND ${Telephony.Sms.DATE} = ?",
            arrayOf(Telephony.Sms.MESSAGE_TYPE_OUTBOX.toString(), date.toString()))
        if (updated > 0 && type == Telephony.Sms.MESSAGE_TYPE_SENT) remove(context, uri)
        return if (type == Telephony.Sms.MESSAGE_TYPE_FAILED) updated else 0
    }
}

class SmsSendResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val data = intent.data ?: return
        val part = data.getQueryParameter("part")?.toIntOrNull() ?: return
        val total = data.getQueryParameter("total")?.toIntOrNull()
        val uri = data.buildUpon().clearQuery().build()
        val createdAt = data.getQueryParameter("created")?.toLongOrNull()
        val success = resultCode == Activity.RESULT_OK
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val failures = SendProgress.completePart(context, uri, part, total, createdAt, success)
                SmsSchedule.reconcileProviderResult(context, uri.lastPathSegment?.toLongOrNull(), createdAt)
                if (failures > 0 && intent.getBooleanExtra("notify_failure", false)) {
                    LocalNotificationHelper(context).showSmsNotice("Reply could not be sent", "Open QuietBox to check the conversation.")
                }
            } catch (_: RuntimeException) {
                // A stored result can be reconciled later after an access or provider failure.
            } finally {
                result.finish()
            }
        }
    }
}

class SmsDeliveryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val data = intent.data ?: return
        val part = data.getQueryParameter("part")?.toIntOrNull() ?: return
        val total = data.getQueryParameter("total")?.toIntOrNull()?.takeIf { it in 1..255 } ?: return
        if (part !in 0 until total) return
        val createdAt = data.getQueryParameter("created")?.toLongOrNull()
        val pdu = intent.getByteArrayExtra("pdu") ?: return
        val format = intent.getStringExtra("format") ?: return
        val report = runCatching { SmsMessage.createFromPdu(pdu, format) }.getOrNull() ?: return
        if (!report.isStatusReportMessage || report.status != 0) return
        val uri = data.buildUpon().clearQuery().build()
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                recordDelivery(context, uri, part, total, createdAt)
            } catch (_: SecurityException) {
                // A different SMS app may have acquired the role.
            } finally {
                result.finish()
            }
        }
    }

    companion object {
        @Synchronized
        private fun recordDelivery(context: Context, uri: Uri, part: Int, total: Int, createdAt: Long?) {
            if (!DeviceSms.isDefault(context)) return
            val store = context.getSharedPreferences("sms_delivery_progress", Context.MODE_PRIVATE)
            val created = context.contentResolver.query(uri, arrayOf(Telephony.Sms.DATE), null, null, null)
                ?.use { if (it.moveToFirst()) it.getLong(0) else null } ?: return
            if (createdAt != null && created != createdAt) return
            val key = if (createdAt == null) uri.toString() else "$uri:$createdAt"
            val parts = store.getStringSet(key, emptySet()).orEmpty() + part.toString()
            if (parts.size < total) {
                store.edit().putStringSet(key, parts).commit()
                return
            }
            try {
                val delivery = DeviceSms.deliveryTimes(context)
                val receiptKey = "${uri.lastPathSegment}:$created"
                val edit = delivery.edit()
                if (!delivery.contains(receiptKey)) {
                    val timestamps = delivery.all
                    if (timestamps.size >= 2048) timestamps.entries.minByOrNull { it.value as? Long ?: 0L }
                        ?.let { edit.remove(it.key) }
                    edit.putLong(receiptKey, System.currentTimeMillis())
                }
                if (!edit.commit()) return
                context.contentResolver.update(uri, ContentValues().apply {
                    put(Telephony.Sms.STATUS, Telephony.Sms.STATUS_COMPLETE)
                }, "${Telephony.Sms.DATE} = ?", arrayOf(created.toString()))
                store.edit().remove(key).commit()
            } catch (_: SecurityException) {
                // A different SMS app may have acquired the role.
            }
        }
    }
}

class QuickReplyService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val recipient = DeviceSms.recipient(intent?.data)
        val body = intent?.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty()
        if (intent?.action != "android.intent.action.RESPOND_VIA_MESSAGE" || !DeviceSms.canSendTo(recipient) || body.isBlank()) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        CoroutineScope(Dispatchers.Main).launch {
            try {
                DeviceSms.send(this@QuickReplyService, recipient, body)
            } catch (_: RuntimeException) {
                LocalNotificationHelper(this@QuickReplyService).showSmsNotice("SMS could not be sent", recipient)
            } finally {
                stopSelf(startId)
            }
        }
        return START_NOT_STICKY
    }
}

class UnsupportedMmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.WAP_PUSH_DELIVER_ACTION) {
            LocalNotificationHelper(context).showSmsNotice(
                "Incoming MMS is unsupported",
                "QuietBox supports text SMS. Use an MMS-capable default messaging app if you receive picture or group messages."
            )
        }
    }
}
