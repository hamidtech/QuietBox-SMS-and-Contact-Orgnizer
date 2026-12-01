package com.example.ui.screens

import android.animation.ValueAnimator
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.R
import com.example.data.local.UserPreferencesRepository
import kotlinx.coroutines.launch

/** Stable IDs connect the welcome illustrations to product docs and a future tutorial. */
internal enum class WelcomeFeature(
    val id: String,
    @StringRes val title: Int,
    @StringRes val description: Int,
    @RawRes val animation: Int,
    @DrawableRes val fallback: Int
) {
    CONVERSATIONS("conversations", R.string.welcome_conversations_title, R.string.welcome_conversations_description,
        R.raw.welcome_conversations, R.drawable.ic_welcome_conversations),
    CLEANUP("cleanup", R.string.welcome_cleanup_title, R.string.welcome_cleanup_description,
        R.raw.welcome_cleanup, R.drawable.ic_welcome_cleanup),
    CONTACTS("contacts", R.string.welcome_contacts_title, R.string.welcome_contacts_description,
        R.raw.welcome_contacts, R.drawable.ic_welcome_contacts)
}

@Composable
fun WelcomeGate(content: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    val repository = remember(context) { UserPreferencesRepository(context) }
    val completed by repository.welcomeCompleted.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    var sessionCompleted by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    when {
        sessionCompleted || completed == true -> content()
        completed == null -> Surface(Modifier.fillMaxSize()) {
            Box(contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
        else -> WelcomeScreen(
            finishing = saving,
            onFinish = {
                if (!saving) {
                    saving = true
                    scope.launch {
                        try {
                            repository.completeWelcome()
                        } catch (_: java.io.IOException) {
                            // Keep the application accessible even if preferences cannot be written.
                            sessionCompleted = true
                        } finally {
                            saving = false
                        }
                    }
                }
            }
        )
    }
}

@Composable
internal fun WelcomeScreen(finishing: Boolean, onFinish: () -> Unit) {
    val features = WelcomeFeature.entries
    val pager = rememberPagerState { features.size }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var allowsMotion by remember { mutableStateOf(systemAllowsMotion(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { allowsMotion = systemAllowsMotion(context) }
    val lastPage = pager.currentPage == features.lastIndex
    fun moveTo(index: Int) {
        if (finishing || pager.isScrollInProgress || index !in features.indices) return
        scope.launch {
            if (allowsMotion) pager.animateScrollToPage(index) else pager.scrollToPage(index)
        }
    }
    BackHandler(enabled = pager.currentPage > 0) { moveTo(pager.currentPage - 1) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
        topBar = {
            Row(
                Modifier.fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                    .padding(start = 24.dp, end = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = onFinish, enabled = !finishing) {
                    Text(stringResource(R.string.welcome_skip))
                }
            }
        },
        bottomBar = {
            Column(
                Modifier.fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    features.indices.forEach { index ->
                        val color = if (index == pager.currentPage) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        Box(Modifier.size(6.dp).background(color, CircleShape))
                    }
                }
                Text(
                    stringResource(R.string.welcome_page_count, pager.currentPage + 1, features.size),
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.labelMedium
                )
                Button(
                    onClick = {
                        if (lastPage) onFinish() else moveTo(pager.currentPage + 1)
                    },
                    enabled = !finishing,
                    modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth()
                ) {
                    val label = if (lastPage) R.string.welcome_start else R.string.welcome_next
                    Text(stringResource(label))
                }
                if (pager.currentPage > 0) {
                    TextButton(onClick = { moveTo(pager.currentPage - 1) }, enabled = !finishing) {
                        Text(stringResource(R.string.welcome_back))
                    }
                }
            }
        }
    ) { insets ->
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxSize().padding(insets),
            userScrollEnabled = allowsMotion,
            key = { features[it].id }
        ) { index ->
            val feature = features[index]
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()).widthIn(max = 440.dp)
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WelcomeIllustration(feature, allowsMotion && pager.settledPage == index)
                    Text(
                        stringResource(feature.title), Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center
                    )
                    Text(
                        stringResource(feature.description), color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeIllustration(feature: WelcomeFeature, playing: Boolean) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(feature.animation))
    val animationProgress by animateLottieCompositionAsState(composition, isPlaying = playing)
    val illustration = Modifier.fillMaxWidth().height(208.dp)
    if (composition == null) {
        Box(illustration, contentAlignment = Alignment.Center) {
            Icon(painterResource(feature.fallback), contentDescription = null, modifier = Modifier.size(112.dp),
                tint = MaterialTheme.colorScheme.primary)
        }
    } else {
        LottieAnimation(
            composition = composition,
            progress = { if (playing) animationProgress else 0.44f },
            modifier = illustration
        )
    }
}

private fun systemAllowsMotion(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ValueAnimator.areAnimatorsEnabled()
    else Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
