package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.InboxPurpose
import com.example.ui.theme.MaildropThemeExtras
import kotlinx.coroutines.delay

/**
 * Adaptive Apple-style layout spacing tokens driven by container width (never hardcoded screen pixels).
 */
data class AppleSpacing(
    val horizontalMargin: Dp,
    val sectionGap: Dp,
    val cardPadding: Dp,
    val contentMaxWidth: Dp
)

@Composable
fun rememberAppleSpacing(availableWidth: Dp): AppleSpacing = remember(availableWidth) {
    when {
        availableWidth < 360.dp -> AppleSpacing(
            horizontalMargin = 14.dp,
            sectionGap = 14.dp,
            cardPadding = 16.dp,
            contentMaxWidth = 640.dp
        )
        availableWidth < 600.dp -> AppleSpacing(
            horizontalMargin = 20.dp,
            sectionGap = 18.dp,
            cardPadding = 18.dp,
            contentMaxWidth = 640.dp
        )
        else -> AppleSpacing(
            horizontalMargin = 28.dp,
            sectionGap = 20.dp,
            cardPadding = 20.dp,
            contentMaxWidth = 680.dp
        )
    }
}

@Composable
fun CupertinoSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaildropThemeExtras.colors.mutedText,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        trailing?.invoke()
    }
}

@Composable
fun CupertinoSectionFooter(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaildropThemeExtras.colors.subtleText,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 2.dp)
    )
}

@Composable
fun CupertinoCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = backgroundColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(0.6.dp, MaildropThemeExtras.colors.hairline.copy(alpha = 0.72f))
    ) {
        Column(content = content)
    }
}

/** Apple HIG iOS Settings / Passwords style rounded squircle icon badge. */
@Composable
fun CupertinoIconBadge(
    icon: ImageVector,
    tint: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = containerColor,
        modifier = modifier.size(30.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun InsetDivider(startPaddingDp: Int = 56) {
    HorizontalDivider(
        modifier = Modifier.padding(start = startPaddingDp.dp),
        thickness = 0.5.dp,
        color = MaildropThemeExtras.colors.hairline.copy(alpha = 0.8f)
    )
}

@Composable
fun <T> CupertinoSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return
    val selectedIndex = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    var stretched by remember { mutableStateOf(false) }

    LaunchedEffect(selectedIndex) {
        stretched = true
        delay(120L)
        stretched = false
    }

    val plateScaleX by animateFloatAsState(
        targetValue = if (stretched) 1.055f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "segmented_stretch"
    )
    val isDark = MaildropThemeExtras.colors.isDark

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp)
        ) {
            val segmentWidth = maxWidth / options.size
            val indicatorOffset by animateDpAsState(
                targetValue = segmentWidth * selectedIndex,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                label = "segmented_plate_x"
            )

            // Sliding pill plate matching 21st.dev Segmented Control
            Surface(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(segmentWidth)
                    .height(48.dp)
                    .graphicsLayer { scaleX = plateScaleX },
                shape = RoundedCornerShape(13.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = if (isDark) 0.dp else 2.dp,
                border = BorderStroke(0.5.dp, MaildropThemeExtras.colors.hairline.copy(alpha = 0.65f))
            ) {}

            Row(modifier = Modifier.fillMaxWidth()) {
                options.forEach { (value, label) ->
                    val isSelected = value == selected
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.onSurface
                        else MaildropThemeExtras.colors.mutedText,
                        animationSpec = tween(180),
                        label = "segment_fg"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .clickable { onSelect(value) }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = textColor,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

fun InboxPurpose.iconVector(): ImageVector = when (this) {
    InboxPurpose.GENERAL -> Icons.Rounded.Mail
    InboxPurpose.SHOPPING -> Icons.Rounded.ShoppingBag
    InboxPurpose.NEWSLETTERS -> Icons.Rounded.Newspaper
    InboxPurpose.DOWNLOADS -> Icons.Rounded.Download
    InboxPurpose.DEV_TESTING -> Icons.Rounded.Code
    InboxPurpose.SOCIAL -> Icons.Rounded.Forum
    InboxPurpose.EVENTS -> Icons.Rounded.Event
}

@Composable
fun PurposeSelectorStrip(
    selectedPurpose: InboxPurpose,
    onSelect: (InboxPurpose) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InboxPurpose.entries.forEach { purpose ->
                val isSelected = purpose == selectedPurpose
                val bg by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "purpose_bg"
                )
                val fg by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "purpose_fg"
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = bg,
                    border = if (isSelected) null else BorderStroke(0.5.dp, MaildropThemeExtras.colors.hairline),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { onSelect(purpose) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = purpose.iconVector(),
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = purpose.shortLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = fg,
                            maxLines = 1,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }
        Text(
            text = selectedPurpose.tip,
            style = MaterialTheme.typography.bodySmall,
            color = MaildropThemeExtras.colors.subtleText,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
fun LiveSyncPulseDot(
    isOffline: Boolean,
    isSyncing: Boolean,
    modifier: Modifier = Modifier
) {
    val dotColor = when {
        isOffline -> MaildropThemeExtras.colors.amberWarning
        isSyncing -> MaterialTheme.colorScheme.primary
        else -> MaildropThemeExtras.colors.shieldGreen
    }
    val transition = rememberInfiniteTransition(label = "pulse_sync")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSyncing) 550 else 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    Box(
        modifier = modifier
            .size(9.dp)
            .alpha(if (isOffline) 1f else pulseAlpha)
            .clip(CircleShape)
            .background(dotColor)
    )
}

@Composable
fun Skeleton(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(8.dp)
) {
    val transition = rememberInfiniteTransition(label = "skeleton_shimmer")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )
    val base = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f + 0.34f * shift)
    val highlight = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f)
    val brush = Brush.horizontalGradient(listOf(base, highlight, base))

    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
    )
}

@Composable
fun ShimmerMessageSkeleton(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Skeleton(
            modifier = Modifier.size(48.dp),
            shape = CircleShape
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Skeleton(
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .height(16.dp),
                shape = RoundedCornerShape(8.dp)
            )
            Skeleton(
                modifier = Modifier
                    .fillMaxWidth(0.60f)
                    .height(16.dp),
                shape = RoundedCornerShape(8.dp)
            )
        }
    }
}
