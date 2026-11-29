package com.example.data.updates

import com.example.data.local.FilterRuleEntity
import com.example.domain.RuleAction
import com.example.domain.RuleTarget
import com.example.domain.SmsCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class CatalogRule(val name: String, val target: RuleTarget, val pattern: String, val action: RuleAction) {
    fun entity() = FilterRuleEntity(name = name, target = target.name, pattern = pattern, action = action.name)
}

@Serializable
data class FilterCatalog(
    val version: Int,
    val rules: List<CatalogRule>,
    val categories: List<SmsCategory>,
    val allowedSenders: List<String> = emptyList()
) {
    fun validate(): FilterCatalog {
        require(version > 0 && rules.size <= 300 && categories.size <= 32 && allowedSenders.size <= 1_000)
        require(rules.map { it.name }.distinct().size == rules.size)
        require(rules.all { it.name.isNotBlank() && it.name.length <= 100 && it.pattern.isNotBlank() &&
            it.pattern.length <= 500 && it.target in setOf(RuleTarget.SENDER, RuleTarget.KEYWORD) })
        require(categories.map { it.id }.distinct().size == categories.size)
        require(categories.all { category ->
            category.id.matches(Regex("[a-z0-9-]{1,50}")) && category.id != "spam" &&
                category.name.isNotBlank() && category.name.length <= 64 &&
                (!category.senderOnly || category.keywords.isEmpty()) &&
                (category.keywords + category.senders).let { values ->
                    values.size <= 1_200 && values.all { it.isNotBlank() && it.length <= 100 }
                }
        })
        require(allowedSenders.all { it.isNotBlank() && it.length <= 100 })
        return this
    }

    companion object {
        private const val REPOSITORY = "https://raw.githubusercontent.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer"
        private const val CATALOG = "filters/catalog.json"
        private const val PREVIEW = "preview/chat-composer"
        private val json = Json { ignoreUnknownKeys = true }

        suspend fun download(): FilterCatalog = withContext(Dispatchers.IO) {
            fetch("main") ?: fetch(PREVIEW) ?: error("The filter catalog is not published yet.")
        }

        private fun fetch(branch: String): FilterCatalog? {
            val connection = URL("$REPOSITORY/$branch/$CATALOG").openConnection() as HttpURLConnection
            try {
                connection.instanceFollowRedirects = false
                connection.connectTimeout = 8_000
                connection.readTimeout = 8_000
                connection.useCaches = false
                if (connection.responseCode == HttpURLConnection.HTTP_NOT_FOUND) return null
                check(connection.responseCode == 200) { "Could not download the published filter catalog." }
                val output = ByteArrayOutputStream()
                connection.inputStream.use { input ->
                    val buffer = ByteArray(8_192)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        require(output.size() + count <= 262_144) { "The filter catalog is too large." }
                        output.write(buffer, 0, count)
                    }
                }
                return json.decodeFromString<FilterCatalog>(output.toString("UTF-8")).validate()
            } finally {
                connection.disconnect()
            }
        }
    }
}
