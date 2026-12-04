package com.muvo.app.genie

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GenieEngineTest {

    private val sampleGroups = listOf(
        PlanGroupSnap("g1", "ESSENCIAIS"),
        PlanGroupSnap("g2", "ASSINATURAS"),
        PlanGroupSnap("g3", "LAZER"),
    )

    private val sampleItems = listOf(
        PlanItemSnap("i1", "Aluguel", "g1", "fixo", 2000.0, 2000.0),
        PlanItemSnap("i2", "Mercado", "g1", "variavel", 900.0, 1050.0),
        PlanItemSnap("i3", "Netflix", "g2", "fixo", 55.0, 0.0),
        PlanItemSnap("i4", "Cinema", "g3", "variavel", 200.0, 50.0),
    )

    private val samplePlan = PlanSnapshot(
        month = "2026-11",
        monthLabel = "Novembro 2026",
        salary = 5000.0,
        groups = sampleGroups,
        items = sampleItems,
        todayYear = 2026,
        todayMonth = 11,
        todayDay = 15,
        daysInMonth = 30,
    )

    private val groupNames = sampleGroups.map { it.name }

    private fun assertNear(expected: Double, actual: Double?, tol: Double = 0.05) {
        assertNotNull(actual, "Expected ~$expected but got null")
        assertTrue(abs(expected - actual) <= tol, "Expected $expected ± $tol but got $actual")
    }

    // ── GenieCalc ─────────────────────────────────────────────────────────────

    @Test
    fun calcEvaluatesPortugueseExpressionsAndFormats() {
        assertNear(450.0, evaluate("15% de 3.000"))
        assertNear(2398.8, evaluate("12x 199,90"))
        assertNear(1500.0, evaluate("1,5k"))
        assertNear(2000.0, evaluate("2 mil"))
        assertNear(220.0, evaluate("200 + 10%"))
        assertNear(180.0, evaluate("200 - 10%"))
        assertEquals("1.234,56", formatPtBr(1234.56, 2, 2))
        assertEquals("10.000 + 500", groupCalcNumbers("10000 + 500"))
        assertEquals("cafe e acao", normalize("Café   e  ação"))
    }

    // ── GenieFuzzy ────────────────────────────────────────────────────────────

    @Test
    fun fuzzyFixesTyposAndMatchesSimilarWords() {
        assertEquals(0, distance("netflix", "netflix"))
        assertTrue(similar("gastei", "gaste"))
        assertTrue(fixTypos("qunto sobra").contains("quanto"))
    }

    // ── GenieFinanceCalc ──────────────────────────────────────────────────────

    @Test
    fun financeCalcComputesIrIofBusinessDaysAndEquivalence() {
        assertEquals(0.225, regressiveIncomeTaxRate(90.0))
        assertEquals(0.20, regressiveIncomeTaxRate(200.0))
        assertEquals(0.175, regressiveIncomeTaxRate(400.0))
        assertEquals(0.15, regressiveIncomeTaxRate(800.0))

        assertNear(0.96, iofRate(1), 0.001)
        assertNear(0.50, iofRate(15), 0.001)
        assertEquals(0.0, iofRate(30))

        val bdays = businessDaysOf(10, 2026, 11, 4)
        assertTrue(bdays in 6..8, "Expected 6..8 business days, got $bdays")

        val dayYield = netYieldDays(1000.0, 0.1315, 15, taxFree = false, year = 2026, month = 11, dayOfMonth = 4)
        assertTrue(dayYield.gross > 0)
        assertTrue(dayYield.iof > 0)
        assertTrue(dayYield.tax >= 0)
        assertTrue(dayYield.finalAmount > 1000.0)

        // LCI 85% do CDI vs CDB equivalente (acima de 2 anos IR = 15% => 85/0.85 = 100%)
        assertNear(100.0, taxedEquivalent(85.0, 25.0))
        assertNear(85.0, taxFreeEquivalent(100.0, 25.0))
    }

    // ── GenieParse & GenieAnswer ──────────────────────────────────────────────

    @Test
    fun parsesPlanningCommandsAndSimulations() {
        val addCmd = parseGenie("adicionar Netflix 55 em Assinaturas", groupNames, 13.15)
        assertIs<GenieCmd.AddItems>(addCmd)
        assertEquals("Assinaturas", addCmd.group)
        assertEquals("ASSINATURAS", findGroup(addCmd.group!!, groupNames))
        assertEquals(1, addCmd.items.size)
        assertEquals("Netflix", addCmd.items[0].name)
        assertNear(55.0, addCmd.items[0].value)

        val spendCmd = parseGenie("gastei 80 no mercado", groupNames, 13.15)
        assertIs<GenieCmd.Spend>(spendCmd)
        assertNear(80.0, spendCmd.value)
        assertTrue(spendCmd.name.contains("mercado", ignoreCase = true))

        val createCmd = parseGenie("criar grupo Lazer e Saúde", groupNames, 13.15)
        assertIs<GenieCmd.CreateGroups>(createCmd)
        assertEquals(2, createCmd.names.size)

        val cutCmd = parseGenie("se eu cortar 20% dos variáveis?", groupNames, 13.15)
        assertIs<GenieCmd.Cut>(cutCmd)
        val cutAns = answer(cutCmd, samplePlan, 13.15)
        assertNotNull(cutAns)
        assertTrue(cutAns.raw != null && cutAns.raw!! > 0)

        val dailyCmd = parseGenie("quanto posso gastar por dia?", groupNames, 13.15)
        assertIs<GenieCmd.Query>(dailyCmd)
        val dailyAns = answer(dailyCmd, samplePlan, 13.15)
        assertNotNull(dailyAns)
        assertNotNull(dailyAns.value)

        val compoundCmd = parseGenie("500 por mês a 1% ao mês por 2 anos", groupNames, 13.15)
        assertIs<GenieCmd.Compound>(compoundCmd)
        val compoundAns = answer(compoundCmd, samplePlan, 13.15)
        assertNotNull(compoundAns)
        assertTrue((compoundAns.raw ?: 0.0) > 12000.0)

        val instCmd = parseGenie("parcela de 10.000 em 12x a 2% ao mês", groupNames, 13.15)
        assertIs<GenieCmd.Installment>(instCmd)
        val instAns = answer(instCmd, samplePlan, 13.15)
        assertNotNull(instAns)
        assertTrue((instAns.raw ?: 0.0) in 940.0..950.0)
    }

    @Test
    fun parsesAndAnswersFinanceQueries() {
        val cdb15 = parseGenie("1000 no cdb 100% por 15 dias", groupNames, 13.15)
        assertIs<GenieCmd.Finance>(cdb15)
        val cdb15Ans = answer(cdb15, samplePlan, 13.15)
        assertNotNull(cdb15Ans)
        assertTrue(cdb15Ans.lines.any { "IOF" in it.label })

        val cdbUteis = parseGenie("1000 no cdb 100% por 10 dias uteis", groupNames, 13.15)
        assertIs<GenieCmd.Finance>(cdbUteis)
        val finUteis = cdbUteis.cmd
        assertIs<FinanceCmd.DayYield>(finUteis)
        assertEquals(10, finUteis.businessDays)
        assertEquals(14, finUteis.days) // round(10 * 7 / 5) = 14

        val compareCmd = parseGenie("cdb 100% ou lci 88%", groupNames, 13.15)
        assertIs<GenieCmd.Finance>(compareCmd)
        val compareAns = answer(compareCmd, samplePlan, 13.15)
        assertNotNull(compareAns)
        assertTrue(compareAns.value?.contains("LCI", ignoreCase = true) == true)

        val netCmd = parseGenie("quanto rende 10 mil na poupanca em 1 ano", groupNames, 13.15)
        assertIs<GenieCmd.Finance>(netCmd)
        val netFin = netCmd.cmd
        assertIs<FinanceCmd.NetYield>(netFin)
        assertNear(10_000.0, netFin.amount)
        assertEquals(12, netFin.months)

        val milCmd = parseGenie("4 dias de 4000 mil no cdb", groupNames, 13.15)
        assertIs<GenieCmd.Finance>(milCmd)
        val milFin = milCmd.cmd
        assertIs<FinanceCmd.DayYield>(milFin)
        assertNear(4000.0, milFin.amount)
        assertTrue(milFin.mil)

        val budgetCmd = parseGenie("regra 50 30 20", groupNames, 13.15)
        assertIs<GenieCmd.Finance>(budgetCmd)
        val budgetAns = answer(budgetCmd, samplePlan, 13.15)
        assertNotNull(budgetAns)
        assertTrue(budgetAns.lines.isNotEmpty())
    }

    // ── Context, Learn, Suggest, Glossary, Chat ───────────────────────────────

    @Test
    fun contextLearnSuggestGlossaryAndWebChatWork() {
        val fu = followUp("na verdade era 75", GenieMemory(item = "Mercado", group = "ESSENCIAIS", last = "spend"))
        assertIs<FollowUp.Correct>(fu)
        assertNear(75.0, fu.value)

        val paidFu = followUp("já paguei", GenieMemory(item = "Netflix", group = "ASSINATURAS", last = "addItems"))
        assertIs<FollowUp.Paid>(paidFu)

        val tpl = toTemplate("bota 55 na netflix", "adicionar netflix 55")
        assertNotNull(tpl)
        assertEquals("adicionar netflix 89", applyLearned("bota 89 na netflix", listOf(tpl)))
        assertTrue(looksLikeRephrase("bota 55 na netflix", "adicionar netflix 55"))

        val cmdSuggestions = suggest("ad", listOf("Netflix", "Mercado"))
        assertTrue(cmdSuggestions.any { it.value == "adicionar " })

        val itemSuggestions = suggest("gastei 50 no net", listOf("Netflix", "Mercado"))
        assertTrue(itemSuggestions.any { it.label == "Netflix" })

        val terms = findTerms("o que e selic")
        assertTrue(terms.any { it.id == "selic" })

        assertTrue(looksLikeWebQuestion("qual a cotação do dólar hoje?"))
        assertFalse(looksLikeWebQuestion("15 + 20"))
        assertTrue(buildSearchQuery("e em euro?", "qual a cotação do dólar hoje?").contains("cotação"))
    }
}
