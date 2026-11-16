package com.muvo.app.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Check cheio (o mesmo desenho do ícone Check do Material), embutido para não depender da biblioteca de ícones. */
private val IconeCheck: ImageVector = ImageVector.Builder(
    name = "Check",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    addPath(
        pathData = addPathNodes("M9,16.17L4.83,12l-1.42,1.41L9,19 21,7l-1.41,-1.41z"),
        fill = SolidColor(Color.Black),
    )
}.build()

/** Círculo de marcação: vazio quando falta fazer, com check quando está feito. Não depende de ícone extra. */
@Composable
fun CheckMark(checked: Boolean, size: Dp = 20.dp) {
    val color = if (checked) Color(0xFF34D399) else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .size(size)
            .border(2.dp, color, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(IconeCheck, contentDescription = null, tint = color, modifier = Modifier.size(size * 0.7f))
        }
    }
}
