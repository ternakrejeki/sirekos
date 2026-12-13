package com.ternakrejeki.sirekos.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BrandBlue = Color(0xFF1E55CF)
val BrandBlueDark = Color(0xFF143C9A)
val BrandBlueSoft = Color(0xFFE8F0FF)
val InkDark = Color(0xFF0F1D3A)
val InkMuted = Color(0xFF536582)
val SurfaceBg = Color(0xFFF4F7FF)
val CardBorder = Color(0xFFDCE6F9)
val SuccessGreen = Color(0xFF15803D)
val SuccessSoft = Color(0xFFDCFCE7)
val WarningAmber = Color(0xFFB45309)
val WarningSoft = Color(0xFFFEF3C7)
val DangerRed = Color(0xFFDC2626)

private val SiRekosColors = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = BrandBlueSoft,
    onPrimaryContainer = BrandBlueDark,
    secondary = Color(0xFF0EA5E9),
    onSecondary = Color.White,
    background = SurfaceBg,
    onBackground = InkDark,
    surface = Color.White,
    onSurface = InkDark,
    surfaceVariant = Color(0xFFEEF3FF),
    onSurfaceVariant = InkMuted,
    outline = CardBorder
)

@Composable
fun SiRekosTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SiRekosColors,
        content = content
    )
}
