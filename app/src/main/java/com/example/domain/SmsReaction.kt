package com.example.domain

@kotlinx.serialization.Serializable
enum class SmsReaction(val emoji: String, val label: String, private val prefix: String) {
    LIKE("👍", "Like", "Liked"),
    LOVE("❤️", "Love", "Loved"),
    DISLIKE("👎", "Dislike", "Disliked"),
    EMPHASIS("‼️", "Emphasis", "Emphasized"),
    QUESTION("❓", "Question", "Questioned"),
    LAUGH("😂", "Laugh", "Laughed at"),
    BOW("🎀", "Bow", "Reacted 🎀 to"),
    SURPRISE("😮", "Surprise", "Reacted with 😮 to"),
    SAD("😢", "Sad", "Reacted with 😢 to"),
    APPROVE("👏", "Applause", "Reacted with 👏 to");

    fun toSms(body: String): String = "$prefix “$body”"

    internal fun legacySms(body: String): String {
        val text = body.trim()
        val limit = 67 - prefix.length - 3
        val quote = if (text.length > limit) {
            val end = if (Character.isHighSurrogate(text[limit - 1])) limit - 1 else limit
            text.take(end) + "…"
        } else text
        return "$prefix “$quote”"
    }

    companion object {
        private val classic = listOf(LOVE, LIKE, DISLIKE, LAUGH, EMPHASIS, QUESTION)
        val compatible = classic + BOW

        data class Received(val emoji: String, val label: String, val quote: String)

        private val custom = Regex("""^Reacted(?: with)? (.+?) to (.+)$""", RegexOption.DOT_MATCHES_ALL)

        fun parseQuoted(body: String): Received? {
            val value = body.trim()
            for (reaction in classic) {
                val prefix = reaction.prefix + " "
                if (!value.startsWith(prefix)) continue
                return unquote(value.removePrefix(prefix))?.let { Received(reaction.emoji, reaction.label, it) }
            }
            val match = custom.matchEntire(value) ?: return null
            val emoji = match.groupValues[1]
            // Emoji sequences can include joiners, variation selectors, and keycap marks.
            if (emoji.length > 32 || !emoji.codePoints().anyMatch {
                    Character.getType(it) == Character.OTHER_SYMBOL.toInt() || it == 0x20e3
                } || emoji.any { it.isWhitespace() || it.isLetter() }) return null
            return unquote(match.groupValues[2])?.let {
                Received(emoji, entries.firstOrNull { choice -> choice.emoji == emoji }?.label ?: "Reaction $emoji", it)
            }
        }

        private fun unquote(value: String): String? {
            if (value.length < 3) return null
            val closes = when (value.first()) { '“' -> '”'; '"' -> '"'; else -> return null }
            return value.takeIf { it.last() == closes }?.substring(1, value.lastIndex)?.takeIf(String::isNotBlank)
        }

        fun preview(body: String): Pair<String, String>? =
            parseQuoted(body)?.let { it.emoji to it.label }
                ?: entries.firstOrNull { body.trim() == it.emoji }?.let { it.emoji to it.label }

        fun fromSms(body: String): SmsReaction = entries.firstOrNull { it.emoji == parseQuoted(body)?.emoji } ?: entries.firstOrNull { body == it.emoji || body.startsWith("${it.prefix} “") } ?: LIKE
    }
}
