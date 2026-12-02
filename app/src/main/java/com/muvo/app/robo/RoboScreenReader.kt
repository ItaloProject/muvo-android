package com.muvo.app.robo

import android.graphics.Bitmap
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
    val isBlank: Boolean get() = lines.isEmpty()
}

/**
 * Lê a tela com OCR no aparelho (ML Kit, modelo embutido). Nenhum print sai do celular:
 * só números e rótulos lidos aqui são usados, e só depois de o usuário confirmar.
 */
object RoboScreenReader {

    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    private class OcrLine(val text: String, val left: Int, val top: Int, val right: Int, val bottom: Int) {
        val height get() = (bottom - top).coerceAtLeast(1)
        val centerY get() = (top + bottom) / 2
    }

    // "R$ 1.234,56", e "RS"/"R5" que o OCR troca pelo cifrão. Valor de percentual (5,56%) fica de fora.
    private val DINHEIRO = Regex("""R[${'$'}S5]\s?(\d{1,3}(?:\.\d{3})+|\d+),(\d{2})(?!\d|\s?%)""")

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

    private val PALAVRAS_OUTRO = listOf("fatura", "cartao", "limite", "parcel", "vencimento", "emprestimo", "divida", "boleto", "pix", "cashback")
    private val PALAVRAS_INVEST = listOf(
        "invest", "guardad", "caixinha", "cofrinho", "rendend", "rendimento", "aplica", "turbo",
        "poupanc", "cdb", "lci", "lca", "tesouro", "patrimonio", "reserva", "renda fixa", "acoes", "fii",
    )
    private val PALAVRAS_CONTA = listOf("saldo", "conta", "disponivel", "dinheiro")

    fun norm(texto: String): String =
        Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

    /** Roda o OCR (chamar fora da thread principal). */
    fun read(bitmap: Bitmap): ScreenReading {
        val result = Tasks.await(recognizer.process(InputImage.fromBitmap(bitmap, 0)))
        val lines = result.textBlocks.flatMap { it.lines }.mapNotNull { l ->
            val box = l.boundingBox ?: return@mapNotNull null
            OcrLine(l.text.trim(), box.left, box.top, box.right, box.bottom)
        }.filter { it.text.isNotBlank() }
        return interpret(lines)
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

    /** Rótulo: texto antes do valor na mesma linha; senão a linha à esquerda; senão a linha logo acima. */
    private fun rotuloDe(linha: OcrLine, inicioValor: Int, todas: List<OcrLine>): String {
        val antes = linha.text.substring(0, inicioValor).trim().trimEnd(':', '-', '·')
        if (antes.length >= 3) return antes

        val naMesmaLinha = todas.filter {
            it !== linha && abs(it.centerY - linha.centerY) < linha.height * 0.8 && it.right <= linha.left + 12 &&
                !DINHEIRO.containsMatchIn(it.text)
        }.maxByOrNull { it.right }
        if (naMesmaLinha != null) return naMesmaLinha.text

        val acima = todas.filter {
            it !== linha && it.bottom <= linha.top + linha.height * 0.3 &&
                linha.top - it.bottom < linha.height * 2.6 &&
                (it.left <= linha.right && it.right >= linha.left || abs(it.left - linha.left) < 80) &&
                !DINHEIRO.containsMatchIn(it.text)
        }.maxByOrNull { it.bottom }
        return acima?.text.orEmpty()
    }

    private fun classificar(rotulo: String): ValueKind {
        val n = norm(rotulo)
        if (PALAVRAS_OUTRO.any { n.contains(it) }) return ValueKind.OUTRO
        if (PALAVRAS_INVEST.any { n.contains(it) }) return ValueKind.INVEST
        if (PALAVRAS_CONTA.any { n.contains(it) }) return ValueKind.CONTA
        return ValueKind.OUTRO
    }
}
