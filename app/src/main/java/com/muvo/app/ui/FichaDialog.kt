package com.muvo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.muvo.app.data.FiiInfo
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.Provento
import com.muvo.app.data.StockInfo
import com.muvo.app.data.addProvento
import com.muvo.app.data.deleteProvento
import com.muvo.app.data.deleteStockPosition
import com.muvo.app.data.detectAssetType
import com.muvo.app.data.fiiInfo
import com.muvo.app.data.proventos
import com.muvo.app.data.stockInfo
import com.muvo.app.ui.icons.Lucide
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
    operacoes: Int = 0,
    onExcluida: () -> Unit = {},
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
    var confirmarExclusao by remember { mutableStateOf(false) }

    LaunchedEffect(reloadTick) {
        try {
            val data = withContext(Dispatchers.IO) {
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
                withContext(Dispatchers.IO) { block() }
                error = null
            } catch (e: Exception) {
                error = e.message ?: "Erro ao salvar. Tente de novo."
            }
            reloadTick += 1
        }
    }

    val tipo = detectAssetType(ticker)
    PaginaInvestir(
        titulo = ticker,
        descricao = info?.name?.takeIf { it.isNotBlank() } ?: tipo,
        onDismiss = onDismiss,
    ) {
        if (quantidade > 0) {
            ResumoTituloAplicacao(
                nome = if (quantidade == 1.0) "1 cota" else "${numeroCurto(quantidade)} cotas",
                taxa = preco?.let { moeda(it * quantidade) } ?: "Sem cotação",
                detalhe = if (preco != null) "Cotação ${moeda(preco)} · sua posição" else "Sua posição neste papel",
                destaqueVerde = preco != null,
            )
        } else if (preco != null) {
            ResumoTituloAplicacao(
                nome = ticker,
                taxa = moeda(preco),
                detalhe = "$tipo · cotação atual",
            )
        }

        if (loading) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = SITE_FOREGROUND)
                Text("Carregando ficha…", style = SiteMicro, color = SITE_MUTED)
            }
        } else {
            fii?.let { f ->
                GrupoListaInvestir("DADOS DO FUNDO") {
                    f.segmento?.let { LinhaDadoFicha("Segmento", it) }
                    f.tipoFundo?.let {
                        DivisorListaInvestir()
                        LinhaDadoFicha("Tipo de fundo", it)
                    }
                    DivisorListaInvestir()
                    LinhaDadoFicha("Val. patrimonial p/ cota", f.valPatrimonialCota?.let { moeda(it) } ?: "—")
                    DivisorListaInvestir()
                    LinhaDadoFicha(
                        "Último rendimento",
                        f.ultimoRendimento?.let { moeda(it) + (f.ultimoRendimentoRef?.let { r -> " ($r)" } ?: "") } ?: "—",
                    )
                    DivisorListaInvestir()
                    LinhaDadoFicha("Valor patrimonial", f.valorPatrimonial?.let { moeda(it) } ?: "—")
                }
            }
            info?.let { i ->
                GrupoListaInvestir("DADOS DO PAPEL") {
                    val linhas = buildList {
                        i.segmento?.let { add("Setor" to it) }
                        i.pl?.let { add("P/L" to numeroCurto(it)) }
                        i.dividendYieldPct?.let { add("Rendimento de dividendos (12 meses)" to "${numeroCurto(it)}%") }
                        if (i.minimo52s != null && i.maximo52s != null) {
                            add("Faixa de 52 semanas" to "${moeda(i.minimo52s)} a ${moeda(i.maximo52s)}")
                        }
                        i.ultimoProvento?.let {
                            add(
                                "Último provento" to
                                    moeda(it) + (i.ultimoProventoTipo?.let { t -> " ($t)" } ?: ""),
                            )
                        }
                    }
                    linhas.forEachIndexed { index, (rotulo, valor) ->
                        LinhaDadoFicha(rotulo, valor)
                        if (index < linhas.lastIndex) DivisorListaInvestir()
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "PROVENTOS REGISTRADOS",
                    style = SiteLabel,
                    color = SITE_MUTED,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "Registrar",
                    style = SiteMicro.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
                    color = SITE_FOREGROUND,
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(CircleShape)
                        .border(1.dp, SITE_CARD_BORDER, CircleShape)
                        .clickable { novo = true }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }

            error?.let { message ->
                Text(message, color = SITE_DESTRUCTIVE, style = SiteMicro)
            }

            when {
                loading -> Unit
                lista.isEmpty() -> {
                    val forma = RoundedCornerShape(16.dp)
                    Text(
                        "Nenhum provento registrado para $ticker.",
                        style = SiteBody,
                        color = SITE_MUTED,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SITE_CARD_BG, forma)
                            .border(1.dp, SITE_CARD_BORDER, forma)
                            .padding(16.dp),
                    )
                }
                else -> {
                    GrupoListaInvestir("LANÇAMENTOS") {
                        lista.forEachIndexed { index, p ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 64.dp)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier.size(40.dp).background(Color(0xFF1A1A1A), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Lucide.Wallet, contentDescription = null, tint = SITE_FOREGROUND, modifier = Modifier.size(18.dp))
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(moeda(p.amount), style = SiteBodyStrong)
                                    Text("${p.type} · dia ${p.paymentDay}", style = SiteMicro, color = SITE_MUTED)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .clickable { submit { api.deleteProvento(p.id) } },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Lucide.Trash2, contentDescription = "Excluir provento", tint = SITE_MUTED, modifier = Modifier.size(16.dp))
                                }
                            }
                            if (index < lista.lastIndex) DivisorListaInvestir()
                        }
                    }
                }
            }
        }

        if (operacoes > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, SITE_DESTRUCTIVE, RoundedCornerShape(12.dp))
                    .clickable { confirmarExclusao = true },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(Lucide.Trash2, contentDescription = null, tint = SITE_DESTRUCTIVE, modifier = Modifier.size(16.dp))
                Text("  Excluir $ticker da carteira", style = SiteBodyStrong, color = SITE_DESTRUCTIVE)
            }
        }
    }

    if (confirmarExclusao) {
        SiteSheet(
            titulo = "Excluir $ticker?",
            descricao = "$operacoes operação${if (operacoes != 1) "ões" else ""} de compra e venda",
            onDismiss = { confirmarExclusao = false },
        ) {
            Text(
                "Isso apaga todas as operações de $ticker da carteira. Os saldos e o patrimônio são recalculados. Não dá para desfazer.",
                style = SiteBody,
                color = SITE_MUTED,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .background(SITE_DESTRUCTIVE, RoundedCornerShape(12.dp))
                        .clickable {
                            confirmarExclusao = false
                            scope.launch {
                                try {
                                    withContext(Dispatchers.IO) { api.deleteStockPosition(ticker) }
                                    onExcluida()
                                } catch (e: Exception) {
                                    error = e.message ?: "Não foi possível excluir. Tente de novo."
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Excluir", style = SiteBodyStrong, color = Color.White)
                }
                OutlinedButton(onClick = { confirmarExclusao = false }, modifier = Modifier.weight(1f)) { Text("Cancelar") }
            }
        }
    }

    if (novo) {
        NovoProventoDialog(
            ticker = ticker,
            onSave = { valor, dia, tipoProvento ->
                novo = false
                submit { api.addProvento(ticker, valor, dia, tipoProvento) }
            },
            onDismiss = { novo = false },
        )
    }
}

@Composable
private fun LinhaDadoFicha(rotulo: String, valor: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(rotulo, style = SiteMicro, color = SITE_MUTED, modifier = Modifier.weight(1f))
        Text(valor, style = SiteBodyStrong)
    }
}

@Composable
private fun NovoProventoDialog(ticker: String, onSave: (Double, Int, String) -> Unit, onDismiss: () -> Unit) {
    var valor by remember { mutableStateOf("") }
    var dia by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf("Dividendo") }
    val valorNum = parseMoeda(valor)
    val diaNum = dia.trim().toIntOrNull()
    val valido = valorNum != null && valorNum > 0 && diaNum != null && diaNum in 1..31

    PaginaInvestir(
        titulo = "Registrar provento",
        descricao = "Lance o valor por cota que $ticker paga.",
        onDismiss = onDismiss,
    ) {
        ResumoTituloAplicacao(
            nome = ticker,
            taxa = tipo,
            detalhe = "Provento registrado na sua carteira",
            destaqueVerde = false,
        )

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
        }

        RodapeFolha(
            textoSalvar = "Registrar provento",
            habilitado = valido,
            onSalvar = { onSave(valorNum ?: 0.0, diaNum ?: 1, tipo) },
            onCancelar = onDismiss,
        )
    }
}

private fun numeroCurto(v: Double): String = String.format(java.util.Locale("pt", "BR"), "%.2f", v).trimEnd('0').trimEnd(',')
