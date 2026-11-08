package com.muvo.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.PatrimonyView
import com.muvo.app.data.PlanItem
import com.muvo.app.data.netQuantity
import com.muvo.app.data.patrimony
import com.muvo.app.data.investmentAccounts
import com.muvo.app.data.investments
import com.muvo.app.data.marketCdi
import com.muvo.app.data.marketPrices
import com.muvo.app.data.stockTrades
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.YearMonth

/** Mesmas contas do site: gasto real, uso da renda e sobra. */
private data class PlanoDoMes(val salary: Double, val items: List<PlanItem>) {
    val totalActual: Double get() = items.sumOf { it.actual }
    val fixo: Double get() = items.filter { it.type == "fixo" }.sumOf { it.actual }
    val variavel: Double get() = items.filter { it.type != "fixo" }.sumOf { it.actual }
    val sobra: Double get() = salary - totalActual
    val usedFraction: Double get() = if (salary > 0) totalActual / salary else 0.0
}

/** Tela inicial: planejamento do mês e patrimônio, com as mesmas contas e o mesmo CSS do site. */
@Composable
fun HomeScreen(api: MuvoApi, name: String) {
    val month = remember { YearMonth.now().toString() }
    val monthStart = "$month-01"
    val monthEnd = YearMonth.parse(month).atEndOfMonth().toString()

    val plano by produceState<PlanoDoMes?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            runCatching { PlanoDoMes(api.planSalary(month), api.planItems(month)) }.getOrNull()
        }
    }
    val patrimonio by produceState<PatrimonyView?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val accounts = api.investmentAccounts()
                val investments = api.investments()
                val trades = api.stockTrades()
                val cdi = api.marketCdi()
                val held = netQuantity(trades).filterValues { it > 0.0001 }.keys.toList()
                val prices = api.marketPrices(held)
                patrimony(accounts, investments, trades, prices, cdi, monthStart, monthEnd)
            }.getOrNull()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .siteBackground()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 20.dp, end = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            Text("MUVO", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black)
            Text(
                "Olá, ${name.ifBlank { "investidor" }}",
                style = SiteValue,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        PlanCard(plano)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            KpiCard("Total investido", patrimonio?.let { moeda(it.totalInvested) }, "patrimônio em contas e ações", Modifier.weight(1f), valueColor = Color.Unspecified)
            KpiCard("Aportes no mês", patrimonio?.let { moeda(it.monthDeposits) }, "depósitos e compras", Modifier.weight(1f), valueColor = SITE_GREEN)
        }

        IncomeCard(patrimonio)
    }
}

@Composable
private fun PlanCard(dados: PlanoDoMes?) {
    SiteCard(modifier = Modifier.fillMaxWidth()) {
        Text("Planejamento do mês", style = SiteTitle, color = SITE_MUTED, modifier = Modifier.padding(bottom = 4.dp))
        when {
            dados == null -> CircularProgressIndicator(modifier = Modifier.padding(vertical = 8.dp))
            dados.salary <= 0 -> Text(
                "Informe a renda do mês no Plano para ver o planejamento aqui.",
                style = SiteSub,
                color = SITE_MUTED,
            )
            else -> {
                Text(moeda(dados.totalActual), style = SiteValue)
                Text(
                    "${(dados.usedFraction * 100).toInt()}% de ${moeda(dados.salary)}",
                    style = SiteSub,
                    color = SITE_MUTED,
                    modifier = Modifier.padding(top = 4.dp),
                )
                LinearProgressIndicator(
                    progress = { dados.usedFraction.coerceIn(0.0, 1.0).toFloat() },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(6.dp),
                    color = if (dados.sobra >= 0) MaterialTheme.colorScheme.onSurface else SITE_DESTRUCTIVE,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Fixos ${moeda(dados.fixo)}", style = SiteSub, color = SITE_MUTED)
                    Text("Variáveis ${moeda(dados.variavel)}", style = SiteSub, color = SITE_MUTED)
                }
                Text(
                    if (dados.sobra >= 0) "Sobra ${moeda(dados.sobra)}" else "Excedeu ${moeda(-dados.sobra)}",
                    style = SiteBodyStrong,
                    color = if (dados.sobra >= 0) SITE_GREEN else SITE_DESTRUCTIVE,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun KpiCard(label: String, value: String?, hint: String, modifier: Modifier, valueColor: Color) {
    SiteCard(modifier = modifier, padding = 16.dp) {
        Text(label, style = SiteTitle, color = SITE_MUTED, modifier = Modifier.padding(bottom = 4.dp))
        if (value == null) {
            CircularProgressIndicator(modifier = Modifier.height(24.dp).width(24.dp), strokeWidth = 2.dp)
        } else {
            Text(
                value,
                style = SiteValue,
                color = if (valueColor == Color.Unspecified) MaterialTheme.colorScheme.onSurface else valueColor,
            )
        }
        Text(hint, style = SiteSub, color = SITE_MUTED, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun IncomeCard(patrimonio: PatrimonyView?) {
    SiteCard(modifier = Modifier.fillMaxWidth()) {
        Text("Renda passiva", style = SiteTitle, color = SITE_MUTED, modifier = Modifier.padding(bottom = 4.dp))
        if (patrimonio == null) {
            CircularProgressIndicator(modifier = Modifier.padding(vertical = 8.dp))
        } else {
            val total = patrimonio.passive.total
            Text(moeda(total), style = SiteValue, color = SITE_GREEN)
            Text("por mês · estimativa", style = SiteSub, color = SITE_MUTED, modifier = Modifier.padding(top = 4.dp))
            if (patrimonio.passive.sources.isEmpty()) {
                Text(
                    "Ainda sem fontes de renda: registre investimentos para ver de onde vem o dinheiro.",
                    style = SiteSub,
                    color = SITE_MUTED,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            patrimonio.passive.sources.forEach { source ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(source.label, style = SiteBody, maxLines = 1)
                        Text(source.detail, style = SiteSub, color = SITE_MUTED)
                    }
                    Text("+${moeda(source.value)}", style = SiteBodyStrong, color = SITE_GREEN)
                }
            }
        }
    }
}
