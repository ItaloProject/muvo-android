package com.muvo.app.robo

import android.graphics.Bitmap
import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.text.Normalizer
import kotlin.math.abs

/** Tipo de valor em R$ lido na tela. */
enum class ValueKind { CONTA, INVEST, OUTRO }

/** Um valor em R$ com o rótulo que aparece junto dele na tela. */
data class ScreenValue(val label: String, val amount: Double, val kind: ValueKind)

/** O que o Muvo entendeu da tela. */
data class ScreenReading(
    val bank: String?,
    val values: List<ScreenValue>,
    val lines: List<String>,
) {
    val conta: List<ScreenValue> get() = values.filter { it.kind == ValueKind.CONTA }
    val invest: List<ScreenValue> get() = values.filter { it.kind == ValueKind.INVEST }
    /** Valores elegíveis para sincronizar (conta + investimento; ou valores em R$ que não são fatura/limite). */
    val syncable: List<ScreenValue>
        get() = (conta + invest).ifEmpty {
            values.filter { !RoboScreenReader.isDebtOrCard(it.label) }
        }
    val isBlank: Boolean get() = lines.isEmpty()
}

/**
 * Lê a tela com OCR no aparelho (ML Kit, modelo embutido). Nenhum print sai do celular:
 * só números e rótulos lidos aqui são usados, e só depois de o usuário confirmar.
 */
object RoboScreenReader {

    private const val TAG = "RoboScreenReader"
    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    private class OcrLine(val text: String, val left: Int, val top: Int, val right: Int, val bottom: Int) {
        val height get() = (bottom - top).coerceAtLeast(1)
        val centerY get() = (top + bottom) / 2
    }

    // "R$ 1.234,56", tolerando falhas comuns de OCR ("RS", "R5", "R§", espaço entre R e $, ponto nos centavos).
    private val DINHEIRO = Regex("""R\s?[${'$'}S5§]\s*(\d{1,3}(?:\.\d{3})+|\d+)\s*[,.]\s*(\d{2})(?!\d|\s?%)""")

    private val BANCOS = listOf(
        "Nubank" to listOf("nubank", "nucoin", "nu conta", "ultravioleta"),
        "Inter" to listOf("banco inter", "inter shop", "inter invest"),
        "Itaú" to listOf("itau"),
        "Bradesco" to listOf("bradesco"),
        "Santander" to listOf("santander"),
        "C6 Bank" to listOf("c6 bank", "c6bank"),
        "Mercado Pago" to listOf("mercado pago", "mercadopago"),
        "PicPay" to listOf("picpay"),
        "XP" to listOf("xp investimentos", "xp inc"),
        "Rico" to listOf("rico investimentos", "rico.com"),
        "BTG" to listOf("btg pactual"),
        "Banco do Brasil" to listOf("banco do brasil"),
        "Caixa" to listOf("caixa economica", "caixa tem"),
        "Neon" to listOf("banco neon"),
        "PagBank" to listOf("pagbank", "pagseguro"),
        "Will Bank" to listOf("will bank", "willbank"),
    )

    private val PALAVRAS_OUTRO = listOf(
        "fatura", "cartao", "limite", "parcel", "vencimento", "emprestimo", "divida", "boleto", "pix", "cashback",
    )
    private val PALAVRAS_INVEST = listOf(
        "invest", "guardad", "caixinha", "cofrinho", "rendend", "rendimento", "aplica", "turbo",
        "poupanc", "cdb", "lci", "lca", "tesouro", "patrimonio", "reserva", "renda fixa", "acoes", "fii",
        "carteira", "provento", "dividendo", "fundo", "cripto", "bolsa", "valor total", "liquidez", "cdi", "total",
    )
    private val PALAVRAS_CONTA = listOf("saldo", "conta", "disponivel", "dinheiro", "corrente", "caixa")

    fun norm(texto: String): String =
        Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

    fun isDebtOrCard(rotulo: String): Boolean {
        val n = norm(rotulo)
        return PALAVRAS_OUTRO.any { n.contains(it) }
    }

    /** Roda o OCR (chamar fora da thread principal). */
    fun read(bitmap: Bitmap): ScreenReading {
        val result = Tasks.await(recognizer.process(InputImage.fromBitmap(bitmap, 0)))
        val lines = result.textBlocks.flatMap { it.lines }.mapNotNull { l ->
            val box = l.boundingBox ?: return@mapNotNull null
            OcrLine(l.text.trim(), box.left, box.top, box.right, box.bottom)
        }.filter { it.text.isNotBlank() }
        val reading = interpret(lines)
        Log.d(
            TAG,
            "OCR bank=${reading.bank} lines=${reading.lines.size} values=${reading.values.size} " +
                "(conta=${reading.conta.size}, invest=${reading.invest.size})",
        )
        return reading
    }

    private fun interpret(lines: List<OcrLine>): ScreenReading {
        val tudo = norm(lines.joinToString(" ") { it.text })
        val banco = BANCOS.firstOrNull { (_, chaves) -> chaves.any { tudo.contains(it) } }?.first

        val valores = mutableListOf<ScreenValue>()
        for (linha in lines) {
            for (m in DINHEIRO.findAll(linha.text)) {
                val inteiro = m.groupValues[1].replace(".", "")
                val valor = "$inteiro.${m.groupValues[2]}".toDoubleOrNull() ?: continue
                val rotulo = rotuloDe(linha, m.range.first, lines)
                val tipo = classificar(rotulo)
                if (valores.none { it.amount == valor && it.label == rotulo }) {
                    valores += ScreenValue(rotulo, valor, tipo)
                }
            }
        }
        return ScreenReading(banco, valores, lines.map { it.text })
    }

    /** Rótulo: texto antes do valor na mesma linha; à esquerda; logo acima; ou logo abaixo. */
    private fun rotuloDe(linha: OcrLine, inicioValor: Int, todas: List<OcrLine>): String {
        val antes = linha.text.substring(0, inicioValor).trim().trimEnd(':', '-', '·')
        if (antes.length >= 2) return antes

        val naMesmaLinha = todas.filter {
            it !== linha && abs(it.centerY - linha.centerY) < linha.height * 0.9 && it.right <= linha.left + 20 &&
                !DINHEIRO.containsMatchIn(it.text)
        }.maxByOrNull { it.right }
        if (naMesmaLinha != null) return naMesmaLinha.text

        val acima = todas.filter {
            it !== linha && it.bottom <= linha.top + linha.height * 0.35 &&
                linha.top - it.bottom < linha.height * 4.2 &&
                (it.left <= linha.right + 40 && it.right >= linha.left - 40 || abs(it.left - linha.left) < 160) &&
                !DINHEIRO.containsMatchIn(it.text)
        }.maxByOrNull { it.bottom }
        if (acima != null) return acima.text

        val abaixo = todas.filter {
            it !== linha && it.top >= linha.bottom - linha.height * 0.3 &&
                it.top - linha.bottom < linha.height * 2.2 &&
                (it.left <= linha.right + 40 && it.right >= linha.left - 40 || abs(it.left - linha.left) < 120) &&
                !DINHEIRO.containsMatchIn(it.text)
        }.minByOrNull { it.top }
        return abaixo?.text.orEmpty()
    }

    private fun classificar(rotulo: String): ValueKind {
        val n = norm(rotulo)
        if (PALAVRAS_OUTRO.any { n.contains(it) }) return ValueKind.OUTRO
        if (PALAVRAS_INVEST.any { n.contains(it) }) return ValueKind.INVEST
        if (PALAVRAS_CONTA.any { n.contains(it) }) return ValueKind.CONTA
        return ValueKind.OUTRO
    }
}
