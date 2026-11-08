package com.muvo.app.ui

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import com.muvo.app.data.deleteInvestment
import com.muvo.app.data.deleteStockTrade
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.muvo.app.data.CatalogEntry
import com.muvo.app.data.FII_CATALOG
import com.muvo.app.data.FII_GROUPS
import com.muvo.app.data.InvestmentAccount
import com.muvo.app.data.MarketPrice
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.PatrimonyView
import com.muvo.app.data.STOCK_CATALOG
import com.muvo.app.data.STOCK_GROUPS
import com.muvo.app.data.accountBalance
import com.muvo.app.data.addInvestment
import com.muvo.app.data.addStockTrade
import com.muvo.app.data.createInvestmentAccount
import com.muvo.app.data.detectAssetType
import com.muvo.app.data.investmentAccounts
import com.muvo.app.data.investments
import com.muvo.app.data.marketCdi
import com.muvo.app.data.marketPrices
import com.muvo.app.data.netQuantity
import com.muvo.app.data.patrimony
import com.muvo.app.data.stockTrades
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.YearMonth

private val GREEN = Color(0xFF34D399)
private const val MOST_TRADED = "Mais negociados"
private const val ALL = "Todos"
private const val PRICE_BATCH = 40

/** Aba Investir: resumo, carteira, contas e catálogo com cotações. */
@Composable
fun InvestirScreen(api: MuvoApi) {
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var accounts by remember { mutableStateOf<List<InvestmentAccount>>(emptyList()) }
    var investments by remember { mutableStateOf<List<com.muvo.app.data.Investment>>(emptyList()) }
    var trades by remember { mutableStateOf<List<com.muvo.app.data.StockTrade>>(emptyList()) }
    var cdi by remember { mutableDoubleStateOf(13.65) }
    var prices by remember { mutableStateOf<Map<String, MarketPrice>>(emptyMap()) }
    var tab by remember { mutableIntStateOf(0) }
    var reloadTick by remember { mutableIntStateOf(0) }
    var pendingDelete by remember { mutableStateOf<PendingDelete?>(null) }
    var fichaTicker by remember { mutableStateOf<String?>(null) }
    var dialog by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    // Catálogo: tipo, setor e busca
    var kind by remember { mutableStateOf("acao") }
    var filter by remember { mutableStateOf(MOST_TRADED) }
    var query by remember { mutableStateOf("") }
    var catalogPrices by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }

    LaunchedEffect(reloadTick) {
        try {
            val data = withContext(Dispatchers.IO) {
                val acc = api.investmentAccounts()
                val inv = api.investments()
                val tr = api.stockTrades()
                val rate = api.marketCdi()
                val held = netQuantity(tr).filterValues { it > 0.0001 }.keys.toList()
                Loaded(acc, inv, tr, rate, api.marketPrices(held))
            }
            accounts = data.accounts
            investments = data.investments
            trades = data.trades
            cdi = data.cdi
            prices = data.prices
            error = null
        } catch (e: Exception) {
            error = e.message ?: "Não foi possível carregar os investimentos."
        } finally {
            loading = false
        }
    }

    val month = remember { YearMonth.now().toString() }
    val monthStart = "$month-01"
    val monthEnd = YearMonth.parse(month).atEndOfMonth().toString()
    val view: PatrimonyView? = if (loading) null else patrimony(accounts, investments, trades, prices, cdi, monthStart, monthEnd)

    // Cotações do catálogo visível, em lotes (o servidor aceita até 40 por vez)
    val base = if (kind == "acao") STOCK_CATALOG else FII_CATALOG
    val groups = if (kind == "acao") STOCK_GROUPS else FII_GROUPS
    val q = query.trim().lowercase()
    val shown: List<CatalogEntry> = base.filter { entry ->
        when {
            q.isNotEmpty() -> entry.ticker.lowercase().contains(q) || entry.name.lowercase().contains(q) || entry.group.lowercase().contains(q)
            filter == MOST_TRADED -> entry.top
            filter == ALL -> true
            else -> entry.group == filter
        }
    }
    val shownTickers = shown.map { it.ticker }
    LaunchedEffect(kind, filter, q) {
        val missing = shownTickers.filter { it !in catalogPrices && it !in prices }.take(PRICE_BATCH)
        if (missing.isNotEmpty()) {
            val fetched = withContext(Dispatchers.IO) { api.marketPrices(missing) }
            catalogPrices = catalogPrices + fetched.mapValues { it.value.price }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text("Investir", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }

            error?.let { message ->
                item { Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }

            if (view == null) {
                item { CircularProgressIndicator(modifier = Modifier.padding(vertical = 16.dp)) }
            } else {
            item {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { dialog = "lancar" }) { Text("Aplicar / resgatar") }
                    OutlinedButton(onClick = { dialog = "trade" }) { Text("Comprar / vender") }
                    OutlinedButton(onClick = { dialog = "conta" }) { Text("Nova conta") }
                }
            }
            item { SummaryCard(view, accounts, investments, prices, trades) }

            item {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Carteira", "Contas", "Catálogo", "Lançamentos").forEachIndexed { index, label ->
                        FilterChip(selected = tab == index, onClick = { tab = index }, label = { Text(label) })
                    }
                }
            }

            when (tab) {
                0 -> {
                    val positions = netQuantity(trades).filterValues { it > 0.0001 }.entries
                        .map { (ticker, qty) ->
                            val price = prices[ticker]?.price
                            Triple(ticker, qty, price)
                        }
                        .sortedByDescending { (_, qty, price) -> qty * (price ?: 0.0) }
                    if (positions.isEmpty()) {
                        item { Text("Nenhuma ação ou FII na carteira ainda.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    items(positions, key = { it.first }) { (ticker, qty, price) ->
                        PositionRow(ticker, qty, price) { fichaTicker = ticker }
                    }
                }
                1 -> {
                    if (accounts.isEmpty()) {
                        item { Text("Nenhuma conta cadastrada. Crie contas no site para vê-las aqui.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    items(accounts, key = { it.id }) { account ->
                        val balance = if (account.isTurbo) account.currentBalance else accountBalance(investments, account.id)
                        AccountRow(account, balance)
                    }
                }
                3 -> {
                    val recentes = investments.sortedByDescending { it.date }.take(30)
                    val recentesTrades = trades.sortedByDescending { it.date }.take(30)
                    if (recentes.isEmpty() && recentesTrades.isEmpty()) {
                        item { Text("Nenhum lançamento ainda.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    items(recentes, key = { "inv-" + it.id }) { inv ->
                        val conta = accounts.firstOrNull { it.id == inv.accountId }?.name ?: "Conta"
                        val rotulo = when (inv.type) {
                            "retirada" -> "Resgate"
                            "rendimento" -> "Rendimento"
                            else -> "Aplicação"
                        }
                        val valor = if (inv.type == "retirada") "− " + moeda(inv.amount) else moeda(inv.amount)
                        MovementRow(
                            title = rotulo,
                            subtitle = listOf(conta, inv.description, inv.date).filter { it.isNotBlank() }.joinToString(" · "),
                            value = valor,
                            onDelete = { pendingDelete = PendingDelete(investment = true, id = inv.id, label = rotulo) },
                        )
                    }
                    items(recentesTrades, key = { "trade-" + it.id }) { t ->
                        val rotulo = if (t.type == "venda") "Venda" else "Compra"
                        MovementRow(
                            title = "$rotulo ${t.ticker}",
                            subtitle = "${quantityText(t.quantity)} × ${moeda(t.pricePerShare)} · ${t.date}",
                            value = moeda(t.totalAmount),
                            onDelete = { pendingDelete = PendingDelete(investment = false, id = t.id, label = "$rotulo ${t.ticker}") },
                        )
                    }
                }
                else -> {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = kind == "acao", onClick = { kind = "acao"; filter = MOST_TRADED }, label = { Text("Ações") })
                            FilterChip(selected = kind == "fii", onClick = { kind = "fii"; filter = MOST_TRADED }, label = { Text("FIIs") })
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Buscar por nome ou código") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(selected = filter == MOST_TRADED, onClick = { filter = MOST_TRADED }, label = { Text(MOST_TRADED) })
                            FilterChip(selected = filter == ALL, onClick = { filter = ALL }, label = { Text(ALL) })
                            groups.forEach { g ->
                                FilterChip(selected = filter == g, onClick = { filter = g }, label = { Text(g) })
                            }
                        }
                    }
                    if (shown.isEmpty()) {
                        item { Text("Nada encontrado.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    items(shown, key = { it.ticker }) { entry ->
                        val price = prices[entry.ticker]?.price ?: catalogPrices[entry.ticker]
                        CatalogRow(entry, price)
                    }
                }
            }
            }
        }
    }

    // Grava o lançamento em segundo plano, e recarrega a tela quando terminar
    fun submit(block: () -> Unit) {
        scope.launch {
            try {
                withContext(Dispatchers.IO) { block() }
                error = null
                reloadTick += 1
            } catch (e: Exception) {
                error = e.message ?: "Não foi possível salvar. Tente de novo."
            }
        }
    }

    when (dialog) {
        "lancar" -> InvestmentDialog(
            accounts = accounts,
            onSave = { id, type, amount, description, date ->
                dialog = null
                submit { api.addInvestment(id, type, amount, description, date) }
            },
            onDismiss = { dialog = null },
        )
        "trade" -> TradeDialog(
            onSave = { ticker, type, quantity, price, date ->
                dialog = null
                submit { api.addStockTrade(ticker, type, quantity, price, date) }
            },
            onDismiss = { dialog = null },
        )
        "conta" -> AccountDialog(
            onSave = { name, institution ->
                dialog = null
                submit { api.createInvestmentAccount(name, institution) }
            },
            onDismiss = { dialog = null },
        )
        else -> Unit
    }

    fichaTicker?.let { alvo ->
        val posicao = netQuantity(trades)[alvo] ?: 0.0
        FichaDialog(
            api = api,
            ticker = alvo,
            quantidade = posicao,
            preco = prices[alvo]?.price,
            onDismiss = { fichaTicker = null },
        )
    }

    pendingDelete?.let { alvo ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Excluir lançamento?") },
            text = { Text("${alvo.label} será apagado. Isso não pode ser desfeito.") },
            confirmButton = {
                androidx.compose.material3.Button(onClick = {
                    pendingDelete = null
                    submit {
                        if (alvo.investment) api.deleteInvestment(alvo.id) else api.deleteStockTrade(alvo.id)
                    }
                }) { Text("Excluir") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") } },
        )
    }
}

private data class PendingDelete(val investment: Boolean, val id: String, val label: String)

@Composable
private fun MovementRow(title: String, subtitle: String, value: String, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            }
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Excluir lançamento")
            }
        }
    }
}

private data class Loaded(
    val accounts: List<InvestmentAccount>,
    val investments: List<com.muvo.app.data.Investment>,
    val trades: List<com.muvo.app.data.StockTrade>,
    val cdi: Double,
    val prices: Map<String, MarketPrice>,
)

@Composable
private fun SummaryCard(
    view: PatrimonyView,
    accounts: List<InvestmentAccount>,
    investments: List<com.muvo.app.data.Investment>,
    prices: Map<String, MarketPrice>,
    trades: List<com.muvo.app.data.StockTrade>,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "PATRIMÔNIO INVESTIDO",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
            )
            Text(moeda(view.totalInvested), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)

            val rendaFixa = accounts.sumOf { if (it.isTurbo) it.currentBalance else accountBalance(investments, it.id) }
            val acoes = view.totalInvested - rendaFixa
            val fiis = netQuantity(trades).filterValues { it > 0.0001 }.entries
                .filter { detectAssetType(it.key) == "FII" }
                .sumOf { (ticker, qty) -> qty * (prices[ticker]?.price ?: 0.0) }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniStat("Renda fixa", moeda(rendaFixa), Modifier.weight(1f))
                MiniStat("Ações", moeda(acoes - fiis), Modifier.weight(1f))
                MiniStat("FIIs", moeda(fiis), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier) {
    Column(modifier = modifier) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PositionRow(ticker: String, quantity: Double, price: Double?, onOpen: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(ticker, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                Text(
                    "${detectAssetType(ticker)} · ${quantityText(quantity)} ${if (quantity == 1.0) "cota" else "cotas"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                if (price == null) {
                    Text("sem cotação", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text(moeda(quantity * price), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                    Text("${moeda(price)} por cota", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun AccountRow(account: InvestmentAccount, balance: Double) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(account.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(
                    if (account.isTurbo) "TURBO · ${(account.cdiPercent ?: 115.0).toInt()}% do CDI"
                    else account.institution.ifBlank { "Conta" },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (account.isTurbo) GREEN else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(moeda(balance), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun CatalogRow(entry: CatalogEntry, price: Double?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.ticker, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                Text(entry.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Spacer(Modifier.width(8.dp))
            if (price == null) {
                Text("—", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(moeda(price), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun quantityText(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString() else String.format(java.util.Locale("pt", "BR"), "%.4f", value).trimEnd('0').trimEnd(',')
