package com.example

import com.example.data.sms.contactReadKeys
import org.junit.Assert.assertEquals
import org.junit.Test

class ContactNotificationReadTest {
    @Test
    fun allNumbersOfOneContactAreReadFromEitherNumber() {
        val phones = mapOf("09120000000" to setOf(11L), "09350000000" to setOf(11L),
            "09120000001" to setOf(12L))
        val expected = setOf("09120000000", "09350000000")
        assertEquals(expected, contactReadKeys("09120000000", phones))
        assertEquals(expected, contactReadKeys("09350000000", phones))
    }

    @Test
    fun unknownSenderIsRestrictedToItsOwnNumber() {
        assertEquals(setOf("12345"), contactReadKeys("12345", mapOf("67890" to setOf(1L))))
        assertEquals(emptySet<String>(), contactReadKeys("", emptyMap()))
    }

    @Test
    fun ambiguousTriggerDoesNotExpandIntoEitherContact() {
        val phones = mapOf("a" to setOf(1L, 2L), "b" to setOf(1L), "c" to setOf(2L))
        assertEquals(setOf("a"), contactReadKeys("a", phones))
    }

    @Test
    fun sharedSecondaryNumberIsNotIncludedInAnotherContactScope() {
        val phones = mapOf("a" to setOf(1L), "b" to setOf(1L, 2L), "c" to setOf(1L))
        assertEquals(setOf("a", "c"), contactReadKeys("a", phones))
    }
}
