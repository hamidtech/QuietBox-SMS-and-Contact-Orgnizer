package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.UserPreferencesRepository
import com.example.data.sms.SpamCandidateWorkflow
import com.example.domain.CandidateClassification
import com.example.ui.theme.QuietBoxTheme
import kotlinx.coroutines.launch

class SpamCandidateActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getLongExtra(SMS_ID, -1)
        if (id < 0L) { finish(); return }
        val fromNotification = intent.getBooleanExtra(FROM_NOTIFICATION, false)
        val expectedDate = intent.getLongExtra(RECEIVED_AT, -1L)
        val categoriesFlow = UserPreferencesRepository(this).categoriesFlow
        setContent {
            QuietBoxTheme {
                val categories by categoriesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
                val scope = rememberCoroutineScope()
                var loading by remember { mutableStateOf(true) }
                var source by remember { mutableStateOf<SpamCandidateWorkflow.Source?>(null) }
                var senderType by remember { mutableStateOf("") }
                var usingKeywords by rememberSaveable { mutableStateOf(false) }
                var selected by rememberSaveable { mutableStateOf("") }
                var custom by rememberSaveable { mutableStateOf("") }
                var category by rememberSaveable { mutableStateOf("spam") }
                var dropdown by remember { mutableStateOf(false) }
                var saving by remember { mutableStateOf(false) }
                var status by rememberSaveable { mutableStateOf<String?>(null) }
                var reviewed by rememberSaveable { mutableStateOf(false) }
                var undoOperation by rememberSaveable { mutableStateOf<String?>(null) }
                LaunchedEffect(id) {
                    source = try {
                        SpamCandidateWorkflow.readIncoming(this@SpamCandidateActivity, id)
                            ?.takeIf { expectedDate < 0 || it.receivedAt == expectedDate }
                            ?.takeIf {
                                if (fromNotification) {
                                    SpamCandidateWorkflow.isNotificationEligible(
                                        this@SpamCandidateActivity, it.id, it.address, it.receivedAt
                                    )
                                } else SpamCandidateWorkflow.isEligible(this@SpamCandidateActivity, it.address)
                            }
                    } catch (error: Exception) {
                        if (error is kotlinx.coroutines.CancellationException) throw error
                        null
                    }
                    senderType = source?.let { SpamCandidateWorkflow.senderType(this@SpamCandidateActivity, it.address) }.orEmpty()
                    loading = false
                }
                val message = source
                val categoryName = categories.firstOrNull { it.id == category }?.name
                val targetLabel = categoryName ?: stringResource(R.string.qb_spam_destination)
                val saveFailed = stringResource(R.string.qb_spam_review_save_failed)
                val spamSaved = stringResource(R.string.qb_spam_review_spam_saved)
                val categorySaved = stringResource(R.string.qb_spam_review_category_saved, targetLabel)
                val suggestions = remember(message) { CandidateClassification.words(message?.body.orEmpty()).take(12) }
                val terms = selected.split('|').filter(String::isNotBlank)
                val keywords = (terms + listOfNotNull(custom.trim().takeIf(String::isNotBlank))).distinct()
                val valid = !usingKeywords || CandidateClassification.validKeywords(keywords, message?.body.orEmpty())
                AlertDialog(
                    onDismissRequest = { if (!saving) finish() },
                    title = { Text("Review spam candidate") },
                    text = {
                        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (loading) CircularProgressIndicator()
                            else if (reviewed) Text(status.orEmpty())
                            else if (message == null) Text("This message is unavailable or no longer eligible for review.")
                            else {
                                Text(senderType, color = if (senderType == "Unknown mobile number")
                                    MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.tertiary)
                                Text(message.address, style = MaterialTheme.typography.bodyMedium)
                                if (senderType != "Unknown mobile number") {
                                    Text("Sender type alone does not indicate spam or fraud.", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(message.body, style = MaterialTheme.typography.bodyMedium, maxLines = 5)
                                CandidateChoice(stringResource(R.string.qb_spam_exact_sender), !usingKeywords) {
                                    usingKeywords = false
                                    category = "spam"
                                }
                                CandidateChoice(stringResource(R.string.qb_spam_all_terms), usingKeywords) { usingKeywords = true }
                                if (usingKeywords) {
                                    suggestions.forEach { word ->
                                        CandidateChoice(word, word in terms) {
                                            selected = (if (word in terms) terms - word else terms + word).joinToString("|")
                                        }
                                    }
                                    QuietBoxFormInput(custom, { custom = it.take(60) },
                                        label = "Custom phrase from this message", singleLine = true)
                                    Text("Choose specific words or one phrase. Future messages must contain every selected term.",
                                        style = MaterialTheme.typography.bodySmall)
                                    TextButton(onClick = { dropdown = true }) {
                                        Text(stringResource(R.string.qb_spam_match_destination, targetLabel))
                                    }
                                    DropdownMenu(dropdown, onDismissRequest = { dropdown = false }) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.qb_spam_destination)) },
                                            onClick = { category = "spam"; dropdown = false }
                                        )
                                        categories.forEach { option ->
                                            DropdownMenuItem(text = { Text(option.name) },
                                                onClick = { category = option.id; dropdown = false })
                                        }
                                    }
                                    if (keywords.isNotEmpty() && !valid) Text(
                                        "Use one specific phrase or up to five terms found in the message, with at least six letters total.",
                                        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Text(
                                    if (categoryName != null) stringResource(R.string.qb_spam_review_category_effect, categoryName)
                                    else stringResource(R.string.qb_spam_review_spam_effect),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                status?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    },
                    confirmButton = {
                        if (reviewed || message == null) TextButton(onClick = { finish() }) { Text("Done") }
                        else TextButton(enabled = valid && !saving, onClick = {
                            saving = true
                            scope.launch {
                                val result = try {
                                    SpamCandidateWorkflow.apply(this@SpamCandidateActivity, message,
                                        keywords.takeIf { usingKeywords }, category, fromNotification)
                                } catch (error: Exception) {
                                    if (error is kotlinx.coroutines.CancellationException) throw error
                                    null
                                }
                                saving = false
                                reviewed = result != null
                                undoOperation = result?.operationId?.takeIf { fromNotification && category != "spam" }
                                status = when {
                                    result == null -> saveFailed
                                    category == "spam" -> spamSaved
                                    else -> categorySaved
                                }
                            }
                        }) { Text("Apply rule") }
                    },
                    dismissButton = {
                        if (!reviewed && message != null) TextButton(enabled = !saving, onClick = { finish() }) { Text("Cancel") }
                        undoOperation?.let { operation ->
                            TextButton(onClick = {
                                scope.launch {
                                    val restored = SpamCandidateWorkflow.undo(this@SpamCandidateActivity, operation)
                                    status = if (restored) "Classification undone." else "Undo time has expired."
                                    undoOperation = null
                                }
                            }) { Text("Undo") }
                        }
                    }
                )
            }
        }
    }

    companion object {
        private const val SMS_ID = "sms_id"
        private const val FROM_NOTIFICATION = "from_notification"
        private const val RECEIVED_AT = "received_at"
        fun intent(context: Context, smsId: Long, fromNotification: Boolean = true, receivedAt: Long? = null): Intent =
            Intent(context, SpamCandidateActivity::class.java).apply {
                data = android.net.Uri.Builder().scheme("quietbox-spam").authority("review")
                    .appendPath(smsId.toString()).apply {
                        receivedAt?.let { appendQueryParameter("date", it.toString()) }
                    }.build()
                putExtra(SMS_ID, smsId)
                putExtra(FROM_NOTIFICATION, fromNotification)
                if (receivedAt != null) putExtra(RECEIVED_AT, receivedAt)
            }
    }
}

@Composable
private fun CandidateChoice(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(value = selected, role = Role.Checkbox, onValueChange = { onClick() })
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = selected, onCheckedChange = null)
        Text(label)
    }
}
