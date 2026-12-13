package com.example.ui.screens

import com.example.ui.components.BackIconButton
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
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
import kotlinx.coroutines.launch
import java.util.Locale
import androidx.compose.ui.platform.LocalConfiguration
import com.example.data.local.CategoryNavigationState
import com.example.domain.BranchDisplay
import com.example.domain.CategoryDisplayPreset
import com.example.domain.CategoryHierarchy
import com.example.domain.CategoryNode
import com.example.domain.CategoryKind
import com.example.domain.CategoryPreferences
import com.example.ui.components.QuietBoxSearch

internal data class CategoryCount(val conversations: Int, val unread: Int)

internal fun CategoryNode.categoryName(locale: Locale): String =
    localizedNames[locale.toLanguageTag()] ?: localizedNames[locale.language] ?: displayName

internal fun CategoryHierarchy.categoryPath(id: String, locale: Locale): String =
    (ancestors(id).asReversed() + listOfNotNull(node(id))).joinToString(" / ") { it.categoryName(locale) }

@Composable
private fun CategoryDisplayPreset.label(): String = stringResource(when (this) {
    CategoryDisplayPreset.COMPACT -> R.string.qbc_compact
    CategoryDisplayPreset.BALANCED -> R.string.qbc_balanced
    CategoryDisplayPreset.DETAILED -> R.string.qbc_detailed
})

private fun CategoryHierarchy.categoryRows(
    parent: String?,
    query: String,
    preferences: CategoryPreferences,
    browseAll: Boolean,
    allowed: Set<String>?,
    locale: Locale
): List<CategoryNode> {
    val merged = parent != null && preferences.branches[parent] == BranchDisplay.MERGED
    val candidates = when {
        query.isNotBlank() -> nodes().filter { node ->
            categoryPath(node.id, locale).contains(query.trim(), ignoreCase = true) ||
                node.localizedNames.values.any { it.contains(query.trim(), ignoreCase = true) }
        }
        merged && !browseAll -> emptyList()
        browseAll -> if (parent == null) roots() else childrenOf(parent)
        parent != null -> childrenOf(parent).flatMap { child ->
            listOf(child) + if (preferences.branches[child.id] == BranchDisplay.EXPANDED) childrenOf(child.id) else emptyList()
        }
        preferences.preset == CategoryDisplayPreset.DETAILED && !browseAll -> nodes()
        preferences.preset == CategoryDisplayPreset.BALANCED && !browseAll ->
            roots().flatMap { listOf(it) + childrenOf(it.id) }
        else -> roots().flatMap { root ->
            listOf(root) + if (preferences.branches[root.id] == BranchDisplay.EXPANDED) childrenOf(root.id) else emptyList()
        }
    }
    val order = preferences.order.withIndex().associate { it.value to it.index }
    return candidates.filter {
        it.enabled && (browseAll || query.isNotBlank() || it.categoryKind != CategoryKind.ORGANIZATION ||
            preferences.preset == CategoryDisplayPreset.DETAILED || it.id in preferences.visibleOrganizations ||
            it.parentId?.let { id -> preferences.branches[id] == BranchDisplay.EXPANDED } == true) &&
            (allowed == null || it.id in allowed || childrenOf(it.id).isNotEmpty()) &&
            (browseAll || (it.id !in preferences.hidden && ancestors(it.id).none { ancestor ->
                ancestor.id in preferences.hidden ||
                    (query.isBlank() && preferences.branches[ancestor.id] == BranchDisplay.MERGED)
            }))
    }.sortedWith(compareBy<CategoryNode> { browseAll && it.id !in preferences.pinned }
        .thenBy { order[it.id] ?: Int.MAX_VALUE })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CategoryPicker(
    hierarchy: CategoryHierarchy,
    state: CategoryNavigationState,
    selected: String?,
    counts: Map<String?, CategoryCount>,
    onDismiss: () -> Unit,
    onChoose: (String?) -> Unit,
    onExplore: (() -> Unit)? = null,
    allowed: Set<String>? = null,
    onUnread: (() -> Unit)? = null
) {
    var parent by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    val locale = LocalConfiguration.current.locales[0]
    val rows = remember(hierarchy, parent, query, state, allowed, locale) {
        val visible = hierarchy.categoryRows(parent, query, state.preferences, allowed != null, allowed, locale)
        if (parent == null && query.isBlank() && allowed == null) {
            val shortcuts = (state.preferences.pinned + state.recent).distinct().withIndex().associate { it.value to it.index }
            visible.sortedBy { shortcuts[it.id] ?: Int.MAX_VALUE }
        } else visible
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            QuietBoxSearch(query, { query = it }, stringResource(R.string.qbc_search_categories), Modifier.fillMaxWidth())
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 460.dp)) {
                item {
                    Row {
                        TextButton(onClick = { onChoose(null) }) {
                            Text(if (allowed == null) stringResource(R.string.qbc_all_messages) else stringResource(R.string.qbc_automatic))
                        }
                        onUnread?.let { TextButton(onClick = it) { Text(stringResource(R.string.qb_unread)) } }
                        onExplore?.let { TextButton(onClick = it) { Text(stringResource(R.string.qbc_explore_categories)) } }
                    }
                    parent?.let { id ->
                        TextButton(onClick = { parent = hierarchy.node(id)?.parentId }) {
                            Text(hierarchy.categoryPath(id, locale), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (rows.isEmpty()) item { Text(stringResource(R.string.qbc_no_categories), Modifier.padding(vertical = 12.dp)) }
                items(rows, key = { it.id }) { node ->
                    CategoryChoice(node, node.categoryName(locale), hierarchy.categoryPath(node.id, locale), selected, counts[node.id],
                        allowed == null || node.id in allowed, onChoose,
                        if (hierarchy.childrenOf(node.id).isNotEmpty() &&
                            (allowed != null || state.preferences.branches[node.id] != BranchDisplay.MERGED)) {
                            { parent = node.id; query = "" }
                        } else null)
                }
            }
        }
    }
}

@Composable
private fun CategoryChoice(
    node: CategoryNode,
    name: String,
    path: String,
    selected: String?,
    count: CategoryCount?,
    selectable: Boolean,
    onChoose: (String) -> Unit,
    onDrill: (() -> Unit)?,
    showSelection: Boolean = true,
    drillLabel: Int = R.string.qbc_open
) {
    ListItem(
        headlineContent = { Text(name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            if (path != name) Text(path, maxLines = 1, overflow = TextOverflow.Ellipsis)
            count?.let { Text(stringResource(R.string.qbc_counts, it.conversations, it.unread)) }
        },
        leadingContent = if (selectable && showSelection) ({ RadioButton(selected == node.id, onClick = null) }) else null,
        trailingContent = if (onDrill != null) ({
            TextButton(onClick = onDrill) { Text(stringResource(drillLabel)) }
        }) else null,
        modifier = when {
            !selectable -> Modifier
            showSelection -> Modifier.selectable(selected == node.id, role = Role.RadioButton, onClick = { onChoose(node.id) })
            else -> Modifier.clickable { onChoose(node.id) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun CategoryExplorer(
    hierarchy: CategoryHierarchy,
    state: CategoryNavigationState,
    counts: Map<String?, CategoryCount>,
    parent: String?,
    onParent: (String?) -> Unit,
    onBack: () -> Unit,
    onChoose: (String) -> Unit,
    onSmartViews: () -> Unit,
    onManage: () -> Unit,
    onPolicy: (String) -> Unit,
    update: ((CategoryNavigationState) -> CategoryNavigationState) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var options by rememberSaveable { mutableStateOf<String?>(null) }
    val prefs = state.preferences
    val locale = LocalConfiguration.current.locales[0]
    fun back() {
        if (parent == null) onBack() else onParent(hierarchy.node(parent)?.parentId)
    }
    BackHandler { back() }
    fun changePreferences(transform: (CategoryPreferences) -> CategoryPreferences) {
        update { it.copy(preferences = transform(it.preferences)) }
    }
    val rows = remember(hierarchy, parent, query, prefs, locale) {
        hierarchy.categoryRows(parent, query, prefs, browseAll = true, allowed = null, locale = locale)
    }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(parent?.let { hierarchy.categoryPath(it, locale) } ?: stringResource(R.string.qbc_categories), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = { BackIconButton(onClick = ::back) },
            actions = { TextButton(onClick = onManage) { Text(stringResource(R.string.qbc_manage)) } },
            windowInsets = WindowInsets(0, 0, 0, 0)
        )
        QuietBoxSearch(query, { query = it }, stringResource(R.string.qbc_search_categories), Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        if (parent == null) {
            TextButton(onClick = onSmartViews, modifier = Modifier.padding(horizontal = 12.dp)) {
                Text(stringResource(R.string.qbc_smart_views))
            }
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            if (parent != null && query.isBlank()) {
                item {
                    TextButton(onClick = { onChoose(parent) }, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text(stringResource(R.string.qbc_view_messages))
                    }
                }
            }
            if (rows.isEmpty()) item { Text(stringResource(R.string.qbc_no_categories), Modifier.padding(16.dp)) }
            if (parent == null && query.isBlank()) {
                items(rows.chunked(2), key = { it.first().id }) { pair ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { node ->
                            OutlinedCard(onClick = { onChoose(node.id) }, modifier = Modifier.weight(1f)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(node.categoryName(locale), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    counts[node.id]?.let { Text(stringResource(R.string.qbc_short_counts, it.conversations, it.unread)) }
                                    if (hierarchy.childrenOf(node.id).any { it.enabled }) {
                                        TextButton(onClick = { onParent(node.id) }) {
                                            Text(stringResource(R.string.qbc_subcategories))
                                        }
                                    } else {
                                        TextButton(onClick = { options = node.id }) {
                                            Text(stringResource(R.string.qbc_options))
                                        }
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                }
            } else {
                items(rows, key = { it.id }) { node ->
                    val branch = hierarchy.childrenOf(node.id).any { it.enabled }
                    val drill: () -> Unit = if (branch) {
                        { onParent(node.id); query = "" }
                    } else {
                        { options = node.id }
                    }
                    CategoryChoice(node, node.categoryName(locale), hierarchy.categoryPath(node.id, locale), null, counts[node.id], true,
                        onChoose, drill, showSelection = false,
                        drillLabel = if (branch) R.string.qbc_subcategories else R.string.qbc_options)
                }
            }
            parent?.let { id ->
                item { TextButton(onClick = { options = id }) { Text(stringResource(R.string.qbc_options_category)) } }
            }
        }
    }
    val node = options?.let(hierarchy::node)
    if (node != null) {
        val id = node.id
        ModalBottomSheet(onDismissRequest = { options = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            LazyColumn(Modifier.heightIn(max = 480.dp).padding(horizontal = 16.dp)) {
                item { Text(node.categoryName(locale), style = MaterialTheme.typography.titleLarge) }
                item { TextButton(onClick = { onChoose(id); options = null }) { Text(stringResource(R.string.qbc_view_messages)) } }
                item { TextButton(onClick = { onPolicy(id); options = null }) { Text(stringResource(R.string.qbc_notifications)) } }
                item {
                    TextButton(onClick = {
                        changePreferences { it.copy(pinned = if (id in it.pinned) it.pinned - id else it.pinned + id) }
                    }) { Text(if (id in prefs.pinned) stringResource(R.string.qbc_unpin) else stringResource(R.string.qbc_pin)) }
                }
                item {
                    TextButton(onClick = {
                        changePreferences { it.copy(hidden = if (id in it.hidden) it.hidden - id else it.hidden + id) }
                    }) { Text(if (id in prefs.hidden) stringResource(R.string.qbc_show) else stringResource(R.string.qbc_hide)) }
                }
                item {
                    TextButton(onClick = {
                        changePreferences {
                            it.copy(order = listOf(id) + it.order.filterNot { value -> value == id },
                                pinned = if (id in it.pinned) listOf(id) + (it.pinned - id) else it.pinned)
                        }
                    }) { Text(stringResource(R.string.qbc_move_first)) }
                }
                if (node.categoryKind == CategoryKind.ORGANIZATION) {
                    item {
                        FilterChip(id in prefs.visibleOrganizations, {
                            changePreferences {
                                it.copy(visibleOrganizations = if (id in it.visibleOrganizations)
                                    it.visibleOrganizations - id else it.visibleOrganizations + id)
                            }
                        }, label = { Text(stringResource(R.string.qbc_show_organization)) })
                    }
                }
                if (hierarchy.childrenOf(id).isNotEmpty()) {
                    items(BranchDisplay.entries) { display ->
                        FilterChip(prefs.branches[id] == display || (display == BranchDisplay.DEFAULT && id !in prefs.branches),
                            { changePreferences { it.copy(branches = it.branches + (id to display)) } },
                            label = { Text(when (display) {
                                BranchDisplay.DEFAULT -> stringResource(R.string.qbc_use_preset)
                                BranchDisplay.EXPANDED -> stringResource(R.string.qbc_show_children)
                                BranchDisplay.MERGED -> stringResource(R.string.qbc_merge)
                            }) })
                    }
                }
                item {
                    TextButton(onClick = {
                        changePreferences { it.copy(branches = it.branches - id, hidden = it.hidden - id,
                            pinned = it.pinned - id, order = it.order - id, visibleOrganizations = it.visibleOrganizations - id) }
                    }) { Text(stringResource(R.string.qbc_reset_display)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CategoryDisplaySettings() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val repo = remember(context) { com.example.data.local.UserPreferencesRepository(context.applicationContext) }
    val navigation by repo.categoryNavigation.collectAsState(initial = CategoryNavigationState())
    val scope = rememberCoroutineScope()
    Text(stringResource(R.string.qbc_category_display), style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (preset in CategoryDisplayPreset.entries) {
            FilterChip(navigation.preferences.preset == preset, {
                scope.launch {
                    repo.updateCategoryNavigation { it.copy(preferences = it.preferences.copy(preset = preset)) }
                }
            }, label = { Text(preset.label()) })
        }
    }
}
