package com.example.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.domain.MessagePriority
import com.example.ui.theme.LocalQuietBoxColors

@Composable
fun PriorityBadge(
    priority: MessagePriority,
    modifier: Modifier = Modifier
) {
    val ext = LocalQuietBoxColors.current
    val (bg, fg) = when (priority) {
        MessagePriority.URGENT -> ext.urgentContainer to ext.onUrgentContainer
        MessagePriority.NORMAL -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        MessagePriority.DIGEST -> ext.focusContainer to ext.onFocusContainer
        MessagePriority.SPAM -> ext.spamContainer to ext.onSpamContainer
        MessagePriority.BLOCKED -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = priority.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
