package com.example.ui.components

import androidx.compose.ui.res.stringResource
import com.example.R
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.sms.DeviceSms
import kotlinx.coroutines.launch

@Composable
fun SmsAccessGuide(isDefault: Boolean, onSetDefault: (Intent) -> Unit, onAllowSms: () -> Unit) {
    val context = LocalContext.current
    val steps = if (Build.VERSION.SDK_INT >= 33) listOf(
        "Set QuietBox as default" to "QuietBox needs Android’s default SMS role to read, send and manage text messages. If Android blocks the choice, swipe for help.",
        "Open QuietBox App info" to "On some devices, an app installed from an APK needs a separate approval. In App info, open the ⋮ menu.",
        "Allow restricted settings" to "If Android shows Allow restricted settings, tap it and confirm on the device. Return here and choose QuietBox as your default SMS app."
    ) else listOf(
        "Set QuietBox as default" to "Choose QuietBox in the Android system prompt to manage your text SMS."
    )
    val pager = rememberPagerState { steps.size }
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        OutlinedCard(Modifier.widthIn(max = 440.dp).fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuietBoxArtwork(R.drawable.ill_sms_permission, R.drawable.ill_sms_permission_dark, Modifier.size(104.dp))
                HorizontalPager(pager, modifier = Modifier.fillMaxWidth()) { page ->
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(steps[page].first, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                        Text(steps[page].second, textAlign = TextAlign.Center)
                    }
                }
                if (steps.size > 1) {
                    Text("${pager.currentPage + 1} / ${steps.size}", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (pager.currentPage > 0) {
                            OutlinedButton(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }) {
                                Text("Back")
                            }
                        }
                        if (pager.currentPage < steps.lastIndex) {
                            OutlinedButton(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }) {
                                Text("Next")
                            }
                        }
                    }
                    OutlinedButton(onClick = {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
                    }) { Text("Open QuietBox App info") }
                }
                val role = DeviceSms.roleIntent(context)
                if (isDefault) Button(onClick = onAllowSms) { Text(stringResource(R.string.qb_grant_sms)) }
                else Button(onClick = { role?.let(onSetDefault) }, enabled = role != null) { Text(stringResource(R.string.qb_set_default)) }
                Text(stringResource(R.string.qb_sms_only), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            }
        }
    }
}
