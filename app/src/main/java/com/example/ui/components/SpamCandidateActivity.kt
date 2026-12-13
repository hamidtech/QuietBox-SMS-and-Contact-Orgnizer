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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextAlign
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
                AppLockGate(this@SpamCandidateActivity) {
                val categories by categoriesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
                val scope = rememberCoroutineScope()
                var loading by remember { mutableStateOf(true) }
                var source by remember { mutableStateOf<SpamCandidateWorkflow.Source?>(null) }
                var senderType by remember { mutableStateOf("") }
                var usingKeywords by rememberSaveable { mutableStateOf(false) }
                var advanced by rememberSaveable { mutableStateOf(false) }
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
                Scaffold(
                    topBar = {
                        Surface(color = MaterialTheme.colorScheme.surface) {
                            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                BackIconButton(onClick = { finish() }, enabled = !saving)
                                Text(stringResource(R.string.finish_review_spam), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    },
                    bottomBar = {
                        Surface(tonalElevation = 2.dp) {
                            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (reviewed || message == null) {
                                    undoOperation?.let { operation ->
                                        TextButton(onClick = {
                                            scope.launch {
                                                val restored = SpamCandidateWorkflow.undo(this@SpamCandidateActivity, operation)
                                                status = if (restored) "Classification undone." else "Undo time has expired."
                                                undoOperation = null
                                            }
                                        }) { Text(stringResource(R.string.polish_undo)) }
                                    }
                                    Button(onClick = { finish() }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.polish_done)) }
                                } else {
                                    Button(enabled = valid && !saving, modifier = Modifier.fillMaxWidth(), onClick = {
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
                                            // The common notification Spam action finishes in one tap;
                                            // the existing Undo notification remains available.
                                            if (result != null && fromNotification && category == "spam") finish()
                                        }
                                    }) { Text(stringResource(when { saving -> R.string.finish_applying; category == "spam" -> R.string.audit_notif_spam; else -> R.string.finish_apply_rule })) }
                                    TextButton(enabled = !saving, onClick = { finish() }, modifier = Modifier.fillMaxWidth()) {
                                        Text(stringResource(R.string.tutorial_cancel))
                                    }
                                }
                            }
                        }
                    }
                ) { insets ->
                    Column(Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (loading) CircularProgressIndicator()
                        else if (reviewed) Text(status.orEmpty())
                        else if (message == null) Text(stringResource(R.string.finish_review_unavailable))
                        else {
                            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(stringResource(R.string.finish_sender), style = MaterialTheme.typography.labelLarge)
                                    Text(message.address, style = MaterialTheme.typography.titleMedium.copy(
                                        textDirection = TextDirection.Ltr))
                                    Text(senderType, style = MaterialTheme.typography.bodyMedium.copy(
                                        textDirection = reviewTextDirection(senderType)))
                                    if (senderType != "Unknown mobile number") Text(
                                        "Sender type alone does not indicate spam or fraud.",
                                        style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(stringResource(R.string.polish_schedule_message), style = MaterialTheme.typography.labelLarge)
                                    Text(message.body, Modifier.fillMaxWidth(),
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            textDirection = reviewTextDirection(message.body), textAlign = TextAlign.Start))
                                }
                            }
                            Text(stringResource(R.string.finish_rule), style = MaterialTheme.typography.titleMedium)
                            CandidateChoice(stringResource(R.string.qb_spam_exact_sender), !usingKeywords) {
                                usingKeywords = false
                                category = "spam"
                            }
                            TextButton(onClick = { advanced = !advanced }) {
                                Text(stringResource(if (advanced) R.string.finish_fewer_options else R.string.finish_more_options))
                            }
                            if (advanced || usingKeywords) {
                                CandidateChoice(stringResource(R.string.qb_spam_all_terms), usingKeywords) { usingKeywords = true }
                                if (usingKeywords) {
                                    suggestions.forEach { word ->
                                        CandidateChoice(word, word in terms) {
                                            selected = (if (word in terms) terms - word else terms + word).joinToString("|")
                                        }
                                    }
                                    QuietBoxFormInput(custom, { custom = it.take(60) },
                                        label = stringResource(R.string.finish_custom_phrase), singleLine = true)
                                    Text(stringResource(R.string.finish_future_all),
                                        style = MaterialTheme.typography.bodySmall)
                                    TextButton(onClick = { dropdown = true }) {
                                        Text(stringResource(R.string.qb_spam_match_destination, targetLabel))
                                    }
                                    DropdownMenu(dropdown, onDismissRequest = { dropdown = false }) {
                                        DropdownMenuItem(text = { Text(stringResource(R.string.qb_spam_destination)) },
                                            onClick = { category = "spam"; dropdown = false })
                                        categories.forEach { option ->
                                            DropdownMenuItem(text = { Text(option.name) },
                                                onClick = { category = option.id; dropdown = false })
                                        }
                                    }
                                    if (keywords.isNotEmpty() && !valid) Text(
                                        "Use one specific phrase or up to five terms found in the message, with at least six letters total.",
                                        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            HorizontalDivider()
                            Text(stringResource(R.string.finish_effect), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.finish_this_message, targetLabel),
                                style = MaterialTheme.typography.bodyMedium)
                            Text(if (usingKeywords) stringResource(R.string.finish_future_terms)
                                else stringResource(R.string.finish_future_sender, android.text.BidiFormatter.getInstance().unicodeWrap(message.address)),
                                style = MaterialTheme.typography.bodySmall)
                            Text(if (categoryName != null) stringResource(R.string.qb_spam_review_category_effect, categoryName)
                                else stringResource(R.string.qb_spam_review_spam_effect),
                                style = MaterialTheme.typography.bodySmall)
                            status?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
                }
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

internal fun reviewTextDirection(text: String): TextDirection {
    var rtl = 0
    var ltr = 0
    text.forEach {
        if (it.isLetter()) {
            when (Character.getDirectionality(it)) {
                Character.DIRECTIONALITY_RIGHT_TO_LEFT, Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC -> rtl++
                Character.DIRECTIONALITY_LEFT_TO_RIGHT -> ltr++
            }
        }
    }
    return when {
        rtl > ltr -> TextDirection.Rtl
        ltr > rtl -> TextDirection.Ltr
        else -> TextDirection.Content
    }
}
