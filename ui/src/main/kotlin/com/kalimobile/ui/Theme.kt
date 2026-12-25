package com.kalimobile.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4DB6FF),
    secondary = Color(0xFF7CE0C3),
    background = Color(0xFF0B0F14),
    surface = Color(0xFF121922),
    surfaceContainerHighest = Color(0xFF1B2530),
)

@Composable
fun KaliTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkColors, content = content)
}
