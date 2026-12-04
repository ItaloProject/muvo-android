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

    // --- Modo Live (estilo Gemini Live): conversa contínua por voz + visão em tempo real ---
    @Volatile var liveActive: Boolean = false
        private set
    @Volatile var liveState: String = "idle"
        private set

    /** O serviço usa isto para pulsar o anel do orbe enquanto o Live está ativo. */
    @Volatile var onLiveChanged: ((active: Boolean, state: String) -> Unit)? = null

    /** Última leitura OCR feita pelo serviço com o painel fechado (visão em tempo real do orbe). */
    @Volatile var latestReading: ScreenReading? = null
        private set
    @Volatile var latestReadingAtElapsed: Long = 0L
        private set

    /** True quando a tela atual é de banco: o serviço mostra o PiP (visível sobre bancos) no lugar do orbe. */
    @Volatile var bankMode: Boolean = false
        private set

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

    fun setLive(active: Boolean, state: String = "idle") {
        liveActive = active
        liveState = state
        onLiveChanged?.invoke(active, state)
    }

    fun setLatestReading(reading: ScreenReading) {
        latestReading = reading
        latestReadingAtElapsed = SystemClock.elapsedRealtime()
    }

    fun setBankMode(active: Boolean) {
        bankMode = active
    }

    /** Último quadro da tela (cópia que o chamador pode reciclar). */
    fun frame(): Bitmap? = frameProvider?.invoke(SystemClock.elapsedRealtime())

    fun clearChat() {
        chatHistory.clear()
    }

    /** Limpa apenas o estado da captura (mantém callbacks do serviço vivos). */
    fun clearCapture() {
        frameProvider = null
        sharing = false
        latestReading = null
        latestReadingAtElapsed = 0L
        bankMode = false
    }

    fun clear() {
        clearCapture()
        onPanelChanged = null
        onLiveChanged = null
        panelVisible = false
        liveActive = false
        liveState = "idle"
    }
}
