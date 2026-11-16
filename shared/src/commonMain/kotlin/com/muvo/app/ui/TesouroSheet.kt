package com.muvo.app.ui

import com.muvo.app.plataforma.DispatcherIO

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.muvo.app.data.TesouroTaxas
import com.muvo.app.data.taxaTitulo
import com.muvo.app.data.tesouroTaxas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Ordem e nome das famílias de títulos, como a lista do site. */
private val FAMILIAS = listOf("selic", "prefixado", "ipca", "renda", "educa")
private val NOME_FAMILIA = mapOf(
    "selic" to "Selic",
    "prefixado" to "Prefixado",
    "ipca" to "Inflação (IPCA+)",
    "renda" to "Aposentadoria (Renda+)",
    "educa" to "Educação (Educa+)",
)

private fun familia(id: String): String = id.substringBefore("-")
private fun ano(id: String): Int = id.substringAfterLast("-").toIntOrNull() ?: 0

/** "ipca-js-2037" vira "Tesouro IPCA+ com Juros Semestrais 2037". */
private fun nomeTesouro(id: String): String {
    val base = when (familia(id)) {
        "selic" -> "Tesouro Selic"
        "prefixado" -> "Tesouro Prefixado"
        "ipca" -> "Tesouro IPCA+"
        "renda" -> "Tesouro Renda+"
        "educa" -> "Tesouro Educa+"
        else -> "Tesouro"
    }
    val semestral = if (id.contains("-js-")) " com Juros Semestrais" else ""
    return "$base$semestral ${ano(id)}"
}

/** Índice que define como a taxa se lê: Selic + spread, prefixada ou inflação + taxa. */
private fun indiceTesouro(familia: String): String = when (familia) {
    "selic" -> "selic"
    "prefixado" -> "pre"
    else -> "ipca"
}

/**
 * Lista completa dos títulos do Tesouro Direto com as taxas de compra do dia.
 * Só informação: a pessoa confere a taxa no Tesouro Direto ou no banco antes de comprar.
 */
@Composable
fun TesouroSheet(onAplicar: (TituloAplicavel) -> Unit = {}, onDismiss: () -> Unit) {
    var taxas by remember { mutableStateOf<TesouroTaxas?>(null) }
    var carregando by remember { mutableStateOf(true) }
    var tentativa by remember { mutableIntStateOf(0) }

    LaunchedEffect(tentativa) {
        carregando = true
        taxas = withContext(DispatcherIO) { tesouroTaxas() }
        carregando = false
    }

    val atual = taxas
    val data = atual?.date
    PaginaInvestir(
        titulo = "Tesouro Direto",
        descricao = if (data != null) {
            "Taxas de compra de $data, publicadas pelo Tesouro Nacional. Só informação, não é recomendação."
        } else {
            "Títulos do governo. Só informação, não é recomendação."
        },
        onDismiss = onDismiss,
    ) {
        if (carregando) {
            CarregandoRato(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp))
        } else if (atual == null || atual.rates.isEmpty()) {
            Text("Não consegui carregar as taxas agora.", style = SiteSub, color = SITE_MUTED)
            OutlinedButton(onClick = { tentativa++ }) { Text("Tentar de novo") }
        } else {
            FAMILIAS.forEach { f ->
                val ids = atual.rates.keys.filter { familia(it) == f }.sortedBy { ano(it) }
                if (ids.isNotEmpty()) {
                    Text(NOME_FAMILIA.getValue(f).uppercase(), style = SiteLabel, color = SITE_MUTED)
                    ids.forEach { id ->
                        val valor = atual.rates.getValue(id)
                        SiteCard(
                            modifier = Modifier.fillMaxWidth().clickable {
                                onAplicar(TituloAplicavel(nomeTesouro(id), "Tesouro Direto", indiceTesouro(f), valor, false))
                            },
                            padding = 14.dp,
                        ) {
                            Text(nomeTesouro(id), style = SiteBodyStrong)
                            Text(taxaTitulo(indiceTesouro(f), valor), style = SiteBodyStrong, color = SITE_GREEN_400)
                            Text("Toque para registrar uma aplicação", style = SiteMicro, color = SITE_FOREGROUND)
                        }
                    }
                }
            }
        }
    }
}
