package com.muvo.app

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import coil.ImageLoader
import coil.decode.GifDecoder
import com.muvo.app.data.MuvoApi
import com.muvo.app.ui.AppShell
import com.muvo.app.ui.LoginScreen
import com.muvo.app.ui.SplashLoading
import com.muvo.app.ui.theme.MuvoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    /** Sobe a cada intent do ROBO (bolha / notificação) para o Compose reagir. */
    var roboIntentTick = mutableIntStateOf(0)
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configura Coil com suporte a GIF animado
        val imageLoader = ImageLoader.Builder(this)
            .components { add(GifDecoder.Factory()) }
            .build()
        coil.Coil.setImageLoader(imageLoader)

        setContent {
            MuvoTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    MuvoApp(MuvoApi(applicationContext))
                }
            }
        }
        if (intent?.getBooleanExtra(com.muvo.app.robo.RoboOverlayService.EXTRA_OPEN_ROBO, false) == true) {
            roboIntentTick.intValue += 1
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        roboIntentTick.intValue += 1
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

    LaunchedEffect(Unit) {
        val name = withContext(Dispatchers.IO) {
            runCatching { api.currentUserName() }.getOrNull()
        }
        screen = if (name != null) Screen.Home(name) else Screen.Login
    }

    Crossfade(targetState = screen, label = "screen-transition") { current ->
        when (current) {
            Screen.Checking -> SplashLoading()
            Screen.Login -> LoginScreen(api) { name -> screen = Screen.Home(name) }
            is Screen.Home -> AppShell(api, current.name) {
                api.logout()
                screen = Screen.Login
            }
        }
    }
}
