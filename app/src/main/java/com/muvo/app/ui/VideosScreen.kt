package com.muvo.app.ui

import com.muvo.app.ui.icons.Lucide
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.muvo.app.data.QUICK_MAX_SECONDS
import com.muvo.app.data.TRACKS
import com.muvo.app.data.Track
import com.muvo.app.data.Video
import com.muvo.app.data.durationSeconds

/** Aba Vídeos: a mesma curadoria do site, com resumos (até 10 min) e aulas completas. */
@Composable
fun VideosScreen() {
    var quick by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    val context = LocalContext.current

    val q = query.trim().lowercase()
    fun matches(v: Video): Boolean =
        q.isEmpty() || v.title.lowercase().contains(q) || v.description.lowercase().contains(q) || v.channel.lowercase().contains(q)

    fun inTab(v: Video): Boolean = (durationSeconds(v.duration) <= QUICK_MAX_SECONDS) == quick

    val visible: List<Pair<Track, List<Video>>> = TRACKS
        .map { track -> track to track.videos.filter { inTab(it) && matches(it) } }
        .filter { it.second.isNotEmpty() }
    val quickCount = TRACKS.sumOf { t -> t.videos.count { durationSeconds(it.duration) <= QUICK_MAX_SECONDS } }
    val totalCount = TRACKS.sumOf { it.videos.size }
    val longCount = totalCount - quickCount

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = quick,
                    onClick = { quick = true },
                    label = { Text("Resumos rápidos ($quickCount)") },
                )
                FilterChip(
                    selected = !quick,
                    onClick = { quick = false },
                    label = { Text("Aulas completas ($longCount)") },
                )
            }
        }

        if (visible.isEmpty()) {
            item {
                Text(
                    "Nada encontrado para \"${query.trim()}\".",
                    color = SITE_MUTED,
                    style = SiteBody,
                )
            }
        }

        items(visible, key = { it.first.id }) { entry ->
            val track = entry.first
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(track.icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(track.title, style = SiteCardTitle.copy(fontSize = 20.sp, lineHeight = 24.sp))
                        Text(track.subtitle, style = SiteSub, color = SITE_MUTED)
                    }
                }
                entry.second.forEach { video ->
                    VideoCard(video) {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=${video.youtubeId}"))
                        context.startActivity(intent)
                    }
                }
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
                modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).clickable { onQuery("") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Lucide.X, contentDescription = "Limpar pesquisa", tint = SITE_MUTED, modifier = Modifier.size(16.dp))
            }
        }
    }
}
