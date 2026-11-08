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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

/** Menu da Live: três tiles centralizados, como o menu do site no celular. */
@Composable
fun LiveMenu(onSelect: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        LiveMenuTile("Carteira", Lucide.Wallet) { onSelect("investimentos") }
        LiveMenuTile("Rebalancear", Lucide.SlidersHorizontal) { onSelect("rebalancear") }
        LiveMenuTile("Simulador", Lucide.Gauge) { onSelect("simular") }
    }
}

@Composable
private fun LiveMenuTile(label: String, icone: ImageVector, onClick: () -> Unit) {
    val forma = RoundedCornerShape(24.dp)
    // Medidas do `.l3d` no celular (até 640px): cartão de 108dp, ícone de 44px, borda foreground 14% sobre border,
    // espaço de 0.65rem entre cartão e rótulo e padding de 0.5rem em cima e 0.25rem embaixo.
    Column(
        modifier = Modifier.clickable(onClick = onClick).padding(top = 8.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(108.dp)
                .background(SITE_CARD_BG, forma)
                .border(1.dp, Color(0xFF434343), forma),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icone, contentDescription = null, tint = SITE_FOREGROUND.copy(alpha = 0.9f), modifier = Modifier.size(44.dp))
        }
        Text(label, style = SiteBodyStrong.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = SITE_MUTED, textAlign = TextAlign.Center)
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

/** Resumo da Live: patrimônio, investido e em conta (com Ajustar), como o topo da Live no site. */
@Composable
fun LiveResumo(caixinhas: Caixinhas, onAjustar: () -> Unit) {
    val investido = (caixinhas.patrimonio - caixinhas.emConta).coerceAtLeast(0.0)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("PATRIMÔNIO", style = SiteLabel, color = SITE_MUTED)
            Text(moeda(caixinhas.patrimonio), style = SiteNumberXl.copy(fontSize = 28.sp, lineHeight = 32.sp))
        }

        SiteCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
            LinhaValor("Investido", moeda(investido))
            LinhaDivisor()
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Em conta", style = SiteBody, color = SITE_MUTED, modifier = Modifier.weight(1f))
                Text(moeda(caixinhas.emConta), style = SiteBodyStrong)
                Row(
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .heightIn(min = 44.dp)
                        .clickable(onClick = onAjustar)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Lucide.Pencil, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(14.dp))
                    Text(if (caixinhas.emConta > 0) "Ajustar" else "Informar", style = SiteSub.copy(fontWeight = FontWeight.Bold), color = SITE_MUTED)
                }
            }
        }
    }
}

/** Caixinhas da Carteira: Turbo, Emergência e Bolsa e renda fixa. */
@Composable
fun LiveCaixinhas(caixinhas: Caixinhas, onNova: () -> Unit = {}, onSelecionar: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("CAIXINHAS", style = SiteLabel, color = SITE_MUTED)
        CaixinhaLinha(
            titulo = "Turbo",
            subtitulo = "${caixinhas.contasTurbo} conta${if (caixinhas.contasTurbo != 1) "s" else ""}",
            valor = caixinhas.turbo,
            icone = Lucide.Zap,
            onClick = { onSelecionar("turbo") },
        )
        CaixinhaLinha(
            titulo = "Emergência",
            subtitulo = "${caixinhas.contasEmergencia} conta${if (caixinhas.contasEmergencia != 1) "s" else ""}",
            valor = caixinhas.emergencia,
            icone = Lucide.Shield,
            onClick = { onSelecionar("emergencia") },
        )
        CaixinhaLinha(
            titulo = "Bolsa e renda fixa",
            subtitulo = "${caixinhas.ativosInvestimentos} ativo${if (caixinhas.ativosInvestimentos != 1) "s" else ""}",
            valor = caixinhas.investimentos,
            icone = Lucide.Landmark,
            onClick = { onSelecionar("investimentos") },
        )
        // Nova caixinha: botão tracejado no fim da lista, como no site (botão dashed).
        val forma = RoundedCornerShape(12.dp)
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
    val delta = Math.round((novo - atual) * 100) / 100.0
    if (kotlin.math.abs(delta) < 0.005) return
    addInvestment(
        caixa.id,
        if (delta > 0) "deposito" else "retirada",
        kotlin.math.abs(delta),
        "Ajuste de saldo via Live",
        java.time.LocalDate.now().toString(),
    )
}

@Composable
private fun LinhaValor(rotulo: String, valor: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(rotulo, style = SiteBody, color = SITE_MUTED, modifier = Modifier.weight(1f))
        Text(valor, style = SiteBodyStrong)
    }
}

@Composable
private fun LinhaDivisor() {
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SITE_CARD_BORDER))
}

/** Linha de caixinha, como CaixinhaRow do site: ícone em círculo, nome, subtítulo e valor. */
/** Linha "Últimas movimentações" da Carteira: ícone de recibo, título, contagem e chevron (ROW do site). */
@Composable
fun LinhaMovimentacoes(total: Int, onClick: () -> Unit) {
    val forma = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SITE_CARD_BG, forma)
            .border(1.dp, SITE_CARD_BORDER, forma)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Lucide.Receipt, contentDescription = null, tint = SITE_FOREGROUND.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text("Últimas movimentações", style = SiteBody, fontWeight = FontWeight.SemiBold)
            Text(
                if (total == 0) "Nenhuma ainda · toque para ver" else "$total lançamento${if (total != 1) "s" else ""} · toque para ver",
                style = SiteMicro,
                color = SITE_MUTED,
            )
        }
        Icon(Lucide.ChevronRight, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(14.dp))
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
fun LiveRebalancear(recs: List<RecomendacaoAlocacao>, foraReferencia: Double, onInvestir: (String) -> Unit) {
    val tolerancia = 2.0
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            "ALOCAÇÃO ATUAL VS. REFERÊNCIA",
            style = SiteLabel,
            color = SITE_MUTED,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        SiteCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                recs.forEach { r ->
                    val falta = r.ideal - r.atual
                    val status = when {
                        falta > tolerancia -> "falta"
                        falta < -tolerancia -> "excede"
                        else -> "ok"
                    }
                    val pontos = kotlin.math.abs(falta).roundToInt()
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(r.rotulo, style = SiteBodyStrong, maxLines = 1, modifier = Modifier.weight(1f))
                            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                color = SITE_FOREGROUND.copy(alpha = 0.8f),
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
                            Text(r.descricao, style = SiteMicro, color = SITE_MUTED, modifier = Modifier.weight(1f))
                            when (status) {
                                "ok" -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Lucide.Check, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(14.dp))
                                    Text("No alvo", style = SiteMicro.copy(fontWeight = FontWeight.Bold), color = Color(0xFF34D399))
                                }
                                "falta" -> Text("Faltam $pontos pontos", style = SiteMicro.copy(fontWeight = FontWeight.Bold), color = SITE_FOREGROUND.copy(alpha = 0.8f))
                                else -> Text("$pontos pontos acima", style = SiteMicro.copy(fontWeight = FontWeight.Bold), color = Color(0xFFFBBF24))
                            }
                        }
                        if (status == "falta") {
                            SitePillButton("Investir em ${r.rotulo}", onClick = { onInvestir(r.acao) }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
        val texto = buildString {
            append("Referência: fundos imobiliários 40% · Turbo e renda fixa 30% · ações 30% do patrimônio.")
            if (foraReferencia >= 1) {
                append(" Saldo em conta e Emergência somam ${foraReferencia.roundToInt()}% e ficam fora da referência.")
            }
        }
        Text(texto, style = SiteMicro, color = SITE_MUTED, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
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
    val forma = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SITE_CARD_BG, forma)
            .border(1.dp, SITE_CARD_BORDER, forma)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier.size(36.dp).background(Color(0xFF1F1F1F), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icone, contentDescription = null, tint = SITE_FOREGROUND.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(titulo, style = SiteBody, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(subtitulo, style = SiteMicro, color = SITE_MUTED, maxLines = 1)
        }
        Text(moeda(valor), style = SiteNumberMd)
        Icon(Lucide.ChevronRight, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(14.dp))
    }
}
