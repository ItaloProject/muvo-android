@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.muvo.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.muvo.shared.R

/** DM Sans (texto), a mesma fonte do site. Fonte variável: o peso vem do FontVariation. */
private fun dmSans(weight: Int, fontWeight: FontWeight) = Font(
    R.font.dm_sans,
    fontWeight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight), FontVariation.Setting("opsz", 14f)),
)

val DmSans = FontFamily(
    dmSans(400, FontWeight.Normal),
    dmSans(500, FontWeight.Medium),
    dmSans(600, FontWeight.SemiBold),
    dmSans(700, FontWeight.Bold),
    dmSans(900, FontWeight.Black),
)

/** Funnel Display (títulos e números grandes), como o `font-display` do site. */
private fun funnel(weight: Int, fontWeight: FontWeight) = Font(
    R.font.funnel_display,
    fontWeight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val FunnelDisplay = FontFamily(
    funnel(400, FontWeight.Normal),
    funnel(500, FontWeight.Medium),
    funnel(600, FontWeight.SemiBold),
    funnel(700, FontWeight.Bold),
    funnel(800, FontWeight.Black),
)

/** Cores do tema escuro do site (`globals.css`). */
private val MuvoColors = darkColorScheme(
    background = Color(0xFF0D0D0D),
    onBackground = Color(0xFFF5F5F5),
    surface = Color(0xFF141414),
    onSurface = Color(0xFFF5F5F5),
    surfaceVariant = Color(0xFF1F1F1F),
    onSurfaceVariant = Color(0xFF999999),
    outline = Color(0xFF262626),
    outlineVariant = Color(0xFF262626),
    primary = Color(0xFFF5F5F5),
    onPrimary = Color(0xFF0D0D0D),
    secondary = Color(0xFF34D399),
    error = Color(0xFFF87171),
)

/** Títulos e números grandes usam Funnel Display (como font-display no site); o resto usa DM Sans. */
private fun Typography.withFonts(text: FontFamily, display: FontFamily) = Typography(
    displayLarge = displayLarge.copy(fontFamily = display),
    displayMedium = displayMedium.copy(fontFamily = display),
    displaySmall = displaySmall.copy(fontFamily = display),
    headlineLarge = headlineLarge.copy(fontFamily = display),
    headlineMedium = headlineMedium.copy(fontFamily = display),
    headlineSmall = headlineSmall.copy(fontFamily = display),
    titleLarge = titleLarge.copy(fontFamily = text),
    titleMedium = titleMedium.copy(fontFamily = text),
    titleSmall = titleSmall.copy(fontFamily = text),
    bodyLarge = bodyLarge.copy(fontFamily = text),
    bodyMedium = bodyMedium.copy(fontFamily = text),
    bodySmall = bodySmall.copy(fontFamily = text),
    labelLarge = labelLarge.copy(fontFamily = text),
    labelMedium = labelMedium.copy(fontFamily = text),
    labelSmall = labelSmall.copy(fontFamily = text),
)

private val MuvoTypography = Typography().withFonts(text = DmSans, display = FunnelDisplay)

@Composable
fun MuvoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = MuvoColors, typography = MuvoTypography, content = content)
}
