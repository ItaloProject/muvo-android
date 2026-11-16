package com.muvo.app.plataforma

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val KEYSTORE = "AndroidKeyStore"
private const val TRANSFORMACAO = "AES/GCM/NoPadding"
private const val TAMANHO_TAG_BITS = 128

/**
 * Cifra o valor com AES-GCM, usando uma chave que fica no Android Keystore e não sai do aparelho.
 * O que vai para o disco é Base64(iv + texto cifrado); sem a chave do Keystore, o arquivo não serve para nada.
 */
actual class ArmazenamentoSeguro actual constructor(private val nome: String) {
    private val contexto: Context get() = PlataformaAndroid.contexto
    private val prefs get() = contexto.getSharedPreferences("${nome}_seguro", Context.MODE_PRIVATE)
    private val alias = "muvo_$nome"

    private fun chave(): SecretKey {
        val repositorio = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (repositorio.getKey(alias, null) as? SecretKey)?.let { return it }
        val gerador = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        gerador.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gerador.generateKey()
    }

    private fun cifrar(texto: String): String {
        val cifra = Cipher.getInstance(TRANSFORMACAO).apply { init(Cipher.ENCRYPT_MODE, chave()) }
        val saida = cifra.iv + cifra.doFinal(texto.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(saida, Base64.NO_WRAP)
    }

    private fun decifrar(base64: String): String? = runCatching {
        val bytes = Base64.decode(base64, Base64.NO_WRAP)
        val iv = bytes.copyOfRange(0, 12)
        val cifra = Cipher.getInstance(TRANSFORMACAO).apply {
            init(Cipher.DECRYPT_MODE, chave(), GCMParameterSpec(TAMANHO_TAG_BITS, iv))
        }
        String(cifra.doFinal(bytes, 12, bytes.size - 12), Charsets.UTF_8)
    }.getOrNull()

    actual fun ler(chave: String): String? {
        prefs.getString(chave, null)?.let { guardado ->
            // Se a chave do Keystore se perdeu (restauração de backup, troca de tela de bloqueio), a sessão some e a pessoa entra de novo.
            return decifrar(guardado) ?: run {
                prefs.edit().remove(chave).apply()
                null
            }
        }
        // Migração: a sessão antiga estava em texto puro. Passa para o cofre e apaga a cópia aberta.
        val antigas = contexto.getSharedPreferences(nome, Context.MODE_PRIVATE)
        val antigo = antigas.getString(chave, null) ?: return null
        gravar(chave, antigo)
        antigas.edit().remove(chave).apply()
        return antigo
    }

    actual fun gravar(chave: String, valor: String?) {
        prefs.edit().apply {
            if (valor == null) remove(chave) else putString(chave, cifrar(valor))
        }.apply()
    }
}
