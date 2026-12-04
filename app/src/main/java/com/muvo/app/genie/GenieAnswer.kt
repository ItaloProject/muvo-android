package com.muvo.app.genie

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round

const val FALLBACK_CDI = 13.65

fun money(v: Double): String = brl(v)
fun plain(v: Double): String = fmt(v)
private fun monthsLabel(n: Int): String = if (n == 1) "1 mês" else if (n < 24 || n % 12 != 0) "$n meses" else "${n / 12} anos"
private fun round2(v: Double): Double = round(v * 100.0) / 100.0

private val FIXED_HINT = Regex("""\b(aluguel|condominio|internet|netflix|spotify|disney|hbo|prime|youtube|assinatura|plano|seguro|financiamento|parcela|escola|faculdade|curso|academia|mensalidade|iptu|ipva|consorcio|celular|telefone)\b""")

fun guessType(name: String, said: String?): String =
    said ?: if (FIXED_HINT.containsMatchIn(normalize(name))) "fixo" else "variavel"

fun findItem(name: String, items: List<PlanItemSnap>, groupId: String? = null): PlanItemSnap? {
    val n = normalize(name)
    if (n.isEmpty()) return null
    val pool = if (groupId != null) items.filter { it.groupId == groupId } else items
    val norm = pool.map { it to normalize(it.name) }
    return norm.find { it.second == n }?.first
        ?: norm.find { it.second.startsWith(n) || n.startsWith(it.second) }?.first
        ?: norm.find { it.second.contains(n) || (n.length >= 4 && n.contains(it.second)) }?.first
        ?: norm.find { similar(n, it.second) }?.first
}

private data class Totals(
    val planned: Double,
    val actual: Double,
    val fixoPlanned: Double,
    val fixoActual: Double,
    val varPlanned: Double,
    val varActual: Double,
    val sobra: Double,
    val sobraPlanned: Double,
)

private fun totals(s: PlanSnapshot): Totals {
    val fixos = s.items.filter { it.type == "fixo" }
    val vars = s.items.filter { it.type == "variavel" }
    val planned = s.items.sumOf { it.planned }
    val actual = s.items.sumOf { it.actual }
    return Totals(
        planned = planned,
        actual = actual,
        fixoPlanned = fixos.sumOf { it.planned },
        fixoActual = fixos.sumOf { it.actual },
        varPlanned = vars.sumOf { it.planned },
        varActual = vars.sumOf { it.actual },
        sobra = s.salary - actual,
        sobraPlanned = s.salary - planned,
    )
}

data class ResolvedTarget(val label: String, val items: List<PlanItemSnap>)

fun resolveTarget(target: String, s: PlanSnapshot): ResolvedTarget? {
    val t = normalize(target).replace(Regex("""^(?:os|as|meus|minhas|gastos?|itens?)\s+"""), "")
    if (Regex("""^(?:variave(?:l|is)|gastos? variave(?:l|is))$""").matches(t)) {
        return ResolvedTarget("gastos variáveis", s.items.filter { it.type == "variavel" })
    }
    if (Regex("""^(?:fix[oa]s?|gastos? fix[oa]s?)$""").matches(t)) {
        return ResolvedTarget("gastos fixos", s.items.filter { it.type == "fixo" })
    }
    if (Regex("""^(?:tudo|todos?|geral|gastos?|despesas?|total|mes)$""").matches(t)) {
        return ResolvedTarget("todos os gastos", s.items)
    }
    val g = findGroup(t, s.groups.map { it.name })
    if (g != null) {
        val group = s.groups.first { it.name == g }
        return ResolvedTarget(group.name, s.items.filter { it.groupId == group.id })
    }
    val item = findItem(t, s.items)
    return item?.let { ResolvedTarget(it.name, listOf(it)) }
}

private fun daysLeft(s: PlanSnapshot): Pair<Int, Boolean> {
    val parts = s.month.split("-")
    val y = parts.getOrNull(0)?.toIntOrNull() ?: s.todayYear
    val m = parts.getOrNull(1)?.toIntOrNull() ?: s.todayMonth
    val current = s.todayYear == y && s.todayMonth == m
    val days = if (current) (s.daysInMonth - s.todayDay + 1).coerceAtLeast(1) else s.daysInMonth
    return days to current
}

data class CompoundRes(val fv: Double, val invested: Double, val interest: Double)

fun compound(initial: Double, monthly: Double, rateMonth: Double, n: Int): CompoundRes {
    val g = (1.0 + rateMonth).pow(n)
    val fv = initial * g + if (rateMonth != 0.0) monthly * ((g - 1.0) / rateMonth) else monthly * n
    val invested = initial + monthly * n
    return CompoundRes(round2(fv), round2(invested), round2(fv - invested))
}

data class InstallmentRes(val pmt: Double, val total: Double, val interest: Double)

fun installment(principal: Double, n: Int, rateMonth: Double): InstallmentRes {
    val pmt = if (rateMonth != 0.0) (principal * rateMonth) / (1.0 - (1.0 + rateMonth).pow(-n)) else principal / n
    return InstallmentRes(round2(pmt), round2(pmt * n), round2(pmt * n - principal))
}

fun termAnswer(term: GlossaryTerm): Answer = Answer(
    title = term.category,
    value = term.name,
    text = term.text,
    lines = term.points.map { AnswerLine(it.label, it.value) },
    chips = term.related.mapNotNull(::termById).take(3).map(::askAbout),
)

fun answer(cmd: GenieCmd, s: PlanSnapshot, cdi: Double = FALLBACK_CDI): Answer? {
    val t = totals(s)
    return when (cmd) {
        is GenieCmd.Calc -> Answer(
            title = cmd.expr.replace('*', '×').replace('/', '÷'),
            value = plain(cmd.value),
            raw = cmd.value,
        )
        is GenieCmd.Compound -> {
            val r = compound(cmd.initial, cmd.monthly, cmd.rateMonth, cmd.months)
            val lines = mutableListOf<AnswerLine>()
            if (cmd.initial > 0) lines.add(AnswerLine("Valor inicial", money(cmd.initial)))
            if (cmd.monthly > 0) lines.add(AnswerLine("Por mês", money(cmd.monthly)))
            lines.add(AnswerLine("Total que você colocou", money(r.invested)))
            lines.add(AnswerLine("Rendimento", money(r.interest), "good"))
            Answer(
                title = "Em ${monthsLabel(cmd.months)}, a ${cmd.rateLabel}",
                value = money(r.fv),
                raw = r.fv,
                tone = "good",
                lines = lines,
                note = "Simulação sem Imposto de Renda e com taxa constante no período.",
            )
        }
        is GenieCmd.Installment -> {
            val r = installment(cmd.principal, cmd.parcelas, cmd.rateMonth)
            val fitsIn = if (s.salary > 0) r.pmt / s.salary else null
            val lines = mutableListOf(
                AnswerLine("Valor financiado", money(cmd.principal)),
                AnswerLine("Total pago", money(r.total)),
            )
            if (r.interest > 0.005) lines.add(AnswerLine("Juros no total", money(r.interest), "bad"))
            if (fitsIn != null) lines.add(AnswerLine("Parte da sua renda", "${plain(fitsIn * 100)}%", if (fitsIn > 0.3) "bad" else null))
            Answer(
                title = "${cmd.parcelas}x de",
                value = money(r.pmt),
                raw = r.pmt,
                lines = lines,
                note = if (cmd.rateMonth != 0.0) null else "Sem juros: o valor dividido igualmente.",
            )
        }
        is GenieCmd.Save -> {
            if (cmd.months != null) {
                val per = round2(cmd.total / cmd.months)
                val gap = round2(per - t.sobraPlanned)
                val lines = if (s.salary > 0) {
                    listOf(
                        AnswerLine("Sobra planejada do mês", money(t.sobraPlanned)),
                        if (gap > 0) AnswerLine("Falta cortar por mês", money(gap), "bad")
                        else AnswerLine("Cabe na sobra, e ainda fica", money(-gap), "good"),
                    )
                } else emptyList()
                Answer(
                    title = "Para juntar ${money(cmd.total)} em ${monthsLabel(cmd.months)}",
                    value = "${money(per)} por mês",
                    raw = per,
                    lines = lines,
                )
            } else {
                val monthly = cmd.monthly ?: 0.0
                val n = if (monthly > 0) ceil(cmd.total / monthly).toInt() else 0
                Answer(
                    title = "Guardando ${money(monthly)} por mês",
                    value = monthsLabel(n),
                    raw = n.toDouble(),
                    note = "Para chegar a ${money(cmd.total)}, sem contar rendimento.",
                )
            }
        }
        is GenieCmd.Cut -> {
            val target = resolveTarget(cmd.target, s)
                ?: return Answer(
                    title = "Não encontrei \"${cmd.target}\" no seu planejamento.",
                    note = "Tente o nome de um grupo, de um item, \"fixos\" ou \"variáveis\".",
                )
            val base = target.items.sumOf { if (it.planned != 0.0) it.planned else it.actual }
            val saving = round2(if (cmd.pct != null) (base * cmd.pct) / 100.0 else min(cmd.value ?: 0.0, base))
            val lines = mutableListOf(
                AnswerLine("Hoje em ${target.label}", money(base)),
                AnswerLine("Em 12 meses", money(saving * 12), "good"),
            )
            if (s.salary > 0) {
                lines.add(
                    AnswerLine(
                        "Nova sobra planejada",
                        money(t.sobraPlanned + saving),
                        if (t.sobraPlanned + saving >= 0) "good" else "bad",
                    ),
                )
            }
            Answer(
                title = "Cortando ${if (cmd.pct != null) "${plain(cmd.pct)}%" else money(cmd.value ?: 0.0)} de ${target.label}",
                value = "+ ${money(saving)} por mês",
                raw = saving,
                tone = "good",
                lines = lines,
            )
        }
        is GenieCmd.Query -> query(cmd.topic, cmd.target, s, t, cdi)
        is GenieCmd.Chat -> chatAnswer(cmd.topic)
        is GenieCmd.Term -> cmd.ids.firstOrNull()?.let(::termById)?.let(::termAnswer)
        is GenieCmd.Finance -> answerFinance(
            cmd = cmd.cmd,
            cdi = cdi,
            plan = PlanNumbers(
                salary = s.salary,
                planned = t.planned,
                actual = t.actual,
                fixo = t.fixoPlanned,
                variavel = t.varPlanned,
                sobraPlanned = t.sobraPlanned,
            ),
            todayYear = s.todayYear,
            todayMonth = s.todayMonth,
            todayDay = s.todayDay,
        )
        GenieCmd.Help -> Answer(
            title = "Eu calculo e organizo seu mês",
            lines = listOf(
                AnswerLine("Contas", "15% de 3.000 · 1.200 em 12x"),
                AnswerLine("Itens", "adicionar Netflix 55 em Assinaturas"),
                AnswerLine("Gastos", "gastei 80 no mercado"),
                AnswerLine("Grupos", "novo grupo · criar grupo Lazer"),
                AnswerLine("Ajustes", "muda aluguel para 1.900 · apagar Netflix"),
                AnswerLine("Na sequência", "e o Spotify 22 · na verdade é 60 · mais 20 nele · coloque como real"),
                AnswerLine("Gasto real", "considere os próximos como gasto real · voltar ao planejado"),
                AnswerLine("Um grupo só", "considere os próximos itens no cartão (como reais) · sair do cartão"),
                AnswerLine("Renda", "recebi 800 de freela"),
                AnswerLine("Planos", "quanto posso gastar por dia?"),
                AnswerLine("Simulações", "500 por mês a 1% ao mês por 2 anos"),
                AnswerLine("Investimentos", "quanto rendem 10 mil no CDB a 110% do CDI em 2 anos · LCI a 90% ou CDB a 110%?"),
                AnswerLine("Metas", "viver de renda · regra 50/30/20"),
                AnswerLine("Dívidas", "2.000 no rotativo · quitar dívida de 3% ao mês ou investir? · SAC ou Price"),
                AnswerLine("Termos", "o que é CDB? · diferença entre LCI e CDB"),
            ),
        )
        else -> null
    }
}

private fun query(topic: String, target: String?, s: PlanSnapshot, t: Totals, cdi: Double): Answer {
    val noSalary = Answer(
        title = "Informe a renda do mês primeiro",
        note = "Toque em \"Renda do mês\" no topo, ou escreva por exemplo \"recebi 5.000 de salário\".",
    )
    return when (topic) {
        "sobra" -> {
            if (s.salary == 0.0) return noSalary
            Answer(
                title = if (t.sobra >= 0) "Sobra de ${s.monthLabel}" else "${s.monthLabel}: passou da renda",
                value = money(abs(t.sobra)),
                raw = t.sobra,
                tone = if (t.sobra >= 0) "good" else "bad",
                lines = listOf(
                    AnswerLine("Renda", money(s.salary)),
                    AnswerLine("Gasto até agora", money(t.actual)),
                    AnswerLine("Se gastar o planejado", money(t.sobraPlanned), if (t.sobraPlanned >= 0) "good" else "bad"),
                ),
            )
        }
        "dia" -> {
            if (s.salary == 0.0) return noSalary
            val (days, current) = daysLeft(s)
            val pending = s.items.sumOf { max(0.0, it.planned - it.actual) }
            val free = t.sobra - pending
            val perDay = round2(max(0.0, free) / days)
            Answer(
                title = if (current) "Livre por dia nos $days dias que faltam" else "Livre por dia em ${s.monthLabel}",
                value = money(perDay),
                raw = perDay,
                tone = if (free > 0) "good" else "bad",
                lines = listOf(
                    AnswerLine("Sobra hoje", money(t.sobra)),
                    AnswerLine("Contas planejadas ainda a pagar", money(pending)),
                    AnswerLine("Livre de verdade", money(free), if (free >= 0) "good" else "bad"),
                    AnswerLine("Por semana", money(perDay * 7)),
                ),
                note = if (free > 0) null else "O que falta pagar do planejado já consome a sobra.",
            )
        }
        "gasto" -> {
            val tg = if (target != null) resolveTarget(target, s) else ResolvedTarget("o mês", s.items)
            if (tg == null) return Answer(title = "Não encontrei \"$target\" no seu planejamento.")
            val actual = tg.items.sumOf { it.actual }
            val planned = tg.items.sumOf { it.planned }
            val over = actual > planned && planned > 0
            Answer(
                title = "Gasto em ${tg.label}",
                value = money(actual),
                raw = actual,
                tone = if (over) "bad" else null,
                lines = listOf(
                    AnswerLine("Planejado", money(planned)),
                    if (planned > 0) {
                        if (over) AnswerLine("Passou", money(actual - planned), "bad")
                        else AnswerLine("Ainda cabe", money(planned - actual), "good")
                    } else AnswerLine("Itens", tg.items.size.toString()),
                ),
            )
        }
        "renda" -> {
            if (s.salary == 0.0) return noSalary
            Answer(title = "Renda de ${s.monthLabel}", value = money(s.salary), raw = s.salary)
        }
        "fixos" -> {
            fun pct(v: Double) = if (s.salary != 0.0) " · ${plain((v / s.salary) * 100)}% da renda" else ""
            Answer(
                title = "Fixos e variáveis",
                lines = listOf(
                    AnswerLine("Fixos planejados", money(t.fixoPlanned) + pct(t.fixoPlanned)),
                    AnswerLine("Variáveis planejados", money(t.varPlanned) + pct(t.varPlanned)),
                    AnswerLine("Fixos gastos", money(t.fixoActual)),
                    AnswerLine("Variáveis gastos", money(t.varActual)),
                ),
                note = if (s.salary != 0.0 && t.fixoPlanned / s.salary > 0.5) {
                    "Os fixos passam da metade da renda: é onde um corte rende mais todo mês."
                } else null,
            )
        }
        "pagar" -> {
            val pend = s.items
                .map { it to (it.planned - it.actual) }
                .filter { it.second > 0 }
                .sortedByDescending { it.second }
            val total = pend.sumOf { it.second }
            if (pend.isEmpty()) {
                return Answer(
                    title = "Nada pendente em ${s.monthLabel}",
                    tone = "good",
                    value = "Tudo pago",
                    note = "Todos os itens já chegaram ao valor planejado.",
                )
            }
            Answer(
                title = "Falta pagar em ${s.monthLabel}",
                value = money(total),
                raw = total,
                lines = pend.take(6).map { AnswerLine(it.first.name, money(it.second)) },
                note = if (pend.size > 6) {
                    val rem = pend.size - 6
                    "E mais $rem ${if (rem == 1) "item" else "itens"}."
                } else "Diferença entre o planejado e o que já foi gasto em cada item.",
            )
        }
        "maiores" -> {
            val top = s.items.sortedByDescending { if (it.actual != 0.0) it.actual else it.planned }.take(5)
            if (top.isEmpty()) return Answer(title = "Ainda não há itens neste mês.")
            Answer(
                title = "Onde mais vai dinheiro",
                lines = top.map { i ->
                    val v = if (i.actual != 0.0) i.actual else i.planned
                    AnswerLine(i.name, money(v) + if (i.actual != 0.0) "" else " planejado")
                },
            )
        }
        "estourados" -> {
            val over = s.items.filter { it.planned > 0 && it.actual > it.planned }
            if (over.isEmpty()) {
                return Answer(title = "Nenhum item passou do planejado", tone = "good", value = "Tudo dentro")
            }
            Answer(
                title = "${over.size} ${if (over.size == 1) "item passou" else "itens passaram"} do planejado",
                value = money(over.sumOf { it.actual - it.planned }),
                tone = "bad",
                lines = over.map { AnswerLine(it.name, "+ ${money(it.actual - it.planned)}", "bad") },
            )
        }
        "dicas" -> tips(s, t, cdi)
        else -> Answer(
            title = "Resumo de ${s.monthLabel}",
            value = if (s.salary != 0.0) money(t.sobra) else null,
            tone = if (t.sobra >= 0) "good" else "bad",
            lines = listOf(
                AnswerLine("Renda", if (s.salary != 0.0) money(s.salary) else "não informada"),
                AnswerLine("Planejado", money(t.planned)),
                AnswerLine("Gasto", money(t.actual)),
                AnswerLine("Grupos e itens", "${s.groups.size} grupos · ${s.items.size} itens"),
            ),
            note = if (s.salary != 0.0) {
                if (t.sobra >= 0) "O número grande é a sobra até agora." else "O número grande é quanto passou da renda."
            } else null,
        )
    }
}

private fun tips(s: PlanSnapshot, t: Totals, cdi: Double): Answer {
    if (s.salary == 0.0) {
        return Answer(
            title = "Para dar dicas, preciso da sua renda do mês",
            note = "Toque em \"Renda do mês\" no topo, ou escreva por exemplo \"recebi 5.000 de salário\".",
        )
    }
    val lines = mutableListOf<AnswerLine>()
    val (days, current) = daysLeft(s)
    val pending = s.items.sumOf { max(0.0, it.planned - it.actual) }
    val free = t.sobra - pending
    if (free > 0) {
        val perDay = round2(free / days)
        lines.add(AnswerLine("Gasto do dia", "Até ${money(perDay)} por dia${if (current) " até o fim do mês" else ""}. O que não usar num dia vira sobra."))
    } else if (s.items.isNotEmpty()) {
        lines.add(AnswerLine("Atenção", "O que falta pagar (${money(pending)}) já consome a sobra. Segure os gastos variáveis até o mês fechar.", "bad"))
    }

    val over = s.items.filter { it.planned > 0 && it.actual > it.planned }.sortedByDescending { it.actual - it.planned }
    if (over.isNotEmpty()) {
        val names = over.take(2).joinToString(" e ") { it.name }
        val extra = over.sumOf { it.actual - it.planned }
        lines.add(AnswerLine("Passou do planejado", "$names${if (over.size > 2) " e mais ${over.size - 2}" else ""}: ${money(extra)} acima. Ajuste o planejado ou compense em outro item.", "bad"))
    }

    if (t.sobraPlanned < 0) {
        lines.add(AnswerLine("Planejado", "O planejado passa da renda em ${money(-t.sobraPlanned)}. Comece cortando os gastos variáveis.", "bad"))
    }

    if (t.fixoPlanned / s.salary > 0.5) {
        lines.add(AnswerLine("Fixos", "Os fixos levam ${plain((t.fixoPlanned / s.salary) * 100)}% da renda. Renegociar um plano, seguro ou assinatura rende todo mês."))
    }

    val topVar = s.items.filter { it.type == "variavel" }.maxByOrNull { if (it.planned != 0.0) it.planned else it.actual }
    val topBase = topVar?.let { if (it.planned != 0.0) it.planned else it.actual } ?: 0.0
    if (topVar != null && topBase >= 50) {
        val cut = round2(topBase * 0.1)
        lines.add(AnswerLine("Corte pequeno", "Cortar 10% de ${topVar.name} libera ${money(cut)} por mês, ${money(cut * 12)} em um ano."))
    }

    if (t.sobraPlanned > 0) {
        val monthlyCost = if (t.planned != 0.0) t.planned else t.actual
        if (monthlyCost > 0) {
            val reserve = round2(monthlyCost * 6)
            val n = ceil(reserve / t.sobraPlanned).toInt()
            lines.add(
                AnswerLine(
                    "Reserva de emergência",
                    if (n <= 120) {
                        "Seis meses de gastos dão ${money(reserve)}. Guardando a sobra planejada todo mês, você chega lá em ${monthsLabel(n)}."
                    } else {
                        "Seis meses de gastos dão ${money(reserve)}. Com a sobra de hoje levaria mais de 10 anos: vale aumentar a sobra antes."
                    },
                ),
            )
        }
        val rateMonth = (1.0 + cdi / 100.0).pow(1.0 / 12.0) - 1.0
        val year = compound(0.0, t.sobraPlanned, rateMonth, 12)
        lines.add(AnswerLine("Investir a sobra", "Guardar ${money(t.sobraPlanned)} por mês a 100% do CDI vira cerca de ${money(year.fv)} em um ano, ${money(year.interest)} só de rendimento.", "good"))
    }

    if (lines.isEmpty()) {
        lines.add(AnswerLine("Comece por aqui", "Lance os itens do mês, como aluguel, mercado e contas, para eu calcular dicas com os seus números."))
    }

    return Answer(
        title = "Dicas com os seus números de ${s.monthLabel}",
        lines = lines.take(5),
        note = "Calculado aqui no aparelho com o seu planejamento. Rendimento estimado sem Imposto de Renda.",
        chips = listOf("se eu cortar 10% dos variáveis?", "onde mais gasto?", "quanto posso gastar por dia?"),
    )
}
