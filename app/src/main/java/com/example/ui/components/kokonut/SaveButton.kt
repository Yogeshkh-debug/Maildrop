package com.example.ui.components.kokonut

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MaildropThemeExtras
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class SaveVisualState { IDLE, SAVING, SAVED }

/**
 * Native Jetpack Compose implementation of Kokonut UI's `save-button`.
 * Smoothly transitions Idle -> Saving (spinner) -> Saved (filled bookmark + sparkle burst).
 */
@Composable
fun SaveButton(
    isSaved: Boolean,
    onToggleSave: (save: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    idleLabel: String = "Save",
    savedLabel: String = "Saved",
    compact: Boolean = false,
    testTag: String = "save_button"
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var visualState by remember { mutableStateOf(if (isSaved) SaveVisualState.SAVED else SaveVisualState.IDLE) }
    val burstProgress = remember { Animatable(0f) }
    val popScale = remember { Animatable(1f) }

    LaunchedEffect(isSaved) {
        if (visualState != SaveVisualState.SAVING) {
            visualState = if (isSaved) SaveVisualState.SAVED else SaveVisualState.IDLE
        }
    }

    val containerColor by animateColorAsState(
        targetValue = when (visualState) {
            SaveVisualState.SAVED -> MaterialTheme.colorScheme.onBackground
            SaveVisualState.SAVING -> MaterialTheme.colorScheme.surfaceVariant
            SaveVisualState.IDLE -> MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = tween(220),
        label = "save_btn_bg"
    )

    val contentColor by animateColorAsState(
        targetValue = when (visualState) {
            SaveVisualState.SAVED -> MaterialTheme.colorScheme.background
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(220),
        label = "save_btn_fg"
    )

    val pressScale by animateFloatAsState(
        targetValue = if (visualState == SaveVisualState.SAVING) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "save_btn_press"
    )

    val particleColor = MaterialTheme.colorScheme.onBackground

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        // Subtle sparkle burst drawn around the button when transitioning to SAVED
        if (burstProgress.value > 0f && burstProgress.value < 1f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val baseR = size.minDimension * 0.55f
                val spread = baseR + 18.dp.toPx() * burstProgress.value
                val alpha = (1f - burstProgress.value).coerceIn(0f, 1f)
                val dotR = (2.8.dp.toPx() * (1f - burstProgress.value * 0.6f)).coerceAtLeast(0.8f)
                for (i in 0 until 8) {
                    val angle = (i * 45.0) * (PI / 180.0)
                    val x = cx + cos(angle).toFloat() * spread
                    val y = cy + sin(angle).toFloat() * spread
                    drawCircle(
                        color = particleColor.copy(alpha = alpha * 0.72f),
                        radius = dotR,
                        center = Offset(x, y)
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = containerColor,
            border = BorderStroke(
                0.7.dp,
                if (visualState == SaveVisualState.SAVED) MaterialTheme.colorScheme.onBackground
                else MaildropThemeExtras.colors.hairline
            ),
            modifier = Modifier
                .height(48.dp)
                .graphicsLayer {
                    scaleX = pressScale * popScale.value
                    scaleY = pressScale * popScale.value
                }
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = visualState != SaveVisualState.SAVING) {
                    val targetSave = !isSaved
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch {
                        visualState = SaveVisualState.SAVING
                        delay(340L)
                        onToggleSave(targetSave)
                        visualState = if (targetSave) SaveVisualState.SAVED else SaveVisualState.IDLE
                        if (targetSave) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            popScale.snapTo(0.92f)
                            launch {
                                popScale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
                            }
                            burstProgress.snapTo(0f)
                            burstProgress.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
                            burstProgress.snapTo(0f)
                        }
                    }
                }
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = if (compact) 14.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AnimatedContent(
                    targetState = visualState,
                    transitionSpec = {
                        (scaleIn(spring(dampingRatio = 0.55f)) + fadeIn(tween(140)))
                            .togetherWith(fadeOut(tween(100)))
                    },
                    label = "save_icon_transition"
                ) { state ->
                    when (state) {
                        SaveVisualState.SAVING -> CircularProgressIndicator(
                            color = contentColor,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        SaveVisualState.SAVED -> Icon(
                            imageVector = Icons.Rounded.Bookmark,
                            contentDescription = savedLabel,
                            tint = contentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        SaveVisualState.IDLE -> Icon(
                            imageVector = Icons.Outlined.BookmarkBorder,
                            contentDescription = idleLabel,
                            tint = contentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (!compact) {
                    AnimatedContent(
                        targetState = visualState,
                        transitionSpec = { fadeIn(tween(150)).togetherWith(fadeOut(tween(100))) },
                        label = "save_label_transition"
                    ) { state ->
                        Text(
                            text = when (state) {
                                SaveVisualState.SAVING -> "Saving…"
                                SaveVisualState.SAVED -> savedLabel
                                SaveVisualState.IDLE -> idleLabel
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
