package com.muvo.app.robo

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.Normalizer

class RoboIntentsTest {
    private fun n(s: String) =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

    private fun ver(s: String) = RoboIntents.VER.containsMatchIn(n(s))

    @Test
    fun `vender nao e ver tela`() {
        listOf(
            "quero vender PETR4",
            "quero vender ITUB4",
            "Quero vender 100 ações de VALE3",
            "o que devo vender?",
            "que ativo vender agora",
            "qual melhor banco para investir",
            "quero ver minha carteira",
            "visual da carteira",
            "oi testando",
        ).forEach { assertFalse("não deveria casar: $it", ver(it)) }
    }

    @Test
    fun `pedidos de ver a tela casam`() {
        listOf(
            "ver tela",
            "Ver tela",
            "o que você vê na tela",
            "o que voce ve na tela?",
            "o que você está vendo",
            "veja a tela",
            "ler a tela",
            "leia a tela",
            "o que tem na tela",
            "você tá vendo meu saldo na tela?",
            "quais valores aparecem aqui",
            "que banco é esse",
        ).forEach { assertTrue("deveria casar: $it", ver(it)) }
    }

    @Test
    fun `atualizar so com limite de palavra`() {
        assertTrue(RoboIntents.ATUALIZAR.containsMatchIn(n("Atualizar saldo")))
        assertTrue(RoboIntents.ATUALIZAR.containsMatchIn(n("importar o rendimento do banco")))
        assertTrue(RoboIntents.ATUALIZAR.containsMatchIn(n("atualizar")))
        assertFalse(RoboIntents.ATUALIZAR.containsMatchIn(n("quero vender PETR4")))
        assertFalse(RoboIntents.ATUALIZAR.containsMatchIn(n("qual o balanço da minha conta")))
        assertFalse(RoboIntents.ATUALIZAR.containsMatchIn(n("é importante o saldo")))
    }

    @Test
    fun `encerrar live nao casa dentro de outras palavras`() {
        assertTrue(RoboIntents.ENCERRAR_LIVE.containsMatchIn(n("tchau")))
        assertTrue(RoboIntents.ENCERRAR_LIVE.containsMatchIn(n("encerrar o live")))
        assertTrue(RoboIntents.ENCERRAR_LIVE.containsMatchIn(n("sair")))
        assertFalse(RoboIntents.ENCERRAR_LIVE.containsMatchIn(n("quero comparar CDB e LCI")))
        assertFalse(RoboIntents.ENCERRAR_LIVE.containsMatchIn(n("quero vender PETR4")))
    }

    @Test
    fun `fallback sem IA do servidor e reconhecido`() {
        assertTrue(RoboIntents.ehFallbackSemIa("Posso ajudar sem inteligência artificial com carteira, metas e mais."))
        assertTrue(RoboIntents.ehFallbackSemIa("Estou sem a inteligência artificial agora."))
        assertTrue(RoboIntents.ehFallbackSemIa("  "))
        assertFalse(RoboIntents.ehFallbackSemIa("Sua carteira rende 1,2% ao mês."))
    }

    @Test
    fun `depurador e exportar com limite de palavra`() {
        assertTrue(RoboIntents.DEPURADOR.containsMatchIn(n("Depurador")))
        assertTrue(RoboIntents.EXPORTAR.containsMatchIn(n("exportar conhecimento")))
        assertFalse(RoboIntents.DEPURADOR.containsMatchIn(n("quero vender ITUB4")))
        assertFalse(RoboIntents.EXPORTAR.containsMatchIn(n("quero vender ITUB4")))
    }
}
