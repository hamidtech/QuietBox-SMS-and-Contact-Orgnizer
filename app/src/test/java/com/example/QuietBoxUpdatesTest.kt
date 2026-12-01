package com.example

import org.junit.Assert.*
import com.example.data.updates.QuietBoxUpdates
import org.junit.Test

class QuietBoxUpdatesTest {
    @Test
    fun updateComparisonHandlesNumericVersionsAndRejectsPrereleases() {
        assertTrue(QuietBoxUpdates.isNewer("v2.10", "2.2"))
        assertTrue(QuietBoxUpdates.isNewer("v2.2.1", "2.2"))
        assertFalse(QuietBoxUpdates.isNewer("v2.2.0", "2.2"))
        assertFalse(QuietBoxUpdates.isNewer("v2.1", "2.2"))
        assertFalse(QuietBoxUpdates.isNewer("v3.0-beta", "2.2"))
    }
}
