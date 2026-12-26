package com.example.ui

import com.example.data.local.InboxMessageEntity
import com.example.data.sms.DeviceSms
import com.example.data.sms.DeviceSmsMessage
import com.example.domain.DeviceContact
import com.example.domain.CandidateClassification
import com.example.domain.isConfirmedSpam
import com.example.domain.ArchiveScope
import com.example.domain.CategoryClassificationInput
import com.example.domain.CategoryFilter
import com.example.domain.CategoryFilterRow
import com.example.domain.CategoryHierarchy
import com.example.domain.CategoryMove
import com.example.domain.CategorySearchScope
import com.example.domain.CategoryTaxonomy
import com.example.domain.ConversationOrganization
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
    val incomingSmsId: Long? = null,
    val categoryIds: List<String> = emptyList(),
    val isSpam: Boolean = false,
    val failed: Boolean = false
)

data class CategoryConversationCount(val conversations: Int, val unread: Int)

class ConversationIndex private constructor(
    private val all: List<ConversationPreview>,
    private val categories: Map<String, List<ConversationPreview>>,
    private val threads: Map<String, List<Entry>>,
    val taxonomy: CategoryTaxonomy,
    private val classificationConfig: ClassificationConfig,
    private val contactsByNumber: Map<String, DeviceContact>
) {
    private val latestInboxPreview = all.associateBy(ConversationPreview::key)
    private val categoryRowsByThread by lazy {
        categories.flatMap { (category, rows) -> rows.map { category to it } }
            .groupBy { it.second.key }
    }

    fun containsThread(key: String): Boolean = threads.containsKey(key)

    internal fun unreadTargets(filter: CategoryFilter, keys: Set<String>): List<com.example.data.sms.ReadTarget> {
        val categoryIds = filter.compile(taxonomy.hierarchy).categoryIds
        val matcher = MessageSearch(filter.query, filter.searchMatch)
        return keys.flatMap { key ->
            val displayName = latestInboxPreview[key]?.name.orEmpty()
            val matchesSender = filter.query.isBlank() || matcher.matches(key) || matcher.matches(displayName)
            threads[key].orEmpty().mapNotNull { entry ->
                val id = entry.id
                if (id == null || !entry.unread || entry.spam ||
                    (categoryIds != null && entry.classifiedAs.none { it in categoryIds }) ||
                    (filter.fromMillis != null && entry.time < filter.fromMillis) ||
                    (filter.toMillis != null && entry.time > filter.toMillis) ||
                    (filter.simId != null && entry.simId != filter.simId) ||
                    (filter.messageIntent != null && entry.intent != filter.messageIntent) ||
                    (!matchesSender && !matcher.matches(entry.body))) null
                else com.example.data.sms.ReadTarget(id, entry.address, entry.time)
            }
        }
    }

    fun previews(categoryId: String?): List<ConversationPreview> =
        if (categoryId == null) all else categories[categoryId].orEmpty()

    suspend fun previewsFor(categoryIds: Set<String>): List<ConversationPreview> {
        if (categoryIds.size == 1) return previews(categoryIds.first())
        val coroutine = currentCoroutineContext()
        val latestByKey = mutableMapOf<String, ConversationPreview>()
        categoryIds.forEach { id ->
            previews(id).forEach { row ->
                coroutine.ensureActive()
                val existing = latestByKey[row.key]
                if (existing == null || row.time > existing.time) latestByKey[row.key] = row
            }
        }
        return latestByKey.values.map { latest ->
            coroutine.ensureActive()
            val unread = threads[latest.key].orEmpty().count { entry ->
                coroutine.ensureActive()
                entry.unread && !entry.spam && entry.classifiedAs.any { it in categoryIds }
            }
            latest.copy(unread = unread > 0, unreadCount = unread)
        }.sortedByDescending { it.time }
    }

    suspend fun inboxBadgeCounts(archived: Set<String>): Map<String?, CategoryConversationCount> {
        val coroutine = currentCoroutineContext()
        var active = 0
        var unread = 0
        for (row in all) {
            coroutine.ensureActive()
            if (row.key in archived) continue
            active++
            unread += row.unreadCount
        }
        val spam = previews("spam")
        return mapOf(
            null to CategoryConversationCount(active, unread),
            "spam" to CategoryConversationCount(spam.size, spam.sumOf(ConversationPreview::unreadCount))
        )
    }

    suspend fun categoryCounts(
        hierarchy: CategoryHierarchy,
        organization: ConversationOrganization,
        archive: ArchiveScope
    ): Map<String?, CategoryConversationCount> {
        val coroutine = currentCoroutineContext()
        val total = mutableMapOf<String?, Int>()
        val unread = mutableMapOf<String?, Int>()
        val ancestors = mutableMapOf<String, List<String>>()
        val conversationCategories = mutableSetOf<String>()
        val messageCategories = mutableSetOf<String>()
        for (row in all) {
            coroutine.ensureActive()
            if (archive != ArchiveScope.ALL && (row.key in organization.archived) != (archive == ArchiveScope.ARCHIVED)) continue
            total[null] = (total[null] ?: 0) + 1
            unread[null] = (unread[null] ?: 0) + row.unreadCount
            conversationCategories.clear()
            for (entry in threads[row.key].orEmpty()) {
                coroutine.ensureActive()
                if (entry.classifiedAs.isEmpty()) continue
                messageCategories.clear()
                for (id in entry.classifiedAs) {
                    messageCategories.addAll(ancestors.getOrPut(id) {
                        if (hierarchy.node(id) == null) emptyList()
                        else listOf(id) + hierarchy.ancestors(id).map { it.id }
                    })
                }
                conversationCategories.addAll(messageCategories)
                if (entry.unread) for (id in messageCategories) unread[id] = (unread[id] ?: 0) + 1
            }
            for (id in conversationCategories) total[id] = (total[id] ?: 0) + 1
        }
        val spam = previews("spam")
        total["spam"] = spam.size
        unread["spam"] = spam.sumOf(ConversationPreview::unreadCount)
        return total.mapValues { (id, count) -> CategoryConversationCount(count, unread[id] ?: 0) }
    }

    suspend fun filterPreviews(
        filter: CategoryFilter,
        hierarchy: CategoryHierarchy,
        organization: ConversationOrganization
    ): List<ConversationPreview> {
        val search = MessageSearch(filter.query, filter.searchMatch)
        if (!search.valid) return emptyList()
        if (filter == CategoryFilter(searchMatch = filter.searchMatch)) {
            val coroutine = currentCoroutineContext()
            if (organization.archived.isEmpty() && organization.pinned.isEmpty()) return all
            return prioritizePinned(all.filter { row ->
                coroutine.ensureActive()
                row.key !in organization.archived
            }, organization.pinned)
        }
        val allMessages = filter.searchScope == CategorySearchScope.ALL_MESSAGES && filter.query.isNotBlank()
        if (allMessages) {
            val anywhere = filter.copy(categoryId = null, archive = ArchiveScope.ALL)
            val normal = matchPreviews(anywhere.copy(spam = false), hierarchy, organization, search)
            val spam = matchPreviews(anywhere.copy(spam = true), hierarchy, organization, search)
            val rows = (normal + spam).sortedByDescending { it.time }.distinctBy { it.key }
            return rankSearch(rows, search)
        }
        val isSpam = filter.spam || filter.categoryId == "spam"
        val current = if (isSpam) filter.copy(categoryId = null, archive = ArchiveScope.ALL, spam = true) else filter
        val matched = matchPreviews(current, hierarchy, organization, search)
        return if (filter.query.isBlank()) prioritizePinned(matched, organization.pinned) else rankSearch(matched, search)
    }

    private fun rankSearch(rows: List<ConversationPreview>, search: MessageSearch): List<ConversationPreview> =
        rows.map { it to search.identityRank(it.name, it.key, it.address) }
            .sortedWith(compareByDescending<Pair<ConversationPreview, Int>> { it.second }
                .thenByDescending { it.first.time }.thenBy { it.first.key }).map { it.first }

    private fun prioritizePinned(rows: List<ConversationPreview>, pinned: Set<String>): List<ConversationPreview> =
        if (pinned.isEmpty()) rows else rows.sortedByDescending { it.key in pinned }

    private suspend fun matchPreviews(
        filter: CategoryFilter,
        hierarchy: CategoryHierarchy,
        organization: ConversationOrganization,
        search: MessageSearch
    ): List<ConversationPreview> {
        val coroutine = currentCoroutineContext()
        val sender = filter.sender?.takeIf(String::isNotBlank)?.let(DeviceSms::numberKey)
        val compiled = filter.copy(query = "", sender = sender, fromMillis = null, toMillis = null,
            messageIntent = null, simId = null).compile(hierarchy)
        val categoryIds = compiled.categoryIds
        val rows = when {
            filter.spam -> previews("spam")
            categoryIds != null -> previewsFor(categoryIds)
            else -> all
        }
        val messageScoped = filter.fromMillis != null || filter.toMillis != null ||
            filter.messageIntent != null || filter.simId != null
        val matches = rows.mapNotNull { row ->
            coroutine.ensureActive()
            val entries = threads[row.key].orEmpty()
            val restricted = if (messageScoped) {
                entries.filter { entry ->
                    coroutine.ensureActive()
                    entry.spam == filter.spam &&
                        (categoryIds == null || entry.classifiedAs.any { it in categoryIds }) &&
                        (filter.fromMillis == null || entry.time >= filter.fromMillis) &&
                        (filter.toMillis == null || entry.time <= filter.toMillis) &&
                        (filter.messageIntent == null || entry.intent == filter.messageIntent) &&
                        (filter.simId == null || entry.simId == filter.simId)
                }
            } else null
            val preview = if (restricted == null) row else {
                val latest = restricted.maxByOrNull(Entry::time) ?: return@mapNotNull null
                val unread = if (filter.spam) 0 else restricted.count(Entry::unread)
                val incomingId = restricted.asSequence().filter { it.id != null }.maxByOrNull(Entry::time)?.id
                row.copy(
                    body = latest.body, time = latest.time, unread = unread > 0,
                    unreadCount = unread, incomingSmsId = incomingId, failed = latest.failed
                )
            }
            val allowed = compiled.matches(
                CategoryFilterRow(
                    categoryIds = row.categoryIds,
                    unread = preview.unread,
                    knownContact = row.knownContact,
                    archived = row.key in organization.archived,
                    spam = filter.spam,
                    pinned = row.key in organization.pinned,
                    sender = row.key,
                    time = preview.time,
                    searchText = ""
                )
            )
            val matchesText = allowed && (filter.query.isBlank() || search.matches(row.key) || search.matches(row.name) ||
                (restricted ?: entries).any { entry ->
                    coroutine.ensureActive()
                    entry.spam == filter.spam && search.matches(entry.body)
                })
            if (!matchesText) return@mapNotNull null
            val latest = if (!filter.spam && categoryIds != null && !messageScoped) latestInboxPreview[row.key] else null
            if (latest == null) preview else preview.copy(body = latest.body, time = latest.time, failed = latest.failed)
        }
        return if (messageScoped || categoryIds != null) matches.sortedByDescending(ConversationPreview::time) else matches
    }

    suspend fun search(categoryId: String?, query: String, mode: SearchMatch = SearchMatch.CONTAINS): List<ConversationPreview> {
        return searchRows(previews(categoryId), categoryId == "spam", query, mode)
    }

    suspend fun searchRows(rows: List<ConversationPreview>, spam: Boolean, query: String, mode: SearchMatch): List<ConversationPreview> {
        val matcher = MessageSearch(query, mode)
        if (!matcher.valid) return emptyList()
        if (query.isBlank()) return rows
        val coroutine = currentCoroutineContext()
        return rows.filter { row ->
            coroutine.ensureActive()
            matcher.matches(row.key) || matcher.matches(row.name) ||
                threads[row.key].orEmpty().any {
                    coroutine.ensureActive()
                    it.spam == spam && matcher.matches(it.body)
                }
        }
    }

    private data class Entry(
        val address: String, val name: String, val body: String, val time: Long,
        val unread: Boolean, val spam: Boolean, val id: Long? = null, val category: String? = null,
        val ruleCategory: String? = null
    ) {
        var classifiedAs: Set<String> = emptySet()
        var intent: String? = null
        var simId: Int? = null
        var failed: Boolean = false
    }

    private data class ClassificationConfig(
        val categories: List<SmsCategory>,
        val legacy: Map<String, String>,
        val once: Map<String, CategoryMove>,
        val rules: Map<String, String>,
        val future: Map<String, List<com.example.domain.FutureCategoryMove>>
    )

    companion object {
        suspend fun build(
            incoming: List<InboxMessageEntity>, outgoing: List<DeviceSmsMessage>,
            contacts: List<DeviceContact>, categories: List<SmsCategory>,
            legacyMoves: Map<String, String> = emptyMap(),
            oneTimeMoves: Map<String, CategoryMove> = emptyMap(),
            rules: Map<String, String> = emptyMap(),
            taxonomy: CategoryTaxonomy = CategoryTaxonomy.resolve(categories),
            incomingSubscriptionIds: Map<Long, Int> = emptyMap(),
            futureMoves: Map<String, List<com.example.domain.FutureCategoryMove>> = emptyMap(),
            messageCategories: Map<Long, com.example.domain.MessageCategoryOverride> = emptyMap(),
            previous: ConversationIndex? = null
        ): ConversationIndex {
            val coroutine = currentCoroutineContext()
            val config = ClassificationConfig(categories, legacyMoves, oneTimeMoves, rules, futureMoves)
            val reuse = previous?.takeIf {
                it.classificationConfig == config && it.taxonomy.snapshot == null && taxonomy.snapshot == null
            }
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
                put(Entry(it.senderHandle, it.sender, it.body, it.receivedAtMillis, !it.isRead,
                    isConfirmedSpam(it.priority, it.filterReason), it.externalSmsId,
                    messageCategories[it.externalSmsId]?.takeIf { assignment ->
                        assignment.matches(it.senderHandle, it.receivedAtMillis)
                    }?.category, CandidateClassification.assignedCategory(it.filterReason)).apply {
                    simId = it.externalSmsId?.let(incomingSubscriptionIds::get)
                })
            }
            outgoing.forEach { message ->
                put(Entry(message.address, message.address, message.body, message.dateMillis, false, false,
                    category = messageCategories[message.id]?.takeIf { it.matches(message.address, message.dateMillis) }?.category).apply {
                    simId = message.subscriptionId
                    failed = message.isFailed
                })
            }

            val results = linkedMapOf<String, MutableList<ConversationPreview>>("spam" to mutableListOf())
            val matchers = categories.associate { category ->
                results[category.id] = mutableListOf()
                category.id to SmsCategoryMatcher(category)
            }
            fun knownAssignment(id: String?): String? = id?.takeIf { taxonomy.hierarchy.node(it) != null }
            val keywordMatchers = matchers.filterValues { it.hasKeywords }
            val exactMatches = mutableMapOf<String, List<String>>()
            val all = ArrayList<ConversationPreview>(threads.size)
            val indexedThreads = linkedMapOf<String, List<Entry>>()
            threads.forEach { (key, entries) ->
                coroutine.ensureActive()
                val contact = byNumber[key]
                val previousThread = reuse?.threads?.get(key)
                // Reuse the entire projection for unchanged conversations, including category rows.
                // Entry equality covers sender/body/time/read/spam and per-message assignments;
                // SIM and failure flags live outside the data-class constructor.
                if (reuse != null && previousThread != null && reuse.contactsByNumber[key] == contact &&
                    previousThread.size == entries.size && entries.indices.all { i ->
                        coroutine.ensureActive()
                        val old = previousThread[i]
                        val new = entries[i]
                        old == new && old.simId == new.simId && old.failed == new.failed
                    }) {
                    indexedThreads[key] = previousThread
                    reuse.latestInboxPreview[key]?.let(all::add)
                    reuse.categoryRowsByThread[key].orEmpty().forEach { (id, row) ->
                        results.getOrPut(id, ::mutableListOf).add(row)
                    }
                    return@forEach
                }
                indexedThreads[key] = entries
                val recent = entries.maxBy { it.time }
                val name = contact?.displayName ?: entries.firstOrNull { it.name.isNotBlank() && it.name != it.address }?.name
                    ?: recent.address.ifBlank { "Unknown sender" }
                val unreadCount = entries.count { it.unread && !it.spam }
                val incomingId = entries.filter { !it.spam && it.id != null }.maxByOrNull { it.time }?.id
                fun preview(entry: Entry, count: Int, categories: List<String> = emptyList()) = ConversationPreview(
                    key, entry.address, name, contact?.photoUri, entry.body, entry.time, count > 0, count,
                    knownContact = contact != null, incomingSmsId = if (entry.spam) entry.id else incomingId,
                    categoryIds = categories, isSpam = entry.spam, failed = entry.failed
                )
                // Re-use deterministic local intent analysis from the last complete in-memory index.
                // No persisted SMS cache; changed bodies and external taxonomy are recomputed.
                val previousIntents = previous?.takeIf { it.taxonomy.snapshot == null && taxonomy.snapshot == null }
                    ?.threads?.get(key)?.filterNot { it.spam }?.associateBy { it.body }
                // Only classification inputs matter; unread/SIM/delivery changes still refresh projection.
                // Key includes per-message overrides and rule category, so changes cannot reuse stale labels.
                val previousLabels = reuse?.threads?.get(key)?.associateBy { it.copy(unread = false) }
                val matches = mutableMapOf<String, Entry>()
                val counts = mutableMapOf<String, Int>()
                entries.forEach entryLoop@{ entry ->
                    coroutine.ensureActive()
                    val matched = mutableSetOf<String>()
                    if (entry.spam) {
                        if ((matches["spam"]?.time ?: Long.MIN_VALUE) < entry.time) matches["spam"] = entry
                        return@entryLoop
                    }
                    val cachedLabels = previousLabels?.get(entry.copy(unread = false))
                    if (cachedLabels != null) {
                        entry.classifiedAs = cachedLabels.classifiedAs
                        entry.intent = cachedLabels.intent
                        for (id in entry.classifiedAs) {
                            if ((matches[id]?.time ?: Long.MIN_VALUE) < entry.time) matches[id] = entry
                            if (entry.unread) counts[id] = (counts[id] ?: 0) + 1
                        }
                        return@entryLoop
                    }
                    val move = oneTimeMoves[key]?.takeIf { entry.time <= it.beforeOrAt }?.category
                    val assigned = knownAssignment(entry.category) ?: knownAssignment(move) ?:
                        knownAssignment(futureMoves[key]?.filter { entry.time > it.after }?.maxByOrNull { it.after }?.category) ?:
                         knownAssignment(rules[key]) ?: knownAssignment(legacyMoves[key]) ?: knownAssignment(entry.ruleCategory)
                    val external = taxonomy.snapshot?.let {
                        taxonomy.classification(CategoryClassificationInput(entry.address, entry.body))
                    }
                    val cached = previousIntents?.get(entry.body)
                    entry.intent = if (cached != null) cached.intent
                        else external?.messageIntent ?: com.example.domain.LocalMessageIntent.detect(entry.body)
                    if (assigned != null) {
                        matched.add(assigned)
                    } else if (external != null && (external.categoryIds.isNotEmpty() || external.organizationId != null)) {
                        matched.addAll(external.categoryIds)
                        external.organizationId?.let(matched::add)
                    } else {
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
                    if (matched.isNotEmpty()) entry.classifiedAs = matched
                    for (id in matched) {
                        if ((matches[id]?.time ?: Long.MIN_VALUE) < entry.time) matches[id] = entry
                        if (entry.unread) counts[id] = (counts[id] ?: 0) + 1
                    }
                }
                val matchedCategories = matches.keys.filterNot { it == "spam" }
                entries.filterNot { it.spam }.maxByOrNull { it.time }?.let { normal ->
                    all.add(preview(normal, unreadCount, matchedCategories))
                }
                matches.forEach { (id, entry) ->
                    val badges = if (id == "spam") listOf(id) else listOf(id) + matchedCategories.filterNot { it == id }
                    results.getOrPut(id, ::mutableListOf).add(preview(entry, counts[id] ?: 0, badges))
                }
            }
            return ConversationIndex(
                all.sortedByDescending { it.time },
                results.mapValues { (_, rows) -> rows.sortedByDescending { it.time } },
                indexedThreads,
                taxonomy, config, byNumber
            )
        }
    }
}
