package com.muvo.app.genie

import kotlin.math.pow
import kotlin.math.round

data class CompareOption(val product: FinanceProduct, val pct: Double)

sealed class FinanceCmd {
    data class NetYield(
        val amount: Double,
        val product: FinanceProduct,
        val pct: Double?,
        val rateYear: Double?,
        val months: Int,
    ) : FinanceCmd()

    data class DayYield(
        val amount: Double,
        val product: FinanceProduct,
        val pct: Double?,
        val rateYear: Double?,
        val days: Int,
        val businessDays: Int?,
        val mil: Boolean = false,
    ) : FinanceCmd()

    data class CompareYield(
        val options: List<CompareOption>,
        val months: Int?,
    ) : FinanceCmd()

    data class Equivalent(
        val product: FinanceProduct,
        val pct: Double,
        val months: Int?,
    ) : FinanceCmd()

    data class RealReturn(
        val nominal: Double,
        val inflation: Double?,
    ) : FinanceCmd()

    data class Freedom(val monthly: Double?) : FinanceCmd()
    data object BudgetRule : FinanceCmd()
    data class Debt(
        val type: String, // "rotativo" | "cheque"
        val amount: Double?,
        val rateMonth: Double?,
    ) : FinanceCmd()

    data class PayOrInvest(val rateMonth: Double?) : FinanceCmd()
    data class Amortization(
        val principal: Double,
        val months: Int,
        val rateMonth: Double,
    ) : FinanceCmd()
}

private val N = NUMBER_RE
private const val LONE = """(?![\d.,])"""
private const val PRODUCT_RE = """(?:cdbs?|lcis?|lcas?|lc|rdbs?|tesouro selic|tesouro|poupanca|debentures?)"""

private fun toProduct(word: String): FinanceProduct {
    val w = word.removeSuffix("s")
    return when {
        w.startsWith("tesouro") -> FinanceProduct.TESOURO
        w.startsWith("debenture") -> FinanceProduct.DEBENTURE
        else -> FinanceProduct.fromKey(w) ?: FinanceProduct.CDB
    }
}

private fun monthsIn(t: String): Int? {
    val m = Regex("""(\d+)\s*(meses|mes|anos|ano)\b""").find(t) ?: return null
    val n = m.groupValues[1].toIntOrNull() ?: return null
    return n * if (m.groupValues[2].startsWith("ano")) 12 else 1
}

private fun rateMonthIn(t: String): Double? {
    val m = Regex("""($N)\s*%\s*(ao mes|a\.?m\.?|mensal|por mes|ao ano|a\.?a\.?|anual|por ano)?""").find(t) ?: return null
    val r = parseNumber(m.groupValues[1]) ?: return null
    return if (Regex("""ano|a\.?a|anual""").containsMatchIn(m.groupValues[2])) {
        (1.0 + r / 100.0).pow(1.0 / 12.0) - 1.0
    } else {
        r / 100.0
    }
}

private data class OfferHit(val product: FinanceProduct, val pct: Double, val at: Int)

private fun offers(t: String): List<CompareOption> {
    val found = mutableListOf<OfferHit>()
    val after = Regex("""\b($PRODUCT_RE)\s+(?:a|de|com|rendendo|pagando|que paga|que rende)?\s*($N)$LONE(?!\s*(?:meses|mes|anos|ano|mil|k|reais)\b)\s*%?(?:\s*do\s*cdi)?""")
    val before = Regex("""($N)\s*%\s*(?:do\s*cdi\s*)?(?:em|na|no|numa|num|de)\s+(?:uma\s+|um\s+)?($PRODUCT_RE)\b""")
    for (m in after.findAll(t)) {
        val pct = parseNumber(m.groupValues[2])
        if (pct != null && pct > 0 && pct <= 300) {
            found.add(OfferHit(toProduct(m.groupValues[1]), pct, m.range.first))
        }
    }
    for (m in before.findAll(t)) {
        val pct = parseNumber(m.groupValues[1])
        if (pct != null && pct > 0 && pct <= 300 && found.none { kotlin.math.abs(it.at - m.range.first) < 25 && it.pct == pct }) {
            found.add(OfferHit(toProduct(m.groupValues[2]), pct, m.range.first))
        }
    }
    return found.sortedBy { it.at }.map { CompareOption(it.product, it.pct) }
}

private val SKIP_FIN = Regex("""^(?:adicion|add|coloc|lanc|gastei|gastamos|paguei|pagamos|inclu|bot|cria|apag|exclu|remov|delet|muda|alter|atualiz|recebi|ganhei|comprei)""")

fun parseFinance(t: String): FinanceCmd? {
    if (SKIP_FIN.containsMatchIn(t)) return null

    if (Regex("""\b50\s*[/ -]\s*30\s*[/ -]\s*20\b|\bregra (?:do |dos )?50\b""").containsMatchIn(t)) {
        return FinanceCmd.BudgetRule
    }

    if (Regex("""\b(?:independencia financeira|liberdade financeira|viver de renda|viver (?:dos|de) (?:meus )?(?:investimentos|juros|rendimentos)|(?:me |para )aposentar|parar de trabalhar)\b""").containsMatchIn(t)) {
        val m = Regex("""($N)\s*(?:reais\s*)?(?:por mes|ao mes|mensais|todo mes|de renda)""").find(t)
            ?: Regex("""\b(?:com|de|ganhando|gastando|precisando de|preciso de|necessito de)\s+($N)(?![\d.,])(?!\s*(?:%|anos?\b|mes(?:es)?\b|dias?\b))""").find(t)
        return FinanceCmd.Freedom(m?.let { parseNumber(it.groupValues[1]) })
    }

    if (Regex("""\b(?:sac|price)\b""").containsMatchIn(t) && Regex("""\d""").containsMatchIn(t)) {
        val months = Regex("""(\d+)\s*(?:x|vezes|parcelas|meses)\b""").find(t)?.groupValues?.get(1)?.toIntOrNull()
        val years = Regex("""(\d+)\s*anos?\b""").find(t)?.groupValues?.get(1)?.toIntOrNull()
        val n = months ?: years?.let { it * 12 }
        val rate = rateMonthIn(t)
        val principal = Regex("""($N)$LONE(?!\s*(?:%|x\b|vezes|parcelas|meses|anos?\b))""").findAll(t)
            .mapNotNull { parseNumber(it.groupValues[1]) }
            .firstOrNull { it >= 500 }
        if (principal != null && n != null && rate != null) {
            return FinanceCmd.Amortization(principal, n, rate)
        }
    }

    if (Regex("""\brotativo\b""").containsMatchIn(t) || Regex("""\bcheque especial\b""").containsMatchIn(t)) {
        val amountRaw = Regex("""($N)$LONE(?!\s*%)""").find(t)?.groupValues?.get(1)
        return FinanceCmd.Debt(
            type = if (Regex("""\brotativo\b""").containsMatchIn(t)) "rotativo" else "cheque",
            amount = amountRaw?.let(::parseNumber),
            rateMonth = rateMonthIn(t),
        )
    }

    if (Regex("""\b(?:quitar|pagar|amortizar|abater|liquidar)\b.*\b(?:ou|vs|versus)\b.*\b(?:investir|aplicar|guardar)\b|\b(?:investir|aplicar|guardar)\b.*\b(?:ou|vs|versus)\b.*\b(?:quitar|pagar|amortizar|abater|liquidar)\b""").containsMatchIn(t)) {
        return FinanceCmd.PayOrInvest(rateMonthIn(t))
    }

    if (Regex("""\b(?:rentabilidade|rendimento|ganho|juro) real\b|\bacima da inflacao\b|\bdescontando a inflacao\b""").containsMatchIn(t)) {
        val pcts = Regex("""($N)\s*%""").findAll(t).map { it.groupValues[1] }.toList()
        if (pcts.isNotEmpty()) {
            val infl = Regex("""(?:inflacao|ipca)\s*(?:de|em|a|=|for|foi|for de)?\s*($N)\s*%|($N)\s*%\s*(?:de\s+)?(?:inflacao|ipca)""").find(t)
            val inflRaw = infl?.let { it.groupValues[1].ifEmpty { it.groupValues[2] } } ?: pcts.getOrNull(1)
            val nominalRaw = pcts.find { it != inflRaw } ?: if (inflRaw != null) null else pcts.firstOrNull()
            val nominal = nominalRaw?.let(::parseNumber)
            if (nominal != null) {
                return FinanceCmd.RealReturn(nominal, inflRaw?.let(::parseNumber))
            }
        }
    }

    val dayM = Regex("""\b(\d+)\s*(dias?|semanas?)(\s+uteis)?\b""").find(t)
    val growthVerb = Regex("""\b(?:rend\w*|deix\w*|aplic\w*|invest\w*|guard\w*|resgat\w*|fica\w*|sobr\w*|ganh\w*)\b""").containsMatchIn(t)
    val namesProduct = Regex("""\b$PRODUCT_RE\b""").containsMatchIn(t) ||
        Regex("""\bcdi\b|%\s*(?:ao ano|a\.?a\.?|anual|por ano)""").containsMatchIn(t)
    if (dayM != null && monthsIn(t) == null && (growthVerb || namesProduct)) {
        val n = dayM.groupValues[1].toIntOrNull() ?: 0
        val uteis = dayM.groupValues[3].isNotEmpty()
        val days = when {
            uteis -> round((n * 7.0) / 5.0).toInt()
            dayM.groupValues[2].startsWith("semana") -> n * 7
            else -> n
        }
        val prod = Regex("""\b($PRODUCT_RE)\b""").find(t)
        val pctCdi = Regex("""($N)\s*%\s*do\s*cdi""").find(t)
        val rateYearM = Regex("""($N)\s*%\s*(?:ao ano|a\.?a\.?|anual|por ano)""").find(t)
        val rest = t.replace(dayM.value, " ").replace(Regex("""$N\s*%"""), " ")
        val amountRaw = Regex("""($N)$LONE""").find(rest)?.groupValues?.get(1)
        if (days in 1..720 && amountRaw != null) {
            val milM = Regex("""^(\d+)\s*mil$""", RegexOption.IGNORE_CASE).matchEntire(amountRaw)
            val mil = milM != null && (milM.groupValues[1].toIntOrNull() ?: 0) >= 1000
            val amount = if (mil) milM!!.groupValues[1].toDouble() else parseNumber(amountRaw)
            if (amount != null && amount > 0) {
                val pct = when {
                    pctCdi != null -> parseNumber(pctCdi.groupValues[1])
                    rateYearM != null -> null
                    else -> 100.0
                }
                return FinanceCmd.DayYield(
                    amount = amount,
                    product = prod?.let { toProduct(it.groupValues[1]) } ?: FinanceProduct.CDB,
                    pct = pct,
                    rateYear = rateYearM?.let { parseNumber(it.groupValues[1]) },
                    days = days,
                    businessDays = if (uteis) n else null,
                    mil = mil,
                )
            }
        }
    }

    val list = offers(t)
    if (list.size >= 2) return FinanceCmd.CompareYield(list.take(3), monthsIn(t))
    if (list.size == 1 && Regex("""\b(?:equivale|equivalente|corresponde|igual a|empata)\b""").containsMatchIn(t)) {
        return FinanceCmd.Equivalent(list[0].product, list[0].pct, monthsIn(t))
    }

    val prod = Regex("""\b($PRODUCT_RE)\b""").find(t)
    val pctCdi = Regex("""($N)\s*%\s*(?:do\s*)?cdi\b""").find(t)
    val months = monthsIn(t)
    if ((prod != null || pctCdi != null || Regex("""\bcdi\b""").containsMatchIn(t)) &&
        months != null &&
        Regex("""\b(?:rend\w*|ganh\w*|quanto|vira|fica|da|dao|aplic\w*|invest\w*|colocar|deixar)\b""").containsMatchIn(t)
    ) {
        val rateYearM = Regex("""($N)\s*%\s*(?:ao ano|a\.?a\.?|anual|por ano)""").find(t)
        val used = setOfNotNull(pctCdi?.groupValues?.get(1), rateYearM?.groupValues?.get(1))
        val amountM = Regex("""($N)$LONE(?!\s*%)(?!\s*(?:meses|mes|anos|ano)\b)""").findAll(t)
            .firstOrNull { it.groupValues[1] !in used }
        val amount = amountM?.let { parseNumber(it.groupValues[1]) }
        if (amount != null && amount > 0) {
            val p = prod?.let { toProduct(it.groupValues[1]) } ?: FinanceProduct.CDB
            val pct = pctCdi?.let { parseNumber(it.groupValues[1]) } ?: list.firstOrNull()?.pct
            return FinanceCmd.NetYield(
                amount = amount,
                product = p,
                pct = pct,
                rateYear = rateYearM?.let { parseNumber(it.groupValues[1]) },
                months = months,
            )
        }
    }

    return null
}
