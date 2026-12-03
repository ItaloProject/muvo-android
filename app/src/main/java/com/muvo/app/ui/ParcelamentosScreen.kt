package com.muvo.app.ui

import com.muvo.app.ui.icons.Lucide
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.muvo.app.data.Installment
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.PlanGroup
import com.muvo.app.data.addInstallment
import com.muvo.app.data.deleteInstallment
import com.muvo.app.data.installments
import com.muvo.app.data.planGroups
import com.muvo.app.data.setInstallmentPaid
import com.muvo.app.data.vincularParcelamentoAoPlano
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

private val EMERALD_500 = Color(0xFF10B981)
private val EMERALD_400 = Color(0xFF34D399)
private val DATA_ISO = Regex("""\d{4}-\d{2}-\d{2}""")

/**
 * Parcelamentos com registro claro por mês e vínculo opcional com grupos do Plano.
 * Em vez de +/−, o usuário marca "Marcar [mês] como pago" e vê o histórico "Mês X pago".
 */
@Composable
fun ParcelamentosScreen(api: MuvoApi, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var erroSalvar by remember { mutableStateOf<String?>(null) }
    var lista by remember { mutableStateOf<List<Installment>>(emptyList()) }
    var grupos by remember { mutableStateOf<List<PlanGroup>>(emptyList()) }
    var reloadTick by remember { mutableIntStateOf(0) }
    var novo by remember { mutableStateOf(false) }
    var vincular by remember { mutableStateOf<Installment?>(null) }
    var excluir by remember { mutableStateOf<Installment?>(null) }
    var expandido by remember { mutableStateOf<Set<String>>(emptySet()) }
    var feedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(reloadTick) {
        try {
            lista = withContext(Dispatchers.IO) { api.installments() }
            // Os grupos do Plano são opcionais aqui: sem eles só some a escolha de grupo.
            grupos = withContext(Dispatchers.IO) { runCatching { api.planGroups() }.getOrDefault(emptyList()) }
            error = null
        } catch (e: Exception) {
            error = e.message ?: "Não foi possível carregar os parcelamentos."
        } finally {
            loading = false
        }
    }

    fun atualizarLocal(id: String, pagas: Int) {
        lista = lista.map { if (it.id == id) it.copy(paidInstallments = pagas.coerceIn(0, it.installments)) else it }
    }

    fun submit(optimistic: (() -> Unit)? = null, recarregarEmSucesso: Boolean = false, block: () -> Unit) {
        optimistic?.invoke()
        scope.launch {
            try {
                withContext(Dispatchers.IO) { block() }
                erroSalvar = null
                if (recarregarEmSucesso) reloadTick += 1
            } catch (e: Exception) {
                erroSalvar = e.message ?: "Erro ao salvar. Tente de novo."
                feedback = null
                reloadTick += 1
            }
        }
    }

    val ativos = lista.filter { !it.finished }
    val emAberto = ativos.sumOf { it.installmentValue * it.remaining }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Parcelamentos", style = SiteHeading, modifier = Modifier.weight(1f))
                TextButton(onClick = onClose) { Text("Fechar") }
            }
        }

        (erroSalvar ?: error)?.let { message ->
            item { Text(message, color = SITE_DESTRUCTIVE, style = SiteSub) }
        }

        feedback?.let { msg ->
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(EMERALD_500.copy(alpha = 0.12f))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Lucide.Check, contentDescription = null, tint = EMERALD_400, modifier = Modifier.size(18.dp))
                    Text(msg, style = SiteBodyStrong, color = EMERALD_400, modifier = Modifier.weight(1f))
                }
            }
        }

        if (!loading && lista.isNotEmpty()) {
            item {
                SiteCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                    Text("EM ABERTO", style = SiteLabel, color = SITE_MUTED)
                    Text(moeda(emAberto), style = SiteNumberXl, modifier = Modifier.padding(top = 6.dp))
                    Text(
                        if (ativos.isEmpty()) "Todos quitados"
                        else "${ativos.size} ativo${if (ativos.size == 1) "" else "s"} · ${lista.size} no total",
                        style = SiteMicro,
                        color = SITE_MUTED,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }

        item {
            Button(onClick = { novo = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Lucide.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Novo parcelamento", modifier = Modifier.padding(start = 6.dp))
            }
        }

        when {
            loading -> item {
                Text("Carregando…", style = SiteSub, color = SITE_MUTED, modifier = Modifier.padding(vertical = 12.dp))
            }
            lista.isEmpty() -> item {
                Text("Nenhum parcelamento cadastrado.", color = SITE_MUTED, style = SiteSub)
            }
        }

        items(lista, key = { it.id }) { p ->
            val historicoAberto = p.id in expandido
            val grupo = grupos.firstOrNull { it.id == p.planGroupId }
            ParcelamentoCard(
                p = p,
                grupoNome = grupo?.name,
                historicoAberto = historicoAberto,
                onToggleHistorico = {
                    expandido = if (historicoAberto) expandido - p.id else expandido + p.id
                },
                onMarcarPago = {
                    val mes = labelParcela(p, p.paidInstallments)
                    val novoPago = (p.paidInstallments + 1).coerceAtMost(p.installments)
                    feedback = "$mes pago"
                    submit(optimistic = { atualizarLocal(p.id, novoPago) }) {
                        api.setInstallmentPaid(p.id, novoPago)
                    }
                },
                onDesfazer = {
                    val mes = labelParcela(p, p.paidInstallments - 1)
                    val novoPago = (p.paidInstallments - 1).coerceAtLeast(0)
                    feedback = "Pagamento de $mes desfeito"
                    submit(optimistic = { atualizarLocal(p.id, novoPago) }) {
                        api.setInstallmentPaid(p.id, novoPago)
                    }
                },
                onVincular = { vincular = p },
                onExcluir = { excluir = p },
            )
        }
    }

    if (novo) {
        NovoParcelamentoDialog(
            grupos = grupos,
            onSave = { desc, total, parcelas, pagas, inicio, grupoId ->
                novo = false
                feedback = null
                submit(recarregarEmSucesso = true) {
                    api.addInstallment(desc, total, parcelas, pagas, inicio, grupoId)
                }
            },
            onDismiss = { novo = false },
        )
    }

    vincular?.let { alvo ->
        VincularPlanoSheet(
            parcelamento = alvo,
            grupos = grupos,
            onSave = { grupoId, inicio ->
                vincular = null
                feedback = if (grupoId != null) "Parcelamento vinculado ao Plano" else "Parcelamento removido do Plano"
                submit(recarregarEmSucesso = true) {
                    api.vincularParcelamentoAoPlano(alvo, grupoId, inicio)
                }
            },
            onDismiss = { vincular = null },
        )
    }

    excluir?.let { alvo ->
        SiteSheet(
            titulo = "Excluir parcelamento?",
            descricao = "${alvo.description} será apagado. As parcelas lançadas no Plano também somem.",
            onDismiss = { excluir = null },
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { excluir = null }, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SITE_DESTRUCTIVE)
                        .clickable {
                            val id = alvo.id
                            excluir = null
                            feedback = null
                            lista = lista.filter { it.id != id }
                            submit { api.deleteInstallment(id) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Excluir", style = SiteBodyStrong, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun ParcelamentoCard(
    p: Installment,
    grupoNome: String?,
    historicoAberto: Boolean,
    onToggleHistorico: () -> Unit,
    onMarcarPago: () -> Unit,
    onDesfazer: () -> Unit,
    onVincular: () -> Unit,
    onExcluir: () -> Unit,
) {
    val pagas = (0 until p.paidInstallments).map { labelParcela(p, it) }
    val proxima = if (!p.finished) labelParcela(p, p.paidInstallments) else null
    val ultimaPaga = pagas.lastOrNull()
    val historicoVisivel = if (historicoAberto) pagas.asReversed() else pagas.takeLast(3).asReversed()
    val ocultos = (pagas.size - historicoVisivel.size).coerceAtLeast(0)

    SiteCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(p.description, style = SiteBodyStrong, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${moeda(p.totalAmount)} · ${p.installments}x de ${moeda(p.installmentValue)}",
                        style = SiteMicro,
                        color = SITE_MUTED,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onExcluir),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Lucide.Trash2, contentDescription = "Excluir parcelamento", tint = SITE_MUTED, modifier = Modifier.size(16.dp))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${p.paidInstallments} de ${p.installments} pagas", style = SiteMicro, color = SITE_MUTED)
                    Text(
                        if (p.finished) "Quitado" else "faltam ${p.remaining}",
                        style = SiteMicro,
                        color = if (p.finished) EMERALD_400 else SITE_MUTED,
                    )
                }
                BarraParcelas(
                    fracao = if (p.installments > 0) p.paidInstallments.toFloat() / p.installments else 0f,
                    concluida = p.finished,
                )
            }

            if (ultimaPaga != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(EMERALD_500.copy(alpha = 0.10f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Lucide.Check, contentDescription = null, tint = EMERALD_400, modifier = Modifier.size(16.dp))
                    Text(
                        "$ultimaPaga pago",
                        style = SiteBodyStrong,
                        color = EMERALD_400,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (proxima != null) {
                val forma = RoundedCornerShape(12.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(forma)
                        .background(SITE_FOREGROUND)
                        .clickable(onClick = onMarcarPago)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Lucide.Check, contentDescription = null, tint = SITE_BACKGROUND, modifier = Modifier.size(16.dp))
                    Text(
                        "Marcar $proxima como pago",
                        style = SiteBodyStrong,
                        color = SITE_BACKGROUND,
                        modifier = Modifier.padding(start = 8.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (pagas.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("REGISTRO DE PAGAMENTOS", style = SiteLabel, color = SITE_MUTED)
                    historicoVisivel.forEach { mes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(EMERALD_500),
                            )
                            Text("$mes pago", style = SiteSub, color = SITE_FOREGROUND, modifier = Modifier.weight(1f))
                        }
                    }
                    if (ocultos > 0 || historicoAberto) {
                        Text(
                            if (historicoAberto) "Ocultar histórico" else "Ver mais $ocultos pago${if (ocultos == 1) "" else "s"}",
                            style = SiteMicro,
                            color = SITE_MUTED,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onToggleHistorico)
                                .padding(vertical = 4.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Por parcela", style = SiteTiny, color = SITE_MUTED, maxLines = 1, softWrap = false)
                    Text(moeda(p.installmentValue), style = SiteBodyStrong, maxLines = 1, softWrap = false)
                }
                Spacer(Modifier.width(12.dp))
                if (p.paidInstallments > 0) {
                    Text(
                        "Desfazer ${ultimaPaga ?: "último"}",
                        style = SiteMicro,
                        color = SITE_MUTED,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onDesfazer)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onVincular)
                    .heightIn(min = 44.dp)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Lucide.Layers, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(14.dp))
                Text(
                    if (grupoNome != null) "No Plano: $grupoNome" else "Lançar no Plano",
                    style = SiteMicro,
                    color = if (grupoNome != null) EMERALD_400 else SITE_FOREGROUND,
                    modifier = Modifier.padding(start = 6.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Barra de progresso do parcelamento. */
@Composable
private fun BarraParcelas(fracao: Float, concluida: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape)
            .background(SITE_TRACK),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fracao.coerceIn(0f, 1f))
                .height(6.dp)
                .clip(CircleShape)
                .background(if (concluida) EMERALD_500 else SITE_FOREGROUND),
        )
    }
}

/**
 * Rótulo da parcela N (0-based): "Dezembro 2026" se houver data de início,
 * senão "1ª parcela", "2ª parcela"…
 */
private fun labelParcela(p: Installment, index: Int): String {
    val mes = mesDaParcela(p.startDate, index)
    return if (mes != null) mesLabel(mes.toString()) else "${index + 1}ª parcela"
}

private fun mesDaParcela(startDate: String?, index: Int): YearMonth? {
    if (startDate.isNullOrBlank()) return null
    val raw = startDate.trim()
    val inicio = runCatching { YearMonth.from(LocalDate.parse(raw.take(10))) }.getOrNull()
        ?: runCatching { YearMonth.parse(raw.take(7)) }.getOrNull()
        ?: return null
    return inicio.plusMonths(index.toLong())
}

/** Escolha do grupo do Plano: "Fora do Plano" ou um dos grupos, em chips. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EscolhaGrupoPlano(grupos: List<PlanGroup>, escolhido: String?, onEscolher: (String?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SiteRotuloCampo("Lançar no Plano")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FilterChip(selected = escolhido == null, onClick = { onEscolher(null) }, label = { Text("Fora do Plano") })
            grupos.forEach { g ->
                FilterChip(selected = escolhido == g.id, onClick = { onEscolher(g.id) }, label = { Text(g.name, maxLines = 1) })
            }
        }
    }
}

@Composable
private fun NovoParcelamentoDialog(
    grupos: List<PlanGroup>,
    onSave: (String, Double, Int, Int, String?, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var descricao by remember { mutableStateOf("") }
    var total by remember { mutableStateOf("") }
    var parcelas by remember { mutableStateOf("") }
    var pagas by remember { mutableStateOf("0") }
    var inicio by remember { mutableStateOf(LocalDate.now().toString()) }
    var grupoId by remember { mutableStateOf<String?>(null) }
    val totalValor = parseMoeda(total)
    val parcelasNum = parcelas.trim().toIntOrNull()
    val pagasNum = pagas.trim().toIntOrNull()
    val inicioValido = inicio.matches(DATA_ISO)
    val valido = descricao.isNotBlank() && totalValor != null && totalValor > 0 &&
        parcelasNum != null && parcelasNum > 0 && pagasNum != null && pagasNum in 0..parcelasNum &&
        (grupoId == null || inicioValido)

    SiteSheet(titulo = "Novo parcelamento", onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SiteCampo(
                rotulo = "Descrição",
                valor = descricao,
                onValor = { descricao = it.take(80) },
                placeholder = "Ex.: Notebook",
            )
            SiteCampo(
                rotulo = "Valor total",
                valor = total,
                onValor = { total = it },
                prefixo = "R$",
                placeholder = "0,00",
                tecladoNumerico = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SiteCampo(
                    rotulo = "Número de parcelas",
                    valor = parcelas,
                    onValor = { parcelas = it.filter { c -> c.isDigit() }.take(3) },
                    modifier = Modifier.weight(1f),
                    placeholder = "12",
                    tecladoNumerico = true,
                )
                SiteCampo(
                    rotulo = "Parcelas já pagas",
                    valor = pagas,
                    onValor = { pagas = it.filter { c -> c.isDigit() }.take(3) },
                    modifier = Modifier.weight(1f),
                    placeholder = "0",
                    tecladoNumerico = true,
                )
            }
            SiteCampo(
                rotulo = if (grupoId == null) "1ª parcela (AAAA-MM-DD, opcional)" else "1ª parcela (AAAA-MM-DD)",
                valor = inicio,
                onValor = { inicio = it.take(10) },
                placeholder = "AAAA-MM-DD",
            )
            Text(
                "A data de início define o mês de cada parcela no registro de pagamentos.",
                style = SiteMicro,
                color = SITE_MUTED,
            )
            if (grupos.isNotEmpty()) {
                EscolhaGrupoPlano(grupos, grupoId) { grupoId = it }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Button(
                    onClick = {
                        onSave(
                            descricao.trim(),
                            totalValor ?: 0.0,
                            parcelasNum ?: 0,
                            pagasNum ?: 0,
                            inicio.takeIf { inicioValido },
                            grupoId,
                        )
                    },
                    enabled = valido,
                    modifier = Modifier.weight(1f),
                ) { Text("Adicionar") }
            }
        }
    }
}

/** Liga um parcelamento que já existe a um grupo do Plano (ou tira dele). */
@Composable
private fun VincularPlanoSheet(
    parcelamento: Installment,
    grupos: List<PlanGroup>,
    onSave: (String?, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var grupoId by remember { mutableStateOf(parcelamento.planGroupId) }
    var inicio by remember { mutableStateOf(parcelamento.startDate ?: LocalDate.now().toString()) }
    val inicioValido = inicio.matches(DATA_ISO)

    SiteSheet(
        titulo = "Lançar no Plano",
        descricao = "${parcelamento.description}: a parcela entra em cada mês do Plano, no grupo escolhido.",
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (grupos.isEmpty()) {
                Text("Crie um grupo no Plano para lançar as parcelas nele.", style = SiteSub, color = SITE_MUTED)
            } else {
                EscolhaGrupoPlano(grupos, grupoId) { grupoId = it }
                if (grupoId != null) {
                    SiteCampo(
                        rotulo = "1ª parcela (AAAA-MM-DD)",
                        valor = inicio,
                        onValor = { inicio = it.take(10) },
                        placeholder = "AAAA-MM-DD",
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Button(
                    onClick = { onSave(grupoId, if (grupoId != null) inicio else parcelamento.startDate) },
                    enabled = grupos.isNotEmpty() && (grupoId == null || inicioValido),
                    modifier = Modifier.weight(1f),
                ) { Text("Salvar") }
            }
        }
    }
}
