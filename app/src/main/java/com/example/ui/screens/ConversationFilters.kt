package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryNavigationState
import com.example.data.sms.DeviceSms
import com.example.domain.ArchiveScope
import com.example.domain.CategoryColor
import com.example.domain.CategoryFilter
import com.example.domain.CategorySearchScope
import com.example.domain.SmartView
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

private fun parseDate(value: String): Date? {
    val date = value.trim()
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
                    Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.qbc_sender)) }, singleLine = true)
                OutlinedTextField(start, { start = it }, Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.qbc_date_start)) }, singleLine = true, isError = start.isNotBlank() && startDate == null)
                OutlinedTextField(end, { end = it }, Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.qbc_date_end)) }, singleLine = true, isError = !datesValid)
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
                }, label = { Text(intent) })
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
internal fun SmartViewsSheet(
    state: CategoryNavigationState,
    current: CategoryFilter,
    counts: Map<String, CategoryCount>,
    onDismiss: () -> Unit,
    onActivate: (SmartView) -> Unit,
    update: ((CategoryNavigationState) -> CategoryNavigationState) -> Unit
) {
    var editing by remember { mutableStateOf<SmartView?>(null) }
    var deleting by remember { mutableStateOf<SmartView?>(null) }
    fun replace(view: SmartView) {
        update { state ->
            state.copy(smartViews = (state.smartViews.filterNot { it.id == view.id } + view).sortedBy { it.sortOrder })
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 510.dp).padding(horizontal = 16.dp)) {
            item {
                Text(stringResource(R.string.qbc_smart_views), style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = {
                    editing = SmartView(UUID.randomUUID().toString(), "", current,
                        sortOrder = (state.smartViews.maxOfOrNull { it.sortOrder } ?: 0) + 1,
                        createdAt = System.currentTimeMillis())
                }) { Text(stringResource(R.string.qbc_save_current)) }
            }
            items(state.smartViews.sortedBy { it.sortOrder }, key = { it.id }) { view ->
                val copyName = stringResource(R.string.qbc_copy_name, view.name)
                var menu by remember { mutableStateOf(false) }
                ListItem(
                    headlineContent = { Text(view.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = { counts[view.id]?.let { Text(stringResource(R.string.qbc_counts, it.conversations, it.unread)) } },
                    leadingContent = {
                        Text(view.iconKey?.takeIf { it in smartViewIcons } ?: smartViewIcons.first(),
                            color = if (view.colorKey == CategoryColor.ROSE.name) MaterialTheme.colorScheme.tertiary
                            else if (view.colorKey == CategoryColor.GREEN.name) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.primary)
                    },
                    trailingContent = {
                        TextButton(onClick = { menu = true }) { Text(stringResource(R.string.qbc_options)) }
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
                )
                TextButton(onClick = { onActivate(view) }) { Text(stringResource(R.string.qbc_preview, view.name), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
    }
    editing?.let { view ->
        var name by remember(view.id) { mutableStateOf(view.name) }
        var icon by remember(view.id) { mutableStateOf(view.iconKey ?: smartViewIcons.first()) }
        var color by remember(view.id) { mutableStateOf(view.colorKey ?: CategoryColor.BLUE.name) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(stringResource(R.string.qbc_edit_view)) },
            text = {
                Column {
                    OutlinedTextField(name, { name = it.take(60) }, label = { Text(stringResource(R.string.qbc_name)) }, singleLine = true)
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

private val smartViewIcons = listOf("★", "◆", "●")
