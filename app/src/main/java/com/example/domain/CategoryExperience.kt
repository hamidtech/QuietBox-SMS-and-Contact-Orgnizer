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
    val order: List<String> = emptyList(),
    val visibleOrganizations: Set<String> = emptySet()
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
    val toMillis: Long? = null,
    val messageIntent: String? = null,
    val simId: Int? = null,
    val searchScope: CategorySearchScope = CategorySearchScope.CURRENT_VIEW,
    val searchMatch: SearchMatch = SearchMatch.CONTAINS
) {
    fun compile(hierarchy: CategoryHierarchy): CompiledCategoryFilter {
        val categoryIds = categoryId?.let { id ->
            when {
                hierarchy.node(id) == null -> emptySet()
                includeDescendants -> hierarchy.descendants(id)
                else -> setOf(id)
            }
        }
        return CompiledCategoryFilter(this, categoryIds)
    }
}

@Serializable
enum class CategorySearchScope { CURRENT_VIEW, ALL_MESSAGES }

class CompiledCategoryFilter internal constructor(
    private val filter: CategoryFilter,
    internal val categoryIds: Set<String>?
) {
    private val search = MessageSearch(filter.query, filter.searchMatch)

    fun matches(row: CategoryFilterRow): Boolean = with(filter) {
        (categoryIds == null || row.categoryIds.any(categoryIds::contains)) &&
            spam == row.spam &&
            (archive == ArchiveScope.ALL || row.archived == (archive == ArchiveScope.ARCHIVED)) &&
            (unread == null || unread == row.unread) &&
            (knownContact == null || knownContact == row.knownContact) &&
            (!pinnedOnly || row.pinned) &&
            (sender == null || sender == row.sender) &&
            (fromMillis == null || row.time >= fromMillis) &&
            (toMillis == null || row.time <= toMillis) &&
            (messageIntent == null || messageIntent == row.messageIntent) &&
            (simId == null || simId == row.simId) &&
            search.valid && (query.isBlank() || search.matches(row.searchText))
    }
}

data class CategoryFilterRow(
    val categoryIds: Collection<String>,
    val unread: Boolean,
    val knownContact: Boolean,
    val archived: Boolean,
    val spam: Boolean,
    val pinned: Boolean,
    val sender: String,
    val time: Long,
    val searchText: String,
    val messageIntent: String? = null,
    val simId: Int? = null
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
