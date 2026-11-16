package com.muvo.app.data

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Taxas de compra do Tesouro Direto do último dia publicado, por id do catálogo. */
data class TesouroTaxas(val date: String?, val rates: Map<String, Double>)

private val clienteTesouro = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(30, TimeUnit.SECONDS)
    .build()

/**
 * Taxas do Tesouro pela rota pública /api/tesouro-rates (a mesma que o site usa).
 * Não precisa de login: o servidor responde do cache que o cron atualiza. Null se não der para ler.
 */
fun tesouroTaxas(): TesouroTaxas? = runCatching {
    val request = Request.Builder().url("$BASE_URL/api/tesouro-rates").build()
    clienteTesouro.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return@use null
        val json = JSONObject(response.body?.string().orEmpty())
        val taxas = json.optJSONObject("rates") ?: return@use null
        val mapa = taxas.keys().asSequence().associateWith { taxas.optDouble(it) }.filterValues { !it.isNaN() }
        TesouroTaxas(
            date = if (json.isNull("date")) null else json.optString("date").ifBlank { null },
            rates = mapa,
        )
    }
}.getOrNull()
