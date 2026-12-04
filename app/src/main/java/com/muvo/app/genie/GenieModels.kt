package com.muvo.app.genie

data class AnswerLine(
    val label: String,
    val value: String,
    val tone: String? = null, // "good" | "bad" | null
)

data class Answer(
    val title: String,
    val value: String? = null,
    val tone: String? = null, // "good" | "bad" | null
    val text: String? = null,
    val lines: List<AnswerLine> = emptyList(),
    val note: String? = null,
    val raw: Double? = null,
    val chips: List<String> = emptyList(),
)

data class PlanGroupSnap(
    val id: String,
    val name: String,
)

data class PlanItemSnap(
    val id: String,
    val name: String,
    val groupId: String,
    val type: String, // "fixo" | "variavel"
    val planned: Double,
    val actual: Double,
)

data class PlanSnapshot(
    val month: String,
    val monthLabel: String,
    val salary: Double,
    val groups: List<PlanGroupSnap>,
    val items: List<PlanItemSnap>,
    val todayYear: Int,
    val todayMonth: Int,
    val todayDay: Int,
    val daysInMonth: Int,
)

data class ParsedItem(
    val name: String,
    val value: Double,
    val type: String? = null, // "fixo" | "variavel" | null
    val calc: String? = null,
)

sealed class GenieCmd {
    data class Calc(val expr: String, val value: Double) : GenieCmd()
    data class AddItems(
        val items: List<ParsedItem>,
        val group: String?,
        val paid: Boolean = false,
        val bare: Boolean = false,
    ) : GenieCmd()
    data class DraftItem(val name: String?, val group: String?) : GenieCmd()
    data class Spend(
        val name: String,
        val value: Double?,
        val group: String?,
        val calc: String? = null,
    ) : GenieCmd()
    data class DraftSpend(val name: String, val group: String?, val value: Double? = null) : GenieCmd()
    data class CreateGroups(val names: List<String>) : GenieCmd()
    data class AddIncome(val description: String, val value: Double) : GenieCmd()
    data class DraftIncome(val description: String?) : GenieCmd()
    data class Remove(val target: String, val what: String? = null) : GenieCmd() // "item" | "group" | null
    data class SetPlanned(val name: String, val value: Double, val calc: String? = null) : GenieCmd()
    data class Query(val topic: String, val target: String? = null) : GenieCmd()
    data class Cut(val pct: Double?, val value: Double?, val target: String) : GenieCmd()
    data class Save(val total: Double, val months: Int?, val monthly: Double?) : GenieCmd()
    data class Compound(
        val monthly: Double,
        val initial: Double,
        val rateMonth: Double,
        val months: Int,
        val rateLabel: String,
    ) : GenieCmd()
    data class Installment(val principal: Double, val parcelas: Int, val rateMonth: Double) : GenieCmd()
    data class RealMode(val on: Boolean) : GenieCmd()
    data class Focus(val group: String?, val real: Boolean = false, val reset: Boolean = false) : GenieCmd()
    data object Help : GenieCmd()
    data class Chat(val topic: ChatTopic) : GenieCmd()
    data class Term(val ids: List<String>) : GenieCmd()
    data class Finance(val cmd: FinanceCmd) : GenieCmd()
    data object Unknown : GenieCmd()
}
