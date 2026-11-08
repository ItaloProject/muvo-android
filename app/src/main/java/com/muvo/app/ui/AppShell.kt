package com.muvo.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (tab) {
                Tab.Inicio -> HomeScreen(api, name)
                Tab.Plano -> PlanoScreen(api)
                Tab.Investir -> PlaceholderScreen("Investir")
                Tab.Metas -> PlaceholderScreen("Metas")
                Tab.Videos -> VideosScreen()
                Tab.Mais -> MoreScreen(name, onLogout, onOpenVideos = { tab = Tab.Videos })
            }
        }
    }
}

private fun iconFor(tab: Tab) = when (tab) {
    Tab.Inicio -> Icons.Filled.Home
    Tab.Plano -> Icons.Filled.DateRange
    Tab.Investir -> Icons.Filled.TrendingUp
    Tab.Metas -> Icons.Filled.Star
    Tab.Mais -> Icons.Filled.AccountCircle
    Tab.Videos -> Icons.Filled.AccountCircle
}
