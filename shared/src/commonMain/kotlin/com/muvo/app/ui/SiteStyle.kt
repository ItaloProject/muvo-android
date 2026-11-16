package com.muvo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.vector.ImageVector
import com.muvo.app.ui.icons.Lucide
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muvo.app.ui.theme.DmSans
import com.muvo.app.ui.theme.FunnelDisplay

// Tokens do site (src/app/globals.css e classes Tailwind), tema escuro.
val SITE_CARD_BG = Color(0xFF141414)      // bg-card = hsl(0 0% 8%)
val SITE_CARD_BORDER = Color(0xFF262626)  // border = hsl(0 0% 15%)
val SITE_MUTED = Color(0xFF999999)        // text-muted-foreground = hsl(0 0% 60%)
val SITE_GREEN = Color(0xFF059669)        // text-emerald-600
val SITE_DESTRUCTIVE = Color(0xFFC32D22)  // text-destructive = hsl(4 70% 45%)

// Escala de texto do Tailwind: text-sm, text-xs, text-2xl, font-bold tabular-nums.
val SiteTitle: TextStyle
    @Composable get() = TextStyle(fontFamily = DmSans, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal)
val SiteBody: TextStyle
    @Composable get() = TextStyle(fontFamily = DmSans, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
val SiteBodyStrong: TextStyle
    @Composable get() = TextStyle(fontFamily = DmSans, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
val SiteValue: TextStyle
    @Composable get() = TextStyle(fontFamily = DmSans, fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")
val SiteSub: TextStyle
    @Composable get() = TextStyle(fontFamily = DmSans, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal)

// Planejamento do site: rótulos `text-[10px] font-bold uppercase tracking-[0.18em]`, números `font-display font-black`.
val SiteLabel: TextStyle
    @Composable get() = TextStyle(fontFamily = DmSans, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
val SiteGroupTitle: TextStyle
    @Composable get() = TextStyle(fontFamily = DmSans, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Black, letterSpacing = 1.98.sp)
val SiteTiny: TextStyle
    @Composable get() = TextStyle(fontFamily = DmSans, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal)
val SiteMicro: TextStyle
    @Composable get() = TextStyle(fontFamily = DmSans, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum")
// CardTitle do site: text-2xl font-semibold leading-none tracking-tight.
val SiteCardTitle: TextStyle
    @Composable get() = TextStyle(fontFamily = DmSans, fontSize = 24.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.6).sp)
val SiteStat: TextStyle
    @Composable get() = TextStyle(fontFamily = DmSans, fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")
val SiteNumberXl: TextStyle
    @Composable get() = TextStyle(fontFamily = FunnelDisplay, fontSize = 24.sp, lineHeight = 24.sp, fontWeight = FontWeight.Black, fontFeatureSettings = "tnum")
val SiteNumberLg: TextStyle
    @Composable get() = TextStyle(fontFamily = FunnelDisplay, fontSize = 20.sp, lineHeight = 20.sp, fontWeight = FontWeight.Black, fontFeatureSettings = "tnum")
val SiteNumberMd: TextStyle
    @Composable get() = TextStyle(fontFamily = FunnelDisplay, fontSize = 16.sp, lineHeight = 16.sp, fontWeight = FontWeight.Black, fontFeatureSettings = "tnum")

val SITE_BACKGROUND = Color(0xFF0D0D0D)   // bg-background
val SITE_GREEN_400 = Color(0xFF4ADE80)    // text-green-500 dark:text-green-400
val SITE_BLUE = Color(0xFF3B82F6)         // blue-500 (item fixo)
val SITE_ORANGE = Color(0xFFFB923C)       // orange-400 (item variável)
val SITE_TRACK = Color(0x99262626)        // bg-border/60: trilha das barras de progresso
val SITE_FOREGROUND = Color(0xFFF5F5F5)   // text-foreground (tema escuro)

// Título de página do site: `PageHeader`, em Funnel Display bold.
val SiteHeading: TextStyle
    @Composable get() = TextStyle(
    fontFamily = FunnelDisplay,
    fontSize = 24.sp,
    lineHeight = 32.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = (-0.6).sp,
)

/** Linha de menu clicável: cartão de borda fina, ícone à esquerda e chevron à direita. */
@Composable
fun SiteRow(label: String, icon: ImageVector, color: Color = SITE_FOREGROUND, onClick: () -> Unit) {
    SiteCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick), padding = 0.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            Text(label, style = SiteBody, color = color, modifier = Modifier.weight(1f))
            Icon(Lucide.ChevronRight, contentDescription = null, tint = SITE_MUTED, modifier = Modifier.size(14.dp))
        }
    }
}

/** Botão em pílula, como `rounded-full border px-3.5 text-[11px] font-bold` do site. */
@Composable
fun SitePillButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .border(1.dp, SITE_CARD_BORDER, CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = TextStyle(fontFamily = DmSans, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold),
            color = if (enabled) SITE_FOREGROUND else SITE_MUTED,
        )
    }
}

/** Seletor segmentado (Hoje / Nominal), como o `inline-flex rounded-full border p-0.5` do site. */
@Composable
fun SiteSegmented(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, enabled: List<Boolean> = labels.map { true }) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .border(1.dp, SITE_CARD_BORDER, CircleShape)
            .padding(2.dp),
    ) {
        labels.forEachIndexed { i, label ->
            val ativo = i == selected
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (ativo) SITE_FOREGROUND else Color.Transparent)
                    .clickable(enabled = enabled[i]) { onSelect(i) }
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = TextStyle(fontFamily = DmSans, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold),
                    color = when {
                        ativo -> Color(0xFF0D0D0D)
                        enabled[i] -> SITE_MUTED
                        else -> SITE_MUTED.copy(alpha = 0.4f)
                    },
                )
            }
        }
    }
}

/**
 * Abas com sublinhado, como `investimentos-sub-nav.tsx`: texto `font-medium`, borda inferior de 2px
 * em emerald-500 na aba ativa (texto emerald-400) e uma linha de 1px embaixo da barra.
 */
@Composable
fun SiteTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            labels.forEachIndexed { index, label ->
                val active = index == selected
                Column(
                    modifier = Modifier
                        .clickable { onSelect(index) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .drawBehind {
                            if (active) {
                                val h = 2.dp.toPx()
                                drawRect(Color(0xFF10B981), topLeft = Offset(0f, size.height - h), size = Size(size.width, h))
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(label, style = SiteBody, color = if (active) Color(0xFF34D399) else SITE_MUTED)
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SITE_CARD_BORDER))
    }
}

/**
 * Cartão igual ao `Card` do site (`src/components/ui/card.tsx`): fundo `bg-card`, borda de 1px,
 * canto de 10px e 24px de respiro interno.
 */
@Composable
fun SiteCard(modifier: Modifier = Modifier, padding: Dp = 24.dp, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = modifier
            .background(SITE_CARD_BG, shape)
            .border(1.dp, SITE_CARD_BORDER, shape)
            .padding(padding),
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
