package com.muvo.app.data

import com.muvo.app.json.JSONArray
import com.muvo.app.json.JSONObject

/** Mensagem da conversa com o assistente. `role` é "user" ou "assistant". */
data class BotMessage(val role: String, val content: String)

/** Botão sugerido pela resposta: investir, vender ou mudar de perfil. */
data class BotActionItem(val kind: String, val label: String, val target: String? = null)

data class BotReply(val reply: String, val actions: List<BotActionItem>)

/**
 * Conversa com o assistente pelo servidor (POST /api/bot/chat), a mesma do site.
 * A resposta pode demorar: o servidor usa até 60 segundos.
 */
fun MuvoApi.botChat(messages: List<BotMessage>, tela: String): BotReply {
    val turns = ArrayList<BotMessage>()
    messages.takeLast(12).forEach { m ->
        val clean = m.content.trim()
        if (clean.isEmpty()) return@forEach
        if (turns.isNotEmpty() && turns.last().role == m.role) turns.removeAt(turns.lastIndex)
        turns.add(BotMessage(m.role, clean))
    }
    while (turns.isNotEmpty() && turns.first().role != "user") turns.removeAt(0)

    val history = JSONArray()
    turns.forEach { m ->
        history.put(JSONObject().put("role", m.role).put("content", m.content))
    }
    val body = JSONObject()
        .put("messages", history)
        .put("page", JSONObject().put("tela", tela))
    val response = JSONObject(request("POST", "/api/bot/chat", body, readTimeoutSeconds = 90))

    val actions = response.optJSONArray("actions")?.let { array ->
        (0 until array.length()).mapNotNull { i ->
            val a = array.getJSONObject(i)
            when (a.optString("kind")) {
                "investir" -> BotActionItem("investir", "Abrir Investir")
                "vender" -> {
                    val ticker = a.optString("ticker")
                    BotActionItem("vender", "Vender $ticker", ticker.ifBlank { null })
                }
                "perfil" -> {
                    val to = a.optString("to")
                    BotActionItem("perfil", "Perfil $to", to.ifBlank { null })
                }
                else -> null
            }
        }
    }.orEmpty()

    return BotReply(reply = response.optString("reply"), actions = actions)
}
