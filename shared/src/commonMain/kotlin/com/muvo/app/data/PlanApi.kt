package com.muvo.app.data

import com.muvo.app.json.JSONArray
import com.muvo.app.json.JSONObject

/** Grupo do planejamento. `doneMonths` são os meses em que o grupo foi marcado como feito. */
data class PlanGroup(
    val id: String,
    val name: String,
    val color: String,
    val doneMonths: Set<String>,
)

/** Receita do mês; a renda do mês é a soma das receitas. */
data class Income(val id: String, val description: String, val amount: Double)

private fun JSONObject.doneMonths(): Set<String> {
    val array = optJSONArray("done_months") ?: return emptySet()
    return (0 until array.length()).map { array.getString(it) }.toSet()
}

// ── Grupos ────────────────────────────────────────────────────────────────

fun MuvoApi.planGroups(): List<PlanGroup> {
    val array = JSONArray(request("GET", "/api/plan-groups"))
    return (0 until array.length()).map { i ->
        val g = array.getJSONObject(i)
        PlanGroup(
            id = g.optString("id"),
            name = g.optString("name"),
            color = g.optString("color", "#8B5CF6"),
            doneMonths = g.doneMonths(),
        )
    }
}

fun MuvoApi.createPlanGroup(name: String, color: String) {
    createPlanGroupReturning(name, color)
}

fun MuvoApi.createPlanGroupReturning(name: String, color: String): PlanGroup {
    val g = JSONObject(request("POST", "/api/plan-groups", JSONObject().put("name", name).put("color", color)))
    return PlanGroup(
        id = g.optString("id"),
        name = g.optString("name"),
        color = g.optString("color", color),
        doneMonths = g.doneMonths(),
    )
}

fun MuvoApi.updatePlanGroup(id: String, name: String, color: String) {
    request("PATCH", "/api/plan-groups/$id", JSONObject().put("name", name).put("color", color))
}

fun MuvoApi.deletePlanGroup(id: String) {
    request("DELETE", "/api/plan-groups/$id")
}

/** Marca ou desmarca o grupo como feito no mês; devolve os meses feitos atualizados. */
fun MuvoApi.setPlanGroupDone(id: String, month: String, done: Boolean): Set<String> {
    val response = request("PUT", "/api/plan-groups/$id/done", JSONObject().put("month", month).put("done", done))
    return runCatching { JSONObject(response).doneMonths() }.getOrDefault(emptySet())
}

// ── Itens ─────────────────────────────────────────────────────────────────

fun MuvoApi.createPlanItem(
    month: String,
    groupId: String,
    name: String,
    type: String,
    planned: Double,
    actual: Double,
): PlanItem {
    val body = JSONObject()
        .put("group_id", groupId)
        .put("month", month)
        .put("name", name)
        .put("type", type)
        .put("planned", planned)
        .put("actual", actual)
    return JSONObject(request("POST", "/api/plan-items", body)).toPlanItem()
}

fun MuvoApi.updatePlanItem(
    id: String,
    groupId: String,
    name: String,
    type: String,
    planned: Double,
    actual: Double,
) {
    val body = JSONObject()
        .put("group_id", groupId)
        .put("name", name)
        .put("type", type)
        .put("planned", planned)
        .put("actual", actual)
    request("PATCH", "/api/plan-items/$id", body)
}

fun MuvoApi.deletePlanItem(id: String) {
    request("DELETE", "/api/plan-items/$id")
}

/** Marca ou desmarca o item como pago; devolve os meses feitos do grupo, que o servidor atualiza. */
fun MuvoApi.setPlanItemPaid(id: String, paid: Boolean): Set<String> {
    val response = request("PUT", "/api/plan-items/$id/paid", JSONObject().put("paid", paid))
    return runCatching { JSONObject(response).doneMonths() }.getOrDefault(emptySet())
}

// ── Receitas (renda do mês) ───────────────────────────────────────────────

fun MuvoApi.planIncomes(month: String): List<Income> {
    val array = JSONObject(request("GET", "/api/plan-income?month=$month")).optJSONArray("incomes") ?: return emptyList()
    return (0 until array.length()).map { i ->
        val r = array.getJSONObject(i)
        Income(id = r.optString("id"), description = r.optString("description"), amount = r.optDouble("amount", 0.0))
    }
}

fun MuvoApi.addPlanIncome(month: String, description: String, amount: Double) {
    addPlanIncomeReturning(month, description, amount)
}

fun MuvoApi.addPlanIncomeReturning(month: String, description: String, amount: Double): List<Income> {
    val res = JSONObject(request("POST", "/api/plan-income", JSONObject().put("month", month).put("description", description).put("amount", amount)))
    val array = res.optJSONArray("incomes") ?: return planIncomes(month)
    return (0 until array.length()).map { i ->
        val r = array.getJSONObject(i)
        Income(id = r.optString("id"), description = r.optString("description"), amount = r.optDouble("amount", 0.0))
    }
}

/** Copia as receitas de outro mês para este. */
fun MuvoApi.copyPlanIncomes(month: String, copyFrom: String) {
    request("POST", "/api/plan-income", JSONObject().put("month", month).put("copyFrom", copyFrom))
}

fun MuvoApi.deletePlanIncome(id: String) {
    request("DELETE", "/api/plan-income/$id")
}

fun MuvoApi.deletePlanIncomeReturning(id: String): List<Income> {
    val res = JSONObject(request("DELETE", "/api/plan-income/$id"))
    val array = res.optJSONArray("incomes") ?: return emptyList()
    return (0 until array.length()).map { i ->
        val r = array.getJSONObject(i)
        Income(id = r.optString("id"), description = r.optString("description"), amount = r.optDouble("amount", 0.0))
    }
}
