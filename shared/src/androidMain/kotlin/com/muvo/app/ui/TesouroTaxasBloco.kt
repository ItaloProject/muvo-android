package com.muvo.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.muvo.app.data.TesouroTaxas
import com.muvo.app.data.tesouroTaxas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Títulos mostrados no bloco: id da rota /api/tesouro-rates, nome e como a taxa se lê. */
private val TITULOS_TESOURO = listOf(
    Triple("selic-2031", "Tesouro Selic 2031", "Selic + {v}% a.a."),
    Triple("prefixado-2029", "Tesouro Prefixado 2029", "{v}% a.a. até o vencimento"),
    Triple("ipca-2032", "Tesouro IPCA+ 2032", "IPCA + {v}% a.a."),
    Triple("renda-2030", "Tesouro Renda+ 2030", "IPCA + {v}% a.a."),
    Triple("educa-2030", "Tesouro Educa+ 2030", "IPCA + {v}% a.a."),
)

private val FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val AVISO_AMBAR = Color(0xFFFBBF24)

/** Taxas de compra são de dias úteis: acima de três dias sem atualização, avisa que podem estar velhas. */
private fun dataAntiga(data: String): Boolean = runCatching {
    ChronoUnit.DAYS.between(LocalDate.parse(data, FORMATO_DATA), LocalDate.now()) > 3
}.getOrDefault(false)

private fun taxaTexto(v: Double): String = String.format(Locale("pt", "BR"), "%.2f", v)

/** Bloco "Taxas do Tesouro hoje" da subpágina Tesouro. É só informação: não é recomendação. */
@Composable
fun BlocoTaxasTesouro() {
    var taxas by remember { mutableStateOf<TesouroTaxas?>(null) }
    var carregando by remember { mutableStateOf(true) }
    var tentativa by remember { mutableIntStateOf(0) }

    LaunchedEffect(tentativa) {
        carregando = true
        taxas = withContext(Dispatchers.IO) { tesouroTaxas() }
        carregando = false
    }

    val atual = taxas
    SiteCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("TAXAS DO TESOURO HOJE", style = SiteLabel, color = SITE_MUTED, fontWeight = FontWeight.Bold)
            when {
                carregando -> CircularProgressIndicator(modifier = Modifier.size(20.dp))
                atual == null || atual.rates.isEmpty() -> {
                    Text("Não consegui carregar as taxas agora.", style = SiteSub, color = SITE_MUTED)
                    OutlinedButton(onClick = { tentativa++ }) { Text("Tentar de novo") }
                }
                else -> {
                    val data = atual.date
                    if (data != null) {
                        Text(
                            "Taxas de compra de $data, publicadas pelo Tesouro Nacional.",
                            style = SiteSub,
                            color = SITE_MUTED,
                        )
                        if (dataAntiga(data)) {
                            Text(
                                "Estas taxas são de dias atrás e podem ter mudado.",
                                style = SiteSub,
                                color = AVISO_AMBAR,
                            )
                        }
                    }
                    TITULOS_TESOURO.forEach { (id, nome, leitura) ->
                        val valor = atual.rates[id] ?: return@forEach
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(nome, style = SiteBodyStrong, modifier = Modifier.weight(1f))
                            Text(leitura.replace("{v}", taxaTexto(valor)), style = SiteSub, color = SITE_MUTED)
                        }
                    }
                    Text(
                        "Só informação, não é recomendação. As taxas mudam nos dias úteis.",
                        style = SiteMicro,
                        color = SITE_MUTED,
                    )
                }
            }
        }
    }
}
