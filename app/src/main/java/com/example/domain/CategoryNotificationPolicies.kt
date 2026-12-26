package com.example.domain

import kotlinx.serialization.Serializable

@Serializable
enum class CategoryNotificationImportance { LOW, DEFAULT, HIGH }

@Serializable
data class CategoryNotificationPolicy(
    val enabled: Boolean? = null,
    val vibration: Boolean? = null,
    val preview: Boolean? = null,
    val muted: Boolean? = null,
    val sound: Boolean? = null,
    val importance: CategoryNotificationImportance? = null
) {
    fun over(parent: CategoryNotificationPolicy) = CategoryNotificationPolicy(
        enabled = enabled ?: parent.enabled,
        vibration = vibration ?: parent.vibration,
        preview = preview ?: parent.preview,
        muted = muted ?: parent.muted,
        sound = sound ?: parent.sound,
        importance = importance ?: parent.importance
    )
}

@Serializable
data class CategoryNotificationPolicies(
    val global: CategoryNotificationPolicy = CategoryNotificationPolicy(),
    val categories: Map<String, CategoryNotificationPolicy> = emptyMap(),
    val intents: Map<String, CategoryNotificationPolicy> = emptyMap(),
    val senders: Map<String, CategoryNotificationPolicy> = emptyMap(),
    val conversations: Map<String, CategoryNotificationPolicy> = emptyMap(),
    val presentation: SmsNotificationPresentation = SmsNotificationPresentation()
)

@Serializable
data class SmsNotificationPresentation(
    val senderOnLockScreen: Boolean = false,
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault
    val hideVerificationCodes: Boolean = false,
    val bubbles: Boolean = false
)

class CategoryPolicyResolver(
    private val hierarchy: CategoryHierarchy,
    private val global: CategoryNotificationPolicy,
    private val categories: Map<String, CategoryNotificationPolicy>
) {
    fun resolve(
        categoryIds: Set<String>,
        sender: CategoryNotificationPolicy? = null,
        conversation: CategoryNotificationPolicy? = null,
        intent: CategoryNotificationPolicy? = null
    ): CategoryNotificationPolicy {
        val nodes = categoryIds.mapNotNull(hierarchy::node).filter(CategoryNode::enabled)
            .flatMap { listOf(it) + hierarchy.ancestors(it.id) }
            .filter(CategoryNode::enabled)
            .distinctBy(CategoryNode::id)
        val policy = nodes.groupBy { hierarchy.ancestors(it.id).size }.toSortedMap()
            .values.fold(global) { inherited, level ->
                val overrides = level.mapNotNull { categories[it.id] }
                CategoryNotificationPolicy(
                    enabled = overrides.mapNotNull { it.enabled }.restrictive(false),
                    vibration = overrides.mapNotNull { it.vibration }.restrictive(false),
                    preview = overrides.mapNotNull { it.preview }.restrictive(false),
                    muted = overrides.mapNotNull { it.muted }.restrictive(true),
                    sound = overrides.mapNotNull { it.sound }.restrictive(false),
                    importance = overrides.mapNotNull { it.importance }.minOrNull()
                ).over(inherited)
            }
        return conversation.orEmpty().over(sender.orEmpty().over(intent.orEmpty().over(policy)))
    }

    private fun List<Boolean>.restrictive(value: Boolean): Boolean? =
        if (value in this) value else firstOrNull()

    private fun CategoryNotificationPolicy?.orEmpty() = this ?: CategoryNotificationPolicy()
}
