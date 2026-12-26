package com.example.ui

import com.example.R

import android.app.Application
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Telephony
import com.example.data.sms.DeviceSms
import com.example.data.sms.SmsHandoffUnconfirmed
import com.example.data.sms.DeviceSmsMessage
import com.example.data.sms.PendingSmsDeletes
import com.example.data.local.PendingSmsDeletion
import com.example.data.local.SwipeDelete
import com.example.data.local.Accent
import com.example.data.local.AppFont
import com.example.data.local.ThemeMode
import com.example.data.sms.SmsSchedule
import com.example.domain.SmsCategory
import com.example.domain.SmsReaction
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlinx.coroutines.channels.Channel
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.contacts.ContactRepository
import com.example.data.local.FilterRuleEntity
import com.example.data.local.FocusAndPrivacyPrefs
import com.example.data.local.FocusSessionEntity
import com.example.data.local.InboxMessageEntity
import com.example.data.local.QuietBoxDatabase
import com.example.data.local.QuietBoxRepository
import com.example.data.local.UserPreferencesRepository
import com.example.data.sms.SmsSyncRepository
import com.example.domain.BlocklistExportItem
import com.example.domain.ContactDashboardSummary
import com.example.domain.ContactIssueFilter
import com.example.domain.ContactSourceCategory
import com.example.domain.DeviceContact
import com.example.domain.InboxBucket
import com.example.domain.MessagePlatform
import com.example.domain.MessagePriority
import com.example.domain.MessagingAnalyticsSnapshot
import com.example.domain.QuietBoxJsonExporter
import com.example.domain.RuleAction
import com.example.domain.RuleTarget
import com.example.domain.StaleCleanupReport
import com.example.domain.StaleContactAnalyzer
import com.example.domain.StaleInactivityThreshold
import com.example.util.LocalNotificationHelper
import kotlinx.coroutines.delay
import com.example.data.privacy.MovedContact
import com.example.data.privacy.MovedConversations
import com.example.data.privacy.numberKeys
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CleanupSearch(val label: String) {
    ANY("Sender or text"), SENDER("Sender"), TEXT("Message text")
}

data class InboxFilterState(
    val selectedBucket: InboxBucket? = null,
    val searchQuery: String = "",
    val searchTarget: CleanupSearch = CleanupSearch.ANY
)

data class SmsAccess(val canRead: Boolean, val isDefault: Boolean)

data class InboxUiState(
    val visibleMessages: List<InboxMessageEntity> = emptyList(),
    val bucketCounts: Map<InboxBucket, Int> = emptyMap(),
    val filterState: InboxFilterState = InboxFilterState(),
    val isFocusActive: Boolean = false,
    val focusRemainingSeconds: Long = 0L,
    val hasReadSmsPermission: Boolean = false,
    val isDefaultSmsApp: Boolean = false,
    val isSyncingSms: Boolean = false
)

data class ContactsUiState(
    val hasReadPermission: Boolean = false,
    val hasWritePermission: Boolean = false,
    val isLoading: Boolean = false,
    val allContacts: List<DeviceContact> = emptyList(),
    val visibleContacts: List<DeviceContact> = emptyList(),
    val dashboard: ContactDashboardSummary = ContactDashboardSummary(),
    val issueFilter: ContactIssueFilter = ContactIssueFilter.ALL,
    val selectedSourceKey: String? = null,
    val selectedSourceCategory: ContactSourceCategory? = null,
    val searchQuery: String = "",
    val selectedContactIds: Set<Long> = emptySet(),
    val staleReport: StaleCleanupReport = StaleCleanupReport(),
    val staleCheckedIds: Set<Long> = emptySet()
)

class QuietBoxViewModel(
    application: Application,
    private val savedState: androidx.lifecycle.SavedStateHandle
) : AndroidViewModel(application) {

    private val database = QuietBoxDatabase.getInstance(application)
    private val prefsRepo = UserPreferencesRepository(application)
    val categoryNavigation = prefsRepo.categoryNavigation.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), com.example.data.local.CategoryNavigationState()
    )

    fun updateCategoryNavigation(transform: (com.example.data.local.CategoryNavigationState) -> com.example.data.local.CategoryNavigationState) {
        viewModelScope.launch { prefsRepo.updateCategoryNavigation(transform) }
    }
    val notificationHelper = LocalNotificationHelper(application)
    private val contactRepository = ContactRepository(application)
    private val smsSyncRepository = SmsSyncRepository(application)
    private val repository = QuietBoxRepository(
        dao = database.quietBoxDao(),
        prefsRepo = prefsRepo,
        notificationHelper = notificationHelper,
        context = application
    )

    private val smsDao = database.quietBoxDao()
    val pendingDeletes = smsDao.observePendingSms().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    private val _deleteNotice = MutableStateFlow<String?>(null)
    val deleteNotice = _deleteNotice.asStateFlow()

    private val _filterState = MutableStateFlow(InboxFilterState())
    val cleanupFilters = _filterState.asStateFlow()

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val clock = _nowMillis.asStateFlow()
    val inboxClock = clock.map { it / 60_000 }
        .stateIn(viewModelScope, SharingStarted.Eagerly, System.currentTimeMillis() / 60_000)

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()
    private val _cleanupSuccess = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val cleanupSuccess: SharedFlow<String> = _cleanupSuccess.asSharedFlow()

    // Contacts Cleaner State
    private val _allContacts = MutableStateFlow<List<DeviceContact>>(emptyList())
    internal val moved = MovedConversations(application)
    internal val movedKeys = moved.changes.map { it.numberKeys() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, moved.contacts().numberKeys())
    val visiblePendingDeletes = combine(pendingDeletes, movedKeys) { rows, keys ->
        rows.filterNot { DeviceSms.numberKey(it.address) in keys }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val deviceContacts = combine(_allContacts, movedKeys) { contacts, keys ->
        contacts.filterNot { contact -> contact.phones.any { DeviceSms.numberKey(it) in keys } }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    internal fun contactToMove(address: String): MovedContact {
        val key = DeviceSms.numberKey(address)
        val contacts = _allContacts.value.filter { contact -> contact.phones.any { DeviceSms.numberKey(it) == key } }
        return MovedContact(
            contacts.firstOrNull()?.displayName ?: address,
            (listOf(address) + contacts.flatMap { it.phones }).distinctBy(DeviceSms::numberKey)
        )
    }

    internal fun moveContact(contact: MovedContact): Boolean {
        if (!moved.add(contact)) return false
        val context = getApplication<Application>()
        com.example.util.LocalNotificationHelper(context).hideMovedNotifications(contact.addresses)
        val manager = android.appwidget.AppWidgetManager.getInstance(context)
        val provider = android.content.ComponentName(context, com.example.widget.QuickMessageWidget::class.java)
        manager.getAppWidgetIds(provider).forEach { com.example.widget.QuickMessageWidget.render(context, manager, it) }
        return true
    }

    internal suspend fun loadMovedConversation(contact: MovedContact, limit: Int): List<DeviceSmsMessage> {
        val trashed = pendingDeletes.value.mapTo(hashSetOf()) { it.externalSmsId }
        return smsSyncRepository.loadConversation(contact.addresses.first(), contact.addresses.drop(1), limit)
            .filterNot { it.id in trashed }
    }

    private val _contactsLoading = MutableStateFlow(false)
    private val _contactIssueFilter = MutableStateFlow(ContactIssueFilter.ALL)
    private val _contactSourceKey = MutableStateFlow<String?>(null)
    private val _contactSourceCategory = MutableStateFlow<ContactSourceCategory?>(null)
    private val _contactSearchQuery = MutableStateFlow("")
    private val _selectedContactIds = MutableStateFlow<Set<Long>>(emptySet())
    private val _contactsPermissionVersion = MutableStateFlow(0)
    private val _staleThreshold = MutableStateFlow(StaleInactivityThreshold.SIX_MONTHS)
    private val _staleCheckedIdsOverride = MutableStateFlow<Set<Long>?>(null)

    // Direct SMS Sync State
    private val _smsPermissionVersion = MutableStateFlow(0)
    private fun readSmsAccess() = SmsAccess(
        canRead = smsSyncRepository.hasReadSmsPermission(),
        isDefault = DeviceSms.isDefault(getApplication<Application>())
    )
    val smsAccess = _smsPermissionVersion.map { readSmsAccess() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, readSmsAccess())
    private val _isSyncingSms = MutableStateFlow(false)
    private val _smsActivityByPhone = MutableStateFlow<Map<String, Long>>(emptyMap())

    private val contactsBaseFlow = combine(
        deviceContacts,
        _contactsLoading,
        _contactIssueFilter,
        _contactSourceKey,
        _contactSourceCategory,
        _contactSearchQuery,
        _selectedContactIds,
        _contactsPermissionVersion
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val contacts = values[0] as List<DeviceContact>
        val loading = values[1] as Boolean
        val issueFilter = values[2] as ContactIssueFilter
        val sourceKey = values[3] as String?
        val sourceCategory = values[4] as ContactSourceCategory?
        val search = values[5] as String
        @Suppress("UNCHECKED_CAST")
        val selectedIds = values[6] as Set<Long>

        val dashboard = contactRepository.computeDashboardSummary(contacts)

        val filtered = contacts.filter { c ->
            val issueMatches = when (issueFilter) {
                ContactIssueFilter.ALL -> true
                ContactIssueFilter.NO_PHONE -> !c.hasPhone
                ContactIssueFilter.NO_EMAIL -> !c.hasEmail
                ContactIssueFilter.INCOMPLETE -> c.isIncomplete
                ContactIssueFilter.DUPLICATES -> c.isDuplicate
            }
            val sourceKeyMatches = if (sourceKey != null) {
                "${c.sourceCategory.name}|${c.sourceAccountName}" == sourceKey
            } else {
                true
            }
            val categoryMatches = if (sourceCategory != null) {
                c.sourceCategory == sourceCategory
            } else {
                true
            }
            val query = search.trim()
            val queryMatches = if (query.isEmpty()) {
                true
            } else {
                c.displayName.contains(query, ignoreCase = true) ||
                    c.phones.any { it.contains(query, ignoreCase = true) } ||
                    c.emails.any { it.contains(query, ignoreCase = true) } ||
                    c.organization.contains(query, ignoreCase = true)
            }
            issueMatches && sourceKeyMatches && categoryMatches && queryMatches
        }

        val validSelected = selectedIds.intersect(contacts.map { it.id }.toSet())

        ContactsUiState(
            hasReadPermission = contactRepository.hasReadContactsPermission(),
            hasWritePermission = contactRepository.hasWriteContactsPermission(),
            isLoading = loading,
            allContacts = contacts,
            visibleContacts = filtered,
            dashboard = dashboard,
            issueFilter = issueFilter,
            selectedSourceKey = sourceKey,
            selectedSourceCategory = sourceCategory,
            searchQuery = search,
            selectedContactIds = validSelected
        )
    }

    val contactsUiState: StateFlow<ContactsUiState> = combine(
        contactsBaseFlow,
        repository.allMessages,
        repository.filterRules,
        _staleThreshold,
        _staleCheckedIdsOverride,
        _smsActivityByPhone
    ) { values ->
        val base = values[0] as ContactsUiState
        @Suppress("UNCHECKED_CAST")
        val messages = values[1] as List<InboxMessageEntity>
        @Suppress("UNCHECKED_CAST")
        val rules = values[2] as List<FilterRuleEntity>
        val threshold = values[3] as StaleInactivityThreshold
        @Suppress("UNCHECKED_CAST")
        val checkedOverride = values[4] as Set<Long>?
        @Suppress("UNCHECKED_CAST")
        val smsActivity = values[5] as Map<String, Long>

        val report = StaleContactAnalyzer.analyze(
            contacts = base.allContacts,
            messages = messages,
            rules = rules,
            threshold = threshold,
            smsActivityByPhone = smsActivity
        )
        val suggestionIds = report.suggestions.map { it.contact.id }.toSet()
        val resolvedChecked = if (checkedOverride != null) {
            checkedOverride.intersect(suggestionIds)
        } else {
            emptySet()
        }
        base.copy(
            staleReport = report,
            staleCheckedIds = resolvedChecked
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ContactsUiState(
            hasReadPermission = contactRepository.hasReadContactsPermission(),
            hasWritePermission = contactRepository.hasWriteContactsPermission()
        )
    )

    val startupPrefs = repository.prefsFlow.map<FocusAndPrivacyPrefs, FocusAndPrivacyPrefs?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val prefs: StateFlow<FocusAndPrivacyPrefs> = repository.prefsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FocusAndPrivacyPrefs()
    )

    val filterRules: StateFlow<List<FilterRuleEntity>> = repository.filterRules.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val focusSessions: StateFlow<List<FocusSessionEntity>> = repository.focusSessions.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val analytics: StateFlow<MessagingAnalyticsSnapshot> = repository.analyticsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MessagingAnalyticsSnapshot()
    )

    private val visibleMessages = combine(repository.activeMessages, movedKeys) { messages, keys ->
        if (keys.isEmpty()) messages else messages.filterNot { DeviceSms.numberKey(it.senderHandle) in keys }
    }.flowOn(Dispatchers.Default)

    private val inboxCoreFlow = combine(
        visibleMessages,
        _filterState
    ) { messages, filter ->
        val counts = mapOf(
            InboxBucket.CLEAN to messages.count {
                val p = MessagePriority.fromNameOrDefault(it.priority)
                p == MessagePriority.URGENT || p == MessagePriority.NORMAL
            },
            InboxBucket.URGENT to messages.count {
                MessagePriority.fromNameOrDefault(it.priority) == MessagePriority.URGENT
            },
            InboxBucket.DIGEST to messages.count {
                MessagePriority.fromNameOrDefault(it.priority) == MessagePriority.DIGEST
            },
            InboxBucket.SPAM to messages.count {
                MessagePriority.fromNameOrDefault(it.priority) == MessagePriority.SPAM
            },
            InboxBucket.BLOCKED to messages.count {
                MessagePriority.fromNameOrDefault(it.priority) == MessagePriority.BLOCKED
            }
        )

        val bucketFiltered = messages.filter { msg ->
            val p = MessagePriority.fromNameOrDefault(msg.priority)
            when (filter.selectedBucket) {
                null -> true
                InboxBucket.CLEAN -> p == MessagePriority.URGENT || p == MessagePriority.NORMAL
                InboxBucket.URGENT -> p == MessagePriority.URGENT
                InboxBucket.DIGEST -> p == MessagePriority.DIGEST
                InboxBucket.SPAM -> p == MessagePriority.SPAM
                InboxBucket.BLOCKED -> p == MessagePriority.BLOCKED
            }
        }

        val query = filter.searchQuery.trim()
        val matcher = com.example.domain.MessageSearch(query, com.example.domain.SearchMatch.CONTAINS)
        val queryFiltered = if (query.isNotEmpty()) {
            bucketFiltered.filter {
                val sender = matcher.matches(it.sender) || matcher.matches(it.senderHandle)
                val body = matcher.matches(it.body)
                when (filter.searchTarget) {
                    CleanupSearch.ANY -> sender || body
                    CleanupSearch.SENDER -> sender
                    CleanupSearch.TEXT -> body
                }
            }
        } else {
            bucketFiltered
        }

        val sorted = queryFiltered.sortedWith(
            compareByDescending<InboxMessageEntity> {
                MessagePriority.fromNameOrDefault(it.priority) == MessagePriority.URGENT
            }.thenByDescending { it.receivedAtMillis }
        )

        InboxUiState(visibleMessages = sorted, bucketCounts = counts, filterState = filter)
    }.flowOn(Dispatchers.Default)

    val inboxUiState: StateFlow<InboxUiState> = combine(
        inboxCoreFlow,
        _smsPermissionVersion,
        _isSyncingSms,
        prefs,
        _nowMillis
    ) { core, _, syncing, currentPrefs, now ->
        val remainingSec = ((currentPrefs.focusEndTimeMillis - now) / 1000L).coerceAtLeast(0L)
        core.copy(
            isFocusActive = remainingSec > 0L,
            focusRemainingSeconds = remainingSec,
            hasReadSmsPermission = smsSyncRepository.hasReadSmsPermission(),
            isDefaultSmsApp = DeviceSms.isDefault(getApplication<Application>()),
            isSyncingSms = syncing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = InboxUiState(
            hasReadSmsPermission = smsSyncRepository.hasReadSmsPermission(),
            isDefaultSmsApp = DeviceSms.isDefault(getApplication<Application>())
        )
    )

    private val smsChanges = Channel<Unit>(Channel.CONFLATED)
    private val chatChanges = Channel<Unit>(Channel.CONFLATED)
    private val conversationLoad = Mutex()

    private val pendingSmsChanges = linkedSetOf<Long>()
    private var needsFullSmsRefresh = true
    private var lastFullSmsRefresh: Long? = null

    private fun onSmsProviderChanged(uri: android.net.Uri? = null) {
        val path = uri?.pathSegments.orEmpty()
        val id = path.lastOrNull()?.toLongOrNull()?.takeIf {
            uri?.authority == "sms" && (path.size == 1 ||
                (path.size == 2 && path.first() in setOf("inbox", "sent", "outbox", "failed", "draft", "queued")))
        }
        if (id == null || pendingSmsChanges.size >= 100) needsFullSmsRefresh = true
        else pendingSmsChanges.add(id)
        chatChanges.trySend(Unit)
        smsChanges.trySend(Unit)
    }

    private val smsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = onSmsProviderChanged()
        override fun onChange(selfChange: Boolean, uri: android.net.Uri?) = onSmsProviderChanged(uri)
    }
    private var observingSms = false
    private val _draftRecipient = MutableStateFlow<String?>(null)
    val draftRecipient = _draftRecipient.asStateFlow()
    private val _conversationLoading = MutableStateFlow(false)
    val conversationLoading = _conversationLoading.asStateFlow()
    private val _initialSmsBody = MutableStateFlow("")
    val initialSmsBody = _initialSmsBody.asStateFlow()
    private val _latestOutgoing = MutableStateFlow<List<DeviceSmsMessage>>(emptyList())
    private val _outgoingLoaded = MutableStateFlow(false)
    private val _outgoing = MutableStateFlow<List<DeviceSmsMessage>>(emptyList())
    val outgoing = combine(_outgoing, movedKeys) { messages, keys ->
        if (keys.isEmpty()) messages else messages.filterNot { DeviceSms.numberKey(it.address) in keys }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    private val incomingSubscriptionIds = MutableStateFlow<Map<Long, Int>>(emptyMap())
    private companion object {
        const val CHAT_PAGE_SIZE = 150
    }

    private val _conversationHasOlder = MutableStateFlow(false)
    val conversationHasOlder = _conversationHasOlder.asStateFlow()
    private var conversationFullHistory = false
    private var loadedConversationGeneration = -1
    private val _conversation = MutableStateFlow<List<DeviceSmsMessage>>(emptyList())
    val conversation = _conversation.asStateFlow()
    private val _sending = MutableStateFlow(false)
    val sending = _sending.asStateFlow()
    private val _sendError = MutableStateFlow<String?>(null)
    val sendError = _sendError.asStateFlow()

    init {
        viewModelScope.launch {
            val notificationOrganization = prefsRepo.organization
                .map { it.copy(pinned = emptySet(), starred = emptySet(), archived = emptySet(), simPreferences = emptyMap()) }
                .distinctUntilChanged()
            combine(prefsRepo.notificationPolicies, prefsRepo.categoriesFlow, notificationOrganization) { _, _, _ -> Unit }
                .collectLatest {
                    delay(200)
                    repository.refreshActiveSmsNotifications()
                }
        }
        viewModelScope.launch {
            val app = getApplication<Application>()
            PendingSmsDeletes.recover(app)
            repository.recoverFocusSession()
            withContext(Dispatchers.IO) { SmsSchedule.restore(app) }
        }
        viewModelScope.launch {
            repository.ensureStarterRulesSeeded()
            if (contactRepository.hasReadContactsPermission()) {
                refreshContacts()
            }
        }
        viewModelScope.launch {
            for (change in smsChanges) {
                delay(150)
                smsChanges.tryReceive()
                val full = needsFullSmsRefresh || smsSnapshotExpired()
                val ids = pendingSmsChanges.toSet()
                needsFullSmsRefresh = false
                pendingSmsChanges.clear()
                val affected = if (full || ids.isEmpty()) null else ids
                if (affected == null && !_outgoingLoaded.value && DeviceSms.isDefault(getApplication<Application>()) && smsSyncRepository.hasReadSmsPermission()) {
                    try {
                        _latestOutgoing.value = smsSyncRepository.loadConversation(null, latestPerSender = true,
                            excludedIds = smsDao.observePendingSms().first().mapTo(mutableSetOf()) { it.externalSmsId })
                    } catch (_: SecurityException) {
                        _smsPermissionVersion.value += 1
                    }
                }
                if (refreshDeviceSms(affected)) {
                    loadOutgoing(affected)
                    if (affected == null) {
                        // Contact cleanup consumes this snapshot. Inbox previews do not.
                        _smsActivityByPhone.value = smsSyncRepository.loadLastSmsTimestampByPhone()
                    }
                }
            }
        }
        viewModelScope.launch {
            for (change in chatChanges) {
                _draftRecipient.value?.takeIf(String::isNotBlank)?.let { loadConversation(it) }
            }
        }
        viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                _nowMillis.value = now
                delay(1000L)
            }
        }
    }

    private fun smsSnapshotExpired(): Boolean {
        val last = lastFullSmsRefresh ?: return true
        return android.os.SystemClock.elapsedRealtime() - last >= 5 * 60_000L
    }

    fun onSmsPermissionUpdated() {
        val app = getApplication<Application>()
        _smsPermissionVersion.value += 1
        val canObserve = DeviceSms.isDefault(app) && smsSyncRepository.hasReadSmsPermission()
        if (canObserve && !observingSms) {
            app.contentResolver.registerContentObserver(Telephony.Sms.CONTENT_URI, true, smsObserver)
            observingSms = true
            onSmsProviderChanged()
        } else if (!canObserve && observingSms) {
            app.contentResolver.unregisterContentObserver(smsObserver)
            observingSms = false
            lastFullSmsRefresh = null
            _outgoingLoaded.value = false
            _latestOutgoing.value = emptyList()
            _outgoing.value = emptyList()
        } else if (canObserve && (needsFullSmsRefresh || smsSnapshotExpired())) {
            onSmsProviderChanged()
        }
    }

    override fun onCleared() {
        if (observingSms) getApplication<Application>().contentResolver.unregisterContentObserver(smsObserver)
        smsChanges.close()
        chatChanges.close()
        super.onCleared()
    }

    private suspend fun refreshDeviceSms(ids: Set<Long>? = null): Boolean {
        if (!DeviceSms.isDefault(getApplication<Application>()) || !smsSyncRepository.hasReadSmsPermission()) return false
        _isSyncingSms.value = true
        return try {
            repository.ensureStarterRulesSeeded()
            DeviceSms.recoverSendResults(getApplication<Application>())
            if (ids == null) {
                incomingSubscriptionIds.value = smsSyncRepository.syncInboxSms(repository).subscriptionIds
                lastFullSmsRefresh = android.os.SystemClock.elapsedRealtime()
            } else {
                val changed = smsSyncRepository.syncInboxChanges(repository, ids)
                incomingSubscriptionIds.value = (incomingSubscriptionIds.value - ids) + changed
            }
            true
        } catch (_: SecurityException) {
            needsFullSmsRefresh = true
            _smsPermissionVersion.value += 1
            false
        } catch (error: RuntimeException) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            needsFullSmsRefresh = true
            _snackbarMessages.emit("SMS sync was interrupted. Open QuietBox again to retry.")
            false
        } finally {
            _isSyncingSms.value = false
        }
    }

    private var bodyChanged = false
    private var recipientChanged = false
    private val _newDraftTo = MutableStateFlow("")
    val newDraftTo = _newDraftTo.asStateFlow()
    private val _groupDraftRecipients = MutableStateFlow<List<String>>(emptyList())
    val groupDraftRecipients = _groupDraftRecipients.asStateFlow()
    private var draftGeneration = 0

    private fun draftKey(address: String): String = DeviceSms.numberKey(address).ifBlank { "new" }

    private var openDraftKey = "new"
    private var temporaryDraft = false
    private val _spamHistoryOnly = MutableStateFlow(false)
    val spamHistoryOnly = _spamHistoryOnly.asStateFlow()
    val confirmedSpamIds = repository.allMessages.map { messages ->
        messages.mapNotNull { message ->
            message.externalSmsId.takeIf { com.example.domain.isConfirmedSpam(message.priority, message.filterReason) }
        }.toSet()
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    fun restoreSmsDraft() {
        if (_draftRecipient.value != null) return
        val recipient = savedState.get<String>("draft_recipient") ?: return
        if (moved.contains(recipient)) {
            closeSmsDraft()
            return
        }
        openDraft(recipient, "", savedState.get<Boolean>("temporary_draft") == true,
            spamOnly = savedState.get<Boolean>("spam_history") == true)
    }

    private val _quickMessageFocus = MutableStateFlow(false)
    val quickMessageFocus = _quickMessageFocus.asStateFlow()
    fun consumeQuickMessageFocus() { _quickMessageFocus.value = false }

    fun openQuickMessageDraft(recipient: String) {
        openSmsDraft(recipient)
        _quickMessageFocus.value = true
    }

    fun openSmsDraft(recipient: String = "", body: String = "") {
        _quickMessageFocus.value = false
        openDraft(recipient, body, temporary = body.isNotBlank())
    }

    fun openSpamConversation(recipient: String) = openDraft(recipient, "", temporary = false, spamOnly = true)

    private fun openDraft(recipient: String, body: String, temporary: Boolean, spamOnly: Boolean = false) {
        if (moved.contains(recipient)) return
        _spamHistoryOnly.value = spamOnly
        savedState["spam_history"] = spamOnly
        val generation = ++draftGeneration
        val key = if (temporary) "handoff" else draftKey(recipient)
        temporaryDraft = temporary
        openDraftKey = key
        savedState["draft_recipient"] = recipient
        savedState["temporary_draft"] = temporary
        bodyChanged = body.isNotEmpty()
        recipientChanged = body.isNotEmpty()
        _newDraftTo.value = ""
        _groupDraftRecipients.value = emptyList()
        _initialSmsBody.value = body
        _conversationLoading.value = recipient.isNotBlank()
        _conversation.value = emptyList()
        _sendError.value = null
        _draftRecipient.value = recipient
        viewModelScope.launch {
            if (spamOnly) {
                if (generation == draftGeneration) loadConversation(recipient)
                return@launch
            }
            if (body.isEmpty()) {
                val stored = try {
                    if (temporary) prefsRepo.getDraftForChat(key, "") else prefsRepo.getDraftForChat(key, recipient)
                } catch (_: java.io.IOException) { "" }
                if (generation == draftGeneration && !bodyChanged) _initialSmsBody.value = stored
                if (recipient.isBlank()) {
                    val address = if (temporary) savedState.get<String>("handoff_to").orEmpty() else
                        try { prefsRepo.getNewDraftRecipient() } catch (_: java.io.IOException) { "" }
                    val group = if (temporary) savedState.get<ArrayList<String>>("handoff_group").orEmpty()
                        else try { prefsRepo.getGroupDraftRecipients() } catch (_: java.io.IOException) { emptyList() }
                    if (generation == draftGeneration && !recipientChanged) {
                        _newDraftTo.value = address
                        _groupDraftRecipients.value = group
                    }
                }
            } else {
                savedState.remove<String>("handoff_to")
                savedState.remove<ArrayList<String>>("handoff_group")
                storeDraft(key, body)
            }
            if (recipient.isNotBlank() && generation == draftGeneration) loadConversation(recipient)
        }
    }

    fun editSmsDraft(body: String) {
        if (_draftRecipient.value == null) return
        bodyChanged = true
        _initialSmsBody.value = body
        val key = openDraftKey
        viewModelScope.launch { storeDraft(key, body) }
    }

    fun editNewDraftRecipient(address: String) {
        if (_draftRecipient.value != "") return
        recipientChanged = true
        _newDraftTo.value = address
        _groupDraftRecipients.value = emptyList()
        if (temporaryDraft) {
            savedState["handoff_to"] = address
            savedState.remove<ArrayList<String>>("handoff_group")
        }
        else viewModelScope.launch { storeNewDraftRecipient(address) }
    }

    fun editGroupDraftRecipients(addresses: List<String>) {
        if (_draftRecipient.value != "" || _sending.value) return
        recipientChanged = true
        _newDraftTo.value = addresses.singleOrNull().orEmpty()
        _groupDraftRecipients.value = addresses.takeIf { it.size > 1 }.orEmpty()
        if (temporaryDraft) saveHandoffRecipients(addresses)
        else viewModelScope.launch {
            try { prefsRepo.saveGroupDraftRecipients(addresses) }
            catch (_: java.io.IOException) { _snackbarMessages.emit("Could not save the group recipients.") }
        }
    }

    private fun saveHandoffRecipients(addresses: List<String>) {
        savedState["handoff_to"] = addresses.singleOrNull().orEmpty()
        savedState["handoff_group"] = ArrayList(addresses.takeIf { it.size > 1 }.orEmpty())
    }

    private suspend fun storeNewDraftRecipient(address: String) {
        try { prefsRepo.saveNewDraftRecipient(address) }
        catch (_: java.io.IOException) { _snackbarMessages.emit("Could not save the draft recipient.") }
    }

    fun setHome(page: com.example.data.local.HomePage) {
        viewModelScope.launch { prefsRepo.setHome(page) }
    }

    fun setHomeCategory(id: String) {
        viewModelScope.launch { prefsRepo.setHomeCategory(id) }
    }

    fun rememberLastTab(tab: String) {
        viewModelScope.launch { prefsRepo.rememberLastTab(tab) }
    }

    fun setInboxSwipe(left: Boolean, action: com.example.data.local.InboxSwipe) {
        viewModelScope.launch { prefsRepo.setInboxSwipe(left, action) }
    }

    private suspend fun loadOutgoing(ids: Set<Long>? = null) {
        try {
            val messages = smsSyncRepository.loadConversation(null, onlyIds = ids)
            _outgoing.value = if (ids == null) messages else
                (_outgoing.value.filterNot { it.id in ids } + messages)
                    .sortedWith(compareByDescending<DeviceSmsMessage> { it.dateMillis }.thenByDescending { it.id })
            val hidden = smsDao.observePendingSms().first().mapTo(mutableSetOf()) { it.externalSmsId }
            _latestOutgoing.value = withContext(Dispatchers.Default) {
                _outgoing.value.filterNot { it.id in hidden }.distinctBy { DeviceSms.numberKey(it.address) }
            }
            _outgoingLoaded.value = true
        } catch (_: SecurityException) {
            _smsPermissionVersion.value += 1
        }
    }

    fun closeSmsDraft() {
        draftGeneration++
        if (temporaryDraft) viewModelScope.launch { storeDraft("handoff", "") }
        temporaryDraft = false
        savedState.remove<String>("draft_recipient")
        savedState.remove<Boolean>("temporary_draft")
        savedState.remove<String>("handoff_to")
        savedState.remove<ArrayList<String>>("handoff_group")
        savedState.remove<Boolean>("spam_history")
        _spamHistoryOnly.value = false
        _draftRecipient.value = null
        _conversationLoading.value = false
        _conversation.value = emptyList()
    }

    private fun otherChatNumbers(address: String): List<String> {
        if (_spamHistoryOnly.value) return emptyList()
        val number = DeviceSms.numberKey(address)
        return deviceContacts.value.filter { item -> item.phones.any { DeviceSms.numberKey(it) == number } }
            .maxWithOrNull(compareBy<DeviceContact> { it.isStarred }.thenBy { it.photoUri != null })?.phones.orEmpty()
    }

    private suspend fun loadConversation(address: String) {
        if (moved.contains(address)) return
        val generation = draftGeneration
        fun isCurrent() = generation == draftGeneration && _draftRecipient.value == address

        conversationLoad.withLock {
            if (!isCurrent()) return@withLock
            try {
                val fresh = loadedConversationGeneration != generation
                if (fresh) conversationFullHistory = false
                val alternate = otherChatNumbers(address)
                val full = conversationFullHistory || _spamHistoryOnly.value
                val limit = if (full) Int.MAX_VALUE else if (fresh) CHAT_PAGE_SIZE else maxOf(CHAT_PAGE_SIZE, _conversation.value.size)
                val anchor = if (fresh && !full) {
                    val hidden = pendingDeletes.value.mapTo(hashSetOf()) { it.externalSmsId } + confirmedSpamIds.value
                    smsSyncRepository.firstUnread(address, alternate, hidden) ?: readingPosition(address)?.messageId
                } else null
                val messages = smsSyncRepository.loadConversation(address, alternate, limit, throughMessage = anchor)
                if (!isCurrent()) return@withLock
                loadedConversationGeneration = generation
                _conversationHasOlder.value = !full && messages.size >= limit
                _conversation.value = messages
            } catch (_: SecurityException) {
                _smsPermissionVersion.value += 1
            } finally {
                if (isCurrent()) _conversationLoading.value = false
            }
        }
    }

    fun loadOlderConversationMessages() {
        val address = _draftRecipient.value?.takeIf(String::isNotBlank) ?: return
        val generation = draftGeneration
        if (!_conversationHasOlder.value || conversationLoad.isLocked) return
        viewModelScope.launch {
            conversationLoad.withLock {
                if (generation != draftGeneration || !_conversationHasOlder.value) return@withLock
                val oldest = _conversation.value.lastOrNull() ?: return@withLock
                try {
                    val older = smsSyncRepository.loadConversation(address, otherChatNumbers(address), CHAT_PAGE_SIZE, before = oldest)
                    if (generation != draftGeneration) return@withLock
                    _conversation.value = _conversation.value + older
                    _conversationHasOlder.value = older.size == CHAT_PAGE_SIZE
                } catch (_: SecurityException) {
                    _smsPermissionVersion.value += 1
                }
            }
        }
    }

    fun loadFullConversationForSearch() {
        val address = _draftRecipient.value?.takeIf(String::isNotBlank) ?: return
        if (!_conversationHasOlder.value) return
        conversationFullHistory = true
        viewModelScope.launch { loadConversation(address) }
    }

    fun markInboxSelectionRead(targets: List<com.example.data.sms.ReadTarget>) {
        if (targets.isEmpty()) return
        viewModelScope.launch {
            val app = getApplication<Application>()
            val result = withContext(Dispatchers.IO) {
                com.example.data.sms.ContactNotificationRead(app).markTargets(targets)
            }
            try {
                smsDao.reconcileSmsRead(result.readIds.toList(), emptyList())
            } finally {
                notificationHelper.cancelIncomingSms(result.readIds)
            }
            if (!result.complete) _snackbarMessages.emit("Some messages could not be marked read.")
        }
    }

    fun markVisibleSmsRead(ids: Set<Long>) {
        val generation = draftGeneration
        viewModelScope.launch {
            conversationLoad.withLock {
                if (generation != draftGeneration || _spamHistoryOnly.value) return@withLock
                val unread = _conversation.value.filter { it.id in ids && it.isIncoming && !it.isRead }
                val marked = mutableSetOf<Long>()
                try {
                    for (message in unread) {
                        if (generation != draftGeneration) break
                        if (smsSyncRepository.markDeviceSmsRead(message.id)) {
                            smsDao.markDeviceSmsRead(message.id)
                            notificationHelper.cancelIncomingSms(message.id)
                            marked.add(message.id)
                        }
                    }
                } catch (_: SecurityException) {
                    _smsPermissionVersion.value += 1
                }
                if (generation == draftGeneration && marked.isNotEmpty()) {
                    _conversation.update { rows ->
                        rows.map { if (it.id in marked) it.copy(isRead = true) else it }
                    }
                }
            }
        }
    }

    fun reactToSms(message: DeviceSmsMessage, reaction: SmsReaction, line: Int?) {
        val address = _draftRecipient.value ?: return
        val history = _conversation.value
        if (_sending.value || !message.isIncoming || message.body.isBlank() ||
            SmsReaction.parseQuoted(message.body) != null || !DeviceSms.canSendTo(message.address) || history.none { it.id == message.id } ||
            history.any { it.reactionTo == message.id && !it.isFailed }
        ) return

        _sending.value = true
        _sendError.value = null
        viewModelScope.launch {
            try {
                val content = reaction.toSms(message.body)
                DeviceSms.send(getApplication<Application>(), message.address, content, reactionTo = message.id,
                    subscriptionId = line ?: message.subscriptionId)
            } catch (_: RuntimeException) {
                _sendError.value = "Reaction could not be sent. Check your SIM or try again."
            } finally {
                try {
                    loadConversation(address)
                } finally {
                    _sending.value = false
                }
            }
        }
    }

    val categories = prefsRepo.categoriesFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private data class CategoryAssignments(
        val legacy: Map<String, String>,
        val oneTime: Map<String, com.example.domain.CategoryMove>,
        val rules: Map<String, String>,
        val future: Map<String, List<com.example.domain.FutureCategoryMove>>,
        val messages: Map<Long, com.example.domain.MessageCategoryOverride>
    )

    private val categoryAssignments = prefsRepo.organization.map {
        CategoryAssignments(it.categoryOverrides, it.categoryMoves, it.categorySenderRules, it.futureCategoryMoves, it.messageCategories)
    }.distinctUntilChanged()

    val fastInbox = combine(smsDao.observeInboxSenderSummaries(), _latestOutgoing, deviceContacts, movedKeys, smsDao.observePendingSms()) {
            incoming, outgoing, contacts, hidden, pending ->
        InboxSummary.build(incoming, outgoing, contacts, hidden, pending.mapTo(mutableSetOf()) { it.externalSmsId })
    }.combine(prefsRepo.organization) { rows, organization ->
        rows.filterNot { it.key in organization.archived }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var lastCompletedIndex: ConversationIndex? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    val conversationIndex = combine(visibleMessages, outgoing, deviceContacts, categories, smsDao.observePendingSms()) {
            incoming, sent, contacts, filters, pending ->
        val hidden = pending.map { it.externalSmsId }.toSet()
        ConversationInputs(incoming, if (hidden.isEmpty()) sent else sent.filterNot { it.id in hidden }, contacts, filters)
    }.combine(categoryAssignments) { inputs, assignments -> inputs to assignments }
        .combine(incomingSubscriptionIds) { (inputs, assignments), subscriptions ->
            Triple(inputs, assignments, subscriptions)
        }
        .combine(_outgoingLoaded) { inputs, loaded -> inputs.takeIf { loaded } }
        .distinctUntilChanged()
        .mapLatest { snapshot ->
            val (inputs, assignments, subscriptions) = snapshot ?: return@mapLatest null
            val (incoming, sent, contacts, filters) = inputs
            val trace = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q
            val cookie = System.identityHashCode(inputs)
            if (trace) android.os.Trace.beginAsyncSection("QuietBox Inbox index", cookie)
            try {
                ConversationIndex.build(
                    incoming, sent, contacts, filters, assignments.legacy, assignments.oneTime,
                    assignments.rules, incomingSubscriptionIds = subscriptions, futureMoves = assignments.future,
                    messageCategories = assignments.messages, previous = lastCompletedIndex
                ).also { lastCompletedIndex = it }
            } finally {
                if (trace) android.os.Trace.endAsyncSection("QuietBox Inbox index", cookie)
            }
        }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    private data class ConversationInputs(
        val incoming: List<InboxMessageEntity>,
        val outgoing: List<DeviceSmsMessage>,
        val contacts: List<DeviceContact>,
        val categories: List<SmsCategory>
    )

    val scheduled = combine(SmsSchedule.observe(application), movedKeys) { items, keys ->
        items.filterNot { DeviceSms.numberKey(it.recipient) in keys }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setThemeMode(mode: ThemeMode) { viewModelScope.launch { prefsRepo.setThemeMode(mode) } }
    fun setAccent(accent: Accent) { viewModelScope.launch { prefsRepo.setAccent(accent) } }
    fun setAppFont(font: AppFont) { viewModelScope.launch { prefsRepo.setFont(font) } }
    fun saveCategory(category: SmsCategory) { viewModelScope.launch { prefsRepo.saveCategory(category) } }
    suspend fun explainMessageClassification(message: DeviceSmsMessage): com.example.ui.components.SmsClassificationExplanation? =
        withContext(Dispatchers.IO) {
            if (!message.isIncoming) return@withContext null
            val row = repository.findIndexedSms(message.id)?.takeIf {
                it.senderHandle == message.address && it.receivedAtMillis == message.dateMillis
            }
            val categories = prefsRepo.categoriesFlow.first()
            val assignment = prefsRepo.organization.first().messageCategories[message.id]?.takeIf {
                it.matches(message.address, message.dateMillis)
            }?.let { override -> categories.firstOrNull { it.id == override.category }?.name }
            val senderKey = com.example.domain.normalizedSmsSender(message.address)
            val identities = categories.filter { com.example.domain.SmsCategoryMatcher(it).matchesSender(senderKey) }
                .map { it.name }
            com.example.ui.components.SmsClassificationExplanation(
                reason = row?.filterReason,
                rule = row?.matchedRuleName,
                senderCategories = identities,
                manualCategory = assignment,
                intent = com.example.domain.LocalMessageIntent.detect(message.body),
                installedCatalogVersion = prefsRepo.filterCatalog.first()?.version
            )
        }

    fun assignMessageCategory(message: DeviceSmsMessage, category: String?) {
        viewModelScope.launch {
            val current = _conversation.value.firstOrNull {
                it.id == message.id && it.address == message.address && it.dateMillis == message.dateMillis
            } ?: return@launch
            if (category != null && prefsRepo.categoriesFlow.first().none { it.id == category }) return@launch
            if (!DeviceSms.canRead(getApplication<Application>())) return@launch
            prefsRepo.assignMessageCategory(current, category)
        }
    }

    fun removeCategory(id: String) { viewModelScope.launch { prefsRepo.removeCategory(id) } }
    fun restoreCategories() { viewModelScope.launch { prefsRepo.restoreCategories() } }

    fun scheduleSms(recipient: String, body: String, time: Long, line: Int?, onScheduled: (String) -> Unit) {
        if (_sending.value) return
        val submittedGeneration = draftGeneration
        _sending.value = true
        _sendError.value = null
        viewModelScope.launch {
            try {
                val scheduledId = withContext(Dispatchers.IO) {
                    val app = getApplication<Application>()
                    val selected = line ?: DeviceSms.preferredSubscription(app, recipient)
                        ?: android.telephony.SubscriptionManager.getDefaultSmsSubscriptionId().takeIf { it >= 0 }
                    if (selected != null) check(DeviceSms.activeLines(app).any { it.id == selected }) {
                        "Choose an available SIM before scheduling."
                    }
                    SmsSchedule.schedule(app, recipient.trim(), body, time, selected)
                }
                if (submittedGeneration == draftGeneration) {
                    finishCompose(recipient, body)
                    onScheduled(scheduledId)
                    loadConversation(recipient.trim())
                }
            } catch (error: RuntimeException) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                _sendError.value = error.message ?: "Could not schedule this SMS."
            } finally {
                _sending.value = false
            }
        }
    }

    private suspend fun finishCompose(recipient: String, submitted: String) {
        val key = openDraftKey
        if (_initialSmsBody.value == submitted) {
            _initialSmsBody.value = ""
            storeDraft(key, "")
        }
        if (_draftRecipient.value == "") {
            _newDraftTo.value = ""
            if (temporaryDraft) {
                savedState.remove<String>("handoff_to")
                savedState.remove<ArrayList<String>>("handoff_group")
            } else {
                storeNewDraftRecipient("")
                openDraftKey = draftKey(recipient)
                val remaining = _initialSmsBody.value
                if (remaining.isNotBlank()) storeDraft(openDraftKey, remaining)
            }
            savedState["draft_recipient"] = recipient.trim()
            _draftRecipient.value = recipient.trim()
        }
    }

    private suspend fun storeDraft(key: String, body: String) {
        try { prefsRepo.saveDraft(key, body) }
        catch (_: java.io.IOException) { _snackbarMessages.emit("Could not save the draft on this phone.") }
    }

    fun editScheduledSms(item: com.example.data.sms.ScheduledSms, body: String, time: Long, reviewLine: Int?) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                SmsSchedule.edit(getApplication<Application>(), item, body, time, reviewLine)
            } catch (error: RuntimeException) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                _snackbarMessages.emit(error.message ?: "Could not edit scheduled SMS.")
            }
        }
    }

    fun sendScheduledSmsNow(item: com.example.data.sms.ScheduledSms) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (!SmsSchedule.sendNow(getApplication<Application>(), item.id, item.sendAt, item.revision)) {
                    _snackbarMessages.emit("The scheduled SMS has changed. Open it again.")
                }
            } catch (error: RuntimeException) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                _snackbarMessages.emit(error.message ?: "Could not send scheduled SMS.")
            }
        }
    }

    fun cancelScheduledSms(item: com.example.data.sms.ScheduledSms) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (!SmsSchedule.cancel(getApplication<Application>(), item.id, item.sendAt, revision = item.revision)) {
                    _snackbarMessages.emit("The scheduled SMS has changed. Open it again.")
                }
            } catch (_: IllegalStateException) {
                _snackbarMessages.emit("Could not remove the scheduled SMS.")
            }
        }
    }

    private val groupsStore = com.example.data.sms.LocalSmsGroups(application)
    private val _groupTimeline = MutableStateFlow<List<com.example.data.sms.LocalGroupSms>>(emptyList())
    val groupTimeline = combine(_groupTimeline, movedKeys) { timeline, keys ->
        timeline.filterNot { group -> group.recipients.any { DeviceSms.numberKey(it.address) in keys } }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun refreshGroups() {
        viewModelScope.launch {
            try {
                _groupTimeline.value = groupsStore.read()
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                _snackbarMessages.emit("Could not load local SMS groups.")
            }
        }
    }

    fun sendGroup(recipients: List<String>, body: String, line: Int?, keepThread: Boolean, onQueued: (Set<String>) -> Unit) {
        if (_sending.value || body.isBlank()) return
        val targets = recipients.map(String::trim).distinctBy(DeviceSms::numberKey)
        if (targets.size < 2 || targets.any { !DeviceSms.canSendTo(it) }) return
        _sending.value = true
        _sendError.value = null
        val generation = draftGeneration
        viewModelScope.launch {
            try {
                val app = getApplication<Application>()
                val remaining = targets.toMutableList()
                val temporary = temporaryDraft
                suspend fun checkpoint() {
                    if (generation != draftGeneration) return
                    if (temporary) saveHandoffRecipients(remaining)
                    else prefsRepo.saveGroupDraftRecipients(remaining)
                    _newDraftTo.value = remaining.singleOrNull().orEmpty()
                    _groupDraftRecipients.value = remaining.toList().takeIf { it.size > 1 }.orEmpty()
                }
                var unconfirmed = 0
                val results = targets.map { address ->
                    remaining.remove(address)
                    // Save the pending destinations first to avoid retrying an uncertain submission after restart.
                    checkpoint()
                    val id = try {
                        DeviceSms.send(app, address, body, subscriptionId = line)
                    } catch (error: SmsHandoffUnconfirmed) {
                        unconfirmed++
                        error.smsId
                    } catch (error: RuntimeException) {
                        if (error is kotlinx.coroutines.CancellationException) throw error
                        remaining.add(address)
                        null
                    }
                    com.example.data.sms.GroupSmsTarget(address, id)
                }
                checkpoint()
                val attempted = results.filter { it.smsId != null }.mapTo(mutableSetOf()) { DeviceSms.numberKey(it.address) }
                if (generation == draftGeneration && attempted.isNotEmpty()) {
                    if (attempted.size == targets.size && body == _initialSmsBody.value) {
                        _initialSmsBody.value = ""
                        storeDraft(openDraftKey, "")
                    }
                    onQueued(attempted)
                }
                if (unconfirmed > 0) {
                    _sendError.value = app.resources.getQuantityString(
                        R.plurals.audit_group_send_unconfirmed, unconfirmed, unconfirmed
                    )
                } else if (attempted.size != targets.size) {
                    _sendError.value = "${attempted.size} of ${targets.size} SMS queued. Review unsuccessful recipients before retrying."
                }
                if (keepThread) {
                    _groupTimeline.value = groupsStore.append(com.example.data.sms.LocalGroupSms(results, System.currentTimeMillis()))
                }
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                _snackbarMessages.emit(error.message ?: "Could not complete group send.")
            } finally {
                _sending.value = false
            }
        }
    }

    fun sendSms(recipient: String, body: String, line: Int?, onQueued: (Long) -> Unit) {
        if (_sending.value) return
        val submittedGeneration = draftGeneration
        _sending.value = true
        _sendError.value = null
        viewModelScope.launch {
            try {
                val queuedId = DeviceSms.send(getApplication<Application>(), recipient.trim(), body, subscriptionId = line)
                if (submittedGeneration == draftGeneration) {
                    finishCompose(recipient, body)
                    onQueued(queuedId)
                    loadConversation(recipient.trim())
                }
            } catch (error: SmsHandoffUnconfirmed) {
                if (submittedGeneration == draftGeneration) {
                    finishCompose(recipient, body)
                    onQueued(error.smsId)
                    loadConversation(recipient.trim())
                    _sendError.value = getApplication<Application>().getString(R.string.audit_send_unconfirmed)
                }
            } catch (error: IllegalArgumentException) {
                _sendError.value = error.message
            } catch (error: RuntimeException) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                _sendError.value = "SMS could not be queued. Check the default SMS app and SIM."
            } finally {
                _sending.value = false
            }
        }
    }

    val organization = prefsRepo.organization.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), com.example.domain.ConversationOrganization()
    )

    fun toggleConversation(address: String, flag: com.example.domain.ConversationFlag) {
        viewModelScope.launch { prefsRepo.toggleConversation(DeviceSms.numberKey(address), flag) }
    }

    fun toggleStar(id: Long) {
        viewModelScope.launch { prefsRepo.toggleStar(id) }
    }

    fun markConversationUnread(address: String) {
        viewModelScope.launch {
            try {
                val hidden = pendingDeletes.value.map { it.externalSmsId }.toSet() + confirmedSpamIds.value
                val newest = smsSyncRepository.loadConversation(address).firstOrNull {
                    it.isIncoming && it.id !in hidden
                } ?: return@launch
                if (newest.isRead && smsSyncRepository.markDeviceSmsRead(newest.id, read = false)) {
                    smsDao.markDeviceSmsUnread(newest.id)
                }
            } catch (_: SecurityException) {
                _snackbarMessages.emit("Set QuietBox as your default SMS app first.")
            }
        }
    }

    val inboxDrafts = combine(prefsRepo.inboxDrafts, movedKeys) { drafts, keys ->
        drafts.filterKeys { DeviceSms.numberKey(it) !in keys }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun setChipPalette(value: com.example.data.local.ChipPalette) {
        viewModelScope.launch { prefsRepo.setChipPalette(value) }
    }

    fun setSearchMatch(value: com.example.domain.SearchMatch) {
        viewModelScope.launch { prefsRepo.setSearchMatch(value) }
    }

    fun setSimPreference(address: String, preference: com.example.domain.SimPreference) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            try {
                val keys = com.example.data.sms.ContactNotificationRead(app).resolveKeys(address)
                if (keys.isNotEmpty()) prefsRepo.setSimPreference(keys, preference)
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                _snackbarMessages.emit("Could not save SIM preference.")
            }
        }
    }

    fun setConversationMute(address: String, hours: Int?) {
        viewModelScope.launch { prefsRepo.setConversationMute(DeviceSms.numberKey(address), hours) }
    }

    fun moveConversations(addresses: List<String>, category: String?, asRule: Boolean) =
        moveConversations(addresses, category, if (asRule) com.example.domain.CategoryScope.ALL else com.example.domain.CategoryScope.EXISTING)

    fun moveConversations(addresses: List<String>, category: String?, scope: com.example.domain.CategoryScope) {
        viewModelScope.launch {
            val keys = addresses.map(DeviceSms::numberKey).filter(String::isNotBlank).toSet()
            prefsRepo.moveConversations(keys, category, scope, System.currentTimeMillis())
        }
    }

    fun markConversationRead(address: String) {
        viewModelScope.launch {
            try {
                smsSyncRepository.loadConversation(address).filter { it.isIncoming && !it.isRead && it.id !in confirmedSpamIds.value }.forEach { message ->
                    if (smsSyncRepository.markDeviceSmsRead(message.id)) {
                        smsDao.markDeviceSmsRead(message.id)
                        notificationHelper.cancelIncomingSms(message.id)
                    }
                }
            } catch (_: SecurityException) {
                _snackbarMessages.emit("Set QuietBox as your default SMS app first.")
            }
        }
    }

    fun deleteConversations(addresses: List<String>, all: Boolean) {
        viewModelScope.launch {
            try {
                val hidden = pendingDeletes.value.map { it.externalSmsId }.toSet() + confirmedSpamIds.value
                val messages = addresses.flatMap { address ->
                    val thread = smsSyncRepository.loadConversation(address).filterNot { it.id in hidden }
                    if (all) thread else thread.take(1)
                }
                stageTrash(messages.distinctBy { it.id })
            } catch (_: SecurityException) {
                _snackbarMessages.emit("Set QuietBox as your default SMS app first.")
            }
        }
    }

    fun restoreSpamMessage(id: Long) {
        viewModelScope.launch {
            val restored = try {
                com.example.data.sms.SpamCandidateWorkflow.restoreMessage(getApplication<Application>(), id)
            } catch (_: SecurityException) { false }
            _snackbarMessages.emit(if (restored) "Message restored to Inbox." else "Could not restore this message.")
        }
    }

    fun stageDeviceDelete(message: DeviceSmsMessage) {
        viewModelScope.launch { stageTrash(listOf(message)) }
    }

    fun stageDeviceDeletes(messages: List<DeviceSmsMessage>) {
        val current = _conversation.value.associateBy { it.id }
        val verified = messages.distinctBy { it.id }.filter { message ->
            current[message.id]?.let { it.address == message.address && it.dateMillis == message.dateMillis } == true
        }
        viewModelScope.launch { stageTrash(verified) }
    }

    private suspend fun stageTrash(messages: List<DeviceSmsMessage>) {
        val app = getApplication<Application>()
        if (messages.isEmpty() || !DeviceSms.isDefault(app)) return
        val batch = UUID.randomUUID().toString()
        val deadline = System.currentTimeMillis() + PendingSmsDeletes.WINDOW_MILLIS
        val rows = messages.map { PendingSmsDeletion(it.id, batch, it.address, it.dateMillis, deadline) }
        if (smsDao.insertPendingSms(rows).none { it != -1L }) return
        try {
            PendingSmsDeletes.schedule(app, batch, deadline)
            _deleteNotice.value = batch
        } catch (error: RuntimeException) {
            smsDao.clearPendingSms(batch)
            if (error is kotlinx.coroutines.CancellationException) throw error
            _snackbarMessages.emit("Could not schedule deletion.")
        }
    }

    suspend fun trashOldCodes(selected: Set<Long>): Int {
        val rows = oldCodes().filter { it.id in selected }
        if (rows.isEmpty()) return 0
        val app = getApplication<Application>()
        check(DeviceSms.isDefault(app)) { "Set QuietBox as your default SMS app first." }
        val batch = UUID.randomUUID().toString()
        val deadline = System.currentTimeMillis() + PendingSmsDeletes.WINDOW_MILLIS
        val deletions = rows.mapNotNull { sms ->
            sms.externalSmsId?.let { PendingSmsDeletion(it, batch, sms.senderHandle, sms.receivedAtMillis, deadline) }
        }
        val count = smsDao.insertPendingSms(deletions).count { it != -1L }
        try {
            if (count > 0) PendingSmsDeletes.schedule(app, batch, deadline)
        } catch (error: RuntimeException) {
            smsDao.clearPendingSms(batch)
            throw error
        }
        return count
    }

    suspend fun oldCodes() = withContext(Dispatchers.Default) {
        val cutoff = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1_000
        val keep = prefsRepo.organization.first().starred
        visibleMessages.first().filter {
            it.isRead && it.receivedAtMillis < cutoff && it.externalSmsId?.let { id -> id !in keep } == true &&
                com.example.domain.VerificationCode.find(it.body) != null
        }
    }

    val installedCatalog = prefsRepo.filterCatalog.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun setInboxDensity(value: com.example.data.local.InboxDensity) {
        viewModelScope.launch { prefsRepo.setInboxDensity(value) }
    }

    fun setInboxSort(value: com.example.data.local.InboxSort) {
        viewModelScope.launch { prefsRepo.setInboxSort(value) }
    }

    fun readingPosition(address: String): com.example.ui.components.ChatReadingPosition? {
        val positions = savedState.get<android.os.Bundle>("chat_reading_positions") ?: return null
        val raw = positions.getLongArray(DeviceSms.numberKey(address)) ?: return null
        return raw.takeIf { it.size == 2 }?.let {
            com.example.ui.components.ChatReadingPosition(it[0], it[1].toInt().coerceAtLeast(0))
        }
    }

    fun saveReadingPosition(address: String, value: com.example.ui.components.ChatReadingPosition) {
        val key = DeviceSms.numberKey(address)
        if (key.isBlank()) return
        val positions = android.os.Bundle(savedState.get<android.os.Bundle>("chat_reading_positions") ?: android.os.Bundle())
        if (!positions.containsKey(key) && positions.size() >= 100) positions.keySet().firstOrNull()?.let { positions.remove(it) }
        positions.putLongArray(key, longArrayOf(value.messageId, value.offset.toLong()))
        savedState["chat_reading_positions"] = positions
    }

    fun setChatOptions(options: com.example.domain.ChatOptions) {
        viewModelScope.launch { prefsRepo.setChatOptions(options) }
    }

    fun retrySms(message: DeviceSmsMessage, line: Int?) {
        val address = _draftRecipient.value ?: return
        val current = _conversation.value.firstOrNull { it.id == message.id } ?: return
        if (_sending.value || current != message || (!current.isFailed && !current.isSendUnknown())) return
        _sending.value = true
        _sendError.value = null
        viewModelScope.launch {
            val app = getApplication<Application>()
            try {
                DeviceSms.send(app, message.address, message.body, message.reactionTo,
                    subscriptionId = line ?: checkNotNull(message.subscriptionId) { "Choose an active SIM to retry this SMS." })
            } catch (error: RuntimeException) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                _sendError.value = "Retry failed. Check the conversation before sending again."
            } finally {
                try { loadConversation(address) } finally { _sending.value = false }
            }
        }
    }

    fun markSmsRead(id: Long?) {
        if (id == null) return
        viewModelScope.launch {
            try {
                if (smsSyncRepository.markDeviceSmsRead(id)) smsDao.markDeviceSmsRead(id)
            } catch (_: SecurityException) {
                _smsPermissionVersion.value += 1
            }
        }
    }

    fun selectBucket(bucket: InboxBucket) {
        _filterState.update { it.copy(selectedBucket = bucket) }
    }

    fun setCleanupSearch(target: CleanupSearch) {
        _filterState.update { it.copy(searchTarget = target) }
    }

    fun updateSearchQuery(query: String) {
        _filterState.update { it.copy(searchQuery = query) }
    }

    fun blockSenderFromMessage(message: InboxMessageEntity) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val outcome = if (repository.blockSenderAndMarkBlocked(message)) R.string.qb_exact_sender_blocked
                else R.string.qb_exact_sender_block_unavailable
            _snackbarMessages.emit(app.getString(outcome))
        }
    }

    fun archiveMessage(message: InboxMessageEntity) {
        viewModelScope.launch {
            repository.setArchived(message.id, true)
            _snackbarMessages.emit("Archived message from ${message.sender}")
        }
    }

    fun showAllSms() {
        _filterState.update { it.copy(selectedBucket = null) }
    }

    fun deleteMessages(ids: List<Long>) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            if (!DeviceSms.isDefault(app)) {
                _snackbarMessages.emit("Set QuietBox as your default SMS app first.")
                return@launch
            }
            val batch = UUID.randomUUID().toString()
            val deadline = System.currentTimeMillis() + PendingSmsDeletes.WINDOW_MILLIS
            val pending = repository.indexedSms(ids.distinct()).mapNotNull { sms ->
                sms.externalSmsId?.let { PendingSmsDeletion(it, batch, sms.senderHandle, sms.receivedAtMillis, deadline) }
            }
            if (pending.isEmpty()) return@launch
            try {
                if (smsDao.insertPendingSms(pending).any { it != -1L }) {
                    PendingSmsDeletes.schedule(app, batch, deadline)
                    _deleteNotice.value = batch
                }
            } catch (error: RuntimeException) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                smsDao.clearPendingSms(batch)
                _snackbarMessages.emit("Could not schedule deletion. Your messages were kept.")
            }
        }
    }

    fun dismissDeleteNotice(batch: String) {
        _deleteNotice.compareAndSet(batch, null)
    }

    fun undoDelete(batch: String) {
        viewModelScope.launch {
            val restored = smsDao.undoPendingSms(batch, System.currentTimeMillis())
            dismissDeleteNotice(batch)
            _snackbarMessages.emit(if (restored > 0) "Restored $restored SMS" else "Undo time has expired.")
        }
    }

    fun categorizeMessages(ids: List<Long>, priority: MessagePriority) {
        viewModelScope.launch {
            val moved = repository.categorizeSmsMessages(ids, priority)
            if (priority == MessagePriority.SPAM || priority == MessagePriority.NORMAL) {
                withContext(Dispatchers.IO) { repository.recordSpamFeedback(ids, priority == MessagePriority.SPAM) }
            }
            _snackbarMessages.emit("Moved $moved SMS to ${priority.label}")
        }
    }

    fun reviewSpam() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.reviewExistingSms() }
            selectBucket(InboxBucket.SPAM)
        }
    }

    fun setSwipeDelete(direction: SwipeDelete) {
        viewModelScope.launch { prefsRepo.setSwipeDelete(direction) }
    }

    fun setPersianSpamEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setPersianSpamEnabled(enabled) }
    }

    val ruleChanges = smsDao.observeRuleChanges()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun rollbackRule(change: com.example.data.local.FilterRuleChange) {
        viewModelScope.launch {
            val applied = smsDao.rollbackRuleChange(change)
            _snackbarMessages.emit(if (applied) "Rule restored." else "This rule has changed since that entry.")
        }
    }

    suspend fun simulateRule(rule: FilterRuleEntity): com.example.domain.RuleSimulation =
        withContext(Dispatchers.Default) {
            com.example.domain.RuleSimulator.simulate(rule, visibleMessages.first(), filterRules.value)
        }

    fun saveRule(
        name: String,
        target: RuleTarget,
        pattern: String,
        isRegex: Boolean,
        platformScope: MessagePlatform?,
        action: RuleAction
    ) {
        viewModelScope.launch {
            if (isRegex && !com.example.domain.FilterEngine.supportsRuleRegex(pattern)) {
                _snackbarMessages.emit("Unsupported regular expression. Edit the rule or use plain text.")
                return@launch
            }
            repository.saveRule(
                FilterRuleEntity(
                    name = name.trim(),
                    target = target.name,
                    pattern = pattern.trim(),
                    isRegex = isRegex,
                    platformScope = platformScope?.name,
                    action = action.name,
                    isEnabled = true
                )
            )
            _snackbarMessages.emit("Saved rule \"$name\"")
        }
    }

    fun addBlocklistEntry(
        target: RuleTarget,
        pattern: String,
        label: String,
        isRegex: Boolean,
        platformScope: MessagePlatform?,
        action: RuleAction
    ) {
        val cleanedPattern = pattern.trim()
        if (cleanedPattern.isEmpty()) return
        val resolvedName = label.trim().ifEmpty {
            when (target) {
                RuleTarget.KEYWORD, RuleTarget.KEYWORDS_ALL -> "Block keyword: ${cleanedPattern.take(24)}"
                RuleTarget.SENDER, RuleTarget.EXACT_SENDER -> "Block sender: ${cleanedPattern.take(24)}"
                RuleTarget.PLATFORM -> "Block ${platformScope?.shortLabel ?: cleanedPattern}"
            }
        }
        saveRule(
            name = resolvedName,
            target = target,
            pattern = cleanedPattern,
            isRegex = isRegex,
            platformScope = platformScope,
            action = action
        )
    }

    fun bulkSetRulesEnabled(ruleIds: Set<Long>, enabled: Boolean) {
        viewModelScope.launch {
            ruleIds.forEach { repository.setRuleEnabled(it, enabled) }
            _snackbarMessages.emit(
                if (enabled) "Enabled ${ruleIds.size} blocklist rule(s)"
                else "Paused ${ruleIds.size} blocklist rule(s)"
            )
        }
    }

    fun bulkDeleteRules(ruleIds: Set<Long>) {
        viewModelScope.launch {
            ruleIds.forEach { repository.deleteRule(it) }
            _snackbarMessages.emit("Removed ${ruleIds.size} blocklist rule(s)")
        }
    }

    fun toggleRuleEnabled(rule: FilterRuleEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.setRuleEnabled(rule.id, enabled)
        }
    }

    fun deleteRule(rule: FilterRuleEntity) {
        viewModelScope.launch {
            repository.deleteRule(rule.id)
            _snackbarMessages.emit("Removed rule \"${rule.name}\"")
        }
    }

    fun buildBlocklistJsonExport(): String {
        val blockRules = filterRules.value
            .filter {
                val action = RuleAction.fromNameOrDefault(it.action)
                action == RuleAction.BLOCK_DROP || action == RuleAction.MARK_SPAM
            }
            .map { r ->
                BlocklistExportItem(
                    id = r.id,
                    name = r.name,
                    target = r.target,
                    pattern = r.pattern,
                    isRegex = r.isRegex,
                    platformScope = r.platformScope,
                    action = r.action,
                    isEnabled = r.isEnabled,
                    hitCount = r.hitCount
                )
            }
        return QuietBoxJsonExporter.exportBlocklist(blockRules)
    }

    // Contacts Cleaner & Manager actions
    private val _contactLinkPending = MutableStateFlow(false)
    val contactLinkPending = _contactLinkPending.asStateFlow()
    private val _contactLinkUndoCount = MutableStateFlow(0)
    val contactLinkUndoCount = _contactLinkUndoCount.asStateFlow()
    private var contactLinkUndo = emptyList<com.example.data.contacts.ContactLinkChange>()
    private var contactLinkExpiry = 0L

    fun linkContacts(pairs: List<Pair<DeviceContact, DeviceContact>>) {
        if (_contactLinkPending.value || _contactLinkUndoCount.value != 0) return
        _contactLinkPending.value = true
        viewModelScope.launch {
            try {
                val changes = contactRepository.linkContacts(pairs)
                contactLinkUndo = changes
                contactLinkExpiry = android.os.SystemClock.elapsedRealtime() + 5_000L
                _contactLinkUndoCount.value = changes.size
                refreshContacts()
                launch {
                    delay(5_000L)
                    if (contactLinkUndo === changes) clearContactLinkUndo()
                }
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                _snackbarMessages.emit("Could not link contacts. Refresh the suggestions and try again.")
            } finally {
                _contactLinkPending.value = false
            }
        }
    }

    fun undoContactLinks() {
        if (_contactLinkPending.value || contactLinkUndo.isEmpty()) return
        if (android.os.SystemClock.elapsedRealtime() >= contactLinkExpiry) {
            clearContactLinkUndo()
            return
        }
        val changes = contactLinkUndo
        _contactLinkPending.value = true
        viewModelScope.launch {
            try {
                contactRepository.undoContactLinks(changes)
                clearContactLinkUndo()
                refreshContacts()
                _snackbarMessages.emit("Contact links undone.")
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                clearContactLinkUndo()
                _snackbarMessages.emit("Could not undo contact links. The contact records may have changed.")
            } finally {
                _contactLinkPending.value = false
            }
        }
    }

    private fun clearContactLinkUndo() {
        contactLinkUndo = emptyList()
        _contactLinkUndoCount.value = 0
    }

    val contactsAccess = _contactsPermissionVersion.map { contactRepository.hasReadContactsPermission() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, contactRepository.hasReadContactsPermission())

    fun onContactsPermissionUpdated() {
        _contactsPermissionVersion.value += 1
        val granted = contactRepository.hasReadContactsPermission()
        if (!granted) _allContacts.value = emptyList()
        else refreshContacts()
    }

    fun refreshContacts() {
        if (_contactsLoading.value || !contactRepository.hasReadContactsPermission()) return
        viewModelScope.launch {
            _contactsLoading.value = true
            _contactsPermissionVersion.value += 1
            try {
                _allContacts.value = contactRepository.loadAllContacts()
                _draftRecipient.value?.takeIf(String::isNotBlank)?.let { loadConversation(it) }
            } catch (_: SecurityException) {
                _allContacts.value = emptyList()
            } finally {
                _contactsLoading.value = false
            }
        }
    }

    fun selectContactIssueFilter(filter: ContactIssueFilter) {
        _contactIssueFilter.value = filter
    }

    fun selectContactSource(sourceKey: String?) {
        _contactSourceKey.value = sourceKey
        _contactSourceCategory.value = null
    }

    fun updateContactSearch(query: String) {
        _contactSearchQuery.value = query
    }

    fun toggleContactSelection(contactId: Long) {
        val current = _selectedContactIds.value
        _selectedContactIds.value = if (contactId in current) current - contactId else current + contactId
    }

    fun selectAllVisibleContacts() {
        val visibleIds = contactsUiState.value.visibleContacts.map { it.id }.toSet()
        _selectedContactIds.value = visibleIds
    }

    fun selectContactsBySourceAndIssue(sourceKey: String, issueFilter: ContactIssueFilter) {
        _contactSourceKey.value = sourceKey
        _contactIssueFilter.value = issueFilter
        val matching = _allContacts.value.filter { c ->
            val sourceMatch = "${c.sourceCategory.name}|${c.sourceAccountName}" == sourceKey
            val issueMatch = when (issueFilter) {
                ContactIssueFilter.ALL -> true
                ContactIssueFilter.NO_PHONE -> !c.hasPhone
                ContactIssueFilter.NO_EMAIL -> !c.hasEmail
                ContactIssueFilter.INCOMPLETE -> c.isIncomplete
                ContactIssueFilter.DUPLICATES -> c.isDuplicate
            }
            sourceMatch && issueMatch
        }.map { it.id }.toSet()
        _selectedContactIds.value = matching
        viewModelScope.launch {
            _snackbarMessages.emit("Selected ${matching.size} contact(s) for bulk decision")
        }
    }

    fun clearContactSelection() {
        _selectedContactIds.value = emptySet()
    }

    fun updateSingleContact(
        contact: DeviceContact,
        newName: String,
        newPhone: String,
        newEmail: String,
        newOrganization: String
    ) {
        viewModelScope.launch {
            val result = contactRepository.updateSingleContact(
                contact = contact,
                newName = newName,
                newPhone = newPhone,
                newEmail = newEmail,
                newOrganization = newOrganization
            )
            result.onSuccess {
                _snackbarMessages.emit("Updated \"${newName.ifBlank { contact.displayName }}\"")
                refreshContacts()
            }.onFailure { err ->
                _snackbarMessages.emit("Could not update contact: ${err.message}")
            }
        }
    }

    fun bulkEditSelectedContacts(
        phonePrefixToAdd: String,
        organizationToSet: String,
        fallbackEmailDomain: String
    ) {
        val selected = contactsUiState.value.allContacts.filter {
            it.id in contactsUiState.value.selectedContactIds
        }
        if (selected.isEmpty()) return
        viewModelScope.launch {
            val result = contactRepository.bulkEditContacts(
                contacts = selected,
                phonePrefixToAdd = phonePrefixToAdd,
                organizationToSet = organizationToSet,
                fallbackEmailDomain = fallbackEmailDomain
            )
            result.onSuccess { count ->
                _selectedContactIds.value = emptySet()
                _snackbarMessages.emit("Bulk updated $count contact(s)")
                refreshContacts()
            }.onFailure { err ->
                _snackbarMessages.emit("Bulk edit failed: ${err.message}")
            }
        }
    }

    fun bulkDeleteSelectedContacts(confirmed: Set<Long>) {
        val ids = confirmed.intersect(contactsUiState.value.selectedContactIds)
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val result = contactRepository.bulkDeleteContacts(ids)
            result.onSuccess { outcome ->
                _selectedContactIds.value = emptySet()
                _snackbarMessages.emit("Removed ${outcome.removed} contacts · ${outcome.remaining} not removed")
                refreshContacts()
            }.onFailure { err ->
                _snackbarMessages.emit("Bulk delete failed: ${err.message}")
            }
        }
    }

    fun blockContactInQuietBox(contact: DeviceContact) {
        val pattern = contact.phones.firstOrNull() ?: contact.displayName
        addBlocklistEntry(
            target = RuleTarget.SENDER,
            pattern = pattern,
            label = "Block ${contact.displayName.take(22)}",
            isRegex = false,
            platformScope = null,
            action = RuleAction.BLOCK_DROP
        )
    }

    suspend fun buildContactsJsonExport(): String = withContext(Dispatchers.Default) {
        val state = contactsUiState.value
        val toExport = if (state.selectedContactIds.isNotEmpty()) {
            state.allContacts.filter { it.id in state.selectedContactIds }
        } else {
            state.visibleContacts
        }
        QuietBoxJsonExporter.exportContacts(toExport)
    }

    fun writeJsonToUri(uri: Uri, jsonContent: String, successLabel: String) {
        viewModelScope.launch {
            contactRepository.writeJsonToUri(uri, jsonContent)
                .onSuccess {
                    _snackbarMessages.emit(successLabel)
                }
                .onFailure { err ->
                    _snackbarMessages.emit("JSON export failed: ${err.message}")
                }
        }
    }

    // Stale Contact One-Click Cleanup actions
    fun setStaleThreshold(threshold: StaleInactivityThreshold) {
        _staleThreshold.value = threshold
        _staleCheckedIdsOverride.value = null
    }

    fun toggleStaleChecklistItem(contactId: Long) {
        val current = contactsUiState.value.staleCheckedIds
        _staleCheckedIdsOverride.value = if (contactId in current) {
            current - contactId
        } else {
            current + contactId
        }
    }

    fun selectHighConfidenceStale() {
        val highIds = contactsUiState.value.staleReport.suggestions
            .filter { it.isHighConfidence }
            .map { it.contact.id }
            .toSet()
        _staleCheckedIdsOverride.value = highIds
    }

    fun selectAllStale() {
        val allIds = contactsUiState.value.staleReport.suggestions
            .map { it.contact.id }
            .toSet()
        _staleCheckedIdsOverride.value = allIds
    }

    fun clearStaleSelection() {
        _staleCheckedIdsOverride.value = emptySet()
    }

    suspend fun buildStaleCleanupJsonExport(): String = withContext(Dispatchers.Default) {
        val state = contactsUiState.value
        val toBackup = state.staleReport.suggestions
            .filter { it.contact.id in state.staleCheckedIds }
            .map { it.contact }
        QuietBoxJsonExporter.exportContacts(toBackup)
    }

    fun executeOneClickStaleCleanup() {
        val ids = contactsUiState.value.staleCheckedIds
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val result = contactRepository.bulkDeleteContacts(ids)
            result.onSuccess { outcome ->
                _staleCheckedIdsOverride.value = emptySet()
                val message = "Removed ${outcome.removed} contacts · ${outcome.remaining} not removed"
                if (outcome.removed > 0 && outcome.remaining == 0) _cleanupSuccess.emit(message)
                else _snackbarMessages.emit(message)
                refreshContacts()
            }.onFailure { err ->
                _snackbarMessages.emit("Cleanup failed: ${err.message}")
            }
        }
    }

    // Focus & Privacy actions
    fun startFocusSession(label: String, minutes: Int) {
        viewModelScope.launch {
            repository.startFocusSession(label.ifBlank { "Deep Work" }, minutes.coerceIn(1, 240))
            _snackbarMessages.emit("Focus Shield active for ${minutes}m")
        }
    }

    fun stopFocusSessionEarly() {
        viewModelScope.launch {
            repository.finishFocusSession(completedNaturally = false)
            _snackbarMessages.emit("Focus session ended and logged")
        }
    }

    fun setFocusStrictMode(enabled: Boolean) {
        viewModelScope.launch { repository.setFocusStrictMode(enabled) }
    }

    fun setFocusAllowUrgentVip(enabled: Boolean) {
        viewModelScope.launch { repository.setFocusAllowUrgentVip(enabled) }
    }

    fun addFocusKeyword(keyword: String) {
        val cleaned = keyword.trim().lowercase()
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            val updated = prefs.value.focusDistractionKeywords + cleaned
            repository.setFocusDistractionKeywords(updated)
        }
    }

    fun removeFocusKeyword(keyword: String) {
        viewModelScope.launch {
            val updated = prefs.value.focusDistractionKeywords - keyword
            repository.setFocusDistractionKeywords(updated)
        }
    }

    fun updateWorkSchedule(enabled: Boolean, startHour: Int, endHour: Int) {
        viewModelScope.launch {
            repository.setWorkSchedule(enabled, startHour, endHour)
        }
    }

    fun setPrivacyRedactOverview(enabled: Boolean) {
        viewModelScope.launch { repository.setPrivacyRedactOverview(enabled) }
    }

    fun setLocalAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setLocalAlertsEnabled(enabled) }
    }

    fun wipeAllLocalData() {
        viewModelScope.launch {
            repository.wipeAllLocalData()
            try {
                groupsStore.clear()
                _groupTimeline.value = emptyList()
            } catch (error: IllegalStateException) {
                _snackbarMessages.emit(error.message ?: "Could not clear local SMS group history.")
                return@launch
            }
            smsChanges.trySend(Unit)
            _snackbarMessages.emit("QuietBox message labels and session history cleared")
        }
    }
}
