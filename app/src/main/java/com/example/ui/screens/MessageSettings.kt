package com.example.ui.screens

import com.example.R
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Preview
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Reply
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.local.PendingSmsDeletion
import com.example.data.updates.FilterCatalog
import com.example.domain.ChatOptions
import com.example.domain.ReactionGesture
import com.example.domain.SmsReaction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun ChatSettings(options: ChatOptions, update: (ChatOptions) -> Unit) {
    com.example.ui.components.ChatWallpaperSettings(options, update)
    SettingChoice("Send delay", options.sendDelay, com.example.domain.SendDelay.entries,
        com.example.domain.SendDelay::label) { update(options.copy(sendDelay = it)) }
    Text("Cancel before the countdown ends. Leaving the conversation or changing the draft cancels the delayed send.",
        style = MaterialTheme.typography.bodySmall)
    SettingToggle("Swipe to reply in chat", "Swipe a message bubble to quote it in your reply.",
        options.swipeReply, Icons.Outlined.Reply) { update(options.copy(swipeReply = it)) }
    SettingChoice("Message metadata", options.messageMetadata, com.example.domain.MessageMetadata.entries,
        com.example.domain.MessageMetadata::label, Icons.Outlined.Badge) { update(options.copy(messageMetadata = it)) }
    Text("Operator names use the original number prefix. Ported numbers may use a different network.",
        style = MaterialTheme.typography.bodySmall)
    SettingToggle("Conversation menu icons", "Show common actions in an icon row when you hold a conversation.",
        options.iconMenus, Icons.Outlined.MoreHoriz) { update(options.copy(iconMenus = it)) }
    SettingChoice("Quick reaction", options.reaction, SmsReaction.compatible, { "${it.emoji} ${it.label}" }, Icons.Outlined.SentimentSatisfied) {
        update(options.copy(reaction = it))
    }
    SettingChoice("Reaction gesture", options.gesture, ReactionGesture.entries.filterNot { it == ReactionGesture.LONG_PRESS }, ReactionGesture::label, Icons.Outlined.TouchApp) {
        update(options.copy(gesture = it))
    }
    Text("QuietBox attaches supported quoted SMS reactions to the original message when it can identify it.",
        style = MaterialTheme.typography.bodySmall)
    HorizontalDivider()
    SettingToggle("Page transitions", "Animate navigation between screens.", options.pageMotion, Icons.Outlined.ViewCarousel) { update(options.copy(pageMotion = it)) }
    SettingToggle("Message motion", "Animate new messages and status changes.", options.messageMotion, Icons.Outlined.Animation) { update(options.copy(messageMotion = it)) }
    SettingToggle("Reaction motion", "Animate reaction badges.", options.reactionMotion, Icons.Outlined.AutoAwesome) { update(options.copy(reactionMotion = it)) }
    var showPreview by remember { mutableStateOf(true) }
    var showReaction by remember { mutableStateOf(true) }
    var showMessage by remember { mutableStateOf(true) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.polish_chat_preview), style = MaterialTheme.typography.titleSmall)
            AnimatedVisibility(visible = showPreview,
                enter = if (options.pageMotion) fadeIn() else EnterTransition.None,
                exit = if (options.pageMotion) fadeOut() else ExitTransition.None) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AnimatedVisibility(showMessage,
                        enter = if (options.messageMotion) fadeIn() + scaleIn(initialScale = .97f) else EnterTransition.None,
                        exit = if (options.messageMotion) fadeOut() else ExitTransition.None) {
                        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer) {
                            Text("See you tomorrow!", Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                        }
                    }
                    AnimatedVisibility(visible = showReaction,
                        enter = if (options.reactionMotion) fadeIn() + scaleIn() else EnterTransition.None,
                        exit = if (options.reactionMotion) fadeOut() else ExitTransition.None) {
                        Text(options.reaction.emoji)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { showPreview = !showPreview }) { Text(stringResource(R.string.polish_preview_transition)) }
                TextButton(onClick = { showReaction = !showReaction }, enabled = showPreview) { Text(stringResource(R.string.polish_preview_reaction)) }
            }
            TextButton(onClick = { showMessage = !showMessage }, enabled = showPreview) { Text(stringResource(R.string.polish_preview_message_motion)) }
        }
    }
}

@Composable
fun FilterUpdateSettings(installed: FilterCatalog?, working: Boolean, workRevision: String?) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var downloaded by remember { mutableStateOf<FilterCatalog?>(null) }
    var preserve by remember { mutableStateOf(true) }
    var reapply by remember { mutableStateOf(false) }
    var showChanges by remember { mutableStateOf(true) }
    var packages by remember { mutableStateOf(emptySet<String>()) }
    val worker = com.example.data.updates.CatalogUpdateWorker
    LaunchedEffect(workRevision, working) {
        if (!working) {
            val catalog = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { worker.readPreview(context) }
            if (catalog != downloaded) {
                downloaded = catalog
                packages = catalog?.packages.orEmpty().filter { it.id != "text-rules" }.map { it.id }.toSet()
            }
        }
    }
    Text("Installed catalog: ${installed?.version ?: "Bundled defaults"}", style = MaterialTheme.typography.bodySmall)
    SettingToggle("Keep my changes", "Preserve your edited rules and categories.", preserve, Icons.Outlined.Save) { preserve = it }
    SettingToggle("Show catalog changes", "Show the downloaded rule and sender-list changes.", showChanges, Icons.Outlined.Preview) { showChanges = it }
    SettingToggle("Reclassify existing messages", "Apply the new filters to old SMS and keep your manual spam labels.", reapply, Icons.Outlined.Sync) { reapply = it }
    Button(enabled = !working, onClick = { worker.enqueue(context, false, emptySet(), preserve, reapply) }) {
        Text(stringResource(R.string.polish_refresh_catalog))
    }
    if (working) LinearProgressIndicator(Modifier.fillMaxWidth())

    downloaded?.let { catalog ->
        HorizontalDivider()
        Text("Catalog ${catalog.version}", style = MaterialTheme.typography.titleMedium)
        Text("${catalog.rules.size} rules · ${catalog.categories.size} categories · ${catalog.allowedSenders.size} allowed senders")
        catalog.packages.forEach { section ->
            SettingToggle(section.name, "", section.id in packages) { selected ->
                packages = if (selected) packages + section.id else packages - section.id
            }
        }
        val ruleChanges = catalogDiff(installed?.rules?.associateBy { it.name }, catalog.rules.associateBy { it.name })
        val categoryChanges = catalogDiff(installed?.categories?.associateBy { it.id }, catalog.categories.associateBy { it.id })
        if (showChanges) ruleChanges.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
        if (showChanges) categoryChanges.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
        val before = installed?.allowedSenders.orEmpty().toSet()
        val after = catalog.allowedSenders.toSet()
        if (before != after) Text("Allowed senders: +${(after - before).size} / −${(before - after).size}", style = MaterialTheme.typography.bodySmall)
        if (ruleChanges.isEmpty() && categoryChanges.isEmpty() && before == after) Text(stringResource(R.string.polish_catalog_no_change))
        Button(enabled = !working && (catalog.packages.isEmpty() || packages.isNotEmpty()), onClick = {
            worker.enqueue(context, true, packages, preserve, reapply)
        }) { Text(stringResource(R.string.polish_catalog_apply)) }
        TextButton(enabled = !working, onClick = {
            worker.clearPreview(context)
            downloaded = null
        }) { Text(stringResource(R.string.polish_dismiss_preview)) }
    }
}

private fun <T> catalogDiff(before: Map<String, T>?, after: Map<String, T>): List<String> {
    if (before == null) return after.keys.toList()
    return (before.keys + after.keys).mapNotNull { key ->
        when {
            key !in before -> "Added: $key"
            key !in after -> "Removed: $key"
            before[key] != after[key] -> "Updated: $key"
            else -> null
        }
    }
}

@Composable
fun TrashSettings(
    pending: List<PendingSmsDeletion>,
    now: Long,
    restore: (String) -> Unit,
    scanCodes: suspend () -> List<com.example.data.local.InboxMessageEntity>,
    trashCodes: suspend (Set<Long>) -> Int
) {
    val scope = rememberCoroutineScope()
    var candidates by remember { mutableStateOf<List<com.example.data.local.InboxMessageEntity>?>(null) }
    var grouped by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(emptySet<Long>()) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    Text(stringResource(R.string.polish_trash_messages), style = MaterialTheme.typography.titleMedium)
    val batches = pending.filter { it.undoUntilMillis > now }.groupBy { it.batchId }
    if (batches.isEmpty()) Text(stringResource(R.string.polish_empty_trash), style = MaterialTheme.typography.bodyMedium)
    batches.forEach { (batch, items) ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(items.first().address)
                Text("${items.size} SMS · ${android.text.format.DateUtils.getRelativeTimeSpanString(items.first().undoUntilMillis)}",
                    style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = { restore(batch) }) { Text(stringResource(R.string.audit_backup_restore)) }
        }
    }
    HorizontalDivider()
    Text(stringResource(R.string.polish_codes), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.polish_old_codes_explain))
    Button(enabled = !busy, onClick = {
        scope.launch {
            busy = true
            try {
                candidates = scanCodes()
                selected = emptySet()
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                result = error.message ?: "Could not scan messages."
            } finally { busy = false }
        }
    }) { Text(stringResource(R.string.polish_scan_old_codes)) }
    val rows = candidates
    if (rows != null) AlertDialog(
        onDismissRequest = { candidates = null },
        title = { Text("${rows.size} old verification messages") },
        text = {
            Column {
                SettingToggle("Group by sender", "Select matching codes by sender.", grouped, Icons.Outlined.Groups) { grouped = it }
                TextButton(onClick = { selected = if (selected.size == rows.size) emptySet() else rows.map { it.id }.toSet() }) {
                    Text(if (selected.size == rows.size) "Clear selection" else "Select all")
                }
                val groups = if (grouped) rows.groupBy { it.senderHandle }.values.toList() else rows.map(::listOf)
                androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 280.dp)) {
                    items(groups.size) { index ->
                        val group = groups[index]
                        val ids = group.map { it.id }.toSet()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TriStateCheckbox(
                                state = when {
                                    selected.containsAll(ids) -> androidx.compose.ui.state.ToggleableState.On
                                    ids.any(selected::contains) -> androidx.compose.ui.state.ToggleableState.Indeterminate
                                    else -> androidx.compose.ui.state.ToggleableState.Off
                                },
                                onClick = { selected = if (selected.containsAll(ids)) selected - ids else selected + ids }
                            )
                            Column {
                                Text(group.first().senderHandle)
                                Text(if (grouped) "${group.size} code messages" else group.first().body,
                                    style = MaterialTheme.typography.bodySmall, maxLines = 2)
                            }
                        }
                    }
                }
                if (rows.isNotEmpty()) Text(stringResource(R.string.polish_selected_recover))
            }
        },
        confirmButton = {
            TextButton(enabled = selected.isNotEmpty(), onClick = {
                val requested = selected
                candidates = null
                scope.launch {
                    busy = true
                    try {
                        result = "Moved ${trashCodes(requested)} SMS to Trash."
                    } catch (error: Exception) {
                        if (error is CancellationException) throw error
                        result = error.message ?: "Could not move messages."
                    } finally { busy = false }
                }
            }) { Text(stringResource(R.string.audit_trash)) }
        },
        dismissButton = { TextButton(onClick = { candidates = null }) { Text(stringResource(R.string.tutorial_cancel)) } }
    )
    result?.let { Text(it) }
}
