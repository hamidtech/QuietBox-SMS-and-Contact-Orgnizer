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
            keywords = if (category == SmsSourceCategory.BANK || category == SmsSourceCategory.OPERATOR) emptyList()
            else items.flatMap { it.phrases }.distinct(),
            senders = items.flatMap { it.aliases }.distinct()
        )
    }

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
