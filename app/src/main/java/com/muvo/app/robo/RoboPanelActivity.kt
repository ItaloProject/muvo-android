package com.muvo.app.robo

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.os.SystemClock
import android.speech.RecognizerIntent
import android.util.Base64
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.muvo.app.R
import com.muvo.app.data.BotMessage
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.botChat
import com.muvo.app.data.botChatComTela
import com.muvo.app.ui.PontosDigitando
import com.muvo.app.ui.Resposta
import com.muvo.app.ui.SITE_FOREGROUND
import com.muvo.app.ui.SITE_GREEN_400
import com.muvo.app.ui.SITE_MUTED
import com.muvo.app.ui.SiteBody
import com.muvo.app.ui.SiteBodyStrong
import com.muvo.app.ui.SiteMicro
import com.muvo.app.ui.icons.Lucide
import com.muvo.app.ui.moeda
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.style.TextAlign
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Painel flutuante do ROBO: abre compacto exatamente ao lado do orbe flutuante, mantendo o mesmo
 * visual de vidro escuro + anel iridescente e deixando o app de trás visível.
 */
class RoboPanelActivity : ComponentActivity() {

    private var onMicGranted: (() -> Unit)? = null
    private var onSpeechText: ((String) -> Unit)? = null

    /** Enquanto true, o painel não se fecha ao sair da tela (diálogo de voz/permissão por cima). */
    private var keepOpen = false
    private var closing = false
    private val listenTick = mutableIntStateOf(0)
    private val liveTick = mutableIntStateOf(0)
    private val anchorYPx = mutableIntStateOf(-1)
    private val dockedRight = mutableStateOf(true)

    private val micPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        keepOpen = false
        if (granted) onMicGranted?.invoke()
    }

    private val speechDialog = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        keepOpen = false
        val text = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!text.isNullOrBlank()) onSpeechText?.invoke(text)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val autoListen = intent.getBooleanExtra(EXTRA_AUTO_LISTEN, false)
        val live = intent.getBooleanExtra(EXTRA_LIVE, false)
        anchorYPx.intValue = intent.getIntExtra(EXTRA_ANCHOR_Y_PX, -1)
        dockedRight.value = intent.getBooleanExtra(EXTRA_DOCKED_RIGHT, true)

        setContent {
            RoboPanelScreen(
                autoListen = autoListen,
                listenTick = listenTick.intValue,
                live = live,
                liveTick = liveTick.intValue,
                anchorYPx = anchorYPx.intValue,
                dockedRight = dockedRight.value,
                onRequestMic = { resume ->
                    keepOpen = true
                    onMicGranted = resume
                    micPermission.launch(Manifest.permission.RECORD_AUDIO)
                },
                onSystemSpeech = { onText ->
                    onSpeechText = onText
                    keepOpen = true
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
                        .putExtra(RecognizerIntent.EXTRA_PROMPT, "Fale com o Muvo")
                    try {
                        speechDialog.launch(intent)
                        true
                    } catch (_: ActivityNotFoundException) {
                        keepOpen = false
                        false
                    }
                },
                onClose = { closeAndRestorePip() },
            )
        }
    }

    private fun closeAndRestorePip() {
        if (closing) return
        closing = true
        RoboCaptureBridge.setLive(false)
        RoboCaptureBridge.onPanelClosed()
        val active = RoboPrefs.isActive(this)
        if (active && RoboCaptureBridge.bankMode && RoboPermissions.supportsPip(this)) {
            runCatching { startActivity(RoboPipActivity.intent(this)) }
        } else if (active) {
            runCatching {
                startService(
                    Intent(this, RoboOverlayService::class.java)
                        .setAction(RoboOverlayService.ACTION_SHOW_BUBBLE),
                )
            }
        }
        finish()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        closing = false
        val y = intent.getIntExtra(EXTRA_ANCHOR_Y_PX, -1)
        if (y >= 0) anchorYPx.intValue = y
        if (intent.hasExtra(EXTRA_DOCKED_RIGHT)) {
            dockedRight.value = intent.getBooleanExtra(EXTRA_DOCKED_RIGHT, true)
        }
        if (intent.getBooleanExtra(EXTRA_AUTO_LISTEN, false)) listenTick.intValue += 1
        if (intent.getBooleanExtra(EXTRA_LIVE, false)) liveTick.intValue += 1
    }

    override fun onStop() {
        super.onStop()
        if (keepOpen || isChangingConfigurations || closing) return
        closing = true
        RoboCaptureBridge.setLive(false)
        RoboCaptureBridge.onPanelClosed()
        if (RoboPrefs.isActive(this)) {
            runCatching {
                startService(
                    Intent(this, RoboOverlayService::class.java)
                        .setAction(RoboOverlayService.ACTION_SHOW_BUBBLE),
                )
            }
        }
        finish()
    }

    override fun onDestroy() {
        if (!isChangingConfigurations) RoboCaptureBridge.onPanelClosed()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_AUTO_LISTEN = "auto_listen"
        const val EXTRA_LIVE = "live"
        const val EXTRA_ANCHOR_Y_PX = "anchor_y_px"
        const val EXTRA_DOCKED_RIGHT = "docked_right"

        fun intent(
            context: Context,
            autoListen: Boolean = false,
            live: Boolean = false,
            anchorYPx: Int = -1,
            dockedRight: Boolean = true,
        ): Intent =
            Intent(context, RoboPanelActivity::class.java)
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT,
                )
                .putExtra(EXTRA_AUTO_LISTEN, autoListen)
                .putExtra(EXTRA_LIVE, live)
                .putExtra(EXTRA_ANCHOR_Y_PX, anchorYPx)
                .putExtra(EXTRA_DOCKED_RIGHT, dockedRight)
    }
}

// ---------------------------------------------------------------------------------------------
// Cores do ecossistema do Orbe Flutuante
// ---------------------------------------------------------------------------------------------

private val ORB_GLASS_BG = Color(0xF511111B)
private val ORB_SURFACE = Color(0xFF191926)
private val ORB_SURFACE_BORDER = Color(0x28FFFFFF)
private val ORB_VIOLET = Color(0xFFA78BFA)
private val ORB_VIOLET_SOLID = Color(0xFF8B5CF6)
private val ORB_CYAN = Color(0xFF38BDF8)
private val ORB_EMERALD = Color(0xFF4ADE80)
private val ORB_AMBER = Color(0xFFFB923C)
private val ORB_USER_BUBBLE = Color(0x3D8B5CF6)
private val ORB_USER_BORDER = Color(0x66A78BFA)

// ---------------------------------------------------------------------------------------------
// Modelo da conversa
// ---------------------------------------------------------------------------------------------

private enum class PanelMode { Idle, Listening, Thinking, Speaking }

private sealed interface PanelItem
private class UserItem(val text: String) : PanelItem
private class MuvoItem(val text: String) : PanelItem

/** Um valor lido na tela e a conta do Muvo que vai recebê-lo. */
private class SyncRow(val value: ScreenValue, initial: SyncTarget?) {
    var target by mutableStateOf(initial)
    var enabled by mutableStateOf(initial != null)
}

/** Conferência dos valores lidos: nada é gravado até o usuário tocar em Aplicar. */
private class SyncItem(val bank: String?, val targets: List<SyncTarget>, val rows: List<SyncRow>) : PanelItem {
    var result by mutableStateOf<String?>(null)
    var applying by mutableStateOf(false)
}

private sealed interface Vision {
    data object Off : Vision
    class Ready(val thumb: ImageBitmap, val reading: ScreenReading?, val done: Boolean) : Vision
}

private val QUER_ATUALIZAR = Regex("""(atualiz|sincroniz|import|puxar|puxe|registr|lanc)\w*.*(rendiment|saldo|invest|banco|valor|conta)|\brendimentos?\b|quanto rendeu""")
private val QUER_VER = Regex("""(o que|oque|que).*(ve|vendo|ver|enxerg|aparece)|veja a tela|ver a tela|ler a tela|le a tela|leia a tela|o que tem na tela""")
private val QUER_CONFIRMAR = Regex("""^(sim|confirm\w*|aplic\w*|pode (atualizar|aplicar|gravar)|grav\w*|atualiz\w+ (tudo|isso|agora))$""")
private val QUER_ENCERRAR_LIVE = Regex("""(encerrar|encerra|parar|para de falar|tchau|ate logo|ate mais|desligar|finalizar).*(live|conversa|vo(z)?|robo|muvo)?$|^(encerrar|parar|tchau|ate logo|ate mais|desligar)$""")

private val SUGESTOES = listOf("Ver tela", "Atualizar saldo", "Minha carteira")

// ---------------------------------------------------------------------------------------------
// Tela flutuante ancorada ao lado do orbe
// ---------------------------------------------------------------------------------------------

@Composable
private fun RoboPanelScreen(
    autoListen: Boolean,
    listenTick: Int,
    live: Boolean,
    liveTick: Int,
    anchorYPx: Int,
    dockedRight: Boolean,
    onRequestMic: (resume: () -> Unit) -> Unit,
    onSystemSpeech: (onText: (String) -> Unit) -> Boolean,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val items = remember {
        mutableStateListOf<PanelItem>().apply {
            RoboCaptureBridge.chatHistory.forEach { (role, text) ->
                add(if (role == "user") UserItem(text) else MuvoItem(text))
            }
        }
    }
    var input by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(PanelMode.Idle) }
    var error by remember { mutableStateOf<String?>(null) }
    var voice by remember { mutableStateOf<RoboVoiceListener?>(null) }
    var ready by remember { mutableStateOf(false) }
    var expandedHeight by remember { mutableStateOf(false) }
    var vision by remember { mutableStateOf<Vision>(Vision.Off) }
    var triedSystemSpeech by remember { mutableStateOf(false) }
    var liveActive by remember { mutableStateOf(false) }
    var liveErrors by remember { mutableIntStateOf(0) }
    val speaker = remember { RoboSpeaker(context) }

    fun stopVoice() {
        voice?.stop()
        voice = null
        if (mode == PanelMode.Listening) mode = PanelMode.Idle
    }

    fun stopLive() {
        liveActive = false
        RoboCaptureBridge.setLive(false)
        stopVoice()
        speaker.stop()
        if (mode == PanelMode.Speaking) mode = PanelMode.Idle
    }

    fun setLiveBridgeState(state: String) {
        if (liveActive) RoboCaptureBridge.setLive(true, state)
    }

    /** Definido junto de [startListen] (funções locais não têm referência forward em Kotlin). */
    var relistenFn: () -> Unit = {}

    fun addUser(text: String) {
        items += UserItem(text)
        RoboCaptureBridge.chatHistory += "user" to text
    }

    fun addMuvo(text: String) {
        items += MuvoItem(text)
        RoboCaptureBridge.chatHistory += "assistant" to text
    }

    fun reply(text: String) {
        addMuvo(text)
        mode = PanelMode.Idle
    }

    /** Fala a resposta em voz alta (modo Live) e reabre a escuta ao terminar, como o Gemini Live. */
    fun speakAndRelisten(text: String) {
        if (!liveActive) return
        mode = PanelMode.Speaking
        setLiveBridgeState("speaking")
        speaker.speak(text) {
            if (!liveActive) return@speak
            mode = PanelMode.Idle
            relistenFn()
        }
    }

    /** Screenshot atual em JPEG base64 (720px) para o backend multimodal ver a tela a cada turno. */
    fun screenshotJpeg(): String? {
        val frame = RoboCaptureBridge.frame() ?: return null
        return try {
            val targetW = 720
            val scaled = if (frame.width > targetW) {
                val h = (frame.height * targetW / frame.width).coerceAtLeast(1)
                Bitmap.createScaledBitmap(frame, targetW, h, true)
            } else {
                frame
            }
            val baos = java.io.ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 70, baos)
            if (scaled !== frame) scaled.recycle()
            Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        } catch (_: Throwable) {
            null
        } finally {
            frame.recycle()
        }
    }

    fun describe(): String {
        val v = vision
        if (v !is Vision.Ready) {
            return "Não estou vendo sua tela. Ative o ROBO compartilhando a tela, abra o app do banco e me chame de novo."
        }
        val r = v.reading ?: return "Ainda estou lendo a tela. Tente de novo em um segundo."
        if (r.isBlank) {
            return "Recebi a imagem da tela, mas não achei texto nela. Alguns apps bloqueiam captura de tela por segurança."
        }
        return buildString {
            append(if (r.bank != null) "Estou vendo o app **${r.bank}**." else "Estou vendo a sua tela.")
            if (r.values.isEmpty()) {
                append("\n\nLi ${r.lines.size} linhas de texto, mas nenhum valor em R$. Abra a tela de saldo ou investimentos e me chame de novo.")
                r.lines.take(5).forEach { append("\n- ${it.take(60)}") }
            } else {
                append("\n")
                r.conta.forEach { append("\n- No banco · ${it.label.ifBlank { "saldo" }}: **${moeda(it.amount)}**") }
                r.invest.forEach { append("\n- Investido · ${it.label.ifBlank { "valor" }}: **${moeda(it.amount)}**") }
                val outros = r.values.size - r.conta.size - r.invest.size
                if (outros > 0) append("\n- Mais $outros valor(es) que não são saldo nem investimento (fatura, limite…)")
                append("\n\nDiga **atualizar rendimento** para eu levar esses valores para o Muvo.")
            }
        }
    }

    fun runUpdate() {
        val v = vision
        if (v !is Vision.Ready) {
            reply("Não estou vendo sua tela. Ative o ROBO compartilhando a tela, abra o app do banco na tela de saldo ou investimentos e me chame.")
            return
        }
        val r = v.reading
        if (r == null) {
            reply("Ainda estou lendo a tela. Tente de novo em um segundo.")
            return
        }
        val achados = (r.conta + r.invest).take(8)
        if (achados.isEmpty()) {
            reply(
                if (r.isBlank) "Não consegui ler texto nesta tela. Alguns apps bloqueiam captura por segurança."
                else "Vejo ${r.bank?.let { "o app **$it**" } ?: "a tela"}, mas não achei saldo nem investimentos em R$. Abra a tela de saldo ou de investimentos e me chame de novo.",
            )
            return
        }
        mode = PanelMode.Thinking
        scope.launch {
            val alvos = withContext(Dispatchers.IO) { runCatching { MuvoApi(context).loadSyncTargets() } }
            alvos.onSuccess { targets ->
                val rows = achados.map { SyncRow(it, escolherDestino(it, r.bank, targets)) }
                val prompt = "Li na tela${r.bank?.let { " do **$it**" } ?: ""}. Confira os valores e toque em **Aplicar**. Só gravo depois da sua confirmação."
                addMuvo(prompt)
                items += SyncItem(r.bank, targets, rows)
                expandedHeight = true
                mode = PanelMode.Idle
                if (liveActive) speakAndRelisten(prompt)
            }.onFailure {
                reply("Li a tela, mas não consegui abrir suas contas no Muvo agora. Tente de novo em instantes.")
            }
        }
    }

    fun applySync(item: SyncItem) {
        if (item.applying || item.result != null) return
        val jobs = item.rows.filter { it.enabled && it.target != null }.map { it.target!! to it.value.amount }
        if (jobs.isEmpty()) {
            reply("Marque pelo menos um valor e escolha a conta onde ele entra.")
            return
        }
        item.applying = true
        mode = PanelMode.Thinking
        scope.launch {
            val api = MuvoApi(context)
            val linhas = withContext(Dispatchers.IO) {
                jobs.map { (alvo, valor) ->
                    runCatching { api.aplicarValorLido(alvo, valor) }
                        .getOrElse { "${alvo.name}: não consegui gravar (${it.message ?: "erro"})." }
                }
            }
            item.result = linhas.joinToString("\n") { "- $it" }
            item.applying = false
            mode = PanelMode.Idle
            RoboPrefs.setLastInsight(context, linhas.joinToString(" "))
            if (liveActive) speakAndRelisten("Pronto. " + linhas.joinToString(" "))
        }
    }

    fun askBot() {
        mode = PanelMode.Thinking
        setLiveBridgeState("thinking")
        val history = items.mapNotNull {
            when (it) {
                is UserItem -> BotMessage("user", it.text)
                is MuvoItem -> BotMessage("assistant", it.text)
                else -> null
            }
        }
        scope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { MuvoApi(context).botChat(history, "robo").reply } }
            result.onSuccess {
                RoboPrefs.setLastInsight(context, it)
                reply(it)
                if (liveActive) speakAndRelisten(it)
            }.onFailure {
                error = "Não consegui responder. Tente de novo."
                mode = PanelMode.Idle
            }
        }
    }

    /**
     * Turno do modo Live: envia a fala + screenshot atual ao backend multimodal
     * (visão em tempo real), fala a resposta e reabre a escuta automaticamente.
     */
    fun sendLive(raw: String) {
        val text = raw.trim()
        if (text.isBlank() || mode == PanelMode.Thinking || mode == PanelMode.Speaking) return
        stopVoice()
        input = ""
        error = null
        addUser(text)
        val n = RoboScreenReader.norm(text)

        if (QUER_ENCERRAR_LIVE.containsMatchIn(n)) {
            mode = PanelMode.Speaking
            setLiveBridgeState("speaking")
            val farewell = "Até logo! O modo Live foi encerrado."
            addMuvo(farewell)
            speaker.speak(farewell) { stopLive() }
            return
        }

        val pendente = items.lastOrNull { it is SyncItem && it.result == null } as? SyncItem
        when {
            pendente != null && QUER_CONFIRMAR.containsMatchIn(n) -> applySync(pendente)
            QUER_ATUALIZAR.containsMatchIn(n) -> runUpdate()
            else -> {
                mode = PanelMode.Thinking
                setLiveBridgeState("thinking")
                val previous = items.dropLast(1).mapNotNull {
                    when (it) {
                        is UserItem -> BotMessage("user", it.text)
                        is MuvoItem -> BotMessage("assistant", it.text)
                        else -> null
                    }
                }
                scope.launch {
                    val jpeg = withContext(Dispatchers.IO) { screenshotJpeg() }
                    val result = withContext(Dispatchers.IO) {
                        runCatching {
                            val api = MuvoApi(context)
                            if (!jpeg.isNullOrBlank()) api.botChatComTela(text, jpeg, previous).reply
                            else api.botChat(listOf(BotMessage("user", text)), "robo").reply
                        }
                    }
                    result.onSuccess { bruto ->
                        val semIA = RoboScreenReader.norm(bruto).contains("sem inteligencia artificial")
                        val resposta = when {
                            !semIA -> bruto
                            QUER_VER.containsMatchIn(n) -> describe()
                            else -> "Ainda não converso livremente: a IA do servidor está desligada. " +
                                "Diga \"o que você vê\" ou \"atualizar rendimento\"."
                        }
                        if (!semIA) RoboPrefs.setLastInsight(context, resposta)
                        reply(resposta)
                        speakAndRelisten(resposta)
                    }.onFailure {
                        error = "Não consegui responder. Tente de novo."
                        mode = PanelMode.Idle
                        if (liveActive) {
                            liveErrors += 1
                            if (liveErrors >= 2) stopLive() else {
                                scope.launch {
                                    delay(1_200)
                                    if (liveActive) relistenFn()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    fun send(raw: String) {
        val text = raw.trim()
        if (text.isBlank() || mode == PanelMode.Thinking) return
        stopVoice()
        input = ""
        error = null
        addUser(text)
        val n = RoboScreenReader.norm(text)
        val pendente = items.lastOrNull { it is SyncItem && it.result == null } as? SyncItem
        when {
            pendente != null && QUER_CONFIRMAR.containsMatchIn(n) -> applySync(pendente)
            QUER_ATUALIZAR.containsMatchIn(n) -> runUpdate()
            QUER_VER.containsMatchIn(n) -> reply(describe())
            else -> askBot()
        }
    }

    fun startListen() {
        if (mode == PanelMode.Thinking || mode == PanelMode.Listening || mode == PanelMode.Speaking) return
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            onRequestMic { if (liveActive) startListen() }
            return
        }
        error = null
        mode = PanelMode.Listening
        setLiveBridgeState("listening")
        val listener = RoboVoiceListener(
            context = context,
            onPartial = { input = it },
            onResult = { text ->
                liveErrors = 0
                if (liveActive) {
                    mode = PanelMode.Idle
                    sendLive(text)
                } else {
                    mode = PanelMode.Idle
                    send(text)
                }
            },
            onError = { msg, code ->
                mode = PanelMode.Idle
                if (liveActive) {
                    liveErrors += 1
                    if (liveErrors < 2) {
                        scope.launch {
                            delay(1_200)
                            if (liveActive) startListen()
                        }
                    } else {
                        stopLive()
                        error = msg
                    }
                } else if (RoboVoiceListener.usarFallback(code) && !triedSystemSpeech) {
                    triedSystemSpeech = true
                    val abriu = onSystemSpeech { texto -> send(texto) }
                    if (!abriu) error = msg
                } else {
                    error = msg
                }
            },
        )
        voice = listener
        listener.start()
    }

    relistenFn = { startListen() }

    fun startLive() {
        if (liveActive) return
        liveActive = true
        liveErrors = 0
        RoboCaptureBridge.setLive(true, "listening")
        startListen()
    }

    DisposableEffect(Unit) {
        onDispose {
            stopVoice()
            speaker.shutdown()
            if (liveActive) RoboCaptureBridge.setLive(false)
        }
    }
    BackHandler { onClose() }

    // Abertura rápida: captura o quadro limpo antes do card brotar ao lado do orbe.
    // O serviço já mantém a leitura OCR em tempo real com o painel fechado; aqui só o thumbnail.
    LaunchedEffect(Unit) {
        delay(240)
        val frame = if (RoboCaptureBridge.sharing) withContext(Dispatchers.IO) { RoboCaptureBridge.frame() } else null
        RoboCaptureBridge.onPanelOpened()
        ready = true
        if (frame != null) {
            val thumb = Bitmap.createScaledBitmap(frame, frame.width / 4, frame.height / 4, true).asImageBitmap()
            val fresh = RoboCaptureBridge.latestReading
                ?.takeIf { SystemClock.elapsedRealtime() - RoboCaptureBridge.latestReadingAtElapsed < 15_000 }
            vision = Vision.Ready(thumb, fresh, done = fresh != null)
            if (fresh == null) {
                val lido = withContext(Dispatchers.IO) { runCatching { RoboScreenReader.read(frame) }.getOrNull() }
                if (lido != null) RoboCaptureBridge.setLatestReading(lido)
                vision = Vision.Ready(thumb, lido, done = true)
            }
            frame.recycle()
        }
        if (live) startLive() else if (autoListen) startListen()
    }

    LaunchedEffect(listenTick) { if (listenTick > 0 && !liveActive) startListen() }
    LaunchedEffect(liveTick) { if (liveTick > 0) startLive() }

    val listState = rememberLazyListState()
    LaunchedEffect(items.size, mode) {
        val total = listState.layoutInfo.totalItemsCount
        if (total > 0) listState.animateScrollToItem(total - 1)
    }

    val listening = mode == PanelMode.Listening
    val appearAlpha by animateFloatAsState(
        targetValue = if (ready) 1f else 0f,
        animationSpec = tween(180),
        label = "appearAlpha",
    )
    val appearScale by animateFloatAsState(
        targetValue = if (ready) 1f else 0.84f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "appearScale",
    )

    val cardShape = remember(dockedRight) {
        if (dockedRight) {
            RoundedCornerShape(topStart = 22.dp, topEnd = 8.dp, bottomStart = 22.dp, bottomEnd = 22.dp)
        } else {
            RoundedCornerShape(topStart = 8.dp, topEnd = 22.dp, bottomStart = 22.dp, bottomEnd = 22.dp)
        }
    }
    val borderBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                Color(0x99A78BFA),
                Color(0x6638BDF8),
                Color(0x554ADE80),
                Color(0x88C084FC),
            ),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.20f * appearAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = ready,
            ) { onClose() }
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val targetMaxH = (maxHeight * if (expandedHeight) 0.78f else 0.46f)
                .coerceAtLeast(250.dp)
                .coerceAtMost(maxHeight)
            val anchorDp = remember(anchorYPx, maxHeight) {
                if (anchorYPx >= 0) with(density) { anchorYPx.toDp() } - 48.dp
                else maxHeight * 0.22f
            }
            val topOffset = anchorDp.coerceIn(0.dp, (maxHeight - targetMaxH).coerceAtLeast(0.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = topOffset),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!dockedRight) {
                    CompanionGlowingOrb(
                        mode = mode,
                        sharing = RoboCaptureBridge.sharing,
                        appear = appearAlpha,
                        onClick = onClose,
                    )
                }

                // Card de chat flutuante com visual de vidro escuro + borda iridescente
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            alpha = appearAlpha
                            scaleX = appearScale
                            scaleY = appearScale
                            transformOrigin = TransformOrigin(
                                pivotFractionX = if (dockedRight) 1f else 0f,
                                pivotFractionY = 0.08f,
                            )
                            translationX = (1f - appearAlpha) * (if (dockedRight) 22f else -22f)
                        }
                        .heightIn(max = targetMaxH)
                        .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                        .clip(cardShape)
                        .background(ORB_GLASS_BG)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x22A78BFA), Color.Transparent),
                                endY = 180f,
                            ),
                        )
                        .border(1.2.dp, borderBrush, cardShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {}
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (liveActive) {
                        val ultima = items.lastOrNull { it is MuvoItem } as? MuvoItem
                        val legenda = when (mode) {
                            PanelMode.Listening -> input.ifBlank { "Pode falar…" }
                            PanelMode.Thinking -> "Olhando sua tela…"
                            else -> ultima?.let { RoboSpeaker.textoParaFalar(it.text) }.orEmpty()
                                .ifBlank { "Diga \"encerrar\" para parar." }
                        }
                        LiveBody(
                            mode = mode,
                            caption = legenda,
                            vision = vision,
                            error = error,
                            onChat = { stopLive() },
                            onStop = { stopLive(); onClose() },
                        )
                    } else {
                    // Cabeçalho compacto
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusDot(
                            when (mode) {
                                PanelMode.Listening -> ORB_VIOLET
                                PanelMode.Thinking -> ORB_AMBER
                                PanelMode.Speaking -> ORB_CYAN
                                PanelMode.Idle -> ORB_EMERALD
                            },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (liveActive) "Muvo Live" else "Muvo",
                                style = SiteBodyStrong.copy(fontSize = 14.sp, lineHeight = 16.sp),
                                color = SITE_FOREGROUND,
                            )
                            Text(
                                when (mode) {
                                    PanelMode.Listening -> if (liveActive) "Ao vivo · ouvindo… fale agora" else "Ouvindo… fale agora"
                                    PanelMode.Thinking -> if (liveActive) "Ao vivo · pensando…" else "Pensando…"
                                    PanelMode.Speaking -> "Ao vivo · falando…"
                                    PanelMode.Idle -> if (liveActive) "Ao vivo · diga \"encerrar\" para parar" else "Assistente ao vivo"
                                },
                                style = SiteMicro.copy(fontSize = 11.sp),
                                color = SITE_MUTED,
                            )
                        }
                        HeaderIconButton(
                            description = if (expandedHeight) "Compactar" else "Expandir",
                            icon = if (expandedHeight) Lucide.ChevronUp else Lucide.ChevronDown,
                            onClick = { expandedHeight = !expandedHeight },
                        )
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0x1FFFFFFF))
                                .border(1.dp, ORB_SURFACE_BORDER, CircleShape)
                                .clickable(onClick = onClose)
                                .semantics { contentDescription = "Fechar" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_pip_close),
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }

                    // Faixa compacta de visão de tela
                    CompactVisionPill(vision, live = liveActive)

                    // Conversa
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                    ) {
                        if (items.isEmpty()) {
                            item {
                                Text(
                                    "Pergunte algo sobre esta tela ou toque em \"Atualizar saldo\".",
                                    style = SiteBody.copy(fontSize = 13.sp, lineHeight = 18.sp),
                                    color = SITE_MUTED,
                                )
                            }
                        }
                        itemsIndexed(items) { _, item ->
                            when (item) {
                                is UserItem -> UserGlassBubble(item.text)
                                is MuvoItem -> MuvoGlassBubble { Resposta(item.text) }
                                is SyncItem -> SyncCard(item, onApply = { applySync(item) })
                            }
                        }
                        if (mode == PanelMode.Thinking) {
                            item { MuvoGlassBubble { PontosDigitando() } }
                        }
                    }

                    error?.let {
                        Text(it, style = SiteMicro.copy(fontSize = 11.sp), color = Color(0xFFFF8A80))
                    }

                    // Atalhos compactos com borda violeta
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SUGESTOES.forEach { rotulo ->
                            GlassQuickChip(rotulo, enabled = mode != PanelMode.Thinking) { send(rotulo) }
                        }
                    }

                    // Barra de entrada em cápsula unificada
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(ORB_SURFACE)
                            .border(
                                1.dp,
                                if (listening) ORB_VIOLET else Color(0x38A78BFA),
                                RoundedCornerShape(22.dp),
                            )
                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (input.isEmpty()) {
                                Text(
                                    if (listening) "Ouvindo… fale agora" else "Pergunte ou fale…",
                                    style = SiteBody.copy(fontSize = 13.5.sp),
                                    color = SITE_MUTED,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = input,
                                onValueChange = { if (mode != PanelMode.Thinking) input = it.take(500) },
                                enabled = mode != PanelMode.Thinking,
                                maxLines = 3,
                                textStyle = TextStyle(color = SITE_FOREGROUND, fontSize = 13.5.sp, lineHeight = 18.sp),
                                cursorBrush = SolidColor(ORB_VIOLET),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Send,
                                ),
                                keyboardActions = KeyboardActions(onSend = { send(input) }),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        CompactRoundAction(
                            description = when {
                                liveActive -> "Parar Live"
                                listening -> "Parar de ouvir"
                                else -> "Modo Live: conversa contínua por voz"
                            },
                            filled = listening || liveActive,
                            accent = ORB_VIOLET_SOLID,
                            enabled = mode != PanelMode.Thinking && mode != PanelMode.Speaking,
                            icon = Lucide.Mic,
                            onClick = {
                                when {
                                    liveActive -> stopLive()
                                    listening -> stopVoice()
                                    else -> startLive()
                                }
                            },
                        )
                        CompactRoundAction(
                            description = "Enviar",
                            filled = input.isNotBlank() && mode != PanelMode.Thinking,
                            accent = ORB_VIOLET_SOLID,
                            enabled = input.isNotBlank() && mode != PanelMode.Thinking,
                            icon = Lucide.ArrowUp,
                            onClick = { send(input) },
                        )
                    }
                    }
                }

                if (dockedRight) {
                    CompanionGlowingOrb(
                        mode = mode,
                        sharing = RoboCaptureBridge.sharing,
                        appear = appearAlpha,
                        onClick = onClose,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Orbe vivo acoplado ao lado do chat (mesmo visual do RoboFloatingOrb)
// ---------------------------------------------------------------------------------------------

@Composable
private fun CompanionGlowingOrb(
    mode: PanelMode,
    sharing: Boolean,
    appear: Float,
    onClick: () -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "orbRing")
    val angle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (mode == PanelMode.Listening) 1_600 else 3_600,
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "angle",
    )
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (mode == PanelMode.Listening) 650 else 1_800,
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )
    val ringColors = remember(mode) {
        when (mode) {
            PanelMode.Listening -> listOf(ORB_VIOLET, Color(0xFFE879F9), ORB_CYAN, ORB_VIOLET)
            PanelMode.Thinking -> listOf(ORB_AMBER, ORB_VIOLET, ORB_CYAN, ORB_AMBER)
            PanelMode.Speaking -> listOf(ORB_CYAN, ORB_EMERALD, ORB_VIOLET, ORB_CYAN)
            PanelMode.Idle -> listOf(ORB_VIOLET, ORB_CYAN, ORB_EMERALD, Color(0xFFC084FC), ORB_VIOLET)
        }
    }

    Box(
        modifier = Modifier
            .size(56.dp)
            .graphicsLayer { alpha = appear }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .semantics { contentDescription = "Recolher chat do Muvo" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val coreR = 23.dp.toPx()
            val haloR = coreR + (4.dp.toPx() + 2.5.dp.toPx() * pulse)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ORB_VIOLET.copy(alpha = 0.36f + 0.20f * pulse),
                        ORB_CYAN.copy(alpha = 0.14f + 0.10f * pulse),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy),
                    radius = haloR,
                ),
                radius = haloR,
                center = Offset(cx, cy),
            )

            drawCircle(color = Color(0xFF0F0F14), radius = coreR, center = Offset(cx, cy))

            rotate(degrees = angle, pivot = Offset(cx, cy)) {
                drawCircle(
                    brush = Brush.sweepGradient(colors = ringColors, center = Offset(cx, cy)),
                    radius = coreR - 1.2.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.4.dp.toPx()),
                )
            }
        }

        Image(
            painter = painterResource(R.drawable.muvo_bot),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .border(0.8.dp, Color(0x2AFFFFFF), CircleShape),
        )

        if (sharing) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 5.dp, bottom = 5.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0F0F14)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(6.5.dp)
                        .clip(CircleShape)
                        .background(ORB_EMERALD),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Peças compactas do chat flutuante
// ---------------------------------------------------------------------------------------------

/** Cartão compacto do Modo Live: onda de voz viva, legenda curta e dois botões. */
@Composable
private fun LiveBody(
    mode: PanelMode,
    caption: String,
    vision: Vision,
    error: String?,
    onChat: () -> Unit,
    onStop: () -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "live")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (mode == PanelMode.Listening) 900 else 1_500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phase",
    )
    val blink by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "blink",
    )
    val amp by animateFloatAsState(
        targetValue = when (mode) {
            PanelMode.Listening -> 1f
            PanelMode.Speaking -> 0.8f
            PanelMode.Thinking -> 0.45f
            PanelMode.Idle -> 0.18f
        },
        animationSpec = tween(300),
        label = "amp",
    )
    val colors = when (mode) {
        PanelMode.Listening -> listOf(ORB_VIOLET, Color(0xFFE879F9))
        PanelMode.Thinking -> listOf(ORB_AMBER, ORB_VIOLET)
        PanelMode.Speaking -> listOf(ORB_CYAN, ORB_EMERALD)
        PanelMode.Idle -> listOf(ORB_VIOLET, ORB_CYAN)
    }
    val status = when (mode) {
        PanelMode.Listening -> "Ouvindo"
        PanelMode.Thinking -> "Pensando"
        PanelMode.Speaking -> "Falando"
        PanelMode.Idle -> "Pronto"
    }
    val seen = (vision as? Vision.Ready)?.let { v ->
        val r = v.reading
        when {
            !v.done -> "Lendo a tela"
            r == null || r.isBlank -> "Tela sem texto"
            r.bank != null -> "Vendo ${r.bank}"
            else -> "Vendo sua tela"
        }
    } ?: "Sem tela"

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val badge = RoundedCornerShape(999.dp)
            Row(
                modifier = Modifier
                    .clip(badge)
                    .background(Color(0x26F87171))
                    .border(1.dp, Color(0x66F87171), badge)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF87171).copy(alpha = blink)),
                )
                Text("AO VIVO", style = SiteMicro.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold), color = Color(0xFFFECACA))
            }
            Text(
                "$status · $seen",
                style = SiteMicro.copy(fontSize = 11.sp),
                color = SITE_MUTED,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
        ) {
            val bars = 17
            val gap = 4.dp.toPx()
            val barW = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2f)
            val midY = size.height / 2f
            for (i in 0 until bars) {
                val x = i * (barW + gap)
                val envelope = 1f - abs(i - (bars - 1) / 2f) / ((bars - 1) / 2f) * 0.72f
                val wave = abs(sin(phase * 1.0 + i * 0.62)).toFloat() * 0.65f +
                    abs(sin(phase * 2.0 + i * 1.3)).toFloat() * 0.35f
                val h = (size.height * (0.10f + 0.90f * wave * envelope * amp)).coerceAtLeast(barW)
                drawRoundRect(
                    brush = Brush.verticalGradient(colors, startY = midY - h / 2f, endY = midY + h / 2f),
                    topLeft = Offset(x, midY - h / 2f),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                )
            }
        }

        Text(
            caption,
            style = SiteBody.copy(fontSize = 13.5.sp, lineHeight = 19.sp),
            color = SITE_FOREGROUND,
            textAlign = TextAlign.Center,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 38.dp)
                .animateContentSize(),
        )

        error?.let {
            Text(it, style = SiteMicro.copy(fontSize = 11.sp), color = Color(0xFFFF8A80), textAlign = TextAlign.Center)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val pill = RoundedCornerShape(999.dp)
            Row(
                modifier = Modifier
                    .clip(pill)
                    .background(Color(0x1FFFFFFF))
                    .border(1.dp, ORB_SURFACE_BORDER, pill)
                    .clickable(onClick = onChat)
                    .padding(horizontal = 14.dp, vertical = 9.dp)
                    .semantics { contentDescription = "Voltar para o chat" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Lucide.MessageCircle, contentDescription = null, tint = SITE_FOREGROUND, modifier = Modifier.size(15.dp))
                Text("Chat", style = SiteBodyStrong.copy(fontSize = 12.5.sp), color = SITE_FOREGROUND)
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(pill)
                    .background(Color(0xFFDC2626))
                    .clickable(onClick = onStop)
                    .padding(horizontal = 14.dp, vertical = 9.dp)
                    .semantics { contentDescription = "Encerrar Live" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_pip_close),
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                )
                Text("  Encerrar", style = SiteBodyStrong.copy(fontSize = 12.5.sp), color = Color.White)
            }
        }
    }
}

@Composable
private fun CompactVisionPill(vision: Vision, live: Boolean = false) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ORB_SURFACE)
            .border(1.dp, ORB_SURFACE_BORDER, shape)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (vision) {
            is Vision.Off -> {
                StatusDot(ORB_AMBER)
                Text(
                    "Tela não compartilhada",
                    style = SiteMicro.copy(fontSize = 11.5.sp),
                    color = SITE_MUTED,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            is Vision.Ready -> {
                Image(
                    bitmap = vision.thumb,
                    contentDescription = "Miniatura da tela",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(18.dp)
                        .height(28.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .border(0.8.dp, Color(0x44A78BFA), RoundedCornerShape(4.dp)),
                )
                val r = vision.reading
                val base = when {
                    !vision.done -> "Lendo a tela no aparelho…"
                    r == null || r.isBlank -> "Tela protegida ou sem texto"
                    r.bank != null && r.values.isNotEmpty() -> "${r.bank} · ${r.conta.size + r.invest.size} valor(es)"
                    r.bank != null -> "Vendo ${r.bank}"
                    r.values.isNotEmpty() -> "${r.conta.size + r.invest.size} valor(es) na tela"
                    else -> "Vendo sua tela"
                }
                val title = if (live) "Ao vivo · $base" else base
                Text(
                    title,
                    style = SiteMicro.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                    color = SITE_FOREGROUND,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                StatusDot(if (vision.done) ORB_EMERALD else ORB_VIOLET)
            }
        }
    }
}

@Composable
private fun UserGlassBubble(text: String) {
    val shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 14.dp, bottomEnd = 4.dp)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Box(
            modifier = Modifier
                .clip(shape)
                .background(ORB_USER_BUBBLE)
                .border(1.dp, ORB_USER_BORDER, shape)
                .padding(horizontal = 11.dp, vertical = 8.dp),
        ) {
            Text(text, style = SiteBody.copy(fontSize = 13.sp, lineHeight = 18.sp), color = Color.White)
        }
    }
}

@Composable
private fun MuvoGlassBubble(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(topStart = 4.dp, topEnd = 14.dp, bottomStart = 14.dp, bottomEnd = 14.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ORB_SURFACE)
            .border(1.dp, ORB_SURFACE_BORDER, shape)
            .padding(horizontal = 11.dp, vertical = 9.dp),
    ) {
        content()
    }
}

@Composable
private fun GlassQuickChip(label: String, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(Color(0x1FA78BFA))
            .border(1.dp, Color(0x4DA78BFA), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = SiteMicro.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
            color = if (enabled) Color(0xFFE9D5FF) else SITE_MUTED,
            maxLines = 1,
        )
    }
}

@Composable
private fun HeaderIconButton(description: String, icon: ImageVector, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color(0x1AFFFFFF))
            .border(1.dp, ORB_SURFACE_BORDER, CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = SITE_FOREGROUND, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun CompactRoundAction(
    description: String,
    filled: Boolean,
    accent: Color,
    enabled: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (filled) accent else Color(0x1FFFFFFF))
            .border(1.dp, if (filled) Color(0x88DDD6FE) else ORB_SURFACE_BORDER, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (filled) Color.White else if (enabled) SITE_FOREGROUND else SITE_MUTED,
            modifier = Modifier.size(17.dp),
        )
    }
}

@Composable
private fun StatusDot(color: Color) {
    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
}

@Composable
private fun SyncCard(item: SyncItem, onApply: () -> Unit) {
    val forma = RoundedCornerShape(14.dp)
    val travado = item.result != null || item.applying
    val marcados = item.rows.count { it.enabled && it.target != null }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(ORB_SURFACE)
            .border(1.dp, Color(0x4DA78BFA), forma)
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            "Valores lidos${item.bank?.let { " · $it" }.orEmpty()}",
            style = SiteBodyStrong.copy(fontSize = 13.sp),
            color = SITE_FOREGROUND,
        )
        item.rows.forEach { row -> SyncRowView(row, item.targets, travado) }
        val resultado = item.result
        if (resultado != null) {
            Resposta(resultado)
        } else {
            val ativo = marcados > 0 && !item.applying
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (ativo) ORB_VIOLET_SOLID else Color(0x18FFFFFF))
                    .border(1.dp, if (ativo) ORB_VIOLET else ORB_SURFACE_BORDER, RoundedCornerShape(12.dp))
                    .clickable(enabled = ativo, onClick = onApply),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    when {
                        item.applying -> "Gravando…"
                        marcados == 0 -> "Marque um valor e escolha a conta"
                        marcados == 1 -> "Aplicar 1 valor no Muvo"
                        else -> "Aplicar $marcados valores no Muvo"
                    },
                    style = SiteBodyStrong.copy(fontSize = 13.sp),
                    color = if (ativo) Color.White else SITE_MUTED,
                )
            }
        }
    }
}

@Composable
private fun SyncRowView(row: SyncRow, targets: List<SyncTarget>, locked: Boolean) {
    val alvo = row.target
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .clickable(enabled = !locked && alvo != null) { row.enabled = !row.enabled }
                .semantics { contentDescription = if (row.enabled) "Aplicar este valor" else "Não aplicar este valor" },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (row.enabled && alvo != null) ORB_VIOLET_SOLID else Color.Transparent)
                    .border(1.5.dp, if (row.enabled && alvo != null) ORB_VIOLET else SITE_MUTED, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (row.enabled && alvo != null) {
                    Icon(Lucide.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                }
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val tipo = if (row.value.kind == ValueKind.CONTA) "No banco" else "Investido"
            Text(
                listOf(tipo, row.value.label.takeIf { it.isNotBlank() }).filterNotNull().joinToString(" · "),
                style = SiteMicro.copy(fontSize = 11.sp),
                color = SITE_MUTED,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(moeda(row.value.amount), style = SiteBodyStrong.copy(fontSize = 13.5.sp), color = SITE_FOREGROUND)
            val delta = if (alvo != null) row.value.amount - alvo.current else 0.0
            Text(
                if (alvo == null) "Toque para escolher a conta"
                else "→ ${alvo.name} · hoje ${moeda(alvo.current)} (${if (delta >= 0) "+" else "−"}${moeda(abs(delta))})",
                style = SiteMicro.copy(fontSize = 11.sp),
                color = if (alvo == null) ORB_AMBER else SITE_FOREGROUND.copy(alpha = 0.8f),
                modifier = Modifier
                    .clickable(enabled = !locked && targets.isNotEmpty()) {
                        val i = targets.indexOf(row.target)
                        row.target = targets[(i + 1) % targets.size]
                        row.enabled = true
                    }
                    .padding(vertical = 2.dp),
            )
        }
    }
}
