package com.muvo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muvo.app.ui.theme.DmSans

// Botões e chips do site (src/components/ui/button.tsx e chips de filtro): mesmas cores e formas do tema escuro.

private val BOTAO_TEXTO: TextStyle
    @Composable get() = TextStyle(fontFamily = DmSans, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
private val CHIP_TEXTO: TextStyle
    @Composable get() = TextStyle(fontFamily = DmSans, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold)
private val FORMA_BOTAO = RoundedCornerShape(12.dp)

/** Botão principal: `bg-foreground text-background rounded-xl min-h-11`. */
@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .background(if (enabled) SITE_FOREGROUND else SITE_FOREGROUND.copy(alpha = 0.5f), FORMA_BOTAO)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides Color(0xFF0D0D0D),
            LocalTextStyle provides BOTAO_TEXTO,
        ) {
            content()
        }
    }
}

/** Botão secundário: `border rounded-xl bg-transparent`. */
@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .border(1.dp, SITE_CARD_BORDER, FORMA_BOTAO)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides SITE_FOREGROUND,
            LocalTextStyle provides BOTAO_TEXTO,
        ) {
            content()
        }
    }
}

/** Botão de texto: sem borda, texto na cor do tema. */
@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides SITE_FOREGROUND,
            LocalTextStyle provides BOTAO_TEXTO,
        ) {
            content()
        }
    }
}

/** Chip de filtro: pílula de borda fina; o selecionado fica com fundo claro, como `rounded-full border text-[11px] font-bold`. */
@Composable
fun FilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    SiteChipBase(selected = selected, onClick = onClick, label = label, modifier = modifier, enabled = enabled, leadingIcon = leadingIcon)
}

/** Chip de sugestão (sem seleção): mesmo desenho de borda fina. */
@Composable
fun AssistChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    SiteChipBase(selected = false, onClick = onClick, label = label, modifier = modifier, enabled = true, leadingIcon = leadingIcon)
}

@Composable
private fun SiteChipBase(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    leadingIcon: (@Composable () -> Unit)?,
) {
    val forma = CircleShape
    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .background(if (selected) SITE_FOREGROUND else Color.Transparent, forma)
            .border(1.dp, if (selected) SITE_FOREGROUND else SITE_CARD_BORDER, forma)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (selected) Color(0xFF0D0D0D) else SITE_FOREGROUND,
            LocalTextStyle provides CHIP_TEXTO,
        ) {
            leadingIcon?.let { icone -> Box(modifier = Modifier.size(16.dp)) { icone() } }
            label()
        }
    }
}
