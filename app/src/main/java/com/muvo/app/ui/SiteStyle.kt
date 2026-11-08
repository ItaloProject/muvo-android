package com.muvo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muvo.app.ui.theme.DmSans

// Tokens do site (src/app/globals.css e classes Tailwind), tema escuro.
val SITE_CARD_BG = Color(0xFF141414)      // bg-card = hsl(0 0% 8%)
val SITE_CARD_BORDER = Color(0xFF262626)  // border = hsl(0 0% 15%)
val SITE_MUTED = Color(0xFF999999)        // text-muted-foreground = hsl(0 0% 60%)
val SITE_GREEN = Color(0xFF059669)        // text-emerald-600
val SITE_DESTRUCTIVE = Color(0xFFC32D22)  // text-destructive = hsl(4 70% 45%)

// Escala de texto do Tailwind: text-sm, text-xs, text-2xl, font-bold tabular-nums.
val SiteTitle = TextStyle(fontFamily = DmSans, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal)
val SiteBody = TextStyle(fontFamily = DmSans, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
val SiteBodyStrong = TextStyle(fontFamily = DmSans, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
val SiteValue = TextStyle(fontFamily = DmSans, fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")
val SiteSub = TextStyle(fontFamily = DmSans, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal)

/**
 * Cartão igual ao `Card` do site (`src/components/ui/card.tsx`): fundo `bg-card`, borda de 1px,
 * canto de 10px e 24px de respiro interno.
 */
@Composable
fun SiteCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(SITE_CARD_BG)
            .border(1.dp, SITE_CARD_BORDER, shape)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        content = content,
    )
}

/** Fundo do site no tema escuro: dois gradientes radiais por cima de `#0D0D0D` (`.dark body`). */
fun Modifier.siteBackground(): Modifier = this.drawBehind {
    val w = size.width
    val h = size.height
    drawRect(
        Brush.radialGradient(
            colorStops = arrayOf(0f to Color(0xFF242424).copy(alpha = 0.35f), 0.6f to Color.Transparent, 1f to Color.Transparent),
            center = Offset(w * 0.15f, h * 0.85f),
            radius = w * 0.8f,
        ),
    )
    drawRect(
        Brush.radialGradient(
            colorStops = arrayOf(0f to Color(0xFF1F1F1F).copy(alpha = 0.25f), 0.55f to Color.Transparent, 1f to Color.Transparent),
            center = Offset(w * 0.85f, h * 0.15f),
            radius = w * 0.6f,
        ),
    )
}
