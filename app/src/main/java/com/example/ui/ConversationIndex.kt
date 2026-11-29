package com.example.ui

import com.example.data.local.InboxMessageEntity
import com.example.data.sms.DeviceSms
import com.example.data.sms.DeviceSmsMessage
import com.example.domain.DeviceContact
import com.example.domain.MessagePriority
import com.example.domain.PersianSpamModel
import com.example.domain.SmsCategory
import com.example.domain.SmsCategoryMatcher
import com.example.domain.normalizedSmsSender
import com.example.domain.normalizedSmsWords
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

data class ConversationPreview(
    val key: String,
    val address: String,
    val name: String,
    val photoUri: String?,
    val body: String,
    val time: Long,
    val unread: Boolean
)

class ConversationIndex private constructor(
    private val all: List<ConversationPreview>,
    private val categories: Map<String, List<ConversationPreview>>,
    private val threads: Map<String, List<Entry>>
) {
    fun previews(categoryId: String?): List<ConversationPreview> =
        if (categoryId == null) all else categories[categoryId].orEmpty()

    suspend fun search(categoryId: String?, query: String): List<ConversationPreview> {
        val needle = PersianSpamModel.normalize(query.trim())
        val rows = previews(categoryId)
        if (needle.isEmpty()) return rows
        val coroutine = currentCoroutineContext()
        return rows.filter { row ->
            coroutine.ensureActive()
            row.key.contains(needle) || PersianSpamModel.normalize(row.name).contains(needle) ||
                threads[row.key].orEmpty().any { PersianSpamModel.normalize(it.body).contains(needle) }
        }
    }

    private data class Entry(
        val address: String, val name: String, val body: String, val time: Long,
        val unread: Boolean, val spam: Boolean
    )

    companion object {
        suspend fun build(
            incoming: List<InboxMessageEntity>, outgoing: List<DeviceSmsMessage>,
            contacts: List<DeviceContact>, categories: List<SmsCategory>
        ): ConversationIndex {
            val coroutine = currentCoroutineContext()
            val byNumber = mutableMapOf<String, DeviceContact>()
            val contactOrder = compareBy<DeviceContact> { it.isStarred }.thenBy { it.photoUri != null }
            contacts.forEach { contact ->
                contact.phones.forEach { phone ->
                    val number = DeviceSms.numberKey(phone)
                    val existing = byNumber[number]
                    if (existing == null || contactOrder.compare(contact, existing) > 0) byNumber[number] = contact
                }
            }
            val senderKeys = mutableMapOf<String, String>()
            val threads = linkedMapOf<String, MutableList<Entry>>()
            fun put(entry: Entry) {
                coroutine.ensureActive()
                val key = senderKeys.getOrPut(entry.address) { DeviceSms.numberKey(entry.address) }
                threads.getOrPut(key, ::ArrayList).add(entry)
            }
            incoming.forEach {
                put(Entry(it.senderHandle, it.sender, it.body, it.receivedAtMillis, !it.isRead, it.priority == MessagePriority.SPAM.name))
            }
            outgoing.forEach { put(Entry(it.address, it.address, it.body, it.dateMillis, false, false)) }

            val results = linkedMapOf<String, MutableList<ConversationPreview>>("spam" to mutableListOf())
            val matchers = categories.associate { category ->
                results[category.id] = mutableListOf()
                category.id to SmsCategoryMatcher(category)
            }
            val keywordMatchers = matchers.filterValues { it.hasKeywords }
            val exactMatches = mutableMapOf<String, List<String>>()
            val all = ArrayList<ConversationPreview>(threads.size)
            threads.forEach { (key, entries) ->
                coroutine.ensureActive()
                val recent = entries.maxBy { it.time }
                val contact = byNumber[key]
                val name = contact?.displayName ?: entries.firstOrNull { it.name.isNotBlank() && it.name != it.address }?.name
                    ?: recent.address.ifBlank { "Unknown sender" }
                val unread = entries.any { it.unread }
                fun preview(entry: Entry) = ConversationPreview(
                    key, entry.address, name, contact?.photoUri, entry.body, entry.time, unread
                )

                all.add(preview(recent))
                val matches = mutableMapOf<String, Entry>()
                fun record(id: String, entry: Entry) {
                    if ((matches[id]?.time ?: Long.MIN_VALUE) < entry.time) matches[id] = entry
                }
                entries.forEach { entry ->
                    coroutine.ensureActive()
                    if (entry.spam) record("spam", entry)
                    val exact = exactMatches.getOrPut(entry.address) {
                        val sender = normalizedSmsSender(entry.address)
                        matchers.filterValues { it.matchesSender(sender) }.keys.toList()
                    }
                    exact.forEach { record(it, entry) }
                    if (keywordMatchers.isNotEmpty()) {
                        val words = " ${normalizedSmsWords(entry.body)} "
                        keywordMatchers.forEach { (id, matcher) ->
                            if ((matches[id]?.time ?: Long.MIN_VALUE) < entry.time && matcher.matchesWords(words)) record(id, entry)
                        }
                    }
                }
                matches.forEach { (id, entry) -> results.getValue(id).add(preview(entry)) }
            }
            return ConversationIndex(
                all.sortedByDescending { it.time },
                results.mapValues { (_, rows) -> rows.sortedByDescending { it.time } },
                threads
            )
        }
    }
}
