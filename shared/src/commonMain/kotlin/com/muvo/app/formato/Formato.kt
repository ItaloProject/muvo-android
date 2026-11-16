package com.muvo.app.formato

import kotlin.math.abs
import kotlin.math.floor

/*
 * Formatação de números no padrão brasileiro (1.234,56), sem depender de java.text.
 * Roda igual no Android e no iOS.
 */

private fun potenciaDeDez(casas: Int): Double {
    var p = 1.0
    repeat(casas) { p *= 10 }
    return p
}

/**
 * Número com vírgula decimal. `agrupar` põe ponto nos milhares: formatarDecimal(1234.5, 2, true) = "1.234,50".
 * Arredonda para cima na metade, como o `String.format("%.2f")` que o app usava.
 */
fun formatarDecimal(valor: Double, casas: Int, agrupar: Boolean = false): String {
    if (valor.isNaN()) return "NaN"
    if (valor.isInfinite()) return if (valor > 0) "∞" else "-∞"
    val negativo = valor < 0
    val fator = potenciaDeDez(casas)
    val escalado = floor(abs(valor) * fator + 0.5).toLong()
    val inteiro = (escalado / fator.toLong()).toString()
    val fracao = if (casas > 0) (escalado % fator.toLong()).toString().padStart(casas, '0') else ""
    val parteInteira = if (agrupar) agruparMilhares(inteiro) else inteiro
    val texto = if (casas > 0) "$parteInteira,$fracao" else parteInteira
    // "-0,00" não existe: um valor que arredonda para zero fica sem sinal.
    return if (negativo && escalado != 0L) "-$texto" else texto
}

private fun agruparMilhares(inteiro: String): String {
    val sb = StringBuilder()
    inteiro.forEachIndexed { i, c ->
        if (i > 0 && (inteiro.length - i) % 3 == 0) sb.append('.')
        sb.append(c)
    }
    return sb.toString()
}

/** Moeda no padrão do site: R$ 1.234,56 (com espaço sem quebra depois do R$, como o Android fazia). */
fun formatarMoeda(valor: Double, casas: Int = 2): String {
    val texto = formatarDecimal(abs(valor), casas, agrupar = true)
    val zerado = texto.all { it == '0' || it == ',' || it == '.' }
    return if (valor < 0 && !zerado) "-R$ $texto" else "R$ $texto"
}

/** Tira acentos e cedilha, para comparar texto em buscas ("ação" casa com "acao"). */
fun semAcentos(texto: String): String = buildString(texto.length) {
    for (c in texto) {
        val i = COM_ACENTO.indexOf(c)
        append(if (i >= 0) SEM_ACENTO[i] else c)
    }
}

private const val COM_ACENTO = "áàâãäéèêëíìîïóòôõöúùûüçñÁÀÂÃÄÉÈÊËÍÌÎÏÓÒÔÕÖÚÙÛÜÇÑ"
private const val SEM_ACENTO = "aaaaaeeeeiiiiooooouuuucnAAAAAEEEEIIIIOOOOOUUUUCN"

/** Arredonda para o inteiro mais próximo, com a metade para cima (igual a `Math.round` do Java). */
fun arredondar(valor: Double): Long = floor(valor + 0.5).toLong()
