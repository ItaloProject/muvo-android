package com.muvo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.muvo.app.data.BDR_CATALOG
import com.muvo.app.data.CatalogEntry
import com.muvo.app.data.ETF_CATALOG
import com.muvo.app.data.FII_CATALOG
import com.muvo.app.data.InvestmentAccount
import com.muvo.app.data.RENDA_FIXA_CDB_LCI_LCA
import com.muvo.app.data.RENDA_FIXA_REFERENCIA
import com.muvo.app.data.STOCK_CATALOG
import com.muvo.app.data.detectAssetType
import com.muvo.app.data.taxaTitulo
import com.muvo.app.ui.icons.Lucide
import java.time.LocalDate

private val TICKER = Regex("""[A-Z0-9]{4,7}""")

/** Rodapé das folhas: botão principal à esquerda e cancelar, como no Live. */
@Composable
fun RodapeFolha(textoSalvar: String, habilitado: Boolean, onSalvar: () -> Unit, onCancelar: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onSalvar, enabled = habilitado, modifier = Modifier.weight(1f)) { Text(textoSalvar) }
        OutlinedButton(onClick = onCancelar, modifier = Modifier.weight(1f)) { Text("Cancelar") }
    }
}

private val FORMATO_DATA_BR = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")

/** Aplicar, resgatar ou lançar rendimento numa conta. */
@Composable
fun InvestmentDialog(
    accounts: List<InvestmentAccount>,
    contaInicial: String? = null,
    tipoInicial: String = "deposito",
    onSave: (accountId: String, type: String, amount: Double, description: String, date: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var accountId by remember { mutableStateOf(contaInicial ?: accounts.firstOrNull()?.id ?: "") }
    var type by remember { mutableStateOf(tipoInicial) }
    var amount by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().format(FORMATO_DATA_BR)) }
    val value = parseMoeda(amount)
    val dataIso = dataIsoDeBr(date)
    val valid = accountId.isNotBlank() && value != null && value > 0 && dataIso != null
    val conta = accounts.firstOrNull { it.id == accountId }
    val tituloFolha = when (type) {
        "retirada" -> "Registrar resgate"
        "rendimento" -> "Registrar rendimento"
        else -> "Registrar aplicação"
    }

    PaginaInvestir(
        titulo = tituloFolha,
        descricao = "Registre o movimento que você já fez na conta.",
        onDismiss = onDismiss,
    ) {
        if (conta != null) {
            ResumoTituloAplicacao(
                nome = conta.name,
                taxa = when (type) {
                    "retirada" -> "Resgate"
                    "rendimento" -> "Rendimento"
                    else -> "Aplicação"
                },
                detalhe = conta.institution.takeIf { it.isNotBlank() } ?: "Conta de investimento",
                destaqueVerde = false,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (contaInicial == null && accounts.size > 1) {
                SiteRotuloCampo("Conta")
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    accounts.forEach { a ->
                        FilterChip(selected = accountId == a.id, onClick = { accountId = a.id }, label = { Text(a.name, maxLines = 1) })
                    }
                }
            }
            SiteRotuloCampo("Tipo")
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = type == "deposito", onClick = { type = "deposito" }, label = { Text("Aplicar") })
                FilterChip(selected = type == "retirada", onClick = { type = "retirada" }, label = { Text("Resgatar") })
                FilterChip(selected = type == "rendimento", onClick = { type = "rendimento" }, label = { Text("Rendimento") })
            }
            SiteCampo(
                rotulo = "Valor",
                valor = amount,
                onValor = { amount = it },
                prefixo = "R$",
                placeholder = "0,00",
                tecladoNumerico = true,
                grande = true,
            )
            SiteCampo(rotulo = "Data", valor = date, onValor = { date = it.take(10) }, placeholder = "dd/mm/aaaa")
            SiteCampo(rotulo = "Descrição (opcional)", valor = description, onValor = { description = it.take(80) })
        }

        RodapeFolha(
            textoSalvar = tituloFolha,
            habilitado = valid,
            onSalvar = { onSave(accountId, type, value ?: 0.0, description.trim(), dataIso ?: LocalDate.now().toString()) },
            onCancelar = onDismiss,
        )
    }
}

/** Compra ou venda de ação, FII, ETF ou BDR. */
@Composable
fun TradeDialog(
    tickerInicial: String = "",
    precoAtual: Double? = null,
    onSave: (ticker: String, type: String, quantity: Double, price: Double, date: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var type by remember { mutableStateOf("compra") }
    var ticker by remember { mutableStateOf(tickerInicial) }
    var quantity by remember { mutableStateOf("") }
    // Com cota de referência, o campo guarda o total (quantidade × cota) e se atualiza sozinho.
    var price by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().format(FORMATO_DATA_BR)) }

    LaunchedEffect(quantity) {
        val q = parseMoeda(quantity)
        if (q != null && q > 0 && precoAtual != null) {
            price = valorMonetarioEditavel(q * precoAtual)
        }
    }

    val qty = parseMoeda(quantity)
    val preco = parseMoeda(price)
    val dataIso = dataIsoDeBr(date)
    val valid = TICKER.matches(ticker) && qty != null && qty > 0 && preco != null && preco > 0 && dataIso != null
    val entrada = remember(tickerInicial) { nomeDoTicker(tickerInicial) }
    val nomeAtivo = entrada?.name ?: ticker.ifBlank { "Ativo da bolsa" }
    val tipoAtivo = entrada?.let { detectAssetType(it.ticker) } ?: if (ticker.isNotBlank()) detectAssetType(ticker) else null

    PaginaInvestir(
        titulo = if (type == "venda") "Registrar venda" else "Registrar compra",
        descricao = "Lance a operação que você já fez na corretora.",
        onDismiss = onDismiss,
    ) {
        if (tickerInicial.isNotBlank()) {
            ResumoTituloAplicacao(
                nome = tickerInicial,
                taxa = precoAtual?.let { moeda(it) } ?: "Sem cotação",
                detalhe = listOfNotNull(nomeAtivo.takeIf { it != tickerInicial }, tipoAtivo, entrada?.group?.takeIf { it.isNotBlank() })
                    .distinct()
                    .joinToString(" · ")
                    .ifBlank { null },
                destaqueVerde = precoAtual != null,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SiteRotuloCampo("Operação")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = type == "compra", onClick = { type = "compra" }, label = { Text("Compra") })
                FilterChip(selected = type == "venda", onClick = { type = "venda" }, label = { Text("Venda") })
            }
            if (tickerInicial.isBlank()) {
                SiteCampo(
                    rotulo = "Código",
                    valor = ticker,
                    onValor = { ticker = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(7) },
                    placeholder = "Ex.: PETR4, HGLG11",
                )
            }
            SiteCampo(rotulo = "Quantidade", valor = quantity, onValor = { quantity = it }, tecladoNumerico = true, placeholder = "0")
            SiteCampo(
                rotulo = if (precoAtual != null) "Valor total" else "Preço por cota",
                valor = price,
                onValor = { price = it },
                prefixo = "R$",
                placeholder = "0,00",
                tecladoNumerico = true,
                grande = true,
            )
            SiteCampo(rotulo = "Data", valor = date, onValor = { date = it.take(10) }, placeholder = "dd/mm/aaaa")
            if (qty != null && qty > 0 && preco != null) {
                val forma = RoundedCornerShape(16.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SITE_CARD_BG, forma)
                        .border(1.dp, SITE_CARD_BORDER, forma)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (precoAtual != null) "Cota unitária" else "Total da operação", style = SiteMicro, color = SITE_MUTED)
                    Text(
                        if (precoAtual != null) moeda(preco / qty) else moeda(qty * preco),
                        style = SiteNumberMd,
                        color = SITE_GREEN_400,
                    )
                }
            }
        }

        RodapeFolha(
            textoSalvar = if (type == "venda") "Registrar venda" else "Registrar compra",
            habilitado = valid,
            onSalvar = {
                val q = qty ?: 0.0
                val unit = if (precoAtual != null && q > 0) (preco ?: 0.0) / q else preco ?: 0.0
                onSave(ticker, type, q, unit, dataIso ?: LocalDate.now().toString())
            },
            onCancelar = onDismiss,
        )
    }
}

private fun nomeDoTicker(ticker: String): CatalogEntry? {
    if (ticker.isBlank()) return null
    val upper = ticker.uppercase()
    return STOCK_CATALOG.firstOrNull { it.ticker == upper }
        ?: FII_CATALOG.firstOrNull { it.ticker == upper }
        ?: ETF_CATALOG.firstOrNull { it.ticker == upper }
        ?: BDR_CATALOG.firstOrNull { it.ticker == upper }
}

/** Hub do botão Investir: saldo, produtos e registro na carteira. */
@Composable
fun HubInvestir(
    saldoEmConta: Double,
    onAjustarSaldo: () -> Unit,
    onAplicar: () -> Unit,
    onNegociar: () -> Unit,
    onCatalogo: () -> Unit,
    onCatalogoTipo: (String) -> Unit = {},
    onRendaFixa: (String) -> Unit = {},
    onTesouro: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    PaginaInvestir(
        titulo = "Investir",
        descricao = "Escolha o produto ou registre o que você já aplicou.",
        onDismiss = onDismiss,
    ) {
        val formaSaldo = RoundedCornerShape(16.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SITE_CARD_BG, formaSaldo)
                .border(1.dp, SITE_CARD_BORDER, formaSaldo)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Saldo em conta", style = SiteMicro, color = SITE_MUTED)
                Text(moeda(saldoEmConta), style = SiteNumberLg)
            }
            Text(
                if (saldoEmConta > 0) "Ajustar" else "Informar",
                style = SiteMicro.copy(fontWeight = FontWeight.Bold),
                color = SITE_FOREGROUND,
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(CircleShape)
                    .border(1.dp, SITE_CARD_BORDER, CircleShape)
                    .clickable(onClick = onAjustarSaldo)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }

        SecaoDestinos("RENDA FIXA") {
            DestinoInvestir("Tesouro Direto", "Selic, prefixado, IPCA+", Lucide.Landmark, onTesouro)
            DestinoDivisor()
            DestinoInvestir("CDB", "Pós, prefixado ou IPCA", Lucide.Landmark) { onRendaFixa("CDB") }
            DestinoDivisor()
            DestinoInvestir("LCI · LCA", "Isentos de IR · FGC", Lucide.Landmark) { onRendaFixa("LCI · LCA") }
            DestinoDivisor()
            DestinoEmBreve("Fundos de investimento", "Gestão profissional")
        }

        SecaoDestinos("RENDA VARIÁVEL") {
            DestinoInvestir("Ações brasileiras", "Catálogo da B3", Lucide.TrendingUp) { onCatalogoTipo("acao") }
            DestinoDivisor()
            DestinoInvestir("Ações globais (BDRs)", "Empresas no exterior via B3", Lucide.Globe) { onCatalogoTipo("bdr") }
            DestinoDivisor()
            DestinoInvestir("Fundos de índice (ETFs)", "Acompanham um índice", Lucide.LineChart) { onCatalogoTipo("etf") }
            DestinoDivisor()
            DestinoInvestir("Fundos imobiliários", "Renda com FIIs", Lucide.Building2) { onCatalogoTipo("fii") }
            DestinoDivisor()
            DestinoEmBreve("Subscrições", "Novas ações de empresas listadas")
        }

        SecaoDestinos("SUA CARTEIRA") {
            DestinoInvestir(
                "Registrar compra ou venda",
                "Lance o que você já fez na corretora",
                Lucide.Layers,
                onNegociar,
            )
        }
    }
}

@Composable
private fun SecaoDestinos(titulo: String, conteudo: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(titulo, style = SiteLabel, color = SITE_MUTED)
        val forma = RoundedCornerShape(16.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SITE_CARD_BG, forma)
                .border(1.dp, SITE_CARD_BORDER, forma),
        ) {
            conteudo()
        }
    }
}

@Composable
private fun DestinoDivisor() {
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SITE_CARD_BORDER))
}

/**
 * Títulos de um grupo de renda fixa (CDB, ou LCI e LCA), com a taxa de referência.
 * Só informação: confira a taxa do dia no banco antes de aplicar.
 */
@Composable
fun RendaFixaSheet(grupo: String, onAplicar: (TituloAplicavel) -> Unit = {}, onDismiss: () -> Unit) {
    val titulos = RENDA_FIXA_CDB_LCI_LCA.filter { it.grupo == grupo }
    PaginaInvestir(
        titulo = grupo,
        descricao = "Referência de $RENDA_FIXA_REFERENCIA. Confira a taxa do dia no banco.",
        onDismiss = onDismiss,
    ) {
        GrupoListaInvestir("TÍTULOS") {
            titulos.forEachIndexed { index, t ->
                LinhaTituloInvestir(
                    nome = t.nome,
                    taxa = taxaTitulo(t.indice, t.valor),
                    detalhe = t.descricao,
                    icone = Lucide.Landmark,
                ) {
                    onAplicar(TituloAplicavel(t.nome, "", t.indice, t.valor, t.grupo == "LCI · LCA"))
                }
                if (index < titulos.lastIndex) DivisorListaInvestir()
            }
        }
    }
}

/** Destino ainda sem tela no app. */
@Composable
private fun DestinoEmBreve(titulo: String, subtitulo: String) {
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
            Icon(Lucide.Clock, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titulo, style = SiteBodyStrong, color = SITE_MUTED)
            Text(subtitulo, style = SiteMicro, color = SITE_MUTED)
        }
        Text(
            "Em breve",
            style = SiteMicro.copy(fontWeight = FontWeight.Bold),
            color = SITE_MUTED,
            modifier = Modifier
                .background(Color(0xFF1A1A1A), RoundedCornerShape(999.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

/** Linha de destino do hub: ícone, título curto e chevron. */
@Composable
private fun DestinoInvestir(titulo: String, subtitulo: String, icone: ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(40.dp).background(Color(0xFF1A1A1A), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icone, contentDescription = null, tint = SITE_FOREGROUND, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titulo, style = SiteBodyStrong)
            Text(subtitulo, style = SiteMicro, color = SITE_MUTED, maxLines = 1)
        }
        Icon(Lucide.ChevronRight, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(16.dp))
    }
}

/** Saldo em conta: mostra o saldo atual e lança a diferença (igual ao site). */
@Composable
fun CashDialog(inicial: Double, onSave: (Double) -> Unit, onDismiss: () -> Unit) {
    var texto by remember { mutableStateOf(valorMonetarioEditavel(inicial)) }
    val valor = parseMoeda(texto)
    SiteSheet(
        titulo = "Ajustar saldo em conta",
        descricao = "Informe quanto você tem hoje na conta. A diferença é registrada como um lançamento de ajuste.",
        onDismiss = onDismiss,
    ) {
        SiteCampo(
            rotulo = "Saldo em conta",
            valor = texto,
            onValor = { texto = it },
            prefixo = "R$",
            placeholder = "0,00",
            tecladoNumerico = true,
            grande = true,
        )
        RodapeFolha(
            textoSalvar = "Salvar",
            habilitado = valor != null && valor >= 0,
            onSalvar = { onSave(valor ?: 0.0) },
            onCancelar = onDismiss,
        )
    }
}

/** Atualiza o saldo de uma conta Turbo com o valor que o banco mostra. */
@Composable
fun TurboSaldoDialog(inicial: Double, onSave: (Double) -> Unit, onDismiss: () -> Unit) {
    var texto by remember { mutableStateOf(valorMonetarioEditavel(inicial)) }
    val valor = parseMoeda(texto)
    SiteSheet(
        titulo = "Atualizar Turbo",
        descricao = "Informe o saldo que o banco mostra hoje. O rendimento segue a partir dele.",
        onDismiss = onDismiss,
    ) {
        SiteCampo(
            rotulo = "Saldo no banco",
            valor = texto,
            onValor = { texto = it },
            prefixo = "R$",
            placeholder = "0,00",
            tecladoNumerico = true,
            grande = true,
        )
        RodapeFolha(
            textoSalvar = "Salvar",
            habilitado = valor != null && valor >= 0,
            onSalvar = { onSave(valor ?: 0.0) },
            onCancelar = onDismiss,
        )
    }
}

/** Dados de uma caixinha nova, na forma que o servidor espera. */
data class CaixinhaNova(
    val nome: String,
    val instituicao: String,
    val tipo: String,
    val cdiPercent: Double?,
    val teto: Double?,
    val indice: String?,
    val valor: Double,
    val vencimento: String?,
    val isento: Boolean,
)

private data class IndexadorOpcao(val id: String, val rotulo: String, val rotuloValor: String?, val placeholder: String)

private val INDEXADORES = listOf(
    IndexadorOpcao("cdi", "% do CDI", "Percentual do CDI", "100"),
    IndexadorOpcao("selic", "Selic +", "Spread ao ano (%)", "0,05"),
    IndexadorOpcao("ipca", "IPCA +", "Spread ao ano (%)", "6,5"),
    IndexadorOpcao("pre", "Prefixado", "Taxa ao ano (%)", "13,5"),
    IndexadorOpcao("poupanca", "Poupança", null, ""),
)

/** Cartão de escolha do tipo de caixinha: ícone e rótulo, borda clara quando selecionado (como no site). */
@Composable
private fun TipoCaixinhaCard(rotulo: String, icone: ImageVector, selecionado: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val forma = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .heightIn(min = 64.dp)
            .clip(forma)
            .background(if (selecionado) SITE_TRACK else Color.Transparent)
            .border(1.dp, if (selecionado) SITE_FOREGROUND else SITE_CARD_BORDER, forma)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        Icon(icone, contentDescription = null, tint = if (selecionado) SITE_FOREGROUND else SITE_MUTED, modifier = Modifier.size(16.dp))
        Text(rotulo, color = if (selecionado) SITE_FOREGROUND else SITE_MUTED, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
    }
}

/** Nova caixinha (folha do site): tipo, nome, instituição, e taxa (Turbo: % do CDI e teto; outras: indexador). */
@Composable
fun NovaCaixinhaDialog(tipoInicial: String, onSave: (CaixinhaNova) -> Unit, onDismiss: () -> Unit) {
    var tipo by remember { mutableStateOf(tipoInicial) }
    var nome by remember { mutableStateOf("") }
    var instituicao by remember { mutableStateOf("") }
    var cdiTexto by remember { mutableStateOf("") }
    var tetoTexto by remember { mutableStateOf("") }
    var indice by remember { mutableStateOf("cdi") }
    var valorTexto by remember { mutableStateOf("") }
    var vencimento by remember { mutableStateOf("") }
    var isento by remember { mutableStateOf(false) }

    val opcao = INDEXADORES.first { it.id == indice }
    val cdi = parseMoeda(cdiTexto)
    val teto = parseMoeda(tetoTexto)
    val valor = parseMoeda(valorTexto)
    val valido = nome.isNotBlank() && when {
        tipo == "turbo" -> cdiTexto.isBlank() || (cdi != null && cdi > 0 && cdi <= 300)
        indice == "poupanca" -> true
        else -> valor != null && valor > 0 && valor <= 300
    }

    SiteSheet(titulo = "Nova caixinha", descricao = "Crie uma conta de investimento para organizar seu dinheiro.", onDismiss = onDismiss) {
        SiteCampo(rotulo = "Nome", valor = nome, onValor = { nome = it.take(80) }, placeholder = "Ex: CDB Banco Inter")
        SiteRotuloCampo("Tipo de caixinha")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TipoCaixinhaCard("Turbo", Lucide.Zap, tipo == "turbo", Modifier.weight(1f)) { tipo = "turbo" }
            TipoCaixinhaCard("Emergência", Lucide.Shield, tipo == "emergencia", Modifier.weight(1f)) { tipo = "emergencia" }
            TipoCaixinhaCard("Investimentos", Lucide.Landmark, tipo == "investimentos", Modifier.weight(1f)) { tipo = "investimentos" }
        }
        SiteCampo(rotulo = "Instituição", valor = instituicao, onValor = { instituicao = it.take(60) }, placeholder = "Ex: Banco Inter")
        if (tipo == "turbo") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SiteCampo(rotulo = "% do CDI", valor = cdiTexto, onValor = { cdiTexto = it }, placeholder = "100", tecladoNumerico = true, modifier = Modifier.weight(1f))
                SiteCampo(rotulo = "Teto rendimento", valor = tetoTexto, onValor = { tetoTexto = it }, prefixo = "R$", placeholder = "0,00", tecladoNumerico = true, modifier = Modifier.weight(1f))
            }
        } else {
            SiteRotuloCampo("Indexador")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                INDEXADORES.forEach { i ->
                    FilterChip(selected = indice == i.id, onClick = { indice = i.id }, label = { Text(i.rotulo) })
                }
            }
            if (opcao.rotuloValor != null) {
                SiteCampo(rotulo = opcao.rotuloValor, valor = valorTexto, onValor = { valorTexto = it }, placeholder = opcao.placeholder, tecladoNumerico = true)
            }
            SiteCampo(rotulo = "Vencimento (AAAA-MM-DD, opcional)", valor = vencimento, onValor = { vencimento = it.take(10) })
            Row(modifier = Modifier.fillMaxWidth()) {
                FilterChip(selected = isento, onClick = { isento = !isento }, label = { Text("Isento de IR") })
            }
        }
        RodapeFolha(
            textoSalvar = "Criar caixinha",
            habilitado = valido,
            onSalvar = {
                onSave(
                    CaixinhaNova(
                        nome = nome.trim(),
                        instituicao = instituicao.trim().ifBlank { "—" },
                        tipo = tipo,
                        cdiPercent = if (tipo == "turbo" && cdi != null && cdi > 0) cdi else null,
                        teto = if (tipo == "turbo" && teto != null && teto > 0) teto else null,
                        indice = if (tipo == "turbo") null else indice,
                        valor = valor ?: 0.0,
                        vencimento = vencimento.takeIf { it.matches(Regex("""\d{4}-\d{2}-\d{2}""")) },
                        isento = indice == "poupanca" || isento,
                    ),
                )
            },
            onCancelar = onDismiss,
        )
    }
}

/** Nova conta de investimento. */
@Composable
fun AccountDialog(onSave: (name: String, institution: String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var institution by remember { mutableStateOf("") }

    SiteSheet(titulo = "Nova conta", onDismiss = onDismiss) {
        SiteCampo(rotulo = "Nome da conta", valor = name, onValor = { name = it.take(60) })
        SiteCampo(rotulo = "Instituição (opcional)", valor = institution, onValor = { institution = it.take(60) })
        RodapeFolha(
            textoSalvar = "Criar",
            habilitado = name.isNotBlank(),
            onSalvar = { onSave(name.trim(), institution.trim()) },
            onCancelar = onDismiss,
        )
    }
}
