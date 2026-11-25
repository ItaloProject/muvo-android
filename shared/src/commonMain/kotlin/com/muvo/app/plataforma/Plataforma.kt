package com.muvo.app.plataforma

import androidx.compose.runtime.Composable

/*
 * Tudo o que muda de uma plataforma para outra fica aqui, atrás de funções pequenas.
 * O resto do app (telas, cálculos, rede) é Kotlin comum e roda igual no Android e no iOS.
 */

/** Guarda textos pequenos no aparelho (sessão, mês do Plano). O nome separa um arquivo do outro. */
expect class Armazenamento(nome: String) {
    fun ler(chave: String): String?

    /** Valor nulo apaga a chave. */
    fun gravar(chave: String, valor: String?)
}

/** Abre um endereço no navegador ou no aplicativo certo (YouTube, por exemplo). */
expect fun abrirLink(url: String)

/** Mostra um PDF ao usuário: visualizador do aparelho no Android, folha de compartilhar no iOS. */
expect fun abrirPdf(bytes: ByteArray, nome: String)

/** Abre a folha de compartilhar do aparelho com uma imagem PNG e um texto (a legenda, no WhatsApp). */
expect fun compartilharImagem(bytes: ByteArray, nome: String, texto: String)

/** Copia um texto para a área de transferência. */
expect fun copiarTexto(texto: String)

/** Salva a imagem no aparelho (galeria). Devolve true se salvou direto; false se abriu a folha de compartilhar para a pessoa salvar. */
expect fun salvarImagem(bytes: ByteArray, nome: String): Boolean

/** Copia a imagem para a área de transferência. Devolve false se o aparelho não permitir. */
expect fun copiarImagem(bytes: ByteArray, nome: String): Boolean

/** Aviso curto na tela. */
expect fun mostrarAviso(texto: String)

/**
 * No Android, o Dialog do chat não deve usar adjustResize (senão o Compose aplica
 * imePadding em cima e nasce um vão preto entre o campo e o teclado).
 * No iOS/desktop não faz nada.
 */
@Composable
expect fun PrepararDialogParaTeclado()

/**
 * Intercepta o botão/gesto Voltar do sistema enquanto [habilitado].
 * No Android usa BackHandler; no iOS/desktop não faz nada.
 */
@Composable
expect fun AoVoltarDoSistema(habilitado: Boolean = true, onVoltar: () -> Unit)

/** Onde rodam as chamadas de rede (bloqueantes) e outras tarefas pesadas, fora da thread principal. */
expect val DispatcherIO: kotlinx.coroutines.CoroutineDispatcher

/** Escreve uma linha no log do sistema (Logcat no Android, console no iOS e no desktop). */
expect fun registrarLog(mensagem: String)

/**
 * Guarda segredos curtos (a sessão) cifrados no aparelho. No Android usa o Android Keystore.
 * Quem já tinha a sessão em texto puro no [Armazenamento] com o mesmo nome é migrado na primeira leitura.
 */
expect class ArmazenamentoSeguro(nome: String) {
    fun ler(chave: String): String?

    /** Valor nulo apaga a chave. */
    fun gravar(chave: String, valor: String?)
}

/** Resultado de "Entrar com o Google". */
sealed class ResultadoGoogle {
    /** ID token do Google: o app o manda ao servidor, que confere a assinatura. */
    data class Ok(val idToken: String) : ResultadoGoogle()

    /** A pessoa fechou a tela do Google sem escolher uma conta. */
    data object Cancelado : ResultadoGoogle()

    data class Erro(val mensagem: String) : ResultadoGoogle()
}

/** Esta plataforma tem "Entrar com o Google" configurado? (No Android depende do ID de cliente do Google Cloud.) */
expect fun loginGoogleDisponivel(): Boolean

/** Abre a escolha de conta do Google e devolve o ID token. */
expect suspend fun entrarComGoogle(): ResultadoGoogle

/** Plano vendido pela loja, com o preço já formatado pela loja (a Google Play decide moeda e arredondamento). */
data class PlanoDaLoja(val produtoId: String, val titulo: String, val preco: String)

/** Resultado de uma compra feita na loja. */
sealed class ResultadoCompra {
    /** Comprou: o token é o que o servidor confere na Google Play antes de liberar o acesso. */
    data class Ok(val produtoId: String, val purchaseToken: String) : ResultadoCompra()

    data object Cancelada : ResultadoCompra()

    /** Pagamento ainda em análise (boleto, Pix pendente): o acesso só libera quando o Google confirmar. */
    data object Pendente : ResultadoCompra()

    data class Erro(val mensagem: String) : ResultadoCompra()
}

/** A loja (Google Play Billing) está disponível neste aparelho? */
expect fun lojaDisponivel(): Boolean

/** Planos e preços como a loja mostra. Lista vazia se a loja não responder. */
expect suspend fun planosDaLoja(produtoIds: List<String>): List<PlanoDaLoja>

/** Abre a compra na loja. `contaId` é o identificador da conta que o servidor confere depois. */
expect suspend fun comprarPlano(produtoId: String, contaId: String): ResultadoCompra

/** Assinaturas ativas deste aparelho na loja (para restaurar a compra depois de reinstalar o app). */
expect suspend fun comprasAtivasDaLoja(): List<ResultadoCompra.Ok>
