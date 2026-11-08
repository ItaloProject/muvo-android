package com.muvo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.muvo.app.data.BotActionItem
import com.muvo.app.data.BotMessage
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.botChat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Uma fala da conversa, com os botões sugeridos pela resposta. */
private data class ChatLine(val message: BotMessage, val actions: List<BotActionItem> = emptyList())

private val SUGESTOES = listOf(
    "Visão da carteira" to "Me mostre a visão da minha carteira.",
    "Rebalancear carteira" to "Onde devo aportar este mês?",
    "Avisos" to "Quais são meus avisos agora?",
    "Meta de renda" to "Como está a minha meta de renda?",
)

/** Assistente em tela cheia. A conversa fica só enquanto o app estiver aberto. */
@Composable
fun BotScreen(api: MuvoApi, tela: String, onClose: () -> Unit, onOpenInvestir: () -> Unit) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var lines by remember { mutableStateOf<List<ChatLine>>(emptyList()) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun send(text: String) {
        val question = text.trim()
        if (question.isEmpty() || busy) return
        val updated = lines + ChatLine(BotMessage("user", question))
        lines = updated
        input = ""
        error = null
        busy = true
        scope.launch {
            try {
                val reply = withContext(Dispatchers.IO) { api.botChat(updated.map { it.message }, tela) }
                val text2 = reply.reply.ifBlank { "Não consegui formular uma resposta. Pode reformular a pergunta?" }
                lines = lines + ChatLine(BotMessage("assistant", text2), reply.actions)
            } catch (e: Exception) {
                error = e.message ?: "O assistente está indisponível agora. Tente de novo em instantes."
            } finally {
                busy = false
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("Muvo · Assistente", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Carteira, metas e investimentos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "Fechar assistente") }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (lines.isEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Pergunte sobre a sua carteira, uma conta de rendimento ou a sua meta. Ou toque em uma sugestão:",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SUGESTOES.take(2).forEach { (label, phrase) ->
                                AssistChip(onClick = { send(phrase) }, label = { Text(label) })
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SUGESTOES.drop(2).forEach { (label, phrase) ->
                                AssistChip(onClick = { send(phrase) }, label = { Text(label) })
                            }
                        }
                    }
                }
            }

            items(lines) { line ->
                Bubble(line) { action ->
                    when (action.kind) {
                        "investir", "vender" -> onOpenInvestir()
                        else -> Unit
                    }
                }
            }

            if (busy) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.padding(4.dp), strokeWidth = 2.dp)
                        Text("Pensando…", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            error?.let { message ->
                item { Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.take(2000) },
                placeholder = { Text("Pergunte sobre a sua carteira") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { send(input) }, enabled = !busy && input.isNotBlank()) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar")
            }
        }
    }
}

@Composable
private fun Bubble(line: ChatLine, onAction: (BotActionItem) -> Unit) {
    val mine = line.message.role == "user"
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (mine) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surface)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                annotate(line.message.content),
                color = if (mine) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (line.actions.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                line.actions.forEach { action ->
                    AssistChip(onClick = { onAction(action) }, label = { Text(action.label) })
                }
            }
        }
    }
}

/** Negrito com **texto** e marcadores de lista com "- ", como nas respostas do site. */
private fun annotate(text: String): AnnotatedString {
    val lines = text.lines().map { if (it.startsWith("- ")) "• " + it.drop(2) else it }
    return buildAnnotatedString {
        lines.forEachIndexed { index, line ->
            if (index > 0) append("\n")
            line.split("**").forEachIndexed { i, part ->
                if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(part) } else append(part)
            }
        }
    }
}
