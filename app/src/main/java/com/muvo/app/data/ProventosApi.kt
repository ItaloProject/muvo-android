package com.muvo.app.data

import org.json.JSONArray
import org.json.JSONObject

/** Provento (dividendo, JCP ou rendimento) recebido de um papel. */
data class Provento(
    val id: String,
    val ticker: String,
    val amount: Double,
    val paymentDay: Int,
    val type: String,
)

/** Ficha enxuta do papel (GET /api/stock-details/{ticker}). */
data class StockInfo(
    val name: String,
    val segmento: String?,
    val pl: Double?,
    val dividendYieldPct: Double?,
    val minimo52s: Double?,
    val maximo52s: Double?,
    val ultimoProvento: Double?,
    val ultimoProventoTipo: String?,
)

private fun JSONObject.optDoubleOrNull(key: String): Double? = if (isNull(key) || !has(key)) null else optDouble(key)

fun MuvoApi.proventos(): List<Provento> {
    val array = JSONArray(request("GET", "/api/proventos"))
    return (0 until array.length()).map { i ->
        val p = array.getJSONObject(i)
        Provento(
            id = p.optString("id"),
            ticker = p.optString("ticker"),
            amount = p.optDouble("amount", 0.0),
            paymentDay = p.optInt("payment_day", 1),
            type = p.optString("type"),
        )
    }
}

fun MuvoApi.addProvento(ticker: String, amount: Double, paymentDay: Int, type: String) {
    val body = JSONObject()
        .put("ticker", ticker)
        .put("amount", amount)
        .put("payment_day", paymentDay)
        .put("type", type)
    request("POST", "/api/proventos", body)
}

fun MuvoApi.deleteProvento(id: String) {
    request("DELETE", "/api/proventos/$id")
}

/** Ficha do papel, ou null se o servidor não achar dados dele. */
fun MuvoApi.stockInfo(ticker: String): StockInfo? = runCatching {
    val s = JSONObject(request("GET", "/api/stock-details/$ticker"))
    StockInfo(
        name = s.optString("name"),
        segmento = if (s.isNull("segmento")) null else s.optString("segmento").ifBlank { null },
        pl = s.optDoubleOrNull("pl"),
        dividendYieldPct = s.optDoubleOrNull("dividendYieldPct"),
        minimo52s = s.optDoubleOrNull("minimo52s"),
        maximo52s = s.optDoubleOrNull("maximo52s"),
        ultimoProvento = s.optDoubleOrNull("ultimoProvento"),
        ultimoProventoTipo = if (s.isNull("ultimoProventoTipo")) null else s.optString("ultimoProventoTipo").ifBlank { null },
    )
}.getOrNull()
