package com.example.ui.components.kokonut

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MaildropThemeExtras
import kotlinx.coroutines.delay

/**
 * Native Jetpack Compose implementation of Kokonut UI's `stacked-empty-state`.
 * Displays a 3-card fanned deck that subtly breathes and fans out on tap/press.
 */
@Composable
fun StackedEmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String? = null,
    isLoading: Boolean = false,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    testTag: String = "stacked_empty_state"
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var fanned by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(220L)
        fanned = true
    }

    val expanded = fanned || isPressed
    val spreadFactor by animateFloatAsState(
        targetValue = when {
            isPressed -> 1.25f
            expanded -> 1f
            else -> 0.25f
        },
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow),
        label = "stacked_spread"
    )
    val liftDp by animateDpAsState(
        targetValue = if (isPressed) (-6).dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "stacked_lift"
    )

    val hairline = MaildropThemeExtras.colors.hairline
    val isDark = MaildropThemeExtras.colors.isDark

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.7.dp, hairline),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Fanned 3-card interactive deck
            Box(
                modifier = Modifier
                    .height(112.dp)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { fanned = !fanned }
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Back-left card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.55f else 0.72f),
                    border = BorderStroke(0.7.dp, hairline),
                    modifier = Modifier
                        .width(126.dp)
                        .height(74.dp)
                        .graphicsLayer {
                            translationX = -32f * density * spreadFactor
                            translationY = 6f * density * spreadFactor
                            rotationZ = -10f * spreadFactor
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 36.dp, height = 6.dp)
                                .graphicsLayer { alpha = 0.5f }
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaildropThemeExtras.colors.subtleText.copy(alpha = 0.35f),
                                modifier = Modifier.matchParentSize()
                            ) {}
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaildropThemeExtras.colors.subtleText.copy(alpha = 0.22f),
                            modifier = Modifier.size(width = 72.dp, height = 5.dp)
                        ) {}
                    }
                }

                // Back-right card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.65f else 0.85f),
                    border = BorderStroke(0.7.dp, hairline),
                    modifier = Modifier
                        .width(126.dp)
                        .height(74.dp)
                        .graphicsLayer {
                            translationX = 32f * density * spreadFactor
                            translationY = 8f * density * spreadFactor
                            rotationZ = 10f * spreadFactor
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaildropThemeExtras.colors.subtleText.copy(alpha = 0.35f),
                            modifier = Modifier.size(width = 44.dp, height = 6.dp)
                        ) {}
                        Surface(
                            shape = CircleShape,
                            color = MaildropThemeExtras.colors.subtleText.copy(alpha = 0.22f),
                            modifier = Modifier.size(width = 66.dp, height = 5.dp)
                        ) {}
                    }
                }

                // Foreground hero card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.9.dp, hairline),
                    shadowElevation = if (isDark) 0.dp else 10.dp,
                    modifier = Modifier
                        .size(width = 148.dp, height = 84.dp)
                        .offset(y = liftDp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.background,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaildropThemeExtras.colors.mutedText,
                textAlign = TextAlign.Center
            )

            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(22.dp))
                Button(
                    onClick = onAction,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onBackground,
                        contentColor = MaterialTheme.colorScheme.background
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("${testTag}_action_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.background,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Creating…", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }
    }
}
