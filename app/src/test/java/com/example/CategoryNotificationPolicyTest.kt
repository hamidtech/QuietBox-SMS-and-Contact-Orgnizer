package com.example

import com.example.domain.CategoryHierarchy
import com.example.domain.CategoryNode
import com.example.domain.CategoryNotificationImportance
import com.example.domain.CategoryNotificationPolicy
import com.example.domain.CategoryPolicyResolver
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryNotificationPolicyTest {
    private val hierarchy = CategoryHierarchy(listOf(
        CategoryNode(id = "root", displayName = "Root"),
        CategoryNode(id = "branch-a", parentId = "root", displayName = "Branch A"),
        CategoryNode(id = "branch-b", parentId = "root", displayName = "Branch B"),
        CategoryNode(id = "leaf", parentId = "branch-a", displayName = "Leaf"),
        CategoryNode(id = "disabled", parentId = "root", displayName = "Disabled", enabled = false)
    ))

    @Test
    fun `resolution is fieldwise and uses restrictive value for equal depth conflicts`() {
        val resolver = CategoryPolicyResolver(
            hierarchy,
            CategoryNotificationPolicy(enabled = true, sound = true),
            mapOf(
                "root" to CategoryNotificationPolicy(vibration = false, muted = true),
                "branch-a" to CategoryNotificationPolicy(preview = true, importance = CategoryNotificationImportance.HIGH),
                "branch-b" to CategoryNotificationPolicy(preview = false, importance = CategoryNotificationImportance.LOW),
                "leaf" to CategoryNotificationPolicy(muted = false),
                "disabled" to CategoryNotificationPolicy(enabled = false)
            )
        )

        val first = resolver.resolve(linkedSetOf("leaf", "branch-b", "disabled", "missing"))
        val second = resolver.resolve(linkedSetOf("branch-b", "leaf"))
        assertEquals(first, second)
        assertEquals(CategoryNotificationPolicy(
            enabled = true, vibration = false, preview = false, muted = false, sound = true,
            importance = CategoryNotificationImportance.LOW
        ), first)
    }

    @Test
    fun `conversation then sender then intent override the category chain`() {
        val resolver = CategoryPolicyResolver(
            hierarchy,
            CategoryNotificationPolicy(enabled = true, vibration = true),
            mapOf("branch-a" to CategoryNotificationPolicy(muted = true, preview = true))
        )
        val resolved = resolver.resolve(
            categoryIds = setOf("leaf"),
            intent = CategoryNotificationPolicy(enabled = false, preview = false),
            sender = CategoryNotificationPolicy(preview = true, muted = true),
            conversation = CategoryNotificationPolicy(muted = false)
        )
        assertEquals(CategoryNotificationPolicy(enabled = false, vibration = true, preview = true, muted = false), resolved)
        assertEquals(CategoryNotificationPolicy(enabled = true, vibration = true), resolver.resolve(emptySet()))
    }
}
