package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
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

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldPrimary,
    secondary = GoldSecondary,
    onSecondary = Color.White,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = Color(0xFF5A3B00),
    tertiary = ProfitGreen,
    onTertiary = Color.White,
    tertiaryContainer = ProfitGreenContainer,
    onTertiaryContainer = Color(0xFF0A4A2B),
    background = IvoryBackground,
    onBackground = InkOnIvory,
    surface = IvorySurface,
    onSurface = InkOnIvory,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = InkMutedOnIvory,
    outline = IvoryOutline,
    outlineVariant = Color(0xFFECE9E0),
    error = CoralError,
    onError = Color.White,
    errorContainer = CoralErrorContainer,
    onErrorContainer = CoralError
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = Color(0xFF042D28),
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = EmeraldPrimaryDark,
    secondary = GoldSecondaryBright,
    onSecondary = Color(0xFF3A2700),
    secondaryContainer = GoldContainerDark,
    onSecondaryContainer = GoldSecondaryBright,
    tertiary = ProfitGreenDark,
    onTertiary = Color(0xFF03331C),
    tertiaryContainer = Color(0xFF0B462A),
    onTertiaryContainer = ProfitGreenDark,
    background = ObsidianBackground,
    onBackground = InkOnObsidian,
    surface = ObsidianSurface,
    onSurface = InkOnObsidian,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = InkMutedOnObsidian,
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF213431),
    error = Color(0xFFFF7A7A),
    onError = Color(0xFF470808),
    errorContainer = Color(0xFF5C1515),
    onErrorContainer = Color(0xFFFFD5D5)
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RafidPosTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
