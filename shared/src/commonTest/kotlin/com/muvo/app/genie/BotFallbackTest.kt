package com.muvo.app.genie

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BotFallbackTest {
    @Test
    fun fallbackSemIaDoServidorEReconhecido() {
        assertTrue(ehFallbackSemIa("Posso ajudar sem inteligência artificial com carteira, metas e mais."))
        assertTrue(ehFallbackSemIa("Estou sem a inteligência artificial agora."))
        assertTrue(ehFallbackSemIa("  "))
    }

    @Test
    fun respostaNormalNaoEFallback() {
        assertFalse(ehFallbackSemIa("Para vender PETR4, confirme a ação abaixo."))
        assertFalse(ehFallbackSemIa("Sua carteira rende 1,2% ao mês."))
    }
}
