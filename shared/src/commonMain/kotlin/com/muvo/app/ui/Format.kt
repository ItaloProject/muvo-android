package com.muvo.app.ui

import com.muvo.app.formato.formatarDecimal
import com.muvo.app.formato.formatarMoeda
import androidx.compose.ui.graphics.Color
import com.muvo.app.tempo.YearMonth

/** Espaço inseparável: evita quebrar "R$ 200" ou "/mês" sozinhos na linha. */
private const val NBSP = '\u00A0'

/** Moeda no padrão do site: R$ 1.234,56. */
fun moeda(value: Double): String = formatarMoeda(value)

/** Moeda com R$ colado ao valor, para não quebrar no meio. */
fun moedaFirme(value: Double): String = moeda(value).replace("R$ ", "R$$NBSP").replace("R$\u00A0", "R$$NBSP")

/**
 * Ajusta quebras frágeis em textos de UI: R$, /mês, a.a. e unidades curtas
 * ficam unidos ao número. Também cola a última palavra para não cair sozinha na linha de baixo.
 */
fun textoFirme(texto: String): String {
    var t = texto
        .replace("R$ ", "R$$NBSP")
        .replace("R$\u00A0", "R$$NBSP")
        .replace("/mês", "${NBSP}/mês")
        .replace(" a.a.", "${NBSP}a.a.")
        .replace(" / mês", "${NBSP}/${NBSP}mês")
    val ultimoEspaco = t.lastIndexOf(' ')
    if (ultimoEspaco in 1 until t.lastIndex) {
        t = t.substring(0, ultimoEspaco) + NBSP + t.substring(ultimoEspaco + 1)
    }
    return t
}

/** Lê um valor digitado em português: "1.234,56", "1234,5" ou "1234.5". Null se não for número. */
fun parseMoeda(text: String): Double? {
    val t = text.trim()
    if (t.isEmpty()) return null
    val normalized = if (t.contains(",")) t.replace(".", "").replace(",", ".") else t
    return normalized.toDoubleOrNull()
}

/** Valor como aparece num campo editável: 1234.5 vira "1234,50". Zero vira campo vazio. */
fun numeroEditavel(value: Double): String =
    if (value == 0.0) "" else formatarDecimal(value, 2)

/** Valor monetário editável com centavos e milhares: 1234.5 vira "1.234,50". */
fun valorMonetarioEditavel(value: Double): String =
    if (value == 0.0) "" else formatarDecimal(value, 2, agrupar = true)

/**
 * Máscara monetária durante a digitação. Cada algarismo novo entra como centavo:
 * "1" → "0,01", "30000" → "300,00", "123456" → "1.234,56".
 * Zero fica campo vazio para o cursor não travar no meio dos zeros.
 */
fun mascaraMoeda(text: String): String {
    val digitos = text.filter(Char::isDigit).takeLast(15)
    if (digitos.isEmpty()) return ""
    val centavos = digitos.toLongOrNull() ?: return ""
    if (centavos == 0L) return ""
    return formatarDecimal(centavos / 100.0, 2, agrupar = true)
}

/** Mês no formato AAAA-MM, com o nome por extenso: "Novembro 2026". */
fun mesLabel(month: String): String {
    val mes = YearMonth.parse(month)
    return mes.nomeMes().replaceFirstChar { it.titlecase() } + " " + mes.year
}

/** Cor a partir de "#RRGGBB" ou "#AARRGGBB". Lança exceção se o texto não for uma cor. */
fun corDeHex(hex: String): Color {
    val h = hex.trim().removePrefix("#")
    val v = h.toLong(16)
    return when (h.length) {
        6 -> Color((0xFF000000L or v).toInt())
        8 -> Color(v.toInt())
        else -> throw IllegalArgumentException("Cor inválida: $hex")
    }
}
