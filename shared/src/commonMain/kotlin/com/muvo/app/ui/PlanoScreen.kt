package com.muvo.app.ui

import androidx.compose.material3.Button

import androidx.compose.ui.text.input.TextFieldValue

import androidx.compose.ui.text.TextRange

import androidx.compose.ui.platform.LocalDensity

import androidx.compose.foundation.relocation.bringIntoViewRequester

import androidx.compose.foundation.relocation.BringIntoViewRequester

import androidx.compose.foundation.ExperimentalFoundationApi

import com.muvo.app.plataforma.DispatcherIO

import com.muvo.app.ui.icons.Lucide
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Offset
import com.muvo.app.data.Income
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.PlanGroup
import com.muvo.app.data.PlanItem
import com.muvo.app.data.addPlanIncome
import com.muvo.app.data.copyPlanIncomes
import com.muvo.app.data.createPlanGroup
import com.muvo.app.data.createPlanItem
import com.muvo.app.data.deletePlanGroup
import com.muvo.app.data.deletePlanIncome
import com.muvo.app.data.deletePlanItem
import com.muvo.app.data.planGroups
import com.muvo.app.data.planIncomes
import com.muvo.app.data.setPlanGroupDone
import com.muvo.app.data.setPlanItemPaid
import com.muvo.app.data.updatePlanGroup
import com.muvo.app.data.updatePlanItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.muvo.app.tempo.YearMonth
import com.muvo.app.tempo.agoraMs
import com.muvo.app.plataforma.Armazenamento

private val COLOR_FIXO = Color(0xFF3B82F6)
private val COLOR_VARIAVEL = Color(0xFFFB923C)
private val COLOR_SOBRA = Color(0xFF4ADE80)
val PLAN_GROUP_COLORS = listOf("#8B5CF6", "#10B981", "#F97316", "#3B82F6", "#EC4899", "#EAB308", "#14B8A6", "#EF4444")
private val GROUP_COLORS = PLAN_GROUP_COLORS

@Stable
class PlanoBoardState(initialMonth: String) {
    var month by mutableStateOf(initialMonth)
    var groups by mutableStateOf<List<PlanGroup>>(emptyList())
    var itens by mutableStateOf<List<PlanItem>>(emptyList())
    var incomes by mutableStateOf<List<Income>>(emptyList())
}

@Composable
fun rememberPlanoBoardState(): PlanoBoardState {
    val prefs = remember { Armazenamento("plano") }
    val initialMonth = remember {
        prefs.ler("mes")?.takeIf { runCatching { YearMonth.parse(it) }.isSuccess } ?: YearMonth.now().toString()
    }
    return remember { PlanoBoardState(initialMonth) }
}

/** Diálogos da tela Plano. */
private sealed class PlanDialog {
    data object NewGroup : PlanDialog()
    data class EditGroup(val group: PlanGroup) : PlanDialog()
    data class ConfirmDeleteGroup(val group: PlanGroup) : PlanDialog()
    data class NewItem(val groupId: String) : PlanDialog()
    data class EditItem(val item: PlanItem) : PlanDialog()
    data class ConfirmDeleteItem(val item: PlanItem) : PlanDialog()
    data object Incomes : PlanDialog()
    data class Compartilhar(val group: PlanGroup) : PlanDialog()
}

/** Aba Plano: mesma lógica da página do site (renda, grupos, itens, feito e pago). */
@Composable
fun PlanoScreen(api: MuvoApi, ativa: Boolean = true, board: PlanoBoardState = rememberPlanoBoardState()) {
    val scope = rememberCoroutineScope()
    val prefs = remember { Armazenamento("plano") }
    // O mês escolhido fica salvo: ao reabrir o app a tela volta para ele (como o ?mes= da versão web).
    val month = board.month
    LaunchedEffect(month) { prefs.gravar("mes", month) }
    val groups = board.groups
    val itens = board.itens
    val incomes = board.incomes
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var collapsed by remember { mutableStateOf<Set<String>>(emptySet()) }
    var dialog by remember { mutableStateOf<PlanDialog?>(null) }
    // Uma recarga por vez: toques rápidos (pago/gasto) não empilham GETs concorrentes.
    var reloadJob by remember { mutableStateOf<Job?>(null) }
    // Depois de gravar localmente, ignora bumps de versaoDados por um instante (evita reload em cascata).
    var ignorarVersaoAte by remember { mutableStateOf(0L) }

    // limparErro = false quando a recarga vem de uma ação com erro: senão a mensagem da ação some na hora.
    fun reload(target: String, limparErro: Boolean = true) {
        reloadJob?.cancel()
        reloadJob = scope.launch {
            try {
                val data = withContext(DispatcherIO) {
                    val g = async { api.planGroups() }
                    val i = async { api.planItems(target) }
                    val r = async { api.planIncomes(target) }
                    Triple(g.await(), i.await(), r.await())
                }
                board.groups = data.first
                board.itens = data.second
                board.incomes = data.third
                if (limparErro) error = null
            } catch (e: Exception) {
                error = e.message ?: "Não foi possível carregar o planejamento."
            } finally {
                loading = false
            }
        }
    }

    /** Ação que altera dados: roda no fundo, mostra o erro se falhar e recarrega a lista. */
    fun mutate(action: () -> Unit) {
        scope.launch {
            try {
                withContext(DispatcherIO) { action() }
                error = null
                ignorarVersaoAte = agoraMs() + 2_000
            } catch (e: Exception) {
                error = e.message ?: "Erro ao salvar. Tente novamente."
            }
            // create/update precisam do id/estado do servidor.
            reload(month, limparErro = false)
        }
    }

    /**
     * Ação rápida (marcar pago, feito ou valor gasto): a UI atualiza na hora e a gravação segue no fundo.
     * Sucesso não recarrega a tela inteira (isso travava o Plano no celular); falha volta ao servidor.
     */
    fun optimistic(atualiza: () -> Unit, grava: () -> Unit) {
        atualiza()
        scope.launch {
            try {
                withContext(DispatcherIO) { grava() }
                error = null
                ignorarVersaoAte = agoraMs() + 2_000
            } catch (e: Exception) {
                error = e.message ?: "Erro ao salvar. Tente novamente."
                reload(month, limparErro = false)
            }
        }
    }

    LaunchedEffect(month) {
        loading = true
        reload(month)
    }

    // Cache em disco diverge da rede: recarrega com debounce, só com a aba visível.
    val versaoDados = api.versaoDados
    LaunchedEffect(versaoDados, ativa) {
        if (!ativa || versaoDados <= 0 || loading) return@LaunchedEffect
        if (agoraMs() < ignorarVersaoAte) return@LaunchedEffect
        delay(400)
        if (agoraMs() < ignorarVersaoAte) return@LaunchedEffect
        reload(month, limparErro = false)
    }

    val renda = incomes.sumOf { it.amount }
    val gasto = itens.sumOf { it.actual }
    val planejado = itens.sumOf { it.planned }
    val fixo = itens.filter { it.type == "fixo" }.sumOf { it.actual }
    val variavel = itens.filter { it.type != "fixo" }.sumOf { it.actual }
    val fixoPlanejado = itens.filter { it.type == "fixo" }.sumOf { it.planned }
    val variavelPlanejado = itens.filter { it.type != "fixo" }.sumOf { it.planned }
    val sobra = renda - gasto
    val sobraPlanejada = renda - planejado
    // Itens agrupados uma vez por mudança de dados, em vez de filtrar a lista inteira para cada grupo.
    val itensPorGrupo = remember(itens) { itens.groupBy { it.groupId } }

    Column(modifier = Modifier.fillMaxSize().siteBackground()) {
        MonthHeader(
            month = month,
            onPrevious = { board.month = YearMonth.parse(month).minusMonths(1).toString() },
            onNext = { board.month = YearMonth.parse(month).plusMonths(1).toString() },
        )

        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CarregandoRato()
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            error?.let { message ->
                item {
                    Text(
                        message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
            }

            item {
                Box(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                BudgetCard(
                    renda = renda,
                    gasto = gasto,
                    fixo = fixo,
                    variavel = variavel,
                    fixoPlanejado = fixoPlanejado,
                    variavelPlanejado = variavelPlanejado,
                    sobra = sobra,
                    incomes = incomes,
                    onOpenIncomes = { dialog = PlanDialog.Incomes },
                )
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { dialog = PlanDialog.NewGroup }, modifier = Modifier.weight(1f)) {
                        Icon(Lucide.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Novo grupo")
                    }
                    OutlinedButton(
                        onClick = {
                            mutate {
                                val previous = YearMonth.parse(month).minusMonths(1).toString()
                                val copies = api.planItems(previous).filter { !it.installment }
                                if (copies.isEmpty()) throw IllegalStateException("Nenhum item encontrado no mês anterior.")
                                copies.forEach { api.createPlanItem(month, it.groupId, it.name, it.type, it.planned, 0.0) }
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Lucide.RefreshCw, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Repetir mês")
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${groups.size} ${if (groups.size == 1) "GRUPO" else "GRUPOS"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    if (groups.isNotEmpty()) {
                        TextButton(onClick = {
                            collapsed = if (collapsed.size == groups.size) emptySet() else groups.map { it.id }.toSet()
                        }) {
                            Text(if (collapsed.size == groups.size) "Expandir todos" else "Recolher todos")
                        }
                    }
                }
            }

            if (groups.isEmpty()) {
                item {
                    Text(
                        "Crie um grupo, como Casa ou Viagem, e adicione os itens do mês.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
            }

            groups.forEach { group ->
                val groupItems = itensPorGrupo[group.id].orEmpty()
                GroupCardItems(
                    group = group,
                    month = month,
                    groupItems = groupItems,
                    collapsed = group.id in collapsed,
                    onToggleCollapsed = {
                        collapsed = if (group.id in collapsed) collapsed - group.id else collapsed + group.id
                    },
                    onToggleDone = {
                        val mes = month
                        val feitoAgora = mes !in group.doneMonths
                        optimistic(
                            atualiza = {
                                board.groups = groups.map { g ->
                                    if (g.id != group.id) g
                                    else g.copy(doneMonths = if (feitoAgora) g.doneMonths + mes else g.doneMonths - mes)
                                }
                                // O site marca todos os itens do grupo como pagos (ou desmarca) junto com o grupo.
                                board.itens = itens.map { if (it.groupId == group.id) it.copy(paid = feitoAgora) else it }
                            },
                            grava = { api.setPlanGroupDone(group.id, mes, feitoAgora) },
                        )
                    },
                    onAddItem = { dialog = PlanDialog.NewItem(group.id) },
                    onShare = { dialog = PlanDialog.Compartilhar(group) },
                    onEdit = { dialog = PlanDialog.EditGroup(group) },
                    onDelete = { dialog = PlanDialog.ConfirmDeleteGroup(group) },
                    onTogglePaid = { item ->
                        val novoPago = !item.paid
                        optimistic(
                            atualiza = { board.itens = itens.map { if (it.id == item.id) it.copy(paid = novoPago) else it } },
                            grava = { api.setPlanItemPaid(item.id, novoPago) },
                        )
                    },
                    onSaveActual = { item, value ->
                        optimistic(
                            atualiza = { board.itens = itens.map { if (it.id == item.id) it.copy(actual = value) else it } },
                            grava = {
                                api.updatePlanItem(item.id, item.groupId, item.name, item.type, item.planned, value)
                            },
                        )
                    },
                    onEditItem = { item -> dialog = PlanDialog.EditItem(item) },
                    onDeleteItem = { item -> dialog = PlanDialog.ConfirmDeleteItem(item) },
                )
            }
        }
    }

    // Diálogos
    when (val d = dialog) {
        null -> Unit
        PlanDialog.NewGroup -> GroupDialog(
            title = "Novo grupo",
            initialName = "",
            initialColor = GROUP_COLORS.first(),
            onSave = { name, color ->
                dialog = null
                mutate { api.createPlanGroup(name, color) }
            },
            onDismiss = { dialog = null },
        )
        is PlanDialog.EditGroup -> GroupDialog(
            title = "Editar grupo",
            initialName = d.group.name,
            initialColor = d.group.color,
            onSave = { name, color ->
                dialog = null
                mutate { api.updatePlanGroup(d.group.id, name, color) }
            },
            onDismiss = { dialog = null },
        )
        is PlanDialog.ConfirmDeleteGroup -> ConfirmDialog(
            title = "Excluir grupo?",
            text = "O grupo ${d.group.name} e os itens dele serão apagados.",
            confirmLabel = "Excluir",
            onConfirm = {
                dialog = null
                optimistic(
                    atualiza = {
                        board.groups = groups.filter { it.id != d.group.id }
                        board.itens = itens.filter { it.groupId != d.group.id }
                    },
                    grava = { api.deletePlanGroup(d.group.id) },
                )
            },
            onDismiss = { dialog = null },
        )
        is PlanDialog.NewItem -> ItemDialog(
            title = "Novo item",
            groups = groups,
            initial = null,
            defaultGroupId = d.groupId,
            onSave = { groupId, name, type, planned, actual ->
                dialog = null
                mutate { api.createPlanItem(month, groupId, name, type, planned, actual) }
            },
            onDismiss = { dialog = null },
        )
        is PlanDialog.EditItem -> ItemDialog(
            title = "Editar item",
            groups = groups,
            initial = d.item,
            defaultGroupId = d.item.groupId,
            onSave = { groupId, name, type, planned, actual ->
                dialog = null
                mutate { api.updatePlanItem(d.item.id, groupId, name, type, planned, actual) }
            },
            onDismiss = { dialog = null },
        )
        is PlanDialog.ConfirmDeleteItem -> ConfirmDialog(
            title = "Excluir item?",
            text = "O item ${d.item.name} será apagado deste mês.",
            confirmLabel = "Excluir",
            onConfirm = {
                dialog = null
                optimistic(
                    atualiza = { board.itens = itens.filter { it.id != d.item.id } },
                    grava = { api.deletePlanItem(d.item.id) },
                )
            },
            onDismiss = { dialog = null },
        )
        is PlanDialog.Compartilhar -> CompartilharGrupoSheet(
            api = api,
            grupo = d.group,
            itens = itensPorGrupo[d.group.id].orEmpty(),
            mes = month,
            onDismiss = { dialog = null },
        )
        PlanDialog.Incomes -> IncomesDialog(
            month = month,
            incomes = incomes,
            onAdd = { description, amount ->
                mutate { api.addPlanIncome(month, description, amount) }
            },
            onDelete = { income ->
                optimistic(
                    atualiza = { board.incomes = incomes.filter { it.id != income.id } },
                    grava = { api.deletePlanIncome(income.id) },
                )
            },
            onCopyPrevious = {
                mutate { api.copyPlanIncomes(month, YearMonth.parse(month).minusMonths(1).toString()) }
            },
            onDismiss = { dialog = null },
        )
    }
}

@Composable
private fun MonthHeader(month: String, onPrevious: () -> Unit, onNext: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 18.dp, end = 16.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Plano", style = SiteHeading)
            Text("Organize o mês sem perder o que importa.", style = SiteBody, color = SITE_MUTED)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SITE_CARD_BG, RoundedCornerShape(14.dp))
                .border(1.dp, SITE_CARD_BORDER, RoundedCornerShape(14.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onPrevious) {
                Icon(Lucide.ChevronLeft, contentDescription = "Mês anterior", modifier = Modifier.size(20.dp))
            }
            Text(
                mesLabel(month),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onNext) {
                Icon(Lucide.ChevronRight, contentDescription = "Próximo mês", modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun BudgetCard(
    renda: Double,
    gasto: Double,
    fixo: Double,
    variavel: Double,
    fixoPlanejado: Double,
    variavelPlanejado: Double,
    sobra: Double,
    incomes: List<Income>,
    onOpenIncomes: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    val fraction = if (renda > 0) (gasto / renda).coerceIn(0.0, 1.0).toFloat() else 0f
    val numberStyle = if (LocalDensity.current.fontScale >= 1.2f) SiteNumberLg else SiteNumberXl
    val progressColor = when {
        renda <= 0 -> SITE_MUTED
        gasto > renda -> MaterialTheme.colorScheme.error
        fraction >= 0.85f -> Color(0xFFF5C425)
        else -> SITE_FOREGROUND
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SITE_CARD_BG, shape)
            .border(1.dp, SITE_CARD_BORDER, shape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Resumo do mês", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    if (incomes.isEmpty()) "Renda ainda não informada" else "${incomes.size} ${if (incomes.size == 1) "receita" else "receitas"} cadastradas",
                    style = SiteTiny,
                    color = SITE_MUTED,
                )
            }
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clip(CircleShape)
                    .background(Color(0x0DFFFFFF))
                    .border(1.dp, SITE_CARD_BORDER, CircleShape)
                    .clickable(onClick = onOpenIncomes)
                    .padding(horizontal = 13.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Lucide.Pencil, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(14.dp))
                    Text(if (incomes.isEmpty()) "Informar renda" else "Ver receitas", style = SiteMicro, fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("RENDA", style = SiteLabel, color = SITE_MUTED)
                Text(if (renda > 0) moeda(renda) else "—", style = numberStyle, color = if (renda > 0) SITE_FOREGROUND else SITE_MUTED)
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("SOBRA", style = SiteLabel, color = SITE_MUTED)
                Text(
                    if (renda > 0) moeda(sobra) else "—",
                    style = numberStyle,
                    color = when {
                        renda <= 0 -> SITE_MUTED
                        sobra >= 0 -> COLOR_SOBRA
                        else -> SITE_DESTRUCTIVE
                    },
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                if (fraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(7.dp)
                            .background(progressColor),
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    if (renda > 0) "${(gasto / renda * 100).toInt()}% da renda usada" else "Informe a renda para acompanhar o mês",
                    style = SiteTiny,
                    color = SITE_MUTED,
                    modifier = Modifier.weight(1f),
                )
                Text("${moeda(gasto)} gastos", style = SiteTiny, color = SITE_FOREGROUND, fontWeight = FontWeight.SemiBold)
            }
        }

        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SITE_CARD_BORDER))

        Row(modifier = Modifier.fillMaxWidth()) {
            BudgetTypeSummary(
                label = "FIXOS",
                actual = fixo,
                planned = fixoPlanejado,
                color = COLOR_FIXO,
                modifier = Modifier.weight(1f),
            )
            Box(modifier = Modifier.width(1.dp).height(48.dp).background(SITE_CARD_BORDER))
            BudgetTypeSummary(
                label = "VARIÁVEIS",
                actual = variavel,
                planned = variavelPlanejado,
                color = COLOR_VARIAVEL,
                modifier = Modifier.weight(1f).padding(start = 16.dp),
            )
        }
    }
}

@Composable
private fun BudgetTypeSummary(label: String, actual: Double, planned: Double, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(modifier = Modifier.size(6.dp).background(color, CircleShape))
            Text(label, style = SiteLabel, color = color)
        }
        Text(moeda(actual), style = SiteNumberMd)
        Text("de ${moeda(planned)} planejados", style = SiteMicro, color = SITE_MUTED)
    }
}

/**
 * Grupo do planejamento como itens da lista: cabeçalho, uma linha por item e rodapé.
 * Assim só as linhas visíveis são montadas; antes, o grupo inteiro era montado de uma vez e a rolagem travava.
 */
private fun LazyListScope.GroupCardItems(
    group: PlanGroup,
    month: String,
    groupItems: List<PlanItem>,
    collapsed: Boolean,
    onToggleCollapsed: () -> Unit,
    onToggleDone: () -> Unit,
    onAddItem: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTogglePaid: (PlanItem) -> Unit,
    onSaveActual: (PlanItem, Double) -> Unit,
    onEditItem: (PlanItem) -> Unit,
    onDeleteItem: (PlanItem) -> Unit,
) {
    val actual = groupItems.sumOf { it.actual }
    val planned = groupItems.sumOf { it.planned }
    val done = month in group.doneMonths
    val color = parseGroupColor(group.color)

    item(key = "grupo-${group.id}-topo") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SITE_CARD_BG, RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                .bordaCartao(topo = true, base = false),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onToggleCollapsed).padding(start = 8.dp, end = 16.dp, top = 10.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        if (collapsed) Lucide.ChevronDown else Lucide.ChevronUp,
                        contentDescription = if (collapsed) "Expandir ${group.name}" else "Recolher ${group.name}",
                        tint = SITE_MUTED,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            group.name.uppercase(),
                            style = SiteGroupTitle,
                            fontWeight = FontWeight.Black,
                            color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        "${if (planned > 0) "planejado ${moeda(planned)} · " else ""}${groupItems.size} ${if (groupItems.size == 1) "item" else "itens"}",
                        style = SiteMicro,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(moeda(actual), style = SiteNumberLg, fontWeight = FontWeight.Black)
                    Text(if (done) "concluído" else "gasto", style = SiteMicro, color = if (done) COLOR_SOBRA else SITE_MUTED)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = done,
                    onClick = onToggleDone,
                    label = { Text(if (done) "Feito" else "Marcar feito") },
                    leadingIcon = {
                        CheckMark(checked = done, size = 16.dp)
                    },
                )
                Spacer(Modifier.weight(1f))
                GroupTextAction(icon = Lucide.Plus, label = "Item", onClick = onAddItem)
                GroupIconAction(icon = Lucide.Share2, description = "Compartilhar ${group.name} no WhatsApp", onClick = onShare)
                GroupIconAction(icon = Lucide.Pencil, description = "Editar grupo ${group.name}", onClick = onEdit)
                GroupIconAction(icon = Lucide.Trash2, description = "Excluir grupo", onClick = onDelete)
            }

        }
    }

        if (!collapsed) {
            if (groupItems.isEmpty()) {
                item(key = "grupo-${group.id}-vazio") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SITE_CARD_BG)
                            .bordaCartao(topo = false, base = false)
                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 4.dp),
                    ) {
                        EstadoVazioTracejado(
                            titulo = "Nenhum item neste grupo",
                            texto = "Toque para adicionar o primeiro item.",
                            modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onAddItem),
                        )
                    }
                }
            } else {
                items(groupItems, key = { "item-${it.id}" }) { item ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SITE_CARD_BG)
                            .bordaCartao(topo = false, base = false),
                    ) {
                        ItemRow(
                            item = item,
                            onTogglePaid = { onTogglePaid(item) },
                            onSaveActual = { value -> onSaveActual(item, value) },
                            onEdit = { onEditItem(item) },
                            onDelete = { onDeleteItem(item) },
                        )
                    }
                }
            }
        }

        // Rodapé fecha o cartão com a borda de baixo e um pouco de respiro dentro dele.
        item(key = "grupo-${group.id}-rodape") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .background(SITE_CARD_BG, RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                    .bordaCartao(topo = false, base = true),
            )
        }
        // Espaço entre um grupo e o próximo.
        item(key = "grupo-${group.id}-espaco") {
            Spacer(Modifier.fillMaxWidth().height(12.dp))
        }
}

/**
 * Borda de um pedaço do cartão do grupo. Topo e base usam Path arredondado;
 * o meio (cada item) só traça laterais — bem mais barato na rolagem.
 */

@Composable
private fun GroupTextAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(16.dp))
        Text(label, style = SiteMicro, color = SITE_MUTED, fontWeight = FontWeight.SemiBold)
    }
}


@Composable
private fun GroupIconAction(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = SITE_MUTED, modifier = Modifier.size(17.dp))
    }
}

private fun Modifier.bordaCartao(topo: Boolean, base: Boolean): Modifier = drawWithCache {
    // O caminho é montado uma vez por tamanho (drawWithCache), não a cada frame da rolagem.
    val r = 14.dp.toPx()
    val w = size.width
    val h = size.height
    val caminho = Path()
    when {
        topo -> {
            caminho.moveTo(0f, h)
            caminho.lineTo(0f, r)
            caminho.arcTo(Rect(0f, 0f, 2 * r, 2 * r), 180f, 90f, false)
            caminho.lineTo(w - r, 0f)
            caminho.arcTo(Rect(w - 2 * r, 0f, w, 2 * r), 270f, 90f, false)
            caminho.lineTo(w, h)
        }
        base -> {
            caminho.moveTo(0f, 0f)
            caminho.lineTo(0f, h - r)
            caminho.arcTo(Rect(0f, h - 2 * r, 2 * r, h), 180f, -90f, false)
            caminho.lineTo(w - r, h)
            caminho.arcTo(Rect(w - 2 * r, h - 2 * r, w, h), 90f, -90f, false)
            caminho.lineTo(w, 0f)
        }
        else -> {
            caminho.moveTo(0f, 0f)
            caminho.lineTo(0f, h)
            caminho.moveTo(w, 0f)
            caminho.lineTo(w, h)
        }
    }
    val traco = Stroke(width = 1.dp.toPx())
    onDrawBehind { drawPath(caminho, SITE_CARD_BORDER, style = traco) }
}

/** Laterais do cartão nas linhas de item (sem Path): rolagem mais leve. */
private fun Modifier.bordaLateral(): Modifier = drawWithCache {
    val stroke = 1.dp.toPx()
    val cor = SITE_CARD_BORDER
    onDrawBehind {
        drawLine(cor, Offset(0f, 0f), Offset(0f, size.height), strokeWidth = stroke)
        drawLine(cor, Offset(size.width, 0f), Offset(size.width, size.height), strokeWidth = stroke)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ItemRow(
    item: PlanItem,
    onTogglePaid: () -> Unit,
    onSaveActual: (Double) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    // O campo do gasto real só salva quando sai do foco ou ao confirmar no teclado.
    val inicial = valorMonetarioEditavel(item.actual)
    var campo by remember(item.id, item.actual) {
        mutableStateOf(TextFieldValue(inicial, TextRange(inicial.length)))
    }
    var hadFocus by remember { mutableStateOf(false) }
    var actionsOpen by remember(item.id) { mutableStateOf(false) }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val commit = {
        val value = parseMoeda(campo.text) ?: 0.0
        if (value != item.actual) onSaveActual(value)
    }
    val typeColor = if (item.type == "fixo") COLOR_FIXO else COLOR_VARIAVEL

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .padding(start = 8.dp, end = 4.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onTogglePaid) {
            CheckMark(checked = item.paid)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                item.name,
                style = SiteBody,
                fontWeight = FontWeight.Medium,
                color = if (item.paid) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(modifier = Modifier.size(6.dp).background(typeColor, CircleShape))
                Text(
                    if (item.installment) "Parcelamento automático"
                    else if (item.planned > 0) "Planejado ${moeda(item.planned)}"
                    else "Sem valor planejado",
                    style = SiteTiny,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }

        // Campo explícito: zero aparece como R$ 0,00, não como um quadrado vazio sem função.
        val fieldShape = RoundedCornerShape(8.dp)
        Column(
            modifier = Modifier.width(96.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text("GASTO REAL", style = SiteLabel.copy(fontSize = 9.sp, lineHeight = 11.sp, letterSpacing = 1.sp), color = SITE_MUTED)
            BasicTextField(
                value = campo,
                onValueChange = { digitado ->
                    val mascarado = mascaraMoeda(digitado.text)
                    campo = TextFieldValue(mascarado, TextRange(mascarado.length))
                },
                singleLine = true,
                textStyle = SiteBodyStrong.copy(textAlign = TextAlign.End, color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { commit() }),
                decorationBox = { inner ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .background(Color(0x4D1F1F1F), fieldShape)
                            .border(1.dp, Color(0x66262626), fieldShape)
                            .padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("R$", style = SiteMicro, color = SITE_MUTED)
                        Spacer(Modifier.width(4.dp))
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                            if (campo.text.isBlank()) Text("0,00", style = SiteBodyStrong, color = SITE_MUTED)
                            inner()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { state ->
                        if (state.isFocused) {
                            if (campo.text.isNotEmpty()) {
                                campo = campo.copy(selection = TextRange(campo.text.length))
                            }
                            scope.launch {
                                // Espera o teclado abrir e a barra inferior sumir antes de subir o item.
                                delay(500)
                                val folga = with(density) { 64.dp.toPx() }
                                bringIntoViewRequester.bringIntoView(
                                    Rect(left = 0f, top = 0f, right = 1f, bottom = folga + with(density) { 56.dp.toPx() }),
                                )
                            }
                        }
                        if (hadFocus && !state.isFocused) commit()
                        hadFocus = state.isFocused
                    },
            )
        }

        Box(
            modifier = Modifier.size(44.dp).clip(CircleShape).clickable { actionsOpen = true },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Lucide.Menu, contentDescription = "Ações de ${item.name}", tint = SITE_MUTED, modifier = Modifier.size(18.dp))
        }
    }

    if (actionsOpen) {
        SiteSheet(titulo = item.name, descricao = "Ações do item", onDismiss = { actionsOpen = false }) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        actionsOpen = false
                        onEdit()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Lucide.Pencil, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Editar item")
                }
                if (!item.installment) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SITE_DESTRUCTIVE)
                            .clickable {
                                actionsOpen = false
                                onDelete()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Lucide.Trash2, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text("Excluir item", style = SiteBodyStrong, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupDialog(
    title: String,
    initialName: String,
    initialColor: String,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var color by remember { mutableStateOf(initialColor) }

    SiteSheet(titulo = title, onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SiteCampo(rotulo = "Nome", valor = name, onValor = { name = it.take(60) }, placeholder = "Ex.: Moradia")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SiteRotuloCampo("Cor")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GROUP_COLORS.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clickable { color = hex },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(parseGroupColor(hex))
                                    .then(if (hex == color) Modifier.border(2.dp, Color.White, CircleShape) else Modifier),
                            )
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Button(
                    onClick = { onSave(name.trim(), color) },
                    enabled = name.isNotBlank(),
                    modifier = Modifier.weight(1f),
                ) { Text("Salvar") }
            }
        }
    }
}

@Composable
private fun ItemDialog(
    title: String,
    groups: List<PlanGroup>,
    initial: PlanItem?,
    defaultGroupId: String,
    onSave: (groupId: String, name: String, type: String, planned: Double, actual: Double) -> Unit,
    onDismiss: () -> Unit,
) {
    var groupId by remember { mutableStateOf(defaultGroupId) }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var type by remember { mutableStateOf(initial?.type ?: "fixo") }
    var planned by remember { mutableStateOf(valorMonetarioEditavel(initial?.planned ?: 0.0)) }
    var actual by remember { mutableStateOf(valorMonetarioEditavel(initial?.actual ?: 0.0)) }
    val plannedValue = parseMoeda(planned)
    val actualValue = parseMoeda(actual)
    val valid = name.isNotBlank() && groupId.isNotBlank() &&
        (plannedValue ?: 0.0) >= 0 && (actualValue ?: 0.0) >= 0 &&
        (plannedValue != null || planned.isBlank()) && (actualValue != null || actual.isBlank())

    SiteSheet(titulo = title, onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SiteRotuloCampo("Grupo")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    groups.forEach { g ->
                        FilterChip(
                            selected = groupId == g.id,
                            onClick = { groupId = g.id },
                            label = { Text(g.name, maxLines = 1) },
                        )
                    }
                }
            }
            SiteCampo(rotulo = "Descrição", valor = name, onValor = { name = it.take(80) }, placeholder = "Ex.: Aluguel")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SiteRotuloCampo("Tipo")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = type == "fixo", onClick = { type = "fixo" }, label = { Text("Fixo") })
                    FilterChip(selected = type == "variavel", onClick = { type = "variavel" }, label = { Text("Variável") })
                }
            }
            SiteCampo(
                rotulo = "Valor planejado",
                valor = planned,
                onValor = { planned = it },
                prefixo = "R$",
                placeholder = "0,00",
                tecladoNumerico = true,
            )
            SiteCampo(
                rotulo = "Valor real",
                valor = actual,
                onValor = { actual = it },
                prefixo = "R$",
                placeholder = "0,00",
                tecladoNumerico = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Button(
                    onClick = { onSave(groupId, name.trim(), type, plannedValue ?: 0.0, actualValue ?: 0.0) },
                    enabled = valid,
                    modifier = Modifier.weight(1f),
                ) { Text("Salvar") }
            }
        }
    }
}

/** Estado vazio do site: caixa de borda tracejada com título e explicação. */
@Composable
private fun EstadoVazioTracejado(titulo: String, texto: String, modifier: Modifier = Modifier) {
    val tracejado = SITE_CARD_BORDER
    Column(
        modifier = modifier
            .fillMaxWidth()
            .drawWithCache {
                // Estilo e raio prontos uma vez: nada novo é alocado a cada frame.
                val estilo = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())))
                val raio = CornerRadius(12.dp.toPx())
                onDrawBehind { drawRoundRect(color = tracejado, cornerRadius = raio, style = estilo) }
            }
            .padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(titulo, style = SiteBody, fontWeight = FontWeight.SemiBold, color = SITE_FOREGROUND.copy(alpha = 0.7f), textAlign = TextAlign.Center)
        Text(texto, style = SiteTiny, color = SITE_MUTED, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun IncomesDialog(
    month: String,
    incomes: List<Income>,
    onAdd: (description: String, amount: Double) -> Unit,
    onDelete: (Income) -> Unit,
    onCopyPrevious: () -> Unit,
    onDismiss: () -> Unit,
) {
    var description by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    val value = parseMoeda(amount)
    val total = incomes.sumOf { it.amount }

    SiteSheet(titulo = "Renda de ${mesLabel(month)}", onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SiteRotuloCampo("Total")
                Text(moeda(total), style = SiteNumberMd)
            }
            if (incomes.isEmpty()) {
                EstadoVazioTracejado(
                    titulo = "Nenhuma receita neste mês",
                    texto = "Adicione abaixo ou traga as receitas do mês anterior.",
                )
            } else {
                Column {
                    incomes.forEach { income ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(income.description, style = SiteBody, maxLines = 1, modifier = Modifier.weight(1f))
                            Text(moeda(income.amount), style = SiteBodyStrong)
                            Box(
                                modifier = Modifier.size(44.dp).clip(CircleShape).clickable { onDelete(income) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Lucide.Trash2,
                                    contentDescription = "Excluir ${income.description}",
                                    tint = SITE_MUTED,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
            TextButton(onClick = onCopyPrevious) {
                Icon(Lucide.RefreshCw, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copiar do mês anterior")
            }
            SiteCampo(
                rotulo = "Referência",
                valor = description,
                onValor = { description = it.take(60) },
                placeholder = "Ex.: Salário",
            )
            SiteCampo(
                rotulo = "Valor",
                valor = amount,
                onValor = { amount = it },
                prefixo = "R$",
                placeholder = "0,00",
                tecladoNumerico = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Fechar") }
                Button(
                    onClick = {
                        onAdd(description.trim(), value ?: 0.0)
                        description = ""
                        amount = ""
                    },
                    enabled = description.isNotBlank() && value != null && value > 0,
                    modifier = Modifier.weight(1f),
                ) { Text("Adicionar") }
            }
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    SiteSheet(titulo = title, descricao = text, onDismiss = onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SITE_DESTRUCTIVE)
                    .clickable(onClick = onConfirm),
                contentAlignment = Alignment.Center,
            ) {
                Text(confirmLabel, style = SiteBodyStrong, color = Color.White)
            }
        }
    }
}

private fun parseGroupColor(hex: String): Color =
    runCatching { corDeHex(hex) }.getOrDefault(Color(0xFF8B5CF6))
