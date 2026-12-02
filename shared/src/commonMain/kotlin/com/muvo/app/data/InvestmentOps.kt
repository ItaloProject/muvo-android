package com.muvo.app.data

import com.muvo.app.formato.arredondar

import com.muvo.app.json.JSONObject

/** Lançamento numa conta: "deposito" (aplicar), "retirada" (resgatar) ou "rendimento". */
fun MuvoApi.addInvestment(accountId: String, type: String, amount: Double, description: String, date: String) {
    val body = JSONObject()
        .put("account_id", accountId)
        .put("type", type)
        .put("amount", amount)
        .put("description", description)
        .put("date", date)
    request("POST", "/api/investments", body)
}

fun MuvoApi.deleteInvestment(id: String) {
    request("DELETE", "/api/investments/$id")
}

/** Compra ou venda de ação ou FII. O total precisa bater com quantidade × preço (o servidor confere). */
fun MuvoApi.addStockTrade(ticker: String, type: String, quantity: Double, pricePerShare: Double, date: String) {
    val total = arredondar(quantity * pricePerShare * 100) / 100.0
    val body = JSONObject()
        .put("ticker", ticker)
        .put("type", type)
        .put("quantity", quantity)
        .put("price_per_share", pricePerShare)
        .put("total_amount", total)
        .put("date", date)
    request("POST", "/api/stock-trades", body)
}

fun MuvoApi.deleteStockTrade(id: String) {
    request("DELETE", "/api/stock-trades/$id")
}

/** Nova conta de investimento comum (não TURBO). */
fun MuvoApi.createInvestmentAccount(name: String, institution: String) {
    val body = JSONObject()
        .put("name", name)
        .put("institution", institution)
        .put("is_turbo", false)
    request("POST", "/api/investment-accounts", body)
}

/**
 * Caixinha com tipo, taxa e teto, com o mesmo corpo de createInvestmentAccountWithTurbo do site.
 * TURBO manda cdi_percent e max_rendimento; as outras mandam o indexador (rate_index, rate_value, maturity, tax_exempt).
 */
fun MuvoApi.criarCaixinha(
    name: String,
    institution: String,
    isTurbo: Boolean,
    cdiPercent: Double?,
    maxRendimento: Double?,
    rateIndex: String?,
    rateValue: Double,
    maturity: String?,
    taxExempt: Boolean,
): String {
    val body = JSONObject()
        .put("name", name)
        .put("institution", institution)
        .put("is_turbo", isTurbo)
    if (isTurbo) {
        body.put("cdi_percent", cdiPercent ?: JSONObject.NULO)
        body.put("max_rendimento", maxRendimento ?: JSONObject.NULO)
    } else if (rateIndex != null) {
        body.put("rate_index", rateIndex)
        body.put("rate_value", rateValue)
        body.put("maturity", maturity ?: JSONObject.NULO)
        body.put("tax_exempt", taxExempt)
    }
    // Devolve o id da conta criada, para registrar a primeira aplicação nela.
    return JSONObject(request("POST", "/api/investment-accounts", body)).optString("id")
}

/** Exclui a conta e todos os lançamentos dela (DELETE /api/investment-accounts/{id}, como o site). */
fun MuvoApi.deleteInvestmentAccount(id: String) {
    request("DELETE", "/api/investment-accounts/$id")
}

/** Remove uma ação ou FII da carteira apagando todas as operações dela (o site só apaga operação por operação). */
fun MuvoApi.deleteStockPosition(ticker: String) {
    stockTrades().filter { it.ticker == ticker }.forEach { deleteStockTrade(it.id) }
}

/** Atualiza o saldo de uma conta Turbo com o valor que o banco mostra (PATCH /api/investment-accounts/{id}). */
fun MuvoApi.updateAccountBalance(id: String, currentBalance: Double): JSONObject =
    JSONObject(request("PATCH", "/api/investment-accounts/$id", JSONObject().put("current_balance", currentBalance)))
