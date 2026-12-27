package com.example.ui.components.island

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.EmailMessageEntity
import com.example.data.local.TempAccountEntity
import com.example.domain.AppUpdateInfo
import com.example.domain.TimeUtils
import com.example.ui.components.LiveSyncPulseDot
import com.example.ui.theme.MaildropThemeExtras
import com.example.ui.theme.MonoAddressStyle
import com.example.ui.theme.MonoBadgeStyle
import kotlinx.coroutines.delay

enum class IslandPresentation {
    IDLE,
    COMPACT,
    SPLIT,
    EXPANDED
}

data class IslandAlertEvent(
    val id: Long,
    val title: String,
    val subtitle: String,
    val otpCode: String? = null,
    val isWarning: Boolean = false
)

private val IslandObsidian = Color(0xFF0A0A0D)
private val IslandInk = Color(0xFFF5F5F7)
private val IslandMutedInk = Color(0xFFA1A1AA)
private val IslandSurfaceChip = Color(0xFF1C1C22)
private val IslandKeyline = Color(0x2EFFFFFF)

/**
 * Native Jetpack Compose adaptation of islandcn's Dynamic Island engine (`islandcn.dev/playground`):
 * spring-driven Idle / Compact / Split-bubble / Expanded states synced to Maildrop's live inbox,
 * incoming OTP alerts, background sync, and update status.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DynamicIslandOverlay(
    activeAccount: TempAccountEntity?,
    latestMessage: EmailMessageEntity?,
    unreadCount: Int,
    isCreatingAccount: Boolean,
    isRefreshing: Boolean,
    isOffline: Boolean,
    availableUpdate: AppUpdateInfo?,
    alertEvent: IslandAlertEvent?,
    onDismissAlert: () -> Unit,
    onCreateAddress: () -> Unit,
    onCopyAddress: (String) -> Unit,
    onCopyOtp: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenUpdate: (AppUpdateInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var userExpanded by remember { mutableStateOf(false) }
    var isSwelled by remember { mutableStateOf(false) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(activeAccount?.expiresAt) {
        while (activeAccount?.expiresAt != null) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    // Auto-clear transient alerts so the island fluidly collapses back to Compact/Idle
    LaunchedEffect(alertEvent?.id) {
        if (alertEvent != null) {
            delay(4200L)
            onDismissAlert()
        }
    }

    LaunchedEffect(isSwelled) {
        if (isSwelled) {
            delay(260L)
            isSwelled = false
        }
    }

    if (userExpanded) {
        BackHandler { userExpanded = false }
    }

    val latestOtp = remember(alertEvent, latestMessage) {
        alertEvent?.otpCode ?: latestMessage?.extractedOtp
    }

    val hasSplitActivity = remember(activeAccount, unreadCount, isRefreshing, availableUpdate) {
        activeAccount != null && (unreadCount > 0 || isRefreshing || availableUpdate != null)
    }

    val presentation = when {
        userExpanded -> IslandPresentation.EXPANDED
        alertEvent != null || isCreatingAccount -> IslandPresentation.COMPACT
        hasSplitActivity -> IslandPresentation.SPLIT
        activeAccount != null -> IslandPresentation.COMPACT
        else -> IslandPresentation.IDLE
    }

    val isDark = MaildropThemeExtras.colors.isDark
    val pillBorderColor = if (isDark) IslandKeyline else Color.Black.copy(alpha = 0.14f)

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val availableWidth = maxWidth
        val expandedWidth = (availableWidth - 24.dp).coerceIn(280.dp, 420.dp)
        val hasAlertBody = alertEvent != null || latestOtp != null || availableUpdate != null
        val expandedHeight = when {
            activeAccount == null && availableUpdate == null -> 166.dp
            hasAlertBody -> 228.dp
            else -> 188.dp
        }

        val targetPillWidth = when (presentation) {
            IslandPresentation.IDLE -> 132.dp
            IslandPresentation.COMPACT -> if (alertEvent != null || isCreatingAccount) 248.dp else 214.dp
            IslandPresentation.SPLIT -> 188.dp
            IslandPresentation.EXPANDED -> expandedWidth
        }

        val targetPillHeight = when (presentation) {
            IslandPresentation.IDLE -> 34.dp
            IslandPresentation.COMPACT, IslandPresentation.SPLIT -> 36.dp
            IslandPresentation.EXPANDED -> expandedHeight
        }

        val targetCorner = when (presentation) {
            IslandPresentation.EXPANDED -> 30.dp
            else -> 50.dp
        }

        val animWidth by animateDpAsState(
            targetValue = targetPillWidth,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
            label = "island_width"
        )
        val animHeight by animateDpAsState(
            targetValue = targetPillHeight,
            animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow),
            label = "island_height"
        )
        val animCorner by animateDpAsState(
            targetValue = targetCorner,
            animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow),
            label = "island_corner"
        )

        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val pressScale by animateFloatAsState(
            targetValue = when {
                isSwelled -> 1.045f
                isPressed && presentation != IslandPresentation.EXPANDED -> 0.965f
                else -> 1f
            },
            animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
            label = "island_press_scale"
        )

        // Translucent dismiss scrim when Expanded
        AnimatedVisibility(
            visible = userExpanded,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(140))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.34f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        userExpanded = false
                    }
            )
        }

        // Top-centered Island cluster inside status bar safe area
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Minimum 48.dp touch target wrapping the visual capsule
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            userExpanded = !userExpanded
                        },
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            isSwelled = true
                            userExpanded = true
                        }
                    )
                    .testTag("dynamic_island_pill")
            ) {
                Surface(
                    shape = RoundedCornerShape(animCorner),
                    color = IslandObsidian,
                    contentColor = IslandInk,
                    border = BorderStroke(0.9.dp, pillBorderColor),
                    shadowElevation = if (userExpanded) 16.dp else 6.dp,
                    modifier = Modifier
                        .width(animWidth)
                        .height(animHeight)
                ) {
                    AnimatedContent(
                        targetState = presentation,
                        transitionSpec = {
                            (fadeIn(tween(180, delayMillis = 40)) + scaleIn(
                                initialScale = 0.94f,
                                animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium)
                            )).togetherWith(fadeOut(tween(110)))
                        },
                        label = "island_content"
                    ) { state ->
                        when (state) {
                            IslandPresentation.IDLE -> IdleIslandContent(isOffline = isOffline)

                            IslandPresentation.COMPACT, IslandPresentation.SPLIT -> CompactIslandContent(
                                activeAccount = activeAccount,
                                alertEvent = alertEvent,
                                isCreatingAccount = isCreatingAccount,
                                isRefreshing = isRefreshing,
                                isOffline = isOffline,
                                countdown = activeAccount?.let { TimeUtils.formatCountdown(it.expiresAt, nowMillis) }
                            )

                            IslandPresentation.EXPANDED -> ExpandedIslandContent(
                                activeAccount = activeAccount,
                                latestMessage = latestMessage,
                                latestOtp = latestOtp,
                                unreadCount = unreadCount,
                                countdown = activeAccount?.let { TimeUtils.formatCountdown(it.expiresAt, nowMillis) },
                                isCreatingAccount = isCreatingAccount,
                                isRefreshing = isRefreshing,
                                isOffline = isOffline,
                                availableUpdate = availableUpdate,
                                onCollapse = { userExpanded = false },
                                onCreateAddress = {
                                    userExpanded = false
                                    onCreateAddress()
                                },
                                onCopyAddress = { addr ->
                                    onCopyAddress(addr)
                                },
                                onCopyOtp = { otp ->
                                    onCopyOtp(otp)
                                },
                                onRefresh = onRefresh,
                                onOpenUpdate = { upd ->
                                    userExpanded = false
                                    onOpenUpdate(upd)
                                }
                            )
                        }
                    }
                }
            }

            // Split secondary bubble (detaches on the right when secondary live activity exists)
            AnimatedVisibility(
                visible = presentation == IslandPresentation.SPLIT,
                enter = scaleIn(
                    initialScale = 0.35f,
                    animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(160)),
                exit = scaleOut(
                    targetScale = 0.35f,
                    animationSpec = tween(140)
                ) + fadeOut(tween(110))
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            userExpanded = true
                        }
                        .testTag("dynamic_island_split_bubble")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = IslandObsidian,
                        border = BorderStroke(0.9.dp, pillBorderColor),
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when {
                                isRefreshing -> CircularProgressIndicator(
                                    color = MaildropThemeExtras.colors.shieldGreen,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                availableUpdate != null -> Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = "App update available",
                                    tint = MaildropThemeExtras.colors.shieldGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                unreadCount > 0 -> Text(
                                    text = if (unreadCount > 9) "9+" else unreadCount.toString(),
                                    style = MonoBadgeStyle.copy(fontWeight = FontWeight.Bold),
                                    color = MaildropThemeExtras.colors.shieldGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IdleIslandContent(isOffline: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LiveSyncPulseDot(isOffline = isOffline, isSyncing = false)
            Text(
                text = "Maildrop",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = IslandInk,
                maxLines = 1
            )
        }
        Icon(
            imageVector = Icons.Rounded.Shield,
            contentDescription = null,
            tint = MaildropThemeExtras.colors.shieldGreen,
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun CompactIslandContent(
    activeAccount: TempAccountEntity?,
    alertEvent: IslandAlertEvent?,
    isCreatingAccount: Boolean,
    isRefreshing: Boolean,
    isOffline: Boolean,
    countdown: String?
) {
    val shieldGreen = MaildropThemeExtras.colors.shieldGreen
    val amber = MaildropThemeExtras.colors.amberWarning

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.weight(1f)
        ) {
            when {
                isCreatingAccount -> CircularProgressIndicator(
                    color = IslandInk,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(14.dp)
                )
                alertEvent != null -> Icon(
                    imageVector = if (alertEvent.otpCode != null) Icons.Rounded.Key
                    else if (alertEvent.isWarning) Icons.Rounded.WarningAmber
                    else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = if (alertEvent.isWarning) amber else shieldGreen,
                    modifier = Modifier.size(15.dp)
                )
                else -> LiveSyncPulseDot(isOffline = isOffline, isSyncing = isRefreshing)
            }

            Text(
                text = when {
                    isCreatingAccount -> "Creating inbox…"
                    alertEvent != null -> alertEvent.title
                    activeAccount != null -> activeAccount.address.substringBefore('@')
                    else -> "Maildrop"
                },
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = IslandInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        val trailingText = when {
            alertEvent?.otpCode != null -> alertEvent.otpCode
            isCreatingAccount -> null
            countdown != null -> countdown
            activeAccount != null -> "Active"
            else -> null
        }

        if (trailingText != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = trailingText,
                style = MonoBadgeStyle.copy(fontWeight = FontWeight.Bold),
                color = if (alertEvent?.otpCode != null) shieldGreen else IslandMutedInk,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ExpandedIslandContent(
    activeAccount: TempAccountEntity?,
    latestMessage: EmailMessageEntity?,
    latestOtp: String?,
    unreadCount: Int,
    countdown: String?,
    isCreatingAccount: Boolean,
    isRefreshing: Boolean,
    isOffline: Boolean,
    availableUpdate: AppUpdateInfo?,
    onCollapse: () -> Unit,
    onCreateAddress: () -> Unit,
    onCopyAddress: (String) -> Unit,
    onCopyOtp: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenUpdate: (AppUpdateInfo) -> Unit
) {
    val shieldGreen = MaildropThemeExtras.colors.shieldGreen
    val shieldContainer = MaildropThemeExtras.colors.shieldGreenContainer

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = IslandSurfaceChip,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (unreadCount > 0) Icons.Rounded.MarkEmailUnread else Icons.Rounded.Mail,
                            contentDescription = null,
                            tint = if (unreadCount > 0) shieldGreen else IslandInk,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeAccount?.address ?: "No active temp mail",
                        style = if (activeAccount != null) MonoAddressStyle else MaterialTheme.typography.titleSmall,
                        color = IslandInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LiveSyncPulseDot(isOffline = isOffline, isSyncing = isRefreshing)
                        Text(
                            text = when {
                                activeAccount == null -> "Tap New Email to start"
                                unreadCount > 0 -> "$unreadCount unread • ${countdown ?: "Forever"}"
                                else -> countdown ?: "Keep Forever"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = IslandMutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            IconButton(
                onClick = onCollapse,
                modifier = Modifier.testTag("dynamic_island_collapse_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Collapse Dynamic Island",
                    tint = IslandMutedInk,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Context banner: OTP quick-copy OR Update Ready OR latest email preview
        when {
            latestOtp != null -> {
                Surface(
                    onClick = { onCopyOtp(latestOtp) },
                    shape = RoundedCornerShape(14.dp),
                    color = shieldContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = shieldGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Code $latestOtp",
                                style = MonoBadgeStyle.copy(fontWeight = FontWeight.Bold),
                                color = shieldGreen
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy code",
                                tint = shieldGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Copy",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = shieldGreen
                            )
                        }
                    }
                }
            }

            availableUpdate != null -> {
                Surface(
                    onClick = { onOpenUpdate(availableUpdate) },
                    shape = RoundedCornerShape(14.dp),
                    color = IslandSurfaceChip,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = shieldGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Update available (${availableUpdate.versionLabel})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = IslandInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Get",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = shieldGreen
                        )
                    }
                }
            }

            latestMessage != null -> {
                Text(
                    text = "${latestMessage.senderName}: ${latestMessage.subject}",
                    style = MaterialTheme.typography.bodySmall,
                    color = IslandMutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
            }
        }

        // Action row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (activeAccount != null) {
                IslandActionPill(
                    icon = Icons.Rounded.ContentCopy,
                    label = "Copy",
                    containerColor = IslandInk,
                    contentColor = IslandObsidian,
                    onClick = { onCopyAddress(activeAccount.address) },
                    modifier = Modifier.weight(1f),
                    testTag = "island_copy_button"
                )
                IslandActionPill(
                    icon = Icons.Rounded.Refresh,
                    label = if (isRefreshing) "Sync…" else "Sync",
                    containerColor = IslandSurfaceChip,
                    contentColor = IslandInk,
                    enabled = !isRefreshing,
                    onClick = onRefresh,
                    modifier = Modifier.weight(0.95f),
                    testTag = "island_refresh_button"
                )
            }

            IslandActionPill(
                icon = Icons.Rounded.Add,
                label = if (isCreatingAccount) "Wait…" else "New Email",
                containerColor = if (activeAccount == null) IslandInk else IslandSurfaceChip,
                contentColor = if (activeAccount == null) IslandObsidian else IslandInk,
                enabled = !isCreatingAccount,
                onClick = onCreateAddress,
                modifier = Modifier.weight(1.1f),
                testTag = "island_new_email_button"
            )
        }
    }
}

@Composable
private fun IslandActionPill(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String? = null
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier
            .heightIn(min = 48.dp)
            .let { base -> if (testTag != null) base.testTag(testTag) else base }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
