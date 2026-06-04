package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = CyberBlue,
    secondary = CyberPurple,
    tertiary = CyberPink,
    background = CosmicDark,
    surface = CosmicSurface,
    onPrimary = Color.Black,
    onSecondary = Color.White,
    onBackground = CosmicText,
    onSurface = CosmicText
)

private val LightColorScheme = lightColorScheme(
    primary = CyberPurple,
    secondary = CyberBlue,
    tertiary = CyberPink,
    background = LightBackground,
    surface = LightSurface,
    onPrimary = Color.White,
    onSecondary = Color.Black,
    onBackground = LightText,
    onSurface = LightText
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
