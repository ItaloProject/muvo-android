package com.muvo.app.data

/** Saldo de uma conta pelos lançamentos: retirada tira, o resto soma. */
fun accountBalance(investments: List<Investment>, accountId: String): Double =
    investments.filter { it.accountId == accountId }
        .sumOf { if (it.type == "retirada") -it.amount else it.amount }

/** Classificação do ativo, igual à de src/lib/stock-utils.ts. */
fun detectAssetType(ticker: String): String {
    val upper = ticker.uppercase().replace(" ", "")
    if (STOCK_CATALOG.any { it.ticker == upper }) return "Ação"
    if (FII_SET.contains(upper) || FII_CATALOG.any { it.ticker == upper }) return "FII"
    if (ETF_SET.contains(upper)) return "ETF"
    if (upper.endsWith("34") || upper.endsWith("35")) return "BDR"
    // Sufixo 11 desconhecido é tratado como FII, a exceção são os tickers com setor cadastrado.
    if (upper.endsWith("11") && !SECTOR_KEYS.contains(upper)) return "FII"
    return "Ação"
}

/** Quantidade líquida (compras menos vendas) por ticker. */
fun netQuantity(trades: List<StockTrade>): Map<String, Double> {
    val map = LinkedHashMap<String, Double>()
    trades.forEach { t ->
        map[t.ticker] = (map[t.ticker] ?: 0.0) + (if (t.type == "venda") -t.quantity else t.quantity)
    }
    return map
}

/** Uma fonte de renda passiva mensal, com o detalhe mostrado ao usuário. */
data class IncomeSource(
    val label: String,
    val value: Double,
    val detail: String,
    /** "registrado" = provento/RF lançados; "estimado" = heurística. */
    val origem: String = "estimado",
)

data class PassiveIncome(val sources: List<IncomeSource>, val total: Double)

private const val FII_MONTHLY_YIELD = 0.0085
private const val DIVIDEND_MONTHLY_YIELD = 0.004

private val PROVENTO_TYPE_LABEL = mapOf(
    "dividendo" to "Dividendo",
    "rendimento" to "Rendimento",
    "juros" to "Juros s/ Capital",
)

private fun toMonthly(annualPercent: Double): Double = (Math.pow(1 + annualPercent / 100, 1.0 / 12) - 1) * 100

/** Soma proventos do mesmo ticker (vários tipos/dias), como em passive-income.ts. */
fun aggregateProventos(proventos: List<Provento>): List<Provento> {
    val map = LinkedHashMap<String, Provento>()
    for (p in proventos) {
        val ticker = p.ticker.uppercase().trim()
        if (ticker.isEmpty() || p.amount <= 0) continue
        val cur = map[ticker]
        map[ticker] = if (cur == null) {
            p.copy(ticker = ticker)
        } else {
            cur.copy(
                amount = cur.amount + p.amount,
                paymentDay = minOf(cur.paymentDay, p.paymentDay),
            )
        }
    }
    return map.values.sortedBy { it.ticker }
}

/** Renda passiva mensal, igual à de src/lib/passive-income.ts: TURBO, proventos, FIIs, RF e dividendos. */
fun passiveIncome(
    accounts: List<InvestmentAccount>,
    investments: List<Investment>,
    trades: List<StockTrade>,
    cdiAnual: Double,
    proventos: List<Provento> = emptyList(),
): PassiveIncome {
    val sources = mutableListOf<IncomeSource>()
    val cdiMensal = toMonthly(cdiAnual) / 100

    // TURBO: estimativa do CDI mensal sobre o saldo
    accounts.filter { it.isTurbo }.forEach { a ->
        val pct = (a.cdiPercent ?: 115.0) / 100
        val value = a.currentBalance * pct * cdiMensal
        if (value > 0) {
            sources.add(
                IncomeSource(a.name, value, "TURBO · ${(a.cdiPercent ?: 115.0).toInt()}% CDI", "estimado"),
            )
        }
    }

    // Proventos cadastrados — fonte da verdade por ticker (não entra na estimativa FII/dividendo)
    val registered = aggregateProventos(proventos)
    val covered = registered.map { it.ticker }.toSet()
    for (p in registered) {
        val tipo = PROVENTO_TYPE_LABEL[p.type] ?: p.type.ifBlank { "Provento" }
        sources.add(
            IncomeSource(p.ticker, p.amount, "Cadastrado · $tipo · dia ${p.paymentDay}", "registrado"),
        )
    }

    // Posições em aberto (quantidade maior que zero), com o capital investido
    val positions = openPositions(trades)

    // FIIs: ~0,85% ao mês só sobre capital sem provento cadastrado
    val fiiCapital = positions
        .filter { detectAssetType(it.ticker) == "FII" && it.ticker.uppercase() !in covered }
        .sumOf { it.invested }
    if (fiiCapital > 0) {
        sources.add(IncomeSource("FIIs", fiiCapital * FII_MONTHLY_YIELD, "~0,85%/mês (estimativa)", "estimado"))
    }

    // Renda fixa (não TURBO): média mensal dos rendimentos lançados
    accounts.filter { !it.isTurbo }.forEach { a ->
        val rends = investments.filter { it.accountId == a.id && it.type == "rendimento" }
        if (rends.isEmpty()) return@forEach
        val byMonth = rends.groupBy { it.date.take(7) }.mapValues { (_, list) -> list.sumOf { it.amount } }
        val avg = byMonth.values.sum() / byMonth.size
        val n = byMonth.size
        sources.add(
            IncomeSource(
                a.name,
                avg,
                "$n ${if (n == 1) "mês registrado" else "meses registrados"}",
                "registrado",
            ),
        )
    }

    // Dividendos de ações, BDR e ETF: ~0,4% ao mês, excluindo tickers já cadastrados
    val dividendCapital = positions.filter {
        val kind = detectAssetType(it.ticker)
        (kind == "Ação" || kind == "BDR" || kind == "ETF") && it.ticker.uppercase() !in covered
    }.sumOf { it.invested }
    if (dividendCapital > 0) {
        sources.add(
            IncomeSource(
                "Dividendos de ações",
                dividendCapital * DIVIDEND_MONTHLY_YIELD,
                "~0,4%/mês (estimativa)",
                "estimado",
            ),
        )
    }

    return PassiveIncome(sources, sources.sumOf { it.value })
}

private data class Position(val ticker: String, val quantity: Double, val invested: Double)

private fun openPositions(trades: List<StockTrade>): List<Position> {
    val map = LinkedHashMap<String, Pair<Double, Double>>()
    trades.forEach { t ->
        val (qty, invested) = map[t.ticker] ?: (0.0 to 0.0)
        map[t.ticker] = if (t.type == "compra") {
            (qty + t.quantity) to (invested + t.totalAmount)
        } else {
            (qty - t.quantity) to (invested - t.totalAmount)
        }
    }
    return map.filter { it.value.first > 0.0001 }
        .map { (ticker, v) -> Position(ticker, v.first, maxOf(0.0, v.second)) }
}

/** Tipo usado na renda passiva (mesma regra simples do site, sem o catálogo). */
private fun detectPassiveKind(ticker: String): String {
    val upper = ticker.uppercase().replace(" ", "")
    if (upper.endsWith("34") || upper.endsWith("35")) return "BDR"
    if (upper.endsWith("11")) return "FII"
    return "Ação"
}

/**
 * Renda do mês da página Metas, como em investimentos-app.tsx: registrada (renda fixa com rendimentos lançados)
 * e estimada (TURBO, FIIs e ações). FIIs e ações usam a cotação atual, e o investido quando não há cotação.
 */
data class RendaHoje(val registrada: Double, val estimada: Double) {
    val total: Double get() = registrada + estimada
}

/** Uma fonte de renda da carteira, como os cartões de "Fontes de renda" do site. */
data class FonteRenda(
    val nome: String,
    val tipo: String,
    /** "registrado" quando a renda vem dos rendimentos lançados; "estimado" quando é uma taxa média. */
    val origem: String,
    val rendaMensal: Double,
    val capital: Double,
    val badge: String,
)

/** Fontes de renda da carteira (porta de investorData em investimentos-app.tsx). */
fun fontesDeRenda(
    accounts: List<InvestmentAccount>,
    investments: List<Investment>,
    trades: List<StockTrade>,
    prices: Map<String, MarketPrice>,
    cdiAnual: Double,
    proventos: List<Provento> = emptyList(),
): List<FonteRenda> {
    val cdiMensal = toMonthly(cdiAnual) / 100
    val fontes = mutableListOf<FonteRenda>()
    accounts.filter { it.isTurbo }.forEach { a ->
        val cdi = a.cdiPercent ?: 115.0
        fontes += FonteRenda(
            nome = a.name,
            tipo = "TURBO",
            origem = "estimado",
            rendaMensal = a.currentBalance * (cdi / 100) * cdiMensal,
            capital = a.currentBalance,
            badge = "TURBO · ${cdi.toInt()}% CDI",
        )
    }

    val positions = openPositions(trades)
    fun capital(p: Position): Double = prices[p.ticker]?.let { it.price * p.quantity } ?: p.invested
    val registered = aggregateProventos(proventos)
    val covered = registered.map { it.ticker }.toSet()
    val capitalPorTicker = positions.associate { it.ticker.uppercase() to capital(it) }

    for (p in registered) {
        val tipo = detectAssetType(p.ticker)
        val tipoLabel = PROVENTO_TYPE_LABEL[p.type] ?: p.type.ifBlank { "Provento" }
        fontes += FonteRenda(
            nome = p.ticker,
            tipo = tipo,
            origem = "registrado",
            rendaMensal = p.amount,
            capital = capitalPorTicker[p.ticker] ?: 0.0,
            badge = "Cadastrado · $tipoLabel · dia ${p.paymentDay}",
        )
    }

    val fiiCapital = positions
        .filter { detectAssetType(it.ticker) == "FII" && it.ticker.uppercase() !in covered }
        .sumOf { capital(it) }
    if (fiiCapital > 0) {
        fontes += FonteRenda(
            nome = "FIIs",
            tipo = "FII",
            origem = "estimado",
            rendaMensal = fiiCapital * FII_MONTHLY_YIELD,
            capital = fiiCapital,
            badge = "~0,85%/mês (estimativa)",
        )
    }
    val dividendCapital = positions.filter {
        val tipo = detectAssetType(it.ticker)
        (tipo == "Ação" || tipo == "BDR" || tipo == "ETF") && it.ticker.uppercase() !in covered
    }.sumOf { capital(it) }
    if (dividendCapital > 0) {
        fontes += FonteRenda(
            nome = "Dividendos de ações",
            tipo = "Ação",
            origem = "estimado",
            rendaMensal = dividendCapital * DIVIDEND_MONTHLY_YIELD,
            capital = dividendCapital,
            badge = "~0,4%/mês (estimativa)",
        )
    }

    accounts.filter { !it.isTurbo }.forEach { a ->
        val rends = investments.filter { it.accountId == a.id && it.type == "rendimento" }
        if (rends.isEmpty()) return@forEach
        val porMes = rends.groupBy { it.date.take(7) }.values.map { lista -> lista.sumOf { it.amount } }
        val plural = if (porMes.size != 1) "es" else ""
        fontes += FonteRenda(
            nome = a.name,
            tipo = "Renda Fixa",
            origem = "registrado",
            rendaMensal = porMes.sum() / porMes.size,
            capital = accountBalance(investments, a.id),
            badge = "${porMes.size} mês$plural registrado${if (porMes.size != 1) "s" else ""}",
        )
    }
    return fontes
}

fun rendaHoje(
    accounts: List<InvestmentAccount>,
    investments: List<Investment>,
    trades: List<StockTrade>,
    prices: Map<String, MarketPrice>,
    cdiAnual: Double,
    proventos: List<Provento> = emptyList(),
): RendaHoje {
    val fontes = fontesDeRenda(accounts, investments, trades, prices, cdiAnual, proventos)
    return RendaHoje(
        registrada = fontes.filter { it.origem == "registrado" }.sumOf { it.rendaMensal },
        estimada = fontes.filter { it.origem == "estimado" }.sumOf { it.rendaMensal },
    )
}

/** Rendimentos lançados somados por mês (AAAA-MM), do mais antigo para o mais novo. */
fun rendimentosPorMes(investments: List<Investment>): List<Pair<String, Double>> =
    investments.filter { it.type == "rendimento" }
        .groupBy { it.date.take(7) }
        .map { (mes, lista) -> mes to lista.sumOf { it.amount } }
        .sortedBy { it.first }

/** Resumo do patrimônio mostrado no Início. */
data class PatrimonyView(
    val totalInvested: Double,
    val monthDeposits: Double,
    val passive: PassiveIncome,
)

/** Totais do Início, calculados como em src/app/page.tsx. */
fun patrimony(
    accounts: List<InvestmentAccount>,
    investments: List<Investment>,
    trades: List<StockTrade>,
    prices: Map<String, MarketPrice>,
    cdiAnual: Double,
    monthStart: String,
    monthEnd: String,
    proventos: List<Provento> = emptyList(),
): PatrimonyView {
    val rendaFixa = accounts.sumOf { if (it.isTurbo) it.currentBalance else accountBalance(investments, it.id) }
    val net = netQuantity(trades)
    val acoes = net.entries.sumOf { (ticker, qty) -> qty * (prices[ticker]?.price ?: 0.0) }
    val totalInvested = rendaFixa + acoes

    val stockPurchases = trades.filter { it.type == "compra" && it.date >= monthStart && it.date <= monthEnd }
        .sumOf { it.totalAmount }
    val monthDeposits = investments
        .filter { (it.type == "deposito" || it.type == "rendimento") && it.date >= monthStart && it.date <= monthEnd }
        .sumOf { it.amount } + stockPurchases

    return PatrimonyView(
        totalInvested = totalInvested,
        monthDeposits = monthDeposits,
        passive = passiveIncome(accounts, investments, trades, cdiAnual, proventos),
    )
}

/** Resultado de uma conta: o que foi aplicado (depósitos menos retiradas) e o quanto ela valorizou (rendimentos). */
data class ResultadoConta(val aplicado: Double, val valorizacao: Double) {
    /** Valorização em % sobre o aplicado; null quando nada foi aplicado. */
    val percentual: Double? get() = if (aplicado > 0) valorizacao / aplicado * 100 else null
}

fun resultadoConta(investments: List<Investment>, accountId: String): ResultadoConta {
    val lancamentos = investments.filter { it.accountId == accountId }
    val aplicado = lancamentos.filter { it.type == "deposito" }.sumOf { it.amount } -
        lancamentos.filter { it.type == "retirada" }.sumOf { it.amount }
    val valorizacao = lancamentos.filter { it.type == "rendimento" }.sumOf { it.amount }
    return ResultadoConta(aplicado, valorizacao)
}
