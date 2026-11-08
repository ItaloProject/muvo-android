package com.muvo.app.ui

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.muvo.app.data.InvestmentAccount
import java.time.LocalDate

private val DATA_ISO = Regex("""\d{4}-\d{2}-\d{2}""")
private val TICKER = Regex("""[A-Z0-9]{4,7}""")

/** Aplicar, resgatar ou lançar rendimento numa conta. */
@Composable
fun InvestmentDialog(
    accounts: List<InvestmentAccount>,
    onSave: (accountId: String, type: String, amount: Double, description: String, date: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var accountId by remember { mutableStateOf(accounts.firstOrNull()?.id ?: "") }
    var type by remember { mutableStateOf("deposito") }
    var amount by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    val value = parseMoeda(amount)
    val valid = accountId.isNotBlank() && value != null && value > 0 && DATA_ISO.matches(date)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lançar na conta") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Conta", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    accounts.forEach { a ->
                        FilterChip(selected = accountId == a.id, onClick = { accountId = a.id }, label = { Text(a.name, maxLines = 1) })
                    }
                }
                Text("Tipo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(selected = type == "deposito", onClick = { type = "deposito" }, label = { Text("Aplicar") })
                    FilterChip(selected = type == "retirada", onClick = { type = "retirada" }, label = { Text("Resgatar") })
                    FilterChip(selected = type == "rendimento", onClick = { type = "rendimento" }, label = { Text("Rendimento") })
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Valor (R$)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it.take(10) },
                    label = { Text("Data (AAAA-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(80) },
                    label = { Text("Descrição (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(accountId, type, value ?: 0.0, description.trim(), date) }, enabled = valid) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** Compra ou venda de ação ou FII. */
@Composable
fun TradeDialog(
    onSave: (ticker: String, type: String, quantity: Double, price: Double, date: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var type by remember { mutableStateOf("compra") }
    var ticker by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    val qty = parseMoeda(quantity)
    val preco = parseMoeda(price)
    val valid = TICKER.matches(ticker) && qty != null && qty > 0 && preco != null && preco > 0 && DATA_ISO.matches(date)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Compra ou venda") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = type == "compra", onClick = { type = "compra" }, label = { Text("Compra") })
                    FilterChip(selected = type == "venda", onClick = { type = "venda" }, label = { Text("Venda") })
                }
                OutlinedTextField(
                    value = ticker,
                    onValueChange = { ticker = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(7) },
                    label = { Text("Código (ex.: PETR4, HGLG11)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text("Quantidade") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it },
                    label = { Text("Preço por cota (R$)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it.take(10) },
                    label = { Text("Data (AAAA-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (qty != null && preco != null) {
                    Text(
                        "Total: ${moeda(qty * preco)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(ticker, type, qty ?: 0.0, preco ?: 0.0, date) }, enabled = valid) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** Nova conta de investimento. */
@Composable
fun AccountDialog(onSave: (name: String, institution: String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var institution by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nova conta") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("Nome da conta") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = institution,
                    onValueChange = { institution = it.take(60) },
                    label = { Text("Instituição (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name.trim(), institution.trim()) }, enabled = name.isNotBlank()) { Text("Criar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
