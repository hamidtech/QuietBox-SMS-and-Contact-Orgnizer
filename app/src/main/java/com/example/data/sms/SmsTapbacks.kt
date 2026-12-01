package com.example.data.sms

import android.provider.Telephony
import com.example.domain.SmsReaction

internal object SmsTapbacks {
    private val whitespace = Regex("[\\s\\p{Z}]+")
    private val directionMarks = Regex("[\\u061c\\u200e\\u200f\\u202a-\\u202e\\u2066-\\u2069]")

    private fun normalized(text: String) = text.replace(directionMarks, "").replace(whitespace, " ").trim()

    private data class Pending(val sms: DeviceSmsMessage, val number: String, val reaction: SmsReaction.Companion.Received)

    fun links(history: List<DeviceSmsMessage>, arrivals: Iterable<DeviceSmsMessage> = history): Map<Long, DeviceSmsMessage> {
        val pending = arrivals.filter { it.isIncoming }.mapNotNull { sms ->
            val number = DeviceSms.numberKey(sms.address)
            SmsReaction.parseQuoted(sms.body)?.takeIf { number.isNotBlank() }?.let { Pending(sms, number, it) }
        }
        if (pending.isEmpty()) return emptyMap()
        val quotes = pending.map { it.number to normalized(it.reaction.quote) }.toSet()
        val wrappers = pending.map { it.number to normalized(it.sms.body) }.toSet()
        val legacyReactions = pending.groupBy { it.number }.mapValues { (_, rows) ->
            val emojis = rows.map { it.reaction.emoji }.toSet()
            SmsReaction.compatible.filter { it.emoji in emojis }
        }
        val exact = mutableMapOf<Pair<String, String>, MutableList<DeviceSmsMessage>>()
        val legacy = mutableMapOf<Pair<String, String>, MutableList<DeviceSmsMessage>>()
        history.forEach { sms ->
            if (sms.type != Telephony.Sms.MESSAGE_TYPE_SENT || sms.reactionTo != null || SmsReaction.parseQuoted(sms.body) != null) return@forEach
            val number = DeviceSms.numberKey(sms.address)
            val formats = legacyReactions[number] ?: return@forEach
            val quote = number to normalized(sms.body)
            if (quote in quotes) exact.getOrPut(quote, ::mutableListOf).add(sms)
            formats.forEach { reaction ->
                val wrapper = number to normalized(reaction.legacySms(sms.body))
                if (wrapper in wrappers) legacy.getOrPut(wrapper, ::mutableListOf).add(sms)
            }
        }
        return buildMap {
            pending.forEach { (incoming, number, reaction) ->
                val matches = exact[number to normalized(reaction.quote)].orEmpty().asSequence() +
                    legacy[number to normalized(incoming.body)].orEmpty().asSequence()
                val target = matches.filter {
                    it.dateMillis < incoming.dateMillis || it.dateMillis == incoming.dateMillis && it.id < incoming.id
                }.distinctBy { it.id }.take(2).toList().singleOrNull()
                if (target != null) put(incoming.id, target)
            }
        }
    }
}
