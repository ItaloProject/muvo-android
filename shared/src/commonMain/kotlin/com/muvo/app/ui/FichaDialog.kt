package com.muvo.app.ui

import com.muvo.app.plataforma.DispatcherIO

import com.muvo.app.formato.formatarDecimal

import com.muvo.app.ui.icons.Lucide
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.FiiInfo
import com.muvo.app.data.fiiInfo
import com.muvo.app.data.detectAssetType
import com.muvo.app.data.Provento
import com.muvo.app.data.StockInfo
import com.muvo.app.data.addProvento
import com.muvo.app.data.deleteProvento
import com.muvo.app.data.proventos
import com.muvo.app.data.stockInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val TIPOS_PROVENTO = listOf("Dividendo", "JCP", "Rendimento")

/** Ficha do papel: cotação, sua posição, dados do papel e proventos registrados. */
@Composable
fun FichaDialog(
    api: MuvoApi,
    ticker: String,
    quantidade: Double,
    preco: Double?,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<StockInfo?>(null) }
    var fii by remember { mutableStateOf<FiiInfo?>(null) }
    var lista by remember { mutableStateOf<List<Provento>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadTick by remember { mutableIntStateOf(0) }
    var novo by remember { mutableStateOf(false) }

    LaunchedEffect(reloadTick) {
        try {
            val data = withContext(DispatcherIO) {
                val fundo = if (detectAssetType(ticker) == "FII") api.fiiInfo(ticker) else null
                listOf<Any?>(api.stockInfo(ticker), api.proventos().filter { it.ticker == ticker }, fundo)
            }
            @Suppress("UNCHECKED_CAST")
            info = data[0] as StockInfo?
            @Suppress("UNCHECKED_CAST")
            lista = data[1] as List<Provento>
            fii = data[2] as FiiInfo?
            error = null
        } catch (e: Exception) {
            error = e.message ?: "Não foi possível carregar a ficha."
        } finally {
            loading = false
        }
    }

    fun submit(block: () -> Unit) {
        scope.launch {
            try {
                withContext(DispatcherIO) { block() }
                error = null
            } catch (e: Exception) {
                error = e.message ?: "Erro ao salvar. Tente de novo."
            }
            reloadTick += 1
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = SITE_BACKGROUND) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ticker, style = SiteHeading)
                        info?.name?.takeIf { it.isNotBlank() }?.let {
                            Text(it, style = SiteSub, color = SITE_MUTED)
                        }
                    }
                    TextButton(onClick = onDismiss) { Text("Fechar") }
                }
            }

            // Sem cotas (ficha aberta do catálogo), o bloco "Sua posição" não aparece.
            if (quantidade > 0) item {
                SiteCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("SUA POSIÇÃO", style = SiteLabel, color = SITE_MUTED, fontWeight = FontWeight.Bold)
                        Text("${numeroCurto(quantidade)} cotas", style = SiteStat)
                        if (preco != null) {
                            Text("Cotação ${moeda(preco)} · valor ${moeda(preco * quantidade)}", style = SiteSub, color = SITE_MUTED)
                        } else {
                            Text("Sem cotação agora", style = SiteSub, color = SITE_MUTED)
                        }
                    }
                }
            }

            if (loading) {
                item { CarregandoRato(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp), tamanho = 96.dp) }
            } else {
                fii?.let { f ->
                    item {
                        SiteCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("DADOS DO FUNDO", style = SiteLabel, color = SITE_MUTED, fontWeight = FontWeight.Bold)
                                f.segmento?.let { Text("Segmento: $it", style = SiteSub) }
                                f.tipoFundo?.let { Text("Tipo de fundo: $it", style = SiteSub) }
                                Text("Val. patrimonial p/ cota: ${f.valPatrimonialCota?.let { moeda(it) } ?: "—"}", style = SiteSub)
                                Text(
                                    "Último rendimento: ${f.ultimoRendimento?.let { moeda(it) + (f.ultimoRendimentoRef?.let { r -> " ($r)" } ?: "") } ?: "—"}",
                                    style = SiteSub,
                                )
                                Text("Valor patrimonial: ${f.valorPatrimonial?.let { moeda(it) } ?: "—"}", style = SiteSub)
                            }
                        }
                    }
                }
                info?.let { i ->
                    item {
                        SiteCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("DADOS DO PAPEL", style = SiteLabel, color = SITE_MUTED, fontWeight = FontWeight.Bold)
                                i.segmento?.let { Text("Setor: $it", style = SiteSub) }
                                i.pl?.let { Text("P/L: ${numeroCurto(it)}", style = SiteSub) }
                                i.dividendYieldPct?.let { Text("Dividend yield 12 meses: ${numeroCurto(it)}%", style = SiteSub) }
                                if (i.minimo52s != null && i.maximo52s != null) {
                                    Text(
                                        "Faixa de 52 semanas: ${moeda(i.minimo52s)} a ${moeda(i.maximo52s)}",
                                        style = SiteSub,
                                    )
                                }
                                i.ultimoProvento?.let {
                                    Text(
                                        "Último provento: ${moeda(it)}${i.ultimoProventoTipo?.let { t -> " ($t)" } ?: ""}",
                                        style = SiteSub,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "PROVENTOS REGISTRADOS",
                        style = SiteLabel,
                        color = SITE_MUTED,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(onClick = { novo = true }) { Text("Registrar") }
                }
            }

            error?.let { message ->
                item { Text(message, color = SITE_DESTRUCTIVE, style = SiteSub) }
            }

            if (!loading && lista.isEmpty()) {
                item { Text("Nenhum provento registrado para $ticker.", color = SITE_MUTED, style = SiteSub) }
            }

            items(lista, key = { it.id }) { p ->
                SiteCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(moeda(p.amount), style = SiteStat)
                            Text("${p.type} · dia ${p.paymentDay}", style = SiteLabel, color = SITE_MUTED)
                        }
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape).clickable { submit { api.deleteProvento(p.id) } },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Lucide.Trash2, contentDescription = "Excluir provento", tint = SITE_MUTED, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }

    if (novo) {
        NovoProventoDialog(
            onSave = { valor, dia, tipo ->
                novo = false
                submit { api.addProvento(ticker, valor, dia, tipo) }
            },
            onDismiss = { novo = false },
        )
    }
}

@Composable
private fun NovoProventoDialog(onSave: (Double, Int, String) -> Unit, onDismiss: () -> Unit) {
    var valor by remember { mutableStateOf("") }
    var dia by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf("Dividendo") }
    val valorNum = parseMoeda(valor)
    val diaNum = dia.trim().toIntOrNull()
    val valido = valorNum != null && valorNum > 0 && diaNum != null && diaNum in 1..31

    SiteSheet(titulo = "Registrar provento", onDismiss = onDismiss) {
        SiteCampo(
            rotulo = "Valor por cota",
            valor = valor,
            onValor = { valor = it },
            prefixo = "R$",
            placeholder = "0,00",
            tecladoNumerico = true,
            grande = true,
        )
        SiteCampo(
            rotulo = "Dia do pagamento (1 a 31)",
            valor = dia,
            onValor = { dia = it.filter { c -> c.isDigit() }.take(2) },
            tecladoNumerico = true,
        )
        SiteRotuloCampo("Tipo")
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TIPOS_PROVENTO.forEach { t ->
                FilterChip(selected = tipo == t, onClick = { tipo = t }, label = { Text(t) })
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
            Button(onClick = { onSave(valorNum ?: 0.0, diaNum ?: 1, tipo) }, enabled = valido, modifier = Modifier.weight(1f)) {
                Text("Salvar")
            }
        }
    }
}

private fun numeroCurto(v: Double): String = formatarDecimal(v, 2).trimEnd('0').trimEnd(',')
