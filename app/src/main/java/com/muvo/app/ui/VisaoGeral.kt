package com.muvo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.unit.sp
import java.util.Locale

/** Cores de cada classe na barra de distribuição. */
private val COR_RENDA_FIXA = Color(0xFF38BDF8)
private val COR_TURBO = Color(0xFFF5C425)
private val COR_EMERGENCIA = Color(0xFF34D399)
private val COR_ACOES = Color(0xFF14B8A6)
private val COR_CONTA = Color(0xFFA3A3A3)

private fun percentual(valor: Double, total: Double): String =
    String.format(Locale("pt", "BR"), "%.0f%%", if (total > 0) valor / total * 100 else 0.0)

private fun percentualNumero(valor: Double, total: Double): Double =
    if (total > 0) valor / total * 100 else 0.0

/**
 * Topo da Carteira: título, patrimônio, divisão investido/conta, barra de classes e renda.
 * Uma composição só — sem repetir "investido" em cartões laterais.
 */
@Composable
fun LiveCarteiraTopo(caixinhas: Caixinhas, rendaMensal: Double, onAjustar: () -> Unit) {
    val total = caixinhas.patrimonio
    val investido = (total - caixinhas.emConta).coerceAtLeast(0.0)
    val segmentos = listOf(
        Triple("Renda fixa", caixinhas.rendaFixa, COR_RENDA_FIXA),
        Triple("Turbo", caixinhas.turbo, COR_TURBO),
        Triple("Emergência", caixinhas.emergencia, COR_EMERGENCIA),
        Triple("Ações e FIIs", caixinhas.acoes, COR_ACOES),
        Triple("Em conta", caixinhas.emConta, COR_CONTA),
    ).filter { it.second > 0.005 }

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Carteira", style = SiteHeading)
            Text("Acompanhe patrimônio, caixinhas e renda.", style = SiteBody, color = SITE_MUTED)
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                moeda(total),
                style = SiteNumberXl.copy(fontSize = 34.sp, lineHeight = 38.sp),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Investido", style = SiteMicro, color = SITE_MUTED)
                    Text(moeda(investido), style = SiteNumberMd)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Em conta", style = SiteMicro, color = SITE_MUTED)
                        Text(
                            if (caixinhas.emConta > 0) "Ajustar" else "Informar",
                            style = SiteMicro.copy(fontWeight = FontWeight.Bold),
                            color = SITE_FOREGROUND,
                            modifier = Modifier
                                .heightIn(min = 28.dp)
                                .clickable(onClick = onAjustar)
                                .padding(horizontal = 2.dp, vertical = 4.dp),
                        )
                    }
                    Text(moeda(caixinhas.emConta), style = SiteNumberMd)
                }
            }

            if (total > 0 && segmentos.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                ) {
                    segmentos.forEach { (_, valor, cor) ->
                        Box(
                            modifier = Modifier
                                .weight(valor.toFloat().coerceAtLeast(0.01f))
                                .fillMaxHeight()
                                .background(cor),
                        )
                    }
                }
                // Legenda só com peso: o valor em reais vive nas caixinhas abaixo.
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    segmentos.chunked(2).forEach { linha ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            linha.forEach { (nome, valor, cor) ->
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(modifier = Modifier.size(7.dp).background(cor, CircleShape))
                                    Text(nome, style = SiteMicro, color = SITE_MUTED, modifier = Modifier.weight(1f), maxLines = 1)
                                    Text(percentual(valor, total), style = SiteMicro.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                            if (linha.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            if (rendaMensal > 0.005) {
                Text(
                    "Renda estimada ${moeda(rendaMensal)} / mês",
                    style = SiteBodyStrong,
                    color = SITE_GREEN_400,
                )
            }
        }
    }
}

/** @deprecated Use [LiveCarteiraTopo]. Mantido só se alguma chamada antiga restar. */
@Composable
fun LiveVisaoGeral(caixinhas: Caixinhas, rendaMensal: Double, onAbrirCarteira: () -> Unit = {}) {
    LiveCarteiraTopo(caixinhas = caixinhas, rendaMensal = rendaMensal, onAjustar = onAbrirCarteira)
}

private val FORMATO_VENCIMENTO = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")

/**
 * Próximos vencimentos: só aparece quando há data cadastrada.
 * Sem card vazio ocupando a Carteira.
 */
@Composable
fun LiveVencimentos(accounts: List<com.muvo.app.data.InvestmentAccount>, investments: List<com.muvo.app.data.Investment>) {
    val hoje = java.time.LocalDate.now()
    val itens = accounts
        .filter { !it.isTurbo }
        .mapNotNull { conta ->
            val data = conta.maturity?.let { runCatching { java.time.LocalDate.parse(it.take(10)) }.getOrNull() }
            data?.let { conta to it }
        }
        .sortedBy { it.second }

    if (itens.isEmpty()) return

    val limite = hoje.plusMonths(12)
    val proximos12 = itens.filter { !it.second.isBefore(hoje) && !it.second.isAfter(limite) }
    val totalProximos = proximos12.sumOf { com.muvo.app.data.accountBalance(investments, it.first.id) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("VENCIMENTOS", style = SiteLabel, color = SITE_MUTED)
            if (proximos12.isNotEmpty()) {
                Text(
                    "${moeda(totalProximos)} em 12 meses",
                    style = SiteMicro,
                    color = SITE_MUTED,
                )
            }
        }
        val forma = RoundedCornerShape(14.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SITE_CARD_BG, forma)
                .border(1.dp, SITE_CARD_BORDER, forma),
        ) {
            itens.take(4).forEachIndexed { index, (conta, data) ->
                val dias = java.time.temporal.ChronoUnit.DAYS.between(hoje, data)
                val prazo = when {
                    dias < 0 -> "Vencido · ${data.format(FORMATO_VENCIMENTO)}"
                    dias == 0L -> "Vence hoje"
                    dias <= 30L -> "Em $dias ${if (dias == 1L) "dia" else "dias"}"
                    else -> data.format(FORMATO_VENCIMENTO)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(conta.name, style = SiteBodyStrong, maxLines = 1)
                        Text(prazo, style = SiteMicro, color = if (dias in 0..30) SITE_ORANGE else SITE_MUTED)
                    }
                    Text(moeda(com.muvo.app.data.accountBalance(investments, conta.id)), style = SiteNumberMd)
                }
                if (index < itens.take(4).lastIndex) {
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SITE_CARD_BORDER))
                }
            }
        }
    }
}

/** Peso de uma caixinha no patrimônio, para a linha da lista. */
fun pesoCaixinha(valor: Double, patrimonio: Double): String {
    val p = percentualNumero(valor, patrimonio)
    return if (p < 0.5) "<1%" else String.format(Locale("pt", "BR"), "%.0f%%", p)
}
