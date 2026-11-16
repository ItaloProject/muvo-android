package com.muvo.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.muvo.app.recursos.Res
import com.muvo.app.recursos.rato_correndo
import org.jetbrains.compose.resources.imageResource
import kotlin.math.roundToInt

// A animação é a mesma do PWA (public/loading.gif): 50 quadros a 10 por segundo, em uma folha de 10 colunas por 5 linhas.
private const val COLUNAS = 10
private const val QUADROS = 50
private const val LARGURA_QUADRO = 330
private const val ALTURA_QUADRO = 190
private const val DURACAO_VOLTA_MS = 5000
private const val DURACAO_BARRA_MS = 1800

/**
 * Tela de carregamento do Muvo: o ratinho correndo e, abaixo, a barra que enche (como o SplashScreen do site).
 * Usa o rato do PWA em quadros; funciona igual no Android, no iOS e no desktop.
 */
@Composable
fun CarregandoRato(
    modifier: Modifier = Modifier,
    tamanho: Dp = 120.dp,
    comBarra: Boolean = true,
) {
    val folha = imageResource(Res.drawable.rato_correndo)
    val transicao = rememberInfiniteTransition(label = "rato")
    val posicao by transicao.animateFloat(
        initialValue = 0f,
        targetValue = QUADROS.toFloat(),
        animationSpec = infiniteRepeatable(tween(DURACAO_VOLTA_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "quadro",
    )
    val progresso by transicao.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = DURACAO_BARRA_MS
                0f at 0
                0.85f at (DURACAO_BARRA_MS * 7 / 10) using FastOutSlowInEasing
                1f at DURACAO_BARRA_MS using FastOutSlowInEasing
            },
            RepeatMode.Restart,
        ),
        label = "barra",
    )
    val quadro = posicao.toInt().coerceIn(0, QUADROS - 1)
    val altura = tamanho * ALTURA_QUADRO / LARGURA_QUADRO

    Column(
        modifier = modifier.semantics { contentDescription = "Carregando" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Canvas(modifier = Modifier.size(width = tamanho, height = altura).clipToBounds()) {
            // O quadro é branco sobre preto: "tela" (screen) deixa o preto sumir e o fundo do app aparecer, como no site.
            drawImage(
                image = folha,
                srcOffset = IntOffset((quadro % COLUNAS) * LARGURA_QUADRO, (quadro / COLUNAS) * ALTURA_QUADRO),
                srcSize = IntSize(LARGURA_QUADRO, ALTURA_QUADRO),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                filterQuality = FilterQuality.High,
                blendMode = BlendMode.Screen,
            )
        }
        if (comBarra) {
            Spacer(Modifier.height(20.dp))
            Canvas(modifier = Modifier.width(160.dp).height(2.dp)) {
                val raio = CornerRadius(size.height / 2)
                drawRoundRect(color = SITE_TRACK, size = size, cornerRadius = raio)
                drawRoundRect(color = SITE_FOREGROUND, size = Size(size.width * progresso, size.height), cornerRadius = raio, topLeft = Offset.Zero)
            }
        }
    }
}
