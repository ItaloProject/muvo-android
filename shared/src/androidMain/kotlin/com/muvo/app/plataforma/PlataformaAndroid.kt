package com.muvo.app.plataforma

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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

actual val DispatcherIO: kotlinx.coroutines.CoroutineDispatcher = kotlinx.coroutines.Dispatchers.IO

actual fun registrarLog(mensagem: String) {
    android.util.Log.i("Muvo", mensagem)
}
