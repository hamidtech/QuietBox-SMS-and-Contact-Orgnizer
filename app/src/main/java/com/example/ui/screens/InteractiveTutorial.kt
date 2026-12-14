package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.BackIconButton
import com.example.ui.components.ContactAvatar
import com.example.ui.components.QuietBoxSearch

private enum class PracticeTab(@StringRes val label: Int) {
    INBOX(R.string.nav_inbox), CONTACTS(R.string.nav_contacts), TOPICS(R.string.practice_topics)
}

private enum class PracticeSample(
    @StringRes val label: Int, @StringRes val preview: Int, val number: String? = null, val alternate: String? = null
) {
    FRIEND(R.string.practice_friend, R.string.practice_friend_sms, "+1 202-555-0101", "+1 202-555-0102"),
    BANK(R.string.welcome_category_banks, R.string.tutorial_bank_sample),
    OPERATOR(R.string.welcome_category_operators, R.string.practice_operator_sms),
    OTP(R.string.practice_otp, R.string.practice_otp_sms),
    UNKNOWN(R.string.practice_unknown, R.string.practice_unknown_sms, "+1 202-555-0103"),
    OFFER(R.string.practice_offer, R.string.tutorial_offer_sample)
}

internal enum class PracticeTopic(
    @StringRes val title: Int,
    @StringRes val hint: Int,
    @StringRes val action: Int,
    @StringRes val result: Int,
    vararg val featureIds: String
) {
    ACCESS(R.string.practice_access, R.string.practice_access_hint, R.string.practice_access_action,
        R.string.practice_access_result, "first-launch", "interactive-tutorial", "permissions", "default-sms", "errors"),
    INBOX(R.string.practice_inbox, R.string.practice_inbox_hint, R.string.practice_inbox_action,
        R.string.practice_inbox_result, "inbox", "unread", "pinning", "search", "receive-sms"),
    CONTACTS(R.string.practice_contacts, R.string.practice_contacts_hint, R.string.practice_contacts_action,
        R.string.practice_contacts_result, "contacts", "multiple-numbers", "calls", "source-health", "operator-identification"),
    COMMUNICATION(R.string.practice_send, R.string.practice_send_hint, R.string.practice_send_action,
        R.string.practice_send_result, "send-sms", "drafts", "message-reply", "message-details", "local-sms-groups"),
    CATEGORIES(R.string.practice_categories, R.string.practice_categories_hint, R.string.practice_categories_action,
        R.string.practice_categories_result, "categories"),
    ALERTS(R.string.practice_alerts, R.string.practice_alerts_hint, R.string.practice_alerts_action,
        R.string.practice_alerts_result, "notifications", "notification-actions", "otp"),
    SPAM(R.string.practice_spam, R.string.practice_spam_hint, R.string.practice_spam_action,
        R.string.practice_spam_result, "spam-detection", "persian-model", "model-feedback"),
    RULES(R.string.practice_rules, R.string.practice_rules_hint, R.string.practice_rules_action,
        R.string.practice_rules_result, "sender-classification", "keyword-classification", "shared-catalog"),
    CLEANUP(R.string.practice_cleanup, R.string.practice_cleanup_hint, R.string.practice_cleanup_action,
        R.string.practice_cleanup_result, "cleanup", "undo"),
    SCHEDULE(R.string.practice_schedule_title, R.string.practice_schedule_hint, R.string.practice_schedule_action,
        R.string.practice_schedule_result, "scheduled-sms"),
    WEEKLY(R.string.practice_weekly_title, R.string.practice_weekly_hint, R.string.practice_weekly_action,
        R.string.practice_weekly_result, "spam-candidate"),
    WIDGET(R.string.practice_widget_title, R.string.practice_widget_hint, R.string.practice_widget_action,
        R.string.practice_widget_result),
    MOVED(R.string.practice_moved_title, R.string.practice_moved_hint, R.string.practice_moved_action,
        R.string.practice_moved_result, "private-inbox"),
    PRIVACY(R.string.practice_privacy, R.string.practice_privacy_hint, R.string.practice_privacy_action,
        R.string.practice_privacy_result, "focus", "settings", "backup-restore", "app-update");

    val guidanceLabel: Int get() = when (this) {
        ACCESS, RULES, PRIVACY, WIDGET -> R.string.audit_practice_preview
        else -> R.string.audit_practice_hands_on
    }
}

/** The sandbox has no repository, platform launcher, permission, or messaging-service dependencies. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InteractiveTutorial(onExit: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(PracticeTab.INBOX) }
    var sample by rememberSaveable { mutableStateOf<PracticeSample?>(null) }
    var topic by rememberSaveable { mutableStateOf<PracticeTopic?>(null) }
    var completed by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var read by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var bankOnly by rememberSaveable { mutableStateOf(false) }
    var pinned by rememberSaveable { mutableStateOf(false) }
    var trashed by rememberSaveable { mutableStateOf(false) }
    var spam by rememberSaveable { mutableStateOf(false) }
    var friendMoved by rememberSaveable { mutableStateOf(false) }
    var practiceSchedule by rememberSaveable { mutableStateOf(false) }
    var practiceWeeklyReviewed by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var draft by rememberSaveable { mutableStateOf("") }
    var sent by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var alternateDraft by rememberSaveable { mutableStateOf("") }
    var alternateSent by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var alternate by rememberSaveable { mutableStateOf(false) }

    fun goBack() {
        when {
            topic != null -> topic = null
            sample != null -> sample = null
            tab != PracticeTab.INBOX -> tab = PracticeTab.INBOX
            else -> onExit()
        }
    }
    fun reset() {
        sample = null
        topic = null
        read = arrayListOf()
        completed = arrayListOf()
        sent = arrayListOf()
        alternateSent = arrayListOf()
        bankOnly = false
        pinned = false
        trashed = false
        spam = false
        friendMoved = false
        practiceSchedule = false
        practiceWeeklyReviewed = false
        query = ""
        draft = ""
        alternateDraft = ""
        alternate = false
        tab = PracticeTab.INBOX
    }
    fun openSample(item: PracticeSample) {
        sample = item
        if (item.name !in read) read = ArrayList(read + item.name)
    }

    BackHandler(onBack = ::goBack)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.practice_title)) },
                navigationIcon = {
                    if (sample != null || topic != null || tab != PracticeTab.INBOX) BackIconButton(::goBack)
                },
                actions = {
                    IconButton(onClick = ::reset) {
                        Icon(Icons.Default.Refresh, stringResource(R.string.practice_reset))
                    }
                    IconButton(onClick = onExit) {
                        Icon(Icons.Default.Close, stringResource(R.string.practice_exit))
                    }
                }
            )
        },
        bottomBar = {
            if (sample == null && topic == null) {
                TabRow(selectedTabIndex = tab.ordinal) {
                    PracticeTab.entries.forEach { item ->
                        Tab(selected = tab == item, onClick = { tab = item }, text = { Text(stringResource(item.label)) })
                    }
                }
            }
        }
    ) { insets ->
        val activeTopic = topic
        val activeSample = sample
        LazyColumn(
            Modifier.fillMaxSize().padding(insets),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (activeTopic != null) {
                item {
                    Text(stringResource(activeTopic.guidanceLabel), style = MaterialTheme.typography.labelMedium)
                    PracticeHint(activeTopic.title, activeTopic.hint)
                    Button(onClick = {
                        if (activeTopic.name !in completed) completed = ArrayList(completed + activeTopic.name)
                        when (activeTopic) {
                            PracticeTopic.INBOX -> pinned = true
                            PracticeTopic.CONTACTS -> {
                                tab = PracticeTab.CONTACTS
                                openSample(PracticeSample.FRIEND)
                                topic = null
                            }
                            PracticeTopic.COMMUNICATION -> {
                                tab = PracticeTab.INBOX
                                openSample(PracticeSample.FRIEND)
                                topic = null
                            }
                            PracticeTopic.CATEGORIES -> bankOnly = true
                            PracticeTopic.SPAM -> spam = true
                            PracticeTopic.CLEANUP -> trashed = true
                            PracticeTopic.SCHEDULE -> practiceSchedule = true
                            PracticeTopic.WEEKLY -> practiceWeeklyReviewed = true
                            PracticeTopic.MOVED -> friendMoved = true
                            PracticeTopic.ALERTS -> if (PracticeSample.OTP.name !in read) {
                                read = ArrayList(read + PracticeSample.OTP.name)
                            }
                            else -> Unit
                        }
                    }, modifier = Modifier.padding(top = 8.dp)) { Text(stringResource(activeTopic.action)) }
                    if (activeTopic.name in completed) {
                        Text(stringResource(activeTopic.result), Modifier.padding(top = 8.dp))
                        val canUndo = when (activeTopic) {
                            PracticeTopic.CLEANUP -> trashed
                            PracticeTopic.SPAM -> spam
                            PracticeTopic.SCHEDULE -> practiceSchedule
                            PracticeTopic.WEEKLY -> practiceWeeklyReviewed
                            PracticeTopic.MOVED -> friendMoved
                            else -> false
                        }
                        if (canUndo) TextButton(onClick = {
                            when (activeTopic) {
                                PracticeTopic.CLEANUP -> trashed = false
                                PracticeTopic.SPAM -> spam = false
                                PracticeTopic.SCHEDULE -> practiceSchedule = false
                                PracticeTopic.WEEKLY -> practiceWeeklyReviewed = false
                                PracticeTopic.MOVED -> friendMoved = false
                                else -> Unit
                            }
                            completed = ArrayList(completed - activeTopic.name)
                        }) { Text(stringResource(R.string.tutorial_undo)) }
                    }
                }
            } else if (activeSample != null) {
                item {
                    PracticeHint(activeSample.label, activeSample.preview)
                    activeSample.number?.let { number ->
                        Text(if (alternate && activeSample.alternate != null) activeSample.alternate else number,
                            modifier = Modifier.padding(vertical = 8.dp))
                        if (activeSample.alternate != null) {
                            TextButton(onClick = { alternate = !alternate }) { Text(stringResource(R.string.practice_switch_number)) }
                        }
                    }
                }
                if (activeSample == PracticeSample.FRIEND) {
                    val activeSent = if (alternate) alternateSent else sent
                    items(activeSent.size) { i -> PracticeMessage(activeSent[i]) }
                    item {
                        val activeDraft = if (alternate) alternateDraft else draft
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(activeDraft, { value ->
                                if (alternate) alternateDraft = value else draft = value
                            }, Modifier.weight(1f), label = { Text(stringResource(R.string.practice_draft)) })
                            IconButton(onClick = {
                                if (alternate) {
                                    alternateSent = ArrayList(alternateSent + activeDraft.trim())
                                    alternateDraft = ""
                                } else {
                                    sent = ArrayList(sent + activeDraft.trim())
                                    draft = ""
                                }
                            }, enabled = activeDraft.isNotBlank()) {
                                Icon(Icons.AutoMirrored.Filled.Send, stringResource(R.string.practice_send_action))
                            }
                        }
                    }
                }
                item {
                    TextButton(onClick = {
                        topic = when (activeSample) {
                            PracticeSample.BANK, PracticeSample.OPERATOR -> PracticeTopic.CATEGORIES
                            PracticeSample.OFFER -> PracticeTopic.SPAM
                            PracticeSample.OTP -> PracticeTopic.ALERTS
                            PracticeSample.FRIEND, PracticeSample.UNKNOWN -> PracticeTopic.COMMUNICATION
                        }
                    }) { Text(stringResource(R.string.practice_related_topic)) }
                }
            } else if (tab == PracticeTab.TOPICS) {
                item { Text(stringResource(R.string.practice_topic_intro)) }
                items(PracticeTopic.entries, key = { it.name }) { item ->
                    ListItem(
                        headlineContent = { Text(stringResource(item.title)) },
                        supportingContent = {
                            Text(stringResource(if (item.name in completed) R.string.practice_completed else item.guidanceLabel))
                        },
                        modifier = Modifier.clickable { topic = item }
                    )
                }
            } else {
                item { Text(stringResource(if (tab == PracticeTab.INBOX) R.string.practice_intro else R.string.practice_contacts_intro)) }
                if (tab == PracticeTab.INBOX) {
                    item {
                        QuietBoxSearch(query, { query = it }, stringResource(R.string.qb_search_inbox))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = !bankOnly, onClick = { bankOnly = false }, label = { Text(stringResource(R.string.qbc_all_messages)) })
                            FilterChip(selected = bankOnly, onClick = { bankOnly = true }, label = { Text(stringResource(R.string.welcome_category_banks)) })
                        }
                    }
                }
                items(PracticeSample.entries, key = { it.name }) { item ->
                    val label = stringResource(item.label)
                    val preview = stringResource(item.preview)
                    val visible = when {
                        friendMoved && item == PracticeSample.FRIEND -> false
                        tab == PracticeTab.CONTACTS -> item == PracticeSample.FRIEND
                        bankOnly && item != PracticeSample.BANK -> false
                        trashed && item == PracticeSample.UNKNOWN -> false
                        spam && item == PracticeSample.OFFER -> false
                        else -> query.isBlank() || label.contains(query, ignoreCase = true) || preview.contains(query, ignoreCase = true)
                    }
                    if (visible) ListItem(
                        headlineContent = { Text(label) },
                        supportingContent = { Text(preview) },
                        leadingContent = { ContactAvatar(label, null, Modifier.size(40.dp)) },
                        trailingContent = {
                            if (tab == PracticeTab.INBOX) {
                                when {
                                    practiceSchedule && item == PracticeSample.FRIEND -> Text(stringResource(R.string.practice_schedule_title))
                                    pinned && item == PracticeSample.FRIEND -> Text(stringResource(R.string.practice_pinned))
                                    item.name !in read -> Badge()
                                }
                            }
                        },
                        modifier = Modifier.clickable { openSample(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PracticeHint(@StringRes title: Int, @StringRes body: Int) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(title), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(body))
        }
    }
}

@Composable
private fun PracticeMessage(text: String) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer) {
            Text(text, Modifier.padding(12.dp))
        }
    }
}
