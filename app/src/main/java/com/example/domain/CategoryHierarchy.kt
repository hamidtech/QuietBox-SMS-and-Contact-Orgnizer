package com.example.domain

import java.util.concurrent.ConcurrentHashMap
import kotlinx.serialization.Serializable

@Serializable
enum class CategoryKind { CATEGORY, ORGANIZATION }

@Serializable
data class CategoryNode(
    val id: String,
    val parentId: String? = null,
    val displayName: String,
    val localizedNames: Map<String, String> = emptyMap(),
    val iconKey: String? = null,
    val colorKey: String? = null,
    val sortOrder: Int = 0,
    val source: String = "local",
    val enabled: Boolean = true,
    val schemaVersion: Int = 1,
    val categoryKind: CategoryKind = CategoryKind.CATEGORY
)

class CategoryHierarchy(nodes: List<CategoryNode>) {
    private val byId = nodes.associateBy(CategoryNode::id)

    init {
        require(byId.size == nodes.size) { "Duplicate category ID" }
        require(nodes.all { it.id.isNotBlank() && it.displayName.isNotBlank() }) { "Blank category ID or name" }
        require(nodes.all { it.parentId == null || it.parentId in byId }) { "Orphan category" }
        val resolved = mutableSetOf<String>()
        for (node in nodes) {
            val path = mutableSetOf<String>()
            var current: String? = node.id
            while (current != null && current !in resolved) {
                require(path.add(current)) { "Category cycle" }
                current = byId.getValue(current).parentId
            }
            resolved.addAll(path)
        }
    }

    private val order = compareBy<CategoryNode> { it.sortOrder }.thenBy { it.id }
    private val orderedNodes = nodes.sortedWith(order)
    private val children = orderedNodes.groupBy(CategoryNode::parentId)
    private val descendantIndex = ConcurrentHashMap<String, Set<String>>()

    fun node(id: String): CategoryNode? = byId[id]
    fun nodes(): List<CategoryNode> = orderedNodes
    fun roots(): List<CategoryNode> = children[null].orEmpty()
    fun childrenOf(id: String): List<CategoryNode> = children[id].orEmpty()

    /** Ancestors in order from the immediate parent to the root. */
    fun ancestors(id: String): List<CategoryNode> = buildList {
        var current = byId[id]?.parentId
        while (current != null) {
            val parent = byId.getValue(current)
            add(parent)
            current = parent.parentId
        }
    }

    /** Includes the selected node, even when it has no children. */
    fun descendants(id: String): Set<String> {
        if (id !in byId) return emptySet()
        return descendantIndex.getOrPut(id) {
            buildSet {
                val queue = ArrayDeque<String>()
                queue.add(id)
                while (queue.isNotEmpty()) {
                    val current = queue.removeFirst()
                    add(current)
                    childrenOf(current).forEach { queue.add(it.id) }
                }
            }
        }
    }

    /** Roll assignment membership up the hierarchy, once per row and category. */
    fun aggregate(assignments: Iterable<Pair<String, Set<String>>>): Map<String, Int> {
        val rowsByCategory = mutableMapOf<String, MutableSet<String>>()
        for ((rowId, categoryIds) in assignments) {
            for (categoryId in categoryIds) {
                var current = byId[categoryId]
                while (current != null) {
                    if (!rowsByCategory.getOrPut(current.id, ::mutableSetOf).add(rowId)) break
                    current = current.parentId?.let(byId::getValue)
                }
            }
        }
        return rowsByCategory.mapValues { (_, rowIds) -> rowIds.size }
    }

    companion object {
        fun fromLegacy(categories: List<SmsCategory>) = CategoryHierarchy(
            categories.distinctBy(SmsCategory::id).mapIndexed { index, category ->
                CategoryNode(
                    id = category.id,
                    displayName = category.name.ifBlank { category.id },
                    colorKey = category.color.name,
                    sortOrder = index,
                    source = "legacy"
                )
            }
        )
    }
}
