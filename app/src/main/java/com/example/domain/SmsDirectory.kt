package com.example.domain

import android.content.Context
import java.util.Locale

enum class SmsSourceCategory(val label: String) {
    BANK("Iranian banks"), OPERATOR("Mobile operators"), SERVICE("Service providers"), STORE("Stores & marketplaces"), OTHER("Other")
}

data class SmsOrganizationCount(val category: SmsSourceCategory, val name: String, val count: Int)

class SmsDirectory private constructor(private val entries: List<Entry>) {
    private data class Entry(val category: SmsSourceCategory, val name: String, val aliases: Set<String>, val phrases: List<String>)
    private val bySender = entries.flatMap { entry -> entry.aliases.map { it to entry } }.toMap()
    private val phrases = entries.flatMap { entry -> entry.phrases.map { it to entry } }
        .sortedByDescending { it.first.length }

    fun identify(sender: String, body: String): Pair<SmsSourceCategory, String>? {
        val direct = bySender[senderKey(sender)]
        val normalized = " " + PersianSpamModel.normalize(body).replace(separator, " ").trim() + " "
        val entry = direct ?: phrases.firstOrNull { (phrase, _) -> normalized.contains(" $phrase ") }?.second
        return entry?.let { it.category to it.name }
    }

    fun defaultCategories(): List<SmsCategory> = listOf(
        SmsSourceCategory.BANK to CategoryColor.BLUE,
        SmsSourceCategory.OPERATOR to CategoryColor.GREEN,
        SmsSourceCategory.STORE to CategoryColor.PURPLE,
        SmsSourceCategory.SERVICE to CategoryColor.ROSE
    ).map { (category, color) ->
        val items = entries.filter { it.category == category }
        SmsCategory(
            category.name.lowercase(Locale.ROOT), category.label, color,
            keywords = items.flatMap { it.phrases }.distinct(),
            senders = items.flatMap { it.aliases }.distinct()
        )
    }

    companion object {
        private val separator = Regex("[^\\p{L}\\p{Nd}]+")
        private fun senderKey(input: String) = PersianSpamModel.normalize(input).lowercase(Locale.ROOT)
            .replace(separator, "").map { if (it.isDigit()) (it.digitToInt() + '0'.code).toChar() else it }
            .joinToString("")

        @Volatile private var instance: SmsDirectory? = null

        fun get(context: Context): SmsDirectory = instance ?: synchronized(this) {
            instance ?: SmsDirectory(
                context.assets.open("iranian_senders.tsv").bufferedReader().useLines { lines ->
                    lines.filter { it.isNotBlank() && !it.startsWith('#') }.map { line ->
                        val (category, name, aliases, phrases) = line.split('\t', limit = 4)
                        Entry(
                            SmsSourceCategory.valueOf(category), name,
                            aliases.split('|').filter(String::isNotBlank).map(::senderKey).toSet(),
                            phrases.split('|').filter(String::isNotBlank).map { PersianSpamModel.normalize(it) }
                        )
                    }.toList()
                }
            ).also { instance = it }
        }
    }
}
