package com.muvo.app.ui

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.muvo.app.data.MuvoApi

/** As cinco abas da navegação inferior, na mesma ordem do site. */
enum class Tab(val label: String) {
    Inicio("Início"),
    Plano("Plano"),
    Investir("Investir"),
    Metas("Metas"),
    Mais("Mais"),
    /** Fora da barra inferior: aberta pela aba Mais. */
    Videos("Vídeos"),
}

@Composable
fun AppShell(api: MuvoApi, name: String, onLogout: () -> Unit) {
    var tab by remember { mutableStateOf(Tab.Inicio) }
    var botOpen by remember { mutableStateOf(false) }
    var parcelamentosOpen by remember { mutableStateOf(false) }
    var avisosOpen by remember { mutableStateOf(false) }

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface) {
                Tab.entries.filter { it != Tab.Videos }.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = { Icon(iconFor(item), contentDescription = item.label) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { botOpen = true }) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Assistente")
            }
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (tab) {
                Tab.Inicio -> HomeScreen(api, name)
                Tab.Plano -> PlanoScreen(api)
                Tab.Investir -> InvestirScreen(api)
                Tab.Metas -> MetasScreen(api)
                Tab.Videos -> VideosScreen()
                Tab.Mais -> MoreScreen(api, name, onLogout, onOpenVideos = { tab = Tab.Videos }, onOpenParcelamentos = { parcelamentosOpen = true }, onOpenAvisos = { avisosOpen = true })
            }
        }
    }

    if (avisosOpen) {
        Dialog(
            onDismissRequest = { avisosOpen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = androidx.compose.material3.MaterialTheme.colorScheme.background) {
                AvisosScreen(api = api, onClose = { avisosOpen = false })
            }
        }
    }

    if (parcelamentosOpen) {
        Dialog(
            onDismissRequest = { parcelamentosOpen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = androidx.compose.material3.MaterialTheme.colorScheme.background) {
                ParcelamentosScreen(api = api, onClose = { parcelamentosOpen = false })
            }
        }
    }

    if (botOpen) {
        Dialog(
            onDismissRequest = { botOpen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = androidx.compose.material3.MaterialTheme.colorScheme.background) {
                BotScreen(
                    api = api,
                    tela = tab.label,
                    onClose = { botOpen = false },
                    onOpenInvestir = {
                        botOpen = false
                        tab = Tab.Investir
                    },
                )
            }
        }
    }
}

private fun iconFor(tab: Tab) = when (tab) {
    Tab.Inicio -> Icons.Filled.Home
    Tab.Plano -> Icons.Filled.DateRange
    Tab.Investir -> Icons.Filled.ShoppingCart
    Tab.Metas -> Icons.Filled.Star
    Tab.Mais -> Icons.Filled.AccountCircle
    Tab.Videos -> Icons.Filled.AccountCircle
}
