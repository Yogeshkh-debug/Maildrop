package com.example.ui.components.kokonut

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MaildropThemeExtras
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Native Jetpack Compose implementation of Kokonut UI's `slide-to-confirm` (BT-05).
 * Features real horizontal drag/flick physics, haptic detents, animated shimmer text,
 * progressive track fill, spring snap-back, and morphing loading/confirmed states.
 */
@Composable
fun SlideToConfirm(
    text: String,
    confirmedText: String = "Confirmed",
    isLoading: Boolean = false,
    isConfirmed: Boolean = false,
    enabled: Boolean = true,
    resetKey: Any? = Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "slide_to_confirm"
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val trackHeight = 56.dp
    val thumbSize = 48.dp
    val trackPadding = 4.dp

    val dragOffsetPx = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var locallyConfirmed by remember { mutableStateOf(false) }
    var crossedMidpoint by remember { mutableStateOf(false) }
    var lastVelocityX by remember { mutableFloatStateOf(0f) }

    val confirmed = isConfirmed || locallyConfirmed

    LaunchedEffect(resetKey, isConfirmed, isLoading) {
        if (!isConfirmed && !isLoading && locallyConfirmed) {
            delay(1400L)
            locallyConfirmed = false
            dragOffsetPx.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow))
        }
    }

    LaunchedEffect(resetKey) {
        if (!isConfirmed && !isLoading) {
            locallyConfirmed = false
            dragOffsetPx.snapTo(0f)
        }
    }

    val shimmerTransition = rememberInfiniteTransition(label = "slide_shimmer")
    val shimmerProgress by shimmerTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "slide_shimmer_progress"
    )

    val trackColor by animateColorAsState(
        targetValue = when {
            confirmed -> MaterialTheme.colorScheme.onBackground
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = tween(240),
        label = "slide_track_color"
    )

    val thumbColor by animateColorAsState(
        targetValue = when {
            confirmed -> MaterialTheme.colorScheme.background
            else -> MaterialTheme.colorScheme.onBackground
        },
        animationSpec = tween(240),
        label = "slide_thumb_color"
    )

    val thumbIconColor by animateColorAsState(
        targetValue = when {
            confirmed -> MaterialTheme.colorScheme.onBackground
            else -> MaterialTheme.colorScheme.background
        },
        animationSpec = tween(240),
        label = "slide_thumb_icon_color"
    )

    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.04f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "slide_thumb_scale"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(trackHeight)
            .testTag(testTag)
    ) {
        val maxOffsetPx = with(density) {
            (maxWidth - thumbSize - trackPadding * 2).coerceAtLeast(1.dp).toPx()
        }
        val progress = (dragOffsetPx.value / maxOffsetPx).coerceIn(0f, 1f)

        Surface(
            shape = RoundedCornerShape(percent = 50),
            color = trackColor,
            border = BorderStroke(
                width = 0.8.dp,
                color = if (confirmed) MaterialTheme.colorScheme.onBackground
                else MaildropThemeExtras.colors.hairline
            ),
            modifier = Modifier.fillMaxWidth().fillMaxHeight()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(percent = 50))
            ) {
                // Progressive monochrome fill following the thumb
                if (!confirmed && progress > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(with(density) { (dragOffsetPx.value + thumbSize.toPx() + trackPadding.toPx() * 2).toDp() })
                            .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.14f + progress * 0.86f))
                    )
                }

                // Shimmering center prompt text
                val labelAlpha = when {
                    confirmed || isLoading -> 1f
                    else -> (1f - progress * 1.45f).coerceIn(0f, 1f)
                }
                val shimmerBrush = Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.50f),
                        MaterialTheme.colorScheme.onSurface,
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.50f)
                    ),
                    start = Offset(shimmerProgress * maxOffsetPx, 0f),
                    end = Offset((shimmerProgress + 0.35f) * maxOffsetPx, 0f)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .padding(horizontal = thumbSize + 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = Triple(confirmed, isLoading, text),
                        transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(140))) },
                        label = "slide_label_transition"
                    ) { (done, loading, label) ->
                        when {
                            done -> Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.background,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = confirmedText,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = (-0.2).sp
                                    ),
                                    color = MaterialTheme.colorScheme.background,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            loading -> Text(
                                text = "Working…",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            else -> Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    brush = shimmerBrush,
                                    letterSpacing = (-0.2).sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.alpha(labelAlpha)
                            )
                        }
                    }
                }

                // Draggable thumb
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = trackPadding)
                        .offset {
                            val x = if (confirmed) maxOffsetPx else dragOffsetPx.value
                            IntOffset(x.roundToInt(), 0)
                        }
                        .size(thumbSize)
                        .graphicsLayer {
                            scaleX = thumbScale
                            scaleY = thumbScale
                        }
                        .clip(CircleShape)
                        .background(thumbColor)
                        .pointerInput(enabled, confirmed, isLoading, maxOffsetPx) {
                            if (!enabled || confirmed || isLoading) return@pointerInput
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    isDragging = true
                                    crossedMidpoint = false
                                    lastVelocityX = 0f
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    lastVelocityX = dragAmount
                                    val next = (dragOffsetPx.value + dragAmount).coerceIn(0f, maxOffsetPx)
                                    scope.launch {
                                        dragOffsetPx.snapTo(next)
                                    }
                                    val p = next / maxOffsetPx
                                    if (!crossedMidpoint && p >= 0.55f) {
                                        crossedMidpoint = true
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onDragEnd = {
                                    isDragging = false
                                    val p = dragOffsetPx.value / maxOffsetPx
                                    val shouldConfirm = p >= 0.78f || (p >= 0.52f && lastVelocityX > 22f)
                                    scope.launch {
                                        if (shouldConfirm) {
                                            dragOffsetPx.animateTo(
                                                maxOffsetPx,
                                                spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium)
                                            )
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            locallyConfirmed = true
                                            onConfirm()
                                        } else {
                                            dragOffsetPx.animateTo(
                                                0f,
                                                spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow)
                                            )
                                        }
                                    }
                                },
                                onDragCancel = {
                                    isDragging = false
                                    scope.launch {
                                        dragOffsetPx.animateTo(
                                            0f,
                                            spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium)
                                        )
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = Pair(confirmed, isLoading),
                        transitionSpec = {
                            (scaleIn(spring(dampingRatio = 0.55f)) + fadeIn(tween(150)))
                                .togetherWith(fadeOut(tween(100)))
                        },
                        label = "slide_thumb_icon"
                    ) { (done, loading) ->
                        when {
                            done -> Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = confirmedText,
                                tint = thumbIconColor,
                                modifier = Modifier.size(22.dp)
                            )
                            loading -> CircularProgressIndicator(
                                color = thumbIconColor,
                                strokeWidth = 2.2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            else -> Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = text,
                                tint = thumbIconColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
