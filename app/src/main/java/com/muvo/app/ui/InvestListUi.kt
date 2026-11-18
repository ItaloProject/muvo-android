package com.muvo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.muvo.app.ui.icons.Lucide

/** Bloco de lista do fluxo Investir: rótulo + cartão único com linhas. */
@Composable
fun GrupoListaInvestir(titulo: String, conteudo: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(titulo, style = SiteLabel, color = SITE_MUTED)
        val forma = RoundedCornerShape(16.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SITE_CARD_BG, forma)
                .border(1.dp, SITE_CARD_BORDER, forma),
        ) {
            conteudo()
        }
    }
}

@Composable
fun DivisorListaInvestir() {
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SITE_CARD_BORDER))
}

/** Linha de título aplicável: nome, taxa em destaque e ação. */
@Composable
fun LinhaTituloInvestir(
    nome: String,
    taxa: String,
    detalhe: String? = null,
    icone: ImageVector = Lucide.Landmark,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(40.dp).background(Color(0xFF1A1A1A), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icone, contentDescription = null, tint = SITE_FOREGROUND, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(nome, style = SiteBodyStrong, maxLines = 2)
            if (detalhe != null) {
                Text(detalhe, style = SiteMicro, color = SITE_MUTED, maxLines = 2)
            }
        }
        Text(taxa, style = SiteNumberMd, color = SITE_GREEN_400)
        Icon(Lucide.ChevronRight, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(16.dp))
    }
}

/** Resumo do título escolhido no formulário de aplicação. */
@Composable
fun ResumoTituloAplicacao(nome: String, taxa: String, detalhe: String? = null) {
    val forma = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SITE_CARD_BG, forma)
            .border(1.dp, SITE_CARD_BORDER, forma)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(nome, style = SiteBodyStrong)
        Text(taxa, style = SiteNumberLg, color = SITE_GREEN_400)
        if (detalhe != null) {
            Text(detalhe, style = SiteMicro, color = SITE_MUTED)
        }
    }
}
