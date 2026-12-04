package com.muvo.app.genie

import kotlin.math.abs
import kotlin.math.min

/** Distância de edição (Damerau-Levenshtein) entre duas palavras já normalizadas. */
fun distance(a: String, b: String): Int {
    if (a == b) return 0
    val m = a.length
    val n = b.length
    if (m == 0) return n
    if (n == 0) return m
    if (abs(m - n) > 3) return 4
    val dp = Array(m + 1) { IntArray(n + 1) }
    for (i in 0..m) dp[i][0] = i
    for (j in 0..n) dp[0][j] = j
    for (i in 1..m) {
        for (j in 1..n) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            var d = min(
                min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                dp[i - 1][j - 1] + cost,
            )
            if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                d = min(d, dp[i - 2][j - 2] + 1)
            }
            dp[i][j] = d
        }
    }
    return dp[m][n]
}

private fun tolerance(len: Int): Int = when {
    len >= 8 -> 2
    len >= 4 -> 1
    else -> 0
}

/** Parecido o bastante para ser erro de digitação (textos já normalizados). */
fun similar(a: String, b: String): Boolean {
    if (a == b) return true
    if (a.isEmpty() || b.isEmpty() || a[0] != b[0]) return false
    return distance(a, b) <= tolerance(min(a.length, b.length))
}

private val COMMANDS = setOf(
    "adicionar", "adiciona", "adicione", "colocar", "coloca", "coloque", "incluir", "inclui", "inclua", "lancar", "lanca", "lance",
    "criar", "cria", "crie", "grupo", "grupos", "categoria", "categorias", "novo", "nova", "item", "itens",
    "gastei", "gastamos", "paguei", "comprei", "recebi", "ganhei", "entrou", "salario", "renda", "receita",
    "apagar", "apaga", "apague", "excluir", "exclui", "exclua", "remover", "remove", "deletar", "deleta",
    "mudar", "muda", "mude", "alterar", "altera", "atualizar", "atualiza", "ajustar", "ajusta", "trocar", "troca",
    "quanto", "quantos", "sobra", "sobrou", "posso", "gastar", "cortar", "reduzir", "economizar", "juntar", "guardar",
    "parcela", "parcelar", "financiamento", "emprestimo", "investindo", "aplicando", "resumo", "ajuda",
)

private val KEEP = setOf(
    "sobre", "venda", "vendas", "passo", "crise", "nove", "novos", "novas", "gasto", "gastos", "quanta", "posse",
    "rende", "rendem", "rendeu", "render", "rendo", "rendes", "rendimento", "rendimentos", "renderam", "rendera", "rendendo",
)

private val RE_DIGIT = Regex("""\d""")
private val RE_WS = Regex("""\s+""")

/** Corrige erros de digitação nos comandos, só nas três primeiras palavras. */
fun fixTypos(raw: String): String {
    val words = raw.trim().split(RE_WS).toMutableList()
    for (i in 0 until min(3, words.size)) {
        val w = words[i]
        if (w.length < 4 || RE_DIGIT.containsMatchIn(w) || w in COMMANDS || w in KEEP) continue
        val best = COMMANDS
            .filter { similar(w, it) }
            .minByOrNull { distance(w, it) }
        if (best != null) words[i] = best
    }
    return words.joinToString(" ")
}
