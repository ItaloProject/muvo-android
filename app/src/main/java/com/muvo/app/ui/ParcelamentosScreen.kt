package com.muvo.app.ui

import com.muvo.app.ui.icons.Lucide
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.muvo.app.data.Installment
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.addInstallment
import com.muvo.app.data.deleteInstallment
import com.muvo.app.data.installments
import com.muvo.app.data.setInstallmentPaid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Parcelamentos: pagar parcelas, criar e excluir. A edição completa fica no site. */
@Composable
fun ParcelamentosScreen(api: MuvoApi, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var lista by remember { mutableStateOf<List<Installment>>(emptyList()) }
    var reloadTick by remember { mutableIntStateOf(0) }
    var novo by remember { mutableStateOf(false) }
    var excluir by remember { mutableStateOf<Installment?>(null) }

    LaunchedEffect(reloadTick) {
        try {
            lista = withContext(Dispatchers.IO) { api.installments() }
            error = null
        } catch (e: Exception) {
            error = e.message ?: "Não foi possível carregar os parcelamentos."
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

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Parcelamentos", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = onClose) { Text("Fechar") }
            }
        }

        error?.let { message ->
            item { Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }

        item {
            Button(onClick = { novo = true }, modifier = Modifier.fillMaxWidth()) { Text("Novo parcelamento") }
        }

        if (loading) {
            item { CircularProgressIndicator(modifier = Modifier.padding(vertical = 12.dp)) }
        } else if (lista.isEmpty()) {
            item { Text("Nenhum parcelamento cadastrado.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }

        items(lista, key = { it.id }) { p ->
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.description, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(
                                "${moeda(p.totalAmount)} em ${p.installments}x de ${moeda(p.installmentValue)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { excluir = p }) { Icon(Lucide.Trash2, contentDescription = "Excluir parcelamento") }
                    }
                    LinearProgressIndicator(
                        progress = { if (p.installments > 0) (p.paidInstallments.toFloat() / p.installments).coerceIn(0f, 1f) else 0f },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = MaterialTheme.colorScheme.onSurface,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    Text(
                        if (p.finished) "Quitado" else "${p.paidInstallments} de ${p.installments} pagas · faltam ${p.remaining}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!p.finished) {
                            OutlinedButton(
                                onClick = { submit { api.setInstallmentPaid(p.id, p.paidInstallments + 1) } },
                                modifier = Modifier.weight(1f),
                            ) { Text("Pagar parcela") }
                        }
                        if (p.paidInstallments > 0) {
                            OutlinedButton(
                                onClick = { submit { api.setInstallmentPaid(p.id, p.paidInstallments - 1) } },
                                modifier = Modifier.weight(1f),
                            ) { Text("Desfazer parcela") }
                        }
                    }
                }
            }
        }
    }

    if (novo) {
        NovoParcelamentoDialog(
            onSave = { desc, total, parcelas, pagas, inicio ->
                novo = false
                submit { api.addInstallment(desc, total, parcelas, pagas, inicio) }
            },
            onDismiss = { novo = false },
        )
    }

    excluir?.let { alvo ->
        AlertDialog(
            onDismissRequest = { excluir = null },
            title = { Text("Excluir parcelamento?") },
            text = { Text("${alvo.description} será apagado. As parcelas lançadas no Plano também somem.") },
            confirmButton = {
                Button(onClick = {
                    excluir = null
                    submit { api.deleteInstallment(alvo.id) }
                }) { Text("Excluir") }
            },
            dismissButton = { TextButton(onClick = { excluir = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun NovoParcelamentoDialog(
    onSave: (String, Double, Int, Int, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var descricao by remember { mutableStateOf("") }
    var total by remember { mutableStateOf("") }
    var parcelas by remember { mutableStateOf("") }
    var pagas by remember { mutableStateOf("0") }
    var inicio by remember { mutableStateOf(LocalDate.now().toString()) }
    val totalValor = parseMoeda(total)
    val parcelasNum = parcelas.trim().toIntOrNull()
    val pagasNum = pagas.trim().toIntOrNull()
    val valido = descricao.isNotBlank() && totalValor != null && totalValor > 0 &&
        parcelasNum != null && parcelasNum > 0 && pagasNum != null && pagasNum in 0..parcelasNum

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo parcelamento") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = descricao,
                    onValueChange = { descricao = it.take(80) },
                    label = { Text("Descrição") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = total,
                    onValueChange = { total = it },
                    label = { Text("Valor total (R$)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = parcelas,
                    onValueChange = { parcelas = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Número de parcelas") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = pagas,
                    onValueChange = { pagas = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Parcelas já pagas") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = inicio,
                    onValueChange = { inicio = it.take(10) },
                    label = { Text("Início (AAAA-MM-DD, opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(descricao.trim(), totalValor ?: 0.0, parcelasNum ?: 0, pagasNum ?: 0, inicio.takeIf { it.matches(Regex("""\d{4}-\d{2}-\d{2}""")) })
                },
                enabled = valido,
            ) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
