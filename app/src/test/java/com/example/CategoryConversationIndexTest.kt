package com.example

import com.example.data.local.InboxMessageEntity
import com.example.domain.ArchiveScope
import com.example.domain.CategoryClassification
import com.example.domain.CategoryClassificationInput
import com.example.domain.CategoryFilter
import com.example.domain.CategoryNode
import com.example.domain.CategorySearchScope
import com.example.domain.CategoryTaxonomy
import com.example.domain.CategoryTaxonomyProvider
import com.example.domain.CategoryTaxonomySnapshot
import com.example.domain.ConversationOrganization
import com.example.ui.CategoryConversationCount
import com.example.ui.ConversationIndex
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.system.measureNanoTime

class CategoryConversationIndexTest {
    private val fixtureNodes = listOf(
        CategoryNode("root", displayName = "Root"),
        CategoryNode("one", "root", "One"),
        CategoryNode("two", "root", "Two")
    )

    @Test
    fun contactIdentityRanksBeforePinnedMessageHits() = runBlocking {
        val taxonomy = taxonomy(fixtureNodes) { CategoryClassification(rulesetVersion = "fixture") }
        val rows = listOf(
            message(1, "Alice", "Exact sender", 1),
            message(2, "AliceWork", "Partial sender", 2),
            message(3, "Bob", "Alice", 3)
        )
        val organization = ConversationOrganization(pinned = setOf("bob"))
        val index = ConversationIndex.build(rows, emptyList(), emptyList(), emptyList(), taxonomy = taxonomy)
        val query = CategoryFilter(query = "Alice", searchScope = CategorySearchScope.ALL_MESSAGES)
        assertEquals(listOf("Alice", "AliceWork", "Bob"), index.filterPreviews(query, taxonomy.hierarchy, organization).map { it.address })
        assertEquals("Bob", index.filterPreviews(CategoryFilter(), taxonomy.hierarchy, organization).first().address)
    }

    @Test
    fun warmIndexReusesIntentWithoutStaleChangedBody() = runBlocking {
        val rows = listOf(message(1, "Sender", "Your balance is 500", 1))
        val cold = ConversationIndex.build(rows, emptyList(), emptyList(), emptyList())
        val changed = rows.map { it.copy(body = "Special offer today") }
        val warm = ConversationIndex.build(changed, emptyList(), emptyList(), emptyList(), previous = cold)
        val fresh = ConversationIndex.build(changed, emptyList(), emptyList(), emptyList())
        val filter = CategoryFilter(messageIntent = "promotion")
        assertEquals(fresh.filterPreviews(filter, fresh.taxonomy.hierarchy, ConversationOrganization()),
            warm.filterPreviews(filter, warm.taxonomy.hierarchy, ConversationOrganization()))
        assertEquals(1, warm.filterPreviews(filter, warm.taxonomy.hierarchy, ConversationOrganization()).size)
    }

    @Test
    fun unchangedThreadReusesProjectionAndChangedThreadMatchesFreshIndex() = runBlocking {
        val category = com.example.domain.SmsCategory("fixture", "Fixture", com.example.domain.CategoryColor.BLUE,
            keywords = listOf("invoice"))
        val messages = listOf(message(1, "Alpha", "invoice", 1), message(2, "Beta", "invoice", 2))
        val first = ConversationIndex.build(messages, emptyList(), emptyList(), listOf(category))
        val changed = messages.map { if (it.sender == "Beta") it.copy(isRead = true) else it }
        val warm = ConversationIndex.build(changed, emptyList(), emptyList(), listOf(category), previous = first)
        val fresh = ConversationIndex.build(changed, emptyList(), emptyList(), listOf(category))
        assertEquals(fresh.previews(null), warm.previews(null))
        assertEquals(fresh.previews("fixture"), warm.previews("fixture"))
        org.junit.Assert.assertSame(first.previews(null).last(), warm.previews(null).last())
        val newCategory = category.copy(keywords = listOf("unmatched"))
        val changedRule = ConversationIndex.build(changed, emptyList(), emptyList(), listOf(newCategory), previous = warm)
        assertTrue(changedRule.previews("fixture").isEmpty())
        assertTrue(warm.previews("fixture").isNotEmpty())
    }

    @Test
    fun fastSummaryMergesAliasesAndKeepsLatestSentWithoutLeakingMovedOrPending() {
        val a = message(1, "Fixture", "older", 1)
        val b = message(2, "FIXTURE", "newer", 2)
        val hidden = message(3, "Hidden", "private", 4)
        val pending = message(4, "Pending", "deleted", 5)
        val outgoing = com.example.data.sms.DeviceSmsMessage(5, "reply", 3, 2, "fixture", true)
        val summaries = listOf(a, b, hidden, pending).map { com.example.data.local.InboxSenderSummary(it, 1) }
        val row = com.example.ui.InboxSummary.build(summaries, listOf(outgoing), emptyList(),
            setOf("hidden"), setOf(4L)).single()
        assertEquals("reply", row.body)
        assertEquals(2, row.unreadCount)
        assertEquals(2L, row.incomingSmsId ?: -1L)
    }

    @Test
    fun composesHierarchyWithHistoricalSearchAndConversationFlags() = runBlocking {
        val taxonomy = taxonomy(fixtureNodes) { input ->
            val categories = if (input.body == "first invoice") setOf("one", "two") else setOf("one")
            CategoryClassification(categories, messageIntent = "invoice", rulesetVersion = "fixture")
        }
        val messages = listOf(
            message(1, "FixtureAlpha", "first invoice", timestamp = 1),
            message(2, "FixtureAlpha", "latest notice", timestamp = 2, read = true),
            message(3, "FixtureBeta", "archive invoice", timestamp = 3),
            message(4, "FixtureGamma", "spam invoice", timestamp = 4, spam = true)
        )
        val index = ConversationIndex.build(messages, emptyList(), emptyList(), emptyList(),
            taxonomy = taxonomy, incomingSubscriptionIds = mapOf(1L to 1, 2L to 2))
        val organization = ConversationOrganization(pinned = setOf("fixturealpha"), archived = setOf("fixturebeta"))
        val filter = CategoryFilter(categoryId = "root", query = "first invoice", unread = true,
            knownContact = false, pinnedOnly = true)

        val scoped = index.filterPreviews(filter, taxonomy.hierarchy, organization).single()
        assertEquals("latest notice", scoped.body)
        assertEquals(1, scoped.unreadCount)
        assertEquals(
            CategoryConversationCount(1, 1),
            index.categoryCounts(taxonomy.hierarchy, organization, ArchiveScope.ACTIVE)["root"]
        )
        assertEquals(
            CategoryConversationCount(2, 2),
            index.categoryCounts(taxonomy.hierarchy, organization, ArchiveScope.ALL)["root"]
        )
        assertEquals(
            index.categoryCounts(taxonomy.hierarchy, organization, ArchiveScope.ACTIVE)
                .filterKeys { it == null || it == "spam" },
            index.inboxBadgeCounts(organization.archived)
        )
        val direct = filter.copy(includeDescendants = false)
        assertTrue(index.filterPreviews(direct, taxonomy.hierarchy, organization).isEmpty())
        val simScoped = filter.copy(simId = 1, messageIntent = "invoice", fromMillis = 1, toMillis = 1)
        assertEquals("first invoice", index.filterPreviews(simScoped, taxonomy.hierarchy, organization).single().body)
        assertTrue(index.filterPreviews(simScoped.copy(simId = 2), taxonomy.hierarchy, organization).isEmpty())

        val globally = index.filterPreviews(CategoryFilter(categoryId = "two", query = "invoice",
            searchScope = CategorySearchScope.ALL_MESSAGES), taxonomy.hierarchy, organization)
        // All three are message-body hits; search no longer prioritizes pinned threads.
        assertEquals(listOf("fixturegamma", "fixturebeta", "fixturealpha"), globally.map { it.key })
        assertTrue(globally[0].isSpam)
        assertTrue(organization.pinned.contains("fixturealpha"))
        val spamOnly = index.filterPreviews(CategoryFilter(categoryId = "spam"),
            taxonomy.hierarchy, organization)
        assertEquals(listOf("fixturegamma"), spamOnly.map { it.key })
    }

    @Test
    fun categoryMembershipUsesHistoryButShowsTheLatestInboxMessage() = runBlocking {
        val taxonomy = taxonomy(fixtureNodes) { input ->
            CategoryClassification(setOf(if (input.body == "invoice") "one" else "two"), rulesetVersion = "fixture")
        }
        val index = ConversationIndex.build(
            listOf(
                message(1, "FixtureAlpha", "invoice", timestamp = 1),
                message(2, "FixtureAlpha", "new reply", timestamp = 2, read = true),
                message(3, "FixtureAlpha", "hidden spam", timestamp = 3, spam = true)
            ),
            emptyList(), emptyList(), emptyList(), taxonomy = taxonomy
        )
        val rows = index.filterPreviews(CategoryFilter(categoryId = "one"), taxonomy.hierarchy, ConversationOrganization())
        val row = rows.single()
        assertEquals("new reply", row.body)
        assertEquals(2L, row.time)
        assertEquals(1, row.unreadCount)
    }

    @Test
    fun buildsAndSwitchesViewsAtSyntheticScale() = runBlocking {
        for (size in listOf(1_000, 5_000, 30_000, 50_000, 100_000)) {
            val categoryCount = if (size <= 5_000) 500 else 1_000
            val nodes = List(categoryCount) { i ->
                CategoryNode(i.toString(), if (i == 0) null else ((i - 1) / 3).toString(), "Fixture category $i")
            }
            val taxonomy = taxonomy(nodes) { input ->
                val categoryId = input.body.substringAfterLast(' ').toInt() % (categoryCount - 1) + 1
                CategoryClassification(
                    categoryIds = setOf(categoryId.toString(), ((categoryId - 1) / 3).toString()),
                    rulesetVersion = "fixture"
                )
            }
            val organization = ConversationOrganization()
            val messages = List(size) { i ->
                message(i.toLong(), "Fixture${'A' + (i % 26)}${i % 1_000}", "Synthetic message $i", i.toLong(), read = i % 2 == 0)
            }
            val threadCount = messages.map { it.senderHandle }.distinct().size
            lateinit var index: ConversationIndex
            val buildMs = measureNanoTime {
                index = ConversationIndex.build(messages, emptyList(), emptyList(), emptyList(), taxonomy = taxonomy)
            } / 1_000_000
            val countMs = measureNanoTime {
                val counts = index.categoryCounts(taxonomy.hierarchy, organization, ArchiveScope.ACTIVE)
                assertEquals(CategoryConversationCount(threadCount, size / 2), counts["0"])
            } / 1_000_000
            val switching = List(10) { category ->
                measureNanoTime {
                    val rows = index.filterPreviews(CategoryFilter(categoryId = category.toString()),
                        taxonomy.hierarchy, organization)
                    assertTrue(rows.isNotEmpty())
                } / 1_000_000
            }.sorted()
            val searchMs = measureNanoTime {
                val result = index.filterPreviews(CategoryFilter(categoryId = "0", query = "message ${size - 1}"),
                    taxonomy.hierarchy, organization)
                assertEquals(1, result.size)
            } / 1_000_000
            println("Category host scale messages=$size, nodes=$categoryCount, build=${buildMs}ms, " +
                "counts=${countMs}ms, switchMedian=${switching[switching.size / 2]}ms, search=${searchMs}ms")
        }
    }

    private fun taxonomy(
        nodes: List<CategoryNode>,
        classify: (CategoryClassificationInput) -> CategoryClassification
    ) = CategoryTaxonomy.resolve(emptyList(), object : CategoryTaxonomyProvider {
        override fun snapshot() = CategoryTaxonomySnapshot(1, "fixture", nodes, setOf("invoice"))
        override fun classify(input: CategoryClassificationInput) = classify.invoke(input)
    })

    private fun message(
        id: Long,
        address: String,
        body: String,
        timestamp: Long,
        read: Boolean = false,
        spam: Boolean = false
    ) = InboxMessageEntity(
        sender = address,
        senderHandle = address,
        platform = "GOOGLE_MESSAGES",
        subject = "",
        body = body,
        priority = if (spam) "SPAM" else "NORMAL",
        matchedRuleId = null,
        matchedRuleName = null,
        filterReason = "",
        isRead = read,
        receivedAtMillis = timestamp,
        externalSmsId = id
    )
}
