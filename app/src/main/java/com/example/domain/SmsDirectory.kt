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
    private val phrases = entries
        .filter { it.category != SmsSourceCategory.BANK && it.category != SmsSourceCategory.OPERATOR }
        .flatMap { entry -> entry.phrases.map { it to entry } }
        .sortedByDescending { it.first.length }

    fun identify(sender: String, body: String): Pair<SmsSourceCategory, String>? {
        val entry = bySender[normalizedSmsSender(sender)] ?: run {
            val normalized = " ${normalizedSmsWords(body)} "
            phrases.firstOrNull { (phrase, _) -> normalized.contains(" $phrase ") }?.second
        }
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
            keywords = emptyList(),
            senders = items.flatMap { it.aliases }.distinct()
        )
    } + listOf(
        SmsCategory("official", "Official services", CategoryColor.BLUE, senders = listOf("ADLIRAN", "MALIAT", "IRAN POST")),
        SmsCategory("promotions", "Promotions", CategoryColor.AMBER, senders = listOf("7007584", "30005804")),
        SmsCategory("bulk", "Bulk / unknown", CategoryColor.ROSE,
            senderPrefixes = listOf("1000", "2000", "3000", "50001", "50002", "50004", "50009", "7007",
                "9000", "998", "9999", "217000", "267000", "4040"))
    )

    companion object {
        @Volatile private var instance: SmsDirectory? = null

        fun get(context: Context): SmsDirectory = instance ?: synchronized(this) {
            instance ?: SmsDirectory(
                context.assets.open("iranian_senders.tsv").bufferedReader().useLines { lines ->
                    lines.filter { it.isNotBlank() && !it.startsWith('#') }.map { line ->
                        val (category, name, aliases, phrases) = line.split('\t', limit = 4)
                        Entry(
                            SmsSourceCategory.valueOf(category), name,
                            aliases.split('|').filter(String::isNotBlank).map(::normalizedSmsSender).toSet(),
                            phrases.split('|').filter(String::isNotBlank).map(::normalizedSmsWords)
                        )
                    }.toList()
                }
            ).also { instance = it }
        }
    }
}
