package com.muvo.app.ui

import com.muvo.app.ui.icons.Lucide
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.muvo.app.data.Installment
import com.muvo.app.data.PlanGroup
import com.muvo.app.data.planGroups
import com.muvo.app.data.vincularParcelamentoAoPlano
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.addInstallment
import com.muvo.app.data.deleteInstallment
import com.muvo.app.data.installments
import com.muvo.app.data.setInstallmentPaid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Parcelamentos: pagar parcelas, criar e excluir. A edição completa fica no site. */
@Composable
fun ParcelamentosScreen(api: MuvoApi, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var erroSalvar by remember { mutableStateOf<String?>(null) }
    var lista by remember { mutableStateOf<List<Installment>>(emptyList()) }
    var grupos by remember { mutableStateOf<List<PlanGroup>>(emptyList()) }
    var vincular by remember { mutableStateOf<Installment?>(null) }
    var reloadTick by remember { mutableIntStateOf(0) }
    var novo by remember { mutableStateOf(false) }
    var excluir by remember { mutableStateOf<Installment?>(null) }

    LaunchedEffect(reloadTick) {
        try {
            lista = withContext(Dispatchers.IO) { api.installments() }
            // Os grupos do Plano são opcionais aqui: sem eles só some a escolha de grupo.
            grupos = withContext(Dispatchers.IO) { runCatching { api.planGroups() }.getOrDefault(emptyList()) }
            error = null
        } catch (e: Exception) {
            error = e.message ?: "Não foi possível carregar os parcelamentos."
        } finally {
            loading = false
        }
    }

    fun submit(block: () -> Unit) {
        scope.launch {
            try {
                withContext(Dispatchers.IO) { block() }
                erroSalvar = null
            } catch (e: Exception) {
                // Guardado à parte: recarregar a lista limpa `error`, e a falha sumia antes de ser vista.
                erroSalvar = e.message ?: "Erro ao salvar. Tente de novo."
            }
            reloadTick += 1
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Parcelamentos", style = SiteHeading, modifier = Modifier.weight(1f))
                TextButton(onClick = onClose) { Text("Fechar") }
            }
        }

        (erroSalvar ?: error)?.let { message ->
            item { Text(message, color = SITE_DESTRUCTIVE, style = SiteSub) }
        }

        item {
            Button(onClick = { novo = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Lucide.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Novo parcelamento", modifier = Modifier.padding(start = 6.dp))
            }
        }

        if (loading) {
            item { CircularProgressIndicator(modifier = Modifier.padding(vertical = 12.dp)) }
        } else if (lista.isEmpty()) {
            item { Text("Nenhum parcelamento cadastrado.", color = SITE_MUTED, style = SiteSub) }
        }

        items(lista, key = { it.id }) { p ->
            SiteCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
                Column(
                    modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 4.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Cabeçalho: descrição, valores e excluir, como o cartão do site.
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.description, style = SiteBodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${moeda(p.totalAmount)} em ${p.installments}x de ${moeda(p.installmentValue)}",
                                style = SiteMicro,
                                color = SITE_MUTED,
                            )
                        }
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape).clickable { excluir = p },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Lucide.Trash2, contentDescription = "Excluir parcelamento", tint = SITE_MUTED, modifier = Modifier.size(16.dp))
                        }
                    }

                    // Passos: − desfaz a última parcela, + paga a próxima, com a barra no meio.
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PassoParcela(Lucide.Minus, "Desfazer última parcela de ${p.description}", enabled = p.paidInstallments > 0) {
                            submit { api.setInstallmentPaid(p.id, p.paidInstallments - 1) }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${p.paidInstallments} de ${p.installments} pagas", style = SiteMicro, color = SITE_MUTED)
                                Text(
                                    if (p.finished) "Quitado" else "faltam ${p.remaining}",
                                    style = SiteMicro,
                                    color = if (p.finished) EMERALD_400 else SITE_MUTED,
                                )
                            }
                            BarraParcelas(
                                fracao = if (p.installments > 0) p.paidInstallments.toFloat() / p.installments else 0f,
                                concluida = p.finished,
                            )
                        }
                        PassoParcela(Lucide.Plus, "Pagar parcela de ${p.description}", enabled = !p.finished) {
                            submit { api.setInstallmentPaid(p.id, p.paidInstallments + 1) }
                        }
                    }

                    // Rodapé: valor de cada parcela e em qual grupo do Plano ela entra, como o site.
                    Row(modifier = Modifier.fillMaxWidth().padding(end = 12.dp), verticalAlignment = Alignment.Bottom) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Por parcela", style = SiteTiny, color = SITE_MUTED)
                            Text(moeda(p.installmentValue), style = SiteBodyStrong)
                        }
                        val grupo = grupos.firstOrNull { it.id == p.planGroupId }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { vincular = p }
                                .heightIn(min = 44.dp)
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Lucide.Layers, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(14.dp))
                            Text(
                                if (grupo != null) "No Plano: ${grupo.name}" else "Lançar no Plano",
                                style = SiteMicro,
                                color = if (grupo != null) EMERALD_400 else SITE_FOREGROUND,
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (novo) {
        NovoParcelamentoDialog(
            grupos = grupos,
            onSave = { desc, total, parcelas, pagas, inicio, grupoId ->
                novo = false
                submit { api.addInstallment(desc, total, parcelas, pagas, inicio, grupoId) }
            },
            onDismiss = { novo = false },
        )
    }

    vincular?.let { alvo ->
        VincularPlanoSheet(
            parcelamento = alvo,
            grupos = grupos,
            onSave = { grupoId, inicio ->
                vincular = null
                submit { api.vincularParcelamentoAoPlano(alvo, grupoId, inicio) }
            },
            onDismiss = { vincular = null },
        )
    }

    excluir?.let { alvo ->
        SiteSheet(
            titulo = "Excluir parcelamento?",
            descricao = "${alvo.description} será apagado. As parcelas lançadas no Plano também somem.",
            onDismiss = { excluir = null },
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { excluir = null }, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SITE_DESTRUCTIVE)
                        .clickable {
                            excluir = null
                            submit { api.deleteInstallment(alvo.id) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Excluir", style = SiteBodyStrong, color = Color.White)
                }
            }
        }
    }
}

private val EMERALD_500 = Color(0xFF10B981)
private val EMERALD_400 = Color(0xFF34D399)

/** Botão quadrado de 44dp com borda fina, usado para pagar e desfazer parcelas. */
@Composable
private fun PassoParcela(icone: ImageVector, descricao: String, enabled: Boolean, onClick: () -> Unit) {
    val forma = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(forma)
            .border(1.dp, SITE_CARD_BORDER, forma)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icone,
            contentDescription = descricao,
            tint = if (enabled) SITE_FOREGROUND else SITE_MUTED.copy(alpha = 0.35f),
            modifier = Modifier.size(16.dp),
        )
    }
}

/** Barra de progresso do parcelamento: trilha `bg-border/60` e preenchimento claro, verde quando quitado. */
@Composable
private fun BarraParcelas(fracao: Float, concluida: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape)
            .background(SITE_TRACK),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fracao.coerceIn(0f, 1f))
                .height(6.dp)
                .clip(CircleShape)
                .background(if (concluida) EMERALD_500 else SITE_FOREGROUND),
        )
    }
}

private val DATA_ISO = Regex("""\d{4}-\d{2}-\d{2}""")

/** Escolha do grupo do Plano: "Fora do Plano" ou um dos grupos, em chips. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EscolhaGrupoPlano(grupos: List<PlanGroup>, escolhido: String?, onEscolher: (String?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SiteRotuloCampo("Lançar no Plano")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FilterChip(selected = escolhido == null, onClick = { onEscolher(null) }, label = { Text("Fora do Plano") })
            grupos.forEach { g ->
                FilterChip(selected = escolhido == g.id, onClick = { onEscolher(g.id) }, label = { Text(g.name, maxLines = 1) })
            }
        }
    }
}

@Composable
private fun NovoParcelamentoDialog(
    grupos: List<PlanGroup>,
    onSave: (String, Double, Int, Int, String?, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var descricao by remember { mutableStateOf("") }
    var total by remember { mutableStateOf("") }
    var parcelas by remember { mutableStateOf("") }
    var pagas by remember { mutableStateOf("0") }
    var inicio by remember { mutableStateOf(LocalDate.now().toString()) }
    var grupoId by remember { mutableStateOf<String?>(null) }
    val totalValor = parseMoeda(total)
    val parcelasNum = parcelas.trim().toIntOrNull()
    val pagasNum = pagas.trim().toIntOrNull()
    val inicioValido = inicio.matches(DATA_ISO)
    val valido = descricao.isNotBlank() && totalValor != null && totalValor > 0 &&
        parcelasNum != null && parcelasNum > 0 && pagasNum != null && pagasNum in 0..parcelasNum &&
        (grupoId == null || inicioValido)

    SiteSheet(titulo = "Novo parcelamento", onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SiteCampo(
                rotulo = "Descrição",
                valor = descricao,
                onValor = { descricao = it.take(80) },
                placeholder = "Ex.: Notebook",
            )
            SiteCampo(
                rotulo = "Valor total",
                valor = total,
                onValor = { total = it },
                prefixo = "R$",
                placeholder = "0,00",
                tecladoNumerico = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SiteCampo(
                    rotulo = "Número de parcelas",
                    valor = parcelas,
                    onValor = { parcelas = it.filter { c -> c.isDigit() }.take(3) },
                    modifier = Modifier.weight(1f),
                    placeholder = "12",
                    tecladoNumerico = true,
                )
                SiteCampo(
                    rotulo = "Parcelas já pagas",
                    valor = pagas,
                    onValor = { pagas = it.filter { c -> c.isDigit() }.take(3) },
                    modifier = Modifier.weight(1f),
                    placeholder = "0",
                    tecladoNumerico = true,
                )
            }
            SiteCampo(
                rotulo = if (grupoId == null) "1ª parcela (AAAA-MM-DD, opcional)" else "1ª parcela (AAAA-MM-DD)",
                valor = inicio,
                onValor = { inicio = it.take(10) },
                placeholder = "AAAA-MM-DD",
            )
            if (grupos.isNotEmpty()) {
                EscolhaGrupoPlano(grupos, grupoId) { grupoId = it }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Button(
                    onClick = {
                        onSave(descricao.trim(), totalValor ?: 0.0, parcelasNum ?: 0, pagasNum ?: 0, inicio.takeIf { inicioValido }, grupoId)
                    },
                    enabled = valido,
                    modifier = Modifier.weight(1f),
                ) { Text("Adicionar") }
            }
        }
    }
}

/** Liga um parcelamento que já existe a um grupo do Plano (ou tira dele). */
@Composable
private fun VincularPlanoSheet(
    parcelamento: Installment,
    grupos: List<PlanGroup>,
    onSave: (String?, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var grupoId by remember { mutableStateOf(parcelamento.planGroupId) }
    var inicio by remember { mutableStateOf(parcelamento.startDate ?: LocalDate.now().toString()) }
    val inicioValido = inicio.matches(DATA_ISO)

    SiteSheet(
        titulo = "Lançar no Plano",
        descricao = "${parcelamento.description}: a parcela entra em cada mês do Plano, no grupo escolhido.",
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (grupos.isEmpty()) {
                Text("Crie um grupo no Plano para lançar as parcelas nele.", style = SiteSub, color = SITE_MUTED)
            } else {
                EscolhaGrupoPlano(grupos, grupoId) { grupoId = it }
                if (grupoId != null) {
                    SiteCampo(
                        rotulo = "1ª parcela (AAAA-MM-DD)",
                        valor = inicio,
                        onValor = { inicio = it.take(10) },
                        placeholder = "AAAA-MM-DD",
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Button(
                    onClick = { onSave(grupoId, if (grupoId != null) inicio else parcelamento.startDate) },
                    enabled = grupos.isNotEmpty() && (grupoId == null || inicioValido),
                    modifier = Modifier.weight(1f),
                ) { Text("Salvar") }
            }
        }
    }
}
