@file:OptIn(ExperimentalAtomicApi::class)

package com.muvo.app.data

import com.muvo.app.plataforma.DispatcherIO

import com.muvo.app.json.JSONArray
import com.muvo.app.json.JSONObject
import com.muvo.app.plataforma.ArmazenamentoSeguro
import com.muvo.app.plataforma.registrarLog
import com.muvo.app.tempo.agoraMs
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.timeout
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.runBlocking
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

private val CACHE_TTL = 60.seconds

/** Leituras das telas de dados que também ficam guardadas no disco (cifrado) para abrir a tela na hora. */
private val PREFIXOS_COM_DISCO = listOf(
    "/api/investment-accounts", "/api/investments", "/api/stock-trades", "/api/market-rates", "/api/market-quotes",
    "/api/plan-groups", "/api/plan-items", "/api/plan-income", "/api/plan-salary",
)

/** Depois de 2h a cópia em disco não é mais usada (dados financeiros não podem ficar um dia velhos). */
private const val VALIDADE_DISCO_MS = 2L * 60 * 60 * 1000

/** Liga um log com o tempo de cada chamada (aparece no Logcat como System.out e no console do desktop). */
private const val LOG_REDE = false

/** Mesmo servidor do site (domínio próprio): o app usa as rotas /api que já existem. */
const val BASE_URL = "https://muvo.dev.br"

private const val SESSION_COOKIE = "ibank_session"

/** Item do planejamento de um mês. `installment` marca os lançados automaticamente por parcelamentos. */
data class PlanItem(
    val id: String,
    val groupId: String,
    val name: String,
    val type: String,
    val planned: Double,
    val actual: Double,
    val paid: Boolean,
    val installment: Boolean,
)

sealed class LoginResult {
    data class Ok(val name: String) : LoginResult()
    /** A conta já está em outro aparelho; o usuário decide se desconecta o outro. */
    data class SessionActive(val device: String) : LoginResult()
    data class Error(val message: String) : LoginResult()
}

/** Cliente HTTP único do app. O motor vem da plataforma: OkHttp no Android, Darwin (NSURLSession) no iOS. */
private val http = HttpClient {
    install(HttpTimeout) {
        connectTimeoutMillis = 15_000
        requestTimeoutMillis = 30_000
        socketTimeoutMillis = 30_000
    }
}

/** Cliente simples (sem sessão) para rotas públicas, como as taxas do Tesouro. */
internal fun clienteHttp(): HttpClient = http

/**
 * Cliente das rotas /api do Muvo. A sessão é o cookie `ibank_session` (JWT), guardado no aparelho
 * e enviado em cada chamada, como o navegador faz.
 *
 * As chamadas são bloqueantes de propósito: as telas já as executam fora da thread principal
 * (`withContext(DispatcherIO)`), e assim o código das telas é o mesmo no Android e no iOS.
 */
class MuvoApi(private val armazenamento: ArmazenamentoSeguro) {
    private var session: String?
        get() = armazenamento.ler(SESSION_COOKIE)
        set(value) = armazenamento.gravar(SESSION_COOKIE, value)

    fun isLoggedIn(): Boolean = session != null

    /**
     * Chamado quando o servidor responde 402: o teste grátis acabou ou a assinatura venceu.
     * O app troca a tela por um aviso, em vez de mostrar erros soltos em cada tela.
     */
    var aoExpirarAssinatura: (() -> Unit)? = null

    fun login(username: String, password: String, force: Boolean): LoginResult {
        val body = JSONObject()
            .put("username", username)
            .put("password", password)
        if (force) body.put("force", true)
        return entrar("/api/auth/login", body)
    }

    /** Entrar com o Google: manda o ID token para o servidor, que cria a conta (com 3 dias de teste) ou entra na existente. */
    fun loginGoogle(idToken: String, force: Boolean): LoginResult {
        val body = JSONObject().put("idToken", idToken)
        if (force) body.put("force", true)
        return entrar("/api/auth/google", body)
    }

    private fun entrar(caminho: String, body: JSONObject): LoginResult = runBlocking {
        val response = http.request("$BASE_URL$caminho") {
            method = HttpMethod.Post
            contentType(ContentType.Application.Json)
            setBody(body.toString())
        }
        val text = response.bodyAsText()
        val data = runCatching { JSONObject(text) }.getOrNull()
        if (response.status.value == 409 && data?.optString("code") == "SESSION_ACTIVE") {
            return@runBlocking LoginResult.SessionActive(data.optString("device", "outro dispositivo"))
        }
        if (!response.status.isSuccess()) {
            val message = data?.optString("error").orEmpty().ifBlank { "Erro ao entrar (${response.status.value})." }
            return@runBlocking LoginResult.Error(message)
        }
        val token = response.headers.getAll("Set-Cookie").orEmpty()
            .firstOrNull { it.startsWith("$SESSION_COOKIE=") }
            ?.substringAfter("=")
            ?.substringBefore(";")
            ?: return@runBlocking LoginResult.Error("Não foi possível iniciar a sessão.")
        session = token
        clearCache()
        val name = data?.optJSONObject("user")?.optString("name").orEmpty()
        LoginResult.Ok(name)
    }

    /** Nome do usuário logado, ou null se a sessão não vale mais (expirada ou usada em outro aparelho). */
    fun currentUserName(): String? = runBlocking {
        val token = session ?: return@runBlocking null
        val response = http.request("$BASE_URL/api/auth/me") {
            header("Cookie", "$SESSION_COOKIE=$token")
        }
        if (!response.status.isSuccess()) {
            session = null
            return@runBlocking null
        }
        // O servidor renova o token (7 dias a partir de agora) quando ele passa de 1 dia: guardar o novo mantém quem usa o app logado.
        response.headers.getAll("Set-Cookie").orEmpty()
            .firstOrNull { it.startsWith("$SESSION_COOKIE=") }
            ?.substringAfter("=")?.substringBefore(";")
            ?.takeIf { it.isNotBlank() }
            ?.let { session = it }
        val user = JSONObject(response.bodyAsText()).optJSONObject("user") ?: return@runBlocking null
        user.optString("name")
    }

    /** Renda do mês informada no planejamento (0 se não houver). */
    fun planSalary(month: String): Double = getJson("/api/plan-salary?month=$month")
        .let { JSONObject(it).optDouble("salary", 0.0) }

    /** Itens do planejamento do mês, com o valor planejado e o gasto real. */
    fun planItems(month: String): List<PlanItem> =
        JSONArray(request("GET", "/api/plan-items?month=$month")).toItems()

    /** Cache em memória das leituras (GET): evita refazer a mesma chamada ao reabrir uma tela. */
    private class Cached(val marca: TimeSource.Monotonic.ValueTimeMark, val text: String)
    private val cache = AtomicReference<Map<String, Cached>>(emptyMap())

    /** Qualquer escrita (POST/PUT/PATCH/DELETE) invalida tudo: o que a tela recarrega vem fresco. */
    fun clearCache() {
        cache.store(emptyMap())
        limparDisco()
    }

    private val writes = AtomicInt(0)

    /** Sobe a cada escrita: as abas mantidas vivas usam isso para saber que os dados envelheceram. */
    val writeVersion: Int get() = writes.load()

    /*
     * Cópia em disco (cifrada) das leituras das telas de dados. Abrir uma tela mostra na hora o que foi visto da
     * última vez e a rede atualiza por trás; quando chega algo diferente, `versaoDados` sobe e a tela recarrega em silêncio.
     * Escritas e a saída da conta apagam essa cópia, para nunca mostrar dado velho depois de uma mudança nem dados de outra pessoa.
     */
    private val disco = ArmazenamentoSeguro("cache")
    private val trancaDisco = Mutex()
    private val segundoPlano = CoroutineScope(SupervisorJob() + DispatcherIO)
    private val atualizando = AtomicReference<Set<String>>(emptySet())

    /** Sobe quando a rede trouxe dados diferentes dos que a tela mostrou do disco. */
    var versaoDados by mutableIntStateOf(0)
        private set

    private fun usaDisco(path: String) = PREFIXOS_COM_DISCO.any { path.startsWith(it) }

    private fun <T> comTranca(bloco: () -> T): T = runBlocking { trancaDisco.withLock { bloco() } }

    private fun lerDisco(path: String): String? = comTranca {
        val bruto = disco.ler("c:$path") ?: return@comTranca null
        val corte = bruto.indexOf('|')
        val quando = if (corte > 0) bruto.substring(0, corte).toLongOrNull() else null
        if (quando == null || agoraMs() - quando > VALIDADE_DISCO_MS) null else bruto.substring(corte + 1)
    }

    private fun gravarDisco(path: String, texto: String) = comTranca {
        disco.gravar("c:$path", "${agoraMs()}|$texto")
        val indice = disco.ler("indice").orEmpty().split('\n').filter { it.isNotEmpty() }.toMutableSet()
        if (indice.add(path)) disco.gravar("indice", indice.joinToString("\n"))
    }

    private fun limparDisco() = comTranca {
        disco.ler("indice").orEmpty().split('\n').filter { it.isNotEmpty() }.forEach { disco.gravar("c:$it", null) }
        disco.gravar("indice", null)
    }

    /** Busca na rede o que a tela já mostrou do disco; se o conteúdo mudou, avisa as telas. Descarta o resultado se houve escrita no meio. */
    private fun atualizarPorTras(path: String, antigo: String) {
        if (path in atualizando.load()) return
        atualizando.store(atualizando.load() + path)
        val escritasAoComecar = writes.load()
        segundoPlano.launch {
            try {
                val novo = send("GET", path, null, null)
                if (writes.load() == escritasAoComecar) {
                    cache.store(cache.load() + (path to Cached(TimeSource.Monotonic.markNow(), novo)))
                    gravarDisco(path, novo)
                    if (novo != antigo) versaoDados++
                }
            } catch (_: Exception) {
                // Sem rede agora: a tela continua com o que já mostrou.
            } finally {
                atualizando.store(atualizando.load() - path)
            }
        }
    }

    /**
     * Chamada autenticada genérica. Erros da API viram exceções com a mensagem do servidor.
     * Leituras (GET) repetidas em até [CACHE_TTL] vêm da memória; as das telas de dados também vêm do disco
     * (e são atualizadas por trás); escritas limpam tudo.
     */
    fun request(method: String, path: String, body: JSONObject? = null, readTimeoutSeconds: Long? = null): String {
        if (method != "GET") {
            val text = send(method, path, body, readTimeoutSeconds)
            writes.fetchAndAdd(1)
            cache.store(emptyMap())
            limparDisco()
            return text
        }
        cache.load()[path]?.let { if (it.marca.elapsedNow() < CACHE_TTL) return it.text }
        if (usaDisco(path)) {
            lerDisco(path)?.let { velho ->
                atualizarPorTras(path, velho)
                return velho
            }
        }
        val text = send(method, path, body, readTimeoutSeconds)
        cache.store(cache.load() + (path to Cached(TimeSource.Monotonic.markNow(), text)))
        if (usaDisco(path)) gravarDisco(path, text)
        return text
    }

    /** Envia JSON e devolve o corpo como bytes (a imagem de resumo de um grupo do Plano). */
    fun postBytes(path: String, body: JSONObject): ByteArray = runBlocking {
        val token = session ?: throw IllegalStateException("Não autenticado")
        val response = http.request("$BASE_URL$path") {
            this.method = HttpMethod.Post
            header("Cookie", "$SESSION_COOKIE=$token")
            contentType(ContentType.Application.Json)
            setBody(body.toString())
        }
        if (response.status.value == 401) {
            session = null
            throw IllegalStateException("Sessão expirada. Entre novamente.")
        }
        if (!response.status.isSuccess()) throw IllegalStateException("Não foi possível gerar a imagem (${response.status.value}).")
        response.bodyAsBytes().takeIf { it.isNotEmpty() } ?: throw IllegalStateException("A imagem veio vazia.")
    }

    /** Baixa um arquivo (o PDF do relatório) com a mesma sessão das outras chamadas. */
    fun downloadBytes(path: String): ByteArray = runBlocking {
        val token = session ?: throw IllegalStateException("Não autenticado")
        val response = http.request("$BASE_URL$path") {
            header("Cookie", "$SESSION_COOKIE=$token")
        }
        if (response.status.value == 401) {
            session = null
            throw IllegalStateException("Sessão expirada. Entre novamente.")
        }
        if (!response.status.isSuccess()) throw IllegalStateException("Não foi possível gerar o PDF (${response.status.value}).")
        response.bodyAsBytes().takeIf { it.isNotEmpty() } ?: throw IllegalStateException("O PDF veio vazio.")
    }

    private fun send(method: String, path: String, body: JSONObject?, readTimeoutSeconds: Long?): String = runBlocking {
        val inicio = TimeSource.Monotonic.markNow()
        val token = session ?: throw IllegalStateException("Não autenticado")
        val needsBody = method == "POST" || method == "PUT" || method == "PATCH"
        val response = http.request("$BASE_URL$path") {
            this.method = HttpMethod.parse(method)
            header("Cookie", "$SESSION_COOKIE=$token")
            if (body != null || needsBody) {
                contentType(ContentType.Application.Json)
                setBody(body?.toString() ?: "{}")
            }
            if (readTimeoutSeconds != null) {
                timeout { requestTimeoutMillis = readTimeoutSeconds * 1000 }
            }
        }
        val text = response.bodyAsText()
        if (LOG_REDE) registrarLog("MUVO_REDE $method $path ${inicio.elapsedNow().inWholeMilliseconds}ms ${response.status.value} ${text.length}b")
        if (response.status.value == 401) {
            session = null
            val code = runCatching { JSONObject(text).optString("code") }.getOrNull().orEmpty()
            val msg = if (code == "SESSION_REPLACED") {
                "Sua conta foi acessada em outro dispositivo. Entre novamente."
            } else {
                "Sessão expirada. Entre novamente."
            }
            throw IllegalStateException(msg)
        }
        if (response.status.value == 402) {
            val body = runCatching { JSONObject(text) }.getOrNull()
            val code = body?.optString("code").orEmpty()
            val message = body?.optString("error").orEmpty()
            // Limite do plano grátis: upsell, sem derrubar para a tela de assinatura expirada.
            if (code != "UPGRADE_REQUIRED") {
                aoExpirarAssinatura?.invoke()
            }
            throw IllegalStateException(
                message.ifBlank {
                    if (code == "UPGRADE_REQUIRED") "Limite do plano grátis. Assine para liberar."
                    else "Assinatura necessária."
                },
            )
        }
        if (!response.status.isSuccess()) {
            val message = runCatching { JSONObject(text).optString("error") }.getOrNull().orEmpty()
            throw IllegalStateException(message.ifBlank { "Erro ${response.status.value} em $path" })
        }
        // Troca de senha (e outras rotas) podem renovar o JWT: guardar o novo evita SESSION_REPLACED.
        response.headers.getAll("Set-Cookie").orEmpty()
            .firstOrNull { it.startsWith("$SESSION_COOKIE=") }
            ?.substringAfter("=")?.substringBefore(";")
            ?.takeIf { it.isNotBlank() }
            ?.let { session = it }
        text
    }

    private fun getJson(path: String): String = request("GET", path)

    fun logout() {
        session = null
        clearCache()
    }
}

/** Converte a lista de itens do servidor (campos em snake_case). */
fun JSONArray.toItems(): List<PlanItem> = (0 until length()).map { i -> getJSONObject(i).toPlanItem() }

fun JSONObject.toPlanItem(): PlanItem = PlanItem(
    id = optString("id"),
    groupId = optString("group_id"),
    name = optString("name"),
    type = optString("type"),
    planned = optDouble("planned", 0.0),
    actual = optDouble("actual", 0.0),
    paid = optBoolean("paid", false),
    installment = !isNull("installment_id") && optString("installment_id").isNotBlank(),
)
