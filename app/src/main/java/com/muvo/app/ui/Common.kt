package com.muvo.app.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.StartOffsetType
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest

private const val SPLASH_BAR_MS = 1800

/** `ease-in-out` do CSS, aplicado a cada trecho dos keyframes (igual ao `loading-bar` do site). */
private val CssEaseInOut = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

/**
 * O loading.gif é um rato branco sobre fundo preto. No site o fundo some com
 * `mix-blend-mode: screen`; aqui o brilho do pixel vira transparência e o rato fica branco,
 * o que dá o mesmo resultado sobre o fundo do tema (preto + fundo = fundo).
 */
private val BlackToTransparent = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0f, 0f, 0f, 0f, 255f,
            0f, 0f, 0f, 0f, 255f,
            0f, 0f, 0f, 0f, 255f,
            1f, 0f, 0f, 0f, 0f,
        ),
    ),
)

/**
 * Tela de carregamento única do MUVO (rato correndo) — espelho do `SplashScreen` do site.
 * Usar em toda espera de tela.
 */
@Composable
fun SplashLoading() {
    // Fase atrelada ao relógio, como no site: remontagens continuam do mesmo ponto da barra.
    val phase = remember { (System.currentTimeMillis() % SPLASH_BAR_MS).toInt() }
    val infinite = rememberInfiniteTransition(label = "splash-bar")
    val barProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = SPLASH_BAR_MS
                0f at 0 using CssEaseInOut
                0.85f at 1260 using CssEaseInOut // 70% do ciclo
                1f at SPLASH_BAR_MS
            },
            initialStartOffset = StartOffset(phase, StartOffsetType.FastForward),
        ),
        label = "bar-progress",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            val ctx = LocalContext.current
            AsyncImage(
                model = ImageRequest.Builder(ctx)
                    .data("file:///android_asset/loading.gif")
                    .build(),
                contentDescription = null,
                modifier = Modifier.size(128.dp),
                colorFilter = BlackToTransparent,
            )
            // Barra de progresso — 160dp × 2dp: trilho = border, preenchimento = foreground
            Box(
                modifier = Modifier
                    .width(160.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.outline),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(barProgress.coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.onBackground),
                )
            }
        }
    }
}

/** Espaço provisório para as abas que ainda estão sendo construídas. */
@Composable
fun PlaceholderScreen(title: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("$title: em construção", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
