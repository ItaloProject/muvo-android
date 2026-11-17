package com.muvo.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.PRODUTOS_ASSINATURA
import com.muvo.app.data.confirmarCompraPlay
import com.muvo.app.data.continuarGratis
import com.muvo.app.plataforma.DispatcherIO
import com.muvo.app.plataforma.PlanoDaLoja
import com.muvo.app.plataforma.ResultadoCompra
import com.muvo.app.plataforma.comprarPlano
import com.muvo.app.plataforma.comprasAtivasDaLoja
import com.muvo.app.plataforma.lojaDisponivel
import com.muvo.app.plataforma.planosDaLoja
import com.muvo.app.recursos.Res
import com.muvo.app.recursos.muvo_lockup_dark
import com.muvo.app.tempo.LocalDate
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource

/**
 * Tela de bloqueio: o teste grátis acabou ou a assinatura venceu. Os dados continuam guardados.
 * Quem está num aparelho com a Google Play assina aqui, pelo Google Play Billing (preço e cobrança são da loja).
 * Não há link de pagamento por fora: a política da Google Play não permite dentro do app.
 */
@Composable
fun AssinaturaExpiradaScreen(
    api: MuvoApi,
    nome: String,
    teste: Boolean,
    loginGoogle: Boolean,
    /** Quando os dados de uma conta de teste sem assinatura são apagados (aaaa-mm-dd...), se houver. */
    dataExclusao: String? = null,
    /** Identificador da conta para a compra; sem ele (ou sem o servidor pronto) não há botão de assinar. */
    billingAccountId: String? = null,
    billingDisponivel: Boolean = false,
    /** A compra foi confirmada pelo servidor: o app relê a conta e sai da tela de bloqueio. */
    onAssinou: () -> Unit = {},
    onSair: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var excluindo by remember { mutableStateOf(false) }
    var planos by remember { mutableStateOf<List<PlanoDaLoja>>(emptyList()) }
    var ocupado by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<String?>(null) }
    val podeComprar = lojaDisponivel() && billingDisponivel && !billingAccountId.isNullOrBlank()

    LaunchedEffect(podeComprar) {
        if (podeComprar) planos = planosDaLoja(PRODUTOS_ASSINATURA)
    }

    /** Manda a compra ao servidor, que confere no Google. Só o servidor libera o acesso. */
    suspend fun confirmar(compra: ResultadoCompra.Ok): Boolean {
        val r = withContext(DispatcherIO) { runCatching { api.confirmarCompraPlay(compra.purchaseToken, compra.produtoId) } }
        r.onFailure { aviso = it.message ?: "Não foi possível confirmar a compra. Tente de novo." }
        return r.isSuccess
    }

    Column(
        modifier = Modifier.fillMaxSize().siteBackground().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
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
                append(if (teste) "Os 3 dias de teste acabaram. " else "Seu acesso pago expirou. ")
                append("Você pode continuar no Muvo Grátis (com limites) ou assinar.")
                val dia = dataExclusao?.take(10)?.let { runCatching { LocalDate.parse(it).formatBr() }.getOrNull() }
                if (teste && dia != null) append(" Se não continuar, os dados ficam guardados até $dia.")
            },
            style = SiteBody,
            color = SITE_MUTED,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        )

        Button(
            enabled = !ocupado,
            onClick = {
                scope.launch {
                    ocupado = true
                    aviso = null
                    val ok = withContext(DispatcherIO) {
                        runCatching { api.continuarGratis() }.onFailure {
                            aviso = it.message ?: "Não foi possível ativar o plano grátis."
                        }.isSuccess
                    }
                    if (ok) onAssinou()
                    ocupado = false
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp).height(52.dp),
        ) { Text(if (ocupado) "Ativando…" else "Continuar grátis (com limites)") }

        Text(
            "Grátis permanente: planejamento e investimentos básicos. Bot e IA ficam nos planos pagos.",
            style = SiteSub,
            color = SITE_MUTED,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )

        if (podeComprar) {
            planos.forEach { plano ->
                Button(
                    enabled = !ocupado,
                    onClick = {
                        scope.launch {
                            ocupado = true
                            aviso = null
                            when (val r = comprarPlano(plano.produtoId, billingAccountId.orEmpty())) {
                                is ResultadoCompra.Ok -> if (confirmar(r)) onAssinou()
                                ResultadoCompra.Cancelada -> Unit
                                ResultadoCompra.Pendente -> aviso = "Seu pagamento está em análise. Assim que for aprovado, o acesso é liberado."
                                is ResultadoCompra.Erro -> aviso = r.mensagem
                            }
                            ocupado = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp).height(52.dp),
                ) { Text("${plano.titulo} · ${plano.preco}/mês") }
            }
            OutlinedButton(
                enabled = !ocupado,
                onClick = {
                    scope.launch {
                        ocupado = true
                        aviso = null
                        val ativas = comprasAtivasDaLoja()
                        if (ativas.isEmpty()) {
                            aviso = "Não encontramos assinatura ativa nesta conta Google."
                        } else {
                            var liberou = false
                            for (compra in ativas) if (confirmar(compra)) liberou = true
                            if (liberou) onAssinou()
                        }
                        ocupado = false
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(48.dp),
            ) { Text("Restaurar compra") }
        }

        aviso?.let { Text(it, style = SiteSub, color = SITE_DESTRUCTIVE, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) }

        OutlinedButton(onClick = onSair, modifier = Modifier.fillMaxWidth().padding(top = 24.dp).height(48.dp)) { Text("Sair") }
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
    Surface(color = Color(0x1A10B981), modifier = Modifier.fillMaxWidth()) {
        Text(
            if (dias <= 1) "Último dia do seu teste grátis" else "Teste grátis: faltam $dias dias",
            style = SiteSub,
            color = Color(0xFF34D399),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(vertical = 6.dp),
        )
    }
}
