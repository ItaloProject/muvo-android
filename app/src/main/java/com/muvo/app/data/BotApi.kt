package com.muvo.app.data

import org.json.JSONArray
import org.json.JSONObject

/** Mensagem da conversa com o assistente. `role` é "user" ou "assistant". */
data class BotMessage(val role: String, val content: String)

/** Botão sugerido pela resposta: investir, vender ou mudar de perfil. */
data class BotActionItem(val kind: String, val label: String, val target: String? = null)

data class BotReply(val reply: String, val actions: List<BotActionItem>)

/**
 * Prepara o histórico para o servidor: descarta turnos vazios, junta turnos seguidos do mesmo papel
 * (para não perder o que o Gênio respondeu localmente) e garante que comece em "user".
 */
fun sanitizeBotTurns(messages: List<BotMessage>, maxTurns: Int = 14): List<BotMessage> {
    val turns = ArrayList<BotMessage>()
    messages.forEach { m ->
        val clean = m.content.trim()
        if (clean.isEmpty()) return@forEach
        val last = turns.lastOrNull()
        if (last != null && last.role == m.role) {
            turns[turns.lastIndex] = BotMessage(m.role, last.content + "\n" + clean)
        } else {
            turns.add(BotMessage(m.role, clean))
        }
    }
    val tail = turns.takeLast(maxTurns).toMutableList()
    while (tail.isNotEmpty() && tail.first().role != "user") tail.removeAt(0)
    return tail
}

/**
 * Conversa com o assistente próprio do Muvo pelo servidor (POST /api/bot/chat), a mesma do site.
 * Envia o histórico limpo para que o reconhecimento de intenções (carteira, meta, termos, contas)
 * funcione exatamente como no site, sem depender de IA externa.
 */
fun MuvoApi.botChat(messages: List<BotMessage>, tela: String): BotReply {
    val turns = sanitizeBotTurns(messages)

    val history = JSONArray()
    turns.forEach { m ->
        history.put(JSONObject().put("role", m.role).put("content", m.content))
    }
    val body = JSONObject()
        .put("messages", history)
        .put("page", JSONObject().put("tela", tela))
    return parseBotReply(request("POST", "/api/bot/chat", body, readTimeoutSeconds = 60))
}

private fun parseBotReply(raw: String): BotReply {
    val response = JSONObject(raw)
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
