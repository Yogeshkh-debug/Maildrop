package com.example.ui.components.kokonut

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.rememberAppleSpacing
import com.example.ui.theme.MaildropThemeExtras

/**
 * Native Jetpack Compose implementation of Kokonut UI's `stack-panel` (NV-10).
 * Tapping a row drills into a child view with its label animating up into the header;
 * swiping right or tapping Back pops cleanly back to the root menu.
 */
@Composable
fun <T> StackPanel(
    currentPanel: T?,
    rootTitle: String,
    rootSubtitle: String,
    panelTitle: (T) -> String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    rootContent: @Composable () -> Unit,
    detailContent: @Composable (T) -> Unit
) {
    BackHandler(enabled = currentPanel != null, onBack = onBack)

    var swipeAccumulated by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(currentPanel) {
                if (currentPanel == null) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { swipeAccumulated = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        if (dragAmount > 0f) {
                            swipeAccumulated += dragAmount
                        }
                    },
                    onDragEnd = {
                        if (swipeAccumulated > 140f) {
                            onBack()
                        }
                        swipeAccumulated = 0f
                    },
                    onDragCancel = { swipeAccumulated = 0f }
                )
            }
    ) {
        val spacing = rememberAppleSpacing(maxWidth)
        AnimatedContent(
            targetState = currentPanel,
            transitionSpec = {
                val forward = targetState != null && initialState == null
                if (forward) {
                    (slideInHorizontally(
                        initialOffsetX = { (it * 0.28f).toInt() },
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium)
                    ) + fadeIn(tween(180)))
                        .togetherWith(
                            slideOutHorizontally(
                                targetOffsetX = { -(it * 0.14f).toInt() },
                                animationSpec = tween(200)
                            ) + fadeOut(tween(140))
                        )
                } else {
                    (slideInHorizontally(
                        initialOffsetX = { -(it * 0.14f).toInt() },
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium)
                    ) + fadeIn(tween(180)))
                        .togetherWith(
                            slideOutHorizontally(
                                targetOffsetX = { (it * 0.28f).toInt() },
                                animationSpec = tween(200)
                            ) + fadeOut(tween(140))
                        )
                }
            },
            label = "stack_panel_transition",
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = spacing.contentMaxWidth)
                .align(Alignment.TopCenter)
        ) { panel ->
            if (panel == null) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = spacing.horizontalMargin,
                                end = spacing.horizontalMargin,
                                top = 20.dp,
                                bottom = 8.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = rootTitle,
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = rootSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaildropThemeExtras.colors.mutedText
                        )
                    }
                    rootContent()
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = (spacing.horizontalMargin - 10.dp).coerceAtLeast(6.dp), vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("stack_panel_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to $rootTitle",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = panelTitle(panel),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    detailContent(panel)
                }
            }
        }
    }
}
