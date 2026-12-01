package com.example

import com.example.domain.IranianMobileOperators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IranianMobileOperatorsTest {
    @Test
    fun normalizesLocalAndInternationalFormsWithPersianAndArabicDigits() {
        listOf(
            "09120000000",
            "۹۸۹۱۲۰۰۰۰۰۰۰",
            "+۹۸ ۹۱۲-۰۰۰-۰۰۰۰",
            "٠٠٩٨ (٩١٢) ٠٠٠ ٠٠٠٠",
            "\u2066+98\u00a0912 000 0000\u2069"
        ).forEach { input ->
            assertEquals("09120000000", IranianMobileOperators.normalizedMobileNumber(input))
            assertEquals("IR-MCI", IranianMobileOperators.identify(input)?.badge)
        }
    }

    @Test
    fun labelsPublishedAllocationsAndPreservesSpecificSubranges() {
        val examples = mapOf(
            "09000000000" to "IR-Irancell",
            "09230000000" to "IR-Rightel",
            "09320000000" to "IR-Taliya",
            "09313000000" to "IR-Spadan",
            "09347000000" to "IR-TeleKish",
            "09960000000" to "IR-MCI",
            "09981000000" to "IR-Shatel",
            "09982700000" to "IR-Shatel",
            "09990300000" to "IR-LotusTel",
            "09991300000" to "IR-Aptel",
            "09991400000" to "IR-AzarTel",
            "09992100001" to "IR-Fanap",
            "09998800001" to "IR-ArianTel",
            "09999000000" to "IR-SamanTel"
        )
        examples.forEach { (number, badge) ->
            assertEquals(number, IranianMobileOperators.normalizedMobileNumber(number))
            assertEquals(badge, IranianMobileOperators.identify(number)?.badge)
        }
        assertEquals("099914", IranianMobileOperators.identify("09991400000")?.nationalPrefix)
    }

    @Test
    fun keepsDesignatedMobileRangesWithUnverifiedOperatorSeparateFromInvalidNumbers() {
        listOf("09982800000", "09983000000", "09988800000", "09995000000").forEach { number ->
            assertEquals(number, IranianMobileOperators.normalizedMobileNumber(number))
            assertNull(IranianMobileOperators.identify(number))
        }
        listOf("02100000000", "09412000000", "09950000000", "09060000000",
            "09240000000", "991", "BANK", "09120000000 ext 5", "+98+9120000000",
            "+9719120000000", "+9809120000000", "091200000000").forEach { input ->
            assertNull(IranianMobileOperators.normalizedMobileNumber(input))
            assertNull(IranianMobileOperators.identify(input))
        }
    }
}
