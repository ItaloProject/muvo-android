package com.muvo.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.accountInfo
import com.muvo.app.data.planGroups
import com.muvo.app.plataforma.AoVoltarDoSistema
import com.muvo.app.plataforma.DispatcherIO
import com.muvo.app.recursos.Res
import com.muvo.app.recursos.muvo_bot
import com.muvo.app.tempo.agoraMs
import com.muvo.app.ui.icons.Lucide
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource

/** As cinco abas da navegação inferior, na mesma ordem do site. */
enum class Tab(val label: String) {
    Inicio("Início"),
    Plano("Plano"),
    Investir("Investir"),
    Metas("Metas"),
    Mais("Mais"),
    /** Fora da barra inferior: aberta pela aba Mais. */
    Videos("Vídeos"),
}

private val KEEP_ALIVE = setOf(Tab.Inicio, Tab.Plano, Tab.Investir, Tab.Metas)
private const val TAB_MAX_AGE_MS = 60_000L

/** Controle das abas mantidas vivas: quais já foram abertas e quando uma precisa ser recriada. */
private class KeptTabs {
    private val seen = mutableSetOf<Tab>()
    private val leftAt = HashMap<Tab, Pair<Int, Long>>()
    private val generations = HashMap<Tab, Int>()
    private var lastSelected: Tab? = null

    /** Chamada a cada composição; só age quando a aba selecionada muda. */
    fun onSelect(tab: Tab, writeVersion: Int) {
        if (tab == lastSelected) return
        val now = agoraMs()
        lastSelected?.let { leftAt[it] = writeVersion to now }
        leftAt[tab]?.let { (version, at) ->
            if (version != writeVersion || now - at > TAB_MAX_AGE_MS) generations[tab] = generation(tab) + 1
        }
        leftAt.remove(tab)
        seen.add(tab)
        lastSelected = tab
    }

    fun visited(t: Tab, current: Tab) = t == current || t in seen
    fun generation(t: Tab) = generations[t] ?: 0
}

@Composable
fun AppShell(
    api: MuvoApi,
    name: String,
    onLogout: () -> Unit,
    diasDeTeste: Int = 0,
    /** Plano Completo / teste: mostra o FAB do assistente. */
    botEnabled: Boolean = false,
) {
    var tab by remember { mutableStateOf(Tab.Inicio) }
    var botOpen by remember { mutableStateOf(false) }
    var genieOpen by remember { mutableStateOf(false) }
    var userId by remember { mutableStateOf("") }
    // Pergunta que abre o assistente pronta (vem do simulador); nula quando o assistente é aberto normalmente.
    var perguntaBot by remember { mutableStateOf<String?>(null) }
    var parcelamentosOpen by remember { mutableStateOf(false) }
    var avisosOpen by remember { mutableStateOf(false) }
    val planoBoard = rememberPlanoBoardState()
    // Com o teclado aberto, a barra e o FAB somem para o campo editado não ficar coberto.
    val tecladoAberto = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    LaunchedEffect(Unit) {
        userId = withContext(DispatcherIO) { runCatching { api.accountInfo().userId }.getOrDefault("") }
    }

    // Chat fora de Dialog: na Window da Activity os insets do IME funcionam; no Dialog afundava no teclado.
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = { if (diasDeTeste > 0) FaixaTeste(diasDeTeste) },
            bottomBar = {
                if (!tecladoAberto && !botOpen && !genieOpen) {
                    NavigationBar(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface) {
                        Tab.entries.filter { it != Tab.Videos }.forEach { item ->
                            NavigationBarItem(
                                selected = tab == item,
                                onClick = { tab = item },
                                icon = { Icon(iconFor(item), contentDescription = item.label) },
                                label = { Text(item.label) },
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (!tecladoAberto && !botOpen && !genieOpen) {
                    if (tab == Tab.Plano) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (botEnabled) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .shadow(6.dp, CircleShape)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .border(1.dp, SITE_CARD_BORDER, CircleShape)
                                        .clickable { perguntaBot = null; botOpen = true },
                                ) {
                                    Image(
                                        painter = painterResource(Res.drawable.muvo_bot),
                                        contentDescription = "Assistente",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                            PlanGenieFab(onClick = { genieOpen = true })
                        }
                    } else if (botEnabled) {
                        // Botão flutuante do assistente: círculo de 56dp com o avatar do Muvo preenchendo tudo, como o site.
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .shadow(8.dp, CircleShape)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(1.dp, SITE_CARD_BORDER, CircleShape)
                                .clickable { perguntaBot = null; botOpen = true },
                        ) {
                            Image(
                                painter = painterResource(Res.drawable.muvo_bot),
                                contentDescription = "Assistente",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            },
        ) { padding ->
            Box(modifier = Modifier.padding(padding).imePadding()) {
                // As quatro abas de dados ficam vivas depois da primeira visita: trocar de aba é instantâneo
                // e preserva rolagem e filtros. Uma aba só é recriada (e recarrega) se houve escrita ou
                // se ficou mais de 1 min fora de vista.
                val keep = remember { KeptTabs() }
                keep.onSelect(tab, api.writeVersion)
                Tab.entries.filter { it in KEEP_ALIVE && keep.visited(it, tab) }.forEach { t ->
                    key(t, keep.generation(t)) {
                        Box(if (t == tab) Modifier.fillMaxSize() else Modifier.size(0.dp).clipToBounds()) {
                            when (t) {
                                Tab.Inicio -> HomeScreen(api, name)
                                Tab.Plano -> PlanoScreen(api, ativa = t == tab, board = planoBoard)
                                Tab.Investir -> InvestirScreen(
                                api,
                                onPerguntarBot = if (botEnabled) {
                                    { pergunta -> perguntaBot = pergunta; botOpen = true }
                                } else {
                                    null
                                },
                            )
                                Tab.Metas -> MetasScreen(
                                api,
                                onIrInvestir = { tab = Tab.Investir },
                                botEnabled = botEnabled,
                            )
                                else -> Unit
                            }
                        }
                    }
                }
                when (tab) {
                    Tab.Videos -> VideosScreen()
                    Tab.Mais -> MoreScreen(
                        api = api,
                        name = name,
                        onLogout = onLogout,
                        onAbrirAba = { tab = it },
                        onOpenVideos = { tab = Tab.Videos },
                        onOpenParcelamentos = { parcelamentosOpen = true },
                        onOpenAvisos = { avisosOpen = true },
                    )
                    else -> Unit
                }
            }
        }

        if (botOpen) {
            AoVoltarDoSistema {
                botOpen = false
                perguntaBot = null
            }
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f),
                color = SITE_BACKGROUND,
            ) {
                BotScreen(
                    api = api,
                    tela = tab.label,
                    perguntaInicial = perguntaBot,
                    onClose = { botOpen = false; perguntaBot = null },
                    onOpenInvestir = {
                        botOpen = false
                        tab = Tab.Investir
                    },
                )
            }
        }

        if (genieOpen) {
            AoVoltarDoSistema { genieOpen = false }
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f),
                color = SITE_BACKGROUND,
            ) {
                PlanGenieOverlay(
                    api = api,
                    userId = userId,
                    month = planoBoard.month,
                    monthLabel = runCatching { mesLabel(planoBoard.month) }.getOrDefault(planoBoard.month),
                    salary = planoBoard.incomes.sumOf { it.amount },
                    groups = planoBoard.groups,
                    items = planoBoard.itens,
                    incomes = planoBoard.incomes,
                    colors = PLAN_GROUP_COLORS,
                    onReloadGroups = {
                        val refreshed = withContext(DispatcherIO) { api.planGroups() }
                        planoBoard.groups = refreshed
                    },
                    onReloadItems = {
                        val refreshed = withContext(DispatcherIO) { api.planItems(planoBoard.month) }
                        planoBoard.itens = refreshed
                    },
                    onIncomes = { planoBoard.incomes = it },
                    onClose = { genieOpen = false },
                )
            }
        }
    }

    if (avisosOpen) {
        Dialog(
            onDismissRequest = { avisosOpen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = androidx.compose.material3.MaterialTheme.colorScheme.background) {
                AvisosScreen(api = api, onClose = { avisosOpen = false })
            }
        }
    }

    if (parcelamentosOpen) {
        Dialog(
            onDismissRequest = { parcelamentosOpen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = androidx.compose.material3.MaterialTheme.colorScheme.background) {
                ParcelamentosScreen(api = api, onClose = { parcelamentosOpen = false })
            }
        }
    }
}

private fun iconFor(tab: Tab) = when (tab) {
    Tab.Inicio -> Lucide.Home
    Tab.Plano -> Lucide.CalendarDays
    Tab.Investir -> Lucide.TrendingUp
    Tab.Metas -> Lucide.Target
    Tab.Mais -> Lucide.Menu
    Tab.Videos -> Lucide.Menu
}
