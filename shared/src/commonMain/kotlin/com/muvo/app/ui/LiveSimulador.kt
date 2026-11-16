package com.muvo.app.ui

import com.muvo.app.formato.arredondar

import com.muvo.app.formato.formatarDecimal

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.pow

/** Taxa mensal (%) equivalente a uma taxa anual (%), como toMonthly do site. */
private fun taxaMensalDeAnual(anual: Double): Double = ((1 + anual / 100).pow(1.0 / 12) - 1) * 100

/** Um ponto da evolução: mês, valor acumulado e total aportado. */
private data class PontoSim(val mes: Int, val valor: Double, val aportado: Double)

/**
 * Simulador de rendimentos da Live (sim-controls.tsx e seção "simular" do site).
 * Projeção hipotética: não altera a carteira nem o saldo.
 */
@Composable
fun LiveSimulador(patrimonio: Double, cdiAnual: Double, onPerguntarTaxa: ((String) -> Unit)? = null) {
    var inicialManual by remember { mutableStateOf<Double?>(null) }
    var mensal by remember { mutableDoubleStateOf(300.0) }
    var meses by remember { mutableIntStateOf(24) }
    var pctCdi by remember { mutableDoubleStateOf(100.0) }
    var taxaManual by remember { mutableDoubleStateOf(1.0) }
    var modoCdi by remember { mutableStateOf(true) }

    val inicial = round2(max(0.0, inicialManual ?: patrimonio))
    val taxaAnual = if (modoCdi) cdiAnual * pctCdi / 100 else ((1 + taxaManual / 100).pow(12) - 1) * 100
    val taxaMensal = if (modoCdi) taxaMensalDeAnual(taxaAnual) else taxaManual

    val pontos = remember(inicial, mensal, meses, taxaMensal) {
        val rate = taxaMensal / 100
        val lista = mutableListOf(PontoSim(0, inicial, inicial))
        var v = inicial
        for (m in 1..meses) {
            v = v * (1 + rate) + mensal
            lista += PontoSim(m, v, inicial + mensal * m)
        }
        lista
    }
    val final = pontos.last().valor
    val aportado = inicial + mensal * meses
    val rendimento = final - aportado
    val retornoPct = if (aportado > 0) rendimento / aportado * 100 else 0.0

    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("SIMULADOR DE RENDIMENTOS", style = SiteLabel, color = SITE_MUTED, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Text(
                "Digite o valor exato ou arraste. Projeção hipotética: não altera sua carteira nem seu saldo.",
                style = SiteMicro,
                color = SITE_MUTED,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        val forma = RoundedCornerShape(12.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SITE_CARD_BG, forma)
                .border(1.dp, SITE_CARD_BORDER, forma)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            ParametroSim(
                rotulo = "Valor inicial",
                formatoCampo = { brlCampo(it) },
                valor = inicial,
                minimo = 0.0,
                maximo = max(100_000.0, inicial),
                passo = 100.0,
                formatar = { moeda(it) },
                onValor = { inicialManual = it },
                prefixo = "R$",
            )
            ParametroSim(
                rotulo = "Aporte mensal",
                formatoCampo = { brlCampo(it) },
                valor = mensal,
                minimo = 0.0,
                maximo = 3000.0,
                passo = 50.0,
                formatar = { moeda(it) },
                onValor = { mensal = it },
                prefixo = "R$",
            )
            ParametroSim(
                rotulo = "Prazo",
                formatoCampo = { it.toInt().toString() },
                valor = meses.toDouble(),
                minimo = 1.0,
                maximo = 120.0,
                passo = 1.0,
                formatar = { "${it.toInt()} ${if (it.toInt() == 1) "mês" else "meses"}" },
                onValor = { meses = it.toInt() },
                prefixo = null,
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("RENDIMENTO", style = SiteLabel, color = SITE_MUTED)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = modoCdi, onClick = { modoCdi = true }, label = { Text("% do CDI") })
                    FilterChip(selected = !modoCdi, onClick = { modoCdi = false }, label = { Text("Taxa mensal") })
                }
                if (modoCdi) {
                    ParametroSim(
                        rotulo = "Percentual do CDI",
                        valor = pctCdi,
                        minimo = 0.0,
                        maximo = 150.0,
                        passo = 1.0,
                        formatar = { pctCampo(it) },
                        onValor = { pctCdi = it },
                        prefixo = null,
                    )
                } else {
                    ParametroSim(
                        rotulo = "Taxa ao mês",
                        valor = taxaManual,
                        minimo = 0.0,
                        maximo = 2.0,
                        passo = 0.01,
                        formatar = { pctCampo(it) },
                        onValor = { taxaManual = it },
                        prefixo = null,
                    )
                }
            }
        }

        // Pergunta ao Muvo se a taxa está boa: abre o assistente já com a pergunta, como no site.
        onPerguntarTaxa?.let { perguntar ->
            OutlinedButton(
                onClick = { perguntar("Essa taxa de ${pctCampo(taxaMensal)} ao mês está boa para investir?") },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Perguntar ao Muvo se essa taxa está boa") }
        }

        // Resultado: patrimônio final em destaque, retorno e os dois totais.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SITE_CARD_BG, forma)
                .border(1.dp, SITE_CARD_BORDER, forma)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "PATRIMÔNIO EM $meses ${if (meses == 1) "MÊS" else "MESES"}",
                style = SiteLabel,
                color = SITE_MUTED,
                textAlign = TextAlign.Center,
            )
            Text(moeda(final), style = SiteNumberXl.copy(fontSize = 36.sp, lineHeight = 40.sp), textAlign = TextAlign.Center)
            Box(
                modifier = Modifier
                    .background(Color(0x26059669), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    "+${numeroEditavel(retornoPct)}% de retorno sobre o que você aportou",
                    style = SiteMicro.copy(fontWeight = FontWeight.Black),
                    color = Color(0xFF10B981),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TotalSim("Juros", "+${moeda(max(0.0, rendimento))}", Color(0xFF10B981), Modifier.weight(1f))
                TotalSim("Aportado", moeda(aportado), SITE_FOREGROUND, Modifier.weight(1f))
            }
        }

        // Gráfico de evolução (até 24 barras, como SimChart com maxBars=24).
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SITE_CARD_BG, forma)
                .border(1.dp, SITE_CARD_BORDER, forma)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GraficoEvolucao(pontos)
            Text(
                "Evolução em $meses ${if (meses == 1) "mês" else "meses"} rendendo ${
                    if (modoCdi) "${numeroEditavel(pctCdi)}% do CDI" else "${numeroEditavel(taxaManual)}% ao mês"
                }, antes do Imposto de Renda",
                style = SiteMicro,
                color = SITE_MUTED,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TotalSim(rotulo: String, valor: String, cor: Color, modifier: Modifier) {
    val forma = RoundedCornerShape(10.dp)
    Column(
        modifier = modifier
            .border(1.dp, SITE_CARD_BORDER, forma)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(rotulo.uppercase(), style = SiteLabel, color = SITE_MUTED)
        Text(valor, style = SiteNumberMd, color = cor)
    }
}

/** Parâmetro do simulador: campo digitável, controle deslizante e os limites visíveis. */
@Composable
private fun ParametroSim(
    rotulo: String,
    valor: Double,
    minimo: Double,
    maximo: Double,
    passo: Double,
    formatar: (Double) -> String,
    onValor: (Double) -> Unit,
    prefixo: String?,
    formatoCampo: (Double) -> String = { numeroEditavel(it) },
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        var texto by remember(valor) { mutableStateOf(formatoCampo(valor)) }
        SiteCampo(
            rotulo = rotulo,
            valor = texto,
            onValor = { digitado ->
                texto = digitado
                parseMoeda(digitado)?.let { if (it >= 0) onValor(it) }
            },
            prefixo = prefixo,
            tecladoNumerico = true,
        )
        Slider(
            value = valor.coerceIn(minimo, maximo).toFloat(),
            onValueChange = { onValor(round2(it.toDouble())) },
            valueRange = minimo.toFloat()..maximo.toFloat(),
            steps = 0,
            colors = SliderDefaults.colors(
                thumbColor = SITE_FOREGROUND,
                activeTrackColor = SITE_FOREGROUND.copy(alpha = 0.8f),
                inactiveTrackColor = Color(0xFF1F1F1F),
            ),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatar(minimo), style = SiteTiny, color = SITE_MUTED)
            Text(formatar(maximo), style = SiteTiny, color = SITE_MUTED)
        }
    }
}

/** Barras da evolução: amostra de até 24 meses, com o valor final em destaque. */
@Composable
private fun GraficoEvolucao(pontos: List<PontoSim>) {
    val amostra = if (pontos.size <= 24) pontos else {
        val passo = (pontos.size - 1) / 23.0
        (0 until 24).map { pontos[(it * passo).toInt().coerceAtMost(pontos.size - 1)] }
    }
    val maximo = max(1.0, amostra.maxOf { it.valor })
    Canvas(modifier = Modifier.fillMaxWidth().height(160.dp)) {
        val espaco = 4.dp.toPx()
        val largura = (size.width - espaco * (amostra.size - 1)) / amostra.size
        amostra.forEachIndexed { i, p ->
            val altura = (p.valor / maximo * size.height).toFloat().coerceAtLeast(2f)
            val x = i * (largura + espaco)
            drawRoundRect(
                color = if (i == amostra.lastIndex) SITE_FOREGROUND else SITE_FOREGROUND.copy(alpha = 0.35f),
                topLeft = Offset(x, size.height - altura),
                size = Size(largura, altura),
                cornerRadius = CornerRadius(3.dp.toPx()),
            )
        }
    }
}

private fun round2(n: Double): Double = arredondar(n * 100) / 100.0

/** Valor em reais no campo digitável, com separador de milhar e duas casas, como o site (pt-BR). */
private fun brlCampo(v: Double): String = formatarDecimal(v, 2, true)

/** Percentual com duas casas e o sinal de % (nos campos e nas réguas). */
private fun pctCampo(v: Double): String = formatarDecimal(v, 2) + "%"
