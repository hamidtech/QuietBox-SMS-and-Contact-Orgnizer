package com.example.ui.components

import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import com.example.domain.MessageSearch
import com.example.domain.SearchMatch

import android.provider.Telephony
import android.text.format.DateFormat
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import com.example.domain.VerificationCode
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.clickable
import com.example.domain.SmsReply
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material.icons.outlined.StarBorder
import com.example.ui.screens.dialNumber
import com.example.ui.screens.ChatNotificationScope
import com.example.ui.screens.ChatNotificationSettings
import com.example.ui.screens.SettingsLink
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.AddReaction
import androidx.compose.foundation.BorderStroke
import com.example.util.SensitiveClipboard
import com.example.domain.ChatOptions
import com.example.domain.ReactionGesture
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.data.sms.DeviceSms
import com.example.data.sms.DeviceSmsMessage
import com.example.domain.DeviceContact
import com.example.domain.SmsReaction
import com.example.data.sms.ScheduledSms
import com.example.data.sms.ScheduledSmsStatus
import java.util.Date
import kotlinx.coroutines.launch
import kotlinx.coroutines.ensureActive

data class ChatReadingPosition(val messageId: Long, val offset: Int)

data class SmsClassificationExplanation(
    val reason: String?,
    val rule: String?,
    val senderCategories: List<String>,
    val manualCategory: String?,
    val intent: String?,
    val installedCatalogVersion: Int?
)
private data class PendingComposerSend(val targets: List<String>, val body: String, val line: Int?, val keepGroup: Boolean)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SmsComposer(
    initialRecipient: String,
    initialBody: String,
    onBodyChange: (String) -> Unit,
    newDraftRecipient: String,
    onNewDraftRecipient: (String) -> Unit,
    onSwitchRecipient: (String) -> Unit,
    onQuoteTo: (String, String) -> Unit,
    onContactsPermission: () -> Unit,
    history: List<DeviceSmsMessage>,
    historyLoading: Boolean,
    historyHasOlder: Boolean = false,
    onLoadOlderHistory: () -> Unit = {},
    onLoadFullHistory: () -> Unit = {},
    readOnly: Boolean = false,
    onRestoreSpam: ((Long) -> Unit)? = null,
    contacts: List<DeviceContact>,
    recentRecipients: List<Pair<String, String>>,
    groupTargets: List<String>,
    onPickGroupRecipients: (List<String>) -> Unit,
    onSendGroup: (List<String>, String, Int?, Boolean, (Set<String>) -> Unit) -> Unit,
    sending: Boolean,
    error: String?,
    requestedOptions: ChatOptions,
    defaultSearch: SearchMatch,
    starred: Set<Long>,
    onVisibleMessages: (Set<Long>) -> Unit,
    onStar: (Long) -> Unit,
    onDelete: (DeviceSmsMessage) -> Unit,
    onSend: (String, String, Int?, (Long) -> Unit) -> Unit,
    onReact: (DeviceSmsMessage, SmsReaction, Int?) -> Unit,
    onRetry: (DeviceSmsMessage, Int?) -> Unit,
    onForward: (String) -> Unit,
    scheduled: List<ScheduledSms>,
    onSchedule: (String, String, Long, Int?, (String) -> Unit) -> Unit,
    onCancelScheduled: (ScheduledSms) -> Unit,
    onEditScheduled: (ScheduledSms, String, Long, Int?) -> Unit = { _, _, _, _ -> },
    onSendScheduledNow: (ScheduledSms) -> Unit = {},
    readingPosition: ChatReadingPosition? = null,
    onReadingPosition: (String, ChatReadingPosition) -> Unit = { _, _ -> },
    onDeleteSelected: (List<DeviceSmsMessage>) -> Unit = {},
    onAssignCategory: ((DeviceSmsMessage) -> Unit)? = null,
    onCategorizeSender: ((String) -> Unit)? = null,
    explainClassification: (suspend (DeviceSmsMessage) -> SmsClassificationExplanation?)? = null,
    simPreference: com.example.domain.SimPreference = com.example.domain.SimPreference(),
    onSimPreference: (String, com.example.domain.SimPreference) -> Unit = { _, _ -> },
    focusOnOpen: Boolean = false,
    onFocusConsumed: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val motionEnabled = rememberQuietBoxMotionEnabled()
    val options = if (motionEnabled) requestedOptions else requestedOptions.copy(messageMotion = false, reactionMotion = false)
    val recipient = initialRecipient.ifBlank { newDraftRecipient }
    var keepGroup by rememberSaveable { mutableStateOf(false) }
    var pickRecipients by rememberSaveable { mutableStateOf(false) }
    var confirmGroup by rememberSaveable { mutableStateOf(false) }
    val isGroup = initialRecipient.isBlank() && groupTargets.size > 1
    if (pickRecipients) RecipientPicker(contacts, recentRecipients,
        if (isGroup) groupTargets else listOf(recipient).filter(DeviceSms::canSendTo),
        onContactsPermission, onDismiss = { pickRecipients = false }) { targets ->
        onPickGroupRecipients(targets)
        pickRecipients = false
    }

    val body = initialBody
    val replyDraft = remember(body) { SmsReply.draft(body) }
    val draftText = replyDraft?.message ?: body
    val focus = remember { FocusRequester() }
    val contact = remember(contacts, initialRecipient) {
        val key = DeviceSms.numberKey(initialRecipient)
        key.takeIf(String::isNotBlank)?.let { number ->
            contacts.filter { contact -> contact.phones.any { DeviceSms.numberKey(it) == number } }
                .maxWithOrNull(compareBy<DeviceContact> { it.isStarred }.thenBy { it.photoUri != null })
        }
    }
    val list = rememberLazyListState()
    var positioned by remember(recipient, readOnly) { mutableStateOf(false) }
    var initialUnreadId by remember(recipient, readOnly) { mutableStateOf<Long?>(null) }
    val scope = rememberCoroutineScope()
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(searchOpen, historyHasOlder) {
        if (searchOpen && historyHasOlder) onLoadFullHistory()
    }
    var starredOnly by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    var contentFilter by rememberSaveable { mutableStateOf(ChatContentFilter.ALL) }
    var fromDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var untilDay by rememberSaveable { mutableStateOf<Long?>(null) }
    fun clearSearchFilters() {
        search = ""
        contentFilter = ChatContentFilter.ALL
        fromDay = null
        untilDay = null
    }
    val filtering = search.isNotBlank() || starredOnly || contentFilter != ChatContentFilter.ALL ||
        fromDay != null || untilDay != null
    val currentScheduled by rememberUpdatedState(if (filtering || readOnly) emptyList() else scheduled)
    val currentFiltering by rememberUpdatedState(filtering)
    var scheduledToReveal by remember(recipient) { mutableStateOf<String?>(null) }
    var sentMessageToReveal by rememberSaveable { mutableStateOf<Long?>(null) }
    val reactionModel by produceState<ChatReactionIndex?>(null, history) {
        val updated = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { indexChatReactions(history) }
        val latestIndex = currentScheduled.size
        val wasAtBottom = list.firstVisibleItemIndex < latestIndex ||
            (list.firstVisibleItemIndex == latestIndex && list.firstVisibleItemScrollOffset == 0)
        val newLatest = updated.messages.firstOrNull()?.id
        if (positioned && wasAtBottom && !list.isScrollInProgress && !currentFiltering &&
            scheduledToReveal == null && sentMessageToReveal == null &&
            newLatest != null && newLatest != value?.messages?.firstOrNull()?.id
        ) {
            list.requestScrollToItem(latestIndex)
        }
        value = updated
    }
    val messages = reactionModel?.messages.orEmpty()
    val likes = reactionModel?.reactions.orEmpty()
    val unreadByBubble = reactionModel?.unreadByBubble.orEmpty()
    val unreadCount = remember(unreadByBubble, readOnly) { if (readOnly) 0 else unreadByBubble.values.sumOf { it.size } }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(recipient, historyLoading, reactionModel, positioned) {
        if (positioned || historyLoading || reactionModel == null) return@LaunchedEffect
        if (messages.isNotEmpty() && messages.none { message -> history.any { it.id == message.id } }) return@LaunchedEffect
        val firstUnread = if (readOnly) -1 else messages.indexOfLast { unreadByBubble[it.id].orEmpty().isNotEmpty() }
        val anchor = if (firstUnread >= 0) firstUnread else
            messages.indexOfFirst { it.id == readingPosition?.messageId }
        if (firstUnread >= 0) initialUnreadId = messages[firstUnread].id
        if (anchor >= 0) {
            val offset = if (firstUnread >= 0) 0 else readingPosition?.offset ?: 0
            list.scrollToItem(anchor + currentScheduled.size, offset.coerceAtLeast(0))
        }
        positioned = true
    }
    val currentVisibleCallback by rememberUpdatedState(onVisibleMessages)
    val currentUnreadByBubble by rememberUpdatedState(unreadByBubble)
    LaunchedEffect(lifecycle, list, recipient, readOnly, positioned) {
        if (readOnly || recipient.isBlank() || !positioned) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            snapshotFlow {
                val layout = list.layoutInfo
                if (list.isScrollInProgress) return@snapshotFlow emptySet()
                layout.visibleItemsInfo.asSequence()
                    .filter { item ->
                        val shown = minOf(item.offset + item.size, layout.viewportEndOffset) -
                            maxOf(item.offset, layout.viewportStartOffset)
                        val viewSize = layout.viewportEndOffset - layout.viewportStartOffset
                        shown > 0 && shown * 2 >= minOf(item.size, viewSize)
                    }
                    .mapNotNull { item -> item.key as? Long }
                    .flatMap { id -> currentUnreadByBubble[id].orEmpty().asSequence() }
                    .toSet()
            }.collect { ids -> if (ids.isNotEmpty()) currentVisibleCallback(ids) }
        }
    }
    val context = LocalContext.current
    var lines by remember(context) { mutableStateOf(DeviceSms.activeLines(context)) }
    var line by rememberSaveable(recipient) { mutableStateOf<Int?>(null) }
    val previousLine = history.firstOrNull {
        it.type == Telephony.Sms.MESSAGE_TYPE_SENT && it.subscriptionId != null
    }?.subscriptionId
    LaunchedEffect(recipient, simPreference) {
        line = simPreference.chosenLine(previousLine)
    }
    LaunchedEffect(recipient, historyLoading, simPreference) {
        if (!historyLoading && line == null && simPreference.mode == com.example.domain.SimMode.LAST_USED)
            line = previousLine
    }
    var lineMenu by remember { mutableStateOf(false) }
    val grantLines = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        lines = DeviceSms.activeLines(context)
        lineMenu = lines.isNotEmpty()
    }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        lines = DeviceSms.activeLines(context)
        // A selected SIM must remain explicit when unavailable; never silently switch it.
    }
    var numberMenu by remember { mutableStateOf(false) }
    var searchMode by rememberSaveable(defaultSearch) { mutableStateOf(defaultSearch) }
    val matcher = remember(search, searchMode) { MessageSearch(search, searchMode) }
    // Treat copied SMS text as sensitive even if it is not recognized as an OTP.
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    LaunchedEffect(focusOnOpen, recipient, historyLoading, readOnly) {
        if (focusOnOpen && !historyLoading && !readOnly && DeviceSms.canSendTo(recipient)) {
            androidx.compose.runtime.withFrameNanos { }
            try { focus.requestFocus(); keyboard?.show() }
            catch (_: IllegalStateException) { }
            onFocusConsumed()
        }
    }
    androidx.activity.compose.BackHandler(enabled = searchOpen) {
        searchOpen = false
        clearSearchFilters()
        keyboard?.hide()
    }
    val filterRequest = remember(messages, matcher, starredOnly, starred, contentFilter, fromDay, untilDay) { Any() }
    val matches by produceState<Pair<Any, List<DeviceSmsMessage>>?>(null, filterRequest) {
        if (!filtering || !matcher.valid) return@produceState
        val filtered = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            messages.filter {
                ensureActive()
                (!starredOnly || it.id in starred) && (search.isBlank() || matcher.matches(it.body)) &&
                    (fromDay?.let { start -> it.dateMillis >= start } ?: true) &&
                    (untilDay?.let { end -> it.dateMillis < end } ?: true) &&
                    contentFilter.matches(it.body)
            }
        }
        value = filterRequest to filtered
    }
    val filtered = matches?.takeIf { it.first === filterRequest }?.second
    val displayed = if (filtering) filtered.orEmpty() else messages
    var selectedIds by remember(recipient, readOnly) { mutableStateOf<Set<Long>>(emptySet()) }
    val selectedRows = remember(selectedIds, messages) { messages.filter { it.id in selectedIds }.asReversed() }
    val selecting = selectedIds.isNotEmpty()
    fun toggleMessage(id: Long) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }
    LaunchedEffect(messages) { selectedIds = selectedIds.intersect(messages.mapTo(hashSetOf()) { it.id }) }
    androidx.activity.compose.BackHandler(enabled = selecting) { selectedIds = emptySet() }
    var confirmDeleteSelection by remember { mutableStateOf(false) }
    if (confirmDeleteSelection) AlertDialog(
        onDismissRequest = { confirmDeleteSelection = false },
        title = { Text(stringResource(R.string.polish_trash_selected, selectedRows.size)) },
        text = { Text(stringResource(R.string.polish_trash_selected_detail)) },
        confirmButton = { TextButton(onClick = {
            confirmDeleteSelection = false
            onDeleteSelected(selectedRows)
            selectedIds = emptySet()
        }) { Text(stringResource(R.string.audit_trash)) } },
        dismissButton = { TextButton(onClick = { confirmDeleteSelection = false }) { Text(stringResource(R.string.tutorial_cancel)) } }
    )
    fun selectedText(): String = if (selectedRows.size == 1) selectedRows.single().body else
        selectedRows.joinToString("\n\n") { row ->
            val stamp = DateFormat.getDateFormat(context).format(Date(row.dateMillis)) +
                " " + DateFormat.getTimeFormat(context).format(Date(row.dateMillis))
            "${if (row.isIncoming) "From" else "To"}: ${row.address} · $stamp\n${row.body}"
        }
    var searchResultIndex by remember(search, searchMode, starredOnly, contentFilter, fromDay, untilDay) { mutableIntStateOf(0) }
    val visibleScheduled = if (filtering || readOnly) emptyList() else scheduled
    val rememberPosition by rememberUpdatedState(onReadingPosition)
    LaunchedEffect(list, recipient, positioned, filtering, readOnly) {
        if (!positioned || filtering || readOnly || recipient.isBlank()) return@LaunchedEffect
        snapshotFlow {
            if (list.isScrollInProgress) null else list.layoutInfo.visibleItemsInfo
                .firstOrNull { it.index == list.firstVisibleItemIndex && it.key is Long }
                ?.let { ChatReadingPosition(it.key as Long, list.firstVisibleItemScrollOffset) }
        }.collect { anchor -> if (anchor != null) rememberPosition(recipient, anchor) }
    }
    LaunchedEffect(sentMessageToReveal, displayed, visibleScheduled.size) {
        val sentId = sentMessageToReveal ?: return@LaunchedEffect
        val index = displayed.indexOfFirst { it.id == sentId }
        if (index >= 0) {
            list.requestScrollToItem(index + visibleScheduled.size)
            sentMessageToReveal = null
        }
    }
    LaunchedEffect(scheduledToReveal, visibleScheduled) {
        val id = scheduledToReveal ?: return@LaunchedEffect
        val index = visibleScheduled.indexOfFirst { it.id == id }
        if (index >= 0) {
            list.requestScrollToItem(index)
            scheduledToReveal = null
        }
    }
    var jumpTarget by remember(initialRecipient) { mutableStateOf<Long?>(null) }
    var highlighted by remember(initialRecipient) { mutableStateOf<Long?>(null) }
    var filterMenu by remember { mutableStateOf(false) }
    fun chooseDay(initial: Long?, onSelected: (Long, Long) -> Unit) {
        val date = java.util.Calendar.getInstance().apply { timeInMillis = initial ?: System.currentTimeMillis() }
        android.app.DatePickerDialog(context, { _, year, month, day ->
            val start = java.util.Calendar.getInstance().apply {
                clear(); set(year, month, day, 0, 0, 0)
            }
            val end = (start.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_MONTH, 1) }
            onSelected(start.timeInMillis, end.timeInMillis)
        }, date.get(java.util.Calendar.YEAR), date.get(java.util.Calendar.MONTH), date.get(java.util.Calendar.DAY_OF_MONTH)).show()
    }

    fun goToSearchResult(next: Int) {
        if (displayed.isEmpty()) return
        searchResultIndex = next.coerceIn(0, displayed.lastIndex)
        keyboard?.hide()
        jumpTarget = displayed[searchResultIndex].id
    }

    LaunchedEffect(jumpTarget, displayed, visibleScheduled.size) {
        val target = jumpTarget ?: return@LaunchedEffect
        val index = displayed.indexOfFirst { it.id == target }
        if (index >= 0) {
            val position = index + visibleScheduled.size
            if (options.messageMotion) list.animateScrollToItem(position) else list.scrollToItem(position)
            jumpTarget = null
            highlighted = target
        }
    }
    LaunchedEffect(highlighted) {
        if (highlighted != null) {
            kotlinx.coroutines.delay(1_500)
            highlighted = null
        }
    }
    val dates = DateFormat.getDateFormat(context)
    val times = DateFormat.getTimeFormat(context)
    val colors = MaterialTheme.colorScheme
    val today = remember { java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    } }
    val tomorrow = (today.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_YEAR, 1) }
    val shortDates = java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT)
    val canReply = initialRecipient.isBlank() || DeviceSms.canSendTo(recipient)
    val operator = remember(recipient) { com.example.domain.IranianMobileOperators.identify(recipient) }
    val smsLength = remember(body) { android.telephony.SmsMessage.calculateLength(body, false) }
    var delayedSend by remember(recipient) { mutableStateOf<PendingComposerSend?>(null) }
    var remainingDelay by remember { mutableIntStateOf(0) }
    val sendLatest by rememberUpdatedState(onSend)
    val sendGroupLatest by rememberUpdatedState(onSendGroup)
    fun submit(pending: PendingComposerSend) {
        if (pending.targets.size > 1) sendGroupLatest(pending.targets, pending.body, pending.line, pending.keepGroup) {
            keyboard?.hide()
        } else sendLatest(pending.targets.single(), pending.body, pending.line) { sentId ->
            search = ""
            starredOnly = false
            sentMessageToReveal = sentId
            if (simPreference.mode == com.example.domain.SimMode.ASK) line = null
        }
    }
    fun queueSend(pending: PendingComposerSend) {
        if (options.sendDelay.seconds == 0) submit(pending)
        else {
            remainingDelay = options.sendDelay.seconds
            delayedSend = pending
        }
    }
    LaunchedEffect(recipient, body, line, groupTargets) { delayedSend = null }
    androidx.lifecycle.compose.LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { delayedSend = null }
    LaunchedEffect(delayedSend) {
        val pending = delayedSend ?: return@LaunchedEffect
        while (remainingDelay > 0) {
            kotlinx.coroutines.delay(1000)
            remainingDelay--
        }
        if (delayedSend == pending && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            delayedSend = null
            submit(pending)
        }
    }
    val canSend = !sending && delayedSend == null &&
        (line != null || !simPreference.requiresExplicitLine() || isGroup) &&
        (line == null || lines.any { it.id == line }) &&
        (isGroup || DeviceSms.canSendTo(recipient.trim())) && draftText.isNotBlank()
    if (confirmGroup && isGroup) AlertDialog(
        onDismissRequest = { confirmGroup = false },
        title = { Text(stringResource(R.string.polish_send_group, groupTargets.size)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (keepGroup) "Each recipient gets a separate SMS. Review the sends in Group history."
                    else "Each recipient gets a separate SMS. Replies appear in their individual chats.")
                Text(draftText, maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                LazyColumn(Modifier.heightIn(max = 200.dp)) {
                    items(groupTargets.size) { index ->
                        Text(android.text.BidiFormatter.getInstance().unicodeWrap(groupTargets[index]),
                            Modifier.padding(vertical = 4.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                confirmGroup = false
                queueSend(PendingComposerSend(groupTargets.toList(), body, line, keepGroup))
            }) { Text(stringResource(R.string.audit_send_sms)) }
        },
        dismissButton = { TextButton(onClick = { confirmGroup = false }) { Text(stringResource(R.string.tutorial_cancel)) } }
    )
    var addressDetails by rememberSaveable(recipient) { mutableStateOf(false) }
    var headerActions by rememberSaveable(recipient) { mutableStateOf(false) }
    var chooseCopyNumber by rememberSaveable(recipient) { mutableStateOf(false) }
    val contactNumbers = remember(contact?.phones, recipient) {
        (contact?.phones.orEmpty() + recipient).filter(String::isNotBlank).distinctBy(DeviceSms::numberKey)
    }
    val latestIncoming = remember(history, recipient) {
        val key = DeviceSms.numberKey(recipient)
        history.asSequence().filter { it.isIncoming && DeviceSms.numberKey(it.address) == key }
            .maxWithOrNull(compareBy(DeviceSmsMessage::dateMillis, DeviceSmsMessage::id))
    }
    fun copyHeaderNumber() {
        contactNumbers.singleOrNull()?.let { SensitiveClipboard.copy(context, it) }
            ?: run { chooseCopyNumber = contactNumbers.isNotEmpty() }
    }
    var alertScope by rememberSaveable(initialRecipient) { mutableStateOf<ChatNotificationScope?>(null) }
    alertScope?.let { scope ->
        ChatNotificationSettings(initialRecipient, scope, onDismiss = { alertScope = null })
    }
    if (addressDetails) ModalBottomSheet(onDismissRequest = { addressDetails = false }) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(contact?.displayName ?: stringResource(R.string.qb_number), style = MaterialTheme.typography.titleLarge)
            contactNumbers.forEach { number ->
                val display = android.text.BidiFormatter.getInstance().unicodeWrap(number)
                Text(display, Modifier.combinedClickable(
                    onLongClickLabel = stringResource(R.string.qb_header_copy),
                    onLongClick = { SensitiveClipboard.copy(context, number) },
                    onClick = { SensitiveClipboard.copy(context, number) }
                ).heightIn(min = 48.dp).wrapContentHeight())
                if (DeviceSms.canSendTo(number)) {
                    Row {
                        TextButton(onClick = { dialNumber(context, number) }) { Text(stringResource(R.string.qb_header_call)) }
                        TextButton(onClick = {
                            addressDetails = false
                            if (number != recipient) onSwitchRecipient(number)
                        }) { Text(stringResource(R.string.qb_message)) }
                    }
                }
            }
            if (DeviceSms.canSendTo(recipient)) {
                TextButton(onClick = { openContactEditor(context, contact, recipient) }) {
                    Text(stringResource(if (contact == null) R.string.qb_header_save else R.string.qb_header_edit))
                }
            }
            if (!readOnly) {
                SettingsLink(stringResource(R.string.qb_sms_policy_conversation), vector = Icons.Outlined.Notifications) {
                    addressDetails = false
                    alertScope = ChatNotificationScope.CONVERSATION
                }
                SettingsLink(stringResource(R.string.qb_sms_policy_sender), vector = Icons.Outlined.PersonOutline) {
                    addressDetails = false
                    alertScope = ChatNotificationScope.SENDER
                }
            }
        }
    }
    var showSchedule by rememberSaveable { mutableStateOf(false) }
    var pickSchedule by rememberSaveable { mutableStateOf(false) }
    if (pickSchedule) ScheduleSmsDialog(
        onDismiss = { pickSchedule = false },
        onPick = { time ->
            pickSchedule = false
            val scheduledBody = body
            onSchedule(recipient, scheduledBody, time, line) { id ->
                search = ""
                searchOpen = false
                starredOnly = false
                keyboard?.hide()
                scheduledToReveal = id
                if (simPreference.mode == com.example.domain.SimMode.ASK) line = null
            }
        }
    )

    // The activity's Scaffold applies the keyboard inset to this route.
    Surface(Modifier.fillMaxSize(), color = colors.surface) {
        Box {
        ChatWallpaperBackground(options, Modifier.matchParentSize())
        Column(Modifier.align(Alignment.TopCenter).widthIn(max = 720.dp).fillMaxWidth().fillMaxHeight()) {
            if (selecting) {
                MessageSelectionToolbar(selectedRows.size, selectedRows.isNotEmpty() &&
                    selectedRows.all { it.id in starred },
                    onClose = { selectedIds = emptySet() },
                    onCopy = { SensitiveClipboard.copy(context, selectedText()); selectedIds = emptySet() },
                    onStar = {
                        val allStarred = selectedRows.all { it.id in starred }
                        selectedRows.filter { if (allStarred) it.id in starred else it.id !in starred }.forEach { onStar(it.id) }
                        selectedIds = emptySet()
                    },
                    onDelete = { confirmDeleteSelection = true },
                    onForward = { val text = selectedText(); selectedIds = emptySet(); onForward(text) },
                    onShare = {
                        val share = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_TEXT, selectedText())
                        }
                        context.startActivity(android.content.Intent.createChooser(share, null))
                        selectedIds = emptySet()
                    }
                )
            } else Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(end = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BackIconButton(onClick = onDismiss, enabled = !sending)
                ContactAvatar(contact?.displayName, contact?.photoUri, Modifier.size(36.dp))
                Box(Modifier.weight(1f)) {
                    Text(
                        contact?.let {
                            if (operator == null) it.displayName else "${it.displayName} (${operator.badge})"
                        } ?: initialRecipient.ifBlank { "New message" },
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDirection = contactTextDirection(contact?.displayName.orEmpty())),
                        modifier = if (initialRecipient.isNotBlank()) Modifier.fillMaxWidth()
                            .heightIn(min = 48.dp).wrapContentHeight().combinedClickable(
                                onClick = { chooseCopyNumber = false; headerActions = !headerActions },
                                onLongClickLabel = stringResource(if (contactNumbers.size > 1) R.string.qb_number else R.string.qb_header_copy),
                                onLongClick = { headerActions = false; copyHeaderNumber() }
                            ) else Modifier
                    )
                    if (headerActions) HeaderFloatingMenu(onDismiss = { headerActions = false }) {
                        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            HeaderQuickAction(R.string.qb_header_copy, Icons.Outlined.ContentCopy,
                                enabled = contactNumbers.isNotEmpty()) {
                                headerActions = false
                                copyHeaderNumber()
                            }
                            if (!readOnly && onCategorizeSender != null) {
                                HeaderQuickAction(R.string.qb_header_category, Icons.Outlined.Category) {
                                    headerActions = false
                                    onCategorizeSender(recipient)
                                }
                            }
                            if (!readOnly && latestIncoming != null) {
                                HeaderQuickAction(R.string.qb_header_spam, Icons.Outlined.Report) {
                                    headerActions = false
                                    context.startActivity(SpamCandidateActivity.intent(context, latestIncoming.id,
                                        receivedAt = latestIncoming.dateMillis, fromNotification = false))
                                }
                            }
                        }
                    }
                    if (chooseCopyNumber) HeaderFloatingMenu(onDismiss = { chooseCopyNumber = false }) {
                        Column(Modifier.widthIn(min = 248.dp, max = 360.dp)
                            .heightIn(max = 320.dp).verticalScroll(rememberScrollState()).padding(vertical = 4.dp)) {
                        contactNumbers.forEach { number ->
                            val display = androidx.core.text.BidiFormatter.getInstance().unicodeWrap(number) ?: number
                            Row(
                                Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(display, Modifier.weight(1f).combinedClickable(
                                    onClickLabel = stringResource(R.string.qb_header_copy),
                                    onClick = {
                                        SensitiveClipboard.copy(context, number)
                                        chooseCopyNumber = false
                                    }
                                ).heightIn(min = 48.dp).wrapContentHeight(),
                                    style = MaterialTheme.typography.bodyMedium)
                                IconButton(onClick = { chooseCopyNumber = false; dialNumber(context, number) },
                                    enabled = DeviceSms.canSendTo(number)) {
                                    Icon(Icons.Outlined.Call, stringResource(R.string.qb_number_call, display))
                                }
                                IconButton(onClick = {
                                    chooseCopyNumber = false
                                    if (number != recipient) onSwitchRecipient(number)
                                }, enabled = DeviceSms.canSendTo(number)) {
                                    Icon(Icons.Outlined.ChatBubbleOutline, stringResource(R.string.qb_number_sms, display))
                                }
                                val linked = contact?.takeIf { saved ->
                                    saved.phones.any { DeviceSms.numberKey(it) == DeviceSms.numberKey(number) }
                                }
                                IconButton(onClick = {
                                    val saved = linked ?: return@IconButton
                                    chooseCopyNumber = false
                                    viewDeviceContact(context, saved)
                                }, enabled = linked != null) {
                                    Icon(Icons.Outlined.Contacts, stringResource(R.string.qb_number_contact, display))
                                }
                            }
                        }
                        }
                    }
                }
                if (initialRecipient.isNotBlank()) {
                    IconButton(onClick = { addressDetails = true }) {
                        Icon(Icons.Default.MoreVert, stringResource(R.string.qb_header_more))
                    }
                }
            }
            if (initialRecipient.isNotBlank() && !selecting) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
                        if (contact != null && contact.phones.distinctBy(DeviceSms::numberKey).size > 1) {
                            val byOperator = contact.phones.distinctBy(DeviceSms::numberKey).groupingBy {
                                com.example.domain.IranianMobileOperators.identify(it)?.badge
                            }.eachCount()
                            Box {
                                AssistChip(onClick = { numberMenu = true }, enabled = !sending, label = { Text(stringResource(R.string.qb_to_number, operator?.badge?.takeIf { byOperator[it] == 1 } ?: android.text.BidiFormatter.getInstance().unicodeWrap(recipient))) })
                                DropdownMenu(numberMenu, onDismissRequest = { numberMenu = false }) {
                                    contact.phones.distinctBy(DeviceSms::numberKey).forEach { number ->
                                        val allocation = com.example.domain.IranianMobileOperators.identify(number)
                                        DropdownMenuItem(text = {
                                            Column {
                                                if (allocation != null && byOperator[allocation.badge] == 1) {
                                                    Text(allocation.badge)
                                                } else {
                                                    Text(android.text.BidiFormatter.getInstance().unicodeWrap(number))
                                                    allocation?.let { Text(it.badge, style = MaterialTheme.typography.labelSmall) }
                                                }
                                            }
                                        }, onClick = { numberMenu = false; if (number != recipient) onSwitchRecipient(number) })
                                    }
                                }
                            }
                        }
                    }
                    FilledTonalIconToggleButton(
                        checked = searchOpen,
                        onCheckedChange = { searchOpen = it; if (!it) search = "" }
                    ) {
                        Icon(Icons.Default.Search, stringResource(R.string.qb_search_chat))
                    }
                    FilledTonalIconToggleButton(
                        checked = starredOnly,
                        onCheckedChange = { starredOnly = it }
                    ) {
                        Icon(if (starredOnly) Icons.Default.Star else Icons.Outlined.StarBorder,
                            stringResource(R.string.qb_chat_starred))
                    }
                }
            }
            HorizontalDivider(color = colors.outlineVariant)
            if (initialRecipient.isBlank()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!isGroup) QuietBoxFormInput(
                        recipient, onNewDraftRecipient, stringResource(R.string.qb_number), Modifier.weight(1f),
                        enabled = !sending,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    ) else Text("${groupTargets.size} recipients", Modifier.weight(1f))
                    TextButton(enabled = !sending, onClick = { pickRecipients = true }) { Text(stringResource(R.string.polish_choose_recipients)) }
                }
                if (isGroup) Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = keepGroup, onCheckedChange = { keepGroup = it }, enabled = !sending)
                    Text(stringResource(R.string.polish_keep_group), style = MaterialTheme.typography.labelLarge)
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                Modifier.fillMaxSize(), state = list, reverseLayout = true,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (displayed.isEmpty() && visibleScheduled.isEmpty() && (initialRecipient.isNotBlank() || filtering)) item {
                    Box(Modifier.fillParentMaxHeight().fillMaxWidth(), contentAlignment = Alignment.Center) {
                        when {
                            !matcher.valid -> TextButton(onClick = { search = "" }) { Text(stringResource(R.string.qb_reset_search)) }
                            historyLoading || reactionModel == null || (filtering && filtered == null) -> CircularProgressIndicator(Modifier.size(24.dp))
                            filtering -> Text(stringResource(R.string.qb_chat_no_matches))
                            else -> Text(stringResource(R.string.qb_chat_empty))
                        }
                    }
                }
                items(visibleScheduled.size, key = { "scheduled-${visibleScheduled[it].id}" }) { index ->
                    val item = visibleScheduled[index]
                    val date = Date(item.sendAt)
                    Surface(
                        Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
                        color = colors.secondaryContainer
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(item.body, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(
                                    scheduledSmsLabel(item, dates.format(date), times.format(date)),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            ScheduledMessageActions(item, onCancelScheduled, onEditScheduled, onSendScheduledNow)
                        }
                    }
                }
                itemsIndexed(displayed, key = { _, message -> message.id }) { index, message ->
                    val date = Date(message.dateMillis)
                    val day = dates.format(date)
                    val older = displayed.getOrNull(index + 1)
                    Column(
                        if (options.messageMotion) Modifier.fillMaxWidth().animateItem(
                            fadeInSpec = tween(150), fadeOutSpec = tween(130), placementSpec = null
                        ) else Modifier.fillMaxWidth()
                    ) {
                        if (older == null || dates.format(Date(older.dateMillis)) != day) {
                            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                HorizontalDivider(Modifier.weight(1f))
                                Surface(shape = MaterialTheme.shapes.small, color = colors.surface) {
                                    Text(day, Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelMedium)
                                }
                                HorizontalDivider(Modifier.weight(1f))
                            }
                        }
                        if (!filtering && initialUnreadId == message.id) {
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                HorizontalDivider(Modifier.weight(1f), color = colors.primary)
                                Text(stringResource(R.string.polish_unread), style = MaterialTheme.typography.labelMedium, color = colors.primary)
                                HorizontalDivider(Modifier.weight(1f), color = colors.primary)
                            }
                        }
                        val like = likes[message.id]
                        val stamp = if (message.dateMillis in today.timeInMillis until tomorrow.timeInMillis) times.format(date)
                            else "${shortDates.format(date)} · ${times.format(date)}"
                        val reply = remember(message.body) { SmsReply.parse(message.body) }
                        val target = if (reply == null) null else remember(reply, messages, message.id) {
                            SmsReply.target(reply, messages.filter { original ->
                                (original.dateMillis < message.dateMillis ||
                                    (original.dateMillis == message.dateMillis && original.id < message.id)) &&
                                    DeviceSms.numberKey(original.address) == DeviceSms.numberKey(message.address)
                            }, DeviceSmsMessage::body)
                        }
                        MessageBubble(
                            message, stamp, like, options, lines,
                            reply = reply,
                            onJumpToReply = target?.let { original ->
                                {
                                    search = ""
                                    searchOpen = false
                                    starredOnly = false
                                    keyboard?.hide()
                                    jumpTarget = original.id
                                }
                            },
                            highlighted = highlighted == message.id,
                            selectionActive = selecting,
                            selected = message.id in selectedIds,
                            onSelect = { toggleMessage(message.id) },
                            highlights = if (search.isNotBlank()) matcher.highlightRanges(reply?.message ?: message.body) else emptyList(),
                            isStarred = message.id in starred,
                            onStar = { onStar(message.id) },
                            onDelete = { onDelete(message) },
                            onAssignCategory = onAssignCategory?.takeUnless { readOnly }?.let { assign ->
                                { assign(message) }
                            },
                            explainClassification = explainClassification,
                            onRetry = if (!message.isIncoming && !sending && !readOnly) ({ selected -> onRetry(message, selected) }) else null,
                            onForward = { onForward(message.body) },
                            onQuote = if (readOnly || !DeviceSms.canSendTo(message.address) || message.body.isBlank()) null else ({
                                val quote = SmsReply.prefix(message.body)
                                if (DeviceSms.numberKey(message.address) == DeviceSms.numberKey(recipient)) {
                                    onBodyChange(quote + draftText)
                                    focus.requestFocus()
                                    keyboard?.show()
                                } else onQuoteTo(message.address, quote)
                            }),
                            onCopy = { SensitiveClipboard.copy(context, it) },
                            onRestore = if (readOnly && onRestoreSpam != null) ({ onRestoreSpam(message.id) }) else null,
                            onSpamCandidate = if (!readOnly && message.isIncoming) ({
                                context.startActivity(SpamCandidateActivity.intent(context, message.id, fromNotification = false))
                            }) else null,
                            onReact = if (!readOnly && !sending && like == null && message.isIncoming &&
                                message.body.isNotBlank() && SmsReaction.parseQuoted(message.body) == null && DeviceSms.canSendTo(message.address)
                            ) ({ reaction -> onReact(message, reaction, line) }) else null
                        )
                    }
                }
                if (historyHasOlder && !searchOpen) item(key = "older-history") {
                    TextButton(onClick = onLoadOlderHistory, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.qb_older_messages))
                    }
                }
            }
            val latestMessageIndex = if (displayed.isEmpty()) 0 else visibleScheduled.size
            val showLatest by remember(list, latestMessageIndex) {
                derivedStateOf {
                    list.firstVisibleItemIndex > latestMessageIndex ||
                        (list.firstVisibleItemIndex == latestMessageIndex && list.firstVisibleItemScrollOffset > 0)
                }
            }
            if (showLatest && displayed.isNotEmpty() && !filtering) {
                val jumpLabel = if (unreadCount == 0) stringResource(R.string.qb_latest_message)
                    else androidx.compose.ui.res.pluralStringResource(R.plurals.qb_latest_message_unread, unreadCount, unreadCount)
                BadgedBox(
                    modifier = Modifier.align(AbsoluteAlignment.BottomRight).padding(12.dp),
                    badge = {
                        if (unreadCount > 0) Badge {
                            Text(if (unreadCount > 99) "99+" else java.text.NumberFormat.getIntegerInstance().format(unreadCount),
                                Modifier.clearAndSetSemantics {})
                        }
                    }
                ) {
                    SmallFloatingActionButton(onClick = {
                        scope.launch {
                            if (options.messageMotion) list.animateScrollToItem(latestMessageIndex)
                            else list.scrollToItem(latestMessageIndex)
                        }
                    }) {
                        Icon(Icons.Default.KeyboardArrowDown, jumpLabel)
                    }
                }
            }
            }
            if (searchOpen && !selecting && filtering) Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (displayed.isEmpty()) "0 results" else "${searchResultIndex.coerceAtMost(displayed.lastIndex) + 1} of ${displayed.size} results",
                    Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                TextButton(enabled = searchResultIndex > 0, onClick = { goToSearchResult(searchResultIndex - 1) }) { Text(stringResource(R.string.polish_previous)) }
                TextButton(enabled = searchResultIndex < displayed.lastIndex, onClick = { goToSearchResult(searchResultIndex + 1) }) { Text(stringResource(R.string.polish_next)) }
            }
            if (searchOpen && !selecting) Row(
                Modifier.fillMaxWidth().padding(horizontal = QuietBoxControls.inset, vertical = QuietBoxControls.gap),
                horizontalArrangement = Arrangement.spacedBy(QuietBoxControls.gap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val searchFocus = remember { FocusRequester() }
                QuietBoxSearch(search, { search = it }, stringResource(R.string.qb_search_chat),
                    Modifier.weight(1f), error = if (!matcher.valid) stringResource(R.string.qb_bad_regex) else null,
                    focusRequester = searchFocus)
                SearchModeMenu(searchMode) { searchMode = it }
                Box {
                    TextButton(onClick = { filterMenu = true }) { Text(stringResource(R.string.polish_filters)) }
                    DropdownMenu(expanded = filterMenu, onDismissRequest = { filterMenu = false }) {
                        ChatContentFilter.entries.forEach { choice ->
                            DropdownMenuItem(text = { Text(if (choice == contentFilter) "✓ ${choice.label}" else choice.label) },
                                onClick = { contentFilter = choice; filterMenu = false })
                        }
                        HorizontalDivider()
                        DropdownMenuItem(text = { Text("From: " + (fromDay?.let { dates.format(Date(it)) } ?: "Any date")) },
                            onClick = { filterMenu = false; chooseDay(fromDay) { start, _ ->
                                fromDay = start
                                if (untilDay?.let { it <= start } == true) untilDay = null
                            } })
                        DropdownMenuItem(text = { Text("Through: " + (untilDay?.let { dates.format(Date(it - 1)) } ?: "Any date")) },
                            onClick = { filterMenu = false; chooseDay(untilDay?.minus(1)) { _, end ->
                                untilDay = end
                                if (fromDay?.let { it >= end } == true) fromDay = null
                            } })
                        DropdownMenuItem(text = { Text(stringResource(R.string.polish_jump_date)) }, onClick = {
                            filterMenu = false
                            chooseDay(null) { start, end ->
                                val target = messages.filter { it.dateMillis in start until end }.minByOrNull { it.dateMillis }
                                    ?: messages.minByOrNull { kotlin.math.abs(it.dateMillis - start) }
                                clearSearchFilters()
                                starredOnly = false
                                searchOpen = false
                                keyboard?.hide()
                                jumpTarget = target?.id
                            }
                        })
                        DropdownMenuItem(text = { Text(stringResource(R.string.polish_clear_filters)) }, onClick = {
                            clearSearchFilters(); starredOnly = false; filterMenu = false
                        })
                    }
                }
                IconButton(onClick = { searchOpen = false; clearSearchFilters(); keyboard?.hide() }) {
                    Icon(Icons.Default.Close, "Close search")
                }
                LaunchedEffect(Unit) { searchFocus.requestFocus() }
            }
            if (delayedSend != null) Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.polish_sending_delay, remainingDelay), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = { delayedSend = null }) { Text(stringResource(R.string.tutorial_cancel)) }
            }
            if (error != null) {
                Text(error, Modifier.padding(horizontal = 16.dp), color = colors.error, style = MaterialTheme.typography.bodySmall)
            }
            if (selecting) {
                Text(stringResource(R.string.polish_selection_hint), Modifier.padding(12.dp),
                    style = MaterialTheme.typography.labelSmall)
            } else if (!searchOpen && readOnly) {
                Text(stringResource(R.string.polish_spam_messages), Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall)
            } else if (!searchOpen && canReply) {
                Box(Modifier.padding(horizontal = 12.dp)) {
                    AssistChip(
                        onClick = {
                            if (lines.isNotEmpty()) lineMenu = true
                            else grantLines.launch(Manifest.permission.READ_PHONE_STATE)
                        },
                        label = { Text(lines.firstOrNull { it.id == line }?.label ?: when {
                            line != null -> "SIM unavailable"
                            simPreference.requiresExplicitLine() -> "Choose SIM"
                            else -> "Default SIM"
                        }) },
                        leadingIcon = { Icon(Icons.Default.SimCard, null, Modifier.size(16.dp)) }
                    )
                    DropdownMenu(lineMenu, onDismissRequest = { lineMenu = false }) {
                        if (!simPreference.requiresExplicitLine() || isGroup) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.polish_default_sim)) }, onClick = { line = null; lineMenu = false })
                        }
                        lines.forEach { choice ->
                            DropdownMenuItem(text = { Text(choice.label) }, onClick = { line = choice.id; lineMenu = false })
                        }
                        if (!isGroup && DeviceSms.canSendTo(recipient)) {
                            HorizontalDivider()
                            Text(stringResource(R.string.polish_sim_preference), Modifier.padding(12.dp), style = MaterialTheme.typography.labelMedium)
                            fun savePreference(preference: com.example.domain.SimPreference) {
                                onSimPreference(recipient, preference)
                                lineMenu = false
                            }
                            DropdownMenuItem(text = { Text(stringResource(R.string.polish_system_default)) }, onClick = {
                                savePreference(com.example.domain.SimPreference())
                            })
                            DropdownMenuItem(text = { Text(stringResource(R.string.polish_always_ask)) }, onClick = {
                                savePreference(com.example.domain.SimPreference(com.example.domain.SimMode.ASK))
                            })
                            DropdownMenuItem(text = { Text(stringResource(R.string.polish_last_sim)) }, onClick = {
                                savePreference(com.example.domain.SimPreference(com.example.domain.SimMode.LAST_USED))
                            })
                            lines.forEach { choice ->
                                DropdownMenuItem(text = { Text(stringResource(R.string.polish_always_use_sim, choice.label)) }, onClick = {
                                    savePreference(com.example.domain.SimPreference(com.example.domain.SimMode.FIXED, choice.id))
                                })
                            }
                        }
                    }
                }
                if (replyDraft != null) ReplyQuoteCard(
                    replyDraft.excerpt, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    onRemove = { onBodyChange(draftText) }
                )
                ComposerExtras(
                    contacts = contacts,
                    onContactsPermission = onContactsPermission,
                    onSchedule = { if (canSend && !isGroup) pickSchedule = true },
                    canSchedule = canSend && !isGroup,
                    onInsert = { value ->
                        val merged = listOf(draftText.trimEnd(), value).filter(String::isNotBlank).joinToString("\n")
                        onBodyChange(replyDraft?.let { SmsReply.prefix(it.excerpt) + merged } ?: merged)
                    }
                ) { toggleExtras ->
                    Row(
                        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(QuietBoxControls.gap), verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { keyboard?.hide(); toggleExtras() }) {
                            Icon(Icons.Default.Add, "Add to message")
                        }
                        QuietBoxMessageInput(
                            draftText, { value -> onBodyChange(replyDraft?.let { SmsReply.prefix(it.excerpt) + value } ?: value) },
                            hint = stringResource(R.string.qb_write_sms),
                            accessibilityLabel = stringResource(R.string.qb_message),
                            modifier = Modifier.weight(1f).focusRequester(focus)
                        )
                        Box {
                            Surface(
                                modifier = Modifier.size(QuietBoxControls.touch).combinedClickable(
                                    enabled = canSend,
                                    onClickLabel = "Send SMS",
                                    onLongClickLabel = if (isGroup) null else "Schedule SMS",
                                    onClick = {
                                        val sentBody = body
                                        if (isGroup) confirmGroup = true
                                        else queueSend(PendingComposerSend(listOf(recipient), sentBody, line, false))
                                    },
                                    onLongClick = if (isGroup) null else ({ showSchedule = true })
                                ),
                                shape = CircleShape,
                                color = if (canSend) colors.primary else colors.surfaceContainerHigh,
                                contentColor = if (canSend) colors.onPrimary else colors.onSurfaceVariant
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(R.string.audit_send_sms))
                                }
                            }
                            PopupScheduleButton(showSchedule, colors, onDismiss = { showSchedule = false }) {
                                showSchedule = false
                                pickSchedule = true
                            }
                        }
                    }
                }
                if (body.isNotBlank() && (smsLength[0] > 1 || smsLength[2] <= 20)) Text("${smsLength[1]} units · ${smsLength[2]} remaining · ${smsLength[0]} SMS",
                    Modifier.padding(start = 68.dp, bottom = 4.dp), style = MaterialTheme.typography.labelSmall)
            } else if (!searchOpen) {
                Text(stringResource(R.string.audit_no_reply), Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall)
            }
        }
        }
    }
}

internal data class ChatReactionIndex(
    val messages: List<DeviceSmsMessage>,
    val reactions: Map<Long?, DeviceSmsMessage>,
    val unreadByBubble: Map<Long, List<Long>>
)

internal fun indexChatReactions(history: List<DeviceSmsMessage>): ChatReactionIndex {
    val incomingIds = history.asSequence().filter { it.isIncoming }.map { it.id }.toSet()
    val reactions = history.filter { !it.isFailed && it.reactionTo in incomingIds }.associateBy { it.id }.toMutableMap()
    val incomingLinks = com.example.data.sms.SmsTapbacks.links(history)
    history.forEach { incoming ->
        incomingLinks[incoming.id]?.let { reactions[incoming.id] = incoming.copy(reactionTo = it.id) }
    }
    val latest = reactions.values.sortedByDescending { it.dateMillis }.distinctBy { it.reactionTo }.associateBy { it.reactionTo }
    val unread = history.asSequence().filter { it.isIncoming && !it.isRead }
        .groupBy({ reactions[it.id]?.reactionTo ?: it.id }, DeviceSmsMessage::id)
    return ChatReactionIndex(history.filterNot { it.id in reactions }, latest, unread)
}

@Composable
private fun MessageBubble(
    message: DeviceSmsMessage,
    time: String,
    like: DeviceSmsMessage?,
    options: ChatOptions,
    lines: List<DeviceSms.Line>,
    reply: SmsReply.Quote?,
    onJumpToReply: (() -> Unit)?,
    highlighted: Boolean,
    selectionActive: Boolean,
    selected: Boolean,
    onSelect: () -> Unit,
    highlights: List<IntRange>,
    modifier: Modifier = Modifier,
    isStarred: Boolean,
    onStar: () -> Unit,
    onDelete: () -> Unit,
    onAssignCategory: (() -> Unit)?,
    explainClassification: (suspend (DeviceSmsMessage) -> SmsClassificationExplanation?)?,
    onRetry: ((Int?) -> Unit)?,
    onForward: () -> Unit,
    onQuote: (() -> Unit)?,
    onCopy: (String) -> Unit,
    onSpamCandidate: (() -> Unit)?,
    onRestore: (() -> Unit)?,
    onReact: ((SmsReaction) -> Unit)?
) {
    val colors = MaterialTheme.colorScheme
    val incoming = message.isIncoming
    var sendUnknown by remember(message.id, message.type, message.dateMillis) {
        mutableStateOf(message.isSendUnknown())
    }
    LaunchedEffect(message.id, message.type, message.dateMillis) {
        if (message.type == Telephony.Sms.MESSAGE_TYPE_OUTBOX && !sendUnknown) {
            val deadline = message.dateMillis + DeviceSmsMessage.SEND_CONFIRMATION_TIMEOUT_MILLIS
            kotlinx.coroutines.delay((deadline - System.currentTimeMillis()).coerceAtLeast(0))
            sendUnknown = message.isSendUnknown()
        }
    }
    val status = when {
        message.isDelivered -> "Delivered"
        message.isFailed -> "Failed"
        sendUnknown -> "Unknown"
        message.type == Telephony.Sms.MESSAGE_TYPE_SENT -> "Sent"
        message.type == Telephony.Sms.MESSAGE_TYPE_DRAFT -> "Draft"
        !incoming -> "Sending"
        else -> ""
    }
    val messageMenuFocus = remember { FocusRequester() }
    var showMenu by remember { mutableStateOf(false) }
    var showDetails by remember { mutableStateOf(false) }
    var showSelectableText by remember { mutableStateOf(false) }
    if (showSelectableText) AlertDialog(
        onDismissRequest = { showSelectableText = false },
        title = { Text(stringResource(R.string.audit_select_text)) },
        text = {
            val clipboard = LocalClipboard.current
            val smsClipboard = remember(clipboard) {
                object : Clipboard by clipboard {
                    override suspend fun setClipEntry(clipEntry: ClipEntry?) {
                        clipEntry?.clipData?.let(SensitiveClipboard::protect)
                        clipboard.setClipEntry(clipEntry)
                    }
                }
            }
            CompositionLocalProvider(LocalClipboard provides smsClipboard) {
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Text(message.body, Modifier.verticalScroll(rememberScrollState()),
                        style = MaterialTheme.typography.bodyMedium.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Content))
                }
            }
        },
        confirmButton = { TextButton(onClick = { showSelectableText = false }) { Text(stringResource(R.string.polish_done)) } }
    )
    var confirmRetry by remember(message.id) { mutableStateOf(false) }
    var retryLine by remember(message.id) { mutableStateOf<Int?>(null) }
    if (confirmRetry && onRetry != null) AlertDialog(
        onDismissRequest = { confirmRetry = false },
        title = { Text(stringResource(R.string.polish_send_again_title)) },
        text = { Text(stringResource(R.string.polish_duplicate_sms)) },
        confirmButton = { TextButton(onClick = { confirmRetry = false; onRetry(retryLine) }) { Text(stringResource(R.string.polish_send_again)) } },
        dismissButton = { TextButton(onClick = { confirmRetry = false }) { Text(stringResource(R.string.tutorial_cancel)) } }
    )
    if (showDetails) SmsMessageDetails(message, like, lines, status, explainClassification) { showDetails = false }
    var showLines by remember { mutableStateOf(false) }
    val currentReaction by rememberUpdatedState(onReact)
    val currentReply by rememberUpdatedState(onQuote)
    var swipeOffset by remember(message.id) { mutableFloatStateOf(0f) }
    var dragging by remember(message.id) { mutableStateOf(false) }
    val translation by animateFloatAsState(
        swipeOffset, if (dragging || !options.messageMotion) snap() else tween(190),
        label = "Swipe to reply"
    )
    val selectLatest by rememberUpdatedState(onSelect)
    LaunchedEffect(selectionActive) { if (selectionActive) { showMenu = false; swipeOffset = 0f } }
    val actions = Modifier.pointerInput(message.id, selectionActive, options.gesture, options.reaction, onReact != null, onRetry != null) {
        if (selectionActive) {
            detectTapGestures(onTap = { selectLatest() }, onLongPress = { selectLatest() })
            return@pointerInput
        }
        detectTapGestures(
            onLongPress = {
                showMenu = true
            },
            onDoubleTap = if (onReact != null && options.gesture == ReactionGesture.DOUBLE_TAP) {
                { currentReaction?.invoke(options.reaction.takeIf { it in SmsReaction.compatible } ?: SmsReaction.LOVE) }
            } else null
        )
    }.then(if (selectionActive || onQuote == null || !options.swipeReply) Modifier else Modifier.pointerInput(message.id) {
        var distance = 0f
        val limit = 84.dp.toPx()
        detectHorizontalDragGestures(
            onDragStart = { distance = 0f; dragging = true },
            onDragEnd = {
                dragging = false
                swipeOffset = 0f
                if (kotlin.math.abs(distance) >= 56.dp.toPx()) currentReply?.invoke()
            },
            onDragCancel = { dragging = false; swipeOffset = 0f }
        ) { change, amount ->
            change.consume()
            distance += amount
            swipeOffset = distance.coerceIn(-limit, limit)
        }
    }).semantics {
        customActions = buildList {
            add(CustomAccessibilityAction(if (selected) "Deselect message" else "Select message") { onSelect(); true })
            if (!selectionActive) {
                add(CustomAccessibilityAction("Message options") { showMenu = true; true })
                if (onQuote != null) add(CustomAccessibilityAction("Reply") { onQuote(); true })
            }
        }
    }
    val targetColor = when {
        selected -> colors.secondaryContainer
        message.isFailed -> colors.errorContainer
        incoming -> colors.surfaceContainerHigh
        else -> chatOutgoingColor(options)
    }
    val animatedColor by animateColorAsState(targetColor, tween(if (options.messageMotion) 180 else 0), label = "Message status")
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = if (incoming) Alignment.TopStart else Alignment.TopEnd) {
        Column(
            Modifier.widthIn(max = minOf(maxWidth, 620.dp))
                .graphicsLayer { translationX = translation },
            horizontalAlignment = if (incoming) Alignment.Start else Alignment.End
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!incoming && !selectionActive) MessageQuickActions(onReact)
                if (selectionActive) Checkbox(selected, onCheckedChange = { onSelect() })
                Box(Modifier.weight(1f, fill = false)) {
                    Surface(
                        modifier = actions,
                shape = RoundedCornerShape(
                    topStart = 18.dp, topEnd = 18.dp,
                    bottomStart = if (incoming) 5.dp else 18.dp,
                    bottomEnd = if (incoming) 18.dp else 5.dp
                ),
                color = animatedColor,
                border = when {
                    selected || highlighted -> BorderStroke(2.dp, colors.primary)
                    message.isFailed -> BorderStroke(1.dp, colors.error.copy(alpha = .50f))
                    else -> null
                },
                contentColor = when {
                    message.isFailed -> colors.onErrorContainer
                    incoming -> colors.onSurface
                    else -> chatOutgoingInk(options)
                }
            ) {
                Column(Modifier.padding(horizontal = 13.dp, vertical = 9.dp)) {
                    if (reply != null) {
                        ReplyQuoteCard(reply.excerpt, onJump = if (selectionActive) null else onJumpToReply)
                        Spacer(Modifier.height(4.dp))
                    }
                    if (selectionActive) Text(reply?.message ?: message.body,
                        style = MaterialTheme.typography.bodyLarge.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Content))
                    else SmsBodyText(reply?.message ?: message.body, highlights)
                }
            }
                DropdownMenu(expanded = showMenu, onDismissRequest = {
                    showMenu = false
                    showLines = false
                    if (!selectionActive) messageMenuFocus.requestFocus()
                }) {
                    if (onRetry != null && (message.isFailed || sendUnknown)) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.polish_retry), color = colors.error) }, onClick = {
                            showMenu = false; retryLine = null; confirmRetry = true
                        })
                        if (lines.isNotEmpty()) DropdownMenuItem(text = { Text(stringResource(R.string.polish_retry_other_sim)) }, onClick = { showLines = true })
                        if (showLines) lines.forEach { line ->
                            DropdownMenuItem(text = { Text(line.label) }, onClick = {
                                showMenu = false; showLines = false; retryLine = line.id; confirmRetry = true
                            })
                        }
                    }
                    DropdownMenuItem(text = { Text(stringResource(R.string.audit_select_messages)) }, onClick = { showMenu = false; onSelect() })
                    onAssignCategory?.let { assign ->
                        DropdownMenuItem(text = { Text(stringResource(R.string.qb_message_category)) },
                            onClick = { showMenu = false; assign() })
                    }
                    DropdownMenuItem(text = { Text(stringResource(R.string.audit_copy_text)) }, onClick = { showMenu = false; onCopy(message.body) })
                    DropdownMenuItem(text = { Text(stringResource(R.string.audit_select_text)) }, onClick = { showMenu = false; showSelectableText = true })
                    val otp = VerificationCode.find(message.body)
                    if (otp != null) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.audit_notif_copy)) }, onClick = { showMenu = false; onCopy(otp) })
                    }
                    if (onQuote != null && DeviceSms.canSendTo(message.address)) DropdownMenuItem(text = { Text(stringResource(R.string.audit_reply_quote)) }, onClick = { showMenu = false; onQuote() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.audit_forward)) }, onClick = { showMenu = false; onForward() })
                    DropdownMenuItem(text = { Text(stringResource(if (isStarred) R.string.audit_unstar else R.string.audit_star)) }, onClick = { showMenu = false; onStar() })
                    if (showMenu && onSpamCandidate != null) {
                        val context = LocalContext.current
                        val eligible by produceState(false, message.address) {
                            value = com.example.data.sms.SpamCandidateWorkflow.isEligible(context, message.address)
                        }
                        if (eligible) DropdownMenuItem(
                            text = { Text(stringResource(R.string.audit_spam_candidate)) }, onClick = { showMenu = false; onSpamCandidate() }
                        )
                    }
                    if (onRestore != null) DropdownMenuItem(
                        text = { Text(stringResource(R.string.audit_restore_spam)) }, onClick = { showMenu = false; onRestore() }
                    )
                    DropdownMenuItem(text = { Text(stringResource(R.string.audit_trash), color = colors.error) }, onClick = { showMenu = false; onDelete() })
                    HorizontalDivider()
                    DropdownMenuItem(text = { Text(stringResource(R.string.audit_message_details)) }, onClick = { showMenu = false; showDetails = true })
                    }
                }
                if (incoming && !selectionActive) MessageQuickActions(onReact)
            }
            AnimatedVisibility(
                visible = like != null,
                enter = if (options.reactionMotion) fadeIn(tween(150)) + scaleIn(tween(170), initialScale = .85f) else EnterTransition.None,
                exit = if (options.reactionMotion) fadeOut(tween(120)) else ExitTransition.None
            ) {
                if (like == null) return@AnimatedVisibility
                val (emoji, reactionLabel) = SmsReaction.preview(like.body) ?: return@AnimatedVisibility
                val label = when {
                    like.isIncoming -> "${reactionLabel} received"
                    like.isDelivered -> "${reactionLabel} delivered"
                    like.type == Telephony.Sms.MESSAGE_TYPE_SENT -> "${reactionLabel} sent"
                    else -> "Sending reaction"
                }
                Surface(shape = CircleShape, color = colors.secondaryContainer) {
                    Text(
                        emoji, Modifier.padding(horizontal = 6.dp, vertical = 1.dp).semantics {
                            contentDescription = label
                        }, style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            Row(
                Modifier.padding(start = 3.dp, end = 3.dp, top = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (message.address.isNotBlank()) "${android.text.BidiFormatter.getInstance().unicodeWrap(options.messageMetadata.displayAddress(message.address))} · $time" else time,
                    style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Content),
                    color = colors.onSurfaceVariant
                )
                if (isStarred) {
                    val starredLabel = stringResource(R.string.polish_starred)
                    Text("★", Modifier.semantics { contentDescription = starredLabel }, color = colors.primary)
                }
                when (status) {
                    "Failed" -> IconButton(onClick = { showMenu = true }, modifier = Modifier.size(48.dp).focusRequester(messageMenuFocus)) {
                        Icon(Icons.Default.Close, "Failed", Modifier.size(16.dp), tint = colors.error)
                    }
                    "Sent", "Delivered" -> Icon(
                        if (message.isDelivered) Icons.Default.DoneAll else Icons.Default.Check,
                        status, Modifier.size(16.dp), tint = colors.primary
                    )
                    "" -> Unit
                    else -> Text(status, style = MaterialTheme.typography.labelSmall)
                }
                if (!selectionActive && status != "Failed") IconButton(
                    onClick = { showMenu = true }, modifier = Modifier.focusRequester(messageMenuFocus)
                ) {
                    Icon(Icons.Default.MoreVert, stringResource(R.string.audit_message_options), Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun MessageQuickActions(onReact: ((SmsReaction) -> Unit)?) {
    if (onReact != null) Box {
        var expanded by remember { mutableStateOf(false) }
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Default.AddReaction, "Choose reaction", Modifier.size(18.dp))
        }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                SmsReaction.compatible.forEach { reaction ->
                    IconButton(onClick = { expanded = false; onReact(reaction) },
                        modifier = Modifier.semantics { contentDescription = reaction.label }) {
                        Text(reaction.emoji)
                    }
                }
            }
        }
    }
}

fun scheduledSmsLabel(sms: ScheduledSms, date: String, time: String): String = when (sms.status) {
    ScheduledSmsStatus.PENDING -> "Scheduled · $date $time"
    ScheduledSmsStatus.SUBMITTING -> "Sending…"
    ScheduledSmsStatus.FAILED -> "Could not confirm sending"
    ScheduledSmsStatus.OVERDUE -> "Overdue · $date $time"
    ScheduledSmsStatus.UNKNOWN -> "Sending status unknown"
    ScheduledSmsStatus.REVIEW -> "Restored · review before scheduling"
}

/** A focusable overlay, so opening either menu never reflows the chat header. */
@Composable
private fun HeaderFloatingMenu(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val margin = with(androidx.compose.ui.platform.LocalDensity.current) { 8.dp.roundToPx() }
    val position = remember(margin) {
        object : androidx.compose.ui.window.PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: androidx.compose.ui.unit.IntRect,
                windowSize: androidx.compose.ui.unit.IntSize,
                layoutDirection: androidx.compose.ui.unit.LayoutDirection,
                popupContentSize: androidx.compose.ui.unit.IntSize
            ): androidx.compose.ui.unit.IntOffset {
                val maxX = (windowSize.width - popupContentSize.width - margin).coerceAtLeast(margin)
                val maxY = (windowSize.height - popupContentSize.height - margin).coerceAtLeast(margin)
                val x = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl)
                    anchorBounds.right - popupContentSize.width else anchorBounds.left
                val below = anchorBounds.bottom + margin
                val y = if (below <= maxY) below else anchorBounds.top - popupContentSize.height - margin
                return androidx.compose.ui.unit.IntOffset(x.coerceIn(margin, maxX), y.coerceIn(margin, maxY))
            }
        }
    }
    androidx.compose.ui.window.Popup(
        popupPositionProvider = position, onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.PopupProperties(focusable = true)
    ) {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 3.dp, shadowElevation = 6.dp) {
            content()
        }
    }
}

@Composable
private fun HeaderQuickAction(label: Int, icon: androidx.compose.ui.graphics.vector.ImageVector,
                              enabled: Boolean = true, action: () -> Unit) {
    TextButton(onClick = action, enabled = enabled, modifier = Modifier.heightIn(min = 48.dp)) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(stringResource(label), maxLines = 1)
    }
}

@Composable
private fun PopupScheduleButton(
    visible: Boolean,
    colors: ColorScheme,
    onDismiss: () -> Unit,
    onSchedule: () -> Unit
) {
    if (!visible) return
    val offset = with(androidx.compose.ui.platform.LocalDensity.current) { 56.dp.roundToPx() }
    androidx.compose.ui.window.Popup(
        alignment = Alignment.Center,
        offset = androidx.compose.ui.unit.IntOffset(0, -offset),
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.PopupProperties(focusable = true)
    ) {
        FilledIconButton(
            onClick = onSchedule,
            modifier = Modifier.size(48.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = colors.primary, contentColor = colors.onPrimary
            )
        ) { Icon(Icons.Default.Schedule, contentDescription = stringResource(R.string.polish_schedule_sms)) }
    }
}


@Composable
private fun SmsMessageDetails(
    message: DeviceSmsMessage, reaction: DeviceSmsMessage?, lines: List<DeviceSms.Line>, status: String,
    explainClassification: (suspend (DeviceSmsMessage) -> SmsClassificationExplanation?)?,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val unavailable = "Not available"
    val explanation by produceState<SmsClassificationExplanation?>(null, message) {
        try {
            value = explainClassification?.invoke(message)
        } catch (_: java.io.IOException) {
            value = null
        }
    }
    val sendProgress by produceState<com.example.data.sms.SmsSendParts?>(null, message) {
        if (!message.isIncoming) value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val state = com.example.data.sms.SendProgress.state(context, DeviceSms.uri(message.id))
            state?.takeIf { it.createdAt == message.dateMillis }
        }
    }
    val date = DateFormat.getDateFormat(context)
    val time = DateFormat.getTimeFormat(context)
    fun format(millis: Long?): String = millis?.takeIf { it > 0 }?.let {
        val instant = Date(it)
        "${date.format(instant)} ${time.format(instant)}"
    } ?: unavailable
    val allocation = remember(message.address) { com.example.domain.IranianMobileOperators.identify(message.address) }
    val rows = if (message.isIncoming) {
        val kind = remember(context, message.address) {
            com.example.data.sms.SpamCandidateWorkflow.senderType(context, message.address)
        }
        listOf("Sender" to message.address, "Received" to format(message.dateMillis), "Sender type (estimated)" to kind,
            "Original operator allocation" to (allocation?.operatorName ?: unavailable))
    } else {
        val sim = message.subscriptionId?.let { id -> lines.firstOrNull { it.id == id }?.label ?: "Subscription $id" }
        listOf("Recipient" to message.address, "Sent" to format(message.sentAtMillis),
            "Delivery report received" to format(message.deliveredAtMillis.takeIf { message.isDelivered }),
            "Status" to status, "SIM" to (sim ?: unavailable))
    }
    AlertDialog(onDismissRequest = onClose, title = { Text(stringResource(R.string.audit_message_details)) }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val emoji = reaction?.let { SmsReaction.preview(it.body)?.first }
            val reactionTime = if (reaction?.isIncoming == true) reaction.dateMillis else reaction?.sentAtMillis
            val reactionRows = emoji?.let {
                listOf("Reaction" to it, (if (reaction?.isIncoming == true) "Reaction received" else "Reaction sent") to format(reactionTime))
            }.orEmpty()
            val reasons = explanation?.let { details ->
                listOfNotNull(
                    details.reason?.let { stringResource(R.string.qb_classification_reason) to it },
                    details.rule?.let { stringResource(R.string.qb_classification_rule) to it },
                    details.senderCategories.takeIf { it.isNotEmpty() }?.let {
                        stringResource(R.string.qb_classification_identity) to it.joinToString()
                    },
                    details.manualCategory?.let { stringResource(R.string.qb_message_category) to it },
                    details.installedCatalogVersion?.let { stringResource(R.string.qb_classification_catalog) to it.toString() }
                )
            }.orEmpty()
            val intent = explanation?.intent?.let {
                stringResource(R.string.qb_classification_intent) to com.example.ui.screens.messageIntentLabel(it)
            }
            val parts = sendProgress?.takeIf { it.total > 1 }?.let {
                stringResource(R.string.qb_send_parts) to stringResource(R.string.qb_send_parts_results,
                    it.acknowledged.size, it.failedParts.size, it.total)
            }
            (rows + reactionRows + listOfNotNull(intent, parts) + reasons).forEach { (label, value) ->
                Column {
                    Text(label, style = MaterialTheme.typography.labelMedium)
                    Text(android.text.BidiFormatter.getInstance().unicodeWrap(value), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }, confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.polish_close)) } })
}

@Composable
private fun MessageSelectionToolbar(count: Int, allStarred: Boolean, onClose: () -> Unit,
    onCopy: () -> Unit, onStar: () -> Unit, onDelete: () -> Unit, onForward: () -> Unit, onShare: () -> Unit) {
    var more by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) { Icon(Icons.Default.Close, "Exit selection") }
        Text("$count selected", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 1)
        TextButton(onClick = onCopy) { Text(stringResource(R.string.qb_header_copy)) }
        IconButton(onClick = onStar) {
            Icon(if (allStarred) Icons.Default.Star else Icons.Outlined.StarBorder, if (allStarred) "Unstar" else "Star")
        }
        Box {
            TextButton(onClick = { more = true }) { Text(stringResource(R.string.polish_more)) }
            DropdownMenu(expanded = more, onDismissRequest = { more = false }) {
                DropdownMenuItem(text = { Text(stringResource(R.string.audit_forward)) }, onClick = { more = false; onForward() })
                DropdownMenuItem(text = { Text(stringResource(R.string.polish_share)) }, onClick = { more = false; onShare() })
                DropdownMenuItem(text = { Text(stringResource(R.string.audit_trash), color = MaterialTheme.colorScheme.error) },
                    onClick = { more = false; onDelete() })
            }
        }
    }
}
