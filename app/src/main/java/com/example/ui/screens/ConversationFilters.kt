package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.ui.Alignment
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryNavigationState
import com.example.ui.components.quietBoxInputDirection
import com.example.data.sms.DeviceSms
import com.example.domain.ArchiveScope
import com.example.domain.CategoryColor
import com.example.domain.CategoryFilter
import com.example.domain.CategorySearchScope
import com.example.domain.SmartView
import kotlinx.serialization.json.Json
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

private fun parseDate(value: String): Date? {
    val date = buildString {
        value.trim().forEach { append(it.digitToIntOrNull()?.digitToChar() ?: it) }
    }
    if (!date.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}"))) return null
    val position = ParsePosition(0)
    return dateFormatter().parse(date, position)?.takeIf { position.index == date.length }
}

private fun dateFormatter() = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }

private fun endOfDay(date: Date): Long = Calendar.getInstance().apply {
    time = date
    add(Calendar.DAY_OF_MONTH, 1)
}.timeInMillis - 1

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ConversationFilters(
    filter: CategoryFilter,
    supportedIntents: Set<String>,
    simLines: List<DeviceSms.Line>,
    onDismiss: () -> Unit,
    onApply: (CategoryFilter) -> Unit,
    onClear: () -> Unit
) {
    var draft by remember { mutableStateOf(filter) }
    fun date(millis: Long?): String = millis?.let { dateFormatter().format(Date(it)) }.orEmpty()
    var start by rememberSaveable { mutableStateOf(date(filter.fromMillis)) }
    var end by rememberSaveable { mutableStateOf(date(filter.toMillis)) }
    val startDate = parseDate(start)
    val endDate = parseDate(end)
    val datesValid = (start.isBlank() || startDate != null) && (end.isBlank() || endDate != null) &&
        (startDate == null || endDate == null || !endDate.before(startDate))
    val inputStyle = MaterialTheme.typography.bodyLarge.quietBoxInputDirection()
    val dateStyle = MaterialTheme.typography.bodyLarge.quietBoxInputDirection(fixedLtr = true)
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 550.dp).padding(horizontal = 16.dp)) {
            item {
                Text(stringResource(R.string.qbc_filters), style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(draft.unread == false, { draft = draft.copy(unread = if (draft.unread == false) null else false) },
                        label = { Text(stringResource(R.string.qbc_read)) })
                    FilterChip(draft.pinnedOnly, { draft = draft.copy(pinnedOnly = !draft.pinnedOnly) },
                        label = { Text(stringResource(R.string.qbc_pinned)) })
                    if (draft.categoryId != null) FilterChip(draft.includeDescendants,
                        { draft = draft.copy(includeDescendants = !draft.includeDescendants) },
                        label = { Text(stringResource(R.string.qbc_include_children)) })
                }
                if (!draft.spam) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (scope in ArchiveScope.entries) {
                        FilterChip(draft.archive == scope, { draft = draft.copy(archive = scope) },
                            label = { Text(stringResource(when (scope) {
                                ArchiveScope.ACTIVE -> R.string.qbc_active
                                ArchiveScope.ARCHIVED -> R.string.qbc_archived
                                ArchiveScope.ALL -> R.string.qbc_both
                            })) })
                    }
                }
                Text(stringResource(R.string.qbc_scope), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (scope in CategorySearchScope.entries) {
                        FilterChip(draft.searchScope == scope, { draft = draft.copy(searchScope = scope) },
                            label = { Text(if (scope == CategorySearchScope.CURRENT_VIEW) stringResource(R.string.qbc_current_view) else stringResource(R.string.qbc_all_messages)) })
                    }
                }
                OutlinedTextField(draft.sender.orEmpty(), { draft = draft.copy(sender = it.takeIf(String::isNotBlank)) },
                    Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.qbc_sender)) }, singleLine = true, textStyle = inputStyle)
                OutlinedTextField(start, { start = it }, Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.qbc_date_start)) }, singleLine = true, isError = start.isNotBlank() && startDate == null, textStyle = dateStyle)
                OutlinedTextField(end, { end = it }, Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.qbc_date_end)) }, singleLine = true, isError = !datesValid, textStyle = dateStyle)
                if (supportedIntents.isEmpty()) {
                    Text(stringResource(R.string.qbc_intent_unavailable), Modifier.padding(vertical = 8.dp))
                }
            }
            items(simLines, key = { "sim:${it.id}" }) { line ->
                FilterChip(draft.simId == line.id, {
                    draft = draft.copy(simId = if (draft.simId == line.id) null else line.id)
                }, label = { Text(line.label) })
            }
            if (draft.simId != null && simLines.none { it.id == draft.simId }) {
                item {
                    FilterChip(true, { draft = draft.copy(simId = null) },
                        label = { Text(stringResource(R.string.qbc_unavailable_sim)) })
                }
            }
            items(supportedIntents.sorted(), key = { "intent:$it" }) { intent ->
                FilterChip(draft.messageIntent == intent, {
                    draft = draft.copy(messageIntent = if (draft.messageIntent == intent) null else intent)
                }, label = { Text(messageIntentLabel(intent)) })
            }
            item {
                Row {
                    TextButton(onClick = onClear) { Text(stringResource(R.string.qbc_clear_all)) }
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.qbc_cancel)) }
                    Button(onClick = {
                        onApply(draft.copy(fromMillis = startDate?.time,
                            toMillis = endDate?.let(::endOfDay)))
                    }, enabled = datesValid) { Text(stringResource(R.string.qbc_apply)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SmartViewsPage(
    state: CategoryNavigationState,
    current: CategoryFilter,
    counts: Map<String, CategoryCount>,
    onDismiss: () -> Unit,
    onActivate: (SmartView) -> Unit,
    update: ((CategoryNavigationState) -> CategoryNavigationState) -> Unit
) {
    var editing by rememberSaveable(stateSaver = smartViewEditorSaver) { mutableStateOf<SmartView?>(null) }
    var deleting by remember { mutableStateOf<SmartView?>(null) }
    BackHandler(onBack = onDismiss)
    fun replace(view: SmartView) {
        update { state ->
            state.copy(smartViews = (state.smartViews.filterNot { it.id == view.id } + view).sortedBy { it.sortOrder })
        }
    }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.qbc_smart_views)) },
            navigationIcon = {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.qbc_back))
                }
            },
            actions = {
                IconButton(onClick = {
                    editing = SmartView(
                        id = UUID.randomUUID().toString(),
                        name = "",
                        filterDefinition = current,
                        sortOrder = (state.smartViews.maxOfOrNull { it.sortOrder } ?: 0) + 1,
                        createdAt = System.currentTimeMillis()
                    )
                }) { Icon(Icons.Default.Add, stringResource(R.string.qbc_create_view)) }
            },
            windowInsets = WindowInsets(0, 0, 0, 0)
        )
        if (state.smartViews.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.qbc_no_smart_views), style = MaterialTheme.typography.bodyLarge)
            }
        }
        LazyColumn(
            Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.smartViews.sortedBy { it.sortOrder }, key = { it.id }) { view ->
                val copyName = stringResource(R.string.qbc_copy_name, view.name)
                var menu by remember { mutableStateOf(false) }
                val tint = when (view.colorKey) {
                    CategoryColor.ROSE.name -> MaterialTheme.colorScheme.tertiary
                    CategoryColor.GREEN.name -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.primary
                }
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(view.iconKey?.takeIf { it in smartViewIcons } ?: smartViewIcons.first(),
                            color = tint, style = MaterialTheme.typography.titleLarge)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(view.name, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleMedium,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                                if (view.pinned) {
                                    Icon(Icons.Default.PushPin, stringResource(R.string.qbc_pinned),
                                        Modifier.padding(start = 4.dp).size(16.dp), tint = tint)
                                }
                            }
                            counts[view.id]?.let { count ->
                                Text(stringResource(R.string.qbc_counts, count.conversations, count.unread),
                                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Box {
                            IconButton(onClick = { menu = true }) {
                                Icon(Icons.Default.MoreVert, stringResource(R.string.qbc_options))
                            }
                            DropdownMenu(menu, { menu = false }) {
                                DropdownMenuItem({ Text(stringResource(R.string.qbc_edit)) }, { menu = false; editing = view })
                                DropdownMenuItem({ Text(stringResource(R.string.qbc_use_current)) }, { menu = false; editing = view.copy(filterDefinition = current) })
                                DropdownMenuItem({ Text(if (view.pinned) stringResource(R.string.qbc_unpin) else stringResource(R.string.qbc_pin)) }, {
                                    menu = false; replace(view.copy(pinned = !view.pinned, updatedAt = System.currentTimeMillis()))
                                })
                                DropdownMenuItem({ Text(stringResource(R.string.qbc_move_first)) }, {
                                    menu = false
                                    update { currentState ->
                                        val arranged = listOf(view) + currentState.smartViews.sortedBy { it.sortOrder }.filterNot { it.id == view.id }
                                        currentState.copy(smartViews = arranged.mapIndexed { index, entry -> entry.copy(sortOrder = index) })
                                    }
                                })
                                DropdownMenuItem({ Text(stringResource(R.string.qbc_duplicate)) }, {
                                    menu = false
                                    val now = System.currentTimeMillis()
                                    editing = view.copy(id = UUID.randomUUID().toString(), name = copyName.take(60),
                                        createdAt = now, pinned = false, sortOrder = (state.smartViews.maxOfOrNull { it.sortOrder } ?: 0) + 1)
                                })
                                DropdownMenuItem({ Text(stringResource(R.string.qbc_delete)) }, { menu = false; deleting = view })
                            }
                        }
                    }
                    TextButton(onClick = { onActivate(view) }, modifier = Modifier.align(Alignment.End).padding(end = 8.dp)) {
                        Text(stringResource(R.string.qbc_preview, view.name), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
    editing?.let { view ->
        var name by rememberSaveable(view.id) { mutableStateOf(view.name) }
        var icon by rememberSaveable(view.id) { mutableStateOf(view.iconKey ?: smartViewIcons.first()) }
        var color by rememberSaveable(view.id) { mutableStateOf(view.colorKey ?: CategoryColor.BLUE.name) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = {
                val exists = state.smartViews.any { it.id == view.id }
                Text(stringResource(if (exists) R.string.qbc_edit_view else R.string.qbc_create_view))
            },
            text = {
                Column {
                    OutlinedTextField(name, { name = it.take(60) }, label = { Text(stringResource(R.string.qbc_name)) }, singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.quietBoxInputDirection())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (choice in smartViewIcons) FilterChip(icon == choice, { icon = choice }, label = { Text(choice) })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (choice in listOf(CategoryColor.BLUE, CategoryColor.GREEN, CategoryColor.ROSE)) {
                            FilterChip(color == choice.name, { color = choice.name }, label = { Text(choice.label) })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    replace(view.copy(name = name.trim(), iconKey = icon, colorKey = color, updatedAt = System.currentTimeMillis()))
                    editing = null
                }, enabled = name.isNotBlank()) { Text(stringResource(R.string.qbc_save)) }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text(stringResource(R.string.qbc_cancel)) } }
        )
    }
    deleting?.let { view ->
        AlertDialog(onDismissRequest = { deleting = null }, title = { Text(stringResource(R.string.qbc_delete_view, view.name)) },
            text = { Text(stringResource(R.string.qbc_delete_saved)) },
            confirmButton = {
                TextButton(onClick = {
                    update { it.copy(smartViews = it.smartViews.filterNot { entry -> entry.id == view.id }) }
                    deleting = null
                }) { Text(stringResource(R.string.qbc_delete)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.qbc_cancel)) } })
    }
}

private val smartViewEditorSaver = Saver<SmartView?, String>(
    save = { view -> view?.let { Json.encodeToString(it) } },
    restore = { json -> runCatching { Json.decodeFromString<SmartView>(json) }.getOrNull() }
)

private val smartViewIcons = listOf("★", "◆", "●")

@Composable
internal fun messageIntentLabel(intent: String): String = when (intent) {
    "verification" -> stringResource(R.string.qb_intent_verification)
    "transaction" -> stringResource(R.string.qb_intent_transaction)
    "promotion" -> stringResource(R.string.qb_intent_promotion)
    "service" -> stringResource(R.string.qb_intent_service)
    else -> intent
}
