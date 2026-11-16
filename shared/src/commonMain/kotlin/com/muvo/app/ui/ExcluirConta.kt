package com.muvo.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.deleteAccount
import com.muvo.app.plataforma.DispatcherIO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Excluir a conta e todos os dados. Exigido pela Google Play e pela App Store para apps que criam conta.
 * Conta com senha confirma a senha; conta do Google confirma só digitando EXCLUIR.
 */
@Composable
fun ExcluirContaSheet(
    api: MuvoApi,
    loginGoogle: Boolean,
    onExcluida: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var senha by remember { mutableStateOf("") }
    var confirmacao by remember { mutableStateOf("") }
    var ocupado by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }

    val pronto = confirmacao.trim() == "EXCLUIR" && (loginGoogle || senha.isNotEmpty()) && !ocupado

    SiteSheet(
        titulo = "Excluir minha conta",
        descricao = "Isso apaga a sua conta e todos os seus dados (planejamento, investimentos, metas e histórico). Não dá para desfazer.",
        onDismiss = { if (!ocupado) onDismiss() },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (!loginGoogle) {
                OutlinedTextField(
                    value = senha,
                    onValueChange = { senha = it.take(200) },
                    label = { Text("Sua senha") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedTextField(
                value = confirmacao,
                onValueChange = { confirmacao = it.take(20) },
                label = { Text("Digite EXCLUIR para confirmar") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            erro?.let { Text(it, style = SiteBody, color = SITE_DESTRUCTIVE) }
            RodapeFolha(
                textoSalvar = if (ocupado) "Excluindo..." else "Excluir para sempre",
                habilitado = pronto,
                onSalvar = {
                    scope.launch {
                        ocupado = true
                        erro = null
                        val resultado = withContext(DispatcherIO) {
                            runCatching { api.deleteAccount(if (loginGoogle) null else senha) }
                        }
                        ocupado = false
                        resultado.onSuccess {
                            api.logout()
                            onExcluida()
                        }.onFailure { erro = it.message ?: "Não foi possível excluir a conta. Tente de novo." }
                    }
                },
                onCancelar = { if (!ocupado) onDismiss() },
            )
        }
    }
}
