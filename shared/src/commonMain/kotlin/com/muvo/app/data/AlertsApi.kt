package com.muvo.app.data

import com.muvo.app.json.JSONObject

/** Aviso da carteira: queda de preço, dinheiro parado, vencimento ou Imposto de Renda. */
data class Alerta(
    val id: String,
    val alta: Boolean,
    val titulo: String,
    val detalhe: String,
)

fun MuvoApi.alertas(): List<Alerta> {
    val lista = JSONObject(request("GET", "/api/alerts")).optJSONArray("alerts") ?: return emptyList()
    return (0 until lista.length()).map { i ->
        val a = lista.getJSONObject(i)
        Alerta(
            id = a.optString("id"),
            alta = a.optString("nivel") == "alta",
            titulo = a.optString("titulo"),
            detalhe = a.optString("detalhe"),
        )
    }
}
