package com.kalimobile.ui

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

val NeonGreen = Color(0xFF39FF88)
val NeonCyan = Color(0xFF22D3EE)
val Night = Color(0xFF030604)

private val DarkColors = darkColorScheme(
    primary = NeonGreen,
    onPrimary = Color(0xFF00210D),
    primaryContainer = Color(0xFF0F3D23),
    onPrimaryContainer = NeonGreen,
    secondary = NeonCyan,
    onSecondary = Color(0xFF00252C),
    secondaryContainer = Color(0xFF12452A),
    onSecondaryContainer = NeonGreen,
    tertiary = Color(0xFFFFC857),
    error = Color(0xFFFF4D6D),
    background = Night,
    onBackground = Color(0xFFD7FBE5),
    surface = Color(0xFF08100B),
    onSurface = Color(0xFFD7FBE5),
    surfaceVariant = Color(0xFF102017),
    onSurfaceVariant = Color(0xFF86B59A),
    surfaceContainerLowest = Night,
    surfaceContainerLow = Color(0xFF07100A),
    surfaceContainer = Color(0xFF0A140E),
    surfaceContainerHigh = Color(0xFF0D1A12),
    surfaceContainerHighest = Color(0xFF112217),
    outline = Color(0xFF2B7A4B),
    outlineVariant = Color(0xFF173D27),
)

private val Mono = Typography().run {
    fun TextStyle.mono() = copy(fontFamily = FontFamily.Monospace)
    Typography(
        displayLarge = displayLarge.mono(),
        displayMedium = displayMedium.mono(),
        displaySmall = displaySmall.mono(),
        headlineLarge = headlineLarge.mono(),
        headlineMedium = headlineMedium.mono(),
        headlineSmall = headlineSmall.mono(),
        titleLarge = titleLarge.mono(),
        titleMedium = titleMedium.mono(),
        titleSmall = titleSmall.mono(),
        bodyLarge = bodyLarge.mono(),
        bodyMedium = bodyMedium.mono(),
        bodySmall = bodySmall.mono(),
        labelLarge = labelLarge.mono(),
        labelMedium = labelMedium.mono(),
        labelSmall = labelSmall.mono(),
    )
}

private val Cut = Shapes(
    extraSmall = CutCornerShape(4.dp),
    small = CutCornerShape(6.dp),
    medium = CutCornerShape(10.dp),
    large = CutCornerShape(14.dp),
    extraLarge = CutCornerShape(18.dp),
)

@Composable
fun KaliTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkColors, typography = Mono, shapes = Cut, content = content)
}
