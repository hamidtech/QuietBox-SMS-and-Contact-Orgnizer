package com.example

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.ui.components.CaptureMessageSheet
import com.example.ui.components.PrivacySettingsSheet
import com.example.ui.navigation.BlocklistRoute
import com.example.ui.navigation.ContactsRoute
import com.example.ui.navigation.FiltersRoute
import com.example.ui.navigation.FocusRoute
import com.example.ui.navigation.InboxRoute
import com.example.ui.navigation.InsightsRoute
import com.example.ui.navigation.QuietBoxTopDestination
import com.example.ui.screens.BlocklistScreen
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.FiltersScreen
import com.example.ui.screens.FocusScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.theme.QuietBoxTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: QuietBoxViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleShareIntent(intent)

        setContent {
            val prefs by viewModel.prefs.collectAsStateWithLifecycle()

            LaunchedEffect(prefs.privacyRedactOverview) {
                if (prefs.privacyRedactOverview) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            QuietBoxTheme {
                QuietBoxAppShell(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            val sharedSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
            if (!sharedText.isNullOrBlank()) {
                viewModel.handleIncomingSharedText(sharedSubject, sharedText)
            }
            intent.action = null
        }
    }
}

@Composable
fun QuietBoxAppShell(viewModel: QuietBoxViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val inboxUiState by viewModel.inboxUiState.collectAsStateWithLifecycle()
    val contactsUiState by viewModel.contactsUiState.collectAsStateWithLifecycle()
    val filterRules by viewModel.filterRules.collectAsStateWithLifecycle()
    val focusSessions by viewModel.focusSessions.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val analytics by viewModel.analytics.collectAsStateWithLifecycle()
    val captureSheetOpen by viewModel.captureSheetOpen.collectAsStateWithLifecycle()
    val pendingShareDraft by viewModel.pendingShareDraft.collectAsStateWithLifecycle()
    val privacySheetOpen by viewModel.privacySheetOpen.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        QuietBoxTopDestination.entries.forEach { dest ->
                            val selected = currentDestination?.hasRoute(dest.route::class) == true ||
                                (dest == QuietBoxTopDestination.BLOCKLIST &&
                                    currentDestination?.hasRoute(FiltersRoute::class) == true)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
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
                                (dest == QuietBoxTopDestination.BLOCKLIST &&
                                    currentDestination?.hasRoute(FiltersRoute::class) == true)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = InboxRoute
                    ) {
                        composable<InboxRoute> {
                            InboxScreen(
                                uiState = inboxUiState,
                                onSelectBucket = viewModel::selectBucket,
                                onSelectPlatform = viewModel::selectPlatform,
                                onToggleSearch = viewModel::toggleSearchBar,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onOpenCapture = { viewModel.openCaptureSheet() },
                                onOpenPrivacy = viewModel::openPrivacySheet,
                                onOpenFocusTab = { navigateTopLevel(FocusRoute) },
                                onSmsPermissionResult = viewModel::onSmsPermissionUpdated,
                                onSyncSms = { viewModel.syncDeviceSms(showFeedback = true) },
                                onMarkPriority = viewModel::markMessagePriority,
                                onBlockSender = viewModel::blockSenderFromMessage,
                                onArchiveMessage = viewModel::archiveMessage,
                                onDeleteMessage = viewModel::deleteMessage,
                                onShowToastMessage = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )
                        }
                        composable<BlocklistRoute> {
                            BlocklistScreen(
                                rules = filterRules,
                                onAddBlocklistEntry = viewModel::addBlocklistEntry,
                                onToggleRule = viewModel::toggleRuleEnabled,
                                onDeleteRule = viewModel::deleteRule,
                                onBulkSetEnabled = viewModel::bulkSetRulesEnabled,
                                onBulkDelete = viewModel::bulkDeleteRules,
                                onBuildExportJson = viewModel::buildBlocklistJsonExport,
                                onExportJsonToUri = viewModel::writeJsonToUri,
                                onOpenSmartRules = { navController.navigate(FiltersRoute) }
                            )
                        }
                        composable<ContactsRoute> {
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
                                onUpdateSingleContact = viewModel::updateSingleContact,
                                onBulkEditSelected = viewModel::bulkEditSelectedContacts,
                                onBulkDeleteSelected = viewModel::bulkDeleteSelectedContacts,
                                onBlockContactSender = viewModel::blockContactInQuietBox,
                                onBuildExportJson = viewModel::buildContactsJsonExport,
                                onExportJsonToUri = viewModel::writeJsonToUri,
                                onSelectStaleThreshold = viewModel::setStaleThreshold,
                                onToggleStaleChecklistItem = viewModel::toggleStaleChecklistItem,
                                onSelectHighConfidenceStale = viewModel::selectHighConfidenceStale,
                                onSelectAllStale = viewModel::selectAllStale,
                                onClearStaleSelection = viewModel::clearStaleSelection,
                                onBuildStaleBackupJson = viewModel::buildStaleCleanupJsonExport,
                                onExecuteOneClickCleanup = viewModel::executeOneClickStaleCleanup
                            )
                        }
                        composable<FiltersRoute> {
                            FiltersScreen(
                                rules = filterRules,
                                evaluatePreview = viewModel::evaluatePreview,
                                onSaveRule = viewModel::saveRule,
                                onToggleRule = viewModel::toggleRuleEnabled,
                                onDeleteRule = viewModel::deleteRule,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                        composable<FocusRoute> {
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

    if (captureSheetOpen) {
        CaptureMessageSheet(
            initialDraft = pendingShareDraft,
            evaluatePreview = viewModel::evaluatePreview,
            onDismiss = viewModel::closeCaptureSheet,
            onSubmit = viewModel::ingestMessage
        )
    }

    if (privacySheetOpen) {
        PrivacySettingsSheet(
            prefs = prefs,
            hasNotificationPermission = viewModel.notificationHelper.hasNotificationPermission(),
            onToggleRedactOverview = viewModel::setPrivacyRedactOverview,
            onToggleLocalAlerts = viewModel::setLocalAlertsEnabled,
            onSelectAutoPurgeDays = viewModel::setAutoPurgeDays,
            onWipeAllData = viewModel::wipeAllLocalData,
            onDismiss = viewModel::closePrivacySheet
        )
    }
}
