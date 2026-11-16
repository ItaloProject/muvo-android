package com.muvo.app

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

/**
 * Janela de conferência: o mesmo app (`MuvoRoot`) com o tamanho de um celular.
 * Serve para ver o visual no computador. Teclado, área do notch e a folha de compartilhar são coisas
 * do aparelho e não aparecem aqui.
 */
fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Muvo (desktop)",
        state = rememberWindowState(width = 412.dp, height = 880.dp),
    ) {
        MuvoRoot()
    }
}
