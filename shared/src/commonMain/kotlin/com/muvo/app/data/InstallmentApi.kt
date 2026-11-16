package com.muvo.app.data

import com.muvo.app.json.JSONArray
import com.muvo.app.json.JSONObject

/** Parcelamento (compra em parcelas), com o progresso de parcelas pagas. */
data class Installment(
    val id: String,
    val description: String,
    val totalAmount: Double,
    val installments: Int,
    val paidInstallments: Int,
    val startDate: String?,
) {
    val remaining: Int get() = (installments - paidInstallments).coerceAtLeast(0)
    val finished: Boolean get() = paidInstallments >= installments
    val installmentValue: Double get() = if (installments > 0) totalAmount / installments else 0.0
}

fun MuvoApi.installments(): List<Installment> {
    val array = JSONArray(request("GET", "/api/parcelamentos"))
    return (0 until array.length()).map { i ->
        val p = array.getJSONObject(i)
        Installment(
            id = p.optString("id"),
            description = p.optString("description"),
            totalAmount = p.optDouble("total_amount", 0.0),
            installments = p.optInt("installments", 0),
            paidInstallments = p.optInt("paid_installments", 0),
            startDate = if (p.isNull("start_date")) null else p.optString("start_date").take(10),
        )
    }
}

fun MuvoApi.addInstallment(description: String, totalAmount: Double, installments: Int, paid: Int, startDate: String?) {
    val body = JSONObject()
        .put("description", description)
        .put("total_amount", totalAmount)
        .put("installments", installments)
        .put("paid_installments", paid)
        .put("start_date", startDate ?: JSONObject.NULO)
    request("POST", "/api/parcelamentos", body)
}

/** Marca quantas parcelas já foram pagas. */
fun MuvoApi.setInstallmentPaid(id: String, paid: Int) {
    request("PATCH", "/api/parcelamentos/$id", JSONObject().put("paid_installments", paid))
}

fun MuvoApi.deleteInstallment(id: String) {
    request("DELETE", "/api/parcelamentos/$id")
}
