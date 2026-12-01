package com.example.domain

import com.google.re2j.Pattern
import com.google.re2j.PatternSyntaxException
import kotlinx.serialization.Serializable

@Serializable
enum class SearchMatch(val label: String) {
    CONTAINS("Contains"), EXACT("Exact match"), ALL_WORDS("All words"), REGEX("Regular expression")
}

class MessageSearch(query: String, private val mode: SearchMatch) {
    private val needle = PersianSpamModel.normalize(query.trim())
    private val words = normalizedSmsWords(query).split(' ').filter(String::isNotEmpty)
    private val compiled = if (mode == SearchMatch.REGEX && query.length <= 256) {
        try { Pattern.compile(query.trim(), Pattern.CASE_INSENSITIVE) }
        catch (_: PatternSyntaxException) { null }
    } else null
    val valid = mode != SearchMatch.REGEX || query.isBlank() || compiled != null

    fun matches(text: String): Boolean {
        if (needle.isEmpty()) return true
        if (mode == SearchMatch.REGEX) return compiled?.matcher(text)?.find() == true
        val value = PersianSpamModel.normalize(text)
        return when (mode) {
            SearchMatch.CONTAINS -> needle in value
            SearchMatch.EXACT -> needle == value.trim()
            SearchMatch.ALL_WORDS -> words.all(normalizedSmsWords(text).split(' ').toSet()::contains)
            SearchMatch.REGEX -> false
        }
    }
}
