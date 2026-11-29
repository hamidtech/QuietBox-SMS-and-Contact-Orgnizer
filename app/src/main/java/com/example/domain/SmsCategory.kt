package com.example.domain

import com.example.data.sms.DeviceSms
import kotlinx.serialization.Serializable

@Serializable
data class SmsCategory(
    val id: String,
    val name: String,
    val color: CategoryColor,
    val keywords: List<String> = emptyList(),
    val senders: List<String> = emptyList(),
    val senderPrefixes: List<String> = emptyList()
) {
    val senderOnly: Boolean get() = id in setOf("bank", "operator", "store", "service", "official", "promotions", "bulk")
}

@Serializable
enum class CategoryColor(val label: String, val light: Long, val dark: Long) {
    BLUE("Blue", 0xFFD8E8FF, 0xFF203A59),
    GREEN("Green", 0xFFD0EFDF, 0xFF203E33),
    PURPLE("Purple", 0xFFE9DFFF, 0xFF3C3056),
    ROSE("Rose", 0xFFFFDEE7, 0xFF522D3C),
    AMBER("Amber", 0xFFFFE6BC, 0xFF50391C)
}

private val wordSeparator = Regex("[^\\p{L}\\p{Nd}]+")
internal fun normalizedSmsWords(input: String) =
    PersianSpamModel.normalize(input).replace(wordSeparator, " ").trim()

fun normalizedSmsSender(input: String): String {
    val normalized = normalizedSmsWords(input)
    return if (normalized.any(Char::isLetter)) normalized.replace(" ", "")
    else DeviceSms.numberKey(normalized)
}

class SmsCategoryMatcher(category: SmsCategory) {
    private val keys = category.senders.map(::normalizedSmsSender).filter(String::isNotBlank).toSet()
    private val prefixes = category.senderPrefixes.filter { it.length >= 3 && it.all(Char::isDigit) }
    val isFallback: Boolean get() = prefixes.isNotEmpty()
    private val phrases = if (category.senderOnly) emptyList()
        else category.keywords.map(::normalizedSmsWords).filter(String::isNotBlank).distinct()

    fun matchesSender(key: String): Boolean = key.isNotEmpty() && key in keys

    fun matchesPrefix(key: String): Boolean = key.isNotEmpty() && key.all(Char::isDigit) && prefixes.any(key::startsWith)

    val hasKeywords: Boolean get() = phrases.isNotEmpty()

    fun matchesWords(words: String): Boolean = phrases.any { words.contains(" $it ") }

    fun matches(sender: String, body: String): Boolean =
        matchesSender(normalizedSmsSender(sender)) || matchesPrefix(normalizedSmsSender(sender)) || (hasKeywords && matchesWords(" ${normalizedSmsWords(body)} "))
}
