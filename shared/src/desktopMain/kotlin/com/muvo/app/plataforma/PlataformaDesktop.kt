package com.muvo.app.plataforma

import androidx.compose.runtime.Composable
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import java.awt.Desktop
import java.io.File
import java.net.URI
import java.util.prefs.Preferences
import javax.swing.JOptionPane

/** Guarda textos pequenos nas preferências do usuário do sistema (no Windows, o registro). */
actual class Armazenamento actual constructor(nome: String) {
    private val prefs: Preferences = Preferences.userRoot().node("com/muvo/desktop/$nome")

    actual fun ler(chave: String): String? = prefs.get(chave, null)

    actual fun gravar(chave: String, valor: String?) {
        if (valor == null) prefs.remove(chave) else prefs.put(chave, valor)
        prefs.flush()
    }
}

actual fun abrirLink(url: String) {
    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
        Desktop.getDesktop().browse(URI(url))
    }
}

actual fun compartilharImagem(bytes: ByteArray, nome: String, texto: String) {
    val arquivo = File(System.getProperty("java.io.tmpdir"), nome).apply { writeBytes(bytes) }
    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
        Desktop.getDesktop().open(arquivo)
    }
}

actual fun salvarImagem(bytes: ByteArray, nome: String): Boolean {
    val pasta = File(System.getProperty("user.home"), "Downloads").apply { mkdirs() }
    File(pasta, nome).writeBytes(bytes)
    return true
}

actual fun copiarImagem(bytes: ByteArray, nome: String): Boolean = false

actual fun copiarTexto(texto: String) {
    java.awt.Toolkit.getDefaultToolkit().systemClipboard.setContents(java.awt.datatransfer.StringSelection(texto), null)
}

actual fun abrirPdf(bytes: ByteArray, nome: String) {
    val arquivo = File(System.getProperty("java.io.tmpdir"), nome).apply { writeBytes(bytes) }
    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
        Desktop.getDesktop().open(arquivo)
    }
}

actual fun mostrarAviso(texto: String) {
    JOptionPane.showMessageDialog(null, texto)
}

@Composable
actual fun PrepararDialogParaTeclado() = Unit

@Composable
actual fun AoVoltarDoSistema(habilitado: Boolean, onVoltar: () -> Unit) = Unit

actual val DispatcherIO: CoroutineDispatcher = Dispatchers.IO

actual fun registrarLog(mensagem: String) {
    println(mensagem)
}

/** Versão de conferência no computador: usa as preferências do usuário do sistema, sem cifra extra. */
actual class ArmazenamentoSeguro actual constructor(nome: String) {
    private val base = Armazenamento(nome)

    actual fun ler(chave: String): String? = base.ler(chave)

    actual fun gravar(chave: String, valor: String?) = base.gravar(chave, valor)
}

actual fun loginGoogleDisponivel(): Boolean = false

actual suspend fun entrarComGoogle(): ResultadoGoogle = ResultadoGoogle.Erro("Entrar com o Google não está disponível na versão de conferência.")

actual fun lojaDisponivel(): Boolean = false

actual suspend fun planosDaLoja(produtoIds: List<String>): List<PlanoDaLoja> = emptyList()

actual suspend fun comprarPlano(produtoId: String, contaId: String): ResultadoCompra = ResultadoCompra.Erro("Compra indisponível na versão de conferência.")

actual suspend fun comprasAtivasDaLoja(): List<ResultadoCompra.Ok> = emptyList()
