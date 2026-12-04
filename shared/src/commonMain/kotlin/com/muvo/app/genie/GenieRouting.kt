package com.muvo.app.genie

/**
 * Decide quando uma frase deve ir primeiro ao servidor (`/api/bot/chat`) em vez do motor local do Gênio.
 * Tudo aqui é puro e opera sobre texto, para ser testável sem UI.
 */

enum class FollowUpKind { NONE, ANSWER, CONTINUATION }

data class ServerRouteContext(
    /** A última mensagem da conversa é uma resposta do servidor que termina em pergunta. */
    val awaitingServer: Boolean = false,
    /** A última mensagem da conversa é uma resposta do servidor (ou da web). */
    val lastWasServerAnswer: Boolean = false,
)

private val NOT_AN_ITEM = Regex(
    """^(?:e (?:se|no|na|nos|nas|em|com|de|do|da|para|pra|quanto|qual|quais)\b.*|se\b.*|quanto\b.*|quantos\b.*|quanta\w*\b.*|qual\b.*|quais\b.*|como\b.*|quando\b.*|onde\b.*|por\b.*|em\b.*|com\b.*|para\b.*|pra\b.*|de\b.*|ate\b.*|meses|mes|dias?|anos?|semanas?|mil|milhao|milhoes|k|reais|real|rend(?:e|em|eu|er|imentos?)(?: de| do| da)?)$""",
)

/** Nome que não pode ser um item do planejamento ("meses", "e se for", "quanto renda"…). */
fun looksLikeItemName(name: String): Boolean = !NOT_AN_ITEM.matches(normalize(name))

private val NUM_WORDS = """(?:um|uma|dois|duas|tres|quatro|cinco|seis|sete|oito|nove|dez|onze|doze|quinze|vinte|trinta|quarenta|cinquenta)"""
private val ANSWER_NUMBER = Regex("""^(?:r\$ ?)?\d[\d.,]*(?: ?(?:k|mil|reais|real|%|por cento))?$""")
private val ANSWER_DURATION = Regex("""^(?:em |por |daqui a |de |ate )?(?:\d+|$NUM_WORDS) ?(?:dias?|semanas?|meses|mes|anos?|m|a)(?: e meio)?$""")
private val ANSWER_ORDINAL = Regex("""^(?:a |o |na |no |a opcao |opcao )?(?:primeir[oa]|segund[oa]|terceir[oa]|quart[oa]|ultim[oa]|1|2|3|4)(?: opcao)?$""")
private val ANSWER_YES_NO = Regex("""^(?:sim|s|nao|n|isso|pode|claro|ok|okay|quero|aham|uhum|pode ser|com certeza|nao quero|nao precisa|agora nao|beleza|blz|manda|bora|vamos|positivo|negativo)$""")
private val ANSWER_TICKER = Regex("""^[a-z]{4}\d{1,2}$""")
private val ANSWER_PRODUCT = Regex("""^(?:tesouro(?: selic| direto| ipca| prefixado)?|cdb|lci|lca|poupanca|selic|fiis?|acoes?|bitcoin|ipca|cdi)$""")
private val CONTINUATION = Regex("""^(?:e (?:se|no|na|nos|nas|em|com|de|do|da|para|pra|quanto|qual|quais)\b.*|se for\b.*)$""")

private fun cleanShort(text: String): String =
    normalize(text).replace(Regex("""[?!.,;]+$"""), "").trim()

fun shortFollowUpKind(text: String): FollowUpKind {
    val t = cleanShort(text)
    if (t.isEmpty() || t.split(" ").size > 7) return FollowUpKind.NONE
    if (CONTINUATION.matches(t)) return FollowUpKind.CONTINUATION
    if (ANSWER_NUMBER.matches(t) || ANSWER_DURATION.matches(t) || ANSWER_ORDINAL.matches(t) ||
        ANSWER_YES_NO.matches(t) || ANSWER_TICKER.matches(t) || ANSWER_PRODUCT.matches(t)
    ) return FollowUpKind.ANSWER
    return FollowUpKind.NONE
}

private val SERVER_TOPICS = listOf(
    Regex("""\brenda passiva\b.*\b(?:quanto|qual|minha|meu|tenho|recebo|ganho|vem|onde|de onde)\b|\b(?:quanto|qual|minha|meu|tenho|recebo|ganho|vem|onde|de onde)\b.*\brenda passiva\b"""),
    Regex("""\bquanto (?:eu )?(?:tenho|possuo|recebo|ganho|rendeu|rende) (?:de |em |na |no |com |nos |nas )?(?:dividendos?|proventos?|investimentos?|carteira|patrimonio|ativos|acoes|fiis?|rendimentos?)\b"""),
    Regex("""\b(?:viver de renda|independencia financeira|liberdade financeira|me aposentar|parar de trabalhar)\b"""),
)

/** Perguntas pessoais sobre carteira, renda passiva e independência financeira: o servidor sabe responder. */
fun isServerFirstTopic(text: String): Boolean {
    val t = cleanShort(text)
    if (Regex("""^(?:o que e|o que significa|defina|explique|explica)\b""").containsMatchIn(t)) return false
    return SERVER_TOPICS.any { it.containsMatchIn(t) }
}

/** Pergunta de renda passiva sobre a carteira do usuário (não é consulta de sobra do mês). */
fun isPassiveIncomeQuestion(text: String): Boolean = SERVER_TOPICS.take(2).any { it.containsMatchIn(cleanShort(text)) }

private val YIELD_QUESTION = Regex(
    """\b(?:quanto|quantos|qual|quais)\b.*\brend(?:e|em|eu|er|imentos?)\b|^rend(?:e|em|eu|er)\b.*\d|^rendimentos?(?: de| do| da)?\b.*\d""",
)

/** "quanto rende 1k", "rende 500", "rendimento de 1000": pergunta de rendimento, nunca lançamento de renda. */
fun isYieldQuestion(text: String): Boolean = YIELD_QUESTION.containsMatchIn(cleanShort(text))

fun replyAsksQuestion(reply: String): Boolean = reply.trimEnd().takeLast(220).contains('?')

fun shouldAskServerFirst(text: String, ctx: ServerRouteContext): Boolean {
    if (isServerFirstTopic(text)) return true
    if (isYieldQuestion(text) && parseFinance(normalize(text)) == null) return true
    return when (shortFollowUpKind(text)) {
        FollowUpKind.ANSWER -> ctx.awaitingServer
        FollowUpKind.CONTINUATION -> ctx.awaitingServer || ctx.lastWasServerAnswer
        FollowUpKind.NONE -> false
    }
}

private const val MAX_HISTORY_TEXT = 700

/** Texto corrido de uma resposta local, para ir no histórico enviado ao servidor. */
fun answerToText(a: Answer): String {
    val parts = ArrayList<String>()
    parts.add(a.title)
    a.value?.let { parts.add(it) }
    a.text?.let { parts.add(it) }
    a.lines.forEach { parts.add("${it.label}: ${it.value}") }
    a.note?.let { parts.add(it) }
    return parts.filter { it.isNotBlank() }.joinToString(". ").take(MAX_HISTORY_TEXT)
}
