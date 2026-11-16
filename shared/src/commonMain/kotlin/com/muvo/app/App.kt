package com.muvo.app

import com.muvo.app.plataforma.DispatcherIO

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.network.ktor3.KtorNetworkFetcherFactory
import com.muvo.app.data.MuvoApi
import com.muvo.app.plataforma.Armazenamento
import com.muvo.app.ui.AppShell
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
    val api = remember { MuvoApi(Armazenamento("muvo")) }
    MuvoTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            MuvoApp(api)
        }
    }
}

@Composable
fun MuvoApp(api: MuvoApi) {
    var screen by remember { mutableStateOf<Screen>(Screen.Checking) }

    // Ao abrir o app, confere se a sessão salva ainda vale.
    LaunchedEffect(Unit) {
        val name = withContext(DispatcherIO) {
            runCatching { api.currentUserName() }.getOrNull()
        }
        screen = if (name != null) Screen.Home(name) else Screen.Login
    }

    when (val current = screen) {
        Screen.Checking -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        Screen.Login -> LoginScreen(api) { name -> screen = Screen.Home(name) }
        is Screen.Home -> AppShell(api, current.name) {
            api.logout()
            screen = Screen.Login
        }
    }
}
