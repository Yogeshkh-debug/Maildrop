package com.example.ui.screens

import android.graphics.Matrix
import android.graphics.SweepGradient
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.Image
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

private const val MIN_SPLASH_DURATION_MS = 6200L

/**
 * Continuous Apple superellipse squircle (exponent 3.8) for the Maildrop emblem.
 */
private class AppleRoundedSquircle(private val exponent: Double = 3.8) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline = Outline.Generic(buildRoundedSquircle(size, exponent))
}

private fun buildRoundedSquircle(size: Size, exponent: Double = 3.8): Path {
    val path = Path()
    val halfW = size.width / 2f
    val halfH = size.height / 2f
    val p = 2.0 / exponent
    val steps = 144

    for (i in 0..steps) {
        val theta = (2.0 * PI * i) / steps
        val cosT = cos(theta)
        val sinT = sin(theta)
        val x = halfW + (halfW * sign(cosT) * abs(cosT).pow(p)).toFloat()
        val y = halfH + (halfH * sign(sinT) * abs(sinT).pow(p)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

@Composable
fun SplashScreen(
    isReady: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Pure black-and-white monochrome Apple keynote studio canvas
    val canvasColor = Color(0xFF000000)
    val inkPrimary = Color(0xFFFFFFFF)
    val inkMuted = Color(0xFFA1A1AA)

    val appleEaseOut = remember { CubicBezierEasing(0.16f, 1f, 0.3f, 1f) }
    val haloProgress = remember { Animatable(0f) }
    val badgeScale = remember { Animatable(0.32f) }
    val badgeAlpha = remember { Animatable(0.15f) }
    val badgeOffsetY = remember { Animatable(48f) }
    val badgeTiltX = remember { Animatable(28f) }
    val badgeSpinY = remember { Animatable(-90f) }
    val rippleProgress = remember { Animatable(0f) }
    val secondRippleProgress = remember { Animatable(0f) }
    val markStrokeProgress = remember { Animatable(0f) }
    val markFillProgress = remember { Animatable(0f) }
    val flapFoldProgress = remember { Animatable(0f) }
    val titleProgress = remember { Animatable(0f) }
    val subtitleProgress = remember { Animatable(0f) }

    // Continuous living motion across the entire 6.2s splash:
    // orbiting silver rim, repeating glass sheen sweep, 3D float sway, and rotating orbital halo
    val ambient = rememberInfiniteTransition(label = "splash_ambient")
    val rimAngle by ambient.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rim_angle"
    )
    val floatPhase by ambient.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "float_phase"
    )
    val continuousSheen by ambient.animateFloat(
        initialValue = -0.7f,
        targetValue = 1.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "continuous_sheen"
    )

    var minTimeElapsed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // Phase 1 (0.0s - 1.4s): Apple squircle flips & springs into 3D position immediately
        launch {
            haloProgress.animateTo(1f, tween(durationMillis = 1400, easing = appleEaseOut))
        }
        launch {
            badgeAlpha.animateTo(1f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
        }
        launch {
            badgeScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessLow)
            )
        }
        launch {
            badgeOffsetY.animateTo(0f, tween(durationMillis = 950, easing = appleEaseOut))
        }
        launch {
            badgeTiltX.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessLow)
            )
        }
        launch {
            badgeSpinY.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow)
            )
        }

        // Phase 2 (0.65s - 2.6s): Silver outline draws, fills luminous pearl white, flap folds + double ripple
        launch {
            delay(650L)
            markStrokeProgress.animateTo(1f, tween(durationMillis = 1150, easing = appleEaseOut))
        }
        launch {
            delay(1550L)
            markFillProgress.animateTo(1f, tween(durationMillis = 600, easing = FastOutSlowInEasing))
        }
        launch {
            delay(1650L)
            flapFoldProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        launch {
            delay(1750L)
            rippleProgress.animateTo(1f, tween(durationMillis = 1700, easing = appleEaseOut))
        }
        launch {
            delay(3600L)
            secondRippleProgress.animateTo(1f, tween(durationMillis = 1800, easing = appleEaseOut))
        }

        // Phase 3 (2.1s - 3.6s): Crisp wordmark & tagline settle smoothly
        launch {
            delay(2100L)
            titleProgress.animateTo(1f, tween(durationMillis = 850, easing = appleEaseOut))
        }
        launch {
            delay(2750L)
            subtitleProgress.animateTo(1f, tween(durationMillis = 800, easing = appleEaseOut))
        }

        delay(MIN_SPLASH_DURATION_MS)
        minTimeElapsed = true
    }

    LaunchedEffect(minTimeElapsed, isReady) {
        if (minTimeElapsed && isReady) {
            delay(180L)
            onFinished()
        }
    }

    val squircleShape = remember { AppleRoundedSquircle(exponent = 3.8) }
    val breathLift = sin(floatPhase) * 6.5f
    val pulseScale = 1f + sin(floatPhase) * 0.026f
    val gentleSwayY = cos(floatPhase) * 7.5f
    val gentleTiltX = sin(floatPhase) * 3.5f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(canvasColor)
            .testTag("splash_screen")
    ) {
        // Monochrome studio halo, rotating orbital arcs, and kinetic pulse shockwaves
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.44f)
            val breath = 1f + sin(floatPhase) * 0.055f
            val maxR = size.minDimension * 0.76f * (0.60f + 0.40f * haloProgress.value) * breath

            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to Color.White.copy(alpha = 0.16f * haloProgress.value),
                        0.46f to Color.White.copy(alpha = 0.05f * haloProgress.value),
                        1.00f to Color.Transparent
                    ),
                    center = center,
                    radius = maxR
                ),
                radius = maxR,
                center = center
            )

            // Concentric breathing studio rings
            listOf(0.25f, 0.37f, 0.51f).forEachIndexed { idx, factor ->
                val ringWave = 1f + sin(floatPhase - idx * 0.85f) * 0.03f
                val r = size.minDimension * factor * (0.85f + 0.15f * haloProgress.value) * ringWave
                drawCircle(
                    color = Color.White.copy(
                        alpha = 0.11f * (1f - idx * 0.25f) * haloProgress.value
                    ),
                    radius = r,
                    center = center,
                    style = Stroke(width = 0.9.dp.toPx())
                )
            }

            // Rotating dual orbital silver arcs around the emblem
            val orbitRadius = size.minDimension * 0.29f * (0.85f + 0.15f * haloProgress.value)
            val orbitRect = Rect(
                left = center.x - orbitRadius,
                top = center.y - orbitRadius,
                right = center.x + orbitRadius,
                bottom = center.y + orbitRadius
            )
            drawArc(
                color = Color.White.copy(alpha = 0.34f * haloProgress.value),
                startAngle = rimAngle,
                sweepAngle = 58f,
                useCenter = false,
                topLeft = orbitRect.topLeft,
                size = orbitRect.size,
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = Color.White.copy(alpha = 0.24f * haloProgress.value),
                startAngle = rimAngle + 180f,
                sweepAngle = 46f,
                useCenter = false,
                topLeft = orbitRect.topLeft,
                size = orbitRect.size,
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
            )

            // Expanding sonar pulse shockwaves
            listOf(rippleProgress.value, secondRippleProgress.value).forEach { rp ->
                if (rp in 0.01f..0.99f) {
                    val pulseR = size.minDimension * (0.18f + 0.44f * rp)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.42f * (1f - rp)),
                        radius = pulseR,
                        center = center,
                        style = Stroke(width = (2.4f * (1f - rp) + 0.4f).dp.toPx())
                    )
                }
            }
        }

        // Centered Hero Rounded Squircle Logo + Wordmark (no bottom sliding bar)
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(130.dp)
                    .graphicsLayer {
                        val s = badgeScale.value * pulseScale
                        scaleX = s
                        scaleY = s
                        alpha = badgeAlpha.value
                        translationY = (badgeOffsetY.value + breathLift) * density
                        rotationX = badgeTiltX.value + gentleTiltX
                        rotationY = badgeSpinY.value + gentleSwayY
                        cameraDistance = 14f * density
                    }
                    .shadow(
                        elevation = 32.dp,
                        shape = squircleShape,
                        ambientColor = Color.White.copy(alpha = 0.24f),
                        spotColor = Color.White.copy(alpha = 0.28f)
                    )
                    .clip(squircleShape)
                    .semantics { contentDescription = "Maildrop logo" }
            ) {
                AppleRoundedMailMark(
                    strokeProgress = markStrokeProgress.value,
                    fillProgress = markFillProgress.value,
                    flapFoldProgress = flapFoldProgress.value,
                    sheenProgress = continuousSheen,
                    rimAngle = rimAngle,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(30.dp))

            Text(
                text = "Maildrop",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 36.sp,
                    letterSpacing = (-1.3).sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = inkPrimary,
                modifier = Modifier.graphicsLayer {
                    val p = titleProgress.value
                    alpha = p
                    translationY = (1f - p) * 14f * density
                }
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Private by default.",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.5.sp,
                    letterSpacing = (-0.15).sp
                ),
                color = inkMuted,
                modifier = Modifier.graphicsLayer {
                    val p = subtitleProgress.value
                    alpha = p
                    translationY = (1f - p) * 10f * density
                }
            )
        }
    }
}

/**
 * Plush, rounded Apple SF Symbols-style Mail emblem inside a continuous squircle
 * with orbiting silver rim highlight, PathMeasure outline reveal, animated flap fold,
 * and continuous brushed-glass specular sheen sweep.
 */
@Composable
private fun AppleRoundedMailMark(
    strokeProgress: Float,
    fillProgress: Float,
    flapFoldProgress: Float,
    sheenProgress: Float,
    rimAngle: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val squircle = buildRoundedSquircle(size, exponent = 3.8)

        clipPath(squircle) {
            // Anodized obsidian housing gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF2D2D32),
                        0.45f to Color(0xFF121215),
                        1.00f to Color(0xFF050506)
                    )
                )
            )

            // Soft upper dome glass reflection
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.08f),
                    radius = w * 0.72f
                ),
                topLeft = Offset(-w * 0.18f, -h * 0.34f),
                size = Size(w * 1.36f, h * 0.78f)
            )

            // Generously rounded Apple-style Mail envelope geometry
            val envLeft = w * 0.22f
            val envRight = w * 0.78f
            val envTop = h * 0.31f
            val envBottom = h * 0.69f
            val envW = envRight - envLeft
            val envH = envBottom - envTop
            val cornerR = envW * 0.20f

            val envelopePath = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(envLeft, envTop, envRight, envBottom),
                        cornerRadius = CornerRadius(cornerR, cornerR)
                    )
                )
            }

            // Smooth rounded V-flap crease that folds gently down into place
            val flapTopY = envTop + envH * 0.12f
            val flapPeakY = flapTopY + envH * (0.44f * flapFoldProgress.coerceIn(0f, 1.15f))
            val flapPath = Path().apply {
                moveTo(envLeft + cornerR * 0.52f, flapTopY)
                quadraticTo(
                    w * 0.50f,
                    flapPeakY + envH * 0.08f * flapFoldProgress.coerceIn(0f, 1f),
                    envRight - cornerR * 0.52f,
                    flapTopY
                )
            }

            val staticFlapPath = Path().apply {
                moveTo(envLeft + cornerR * 0.52f, flapTopY)
                quadraticTo(
                    w * 0.50f,
                    envTop + envH * 0.64f,
                    envRight - cornerR * 0.52f,
                    flapTopY
                )
            }

            if (fillProgress > 0.01f) {
                drawPath(
                    path = envelopePath,
                    color = Color.White.copy(alpha = fillProgress * 0.98f)
                )
                drawPath(
                    path = flapPath,
                    color = Color(0xFF0E0E10).copy(alpha = fillProgress),
                    style = Stroke(
                        width = w * 0.044f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            // Precision PathMeasure outline draw-on reveal
            if (strokeProgress > 0.01f && fillProgress < 0.99f) {
                val strokeAlpha = (1f - fillProgress * 0.65f).coerceIn(0f, 1f)
                val strokeStyle = Stroke(
                    width = w * 0.038f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )

                val envMeasure = PathMeasure().apply { setPath(envelopePath, false) }
                val drawnEnv = Path()
                envMeasure.getSegment(0f, envMeasure.length * strokeProgress, drawnEnv, true)
                drawPath(
                    path = drawnEnv,
                    color = Color.White.copy(alpha = strokeAlpha),
                    style = strokeStyle
                )

                val flapDraw = ((strokeProgress - 0.30f) / 0.70f).coerceIn(0f, 1f)
                if (flapDraw > 0f) {
                    val flapMeasure = PathMeasure().apply { setPath(staticFlapPath, false) }
                    val drawnFlap = Path()
                    flapMeasure.getSegment(0f, flapMeasure.length * flapDraw, drawnFlap, true)
                    drawPath(
                        path = drawnFlap,
                        color = Color.White.copy(alpha = strokeAlpha),
                        style = strokeStyle
                    )
                }
            }

            // Continuous brushed-glass diagonal sheen sweep
            val sheenX = w * sheenProgress
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.28f),
                        Color.Transparent
                    ),
                    start = Offset(sheenX - w * 0.30f, 0f),
                    end = Offset(sheenX + w * 0.14f, h)
                )
            )
        }

        // Orbiting silver studio rim highlight around the rounded squircle perimeter
        val cx = w / 2f
        val cy = h / 2f
        val sweep = SweepGradient(
            cx,
            cy,
            intArrayOf(
                Color.White.copy(alpha = 0.14f).toArgb(),
                Color.White.copy(alpha = 0.80f).toArgb(),
                Color.White.copy(alpha = 0.14f).toArgb(),
                Color.White.copy(alpha = 0.62f).toArgb(),
                Color.White.copy(alpha = 0.14f).toArgb()
            ),
            floatArrayOf(0.00f, 0.22f, 0.50f, 0.76f, 1.00f)
        )
        sweep.setLocalMatrix(Matrix().apply { setRotate(rimAngle, cx, cy) })

        drawPath(
            path = squircle,
            brush = ShaderBrush(sweep),
            style = Stroke(width = 2.dp.toPx())
        )
    }
}
