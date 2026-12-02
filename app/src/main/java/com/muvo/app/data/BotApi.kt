package com.muvo.app.data

import org.json.JSONArray
import org.json.JSONObject

/** Mensagem da conversa com o assistente. `role` é "user" ou "assistant". */
data class BotMessage(val role: String, val content: String)

/** Botão sugerido pela resposta: investir, vender ou mudar de perfil. */
data class BotActionItem(val kind: String, val label: String)

data class BotReply(val reply: String, val actions: List<BotActionItem>)

/**
 * Conversa com o assistente pelo servidor (POST /api/bot/chat), a mesma do site.
 * A resposta pode demorar: o servidor usa até 60 segundos.
 */
fun MuvoApi.botChat(messages: List<BotMessage>, tela: String): BotReply {
    val history = JSONArray()
    messages.takeLast(12).forEach { m ->
        history.put(JSONObject().put("role", m.role).put("content", m.content))
    }
    val body = JSONObject()
        .put("messages", history)
        .put("page", JSONObject().put("tela", tela))
    return parseBotReply(request("POST", "/api/bot/chat", body, readTimeoutSeconds = 90))
}

/**
 * Conversa com visão da tela compartilhada (fluxo tipo Gemini).
 * Envia JPEG base64 no page; o backend pode usar modelo multimodal.
 */
fun MuvoApi.botChatComTela(
    userText: String,
    screenshotJpegBase64: String?,
    previous: List<BotMessage> = emptyList(),
): BotReply {
    val prompt = buildString {
        append(userText.trim().ifBlank {
            "Olhe a tela que estou compartilhando e me explique o que é relevante para minhas finanças. Seja objetivo, em português."
        })
        append("\n\n(Contexto: compartilhamento de tela autorizado pelo usuário no modo ROBO do Muvo.)")
    }
    val turns = ArrayList<BotMessage>()
    (previous.takeLast(8) + BotMessage("user", prompt)).forEach { m ->
        if (turns.isNotEmpty() && turns.last().role == m.role) turns.removeAt(turns.lastIndex)
        turns.add(m)
    }
    while (turns.isNotEmpty() && turns.first().role != "user") turns.removeAt(0)
    val history = JSONArray()
    turns.forEach { history.put(JSONObject().put("role", it.role).put("content", it.content)) }
    val page = JSONObject()
        .put("tela", "robo")
        .put("mode", "screen_share")
    if (!screenshotJpegBase64.isNullOrBlank()) {
        page.put("screenshot_jpeg_base64", screenshotJpegBase64)
        page.put("screenshot_mime", "image/jpeg")
    }
    val body = JSONObject()
        .put("messages", history)
        .put("page", page)
    return parseBotReply(request("POST", "/api/bot/chat", body, readTimeoutSeconds = 90))
}

private fun parseBotReply(raw: String): BotReply {
    val response = JSONObject(raw)
    val actions = response.optJSONArray("actions")?.let { array ->
        (0 until array.length()).mapNotNull { i ->
            val a = array.getJSONObject(i)
            when (a.optString("kind")) {
                "investir" -> BotActionItem("investir", "Abrir Investir")
                "vender" -> BotActionItem("vender", "Vender ${a.optString("ticker")}")
                "perfil" -> BotActionItem("perfil", "Perfil ${a.optString("to")}")
                else -> null
            }
        }
    }.orEmpty()
    return BotReply(reply = response.optString("reply"), actions = actions)
}
