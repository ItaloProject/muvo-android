package com.muvo.app.genie

import com.muvo.app.data.BotMessage
import com.muvo.app.data.sanitizeBotTurns
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class GenieRoutingTest {
    private val groups = listOf("ESSENCIAIS", "ASSINATURAS", "LAZER")
    private val plan = PlanSnapshot(
        month = "2026-12",
        monthLabel = "Dezembro 2026",
        salary = 5000.0,
        groups = listOf(PlanGroupSnap("g1", "ESSENCIAIS"), PlanGroupSnap("g2", "LAZER")),
        items = listOf(PlanItemSnap("i1", "Aluguel", "g1", "fixo", 2557.85, 2557.85)),
        todayYear = 2026,
        todayMonth = 12,
        todayDay = 4,
        daysInMonth = 31,
    )

    private val awaiting = ServerRouteContext(awaitingServer = true, lastWasServerAnswer = true)
    private val afterServer = ServerRouteContext(awaitingServer = false, lastWasServerAnswer = true)
    private val none = ServerRouteContext()

    private fun parse(s: String) = parseGenie(s, groups, 11.0)

    @Test
    fun respostasCurtasNaoViramLancamentoDeGasto() {
        listOf("6 meses", "30 dias", "e se for 2000?", "quanto rende 1k", "5 mil", "e no tesouro?").forEach {
            val cmd = parse(it)
            assertFalse(cmd is GenieCmd.AddItems, "«$it» virou lançamento: $cmd")
        }
    }

    @Test
    fun comandosReaisDeGastoContinuamLocais() {
        val spend = parse("gastei 50 no mercado")
        assertIs<GenieCmd.Spend>(spend)
        assertEquals(50.0, spend.value)

        val add = parse("adicionar Netflix 55 em Lazer")
        assertIs<GenieCmd.AddItems>(add)
        assertEquals("Netflix", add.items.first().name)
        assertEquals("Lazer", add.group)

        val bare = parse("Netflix 55")
        assertIs<GenieCmd.AddItems>(bare)
        assertEquals("Netflix", bare.items.first().name)
    }

    @Test
    fun comandosReaisNuncaVaoAoServidorPrimeiro() {
        listOf("gastei 50 no mercado", "adicionar Netflix 55 em Lazer", "Netflix 55", "quanto sobra no mês?").forEach {
            assertFalse(shouldAskServerFirst(it, awaiting), "«$it» não deveria ir ao servidor primeiro")
        }
    }

    @Test
    fun respostaCurtaApenasVaiAoServidorQuandoElePerguntou() {
        listOf("6 meses", "30 dias", "2000", "a primeira", "a segunda", "sim", "não", "PETR4", "tesouro", "em 2 anos", "1k").forEach {
            assertTrue(shouldAskServerFirst(it, awaiting), "«$it» deveria ir ao servidor")
            assertFalse(shouldAskServerFirst(it, none), "«$it» sem pergunta pendente deve ficar local")
        }
    }

    @Test
    fun continuacaoVaiAoServidorDepoisDeRespostaDele() {
        assertTrue(shouldAskServerFirst("e se for 2000?", afterServer))
        assertTrue(shouldAskServerFirst("e no tesouro?", afterServer))
        assertTrue(shouldAskServerFirst("e se for 2000?", awaiting))
        assertFalse(shouldAskServerFirst("e se for 2000?", none))
        assertFalse(shouldAskServerFirst("6 meses", afterServer))
    }

    @Test
    fun rendaPassivaVaiAoServidorEnaoViraSobraDoMes() {
        val q = "quanto tenho de renda passiva?"
        assertTrue(isServerFirstTopic(q))
        assertTrue(shouldAskServerFirst(q, none))
        val cmd = parse(q)
        assertFalse(cmd is GenieCmd.Query, "virou consulta local: $cmd")
        assertEquals(GenieCmd.Unknown, cmd)
        assertIs<GenieCmd.Query>(parse("quanto sobra no mês?"))
        assertFalse(isServerFirstTopic("o que é renda passiva?"))
    }

    @Test
    fun viverDeRendaVaiAoServidorEUsaValorExplicitoNoLocal() {
        val q = "viver de renda com 5 mil"
        assertTrue(isServerFirstTopic(q))
        val cmd = parse(q)
        assertIs<GenieCmd.Finance>(cmd)
        val freedom = cmd.cmd
        assertIs<FinanceCmd.Freedom>(freedom)
        assertEquals(5000.0, freedom.monthly)
        val ans = assertNotNull(answer(cmd, plan, 11.0))
        assertEquals(1_500_000.0, ans.raw)
        assertTrue(ans.lines.first().value.contains("5.000"), "custo de vida deveria ser 5.000, veio ${ans.lines.first().value}")
        assertTrue(ans.chips.any { it.startsWith("juntar") })
    }

    @Test
    fun viverDeRendaComPorMesContinuaFuncionando() {
        val cmd = parse("viver de renda com 5 mil por mês")
        assertIs<GenieCmd.Finance>(cmd)
        assertEquals(5000.0, (cmd.cmd as FinanceCmd.Freedom).monthly)
    }

    @Test
    fun historicoEnviadoIncluiRespostasLocaisEncadeadas() {
        val local = answerToText(
            Answer(
                title = "Rendimento estimado",
                value = "R$ 2.000,00",
                lines = listOf(AnswerLine("Em 12 meses", "R$ 2.260,00")),
            ),
        )
        assertTrue(local.contains("Rendimento estimado") && local.contains("Em 12 meses: R$ 2.260,00"))

        val turns = sanitizeBotTurns(
            listOf(
                BotMessage("assistant", "Olá!"),
                BotMessage("user", "quanto rende 1k"),
                BotMessage("assistant", "Em 12 meses rende cerca de R$ 113."),
                BotMessage("user", "e se for 2000?"),
                BotMessage("assistant", local),
                BotMessage("assistant", "Quer ver outra opção?"),
                BotMessage("user", ""),
                BotMessage("user", "e no tesouro?"),
            ),
        )
        assertEquals("user", turns.first().role)
        assertEquals(listOf("user", "assistant", "user", "assistant", "user"), turns.map { it.role })
        val all = turns.joinToString("\n") { it.content }
        assertTrue(all.contains("e se for 2000?"))
        assertTrue(all.contains("R$ 2.000,00"))
        assertTrue(all.contains("Quer ver outra opção?"))
        assertEquals("e no tesouro?", turns.last().content)
    }

    @Test
    fun historicoJuntaTurnosDoMesmoPapelSemPerderConteudo() {
        val turns = sanitizeBotTurns(
            listOf(
                BotMessage("user", "e se for 2000?"),
                BotMessage("user", "e no tesouro?"),
            ),
        )
        assertEquals(1, turns.size)
        assertTrue(turns[0].content.contains("2000") && turns[0].content.contains("tesouro"))
    }

    @Test
    fun replyAsksQuestionDetectaPerguntaNoFim() {
        assertTrue(replyAsksQuestion("Você recebe cerca de R$ 412 por mês. Quer ver de onde vem cada parte?"))
        assertFalse(replyAsksQuestion("Sua carteira rende 1,2% ao mês."))
    }

    @Test
    fun perguntasDeRendimentoNaoViramLancamentoDeRenda() {
        listOf(
            "quanto rende 1k", "quanto rende 1000 no cdb", "quanto rende 1000", "quanto renda 1k",
            "quanto rende 1k por mes", "rende 500", "rendimento de 1000", "quanto rendeu 1000",
        ).forEach {
            val cmd = parse(it)
            assertFalse(
                cmd is GenieCmd.AddIncome || cmd is GenieCmd.DraftIncome || cmd is GenieCmd.AddItems,
                "«$it» virou lançamento local: $cmd",
            )
        }
    }

    @Test
    fun perguntasDeRendimentoVaoAoServidorPrimeiro() {
        listOf("quanto rende 1k", "quanto rende 1000 no cdb", "rende 500", "rendimento de 1000", "Quanto rende 1k?").forEach {
            assertTrue(shouldAskServerFirst(it, none), "«$it» deveria ir ao servidor primeiro")
        }
    }

    @Test
    fun calculoCompletoDeRendimentoContinuaLocal() {
        val cmd = parse("quanto rendem 10 mil no cdb em 2 anos")
        assertIs<GenieCmd.Finance>(cmd)
        assertFalse(shouldAskServerFirst("quanto rendem 10 mil no cdb em 2 anos", none))
    }

    @Test
    fun lancamentoDeRendaComVerboContinuaLocal() {
        val recebi = parse("recebi 500 de renda")
        assertIs<GenieCmd.AddIncome>(recebi)
        assertEquals(500.0, recebi.value)
        val ganhei = parse("ganhei 200")
        assertIs<GenieCmd.AddIncome>(ganhei)
        assertEquals(200.0, ganhei.value)
        val adicionar = parse("adicionar renda 300")
        assertIs<GenieCmd.AddIncome>(adicionar)
        assertEquals(300.0, adicionar.value)
        val renda = parse("renda de 500")
        assertIs<GenieCmd.AddIncome>(renda)
        assertEquals(500.0, renda.value)
        listOf("recebi 500 de renda", "ganhei 200", "adicionar renda 300", "renda de 500").forEach {
            assertFalse(shouldAskServerFirst(it, none), "«$it» não deveria ir ao servidor primeiro")
        }
    }
}
