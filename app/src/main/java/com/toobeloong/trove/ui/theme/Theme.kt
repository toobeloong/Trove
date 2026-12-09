package com.toobeloong.trove.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

enum class ThemeMode { SYSTEM, LIGHT, DARK }

object AppTheme {
    val colors: WardrobeColors
        @Composable
        @ReadOnlyComposable
        get() = LocalWardrobeColors.current

    val isDark: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalWardrobeDark.current
}

val LocalWardrobeDark = staticCompositionLocalOf { false }

private fun wardrobeColorScheme(c: WardrobeColors, dark: Boolean): androidx.compose.material3.ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = c.accent,
        onPrimary = c.onAccent,
        primaryContainer = c.accentSoft,
        onPrimaryContainer = c.ink,
        inversePrimary = if (dark) LightWardrobeColors.accent else DarkWardrobeColors.accent,
        secondary = c.ink,
        onSecondary = c.card,
        secondaryContainer = c.fill,
        onSecondaryContainer = c.ink,
        tertiary = c.secondary,
        onTertiary = c.card,
        tertiaryContainer = c.fill,
        onTertiaryContainer = c.ink,
        background = c.canvas,
        onBackground = c.ink,
        surface = c.card,
        onSurface = c.ink,
        surfaceVariant = c.fill,
        onSurfaceVariant = c.secondary,
        surfaceTint = c.accent,
        inverseSurface = if (dark) Color(0xFFF5F5F7) else Color(0xFF1D1D1F),
        inverseOnSurface = if (dark) Color(0xFF1D1D1F) else Color(0xFFF5F5F7),
        error = c.rose,
        onError = Color.White,
        errorContainer = c.roseSoft,
        onErrorContainer = c.rose,
        outline = c.tertiary,
        outlineVariant = c.hairline,
        scrim = Color(0xFF000000),
        surfaceBright = if (dark) Color(0xFF2C2C2E) else c.card,
        surfaceDim = if (dark) Color(0xFF000000) else Color(0xFFE8E8ED),
        surfaceContainerLowest = if (dark) Color(0xFF000000) else Color(0xFFFFFFFF),
        surfaceContainerLow = if (dark) Color(0xFF141416) else Color(0xFFFBFBFD),
        surfaceContainer = c.card,
        surfaceContainerHigh = if (dark) Color(0xFF242426) else Color(0xFFF0F0F3),
        surfaceContainerHighest = if (dark) Color(0xFF2C2C2E) else Color(0xFFE8E8ED)
    )
}

private val AppTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-1.0).sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.4).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.2.sp
    )
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun WardrobeTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val targetColors = if (darkTheme) DarkWardrobeColors else LightWardrobeColors
    val colors = animateWardrobeColors(targetColors)
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context.findActivity() ?: return@SideEffect
            WindowCompat.getInsetsController(activity.window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalWardrobeColors provides colors,
        LocalWardrobeDark provides darkTheme
    ) {
        MaterialTheme(
            colorScheme = wardrobeColorScheme(colors, darkTheme),
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}

@Composable
private fun animateWardrobeColors(target: WardrobeColors): WardrobeColors {
    val spec = tween<Color>(durationMillis = 320)
    return WardrobeColors(
        canvas = animateColorAsState(target.canvas, animationSpec = spec, label = "canvas").value,
        canvasTop = animateColorAsState(target.canvasTop, animationSpec = spec, label = "canvasTop").value,
        card = animateColorAsState(target.card, animationSpec = spec, label = "card").value,
        controlThumb = animateColorAsState(target.controlThumb, animationSpec = spec, label = "controlThumb").value,
        fill = animateColorAsState(target.fill, animationSpec = spec, label = "fill").value,
        fillStrong = animateColorAsState(target.fillStrong, animationSpec = spec, label = "fillStrong").value,
        ink = animateColorAsState(target.ink, animationSpec = spec, label = "ink").value,
        secondary = animateColorAsState(target.secondary, animationSpec = spec, label = "secondary").value,
        tertiary = animateColorAsState(target.tertiary, animationSpec = spec, label = "tertiary").value,
        hairline = animateColorAsState(target.hairline, animationSpec = spec, label = "hairline").value,
        accent = animateColorAsState(target.accent, animationSpec = spec, label = "accent").value,
        accentSoft = animateColorAsState(target.accentSoft, animationSpec = spec, label = "accentSoft").value,
        onAccent = animateColorAsState(target.onAccent, animationSpec = spec, label = "onAccent").value,
        rose = animateColorAsState(target.rose, animationSpec = spec, label = "rose").value,
        roseSoft = animateColorAsState(target.roseSoft, animationSpec = spec, label = "roseSoft").value,
        gold = animateColorAsState(target.gold, animationSpec = spec, label = "gold").value,
        green = animateColorAsState(target.green, animationSpec = spec, label = "green").value,
        greenSoft = animateColorAsState(target.greenSoft, animationSpec = spec, label = "greenSoft").value,
        toastBackground = animateColorAsState(target.toastBackground, animationSpec = spec, label = "toastBackground").value,
        toastText = animateColorAsState(target.toastText, animationSpec = spec, label = "toastText").value
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
