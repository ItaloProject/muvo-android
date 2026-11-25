package com.muvo.app.data

import com.muvo.app.formato.formatarMoeda

/*
 * Texto de um grupo do Plano pronto para o WhatsApp, o mesmo do site (src/lib/report/plan-share.ts):
 * *negrito* e _itálico_ são a formatação do próprio WhatsApp.
 */

private enum class StatusItem { PAGO, PENDENTE, ACIMA }

private fun status(i: PlanItem): StatusItem = when {
    i.actual <= 0 -> StatusItem.PENDENTE
    i.planned > 0 && i.actual > i.planned + 0.004 -> StatusItem.ACIMA
    else -> StatusItem.PAGO
}

private fun brl(valor: Double): String = formatarMoeda(valor).replace(' ', ' ')

/** Asterisco, sublinhado, til e crase mudam a formatação no WhatsApp; no nome ficam de fora. */
private fun limpo(texto: String): String = texto.filterNot { it in "*_~`" }.trim()

private fun linhaDoItem(i: PlanItem): String {
    val nome = limpo(i.name)
    return when (status(i)) {
        StatusItem.PENDENTE -> "⏳ $nome · ${brl(i.planned)} planejado"
        StatusItem.ACIMA -> "⚠️ $nome · *${brl(i.actual)}* (${brl(i.actual - i.planned)} acima do planejado)"
        StatusItem.PAGO -> {
            val de = if (i.planned > 0 && kotlin.math.abs(i.planned - i.actual) >= 0.005) " de ${brl(i.planned)}" else ""
            "✅ $nome · *${brl(i.actual)}*$de"
        }
    }
}

/** Legendas de imagem no WhatsApp são cortadas perto de 1.000 caracteres. */
const val LEGENDA_MAX = 1000

/**
 * Mensagem de um grupo pronta para o WhatsApp. Com `max`, a lista de itens é encurtada
 * para caber como legenda da imagem, mantendo cabeçalho e totais (igual ao site).
 */
fun textoDoGrupoParaWhatsApp(nomeDoGrupo: String, itens: List<PlanItem>, mesPorExtenso: String, max: Int = Int.MAX_VALUE): String {
    val planejado = itens.sumOf { it.planned }
    val real = itens.sumOf { it.actual }
    val pagos = itens.count { it.actual > 0 }
    val cabecalho = listOf("*${limpo(nomeDoGrupo).uppercase()}* · $mesPorExtenso", "_Planejamento do mês_", "")
    val rodape = mutableListOf("", "💰 *Gasto real:* ${brl(real)}")
    if (planejado > 0) {
        rodape += "📋 *Planejado:* ${brl(planejado)}"
        val resto = planejado - real
        rodape += if (resto >= -0.004) "✨ *Sobra do planejado:* ${brl(maxOf(0.0, resto))}" else "🔺 *Acima do planejado:* ${brl(-resto)}"
    }
    if (itens.isNotEmpty()) {
        rodape += "$pagos de ${itens.size} ${if (itens.size == 1) "item pago" else "itens pagos"}"
    }
    rodape += ""
    rodape += "_Organizado no Muvo_"

    if (itens.isEmpty()) return (cabecalho + "Nenhum item neste grupo ainda." + rodape).joinToString("\n")
    val linhas = itens.map(::linhaDoItem)
    fun montar(mostrados: Int): String {
        val resto = linhas.size - mostrados
        val mais = if (resto > 0) listOf("_… e mais $resto ${if (resto == 1) "item" else "itens"} na imagem_") else emptyList()
        return (cabecalho + linhas.take(mostrados) + mais + rodape).joinToString("\n")
    }
    var mostrados = linhas.size
    var texto = montar(mostrados)
    while (texto.length > max && mostrados > 1) texto = montar(--mostrados)
    return texto
}

/** Corpo do pedido que gera a imagem de resumo do grupo no servidor (a mesma imagem do site). */
fun corpoDaImagemDoGrupo(nomeDoGrupo: String, cor: String, itens: List<PlanItem>, mesMinusculo: String): com.muvo.app.json.JSONObject {
    val lista = com.muvo.app.json.JSONArray()
    itens.forEach { i ->
        lista.put(
            com.muvo.app.json.JSONObject()
                .put("name", i.name)
                .put("type", if (i.type == "fixo") "fixo" else "variavel")
                .put("planned", i.planned)
                .put("actual", i.actual),
        )
    }
    return com.muvo.app.json.JSONObject()
        .put("group", com.muvo.app.json.JSONObject().put("name", nomeDoGrupo).put("color", cor).put("items", lista))
        .put("monthLabel", mesMinusculo)
}

/** Codifica texto para a query de uma URL (percent-encoding em UTF-8). */
fun codificarParaUrl(texto: String): String {
    val sb = StringBuilder()
    for (b in texto.encodeToByteArray()) {
        val v = b.toInt() and 0xFF
        val c = v.toChar()
        if (c in 'A'..'Z' || c in 'a'..'z' || c in '0'..'9' || c in "-_.~") {
            sb.append(c)
        } else {
            sb.append('%')
            sb.append("0123456789ABCDEF"[v shr 4])
            sb.append("0123456789ABCDEF"[v and 0x0F])
        }
    }
    return sb.toString()
}

/** Endereço que abre o WhatsApp com o texto pronto, como o botão Compartilhar do site. */
fun linkWhatsApp(texto: String): String = "https://wa.me/?text=${codificarParaUrl(texto)}"
