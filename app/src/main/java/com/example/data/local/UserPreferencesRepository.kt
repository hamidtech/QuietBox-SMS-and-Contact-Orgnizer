package com.example.data.local

import android.content.Context
import android.content.pm.PackageManager
import com.example.domain.CategoryNotificationPolicies
import com.example.domain.ChatOptions
import com.example.domain.SearchMatch
import com.example.data.updates.FilterCatalog
import com.example.domain.ConversationOrganization
import com.example.domain.ConversationFlag
import com.example.domain.toggle
import com.example.domain.SmsCategory
import com.example.domain.SmsDirectory
import kotlinx.serialization.json.Json
import kotlinx.serialization.Serializable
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
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onStart

private val organizationJson = Json { ignoreUnknownKeys = true }

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "quietbox_prefs")

@Serializable
enum class SwipeDelete(val label: String) {
    OFF("Off"), LEFT("Swipe left"), RIGHT("Swipe right"), BOTH("Both directions")
}

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("System"), LIGHT("Light"), DARK("Dark")
}

@Serializable
enum class Accent(val label: String, val light: Long, val dark: Long) {
    FOREST("Forest", 0xFF17634B, 0xFF9DD8C0),
    OCEAN("Ocean", 0xFF245EA5, 0xFFA9C9FF),
    VIOLET("Violet", 0xFF684D99, 0xFFD3BDF8),
    ROSE("Rose", 0xFF923F5D, 0xFFFFB1C8),
    AMBER("Amber", 0xFF805318, 0xFFFFCB85)
}

@Serializable
enum class AppFont(val label: String) {
    QUIETBOX("QuietBox"), SYSTEM("System"), SERIF("Serif"), MONOSPACE("Monospace")
}

@Serializable
data class Appearance(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val accent: Accent = Accent.FOREST,
    val font: AppFont = AppFont.QUIETBOX
)

@Serializable
enum class HomePage(val label: String) {
    MESSAGES("Messages"), UNREAD("Unread messages"), CATEGORY("Selected category"), CONTACTS("Contacts"), CALLS("Calls"), LAST("Last tab")
}

@Serializable
enum class ChipPalette(val label: String) {
    SIMPLE("Simple colors"), PASTEL("Pastel"), NEON("Neon"), MONO("Monochrome")
}

@Serializable
enum class InboxSwipe(val label: String) {
    OFF("Off"), TRASH("Choose messages to delete"), READ("Toggle read/unread")
}

@Serializable
enum class InboxDensity(val label: String, val avatarDp: Int, val paddingDp: Int) {
    COMPACT("Compact", 36, 6), DEFAULT("Default", 44, 12), COMFORTABLE("Comfortable", 52, 18)
}

@Serializable
enum class InboxSort(val label: String) {
    LATEST("Latest activity"), NAME("Name"), UNREAD("Unread count")
}

@Serializable
data class FocusAndPrivacyPrefs(
    val appearance: Appearance = Appearance(),
    val home: HomePage = HomePage.MESSAGES,
    val homeCategory: String? = null,
    val lastTab: String? = null,
    val chipPalette: ChipPalette = ChipPalette.SIMPLE,
    val searchMatch: SearchMatch = SearchMatch.CONTAINS,
    val inboxLeft: InboxSwipe = InboxSwipe.TRASH,
    val inboxRight: InboxSwipe = InboxSwipe.READ,
    val inboxDensity: InboxDensity = InboxDensity.DEFAULT,
    val inboxSort: InboxSort = InboxSort.LATEST,
    val chat: ChatOptions = ChatOptions(),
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
    private val categoryNavigationKey = stringPreferencesKey("category_navigation_v1")

    private fun readCategoryNavigation(prefs: Preferences): CategoryNavigationState =
        prefs[categoryNavigationKey]?.let {
            runCatching { organizationJson.decodeFromString<CategoryNavigationState>(it) }.getOrNull()
        } ?: CategoryNavigationState()

    val categoryNavigation: Flow<CategoryNavigationState> =
        context.dataStore.data.map(::readCategoryNavigation).distinctUntilChanged()

    suspend fun updateCategoryNavigation(transform: (CategoryNavigationState) -> CategoryNavigationState) {
        context.dataStore.edit { prefs ->
            prefs[categoryNavigationKey] = organizationJson.encodeToString(transform(readCategoryNavigation(prefs)))
        }
    }


    private val notificationPolicyKey = stringPreferencesKey("category_notification_policies_v1")

    val notificationPolicies: Flow<CategoryNotificationPolicies> = context.dataStore.data
        .map { readNotificationPolicies(it[notificationPolicyKey]) }
        .distinctUntilChanged()

    suspend fun updateNotificationPolicies(transform: (CategoryNotificationPolicies) -> CategoryNotificationPolicies) {
        context.dataStore.edit { prefs ->
            val updated = transform(readNotificationPolicies(prefs[notificationPolicyKey]))
            prefs[notificationPolicyKey] = organizationJson.encodeToString(CategoryNotificationPolicies.serializer(), updated)
        }
    }

    private fun readNotificationPolicies(encoded: String?): CategoryNotificationPolicies =
        encoded?.let { raw -> runCatching {
            val decoded = organizationJson.decodeFromString(CategoryNotificationPolicies.serializer(), raw)
            val presentation = (organizationJson.parseToJsonElement(raw) as? kotlinx.serialization.json.JsonObject)
                ?.get("presentation") as? kotlinx.serialization.json.JsonObject
            if (presentation?.containsKey("hideVerificationCodes") == true) decoded
            else decoded.copy(presentation = decoded.presentation.copy(hideVerificationCodes = true))
        }.getOrNull() }
            ?: CategoryNotificationPolicies()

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
        val SWIPE_DELETE = stringPreferencesKey("swipe_delete")
        val PERSIAN_SPAM = booleanPreferencesKey("persian_spam")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT = stringPreferencesKey("accent")
        val FONT = stringPreferencesKey("font")
        val CHAT = stringPreferencesKey("chat_options")
        val DRAFTS = stringPreferencesKey("conversation_drafts")
        val GROUP_DRAFT_TO = stringPreferencesKey("new_draft_group_recipients")
        val NEW_DRAFT_TO = stringPreferencesKey("new_draft_recipient")
        val HOME = stringPreferencesKey("home_page")
        val HOME_CATEGORY = stringPreferencesKey("home_category")
        val LAST_TAB = stringPreferencesKey("last_tab")
        val WELCOME_COMPLETED = booleanPreferencesKey("welcome_completed")
        val CHIP_PALETTE = stringPreferencesKey("chip_palette")
        val SEARCH_MATCH = stringPreferencesKey("search_match")
        val INBOX_LEFT = stringPreferencesKey("inbox_swipe_left")
        val INBOX_RIGHT = stringPreferencesKey("inbox_swipe_right")
        val INBOX_DENSITY = stringPreferencesKey("inbox_density")
        val INBOX_SORT = stringPreferencesKey("inbox_sort")
        val ORGANIZATION = stringPreferencesKey("conversation_organization")
        val FILTER_CATALOG = stringPreferencesKey("filter_catalog")
        val CATEGORIES = stringPreferencesKey("sms_categories")
        val SENDER_RULES_VERSION = intPreferencesKey("sms_sender_rules_version")
        val AUTO_PURGE_DAYS = intPreferencesKey("auto_purge_days")
    }

    val welcomeCompleted: Flow<Boolean> = context.dataStore.data.map { prefs ->
        // Accounts for existing installs that predate the welcome screen.
        prefs[Keys.WELCOME_COMPLETED] ?: (prefs[Keys.LAST_TAB] != null || wasAppUpdated)
    }.catch { error ->
        if (error is java.io.IOException) emit(true) else throw error
    }.distinctUntilChanged()

    private val wasAppUpdated: Boolean by lazy {
        try {
            @Suppress("DEPRECATION")
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            info.firstInstallTime > 0 && info.lastUpdateTime > info.firstInstallTime
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    suspend fun completeWelcome() {
        context.dataStore.edit { prefs -> prefs[Keys.WELCOME_COMPLETED] = true }
    }

    val prefsFlow: Flow<FocusAndPrivacyPrefs> = context.dataStore.data.map { prefs ->
        FocusAndPrivacyPrefs(
            homeCategory = prefs[Keys.HOME_CATEGORY],
            lastTab = prefs[Keys.LAST_TAB],
            home = HomePage.entries.firstOrNull { it.name == prefs[Keys.HOME] } ?: HomePage.MESSAGES,
            chipPalette = ChipPalette.entries.firstOrNull { it.name == prefs[Keys.CHIP_PALETTE] } ?: ChipPalette.SIMPLE,
            searchMatch = SearchMatch.entries.firstOrNull { it.name == prefs[Keys.SEARCH_MATCH] } ?: SearchMatch.CONTAINS,
            inboxLeft = InboxSwipe.entries.firstOrNull { it.name == prefs[Keys.INBOX_LEFT] } ?: InboxSwipe.TRASH,
            inboxRight = InboxSwipe.entries.firstOrNull { it.name == prefs[Keys.INBOX_RIGHT] } ?: InboxSwipe.READ,
            inboxDensity = InboxDensity.entries.firstOrNull { it.name == prefs[Keys.INBOX_DENSITY] } ?: InboxDensity.DEFAULT,
            inboxSort = InboxSort.entries.firstOrNull { it.name == prefs[Keys.INBOX_SORT] } ?: InboxSort.LATEST,
            chat = prefs[Keys.CHAT]?.let { runCatching { Json.decodeFromString<ChatOptions>(it) }.getOrNull() } ?: ChatOptions(),
            appearance = Appearance(
                ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] } ?: ThemeMode.SYSTEM,
                Accent.entries.firstOrNull { it.name == prefs[Keys.ACCENT] } ?: Accent.FOREST,
                AppFont.entries.firstOrNull { it.name == prefs[Keys.FONT] } ?: AppFont.QUIETBOX
            ),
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
            swipeDelete = SwipeDelete.entries.firstOrNull { it.name == prefs[Keys.SWIPE_DELETE] } ?: SwipeDelete.OFF,
            persianSpamEnabled = prefs[Keys.PERSIAN_SPAM] ?: true
        )
    }

    val starterCategories by lazy { SmsDirectory.get(context).defaultCategories() }

    val categoriesFlow: Flow<List<SmsCategory>> = context.dataStore.data
        .onStart { migrateSenderRules() }
        .map { it[Keys.CATEGORIES] to it[Keys.FILTER_CATALOG] }
        .distinctUntilChanged()
        .map { (custom, catalog) -> readCategories(custom, catalog) }

    private suspend fun migrateSenderRules() {
        context.dataStore.edit { prefs ->
            if ((prefs[Keys.SENDER_RULES_VERSION] ?: 0) >= 1) return@edit
            if (prefs[Keys.CATEGORIES] != null) {
                val defaults = starterCategories.associateBy { it.id }
                val updated = readCategories(prefs).map { category ->
                    if (!category.senderOnly) return@map category
                    val newNumbers = defaults[category.id]?.senders.orEmpty()
                        .filter { sender -> sender.all(Char::isDigit) && sender != "100064140" }
                    category.copy(keywords = emptyList(), senders = (category.senders + newNumbers).distinct())
                }
                prefs[Keys.CATEGORIES] = Json.encodeToString(updated)
            }
            prefs[Keys.SENDER_RULES_VERSION] = 1
        }
    }

    private fun readCategories(prefs: Preferences) = readCategories(prefs[Keys.CATEGORIES], prefs[Keys.FILTER_CATALOG])

    private fun readCategories(custom: String?, catalog: String?): List<SmsCategory> =
        custom?.let { encoded ->
            runCatching { Json.decodeFromString<List<SmsCategory>>(encoded) }.getOrNull()
        } ?: (decodeCatalog(catalog)?.categories ?: starterCategories)

    private fun catalogFrom(prefs: Preferences) = decodeCatalog(prefs[Keys.FILTER_CATALOG])

    private fun decodeCatalog(encoded: String?): FilterCatalog? = encoded?.let {
        runCatching { Json.decodeFromString<FilterCatalog>(it) }.getOrNull()
    }

    val filterCatalog = context.dataStore.data.map { it[Keys.FILTER_CATALOG] }.distinctUntilChanged().map(::decodeCatalog)

    suspend fun installCatalog(catalog: FilterCatalog, preserve: Boolean) {
        context.dataStore.edit { prefs ->
            val previous = catalogFrom(prefs)
            require(catalog.version >= (previous?.version ?: 0)) { "An older catalog cannot replace your current rules." }
            if (preserve && prefs[Keys.CATEGORIES] != null) {
                val current = readCategories(prefs).associateBy { it.id }
                val baseline = (previous?.categories ?: starterCategories).associateBy { it.id }
                val remote = catalog.categories.associateBy { it.id }
                val ids = remote.keys + current.keys
                val merged = ids.mapNotNull { id ->
                    val local = current[id]
                    val old = baseline[id]
                    if (local != old) local else remote[id]
                }
                prefs[Keys.CATEGORIES] = Json.encodeToString(merged)
            } else prefs.remove(Keys.CATEGORIES)
            prefs[Keys.FILTER_CATALOG] = Json.encodeToString(catalog)
        }
    }

    suspend fun saveCategory(category: SmsCategory) {
        context.dataStore.edit { prefs ->
            val current = readCategories(prefs)
            val updated = if (current.any { it.id == category.id }) {
                current.map { if (it.id == category.id) category else it }
            } else current + category
            prefs[Keys.CATEGORIES] = Json.encodeToString(updated)
        }
    }

    suspend fun removeCategory(id: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CATEGORIES] = Json.encodeToString(readCategories(prefs).filterNot { it.id == id })
        }
    }

    suspend fun restoreCategories() {
        context.dataStore.edit { it.remove(Keys.CATEGORIES) }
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

    suspend fun setSwipeDelete(direction: SwipeDelete) {
        context.dataStore.edit { it[Keys.SWIPE_DELETE] = direction.name }
    }

    suspend fun setPersianSpamEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PERSIAN_SPAM] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccent(accent: Accent) {
        context.dataStore.edit { it[Keys.ACCENT] = accent.name }
    }

    val organization = context.dataStore.data.map { organizationFrom(it) }.distinctUntilChanged()

    private fun organizationFrom(prefs: Preferences) = prefs[Keys.ORGANIZATION]?.let {
        runCatching { organizationJson.decodeFromString<ConversationOrganization>(it) }
            .getOrNull()?.let { saved ->
                saved.copy(
                    pinned = saved.pinned.mapTo(linkedSetOf(), com.example.data.sms.DeviceSms::numberKey),
                    muted = saved.muted.mapTo(linkedSetOf(), com.example.data.sms.DeviceSms::numberKey),
                    muteUntil = saved.muteUntil.entries.groupBy { com.example.data.sms.DeviceSms.numberKey(it.key) }
                        .mapValues { (_, entries) -> entries.maxOf { it.value } },
                    archived = saved.archived.mapTo(linkedSetOf(), com.example.data.sms.DeviceSms::numberKey)
                )
            }
    } ?: ConversationOrganization()

    suspend fun toggleConversation(key: String, flag: ConversationFlag) {
        context.dataStore.edit { prefs ->
            val current = organizationFrom(prefs)
            val updated = when (flag) {
                ConversationFlag.PINNED -> current.copy(pinned = current.pinned.toggle(key))
                ConversationFlag.MUTED -> current.withMute(key,
                    if (current.isMuted(key)) 0 else null, System.currentTimeMillis())
                ConversationFlag.ARCHIVED -> current.copy(archived = current.archived.toggle(key))
            }
            prefs[Keys.ORGANIZATION] = Json.encodeToString(updated)
        }
    }

    suspend fun setSimPreference(keys: Set<String>, preference: com.example.domain.SimPreference) {
        require(preference.mode != com.example.domain.SimMode.FIXED || (preference.fixedLine ?: -1) >= 0)
        context.dataStore.edit { prefs ->
            val current = organizationFrom(prefs)
            val updated = if (preference.mode == com.example.domain.SimMode.DEFAULT)
                current.simPreferences - keys else current.simPreferences + keys.associateWith { preference }
            prefs[Keys.ORGANIZATION] = Json.encodeToString(current.copy(simPreferences = updated))
        }
    }

    suspend fun setConversationMute(key: String, hours: Int?) {
        context.dataStore.edit { prefs ->
            val current = organizationFrom(prefs)
            prefs[Keys.ORGANIZATION] = Json.encodeToString(current.withMute(key, hours, System.currentTimeMillis()))
        }
    }

    suspend fun moveConversations(addresses: Set<String>, category: String?, asRule: Boolean, now: Long) =
        moveConversations(addresses, category, if (asRule) com.example.domain.CategoryScope.ALL else com.example.domain.CategoryScope.EXISTING, now)

    suspend fun assignMessageCategory(message: com.example.data.sms.DeviceSmsMessage, category: String?) {
        context.dataStore.edit { prefs ->
            val organization = organizationFrom(prefs)
            val assignments = organization.messageCategories
            val updated = if (category == null) assignments - message.id else assignments + (
                message.id to com.example.domain.MessageCategoryOverride(category, message.address, message.dateMillis)
            )
            prefs[Keys.ORGANIZATION] = Json.encodeToString(organization.copy(messageCategories = updated))
        }
    }

    suspend fun moveConversations(addresses: Set<String>, category: String?, scope: com.example.domain.CategoryScope, now: Long) {
        context.dataStore.edit { prefs ->
            val current = organizationFrom(prefs)
            prefs[Keys.ORGANIZATION] = Json.encodeToString(current.moveCategory(addresses, category, scope, now))
        }
    }

    suspend fun toggleStar(id: Long) {
        context.dataStore.edit { prefs ->
            val current = organizationFrom(prefs)
            prefs[Keys.ORGANIZATION] = Json.encodeToString(current.copy(starred = current.starred.toggle(id)))
        }
    }

    private fun drafts(prefs: Preferences): Map<String, String> = prefs[Keys.DRAFTS]?.let {
        runCatching { Json.decodeFromString<Map<String, String>>(it) }.getOrNull()
    }.orEmpty()

    suspend fun backupDrafts(): BackupDrafts {
        val snapshot = context.dataStore.data.first()
        val group = snapshot[Keys.GROUP_DRAFT_TO]?.let {
            runCatching { Json.decodeFromString<List<String>>(it) }.getOrNull()
        }.orEmpty()
        return BackupDrafts(drafts(snapshot) - "handoff", snapshot[Keys.NEW_DRAFT_TO], group)
    }

    suspend fun getDraftForChat(key: String, address: String): String {
        val snapshot = context.dataStore.data.first()
        val stored = drafts(snapshot)[key].orEmpty()
        val newTo = snapshot[Keys.NEW_DRAFT_TO].orEmpty()
        val number = com.example.data.sms.DeviceSms.numberKey(address)
        if (stored.isNotBlank() || number.isBlank() || number != com.example.data.sms.DeviceSms.numberKey(newTo)) return stored

        var body = ""
        context.dataStore.edit { prefs ->
            val current = drafts(prefs)
            if (com.example.data.sms.DeviceSms.numberKey(prefs[Keys.NEW_DRAFT_TO].orEmpty()) == number) {
                body = current[key] ?: current["new"].orEmpty()
                if (body.isNotBlank()) {
                    prefs[Keys.DRAFTS] = Json.encodeToString(current - "new" + (key to body))
                    prefs.remove(Keys.NEW_DRAFT_TO)
                }
            }
        }
        return body
    }

    suspend fun getNewDraftRecipient(): String = context.dataStore.data.first()[Keys.NEW_DRAFT_TO].orEmpty()

    suspend fun saveNewDraftRecipient(address: String) {
        context.dataStore.edit {
            if (address.isBlank()) it.remove(Keys.NEW_DRAFT_TO)
            else it[Keys.NEW_DRAFT_TO] = address
            it.remove(Keys.GROUP_DRAFT_TO)
        }
    }

    suspend fun getGroupDraftRecipients(): List<String> =
        context.dataStore.data.first()[Keys.GROUP_DRAFT_TO]?.let { encoded ->
            runCatching { Json.decodeFromString<List<String>>(encoded) }.getOrNull()
        }.orEmpty()

    suspend fun saveGroupDraftRecipients(addresses: List<String>) {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.NEW_DRAFT_TO)
            prefs.remove(Keys.GROUP_DRAFT_TO)
            when (addresses.size) {
                0 -> Unit
                1 -> prefs[Keys.NEW_DRAFT_TO] = addresses.single()
                else -> prefs[Keys.GROUP_DRAFT_TO] = Json.encodeToString(addresses)
            }
        }
    }

    suspend fun saveDraft(key: String, body: String) {
        context.dataStore.edit { prefs ->
            val values = drafts(prefs)
            val updated = if (body.isBlank()) values - key else values + (key to body)
            if (updated != values) prefs[Keys.DRAFTS] = Json.encodeToString(updated)
        }
    }

    suspend fun setHome(page: HomePage) {
        context.dataStore.edit { it[Keys.HOME] = page.name }
    }

    suspend fun setChipPalette(value: ChipPalette) {
        context.dataStore.edit { it[Keys.CHIP_PALETTE] = value.name }
    }

    suspend fun setSearchMatch(value: SearchMatch) {
        context.dataStore.edit { it[Keys.SEARCH_MATCH] = value.name }
    }

    val inboxDrafts = context.dataStore.data.map { prefs ->
        val values = drafts(prefs) - "handoff"
        val to = prefs[Keys.NEW_DRAFT_TO]?.let(com.example.data.sms.DeviceSms::numberKey)
        val newDraft = values["new"]
        if (!to.isNullOrBlank() && !newDraft.isNullOrBlank()) mapOf(to to newDraft) + (values - "new") else values - "new"
    }.distinctUntilChanged()

    suspend fun setHomeCategory(id: String) {
        context.dataStore.edit { it[Keys.HOME_CATEGORY] = id }
    }

    suspend fun rememberLastTab(tab: String) {
        context.dataStore.edit { it[Keys.LAST_TAB] = tab }
    }

    suspend fun setInboxSwipe(left: Boolean, action: InboxSwipe) {
        context.dataStore.edit { it[if (left) Keys.INBOX_LEFT else Keys.INBOX_RIGHT] = action.name }
    }

    suspend fun restoreBackup(
        config: FocusAndPrivacyPrefs,
        categories: List<SmsCategory>,
        organization: ConversationOrganization,
        catalog: FilterCatalog?,
        navigation: CategoryNavigationState? = null,
        notificationPolicies: CategoryNotificationPolicies? = null,
        backupDrafts: BackupDrafts? = null
    ) {
        context.dataStore.edit { prefs ->
            backupDrafts?.let { archive ->
                val existing = drafts(prefs)
                val restored = archive.messages - "handoff"
                if ("new" in restored && "new" !in existing) {
                    prefs.remove(Keys.NEW_DRAFT_TO)
                    prefs.remove(Keys.GROUP_DRAFT_TO)
                    if (archive.groupRecipients.isNotEmpty()) {
                        prefs[Keys.GROUP_DRAFT_TO] = Json.encodeToString(archive.groupRecipients)
                    } else archive.newRecipient?.let { prefs[Keys.NEW_DRAFT_TO] = it }
                }
                prefs[Keys.DRAFTS] = Json.encodeToString(restored + existing)
            }
            notificationPolicies?.let { prefs[notificationPolicyKey] = organizationJson.encodeToString(CategoryNotificationPolicies.serializer(), it) }
            navigation?.let { prefs[categoryNavigationKey] = organizationJson.encodeToString(it) }
            prefs[Keys.THEME_MODE] = config.appearance.mode.name
            prefs[Keys.ACCENT] = config.appearance.accent.name
            prefs[Keys.FONT] = config.appearance.font.name
            prefs[Keys.CHAT] = Json.encodeToString(config.chat)
            prefs[Keys.HOME] = config.home.name
            config.homeCategory?.let { prefs[Keys.HOME_CATEGORY] = it } ?: prefs.remove(Keys.HOME_CATEGORY)
            config.lastTab?.let { prefs[Keys.LAST_TAB] = it } ?: prefs.remove(Keys.LAST_TAB)
            prefs[Keys.CHIP_PALETTE] = config.chipPalette.name
            prefs[Keys.SEARCH_MATCH] = config.searchMatch.name
            prefs[Keys.INBOX_LEFT] = config.inboxLeft.name
            prefs[Keys.INBOX_RIGHT] = config.inboxRight.name
            prefs[Keys.INBOX_DENSITY] = config.inboxDensity.name
            prefs[Keys.INBOX_SORT] = config.inboxSort.name
            prefs[Keys.FOCUS_STRICT_MODE] = config.focusStrictMode
            prefs[Keys.FOCUS_ALLOW_URGENT_VIP] = config.focusAllowUrgentVip
            prefs[Keys.FOCUS_DISTRACTION_KEYWORDS] = config.focusDistractionKeywords
            prefs[Keys.WORK_SCHEDULE_ENABLED] = config.workScheduleEnabled
            prefs[Keys.WORK_START_HOUR] = config.workStartHour
            prefs[Keys.WORK_END_HOUR] = config.workEndHour
            prefs[Keys.PRIVACY_REDACT_OVERVIEW] = config.privacyRedactOverview
            prefs[Keys.LOCAL_ALERTS_ENABLED] = config.localAlertsEnabled
            prefs[Keys.SWIPE_DELETE] = config.swipeDelete.name
            prefs[Keys.PERSIAN_SPAM] = config.persianSpamEnabled
            prefs[Keys.AUTO_PURGE_DAYS] = config.autoPurgeDays
            prefs[Keys.ORGANIZATION] = Json.encodeToString(organization)
            prefs[Keys.CATEGORIES] = Json.encodeToString(categories)
            if (catalog == null) prefs.remove(Keys.FILTER_CATALOG)
            else prefs[Keys.FILTER_CATALOG] = Json.encodeToString(catalog)
            prefs[Keys.SENDER_RULES_VERSION] = 1
        }
    }

    suspend fun setInboxDensity(value: InboxDensity) {
        context.dataStore.edit { it[Keys.INBOX_DENSITY] = value.name }
    }

    suspend fun setInboxSort(value: InboxSort) {
        context.dataStore.edit { it[Keys.INBOX_SORT] = value.name }
    }

    suspend fun setChatOptions(options: ChatOptions) {
        context.dataStore.edit { it[Keys.CHAT] = Json.encodeToString(options) }
    }

    suspend fun setFont(font: AppFont) {
        context.dataStore.edit { it[Keys.FONT] = font.name }
    }
}
