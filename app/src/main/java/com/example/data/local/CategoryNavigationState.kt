package com.example.data.local

import com.example.domain.CategoryPreferences
import com.example.domain.SmartView
import kotlinx.serialization.Serializable

@Serializable
data class CategoryNavigationState(
    val preferences: CategoryPreferences = CategoryPreferences(),
    val recent: List<String> = emptyList(),
    val smartViews: List<SmartView> = emptyList()
)
