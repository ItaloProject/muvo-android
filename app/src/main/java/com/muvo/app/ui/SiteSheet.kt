package com.muvo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.clip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muvo.app.ui.icons.Lucide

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
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SITE_CARD_BG,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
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
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SiteRotuloCampo(rotulo)
        BasicTextField(
            value = valor,
            onValueChange = onValor,
            singleLine = true,
            textStyle = (if (grande) SiteNumberLg else SiteBodyStrong).copy(color = SITE_FOREGROUND),
            cursorBrush = SolidColor(SITE_FOREGROUND),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (tecladoNumerico) KeyboardType.Decimal else KeyboardType.Text,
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
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
