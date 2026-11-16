package com.muvo.app.data

import com.muvo.app.json.JSONObject
import io.ktor.client.request.request
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.runBlocking

/** Taxas de compra do Tesouro Direto do último dia publicado, por id do catálogo. */
data class TesouroTaxas(val date: String?, val rates: Map<String, Double>)

/**
 * Taxas do Tesouro pela rota pública /api/tesouro-rates (a mesma que o site usa).
 * Não precisa de login: o servidor responde do cache que o cron atualiza. Null se não der para ler.
 */
fun tesouroTaxas(): TesouroTaxas? = runCatching {
    runBlocking {
        val response = clienteHttp().request("$BASE_URL/api/tesouro-rates")
        if (!response.status.isSuccess()) return@runBlocking null
        val json = JSONObject(response.bodyAsText())
        val taxas = json.optJSONObject("rates") ?: return@runBlocking null
        val mapa = taxas.keys().asSequence().associateWith { taxas.optDouble(it) }.filterValues { !it.isNaN() }
        TesouroTaxas(
            date = if (json.isNull("date")) null else json.optString("date").ifBlank { null },
            rates = mapa,
        )
    }
}.getOrNull()
