package com.muvo.app.ui

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muvo.app.data.Installment
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.PlanItem
import com.muvo.app.data.installments
import com.muvo.app.ui.icons.Lucide
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val PT_BR_LOCALE = Locale("pt", "BR")

/** Link "← Início" do topo dos painéis (BackLink do site). */
@Composable
private fun LinkInicio(onVoltar: () -> Unit) {
    Row(
        modifier = Modifier.clickable(onClick = onVoltar).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(Lucide.ChevronLeft, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(16.dp))
        Text("Início", style = SiteSub.copy(fontWeight = FontWeight.SemiBold), color = SITE_MUTED)
    }
}

/** Título do painel: ícone de 16dp e nome em negrito, como `PanelShell` do site. */
@Composable
private fun TituloPainel(titulo: String, icone: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icone, contentDescription = null, tint = SITE_FOREGROUND.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
        Text(titulo, style = SiteBodyStrong.copy(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold))
    }
}

/** Navegação de mês (`MonthNav` do site): borda fina, setas de 44dp e nome do mês em maiúsculas iniciais. */
@Composable
private fun NavegacaoMes(mes: YearMonth, onMudar: (YearMonth) -> Unit) {
    val forma = RoundedCornerShape(12.dp)
    val nome = mes.format(DateTimeFormatter.ofPattern("MMMM yyyy", PT_BR_LOCALE))
        .replaceFirstChar { it.titlecase(PT_BR_LOCALE) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SITE_CARD_BG, forma)
            .border(1.dp, SITE_CARD_BORDER, forma)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(modifier = Modifier.size(44.dp).clickable { onMudar(mes.minusMonths(1)) }, contentAlignment = Alignment.Center) {
            Icon(Lucide.ChevronLeft, contentDescription = "Mês anterior", tint = SITE_MUTED, modifier = Modifier.size(16.dp))
        }
        Text(nome, style = SiteBodyStrong, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        Box(modifier = Modifier.size(44.dp).clickable { onMudar(mes.plusMonths(1)) }, contentAlignment = Alignment.Center) {
            Icon(Lucide.ChevronRight, contentDescription = "Próximo mês", tint = SITE_MUTED, modifier = Modifier.size(16.dp))
        }
    }
}

/** Caixa de estatística (`StatBox` do site): rótulo em maiúsculas e valor em Funnel Display. */
@Composable
private fun CaixaEstatistica(rotulo: String, valor: String, cor: androidx.compose.ui.graphics.Color?, modifier: Modifier) {
    val forma = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .background(Color(0x661F1F1F), forma)
            .border(1.dp, SITE_CARD_BORDER, forma)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(rotulo.uppercase(), style = SiteLabel, color = SITE_MUTED)
        Text(valor, style = SiteNumberMd.copy(fontSize = 16.sp, lineHeight = 20.sp), color = cor ?: SITE_FOREGROUND)
    }
}

@Composable
private fun CartaoSite(conteudo: @Composable () -> Unit) {
    val forma = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SITE_CARD_BG, forma)
            .border(1.dp, SITE_CARD_BORDER, forma)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        conteudo()
    }
}

@Composable
private fun PlaceholderCarregando() {
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
    }
}

@Composable
private fun ErroCarregar(onTentar: () -> Unit) {
    CartaoSite {
        Text("Não foi possível carregar os dados.", style = SiteBodyStrong, color = SITE_DESTRUCTIVE, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .border(1.dp, SITE_CARD_BORDER, RoundedCornerShape(12.dp))
                .clickable(onClick = onTentar),
            contentAlignment = Alignment.Center,
        ) {
            Text("Tentar de novo", style = SiteBodyStrong, color = SITE_FOREGROUND)
        }
    }
}

/** Painel Planejamento da Live (`PlanejamentoPanel` do site). */
@Composable
fun PainelPlanejamentoLive(api: MuvoApi, onVoltar: () -> Unit) {
    var mes by remember { mutableStateOf(YearMonth.now()) }
    var carregando by remember { mutableStateOf(true) }
    var erro by remember { mutableStateOf(false) }
    var recarregar by remember { mutableIntStateOf(0) }
    var salario by remember { mutableStateOf(0.0) }
    var itens by remember { mutableStateOf<List<PlanItem>>(emptyList()) }

    LaunchedEffect(mes, recarregar) {
        carregando = true
        erro = false
        try {
            val dados = withContext(Dispatchers.IO) { api.planSalary(mes.toString()) to api.planItems(mes.toString()) }
            salario = dados.first
            itens = dados.second
        } catch (e: Exception) {
            erro = true
        } finally {
            carregando = false
        }
    }

    val planejado = itens.sumOf { it.planned }
    val realizado = itens.sumOf { it.actual }
    val sobra = salario - planejado

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LinkInicio(onVoltar)
        TituloPainel("Planejamento", Lucide.CalendarRange)
        NavegacaoMes(mes) { mes = it }

        when {
            carregando -> PlaceholderCarregando()
            erro -> ErroCarregar { recarregar += 1 }
            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CaixaEstatistica("Renda do mês", moeda(salario), null, Modifier.weight(1f))
                        CaixaEstatistica(
                            "Sobra planejada",
                            (if (sobra < 0) "− " else "") + moeda(kotlin.math.abs(sobra)),
                            if (sobra < 0) SITE_DESTRUCTIVE else null,
                            Modifier.weight(1f),
                        )
                    }
                    CartaoSite {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Planejado · Realizado", style = SiteSub, color = SITE_MUTED)
                            Text("${moeda(planejado)} · ${moeda(realizado)}", style = SiteBodyStrong)
                        }
                    }
                    if (itens.isEmpty()) {
                        Text(
                            "Nenhum item neste mês.",
                            style = SiteBody,
                            color = SITE_MUTED,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        )
                    } else {
                        val forma = RoundedCornerShape(12.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SITE_CARD_BG, forma)
                                .border(1.dp, SITE_CARD_BORDER, forma),
                        ) {
                            itens.take(30).forEachIndexed { i, item ->
                                if (i > 0) Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SITE_CARD_BORDER))
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, style = SiteBody.copy(fontSize = 13.sp, lineHeight = 18.sp), fontWeight = FontWeight.SemiBold, maxLines = 1)
                                        Text(item.type, style = SiteMicro, color = SITE_MUTED)
                                    }
                                    val valor = if (item.actual != 0.0) item.actual else item.planned
                                    Text(moeda(valor), style = SiteNumberMd.copy(fontSize = 13.sp, lineHeight = 18.sp))
                                }
                            }
                        }
                        if (itens.size > 30) {
                            Text(
                                "Mostrando 30 de ${itens.size} itens. Veja todos em Planejamento.",
                                style = SiteMicro,
                                color = SITE_MUTED,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Painel Parcelamentos da Live (`ParcelamentosPanel` do site). */
@Composable
fun PainelParcelamentosLive(api: MuvoApi, onVoltar: () -> Unit) {
    var carregando by remember { mutableStateOf(true) }
    var erro by remember { mutableStateOf(false) }
    var recarregar by remember { mutableIntStateOf(0) }
    var planos by remember { mutableStateOf<List<Installment>>(emptyList()) }

    LaunchedEffect(recarregar) {
        carregando = true
        erro = false
        try {
            planos = withContext(Dispatchers.IO) { api.installments() }
        } catch (e: Exception) {
            erro = true
        } finally {
            carregando = false
        }
    }

    val ativos = planos.filter { it.paidInstallments < it.installments }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LinkInicio(onVoltar)
        TituloPainel("Parcelamentos", Lucide.Layers)

        when {
            carregando -> PlaceholderCarregando()
            erro -> ErroCarregar { recarregar += 1 }
            ativos.isEmpty() -> Text(
                "Nenhum parcelamento ativo.",
                style = SiteBody,
                color = SITE_MUTED,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
            )
            else -> {
                val emAberto = ativos.sumOf { (it.totalAmount / it.installments) * (it.installments - it.paidInstallments) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CartaoSite {
                        Text("EM ABERTO NO TOTAL", style = SiteLabel, color = SITE_MUTED)
                        Text(moeda(emAberto), style = SiteNumberXl)
                    }
                    ativos.forEach { p ->
                        val parcela = p.totalAmount / p.installments
                        val restantes = p.installments - p.paidInstallments
                        val pct = (p.paidInstallments.toDouble() / p.installments).coerceIn(0.0, 1.0)
                        CartaoSite {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(p.description, style = SiteBody.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                                Text(moeda(parcela) + "/mês", style = SiteNumberMd.copy(fontSize = 14.sp, lineHeight = 18.sp))
                            }
                            LinearProgressIndicator(
                                progress = { pct.toFloat() },
                                modifier = Modifier.fillMaxWidth().height(6.dp),
                                color = SITE_FOREGROUND.copy(alpha = 0.8f),
                                trackColor = Color(0xFF1F1F1F),
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${p.paidInstallments} de ${p.installments} pagas", style = SiteMicro, color = SITE_MUTED)
                                Text("Em aberto: ${moeda(parcela * restantes)}", style = SiteMicro, color = SITE_MUTED)
                            }
                        }
                    }
                }
            }
        }
    }
}
