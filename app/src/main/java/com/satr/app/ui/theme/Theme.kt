package com.satr.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Flat, neutral paper. One deep green accent, used sparingly.
val Ink = Color(0xFF16181A)
val InkSoft = Color(0xFF34383C)
val Paper = Color(0xFFFFFFFF)
val Surface = Color(0xFFFFFFFF)
val Canvas = Color(0xFFF0EFEB)
val Line = Color(0xFFE2E1DC)
val LineSoft = Color(0xFFEDECE7)
val Grey50 = Color(0xFFF6F5F2)
val Grey100 = Color(0xFFECEBE6)
val Grey300 = Color(0xFFC6C4BD)
val Grey600 = Color(0xFF6C6963)
val Accent = Color(0xFF1E5B4F)
val AccentDeep = Color(0xFF144238)
val AccentSoft = Color(0xFFE6EFEB)
val Success = Color(0xFF1E6B45)

private val SatrColors = lightColorScheme(
    primary = Ink,
    onPrimary = Paper,
    primaryContainer = Ink,
    onPrimaryContainer = Paper,
    secondary = Accent,
    onSecondary = Paper,
    secondaryContainer = AccentSoft,
    onSecondaryContainer = AccentDeep,
    tertiary = Success,
    onTertiary = Paper,
    background = Paper,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    surfaceVariant = Grey50,
    onSurfaceVariant = Grey600,
    outline = Line,
    outlineVariant = LineSoft,
    error = Color(0xFFB3261E),
    onError = Paper,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    scrim = Color.Black
)

private val SatrType = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 46.sp
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp
    ),
    headlineLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 25.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

private val SatrShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun SatrTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SatrColors,
        typography = SatrType,
        shapes = SatrShapes,
        content = content
    )
}
