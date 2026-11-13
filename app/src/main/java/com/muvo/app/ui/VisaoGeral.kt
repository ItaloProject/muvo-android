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

private val FORMATO_VENCIMENTO = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")

/**
 * Vencimentos das aplicações com data (títulos e CDBs): o que vence nos próximos 12 meses e os próximos
 * cinco, com a data, os dias que faltam e o saldo. Turbo não tem vencimento, então não entra.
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

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("VENCIMENTOS", style = SiteLabel, color = SITE_MUTED)
        if (itens.isEmpty()) {
            SiteCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                Text("Nenhuma aplicação com vencimento cadastrado.", style = SiteSub, color = SITE_MUTED)
                Text("Quando um título tiver data de vencimento, ele aparece aqui.", style = SiteMicro, color = SITE_MUTED)
            }
        } else {
            val limite = hoje.plusMonths(12)
            val proximos12 = itens.filter { !it.second.isBefore(hoje) && !it.second.isAfter(limite) }
            val totalProximos = proximos12.sumOf { com.muvo.app.data.accountBalance(investments, it.first.id) }
            SiteCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                Text("Vence nos próximos 12 meses", style = SiteSub, color = SITE_MUTED)
                Text(moeda(totalProximos), style = SiteStat)
                Text(
                    if (proximos12.isEmpty()) "Nenhum vencimento nos próximos 12 meses."
                    else "${proximos12.size} ${if (proximos12.size == 1) "aplicação" else "aplicações"}",
                    style = SiteMicro,
                    color = SITE_MUTED,
                )
            }
            itens.take(5).forEach { (conta, data) ->
                val dias = java.time.temporal.ChronoUnit.DAYS.between(hoje, data)
                val prazo = when {
                    dias < 0 -> "Vencido em ${data.format(FORMATO_VENCIMENTO)}"
                    dias == 0L -> "Vence hoje"
                    else -> "Vence em ${data.format(FORMATO_VENCIMENTO)} · faltam $dias ${if (dias == 1L) "dia" else "dias"}"
                }
                SiteCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(conta.name, style = SiteBodyStrong, maxLines = 1)
                            Text(prazo, style = SiteMicro, color = SITE_MUTED)
                        }
                        Text(moeda(com.muvo.app.data.accountBalance(investments, conta.id)), style = SiteBodyStrong)
                    }
                }
            }
        }
    }
}
