package com.muvo.app.tempo

import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn

/*
 * Datas do app em Kotlin puro (kotlinx-datetime), com os nomes que o código já usava de java.time.
 * Funcionam igual no Android e no iOS.
 */

private val MESES = listOf(
    "janeiro", "fevereiro", "março", "abril", "maio", "junho",
    "julho", "agosto", "setembro", "outubro", "novembro", "dezembro",
)

class DataInvalida(texto: String) : IllegalArgumentException("Data inválida: $texto")

class LocalDate private constructor(private val data: kotlinx.datetime.LocalDate) : Comparable<LocalDate> {
    val year: Int get() = data.year
    val monthValue: Int get() = data.month.ordinal + 1
    val dayOfMonth: Int get() = data.dayOfMonth

    fun withDayOfMonth(dia: Int): LocalDate = LocalDate(kotlinx.datetime.LocalDate(year, monthValue, dia))

    fun plusMonths(meses: Long): LocalDate = LocalDate(data.plus(meses.toInt(), DateTimeUnit.MONTH))

    fun plusDays(dias: Long): LocalDate = LocalDate(data.plus(dias.toInt(), DateTimeUnit.DAY))

    fun isBefore(outra: LocalDate): Boolean = this < outra

    fun isAfter(outra: LocalDate): Boolean = this > outra

    /** Dias inteiros até outra data (negativo se a outra for anterior). */
    fun diasAte(outra: LocalDate): Long = data.daysUntil(outra.data).toLong()

    /** Dias desde 1970-01-01 (calendário ISO), para índices estáveis (dica do dia). */
    fun toEpochDay(): Long = data.toEpochDays().toLong()

    /** 1 = segunda … 7 = domingo (ISO). */
    val dayOfWeek: Int get() = data.dayOfWeek.ordinal + 1

    /** dd/mm/aaaa, como o site mostra. */
    fun formatBr(): String =
        "${dayOfMonth.toString().padStart(2, '0')}/${monthValue.toString().padStart(2, '0')}/${year.toString().padStart(4, '0')}"

    override fun compareTo(other: LocalDate): Int = data.compareTo(other.data)

    override fun equals(other: Any?): Boolean = other is LocalDate && other.data == data

    override fun hashCode(): Int = data.hashCode()

    /** aaaa-mm-dd. */
    override fun toString(): String = data.toString()

    companion object {
        fun now(): LocalDate = LocalDate(Clock.System.todayIn(TimeZone.currentSystemDefault()))

        /** aaaa-mm-dd. */
        fun parse(texto: String): LocalDate =
            try {
                LocalDate(kotlinx.datetime.LocalDate.parse(texto))
            } catch (e: IllegalArgumentException) {
                throw DataInvalida(texto)
            }

        /** dd/mm/aaaa, como a pessoa digita. */
        fun parseBr(texto: String): LocalDate {
            val partes = texto.trim().split('/')
            if (partes.size != 3) throw DataInvalida(texto)
            val dia = partes[0].toIntOrNull()
            val mes = partes[1].toIntOrNull()
            val ano = partes[2].toIntOrNull()
            if (dia == null || mes == null || ano == null || partes[2].length != 4) throw DataInvalida(texto)
            return try {
                LocalDate(kotlinx.datetime.LocalDate(ano, mes, dia))
            } catch (e: IllegalArgumentException) {
                throw DataInvalida(texto)
            }
        }
    }
}

class YearMonth(val year: Int, val monthValue: Int) : Comparable<YearMonth> {
    init {
        if (monthValue !in 1..12) throw DataInvalida("$year-$monthValue")
    }

    fun plusMonths(meses: Long): YearMonth {
        val total = year * 12L + (monthValue - 1) + meses
        return YearMonth(total.floorDiv(12L).toInt(), total.mod(12L).toInt() + 1)
    }

    fun minusMonths(meses: Long): YearMonth = plusMonths(-meses)

    /** Último dia do mês. */
    fun atEndOfMonth(): LocalDate = LocalDate.parse("${toString()}-01").plusMonths(1).plusDays(-1)

    /** Nome do mês por extenso, em minúsculas: "novembro". */
    fun nomeMes(): String = MESES[monthValue - 1]

    override fun compareTo(other: YearMonth): Int = (year * 12 + monthValue).compareTo(other.year * 12 + other.monthValue)

    override fun equals(other: Any?): Boolean = other is YearMonth && other.year == year && other.monthValue == monthValue

    override fun hashCode(): Int = year * 12 + monthValue

    /** aaaa-mm. */
    override fun toString(): String = "${year.toString().padStart(4, '0')}-${monthValue.toString().padStart(2, '0')}"

    companion object {
        fun now(): YearMonth = LocalDate.now().let { YearMonth(it.year, it.monthValue) }

        /** aaaa-mm. */
        fun parse(texto: String): YearMonth {
            val partes = texto.trim().split('-')
            if (partes.size != 2) throw DataInvalida(texto)
            val ano = partes[0].toIntOrNull()
            val mes = partes[1].toIntOrNull()
            if (ano == null || mes == null || mes !in 1..12) throw DataInvalida(texto)
            return YearMonth(ano, mes)
        }
    }
}


/** Instante atual em milissegundos desde 1970. */
fun agoraMs(): Long = Clock.System.now().toEpochMilliseconds()
