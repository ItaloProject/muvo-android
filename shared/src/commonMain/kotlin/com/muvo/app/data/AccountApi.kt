package com.muvo.app.data

import com.muvo.app.json.JSONObject

/** Dados da conta e da assinatura (GET /api/auth/me). */
data class AccountInfo(
    val name: String,
    val plan: String,
    val subscriptionActive: Boolean,
    val paidUntil: String?,
    val investmentProfile: String?,
)

/** Perfis de investidor aceitos pelo site. */
val RISK_PROFILES = listOf("conservador", "moderado", "arrojado")

fun MuvoApi.accountInfo(): AccountInfo {
    val user = JSONObject(request("GET", "/api/auth/me")).getJSONObject("user")
    return AccountInfo(
        name = user.optString("name"),
        plan = user.optString("plan", "assinante"),
        subscriptionActive = user.optBoolean("subscriptionActive", false),
        paidUntil = if (user.isNull("paidUntil")) null else user.optString("paidUntil").ifBlank { null },
        investmentProfile = if (user.isNull("investmentProfile")) null else user.optString("investmentProfile").ifBlank { null },
    )
}

/** Perfil de investidor salvo, ou null se ainda não foi definido. */
fun MuvoApi.riskProfile(): String? {
    val p = JSONObject(request("GET", "/api/risk-profile")).opt("profile")
    return (p as? String)?.takeIf { it in RISK_PROFILES }
}

fun MuvoApi.setRiskProfile(profile: String) {
    request("PUT", "/api/risk-profile", JSONObject().put("profile", profile))
}

fun MuvoApi.changePassword(senhaAtual: String, novaSenha: String) {
    request("POST", "/api/auth/password", JSONObject().put("senhaAtual", senhaAtual).put("novaSenha", novaSenha))
}

/** Situação do WhatsApp: se a conta está conectada e o número mascarado. */
data class WhatsappStatus(val configured: Boolean, val connected: Boolean, val phone: String?)

fun MuvoApi.whatsappStatus(): WhatsappStatus? = runCatching {
    val s = JSONObject(request("GET", "/api/whatsapp/status"))
    WhatsappStatus(
        configured = s.optBoolean("configured", false),
        connected = s.optBoolean("connected", false),
        phone = if (s.isNull("phone")) null else s.optString("phone").ifBlank { null },
    )
}.getOrNull()
