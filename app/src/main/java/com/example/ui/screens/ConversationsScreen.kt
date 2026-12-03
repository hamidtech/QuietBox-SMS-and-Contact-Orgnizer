package com.example.ui.screens

import com.example.ui.components.QuietBoxArtwork
import com.example.ui.components.QuietBoxSearch
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.BuildConfig
import android.net.Uri
import android.widget.Toast
import androidx.compose.material.icons.outlined.FileDownload
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.example.ui.components.SpamCandidateActivity
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.material.icons.filled.Group
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CategoryColor
import com.example.domain.SmsCategory
import com.example.ui.components.ContactAvatar
import com.example.ui.components.SmsAccessGuide
import com.example.ui.components.SmsNotificationAccess

import com.example.ui.ConversationIndex
import com.example.ui.ConversationPreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
    onMove: (List<String>, String?, Boolean) -> Unit,
    onExport: suspend (Uri, List<ConversationPreview>) -> Unit,
    drafts: Map<String, String>,
    palette: ChipPalette,
    defaultSearch: SearchMatch,
    iconMenus: Boolean,
    contactsGranted: Boolean,
    onContactsPermission: () -> Unit,
    onCleanup: () -> Unit,
    onGroups: () -> Unit,
    organization: ConversationOrganization,
    onFlag: (String, ConversationFlag) -> Unit,
    onUnread: (String) -> Unit,
    categories: List<SmsCategory>,
    canRead: Boolean,
    isDefault: Boolean,
    onPermissionResult: () -> Unit,
    onOpenChat: (String, Boolean) -> Unit,
    onRestoreSpam: (Long) -> Unit,
    onSettings: () -> Unit
) {
    val role = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { onPermissionResult() }
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { onPermissionResult() }
    var search by rememberSaveable { mutableStateOf("") }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    val searchFocus = remember { FocusRequester() }
    fun closeSearch() {
        searchOpen = false
        search = ""
    }
    BackHandler(searchOpen) { closeSearch() }
    var categoryId by rememberSaveable(categoryAtLaunch) { mutableStateOf(categoryAtLaunch) }
    val selectedId = categoryId?.takeIf { id -> id == "spam" || categories.any { it.id == id } }
    val query = search.trim()
    var mode by rememberSaveable(defaultSearch) { mutableStateOf(defaultSearch) }
    val invalidSearch = remember(query, mode) { !MessageSearch(query, mode).valid }
    val request = ConversationSearch(index, selectedId, query, mode)
    val searched by produceState<Pair<ConversationSearch, List<ConversationPreview>>?>(null, request) {
        if (query.isNotEmpty() && index != null && !invalidSearch) {
            delay(120)
            value = request to withContext(Dispatchers.Default) { index.search(selectedId, query, mode) }
        }
    }
    val categoryPreviews = when {
        invalidSearch -> emptyList()
        query.isEmpty() -> index?.previews(selectedId)
        else -> searched?.takeIf { it.first == request }?.second
    }
    var archive by rememberSaveable { mutableStateOf(false) }
    var unreadOnly by rememberSaveable(unreadAtLaunch) { mutableStateOf(unreadAtLaunch) }
    var contactFilter by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var requestedContactFilter by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val context = LocalContext.current
    val contactsPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onContactsPermission()
        if (granted && requestedContactFilter != null) {
            categoryId = null
            unreadOnly = false
            archive = false
            contactFilter = requestedContactFilter
        }
        requestedContactFilter = null
    }
    LaunchedEffect(contactsGranted) { if (!contactsGranted) contactFilter = null }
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
    val counts = remember(index, categories, organization.archived, archive) {
        (listOf(null, "spam") + categories.map { it.id }).associateWith { id ->
            index?.previews(id).orEmpty().sumOf {
                if ((it.key in organization.archived) == archive) it.unreadCount else 0
            }
        }
    }
    val contactCounts = remember(index, organization.archived, archive) {
        index?.previews(null).orEmpty().filter { (it.key in organization.archived) == archive }
            .groupingBy { it.knownContact }.fold(0) { count, row -> count + row.unreadCount }
    }
    var menuKey by remember { mutableStateOf<String?>(null) }
    val previews = remember(categoryPreviews, organization.archived, organization.pinned, archive, unreadOnly, contactFilter, selectedId) {
        categoryPreviews?.filter {
            (selectedId == "spam" || (it.key in organization.archived) == archive) && (!unreadOnly || it.unread) &&
                (contactFilter == null || it.knownContact == contactFilter)
        }?.let { rows -> if (organization.pinned.isEmpty()) rows else rows.sortedByDescending { it.key in organization.pinned } }
    }

    val unmatchedDrafts = remember(index, drafts, selectedId, unreadOnly, contactFilter, archive, query, mode) {
        if (index == null || selectedId != null || unreadOnly || contactFilter != null || archive) emptyMap()
        else {
            val matcher = MessageSearch(query, mode)
            drafts.filter { (address, body) ->
                !index.containsThread(address) && matcher.valid && (matcher.matches(address) || matcher.matches(body))
            }
        }
    }

    val exportPreview = if (BuildConfig.QUIETBOX_PREVIEW) {
        rememberConversationExport(canRead && isDefault, onExport)
    } else null

    Column(Modifier.fillMaxSize()) {
        if (selecting) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${selected.size} selected", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { selected = selected + previews.orEmpty().associateBy { it.key } }) { Text("Select all") }
                TextButton(onClick = { moveAddresses = selected.values.map { it.address } }, enabled = selected.isNotEmpty()) { Text("Move") }
                TextButton(onClick = { trashAddresses = selected.values.map { it.address } }, enabled = selected.isNotEmpty()) { Text("Delete") }
                TextButton(onClick = ::clearSelection) { Text("Done") }
            }
            if (exportPreview != null) {
                TextButton(
                    onClick = { exportPreview(selected.values.toList()) },
                    modifier = Modifier.align(Alignment.End).padding(end = 12.dp),
                    enabled = selected.isNotEmpty() && canRead && isDefault
                ) {
                    Icon(Icons.Outlined.FileDownload, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.qb_preview_export))
                }
            }
        } else TopAppBar(
            title = { Text(stringResource(R.string.app_name), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            windowInsets = WindowInsets(0, 0, 0, 0),
            actions = {
                if (canRead && isDefault) {
                    IconButton(onClick = { if (searchOpen) closeSearch() else searchOpen = true }) {
                        Icon(if (searchOpen) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = stringResource(if (searchOpen) R.string.qb_close_search else R.string.qb_search_inbox))
                    }
                    IconButton(onClick = onGroups) {
                        Icon(Icons.Default.Group, contentDescription = "Local SMS groups")
                    }
                    IconButton(onClick = onCleanup) {
                        Icon(painterResource(R.drawable.qb_feature_cleanup), contentDescription = stringResource(R.string.qb_cleanup))
                    }
                    IconButton(onClick = { onOpenChat("", false) }) {
                        Icon(Icons.Default.Add, contentDescription = "New message")
                    }
                }
                IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, contentDescription = "Settings") }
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
            QuietBoxSearch(search, { search = it }, stringResource(R.string.qb_search_inbox), Modifier.weight(1f),
                error = if (invalidSearch) stringResource(R.string.qb_bad_regex) else null,
                focusRequester = searchFocus)
            SearchModeMenu(mode) { mode = it }
            LaunchedEffect(Unit) { searchFocus.requestFocus() }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                InboxChip(stringResource(R.string.qb_all), selectedId == null && !unreadOnly && !archive && contactFilter == null,
                    palette, CategoryColor.BLUE, {
                        categoryId = null
                        unreadOnly = false
                        archive = false
                        contactFilter = null
                    }, counts[null] ?: 0)
            }
            item {
                InboxChip(stringResource(R.string.qb_unread), unreadOnly, palette, CategoryColor.BLUE, {
                    categoryId = null
                    archive = false
                    contactFilter = null
                    unreadOnly = true
                }, counts[null] ?: 0)
            }
            items(listOf(true, false)) { known ->
                InboxChip(if (known) stringResource(R.string.qb_contacts) else stringResource(R.string.qb_non_contacts), contactFilter == known, palette, CategoryColor.BLUE, {
                    if (!contactsGranted) {
                        requestedContactFilter = known
                        requestOrOpenPermissionSettings(context, Manifest.permission.READ_CONTACTS) {
                            contactsPermission.launch(Manifest.permission.READ_CONTACTS)
                        }
                    } else {
                        categoryId = null
                        unreadOnly = false
                        archive = false
                        contactFilter = known
                    }
                }, if (contactsGranted) contactCounts[known] ?: 0 else 0,
                    icon = if (known) R.drawable.qb_feature_contacts else null)
            }
            item {
                InboxChip("Spam", selectedId == "spam", palette, CategoryColor.AMBER, {
                    categoryId = "spam"
                    unreadOnly = false
                    contactFilter = null
                    archive = false
                }, counts["spam"] ?: 0, icon = categoryFeatureIcon("spam"))
            }
            items(categories, key = { it.id }) { category ->
                InboxChip(category.name, selectedId == category.id, palette, category.color, {
                    categoryId = category.id
                    unreadOnly = false
                    contactFilter = null
                    archive = false
                }, counts[category.id] ?: 0, icon = categoryFeatureIcon(category.id))
            }
            item {
                InboxChip("Archived", archive, palette, CategoryColor.BLUE, {
                    categoryId = null
                    unreadOnly = false
                    contactFilter = null
                    archive = !archive
                }, icon = R.drawable.qb_feature_archive)
            }
        }
        if (invalidSearch) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                TextButton(onClick = { search = "" }) { Text(stringResource(R.string.qb_reset_search)) }
            }
        } else if (previews == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(28.dp))
            }
        } else if (previews.isEmpty() && unmatchedDrafts.isEmpty()) {
            val emptyInbox = search.isBlank() && selectedId == null && !archive && !unreadOnly && contactFilter == null
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (emptyInbox) {
                        QuietBoxArtwork(R.drawable.ill_empty_inbox, R.drawable.ill_empty_inbox_dark, Modifier.size(132.dp))
                    } else {
                        QuietBoxArtwork(R.drawable.ill_empty_search, R.drawable.ill_empty_search_dark, Modifier.size(132.dp))
                    }
                    Text(stringResource(if (emptyInbox) R.string.qb_no_conversations else R.string.qb_no_matches))
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxWidth()) {
                items(unmatchedDrafts.entries.toList(), key = { "draft:" + it.key }) { (address, draft) ->
                    ListItem(
                        headlineContent = { Text(address) },
                        supportingContent = {
                            Text("Draft · $draft", color = MaterialTheme.colorScheme.primary,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        modifier = Modifier.combinedClickable(enabled = !selecting, onClick = { onOpenChat(address, false) })
                    )
                }
                items(previews, key = { it.key }) { preview ->
                    val spamView = selectedId == "spam"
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
                    Box {
                    SwipeToDismissBox(
                        state = state,
                        enableDismissFromStartToEnd = !selecting && !spamView && startToEnd != InboxSwipe.OFF && (startToEnd != InboxSwipe.READ || preview.incomingSmsId != null),
                        enableDismissFromEndToStart = !selecting && !spamView && endToStart != InboxSwipe.OFF && (endToStart != InboxSwipe.READ || preview.incomingSmsId != null),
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
                        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).then(
                            if (selecting) Modifier.toggleable(
                                value = preview.key in selected, role = Role.Checkbox, onValueChange = { toggle(preview) }
                            ) else Modifier.pointerInput(preview.key) {
                                awaitEachGesture { touch = awaitFirstDown(requireUnconsumed = false).position }
                            }.combinedClickable(
                                onClick = { onOpenChat(preview.address, spamView) },
                                onLongClick = { menuKey = preview.key },
                                onLongClickLabel = "Conversation options"
                            )
                        )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selecting) Checkbox(checked = preview.key in selected, onCheckedChange = null)
                        else ContactAvatar(
                            preview.name, preview.photoUri, Modifier.size(44.dp)
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(preview.name, Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.titleSmall.copy(textDirection = com.example.ui.components.contactTextDirection(preview.name),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Left),
                                    fontWeight = if (preview.unread) FontWeight.Bold else FontWeight.Medium)
                                if (preview.key in organization.pinned) Icon(Icons.Default.PushPin, "Pinned",
                                    Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                preview.categoryIds.take(2).forEach { id ->
                                    Icon(painterResource(categoryFeatureIcon(id)), categories.firstOrNull { it.id == id }?.name ?: "Spam",
                                        Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            val draft = drafts[preview.key].takeUnless { spamView }
                            val snippet = if (draft.isNullOrBlank()) preview.body else "Draft · $draft"
                            Text(snippet.lineSequence().joinToString(" "), maxLines = 1,
                                overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium,
                                color = if (draft.isNullOrBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary)
                        }
                        Column(Modifier.align(Alignment.Bottom), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (preview.unread) Badge(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.semantics { contentDescription = "${preview.unreadCount} unread messages" }
                            ) { Text(preview.unreadCount.toString()) }
                            Text(android.text.format.DateUtils.getRelativeTimeSpanString(
                                preview.time, maxOf(minute * 60_000, System.currentTimeMillis()), android.text.format.DateUtils.MINUTE_IN_MILLIS
                            ).toString(), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    }
                    if (menuKey == preview.key) {
                        val margin = with(androidx.compose.ui.platform.LocalDensity.current) { 8.dp.roundToPx() }
                        val position = remember(touch, margin) { ConversationPopupPosition(touch, margin) }
                        Popup(position, onDismissRequest = { menuKey = null }, properties = PopupProperties(focusable = true)) {
                            Surface(shape = MaterialTheme.shapes.medium, tonalElevation = 4.dp, shadowElevation = 6.dp) {
                                Column(Modifier.widthIn(min = 160.dp, max = 320.dp).heightIn(max = 440.dp)
                                    .verticalScroll(rememberScrollState()).padding(vertical = 4.dp)) {
                            val candidateId = preview.incomingSmsId
                            if (spamView) {
                                if (candidateId != null) DropdownMenuItem(text = { Text("Restore latest spam message") }, onClick = {
                                    menuKey = null
                                    onRestoreSpam(candidateId)
                                })
                            } else {
                                val eligible by produceState(false, menuKey, preview.address, candidateId, contactsGranted) {
                                    value = menuKey == preview.key && contactsGranted && candidateId != null &&
                                        !preview.knownContact && com.example.data.sms.SpamCandidateWorkflow.isEligible(context, preview.address)
                                }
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
                                        onFlag(preview.address, ConversationFlag.PINNED)
                                    }
                                    addAction(if (preview.key in organization.muted) "Unmute" else "Mute", Icons.Default.NotificationsOff) {
                                        onFlag(preview.address, ConversationFlag.MUTED)
                                    }
                                    addAction(if (preview.key in organization.archived) "Restore" else "Archive", Icons.Default.Archive) {
                                        onFlag(preview.address, ConversationFlag.ARCHIVED)
                                    }
                                    addAction("Select conversations", Icons.Default.Checklist) { selecting = true; toggle(preview) }
                                    addAction("Move to category", Icons.Default.Label) { moveAddresses = listOf(preview.address) }
                                    addAction("Delete…", Icons.Default.DeleteOutline) { trashAddresses = listOf(preview.address) }
                                    if (preview.unread) addAction("Mark read", Icons.Default.Done) { onRead(preview.address) }
                                    else addAction("Mark unread", Icons.Default.MarkEmailUnread) { onUnread(preview.address) }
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
        AlertDialog(onDismissRequest = { trashAddresses = null }, title = { Text("Move to Trash") },
            text = {
                Column {
                    Text("${addresses.size} conversations selected. Undo is available for five minutes.")
                    Row(
                        Modifier.toggleable(value = wholeHistory, role = Role.Checkbox, onValueChange = { wholeHistory = it }),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(wholeHistory, onCheckedChange = null)
                        Text("Include the whole conversation history")
                    }
                }
            },
            confirmButton = { TextButton(onClick = {
                trashAddresses = null
                clearSelection()
                onDelete(addresses, wholeHistory)
            }) { Text(if (wholeHistory) "Move entire history to Trash" else "Move latest messages to Trash") } },
            dismissButton = { TextButton(onClick = { trashAddresses = null }) { Text("Cancel") } }
        )
    }
    moveAddresses?.let { addresses ->
        val category = moveCategory
        if (category == null) AlertDialog(
            onDismissRequest = { moveAddresses = null },
            title = { Text("Move to category") },
            text = {
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    item { TextButton(onClick = {
                        moveAddresses = null
                        clearSelection()
                        onMove(addresses, null, false)
                    }) { Text("Automatic") } }
                    items(categories, key = { it.id }) { option ->
                        TextButton(onClick = { moveCategory = option }) { Text(option.name) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { moveAddresses = null }) { Text("Cancel") } }
        ) else {
            fun applyMove(asRule: Boolean) {
                moveCategory = null
                moveAddresses = null
                clearSelection()
                onMove(addresses, category.id, asRule)
            }
            AlertDialog(
                onDismissRequest = { moveCategory = null },
                title = { Text("Move to ${category.name}") },
                text = {
                    Column {
                        Text("A sender rule also puts future messages from these senders in this category.")
                        TextButton(onClick = { applyMove(true) }) { Text("Create sender rule") }
                    }
                },
                confirmButton = { TextButton(onClick = { applyMove(false) }) { Text("Move existing messages") } },
                dismissButton = { TextButton(onClick = { moveCategory = null }) { Text("Back") } }
            )
        }
    }
}

private data class ConversationSearch(val index: ConversationIndex?, val category: String?, val query: String, val mode: SearchMatch)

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


@Composable
private fun rememberConversationExport(
    smsAccess: Boolean,
    onExport: suspend (Uri, List<ConversationPreview>) -> Unit
): (List<ConversationPreview>) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmation by remember { mutableStateOf<List<ConversationPreview>?>(null) }
    var pending by remember { mutableStateOf<List<ConversationPreview>?>(null) }
    var saving by remember { mutableStateOf(false) }
    val saveDocument = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val chats = pending
        pending = null
        if (uri != null && !chats.isNullOrEmpty()) {
            saving = true
            scope.launch {
                val result = try {
                    onExport(uri, chats)
                    R.string.qb_preview_export_saved
                } catch (e: CancellationException) {
                    throw e
                } catch (_: java.io.IOException) {
                    R.string.qb_preview_export_failed
                } catch (_: SecurityException) {
                    R.string.qb_preview_export_failed
                } finally {
                    saving = false
                }
                Toast.makeText(context, result, Toast.LENGTH_LONG).show()
            }
        }
    }
    confirmation?.let { chats ->
        AlertDialog(
            onDismissRequest = { confirmation = null },
            title = { Text(stringResource(R.string.qb_preview_export)) },
            text = { Text(stringResource(R.string.qb_preview_export_disclosure)) },
            confirmButton = {
                TextButton(
                    enabled = smsAccess,
                    onClick = {
                        confirmation = null
                        pending = chats
                        saveDocument.launch("QuietBox-selected-chats.json")
                    }
                ) { Text(stringResource(R.string.qb_preview_export_save)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmation = null }) { Text(stringResource(android.R.string.cancel)) }
            }
        )
    }
    return { chats -> if (smsAccess && !saving && pending == null) confirmation = chats }
}
