package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "quietbox_prefs")

enum class InboxLayout(val label: String) {
    MESSAGE("Individual messages"), NUMBER("Group by number"), CONTACT("Group by contact")
}

enum class SwipeDelete(val label: String) {
    OFF("Off"), LEFT("Swipe left"), RIGHT("Swipe right"), BOTH("Both directions")
}

data class FocusAndPrivacyPrefs(
    val focusEndTimeMillis: Long = 0L,
    val focusStartedAtMillis: Long = 0L,
    val focusLabel: String = "Deep Work",
    val focusPlannedMinutes: Int = 25,
    val focusBlockedCounter: Int = 0,
    val focusStrictMode: Boolean = true,
    val focusAllowUrgentVip: Boolean = true,
    val focusDistractionKeywords: Set<String> = defaultFocusKeywords,
    val workScheduleEnabled: Boolean = false,
    val workStartHour: Int = 9,
    val workEndHour: Int = 17,
    val privacyRedactOverview: Boolean = false,
    val localAlertsEnabled: Boolean = false,
    val autoPurgeDays: Int = 30,
    val inboxLayout: InboxLayout = InboxLayout.MESSAGE,
    val swipeDelete: SwipeDelete = SwipeDelete.OFF,
    val persianSpamEnabled: Boolean = true
) {
    fun isFocusActiveNow(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return focusEndTimeMillis > nowMillis
    }

    companion object {
        val defaultFocusKeywords = setOf(
            "sale", "promo", "discount", "newsletter", "giveaway", "crypto"
        )
    }
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val FOCUS_END_TIME = longPreferencesKey("focus_end_time")
        val FOCUS_STARTED_AT = longPreferencesKey("focus_started_at")
        val FOCUS_LABEL = stringPreferencesKey("focus_label")
        val FOCUS_PLANNED_MINUTES = intPreferencesKey("focus_planned_minutes")
        val FOCUS_BLOCKED_COUNTER = intPreferencesKey("focus_blocked_counter")
        val FOCUS_STRICT_MODE = booleanPreferencesKey("focus_strict_mode")
        val FOCUS_ALLOW_URGENT_VIP = booleanPreferencesKey("focus_allow_urgent_vip")
        val FOCUS_DISTRACTION_KEYWORDS = stringSetPreferencesKey("focus_distraction_keywords")
        val WORK_SCHEDULE_ENABLED = booleanPreferencesKey("work_schedule_enabled")
        val WORK_START_HOUR = intPreferencesKey("work_start_hour")
        val WORK_END_HOUR = intPreferencesKey("work_end_hour")
        val PRIVACY_REDACT_OVERVIEW = booleanPreferencesKey("privacy_redact_overview")
        val LOCAL_ALERTS_ENABLED = booleanPreferencesKey("local_alerts_enabled")
        val INBOX_LAYOUT = stringPreferencesKey("inbox_layout")
        val SWIPE_DELETE = stringPreferencesKey("swipe_delete")
        val PERSIAN_SPAM = booleanPreferencesKey("persian_spam")
        val AUTO_PURGE_DAYS = intPreferencesKey("auto_purge_days")
    }

    val prefsFlow: Flow<FocusAndPrivacyPrefs> = context.dataStore.data.map { prefs ->
        FocusAndPrivacyPrefs(
            focusEndTimeMillis = prefs[Keys.FOCUS_END_TIME] ?: 0L,
            focusStartedAtMillis = prefs[Keys.FOCUS_STARTED_AT] ?: 0L,
            focusLabel = prefs[Keys.FOCUS_LABEL] ?: "Deep Work",
            focusPlannedMinutes = prefs[Keys.FOCUS_PLANNED_MINUTES] ?: 25,
            focusBlockedCounter = prefs[Keys.FOCUS_BLOCKED_COUNTER] ?: 0,
            focusStrictMode = prefs[Keys.FOCUS_STRICT_MODE] ?: true,
            focusAllowUrgentVip = prefs[Keys.FOCUS_ALLOW_URGENT_VIP] ?: true,
            focusDistractionKeywords = prefs[Keys.FOCUS_DISTRACTION_KEYWORDS]
                ?: FocusAndPrivacyPrefs.defaultFocusKeywords,
            workScheduleEnabled = prefs[Keys.WORK_SCHEDULE_ENABLED] ?: false,
            workStartHour = prefs[Keys.WORK_START_HOUR] ?: 9,
            workEndHour = prefs[Keys.WORK_END_HOUR] ?: 17,
            privacyRedactOverview = prefs[Keys.PRIVACY_REDACT_OVERVIEW] ?: false,
            localAlertsEnabled = prefs[Keys.LOCAL_ALERTS_ENABLED] ?: false,
            autoPurgeDays = prefs[Keys.AUTO_PURGE_DAYS] ?: 30,
            inboxLayout = InboxLayout.entries.firstOrNull { it.name == prefs[Keys.INBOX_LAYOUT] } ?: InboxLayout.MESSAGE,
            swipeDelete = SwipeDelete.entries.firstOrNull { it.name == prefs[Keys.SWIPE_DELETE] } ?: SwipeDelete.OFF,
            persianSpamEnabled = prefs[Keys.PERSIAN_SPAM] ?: true
        )
    }

    suspend fun startFocusSession(label: String, durationMinutes: Int) {
        val now = System.currentTimeMillis()
        context.dataStore.edit { prefs ->
            prefs[Keys.FOCUS_STARTED_AT] = now
            prefs[Keys.FOCUS_END_TIME] = now + durationMinutes * 60_000L
            prefs[Keys.FOCUS_LABEL] = label
            prefs[Keys.FOCUS_PLANNED_MINUTES] = durationMinutes
            prefs[Keys.FOCUS_BLOCKED_COUNTER] = 0
        }
    }

    suspend fun clearFocusSession() {
        context.dataStore.edit { prefs ->
            prefs[Keys.FOCUS_END_TIME] = 0L
            prefs[Keys.FOCUS_STARTED_AT] = 0L
            prefs[Keys.FOCUS_BLOCKED_COUNTER] = 0
        }
    }

    suspend fun incrementFocusBlockedCounter() {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.FOCUS_BLOCKED_COUNTER] ?: 0
            prefs[Keys.FOCUS_BLOCKED_COUNTER] = current + 1
        }
    }

    suspend fun setFocusStrictMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FOCUS_STRICT_MODE] = enabled }
    }

    suspend fun setFocusAllowUrgentVip(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FOCUS_ALLOW_URGENT_VIP] = enabled }
    }

    suspend fun setFocusDistractionKeywords(keywords: Set<String>) {
        context.dataStore.edit { it[Keys.FOCUS_DISTRACTION_KEYWORDS] = keywords }
    }

    suspend fun setWorkSchedule(enabled: Boolean, startHour: Int, endHour: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WORK_SCHEDULE_ENABLED] = enabled
            prefs[Keys.WORK_START_HOUR] = startHour.coerceIn(0, 23)
            prefs[Keys.WORK_END_HOUR] = endHour.coerceIn(0, 23)
        }
    }

    suspend fun setPrivacyRedactOverview(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PRIVACY_REDACT_OVERVIEW] = enabled }
    }

    suspend fun setLocalAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LOCAL_ALERTS_ENABLED] = enabled }
    }

    suspend fun setInboxLayout(layout: InboxLayout) {
        context.dataStore.edit { it[Keys.INBOX_LAYOUT] = layout.name }
    }

    suspend fun setSwipeDelete(direction: SwipeDelete) {
        context.dataStore.edit { it[Keys.SWIPE_DELETE] = direction.name }
    }

    suspend fun setPersianSpamEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PERSIAN_SPAM] = enabled }
    }

    suspend fun setAutoPurgeDays(days: Int) {
        context.dataStore.edit { it[Keys.AUTO_PURGE_DAYS] = days }
    }
}
