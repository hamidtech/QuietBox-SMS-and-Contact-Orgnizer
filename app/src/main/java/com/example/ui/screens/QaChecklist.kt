package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R

private enum class QaResult(val label: Int) {
    PENDING(R.string.qa_pending), PASS(R.string.qa_pass), FAIL(R.string.qa_fail), BLOCKED(R.string.qa_blocked)
}

private enum class QaArea(val title: Int, val cases: Int) {
    SETUP(R.string.qa_setup, R.array.qa_setup_cases),
    INBOX(R.string.qa_inbox, R.array.qa_inbox_cases),
    CHAT(R.string.qa_chat, R.array.qa_chat_cases),
    ALERTS(R.string.qa_alerts, R.array.qa_alert_cases),
    TOOLS(R.string.qa_tools, R.array.qa_tools_cases),
    UI(R.string.qa_ui, R.array.qa_ui_cases)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QaChecklist() {
    val context = LocalContext.current
    val store = remember(context) { context.getSharedPreferences("manual_qa_results", Context.MODE_PRIVATE) }
    val profiles = stringArrayResource(R.array.qa_profiles)
    var profile by rememberSaveable { mutableIntStateOf(0) }
    var menuOpen by remember { mutableStateOf(false) }
    val config = LocalConfiguration.current
    // Isolate results by installed build, device/display configuration and selected test profile.
    val scope = "${BuildConfig.VERSION_CODE}:${android.os.Build.VERSION.SDK_INT}:${config.screenWidthDp}x${config.screenHeightDp}:${config.fontScale}:${config.locales.toLanguageTags()}:${config.uiMode}:$profile:"
    val changes = remember(scope) { mutableStateMapOf<String, QaResult>() }
    var selectedArea by rememberSaveable { mutableIntStateOf(0) }
    val area = QaArea.entries[selectedArea]
    val cases = stringArrayResource(area.cases)
    fun status(id: String): QaResult = changes[id]
        ?: QaResult.entries.firstOrNull { it.name == store.getString(scope + id, null) }
        ?: QaResult.PENDING

    Text(stringResource(R.string.qa_manual_note), style = MaterialTheme.typography.bodyMedium)
    Box {
        OutlinedButton(onClick = { menuOpen = true }) {
            Text(profiles[profile])
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            profiles.forEachIndexed { index, title ->
                DropdownMenuItem(text = { Text(title) }, onClick = { profile = index; menuOpen = false })
            }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        QaArea.entries.forEachIndexed { index, entry ->
            FilterChip(selected = selectedArea == index, onClick = { selectedArea = index },
                label = { Text(stringResource(entry.title)) })
        }
    }
    Text(stringResource(R.string.qa_progress,
        cases.count { status(it.substringBefore('|')) == QaResult.PASS }, cases.size))
    cases.forEach { item ->
        val id = item.substringBefore('|')
        val description = item.substringAfter('|')
        Column(Modifier.testTag("qa-$id").widthIn(max = 720.dp).fillMaxWidth().padding(vertical = 8.dp)) {
            Text(description, style = MaterialTheme.typography.bodyLarge)
            val current = status(id)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QaResult.entries.forEach { result ->
                    FilterChip(selected = current == result, onClick = {
                        changes[id] = result
                        store.edit().putString(scope + id, result.name).apply()
                    }, label = { Text(stringResource(result.label)) })
                }
            }
        }
        HorizontalDivider()
    }
}
