@file:OptIn(ExperimentalTextApi::class)

package com.muvo.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.muvo.app.recursos.Res
import com.muvo.app.recursos.dm_sans
import com.muvo.app.recursos.funnel_display
import org.jetbrains.compose.resources.Font

/*
 * As fontes vêm dos recursos do Compose Multiplatform, que só carregam dentro da composição.
 * Por isso `DmSans` e `FunnelDisplay` são lidas do tema (MuvoTheme as fornece) em vez de valores soltos.
 */
private val LocalDmSans = staticCompositionLocalOf<FontFamily> { FontFamily.Default }
private val LocalFunnelDisplay = staticCompositionLocalOf<FontFamily> { FontFamily.Default }

/** DM Sans (texto), a mesma fonte do site. Fonte variável: o peso vem do FontVariation. */
val DmSans: FontFamily
    @Composable get() = LocalDmSans.current

/** Funnel Display (títulos e números grandes), como o `font-display` do site. */
val FunnelDisplay: FontFamily
    @Composable get() = LocalFunnelDisplay.current

@Composable
private fun rememberDmSans(): FontFamily {
    val normal = Font(Res.font.dm_sans, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400), FontVariation.Setting("opsz", 14f)))
    val medio = Font(Res.font.dm_sans, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500), FontVariation.Setting("opsz", 14f)))
    val semi = Font(Res.font.dm_sans, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600), FontVariation.Setting("opsz", 14f)))
    val negrito = Font(Res.font.dm_sans, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700), FontVariation.Setting("opsz", 14f)))
    val preto = Font(Res.font.dm_sans, FontWeight.Black, variationSettings = FontVariation.Settings(FontVariation.weight(900), FontVariation.Setting("opsz", 14f)))
    return remember(normal, medio, semi, negrito, preto) { FontFamily(normal, medio, semi, negrito, preto) }
}

@Composable
private fun rememberFunnelDisplay(): FontFamily {
    val normal = Font(Res.font.funnel_display, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400)))
    val medio = Font(Res.font.funnel_display, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500)))
    val semi = Font(Res.font.funnel_display, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600)))
    val negrito = Font(Res.font.funnel_display, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700)))
    val preto = Font(Res.font.funnel_display, FontWeight.Black, variationSettings = FontVariation.Settings(FontVariation.weight(800)))
    return remember(normal, medio, semi, negrito, preto) { FontFamily(normal, medio, semi, negrito, preto) }
}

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

@Composable
fun MuvoTheme(content: @Composable () -> Unit) {
    val dmSans = rememberDmSans()
    val funnel = rememberFunnelDisplay()
    val tipografia = remember(dmSans, funnel) { Typography().withFonts(text = dmSans, display = funnel) }
    CompositionLocalProvider(LocalDmSans provides dmSans, LocalFunnelDisplay provides funnel) {
        MaterialTheme(colorScheme = MuvoColors, typography = tipografia, content = content)
    }
}
