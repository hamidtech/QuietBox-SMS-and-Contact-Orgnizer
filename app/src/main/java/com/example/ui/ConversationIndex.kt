package com.example.ui

import com.example.data.local.InboxMessageEntity
import com.example.data.sms.DeviceSms
import com.example.data.sms.DeviceSmsMessage
import com.example.domain.DeviceContact
import com.example.domain.MessagePriority
import com.example.domain.CategoryMove
import com.example.domain.MessageSearch
import com.example.domain.SearchMatch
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
    val unread: Boolean,
    val unreadCount: Int = 0,
    val knownContact: Boolean = false,
    val draftKey: String = key
)

class ConversationIndex private constructor(
    private val all: List<ConversationPreview>,
    private val categories: Map<String, List<ConversationPreview>>,
    private val threads: Map<String, List<Entry>>
) {
    fun previews(categoryId: String?): List<ConversationPreview> =
        if (categoryId == null) all else categories[categoryId].orEmpty()

    suspend fun search(categoryId: String?, query: String, mode: SearchMatch = SearchMatch.CONTAINS): List<ConversationPreview> {
        val matcher = MessageSearch(query, mode)
        if (!matcher.valid) return emptyList()
        val rows = previews(categoryId)
        if (query.isBlank()) return rows
        val coroutine = currentCoroutineContext()
        return rows.filter { row ->
            coroutine.ensureActive()
            matcher.matches(row.key) || matcher.matches(row.name) ||
                threads[row.key].orEmpty().any { matcher.matches(it.body) }
        }
    }

    private data class Entry(
        val address: String, val name: String, val body: String, val time: Long,
        val unread: Boolean, val spam: Boolean
    )

    companion object {
        suspend fun build(
            incoming: List<InboxMessageEntity>, outgoing: List<DeviceSmsMessage>,
            contacts: List<DeviceContact>, categories: List<SmsCategory>,
            legacyMoves: Map<String, String> = emptyMap(),
            oneTimeMoves: Map<String, CategoryMove> = emptyMap(),
            rules: Map<String, String> = emptyMap()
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
                val unreadCount = entries.count { it.unread }
                fun preview(entry: Entry, count: Int = unreadCount) = ConversationPreview(
                    key, entry.address, name, contact?.photoUri, entry.body, entry.time, count > 0, count,
                    knownContact = contact != null,
                    draftKey = contact?.phones?.map(DeviceSms::numberKey)?.filter(String::isNotBlank)?.minOrNull() ?: key
                )

                all.add(preview(recent))
                val matches = mutableMapOf<String, Entry>()
                val counts = mutableMapOf<String, Int>()
                entries.forEach { entry ->
                    coroutine.ensureActive()
                    val matched = mutableSetOf<String>()
                    if (entry.spam) matched.add("spam")
                    val move = oneTimeMoves[key]?.takeIf { entry.time <= it.beforeOrAt }?.category
                    val assigned = (move ?: rules[key] ?: legacyMoves[key])?.takeIf { it in matchers }
                    if (assigned != null) matched.add(assigned)
                    else {
                        matched.addAll(exactMatches.getOrPut(entry.address) {
                            val sender = normalizedSmsSender(entry.address)
                            val exact = matchers.filterValues { it.matchesSender(sender) }.keys
                            if (exact.isNotEmpty()) exact.toList()
                            else matchers.filterValues { it.isFallback && it.matchesPrefix(sender) }.keys.toList()
                        })
                        if (keywordMatchers.isNotEmpty()) {
                            val words = " ${normalizedSmsWords(entry.body)} "
                            keywordMatchers.forEach { (id, matcher) -> if (matcher.matchesWords(words)) matched.add(id) }
                        }
                    }
                    for (id in matched) {
                        if ((matches[id]?.time ?: Long.MIN_VALUE) < entry.time) matches[id] = entry
                        if (entry.unread) counts[id] = (counts[id] ?: 0) + 1
                    }
                }
                matches.forEach { (id, entry) -> results.getValue(id).add(preview(entry, counts[id] ?: 0)) }
            }
            return ConversationIndex(
                all.sortedByDescending { it.time },
                results.mapValues { (_, rows) -> rows.sortedByDescending { it.time } },
                threads
            )
        }
    }
}
