package com.example.data.sms

import android.Manifest
import android.content.Context
import android.content.ContentValues
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.example.data.local.QuietBoxRepository
import com.example.domain.MessagePlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class SmsSyncResult(
    val newlyImportedCount: Int,
    val totalScannedCount: Int,
    val subscriptionIds: Map<Long, Int> = emptyMap()
)

class SmsSyncRepository(private val context: Context) {

    private companion object {
        val syncMutex = Mutex()
    }

    fun hasReadSmsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun resolveContactName(phoneOrAddress: String): String {
        val clean = phoneOrAddress.trim()
        if (clean.isEmpty()) return "Unknown Sender"
        val hasContacts = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasContacts) return clean

        return runCatching {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(clean)
            )
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(ContactsContract.PhoneLookup.DISPLAY_NAME)
                    val name = if (idx >= 0) cursor.getString(idx)?.trim() else null
                    if (!name.isNullOrEmpty()) return@runCatching name
                }
            }
            clean
        }.getOrDefault(clean)
    }

    suspend fun markDeviceSmsRead(id: Long, read: Boolean = true) = withContext(Dispatchers.IO) {
        if (!DeviceSms.isDefault(context)) return@withContext false
        context.contentResolver.update(DeviceSms.uri(id), ContentValues().apply {
            put(Telephony.Sms.READ, if (read) 1 else 0)
            put(Telephony.Sms.SEEN, if (read) 1 else 0)
        }, null, null) > 0
    }

    suspend fun loadConversation(address: String?, alternateNumbers: List<String> = emptyList()): List<DeviceSmsMessage> = withContext(Dispatchers.IO) {
        if (!DeviceSms.canRead(context)) return@withContext emptyList()
        val projection = arrayOf(Telephony.Sms._ID, Telephony.Sms.BODY, Telephony.Sms.DATE, Telephony.Sms.TYPE, Telephony.Sms.ADDRESS, Telephony.Sms.READ, Telephony.Sms.STATUS, Telephony.Sms.SUBSCRIPTION_ID, Telephony.Sms.DATE_SENT)
        val variants = address?.let { primary ->
            (listOf(primary) + alternateNumbers).flatMap(DeviceSms::addressVariants).distinct()
        }
        val reactionLinks = address?.let { DeviceSms.reactionLinks(context) }
        val deliveryTimes = address?.let { DeviceSms.deliveryTimes(context) }
        context.contentResolver.query(
            Telephony.Sms.CONTENT_URI, projection,
            if (variants == null) "${Telephony.Sms.TYPE} != ${Telephony.Sms.MESSAGE_TYPE_INBOX}"
            else "${Telephony.Sms.ADDRESS} IN (${variants.joinToString(",") { "?" }})",
            variants?.toTypedArray(),
            "${Telephony.Sms.DATE} DESC, ${Telephony.Sms._ID} DESC"
        )?.use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(0)
                    val type = cursor.getInt(3)
                    val date = cursor.getLong(2)
                    add(DeviceSmsMessage(
                        id, cursor.getString(1).orEmpty(), date, type,
                        cursor.getString(4).orEmpty(), cursor.getInt(5) != 0,
                        if (type == Telephony.Sms.MESSAGE_TYPE_INBOX) null
                        else reactionLinks?.getLong(id.toString(), -1L)?.takeIf { it >= 0 },
                        if (cursor.isNull(6)) Telephony.Sms.STATUS_NONE else cursor.getInt(6),
                        if (cursor.isNull(7)) null else cursor.getInt(7).takeIf { it >= 0 },
                        if (type == Telephony.Sms.MESSAGE_TYPE_SENT) cursor.getLong(8).takeIf { it > 0 } else null,
                        deliveryTimes?.getLong("$id:$date", 0L)?.takeIf { it > 0 }
                    ))
                }
            }
        }.orEmpty()
    }

    suspend fun syncInboxSms(repository: QuietBoxRepository): SmsSyncResult = withContext(Dispatchers.IO) {
        syncMutex.withLock { syncInboxLocked(repository) }
    }

    private suspend fun syncInboxLocked(repository: QuietBoxRepository): SmsSyncResult {
        if (!DeviceSms.canRead(context)) return SmsSyncResult(0, 0)

        repository.clearLegacyDismissals()
        val existingIds = repository.getSyncedExternalSmsIds()
        val existingRead = repository.getReadSmsIds()
        val becameRead = mutableListOf<Long>()
        val becameUnread = mutableListOf<Long>()
        val presentIds = mutableSetOf<Long>()
        val subscriptionIds = mutableMapOf<Long, Int>()
        val confirmedSpamToMarkRead = mutableListOf<Long>()
        var newlyImported = 0
        var scanned = 0
        val senderNames = mutableMapOf<String, String>()

        // Reconcile lightweight metadata; only new IDs need bodies and classification.
        // Never infer an empty inbox from a failed provider query.
        val newIds = mutableListOf<Long>()
        val metadata = arrayOf(Telephony.Sms._ID, Telephony.Sms.READ, Telephony.Sms.SUBSCRIPTION_ID)
        val snapshot = context.contentResolver.query(Telephony.Sms.Inbox.CONTENT_URI,
            metadata, null, null, null) ?: error("Could not read SMS metadata.")
        snapshot.use { cursor ->
            while (cursor.moveToNext()) {
                kotlinx.coroutines.currentCoroutineContext().ensureActive()
                val smsId = cursor.getLong(0)
                val isRead = cursor.getInt(1) != 0
                scanned++
                presentIds += smsId
                if (!cursor.isNull(2)) cursor.getInt(2).takeIf { it >= 0 }?.let { subscriptionIds[smsId] = it }
                if (smsId !in existingIds) newIds += smsId
                else if (isRead != (smsId in existingRead)) {
                    if (isRead) becameRead.add(smsId) else becameUnread.add(smsId)
                }
            }
        }
        val projection = arrayOf(Telephony.Sms._ID, Telephony.Sms.ADDRESS, Telephony.Sms.BODY,
            Telephony.Sms.DATE, Telephony.Sms.READ, Telephony.Sms.SUBSCRIPTION_ID)
        for (batch in newIds.chunked(300)) {
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            check(DeviceSms.canRead(context)) { "SMS access changed during synchronization." }
            val selection = "${Telephony.Sms._ID} IN (${batch.joinToString(",") { "?" }})"
            val details = context.contentResolver.query(Telephony.Sms.Inbox.CONTENT_URI, projection,
                selection, batch.map(Long::toString).toTypedArray(), null)
                ?: error("Could not read new SMS.")
            details.use { cursor ->
                while (cursor.moveToNext()) {
                    kotlinx.coroutines.currentCoroutineContext().ensureActive()
                    val smsId = cursor.getLong(0)
                    val address = cursor.getString(1).orEmpty()
                    val body = cursor.getString(2).orEmpty()
                    if (body.isBlank()) continue
                    val timestamp = cursor.getLong(3)
                    val isRead = cursor.getInt(4) != 0
                    if (!cursor.isNull(5)) cursor.getInt(5).takeIf { it >= 0 }?.let { subscriptionIds[smsId] = it }
                    val senderName = senderNames.getOrPut(address) { resolveContactName(address) }
                    val classification = repository.ingestMessage(
                        sender = senderName, senderHandle = address, subject = "", body = body,
                        platform = MessagePlatform.GOOGLE_MESSAGES, receivedAtMillis = timestamp,
                        externalSmsId = smsId, isRead = isRead)
                    if (!isRead && com.example.domain.isConfirmedSpam(classification.priority.name, classification.reason)) {
                        confirmedSpamToMarkRead.add(smsId)
                    }
                    newlyImported++
                }
            }
        }
        check(DeviceSms.canRead(context)) { "SMS access changed during synchronization." }
        repository.reconcileSmsRead(becameRead, becameUnread)
        // Remove only IDs known before the provider snapshot. Concurrent receiver
        // insertions are not deletion candidates, even between this call and DAO work.
        repository.removeMissingSms(presentIds, candidates = existingIds)

        for (id in confirmedSpamToMarkRead) markDeviceSmsRead(id)
        return SmsSyncResult(newlyImportedCount = newlyImported, totalScannedCount = scanned, subscriptionIds = subscriptionIds)
    }

    /**
     * Reads latest sent/received SMS timestamp per normalized phone number (10 digits)
     * so StaleContactAnalyzer can detect 6+ months of SMS inactivity accurately.
     */
    suspend fun loadLastSmsTimestampByPhone(limit: Int = 1500): Map<String, Long> =
        withContext(Dispatchers.IO) {
            if (!DeviceSms.canRead(context)) return@withContext emptyMap()

            val result = mutableMapOf<String, Long>()
            var count = 0

            runCatching {
                context.contentResolver.query(
                    Telephony.Sms.CONTENT_URI,
                    arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.DATE),
                    null,
                    null,
                    "${Telephony.Sms.DATE} DESC"
                )?.use { cursor ->
                    val addrIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                    val dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE)
                    while (cursor.moveToNext() && count < limit) {
                        count++
                        if (addrIdx < 0 || dateIdx < 0) continue
                        val addr = cursor.getString(addrIdx).orEmpty()
                        val date = cursor.getLong(dateIdx)
                        val normalized = normalizePhone(addr)
                        if (normalized.length >= 7) {
                            val prev = result[normalized] ?: 0L
                            if (date > prev) result[normalized] = date
                        }
                    }
                }
            }

            result
        }

    private fun normalizePhone(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        return if (digits.length > 10) digits.takeLast(10) else digits
    }
}

data class DeviceSmsMessage(
    val id: Long,
    val body: String,
    val dateMillis: Long,
    val type: Int,
    val address: String,
    val isRead: Boolean,
    val reactionTo: Long? = null,
    val status: Int = Telephony.Sms.STATUS_NONE,
    val subscriptionId: Int? = null,
    val sentAtMillis: Long? = null,
    val deliveredAtMillis: Long? = null
) {
    val isIncoming: Boolean get() = type == Telephony.Sms.MESSAGE_TYPE_INBOX
    val isDelivered: Boolean get() = type == Telephony.Sms.MESSAGE_TYPE_SENT && status == Telephony.Sms.STATUS_COMPLETE
    val isFailed: Boolean get() = type == Telephony.Sms.MESSAGE_TYPE_FAILED
    fun isSendUnknown(now: Long = System.currentTimeMillis()): Boolean =
        type == Telephony.Sms.MESSAGE_TYPE_OUTBOX && now >= dateMillis &&
            now - dateMillis >= SEND_CONFIRMATION_TIMEOUT_MILLIS

    companion object {
        // This is a UI uncertainty threshold, not a carrier failure or resend timer.
        const val SEND_CONFIRMATION_TIMEOUT_MILLIS = 120_000L
    }
}
