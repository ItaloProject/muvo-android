package com.muvo.app

import com.muvo.app.formato.formatarDecimal
import com.muvo.app.formato.formatarMoeda
import com.muvo.app.formato.semAcentos
import kotlin.test.Test
import kotlin.test.assertEquals

class FormatoTest {
    @Test
    fun decimalComVirgula() {
        assertEquals("1234,50", formatarDecimal(1234.5, 2))
        assertEquals("0,00", formatarDecimal(0.0, 2))
        assertEquals("14,65", formatarDecimal(14.65, 2))
        assertEquals("2", formatarDecimal(1.5, 0))
    }

    @Test
    fun agrupaMilhares() {
        assertEquals("1.234.567,89", formatarDecimal(1234567.89, 2, agrupar = true))
        assertEquals("999,00", formatarDecimal(999.0, 2, agrupar = true))
        assertEquals("1.000,00", formatarDecimal(1000.0, 2, agrupar = true))
    }

    @Test
    fun negativosEZero() {
        assertEquals("-12,30", formatarDecimal(-12.3, 2))
        assertEquals("0,00", formatarDecimal(-0.001, 2))
    }

    @Test
    fun moedaComEspacoSemQuebra() {
        assertEquals("R$ 7.655,61", formatarMoeda(7655.61))
        assertEquals("-R$ 1,00", formatarMoeda(-1.0))
        assertEquals("R$ 15.218", formatarMoeda(15218.0, 0))
    }

    @Test
    fun semAcentosParaBusca() {
        assertEquals("acao e coracao", semAcentos("ação e coração"))
        assertEquals("Selic", semAcentos("Selic"))
    }
}
