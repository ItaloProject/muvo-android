package com.muvo.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.muvo.app.data.QUICK_MAX_SECONDS
import com.muvo.app.data.TRACKS
import com.muvo.app.data.Video
import com.muvo.app.data.durationSeconds
import com.muvo.app.ui.icons.Lucide
import kotlinx.coroutines.launch

/** Como a lista é agrupada: por tema (as trilhas) ou por canal do YouTube. */
private enum class Agrupar { TEMA, CANAL }

/** Um bloco da lista: título, subtítulo, ícone, link do canal (quando agrupado por canal) e os vídeos. */
private class GrupoVideos(
    val id: String,
    val titulo: String,
    val subtitulo: String,
    val icone: ImageVector,
    val canalUrl: String?,
    val videos: List<Video>,
)

/** Texto sem acento e em minúsculas: a busca não depende de acento nem de maiúscula, como no site. */
private fun semAcento(texto: String): String =
    java.text.Normalizer.normalize(texto, java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()

/** Resumo (até 10 min) ou aula completa, conforme a aba. */
private fun naAba(video: Video, resumo: Boolean): Boolean =
    (durationSeconds(video.duration) <= QUICK_MAX_SECONDS) == resumo

private fun abrirLink(context: Context, url: String) {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}

/** Aba Vídeos: a mesma curadoria do site, com resumos (até 10 min), aulas completas, busca e agrupamento. */
@Composable
fun VideosScreen() {
    var resumo by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var agrupar by remember { mutableStateOf(Agrupar.TEMA) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listaEstado = rememberLazyListState()

    val palavras = semAcento(query).split(Regex("\\s+")).filter { it.isNotEmpty() }
    val semBusca = palavras.isEmpty()
    fun casa(video: Video): Boolean {
        if (semBusca) return true
        val texto = semAcento("${video.title} ${video.description} ${video.channel}")
        return palavras.all { texto.contains(it) }
    }

    val todos = TRACKS.flatMap { it.videos }
    val quickCount = todos.count { naAba(it, true) }
    val longCount = todos.count { naAba(it, false) }
    val outraAbaTem = todos.any { naAba(it, !resumo) && casa(it) }

    val grupos: List<GrupoVideos> = if (agrupar == Agrupar.TEMA) {
        TRACKS.map { t ->
            GrupoVideos(t.id, t.title, t.subtitle, t.icon, null, t.videos.filter { naAba(it, resumo) && casa(it) })
        }.filter { it.videos.isNotEmpty() }
    } else {
        val porCanal = todos.filter { naAba(it, resumo) && casa(it) }
            .groupBy { it.channel }
            .toList()
            .sortedWith(compareByDescending<Pair<String, List<Video>>> { it.second.size }.thenBy { it.first })
        // Sem busca, canais com um vídeo só ficam juntos em "Outros canais", para a lista não virar uma fila de grupos de um item.
        val comVarios = porCanal.filter { !semBusca || it.second.size > 1 }
        val sozinhos = if (semBusca) porCanal.filter { it.second.size == 1 }.map { it.second.single() } else emptyList()
        val canais = comVarios.map { (canal, videos) ->
            GrupoVideos(
                id = "canal-" + semAcento(canal).replace(Regex("[^a-z0-9]+"), "-").trim('-'),
                titulo = canal,
                subtitulo = "${videos.size} ${if (videos.size == 1) "vídeo" else "vídeos"} deste canal",
                icone = Lucide.Tv,
                canalUrl = videos.first().channelUrl,
                videos = videos,
            )
        }
        if (sozinhos.isEmpty()) canais else canais + GrupoVideos(
            id = "outros-canais",
            titulo = "Outros canais",
            subtitulo = "${sozinhos.size} canais com um vídeo cada",
            icone = Lucide.Users,
            canalUrl = null,
            videos = sozinhos,
        )
    }

    LazyColumn(
        state = listaEstado,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Itens fixos: 0 título, 1 busca, 2 abas, 3 agrupamento, 4 atalhos. Os grupos começam no 5.
        item {
            Text("Vídeos", style = SiteHeading)
            Text(
                "Vídeos públicos do YouTube para aprender a investir, do básico à renda variável.",
                style = SiteSub,
                color = SITE_MUTED,
            )
        }

        item {
            BuscaVideos(query = query, onQuery = { query = it })
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = resumo,
                    onClick = { resumo = true },
                    label = { Text("Resumos rápidos · até 10 min ($quickCount)") },
                )
                FilterChip(
                    selected = !resumo,
                    onClick = { resumo = false },
                    label = { Text("Aulas completas · mais de 10 min ($longCount)") },
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = agrupar == Agrupar.TEMA,
                    onClick = { agrupar = Agrupar.TEMA },
                    label = { Text("Por tema") },
                )
                FilterChip(
                    selected = agrupar == Agrupar.CANAL,
                    onClick = { agrupar = Agrupar.CANAL },
                    label = { Text("Por canal") },
                )
            }
        }

        if (grupos.isEmpty()) {
            item {
                EstadoVazio(
                    busca = query.trim(),
                    aba = if (resumo) "Resumos rápidos" else "Aulas completas",
                    outraAbaTem = outraAbaTem,
                    outraAba = if (resumo) "Aulas completas" else "Resumos rápidos",
                    onOutraAba = { resumo = !resumo },
                    onLimpar = { query = "" },
                )
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    grupos.forEachIndexed { i, g ->
                        FilterChip(
                            selected = false,
                            onClick = { scope.launch { listaEstado.animateScrollToItem(5 + i) } },
                            label = { Text("${g.titulo} (${g.videos.size})") },
                        )
                    }
                }
            }
            items(grupos, key = { it.id }) { grupo ->
                GrupoBloco(
                    grupo = grupo,
                    onAbrirVideo = { youtubeId -> abrirLink(context, "https://www.youtube.com/watch?v=$youtubeId") },
                    onAbrirCanal = { url -> abrirLink(context, url) },
                )
            }
        }
    }
}

/** Bloco de um grupo: cabeçalho com o nome e, quando agrupado por canal, o botão para abrir o canal. */
@Composable
private fun GrupoBloco(grupo: GrupoVideos, onAbrirVideo: (String) -> Unit, onAbrirCanal: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(grupo.icone, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(grupo.titulo, style = SiteCardTitle.copy(fontSize = 20.sp, lineHeight = 24.sp))
                Text(grupo.subtitulo, style = SiteSub, color = SITE_MUTED)
            }
            grupo.canalUrl?.let { url ->
                OutlinedButton(onClick = { onAbrirCanal(url) }) { Text("Canal") }
            }
        }
        grupo.videos.forEach { video ->
            VideoCard(video) { onAbrirVideo(video.youtubeId) }
        }
    }
}

/** Nada encontrado na aba: mostra a busca, o caminho para a outra aba (se tiver resultado lá) e limpar a pesquisa. */
@Composable
private fun EstadoVazio(
    busca: String,
    aba: String,
    outraAbaTem: Boolean,
    outraAba: String,
    onOutraAba: () -> Unit,
    onLimpar: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            if (busca.isEmpty()) "Nenhum vídeo em $aba." else "Nada encontrado para “$busca” em $aba.",
            style = SiteBody,
            color = SITE_MUTED,
            textAlign = TextAlign.Center,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (outraAbaTem) {
                OutlinedButton(onClick = onOutraAba) { Text("Ver em $outraAba") }
            }
            if (busca.isNotEmpty()) {
                OutlinedButton(onClick = onLimpar) { Text("Limpar pesquisa") }
            }
        }
    }
}

@Composable
private fun VideoCard(video: Video, onOpen: () -> Unit) {
    SiteCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen), padding = 0.dp) {
        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.width(120.dp).height(68.dp).clip(RoundedCornerShape(8.dp))) {
                AsyncImage(
                    model = "https://i.ytimg.com/vi/${video.youtubeId}/mqdefault.jpg",
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(video.title, style = SiteBody, fontWeight = FontWeight.SemiBold, maxLines = 2)
                Text(
                    "${video.channel} · ${video.duration}",
                    style = SiteTiny,
                    color = SITE_MUTED,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Campo de busca no estilo do site: caixa `rounded-xl` com borda fina, ícone de lupa e botão para limpar. */
@Composable
private fun BuscaVideos(query: String, onQuery: (String) -> Unit) {
    val forma = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(SITE_CARD_BG)
            .border(1.dp, SITE_CARD_BORDER, forma)
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Lucide.Search, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(16.dp))
        BasicTextField(
            value = query,
            onValueChange = onQuery,
            singleLine = true,
            textStyle = SiteBody.copy(color = SITE_FOREGROUND),
            cursorBrush = SolidColor(SITE_FOREGROUND),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            decorationBox = { inner ->
                Box(modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text("Pesquisar por assunto ou canal: Selic, cartão, Me Poupe…", style = SiteSub, color = SITE_MUTED)
                    }
                    inner()
                }
            },
            modifier = Modifier.weight(1f),
        )
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).clickable { onQuery("") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Lucide.X, contentDescription = "Limpar pesquisa", tint = SITE_MUTED, modifier = Modifier.size(16.dp))
            }
        }
    }
}
