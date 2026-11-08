package com.muvo.app.ui

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.text.KeyboardOptions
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
        item { Text("Mais", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }

        message?.let { text ->
            item { Text(text, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("CONTA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                    Text((info?.name ?: name).ifBlank { "investidor" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (loading) {
                        CircularProgressIndicator(modifier = Modifier.padding(vertical = 4.dp))
                    } else {
                        val assinatura = when {
                            info?.subscriptionActive == true && formatData(info?.paidUntil).isNotEmpty() -> "Assinatura ativa até ${formatData(info?.paidUntil)}"
                            info?.subscriptionActive == true -> "Assinatura ativa"
                            else -> "Assinatura inativa"
                        }
                        Text(assinatura, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("PERFIL DE INVESTIDOR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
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
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("WHATSAPP", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                    val w = whatsapp
                    Text(
                        when {
                            w == null -> "Indisponível para esta conta."
                            w.connected -> "Conectado${w.phone?.let { " · $it" } ?: ""}"
                            w.configured -> "Não conectado. Conecte pelo site para receber o resumo."
                            else -> "Ainda não ativado."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            OutlinedButton(onClick = { changingPassword = true }, modifier = Modifier.fillMaxWidth()) { Text("Trocar senha") }
        }
        item {
            OutlinedButton(onClick = onOpenVideos, modifier = Modifier.fillMaxWidth()) { Text("Vídeos") }
        }
        item {
            OutlinedButton(onClick = onOpenParcelamentos, modifier = Modifier.fillMaxWidth()) { Text("Parcelamentos") }
        }
        item {
            OutlinedButton(onClick = onOpenAvisos, modifier = Modifier.fillMaxWidth()) { Text("Avisos") }
        }
        item {
            Button(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text("Sair") }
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
    val valido = atual.isNotBlank() && nova.length >= 6 && nova == confirmacao

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Trocar senha") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = atual,
                    onValueChange = { atual = it },
                    label = { Text("Senha atual") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = nova,
                    onValueChange = { nova = it },
                    label = { Text("Nova senha (mínimo 6)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = confirmacao,
                    onValueChange = { confirmacao = it },
                    label = { Text("Repita a nova senha") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { Button(onClick = { onSave(atual, nova) }, enabled = valido) { Text("Salvar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** "2026-11-08" ou ISO: mostra dd/mm/aaaa. */
private fun formatData(iso: String?): String {
    val m = Regex("""(\d{4})-(\d{2})-(\d{2})""").find(iso ?: return "") ?: return ""
    val (ano, mes, dia) = m.destructured
    return "$dia/$mes/$ano"
}
