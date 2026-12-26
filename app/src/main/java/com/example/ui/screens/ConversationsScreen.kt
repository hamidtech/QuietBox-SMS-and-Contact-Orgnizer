package com.example.ui.screens

import androidx.compose.ui.platform.LocalDensity
import com.example.ui.components.rememberQuietBoxMotionEnabled
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.components.BackIconButton
import com.example.ui.components.QuietBoxArtwork
import com.example.ui.components.QuietBoxSearch
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.example.R
import android.Manifest
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import com.example.ui.components.requestOrOpenPermissionSettings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import com.example.data.local.ChipPalette
import com.example.domain.SearchMatch
import com.example.domain.MessageSearch
import com.example.ui.components.InboxChip
import com.example.ui.components.categoryFeatureIcon
import com.example.ui.components.SearchModeMenu
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import com.example.domain.ConversationFlag
import com.example.data.local.InboxSwipe
import androidx.compose.foundation.background
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.domain.ConversationOrganization
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.focus.FocusRequester
import com.example.ui.components.SpamCandidateActivity
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlin.math.roundToInt
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.ui.Modifier
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CategoryColor
import com.example.domain.SmsCategory
import com.example.domain.ArchiveScope
import com.example.domain.CategoryFilter
import com.example.domain.CategorySearchScope
import com.example.domain.CategoryTaxonomy
import com.example.domain.SmartView
import com.example.data.local.CategoryNavigationState
import com.example.data.sms.DeviceSms
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.saveable.Saver
import kotlinx.serialization.json.Json
import com.example.ui.components.ContactAvatar
import com.example.ui.components.SmsAccessGuide
import com.example.ui.components.SmsNotificationAccess

import com.example.ui.ConversationIndex
import com.example.ui.ConversationPreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ConversationsScreen(
    index: ConversationIndex?,
    minute: Long,
    unreadAtLaunch: Boolean,
    categoryAtLaunch: String?,
    leftSwipe: InboxSwipe,
    rightSwipe: InboxSwipe,
    onRead: (String) -> Unit,
    onDelete: (List<String>, Boolean) -> Unit,
    onMove: (List<String>, String?, com.example.domain.CategoryScope) -> Unit,
    drafts: Map<String, String>,
    scheduled: List<com.example.data.sms.ScheduledSms> = emptyList(),
    onScopedRead: (List<com.example.data.sms.ReadTarget>) -> Unit = {},
    palette: ChipPalette,
    defaultSearch: SearchMatch,
    iconMenus: Boolean,
    contactsGranted: Boolean,
    onContactsPermission: () -> Unit,
    onCleanup: () -> Unit,
    organization: ConversationOrganization,
    onFlag: (String, ConversationFlag) -> Unit,
    onMute: (String, Int?) -> Unit,
    onUnread: (String) -> Unit,
    categories: List<SmsCategory>,
    canRead: Boolean,
    isDefault: Boolean,
    onPermissionResult: () -> Unit,
    onOpenChat: (String, Boolean) -> Unit,
    onRestoreSpam: (Long) -> Unit,
    onSettings: () -> Unit,
    onManageCategories: () -> Unit,
    onCategoryPolicy: (String) -> Unit,
    categoryNavigation: CategoryNavigationState,
    updateNavigation: ((CategoryNavigationState) -> CategoryNavigationState) -> Unit,
    weeklyCandidateCount: Int = 0,
    onOpenWeeklyReview: () -> Unit = {},
    density: com.example.data.local.InboxDensity = com.example.data.local.InboxDensity.DEFAULT,
    sort: com.example.data.local.InboxSort = com.example.data.local.InboxSort.LATEST,
    onLock: (() -> Unit)? = null,
    onOpenMoved: (() -> Unit)? = null,
    onMoveToMoved: ((String) -> Unit)? = null,
    fastInbox: List<ConversationPreview> = emptyList(),
    hiddenKeys: Set<String> = emptySet()
) {
    val role = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { onPermissionResult() }
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { onPermissionResult() }
    val defaultTaxonomy = remember(categories) { CategoryTaxonomy.resolve(categories) }
    val taxonomy = index?.taxonomy ?: defaultTaxonomy
    val hierarchy = taxonomy.hierarchy
    val locale = LocalConfiguration.current.locales[0]
    val initialFilter = remember(categoryAtLaunch, unreadAtLaunch, defaultSearch) {
        CategoryFilter(
            categoryId = categoryAtLaunch?.takeUnless { it == "spam" },
            unread = true.takeIf { unreadAtLaunch && categoryAtLaunch == null },
            spam = categoryAtLaunch == "spam",
            searchMatch = defaultSearch
        )
    }
    var filter by rememberSaveable(unreadAtLaunch, categoryAtLaunch, stateSaver = categoryFilterSaver) {
        mutableStateOf(initialFilter)
    }
    LaunchedEffect(defaultSearch) {
        if (filter.query.isBlank()) filter = filter.copy(searchMatch = defaultSearch)
    }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    val searchFocus = remember { FocusRequester() }
    fun closeSearch() {
        searchOpen = false
        filter = filter.copy(query = "")
    }
    BackHandler(searchOpen) { closeSearch() }
    val widthDp = LocalConfiguration.current.screenWidthDp
    val compactToolbar = widthDp < 400 || (LocalDensity.current.fontScale > 1.3f && widthDp < 540)
    var toolbarMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val motionEnabled = rememberQuietBoxMotionEnabled()
    var scrollRequest by remember { mutableIntStateOf(0) }
    var animateScrollToTop by remember { mutableStateOf(false) }
    var explorerOpen by rememberSaveable { mutableStateOf(false) }
    var explorerParent by rememberSaveable { mutableStateOf<String?>(null) }
    val explorerState = rememberSaveableStateHolder()
    var advancedOpen by rememberSaveable { mutableStateOf(false) }
    var smartOpen by rememberSaveable { mutableStateOf(false) }
    var smartOpenedFromExplorer by rememberSaveable { mutableStateOf(false) }
    var activeSmartId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPinnedConversation by rememberSaveable { mutableStateOf<String?>(null) }
    val categoryInbox = filter.categoryId?.takeIf { activeSmartId == null }
    fun selectScope(next: CategoryFilter) {
        animateScrollToTop = next == filter && activeSmartId == null
        filter = next
        activeSmartId = null
        searchOpen = false
        scrollRequest++
    }
    fun chooseCategory(id: String?, unread: Boolean = false) {
        selectScope(CategoryFilter(categoryId = id, unread = true.takeIf { unread }, searchMatch = defaultSearch))
        id?.let {
            updateNavigation { state -> state.copy(recent = (listOf(id) + state.recent).distinct().take(12)) }
        }
    }
    fun returnToExplorer() {
        chooseCategory(null)
        explorerOpen = true
    }
    BackHandler(categoryInbox != null && !explorerOpen && !searchOpen) { returnToExplorer() }
    val query = filter.query.trim()
    val mode = filter.searchMatch
    val invalidSearch = remember(query, mode) { !MessageSearch(query, mode).valid }
    val unreadOnly = filter.unread == true
    val archive = filter.archive == ArchiveScope.ARCHIVED
    val contactFilter = filter.knownContact
    var requestedContactFilter by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var requestedSmartId by rememberSaveable { mutableStateOf<String?>(null) }
    fun chooseContact(known: Boolean?) {
        selectScope(CategoryFilter(knownContact = known, searchMatch = defaultSearch))
    }
    val context = LocalContext.current
    val contactsPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onContactsPermission()
        if (granted) {
            val savedView = categoryNavigation.smartViews.firstOrNull { it.id == requestedSmartId }
            if (savedView != null) {
                filter = savedView.filterDefinition
                activeSmartId = savedView.id
                smartOpen = false
                searchOpen = filter.query.isNotBlank()
                scrollRequest++
            } else if (requestedContactFilter != null) {
                chooseContact(requestedContactFilter)
            }
        }
        requestedContactFilter = null
        requestedSmartId = null
    }
    LaunchedEffect(contactsGranted) {
        if (contactsGranted) {
            val pending = categoryNavigation.smartViews.firstOrNull { it.id == requestedSmartId }
            if (pending != null) {
                filter = pending.filterDefinition
                activeSmartId = pending.id
                searchOpen = filter.query.isNotBlank()
                smartOpen = false
                scrollRequest++
            } else if (requestedContactFilter != null) {
                chooseContact(requestedContactFilter)
            }
            requestedContactFilter = null
            requestedSmartId = null
        }
    }
    var muteAddress by remember { mutableStateOf<String?>(null) }
    muteAddress?.let { address ->
        AlertDialog(onDismissRequest = { muteAddress = null }, title = { Text(stringResource(R.string.polish_mute)) },
            text = { Column {
                listOf("1 hour" to 1, "8 hours" to 8, "24 hours" to 24, "Always" to null).forEach { (label, hours) ->
                    TextButton(onClick = { onMute(address, hours); muteAddress = null }) { Text(label) }
                }
            } },
            confirmButton = {}, dismissButton = { TextButton(onClick = { muteAddress = null }) { Text(stringResource(R.string.tutorial_cancel)) } })
    }
    var trashAddresses by remember { mutableStateOf<List<String>?>(null) }
    var moveAddresses by remember { mutableStateOf<List<String>?>(null) }
    var moveCategory by remember { mutableStateOf<SmsCategory?>(null) }
    var selecting by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Map<String, ConversationPreview>>(emptyMap()) }
    fun clearSelection() {
        selecting = false
        selected = emptyMap()
    }
    fun toggle(preview: ConversationPreview) {
        selected = if (preview.key in selected) selected - preview.key else selected + (preview.key to preview)
    }
    BackHandler(selecting) { clearSelection() }
    val direction = LocalLayoutDirection.current
    val startToEnd = if (direction == LayoutDirection.Ltr) rightSwipe else leftSwipe
    val endToStart = if (direction == LayoutDirection.Ltr) leftSwipe else rightSwipe
    val detailedCounts = explorerOpen || moveAddresses != null
    val counts by produceState(emptyMap<String?, CategoryCount>(), index, hierarchy, organization.archived, detailedCounts) {
        value = withContext(Dispatchers.Default) {
            val computed = if (detailedCounts) index?.categoryCounts(hierarchy, organization, ArchiveScope.ACTIVE)
                else index?.inboxBadgeCounts(organization.archived)
            computed?.mapValues { (_, count) -> CategoryCount(count.conversations, count.unread) }.orEmpty()
        }
    }
    var menuKey by remember { mutableStateOf<String?>(null) }
    val request = filter.copy(query = query)
    val results by produceState<RankedConversations?>(null, index, request, hierarchy, organization, contactsGranted, sort, locale) {
        if (query.isNotEmpty()) delay(120)
        if (index != null) {
            value = withContext(Dispatchers.Default) {
                val rows = if (request.knownContact != null && !contactsGranted) emptyList()
                    else index.filterPreviews(request, hierarchy, organization)
                val pinOrder = compareByDescending<ConversationPreview> { it.key in organization.pinned }
                val ordered = if (request.query.isNotBlank()) rows else when (sort) {
                    com.example.data.local.InboxSort.LATEST -> rows
                    com.example.data.local.InboxSort.NAME -> rows.sortedWith(pinOrder
                        .thenBy { it.name.lowercase(locale) }.thenByDescending { it.time }.thenBy { it.key })
                    com.example.data.local.InboxSort.UNREAD -> rows.sortedWith(pinOrder
                        .thenByDescending { it.unreadCount }.thenByDescending { it.time }.thenBy { it.key })
                }
                RankedConversations(request, organization.pinned, ordered)
            }
        }
    }
    val authoritative = if (index == null) null else results?.takeIf { it.filter == request }?.rows
    val earlyRows by produceState<List<ConversationPreview>?>(null, fastInbox, request, organization, sort, locale) {
        value = if (request != CategoryFilter(searchMatch = request.searchMatch) || fastInbox.isEmpty()) null
        else withContext(Dispatchers.Default) {
            val pins = compareByDescending<ConversationPreview> { it.key in organization.pinned }
            val order = when (sort) {
                com.example.data.local.InboxSort.LATEST -> pins.thenByDescending { it.time }
                com.example.data.local.InboxSort.NAME -> pins.thenBy { it.name.lowercase(locale) }.thenByDescending { it.time }
                com.example.data.local.InboxSort.UNREAD -> pins.thenByDescending { it.unreadCount }.thenByDescending { it.time }
            }
            fastInbox.filterNot { it.key in organization.archived }.sortedWith(order)
        }
    }
    val previews = remember(authoritative, earlyRows, request, hiddenKeys, organization.archived, canRead) {
        if (!canRead) null else (authoritative ?: earlyRows.takeIf {
            request == CategoryFilter(searchMatch = request.searchMatch)
        })?.filterNot { it.key in hiddenKeys || (authoritative == null && it.key in organization.archived) }
    }
    val ready = authoritative != null
    // First usable list and full-history readiness are intentionally distinct.
    var firstRowsTraced by remember { mutableStateOf(false) }
    LaunchedEffect(previews?.isNotEmpty()) {
        if (!firstRowsTraced && previews?.isNotEmpty() == true) {
            withFrameNanos { _ ->
                android.os.Trace.beginSection("QuietBox Inbox first rows")
                android.os.Trace.endSection()
            }
            firstRowsTraced = true
        }
    }
    androidx.activity.compose.ReportDrawnWhen { ready || !canRead }
    var pageSize by remember(request, sort) { mutableIntStateOf(50) }
    LaunchedEffect(listState, previews?.size, pageSize) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }.collect { last ->
            if (last >= pageSize - 10 && pageSize < (previews?.size ?: 0)) pageSize += 50
        }
    }
    LaunchedEffect(previews, selecting) {
        if (selecting && previews != null) {
            val visible = previews.filterNot { it.isSpam }.associateBy { it.key }
            selected = visible.filterKeys { it in selected }
        }
    }
    var confirmRead by remember { mutableStateOf<Pair<Int, List<com.example.data.sms.ReadTarget>>?>(null) }
    fun readScope(title: Int, scope: CategoryFilter, keys: Set<String>) {
        val messageScope = if (scope.searchScope == CategorySearchScope.ALL_MESSAGES && scope.query.isNotBlank()) {
            scope.copy(categoryId = null, archive = ArchiveScope.ALL)
        } else scope
        val targets = index?.unreadTargets(messageScope, keys).orEmpty()
        if (targets.isNotEmpty()) confirmRead = title to targets
    }
    confirmRead?.let { (title, targets) ->
        AlertDialog(
            onDismissRequest = { confirmRead = null },
            title = { Text(stringResource(title)) },
            text = { Text(pluralStringResource(R.plurals.audit_read_message_count, targets.size, targets.size)) },
            confirmButton = { TextButton(onClick = {
                confirmRead = null
                clearSelection()
                onScopedRead(targets)
            }) { Text(stringResource(R.string.audit_notif_read)) } },
            dismissButton = { TextButton(onClick = { confirmRead = null }) { Text(stringResource(R.string.tutorial_cancel)) } }
        )
    }
    val scheduledBySender = remember(scheduled) {
        scheduled.filter { it.status in setOf(com.example.data.sms.ScheduledSmsStatus.PENDING,
            com.example.data.sms.ScheduledSmsStatus.OVERDUE) }.groupBy { DeviceSms.numberKey(it.recipient) }
            .mapValues { (_, rows) -> rows.minBy { it.sendAt } }
    }
    LaunchedEffect(scrollRequest, previews != null) {
        if (scrollRequest > 0 && previews != null) {
            if (animateScrollToTop && motionEnabled) listState.animateScrollToItem(0) else listState.scrollToItem(0)
            animateScrollToTop = false
            scrollRequest = 0
        }
    }
    LaunchedEffect(request) {
        clearSelection()
        pendingPinnedConversation = null
    }

    val unmatchedDrafts = remember(index, drafts, request) {
        if (index == null || request.copy(query = "", searchMatch = SearchMatch.CONTAINS,
                searchScope = CategorySearchScope.CURRENT_VIEW) != CategoryFilter()) emptyMap()
        else {
            val matcher = MessageSearch(query, mode)
            drafts.filter { (address, body) ->
                !index.containsThread(DeviceSms.numberKey(address)) &&
                    matcher.valid && (matcher.matches(address) || matcher.matches(body))
            }
        }
    }
    LaunchedEffect(pendingPinnedConversation, results, unmatchedDrafts.size, hiddenKeys, request) {
        val pinnedKey = pendingPinnedConversation ?: return@LaunchedEffect
        val ranked = results ?: return@LaunchedEffect
        if (ranked.filter != request || pinnedKey !in ranked.pinned) return@LaunchedEffect
        val position = previews.orEmpty().indexOfFirst { it.key == pinnedKey }
        if (position >= 0) {
            if (position >= pageSize) pageSize = position + 50
            val itemIndex = unmatchedDrafts.size + position
            snapshotFlow { listState.layoutInfo.totalItemsCount }.first { it > itemIndex }
            if (motionEnabled) listState.animateScrollToItem(itemIndex) else listState.scrollToItem(itemIndex)
        }
        pendingPinnedConversation = null
    }
    val smartCounts by produceState(emptyMap<String, CategoryCount>(), smartOpen, index, hierarchy, organization,
        categoryNavigation.smartViews, contactsGranted) {
        if (smartOpen && index != null) value = withContext(Dispatchers.Default) {
            categoryNavigation.smartViews.associate { view ->
                val rows = if (view.filterDefinition.knownContact != null && !contactsGranted) emptyList()
                    else index.filterPreviews(view.filterDefinition, hierarchy, organization)
                view.id to CategoryCount(rows.size, rows.sumOf { it.unreadCount })
            }
        }
    }
    if (explorerOpen) {
        explorerState.SaveableStateProvider("categories") {
            CategoryExplorer(hierarchy, categoryNavigation, counts, explorerParent,
                { explorerParent = it }, { explorerOpen = false },
                { chooseCategory(it); explorerOpen = false },
                {
                    explorerOpen = false
                    smartOpenedFromExplorer = true
                    smartOpen = true
                }, onManageCategories, onCategoryPolicy, updateNavigation)
        }
        return
    }
    val simLines = remember(advancedOpen, context) { if (advancedOpen) DeviceSms.activeLines(context) else emptyList() }
    if (advancedOpen) ConversationFilters(filter, taxonomy.supportedIntents + com.example.domain.LocalMessageIntent.keys, simLines, { advancedOpen = false }, {
        filter = it
        activeSmartId = null
        advancedOpen = false
        scrollRequest++
    }, {
        filter = CategoryFilter(searchMatch = mode)
        activeSmartId = null
        advancedOpen = false
        scrollRequest++
    })
    fun openSmart(view: SmartView) {
        if (view.filterDefinition.knownContact != null && !contactsGranted) {
            requestedSmartId = view.id
            requestOrOpenPermissionSettings(context, Manifest.permission.READ_CONTACTS) {
                contactsPermission.launch(Manifest.permission.READ_CONTACTS)
            }
            return
        }
        filter = view.filterDefinition
        activeSmartId = view.id
        smartOpen = false
        searchOpen = filter.query.isNotBlank()
        scrollRequest++
    }
    if (smartOpen) {
        SmartViewsPage(categoryNavigation, request, smartCounts, {
            smartOpen = false
            explorerOpen = smartOpenedFromExplorer
        }, ::openSmart, updateNavigation)
        return
    }

    Column(Modifier.fillMaxSize()) {
        if (selecting) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    pluralStringResource(R.plurals.audit_inbox_selected_count, selected.size, selected.size),
                    Modifier.weight(1f), style = MaterialTheme.typography.titleMedium
                )
                val selectable = previews.orEmpty().filterNot { it.isSpam }
                IconButton(
                    enabled = ready && selectable.any { it.key !in selected },
                    onClick = { selected = selectable.associateBy { it.key } }
                ) {
                    Icon(Icons.Default.Checklist, stringResource(R.string.weekly_select_all))
                }
                Box {
                    var bulkMenu by remember { mutableStateOf(false) }
                    IconButton(onClick = { bulkMenu = true }, enabled = ready && selected.isNotEmpty()) {
                        Icon(Icons.Default.MoreVert, stringResource(R.string.audit_review_actions))
                    }
                    DropdownMenu(expanded = bulkMenu, onDismissRequest = { bulkMenu = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.polish_read_selected)) }, onClick = {
                            bulkMenu = false
                            readScope(R.string.audit_read_selected_title, request, selected.keys)
                        })
                        DropdownMenuItem(text = { Text(stringResource(R.string.polish_read_view)) }, onClick = {
                            bulkMenu = false
                            readScope(R.string.audit_read_view_title, request, selectable.mapTo(linkedSetOf()) { it.key })
                        })
                        DropdownMenuItem(text = { Text(stringResource(R.string.polish_read_inbox)) }, onClick = {
                            bulkMenu = false
                            val keys = index?.previews(null).orEmpty().filterNot { it.key in organization.archived }
                                .mapTo(linkedSetOf()) { it.key }
                            readScope(R.string.audit_read_inbox_title, CategoryFilter(), keys)
                        })
                        DropdownMenuItem(text = { Text(stringResource(R.string.polish_move)) }, onClick = {
                            bulkMenu = false; moveAddresses = selected.values.map { it.address }
                        })
                        val activeSelection = selected.values.filterNot { it.key in organization.archived }
                        val archivedSelection = selected.values.filter { it.key in organization.archived }
                        if (activeSelection.isNotEmpty()) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.polish_archive_selected)) }, onClick = {
                                activeSelection.forEach { onFlag(it.address, ConversationFlag.ARCHIVED) }
                                clearSelection()
                            })
                        }
                        if (archivedSelection.isNotEmpty()) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.audit_restore_selected)) }, onClick = {
                                archivedSelection.forEach { onFlag(it.address, ConversationFlag.ARCHIVED) }
                                clearSelection()
                            })
                        }
                        DropdownMenuItem(text = { Text(stringResource(R.string.audit_trash)) }, onClick = {
                            bulkMenu = false; trashAddresses = selected.values.map { it.address }
                        })
                    }
                }
                IconButton(onClick = ::clearSelection) {
                    Icon(Icons.Default.Close, stringResource(R.string.audit_inbox_exit_selection))
                }
            }
        } else TopAppBar(
            title = {
                val openMoved = onOpenMoved
                val movedLabel = stringResource(R.string.privacy_moved_open)
                val titleModifier = if (openMoved != null && categoryInbox == null) {
                    Modifier.pointerInput(openMoved) {
                        awaitEachGesture {
                            awaitFirstDown()
                            val stillPressed = withTimeoutOrNull(5_000L) {
                                waitForUpOrCancellation()
                                false
                            } == null
                            if (stillPressed) openMoved()
                        }
                    }.semantics {
                        customActions = listOf(CustomAccessibilityAction(movedLabel) { openMoved(); true })
                    }
                } else Modifier
                Text(categoryInbox?.let { hierarchy.categoryPath(it, locale) }?.ifBlank { null }
                    ?: stringResource(R.string.app_name), modifier = titleModifier, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            navigationIcon = {
                if (categoryInbox != null) {
                    IconButton(onClick = ::returnToExplorer) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.qbc_categories))
                    }
                }
            },
            windowInsets = WindowInsets(0, 0, 0, 0),
            actions = {
                onLock?.let { lock ->
                    IconButton(onClick = lock) {
                        Icon(Icons.Default.Lock, stringResource(R.string.privacy_lock_now))
                    }
                }
                if (canRead && isDefault) {
                    IconButton(onClick = { if (searchOpen) closeSearch() else searchOpen = true }) {
                        Icon(if (searchOpen) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = stringResource(if (searchOpen) R.string.qb_close_search else R.string.qb_search_inbox))
                    }
                    if (categoryInbox != null) {
                        IconButton(onClick = {
                            smartOpenedFromExplorer = false
                            smartOpen = true
                        }) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = stringResource(R.string.qbc_smart_views))
                        }
                    } else {
                        if (!compactToolbar) IconButton(onClick = onOpenWeeklyReview) {
                            BadgedBox(badge = {
                                if (weeklyCandidateCount > 0) {
                                    Badge {
                                        Text(if (weeklyCandidateCount > 99) "99+" else weeklyCandidateCount.toString())
                                    }
                                }
                            }) {
                                Icon(Icons.Default.Warning, contentDescription = stringResource(
                                    if (weeklyCandidateCount > 0) R.string.weekly_inbox_count else R.string.weekly_title,
                                    weeklyCandidateCount
                                ))
                            }
                        }
                        if (!compactToolbar) {
                            IconButton(onClick = onCleanup) {
                                Icon(painterResource(R.drawable.qb_feature_cleanup), contentDescription = stringResource(R.string.qb_cleanup))
                            }
                            IconButton(onClick = { onOpenChat("", false) }) {
                                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.audit_new_message))
                            }
                        }
                    }
                }
                if (categoryInbox == null) {
                    if (!compactToolbar || !canRead || !isDefault) {
                        IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, stringResource(R.string.qb_settings)) }
                    } else Box {
                        IconButton(onClick = { toolbarMenu = true }) {
                            BadgedBox(badge = { if (weeklyCandidateCount > 0) Badge { Text(
                                if (weeklyCandidateCount > 99) "99+" else weeklyCandidateCount.toString()
                            ) } }) {
                                Icon(Icons.Default.MoreVert, stringResource(if (weeklyCandidateCount > 0)
                                    R.string.weekly_inbox_count else R.string.audit_inbox_more, weeklyCandidateCount))
                            }
                        }
                        DropdownMenu(expanded = toolbarMenu, onDismissRequest = { toolbarMenu = false }) {
                            DropdownMenuItem(text = { Text(stringResource(if (weeklyCandidateCount > 0)
                                R.string.weekly_inbox_count else R.string.weekly_title, weeklyCandidateCount)) }, onClick = {
                                toolbarMenu = false
                                onOpenWeeklyReview()
                            })
                            DropdownMenuItem(text = { Text(stringResource(R.string.audit_new_message)) }, onClick = {
                                toolbarMenu = false
                                onOpenChat("", false)
                            })
                            DropdownMenuItem(text = { Text(stringResource(R.string.qb_cleanup)) }, onClick = {
                                toolbarMenu = false
                                onCleanup()
                            })
                            DropdownMenuItem(text = { Text(stringResource(R.string.qb_settings)) }, onClick = {
                                toolbarMenu = false
                                onSettings()
                            })
                        }
                    }
                }
            }
        )
        if (!canRead || !isDefault) {
            SmsAccessGuide(isDefault, { role.launch(it) }, {
                permissions.launch(arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS, Manifest.permission.SEND_SMS))
            })
            return
        }
        SmsNotificationAccess(Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        if (searchOpen) Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QuietBoxSearch(filter.query, { filter = filter.copy(query = it); activeSmartId = null }, stringResource(R.string.qb_search_inbox), Modifier.weight(1f),
                error = if (invalidSearch) stringResource(R.string.qb_bad_regex) else null,
                focusRequester = searchFocus)
            SearchModeMenu(mode) { filter = filter.copy(searchMatch = it); activeSmartId = null }
            LaunchedEffect(Unit) { searchFocus.requestFocus() }
        }
        if (categoryInbox != null) {
            TextButton(onClick = { chooseCategory(null) }, modifier = Modifier.padding(horizontal = 12.dp)) {
                Text(stringResource(R.string.qbc_all_messages))
            }
        } else {
            val pinnedViews = categoryNavigation.smartViews.filter { it.pinned }.sortedBy { it.sortOrder }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(onClick = {
                        explorerParent = null
                        explorerState.removeState("categories")
                        explorerOpen = true
                    }) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = stringResource(R.string.qbc_explore_categories))
                    }
                    VerticalDivider(Modifier.padding(horizontal = 4.dp).height(24.dp),
                        color = MaterialTheme.colorScheme.outlineVariant)
                    CompositionLocalProvider(LocalLayoutDirection provides direction) {
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            item {
                                InboxChip(stringResource(R.string.qb_all), filter.categoryId == null && contactFilter == null && !filter.spam && !unreadOnly && !archive && activeSmartId == null,
                                    palette, CategoryColor.BLUE, { chooseCategory(null) }, counts[null]?.unread ?: 0)
                            }
                            item {
                                InboxChip(stringResource(R.string.qb_unread),
                                    unreadOnly && filter.categoryId == null && contactFilter == null && !filter.spam && !archive && activeSmartId == null,
                                    palette, CategoryColor.BLUE, { chooseCategory(null, unread = true) })
                            }
                            items(pinnedViews.take(3), key = { "view:${it.id}" }) { view ->
                                val color = CategoryColor.entries.firstOrNull { it.name == view.colorKey } ?: CategoryColor.BLUE
                                InboxChip(view.name, activeSmartId == view.id, palette, color, { openSmart(view) })
                            }
                        }
                    }
                }
            }
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(true, false)) { known ->
                    InboxChip(if (known) stringResource(R.string.qb_contacts) else stringResource(R.string.qb_non_contacts),
                        contactFilter == known, palette, CategoryColor.BLUE, {
                            if (!contactsGranted) {
                                requestedContactFilter = known
                                requestOrOpenPermissionSettings(context, Manifest.permission.READ_CONTACTS) {
                                    contactsPermission.launch(Manifest.permission.READ_CONTACTS)
                                }
                            } else {
                                chooseContact(known)
                            }
                        }, icon = if (known) R.drawable.qb_feature_contacts else null)
                }
                item {
                    InboxChip(stringResource(R.string.qbc_spam), filter.spam, palette, CategoryColor.AMBER, {
                        selectScope(CategoryFilter(spam = true, searchMatch = defaultSearch))
                    }, counts["spam"]?.unread ?: 0, icon = categoryFeatureIcon("spam"))
                }
                item {
                    InboxChip(stringResource(R.string.qbc_archived), archive && !filter.spam, palette, CategoryColor.BLUE, {
                        selectScope(CategoryFilter(archive = ArchiveScope.ARCHIVED, searchMatch = defaultSearch))
                    }, icon = R.drawable.qb_feature_archive)
                }
                item { TextButton(onClick = { advancedOpen = true }) { Text(stringResource(R.string.qbc_filters)) } }
            }
        }
        if (filter.query.isNotBlank() || filter.unread == false || filter.pinnedOnly || filter.sender != null ||
            filter.fromMillis != null || filter.toMillis != null || filter.archive == ArchiveScope.ALL ||
            !filter.includeDescendants || filter.messageIntent != null || filter.simId != null
        ) {
            val searchLabel = if (filter.searchScope == CategorySearchScope.ALL_MESSAGES)
                R.string.qbc_search_all else R.string.qbc_search_current
            val activeFilters = listOfNotNull(
                FilterRemoval(stringResource(searchLabel)) { filter.copy(query = "") }.takeIf { filter.query.isNotBlank() },
                FilterRemoval(stringResource(R.string.qbc_read)) { filter.copy(unread = null) }.takeIf { filter.unread == false },
                FilterRemoval(stringResource(R.string.qbc_pinned)) { filter.copy(pinnedOnly = false) }.takeIf { filter.pinnedOnly },
                FilterRemoval(stringResource(R.string.qbc_sender)) { filter.copy(sender = null) }.takeIf { filter.sender != null },
                FilterRemoval(stringResource(R.string.qbc_date_range)) { filter.copy(fromMillis = null, toMillis = null) }
                    .takeIf { filter.fromMillis != null || filter.toMillis != null },
                FilterRemoval(stringResource(R.string.qbc_all_archive)) { filter.copy(archive = ArchiveScope.ACTIVE) }
                    .takeIf { filter.archive == ArchiveScope.ALL },
                FilterRemoval(stringResource(R.string.qbc_category_only)) { filter.copy(includeDescendants = true) }
                    .takeIf { !filter.includeDescendants },
                filter.messageIntent?.let { FilterRemoval(messageIntentLabel(it)) { filter.copy(messageIntent = null) } },
                FilterRemoval("SIM") { filter.copy(simId = null) }.takeIf { filter.simId != null }
            )
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(activeFilters) { active ->
                    InputChip(selected = true, onClick = { filter = active.clear(); activeSmartId = null },
                        label = { Text(active.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        trailingIcon = {
                            Icon(Icons.Default.Close, stringResource(R.string.qbc_remove_filter, active.label), Modifier.size(16.dp))
                        })
                }
            }
        }
        if (previews != null && request != CategoryFilter(searchMatch = mode)) {
            Text(stringResource(R.string.qbc_results, previews.size + unmatchedDrafts.size), Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.labelMedium)
        }
        if (invalidSearch) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                TextButton(onClick = { filter = filter.copy(query = "") }) { Text(stringResource(R.string.qb_reset_search)) }
            }
        } else if (previews == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(28.dp))
            }
        } else if (previews.isEmpty() && unmatchedDrafts.isEmpty()) {
            val emptyInbox = request == CategoryFilter(searchMatch = mode)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (emptyInbox) {
                        QuietBoxArtwork(R.drawable.ill_empty_inbox, R.drawable.ill_empty_inbox_dark, Modifier.size(132.dp))
                    } else {
                        QuietBoxArtwork(R.drawable.ill_empty_search, R.drawable.ill_empty_search_dark, Modifier.size(132.dp))
                    }
                    if (contactFilter != null && !contactsGranted) {
                        TextButton(onClick = {
                            requestedContactFilter = contactFilter
                            requestOrOpenPermissionSettings(context, Manifest.permission.READ_CONTACTS) {
                                contactsPermission.launch(Manifest.permission.READ_CONTACTS)
                            }
                        }) { Text(stringResource(R.string.qbc_contacts_required)) }
                    } else Text(stringResource(if (emptyInbox) R.string.qb_no_conversations else R.string.qb_no_matches))
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxWidth(), state = listState) {
                items(unmatchedDrafts.entries.toList(), key = { "draft:" + it.key }) { (address, draft) ->
                    ListItem(
                        headlineContent = { Text(androidx.core.text.BidiFormatter.getInstance().unicodeWrap(address) ?: address) },
                        supportingContent = {
                            Text(stringResource(R.string.audit_draft_line, draft), color = MaterialTheme.colorScheme.primary,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        modifier = Modifier.combinedClickable(enabled = !selecting, onClick = { onOpenChat(address, false) })
                    )
                }
                items(previews.take(pageSize), key = { it.key }) { preview ->
                    val spamView = preview.isSpam
                    val swipe = rememberUpdatedState<(InboxSwipe) -> Unit> { action ->
                        when (action) {
                            InboxSwipe.TRASH -> trashAddresses = listOf(preview.address)
                            InboxSwipe.READ -> if (preview.unread) onRead(preview.address) else onUnread(preview.address)
                            InboxSwipe.OFF -> Unit
                        }
                    }
                    val state = rememberSwipeToDismissBoxState(confirmValueChange = { value ->
                        if (value == SwipeToDismissBoxValue.StartToEnd) swipe.value(startToEnd)
                        if (value == SwipeToDismissBoxValue.EndToStart) swipe.value(endToStart)
                        false
                    })
                    var touch by remember(preview.key) { mutableStateOf(Offset.Zero) }
                    val menuFocus = remember(preview.key) { FocusRequester() }
                    Box {
                    SwipeToDismissBox(
                        state = state,
                        enableDismissFromStartToEnd = ready && !selecting && !spamView && startToEnd != InboxSwipe.OFF && (startToEnd != InboxSwipe.READ || preview.incomingSmsId != null),
                        enableDismissFromEndToStart = ready && !selecting && !spamView && endToStart != InboxSwipe.OFF && (endToStart != InboxSwipe.READ || preview.incomingSmsId != null),
                        backgroundContent = {
                            val leading = state.dismissDirection == SwipeToDismissBoxValue.StartToEnd
                            val action = if (leading) startToEnd else endToStart
                            val colors = MaterialTheme.colorScheme
                            val (tile, ink) = when {
                                action == InboxSwipe.TRASH -> colors.errorContainer to colors.onErrorContainer
                                action == InboxSwipe.READ && !preview.unread -> colors.tertiaryContainer to colors.onTertiaryContainer
                                else -> colors.secondaryContainer to colors.onSecondaryContainer
                            }
                            Box(Modifier.fillMaxSize().background(tile)
                                .padding(horizontal = 20.dp),
                                contentAlignment = if (leading) Alignment.CenterStart else Alignment.CenterEnd) {
                                if (action == InboxSwipe.READ) Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(if (preview.unread) Icons.Default.Done else Icons.Default.MarkEmailUnread, null, tint = ink)
                                    Text(if (preview.unread) "Mark as read" else "Mark as unread", color = ink)
                                } else if (action != InboxSwipe.OFF) Text(action.label, color = ink)
                            }
                        }
                    ) {
                    Row(
                        Modifier.then(if (motionEnabled) Modifier.animateItem() else Modifier).fillMaxWidth().background(MaterialTheme.colorScheme.surface).then(
                            if (selecting && !spamView) Modifier.toggleable(
                                value = preview.key in selected, role = Role.Checkbox, onValueChange = { toggle(preview) }
                            ) else Modifier.pointerInput(preview.key) {
                                awaitEachGesture { touch = awaitFirstDown(requireUnconsumed = false).position }
                            }.combinedClickable(
                                enabled = previews != null,
                                onClick = { if (!selecting) onOpenChat(preview.address, spamView) },
                                onLongClick = if (ready) ({ if (!selecting) menuKey = preview.key }) else null,
                                onLongClickLabel = stringResource(R.string.audit_conversation_options)
                            )
                        )
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 16.dp, vertical = density.paddingDp.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selecting && !spamView) Checkbox(checked = preview.key in selected, onCheckedChange = null)
                        else ContactAvatar(
                            preview.name, preview.photoUri, Modifier.size(density.avatarDp.dp)
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(preview.name, Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.titleSmall.copy(textDirection = com.example.ui.components.contactTextDirection(preview.name),
                                        textAlign = TextAlign.Start),
                                    fontWeight = if (preview.unread) FontWeight.Bold else FontWeight.Medium)
                                if (preview.key in organization.pinned) Icon(Icons.Default.PushPin, "Pinned",
                                    Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                preview.categoryIds.take(2).forEach { id ->
                                    val label = if (id == "spam") stringResource(R.string.qbc_spam)
                                        else hierarchy.node(id)?.categoryName(locale)
                                    if (label != null) {
                                        Icon(painterResource(categoryFeatureIcon(id)), label, Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            val summaryAllowed = !spamView && request.categoryId == null && request.messageIntent == null &&
                                request.simId == null && request.fromMillis == null && request.toMillis == null && query.isBlank()
                            val draft = drafts[preview.key]?.takeIf { summaryAllowed && it.isNotBlank() }
                            val planned = scheduledBySender[preview.key]?.takeIf { summaryAllowed }
                            val snippet = when {
                                draft != null -> stringResource(R.string.qbc_draft_preview, com.example.domain.SmsReply.draft(draft)?.message ?: draft)
                                preview.failed -> stringResource(R.string.qb_failed_message_preview, preview.body)
                                planned?.status == com.example.data.sms.ScheduledSmsStatus.OVERDUE ->
                                    stringResource(R.string.qb_overdue_message_preview, planned.body)
                                planned != null -> stringResource(R.string.qb_scheduled_message_preview, planned.body)
                                else -> com.example.domain.SmsReply.inboxPreview(preview.body)
                            }
                            Text(snippet.lineSequence().joinToString(" "), maxLines = 1,
                                overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                                color = if (draft.isNullOrBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary)
                        }
                        val unreadLabel = stringResource(R.string.audit_unread_count, preview.unreadCount)
                        Column(Modifier.align(Alignment.Bottom), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (preview.unread) Badge(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.semantics { contentDescription = unreadLabel }
                            ) { Text(preview.unreadCount.toString()) }
                            Text(android.text.format.DateUtils.getRelativeTimeSpanString(
                                preview.time, maxOf(minute * 60_000, System.currentTimeMillis()), android.text.format.DateUtils.MINUTE_IN_MILLIS
                            ).toString(), style = MaterialTheme.typography.labelSmall)
                        }
                        if (!selecting) IconButton(
                            modifier = Modifier.focusRequester(menuFocus),
                            onClick = { touch = Offset.Zero; menuKey = preview.key }
                        ) {
                            Icon(Icons.Default.MoreVert, stringResource(R.string.audit_conversation_options))
                        }
                    }
                    }
                    if (menuKey == preview.key) {
                        val margin = with(androidx.compose.ui.platform.LocalDensity.current) { 8.dp.roundToPx() }
                        val position = remember(touch, margin) { ConversationPopupPosition(touch, margin) }
                        Popup(position, onDismissRequest = {
                            menuKey = null
                            menuFocus.requestFocus()
                        }, properties = PopupProperties(focusable = true)) {
                            Surface(shape = MaterialTheme.shapes.medium, tonalElevation = 4.dp, shadowElevation = 6.dp) {
                                Column(Modifier.widthIn(min = 160.dp, max = 320.dp).heightIn(max = 440.dp)
                                    .verticalScroll(rememberScrollState()).padding(vertical = 4.dp)) {
                            val candidateId = preview.incomingSmsId
                            if (spamView) {
                                if (candidateId != null) DropdownMenuItem(text = { Text(stringResource(R.string.polish_restore_latest_spam)) }, onClick = {
                                    menuKey = null
                                    onRestoreSpam(candidateId)
                                })
                            } else {
                                val eligible by produceState(false, menuKey, preview.address, candidateId, contactsGranted) {
                                    value = menuKey == preview.key && contactsGranted && candidateId != null &&
                                        !preview.knownContact && com.example.data.sms.SpamCandidateWorkflow.isEligible(context, preview.address)
                                }
                                val trashLabel = stringResource(R.string.audit_trash)
                                val readLabel = stringResource(R.string.audit_mark_read)
                                val unreadLabel = stringResource(R.string.audit_mark_unread)
                                val movedAction = stringResource(R.string.privacy_move_contact)
                                val actions = buildList {
                                    fun addAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, run: () -> Unit) {
                                        add(ConversationAction(label, icon) { menuKey = null; run() })
                                    }
                                    if (eligible && !preview.knownContact && candidateId != null) {
                                        addAction("Spam candidate", Icons.Default.Warning) {
                                            context.startActivity(SpamCandidateActivity.intent(context, candidateId, fromNotification = false))
                                        }
                                    }
                                    addAction(if (preview.key in organization.pinned) "Unpin" else "Pin", Icons.Default.PushPin) {
                                        pendingPinnedConversation = preview.key.takeUnless { it in organization.pinned }
                                        onFlag(preview.address, ConversationFlag.PINNED)
                                    }
                                    val muted = organization.isMuted(preview.key, minute * 60_000L)
                                    addAction(if (muted) "Unmute" else "Mute", Icons.Default.NotificationsOff) {
                                        if (muted) onMute(preview.address, 0) else muteAddress = preview.address
                                    }
                                    addAction(if (preview.key in organization.archived) "Restore" else "Archive", Icons.Default.Archive) {
                                        onFlag(preview.address, ConversationFlag.ARCHIVED)
                                    }
                                    addAction("Select conversations", Icons.Default.Checklist) { selecting = true; toggle(preview) }
                                    onMoveToMoved?.let { move ->
                                        addAction(movedAction, Icons.Default.Lock) { move(preview.address) }
                                    }
                                    addAction("Move to category", Icons.Default.Label) { moveAddresses = listOf(preview.address) }
                                    addAction(trashLabel, Icons.Default.DeleteOutline) { trashAddresses = listOf(preview.address) }
                                    if (preview.unread) addAction(readLabel, Icons.Default.Done) { onRead(preview.address) }
                                    else addAction(unreadLabel, Icons.Default.MarkEmailUnread) { onUnread(preview.address) }
                                }
                                if (iconMenus) {
                                    Row(Modifier.widthIn(max = 288.dp).horizontalScroll(rememberScrollState())) {
                                        actions.forEach { action ->
                                            IconButton(onClick = action.run) { Icon(action.icon, action.label) }
                                        }
                                    }
                                } else actions.forEach { action ->
                                    DropdownMenuItem(text = { Text(action.label) },
                                        leadingIcon = { Icon(action.icon, null) }, onClick = action.run)
                                }
                            }
                                }
                            }
                        }
                    }
                    }
                    HorizontalDivider(Modifier.padding(start = 72.dp))
                }
            }
        }
    }
    trashAddresses?.let { addresses ->
        var wholeHistory by remember(addresses) { mutableStateOf(false) }
        AlertDialog(onDismissRequest = { trashAddresses = null }, title = { Text(stringResource(R.string.audit_trash)) },
            text = {
                Column {
                    Text(stringResource(R.string.audit_selected_trash, addresses.size))
                    Row(
                        Modifier.toggleable(value = wholeHistory, role = Role.Checkbox, onValueChange = { wholeHistory = it }),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(wholeHistory, onCheckedChange = null)
                        Text(stringResource(R.string.audit_trash_history_option))
                    }
                }
            },
            confirmButton = { TextButton(onClick = {
                trashAddresses = null
                clearSelection()
                onDelete(addresses, wholeHistory)
            }) { Text(stringResource(if (wholeHistory) R.string.audit_trash_history else R.string.audit_trash_latest_messages)) } },
            dismissButton = { TextButton(onClick = { trashAddresses = null }) { Text(stringResource(R.string.tutorial_cancel)) } }
        )
    }
    moveAddresses?.let { addresses ->
        val category = moveCategory
        if (category == null) {
            val allowed = remember(categories) { categories.map { it.id }.toSet() }
            CategoryPicker(hierarchy, categoryNavigation, null, counts, { moveAddresses = null }, { id ->
                if (id == null) {
                    moveAddresses = null
                    clearSelection()
                    onMove(addresses, null, com.example.domain.CategoryScope.ALL)
                } else moveCategory = categories.firstOrNull { it.id == id }
            }, allowed = allowed)
        } else {
            fun applyMove(scope: com.example.domain.CategoryScope) {
                moveCategory = null
                moveAddresses = null
                clearSelection()
                onMove(addresses, category.id, scope)
            }
            AlertDialog(
                onDismissRequest = { moveCategory = null },
                title = { Text(stringResource(R.string.polish_move_category, category.name)) },
                text = {
                    Column {
                        Text(stringResource(R.string.polish_choose_scope))
                        TextButton(onClick = { applyMove(com.example.domain.CategoryScope.FUTURE) }) { Text(stringResource(R.string.polish_future_only)) }
                        TextButton(onClick = { applyMove(com.example.domain.CategoryScope.ALL) }) { Text(stringResource(R.string.polish_existing_future)) }
                    }
                },
                confirmButton = { TextButton(onClick = { applyMove(com.example.domain.CategoryScope.EXISTING) }) { Text(stringResource(R.string.polish_move_existing)) } },
                dismissButton = { BackIconButton(onClick = { moveCategory = null }) }
            )
        }
    }
}

private data class RankedConversations(
    val filter: CategoryFilter,
    val pinned: Set<String>,
    val rows: List<ConversationPreview>
)

private data class FilterRemoval(val label: String, val clear: () -> CategoryFilter)

private val categoryFilterSaver = Saver<CategoryFilter, String>(
    save = { Json.encodeToString(it) },
    restore = { runCatching { Json.decodeFromString<CategoryFilter>(it) }.getOrNull() }
)

private class ConversationPopupPosition(private val touch: Offset, private val margin: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize
    ): IntOffset {
        val maxX = (windowSize.width - popupContentSize.width - margin).coerceAtLeast(margin)
        val maxY = (windowSize.height - popupContentSize.height - margin).coerceAtLeast(margin)
        val x = anchorBounds.left + touch.x.roundToInt()
        val y = anchorBounds.top + touch.y.roundToInt()
        val top = when {
            y + margin <= maxY -> y + margin
            y - margin - popupContentSize.height >= margin -> y - margin - popupContentSize.height
            else -> y
        }
        return IntOffset(x.coerceIn(margin, maxX), top.coerceIn(margin, maxY))
    }
}

private data class ConversationAction(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val run: () -> Unit)

