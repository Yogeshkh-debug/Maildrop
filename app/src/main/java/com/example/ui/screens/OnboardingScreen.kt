package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MaildropThemeExtras
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private class HeroShapeBody(
    val id: Int,
    val label: String?,
    val icon: ImageVector?,
    val widthDp: Dp,
    val heightDp: Dp,
    val cornerPercent: Int,
    val isSolidDark: Boolean,
    val initialXFraction: Float,
    val spawnDelaySec: Float,
    val initialRotation: Float
) {
    var xPx by mutableFloatStateOf(0f)
    var yPx by mutableFloatStateOf(-240f)
    var vx: Float = 0f
    var vy: Float = 0f
    var rotation by mutableFloatStateOf(initialRotation)
    var vRot: Float = 0f
    var spawned by mutableStateOf(false)
    var isDragging by mutableStateOf(false)

    fun reset() {
        xPx = 0f
        yPx = -240f
        vx = 0f
        vy = 0f
        rotation = initialRotation
        vRot = 0f
        spawned = false
        isDragging = false
    }
}

/**
 * Single Apple-style monochrome Onboarding screen featuring a native Jetpack Compose
 * implementation of Kokonut UI's `shape-hero` (BG-03):
 * Tactile rounded pills & icons drop down with gravity, bounce, pile cleanly,
 * and can be grabbed, dragged, and flicked/thrown with real physics.
 */
@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaildropThemeExtras.colors.isDark
    val canvasColor = MaterialTheme.colorScheme.background
    val hairline = MaildropThemeExtras.colors.hairline

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(canvasColor)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.7.dp, hairline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mail,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "MAILDROP",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.6.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Text(
                    text = "Private mail,\nmade effortless.",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 36.sp,
                        lineHeight = 40.sp,
                        letterSpacing = (-1.1).sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Create disposable inboxes, copy OTP codes, and keep your real email calm.",
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                    color = MaildropThemeExtras.colors.mutedText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }

            ShapeHeroPhysicsStage(
                isDark = isDark,
                hairline = hairline,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 500.dp)
                    .padding(vertical = 10.dp)
            )

            Text(
                text = "Drag & toss the shapes • Tap background to drop again",
                style = MaterialTheme.typography.labelSmall,
                color = MaildropThemeExtras.colors.subtleText,
                modifier = Modifier.padding(bottom = 14.dp)
            )

            Button(
                onClick = onFinish,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.onBackground,
                    contentColor = MaterialTheme.colorScheme.background
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .height(56.dp)
                    .testTag("onboarding_get_started_button")
            ) {
                Text(
                    text = "Get Started",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ShapeHeroPhysicsStage(
    isDark: Boolean,
    hairline: Color,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var dropCycle by remember { mutableIntStateOf(0) }

    val bodies = remember {
        listOf(
            HeroShapeBody(0, "Temp Inbox", Icons.Rounded.Mail, 146.dp, 54.dp, 50, true, 0.16f, 0.06f, -8f),
            HeroShapeBody(1, "OTP Ready", Icons.Rounded.Key, 134.dp, 50.dp, 50, false, 0.78f, 0.18f, 7f),
            HeroShapeBody(2, null, Icons.Rounded.Shield, 66.dp, 66.dp, 34, true, 0.48f, 0.28f, -12f),
            HeroShapeBody(3, "No Trackers", Icons.Rounded.Lock, 142.dp, 50.dp, 50, false, 0.22f, 0.40f, 9f),
            HeroShapeBody(4, "+Aliases", Icons.Rounded.AlternateEmail, 128.dp, 50.dp, 50, true, 0.74f, 0.52f, -5f),
            HeroShapeBody(5, null, Icons.Rounded.Timer, 60.dp, 60.dp, 50, false, 0.44f, 0.64f, 14f),
            HeroShapeBody(6, "Offline Cache", null, 138.dp, 48.dp, 50, false, 0.56f, 0.76f, -4f)
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .clipToBounds()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { dropCycle++ }
            )
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        LaunchedEffect(widthPx, heightPx, dropCycle) {
            if (widthPx <= 0f || heightPx <= 0f) return@LaunchedEffect
            bodies.forEach { it.reset() }

            val gravity = with(density) { 1750.dp.toPx() }
            var elapsed = 0f
            var lastNanos = withFrameNanos { it }

            while (true) {
                val nowNanos = withFrameNanos { it }
                val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.032f)
                lastNanos = nowNanos
                elapsed += dt

                for (body in bodies) {
                    val bw = with(density) { body.widthDp.toPx() }
                    val bh = with(density) { body.heightDp.toPx() }

                    if (!body.spawned && elapsed >= body.spawnDelaySec) {
                        body.spawned = true
                        body.xPx = ((widthPx - bw).coerceAtLeast(0f)) * body.initialXFraction
                        body.yPx = -bh * 0.45f
                        body.vx = (if (body.id % 2 == 0) 1f else -1f) * with(density) { 55.dp.toPx() }
                        body.vy = with(density) { 110.dp.toPx() }
                        body.vRot = (if (body.id % 2 == 0) 1f else -1f) * 42f
                    }

                    if (body.spawned && !body.isDragging) {
                        body.vy += gravity * dt
                        body.xPx += body.vx * dt
                        body.yPx += body.vy * dt
                        body.rotation += body.vRot * dt

                        val floorY = (heightPx - bh).coerceAtLeast(0f)
                        if (body.yPx >= floorY) {
                            body.yPx = floorY
                            if (abs(body.vy) > with(density) { 60.dp.toPx() }) {
                                body.vy = -body.vy * 0.44f
                            } else {
                                body.vy = 0f
                            }
                            body.vx *= 0.90f
                            body.vRot *= 0.84f
                        }

                        if (body.yPx < 0f && body.vy < 0f) {
                            body.yPx = 0f
                            body.vy = abs(body.vy) * 0.55f
                        }

                        val maxX = (widthPx - bw).coerceAtLeast(0f)
                        if (body.xPx < 0f) {
                            body.xPx = 0f
                            body.vx = abs(body.vx) * 0.58f
                            body.vRot = -body.vRot * 0.6f
                        } else if (body.xPx > maxX) {
                            body.xPx = maxX
                            body.vx = -abs(body.vx) * 0.58f
                            body.vRot = -body.vRot * 0.6f
                        }
                    }
                }

                // Pairwise separation once inside visible stage so shapes pile nicely
                for (i in bodies.indices) {
                    val a = bodies[i]
                    if (!a.spawned || a.yPx < 0f) continue
                    val aw = with(density) { a.widthDp.toPx() }
                    val ah = with(density) { a.heightDp.toPx() }
                    val acx = a.xPx + aw * 0.5f
                    val acy = a.yPx + ah * 0.5f

                    for (j in i + 1 until bodies.size) {
                        val b = bodies[j]
                        if (!b.spawned || b.yPx < 0f) continue
                        val bw = with(density) { b.widthDp.toPx() }
                        val bh = with(density) { b.heightDp.toPx() }
                        val bcx = b.xPx + bw * 0.5f
                        val bcy = b.yPx + bh * 0.5f

                        val dx = bcx - acx
                        val dy = bcy - acy
                        val overlapX = (aw + bw) * 0.45f - abs(dx)
                        val overlapY = (ah + bh) * 0.45f - abs(dy)

                        if (overlapX > 0f && overlapY > 0f) {
                            if (overlapY < overlapX) {
                                val sign = if (dy >= 0f) 1f else -1f
                                val push = overlapY * 0.46f
                                if (!a.isDragging) a.yPx -= sign * push
                                if (!b.isDragging) b.yPx += sign * push
                                if (!a.isDragging && sign > 0f && a.vy > 0f) a.vy *= 0.45f
                                if (!b.isDragging && sign < 0f && b.vy > 0f) b.vy *= 0.45f
                            } else {
                                val sign = if (dx >= 0f) 1f else -1f
                                val push = overlapX * 0.46f
                                if (!a.isDragging) a.xPx -= sign * push
                                if (!b.isDragging) b.xPx += sign * push
                                val avgVx = (a.vx + b.vx) * 0.5f
                                if (!a.isDragging) a.vx = avgVx - sign * 10f
                                if (!b.isDragging) b.vx = avgVx + sign * 10f
                            }
                            a.xPx = a.xPx.coerceIn(0f, (widthPx - aw).coerceAtLeast(0f))
                            b.xPx = b.xPx.coerceIn(0f, (widthPx - bw).coerceAtLeast(0f))
                            a.yPx = a.yPx.coerceIn(0f, (heightPx - ah).coerceAtLeast(0f))
                            b.yPx = b.yPx.coerceIn(0f, (heightPx - bh).coerceAtLeast(0f))
                        }
                    }
                }
            }
        }

        // Subtle curved decorative rings for Apple studio depth
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = if (isDark) 0.08f else 0.06f }
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground),
                modifier = Modifier
                    .size(260.dp)
                    .align(Alignment.Center)
            ) {}
            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground),
                modifier = Modifier
                    .size(160.dp)
                    .align(Alignment.Center)
            ) {}
        }

        bodies.forEach { body ->
            if (!body.spawned) return@forEach
            val bg = if (body.isSolidDark) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surface
            val fg = if (body.isSolidDark) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface
            val bw = with(density) { body.widthDp.toPx() }
            val bh = with(density) { body.heightDp.toPx() }

            Surface(
                shape = RoundedCornerShape(percent = body.cornerPercent),
                color = bg,
                border = BorderStroke(
                    width = 0.8.dp,
                    color = if (body.isSolidDark) bg else hairline
                ),
                shadowElevation = if (isDark) 0.dp else 10.dp,
                modifier = Modifier
                    .offset { IntOffset(body.xPx.roundToInt(), body.yPx.roundToInt()) }
                    .size(width = body.widthDp, height = body.heightDp)
                    .graphicsLayer {
                        rotationZ = body.rotation
                        scaleX = if (body.isDragging) 1.08f else 1f
                        scaleY = if (body.isDragging) 1.08f else 1f
                    }
                    .pointerInput(body.id, widthPx, heightPx) {
                        val tracker = VelocityTracker()
                        detectDragGestures(
                            onDragStart = {
                                body.isDragging = true
                                body.vx = 0f
                                body.vy = 0f
                                body.vRot = 0f
                                tracker.resetTracking()
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                tracker.addPosition(change.uptimeMillis, change.position)
                                val rad = body.rotation * (PI / 180.0).toFloat()
                                val rx = dragAmount.x * cos(rad) - dragAmount.y * sin(rad)
                                val ry = dragAmount.x * sin(rad) + dragAmount.y * cos(rad)
                                body.xPx = (body.xPx + rx).coerceIn(0f, (widthPx - bw).coerceAtLeast(0f))
                                body.yPx = (body.yPx + ry).coerceIn(0f, (heightPx - bh).coerceAtLeast(0f))
                            },
                            onDragEnd = {
                                body.isDragging = false
                                val velocity = tracker.calculateVelocity()
                                body.vx = velocity.x.coerceIn(-2400f, 2400f)
                                body.vy = velocity.y.coerceIn(-2400f, 2400f)
                                body.vRot = (body.vx * 0.06f).coerceIn(-160f, 160f)
                            },
                            onDragCancel = {
                                body.isDragging = false
                            }
                        )
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (body.icon != null) {
                        Icon(
                            imageVector = body.icon,
                            contentDescription = body.label ?: "Maildrop feature",
                            tint = fg,
                            modifier = Modifier.size(if (body.label == null) 26.dp else 18.dp)
                        )
                    }
                    if (body.icon != null && body.label != null) {
                        Spacer(modifier = Modifier.width(7.dp))
                    }
                    if (body.label != null) {
                        Text(
                            text = body.label,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = fg,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
