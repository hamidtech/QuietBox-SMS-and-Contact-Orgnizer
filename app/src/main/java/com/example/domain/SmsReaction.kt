package com.example.domain

@kotlinx.serialization.Serializable
enum class SmsReaction(val emoji: String, val label: String, private val prefix: String) {
    LIKE("👍", "Like", "Liked"),
    LOVE("❤️", "Love", "Loved"),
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
        fun fromSms(body: String): SmsReaction = entries.firstOrNull { body == it.emoji || body.startsWith("${it.prefix} “") } ?: LIKE
    }
}
