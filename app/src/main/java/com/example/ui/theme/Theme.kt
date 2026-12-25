package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DalkashLightColorScheme = lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = CrimsonContainerLight,
    onPrimaryContainer = CrimsonOnContainerLight,
    secondary = Charcoal,
    onSecondary = Color.White,
    secondaryContainer = CharcoalContainerLight,
    onSecondaryContainer = Charcoal,
    tertiary = PrimeGold,
    onTertiary = Color.White,
    tertiaryContainer = PrimeGoldLight,
    onTertiaryContainer = PrimeGoldDark,
    background = BackgroundLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = StatusDanger,
    onError = Color.White,
    errorContainer = StatusDangerBg,
    onErrorContainer = CrimsonOnContainerLight,
)

private val DalkashDarkColorScheme = darkColorScheme(
    primary = Color(0xFFE5505B),
    onPrimary = Color(0xFF3E0006),
    primaryContainer = CrimsonContainerDark,
    onPrimaryContainer = CrimsonOnContainerDark,
    secondary = Color(0xFFD5CCCE),
    onSecondary = Charcoal,
    secondaryContainer = CharcoalContainerDark,
    onSecondaryContainer = OnSurfaceDark,
    tertiary = Color(0xFFE4B95D),
    onTertiary = PrimeGoldDark,
    tertiaryContainer = Color(0xFF4A3408),
    onTertiaryContainer = PrimeGoldLight,
    background = BackgroundDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
)

val DalkashShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DalkashTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DalkashDarkColorScheme else DalkashLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = DalkashTypography,
        shapes = DalkashShapes,
        content = content
    )
}
