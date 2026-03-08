package com.example.appsleep.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Pine,
    secondary = Sage,
    tertiary = Fog,
    background = NightGreen,
    surface = ForestSurface,
    onPrimary = NightGreen,
    onSecondary = NightGreen,
    onTertiary = NightGreen,
    onBackground = Fog,
    onSurface = Fog,
    onSurfaceVariant = MutedLeaf,
    primaryContainer = ForestCard,
    secondaryContainer = ForestAccent,
    surfaceVariant = ForestAccent
)

private val LightColorScheme = lightColorScheme(
    primary = Pine,
    secondary = Moss,
    tertiary = Fog,
    background = NightGreen,
    surface = ForestSurface,
    onPrimary = NightGreen,
    onSecondary = Fog,
    onTertiary = NightGreen,
    onBackground = Fog,
    onSurface = Fog,
    onSurfaceVariant = MutedLeaf,
    primaryContainer = ForestCard,
    secondaryContainer = ForestAccent,
    surfaceVariant = ForestAccent
)

@Composable
fun ShutAppTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
