package com.example.domain

/**
 * Original numbering allocations only. Mobile number portability and MVNO host selection can
 * change the serving network. See Docs/Architecture/Iranian-Mobile-Prefixes.md for sources.
 */
object IranianMobileOperators {
    data class Allocation(val badge: String, val operatorName: String, val nationalPrefix: String)

    // National (leading-zero) equivalents of the mobile ranges in the current CRA E.164 plan.
    private val mobilePrefixes = listOf(
        "0900", "0901", "0902", "0903", "0904", "0905",
        "091", "0920", "0921", "0922", "0923", "093",
        "0990", "0991", "0992", "0993", "0994", "099510", "099550", "0996",
        "09981", "09982", "099830", "099831", "099832", "099888",
        "099900", "099901", "099902", "099903", "09991", "099921",
        "099930", "099931", "099932", "099933", "099934",
        "09995", "099969", "099977", "09998", "09999"
    )

    // A mobile range may be in the CRA plan without a verified assignment to a named operator.
    private val allocations = buildList {
        fun addOperator(badge: String, name: String, prefixes: List<String>) {
            prefixes.forEach { add(Allocation(badge, name, it)) }
        }
        addOperator("IR-MCI", "Mobile Communications Company of Iran", listOf("091", "0990", "0991", "0992", "0993", "0994", "0996"))
        addOperator("IR-Irancell", "MTN Irancell", (900..905).map { "0$it" } + listOf("0930", "0933", "0935", "0936", "0937", "0938", "0939"))
        addOperator("IR-Rightel", "Rightel", (920..923).map { "0$it" })
        addOperator("IR-Taliya", "Taliya", listOf("0932"))
        addOperator("IR-Spadan", "Spadan", listOf("09313"))
        addOperator("IR-TeleKish", "TeleKish", listOf("09347"))
        addOperator("IR-Shatel", "Shatel Mobile", (99810..99827).map { "0$it" })
        addOperator("IR-LotusTel", "LotusTel", (99900..99903).map { "0$it" })
        addOperator("IR-Aptel", "Aptel", listOf("099910", "099911", "099913"))
        addOperator("IR-AzarTel", "AzarTel", listOf("099914"))
        addOperator("IR-Fanap", "Fanap Mobile", listOf("099921"))
        addOperator("IR-ArianTel", "ArianTel", listOf("099988"))
        addOperator("IR-SamanTel", "SamanTel", listOf("09999"))
    }.sortedByDescending { it.nationalPrefix.length }

    fun identify(address: String): Allocation? {
        val number = normalizedMobileNumber(address) ?: return null
        return allocations.firstOrNull { number.startsWith(it.nationalPrefix) }
    }

    fun normalizedMobileNumber(address: String): String? {
        val dial = normalizeDialAddress(address) ?: return null
        val national = when {
            dial.length == 13 && dial.startsWith("+98") -> "0" + dial.drop(3)
            dial.length == 14 && dial.startsWith("0098") -> "0" + dial.drop(4)
            dial.length == 12 && dial.startsWith("98") -> "0" + dial.drop(2)
            dial.length == 11 && dial.startsWith("09") -> dial
            else -> return null
        }
        return national.takeIf { number -> mobilePrefixes.any { number.startsWith(it) } }
    }

    /** Normalize dial formatting without turning a sender ID, extension, or service code into a number. */
    fun normalizeDialAddress(address: String): String? {
        val result = StringBuilder(address.length)
        for (character in address) {
            when (character) {
                in '0'..'9' -> result.append(character)
                in '\u06F0'..'\u06F9' -> result.append('0' + (character - '\u06F0'))
                in '\u0660'..'\u0669' -> result.append('0' + (character - '\u0660'))
                '+' -> if (result.isEmpty()) result.append(character) else return null
                '(', ')', '-', '\u2010', '\u2011', '\u2013', '\u200E', '\u200F', '\u061C',
                in '\u2066'..'\u2069' -> Unit
                else -> if (!character.isWhitespace()) return null
            }
        }
        return result.toString().takeIf { value -> value.any { it in '0'..'9' } }
    }
}
