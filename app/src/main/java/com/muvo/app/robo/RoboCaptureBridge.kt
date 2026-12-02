package com.muvo.app.robo

import android.graphics.Bitmap
import android.os.SystemClock

/**
 * Ponte entre o serviço (que mantém a captura da tela) e o painel (UI).
 *
 * O painel aberto cobre a tela do app que o usuário estava vendo. Por isso ele tira o quadro ANTES
 * de aparecer e, enquanto está visível, o capturador descarta os quadros (seriam do próprio painel).
 */
object RoboCaptureBridge {
    @Volatile var sharing: Boolean = false
    @Volatile var panelVisible: Boolean = false
        private set
    @Volatile var frameProvider: ((limitMs: Long) -> Bitmap?)? = null

    /** O serviço usa isto para esconder a bolha enquanto o painel está aberto (ela cobria os botões). */
    @Volatile var onPanelChanged: ((visible: Boolean) -> Unit)? = null

    /** Histórico da conversa do ROBO mantido enquanto a sessão estiver ativa (sobrevive ida/volta do PiP). */
    val chatHistory: MutableList<Pair<String, String>> = mutableListOf()

    fun onPanelOpened() {
        if (panelVisible) return
        panelVisible = true
        onPanelChanged?.invoke(true)
    }

    fun onPanelClosed() {
        if (!panelVisible) return
        panelVisible = false
        onPanelChanged?.invoke(false)
    }

    /** Último quadro da tela (cópia que o chamador pode reciclar). */
    fun frame(): Bitmap? = frameProvider?.invoke(SystemClock.elapsedRealtime())

    fun clearChat() {
        chatHistory.clear()
    }

    fun clear() {
        frameProvider = null
        onPanelChanged = null
        panelVisible = false
        sharing = false
    }
}
