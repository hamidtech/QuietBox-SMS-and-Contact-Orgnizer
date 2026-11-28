package com.example.ui.screens

import android.text.format.DateFormat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.FocusAndPrivacyPrefs
import com.example.data.local.FocusSessionEntity
import com.example.ui.theme.LocalQuietBoxColors
import java.util.Date

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusScreen(
    prefs: FocusAndPrivacyPrefs,
    isFocusActive: Boolean,
    remainingSeconds: Long,
    sessions: List<FocusSessionEntity>,
    onStartFocus: (label: String, minutes: Int) -> Unit,
    onStopFocus: () -> Unit,
    onSetStrictMode: (Boolean) -> Unit,
    onSetAllowUrgentVip: (Boolean) -> Unit,
    onAddFocusKeyword: (String) -> Unit,
    onRemoveFocusKeyword: (String) -> Unit,
    onUpdateWorkSchedule: (enabled: Boolean, startHour: Int, endHour: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalQuietBoxColors.current
    var selectedMinutes by remember { mutableIntStateOf(25) }
    var sessionLabel by remember { mutableStateOf("Deep Work") }
    var newKeyword by remember { mutableStateOf("") }

    val totalPlannedSeconds = (prefs.focusPlannedMinutes * 60L).coerceAtLeast(1L)
    val targetProgress = if (isFocusActive) {
        (remainingSeconds.toFloat() / totalPlannedSeconds.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 500),
        label = "focus_ring_progress"
    )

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
                Column {
                    Text(
                        text = "Focus Shield",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Block distraction keywords & hold low-priority chats during work",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Hero Timer Card with Focus Shield Artwork
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ext.cardBorder, RoundedCornerShape(24.dp)),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_focus_shield),
                                contentDescription = "Focus Shield banner artwork",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Black.copy(alpha = 0.15f),
                                                Color.Black.copy(alpha = 0.62f)
                                            )
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = if (isFocusActive) prefs.focusLabel else "Ready for Deep Work",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White
                                    )
                                    Text(
                                        text = if (isFocusActive) {
                                            "${prefs.focusBlockedCounter} distraction(s) shielded this session"
                                        } else {
                                            "Auto-blocks distraction keywords while active"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                }
                                Surface(
                                    color = if (isFocusActive) ext.focus else MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = if (isFocusActive) "ACTIVE" else "STANDBY",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Countdown Ring
                            val ringTrack = MaterialTheme.colorScheme.surfaceVariant
                            val ringActive = if (isFocusActive) ext.focus else MaterialTheme.colorScheme.primary
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(164.dp)
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = 12.dp.toPx()
                                    val inset = stroke / 2f
                                    val arcSize = Size(size.width - stroke, size.height - stroke)
                                    drawArc(
                                        color = ringTrack,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = ringActive,
                                        startAngle = -90f,
                                        sweepAngle = 360f * animatedProgress,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    val displayMins = if (isFocusActive) remainingSeconds / 60 else selectedMinutes.toLong()
                                    val displaySecs = if (isFocusActive) remainingSeconds % 60 else 0L
                                    Text(
                                        text = String.format("%02d:%02d", displayMins, displaySecs),
                                        style = MaterialTheme.typography.displaySmall
                                    )
                                    Text(
                                        text = if (isFocusActive) "Remaining" else "Planned",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (!isFocusActive) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(15, 25, 45, 90).forEach { mins ->
                                        FilterChip(
                                            selected = selectedMinutes == mins,
                                            onClick = { selectedMinutes = mins },
                                            label = { Text("${mins}m") },
                                            modifier = Modifier.testTag("focus_preset_$mins")
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = sessionLabel,
                                    onValueChange = { sessionLabel = it },
                                    label = { Text("Focus Session Goal") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("focus_label_input")
                                )
                                Button(
                                    onClick = { onStartFocus(sessionLabel, selectedMinutes) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("start_focus_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "Start focus session",
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.size(8.dp))
                                    Text("Activate Focus Shield (${selectedMinutes}m)")
                                }
                            } else {
                                Button(
                                    onClick = onStopFocus,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("stop_focus_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Stop,
                                        contentDescription = "End focus session",
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.size(8.dp))
                                    Text("End Focus Session Early")
                                }
                            }
                        }
                    }
                }
            }

            // Focus Behavior Toggles
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ext.cardBorder, RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Distraction Guardrails",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text("Hold Non-Urgent Messages in Digest", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Keeps normal chats out of Clean Inbox until Focus finishes",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.focusStrictMode,
                                onCheckedChange = onSetStrictMode,
                                modifier = Modifier.testTag("focus_strict_switch")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text("Allow Urgent VIP Rules Through", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Emergency & priority rules can bypass Focus Shield",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.focusAllowUrgentVip,
                                onCheckedChange = onSetAllowUrgentVip,
                                modifier = Modifier.testTag("focus_vip_switch")
                            )
                        }
                    }
                }
            }

            // Work-Distraction Keyword Blocker
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ext.cardBorder, RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = ext.focus
                            )
                            Text(
                                text = "Focus Keyword Blocker",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "Messages containing these keywords are automatically blocked whenever Focus Mode or Work Hours are active.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newKeyword,
                                onValueChange = { newKeyword = it },
                                label = { Text("Add distraction keyword") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("focus_keyword_input")
                            )
                            Button(
                                onClick = {
                                    onAddFocusKeyword(newKeyword)
                                    newKeyword = ""
                                },
                                enabled = newKeyword.isNotBlank(),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("add_focus_keyword_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Add keyword")
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            prefs.focusDistractionKeywords.sorted().forEach { keyword ->
                                InputChip(
                                    selected = true,
                                    onClick = { onRemoveFocusKeyword(keyword) },
                                    label = { Text(keyword) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Remove $keyword",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("focus_keyword_chip_$keyword")
                                )
                            }
                        }
                    }
                }
            }

            // Scheduled Work Hours
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ext.cardBorder, RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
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
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text("Daily Work Hours Shield", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = String.format(
                                            "Active %02d:00 – %02d:00 automatically",
                                            prefs.workStartHour,
                                            prefs.workEndHour
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = prefs.workScheduleEnabled,
                                onCheckedChange = {
                                    onUpdateWorkSchedule(it, prefs.workStartHour, prefs.workEndHour)
                                },
                                modifier = Modifier.testTag("work_schedule_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HourStepper(
                                label = "Start",
                                hour = prefs.workStartHour,
                                onChange = {
                                    onUpdateWorkSchedule(prefs.workScheduleEnabled, it, prefs.workEndHour)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            HourStepper(
                                label = "End",
                                hour = prefs.workEndHour,
                                onChange = {
                                    onUpdateWorkSchedule(prefs.workScheduleEnabled, prefs.workStartHour, it)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (sessions.isNotEmpty()) {
                item {
                    Text(
                        text = "Completed Focus Sessions",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(items = sessions.take(6), key = { it.id }) { session ->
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
                            Column {
                                Text(
                                    text = session.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = DateFormat.format("MMM d • h:mm a", Date(session.completedAtMillis)).toString(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                val mins = (session.actualFocusedSeconds / 60).coerceAtLeast(1)
                                Text(
                                    text = "${mins}m focused",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${session.blockedCount} blocked",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun HourStepper(
    label: String,
    hour: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(String.format("%02d:00", hour), style = MaterialTheme.typography.titleSmall)
            }
            Row {
                IconButton(onClick = { onChange((hour + 23) % 24) }) {
                    Text("−", style = MaterialTheme.typography.titleMedium)
                }
                IconButton(onClick = { onChange((hour + 1) % 24) }) {
                    Text("+", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
