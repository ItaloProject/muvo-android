package com.muvo.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Mesmas cores do site: fundo preto, texto branco e verde para o positivo. */
private val MuvoColors = darkColorScheme(
    background = Color(0xFF0D0D0D),
    onBackground = Color.White,
    surface = Color(0xFF151515),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF1C1C1C),
    onSurfaceVariant = Color(0xFF9A9A9A),
    primary = Color.White,
    onPrimary = Color(0xFF0D0D0D),
    error = Color(0xFFF87171),
)

@Composable
fun MuvoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = MuvoColors, content = content)
}
