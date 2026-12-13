package com.example.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.R

import kotlinx.serialization.Serializable

@Serializable
data object SettingsRoute

@Serializable
data class SettingsDetailRoute(val section: String, val categoryId: String? = null)

@Serializable
data object ConversationRoute

@Serializable
data object WeeklySpamReviewRoute

@Serializable
data object SpamLearningRoute

@Serializable
data object SmsCleanupRoute

@Serializable
data object InboxRoute

@Serializable
data object BlocklistRoute

@Serializable
data object ContactsRoute

@Serializable
data object DuplicateContactsRoute

@Serializable
data object FiltersRoute

@Serializable
data object CategoryRulesRoute

@Serializable
data object FocusRoute

@Serializable
data object InsightsRoute

enum class QuietBoxTopDestination(
    val route: Any,
    @StringRes val label: Int,
    @DrawableRes val selectedIcon: Int,
    @DrawableRes val unselectedIcon: Int,
    val testTag: String
) {
    INBOX(
        route = InboxRoute,
        label = R.string.nav_inbox,
        selectedIcon = R.drawable.qb_feature_conversations_selected,
        unselectedIcon = R.drawable.qb_feature_conversations,
        testTag = "nav_inbox"
    ),
    CONTACTS(
        route = ContactsRoute,
        label = R.string.nav_contacts,
        selectedIcon = R.drawable.qb_feature_contacts_selected,
        unselectedIcon = R.drawable.qb_feature_contacts,
        testTag = "nav_contacts"
    ),
    FOCUS(
        route = FocusRoute,
        label = R.string.nav_focus,
        selectedIcon = R.drawable.qb_feature_focus_selected,
        unselectedIcon = R.drawable.qb_feature_focus,
        testTag = "nav_focus"
    ),
    INSIGHTS(
        route = InsightsRoute,
        label = R.string.nav_insights,
        selectedIcon = R.drawable.qb_feature_insights_selected,
        unselectedIcon = R.drawable.qb_feature_insights,
        testTag = "nav_insights"
    )
}
