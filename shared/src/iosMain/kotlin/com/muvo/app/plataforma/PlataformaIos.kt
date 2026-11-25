package com.muvo.app.plataforma

import androidx.compose.runtime.Composable
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import platform.Foundation.NSData
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUserDefaults
import platform.Foundation.create
import platform.Foundation.writeToFile
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIAlertAction
import platform.UIKit.UIAlertActionStyleDefault
import platform.UIKit.UIAlertController
import platform.UIKit.UIAlertControllerStyleAlert
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** Guarda textos pequenos no aparelho com o NSUserDefaults. O nome vira prefixo da chave. */
actual class Armazenamento actual constructor(private val nome: String) {
    private val padrao = NSUserDefaults.standardUserDefaults

    private fun chaveCompleta(chave: String) = "$nome.$chave"

    actual fun ler(chave: String): String? = padrao.stringForKey(chaveCompleta(chave))

    actual fun gravar(chave: String, valor: String?) {
        if (valor == null) padrao.removeObjectForKey(chaveCompleta(chave)) else padrao.setObject(valor, forKey = chaveCompleta(chave))
    }
}

/** Controlador que está na frente, para apresentar folhas e alertas por cima do app. */
private fun controladorDoTopo(): UIViewController? {
    var controlador = UIApplication.sharedApplication.keyWindow?.rootViewController
    while (controlador?.presentedViewController != null) {
        controlador = controlador.presentedViewController
    }
    return controlador
}

private fun naThreadPrincipal(bloco: () -> Unit) {
    dispatch_async(dispatch_get_main_queue()) { bloco() }
}

actual fun abrirLink(url: String) {
    val alvo = NSURL.URLWithString(url) ?: return
    naThreadPrincipal {
        UIApplication.sharedApplication.openURL(alvo, options = emptyMap<Any?, Any>(), completionHandler = null)
    }
}

@OptIn(ExperimentalForeignApi::class)
actual fun abrirPdf(bytes: ByteArray, nome: String) {
    if (bytes.isEmpty()) return
    val caminho = NSTemporaryDirectory().trimEnd('/') + "/" + nome
    val dados = bytes.usePinned { pinned -> NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong()) }
    dados.writeToFile(caminho, atomically = true)
    val arquivo = NSURL.fileURLWithPath(caminho)
    naThreadPrincipal {
        // A folha de compartilhar oferece "Abrir no Livros", "Salvar em Arquivos", imprimir e enviar.
        val folha = UIActivityViewController(activityItems = listOf(arquivo), applicationActivities = null)
        controladorDoTopo()?.presentViewController(folha, animated = true, completion = null)
    }
}

@OptIn(ExperimentalForeignApi::class)
actual fun compartilharImagem(bytes: ByteArray, nome: String, texto: String) {
    if (bytes.isEmpty()) return
    val caminho = NSTemporaryDirectory().trimEnd('/') + "/" + nome
    val dados = bytes.usePinned { pinned -> NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong()) }
    dados.writeToFile(caminho, atomically = true)
    val arquivo = NSURL.fileURLWithPath(caminho)
    naThreadPrincipal {
        // Imagem e texto juntos: o WhatsApp usa o texto como legenda.
        val folha = UIActivityViewController(activityItems = listOf(arquivo, texto), applicationActivities = null)
        controladorDoTopo()?.presentViewController(folha, animated = true, completion = null)
    }
}

@OptIn(ExperimentalForeignApi::class)
actual fun salvarImagem(bytes: ByteArray, nome: String): Boolean {
    // A folha de compartilhar oferece "Salvar imagem" sem pedir permissão da galeria ao app.
    compartilharImagem(bytes, nome, "")
    return false
}

@OptIn(ExperimentalForeignApi::class)
actual fun copiarImagem(bytes: ByteArray, nome: String): Boolean {
    if (bytes.isEmpty()) return false
    val dados = bytes.usePinned { pinned -> NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong()) }
    val imagem = platform.UIKit.UIImage(data = dados)
    platform.UIKit.UIPasteboard.generalPasteboard.image = imagem
    return true
}

actual fun copiarTexto(texto: String) {
    platform.UIKit.UIPasteboard.generalPasteboard.string = texto
}

actual fun mostrarAviso(texto: String) {
    naThreadPrincipal {
        val alerta = UIAlertController.alertControllerWithTitle(title = null, message = texto, preferredStyle = UIAlertControllerStyleAlert)
        alerta.addAction(UIAlertAction.actionWithTitle(title = "OK", style = UIAlertActionStyleDefault, handler = null))
        controladorDoTopo()?.presentViewController(alerta, animated = true, completion = null)
    }
}

@Composable
actual fun PrepararDialogParaTeclado() = Unit

@Composable
actual fun AoVoltarDoSistema(habilitado: Boolean, onVoltar: () -> Unit) = Unit

// No iOS não há um pool separado para I/O; as chamadas de rede bloqueantes rodam no pool padrão.
actual val DispatcherIO: CoroutineDispatcher = Dispatchers.Default

actual fun registrarLog(mensagem: String) {
    platform.Foundation.NSLog("%s", mensagem)
}

/**
 * Por enquanto igual ao [Armazenamento] (NSUserDefaults). Antes de publicar no iOS, trocar pelo Keychain
 * (SecItemAdd / SecItemCopyMatching), que precisa ser testado em um Mac.
 */
actual class ArmazenamentoSeguro actual constructor(nome: String) {
    private val base = Armazenamento("${nome}-seguro")

    actual fun ler(chave: String): String? = base.ler(chave)

    actual fun gravar(chave: String, valor: String?) = base.gravar(chave, valor)
}

// "Entrar com o Google" no iOS fica para depois: a Apple exige também "Entrar com a Apple" quando há login de terceiros.
actual fun loginGoogleDisponivel(): Boolean = false

actual suspend fun entrarComGoogle(): ResultadoGoogle = ResultadoGoogle.Erro("Entrar com o Google ainda não está disponível neste aparelho.")

// Assinatura no iOS (StoreKit) fica para quando o app for para a App Store.
actual fun lojaDisponivel(): Boolean = false

actual suspend fun planosDaLoja(produtoIds: List<String>): List<PlanoDaLoja> = emptyList()

actual suspend fun comprarPlano(produtoId: String, contaId: String): ResultadoCompra = ResultadoCompra.Erro("Compra indisponível neste aparelho.")

actual suspend fun comprasAtivasDaLoja(): List<ResultadoCompra.Ok> = emptyList()
