package com.muvo.app.ui

import com.muvo.app.plataforma.DispatcherIO

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.StartOffset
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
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
import org.jetbrains.compose.resources.painterResource
import com.muvo.app.recursos.Res
import com.muvo.app.recursos.muvo_bot
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muvo.app.data.BotActionItem
import com.muvo.app.data.BotMessage
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.botChat
import com.muvo.app.plataforma.PrepararDialogParaTeclado
import com.muvo.app.ui.icons.Lucide
import com.muvo.app.ui.theme.DmSans
import com.muvo.app.ui.theme.FunnelDisplay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Uma fala da conversa, com os botões sugeridos pela resposta. */
private data class ChatLine(val message: BotMessage, val actions: List<BotActionItem> = emptyList())

/** Atalhos do welcome: lista full-width (não pílulas soltas) — mesmo conteúdo do menu de ajuda do site. */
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

// Brancos com transparência, como `text-white/xx`, `bg-white/[0.04]` e `border-white/10` do site.
private val BRANCO_80 = Color(0xCCFFFFFF)
private val BRANCO_75 = Color(0xBFFFFFFF)
private val BRANCO_60 = Color(0x99FFFFFF)
private val BRANCO_45 = Color(0x73FFFFFF)
private val BRANCO_35 = Color(0x59FFFFFF)
private val BRANCO_15 = Color(0x26FFFFFF)
private val BRANCO_10 = Color(0x1AFFFFFF)
private val BRANCO_8 = Color(0x14FFFFFF)
private val BRANCO_6 = Color(0x0FFFFFFF)
private val BRANCO_4 = Color(0x0AFFFFFF)
private val PRETO_SITE = Color(0xFF0D0D0D)

private val TituloBot: TextStyle
    @Composable get() = TextStyle(fontFamily = FunnelDisplay, fontSize = 18.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, letterSpacing = (-0.45).sp)
private val TituloSaudacao: TextStyle
    @Composable get() = TextStyle(fontFamily = FunnelDisplay, fontSize = 17.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp)
private val TextoResposta: TextStyle
    @Composable get() = TextStyle(fontFamily = DmSans, fontSize = 14.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal)
private val TextoUsuario: TextStyle
    @Composable get() = TextStyle(fontFamily = DmSans, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
private val TextoChip: TextStyle
    @Composable get() = TextStyle(fontFamily = DmSans, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
private val TextoSugestaoTitulo: TextStyle
    @Composable get() = TextStyle(fontFamily = DmSans, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
private val TextoSugestaoDetalhe: TextStyle
    @Composable get() = TextStyle(fontFamily = DmSans, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
private val TextoSubtitulo: TextStyle
    @Composable get() = TextStyle(fontFamily = DmSans, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Normal)

/** Assistente em tela cheia. A conversa fica só enquanto o app estiver aberto. */
@Composable
fun BotScreen(api: MuvoApi, tela: String, onClose: () -> Unit, onOpenInvestir: () -> Unit, perguntaInicial: String? = null) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var lines by remember { mutableStateOf<List<ChatLine>>(emptyList()) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun send(text: String) {
        val question = text.trim()
        if (question.isEmpty() || busy) return
        val updated = lines + ChatLine(BotMessage("user", question))
        lines = updated
        input = ""
        error = null
        busy = true
        scope.launch {
            try {
                val reply = withContext(DispatcherIO) { api.botChat(updated.map { it.message }, tela) }
                val text2 = reply.reply.ifBlank { "Não consegui formular uma resposta. Pode reformular a pergunta?" }
                lines = lines + ChatLine(BotMessage("assistant", text2), reply.actions)
            } catch (e: Exception) {
                error = e.message ?: "O assistente está indisponível agora. Tente de novo em instantes."
            } finally {
                busy = false
            }
        }
    }

    // Pergunta vinda de outra tela (ex.: a taxa do simulador): é enviada uma vez, ao abrir o assistente.
    LaunchedEffect(perguntaInicial) {
        perguntaInicial?.let { send(it) }
    }

    val podeEnviar = !busy && input.isNotBlank()

    PrepararDialogParaTeclado()

    // Insets só no header (status) e no rodapé (IME ∪ nav): evita vão preto entre teclado e input.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PRETO_SITE),
    ) {
        // Cabeçalho: avatar com anel fino, título em Funnel e subtítulo cinza, como o painel do site.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .drawBehind { linhaInferior(BRANCO_8) }
                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AvatarBot(tamanho = 36.dp, anel = true)
            Column(modifier = Modifier.weight(1f)) {
                Text("Muvo", style = TituloBot, color = Color.White)
                Text(
                    text = if (busy) "Analisando sua carteira…" else "Carteira · rebalanceamento · avisos",
                    style = TextoSubtitulo,
                    color = BRANCO_45,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            BotIconeBotao(Lucide.RotateCcw, "Nova conversa", enabled = !busy) {
                lines = emptyList()
                input = ""
                error = null
            }
            BotIconeBotao(Lucide.X, "Fechar assistente", enabled = true, onClick = onClose)
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Assistente {
                    Text(SAUDACAO, style = TituloSaudacao, color = Color.White)
                    Text(APRESENTACAO, style = TextoResposta, color = BRANCO_80)
                    if (lines.isEmpty()) {
                        ListaSugestoes(onEscolher = { send(it) })
                    }
                }
            }

            items(lines, key = { "${it.message.role}-${it.message.content.hashCode()}" }) { line ->
                if (line.message.role == "user") {
                    MensagemUsuario(line.message.content)
                } else {
                    Assistente {
                        Resposta(line.message.content)
                        if (line.actions.isNotEmpty()) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                item(key = "digitando") {
                    Assistente { PontosDigitando() }
                }
            }

            error?.let { message ->
                item(key = "erro") { Text(message, style = TextoSubtitulo, color = Color(0xFFF87171)) }
            }
        }

        LaunchedEffect(lines.size, busy, error) {
            val ultimo = listState.layoutInfo.totalItemsCount - 1
            if (ultimo >= 0) listState.animateScrollToItem(ultimo)
        }

        RodapeComposer(
            valor = input,
            onValor = { input = it.take(2000) },
            podeEnviar = podeEnviar,
            onEnviar = { send(input) },
        )
    }
}

/**
 * Rodapé do chat — espelha o form do site (`p-3`, campo `rounded-xl`, botão 40dp).
 * Só a barra de input; balões e lista ficam intactos.
 */
@Composable
private fun RodapeComposer(
    valor: String,
    onValor: (String) -> Unit,
    podeEnviar: Boolean,
    onEnviar: () -> Unit,
) {
    val formaCampo = remember { RoundedCornerShape(12.dp) }
    val formaBotao = remember { RoundedCornerShape(8.dp) }
    val fonte = DmSans
    val estiloCampo = TextStyle(fontFamily = fonte, fontSize = 14.sp, lineHeight = 20.sp, color = Color.White)
    val estiloPlaceholder = TextStyle(fontFamily = fonte, fontSize = 14.sp, lineHeight = 20.sp, color = BRANCO_35)
    // Com teclado aberto o IME já empurra: zero padding extra (senão nasce faixa preta).
    val tecladoAberto = WindowInsets.ime.asPaddingValues().calculateBottomPadding() > 0.dp
    val paddingBaixo = if (tecladoAberto) 0.dp else 8.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind { linhaSuperior(BRANCO_8) }
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = paddingBaixo),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(formaCampo)
                .background(BRANCO_8)
                .border(1.dp, BRANCO_15, formaCampo)
                .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicTextField(
                value = valor,
                onValueChange = onValor,
                singleLine = true,
                textStyle = estiloCampo,
                cursorBrush = SolidColor(Color.White),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (podeEnviar) onEnviar() }),
                decorationBox = { campo ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 40.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (valor.isEmpty()) {
                            Text(
                                "Pergunte sobre sua carteira",
                                style = estiloPlaceholder,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        campo()
                    }
                },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(formaBotao)
                    .background(if (podeEnviar) Color.White else BRANCO_8)
                    .clickable(enabled = podeEnviar, onClick = onEnviar),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Lucide.ArrowUp,
                    contentDescription = "Enviar",
                    tint = if (podeEnviar) PRETO_SITE else BRANCO_35,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/** Avatar do Muvo: círculo branco com a imagem do bot; `anel` desenha o anel fino `ring-1 ring-white/15`. */
@Composable
private fun AvatarBot(tamanho: Dp, anel: Boolean = false, modifier: Modifier = Modifier) {
    val forma = CircleShape
    Box(
        modifier = modifier
            .size(tamanho)
            .clip(forma)
            .background(Color.White)
            .then(if (anel) Modifier.border(1.dp, BRANCO_15, forma) else Modifier),
    ) {
        Image(
            painter = painterResource(Res.drawable.muvo_bot),
            contentDescription = "Muvo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** Fala do assistente: sem balão, avatar pequeno à esquerda e texto em branco/80, como o site. */
@Composable
private fun Assistente(conteudo: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AvatarBot(tamanho = 24.dp, modifier = Modifier.padding(top = 2.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            conteudo()
        }
    }
}

/** Pergunta do usuário: balão branco com canto inferior direito reto, texto escuro, como o site. */
@Composable
private fun MensagemUsuario(texto: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Text(
            text = texto,
            style = TextoUsuario,
            color = PRETO_SITE,
            modifier = Modifier
                .widthIn(max = 320.dp)
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 6.dp))
                .background(Color.White)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

/** Texto da IA: parágrafos, listas com "- " ou "1. " e **negrito**, como o Markdown do site. */
@Composable
private fun Resposta(texto: String) {
    val numerado = Regex("^(\\d+)[.)]\\s+(.*)$")
    val marcado = Regex("^[-•*]\\s+(.*)$")
    val titulo = Regex("^#+\\s*")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        texto.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { linha ->
            val lista = numerado.find(linha)
            val bullet = marcado.find(linha)
            when {
                lista != null -> ItemLista(marcador = lista.groupValues[1] + ".", conteudo = lista.groupValues[2])
                bullet != null -> ItemLista(marcador = "•", conteudo = bullet.groupValues[1])
                else -> Text(
                    text = formatar(linha.replace(titulo, "")),
                    style = TextoResposta,
                    color = BRANCO_80,
                )
            }
        }
    }
}

@Composable
private fun ItemLista(marcador: String, conteudo: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = marcador,
            style = TextoResposta,
            color = BRANCO_35,
            modifier = Modifier.widthIn(min = 16.dp),
        )
        Text(text = formatar(conteudo), style = TextoResposta, color = BRANCO_80, modifier = Modifier.weight(1f))
    }
}

/**
 * Menu inicial: um bloco só com divisores (sem card por linha).
 * Ícone + título + detalhe + seta, full-width.
 */
@Composable
private fun ListaSugestoes(onEscolher: (String) -> Unit) {
    val forma = remember { RoundedCornerShape(12.dp) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(BRANCO_4)
            .border(1.dp, BRANCO_10, forma),
    ) {
        SUGESTOES.forEachIndexed { index, s ->
            if (index > 0) {
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(BRANCO_8))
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
                    .heightIn(min = 52.dp)
                    .clickable { onEscolher(s.pergunta) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(icone, contentDescription = null, tint = BRANCO_60, modifier = Modifier.size(18.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(s.titulo, style = TextoSugestaoTitulo, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(s.detalhe, style = TextoSugestaoDetalhe, color = BRANCO_45, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(Lucide.ChevronRight, contentDescription = null, tint = BRANCO_35, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** Follow-up curto após uma resposta: pílula compacta (não compete com o menu inicial). */
@Composable
private fun ChipBot(rotulo: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(CircleShape)
            .background(BRANCO_6)
            .border(1.dp, BRANCO_15, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(rotulo, style = TextoChip, color = BRANCO_75, maxLines = 1)
    }
}

/** Três pontos que pulsam em sequência, enquanto o assistente responde. */
@Composable
private fun PontosDigitando() {
    val transicao = rememberInfiniteTransition(label = "pontos")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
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
                    .background(Color.White.copy(alpha = opacidade)),
            )
        }
    }
}

@Composable
private fun BotIconeBotao(icone: ImageVector, descricao: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icone,
            contentDescription = descricao,
            tint = if (enabled) BRANCO_60 else BRANCO_35,
            modifier = Modifier.size(16.dp),
        )
    }
}

/** Negrito com **texto**: o trecho em negrito fica branco e semibold. */
private fun formatar(texto: String): AnnotatedString = buildAnnotatedString {
    texto.split("**").forEachIndexed { i, parte ->
        if (i % 2 == 1) {
            withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.SemiBold)) { append(parte) }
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
