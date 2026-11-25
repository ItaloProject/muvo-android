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
    /** Grupo do Plano em que as parcelas entram todo mês; nulo se o parcelamento não está no Plano. */
    val planGroupId: String? = null,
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
            planGroupId = if (p.isNull("plan_group_id")) null else p.optString("plan_group_id").ifBlank { null },
        )
    }
}

/** Cria o parcelamento. Com `planGroupId` (e `startDate`), as parcelas entram no Plano todo mês, como no site. */
fun MuvoApi.addInstallment(
    description: String,
    totalAmount: Double,
    installments: Int,
    paid: Int,
    startDate: String?,
    planGroupId: String? = null,
) {
    val body = JSONObject()
        .put("description", description)
        .put("total_amount", totalAmount)
        .put("installments", installments)
        .put("paid_installments", paid)
        .put("start_date", startDate ?: JSONObject.NULO)
        .put("plan_group_id", planGroupId ?: JSONObject.NULO)
    request("POST", "/api/parcelamentos", body)
}

/**
 * Liga (ou desliga, com `planGroupId` nulo) um parcelamento existente ao Plano.
 * É a edição completa do site: o servidor relança as parcelas nos meses do Plano.
 */
fun MuvoApi.vincularParcelamentoAoPlano(p: Installment, planGroupId: String?, startDate: String?) {
    val body = JSONObject()
        .put("description", p.description)
        .put("total_amount", p.totalAmount)
        .put("installments", p.installments)
        .put("paid_installments", p.paidInstallments)
        .put("start_date", startDate ?: JSONObject.NULO)
        .put("plan_group_id", planGroupId ?: JSONObject.NULO)
    request("PATCH", "/api/parcelamentos/${p.id}", body)
}

/** Marca quantas parcelas já foram pagas. */
fun MuvoApi.setInstallmentPaid(id: String, paid: Int) {
    request("PATCH", "/api/parcelamentos/$id", JSONObject().put("paid_installments", paid))
}

fun MuvoApi.deleteInstallment(id: String) {
    request("DELETE", "/api/parcelamentos/$id")
}
