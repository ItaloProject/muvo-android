package com.muvo.app.ui

import com.muvo.app.formato.arredondar

import com.muvo.app.plataforma.DispatcherIO

import com.muvo.app.formato.formatarDecimal

import com.muvo.app.ui.theme.DmSans
import com.muvo.app.ui.theme.FunnelDisplay
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import com.muvo.app.ui.icons.Lucide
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muvo.app.data.GoalAnalysis
import com.muvo.app.data.GoalProjection
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.SavedGoal
import com.muvo.app.data.conservativeGoal
import com.muvo.app.data.goalAnalysis
import com.muvo.app.data.investmentAccounts
import com.muvo.app.data.investments
import com.muvo.app.data.marketCdi
import com.muvo.app.data.marketPrices
import com.muvo.app.data.netQuantity
import com.muvo.app.data.patrimony
import com.muvo.app.data.PlanInsight
import com.muvo.app.data.ScorePonto
import com.muvo.app.data.saveScore
import com.muvo.app.data.scoreHistory
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import com.muvo.app.tempo.LocalDate
import com.muvo.app.plataforma.abrirPdf
import com.muvo.app.plataforma.mostrarAviso
import com.muvo.app.data.FonteRenda
import com.muvo.app.data.fontesDeRenda
import com.muvo.app.data.proventos
import com.muvo.app.data.rendimentosPorMes
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.layout.Spacer
import com.muvo.app.data.alocacaoRelevante
import com.muvo.app.data.PlanMove
import com.muvo.app.data.PlanoCarteira
import com.muvo.app.data.RendaHoje
import com.muvo.app.data.planInsights
import com.muvo.app.data.planMoves
import com.muvo.app.data.planScore
import com.muvo.app.data.projectGoal
import com.muvo.app.data.rendaHoje
import com.muvo.app.data.savedGoal
import com.muvo.app.data.saveGoal
import com.muvo.app.data.stockTrades
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


/** Aba Metas: a meta de renda, quanto falta e o cenário conservador. Mesma conta e mesmo CSS do site. */
@Composable
fun MetasScreen(
    api: MuvoApi,
    onIrInvestir: () -> Unit = {},
    /** Análise /bot/analysis e diagnóstico exigem Completo (ou teste). */
    botEnabled: Boolean = false,
) {
    val scope = rememberCoroutineScope()

    // Baixa o relatório (o mesmo PDF do site) e abre com um visualizador de PDF do aparelho.
    fun abrirRelatorio() {
        scope.launch {
            try {
                val pdf = withContext(DispatcherIO) { api.downloadBytes("/api/report/pdf") }
                abrirPdf(pdf, "relatorio-muvo.pdf")
            } catch (e: Exception) {
                mostrarAviso(e.message ?: "Não foi possível abrir o PDF.")
            }
        }
    }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var analysis by remember { mutableStateOf<GoalAnalysis?>(null) }
    var saved by remember { mutableStateOf<SavedGoal?>(null) }
    var showNominal by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var explaining by remember { mutableStateOf(false) }
    var reloadTick by remember { mutableIntStateOf(0) }
    var totalInvestido by remember { mutableStateOf<Double?>(null) }
    var renda by remember { mutableStateOf<RendaHoje?>(null) }
    var historico by remember { mutableStateOf<List<ScorePonto>>(emptyList()) }
    var fontes by remember { mutableStateOf<List<FonteRenda>>(emptyList()) }
    var rendimentosMes by remember { mutableStateOf<List<Pair<String, Double>>>(emptyList()) }

    LaunchedEffect(reloadTick, botEnabled) {
        loading = true
        try {
            // Análise do bot só no Completo; meta salva + totais (com proventos) sempre.
            val (data, total) = withContext(DispatcherIO) {
                val analysisJob = async {
                    if (botEnabled) runCatching { api.goalAnalysis() }.getOrNull() else null
                }
                val savedJob = async { api.savedGoal() }
                val totalJob = async {
                    // coroutineScope dentro do runCatching: uma falha aqui não derruba a análise da meta.
                    runCatching {
                        coroutineScope {
                            val contas = async { api.investmentAccounts() }
                            val invs = async { api.investments() }
                            val cdiJob = async { api.marketCdi() }
                            val provJob = async { runCatching { api.proventos() }.getOrDefault(emptyList()) }
                            val trades = api.stockTrades()
                            val held = netQuantity(trades).filterValues { it > 0.0001 }.keys.toList()
                            val precos = api.marketPrices(held)
                            val listaContas = contas.await()
                            val listaInvs = invs.await()
                            val cdi = cdiJob.await()
                            val provs = provJob.await()
                            Totais(
                                investido = patrimony(
                                    listaContas, listaInvs, trades,
                                    precos, cdi, "0000-00-00", "9999-99-99", provs,
                                ).totalInvested,
                                renda = rendaHoje(listaContas, listaInvs, trades, precos, cdi, provs),
                                fontes = fontesDeRenda(listaContas, listaInvs, trades, precos, cdi, provs),
                                rendimentos = rendimentosPorMes(listaInvs),
                            )
                        }
                    }.getOrNull()
                }
                (analysisJob.await() to savedJob.await()) to totalJob.await()
            }
            analysis = data.first
            saved = data.second
            totalInvestido = total?.investido
            renda = total?.renda
            fontes = total?.fontes ?: emptyList()
            rendimentosMes = total?.rendimentos ?: emptyList()
            // Histórico do score: grava a nota de hoje e lê a série (como a tela Investir do site).
            historico = if (botEnabled && data.first != null) {
                withContext(DispatcherIO) {
                    data.first?.plano?.let { p -> runCatching { api.saveScore(LocalDate.now().toString(), planScore(p)) } }
                    runCatching { api.scoreHistory() }.getOrDefault(emptyList())
                }
            } else {
                emptyList()
            }
            error = null
        } catch (e: Exception) {
            error = e.message ?: "Não foi possível carregar as metas agora."
        } finally {
            loading = false
        }
    }

    val incomeGoal = saved?.takeIf { it.target > 0 }?.target ?: analysis?.metaRenda ?: 0.0
    val aporteAtual = saved?.monthlyContribution?.takeIf { it > 0 } ?: analysis?.aporte ?: 0.0
    val deadline = saved?.deadlineYear
    val a = analysis

    // A projeção do servidor vale quando a meta é a mesma; senão, recalcula com os mesmos números.
    val goal: GoalProjection? = if (a == null || incomeGoal <= 0) null else
        (a.goal?.takeIf { kotlin.math.abs(a.metaRenda - incomeGoal) < 0.005 }
            ?: projectGoal(incomeGoal, a.patrimonio, aporteAtual, a.retorno12m, a.ipca12m ?: 4.5, deadline))
    val conservador: GoalProjection? = if (goal != null && a != null) conservativeGoal(goal, a.cdi) else null

    LazyColumn(
        modifier = Modifier.fillMaxWidth().siteBackground(),
        contentPadding = PaddingValues(start = 16.dp, top = 20.dp, end = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item {
            // Cabeçalho do site: título pequeno em caixa alta com filete embaixo.
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "METAS",
                        style = TextStyle(fontFamily = DmSans, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 2.8.sp),
                        modifier = Modifier.weight(1f),
                    )
                    BotaoPdf { abrirRelatorio() }
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SITE_CARD_BORDER))
            }
        }

        error?.let { message ->
            item { Text(message, color = SITE_DESTRUCTIVE, style = SiteSub) }
        }

        if (loading) {
            item { CarregandoRato(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)) }
        } else if (a == null && !botEnabled) {
            item {
                SiteCard(modifier = Modifier.fillMaxWidth(), padding = 24.dp) {
                    Text("Análise da carteira", style = SiteCardTitle)
                    Text(
                        "O diagnóstico e a projeção com o assistente entram no plano Completo. Você ainda vê fontes de renda e o total investido abaixo.",
                        style = SiteSub,
                        color = SITE_MUTED,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            if (incomeGoal <= 0) {
                item {
                    SiteCard(modifier = Modifier.fillMaxWidth(), padding = 24.dp) {
                        Text("Defina sua meta", style = SiteCardTitle)
                        Text(
                            "Quanto você quer receber de renda por mês, em valores de hoje?",
                            style = SiteSub,
                            color = SITE_MUTED,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        SitePillButton("Definir meta", onClick = { editing = true }, modifier = Modifier.padding(top = 16.dp))
                    }
                }
            }
        } else if (a == null) {
            item {
                Text(
                    "Não foi possível carregar a análise das metas agora.",
                    style = SiteBody,
                    color = SITE_MUTED,
                )
            }
        } else if (incomeGoal <= 0 || goal == null) {
            item {
                SiteCard(modifier = Modifier.fillMaxWidth(), padding = 24.dp) {
                    Text("Defina sua meta", style = SiteCardTitle)
                    Text(
                        "Quanto você quer receber de renda por mês, em valores de hoje?",
                        style = SiteSub,
                        color = SITE_MUTED,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    SitePillButton("Definir meta", onClick = { editing = true }, modifier = Modifier.padding(top = 16.dp))
                }
            }
        } else {
            item {
                MetaHero(
                    goal = goal,
                    conservador = conservador,
                    showNominal = showNominal,
                    patrimonioAtual = totalInvestido ?: goal.patrimonio,
                    renda = renda,
                    onToggle = { showNominal = it },
                    onExplain = { explaining = true },
                    onEdit = { editing = true },
                )
            }
            item { CaminhoNoPerfil(goal, aporteAtual) }
        }

        if (!loading && a != null) {
            item { DiagnosticoCarteira(a.plano, aporteAtual, historico, onIrInvestir) }
            item { DetalhesCarteira(a.plano, fontes, rendimentosMes) }
        } else if (!loading && fontes.isNotEmpty()) {
            item { DetalhesCarteira(null, fontes, rendimentosMes) }
        }
    }

    if (editing) {
        GoalDialog(
            initialRenda = incomeGoal.takeIf { it > 0 },
            initialPrazo = deadline,
            initialAporte = saved?.monthlyContribution?.takeIf { it > 0 },
            onSave = { renda, prazo, aporte ->
                editing = false
                scope.launch {
                    try {
                        withContext(DispatcherIO) { api.saveGoal(renda, prazo, aporte) }
                        error = null
                    } catch (e: Exception) {
                        error = e.message ?: "Erro ao salvar a meta."
                    }
                    reloadTick += 1
                }
            },
            onDismiss = { editing = false },
        )
    }

    if (explaining && goal != null) {
        SiteSheet(titulo = "Como a meta é calculada", onDismiss = { explaining = false }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                explainLines(goal, conservador, a?.cdi ?: 13.65, totalInvestido ?: goal.patrimonio).forEach { line ->
                    Text(line, style = SiteBody)
                }
                Button(onClick = { explaining = false }, modifier = Modifier.fillMaxWidth()) { Text("Entendi") }
            }
        }
    }
}

/**
 * Bloco central da meta, como no site: "Renda de R$X/mês", o anel de progresso com o tempo que falta,
 * a barra de capital, o seletor Hoje/Nominal, os dois cartões de cenário e o botão da meta.
 */
@Composable
private fun MetaHero(
    goal: GoalProjection,
    conservador: GoalProjection?,
    showNominal: Boolean,
    patrimonioAtual: Double,
    renda: RendaHoje?,
    onToggle: (Boolean) -> Unit,
    onExplain: () -> Unit,
    onEdit: () -> Unit,
) {
    val reached = goal.meses == 0
    val capital = if (showNominal && goal.capitalNominal != null) goal.capitalNominal else goal.capitalNecessario
    val progress = if (goal.capitalNecessario > 0) (patrimonioAtual / goal.capitalNecessario).coerceIn(0.0, 1.0) else 0.0
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(progress) { sweep.animateTo(progress.toFloat(), tween(1800, easing = FastOutSlowInEasing)) }

    val ringBig = when {
        reached -> "Pronto"
        goal.meses != null -> formatMonths(goal.meses)
        else -> "100+ anos"
    }
    val ringSmall = when {
        reached -> "patrimônio já cobre a renda"
        goal.meses != null -> "para gerar ${moeda(goal.metaRendaMensal)}/mês" + (goal.anoPrevisto?.let { " · ~$it" } ?: "")
        else -> "para gerar ${moeda(goal.metaRendaMensal)}/mês neste ritmo"
    }
    val prazoSufixo = goal.prazoAno?.let { " · prazo $it" } ?: ""
    val subTexto = if (goal.aporteMensal > 0)
        "Com aporte de ${moeda(goal.aporteMensal)}/mês, é o tempo para o patrimônio gerar essa renda$prazoSufixo"
    else
        "Tempo para o patrimônio gerar essa renda$prazoSufixo · defina o aporte para estimar"
    val ringColor = if (reached) Color(0xFF34D399) else SITE_FOREGROUND

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("Renda de ${moeda(goal.metaRendaMensal)}", style = SiteNumberXl)
            Text(
                "/mês",
                style = TextStyle(fontFamily = FunnelDisplay, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold),
                color = SITE_MUTED,
                modifier = Modifier.padding(start = 2.dp),
            )
        }
        Text(
            subTexto,
            style = SiteSub,
            color = SITE_MUTED,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp).widthIn(max = 320.dp),
        )

        Box(modifier = Modifier.padding(top = 24.dp).size(280.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 6.dp.toPx()
                val inset = stroke / 2 + 2.dp.toPx()
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                drawArc(
                    color = SITE_FOREGROUND.copy(alpha = 0.12f),
                    startAngle = 0f, sweepAngle = 360f, useCenter = false,
                    topLeft = Offset(inset, inset), size = arcSize,
                    style = Stroke(width = stroke),
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f, sweepAngle = 360f * sweep.value, useCenter = false,
                    topLeft = Offset(inset, inset), size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(max = 190.dp)) {
                Text(
                    ringBig,
                    style = TextStyle(fontFamily = FunnelDisplay, fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.Black),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
                Text(
                    ringSmall,
                    style = SiteSub,
                    color = SITE_MUTED,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }

        Column(modifier = Modifier.padding(top = 24.dp).fillMaxWidth().widthIn(max = 448.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (!reached) {
                Column {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Falta acumular", style = SiteSub, color = SITE_MUTED, modifier = Modifier.weight(1f))
                        Text("${arredondar(progress * 100)}% já", style = SiteSub, fontWeight = FontWeight.Bold)
                    }
                    Box(modifier = Modifier.padding(top = 8.dp).fillMaxWidth().height(6.dp).clip(CircleShape).background(SITE_TRACK)) {
                        Box(modifier = Modifier.fillMaxWidth(progress.toFloat()).height(6.dp).clip(CircleShape).background(SITE_FOREGROUND))
                    }
                    Row(modifier = Modifier.padding(top = 12.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(moeda(capital), style = SiteNumberXl)
                        Text(
                            if (showNominal) "valor nominal" else "em valores de hoje",
                            fontSize = 11.sp,
                            color = SITE_MUTED,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                if (goal.capitalNominal != null) {
                    Row(modifier = Modifier.clip(CircleShape).border(1.dp, SITE_CARD_BORDER, CircleShape).padding(2.dp)) {
                        listOf("Hoje" to false, "Nominal" to true).forEach { (rotulo, nominal) ->
                            val sel = showNominal == nominal
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .clip(CircleShape)
                                    .background(if (sel) SITE_FOREGROUND else Color.Transparent)
                                    .clickable { onToggle(nominal) }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(rotulo, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (sel) SITE_BACKGROUND else SITE_MUTED)
                            }
                        }
                    }
                } else {
                    Box {}
                }
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(CircleShape)
                        .border(1.dp, SITE_CARD_BORDER, CircleShape)
                        .clickable(onClick = onExplain)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Explique a conta", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (!reached) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoCard(
                        title = "Rendimento real",
                        value = "${pctText(goal.rendimentoRealAnualPct)}% a.a.",
                        hint = "Líquido de IR, IPCA de ${pctText(goal.ipcaAnualPct)}%",
                        modifier = Modifier.weight(1f),
                    )
                    if (conservador != null) {
                        InfoCard(
                            title = "Só CDI líquido",
                            value = moeda(conservador.capitalNecessario),
                            hint = prazoText(conservador.meses),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            val ritmo = paceText(goal)
            if (ritmo.isNotBlank()) {
                Text(ritmo.trim(), style = SiteSub, color = SITE_MUTED)
            }

            renda?.takeIf { it.total > 0 }?.let { RendaHojeLinha(it, goal, reached) }

            MetaButton(goal, onEdit)
        }
    }
}

/**
 * Seção "O que fazer agora" do site: nota da carteira, pontos de melhoria e onde aportar este mês.
 * Os botões de ação do site (abrir Investir ou vender um ativo) ainda não existem no app.
 */
@Composable
private fun DiagnosticoCarteira(plano: PlanoCarteira?, aporteAtual: Double, historico: List<ScorePonto>, onIrInvestir: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            "O QUE FAZER AGORA",
            style = SiteLabel.copy(fontWeight = FontWeight.Black, letterSpacing = 1.6.sp),
            color = SITE_MUTED,
        )
        if (plano == null) {
            Text("Analisando sua carteira pelo seu perfil de risco…", style = SiteSub, color = SITE_MUTED)
        } else {
            val insights = planInsights(plano)
            val score = planScore(plano)
            val critico = insights.any { it.level == "critical" }
            val saudavel = score >= 70 && !critico
            val cor = when {
                saudavel -> Color(0xFF34D399)
                score >= 40 -> Color(0xFFFBBF24)
                else -> Color(0xFFF87171)
            }
            val titulo = when {
                saudavel -> "Carteira saudável"
                score >= 40 -> "Precisa de ajustes"
                else -> "Atenção necessária"
            }
            NotaCarteira(score, cor, titulo)
            EvolucaoScore(historico, cor)
            insights.forEach { InsightCard(it, onIrInvestir) }
            Text(
                "ONDE APORTAR ESTE MÊS",
                style = SiteLabel.copy(fontWeight = FontWeight.Black, letterSpacing = 1.6.sp),
                color = SITE_MUTED,
            )
            val moves = planMoves(plano)
            val forma = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(forma)
                    .border(1.dp, SITE_CARD_BORDER, forma)
                    .background(SITE_CARD_BG),
            ) {
                if (moves.isEmpty()) {
                    Text(
                        if (aporteAtual > 0) {
                            "Nenhum ajuste urgente este mês — a carteira já está alinhada ao perfil."
                        } else {
                            "Defina seu aporte mensal na meta acima para eu distribuir o valor pelas classes do seu perfil."
                        },
                        style = SiteSub,
                        color = SITE_MUTED,
                        modifier = Modifier.padding(16.dp),
                    )
                }
                moves.forEachIndexed { i, m ->
                    if (i > 0) Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SITE_CARD_BORDER))
                    MoveRow(m, onIrInvestir)
                }
            }
        }
    }
}

/** Círculo com a nota da carteira, como o anel do site. */
@Composable
private fun NotaCarteira(score: Int, cor: Color, titulo: String) {
    val forma = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(forma)
            .border(1.dp, SITE_CARD_BORDER, forma)
            .background(SITE_CARD_BG)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val espessura = 6.dp.toPx()
                val raio = (this.size.minDimension - espessura) / 2
                drawCircle(color = SITE_CARD_BORDER, radius = raio, style = Stroke(width = espessura))
                drawArc(
                    color = cor,
                    startAngle = -90f,
                    sweepAngle = 360f * (score / 100f),
                    useCenter = false,
                    topLeft = Offset(espessura / 2, espessura / 2),
                    size = Size(raio * 2, raio * 2),
                    style = Stroke(width = espessura, cap = StrokeCap.Round),
                )
            }
            Text("$score", style = SiteNumberMd, color = cor)
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titulo, style = SiteBodyStrong)
            Text(
                "Nota pelos pontos de melhoria abaixo e pela distância da alocação-alvo do seu perfil",
                style = SiteSub,
                color = SITE_MUTED,
            )
        }
    }
}

/** Ponto de melhoria com o selo de nível (CRÍTICO, ATENÇÃO, OK ou SUGESTÃO). */
@Composable
private fun InsightCard(ins: PlanInsight, onIrInvestir: () -> Unit) {
    val cor = when (ins.level) {
        "critical" -> Color(0xFFF87171)
        "warning" -> Color(0xFFFBBF24)
        "ok" -> Color(0xFF34D399)
        else -> Color(0xFFA3A3A3)
    }
    val rotulo = when (ins.level) {
        "critical" -> "CRÍTICO"
        "warning" -> "ATENÇÃO"
        "ok" -> "OK"
        else -> "SUGESTÃO"
    }
    val sugestao = ins.level == "suggestion"
    val forma = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(if (sugestao) SITE_CARD_BORDER.copy(alpha = 0.3f) else cor.copy(alpha = 0.06f))
            .border(1.dp, if (sugestao) SITE_CARD_BORDER else cor.copy(alpha = 0.25f), forma)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(cor)
                .padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
            Text(rotulo, fontSize = 11.sp, fontWeight = FontWeight.Black, color = SITE_BACKGROUND)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(ins.title, style = SiteBodyStrong)
                Text(ins.detail, style = SiteSub, color = SITE_MUTED)
            }
            ins.actionLabel?.let { rotulo ->
                PilulaAcao(rotulo, cor, onClick = onIrInvestir)
            }
        }
    }
}

/** Botão em pílula com seta, como o botão de ação dos insights no site. */
@Composable
private fun PilulaAcao(rotulo: String, cor: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(50))
            .background(cor)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(rotulo, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SITE_BACKGROUND)
        Icon(Lucide.ArrowRight, contentDescription = null, tint = SITE_BACKGROUND, modifier = Modifier.size(14.dp))
    }
}

/** Gráfico "Evolução do score": área com a linha da nota de cada dia, de 0 a 100 (só aparece com 2 dias ou mais). */
@Composable
private fun EvolucaoScore(pontos: List<ScorePonto>, cor: Color) {
    if (pontos.size < 2) return
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "EVOLUÇÃO DO SCORE",
            style = SiteLabel.copy(fontWeight = FontWeight.Black, letterSpacing = 1.6.sp),
            color = SITE_MUTED,
        )
        SiteCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
            Canvas(modifier = Modifier.fillMaxWidth().height(140.dp)) {
                val w = size.width
                val h = size.height
                val n = pontos.size
                fun px(i: Int): Float = if (n == 1) 0f else w * i / (n - 1)
                fun py(v: Double): Float = h - (v.toFloat().coerceIn(0f, 100f) / 100f) * h
                listOf(0f, 50f, 100f).forEach { g ->
                    val y = h - g / 100f * h
                    drawLine(SITE_CARD_BORDER, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                }
                val linha = Path()
                pontos.forEachIndexed { i, p ->
                    if (i == 0) linha.moveTo(px(i), py(p.score)) else linha.lineTo(px(i), py(p.score))
                }
                val area = Path().apply {
                    addPath(linha)
                    lineTo(px(n - 1), h)
                    lineTo(px(0), h)
                    close()
                }
                drawPath(area, Brush.verticalGradient(listOf(cor.copy(alpha = 0.4f), Color.Transparent)))
                drawPath(linha, cor, style = Stroke(width = 2.dp.toPx()))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(dataCurta(pontos.first().date), style = SiteMicro, color = SITE_MUTED)
                Text(dataCurta(pontos.last().date), style = SiteMicro, color = SITE_MUTED)
            }
        }
    }
}

/** Botão PDF do cabeçalho, em pílula de borda fina como os do site. */
@Composable
private fun BotaoPdf(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(50))
            .border(1.dp, SITE_CARD_BORDER, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(Lucide.FileText, contentDescription = null, tint = SITE_FOREGROUND.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
        Text("PDF", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SITE_FOREGROUND.copy(alpha = 0.7f))
    }
}

/** Detalhes da carteira, recolhidos como no site: fontes de renda, evolução registrada e alocação. */
@Composable
private fun DetalhesCarteira(plano: PlanoCarteira?, fontes: List<FonteRenda>, rendimentos: List<Pair<String, Double>>) {
    var aberto by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        SiteCard(modifier = Modifier.fillMaxWidth().clickable { aberto = !aberto }, padding = 0.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Fontes, evolução e alocação", style = SiteBodyStrong)
                    Text("Detalhes da carteira — abra quando quiser aprofundar", style = SiteSub, color = SITE_MUTED)
                }
                Icon(
                    Lucide.ChevronDown,
                    contentDescription = if (aberto) "Recolher detalhes" else "Abrir detalhes",
                    tint = SITE_MUTED,
                    modifier = Modifier.size(16.dp).then(if (aberto) Modifier.rotate(180f) else Modifier),
                )
            }
        }
        if (aberto) {
            FontesDeRenda(fontes)
            if (rendimentos.isNotEmpty()) GraficoRendimentos(rendimentos)
            if (plano != null) AlocacaoAtual(plano)
        }
    }
}

@Composable
private fun SecaoRotulo(texto: String) {
    Text(texto, style = SiteLabel.copy(fontWeight = FontWeight.Black, letterSpacing = 1.6.sp), color = SITE_MUTED)
}

@Composable
private fun FontesDeRenda(fontes: List<FonteRenda>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SecaoRotulo("FONTES DE RENDA")
        if (fontes.isEmpty()) {
            Text("Nenhuma fonte de renda identificada ainda.", style = SiteSub, color = SITE_MUTED)
        } else {
            fontes.forEach { CartaoFonte(it) }
        }
    }
}

@Composable
private fun CartaoFonte(f: FonteRenda) {
    val registrado = f.origem == "registrado"
    SiteCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(f.tipo.uppercase(), style = SiteLabel, color = SITE_MUTED, modifier = Modifier.weight(1f))
            Text(
                if (registrado) "Registrado" else "Estimado",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (registrado) SITE_GREEN_400 else SITE_MUTED,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .border(1.dp, SITE_CARD_BORDER, RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
        Text(f.nome, style = SiteBodyStrong)
        Text(f.badge, style = SiteSub, color = SITE_MUTED)
        Text("+${moeda(f.rendaMensal)}/mês", style = SiteStat, color = SITE_GREEN_400)
        Text("capital ${moeda(f.capital)}", style = SiteMicro, color = SITE_MUTED)
    }
}

/** "2026-11" vira "11/2026". */
private fun mesCurto(ym: String): String {
    val p = ym.split("-")
    return if (p.size == 2) "${p[1]}/${p[0]}" else ym
}

/** Evolução registrada: renda recebida por mês, como o gráfico de área do site. */
@Composable
private fun GraficoRendimentos(meses: List<Pair<String, Double>>) {
    val cor = SITE_FOREGROUND
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SecaoRotulo("EVOLUÇÃO REGISTRADA")
        SiteCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
            val maximo = meses.maxOf { it.second }.coerceAtLeast(1.0)
            Canvas(modifier = Modifier.fillMaxWidth().height(160.dp)) {
                val w = size.width
                val h = size.height
                val n = meses.size
                fun px(i: Int): Float = if (n == 1) w / 2 else w * i / (n - 1)
                fun py(v: Double): Float = h - (v / maximo).toFloat() * h
                if (n == 1) {
                    drawCircle(cor, radius = 4.dp.toPx(), center = Offset(px(0), py(meses[0].second)))
                } else {
                    val linha = Path()
                    meses.forEachIndexed { i, p ->
                        if (i == 0) linha.moveTo(px(i), py(p.second)) else linha.lineTo(px(i), py(p.second))
                    }
                    val area = Path().apply {
                        addPath(linha)
                        lineTo(px(n - 1), h)
                        lineTo(px(0), h)
                        close()
                    }
                    drawPath(area, Brush.verticalGradient(listOf(cor.copy(alpha = 0.15f), Color.Transparent)))
                    drawPath(linha, cor.copy(alpha = 0.6f), style = Stroke(width = 2.dp.toPx()))
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(mesCurto(meses.first().first), style = SiteMicro, color = SITE_MUTED)
                Text(mesCurto(meses.last().first), style = SiteMicro, color = SITE_MUTED)
            }
        }
    }
}

/** Cor de cada classe da alocação, igual ao site. */
private fun corClasse(id: String): Color = when (id) {
    "pos" -> Color(0xFF38BDF8)
    "inflacao" -> Color(0xFFA78BFA)
    "prefixado" -> Color(0xFFF5C425)
    "fiis" -> Color(0xFF14B8A6)
    "acoes" -> Color(0xFF10B981)
    else -> SITE_MUTED
}

/** Alocação atual e alvo do perfil, com a barra de progresso e a marca do alvo. */
@Composable
private fun AlocacaoAtual(plano: PlanoCarteira) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SecaoRotulo("ALOCAÇÃO ATUAL E ALVO")
        Text(
            "Percentuais sobre ${moeda(plano.investido)} fora da reserva de emergência.",
            style = SiteSub,
            color = SITE_MUTED,
        )
        SiteCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
            if (!alocacaoRelevante(plano)) {
                Text(
                    "Com ${moeda(plano.investido)} fora da reserva, ainda não faz sentido comparar percentuais. Complete a reserva primeiro; depois os aportes seguem o alvo do perfil.",
                    style = SiteSub,
                    color = SITE_MUTED,
                )
            } else {
                plano.buckets.forEachIndexed { i, b ->
                    if (i > 0) Spacer(Modifier.height(16.dp))
                    val cor = corClasse(b.id)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(cor))
                            Text(b.label, style = SiteBodyStrong)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${formatarDecimal(b.pct, 1)}%", style = SiteBodyStrong, color = cor)
                            Text("alvo ${b.alvoPct.toInt()}%", style = SiteMicro, color = SITE_MUTED)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(SITE_TRACK)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((b.alvoPct / 100).toFloat().coerceIn(0f, 1f))
                                .height(8.dp)
                                .background(cor.copy(alpha = 0.25f)),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((b.pct / 100).toFloat().coerceIn(0f, 1f))
                                .height(8.dp)
                                .background(cor),
                        )
                    }
                }
            }
        }
    }
}

/** "2026-11-13" vira "13/11". */
private fun dataCurta(iso: String): String {
    val p = iso.take(10).split("-")
    return if (p.size == 3) "${p[2]}/${p[1]}" else iso
}

/** Uma linha de "Onde aportar este mês": prioridade, classe, valor e a razão. */
@Composable
private fun MoveRow(m: PlanMove, onIrInvestir: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .border(1.dp, SITE_CARD_BORDER, CircleShape)
                .background(SITE_CARD_BORDER.copy(alpha = 0.6f)),
            contentAlignment = Alignment.Center,
        ) {
            Text("${m.prioridade}", fontSize = 12.sp, fontWeight = FontWeight.Black, color = SITE_MUTED)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(m.label, style = SiteBodyStrong, modifier = Modifier.weight(1f))
                Text(moeda(m.valor), style = SiteBodyStrong, color = Color(0xFF34D399))
            }
            Text(m.razao, style = SiteSub, color = SITE_MUTED)
            PilulaAcao("Aplicar ${moeda(m.valor)}", SITE_FOREGROUND, onIrInvestir)
        }
    }
}

/** Totais calculados junto da meta: patrimônio investido e a renda do mês. */
private data class Totais(
    val investido: Double,
    val renda: RendaHoje,
    val fontes: List<FonteRenda>,
    val rendimentos: List<Pair<String, Double>>,
)

/** Linha "Renda hoje" do site: renda registrada, estimada e quanto falta na renda corrente. */
@Composable
private fun RendaHojeLinha(renda: RendaHoje, goal: GoalProjection, reached: Boolean) {
    val destaque = SpanStyle(color = SITE_FOREGROUND, fontWeight = FontWeight.Bold)
    val texto = buildAnnotatedString {
        append("Renda hoje: ")
        if (renda.registrada > 0) {
            withStyle(destaque) { append(moeda(renda.registrada)) }
            append(" registrados")
        }
        if (renda.registrada > 0 && renda.estimada > 0) append(" · ")
        if (renda.estimada > 0) {
            withStyle(destaque) { append(moeda(renda.estimada)) }
            append(" estimados")
        }
        append(" /mês")
        if (!reached && goal.metaRendaMensal > 0) {
            val faltam = kotlin.math.max(0.0, goal.metaRendaMensal - renda.total)
            append(" · faltam ")
            withStyle(destaque) { append(moeda(faltam)) }
            append(" na renda corrente")
        }
    }
    Text(
        texto,
        style = SiteSub,
        color = SITE_MUTED,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * Bloco "Caminho no perfil" do site: tempo até a renda-meta, aporte para o prazo e capital necessário.
 * Quando o capital já cobre a meta, mostra a confirmação verde no lugar dos cartões.
 */
@Composable
private fun CaminhoNoPerfil(goal: GoalProjection, aporteAtual: Double) {
    val forma = RoundedCornerShape(16.dp)
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "CAMINHO NO PERFIL",
            style = SiteLabel.copy(fontWeight = FontWeight.Black, letterSpacing = 1.6.sp),
            color = SITE_MUTED,
        )
        if (goal.meses == 0) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(forma)
                    .background(SITE_GREEN.copy(alpha = 0.08f))
                    .border(1.dp, SITE_GREEN.copy(alpha = 0.3f), forma)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Capital da meta atingido", style = SiteBodyStrong, color = SITE_GREEN)
                Text(
                    "O patrimônio já sustenta ${moeda(goal.metaRendaMensal)}/mês no rendimento real da carteira.",
                    style = SiteSub,
                    color = SITE_MUTED,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        } else {
            InfoCard(
                title = "Renda da meta em",
                value = goal.meses?.let { formatMonths(it) } ?: "—",
                hint = when {
                    goal.meses != null && goal.anoPrevisto != null -> "~${goal.anoPrevisto} · com o aporte atual"
                    aporteAtual > 0 -> "mais de 100 anos neste ritmo"
                    else -> "defina um aporte mensal"
                },
                modifier = Modifier.fillMaxWidth(),
            )
            InfoCard(
                title = goal.prazoAno?.let { "Aporte para $it" } ?: "Aporte sugerido",
                value = goal.aporteParaPrazo?.let { moeda(it) }
                    ?: if (aporteAtual > 0) moeda(aporteAtual) else "—",
                hint = when {
                    goal.noPrazo == false && goal.aporteParaPrazo != null && aporteAtual > 0 ->
                        "faltam ${moeda(kotlin.math.max(0.0, goal.aporteParaPrazo - aporteAtual))}/mês vs seu aporte"
                    goal.noPrazo == true -> "você chega no prazo com o aporte atual"
                    else -> "com o retorno real esperado da carteira"
                },
                modifier = Modifier.fillMaxWidth(),
            )
            InfoCard(
                title = "Capital necessário",
                value = moeda(goal.capitalNecessario),
                hint = "valores de hoje · ~${pctText(goal.rendimentoRealAnualPct)}% a.a. acima da inflação",
                modifier = Modifier.fillMaxWidth(),
            )
            val prazo = goal.prazoAno
            if (goal.noPrazo == false && prazo != null && goal.aporteParaPrazo != null) {
                Text(
                    "No ritmo atual você passa de $prazo. Aumente o aporte ou ajuste o prazo.",
                    style = SiteSub,
                    color = Color(0xFFD97706),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Botão "Meta" do site: alvo, rótulo, resumo da meta e lápis. */
@Composable
private fun MetaButton(goal: GoalProjection, onClick: () -> Unit) {
    val forma = RoundedCornerShape(16.dp)
    val resumo = buildString {
        append("${moeda(goal.metaRendaMensal)}/mês")
        goal.prazoAno?.let { append(" · até $it") }
        if (goal.aporteMensal > 0) append(" · aporte ${moeda(goal.aporteMensal)}")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(forma)
            .background(SITE_CARD_BORDER.copy(alpha = 0.4f))
            .border(1.dp, SITE_CARD_BORDER, forma)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Lucide.Target, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(16.dp))
        Text("META", style = SiteLabel.copy(fontWeight = FontWeight.Black, letterSpacing = 1.6.sp), color = SITE_MUTED)
        Text(resumo, style = SiteBodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Icon(Lucide.Pencil, contentDescription = "Editar meta", tint = SITE_MUTED, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun InfoCard(title: String, value: String, hint: String, modifier: Modifier) {
    val forma = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(forma)
            .background(SITE_CARD_BORDER.copy(alpha = 0.3f))
            .border(1.dp, SITE_CARD_BORDER, forma)
            .padding(12.dp),
    ) {
        Text(title.uppercase(), style = SiteLabel.copy(fontWeight = FontWeight.Black, letterSpacing = 1.4.sp), color = SITE_MUTED)
        Text(value, style = SiteNumberMd.copy(fontWeight = FontWeight.Black), modifier = Modifier.padding(top = 4.dp))
        Text(hint, fontSize = 11.sp, lineHeight = 15.sp, color = SITE_MUTED, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun GoalDialog(
    initialRenda: Double?,
    initialPrazo: Int?,
    initialAporte: Double?,
    onSave: (Double, Int?, Double) -> Unit,
    onDismiss: () -> Unit,
) {
    var renda by remember { mutableStateOf(initialRenda?.let { numeroEditavel(it) } ?: "") }
    var prazo by remember { mutableStateOf(initialPrazo?.toString() ?: "") }
    var aporte by remember { mutableStateOf(initialAporte?.let { numeroEditavel(it) } ?: "") }
    val rendaValue = parseMoeda(renda)
    val aporteValue = if (aporte.isBlank()) 0.0 else parseMoeda(aporte)
    val prazoValue = prazo.trim().toIntOrNull()
    val valid = rendaValue != null && rendaValue > 0 && aporteValue != null && aporteValue >= 0 &&
        (prazo.isBlank() || (prazoValue != null && prazoValue > 2000))
    val anoSugerido = com.muvo.app.tempo.LocalDate.now().year + 10

    SiteSheet(titulo = "Meta de renda", onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SiteCampo(
                rotulo = "Meta mensal",
                valor = renda,
                onValor = { renda = it },
                placeholder = "Ex.: 5.000",
                tecladoNumerico = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SiteCampo(
                    rotulo = "Ano da meta",
                    valor = prazo,
                    onValor = { prazo = it.filter { c -> c.isDigit() }.take(4) },
                    modifier = Modifier.weight(1f),
                    placeholder = anoSugerido.toString(),
                    tecladoNumerico = true,
                )
                SiteCampo(
                    rotulo = "Aporte / mês",
                    valor = aporte,
                    onValor = { aporte = it },
                    modifier = Modifier.weight(1f),
                    placeholder = "Ex.: 1.000",
                    tecladoNumerico = true,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onSave(rendaValue ?: 0.0, prazoValue, aporteValue ?: 0.0) },
                    enabled = valid,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Lucide.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Salvar meta")
                }
                OutlinedButton(onClick = onDismiss, modifier = Modifier.size(44.dp)) {
                    Icon(Lucide.X, contentDescription = "Cancelar", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

/** Texto curto do ritmo atual e do prazo desejado. */
private fun paceText(goal: GoalProjection): String {
    val pace = when {
        goal.meses == null -> "No ritmo atual não chega em 100 anos. Aumentar o aporte é o que mais encurta o prazo."
        goal.meses == 0 -> ""
        else -> "No ritmo de ${moeda(goal.aporteMensal)} por mês, fica pronta em ${formatMonths(goal.meses)}" +
            (goal.anoPrevisto?.let { ", por volta de $it" } ?: "") + "."
    }
    val prazo = goal.prazoAno?.let { ano ->
        val aporte = goal.aporteParaPrazo
        if (goal.noPrazo == true || aporte == null) "" else
            " Para chegar até $ano, o aporte precisa ser de ${moeda(aporte)} por mês."
    } ?: ""
    return pace + prazo
}

/** Explicação direta da conta, com os números da própria meta. */
private fun explainLines(goal: GoalProjection, conservador: GoalProjection?, cdi: Double, patrimonioAtual: Double): List<String> {
    val lines = mutableListOf<String>()
    lines += "Você quer ${moeda(goal.metaRendaMensal)} por mês de renda, em valores de hoje."
    lines += "A inflação reduz o poder de compra do dinheiro, então a conta desconta o IPCA de ${pctText(goal.ipcaAnualPct)}% ao ano. " +
        "O que sobra é um rendimento real de ${pctText(goal.rendimentoRealAnualPct)}% ao ano, já líquido de Imposto de Renda."
    lines += "Capital necessário: ${moeda(goal.capitalNecessario)}. Você tem ${moeda(patrimonioAtual)}."
    lines += paceText(goal).trim().ifEmpty { "Seu patrimônio já cobre a meta." }
    goal.capitalNominal?.let {
        lines += "Sem descontar a inflação, o número seria ${moeda(it)}: é o valor que aparece na conta, mas cada real vale menos a cada ano."
    }
    conservador?.let {
        lines += "Se o rendimento for só o CDI líquido (cerca de ${pctText(cdi * 0.85)}% ao ano), a meta pede ${moeda(it.capitalNecessario)} e o prazo é ${prazoText(it.meses)}."
    }
    lines += "Os números usam o retorno dos últimos 12 meses da carteira. Esse retorno muda com o mercado e não é garantido."
    return lines
}

private fun prazoText(meses: Int?): String = when (meses) {
    null -> "mais de 100 anos"
    0 -> "já coberto"
    else -> formatMonths(meses)
}

/** Meses em anos e meses: "1 ano e 9 meses". */
private fun formatMonths(meses: Int): String {
    val anos = meses / 12
    val resto = meses % 12
    val parteAnos = if (anos > 0) "$anos ${if (anos == 1) "ano" else "anos"}" else ""
    val parteMeses = if (resto > 0) "$resto ${if (resto == 1) "mês" else "meses"}" else ""
    return when {
        parteAnos.isNotEmpty() && parteMeses.isNotEmpty() -> "$parteAnos e $parteMeses"
        parteAnos.isNotEmpty() -> parteAnos
        else -> parteMeses.ifEmpty { "0 meses" }
    }
}

private fun pctText(value: Double): String =
    formatarDecimal(value, 2).trimEnd('0').trimEnd(',')
