package com.muvo.app.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.muvo.app.data.FonteRenda
import com.muvo.app.data.GoalAnalysis
import com.muvo.app.data.GoalProjection
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.PlanInsight
import com.muvo.app.data.PlanMove
import com.muvo.app.data.PlanoCarteira
import com.muvo.app.data.RendaHoje
import com.muvo.app.data.SavedGoal
import com.muvo.app.data.ScorePonto
import com.muvo.app.data.alocacaoRelevante
import com.muvo.app.data.conservativeGoal
import com.muvo.app.data.fontesDeRenda
import com.muvo.app.data.goalAnalysis
import com.muvo.app.data.investmentAccounts
import com.muvo.app.data.investments
import com.muvo.app.data.marketCdi
import com.muvo.app.data.marketPrices
import com.muvo.app.data.netQuantity
import com.muvo.app.data.patrimony
import com.muvo.app.data.planInsights
import com.muvo.app.data.planMoves
import com.muvo.app.data.planScore
import com.muvo.app.data.projectGoal
import com.muvo.app.data.proventos
import com.muvo.app.data.rendaHoje
import com.muvo.app.data.rendimentosPorMes
import com.muvo.app.data.saveGoal
import com.muvo.app.data.saveScore
import com.muvo.app.data.savedGoal
import com.muvo.app.data.scoreHistory
import com.muvo.app.data.stockTrades
import com.muvo.app.ui.icons.Lucide
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val PT_BR = Locale("pt", "BR")

/** Aba Metas: a meta de renda, quanto falta e o cenário conservador. Mesma conta e mesmo CSS do site. */
@Composable
fun MetasScreen(api: MuvoApi, onIrInvestir: () -> Unit = {}) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Baixa o relatório (o mesmo PDF do site) e abre com um visualizador de PDF do aparelho.
    fun abrirRelatorio() {
        scope.launch {
            try {
                val pdf = withContext(Dispatchers.IO) { api.downloadBytes("/api/report/pdf") }
                val arquivo = File(context.cacheDir, "relatorio-muvo.pdf").apply { writeBytes(pdf) }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", arquivo)
                context.startActivity(
                    Intent(Intent.ACTION_VIEW)
                        .setDataAndType(uri, "application/pdf")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                )
            } catch (e: Exception) {
                Toast.makeText(context, e.message ?: "Não foi possível abrir o PDF.", Toast.LENGTH_LONG).show()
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

    LaunchedEffect(reloadTick) {
        loading = true
        try {
            // Tudo em paralelo: análise, meta salva e o total investido (renda fixa mais ações a valor de mercado,
            // o mesmo do site). Se o total falhar, a tela segue sem ele.
            val (data, total) = withContext(Dispatchers.IO) {
                val analysisJob = async { api.goalAnalysis() }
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
                            val proventos = provJob.await()
                            Totais(
                                investido = patrimony(
                                    listaContas, listaInvs, trades,
                                    precos, cdi, "0000-00-00", "9999-99-99", proventos,
                                ).totalInvested,
                                renda = rendaHoje(listaContas, listaInvs, trades, precos, cdi, proventos),
                                fontes = fontesDeRenda(listaContas, listaInvs, trades, precos, cdi, proventos),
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
            historico = withContext(Dispatchers.IO) {
                data.first.plano?.let { p -> runCatching { api.saveScore(LocalDate.now().toString(), planScore(p)) } }
                runCatching { api.scoreHistory() }.getOrDefault(emptyList())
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

    if (loading && error == null) {
        SplashLoading()
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth().siteBackground(),
        contentPadding = PaddingValues(start = 16.dp, top = 20.dp, end = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Metas", style = SiteHeading, modifier = Modifier.weight(1f))
                    BotaoPdf { abrirRelatorio() }
                }
                Text(
                    textoFirme("Renda desejada, prazo e o que fazer agora."),
                    style = SiteBody,
                    color = SITE_MUTED,
                    maxLines = 1,
                )
            }
        }

        error?.let { message ->
            item { Text(message, color = SITE_DESTRUCTIVE, style = SiteSub) }
        }

        if (a == null) {
            item {
                Text(
                    "As metas ficam disponíveis para contas com acesso ao assistente.",
                    style = SiteBody,
                    color = SITE_MUTED,
                )
            }
        } else if (incomeGoal <= 0 || goal == null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    ResumoTituloAplicacao(
                        nome = "Defina sua meta",
                        taxa = "Renda mensal",
                        detalhe = "Quanto você quer receber por mês, em valores de hoje?",
                        destaqueVerde = false,
                    )
                    Button(onClick = { editing = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Definir meta")
                    }
                }
            }
        } else {
            item {
                MetaHero(
                    goal = goal,
                    conservador = conservador,
                    patrimonioAtual = totalInvestido ?: goal.patrimonio,
                    renda = renda,
                    onExplain = { explaining = true },
                    onEdit = { editing = true },
                )
            }
            item {
                CaminhoNoPerfil(
                    goal = goal,
                    aporteAtual = aporteAtual,
                    showNominal = showNominal,
                    onToggle = { showNominal = it },
                )
            }
        }

        if (!loading && a != null) {
            item { DiagnosticoCarteira(a.plano, aporteAtual, historico, onIrInvestir) }
            item { DetalhesCarteira(a.plano, fontes, rendimentosMes) }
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
                        withContext(Dispatchers.IO) { api.saveGoal(renda, prazo, aporte) }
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
        PaginaInvestir(
            titulo = "Como a meta é calculada",
            descricao = "Os números usam o retorno recente da carteira e não são garantia.",
            onDismiss = { explaining = false },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                explainLines(goal, conservador, a?.cdi ?: 13.65, totalInvestido ?: goal.patrimonio).forEach { line ->
                    Text(line, style = SiteBody, color = SITE_MUTED)
                }
            }
            Button(onClick = { explaining = false }, modifier = Modifier.fillMaxWidth()) {
                Text("Entendi")
            }
        }
    }
}

/**
 * Hero da meta: renda alinhada à esquerda, progresso do capital e atalhos.
 * Prazo, aporte sugerido e capital ficam nos Marcos — sem repetir número.
 */
@Composable
private fun MetaHero(
    goal: GoalProjection,
    conservador: GoalProjection?,
    patrimonioAtual: Double,
    renda: RendaHoje?,
    onExplain: () -> Unit,
    onEdit: () -> Unit,
) {
    val reached = goal.meses == 0
    val progress = if (goal.capitalNecessario > 0) (patrimonioAtual / goal.capitalNecessario).coerceIn(0.0, 1.0) else 0.0
    val pct = Math.round(progress * 100).toInt()
    val subTexto = textoFirme(
        buildString {
            if (goal.aporteMensal > 0) append("Aporte de ${moeda(goal.aporteMensal)}/mês")
            else append("Defina um aporte mensal para estimar o ritmo")
            goal.prazoAno?.let { append(" · prazo $it") }
        },
    )

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                textoFirme("Renda de ${moeda(goal.metaRendaMensal)}/mês"),
                style = SiteNumberXl,
                maxLines = 2,
            )
            Text(subTexto, style = SiteBody, color = SITE_MUTED, maxLines = 2)
        }

        if (reached) {
            ResumoTituloAplicacao(
                nome = "Meta coberta",
                taxa = "100%",
                detalhe = "O patrimônio já sustenta a renda desejada.",
            )
        } else {
            val capitalFalta = (goal.capitalNecessario - patrimonioAtual).coerceAtLeast(0.0)
            val faltaPct = (100 - pct).coerceIn(0, 100)
            // Alto o que falta = vermelho; médio = âmbar; baixo (quase lá) = verde.
            val faltaCor = when {
                faltaPct >= 60 -> SITE_DESTRUCTIVE
                faltaPct >= 30 -> Color(0xFFFBBF24)
                else -> SITE_GREEN_400
            }
            val forma = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SITE_CARD_BG, forma)
                    .border(1.dp, SITE_CARD_BORDER, forma)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("Progresso do capital", style = SiteBodyStrong, maxLines = 2)
                Text(
                    "$pct% já atingido",
                    style = SiteNumberLg,
                    color = SITE_GREEN_400,
                    maxLines = 2,
                )
                if (capitalFalta > 0.005) {
                    Text(
                        textoFirme("Faltam ainda ${moeda(capitalFalta)} · $faltaPct%"),
                        style = SiteBodyStrong,
                        color = faltaCor,
                        maxLines = 2,
                    )
                } else {
                    Text(
                        "Quase no capital da meta",
                        style = SiteBodyStrong,
                        color = SITE_GREEN_400,
                        maxLines = 1,
                    )
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(SITE_TRACK)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.toFloat().coerceAtLeast(0.02f))
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(SITE_FOREGROUND),
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text(
                "Explique a conta",
                style = SiteMicro.copy(fontWeight = FontWeight.Bold),
                color = SITE_FOREGROUND,
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clip(CircleShape)
                    .border(1.dp, SITE_CARD_BORDER, CircleShape)
                    .clickable(onClick = onExplain)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            )
        }

        if (!reached) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoCard(
                    title = "Rendimento real",
                    value = textoFirme("${pctText(goal.rendimentoRealAnualPct)}% a.a."),
                    hint = textoFirme("Líquido de IR, IPCA de ${pctText(goal.ipcaAnualPct)}%"),
                    modifier = Modifier.weight(1f),
                )
                if (conservador != null) {
                    InfoCard(
                        title = "Só CDI líquido",
                        value = moedaFirme(conservador.capitalNecessario),
                        hint = textoFirme(prazoText(conservador.meses)),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        renda?.takeIf { it.total > 0 }?.let { RendaHojeCard(it, goal, reached) }

        MetaButton(goal, onEdit)
    }
}

/**
 * Seção "O que fazer agora" do site: nota da carteira, pontos de melhoria e onde aportar este mês.
 * Os botões de ação do site (abrir Investir ou vender um ativo) ainda não existem no app.
 */
@Composable
private fun DiagnosticoCarteira(plano: PlanoCarteira?, aporteAtual: Double, historico: List<ScorePonto>, onIrInvestir: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("O QUE FAZER AGORA", style = SiteLabel, color = SITE_MUTED)
        if (plano == null) {
            Text("Analisando sua carteira pelo seu perfil de risco…", style = SiteSub, color = SITE_MUTED)
        } else {
            val insights = planInsights(plano)
            val score = planScore(plano)
            val critico = insights.any { it.level == "critical" }
            val saudavel = score >= 70 && !critico
            val cor = when {
                saudavel -> SITE_GREEN_400
                score >= 40 -> Color(0xFFFBBF24)
                else -> SITE_DESTRUCTIVE
            }
            val titulo = when {
                saudavel -> "Carteira saudável"
                score >= 40 -> "Precisa de ajustes"
                else -> "Atenção necessária"
            }
            NotaCarteira(score, cor, titulo)
            EvolucaoScore(historico, cor)
            if (insights.isNotEmpty()) {
                GrupoListaInvestir("PONTOS DE MELHORIA") {
                    insights.forEachIndexed { index, ins ->
                        InsightLinha(ins, onIrInvestir)
                        if (index < insights.lastIndex) DivisorListaInvestir()
                    }
                }
            }
            val moves = planMoves(plano)
            if (moves.isEmpty()) {
                GrupoListaInvestir("ONDE APORTAR ESTE MÊS") {
                    Text(
                        if (aporteAtual > 0) {
                            "Nenhum ajuste urgente este mês — a carteira já está alinhada ao perfil."
                        } else {
                            "Defina seu aporte mensal na meta acima para distribuir o valor pelas classes do perfil."
                        },
                        style = SiteBody,
                        color = SITE_MUTED,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                GrupoListaInvestir("ONDE APORTAR ESTE MÊS") {
                    moves.forEachIndexed { i, m ->
                        MoveRow(m, onIrInvestir)
                        if (i < moves.lastIndex) DivisorListaInvestir()
                    }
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
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titulo, style = SiteBodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "Nota pelos pontos abaixo e pela distância da alocação-alvo.",
                style = SiteSub,
                color = SITE_MUTED,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Ponto de melhoria em linha, no padrão das listas do Investir. */
@Composable
private fun InsightLinha(ins: PlanInsight, onIrInvestir: () -> Unit) {
    val rotulo = when (ins.level) {
        "critical" -> "Crítico"
        "warning" -> "Atenção"
        "ok" -> "No alvo"
        else -> "Sugestão"
    }
    val corRotulo = when (ins.level) {
        "critical" -> SITE_DESTRUCTIVE
        "warning" -> Color(0xFFFBBF24)
        "ok" -> SITE_GREEN_400
        else -> SITE_MUTED
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            rotulo,
            style = SiteMicro.copy(fontWeight = FontWeight.Bold),
            color = corRotulo,
        )
        Text(
            textoFirme(ins.title),
            style = SiteBodyStrong,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            textoFirme(ins.detail),
            style = SiteMicro,
            color = SITE_MUTED,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )
        ins.actionLabel?.let { label ->
            PilulaAcao(textoFirme(label), onClick = onIrInvestir)
        }
    }
}

/** Ação discreta com seta, no padrão do hub. */
@Composable
private fun PilulaAcao(rotulo: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(CircleShape)
            .border(1.dp, SITE_CARD_BORDER, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            rotulo,
            style = SiteMicro.copy(fontWeight = FontWeight.Bold),
            color = SITE_FOREGROUND,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Icon(Lucide.ArrowRight, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(14.dp))
    }
}

/** Gráfico "Evolução do score": área com a linha da nota de cada dia, de 0 a 100 (só aparece com 2 dias ou mais). */
@Composable
private fun EvolucaoScore(pontos: List<ScorePonto>, cor: Color) {
    if (pontos.size < 2) return
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("EVOLUÇÃO DA NOTA", style = SiteLabel, color = SITE_MUTED)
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

/** Botão do relatório no cabeçalho, no padrão secundário do hub. */
@Composable
private fun BotaoPdf(onClick: () -> Unit) {
    Text(
        "Relatório",
        style = SiteMicro.copy(fontWeight = FontWeight.Bold),
        color = SITE_FOREGROUND,
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(CircleShape)
            .border(1.dp, SITE_CARD_BORDER, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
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
    Text(texto, style = SiteLabel, color = SITE_MUTED)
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
                            Text("${String.format("%.1f", b.pct)}%", style = SiteBodyStrong, color = cor)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    textoFirme(m.label),
                    style = SiteBodyStrong,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    moedaFirme(m.valor),
                    style = SiteBodyStrong,
                    color = SITE_GREEN_400,
                    maxLines = 1,
                )
            }
            Text(
                textoFirme(m.razao),
                style = SiteSub,
                color = SITE_MUTED,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            PilulaAcao(textoFirme("Aplicar ${moeda(m.valor)}"), onIrInvestir)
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

/** Card curto da renda corrente: registrados, estimados e quanto falta. */
@Composable
private fun RendaHojeCard(renda: RendaHoje, goal: GoalProjection, reached: Boolean) {
    val faltam = if (!reached && goal.metaRendaMensal > 0) {
        kotlin.math.max(0.0, goal.metaRendaMensal - renda.total)
    } else {
        null
    }
    val forma = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SITE_CARD_BG, forma)
            .border(1.dp, SITE_CARD_BORDER, forma)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("RENDA HOJE", style = SiteLabel, color = SITE_MUTED)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (renda.registrada > 0) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Registrados", style = SiteMicro, color = SITE_MUTED, maxLines = 1)
                    Text(moedaFirme(renda.registrada), style = SiteNumberMd, maxLines = 1)
                }
            }
            if (renda.estimada > 0) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Estimados", style = SiteMicro, color = SITE_MUTED, maxLines = 1)
                    Text(moedaFirme(renda.estimada), style = SiteNumberMd, maxLines = 1)
                }
            }
            if (faltam != null) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Faltam", style = SiteMicro, color = SITE_MUTED)
                    Text(moedaFirme(faltam), style = SiteNumberMd, maxLines = 1)
                }
            }
        }
    }
}

/**
 * Marcos do caminho: prazo, aporte e capital.
 * Hoje/Futuro fica aqui, junto do capital que ele altera.
 */
@Composable
private fun CaminhoNoPerfil(
    goal: GoalProjection,
    aporteAtual: Double,
    showNominal: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val capital = if (showNominal && goal.capitalNominal != null) goal.capitalNominal else goal.capitalNecessario
    val podeFuturo = goal.capitalNominal != null
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("MARCOS", style = SiteLabel, color = SITE_MUTED)
            if (podeFuturo) {
                Row(modifier = Modifier.clip(CircleShape).border(1.dp, SITE_CARD_BORDER, CircleShape).padding(2.dp)) {
                    listOf("Hoje" to false, "Futuro" to true).forEach { (rotulo, nominal) ->
                        val sel = showNominal == nominal
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(CircleShape)
                                .background(if (sel) SITE_FOREGROUND else Color.Transparent)
                                .clickable { onToggle(nominal) }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                rotulo,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) SITE_BACKGROUND else SITE_MUTED,
                            )
                        }
                    }
                }
            }
        }
        if (goal.meses == 0) {
            ResumoTituloAplicacao(
                nome = "Capital da meta atingido",
                taxa = textoFirme("${moeda(goal.metaRendaMensal)}/mês"),
                detalhe = "O patrimônio já sustenta essa renda no rendimento real da carteira.",
            )
        } else {
            GrupoListaInvestir(null) {
                InfoLinha(
                    titulo = "Renda da meta em",
                    valor = goal.meses?.let { formatMonths(it) } ?: "—",
                    detalhe = when {
                        goal.meses != null && goal.anoPrevisto != null -> "~${goal.anoPrevisto} · com o aporte atual"
                        aporteAtual > 0 -> "mais de 100 anos neste ritmo"
                        else -> "defina um aporte mensal"
                    },
                )
                DivisorListaInvestir()
                InfoLinha(
                    titulo = goal.prazoAno?.let { "Aporte para $it" } ?: "Aporte sugerido",
                    valor = goal.aporteParaPrazo?.let { moedaFirme(it) }
                        ?: if (aporteAtual > 0) moedaFirme(aporteAtual) else "—",
                    detalhe = textoFirme(
                        when {
                            goal.noPrazo == false && goal.aporteParaPrazo != null && aporteAtual > 0 ->
                                "faltam ${moeda(kotlin.math.max(0.0, goal.aporteParaPrazo - aporteAtual))}/mês vs seu aporte"
                            goal.noPrazo == true -> "você chega no prazo com o aporte atual"
                            else -> "com o retorno real esperado da carteira"
                        },
                    ),
                )
                DivisorListaInvestir()
                InfoLinha(
                    titulo = "Capital necessário",
                    valor = moedaFirme(capital),
                    detalhe = textoFirme(
                        if (showNominal && goal.capitalNominal != null) {
                            "valor futuro · sem descontar a inflação"
                        } else {
                            "valores de hoje · ~${pctText(goal.rendimentoRealAnualPct)}% a.a. acima da inflação"
                        },
                    ),
                )
            }
            val prazo = goal.prazoAno
            if (goal.noPrazo == false && prazo != null && goal.aporteParaPrazo != null) {
                Text(
                    "No ritmo atual você passa de $prazo. Aumente o aporte ou ajuste o prazo.",
                    style = SiteMicro,
                    color = Color(0xFFFBBF24),
                    maxLines = 3,
                )
            }
        }
    }
}

/** Botão da meta: editar renda, prazo e aporte. */
@Composable
private fun MetaButton(goal: GoalProjection, onClick: () -> Unit) {
    val forma = RoundedCornerShape(16.dp)
    val resumo = textoFirme(
        buildString {
            append("${moeda(goal.metaRendaMensal)}/mês")
            goal.prazoAno?.let { append(" · até $it") }
            if (goal.aporteMensal > 0) append(" · aporte ${moeda(goal.aporteMensal)}")
        },
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .background(SITE_CARD_BG, forma)
            .border(1.dp, SITE_CARD_BORDER, forma)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(40.dp).background(Color(0xFF1A1A1A), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Lucide.Target, contentDescription = null, tint = SITE_FOREGROUND, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Editar meta", style = SiteBodyStrong)
            Text(resumo, style = SiteMicro, color = SITE_MUTED, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Lucide.Pencil, contentDescription = "Editar meta", tint = SITE_MUTED, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun InfoCard(title: String, value: String, hint: String, modifier: Modifier) {
    val forma = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .background(SITE_CARD_BG, forma)
            .border(1.dp, SITE_CARD_BORDER, forma)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(title, style = SiteMicro, color = SITE_MUTED, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, style = SiteNumberMd, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(hint, style = SiteMicro, color = SITE_MUTED, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun InfoLinha(titulo: String, valor: String, detalhe: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(titulo, style = SiteMicro, color = SITE_MUTED, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(valor, style = SiteNumberMd, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(detalhe, style = SiteMicro, color = SITE_MUTED, maxLines = 3, overflow = TextOverflow.Ellipsis)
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
    var renda by remember { mutableStateOf(initialRenda?.let { valorMonetarioEditavel(it) } ?: "") }
    var prazo by remember { mutableStateOf(initialPrazo?.toString() ?: "") }
    var aporte by remember { mutableStateOf(initialAporte?.let { valorMonetarioEditavel(it) } ?: "") }
    val rendaValue = parseMoeda(renda)
    val aporteValue = if (aporte.isBlank()) 0.0 else parseMoeda(aporte)
    val prazoValue = prazo.trim().toIntOrNull()
    val valid = rendaValue != null && rendaValue > 0 && aporteValue != null && aporteValue >= 0 &&
        (prazo.isBlank() || (prazoValue != null && prazoValue > 2000))
    val anoSugerido = java.time.Year.now().value + 10

    PaginaInvestir(
        titulo = "Meta de renda",
        descricao = "Defina quanto quer receber por mês e o ritmo de aporte.",
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SiteCampo(
                rotulo = "Meta mensal",
                valor = renda,
                onValor = { renda = it },
                placeholder = "0,00",
                prefixo = "R$",
                tecladoNumerico = true,
                grande = true,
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
                    placeholder = "0,00",
                    prefixo = "R$",
                    tecladoNumerico = true,
                )
            }
        }
        RodapeFolha(
            textoSalvar = "Salvar meta",
            habilitado = valid,
            onSalvar = { onSave(rendaValue ?: 0.0, prazoValue, aporteValue ?: 0.0) },
            onCancelar = onDismiss,
        )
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
    String.format(PT_BR, "%.2f", value).trimEnd('0').trimEnd(',')
