package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import com.example.ui.components.BackIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SpamLearningSettings(rules: List<FilterRuleEntity>, enabled: Boolean, onBack: () -> Unit) {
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
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.qb_spam_learning)) },
            navigationIcon = { BackIconButton(onClick = onBack) }
        )
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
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
    }
}
