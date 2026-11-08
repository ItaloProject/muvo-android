package com.muvo.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.muvo.app.data.Alerta
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.alertas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Avisos da carteira: os mesmos do site (quedas, dinheiro parado, vencimentos e IR). */
@Composable
fun AvisosScreen(api: MuvoApi, onClose: () -> Unit) {
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var lista by remember { mutableStateOf<List<Alerta>>(emptyList()) }

    LaunchedEffect(Unit) {
        try {
            lista = withContext(Dispatchers.IO) { api.alertas() }
        } catch (e: Exception) {
            error = e.message ?: "Não foi possível carregar os avisos."
        } finally {
            loading = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Avisos", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = onClose) { Text("Fechar") }
            }
        }

        error?.let { message ->
            item { Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }

        if (loading) {
            item { CircularProgressIndicator(modifier = Modifier.padding(vertical = 12.dp)) }
        } else if (lista.isEmpty() && error == null) {
            item {
                Text("Nenhum aviso agora. Tudo certo com a sua carteira.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        items(lista, key = { it.id }) { a ->
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (a.alta) "PRIORIDADE ALTA" else "ATENÇÃO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (a.alta) MaterialTheme.colorScheme.error else Color(0xFFFB923C),
                    )
                    Text(a.titulo, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                    Text(a.detalhe, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
