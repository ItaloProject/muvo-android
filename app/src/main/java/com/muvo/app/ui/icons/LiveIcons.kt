package com.muvo.app.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Partes do medidor do Live (`components/icons/gauge.tsx` no site) separadas para o ponteiro poder se mover sozinho.
 * O arco é o mesmo do Lucide Gauge; o ponteiro é o traço `m12 14 4-4`.
 */
object LiveIcons {
    private fun icone(nome: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = nome,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()

    private fun ImageVector.Builder.traco(d: String) {
        addPath(
            pathData = addPathNodes(d),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }

    val MedidorArco: ImageVector by lazy {
        icone("MedidorArco") { traco("M3.34 19a10 10 0 1 1 17.32 0") }
    }

    val MedidorPonteiro: ImageVector by lazy {
        icone("MedidorPonteiro") { traco("M12 14L16 10") }
    }
}
