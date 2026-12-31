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

private val ManhajLightColorScheme = lightColorScheme(
    primary = PetrolGreen,
    onPrimary = Color.White,
    primaryContainer = PetrolGreenLight,
    onPrimaryContainer = PetrolGreenDark,
    secondary = Color(0xFF3A5A57),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3ECEB),
    onSecondaryContainer = Color(0xFF172C2A),
    tertiary = Color(0xFF8A6522),
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = StatusRejectedLight,
    onError = Color.White,
    errorContainer = StatusRejectedBgLight,
    onErrorContainer = StatusRejectedLight,
)

private val ManhajDarkColorScheme = darkColorScheme(
    primary = PetrolTealDarkMode,
    onPrimary = Color(0xFF041C1A),
    primaryContainer = PetrolContainerDark,
    onPrimaryContainer = Color(0xFFC9ECE8),
    secondary = Color(0xFF9EB5B2),
    onSecondary = Color(0xFF102220),
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkOnSurface,
    tertiary = Color(0xFFD9AE5F),
    onTertiary = Color(0xFF281C06),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = Color(0xFFFF7B7E),
    onError = Color(0xFF3A070A),
    errorContainer = Color(0xFF4F1418),
    onErrorContainer = Color(0xFFFFD8D9),
)

val ManhajShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun HumatAlManhajTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) ManhajDarkColorScheme else ManhajLightColorScheme
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = ManhajShapes,
            content = content,
        )
    }
}

/**
 * Forces the dark obsidian & charcoal palette mandated for the Sections/Nodes
 * and Research/Evidence interfaces while preserving RTL direction & Noto Naskh Arabic.
 */
@Composable
fun ManhajDarkSectionTheme(content: @Composable () -> Unit) {
    HumatAlManhajTheme(darkTheme = true, content = content)
}
