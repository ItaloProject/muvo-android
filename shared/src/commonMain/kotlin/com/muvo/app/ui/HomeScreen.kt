package com.muvo.app.ui

import com.muvo.app.data.proventos

import com.muvo.app.formato.formatarDecimal

import com.muvo.app.recursos.muvo_bot

import com.muvo.app.recursos.Res

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.painterResource
import com.muvo.app.data.DollarQuote
import com.muvo.app.data.marketDollar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muvo.app.data.Installment
import com.muvo.app.data.InvestmentAccount
import com.muvo.app.data.Investment
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.PassiveIncome
import com.muvo.app.data.PatrimonyView
import com.muvo.app.data.PlanGroup
import com.muvo.app.data.PlanItem
import com.muvo.app.data.accountBalance
import com.muvo.app.data.detectAssetType
import com.muvo.app.data.installments
import com.muvo.app.data.investmentAccounts
import com.muvo.app.data.investments
import com.muvo.app.data.marketCdi
import com.muvo.app.data.marketPrices
import com.muvo.app.data.netQuantity
import com.muvo.app.data.patrimony
import com.muvo.app.data.planGroups
import com.muvo.app.data.stockTrades
import com.muvo.app.ui.icons.Lucide
import com.muvo.app.plataforma.DispatcherIO
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import com.muvo.app.tempo.YearMonth

// Cores de categoria do site (src/lib/investment-colors.ts) e dos gráficos da Início.
private val COR_TURBO = Color(0xFFF5C425)
private val COR_TEAL = Color(0xFF14B8A6)
private val COR_SKY = Color(0xFF38BDF8)
private val COR_EMERALD = Color(0xFF10B981)
private val COR_CYAN = Color(0xFF06B6D4)
private val COR_ORANGE = Color(0xFFF97316)
private val COR_SLATE = Color(0xFF94A3B8)
private val SITE_EMERALD_500 = Color(0xFF10B981)

/** Plano do mês: salário, itens e as contas do site (gasto real, uso da renda e sobra). */
private data class PlanoDoMes(val salary: Double, val items: List<PlanItem>) {
    val totalActual: Double get() = items.sumOf { it.actual }
    val totalPlanned: Double get() = items.sumOf { it.planned }
    val fixo: Double get() = items.filter { it.type == "fixo" }.sumOf { it.actual }
    val variavel: Double get() = items.filter { it.type != "fixo" }.sumOf { it.actual }
    val sobra: Double get() = salary - totalActual
    val usedFraction: Double get() = if (salary > 0) totalActual / salary else 0.0
}

/** Tudo o que a Início mostra, carregado em uma vez. */
private data class DadosInicio(
    val plano: PlanoDoMes?,
    val grupos: List<PlanGroup>,
    val patrimonio: PatrimonyView?,
    val contas: List<InvestmentAccount>,
    val investimentos: List<Investment>,
    val rendaFixa: Double,
    val acoes: Double,
    val fiis: Double,
    val parcelas: List<Installment>,
)

/** Tela inicial, com o mesmo layout e CSS do site (src/app/page.tsx). */
@Composable
fun HomeScreen(api: MuvoApi, name: String) {
    val month = remember { YearMonth.now().toString() }
    val monthStart = "$month-01"
    val monthEnd = YearMonth.parse(month).atEndOfMonth().toString()

    val dados by produceState<DadosInicio?>(initialValue = null) {
        value = withContext(DispatcherIO) {
            // Todas as leituras independentes saem juntas; as cotações começam assim que as operações chegam.
            val planoJob = async { runCatching { PlanoDoMes(api.planSalary(month), api.planItems(month)) }.getOrNull() }
            val gruposJob = async { runCatching { api.planGroups() }.getOrDefault(emptyList()) }
            val parcelasJob = async { runCatching { api.installments() }.getOrDefault(emptyList()) }
            val proventosJob = async { runCatching { api.proventos() }.getOrDefault(emptyList()) }
            val contasJob = async { runCatching { api.investmentAccounts() } }
            val investimentosJob = async { runCatching { api.investments() } }
            val cdiJob = async { runCatching { api.marketCdi() } }
            val tradesJob = async { runCatching { api.stockTrades() } }
            val precosJob = async {
                runCatching {
                    val held = netQuantity(tradesJob.await().getOrThrow()).filterValues { it > 0.0001 }.keys.toList()
                    api.marketPrices(held)
                }
            }
            val plano = planoJob.await()
            val grupos = gruposJob.await()
            val parcelas = parcelasJob.await()
            val proventos = proventosJob.await()
            runCatching {
                val contas = contasJob.await().getOrThrow()
                val investimentos = investimentosJob.await().getOrThrow()
                val trades = tradesJob.await().getOrThrow()
                val cdi = cdiJob.await().getOrThrow()
                val precos = precosJob.await().getOrThrow()
                val patrimonio = patrimony(contas, investimentos, trades, precos, cdi, monthStart, monthEnd, proventos)
                val rendaFixa = contas.sumOf { if (it.isTurbo) it.currentBalance else accountBalance(investimentos, it.id) }
                val fiis = netQuantity(trades).filterValues { it > 0.0001 }.entries
                    .filter { detectAssetType(it.key) == "FII" }
                    .sumOf { (ticker, qty) -> qty * (precos[ticker]?.price ?: 0.0) }
                DadosInicio(
                    plano = plano,
                    grupos = grupos,
                    patrimonio = patrimonio,
                    contas = contas,
                    investimentos = investimentos,
                    rendaFixa = rendaFixa,
                    acoes = patrimonio.totalInvested - rendaFixa - fiis,
                    fiis = fiis,
                    parcelas = parcelas,
                )
            }.getOrElse {
                DadosInicio(plano, grupos, null, emptyList(), emptyList(), 0.0, 0.0, 0.0, parcelas)
            }
        }
    }

    // Igual ao site (src/app/page.tsx): enquanto carrega, só o rato correndo.
    val d = dados ?: run {
        SplashLoading()
        return
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .siteBackground()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 20.dp, end = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Dashboard", style = SiteHeading)
                Text("Visão geral das suas finanças", style = SiteBody, color = SITE_MUTED)
            }
            DicaButton()
        }

        DollarCard(api)
        KpiStack(d)
        RendaPassivaCard(d.patrimonio)
        Distribuicao(d)
        PlanejamentoPorGrupo(d)
        ParcelamentosAtivos(d.parcelas)
        ContasDeInvestimento(d)
    }
}


/** Botão "Dica" no canto do cabeçalho: abre a dica financeira do dia. */
@Composable
private fun DicaButton() {
    var aberta by remember { mutableStateOf(false) }
    val borda = RoundedCornerShape(8.dp)
    Row(
        modifier = Modifier
            .clip(borda)
            .border(1.dp, SITE_CARD_BORDER, borda)
            .clickable { aberta = true }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(Lucide.Lightbulb, contentDescription = null, tint = Color(0xFFC2A878), modifier = Modifier.size(16.dp))
        Text("Dica", style = SiteBody, fontWeight = FontWeight.Medium)
    }
    if (aberta) {
        val dica = remember { tipOfTheDay() }
        DicaDialog(dica = dica, onDismiss = { aberta = false })
    }
}

/** Dólar em reais com seta de alta/baixa do dia; o rato fica na borda superior direita. */
@Composable
private fun DollarCard(api: MuvoApi) {
    val cotacao by produceState<DollarQuote?>(initialValue = null) {
        value = withContext(DispatcherIO) { api.marketDollar() }
    }
    val c = cotacao
    Box(modifier = Modifier.fillMaxWidth()) {
        SiteCard(modifier = Modifier.fillMaxWidth(), padding = 24.dp) {
            Row(modifier = Modifier.padding(end = 40.dp)) { CardLabel("Dólar hoje", Lucide.DollarSign) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (c == null) "—" else moeda(c.bid),
                    style = SiteValue,
                    color = if (c == null) SITE_MUTED.copy(alpha = 0.3f) else MaterialTheme.colorScheme.onSurface,
                )
                if (c != null && c.change != 0.0) {
                    Icon(
                        if (c.change > 0) Lucide.ArrowUp else Lucide.ArrowDown,
                        contentDescription = if (c.change > 0) "Subiu no dia" else "Caiu no dia",
                        tint = if (c.change > 0) SITE_EMERALD_500 else SITE_DESTRUCTIVE,
                        modifier = Modifier.padding(start = 8.dp).size(24.dp),
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 8.dp, y = (-16).dp)
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
        ) {
            Image(
                painter = painterResource(Res.drawable.muvo_bot),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Cabeçalho do cartão do site: título à esquerda e ícone de 16dp à direita. */
@Composable
private fun CardLabel(titulo: String, icone: ImageVector, cor: Color = SITE_MUTED) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        AutoFitText(titulo, SiteTitle, Modifier.weight(1f), SITE_MUTED)
        Icon(icone, contentDescription = null, tint = cor, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun KpiStack(d: DadosInicio) {
    val plano = d.plano
    val salario = plano?.salary ?: 0.0
    val gasto = plano?.totalActual ?: 0.0
    val sobra = salario - gasto
    val excedeu = salario > 0 && gasto > salario
    val pct = if (salario > 0) (gasto / salario * 100).coerceAtMost(100.0) else 0.0
    val totalContas = d.contas.size

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SiteCard(modifier = Modifier.fillMaxWidth(), padding = 24.dp) {
            CardLabel("Planejamento do mês", Lucide.CalendarRange)
            if (salario > 0) {
                Text(
                    moeda(gasto),
                    style = SiteValue,
                    color = if (excedeu) SITE_DESTRUCTIVE else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 8.dp),
                )
                LinearProgressIndicator(
                    progress = { (pct / 100).toFloat() },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(8.dp),
                    color = if (excedeu) SITE_DESTRUCTIVE else MaterialTheme.colorScheme.onSurface,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
                Text("${pct.toInt()}% de ${moeda(salario)}", style = SiteSub, color = SITE_MUTED, modifier = Modifier.padding(top = 4.dp))
                if (excedeu) {
                    Text("Excedeu ${moeda(gasto - salario)}", style = SiteSub, color = SITE_DESTRUCTIVE, modifier = Modifier.padding(top = 2.dp))
                } else {
                    Text("Sobra ${moeda(sobra)}", style = SiteSub, color = SITE_GREEN, modifier = Modifier.padding(top = 2.dp))
                }
            } else {
                Text("—", style = SiteValue, color = SITE_MUTED.copy(alpha = 0.3f), modifier = Modifier.padding(top = 8.dp))
                Text("Salário não informado", style = SiteSub, color = SITE_MUTED, modifier = Modifier.padding(top = 4.dp))
            }
        }

        SiteCard(modifier = Modifier.fillMaxWidth(), padding = 24.dp) {
            CardLabel("Total investido", Lucide.TrendingUp)
            Text(
                moeda(d.patrimonio?.totalInvested ?: 0.0),
                style = SiteValue,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                "$totalContas ${if (totalContas == 1) "conta" else "contas"}",
                style = SiteSub,
                color = SITE_MUTED,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        SiteCard(modifier = Modifier.fillMaxWidth(), padding = 24.dp) {
            CardLabel("Renda passiva", Lucide.Wallet, SITE_GREEN)
            Text(moeda(d.patrimonio?.passive?.total ?: 0.0), style = SiteValue, color = SITE_GREEN, modifier = Modifier.padding(top = 8.dp))
            Text("estimativa mensal", style = SiteSub, color = SITE_MUTED, modifier = Modifier.padding(top = 4.dp))
        }

        SiteCard(modifier = Modifier.fillMaxWidth(), padding = 24.dp) {
            CardLabel("Aportes no mês", Lucide.ArrowUpRight, SITE_GREEN)
            Text(
                moeda(d.patrimonio?.monthDeposits ?: 0.0),
                style = SiteValue,
                color = SITE_GREEN,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                "em ${YearMonth.now().nomeMes()}",
                style = SiteSub,
                color = SITE_MUTED,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** Cor da fonte de renda, com a mesma regra de src/app/page.tsx (categoria, depois o detalhe). */
private fun corDaFonte(label: String, detalhe: String): Color = when (label) {
    "TURBO", "Renda Fixa", "RENDA FIXA" -> if (label == "TURBO") COR_TURBO else COR_SKY
    "FII", "FIIs" -> COR_TEAL
    "AÇÃO", "Dividendos de ações" -> COR_EMERALD
    "ETF" -> COR_ORANGE
    "BDR" -> COR_SLATE
    else -> when {
        detalhe.contains("TURBO") || detalhe.contains("CDI") -> COR_TURBO
        detalhe.contains("0,85%") -> COR_CYAN
        detalhe.contains("0,4%") -> COR_EMERALD
        else -> COR_SKY
    }
}

/** Texto de uma linha só: reduz a fonte até caber na largura disponível, sem quebrar. */
@Composable
private fun AutoFitText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    minSizeSp: Float = 10f,
) {
    var size by remember(text, style) { mutableStateOf(style.fontSize.value) }
    var pronto by remember(text, style) { mutableStateOf(false) }
    Text(
        text,
        style = style.copy(fontSize = size.sp, lineHeight = TextUnit.Unspecified),
        color = color,
        maxLines = 1,
        softWrap = false,
        onTextLayout = { r ->
            if (r.hasVisualOverflow && size > minSizeSp) size = (size - 0.5f).coerceAtLeast(minSizeSp) else pronto = true
        },
        modifier = modifier.drawWithContent { if (pronto) drawContent() },
    )
}

@Composable
private fun RendaPassivaCard(patrimonio: PatrimonyView?) {
    val fontes = patrimonio?.passive?.sources ?: emptyList()
    val total = patrimonio?.passive?.total ?: 0.0

    SiteCard(modifier = Modifier.fillMaxWidth(), padding = 24.dp) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Lucide.Wallet, contentDescription = null, tint = SITE_EMERALD_500, modifier = Modifier.size(20.dp))
                AutoFitText("Renda passiva mensal", SiteCardTitle, Modifier.weight(1f))
            }
            AutoFitText("Estimativa atual das suas fontes de renda", SiteTitle, Modifier.fillMaxWidth(), SITE_MUTED)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(moeda(total), style = SiteValue, color = SITE_EMERALD_500, maxLines = 1, softWrap = false)
                Text("por mês", style = SiteSub, color = SITE_MUTED, modifier = Modifier.padding(bottom = 5.dp))
            }
        }

        if (fontes.isEmpty()) {
            Text(
                "Nenhuma fonte de renda cadastrada. Configure TURBO, renda fixa ou ações em Investimentos.",
                style = SiteBody,
                color = SITE_MUTED,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
            )
        } else {
            Column(modifier = Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                fontes.forEach { fonte ->
                    val cor = corDaFonte(fonte.label, fonte.detail)
                    val pct = if (total > 0) (fonte.value / total).coerceIn(0.0, 1.0) else 0.0
                    SiteCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.size(8.dp).background(cor, androidx.compose.foundation.shape.CircleShape))
                            Text(
                                fonte.label.uppercase(),
                                style = SiteLabel.copy(letterSpacing = 0.6.sp),
                                color = SITE_MUTED,
                                maxLines = 1,
                            )
                        }
                        Text("+${moeda(fonte.value)}", style = SiteStat, modifier = Modifier.padding(top = 4.dp))
                        Text(fonte.detail, style = SiteSub, color = SITE_MUTED, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
                        LinearProgressIndicator(
                            progress = { pct.toFloat() },
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(6.dp),
                            color = cor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Mesma base da página Metas", style = SiteSub, color = SITE_MUTED)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Ver metas", style = SiteBodyStrong, color = MaterialTheme.colorScheme.onSurface)
                Icon(Lucide.ChevronRight, contentDescription = null, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun Distribuicao(d: DadosInicio) {
    val patrimonio = d.patrimonio
    val total = patrimonio?.totalInvested ?: 0.0
    val fatias = listOf(
        Triple("Renda Fixa", d.rendaFixa, COR_SKY),
        Triple("Ações", d.acoes, COR_EMERALD),
        Triple("FIIs", d.fiis, COR_TEAL),
    ).filter { it.second > 0 }

    SiteCard(modifier = Modifier.fillMaxWidth(), padding = 24.dp) {
        Text("Distribuição da Carteira", style = SiteCardTitle)
        Text("Renda Fixa · Ações · FIIs", style = SiteTitle, color = SITE_MUTED, modifier = Modifier.padding(top = 4.dp))

        if (total <= 0) {
            Text(
                "Nenhum investimento cadastrado",
                style = SiteBody,
                color = SITE_MUTED,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
            )
        } else {
            Box(modifier = Modifier.padding(top = 16.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Donut(fatias, total)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("TOTAL", style = SiteTiny, color = SITE_MUTED, letterSpacing = 1.sp)
                    Text(moeda(total), style = SiteNumberMd, modifier = Modifier.padding(horizontal = 16.dp), textAlign = TextAlign.Center)
                }
            }
            Column(modifier = Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                fatias.forEach { (nome, valor, cor) ->
                    val pct = valor / total * 100
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.size(10.dp).background(cor, androidx.compose.foundation.shape.CircleShape))
                            Text(nome, style = SiteBody, modifier = Modifier.weight(1f), maxLines = 1)
                            Text(moeda(valor), style = SiteBodyStrong)
                            Text("${formatarDecimal(pct, 1)}%", style = SiteSub, color = SITE_MUTED, modifier = Modifier.width(44.dp), textAlign = TextAlign.End)
                        }
                        LinearProgressIndicator(
                            progress = { (pct / 100).toFloat() },
                            modifier = Modifier.fillMaxWidth().padding(start = 18.dp, top = 6.dp).height(6.dp),
                            color = cor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** Rosca do site: raio interno de 62%, externo de 95% e 3° entre as fatias. */
@Composable
private fun Donut(fatias: List<Triple<String, Double, Color>>, total: Double) {
    Canvas(modifier = Modifier.size(220.dp)) {
        val raioExterno = size.minDimension / 2 * 0.95f
        val raioInterno = size.minDimension / 2 * 0.62f
        val espessura = raioExterno - raioInterno
        val raioMeio = (raioExterno + raioInterno) / 2
        val centro = Offset(size.width / 2, size.height / 2)
        var inicio = -90f
        fatias.forEach { (_, valor, cor) ->
            val varredura = (valor / total * 360f).toFloat() - 3f
            drawArc(
                color = cor,
                startAngle = inicio + 1.5f,
                sweepAngle = varredura.coerceAtLeast(0f),
                useCenter = false,
                topLeft = Offset(centro.x - raioMeio, centro.y - raioMeio),
                size = Size(raioMeio * 2, raioMeio * 2),
                style = Stroke(width = espessura),
            )
            inicio += varredura + 3f
        }
    }
}

@Composable
private fun PlanejamentoPorGrupo(d: DadosInicio) {
    val plano = d.plano
    val itens = plano?.items ?: emptyList()
    val linhas = d.grupos.map { g ->
        val doGrupo = itens.filter { it.groupId == g.id }
        Triple(g, doGrupo.sumOf { it.planned }, doGrupo.sumOf { it.actual })
    }.filter { it.second > 0 || it.third > 0 }

    val totalGasto = plano?.totalActual ?: 0.0
    val totalPlanejado = plano?.totalPlanned ?: 0.0
    val excedeu = totalPlanejado > 0 && totalGasto > totalPlanejado
    val mesLabel = YearMonth.now().nomeMes()
        .replaceFirstChar { it.titlecase() } + " " + YearMonth.now().year

    SiteCard(modifier = Modifier.fillMaxWidth(), padding = 24.dp) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Planejamento do mês", style = SiteCardTitle)
                Text(mesLabel, style = SiteTitle, color = SITE_MUTED)
            }
            if (totalPlanejado > 0) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(moeda(totalGasto), style = SiteStat, color = if (excedeu) SITE_DESTRUCTIVE else MaterialTheme.colorScheme.onSurface)
                    Text("de ${moeda(totalPlanejado)}", style = SiteSub, color = SITE_MUTED)
                }
            }
        }

        if (linhas.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Nenhum item cadastrado este mês", style = SiteBody, color = SITE_MUTED)
                Text("Ir para Planejamento →", style = SiteSub, color = MaterialTheme.colorScheme.onSurface)
            }
        } else {
            Column(modifier = Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                linhas.forEach { (grupo, planejado, gasto) ->
                    val cor = corGrupo(grupo.color)
                    val estourou = planejado > 0 && gasto > planejado
                    val pct = if (planejado > 0) (gasto / planejado).coerceIn(0.0, 1.0) else 0.0
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.size(8.dp).background(cor, androidx.compose.foundation.shape.CircleShape))
                            Text(grupo.name, style = SiteBody, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 1)
                            Text(
                                moeda(gasto),
                                style = SiteBodyStrong,
                                color = if (estourou) SITE_DESTRUCTIVE else MaterialTheme.colorScheme.onSurface,
                            )
                            if (planejado > 0) {
                                Text("de ${moeda(planejado)}", style = SiteSub, color = SITE_MUTED, modifier = Modifier.width(96.dp), textAlign = TextAlign.End)
                            }
                        }
                        if (planejado > 0) {
                            LinearProgressIndicator(
                                progress = { pct.toFloat() },
                                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 6.dp).height(6.dp),
                                color = if (estourou) SITE_DESTRUCTIVE else cor,
                                trackColor = cor.copy(alpha = 0.25f),
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    Text("Ver detalhes", style = SiteSub, color = MaterialTheme.colorScheme.onSurface)
                    Icon(Lucide.ChevronRight, contentDescription = null, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

private fun corGrupo(hex: String): Color =
    runCatching { corDeHex(hex) }.getOrDefault(Color(0xFF8B5CF6))

@Composable
private fun ParcelamentosAtivos(parcelas: List<Installment>) {
    val ativas = parcelas.filter { it.paidInstallments < it.installments }
    if (ativas.isEmpty()) return
    val proximaTotal = ativas.sumOf { it.totalAmount / it.installments }

    SiteCard(modifier = Modifier.fillMaxWidth(), padding = 24.dp) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Lucide.Layers, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(16.dp))
                AutoFitText("Parcelamentos ativos", SiteCardTitle, Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Ver todos", style = SiteSub, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, softWrap = false)
                    Icon(Lucide.ChevronRight, contentDescription = null, modifier = Modifier.size(14.dp))
                }
            }
            AutoFitText(
                "${ativas.size} ${if (ativas.size == 1) "plano" else "planos"} · próxima parcela total: ${moeda(proximaTotal)}",
                SiteTitle,
                Modifier.fillMaxWidth(),
                SITE_MUTED,
            )
        }
        Column(modifier = Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ativas.take(4).forEach { p ->
                val pct = (p.paidInstallments.toDouble() / p.installments).coerceIn(0.0, 1.0)
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(p.description, style = SiteBody, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 1)
                        Text("${moeda(p.totalAmount / p.installments)}/mês", style = SiteBodyStrong)
                        Text("${p.paidInstallments}/${p.installments}x", style = SiteSub, color = SITE_MUTED, modifier = Modifier.width(48.dp), textAlign = TextAlign.End)
                    }
                    LinearProgressIndicator(
                        progress = { pct.toFloat() },
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(6.dp),
                        color = MaterialTheme.colorScheme.onSurface,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }
            }
            if (ativas.size > 4) {
                Text(
                    "+${ativas.size - 4} mais em parcelamentos",
                    style = SiteSub,
                    color = SITE_MUTED,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }
        }
    }
}


@Composable
private fun ContasDeInvestimento(d: DadosInicio) {
    if (d.contas.isEmpty()) return
    val saldos = d.contas.map { a -> a.name to (if (a.isTurbo) a.currentBalance else accountBalance(d.investimentos, a.id)) }
    val maximo = (saldos.maxOfOrNull { it.second } ?: 0.0).coerceAtLeast(1.0)
    val cores = d.contas.map { if (it.isTurbo) COR_TURBO else COR_SKY }
    val medidor = rememberTextMeasurer()
    val estiloEixo = TextStyle(color = Color(0xFF999999), fontSize = 10.sp)

    SiteCard(modifier = Modifier.fillMaxWidth(), padding = 24.dp) {
        Text("Contas de investimento", style = SiteCardTitle)
        Text("Saldo atual por conta", style = SiteTitle, color = SITE_MUTED, modifier = Modifier.padding(top = 4.dp))
        Canvas(modifier = Modifier.fillMaxWidth().padding(top = 16.dp).height(220.dp)) {
            val eixo = 44.dp.toPx()
            val base = size.height - 56.dp.toPx()
            val topo = 8.dp.toPx()
            val altura = base - topo
            val largura = size.width - eixo
            val tracejado = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
            val escala = listOf(0.0, 0.25, 0.5, 0.75, 1.0)
            escala.forEach { frac ->
                val y = base - (altura * frac).toFloat()
                drawLine(
                    color = Color(0x28FFFFFF),
                    start = Offset(eixo, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f,
                    pathEffect = tracejado,
                )
                val rotulo = "R$${(maximo * frac / 1000).let { formatarDecimal(it, 0) }}k"
                val medido = medidor.measure(rotulo, estiloEixo)
                // A linha de base do texto fica 4dp abaixo da grade, como antes.
                drawText(medido, topLeft = Offset(0f, y + 4.dp.toPx() - medido.firstBaseline))
            }
            val n = saldos.size
            val passo = largura / n
            val larguraBarra = passo * 0.6f
            saldos.forEachIndexed { i, (nome, saldo) ->
                val x = eixo + passo * i + (passo - larguraBarra) / 2
                val h = (saldo / maximo * altura).toFloat().coerceAtLeast(0f)
                drawRoundRect(
                    color = cores[i],
                    topLeft = Offset(x, base - h),
                    size = Size(larguraBarra, h),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )
                // Nome da conta inclinado em -25°, com o fim do texto alinhado ao centro da barra.
                val pivo = Offset(x + larguraBarra / 2, base + 12.dp.toPx())
                val medido = medidor.measure(nome, estiloEixo)
                rotate(-25f, pivo) {
                    drawText(medido, topLeft = Offset(pivo.x - medido.size.width, pivo.y - medido.firstBaseline))
                }
            }
        }
    }
}

