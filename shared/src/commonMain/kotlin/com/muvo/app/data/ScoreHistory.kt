package com.muvo.app.data

import com.muvo.app.json.JSONArray
import com.muvo.app.json.JSONObject

/** Um ponto do histórico de score: a nota da carteira num dia (GET /api/score-history). */
data class ScorePonto(val date: String, val score: Double)

fun MuvoApi.scoreHistory(): List<ScorePonto> {
    val lista = JSONArray(request("GET", "/api/score-history"))
    return (0 until lista.length())
        .map { i ->
            val o = lista.getJSONObject(i)
            ScorePonto(date = o.optString("date").take(10), score = o.optDouble("score", 0.0))
        }
        .sortedBy { it.date }
}

/** Grava a nota de hoje, como a tela Investir do site faz (POST /api/score-history). */
fun MuvoApi.saveScore(date: String, score: Int) {
    val body = JSONObject().put("date", date).put("score", score)
    request("POST", "/api/score-history", body)
}
