package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class MaildropExtras(
    val shieldGreen: Color,
    val shieldGreenContainer: Color,
    val amberWarning: Color,
    val amberContainer: Color,
    val destructiveContainer: Color,
    val hairline: Color,
    val mutedText: Color,
    val subtleText: Color,
    val isDark: Boolean
)

val LocalMaildropExtras = staticCompositionLocalOf {
    MaildropExtras(
        shieldGreen = ShieldGreenLight,
        shieldGreenContainer = ShieldGreenContainerLight,
        amberWarning = AmberWarningLight,
        amberContainer = AmberContainerLight,
        destructiveContainer = DestructiveContainerLight,
        hairline = LightHairline,
        mutedText = LightInkSecondary,
        subtleText = LightInkTertiary,
        isDark = false
    )
}

private val LightColors = lightColorScheme(
    primary = MonoPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = MonoPrimaryContainerLight,
    onPrimaryContainer = MonoOnPrimaryContainerLight,
    secondary = ShieldGreenLight,
    onSecondary = Color.White,
    secondaryContainer = ShieldGreenContainerLight,
    onSecondaryContainer = MonoPrimaryLight,
    tertiary = AmberWarningLight,
    onTertiary = Color.White,
    background = LightCanvas,
    onBackground = LightInkPrimary,
    surface = LightSurface,
    onSurface = LightInkPrimary,
    surfaceVariant = LightSurfaceSecondary,
    onSurfaceVariant = LightInkSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceSecondary,
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = LightSurfaceVariant,
    outline = LightHairline,
    outlineVariant = LightHairline,
    error = DestructiveRedLight,
    onError = Color.White,
    errorContainer = DestructiveContainerLight,
    onErrorContainer = Color(0xFF7D140E)
)

private val DarkColors = darkColorScheme(
    primary = MonoPrimaryDark,
    onPrimary = Color.Black,
    primaryContainer = MonoPrimaryContainerDark,
    onPrimaryContainer = MonoOnPrimaryContainerDark,
    secondary = ShieldGreenDark,
    onSecondary = Color.Black,
    secondaryContainer = ShieldGreenContainerDark,
    onSecondaryContainer = Color.White,
    tertiary = AmberWarningDark,
    onTertiary = Color.Black,
    background = DarkCanvas,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceSecondary,
    onSurfaceVariant = DarkInkSecondary,
    surfaceContainerLowest = DarkCanvas,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceSecondary,
    surfaceContainerHighest = DarkSurfaceVariant,
    outline = DarkHairline,
    outlineVariant = DarkSurfaceVariant,
    error = DestructiveRedDark,
    onError = Color.White,
    errorContainer = DestructiveContainerDark,
    onErrorContainer = Color(0xFFFFB4AE)
)

val MaildropShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

enum class ThemePreference {
    SYSTEM, LIGHT, DARK
}

@Composable
private fun animateThemeColor(target: Color, label: String): Color =
    animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = label
    ).value

@Composable
private fun animatedColorScheme(target: ColorScheme): ColorScheme = target.copy(
    primary = animateThemeColor(target.primary, "primary"),
    onPrimary = animateThemeColor(target.onPrimary, "onPrimary"),
    primaryContainer = animateThemeColor(target.primaryContainer, "primaryContainer"),
    onPrimaryContainer = animateThemeColor(target.onPrimaryContainer, "onPrimaryContainer"),
    secondary = animateThemeColor(target.secondary, "secondary"),
    onSecondary = animateThemeColor(target.onSecondary, "onSecondary"),
    secondaryContainer = animateThemeColor(target.secondaryContainer, "secondaryContainer"),
    onSecondaryContainer = animateThemeColor(target.onSecondaryContainer, "onSecondaryContainer"),
    background = animateThemeColor(target.background, "background"),
    onBackground = animateThemeColor(target.onBackground, "onBackground"),
    surface = animateThemeColor(target.surface, "surface"),
    onSurface = animateThemeColor(target.onSurface, "onSurface"),
    surfaceVariant = animateThemeColor(target.surfaceVariant, "surfaceVariant"),
    onSurfaceVariant = animateThemeColor(target.onSurfaceVariant, "onSurfaceVariant"),
    surfaceContainerLowest = animateThemeColor(target.surfaceContainerLowest, "surfaceLowest"),
    surfaceContainerLow = animateThemeColor(target.surfaceContainerLow, "surfaceLow"),
    surfaceContainer = animateThemeColor(target.surfaceContainer, "surfaceContainer"),
    surfaceContainerHigh = animateThemeColor(target.surfaceContainerHigh, "surfaceHigh"),
    surfaceContainerHighest = animateThemeColor(target.surfaceContainerHighest, "surfaceHighest"),
    outline = animateThemeColor(target.outline, "outline"),
    outlineVariant = animateThemeColor(target.outlineVariant, "outlineVariant"),
    error = animateThemeColor(target.error, "error"),
    errorContainer = animateThemeColor(target.errorContainer, "errorContainer"),
    onErrorContainer = animateThemeColor(target.onErrorContainer, "onErrorContainer")
)

@Composable
fun MaildropTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    val colorScheme = animatedColorScheme(if (darkTheme) DarkColors else LightColors)
    val targetExtras = if (darkTheme) {
        MaildropExtras(
            shieldGreen = ShieldGreenDark,
            shieldGreenContainer = ShieldGreenContainerDark,
            amberWarning = AmberWarningDark,
            amberContainer = AmberContainerDark,
            destructiveContainer = DestructiveContainerDark,
            hairline = DarkHairline,
            mutedText = DarkInkSecondary,
            subtleText = DarkInkTertiary,
            isDark = true
        )
    } else {
        MaildropExtras(
            shieldGreen = ShieldGreenLight,
            shieldGreenContainer = ShieldGreenContainerLight,
            amberWarning = AmberWarningLight,
            amberContainer = AmberContainerLight,
            destructiveContainer = DestructiveContainerLight,
            hairline = LightHairline,
            mutedText = LightInkSecondary,
            subtleText = LightInkTertiary,
            isDark = false
        )
    }

    val extras = MaildropExtras(
        shieldGreen = animateThemeColor(targetExtras.shieldGreen, "shieldGreen"),
        shieldGreenContainer = animateThemeColor(targetExtras.shieldGreenContainer, "shieldGreenContainer"),
        amberWarning = animateThemeColor(targetExtras.amberWarning, "amberWarning"),
        amberContainer = animateThemeColor(targetExtras.amberContainer, "amberContainer"),
        destructiveContainer = animateThemeColor(targetExtras.destructiveContainer, "destructiveContainer"),
        hairline = animateThemeColor(targetExtras.hairline, "hairline"),
        mutedText = animateThemeColor(targetExtras.mutedText, "mutedText"),
        subtleText = animateThemeColor(targetExtras.subtleText, "subtleText"),
        isDark = darkTheme
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalMaildropExtras provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = MaildropShapes,
            content = content
        )
    }
}

object MaildropThemeExtras {
    val colors: MaildropExtras
        @Composable get() = LocalMaildropExtras.current
}
