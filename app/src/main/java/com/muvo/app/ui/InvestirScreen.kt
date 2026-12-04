package com.muvo.app.ui

import com.muvo.app.ui.icons.Lucide
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import com.muvo.app.data.criarCaixinha
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import com.muvo.app.data.deleteInvestment
import com.muvo.app.data.deleteInvestmentAccount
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
import com.muvo.app.data.ETF_CATALOG
import com.muvo.app.data.ETF_GROUPS
import com.muvo.app.data.BDR_CATALOG
import com.muvo.app.data.BDR_GROUPS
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
import com.muvo.app.data.ResultadoConta
import com.muvo.app.data.resultadoConta
import com.muvo.app.data.goalAnalysis
import com.muvo.app.data.Provento
import com.muvo.app.data.proventos
import com.muvo.app.data.rendaHoje
import com.muvo.app.data.updateAccountBalance
import com.muvo.app.data.patrimony
import com.muvo.app.data.stockTrades
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.YearMonth

private val GREEN = Color(0xFF34D399)
private const val MOST_TRADED = "Mais negociados"
private const val ALL = "Todos"
private const val PRICE_BATCH = 40

/** Aba Investir: resumo, carteira, contas e catálogo com cotações. */
@Composable
fun InvestirScreen(api: MuvoApi, onPerguntarBot: ((String) -> Unit)? = null) {
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var accounts by remember { mutableStateOf<List<InvestmentAccount>>(emptyList()) }
    var investments by remember { mutableStateOf<List<com.muvo.app.data.Investment>>(emptyList()) }
    var trades by remember { mutableStateOf<List<com.muvo.app.data.StockTrade>>(emptyList()) }
    var cdi by remember { mutableDoubleStateOf(13.65) }
    var prices by remember { mutableStateOf<Map<String, MarketPrice>>(emptyMap()) }
    var proventosLista by remember { mutableStateOf<List<Provento>>(emptyList()) }
    var tab by remember { mutableIntStateOf(0) }
    // Visão Live (como no site): menu com as seções; null mostra o menu.
    var secao by remember { mutableStateOf<String?>(null) }
    // Caixinha aberta ("turbo", "emergencia", "investimentos") e, dentro dela, a subpágina ("tesouro" ou "acoes").
    var caixinha by remember { mutableStateOf<String?>(null) }
    var subCaixinha by remember { mutableStateOf<String?>(null) }
    // Código pré-preenchido na compra, quando a compra vem de uma linha do catálogo.
    var tradeTicker by remember { mutableStateOf("") }
    var tradePrice by remember { mutableStateOf<Double?>(null) }
    // Tipo pré-selecionado na folha Nova caixinha ("turbo", "emergencia" ou "investimentos").
    var novaCaixinhaTipo by remember { mutableStateOf("investimentos") }
    // Grupo de renda fixa aberto pelo menu de categorias ("CDB" ou "LCI · LCA").
    var rendaFixaGrupo by remember { mutableStateOf("CDB") }
    // Título escolhido nas listas de renda fixa e Tesouro, para registrar a aplicação.
    var aplicarTitulo by remember { mutableStateOf<TituloAplicavel?>(null) }
    // Conta tocada dentro da caixinha (abre as opções de aplicar ou resgatar) e o lançamento pré-preenchido.
    var contaOpcoes by remember { mutableStateOf<InvestmentAccount?>(null) }
    var lancarConta by remember { mutableStateOf<String?>(null) }
    var lancarTipo by remember { mutableStateOf("deposito") }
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
                val acc = async { api.investmentAccounts() }
                val inv = async { api.investments() }
                val rate = async { api.marketCdi() }
                val prov = async { runCatching { api.proventos() }.getOrDefault(emptyList()) }
                val tr = api.stockTrades()
                val held = netQuantity(tr).filterValues { it > 0.0001 }.keys.toList()
                val prices = api.marketPrices(held)
                Loaded(acc.await(), inv.await(), tr, rate.await(), prices, prov.await())
            }
            accounts = data.accounts
            investments = data.investments
            trades = data.trades
            cdi = data.cdi
            prices = data.prices
            proventosLista = data.proventos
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
    val view: PatrimonyView? = if (loading) null else patrimony(accounts, investments, trades, prices, cdi, monthStart, monthEnd, proventosLista)

    // Ajustes pendentes do rebalanceamento: o mesmo plano que a página Metas usa.
    var ajustes by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(reloadTick) {
        ajustes = runCatching {
            withContext(Dispatchers.IO) { api.goalAnalysis().plano?.sugestoes?.size }
        }.getOrNull()
    }

    // Cotações do catálogo visível, em lotes (o servidor aceita até 40 por vez)
    val base = when (kind) {
        "acao" -> STOCK_CATALOG
        "etf" -> ETF_CATALOG
        "bdr" -> BDR_CATALOG
        else -> FII_CATALOG
    }
    val groups = when (kind) {
        "acao" -> STOCK_GROUPS
        "etf" -> ETF_GROUPS
        "bdr" -> BDR_GROUPS
        else -> FII_GROUPS
    }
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

    // Cada aba começa do topo: sem isso a rolagem da Carteira continua valendo nas ações, FIIs, ETFs e BDRs.
    val listaEstado = rememberLazyListState()
    LaunchedEffect(tab, secao, caixinha) { listaEstado.scrollToItem(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listaEstado,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 18.dp, end = 16.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Nas subseções: fechar. Catálogo, Rebalancear e Carteira raiz têm cabeçalho próprio.
            if (secao != null) item {
                val carteiraRaiz = secao == "investimentos" && tab == 0 && caixinha == null
                val catalogoBolsa = secao == "investimentos" && tab == 2 && caixinha == null
                val paginaPropria = catalogoBolsa || secao == "rebalancear"
                if (!carteiraRaiz && !paginaPropria) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(8.dp).background(Color(0xFF10B981), CircleShape))
                        Spacer(Modifier.width(8.dp))
                        Text("MUVO · LIVE", style = SiteLabel, color = SITE_MUTED, modifier = Modifier.weight(1f))
                        if (caixinha == null) {
                            Box(
                                modifier = Modifier.size(44.dp).clickable { secao = null; tab = 0 },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Lucide.X, contentDescription = "Fechar", tint = SITE_MUTED, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                } else if (carteiraRaiz) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Box(
                            modifier = Modifier.size(44.dp).clickable { secao = null; tab = 0 },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Lucide.X, contentDescription = "Fechar", tint = SITE_MUTED, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            error?.let { message ->
                item { Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }

            if (secao == null) {
                item {
                    LiveMenu(
                        patrimonio = view?.totalInvested,
                        ajustes = ajustes,
                        rendaMensal = if (view != null) {
                            rendaHoje(accounts, investments, trades, prices, cdi, proventosLista).total
                        } else {
                            null
                        },
                    ) { destino ->
                        if (destino == "hub") dialog = "hub" else secao = destino
                    }
                }
            } else if (secao == "rebalancear") {
                if (view != null) {
                    item {
                        val ativosReb = netQuantity(trades).filterValues { it > 0.0001 }.size
                        val cxReb = calcularCaixinhas(view, accounts, investments, ativosReb)
                        val fiiValor = netQuantity(trades).filterValues { it > 0.0001 }.entries
                            .filter { detectAssetType(it.key) == "FII" }
                            .sumOf { (t, q) -> q * (prices[t]?.price ?: 0.0) }
                        val totalReb = cxReb.patrimonio
                        fun pctReb(v: Double): Double = if (totalReb > 0) v / totalReb * 100 else 0.0
                        val recs = listOf(
                            RecomendacaoAlocacao("fii", "Fundos imobiliários", pctReb(fiiValor), 40, "Renda mensal sem Imposto de Renda", "fiis"),
                            RecomendacaoAlocacao("turbo", "Turbo e renda fixa", pctReb(cxReb.turbo + cxReb.rendaFixa), 30, "Segurança e rendimento do CDI", "turbo"),
                            RecomendacaoAlocacao("acoes", "Ações", pctReb(cxReb.acoes - fiiValor), 30, "Crescimento e dividendos", "acoes"),
                        )
                        LiveRebalancear(
                            recs = recs,
                            foraReferencia = (100 - recs.sumOf { it.atual }).coerceAtLeast(0.0),
                            onVoltar = { secao = null },
                            onInvestir = { acao ->
                                caixinha = null
                                subCaixinha = null
                                if (acao == "turbo") {
                                    secao = null
                                    dialog = "hub"
                                } else {
                                    secao = "investimentos"
                                    kind = if (acao == "fiis") "fii" else "acao"
                                    filter = MOST_TRADED
                                    tab = 2
                                }
                            },
                        )
                    }
                } else {
                    item { CircularProgressIndicator(modifier = Modifier.padding(vertical = 16.dp)) }
                }
            } else if (secao == "simular") {
                if (view != null) {
                    item { LiveSimulador(view.totalInvested, cdi, onPerguntarBot) }
                } else {
                    item { CircularProgressIndicator(modifier = Modifier.padding(vertical = 16.dp)) }
                }
            } else if (secao != "investimentos") {
                item { LiveEmBreve("Simulador") }
            } else if (view == null) {
                item { CircularProgressIndicator(modifier = Modifier.padding(vertical = 16.dp)) }
            } else if (caixinha != null) {
                val grupo: String = caixinha ?: "investimentos"
                val ativosCx = netQuantity(trades).filterValues { it > 0.0001 }.size
                val cx = calcularCaixinhas(view, accounts, investments, ativosCx)
                val contas = contasDaCaixinha(grupo, accounts)
                val tituloCx = when (grupo) {
                    "turbo" -> "Turbo"
                    "emergencia" -> "Emergência"
                    else -> "Bolsa e renda fixa"
                }
                val totalCx = when (grupo) {
                    "turbo" -> cx.turbo
                    "emergencia" -> cx.emergencia
                    else -> cx.investimentos
                }
                item {
                    LiveCabecalhoCaixinha(
                        voltarLabel = "Caixinhas",
                        titulo = tituloCx,
                        subtitulo = if (grupo == "investimentos") "Renda fixa e ações" else "${contas.size} conta${if (contas.size != 1) "s" else ""}",
                        total = totalCx,
                    ) {
                        caixinha = null
                        subCaixinha = null
                    }
                }
                if (grupo == "investimentos" && subCaixinha == null) {
                    item {
                        CaixinhaLinha(
                            titulo = "Tesouro e renda fixa",
                            subtitulo = "${contas.size} título${if (contas.size != 1) "s" else ""}",
                            valor = cx.rendaFixa,
                            icone = Lucide.Landmark,
                            onClick = { subCaixinha = "tesouro" },
                        )
                    }
                    item {
                        CaixinhaLinha(
                            titulo = "Ações e fundos imobiliários",
                            subtitulo = "$ativosCx ativo${if (ativosCx != 1) "s" else ""}",
                            valor = cx.acoes,
                            icone = Lucide.TrendingUp,
                            onClick = { subCaixinha = "acoes" },
                        )
                    }
                    item {
                        OutlinedButton(
                            onClick = {
                                lancarConta = null
                                lancarTipo = "deposito"
                                dialog = "lancar"
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Lucide.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Investir")
                        }
                    }
                } else if (grupo == "investimentos" && subCaixinha == "tesouro") {
                    item { BlocoTaxasTesouro() }
                    if (contas.isEmpty()) {
                        item { Text("Nenhum título de renda fixa ainda.", color = SITE_MUTED, style = SiteSub) }
                    }
                    items(contas, key = { it.id }) { conta ->
                        Box(modifier = Modifier.clickable { contaOpcoes = conta; dialog = "opcoes_conta" }) {
                            AccountRow(conta, accountBalance(investments, conta.id), resultadoConta(investments, conta.id))
                        }
                    }
                } else if (grupo == "investimentos") {
                    val posicoes = netQuantity(trades).filterValues { it > 0.0001 }.entries
                        .map { (ticker, qty) -> Triple(ticker, qty, prices[ticker]?.price) }
                        .sortedByDescending { (_, qty, price) -> qty * (price ?: 0.0) }
                    item {
                        // Cotações vêm da B3 com atraso: recarregar busca de novo os preços (como o site).
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("A B3 chega com cerca de 15 minutos de atraso.", style = SiteMicro, color = SITE_MUTED, modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = { reloadTick += 1 }) { Text("Atualizar cotações") }
                        }
                    }
                    if (posicoes.isEmpty()) {
                        item { Text("Nenhuma ação ou FII na carteira ainda.", color = SITE_MUTED, style = SiteSub) }
                    }
                    items(posicoes, key = { it.first }) { (ticker, qty, price) ->
                        PositionRow(ticker, qty, price) { fichaTicker = ticker }
                    }
                } else {
                    if (contas.isEmpty()) {
                        item {
                            Text(
                                if (grupo == "turbo") "Nenhuma conta Turbo." else "Nenhuma conta de emergência.",
                                color = SITE_MUTED,
                                style = SiteBody,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                            )
                        }
                    } else {
                        item { Text("CONTAS", style = SiteLabel, color = SITE_MUTED) }
                        items(contas, key = { it.id }) { conta ->
                            val saldo = if (conta.isTurbo) conta.currentBalance else accountBalance(investments, conta.id)
                            Box(modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { contaOpcoes = conta; dialog = "opcoes_conta" }) {
                                AccountRow(conta, saldo, if (conta.isTurbo) null else resultadoConta(investments, conta.id))
                            }
                        }
                        item {
                            Text(
                                "Toque numa conta para aplicar, retirar ou atualizar o valor.",
                                style = SiteMicro,
                                color = SITE_MUTED,
                            )
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = {
                                novaCaixinhaTipo = grupo
                                dialog = "nova_caixinha"
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (grupo == "turbo") "Nova caixinha Turbo" else "Nova reserva de emergência")
                        }
                    }
                }
            } else {
            // Raiz da Carteira: topo unificado → CTA → caixinhas → vencimentos → movimentações.
            if (tab == 0) {
                val ativosRaiz = netQuantity(trades).filterValues { it > 0.0001 }.size
                val cxRaiz = calcularCaixinhas(view, accounts, investments, ativosRaiz)
                item {
                    LiveCarteiraTopo(
                        caixinhas = cxRaiz,
                        rendaMensal = rendaHoje(accounts, investments, trades, prices, cdi, proventosLista).total,
                        onAjustar = { dialog = "caixa" },
                    )
                }
                item {
                    AtalhoRegistrarAplicacao { dialog = "hub" }
                }
                item {
                    LiveCaixinhas(
                        caixinhas = cxRaiz,
                        onNova = {
                            novaCaixinhaTipo = "investimentos"
                            dialog = "nova_caixinha"
                        },
                    ) { selecionada ->
                        caixinha = selecionada
                        subCaixinha = null
                    }
                }
                item { LiveVencimentos(accounts, investments) }
                item { LinhaMovimentacoes(total = investments.size + trades.size) { tab = 3 } }
            } else {
                if (tab == 3) {
                    item { CabecalhoMovimentacoes { tab = 0 } }
                }
            }

            when (tab) {
                0 -> {}
                1 -> {
                    item { LinkVoltarCarteira { tab = 0 } }
                    if (accounts.isEmpty()) {
                        item { Text("Nenhuma conta cadastrada. Crie contas no site para vê-las aqui.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    items(accounts, key = { it.id }) { account ->
                        val balance = if (account.isTurbo) account.currentBalance else accountBalance(investments, account.id)
                        AccountRow(account, balance, if (account.isTurbo) null else resultadoConta(investments, account.id))
                    }
                }
                3 -> {
                    // Uma lista só, por data (como MovementsList do site): aplicações e compras misturadas.
                    val linhas = (
                        investments.map { inv ->
                            val conta = accounts.firstOrNull { it.id == inv.accountId }?.name ?: "Conta"
                            val rotulo = when (inv.type) {
                                "retirada" -> "Resgate"
                                "rendimento" -> "Rendimento"
                                else -> "Aplicação"
                            }
                            LancamentoLinha(
                                data = inv.date,
                                titulo = rotulo,
                                subtitulo = listOf(conta, inv.description).filter { it.isNotBlank() }.joinToString(" · ") + " · " + dataExibida(inv.date),
                                valor = inv.amount,
                                entrada = inv.type != "retirada",
                                pendente = PendingDelete(investment = true, id = inv.id, label = rotulo, valor = inv.amount, data = inv.date),
                            )
                        } + trades.map { t ->
                            val rotulo = if (t.type == "venda") "Venda" else "Compra"
                            LancamentoLinha(
                                data = t.date,
                                titulo = "$rotulo ${t.ticker}",
                                subtitulo = "${quantityText(t.quantity)} × ${moeda(t.pricePerShare)} · ${dataExibida(t.date)}",
                                valor = t.totalAmount,
                                entrada = t.type == "venda",
                                pendente = PendingDelete(investment = false, id = t.id, label = "$rotulo ${t.ticker}", valor = t.totalAmount, data = t.date),
                            )
                        }
                    ).sortedByDescending { it.data }.take(30)
                    if (linhas.isEmpty()) {
                        item { EstadoVazioMovimentacoes() }
                    } else {
                        item {
                            SiteCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
                                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
                                    linhas.forEachIndexed { i, l ->
                                        if (i > 0) Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SITE_CARD_BORDER))
                                        LinhaLancamento(
                                            titulo = l.titulo,
                                            subtitulo = l.subtitulo,
                                            valor = l.valor,
                                            entrada = l.entrada,
                                            onDesfazer = { pendingDelete = l.pendente },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    item {
                        CabecalhoCatalogoBolsa(
                            kind = kind,
                            onKind = { kind = it; filter = MOST_TRADED; query = "" },
                            onVoltar = { tab = 0 },
                            query = query,
                            onQuery = { query = it },
                            filter = filter,
                            onFilter = { filter = it },
                            groups = groups,
                        )
                    }
                    item {
                        val palavra = when (kind) {
                            "acao" -> if (shown.size == 1) "ação" else "ações"
                            "bdr" -> if (shown.size == 1) "BDR" else "BDRs"
                            "etf" -> if (shown.size == 1) "ETF" else "ETFs"
                            else -> if (shown.size == 1) "fundo" else "fundos"
                        }
                        val iconeKind = when (kind) {
                            "fii" -> Lucide.Building2
                            "etf" -> Lucide.LineChart
                            "bdr" -> Lucide.Globe
                            else -> Lucide.TrendingUp
                        }
                        if (shown.isEmpty()) {
                            Text("Nenhum resultado na lista.", style = SiteMicro, color = SITE_MUTED)
                        } else {
                            GrupoListaInvestir("${shown.size} $palavra".uppercase()) {
                                shown.forEachIndexed { index, entry ->
                                    val price = prices[entry.ticker]?.price ?: catalogPrices[entry.ticker]
                                    LinhaAtivoCatalogo(
                                        ticker = entry.ticker,
                                        nome = entry.name,
                                        preco = price?.let { moeda(it) },
                                        detalhe = entry.group.takeIf { it.isNotBlank() },
                                        icone = iconeKind,
                                        onClick = {
                                            tradeTicker = entry.ticker
                                            tradePrice = price
                                            dialog = "trade"
                                        },
                                        onInfo = { fichaTicker = entry.ticker },
                                    )
                                    if (index < shown.lastIndex) DivisorListaInvestir()
                                }
                            }
                        }
                    }
                    item {
                        BotaoCodigoManual(fii = kind == "fii") {
                            tradeTicker = ""
                            tradePrice = null
                            dialog = "trade"
                        }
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
            contaInicial = lancarConta,
            tipoInicial = lancarTipo,
            onSave = { id, type, amount, description, date ->
                dialog = null
                submit { api.addInvestment(id, type, amount, description, date) }
            },
            onDismiss = { dialog = null },
        )
        "trade" -> TradeDialog(
            tickerInicial = tradeTicker,
            precoAtual = tradePrice,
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
        "nova_caixinha" -> NovaCaixinhaDialog(
            tipoInicial = novaCaixinhaTipo,
            onSave = { nova ->
                dialog = null
                val nomeFinal = if (nova.tipo == "emergencia" && !isEmergencyAccountName(nova.nome)) {
                    "${nova.nome} (Emergência)"
                } else {
                    nova.nome
                }
                submit {
                    api.criarCaixinha(
                        name = nomeFinal,
                        institution = nova.instituicao,
                        isTurbo = nova.tipo == "turbo",
                        cdiPercent = nova.cdiPercent,
                        maxRendimento = nova.teto,
                        rateIndex = nova.indice,
                        rateValue = nova.valor,
                        maturity = nova.vencimento,
                        taxExempt = nova.isento,
                    )
                }
            },
            onDismiss = { dialog = null },
        )
        "opcoes_conta" -> contaOpcoes?.let { conta ->
            val saldo = if (conta.isTurbo) conta.currentBalance else accountBalance(investments, conta.id)
            SiteSheet(
                titulo = conta.name,
                descricao = "Hoje: ${moeda(saldo)}",
                onDismiss = { dialog = null },
            ) {
                SiteRow("Aplicar nesta conta", Lucide.ArrowDownLeft) {
                    lancarConta = conta.id
                    lancarTipo = "deposito"
                    dialog = "lancar"
                }
                SiteRow("Resgatar desta conta", Lucide.ArrowUpRight) {
                    lancarConta = conta.id
                    lancarTipo = "retirada"
                    dialog = "lancar"
                }
                if (conta.isTurbo) {
                    SiteRow("Atualizar com o valor do banco", Lucide.RefreshCw) { dialog = "turbo_saldo" }
                }
                SiteRow("Excluir conta", Lucide.Trash2) { dialog = "excluir_conta" }
            }
        }
        "excluir_conta" -> contaOpcoes?.let { conta ->
            val movimentos = investments.count { it.accountId == conta.id }
            SiteSheet(
                titulo = "Excluir conta?",
                descricao = conta.name,
                onDismiss = { dialog = "opcoes_conta" },
            ) {
                Text(
                    "Isso exclui a conta e seus $movimentos movimento${if (movimentos != 1) "s" else ""} para sempre. Não dá para desfazer.",
                    style = SiteBody,
                    color = SITE_MUTED,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .background(SITE_DESTRUCTIVE, RoundedCornerShape(12.dp))
                            .clickable {
                                dialog = null
                                contaOpcoes = null
                                submit { api.deleteInvestmentAccount(conta.id) }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Excluir tudo", style = SiteBodyStrong, color = Color.White)
                    }
                    OutlinedButton(onClick = { dialog = "opcoes_conta" }, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                }
            }
        }
        "turbo_saldo" -> contaOpcoes?.let { conta ->
            TurboSaldoDialog(
                inicial = conta.currentBalance,
                onSave = { novo ->
                    dialog = null
                    submit { api.updateAccountBalance(conta.id, novo) }
                },
                onDismiss = { dialog = null },
            )
        }
        "hub" -> HubInvestir(
            saldoEmConta = if (view != null) {
                calcularCaixinhas(view, accounts, investments, netQuantity(trades).filterValues { it > 0.0001 }.size).emConta
            } else 0.0,
            onAjustarSaldo = { dialog = "caixa" },
            onAplicar = {
                lancarConta = null
                lancarTipo = "deposito"
                dialog = "lancar"
            },
            onNegociar = { dialog = "trade" },
            onRendaFixa = { grupo ->
                rendaFixaGrupo = grupo
                dialog = "renda_fixa"
            },
            onTesouro = { dialog = "tesouro" },
            onCatalogo = {
                dialog = null
                tab = 2
            },
            onCatalogoTipo = { tipo ->
                dialog = null
                kind = tipo
                filter = MOST_TRADED
                tab = 2
            },
            onDismiss = { dialog = null },
        )
        "caixa" -> if (view != null) {
            val atual = calcularCaixinhas(view, accounts, investments, netQuantity(trades).filterValues { it > 0.0001 }.size).emConta
            CashDialog(
                inicial = atual,
                onSave = { novo ->
                    dialog = null
                    submit { api.ajustarSaldoEmConta(novo) }
                },
                onDismiss = { dialog = null },
            )
        }
        "renda_fixa" -> RendaFixaSheet(
            grupo = rendaFixaGrupo,
            onAplicar = { aplicarTitulo = it; dialog = "aplicar_titulo" },
            onDismiss = { dialog = "hub" },
        )
        "tesouro" -> TesouroSheet(
            onAplicar = { aplicarTitulo = it; dialog = "aplicar_titulo" },
            onDismiss = { dialog = "hub" },
        )
        "aplicar_titulo" -> aplicarTitulo?.let { t ->
            AplicarTituloSheet(
                titulo = t,
                onSalvar = { a ->
                    dialog = null
                    submit {
                        val contaId = api.criarCaixinha(
                            name = t.nome,
                            institution = a.instituicao,
                            isTurbo = false,
                            cdiPercent = null,
                            maxRendimento = null,
                            rateIndex = t.indice,
                            rateValue = a.taxa,
                            maturity = a.vencimento,
                            taxExempt = t.isento,
                        )
                        api.addInvestment(contaId, "deposito", a.valor, "Aplicação em ${t.nome}", a.data)
                    }
                },
                onDismiss = { dialog = "hub" },
            )
        }
        "planejamento" -> PainelTelaCheia(onFechar = { dialog = null }) {
            PainelPlanejamentoLive(api, onVoltar = { dialog = null })
        }
        "parcelamentos" -> PainelTelaCheia(onFechar = { dialog = null }) {
            PainelParcelamentosLive(api, onVoltar = { dialog = null })
        }
        else -> Unit
    }

    fichaTicker?.let { alvo ->
        val posicao = netQuantity(trades)[alvo] ?: 0.0
        FichaDialog(
            api = api,
            ticker = alvo,
            quantidade = posicao,
            preco = prices[alvo]?.price ?: catalogPrices[alvo],
            operacoes = trades.count { it.ticker == alvo },
            onExcluida = {
                fichaTicker = null
                reloadTick += 1
            },
            onDismiss = { fichaTicker = null },
        )
    }

    // Folha "Desfazer" no estilo do site (UndoSheet): título com o lançamento, valor e data, e botão vermelho.
    pendingDelete?.let { alvo ->
        SiteSheet(
            titulo = "Desfazer \"${alvo.label}\"?",
            descricao = "${moeda(alvo.valor)} · ${dataExibida(alvo.data)}",
            onDismiss = { pendingDelete = null },
        ) {
            Text(
                "O lançamento é apagado. Os saldos e o patrimônio são recalculados.",
                style = SiteBody,
                color = SITE_MUTED,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .background(SITE_DESTRUCTIVE, RoundedCornerShape(12.dp))
                        .clickable {
                            pendingDelete = null
                            submit {
                                if (alvo.investment) api.deleteInvestment(alvo.id) else api.deleteStockTrade(alvo.id)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Desfazer", style = SiteBodyStrong, color = Color.White)
                }
                OutlinedButton(onClick = { pendingDelete = null }, modifier = Modifier.weight(1f)) { Text("Manter") }
            }
        }
    }
}

private data class PendingDelete(
    val investment: Boolean,
    val id: String,
    val label: String,
    val valor: Double = 0.0,
    val data: String = "",
)

private data class LancamentoLinha(
    val data: String,
    val titulo: String,
    val subtitulo: String,
    val valor: Double,
    val entrada: Boolean,
    val pendente: PendingDelete,
)

/** Atalho discreto da Carteira para abrir o hub de aplicação. */
@Composable
private fun AtalhoRegistrarAplicacao(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("Registrar aplicação", style = SiteBodyStrong, color = SITE_MUTED)
        Icon(Lucide.ChevronRight, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(16.dp))
    }
}

/** Botão "Não achou? Digitar o código" do catálogo, com o texto do site (`copy.manual` e `copy.manualHint`). */
@Composable
private fun BotaoCodigoManual(fii: Boolean, onClick: () -> Unit) {
    val forma = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .background(SITE_CARD_BG, forma)
            .border(1.dp, SITE_CARD_BORDER, forma)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(40.dp).background(Color(0xFF1A1A1A), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Lucide.Plus, contentDescription = null, tint = SITE_FOREGROUND, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Não achou? Digitar o código", style = SiteBodyStrong)
            Text(
                if (fii) "Qualquer fundo imobiliário, com quantidade e preço" else "Qualquer ação da bolsa, com quantidade e preço",
                style = SiteMicro,
                color = SITE_MUTED,
            )
        }
        Icon(Lucide.ChevronRight, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(16.dp))
    }
}

private data class Loaded(
    val accounts: List<InvestmentAccount>,
    val investments: List<com.muvo.app.data.Investment>,
    val trades: List<com.muvo.app.data.StockTrade>,
    val cdi: Double,
    val prices: Map<String, MarketPrice>,
    val proventos: List<Provento>,
)

@Composable
private fun PositionRow(ticker: String, quantity: Double, price: Double?, onOpen: () -> Unit) {
    SiteCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen), padding = 0.dp) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(ticker, style = SiteBody, fontWeight = FontWeight.Bold)
                Text(
                    "${detectAssetType(ticker)} · ${quantityText(quantity)} ${if (quantity == 1.0) "cota" else "cotas"}",
                    style = SiteSub,
                    color = SITE_MUTED,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                if (price == null) {
                    Text("sem cotação", style = SiteSub, color = SITE_MUTED)
                } else {
                    Text(moeda(quantity * price), style = SiteBodyStrong)
                    Text("${moeda(price)} por cota", style = SiteSub, color = SITE_MUTED)
                }
            }
        }
    }
}

@Composable
private fun AccountRow(account: InvestmentAccount, balance: Double, resultado: ResultadoConta? = null) {
    SiteCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
        Row(
            modifier = Modifier.heightIn(min = 56.dp).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(account.name, style = SiteBody, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val sub = if (account.isTurbo) {
                    listOfNotNull(account.institution.ifBlank { null }, "${(account.cdiPercent ?: 115.0).toInt()}% do CDI").joinToString(" · ")
                } else {
                    account.institution
                }
                if (sub.isNotBlank()) {
                    Text(sub, style = SiteMicro, color = SITE_MUTED, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                // Como o Nubank: valor aplicado e valorização da aplicação, com o percentual.
                if (resultado != null && resultado.aplicado > 0) {
                    val pct = resultado.percentual?.let { String.format(java.util.Locale("pt", "BR"), "%.2f", it) } ?: "0,00"
                    val sinal = if (resultado.valorizacao >= 0) "+" else ""
                    Text(
                        "Aplicado ${moeda(resultado.aplicado)}",
                        style = SiteMicro,
                        color = SITE_MUTED,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "Valorização $sinal${moeda(resultado.valorizacao)} ($pct%)",
                        style = SiteMicro,
                        color = if (resultado.valorizacao >= 0) SITE_GREEN_400 else SITE_DESTRUCTIVE,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(moeda(balance), style = SiteBodyStrong)
            Icon(Lucide.ChevronRight, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(16.dp))
        }
    }
}

private val CATALOGO_KINDS = listOf(
    Triple("acao", "Ações", "Ações brasileiras"),
    Triple("fii", "FIIs", "Fundos imobiliários"),
    Triple("etf", "ETFs", "Fundos de índice"),
    Triple("bdr", "BDRs", "Ações globais"),
)

/** Cabeçalho do catálogo: título no padrão do hub, seletor, busca e filtros. */
@Composable
private fun CabecalhoCatalogoBolsa(
    kind: String,
    onKind: (String) -> Unit,
    onVoltar: () -> Unit,
    query: String,
    onQuery: (String) -> Unit,
    filter: String,
    onFilter: (String) -> Unit,
    groups: List<String>,
) {
    val atual = CATALOGO_KINDS.firstOrNull { it.first == kind } ?: CATALOGO_KINDS.first()
    val descricao = when (kind) {
        "acao" -> "Catálogo da B3. Toque para registrar a compra."
        "fii" -> "Renda com FIIs. Toque para registrar a compra."
        "etf" -> "Acompanham um índice. Toque para registrar a compra."
        else -> "Empresas no exterior via B3. Toque para registrar a compra."
    }
    val placeholder = when (kind) {
        "acao" -> "Buscar ação por nome ou código"
        "bdr" -> "Buscar BDR por empresa ou código"
        "etf" -> "Buscar ETF por nome ou código"
        else -> "Buscar fundo por nome ou código"
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(top = 4.dp, end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(atual.third, style = SiteHeading)
                Text(descricao, style = SiteBody, color = SITE_MUTED)
            }
            Box(
                modifier = Modifier.size(44.dp).clickable(onClick = onVoltar),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Lucide.X, contentDescription = "Voltar para a Carteira", tint = SITE_MUTED, modifier = Modifier.size(20.dp))
            }
        }

        val formaSeg = RoundedCornerShape(16.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SITE_CARD_BG, formaSeg)
                .border(1.dp, SITE_CARD_BORDER, formaSeg)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            CATALOGO_KINDS.forEach { (id, rotulo, _) ->
                val selecionado = kind == id
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selecionado) SITE_FOREGROUND else Color.Transparent)
                        .clickable { onKind(id) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        rotulo,
                        style = SiteMicro.copy(fontWeight = FontWeight.Bold),
                        color = if (selecionado) Color(0xFF0D0D0D) else SITE_MUTED,
                    )
                }
            }
        }

        CampoBusca(valor = query, onValor = onQuery, placeholder = placeholder)

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(selected = filter == MOST_TRADED, onClick = { onFilter(MOST_TRADED) }, label = { Text(MOST_TRADED) })
            FilterChip(selected = filter == ALL, onClick = { onFilter(ALL) }, label = { Text(ALL) })
            groups.forEach { g ->
                FilterChip(selected = filter == g, onClick = { onFilter(g) }, label = { Text(g) })
            }
        }
    }
}

/** Campo de busca: lupa, texto e placeholder, no mesmo raio dos cards do Investir. */
@Composable
private fun CampoBusca(valor: String, onValor: (String) -> Unit, placeholder: String) {
    val forma = RoundedCornerShape(16.dp)
    BasicTextField(
        value = valor,
        onValueChange = onValor,
        singleLine = true,
        textStyle = SiteBody.copy(color = SITE_FOREGROUND),
        cursorBrush = SolidColor(SITE_FOREGROUND),
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .background(SITE_CARD_BG, forma)
                    .border(1.dp, SITE_CARD_BORDER, forma)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Lucide.Search, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(16.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (valor.isEmpty()) Text(placeholder, style = SiteBody, color = SITE_MUTED)
                    inner()
                }
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Cabeçalho da lista aberta, como no site: recibo, "ÚLTIMAS MOVIMENTAÇÕES" e botão Fechar. */
@Composable
private fun CabecalhoMovimentacoes(onFechar: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Lucide.Receipt, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(14.dp))
            Text("ÚLTIMAS MOVIMENTAÇÕES", style = SiteLabel, color = SITE_MUTED)
        }
        Box(
            modifier = Modifier.heightIn(min = 44.dp).clickable(onClick = onFechar).padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("Fechar", style = SiteSub, fontWeight = FontWeight.SemiBold, color = SITE_FOREGROUND.copy(alpha = 0.7f))
        }
    }
}

/** Estado vazio do site: caixa de borda tracejada com título e explicação. */
@Composable
private fun EstadoVazioMovimentacoes() {
    val forma = RoundedCornerShape(12.dp)
    val tracejado = SITE_CARD_BORDER
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawRoundRect(
                    color = tracejado,
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                )
            }
            .padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Nenhuma movimentação ainda", style = SiteBody, fontWeight = FontWeight.SemiBold, color = SITE_FOREGROUND.copy(alpha = 0.7f), textAlign = TextAlign.Center)
        Text(
            "Compras, vendas, aplicações e retiradas aparecem aqui. Dá para desfazer qualquer uma.",
            style = SiteTiny,
            color = SITE_MUTED,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/** Lançamento (`MovementsList` do site): ícone de entrada ou saída, título, subtítulo com data, valor e desfazer. */
@Composable
private fun LinhaLancamento(
    titulo: String,
    subtitulo: String,
    valor: Double,
    entrada: Boolean,
    onDesfazer: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(32.dp).background(Color(0xFF1F1F1F), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (entrada) Lucide.ArrowDownLeft else Lucide.ArrowUpRight,
                contentDescription = null,
                tint = SITE_MUTED,
                modifier = Modifier.size(16.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(titulo, style = SiteBody, maxLines = 1)
            Text(subtitulo, style = SiteMicro, color = SITE_MUTED, maxLines = 1)
        }
        Text(moeda(valor), style = SiteBodyStrong)
        Box(
            modifier = Modifier.size(40.dp).clickable(onClick = onDesfazer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Lucide.Undo2, contentDescription = "Desfazer $titulo", tint = SITE_MUTED, modifier = Modifier.size(16.dp))
        }
    }
}

private fun dataExibida(iso: String): String = iso.take(10).split("-").reversed().joinToString("/")

private fun quantityText(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString() else String.format(java.util.Locale("pt", "BR"), "%.4f", value).trimEnd('0').trimEnd(',')
