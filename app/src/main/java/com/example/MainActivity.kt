package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.notifications.NotificationHelper
import com.example.ui.components.CreateTempMailSheet
import com.example.ui.components.QrCodeBottomSheet
import com.example.ui.components.TubelightNavBar
import com.example.ui.components.TubelightTab
import com.example.ui.components.island.DynamicIslandOverlay
import com.example.ui.screens.AliasesScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.MessageReaderScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SavedMailsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.state.MaildropViewModel
import com.example.ui.theme.MaildropTheme
import com.example.ui.theme.MaildropThemeExtras
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

private const val ROUTE_INBOX = "inbox"
private const val ROUTE_SAVED = "saved"
private const val ROUTE_ALIASES = "aliases"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_READER = "reader/{messageId}"

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val mainTabs = listOf(
    NavTab(ROUTE_INBOX, "Inbox", Icons.Rounded.Inbox, Icons.Outlined.Inbox),
    NavTab(ROUTE_SAVED, "Saved", Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder),
    NavTab(ROUTE_ALIASES, "Aliases", Icons.Rounded.AlternateEmail, Icons.Outlined.AlternateEmail),
    NavTab(ROUTE_SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
)

class MainActivity : ComponentActivity() {
    private val viewModel: MaildropViewModel by viewModels()
    private val pendingMessageId = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingMessageId.value = intent?.getStringExtra(NotificationHelper.EXTRA_MESSAGE_ID)

        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val prefsLoaded by viewModel.preferencesLoaded.collectAsStateWithLifecycle()
            var splashFinished by remember { mutableStateOf(false) }

            val gateStage = when {
                !splashFinished -> "splash"
                !prefs.hasCompletedOnboarding -> "onboarding"
                else -> "main"
            }

            MaildropTheme(themePreference = prefs.themePreference) {
                Crossfade(
                    targetState = gateStage,
                    animationSpec = tween(280),
                    label = "app_stage_transition"
                ) { stage ->
                    when (stage) {
                        "splash" -> SplashScreen(
                            isReady = prefsLoaded,
                            onFinished = { splashFinished = true }
                        )
                        "onboarding" -> OnboardingScreen(
                            onFinish = { viewModel.completeOnboarding() }
                        )
                        else -> MaildropRoot(
                            viewModel = viewModel,
                            pendingMessageId = pendingMessageId.value,
                            onConsumePendingMessage = { pendingMessageId.value = null }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val msgId = intent.getStringExtra(NotificationHelper.EXTRA_MESSAGE_ID)
        if (!msgId.isNullOrBlank()) {
            pendingMessageId.value = msgId
        }
    }
}

@Composable
private fun MaildropRoot(
    viewModel: MaildropViewModel,
    pendingMessageId: String?,
    onConsumePendingMessage: () -> Unit
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val activeAccount by viewModel.activeAccount.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val unreadCounts by viewModel.unreadCountsByAccount.collectAsStateWithLifecycle()
    val totalCachedMessages by viewModel.totalCachedMessages.collectAsStateWithLifecycle()
    val savedAliases by viewModel.savedAliases.collectAsStateWithLifecycle()
    val isCreatingAccount by viewModel.isCreatingAccount.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val isOffline by viewModel.isOffline.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val availableDomains by viewModel.availableDomains.collectAsStateWithLifecycle()
    val qrAddress by viewModel.qrAddress.collectAsStateWithLifecycle()
    val prefsLoaded by viewModel.preferencesLoaded.collectAsStateWithLifecycle()
    val openSupportPageTrigger by viewModel.openSupportPageTrigger.collectAsStateWithLifecycle()
    val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()
    val isCheckingUpdates by viewModel.isCheckingUpdates.collectAsStateWithLifecycle()
    val islandAlert by viewModel.islandAlert.collectAsStateWithLifecycle()

    var hasPromptedNotif by remember { mutableStateOf(false) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var showSupportPopup by remember { mutableStateOf(false) }

    LaunchedEffect(prefsLoaded, prefs.hasShownSupportPrompt) {
        if (prefsLoaded && !prefs.hasShownSupportPrompt) {
            delay(850L)
            showSupportPopup = true
        }
    }
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setBackgroundAlertsEnabled(granted)
    }

    // Lifecycle-aware foreground polling
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.startForegroundPolling()
                    viewModel.checkForAppUpdateOnResume()
                }
                Lifecycle.Event.ON_PAUSE -> viewModel.stopForegroundPolling()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopForegroundPolling()
        }
    }

    // Standard Snackbar feedback events
    LaunchedEffect(Unit) {
        viewModel.toastEvents.collectLatest { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    // Deep-link from push notification tap
    LaunchedEffect(pendingMessageId) {
        if (!pendingMessageId.isNullOrBlank()) {
            viewModel.openMessage(pendingMessageId)
            navController.navigate("reader/$pendingMessageId")
            onConsumePendingMessage()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isReaderRoute = currentDestination?.route?.startsWith("reader/") == true
    val activeUnreadCount = remember(activeMessages) { activeMessages.count { !it.isRead } }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && !isReaderRoute) {
                    val tubelightTabs = remember(activeUnreadCount) {
                        mainTabs.map { tab ->
                            TubelightTab(
                                route = tab.route,
                                label = tab.label,
                                selectedIcon = tab.selectedIcon,
                                unselectedIcon = tab.unselectedIcon,
                                badgeCount = if (tab.route == ROUTE_INBOX) activeUnreadCount else 0
                            )
                        }
                    }
                    TubelightNavBar(
                        tabs = tubelightTabs,
                        currentDestinationHierarchy = currentDestination?.hierarchy?.map { it.route }?.toSet().orEmpty(),
                        onSelectRoute = { route ->
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && !isReaderRoute) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        unreadCount = if (tab.route == ROUTE_INBOX) activeUnreadCount else 0
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaildropThemeExtras.colors.mutedText,
                                    unselectedTextColor = MaildropThemeExtras.colors.mutedText
                                )
                            )
                        }
                    }
                    VerticalDivider(
                        thickness = 0.6.dp,
                        color = MaildropThemeExtras.colors.hairline
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(top = if (!isReaderRoute) 44.dp else 0.dp)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_INBOX
                    ) {
                        composable(ROUTE_INBOX) {
                            InboxScreen(
                                activeAccount = activeAccount,
                                messages = activeMessages,
                                pollIntervalSeconds = prefs.pollIntervalSeconds,
                                trackerShieldEnabled = prefs.trackerShieldEnabled,
                                isCreatingAccount = isCreatingAccount,
                                isRefreshing = isRefreshing,
                                isOffline = isOffline,
                                statusMessage = statusMessage,
                                onCreateAddress = { showCreateSheet = true },
                                onRefresh = { viewModel.syncActiveInbox(silent = false) },
                                onCopyAddress = { viewModel.copyToClipboard(it, "Email address") },
                                onCopyOtp = { viewModel.copyOtp(it) },
                                onShowQr = { viewModel.showQrFor(it) },
                                onToggleSave = { id, save -> viewModel.toggleAccountSaved(id, save) },
                                onBurnInbox = { id -> viewModel.burnInbox(id) },
                                onOpenMessage = { messageId ->
                                    viewModel.openMessage(messageId)
                                    navController.navigate("reader/$messageId")
                                },
                                onOpenSaved = {
                                    navController.navigate(ROUTE_SAVED) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onDismissStatus = { viewModel.dismissStatusMessage() },
                                availableUpdate = availableUpdate,
                                onOpenUpdate = { viewModel.openUpdateDownload(it) }
                            )
                        }

                        composable(ROUTE_SAVED) {
                            SavedMailsScreen(
                                accounts = accounts,
                                unreadCounts = unreadCounts,
                                onCreateAddress = { showCreateSheet = true },
                                onOpenAccount = { id ->
                                    viewModel.switchAccount(id)
                                    navController.navigate(ROUTE_INBOX) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onToggleSave = { id, save -> viewModel.toggleAccountSaved(id, save) },
                                onCopyAddress = { viewModel.copyToClipboard(it, "Email address") },
                                onShowQr = { viewModel.showQrFor(it) },
                                onDeleteAccount = { viewModel.deleteAccount(it) }
                            )
                        }

                        composable(ROUTE_ALIASES) {
                            AliasesScreen(
                                savedBaseGmail = prefs.savedBaseGmail,
                                savedAliases = savedAliases,
                                onBaseGmailChanged = { viewModel.saveBaseGmail(it) },
                                onSaveAlias = { base, alias, type, tag, notes ->
                                    viewModel.saveGmailAlias(base, alias, type, tag, notes)
                                },
                                onToggleFavorite = { viewModel.toggleAliasFavorite(it) },
                                onDeleteAlias = { viewModel.deleteAlias(it) },
                                onCopy = { viewModel.copyToClipboard(it, "Gmail alias") },
                                onShowQr = { viewModel.showQrFor(it) }
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(
                                preferences = prefs,
                                totalCachedMessages = totalCachedMessages,
                                onSetTheme = { viewModel.setThemePreference(it) },
                                onSetPollInterval = { viewModel.setPollIntervalSeconds(it) },
                                onSetBackgroundAlerts = { viewModel.setBackgroundAlertsEnabled(it) },
                                onSetTrackerShield = { viewModel.setTrackerShieldEnabled(it) },
                                onSetDefaultExpiryHours = { viewModel.setDefaultExpiryHours(it) },
                                onClearMessageCache = { viewModel.clearMessageCache() },
                                onWipeAllData = { viewModel.wipeAllData() },
                                onReplayOnboarding = { viewModel.replayOnboarding() },
                                onDecodeUpiId = { viewModel.decodeUpiIdOnDonate() },
                                onCopyUpiId = { upi -> viewModel.copyUpiId(upi) },
                                onSlideToPay = { upi, amount -> viewModel.openUpiAppChooser(upi, amount) },
                                openSupportPageTrigger = openSupportPageTrigger,
                                availableUpdate = availableUpdate,
                                isCheckingUpdates = isCheckingUpdates,
                                onCheckUpdates = { viewModel.checkForAppUpdate(manual = true) },
                                onOpenUpdate = { viewModel.openUpdateDownload(it) }
                            )
                        }

                        composable(
                            route = ROUTE_READER,
                            arguments = listOf(navArgument("messageId") { type = NavType.StringType })
                        ) { entry ->
                            val messageId = entry.arguments?.getString("messageId").orEmpty()
                            val messageFlow = remember(messageId) { viewModel.observeMessage(messageId) }
                            val message by messageFlow.collectAsStateWithLifecycle()

                            MessageReaderScreen(
                                message = message,
                                trackerShieldEnabled = prefs.trackerShieldEnabled,
                                onBack = { navController.popBackStack() },
                                onCopyOtp = { viewModel.copyOtp(it) },
                                onDelete = { id ->
                                    viewModel.deleteMessage(id) {
                                        navController.popBackStack()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        if (!isReaderRoute) {
            DynamicIslandOverlay(
                activeAccount = activeAccount,
                latestMessage = activeMessages.firstOrNull(),
                unreadCount = activeUnreadCount,
                isCreatingAccount = isCreatingAccount,
                isRefreshing = isRefreshing,
                isOffline = isOffline,
                availableUpdate = availableUpdate,
                alertEvent = islandAlert,
                onDismissAlert = { viewModel.dismissIslandAlert() },
                onCreateAddress = { showCreateSheet = true },
                onCopyAddress = { viewModel.copyToClipboard(it, "Email address") },
                onCopyOtp = { viewModel.copyOtp(it) },
                onRefresh = { viewModel.syncActiveInbox(silent = false) },
                onOpenUpdate = { viewModel.openUpdateDownload(it) },
                modifier = Modifier.padding(start = if (useRail) 80.dp else 0.dp)
            )
        }
    }

    qrAddress?.let { address ->
        QrCodeBottomSheet(
            address = address,
            onDismiss = { viewModel.dismissQr() },
            onCopy = { viewModel.copyToClipboard(address, "Email address") },
            onShare = { viewModel.shareText(address, "Share Maildrop address") }
        )
    }

    if (showCreateSheet) {
        LaunchedEffect(Unit) {
            if (availableDomains.isEmpty()) {
                viewModel.loadDomains()
            }
        }
        CreateTempMailSheet(
            availableDomains = availableDomains,
            defaultExpiryHours = prefs.defaultExpiryHours,
            isCreating = isCreatingAccount,
            onDismiss = { showCreateSheet = false },
            onCreate = { purpose, customUsername, domain, label, expiryHours ->
                viewModel.createNewInbox(
                    customUsername = customUsername,
                    preferredDomain = domain,
                    label = label,
                    expiryHoursOverride = expiryHours,
                    usernamePrefix = purpose.usernamePrefix
                ) {
                    showCreateSheet = false
                    if (!hasPromptedNotif &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !NotificationHelper.hasNotificationPermission(context)
                    ) {
                        hasPromptedNotif = true
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }
        )
    }

    if (showSupportPopup) {
        AlertDialog(
            onDismissRequest = {
                showSupportPopup = false
                viewModel.markSupportPromptShown()
            },
            icon = {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.VolunteerActivism,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.background,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            },
            title = {
                Text(
                    text = "Donate & Support Developer",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Enjoying Maildrop? Support the developer with a quick UPI tip to help keep free temporary email servers & updates running.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaildropThemeExtras.colors.mutedText,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSupportPopup = false
                        viewModel.triggerOpenSupportPage()
                        navController.navigate(ROUTE_SETTINGS) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onBackground,
                        contentColor = MaterialTheme.colorScheme.background
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("support_popup_go_to_payout")
                ) {
                    Text("Go to Payout Page")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSupportPopup = false
                        viewModel.markSupportPromptShown()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("support_popup_dismiss")
                ) {
                    Text("Maybe Later")
                }
            }
        )
    }

    val pendingUpdate = availableUpdate
    if (pendingUpdate != null &&
        prefsLoaded &&
        !showSupportPopup &&
        prefs.dismissedUpdateKey != pendingUpdate.updateKey
    ) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissUpdatePrompt(pendingUpdate.updateKey) },
            icon = {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.background,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            },
            title = {
                Text(
                    text = "Update Available (${pendingUpdate.versionLabel})",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = pendingUpdate.releaseNotes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaildropThemeExtras.colors.mutedText,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.dismissUpdatePrompt(pendingUpdate.updateKey)
                        viewModel.openUpdateDownload(pendingUpdate)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onBackground,
                        contentColor = MaterialTheme.colorScheme.background
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("update_popup_update_now")
                ) {
                    Text("Update Now")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.dismissUpdatePrompt(pendingUpdate.updateKey) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("update_popup_later")
                ) {
                    Text("Later")
                }
            }
        )
    }
}

@Composable
private fun TabIconWithBadge(
    tab: NavTab,
    selected: Boolean,
    unreadCount: Int
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (unreadCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text(if (unreadCount > 99) "99+" else unreadCount.toString())
                }
            }
        ) {
            Icon(icon, contentDescription = tab.label)
        }
    } else {
        Icon(icon, contentDescription = tab.label)
    }
}
