package com.example

import com.example.domain.CategoryScope
import com.example.domain.ConversationOrganization
import org.junit.Assert.*
import org.junit.Test

class ConversationScopeTest {
    @Test fun muteExpiresWithoutChangingPermanentMute() {
        val state = ConversationOrganization(muted = setOf("b")).withMute("a", 1, 1000)
        assertTrue(state.isMuted("a", 1000))
        assertFalse(state.isMuted("a", 3601000))
        assertTrue(state.isMuted("b", Long.MAX_VALUE))
        assertFalse(state.withMute("a", 0, 2000).isMuted("a", 2000))
    }

    @Test fun futureAssignmentDoesNotReplaceHistoricalRule() {
        val state = ConversationOrganization(categorySenderRules = mapOf("a" to "old"))
            .moveCategory(setOf("a"), "new", CategoryScope.FUTURE, 1000)
        assertEquals("old", state.categorySenderRules["a"])
        assertEquals(1000L, state.futureCategoryMoves["a"]?.single()?.after)
        assertEquals("new", state.futureCategoryMoves["a"]?.single()?.category)
        val later = state.moveCategory(setOf("a"), "later", CategoryScope.FUTURE, 1500)
        assertEquals(listOf("new", "later"), later.futureCategoryMoves["a"]?.map { it.category })
        val both = state.moveCategory(setOf("a"), "all", CategoryScope.ALL, 2000)
        assertTrue(both.futureCategoryMoves.isEmpty())
        assertEquals("all", both.categorySenderRules["a"])
    }
}
