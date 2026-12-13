package com.example.ui.screens

import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.ui.components.BackIconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import java.text.DateFormat
import java.util.Date
import com.example.ui.theme.LocalQuietBoxColors
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.sms.DeviceSms
import com.example.data.sms.WeeklySpamReview
import com.example.domain.SmsCategory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun WeeklySpamReviewScreen(
    state: WeeklySpamReview.State,
    review: WeeklySpamReview,
    categories: List<SmsCategory>,
    onExit: () -> Unit
) {
    var selected by remember { mutableStateOf(emptySet<Long>()) }
    var action by remember { mutableStateOf<WeeklySpamReview.Action?>(null) }
    var category by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var actionsOpen by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val reviewColors = LocalQuietBoxColors.current
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale) }
    val candidateIds = remember(state.candidates) { state.candidates.mapTo(linkedSetOf()) { it.message.id } }
    val targets = remember(state.candidates, selected) { state.candidates.filter { it.message.id in selected } }
    val groups = remember(state.candidates) { state.candidates.groupBy { DeviceSms.numberKey(it.message.senderHandle) } }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.weekly_title)) },
            navigationIcon = { BackIconButton(onClick = onExit) }
        )
        if (candidateIds.isNotEmpty()) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                    val allSelected = targets.size == candidateIds.size
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(
                            if (targets.isEmpty()) R.string.weekly_candidate_count else R.string.weekly_selected,
                            if (targets.isEmpty()) candidateIds.size else targets.size
                        ), style = MaterialTheme.typography.titleSmall)
                        TextButton(enabled = !busy, onClick = {
                            selected = if (allSelected) emptySet() else candidateIds
                        }) {
                            Text(stringResource(if (allSelected) R.string.weekly_clear_selection else R.string.weekly_select_all))
                        }
                        if (targets.isNotEmpty()) Box {
                            TextButton(enabled = !busy, onClick = { actionsOpen = true }) {
                                Text(stringResource(R.string.audit_review_actions))
                            }
                            DropdownMenu(expanded = actionsOpen, onDismissRequest = { actionsOpen = false }) {
                                WeeklySpamReview.Action.entries.forEach { option ->
                                    DropdownMenuItem(text = { Text(stringResource(option.label())) }, onClick = {
                                        actionsOpen = false
                                        action = option
                                        category = null
                                    })
                                }
                            }
                        }
                    }

                }
            }
        }
        result?.let { count ->
            Text(if (count < 0) stringResource(R.string.audit_review_error) else stringResource(R.string.weekly_completed, count),
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp).semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodySmall)
        }
        HorizontalDivider()
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (groups.isEmpty()) item(key = "empty") { Text(stringResource(R.string.weekly_empty)) }
            groups.forEach { (key, messages) ->
                item(key = "sender:$key") {
                    val address = messages.first().message.senderHandle
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(shape = MaterialTheme.shapes.small, color = reviewColors.spamContainer) {
                            Icon(painterResource(R.drawable.qb_feature_review), contentDescription = null,
                                modifier = Modifier.padding(7.dp).size(18.dp), tint = reviewColors.onSpamContainer)
                        }
                        Text(android.text.BidiFormatter.getInstance().unicodeWrap(address),
                            modifier = Modifier.weight(1f).semantics { heading() },
                            style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content))
                    }
                }
                items(messages, key = { it.message.id }) { item ->
                    val checked = item.message.id in selected
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, if (checked) colors.primary else reviewColors.cardBorder),
                        colors = CardDefaults.cardColors(
                            containerColor = if (checked) colors.primaryContainer else colors.surface,
                            contentColor = if (checked) colors.onPrimaryContainer else colors.onSurface
                        )
                    ) {
                        Row(
                            Modifier.fillMaxWidth().toggleable(checked, enabled = !busy, role = Role.Checkbox) {
                                selected = if (it) selected + item.message.id else selected - item.message.id
                            }.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Checkbox(checked = checked, onCheckedChange = null, enabled = !busy)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(item.message.body,
                                    style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    itemVerticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = MaterialTheme.shapes.small, color = reviewColors.spamContainer,
                                        contentColor = reviewColors.onSpamContainer) {
                                        Text(stringResource(if (item.skipped) R.string.weekly_skipped else R.string.weekly_model_reason),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelSmall)
                                    }
                                    val timestamp = remember(item.message.receivedAtMillis, dateFormat) {
                                        dateFormat.format(Date(item.message.receivedAtMillis))
                                    }
                                    Text(timestamp, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    action?.let { selectedAction ->
        AlertDialog(
            onDismissRequest = { action = null },
            title = { Text(stringResource(selectedAction.label())) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.weekly_preview, targets.size))
                    if (selectedAction == WeeklySpamReview.Action.CATEGORIZE) {
                        LazyColumn(Modifier.heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.35f).dp)) {
                            items(categories, key = { it.id }) { item ->
                                TextButton(onClick = { category = item.id }) {
                                    Text(if (category == item.id) "✓ " + item.name else item.name)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = targets.isNotEmpty() && (selectedAction != WeeklySpamReview.Action.CATEGORIZE || category != null),
                    onClick = {
                        action = null
                        result = null
                        busy = true
                        val chosenCategory = category
                        scope.launch {
                            try {
                                result = review.apply(targets, selectedAction, chosenCategory)
                                selected = emptySet()
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                result = -1
                            } finally {
                                busy = false
                            }
                        }
                    }
                ) { Text(stringResource(R.string.weekly_apply)) }
            },
            dismissButton = { TextButton(onClick = { action = null }) { Text(stringResource(R.string.tutorial_cancel)) } }
        )
    }
}

private fun WeeklySpamReview.Action.label(): Int = when (this) {
    WeeklySpamReview.Action.KEEP -> R.string.weekly_keep
    WeeklySpamReview.Action.SPAM -> R.string.qb_header_spam
    WeeklySpamReview.Action.CATEGORIZE -> R.string.qb_header_category
    WeeklySpamReview.Action.SKIP -> R.string.weekly_later
}
