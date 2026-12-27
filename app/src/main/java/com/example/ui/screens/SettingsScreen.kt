package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.AppPreferences
import com.example.domain.AppUpdateInfo
import com.example.notifications.NotificationHelper
import com.example.ui.components.CupertinoCard
import com.example.ui.components.CupertinoIconBadge
import com.example.ui.components.CupertinoSectionFooter
import com.example.ui.components.CupertinoSectionHeader
import com.example.ui.components.CupertinoSegmentedControl
import com.example.ui.components.InsetDivider
import com.example.ui.components.kokonut.AmountPad
import com.example.ui.components.kokonut.SlideToConfirm
import com.example.ui.components.kokonut.StackPanel
import com.example.ui.components.kokonut.TipOption
import com.example.ui.components.kokonut.TipSelector
import com.example.ui.components.rememberAppleSpacing
import com.example.ui.components.reui.ReuiButton
import com.example.ui.theme.MaildropThemeExtras
import com.example.ui.theme.ThemePreference

private enum class SettingsPanel(val title: String) {
    APPEARANCE("Appearance"),
    ALERTS("Inbox & Alerts"),
    PRIVACY("Privacy & Shield"),
    SUPPORT("Support Developer"),
    STORAGE("Cache & Data"),
    ABOUT("About Maildrop")
}

/**
 * Settings screen rebuilt with Kokonut UI's `stack-panel` (NV-10) drill-down navigation.
 * Uses Android's OS UPI app chooser on Slide-to-Pay with on-demand Base64 decoding.
 */
@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    totalCachedMessages: Int,
    onSetTheme: (ThemePreference) -> Unit,
    onSetPollInterval: (Int) -> Unit,
    onSetBackgroundAlerts: (Boolean) -> Unit,
    onSetTrackerShield: (Boolean) -> Unit,
    onSetDefaultExpiryHours: (Int) -> Unit,
    onClearMessageCache: () -> Unit,
    onWipeAllData: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onDecodeUpiId: () -> String,
    onCopyUpiId: (String) -> Unit,
    onSlideToPay: (decodedUpi: String, amountInr: Double?) -> Boolean,
    openSupportPageTrigger: Int = 0,
    availableUpdate: AppUpdateInfo? = null,
    isCheckingUpdates: Boolean = false,
    onCheckUpdates: () -> Unit = {},
    onOpenUpdate: (AppUpdateInfo) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activePanel by remember { mutableStateOf<SettingsPanel?>(null) }
    LaunchedEffect(openSupportPageTrigger) {
        if (openSupportPageTrigger > 0) {
            activePanel = SettingsPanel.SUPPORT
        }
    }
    var showClearCacheDialog by remember { mutableStateOf(false) }
    var showWipeAllDialog by remember { mutableStateOf(false) }
    var noUpiAppDialogUpi by remember { mutableStateOf<String?>(null) }
    var payResetCounter by remember { mutableIntStateOf(0) }
    var selectedTipOption by remember { mutableStateOf<TipOption?>(null) }
    var rawTipAmount by remember { mutableStateOf("0") }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onSetBackgroundAlerts(granted)
    }

    StackPanel(
        currentPanel = activePanel,
        rootTitle = "Settings",
        rootSubtitle = "Tap any section to drill in • swipe right to go back",
        panelTitle = { it.title },
        onBack = { activePanel = null },
        modifier = modifier,
        rootContent = {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val spacing = rememberAppleSpacing(maxWidth)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = spacing.horizontalMargin, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(spacing.sectionGap)
                ) {
                item(key = "group_prefs_header") {
                    CupertinoSectionHeader(title = "Preferences")
                }
                item(key = "group_prefs") {
                    CupertinoCard {
                        StackNavRow(
                            icon = Icons.Rounded.Contrast,
                            title = "Appearance",
                            value = preferences.themePreference.name.lowercase().replaceFirstChar { it.uppercase() },
                            onClick = { activePanel = SettingsPanel.APPEARANCE },
                            testTag = "settings_row_appearance"
                        )
                        InsetDivider(startPaddingDp = 64)
                        StackNavRow(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "Inbox & Alerts",
                            value = "${preferences.pollIntervalSeconds}s",
                            onClick = { activePanel = SettingsPanel.ALERTS },
                            testTag = "settings_row_alerts"
                        )
                        InsetDivider(startPaddingDp = 64)
                        StackNavRow(
                            icon = Icons.Rounded.Shield,
                            title = "Privacy & Shield",
                            value = if (preferences.trackerShieldEnabled) "Protected" else "Off",
                            onClick = { activePanel = SettingsPanel.PRIVACY },
                            testTag = "settings_row_privacy"
                        )
                    }
                }

                item(key = "group_support_header") {
                    CupertinoSectionHeader(title = "Support")
                }
                item(key = "group_support") {
                    CupertinoCard {
                        StackNavRow(
                            icon = Icons.Rounded.Favorite,
                            title = "Support Developer",
                            value = "UPI Pay",
                            iconContainer = MaterialTheme.colorScheme.onBackground,
                            iconTint = MaterialTheme.colorScheme.background,
                            onClick = { activePanel = SettingsPanel.SUPPORT },
                            testTag = "settings_row_support"
                        )
                    }
                    CupertinoSectionFooter(
                        text = "Opens your device's UPI app chooser (Google Pay, PhonePe, Paytm, BHIM)."
                    )
                }

                item(key = "group_system_header") {
                    CupertinoSectionHeader(title = "System")
                }
                item(key = "group_system") {
                    CupertinoCard {
                        StackNavRow(
                            icon = Icons.Rounded.Storage,
                            title = "Cache & Data",
                            value = "$totalCachedMessages cached",
                            onClick = { activePanel = SettingsPanel.STORAGE },
                            testTag = "settings_row_storage"
                        )
                        InsetDivider(startPaddingDp = 64)
                        StackNavRow(
                            icon = Icons.Rounded.VerifiedUser,
                            title = "About Maildrop",
                            value = if (availableUpdate != null) "Update ready" else "v${BuildConfig.VERSION_NAME}",
                            onClick = { activePanel = SettingsPanel.ABOUT },
                            testTag = "settings_row_about"
                        )
                    }
                }

                item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(24.dp)) }
            }
            }
        },
        detailContent = { panel ->
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val spacing = rememberAppleSpacing(maxWidth)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = spacing.horizontalMargin, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(spacing.sectionGap)
                ) {
                when (panel) {
                    SettingsPanel.APPEARANCE -> {
                        item(key = "appearance_card") {
                            CupertinoCard {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Display Theme",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Choose crisp Apple Light, true OLED Dark, or match your device automatically.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaildropThemeExtras.colors.mutedText
                                    )
                                    CupertinoSegmentedControl(
                                        options = listOf(
                                            ThemePreference.SYSTEM to "System",
                                            ThemePreference.LIGHT to "Light",
                                            ThemePreference.DARK to "Dark"
                                        ),
                                        selected = preferences.themePreference,
                                        onSelect = onSetTheme,
                                        modifier = Modifier.testTag("theme_segmented_control")
                                    )
                                }
                            }
                        }
                    }

                    SettingsPanel.ALERTS -> {
                        item(key = "alerts_card") {
                            CupertinoCard {
                                SettingsSwitchRow(
                                    icon = Icons.Rounded.NotificationsActive,
                                    iconTint = MaterialTheme.colorScheme.primary,
                                    iconBg = MaterialTheme.colorScheme.primaryContainer,
                                    title = "Background Push Alerts",
                                    subtitle = "Check active inboxes periodically and notify with OTP copy actions",
                                    checked = preferences.backgroundAlertsEnabled,
                                    onCheckedChange = { enable ->
                                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            !NotificationHelper.hasNotificationPermission(context)
                                        ) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            onSetBackgroundAlerts(enable)
                                        }
                                    }
                                )
                                InsetDivider(startPaddingDp = 64)
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Live Auto-Refresh Interval",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "How often the open inbox polls for new verification emails.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaildropThemeExtras.colors.mutedText
                                    )
                                    CupertinoSegmentedControl(
                                        options = listOf(
                                            5 to "5 sec",
                                            10 to "10 sec",
                                            30 to "30 sec"
                                        ),
                                        selected = preferences.pollIntervalSeconds,
                                        onSelect = onSetPollInterval
                                    )
                                }
                            }
                        }
                    }

                    SettingsPanel.PRIVACY -> {
                        item(key = "privacy_card") {
                            CupertinoCard {
                                SettingsSwitchRow(
                                    icon = Icons.Rounded.Shield,
                                    iconTint = MaildropThemeExtras.colors.shieldGreen,
                                    iconBg = MaildropThemeExtras.colors.shieldGreenContainer,
                                    title = "Tracker Shield",
                                    subtitle = "Strip spy pixels, scripts & remote images inside HTML emails",
                                    checked = preferences.trackerShieldEnabled,
                                    onCheckedChange = onSetTrackerShield
                                )
                                InsetDivider(startPaddingDp = 64)
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Timer,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Default Auto-Destruct Timer",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    CupertinoSegmentedControl(
                                        options = listOf(
                                            1 to "1h",
                                            24 to "24h",
                                            168 to "7d",
                                            0 to "Never"
                                        ),
                                        selected = preferences.defaultExpiryHours,
                                        onSelect = onSetDefaultExpiryHours
                                    )
                                }
                            }
                        }
                    }

                    SettingsPanel.SUPPORT -> {
                        item(key = "support_intro") {
                            CupertinoCard {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(spacing.cardPadding),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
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
                                    Text(
                                        text = "Support Maildrop",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Pick a tip preset or enter any custom amount, then slide to pick your UPI app.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaildropThemeExtras.colors.mutedText,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        item(key = "tip_selector_card") {
                            CupertinoCard {
                                Column(
                                    modifier = Modifier.padding(spacing.cardPadding),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "SELECT TIP (UPI • INR)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaildropThemeExtras.colors.mutedText
                                    )
                                    TipSelector(
                                        selectedOption = selectedTipOption,
                                        onSelect = { option ->
                                            selectedTipOption = option
                                            val preset = option.inrAmount
                                            if (preset != null) {
                                                rawTipAmount = preset.toInt().toString()
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        item(key = "amount_pad_card") {
                            CupertinoCard {
                                Column(
                                    modifier = Modifier.padding(spacing.cardPadding),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    AmountPad(
                                        rawAmount = rawTipAmount,
                                        currencySymbol = "₹",
                                        onRawAmountChange = { next ->
                                            rawTipAmount = next
                                            val parsed = next.toDoubleOrNull() ?: 0.0
                                            selectedTipOption = TipOption.entries.firstOrNull {
                                                it.inrAmount != null && it.inrAmount == parsed
                                            } ?: if (parsed > 0.0) TipOption.CUSTOM else null
                                        }
                                    )

                                    val tipValue = rawTipAmount.toDoubleOrNull() ?: 0.0
                                    val slidePayLabel = if (tipValue >= 1.0) {
                                        val formatted = if (tipValue % 1.0 == 0.0) {
                                            "₹${tipValue.toInt()}"
                                        } else {
                                            String.format(java.util.Locale.US, "₹%.2f", tipValue)
                                        }
                                        "Slide to pay $formatted"
                                    } else {
                                        "Slide to pay via UPI"
                                    }

                                    SlideToConfirm(
                                        text = slidePayLabel,
                                        confirmedText = "Opening UPI apps…",
                                        enabled = true,
                                        resetKey = "$rawTipAmount-$payResetCounter",
                                        onConfirm = {
                                            val decoded = onDecodeUpiId()
                                            val amount = rawTipAmount.toDoubleOrNull()?.takeIf { it >= 1.0 }
                                            val launched = onSlideToPay(decoded, amount)
                                            if (!launched && decoded.contains('@') && decoded != "[PASTE_YOUR_UPI_ID_HERE]") {
                                                noUpiAppDialogUpi = decoded
                                            }
                                            payResetCounter++
                                        },
                                        testTag = "slide_to_pay_upi"
                                    )
                                }
                            }
                            CupertinoSectionFooter(
                                text = "Opens your device's default UPI app chooser (Google Pay, PhonePe, Paytm, BHIM)."
                            )
                        }
                    }

                    SettingsPanel.STORAGE -> {
                        item(key = "storage_card") {
                            CupertinoCard {
                                SettingsActionRow(
                                    icon = Icons.Rounded.Storage,
                                    iconTint = MaterialTheme.colorScheme.primary,
                                    iconBg = MaterialTheme.colorScheme.primaryContainer,
                                    title = "Cached Emails",
                                    subtitle = "$totalCachedMessages message${if (totalCachedMessages == 1) "" else "s"} stored privately on device",
                                    onClick = null
                                )
                                InsetDivider(startPaddingDp = 64)
                                SettingsActionRow(
                                    icon = Icons.Rounded.Replay,
                                    iconTint = MaterialTheme.colorScheme.primary,
                                    iconBg = MaterialTheme.colorScheme.primaryContainer,
                                    title = "Replay Onboarding",
                                    subtitle = "View the interactive ShapeHero welcome screen again",
                                    onClick = onReplayOnboarding
                                )
                                InsetDivider(startPaddingDp = 64)
                                SettingsActionRow(
                                    icon = Icons.Rounded.CleaningServices,
                                    iconTint = MaterialTheme.colorScheme.onSurface,
                                    iconBg = MaterialTheme.colorScheme.surfaceVariant,
                                    title = "Clear Message Cache",
                                    subtitle = "Remove cached emails while keeping your addresses & aliases",
                                    onClick = { showClearCacheDialog = true }
                                )
                                InsetDivider(startPaddingDp = 64)
                                SettingsActionRow(
                                    icon = Icons.Rounded.DeleteForever,
                                    iconTint = MaterialTheme.colorScheme.error,
                                    iconBg = MaildropThemeExtras.colors.destructiveContainer,
                                    title = "Wipe All Local Data",
                                    subtitle = "Delete all disposable inboxes, messages, aliases & preferences",
                                    onClick = { showWipeAllDialog = true }
                                )
                            }
                        }
                    }

                    SettingsPanel.ABOUT -> {
                        item(key = "about_card") {
                            CupertinoCard {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.VerifiedUser,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.background,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "About Maildrop",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = "v${BuildConfig.VERSION_NAME} • Zero Trackers • Local-First",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = "Maildrop gives you instant disposable temp emails, smart +tag & dot Gmail aliases, and automatic OTP code detection while stripping tracking pixels.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Live temporary inboxes connect automatically to keyless public disposable-mail providers across multiple domain endings. Every saved temp email, Gmail alias, and cached message stays privately on your device.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaildropThemeExtras.colors.mutedText
                                    )
                                }
                            }
                        }

                        item(key = "updates_card") {
                            CupertinoCard {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CupertinoIconBadge(
                                            icon = Icons.Rounded.SystemUpdate,
                                            tint = if (availableUpdate != null) MaterialTheme.colorScheme.background
                                            else MaterialTheme.colorScheme.primary,
                                            containerColor = if (availableUpdate != null) MaterialTheme.colorScheme.onBackground
                                            else MaterialTheme.colorScheme.primaryContainer
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (availableUpdate != null) {
                                                    "Update Available (${availableUpdate.versionLabel})"
                                                } else {
                                                    "App Updates"
                                                },
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = availableUpdate?.releaseNotes
                                                    ?: "Checks GitHub Releases for newer builds.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaildropThemeExtras.colors.mutedText,
                                                maxLines = 3
                                            )
                                        }
                                    }

                                    if (availableUpdate != null) {
                                        ReuiButton(
                                            text = "Update Now",
                                            onClick = { onOpenUpdate(availableUpdate) },
                                            leadingIcon = Icons.Rounded.SystemUpdate,
                                            modifier = Modifier.fillMaxWidth(),
                                            testTag = "settings_update_now_button"
                                        )
                                    } else {
                                        ReuiButton(
                                            text = "Check for Updates",
                                            onClick = onCheckUpdates,
                                            leadingIcon = Icons.Rounded.SystemUpdate,
                                            isLoading = isCheckingUpdates,
                                            loadingText = "Checking…",
                                            modifier = Modifier.fillMaxWidth(),
                                            testTag = "settings_check_updates_button"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "detail_bottom_spacer") { Spacer(modifier = Modifier.height(24.dp)) }
            }
            }
        }
    )

    noUpiAppDialogUpi?.let { upiId ->
        AlertDialog(
            onDismissRequest = { noUpiAppDialogUpi = null },
            title = { Text("No UPI app installed") },
            text = {
                Text(
                    "No UPI payment app (Google Pay, PhonePe, Paytm, BHIM) was found on this device or emulator. On a real phone with a UPI app installed, Slide to Pay opens your app chooser automatically."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCopyUpiId(upiId)
                        noUpiAppDialogUpi = null
                    }
                ) {
                    Text("Copy UPI ID")
                }
            },
            dismissButton = {
                TextButton(onClick = { noUpiAppDialogUpi = null }) {
                    Text("Close")
                }
            }
        )
    }

    if (showClearCacheDialog) {
        AlertDialog(
            onDismissRequest = { showClearCacheDialog = false },
            title = { Text("Clear message cache?") },
            text = { Text("This deletes all locally cached emails. Active mailboxes can re-fetch unread mail when online.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearCacheDialog = false
                        onClearMessageCache()
                    }
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.onSurface)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCacheDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showWipeAllDialog) {
        AlertDialog(
            onDismissRequest = { showWipeAllDialog = false },
            title = { Text("Wipe all Maildrop data?") },
            text = { Text("This permanently deletes all disposable mailboxes, cached messages, saved Gmail aliases, and app preferences.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showWipeAllDialog = false
                        onWipeAllData()
                    }
                ) {
                    Text("Wipe Everything", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeAllDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StackNavRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
    iconContainer: Color = MaterialTheme.colorScheme.surfaceVariant,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CupertinoIconBadge(
            icon = icon,
            tint = iconTint,
            containerColor = iconContainer
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaildropThemeExtras.colors.mutedText
        )
        Spacer(modifier = Modifier.width(2.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaildropThemeExtras.colors.subtleText,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CupertinoIconBadge(
            icon = icon,
            tint = iconTint,
            containerColor = iconBg
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaildropThemeExtras.colors.mutedText
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CupertinoIconBadge(
            icon = icon,
            tint = iconTint,
            containerColor = iconBg
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaildropThemeExtras.colors.mutedText
            )
        }
    }
}
