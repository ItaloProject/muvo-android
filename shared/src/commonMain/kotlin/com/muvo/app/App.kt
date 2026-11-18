package com.muvo.app

import com.muvo.app.plataforma.DispatcherIO

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import com.muvo.app.ui.CarregandoRato
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.network.ktor3.KtorNetworkFetcherFactory
import com.muvo.app.data.AccountInfo
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.accountInfo
import com.muvo.app.plataforma.ArmazenamentoSeguro
import com.muvo.app.ui.AppShell
import com.muvo.app.ui.AssinaturaExpiradaScreen
import com.muvo.app.ui.LoginScreen
import com.muvo.app.ui.theme.MuvoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private sealed class Screen {
    data object Checking : Screen()
    data object Login : Screen()
    data class Home(val name: String) : Screen()
}

/** Raiz do app, igual no Android e no iOS: tema, fundo e o fluxo entrada → telas. */
@Composable
fun MuvoRoot() {
    // Carrega imagens da internet (miniaturas de vídeo) com o Ktor, que já é a rede do app.
    setSingletonImageLoaderFactory { contexto ->
        ImageLoader.Builder(contexto)
            .components { add(KtorNetworkFetcherFactory()) }
            .build()
    }
    val api = remember { MuvoApi(ArmazenamentoSeguro("muvo")) }
    MuvoTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            MuvoApp(api)
        }
    }
}

@Composable
fun MuvoApp(api: MuvoApi) {
    var screen by remember { mutableStateOf<Screen>(Screen.Checking) }
    /** Dados da conta depois de entrar: teste grátis, assinatura e tipo de login. */
    var conta by remember { mutableStateOf<AccountInfo?>(null) }
    /** Teste acabou ou assinatura venceu: a tela de bloqueio assume. */
    var expirada by remember { mutableStateOf(false) }
    /** Sobe quando uma compra é confirmada: a conta é relida e a tela de bloqueio sai. */
    var recarregar by remember { mutableIntStateOf(0) }

    // Só ASSINATURA_EXPIRADA (não UPGRADE_REQUIRED do plano grátis) abre a tela de bloqueio.
    LaunchedEffect(api) { api.aoExpirarAssinatura = { expirada = true } }

    // Ao abrir o app, confere se a sessão salva ainda vale.
    LaunchedEffect(Unit) {
        val name = withContext(DispatcherIO) {
            runCatching { api.currentUserName() }.getOrNull()
        }
        screen = if (name != null) Screen.Home(name) else Screen.Login
    }

    // Depois de entrar, lê a situação da conta: mostra a faixa do teste ou o bloqueio.
    LaunchedEffect(screen, recarregar) {
        if (screen is Screen.Home) {
            val info = withContext(DispatcherIO) { runCatching { api.accountInfo() }.getOrNull() }
            conta = info
            if (info != null) expirada = !info.subscriptionActive
        }
    }

    fun sair() {
        api.logout()
        conta = null
        expirada = false
        screen = Screen.Login
    }

    when (val current = screen) {
        Screen.Checking -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CarregandoRato()
        }
        Screen.Login -> LoginScreen(api) { name -> screen = Screen.Home(name) }
        is Screen.Home ->
            if (expirada) {
                AssinaturaExpiradaScreen(
                    api = api,
                    nome = current.name,
                    teste = conta?.plan == "teste",
                    loginGoogle = conta?.loginGoogle == true,
                    dataExclusao = conta?.dataExclusao,
                    billingAccountId = conta?.billingAccountId,
                    billingDisponivel = conta?.billingDisponivel == true,
                    onAssinou = { recarregar++ },
                    onSair = ::sair,
                )
            } else {
                AppShell(
                    api,
                    current.name,
                    onLogout = ::sair,
                    diasDeTeste = if (conta?.trialActive == true) conta?.trialDaysLeft ?: 0 else 0,
                    botEnabled = conta?.botEnabled == true,
                )
            }
    }
}
