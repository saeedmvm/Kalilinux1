package com.kalimobile.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private val ButtonShape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp)

/** Dark field with a faint grid and a green glow from the top. Static, so it costs no battery. */
fun Modifier.hackerBackground(): Modifier = drawBehind {
    drawRect(Night)
    drawRect(Brush.verticalGradient(listOf(NeonGreen.copy(alpha = 0.10f), Color.Transparent), endY = size.height * 0.4f))
    val step = 28.dp.toPx()
    val line = NeonGreen.copy(alpha = 0.05f)
    var x = 0f
    while (x < size.width) {
        drawLine(line, Offset(x, 0f), Offset(x, size.height))
        x += step
    }
    var y = 0f
    while (y < size.height) {
        drawLine(line, Offset(0f, y), Offset(size.width, y))
        y += step
    }
}

/** The border every panel and tile shares. */
val neonBorder: BorderStroke
    get() = BorderStroke(
        1.dp,
        Brush.linearGradient(listOf(NeonGreen, NeonCyan.copy(alpha = 0.25f), NeonGreen.copy(alpha = 0.15f))),
    )

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CutCornerShape(topEnd = 18.dp, bottomStart = 18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = neonBorder,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

/** A shell prompt above a glowing title with a blinking cursor. */
@Composable
fun TerminalHeader(title: String) {
    var cursor by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(600)
            cursor = !cursor
        }
    }
    val green = MaterialTheme.colorScheme.primary
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                "┌──(root㉿kali)-[~]\n└─# ./kali-mobile",
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        Text(
            buildAnnotatedString {
                append(title)
                withStyle(SpanStyle(color = if (cursor) green else Color.Transparent)) { append("▌") }
            },
            color = green,
            style = MaterialTheme.typography.headlineMedium.copy(
                shadow = Shadow(green.copy(alpha = 0.7f), blurRadius = 18f),
            ),
        )
    }
}

/** A labelled bar for a share between 0 and 1. */
@Composable
fun Gauge(label: String, fraction: Float) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp),
        )
    }
}

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    androidx.compose.material3.Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = ButtonShape,
        content = content,
    )
}

@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val color = MaterialTheme.colorScheme.primary
    androidx.compose.material3.OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = ButtonShape,
        border = BorderStroke(1.dp, color.copy(alpha = if (enabled) 0.8f else 0.25f)),
        content = content,
    )
}

/** Also the terminal's extra keys, so it looks like a key. */
@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val color = MaterialTheme.colorScheme.primary
    androidx.compose.material3.TextButton(
        onClick = onClick,
        modifier = modifier.padding(horizontal = 2.dp),
        enabled = enabled,
        shape = CutCornerShape(6.dp),
        border = BorderStroke(1.dp, color.copy(alpha = if (enabled) 0.3f else 0.1f)),
        colors = ButtonDefaults.textButtonColors(containerColor = color.copy(alpha = 0.06f)),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        content = content,
    )
}
