package com.agendapersonal.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val ObsidianBg = Color(0xFF0B0E14)
val SlateSurface = Color(0xFF131822)
val SlateElevated = Color(0xFF1B2230)
val HairlineBorder = Color(0xFF262F40)
val WarmGold = Color(0xFFD4A359)
val TextPrimary = Color(0xFFECEEF2)
val TextSecondary = Color(0xFF9CA3AF)
val EmeraldStatus = Color(0xFF34D399)
val CrimsonAlert = Color(0xFFEF4444)

private val DarkPalette = darkColorScheme(
    primary = WarmGold,
    onPrimary = ObsidianBg,
    secondary = Color(0xFF60A5FA),
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateElevated,
    onSurfaceVariant = TextSecondary,
    outline = HairlineBorder,
    error = CrimsonAlert
)

private val AgendaTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp,
        color = TextPrimary
    ),
    headlineSmall = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextPrimary
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 23.sp,
        color = TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = TextSecondary
    )
)

@Composable
fun AgendaPersonalTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkPalette,
        typography = AgendaTypography,
        content = content
    )
}
