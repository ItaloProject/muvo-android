package com.muvo.app.ui

import com.muvo.app.ui.icons.Lucide
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.YearMonth
import android.content.Context
import androidx.compose.ui.platform.LocalContext

private val COLOR_FIXO = Color(0xFF3B82F6)
private val COLOR_VARIAVEL = Color(0xFFFB923C)
private val COLOR_SOBRA = Color(0xFF4ADE80)
private val GROUP_COLORS = listOf("#8B5CF6", "#10B981", "#F97316", "#3B82F6", "#EC4899", "#EAB308", "#14B8A6", "#EF4444")

/** Diálogos da tela Plano. */
private sealed class PlanDialog {
    data object NewGroup : PlanDialog()
    data class EditGroup(val group: PlanGroup) : PlanDialog()
    data class ConfirmDeleteGroup(val group: PlanGroup) : PlanDialog()
    data class NewItem(val groupId: String) : PlanDialog()
    data class EditItem(val item: PlanItem) : PlanDialog()
    data class ConfirmDeleteItem(val item: PlanItem) : PlanDialog()
    /** Edição do gasto fora da lista: a row nunca monta TextField. */
    data class EditActual(val item: PlanItem) : PlanDialog()
    data class ItemActions(val item: PlanItem) : PlanDialog()
    data class Compartilhar(val group: PlanGroup) : PlanDialog()
    data object Incomes : PlanDialog()
}

/** Aba Plano: mesma lógica da página do site (renda, grupos, itens, feito e pago). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlanoScreen(api: MuvoApi, ativa: Boolean = true) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("plano", Context.MODE_PRIVATE) }
    // O mês escolhido fica salvo: ao reabrir o app a tela volta para ele (como o ?mes= da versão web).
    var month by remember {
        mutableStateOf(
            prefs.getString("mes", null)?.takeIf { runCatching { YearMonth.parse(it) }.isSuccess } ?: YearMonth.now().toString(),
        )
    }
    LaunchedEffect(month) { prefs.edit().putString("mes", month).apply() }
    var groups by remember { mutableStateOf<List<PlanGroup>>(emptyList()) }
    var itens by remember { mutableStateOf<List<PlanItem>>(emptyList()) }
    var incomes by remember { mutableStateOf<List<Income>>(emptyList()) }
    // Sem splash GIF: o loading.gif + animação infinita pesava e travava a abertura do Plano.
    var loading by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var booting by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var collapsed by remember { mutableStateOf<Set<String>>(emptySet()) }
    var didAutoCollapse by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<PlanDialog?>(null) }
    val listState = rememberLazyListState()
    val temDados = groups.isNotEmpty() || itens.isNotEmpty() || incomes.isNotEmpty()

    // limparErro = false quando a recarga vem de uma ação com erro: senão a mensagem da ação some na hora.
    // splash = true só na primeira carga / troca de mês sem dados ainda; senão refresh silencioso.
    fun reload(target: String, limparErro: Boolean = true, splash: Boolean = false) {
        scope.launch {
            // Nunca monta SplashLoading (GIF). Só barra fina no sticky + lista.
            if (splash && !temDados) loading = true else refreshing = true
            try {
                val data = withContext(Dispatchers.IO) {
                    val g = async { api.planGroups() }
                    val i = async { api.planItems(target) }
                    val r = async { api.planIncomes(target) }
                    Triple(g.await(), i.await(), r.await())
                }
                groups = data.first
                itens = data.second
                incomes = data.third
                if (limparErro) error = null
            } catch (e: Exception) {
                error = e.message ?: "Não foi possível carregar o planejamento."
            } finally {
                loading = false
                refreshing = false
                booting = false
            }
        }
    }

    /** Ação que altera dados: roda no fundo, mostra o erro se falhar e recarrega a lista sem splash. */
    fun mutate(action: () -> Unit) {
        scope.launch {
            try {
                withContext(Dispatchers.IO) { action() }
                error = null
            } catch (e: Exception) {
                error = e.message ?: "Erro ao salvar. Tente novamente."
            }
            reload(month, limparErro = false, splash = false)
        }
    }

    /**
     * Ação rápida (marcar pago, feito ou valor gasto): a mudança aparece na hora e a gravação segue no fundo.
     * Em sucesso não recarrega a lista inteira — o estado local já está certo. Em falha, sincroniza com o servidor.
     */
    fun optimistic(atualiza: () -> Unit, grava: () -> Unit) {
        atualiza()
        scope.launch {
            try {
                withContext(Dispatchers.IO) { grava() }
                error = null
            } catch (e: Exception) {
                error = e.message ?: "Erro ao salvar. Tente novamente."
                reload(month, limparErro = false, splash = false)
            }
        }
    }

    LaunchedEffect(month, ativa) {
        if (!ativa) return@LaunchedEffect
        // Troca de mês: mantém o chrome se já havia dados; só splash na primeira visita.
        didAutoCollapse = false
        reload(month, splash = !temDados)
    }

    // Com muitos itens, começa recolhido: evita montar dezenas de linhas na primeira pintura.
    LaunchedEffect(month, temDados, groups.size, itens.size) {
        if (!didAutoCollapse && temDados && groups.isNotEmpty() && itens.size >= 8) {
            collapsed = groups.map { it.id }.toSet()
            didAutoCollapse = true
        }
    }

    val renda = remember(incomes) { incomes.sumOf { it.amount } }
    val gasto = remember(itens) { itens.sumOf { it.actual } }
    val sobra = renda - gasto
    // Itens agrupados uma vez por mudança de dados, em vez de filtrar a lista inteira para cada grupo.
    val itensPorGrupo = remember(itens) { itens.groupBy { it.groupId } }
    val actualLabels = remember(itens) { itens.associate { it.id to moeda(it.actual) } }

    // Fundo flat: siteBackground (2 radiais) custava overdraw em toda a rolagem.
    Column(modifier = Modifier.fillMaxSize().background(SITE_BACKGROUND)) {
        // Sticky mínimo: só mês + Renda / Gastos / Sobra. O resto rola com a lista.
        CompactPlanoSticky(
            month = month,
            renda = renda,
            gasto = gasto,
            sobra = sobra,
            refreshing = refreshing || (loading && !temDados),
            onPrevious = { month = YearMonth.parse(month).minusMonths(1).toString() },
            onNext = { month = YearMonth.parse(month).plusMonths(1).toString() },
            onOpenIncomes = { dialog = PlanDialog.Incomes },
        )

        CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        LazyColumn(
            state = listState,
            // weight sem fillMaxSize: fillMaxSize+weight na Column estraga a viewport e o fling trava.
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, top = 22.dp, end = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            if (booting && !temDados && error == null) {
                item(key = "boot") {
                    Text(
                        "Carregando planejamento…",
                        style = SiteTiny,
                        color = SITE_MUTED,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            }

            error?.let { message ->
                item(key = "erro") {
                    Text(
                        message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
            }

            item(key = "acoes", contentType = "plano-acoes") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { dialog = PlanDialog.Incomes },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Lucide.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Renda")
                        }
                        OutlinedButton(
                            onClick = { dialog = PlanDialog.NewGroup },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Lucide.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Novo grupo")
                        }
                    }
                    TextButton(
                        onClick = {
                            mutate {
                                val previous = YearMonth.parse(month).minusMonths(1).toString()
                                val copies = api.planItems(previous).filter { !it.installment }
                                if (copies.isEmpty()) throw IllegalStateException("Nenhum item encontrado no mês anterior.")
                                copies.forEach { api.createPlanItem(month, it.groupId, it.name, it.type, it.planned, 0.0) }
                            }
                        },
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Icon(Lucide.RefreshCw, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Repetir mês")
                    }
                }
            }

            item(key = "grupos-header", contentType = "plano-grupos-header") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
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
                    actualLabels = actualLabels,
                    onToggleCollapsed = {
                        collapsed = if (group.id in collapsed) collapsed - group.id else collapsed + group.id
                    },
                    onToggleDone = {
                        val mes = month
                        val feitoAgora = mes !in group.doneMonths
                        optimistic(
                            atualiza = {
                                groups = groups.map { g ->
                                    if (g.id != group.id) g
                                    else g.copy(doneMonths = if (feitoAgora) g.doneMonths + mes else g.doneMonths - mes)
                                }
                                // O site marca todos os itens do grupo como pagos (ou desmarca) junto com o grupo.
                                itens = itens.map { if (it.groupId == group.id) it.copy(paid = feitoAgora) else it }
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
                            atualiza = { itens = itens.map { if (it.id == item.id) it.copy(paid = novoPago) else it } },
                            grava = { api.setPlanItemPaid(item.id, novoPago) },
                        )
                    },
                    onEditActual = { item -> dialog = PlanDialog.EditActual(item) },
                    onItemActions = { item -> dialog = PlanDialog.ItemActions(item) },
                )
            }
        }
        } // CompositionLocalProvider (sem overscroll)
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
                        groups = groups.filter { it.id != d.group.id }
                        itens = itens.filter { it.groupId != d.group.id }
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
                    atualiza = { itens = itens.filter { it.id != d.item.id } },
                    grava = { api.deletePlanItem(d.item.id) },
                )
            },
            onDismiss = { dialog = null },
        )
        is PlanDialog.EditActual -> EditActualDialog(
            item = d.item,
            onSave = { value ->
                dialog = null
                optimistic(
                    atualiza = { itens = itens.map { if (it.id == d.item.id) it.copy(actual = value) else it } },
                    grava = {
                        api.updatePlanItem(d.item.id, d.item.groupId, d.item.name, d.item.type, d.item.planned, value)
                    },
                )
            },
            onDismiss = { dialog = null },
        )
        is PlanDialog.ItemActions -> ItemActionsDialog(
            item = d.item,
            onEdit = {
                dialog = PlanDialog.EditItem(d.item)
            },
            onDelete = {
                dialog = PlanDialog.ConfirmDeleteItem(d.item)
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
                    atualiza = { incomes = incomes.filter { it.id != income.id } },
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

/**
 * Barra sticky do Plano: só mês + Renda / Gastos / Sobra, bem baixa para não roubar a lista.
 * Toque nos valores abre as receitas.
 */
@Composable
private fun CompactPlanoSticky(
    month: String,
    renda: Double,
    gasto: Double,
    sobra: Double,
    refreshing: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenIncomes: () -> Unit,
) {
    val sobraColor = when {
        renda <= 0 -> SITE_MUTED
        sobra >= 0 -> COLOR_SOBRA
        else -> SITE_DESTRUCTIVE
    }
    Column(modifier = Modifier.fillMaxWidth().background(SITE_BACKGROUND)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(40.dp).planoClick(onPrevious),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Lucide.ChevronLeft, contentDescription = "Mês anterior", tint = SITE_MUTED, modifier = Modifier.size(20.dp))
            }
            Text(
                mesLabel(month),
                style = SiteBodyStrong,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier.size(40.dp).planoClick(onNext),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Lucide.ChevronRight, contentDescription = "Próximo mês", tint = SITE_MUTED, modifier = Modifier.size(20.dp))
            }
        }
        // SpaceBetween: Renda | Gastos | Sobra bem separados, sem colunas grudadas.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            CompactMetric(
                label = "Renda",
                value = if (renda > 0) moeda(renda) else "—",
                color = SITE_FOREGROUND,
                onClick = onOpenIncomes,
            )
            CompactMetric(
                label = "Gastos",
                value = moeda(gasto),
                color = SITE_FOREGROUND,
                alignCenter = true,
            )
            CompactMetric(
                label = "Sobra",
                value = if (renda > 0) moeda(sobra) else "—",
                color = sobraColor,
                alignEnd = true,
            )
        }
        if (refreshing) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(SITE_MUTED.copy(alpha = 0.35f)),
            )
        } else {
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SITE_CARD_BORDER))
        }
    }
}

@Composable
private fun CompactMetric(
    label: String,
    value: String,
    color: Color,
    alignEnd: Boolean = false,
    alignCenter: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val align = when {
        alignEnd -> Alignment.End
        alignCenter -> Alignment.CenterHorizontally
        else -> Alignment.Start
    }
    Column(
        modifier = modifier.then(if (onClick != null) Modifier.planoClick(onClick) else Modifier),
        horizontalAlignment = align,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label.uppercase(), style = SiteLabel.copy(fontSize = 10.sp, lineHeight = 12.sp), color = SITE_MUTED)
        Text(
            value,
            style = SiteBodyStrong,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
    actualLabels: Map<String, String>,
    onToggleCollapsed: () -> Unit,
    onToggleDone: () -> Unit,
    onAddItem: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTogglePaid: (PlanItem) -> Unit,
    onEditActual: (PlanItem) -> Unit,
    onItemActions: (PlanItem) -> Unit,
) {
    val actual = groupItems.sumOf { it.actual }
    val planned = groupItems.sumOf { it.planned }
    val done = month in group.doneMonths
    val color = parseGroupColor(group.color)
    val formaCartao = RoundedCornerShape(14.dp)

    // Fechado: toque no corpo expande; botão + adiciona item sem precisar abrir o grupo (como no site).
    if (collapsed) {
        item(key = "grupo-${group.id}-fechado", contentType = "grupo-fechado") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(formaCartao)
                    .background(SITE_CARD_BG)
                    .border(1.dp, SITE_CARD_BORDER, formaCartao)
                    .padding(start = 4.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f).planoClick(onToggleCollapsed).padding(start = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            Lucide.ChevronDown,
                            contentDescription = "Expandir ${group.name}",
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
                                color = if (done) SITE_MUTED else SITE_FOREGROUND,
                                maxLines = 1,
                            )
                        }
                        Text(
                            "${if (planned > 0) "planejado ${moeda(planned)} · " else ""}${groupItems.size} ${if (groupItems.size == 1) "item" else "itens"}",
                            style = SiteMicro,
                            color = SITE_MUTED,
                            modifier = Modifier.padding(top = 4.dp),
                            maxLines = 1,
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(end = 4.dp),
                    ) {
                        Text(moeda(actual), style = SiteBodyStrong, fontWeight = FontWeight.Black, maxLines = 1)
                        Text(if (done) "concluído" else "gasto", style = SiteMicro, color = if (done) COLOR_SOBRA else SITE_MUTED)
                    }
                }
                GroupAddButton(groupName = group.name, onClick = onAddItem)
            }
        }
        item(key = "grupo-${group.id}-espaco", contentType = "grupo-espaco") {
            Spacer(Modifier.fillMaxWidth().height(12.dp))
        }
        return
    }

    item(key = "grupo-${group.id}-topo", contentType = "grupo-topo") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SITE_CARD_BG, RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                .border(1.dp, SITE_CARD_BORDER, RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f).planoClick(onToggleCollapsed).padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            Lucide.ChevronUp,
                            contentDescription = "Recolher ${group.name}",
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
                                color = if (done) SITE_MUTED else SITE_FOREGROUND,
                                maxLines = 1,
                            )
                        }
                        Text(
                            "${if (planned > 0) "planejado ${moeda(planned)} · " else ""}${groupItems.size} ${if (groupItems.size == 1) "item" else "itens"}",
                            style = SiteMicro,
                            color = SITE_MUTED,
                            modifier = Modifier.padding(top = 4.dp),
                            maxLines = 1,
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(end = 4.dp),
                    ) {
                        Text(moeda(actual), style = SiteBodyStrong, fontWeight = FontWeight.Black, maxLines = 1)
                        Text(if (done) "concluído" else "gasto", style = SiteMicro, color = if (done) COLOR_SOBRA else SITE_MUTED)
                    }
                }
                GroupAddButton(groupName = group.name, onClick = onAddItem)
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (done) "Feito" else "Marcar como feito",
                    style = SiteMicro,
                    color = if (done) COLOR_SOBRA else SITE_MUTED,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.planoClick(onToggleDone).padding(vertical = 10.dp, horizontal = 4.dp),
                )
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier.size(40.dp).planoClick(onShare),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Lucide.Share2, contentDescription = "Compartilhar ${group.name} no WhatsApp", tint = SITE_MUTED, modifier = Modifier.size(16.dp))
                }
                Text("Editar grupo", style = SiteMicro, color = SITE_MUTED, modifier = Modifier.planoClick(onEdit).padding(vertical = 10.dp, horizontal = 8.dp))
                Text("Excluir", style = SiteMicro, color = SITE_MUTED, modifier = Modifier.planoClick(onDelete).padding(vertical = 10.dp, horizontal = 8.dp))
            }
        }
    }

    if (groupItems.isEmpty()) {
        item(key = "grupo-${group.id}-vazio", contentType = "grupo-vazio") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SITE_CARD_BG)
                    .planoClick(onAddItem)
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Lucide.Plus, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Adicionar o primeiro item", style = SiteMicro, color = SITE_MUTED, fontWeight = FontWeight.SemiBold)
            }
        }
    } else {
        items(
            items = groupItems,
            key = { "item-${it.id}" },
            contentType = { "plano-item" },
        ) { item ->
            ItemRow(
                name = item.name,
                paid = item.paid,
                fixo = item.type == "fixo",
                actualLabel = actualLabels[item.id] ?: moeda(item.actual),
                onTogglePaid = { onTogglePaid(item) },
                onEditActual = { onEditActual(item) },
                onItemActions = { onItemActions(item) },
            )
        }
        item(key = "grupo-${group.id}-add", contentType = "grupo-add") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SITE_CARD_BG)
                    .planoClick(onAddItem)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(Lucide.Plus, contentDescription = null, tint = SITE_FOREGROUND, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Adicionar item", style = SiteMicro, color = SITE_FOREGROUND, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    item(key = "grupo-${group.id}-rodape", contentType = "grupo-rodape") {
        val formaBase = RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .background(SITE_CARD_BG, formaBase)
                .border(1.dp, SITE_CARD_BORDER, formaBase),
        )
    }
    item(key = "grupo-${group.id}-espaco", contentType = "grupo-espaco") {
        Spacer(Modifier.fillMaxWidth().height(12.dp))
    }
}

/** CTA claro para novo item — sempre no cabeçalho, grupo aberto ou fechado. */
@Composable
private fun GroupAddButton(groupName: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, SITE_CARD_BORDER, RoundedCornerShape(10.dp))
            .planoClick(onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            Lucide.Plus,
            contentDescription = "Adicionar item em $groupName",
            tint = SITE_FOREGROUND,
            modifier = Modifier.size(16.dp),
        )
        Text("Item", style = SiteMicro, color = SITE_FOREGROUND, fontWeight = FontWeight.SemiBold)
    }
}

/** Clique sem ripple — o ripple Material custava GPU na lista do Plano. */
@Composable
private fun Modifier.planoClick(onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    return clickable(interactionSource = interaction, indication = null, onClick = onClick)
}

/**
 * Linha mínima no fling: uma Row, sem long-press (combinedClickable atrasa o gesto de scroll).
 * Toque no nome/valor edita; ⋮ abre ações; círculo marca pago.
 */
@Composable
private fun ItemRow(
    name: String,
    paid: Boolean,
    fixo: Boolean,
    actualLabel: String,
    onTogglePaid: () -> Unit,
    onEditActual: () -> Unit,
    onItemActions: () -> Unit,
) {
    val typeColor = if (fixo) COLOR_FIXO else COLOR_VARIAVEL
    val nomeColor = if (paid) SITE_MUTED else SITE_FOREGROUND
    val checkColor = if (paid) Color(0xFF34D399) else SITE_MUTED

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(SITE_CARD_BG)
            .padding(start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .planoClick(onTogglePaid),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .border(2.dp, checkColor, CircleShape)
                    .then(if (paid) Modifier.background(checkColor.copy(alpha = 0.25f), CircleShape) else Modifier),
            )
        }
        Box(modifier = Modifier.padding(end = 8.dp).size(6.dp).background(typeColor, CircleShape))
        Text(
            name,
            style = SiteBody,
            fontWeight = FontWeight.Medium,
            color = nomeColor,
            maxLines = 1,
            modifier = Modifier
                .weight(1f)
                .planoClick(onEditActual)
                .padding(vertical = 12.dp),
        )
        Text(
            actualLabel,
            style = SiteBodyStrong,
            color = SITE_FOREGROUND,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier
                .planoClick(onEditActual)
                .padding(horizontal = 8.dp, vertical = 12.dp),
        )
        Box(
            modifier = Modifier.size(40.dp).planoClick(onItemActions),
            contentAlignment = Alignment.Center,
        ) {
            Text("⋮", color = SITE_MUTED, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** Dialog instantâneo (sem ModalBottomSheet / animação Material). */
@Composable
private fun PlanoInstantDialog(
    titulo: String,
    descricao: String? = null,
    onDismiss: () -> Unit,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = true),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .planoClick(onDismiss)
                .imePadding(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val forma = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
            val consume = remember { MutableInteractionSource() }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SITE_CARD_BG, forma)
                    .border(1.dp, SITE_CARD_BORDER, forma)
                    .clickable(interactionSource = consume, indication = null, onClick = {})
                    .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 28.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                content = {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(titulo, style = SiteCardTitle.copy(fontSize = 20.sp, lineHeight = 24.sp))
                            if (descricao != null) {
                                Text(descricao, style = SiteSub, color = SITE_MUTED)
                            }
                        }
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape).planoClick(onDismiss),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Lucide.X, contentDescription = "Fechar", tint = SITE_MUTED, modifier = Modifier.size(20.dp))
                        }
                    }
                    conteudo()
                },
            )
        }
    }
}

@Composable
private fun EditActualDialog(
    item: PlanItem,
    onSave: (Double) -> Unit,
    onDismiss: () -> Unit,
) {
    var valor by remember(item.id, item.actual) { mutableStateOf(valorMonetarioEditavel(item.actual)) }
    PlanoInstantDialog(titulo = item.name, descricao = "Atualize o gasto real do mês", onDismiss = onDismiss) {
        SiteCampo(
            rotulo = "Gasto real",
            valor = valor,
            onValor = { valor = it },
            prefixo = "R$",
            tecladoNumerico = true,
            grande = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
            Button(
                onClick = { onSave(parseMoeda(valor) ?: 0.0) },
                modifier = Modifier.weight(1f),
            ) { Text("Salvar") }
        }
    }
}

@Composable
private fun ItemActionsDialog(
    item: PlanItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    PlanoInstantDialog(titulo = item.name, descricao = "Ações do item", onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onEdit,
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
                        .planoClick(onDelete),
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

    SiteSheet(
        titulo = "Renda de ${mesLabel(month)}",
        descricao = "Cadastre salário, freelance e outras entradas do mês.",
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SiteRotuloCampo("Total do mês")
                Text(moeda(total), style = SiteNumberMd)
            }
            if (incomes.isEmpty()) {
                EstadoVazioTracejado(
                    titulo = "Nenhuma renda neste mês",
                    texto = "Preencha a referência e o valor abaixo, ou copie do mês anterior.",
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
                ) { Text("Adicionar renda") }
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
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color(0xFF8B5CF6))
