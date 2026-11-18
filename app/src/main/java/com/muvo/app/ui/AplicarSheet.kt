package com.muvo.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.muvo.app.data.taxaTitulo
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Título que pode ser aplicado: nome, instituição sugerida, indexador e taxa de referência. */
data class TituloAplicavel(
    val nome: String,
    val instituicao: String,
    /** cdi, pre, ipca ou selic: o mesmo índice que a conta guarda. */
    val indice: String,
    val taxa: Double,
    /** Isento de Imposto de Renda (LCI e LCA). */
    val isento: Boolean,
)

/** Aplicação que a pessoa confirmou: valor, taxa e datas, prontos para registrar. */
data class AplicacaoTitulo(
    val valor: Double,
    val taxa: Double,
    val instituicao: String,
    /** aaaa-mm-dd, ou null quando a pessoa não informou. */
    val vencimento: String?,
    /** aaaa-mm-dd. */
    val data: String,
)

private val FORMATO_BR: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/** dd/mm/aaaa → aaaa-mm-dd, ou null se a data não existir. */
fun dataIsoDeBr(texto: String): String? = runCatching {
    LocalDate.parse(texto.trim(), FORMATO_BR).toString()
}.getOrNull()

/**
 * Registra uma aplicação no título escolhido.
 * Não compra nada no banco: a pessoa faz a compra lá e registra o valor aqui.
 */
@Composable
fun AplicarTituloSheet(
    titulo: TituloAplicavel,
    onSalvar: (AplicacaoTitulo) -> Unit,
    onDismiss: () -> Unit,
) {
    var valor by remember { mutableStateOf("") }
    var taxa by remember { mutableStateOf(numeroEditavel(titulo.taxa)) }
    var instituicao by remember { mutableStateOf(titulo.instituicao) }
    var vencimento by remember { mutableStateOf("") }
    var data by remember { mutableStateOf(LocalDate.now().format(FORMATO_BR)) }

    val valorNum = parseMoeda(valor)
    val taxaNum = parseMoeda(taxa)
    val dataIso = dataIsoDeBr(data)
    val vencIso = if (vencimento.isBlank()) null else dataIsoDeBr(vencimento)
    val vencimentoInvalido = vencimento.isNotBlank() && vencIso == null
    val valido = valorNum != null && valorNum > 0 &&
        taxaNum != null && taxaNum > 0 &&
        instituicao.isNotBlank() &&
        dataIso != null && !vencimentoInvalido

    PaginaInvestir(
        titulo = "Registrar aplicação",
        descricao = "Compre no banco ou no Tesouro e lance o valor aqui.",
        onDismiss = onDismiss,
    ) {
        ResumoTituloAplicacao(
            nome = titulo.nome,
            taxa = taxaNum?.takeIf { it > 0 }?.let { taxaTitulo(titulo.indice, it) }
                ?: taxaTitulo(titulo.indice, titulo.taxa),
            detalhe = if (titulo.isento) "Isento de Imposto de Renda" else null,
        )

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SiteCampo(
                rotulo = "Valor aplicado",
                valor = valor,
                onValor = { valor = it },
                prefixo = "R$",
                placeholder = "0,00",
                tecladoNumerico = true,
                grande = true,
            )
            SiteCampo(
                rotulo = "Taxa",
                valor = taxa,
                onValor = { taxa = it },
                placeholder = "0,00",
                tecladoNumerico = true,
            )
            SiteCampo(
                rotulo = "Instituição",
                valor = instituicao,
                onValor = { instituicao = it.take(60) },
                placeholder = "Ex: Banco Inter",
            )
            SiteCampo(
                rotulo = "Vencimento (opcional)",
                valor = vencimento,
                onValor = { vencimento = it.take(10) },
                placeholder = "dd/mm/aaaa",
            )
            if (vencimentoInvalido) {
                Text("Use o formato dd/mm/aaaa.", style = SiteMicro, color = SITE_DESTRUCTIVE)
            }
            SiteCampo(
                rotulo = "Data da aplicação",
                valor = data,
                onValor = { data = it.take(10) },
                placeholder = "dd/mm/aaaa",
            )
        }

        RodapeFolha(
            textoSalvar = "Registrar aplicação",
            habilitado = valido,
            onSalvar = {
                onSalvar(
                    AplicacaoTitulo(
                        valor = valorNum ?: 0.0,
                        taxa = taxaNum ?: 0.0,
                        instituicao = instituicao.trim(),
                        vencimento = vencIso,
                        data = dataIso ?: LocalDate.now().toString(),
                    ),
                )
            },
            onCancelar = onDismiss,
        )
    }
}
