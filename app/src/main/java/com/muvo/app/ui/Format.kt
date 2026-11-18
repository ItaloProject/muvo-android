package com.muvo.app.ui

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val PT_BR = Locale("pt", "BR")
private val VALOR_EDITAVEL = DecimalFormat("#,##0.00", DecimalFormatSymbols(PT_BR))

/** Moeda no padrão do site: R$ 1.234,56. */
val MOEDA: NumberFormat = NumberFormat.getCurrencyInstance(PT_BR)

fun moeda(value: Double): String = MOEDA.format(value)

/** Espaço inseparável: evita quebrar "R$ 200" ou "/mês" sozinhos na linha. */
private const val NBSP = '\u00A0'

/** Moeda com R$ colado ao valor, para não quebrar no meio. */
fun moedaFirme(value: Double): String = moeda(value).replace("R$ ", "R$$NBSP")

/**
 * Ajusta quebras frágeis em textos de UI: R$, /mês, a.a. e unidades curtas
 * ficam unidos ao número. Também cola a última palavra para não cair sozinha na linha de baixo.
 */
fun textoFirme(texto: String): String {
    var t = texto
        .replace("R$ ", "R$$NBSP")
        .replace("/mês", "${NBSP}/mês")
        .replace(" a.a.", "${NBSP}a.a.")
        .replace(" / mês", "${NBSP}/${NBSP}mês")
    // Última palavra curta (ex.: "agora.") não quebra sozinha.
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
    if (value == 0.0) "" else String.format(PT_BR, "%.2f", value)

/** Valor monetário editável com centavos e milhares: 1234.5 vira "1.234,50". */
fun valorMonetarioEditavel(value: Double): String =
    if (value == 0.0) "" else VALOR_EDITAVEL.format(value)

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
    return VALOR_EDITAVEL.format(centavos / 100.0)
}

/** Mês no formato AAAA-MM, com o nome por extenso: "Novembro 2026". */
fun mesLabel(month: String): String {
    val text = YearMonth.parse(month).format(DateTimeFormatter.ofPattern("MMMM yyyy", PT_BR))
    return text.replaceFirstChar { it.titlecase(PT_BR) }
}
