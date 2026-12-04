package com.muvo.app.genie

enum class ChatTopic {
    GREET,
    HOW_ARE_YOU,
    WHO,
    THANKS,
    BYE,
    ACK,
    LAUGH,
    TEST,
}

private val RE_PUNCT_CHAT = Regex("""[^\p{L}\p{N}\s]""")
private val RE_WS_CHAT = Regex("""\s+""")
private val RE_REPEAT_CHARS = Regex("""(.)\1{2,}""")
private val RE_DIGIT = Regex("""\d""")

private val GREET_RE = Regex("""^(?:oi+|ola+|opa+|e ai|eae|fala|salve|hey|hello|bom dia|boa tarde|boa noite)(?: genio| muvo| tudo bem)?$""")
private val HOW_RE = Regex("""^(?:(?:oi+|ola+|e ai) )?(?:tudo bem|td bem|tudo bom|como (?:voce )?esta|como vai|beleza)$""")
private val WHO_RE = Regex("""^(?:quem e voce|quem eh voce|o que voce e|o que voce faz|como voce funciona|ajuda|o que posso pedir|me ajuda)$""")
private val THANKS_RE = Regex("""^(?:muito )?(?:obrigad[oa]|valeu+|vlw|agradecid[oa]|brigad[oa]|show de bola|perfeito)(?: genio| muvo)?$""")
private val BYE_RE = Regex("""^(?:tchau+|ate mais|ate logo|falou|flw|bye|fui|boa noite|bom descanso)$""")
private val ACK_RE = Regex("""^(?:ok+|okay|certo|entendi|entendido|interessante|legal|bacana|massa|top+|show|maneiro|da hora|otimo|otima|boa|maravilha|beleza|blz|sim|uhum|aha|hm+|hum+|verdade|faz sentido|bom saber|saquei|pode cre|combinado|fechado|tranquilo)(?: genio| muvo)?$""")
private val LAUGH_RE = Regex("""^(?:k+|h(?:a|e|i|u){2,}|rs+)$""")
private val TEST_RE = Regex("""^(?:testando|teste|ta ai|ta funcionando|funciona|oi teste|al[oo])$""")

fun chatTopic(raw: String): ChatTopic? {
    if (RE_DIGIT.containsMatchIn(raw)) return null
    var t = normalize(raw).replace(RE_PUNCT_CHAT, " ").replace(RE_WS_CHAT, " ").trim()
    if (t.isEmpty() || t.split(" ").size > 6) return null
    t = RE_REPEAT_CHARS.replace(t) { m -> m.groupValues[1].repeat(2) }
    return when {
        HOW_RE.matches(t) -> ChatTopic.HOW_ARE_YOU
        TEST_RE.matches(t) -> ChatTopic.TEST
        GREET_RE.matches(t) -> ChatTopic.GREET
        WHO_RE.matches(t) -> ChatTopic.WHO
        THANKS_RE.matches(t) -> ChatTopic.THANKS
        BYE_RE.matches(t) -> ChatTopic.BYE
        LAUGH_RE.matches(t) -> ChatTopic.LAUGH
        ACK_RE.matches(t) -> ChatTopic.ACK
        else -> null
    }
}

private val CHAT_CHIPS = listOf("Quanto sobra?", "Como estão minhas finanças?", "Dicas para economizar")

fun chatAnswer(topic: ChatTopic): Answer = when (topic) {
    ChatTopic.GREET -> Answer(
        title = "Oi! Sou o Muvo Gênio",
        text = "Posso anotar gastos, fazer contas, simular investimentos e tirar dúvidas sobre o seu planejamento.",
        chips = CHAT_CHIPS,
    )
    ChatTopic.HOW_ARE_YOU -> Answer(
        title = "Tudo ótimo por aqui!",
        text = "Pronto para fazer contas ou mexer no planejamento do mês. O que você quer ver?",
        chips = CHAT_CHIPS,
    )
    ChatTopic.WHO -> Answer(
        title = "O que eu consigo fazer",
        text = "Faço contas na hora, adiciono ou apago itens do planejamento, registro gastos reais, tiro dúvidas de finanças e pesquiso na internet quando precisar.",
        chips = listOf("Quanto posso gastar por dia?", "O que é CDB?", "Dicas para economizar"),
    )
    ChatTopic.THANKS -> Answer(
        title = "De nada!",
        text = "Quando precisar de outra conta ou mudança no mês, é só chamar.",
    )
    ChatTopic.BYE -> Answer(
        title = "Até logo!",
        text = "Fico por aqui se precisar ajustar o planejamento depois.",
    )
    ChatTopic.ACK -> Answer(
        title = "Anotado",
        text = "Se quiser fazer alguma conta, mudar o planejamento ou perguntar outra coisa, é só mandar.",
    )
    ChatTopic.LAUGH -> Answer(
        title = "Haha",
        text = "Quando quiser voltar às contas ou ao planejamento, estou pronto.",
    )
    ChatTopic.TEST -> Answer(
        title = "Por aqui está tudo funcionando!",
        text = "Pode mandar um gasto para anotar, uma conta ou qualquer pergunta sobre finanças.",
        chips = CHAT_CHIPS,
    )
}

private val RE_HAS_LETTERS = Regex("""[a-z]{2,}""")
private val RE_INTERNAL_APP = Regex("""\b(?:muvo|ibank|app|site|aplicativo|aba|botao|botão|planejamento)\b""")
private val RE_NO_MEANING = Regex("""^[bcdfghjklmnpqrstvwxyz\s]+$""")
private val RE_QUESTION_HINT = Regex(
    """^(?:o que|oque|como|qual|quais|quando|onde|por que|porque|pq|vale|compensa|qual a diferenca|me explica|explique|pesquise|pesquisa|busca|procure|procure sobre|fale sobre|quanto|e |e o |e a |e os |e as |ou )\b|\?$""",
)
private val RE_COMPARISON = Regex("""\bou\b|\bvs\b|\bversus\b|\bdiferenca\b|\bmelhor\b|\bpior\b|\brende mais\b""")
private val RE_VOWEL = Regex("""[aeiou]""")

fun looksLikeWebQuestion(raw: String): Boolean {
    val t = normalize(raw).trim()
    if (t.length < 6 || !RE_HAS_LETTERS.containsMatchIn(t)) return false
    if (chatTopic(raw) != null) return false
    if (RE_INTERNAL_APP.containsMatchIn(t)) return false
    val words = t.replace(RE_PUNCT_CHAT, " ").trim().split(RE_WS_CHAT).filter { it.isNotEmpty() }
    if (words.isEmpty() || words.size > 30) return false
    if (RE_NO_MEANING.matches(t)) return false
    if (words.count { !RE_VOWEL.containsMatchIn(it) && it.length > 2 } > words.size / 2) return false
    return RE_QUESTION_HINT.containsMatchIn(t) || RE_COMPARISON.containsMatchIn(t) || words.size >= 4
}

private val RE_SEARCH_PREFIX = Regex("""^(?:pesquise|pesquisa|pesquisar|busque|busca|buscar|procure|procura|procurar)\s+(?:sobre|por|na web|no google|na internet)?\s*""", RegexOption.IGNORE_CASE)
private val RE_FOLLOW_UP_QUERY = Regex("""^(?:e |mas e |e quanto a |e sobre |com |sem |para |pra |em |no |na |nos |nas )\b""", RegexOption.IGNORE_CASE)
private val RE_SHORT_ELLIPSIS = Regex("""^(?:qual|como|quanto|por que|pq|onde|quando)\b""", RegexOption.IGNORE_CASE)

fun buildSearchQuery(raw: String, previousQuery: String?): String {
    val clean = raw.trim().replace(RE_SEARCH_PREFIX, "").trim()
    if (previousQuery.isNullOrBlank()) return clean
    val words = clean.split(RE_WS_CHAT).filter { it.isNotEmpty() }.size
    if (words <= 5 && (RE_FOLLOW_UP_QUERY.containsMatchIn(clean) || (RE_SHORT_ELLIPSIS.containsMatchIn(clean) && words <= 3))) {
        return "$previousQuery $clean"
    }
    return clean
}
