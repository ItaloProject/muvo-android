package com.muvo.app.ui

import com.muvo.app.ui.icons.Lucide
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Icon
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.muvo.app.data.AccountInfo
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.RISK_PROFILES
import com.muvo.app.data.WhatsappStatus
import com.muvo.app.data.accountInfo
import com.muvo.app.data.changePassword
import com.muvo.app.data.riskProfile
import com.muvo.app.data.setRiskProfile
import com.muvo.app.data.whatsappStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun rotuloPerfil(p: String): String = p.replaceFirstChar { it.titlecase() }

/** Aba Mais: conta, assinatura, perfil de investidor, senha, WhatsApp e sair. */
@Composable
fun MoreScreen(api: MuvoApi, name: String, onLogout: () -> Unit, onOpenVideos: () -> Unit, onOpenParcelamentos: () -> Unit, onOpenAvisos: () -> Unit) {
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<AccountInfo?>(null) }
    var profile by remember { mutableStateOf<String?>(null) }
    var whatsapp by remember { mutableStateOf<WhatsappStatus?>(null) }
    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }
    var changingPassword by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        try {
            val data = withContext(Dispatchers.IO) {
                listOf<Any?>(api.accountInfo(), api.riskProfile(), api.whatsappStatus())
            }
            info = data[0] as AccountInfo
            profile = data[1] as String?
            whatsapp = data[2] as WhatsappStatus?
        } catch (e: Exception) {
            message = e.message ?: "Não foi possível carregar a conta."
        } finally {
            loading = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text("Mais", style = SiteHeading) }

        message?.let { text ->
            item { Text(text, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }

        item {
            SiteCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("CONTA", style = SiteLabel, color = SITE_MUTED)
                    Text((info?.name ?: name).ifBlank { "investidor" }, style = SiteStat)
                    if (loading) {
                        CircularProgressIndicator(modifier = Modifier.padding(vertical = 4.dp))
                    } else {
                        val assinatura = when {
                            info?.subscriptionActive == true && formatData(info?.paidUntil).isNotEmpty() -> "Assinatura ativa até ${formatData(info?.paidUntil)}"
                            info?.subscriptionActive == true -> "Assinatura ativa"
                            else -> "Assinatura inativa"
                        }
                        Text(assinatura, style = SiteSub, color = SITE_MUTED)
                    }
                }
            }
        }

        item {
            SiteCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("PERFIL DE INVESTIDOR", style = SiteLabel, color = SITE_MUTED)
                    Text(
                        profile?.let { rotuloPerfil(it) } ?: "Ainda não definido",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RISK_PROFILES.forEach { p ->
                            FilterChip(
                                selected = profile == p,
                                onClick = {
                                    scope.launch {
                                        try {
                                            withContext(Dispatchers.IO) { api.setRiskProfile(p) }
                                            profile = p
                                            message = null
                                        } catch (e: Exception) {
                                            message = e.message ?: "Não foi possível trocar o perfil."
                                        }
                                    }
                                },
                                label = { Text(rotuloPerfil(p)) },
                            )
                        }
                    }
                }
            }
        }

        item {
            SiteCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("WHATSAPP", style = SiteLabel, color = SITE_MUTED)
                    val w = whatsapp
                    Text(
                        when {
                            w == null -> "Indisponível para esta conta."
                            w.connected -> "Conectado${w.phone?.let { " · $it" } ?: ""}"
                            w.configured -> "Não conectado. Conecte pelo site para receber o resumo."
                            else -> "Ainda não ativado."
                        },
                        style = SiteSub,
                        color = SITE_MUTED,
                    )
                }
            }
        }

        item {
            SiteRow("Trocar senha", Lucide.Pencil) { changingPassword = true }
        }
        item {
            SiteRow("Vídeos", Lucide.PlayCircle, onClick = onOpenVideos)
        }
        item {
            SiteRow("Parcelamentos", Lucide.Receipt, onClick = onOpenParcelamentos)
        }
        item {
            SiteRow("Avisos", Lucide.Bell, onClick = onOpenAvisos)
        }
        item {
            SiteRow("Sair", Lucide.LogOut, color = SITE_DESTRUCTIVE, onClick = onLogout)
        }
    }

    if (changingPassword) {
        PasswordDialog(
            onSave = { atual, nova ->
                changingPassword = false
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) { api.changePassword(atual, nova) }
                        message = "Senha alterada."
                    } catch (e: Exception) {
                        message = e.message ?: "Não foi possível trocar a senha."
                    }
                }
            },
            onDismiss = { changingPassword = false },
        )
    }
}

@Composable
private fun PasswordDialog(onSave: (String, String) -> Unit, onDismiss: () -> Unit) {
    var atual by remember { mutableStateOf("") }
    var nova by remember { mutableStateOf("") }
    var confirmacao by remember { mutableStateOf("") }
    var mostrarAtual by remember { mutableStateOf(false) }
    var mostrarNova by remember { mutableStateOf(false) }
    val valido = atual.isNotBlank() && nova.length >= 6 && nova == confirmacao

    SiteSheet(titulo = "Alterar Senha", onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CampoSenha(atual, { atual = it }, "Senha atual", mostrarAtual) { mostrarAtual = !mostrarAtual }
            CampoSenha(nova, { nova = it }, "Nova senha (mín. 6 caracteres)", mostrarNova) { mostrarNova = !mostrarNova }
            CampoSenha(confirmacao, { confirmacao = it }, "Confirmar nova senha", mostrar = false, onAlternar = null)
            Button(
                onClick = { onSave(atual, nova) },
                enabled = valido,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Alterar Senha") }
        }
    }
}

/** Campo de senha no estilo do site: caixa com borda fina, placeholder e botão de mostrar/ocultar. */
@Composable
private fun CampoSenha(
    valor: String,
    onValor: (String) -> Unit,
    placeholder: String,
    mostrar: Boolean,
    onAlternar: (() -> Unit)?,
) {
    val forma = RoundedCornerShape(12.dp)
    BasicTextField(
        value = valor,
        onValueChange = onValor,
        singleLine = true,
        textStyle = SiteBodyStrong.copy(color = SITE_FOREGROUND),
        cursorBrush = SolidColor(SITE_FOREGROUND),
        visualTransformation = if (mostrar) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .background(Color(0x991F1F1F), forma)
                    .border(1.dp, SITE_CARD_BORDER, forma)
                    .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (valor.isEmpty()) Text(placeholder, style = SiteBody, color = SITE_MUTED)
                    inner()
                }
                if (onAlternar != null) {
                    Box(
                        modifier = Modifier.size(40.dp).clickable(onClick = onAlternar),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (mostrar) Lucide.EyeOff else Lucide.Eye,
                            contentDescription = if (mostrar) "Ocultar senha" else "Mostrar senha",
                            tint = SITE_MUTED,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        },
    )
}

/** "2026-11-08" ou ISO: mostra dd/mm/aaaa. */
private fun formatData(iso: String?): String {
    val m = Regex("""(\d{4})-(\d{2})-(\d{2})""").find(iso ?: return "") ?: return ""
    val (ano, mes, dia) = m.destructured
    return "$dia/$mes/$ano"
}
