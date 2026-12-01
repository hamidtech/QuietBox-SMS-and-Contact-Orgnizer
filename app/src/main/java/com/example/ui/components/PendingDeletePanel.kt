package com.example.ui.components

import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import com.example.data.local.PendingSmsDeletion
import kotlinx.coroutines.delay

@Composable
fun DeleteUndoNotice(
    batch: String,
    onUndo: (String) -> Unit,
    onDismiss: (String) -> Unit
) {
    var progress by remember(batch) { mutableFloatStateOf(1f) }
    val accessibility = LocalAccessibilityManager.current
    val timeout = accessibility?.calculateRecommendedTimeoutMillis(5_000, containsIcons = true,
        containsText = true, containsControls = true)?.coerceIn(5_000, 300_000) ?: 5_000
    LaunchedEffect(batch, timeout) {
        repeat(50) {
            delay(timeout / 50)
            progress = 1f - (it + 1) / 50f
        }
        onDismiss(batch)
    }
    Snackbar(
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        action = { TextButton(onClick = { onUndo(batch) }) { Text(stringResource(R.string.qb_undo)) } }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(progress = { progress }, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Text(stringResource(R.string.qb_moved_pending))
        }
    }
}

@Composable
fun PendingDeletionRow(rows: List<PendingSmsDeletion>, now: Long, onUndo: (String) -> Unit) {
    val item = rows.first()
    val seconds = ((item.undoUntilMillis - now + 999) / 1_000).coerceAtLeast(0)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (seconds > 0) "${rows.size} SMS · Undo for ${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
            else "${rows.size} SMS · Waiting for Android to finish deletion",
            Modifier.weight(1f)
        )
        TextButton(onClick = { onUndo(item.batchId) }, enabled = seconds > 0) { Text(stringResource(R.string.qb_undo)) }
    }
}
