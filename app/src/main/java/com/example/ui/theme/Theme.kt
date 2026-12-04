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

private val DarkColorScheme = darkColorScheme(
    primary = OnerCyanBright,
    onPrimary = OnerNavyDeep,
    primaryContainer = OnerNavy,
    onPrimaryContainer = OnerCyanContainer,
    secondary = OnerCyan,
    onSecondary = Color.White,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = OnerCyanContainer,
    tertiary = OnerCrimson,
    onTertiary = Color.White,
    tertiaryContainer = OnerCrimsonContainer,
    onTertiaryContainer = OnerCrimson,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
)

private val LightColorScheme = lightColorScheme(
    primary = OnerNavy,
    onPrimary = Color.White,
    primaryContainer = OnerNavyContainer,
    onPrimaryContainer = OnerNavyDeep,
    secondary = OnerCyan,
    onSecondary = Color.White,
    secondaryContainer = OnerCyanContainer,
    onSecondaryContainer = OnerNavyDeep,
    tertiary = OnerCrimson,
    onTertiary = Color.White,
    tertiaryContainer = OnerCrimsonContainer,
    onTertiaryContainer = OnerCrimson,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
)

@Composable
fun OnerErpTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content,
    )
}
