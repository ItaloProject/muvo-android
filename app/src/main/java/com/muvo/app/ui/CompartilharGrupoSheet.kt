package com.muvo.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.muvo.app.data.LEGENDA_MAX
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.PlanGroup
import com.muvo.app.data.PlanItem
import com.muvo.app.data.corpoDaImagemDoGrupo
import com.muvo.app.data.linkWhatsApp
import com.muvo.app.data.textoDoGrupoParaWhatsApp
import com.muvo.app.ui.icons.Lucide
import kotlinx.coroutines.withContext
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers

/** Mostra *negrito* e _itálico_ como o WhatsApp vai exibir. */
private fun prever(texto: String): AnnotatedString = buildAnnotatedString {
    texto.split("\n").forEachIndexed { indice, linha ->
        if (indice > 0) append("\n")
        var i = 0
        while (i < linha.length) {
            val c = linha[i]
            val fim = if (c == '*' || c == '_') linha.indexOf(c, i + 1) else -1
            if (fim > i + 1) {
                val trecho = linha.substring(i + 1, fim)
                if (c == '*') withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(trecho) }
                else withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = SITE_MUTED)) { append(trecho) }
                i = fim + 1
            } else {
                append(c)
                i++
            }
        }
    }
}

private fun slug(texto: String): String =
    java.text.Normalizer.normalize(texto, java.text.Normalizer.Form.NFD).filter { it.category != CharCategory.NON_SPACING_MARK }.lowercase().map { if (it in 'a'..'z' || it in '0'..'9') it else '-' }
        .joinToString("").replace(Regex("-+"), "-").trim('-')

/**
 * Compartilhar um grupo do Plano, como no site: imagem com a marca Muvo, a mensagem em texto
 * e os botões Copiar texto, Só o texto e Compartilhar imagem e texto.
 */
@Composable
fun CompartilharGrupoSheet(
    api: MuvoApi,
    grupo: PlanGroup,
    itens: List<PlanItem>,
    mes: String,
    onDismiss: () -> Unit,
) {
    val mesPorExtenso = mesLabel(mes)
    val texto = remember(grupo, itens, mes) { textoDoGrupoParaWhatsApp(grupo.name, itens, mesPorExtenso) }
    val legenda = remember(grupo, itens, mes) { textoDoGrupoParaWhatsApp(grupo.name, itens, mesPorExtenso, LEGENDA_MAX) }
    var png by remember { mutableStateOf<ByteArray?>(null) }
    var erro by remember { mutableStateOf<String?>(null) }
    val imagem = remember(png) { png?.let { b -> runCatching { BitmapFactory.decodeByteArray(b, 0, b.size)?.asImageBitmap() }.getOrNull() } }
    val context = LocalContext.current

    // A imagem é gerada ao abrir, para o compartilhamento acontecer logo após o toque.
    LaunchedEffect(grupo.id, mes) {
        try {
            val corpo = corpoDaImagemDoGrupo(grupo.name, grupo.color, itens, mesPorExtenso.lowercase())
            png = withContext(Dispatchers.IO) { api.postBytes("/api/plan-report/group-image", corpo) }
            erro = null
        } catch (e: Exception) {
            erro = e.message ?: "Não foi possível gerar a imagem."
        }
    }

    SiteSheet(
        titulo = "Compartilhar ${grupo.name}",
        descricao = "Imagem com a marca Muvo e o resumo em texto, prontos para o WhatsApp.",
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val formaImagem = RoundedCornerShape(12.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(220.dp)
                    .aspectRatio(4f / 5f)
                    .clip(formaImagem)
                    .background(Color(0xFF0A0A0A))
                    .border(1.dp, SITE_CARD_BORDER, formaImagem),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    imagem != null -> Image(
                        bitmap = imagem,
                        contentDescription = "Resumo do grupo ${grupo.name}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    erro != null -> Text(erro ?: "", style = SiteMicro, color = SITE_MUTED, modifier = Modifier.padding(16.dp))
                    else -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = SITE_MUTED)
                        Text("Gerando imagem…", style = SiteMicro, color = SITE_MUTED)
                    }
                }
            }

            val nomeDoArquivo = "muvo-${slug(grupo.name).ifEmpty { "grupo" }}-${slug(mesPorExtenso)}.png"
            Row(
                modifier = Modifier.align(Alignment.CenterHorizontally).width(220.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        png?.let { bytes ->
                            if (android.os.Build.VERSION.SDK_INT >= 29) {
                                val valores = android.content.ContentValues().apply {
                                    put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, nomeDoArquivo)
                                    put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
                                    put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Muvo")
                                }
                                val destino = context.contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, valores)
                                val gravou = destino != null && context.contentResolver.openOutputStream(destino)?.use { it.write(bytes) } != null
                                Toast.makeText(context, if (gravou) "Imagem salva na galeria." else "Não foi possível salvar a imagem.", Toast.LENGTH_LONG).show()
                            } else {
                                val arquivo = File(context.cacheDir, nomeDoArquivo).apply { writeBytes(bytes) }
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", arquivo)
                                val envio = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri)
                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                context.startActivity(Intent.createChooser(envio, null))
                            }
                        }
                    },
                    enabled = png != null,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Lucide.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text("Baixar", modifier = Modifier.padding(start = 6.dp))
                }
                OutlinedButton(
                    onClick = {
                        png?.let { bytes ->
                            val arquivo = File(context.cacheDir, nomeDoArquivo).apply { writeBytes(bytes) }
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", arquivo)
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newUri(context.contentResolver, "Muvo", uri))
                            Toast.makeText(context, "Imagem copiada. Cole na conversa do WhatsApp.", Toast.LENGTH_LONG).show()
                        }
                    },
                    enabled = png != null,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Lucide.ImageIcon, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text("Copiar", modifier = Modifier.padding(start = 6.dp))
                }
            }

            SiteRotuloCampo("Mensagem")
            val formaMensagem = RoundedCornerShape(topStart = 4.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 12.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp)
                    .clip(formaMensagem)
                    .background(SITE_CARD_BG)
                    .border(1.dp, SITE_CARD_BORDER, formaMensagem)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Text(prever(texto), style = SiteBody)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Muvo", texto))
                        Toast.makeText(context, "Texto copiado. É só colar no WhatsApp.", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Lucide.Copy, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text("Copiar texto", modifier = Modifier.padding(start = 6.dp))
                }
                OutlinedButton(
                    onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(linkWhatsApp(texto)))) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Lucide.MessageCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text("Só o texto", modifier = Modifier.padding(start = 6.dp))
                }
            }

            Button(
                onClick = {
                    png?.let { bytes ->
                        val nome = "muvo-${slug(grupo.name).ifEmpty { "grupo" }}-${slug(mesPorExtenso)}.png"
                        val arquivo = File(context.cacheDir, nome).apply { writeBytes(bytes) }
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", arquivo)
                        val envio = Intent(Intent.ACTION_SEND)
                            .setType("image/png")
                            .putExtra(Intent.EXTRA_STREAM, uri)
                            .putExtra(Intent.EXTRA_TEXT, legenda)
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        context.startActivity(Intent.createChooser(envio, null))
                    }
                },
                enabled = png != null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Lucide.Share2, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Compartilhar imagem e texto", modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}
