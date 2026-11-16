package com.muvo.app.plataforma

import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

actual fun loginGoogleDisponivel(): Boolean = PlataformaAndroid.googleClientId.isNotBlank()

/**
 * Abre o seletor de contas do Google (Credential Manager) e devolve o ID token.
 * O token só vale para o nosso ID de cliente; o servidor confere a assinatura antes de confiar nele.
 */
actual suspend fun entrarComGoogle(): ResultadoGoogle {
    val clientId = PlataformaAndroid.googleClientId
    if (clientId.isBlank()) return ResultadoGoogle.Erro("Entrar com o Google ainda não está configurado.")
    val atividade = PlataformaAndroid.atividade?.get()
        ?: return ResultadoGoogle.Erro("Não foi possível abrir o Google agora. Tente de novo.")
    return try {
        val pedido = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(clientId).build())
            .build()
        val resposta = CredentialManager.create(atividade).getCredential(atividade, pedido)
        val credencial = resposta.credential
        if (credencial is CustomCredential && credencial.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            ResultadoGoogle.Ok(GoogleIdTokenCredential.createFrom(credencial.data).idToken)
        } else {
            ResultadoGoogle.Erro("Não foi possível entrar com o Google.")
        }
    } catch (e: GetCredentialCancellationException) {
        ResultadoGoogle.Cancelado
    } catch (e: NoCredentialException) {
        ResultadoGoogle.Erro("Nenhuma conta Google encontrada neste aparelho.")
    } catch (e: GoogleIdTokenParsingException) {
        ResultadoGoogle.Erro("Não foi possível entrar com o Google.")
    } catch (e: GetCredentialException) {
        ResultadoGoogle.Erro("Não foi possível entrar com o Google. Tente de novo.")
    }
}
