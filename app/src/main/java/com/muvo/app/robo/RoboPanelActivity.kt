package com.muvo.app.robo

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.speech.RecognizerIntent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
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
import com.muvo.app.ui.ChipBot
import com.muvo.app.ui.MensagemUsuario
import com.muvo.app.ui.PontosDigitando
import com.muvo.app.ui.Resposta
import com.muvo.app.ui.SITE_BACKGROUND
import com.muvo.app.ui.SITE_CARD_BG
import com.muvo.app.ui.SITE_CARD_BORDER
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
import kotlin.math.abs

/**
 * Painel do ROBO: conversa por texto ou voz, mostra o que o Muvo enxerga na tela compartilhada
 * e atualiza saldo em conta e investimentos a partir do que está no app do banco (sempre com confirmação).
 *
 * Roda numa Activity em primeiro plano porque o SpeechRecognizer exige isso.
 */
class RoboPanelActivity : ComponentActivity() {

    private var onMicGranted: (() -> Unit)? = null
    private var onSpeechText: ((String) -> Unit)? = null

    /** Enquanto true, o painel não se fecha ao sair da tela (diálogo de voz/permissão por cima). */
    private var keepOpen = false
    private val listenTick = mutableIntStateOf(0)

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
        setContent {
            RoboPanelScreen(
                autoListen = autoListen,
                listenTick = listenTick.intValue,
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
                onClose = { finish() },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_AUTO_LISTEN, false)) listenTick.intValue += 1
    }

    override fun onStop() {
        super.onStop()
        if (keepOpen || isChangingConfigurations) return
        // Quem sai do painel (home, outro app) volta a ser visto pelo capturador na próxima abertura.
        RoboCaptureBridge.onPanelClosed()
        finish()
    }

    override fun onDestroy() {
        if (!isChangingConfigurations) RoboCaptureBridge.onPanelClosed()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_AUTO_LISTEN = "auto_listen"

        fun intent(context: Context, autoListen: Boolean = false): Intent =
            Intent(context, RoboPanelActivity::class.java)
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT,
                )
                .putExtra(EXTRA_AUTO_LISTEN, autoListen)
    }
}

// ---------------------------------------------------------------------------------------------
// Modelo da conversa
// ---------------------------------------------------------------------------------------------

private enum class PanelMode { Idle, Listening, Thinking }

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
    /** Sem tela compartilhada. */
    data object Off : Vision
    class Ready(val thumb: ImageBitmap, val reading: ScreenReading?, val done: Boolean) : Vision
}

private val QUER_ATUALIZAR = Regex("""(atualiz|sincroniz|import|puxar|puxe|registr|lanc)\w*.*(rendiment|saldo|invest|banco|valor|conta)|\brendimentos?\b|quanto rendeu""")
private val QUER_VER = Regex("""(o que|oque|que).*(ve|vendo|ver|enxerg|aparece)|veja a tela|ver a tela|ler a tela|le a tela|leia a tela|o que tem na tela""")
private val QUER_CONFIRMAR = Regex("""^(sim|confirm\w*|aplic\w*|pode (atualizar|aplicar|gravar)|grav\w*|atualiz\w+ (tudo|isso|agora))$""")

private val SUGESTOES = listOf("O que você vê?", "Atualizar rendimento", "Minha carteira")

// ---------------------------------------------------------------------------------------------
// Tela
// ---------------------------------------------------------------------------------------------

@Composable
private fun RoboPanelScreen(
    autoListen: Boolean,
    listenTick: Int,
    onRequestMic: (resume: () -> Unit) -> Unit,
    onSystemSpeech: (onText: (String) -> Unit) -> Boolean,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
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
    var vision by remember { mutableStateOf<Vision>(Vision.Off) }
    var triedSystemSpeech by remember { mutableStateOf(false) }

    fun stopVoice() {
        voice?.stop()
        voice = null
        if (mode == PanelMode.Listening) mode = PanelMode.Idle
    }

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

    fun reading(): ScreenReading? = (vision as? Vision.Ready)?.reading

    fun describe(): String {
        val v = vision
        if (v !is Vision.Ready) {
            return "Não estou vendo sua tela. Ative o ROBO compartilhando a tela, abra o app do banco e me chame de novo."
        }
        val r = v.reading
            ?: return "Ainda estou lendo a tela. Tente de novo em um segundo."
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
                addMuvo("Li na tela${r.bank?.let { " do **$it**" } ?: ""}. Confira os valores e toque em **Aplicar**. Só gravo depois da sua confirmação.")
                items += SyncItem(r.bank, targets, rows)
                mode = PanelMode.Idle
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
        }
    }

    fun askBot() {
        mode = PanelMode.Thinking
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
            }.onFailure {
                error = "Não consegui responder. Tente de novo."
                mode = PanelMode.Idle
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
        if (mode == PanelMode.Thinking || mode == PanelMode.Listening) return
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            onRequestMic { /* o clique em Falar já refaz o pedido */ }
            return
        }
        error = null
        mode = PanelMode.Listening
        val listener = RoboVoiceListener(
            context = context,
            onPartial = { input = it },
            onResult = { text ->
                mode = PanelMode.Idle
                send(text)
            },
            onError = { msg, code ->
                mode = PanelMode.Idle
                if (RoboVoiceListener.usarFallback(code) && !triedSystemSpeech) {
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

    DisposableEffect(Unit) { onDispose { stopVoice() } }

    // Abertura: deixa o painel invisível um instante para fotografar o app de trás (e não a si mesmo).
    LaunchedEffect(Unit) {
        delay(420)
        val frame = if (RoboCaptureBridge.sharing) withContext(Dispatchers.IO) { RoboCaptureBridge.frame() } else null
        RoboCaptureBridge.onPanelOpened()
        ready = true
        if (frame != null) {
            val thumb = Bitmap.createScaledBitmap(frame, frame.width / 4, frame.height / 4, true).asImageBitmap()
            vision = Vision.Ready(thumb, null, done = false)
            val lido = withContext(Dispatchers.IO) { runCatching { RoboScreenReader.read(frame) }.getOrNull() }
            frame.recycle()
            vision = Vision.Ready(thumb, lido, done = true)
        }
        if (autoListen) startListen()
    }

    LaunchedEffect(listenTick) { if (listenTick > 0) startListen() }

    val listState = rememberLazyListState()
    LaunchedEffect(items.size, mode) {
        val total = listState.layoutInfo.totalItemsCount
        if (total > 0) listState.animateScrollToItem(total - 1)
    }

    val listening = mode == PanelMode.Listening
    val appear by animateFloatAsState(if (ready) 1f else 0f, tween(180), label = "appear")
    val pulse = rememberInfiniteTransition(label = "pulse")
    val ringScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = if (listening) 1.08f else 1f,
        animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ring",
    )
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.8f).dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f * appear))
            .clickable(enabled = ready) { onClose() }
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .graphicsLayer { alpha = appear; translationY = (1f - appear) * 40f }
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .clip(RoundedCornerShape(22.dp))
                .background(SITE_BACKGROUND)
                .border(1.dp, SITE_CARD_BORDER, RoundedCornerShape(22.dp))
                .clickable(enabled = false) {}
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Cabeçalho
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .scale(ringScale)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(
                            2.dp,
                            when (mode) {
                                PanelMode.Listening -> Color(0xFFA78BFA)
                                PanelMode.Thinking -> Color(0xFFFB923C)
                                PanelMode.Idle -> SITE_CARD_BORDER
                            },
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.muvo_bot),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(40.dp).clip(CircleShape),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Muvo", style = SiteBodyStrong, color = SITE_FOREGROUND)
                    Text(
                        when (mode) {
                            PanelMode.Listening -> "Ouvindo… fale agora"
                            PanelMode.Thinking -> "Pensando…"
                            PanelMode.Idle -> "Escreva ou fale"
                        },
                        style = SiteMicro,
                        color = SITE_MUTED,
                    )
                }
                Text(
                    "Fechar",
                    style = SiteMicro.copy(fontSize = 12.sp),
                    color = SITE_MUTED,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onClose)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                )
            }

            VisionStrip(vision)

            // Conversa
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                if (items.isEmpty()) {
                    item {
                        Text(
                            "Diga \"atualizar rendimento\" com o app do banco aberto, e eu leio o saldo e os investimentos da tela.",
                            style = SiteBody,
                            color = SITE_MUTED,
                        )
                    }
                }
                itemsIndexed(items) { _, item ->
                    when (item) {
                        is UserItem -> MensagemUsuario(item.text)
                        is MuvoItem -> MuvoBubble { Resposta(item.text) }
                        is SyncItem -> SyncCard(item, onApply = { applySync(item) })
                    }
                }
                if (mode == PanelMode.Thinking) {
                    item { MuvoBubble { PontosDigitando() } }
                }
            }

            error?.let { Text(it, style = SiteMicro.copy(fontSize = 12.sp), color = Color(0xFFFF8A80)) }

            // Atalhos
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SUGESTOES.forEach { rotulo -> ChipBot(rotulo, enabled = mode != PanelMode.Thinking) { send(rotulo) } }
            }

            // Entrada
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SITE_CARD_BG)
                        .border(1.dp, SITE_CARD_BORDER, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (input.isEmpty()) {
                        Text(
                            if (listening) "Ouvindo… fale agora" else "Escreva ou toque no microfone",
                            style = SiteBody,
                            color = SITE_MUTED,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = input,
                        onValueChange = { if (mode != PanelMode.Thinking) input = it.take(500) },
                        enabled = mode != PanelMode.Thinking,
                        maxLines = 4,
                        textStyle = TextStyle(color = SITE_FOREGROUND, fontSize = 15.sp, lineHeight = 20.sp),
                        cursorBrush = SolidColor(SITE_FOREGROUND),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Send,
                        ),
                        keyboardActions = KeyboardActions(onSend = { send(input) }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                RoundAction(
                    description = if (listening) "Parar de ouvir" else "Falar",
                    filled = listening,
                    accent = Color(0xFFA78BFA),
                    enabled = mode != PanelMode.Thinking,
                    icon = Lucide.Mic,
                    onClick = { if (listening) stopVoice() else startListen() },
                )
                RoundAction(
                    description = "Enviar",
                    filled = input.isNotBlank() && mode != PanelMode.Thinking,
                    accent = SITE_FOREGROUND,
                    enabled = input.isNotBlank() && mode != PanelMode.Thinking,
                    icon = Lucide.ArrowUp,
                    onClick = { send(input) },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Peças
// ---------------------------------------------------------------------------------------------

/** Mostra o que o Muvo está enxergando: miniatura da tela e o que foi lido. */
@Composable
private fun VisionStrip(vision: Vision) {
    val forma = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(SITE_CARD_BG)
            .border(1.dp, SITE_CARD_BORDER, forma)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (vision) {
            is Vision.Off -> {
                StatusDot(Color(0xFFFB923C))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Sem tela compartilhada", style = SiteBodyStrong, color = SITE_FOREGROUND)
                    Text(
                        "Ative o ROBO com compartilhamento de tela para eu ver o app do banco.",
                        style = SiteMicro,
                        color = SITE_MUTED,
                    )
                }
            }
            is Vision.Ready -> {
                Image(
                    bitmap = vision.thumb,
                    contentDescription = "Miniatura da tela que o Muvo está vendo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(34.dp)
                        .size(width = 34.dp, height = 60.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, SITE_CARD_BORDER, RoundedCornerShape(6.dp)),
                )
                Column(modifier = Modifier.weight(1f)) {
                    val r = vision.reading
                    Text(
                        when {
                            !vision.done -> "Lendo a tela…"
                            r == null || r.isBlank -> "Vejo a tela, mas não consegui ler texto"
                            r.bank != null -> "Vendo o app ${r.bank}"
                            else -> "Vendo a sua tela"
                        },
                        style = SiteBodyStrong,
                        color = SITE_FOREGROUND,
                    )
                    Text(
                        when {
                            !vision.done -> "Leitura feita no aparelho; o print não sai do celular."
                            r == null || r.isBlank -> "Alguns apps bloqueiam captura por segurança."
                            r.values.isEmpty() -> "${r.lines.size} linhas de texto, nenhum valor em R$"
                            else -> "${r.conta.size} no banco · ${r.invest.size} investido · leitura no aparelho"
                        },
                        style = SiteMicro,
                        color = SITE_MUTED,
                    )
                }
                if (vision.done) StatusDot(SITE_GREEN_400)
            }
        }
    }
}

@Composable
private fun StatusDot(color: Color) {
    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
}

/** Fala do Muvo: avatar pequeno e balão escuro com o texto formatado. */
@Composable
private fun MuvoBubble(content: @Composable () -> Unit) {
    val forma = RoundedCornerShape(14.dp)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Image(
            painter = painterResource(R.drawable.muvo_bot),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.padding(top = 2.dp).size(26.dp).clip(CircleShape).background(Color.White),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(forma)
                .background(SITE_CARD_BG)
                .border(1.dp, SITE_CARD_BORDER, forma)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) { content() }
    }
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
            .background(SITE_CARD_BG)
            .border(1.dp, SITE_CARD_BORDER, forma)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Valores lidos${item.bank?.let { " · $it" }.orEmpty()}",
            style = SiteBodyStrong,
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
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (ativo) SITE_FOREGROUND else SITE_BACKGROUND)
                    .border(1.dp, if (ativo) SITE_FOREGROUND else SITE_CARD_BORDER, RoundedCornerShape(12.dp))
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
                    style = SiteBodyStrong,
                    color = if (ativo) SITE_BACKGROUND else SITE_MUTED,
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
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .clip(CircleShape)
                .clickable(enabled = !locked && alvo != null) { row.enabled = !row.enabled }
                .semantics { contentDescription = if (row.enabled) "Aplicar este valor" else "Não aplicar este valor" },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (row.enabled && alvo != null) SITE_FOREGROUND else Color.Transparent)
                    .border(1.5.dp, if (row.enabled && alvo != null) SITE_FOREGROUND else SITE_MUTED, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (row.enabled && alvo != null) {
                    Icon(Lucide.Check, contentDescription = null, tint = SITE_BACKGROUND, modifier = Modifier.size(14.dp))
                }
            }
        }
        Column(modifier = Modifier.weight(1f).padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val tipo = if (row.value.kind == ValueKind.CONTA) "No banco" else "Investido"
            Text(
                listOf(tipo, row.value.label.takeIf { it.isNotBlank() }).filterNotNull().joinToString(" · "),
                style = SiteMicro,
                color = SITE_MUTED,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(moeda(row.value.amount), style = SiteBodyStrong, color = SITE_FOREGROUND)
            val delta = if (alvo != null) row.value.amount - alvo.current else 0.0
            Text(
                if (alvo == null) "Toque para escolher a conta"
                else "→ ${alvo.name} · hoje ${moeda(alvo.current)} (${if (delta >= 0) "+" else "−"}${moeda(abs(delta))})",
                style = SiteMicro,
                color = if (alvo == null) Color(0xFFFB923C) else SITE_FOREGROUND.copy(alpha = 0.8f),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(enabled = !locked && targets.isNotEmpty()) {
                        val i = targets.indexOf(row.target)
                        row.target = targets[(i + 1) % targets.size]
                        row.enabled = true
                    },
            )
        }
    }
}

@Composable
private fun RoundAction(
    description: String,
    filled: Boolean,
    accent: Color,
    enabled: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (filled) accent else SITE_CARD_BG)
            .border(1.dp, if (filled) accent else SITE_CARD_BORDER, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = when {
                filled && accent == SITE_FOREGROUND -> SITE_BACKGROUND
                filled -> Color.White
                enabled -> SITE_FOREGROUND
                else -> SITE_MUTED
            },
            modifier = Modifier.size(20.dp),
        )
    }
}
