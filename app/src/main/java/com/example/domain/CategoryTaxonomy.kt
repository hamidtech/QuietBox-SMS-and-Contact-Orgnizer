package com.example.domain

import java.io.IOException
import kotlinx.serialization.Serializable

/** Decoders for an external ruleset supply a validated snapshot through this boundary. */
interface CategoryTaxonomyProvider {
    fun snapshot(): CategoryTaxonomySnapshot

    fun classify(input: CategoryClassificationInput): CategoryClassification? = null
}

@Serializable
data class CategoryTaxonomySnapshot(
    val schemaVersion: Int,
    val rulesetVersion: String,
    val nodes: List<CategoryNode>,
    val supportedIntents: Set<String> = emptySet()
)

data class CategoryClassificationInput(val sender: String, val body: String)

@Serializable
data class CategoryClassification(
    val categoryIds: Set<String> = emptySet(),
    val organizationId: String? = null,
    val senderIdentity: String? = null,
    val messageIntent: String? = null,
    val confidence: Double? = null,
    val rulesetVersion: String,
    val senderClassification: String? = null
)

enum class LocalMessageIntent(val key: String) {
    VERIFICATION("verification"), TRANSACTION("transaction"), PROMOTION("promotion"), SERVICE("service");

    companion object {
        val keys = entries.mapTo(linkedSetOf(), LocalMessageIntent::key)
        private val transactionMarkers = Regex("""\b(?:debited|credited|balance|transaction)\b|موجودی|برداشت از|واریز به|تراکنش""")
        private val promotionMarkers = Regex("""\b(?:special offer|flash sale|promo code|limited time offer)\b|فروش ویژه|کد تخفیف|جشنواره تخفیف""")
        private val serviceMarkers = Regex("""\b(?:out for delivery|appointment reminder|order shipped)\b|یادآوری نوبت|سفارش ارسال شد|بسته شما ارسال""")

        fun detect(body: String): String? {
            if (VerificationCode.find(body) != null) return VERIFICATION.key
            val normalized = normalizedSmsWords(body)
            return when {
                transactionMarkers.containsMatchIn(normalized) -> TRANSACTION.key
                promotionMarkers.containsMatchIn(normalized) -> PROMOTION.key
                serviceMarkers.containsMatchIn(normalized) -> SERVICE.key
                else -> null
            }
        }
    }
}

class CategoryTaxonomy private constructor(
    val hierarchy: CategoryHierarchy,
    val snapshot: CategoryTaxonomySnapshot?,
    private val provider: CategoryTaxonomyProvider?
) {
    val supportedIntents: Set<String> get() = snapshot?.supportedIntents.orEmpty()

    /** A null result lets the caller keep using its existing local classification. */
    fun classification(input: CategoryClassificationInput): CategoryClassification? {
        val active = snapshot ?: return null
        val result = try {
            provider?.classify(input)
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: IOException) {
            null
        } ?: return null
        if (result.rulesetVersion != active.rulesetVersion) return null
        if (result.confidence?.let { it !in 0.0..1.0 } == true) return null
        return result.copy(
            categoryIds = result.categoryIds.filterTo(mutableSetOf()) { hierarchy.node(it)?.enabled == true },
            organizationId = result.organizationId?.takeIf {
                hierarchy.node(it)?.let { node -> node.enabled && node.categoryKind == CategoryKind.ORGANIZATION } == true
            },
            senderIdentity = result.senderIdentity?.takeIf(String::isNotBlank),
            messageIntent = result.messageIntent?.takeIf { it in supportedIntents },
            senderClassification = result.senderClassification?.takeIf(String::isNotBlank)
        )
    }

    companion object {
        const val SCHEMA_VERSION = 1

        fun resolve(legacy: List<SmsCategory>, provider: CategoryTaxonomyProvider? = null): CategoryTaxonomy {
            val local = CategoryHierarchy.fromLegacy(legacy)
            if (provider == null) return CategoryTaxonomy(local, null, null)
            return try {
                val snapshot = provider.snapshot()
                require(snapshot.schemaVersion == SCHEMA_VERSION)
                require(snapshot.rulesetVersion.isNotBlank())
                require(snapshot.nodes.all { node ->
                    node.schemaVersion == SCHEMA_VERSION && node.id != "spam" &&
                        node.localizedNames.all { (language, name) -> language.isNotBlank() && name.isNotBlank() }
                })
                require(snapshot.nodes.map(CategoryNode::id).distinct().size == snapshot.nodes.size)
                require(snapshot.supportedIntents.none(String::isBlank))
                val merged = local.nodes().associateBy(CategoryNode::id) + snapshot.nodes.associateBy(CategoryNode::id)
                CategoryTaxonomy(CategoryHierarchy(merged.values.toList()), snapshot, provider)
            } catch (_: IllegalArgumentException) {
                CategoryTaxonomy(local, null, null)
            } catch (_: IOException) {
                CategoryTaxonomy(local, null, null)
            }
        }
    }
}
