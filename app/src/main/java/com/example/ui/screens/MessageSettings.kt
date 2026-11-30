package com.example.ui.screens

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
    SettingChoice("Quick reaction", options.reaction, SmsReaction.compatible, { "${it.emoji} ${it.label}" }) {
        update(options.copy(reaction = it))
    }
    SettingChoice("Reaction gesture", options.gesture, ReactionGesture.entries, ReactionGesture::label) {
        update(options.copy(gesture = it))
    }
    Text("QuietBox attaches supported quoted SMS reactions to the original message when it can identify it.",
        style = MaterialTheme.typography.bodySmall)
    HorizontalDivider()
    SettingToggle("Page transitions", "Animate navigation between screens.", options.pageMotion) { update(options.copy(pageMotion = it)) }
    SettingToggle("Message motion", "Animate new messages and status changes.", options.messageMotion) { update(options.copy(messageMotion = it)) }
    SettingToggle("Reaction motion", "Animate reaction badges.", options.reactionMotion) { update(options.copy(reactionMotion = it)) }
    var showPreview by remember { mutableStateOf(true) }
    var showReaction by remember { mutableStateOf(true) }
    var showMessage by remember { mutableStateOf(true) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Chat preview", style = MaterialTheme.typography.titleSmall)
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
                TextButton(onClick = { showPreview = !showPreview }) { Text("Preview transition") }
                TextButton(onClick = { showReaction = !showReaction }, enabled = showPreview) { Text("Preview reaction") }
            }
            TextButton(onClick = { showMessage = !showMessage }, enabled = showPreview) { Text("Preview message motion") }
        }
    }
}

@Composable
fun FilterUpdateSettings(installed: FilterCatalog?, apply: suspend (FilterCatalog, Set<String>, Boolean, Boolean) -> Unit) {
    var downloaded by remember { mutableStateOf<FilterCatalog?>(null) }
    var preserve by remember { mutableStateOf(true) }
    var reapply by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf(true) }
    var working by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var packages by remember { mutableStateOf(emptySet<String>()) }
    val scope = rememberCoroutineScope()

    Text("Installed catalog: ${installed?.version ?: "Bundled defaults"}", style = MaterialTheme.typography.bodySmall)
    SettingToggle("Keep my changes", "Preserve your edited rules and categories.", preserve) { preserve = it }
    SettingToggle("Preview before applying", "Review the downloaded rules and sender lists.", preview) { preview = it }
    SettingToggle("Reclassify existing messages", "Apply the new filters to old SMS and keep your manual spam labels.", reapply) { reapply = it }
    fun run(operation: suspend () -> Unit) {
        scope.launch {
            working = true
            notice = null
            try {
                operation()
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                notice = error.message ?: "Could not update filters."
            } finally {
                working = false
            }
        }
    }
    Button(enabled = !working, onClick = {
        val shouldPreview = preview
        val keep = preserve
        val scan = reapply
        run {
            val catalog = FilterCatalog.download()
            if (shouldPreview || catalog.packages.isNotEmpty()) {
                packages = catalog.packages.filter { it.id != "text-rules" }.map { it.id }.toSet()
                downloaded = catalog
            } else {
                apply(catalog, emptySet(), keep, scan)
                notice = "Catalog ${catalog.version} applied."
            }
        }
    }) { Text("Refresh from GitHub") }
    if (working) LinearProgressIndicator(Modifier.fillMaxWidth())
    notice?.let { Text(it) }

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
        if (preview) ruleChanges.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
        if (preview) categoryChanges.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
        val before = installed?.allowedSenders.orEmpty().toSet()
        val after = catalog.allowedSenders.toSet()
        if (before != after) Text("Allowed senders: +${(after - before).size} / −${(before - after).size}", style = MaterialTheme.typography.bodySmall)
        if (ruleChanges.isEmpty() && categoryChanges.isEmpty() && before == after) Text("No changes to the installed catalog.")
        Button(enabled = !working && (catalog.packages.isEmpty() || packages.isNotEmpty()), onClick = {
            val keep = preserve
            val scan = reapply
            run {
                apply(catalog, packages, keep, scan)
                notice = "Catalog ${catalog.version} applied."
                downloaded = null
            }
        }) { Text("Apply catalog") }
        TextButton(onClick = { downloaded = null }) { Text("Dismiss preview") }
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
    countCodes: suspend () -> Int,
    trashCodes: suspend () -> Int
) {
    val scope = rememberCoroutineScope()
    var candidates by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    Text("Deleted messages", style = MaterialTheme.typography.titleMedium)
    val batches = pending.filter { it.undoUntilMillis > now }.groupBy { it.batchId }
    if (batches.isEmpty()) Text("Trash is empty", style = MaterialTheme.typography.bodyMedium)
    batches.forEach { (batch, items) ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(items.first().address)
                Text("${items.size} SMS · ${android.text.format.DateUtils.getRelativeTimeSpanString(items.first().undoUntilMillis)}",
                    style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = { restore(batch) }) { Text("Restore") }
        }
    }
    HorizontalDivider()
    Text("Verification codes", style = MaterialTheme.typography.titleMedium)
    Text("Find read verification-code messages older than seven days. Starred messages are kept.")
    Button(enabled = !busy, onClick = {
        scope.launch {
            busy = true
            try { candidates = countCodes() } finally { busy = false }
        }
    }) { Text("Scan old codes") }
    val count = candidates
    if (count != null) AlertDialog(
        onDismissRequest = { candidates = null },
        title = { Text("$count old verification messages") },
        text = { Text("Move the matching messages to Trash for up to 30 days?") },
        confirmButton = {
            TextButton(enabled = count > 0, onClick = {
                candidates = null
                scope.launch {
                    busy = true
                    try {
                        result = "Moved ${trashCodes()} SMS to Trash."
                    } catch (error: Exception) {
                        if (error is CancellationException) throw error
                        result = error.message ?: "Could not move messages."
                    } finally { busy = false }
                }
            }) { Text("Move to trash") }
        },
        dismissButton = { TextButton(onClick = { candidates = null }) { Text("Cancel") } }
    )
    result?.let { Text(it) }
}
