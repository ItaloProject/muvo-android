package com.muvo.app.data

import java.util.Locale

/** Data das taxas de referência do catálogo, como no site. As taxas mudam todo dia. */
const val RENDA_FIXA_REFERENCIA = "25/09/2026"

/** Título de renda fixa (porta do RENDA_FIXA_CATALOG do site). `indice` é cdi, pre ou ipca. */
data class RendaFixaTitulo(
    val id: String,
    val nome: String,
    /** Grupo da lista: "CDB" ou "LCI · LCA". */
    val grupo: String,
    val indice: String,
    val valor: Double,
    val descricao: String,
)

/** CDB, LCI e LCA com as taxas de referência do site. */
val RENDA_FIXA_CDB_LCI_LCA: List<RendaFixaTitulo> = listOf(
    RendaFixaTitulo("cdb-pos", "CDB pós-fixado", "CDB", "cdi", 105.0,
        "Rende um percentual do CDI, definido pelo banco na hora da compra"),
    RendaFixaTitulo("cdb-pre", "CDB prefixado", "CDB", "pre", 14.5,
        "Taxa travada até o vencimento, definida pelo banco na hora da compra"),
    RendaFixaTitulo("cdb-ipca", "CDB atrelado à inflação", "CDB", "ipca", 8.0,
        "Inflação mais uma taxa fixa, travada até o vencimento"),
    RendaFixaTitulo("lca-pos", "LCA pós-fixada", "LCI · LCA", "cdi", 92.0,
        "Letra do agronegócio · sem Imposto de Renda · taxa definida pelo banco"),
    RendaFixaTitulo("lci-pos", "LCI pós-fixada", "LCI · LCA", "cdi", 81.5,
        "Letra imobiliária · sem Imposto de Renda · taxa definida pelo banco"),
    RendaFixaTitulo("lca-pre", "LCA prefixada", "LCI · LCA", "pre", 11.5,
        "Taxa travada e sem Imposto de Renda, definida pelo banco na hora da compra"),
    RendaFixaTitulo("lci-pre", "LCI prefixada", "LCI · LCA", "pre", 11.2,
        "Taxa travada e sem Imposto de Renda, definida pelo banco na hora da compra"),
    RendaFixaTitulo("lca-ipca", "LCA atrelada à inflação", "LCI · LCA", "ipca", 5.2,
        "Inflação mais taxa fixa, sem Imposto de Renda, travada até o vencimento"),
)

/** Número com vírgula e sem zeros à direita: 14,5 → "14,5%", 105 → "105%". */
private fun percentual(valor: Double, casas: Int): String {
    val texto = String.format(Locale("pt", "BR"), "%.${casas}f", valor)
    val limpo = if (texto.contains(',')) texto.trimEnd('0').trimEnd(',') else texto
    return "$limpo%"
}

/** Taxa escrita para a pessoa, como o site: "14,5% ao ano", "Inflação + 8%", "105% do CDI". */
fun taxaTitulo(indice: String, valor: Double): String = when (indice) {
    "selic" -> "Selic + ${percentual(valor, 2)} a.a."
    "pre" -> "${percentual(valor, 2)} ao ano"
    "ipca" -> "Inflação + ${percentual(valor, 2)}"
    "cdi" -> "${percentual(valor, 1)} do CDI"
    else -> ""
}
