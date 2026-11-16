package com.muvo.app

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.muvo.app.data.MuvoApi
import com.muvo.app.plataforma.Armazenamento
import com.muvo.app.plataforma.PlataformaAndroid
import com.muvo.app.ui.AppShell
import com.muvo.app.ui.LoginScreen
import com.muvo.app.ui.theme.MuvoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.LaunchedEffect

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PlataformaAndroid.iniciar(applicationContext)
        setContent {
            MuvoTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    MuvoApp(MuvoApi(Armazenamento("muvo")))
                }
            }
        }
    }
}

private sealed class Screen {
    data object Checking : Screen()
    data object Login : Screen()
    data class Home(val name: String) : Screen()
}

@Composable
fun MuvoApp(api: MuvoApi) {
    var screen by remember { mutableStateOf<Screen>(Screen.Checking) }

    // Ao abrir o app, confere se a sessão salva ainda vale.
    LaunchedEffect(Unit) {
        val name = withContext(Dispatchers.IO) {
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
