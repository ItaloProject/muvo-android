package com.muvo.app.robo

import com.muvo.app.data.InvestmentAccount
import com.muvo.app.data.MuvoApi
import com.muvo.app.data.accountBalance
import com.muvo.app.data.addInvestment
import com.muvo.app.data.investmentAccounts
import com.muvo.app.data.investments
import com.muvo.app.data.updateAccountBalance
import com.muvo.app.ui.ajustarSaldoEmConta
import com.muvo.app.ui.moeda
import java.time.LocalDate
import kotlin.math.abs

/** Destino de um valor lido na tela: o saldo em conta ou uma conta de investimento. */
data class SyncTarget(
    val id: String?,
    val name: String,
    val institution: String,
    val current: Double,
    val isTurbo: Boolean,
    val isCash: Boolean,
)

private fun isCash(a: InvestmentAccount) = a.name.trim().equals("Saldo em Conta", ignoreCase = true)

/** Contas do usuário com o saldo de hoje (chamar fora da thread principal). */
fun MuvoApi.loadSyncTargets(): List<SyncTarget> {
    val contas = investmentAccounts()
    val lancamentos = investments()
    fun saldo(a: InvestmentAccount) = if (a.isTurbo) a.currentBalance else accountBalance(lancamentos, a.id)

    val caixa = contas.firstOrNull { isCash(it) }
    val alvos = mutableListOf(
        SyncTarget(
            id = caixa?.id,
            name = "Saldo em conta",
            institution = caixa?.institution.orEmpty(),
            current = caixa?.let { saldo(it) } ?: 0.0,
            isTurbo = false,
            isCash = true,
        ),
    )
    contas.filter { !isCash(it) }.forEach { a ->
        alvos += SyncTarget(a.id, a.name, a.institution, saldo(a), a.isTurbo, isCash = false)
    }
    return alvos
}

/** Melhor destino para um valor lido: pelo nome da conta no rótulo; senão a única conta do banco da tela. */
fun escolherDestino(valor: ScreenValue, banco: String?, alvos: List<SyncTarget>): SyncTarget? {
    if (valor.kind == ValueKind.CONTA) return alvos.firstOrNull { it.isCash }
    val rotulo = RoboScreenReader.norm(valor.label)
    val investimentos = alvos.filter { !it.isCash }

    val porNome = investimentos.firstOrNull { alvo ->
        RoboScreenReader.norm(alvo.name).split(" ").filter { it.length >= 4 }.any { rotulo.contains(it) }
    }
    if (porNome != null) return porNome

    if (banco != null) {
        val chave = RoboScreenReader.norm(banco)
        val doBanco = investimentos.filter {
            RoboScreenReader.norm(it.institution).contains(chave) || RoboScreenReader.norm(it.name).contains(chave)
        }
        if (doBanco.size == 1) return doBanco.first()
    }
    return null
}

/** Grava `novo` no destino. Devolve a frase do resultado. Só chamar depois do "Aplicar" do usuário. */
fun MuvoApi.aplicarValorLido(alvo: SyncTarget, novo: Double): String {
    val delta = Math.round((novo - alvo.current) * 100) / 100.0
    if (abs(delta) < 0.005) return "${alvo.name}: já estava em ${moeda(novo)}."
    return when {
        alvo.isCash -> {
            ajustarSaldoEmConta(novo)
            "Saldo em conta: ${moeda(alvo.current)} → ${moeda(novo)}."
        }
        alvo.isTurbo && alvo.id != null -> {
            updateAccountBalance(alvo.id, novo)
            "${alvo.name}: ${moeda(alvo.current)} → ${moeda(novo)}."
        }
        alvo.id != null && delta > 0 -> {
            addInvestment(alvo.id, "rendimento", delta, "Rendimento lido da tela do banco", LocalDate.now().toString())
            "${alvo.name}: +${moeda(delta)} de rendimento (agora ${moeda(novo)})."
        }
        else -> "${alvo.name}: o valor da tela (${moeda(novo)}) é menor que o registrado (${moeda(alvo.current)}). Registre o resgate no Investir."
    }
}
