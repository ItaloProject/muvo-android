package com.muvo.app.ui

import com.muvo.app.plataforma.DispatcherIO
import com.muvo.app.plataforma.ResultadoGoogle
import com.muvo.app.plataforma.abrirLink
import com.muvo.app.plataforma.entrarComGoogle
import com.muvo.app.plataforma.loginGoogleDisponivel

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import org.jetbrains.compose.resources.painterResource
import com.muvo.app.recursos.Res
import com.muvo.app.recursos.muvo_bot
import com.muvo.app.recursos.muvo_lockup_dark
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muvo.app.data.BASE_URL
import com.muvo.app.data.LoginResult
import com.muvo.app.data.MuvoApi
import com.muvo.app.ui.icons.Lucide
import com.muvo.app.ui.theme.DmSans
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Login com o visual do site (src/components/login-screen.tsx). */
@Composable
fun LoginScreen(api: MuvoApi, onLoggedIn: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var mostrarSenha by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    /** Conta já conectada em outro aparelho: pergunta antes de desconectar o outro. */
    var conflictDevice by remember { mutableStateOf<String?>(null) }

    /** Token do Google guardado enquanto a pessoa decide se desconecta o outro aparelho. */
    var googleToken by remember { mutableStateOf<String?>(null) }

    fun attempt(force: Boolean) {
        googleToken = null
        scope.launch {
            busy = true
            error = null
            val result = withContext(DispatcherIO) {
                runCatching { api.login(username.trim(), password, force) }
                    .getOrElse { LoginResult.Error("Sem conexão com o servidor. Verifique a internet.") }
            }
            busy = false
            when (result) {
                is LoginResult.Ok -> onLoggedIn(result.name)
                is LoginResult.SessionActive -> conflictDevice = result.device
                is LoginResult.Error -> error = result.message
            }
        }
    }

    /** Entrar com o Google: abre a escolha de conta, manda o token ao servidor (conta nova ganha 3 dias de teste). */
    fun tentarGoogle(force: Boolean = false, tokenGuardado: String? = null) {
        scope.launch {
            busy = true
            error = null
            val idToken = tokenGuardado ?: when (val r = entrarComGoogle()) {
                is ResultadoGoogle.Ok -> r.idToken
                ResultadoGoogle.Cancelado -> {
                    busy = false
                    return@launch
                }
                is ResultadoGoogle.Erro -> {
                    busy = false
                    error = r.mensagem
                    return@launch
                }
            }
            googleToken = idToken
            val result = withContext(DispatcherIO) {
                runCatching { api.loginGoogle(idToken, force) }
                    .getOrElse { LoginResult.Error("Sem conexão com o servidor. Verifique a internet.") }
            }
            busy = false
            when (result) {
                is LoginResult.Ok -> onLoggedIn(result.name)
                is LoginResult.SessionActive -> conflictDevice = result.device
                is LoginResult.Error -> error = result.message
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().siteBackground().padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(Res.drawable.muvo_lockup_dark),
                contentDescription = "MUVO",
                modifier = Modifier.height(64.dp),
            )
            Text(
                "GESTÃO FINANCEIRA INTELIGENTE",
                style = TextStyle(fontFamily = DmSans, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 2.2.sp),
                color = SITE_MUTED,
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        val cartao = RoundedCornerShape(16.dp)
        Column(
            modifier = Modifier
                .widthIn(max = 384.dp)
                .fillMaxWidth()
                .background(Color(0x99141414), cartao)
                .border(1.dp, Color(0x26F5F5F5), cartao)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "ACESSE SUA CONTA",
                style = TextStyle(fontFamily = DmSans, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.9.sp),
                color = SITE_MUTED.copy(alpha = 0.5f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("USUÁRIO", style = SiteRotulo, color = SITE_MUTED.copy(alpha = 0.7f))
                CampoSite(
                    value = username,
                    onValueChange = { username = it },
                    placeholder = "seu usuário",
                    enabled = !busy,
                    keyboardType = KeyboardType.Text,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("SENHA", style = SiteRotulo, color = SITE_MUTED.copy(alpha = 0.7f))
                CampoSite(
                    value = password,
                    onValueChange = { password = it },
                    placeholder = "••••••••",
                    enabled = !busy,
                    keyboardType = KeyboardType.Password,
                    visual = if (mostrarSenha) VisualTransformation.None else PasswordVisualTransformation(),
                    trailing = {
                        Icon(
                            if (mostrarSenha) Lucide.EyeOff else Lucide.Eye,
                            contentDescription = if (mostrarSenha) "Ocultar senha" else "Mostrar senha",
                            tint = SITE_MUTED.copy(alpha = 0.5f),
                            modifier = Modifier.size(16.dp).clickable { mostrarSenha = !mostrarSenha },
                        )
                    },
                )
            }

            error?.let {
                Text(
                    it,
                    style = SiteBody,
                    color = SITE_DESTRUCTIVE,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x1AC32D22), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(top = 4.dp)
                    .background(
                        if (busy || username.isBlank() || password.isBlank()) Color(0x99F5F5F5) else SITE_FOREGROUND,
                        RoundedCornerShape(12.dp),
                    )
                    .clickable(enabled = !busy && username.isNotBlank() && password.isNotBlank()) { attempt(force = false) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF0D0D0D))
                } else {
                    Icon(Lucide.LogIn, contentDescription = null, tint = Color(0xFF0D0D0D), modifier = Modifier.size(16.dp))
                    Text(
                        "  Entrar",
                        style = SiteBodyStrong.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF0D0D0D),
                    )
                }
            }
        }

        if (loginGoogleDisponivel()) {
            Text("ou", style = SiteSub, color = SITE_MUTED.copy(alpha = 0.5f), modifier = Modifier.padding(top = 16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(top = 12.dp)
                    .border(1.dp, SITE_CARD_BORDER, RoundedCornerShape(12.dp))
                    .clickable(enabled = !busy) { tentarGoogle() },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Continuar com o Google", style = SiteBodyStrong.copy(fontWeight = FontWeight.Bold), color = SITE_FOREGROUND)
            }
            Text(
                "Novo por aqui? Entre com o Google e ganhe 3 dias grátis.",
                style = SiteSub,
                color = SITE_MUTED,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            )
            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Text("Ao continuar, você aceita os ", style = SiteTiny, color = SITE_MUTED)
                Text(
                    "Termos",
                    style = SiteTiny,
                    color = SITE_FOREGROUND,
                    modifier = Modifier.heightIn(min = 44.dp).clickable { abrirLink("$BASE_URL/termos-de-uso") }.padding(vertical = 12.dp),
                )
                Text(" e a ", style = SiteTiny, color = SITE_MUTED)
                Text(
                    "Privacidade",
                    style = SiteTiny,
                    color = SITE_FOREGROUND,
                    modifier = Modifier.heightIn(min = 44.dp).clickable { abrirLink("$BASE_URL/politica-privacidade") }.padding(vertical = 12.dp),
                )
            }
        }

        Text(
            "Seus dados são privados e armazenados com segurança.",
            style = SiteSub,
            color = SITE_MUTED.copy(alpha = 0.3f),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
        )
    }

    conflictDevice?.let { device ->
        SiteSheet(
            titulo = "Conta conectada em outro aparelho",
            descricao = "Esta conta está conectada em $device. Desconectar de lá e entrar aqui?",
            onDismiss = { conflictDevice = null },
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { conflictDevice = null }, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Button(
                    onClick = {
                        conflictDevice = null
                        val guardado = googleToken
                        if (guardado != null) tentarGoogle(force = true, tokenGuardado = guardado) else attempt(force = true)
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Entrar aqui") }
            }
        }
    }
}

private val SiteRotulo: TextStyle
    @Composable get() = TextStyle(fontFamily = DmSans, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp)

/** Campo do site: `rounded-xl border bg-muted/60 px-4 py-3 text-sm`. */
@Composable
private fun CampoSite(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    enabled: Boolean,
    keyboardType: KeyboardType,
    visual: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
) {
    val forma = RoundedCornerShape(12.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = true,
        textStyle = SiteBody.copy(color = SITE_FOREGROUND),
        cursorBrush = SolidColor(SITE_FOREGROUND),
        visualTransformation = visual,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .background(Color(0x991F1F1F), forma)
                    .border(1.dp, SITE_CARD_BORDER, forma)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(placeholder, style = SiteBody, color = SITE_MUTED.copy(alpha = 0.4f))
                    }
                    inner()
                }
                if (trailing != null) {
                    Box(modifier = Modifier.padding(start = 8.dp)) { trailing() }
                }
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}
