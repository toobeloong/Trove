package com.toobeloong.trove.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class WardrobeColors(
    val canvas: Color,
    val canvasTop: Color,
    val card: Color,
    val controlThumb: Color,
    val fill: Color,
    val fillStrong: Color,
    val ink: Color,
    val secondary: Color,
    val tertiary: Color,
    val hairline: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val rose: Color,
    val roseSoft: Color,
    val gold: Color,
    val green: Color,
    val greenSoft: Color,
    val toastBackground: Color,
    val toastText: Color
)

val LightWardrobeColors = WardrobeColors(
    canvas = Color(0xFFF5F5F7),
    canvasTop = Color(0xFFFBFBFD),
    card = Color(0xFFFFFFFF),
    controlThumb = Color(0xFFFFFFFF),
    fill = Color(0x1F767680),
    fillStrong = Color(0x2E767680),
    ink = Color(0xFF1D1D1F),
    secondary = Color(0xFF6E6E73),
    tertiary = Color(0xFFAEAEB2),
    hairline = Color(0x1F3C3C43),
    accent = Color(0xFF0071E3),
    accentSoft = Color(0x1A0071E3),
    onAccent = Color(0xFFFFFFFF),
    rose = Color(0xFFE5484D),
    roseSoft = Color(0x1AE5484D),
    gold = Color(0xFFFF9F0A),
    green = Color(0xFF34C759),
    greenSoft = Color(0x1A34C759),
    toastBackground = Color(0xFF1D1D1F),
    toastText = Color(0xFFFFFFFF)
)

val DarkWardrobeColors = WardrobeColors(
    canvas = Color(0xFF000000),
    canvasTop = Color(0xFF0A0A0B),
    card = Color(0xFF1C1C1E),
    controlThumb = Color(0xFF48484A),
    fill = Color(0x3D767680),
    fillStrong = Color(0x52767680),
    ink = Color(0xFFF5F5F7),
    secondary = Color(0xFF98989D),
    tertiary = Color(0xFF636366),
    hairline = Color(0x3D545458),
    accent = Color(0xFF0A84FF),
    accentSoft = Color(0x330A84FF),
    onAccent = Color(0xFFFFFFFF),
    rose = Color(0xFFFF453A),
    roseSoft = Color(0x33FF453A),
    gold = Color(0xFFFFD60A),
    green = Color(0xFF30D158),
    greenSoft = Color(0x3330D158),
    toastBackground = Color(0xFF2C2C2E),
    toastText = Color(0xFFF5F5F7)
)

val LocalWardrobeColors = staticCompositionLocalOf { LightWardrobeColors }
