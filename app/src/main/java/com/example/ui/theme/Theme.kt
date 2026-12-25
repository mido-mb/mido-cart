package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val MidoLightColorScheme = lightColorScheme(
    primary = MidoDeepBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6EAFF),
    onPrimaryContainer = MidoRoyalNavy,
    secondary = MidoSkyBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF075985),
    tertiary = MidoGoldDeep,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    background = LightBg,
    onBackground = LightOnBg,
    surface = LightSurface,
    onSurface = LightOnBg,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightOutline,
    error = MidoErrorRed,
    onError = Color.White
)

private val MidoDarkColorScheme = darkColorScheme(
    primary = MidoSkyLight,
    onPrimary = MidoMidnight,
    primaryContainer = Color(0xFF103563),
    onPrimaryContainer = Color(0xFFD6EAFF),
    secondary = MidoSkyBlue,
    onSecondary = MidoMidnight,
    secondaryContainer = Color(0xFF0E3A5D),
    onSecondaryContainer = MidoCyanGlow,
    tertiary = MidoGold,
    onTertiary = Color(0xFF271702),
    tertiaryContainer = Color(0xFF423106),
    onTertiaryContainer = MidoGoldLight,
    background = DarkBg,
    onBackground = DarkOnBg,
    surface = DarkSurface,
    onSurface = DarkOnBg,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkOutline,
    error = Color(0xFFF87171),
    onError = Color(0xFF2C0B0E)
)

val MidoShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MidoWalletTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MidoDarkColorScheme else MidoLightColorScheme
    // Always enforce Arabic RTL layout direction throughout the entire app.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MidoTypography,
            shapes = MidoShapes,
            content = content
        )
    }
}
