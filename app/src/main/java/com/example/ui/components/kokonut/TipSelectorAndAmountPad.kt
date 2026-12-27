package com.example.ui.components.kokonut

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MaildropThemeExtras
import java.text.DecimalFormat

enum class TipOption(
    val inrAmount: Double?,
    val caption: String,
    val icon: ImageVector
) {
    COFFEE(50.0, "Coffee", Icons.Rounded.Coffee),
    LUNCH(100.0, "Lunch", Icons.Rounded.Restaurant),
    SUPPORTER(250.0, "Supporter", Icons.Rounded.Favorite),
    CUSTOM(null, "Any", Icons.Rounded.Edit);

    val displayLabel: String
        get() = inrAmount?.let { "₹${it.toInt()}" } ?: "Custom"
}

/**
 * Native Jetpack Compose implementation of Kokonut UI's `tip-selector` (UPI / INR).
 */
@Composable
fun TipSelector(
    selectedOption: TipOption?,
    onSelect: (TipOption) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TipOption.entries.forEach { option ->
            val selected = selectedOption == option
            val bg by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.onBackground
                else MaterialTheme.colorScheme.surfaceVariant,
                animationSpec = tween(180),
                label = "tip_bg_${option.name}"
            )
            val fg by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.background
                else MaterialTheme.colorScheme.onSurface,
                animationSpec = tween(180),
                label = "tip_fg_${option.name}"
            )
            val scale by animateFloatAsState(
                targetValue = if (selected) 1.02f else 1f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                label = "tip_scale_${option.name}"
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = bg,
                border = BorderStroke(
                    width = 0.7.dp,
                    color = if (selected) MaterialTheme.colorScheme.onBackground
                    else MaildropThemeExtras.colors.hairline
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(74.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(option)
                    }
                    .testTag("tip_option_${option.name.lowercase()}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = option.icon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = option.displayLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = fg,
                        maxLines = 1
                    )
                    Text(
                        text = option.caption,
                        style = MaterialTheme.typography.labelSmall,
                        color = fg.copy(alpha = 0.72f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Native Jetpack Compose implementation of Kokonut UI's `amount-pad`.
 * Digits snap in smoothly, commas format dynamically, and font size scales down as the total grows.
 */
@Composable
fun AmountPad(
    rawAmount: String,
    currencySymbol: String = "₹",
    onRawAmountChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val displayText = formatAmountWithCommas(rawAmount)

    val fontSize = when {
        displayText.length >= 10 -> 30.sp
        displayText.length >= 8 -> 38.sp
        displayText.length >= 6 -> 46.sp
        else -> 54.sp
    }
    val animatedFontSize by animateFloatAsState(
        targetValue = fontSize.value,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
        label = "amount_font_size"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = currencySymbol,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (animatedFontSize * 0.56f).sp
                    ),
                    color = MaildropThemeExtras.colors.mutedText,
                    modifier = Modifier.padding(top = 8.dp, end = 2.dp)
                )
                AnimatedContent(
                    targetState = displayText,
                    transitionSpec = {
                        (slideInVertically(
                            initialOffsetY = { it / 3 },
                            animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessHigh)
                        ) + fadeIn(tween(110)))
                            .togetherWith(
                                slideOutVertically(
                                    targetOffsetY = { -it / 4 },
                                    animationSpec = tween(90)
                                ) + fadeOut(tween(90))
                            )
                    },
                    label = "amount_readout"
                ) { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = animatedFontSize.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.5).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val keys = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf(".", "0", "⌫")
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            keys.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { key ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(0.6.dp, MaildropThemeExtras.colors.hairline),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onRawAmountChange(applyPadKey(rawAmount, key))
                                }
                                .testTag("amount_pad_key_${if (key == "⌫") "backspace" else if (key == ".") "dot" else key}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (key == "⌫") {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                        contentDescription = "Delete digit",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text(
                                        text = key,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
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

private fun applyPadKey(current: String, key: String): String {
    if (key == "⌫") {
        val trimmed = current.dropLast(1)
        return if (trimmed.isEmpty()) "0" else trimmed
    }
    if (key == ".") {
        return if (current.contains(".")) current else "$current."
    }
    if (current.contains(".")) {
        val decimals = current.substringAfter(".")
        if (decimals.length >= 2) return current
        return current + key
    }
    if (current == "0") return key
    if (current.length >= 6) return current
    return current + key
}

private fun formatAmountWithCommas(raw: String): String {
    if (raw.isBlank() || raw == ".") return "0"
    val parts = raw.split(".")
    val intPart = parts[0].toLongOrNull() ?: 0L
    val formattedInt = DecimalFormat("#,###").format(intPart)
    return if (raw.contains(".")) {
        val frac = parts.getOrElse(1) { "" }
        "$formattedInt.$frac"
    } else {
        formattedInt
    }
}
