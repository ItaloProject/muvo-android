package com.muvo.app.ui

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.text.KeyboardOptions
import com.muvo.app.data.GoalAnalysis
import com.muvo.app.data.GoalProjection
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.SavedGoal
import com.muvo.app.data.conservativeGoal
import com.muvo.app.data.investmentAccounts
import com.muvo.app.data.investments
import com.muvo.app.data.marketCdi
import com.muvo.app.data.marketPrices
import com.muvo.app.data.netQuantity
import com.muvo.app.data.patrimony
import com.muvo.app.data.stockTrades
import com.muvo.app.data.goalAnalysis
import com.muvo.app.data.projectGoal
import com.muvo.app.data.savedGoal
import com.muvo.app.data.saveGoal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val GREEN = Color(0xFF34D399)
private val PT_BR = Locale("pt", "BR")

/** Aba Metas: a meta de renda, quanto falta e o cenário conservador. Mesma conta do site. */
@Composable
fun MetasScreen(api: MuvoApi) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var analysis by remember { mutableStateOf<GoalAnalysis?>(null) }
    var saved by remember { mutableStateOf<SavedGoal?>(null) }
    var showNominal by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var explaining by remember { mutableStateOf(false) }
    var reloadTick by remember { mutableIntStateOf(0) }
    var totalInvestido by remember { mutableStateOf<Double?>(null) }

    LaunchedEffect(reloadTick) {
        loading = true
        try {
            val data = withContext(Dispatchers.IO) { api.goalAnalysis() to api.savedGoal() }
            analysis = data.first
            saved = data.second
            // Mesmo total do site (grandTotal): renda fixa mais ações, a valor de mercado.
            totalInvestido = runCatching {
                withContext(Dispatchers.IO) {
                    val trades = api.stockTrades()
                    val held = netQuantity(trades).filterValues { it > 0.0001 }.keys.toList()
                    patrimony(
                        api.investmentAccounts(), api.investments(), trades,
                        api.marketPrices(held), api.marketCdi(), "0000-00-00", "9999-99-99",
                    ).totalInvested
                }
            }.getOrNull()
            error = null
        } catch (e: Exception) {
            error = e.message ?: "Não foi possível carregar as metas agora."
        } finally {
            loading = false
        }
    }

    val incomeGoal = saved?.takeIf { it.target > 0 }?.target ?: analysis?.metaRenda ?: 0.0
    val aporteAtual = saved?.monthlyContribution?.takeIf { it > 0 } ?: analysis?.aporte ?: 0.0
    val deadline = saved?.deadlineYear
    val a = analysis

    // A projeção do servidor vale quando a meta é a mesma; senão, recalcula com os mesmos números.
    val goal: GoalProjection? = if (a == null || incomeGoal <= 0) null else
        (a.goal?.takeIf { kotlin.math.abs(a.metaRenda - incomeGoal) < 0.005 }
            ?: projectGoal(incomeGoal, a.patrimonio, aporteAtual, a.retorno12m, a.ipca12m ?: 4.5, deadline))
    val conservador: GoalProjection? = if (goal != null && a != null) conservativeGoal(goal, a.cdi) else null

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text("Metas", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }

        error?.let { message ->
            item { Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }

        if (loading) {
            item { CircularProgressIndicator(modifier = Modifier.padding(vertical = 16.dp)) }
        } else if (a == null) {
            item {
                Text(
                    "As metas ficam disponíveis para contas com acesso ao assistente.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else if (incomeGoal <= 0 || goal == null) {
            item {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Defina sua meta", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Quanto você quer receber de renda por mês, em valores de hoje?",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Button(onClick = { editing = true }, modifier = Modifier.fillMaxWidth()) { Text("Definir meta") }
                    }
                }
            }
        } else {
            item {
                HeroCard(goal, showNominal, totalInvestido ?: goal.patrimonio) { showNominal = it }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    InfoCard(
                        title = "Rendimento real",
                        value = "${pctText(goal.rendimentoRealAnualPct)}% a.a.",
                        hint = "líquido de IR e IPCA de ${pctText(goal.ipcaAnualPct)}%",
                        modifier = Modifier.weight(1f),
                    )
                    if (conservador != null) {
                        InfoCard(
                            title = "Só CDI líquido",
                            value = moeda(conservador.capitalNecessario),
                            hint = prazoText(conservador.meses),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !showNominal, onClick = { showNominal = false }, label = { Text("Hoje") })
                    FilterChip(
                        selected = showNominal,
                        onClick = { showNominal = true },
                        label = { Text("Nominal") },
                        enabled = goal.capitalNominal != null,
                    )
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { explaining = true }, modifier = Modifier.weight(1f)) { Text("Explique a conta") }
                    OutlinedButton(onClick = { editing = true }, modifier = Modifier.weight(1f)) { Text("Editar meta") }
                }
            }
        }
    }

    if (editing) {
        GoalDialog(
            initialRenda = incomeGoal.takeIf { it > 0 },
            initialPrazo = deadline,
            initialAporte = saved?.monthlyContribution?.takeIf { it > 0 },
            onSave = { renda, prazo, aporte ->
                editing = false
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) { api.saveGoal(renda, prazo, aporte) }
                        error = null
                    } catch (e: Exception) {
                        error = e.message ?: "Erro ao salvar a meta."
                    }
                    reloadTick += 1
                }
            },
            onDismiss = { editing = false },
        )
    }

    if (explaining && goal != null) {
        AlertDialog(
            onDismissRequest = { explaining = false },
            title = { Text("Como a meta é calculada") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    explainLines(goal, conservador, a?.cdi ?: 13.65, totalInvestido ?: goal.patrimonio).forEach { line ->
                        Text(line, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { explaining = false }) { Text("Entendi") } },
        )
    }
}

@Composable
private fun HeroCard(goal: GoalProjection, showNominal: Boolean, patrimonioAtual: Double, onToggle: (Boolean) -> Unit) {
    val capital = if (showNominal && goal.capitalNominal != null) goal.capitalNominal else goal.capitalNecessario
    val progress = if (goal.capitalNecessario > 0) (patrimonioAtual / goal.capitalNecessario).coerceIn(0.0, 1.0) else 0.0

    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("RENDA DE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
            Text("${moeda(goal.metaRendaMensal)}/mês", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            Text(
                "em valores de hoje, corrigido pelo IPCA de ${pctText(goal.ipcaAnualPct)}% e líquido de IR",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (goal.meses == 0) {
                Text("Seu patrimônio já cobre a renda da meta.", fontWeight = FontWeight.SemiBold, color = GREEN)
            } else {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Falta acumular", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text("${Math.round(progress * 100)}% já", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                }
                LinearProgressIndicator(
                    progress = { progress.toFloat() },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = MaterialTheme.colorScheme.onSurface,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
                Text(moeda(capital), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                Text(
                    if (showNominal) "valor nominal, sem descontar a inflação" else "em valores de hoje",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(paceText(goal), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun InfoCard(title: String, value: String, hint: String, modifier: Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
            Text(hint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun GoalDialog(
    initialRenda: Double?,
    initialPrazo: Int?,
    initialAporte: Double?,
    onSave: (Double, Int?, Double) -> Unit,
    onDismiss: () -> Unit,
) {
    var renda by remember { mutableStateOf(initialRenda?.let { numeroEditavel(it) } ?: "") }
    var prazo by remember { mutableStateOf(initialPrazo?.toString() ?: "") }
    var aporte by remember { mutableStateOf(initialAporte?.let { numeroEditavel(it) } ?: "") }
    val rendaValue = parseMoeda(renda)
    val aporteValue = if (aporte.isBlank()) 0.0 else parseMoeda(aporte)
    val prazoValue = prazo.trim().toIntOrNull()
    val valid = rendaValue != null && rendaValue > 0 && aporteValue != null && aporteValue >= 0 &&
        (prazo.isBlank() || (prazoValue != null && prazoValue > 2000))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Meta de renda") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = renda,
                    onValueChange = { renda = it },
                    label = { Text("Renda por mês (R$)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = prazo,
                    onValueChange = { prazo = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("Ano para atingir (opcional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = aporte,
                    onValueChange = { aporte = it },
                    label = { Text("Aporte por mês (R$)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(rendaValue ?: 0.0, prazoValue, aporteValue ?: 0.0) }, enabled = valid) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** Texto curto do ritmo atual e do prazo desejado. */
private fun paceText(goal: GoalProjection): String {
    val pace = when {
        goal.meses == null -> "No ritmo atual não chega em 100 anos. Aumentar o aporte é o que mais encurta o prazo."
        goal.meses == 0 -> ""
        else -> "No ritmo de ${moeda(goal.aporteMensal)} por mês, fica pronta em ${formatMonths(goal.meses)}" +
            (goal.anoPrevisto?.let { ", por volta de $it" } ?: "") + "."
    }
    val prazo = goal.prazoAno?.let { ano ->
        val aporte = goal.aporteParaPrazo
        if (goal.noPrazo == true || aporte == null) "" else
            " Para chegar até $ano, o aporte precisa ser de ${moeda(aporte)} por mês."
    } ?: ""
    return pace + prazo
}

/** Explicação direta da conta, com os números da própria meta. */
private fun explainLines(goal: GoalProjection, conservador: GoalProjection?, cdi: Double, patrimonioAtual: Double): List<String> {
    val lines = mutableListOf<String>()
    lines += "Você quer ${moeda(goal.metaRendaMensal)} por mês de renda, em valores de hoje."
    lines += "A inflação reduz o poder de compra do dinheiro, então a conta desconta o IPCA de ${pctText(goal.ipcaAnualPct)}% ao ano. " +
        "O que sobra é um rendimento real de ${pctText(goal.rendimentoRealAnualPct)}% ao ano, já líquido de Imposto de Renda."
    lines += "Capital necessário: ${moeda(goal.capitalNecessario)}. Você tem ${moeda(patrimonioAtual)}."
    lines += paceText(goal).trim().ifEmpty { "Seu patrimônio já cobre a meta." }
    goal.capitalNominal?.let {
        lines += "Sem descontar a inflação, o número seria ${moeda(it)}: é o valor que aparece na conta, mas cada real vale menos a cada ano."
    }
    conservador?.let {
        lines += "Se o rendimento for só o CDI líquido (cerca de ${pctText(cdi * 0.85)}% ao ano), a meta pede ${moeda(it.capitalNecessario)} e o prazo é ${prazoText(it.meses)}."
    }
    lines += "Os números usam o retorno dos últimos 12 meses da carteira. Esse retorno muda com o mercado e não é garantido."
    return lines
}

private fun prazoText(meses: Int?): String = when (meses) {
    null -> "mais de 100 anos"
    0 -> "já coberto"
    else -> formatMonths(meses)
}

/** Meses em anos e meses: "1 ano e 9 meses". */
private fun formatMonths(meses: Int): String {
    val anos = meses / 12
    val resto = meses % 12
    val parteAnos = if (anos > 0) "$anos ${if (anos == 1) "ano" else "anos"}" else ""
    val parteMeses = if (resto > 0) "$resto ${if (resto == 1) "mês" else "meses"}" else ""
    return when {
        parteAnos.isNotEmpty() && parteMeses.isNotEmpty() -> "$parteAnos e $parteMeses"
        parteAnos.isNotEmpty() -> parteAnos
        else -> parteMeses.ifEmpty { "0 meses" }
    }
}

private fun pctText(value: Double): String =
    String.format(PT_BR, "%.2f", value).trimEnd('0').trimEnd(',')
