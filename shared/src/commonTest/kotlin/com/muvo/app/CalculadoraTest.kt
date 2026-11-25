package com.muvo.app

import com.muvo.app.data.respostaCalculadora
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CalculadoraTest {
    @Test
    fun multiplicacaoComVirgula() {
        assertEquals("12 × 345,90 = **4.150,80**", respostaCalculadora("12 x 345,90"))
        assertEquals("12 × 345,90 = **4.150,80**", respostaCalculadora("quanto é 12x345,90?"))
    }

    @Test
    fun somaComPercentual() {
        assertEquals("1.500 + 20% = **1.800**", respostaCalculadora("1.500 + 20%"))
        assertEquals("500 - 10% = **450**", respostaCalculadora("500 menos 10%"))
    }

    @Test
    fun percentualDe() {
        assertEquals("20% × 800 = **160**", respostaCalculadora("20% de 800"))
    }

    @Test
    fun parentesesPotenciaEMil() {
        assertEquals("(100 + 50) × 3 = **450**", respostaCalculadora("(100 + 50) * 3"))
        assertEquals("1,01 ^ 12 = **1,126825**", respostaCalculadora("1,01 ^ 12"))
        assertEquals("2,5 mil ÷ 5 = **500**", respostaCalculadora("2,5 mil / 5"))
    }

    @Test
    fun dinheiro() {
        assertEquals("3 × 49,9 = **R\$ 149,70**", respostaCalculadora("quanto é 3 x 49,9 reais"))
    }

    @Test
    fun divisaoPorZero() {
        assertEquals("Essa conta não tem resultado: não dá para dividir por zero.", respostaCalculadora("10 / 0"))
    }

    @Test
    fun naoEhConta() {
        assertNull(respostaCalculadora("Me mostre a visão da minha carteira."))
        assertNull(respostaCalculadora("quanto rende 1000 por mês a 1% ao mês"))
        assertNull(respostaCalculadora("2026"))
        assertNull(respostaCalculadora("meta 1000 - 500"))
    }
}
