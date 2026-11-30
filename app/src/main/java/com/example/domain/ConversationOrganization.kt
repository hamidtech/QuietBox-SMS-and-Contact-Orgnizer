package com.example.domain

import kotlinx.serialization.Serializable

@Serializable
data class ConversationOrganization(
    val pinned: Set<String> = emptySet(),
    val muted: Set<String> = emptySet(),
    val archived: Set<String> = emptySet(),
    val starred: Set<Long> = emptySet(),
    val categoryOverrides: Map<String, String> = emptyMap(),
    val categoryMoves: Map<String, CategoryMove> = emptyMap(),
    val categorySenderRules: Map<String, String> = emptyMap()
)

enum class ConversationFlag { PINNED, MUTED, ARCHIVED }

internal fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) this - item else this + item

object VerificationCode {
    private val indicator = Regex("otp|verification|one.time|passcode|رمز یکبار|رمز یک‌بار|کد تا[یئ]ید|کد ورود", RegexOption.IGNORE_CASE)
    private val digits = Regex("(?<![0-9۰-۹٠-٩])[0-9۰-۹٠-٩]{4,8}(?![0-9۰-۹٠-٩])")

    fun find(text: String): String? {
        val normalized = PersianSpamModel.normalize(text)
        val marker = indicator.find(normalized) ?: return null
        return digits.findAll(normalized)
            .map { it to kotlin.math.abs(it.range.first - marker.range.last) }
            .filter { it.second <= 32 }
            .minByOrNull { it.second }?.first?.value
            ?.map { it.digitToInt().digitToChar() }?.joinToString("")
    }
}

@Serializable
data class CategoryMove(val category: String, val beforeOrAt: Long)
