package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R

/** Only bundled examples and transient state. The tutorial is independent of SMS access. */
@Composable
internal fun InteractiveTutorial(onExit: () -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var bankingOpen by rememberSaveable { mutableStateOf(false) }
    var bankingDone by rememberSaveable { mutableStateOf(false) }
    var reviewOpen by rememberSaveable { mutableStateOf(false) }
    var sampleMarked by rememberSaveable { mutableStateOf(false) }
    var reviewDone by rememberSaveable { mutableStateOf(false) }
    BackHandler(onBack = onExit)
    Scaffold { insets ->
        Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 520.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.tutorial_title), Modifier.weight(1f).semantics { heading() },
                        style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onExit) { Text(stringResource(R.string.welcome_skip)) }
                }
                Text(stringResource(R.string.tutorial_steps, step + 1, 3), style = MaterialTheme.typography.labelLarge)
                val title = when (step) {
                    0 -> R.string.tutorial_access
                    1 -> R.string.tutorial_categories
                    else -> R.string.tutorial_spam_heading
                }
                Text(stringResource(title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
                when (step) {
                    0 -> Text(stringResource(R.string.tutorial_access_detail))
                    1 -> {
                        Text(stringResource(R.string.tutorial_categories_detail))
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(if (bankingOpen) R.string.tutorial_banking else R.string.tutorial_sample_inbox),
                                    style = MaterialTheme.typography.titleMedium)
                                Text(stringResource(R.string.tutorial_bank_sample))
                                TextButton(onClick = {
                                    if (bankingOpen) bankingDone = true
                                    bankingOpen = !bankingOpen
                                }) {
                                    Text(stringResource(if (bankingOpen) R.string.tutorial_return_inbox else R.string.tutorial_banking))
                                }
                            }
                        }
                    }
                    else -> {
                        Text(stringResource(R.string.tutorial_spam_detail))
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(if (sampleMarked) R.string.tutorial_marked else R.string.tutorial_offer_sample))
                                when {
                                    sampleMarked -> TextButton(onClick = {
                                        sampleMarked = false
                                        reviewDone = true
                                    }) { Text(stringResource(R.string.tutorial_undo)) }
                                    reviewOpen -> {
                                        Button(onClick = { reviewOpen = false; sampleMarked = true }) {
                                            Text(stringResource(R.string.tutorial_spam))
                                        }
                                        TextButton(onClick = { reviewOpen = false }) {
                                            Text(stringResource(R.string.tutorial_cancel))
                                        }
                                    }
                                    else -> TextButton(onClick = { reviewOpen = true }) {
                                        Text(stringResource(R.string.tutorial_review))
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { if (step == 2) onExit() else step++ },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = when (step) {
                        1 -> bankingDone && !bankingOpen
                        2 -> reviewDone && !sampleMarked && !reviewOpen
                        else -> true
                    }
                ) { Text(stringResource(if (step == 2) R.string.tutorial_finish else R.string.welcome_next)) }
                if (step > 0) TextButton(onClick = { step-- }) { Text(stringResource(R.string.welcome_back)) }
            }
        }
    }
}
