package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.TempAccountEntity
import com.example.domain.TimeUtils
import com.example.ui.components.CupertinoCard
import com.example.ui.components.CupertinoSectionHeader
import com.example.ui.components.rememberAppleSpacing
import com.example.ui.components.kokonut.SaveButton
import com.example.ui.components.kokonut.StackedEmptyState
import com.example.ui.components.reui.ReuiButton
import com.example.ui.theme.MaildropThemeExtras
import com.example.ui.theme.MonoAddressStyle
import com.example.ui.theme.MonoBadgeStyle
import kotlinx.coroutines.delay

private enum class SavedFilter(val label: String) {
    ALL("All Created"),
    SAVED("Saved"),
    FOREVER("Keep Forever")
}

/**
 * Dedicated screen showing every temp email the user has created and bookmarked
 * for later access, powered by Kokonut UI's SaveButton and StackedEmptyState.
 */
@Composable
fun SavedMailsScreen(
    accounts: List<TempAccountEntity>,
    unreadCounts: Map<String, Int>,
    onCreateAddress: () -> Unit,
    onOpenAccount: (String) -> Unit,
    onToggleSave: (accountId: String, save: Boolean) -> Unit,
    onCopyAddress: (String) -> Unit,
    onShowQr: (String) -> Unit,
    onDeleteAccount: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(SavedFilter.ALL) }
    var pendingDelete by remember { mutableStateOf<TempAccountEntity?>(null) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val savedCount = remember(accounts) { accounts.count { it.isSaved } }
    val foreverCount = remember(accounts) { accounts.count { it.expiresAt == null } }

    val filteredAccounts = remember(accounts, selectedFilter) {
        when (selectedFilter) {
            SavedFilter.ALL -> accounts
            SavedFilter.SAVED -> accounts.filter { it.isSaved }
            SavedFilter.FOREVER -> accounts.filter { it.expiresAt == null }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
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
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    Text(
                        text = "Saved Mails",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${accounts.size} created • $savedCount saved for later",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaildropThemeExtras.colors.mutedText
                    )
                }
            }

            item(key = "summary_stats") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SavedStatCard(
                        value = accounts.size,
                        label = "Created",
                        modifier = Modifier.weight(1f)
                    )
                    SavedStatCard(
                        value = savedCount,
                        label = "Saved",
                        modifier = Modifier.weight(1f)
                    )
                    SavedStatCard(
                        value = foreverCount,
                        label = "Forever",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "filter_chips") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SavedFilter.entries.forEach { filter ->
                        val count = when (filter) {
                            SavedFilter.ALL -> accounts.size
                            SavedFilter.SAVED -> savedCount
                            SavedFilter.FOREVER -> foreverCount
                        }
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text("${filter.label} ($count)") },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("saved_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (filteredAccounts.isEmpty()) {
                item(key = "empty") {
                    StackedEmptyState(
                        icon = Icons.Rounded.Bookmark,
                        title = when (selectedFilter) {
                            SavedFilter.ALL -> "No temp mails created yet"
                            SavedFilter.SAVED -> "No saved addresses yet"
                            SavedFilter.FOREVER -> "No forever addresses yet"
                        },
                        description = when (selectedFilter) {
                            SavedFilter.ALL -> "Create your first disposable address and it will appear here so you can reopen it anytime."
                            SavedFilter.SAVED -> "Tap the Save button on any temp mail in your Inbox or Vault to bookmark it for later."
                            SavedFilter.FOREVER -> "Pick \"Keep Forever\" when creating a temp mail so it stays safe for future logins."
                        },
                        actionLabel = "Create Temp Mail",
                        onAction = onCreateAddress,
                        testTag = "saved_mails_empty_state"
                    )
                }
            } else {
                item(key = "create_new_email_cta") {
                    ReuiButton(
                        text = stringResource(R.string.action_create_new_email),
                        onClick = onCreateAddress,
                        leadingIcon = Icons.Rounded.Add,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "saved_create_new_email_button"
                    )
                }

                item(key = "list_header") {
                    CupertinoSectionHeader(
                        title = "${selectedFilter.label} (${filteredAccounts.size})"
                    )
                }

                filteredAccounts.forEach { account ->
                    item(key = "saved_acc_${account.id}") {
                        SavedMailDetailCard(
                            account = account,
                            unreadCount = unreadCounts[account.id] ?: 0,
                            countdown = TimeUtils.formatCountdown(account.expiresAt, nowMillis),
                            nowMillis = nowMillis,
                            onOpen = { onOpenAccount(account.id) },
                            onToggleSave = { save -> onToggleSave(account.id, save) },
                            onCopy = { onCopyAddress(account.address) },
                            onShowQr = { onShowQr(account.address) },
                            onDelete = { pendingDelete = account }
                        )
                    }
                }
            }

            item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    pendingDelete?.let { acc ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete this temp mail?") },
            text = { Text("${acc.address} and all its cached emails will be permanently removed.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                        onDeleteAccount(acc.id)
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SavedStatCard(
    value: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    CupertinoCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaildropThemeExtras.colors.mutedText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SavedMailDetailCard(
    account: TempAccountEntity,
    unreadCount: Int,
    countdown: String?,
    nowMillis: Long,
    onOpen: () -> Unit,
    onToggleSave: (Boolean) -> Unit,
    onCopy: () -> Unit,
    onShowQr: () -> Unit,
    onDelete: () -> Unit
) {
    val isForever = account.expiresAt == null

    CupertinoCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (account.isActive) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Active mailbox",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = account.label.ifBlank { if (account.isActive) "Active Inbox" else "Temporary Mail" }.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isForever) MaterialTheme.colorScheme.onBackground
                    else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isForever) Icons.Rounded.Lock else Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = if (isForever) MaterialTheme.colorScheme.background
                            else MaildropThemeExtras.colors.mutedText,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (isForever) "Forever" else (countdown ?: "Active"),
                            style = MonoBadgeStyle,
                            color = if (isForever) MaterialTheme.colorScheme.background
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(0.7.dp, MaildropThemeExtras.colors.hairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onCopy)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy address",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Created ${TimeUtils.formatRelativeTime(account.createdAt, nowMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaildropThemeExtras.colors.mutedText
                )
                if (unreadCount > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MarkEmailUnread,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "$unreadCount unread",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SaveButton(
                    isSaved = account.isSaved,
                    idleLabel = "Save",
                    savedLabel = "Saved",
                    onToggleSave = onToggleSave,
                    modifier = Modifier.weight(1f),
                    testTag = "saved_screen_save_toggle_${account.id}"
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    IconButton(onClick = onShowQr) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = "Show QR code",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaildropThemeExtras.colors.destructiveContainer
                ) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete temp mail",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
