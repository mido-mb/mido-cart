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
val LightSurface = Color(0xB3FFFFFF)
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

fun cardVisualsForTheme(themeId: String): MidoCardVisuals {
    CardPaletteLibrary.visualsForGeneratedTheme(themeId)?.let { return it }
    return when (themeId) {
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
            contentColor = Color.White,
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
        "emerald_forest" -> MidoCardVisuals(Color(0xFF064E3B), Color(0xFF059669), Color(0xFF34D399), Color(0xFFA7F3D0), Color.White, Color(0xFF6EE7B7))
        "sunset_coral" -> MidoCardVisuals(Color(0xFFFB923C), Color(0xFFF43F5E), Color(0xFF881337), Color(0xFFFFE4E6), Color.White, Color(0xFFFDBA74))
        "violet_nebula" -> MidoCardVisuals(Color(0xFF4C1D95), Color(0xFF7C3AED), Color(0xFFC026D3), Color(0xFFE9D5FF), Color.White, Color(0xFFD8B4FE))
        "rose_quartz" -> MidoCardVisuals(Color(0xFFFBCFE8), Color(0xFFF472B6), Color(0xFFBE185D), Color(0xFFFFF1F2), Color(0xFF500724), Color.White)
        "crimson_ruby" -> MidoCardVisuals(Color(0xFF7F1D1D), Color(0xFFDC2626), Color(0xFF991B1B), Color(0xFFFECACA), Color.White, Color(0xFFF87171))
        "amber_desert" -> MidoCardVisuals(Color(0xFFFDE68A), Color(0xFFF59E0B), Color(0xFFB45309), Color(0xFFFEF3C7), Color(0xFF451A03), Color(0xFFFFFBEB))
        "turquoise_lagoon" -> MidoCardVisuals(Color(0xFF134E4A), Color(0xFF14B8A6), Color(0xFF22D3EE), Color(0xFFCCFBF1), Color.White, Color(0xFF99F6E4))
        "mint_fresh" -> MidoCardVisuals(Color(0xFFA7F3D0), Color(0xFF6EE7B7), Color(0xFF10B981), Color(0xFFD1FAE5), Color(0xFF064E3B), Color.White)
        "carbon_black" -> MidoCardVisuals(Color(0xFF111827), Color(0xFF374151), Color(0xFF000000), Color(0xFF9CA3AF), Color(0xFFF9FAFB), Color(0xFFD1D5DB))
        "silver_platinum" -> MidoCardVisuals(Color(0xFFF8FAFC), Color(0xFFCBD5E1), Color(0xFF64748B), Color.White, Color(0xFF0F172A), Color(0xFFE2E8F0))
        "algeria_green" -> MidoCardVisuals(Color(0xFF004D2B), Color(0xFF007A3D), Color(0xFF0B3D2E), Color.White, Color.White, Color(0xFFF87171))
        "neon_cyber" -> MidoCardVisuals(Color(0xFF0F0C29), Color(0xFF7B2FFF), Color(0xFFFF00E5), Color(0xFF00F5FF), Color.White, Color(0xFF00F5FF))
        "galaxy_purple" -> MidoCardVisuals(Color(0xFF1E1B4B), Color(0xFF6D28D9), Color(0xFFDB2777), Color(0xFFC4B5FD), Color.White, Color(0xFFF0ABFC))
        "diamond_ice" -> MidoCardVisuals(Color(0xFFE0F2FE), Color(0xFFA5F3FC), Color(0xFF818CF8), Color.White, Color(0xFF1E1B4B), Color.White)
        "obsidian_gold" -> MidoCardVisuals(Color(0xFF000000), Color(0xFF1C1917), Color(0xFF78350F), Color(0xFFF59E0B), Color(0xFFFEF3C7), Color(0xFFFDE68A))
        else -> MidoCardVisuals( // royal_blue default
            gradientStart = Color(0xFF0EA5E9),
            gradientMiddle = Color(0xFF0B3C7A),
            gradientEnd = Color(0xFF07234B),
            accent = Color(0xFF7DD3FC),
            contentColor = Color.White,
            shimmerColor = Color(0xFFBAE6FD)
        )
    }
}

// Glassy transparent surfaces + modern gradients
val GlassDark = Color(0x8C1C2742)
val GlassLight = Color(0x99FFFFFF)
val GlassBorder = Color(0x66FFFFFF)
