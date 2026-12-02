package com.muvo.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muvo.app.R
import com.muvo.app.data.BotActionItem
import com.muvo.app.data.BotMessage
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.botChat
import com.muvo.app.data.respostaCalculadora
import com.muvo.app.robo.RoboOverlayService
import com.muvo.app.robo.RoboPermissions
import com.muvo.app.robo.RoboPrefs
import com.muvo.app.ui.icons.Lucide
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Uma fala da conversa, com os botões sugeridos pela resposta. */
private data class ChatLine(val message: BotMessage, val actions: List<BotActionItem> = emptyList())

private data class SugestaoBot(
    val titulo: String,
    val detalhe: String,
    val pergunta: String,
)

private val SUGESTOES = listOf(
    SugestaoBot("Visão da carteira", "Patrimônio, renda e alertas", "Me mostre a visão da minha carteira."),
    SugestaoBot("Rebalancear carteira", "Onde aportar pelo seu perfil", "Onde devo aportar este mês?"),
    SugestaoBot("Avisos", "Quedas, Turbo e vencimentos", "Quais são meus avisos agora?"),
    SugestaoBot("Meta de renda", "Quanto falta e como fechar", "Como está a minha meta de renda?"),
)

private const val SAUDACAO = "Olá, eu sou o Muvo."
private const val APRESENTACAO = "Posso ajudar com a carteira agora. Por onde começamos?"

private val TituloChat = SiteHeading.copy(fontSize = 20.sp, lineHeight = 24.sp)
private val TituloSaudacao = SiteHeading.copy(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold)
private val TextoResposta = SiteBody.copy(fontWeight = FontWeight.Normal, lineHeight = 22.sp)
private val TextoUsuario = SiteBodyStrong.copy(fontWeight = FontWeight.Medium)
private val TextoChip = SiteSub.copy(fontWeight = FontWeight.Medium)
private val TextoSugestaoTitulo = SiteBodyStrong.copy(fontSize = 14.sp, lineHeight = 18.sp)
private val TextoSugestaoDetalhe = SiteSub.copy(fontSize = 12.sp, lineHeight = 16.sp)

private val ALVO_MIN = 48.dp
private val FormaCampo = RoundedCornerShape(16.dp)
private val FormaBalao = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 6.dp)
private val FormaErro = RoundedCornerShape(12.dp)

/** Assistente em tela cheia. A conversa fica só enquanto o app estiver aberto. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BotScreen(api: MuvoApi, tela: String, onClose: () -> Unit, onOpenInvestir: () -> Unit, perguntaInicial: String? = null) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val context = LocalContext.current
    var lines by remember { mutableStateOf<List<ChatLine>>(emptyList()) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var generacao by remember { mutableIntStateOf(0) }
    var anuncio by remember { mutableStateOf("") }
    var roboTick by remember { mutableIntStateOf(0) }
    val roboAtivo = remember(roboTick) { RoboPrefs.isActive(context) }
    val visivelBancos = remember(roboTick) { RoboPermissions.isAccessibilityEnabled(context) }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { roboTick += 1 }

    fun limparConversa() {
        generacao += 1
        lines = emptyList()
        input = ""
        error = null
        busy = false
        anuncio = "Conversa reiniciada"
    }

    fun send(text: String) {
        val question = text.trim()
        if (question.isEmpty() || busy) return
        val pedido = generacao
        val updated = lines + ChatLine(BotMessage("user", question))
        lines = updated
        input = ""
        error = null
        // Conta de aritmética ("12 x 345,90", "1.500 + 20%"): o próprio app resolve, sem esperar o servidor.
        respostaCalculadora(question)?.let { conta ->
            lines = updated + ChatLine(BotMessage("assistant", conta))
            anuncio = "Nova resposta do Muvo"
            return
        }
        busy = true
        anuncio = "Analisando sua carteira"
        scope.launch {
            try {
                val reply = withContext(Dispatchers.IO) { api.botChat(updated.map { it.message }, tela) }
                if (pedido != generacao) return@launch
                val text2 = reply.reply.ifBlank { "Não consegui formular uma resposta. Pode reformular a pergunta?" }
                lines = lines + ChatLine(BotMessage("assistant", text2), reply.actions)
                anuncio = "Nova resposta do Muvo"
            } catch (e: Exception) {
                if (pedido != generacao) return@launch
                error = e.message ?: "O assistente está indisponível agora. Tente de novo em instantes."
                anuncio = error ?: ""
            } finally {
                if (pedido == generacao) busy = false
            }
        }
    }

    LaunchedEffect(perguntaInicial) {
        perguntaInicial?.let { send(it) }
    }

    LaunchedEffect(lines.size, busy, error) {
        val ultimo = listState.layoutInfo.totalItemsCount - 1
        if (ultimo >= 0) listState.animateScrollToItem(ultimo)
    }

    val podeEnviar = !busy && input.isNotBlank()
    val statusTexto = if (busy) "Analisando sua carteira…" else "Assistente da carteira"

    // Insets só no header (status) e no composer (IME ∪ nav): evita vão preto entre teclado e input.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SITE_BACKGROUND)
            .statusBarsPadding(),
    ) {
        // Cabeçalho fixo: identidade + status + ações 48dp.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind { linhaInferior(SITE_CARD_BORDER) }
                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AvatarBot(tamanho = 40.dp, anel = true)
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Muvo", style = TituloChat, color = SITE_FOREGROUND)
                    StatusPonto(ativo = busy)
                }
                Text(
                    text = statusTexto,
                    style = SiteMicro,
                    color = SITE_MUTED,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .semantics {
                            liveRegion = LiveRegionMode.Polite
                            contentDescription = statusTexto
                        },
                )
            }
            BotIconeBotao(Lucide.RotateCcw, "Nova conversa") { limparConversa() }
            BotIconeBotao(Lucide.X, "Fechar assistente", onClick = onClose)
        }

        // Região viva para TalkBack anunciar respostas e erros.
        Box(
            modifier = Modifier
                .size(0.dp)
                .semantics {
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = anuncio
                },
        )

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            item {
                Assistente {
                    Text(SAUDACAO, style = TituloSaudacao, color = SITE_FOREGROUND)
                    Spacer(Modifier.height(4.dp))
                    Text(APRESENTACAO, style = TextoResposta, color = SITE_FOREGROUND.copy(alpha = 0.88f))
                    Spacer(Modifier.height(10.dp))
                    RoboModeCard(
                        ativo = roboAtivo,
                        visivelBancos = visivelBancos,
                        onOpenA11y = {
                            context.startActivity(RoboPermissions.accessibilitySettingsIntent())
                            roboTick += 1
                        },
                        onToggle = {
                            if (roboAtivo) {
                                RoboOverlayService.stop(context)
                                roboTick += 1
                                anuncio = "Modo ROBO encerrado"
                                return@RoboModeCard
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
                                    // Fluxo Gemini: diálogo do sistema → compartilhar tela → bolha com visão.
                                    RoboOverlayService.startModernFlow(context)
                                    onClose()
                                    anuncio = "Autorize compartilhar a tela com o Muvo"
                                }
                            }
                            roboTick += 1
                        },
                    )
                    if (lines.isEmpty() && !busy) {
                        Spacer(Modifier.height(4.dp))
                        ListaSugestoes(enabled = !busy, onEscolher = { send(it) })
                    }
                }
            }

            itemsIndexed(
                lines,
                key = { index, line -> "${index}_${line.message.role}_${line.message.content.hashCode()}" },
            ) { index, line ->
                val ultima = index == lines.lastIndex && !busy
                if (line.message.role == "user") {
                    MensagemUsuario(line.message.content)
                } else {
                    Assistente {
                        Resposta(
                            texto = line.message.content,
                            modifier = if (ultima) {
                                Modifier.semantics {
                                    liveRegion = LiveRegionMode.Polite
                                    contentDescription = "Resposta do Muvo: ${line.message.content.take(160)}"
                                }
                            } else {
                                Modifier
                            },
                        )
                        if (line.actions.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                line.actions.forEach { action ->
                                    ChipBot(action.label) {
                                        when (action.kind) {
                                            "investir", "vender" -> onOpenInvestir()
                                            else -> Unit
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (busy) {
                item {
                    Assistente {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(SITE_CARD_BG)
                                .border(1.dp, SITE_CARD_BORDER, RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            PontosDigitando()
                        }
                    }
                }
            }

            error?.let { message ->
                item {
                    Text(
                        text = message,
                        style = SiteSub,
                        color = SITE_DESTRUCTIVE,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(FormaErro)
                            .background(SITE_CARD_BG)
                            .border(1.dp, SITE_CARD_BORDER, FormaErro)
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .semantics {
                                liveRegion = LiveRegionMode.Assertive
                                contentDescription = message
                            },
                    )
                }
            }
        }

        // Composer na Activity: ime ∪ nav sobe o campo e cola no teclado (sem Dialog).
        val tecladoAberto = WindowInsets.ime.asPaddingValues().calculateBottomPadding() > 0.dp
        val paddingBaixo = if (tecladoAberto) 0.dp else 10.dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind { linhaSuperior(SITE_CARD_BORDER) }
                .background(SITE_BACKGROUND)
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = paddingBaixo),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = ALVO_MIN)
                    .clip(FormaCampo)
                    .background(SITE_CARD_BG)
                    .border(1.dp, SITE_CARD_BORDER, FormaCampo)
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    value = input,
                    onValueChange = { input = it.take(2000) },
                    enabled = !busy,
                    maxLines = 5,
                    textStyle = TextStyle(
                        fontFamily = SiteBody.fontFamily,
                        fontSize = 14.sp,
                        color = SITE_FOREGROUND,
                        lineHeight = 20.sp,
                    ),
                    cursorBrush = SolidColor(SITE_FOREGROUND),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Send,
                    ),
                    keyboardActions = KeyboardActions(onSend = { send(input) }),
                    decorationBox = { campo ->
                        Box(
                            modifier = Modifier
                                .heightIn(min = 40.dp, max = 120.dp)
                                .padding(vertical = 10.dp)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (input.isEmpty()) {
                                Text(
                                    "Pergunte sobre sua carteira",
                                    style = SiteBody.copy(fontWeight = FontWeight.Normal),
                                    color = SITE_MUTED,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            campo()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(ALVO_MIN)
                    .clip(CircleShape)
                    .background(if (podeEnviar) SITE_FOREGROUND else SITE_CARD_BG)
                    .border(1.dp, if (podeEnviar) SITE_FOREGROUND else SITE_CARD_BORDER, CircleShape)
                    .clickable(enabled = podeEnviar) { send(input) }
                    .semantics { contentDescription = "Enviar" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Lucide.ArrowUp,
                    contentDescription = null,
                    tint = if (podeEnviar) SITE_BACKGROUND else SITE_MUTED,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** Card para ligar o ROBO moderno: bolha + visão de tela + voz. */
@Composable
private fun RoboModeCard(
    ativo: Boolean,
    visivelBancos: Boolean,
    onOpenA11y: () -> Unit,
    onToggle: () -> Unit,
) {
    val forma = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(SITE_CARD_BG)
            .border(1.dp, SITE_CARD_BORDER, forma)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("MODO ROBO", style = SiteLabel, color = SITE_MUTED)
        Text(
            if (ativo) "Tela compartilhada · bolha Muvo ativa"
            else "Como o Gemini: você autoriza compartilhar a tela; o Muvo vê o que aparece e responde por voz.",
            style = SiteSub,
            color = SITE_FOREGROUND,
        )
        Text(
            "Toque na bolha flutuante para abrir chat ou voz ao lado dela, ou arraste até o X na base para encerrar.",
            style = SiteMicro,
            color = SITE_MUTED,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(if (visivelBancos) Color(0x184ADE80) else Color(0x1FA78BFA))
                .border(
                    1.dp,
                    if (visivelBancos) Color(0x444ADE80) else Color(0x55A78BFA),
                    RoundedCornerShape(10.dp),
                )
                .clickable(enabled = !visivelBancos, onClick = onOpenA11y)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (visivelBancos) SITE_GREEN_400 else Color(0xFFA78BFA)),
            )
            Text(
                if (visivelBancos) "Visível sobre Nubank e apps de banco"
                else "Manter visível no Nubank e bancos · Ativar",
                style = SiteMicro,
                color = if (visivelBancos) SITE_GREEN_400 else Color(0xFFE9D5FF),
                modifier = Modifier.weight(1f),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (ativo) SITE_DESTRUCTIVE else SITE_FOREGROUND)
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (ativo) "Encerrar ROBO" else "Compartilhar tela com o Muvo",
                style = SiteBodyStrong,
                color = if (ativo) Color.White else SITE_BACKGROUND,
            )
        }
    }
}

@Composable
private fun StatusPonto(ativo: Boolean) {
    Box(
        modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(if (ativo) SITE_ORANGE else SITE_GREEN_400),
    )
}

/** Avatar do Muvo: círculo com a imagem do bot. */
@Composable
private fun AvatarBot(tamanho: Dp, anel: Boolean = false, modifier: Modifier = Modifier) {
    val forma = CircleShape
    Box(
        modifier = modifier
            .size(tamanho)
            .clip(forma)
            .background(SITE_FOREGROUND)
            .then(if (anel) Modifier.border(1.dp, SITE_CARD_BORDER, forma) else Modifier),
    ) {
        Image(
            painter = painterResource(R.drawable.muvo_bot),
            contentDescription = "Muvo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** Fala do assistente: avatar à esquerda, conteúdo em coluna. */
@Composable
private fun Assistente(conteudo: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AvatarBot(tamanho = 28.dp, modifier = Modifier.padding(top = 2.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            conteudo()
        }
    }
}

/** Pergunta do usuário: balão claro alinhado à direita. */
@Composable
internal fun MensagemUsuario(texto: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Text(
            text = texto,
            style = TextoUsuario,
            color = SITE_BACKGROUND,
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .widthIn(max = 420.dp)
                .clip(FormaBalao)
                .background(SITE_FOREGROUND)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

/** Texto da IA: parágrafos, listas e **negrito**. */
@Composable
internal fun Resposta(texto: String, modifier: Modifier = Modifier) {
    val numerado = Regex("^(\\d+)[.)]\\s+(.*)$")
    val marcado = Regex("^[-•*]\\s+(.*)$")
    val titulo = Regex("^#+\\s*")
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        texto.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { linha ->
            val lista = numerado.find(linha)
            val bullet = marcado.find(linha)
            when {
                lista != null -> ItemLista(marcador = lista.groupValues[1] + ".", conteudo = lista.groupValues[2])
                bullet != null -> ItemLista(marcador = "•", conteudo = bullet.groupValues[1])
                else -> Text(
                    text = formatar(linha.replace(titulo, "")),
                    style = TextoResposta,
                    color = SITE_FOREGROUND.copy(alpha = 0.88f),
                )
            }
        }
    }
}

@Composable
internal fun ItemLista(marcador: String, conteudo: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = marcador,
            style = TextoResposta,
            color = SITE_MUTED,
            modifier = Modifier.widthIn(min = 18.dp),
        )
        Text(
            text = formatar(conteudo),
            style = TextoResposta,
            color = SITE_FOREGROUND.copy(alpha = 0.88f),
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Menu inicial: um bloco só com divisores (sem card por linha).
 * Ícone + título + detalhe + seta, full-width.
 */
@Composable
private fun ListaSugestoes(enabled: Boolean = true, onEscolher: (String) -> Unit) {
    val forma = remember { RoundedCornerShape(12.dp) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(SITE_CARD_BG)
            .border(1.dp, SITE_CARD_BORDER, forma),
    ) {
        SUGESTOES.forEachIndexed { index, s ->
            if (index > 0) {
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SITE_CARD_BORDER))
            }
            val icone = when (s.titulo) {
                "Visão da carteira" -> Lucide.Wallet
                "Rebalancear carteira" -> Lucide.Scale
                "Avisos" -> Lucide.Bell
                else -> Lucide.Target
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ALVO_MIN)
                    .clickable(enabled = enabled) { onEscolher(s.pergunta) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(icone, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(18.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(s.titulo, style = TextoSugestaoTitulo, color = SITE_FOREGROUND, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(s.detalhe, style = TextoSugestaoDetalhe, color = SITE_MUTED, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(Lucide.ChevronRight, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** Follow-up curto após uma resposta: pílula compacta (não compete com o menu inicial). */
@Composable
internal fun ChipBot(rotulo: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = ALVO_MIN)
            .clip(CircleShape)
            .background(SITE_CARD_BG)
            .border(1.dp, SITE_CARD_BORDER, CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            rotulo,
            style = TextoChip,
            color = if (enabled) SITE_FOREGROUND.copy(alpha = 0.92f) else SITE_MUTED,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun PontosDigitando() {
    val transicao = rememberInfiniteTransition(label = "pontos")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.semantics { contentDescription = "Muvo está digitando" },
    ) {
        listOf(0, 150, 300).forEach { atraso ->
            val opacidade by transicao.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 600),
                    repeatMode = RepeatMode.Reverse,
                    initialStartOffset = StartOffset(atraso),
                ),
                label = "ponto",
            )
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(SITE_FOREGROUND.copy(alpha = opacidade)),
            )
        }
    }
}

@Composable
private fun BotIconeBotao(icone: ImageVector, descricao: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(ALVO_MIN)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icone,
            contentDescription = descricao,
            tint = if (enabled) SITE_MUTED else SITE_MUTED.copy(alpha = 0.45f),
            modifier = Modifier.size(18.dp),
        )
    }
}

private fun formatar(texto: String): AnnotatedString = buildAnnotatedString {
    texto.split("**").forEachIndexed { i, parte ->
        if (i % 2 == 1) {
            withStyle(SpanStyle(color = SITE_FOREGROUND, fontWeight = FontWeight.SemiBold)) { append(parte) }
        } else {
            append(parte)
        }
    }
}

private fun DrawScope.linhaInferior(cor: Color) {
    drawLine(cor, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
}

private fun DrawScope.linhaSuperior(cor: Color) {
    drawLine(cor, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1.dp.toPx())
}
