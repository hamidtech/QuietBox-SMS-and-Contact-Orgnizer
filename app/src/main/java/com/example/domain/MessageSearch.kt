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

    /** Highlight source offsets, never offsets into a normalized string. */
    fun highlightRanges(text: String): List<IntRange> {
        if (queryBlank || !valid || text.isEmpty()) return emptyList()
        if (mode == SearchMatch.REGEX) {
            val matcher = compiled?.matcher(text) ?: return emptyList()
            return buildList {
                while (matcher.find() && size < 200) {
                    if (matcher.end() > matcher.start()) add(matcher.start() until matcher.end())
                }
            }
        }
        if (mode == SearchMatch.EXACT) return if (matches(text)) listOf(text.indices) else emptyList()
        val offsets = mutableListOf<Int>()
        val normalized = buildString {
            text.forEachIndexed { index, char ->
                val part = normalizedSearchText(char.toString())
                append(part)
                repeat(part.length) { offsets.add(index) }
            }
        }
        val terms = if (mode == SearchMatch.ALL_WORDS) words else listOf(needle)
        return buildList {
            for (term in terms.filter(String::isNotEmpty)) {
                var from = 0
                while (from < normalized.length && size < 200) {
                    val at = normalized.indexOf(term, from)
                    if (at < 0) break
                    val end = at + term.length - 1
                    if (at in offsets.indices && end in offsets.indices) add(offsets[at]..offsets[end])
                    from = at + term.length
                }
            }
        }.distinct()
    }

    /** Exact identity outranks partial identity; regex retains its explicit matching semantics. */
    fun identityRank(vararg identities: String): Int = when {
        queryBlank -> 0
        mode != SearchMatch.REGEX && identities.any { normalizedSearchText(it).trim() == needle } -> 2
        identities.any(::matches) -> 1
        else -> 0
    }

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
