package com.muvo.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.PlanItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

private val BRL: NumberFormat = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))

/** Mesmas contas do site: gasto real, uso da renda e sobra. */
private data class PlanoDoMes(val salary: Double, val items: List<PlanItem>) {
    val totalActual: Double get() = items.sumOf { it.actual }
    val fixo: Double get() = items.filter { it.type == "fixo" }.sumOf { it.actual }
    val variavel: Double get() = items.filter { it.type != "fixo" }.sumOf { it.actual }
    val sobra: Double get() = salary - totalActual
    val usedFraction: Double get() = if (salary > 0) totalActual / salary else 0.0
}

/** Tela inicial: começa pelo planejamento do mês, com as mesmas contas do site. */
@Composable
fun HomeScreen(api: MuvoApi, name: String, onLogout: () -> Unit) {
    val month = remember { LocalDate.now().toString().take(7) }
    val plano by produceState<PlanoDoMes?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            runCatching { PlanoDoMes(api.planSalary(month), api.planItems(month)) }.getOrNull()
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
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
            TextButton(onClick = onLogout) { Text("Sair") }
        }

        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "PLANEJAMENTO DO MÊS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                )
                val dados = plano
                when {
                    dados == null -> CircularProgressIndicator(modifier = Modifier.padding(vertical = 8.dp))
                    dados.salary <= 0 -> Text(
                        "Informe a renda do mês no site para ver o planejamento aqui.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    else -> {
                        Text(
                            BRL.format(dados.totalActual),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Black,
                        )
                        Text(
                            "${(dados.usedFraction * 100).toInt()}% de ${BRL.format(dados.salary)}",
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
                            Text("Fixos ${BRL.format(dados.fixo)}", style = MaterialTheme.typography.bodySmall)
                            Text("Variáveis ${BRL.format(dados.variavel)}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            if (dados.sobra >= 0) "Sobra ${BRL.format(dados.sobra)}" else "Excedeu ${BRL.format(-dados.sobra)}",
                            fontWeight = FontWeight.Bold,
                            color = if (dados.sobra >= 0) Color(0xFF34D399) else MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}
