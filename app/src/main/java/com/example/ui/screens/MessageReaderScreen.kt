package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HideImage
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.local.EmailMessageEntity
import com.example.domain.HtmlSanitizer
import com.example.domain.TimeUtils
import com.example.ui.components.CupertinoCard
import com.example.ui.components.CupertinoSegmentedControl
import com.example.ui.theme.MaildropThemeExtras
import com.example.ui.theme.MonoBadgeStyle

private enum class ReaderMode { HTML, TEXT }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageReaderScreen(
    message: EmailMessageEntity?,
    trackerShieldEnabled: Boolean,
    onBack: () -> Unit,
    onCopyOtp: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    BackHandler { onBack() }

    val hasHtml = !message?.htmlBody.isNullOrBlank()
    var mode by remember(hasHtml) { mutableStateOf(if (hasHtml) ReaderMode.HTML else ReaderMode.TEXT) }
    var confirmDelete by remember { mutableStateOf(false) }
    // Remote tracking images are ALWAYS blocked by default until the user toggles Load Images
    var loadRemoteImages by remember(message?.id) { mutableStateOf(false) }

    val isDark = MaildropThemeExtras.colors.isDark
    val blockImages = !loadRemoteImages
    val sanitized = remember(message?.htmlBody, blockImages, isDark) {
        if (!message?.htmlBody.isNullOrBlank()) {
            HtmlSanitizer.sanitize(
                rawHtml = message!!.htmlBody,
                blockRemoteImages = blockImages,
                isDarkMode = isDark
            )
        } else null
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = message?.senderName ?: "Message",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("reader_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to inbox"
                        )
                    }
                },
                actions = {
                    if (message != null) {
                        IconButton(
                            onClick = { confirmDelete = true },
                            modifier = Modifier.testTag("reader_delete_button")
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete message",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        if (message == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .widthIn(max = 680.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Subject & Sender Metadata Card
            CupertinoCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = message.subject,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = message.senderName.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = message.senderName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = message.senderAddress,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaildropThemeExtras.colors.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = TimeUtils.formatFullTimestamp(message.receivedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaildropThemeExtras.colors.subtleText
                    )
                }
            }

            // Clean OTP Banner Card
            val otp = message.extractedOtp
            if (!otp.isNullOrBlank()) {
                CupertinoCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Rounded.Key,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "VERIFICATION CODE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaildropThemeExtras.colors.mutedText
                                )
                                Text(
                                    text = otp,
                                    style = MonoBadgeStyle.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = MaterialTheme.typography.titleLarge.fontSize
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Button(
                            onClick = { onCopyOtp(otp) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("otp_copy_button")
                        ) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Tracker Shield & Default-Blocked Remote Images Bar
            if (hasHtml || trackerShieldEnabled) {
                val blocked = sanitized?.blockedItemsCount ?: message.trackersBlockedCount
                val hasRemoteImages = (sanitized?.remoteImagesCount ?: 0) > 0
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaildropThemeExtras.colors.shieldGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = when {
                                loadRemoteImages -> "Remote images loaded • scripts still blocked"
                                blocked > 0 -> "Blocked $blocked remote item${if (blocked == 1) "" else "s"} & scripts"
                                else -> "Scripts disabled • remote images blocked"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaildropThemeExtras.colors.mutedText,
                            modifier = Modifier.weight(1f)
                        )
                        if (hasHtml && (hasRemoteImages || loadRemoteImages)) {
                            TextButton(
                                onClick = { loadRemoteImages = !loadRemoteImages },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("toggle_load_images_button")
                            ) {
                                Icon(
                                    imageVector = if (loadRemoteImages) Icons.Rounded.HideImage
                                    else Icons.Rounded.Image,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (loadRemoteImages) "Block Images" else "Load Images",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            // HTML / Plain Text Segmented Toggle
            if (hasHtml) {
                CupertinoSegmentedControl(
                    options = listOf(
                        ReaderMode.HTML to "Rich HTML",
                        ReaderMode.TEXT to "Plain Text"
                    ),
                    selected = mode,
                    onSelect = { mode = it }
                )
            }

            // Email Body Card
            CupertinoCard {
                if (mode == ReaderMode.HTML && sanitized != null) {
                    SandboxedHtmlView(
                        html = sanitized.htmlDocument,
                        blockNetwork = blockImages,
                        backgroundColorArgb = MaterialTheme.colorScheme.surface.toArgb()
                    )
                } else {
                    SelectionContainer {
                        Text(
                            text = message.textBody.ifBlank { message.intro.ifBlank { "No message body." } },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }

    if (confirmDelete && message != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete message?") },
            text = { Text("This removes the email from your device cache and Mail.tm mailbox.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete(message.id)
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SandboxedHtmlView(
    html: String,
    blockNetwork: Boolean,
    backgroundColorArgb: Int
) {
    AndroidView(
        modifier = Modifier
            .fillMaxWidth()
            .padding(2.dp),
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(backgroundColorArgb)
                settings.apply {
                    javaScriptEnabled = false
                    allowFileAccess = false
                    allowContentAccess = false
                    @Suppress("DEPRECATION")
                    allowFileAccessFromFileURLs = false
                    @Suppress("DEPRECATION")
                    allowUniversalAccessFromFileURLs = false
                    domStorageEnabled = false
                    databaseEnabled = false
                    setGeolocationEnabled(false)
                    setSupportMultipleWindows(false)
                    @Suppress("DEPRECATION")
                    saveFormData = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    blockNetworkLoads = blockNetwork
                    loadWithOverviewMode = true
                    useWideViewPort = false
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        // Block silent redirects inside untrusted sign-up emails
                        return true
                    }

                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        val scheme = request?.url?.scheme?.lowercase()
                        if (blockNetwork || (scheme != "https" && scheme != "data")) {
                            return WebResourceResponse("text/plain", "utf-8", null)
                        }
                        return super.shouldInterceptRequest(view, request)
                    }
                }
                isVerticalScrollBarEnabled = false
            }
        },
        update = { webView ->
            webView.setBackgroundColor(backgroundColorArgb)
            webView.settings.blockNetworkLoads = blockNetwork
            webView.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean = true

                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    val scheme = request?.url?.scheme?.lowercase()
                    if (blockNetwork || (scheme != "https" && scheme != "data")) {
                        return WebResourceResponse("text/plain", "utf-8", null)
                    }
                    return super.shouldInterceptRequest(view, request)
                }
            }
            webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        }
    )
}
