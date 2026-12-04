package com.muvo.app.robo

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/**
 * Voz do Muvo (TextToSpeech em pt-BR, voz masculina quando o aparelho tiver):
 * fala a resposta em voz alta, por frases, e avisa na main thread ao terminar.
 *
 * A voz vive no processo (veja [RoboVoice]) e não no painel: minimizar o chat não interrompe a fala.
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
    @Volatile private var lastChunkId: String? = null
    private var onDone: (() -> Unit)? = null
    private var watchdog: Runnable? = null
    private var voiceKnownMale = false
    private var chosenVoice: Voice? = null

    init {
        tts = TextToSpeech(appContext, this)
    }

    /** True enquanto uma fala está em andamento (ou esperando o motor de voz ficar pronto). */
    fun isSpeaking(): Boolean = activeId != null || pending != null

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
            configureVoice(engine)
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) = Unit
                override fun onDone(id: String?) {
                    if (id != null && id == lastChunkId) finish(baseId(id))
                }
                override fun onError(id: String?) {
                    if (id != null && id == lastChunkId) finish(baseId(id))
                }
                @Deprecated("Deprecated in Java")
                override fun onError(id: String?, errorCode: Int) {
                    if (id != null && id == lastChunkId) finish(baseId(id))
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

    private fun configureVoice(engine: TextToSpeech) {
        val locale = Locale("pt", "BR")
        val avail = engine.isLanguageAvailable(locale)
        val ptDisponivel = avail == TextToSpeech.LANG_AVAILABLE ||
            avail == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
            avail == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE
        if (ptDisponivel) engine.language = locale else engine.language = Locale.getDefault()

        voiceKnownMale = false
        if (ptDisponivel) {
            val escolhida = runCatching { pickMaleVoice(engine) }.getOrNull()
            if (escolhida != null) {
                val ok = runCatching { engine.setVoice(escolhida) }.getOrDefault(TextToSpeech.ERROR)
                voiceKnownMale = ok == TextToSpeech.SUCCESS && ehVozMasculina(escolhida.name)
                Log.i(TAG, "TTS voice=${escolhida.name} male=$voiceKnownMale ok=$ok")
            }
        }
        chosenVoice = runCatching { engine.voice }.getOrNull()
        Log.i(TAG, "TTS effective voice=${chosenVoice?.name} locale=${chosenVoice?.locale} male=$voiceKnownMale")
        applyProsody(engine)
    }

    /** Voz masculina conhecida fala natural sem mexer em tom/velocidade; sem ela, só um leve abaixamento de tom. */
    private fun applyProsody(engine: TextToSpeech) {
        engine.setSpeechRate(1.0f)
        engine.setPitch(if (voiceKnownMale) 1.0f else PITCH_FALLBACK)
    }

    /** Reaplica a voz escolhida: alguns motores voltam à voz padrão ao trocar de idioma/engine em segundo plano. */
    private fun ensureVoice(engine: TextToSpeech) {
        val alvo = chosenVoice ?: return
        val atual = runCatching { engine.voice }.getOrNull()
        if (atual?.name != alvo.name) {
            runCatching { engine.setVoice(alvo) }
            applyProsody(engine)
        }
    }

    private fun pickMaleVoice(engine: TextToSpeech): Voice? {
        val todas = engine.voices.orEmpty()
        val pt = todas.filter { v ->
            v.locale.language == "pt" &&
                (v.locale.country.equals("BR", ignoreCase = true) || v.locale.country.isEmpty()) &&
                !v.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
        }
        pt.forEach { Log.i(TAG, "pt voice: ${it.name} q=${it.quality} net=${it.isNetworkConnectionRequired}") }
        if (pt.isEmpty()) return null
        return pt.maxByOrNull { v -> pontuarVoz(v.name, v.quality, v.isNetworkConnectionRequired) }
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

    /** Troca quem recebe o aviso de fim da fala atual (ex.: painel reaberto durante a fala). */
    fun rebind(done: () -> Unit) {
        main.post {
            if (activeId != null || pending != null) {
                if (pending != null) pendingDone = done else onDone = done
            } else {
                done()
            }
        }
    }

    private fun speakNow(text: String, done: () -> Unit) {
        val engine = tts ?: run {
            done()
            return
        }
        val base = "muvo_live_${seq.incrementAndGet()}"
        val chunks = dividirEmFrases(text)
        val lastId = "$base#${chunks.lastIndex}"
        activeId = base
        lastChunkId = lastId
        onDone = done

        val moneyCount = Regex("""\breais\b""").findAll(text).count()
        val timeoutMs = (text.length * 130L + moneyCount * 1_500L + chunks.size * 250L).coerceIn(12_000L, 90_000L)
        val guard = Runnable {
            Log.w(TAG, "TTS watchdog fired for $base")
            runCatching { engine.stop() }
            finish(base)
        }
        watchdog = guard
        main.postDelayed(guard, timeoutMs)

        runCatching { engine.stop() }
        ensureVoice(engine)
        var rc = TextToSpeech.SUCCESS
        chunks.forEachIndexed { i, chunk ->
            if (rc != TextToSpeech.SUCCESS) return@forEachIndexed
            val mode = if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            rc = runCatching { engine.speak(chunk, mode, null, "$base#$i") }
                .onFailure { Log.w(TAG, "TTS speak failed", it) }
                .getOrDefault(TextToSpeech.ERROR)
            if (rc == TextToSpeech.SUCCESS && i < chunks.lastIndex) {
                runCatching { engine.playSilentUtterance(PAUSA_ENTRE_FRASES_MS, TextToSpeech.QUEUE_ADD, "$base#p$i") }
            }
        }
        if (rc != TextToSpeech.SUCCESS) {
            Log.w(TAG, "TTS speak returned error=$rc")
            runCatching { engine.stop() }
            finish(base)
        }
    }

    private fun baseId(id: String?): String? = id?.substringBefore('#')

    private fun finish(base: String?) {
        main.post {
            if (base != null && activeId != base) return@post
            cancelWatchdog()
            activeId = null
            lastChunkId = null
            val cb = onDone
            onDone = null
            cb?.invoke()
        }
    }

    private fun cancelWatchdog() {
        watchdog?.let { main.removeCallbacks(it) }
        watchdog = null
    }

    /** Interrompe a fala sem avisar ninguém (o usuário pediu para parar ou fechou o Muvo). */
    fun stop() {
        main.post {
            cancelWatchdog()
            activeId = null
            lastChunkId = null
            onDone = null
            pending = null
            pendingDone = null
            runCatching { tts?.stop() }
        }
    }

    fun shutdown() {
        cancelWatchdog()
        activeId = null
        lastChunkId = null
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
        private const val MAX_SPEAK_CHARS = 800
        private const val MAX_CHUNK_CHARS = 170
        private const val PAUSA_ENTRE_FRASES_MS = 140L

        private const val PITCH_FALLBACK = 0.92f

        /** Voz masculina pt-BR preferida (Google TTS ptd, ~151 Hz no Redmi; pte é feminina ~253 Hz). */
        const val VOZ_PREFERIDA = "pt-br-x-ptd-local"

        /** Vozes pt-BR sabidamente femininas: Google "pte" e "afs", ou marcadas como female. */
        private val FEMALE_HINTS = listOf("female", "-afs-", "-pte-", "smtf")

        /** Voz masculina conhecida: ptd (Google pt-BR) ou nome que indique male (ex.: Samsung "SMTm"). */
        fun ehVozMasculina(name: String): Boolean {
            val n = name.lowercase(Locale.ROOT)
            if (FEMALE_HINTS.any { n.contains(it) }) return false
            return n.contains("-ptd-") || n.contains("male") || n.contains("smtm")
        }

        /** Ranking das vozes pt-BR: ptd-local primeiro, depois masculinas conhecidas, nunca as femininas. */
        fun pontuarVoz(name: String, quality: Int, network: Boolean): Int {
            val n = name.lowercase(Locale.ROOT)
            var score = 0
            if (n == VOZ_PREFERIDA) score += 10_000
            if (ehVozMasculina(n)) score += 1_000
            if (FEMALE_HINTS.any { n.contains(it) }) score -= 5_000
            score += quality
            // Voz instalada no aparelho não depende de internet nem engasga no meio da frase.
            if (!network) score += 50
            return score
        }

        private val EMOJI_E_SIMBOLOS = Regex("""[\p{So}\p{Cs}\u200d\ufe0f\u20e3]""")
        private val DINHEIRO = Regex("""R\$\s?(\d{1,3}(?:\.\d{3})+|\d+)(?:,(\d{2}))?""")
        private val PERCENTUAL = Regex("""(\d+(?:,\d+)?)\s?%""")

        /** Divide em frases curtas: a voz respira entre elas e soa menos robótica que um texto corrido. */
        fun dividirEmFrases(text: String): List<String> {
            val frases = Regex("""[^.!?;:]+[.!?;:]?""").findAll(text).map { it.value.trim() }.filter { it.isNotEmpty() }.toList()
            val saida = ArrayList<String>()
            var atual = StringBuilder()
            fun fechar() {
                if (atual.isNotEmpty()) saida.add(atual.toString().trim())
                atual = StringBuilder()
            }
            frases.forEach { f ->
                if (f.length > MAX_CHUNK_CHARS) {
                    fechar()
                    var resto = f
                    while (resto.length > MAX_CHUNK_CHARS) {
                        val corte = resto.lastIndexOf(' ', MAX_CHUNK_CHARS).takeIf { it > 40 } ?: MAX_CHUNK_CHARS
                        saida.add(resto.substring(0, corte).trim())
                        resto = resto.substring(corte).trim()
                    }
                    if (resto.isNotEmpty()) saida.add(resto)
                } else if (atual.length + f.length + 1 > MAX_CHUNK_CHARS) {
                    fechar()
                    atual.append(f)
                } else {
                    if (atual.isNotEmpty()) atual.append(' ')
                    atual.append(f)
                }
            }
            fechar()
            return saida.ifEmpty { listOf(text) }
        }

        /** Tira formatação de chat e escreve valores como se falam ("5,59" vira "5 reais e 59 centavos"). */
        fun textoParaFalar(raw: String): String {
            var text = raw
                .replace("**", "")
                .replace("__", "")
                .replace("`", "")
                .replace("a.a.", "ao ano")
                .replace("a.m.", "ao mês")
            text = text.lines().joinToString(" ") { line ->
                val t = line.trim()
                when {
                    t.startsWith("#") -> t.trimStart('#').trim()
                    t.startsWith("- ") || t.startsWith("• ") || t.startsWith("* ") -> t.substring(2).trim().trimEnd('.', ':', ';') + "."
                    else -> t
                }
            }
            text = EMOJI_E_SIMBOLOS.replace(text, "")
            text = DINHEIRO.replace(text) { m ->
                val inteiro = m.groupValues[1].replace(".", "")
                val centavos = m.groupValues[2]
                val reais = if (inteiro == "1") "1 real" else "$inteiro reais"
                when {
                    centavos.isEmpty() || centavos == "00" -> reais
                    centavos == "01" -> "$reais e 1 centavo"
                    else -> "$reais e ${centavos.trimStart('0')} centavos"
                }
            }
            text = PERCENTUAL.replace(text) { "${it.groupValues[1]} por cento" }
            text = text
                .replace(Regex("""\bFIIs?\b"""), "fundos imobiliários")
                .replace(" · ", ", ")
                .replace("→", ", ")
                .replace("R$", "reais")
                .replace(Regex("""\s+"""), " ")
                .trim()
            if (text.length > MAX_SPEAK_CHARS) {
                val cut = text.lastIndexOf(' ', MAX_SPEAK_CHARS).takeIf { it > 200 } ?: MAX_SPEAK_CHARS
                text = text.substring(0, cut).trim().trimEnd(':', ',', ';') + "."
            }
            return text
        }
    }
}

/**
 * Voz única do processo. Fica viva com o painel fechado, então minimizar o chat não corta a fala:
 * ela só para com [stop] (pedido de parar/fechar) ou quando o ROBO é encerrado ([release]).
 */
object RoboVoice {
    @Volatile private var speaker: RoboSpeaker? = null

    @Synchronized
    fun get(context: Context): RoboSpeaker =
        speaker ?: RoboSpeaker(context.applicationContext).also { speaker = it }

    fun isSpeaking(): Boolean = speaker?.isSpeaking() == true

    fun stop() {
        speaker?.stop()
    }

    @Synchronized
    fun release() {
        speaker?.shutdown()
        speaker = null
    }
}
