package com.example.ui

import com.example.data.local.InboxSenderSummary
import com.example.data.sms.DeviceSms
import com.example.data.sms.DeviceSmsMessage
import com.example.domain.DeviceContact

/**
 * Lightweight, provisional default-Inbox rows. Category/history actions must wait for the
 * authoritative ConversationIndex. Grouping here merges equivalent raw provider addresses.
 */
internal object InboxSummary {
    fun build(
        incoming: List<InboxSenderSummary>,
        outgoing: List<DeviceSmsMessage>,
        contacts: List<DeviceContact>,
        hiddenKeys: Set<String>,
        pendingIds: Set<Long>
    ): List<ConversationPreview> {
        val contactOrder = compareBy<DeviceContact> { it.isStarred }.thenBy { it.photoUri != null }
        val byNumber = mutableMapOf<String, DeviceContact>()
        for (contact in contacts) for (phone in contact.phones) {
            val key = DeviceSms.numberKey(phone)
            val previous = byNumber[key]
            if (previous == null || contactOrder.compare(contact, previous) > 0) byNumber[key] = contact
        }
        val rows = linkedMapOf<String, ConversationPreview>()
        for (summary in incoming) {
            val message = summary.message
            val key = DeviceSms.numberKey(message.senderHandle)
            if (key in hiddenKeys || message.externalSmsId in pendingIds) continue
            val previous = rows[key]
            val contact = byNumber[key]
            val count = summary.unreadCount + (previous?.unreadCount ?: 0)
            val row = if (previous != null && previous.time >= message.receivedAtMillis) previous else
                ConversationPreview(key, message.senderHandle, contact?.displayName ?: message.sender.ifBlank { message.senderHandle },
                    contact?.photoUri, message.body, message.receivedAtMillis, count > 0,
                    knownContact = contact != null, incomingSmsId = message.externalSmsId)
            rows[key] = row.copy(unread = count > 0, unreadCount = count)
        }
        for (message in outgoing) {
            val key = DeviceSms.numberKey(message.address)
            if (key in hiddenKeys || message.id in pendingIds) continue
            val previous = rows[key]
            if (previous != null && previous.time >= message.dateMillis) continue
            val contact = byNumber[key]
            rows[key] = ConversationPreview(key, message.address, contact?.displayName ?: previous?.name ?: message.address,
                contact?.photoUri, message.body, message.dateMillis, previous?.unread ?: false,
                previous?.unreadCount ?: 0, knownContact = contact != null, incomingSmsId = previous?.incomingSmsId,
                failed = message.isFailed)
        }
        return rows.values.sortedByDescending { it.time }
    }
}
