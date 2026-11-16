package com.muvo.app.data

import com.muvo.app.json.JSONArray
import com.muvo.app.json.JSONObject
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/*
 * Visualização do plano de carteira, igual a src/lib/plan-view.ts e src/lib/rebalance.ts do site.
 * O cálculo do plano vem pronto de /api/bot/analysis (campo "plan"); aqui só montamos a nota,
 * os pontos de melhoria e as sugestões de aporte.
 */

data class PlanSuggestion(val id: String, val prioridade: String, val titulo: String, val detalhe: String)

data class PlanBucket(val id: String, val label: String, val pct: Double, val alvoPct: Double)

data class PlanReserva(val atual: Double, val alvo: Double, val meses: Int, val baseadaEmGastos: Boolean)

data class PlanAporte(val bucket: String, val label: String, val valor: Double)

data class PlanoCarteira(
    val profile: String,
    val investido: Double,
    val desvio: Double,
    val reserva: PlanReserva,
    val buckets: List<PlanBucket>,
    val plano: List<PlanAporte>,
    val sugestoes: List<PlanSuggestion>,
)

/** Ponto de melhoria: level é critical, warning, ok ou suggestion (como no site). */
/** Insight do plano; `actionLabel` é o botão de ação (como no site), que leva à aba Investir. */
data class PlanInsight(val level: String, val title: String, val detail: String, val actionLabel: String? = null)

data class PlanMove(val prioridade: Int, val label: String, val valor: Double, val razao: String)

private fun JSONArray?.objetos(): List<JSONObject> =
    if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }

/** Lê o campo "plan" de /api/bot/analysis. Devolve null quando a análise ainda não veio. */
fun parsePlano(json: JSONObject?): PlanoCarteira? {
    json ?: return null
    val r = json.optJSONObject("reserva") ?: return null
    return PlanoCarteira(
        profile = json.optString("profile", "moderado"),
        investido = json.optDouble("investido", 0.0),
        desvio = json.optDouble("desvio", 0.0),
        reserva = PlanReserva(
            atual = r.optDouble("atual", 0.0),
            alvo = r.optDouble("alvo", 0.0),
            meses = r.optInt("meses", 0),
            baseadaEmGastos = r.optBoolean("baseadaEmGastos", false),
        ),
        buckets = json.optJSONArray("buckets").objetos().map {
            PlanBucket(it.optString("id"), it.optString("label"), it.optDouble("pct", 0.0), it.optDouble("alvoPct", 0.0))
        },
        plano = json.optJSONArray("plano").objetos().map {
            PlanAporte(it.optString("bucket"), it.optString("label"), it.optDouble("valor", 0.0))
        },
        sugestoes = json.optJSONArray("sugestoes").objetos().map {
            PlanSuggestion(it.optString("id"), it.optString("prioridade"), it.optString("titulo"), it.optString("detalhe"))
        },
    )
}

/** Mesmo limite do site: a alocação só é comparada quando há ao menos R$ 1.000 investidos. */
fun alocacaoRelevante(p: PlanoCarteira): Boolean = p.investido >= 1000.0

fun profileLabel(profile: String): String = when (profile) {
    "conservador" -> "Conservador"
    "arrojado" -> "Arrojado"
    else -> "Moderado"
}

private val PENALIDADE = mapOf("alta" to 25.0, "media" to 10.0, "baixa" to 4.0)

/** Nota de 0 a 100: desconta cada sugestão pelo peso e o desvio da alocação-alvo. */
fun planScore(p: PlanoCarteira): Int {
    var score = 100.0 - p.sugestoes.sumOf { PENALIDADE[it.prioridade] ?: 0.0 }
    if (alocacaoRelevante(p)) score -= min(20.0, p.desvio / 2)
    return max(0.0, min(100.0, score.roundToInt().toDouble())).toInt()
}

private fun brlInteiro(valor: Double): String =
    NumberFormat.getCurrencyInstance(Locale("pt", "BR")).apply { maximumFractionDigits = 0 }.format(valor)

private fun insightDeSugestao(s: PlanSuggestion, p: PlanoCarteira): PlanInsight {
    if (s.id == "reserva") {
        val critico = p.reserva.atual < p.reserva.alvo * 0.5
        return PlanInsight(if (critico) "critical" else "warning", s.titulo, s.detalhe, "Aplicar no Tesouro Selic")
    }
    if (s.id == "caixa") return PlanInsight("warning", s.titulo, s.detalhe, "Investir o saldo")
    if (s.id.startsWith("turbo-")) return PlanInsight("warning", s.titulo, s.detalhe, "Ver renda fixa")
    if (s.id.startsWith("dup-")) {
        val venda = s.id.removePrefix("dup-").split("+").getOrNull(1)
        return PlanInsight("suggestion", s.titulo, s.detalhe, venda?.let { "Vender $it" })
    }
    return PlanInsight(if (s.prioridade == "baixa") "suggestion" else "warning", s.titulo, s.detalhe)
}

fun planInsights(p: PlanoCarteira): List<PlanInsight> {
    val out = p.sugestoes.map { insightDeSugestao(it, p) }.toMutableList()
    if (p.reserva.atual >= p.reserva.alvo - 1) {
        out += PlanInsight(
            "ok",
            "Reserva de emergência completa: ${brlInteiro(p.reserva.atual)}",
            if (p.reserva.baseadaEmGastos) {
                "Cobre ${p.reserva.meses} meses dos seus gastos. Os próximos aportes vão para a alocação do perfil."
            } else {
                "Cadastre seus gastos no Planejamento para ajustar o tamanho ideal da reserva."
            },
        )
    }
    if (alocacaoRelevante(p) && p.desvio < 10) {
        out += PlanInsight(
            "ok",
            "Alocação alinhada ao seu perfil",
            "Só ${p.desvio.roundToInt()}% da parte fora da reserva está fora do alvo.",
        )
    }
    return out
}

fun planMoves(p: PlanoCarteira): List<PlanMove> {
    val perfil = profileLabel(p.profile).lowercase(Locale("pt", "BR"))
    return p.plano.mapIndexed { i, a ->
        val b = p.buckets.find { it.id == a.bucket }
        val razao = when {
            a.bucket == "reserva" ->
                "Completa a reserva de emergência (${brlInteiro(p.reserva.atual)} de ${brlInteiro(p.reserva.alvo)}) antes de tudo."
            b != null && alocacaoRelevante(p) ->
                "Hoje em ${b.pct.roundToInt()}% da parte fora da reserva; o alvo do perfil $perfil é ${b.alvoPct.roundToInt()}%."
            else ->
                "Alvo do perfil $perfil: ${(b?.alvoPct ?: 0.0).roundToInt()}% da parte fora da reserva."
        }
        PlanMove(i + 1, a.label, a.valor, razao)
    }
}
