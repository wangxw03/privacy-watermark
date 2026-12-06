package com.pictool.privacywatermark

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF3F5A6B),
    onPrimary = Color.White,
    secondary = Color(0xFF6B7C86)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA8C4D4),
    onPrimary = Color(0xFF12262F)
)

@Composable
fun PrivacyWatermarkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
