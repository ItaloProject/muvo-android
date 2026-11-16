@file:OptIn(ExperimentalAtomicApi::class)

package com.muvo.app.data

import com.muvo.app.plataforma.DispatcherIO

import com.muvo.app.json.JSONArray
import com.muvo.app.json.JSONObject
import com.muvo.app.plataforma.ArmazenamentoSeguro
import com.muvo.app.plataforma.registrarLog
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

/** Liga um log com o tempo de cada chamada (aparece no Logcat como System.out e no console do desktop). */
private const val LOG_REDE = false

/** Mesmo servidor do site: o app usa as rotas /api que já existem. */
const val BASE_URL = "https://ibank-rho.vercel.app"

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
        cache.store(emptyMap())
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
    fun clearCache() = cache.store(emptyMap())

    private val writes = AtomicInt(0)

    /** Sobe a cada escrita: as abas mantidas vivas usam isso para saber que os dados envelheceram. */
    val writeVersion: Int get() = writes.load()

    /**
     * Chamada autenticada genérica. Erros da API viram exceções com a mensagem do servidor.
     * Leituras (GET) repetidas em até [CACHE_TTL] vêm da memória; escritas limpam o cache.
     */
    fun request(method: String, path: String, body: JSONObject? = null, readTimeoutSeconds: Long? = null): String {
        if (method != "GET") {
            val text = send(method, path, body, readTimeoutSeconds)
            writes.fetchAndAdd(1)
            cache.store(emptyMap())
            return text
        }
        cache.load()[path]?.let { if (it.marca.elapsedNow() < CACHE_TTL) return it.text }
        val text = send(method, path, body, readTimeoutSeconds)
        cache.store(cache.load() + (path to Cached(TimeSource.Monotonic.markNow(), text)))
        return text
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
            throw IllegalStateException("Sessão expirada. Entre novamente.")
        }
        if (response.status.value == 402) {
            aoExpirarAssinatura?.invoke()
            throw IllegalStateException("Assinatura necessária.")
        }
        if (!response.status.isSuccess()) {
            val message = runCatching { JSONObject(text).optString("error") }.getOrNull().orEmpty()
            throw IllegalStateException(message.ifBlank { "Erro ${response.status.value} em $path" })
        }
        text
    }

    private fun getJson(path: String): String = request("GET", path)

    fun logout() {
        session = null
        cache.store(emptyMap())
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
