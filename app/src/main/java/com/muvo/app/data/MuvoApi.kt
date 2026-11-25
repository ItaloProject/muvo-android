package com.muvo.app.data

import android.content.Context
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

private const val CACHE_TTL_MS = 60_000L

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

/**
 * Cliente das rotas /api do Muvo. A sessão é o cookie `ibank_session` (JWT), guardado no aparelho
 * e enviado em cada chamada, como o navegador faz.
 */
class MuvoApi(context: Context) {
    private val prefs = context.getSharedPreferences("muvo", Context.MODE_PRIVATE)
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private var session: String?
        get() = prefs.getString(SESSION_COOKIE, null)
        set(value) {
            prefs.edit().putString(SESSION_COOKIE, value).apply()
        }

    fun isLoggedIn(): Boolean = session != null

    fun login(username: String, password: String, force: Boolean): LoginResult {
        val body = JSONObject()
            .put("username", username)
            .put("password", password)
        if (force) body.put("force", true)

        val request = Request.Builder()
            .url("$BASE_URL/api/auth/login")
            .post(body.toString().toRequestBody(jsonType))
            .build()

        http.newCall(request).execute().use { response ->
            val data = runCatching { JSONObject(response.body?.string().orEmpty()) }.getOrNull()
            if (response.code == 409 && data?.optString("code") == "SESSION_ACTIVE") {
                return LoginResult.SessionActive(data.optString("device", "outro dispositivo"))
            }
            if (!response.isSuccessful) {
                val message = data?.optString("error").orEmpty().ifBlank { "Erro ao entrar (${response.code})." }
                return LoginResult.Error(message)
            }
            val token = response.headers("Set-Cookie")
                .firstOrNull { it.startsWith("$SESSION_COOKIE=") }
                ?.substringAfter("=")
                ?.substringBefore(";")
                ?: return LoginResult.Error("Não foi possível iniciar a sessão.")
            session = token
            cache.clear()
            val name = data?.optJSONObject("user")?.optString("name").orEmpty()
            return LoginResult.Ok(name)
        }
    }

    /** Nome do usuário logado, ou null se a sessão não vale mais (expirada ou usada em outro aparelho). */
    fun currentUserName(): String? {
        val token = session ?: return null
        val request = Request.Builder()
            .url("$BASE_URL/api/auth/me")
            .header("Cookie", "$SESSION_COOKIE=$token")
            .build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                session = null
                return null
            }
            val user = JSONObject(response.body?.string().orEmpty()).optJSONObject("user") ?: return null
            return user.optString("name")
        }
    }

    /** Renda do mês informada no planejamento (0 se não houver). */
    fun planSalary(month: String): Double = getJson("/api/plan-salary?month=$month")
        .let { JSONObject(it).optDouble("salary", 0.0) }

    /** Itens do planejamento do mês, com o valor planejado e o gasto real. */
    fun planItems(month: String): List<PlanItem> =
        JSONArray(request("GET", "/api/plan-items?month=$month")).toItems()

    /** Cache em memória das leituras (GET): evita refazer a mesma chamada ao reabrir uma tela. */
    private class Cached(val at: Long, val text: String)
    private val cache = ConcurrentHashMap<String, Cached>()

    /** Qualquer escrita (POST/PUT/PATCH/DELETE) invalida tudo: o que a tela recarrega vem fresco. */
    fun clearCache() = cache.clear()

    private val writes = AtomicInteger(0)

    /** Sobe a cada escrita: as abas mantidas vivas usam isso para saber que os dados envelheceram. */
    val writeVersion: Int get() = writes.get()

    /**
     * Chamada autenticada genérica. Erros da API viram exceções com a mensagem do servidor.
     * Leituras (GET) repetidas em até [CACHE_TTL_MS] vêm da memória; escritas limpam o cache.
     */
    fun request(method: String, path: String, body: JSONObject? = null, readTimeoutSeconds: Long? = null): String {
        if (method != "GET") {
            val text = send(method, path, body, readTimeoutSeconds)
            writes.incrementAndGet()
            cache.clear()
            return text
        }
        val now = System.currentTimeMillis()
        cache[path]?.let { if (now - it.at < CACHE_TTL_MS) return it.text }
        val text = send(method, path, body, readTimeoutSeconds)
        cache[path] = Cached(now, text)
        return text
    }

    /** Envia JSON e devolve o corpo como bytes (a imagem de resumo de um grupo do Plano). */
    fun postBytes(path: String, body: JSONObject): ByteArray {
        val token = session ?: throw IllegalStateException("Não autenticado")
        val request = Request.Builder()
            .url("$BASE_URL$path")
            .header("Cookie", "$SESSION_COOKIE=$token")
            .post(body.toString().toRequestBody(jsonType))
            .build()
        http.newCall(request).execute().use { response ->
            if (response.code == 401) {
                session = null
                throw IllegalStateException("Sessão expirada. Entre novamente.")
            }
            if (!response.isSuccessful) throw IllegalStateException("Não foi possível gerar a imagem (${response.code}).")
            return response.body?.bytes()?.takeIf { it.isNotEmpty() } ?: throw IllegalStateException("A imagem veio vazia.")
        }
    }

    /** Baixa um arquivo (o PDF do relatório) com a mesma sessão das outras chamadas. */
    fun downloadBytes(path: String): ByteArray {
        val token = session ?: throw IllegalStateException("Não autenticado")
        val request = Request.Builder()
            .url("$BASE_URL$path")
            .header("Cookie", "$SESSION_COOKIE=$token")
            .build()
        http.newCall(request).execute().use { response ->
            if (response.code == 401) {
                session = null
                throw IllegalStateException("Sessão expirada. Entre novamente.")
            }
            if (!response.isSuccessful) throw IllegalStateException("Não foi possível gerar o PDF (${response.code}).")
            return response.body?.bytes() ?: throw IllegalStateException("O PDF veio vazio.")
        }
    }

    private fun send(method: String, path: String, body: JSONObject?, readTimeoutSeconds: Long?): String {
        val token = session ?: throw IllegalStateException("Não autenticado")
        val needsBody = method == "POST" || method == "PUT" || method == "PATCH"
        val requestBody = body?.toString()?.toRequestBody(jsonType)
            ?: if (needsBody) "{}".toRequestBody(jsonType) else null
        val request = Request.Builder()
            .url("$BASE_URL$path")
            .header("Cookie", "$SESSION_COOKIE=$token")
            .method(method, requestBody)
            .build()
        val client = if (readTimeoutSeconds == null) http else http.newBuilder().readTimeout(readTimeoutSeconds, TimeUnit.SECONDS).build()
        client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (response.code == 401) {
                session = null
                throw IllegalStateException("Sessão expirada. Entre novamente.")
            }
            if (!response.isSuccessful) {
                val message = runCatching { JSONObject(text).optString("error") }.getOrNull().orEmpty()
                throw IllegalStateException(message.ifBlank { "Erro ${response.code} em $path" })
            }
            return text
        }
    }

    private fun getJson(path: String): String = request("GET", path)

    fun logout() {
        session = null
        cache.clear()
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
