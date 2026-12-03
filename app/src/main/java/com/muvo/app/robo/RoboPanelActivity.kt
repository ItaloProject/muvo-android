package com.muvo.app.robo

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.os.SystemClock
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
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
import androidx.compose.foundation.verticalScroll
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
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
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
                onShareFile = { exp -> compartilhar(exp) },
                onClose = { closeAndRestorePip() },
            )
        }
    }

    private val shareDialog = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        keepOpen = false
    }

    private fun compartilhar(exp: ConhecimentoExportado) {
        val envio = Intent(Intent.ACTION_SEND)
            .setType("application/json")
            .putExtra(Intent.EXTRA_STREAM, exp.uri)
            .putExtra(Intent.EXTRA_SUBJECT, "Conhecimento do Muvo")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        envio.clipData = ClipData.newRawUri("conhecimento", exp.uri)
        keepOpen = true
        try {
            shareDialog.launch(Intent.createChooser(envio, "Enviar conhecimento do Muvo"))
        } catch (_: ActivityNotFoundException) {
            keepOpen = false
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
private class FileItem(val export: ConhecimentoExportado) : PanelItem

/** Respostas que chegam depois de o painel ser minimizado continuam sendo processadas e faladas. */
private val processScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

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

private val QUER_ATUALIZAR = Regex("""(atualiz|sincroniz|import|puxar|puxe|registr|lanc|gravar|salvar)\w*.*(rendiment|saldo|invest|banco|valor|conta|tudo)|\brendimentos?\b|quanto rendeu|^(atualizar|sincronizar)$""")
private val QUER_VER = Regex("""(o que|oque|que|quais|qual).*(ve|vendo|ver|enxerg|aparece|valor|saldo|banco|tela)|veja a tela|ver a tela|ler a tela|le a tela|leia a tela|o que tem na tela|ta vendo|esta vendo|quais valores|ver tela|ler valores|que banco""")
private val QUER_CONFIRMAR = Regex("""^(sim|confirm\w*|aplic\w*|pode (atualizar|aplicar|gravar)|grav\w*|atualiz\w+ (tudo|isso|agora)|pode|manda ver|isso)$""")
private val QUER_ENCERRAR_LIVE = Regex("""(encerrar|encerra|parar|para de falar|tchau|ate logo|ate mais|desligar|finalizar|sair).*(live|conversa|vo(z)?|robo|muvo)?$|^(encerrar|parar|tchau|ate logo|ate mais|desligar|sair)$""")
private val QUER_CALAR = Regex("""^(muvo |robo )?((pode )?(parar|pare|para|calar|cala|calma)( de (falar|ler))?( a (voz|fala))?|chega|ja chega|ok chega|silencio|fica quiet[oa]|fique quiet[oa]|(cala|calar|fecha|fechar) a boca)( por favor)?$""")
private val QUER_DEPURADOR = Regex("""depurador|depurar|\bdebug\b|o que (voce )?(nao )?(soube|sabe|respondeu|entendeu)|perguntas? sem resposta|nao respondeu|nao soube responder""")
private val QUER_EXPORTAR = Regex("""(exportar|exporta|baixar|baixa|enviar|envia|manda|mande|gerar|gera|quero|me de).*(conhecimento|arquivo|licoes|aprendizado)""")
private val FALA_DA_TELA = Regex("""\b(tela|valor|valores|enxerg|vendo|aparec|mostra|banco|nubank|inter|itau|bradesco|santander|picpay|caixa|mercado pago)\b""")

private val SUGESTOES = listOf("Ver tela", "Atualizar saldo", "Minha carteira", "Depurador")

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
    onShareFile: (ConhecimentoExportado) -> Unit,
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
    val speaker = remember { RoboVoice.get(context) }
    val alive = remember { AtomicBoolean(true) }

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
        if (liveActive && alive.get()) RoboCaptureBridge.setLive(true, state)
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

    /** Fala a resposta em voz alta (modo Live) e reabre a escuta ao terminar. */
    fun speakAndRelisten(text: String) {
        if (!liveActive) return
        mode = PanelMode.Speaking
        setLiveBridgeState("speaking")
        speaker.speak(text) {
            if (!alive.get()) return@speak
            mode = PanelMode.Idle
            if (liveActive) relistenFn()
        }
    }

    fun replyAndMaybeSpeak(text: String) {
        reply(text)
        if (liveActive) speakAndRelisten(text)
    }

    fun describe(): String {
        val v = vision
        if (v !is Vision.Ready) {
            return "Não estou vendo sua tela agora. Toque em \"Ativar tela\" para compartilhar a tela e me chame de novo."
        }
        val r = v.reading ?: return "Ainda estou lendo a tela. Tente de novo em um segundo."
        if (r.isBlank) {
            return "Recebi a imagem da tela, mas não achei texto nela. Alguns apps de banco bloqueiam captura de tela por segurança."
        }
        return buildString {
            append(if (r.bank != null) "Estou vendo o app **${r.bank}**." else "Estou vendo a sua tela.")
            if (r.values.isEmpty()) {
                append("\n\nLi ${r.lines.size} texto(s), mas nenhum valor em R$. Abra a tela de saldo ou investimentos e me chame de novo.")
                r.lines.take(4).forEach { append("\n- ${it.take(60)}") }
            } else {
                append("\n")
                r.conta.forEach { append("\n- No banco · ${it.label.ifBlank { "saldo" }}: **${moeda(it.amount)}**") }
                r.invest.forEach { append("\n- Investido · ${it.label.ifBlank { "valor" }}: **${moeda(it.amount)}**") }
                val outros = r.values.filter { it.kind == ValueKind.OUTRO }
                outros.take(4).forEach {
                    append("\n- Na tela · ${it.label.ifBlank { "valor" }}: **${moeda(it.amount)}**")
                }
                if (outros.size > 4) append("\n- Mais ${outros.size - 4} outro(s) valor(es) na tela.")
                append("\n\nDiga **atualizar saldo** para eu levar esses valores para o Muvo.")
            }
        }
    }

    fun runUpdate() {
        val v = vision
        if (v !is Vision.Ready) {
            replyAndMaybeSpeak("Não estou vendo sua tela. Toque em Ativar tela para compartilhar a tela e me chame de novo.")
            return
        }
        val r = v.reading
        if (r == null) {
            replyAndMaybeSpeak("Ainda estou lendo a tela. Tente de novo em um segundo.")
            return
        }
        val achados = r.syncable.take(8)
        if (achados.isEmpty()) {
            replyAndMaybeSpeak(
                if (r.isBlank) "Não consegui ler texto nesta tela. Alguns apps bloqueiam captura por segurança."
                else "Vejo ${r.bank?.let { "o app **$it**" } ?: "a tela"}, mas não achei valores de saldo nem investimentos em R$. Abra a tela de saldo ou investimentos e me chame.",
            )
            return
        }
        mode = PanelMode.Thinking
        setLiveBridgeState("thinking")
        scope.launch {
            val alvos = withContext(Dispatchers.IO) { runCatching { MuvoApi(context).loadSyncTargets() } }
            alvos.onSuccess { targets ->
                val rows = achados.map { SyncRow(it, escolherDestino(it, r.bank, targets)) }
                val prompt = "Li ${achados.size} valor(es)${r.bank?.let { " no **$it**" } ?: ""}. Confira abaixo e toque em **Aplicar** ou diga **confirmar**."
                addMuvo(prompt)
                items += SyncItem(r.bank, targets, rows)
                expandedHeight = true
                mode = PanelMode.Idle
                if (liveActive) speakAndRelisten(prompt)
            }.onFailure { err ->
                replyAndMaybeSpeak(err.message?.takeIf { it.isNotBlank() } ?: "Li a tela, mas não consegui abrir suas contas no Muvo agora.")
            }
        }
    }

    fun applySync(item: SyncItem) {
        if (item.applying || item.result != null) return
        val jobs = item.rows.filter { it.enabled && it.target != null }.map { it.target!! to it.value.amount }
        if (jobs.isEmpty()) {
            replyAndMaybeSpeak("Marque pelo menos um valor e escolha a conta onde ele entra.")
            return
        }
        item.applying = true
        mode = PanelMode.Thinking
        setLiveBridgeState("thinking")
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
            val resumo = linhas.joinToString(" ")
            RoboPrefs.setLastInsight(context, resumo)
            if (liveActive) speakAndRelisten("Pronto. $resumo")
        }
    }

    /** Trata respostas do cérebro próprio do Muvo sem mencionar "sem IA" no modo Live. */
    fun formatServerReply(bruto: String, perguntaNorm: String): String {
        val fallback = RoboScreenReader.norm(bruto).contains("sem inteligencia artificial")
        if (!fallback) return bruto
        if (FALA_DA_TELA.containsMatchIn(perguntaNorm)) return describe()
        return "Ainda não sei responder isso. Anotei a pergunta no depurador. Para me ensinar, diga: Aprenda, quando eu perguntar isso, responda tal coisa."
    }

    fun pendingFileItem(exp: ConhecimentoExportado) {
        items += FileItem(exp)
        expandedHeight = true
    }

    /** Gera o arquivo de conhecimento e o oferece no chat para baixar ou compartilhar. */
    fun anexarArquivo() {
        scope.launch {
            val exp = withContext(Dispatchers.IO) { RoboKnowledge.exportar(context) }
            if (exp != null) pendingFileItem(exp) else error = "Não consegui gerar o arquivo agora."
        }
    }

    fun calar() {
        speaker.stop()
        mode = PanelMode.Idle
        addMuvo("Ok, parei de falar.")
        if (liveActive) {
            setLiveBridgeState("idle")
            scope.launch {
                delay(350)
                if (liveActive && alive.get() && mode == PanelMode.Idle) relistenFn()
            }
        }
    }

    fun ensinar(pergunta: String, resposta: String, origem: String) {
        mode = PanelMode.Thinking
        setLiveBridgeState("thinking")
        scope.launch {
            val total = withContext(Dispatchers.IO) {
                RoboKnowledge.aprender(context, pergunta, resposta, origem)
                RoboKnowledge.totalLicoes(context)
            }
            val exp = withContext(Dispatchers.IO) { RoboKnowledge.exportar(context) }
            val texto = if (pergunta.isBlank()) {
                "Anotei como contexto: **${resposta.take(160)}**. Já tenho $total lição(ões). Gerei o arquivo abaixo para você baixar e enviar ao desenvolvedor."
            } else {
                "Aprendi! Quando perguntarem **${pergunta.take(120)}**, vou responder: ${resposta.take(200)}. Já tenho $total lição(ões). Gerei o arquivo abaixo para você baixar e enviar ao desenvolvedor, que me atualiza com esse conhecimento."
            }
            addMuvo(texto)
            if (exp != null) pendingFileItem(exp)
            mode = PanelMode.Idle
            if (liveActive) {
                speakAndRelisten(
                    if (pergunta.isBlank()) "Anotei como contexto. Gerei o arquivo para você baixar."
                    else "Aprendi. Quando perguntarem ${pergunta.take(100)}, vou responder: ${resposta.take(160)}. Gerei o arquivo para você baixar.",
                )
            }
        }
    }

    /** Comandos próprios do ROBO (parar de falar, Aprenda, depurador, arquivo). Devolve true quando tratou. */
    fun tratarComando(text: String, n: String): Boolean {
        when {
            QUER_CALAR.containsMatchIn(n) -> calar()
            RoboKnowledge.interpretarAprenda(text) != null -> {
                when (val cmd = RoboKnowledge.interpretarAprenda(text)) {
                    is Aprenda.Par -> ensinar(cmd.pergunta, cmd.resposta, "aprenda")
                    is Aprenda.SoResposta -> {
                        val pend = RoboKnowledge.ultimaPendente(context)
                        val par = if (pend != null) Aprenda.Par(pend.pergunta, cmd.resposta) else RoboKnowledge.definicaoComoPar(cmd.resposta)
                        if (par != null) ensinar(par.pergunta, par.resposta, "aprenda") else ensinar("", cmd.resposta, "contexto")
                    }
                    else -> {
                        val pend = RoboKnowledge.ultimaPendente(context)
                        replyAndMaybeSpeak(
                            "Para me ensinar, diga: **Aprenda, quando eu perguntar ... responda ...**" +
                                (pend?.let { "\n\nÚltima pergunta sem resposta: **${it.pergunta.take(120)}**. Diga só **Aprenda** e a resposta dela." } ?: ""),
                        )
                    }
                }
            }
            QUER_EXPORTAR.containsMatchIn(n) -> {
                replyAndMaybeSpeak("Gerei o arquivo de conhecimento. Baixe ou compartilhe abaixo.")
                anexarArquivo()
            }
            QUER_DEPURADOR.containsMatchIn(n) -> {
                replyAndMaybeSpeak(RoboKnowledge.resumoDepurador(context))
                anexarArquivo()
            }
            else -> return false
        }
        return true
    }

    fun askBot(perguntaNorm: String) {
        val pergunta = (items.lastOrNull { it is UserItem } as? UserItem)?.text.orEmpty()
        val licao = RoboKnowledge.buscar(context, pergunta)
        if (licao != null) {
            replyAndMaybeSpeak(licao.resposta)
            return
        }
        mode = PanelMode.Thinking
        setLiveBridgeState("thinking")
        val history = items.mapNotNull {
            when (it) {
                is UserItem -> BotMessage("user", it.text)
                is MuvoItem -> BotMessage("assistant", it.text)
                else -> null
            }
        }
        val modo = if (liveActive) "live" else "chat"
        processScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { MuvoApi(context.applicationContext).botChat(history, "robo").reply } }
            result.onSuccess { bruto ->
                val semResposta = RoboScreenReader.norm(bruto).contains("sem inteligencia artificial")
                val resposta = formatServerReply(bruto, perguntaNorm)
                if (semResposta && !FALA_DA_TELA.containsMatchIn(perguntaNorm)) {
                    val leitura = (vision as? Vision.Ready)?.reading
                    withContext(Dispatchers.IO) {
                        RoboKnowledge.registrarSemResposta(context, pergunta, bruto, "sem_resposta", modo, leitura)
                    }
                }
                if (!semResposta) RoboPrefs.setLastInsight(context, resposta)
                replyAndMaybeSpeak(resposta)
            }.onFailure { err ->
                val msg = err.message?.takeIf { it.isNotBlank() } ?: "Não consegui responder agora. Tente de novo."
                withContext(Dispatchers.IO) {
                    RoboKnowledge.registrarSemResposta(context, pergunta, msg, "erro", modo, null)
                }
                error = msg
                mode = PanelMode.Idle
                if (liveActive) setLiveBridgeState("idle")
            }
        }
    }

    /**
     * Turno do modo Live: usa leitura local da tela + cérebro próprio do Muvo,
     * responde falando e reabre a escuta automaticamente.
     */
    fun sendLive(raw: String) {
        val text = raw.trim()
        if (text.isBlank() || mode == PanelMode.Thinking) return
        stopVoice()
        speaker.stop()
        input = ""
        error = null
        addUser(text)
        val n = RoboScreenReader.norm(text)

        if (tratarComando(text, n)) return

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
            QUER_VER.containsMatchIn(n) -> replyAndMaybeSpeak(describe())
            else -> askBot(n)
        }
    }

    fun send(raw: String) {
        val text = raw.trim()
        if (text.isBlank() || mode == PanelMode.Thinking) return
        stopVoice()
        speaker.stop()
        input = ""
        error = null
        addUser(text)
        val n = RoboScreenReader.norm(text)
        if (tratarComando(text, n)) return
        val pendente = items.lastOrNull { it is SyncItem && it.result == null } as? SyncItem
        when {
            pendente != null && QUER_CONFIRMAR.containsMatchIn(n) -> applySync(pendente)
            QUER_ATUALIZAR.containsMatchIn(n) -> runUpdate()
            QUER_VER.containsMatchIn(n) -> reply(describe())
            else -> askBot(n)
        }
    }

    fun startListen() {
        if (mode == PanelMode.Thinking || mode == PanelMode.Listening) return
        if (mode == PanelMode.Speaking) {
            speaker.stop()
            mode = PanelMode.Idle
        }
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
                    val silencio = code == SpeechRecognizer.ERROR_NO_MATCH ||
                        code == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                    if (silencio && liveErrors < 1) {
                        liveErrors += 1
                        scope.launch {
                            delay(650)
                            if (liveActive && mode == PanelMode.Idle) startListen()
                        }
                    } else {
                        // Fica pronto dentro do Live sem fechar: basta tocar no microfone para continuar.
                        liveErrors = 0
                        setLiveBridgeState("idle")
                        error = if (silencio) null else msg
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
            alive.set(false)
            voice?.stop()
            voice = null
            if (liveActive) RoboCaptureBridge.setLive(false)
        }
    }

    // Painel reaberto enquanto o Muvo ainda fala: mostra o estado e permite parar a voz.
    LaunchedEffect(Unit) {
        if (speaker.isSpeaking()) {
            mode = PanelMode.Speaking
            speaker.rebind {
                if (alive.get()) mode = PanelMode.Idle
            }
        }
    }
    BackHandler { onClose() }

    // Captura o quadro limpo IMEDIATAMENTE antes do painel ficar visível e SEMPRE lê o OCR atual.
    LaunchedEffect(Unit) {
        var frame = if (RoboCaptureBridge.sharing) withContext(Dispatchers.IO) { RoboCaptureBridge.frame() } else null
        if (frame == null && RoboCaptureBridge.sharing) {
            delay(180)
            frame = withContext(Dispatchers.IO) { RoboCaptureBridge.frame() }
        }
        RoboCaptureBridge.onPanelOpened()
        ready = true
        if (frame != null) {
            val thumb = Bitmap.createScaledBitmap(
                frame,
                (frame.width / 4).coerceAtLeast(1),
                (frame.height / 4).coerceAtLeast(1),
                true,
            ).asImageBitmap()
            val preview = RoboCaptureBridge.latestReading
                ?.takeIf { SystemClock.elapsedRealtime() - RoboCaptureBridge.latestReadingAtElapsed < 3_000 }
            vision = Vision.Ready(thumb, preview, done = false)
            val lido = withContext(Dispatchers.IO) { runCatching { RoboScreenReader.read(frame) }.getOrNull() }
            frame.recycle()
            if (lido != null) RoboCaptureBridge.setLatestReading(lido)
            vision = Vision.Ready(thumb, lido ?: preview, done = true)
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
            val pendingSync = items.lastOrNull { it is SyncItem && it.result == null } as? SyncItem
            val targetMaxH = (maxHeight * when {
                liveActive && pendingSync != null -> 0.72f
                liveActive -> 0.48f
                expandedHeight -> 0.78f
                else -> 0.46f
            })
                .coerceAtLeast(220.dp)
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
                        val ultimaFala = items.lastOrNull { it is UserItem } as? UserItem
                        val ultimaResposta = items.lastOrNull { it is MuvoItem } as? MuvoItem
                        val heard = when {
                            mode == PanelMode.Listening && input.isNotBlank() -> input
                            else -> ultimaFala?.text
                        }
                        val caption = when (mode) {
                            PanelMode.Listening -> if (input.isNotBlank()) "Ouvindo…" else "Pode falar… pergunte sobre a tela ou sua carteira"
                            PanelMode.Thinking -> "Consultando o Muvo…"
                            PanelMode.Speaking -> ultimaResposta?.let { RoboSpeaker.textoParaFalar(it.text) }.orEmpty()
                                .ifBlank { "Respondendo…" }
                            PanelMode.Idle -> ultimaResposta?.let { RoboSpeaker.textoParaFalar(it.text) }.orEmpty()
                                .ifBlank { "Toque no microfone para falar" }
                        }
                        LiveBody(
                            mode = mode,
                            heard = heard,
                            caption = caption,
                            vision = vision,
                            pendingSync = pendingSync,
                            error = error,
                            onApplySync = { item -> applySync(item) },
                            onTapValue = { runUpdate() },
                            onEnableShare = {
                                stopLive()
                                onClose()
                                RoboOverlayService.startModernFlow(context)
                            },
                            onMic = {
                                when (mode) {
                                    PanelMode.Listening -> {
                                        stopVoice()
                                        setLiveBridgeState("idle")
                                    }
                                    PanelMode.Speaking -> startListen()
                                    PanelMode.Idle -> startListen()
                                    PanelMode.Thinking -> Unit
                                }
                            },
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
                                    PanelMode.Speaking -> if (liveActive) "Ao vivo · falando…" else "Falando… toque em Parar voz"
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
                                .clickable {
                                    speaker.stop()
                                    onClose()
                                }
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
                    CompactVisionPill(
                        vision = vision,
                        live = liveActive,
                        onEnableShare = {
                            onClose()
                            RoboOverlayService.startModernFlow(context)
                        },
                    )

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
                                is FileItem -> FileCard(item.export, onShare = { onShareFile(item.export) })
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
                        if (mode == PanelMode.Speaking) {
                            GlassQuickChip("Parar voz", enabled = true) {
                                speaker.stop()
                                mode = PanelMode.Idle
                            }
                        }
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

/** Cartão compacto do Modo Live: visão real da tela + onda de voz viva + controles diretos. */
@Composable
private fun LiveBody(
    mode: PanelMode,
    heard: String?,
    caption: String,
    vision: Vision,
    pendingSync: SyncItem?,
    error: String?,
    onApplySync: (SyncItem) -> Unit,
    onTapValue: () -> Unit,
    onEnableShare: () -> Unit,
    onMic: () -> Unit,
    onChat: () -> Unit,
    onStop: () -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "live")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (mode == PanelMode.Listening) 850 else 1_450, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phase",
    )
    val blink by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(750, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "blink",
    )
    val amp by animateFloatAsState(
        targetValue = when (mode) {
            PanelMode.Listening -> 1f
            PanelMode.Speaking -> 0.85f
            PanelMode.Thinking -> 0.45f
            PanelMode.Idle -> 0.14f
        },
        animationSpec = tween(260),
        label = "amp",
    )
    val colors = when (mode) {
        PanelMode.Listening -> listOf(ORB_VIOLET, Color(0xFFE879F9))
        PanelMode.Thinking -> listOf(ORB_AMBER, ORB_VIOLET)
        PanelMode.Speaking -> listOf(ORB_CYAN, ORB_EMERALD)
        PanelMode.Idle -> listOf(ORB_EMERALD, ORB_CYAN)
    }
    val statusLabel = when (mode) {
        PanelMode.Listening -> "Ouvindo"
        PanelMode.Thinking -> "Pensando"
        PanelMode.Speaking -> "Falando"
        PanelMode.Idle -> "Pronto"
    }
    val statusColor = when (mode) {
        PanelMode.Listening -> ORB_VIOLET
        PanelMode.Thinking -> ORB_AMBER
        PanelMode.Speaking -> ORB_CYAN
        PanelMode.Idle -> ORB_EMERALD
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Topo compacto: selo AO VIVO + status + visão da tela com miniatura
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val badge = RoundedCornerShape(999.dp)
            Row(
                modifier = Modifier
                    .clip(badge)
                    .background(Color(0x28F87171))
                    .border(1.dp, Color(0x66F87171), badge)
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF87171).copy(alpha = blink)),
                )
                Text(
                    "LIVE",
                    style = SiteMicro.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                    color = Color(0xFFFECACA),
                )
            }
            Text(
                statusLabel,
                style = SiteMicro.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                color = statusColor,
                maxLines = 1,
            )
            Text("·", style = SiteMicro.copy(fontSize = 11.sp), color = SITE_MUTED)
            when (vision) {
                is Vision.Off -> {
                    Text(
                        "Ativar tela",
                        style = SiteMicro.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                        color = ORB_AMBER,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x1FFB923C))
                            .clickable(onClick = onEnableShare)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
                is Vision.Ready -> {
                    Image(
                        bitmap = vision.thumb,
                        contentDescription = "Miniatura da tela",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(14.dp)
                            .height(20.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .border(0.7.dp, Color(0x66A78BFA), RoundedCornerShape(3.dp)),
                    )
                    val r = vision.reading
                    val seen = when {
                        !vision.done -> "Lendo tela…"
                        r == null || r.isBlank -> "Tela protegida"
                        r.bank != null && r.values.isNotEmpty() -> "${r.bank} · ${r.values.size} valor(es)"
                        r.bank != null -> r.bank
                        r.values.isNotEmpty() -> "${r.values.size} valor(es)"
                        else -> "Vendo tela"
                    }
                    Text(
                        seen,
                        style = SiteMicro.copy(fontSize = 11.sp),
                        color = SITE_FOREGROUND.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Chips dos valores detectados na tela (confirmação visual imediata + toque para atualizar)
        val detectedValues = (vision as? Vision.Ready)?.reading?.values.orEmpty()
        if (detectedValues.isNotEmpty() && pendingSync == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                detectedValues.take(5).forEach { v ->
                    val chipShape = RoundedCornerShape(999.dp)
                    val label = v.label.takeIf { it.isNotBlank() }?.take(14)
                    val text = if (label != null) "$label · ${moeda(v.amount)}" else moeda(v.amount)
                    Row(
                        modifier = Modifier
                            .clip(chipShape)
                            .background(Color(0x1E4ADE80))
                            .border(1.dp, Color(0x4D4ADE80), chipShape)
                            .clickable(onClick = onTapValue)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        StatusDot(ORB_EMERALD)
                        Text(
                            text,
                            style = SiteMicro.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Medium),
                            color = Color(0xFFDCFCE7),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Onda de voz compacta com brilho reativo ao estado
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(colors.first().copy(alpha = 0.16f), Color(0x10FFFFFF), Color.Transparent),
                    ),
                )
                .padding(vertical = 8.dp, horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
            ) {
                val bars = 19
                val gap = 4.dp.toPx()
                val barW = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2.2f)
                val midY = size.height / 2f
                for (i in 0 until bars) {
                    val x = i * (barW + gap)
                    val envelope = 1f - abs(i - (bars - 1) / 2f) / ((bars - 1) / 2f) * 0.70f
                    val wave = abs(sin(phase * 1.0 + i * 0.58)).toFloat() * 0.65f +
                        abs(sin(phase * 2.1 + i * 1.25)).toFloat() * 0.35f
                    val h = (size.height * (0.12f + 0.88f * wave * envelope * amp)).coerceAtLeast(barW)
                    drawRoundRect(
                        brush = Brush.verticalGradient(colors, startY = midY - h / 2f, endY = midY + h / 2f),
                        topLeft = Offset(x, midY - h / 2f),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                    )
                }
            }
        }

        if (!heard.isNullOrBlank()) {
            Text(
                "“$heard”",
                style = SiteMicro.copy(fontSize = 11.5.sp),
                color = Color(0xFFD8B4FE),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Text(
            caption,
            style = SiteBody.copy(fontSize = 13.sp, lineHeight = 18.sp),
            color = SITE_FOREGROUND,
            textAlign = TextAlign.Center,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
        )

        if (pendingSync != null) {
            SyncCard(pendingSync, onApply = { onApplySync(pendingSync) })
        }

        error?.let {
            Text(it, style = SiteMicro.copy(fontSize = 11.sp), color = Color(0xFFFF8A80), textAlign = TextAlign.Center)
        }

        // Barra inferior compacta: Microfone (falar/interromper), Chat e Encerrar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val pill = RoundedCornerShape(999.dp)
            val micActive = mode == PanelMode.Listening
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (micActive) ORB_VIOLET_SOLID else Color(0x2B8B5CF6))
                    .border(1.2.dp, if (micActive) Color(0xFFE9D5FF) else ORB_VIOLET, CircleShape)
                    .clickable(enabled = mode != PanelMode.Thinking, onClick = onMic)
                    .semantics {
                        contentDescription = when (mode) {
                            PanelMode.Listening -> "Pausar microfone"
                            PanelMode.Speaking -> "Interromper e falar"
                            else -> "Falar agora"
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Lucide.Mic, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Row(
                modifier = Modifier
                    .clip(pill)
                    .background(Color(0x1FFFFFFF))
                    .border(1.dp, ORB_SURFACE_BORDER, pill)
                    .clickable(onClick = onChat)
                    .padding(horizontal = 13.dp, vertical = 9.dp)
                    .semantics { contentDescription = "Voltar para o chat" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(Lucide.MessageCircle, contentDescription = null, tint = SITE_FOREGROUND, modifier = Modifier.size(14.dp))
                Text("Chat", style = SiteBodyStrong.copy(fontSize = 12.sp), color = SITE_FOREGROUND)
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(pill)
                    .background(Color(0xFFDC2626))
                    .clickable(onClick = onStop)
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                    .semantics { contentDescription = "Encerrar Live" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_pip_close),
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                )
                Text("  Encerrar", style = SiteBodyStrong.copy(fontSize = 12.sp), color = Color.White)
            }
        }
    }
}

@Composable
private fun CompactVisionPill(
    vision: Vision,
    live: Boolean = false,
    onEnableShare: () -> Unit = {},
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ORB_SURFACE)
            .border(1.dp, ORB_SURFACE_BORDER, shape)
            .clickable(enabled = vision is Vision.Off, onClick = onEnableShare)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (vision) {
            is Vision.Off -> {
                StatusDot(ORB_AMBER)
                Text(
                    "Tela não compartilhada · toque para ativar",
                    style = SiteMicro.copy(fontSize = 11.5.sp),
                    color = ORB_AMBER,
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
                    r.bank != null && r.values.isNotEmpty() -> "${r.bank} · ${r.values.size} valor(es)"
                    r.bank != null -> "Vendo ${r.bank}"
                    r.values.isNotEmpty() -> "${r.values.size} valor(es) na tela"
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

/** Arquivo de conhecimento gerado pelo Muvo: já salvo em Downloads/Muvo e pronto para compartilhar. */
@Composable
private fun FileCard(export: ConhecimentoExportado, onShare: () -> Unit) {
    val forma = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(ORB_SURFACE)
            .border(1.dp, Color(0x4D4ADE80), forma)
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(export.nome, style = SiteBodyStrong.copy(fontSize = 13.sp), color = SITE_FOREGROUND, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            "${export.licoes} lição(ões) · ${export.semResposta} pergunta(s) no depurador" +
                if (export.salvoEmDownloads) "\nSalvo em Downloads/Muvo" else "",
            style = SiteMicro.copy(fontSize = 11.sp),
            color = SITE_MUTED,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ORB_VIOLET_SOLID)
                .clickable(onClick = onShare),
            contentAlignment = Alignment.Center,
        ) {
            Text("Compartilhar arquivo", style = SiteBodyStrong.copy(fontSize = 13.sp), color = Color.White)
        }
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
            val tipo = when (row.value.kind) {
                ValueKind.CONTA -> "No banco"
                ValueKind.INVEST -> "Investido"
                ValueKind.OUTRO -> "Na tela"
            }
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
