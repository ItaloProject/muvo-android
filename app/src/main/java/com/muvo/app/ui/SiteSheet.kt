package com.muvo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.draw.clip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muvo.app.ui.icons.Lucide
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** O campo focado pode pedir que a folha role sem cada formulário gerenciar seu próprio estado. */
private val LocalSiteSheetScrollState = compositionLocalOf<ScrollState?> { null }

/**
 * Folha de baixo no estilo do MUVO Live (live-ui.tsx): fundo `bg-card`, cantos de cima arredondados,
 * título em negrito, botão de fechar à direita e o conteúdo logo abaixo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteSheet(
    titulo: String,
    descricao: String? = null,
    onDismiss: () -> Unit,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val visibleMaxHeight = (screenHeight - imeBottom - 24.dp).coerceAtLeast(240.dp)
    val scrollState = rememberScrollState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SITE_CARD_BG,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        dragHandle = null,
    ) {
        CompositionLocalProvider(LocalSiteSheetScrollState provides scrollState) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // Limita a folha à área realmente visível; sem isso o scroll é medido atrás do teclado.
                    .heightIn(max = visibleMaxHeight)
                    .verticalScroll(scrollState)
                    .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(titulo, style = SiteCardTitle.copy(fontSize = 20.sp, lineHeight = 24.sp))
                        if (descricao != null) {
                            Text(descricao, style = SiteSub, color = SITE_MUTED)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Lucide.X, contentDescription = "Fechar", tint = SITE_MUTED, modifier = Modifier.size(20.dp))
                    }
                }
                conteudo()
            }
        }
    }
}

/** Rótulo em maiúsculas com espaçamento de letras, como `LABEL` do Live. */
@Composable
fun SiteRotuloCampo(texto: String) {
    Text(texto, style = SiteLabel.copy(letterSpacing = 2.sp), color = SITE_MUTED)
}

/**
 * Campo do Live (`INPUT_BOX`): caixa de 48dp com borda fina, prefixo opcional ("R$") e texto grande
 * para valores.
 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
fun SiteCampo(
    rotulo: String,
    valor: String,
    onValor: (String) -> Unit,
    modifier: Modifier = Modifier,
    prefixo: String? = null,
    placeholder: String = "",
    tecladoNumerico: Boolean = false,
    grande: Boolean = false,
) {
    val forma = RoundedCornerShape(12.dp)
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    val sheetScrollState = LocalSiteSheetScrollState.current
    val mascaraAtiva = prefixo == "R$"
    var campo by remember {
        mutableStateOf(TextFieldValue(valor, TextRange(valor.length)))
    }
    LaunchedEffect(valor) {
        if (valor != campo.text) {
            campo = TextFieldValue(valor, TextRange(valor.length))
        }
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SiteRotuloCampo(rotulo)
        BasicTextField(
            value = campo,
            onValueChange = { digitado ->
                if (mascaraAtiva) {
                    val mascarado = mascaraMoeda(digitado.text)
                    campo = TextFieldValue(mascarado, TextRange(mascarado.length))
                    onValor(mascarado)
                } else {
                    campo = digitado
                    onValor(digitado.text)
                }
            },
            singleLine = true,
            textStyle = (if (grande) SiteNumberLg else SiteBodyStrong).copy(color = SITE_FOREGROUND),
            cursorBrush = SolidColor(SITE_FOREGROUND),
            keyboardOptions = KeyboardOptions(
                // Máscara de centavos só precisa de dígitos; vírgula do Decimal desloca o cursor.
                keyboardType = when {
                    mascaraAtiva -> KeyboardType.Number
                    tecladoNumerico -> KeyboardType.Decimal
                    else -> KeyboardType.Text
                },
                imeAction = ImeAction.Done,
            ),
            decorationBox = { inner ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .background(Color(0x991F1F1F), forma)
                        .border(1.dp, SITE_CARD_BORDER, forma)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (prefixo != null) {
                        Text(prefixo, style = SiteBodyStrong, color = SITE_MUTED)
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        if (valor.isEmpty() && placeholder.isNotEmpty()) {
                            Text(placeholder, style = SiteBody, color = SITE_MUTED.copy(alpha = 0.5f))
                        }
                        inner()
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewRequester(bringIntoViewRequester)
                .onFocusChanged { state ->
                    if (state.isFocused) {
                        if (mascaraAtiva && campo.text.isNotEmpty()) {
                            campo = campo.copy(selection = TextRange(campo.text.length))
                        }
                        scope.launch {
                            // O Gboard termina de redimensionar a janela depois da animação.
                            // Só então a folha conhece a área realmente visível e rola o campo certo.
                            delay(550)
                            if (tecladoNumerico && sheetScrollState != null) {
                                sheetScrollState.animateScrollTo(sheetScrollState.maxValue)
                            } else {
                                bringIntoViewRequester.bringIntoView()
                            }
                        }
                    }
                },
        )
    }
}
