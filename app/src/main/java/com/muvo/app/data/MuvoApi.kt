package com.muvo.app.data

import android.content.Context
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Mesmo servidor do site: o app usa as rotas /api que já existem. */
const val BASE_URL = "https://ibank-rho.vercel.app"

private const val SESSION_COOKIE = "ibank_session"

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

    fun logout() {
        session = null
    }
}
