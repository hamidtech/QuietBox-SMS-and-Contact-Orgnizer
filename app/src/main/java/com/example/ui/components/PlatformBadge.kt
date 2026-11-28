package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.MessagePlatform
import com.example.domain.MessagePriority
import com.example.ui.theme.LocalQuietBoxColors

data class PlatformVisuals(
    val accent: Color,
    val container: Color,
    val icon: ImageVector
)

@Composable
fun platformVisuals(platform: MessagePlatform): PlatformVisuals {
    return when (platform) {
        MessagePlatform.GOOGLE_MESSAGES -> PlatformVisuals(
            accent = Color(0xFF1A73E8),
            container = Color(0xFFE8F0FE),
            icon = Icons.Filled.Sms
        )
        MessagePlatform.SAMSUNG_MESSAGES -> PlatformVisuals(
            accent = Color(0xFF0381FE),
            container = Color(0xFFE3F2FD),
            icon = Icons.AutoMirrored.Filled.Chat
        )
        MessagePlatform.TRUECALLER -> PlatformVisuals(
            accent = Color(0xFF0087FF),
            container = Color(0xFFE1F3FF),
            icon = Icons.Filled.Call
        )
        MessagePlatform.WHATSAPP -> PlatformVisuals(
            accent = Color(0xFF1B8A4E),
            container = Color(0xFFE2F5EA),
            icon = Icons.Filled.Forum
        )
        MessagePlatform.TELEGRAM -> PlatformVisuals(
            accent = Color(0xFF229ED9),
            container = Color(0xFFE3F5FC),
            icon = Icons.Filled.Forum
        )
        MessagePlatform.INSTAGRAM -> PlatformVisuals(
            accent = Color(0xFFC13584),
            container = Color(0xFFFCE8F3),
            icon = Icons.Filled.AlternateEmail
        )
        MessagePlatform.SLACK -> PlatformVisuals(
            accent = Color(0xFF611F69),
            container = Color(0xFFF4EAF5),
            icon = Icons.Filled.Forum
        )
        MessagePlatform.X_TWITTER -> PlatformVisuals(
            accent = MaterialTheme.colorScheme.onSurface,
            container = MaterialTheme.colorScheme.surfaceVariant,
            icon = Icons.Filled.AlternateEmail
        )
        MessagePlatform.OTHER -> PlatformVisuals(
            accent = MaterialTheme.colorScheme.primary,
            container = MaterialTheme.colorScheme.primaryContainer,
            icon = Icons.Filled.Notifications
        )
    }
}

@Composable
fun PlatformPill(
    platform: MessagePlatform,
    modifier: Modifier = Modifier
) {
    val visuals = platformVisuals(platform)
    Surface(
        modifier = modifier,
        color = visuals.container,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(visuals.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = visuals.icon,
                    contentDescription = platform.displayName,
                    tint = Color.White,
                    modifier = Modifier.size(10.dp)
                )
            }
            Text(
                text = platform.shortLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = visuals.accent
            )
        }
    }
}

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
