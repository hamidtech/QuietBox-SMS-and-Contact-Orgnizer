package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
    var result by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    val targets = remember(state.candidates, selected) { state.candidates.filter { it.message.id in selected } }
    val groups = remember(state.candidates) { state.candidates.groupBy { DeviceSms.numberKey(it.message.senderHandle) } }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.weekly_title)) },
            navigationIcon = { BackIconButton(onClick = onExit) }
        )
        if (targets.isNotEmpty()) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                    Text(stringResource(R.string.weekly_selected, targets.size), style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        WeeklySpamReview.Action.entries.forEach { option ->
                            TextButton(onClick = { action = option; category = null }, enabled = !busy) {
                                Text(stringResource(option.label()))
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider()
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            result?.let { count -> item(key = "result") { Text(stringResource(R.string.weekly_completed, count)) } }
            if (groups.isEmpty()) item(key = "empty") { Text(stringResource(R.string.weekly_empty)) }
            groups.forEach { (key, messages) ->
                item(key = "sender:$key") {
                    val address = messages.first().message.senderHandle
                    Text(android.text.BidiFormatter.getInstance().unicodeWrap(address),
                        style = MaterialTheme.typography.titleMedium)
                }
                items(messages, key = { it.message.id }) { item ->
                    Card(Modifier.fillMaxWidth()) {
                        val checked = item.message.id in selected
                        Row(
                            Modifier.fillMaxWidth().toggleable(checked, enabled = !busy, role = Role.Checkbox) {
                                selected = if (it) selected + item.message.id else selected - item.message.id
                            }.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Checkbox(checked = checked, onCheckedChange = null, enabled = !busy)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(item.message.body)
                                Text(stringResource(if (item.skipped) R.string.weekly_skipped else R.string.weekly_model_reason),
                                    style = MaterialTheme.typography.bodySmall)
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
                        LazyColumn(Modifier.heightIn(max = 220.dp)) {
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
                        busy = true
                        val chosenCategory = category
                        scope.launch {
                            try {
                                result = review.apply(targets, selectedAction, chosenCategory)
                                selected = emptySet()
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                result = 0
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
