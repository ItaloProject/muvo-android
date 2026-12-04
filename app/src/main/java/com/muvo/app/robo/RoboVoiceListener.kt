package com.muvo.app.robo

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.util.Locale

/** Escuta um comando de voz em português. Deve rodar a partir de uma Activity em primeiro plano. */
class RoboVoiceListener(
    context: Context,
    private val onPartial: (String) -> Unit = {},
    private val onResult: (String) -> Unit,
    /** Mensagem pronta para o usuário e o código do SpeechRecognizer (ou [GENERIC]). */
    private val onError: (message: String, code: Int) -> Unit,
) {
    private val host = context
    private val main = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null

    val available: Boolean get() = SpeechRecognizer.isRecognitionAvailable(host)

    fun start() {
        stop()
        if (!available) {
            onError("Reconhecimento de voz indisponível neste aparelho. Use o texto.", GENERIC)
            return
        }
        main.post {
            try {
                val sr = SpeechRecognizer.createSpeechRecognizer(host)
                recognizer = sr
                sr.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) = Unit
                    override fun onBeginningOfSpeech() = Unit
                    override fun onRmsChanged(rmsdB: Float) = Unit
                    override fun onBufferReceived(buffer: ByteArray?) = Unit
                    override fun onEndOfSpeech() = Unit
                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                    override fun onPartialResults(partialResults: Bundle?) {
                        val text = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                        if (!text.isNullOrBlank()) main.post { onPartial(text) }
                    }
                    override fun onResults(results: Bundle?) {
                        val text = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        main.post {
                            if (text.isBlank()) onError("Não entendi. Toque no microfone e tente de novo.", SpeechRecognizer.ERROR_NO_MATCH)
                            else onResult(text)
                        }
                    }
                    override fun onError(error: Int) {
                        val message = humanError(error)
                        main.post { onError(message, error) }
                    }
                })
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale("pt", "BR").toLanguageTag())
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "pt-BR")
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, host.packageName)
                }
                sr.startListening(intent)
            } catch (t: Throwable) {
                onError("Não consegui iniciar o microfone. Use o campo de texto.", GENERIC)
            }
        }
    }

    fun stop() {
        val sr = recognizer
        recognizer = null
        main.post {
            runCatching { sr?.cancel() }
            runCatching { sr?.destroy() }
        }
    }

    private fun humanError(code: Int): String = when (code) {
        SpeechRecognizer.ERROR_AUDIO -> "Falha no microfone. Verifique a permissão de áudio."
        SpeechRecognizer.ERROR_CLIENT -> "A voz foi interrompida. Toque no microfone de novo."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permita o microfone para o Muvo."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "Sem rede para reconhecer a voz. Digite o comando."
        SpeechRecognizer.ERROR_NO_MATCH -> "Não entendi. Toque no microfone ou digite."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Reconhecedor ocupado. Espere um segundo."
        SpeechRecognizer.ERROR_SERVER -> "O serviço de voz falhou. Digite o comando."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Não ouvi nada. Toque no microfone e fale perto."
        else -> "Falha na voz ($code). Você pode digitar o comando."
    }

    companion object {
        const val GENERIC = -1

        /** Erros em que vale abrir o reconhecedor do sistema como plano B. */
        fun usarFallback(code: Int): Boolean = code == GENERIC ||
            code == SpeechRecognizer.ERROR_CLIENT ||
            code == SpeechRecognizer.ERROR_SERVER ||
            code == SpeechRecognizer.ERROR_AUDIO ||
            code == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
    }
}
