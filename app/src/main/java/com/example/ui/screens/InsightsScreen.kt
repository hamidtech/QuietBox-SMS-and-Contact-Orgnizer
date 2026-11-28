package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.FilterRuleEntity
import com.example.domain.HourlyBucket
import com.example.domain.MessagingAnalyticsSnapshot
import com.example.ui.components.PlatformPill
import com.example.ui.theme.LocalQuietBoxColors
import com.example.util.PlatformIntents

@Composable
fun InsightsScreen(
    analytics: MessagingAnalyticsSnapshot,
    rules: List<FilterRuleEntity>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ext = LocalQuietBoxColors.current
    var selectedHour by remember { mutableStateOf<HourlyBucket?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Habit Insights",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "Local messaging analytics & bottleneck report",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            val report = buildString {
                                appendLine("QuietBox Local Productivity Report")
                                appendLine("Total triaged messages: ${analytics.totalMessages}")
                                appendLine("Distraction shield rate: ${analytics.distractionShieldPercent}%")
                                appendLine("Focus minutes completed: ${analytics.totalFocusMinutes}m")
                                appendLine("Interruptions deflected: ${analytics.focusInterruptionsDeflected}")
                                appendLine(analytics.bottleneckSummary)
                            }
                            PlatformIntents.shareSummaryText(context, "QuietBox Productivity Report", report)
                        },
                        modifier = Modifier.testTag("share_insights_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share productivity report"
                        )
                    }
                }
            }

            // Bottleneck Summary Banner
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Insights,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Bottleneck Diagnosis",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = analytics.bottleneckSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // 2x2 Bento KPI Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiBentoCard(
                            title = "Shield Rate",
                            value = "${analytics.distractionShieldPercent}%",
                            subtitle = "${analytics.spamCount + analytics.blockedCount} blocked/spam",
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        KpiBentoCard(
                            title = "Peak Hour",
                            value = analytics.peakBottleneckHour?.let { String.format("%02d:00", it) } ?: "--:--",
                            subtitle = "Highest message load",
                            accentColor = ext.urgent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiBentoCard(
                            title = "Focus Saved",
                            value = "${analytics.totalFocusMinutes}m",
                            subtitle = "${analytics.focusInterruptionsDeflected} deflected",
                            accentColor = ext.focus,
                            modifier = Modifier.weight(1f)
                        )
                        KpiBentoCard(
                            title = "Noisiest App",
                            value = analytics.topNoisyPlatform?.shortLabel ?: "None",
                            subtitle = "${analytics.totalMessages} total triaged",
                            accentColor = ext.spam,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 24-Hour Bottleneck Stacked Bar Chart
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ext.cardBorder, RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Hourly Interruption Pattern",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Tap bar to inspect",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        HourlyBottleneckChart(
                            buckets = analytics.hourlyBuckets,
                            cleanColor = MaterialTheme.colorScheme.primary,
                            urgentColor = ext.urgent,
                            filteredColor = ext.spam,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            onSelectBucket = { selectedHour = it }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("00:00", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("06:00", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("12:00", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("18:00", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("23:00", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            LegendDot(color = MaterialTheme.colorScheme.primary, label = "Clean")
                            LegendDot(color = ext.urgent, label = "Urgent")
                            LegendDot(color = ext.spam, label = "Blocked/Spam")
                        }

                        selectedHour?.let { bucket ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = String.format(
                                        "%02d:00 – %02d:59: %d clean • %d urgent • %d blocked/spam",
                                        bucket.hour,
                                        bucket.hour,
                                        bucket.cleanCount,
                                        bucket.urgentCount,
                                        bucket.filteredCount
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Platform Breakdown
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ext.cardBorder, RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Platform Noise vs. Signal",
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (analytics.platformStats.isEmpty()) {
                            Text(
                                text = "No platform data yet. Import or share messages to compare noise across Google Messages, Samsung Messages, Truecaller, and social apps.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val maxCount = analytics.platformStats.maxOf { it.totalCount }.coerceAtLeast(1)
                            analytics.platformStats.forEach { stat ->
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        PlatformPill(platform = stat.platform)
                                        Text(
                                            text = "${stat.totalCount} total • ${stat.urgentCount} urgent • ${stat.filteredCount} filtered",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { stat.totalCount.toFloat() / maxCount.toFloat() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = if (stat.filteredCount > stat.urgentCount) {
                                            ext.spam
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Top Filter Rules
            val activeTriggered = rules.filter { it.hitCount > 0 }.sortedByDescending { it.hitCount }
            if (activeTriggered.isNotEmpty()) {
                item {
                    Text(
                        text = "Most Triggered Filter Rules",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                items(items = activeTriggered.take(5), key = { it.id }) { rule ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ext.cardBorder, RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rule.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = rule.pattern,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${rule.hitCount} hits",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun KpiBentoCard(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val ext = LocalQuietBoxColors.current
    Card(
        modifier = modifier.border(1.dp, ext.cardBorder, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = accentColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HourlyBottleneckChart(
    buckets: List<HourlyBucket>,
    cleanColor: Color,
    urgentColor: Color,
    filteredColor: Color,
    trackColor: Color,
    onSelectBucket: (HourlyBucket) -> Unit
) {
    val maxTotal = (buckets.maxOfOrNull { it.total } ?: 0).coerceAtLeast(1)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .pointerInput(buckets) {
                detectTapGestures { offset ->
                    val slotWidth = size.width / 24f
                    val idx = (offset.x / slotWidth).toInt().coerceIn(0, 23)
                    onSelectBucket(buckets[idx])
                }
            }
            .testTag("hourly_bottleneck_chart")
    ) {
        val barSlot = size.width / 24f
        val barWidth = (barSlot * 0.62f).coerceAtLeast(4.dp.toPx())
        val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())

        buckets.forEachIndexed { index, bucket ->
            val left = index * barSlot + (barSlot - barWidth) / 2f
            // Background subtle track
            drawRoundRect(
                color = trackColor.copy(alpha = 0.45f),
                topLeft = Offset(left, 0f),
                size = Size(barWidth, size.height),
                cornerRadius = corner
            )

            if (bucket.total > 0) {
                var currentBottom = size.height
                val segments = listOf(
                    bucket.cleanCount to cleanColor,
                    bucket.urgentCount to urgentColor,
                    bucket.filteredCount to filteredColor
                )
                for ((count, color) in segments) {
                    if (count <= 0) continue
                    val segHeight = (count.toFloat() / maxTotal.toFloat()) * size.height
                    val top = (currentBottom - segHeight).coerceAtLeast(0f)
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(left, top),
                        size = Size(barWidth, currentBottom - top),
                        cornerRadius = corner
                    )
                    currentBottom = top
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
