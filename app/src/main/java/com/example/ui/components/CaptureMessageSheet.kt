package com.example.ui.components

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.FilterEngine
import com.example.domain.FilterEvaluationResult
import com.example.domain.MessagePlatform
import com.example.domain.ParsedSharePayload

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CaptureMessageSheet(
    initialDraft: ParsedSharePayload?,
    evaluatePreview: (String, String, String, String, MessagePlatform) -> FilterEvaluationResult,
    onDismiss: () -> Unit,
    onSubmit: (sender: String, handle: String, subject: String, body: String, platform: MessagePlatform) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedPlatform by remember(initialDraft) {
        mutableStateOf(initialDraft?.platformHint ?: MessagePlatform.GOOGLE_MESSAGES)
    }
    var sender by remember(initialDraft) {
        mutableStateOf(initialDraft?.sender.orEmpty())
    }
    var senderHandle by remember(initialDraft) {
        mutableStateOf(initialDraft?.senderHandle.orEmpty())
    }
    var subject by remember(initialDraft) {
        mutableStateOf(initialDraft?.subject.orEmpty())
    }
    var body by remember(initialDraft) {
        mutableStateOf(initialDraft?.body.orEmpty())
    }

    val livePreview = remember(sender, senderHandle, subject, body, selectedPlatform) {
        if (body.isBlank() && sender.isBlank()) {
            null
        } else {
            evaluatePreview(sender, senderHandle, subject, body, selectedPlatform)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Import & Triage Message",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Processed 100% locally on your device",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                        if (!clip.isNullOrBlank()) {
                            val parsed = FilterEngine.parseSharedPayload(null, clip)
                            selectedPlatform = parsed.platformHint
                            if (sender.isBlank()) sender = parsed.sender
                            if (senderHandle.isBlank()) senderHandle = parsed.senderHandle
                            body = parsed.body
                        }
                    },
                    modifier = Modifier.testTag("paste_clipboard_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentPaste,
                        contentDescription = "Paste from clipboard",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text("Paste")
                }
            }

            Text(
                text = "Source Platform",
                style = MaterialTheme.typography.labelLarge
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MessagePlatform.entries.forEach { platform ->
                    FilterChip(
                        selected = selectedPlatform == platform,
                        onClick = { selectedPlatform = platform },
                        label = { Text(platform.shortLabel) },
                        modifier = Modifier.testTag("capture_platform_${platform.name.lowercase()}")
                    )
                }
            }

            OutlinedTextField(
                value = sender,
                onValueChange = { sender = it },
                label = { Text("Sender Name") },
                placeholder = { Text("e.g., Maya Chen or Truecaller Alert") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("capture_sender_input")
            )

            OutlinedTextField(
                value = senderHandle,
                onValueChange = { senderHandle = it },
                label = { Text("Phone / Handle (optional)") },
                placeholder = { Text("e.g., +1 555 019 4821 or @handle") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("capture_handle_input")
            )

            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it },
                label = { Text("Subject / Context (optional)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("capture_subject_input")
            )

            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text("Message Content") },
                placeholder = { Text("Paste or type message text to filter...") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("capture_body_input")
            )

            if (livePreview != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FilterAlt,
                            contentDescription = "Live filter prediction",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Filter Prediction:",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                PriorityBadge(priority = livePreview.priority)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = livePreview.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    onSubmit(
                        sender.ifBlank { "Unknown Sender" },
                        senderHandle,
                        subject,
                        body,
                        selectedPlatform
                    )
                },
                enabled = body.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("capture_submit_button")
            ) {
                Text("Triage & Save Locally")
            }
        }
    }
}
