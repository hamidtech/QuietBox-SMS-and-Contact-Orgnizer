package com.example.ui.screens

import com.example.ui.components.BackIconButton
import com.example.ui.components.rememberQuietBoxMotionEnabled
import com.example.ui.components.QuietBoxArtwork
import com.example.ui.components.categoryFeatureIcon
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.R
import com.example.data.local.UserPreferencesRepository
import com.example.domain.CategoryColor
import kotlinx.coroutines.launch

/** Stable IDs connect the welcome illustrations to product docs and a future tutorial. */
internal enum class WelcomeFeature(
    val id: String,
    @StringRes val title: Int,
    @StringRes val description: Int,
    @RawRes val animation: Int? = null,
    @DrawableRes val fallback: Int? = null,
    @DrawableRes val darkFallback: Int? = null
) {
    CONVERSATIONS("conversations", R.string.welcome_conversations_title, R.string.welcome_conversations_description,
        R.raw.welcome_conversations, R.drawable.ic_welcome_conversations, R.drawable.ic_welcome_conversations_dark),
    CLEANUP("cleanup", R.string.welcome_cleanup_title, R.string.welcome_cleanup_description,
        R.raw.welcome_cleanup, R.drawable.ic_welcome_cleanup, R.drawable.ic_welcome_cleanup_dark),
    CONTACTS("contacts", R.string.welcome_contacts_title, R.string.welcome_contacts_description,
        R.raw.welcome_contacts, R.drawable.ic_welcome_contacts, R.drawable.ic_welcome_contacts_dark),
    CATEGORIES("categories", R.string.welcome_categories_title, R.string.welcome_categories_description),
    SMART_INBOX("smart-inbox", R.string.welcome_smart_inbox_title, R.string.welcome_smart_inbox_description),
    PRIVACY("privacy", R.string.welcome_privacy_title, R.string.welcome_privacy_description)
}

private enum class WelcomeCategory(val id: String, @StringRes val label: Int, val color: CategoryColor) {
    BANK("bank", R.string.welcome_category_banks, CategoryColor.GREEN),
    OPERATOR("operator", R.string.welcome_category_operators, CategoryColor.BLUE),
    STORE("store", R.string.welcome_category_shops, CategoryColor.PURPLE),
    SERVICE("service", R.string.welcome_category_services, CategoryColor.ROSE),
    PROMOTIONS("promotions", R.string.welcome_category_promotions, CategoryColor.AMBER),
    SPAM("spam", R.string.welcome_category_spam, CategoryColor.AMBER)
}

@Composable
fun WelcomeGate(content: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    val repository = remember(context) { UserPreferencesRepository(context) }
    val completed by repository.welcomeCompleted.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    var sessionCompleted by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var tutorialOpen by rememberSaveable { mutableStateOf(false) }
    fun completeWelcome() {
        if (saving) return
        saving = true
        scope.launch {
            try {
                repository.completeWelcome()
            } catch (_: java.io.IOException) {
                sessionCompleted = true
            } finally {
                saving = false
            }
        }
    }
    when {
        sessionCompleted || completed == true -> content()
        completed == null -> Surface(Modifier.fillMaxSize()) {
            Box(contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
        tutorialOpen -> InteractiveTutorial(onExit = {
            tutorialOpen = false
            completeWelcome()
        })
        else -> WelcomeScreen(finishing = saving, onTryTutorial = { tutorialOpen = true }, onFinish = ::completeWelcome)
    }
}

@Composable
internal fun WelcomeScreen(finishing: Boolean, onTryTutorial: (() -> Unit)? = null, onFinish: () -> Unit) {
    val features = WelcomeFeature.entries
    val pager = rememberPagerState { features.size }
    val scope = rememberCoroutineScope()
    val allowsMotion = rememberQuietBoxMotionEnabled()
    val lastPage = pager.currentPage == features.lastIndex
    val context = LocalContext.current
    val lockEnabled = com.example.ui.components.observeAppLock()
    var lockSetup by remember { mutableStateOf(false) }
    var lockSetupFailed by remember { mutableStateOf(false) }
    if (lockSetup) com.example.ui.components.PinSetupDialog(onDismiss = { lockSetup = false }, onComplete = {
        lockSetup = false
        com.example.data.privacy.AppLock.unlock()
        lockSetupFailed = !com.example.ui.components.setQuietBoxAuthentication(context, true)
    })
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
                    val label = when {
                        !lastPage -> R.string.welcome_next
                        onTryTutorial != null -> R.string.tutorial_continue
                        else -> R.string.welcome_start
                    }
                    Text(stringResource(label))
                }
                if (lastPage && onTryTutorial != null) {
                    TextButton(onClick = onTryTutorial, enabled = !finishing) {
                        Text(stringResource(R.string.tutorial_try))
                    }
                }
                if (pager.currentPage > 0) {
                    BackIconButton(onClick = { moveTo(pager.currentPage - 1) }, enabled = !finishing)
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
                    when (feature) {
                        WelcomeFeature.CATEGORIES -> WelcomeCategoryCloud()
                        WelcomeFeature.SMART_INBOX -> WelcomeSmartInbox()
                        else -> WelcomeIllustration(feature, allowsMotion && pager.settledPage == index)
                    }
                    Text(
                        stringResource(feature.title), Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center
                    )
                    Text(
                        stringResource(feature.description), color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center
                    )
                    if (feature == WelcomeFeature.PRIVACY) {
                        Text(stringResource(R.string.privacy_welcome_summary),
                            style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                        if (!lockEnabled && !com.example.data.privacy.AppLock.hasPin(context)) {
                            TextButton(onClick = { lockSetup = true }) {
                                Text(stringResource(R.string.privacy_welcome_lock))
                            }
                        }
                        if (lockSetupFailed) Text(stringResource(R.string.privacy_save_failed),
                            color = MaterialTheme.colorScheme.error)
                    }
                    if (feature == WelcomeFeature.CATEGORIES) {
                        Text(
                            stringResource(R.string.welcome_spam_actions),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomeCategoryCloud() {
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < .3f
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        WelcomeCategory.entries.forEach { category ->
            Surface(
                shape = MaterialTheme.shapes.large,
                color = Color(if (dark) category.color.dark else category.color.light),
                contentColor = colors.onSurface
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(painterResource(categoryFeatureIcon(category.id)), null, Modifier.size(16.dp))
                    Text(stringResource(category.label), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomeSmartInbox() {
    val colors = MaterialTheme.colorScheme
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(
            Icons.Default.PushPin to R.string.welcome_pinned_categories,
            Icons.Default.FilterList to R.string.qbc_filters,
            Icons.Default.AutoAwesome to R.string.qbc_smart_views
        ).forEach { (icon, label) ->
            Surface(
                shape = MaterialTheme.shapes.large,
                color = colors.secondaryContainer,
                contentColor = colors.onSecondaryContainer
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun WelcomeIllustration(feature: WelcomeFeature, playing: Boolean) {
    val animation = feature.animation ?: return
    val fallback = feature.fallback ?: return
    val darkFallback = feature.darkFallback ?: return
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(animation))
    val animationProgress by animateLottieCompositionAsState(composition, isPlaying = playing)
    val illustration = Modifier.fillMaxWidth().height(208.dp)
    if (composition == null || !playing || com.example.ui.components.usesDarkArtwork()) {
        QuietBoxArtwork(fallback, darkFallback, illustration)
    } else {
        LottieAnimation(
            composition = composition,
            progress = { animationProgress },
            modifier = illustration
        )
    }
}
