package com.muvo.app.ui

import com.muvo.app.ui.icons.Lucide
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.Provento
import com.muvo.app.data.StockInfo
import com.muvo.app.data.addProvento
import com.muvo.app.data.deleteProvento
import com.muvo.app.data.proventos
import com.muvo.app.data.stockInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val TIPOS_PROVENTO = listOf("Dividendo", "JCP", "Rendimento")

/** Ficha do papel: cotação, sua posição, dados do papel e proventos registrados. */
@Composable
fun FichaDialog(
    api: MuvoApi,
    ticker: String,
    quantidade: Double,
    preco: Double?,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<StockInfo?>(null) }
    var lista by remember { mutableStateOf<List<Provento>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadTick by remember { mutableIntStateOf(0) }
    var novo by remember { mutableStateOf(false) }

    LaunchedEffect(reloadTick) {
        try {
            val data = withContext(Dispatchers.IO) {
                listOf<Any?>(api.stockInfo(ticker), api.proventos().filter { it.ticker == ticker })
            }
            @Suppress("UNCHECKED_CAST")
            info = data[0] as StockInfo?
            @Suppress("UNCHECKED_CAST")
            lista = data[1] as List<Provento>
            error = null
        } catch (e: Exception) {
            error = e.message ?: "Não foi possível carregar a ficha."
        } finally {
            loading = false
        }
    }

    fun submit(block: () -> Unit) {
        scope.launch {
            try {
                withContext(Dispatchers.IO) { block() }
                error = null
            } catch (e: Exception) {
                error = e.message ?: "Erro ao salvar. Tente de novo."
            }
            reloadTick += 1
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ticker, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        info?.name?.takeIf { it.isNotBlank() }?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    TextButton(onClick = onDismiss) { Text("Fechar") }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("SUA POSIÇÃO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                        Text("${numeroCurto(quantidade)} cotas", style = MaterialTheme.typography.bodyLarge)
                        if (preco != null) {
                            Text("Cotação ${moeda(preco)} · valor ${moeda(preco * quantidade)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Text("Sem cotação agora", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (loading) {
                item { CircularProgressIndicator(modifier = Modifier.padding(vertical = 8.dp)) }
            } else {
                info?.let { i ->
                    item {
                        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("DADOS DO PAPEL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                                i.segmento?.let { Text("Setor: $it", style = MaterialTheme.typography.bodySmall) }
                                i.pl?.let { Text("P/L: ${numeroCurto(it)}", style = MaterialTheme.typography.bodySmall) }
                                i.dividendYieldPct?.let { Text("Dividend yield 12 meses: ${numeroCurto(it)}%", style = MaterialTheme.typography.bodySmall) }
                                if (i.minimo52s != null && i.maximo52s != null) {
                                    Text(
                                        "Faixa de 52 semanas: ${moeda(i.minimo52s)} a ${moeda(i.maximo52s)}",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                i.ultimoProvento?.let {
                                    Text(
                                        "Último provento: ${moeda(it)}${i.ultimoProventoTipo?.let { t -> " ($t)" } ?: ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "PROVENTOS REGISTRADOS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(onClick = { novo = true }) { Text("Registrar") }
                }
            }

            error?.let { message ->
                item { Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }

            if (!loading && lista.isEmpty()) {
                item { Text("Nenhum provento registrado para $ticker.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }

            items(lista, key = { it.id }) { p ->
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(moeda(p.amount), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                            Text("${p.type} · dia ${p.paymentDay}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { submit { api.deleteProvento(p.id) } }) {
                            Icon(Lucide.Trash2, contentDescription = "Excluir provento")
                        }
                    }
                }
            }
        }
    }

    if (novo) {
        NovoProventoDialog(
            onSave = { valor, dia, tipo ->
                novo = false
                submit { api.addProvento(ticker, valor, dia, tipo) }
            },
            onDismiss = { novo = false },
        )
    }
}

@Composable
private fun NovoProventoDialog(onSave: (Double, Int, String) -> Unit, onDismiss: () -> Unit) {
    var valor by remember { mutableStateOf("") }
    var dia by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf("Dividendo") }
    val valorNum = parseMoeda(valor)
    val diaNum = dia.trim().toIntOrNull()
    val valido = valorNum != null && valorNum > 0 && diaNum != null && diaNum in 1..31

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar provento") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = valor,
                    onValueChange = { valor = it },
                    label = { Text("Valor por cota (R$)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = dia,
                    onValueChange = { dia = it.filter { c -> c.isDigit() }.take(2) },
                    label = { Text("Dia do pagamento (1 a 31)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TIPOS_PROVENTO.forEach { t ->
                        FilterChip(selected = tipo == t, onClick = { tipo = t }, label = { Text(t) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(valorNum ?: 0.0, diaNum ?: 1, tipo) }, enabled = valido) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

private fun numeroCurto(v: Double): String = String.format(java.util.Locale("pt", "BR"), "%.2f", v).trimEnd('0').trimEnd(',')
