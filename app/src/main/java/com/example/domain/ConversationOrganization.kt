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
    val categorySenderRules: Map<String, String> = emptyMap(),
    val muteUntil: Map<String, Long> = emptyMap(),
    val futureCategoryMoves: Map<String, List<FutureCategoryMove>> = emptyMap(),
    val simPreferences: Map<String, SimPreference> = emptyMap(),
    val messageCategories: Map<Long, MessageCategoryOverride> = emptyMap()
) {
    fun isMuted(key: String, now: Long = System.currentTimeMillis()): Boolean =
        key in muted || (muteUntil[key] ?: 0L) > now

    fun withMute(key: String, durationHours: Int?, now: Long): ConversationOrganization {
        require(durationHours == null || durationHours in setOf(0, 1, 8, 24))
        return when (durationHours) {
            null -> copy(muted = muted + key, muteUntil = muteUntil - key)
            0 -> copy(muted = muted - key, muteUntil = muteUntil - key)
            else -> copy(muted = muted - key, muteUntil = muteUntil + (key to (now + durationHours * 3_600_000L)))
        }
    }

    fun moveCategory(keys: Set<String>, category: String?, scope: CategoryScope, now: Long): ConversationOrganization {
        if (category == null) return copy(categoryOverrides = categoryOverrides - keys,
            categoryMoves = categoryMoves - keys, categorySenderRules = categorySenderRules - keys,
            futureCategoryMoves = futureCategoryMoves - keys)
        return when (scope) {
            CategoryScope.EXISTING -> copy(categoryMoves = categoryMoves + keys.associateWith { CategoryMove(category, now) })
            CategoryScope.FUTURE -> copy(futureCategoryMoves = futureCategoryMoves + keys.associateWith { key ->
                (futureCategoryMoves[key].orEmpty().filter { it.after < now } + FutureCategoryMove(category, now))
            })
            CategoryScope.ALL -> copy(categoryOverrides = categoryOverrides - keys, categoryMoves = categoryMoves - keys,
                futureCategoryMoves = futureCategoryMoves - keys, categorySenderRules = categorySenderRules + keys.associateWith { category })
        }
    }
}

@Serializable
enum class SimMode { DEFAULT, FIXED, LAST_USED, ASK }

@Serializable
data class SimPreference(val mode: SimMode = SimMode.DEFAULT, val fixedLine: Int? = null) {
    fun chosenLine(lastUsed: Int?): Int? = when (mode) {
        SimMode.FIXED -> fixedLine
        SimMode.LAST_USED -> lastUsed
        else -> null
    }
    fun requiresExplicitLine() = mode != SimMode.DEFAULT
}

enum class CategoryScope { EXISTING, FUTURE, ALL }

@Serializable
data class FutureCategoryMove(val category: String, val after: Long)

enum class ConversationFlag { PINNED, MUTED, ARCHIVED }

internal fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) this - item else this + item

object VerificationCode {
    private val indicator = Regex(
        """\botp\b|\bverification\s+code\b|\bone[- ]time\s+(?:password|code)\b|\bpasscode\b|رمز\s+(?:یک\s*بار|پویا)|کد\s*(?:تا[یئ]ید|تصدیق|ورود|احراز\s*هویت)""",
        RegexOption.IGNORE_CASE
    )
    private val equalOrLinkingWords = Regex(
        """^[\s:=\-–—؛،٫.()\[\]]*(?:(?:is|your|code|شما|است|عبارت\s*است\s*از)(?=$|[\s:=\-–—؛،.()\[\]])[\s:=\-–—؛،.()\[\]]*)*$""",
        RegexOption.IGNORE_CASE
    )
    private val digits = Regex("""(?<!\p{N})[0-9۰-۹٠-٩]{4,8}(?!\p{N})""")
    private val otherNumber = Regex("""^\d|^\s*(?:ریال|تومان|rial\b|toman\b|irr\b|usd\b|دلار|یورو|₽|€|\$)""")

    fun find(text: String): String? {
        val normalized = PersianSpamModel.normalize(text)
        val markers = indicator.findAll(normalized).toList()
        if (markers.isEmpty()) return null
        val codes = digits.findAll(normalized).filter { number ->
            val before = normalized.take(number.range.first)
            val after = normalized.substring(number.range.last + 1)
            val fragmented = before.lastOrNull() in setOf(',', '.', '٬', '٫', '/', '-', '+') &&
                before.getOrNull(before.lastIndex - 1)?.isDigit() == true ||
                after.firstOrNull() in setOf(',', '.', '٬', '٫', '/', '-') && after.getOrNull(1)?.isDigit() == true
            !fragmented && !otherNumber.containsMatchIn(after) && markers.any { marker ->
                val between = when {
                    number.range.first > marker.range.last -> normalized.substring(marker.range.last + 1, number.range.first)
                    number.range.last < marker.range.first -> normalized.substring(number.range.last + 1, marker.range.first)
                    else -> return@any false
                }
                between.length <= 24 && equalOrLinkingWords.matches(between)
            }
        }.map { digits -> digits.value.map { it.digitToInt().digitToChar() }.joinToString("") }
        return codes.distinct().toList().singleOrNull()
    }
}

@Serializable
data class MessageCategoryOverride(val category: String, val address: String, val receivedAt: Long) {
    fun matches(address: String, receivedAt: Long): Boolean =
        this.address == address && this.receivedAt == receivedAt
}

@Serializable
data class CategoryMove(val category: String, val beforeOrAt: Long)
