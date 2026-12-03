package com.example.domain

import kotlinx.serialization.Serializable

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
    val schemaVersion: Int = 1
)

class CategoryHierarchy(nodes: List<CategoryNode>) {
    private val byId = nodes.associateBy { it.id }
    init {
        require(byId.size == nodes.size) { "Duplicate category ID" }
        require(nodes.all { it.id.isNotBlank() }) { "Blank category ID" }
        require(nodes.all { it.parentId == null || it.parentId in byId }) { "Orphan category" }
        for (node in nodes) {
            val seen = mutableSetOf<String>()
            var current: String? = node.id
            while (current != null) {
                require(seen.add(current)) { "Category cycle" }
                current = byId[current]?.parentId
            }
        }
    }
    private val children = nodes.groupBy { it.parentId }.mapValues { (_, values) ->
        values.sortedWith(compareBy<CategoryNode> { it.sortOrder }.thenBy { it.id })
    }
    fun node(id: String): CategoryNode? = byId[id]
    fun roots(): List<CategoryNode> = children[null].orEmpty()
    fun childrenOf(id: String): List<CategoryNode> = children[id].orEmpty()
    fun ancestors(id: String): List<CategoryNode> {
        val result = mutableListOf<CategoryNode>()
        var current = byId[id]?.parentId
        while (current != null) {
            val parent = byId.getValue(current)
            result.add(parent)
            current = parent.parentId
        }
        return result
    }
    fun descendants(id: String): Set<String> {
        if (id !in byId) return emptySet()
        val result = linkedSetOf<String>()
        val queue = ArrayDeque<String>()
        queue.add(id)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (result.add(current)) childrenOf(current).forEach { queue.add(it.id) }
        }
        return result
    }
    companion object {
        fun fromLegacy(categories: List<SmsCategory>) = CategoryHierarchy(
            categories.mapIndexed { index, category ->
                CategoryNode(category.id, displayName = category.name,
                    colorKey = category.color.name, sortOrder = index, source = "legacy")
            }
        )
    }
}
