package com.muvo.app.robo

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/**
 * Voz do Muvo no modo Live (TextToSpeech em pt-BR):
 * fala a resposta em voz alta e, ao terminar, avisa na main thread para reabrir a escuta.
 */
class RoboSpeaker(context: Context) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val seq = AtomicInteger(0)
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: String? = null
    private var pendingDone: (() -> Unit)? = null
    @Volatile private var activeId: String? = null
    private var onDone: (() -> Unit)? = null
    private var watchdog: Runnable? = null

    init {
        tts = TextToSpeech(appContext, this)
    }

    override fun onInit(status: Int) {
        main.post {
            if (status != TextToSpeech.SUCCESS) {
                Log.w(TAG, "TTS init failed: $status")
                val cb = pendingDone
                pending = null
                pendingDone = null
                cb?.invoke()
                return@post
            }
            val engine = tts ?: return@post
            val locale = Locale("pt", "BR")
            val avail = engine.isLanguageAvailable(locale)
            if (avail == TextToSpeech.LANG_AVAILABLE ||
                avail == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
                avail == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE
            ) {
                engine.language = locale
            } else {
                engine.language = Locale.getDefault()
            }
            engine.setSpeechRate(1.05f)
            engine.setPitch(1.0f)
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) = Unit
                override fun onDone(id: String?) {
                    finish(id)
                }
                override fun onError(id: String?) {
                    finish(id)
                }
                @Deprecated("Deprecated in Java")
                override fun onError(id: String?, errorCode: Int) {
                    finish(id)
                }
            })
            ready = true
            val queued = pending
            val queuedCb = pendingDone
            pending = null
            pendingDone = null
            if (queued != null) {
                speakNow(queued, queuedCb ?: {})
            }
        }
    }

    /** Fala [raw] (markdown removido) e chama [done] na main thread ao terminar ou falhar. */
    fun speak(raw: String, done: () -> Unit = {}) {
        val text = textoParaFalar(raw)
        if (text.isBlank()) {
            main.post(done)
            return
        }
        main.post {
            cancelWatchdog()
            if (!ready) {
                pending = text
                pendingDone = done
                return@post
            }
            speakNow(text, done)
        }
    }

    private fun speakNow(text: String, done: () -> Unit) {
        val engine = tts ?: run {
            done()
            return
        }
        val id = "muvo_live_${seq.incrementAndGet()}"
        activeId = id
        onDone = done
        val moneyCount = Regex("""R\$""").findAll(text).count()
        val timeoutMs = (text.length * 130L + moneyCount * 3_200L).coerceIn(12_000L, 65_000L)
        val guard = Runnable {
            Log.w(TAG, "TTS watchdog fired for $id")
            finish(id)
        }
        watchdog = guard
        main.postDelayed(guard, timeoutMs)

        val rc = runCatching {
            engine.stop()
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
        }.onFailure {
            Log.w(TAG, "TTS speak failed", it)
        }.getOrDefault(TextToSpeech.ERROR)

        if (rc != TextToSpeech.SUCCESS) {
            Log.w(TAG, "TTS speak returned error=$rc")
            finish(id)
        }
    }

    private fun finish(id: String?) {
        main.post {
            if (id != null && activeId != id) return@post
            cancelWatchdog()
            activeId = null
            val cb = onDone
            onDone = null
            cb?.invoke()
        }
    }

    private fun cancelWatchdog() {
        watchdog?.let { main.removeCallbacks(it) }
        watchdog = null
    }

    fun stop() {
        main.post {
            cancelWatchdog()
            activeId = null
            onDone = null
            pending = null
            pendingDone = null
            runCatching { tts?.stop() }
        }
    }

    fun shutdown() {
        cancelWatchdog()
        activeId = null
        onDone = null
        pending = null
        pendingDone = null
        runCatching { tts?.stop() }
        runCatching { tts?.shutdown() }
        tts = null
        ready = false
    }

    companion object {
        private const val TAG = "RoboSpeaker"
        private const val MAX_SPEAK_CHARS = 650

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
                    t.startsWith("- ") || t.startsWith("• ") || t.startsWith("* ") -> t.substring(2).trim() + "."
                    t.matches(Regex("""^\d+[.)]\s+.*""")) -> t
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
