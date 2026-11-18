package com.muvo.app.data

import org.json.JSONArray
import org.json.JSONObject

/** Conta de investimento (inclui as caixinhas TURBO). */
data class InvestmentAccount(
    val id: String,
    val name: String,
    val institution: String,
    val currentBalance: Double,
    val isTurbo: Boolean,
    val cdiPercent: Double?,
    /** Vencimento do título (aaaa-mm-dd), quando a aplicação tem data. Turbo e caixinhas sem data ficam null. */
    val maturity: String? = null,
    val rateIndex: String? = null,
    val rateValue: Double? = null,
)

/** Aplicação, resgate ou rendimento lançado numa conta. */
data class Investment(
    val id: String,
    val accountId: String,
    val type: String,
    val amount: Double,
    val description: String,
    val date: String,
)

/** Compra ou venda de ação ou FII. */
data class StockTrade(
    val id: String,
    val ticker: String,
    val type: String,
    val quantity: Double,
    val pricePerShare: Double,
    val totalAmount: Double,
    val date: String,
)

/** Cotação de mercado de um papel. */
data class MarketPrice(val ticker: String, val price: Double, val changePct: Double?)

/** CDI anual usado nas contas, com o mesmo valor de reserva do site. */
const val FALLBACK_CDI = 13.65

private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }

fun MuvoApi.investmentAccounts(): List<InvestmentAccount> = request("GET", "/api/investment-accounts")
    .let { JSONArray(it).objects() }
    .map { a ->
        InvestmentAccount(
            id = a.optString("id"),
            name = a.optString("name"),
            institution = a.optString("institution"),
            currentBalance = a.optDouble("current_balance", 0.0),
            isTurbo = a.optBoolean("is_turbo", false),
            cdiPercent = if (a.isNull("cdi_percent")) null else a.optDouble("cdi_percent"),
            maturity = if (a.isNull("maturity")) null else a.optString("maturity").ifBlank { null },
            rateIndex = if (a.isNull("rate_index")) null else a.optString("rate_index").ifBlank { null },
            rateValue = if (a.isNull("rate_value")) null else a.optDouble("rate_value"),
        )
    }

fun MuvoApi.investments(): List<Investment> = request("GET", "/api/investments")
    .let { JSONArray(it).objects() }
    .map { i ->
        Investment(
            id = i.optString("id"),
            accountId = i.optString("account_id"),
            type = i.optString("type"),
            amount = i.optDouble("amount", 0.0),
            description = i.optString("description"),
            date = i.optString("date").take(10),
        )
    }

fun MuvoApi.stockTrades(): List<StockTrade> = request("GET", "/api/stock-trades")
    .let { JSONArray(it).objects() }
    .map { t ->
        StockTrade(
            id = t.optString("id"),
            ticker = t.optString("ticker").uppercase(),
            type = t.optString("type"),
            quantity = t.optDouble("quantity", 0.0),
            pricePerShare = t.optDouble("price_per_share", 0.0),
            totalAmount = t.optDouble("total_amount", 0.0),
            date = t.optString("date").take(10),
        )
    }

/** CDI anual atual do mercado (BCB), ou o valor de reserva se a consulta falhar. */
fun MuvoApi.marketCdi(): Double = runCatching {
    JSONObject(request("GET", "/api/market-rates")).optDouble("cdiAnual", FALLBACK_CDI)
}.getOrDefault(FALLBACK_CDI)

/** Cotação do dólar em reais e variação do dia (R$); null se estiver indisponível. */
data class DollarQuote(val bid: Double, val change: Double)

fun MuvoApi.marketDollar(): DollarQuote? = runCatching {
    val o = JSONObject(request("GET", "/api/dollar"))
    if (o.isNull("bid")) null else DollarQuote(o.getDouble("bid"), o.optDouble("change", 0.0))
}.getOrNull()

/** Cotações de mercado dos tickers pedidos (atraso de cerca de 15 minutos na B3). */
fun MuvoApi.marketPrices(tickers: List<String>): Map<String, MarketPrice> {
    if (tickers.isEmpty()) return emptyMap()
    val joined = tickers.joinToString(",")
    return runCatching {
        JSONArray(request("GET", "/api/market-quotes?tickers=$joined")).objects().associate { q ->
            val ticker = q.optString("ticker")
            ticker to MarketPrice(
                ticker = ticker,
                price = q.optDouble("price", 0.0),
                changePct = if (q.isNull("changePct")) null else q.optDouble("changePct"),
            )
        }
    }.getOrDefault(emptyMap())
}
