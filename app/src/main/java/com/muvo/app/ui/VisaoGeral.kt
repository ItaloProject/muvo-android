package com.muvo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale

/** Cores de cada classe na barra de distribuição. */
private val COR_RENDA_FIXA = Color(0xFF38BDF8)
private val COR_TURBO = Color(0xFFF5C425)
private val COR_EMERGENCIA = Color(0xFF34D399)
private val COR_ACOES = Color(0xFF14B8A6)
private val COR_CONTA = Color(0xFFA3A3A3)

private fun percentual(valor: Double, total: Double): String =
    String.format(Locale("pt", "BR"), "%.1f%%", if (total > 0) valor / total * 100 else 0.0)

/**
 * Visão geral da carteira: como o patrimônio está dividido entre as classes, com o peso de cada uma,
 * e a renda estimada por mês. Usa só os totais que a Carteira já calcula.
 */
@Composable
fun LiveVisaoGeral(caixinhas: Caixinhas, rendaMensal: Double, onAbrirCarteira: () -> Unit = {}) {
    val total = caixinhas.patrimonio
    if (total <= 0) return
    val segmentos = listOf(
        Triple("Renda fixa", caixinhas.rendaFixa, COR_RENDA_FIXA),
        Triple("Turbo", caixinhas.turbo, COR_TURBO),
        Triple("Emergência", caixinhas.emergencia, COR_EMERGENCIA),
        Triple("Ações e FIIs", caixinhas.acoes, COR_ACOES),
        Triple("Em conta", caixinhas.emConta, COR_CONTA),
    ).filter { it.second > 0.005 }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("VISÃO GERAL", style = SiteLabel, color = SITE_MUTED)
        SiteCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onAbrirCarteira), padding = 16.dp) {
            Text("Como o patrimônio está dividido", style = SiteBodyStrong)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50))) {
                segmentos.forEach { (_, valor, cor) ->
                    Box(modifier = Modifier.weight(valor.toFloat()).fillMaxHeight().background(cor))
                }
            }
            Spacer(Modifier.height(8.dp))
            segmentos.forEach { (nome, valor, cor) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(8.dp).background(cor, CircleShape))
                        Text(nome, style = SiteSub)
                    }
                    Text("${percentual(valor, total)} · ${moeda(valor)}", style = SiteSub, color = SITE_MUTED)
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SiteCard(modifier = Modifier.weight(1f), padding = 14.dp) {
                Text("RENDA ESTIMADA/MÊS", style = SiteLabel, color = SITE_MUTED)
                Text(moeda(rendaMensal), style = SiteStat, color = Color(0xFF34D399))
            }
            SiteCard(modifier = Modifier.weight(1f), padding = 14.dp) {
                Text("INVESTIDO", style = SiteLabel, color = SITE_MUTED)
                Text(moeda((total - caixinhas.emConta).coerceAtLeast(0.0)), style = SiteStat)
            }
        }
    }
}
