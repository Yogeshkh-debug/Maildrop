package com.example.ui.components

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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.InboxPurpose
import com.example.ui.components.kokonut.SlideToConfirm
import com.example.ui.theme.MaildropThemeExtras
import com.example.ui.theme.MonoAddressStyle

private enum class CreateMailStep {
    CHOOSE_MODE,
    CUSTOM_USERNAME,
    CUSTOM_RETENTION,
    CUSTOM_PURPOSE,
    CUSTOM_CONFIRM
}

/**
 * Step-by-step Dialog wizard for creating a temporary email:
 * - CHOOSE_MODE: Instant Random Temp Mail card + "Create with Custom Username" button below.
 * - Step 1 (CUSTOM_USERNAME): User writes custom username + clicks Continue.
 * - Step 2 (CUSTOM_RETENTION): Asks how long to keep the mail + clicks Continue.
 * - Step 3 (CUSTOM_PURPOSE): Asks website purpose + clicks Continue.
 * - Step 4 (CUSTOM_CONFIRM): Summary + Kokonut UI SlideToConfirm to create.
 */
@Composable
fun CreateTempMailSheet(
    availableDomains: List<String>,
    defaultExpiryHours: Int,
    isCreating: Boolean,
    onDismiss: () -> Unit,
    onCreate: (
        purpose: InboxPurpose,
        customUsername: String?,
        domain: String?,
        label: String,
        expiryHours: Int
    ) -> Unit
) {
    var step by remember { mutableStateOf(CreateMailStep.CHOOSE_MODE) }
    var selectedPurpose by remember { mutableStateOf(InboxPurpose.GENERAL) }
    var customUsername by remember { mutableStateOf("") }
    var customLabel by remember { mutableStateOf("") }
    var selectedDomain by remember { mutableStateOf(availableDomains.firstOrNull()) }
    var randomDomainChoice by remember { mutableStateOf<String?>(null) }
    var selectedExpiry by remember(defaultExpiryHours) {
        mutableIntStateOf(if (defaultExpiryHours <= 0) 24 else defaultExpiryHours)
    }

    val expiryOptions = listOf(
        1 to "1 hour",
        24 to "24 hours",
        168 to "7 days",
        720 to "30 days",
        0 to "Keep Forever"
    )

    val activeDomain = selectedDomain ?: availableDomains.firstOrNull() ?: "catpost.site"
    val retentionText = when (selectedExpiry) {
        0 -> "Keep Forever"
        1 -> "1 hour"
        24 -> "24 hours"
        168 -> "7 days"
        720 -> "30 days"
        else -> "${selectedExpiry}h"
    }

    Dialog(
        onDismissRequest = { if (!isCreating) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, MaildropThemeExtras.colors.hairline),
            shadowElevation = if (MaildropThemeExtras.colors.isDark) 0.dp else 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(horizontal = 18.dp, vertical = 24.dp)
        ) {
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    (slideInHorizontally(
                        initialOffsetX = { if (forward) it / 4 else -it / 4 },
                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                    ) + fadeIn(tween(150)))
                        .togetherWith(
                            slideOutHorizontally(
                                targetOffsetX = { if (forward) -it / 5 else it / 5 },
                                animationSpec = tween(110)
                            ) + fadeOut(tween(110))
                        )
                },
                label = "create_mail_step"
            ) { currentStep ->
                when (currentStep) {
                    CreateMailStep.CHOOSE_MODE -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Create Temp Mail",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                IconButton(
                                    onClick = onDismiss,
                                    enabled = !isCreating,
                                    modifier = Modifier.testTag("dialog_close_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Close",
                                        tint = MaildropThemeExtras.colors.mutedText
                                    )
                                }
                            }

                            // Primary Card: Generate Random Temp Mail immediately
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(0.8.dp, MaildropThemeExtras.colors.hairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.size(42.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Casino,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.background,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Random Temp Mail",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Instant anonymous inbox ready in one tap.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaildropThemeExtras.colors.mutedText
                                            )
                                        }
                                    }

                                    if (availableDomains.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            FilterChip(
                                                selected = randomDomainChoice == null,
                                                onClick = { randomDomainChoice = null },
                                                label = { Text("Any ending") },
                                                shape = RoundedCornerShape(50)
                                            )
                                            availableDomains.forEach { domain ->
                                                FilterChip(
                                                    selected = randomDomainChoice == domain,
                                                    onClick = { randomDomainChoice = domain },
                                                    label = { Text("@$domain") },
                                                    shape = RoundedCornerShape(50)
                                                )
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            onCreate(
                                                InboxPurpose.GENERAL,
                                                null,
                                                randomDomainChoice,
                                                "Quick Inbox",
                                                defaultExpiryHours
                                            )
                                        },
                                        enabled = !isCreating,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.onBackground,
                                            contentColor = MaterialTheme.colorScheme.background
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("generate_random_temp_mail_button")
                                    ) {
                                        if (isCreating) {
                                            CircularProgressIndicator(
                                                color = MaterialTheme.colorScheme.background,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Generating…", style = MaterialTheme.typography.labelLarge)
                                        } else {
                                            Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Generate Random Mail", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                        }
                                    }
                                }
                            }

                            // Option below card: Create with Custom Username
                            OutlinedButton(
                                onClick = { step = CreateMailStep.CUSTOM_USERNAME },
                                enabled = !isCreating,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(0.9.dp, MaildropThemeExtras.colors.hairline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("choose_custom_username_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AlternateEmail,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Create with Custom Username",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaildropThemeExtras.colors.mutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Step 1 of 4: Username + Continue
                    CreateMailStep.CUSTOM_USERNAME -> {
                        val cleanedUsername = customUsername
                            .trim()
                            .lowercase()
                            .replace(Regex("""[^a-z0-9._-]"""), "")
                            .trim('.', '-', '_')
                        val isValidUsername = cleanedUsername.length >= 3
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            WizardStepHeader(
                                stepNumber = 1,
                                totalSteps = 4,
                                title = "Choose Username",
                                subtitle = "Type the username and domain ending for your temp email.",
                                onBack = { step = CreateMailStep.CHOOSE_MODE },
                                onClose = onDismiss,
                                enabled = !isCreating
                            )

                            OutlinedTextField(
                                value = customUsername,
                                onValueChange = { customUsername = it },
                                label = { Text("Username") },
                                placeholder = { Text("e.g. alex.shop99") },
                                supportingText = {
                                    Text(
                                        text = when {
                                            customUsername.isBlank() -> "Minimum 3 characters (letters, numbers, . _ -)"
                                            !isValidUsername -> "Minimum 3 valid characters required"
                                            else -> "Ready: $cleanedUsername@$activeDomain"
                                        }
                                    )
                                },
                                isError = customUsername.isNotBlank() && !isValidUsername,
                                leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sheet_username_input")
                            )

                            if (availableDomains.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    availableDomains.forEach { domain ->
                                        val picked = activeDomain == domain
                                        FilterChip(
                                            selected = picked,
                                            onClick = { selectedDomain = domain },
                                            label = { Text("@$domain") },
                                            shape = RoundedCornerShape(50)
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = { step = CreateMailStep.CUSTOM_RETENTION },
                                enabled = isValidUsername,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.onBackground,
                                    contentColor = MaterialTheme.colorScheme.background
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("wizard_username_continue_button")
                            ) {
                                Text("Continue", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            }
                        }
                    }

                    // Step 2 of 4: How long to keep + Continue
                    CreateMailStep.CUSTOM_RETENTION -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            WizardStepHeader(
                                stepNumber = 2,
                                totalSteps = 4,
                                title = "How Long to Keep?",
                                subtitle = "Choose how long this temp mail stays active.",
                                onBack = { step = CreateMailStep.CUSTOM_USERNAME },
                                onClose = onDismiss,
                                enabled = !isCreating
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                expiryOptions.forEach { (hours, label) ->
                                    val selected = selectedExpiry == hours
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) MaterialTheme.colorScheme.onBackground
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        border = BorderStroke(
                                            width = 0.8.dp,
                                            color = if (selected) MaterialTheme.colorScheme.onBackground
                                            else MaildropThemeExtras.colors.hairline
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { selectedExpiry = hours }
                                            .testTag("retention_chip_$hours")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Timer,
                                                    contentDescription = null,
                                                    tint = if (selected) MaterialTheme.colorScheme.background
                                                    else MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                                    color = if (selected) MaterialTheme.colorScheme.background
                                                    else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colorScheme.background,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Button(
                                onClick = { step = CreateMailStep.CUSTOM_PURPOSE },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.onBackground,
                                    contentColor = MaterialTheme.colorScheme.background
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("wizard_retention_continue_button")
                            ) {
                                Text("Continue", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            }
                        }
                    }

                    // Step 3 of 4: Website Purpose + Continue
                    CreateMailStep.CUSTOM_PURPOSE -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            WizardStepHeader(
                                stepNumber = 3,
                                totalSteps = 4,
                                title = "Website Purpose",
                                subtitle = "Pick what you're using this inbox for.",
                                onBack = { step = CreateMailStep.CUSTOM_RETENTION },
                                onClose = onDismiss,
                                enabled = !isCreating
                            )

                            PurposeSelectorStrip(
                                selectedPurpose = selectedPurpose,
                                onSelect = { purpose ->
                                    selectedPurpose = purpose
                                    if (customLabel.isBlank() || InboxPurpose.entries.any { it.title == customLabel }) {
                                        customLabel = purpose.title
                                    }
                                }
                            )

                            OutlinedTextField(
                                value = customLabel,
                                onValueChange = { customLabel = it },
                                label = { Text("Website or label (optional)") },
                                placeholder = { Text(selectedPurpose.title) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sheet_label_input")
                            )

                            Button(
                                onClick = { step = CreateMailStep.CUSTOM_CONFIRM },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.onBackground,
                                    contentColor = MaterialTheme.colorScheme.background
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("wizard_purpose_continue_button")
                            ) {
                                Text("Continue", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            }
                        }
                    }

                    // Step 4 of 4: Summary + Slide to Create
                    CreateMailStep.CUSTOM_CONFIRM -> {
                        val cleanedUsername = customUsername.trim()
                        val resolvedLabel = customLabel.trim().ifBlank { selectedPurpose.title }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            WizardStepHeader(
                                stepNumber = 4,
                                totalSteps = 4,
                                title = "Slide to Create",
                                subtitle = "Review your custom inbox details below.",
                                onBack = { step = CreateMailStep.CUSTOM_PURPOSE },
                                onClose = onDismiss,
                                enabled = !isCreating
                            )

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(0.8.dp, MaildropThemeExtras.colors.hairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SummaryDetailRow(
                                        label = "Email",
                                        value = "$cleanedUsername@$activeDomain",
                                        mono = true
                                    )
                                    SummaryDetailRow(
                                        label = "Duration",
                                        value = retentionText
                                    )
                                    SummaryDetailRow(
                                        label = "Purpose",
                                        value = resolvedLabel
                                    )
                                }
                            }

                            SlideToConfirm(
                                text = "Slide to create temp mail",
                                confirmedText = "Creating inbox…",
                                isLoading = isCreating,
                                enabled = !isCreating,
                                resetKey = "$selectedExpiry-$selectedPurpose-$cleanedUsername-$activeDomain",
                                onConfirm = {
                                    onCreate(
                                        selectedPurpose,
                                        cleanedUsername.takeIf { it.isNotBlank() },
                                        selectedDomain ?: availableDomains.firstOrNull(),
                                        resolvedLabel,
                                        selectedExpiry
                                    )
                                },
                                testTag = "sheet_slide_to_create_temp_mail"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WizardStepHeader(
    stepNumber: Int,
    totalSteps: Int,
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    onClose: () -> Unit,
    enabled: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    enabled = enabled,
                    modifier = Modifier.testTag("wizard_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column {
                    Text(
                        text = "STEP $stepNumber OF $totalSteps",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaildropThemeExtras.colors.mutedText
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            IconButton(
                onClick = onClose,
                enabled = enabled,
                modifier = Modifier.testTag("dialog_close_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = MaildropThemeExtras.colors.mutedText
                )
            }
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaildropThemeExtras.colors.mutedText,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}

@Composable
private fun SummaryDetailRow(
    label: String,
    value: String,
    mono: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaildropThemeExtras.colors.mutedText
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = if (mono) MonoAddressStyle else MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
