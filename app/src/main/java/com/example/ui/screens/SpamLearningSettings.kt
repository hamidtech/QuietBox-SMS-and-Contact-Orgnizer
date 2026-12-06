package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.FilterRuleEntity
import com.example.data.local.QuietBoxDatabase
import com.example.domain.CandidateClassification
import com.example.domain.PersianSpamModel
import com.example.domain.RuleTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun SpamLearningSettings(rules: List<FilterRuleEntity>, enabled: Boolean) {
    var open by rememberSaveable { mutableStateOf(false) }
    SettingsLink(
        stringResource(R.string.qb_spam_learning),
        stringResource(R.string.qb_spam_learning_detail),
        vector = Icons.Outlined.Insights
    ) { open = true }
    if (!open) return

    val context = LocalContext.current.applicationContext
    val countsFlow = remember(context) { QuietBoxDatabase.getInstance(context).quietBoxDao().observeSpamFeedbackCounts() }
    val counts by countsFlow.collectAsStateWithLifecycle(initialValue = null)
    val modelLoaded by produceState<Boolean?>(null, context) {
        value = withContext(Dispatchers.IO) { PersianSpamModel.load(context) != null }
    }
    val learnedRules = remember(rules) {
        rules.mapNotNull { rule ->
            CandidateClassification.savedRule(rule)?.takeIf { it.categoryId == null }?.let { rule to it }
        }
    }
    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(stringResource(R.string.qb_spam_learning)) },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.qb_spam_feedback), style = MaterialTheme.typography.titleSmall)
                        Text(stringResource(
                            when {
                                modelLoaded == null -> R.string.qb_spam_model_loading
                                modelLoaded == false -> R.string.qb_spam_model_unavailable
                                !enabled -> R.string.qb_spam_model_paused
                                else -> R.string.qb_spam_model_active
                            }
                        ))
                        counts?.let {
                            Text(stringResource(R.string.qb_spam_feedback_counts, it.spam, it.clean))
                        }
                        Text(
                            stringResource(R.string.qb_spam_feedback_explanation),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.qb_spam_review_rules), style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(
                                if (learnedRules.isEmpty()) R.string.qb_spam_no_review_rules
                                else R.string.qb_spam_review_rule_explanation
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                items(learnedRules, key = { it.first.id }) { (rule, review) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            stringResource(
                                if (review.target == RuleTarget.EXACT_SENDER) R.string.qb_spam_exact_sender
                                else R.string.qb_spam_all_terms
                            ),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(review.terms.joinToString(" · "))
                        Text(
                            stringResource(
                                if (rule.isEnabled) R.string.qb_spam_rule_enabled
                                else R.string.qb_spam_rule_disabled
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { open = false }) { Text(stringResource(R.string.qb_spam_done)) }
        }
    )
}
