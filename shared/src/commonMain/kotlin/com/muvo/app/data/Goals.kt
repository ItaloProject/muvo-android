package com.muvo.app.data

import com.muvo.app.json.JSONObject
import com.muvo.app.tempo.LocalDate
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToLong

/** Projeção da meta de renda, em valores de hoje (porta de src/lib/goal-projection.ts). */
data class GoalProjection(
    val capitalNecessario: Double,
    val rendimentoRealAnualPct: Double,
    val metaRendaMensal: Double,
    val patrimonio: Double,
    val aporteMensal: Double,
    val retornoNominalAnualPct: Double,
    val ipcaAnualPct: Double,
    /** Capital sem descontar a inflação, do jeito que cai na conta. Null sem rendimento positivo. */
    val capitalNominal: Double?,
    /** Meses até a meta no ritmo atual; null se passar de 100 anos. */
    val meses: Int?,
    val anoPrevisto: Int?,
    val prazoAno: Int?,
    /** Aporte mensal que chega à meta no prazo desejado. */
    val aporteParaPrazo: Double?,
    val noPrazo: Boolean?,
)

private const val MAX_MESES = 1200

private fun futureValue(capital: Double, aporte: Double, r: Double, n: Int): Double {
    val g = (1 + r).pow(n)
    return if (r == 0.0) capital + aporte * n else capital * g + aporte * ((g - 1) / r)
}

/** Projeção da meta. Null se a renda da meta não for positiva. */
fun projectGoal(
    metaRendaMensal: Double,
    patrimonio: Double,
    aporteMensal: Double,
    retornoAnualPct: Double,
    ipcaAnualPct: Double,
    prazoAno: Int? = null,
    today: LocalDate = LocalDate.now(),
): GoalProjection? {
    if (!(metaRendaMensal > 0)) return null
    val realAnual = max(0.005, (1 + retornoAnualPct / 100) / (1 + ipcaAnualPct / 100) - 1)
    val r = (1 + realAnual).pow(1.0 / 12) - 1
    val capital = metaRendaMensal / r

    var meses: Int? = null
    if (patrimonio >= capital) {
        meses = 0
    } else if (aporteMensal > 0 || patrimonio > 0) {
        for (n in 1..MAX_MESES) {
            if (futureValue(patrimonio, aporteMensal, r, n) >= capital) {
                meses = n
                break
            }
        }
    }
    val anoPrevisto = meses?.let { today.withDayOfMonth(1).plusMonths(it.toLong()).year }

    val prazo = prazoAno?.takeIf { it > 0 }
    var aporteParaPrazo: Double? = null
    if (prazo != null) {
        // Meses restantes até dezembro do ano do prazo, contando o mês atual.
        val n = (prazo - today.year) * 12 + (12 - today.monthValue)
        if (n > 0) {
            val g = (1 + r).pow(n)
            aporteParaPrazo = max(0.0, ceil(((capital - patrimonio * g) * r) / (g - 1)))
        }
    }

    val rNominal = (1 + retornoAnualPct / 100).pow(1.0 / 12) - 1
    val capitalNominal = if (rNominal > 0) (metaRendaMensal / rNominal).roundToLong().toDouble() else null

    val noPrazo: Boolean? = when {
        prazo != null && anoPrevisto != null -> anoPrevisto <= prazo
        prazo != null -> false
        else -> null
    }

    return GoalProjection(
        capitalNecessario = capital.roundToLong().toDouble(),
        rendimentoRealAnualPct = (realAnual * 10000).roundToLong() / 100.0,
        metaRendaMensal = metaRendaMensal,
        patrimonio = patrimonio,
        aporteMensal = aporteMensal,
        retornoNominalAnualPct = retornoAnualPct,
        ipcaAnualPct = ipcaAnualPct,
        capitalNominal = capitalNominal,
        meses = meses,
        anoPrevisto = anoPrevisto,
        prazoAno = prazo,
        aporteParaPrazo = aporteParaPrazo,
        noPrazo = noPrazo,
    )
}

/** Cenário conservador: a mesma meta com 85% do CDI (CDI líquido de IR). */
fun conservativeGoal(p: GoalProjection, cdiAnualPct: Double): GoalProjection? =
    projectGoal(p.metaRendaMensal, p.patrimonio, p.aporteMensal, cdiAnualPct * 0.85, p.ipcaAnualPct)

/** Meta salva na conta (GET /api/goals). */
data class SavedGoal(val target: Double, val deadlineYear: Int?, val monthlyContribution: Double)

/** Análise da carteira usada pela tela Metas (GET /api/bot/analysis). */
data class GoalAnalysis(
    val metaRenda: Double,
    val aporte: Double,
    val goal: GoalProjection?,
    val patrimonio: Double,
    val retorno12m: Double,
    val cdi: Double,
    val ipca12m: Double?,
    val plano: PlanoCarteira? = null,
)

private fun JSONObject.optDoubleOrNull(key: String): Double? = if (isNull(key) || !has(key)) null else optDouble(key)

fun MuvoApi.savedGoal(): SavedGoal {
    val g = JSONObject(request("GET", "/api/goals"))
    return SavedGoal(
        target = g.optDouble("goal_target", 0.0),
        deadlineYear = g.optDoubleOrNull("goal_deadline_year")?.toInt(),
        monthlyContribution = g.optDouble("goal_monthly_contribution", 0.0),
    )
}

fun MuvoApi.saveGoal(target: Double, deadlineYear: Int?, monthlyContribution: Double) {
    val body = JSONObject()
        .put("goal_target", target)
        .put("goal_deadline_year", deadlineYear ?: JSONObject.NULO)
        .put("goal_monthly_contribution", monthlyContribution)
    request("POST", "/api/goals", body)
}

fun MuvoApi.goalAnalysis(): GoalAnalysis {
    val a = JSONObject(request("GET", "/api/bot/analysis"))
    val plan = a.optJSONObject("plan")
    val rates = a.optJSONObject("rates")
    val goalJson = a.optJSONObject("goal")
    val goal = goalJson?.let {
        GoalProjection(
            capitalNecessario = it.optDouble("capitalNecessario", 0.0),
            rendimentoRealAnualPct = it.optDouble("rendimentoRealAnualPct", 0.0),
            metaRendaMensal = it.optDouble("metaRendaMensal", a.optDouble("metaRenda", 0.0)),
            patrimonio = it.optDouble("patrimonio", plan?.optDouble("total", 0.0) ?: 0.0),
            aporteMensal = it.optDouble("aporteMensal", a.optDouble("aporte", 0.0)),
            retornoNominalAnualPct = it.optDouble("retornoNominalAnualPct", plan?.optDouble("retorno12m", 0.0) ?: 0.0),
            ipcaAnualPct = it.optDouble("ipcaAnualPct", rates?.optDouble("ipca12m", 4.5) ?: 4.5),
            capitalNominal = it.optDoubleOrNull("capitalNominal"),
            meses = it.optDoubleOrNull("meses")?.toInt(),
            anoPrevisto = it.optDoubleOrNull("anoPrevisto")?.toInt(),
            prazoAno = it.optDoubleOrNull("prazoAno")?.toInt(),
            aporteParaPrazo = it.optDoubleOrNull("aporteParaPrazo"),
            noPrazo = if (it.isNull("noPrazo")) null else it.optBoolean("noPrazo"),
        )
    }
    return GoalAnalysis(
        metaRenda = a.optDouble("metaRenda", 0.0),
        aporte = a.optDouble("aporte", 0.0),
        goal = goal,
        patrimonio = plan?.optDouble("total", 0.0) ?: 0.0,
        retorno12m = plan?.optDouble("retorno12m", 0.0) ?: 0.0,
        cdi = rates?.optDouble("cdi", 13.65) ?: 13.65,
        ipca12m = rates?.optDoubleOrNull("ipca12m"),
        plano = parsePlano(plan),
    )
}
