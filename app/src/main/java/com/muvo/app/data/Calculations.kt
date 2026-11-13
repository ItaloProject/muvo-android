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
data class IncomeSource(val label: String, val value: Double, val detail: String)

data class PassiveIncome(val sources: List<IncomeSource>, val total: Double)

private const val FII_MONTHLY_YIELD = 0.0085
private const val DIVIDEND_MONTHLY_YIELD = 0.004

private fun toMonthly(annualPercent: Double): Double = (Math.pow(1 + annualPercent / 100, 1.0 / 12) - 1) * 100

/** Renda passiva mensal, igual à de src/lib/passive-income.ts: TURBO, FIIs, renda fixa e dividendos. */
fun passiveIncome(
    accounts: List<InvestmentAccount>,
    investments: List<Investment>,
    trades: List<StockTrade>,
    cdiAnual: Double,
): PassiveIncome {
    val sources = mutableListOf<IncomeSource>()
    val cdiMensal = toMonthly(cdiAnual) / 100

    // TURBO: estimativa do CDI mensal sobre o saldo
    accounts.filter { it.isTurbo }.forEach { a ->
        val pct = (a.cdiPercent ?: 115.0) / 100
        val value = a.currentBalance * pct * cdiMensal
        if (value > 0) sources.add(IncomeSource(a.name, value, "TURBO · ${(a.cdiPercent ?: 115.0).toInt()}% CDI"))
    }

    // Posições em aberto (quantidade maior que zero), com o capital investido
    val positions = openPositions(trades)

    // FIIs: ~0,85% ao mês sobre o capital
    val fiiCapital = positions.filter { detectPassiveKind(it.ticker) == "FII" }.sumOf { it.invested }
    if (fiiCapital > 0) {
        sources.add(IncomeSource("FIIs", fiiCapital * FII_MONTHLY_YIELD, "~0,85%/mês (estimativa)"))
    }

    // Renda fixa (não TURBO): média mensal dos rendimentos lançados
    accounts.filter { !it.isTurbo }.forEach { a ->
        val rends = investments.filter { it.accountId == a.id && it.type == "rendimento" }
        if (rends.isEmpty()) return@forEach
        val byMonth = rends.groupBy { it.date.take(7) }.mapValues { (_, list) -> list.sumOf { it.amount } }
        val avg = byMonth.values.sum() / byMonth.size
        val n = byMonth.size
        sources.add(IncomeSource(a.name, avg, "$n ${if (n == 1) "mês registrado" else "meses registrados"}"))
    }

    // Dividendos de ações, BDR e ETF: ~0,4% ao mês
    val dividendCapital = positions.filter {
        val kind = detectPassiveKind(it.ticker)
        kind == "Ação" || kind == "BDR" || kind == "ETF"
    }.sumOf { it.invested }
    if (dividendCapital > 0) {
        sources.add(IncomeSource("Dividendos de ações", dividendCapital * DIVIDEND_MONTHLY_YIELD, "~0,4%/mês (estimativa)"))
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

fun rendaHoje(
    accounts: List<InvestmentAccount>,
    investments: List<Investment>,
    trades: List<StockTrade>,
    prices: Map<String, MarketPrice>,
    cdiAnual: Double,
): RendaHoje {
    val cdiMensal = toMonthly(cdiAnual) / 100
    var estimada = 0.0
    accounts.filter { it.isTurbo }.forEach { a ->
        estimada += a.currentBalance * ((a.cdiPercent ?: 115.0) / 100) * cdiMensal
    }

    val positions = openPositions(trades)
    fun capital(p: Position): Double = prices[p.ticker]?.let { it.price * p.quantity } ?: p.invested
    val fiiCapital = positions.filter { detectAssetType(it.ticker) == "FII" }.sumOf { capital(it) }
    if (fiiCapital > 0) estimada += fiiCapital * FII_MONTHLY_YIELD
    val dividendCapital = positions.filter {
        val tipo = detectAssetType(it.ticker)
        tipo == "Ação" || tipo == "BDR" || tipo == "ETF"
    }.sumOf { capital(it) }
    if (dividendCapital > 0) estimada += dividendCapital * DIVIDEND_MONTHLY_YIELD

    val registrada = accounts.filter { !it.isTurbo }.sumOf { a ->
        val rends = investments.filter { it.accountId == a.id && it.type == "rendimento" }
        if (rends.isEmpty()) 0.0
        else {
            val porMes = rends.groupBy { it.date.take(7) }.values.map { lista -> lista.sumOf { it.amount } }
            porMes.sum() / porMes.size
        }
    }
    return RendaHoje(registrada, estimada)
}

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
        passive = passiveIncome(accounts, investments, trades, cdiAnual),
    )
}
