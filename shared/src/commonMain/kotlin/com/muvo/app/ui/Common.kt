package com.muvo.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * Tela de carregamento única do MUVO (rato correndo) — espelho do `SplashScreen` do site.
 * No KMP usa a folha de sprites [CarregandoRato] (funciona em Android, iOS e Desktop).
 */
@Composable
fun SplashLoading() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CarregandoRato()
    }
}

/** Espaço provisório para as abas que ainda estão sendo construídas. */
@Composable
fun PlaceholderScreen(title: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("$title: em construção", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
