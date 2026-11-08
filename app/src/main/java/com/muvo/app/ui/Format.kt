package com.muvo.app.ui

import java.text.NumberFormat
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val PT_BR = Locale("pt", "BR")

/** Moeda no padrão do site: R$ 1.234,56. */
val MOEDA: NumberFormat = NumberFormat.getCurrencyInstance(PT_BR)

fun moeda(value: Double): String = MOEDA.format(value)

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

/** Mês no formato AAAA-MM, com o nome por extenso: "Novembro 2026". */
fun mesLabel(month: String): String {
    val text = YearMonth.parse(month).format(DateTimeFormatter.ofPattern("MMMM yyyy", PT_BR))
    return text.replaceFirstChar { it.titlecase(PT_BR) }
}
