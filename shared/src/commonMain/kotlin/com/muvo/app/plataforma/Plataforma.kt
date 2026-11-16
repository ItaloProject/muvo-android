package com.muvo.app.plataforma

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

/** Aviso curto na tela. */
expect fun mostrarAviso(texto: String)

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
