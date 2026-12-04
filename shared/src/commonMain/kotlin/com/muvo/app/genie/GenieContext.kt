package com.muvo.app.genie

data class GenieMemory(
    val item: String? = null,
    val group: String? = null,
    val last: String? = null, // "addItems" | "spend" | "setPlanned" | null
    val lastTermId: String? = null,
)

sealed class FollowUp {
    data class Correct(val value: Double) : FollowUp()
    data class More(val value: Double) : FollowUp()
    data object Paid : FollowUp()
    data class Text(val text: String) : FollowUp()
}

private val NUM_CTX = """(\d[\d.,]*(?:\s*(?:mil|k))?)"""

private val RE_CORRECTION = Regex("""^(?:na\s+verdade|desculpa|ops|opa|errei|nao|não|corrige|corrigindo|muda|altera|era|foi|e|é)\b.*?\b$NUM_CTX\s*$""", RegexOption.IGNORE_CASE)
private val RE_MORE = Regex("""^(?:mais|soma|somar|coloca\s+mais|adiciona\s+mais)\s+$NUM_CTX(?:\s+(?:nele|nela|ai|aí))?$""", RegexOption.IGNORE_CASE)
private val RE_PAID = Regex("""^(?:(?:coloca|coloque|marca|marque|lanca|lance|poe|põe|bota|deixa)\s+(?:como\s+|eles\s+como\s+|esse\s+como\s+|o\s+item\s+como\s+|os\s+itens\s+como\s+)?)?(?:(?:ja|já)\s+pag(?:o|a|uei)|foi\s+pago|t[aá]\s+pago|(?:como\s+)?(?:gasto\s+)?reais?|(?:como\s+)?planejado\s+e\s+(?:gasto\s+)?real)$""", RegexOption.IGNORE_CASE)
private val RE_TAMBEM_END = Regex("""^(.+?)\s+tambem$""", RegexOption.IGNORE_CASE)
private val RE_ALSO_START = Regex("""^(?:e\s+(?:o|a|os|as)?\s*|tambem\s+(?:o|a)?\s*)(.+)$""", RegexOption.IGNORE_CASE)
private val RE_SAME_GROUP = Regex("""\b(?:no|na|em)\s+mesmo\s+grupo\b""", RegexOption.IGNORE_CASE)
private val RE_PRONOUN = Regex("""^(gastei|paguei|muda|mudar|altera|alterar|apaga|apagar|exclui|excluir)\s+(.+?)\s*\b(?:nele|nela|isso|ele|ela)\b(.*)$""", RegexOption.IGNORE_CASE)
private val RE_PRONOUN_PLAIN = Regex("""^(gastei|paguei|apaga|apagar|exclui|excluir)\s+(?:nele|nela|ele|ela|isso)\b(.*)$""", RegexOption.IGNORE_CASE)

fun followUp(raw: String, mem: GenieMemory): FollowUp? {
    val clean = raw.trim()
    val norm = normalize(clean)

    if (mem.item != null && mem.last != null) {
        RE_CORRECTION.matchEntire(clean)?.let { m ->
            val v = parseNumber(m.groupValues[1])
            if (v != null && v > 0) return FollowUp.Correct(v)
        }
        RE_MORE.matchEntire(clean)?.let { m ->
            val v = parseNumber(m.groupValues[1])
            if (v != null && v > 0) return FollowUp.More(v)
        }
    }

    if (mem.last == "addItems" && mem.item != null && RE_PAID.matches(norm)) {
        return FollowUp.Paid
    }

    val also = RE_TAMBEM_END.matchEntire(norm)?.groupValues?.get(1)
        ?: RE_ALSO_START.matchEntire(norm)?.groupValues?.get(1)
    if (also != null && mem.last != null && Regex("""\d""").containsMatchIn(also)) {
        val rest = clean.replace(Regex("""^(?:e\s+(?:o|a|os|as)?\s*|tamb[eé]m\s+(?:o|a)?\s*)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+tamb[eé]m$""", RegexOption.IGNORE_CASE), "")
            .trim()
        if (mem.last == "addItems") {
            val g = if (mem.group != null) " em ${mem.group}" else ""
            return FollowUp.Text("adicionar $rest$g")
        }
        if (mem.last == "spend") {
            return FollowUp.Text("gastei $rest")
        }
    }

    if (mem.group != null && RE_SAME_GROUP.containsMatchIn(norm)) {
        return FollowUp.Text(clean.replace(RE_SAME_GROUP, "em ${mem.group}"))
    }

    if (mem.item != null) {
        RE_PRONOUN.matchEntire(clean)?.let { m ->
            return FollowUp.Text("${m.groupValues[1]} ${m.groupValues[2]} em ${mem.item}${m.groupValues[3]}".trim())
        }
        RE_PRONOUN_PLAIN.matchEntire(clean)?.let { m ->
            return FollowUp.Text("${m.groupValues[1]} ${mem.item}${m.groupValues[2]}".trim())
        }
    }

    return null
}
