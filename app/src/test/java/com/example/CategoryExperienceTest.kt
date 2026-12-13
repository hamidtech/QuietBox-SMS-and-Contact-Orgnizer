package com.example

import com.example.domain.ArchiveScope
import com.example.domain.BranchDisplay
import com.example.domain.CategoryClassification
import com.example.domain.CategoryClassificationInput
import com.example.domain.CategoryColor
import com.example.domain.CategoryDisplayPreset
import com.example.domain.CategoryFilter
import com.example.domain.CategoryFilterRow
import com.example.domain.CategoryHierarchy
import com.example.domain.CategoryKind
import com.example.domain.CategoryNode
import com.example.domain.CategoryPreferences
import com.example.domain.CategorySearchScope
import com.example.domain.CategoryTaxonomy
import com.example.domain.CategoryTaxonomyProvider
import com.example.domain.CategoryTaxonomySnapshot
import com.example.domain.SearchMatch
import com.example.domain.SmartView
import com.example.domain.SmsCategory
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryExperienceTest {
    private val legacyCategory = SmsCategory("legacy", "Legacy label", CategoryColor.BLUE)
    private val tree = listOf(
        CategoryNode("root", displayName = "Root"),
        CategoryNode("child", "root", "Child"),
        CategoryNode("leaf", "child", "Leaf", categoryKind = CategoryKind.ORGANIZATION),
        CategoryNode("sibling", "root", "Sibling")
    )

    @Test
    fun traversesHierarchyAndCountsUniqueConversations() {
        val hierarchy = CategoryHierarchy(tree)
        assertEquals(listOf("child", "root"), hierarchy.ancestors("leaf").map(CategoryNode::id))
        assertEquals(setOf("root", "child", "leaf", "sibling"), hierarchy.descendants("root"))
        assertEquals(emptySet<String>(), hierarchy.descendants("unknown"))
        assertEquals(
            mapOf("root" to 2, "child" to 1, "leaf" to 1, "sibling" to 2),
            hierarchy.aggregate(
                listOf(
                    "first" to setOf("child", "leaf"),
                    "first" to setOf("sibling"),
                    "second" to setOf("sibling", "unknown")
                )
            )
        )
    }

    @Test
    fun rejectsInvalidGraphs() {
        assertThrows(IllegalArgumentException::class.java) { CategoryHierarchy(tree + tree.first()) }
        assertThrows(IllegalArgumentException::class.java) { CategoryHierarchy(tree.drop(1)) }
        assertThrows(IllegalArgumentException::class.java) {
            CategoryHierarchy(listOf(tree.first().copy(parentId = "leaf")) + tree.drop(1))
        }
    }

    @Test
    fun supportedProviderPreservesLocalCategoryIdsAndValidatesClassification() {
        val replacement = CategoryNode("legacy", "root", "Updated label")
        val provider = provider(
            CategoryTaxonomySnapshot(1, "fixture-1", tree + replacement, setOf("fixture-intent")),
            CategoryClassification(
                categoryIds = setOf("legacy", "unknown"),
                organizationId = "leaf",
                senderIdentity = "fixture-sender",
                messageIntent = "fixture-intent",
                confidence = 0.9,
                rulesetVersion = "fixture-1"
            )
        )
        val taxonomy = CategoryTaxonomy.resolve(listOf(legacyCategory), provider)
        assertEquals("Updated label", taxonomy.hierarchy.node(legacyCategory.id)?.displayName)
        assertEquals("legacy", legacyCategory.id)
        assertEquals("root", taxonomy.hierarchy.node(legacyCategory.id)?.parentId)
        val classification = taxonomy.classification(CategoryClassificationInput("Fixture", "Synthetic message"))
        assertEquals(setOf("legacy"), classification?.categoryIds)
        assertEquals("leaf", classification?.organizationId)
        assertEquals("fixture-intent", classification?.messageIntent)
    }

    @Test
    fun invalidOrUnavailableProviderKeepsLegacyTaxonomy() {
        val unavailable = object : CategoryTaxonomyProvider {
            override fun snapshot(): CategoryTaxonomySnapshot = throw IllegalArgumentException("Bad fixture")
        }
        val invalidProviders = listOf(
            unavailable,
            provider(CategoryTaxonomySnapshot(2, "new-schema", tree)),
            provider(CategoryTaxonomySnapshot(1, "orphan", tree.drop(1))),
            provider(CategoryTaxonomySnapshot(1, "duplicate", tree + tree.first()))
        )
        for (source in invalidProviders) {
            val taxonomy = CategoryTaxonomy.resolve(listOf(legacyCategory), source)
            assertNull(taxonomy.snapshot)
            assertEquals(listOf("legacy"), taxonomy.hierarchy.roots().map(CategoryNode::id))
            assertEquals(emptySet<String>(), taxonomy.supportedIntents)
        }
    }

    @Test
    fun compiledFilterComposesDimensionsAndFailsClosedForRemovedCategories() {
        val hierarchy = CategoryHierarchy(tree)
        val filter = CategoryFilter(
            categoryId = "root",
            unread = true,
            knownContact = false,
            archive = ArchiveScope.ARCHIVED,
            pinnedOnly = true,
            sender = "fixture",
            query = "Code 1234",
            fromMillis = 100,
            toMillis = 100,
            simId = 2,
            messageIntent = "verification"
        )
        val row = CategoryFilterRow(setOf("leaf", "unknown"), true, false, true, false, true,
            "fixture", 100, "Code ۱۲۳۴", "verification", 2)
        val compiled = filter.compile(hierarchy)
        assertTrue(compiled.matches(row))
        assertFalse(compiled.matches(row.copy(unread = false)))
        assertFalse(compiled.matches(row.copy(knownContact = true)))
        assertFalse(compiled.matches(row.copy(archived = false)))
        assertFalse(compiled.matches(row.copy(spam = true)))
        assertFalse(compiled.matches(row.copy(pinned = false)))
        assertFalse(compiled.matches(row.copy(sender = "another")))
        assertFalse(compiled.matches(row.copy(time = 101)))
        assertFalse(compiled.matches(row.copy(time = 99)))
        assertFalse(compiled.matches(row.copy(searchText = "No match")))
        assertFalse(compiled.matches(row.copy(simId = null)))
        assertFalse(compiled.matches(row.copy(messageIntent = null)))
        assertFalse(filter.copy(includeDescendants = false).compile(hierarchy).matches(row))
        assertFalse(filter.copy(categoryId = "unknown").compile(hierarchy).matches(row))
        assertFalse(filter.copy(query = "[", searchMatch = SearchMatch.REGEX).compile(hierarchy).matches(row))
    }

    @Test
    fun smartViewAndPreferencesRoundTrip() {
        val view = SmartView(
            id = "fixture-view",
            name = "Fixture view",
            filterDefinition = CategoryFilter(categoryId = "child", unread = true,
                searchMatch = SearchMatch.ALL_WORDS, searchScope = CategorySearchScope.ALL_MESSAGES),
            iconKey = "star",
            colorKey = "BLUE",
            sortOrder = 2,
            pinned = true,
            createdAt = 20,
            updatedAt = 42
        )
        assertEquals(view, Json.decodeFromString<SmartView>(Json.encodeToString(view)))
        val prefs = CategoryPreferences(CategoryDisplayPreset.DETAILED, mapOf("root" to BranchDisplay.MERGED),
            setOf("sibling"), listOf("root"), listOf("root", "child"), setOf("leaf"))
        assertEquals(prefs, Json.decodeFromString<CategoryPreferences>(Json.encodeToString(prefs)))
        assertEquals(CategoryPreferences(), Json.decodeFromString<CategoryPreferences>("{}"))
    }

    private fun provider(
        snapshot: CategoryTaxonomySnapshot,
        result: CategoryClassification? = null
    ) = object : CategoryTaxonomyProvider {
        override fun snapshot() = snapshot
        override fun classify(input: CategoryClassificationInput) = result
    }
}
