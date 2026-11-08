package com.muvo.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.muvo.app.data.planItems
import com.muvo.app.data.planSalary
import com.muvo.app.data.investmentAccounts
import com.muvo.app.data.investments
import com.muvo.app.data.marketCdi
import com.muvo.app.data.marketPrices
import com.muvo.app.data.stockTrades
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

private val GREEN = Color(0xFF34D399)

/** Mesmas contas do site: gasto real, uso da renda e sobra. */
private data class PlanoDoMes(val salary: Double, val items: List<PlanItem>) {
    val totalActual: Double get() = items.sumOf { it.actual }
    val fixo: Double get() = items.filter { it.type == "fixo" }.sumOf { it.actual }
    val variavel: Double get() = items.filter { it.type != "fixo" }.sumOf { it.actual }
    val sobra: Double get() = salary - totalActual
    val usedFraction: Double get() = if (salary > 0) totalActual / salary else 0.0
}

/** Tela inicial: planejamento do mês e patrimônio, com as mesmas contas do site. */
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
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column {
            Text("MUVO", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black)
            Text(
                "Olá, ${name.ifBlank { "investidor" }}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        PlanCard(plano)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiCard("Total investido", patrimonio?.let { moeda(it.totalInvested) }, "patrimônio em contas e ações", Modifier.weight(1f))
            KpiCard("Aportes no mês", patrimonio?.let { moeda(it.monthDeposits) }, "depósitos e compras", Modifier.weight(1f))
        }

        IncomeCard(patrimonio)
    }
}

@Composable
private fun PlanCard(dados: PlanoDoMes?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "PLANEJAMENTO DO MÊS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
            )
            when {
                dados == null -> CircularProgressIndicator(modifier = Modifier.padding(vertical = 8.dp))
                dados.salary <= 0 -> Text(
                    "Informe a renda do mês no Plano para ver o planejamento aqui.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> {
                    Text(moeda(dados.totalActual), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                    Text(
                        "${(dados.usedFraction * 100).toInt()}% de ${moeda(dados.salary)}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    LinearProgressIndicator(
                        progress = { dados.usedFraction.coerceIn(0.0, 1.0).toFloat() },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = if (dados.sobra >= 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Fixos ${moeda(dados.fixo)}", style = MaterialTheme.typography.bodySmall)
                        Text("Variáveis ${moeda(dados.variavel)}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        if (dados.sobra >= 0) "Sobra ${moeda(dados.sobra)}" else "Excedeu ${moeda(-dados.sobra)}",
                        fontWeight = FontWeight.Bold,
                        color = if (dados.sobra >= 0) GREEN else MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiCard(label: String, value: String?, hint: String, modifier: Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
            if (value == null) {
                CircularProgressIndicator(modifier = Modifier.height(20.dp).width(20.dp), strokeWidth = 2.dp)
            } else {
                Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
            }
            Text(hint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun IncomeCard(patrimonio: PatrimonyView?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "RENDA PASSIVA",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
            )
            if (patrimonio == null) {
                CircularProgressIndicator(modifier = Modifier.padding(vertical = 8.dp))
            } else {
                val total = patrimonio.passive.total
                Text(moeda(total), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = GREEN)
                Text("por mês · estimativa", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (patrimonio.passive.sources.isEmpty()) {
                    Text(
                        "Ainda sem fontes de renda: registre investimentos para ver de onde vem o dinheiro.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                patrimonio.passive.sources.forEach { source ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(source.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text(source.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("+${moeda(source.value)}", fontWeight = FontWeight.Bold, color = GREEN)
                    }
                }
            }
        }
    }
}
