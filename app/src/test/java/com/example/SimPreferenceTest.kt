package com.example
import com.example.domain.SimMode
import com.example.domain.SimPreference
import org.junit.Assert.*
import org.junit.Test

class SimPreferenceTest {
    @Test fun noSilentDefaultForExplicitModes() {
        assertFalse(SimPreference().requiresExplicitLine())
        assertNull(SimPreference(SimMode.ASK).chosenLine(3))
        assertTrue(SimPreference(SimMode.ASK).requiresExplicitLine())
        assertEquals(2, SimPreference(SimMode.FIXED, 2).chosenLine(3))
        assertEquals(3, SimPreference(SimMode.LAST_USED).chosenLine(3))
        assertNull(SimPreference(SimMode.LAST_USED).chosenLine(null))
        assertTrue(SimPreference(SimMode.LAST_USED).requiresExplicitLine())
    }
}
