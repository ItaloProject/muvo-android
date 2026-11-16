package com.muvo.app.ui

import com.muvo.app.formato.formatarDecimal
import com.muvo.app.formato.formatarMoeda
import androidx.compose.ui.graphics.Color
import com.muvo.app.tempo.YearMonth

/** Moeda no padrão do site: R$ 1.234,56. */
fun moeda(value: Double): String = formatarMoeda(value)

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
