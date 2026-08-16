package com.douluo.lifesim.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Ink = Color(0xFF111318)
val InkRaised = Color(0xFF1A1D24)
val InkLine = Color(0xFF2A2F38)
val Paper = Color(0xFFE8E6E1)
val Mute = Color(0xFF9A958C)
val Gold = Color(0xFFC4A35A)
val GoldDim = Color(0xFF8A7340)
val Speak = Color(0xFF7EA2FF)
val Danger = Color(0xFFD97B6B)

private val Colors = darkColorScheme(
    primary = Gold,
    onPrimary = Color(0xFF1A1408),
    primaryContainer = Color(0xFF2A2418),
    onPrimaryContainer = Gold,
    secondary = Speak,
    background = Ink,
    onBackground = Paper,
    surface = InkRaised,
    onSurface = Paper,
    surfaceVariant = Color(0xFF22262E),
    onSurfaceVariant = Mute,
    outline = InkLine,
    error = Danger,
)

private val Type = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        letterSpacing = 0.4.sp,
        color = Paper,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        color = Paper,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.5.sp,
        lineHeight = 26.sp,
        color = Paper,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 22.sp,
        color = Paper,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 11.sp,
        letterSpacing = 0.6.sp,
        color = Mute,
    ),
)

@Composable
fun DouluoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Colors,
        typography = Type,
        content = content,
    )
}
