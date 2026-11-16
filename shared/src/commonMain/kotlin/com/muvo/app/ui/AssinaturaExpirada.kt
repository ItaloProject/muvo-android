package com.muvo.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.muvo.app.data.MuvoApi
import com.muvo.app.recursos.Res
import com.muvo.app.recursos.muvo_lockup_dark
import org.jetbrains.compose.resources.painterResource

/**
 * Tela de bloqueio: o teste grátis acabou ou a assinatura venceu. Os dados continuam guardados.
 * Não há botão de pagamento aqui de propósito: na Google Play, assinatura de conteúdo digital dentro do app
 * precisa passar pelo Google Play Billing, que ainda não foi ligado. Quando for, o botão "Assinar" entra aqui.
 */
@Composable
fun AssinaturaExpiradaScreen(
    api: MuvoApi,
    nome: String,
    teste: Boolean,
    loginGoogle: Boolean,
    /** Quando os dados de uma conta de teste sem assinatura são apagados (aaaa-mm-dd...), se houver. */
    dataExclusao: String? = null,
    onSair: () -> Unit,
) {
    var excluindo by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().siteBackground().padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(Res.drawable.muvo_lockup_dark),
            contentDescription = "MUVO",
            modifier = Modifier.height(48.dp),
        )
        Text(
            if (teste) "Seu teste grátis terminou" else "Assinatura necessária",
            style = SiteHeading,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
        )
        Text(
            buildString {
                append("Olá")
                if (nome.isNotBlank()) append(", $nome")
                append(". ")
                append(if (teste) "Os 3 dias de teste acabaram. " else "Seu acesso expirou. ")
                val dia = dataExclusao?.take(10)?.let { runCatching { com.muvo.app.tempo.LocalDate.parse(it).formatBr() }.getOrNull() }
                append(if (teste && dia != null) "Seus dados ficam guardados até $dia; depois disso são apagados." else "Seus dados continuam guardados.")
            },
            style = SiteBody,
            color = SITE_MUTED,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        )
        OutlinedButton(onClick = onSair, modifier = Modifier.fillMaxWidth().padding(top = 32.dp).height(48.dp)) { Text("Sair") }
        OutlinedButton(onClick = { excluindo = true }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(48.dp)) {
            Text("Excluir minha conta", color = SITE_DESTRUCTIVE)
        }
    }

    if (excluindo) {
        ExcluirContaSheet(api = api, loginGoogle = loginGoogle, onExcluida = onSair, onDismiss = { excluindo = false })
    }
}

/** Faixa fina no topo enquanto o teste grátis vale: lembra quantos dias faltam. */
@Composable
fun FaixaTeste(dias: Int) {
    androidx.compose.material3.Surface(color = androidx.compose.ui.graphics.Color(0x1A10B981), modifier = Modifier.fillMaxWidth()) {
        Text(
            if (dias <= 1) "Último dia do seu teste grátis" else "Teste grátis: faltam $dias dias",
            style = SiteSub,
            color = androidx.compose.ui.graphics.Color(0xFF34D399),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(vertical = 6.dp),
        )
    }
}
