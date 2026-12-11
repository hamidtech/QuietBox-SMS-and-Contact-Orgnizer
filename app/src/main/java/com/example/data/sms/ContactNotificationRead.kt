package com.example.data.sms

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.Telephony.Sms
import androidx.core.content.ContextCompat

/** D18: only verified phone membership, never matching display names. */
internal fun contactReadKeys(senderKey: String, memberships: Map<String, Set<Long>>): Set<String> {
    if (senderKey.isBlank()) return emptySet()
    val owners = memberships[senderKey].orEmpty()
    if (owners.size != 1) return setOf(senderKey)
    return memberships.filterValues { it == owners }.keys + senderKey
}

data class ReadTarget(val id: Long, val address: String, val date: Long)
internal data class ContactReadOutcome(val readIds: Set<Long>, val complete: Boolean)

/** Called on the notification receiver's IO dispatcher, after validating its trigger. */
internal class ContactNotificationRead(private val context: Context) {
    private val resolver get() = context.contentResolver

    internal fun resolveKeys(address: String): Set<String> {
        val senderKey = DeviceSms.numberKey(address)
        if (senderKey.isBlank()) return emptySet()
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) !=
            PackageManager.PERMISSION_GRANTED) return setOf(senderKey)
        val memberships = mutableMapOf<String, MutableSet<Long>>()
        try {
            // Use the same aggregated contact IDs as the Contacts Provider, not name or fuzzy matches.
            resolver.query(Phone.CONTENT_URI, arrayOf(Phone.CONTACT_ID, Phone.NUMBER),
                null, null, null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    if (cursor.isNull(0)) continue
                    val key = DeviceSms.numberKey(cursor.getString(1).orEmpty())
                    if (key.isNotBlank()) memberships.getOrPut(key) { mutableSetOf() }.add(cursor.getLong(0))
                }
            } ?: return setOf(senderKey)
        } catch (_: RuntimeException) {
            return setOf(senderKey)
        }
        return contactReadKeys(senderKey, memberships)
    }

    fun mark(address: String, triggerId: Long, triggerDate: Long, cutoff: Long): ContactReadOutcome {
        val marked = linkedSetOf<Long>()
        if (!DeviceSms.isDefault(context)) return ContactReadOutcome(marked, false)
        val keys = resolveKeys(address)
        val targets = mutableListOf<ReadTarget>()
        // Snapshot IDs and exact provider addresses. No notification history cap; do not
        // select messages timestamped after the Read gesture.
        resolver.query(Sms.Inbox.CONTENT_URI,
            arrayOf(Sms._ID, Sms.ADDRESS, Sms.DATE),
            "${Sms.READ} = ? AND ${Sms.DATE} <= ?",
            arrayOf("0", cutoff.toString()), null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val raw = cursor.getString(1).orEmpty()
                val date = cursor.getLong(2)
                if (DeviceSms.numberKey(raw) in keys ||
                    (id == triggerId && date == triggerDate && raw == address)) {
                    targets.add(ReadTarget(id, raw, date))
                }
            }
        } ?: return ContactReadOutcome(marked, false)
        // The trigger may have been read elsewhere while its old notification was visible.
        if (targets.none { it.id == triggerId } && triggerDate <= cutoff) {
            targets.add(ReadTarget(triggerId, address, triggerDate))
        }

        return markTargets(targets)
    }

    fun markTargets(targets: List<ReadTarget>): ContactReadOutcome {
        val marked = linkedSetOf<Long>()
        var complete = true
        // Batch by exact raw address with bounded SQL argument counts. Match both ID and
        // date to avoid updating a replaced row. Verify partial provider results before
        // reconciling local state. Other senders and post-snapshot rows are not selected.
        for ((raw, group) in targets.groupBy(ReadTarget::address)) {
            for (chunk in group.chunked(100)) {
                if (!DeviceSms.isDefault(context)) return ContactReadOutcome(marked, false)
                val pairs = chunk.joinToString(" OR ") { "(${Sms._ID} = ? AND ${Sms.DATE} = ?)" }
                val selection = "${Sms.ADDRESS} = ? AND ${Sms.TYPE} = ? AND ($pairs)"
                val args = (listOf(raw, Sms.MESSAGE_TYPE_INBOX.toString()) +
                    chunk.flatMap { listOf(it.id.toString(), it.date.toString()) }).toTypedArray()
                try {
                    val count = resolver.update(Sms.CONTENT_URI, ContentValues().apply {
                        put(Sms.READ, 1)
                        put(Sms.SEEN, 1)
                    }, selection, args)
                    if (count == chunk.size) {
                        marked.addAll(chunk.map(ReadTarget::id))
                    } else {
                        // Deleted/stale rows are not assumed read. Confirm actual provider state.
                        resolver.query(Sms.CONTENT_URI, arrayOf(Sms._ID),
                            "$selection AND ${Sms.READ} = 1 AND ${Sms.SEEN} = 1", args, null)
                            ?.use { cursor -> while (cursor.moveToNext()) marked.add(cursor.getLong(0)) }
                        if (chunk.any { it.id !in marked }) complete = false
                    }
                } catch (_: SecurityException) {
                    return ContactReadOutcome(marked, false)
                } catch (_: RuntimeException) {
                    complete = false
                }
            }
        }
        return ContactReadOutcome(marked, complete)
    }
}
