package com.example.domain

import kotlinx.serialization.Serializable

@Serializable
enum class CategoryDisplayPreset { COMPACT, BALANCED, DETAILED }

@Serializable
enum class BranchDisplay { DEFAULT, MERGED, EXPANDED }

@Serializable
data class CategoryPreferences(
    val preset: CategoryDisplayPreset = CategoryDisplayPreset.COMPACT,
    val branches: Map<String, BranchDisplay> = emptyMap(),
    val hidden: Set<String> = emptySet(),
    val pinned: List<String> = emptyList(),
    val order: List<String> = emptyList()
)

@Serializable
enum class ArchiveScope { ACTIVE, ARCHIVED, ALL }

@Serializable
data class CategoryFilter(
    val categoryId: String? = null,
    val includeDescendants: Boolean = true,
    val unread: Boolean? = null,
    val knownContact: Boolean? = null,
    val archive: ArchiveScope = ArchiveScope.ACTIVE,
    val spam: Boolean = false,
    val pinnedOnly: Boolean = false,
    val sender: String? = null,
    val query: String = "",
    val fromMillis: Long? = null,
    val toMillis: Long? = null
) {
    fun matches(row: CategoryFilterRow, hierarchy: CategoryHierarchy): Boolean {
        if (spam != row.spam) return false
        if (archive == ArchiveScope.ACTIVE && row.archived) return false
        if (archive == ArchiveScope.ARCHIVED && !row.archived) return false
        if (unread != null && unread != row.unread) return false
        if (knownContact != null && knownContact != row.knownContact) return false
        if (pinnedOnly && !row.pinned) return false
        if (sender != null && sender != row.sender) return false
        if (fromMillis != null && row.time < fromMillis) return false
        if (toMillis != null && row.time > toMillis) return false
        if (categoryId != null) {
            val ids = if (includeDescendants) hierarchy.descendants(categoryId) else setOf(categoryId)
            if (row.categoryIds.none { it in ids }) return false
        }
        return query.isBlank() || row.searchText.contains(query, ignoreCase = true)
    }
}

data class CategoryFilterRow(
    val categoryIds: Set<String>,
    val unread: Boolean,
    val knownContact: Boolean,
    val archived: Boolean,
    val spam: Boolean,
    val pinned: Boolean,
    val sender: String,
    val time: Long,
    val searchText: String
)

@Serializable
data class SmartView(
    val id: String,
    val name: String,
    val filterDefinition: CategoryFilter,
    val iconKey: String? = null,
    val colorKey: String? = null,
    val sortOrder: Int = 0,
    val pinned: Boolean = false,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val schemaVersion: Int = 1
)

@Serializable
data class CategoryNotificationPolicy(
    val enabled: Boolean? = null,
    val vibration: Boolean? = null,
    val preview: Boolean? = null,
    val muted: Boolean? = null
) {
    fun over(parent: CategoryNotificationPolicy) = CategoryNotificationPolicy(
        enabled ?: parent.enabled, vibration ?: parent.vibration,
        preview ?: parent.preview, muted ?: parent.muted
    )
}

class CategoryPolicyResolver(
    private val hierarchy: CategoryHierarchy,
    private val global: CategoryNotificationPolicy,
    private val categories: Map<String, CategoryNotificationPolicy>
) {
    fun resolve(categoryIds: Set<String>, sender: CategoryNotificationPolicy? = null,
                conversation: CategoryNotificationPolicy? = null): CategoryNotificationPolicy {
        val selected = categoryIds.filter { hierarchy.node(it) != null }
            .sortedWith(compareByDescending<String> { hierarchy.ancestors(it).size }.thenBy { it })
            .firstOrNull()
        var policy = global
        if (selected != null) {
            for (node in hierarchy.ancestors(selected).asReversed()) {
                policy = categories[node.id]?.over(policy) ?: policy
            }
            policy = categories[selected]?.over(policy) ?: policy
        }
        policy = sender?.over(policy) ?: policy
        return conversation?.over(policy) ?: policy
    }
}
