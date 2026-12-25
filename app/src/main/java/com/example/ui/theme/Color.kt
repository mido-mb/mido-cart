package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Light Blue & Dark Blue Signature Palette for محفظة ميدو
val MidoSkyBlue = Color(0xFF0EA5E9)
val MidoSkyLight = Color(0xFF38BDF8)
val MidoCyanGlow = Color(0xFF7DD3FC)
val MidoDeepBlue = Color(0xFF0B3C7A)
val MidoRoyalNavy = Color(0xFF082F5E)
val MidoMidnight = Color(0xFF06162D)
val MidoAbyss = Color(0xFF040E1D)

// Light Mode Surfaces
val LightBg = Color(0xFFF1F7FD)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE3EFFB)
val LightOnBg = Color(0xFF0A1D37)
val LightOnSurfaceMuted = Color(0xFF4B6482)
val LightOutline = Color(0xFFBDD5EE)

// Dark Mode Surfaces
val DarkBg = Color(0xFF061224)
val DarkSurface = Color(0xFF0D203B)
val DarkSurfaceVariant = Color(0xFF152E52)
val DarkOnBg = Color(0xFFEAF4FF)
val DarkOnSurfaceMuted = Color(0xFF94B4D8)
val DarkOutline = Color(0xFF23436E)

// Semantic Accents
val MidoSuccessGreen = Color(0xFF10B981)
val MidoWarningAmber = Color(0xFFF59E0B)
val MidoGold = Color(0xFFFACC15)
val MidoGoldDeep = Color(0xFFD97706)
val MidoGoldLight = Color(0xFFFEF08A)
val MidoErrorRed = Color(0xFFEF4444)
val MidoStampRed = Color(0xFFDC2626)

// Card Theme Palette Definition
data class MidoCardVisuals(
    val gradientStart: Color,
    val gradientMiddle: Color,
    val gradientEnd: Color,
    val accent: Color,
    val contentColor: Color,
    val shimmerColor: Color
)

fun cardVisualsForTheme(themeId: String): MidoCardVisuals = when (themeId) {
    "glacier_sky" -> MidoCardVisuals(
        gradientStart = Color(0xFFBAE6FD),
        gradientMiddle = Color(0xFF38BDF8),
        gradientEnd = Color(0xFF0284C7),
        accent = Color(0xFFE0F2FE),
        contentColor = Color(0xFF052447),
        shimmerColor = Color(0xFFFFFFFF)
    )
    "midnight_sapphire" -> MidoCardVisuals(
        gradientStart = Color(0xFF172554),
        gradientMiddle = Color(0xFF0F172A),
        gradientEnd = Color(0xFF1E3A8A),
        accent = Color(0xFF60A5FA),
        contentColor = Color(0xFFF0F9FF),
        shimmerColor = Color(0xFF93C5FD)
    )
    "ocean_aurora" -> MidoCardVisuals(
        gradientStart = Color(0xFF0C4A6E),
        gradientMiddle = Color(0xFF0891B2),
        gradientEnd = Color(0xFF2DD4BF),
        accent = Color(0xFFCCFBF1),
        contentColor = Color(0xFFFFFFFF),
        shimmerColor = Color(0xFF99F6E4)
    )
    "mido_gold" -> MidoCardVisuals(
        gradientStart = Color(0xFFFDE047),
        gradientMiddle = Color(0xFFEAB308),
        gradientEnd = Color(0xFFA16207),
        accent = Color(0xFFFEF9C3),
        contentColor = Color(0xFF271702),
        shimmerColor = Color(0xFFFFFBEB)
    )
    else -> MidoCardVisuals( // royal_blue default
        gradientStart = Color(0xFF0EA5E9),
        gradientMiddle = Color(0xFF0B3C7A),
        gradientEnd = Color(0xFF07234B),
        accent = Color(0xFF7DD3FC),
        contentColor = Color(0xFFFFFFFF),
        shimmerColor = Color(0xFFBAE6FD)
    )
}
