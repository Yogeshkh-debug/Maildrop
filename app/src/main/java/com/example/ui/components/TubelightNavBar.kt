package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MaildropThemeExtras

data class TubelightTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0
)

/**
 * Floating pill navigation bar inspired by 21st.dev's `@ayushmxxn/tubelight-navbar`.
 * Features a spring-animated active pill background and a glowing overhead tubelight bar.
 */
@Composable
fun TubelightNavBar(
    tabs: List<TubelightTab>,
    currentDestinationHierarchy: Set<String?>,
    onSelectRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (tabs.isEmpty()) return
    val selectedIndex = tabs.indexOfFirst { it.route in currentDestinationHierarchy }.coerceAtLeast(0)
    val isDark = MaildropThemeExtras.colors.isDark
    val lampColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.94f else 0.96f),
            tonalElevation = 2.dp,
            shadowElevation = if (isDark) 4.dp else 10.dp,
            border = BorderStroke(
                width = 0.8.dp,
                color = MaildropThemeExtras.colors.hairline.copy(alpha = if (isDark) 0.9f else 0.75f)
            )
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
            ) {
                val slotWidth = maxWidth / tabs.size
                val indicatorOffset by animateDpAsState(
                    targetValue = slotWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = 300f
                    ),
                    label = "tubelight_lamp_offset"
                )

                // Active pill highlight + glowing overhead tubelight bar
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(slotWidth)
                        .height(52.dp)
                ) {
                    // Muted capsule highlight behind active tab
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(50))
                            .background(
                                MaterialTheme.colorScheme.primary.copy(
                                    alpha = if (isDark) 0.14f else 0.09f
                                )
                            )
                    )

                    // Diffused glow beam falling downward from the lamp
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .width(48.dp)
                            .height(22.dp)
                            .blur(10.dp)
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        lampColor.copy(alpha = if (isDark) 0.45f else 0.30f),
                                        lampColor.copy(alpha = 0.08f),
                                        Color.Transparent
                                    )
                                ),
                                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
                            )
                    )

                    // Crisp glowing tubelight bar at top edge
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .width(32.dp)
                            .height(3.dp)
                            .clip(
                                RoundedCornerShape(
                                    topStart = 4.dp,
                                    topEnd = 4.dp,
                                    bottomStart = 1.dp,
                                    bottomEnd = 1.dp
                                )
                            )
                            .background(lampColor)
                    )
                }

                // Tab buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val selected = tab.route in currentDestinationHierarchy
                        val contentColor by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaildropThemeExtras.colors.mutedText
                            },
                            animationSpec = tween(180),
                            label = "tubelight_tab_fg"
                        )
                        val interactionSource = remember { MutableInteractionSource() }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = { onSelectRoute(tab.route) }
                                )
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                .testTag("nav_tab_${tab.route}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            val iconVector = if (selected) tab.selectedIcon else tab.unselectedIcon
                            if (tab.badgeCount > 0) {
                                BadgedBox(
                                    badge = {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ) {
                                            Text(
                                                if (tab.badgeCount > 99) "99+" else tab.badgeCount.toString()
                                            )
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = iconVector,
                                        contentDescription = tab.label,
                                        tint = contentColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = iconVector,
                                    contentDescription = tab.label,
                                    tint = contentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
