package com.example.domain

import com.google.re2j.Pattern
import com.google.re2j.PatternSyntaxException
import kotlinx.serialization.Serializable

@Serializable
enum class SearchMatch(val label: String) {
    CONTAINS("Contains"), EXACT("Exact match"), ALL_WORDS("All words"), REGEX("Regular expression")
}

private fun normalizedSearchText(value: String) = buildString {
    for (character in PersianSpamModel.normalize(value)) {
        when (character) {
            in '\u06F0'..'\u06F9' -> append('0' + (character - '\u06F0'))
            in '\u0660'..'\u0669' -> append('0' + (character - '\u0660'))
            else -> append(character)
        }
    }
}

class MessageSearch(query: String, private val mode: SearchMatch) {
    private val queryBlank = query.isBlank()
    private val needle = normalizedSearchText(query.trim())
    private val words = normalizedSmsWords(needle).split(' ').filter(String::isNotEmpty)
    private val compiled = if (mode == SearchMatch.REGEX && query.length <= 256) {
        try { Pattern.compile(query.trim(), Pattern.CASE_INSENSITIVE) }
        catch (_: PatternSyntaxException) { null }
    } else null
    val valid = mode != SearchMatch.REGEX || query.isBlank() || compiled != null

    fun matches(text: String): Boolean {
        if (mode == SearchMatch.REGEX) return queryBlank || compiled?.matcher(text)?.find() == true
        if (needle.isEmpty()) return true
        val value = normalizedSearchText(text)
        return when (mode) {
            SearchMatch.CONTAINS -> needle in value
            SearchMatch.EXACT -> needle == value.trim()
            SearchMatch.ALL_WORDS -> words.all(normalizedSmsWords(value).split(' ').toSet()::contains)
            SearchMatch.REGEX -> false
        }
    }
}
