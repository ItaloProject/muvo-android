package com.muvo.app.robo

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Lição ensinada com o comando "Aprenda". */
data class Licao(
    val id: String,
    val pergunta: String,
    val resposta: String,
    val origem: String,
    val quando: Long,
)

/** Pergunta que o Muvo não soube responder (ou que falhou), registrada pelo depurador. */
data class SemResposta(
    val pergunta: String,
    val respostaServidor: String,
    val tipo: String,
    val modo: String,
    val banco: String?,
    val valoresNaTela: Int,
    val linhasOcr: List<String>,
    val vezes: Int,
    val primeiraVez: Long,
    val ultimaVez: Long,
)

/** Arquivo de conhecimento gerado para baixar/compartilhar. */
data class ConhecimentoExportado(
    val nome: String,
    val uri: Uri,
    val salvoEmDownloads: Boolean,
    val licoes: Int,
    val semResposta: Int,
)

/** Resultado de interpretar a frase "Aprenda ...". */
sealed interface Aprenda {
    data class Par(val pergunta: String, val resposta: String) : Aprenda
    data class SoResposta(val resposta: String) : Aprenda
    data object SemConteudo : Aprenda
}

/**
 * Memória própria do Muvo no aparelho: o que ele aprendeu com "Aprenda" e o que ele não soube responder.
 * Tudo fica local; o arquivo exportado é entregue só a quem o usuário escolher.
 */
object RoboKnowledge {
    private const val TAG = "RoboKnowledge"
    private const val FILE = "muvo_conhecimento.json"
    private const val MAX_LICOES = 500
    private const val MAX_SEM_RESPOSTA = 200

    private val lock = Any()
    private var loaded = false
    private val licoes = ArrayList<Licao>()
    private val semResposta = ArrayList<SemResposta>()

    private val STOPWORDS = setOf(
        "o", "a", "os", "as", "um", "uma", "de", "do", "da", "dos", "das", "que", "e", "eh", "em", "no", "na",
        "nos", "nas", "por", "para", "pra", "com", "me", "meu", "minha", "quero", "queria", "qual", "quais",
        "como", "sobre", "eu", "voce", "vc", "pode", "poderia", "fale", "falar", "explique", "explica", "diga",
        "dizer", "significa", "quer", "ser", "sao", "oque", "ai", "por favor", "favor", "muvo", "robo",
    )

    private val LEAD_IN = Regex("""(?i)^(?:que\s+)?(?:(?:quando|se)\s+(?:eu\s+)?(?:te\s+)?(?:perguntar|disser|falar|pedir)\s*:?\s*)?""")
    private val SEPARADOR = Regex("""\s*(?:=>|->|→|=|\||;)\s*|\s+(?:responda|responder|respondendo|a resposta [eé]|resposta)\s*:?\s+|\s+(?:significa|quer dizer)\s+""", RegexOption.IGNORE_CASE)
    private val DEFINICAO = Regex("""^(.{2,60}?)\s+(é|são|significa)\s+(.{6,})$""", RegexOption.IGNORE_CASE)

    // ---- Comando "Aprenda" -------------------------------------------------------------------

    /** Interpreta "Aprenda ..."; devolve null quando a frase não é esse comando. */
    fun interpretarAprenda(raw: String): Aprenda? {
        val m = Regex("""(?i)\baprenda\b""").find(raw) ?: return null
        if (m.range.first > 14) return null
        var resto = raw.substring(m.range.last + 1).trim().trimStart(':', ',', '-', '.', ' ')
        resto = LEAD_IN.replaceFirst(resto, "").trim()
        if (resto.isBlank()) return Aprenda.SemConteudo

        val sep = SEPARADOR.find(resto)
        if (sep != null) {
            val p = limpar(resto.substring(0, sep.range.first))
            val r = limpar(resto.substring(sep.range.last + 1))
            if (p.length >= 2 && r.length >= 3) return Aprenda.Par(p, r)
        }
        return if (limpar(resto).length >= 3) Aprenda.SoResposta(limpar(resto)) else Aprenda.SemConteudo
    }

    /** "CDB é um título..." sem pergunta pendente vira a lição "o que é CDB". */
    fun definicaoComoPar(resposta: String): Aprenda.Par? {
        val m = DEFINICAO.find(resposta) ?: return null
        val termo = limpar(m.groupValues[1])
        if (termo.isBlank()) return null
        return Aprenda.Par("o que é $termo", resposta)
    }

    private fun limpar(s: String): String =
        s.trim().trim('"', '\'', '“', '”', '«', '»').trim().trimEnd(',', ' ').replace(Regex("""\s+"""), " ")

    // ---- Lições -----------------------------------------------------------------------------

    fun aprender(context: Context, pergunta: String, resposta: String, origem: String): Licao = synchronized(lock) {
        carregar(context)
        val chave = tokens(pergunta)
        val existente = if (chave.isEmpty()) null else licoes.indexOfFirst { tokens(it.pergunta) == chave }
        val licao = Licao(
            id = "l" + System.currentTimeMillis().toString(36),
            pergunta = pergunta.trim(),
            resposta = resposta.trim(),
            origem = origem,
            quando = System.currentTimeMillis(),
        )
        if (existente != null && existente >= 0) licoes[existente] = licao else licoes.add(licao)
        while (licoes.size > MAX_LICOES) licoes.removeAt(0)
        removerSemResposta(pergunta)
        salvar(context)
        licao
    }

    /** Lição que responde a esta pergunta, se houver (compara as palavras que importam). */
    fun buscar(context: Context, pergunta: String): Licao? = synchronized(lock) {
        carregar(context)
        val q = tokens(pergunta)
        if (q.isEmpty()) return null
        var melhor: Licao? = null
        var melhorNota = 0.0
        licoes.forEach { l ->
            val t = tokens(l.pergunta)
            if (t.isEmpty()) return@forEach
            val inter = t.intersect(q).size
            if (inter == 0) return@forEach
            val jaccard = inter.toDouble() / t.union(q).size
            val contida = t.size >= 2 && inter == t.size && q.size <= t.size + 2
            val nota = if (contida) maxOf(jaccard, 0.8) else jaccard
            if ((nota >= 0.75) && nota > melhorNota) {
                melhor = l
                melhorNota = nota
            }
        }
        melhor
    }

    fun totalLicoes(context: Context): Int = synchronized(lock) { carregar(context); licoes.size }

    // ---- Depurador --------------------------------------------------------------------------

    /** Registra uma pergunta que o Muvo não respondeu (tipo "sem_resposta") ou que falhou ("erro"). */
    fun registrarSemResposta(
        context: Context,
        pergunta: String,
        respostaServidor: String,
        tipo: String,
        modo: String,
        leitura: ScreenReading?,
    ): Unit = synchronized(lock) {
        carregar(context)
        val p = pergunta.trim().take(400)
        if (p.isBlank()) return
        val agora = System.currentTimeMillis()
        val chave = tokens(p)
        val idx = semResposta.indexOfFirst { tokens(it.pergunta) == chave && it.tipo == tipo }
        val ocr = if (leitura != null && !leitura.isBlank) leitura.lines.take(15).map { it.take(80) } else emptyList()
        val novo = SemResposta(
            pergunta = p,
            respostaServidor = respostaServidor.replace(Regex("""\s+"""), " ").trim().take(240),
            tipo = tipo,
            modo = modo,
            banco = leitura?.bank,
            valoresNaTela = leitura?.values?.size ?: 0,
            linhasOcr = ocr,
            vezes = if (idx >= 0) semResposta[idx].vezes + 1 else 1,
            primeiraVez = if (idx >= 0) semResposta[idx].primeiraVez else agora,
            ultimaVez = agora,
        )
        if (idx >= 0) semResposta[idx] = novo else semResposta.add(novo)
        while (semResposta.size > MAX_SEM_RESPOSTA) semResposta.removeAt(0)
        salvar(context)
    }

    fun pendentes(context: Context): List<SemResposta> = synchronized(lock) {
        carregar(context)
        semResposta.filter { it.tipo == "sem_resposta" }.sortedByDescending { it.ultimaVez }
    }

    fun totalErros(context: Context): Int = synchronized(lock) {
        carregar(context)
        semResposta.count { it.tipo == "erro" }
    }

    /** Última pergunta sem resposta: "Aprenda: ..." sozinho ensina a resposta dela. */
    fun ultimaPendente(context: Context): SemResposta? = pendentes(context).firstOrNull()

    private fun removerSemResposta(pergunta: String) {
        val chave = tokens(pergunta)
        semResposta.removeAll { it.tipo == "sem_resposta" && tokens(it.pergunta) == chave }
    }

    /** Texto do depurador para o chat: o que ficou sem resposta e como ensinar. */
    fun resumoDepurador(context: Context): String {
        val lista = pendentes(context)
        val erros = totalErros(context)
        val total = totalLicoes(context)
        return buildString {
            append("**Depurador do Muvo**")
            append("\n\nLições aprendidas: **$total**. Perguntas sem resposta: **${lista.size}**")
            if (erros > 0) append(". Falhas de conexão: **$erros**")
            append(".")
            if (lista.isEmpty()) {
                append("\n\nNenhuma pergunta ficou sem resposta até agora.")
            } else {
                append("\n")
                lista.take(8).forEach {
                    val vezes = if (it.vezes > 1) " (${it.vezes}x)" else ""
                    append("\n- ${it.pergunta.take(90)}$vezes")
                }
                if (lista.size > 8) append("\n- e mais ${lista.size - 8} no arquivo.")
            }
            append("\n\nPara me ensinar, diga: **Aprenda, quando eu perguntar ... responda ...**")
            append(" Ou diga só **Aprenda** e a resposta para a última pergunta sem resposta.")
        }
    }

    // ---- Exportação -------------------------------------------------------------------------

    /** Gera o arquivo JSON de conhecimento (cache + pasta Downloads/Muvo) para baixar e enviar ao desenvolvedor. */
    fun exportar(context: Context): ConhecimentoExportado? {
        val app = context.applicationContext
        val (json, nl, ns) = synchronized(lock) {
            carregar(app)
            Triple(montarJson(), licoes.size, semResposta.size)
        }
        val nome = "muvo-conhecimento.json"
        val bytes = json.toByteArray(Charsets.UTF_8)
        return runCatching {
            val dir = File(app.cacheDir, "conhecimento").apply { mkdirs() }
            val arquivo = File(dir, nome)
            arquivo.writeBytes(bytes)
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", arquivo)
            ConhecimentoExportado(nome, uri, copiarParaDownloads(app, nome, bytes), nl, ns)
        }.onFailure { Log.w(TAG, "exportar falhou", it) }.getOrNull()
    }

    private fun copiarParaDownloads(context: Context, nome: String, bytes: ByteArray): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, nome)
                put(MediaStore.Downloads.MIME_TYPE, "application/json")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Muvo")
            }
            val resolver = context.contentResolver
            val existente = resolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Downloads._ID),
                "${MediaStore.Downloads.DISPLAY_NAME}=? AND ${MediaStore.Downloads.RELATIVE_PATH} LIKE ?",
                arrayOf(nome, Environment.DIRECTORY_DOWNLOADS + "/Muvo%"),
                null,
            )?.use { c ->
                if (c.moveToFirst()) {
                    ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, c.getLong(0))
                } else {
                    null
                }
            }
            val sobrescreveu = existente != null && runCatching {
                resolver.openOutputStream(existente, "wt")?.use { it.write(bytes) } != null
            }.getOrDefault(false)
            if (sobrescreveu) return@runCatching true
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
            resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: return@runCatching false
            true
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: return@runCatching false
            dir.mkdirs()
            File(dir, nome).writeBytes(bytes)
            false
        }
    }.getOrDefault(false)

    private fun montarJson(): String {
        val root = JSONObject()
            .put("formato", "muvo-conhecimento")
            .put("versao", 1)
            .put("geradoEm", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).format(Date()))
        root.put("licoes", JSONArray().also { arr -> licoes.forEach { arr.put(licaoJson(it)) } })
        root.put("semResposta", JSONArray().also { arr -> semResposta.forEach { arr.put(semRespostaJson(it)) } })
        return root.toString(2)
    }

    // ---- Persistência -----------------------------------------------------------------------

    private fun licaoJson(l: Licao) = JSONObject()
        .put("id", l.id).put("pergunta", l.pergunta).put("resposta", l.resposta)
        .put("origem", l.origem).put("quando", l.quando)

    private fun semRespostaJson(s: SemResposta) = JSONObject()
        .put("pergunta", s.pergunta).put("respostaServidor", s.respostaServidor).put("tipo", s.tipo)
        .put("modo", s.modo).put("banco", s.banco ?: JSONObject.NULL).put("valoresNaTela", s.valoresNaTela)
        .put("linhasOcr", JSONArray(s.linhasOcr)).put("vezes", s.vezes)
        .put("primeiraVez", s.primeiraVez).put("ultimaVez", s.ultimaVez)

    private fun carregar(context: Context) {
        if (loaded) return
        loaded = true
        runCatching {
            val f = File(context.applicationContext.filesDir, FILE)
            if (!f.exists()) return
            val root = JSONObject(f.readText(Charsets.UTF_8))
            root.optJSONArray("licoes")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    licoes.add(
                        Licao(o.optString("id"), o.optString("pergunta"), o.optString("resposta"), o.optString("origem"), o.optLong("quando")),
                    )
                }
            }
            root.optJSONArray("semResposta")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val ocr = o.optJSONArray("linhasOcr")
                    semResposta.add(
                        SemResposta(
                            pergunta = o.optString("pergunta"),
                            respostaServidor = o.optString("respostaServidor"),
                            tipo = o.optString("tipo", "sem_resposta"),
                            modo = o.optString("modo"),
                            banco = o.optString("banco").takeIf { it.isNotBlank() && it != "null" },
                            valoresNaTela = o.optInt("valoresNaTela"),
                            linhasOcr = (0 until (ocr?.length() ?: 0)).map { ocr!!.getString(it) },
                            vezes = o.optInt("vezes", 1),
                            primeiraVez = o.optLong("primeiraVez"),
                            ultimaVez = o.optLong("ultimaVez"),
                        ),
                    )
                }
            }
        }.onFailure { Log.w(TAG, "carregar falhou", it) }
    }

    private fun salvar(context: Context) {
        runCatching {
            File(context.applicationContext.filesDir, FILE).writeText(montarJson(), Charsets.UTF_8)
        }.onFailure { Log.w(TAG, "salvar falhou", it) }
    }

    private fun tokens(texto: String): Set<String> =
        RoboScreenReader.norm(texto)
            .split(Regex("""[^a-z0-9]+"""))
            .filter { it.length > 1 && it !in STOPWORDS }
            .toSet()
}
