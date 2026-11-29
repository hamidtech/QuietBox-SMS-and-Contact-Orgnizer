package com.example.domain

@kotlinx.serialization.Serializable
enum class SmsReaction(val emoji: String, val label: String, private val prefix: String) {
    LIKE("👍", "Like", "Liked"),
    LOVE("❤️", "Love", "Loved"),
    DISLIKE("👎", "Dislike", "Disliked"),
    EMPHASIS("‼️", "Emphasis", "Emphasized"),
    QUESTION("❓", "Question", "Questioned"),
    LAUGH("😂", "Laugh", "Laughed at"),
    SURPRISE("😮", "Surprise", "Reacted with 😮 to"),
    SAD("😢", "Sad", "Reacted with 😢 to"),
    APPROVE("👏", "Applause", "Reacted with 👏 to");

    fun toSms(body: String): String {
        val text = body.trim()
        val limit = 67 - prefix.length - 3
        val quote = if (text.length > limit) {
            val end = if (Character.isHighSurrogate(text[limit - 1])) limit - 1 else limit
            text.take(end) + "…"
        } else text
        return "$prefix “$quote”"
    }

    companion object {
        val compatible = listOf(LOVE, LIKE, DISLIKE, LAUGH, EMPHASIS, QUESTION)

        data class Received(val reaction: SmsReaction, val quote: String)

        fun parseQuoted(body: String): Received? {
            val value = body.trim()
            for (reaction in compatible) {
                val prefix = reaction.prefix + " "
                if (!value.startsWith(prefix)) continue
                val quote = value.removePrefix(prefix)
                if (quote.length < 2) continue
                if ((quote.first() == '“' && quote.last() == '”') ||
                    (quote.first() == '"' && quote.last() == '"')) {
                    return Received(reaction, quote.substring(1, quote.lastIndex))
                }
            }
            return null
        }

        fun fromSms(body: String): SmsReaction = parseQuoted(body)?.reaction ?: entries.firstOrNull { body == it.emoji || body.startsWith("${it.prefix} “") } ?: LIKE
    }
}
