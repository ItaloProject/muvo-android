package com.muvo.app.robo

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

/**
 * Voz do Muvo no modo Live (TextToSpeech em pt-BR), no estilo Gemini Live:
 * a resposta do assistente é falada em voz alta e, ao terminar, a escuta reabre sozinha.
 */
class RoboSpeaker(context: Context) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: String? = null
    private var onDone: (() -> Unit)? = null

    init {
        tts = TextToSpeech(appContext, this)
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            Log.w(TAG, "TTS init failed: $status")
            onDone?.invoke()
            onDone = null
            return
        }
        val engine = tts ?: return
        val locale = Locale("pt", "BR")
        if (engine.isLanguageAvailable(locale) == TextToSpeech.LANG_AVAILABLE ||
            engine.isLanguageAvailable(locale) == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
            engine.isLanguageAvailable(locale) == TextToSpeech.LANG_MISSING_DATA
        ) {
            engine.language = locale
        } else {
            engine.language = Locale.getDefault()
        }
        engine.setSpeechRate(1.0f)
        engine.setPitch(1.0f)
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) = Unit
            override fun onDone(id: String?) {
                finish()
            }
            override fun onError(id: String?) {
                finish()
            }
            @Deprecated("Deprecated in Java")
            override fun onError(id: String?, errorCode: Int) {
                finish()
            }
        })
        ready = true
        pending?.let {
            pending = null
            speakNow(it, onDone ?: {})
            onDone = null
        }
    }

    /** Fala [raw] (markdown removido) e chama [done] ao terminar ou falhar. */
    fun speak(raw: String, done: () -> Unit = {}) {
        val text = textoParaFalar(raw)
        if (text.isBlank()) {
            done()
            return
        }
        onDone = done
        if (!ready) {
            pending = text
            return
        }
        speakNow(text, done)
    }

    private fun speakNow(text: String, done: () -> Unit) {
        val engine = tts ?: run { done(); return }
        onDone = done
        runCatching {
            engine.stop()
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "muvo_live")
        }.onFailure {
            Log.w(TAG, "TTS speak failed", it)
            finish()
        }
    }

    private fun finish() {
        val cb = onDone
        onDone = null
        cb?.invoke()
    }

    fun stop() {
        onDone = null
        pending = null
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
        ready = false
    }

    companion object {
        private const val TAG = "RoboSpeaker"
        private const val MAX_SPEAK_CHARS = 700

        /** Tira formatação de chat (**negrito**, listas, títulos) para soar natural em voz alta. */
        fun textoParaFalar(raw: String): String {
            var text = raw
                .replace("**", "")
                .replace("__", "")
                .replace("`", "")
            text = text.lines().joinToString(" ") { line ->
                val t = line.trim()
                when {
                    t.startsWith("#") -> t.trimStart('#').trim()
                    t.startsWith("- ") || t.startsWith("• ") || t.startsWith("* ") -> "item: " + t.substring(2).trim()
                    t.matches(Regex("""^\d+[.)]\s+.*""")) -> "item " + t
                    else -> t
                }
            }.replace(Regex("""\s+"""), " ").trim()
            if (text.length > MAX_SPEAK_CHARS) {
                val cut = text.lastIndexOf(' ', MAX_SPEAK_CHARS).takeIf { it > 200 } ?: MAX_SPEAK_CHARS
                text = text.substring(0, cut).trim().trimEnd(':', ',', ';') + "."
            }
            return text
        }
    }
}
