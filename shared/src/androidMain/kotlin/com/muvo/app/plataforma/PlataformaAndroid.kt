package com.muvo.app.plataforma

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.FileProvider
import java.io.File

/** O app Android entrega o contexto da aplicação aqui, uma vez, ao abrir. */
object PlataformaAndroid {
    private var contextoApp: Context? = null

    /** Tela em primeiro plano: o seletor de conta do Google precisa de uma Activity, não só do contexto da aplicação. */
    @Volatile
    internal var atividade: java.lang.ref.WeakReference<android.app.Activity>? = null

    /** ID de cliente OAuth do tipo "Web" do Google Cloud. Vazio = "Entrar com o Google" desligado. */
    @Volatile
    internal var googleClientId: String = ""

    fun iniciar(context: Context) {
        contextoApp = context.applicationContext
    }

    fun definirAtividade(activity: android.app.Activity?) {
        atividade = activity?.let { java.lang.ref.WeakReference(it) }
    }

    fun configurarGoogle(clientId: String) {
        googleClientId = clientId.trim()
    }

    internal val contexto: Context
        get() = checkNotNull(contextoApp) { "PlataformaAndroid.iniciar(context) não foi chamado." }
}

actual class Armazenamento actual constructor(nome: String) {
    private val prefs = PlataformaAndroid.contexto.getSharedPreferences(nome, Context.MODE_PRIVATE)

    actual fun ler(chave: String): String? = prefs.getString(chave, null)

    actual fun gravar(chave: String, valor: String?) {
        prefs.edit().apply { if (valor == null) remove(chave) else putString(chave, valor) }.apply()
    }
}

actual fun abrirLink(url: String) {
    val context = PlataformaAndroid.contexto
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

actual fun compartilharImagem(bytes: ByteArray, nome: String, texto: String) {
    val context = PlataformaAndroid.contexto
    val arquivo = File(context.cacheDir, nome).apply { writeBytes(bytes) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", arquivo)
    val envio = Intent(Intent.ACTION_SEND)
        .setType("image/png")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .putExtra(Intent.EXTRA_TEXT, texto)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(envio, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

actual fun salvarImagem(bytes: ByteArray, nome: String): Boolean {
    val context = PlataformaAndroid.contexto
    if (android.os.Build.VERSION.SDK_INT < 29) {
        // Sem MediaStore com pasta própria: a folha de compartilhar oferece salvar.
        compartilharImagem(bytes, nome, "")
        return false
    }
    val valores = android.content.ContentValues().apply {
        put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, nome)
        put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Muvo")
    }
    val uri = context.contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, valores) ?: return false
    context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: return false
    return true
}

actual fun copiarImagem(bytes: ByteArray, nome: String): Boolean {
    val context = PlataformaAndroid.contexto
    val arquivo = File(context.cacheDir, nome).apply { writeBytes(bytes) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", arquivo)
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    clipboard.setPrimaryClip(android.content.ClipData.newUri(context.contentResolver, "Muvo", uri))
    return true
}

actual fun copiarTexto(texto: String) {
    val clipboard = PlataformaAndroid.contexto.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Muvo", texto))
}

actual fun abrirPdf(bytes: ByteArray, nome: String) {
    val context = PlataformaAndroid.contexto
    val arquivo = File(context.cacheDir, nome).apply { writeBytes(bytes) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", arquivo)
    context.startActivity(
        Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/pdf")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

actual fun mostrarAviso(texto: String) {
    Toast.makeText(PlataformaAndroid.contexto, texto, Toast.LENGTH_LONG).show()
}

@Composable
actual fun PrepararDialogParaTeclado() {
    val view = LocalView.current
    // SideEffect: reaplica a cada frame — o Dialog às vezes monta a Window depois do primeiro DisposableEffect.
    SideEffect {
        var atual: Any? = view.parent
        while (atual != null) {
            if (atual is DialogWindowProvider) {
                atual.window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
                break
            }
            atual = (atual as? View)?.parent
        }
    }
    DisposableEffect(view) {
        var atual: Any? = view.parent
        var janela: android.view.Window? = null
        while (atual != null) {
            if (atual is DialogWindowProvider) {
                janela = atual.window
                break
            }
            atual = (atual as? View)?.parent
        }
        val anterior = janela?.attributes?.softInputMode
        // Só o Compose sobe o composer; o window não empilha outro adjustResize.
        janela?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        onDispose {
            if (anterior != null) janela?.setSoftInputMode(anterior)
        }
    }
}

@Composable
actual fun AoVoltarDoSistema(habilitado: Boolean, onVoltar: () -> Unit) {
    BackHandler(enabled = habilitado, onBack = onVoltar)
}

actual val DispatcherIO: kotlinx.coroutines.CoroutineDispatcher = kotlinx.coroutines.Dispatchers.IO

actual fun registrarLog(mensagem: String) {
    android.util.Log.i("Muvo", mensagem)
}
