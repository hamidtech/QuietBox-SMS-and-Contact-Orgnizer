package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Message
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

@Serializable
data object SettingsRoute

@Serializable
data class SettingsDetailRoute(val section: String)

@Serializable
data object ConversationRoute

@Serializable
data object SmsCleanupRoute

@Serializable
data object InboxRoute

@Serializable
data object BlocklistRoute

@Serializable
data object ContactsRoute

@Serializable
data object FiltersRoute

@Serializable
data object FocusRoute

@Serializable
data object InsightsRoute

enum class QuietBoxTopDestination(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    INBOX(
        route = InboxRoute,
        label = "Inbox",
        selectedIcon = Icons.Filled.Message,
        unselectedIcon = Icons.Outlined.Message,
        testTag = "nav_inbox"
    ),
    CONTACTS(
        route = ContactsRoute,
        label = "Contacts",
        selectedIcon = Icons.Filled.Contacts,
        unselectedIcon = Icons.Outlined.Contacts,
        testTag = "nav_contacts"
    ),
    FOCUS(
        route = FocusRoute,
        label = "Focus",
        selectedIcon = Icons.Filled.Shield,
        unselectedIcon = Icons.Outlined.Shield,
        testTag = "nav_focus"
    ),
    INSIGHTS(
        route = InsightsRoute,
        label = "Insights",
        selectedIcon = Icons.Filled.BarChart,
        unselectedIcon = Icons.Outlined.BarChart,
        testTag = "nav_insights"
    )
}
