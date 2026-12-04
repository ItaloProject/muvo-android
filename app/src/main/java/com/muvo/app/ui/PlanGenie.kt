package com.muvo.app.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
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
import androidx.core.content.ContextCompat
import com.muvo.app.R
import com.muvo.app.data.BotActionItem
import com.muvo.app.data.BotMessage
import com.muvo.app.data.BotReply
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
import com.muvo.app.genie.ServerRouteContext
import com.muvo.app.genie.answerToText
import com.muvo.app.genie.normalize
import com.muvo.app.genie.parseGenie
import com.muvo.app.genie.replyAsksQuestion
import com.muvo.app.genie.shouldAskServerFirst
import com.muvo.app.genie.plain
import com.muvo.app.genie.suggest
import com.muvo.app.genie.termAnswer
import com.muvo.app.genie.termById
import com.muvo.app.genie.termExample
import com.muvo.app.genie.toTemplate
import com.muvo.app.robo.Aprenda
import com.muvo.app.robo.ConhecimentoExportado
import com.muvo.app.robo.RoboCaptureBridge
import com.muvo.app.robo.RoboIntents
import com.muvo.app.robo.RoboKnowledge
import com.muvo.app.robo.RoboOverlayService
import com.muvo.app.robo.RoboPermissions
import com.muvo.app.robo.RoboPrefs
import com.muvo.app.robo.RoboScreenReader
import com.muvo.app.robo.RoboSpeaker
import com.muvo.app.robo.RoboVoice
import com.muvo.app.robo.RoboVoiceListener
import com.muvo.app.robo.ScreenReading
import com.muvo.app.robo.ScreenValue
import com.muvo.app.robo.SyncTarget
import com.muvo.app.robo.ValueKind
import com.muvo.app.robo.aplicarValorLido
import com.muvo.app.robo.escolherDestino
import com.muvo.app.robo.loadSyncTargets
import com.muvo.app.ui.icons.Lucide
import com.muvo.app.ui.theme.FunnelDisplay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.sin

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
    "Ver tela",
    "Atualizar saldo",
    "Depurador",
)

private val KEYS = listOf("C", "⌫", "%", "÷", "7", "8", "9", "×", "4", "5", "6", "−", "1", "2", "3", "+", "( )", "0", ",", "=")

private val QUER_CALAR = Regex("""^(muvo |robo |genio )?((pode )?(parar|pare|para|calar|cala|calma)( de (falar|ler))?( a (voz|fala))?|chega|ja chega|ok chega|silencio|fica quiet[oa]|fique quiet[oa]|(cala|calar|fecha|fechar) a boca)( por favor)?$""")

private enum class GenieVoiceState { Idle, Listening, Thinking, Speaking }

private class GenieSyncRow(val value: ScreenValue, initial: SyncTarget?) {
    var target by mutableStateOf(initial)
    var enabled by mutableStateOf(initial != null)
}

private data class GenieTarget(
    val id: String,
    val name: String,
    val groupId: String,
    val groupName: String,
    val type: String,
    val planned: Double,
    val actual: Double,
    val field: String, // "planned" | "actual"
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
        val done: String? = null, // "these" | "always" | "no" | "moved" | null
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
        val vote: String? = null, // "up" | "down" | null
    ) : GenieMsg()

    data class BotReplyMsg(
        override val id: String,
        val text: String,
        val actions: List<BotActionItem> = emptyList(),
        val sharePrompt: Boolean = false,
    ) : GenieMsg()

    data class FileMsg(
        override val id: String,
        val export: ConhecimentoExportado,
    ) : GenieMsg()

    class SyncMsg(
        override val id: String,
        val bank: String?,
        val targets: List<SyncTarget>,
        val rows: List<GenieSyncRow>,
    ) : GenieMsg() {
        var result by mutableStateOf<String?>(null)
        var applying by mutableStateOf(false)
    }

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
    val last: String? = null, // "addItems" | "spend" | "setPlanned" | "addIncome" | null
    val income: GenieIncomeMem? = null,
    val recent: String? = null, // "calc" | "action" | null
    val lastTerm: String? = null,
)

private data class LastCalc(val label: String, val value: String, val raw: Double)

private fun newUid(): String = UUID.randomUUID().toString().take(8)
private fun sameName(a: String, b: String): Boolean = normalize(a) == normalize(b)
private fun withName(list: List<String>, name: String): List<String> =
    if (list.any { sameName(it, name) }) list else list + name
private fun asInput(v: Double): String = (round(v * 100.0) / 100.0).let {
    if (abs(it - round(it)) < 1e-6) round(it).toLong().toString()
    else String.format(java.util.Locale.US, "%.2f", it).trimEnd('0').trimEnd('.').replace('.', ',')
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
            painter = painterResource(R.drawable.genio_avatar),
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
    perguntaInicial: String? = null,
    onConsumedPergunta: () -> Unit = {},
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val g = remember { GenieController(context, scope, api, context.getSharedPreferences("muvo_genio", Context.MODE_PRIVATE)) }
    g.sync(userId, month, monthLabel, salary, groups, items, incomes, colors, onReloadGroups, onReloadItems, onIncomes, onOpenInvestir, onClose)
    g.permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        g.roboTick += 1
        val micOk = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (micOk) {
            g.pendingVoiceResume?.invoke()
        }
        g.pendingVoiceResume = null
    }
    g.speechDialogLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val text = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        val cb = g.pendingSystemSpeech
        g.pendingSystemSpeech = null
        if (!text.isNullOrBlank()) cb?.invoke(text)
    }
    GenieOverlayContent(
        g, userId, month, monthLabel, salary, groups, items, incomes, colors, api,
        onReloadGroups, onReloadItems, onIncomes, onOpenInvestir, perguntaInicial, onConsumedPergunta, onClose,
    )
}


private class GenieController(
    val context: Context,
    val scope: CoroutineScope,
    val api: MuvoApi,
    val prefs: SharedPreferences,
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

    lateinit var permLauncher: ManagedActivityResultLauncher<Array<String>, Map<String, Boolean>>
    lateinit var speechDialogLauncher: ManagedActivityResultLauncher<Intent, ActivityResult>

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

    // Estado de Voz, Live, Segundo Plano (ROBO/PiP) e Ver Tela
    val speaker = RoboVoice.get(context)
    val alive = AtomicBoolean(true)
    var voiceListener by mutableStateOf<RoboVoiceListener?>(null)
    var voiceState by mutableStateOf(if (speaker.isSpeaking()) GenieVoiceState.Speaking else GenieVoiceState.Idle)
    var liveActive by mutableStateOf(false)
    var voiceRepliesOn by mutableStateOf(false)
    var liveErrors by mutableIntStateOf(0)
    var voiceError by mutableStateOf<String?>(null)
    var triedSystemSpeech by mutableStateOf(false)
    var showRoboBar by mutableStateOf(false)
    var roboTick by mutableIntStateOf(0)
    val roboAtivo: Boolean
        get() {
            roboTick
            return RoboPrefs.isActive(context)
        }

    var pendingVoiceResume by mutableStateOf<(() -> Unit)?>(null)
    var pendingSystemSpeech by mutableStateOf<((String) -> Unit)?>(null)

    val storeKey: String get() = "muvo-genio:${userId.ifBlank { "local" }}:$month"
    val today: LocalDate = LocalDate.now()
    val daysInMonth: Int get() = runCatching { YearMonth.parse(month).lengthOfMonth() }.getOrDefault(30)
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
        prefs.edit().remove(storeKey).apply()
    }

    var relistenFn: () -> Unit = { startListen(true) }
    var sendFn: (raw: String?, fromVoice: Boolean) -> Unit = { r, v -> send(r, v) }

    fun stopVoiceInput() {
        voiceListener?.stop()
        voiceListener = null
        if (voiceState == GenieVoiceState.Listening) voiceState = GenieVoiceState.Idle
    }

    fun stopLive() {
        liveActive = false
        RoboCaptureBridge.setLive(false)
        stopVoiceInput()
        speaker.stop()
        if (voiceState == GenieVoiceState.Speaking) voiceState = GenieVoiceState.Idle
    }

    fun speakText(rawText: String, relisten: Boolean = liveActive) {
        val clean = RoboSpeaker.textoParaFalar(rawText)
        if (clean.isBlank()) {
            if (relisten && liveActive && alive.get()) relistenFn()
            return
        }
        voiceState = GenieVoiceState.Speaking
        if (liveActive && alive.get()) RoboCaptureBridge.setLive(true, "speaking")
        speaker.speak(clean) {
            if (!alive.get()) return@speak
            voiceState = GenieVoiceState.Idle
            if (relisten && liveActive) {
                relistenFn()
            } else if (liveActive) {
                RoboCaptureBridge.setLive(true, "idle")
            }
        }
    }

    fun shareConhecimento(exp: ConhecimentoExportado) {
        val envio = Intent(Intent.ACTION_SEND)
            .setType("application/json")
            .putExtra(Intent.EXTRA_STREAM, exp.uri)
            .putExtra(Intent.EXTRA_SUBJECT, "Conhecimento do Muvo")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        envio.clipData = ClipData.newRawUri("conhecimento", exp.uri)
        runCatching {
            context.startActivity(Intent.createChooser(envio, "Enviar conhecimento do Muvo"))
        }
    }

    fun toggleRoboOverlay() {
        if (roboAtivo) {
            RoboOverlayService.stop(context)
            roboTick += 1
            showAnswer(Answer(title = "Modo em segundo plano encerrado."))
            return
        }
        when (RoboPermissions.nextAction(context)) {
            "overlay" -> context.startActivity(RoboPermissions.overlaySettingsIntent(context))
            "notifications" -> {
                val perms = buildList {
                    add(Manifest.permission.RECORD_AUDIO)
                    if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                }.toTypedArray()
                permLauncher.launch(perms)
            }
            else -> {
                if (!RoboPermissions.hasMic(context) || !RoboPermissions.hasNotifications(context)) {
                    val perms = buildList {
                        add(Manifest.permission.RECORD_AUDIO)
                        if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                    }.toTypedArray()
                    permLauncher.launch(perms)
                }
                RoboOverlayService.startModernFlow(context)
                roboTick += 1
                onClose()
            }
        }
    }

    suspend fun currentScreenReading(): ScreenReading? {
        val recent = RoboCaptureBridge.latestReading
        if (!RoboCaptureBridge.sharing) return recent
        val frame = withContext(Dispatchers.IO) { RoboCaptureBridge.frame() }
        if (frame != null) {
            val fresh = withContext(Dispatchers.IO) { runCatching { RoboScreenReader.read(frame) }.getOrNull() }
            frame.recycle()
            if (fresh != null) {
                RoboCaptureBridge.setLatestReading(fresh)
                return fresh
            }
        }
        return recent
    }

    fun describeScreenMessage(reading: ScreenReading?): Pair<String, Boolean> {
        if (!RoboCaptureBridge.sharing && reading == null) {
            return "Não estou vendo sua tela agora. Toque em **Compartilhar tela com o Muvo** abaixo para ativar a visão em segundo plano e o PiP sobre bancos." to true
        }
        val r = reading ?: return "Ainda estou lendo a tela. Tente de novo em um segundo." to false
        if (r.isBlank) {
            return "Recebi a imagem da tela, mas não achei texto nela. Alguns apps de banco bloqueiam captura de tela por segurança." to false
        }
        val desc = buildString {
            append(if (r.bank != null) "Estou vendo o app **${r.bank}**." else "Estou vendo a sua tela.")
            if (r.values.isEmpty()) {
                append("\n\nLi ${r.lines.size} texto(s), mas nenhum valor em R$. Abra a tela de saldo ou investimentos e me chame de novo.")
                r.lines.take(4).forEach { append("\n- ${it.take(60)}") }
            } else {
                append("\n")
                r.conta.forEach { append("\n- No banco · ${it.label.ifBlank { "saldo" }}: **${money(it.amount)}**") }
                r.invest.forEach { append("\n- Investido · ${it.label.ifBlank { "valor" }}: **${money(it.amount)}**") }
                val outros = r.values.filter { it.kind == ValueKind.OUTRO }
                outros.take(4).forEach {
                    append("\n- Na tela · ${it.label.ifBlank { "valor" }}: **${money(it.amount)}**")
                }
                if (outros.size > 4) append("\n- Mais ${outros.size - 4} outro(s) valor(es) na tela.")
                append("\n\nDiga **atualizar saldo** para eu levar esses valores para o Muvo.")
            }
        }
        return desc to false
    }

    suspend fun runScreenSync() {
        val reading = currentScreenReading()
        if (!RoboCaptureBridge.sharing && reading == null) {
            push(
                GenieMsg.BotReplyMsg(
                    id = newUid(),
                    text = "Não estou vendo sua tela agora. Compartilhe a tela para eu ler seu saldo ou investimentos e atualizar o Muvo.",
                    sharePrompt = true,
                ),
            )
            return
        }
        if (reading == null) {
            push(GenieMsg.BotReplyMsg(newUid(), "Ainda estou lendo a tela. Tente de novo em um segundo."))
            return
        }
        val achados = reading.syncable.take(8)
        if (achados.isEmpty()) {
            val txt = if (reading.isBlank) {
                "Não consegui ler texto nesta tela. Alguns apps bloqueiam captura por segurança."
            } else {
                "Vejo ${reading.bank?.let { "o app **$it**" } ?: "a tela"}, mas não achei valores de saldo nem investimentos em R$. Abra a tela de saldo ou investimentos e me chame."
            }
            push(GenieMsg.BotReplyMsg(newUid(), txt))
            return
        }
        val targets = withContext(Dispatchers.IO) { runCatching { api.loadSyncTargets() } }.getOrNull()
        if (targets == null) {
            push(GenieMsg.BotReplyMsg(newUid(), "Li a tela, mas não consegui abrir suas contas no Muvo agora."))
            return
        }
        val rows = achados.map { GenieSyncRow(it, escolherDestino(it, reading.bank, targets)) }
        val prompt = "Li ${achados.size} valor(es)${reading.bank?.let { " no **$it**" } ?: ""}. Confira abaixo e toque em **Aplicar** ou diga **confirmar**."
        push(GenieMsg.BotReplyMsg(newUid(), prompt))
        push(GenieMsg.SyncMsg(newUid(), reading.bank, targets, rows))
    }

    suspend fun applyScreenSync(item: GenieMsg.SyncMsg) {
        if (item.applying || item.result != null) return
        val jobs = item.rows.filter { it.enabled && it.target != null }.map { it.target!! to it.value.amount }
        if (jobs.isEmpty()) {
            push(GenieMsg.BotReplyMsg(newUid(), "Marque pelo menos um valor e escolha a conta onde ele entra."))
            return
        }
        item.applying = true
        val linhas = withContext(Dispatchers.IO) {
            jobs.map { (alvo, valor) ->
                runCatching { api.aplicarValorLido(alvo, valor) }
                    .getOrElse { "${alvo.name}: não consegui gravar (${it.message ?: "erro"})." }
            }
        }
        item.result = linhas.joinToString("\n") { "- $it" }
        item.applying = false
        val resumo = linhas.joinToString(" ")
        RoboPrefs.setLastInsight(context, resumo)
        if (liveActive || voiceRepliesOn) {
            speakText("Pronto. $resumo")
        }
    }

    suspend fun anexarArquivoConhecimento() {
        val exp = withContext(Dispatchers.IO) { RoboKnowledge.exportar(context) }
        if (exp != null) {
            push(GenieMsg.FileMsg(newUid(), exp))
        } else {
            push(GenieMsg.Error(newUid(), "Não consegui gerar o arquivo de conhecimento agora."))
        }
    }

    suspend fun ensinarConhecimento(pergunta: String, resposta: String, origem: String) {
        val total = withContext(Dispatchers.IO) {
            RoboKnowledge.aprender(context, pergunta, resposta, origem)
            RoboKnowledge.totalLicoes(context)
        }
        val exp = withContext(Dispatchers.IO) { RoboKnowledge.exportar(context) }
        val texto = if (pergunta.isBlank()) {
            "Anotei como contexto: **${resposta.take(160)}**. Já tenho $total lição(ões). Gerei o arquivo abaixo para você baixar e enviar ao desenvolvedor."
        } else {
            "Aprendi! Quando perguntarem **${pergunta.take(120)}**, vou responder: ${resposta.take(200)}. Já tenho $total lição(ões). Gerei o arquivo abaixo para você baixar e enviar ao desenvolvedor."
        }
        push(GenieMsg.BotReplyMsg(newUid(), texto))
        if (exp != null) push(GenieMsg.FileMsg(newUid(), exp))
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
        val last = msgs.lastOrNull { it !is GenieMsg.User && it !is GenieMsg.FileMsg }
        return when (last) {
            is GenieMsg.BotReplyMsg -> ServerRouteContext(
                awaitingServer = !last.sharePrompt && replyAsksQuestion(last.text),
                lastWasServerAnswer = !last.sharePrompt,
            )
            is GenieMsg.Web -> ServerRouteContext(lastWasServerAnswer = true)
            else -> ServerRouteContext()
        }
    }

    suspend fun tryServerFirst(): Boolean {
        val history = buildBotHistory()
        val reply = withContext(Dispatchers.IO) { runCatching { api.botChat(history, "Plano") }.getOrNull() } ?: return false
        if (RoboIntents.ehFallbackSemIa(reply.reply)) return false
        RoboPrefs.setLastInsight(context, reply.reply)
        push(GenieMsg.BotReplyMsg(newUid(), reply.reply, reply.actions))
        return true
    }

    fun learn(miss: String, means: String) {
        val tpl = toTemplate(miss, means) ?: return
        learned = listOf(tpl) + learned.filter { it.phrase != tpl.phrase }
        scope.launch(Dispatchers.IO) { runCatching { api.saveGeniePhrase(tpl.phrase, tpl.rewrite) } }
        push(GenieMsg.Learned(newUid(), miss, means, tpl.phrase))
    }

    fun forget(msg: GenieMsg.Learned) {
        learned = learned.filter { it.phrase != msg.phrase }
        patchMsg(msg.id) { if (it is GenieMsg.Learned) it.copy(forgotten = true) else it }
        scope.launch(Dispatchers.IO) { runCatching { api.deleteGeniePhrase(msg.phrase) } }
    }

    suspend fun createGroup(name: String, offset: Int = 0): PlanGroup = withContext(Dispatchers.IO) {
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
        withContext(Dispatchers.IO) {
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
                    withContext(Dispatchers.IO) {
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
        val rows = withContext(Dispatchers.IO) {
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
                    withContext(Dispatchers.IO) {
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
            withContext(Dispatchers.IO) {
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
                        withContext(Dispatchers.IO) {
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
        val row = withContext(Dispatchers.IO) {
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
                    withContext(Dispatchers.IO) {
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
                    withContext(Dispatchers.IO) {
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
        val next = withContext(Dispatchers.IO) {
            api.addPlanIncomeReturning(month, cmd.description, cmd.value)
        }
        onIncomes(next)
        val added = next.find { it.id !in beforeIds }
        val total = next.sumOf { it.amount }
        val id = newUid()
        val undoFn: (suspend () -> Unit)? = added?.let { inc ->
            suspend {
                val after = withContext(Dispatchers.IO) { api.deletePlanIncomeReturning(inc.id) }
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
        withContext(Dispatchers.IO) {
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
                    withContext(Dispatchers.IO) {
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
        scope.launch(Dispatchers.IO) { api.reportGenieMiss(text, fallback) }
    }

    fun notUnderstood(text: String, title: String = "Ainda não sei fazer isso. Tente assim:") {
        missRef = text to System.currentTimeMillis()
        logMiss(text, "ajuda")
        val helpAns = answer(GenieCmd.Help, snapshot, cdiAnual)!!
        showAnswer(
            helpAns.copy(
                title = title,
                note = "Escreva de outro jeito (eu aprendo sinônimos) ou diga: \"Aprenda, quando eu perguntar ... responda ...\".",
            ),
        )
    }

    suspend fun searchWeb(text: String, fresh: Boolean = false, fromBotFallback: Boolean = false, modo: String = "chat", leitura: ScreenReading? = null) {
        val prev = if (fresh) null else msgs.lastOrNull { it is GenieMsg.Web } as? GenieMsg.Web
        val res = withContext(Dispatchers.IO) {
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
                if (fromBotFallback) {
                    withContext(Dispatchers.IO) {
                        RoboKnowledge.registrarSemResposta(context, text, errMsg.ifBlank { "sem_resposta" }, "sem_resposta", modo, leitura)
                    }
                }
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

    suspend fun askBotOrWeb(text: String, fromVoice: Boolean) {
        val normText = RoboScreenReader.norm(text)
        val localLicao = withContext(Dispatchers.IO) { RoboKnowledge.buscar(context, text) }
        if (localLicao != null) {
            push(GenieMsg.BotReplyMsg(newUid(), localLicao.resposta))
            return
        }
        val modo = when {
            liveActive -> "live"
            fromVoice -> "voz"
            else -> "chat"
        }
        val history = buildBotHistory()
        val result = if (serverTriedFor == text) {
            Result.success(BotReply("", emptyList()))
        } else {
            withContext(Dispatchers.IO) { runCatching { api.botChat(history, "Plano") } }
        }
        val reading = RoboCaptureBridge.latestReading
        result.onSuccess { reply ->
            val bruto = reply.reply
            val semResposta = RoboIntents.ehFallbackSemIa(bruto)
            if (!semResposta) {
                RoboPrefs.setLastInsight(context, bruto)
                push(GenieMsg.BotReplyMsg(newUid(), bruto, reply.actions))
                return@onSuccess
            }
            if (RoboIntents.FALA_DA_TELA.containsMatchIn(normText) && (RoboCaptureBridge.sharing || reading != null)) {
                val (desc, promptShare) = describeScreenMessage(currentScreenReading())
                push(GenieMsg.BotReplyMsg(newUid(), desc, sharePrompt = promptShare))
                return@onSuccess
            }
            if (looksLikeWebQuestion(text)) {
                searchWeb(text, fresh = false, fromBotFallback = true, modo = modo, leitura = reading)
            } else {
                withContext(Dispatchers.IO) {
                    RoboKnowledge.registrarSemResposta(context, text, bruto, "sem_resposta", modo, reading)
                }
                notUnderstood(text)
            }
        }.onFailure { err ->
            val errMsg = err.message?.takeIf { it.isNotBlank() } ?: "Não consegui consultar o assistente agora."
            if (looksLikeWebQuestion(text)) {
                searchWeb(text, fresh = false, fromBotFallback = true, modo = modo, leitura = reading)
            } else {
                withContext(Dispatchers.IO) {
                    RoboKnowledge.registrarSemResposta(context, text, errMsg, "erro", modo, reading)
                }
                push(GenieMsg.Error(newUid(), errMsg))
            }
        }
    }

    suspend fun voteWeb(msg: GenieMsg.Web, vote: String) {
        if (msg.vote != null || busy) return
        patchMsg(msg.id) { if (it is GenieMsg.Web) it.copy(vote = vote) else it }
        if (msg.knowledgeId != null) {
            scope.launch(Dispatchers.IO) { runCatching { api.voteGenieKnowledge(msg.knowledgeId, vote) } }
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
            withContext(Dispatchers.IO) { api.deletePlanItem(item.id) }
            onReloadItems()
            val groupName = groups.find { it.id == item.groupId }?.name ?: ""
            push(
                GenieMsg.Action(
                    id = newUid(),
                    title = "${item.name} apagado",
                    lines = listOf("${money(item.planned)} planejado · ${money(item.actual)} gasto${if (groupName.isNotEmpty()) " · $groupName" else ""}"),
                    undo = {
                        withContext(Dispatchers.IO) {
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
                        withContext(Dispatchers.IO) { api.deletePlanGroup(group.id) }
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
        withContext(Dispatchers.IO) {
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
                    withContext(Dispatchers.IO) {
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
                askBotOrWeb(text, fromVoice = false)
            }
            else -> {
                val a = answer(cmd, snapshot, cdiAnual)
                if (a != null) showAnswer(a)
            }
        }
    }

    suspend fun runCmdWithSource(cmd: GenieCmd, text: String, fromVoice: Boolean) {
        if (cmd is GenieCmd.Unknown) {
            askBotOrWeb(text, fromVoice = fromVoice)
        } else {
            runCmd(cmd, text)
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

    fun genieSpokenText(newMsgs: List<GenieMsg>): String = newMsgs.mapNotNull { m ->
        when (m) {
            is GenieMsg.BotReplyMsg -> m.text
            is GenieMsg.AnswerMsg -> listOfNotNull(m.answer.title, m.answer.value, m.answer.text, m.answer.note).joinToString(". ")
            is GenieMsg.Action -> (listOf(m.title) + m.lines.take(2)).joinToString(". ")
            is GenieMsg.Ask -> listOfNotNull(m.prompt, m.hint).joinToString(". ")
            is GenieMsg.RealAsk -> "${m.group}: esses itens já são gastos reais?"
            is GenieMsg.Confirm -> "${m.title}. ${m.detail}"
            is GenieMsg.Learned -> "Aprendi: ${m.said} significa ${m.means}."
            is GenieMsg.Web -> m.answer
            is GenieMsg.FileMsg -> "Arquivo ${m.export.nome} gerado com ${m.export.licoes} lições."
            is GenieMsg.SyncMsg -> null
            is GenieMsg.Error -> m.text
            is GenieMsg.Pick -> m.prompt
            is GenieMsg.User -> null
        }
    }.joinToString(" ").trim()

    suspend fun tratarComandoRobo(text: String, n: String): Boolean {
        val aprenda = RoboKnowledge.interpretarAprenda(text)
        if (aprenda != null) {
            when (aprenda) {
                is Aprenda.Par -> ensinarConhecimento(aprenda.pergunta, aprenda.resposta, "aprenda")
                is Aprenda.SoResposta -> {
                    val pend = withContext(Dispatchers.IO) { RoboKnowledge.ultimaPendente(context) }
                    val par = if (pend != null) Aprenda.Par(pend.pergunta, aprenda.resposta) else RoboKnowledge.definicaoComoPar(aprenda.resposta)
                    if (par != null) ensinarConhecimento(par.pergunta, par.resposta, "aprenda")
                    else ensinarConhecimento("", aprenda.resposta, "contexto")
                }
                Aprenda.SemConteudo -> {
                    val pend = withContext(Dispatchers.IO) { RoboKnowledge.ultimaPendente(context) }
                    push(
                        GenieMsg.BotReplyMsg(
                            newUid(),
                            "Para me ensinar, diga: **Aprenda, quando eu perguntar ... responda ...**" +
                                (pend?.let { "\n\nÚltima pergunta sem resposta: **${it.pergunta.take(120)}**. Diga só **Aprenda** e a resposta dela." } ?: ""),
                        ),
                    )
                }
            }
            return true
        }
        if (RoboIntents.EXPORTAR.containsMatchIn(n)) {
            push(GenieMsg.BotReplyMsg(newUid(), "Gerei o arquivo de conhecimento. Baixe ou compartilhe abaixo."))
            anexarArquivoConhecimento()
            return true
        }
        if (RoboIntents.DEPURADOR.containsMatchIn(n)) {
            val resumo = withContext(Dispatchers.IO) { RoboKnowledge.resumoDepurador(context) }
            push(GenieMsg.BotReplyMsg(newUid(), resumo))
            anexarArquivoConhecimento()
            return true
        }
        val syncPendente = msgs.lastOrNull { it is GenieMsg.SyncMsg && it.result == null } as? GenieMsg.SyncMsg
        if (syncPendente != null && RoboIntents.CONFIRMAR.containsMatchIn(n)) {
            applyScreenSync(syncPendente)
            return true
        }
        if (RoboIntents.ATUALIZAR.containsMatchIn(n)) {
            runScreenSync()
            return true
        }
        if (RoboIntents.VER.containsMatchIn(n)) {
            val (desc, promptShare) = describeScreenMessage(currentScreenReading())
            push(GenieMsg.BotReplyMsg(newUid(), desc, sharePrompt = promptShare))
            return true
        }
        return false
    }


    fun startListen(continuousLive: Boolean = liveActive) {
        if (busy || voiceState == GenieVoiceState.Listening) return
        if (voiceState == GenieVoiceState.Speaking) {
            speaker.stop()
            voiceState = GenieVoiceState.Idle
        }
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            pendingVoiceResume = {
                if (continuousLive) startListen(true) else startListen(false)
            }
            val perms = buildList {
                add(Manifest.permission.RECORD_AUDIO)
                if (Build.VERSION.SDK_INT >= 33 && !RoboPermissions.hasNotifications(context)) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }.toTypedArray()
            permLauncher.launch(perms)
            return
        }
        voiceError = null
        voiceState = GenieVoiceState.Listening
        if (liveActive) RoboCaptureBridge.setLive(true, "listening")
        val listener = RoboVoiceListener(
            context = context,
            onPartial = { partial ->
                inputField = TextFieldValue(partial, TextRange(partial.length))
            },
            onResult = { recognized ->
                liveErrors = 0
                voiceState = GenieVoiceState.Idle
                sendFn(recognized, true)
            },
            onError = { msg, code ->
                voiceState = GenieVoiceState.Idle
                if (liveActive) {
                    val silencio = code == SpeechRecognizer.ERROR_NO_MATCH ||
                        code == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                    if (silencio && liveErrors < 1) {
                        liveErrors += 1
                        scope.launch {
                            delay(650)
                            if (liveActive && alive.get() && voiceState == GenieVoiceState.Idle && !busy) {
                                startListen(true)
                            }
                        }
                    } else {
                        liveErrors = 0
                        RoboCaptureBridge.setLive(true, "idle")
                        voiceError = if (silencio) null else msg
                    }
                } else if (RoboVoiceListener.usarFallback(code) && !triedSystemSpeech) {
                    triedSystemSpeech = true
                    pendingSystemSpeech = { texto -> sendFn(texto, true) }
                    val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
                        .putExtra(RecognizerIntent.EXTRA_PROMPT, "Fale com o Muvo Gênio")
                    try {
                        speechDialogLauncher.launch(speechIntent)
                    } catch (_: ActivityNotFoundException) {
                        pendingSystemSpeech = null
                        voiceError = msg
                    }
                } else {
                    voiceError = msg
                }
            },
        )
        voiceListener = listener
        listener.start()
    }


    fun startLive() {
        if (liveActive) return
        liveActive = true
        liveErrors = 0
        voiceError = null
        RoboCaptureBridge.setLive(true, "listening")
        startListen(true)
    }

    fun send(raw: String? = null, fromVoice: Boolean = false) {
        val text = withLastInput(raw ?: input)
        if (text.isBlank() || busy) return
        stopVoiceInput()
        speaker.stop()
        voiceError = null
        inputField = TextFieldValue("")
        val n = RoboScreenReader.norm(text)

        if (QUER_CALAR.containsMatchIn(n)) {
            push(GenieMsg.User(newUid(), text))
            voiceState = GenieVoiceState.Idle
            push(GenieMsg.BotReplyMsg(newUid(), "Ok, parei de falar."))
            if (liveActive) {
                RoboCaptureBridge.setLive(true, "idle")
                scope.launch {
                    delay(350)
                    if (liveActive && alive.get() && voiceState == GenieVoiceState.Idle && !busy) relistenFn()
                }
            }
            return
        }

        if (liveActive && RoboIntents.ENCERRAR_LIVE.containsMatchIn(n)) {
            push(GenieMsg.User(newUid(), text))
            val farewell = "Até logo! O modo Live foi encerrado."
            push(GenieMsg.BotReplyMsg(newUid(), farewell))
            voiceState = GenieVoiceState.Speaking
            RoboCaptureBridge.setLive(true, "speaking")
            speaker.speak(farewell) { stopLive() }
            return
        }

        val beforeCount = msgs.size
        val routeCtx = serverRouteContext()
        push(GenieMsg.User(newUid(), text))
        busy = true
        if (liveActive) {
            voiceState = GenieVoiceState.Thinking
            RoboCaptureBridge.setLive(true, "thinking")
        }
        scope.launch {
            try {
                if (tratarComandoRobo(text, n)) return@launch

                serverTriedFor = null
                if (pending == null && shouldAskServerFirst(text, routeCtx)) {
                    if (tryServerFirst()) return@launch
                    serverTriedFor = text
                }

                val openPick = if (pending != null) null else msgs.lastOrNull { it is GenieMsg.Pick && !it.done && !it.cancelled } as? GenieMsg.Pick
                if (openPick != null) {
                    val cleanPick = normalize(text).replace(Regex("""[?!.]+$"""), "")
                    val named = if (cleanPick.length >= 3 && cleanPick.split(" ").size <= 3) {
                        findGroup(cleanPick.replace(Regex("""^(?:em|no|na|no grupo|grupo)\s+"""), ""), groupNames)
                    } else null
                    if (Regex("""^(?:sim|s|ss|pode|pode ser|isso|ok|okay|beleza|blz|manda|confirma|confirmo|claro|aham|esse|nesse|nele|la|ali|isso mesmo)$""").matches(cleanPick) && openPick.suggested != null) {
                        patchMsg(openPick.id) { if (it is GenieMsg.Pick) it.copy(done = true) else it }
                        val nextCmd = when (val c = openPick.cmd) {
                            is GenieCmd.AddItems -> c.copy(group = openPick.suggested)
                            is GenieCmd.Spend -> c.copy(group = openPick.suggested)
                            else -> c
                        }
                        runCmdWithSource(nextCmd, "", fromVoice)
                        return@launch
                    }
                    if (Regex("""^(?:nao|n|outro|outro grupo|em outro|noutro)$""").matches(cleanPick) && openPick.suggested != null) {
                        patchMsg(openPick.id) { if (it is GenieMsg.Pick) it.copy(cancelled = true) else it }
                        push(GenieMsg.Pick(newUid(), "Em qual grupo, então?", openPick.cmd, exclude = openPick.suggested))
                        return@launch
                    }
                    if (Regex("""^(?:cancela|cancelar|esquece|deixa|deixa pra la)$""").matches(cleanPick)) {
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
                        runCmdWithSource(nextCmd, "", fromVoice)
                        return@launch
                    }
                }

                val openReal = if (pending != null || openPick != null) null else msgs.lastOrNull { it is GenieMsg.RealAsk && it.done == null } as? GenieMsg.RealAsk
                if (openReal != null) {
                    val cleanReal = normalize(text).replace(Regex("""[?!.]+$"""), "")
                    if (Regex("""^(?:sim|s|pode|isso|ok|claro|sempre|todos|todas|e os proximos|os proximos)\b""").containsMatchIn(cleanReal) &&
                        Regex("""\b(?:sempre|proxim\w*|todos|todas|daqui|a partir|tambem os proximos)\b""").containsMatchIn(cleanReal)
                    ) {
                        answerReal(openReal, "always")
                        return@launch
                    }
                    if (Regex("""^(?:sim|s|ss|pode|pode ser|isso|ok|claro|aham|sao|sao sim|ja|ja sao|ja paguei|foi pago|foram pagos|gasto real|real|reais|so estes|so esses|sim so estes|sim so esses)$""").matches(cleanReal)) {
                        answerReal(openReal, "these")
                        return@launch
                    }
                    if (Regex("""^(?:nao|n|so planejado|ainda nao|nao sao|planejado|nao so planejado)$""").matches(cleanReal)) {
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
                runCmdWithSource(cmd, text, fromVoice)
                val understood = cmd !is GenieCmd.Unknown && cmd !is GenieCmd.Help && cmd !is GenieCmd.Chat
                if (miss != null && understood && pending == null && fromLearned == null &&
                    System.currentTimeMillis() - miss.second < 3 * 60_000L && looksLikeRephrase(miss.first, said)
                ) {
                    learn(miss.first, said)
                }
            } catch (e: Exception) {
                push(GenieMsg.Error(newUid(), e.message ?: "Algo deu errado. Tente de novo."))
            } finally {
                busy = false
                val added = msgs.drop(beforeCount + 1)
                if (liveActive || voiceRepliesOn || fromVoice) {
                    val spoken = genieSpokenText(added)
                    if (spoken.isNotBlank()) {
                        speakText(spoken, relisten = liveActive)
                    } else if (liveActive) {
                        voiceState = GenieVoiceState.Idle
                        relistenFn()
                    } else {
                        voiceState = GenieVoiceState.Idle
                    }
                } else if (voiceState == GenieVoiceState.Thinking) {
                    voiceState = GenieVoiceState.Idle
                }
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
    perguntaInicial: String?,
    onConsumedPergunta: () -> Unit,
    onClose: () -> Unit,
) {
    val context = g.context
    val scope = g.scope
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val input = g.input
    val suggestions = remember(input, g.knownNames) { suggest(input, g.knownNames) }
    LaunchedEffect(Unit) {
        g.cdiAnual = withContext(Dispatchers.IO) { api.marketCdi() }
        g.learned = withContext(Dispatchers.IO) { runCatching { api.geniePhrases() }.getOrDefault(emptyList()) }
        if (g.speaker.isSpeaking()) {
            g.voiceState = GenieVoiceState.Speaking
            g.speaker.rebind {
                if (g.alive.get()) g.voiceState = GenieVoiceState.Idle
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            g.alive.set(false)
            g.voiceListener?.stop()
            g.voiceListener = null
            if (g.liveActive) RoboCaptureBridge.setLive(false)
            // Não paramos g.speaker.stop() aqui: a fala continua persistente em segundo plano ao fechar/minimizar.
        }
    }

    // Restaura conversa e combinados por usuário + mês.
    LaunchedEffect(g.storeKey) {
        val raw = g.prefs.getString(g.storeKey, null)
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
            g.prefs.edit().putString(g.storeKey, saveGenieState(g.msgs.takeLast(60), g.session, g.mem, g.pending)).apply()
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

    LaunchedEffect(perguntaInicial) {
        val p = perguntaInicial?.trim()
        if (!p.isNullOrEmpty()) {
            g.send(p, fromVoice = false)
            onConsumedPergunta()
        }
    }

    LaunchedEffect(g.msgs.size, g.busy) {
        val lastIdx = listState.layoutInfo.totalItemsCount - 1
        if (lastIdx >= 0) listState.animateScrollToItem(lastIdx)
    }

    val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
    val tecladoAberto = imeBottom > 0
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val compactVisor = tecladoAberto || screenHeightDp < 700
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SITE_BACKGROUND)
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
    ) {
        // Cabeçalho
        val headerSubtitle = when {
            g.liveActive && g.voiceState == GenieVoiceState.Listening -> "Live · ouvindo… fale agora"
            g.liveActive && g.voiceState == GenieVoiceState.Thinking -> "Live · pensando…"
            g.liveActive && g.voiceState == GenieVoiceState.Speaking -> "Live · falando…"
            g.liveActive -> "Modo Live ativo · diga \"encerrar\" para sair"
            g.voiceState == GenieVoiceState.Listening -> "Ouvindo… fale agora"
            g.voiceState == GenieVoiceState.Speaking -> "Falando em voz alta…"
            g.roboAtivo -> "Tela compartilhada (PiP) · $monthLabel"
            else -> "Calcula e organiza $monthLabel"
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(2.dp, if (g.liveActive) EMERALD else SITE_FOREGROUND, CircleShape),
            ) {
                Image(
                    painter = painterResource(R.drawable.genio_avatar),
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
                    headerSubtitle,
                    style = SiteMicro,
                    color = if (g.liveActive || g.roboAtivo) EMERALD else SITE_MUTED,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (g.voiceState == GenieVoiceState.Speaking) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(SITE_DESTRUCTIVE.copy(alpha = 0.16f))
                        .border(1.dp, SITE_DESTRUCTIVE.copy(alpha = 0.5f), CircleShape)
                        .clickable {
                            g.speaker.stop()
                            g.voiceState = GenieVoiceState.Idle
                        }
                        .heightIn(min = 34.dp)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Parar voz", style = SiteMicro.copy(fontWeight = FontWeight.SemiBold), color = SITE_DESTRUCTIVE)
                }
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (g.showRoboBar || g.roboAtivo || g.liveActive) EMERALD.copy(alpha = 0.14f) else Color.Transparent)
                    .clickable { g.showRoboBar = !g.showRoboBar },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Lucide.Eye,
                    contentDescription = "Recursos de voz, Live, tela e segundo plano",
                    tint = if (g.showRoboBar || g.roboAtivo || g.liveActive) EMERALD else SITE_MUTED,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (g.msgs.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !g.busy) { g.clearChat() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Lucide.Trash2, contentDescription = "Limpar conversa", tint = SITE_MUTED, modifier = Modifier.size(18.dp))
                }
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Lucide.X, contentDescription = "Fechar", tint = SITE_MUTED, modifier = Modifier.size(20.dp))
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SITE_CARD_BORDER))

        AnimatedVisibility(
            visible = g.showRoboBar,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VISOR_BG)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    GenieToolbarPill(
                        label = if (g.liveActive) "Live ativo · Parar" else "Modo Live",
                        active = g.liveActive,
                        onClick = { if (g.liveActive) g.stopLive() else g.startLive() },
                    )
                    GenieToolbarPill(
                        label = if (g.roboAtivo) "Encerrar segundo plano (PiP)" else "Segundo plano (Orbe / PiP)",
                        active = g.roboAtivo,
                        onClick = { g.toggleRoboOverlay() },
                    )
                    GenieToolbarPill(
                        label = if (g.voiceRepliesOn || g.liveActive) "Voz: ligada" else "Voz: desligada",
                        active = g.voiceRepliesOn || g.liveActive,
                        onClick = {
                            g.voiceRepliesOn = !g.voiceRepliesOn
                            if (!g.voiceRepliesOn && !g.liveActive) {
                                g.speaker.stop()
                                if (g.voiceState == GenieVoiceState.Speaking) g.voiceState = GenieVoiceState.Idle
                            }
                        },
                    )
                    GenieToolbarPill(
                        label = "Ver tela",
                        active = false,
                        enabled = !g.busy,
                        onClick = { g.send("Ver tela") },
                    )
                    GenieToolbarPill(
                        label = "Atualizar saldo",
                        active = false,
                        enabled = !g.busy,
                        onClick = { g.send("Atualizar saldo") },
                    )
                    GenieToolbarPill(
                        label = "Depurador",
                        active = false,
                        enabled = !g.busy,
                        onClick = { g.send("Depurador") },
                    )
                }
            }
        }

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
                            painter = painterResource(R.drawable.genio_lampada_full),
                            contentDescription = "Mascote do Muvo Gênio",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.height(if (screenHeightDp >= 720) 152.dp else 110.dp),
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
                            "Contas, planejamento, carteira, simulações, visão de tela (PiP) e voz ao vivo em uma única conversa.",
                            style = SiteTiny,
                            color = SITE_MUTED,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 300.dp),
                        )
                        Spacer(Modifier.height(14.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            EXAMPLES.forEach { ex ->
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
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "CARTEIRA, VOZ E TELA",
                            style = SiteMicro.copy(fontWeight = FontWeight.SemiBold),
                            color = SITE_MUTED,
                        )
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            GenieToolbarPill(
                                label = if (g.liveActive) "Live ativo" else "Modo Live",
                                active = g.liveActive,
                                onClick = { if (g.liveActive) g.stopLive() else g.startLive() },
                            )
                            GenieToolbarPill(
                                label = if (g.roboAtivo) "Segundo plano ativo" else "Compartilhar tela (PiP)",
                                active = g.roboAtivo,
                                onClick = { g.toggleRoboOverlay() },
                            )
                            BOT_EXAMPLES.forEach { ex ->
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
                                                withContext(Dispatchers.IO) { api.setRiskProfile(alvo) }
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
                        onShareScreen = { g.toggleRoboOverlay() },
                        onShareFile = { exp -> g.shareConhecimento(exp) },
                        onApplySync = { syncMsg -> scope.launch { g.applyScreenSync(syncMsg) } },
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

        if (g.liveActive) {
            GenieLiveStrip(
                voiceState = g.voiceState,
                partial = if (g.voiceState == GenieVoiceState.Listening) g.input else "",
                onMic = {
                    when (g.voiceState) {
                        GenieVoiceState.Listening -> g.stopVoiceInput()
                        GenieVoiceState.Thinking -> Unit
                        else -> g.startListen(true)
                    }
                },
                onStopLive = { g.stopLive() },
            )
        }

        g.voiceError?.let { vErr ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(vErr, style = SiteMicro, color = SITE_DESTRUCTIVE, modifier = Modifier.weight(1f))
                Text(
                    "Fechar",
                    style = SiteMicro.copy(fontWeight = FontWeight.SemiBold),
                    color = SITE_MUTED,
                    modifier = Modifier
                        .clickable { g.voiceError = null }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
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
                                    clipboard.setText(AnnotatedString(displayValue))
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
                                    clipboard.setText(AnnotatedString(displayValue))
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

        // Banner de sessão (grupo fixo / gasto real ligado)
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

        // Tira de sugestões de autocompletar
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
                g.voiceState == GenieVoiceState.Listening -> "Ouvindo… fale agora"
                g.pending != null -> "Responda aqui…"
                g.lastCalc != null -> "Continue a conta: + 10%, × 12…"
                else -> "Conta, carteira ou pedido…"
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(CircleShape)
                    .background(INPUT_BG)
                    .border(
                        1.dp,
                        if (g.voiceState == GenieVoiceState.Listening) EMERALD else SITE_CARD_BORDER,
                        CircleShape,
                    )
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

            val listening = g.voiceState == GenieVoiceState.Listening
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            listening -> EMERALD
                            g.liveActive -> EMERALD.copy(alpha = 0.22f)
                            else -> Color.Transparent
                        },
                    )
                    .border(
                        1.dp,
                        if (listening || g.liveActive) EMERALD else SITE_CARD_BORDER,
                        CircleShape,
                    )
                    .clickable(enabled = !g.busy) {
                        if (listening) g.stopVoiceInput() else g.startListen(g.liveActive)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Lucide.Mic,
                    contentDescription = if (listening) "Parar microfone" else "Falar com o Muvo Gênio",
                    tint = if (listening) SITE_BACKGROUND else if (g.liveActive) EMERALD else SITE_FOREGROUND,
                    modifier = Modifier.size(19.dp),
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
                                    .height(if (screenHeightDp >= 700) 44.dp else 40.dp)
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
    onShareScreen: () -> Unit,
    onShareFile: (ConhecimentoExportado) -> Unit,
    onApplySync: (GenieMsg.SyncMsg) -> Unit,
) {
    val cardShape = RoundedCornerShape(16.dp)
    val bubbleShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp)
    val uriHandler = LocalUriHandler.current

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
                                    .clickable { runCatching { uriHandler.openUri(s.url) } }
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
                            val dotColor = parseGroupColor(g.color)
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
                    if (msg.actions.isNotEmpty() || msg.sharePrompt) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            msg.actions.forEach { ac ->
                                ChipBot(rotulo = ac.label, enabled = !busy) { onBotAction(ac) }
                            }
                            if (msg.sharePrompt) {
                                ChipBot(rotulo = "Compartilhar tela com o Muvo", enabled = !busy) { onShareScreen() }
                            }
                        }
                    }
                }
            }
        }

        is GenieMsg.FileMsg -> {
            val exp = msg.export
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(VISOR_BG)
                    .border(1.dp, EMERALD.copy(alpha = 0.45f), cardShape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(exp.nome, style = SiteBodyStrong, color = SITE_FOREGROUND)
                Text(
                    "${exp.licoes} lição(ões) · ${exp.semResposta} sem resposta" +
                        if (exp.salvoEmDownloads) " · salvo em Downloads/Muvo" else "",
                    style = SiteMicro,
                    color = SITE_MUTED,
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(EMERALD)
                        .clickable { onShareFile(exp) }
                        .heightIn(min = 36.dp)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Baixar / compartilhar arquivo",
                        style = SiteTiny.copy(fontWeight = FontWeight.SemiBold),
                        color = SITE_BACKGROUND,
                    )
                }
            }
        }

        is GenieMsg.SyncMsg -> {
            GenieSyncCard(
                msg = msg,
                busy = busy,
                onApply = { onApplySync(msg) },
            )
        }
    }
}

@Composable
private fun GenieToolbarPill(
    label: String,
    active: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (active) EMERALD else Color.Transparent)
            .border(1.dp, if (active) EMERALD else SITE_CARD_BORDER, CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.5f)
            .heightIn(min = 32.dp)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = SiteMicro.copy(fontWeight = FontWeight.SemiBold),
            color = if (active) SITE_BACKGROUND else SITE_FOREGROUND,
            maxLines = 1,
        )
    }
}

@Composable
private fun GenieLiveStrip(
    voiceState: GenieVoiceState,
    partial: String,
    onMic: () -> Unit,
    onStopLive: () -> Unit,
) {
    val label = when (voiceState) {
        GenieVoiceState.Listening -> if (partial.isNotBlank()) "Ouvindo: $partial" else "Modo Live · ouvindo…"
        GenieVoiceState.Thinking -> "Modo Live · pensando…"
        GenieVoiceState.Speaking -> "Modo Live · falando…"
        GenieVoiceState.Idle -> "Modo Live ativo · toque no microfone"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(EMERALD.copy(alpha = 0.12f))
            .border(1.dp, EMERALD.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GenieLivePulse(active = voiceState == GenieVoiceState.Listening || voiceState == GenieVoiceState.Speaking)
        Text(
            label,
            style = SiteTiny.copy(fontWeight = FontWeight.SemiBold),
            color = SITE_FOREGROUND,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onMic),
        )
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .border(1.dp, SITE_DESTRUCTIVE.copy(alpha = 0.55f), CircleShape)
                .clickable(onClick = onStopLive)
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text("Parar", style = SiteMicro.copy(fontWeight = FontWeight.SemiBold), color = SITE_DESTRUCTIVE)
        }
    }
}

@Composable
private fun GenieLivePulse(active: Boolean) {
    val transition = rememberInfiniteTransition(label = "genie-live-pulse")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phase",
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (i in 0 until 4) {
            val h = if (active) (6f + 8f * ((sin(phase + i * 0.9f) + 1f) * 0.5f)) else 4f
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(h.dp)
                    .clip(CircleShape)
                    .background(EMERALD),
            )
        }
    }
}

@Composable
private fun GenieSyncCard(
    msg: GenieMsg.SyncMsg,
    busy: Boolean,
    onApply: () -> Unit,
) {
    val cardShape = RoundedCornerShape(16.dp)
    val selecionados = msg.rows.count { it.enabled && it.target != null }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(VISOR_BG)
            .border(1.dp, SITE_CARD_BORDER, cardShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            if (msg.bank != null) "Valores lidos em ${msg.bank}" else "Valores lidos na tela",
            style = SiteBodyStrong,
            color = SITE_FOREGROUND,
        )
        if (msg.targets.isEmpty()) {
            Text(
                "Nenhuma conta ou meta cadastrada no Muvo para receber esses valores.",
                style = SiteMicro,
                color = SITE_MUTED,
            )
        } else {
            msg.rows.forEach { row ->
                val v = row.value
                val alvo = row.target
                val kindLabel = when (v.kind) {
                    ValueKind.CONTA -> "Conta"
                    ValueKind.INVEST -> "Investimento"
                    ValueKind.OUTRO -> "Valor"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, if (row.enabled) EMERALD.copy(alpha = 0.55f) else SITE_CARD_BORDER, RoundedCornerShape(10.dp))
                        .clickable(enabled = msg.result == null && !msg.applying) { row.enabled = !row.enabled }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(if (row.enabled) EMERALD else Color.Transparent)
                            .border(1.dp, if (row.enabled) EMERALD else SITE_MUTED, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (row.enabled) {
                            Icon(Lucide.Check, contentDescription = null, tint = SITE_BACKGROUND, modifier = Modifier.size(11.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "$kindLabel · ${money(v.amount)}",
                            style = SiteTiny.copy(fontWeight = FontWeight.SemiBold),
                            color = SITE_FOREGROUND,
                        )
                        if (v.label.isNotBlank()) {
                            Text(v.label, style = SiteMicro, color = SITE_MUTED, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (msg.targets.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .border(1.dp, SITE_CARD_BORDER, CircleShape)
                                .clickable(enabled = msg.result == null && !msg.applying) {
                                    val idx = msg.targets.indexOfFirst { it.id == alvo?.id }
                                    row.target = msg.targets[(idx + 1) % msg.targets.size]
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                alvo?.name ?: "Escolher",
                                style = SiteMicro.copy(fontWeight = FontWeight.SemiBold),
                                color = SITE_FOREGROUND,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        val res = msg.result
        if (res != null) {
            Text(res, style = SiteTiny, color = EMERALD)
        } else if (msg.targets.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(if (selecionados > 0 && !msg.applying && !busy) EMERALD else VISOR_BORDER)
                    .clickable(enabled = selecionados > 0 && !msg.applying && !busy, onClick = onApply)
                    .heightIn(min = 38.dp)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (msg.applying) "Atualizando Muvo…" else "Aplicar $selecionados valor(es) no Muvo",
                    style = SiteTiny.copy(fontWeight = FontWeight.SemiBold),
                    color = if (selecionados > 0 && !msg.applying && !busy) SITE_BACKGROUND else SITE_MUTED,
                )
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
            painter = painterResource(R.drawable.genio_avatar),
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

private fun parseGroupColor(hex: String): Color = runCatching {
    val clean = hex.removePrefix("#")
    Color(("FF$clean").toLong(16))
}.getOrDefault(Color(0xFF8B5CF6))

// ── Persistência local por usuário e mês ──────────────────────────────────────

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
            msgs.filter { it !is GenieMsg.FileMsg && it !is GenieMsg.SyncMsg }
                .forEach { put(msgToJson(it)) }
        },
    )
    root.put(
        "session",
        JSONObject()
            .put("group", session.group ?: JSONObject.NULL)
            .put("realAll", session.realAll)
            .put("realGroups", JSONArray(session.realGroups))
            .put("decided", JSONArray(session.decided))
            .put("quiet", session.quiet),
    )
    root.put(
        "mem",
        JSONObject()
            .put("target", mem.target?.let(::targetToJson) ?: JSONObject.NULL)
            .put("batch", JSONArray().apply { mem.batch.forEach { put(targetToJson(it)) } })
            .put("group", mem.group ?: JSONObject.NULL)
            .put("last", mem.last ?: JSONObject.NULL)
            .put("lastTerm", mem.lastTerm ?: JSONObject.NULL),
    )
    root.put("pending", pending?.let(::pendingToJson) ?: JSONObject.NULL)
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
            .put("lines", JSONArray(m.lines))
            .put("undone", m.undone)
        is GenieMsg.Pick -> put("role", "pick")
            .put("prompt", m.prompt)
            .put("cmd", cmdToJson(m.cmd))
            .put("done", m.done)
            .put("exclude", m.exclude ?: JSONObject.NULL)
            .put("cancelled", m.cancelled)
            .put("suggested", m.suggested ?: JSONObject.NULL)
        is GenieMsg.Ask -> put("role", "ask")
            .put("prompt", m.prompt)
            .put("hint", m.hint ?: JSONObject.NULL)
            .put("chips", JSONArray(m.chips))
        is GenieMsg.RealAsk -> put("role", "realAsk")
            .put("group", m.group)
            .put("batch", JSONArray().apply { m.batch.forEach { put(targetToJson(it)) } })
            .put("done", m.done ?: JSONObject.NULL)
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
            .put("knowledgeId", m.knowledgeId ?: JSONObject.NULL)
            .put("vote", m.vote ?: JSONObject.NULL)
        is GenieMsg.Error -> put("role", "error").put("text", m.text)
        is GenieMsg.BotReplyMsg -> put("role", "botReply")
            .put("text", m.text)
            .put("sharePrompt", m.sharePrompt)
            .put(
                "actions",
                JSONArray().apply {
                    m.actions.forEach { a ->
                        put(
                            JSONObject()
                                .put("kind", a.kind)
                                .put("label", a.label)
                                .put("target", a.target ?: JSONObject.NULL),
                        )
                    }
                },
            )
        is GenieMsg.FileMsg, is GenieMsg.SyncMsg -> put("role", "skip")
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
        "error" -> GenieMsg.Error(id, o.optString("text"))
        "botReply" -> {
            val aArr = o.optJSONArray("actions")
            val actions = if (aArr != null) (0 until aArr.length()).mapNotNull { i ->
                val a = aArr.optJSONObject(i) ?: return@mapNotNull null
                val kind = a.optString("kind")
                val label = a.optString("label")
                if (kind.isBlank() || label.isBlank()) null
                else BotActionItem(kind, label, a.optNullableString("target"))
            } else emptyList()
            GenieMsg.BotReplyMsg(
                id = id,
                text = o.optString("text"),
                actions = actions,
                sharePrompt = o.optBoolean("sharePrompt", false),
            )
        }
        else -> null
    }
}

private fun answerToJson(a: Answer): JSONObject = JSONObject()
    .put("title", a.title)
    .put("value", a.value ?: JSONObject.NULL)
    .put("tone", a.tone ?: JSONObject.NULL)
    .put("text", a.text ?: JSONObject.NULL)
    .put("lines", JSONArray().apply { a.lines.forEach { put(JSONObject().put("label", it.label).put("value", it.value).put("tone", it.tone ?: JSONObject.NULL)) } })
    .put("note", a.note ?: JSONObject.NULL)
    .put("raw", a.raw ?: JSONObject.NULL)
    .put("chips", JSONArray(a.chips))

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
            put("group", cmd.group ?: JSONObject.NULL)
            put("paid", cmd.paid)
            put("bare", cmd.bare)
            put(
                "items",
                JSONArray().apply {
                    cmd.items.forEach {
                        put(JSONObject().put("name", it.name).put("value", it.value).put("type", it.type ?: JSONObject.NULL).put("calc", it.calc ?: JSONObject.NULL))
                    }
                },
            )
        }
        is GenieCmd.Spend -> {
            put("kind", "spend")
            put("name", cmd.name)
            put("value", cmd.value ?: JSONObject.NULL)
            put("group", cmd.group ?: JSONObject.NULL)
            put("calc", cmd.calc ?: JSONObject.NULL)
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
        is GeniePending.Item -> put("kind", "item").put("group", p.group ?: JSONObject.NULL)
        is GeniePending.ItemValue -> put("kind", "itemValue").put("name", p.name).put("group", p.group ?: JSONObject.NULL)
        is GeniePending.SpendValue -> put("kind", "spendValue").put("name", p.name).put("group", p.group ?: JSONObject.NULL)
        is GeniePending.SpendName -> put("kind", "spendName").put("value", p.value).put("group", p.group ?: JSONObject.NULL)
        is GeniePending.IncomeValue -> put("kind", "incomeValue").put("description", p.description ?: JSONObject.NULL)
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
