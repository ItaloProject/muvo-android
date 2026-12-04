package com.muvo.app.genie

data class Suggestion(val label: String, val value: String)

private val COMMANDS_SUGGEST = listOf(
    "adicionar ", "gastei ", "paguei ", "recebi ", "criar grupo ",
    "apagar ", "mudar ", "quanto sobra", "quanto posso gastar por dia",
    "o que estourou", "resumo do mês", "dicas para economizar",
)

private val RE_AFTER_NUMBER = Regex("""^(.*\b(?:no|na|em|do|da|de)\s+)([^\s\d]{2,})$""", RegexOption.IGNORE_CASE)
private val RE_WS_SUGGEST = Regex("""\s+""")

fun suggest(input: String, names: List<String>): List<Suggestion> {
    val trimmed = input.trimStart()
    if (trimmed.isEmpty()) return emptyList()
    val norm = normalize(trimmed)

    if (" " !in norm) {
        return COMMANDS_SUGGEST
            .filter { normalize(it).startsWith(norm) && normalize(it).trim() != norm }
            .take(4)
            .map { Suggestion(it.trim(), it) }
    }

    val m = RE_AFTER_NUMBER.matchEntire(trimmed) ?: return emptyList()
    val prefix = m.groupValues[1]
    val partial = normalize(m.groupValues[2])
    if (partial.length < 2) return emptyList()

    val unique = names.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    val hits = unique.filter { name ->
        val n = normalize(name)
        n.startsWith(partial) || n.split(RE_WS_SUGGEST).any { it.startsWith(partial) }
    }
    return hits.take(4).map { Suggestion(it, "$prefix$it ") }
}
