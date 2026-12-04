package com.muvo.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muvo.app.data.BotActionItem
import com.muvo.app.data.BotMessage
import com.muvo.app.data.GenieSource
import com.muvo.app.data.Income
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.PlanGroup
import com.muvo.app.data.PlanItem
import com.muvo.app.data.addPlanIncomeReturning
import com.muvo.app.data.botChat
import com.muvo.app.data.createPlanGroupReturning
import com.muvo.app.data.createPlanItem
import com.muvo.app.data.deleteGeniePhrase
import com.muvo.app.data.deletePlanGroup
import com.muvo.app.data.deletePlanIncomeReturning
import com.muvo.app.data.deletePlanItem
import com.muvo.app.data.geniePhrases
import com.muvo.app.data.genieSearch
import com.muvo.app.data.marketCdi
import com.muvo.app.data.reportGenieMiss
import com.muvo.app.data.saveGeniePhrase
import com.muvo.app.data.setRiskProfile
import com.muvo.app.data.updatePlanItem
import com.muvo.app.data.voteGenieKnowledge
import com.muvo.app.genie.Answer
import com.muvo.app.genie.AnswerLine
import com.muvo.app.genie.FALLBACK_CDI
import com.muvo.app.genie.ServerRouteContext
import com.muvo.app.genie.answerToText
import com.muvo.app.genie.ehFallbackSemIa
import com.muvo.app.genie.replyAsksQuestion
import com.muvo.app.genie.shouldAskServerFirst
import com.muvo.app.genie.FollowUp
import com.muvo.app.genie.GenieCmd
import com.muvo.app.genie.GenieMemory
import com.muvo.app.genie.LearnedPhrase
import com.muvo.app.genie.ParsedItem
import com.muvo.app.genie.PlanGroupSnap
import com.muvo.app.genie.PlanItemSnap
import com.muvo.app.genie.PlanSnapshot
import com.muvo.app.genie.answer
import com.muvo.app.genie.applyLearned
import com.muvo.app.genie.asksExample
import com.muvo.app.genie.buildSearchQuery
import com.muvo.app.genie.findGroup
import com.muvo.app.genie.findItem
import com.muvo.app.genie.followUp
import com.muvo.app.genie.groupCalcNumbers
import com.muvo.app.genie.guessType
import com.muvo.app.genie.looksLikeRephrase
import com.muvo.app.genie.looksLikeWebQuestion
import com.muvo.app.genie.money
import com.muvo.app.genie.normalize
import com.muvo.app.genie.parseGenie
import com.muvo.app.genie.plain
import com.muvo.app.genie.suggest
import com.muvo.app.genie.termAnswer
import com.muvo.app.genie.termById
import com.muvo.app.genie.termExample
import com.muvo.app.genie.toTemplate
import com.muvo.app.json.JSONArray
import com.muvo.app.json.JSONObject
import com.muvo.app.plataforma.Armazenamento
import com.muvo.app.plataforma.DispatcherIO
import com.muvo.app.plataforma.abrirLink
import com.muvo.app.plataforma.copiarTexto
import com.muvo.app.recursos.Res
import com.muvo.app.recursos.genio_avatar
import com.muvo.app.recursos.genio_lampada_full
import com.muvo.app.tempo.LocalDate
import com.muvo.app.tempo.YearMonth
import com.muvo.app.tempo.agoraMs
import com.muvo.app.ui.icons.Lucide
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import kotlin.math.abs
import kotlin.math.round

private val EMERALD = Color(0xFF10B981)
private val VISOR_BG = Color(0x0DFFFFFF)
private val VISOR_BORDER = Color(0x1AFFFFFF)
private val USER_BUBBLE_BG = Color(0xFF222222)
private val INPUT_BG = Color(0x12FFFFFF)

private val GROUP_IDEAS = listOf("LAZER", "SAÚDE", "ASSINATURAS", "EDUCAÇÃO", "PETS", "VIAGEM", "FILHOS", "INVESTIMENTOS")

private val EXAMPLES = listOf(
    "quanto posso gastar por dia?",
    "15% de 3.000",
    "adicionar Netflix 55 em Assinaturas",
    "gastei 80 no mercado",
    "criar grupo Lazer",
    "se eu cortar 20% dos variáveis?",
    "500 por mês a 1% ao mês por 2 anos",
    "parcela de 10.000 em 12x a 2% ao mês",
)

private val BOT_EXAMPLES = listOf(
    "Me mostre a visão da minha carteira.",
    "Onde devo aportar este mês?",
    "Quais são meus avisos agora?",
    "Como está a minha meta de renda?",
)

private val KEYS = listOf("C", "⌫", "%", "÷", "7", "8", "9", "×", "4", "5", "6", "−", "1", "2", "3", "+", "( )", "0", ",", "=")

private data class GenieTarget(
    val id: String,
    val name: String,
    val groupId: String,
    val groupName: String,
    val type: String,
    val planned: Double,
    val actual: Double,
    val field: String,
    val base: Double,
)

private sealed class GeniePending {
    data object GroupName : GeniePending()
    data class Item(val group: String?) : GeniePending()
    data class ItemValue(val name: String, val group: String?) : GeniePending()
    data class SpendValue(val name: String, val group: String?) : GeniePending()
    data class SpendName(val value: Double, val group: String?) : GeniePending()
    data class IncomeValue(val description: String?) : GeniePending()
}

private data class GenieRetry(val cmd: GenieCmd, val fromGroup: String)

private sealed class GenieMsg {
    abstract val id: String

    data class User(override val id: String, val text: String) : GenieMsg()
    data class AnswerMsg(override val id: String, val answer: Answer) : GenieMsg()
    data class Action(
        override val id: String,
        val title: String,
        val lines: List<String>,
        val undo: (suspend () -> Unit)? = null,
        val undone: Boolean = false,
        val retry: GenieRetry? = null,
    ) : GenieMsg()

    data class Pick(
        override val id: String,
        val prompt: String,
        val cmd: GenieCmd,
        val done: Boolean = false,
        val exclude: String? = null,
        val cancelled: Boolean = false,
        val suggested: String? = null,
    ) : GenieMsg()

    data class Ask(
        override val id: String,
        val prompt: String,
        val hint: String? = null,
        val chips: List<String> = emptyList(),
    ) : GenieMsg()

    data class RealAsk(
        override val id: String,
        val group: String,
        val batch: List<GenieTarget>,
        val done: String? = null,
    ) : GenieMsg()

    data class Confirm(
        override val id: String,
        val title: String,
        val detail: String,
        val label: String,
        val run: (suspend () -> Unit)? = null,
        val done: Boolean = false,
    ) : GenieMsg()

    data class Learned(
        override val id: String,
        val said: String,
        val means: String,
        val phrase: String,
        val forgotten: Boolean = false,
    ) : GenieMsg()

    data class Web(
        override val id: String,
        val query: String,
        val answer: String,
        val sources: List<GenieSource>,
        val learned: Boolean = false,
        val knowledgeId: Int? = null,
        val vote: String? = null,
    ) : GenieMsg()

    data class BotReplyMsg(
        override val id: String,
        val text: String,
        val actions: List<BotActionItem> = emptyList(),
    ) : GenieMsg()

    data class Error(override val id: String, val text: String) : GenieMsg()
}

private data class GenieSession(
    val group: String? = null,
    val realAll: Boolean = false,
    val realGroups: List<String> = emptyList(),
    val decided: List<String> = emptyList(),
    val quiet: Boolean = false,
)

private data class GenieIncomeMem(val cmd: GenieCmd.AddIncome, val undo: suspend () -> Unit)

private data class GenieMemState(
    val target: GenieTarget? = null,
    val batch: List<GenieTarget> = emptyList(),
    val group: String? = null,
    val last: String? = null,
    val income: GenieIncomeMem? = null,
    val recent: String? = null,
    val lastTerm: String? = null,
)

private data class LastCalc(val label: String, val value: String, val raw: Double)

private var uidSeq = 0
private fun newUid(): String = "g-${agoraMs()}-${++uidSeq}"
private fun sameName(a: String, b: String): Boolean = normalize(a) == normalize(b)
private fun withName(list: List<String>, name: String): List<String> =
    if (list.any { sameName(it, name) }) list else list + name

private fun asInput(v: Double): String {
    val cents = round(v * 100.0).toLong()
    if (cents % 100L == 0L) return (cents / 100L).toString()
    val sign = if (cents < 0) "-" else ""
    val a = abs(cents)
    val whole = a / 100L
    val dec = (a % 100L).toString().padStart(2, '0').trimEnd('0')
    return "$sign$whole,$dec"
}

/** Botão flutuante circular do Muvo Gênio (avatar branco com borda de destaque). */
@Composable
fun PlanGenieFab(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(56.dp)
            .shadow(10.dp, CircleShape)
            .clip(CircleShape)
            .background(Color.White)
            .border(2.dp, SITE_FOREGROUND, CircleShape)
            .clickable(onClick = onClick),
    ) {
        Image(
            painter = painterResource(Res.drawable.genio_avatar),
            contentDescription = "Abrir Muvo Gênio, a calculadora do planejamento",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanGenieOverlay(
    api: MuvoApi,
    userId: String,
    month: String,
    monthLabel: String,
    salary: Double,
    groups: List<PlanGroup>,
    items: List<PlanItem>,
    incomes: List<Income>,
    colors: List<String>,
    onReloadGroups: suspend () -> Unit,
    onReloadItems: suspend () -> Unit,
    onIncomes: (List<Income>) -> Unit,
    onOpenInvestir: () -> Unit = {},
    onClose: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val g = remember { GenieController(scope, api, Armazenamento("muvo_genio")) }
    g.sync(userId, month, monthLabel, salary, groups, items, incomes, colors, onReloadGroups, onReloadItems, onIncomes, onOpenInvestir, onClose)
    GenieOverlayContent(
        g, userId, month, monthLabel, salary, groups, items, incomes, colors, api,
        onReloadGroups, onReloadItems, onIncomes, onOpenInvestir, onClose,
    )
}


private class GenieController(
    val scope: CoroutineScope,
    val api: MuvoApi,
    val prefs: Armazenamento,
) {
    var userId: String = ""
    var month: String = ""
    var monthLabel: String = ""
    var salary: Double = 0.0
    var groups: List<PlanGroup> = emptyList()
    var items: List<PlanItem> = emptyList()
    var incomes: List<Income> = emptyList()
    var colors: List<String> = emptyList()
    var onReloadGroups: suspend () -> Unit = {}
    var onReloadItems: suspend () -> Unit = {}
    var onIncomes: (List<Income>) -> Unit = {}
    var onOpenInvestir: () -> Unit = {}
    var onClose: () -> Unit = {}

    fun sync(
        userId: String,
        month: String,
        monthLabel: String,
        salary: Double,
        groups: List<PlanGroup>,
        items: List<PlanItem>,
        incomes: List<Income>,
        colors: List<String>,
        onReloadGroups: suspend () -> Unit,
        onReloadItems: suspend () -> Unit,
        onIncomes: (List<Income>) -> Unit,
        onOpenInvestir: () -> Unit,
        onClose: () -> Unit,
    ) {
        this.userId = userId
        this.month = month
        this.monthLabel = monthLabel
        this.salary = salary
        this.groups = groups
        this.items = items
        this.incomes = incomes
        this.colors = colors
        this.onReloadGroups = onReloadGroups
        this.onReloadItems = onReloadItems
        this.onIncomes = onIncomes
        this.onOpenInvestir = onOpenInvestir
        this.onClose = onClose
    }

    var cdiAnual by mutableStateOf(FALLBACK_CDI)
    var inputField by mutableStateOf(TextFieldValue(""))
    val input: String get() = inputField.text
    var keypad by mutableStateOf(false)
    var busy by mutableStateOf(false)
    var msgs by mutableStateOf<List<GenieMsg>>(emptyList())
    var lastCalc by mutableStateOf<LastCalc?>(null)
    var pending by mutableStateOf<GeniePending?>(null)
    var session by mutableStateOf(GenieSession())
    var mem by mutableStateOf(GenieMemState())
    var learned by mutableStateOf<List<LearnedPhrase>>(emptyList())
    var missRef by mutableStateOf<Pair<String, Long>?>(null)
    var serverTriedFor by mutableStateOf<String?>(null)
    var hydratedKey by mutableStateOf<String?>(null)
    var copiedBanner by mutableStateOf(false)


    val storeKey: String get() = "muvo-genio:${userId.ifBlank { "local" }}:$month"
    val today: LocalDate = LocalDate.now()
    val daysInMonth: Int get() = runCatching { YearMonth.parse(month).atEndOfMonth().dayOfMonth }.getOrDefault(30)
    val snapshot: PlanSnapshot
        get() = PlanSnapshot(
            month = month,
            monthLabel = monthLabel,
            salary = salary,
            groups = groups.map { PlanGroupSnap(it.id, it.name) },
            items = items.map { PlanItemSnap(it.id, it.name, it.groupId, it.type, it.planned, it.actual) },
            todayYear = today.year,
            todayMonth = today.monthValue,
            todayDay = today.dayOfMonth,
            daysInMonth = daysInMonth,
        )
    val groupNames: List<String> get() = groups.map { it.name }
    val knownNames: List<String> get() = items.map { it.name } + groupNames

    fun withLastInput(text: String): String {
        val t = text.trim()
        val last = lastCalc
        return if (last != null && Regex("""^([+\-−*/×÷^]|x\s)""").containsMatchIn(t)) {
            "${asInput(last.raw)} $t"
        } else t
    }

    fun paidIn(groupName: String?, explicit: Boolean = false): Boolean =
        explicit || session.realAll || (groupName != null && session.realGroups.any { sameName(it, groupName) })

    fun shouldAskReal(groupName: String): Boolean =
        !session.realAll && !session.quiet &&
            !session.decided.any { sameName(it, groupName) } &&
            !session.realGroups.any { sameName(it, groupName) }

    fun push(vararg newMsgs: GenieMsg) {
        msgs = msgs + newMsgs
    }

    fun patchMsg(id: String, transform: (GenieMsg) -> GenieMsg) {
        msgs = msgs.map { if (it.id == id) transform(it) else it }
    }

    fun showAnswer(a: Answer) {
        push(GenieMsg.AnswerMsg(newUid(), a))
        if (a.raw != null && a.value != null) {
            lastCalc = LastCalc(a.title, a.value, a.raw)
            mem = mem.copy(recent = "calc")
        }
    }

    fun clearChat() {
        msgs = emptyList()
        pending = null
        lastCalc = null
        session = GenieSession()
        mem = GenieMemState()
        prefs.gravar(storeKey, null)
    }

    fun learn(miss: String, means: String) {
        val tpl = toTemplate(miss, means) ?: return
        learned = listOf(tpl) + learned.filter { it.phrase != tpl.phrase }
        scope.launch(DispatcherIO) { runCatching { api.saveGeniePhrase(tpl.phrase, tpl.rewrite) } }
        push(GenieMsg.Learned(newUid(), miss, means, tpl.phrase))
    }

    fun forget(msg: GenieMsg.Learned) {
        learned = learned.filter { it.phrase != msg.phrase }
        patchMsg(msg.id) { if (it is GenieMsg.Learned) it.copy(forgotten = true) else it }
        scope.launch(DispatcherIO) { runCatching { api.deleteGeniePhrase(msg.phrase) } }
    }

    suspend fun createGroup(name: String, offset: Int = 0): PlanGroup = withContext(DispatcherIO) {
        val color = colors[(groups.size + offset) % colors.size]
        api.createPlanGroupReturning(name.trim().uppercase(), color)
    }

    suspend fun resolveGroup(name: String?): Pair<PlanGroup, Boolean>? {
        if (name != null) {
            val found = findGroup(name, groupNames)
            if (found != null) return groups.first { it.name == found } to false
            return createGroup(name) to true
        }
        if (groups.size == 1) return groups[0] to false
        if (groups.isEmpty()) return createGroup("GERAL") to true
        return null
    }

    suspend fun markPaidList(targets: List<GenieTarget>): Boolean {
        val m = mem
        val list = targets.mapNotNull { t ->
            val row = items.find { it.id == t.id } ?: return@mapNotNull null
            t.copy(name = row.name, type = row.type, planned = row.planned, actual = row.actual)
        }.filter { it.planned > 0 && it.actual != it.planned }
        if (list.isEmpty()) return false
        withContext(DispatcherIO) {
            for (t in list) {
                api.updatePlanItem(t.id, t.groupId, t.name, t.type, t.planned, t.planned)
            }
        }
        onReloadItems()
        val done = list.map { it.copy(actual = it.planned, field = "actual", base = it.actual) }
        mem = m.copy(
            recent = "action",
            target = done.last(),
            batch = if (m.last == "addItems") done else m.batch,
        )
        push(
            GenieMsg.Action(
                id = newUid(),
                title = if (list.size == 1) "${list[0].name}: gasto real igual ao planejado" else "${list.size} itens com gasto real igual ao planejado",
                lines = list.map { "${it.name} · gasto ${money(it.actual)} → ${money(it.planned)}" },
                undo = {
                    withContext(DispatcherIO) {
                        for (t in list) {
                            api.updatePlanItem(t.id, t.groupId, t.name, t.type, t.planned, t.actual)
                        }
                    }
                    onReloadItems()
                    mem = mem.copy(recent = "action", target = list.last(), batch = m.batch)
                },
            ),
        )
        val answered = msgs.filterIsInstance<GenieMsg.RealAsk>()
            .filter { it.done == null && it.batch.any { b -> list.any { t -> t.id == b.id } } }
        answered.forEach { x -> patchMsg(x.id) { if (it is GenieMsg.RealAsk) it.copy(done = "these") else it } }
        if (answered.isNotEmpty()) {
            session = session.copy(
                decided = answered.fold(session.decided) { acc, x -> withName(acc, x.group) },
            )
        }
        return true
    }

    fun askReal(groupName: String, batch: List<GenieTarget>) {
        val open = msgs.filterIsInstance<GenieMsg.RealAsk>()
            .filter { it.done == null && sameName(it.group, groupName) }
        open.forEach { m -> patchMsg(m.id) { if (it is GenieMsg.RealAsk) it.copy(done = "moved") else it } }
        val earlier = open.flatMap { it.batch }.filter { t -> batch.none { b -> b.id == t.id } }
        push(GenieMsg.RealAsk(newUid(), groupName, earlier + batch))
    }

    suspend fun answerReal(msg: GenieMsg.RealAsk, choice: String) {
        if (msg.done != null) return
        patchMsg(msg.id) { if (it is GenieMsg.RealAsk) it.copy(done = choice) else it }
        session = session.copy(
            decided = withName(session.decided, msg.group),
            realGroups = if (choice == "always" || (choice == "these" && msg.batch.isEmpty())) {
                withName(session.realGroups, msg.group)
            } else session.realGroups,
        )
        if (choice == "no") {
            showAnswer(
                Answer(
                    title = "Certo: itens de ${msg.group} entram só como planejado.",
                    note = "Quando pagar, diga \"gastei 50 em Netflix\" ou \"coloque como real\".",
                ),
            )
            return
        }
        if (msg.batch.isNotEmpty()) markPaidList(msg.batch)
        if (choice == "always" || msg.batch.isEmpty()) {
            showAnswer(
                Answer(
                    title = "Combinado: os próximos itens de ${msg.group} entram como planejado e gasto real.",
                    note = "Para parar, diga \"voltar ao planejado\" ou toque em Parar, acima do campo.",
                ),
            )
        }
    }

    suspend fun addItems(rawCmd: GenieCmd.AddItems) {
        val focus = session.group
        val cmd = if (rawCmd.group == null && focus != null && groups.any { it.name == focus }) {
            rawCmd.copy(group = focus, bare = false)
        } else rawCmd

        if (cmd.group == null && groups.isNotEmpty()) {
            val suggested = groups.find { it.name == mem.group }?.name
            if (cmd.bare || (suggested != null && groups.size > 1)) {
                val list = cmd.items.joinToString(", ") { "${it.name} (${money(it.value)})" }
                val how = if (paidIn(suggested, cmd.paid)) " como planejado e gasto real" else ""
                push(
                    GenieMsg.Pick(
                        id = newUid(),
                        prompt = if (suggested != null) "Adicionar $list em $suggested$how?" else "Em qual grupo coloco $list$how?",
                        cmd = cmd,
                        suggested = suggested,
                    ),
                )
                return
            }
        }
        val target = resolveGroup(cmd.group)
        if (target == null) {
            val names = cmd.items.joinToString(", ") { it.name }
            push(GenieMsg.Pick(newUid(), "Em qual grupo coloco $names?", cmd))
            return
        }
        val (group, created) = target
        val paid = paidIn(group.name, cmd.paid)
        val rows = withContext(DispatcherIO) {
            cmd.items.map { it ->
                api.createPlanItem(
                    month = month,
                    groupId = group.id,
                    name = it.name,
                    type = guessType(it.name, it.type),
                    planned = it.value,
                    actual = if (paid) it.value else 0.0,
                )
            }
        }
        if (created) onReloadGroups()
        onReloadItems()
        val batch = cmd.items.mapIndexed { i, it ->
            GenieTarget(
                id = rows[i].id,
                name = it.name,
                groupId = group.id,
                groupName = group.name,
                type = guessType(it.name, it.type),
                planned = it.value,
                actual = if (paid) it.value else 0.0,
                field = "planned",
                base = 0.0,
            )
        }
        mem = mem.copy(recent = "action", last = "addItems", group = group.name, target = batch.last(), batch = batch)
        push(
            GenieMsg.Action(
                id = newUid(),
                title = "${if (created) "Criei o grupo ${group.name} e adicionei" else "Adicionei"} ${if (rows.size == 1) "1 item" else "${rows.size} itens"}${if (created) "" else " em ${group.name}"}",
                lines = cmd.items.map { it ->
                    val tipo = if (guessType(it.name, it.type) == "fixo") "fixo" else "variável"
                    val modo = if (paid) "planejado e gasto real" else "planejado"
                    val calc = if (it.calc != null) " (${it.calc})" else ""
                    "${it.name} · ${money(it.value)} $modo$calc · $tipo"
                },
                undo = {
                    withContext(DispatcherIO) {
                        for (r in rows) api.deletePlanItem(r.id)
                        if (created) api.deletePlanGroup(group.id)
                    }
                    if (created) onReloadGroups()
                    onReloadItems()
                },
                retry = GenieRetry(cmd.copy(group = null), group.name),
            ),
        )
        if (!paid && shouldAskReal(group.name)) askReal(group.name, batch)
    }

    suspend fun spend(cmd: GenieCmd.Spend) {
        val gid = cmd.group?.let { gName -> groups.find { it.name == findGroup(gName, groupNames) }?.id }
        val found = findItem(cmd.name, snapshot.items, gid)
        if (found != null) {
            val prev = found.actual
            val next = if (cmd.value == null) found.planned else round((prev + cmd.value) * 100.0) / 100.0
            withContext(DispatcherIO) {
                api.updatePlanItem(found.id, found.groupId, found.name, found.type, found.planned, next)
            }
            onReloadItems()
            val groupName = groups.find { it.id == found.groupId }?.name ?: ""
            mem = mem.copy(
                recent = "action",
                last = "spend",
                group = groupName.ifEmpty { mem.group },
                target = GenieTarget(
                    id = found.id,
                    name = found.name,
                    groupId = found.groupId,
                    groupName = groupName,
                    type = found.type,
                    planned = found.planned,
                    actual = next,
                    field = "actual",
                    base = if (cmd.value == null) 0.0 else prev,
                ),
            )
            val over = found.planned > 0 && next > found.planned
            val lines = buildList {
                if (cmd.calc != null) add("Conta: ${cmd.calc} = ${money(cmd.value ?: 0.0)}")
                add("Gasto ${money(prev)} → ${money(next)}")
                add(
                    if (found.planned > 0) {
                        if (over) "Passou ${money(next - found.planned)} do planejado" else "Ainda cabe ${money(found.planned - next)}"
                    } else "Sem valor planejado",
                )
            }
            push(
                GenieMsg.Action(
                    id = newUid(),
                    title = if (cmd.value == null) "${found.name} marcado como pago" else "${found.name}: + ${money(cmd.value)}",
                    lines = lines,
                    undo = {
                        withContext(DispatcherIO) {
                            api.updatePlanItem(found.id, found.groupId, found.name, found.type, found.planned, prev)
                        }
                        onReloadItems()
                    },
                ),
            )
            return
        }
        if (cmd.value == null) {
            showAnswer(
                Answer(
                    title = "Não encontrei \"${cmd.name}\" em $monthLabel.",
                    note = "Diga o valor para eu criar o item, por exemplo \"gastei 50 em ${cmd.name}\".",
                ),
            )
            return
        }
        val target = resolveGroup(cmd.group)
        if (target == null) {
            push(GenieMsg.Pick(newUid(), "\"${cmd.name}\" ainda não existe. Em qual grupo eu crio?", cmd))
            return
        }
        val (group, created) = target
        val capName = cmd.name.replaceFirstChar { it.uppercaseChar() }
        val itemType = guessType(cmd.name, null)
        val row = withContext(DispatcherIO) {
            api.createPlanItem(month, group.id, capName, itemType, 0.0, cmd.value)
        }
        if (created) onReloadGroups()
        onReloadItems()
        mem = mem.copy(
            recent = "action",
            last = "spend",
            group = group.name,
            target = GenieTarget(
                id = row.id,
                name = capName,
                groupId = group.id,
                groupName = group.name,
                type = itemType,
                planned = 0.0,
                actual = cmd.value,
                field = "actual",
                base = 0.0,
            ),
        )
        val lines = buildList {
            if (cmd.calc != null) add("Conta: ${cmd.calc} = ${money(cmd.value)}")
            add("Item novo em ${group.name}, sem valor planejado")
        }
        push(
            GenieMsg.Action(
                id = newUid(),
                title = "Lancei ${money(cmd.value)} em ${cmd.name}",
                lines = lines,
                undo = {
                    withContext(DispatcherIO) {
                        api.deletePlanItem(row.id)
                        if (created) api.deletePlanGroup(group.id)
                    }
                    if (created) onReloadGroups()
                    onReloadItems()
                },
                retry = GenieRetry(cmd.copy(group = null), group.name),
            ),
        )
    }

    suspend fun createGroupsCmd(names: List<String>) {
        val fresh = names.filter { n -> groupNames.none { g -> normalize(g) == normalize(n) } }
        val existing = names.filter { it !in fresh }
        if (fresh.isEmpty()) {
            val plural = existing.size == 1
            showAnswer(Answer(title = "${existing.joinToString(", ") { it.uppercase() }} já ${if (plural) "existe" else "existem"}."))
            return
        }
        val created = mutableListOf<PlanGroup>()
        for (i in fresh.indices) {
            created.add(createGroup(fresh[i], i))
        }
        onReloadGroups()
        mem = mem.copy(recent = "action", group = created.last().name)
        val lines = buildList {
            if (created.size > 1) add(created.joinToString(" · ") { it.name })
            if (existing.isNotEmpty()) add("${existing.joinToString(", ") { it.uppercase() }} já existia")
            add("Agora diga, por exemplo: \"adicionar cinema 60 em ${created[0].name.lowercase()}\"")
        }
        push(
            GenieMsg.Action(
                id = newUid(),
                title = if (created.size == 1) "Grupo ${created[0].name} criado" else "${created.size} grupos criados",
                lines = lines,
                undo = {
                    withContext(DispatcherIO) {
                        for (g in created) api.deletePlanGroup(g.id)
                    }
                    onReloadGroups()
                    onReloadItems()
                },
            ),
        )
    }

    suspend fun addIncomeCmd(cmd: GenieCmd.AddIncome) {
        val beforeIds = incomes.map { it.id }.toSet()
        val next = withContext(DispatcherIO) {
            api.addPlanIncomeReturning(month, cmd.description, cmd.value)
        }
        onIncomes(next)
        val added = next.find { it.id !in beforeIds }
        val total = next.sumOf { it.amount }
        val id = newUid()
        val undoFn: (suspend () -> Unit)? = added?.let { inc ->
            suspend {
                val after = withContext(DispatcherIO) { api.deletePlanIncomeReturning(inc.id) }
                onIncomes(after)
                patchMsg(id) { if (it is GenieMsg.Action) it.copy(undone = true) else it }
                mem = mem.copy(income = null, last = null)
            }
        }
        mem = mem.copy(
            recent = "action",
            last = "addIncome",
            income = undoFn?.let { GenieIncomeMem(cmd, it) },
        )
        push(
            GenieMsg.Action(
                id = id,
                title = "Renda: + ${money(cmd.value)} de ${cmd.description}",
                lines = listOf("Renda de $monthLabel: ${money(total)}"),
                undo = undoFn,
            ),
        )
    }

    suspend fun setField(t: GenieTarget, field: String, value: Double, title: String, base: Double = t.base) {
        val rounded = round(value * 100.0) / 100.0
        val afterPlanned = if (field == "planned") rounded else t.planned
        val afterActual = if (field == "actual") rounded else t.actual
        withContext(DispatcherIO) {
            api.updatePlanItem(t.id, t.groupId, t.name, t.type, afterPlanned, afterActual)
        }
        onReloadItems()
        mem = mem.copy(
            recent = "action",
            target = t.copy(planned = afterPlanned, actual = afterActual, field = field, base = base),
        )
        val label = if (field == "planned") "Planejado" else "Gasto"
        val prevVal = if (field == "planned") t.planned else t.actual
        push(
            GenieMsg.Action(
                id = newUid(),
                title = title,
                lines = listOf("$label ${money(prevVal)} → ${money(rounded)}${if (t.groupName.isNotEmpty()) " · ${t.groupName}" else ""}"),
                undo = {
                    withContext(DispatcherIO) {
                        api.updatePlanItem(t.id, t.groupId, t.name, t.type, t.planned, t.actual)
                    }
                    onReloadItems()
                    mem = mem.copy(recent = "action", target = t)
                },
            ),
        )
    }

    suspend fun correct(value: Double) {
        val m = mem
        if (m.last == "addIncome" && m.income != null) {
            val inc = m.income
            inc.undo()
            addIncomeCmd(inc.cmd.copy(value = value))
            return
        }
        val t = m.target
        if (t == null) {
            showAnswer(Answer(title = "Não sei o que corrigir.", note = "Diga o item, por exemplo \"muda Netflix para 60\"."))
            return
        }
        val next = if (t.field == "actual") t.base + value else value
        setField(t, t.field, next, "${t.name}: corrigido para ${money(if (t.field == "actual") value else next)}")
    }

    suspend fun addMore(value: Double) {
        val t = mem.target ?: return
        val cur = if (t.field == "planned") t.planned else t.actual
        setField(t, t.field, cur + value, "${t.name}: + ${money(value)}", if (t.field == "actual") t.actual else t.base)
    }

    suspend fun markPaid() {
        val m = mem
        val rawList = if (m.last == "addItems" && m.batch.isNotEmpty()) m.batch else listOfNotNull(m.target)
        val list = rawList.mapNotNull { t ->
            val row = items.find { it.id == t.id } ?: return@mapNotNull null
            t.copy(name = row.name, type = row.type, planned = row.planned, actual = row.actual)
        }.filter { it.planned > 0 }
        if (list.isEmpty()) {
            showAnswer(Answer(title = "Não sei qual item marcar como gasto real.", note = "Diga o item e o valor, por exemplo \"gastei 180 na luz\"."))
            return
        }
        if (!markPaidList(list)) {
            showAnswer(Answer(title = "Já está com o gasto real igual ao planejado."))
        }
    }

    fun logMiss(text: String, fallback: String) {
        scope.launch(DispatcherIO) { api.reportGenieMiss(text, fallback) }
    }

    fun notUnderstood(text: String, title: String = "Ainda não sei fazer isso. Tente assim:") {
        missRef = text to agoraMs()
        logMiss(text, "ajuda")
        val helpAns = answer(GenieCmd.Help, snapshot, cdiAnual)!!
        showAnswer(
            helpAns.copy(
                title = title,
                note = "Escreva de outro jeito: se eu entender, aprendo que as duas frases querem dizer a mesma coisa.",
            ),
        )
    }

    suspend fun searchWeb(text: String, fresh: Boolean = false) {
        val prev = if (fresh) null else msgs.lastOrNull { it is GenieMsg.Web } as? GenieMsg.Web
        val res = withContext(DispatcherIO) {
            runCatching { api.genieSearch(text, prev?.query, fresh) }
        }
        val data = res.getOrNull()
        if (data == null || data.answer.isBlank()) {
            val errMsg = res.exceptionOrNull()?.message.orEmpty()
            val isRateLimit = "limite" in errMsg.lowercase() || "429" in errMsg
            if (fresh) {
                showAnswer(
                    Answer(
                        title = "Não consegui pesquisar de novo agora.",
                        note = if (isRateLimit) "A pesquisa na web chegou ao limite de hoje. Tente amanhã." else "Tente de novo daqui a pouco.",
                    ),
                )
            } else {
                notUnderstood(
                    text,
                    if (isRateLimit) "A pesquisa na web chegou ao limite de hoje. Enquanto isso, tente assim:" else "Ainda não sei fazer isso. Tente assim:",
                )
            }
            return
        }
        if (!data.learned) logMiss(text, "web")
        push(
            GenieMsg.Web(
                id = newUid(),
                query = buildSearchQuery(text, prev?.query),
                answer = data.answer,
                sources = data.sources,
                learned = data.learned,
                knowledgeId = data.knowledgeId,
            ),
        )
    }

    fun buildBotHistory(): List<BotMessage> {
        val out = ArrayList<BotMessage>()
        msgs.takeLast(40).forEach { m ->
            when (m) {
                is GenieMsg.User -> out.add(BotMessage("user", m.text))
                is GenieMsg.BotReplyMsg -> out.add(BotMessage("assistant", m.text))
                is GenieMsg.AnswerMsg -> out.add(BotMessage("assistant", answerToText(m.answer)))
                is GenieMsg.Action -> out.add(BotMessage("assistant", (listOf(m.title) + m.lines).joinToString(". ").take(700)))
                is GenieMsg.Web -> out.add(BotMessage("assistant", m.answer.take(700)))
                is GenieMsg.Pick -> out.add(BotMessage("assistant", m.prompt))
                is GenieMsg.Ask -> out.add(BotMessage("assistant", listOfNotNull(m.prompt, m.hint).joinToString(" ")))
                is GenieMsg.Confirm -> out.add(BotMessage("assistant", "${m.title}. ${m.detail}".take(700)))
                else -> Unit
            }
        }
        return out
    }

    fun serverRouteContext(): ServerRouteContext {
        return when (val last = msgs.lastOrNull { it !is GenieMsg.User }) {
            is GenieMsg.BotReplyMsg -> ServerRouteContext(
                awaitingServer = replyAsksQuestion(last.text),
                lastWasServerAnswer = true,
            )
            is GenieMsg.Web -> ServerRouteContext(lastWasServerAnswer = true)
            else -> ServerRouteContext()
        }
    }

    suspend fun tryServerFirst(): Boolean {
        val history = buildBotHistory()
        val reply = withContext(DispatcherIO) { runCatching { api.botChat(history, "Plano") }.getOrNull() } ?: return false
        if (ehFallbackSemIa(reply.reply)) return false
        push(GenieMsg.BotReplyMsg(newUid(), reply.reply, reply.actions))
        return true
    }

    suspend fun askBotOrWeb(text: String) {
        val history = buildBotHistory()
        val botReply = if (serverTriedFor == text) {
            null
        } else {
            withContext(DispatcherIO) { runCatching { api.botChat(history, "Plano") }.getOrNull() }
        }
        if (botReply != null && botReply.reply.isNotBlank()) {
            val isNoAiFallback = ehFallbackSemIa(botReply.reply)
            if (!isNoAiFallback) {
                push(GenieMsg.BotReplyMsg(newUid(), botReply.reply, botReply.actions))
                return
            }
        }
        if (looksLikeWebQuestion(text)) {
            searchWeb(text)
        } else if (botReply != null && botReply.reply.isNotBlank()) {
            notUnderstood(text)
        } else {
            notUnderstood(text)
        }
    }

    suspend fun voteWeb(msg: GenieMsg.Web, vote: String) {
        if (msg.vote != null || busy) return
        patchMsg(msg.id) { if (it is GenieMsg.Web) it.copy(vote = vote) else it }
        if (msg.knowledgeId != null) {
            scope.launch(DispatcherIO) { runCatching { api.voteGenieKnowledge(msg.knowledgeId, vote) } }
        }
        if (vote == "down" && msg.learned) {
            busy = true
            try {
                searchWeb(msg.query, fresh = true)
            } finally {
                busy = false
            }
        }
    }

    suspend fun removeCmd(cmd: GenieCmd.Remove) {
        val gName = if (cmd.what != "item") findGroup(cmd.target, groupNames) else null
        val hit = if (cmd.what != "group") findItem(cmd.target, snapshot.items) else null
        val item = if (hit != null && (cmd.what == "item" || gName == null || normalize(hit.name) == normalize(cmd.target))) {
            items.find { it.id == hit.id }
        } else null
        if (item != null) {
            if (item.installment) {
                showAnswer(Answer(title = "${item.name} vem de um parcelamento.", note = "Para tirar, apague o parcelamento na página Parcelamentos."))
                return
            }
            withContext(DispatcherIO) { api.deletePlanItem(item.id) }
            onReloadItems()
            val groupName = groups.find { it.id == item.groupId }?.name ?: ""
            push(
                GenieMsg.Action(
                    id = newUid(),
                    title = "${item.name} apagado",
                    lines = listOf("${money(item.planned)} planejado · ${money(item.actual)} gasto${if (groupName.isNotEmpty()) " · $groupName" else ""}"),
                    undo = {
                        withContext(DispatcherIO) {
                            api.createPlanItem(month, item.groupId, item.name, item.type, item.planned, item.actual)
                        }
                        onReloadItems()
                    },
                ),
            )
            return
        }
        val group = gName?.let { n -> groups.find { it.name == n } }
        if (group != null) {
            val count = items.count { it.groupId == group.id }
            val countLabel = if (count > 0) "Os $count ${if (count == 1) "item" else "itens"} dele em $monthLabel e os" else "Os"
            push(
                GenieMsg.Confirm(
                    id = newUid(),
                    title = "Apagar o grupo ${group.name}?",
                    detail = "$countLabel itens dele nos outros meses também serão apagados. Isso não dá para desfazer.",
                    label = "Apagar grupo",
                    run = {
                        withContext(DispatcherIO) { api.deletePlanGroup(group.id) }
                        onReloadGroups()
                        onReloadItems()
                        push(GenieMsg.Action(newUid(), "Grupo ${group.name} apagado", emptyList()))
                    },
                ),
            )
            return
        }
        showAnswer(Answer(title = "Não encontrei \"${cmd.target}\" em $monthLabel.", note = "Confira o nome do item ou do grupo."))
    }

    suspend fun setPlanned(cmd: GenieCmd.SetPlanned) {
        val found = findItem(cmd.name, snapshot.items)
        if (found == null) {
            addItems(GenieCmd.AddItems(listOf(ParsedItem(cmd.name, cmd.value, null)), null))
            return
        }
        val prev = found.planned
        withContext(DispatcherIO) {
            api.updatePlanItem(found.id, found.groupId, found.name, found.type, cmd.value, found.actual)
        }
        onReloadItems()
        val groupName = groups.find { it.id == found.groupId }?.name ?: ""
        mem = mem.copy(
            recent = "action",
            last = "setPlanned",
            group = groupName.ifEmpty { mem.group },
            target = GenieTarget(found.id, found.name, found.groupId, groupName, found.type, cmd.value, found.actual, "planned", 0.0),
        )
        val lines = buildList {
            if (cmd.calc != null) add("Conta: ${cmd.calc} = ${money(cmd.value)}")
            val sign = if (cmd.value >= prev) "+" else "−"
            add("Antes ${money(prev)} · diferença $sign ${money(abs(cmd.value - prev))}")
        }
        push(
            GenieMsg.Action(
                id = newUid(),
                title = "${found.name}: planejado agora é ${money(cmd.value)}",
                lines = lines,
                undo = {
                    withContext(DispatcherIO) {
                        api.updatePlanItem(found.id, found.groupId, found.name, found.type, prev, found.actual)
                    }
                    onReloadItems()
                },
            ),
        )
    }

    fun ask(next: GeniePending, prompt: String, hint: String? = null, chips: List<String> = emptyList()) {
        pending = next
        push(GenieMsg.Ask(newUid(), prompt, hint, chips))
    }

    suspend fun runCmd(cmd: GenieCmd, text: String) {
        if (cmd !is GenieCmd.Term) mem = mem.copy(lastTerm = null)
        when (cmd) {
            is GenieCmd.AddItems -> addItems(cmd)
            is GenieCmd.Spend -> spend(cmd)
            is GenieCmd.CreateGroups -> {
                if (cmd.names.isEmpty()) {
                    val ideas = GROUP_IDEAS.filter { g -> groupNames.none { normalize(it) == normalize(g) } }.take(5)
                    ask(GeniePending.GroupName, "Qual o nome do grupo?", "Pode mandar mais de um: \"Lazer e Saúde\".", ideas)
                } else {
                    createGroupsCmd(cmd.names)
                }
            }
            is GenieCmd.AddIncome -> addIncomeCmd(cmd)
            is GenieCmd.Remove -> removeCmd(cmd)
            is GenieCmd.SetPlanned -> setPlanned(cmd)
            is GenieCmd.DraftItem -> {
                if (cmd.name == null) {
                    val gLabel = cmd.group?.let { " em ${it.uppercase()}" } ?: ""
                    ask(GeniePending.Item(cmd.group), "Qual item e quanto planejar$gLabel?", "Exemplo: Netflix 55. Pode mandar vários: Netflix 55, Spotify 22.")
                } else {
                    ask(GeniePending.ItemValue(cmd.name, cmd.group), "Quanto planejar para ${cmd.name}?", "Só o valor, por exemplo 55.")
                }
            }
            is GenieCmd.DraftSpend -> {
                if (cmd.name.isEmpty() && cmd.value != null) {
                    ask(GeniePending.SpendName(cmd.value, cmd.group), "Em que você gastou ${money(cmd.value)}?", "Só o nome, por exemplo mercado.")
                } else {
                    ask(GeniePending.SpendValue(cmd.name, cmd.group), "Quanto você gastou em ${cmd.name}?", "Só o valor, por exemplo 80.")
                }
            }
            is GenieCmd.DraftIncome -> {
                val label = cmd.description?.let { " de $it" } ?: " da renda"
                val hint = if (cmd.description != null) "Só o valor, por exemplo 5.000." else "Exemplo: 5.000 de salário."
                ask(GeniePending.IncomeValue(cmd.description), "Qual o valor$label?", hint)
            }
            is GenieCmd.RealMode -> {
                val focus = session.group
                session = if (cmd.on) {
                    if (focus != null) {
                        session.copy(quiet = false, realGroups = withName(session.realGroups, focus), decided = withName(session.decided, focus))
                    } else {
                        session.copy(quiet = false, realAll = true)
                    }
                } else {
                    session.copy(realAll = false, realGroups = emptyList(), quiet = true)
                }
                showAnswer(
                    if (cmd.on) {
                        Answer(
                            title = "Combinado: os próximos itens${focus?.let { " de $it" } ?: ""} entram como planejado e gasto real.",
                            note = "Para parar, diga \"voltar ao planejado\" ou toque em Parar, acima do campo.",
                        )
                    } else {
                        Answer(title = "Pronto: os próximos itens entram só como planejado.")
                    },
                )
            }
            is GenieCmd.Focus -> {
                if (cmd.reset) {
                    session = GenieSession()
                    showAnswer(Answer(title = "De volta ao normal: sem grupo fixo e itens só como planejado."))
                    return
                }
                if (cmd.group == null) {
                    val prevGroup = session.group
                    session = session.copy(group = null)
                    showAnswer(Answer(title = if (prevGroup != null) "Saí de $prevGroup. Vou perguntar o grupo de novo." else "Não havia grupo fixo."))
                    return
                }
                val found = findGroup(cmd.group, groupNames)
                if (found == null) {
                    showAnswer(Answer(title = "Não encontrei o grupo ${cmd.group}.", note = "Crie antes com \"criar grupo ${cmd.group}\"."))
                    return
                }
                session = if (cmd.real) {
                    session.copy(group = found, quiet = false, realGroups = withName(session.realGroups, found), decided = withName(session.decided, found))
                } else {
                    session.copy(group = found)
                }
                mem = mem.copy(recent = "action", group = found)
                showAnswer(
                    Answer(
                        title = "Combinado: os próximos itens vão para $found${if (paidIn(found)) " como planejado e gasto real" else ""}.",
                        note = "É só mandar nome e valor, por exemplo \"Netflix 55\". Para sair, diga \"sair de ${found.lowercase()}\" ou toque em Parar.",
                    ),
                )
                if (shouldAskReal(found)) askReal(found, emptyList())
            }
            is GenieCmd.Term -> {
                for (id in cmd.ids) {
                    val term = termById(id)
                    if (term != null) showAnswer(termAnswer(term))
                }
                mem = mem.copy(lastTerm = cmd.ids.lastOrNull())
            }
            GenieCmd.Unknown -> {
                askBotOrWeb(text)
            }
            else -> {
                val a = answer(cmd, snapshot, cdiAnual)
                if (a != null) showAnswer(a)
            }
        }
    }

    fun completePending(p: GeniePending, text: String, cmd: GenieCmd): String? {
        val value = if (cmd is GenieCmd.Calc) asInput(cmd.value) else text
        fun inGroup(g: String?) = if (g != null) " em $g" else ""
        return when (p) {
            GeniePending.GroupName -> if (cmd is GenieCmd.Unknown || cmd is GenieCmd.Chat || cmd is GenieCmd.Term) "criar grupo $text" else null
            is GeniePending.Item -> if (cmd is GenieCmd.Unknown || cmd is GenieCmd.AddItems || cmd is GenieCmd.Term) {
                "adicionar $text${if (cmd is GenieCmd.AddItems && cmd.group != null) "" else inGroup(p.group)}"
            } else null
            is GeniePending.ItemValue -> when (cmd) {
                is GenieCmd.Calc -> "adicionar ${p.name} $value${inGroup(p.group)}"
                is GenieCmd.Unknown -> "adicionar $text${inGroup(p.group)}"
                else -> null
            }
            is GeniePending.SpendValue -> if (cmd is GenieCmd.Unknown || cmd is GenieCmd.Calc) "gastei $value em ${p.name}${inGroup(p.group)}" else null
            is GeniePending.SpendName -> if (cmd is GenieCmd.Unknown || cmd is GenieCmd.Term || cmd is GenieCmd.Chat) {
                "gastei ${p.value} em ${text.replace(Regex("""^(?:em|no|na|nos|nas|com)\s+""", RegexOption.IGNORE_CASE), "")}${inGroup(p.group)}"
            } else null
            is GeniePending.IncomeValue -> if (cmd is GenieCmd.Unknown || cmd is GenieCmd.Calc) {
                "recebi $value${p.description?.let { " de $it" } ?: ""}"
            } else null
        }
    }

    fun send(raw: String? = null) {
        val text = withLastInput(raw ?: input)
        if (text.isBlank() || busy) return
        inputField = TextFieldValue("")
        val routeCtx = serverRouteContext()
        push(GenieMsg.User(newUid(), text))
        busy = true
        scope.launch {
            try {
                serverTriedFor = null
                if (pending == null && shouldAskServerFirst(text, routeCtx)) {
                    if (tryServerFirst()) return@launch
                    serverTriedFor = text
                }

                val openPick = if (pending != null) null else msgs.lastOrNull { it is GenieMsg.Pick && !it.done && !it.cancelled } as? GenieMsg.Pick
                if (openPick != null) {
                    val n = normalize(text).replace(Regex("""[?!.]+$"""), "")
                    val named = if (n.length >= 3 && n.split(" ").size <= 3) {
                        findGroup(n.replace(Regex("""^(?:em|no|na|no grupo|grupo)\s+"""), ""), groupNames)
                    } else null
                    if (Regex("""^(?:sim|s|ss|pode|pode ser|isso|ok|okay|beleza|blz|manda|confirma|confirmo|claro|aham|esse|nesse|nele|la|ali|isso mesmo)$""").matches(n) && openPick.suggested != null) {
                        patchMsg(openPick.id) { if (it is GenieMsg.Pick) it.copy(done = true) else it }
                        val nextCmd = when (val c = openPick.cmd) {
                            is GenieCmd.AddItems -> c.copy(group = openPick.suggested)
                            is GenieCmd.Spend -> c.copy(group = openPick.suggested)
                            else -> c
                        }
                        runCmd(nextCmd, "")
                        return@launch
                    }
                    if (Regex("""^(?:nao|n|outro|outro grupo|em outro|noutro)$""").matches(n) && openPick.suggested != null) {
                        patchMsg(openPick.id) { if (it is GenieMsg.Pick) it.copy(cancelled = true) else it }
                        push(GenieMsg.Pick(newUid(), "Em qual grupo, então?", openPick.cmd, exclude = openPick.suggested))
                        return@launch
                    }
                    if (Regex("""^(?:cancela|cancelar|esquece|deixa|deixa pra la)$""").matches(n)) {
                        patchMsg(openPick.id) { if (it is GenieMsg.Pick) it.copy(cancelled = true) else it }
                        showAnswer(Answer(title = "Cancelado. Nada foi adicionado."))
                        return@launch
                    }
                    if (named != null) {
                        patchMsg(openPick.id) { if (it is GenieMsg.Pick) it.copy(done = true) else it }
                        val nextCmd = when (val c = openPick.cmd) {
                            is GenieCmd.AddItems -> c.copy(group = named)
                            is GenieCmd.Spend -> c.copy(group = named)
                            else -> c
                        }
                        runCmd(nextCmd, "")
                        return@launch
                    }
                }

                val openReal = if (pending != null || openPick != null) null else msgs.lastOrNull { it is GenieMsg.RealAsk && it.done == null } as? GenieMsg.RealAsk
                if (openReal != null) {
                    val n = normalize(text).replace(Regex("""[?!.]+$"""), "")
                    if (Regex("""^(?:sim|s|pode|isso|ok|claro|sempre|todos|todas|e os proximos|os proximos)\b""").containsMatchIn(n) &&
                        Regex("""\b(?:sempre|proxim\w*|todos|todas|daqui|a partir|tambem os proximos)\b""").containsMatchIn(n)
                    ) {
                        answerReal(openReal, "always")
                        return@launch
                    }
                    if (Regex("""^(?:sim|s|ss|pode|pode ser|isso|ok|claro|aham|sao|sao sim|ja|ja sao|ja paguei|foi pago|foram pagos|gasto real|real|reais|so estes|so esses|sim so estes|sim so esses)$""").matches(n)) {
                        answerReal(openReal, "these")
                        return@launch
                    }
                    if (Regex("""^(?:nao|n|so planejado|ainda nao|nao sao|planejado|nao so planejado)$""").matches(n)) {
                        answerReal(openReal, "no")
                        return@launch
                    }
                }

                val lastTerm = if (pending == null && mem.lastTerm != null) termById(mem.lastTerm!!) else null
                if (lastTerm != null && asksExample(text)) {
                    val example = termExample(lastTerm)
                    showAnswer(
                        if (example != null) {
                            Answer(
                                title = "${lastTerm.name.replace(Regex("""\s*\(.*\)$"""), "")} na prática",
                                text = example,
                                chips = termAnswer(lastTerm).chips,
                            )
                        } else {
                            termAnswer(lastTerm).copy(title = "Ainda não tenho um exemplo pronto. Veja de novo, com os pontos principais:")
                        },
                    )
                    return@launch
                }

                val miss = missRef
                missRef = null
                val fromLearned = if (pending != null) null else applyLearned(text, learned)
                var said = fromLearned ?: text
                if (pending == null) {
                    val afterAction = mem.recent == "action"
                    val fu = followUp(
                        said,
                        GenieMemory(
                            item = if (afterAction) mem.target?.name else null,
                            group = mem.group,
                            last = if (afterAction) mem.last else null,
                        ),
                    )
                    when (fu) {
                        is FollowUp.Correct -> { correct(fu.value); return@launch }
                        is FollowUp.More -> { addMore(fu.value); return@launch }
                        FollowUp.Paid -> { markPaid(); return@launch }
                        is FollowUp.Text -> said = fu.text
                        null -> Unit
                    }
                }

                var cmd = parseGenie(said, groupNames, cdiAnual)
                val p = pending
                if (p != null && (p is GeniePending.ItemValue || p is GeniePending.SpendValue || p is GeniePending.IncomeValue) && cmd is GenieCmd.Unknown && !Regex("""\d""").containsMatchIn(text)) {
                    if (Regex("""^(?:cancela|cancelar|esquece|deixa)""").containsMatchIn(normalize(text))) {
                        pending = null
                        showAnswer(Answer(title = "Cancelado."))
                        return@launch
                    }
                    push(GenieMsg.Ask(newUid(), "Não entendi o valor.", "Mande só o número, por exemplo 80. Para desistir, diga cancelar."))
                    return@launch
                }
                if (p != null) {
                    val joined = completePending(p, text, cmd)
                    pending = null
                    if (joined != null) cmd = parseGenie(joined, groupNames, cdiAnual)
                }
                runCmd(cmd, text)
                val understood = cmd !is GenieCmd.Unknown && cmd !is GenieCmd.Help && cmd !is GenieCmd.Chat
                if (miss != null && understood && pending == null && fromLearned == null &&
                    agoraMs() - miss.second < 3 * 60_000L && looksLikeRephrase(miss.first, said)
                ) {
                    learn(miss.first, said)
                }
            } catch (e: Exception) {
                push(GenieMsg.Error(newUid(), e.message ?: "Algo deu errado. Tente de novo."))
            } finally {
                busy = false
            }
        }
    }

    fun pressKey(key: String) {
        when (key) {
            "=" -> send()
            "C" -> {
                inputField = TextFieldValue("")
                lastCalc = null
            }
            "⌫" -> {
                val cur = inputField.text
                if (cur.isNotEmpty()) {
                    val next = groupCalcNumbers(cur.dropLast(1))
                    inputField = TextFieldValue(next, TextRange(next.length))
                }
            }
            "( )" -> {
                val v = inputField.text
                val opened = v.count { it == '(' } - v.count { it == ')' }
                val ch = if (opened > 0 && Regex("""[\d)%]\s*$""").containsMatchIn(v)) ")" else "("
                val next = v + ch
                inputField = TextFieldValue(next, TextRange(next.length))
            }
            else -> {
                val op = key in setOf("+", "−", "×", "÷")
                val v = inputField.text
                val next = groupCalcNumbers(if (op) "${v.trimEnd()} $key " else "$v$key")
                inputField = TextFieldValue(next, TextRange(next.length))
            }
        }
    }

}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GenieOverlayContent(
    g: GenieController,
    userId: String,
    month: String,
    monthLabel: String,
    salary: Double,
    groups: List<PlanGroup>,
    items: List<PlanItem>,
    incomes: List<Income>,
    colors: List<String>,
    api: MuvoApi,
    onReloadGroups: suspend () -> Unit,
    onReloadItems: suspend () -> Unit,
    onIncomes: (List<Income>) -> Unit,
    onOpenInvestir: () -> Unit,
    onClose: () -> Unit,
) {
    val scope = g.scope
    val listState = rememberLazyListState()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val input = g.input
    val suggestions = remember(input, g.knownNames) { suggest(input, g.knownNames) }
    LaunchedEffect(Unit) {
        g.cdiAnual = withContext(DispatcherIO) { api.marketCdi() }
        g.learned = withContext(DispatcherIO) { runCatching { api.geniePhrases() }.getOrDefault(emptyList()) }
    }

    LaunchedEffect(g.storeKey) {
        val raw = g.prefs.ler(g.storeKey)
        if (raw != null) {
            val loaded = restoreGenieState(raw)
            g.msgs = loaded.msgs
            g.session = loaded.session
            g.mem = loaded.mem
            g.pending = loaded.pending
        } else {
            g.msgs = emptyList()
            g.session = GenieSession()
            g.mem = GenieMemState()
            g.pending = null
        }
        g.lastCalc = null
        g.hydratedKey = g.storeKey
    }

    LaunchedEffect(g.msgs, g.session, g.pending, g.mem, g.hydratedKey, g.storeKey) {
        if (g.hydratedKey != g.storeKey) return@LaunchedEffect
        runCatching {
            g.prefs.gravar(g.storeKey, saveGenieState(g.msgs.takeLast(60), g.session, g.mem, g.pending))
        }
    }

    LaunchedEffect(g.copiedBanner) {
        if (g.copiedBanner) {
            delay(1600)
            g.copiedBanner = false
        }
    }

    val preview = remember(g.input, g.groupNames, g.lastCalc, g.cdiAnual) {
        val text = g.withLastInput(g.input)
        if (!Regex("""\d""").containsMatchIn(text)) null
        else {
            val cmd = parseGenie(text, g.groupNames, g.cdiAnual)
            if (cmd is GenieCmd.Calc) cmd.value else null
        }
    }

    LaunchedEffect(g.msgs.size, g.busy) {
        val lastIdx = listState.layoutInfo.totalItemsCount - 1
        if (lastIdx >= 0) listState.animateScrollToItem(lastIdx)
    }

    val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
    val tecladoAberto = imeBottom > 0
    val lastAskId = remember(g.msgs) { g.msgs.lastOrNull { it is GenieMsg.Ask }?.id }
    val lastMsgId = g.msgs.lastOrNull()?.id

    val displayLabel: String
    val displayValue: String
    val displayLive: Boolean
    val canCopy: Boolean
    if (preview != null) {
        displayLabel = g.withLastInput(g.input)
        displayValue = "= ${plain(preview)}"
        displayLive = true
        canCopy = false
    } else if (g.lastCalc != null) {
        displayLabel = g.lastCalc!!.label
        displayValue = g.lastCalc!!.value
        displayLive = false
        canCopy = true
    } else {
        displayLabel = "Visor"
        displayValue = "0"
        displayLive = false
        canCopy = false
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(SITE_BACKGROUND)
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
    ) {
        val tallScreen = maxHeight >= 700.dp
        val compactVisor = tecladoAberto || !tallScreen

        Column(modifier = Modifier.fillMaxSize()) {
            // Cabeçalho
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(2.dp, SITE_FOREGROUND, CircleShape),
                ) {
                    Image(
                        painter = painterResource(Res.drawable.genio_avatar),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Muvo Gênio",
                        style = SiteHeading.copy(fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium),
                        color = SITE_FOREGROUND,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "Calcula e organiza $monthLabel",
                        style = SiteMicro,
                        color = SITE_MUTED,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (g.msgs.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !g.busy) { g.clearChat() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Lucide.Trash2, contentDescription = "Limpar conversa", tint = SITE_MUTED, modifier = Modifier.size(18.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Lucide.X, contentDescription = "Fechar", tint = SITE_MUTED, modifier = Modifier.size(20.dp))
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SITE_CARD_BORDER))

            // Fita de cálculos e conversas
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (g.msgs.isEmpty()) {
                    item(key = "empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Image(
                                painter = painterResource(Res.drawable.genio_lampada_full),
                                contentDescription = "Mascote do Muvo Gênio",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.height(if (tallScreen) 152.dp else 110.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Peça uma conta ou uma mudança",
                                style = SiteHeading.copy(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Black),
                                color = SITE_FOREGROUND,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Contas, planejamento, carteira, simulações e dúvidas em uma única conversa. Tudo que eu mudar no plano tem Desfazer.",
                                style = SiteTiny,
                                color = SITE_MUTED,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(max = 290.dp),
                            )
                            Spacer(Modifier.height(16.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                (EXAMPLES + BOT_EXAMPLES).forEach { ex ->
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .border(1.dp, SITE_CARD_BORDER, CircleShape)
                                            .clickable { g.send(ex) }
                                            .heightIn(min = 36.dp)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            ex,
                                            style = SiteMicro.copy(fontWeight = FontWeight.Medium),
                                            color = SITE_FOREGROUND.copy(alpha = 0.85f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val visible = g.msgs.filterNot { it is GenieMsg.RealAsk && it.done == "moved" }
                    itemsIndexed(visible, key = { _, m -> m.id }) { _, m ->
                        val isActive = if (m is GenieMsg.Ask) g.pending != null && m.id == lastAskId else m.id == lastMsgId
                        GenieMessageView(
                            msg = m,
                            groups = groups,
                            busy = g.busy,
                            active = isActive,
                            onPick = { msg, groupName ->
                                if (!g.busy && !msg.done) {
                                    g.patchMsg(msg.id) { if (it is GenieMsg.Pick) it.copy(done = true) else it }
                                    g.busy = true
                                    scope.launch {
                                        try {
                                            val nextCmd = when (val c = msg.cmd) {
                                                is GenieCmd.AddItems -> c.copy(group = groupName)
                                                is GenieCmd.Spend -> c.copy(group = groupName)
                                                else -> c
                                            }
                                            g.runCmd(nextCmd, "")
                                        } catch (e: Exception) {
                                            g.push(GenieMsg.Error(newUid(), e.message ?: "Algo deu errado. Tente de novo."))
                                        } finally {
                                            g.busy = false
                                        }
                                    }
                                }
                            },
                            onCancelPick = { msg ->
                                g.patchMsg(msg.id) { if (it is GenieMsg.Pick) it.copy(done = true, cancelled = true) else it }
                            },
                            onReal = { msg, choice ->
                                if (!g.busy && msg.done == null) {
                                    g.busy = true
                                    scope.launch {
                                        try {
                                            g.answerReal(msg, choice)
                                        } catch (e: Exception) {
                                            g.push(GenieMsg.Error(newUid(), e.message ?: "Algo deu errado. Tente de novo."))
                                        } finally {
                                            g.busy = false
                                        }
                                    }
                                }
                            },
                            onUndo = { msg ->
                                val undoFn = msg.undo
                                if (undoFn != null && !msg.undone && !g.busy) {
                                    g.busy = true
                                    scope.launch {
                                        try {
                                            undoFn()
                                            g.patchMsg(msg.id) { if (it is GenieMsg.Action) it.copy(undone = true) else it }
                                            val retry = msg.retry
                                            if (retry != null && groups.any { it.name != retry.fromGroup }) {
                                                g.push(GenieMsg.Pick(newUid(), "Desfeito. Quer colocar em outro grupo?", retry.cmd, exclude = retry.fromGroup))
                                            }
                                        } catch (e: Exception) {
                                            g.push(GenieMsg.Error(newUid(), e.message ?: "Não consegui desfazer."))
                                        } finally {
                                            g.busy = false
                                        }
                                    }
                                }
                            },
                            onConfirm = { msg ->
                                val runFn = msg.run
                                if (runFn != null && !msg.done && !g.busy) {
                                    g.patchMsg(msg.id) { if (it is GenieMsg.Confirm) it.copy(done = true) else it }
                                    g.busy = true
                                    scope.launch {
                                        try {
                                            runFn()
                                        } catch (e: Exception) {
                                            g.push(GenieMsg.Error(newUid(), e.message ?: "Algo deu errado. Tente de novo."))
                                        } finally {
                                            g.busy = false
                                        }
                                    }
                                }
                            },
                            onForget = { msg -> g.forget(msg) },
                            onChip = { c -> g.send(c) },
                            onVote = { msg, vote -> scope.launch { g.voteWeb(msg, vote) } },
                            onBotAction = { action ->
                                when (action.kind) {
                                    "investir", "vender" -> onOpenInvestir()
                                    "perfil" -> {
                                        val alvo = action.target ?: action.label.removePrefix("Perfil ").trim().lowercase()
                                        if (alvo.isNotBlank() && !g.busy) {
                                            g.busy = true
                                            scope.launch {
                                                try {
                                                    withContext(DispatcherIO) { api.setRiskProfile(alvo) }
                                                    g.push(GenieMsg.Action(newUid(), "Perfil alterado para $alvo", emptyList()))
                                                } catch (e: Exception) {
                                                    g.push(GenieMsg.Error(newUid(), e.message ?: "Não consegui trocar o perfil."))
                                                } finally {
                                                    g.busy = false
                                                }
                                            }
                                        }
                                    }
                                    else -> Unit
                                }
                            },
                        )
                    }
                }
                if (g.busy) {
                    item(key = "busy") {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = SITE_MUTED,
                            )
                            Text("Calculando…", style = SiteTiny, color = SITE_MUTED)
                        }
                    }
                }
            }

            // Visor
            val visorShape = RoundedCornerShape(16.dp)
            if (compactVisor) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .clip(visorShape)
                        .background(VISOR_BG)
                        .border(1.dp, VISOR_BORDER, visorShape)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            displayLabel,
                            style = SiteMicro,
                            color = SITE_MUTED,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (canCopy) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        copiarTexto(displayValue)
                                        g.copiedBanner = true
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    if (g.copiedBanner) Lucide.Check else Lucide.Copy,
                                    contentDescription = "Copiar resultado",
                                    tint = if (g.copiedBanner) SITE_GREEN_400 else SITE_MUTED,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                    Text(
                        displayValue,
                        style = SiteNumberLg.copy(fontSize = 20.sp),
                        color = SITE_FOREGROUND,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.alpha(if (displayLive) 0.7f else 1f),
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .clip(visorShape)
                        .background(VISOR_BG)
                        .border(1.dp, VISOR_BORDER, visorShape)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            if (g.copiedBanner) "Copiado" else displayLabel,
                            style = SiteMicro,
                            color = if (g.copiedBanner) SITE_GREEN_400 else SITE_MUTED,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (canCopy) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        copiarTexto(displayValue)
                                        g.copiedBanner = true
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    if (g.copiedBanner) Lucide.Check else Lucide.Copy,
                                    contentDescription = "Copiar resultado",
                                    tint = if (g.copiedBanner) SITE_GREEN_400 else SITE_MUTED,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        displayValue,
                        style = SiteNumberXl.copy(
                            fontSize = if (displayValue.length > 14) 24.sp else 32.sp,
                            lineHeight = if (displayValue.length > 14) 28.sp else 36.sp,
                        ),
                        color = SITE_FOREGROUND,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (displayLive) 0.7f else 1f),
                    )
                }
            }

            // Banner de sessão
            if (g.session.group != null || g.session.realAll || g.session.realGroups.isNotEmpty()) {
                val bannerShape = RoundedCornerShape(12.dp)
                val bannerText = when {
                    g.session.group != null ->
                        "Itens novos vão para ${g.session.group}${if (g.paidIn(g.session.group)) ", como planejado e gasto real" else ""}"
                    g.session.realAll -> "Itens novos entram como planejado e gasto real"
                    else -> "Gasto real ligado em ${g.session.realGroups.joinToString(", ")}"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .clip(bannerShape)
                        .background(EMERALD.copy(alpha = 0.1f))
                        .border(1.dp, EMERALD.copy(alpha = 0.3f), bannerShape)
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(EMERALD))
                    Text(
                        bannerText,
                        style = SiteTiny.copy(fontWeight = FontWeight.Medium),
                        color = SITE_FOREGROUND,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                g.session = GenieSession()
                                g.showAnswer(Answer(title = "De volta ao normal: sem grupo fixo e itens só como planejado."))
                            }
                            .heightIn(min = 36.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Parar", style = SiteTiny.copy(fontWeight = FontWeight.SemiBold), color = SITE_MUTED)
                    }
                }
            }

            // Tira de sugestões
            if (suggestions.isNotEmpty() && !g.busy) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    suggestions.forEach { s ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(INPUT_BG)
                                .border(1.dp, SITE_CARD_BORDER, CircleShape)
                                .clickable {
                                    g.inputField = TextFieldValue(s.value, TextRange(s.value.length))
                                }
                                .heightIn(min = 34.dp)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(s.label, style = SiteTiny.copy(fontWeight = FontWeight.SemiBold), color = SITE_FOREGROUND)
                        }
                    }
                }
            }

            // Composer
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SITE_CARD_BORDER))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (g.keypad) SITE_FOREGROUND else Color.Transparent)
                        .clickable {
                            if (!g.keypad) {
                                keyboard?.hide()
                                focusManager.clearFocus()
                            }
                            g.keypad = !g.keypad
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Lucide.Calculator,
                        contentDescription = if (g.keypad) "Esconder teclado da calculadora" else "Mostrar teclado da calculadora",
                        tint = if (g.keypad) SITE_BACKGROUND else SITE_MUTED,
                        modifier = Modifier.size(20.dp),
                    )
                }

                val placeholder = when {
                    g.pending != null -> "Responda aqui…"
                    g.lastCalc != null -> "Continue a conta: + 10%, × 12…"
                    else -> "Conta ou pedido…"
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(CircleShape)
                        .background(INPUT_BG)
                        .border(1.dp, SITE_CARD_BORDER, CircleShape)
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (g.input.isEmpty()) {
                        Text(placeholder, style = SiteBody.copy(fontWeight = FontWeight.Normal), color = SITE_MUTED.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    BasicTextField(
                        value = g.inputField,
                        onValueChange = { nextVal ->
                            val grouped = groupCalcNumbers(nextVal.text)
                            g.inputField = if (grouped != nextVal.text) {
                                TextFieldValue(grouped, TextRange(grouped.length))
                            } else nextVal
                        },
                        singleLine = true,
                        textStyle = SiteBody.copy(color = SITE_FOREGROUND, fontWeight = FontWeight.Normal),
                        cursorBrush = SolidColor(SITE_FOREGROUND),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Send,
                        ),
                        keyboardActions = KeyboardActions(onSend = { g.send() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                val canSend = g.input.isNotBlank() && !g.busy
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (canSend) SITE_FOREGROUND else SITE_FOREGROUND.copy(alpha = 0.3f))
                        .clickable(enabled = canSend) { g.send() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Lucide.ArrowUp,
                        contentDescription = "Enviar",
                        tint = SITE_BACKGROUND,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Teclado da calculadora animado
            AnimatedVisibility(
                visible = g.keypad,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    KEYS.chunked(4).forEach { rowKeys ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            rowKeys.forEach { k ->
                                val isEq = k == "="
                                val isOp = k in setOf("+", "−", "×", "÷", "%")
                                val isUtil = k == "C" || k == "⌫"
                                val bg = when {
                                    isEq -> SITE_FOREGROUND
                                    isOp -> Color(0xFF222222)
                                    else -> Color.Transparent
                                }
                                val borderColor = if (!isEq && !isOp && !isUtil) SITE_CARD_BORDER else Color.Transparent
                                val fg = when {
                                    isEq -> SITE_BACKGROUND
                                    isUtil -> SITE_MUTED
                                    else -> SITE_FOREGROUND
                                }
                                val shape = RoundedCornerShape(12.dp)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(if (tallScreen) 44.dp else 40.dp)
                                        .clip(shape)
                                        .background(bg)
                                        .then(if (borderColor != Color.Transparent) Modifier.border(1.dp, borderColor, shape) else Modifier)
                                        .clickable { g.pressKey(k) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (k == "⌫") {
                                        Icon(Lucide.Delete, contentDescription = "Apagar", tint = fg, modifier = Modifier.size(20.dp))
                                    } else {
                                        Text(
                                            k,
                                            style = SiteNumberMd.copy(fontSize = 18.sp),
                                            color = fg,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GenieMessageView(
    msg: GenieMsg,
    groups: List<PlanGroup>,
    busy: Boolean,
    active: Boolean,
    onPick: (GenieMsg.Pick, String) -> Unit,
    onCancelPick: (GenieMsg.Pick) -> Unit,
    onReal: (GenieMsg.RealAsk, String) -> Unit,
    onUndo: (GenieMsg.Action) -> Unit,
    onConfirm: (GenieMsg.Confirm) -> Unit,
    onForget: (GenieMsg.Learned) -> Unit,
    onChip: (String) -> Unit,
    onVote: (GenieMsg.Web, String) -> Unit,
    onBotAction: (BotActionItem) -> Unit,
) {
    val cardShape = RoundedCornerShape(16.dp)
    val bubbleShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp)

    when (msg) {
        is GenieMsg.RealAsk -> {
            if (msg.done == "moved") return
            val n = msg.batch.size
            val prompt = when (n) {
                0 -> "Os itens de ${msg.group} já entram como gasto real?"
                1 -> "${msg.batch[0].name} já é um gasto real?"
                else -> "Esses $n itens já são gastos reais?"
            }
            val answered = when (msg.done) {
                "no" -> "Só planejado"
                "always" -> "Real, e os próximos de ${msg.group} também"
                null -> null
                else -> "Lançado como real"
            }
            val options = if (n == 0) {
                listOf("these" to "Sim", "no" to "Não, só planejado")
            } else {
                listOf(
                    "these" to if (n == 1) "Sim" else "Sim, estes",
                    "always" to "Sim, e os próximos de ${msg.group}",
                    "no" to "Não, só planejado",
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GenieSmallAvatar()
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(bubbleShape)
                        .border(1.dp, SITE_CARD_BORDER, bubbleShape)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(prompt, style = SiteBodyStrong, color = SITE_FOREGROUND)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        answered ?: "Gasto real é o que já saiu do bolso. Se sim, o valor vai para o planejado e para o real.",
                        style = SiteTiny,
                        color = SITE_MUTED,
                    )
                    if (msg.done == null) {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            options.forEachIndexed { i, (id, label) ->
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (i == 0) SITE_FOREGROUND else Color.Transparent)
                                        .border(1.dp, if (i == 0) SITE_FOREGROUND else SITE_CARD_BORDER, CircleShape)
                                        .clickable(enabled = !busy) { onReal(msg, id) }
                                        .heightIn(min = 36.dp)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        label,
                                        style = SiteTiny.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (i == 0) SITE_BACKGROUND else SITE_FOREGROUND,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        is GenieMsg.Ask -> {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GenieSmallAvatar()
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(bubbleShape)
                        .border(1.dp, if (active) SITE_FOREGROUND.copy(alpha = 0.4f) else SITE_CARD_BORDER, bubbleShape)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(msg.prompt, style = SiteBodyStrong, color = SITE_FOREGROUND)
                    if (msg.hint != null) {
                        Spacer(Modifier.height(2.dp))
                        Text(msg.hint, style = SiteTiny, color = SITE_MUTED)
                    }
                    if (active && msg.chips.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            msg.chips.forEach { c ->
                                GenieChip(label = c, enabled = !busy) { onChip(c) }
                            }
                        }
                    }
                }
            }
        }

        is GenieMsg.Confirm -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .border(1.dp, SITE_DESTRUCTIVE.copy(alpha = 0.35f), cardShape)
                    .padding(14.dp),
            ) {
                Text(msg.title, style = SiteBodyStrong, color = SITE_FOREGROUND)
                Spacer(Modifier.height(2.dp))
                Text(msg.detail, style = SiteTiny, color = SITE_MUTED)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    if (msg.done) {
                        Text("Confirmado", style = SiteMicro, color = SITE_MUTED)
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(SITE_DESTRUCTIVE)
                                .clickable(enabled = !busy) { onConfirm(msg) }
                                .heightIn(min = 36.dp)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(msg.label, style = SiteTiny.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
                        }
                    }
                }
            }
        }

        is GenieMsg.User -> {
            val userShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 290.dp)
                        .clip(userShape)
                        .background(USER_BUBBLE_BG)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(msg.text, style = SiteBody.copy(fontWeight = FontWeight.Normal), color = SITE_FOREGROUND)
                }
            }
        }

        is GenieMsg.AnswerMsg -> {
            val a = msg.answer
            val toneColor = when (a.tone) {
                "good" -> SITE_GREEN_400
                "bad" -> SITE_DESTRUCTIVE
                else -> SITE_FOREGROUND
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .border(1.dp, SITE_CARD_BORDER, cardShape)
                    .padding(14.dp),
            ) {
                Text(a.title, style = SiteTiny, color = SITE_MUTED)
                if (a.value != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        a.value,
                        style = if (a.text != null) {
                            SiteNumberLg.copy(fontSize = 18.sp, lineHeight = 22.sp)
                        } else {
                            SiteNumberXl.copy(fontSize = 24.sp, lineHeight = 28.sp)
                        },
                        color = toneColor,
                    )
                }
                if (a.text != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(a.text, style = SiteBody.copy(fontWeight = FontWeight.Normal), color = SITE_FOREGROUND)
                }
                if (a.lines.isNotEmpty()) {
                    val stacked = a.lines.any { it.value.length > 28 }
                    Spacer(Modifier.height(8.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SITE_CARD_BORDER))
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(if (stacked) 8.dp else 4.dp)) {
                        a.lines.forEach { l ->
                            val vColor = when (l.tone) {
                                "good" -> SITE_GREEN_400
                                "bad" -> SITE_DESTRUCTIVE
                                else -> SITE_FOREGROUND
                            }
                            if (stacked) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(l.label, style = SiteMicro, color = SITE_MUTED)
                                    Text(l.value, style = SiteTiny.copy(fontWeight = FontWeight.SemiBold), color = vColor)
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Text(l.label, style = SiteTiny, color = SITE_MUTED, modifier = Modifier.padding(end = 12.dp))
                                    Text(
                                        l.value,
                                        style = SiteTiny.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                                        color = vColor,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                }
                            }
                        }
                    }
                }
                if (a.note != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(a.note, style = SiteMicro, color = SITE_MUTED)
                }
                if (active && a.chips.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        a.chips.forEach { c ->
                            GenieChip(label = c, enabled = !busy) { onChip(c) }
                        }
                    }
                }
            }
        }

        is GenieMsg.Web -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .border(1.dp, SITE_CARD_BORDER, cardShape)
                    .padding(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        if (msg.learned) Lucide.Brain else Lucide.Sparkles,
                        contentDescription = null,
                        tint = SITE_FOREGROUND,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        if (msg.learned) "Resposta que o Muvo aprendeu" else "Visão geral criada por inteligência artificial",
                        style = SiteTiny.copy(fontWeight = FontWeight.SemiBold),
                        color = SITE_FOREGROUND,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(msg.answer, style = SiteBody.copy(fontWeight = FontWeight.Normal), color = SITE_FOREGROUND)
                if (msg.sources.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SITE_CARD_BORDER))
                    Spacer(Modifier.height(8.dp))
                    Text("Fontes", style = SiteMicro, color = SITE_MUTED)
                    Spacer(Modifier.height(4.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        msg.sources.forEach { s ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { runCatching { abrirLink(s.url) } }
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Lucide.ExternalLink, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(12.dp))
                                Text(
                                    s.title,
                                    style = SiteTiny.copy(fontWeight = FontWeight.Medium, textDecoration = TextDecoration.Underline),
                                    color = SITE_FOREGROUND,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                val disclaimer = if (msg.learned) {
                    "Aprendido numa pesquisa anterior na web: pode conter erros. Se não ajudou, eu pesquiso de novo."
                } else {
                    "Pesquisado na web: pode conter erros. Só a pergunta foi enviada, nenhum valor do seu planejamento." +
                        if (msg.knowledgeId != null) " Guardei a resposta para as próximas vezes." else ""
                }
                Text(disclaimer, style = SiteMicro, color = SITE_MUTED)
                if (msg.knowledgeId != null) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (msg.vote != null) {
                            Text(
                                when {
                                    msg.vote == "up" -> "Obrigado! Vou continuar usando essa resposta."
                                    msg.learned -> "Pesquisei de novo, logo abaixo."
                                    else -> "Obrigado! Na próxima vez eu pesquiso de novo."
                                },
                                style = SiteMicro,
                                color = SITE_MUTED,
                            )
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .border(1.dp, SITE_CARD_BORDER, CircleShape)
                                        .clickable(enabled = !busy) { onVote(msg, "up") }
                                        .heightIn(min = 36.dp)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Lucide.ThumbsUp, contentDescription = null, tint = SITE_FOREGROUND, modifier = Modifier.size(13.dp))
                                        Text("Ajudou", style = SiteTiny.copy(fontWeight = FontWeight.SemiBold), color = SITE_FOREGROUND)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .border(1.dp, SITE_CARD_BORDER, CircleShape)
                                        .clickable(enabled = !busy) { onVote(msg, "down") }
                                        .heightIn(min = 36.dp)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Lucide.ThumbsDown, contentDescription = null, tint = SITE_FOREGROUND, modifier = Modifier.size(13.dp))
                                        Text("Não ajudou", style = SiteTiny.copy(fontWeight = FontWeight.SemiBold), color = SITE_FOREGROUND)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        is GenieMsg.Action -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (msg.undone) 0.55f else 1f)
                    .clip(cardShape)
                    .border(1.dp, SITE_CARD_BORDER, cardShape)
                    .padding(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(if (msg.undone) USER_BUBBLE_BG else SITE_FOREGROUND),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (msg.undone) Lucide.Undo2 else Lucide.Check,
                            contentDescription = null,
                            tint = if (msg.undone) SITE_MUTED else SITE_BACKGROUND,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            msg.title,
                            style = SiteBodyStrong.copy(
                                textDecoration = if (msg.undone) TextDecoration.LineThrough else TextDecoration.None,
                            ),
                            color = SITE_FOREGROUND,
                        )
                        msg.lines.forEach { l ->
                            Spacer(Modifier.height(2.dp))
                            Text(l, style = SiteTiny, color = SITE_MUTED)
                        }
                    }
                }
                if (msg.undo != null) {
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        if (msg.undone) {
                            Text("Desfeito", style = SiteMicro, color = SITE_MUTED)
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .border(1.dp, SITE_CARD_BORDER, CircleShape)
                                    .clickable(enabled = !busy) { onUndo(msg) }
                                    .heightIn(min = 36.dp)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Lucide.Undo2, contentDescription = null, tint = SITE_FOREGROUND, modifier = Modifier.size(13.dp))
                                    Text("Desfazer", style = SiteTiny.copy(fontWeight = FontWeight.SemiBold), color = SITE_FOREGROUND)
                                }
                            }
                        }
                    }
                }
            }
        }

        is GenieMsg.Pick -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .border(1.dp, SITE_CARD_BORDER, cardShape)
                    .padding(14.dp),
            ) {
                Text(msg.prompt, style = SiteBody.copy(fontWeight = FontWeight.Normal), color = SITE_FOREGROUND)
                if (msg.suggested != null && !msg.done && !msg.cancelled) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Toque no grupo ou responda \"sim\". Para trocar, diga o nome de outro grupo.",
                        style = SiteMicro,
                        color = SITE_MUTED,
                    )
                }
                if (msg.cancelled) {
                    Spacer(Modifier.height(4.dp))
                    Text("Cancelado", style = SiteMicro, color = SITE_MUTED)
                } else {
                    Spacer(Modifier.height(8.dp))
                    val sortedGroups = groups
                        .filter { it.name != msg.exclude }
                        .sortedByDescending { it.name == msg.suggested }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        sortedGroups.forEach { g ->
                            val isSuggested = g.name == msg.suggested
                            val dotColor = runCatching { corDeHex(g.color) }.getOrDefault(Color(0xFF8B5CF6))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isSuggested) SITE_FOREGROUND else Color.Transparent)
                                    .border(1.dp, if (isSuggested) SITE_FOREGROUND else SITE_CARD_BORDER, CircleShape)
                                    .clickable(enabled = !msg.done && !busy) { onPick(msg, g.name) }
                                    .alpha(if (msg.done) 0.5f else 1f)
                                    .heightIn(min = 36.dp)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                                    Text(
                                        g.name,
                                        style = SiteTiny.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isSuggested) SITE_BACKGROUND else SITE_FOREGROUND,
                                    )
                                }
                            }
                        }
                        if (!msg.done) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(enabled = !busy) { onCancelPick(msg) }
                                    .heightIn(min = 36.dp)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("Cancelar", style = SiteTiny.copy(fontWeight = FontWeight.Medium), color = SITE_MUTED)
                            }
                        }
                    }
                }
            }
        }

        is GenieMsg.Learned -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (msg.forgotten) 0.55f else 1f),
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawRoundRect(
                        color = SITE_CARD_BORDER,
                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                        style = Stroke(
                            width = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                        ),
                    )
                }
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        buildAnnotatedString {
                            append(if (msg.forgotten) "Esqueci. " else "Aprendi: ")
                            append("quando você disser ")
                            withStyle(SpanStyle(color = SITE_FOREGROUND, fontWeight = FontWeight.SemiBold)) {
                                append("“${msg.said}”")
                            }
                            append(", eu entendo ")
                            withStyle(SpanStyle(color = SITE_FOREGROUND, fontWeight = FontWeight.SemiBold)) {
                                append("“${msg.means}”")
                            }
                            append(".")
                            if (!msg.forgotten) append(" Os valores podem mudar.")
                        },
                        style = SiteTiny,
                        color = SITE_MUTED,
                    )
                    if (!msg.forgotten) {
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onForget(msg) }
                                    .heightIn(min = 34.dp)
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("Esquecer", style = SiteTiny.copy(fontWeight = FontWeight.Medium), color = SITE_MUTED)
                            }
                        }
                    }
                }
            }
        }

        is GenieMsg.BotReplyMsg -> {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GenieSmallAvatar()
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(bubbleShape)
                        .border(1.dp, SITE_CARD_BORDER, bubbleShape)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Resposta(msg.text)
                    if (msg.actions.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            msg.actions.forEach { ac ->
                                ChipBot(rotulo = ac.label, enabled = !busy) { onBotAction(ac) }
                            }
                        }
                    }
                }
            }
        }

        is GenieMsg.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .border(1.dp, SITE_DESTRUCTIVE.copy(alpha = 0.35f), cardShape)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(msg.text, style = SiteTiny, color = SITE_DESTRUCTIVE)
            }
        }
    }
}

@Composable
private fun GenieSmallAvatar() {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(Color.White)
            .border(1.dp, SITE_CARD_BORDER, CircleShape),
    ) {
        Image(
            painter = painterResource(Res.drawable.genio_avatar),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun GenieChip(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .border(1.dp, SITE_CARD_BORDER, CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .heightIn(min = 36.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = SiteTiny.copy(fontWeight = FontWeight.SemiBold),
            color = if (enabled) SITE_FOREGROUND else SITE_MUTED,
        )
    }
}

// ── Persistência local por usuário e mês (JSON comum Android + iOS) ───────────

private data class RestoredGenieState(
    val msgs: List<GenieMsg>,
    val session: GenieSession,
    val mem: GenieMemState,
    val pending: GeniePending?,
)

private fun saveGenieState(
    msgs: List<GenieMsg>,
    session: GenieSession,
    mem: GenieMemState,
    pending: GeniePending?,
): String {
    val root = JSONObject()
    root.put(
        "msgs",
        JSONArray().apply {
            msgs.forEach { put(msgToJson(it)) }
        },
    )
    root.put(
        "session",
        JSONObject()
            .put("group", session.group ?: JSONObject.NULO)
            .put("realAll", session.realAll)
            .put("realGroups", JSONArray().apply { session.realGroups.forEach { put(it) } })
            .put("decided", JSONArray().apply { session.decided.forEach { put(it) } })
            .put("quiet", session.quiet),
    )
    root.put(
        "mem",
        JSONObject()
            .put("target", mem.target?.let(::targetToJson) ?: JSONObject.NULO)
            .put("batch", JSONArray().apply { mem.batch.forEach { put(targetToJson(it)) } })
            .put("group", mem.group ?: JSONObject.NULO)
            .put("last", mem.last ?: JSONObject.NULO)
            .put("lastTerm", mem.lastTerm ?: JSONObject.NULO),
    )
    root.put("pending", pending?.let(::pendingToJson) ?: JSONObject.NULO)
    return root.toString()
}

private fun restoreGenieState(raw: String): RestoredGenieState {
    val root = runCatching { JSONObject(raw) }.getOrNull()
        ?: return RestoredGenieState(emptyList(), GenieSession(), GenieMemState(), null)
    val msgsArr = root.optJSONArray("msgs")
    val msgs = if (msgsArr != null) {
        (0 until msgsArr.length()).mapNotNull { i ->
            msgsArr.optJSONObject(i)?.let(::msgFromJson)
        }.map { if (it is GenieMsg.Confirm && !it.done) it.copy(done = true) else it }
    } else emptyList()

    val sObj = root.optJSONObject("session")
    val session = if (sObj != null) {
        GenieSession(
            group = sObj.optNullableString("group"),
            realAll = sObj.optBoolean("realAll", false),
            realGroups = sObj.optStringList("realGroups"),
            decided = sObj.optStringList("decided"),
            quiet = sObj.optBoolean("quiet", false),
        )
    } else GenieSession()

    val mObj = root.optJSONObject("mem")
    val mem = if (mObj != null) {
        val batchArr = mObj.optJSONArray("batch")
        val batch = if (batchArr != null) (0 until batchArr.length()).mapNotNull { i -> batchArr.optJSONObject(i)?.let(::targetFromJson) } else emptyList()
        GenieMemState(
            target = mObj.optJSONObject("target")?.let(::targetFromJson),
            batch = batch,
            group = mObj.optNullableString("group"),
            last = mObj.optNullableString("last"),
            income = null,
            recent = null,
            lastTerm = mObj.optNullableString("lastTerm"),
        )
    } else GenieMemState()

    val pending = root.optJSONObject("pending")?.let(::pendingFromJson)
    return RestoredGenieState(msgs, session, mem, pending)
}

private fun msgToJson(m: GenieMsg): JSONObject = JSONObject().put("id", m.id).apply {
    when (m) {
        is GenieMsg.User -> put("role", "user").put("text", m.text)
        is GenieMsg.AnswerMsg -> put("role", "answer").put("answer", answerToJson(m.answer))
        is GenieMsg.Action -> put("role", "action")
            .put("title", m.title)
            .put("lines", JSONArray().apply { m.lines.forEach { put(it) } })
            .put("undone", m.undone)
        is GenieMsg.Pick -> put("role", "pick")
            .put("prompt", m.prompt)
            .put("cmd", cmdToJson(m.cmd))
            .put("done", m.done)
            .put("exclude", m.exclude ?: JSONObject.NULO)
            .put("cancelled", m.cancelled)
            .put("suggested", m.suggested ?: JSONObject.NULO)
        is GenieMsg.Ask -> put("role", "ask")
            .put("prompt", m.prompt)
            .put("hint", m.hint ?: JSONObject.NULO)
            .put("chips", JSONArray().apply { m.chips.forEach { put(it) } })
        is GenieMsg.RealAsk -> put("role", "realAsk")
            .put("group", m.group)
            .put("batch", JSONArray().apply { m.batch.forEach { put(targetToJson(it)) } })
            .put("done", m.done ?: JSONObject.NULO)
        is GenieMsg.Confirm -> put("role", "confirm")
            .put("title", m.title)
            .put("detail", m.detail)
            .put("label", m.label)
            .put("done", m.done)
        is GenieMsg.Learned -> put("role", "learned")
            .put("said", m.said)
            .put("means", m.means)
            .put("phrase", m.phrase)
            .put("forgotten", m.forgotten)
        is GenieMsg.Web -> put("role", "web")
            .put("query", m.query)
            .put("answer", m.answer)
            .put("sources", JSONArray().apply { m.sources.forEach { put(JSONObject().put("title", it.title).put("url", it.url)) } })
            .put("learned", m.learned)
            .put("knowledgeId", m.knowledgeId ?: JSONObject.NULO)
            .put("vote", m.vote ?: JSONObject.NULO)
        is GenieMsg.BotReplyMsg -> put("role", "botReply")
            .put("text", m.text)
            .put(
                "actions",
                JSONArray().apply {
                    m.actions.forEach { a ->
                        put(
                            JSONObject()
                                .put("kind", a.kind)
                                .put("label", a.label)
                                .put("target", a.target ?: JSONObject.NULO),
                        )
                    }
                },
            )
        is GenieMsg.Error -> put("role", "error").put("text", m.text)
    }
}

private fun msgFromJson(o: JSONObject): GenieMsg? {
    val id = o.optString("id").ifEmpty { newUid() }
    return when (o.optString("role")) {
        "user" -> GenieMsg.User(id, o.optString("text"))
        "answer" -> o.optJSONObject("answer")?.let { GenieMsg.AnswerMsg(id, answerFromJson(it)) }
        "action" -> GenieMsg.Action(id, o.optString("title"), o.optStringList("lines"), null, o.optBoolean("undone", false), null)
        "pick" -> {
            val cmd = o.optJSONObject("cmd")?.let(::cmdFromJson) ?: return null
            GenieMsg.Pick(
                id = id,
                prompt = o.optString("prompt"),
                cmd = cmd,
                done = o.optBoolean("done", false),
                exclude = o.optNullableString("exclude"),
                cancelled = o.optBoolean("cancelled", false),
                suggested = o.optNullableString("suggested"),
            )
        }
        "ask" -> GenieMsg.Ask(id, o.optString("prompt"), o.optNullableString("hint"), o.optStringList("chips"))
        "realAsk" -> {
            val batchArr = o.optJSONArray("batch")
            val batch = if (batchArr != null) (0 until batchArr.length()).mapNotNull { i -> batchArr.optJSONObject(i)?.let(::targetFromJson) } else emptyList()
            GenieMsg.RealAsk(id, o.optString("group"), batch, o.optNullableString("done"))
        }
        "confirm" -> GenieMsg.Confirm(id, o.optString("title"), o.optString("detail"), o.optString("label"), null, o.optBoolean("done", true))
        "learned" -> GenieMsg.Learned(id, o.optString("said"), o.optString("means"), o.optString("phrase"), o.optBoolean("forgotten", false))
        "web" -> {
            val sArr = o.optJSONArray("sources")
            val sources = if (sArr != null) (0 until sArr.length()).mapNotNull { i ->
                val s = sArr.optJSONObject(i) ?: return@mapNotNull null
                GenieSource(s.optString("title"), s.optString("url"))
            } else emptyList()
            val kid = if (o.isNull("knowledgeId")) null else o.optInt("knowledgeId", 0).takeIf { it > 0 }
            GenieMsg.Web(id, o.optString("query"), o.optString("answer"), sources, o.optBoolean("learned", false), kid, o.optNullableString("vote"))
        }
        "botReply" -> {
            val aArr = o.optJSONArray("actions")
            val actions = if (aArr != null) (0 until aArr.length()).mapNotNull { i ->
                val a = aArr.optJSONObject(i) ?: return@mapNotNull null
                val kind = a.optString("kind")
                val label = a.optString("label")
                if (kind.isBlank() || label.isBlank()) null
                else BotActionItem(kind, label, a.optNullableString("target"))
            } else emptyList()
            GenieMsg.BotReplyMsg(id, o.optString("text"), actions)
        }
        "error" -> GenieMsg.Error(id, o.optString("text"))
        else -> null
    }
}

private fun answerToJson(a: Answer): JSONObject = JSONObject()
    .put("title", a.title)
    .put("value", a.value ?: JSONObject.NULO)
    .put("tone", a.tone ?: JSONObject.NULO)
    .put("text", a.text ?: JSONObject.NULO)
    .put("lines", JSONArray().apply { a.lines.forEach { put(JSONObject().put("label", it.label).put("value", it.value).put("tone", it.tone ?: JSONObject.NULO)) } })
    .put("note", a.note ?: JSONObject.NULO)
    .put("raw", a.raw ?: JSONObject.NULO)
    .put("chips", JSONArray().apply { a.chips.forEach { put(it) } })

private fun answerFromJson(o: JSONObject): Answer {
    val lArr = o.optJSONArray("lines")
    val lines = if (lArr != null) (0 until lArr.length()).mapNotNull { i ->
        val l = lArr.optJSONObject(i) ?: return@mapNotNull null
        AnswerLine(l.optString("label"), l.optString("value"), l.optNullableString("tone"))
    } else emptyList()
    return Answer(
        title = o.optString("title"),
        value = o.optNullableString("value"),
        tone = o.optNullableString("tone"),
        text = o.optNullableString("text"),
        lines = lines,
        note = o.optNullableString("note"),
        raw = if (o.isNull("raw")) null else o.optDouble("raw"),
        chips = o.optStringList("chips"),
    )
}

private fun targetToJson(t: GenieTarget): JSONObject = JSONObject()
    .put("id", t.id)
    .put("name", t.name)
    .put("groupId", t.groupId)
    .put("groupName", t.groupName)
    .put("type", t.type)
    .put("planned", t.planned)
    .put("actual", t.actual)
    .put("field", t.field)
    .put("base", t.base)

private fun targetFromJson(o: JSONObject): GenieTarget = GenieTarget(
    id = o.optString("id"),
    name = o.optString("name"),
    groupId = o.optString("groupId"),
    groupName = o.optString("groupName"),
    type = o.optString("type", "variavel"),
    planned = o.optDouble("planned", 0.0),
    actual = o.optDouble("actual", 0.0),
    field = o.optString("field", "planned"),
    base = o.optDouble("base", 0.0),
)

private fun cmdToJson(cmd: GenieCmd): JSONObject = JSONObject().apply {
    when (cmd) {
        is GenieCmd.AddItems -> {
            put("kind", "addItems")
            put("group", cmd.group ?: JSONObject.NULO)
            put("paid", cmd.paid)
            put("bare", cmd.bare)
            put(
                "items",
                JSONArray().apply {
                    cmd.items.forEach {
                        put(JSONObject().put("name", it.name).put("value", it.value).put("type", it.type ?: JSONObject.NULO).put("calc", it.calc ?: JSONObject.NULO))
                    }
                },
            )
        }
        is GenieCmd.Spend -> {
            put("kind", "spend")
            put("name", cmd.name)
            put("value", cmd.value ?: JSONObject.NULO)
            put("group", cmd.group ?: JSONObject.NULO)
            put("calc", cmd.calc ?: JSONObject.NULO)
        }
        else -> put("kind", "unknown")
    }
}

private fun cmdFromJson(o: JSONObject): GenieCmd? = when (o.optString("kind")) {
    "addItems" -> {
        val arr = o.optJSONArray("items") ?: return null
        val items = (0 until arr.length()).mapNotNull { i ->
            val it = arr.optJSONObject(i) ?: return@mapNotNull null
            ParsedItem(it.optString("name"), it.optDouble("value", 0.0), it.optNullableString("type"), it.optNullableString("calc"))
        }
        GenieCmd.AddItems(items, o.optNullableString("group"), o.optBoolean("paid", false), o.optBoolean("bare", false))
    }
    "spend" -> GenieCmd.Spend(
        o.optString("name"),
        if (o.isNull("value")) null else o.optDouble("value"),
        o.optNullableString("group"),
        o.optNullableString("calc"),
    )
    else -> null
}

private fun pendingToJson(p: GeniePending): JSONObject = JSONObject().apply {
    when (p) {
        GeniePending.GroupName -> put("kind", "groupName")
        is GeniePending.Item -> put("kind", "item").put("group", p.group ?: JSONObject.NULO)
        is GeniePending.ItemValue -> put("kind", "itemValue").put("name", p.name).put("group", p.group ?: JSONObject.NULO)
        is GeniePending.SpendValue -> put("kind", "spendValue").put("name", p.name).put("group", p.group ?: JSONObject.NULO)
        is GeniePending.SpendName -> put("kind", "spendName").put("value", p.value).put("group", p.group ?: JSONObject.NULO)
        is GeniePending.IncomeValue -> put("kind", "incomeValue").put("description", p.description ?: JSONObject.NULO)
    }
}

private fun pendingFromJson(o: JSONObject): GeniePending? = when (o.optString("kind")) {
    "groupName" -> GeniePending.GroupName
    "item" -> GeniePending.Item(o.optNullableString("group"))
    "itemValue" -> GeniePending.ItemValue(o.optString("name"), o.optNullableString("group"))
    "spendValue" -> GeniePending.SpendValue(o.optString("name"), o.optNullableString("group"))
    "spendName" -> GeniePending.SpendName(o.optDouble("value", 0.0), o.optNullableString("group"))
    "incomeValue" -> GeniePending.IncomeValue(o.optNullableString("description"))
    else -> null
}

private fun JSONObject.optNullableString(key: String): String? =
    if (isNull(key)) null else optString(key).ifBlank { null }

private fun JSONObject.optStringList(key: String): List<String> {
    val arr = optJSONArray(key) ?: return emptyList()
    return (0 until arr.length()).mapNotNull { i -> arr.optString(i).ifBlank { null } }
}
