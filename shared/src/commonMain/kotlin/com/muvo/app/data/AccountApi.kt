package com.muvo.app.data

import com.muvo.app.json.JSONObject

/** Dados da conta e da assinatura (GET /api/auth/me). */
data class AccountInfo(
    val name: String,
    val plan: String,
    val subscriptionActive: Boolean,
    val paidUntil: String?,
    val investmentProfile: String?,
    /** Teste grátis em andamento e quantos dias faltam (0 se não há teste ou acabou). */
    val trialActive: Boolean = false,
    val trialDaysLeft: Int = 0,
    /** Conta criada com o Google (sem senha). */
    val loginGoogle: Boolean = false,
    /** Conta de teste que não assinou: dia (aaaa-mm-dd...) em que os dados serão apagados. */
    val dataExclusao: String? = null,
    /** Identificador que a compra na Google Play leva, para o servidor ligar a compra a esta conta. */
    val billingAccountId: String? = null,
    /** O servidor já aceita compras pela Google Play. */
    val billingDisponivel: Boolean = false,
    /** Assistente / Metas com análise (plano Completo, teste ou admin). */
    val botEnabled: Boolean = false,
    val userId: String = "",
)

/** Perfis de investidor aceitos pelo site. */
val RISK_PROFILES = listOf("conservador", "moderado", "arrojado")

fun MuvoApi.accountInfo(): AccountInfo {
    val user = JSONObject(request("GET", "/api/auth/me")).getJSONObject("user")
    return user.toAccountInfo()
}

private fun JSONObject.toAccountInfo(): AccountInfo {
    val entitlements = if (has("entitlements") && !isNull("entitlements")) optJSONObject("entitlements") else null
    val bot =
        entitlements?.optBoolean("bot", false)
            ?: optBoolean("botEnabled", false)
    return AccountInfo(
        name = optString("name"),
        plan = optString("plan", "assinante"),
        subscriptionActive = optBoolean("subscriptionActive", false),
        paidUntil = if (isNull("paidUntil")) null else optString("paidUntil").ifBlank { null },
        investmentProfile = if (isNull("investmentProfile")) null else optString("investmentProfile").ifBlank { null },
        trialActive = optBoolean("trialActive", false),
        trialDaysLeft = optInt("trialDaysLeft", 0),
        loginGoogle = optBoolean("loginGoogle", false),
        dataExclusao = if (isNull("dataExclusao")) null else optString("dataExclusao").ifBlank { null },
        billingAccountId = if (isNull("billingAccountId")) null else optString("billingAccountId").ifBlank { null },
        billingDisponivel = optBoolean("billingDisponivel", false),
        botEnabled = bot,
        userId = optString("id"),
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

/**
 * Exclui a conta e todos os dados (exigência da Google Play e da App Store).
 * Contas com senha precisam mandar a senha; contas do Google confirmam só com a palavra EXCLUIR.
 */
fun MuvoApi.deleteAccount(senha: String?) {
    val body = JSONObject().put("confirmacao", "EXCLUIR")
    if (!senha.isNullOrEmpty()) body.put("senha", senha)
    request("DELETE", "/api/account", body)
}

/**
 * Após o teste: ativa o plano gratuito permanente (com limites).
 * O servidor deixa de bloquear com 402 e o app recarrega a conta.
 */
fun MuvoApi.continuarGratis(): AccountInfo {
    val resposta = JSONObject(request("POST", "/api/account/continuar-gratis", JSONObject()))
    return resposta.getJSONObject("user").toAccountInfo()
}

/** Produtos de assinatura criados na Google Play (o mesmo que o servidor aceita). */
val PRODUTOS_ASSINATURA = listOf("muvo_assinante", "muvo_completo")

/**
 * Entrega ao servidor o token de uma compra feita na Google Play. O servidor confere a compra com o Google
 * e só então libera o acesso; devolve o plano liberado.
 */
fun MuvoApi.confirmarCompraPlay(purchaseToken: String, produtoId: String): String {
    val resposta = request("POST", "/api/billing/google-play", JSONObject().put("purchaseToken", purchaseToken).put("productId", produtoId))
    return JSONObject(resposta).optString("plan")
}
