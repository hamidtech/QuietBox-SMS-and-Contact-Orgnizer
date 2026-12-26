package com.example

import com.example.ui.components.rememberQuietBoxMotionEnabled
import com.example.ui.components.BackIconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.SwipeRight
import androidx.compose.material.icons.outlined.SwipeLeft
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Home
import android.os.Bundle
import com.example.data.local.HomePage
import com.example.data.local.InboxSwipe
import com.example.ui.screens.BackupSettings
import com.example.ui.screens.SettingChoice
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import com.example.ui.screens.ChatSettings
import com.example.ui.screens.FilterUpdateSettings
import com.example.ui.screens.TrashSettings
import android.content.Intent
import android.widget.Toast
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.data.sms.DeviceSms
import com.example.ui.components.SmsComposer
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.QuietBoxViewModel
import androidx.activity.compose.BackHandler
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.ConversationRoute
import com.example.ui.navigation.SmsCleanupRoute
import com.example.ui.navigation.SettingsDetailRoute
import com.example.ui.screens.SettingsSection
import com.example.ui.screens.SettingsHome
import com.example.ui.screens.SettingsPage
import com.example.ui.screens.SettingsLink
import com.example.domain.SearchMatch
import com.example.ui.screens.AppearanceSettings
import com.example.ui.screens.CleanupSettings
import com.example.ui.screens.SpamLearningSettings
import com.example.ui.screens.CategorySettings
import com.example.ui.screens.CategoryNotificationSettings
import com.example.ui.screens.CategoryDisplaySettings
import com.example.ui.screens.ScheduledSettings
import com.example.ui.screens.NotificationSettings
import com.example.ui.screens.PrivacySettings
import com.example.ui.screens.UpdateSection
import com.example.data.local.ThemeMode
import androidx.core.view.WindowCompat
import androidx.navigation.toRoute
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.ui.screens.ConversationsScreen
import com.example.ui.components.DeleteUndoNotice
import com.example.ui.components.QuietBoxArtwork
import com.example.domain.InboxBucket
import com.example.ui.navigation.BlocklistRoute
import com.example.ui.navigation.DuplicateContactsRoute
import com.example.ui.navigation.ContactsRoute
import com.example.ui.navigation.FiltersRoute
import com.example.ui.navigation.CategoryRulesRoute
import com.example.ui.navigation.FocusRoute
import com.example.ui.navigation.InboxRoute
import com.example.ui.navigation.WeeklySpamReviewRoute
import com.example.ui.navigation.SpamLearningRoute
import com.example.ui.navigation.InsightsRoute
import com.example.ui.navigation.QuietBoxTopDestination
import com.example.ui.screens.BlocklistScreen
import com.example.ui.screens.DuplicateContactsScreen
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.FiltersScreen
import com.example.ui.screens.FocusScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.WelcomeGate
import com.example.ui.theme.QuietBoxTheme

private data class CleanupSuccessVisuals(override val message: String) : SnackbarVisuals {
    override val actionLabel: String? = null
    override val withDismissAction = false
    override val duration = SnackbarDuration.Short
}

class MainActivity : ComponentActivity() {

    private val viewModel: QuietBoxViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleSendTo(intent) else viewModel.restoreSmsDraft()

        setContent {
            val prefs by viewModel.prefs.collectAsStateWithLifecycle()

             val dark = when (prefs.appearance.mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            QuietBoxTheme(dark, prefs.appearance.accent, prefs.appearance.font) {
                com.example.ui.components.AppLockGate(this@MainActivity, redact = prefs.privacyRedactOverview) {
                    WelcomeGate { QuietBoxAppShell(viewModel = viewModel) }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleSendTo(intent)
    }

    private fun handleSendTo(intent: Intent) {
        if (intent.action != Intent.ACTION_SENDTO) return
        when (intent.data?.scheme) {
            "sms", "smsto" -> {
                val recipient = DeviceSms.recipient(intent.data)
                if (intent.getBooleanExtra("quietbox_quick_widget", false) && DeviceSms.canSendTo(recipient)) {
                    viewModel.openQuickMessageDraft(recipient)
                } else viewModel.openSmsDraft(recipient, intent.getStringExtra("sms_body").orEmpty())
            }
            "mms", "mmsto" -> Toast.makeText(this, "QuietBox supports text SMS only.", Toast.LENGTH_LONG).show()
        }
    }

}

@Composable
fun QuietBoxAppShell(viewModel: QuietBoxViewModel) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onSmsPermissionUpdated()
        viewModel.onContactsPermissionUpdated()
    }
    val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val weeklyReview = remember(appContext) { com.example.data.sms.WeeklySpamReview(appContext) }
    val weeklyState by weeklyReview.state.collectAsStateWithLifecycle(com.example.data.sms.WeeklySpamReview.State(true))
    LaunchedEffect(weeklyReview) { weeklyReview.schedule() }
    val appLockEnabled = com.example.ui.components.observeAppLock()
    val pinConfigured = com.example.ui.components.observePinConfigured()
    var movedRequest by remember { mutableStateOf<Boolean?>(null) }
    var movedOpen by remember { mutableStateOf<Boolean?>(null) }
    var moveContact by remember { mutableStateOf<com.example.data.privacy.MovedContact?>(null) }
    var afterPinSetup by remember { mutableStateOf<(() -> Unit)?>(null) }
    var moveFailed by remember { mutableStateOf(false) }

    fun requestMove(address: String) {
        if (pinConfigured) moveContact = viewModel.contactToMove(address)
        else afterPinSetup = { moveContact = viewModel.contactToMove(address) }
    }
    fun openMoved(manage: Boolean) {
        if (pinConfigured) movedRequest = manage
        else afterPinSetup = { movedRequest = manage }
    }
    movedRequest?.let { manage ->
        com.example.ui.components.PrivacyAuthenticationDialog(onDismiss = { movedRequest = null }, onAuthenticated = {
            movedRequest = null
            movedOpen = manage
        })
    }
    movedOpen?.let { manage ->
        com.example.ui.screens.MovedScreen(viewModel, manage = manage, onClose = { movedOpen = null })
    }
    afterPinSetup?.let { authorizedNextStep ->
        com.example.ui.components.PinSetupDialog(onDismiss = { afterPinSetup = null }, onComplete = {
            afterPinSetup = null
            authorizedNextStep()
        })
    }
    moveContact?.let { contact ->
        androidx.compose.material3.AlertDialog(onDismissRequest = { moveContact = null }, title = {
            Text(stringResource(R.string.privacy_move_title))
        }, text = { Text(stringResource(R.string.privacy_move_summary)) }, confirmButton = {
            androidx.compose.material3.TextButton(onClick = {
                moveContact = null
                moveFailed = !viewModel.moveContact(contact)
            }) { Text(stringResource(R.string.privacy_move_confirm)) }
        }, dismissButton = {
            androidx.compose.material3.TextButton(onClick = { moveContact = null }) { Text(stringResource(R.string.tutorial_cancel)) }
        })
    }
    if (moveFailed) androidx.compose.material3.AlertDialog(onDismissRequest = { moveFailed = false },
        title = { Text(stringResource(R.string.privacy_save_failed)) }, confirmButton = {
            androidx.compose.material3.TextButton(onClick = { moveFailed = false }) { Text(stringResource(android.R.string.ok)) }
        })
    var replayWelcome by rememberSaveable { mutableStateOf(false) }
    var replayTutorial by rememberSaveable { mutableStateOf(false) }
    var showGroups by rememberSaveable { mutableStateOf(false) }
    if (showGroups) {
        val groupTimeline by viewModel.groupTimeline.collectAsStateWithLifecycle()
        val groupContacts by viewModel.deviceContacts.collectAsStateWithLifecycle()
        val groupOutgoing by viewModel.outgoing.collectAsStateWithLifecycle()
        LaunchedEffect(Unit) { viewModel.refreshGroups() }
        com.example.ui.components.LocalGroupsDialog(groupTimeline, groupOutgoing, groupContacts,
            onClose = { showGroups = false },
            onReuse = { targets ->
                showGroups = false
                viewModel.openSmsDraft("")
                viewModel.editGroupDraftRecipients(targets)
            }, onOpen = { address -> showGroups = false; viewModel.openSmsDraft(address) })
    }
    if (replayWelcome) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { replayWelcome = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            com.example.ui.screens.WelcomeScreen(finishing = false, onFinish = { replayWelcome = false })
        }
    }
    if (replayTutorial) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { replayTutorial = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            com.example.ui.screens.InteractiveTutorial(onExit = { replayTutorial = false })
        }
    }
    val navController = rememberNavController()
    val motionDirection = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val systemMotion = rememberQuietBoxMotionEnabled()

    val pendingDeletes by viewModel.pendingDeletes.collectAsStateWithLifecycle()
    val visiblePendingDeletes by viewModel.visiblePendingDeletes.collectAsStateWithLifecycle()
    val deleteNotice by viewModel.deleteNotice.collectAsStateWithLifecycle()
    val hiddenSmsIds = remember(pendingDeletes) { pendingDeletes.map { it.externalSmsId }.toSet() }
    val smsAccess by viewModel.smsAccess.collectAsStateWithLifecycle()
    val filterRules by viewModel.filterRules.collectAsStateWithLifecycle()
    val focusSessions by viewModel.focusSessions.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val organization by viewModel.organization.collectAsStateWithLifecycle()
    val draftRecipient by viewModel.draftRecipient.collectAsStateWithLifecycle()
    val initialSmsBody by viewModel.initialSmsBody.collectAsStateWithLifecycle()
    val conversation by viewModel.conversation.collectAsStateWithLifecycle()
    val sending by viewModel.sending.collectAsStateWithLifecycle()
    val sendError by viewModel.sendError.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    LaunchedEffect(categories) { com.example.util.LocalNotificationHelper(appContext).syncCategoryChannels(categories) }
    val catalogWork = remember(appContext) {
        androidx.work.WorkManager.getInstance(appContext)
            .getWorkInfosForUniqueWorkFlow(com.example.data.updates.CatalogUpdateWorker.WORK)
    }
    val catalogJobs by catalogWork.collectAsStateWithLifecycle(initialValue = emptyList())
    val catalogBusy = catalogJobs.any { !it.state.isFinished }
    val catalogResult = catalogJobs.firstOrNull {
        it.state.isFinished && it.outputData.getString(com.example.data.updates.CatalogUpdateWorker.MESSAGE) != null
    }
    val catalogAck = remember(appContext) { appContext.getSharedPreferences("catalog-result", android.content.Context.MODE_PRIVATE) }
    var acknowledgedCatalog by remember(catalogAck) { mutableStateOf(catalogAck.getString("ack", null)) }
    if (!catalogBusy && catalogResult != null && catalogResult.id.toString() != acknowledgedCatalog) {
        fun acknowledge() {
            val id = catalogResult.id.toString()
            acknowledgedCatalog = id
            catalogAck.edit().putString("ack", id).apply()
        }
        androidx.compose.material3.AlertDialog(onDismissRequest = ::acknowledge,
            title = { Text(if (catalogResult.state == androidx.work.WorkInfo.State.SUCCEEDED) "Filter catalog" else "Filter update failed") },
            text = { Text(catalogResult.outputData.getString(com.example.data.updates.CatalogUpdateWorker.MESSAGE).orEmpty()) },
            confirmButton = { androidx.compose.material3.TextButton(onClick = ::acknowledge) { Text("OK") } })
    }
    val scheduled by viewModel.scheduled.collectAsStateWithLifecycle()
    var homeApplied by rememberSaveable { mutableStateOf(false) }
    val startupPrefs by viewModel.startupPrefs.collectAsStateWithLifecycle()
    LaunchedEffect(startupPrefs, currentDestination, draftRecipient) {
        val config = startupPrefs ?: return@LaunchedEffect
        if (!homeApplied && currentDestination != null) {
            homeApplied = true
            if (draftRecipient == null && currentDestination?.hasRoute<InboxRoute>() == true) {
                when (config.home) {
                    HomePage.CONTACTS -> navController.navigate(ContactsRoute) { launchSingleTop = true }
                    HomePage.LAST -> QuietBoxTopDestination.entries.firstOrNull { it.name == config.lastTab }
                        ?.takeUnless { it == QuietBoxTopDestination.INBOX }?.let { target ->
                            navController.navigate(target.route) { launchSingleTop = true }
                        }
                    else -> Unit
                }
            }
        }
    }
    LaunchedEffect(currentDestination, homeApplied) {
        val destination = currentDestination ?: return@LaunchedEffect
        if (!homeApplied || navController.currentDestination != destination) return@LaunchedEffect
        QuietBoxTopDestination.entries.firstOrNull { destination.hasRoute(it.route::class) }?.let {
            viewModel.rememberLastTab(it.name)
        }
    }
    val topLevelVisible = currentDestination?.let {
        !it.hasRoute<ConversationRoute>() && !it.hasRoute<SettingsRoute>() &&
            !it.hasRoute<SettingsDetailRoute>() && !it.hasRoute<DuplicateContactsRoute>() &&
            !it.hasRoute<CategoryRulesRoute>() && !it.hasRoute<WeeklySpamReviewRoute>() && !it.hasRoute<SpamLearningRoute>()
    } ?: true
    LaunchedEffect(draftRecipient != null, smsAccess.isDefault, smsAccess.canRead) {
        if (draftRecipient != null && smsAccess.isDefault && smsAccess.canRead &&
            navController.currentDestination?.hasRoute<ConversationRoute>() != true
        ) {
            navController.navigate(ConversationRoute) { launchSingleTop = true }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.cleanupSuccess.collect { message ->
            snackbarHostState.showSnackbar(CleanupSuccessVisuals(message))
        }
    }

    fun navigateTopLevel(route: Any) {
        val inbox = navController.graph.findStartDestination().id
        if (route == InboxRoute) {
            if (navController.currentDestination?.id != inbox && !navController.popBackStack(inbox, inclusive = false)) {
                navController.navigate(InboxRoute) { launchSingleTop = true }
            }
            return
        }
        navController.navigate(route) {
            popUpTo(inbox) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp && topLevelVisible

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                val batch = deleteNotice
                if (batch == null) {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        if (data.visuals is CleanupSuccessVisuals) {
                            Snackbar(modifier = Modifier.padding(12.dp),
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ) {
                                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    QuietBoxArtwork(R.drawable.ill_cleanup_success, R.drawable.ill_cleanup_success_dark,
                                        Modifier.size(40.dp))
                                    Text(data.visuals.message, modifier = Modifier.padding(start = 8.dp))
                                }
                            }
                        } else Snackbar(data)
                    }
                } else DeleteUndoNotice(batch, viewModel::undoDelete, viewModel::dismissDeleteNotice)
            },
            bottomBar = {
                if (topLevelVisible && !useNavRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        QuietBoxTopDestination.entries.forEach { dest ->
                            val selected = currentDestination?.hasRoute(dest.route::class) == true ||
                                (dest.route == InboxRoute && (currentDestination?.hasRoute<BlocklistRoute>() == true ||
                                    currentDestination?.hasRoute<SmsCleanupRoute>() == true ||
                                    currentDestination?.hasRoute<FiltersRoute>() == true))
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        painter = painterResource(if (selected) dest.selectedIcon else dest.unselectedIcon),
                                        contentDescription = stringResource(dest.label)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.label),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.statusBars),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        QuietBoxTopDestination.entries.forEach { dest ->
                            val selected = currentDestination?.hasRoute(dest.route::class) == true ||
                                (dest.route == InboxRoute && (currentDestination?.hasRoute<BlocklistRoute>() == true ||
                                    currentDestination?.hasRoute<SmsCleanupRoute>() == true ||
                                    currentDestination?.hasRoute<FiltersRoute>() == true))
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        painter = painterResource(if (selected) dest.selectedIcon else dest.unselectedIcon),
                                        contentDescription = stringResource(dest.label)
                                    )
                                },
                                label = { Text(stringResource(dest.label)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = InboxRoute,
                        enterTransition = {
                            if (prefs.chat.pageMotion && systemMotion) fadeIn(tween(160)) + slideInHorizontally(tween(220)) { motionDirection * it / 16 }
                            else EnterTransition.None
                        },
                        exitTransition = {
                            if (prefs.chat.pageMotion && systemMotion) fadeOut(tween(130)) else ExitTransition.None
                        },
                        popEnterTransition = {
                            if (prefs.chat.pageMotion && systemMotion) fadeIn(tween(160)) else EnterTransition.None
                        },
                        popExitTransition = {
                            if (prefs.chat.pageMotion && systemMotion) fadeOut(tween(130)) + slideOutHorizontally(tween(180)) { motionDirection * it / 16 }
                            else ExitTransition.None
                        }
                    ) {
                        composable<InboxRoute> {
                            val conversationIndex by viewModel.conversationIndex.collectAsStateWithLifecycle()
                            val fastInbox by viewModel.fastInbox.collectAsStateWithLifecycle()
                            val hiddenKeys by viewModel.movedKeys.collectAsStateWithLifecycle()
                            val minute by viewModel.inboxClock.collectAsStateWithLifecycle()
                            val drafts by viewModel.inboxDrafts.collectAsStateWithLifecycle()
                            val contactsGranted by viewModel.contactsAccess.collectAsStateWithLifecycle()
                            val categoryNavigation by viewModel.categoryNavigation.collectAsStateWithLifecycle()
                            ConversationsScreen(
                                index = conversationIndex,
                                fastInbox = fastInbox,
                                hiddenKeys = hiddenKeys,
                                minute = minute,
                                unreadAtLaunch = (startupPrefs?.home ?: prefs.home) == HomePage.UNREAD,
                                categoryAtLaunch = (startupPrefs ?: prefs).takeIf { it.home == HomePage.CATEGORY }?.let { it.homeCategory ?: categories.firstOrNull()?.id },
                                leftSwipe = prefs.inboxLeft,
                                rightSwipe = prefs.inboxRight,
                                onRead = viewModel::markConversationRead,
                                onDelete = viewModel::deleteConversations,
                                onMove = viewModel::moveConversations,
                                drafts = drafts,
                                scheduled = scheduled,
                                onScopedRead = viewModel::markInboxSelectionRead,
                                palette = prefs.chipPalette,
                                defaultSearch = prefs.searchMatch,
                                iconMenus = prefs.chat.iconMenus,
                                contactsGranted = contactsGranted,
                                onContactsPermission = viewModel::onContactsPermissionUpdated,
                                onCleanup = { navController.navigate(BlocklistRoute) },
                                organization = organization,
                                onFlag = viewModel::toggleConversation,
                                onMute = viewModel::setConversationMute,
                                onUnread = viewModel::markConversationUnread,
                                categories = categories,
                                canRead = smsAccess.canRead,
                                isDefault = smsAccess.isDefault,
                                onPermissionResult = viewModel::onSmsPermissionUpdated,
                                onOpenChat = { address, spamOnly ->
                                    if (spamOnly) viewModel.openSpamConversation(address) else viewModel.openSmsDraft(address)
                                },
                                onRestoreSpam = viewModel::restoreSpamMessage,
                                onSettings = { navController.navigate(SettingsRoute) },
                                onManageCategories = { navController.navigate(SettingsDetailRoute(SettingsSection.CATEGORIES.name)) },
                                onCategoryPolicy = { id -> navController.navigate(SettingsDetailRoute(SettingsSection.NOTIFICATIONS.name, id)) },
                                categoryNavigation = categoryNavigation,
                                updateNavigation = viewModel::updateCategoryNavigation,
                                weeklyCandidateCount = weeklyState.newCount.takeIf { weeklyState.enabled } ?: 0,
                                onOpenWeeklyReview = { navController.navigate(WeeklySpamReviewRoute) { launchSingleTop = true } },
                                density = prefs.inboxDensity,
                                sort = prefs.inboxSort,
                                onLock = if (appLockEnabled) com.example.data.privacy.AppLock::lock else null,
                                onOpenMoved = if (pinConfigured) ({ openMoved(false) }) else null,
                                onMoveToMoved = ::requestMove
                            )
                        }
                        composable<SpamLearningRoute> {
                            SpamLearningSettings(filterRules, prefs.persianSpamEnabled) { navController.popBackStack() }
                        }
                        composable<WeeklySpamReviewRoute> {
                            com.example.ui.screens.WeeklySpamReviewScreen(weeklyState, weeklyReview, categories) {
                                navController.popBackStack()
                            }
                        }
                        composable<ConversationRoute> {
                            val deviceContacts by viewModel.deviceContacts.collectAsStateWithLifecycle()
                            val newDraftRecipient by viewModel.newDraftTo.collectAsStateWithLifecycle()
                            val groupRecipients by viewModel.groupDraftRecipients.collectAsStateWithLifecycle()
                            val chatLoading by viewModel.conversationLoading.collectAsStateWithLifecycle()
                            val spamHistoryOnly by viewModel.spamHistoryOnly.collectAsStateWithLifecycle()
                            val confirmedSpamIds by viewModel.confirmedSpamIds.collectAsStateWithLifecycle()
                            val recentIndex by viewModel.conversationIndex.collectAsStateWithLifecycle()
                            val recentRecipients = remember(recentIndex) {
                                recentIndex?.previews(null).orEmpty().take(12).map { it.address to it.name }
                            }
                            fun closeChat() {
                                if (navController.currentDestination?.hasRoute<ConversationRoute>() != true) return
                                if (!navController.popBackStack()) {
                                    navController.navigate(InboxRoute) { launchSingleTop = true }
                                }
                                viewModel.closeSmsDraft()
                            }
                            BackHandler { if (!sending) closeChat() }
                            val recipient = draftRecipient
                            if (recipient == null || !smsAccess.isDefault || !smsAccess.canRead) {
                                LaunchedEffect(Unit) { closeChat() }
                            } else {
                                val widgetFocus by viewModel.quickMessageFocus.collectAsStateWithLifecycle()
                                val historyHasOlder by viewModel.conversationHasOlder.collectAsStateWithLifecycle()
                                var categoryMessage by remember(recipient) { mutableStateOf<com.example.data.sms.DeviceSmsMessage?>(null) }
                                categoryMessage?.let { message ->
                                    val hierarchy = remember(categories) { com.example.domain.CategoryHierarchy.fromLegacy(categories) }
                                    com.example.ui.screens.CategoryPicker(
                                        hierarchy, com.example.data.local.CategoryNavigationState(),
                                        organization.messageCategories[message.id]?.category, emptyMap(),
                                        onDismiss = { categoryMessage = null },
                                        onChoose = { category ->
                                            categoryMessage = null
                                            viewModel.assignMessageCategory(message, category)
                                        },
                                        allowed = categories.map { it.id }.toSet()
                                    )
                                }
                                var categorySender by rememberSaveable(recipient) { mutableStateOf<String?>(null) }
                                var senderCategory by rememberSaveable(recipient) { mutableStateOf<String?>(null) }
                                categorySender?.let { sender ->
                                    val selectedId = senderCategory
                                    if (selectedId == null) {
                                        val hierarchy = remember(categories) { com.example.domain.CategoryHierarchy.fromLegacy(categories) }
                                        com.example.ui.screens.CategoryPicker(
                                            hierarchy, com.example.data.local.CategoryNavigationState(),
                                            organization.categorySenderRules[DeviceSms.numberKey(sender)], emptyMap(),
                                            onDismiss = { categorySender = null },
                                            onChoose = { id ->
                                                if (id == null) {
                                                    viewModel.moveConversations(listOf(sender), null, com.example.domain.CategoryScope.ALL)
                                                    categorySender = null
                                                } else senderCategory = id
                                            },
                                            allowed = categories.map { it.id }.toSet()
                                        )
                                    } else {
                                        fun apply(scope: com.example.domain.CategoryScope) {
                                            viewModel.moveConversations(listOf(sender), selectedId, scope)
                                            senderCategory = null
                                            categorySender = null
                                        }
                                        androidx.compose.material3.AlertDialog(
                                            onDismissRequest = { senderCategory = null },
                                            title = { Text(stringResource(R.string.qb_header_category)) },
                                            text = {
                                                Column {
                                                    Text(android.text.BidiFormatter.getInstance().unicodeWrap(sender))
                                                    TextButton(onClick = { apply(com.example.domain.CategoryScope.FUTURE) }) {
                                                        Text(stringResource(R.string.qb_header_category_future))
                                                    }
                                                    TextButton(onClick = { apply(com.example.domain.CategoryScope.ALL) }) {
                                                        Text(stringResource(R.string.qb_header_category_all))
                                                    }
                                                }
                                            },
                                            confirmButton = {
                                                TextButton(onClick = { apply(com.example.domain.CategoryScope.EXISTING) }) {
                                                    Text(stringResource(R.string.qb_header_category_existing))
                                                }
                                            },
                                            dismissButton = {
                                                BackIconButton(onClick = { senderCategory = null })
                                            }
                                        )
                                    }
                                }
                                SmsComposer(
                                    simPreference = organization.simPreferences[DeviceSms.numberKey(recipient.ifBlank { newDraftRecipient })]
                                        ?: com.example.domain.SimPreference(),
                                    onSimPreference = viewModel::setSimPreference,
                                    focusOnOpen = widgetFocus,
                                    onFocusConsumed = viewModel::consumeQuickMessageFocus,
                                    initialRecipient = recipient,
                                    initialBody = initialSmsBody,
                                    onBodyChange = viewModel::editSmsDraft,
                                    newDraftRecipient = newDraftRecipient,
                                    onNewDraftRecipient = viewModel::editNewDraftRecipient,
                                    onSwitchRecipient = { address -> viewModel.openSmsDraft(address) },
                                    onQuoteTo = { address, quote -> viewModel.openSmsDraft(address, quote) },
                                    onContactsPermission = viewModel::onContactsPermissionUpdated,
                                    history = conversation.filter {
                                        it.id !in hiddenSmsIds && (it.isIncoming && it.id in confirmedSpamIds) == spamHistoryOnly
                                    },
                                    readOnly = spamHistoryOnly,
                                    onRestoreSpam = viewModel::restoreSpamMessage,
                                    historyLoading = chatLoading,
                                    historyHasOlder = historyHasOlder,
                                    onLoadOlderHistory = viewModel::loadOlderConversationMessages,
                                    onLoadFullHistory = viewModel::loadFullConversationForSearch,
                                    contacts = deviceContacts,
                                    recentRecipients = recentRecipients,
                                    groupTargets = groupRecipients,
                                    onPickGroupRecipients = viewModel::editGroupDraftRecipients,
                                    onSendGroup = viewModel::sendGroup,
                                    sending = sending, error = sendError,
                                    requestedOptions = prefs.chat,
                                    defaultSearch = prefs.searchMatch,
                                    starred = organization.starred,
                                    onVisibleMessages = viewModel::markVisibleSmsRead,
                                    onStar = viewModel::toggleStar,
                                    onDelete = viewModel::stageDeviceDelete,
                                    onSend = viewModel::sendSms,
                                    onRetry = viewModel::retrySms,
                                    onForward = { viewModel.openSmsDraft("", it) },
                                    onReact = viewModel::reactToSms,
                                    scheduled = if (spamHistoryOnly) emptyList() else scheduled.filter {
                                        DeviceSms.numberKey(it.recipient) == DeviceSms.numberKey(recipient)
                                    },
                                    onSchedule = viewModel::scheduleSms,
                                    onCancelScheduled = viewModel::cancelScheduledSms,
                                    onEditScheduled = viewModel::editScheduledSms,
                                    onSendScheduledNow = viewModel::sendScheduledSmsNow,
                                    readingPosition = viewModel.readingPosition(recipient),
                                    onReadingPosition = viewModel::saveReadingPosition,
                                    onDeleteSelected = viewModel::stageDeviceDeletes,
                                    onAssignCategory = { categoryMessage = it },
                                    onCategorizeSender = { categorySender = it },
                                    explainClassification = viewModel::explainMessageClassification,
                                    onDismiss = ::closeChat
                                )
                            }
                        }
                        composable<SettingsRoute> {
                            SettingsHome(
                                onOpen = { navController.navigate(SettingsDetailRoute(it.name)) },
                                onWelcome = { replayWelcome = true },
                                onTutorial = { replayTutorial = true },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<SettingsDetailRoute> { entry ->
                            val detail = entry.toRoute<SettingsDetailRoute>()
                            val section = SettingsSection.entries.firstOrNull { it.name == detail.section }
                            if (section == null) {
                                LaunchedEffect(detail.section) { navController.popBackStack() }
                                return@composable
                            }
                            SettingsPage(stringResource(section.title), onBack = { navController.popBackStack() }) {
                                when (section) {
                                    SettingsSection.BACKUP -> BackupSettings(snackbarHostState)
                                    SettingsSection.INBOX -> {
                                        SettingChoice("Inbox density", prefs.inboxDensity, com.example.data.local.InboxDensity.entries,
                                            com.example.data.local.InboxDensity::label, onSelect = viewModel::setInboxDensity)
                                        SettingChoice("Sort conversations", prefs.inboxSort, com.example.data.local.InboxSort.entries,
                                            com.example.data.local.InboxSort::label, onSelect = viewModel::setInboxSort)
                                        SettingChoice("Start screen", if (prefs.home == HomePage.CALLS) HomePage.MESSAGES else prefs.home,
                                            HomePage.entries.filterNot { it == HomePage.CALLS }, HomePage::label, Icons.Outlined.Home, viewModel::setHome)
                                        SettingChoice("Search matching", prefs.searchMatch, SearchMatch.entries, SearchMatch::label, Icons.Outlined.Search, viewModel::setSearchMatch)
                                        if (prefs.home == HomePage.CATEGORY && categories.isNotEmpty()) {
                                            val selected = categories.firstOrNull { it.id == prefs.homeCategory } ?: categories.first()
                                            SettingChoice("Startup category", selected, categories, { it.name }, Icons.Outlined.Label) { viewModel.setHomeCategory(it.id) }
                                        }
                                        SettingChoice("Inbox swipe left", prefs.inboxLeft, InboxSwipe.entries, InboxSwipe::label, Icons.Outlined.SwipeLeft) { viewModel.setInboxSwipe(true, it) }
                                        SettingChoice("Inbox swipe right", prefs.inboxRight, InboxSwipe.entries, InboxSwipe::label, Icons.Outlined.SwipeRight) { viewModel.setInboxSwipe(false, it) }
                                    }
                                    SettingsSection.CONVERSATIONS -> {
                                        ChatSettings(prefs.chat, viewModel::setChatOptions)
                                        if (smsAccess.canRead && smsAccess.isDefault) {
                                            SettingsLink(stringResource(R.string.qb_local_groups),
                                                icon = R.drawable.qb_feature_conversations) { showGroups = true }
                                        }
                                    }
                                    SettingsSection.FILTER_UPDATES -> {
                                        val installed by viewModel.installedCatalog.collectAsStateWithLifecycle()
                                        FilterUpdateSettings(installed, catalogBusy, catalogResult?.id?.toString())
                                    }
                                    SettingsSection.TRASH -> {
                                        val clock by viewModel.clock.collectAsStateWithLifecycle()
                                        TrashSettings(visiblePendingDeletes, clock, viewModel::undoDelete,
                                            viewModel::oldCodes, viewModel::trashOldCodes)
                                    }
                                    SettingsSection.APPEARANCE -> AppearanceSettings(
                                        prefs, viewModel::setThemeMode, viewModel::setAccent, viewModel::setAppFont, viewModel::setChipPalette
                                    )
                                    SettingsSection.CLEANUP -> {
                                        CleanupSettings(prefs, viewModel::setSwipeDelete, viewModel::setPersianSpamEnabled)
                                        com.example.ui.screens.SettingToggle(
                                            stringResource(R.string.weekly_title), stringResource(R.string.weekly_intro),
                                            weeklyState.enabled, Icons.Outlined.Search, weeklyReview::setEnabled
                                        )
                                        TextButton(onClick = { navController.navigate(WeeklySpamReviewRoute) { launchSingleTop = true } }) {
                                            Text(stringResource(R.string.weekly_open))
                                        }
                                        SettingsLink(
                                            stringResource(R.string.qb_spam_learning),
                                            stringResource(R.string.qb_spam_learning_detail),
                                            vector = Icons.Outlined.Insights
                                        ) { navController.navigate(SpamLearningRoute) { launchSingleTop = true } }
                                        SettingsLink(
                                            stringResource(R.string.qb_spam_open_cleanup),
                                            stringResource(R.string.qb_spam_open_cleanup_detail),
                                            icon = R.drawable.qb_feature_cleanup
                                        ) {
                                            navController.navigate(BlocklistRoute)
                                        }
                                    }
                                    SettingsSection.CATEGORIES -> {
                                        SettingsLink(
                                            stringResource(R.string.qb_section_filter_updates),
                                            stringResource(R.string.qb_section_filter_updates_detail),
                                            vector = SettingsSection.FILTER_UPDATES.icon
                                        ) { navController.navigate(SettingsDetailRoute(SettingsSection.FILTER_UPDATES.name)) }
                                        SettingsLink(
                                            stringResource(R.string.qb_category_assignment_rules),
                                            stringResource(R.string.qb_category_assignment_rules_detail),
                                            vector = SettingsSection.CATEGORIES.icon
                                        ) { navController.navigate(CategoryRulesRoute) }
                                        CategoryDisplaySettings()
                                        CategorySettings(
                                            categories, prefs.chipPalette, viewModel::saveCategory,
                                            viewModel::removeCategory, viewModel::restoreCategories
                                        )
                                    }
                                    SettingsSection.SCHEDULED -> {
                                        val scheduledContacts by viewModel.deviceContacts.collectAsStateWithLifecycle()
                                        ScheduledSettings(scheduled, scheduledContacts, viewModel::cancelScheduledSms,
                                            viewModel::editScheduledSms, viewModel::sendScheduledSmsNow)
                                    }
                                    SettingsSection.FOCUS -> {
                                        SettingsLink("Focus Shield", "Focus rules and daily work hours", icon = R.drawable.qb_feature_focus) { navController.navigate(FocusRoute) }
                                        SettingsLink("Contacts", "Contact access and stale contact cleanup", icon = R.drawable.qb_feature_contacts) { navController.navigate(ContactsRoute) }
                                    }
                                    SettingsSection.NOTIFICATIONS -> {
                                        NotificationSettings(
                                            prefs.localAlertsEnabled, viewModel.notificationHelper.hasNotificationPermission(), viewModel::setLocalAlertsEnabled
                                        )
                                        val taxonomy = remember(categories) {
                                            com.example.domain.CategoryTaxonomy.resolve(categories)
                                        }
                                        CategoryNotificationSettings(taxonomy, initialCategoryId = detail.categoryId)
                                    }
                                    SettingsSection.PRIVACY -> PrivacySettings(
                                        prefs.privacyRedactOverview, viewModel::setPrivacyRedactOverview,
                                        viewModel::wipeAllLocalData, onManageMoved = { openMoved(true) }
                                    )
                                    SettingsSection.ABOUT -> {
                                        Row(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                        ) {
                                            Image(
                                                painterResource(R.drawable.ic_quietbox_brand),
                                                contentDescription = null,
                                                modifier = Modifier.size(32.dp)
                                            )
                                            Text(
                                                stringResource(R.string.app_name),
                                                modifier = Modifier.padding(start = 12.dp),
                                                style = MaterialTheme.typography.titleLarge
                                            )
                                        }
                                        UpdateSection()
                                    }
                                }
                            }
                        }
                        composable<SmsCleanupRoute> {
                            val inboxUiState by viewModel.inboxUiState.collectAsStateWithLifecycle()
                            val cleanupFilters by viewModel.cleanupFilters.collectAsStateWithLifecycle()
                            InboxScreen(
                                filters = cleanupFilters,
                                uiState = inboxUiState,
                                onSelectBucket = viewModel::selectBucket,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onSearchTarget = viewModel::setCleanupSearch,
                                onOpenPrivacy = { navController.navigate(SettingsDetailRoute(SettingsSection.PRIVACY.name)) },
                                onSmsPermissionResult = viewModel::onSmsPermissionUpdated,
                                onCompose = { viewModel.openSmsDraft(it) },
                                onReadSms = viewModel::markSmsRead,
                                onBlockSender = viewModel::blockSenderFromMessage,
                                onArchiveMessage = viewModel::archiveMessage,
                                onDeleteMessages = viewModel::deleteMessages,
                                onCategorizeMessages = viewModel::categorizeMessages,
                                onEnableAllSms = viewModel::showAllSms,
                                swipeDelete = prefs.swipeDelete
                            )
                        }
                        composable<BlocklistRoute> {
                            val clock by viewModel.clock.collectAsStateWithLifecycle()
                            BlocklistScreen(
                                onBack = { navController.popBackStack() },
                                rules = filterRules,
                                onAddBlocklistEntry = viewModel::addBlocklistEntry,
                                onToggleRule = viewModel::toggleRuleEnabled,
                                onDeleteRule = viewModel::deleteRule,
                                onBulkSetEnabled = viewModel::bulkSetRulesEnabled,
                                onBulkDelete = viewModel::bulkDeleteRules,
                                onBuildExportJson = viewModel::buildBlocklistJsonExport,
                                onExportJsonToUri = viewModel::writeJsonToUri,
                                onOpenSmartRules = { navController.navigate(FiltersRoute) },
                                pending = visiblePendingDeletes,
                                now = clock,
                                onUndo = viewModel::undoDelete,
                                onReviewSpam = {
                                    viewModel.reviewSpam()
                                    navController.navigate(SmsCleanupRoute)
                                },
                                onShowSpam = {
                                    viewModel.selectBucket(InboxBucket.SPAM)
                                    navController.navigate(SmsCleanupRoute)
                                },
                                onManageSms = {
                                    viewModel.showAllSms()
                                    navController.navigate(SmsCleanupRoute)
                                }
                            )
                        }
                        composable<ContactsRoute> {
                            val contactsUiState by viewModel.contactsUiState.collectAsStateWithLifecycle()
                            ContactsScreen(
                                uiState = contactsUiState,
                                onPermissionResult = viewModel::onContactsPermissionUpdated,
                                onRefresh = viewModel::refreshContacts,
                                onSelectIssueFilter = viewModel::selectContactIssueFilter,
                                onSelectSource = viewModel::selectContactSource,
                                onSearchQueryChange = viewModel::updateContactSearch,
                                onToggleSelect = viewModel::toggleContactSelection,
                                onSelectAllVisible = viewModel::selectAllVisibleContacts,
                                onSelectSourceIssueBulk = viewModel::selectContactsBySourceAndIssue,
                                onClearSelection = viewModel::clearContactSelection,
                                onBulkEditSelected = viewModel::bulkEditSelectedContacts,
                                onBulkDeleteSelected = viewModel::bulkDeleteSelectedContacts,
                                onBlockContactSender = viewModel::blockContactInQuietBox,
                                onOpenSms = { viewModel.openSmsDraft(it) },
                                onOpenDuplicates = { navController.navigate(DuplicateContactsRoute) },
                                onBuildExportJson = viewModel::buildContactsJsonExport,
                                onExportJsonToUri = viewModel::writeJsonToUri,
                                onSelectStaleThreshold = viewModel::setStaleThreshold,
                                onToggleStaleChecklistItem = viewModel::toggleStaleChecklistItem,
                                onSelectHighConfidenceStale = viewModel::selectHighConfidenceStale,
                                onSelectAllStale = viewModel::selectAllStale,
                                onClearStaleSelection = viewModel::clearStaleSelection,
                                onBuildStaleBackupJson = viewModel::buildStaleCleanupJsonExport,
                                onExecuteOneClickCleanup = viewModel::executeOneClickStaleCleanup,
                                onMoveToMoved = ::requestMove
                            )
                        }
                        composable<DuplicateContactsRoute> {
                            val contactsState by viewModel.contactsUiState.collectAsStateWithLifecycle()
                            val linking by viewModel.contactLinkPending.collectAsStateWithLifecycle()
                            val undoCount by viewModel.contactLinkUndoCount.collectAsStateWithLifecycle()
                            DuplicateContactsScreen(
                                contacts = contactsState.allContacts,
                                writable = contactsState.hasWritePermission,
                                loading = contactsState.isLoading,
                                busy = linking,
                                undoCount = undoCount,
                                onPermissionResult = viewModel::onContactsPermissionUpdated,
                                onRequestRefresh = viewModel::onContactsPermissionUpdated,
                                onLink = viewModel::linkContacts,
                                onUndo = viewModel::undoContactLinks,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<CategoryRulesRoute> {
                            FiltersScreen(
                                rules = filterRules.filter {
                                    it.action == com.example.domain.RuleAction.ASSIGN_CATEGORY.name
                                },
                                categoriesOnly = true,
                                categoryNames = categories.associate { it.id to it.name },
                                onSaveRule = viewModel::saveRule,
                                onSimulate = viewModel::simulateRule,
                                onToggleRule = viewModel::toggleRuleEnabled,
                                onDeleteRule = viewModel::deleteRule,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                        composable<FiltersRoute> {
                            val ruleChanges by viewModel.ruleChanges.collectAsStateWithLifecycle()
                            FiltersScreen(
                                rules = filterRules,
                                ruleChanges = ruleChanges,
                                onRollback = viewModel::rollbackRule,
                                categoryNames = categories.associate { it.id to it.name },
                                onSaveRule = viewModel::saveRule,
                                onSimulate = viewModel::simulateRule,
                                onToggleRule = viewModel::toggleRuleEnabled,
                                onDeleteRule = viewModel::deleteRule,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                        composable<FocusRoute> {
                            val inboxUiState by viewModel.inboxUiState.collectAsStateWithLifecycle()
                            FocusScreen(
                                prefs = prefs,
                                isFocusActive = inboxUiState.isFocusActive,
                                remainingSeconds = inboxUiState.focusRemainingSeconds,
                                sessions = focusSessions,
                                onStartFocus = viewModel::startFocusSession,
                                onStopFocus = viewModel::stopFocusSessionEarly,
                                onSetStrictMode = viewModel::setFocusStrictMode,
                                onSetAllowUrgentVip = viewModel::setFocusAllowUrgentVip,
                                onAddFocusKeyword = viewModel::addFocusKeyword,
                                onRemoveFocusKeyword = viewModel::removeFocusKeyword,
                                onUpdateWorkSchedule = viewModel::updateWorkSchedule
                            )
                        }
                        composable<InsightsRoute> {
                            val analytics by viewModel.analytics.collectAsStateWithLifecycle()
                            InsightsScreen(
                                analytics = analytics,
                                rules = filterRules
                            )
                        }
                    }
                }
            }
        }
    }

}
