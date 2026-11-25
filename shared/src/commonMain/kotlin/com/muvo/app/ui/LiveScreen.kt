package com.muvo.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.roundToInt
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import kotlinx.coroutines.delay
import com.muvo.app.ui.icons.LiveIcons
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.muvo.app.data.Investment
import com.muvo.app.data.InvestmentAccount
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.PatrimonyView
import com.muvo.app.data.accountBalance
import com.muvo.app.data.addInvestment
import com.muvo.app.data.createInvestmentAccount
import com.muvo.app.data.investmentAccounts
import com.muvo.app.data.investments
import com.muvo.app.ui.icons.Lucide

/** Mesma regra de src/lib/account-groups.ts: nome que indica reserva ou emergência. */
fun isEmergencyAccountName(name: String): Boolean {
    val n = name.lowercase()
    return n.contains("eme") || n.contains("emergên") || n.contains("emergencia") ||
        n.contains("reserva") || n.contains("caixinha")
}

/** Conta "Saldo em Conta", que o site mostra como "Em conta" no topo da Live. */
private fun isCashAccountName(name: String) = name.trim().equals("Saldo em Conta", ignoreCase = true)

/** Totais das caixinhas, com as mesmas contas de investor-live-view.tsx (turboTotal, emergenciaTotal, caixinhaInvestimentos). */
data class Caixinhas(
    val patrimonio: Double,
    val emConta: Double,
    val turbo: Double,
    val emergencia: Double,
    val investimentos: Double,
    /** Renda fixa dentro da caixinha Investimentos (sem ações). */
    val rendaFixa: Double,
    /** Ações e FIIs dentro da caixinha Investimentos. */
    val acoes: Double,
    val contasTurbo: Int,
    val contasEmergencia: Int,
    val contasInvestimentos: Int,
    val ativosInvestimentos: Int,
)

/** Contas de uma caixinha (sem a conta "Saldo em Conta"): "turbo", "emergencia" ou "investimentos". */
fun contasDaCaixinha(grupo: String, accounts: List<InvestmentAccount>): List<InvestmentAccount> {
    val demais = accounts.filter { !isCashAccountName(it.name) }
    return when (grupo) {
        "turbo" -> demais.filter { it.isTurbo }
        "emergencia" -> demais.filter { !it.isTurbo && isEmergencyAccountName(it.name) }
        else -> demais.filter { !it.isTurbo && !isEmergencyAccountName(it.name) }
    }
}

fun calcularCaixinhas(
    view: PatrimonyView,
    accounts: List<InvestmentAccount>,
    investments: List<Investment>,
    ativos: Int,
): Caixinhas {
    fun saldo(a: InvestmentAccount) = if (a.isTurbo) a.currentBalance else accountBalance(investments, a.id)

    val caixa = accounts.firstOrNull { isCashAccountName(it.name) }
    val demais = accounts.filter { it != caixa }
    val turbo = demais.filter { it.isTurbo }
    val emergencia = demais.filter { !it.isTurbo && isEmergencyAccountName(it.name) }
    val investimentos = demais.filter { !it.isTurbo && !isEmergencyAccountName(it.name) }

    // Ações e FIIs: o que sobra do patrimônio total depois das contas.
    val valorAcoes = view.totalInvested - accounts.sumOf { saldo(it) }
    val rendaFixa = investimentos.sumOf { saldo(it) }
    val valorInvestimentos = rendaFixa + valorAcoes

    return Caixinhas(
        patrimonio = view.totalInvested,
        emConta = caixa?.let { saldo(it) } ?: 0.0,
        turbo = turbo.sumOf { saldo(it) },
        emergencia = emergencia.sumOf { saldo(it) },
        investimentos = valorInvestimentos,
        rendaFixa = rendaFixa,
        acoes = valorAcoes,
        contasTurbo = turbo.size,
        contasEmergencia = emergencia.size,
        contasInvestimentos = investimentos.size,
        ativosInvestimentos = investimentos.size + ativos,
    )
}

/**
 * Hub de Investir: patrimônio, aplicar em destaque, depois Carteira, Rebalancear e Simulador.
 */
@Composable
fun LiveMenu(
    patrimonio: Double?,
    ajustes: Int?,
    rendaMensal: Double? = null,
    onSelect: (String) -> Unit,
) {
    val pendentes = ajustes?.takeIf { it > 0 }
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Investir", style = SiteHeading)
            Text("Aplique, acompanhe a carteira e simule.", style = SiteBody, color = SITE_MUTED)
        }

        if (patrimonio != null) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    moeda(patrimonio),
                    style = SiteNumberXl.copy(fontSize = 34.sp, lineHeight = 38.sp),
                )
                if (rendaMensal != null && rendaMensal > 0.005) {
                    Text(
                        "Renda estimada ${moeda(rendaMensal)} / mês",
                        style = SiteBodyStrong,
                        color = SITE_GREEN_400,
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LiveMenuPrimario(
                label = "Aplicar agora",
                descricao = "Tesouro, CDB, ações, FIIs e ETFs",
                icone = IconeLive.Investir,
                indice = 0,
                onClick = { onSelect("hub") },
            )
            LiveMenuLinha(
                label = "Carteira",
                indice = 1,
                icone = IconeLive.Carteira,
                descricao = "Contas, ações, FIIs e caixinhas",
                onClick = { onSelect("investimentos") },
            )
            LiveMenuLinha(
                label = "Rebalancear",
                indice = 2,
                icone = IconeLive.Rebalancear,
                descricao = if (pendentes != null) "Alocação fora da referência" else "Ajuste a alocação ao perfil",
                badge = pendentes?.let { "$it pendente${if (it == 1) "" else "s"}" },
                onClick = { onSelect("rebalancear") },
            )
            LiveMenuLinha(
                label = "Simulador",
                indice = 3,
                icone = IconeLive.Simulador,
                descricao = "Simule aportes e metas",
                onClick = { onSelect("simular") },
            )
        }
    }
}

private enum class IconeLive { Investir, Carteira, Rebalancear, Simulador }

/** Destino principal do hub: aplicar com mais peso visual. */
@Composable
private fun LiveMenuPrimario(
    label: String,
    descricao: String,
    icone: IconeLive,
    indice: Int,
    onClick: () -> Unit,
) {
    val forma = RoundedCornerShape(16.dp)
    val interacao = remember { MutableInteractionSource() }
    val pressionado by interacao.collectIsPressedAsState()
    val entrada = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(indice * 70L)
        entrada.animateTo(1f, tween(durationMillis = 500, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)))
    }
    val escala by animateFloatAsState(
        targetValue = if (pressionado) 0.98f else 1f,
        animationSpec = tween(durationMillis = if (pressionado) 90 else 180),
        label = "escala-primario",
    )
    val e = entrada.value
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = e
                translationY = (1f - e) * 10.dp.toPx()
                scaleX = 0.98f + 0.02f * e
                scaleY = 0.98f + 0.02f * e
            }
            .graphicsLayer { scaleX = escala; scaleY = escala }
            .heightIn(min = 92.dp)
            .background(SITE_CARD_BG, forma)
            .border(1.dp, Color(0xFF3A3A3A), forma)
            .clickable(interactionSource = interacao, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(Color(0xFF1A1A1A), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center,
        ) {
            IconeLiveAnimado(icone, pressionado, tamanho = 28.dp)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = SiteBodyStrong.copy(fontSize = 16.sp, lineHeight = 20.sp))
            Text(descricao, style = SiteMicro, color = SITE_MUTED, maxLines = 2)
        }
        Icon(Lucide.ChevronRight, contentDescription = null, tint = SITE_FOREGROUND, modifier = Modifier.size(18.dp))
    }
}

/**
 * Linha secundária do hub: ícone animado, título, descrição e badge opcional.
 */
@Composable
private fun LiveMenuLinha(
    label: String,
    indice: Int,
    icone: IconeLive,
    descricao: String,
    badge: String? = null,
    onClick: () -> Unit,
) {
    val forma = RoundedCornerShape(14.dp)
    val interacao = remember { MutableInteractionSource() }
    val pressionado by interacao.collectIsPressedAsState()
    val entrada = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(indice * 70L)
        entrada.animateTo(1f, tween(durationMillis = 500, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)))
    }
    val escala by animateFloatAsState(
        targetValue = if (pressionado) 0.98f else 1f,
        animationSpec = tween(durationMillis = if (pressionado) 90 else 180),
        label = "escala-linha",
    )
    val e = entrada.value
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = e
                translationY = (1f - e) * 10.dp.toPx()
                scaleX = 0.98f + 0.02f * e
                scaleY = 0.98f + 0.02f * e
            }
            .graphicsLayer { scaleX = escala; scaleY = escala }
            .heightIn(min = 68.dp)
            .background(SITE_CARD_BG, forma)
            .border(1.dp, SITE_CARD_BORDER, forma)
            .clickable(interactionSource = interacao, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .background(Color(0xFF1A1A1A), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            IconeLiveAnimado(icone, pressionado, tamanho = 24.dp)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(label, style = SiteBodyStrong)
                if (badge != null) {
                    Text(
                        badge,
                        style = SiteMicro.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFFBBF24),
                        modifier = Modifier
                            .background(Color(0x26FBBF24), RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Text(descricao, style = SiteMicro, color = SITE_MUTED, maxLines = 1)
        }
        Icon(Lucide.ChevronRight, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(16.dp))
    }
}

/** Ícone com os movimentos do site ao tocar: carteira sobe e gira, medidor gira o ponteiro, ajustes deslizam. */
@Composable
private fun IconeLiveAnimado(icone: IconeLive, pressionado: Boolean, tamanho: Dp = 24.dp) {
    val cor = SITE_FOREGROUND.copy(alpha = 0.9f)
    when (icone) {
        IconeLive.Investir -> {
            val p by animateFloatAsState(
                targetValue = if (pressionado) 1f else 0f,
                animationSpec = tween(durationMillis = 420),
                label = "investir",
            )
            val pico = if (p < 0.5f) p / 0.5f else (1f - p) / 0.5f
            Icon(
                Lucide.TrendingUp,
                contentDescription = null,
                tint = cor,
                modifier = Modifier
                    .size(tamanho)
                    .graphicsLayer {
                        translationY = -2.5f * pico * (tamanho.toPx() / 24f)
                        translationX = 2f * pico * (tamanho.toPx() / 24f)
                        scaleX = 1f + 0.06f * pico
                        scaleY = 1f + 0.06f * pico
                    },
            )
        }
        IconeLive.Carteira -> {
            val p by animateFloatAsState(
                targetValue = if (pressionado) 1f else 0f,
                animationSpec = tween(durationMillis = 550),
                label = "carteira",
            )
            // Sobe 3 unidades e gira -4° no meio do movimento (0,45 do tempo) e volta ao repouso.
            val pico = if (p < 0.45f) p / 0.45f else (1f - p) / 0.55f
            Icon(
                Lucide.Wallet,
                contentDescription = null,
                tint = cor,
                modifier = Modifier
                    .size(tamanho)
                    .graphicsLayer {
                        translationY = -3f * pico * (44.dp.toPx() / 24f)
                        rotationZ = -4f * pico
                    },
            )
        }
        IconeLive.Simulador -> {
            val p by animateFloatAsState(
                targetValue = if (pressionado) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.67f, stiffness = 160f),
                label = "medidor",
            )
            Box(modifier = Modifier.size(tamanho)) {
                Icon(LiveIcons.MedidorArco, contentDescription = null, tint = cor, modifier = Modifier.size(tamanho))
                Icon(
                    LiveIcons.MedidorPonteiro,
                    contentDescription = null,
                    tint = cor,
                    modifier = Modifier
                        .size(tamanho)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(14f / 24f, 0.5f)
                            val u = tamanho.toPx() / 24f
                            translationX = 0.5f * u * p
                            translationY = 3f * u * p
                            rotationZ = 72f * p
                        },
                )
            }
        }
        IconeLive.Rebalancear -> {
            val p by animateFloatAsState(
                targetValue = if (pressionado) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.95f, stiffness = 100f),
                label = "ajustes",
            )
            Canvas(modifier = Modifier.size(tamanho)) {
                val u = size.width / 24f
                val espessura = 2f * u
                // Linhas horizontais: (x1 em repouso, x2 em repouso, x1 tocado, x2 tocado, y).
                val horizontais = listOf(
                    floatArrayOf(21f, 14f, 21f, 10f, 4f),
                    floatArrayOf(10f, 3f, 5f, 3f, 4f),
                    floatArrayOf(21f, 12f, 21f, 18f, 12f),
                    floatArrayOf(8f, 3f, 13f, 3f, 12f),
                    floatArrayOf(3f, 12f, 3f, 4f, 20f),
                    floatArrayOf(16f, 21f, 8f, 21f, 20f),
                )
                for (l in horizontais) {
                    val x1 = l[0] + (l[2] - l[0]) * p
                    val x2 = l[1] + (l[3] - l[1]) * p
                    drawLine(cor, Offset(x1 * u, l[4] * u), Offset(x2 * u, l[4] * u), strokeWidth = espessura, cap = StrokeCap.Round)
                }
                // Alças verticais: (x em repouso, x tocado, y1, y2).
                val alcas = listOf(
                    floatArrayOf(14f, 9f, 2f, 6f),
                    floatArrayOf(8f, 14f, 10f, 14f),
                    floatArrayOf(16f, 8f, 18f, 22f),
                )
                for (a in alcas) {
                    val x = a[0] + (a[1] - a[0]) * p
                    drawLine(cor, Offset(x * u, a[2] * u), Offset(x * u, a[3] * u), strokeWidth = espessura, cap = StrokeCap.Round)
                }
            }
        }
    }
}

/** Aviso enquanto uma seção da Live ainda não tem a versão do app. */
@Composable
fun LiveEmBreve(titulo: String) {
    SiteCard(modifier = Modifier.fillMaxWidth(), padding = 24.dp) {
        Text(titulo, style = SiteCardTitle)
        Text(
            "Esta seção ainda não está no app. Use o site para essa parte.",
            style = SiteSub,
            color = SITE_MUTED,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** Caixinhas da Carteira: Turbo, Emergência e Bolsa — valor + peso no patrimônio. */
@Composable
fun LiveCaixinhas(caixinhas: Caixinhas, onNova: () -> Unit = {}, onSelecionar: (String) -> Unit) {
    val total = caixinhas.patrimonio
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("CAIXINHAS", style = SiteLabel, color = SITE_MUTED)
        CaixinhaLinha(
            titulo = "Turbo",
            subtitulo = buildString {
                append("${caixinhas.contasTurbo} conta${if (caixinhas.contasTurbo != 1) "s" else ""}")
                if (total > 0) append(" · ${pesoCaixinha(caixinhas.turbo, total)}")
            },
            valor = caixinhas.turbo,
            icone = Lucide.Zap,
            onClick = { onSelecionar("turbo") },
        )
        CaixinhaLinha(
            titulo = "Emergência",
            subtitulo = buildString {
                append("${caixinhas.contasEmergencia} conta${if (caixinhas.contasEmergencia != 1) "s" else ""}")
                if (total > 0) append(" · ${pesoCaixinha(caixinhas.emergencia, total)}")
            },
            valor = caixinhas.emergencia,
            icone = Lucide.Shield,
            onClick = { onSelecionar("emergencia") },
        )
        CaixinhaLinha(
            titulo = "Bolsa e renda fixa",
            subtitulo = buildString {
                append("${caixinhas.ativosInvestimentos} ativo${if (caixinhas.ativosInvestimentos != 1) "s" else ""}")
                if (total > 0) append(" · ${pesoCaixinha(caixinhas.investimentos, total)}")
            },
            valor = caixinhas.investimentos,
            icone = Lucide.Landmark,
            onClick = { onSelecionar("investimentos") },
        )
        val forma = RoundedCornerShape(14.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .border(1.dp, SITE_CARD_BORDER, forma)
                .clickable(onClick = onNova)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(Lucide.Plus, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Nova caixinha", style = SiteSub.copy(fontWeight = FontWeight.Bold), color = SITE_MUTED)
        }
    }
}

/** Painel de tela cheia da Live: o próprio painel traz o link "← Início" para voltar. */
@Composable
fun PainelTelaCheia(onFechar: () -> Unit, conteudo: @Composable () -> Unit) {
    Dialog(onDismissRequest = onFechar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize().background(SITE_BACKGROUND).padding(top = 24.dp)) { conteudo() }
    }
}

/** Atalhos Planejamento e Parcelamentos: grade de 2 colunas com borda fina, como no site. */
@Composable
fun LiveAtalhos(onPlanejamento: () -> Unit, onParcelamentos: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LiveAtalho("Planejamento", Lucide.CalendarRange, Modifier.weight(1f), onPlanejamento)
        LiveAtalho("Parcelamentos", Lucide.Layers, Modifier.weight(1f), onParcelamentos)
    }
}

@Composable
private fun LiveAtalho(label: String, icone: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val forma = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .background(SITE_CARD_BG, forma)
            .border(1.dp, SITE_CARD_BORDER, forma)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icone, contentDescription = null, tint = SITE_FOREGROUND.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
        Text(label, style = SiteSub.copy(fontWeight = FontWeight.SemiBold), color = SITE_FOREGROUND, maxLines = 1)
    }
}

/** Ajusta o saldo em conta para `novo`, lançando a diferença com a mesma descrição do site. Cria a conta se faltar. */
fun MuvoApi.ajustarSaldoEmConta(novo: Double) {
    var contas = investmentAccounts()
    var caixa = contas.firstOrNull { isCashAccountName(it.name) }
    if (caixa == null) {
        createInvestmentAccount("Saldo em Conta", "Carteira")
        contas = investmentAccounts()
        caixa = contas.firstOrNull { isCashAccountName(it.name) }
            ?: throw IllegalStateException("Não foi possível criar a conta Saldo em Conta.")
    }
    val investimentos = investments()
    val atual = if (caixa.isTurbo) caixa.currentBalance else accountBalance(investimentos, caixa.id)
    val delta = kotlin.math.floor((novo - atual) * 100 + 0.5) / 100.0
    if (kotlin.math.abs(delta) < 0.005) return
    addInvestment(
        caixa.id,
        if (delta > 0) "deposito" else "retirada",
        kotlin.math.abs(delta),
        "Ajuste de saldo via Live",
        com.muvo.app.tempo.LocalDate.now().toString(),
    )
}

/** Linha "Últimas movimentações" da Carteira. */
@Composable
fun LinhaMovimentacoes(total: Int, onClick: () -> Unit) {
    val forma = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .background(SITE_CARD_BG, forma)
            .border(1.dp, SITE_CARD_BORDER, forma)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Lucide.Receipt, contentDescription = null, tint = SITE_FOREGROUND, modifier = Modifier.size(18.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Movimentações", style = SiteBodyStrong)
            Text(
                if (total == 0) "Nenhum lançamento ainda" else "$total lançamento${if (total != 1) "s" else ""}",
                style = SiteMicro,
                color = SITE_MUTED,
            )
        }
        Icon(Lucide.ChevronRight, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(16.dp))
    }
}

/** Link "← Carteira" para sair de uma subpágina da Carteira (Catálogo ou Lançamentos). */
@Composable
fun LinkVoltarCarteira(onClick: () -> Unit) {
    Text(
        "← Carteira",
        style = SiteSub,
        color = SITE_MUTED,
        modifier = Modifier.clickable(onClick = onClick).padding(vertical = 4.dp),
    )
}

/** Uma linha da tela Rebalancear: alocação atual, alvo e descrição. */
data class RecomendacaoAlocacao(
    val id: String,
    val rotulo: String,
    val atual: Double,
    val ideal: Int,
    val descricao: String,
    /** Destino do botão "Investir em ...": "fiis", "acoes" ou "turbo". */
    val acao: String,
)

/** Rebalancear da Live (alocação atual vs. referência), com a mesma regra de tolerância de 2 pontos do site. */
@Composable
fun LiveRebalancear(
    recs: List<RecomendacaoAlocacao>,
    foraReferencia: Double,
    onVoltar: () -> Unit,
    onInvestir: (String) -> Unit,
) {
    val tolerancia = 2.0
    val statusPorRec = recs.map { r ->
        val falta = r.ideal - r.atual
        when {
            falta > tolerancia -> "falta"
            falta < -tolerancia -> "excede"
            else -> "ok"
        }
    }
    val noAlvo = statusPorRec.count { it == "ok" }
    val fora = recs.size - noAlvo

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(top = 4.dp, end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Rebalancear", style = SiteHeading)
                Text("Compare sua alocação com a referência.", style = SiteBody, color = SITE_MUTED)
            }
            Box(
                modifier = Modifier.size(44.dp).clickable(onClick = onVoltar),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Lucide.X, contentDescription = "Voltar", tint = SITE_MUTED, modifier = Modifier.size(20.dp))
            }
        }

        ResumoTituloAplicacao(
            nome = if (fora == 0) "Alocação no alvo" else "$fora classe${if (fora == 1) "" else "s"} fora da referência",
            taxa = "$noAlvo de ${recs.size} no alvo",
            detalhe = if (foraReferencia >= 1) {
                "Saldo em conta e Emergência somam ${foraReferencia.roundToInt()}% e ficam fora da referência."
            } else {
                "Referência: FIIs 40% · Turbo e renda fixa 30% · ações 30%."
            },
            destaqueVerde = fora == 0,
        )

        GrupoListaInvestir("ALOCAÇÃO") {
            recs.forEachIndexed { index, r ->
                val status = statusPorRec[index]
                val pontos = kotlin.math.abs(r.ideal - r.atual).roundToInt()
                val corBarra = when (r.id) {
                    "fii" -> Color(0xFF14B8A6)
                    "turbo" -> Color(0xFFF5C425)
                    else -> Color(0xFF38BDF8)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(r.rotulo, style = SiteBodyStrong, maxLines = 1)
                            Text(r.descricao, style = SiteMicro, color = SITE_MUTED, maxLines = 1)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${r.atual.roundToInt()}%", style = SiteNumberMd)
                            Text("alvo ${r.ideal}%", style = SiteMicro, color = SITE_MUTED)
                        }
                    }
                    Canvas(modifier = Modifier.fillMaxWidth().height(14.dp)) {
                        val altura = 8.dp.toPx()
                        val topo = (size.height - altura) / 2
                        drawRoundRect(
                            color = Color(0xFF1F1F1F),
                            topLeft = Offset(0f, topo),
                            size = Size(size.width, altura),
                            cornerRadius = CornerRadius(altura / 2),
                        )
                        val larguraAtual = size.width * (r.atual.coerceIn(0.0, 100.0) / 100).toFloat()
                        drawRoundRect(
                            color = corBarra,
                            topLeft = Offset(0f, topo),
                            size = Size(larguraAtual, altura),
                            cornerRadius = CornerRadius(altura / 2),
                        )
                        val x = size.width * (r.ideal.coerceIn(0, 100) / 100f)
                        drawRoundRect(
                            color = SITE_FOREGROUND,
                            topLeft = Offset(x - 1.dp.toPx(), 0f),
                            size = Size(2.dp.toPx(), size.height),
                            cornerRadius = CornerRadius(1.dp.toPx()),
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        when (status) {
                            "ok" -> Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Lucide.Check, contentDescription = null, tint = SITE_GREEN_400, modifier = Modifier.size(14.dp))
                                Text("No alvo", style = SiteMicro.copy(fontWeight = FontWeight.Bold), color = SITE_GREEN_400)
                            }
                            "falta" -> Text(
                                "Faltam $pontos pontos",
                                style = SiteMicro.copy(fontWeight = FontWeight.Bold),
                                color = SITE_FOREGROUND,
                                modifier = Modifier.weight(1f),
                            )
                            else -> Text(
                                "$pontos pontos acima",
                                style = SiteMicro.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFFBBF24),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (status == "falta") {
                            Text(
                                "Aplicar",
                                style = SiteMicro.copy(fontWeight = FontWeight.Bold),
                                color = SITE_FOREGROUND,
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, SITE_CARD_BORDER, CircleShape)
                                    .clickable { onInvestir(r.acao) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                if (index < recs.lastIndex) DivisorListaInvestir()
            }
        }

        Text(
            "A marca branca na barra é o alvo. Ajuste aos poucos — sem precisar zerar a diferença de uma vez.",
            style = SiteMicro,
            color = SITE_MUTED,
        )
    }
}

/** Cabeçalho de uma caixinha: volta para "Caixinhas", título, subtítulo e total (SubPageHeader do site). */
@Composable
fun LiveCabecalhoCaixinha(voltarLabel: String, titulo: String, subtitulo: String, total: Double, onVoltar: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "← $voltarLabel",
            style = SiteSub,
            color = SITE_MUTED,
            modifier = Modifier.clickable(onClick = onVoltar).padding(vertical = 4.dp),
        )
        Text(titulo, style = SiteHeading)
        Text(subtitulo, style = SiteSub, color = SITE_MUTED)
        Text(moeda(total), style = SiteNumberXl.copy(fontSize = 28.sp, lineHeight = 32.sp))
    }
}

@Composable
fun CaixinhaLinha(titulo: String, subtitulo: String, valor: Double, icone: ImageVector, onClick: () -> Unit) {
    val forma = RoundedCornerShape(14.dp)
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
            Icon(icone, contentDescription = null, tint = SITE_FOREGROUND, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titulo, style = SiteBodyStrong, maxLines = 1)
            Text(subtitulo, style = SiteMicro, color = SITE_MUTED, maxLines = 1)
        }
        Text(moeda(valor), style = SiteNumberMd)
        Icon(Lucide.ChevronRight, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(16.dp))
    }
}
