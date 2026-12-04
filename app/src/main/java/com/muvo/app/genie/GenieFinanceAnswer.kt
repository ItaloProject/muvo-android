package com.muvo.app.genie

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round

data class PlanNumbers(
    val salary: Double,
    val planned: Double,
    val actual: Double,
    val fixo: Double,
    val variavel: Double,
    val sobraPlanned: Double,
)

private fun pctStr(v: Double, digits: Int = 2): String =
    formatPtBr(v, minDecimals = 0, maxDecimals = digits) + "%"

private fun periodLabel(n: Int): String = when {
    n % 12 == 0 -> if (n == 12) "1 ano" else "${n / 12} anos"
    n == 1 -> "1 mês"
    else -> "$n meses"
}

private fun longPeriodLabel(n: Int): String {
    val y = n / 12
    val m = n % 12
    if (y == 0) return periodLabel(n)
    val yStr = "$y ${if (y == 1) "ano" else "anos"}"
    return if (m != 0) "$yStr e $m ${if (m == 1) "mês" else "meses"}" else yStr
}

private fun annualRateOf(
    product: FinanceProduct,
    pctCdi: Double?,
    rateYear: Double?,
    cdi: Double,
): Pair<Double, String> {
    if (product == FinanceProduct.POUPANCA) {
        val rate = poupancaAnnualFromSelic(cdi)
        val label = if (cdi > 8.5) {
            "poupança (0,5% ao mês + TR, regra com Selic alta — TR não contada)"
        } else {
            "poupança (70% da Selic + TR — TR não contada)"
        }
        return rate to label
    }
    if (rateYear != null) {
        return (rateYear / 100.0) to "${product.label} a ${pctStr(rateYear)} ao ano"
    }
    val p = pctCdi ?: 100.0
    return ((cdi / 100.0) * (p / 100.0)) to "${product.label} a ${pctStr(p)} do CDI"
}

fun answerFinance(
    cmd: FinanceCmd,
    cdi: Double,
    plan: PlanNumbers?,
    todayYear: Int = 2026,
    todayMonth: Int = 11,
    todayDay: Int = 4,
): Answer = when (cmd) {
    is FinanceCmd.DayYield -> {
        val (rate, label) = annualRateOf(cmd.product, cmd.pct, cmd.rateYear, cdi)
        val free = cmd.product.isTaxFree
        val semRendimento = cmd.product == FinanceProduct.POUPANCA && cmd.days < 30
        val r = if (semRendimento) {
            NetYieldDaysResult(gross = 0.0, iof = 0.0, iofPct = 0.0, tax = 0.0, taxRate = 0.0, businessDays = 0, finalAmount = cmd.amount)
        } else {
            netYieldDays(
                amount = cmd.amount,
                annualRate = rate,
                days = cmd.days,
                taxFree = free,
                year = todayYear,
                month = todayMonth,
                dayOfMonth = todayDay,
                businessDays = cmd.businessDays,
            )
        }
        val dias = if (cmd.businessDays != null) {
            "${cmd.businessDays} ${if (cmd.businessDays == 1) "dia útil" else "dias úteis"}"
        } else if (cmd.days == 1) "1 dia" else "${cmd.days} dias"

        val lines = mutableListOf(
            AnswerLine("Valor aplicado", brl(cmd.amount)),
            AnswerLine("Rendimento bruto", brl(r.gross)),
        )
        if (r.iof > 0) lines.add(AnswerLine("IOF (resgate em $dias)", "− ${brl(r.iof)}", "bad"))
        lines.add(
            if (free) AnswerLine("Imposto de Renda", "isento", "good")
            else AnswerLine("Imposto de Renda (${pctStr(r.taxRate * 100, 1)})", "− ${brl(r.tax)}", "bad"),
        )
        lines.add(AnswerLine("Valor no resgate", brl(r.finalAmount), "good"))

        val notes = if (semRendimento) {
            listOf("Na poupança o rendimento só entra no aniversário do depósito: antes de 30 dias não rende nada.")
        } else {
            listOfNotNull(
                "CDI de ${pctStr(cdi)} ao ano, em ${r.businessDays} ${if (r.businessDays == 1) "dia útil" else "dias úteis"} (o CDI só rende em dia útil; feriados não são descontados).",
                if (cmd.product == FinanceProduct.POUPANCA) "Na poupança o rendimento só credita no aniversário do depósito: este valor é uma estimativa." else null,
                if (cmd.mil) "Considerei ${brl(cmd.amount)}, porque você escreveu \"${cmd.amount.toInt()} mil\"." else null,
                if (free) "Produto isento de IR e de IOF."
                else if (r.iofPct > 0) "Resgate antes de 30 dias: o IOF come ${pctStr(r.iofPct * 100, 0)} do rendimento."
                else null,
            )
        }
        Answer(
            title = "$label, em $dias",
            value = brl(r.finalAmount),
            raw = r.finalAmount,
            tone = "good",
            lines = lines,
            note = notes.joinToString(" "),
        )
    }

    is FinanceCmd.NetYield -> {
        val (rate, label) = annualRateOf(cmd.product, cmd.pct, cmd.rateYear, cdi)
        val free = cmd.product.isTaxFree
        val r = netYield(cmd.amount, rate, cmd.months.toDouble(), free)
        val lines = listOf(
            AnswerLine("Valor aplicado", brl(cmd.amount)),
            AnswerLine("Rendimento bruto", brl(r.gross)),
            if (free) AnswerLine("Imposto de Renda", "isento", "good")
            else AnswerLine("Imposto de Renda (${pctStr(r.taxRate * 100, 1)})", "− ${brl(r.tax)}", "bad"),
            AnswerLine("Rendimento líquido", brl(r.net), "good"),
        )
        val extraNote = buildString {
            append("Com CDI de ${pctStr(cdi)} ao ano mantido no período.")
            if (cmd.pct == null && cmd.rateYear == null && cmd.product != FinanceProduct.POUPANCA) {
                append(" Considerei 100% do CDI; diga a taxa para um cálculo exato.")
            }
            if (cmd.product == FinanceProduct.POUPANCA) {
                append(" Na poupança o rendimento só credita no aniversário do depósito; resgate antes perde o rendimento do período. Para reserva, prefira Tesouro Selic ou CDB 100% CDI com liquidez diária.")
            }
            if (cmd.product == FinanceProduct.TESOURO) {
                append(" O Tesouro também cobra 0,20% ao ano de custódia acima de R$ 10 mil.")
            }
        }
        Answer(
            title = "$label, em ${periodLabel(cmd.months)}",
            value = brl(r.finalAmount),
            raw = r.finalAmount,
            tone = "good",
            lines = lines,
            note = extraNote,
            chips = if (free) listOf("o que é FGC?")
            else listOf("quanto rendem ${brl(cmd.amount).replace("R$", "").trim()} na LCI a 90% do CDI em ${periodLabel(cmd.months)}"),
        )
    }

    is FinanceCmd.CompareYield -> {
        val months = cmd.months ?: 12
        data class Row(val product: FinanceProduct, val pct: Double, val net: Double, val asTaxFreePct: Double, val free: Boolean)
        val rows = cmd.options.map { o ->
            val gross = (cdi / 100.0) * (o.pct / 100.0)
            val free = o.product.isTaxFree
            val net = if (free) gross else gross * (1.0 - incomeTaxRate(months.toDouble()))
            val asTaxFreePct = if (free) o.pct else taxFreeEquivalent(o.pct, months.toDouble())
            Row(o.product, o.pct, net, asTaxFreePct, free)
        }
        val best = rows.maxBy { it.net }
        val tie = rows.all { abs(it.net - best.net) < 0.0005 }
        Answer(
            title = "Comparando em ${periodLabel(months)}, já sem Imposto de Renda",
            value = if (tie) "Empate" else "${best.product.label} a ${pctStr(best.pct)}",
            tone = "good",
            lines = rows.map { r ->
                AnswerLine(
                    label = "${r.product.label} a ${pctStr(r.pct)} do CDI",
                    value = "${pctStr(r.net * 100)} ao ano líquido" +
                        if (r.free) " · isento" else " · igual a ${pctStr(r.asTaxFreePct)} isento",
                    tone = if (r == best && !tie) "good" else null,
                )
            },
            note = "Imposto de Renda de ${pctStr(incomeTaxRate(months.toDouble()) * 100, 1)} para ${periodLabel(months)}; quanto mais tempo aplicado, menor o imposto. Compare também liquidez e a garantia do FGC." +
                if (cmd.months == null) " Diga o prazo para um cálculo exato." else "",
        )
    }

    is FinanceCmd.Equivalent -> {
        val months = cmd.months ?: 12
        val free = cmd.product.isTaxFree
        val other = if (free) taxedEquivalent(cmd.pct, months.toDouble()) else taxFreeEquivalent(cmd.pct, months.toDouble())
        Answer(
            title = if (free) {
                "${cmd.product.label} a ${pctStr(cmd.pct)} do CDI empata com um CDB a"
            } else {
                "${cmd.product.label} a ${pctStr(cmd.pct)} do CDI empata com uma LCI ou LCA a"
            },
            value = "${pctStr(other)} do CDI",
            lines = listOf(12, 24, 36).filter { it != months }.take(2).map { m ->
                AnswerLine(
                    label = "Em ${periodLabel(m)}",
                    value = "${pctStr(if (free) taxedEquivalent(cmd.pct, m.toDouble()) else taxFreeEquivalent(cmd.pct, m.toDouble()))} do CDI",
                )
            },
            note = "Para ${periodLabel(months)}, com Imposto de Renda de ${pctStr(incomeTaxRate(months.toDouble()) * 100, 1)} no produto tributado.",
        )
    }

    is FinanceCmd.RealReturn -> {
        if (cmd.inflation == null) {
            Answer(
                title = "Para o ganho real, preciso também da inflação",
                note = "Exemplo: \"rendimento real de ${pctStr(cmd.nominal)} com inflação de 4,5%\".",
            )
        } else {
            val real = realRate(cmd.nominal / 100.0, cmd.inflation / 100.0) * 100.0
            Answer(
                title = "Rendendo ${pctStr(cmd.nominal)} com inflação de ${pctStr(cmd.inflation)}",
                value = "${pctStr(real)} de ganho real",
                tone = if (real >= 0) "good" else "bad",
                note = if (real >= 0) {
                    "É quanto o seu poder de compra cresceu de verdade. A conta divide, não subtrai: (1 + rendimento) ÷ (1 + inflação) − 1."
                } else {
                    "O investimento rendeu menos que a inflação: o dinheiro perdeu poder de compra."
                },
                chips = listOf("o que é inflação?", "o que é Tesouro IPCA+?"),
            )
        }
    }

    is FinanceCmd.Freedom -> {
        val monthly = cmd.monthly ?: plan?.let { if (it.planned != 0.0) it.planned else it.actual } ?: 0.0
        if (monthly == 0.0) {
            Answer(
                title = "Quanto você precisa por mês para viver?",
                note = "Diga por exemplo \"viver de renda com 5 mil por mês\", ou lance os gastos do mês no planejamento.",
            )
        } else {
            val target = monthly * FREEDOM_MULTIPLE
            val aporte = if (plan != null && plan.sobraPlanned > 0) plan.sobraPlanned else 0.0
            val n = if (aporte > 0) monthsToTarget(target, aporte, yearToMonth(REAL_RATE_YEAR)) else null
            val lines = mutableListOf(
                AnswerLine("Custo de vida por mês", brl(monthly)),
                AnswerLine("Rende por mês a 4% ao ano acima da inflação", brl((target * 0.04) / 12.0)),
            )
            if (aporte > 0) {
                lines.add(
                    AnswerLine(
                        "Investindo a sobra planejada (${brl(aporte)})",
                        if (n != null) longPeriodLabel(n) else "mais de 100 anos",
                        if (n != null && n <= 360) "good" else "bad",
                    ),
                )
            }
            Answer(
                title = "Para viver de renda você precisa de cerca de",
                value = brl(target),
                raw = target,
                lines = lines,
                note = "Regra dos 4%: $FREEDOM_MULTIPLE vezes o custo mensal. Projeção em valores de hoje, com rendimento de 4% ao ano acima da inflação." +
                    if (cmd.monthly == null && plan != null) " Usei o planejado do mês como custo de vida." else "",
                chips = listOf("juntar ${target.toLong()} em 20 anos", "o que é renda passiva?", "o que é juros compostos?"),
            )
        }
    }

    FinanceCmd.BudgetRule -> {
        if (plan == null || plan.salary == 0.0) {
            Answer(
                title = "Regra 50/30/20",
                text = "Divida a renda em 50% para necessidades (moradia, contas, mercado), 30% para desejos (lazer, assinaturas, compras) e 20% para investir e quitar dívidas.",
                note = "Informe a renda do mês e eu comparo com o seu planejamento.",
            )
        } else {
            val s = plan.salary
            val invest = max(0.0, s - plan.planned)
            fun row(label: String, value: Double, ideal: Int, overBad: Boolean): AnswerLine {
                val p = (value / s) * 100.0
                val tone = if (overBad) (if (p > ideal + 2) "bad" else "good") else (if (p >= ideal - 2) "good" else "bad")
                return AnswerLine("$label (ideal $ideal%)", "${brl(value)} · ${pctStr(p, 0)}", tone)
            }
            Answer(
                title = "Regra 50/30/20 no seu mês",
                lines = listOf(
                    row("Necessidades: gastos fixos", plan.fixo, 50, true),
                    row("Desejos: gastos variáveis", plan.variavel, 30, true),
                    row("Investir: o que sobra do planejado", invest, 20, false),
                ),
                note = "Considerei os gastos fixos como necessidades e os variáveis como desejos; alguns variáveis, como mercado, são necessidade. Use como referência, não como regra rígida.",
                chips = listOf("dicas para economizar", "se eu cortar 10% dos variáveis?"),
            )
        }
    }

    is FinanceCmd.Debt -> {
        val rotativo = cmd.type == "rotativo"
        val rate = cmd.rateMonth ?: if (rotativo) ROTATIVO_MONTH else CHEQUE_ESPECIAL_MONTH
        val name = if (rotativo) "rotativo do cartão" else "cheque especial"
        val advice = if (rotativo) {
            "Saia do rotativo o quanto antes: parcelar a fatura ou trocar por um empréstimo pessoal ou consignado costuma custar bem menos."
        } else {
            "Troque o saldo negativo por um empréstimo pessoal ou consignado mais barato e use a reserva de emergência, se tiver."
        }
        val lines = mutableListOf(
            AnswerLine("Juros", "${pctStr(rate * 100)} ao mês · ${pctStr(monthToYear(rate) * 100, 0)} ao ano", "bad"),
        )
        if (cmd.amount != null && cmd.amount > 0) {
            for (n in listOf(1, 3, 6, 12)) {
                lines.add(AnswerLine("Sem pagar, em ${periodLabel(n)}", brl(debtGrowth(cmd.amount, rate, n, rotativo)), "bad"))
            }
        }
        Answer(
            title = if (cmd.amount != null && cmd.amount > 0) "${brl(cmd.amount)} no $name" else "Juros do $name",
            value = if (cmd.amount != null && cmd.amount > 0) null else "${pctStr(rate * 100)} ao mês",
            tone = "bad",
            lines = lines,
            text = advice,
            note = if (rotativo) {
                (if (cmd.rateMonth == null) "Usei 14% ao mês, perto da média do mercado; confira a taxa na sua fatura. " else "") +
                    "Por lei, os juros e encargos do rotativo não podem passar do valor original da dívida."
            } else {
                if (cmd.rateMonth == null) "Usei 8% ao mês, o teto permitido por lei; confira a taxa do seu banco. " else ""
            },
            chips = listOf("quitar dívida ou investir?", "o que é CET?"),
        )
    }

    is FinanceCmd.PayOrInvest -> {
        val investNet = (cdi / 100.0) * (1.0 - 0.15)
        val investMonth = yearToMonth(investNet) * 100.0
        if (cmd.rateMonth == null) {
            Answer(
                title = "Quitar a dívida ou investir?",
                text = "Compare os juros da dívida com o rendimento líquido do investimento. Hoje um investimento a 100% do CDI rende cerca de ${pctStr(investMonth)} ao mês já sem Imposto de Renda: quase toda dívida cobra mais que isso, então quitar costuma ganhar.",
                lines = listOf(
                    AnswerLine("Primeiro", "Monte uma reserva de emergência pequena, para não voltar a se endividar."),
                    AnswerLine("Depois", "Quite as dívidas de juros mais altos primeiro: rotativo, cheque especial, empréstimo pessoal."),
                    AnswerLine("Exceção", "Dívidas com juros abaixo do rendimento, como alguns financiamentos imobiliários, podem continuar."),
                ),
                note = "Diga a taxa da dívida para eu comparar, por exemplo \"quitar dívida de 3% ao mês ou investir?\".",
            )
        } else {
            val debtMonth = cmd.rateMonth * 100.0
            val pay = debtMonth > investMonth
            Answer(
                title = "Dívida a ${pctStr(debtMonth)} ao mês contra investimento a ${pctStr(investMonth)} ao mês líquido",
                value = if (pay) "Quite a dívida" else "Pode investir",
                tone = if (pay) "good" else null,
                lines = listOf(
                    AnswerLine("Juros da dívida em 1 ano", pctStr(monthToYear(cmd.rateMonth) * 100.0, 1), "bad"),
                    AnswerLine("Investimento em 1 ano, líquido", pctStr(investNet * 100.0, 1), "good"),
                ),
                note = if (pay) {
                    "Cada real usado para quitar \"rende\" os juros que você deixa de pagar, sem risco e sem imposto. Mantenha só uma reserva pequena."
                } else {
                    "A dívida custa menos que o investimento rende. Mesmo assim, avalie o risco e mantenha as parcelas em dia."
                },
            )
        }
    }

    is FinanceCmd.Amortization -> {
        val r = amortization(cmd.principal, cmd.months, cmd.rateMonth)
        val saves = r.price.interest - r.sac.interest
        Answer(
            title = "${brl(cmd.principal)} em ${cmd.months} meses a ${pctStr(cmd.rateMonth * 100)} ao mês",
            value = "SAC economiza ${brl(saves)}",
            tone = "good",
            lines = listOf(
                AnswerLine("Price: parcela fixa", brl(r.price.pmt)),
                AnswerLine("Price: juros no total", brl(r.price.interest), "bad"),
                AnswerLine("SAC: primeira parcela", brl(r.sac.first)),
                AnswerLine("SAC: última parcela", brl(r.sac.last)),
                AnswerLine("SAC: juros no total", brl(r.sac.interest), "bad"),
            ),
            note = "No SAC as parcelas começam maiores e caem todo mês; na Price são iguais do começo ao fim, mas o total de juros é maior. Sem seguros e taxas do contrato.",
            chips = listOf("o que é CET?"),
        )
    }
}

data class DayYieldReplyResult(val cmd: FinanceCmd.DayYield, val answer: Answer)

fun dayYieldReply(
    raw: String,
    cdi: Double,
    previous: FinanceCmd.DayYield? = null,
    todayYear: Int = 2026,
    todayMonth: Int = 11,
    todayDay: Int = 4,
): DayYieldReplyResult? {
    val t = normalize(raw).replace(Regex("""[?!.]+$"""), "").trim()
    val direct = parseFinance(t)
    val cmd = if (direct is FinanceCmd.DayYield) direct else followUpDays(t, previous)
    return cmd?.let { DayYieldReplyResult(it, answerFinance(it, cdi, null, todayYear, todayMonth, todayDay)) }
}

fun yieldMemory(raw: String): FinanceCmd.DayYield? {
    val cmd = parseFinance(normalize(raw).replace(Regex("""[?!.]+$"""), "").trim())
    return when (cmd) {
        is FinanceCmd.DayYield -> cmd
        is FinanceCmd.NetYield -> FinanceCmd.DayYield(
            amount = cmd.amount,
            product = cmd.product,
            pct = cmd.pct,
            rateYear = cmd.rateYear,
            days = round((cmd.months * 365.0) / 12.0).toInt(),
            businessDays = null,
            mil = false,
        )
        else -> null
    }
}

fun missingPeriodReply(raw: String): Answer? {
    val t = normalize(raw)
    if (!Regex("""\b(?:rend\w*|ganh\w*)\b""").containsMatchIn(t)) return null
    if (!Regex("""\bcdi\b""").containsMatchIn(t) && !Regex("""\b(?:cdbs?|lcis?|lcas?|lc|poupanca|tesouro|rdbs?)\b""").containsMatchIn(t)) return null
    if (!Regex("""\d""").containsMatchIn(t.replace(Regex("""\d[\d.,]*\s*%"""), " "))) return null
    if (Regex("""\d+\s*(?:dias?|semanas?|meses|mes|anos?)\b""").containsMatchIn(t)) return null
    return Answer(
        title = "Falta o prazo para calcular",
        text = "Em quanto tempo? Por exemplo: \"quanto rendem 4 mil com 100% CDI em 30 dias\" ou \"… em 2 anos\".",
    )
}

fun withPendingPeriod(pending: String?, raw: String): String {
    if (pending.isNullOrBlank()) return raw
    val t = normalize(raw).replace(Regex("""[?!.]+$"""), "").trim()
    val prazo = t.replace(Regex("""^em\s+"""), "")
    return if (Regex("""^\d+\s*(?:dias?|semanas?|meses|mes|anos?)(?:\s+uteis)?$""").matches(prazo)) {
        "$pending em $prazo"
    } else raw
}

private fun followUpDays(t: String, prev: FinanceCmd.DayYield?): FinanceCmd.DayYield? {
    if (prev == null) return null
    val pctOnly = Regex("""^(?:e |mas )?(?:a|com|em|se (?:for|fosse|rendesse|pagasse)|se fosse a)\s*(\d+(?:[.,]\d+)?)\s*%(?:\s*do\s*cdi)?$""").matchEntire(t)
    if (pctOnly != null) {
        val pct = pctOnly.groupValues[1].replace(',', '.').toDoubleOrNull()
        if (pct != null && pct > 0 && pct <= 400 && prev.rateYear == null) {
            return prev.copy(pct = pct)
        }
    }
    val m = Regex("""\b(\d+)\s*(dias?|semanas?|meses|mes|anos?)(\s+uteis)?\b""").find(t) ?: return null
    val restDigits = t.replace(m.value, " ").replace(Regex("""\d+\s*%"""), " ")
    if (Regex("""\d""").containsMatchIn(restDigits) || Regex("""\b(?:cdb|lci|lca|tesouro|poupanca|cdi)\b""").containsMatchIn(t)) {
        return null
    }
    val n = m.groupValues[1].toIntOrNull() ?: return null
    val uteis = m.groupValues[3].isNotEmpty()
    val unit = m.groupValues[2]
    val days = when {
        uteis -> round((n * 7.0) / 5.0).toInt()
        unit.startsWith("semana") -> n * 7
        unit.startsWith("mes") -> round((n * 365.0) / 12.0).toInt()
        unit.startsWith("ano") -> n * 365
        else -> n
    }
    return prev.copy(days = days, businessDays = if (uteis) n else null)
}
