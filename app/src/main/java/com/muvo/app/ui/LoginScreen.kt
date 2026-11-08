package com.muvo.app.ui

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.muvo.app.data.LoginResult
import com.muvo.app.data.MuvoApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LoginScreen(api: MuvoApi, onLoggedIn: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    /** Conta já conectada em outro aparelho: pergunta antes de desconectar o outro. */
    var conflictDevice by remember { mutableStateOf<String?>(null) }

    fun attempt(force: Boolean) {
        scope.launch {
            busy = true
            error = null
            val result = withContext(Dispatchers.IO) {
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

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("MUVO", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
        Text(
            "Entre com a sua conta",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 28.dp),
        )

        Column(modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Usuário") },
                singleLine = true,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Senha") },
                singleLine = true,
                enabled = !busy,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )

            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = { attempt(force = false) },
                enabled = !busy && username.isNotBlank() && password.isNotBlank(),
                colors = ButtonDefaults.buttonColors(),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.padding(2.dp), strokeWidth = 2.dp)
                } else {
                    Text("Entrar", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    conflictDevice?.let { device ->
        AlertDialog(
            onDismissRequest = { conflictDevice = null },
            title = { Text("Conta conectada em outro aparelho") },
            text = { Text("Esta conta está conectada em $device. Desconectar de lá e entrar aqui?") },
            confirmButton = {
                TextButton(onClick = {
                    conflictDevice = null
                    attempt(force = true)
                }) { Text("Desconectar o outro e entrar") }
            },
            dismissButton = {
                TextButton(onClick = { conflictDevice = null }) { Text("Cancelar") }
            },
        )
    }
}
