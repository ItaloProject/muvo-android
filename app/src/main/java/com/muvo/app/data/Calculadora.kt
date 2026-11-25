package com.muvo.app.data

import com.muvo.app.ui.moeda
import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

/*
 * Calculadora do assistente: contas de aritmética escritas do jeito que a pessoa fala,
 * resolvidas no próprio aparelho, sem esperar o servidor.
 *   "12 x 345,90"        "1.500 + 20%"        "20% de 800"
 *   "quanto é 2,5 mil / 5"   "(100 + 50) * 3"      "1,01 ^ 12"
 * Só responde quando a mensagem inteira é uma conta; qualquer outra palavra devolve nulo
 * e a pergunta segue para o assistente normal.
 */

private sealed class Tok {
    /** `texto` é como a pessoa digitou (para repetir a conta na resposta). */
    data class Num(val valor: Double, val porcento: Boolean, val texto: String) : Tok()
    data class Op(val simbolo: Char) : Tok()
    data object Abre : Tok()
    data object Fecha : Tok()
}

private val ENFEITE = setOf(
    "quanto", "e", "eh", "da", "calcula", "calcule", "calcular", "calculadora", "me", "ajuda", "a", "faz", "faca",
    "resultado", "conta", "ao", "o", "qual", "seria", "fica", "da", "da", "r", "reais", "real", "pra", "para",
)

private val MULTIPLICADORES = mapOf(
    "mil" to 1_000.0, "k" to 1_000.0,
    "milhao" to 1_000_000.0, "milhoes" to 1_000_000.0, "mi" to 1_000_000.0,
    "bilhao" to 1_000_000_000.0, "bilhoes" to 1_000_000_000.0,
)

/** "1.234,56" → 1234.56; "1.500" → 1500; "1.5" → 1.5; "345,90" → 345.9. */
private fun lerNumero(bruto: String): Double? {
    val t = bruto.trimEnd('.', ',')
    if (t.isEmpty()) return null
    val normal = when {
        ',' in t -> t.replace(".", "").replace(',', '.')
        Regex("""\d{1,3}(\.\d{3})+""").matches(t) -> t.replace(".", "")
        else -> t
    }
    return normal.toDoubleOrNull()
}

private fun tokenizar(entrada: String): List<Tok>? {
    val s = semAcentos(entrada.lowercase())
    val toks = mutableListOf<Tok>()
    var i = 0
    var dinheiro = false

    fun peekPalavra(de: Int): Pair<String, Int>? {
        var j = de
        while (j < s.length && s[j] == ' ') j++
        val ini = j
        while (j < s.length && s[j] in 'a'..'z') j++
        return if (j > ini) s.substring(ini, j) to j else null
    }

    while (i < s.length) {
        val c = s[i]
        when {
            c == ' ' || c == '?' || c == '=' || c == '!' -> i++
            c.isDigit() || ((c == ',' || c == '.') && i + 1 < s.length && s[i + 1].isDigit()) -> {
                var j = i
                while (j < s.length && (s[j].isDigit() || s[j] == '.' || s[j] == ',')) j++
                // Ponto ou vírgula no fim ("em 100." ) não faz parte do número.
                var fim = j
                while (fim > i && (s[fim - 1] == '.' || s[fim - 1] == ',')) fim--
                var valor = lerNumero(s.substring(i, fim)) ?: return null
                var texto = s.substring(i, fim)
                j = fim
                // "2,5 mil", "3k", "1 milhão"
                peekPalavra(j)?.let { (palavra, depois) ->
                    MULTIPLICADORES[palavra]?.let { m ->
                        valor *= m
                        texto += " $palavra"
                        j = depois
                    }
                }
                var porcento = false
                var k = j
                while (k < s.length && s[k] == ' ') k++
                if (k < s.length && s[k] == '%') {
                    porcento = true
                    texto += "%"
                    j = k + 1
                }
                toks += Tok.Num(valor, porcento, texto)
                i = j
            }
            c == '+' -> { toks += Tok.Op('+'); i++ }
            c == '-' || c == '−' || c == '–' -> { toks += Tok.Op('-'); i++ }
            c == '*' || c == '×' -> { toks += Tok.Op('*'); i++ }
            c == '/' || c == '÷' || c == ':' -> { toks += Tok.Op('/'); i++ }
            c == '^' -> { toks += Tok.Op('^'); i++ }
            c == '(' -> { toks += Tok.Abre; i++ }
            c == ')' -> { toks += Tok.Fecha; i++ }
            c == 'r' && i + 1 < s.length && s[i + 1] == '$' -> { dinheiro = true; i += 2 }
            c in 'a'..'z' -> {
                var j = i
                while (j < s.length && s[j] in 'a'..'z') j++
                val palavra = s.substring(i, j)
                i = j
                when (palavra) {
                    "mais" -> toks += Tok.Op('+')
                    "menos" -> toks += Tok.Op('-')
                    "vezes", "x" -> toks += Tok.Op('*')
                    "dividido" -> {
                        toks += Tok.Op('/')
                        peekPalavra(i)?.takeIf { it.first == "por" }?.let { i = it.second }
                    }
                    "elevado" -> {
                        toks += Tok.Op('^')
                        peekPalavra(i)?.takeIf { it.first == "a" }?.let { i = it.second }
                    }
                    "quadrado" -> { toks += Tok.Op('^'); toks += Tok.Num(2.0, false, "2") }
                    "de" -> {
                        // "20% de 800": só vale depois de um percentual.
                        if ((toks.lastOrNull() as? Tok.Num)?.porcento != true) return null
                        toks += Tok.Op('*')
                    }
                    "reais", "real" -> dinheiro = true
                    in ENFEITE -> Unit
                    else -> return null
                }
            }
            else -> return null
        }
    }
    if (dinheiro) toks.add(0, Tok.Op('$')) // marcador de "é dinheiro"; removido antes de calcular
    return toks
}

private class Contador(private val toks: List<Tok>) {
    var pos = 0
    var operacoes = 0

    class Val(val v: Double, val pct: Boolean) {
        val plano: Double get() = if (pct) v / 100.0 else v
    }

    private fun proximo(): Tok? = toks.getOrNull(pos)

    fun expressao(): Val {
        var esq = termo()
        while (true) {
            val op = (proximo() as? Tok.Op)?.simbolo
            if (op != '+' && op != '-') break
            pos++
            operacoes++
            val dir = termo()
            // "500 + 10%" é 500 mais 10% de 500.
            val delta = if (dir.pct) esq.plano * dir.v / 100.0 else dir.plano
            esq = Val(if (op == '+') esq.plano + delta else esq.plano - delta, false)
        }
        return esq
    }

    private fun termo(): Val {
        var esq = potencia()
        while (true) {
            val op = (proximo() as? Tok.Op)?.simbolo
            if (op != '*' && op != '/') break
            pos++
            operacoes++
            val dir = potencia()
            esq = Val(if (op == '*') esq.plano * dir.plano else esq.plano / dir.plano, false)
        }
        return esq
    }

    private fun potencia(): Val {
        val base = unario()
        val op = (proximo() as? Tok.Op)?.simbolo
        if (op == '^') {
            pos++
            operacoes++
            val exp = potencia()
            return Val(base.plano.pow(exp.plano), false)
        }
        return base
    }

    private fun unario(): Val {
        val t = proximo()
        if (t is Tok.Op && (t.simbolo == '-' || t.simbolo == '+')) {
            pos++
            val v = unario()
            return Val(if (t.simbolo == '-') -v.plano else v.plano, false)
        }
        return primario()
    }

    private fun primario(): Val {
        when (val t = proximo()) {
            is Tok.Num -> { pos++; return Val(t.valor, t.porcento) }
            Tok.Abre -> {
                pos++
                val v = expressao()
                if (proximo() != Tok.Fecha) throw IllegalArgumentException("parêntese aberto")
                pos++
                return Val(v.plano, false)
            }
            else -> throw IllegalArgumentException("conta incompleta")
        }
    }
}

private fun formatarResultado(valor: Double, dinheiro: Boolean): String {
    if (dinheiro) return moeda(valor).replace(' ', ' ')
    val arredondado = (valor * 1_000_000).roundToLong() / 1_000_000.0
    val texto = formatarDecimal(arredondado, 6, agrupar = true)
    if (',' !in texto) return texto
    val enxuto = texto.trimEnd('0').trimEnd(',')
    // Um único decimal ("4.150,8") soa como erro de digitação: mostra os centavos.
    return if (enxuto.substringAfter(',', "").length == 1) enxuto + "0" else enxuto
}

private fun repetirConta(toks: List<Tok>): String {
    val sb = StringBuilder()
    toks.forEach { t ->
        when (t) {
            is Tok.Num -> {
                if (sb.isNotEmpty() && !sb.endsWith("(")) sb.append(' ')
                sb.append(t.texto)
            }
            is Tok.Op -> sb.append(' ').append(when (t.simbolo) { '*' -> '×'; '/' -> '÷'; else -> t.simbolo })
            Tok.Abre -> { if (sb.isNotEmpty()) sb.append(' '); sb.append('(') }
            Tok.Fecha -> sb.append(')')
        }
    }
    return sb.toString().trim()
}

/**
 * Resolve a conta da mensagem, ou devolve nulo se a mensagem não for uma conta.
 * A resposta vem em markdown simples (negrito com **), igual às do servidor.
 */
fun respostaCalculadora(pergunta: String): String? {
    if (pergunta.length > 200) return null
    var toks = tokenizar(pergunta) ?: return null
    val dinheiro = (toks.firstOrNull() as? Tok.Op)?.simbolo == '$'
    if (dinheiro) toks = toks.drop(1)
    if (toks.none { it is Tok.Num }) return null

    val contador = Contador(toks)
    val resultado = try {
        val v = contador.expressao()
        if (contador.pos != toks.size) return null
        v.plano
    } catch (e: IllegalArgumentException) {
        return null
    }
    if (contador.operacoes == 0) return null
    if (resultado.isNaN() || resultado.isInfinite()) return "Essa conta não tem resultado: não dá para dividir por zero."
    if (abs(resultado) > 1e15) return "O resultado é grande demais para mostrar."

    return "${repetirConta(toks)} = **${formatarResultado(resultado, dinheiro)}**"
}

/** Tira os acentos: "milhão" vira "milhao". */
private fun semAcentos(texto: String): String =
    Normalizer.normalize(texto, Normalizer.Form.NFD).filter { it.category != CharCategory.NON_SPACING_MARK }

/** Número com vírgula decimal e, se pedido, ponto nos milhares: 1234.5 com 2 casas = "1.234,50". */
private fun formatarDecimal(valor: Double, casas: Int, agrupar: Boolean = false): String {
    val negativo = valor < 0
    val fator = 10.0.pow(casas)
    val escalado = kotlin.math.floor(abs(valor) * fator + 0.5).toLong()
    val inteiro = (escalado / fator.toLong()).toString()
    val fracao = if (casas > 0) (escalado % fator.toLong()).toString().padStart(casas, '0') else ""
    val parteInteira = if (agrupar) inteiro.reversed().chunked(3).joinToString(".").reversed() else inteiro
    val texto = if (casas > 0) "$parteInteira,$fracao" else parteInteira
    return if (negativo && escalado != 0L) "-$texto" else texto
}
