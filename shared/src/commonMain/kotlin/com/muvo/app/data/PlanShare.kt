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

fun textoDoGrupoParaWhatsApp(nomeDoGrupo: String, itens: List<PlanItem>, mesPorExtenso: String): String {
    val planejado = itens.sumOf { it.planned }
    val real = itens.sumOf { it.actual }
    val pagos = itens.count { it.actual > 0 }
    val linhas = mutableListOf("*${limpo(nomeDoGrupo).uppercase()}* · $mesPorExtenso", "_Planejamento do mês_", "")
    if (itens.isEmpty()) linhas += "Nenhum item neste grupo ainda." else linhas += itens.map(::linhaDoItem)
    linhas += ""
    linhas += "💰 *Gasto real:* ${brl(real)}"
    if (planejado > 0) {
        linhas += "📋 *Planejado:* ${brl(planejado)}"
        val resto = planejado - real
        linhas += if (resto >= -0.004) "✨ *Sobra do planejado:* ${brl(maxOf(0.0, resto))}" else "🔺 *Acima do planejado:* ${brl(-resto)}"
    }
    if (itens.isNotEmpty()) {
        linhas += "$pagos de ${itens.size} ${if (itens.size == 1) "item pago" else "itens pagos"}"
    }
    linhas += ""
    linhas += "_Organizado no Muvo_"
    return linhas.joinToString("\n")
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
