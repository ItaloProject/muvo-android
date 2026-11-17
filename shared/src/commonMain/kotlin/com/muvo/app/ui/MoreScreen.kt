package com.muvo.app.ui

import com.muvo.app.plataforma.abrirLink
import com.muvo.app.plataforma.lojaDisponivel

import com.muvo.app.plataforma.DispatcherIO

import com.muvo.app.ui.icons.Lucide
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.clip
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

/**
 * Aba Mais, igual à folha "Todas as páginas" do PWA: as páginas agrupadas em grade de 2 colunas.
 * Configurações abre a conta (perfil, WhatsApp, senha e sair), como a página /configuracoes do site.
 */
@Composable
fun MoreScreen(
    api: MuvoApi,
    name: String,
    onLogout: () -> Unit,
    onAbrirAba: (Tab) -> Unit,
    onOpenVideos: () -> Unit,
    onOpenParcelamentos: () -> Unit,
    onOpenAvisos: () -> Unit,
) {
    var emConfiguracoes by remember { mutableStateOf(false) }
    if (emConfiguracoes) {
        ConfiguracoesScreen(api = api, name = name, onLogout = onLogout, onVoltar = { emConfiguracoes = false })
        return
    }

    val grupos = listOf(
        GrupoPaginas("INÍCIO", listOf(Pagina("Dashboard", Lucide.Home) { onAbrirAba(Tab.Inicio) })),
        GrupoPaginas(
            "FINANÇAS",
            listOf(
                Pagina("Planejamento", Lucide.CalendarDays) { onAbrirAba(Tab.Plano) },
                Pagina("Parcelamentos", Lucide.Receipt, onOpenParcelamentos),
                Pagina("Relatórios", Lucide.LineChart, null),
            ),
        ),
        GrupoPaginas(
            "INVESTIMENTOS",
            listOf(
                Pagina("Investir", Lucide.TrendingUp) { onAbrirAba(Tab.Investir) },
                Pagina("Metas", Lucide.Target) { onAbrirAba(Tab.Metas) },
                Pagina("Proventos", Lucide.CalendarCheck, null),
                Pagina("Imposto de Renda", Lucide.Landmark, null),
            ),
        ),
        GrupoPaginas(
            "APRENDA E SIMULE",
            listOf(
                Pagina("Vídeos", Lucide.PlayCircle, onOpenVideos),
                Pagina("Simular", Lucide.Calculator) { onAbrirAba(Tab.Investir) },
            ),
        ),
        GrupoPaginas(
            "SISTEMA",
            listOf(
                Pagina("Avisos", Lucide.Bell, onOpenAvisos),
                Pagina("Configurações", Lucide.SlidersHorizontal) { emConfiguracoes = true },
            ),
        ),
    )

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { Text("Todas as páginas", style = SiteHeading) }
        grupos.forEach { grupo ->
            // Como o PWA: título do grupo e linhas de 2 células com 8 dp entre elas.
            item(key = "grupo-${grupo.titulo}") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(grupo.titulo, style = SiteGroupTitle, color = SITE_MUTED)
                    grupo.paginas.chunked(2).forEach { linha ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            linha.forEach { pagina -> CelulaPagina(pagina, Modifier.weight(1f)) }
                            if (linha.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

private class Pagina(val rotulo: String, val icone: ImageVector, val acao: (() -> Unit)?)

private class GrupoPaginas(val titulo: String, val paginas: List<Pagina>)

/** Célula da grade, como o botão do PWA: borda fina, ícone e nome. Sem tela no app, mostra "Em breve". */
@Composable
private fun CelulaPagina(pagina: Pagina, modifier: Modifier = Modifier) {
    val forma = RoundedCornerShape(12.dp)
    val disponivel = pagina.acao != null
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(forma)
            .background(SITE_CARD_BG, forma)
            .border(1.dp, SITE_CARD_BORDER, forma)
            .then(pagina.acao?.let { acao -> Modifier.clickable(onClick = acao) } ?: Modifier)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            pagina.icone,
            contentDescription = null,
            tint = if (disponivel) SITE_FOREGROUND.copy(alpha = 0.8f) else SITE_MUTED,
            modifier = Modifier.size(16.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(pagina.rotulo, style = SiteSub, fontWeight = FontWeight.SemiBold, color = if (disponivel) SITE_FOREGROUND else SITE_MUTED, maxLines = 1)
            if (!disponivel) Text("Em breve", style = SiteTiny, color = SITE_MUTED)
        }
    }
}

/** Configurações: conta, assinatura, perfil de investidor, WhatsApp, senha e sair. */
@Composable
private fun ConfiguracoesScreen(api: MuvoApi, name: String, onLogout: () -> Unit, onVoltar: () -> Unit) {
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<AccountInfo?>(null) }
    var profile by remember { mutableStateOf<String?>(null) }
    var whatsapp by remember { mutableStateOf<WhatsappStatus?>(null) }
    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }
    var changingPassword by remember { mutableStateOf(false) }
    var excluindoConta by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        try {
            val data = withContext(DispatcherIO) {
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
        item {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onVoltar).heightIn(min = 44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Lucide.ArrowLeft, contentDescription = "Voltar", tint = SITE_MUTED, modifier = Modifier.size(16.dp))
                Text("Todas as páginas", style = SiteSub, color = SITE_MUTED)
            }
        }
        item { Text("Configurações", style = SiteHeading) }

        message?.let { text ->
            item { Text(text, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }

        item {
            SiteCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("CONTA", style = SiteLabel, color = SITE_MUTED)
                    Text((info?.name ?: name).ifBlank { "investidor" }, style = SiteStat)
                    if (loading) {
                        CarregandoRato(tamanho = 56.dp, comBarra = false)
                    } else {
                        val assinatura = when {
                            info?.trialActive == true -> {
                                val dias = info?.trialDaysLeft ?: 0
                                if (dias <= 1) "Teste grátis: último dia" else "Teste grátis: faltam $dias dias"
                            }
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
                                            withContext(DispatcherIO) { api.setRiskProfile(p) }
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

        // Assinatura pela Google Play: quem assinou pelo app gerencia (cancela, troca a forma de pagamento) na loja.
        if (lojaDisponivel() && info?.billingDisponivel == true && info?.trialActive != true && info?.plan != "teste") {
            item {
                SiteRow("Gerenciar assinatura na Google Play", Lucide.ExternalLink) {
                    abrirLink("https://play.google.com/store/account/subscriptions?package=com.muvo.app")
                }
            }
        }
        // Quem entrou com o Google não tem senha para trocar.
        if (info?.loginGoogle != true) {
            item {
                SiteRow("Trocar senha", Lucide.Pencil) { changingPassword = true }
            }
        }
        item {
            SiteRow("Sair", Lucide.LogOut, color = SITE_DESTRUCTIVE, onClick = onLogout)
        }
        item {
            SiteRow("Excluir minha conta", Lucide.Trash2, color = SITE_DESTRUCTIVE) { excluindoConta = true }
        }
    }

    if (excluindoConta) {
        ExcluirContaSheet(
            api = api,
            loginGoogle = info?.loginGoogle == true,
            onExcluida = onLogout,
            onDismiss = { excluindoConta = false },
        )
    }

    if (changingPassword) {
        PasswordDialog(
            onSave = { atual, nova ->
                changingPassword = false
                scope.launch {
                    try {
                        withContext(DispatcherIO) { api.changePassword(atual, nova) }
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
    val valido = atual.isNotBlank() && nova.length >= 8 && nova == confirmacao

    SiteSheet(titulo = "Alterar Senha", onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CampoSenha(atual, { atual = it }, "Senha atual", mostrarAtual) { mostrarAtual = !mostrarAtual }
            CampoSenha(nova, { nova = it }, "Nova senha (mín. 8 caracteres)", mostrarNova) { mostrarNova = !mostrarNova }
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
