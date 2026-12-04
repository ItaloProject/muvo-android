package com.muvo.app.genie

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.round

const val NUMBER_RE: String = """(?:r\$\s*)?\d[\d.,]*(?:\s?(?:k|mil)\b)?"""

private val ACENTOS_MAP = mapOf(
    'á' to 'a', 'à' to 'a', 'â' to 'a', 'ã' to 'a', 'ä' to 'a', 'å' to 'a',
    'é' to 'e', 'è' to 'e', 'ê' to 'e', 'ë' to 'e',
    'í' to 'i', 'ì' to 'i', 'î' to 'i', 'ï' to 'i',
    'ó' to 'o', 'ò' to 'o', 'ô' to 'o', 'õ' to 'o', 'ö' to 'o',
    'ú' to 'u', 'ù' to 'u', 'û' to 'u', 'ü' to 'u',
    'ç' to 'c', 'ñ' to 'n', 'ý' to 'y', 'ÿ' to 'y',
    'Á' to 'a', 'À' to 'a', 'Â' to 'a', 'Ã' to 'a', 'Ä' to 'a', 'Å' to 'a',
    'É' to 'e', 'È' to 'e', 'Ê' to 'e', 'Ë' to 'e',
    'Í' to 'i', 'Ì' to 'i', 'Î' to 'i', 'Ï' to 'i',
    'Ó' to 'o', 'Ò' to 'o', 'Ô' to 'o', 'Õ' to 'o', 'Ö' to 'o',
    'Ú' to 'u', 'Ù' to 'u', 'Û' to 'u', 'Ü' to 'u',
    'Ç' to 'c', 'Ñ' to 'n', 'Ý' to 'y',
)

/**
 * Minúsculas, sem acentos (NFD-equivalente em Kotlin puro), sem marcas combinantes
 * e com espaços colapsados.
 */
fun normalize(s: String): String {
    val sb = StringBuilder(s.length)
    var prevSpace = true
    for (ch in s) {
        if (ch in '\u0300'..'\u036f') continue
        val mapped = ACENTOS_MAP[ch] ?: ch.lowercaseChar()
        if (mapped.isWhitespace()) {
            if (!prevSpace) {
                sb.append(' ')
                prevSpace = true
            }
        } else {
            sb.append(mapped)
            prevSpace = false
        }
    }
    if (sb.isNotEmpty() && sb[sb.length - 1] == ' ') sb.deleteAt(sb.length - 1)
    return sb.toString()
}

private val RE_CURRENCY_OR_SPACES = Regex("""r\$\s*|\s+""", RegexOption.IGNORE_CASE)
private val RE_MILLION_SUFFIX = Regex("""(milh[oõ]es|milhao|milh[ãa]o|m|k|mil)$""", RegexOption.IGNORE_CASE)
private val RE_TRAIL_PUNCT = Regex("""[.,]+$""")
private val RE_PT_THOUSANDS = Regex("""^-?\d{1,3}(\.\d{3})+(,\d+)?$""")
private val RE_COMMA_DECIMAL = Regex("""^-?\d+,\d+$""")
private val RE_DOT_DECIMAL = Regex("""^-?\d+(\.\d+)?$""")
private val RE_IS_DIGIT = Regex("""\d""")

/**
 * Lê número no formato brasileiro: "1.500,50", "2.000", "R$ 35", "5k", "2 mil", "1,5 milhão".
 * Em "1.500", o ponto com 3 dígitos indica milhar (em português).
 */
fun parseNumber(raw: String): Double? {
    var s = raw.trim().replace(RE_CURRENCY_OR_SPACES, "").lowercase()
    if (s.isEmpty()) return null
    var mult = 1.0
    val suf = RE_MILLION_SUFFIX.find(s)
    if (suf != null) {
        val tail = suf.groupValues[1]
        mult = if (tail == "k" || tail == "mil") 1_000.0 else 1_000_000.0
        s = s.substring(0, suf.range.first)
    }
    s = s.replace(RE_TRAIL_PUNCT, "")
    if (s.isEmpty()) return null

    val numStr = when {
        s.contains(",") && s.contains(".") -> s.replace(".", "").replace(",", ".")
        RE_PT_THOUSANDS.matches(s) -> s.replace(".", "")
        RE_COMMA_DECIMAL.matches(s) -> s.replace(",", ".")
        RE_DOT_DECIMAL.matches(s) -> s
        else -> return null
    }
    val n = numStr.toDoubleOrNull() ?: return null
    return if (n.isFinite()) n * mult else null
}

private data class CalcToken(val kind: String, val num: Double = 0.0, val op: String = "")

private val RE_OP_DE = Regex("""%\s*(?:de|do|da|dos|das|sobre)\b""", RegexOption.IGNORE_CASE)
private val RE_OP_VEZES = Regex("""\bvezes\b""", RegexOption.IGNORE_CASE)
private val RE_OP_MULT_POR = Regex("""\bmultiplicado por\b""", RegexOption.IGNORE_CASE)
private val RE_OP_DIV = Regex("""\bdividido por\b|\bdividido\b|\bsobre\b""", RegexOption.IGNORE_CASE)
private val RE_OP_MAIS = Regex("""\bmais\b""", RegexOption.IGNORE_CASE)
private val RE_OP_MENOS = Regex("""\bmenos\b""", RegexOption.IGNORE_CASE)
private val RE_OP_POW = Regex("""\belevado a\b""", RegexOption.IGNORE_CASE)
private val RE_LETTER_X = Regex("""([\d)%])\s*x\s*(?=[\d(r])""", RegexOption.IGNORE_CASE)
private val RE_SPACE_AROUND_THOU_OP = Regex("""\b(\d+)\s+(milh[oõ]es|milhao|m|k|mil)\b""", RegexOption.IGNORE_CASE)
private val RE_CLEAN_CURRENCY = Regex("""r\$\s*""", RegexOption.IGNORE_CASE)

private val RE_TOKEN = Regex(
    """^(\d[\d.,]*(?:\s*(?:milh[oõ]es|milhao|mil|k|m))?|[+\-*/^()%])""",
    RegexOption.IGNORE_CASE,
)

private fun tokenize(raw: String): List<CalcToken>? {
    var s = normalize(raw)
        .replace('−', '-')
        .replace('–', '-')
        .replace('×', '*')
        .replace('÷', '/')
        .replace(RE_OP_DIV, "/")
        .replace(RE_OP_MULT_POR, "*")
        .replace(RE_OP_VEZES, "*")
        .replace(RE_OP_MAIS, "+")
        .replace(RE_OP_MENOS, "-")
        .replace(RE_OP_POW, "^")
        .replace(RE_LETTER_X, "$1*")
        .replace(RE_OP_DE, "% *")
        .replace(RE_SPACE_AROUND_THOU_OP, "$1$2")
        .replace(RE_CLEAN_CURRENCY, "")
        .trim()

    val out = mutableListOf<CalcToken>()
    while (s.isNotEmpty()) {
        if (s[0].isWhitespace()) {
            s = s.trimStart()
            continue
        }
        val m = RE_TOKEN.find(s) ?: return null
        val t = m.value
        s = s.substring(t.length)
        if (t in setOf("+", "-", "*", "/", "^", "(", ")", "%")) {
            out.add(CalcToken("op", op = t))
        } else {
            val n = parseNumber(t) ?: return null
            out.add(CalcToken("num", num = n))
        }
    }
    return out
}

private val RE_PERCENT_DE = Regex("""^\s*([\d.,]+)\s*%\s*de\s*(.+)$""", RegexOption.IGNORE_CASE)
private val RE_EM_PARCELAS = Regex("""^\s*([\d.,]+(?:\s*(?:mil|k))?)\s*(?:em|dividido\s+(?:em|por))\s*(\d+)\s*(?:x|vezes|parcelas?)?\s*$""", RegexOption.IGNORE_CASE)
private val RE_DESCONTO = Regex("""^\s*([\d.,]+(?:\s*(?:mil|k))?)\s*com\s*([\d.,]+)\s*%\s*de\s*desconto\s*$""", RegexOption.IGNORE_CASE)

/**
 * Resolve expressões matemáticas sem usar eval().
 * Suporta +, -, *, /, ^, parênteses, "%", "X% de Y", "A + B%", "A - B%",
 * "X em Yx", "X com Y% de desconto". Devolve null em divisão por zero ou sintaxe inválida.
 */
fun evaluate(raw: String): Double? {
    val clean = raw.trim()
    if (clean.isEmpty()) return null

    RE_PERCENT_DE.matchEntire(clean)?.let { pct ->
        val p = parseNumber(pct.groupValues[1])
        val base = evaluate(pct.groupValues[2])
        if (p != null && base != null) return round8(base * (p / 100.0))
    }

    RE_EM_PARCELAS.matchEntire(clean)?.let { split ->
        val total = parseNumber(split.groupValues[1])
        val n = split.groupValues[2].toDoubleOrNull()
        if (total != null && n != null && n > 0) return round8(total / n)
    }

    RE_DESCONTO.matchEntire(clean)?.let { disc ->
        val total = parseNumber(disc.groupValues[1])
        val p = parseNumber(disc.groupValues[2])
        if (total != null && p != null) return round8(total * (1.0 - p / 100.0))
    }

    val tokens = tokenize(clean) ?: return null
    if (tokens.isEmpty()) return null

    var pos = 0
    fun peek(): CalcToken? = tokens.getOrNull(pos)
    fun eat(op: String): Boolean {
        val t = peek()
        if (t?.kind == "op" && t.op == op) {
            pos++
            return true
        }
        return false
    }

    var exprFn: (() -> Pair<Double, Boolean>?)? = null

    fun primary(): Pair<Double, Boolean>? {
        if (eat("-")) {
            val v = primary() ?: return null
            return -v.first to v.second
        }
        if (eat("+")) return primary()
        val v: Double
        if (eat("(")) {
            val inner = exprFn!!() ?: return null
            if (!eat(")")) return null
            v = inner.first
            return v to false
        } else {
            val t = peek()
            if (t?.kind != "num") return null
            pos++
            v = t.num
        }
        return if (eat("%")) (v to true) else (v to false)
    }

    fun asNum(p: Pair<Double, Boolean>): Double = if (p.second) p.first / 100.0 else p.first

    fun power(): Pair<Double, Boolean>? {
        val base = primary() ?: return null
        if (eat("^")) {
            val exp = power() ?: return null
            return asNum(base).pow(asNum(exp)) to false
        }
        return base
    }

    fun term(): Pair<Double, Boolean>? {
        var left = power() ?: return null
        while (true) {
            val op = when {
                eat("*") -> "*"
                eat("/") -> "/"
                else -> null
            } ?: break
            val right = power() ?: return null
            val r = asNum(right)
            if (op == "/") {
                if (r == 0.0) return null
                left = (asNum(left) / r) to false
            } else {
                left = (asNum(left) * r) to false
            }
        }
        return left
    }

    fun additive(): Pair<Double, Boolean>? {
        var left = term() ?: return null
        while (true) {
            val op = when {
                eat("+") -> "+"
                eat("-") -> "-"
                else -> null
            } ?: break
            val right = term() ?: return null
            val base = asNum(left)
            val r = if (right.second) (base * right.first) / 100.0 else right.first
            left = (if (op == "+") base + r else base - r) to false
        }
        return left
    }

    exprFn = ::additive
    val res = additive() ?: return null
    if (pos != tokens.size) return null
    val value = asNum(res)
    if (!value.isFinite()) return null
    return round8(value)
}

private fun round8(v: Double): Double = round(v * 1e8) / 1e8

private val RE_MATH_LEAD = Regex("""^(?:quanto (?:e|da|fica|sao)|calcul[ae]r?|conta|resultado de)\s*:?\s*""")
private val RE_MATH_TRAIL = Regex("""[?=]\s*$""")
private val RE_MATH_STRIPPED_WORDS = Regex("""\b(dividido por|multiplicado por|vezes|mais|menos|elevado a|de|do|da|dos|das|sobre|x|k|mil|r\$)\b""")
private val RE_MATH_ALLOWED = Regex("""^[\d\s.,+\-*/^()%×÷r$]+$""")
private val RE_MATH_HAS_OP = Regex("""[+\-*/^%×÷]|\b(vezes|mais|menos|dividido|multiplicado|elevado|x)\b""")

fun mathBody(raw: String): String =
    normalize(raw).replace(RE_MATH_LEAD, "").replace(RE_MATH_TRAIL, "")

fun looksLikeMath(raw: String): Boolean {
    val s = mathBody(raw)
    if (!RE_IS_DIGIT.containsMatchIn(s)) return false
    val stripped = s.replace(RE_MATH_STRIPPED_WORDS, " ")
    return RE_MATH_ALLOWED.matches(stripped) && RE_MATH_HAS_OP.containsMatchIn(s)
}

data class FoldedExpr(val expr: String, val value: Double)
data class FoldMathResult(val text: String, val exprs: List<FoldedExpr>)

private val FOLD_OP = """(?:[+*/^×÷x]|-(?=\s*(?:r\$\s*)?\d)|\bmais\b|\bmenos\b|\bvezes\b|\bdividido por\b|\bmultiplicado por\b)"""
private val RE_FOLD_EXPR = Regex("""$NUMBER_RE%?(?:\s*$FOLD_OP\s*$NUMBER_RE%?)+""")

/** Resolve contas no meio de um pedido: "adicionar 1,19 + 34,01 de railway" -> "adicionar 35,20 de railway". */
fun foldMath(text: String): FoldMathResult {
    val exprs = mutableListOf<FoldedExpr>()
    val out = RE_FOLD_EXPR.replace(text) { m ->
        val v = evaluate(m.value)
        if (v == null || v < 0) return@replace m.value
        val value = round(v * 100.0) / 100.0
        exprs.add(FoldedExpr(m.value.trim(), value))
        formatPtBr(value, 2, 2).replace(".", "")
    }
    return FoldMathResult(out, exprs)
}

private val RE_HAS_CALC_OP = Regex("""[+\-*/×÷^%]|\b(?:de|vezes|dividido|elevado)\b""", RegexOption.IGNORE_CASE)

/** Preview enquanto digita no visor da calculadora. */
fun previewCalc(raw: String): Double? {
    if (!RE_HAS_CALC_OP.containsMatchIn(raw)) return null
    return evaluate(raw)
}

private val RE_STARTS_WITH_OP = Regex("""^[+\-−*×/÷^]|^x\s""", RegexOption.IGNORE_CASE)

/** Se a pessoa começar com operador ("+ 50", "* 2"), puxa o último resultado antes. */
fun withLast(input: String, lastCalc: Double?): String {
    val trimmed = input.trim()
    if (lastCalc == null || !RE_STARTS_WITH_OP.containsMatchIn(trimmed)) return input
    return "${formatPtBr(lastCalc, 0, 6)} $trimmed"
}

/** Formata número no padrão pt-BR com separador de milhar e vírgula decimal. */
fun formatPtBr(value: Double, minDecimals: Int, maxDecimals: Int): String {
    if (!value.isFinite()) return "0"
    val negative = value < 0
    val absVal = abs(value)
    val factor = 10.0.pow(maxDecimals)
    val scaled = floor(absVal * factor + 0.5).toLong()
    val factorLong = factor.toLong().coerceAtLeast(1L)
    val intPart = (scaled / factorLong).toString()
    val grouped = buildString {
        intPart.forEachIndexed { idx, ch ->
            if (idx > 0 && (intPart.length - idx) % 3 == 0) append('.')
            append(ch)
        }
    }
    if (maxDecimals == 0) {
        return if (negative && scaled != 0L) "-$grouped" else grouped
    }
    var frac = (scaled % factorLong).toString().padStart(maxDecimals, '0')
    while (frac.length > minDecimals && frac.endsWith('0')) {
        frac = frac.dropLast(1)
    }
    val text = if (frac.isNotEmpty()) "$grouped,$frac" else grouped
    return if (negative && scaled != 0L) "-$text" else text
}

/** Número formatado para resposta: inteiro sem casas decimais, senão até 2 casas. */
fun fmt(n: Double): String {
    val inteiro = abs(n - round(n)) < 1e-6
    return formatPtBr(n, minDecimals = if (inteiro) 0 else 2, maxDecimals = if (inteiro) 0 else 2)
}

/** Moeda no padrão brasileiro: R$ 1.234,56 (ou -R$ 1.234,56). */
fun brl(n: Double): String {
    val text = formatPtBr(abs(n), minDecimals = 2, maxDecimals = 2)
    val zeroed = text.all { it == '0' || it == ',' || it == '.' }
    return if (n < 0 && !zeroed) "-R$ $text" else "R$ $text"
}

private val RE_PURE_CALC_LINE = Regex("""^[\d\s.,+\-−*×/÷^%()]+$""")
private val RE_INT_GROUP = Regex("""\d+(?:[.,]\d*)?""")

/**
 * Formata números inteiros em expressões puras ("1500+300" -> "1.500+300")
 * sem tocar em frases com letras.
 */
fun groupCalcNumbers(v: String): String {
    if (!RE_PURE_CALC_LINE.matches(v) || !RE_IS_DIGIT.containsMatchIn(v)) return v
    return RE_INT_GROUP.replace(v) { m ->
        val raw = m.value
        if (raw.contains(",") || raw.contains(".")) {
            val comma = raw.indexOf(',')
            val dot = raw.indexOf('.')
            val idx = if (comma >= 0) comma else dot
            val intDigits = raw.substring(0, idx).replace(".", "")
            val rest = raw.substring(idx)
            if (intDigits.length <= 3) raw else "${groupInt(intDigits)}$rest"
        } else {
            if (raw.length <= 3) raw else groupInt(raw)
        }
    }
}

private fun groupInt(digits: String): String = buildString {
    digits.forEachIndexed { i, c ->
        if (i > 0 && (digits.length - i) % 3 == 0) append('.')
        append(c)
    }
}
