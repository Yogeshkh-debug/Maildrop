package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.GmailAliasEntity
import com.example.domain.GmailAliasGenerator
import com.example.ui.components.CupertinoCard
import com.example.ui.components.CupertinoSectionHeader
import com.example.ui.components.CupertinoSegmentedControl
import com.example.ui.components.InsetDivider
import com.example.ui.components.kokonut.SlideToConfirm
import com.example.ui.components.rememberAppleSpacing
import com.example.ui.theme.MaildropThemeExtras
import com.example.ui.theme.MonoAddressStyle
import com.example.ui.theme.MonoBadgeStyle

private enum class AliasMode { PLUS, DOT }
private enum class AliasWizardStep { ENTER_EMAIL, CONFIGURE_ALIAS }

@Composable
fun AliasesScreen(
    savedBaseGmail: String,
    savedAliases: List<GmailAliasEntity>,
    onBaseGmailChanged: (String) -> Unit,
    onSaveAlias: (base: String, alias: String, type: String, tag: String, notes: String) -> Unit,
    onToggleFavorite: (GmailAliasEntity) -> Unit,
    onDeleteAlias: (Long) -> Unit,
    onCopy: (String) -> Unit,
    onShowQr: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    var baseInput by remember { mutableStateOf(savedBaseGmail) }
    var aliasStep by remember {
        mutableStateOf(
            if (GmailAliasGenerator.isValidGmail(savedBaseGmail)) {
                AliasWizardStep.CONFIGURE_ALIAS
            } else {
                AliasWizardStep.ENTER_EMAIL
            }
        )
    }

    LaunchedEffect(savedBaseGmail) {
        if (baseInput.isBlank() && savedBaseGmail.isNotBlank()) {
            baseInput = savedBaseGmail
            if (GmailAliasGenerator.isValidGmail(savedBaseGmail)) {
                aliasStep = AliasWizardStep.CONFIGURE_ALIAS
            }
        }
    }

    var mode by remember { mutableStateOf(AliasMode.PLUS) }
    var tagInput by remember { mutableStateOf("shopping") }
    var notesInput by remember { mutableStateOf("") }
    var dotSeed by remember { mutableIntStateOf(1) }
    var selectedDotOverride by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var aliasConfirmed by remember { mutableStateOf(false) }

    val isValidGmail = remember(baseInput) { GmailAliasGenerator.isValidGmail(baseInput) }

    LaunchedEffect(baseInput, mode, tagInput, dotSeed, selectedDotOverride) {
        aliasConfirmed = false
    }

    val generatedAlias = remember(baseInput, mode, tagInput, dotSeed, selectedDotOverride, isValidGmail) {
        if (!isValidGmail) ""
        else when (mode) {
            AliasMode.PLUS -> GmailAliasGenerator.generatePlusAlias(baseInput, tagInput)
            AliasMode.DOT -> selectedDotOverride ?: GmailAliasGenerator.generateDotAlias(baseInput, dotSeed)
        }
    }

    val batchDots = remember(baseInput, isValidGmail, dotSeed) {
        if (isValidGmail) GmailAliasGenerator.generateBatchDotAliases(baseInput, 4)
        else emptyList()
    }

    val filteredSaved = remember(savedAliases, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) savedAliases
        else savedAliases.filter {
            it.aliasAddress.lowercase().contains(q) ||
                it.siteTag.lowercase().contains(q) ||
                it.notes.lowercase().contains(q)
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
                        text = "Gmail Aliases",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Generate unique @gmail.com variations on-device",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaildropThemeExtras.colors.mutedText
                    )
                }
            }

            // Honest platform note
            item(key = "notice") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = "Google prohibits apps from auto-creating brand-new @gmail.com accounts. Use your own Gmail here for instant +tag and dot aliases, or use the Inbox tab for live disposable mail.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Two-step Generator Card: 1) Enter Gmail + Continue -> 2) Choose +Tag or Dot + Slide to Confirm
            item(key = "generator") {
                CupertinoCard {
                    AnimatedContent(
                        targetState = aliasStep,
                        transitionSpec = {
                            val forward = targetState.ordinal >= initialState.ordinal
                            (slideInHorizontally(
                                initialOffsetX = { if (forward) it / 4 else -it / 4 },
                                animationSpec = spring(stiffness = Spring.StiffnessMedium)
                            ) + fadeIn(tween(160)))
                                .togetherWith(
                                    slideOutHorizontally(
                                        targetOffsetX = { if (forward) -it / 5 else it / 5 },
                                        animationSpec = tween(120)
                                    ) + fadeOut(tween(120))
                                )
                        },
                        label = "alias_wizard_step"
                    ) { currentStep ->
                        when (currentStep) {
                            AliasWizardStep.ENTER_EMAIL -> {
                                Column(
                                    modifier = Modifier.padding(spacing.cardPadding),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        text = "STEP 1 OF 2 • YOUR GMAIL",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaildropThemeExtras.colors.mutedText
                                    )
                                    OutlinedTextField(
                                        value = baseInput,
                                        onValueChange = { next ->
                                            baseInput = next
                                            selectedDotOverride = null
                                            if (GmailAliasGenerator.isValidGmail(next)) {
                                                onBaseGmailChanged(next)
                                            }
                                        },
                                        label = { Text("Your Gmail address") },
                                        placeholder = { Text("you@gmail.com") },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.AlternateEmail, contentDescription = null)
                                        },
                                        singleLine = true,
                                        isError = baseInput.isNotBlank() && !isValidGmail,
                                        supportingText = {
                                            Text(
                                                text = if (baseInput.isNotBlank() && !isValidGmail) {
                                                    "Enter a valid @gmail.com or @googlemail.com address"
                                                } else {
                                                    "Tap Continue to add a +tag or dot alias"
                                                }
                                            )
                                        },
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Email,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                if (isValidGmail) {
                                                    onBaseGmailChanged(baseInput)
                                                    keyboardController?.hide()
                                                    aliasStep = AliasWizardStep.CONFIGURE_ALIAS
                                                }
                                            }
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                            unfocusedBorderColor = MaildropThemeExtras.colors.hairline
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("base_gmail_input")
                                    )

                                    Button(
                                        onClick = {
                                            onBaseGmailChanged(baseInput)
                                            keyboardController?.hide()
                                            aliasStep = AliasWizardStep.CONFIGURE_ALIAS
                                        },
                                        enabled = isValidGmail,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.onBackground,
                                            contentColor = MaterialTheme.colorScheme.background
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("alias_continue_button")
                                    ) {
                                        Text(
                                            text = "Continue",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            AliasWizardStep.CONFIGURE_ALIAS -> {
                                val normalizedEmail = remember(baseInput) {
                                    GmailAliasGenerator.normalizeBaseGmail(baseInput)
                                }
                                Column(
                                    modifier = Modifier.padding(spacing.cardPadding),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Base Gmail summary header with Edit button
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        border = BorderStroke(0.7.dp, MaildropThemeExtras.colors.hairline),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "STEP 2 OF 2 • BASE GMAIL",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaildropThemeExtras.colors.mutedText
                                                )
                                                Text(
                                                    text = normalizedEmail,
                                                    style = MonoBadgeStyle,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            TextButton(
                                                onClick = { aliasStep = AliasWizardStep.ENTER_EMAIL },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("alias_edit_email_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Edit")
                                            }
                                        }
                                    }

                                    CupertinoSegmentedControl(
                                        options = listOf(
                                            AliasMode.PLUS to "+Tag Alias",
                                            AliasMode.DOT to "Dot Variant"
                                        ),
                                        selected = mode,
                                        onSelect = {
                                            mode = it
                                            selectedDotOverride = null
                                        }
                                    )

                                    if (mode == AliasMode.PLUS) {
                                        OutlinedTextField(
                                            value = tagInput,
                                            onValueChange = { tagInput = it },
                                            label = { Text("Website or +tag name") },
                                            placeholder = { Text("e.g. newsletter, store") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                            keyboardActions = KeyboardActions(
                                                onDone = { keyboardController?.hide() }
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("alias_tag_input")
                                        )

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            GmailAliasGenerator.smartPresets.forEach { preset ->
                                                FilterChip(
                                                    selected = tagInput.equals(preset, ignoreCase = true),
                                                    onClick = { tagInput = preset },
                                                    label = { Text("+$preset") },
                                                    shape = RoundedCornerShape(50)
                                                )
                                            }
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Gmail ignores dots in usernames.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaildropThemeExtras.colors.mutedText,
                                                modifier = Modifier.weight(1f)
                                            )
                                            FilledTonalButton(
                                                onClick = {
                                                    selectedDotOverride = null
                                                    dotSeed++
                                                },
                                                enabled = isValidGmail,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("alias_dot_shuffle_button")
                                            ) {
                                                Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Shuffle")
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = notesInput,
                                        onValueChange = { notesInput = it },
                                        label = { Text("Optional note (where you used it)") },
                                        placeholder = { Text("e.g. Free newsletter signup") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(
                                            onDone = { keyboardController?.hide() }
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    if (generatedAlias.isNotBlank()) {
                                        // Live Preview Box
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                                            border = BorderStroke(0.8.dp, MaildropThemeExtras.colors.hairline),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp)) {
                                                Text(
                                                    text = if (mode == AliasMode.PLUS) "GENERATED +TAG ALIAS" else "GENERATED DOT VARIANT",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = generatedAlias,
                                                    style = MonoAddressStyle,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }

                                        val cleanTagForLabel = tagInput.trim()
                                            .lowercase()
                                            .replace(Regex("""[^a-z0-9._-]"""), "")
                                            .trim('.', '-', '_')
                                        val slideLabel = if (mode == AliasMode.PLUS) {
                                            if (cleanTagForLabel.isNotBlank()) {
                                                "Slide to add +$cleanTagForLabel alias"
                                            } else {
                                                "Slide to add +tag alias"
                                            }
                                        } else {
                                            "Slide to add dot alias"
                                        }
                                        val confirmedLabel = if (mode == AliasMode.PLUS) {
                                            "+Tag alias added & copied"
                                        } else {
                                            "Dot alias added & copied"
                                        }

                                        // Always-visible SlideToConfirm for adding the Plus or Dot alias
                                        SlideToConfirm(
                                            text = slideLabel,
                                            confirmedText = confirmedLabel,
                                            isConfirmed = aliasConfirmed,
                                            resetKey = "$generatedAlias-$notesInput-$mode",
                                            onConfirm = {
                                                keyboardController?.hide()
                                                aliasConfirmed = true
                                                onCopy(generatedAlias)
                                                onSaveAlias(
                                                    baseInput,
                                                    generatedAlias,
                                                    mode.name,
                                                    if (mode == AliasMode.PLUS) cleanTagForLabel.ifBlank { "custom" } else "dot-variant",
                                                    notesInput
                                                )
                                            },
                                            testTag = "alias_slide_to_confirm"
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            FilledTonalButton(
                                                onClick = { onCopy(generatedAlias) },
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("alias_copy_button")
                                            ) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(17.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Copy Alias", maxLines = 1)
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant
                                            ) {
                                                IconButton(onClick = { onShowQr(generatedAlias) }) {
                                                    Icon(Icons.Rounded.QrCode2, contentDescription = "Show alias QR code")
                                                }
                                            }
                                        }
                                    }

                                    // Quick dot batch picks — tap to select & preview, or copy
                                    if (mode == AliasMode.DOT && batchDots.size > 1) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "Tap a dot variation to select it",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaildropThemeExtras.colors.mutedText
                                            )
                                            batchDots.forEach { variant ->
                                                val isPicked = generatedAlias == variant
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (isPicked) {
                                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                                    },
                                                    border = if (isPicked) {
                                                        BorderStroke(0.9.dp, MaterialTheme.colorScheme.primary)
                                                    } else null,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            selectedDotOverride = variant
                                                            onCopy(variant)
                                                        }
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = variant,
                                                            style = MonoBadgeStyle,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.weight(1f),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Icon(
                                                            imageVector = if (isPicked) Icons.Rounded.CheckCircle else Icons.Rounded.ContentCopy,
                                                            contentDescription = if (isPicked) "Selected dot variant" else "Select and copy dot variant",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Saved Aliases Log
            item(key = "saved_header") {
                CupertinoSectionHeader(
                    title = "Saved Aliases (${savedAliases.size})"
                )
            }

            if (savedAliases.isNotEmpty()) {
                item(key = "search_aliases") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search saved aliases or sites…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item(key = "saved_list") {
                if (filteredSaved.isEmpty()) {
                    CupertinoCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AlternateEmail,
                                contentDescription = null,
                                tint = MaildropThemeExtras.colors.subtleText,
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = if (savedAliases.isEmpty()) "No Saved Aliases" else "No Matches Found",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (savedAliases.isEmpty()) {
                                    "Slide to add above to track where you used each Gmail alias."
                                } else {
                                    "Nothing matched \"$searchQuery\". Try another tag or clear search."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaildropThemeExtras.colors.mutedText,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            if (searchQuery.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                FilledTonalButton(
                                    onClick = { searchQuery = "" },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Clear search")
                                }
                            }
                        }
                    }
                } else {
                    CupertinoCard {
                        filteredSaved.forEachIndexed { idx, alias ->
                            SavedAliasRow(
                                alias = alias,
                                onCopy = { onCopy(alias.aliasAddress) },
                                onToggleFavorite = { onToggleFavorite(alias) },
                                onShowQr = { onShowQr(alias.aliasAddress) },
                                onDelete = { onDeleteAlias(alias.id) }
                            )
                            if (idx < filteredSaved.lastIndex) {
                                InsetDivider(startPaddingDp = 16)
                            }
                        }
                    }
                }
            }

            item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SavedAliasRow(
    alias: GmailAliasEntity,
    onCopy: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShowQr: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCopy)
            .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = alias.aliasAddress,
                    style = MonoAddressStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (alias.aliasType == "PLUS") {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaildropThemeExtras.colors.shieldGreenContainer
                        }
                    ) {
                        Text(
                            text = if (alias.aliasType == "PLUS") "+${alias.siteTag}" else "DOT",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (alias.aliasType == "PLUS") {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaildropThemeExtras.colors.shieldGreen
                            },
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (alias.notes.isNotBlank()) {
                        Text(
                            text = alias.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaildropThemeExtras.colors.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (alias.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = "Favorite alias",
                    tint = if (alias.isFavorite) MaildropThemeExtras.colors.amberWarning
                    else MaildropThemeExtras.colors.subtleText
                )
            }
            IconButton(onClick = onShowQr) {
                Icon(
                    Icons.Rounded.QrCode2,
                    contentDescription = "Alias QR code",
                    tint = MaildropThemeExtras.colors.mutedText
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete alias",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
