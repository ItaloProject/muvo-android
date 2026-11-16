package com.muvo.app

import com.muvo.app.tempo.DataInvalida
import com.muvo.app.tempo.LocalDate
import com.muvo.app.tempo.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class TempoTest {
    @Test
    fun mesAvancaEVoltaPassandoPeloAno() {
        assertEquals("2027-01", YearMonth.parse("2026-12").plusMonths(1).toString())
        assertEquals("2025-12", YearMonth.parse("2026-01").minusMonths(1).toString())
        assertEquals("2026-11", YearMonth.parse("2027-02").minusMonths(3).toString())
    }

    @Test
    fun ultimoDiaDoMes() {
        assertEquals("2026-11-30", YearMonth.parse("2026-11").atEndOfMonth().toString())
        assertEquals("2028-02-29", YearMonth.parse("2028-02").atEndOfMonth().toString())
    }

    @Test
    fun nomeDoMes() {
        assertEquals("março", YearMonth.parse("2026-03").nomeMes())
    }

    @Test
    fun dataBrasileira() {
        assertEquals("2029-01-01", LocalDate.parseBr("01/01/2029").toString())
        assertEquals("05/03/2026", LocalDate.parse("2026-03-05").formatBr())
        assertFailsWith<DataInvalida> { LocalDate.parseBr("31/02/2026") }
        assertFailsWith<DataInvalida> { LocalDate.parseBr("1/1/29") }
    }

    @Test
    fun contaDeDias() {
        val a = LocalDate.parse("2026-11-14")
        val b = LocalDate.parse("2026-11-20")
        assertEquals(6L, a.diasAte(b))
        assertEquals(-6L, b.diasAte(a))
        assertTrue(a.isBefore(b))
        assertEquals("2027-11-14", a.plusMonths(12).toString())
        assertEquals("2026-11-01", a.withDayOfMonth(1).toString())
    }
}
