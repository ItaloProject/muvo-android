package com.muvo.app.genie

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round

private fun r2(v: Double): Double = round(v * 100.0) / 100.0

enum class FinanceProduct(val key: String, val label: String, val isTaxFree: Boolean) {
    CDB("cdb", "CDB", false),
    LCI("lci", "LCI", true),
    LCA("lca", "LCA", true),
    TESOURO("tesouro", "Tesouro Selic", false),
    POUPANCA("poupanca", "poupança", true),
    LC("lc", "LC", false),
    RDB("rdb", "RDB", false),
    DEBENTURE("debenture", "debênture", false);

    companion object {
        fun fromKey(key: String): FinanceProduct? = entries.find { it.key == key }
    }
}

const val DAYS_PER_MONTH = 365.25 / 12.0

fun regressiveIncomeTaxRate(days: Double): Double = when {
    days <= 180.0 -> 0.225
    days <= 360.0 -> 0.2
    days <= 720.0 -> 0.175
    else -> 0.15
}

fun incomeTaxRate(months: Double): Double = regressiveIncomeTaxRate(months * DAYS_PER_MONTH)

fun poupancaAnnualFromSelic(selicPct: Double): Double =
    if (selicPct > 8.5) 1.005.pow(12) - 1.0 else (selicPct / 100.0) * 0.7

val POUPANCA_YEAR = 1.005.pow(12) - 1.0

data class NetYieldResult(
    val gross: Double,
    val tax: Double,
    val net: Double,
    val taxRate: Double,
    val finalAmount: Double,
)

fun netYield(amount: Double, annualRate: Double, months: Double, taxFree: Boolean): NetYieldResult {
    val gross = r2(amount * ((1.0 + annualRate).pow(months / 12.0) - 1.0))
    val taxRate = if (taxFree) 0.0 else incomeTaxRate(months)
    val tax = r2(gross * taxRate)
    return NetYieldResult(gross = gross, tax = tax, net = r2(gross - tax), taxRate = taxRate, finalAmount = r2(amount + gross - tax))
}

private val IOF_BY_DAY = intArrayOf(96, 93, 90, 86, 83, 80, 76, 73, 70, 66, 63, 60, 56, 53, 50, 46, 43, 40, 36, 33, 30, 26, 23, 20, 16, 13, 10, 6, 3)

fun iofRate(days: Int): Double {
    if (days >= 30) return 0.0
    return IOF_BY_DAY[max(1, days) - 1] / 100.0
}

/** Dia da semana via algoritmo de Sakamoto: 0 = domingo, 1 = segunda ... 6 = sábado. */
private fun weekday(year: Int, month: Int, day: Int): Int {
    val t = intArrayOf(0, 3, 2, 5, 0, 3, 5, 1, 4, 6, 2, 4)
    val y = if (month < 3) year - 1 else year
    return (y + y / 4 - y / 100 + y / 400 + t[month - 1] + day) % 7
}

/** Dias úteis (seg a sex) entre a data da aplicação e o prazo, sem depender de java.time. */
fun businessDaysOf(days: Int, year: Int, month: Int, dayOfMonth: Int): Int {
    var count = 0
    val startDow = weekday(year, month, dayOfMonth)
    for (i in 0 until days) {
        val dow = (startDow + i) % 7
        if (dow != 0 && dow != 6) count++
    }
    return count
}

data class NetYieldDaysResult(
    val gross: Double,
    val iof: Double,
    val iofPct: Double,
    val tax: Double,
    val taxRate: Double,
    val businessDays: Int,
    val finalAmount: Double,
)

fun netYieldDays(
    amount: Double,
    annualRate: Double,
    days: Int,
    taxFree: Boolean,
    year: Int,
    month: Int,
    dayOfMonth: Int,
    businessDays: Int? = null,
): NetYieldDaysResult {
    val bdays = businessDays ?: businessDaysOf(days, year, month, dayOfMonth)
    val gross = r2(amount * ((1.0 + annualRate).pow(bdays / 252.0) - 1.0))
    val iofPct = if (taxFree) 0.0 else iofRate(days)
    val iof = r2(gross * iofPct)
    val taxRate = if (taxFree) 0.0 else regressiveIncomeTaxRate(days.toDouble())
    val tax = r2((gross - iof) * taxRate)
    return NetYieldDaysResult(
        gross = gross,
        iof = iof,
        iofPct = iofPct,
        tax = tax,
        taxRate = taxRate,
        businessDays = bdays,
        finalAmount = r2(amount + gross - iof - tax),
    )
}

fun taxedEquivalent(taxFreePct: Double, months: Double): Double =
    r2(taxFreePct / (1.0 - incomeTaxRate(months)))

fun taxFreeEquivalent(taxedPct: Double, months: Double): Double =
    r2(taxedPct * (1.0 - incomeTaxRate(months)))

fun realRate(nominal: Double, inflation: Double): Double =
    (1.0 + nominal) / (1.0 + inflation) - 1.0

const val FREEDOM_MULTIPLE = 300.0
const val REAL_RATE_YEAR = 0.04

fun monthsToTarget(target: Double, monthly: Double, rateMonth: Double, start: Double = 0.0): Int? {
    if (start >= target) return 0
    if (monthly <= 0.0 && start <= 0.0) return null
    var v = start
    for (n in 1..1200) {
        v = v * (1.0 + rateMonth) + monthly
        if (v >= target) return n
    }
    return null
}

const val ROTATIVO_MONTH = 0.14
const val CHEQUE_ESPECIAL_MONTH = 0.08

fun debtGrowth(amount: Double, rateMonth: Double, months: Int, cappedAtDouble: Boolean = false): Double {
    val grown = amount * (1.0 + rateMonth).pow(months)
    return r2(if (cappedAtDouble) min(grown, amount * 2.0) else grown)
}

data class PriceAmort(val pmt: Double, val total: Double, val interest: Double)
data class SacAmort(val first: Double, val last: Double, val total: Double, val interest: Double)
data class AmortizationResult(val price: PriceAmort, val sac: SacAmort)

fun amortization(principal: Double, months: Int, rateMonth: Double): AmortizationResult {
    val pricePmt = if (rateMonth != 0.0) {
        (principal * rateMonth) / (1.0 - (1.0 + rateMonth).pow(-months))
    } else {
        principal / months
    }
    val amort = principal / months
    val sacFirst = amort + principal * rateMonth
    val sacLast = amort + amort * rateMonth
    val sacInterest = (rateMonth * principal * (months + 1)) / 2.0
    return AmortizationResult(
        price = PriceAmort(pmt = r2(pricePmt), total = r2(pricePmt * months), interest = r2(pricePmt * months - principal)),
        sac = SacAmort(first = r2(sacFirst), last = r2(sacLast), total = r2(principal + sacInterest), interest = r2(sacInterest)),
    )
}

fun yearToMonth(y: Double): Double = (1.0 + y).pow(1.0 / 12.0) - 1.0
fun monthToYear(m: Double): Double = (1.0 + m).pow(12.0) - 1.0
