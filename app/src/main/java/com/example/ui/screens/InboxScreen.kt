package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.EmailMessageEntity
import com.example.data.local.TempAccountEntity
import com.example.domain.AppUpdateInfo
import com.example.domain.TimeUtils
import com.example.ui.components.CupertinoCard
import com.example.ui.components.CupertinoSectionHeader
import com.example.ui.components.InsetDivider
import com.example.ui.components.LiveSyncPulseDot
import com.example.ui.components.ShimmerMessageSkeleton
import com.example.ui.components.rememberAppleSpacing
import com.example.ui.components.kokonut.SaveButton
import com.example.ui.components.kokonut.StackedEmptyState
import com.example.ui.components.reui.ReuiButton
import com.example.ui.theme.MaildropThemeExtras
import com.example.ui.theme.MonoAddressStyle
import com.example.ui.theme.MonoBadgeStyle
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(
    activeAccount: TempAccountEntity?,
    messages: List<EmailMessageEntity>,
    pollIntervalSeconds: Int,
    trackerShieldEnabled: Boolean,
    isCreatingAccount: Boolean,
    isRefreshing: Boolean,
    isOffline: Boolean,
    statusMessage: String?,
    onCreateAddress: () -> Unit,
    onRefresh: () -> Unit,
    onCopyAddress: (String) -> Unit,
    onCopyOtp: (String) -> Unit,
    onShowQr: (String) -> Unit,
    onToggleSave: (accountId: String, save: Boolean) -> Unit,
    onBurnInbox: (accountId: String) -> Unit,
    onOpenMessage: (String) -> Unit,
    onOpenSaved: () -> Unit,
    onDismissStatus: () -> Unit,
    availableUpdate: AppUpdateInfo? = null,
    onOpenUpdate: (AppUpdateInfo) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(activeAccount?.expiresAt) {
        while (activeAccount?.expiresAt != null) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val spacing = rememberAppleSpacing(maxWidth)
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = spacing.contentMaxWidth)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(horizontal = spacing.horizontalMargin, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(spacing.sectionGap)
            ) {
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Inbox",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LiveSyncPulseDot(
                                isOffline = isOffline,
                                isSyncing = isRefreshing || isCreatingAccount
                            )
                            Text(
                                text = when {
                                    activeAccount == null -> "No active address"
                                    isOffline -> "Offline cache active"
                                    isRefreshing -> "Checking for mail…"
                                    else -> "Auto-refresh every ${pollIntervalSeconds}s"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaildropThemeExtras.colors.mutedText
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (trackerShieldEnabled) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaildropThemeExtras.colors.shieldGreenContainer,
                                modifier = Modifier.padding(end = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Shield,
                                        contentDescription = "Tracker Shield active",
                                        tint = MaildropThemeExtras.colors.shieldGreen,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Protected",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaildropThemeExtras.colors.shieldGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = onRefresh,
                            enabled = activeAccount != null && !isRefreshing,
                            modifier = Modifier.testTag("refresh_inbox_button")
                        ) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "Refresh inbox",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item(key = "banners") {
                AnimatedVisibility(
                    visible = isOffline || !statusMessage.isNullOrBlank(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isOffline) MaildropThemeExtras.colors.amberContainer
                        else MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onDismissStatus() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = if (isOffline) MaildropThemeExtras.colors.amberWarning
                                else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = statusMessage ?: "Offline mode — showing cached messages",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (availableUpdate != null) {
                item(key = "update_banner") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenUpdate(availableUpdate) }
                            .testTag("inbox_update_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Update ready • ${availableUpdate.versionLabel}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Tap to open the latest Maildrop release.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "address_card") {
                if (activeAccount == null) {
                    StackedEmptyState(
                        icon = Icons.Rounded.Mail,
                        title = "Create your first temp mail",
                        description = "Generate a private disposable inbox in one tap to keep spam and trackers out of your real email.",
                        actionLabel = "Create Temp Mail",
                        isLoading = isCreatingAccount,
                        onAction = onCreateAddress,
                        testTag = "create_first_inbox_empty_state"
                    )
                } else {
                    ActiveAddressCard(
                        account = activeAccount,
                        countdown = TimeUtils.formatCountdown(activeAccount.expiresAt, nowMillis),
                        isCreatingNew = isCreatingAccount,
                        onCopy = { onCopyAddress(activeAccount.address) },
                        onShowQr = { onShowQr(activeAccount.address) },
                        onToggleSave = { save -> onToggleSave(activeAccount.id, save) },
                        onBurnInbox = { onBurnInbox(activeAccount.id) },
                        onNewAddress = onCreateAddress,
                        onOpenSaved = onOpenSaved
                    )
                }
            }

            if (activeAccount != null) {
                item(key = "messages_header") {
                    val unreadCount = messages.count { !it.isRead }
                    CupertinoSectionHeader(
                        title = if (messages.isEmpty()) "Messages" else "Messages (${messages.size})",
                        trailing = {
                            if (unreadCount > 0) {
                                Text(
                                    text = "$unreadCount unread",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    )
                }

                if (isRefreshing && messages.isEmpty()) {
                    item(key = "shimmer") {
                        CupertinoCard {
                            ShimmerMessageSkeleton()
                            InsetDivider(startPaddingDp = 70)
                            ShimmerMessageSkeleton()
                            InsetDivider(startPaddingDp = 70)
                            ShimmerMessageSkeleton()
                        }
                    }
                } else if (messages.isEmpty()) {
                    item(key = "empty_messages") {
                        StackedEmptyState(
                            icon = Icons.Rounded.Mail,
                            title = "Waiting for incoming mail",
                            description = "Sign up anywhere with ${activeAccount.address}. Messages refresh automatically and stay cached offline.",
                            actionLabel = "Copy address",
                            onAction = { onCopyAddress(activeAccount.address) },
                            testTag = "empty_messages_stacked_state"
                        )
                    }
                } else {
                    item(key = "messages_list") {
                        CupertinoCard {
                            messages.forEachIndexed { idx, msg ->
                                MessageRow(
                                    message = msg,
                                    nowMillis = nowMillis,
                                    onClick = { onOpenMessage(msg.id) },
                                    onCopyOtp = { otp -> onCopyOtp(otp) }
                                )
                                if (idx < messages.lastIndex) {
                                    InsetDivider(startPaddingDp = 68)
                                }
                            }
                        }
                    }
                }
            }

            item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun ActiveAddressCard(
    account: TempAccountEntity,
    countdown: String?,
    isCreatingNew: Boolean,
    onCopy: () -> Unit,
    onShowQr: () -> Unit,
    onToggleSave: (Boolean) -> Unit,
    onBurnInbox: () -> Unit,
    onNewAddress: () -> Unit,
    onOpenSaved: () -> Unit
) {
    CupertinoCard {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = account.label.ifBlank { "ACTIVE TEMPORARY INBOX" }.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (countdown != null) {
                    val isExpired = countdown == "Expired"
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isExpired) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = if (isExpired) MaterialTheme.colorScheme.error
                                else MaildropThemeExtras.colors.mutedText,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = countdown,
                                style = MonoBadgeStyle,
                                color = if (isExpired) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onCopy)
                    .testTag("active_address_display"),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(0.8.dp, MaildropThemeExtras.colors.hairline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = account.address,
                        style = MonoAddressStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        Icons.Rounded.ContentCopy,
                        contentDescription = "Copy email address",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onCopy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("copy_address_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_copy_address),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(0.7.dp, MaildropThemeExtras.colors.hairline)
                ) {
                    IconButton(
                        onClick = onShowQr,
                        modifier = Modifier.testTag("qr_code_button")
                    ) {
                        Icon(
                            Icons.Rounded.QrCode2,
                            contentDescription = "Show QR code",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            ReuiButton(
                text = stringResource(R.string.action_create_new_email),
                onClick = onNewAddress,
                leadingIcon = Icons.Rounded.Add,
                enabled = !isCreatingNew,
                isLoading = isCreatingNew,
                loadingText = stringResource(R.string.action_creating_new_email),
                modifier = Modifier.fillMaxWidth(),
                testTag = "new_address_button"
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Kokonut UI SaveButton to save temp mail for later access
            SaveButton(
                isSaved = account.isSaved,
                idleLabel = "Save temp mail for later",
                savedLabel = "Saved in your collection",
                onToggleSave = onToggleSave,
                modifier = Modifier.fillMaxWidth(),
                testTag = "save_active_mail_button"
            )

            Spacer(modifier = Modifier.height(8.dp))

            // One-click Burn / Destroy Inbox action
            FilledTonalButton(
                onClick = onBurnInbox,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaildropThemeExtras.colors.destructiveContainer,
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("burn_inbox_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteForever,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Burn / Destroy Inbox",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenSaved)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "View all created & saved temp mails in Saved",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaildropThemeExtras.colors.mutedText,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ZeroAccountCard(
    isCreating: Boolean,
    onCreate: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_inbox)
    } else null

    CupertinoCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_empty_inbox,
                    contentDescription = "Private disposable mail illustration",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (MaildropThemeExtras.colors.isDark) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.28f))
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Ready for private sign-ups",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Generate a live anonymous inbox in one tap to keep spam out of your personal mail.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaildropThemeExtras.colors.mutedText,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onCreate,
                enabled = !isCreating,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("create_first_inbox_button")
            ) {
                if (isCreating) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Creating inbox…")
                } else {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Create Disposable Address", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun EmptyMessagesCard(
    address: String,
    onCopy: () -> Unit
) {
    CupertinoCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Mail,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Waiting for incoming mail",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Sign up on any website using $address. Messages refresh automatically and cache offline.",
                style = MaterialTheme.typography.bodySmall,
                color = MaildropThemeExtras.colors.mutedText,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            FilledTonalButton(
                onClick = onCopy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Copy address", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun MessageRow(
    message: EmailMessageEntity,
    nowMillis: Long,
    onClick: () -> Unit,
    onCopyOtp: (String) -> Unit
) {
    val initial = message.senderName.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp)
            .testTag("message_row_${message.id}"),
        verticalAlignment = Alignment.Top
    ) {
        Box(modifier = Modifier.padding(top = 2.dp)) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (!message.isRead) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (!message.isRead) MaterialTheme.colorScheme.primary
                    else MaildropThemeExtras.colors.mutedText,
                    fontWeight = FontWeight.Bold
                )
            }
            if (!message.isRead) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = message.senderName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (!message.isRead) FontWeight.Bold else FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = TimeUtils.formatRelativeTime(message.receivedAt, nowMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (!message.isRead) MaterialTheme.colorScheme.primary
                    else MaildropThemeExtras.colors.subtleText
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = message.subject,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (!message.isRead) FontWeight.SemiBold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = message.intro.ifBlank { message.textBody },
                style = MaterialTheme.typography.bodySmall,
                color = MaildropThemeExtras.colors.mutedText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            val otp = message.extractedOtp
            if (!otp.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaildropThemeExtras.colors.shieldGreenContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onCopyOtp(otp) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Key,
                            contentDescription = null,
                            tint = MaildropThemeExtras.colors.shieldGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Code $otp",
                            style = MonoBadgeStyle.copy(fontWeight = FontWeight.Bold),
                            color = MaildropThemeExtras.colors.shieldGreen
                        )
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = "Copy OTP code",
                            tint = MaildropThemeExtras.colors.shieldGreen,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}
