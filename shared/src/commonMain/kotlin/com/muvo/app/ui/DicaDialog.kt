package com.muvo.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.muvo.app.recursos.Res
import com.muvo.app.recursos.muvo_xadrez
import com.muvo.app.tempo.LocalDate
import com.muvo.app.tempo.YearMonth
import com.muvo.app.ui.icons.Lucide
import org.jetbrains.compose.resources.painterResource

private val OURO = Color(0xFFC2A878)

private val DIAS_SEMANA = listOf(
    "segunda-feira", "terça-feira", "quarta-feira", "quinta-feira",
    "sexta-feira", "sábado", "domingo",
)

/** Janela da dica do dia: o Muvo estrategista (rato jogando xadrez) entrega a dica com um brilho discreto em areia fosca. */
@Composable
fun DicaDialog(dica: String, onDismiss: () -> Unit) {
    val forma = RoundedCornerShape(28.dp)
    val data = remember {
        val hoje = LocalDate.now()
        val dia = DIAS_SEMANA[hoje.dayOfWeek - 1]
        val mes = YearMonth(hoje.year, hoje.monthValue).nomeMes()
        "$dia, ${hoje.dayOfMonth} de $mes"
    }
    val flutua = rememberInfiniteTransition(label = "flutua")
    val dy by flutua.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dy",
    )

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier.padding(horizontal = 24.dp).widthIn(max = 420.dp).fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 70.dp)
                    .shadow(20.dp, forma, ambientColor = OURO.copy(alpha = 0.35f), spotColor = OURO.copy(alpha = 0.35f))
                    .clip(forma)
                    .background(Brush.verticalGradient(listOf(Color(0xFF1D1A15), Color(0xFF151412), Color(0xFF111111))))
                    .border(1.dp, OURO.copy(alpha = 0.30f), forma)
                    .padding(start = 24.dp, end = 24.dp, top = 76.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Lucide.Lightbulb, contentDescription = null, tint = OURO, modifier = Modifier.size(16.dp))
                    Text("DICA DO DIA", color = OURO, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                }
                Text(
                    data.replaceFirstChar { it.uppercase() },
                    style = SiteSub,
                    color = SITE_MUTED,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Text("“", color = OURO.copy(alpha = 0.55f), fontSize = 44.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp).height(40.dp))
                Text(
                    dica,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 19.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 24.dp),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(OURO)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Entendi", color = Color(0xFF17130B), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
            // Brilho atrás do mascote e o rato sobrepondo a borda superior do cartão.
            Box(
                modifier = Modifier
                    .offset(y = (-14).dp)
                    .size(200.dp)
                    .background(Brush.radialGradient(listOf(OURO.copy(alpha = 0.16f), Color.Transparent)), CircleShape),
            )
            Image(
                painter = painterResource(Res.drawable.muvo_xadrez),
                contentDescription = "Muvo pensando na jogada",
                contentScale = ContentScale.Fit,
                modifier = Modifier.offset(y = dy.dp).height(132.dp),
            )
        }
    }
}
