package com.satr.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Satr uses only black, white and grey.
val Ink = Color(0xFF111111)
val Paper = Color(0xFFFFFFFF)
val Grey50 = Color(0xFFF6F6F6)
val Grey100 = Color(0xFFEBEBEB)
val Grey300 = Color(0xFFBDBDBD)
val Grey600 = Color(0xFF6B6B6B)

private val SatrColors = lightColorScheme(
    primary = Ink,
    onPrimary = Paper,
    secondary = Grey600,
    onSecondary = Paper,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Grey50,
    onSurfaceVariant = Grey600,
    outline = Grey300
)

@Composable
fun SatrTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = SatrColors, content = content)
}
