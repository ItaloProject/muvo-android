package com.muvo.app.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Ícones do lucide-react usados no site (v0.468.0), gerados por script a partir de
 * node_modules/lucide-react. Traço de 2px, cantos arredondados, como no site.
 * Não editar à mão: rode o gerador de novo se o site mudar de ícones.
 */
object Lucide {
    private fun lucide(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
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

    val Activity: ImageVector by lazy {
        lucide("Activity") {
            traco("M22 12h-2.48a2 2 0 0 0-1.93 1.46l-2.35 8.36a.25.25 0 0 1-.48 0L9.24 2.18a.25.25 0 0 0-.48 0l-2.35 8.36A2 2 0 0 1 4.49 12H2")
        }
    }

    val AlertTriangle: ImageVector by lazy {
        lucide("AlertTriangle") {
            traco("m21.73 18-8-14a2 2 0 0 0-3.48 0l-8 14A2 2 0 0 0 4 21h16a2 2 0 0 0 1.73-3")
            traco("M12 9v4")
            traco("M12 17h.01")
        }
    }

    val ArrowDown: ImageVector by lazy {
        lucide("ArrowDown") {
            traco("M12 5v14")
            traco("m19 12-7 7-7-7")
        }
    }

    val Lightbulb: ImageVector by lazy {
        lucide("Lightbulb") {
            traco("M15 14c.2-1 .7-1.7 1.5-2.5 1-.9 1.5-2.2 1.5-3.5A6 6 0 0 0 6 8c0 1 .2 2.2 1.5 3.5.7.7 1.3 1.5 1.5 2.5")
            traco("M9 18h6")
            traco("M10 22h4")
        }
    }

    val ArrowDownCircle: ImageVector by lazy {
        lucide("ArrowDownCircle") {
            traco("M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0")
            traco("M12 8v8")
            traco("m8 12 4 4 4-4")
        }
    }

    val ArrowDownLeft: ImageVector by lazy {
        lucide("ArrowDownLeft") {
            traco("M17 7 7 17")
            traco("M17 17H7V7")
        }
    }

    val ArrowDownToLine: ImageVector by lazy {
        lucide("ArrowDownToLine") {
            traco("M12 17V3")
            traco("m6 11 6 6 6-6")
            traco("M19 21H5")
        }
    }

    val ArrowLeft: ImageVector by lazy {
        lucide("ArrowLeft") {
            traco("m12 19-7-7 7-7")
            traco("M19 12H5")
        }
    }

    val ArrowRight: ImageVector by lazy {
        lucide("ArrowRight") {
            traco("M5 12h14")
            traco("m12 5 7 7-7 7")
        }
    }

    val ArrowUp: ImageVector by lazy {
        lucide("ArrowUp") {
            traco("m5 12 7-7 7 7")
            traco("M12 19V5")
        }
    }

    val ArrowUpCircle: ImageVector by lazy {
        lucide("ArrowUpCircle") {
            traco("M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0")
            traco("m16 12-4-4-4 4")
            traco("M12 16V8")
        }
    }

    val ArrowUpRight: ImageVector by lazy {
        lucide("ArrowUpRight") {
            traco("M7 7h10v10")
            traco("M7 17 17 7")
        }
    }

    val Bell: ImageVector by lazy {
        lucide("Bell") {
            traco("M10.268 21a2 2 0 0 0 3.464 0")
            traco("M3.262 15.326A1 1 0 0 0 4 17h16a1 1 0 0 0 .74-1.673C19.41 13.956 18 12.499 18 8A6 6 0 0 0 6 8c0 4.499-1.411 5.956-2.738 7.326")
        }
    }

    val BellOff: ImageVector by lazy {
        lucide("BellOff") {
            traco("M10.268 21a2 2 0 0 0 3.464 0")
            traco("M17 17H4a1 1 0 0 1-.74-1.673C4.59 13.956 6 12.499 6 8a6 6 0 0 1 .258-1.742")
            traco("m2 2 20 20")
            traco("M8.668 3.01A6 6 0 0 1 18 8c0 2.687.77 4.653 1.707 6.05")
        }
    }

    val BellRing: ImageVector by lazy {
        lucide("BellRing") {
            traco("M10.268 21a2 2 0 0 0 3.464 0")
            traco("M22 8c0-2.3-.8-4.3-2-6")
            traco("M3.262 15.326A1 1 0 0 0 4 17h16a1 1 0 0 0 .74-1.673C19.41 13.956 18 12.499 18 8A6 6 0 0 0 6 8c0 4.499-1.411 5.956-2.738 7.326")
            traco("M4 2C2.8 3.7 2 5.7 2 8")
        }
    }

    val BookOpen: ImageVector by lazy {
        lucide("BookOpen") {
            traco("M12 7v14")
            traco("M3 18a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1h5a4 4 0 0 1 4 4 4 4 0 0 1 4-4h5a1 1 0 0 1 1 1v13a1 1 0 0 1-1 1h-6a3 3 0 0 0-3 3 3 3 0 0 0-3-3z")
        }
    }

    val Bot: ImageVector by lazy {
        lucide("Bot") {
            traco("M12 8V4H8")
            traco("M6 8H18A2 2 0 0 1 20 10V18A2 2 0 0 1 18 20H6A2 2 0 0 1 4 18V10A2 2 0 0 1 6 8Z")
            traco("M2 14h2")
            traco("M20 14h2")
            traco("M15 13v2")
            traco("M9 13v2")
        }
    }

    val Boxes: ImageVector by lazy {
        lucide("Boxes") {
            traco("M2.97 12.92A2 2 0 0 0 2 14.63v3.24a2 2 0 0 0 .97 1.71l3 1.8a2 2 0 0 0 2.06 0L12 19v-5.5l-5-3-4.03 2.42Z")
            traco("m7 16.5-4.74-2.85")
            traco("m7 16.5 5-3")
            traco("M7 16.5v5.17")
            traco("M12 13.5V19l3.97 2.38a2 2 0 0 0 2.06 0l3-1.8a2 2 0 0 0 .97-1.71v-3.24a2 2 0 0 0-.97-1.71L17 10.5l-5 3Z")
            traco("m17 16.5-5-3")
            traco("m17 16.5 4.74-2.85")
            traco("M17 16.5v5.17")
            traco("M7.97 4.42A2 2 0 0 0 7 6.13v4.37l5 3 5-3V6.13a2 2 0 0 0-.97-1.71l-3-1.8a2 2 0 0 0-2.06 0l-3 1.8Z")
            traco("M12 8 7.26 5.15")
            traco("m12 8 4.74-2.85")
            traco("M12 13.5V8")
        }
    }

    val Brain: ImageVector by lazy {
        lucide("Brain") {
            traco("M12 5a3 3 0 1 0-5.997.125 4 4 0 0 0-2.526 5.77 4 4 0 0 0 .556 6.588A4 4 0 1 0 12 18Z")
            traco("M12 5a3 3 0 1 1 5.997.125 4 4 0 0 1 2.526 5.77 4 4 0 0 1-.556 6.588A4 4 0 1 1 12 18Z")
            traco("M15 13a4.5 4.5 0 0 1-3-4 4.5 4.5 0 0 1-3 4")
            traco("M17.599 6.5a3 3 0 0 0 .399-1.375")
            traco("M6.003 5.125A3 3 0 0 0 6.401 6.5")
            traco("M3.477 10.896a4 4 0 0 1 .585-.396")
            traco("M19.938 10.5a4 4 0 0 1 .585.396")
            traco("M6 18a4 4 0 0 1-1.967-.516")
            traco("M19.967 17.484A4 4 0 0 1 18 18")
        }
    }

    val Building2: ImageVector by lazy {
        lucide("Building2") {
            traco("M6 22V4a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2v18Z")
            traco("M6 12H4a2 2 0 0 0-2 2v6a2 2 0 0 0 2 2h2")
            traco("M18 9h2a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2h-2")
            traco("M10 6h4")
            traco("M10 10h4")
            traco("M10 14h4")
            traco("M10 18h4")
        }
    }

    val Calculator: ImageVector by lazy {
        lucide("Calculator") {
            traco("M6 2H18A2 2 0 0 1 20 4V20A2 2 0 0 1 18 22H6A2 2 0 0 1 4 20V4A2 2 0 0 1 6 2Z")
            traco("M8 6L16 6")
            traco("M16 14L16 18")
            traco("M16 10h.01")
            traco("M12 10h.01")
            traco("M8 10h.01")
            traco("M12 14h.01")
            traco("M8 14h.01")
            traco("M12 18h.01")
            traco("M8 18h.01")
        }
    }

    val CalendarCheck: ImageVector by lazy {
        lucide("CalendarCheck") {
            traco("M8 2v4")
            traco("M16 2v4")
            traco("M5 4H19A2 2 0 0 1 21 6V20A2 2 0 0 1 19 22H5A2 2 0 0 1 3 20V6A2 2 0 0 1 5 4Z")
            traco("M3 10h18")
            traco("m9 16 2 2 4-4")
        }
    }

    val CalendarRange: ImageVector by lazy {
        lucide("CalendarRange") {
            traco("M5 4H19A2 2 0 0 1 21 6V20A2 2 0 0 1 19 22H5A2 2 0 0 1 3 20V6A2 2 0 0 1 5 4Z")
            traco("M16 2v4")
            traco("M3 10h18")
            traco("M8 2v4")
            traco("M17 14h-6")
            traco("M13 18H7")
            traco("M7 14h.01")
            traco("M17 18h.01")
        }
    }

    val Camera: ImageVector by lazy {
        lucide("Camera") {
            traco("M14.5 4h-5L7 7H4a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V9a2 2 0 0 0-2-2h-3l-2.5-3z")
            traco("M9 13a3 3 0 1 0 6 0a3 3 0 1 0 -6 0")
        }
    }

    val Check: ImageVector by lazy {
        lucide("Check") {
            traco("M20 6 9 17l-5-5")
        }
    }

    /** lucide "mic": microfone do modo voz do ROBO. */
    val Mic: ImageVector by lazy {
        lucide("Mic") {
            traco("M12 2a3 3 0 0 0-3 3v7a3 3 0 0 0 6 0V5a3 3 0 0 0-3-3Z")
            traco("M19 10v2a7 7 0 0 1-14 0v-2")
            traco("M12 19v3")
        }
    }

    val CheckCircle2: ImageVector by lazy {
        lucide("CheckCircle2") {
            traco("M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0")
            traco("m9 12 2 2 4-4")
        }
    }

    val ChevronDown: ImageVector by lazy {
        lucide("ChevronDown") {
            traco("m6 9 6 6 6-6")
        }
    }

    val ChevronLeft: ImageVector by lazy {
        lucide("ChevronLeft") {
            traco("m15 18-6-6 6-6")
        }
    }

    val ChevronRight: ImageVector by lazy {
        lucide("ChevronRight") {
            traco("m9 18 6-6-6-6")
        }
    }

    val ChevronUp: ImageVector by lazy {
        lucide("ChevronUp") {
            traco("m18 15-6-6-6 6")
        }
    }

    val Circle: ImageVector by lazy {
        lucide("Circle") {
            traco("M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0")
        }
    }

    val CircleCheck: ImageVector by lazy {
        lucide("CircleCheck") {
            traco("M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0")
            traco("m9 12 2 2 4-4")
        }
    }

    val Clock: ImageVector by lazy {
        lucide("Clock") {
            traco("M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0")
            traco("M12 6L12 12L16 14")
        }
    }

    val Copy: ImageVector by lazy {
        lucide("Copy") {
            traco("M10 8H20A2 2 0 0 1 22 10V20A2 2 0 0 1 20 22H10A2 2 0 0 1 8 20V10A2 2 0 0 1 10 8Z")
            traco("M4 16c-1.1 0-2-.9-2-2V4c0-1.1.9-2 2-2h10c1.1 0 2 .9 2 2")
        }
    }

    val Delete: ImageVector by lazy {
        lucide("Delete") {
            traco("M10 5a2 2 0 0 0-1.344.519l-6.328 5.74a1 1 0 0 0 0 1.481l6.328 5.741A2 2 0 0 0 10 19h10a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2z")
            traco("m12 9 6 6")
            traco("m18 9-6 6")
        }
    }

    val DollarSign: ImageVector by lazy {
        lucide("DollarSign") {
            traco("M12 2L12 22")
            traco("M17 5H9.5a3.5 3.5 0 0 0 0 7h5a3.5 3.5 0 0 1 0 7H6")
        }
    }

    val Download: ImageVector by lazy {
        lucide("Download") {
            traco("M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4")
            traco("M7 10L12 15L17 10")
            traco("M12 15L12 3")
        }
    }

    val ExternalLink: ImageVector by lazy {
        lucide("ExternalLink") {
            traco("M15 3h6v6")
            traco("M10 14 21 3")
            traco("M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6")
        }
    }

    val Eye: ImageVector by lazy {
        lucide("Eye") {
            traco("M2.062 12.348a1 1 0 0 1 0-.696 10.75 10.75 0 0 1 19.876 0 1 1 0 0 1 0 .696 10.75 10.75 0 0 1-19.876 0")
            traco("M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0")
        }
    }

    val EyeOff: ImageVector by lazy {
        lucide("EyeOff") {
            traco("M10.733 5.076a10.744 10.744 0 0 1 11.205 6.575 1 1 0 0 1 0 .696 10.747 10.747 0 0 1-1.444 2.49")
            traco("M14.084 14.158a3 3 0 0 1-4.242-4.242")
            traco("M17.479 17.499a10.75 10.75 0 0 1-15.417-5.151 1 1 0 0 1 0-.696 10.75 10.75 0 0 1 4.446-5.143")
            traco("m2 2 20 20")
        }
    }

    val FileText: ImageVector by lazy {
        lucide("FileText") {
            traco("M15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7Z")
            traco("M14 2v4a2 2 0 0 0 2 2h4")
            traco("M10 9H8")
            traco("M16 13H8")
            traco("M16 17H8")
        }
    }

    val Globe: ImageVector by lazy {
        lucide("Globe") {
            traco("M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0")
            traco("M12 2a14.5 14.5 0 0 0 0 20 14.5 14.5 0 0 0 0-20")
            traco("M2 12h20")
        }
    }

    val ImageIcon: ImageVector by lazy {
        lucide("ImageIcon") {
            traco("M5 3H19A2 2 0 0 1 21 5V19A2 2 0 0 1 19 21H5A2 2 0 0 1 3 19V5A2 2 0 0 1 5 3Z")
            traco("M7 9a2 2 0 1 0 4 0a2 2 0 1 0 -4 0")
            traco("m21 15-3.086-3.086a2 2 0 0 0-2.828 0L6 21")
        }
    }

    val Info: ImageVector by lazy {
        lucide("Info") {
            traco("M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0")
            traco("M12 16v-4")
            traco("M12 8h.01")
        }
    }

    val Landmark: ImageVector by lazy {
        lucide("Landmark") {
            traco("M3 22L21 22")
            traco("M6 18L6 11")
            traco("M10 18L10 11")
            traco("M14 18L14 11")
            traco("M18 18L18 11")
            traco("M12 2L20 7L4 7Z")
        }
    }

    val Layers: ImageVector by lazy {
        lucide("Layers") {
            traco("M12.83 2.18a2 2 0 0 0-1.66 0L2.6 6.08a1 1 0 0 0 0 1.83l8.58 3.91a2 2 0 0 0 1.66 0l8.58-3.9a1 1 0 0 0 0-1.83z")
            traco("M2 12a1 1 0 0 0 .58.91l8.6 3.91a2 2 0 0 0 1.65 0l8.58-3.9A1 1 0 0 0 22 12")
            traco("M2 17a1 1 0 0 0 .58.91l8.6 3.91a2 2 0 0 0 1.65 0l8.58-3.9A1 1 0 0 0 22 17")
        }
    }

    val LayoutGrid: ImageVector by lazy {
        lucide("LayoutGrid") {
            traco("M4 3H9A1 1 0 0 1 10 4V9A1 1 0 0 1 9 10H4A1 1 0 0 1 3 9V4A1 1 0 0 1 4 3Z")
            traco("M15 3H20A1 1 0 0 1 21 4V9A1 1 0 0 1 20 10H15A1 1 0 0 1 14 9V4A1 1 0 0 1 15 3Z")
            traco("M15 14H20A1 1 0 0 1 21 15V20A1 1 0 0 1 20 21H15A1 1 0 0 1 14 20V15A1 1 0 0 1 15 14Z")
            traco("M4 14H9A1 1 0 0 1 10 15V20A1 1 0 0 1 9 21H4A1 1 0 0 1 3 20V15A1 1 0 0 1 4 14Z")
        }
    }

    val LineChart: ImageVector by lazy {
        lucide("LineChart") {
            traco("M3 3v16a2 2 0 0 0 2 2h16")
            traco("m19 9-5 5-4-4-3 3")
        }
    }

    val Loader2: ImageVector by lazy {
        lucide("Loader2") {
            traco("M21 12a9 9 0 1 1-6.219-8.56")
        }
    }

    val LogIn: ImageVector by lazy {
        lucide("LogIn") {
            traco("M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4")
            traco("M10 17L15 12L10 7")
            traco("M15 12L3 12")
        }
    }

    val LogOut: ImageVector by lazy {
        lucide("LogOut") {
            traco("M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4")
            traco("M16 17L21 12L16 7")
            traco("M21 12L9 12")
        }
    }

    val Menu: ImageVector by lazy {
        lucide("Menu") {
            traco("M4 12L20 12")
            traco("M4 6L20 6")
            traco("M4 18L20 18")
        }
    }

    val MessageCircle: ImageVector by lazy {
        lucide("MessageCircle") {
            traco("M7.9 20A9 9 0 1 0 4 16.1L2 22Z")
        }
    }

    val MessageCircleQuestion: ImageVector by lazy {
        lucide("MessageCircleQuestion") {
            traco("M7.9 20A9 9 0 1 0 4 16.1L2 22Z")
            traco("M9.09 9a3 3 0 0 1 5.83 1c0 2-3 3-3 3")
            traco("M12 17h.01")
        }
    }

    val Minus: ImageVector by lazy {
        lucide("Minus") {
            traco("M5 12h14")
        }
    }

    val Moon: ImageVector by lazy {
        lucide("Moon") {
            traco("M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z")
        }
    }

    val Pencil: ImageVector by lazy {
        lucide("Pencil") {
            traco("M21.174 6.812a1 1 0 0 0-3.986-3.987L3.842 16.174a2 2 0 0 0-.5.83l-1.321 4.352a.5.5 0 0 0 .623.622l4.353-1.32a2 2 0 0 0 .83-.497z")
            traco("m15 5 4 4")
        }
    }

    val PiggyBank: ImageVector by lazy {
        lucide("PiggyBank") {
            traco("M19 5c-1.5 0-2.8 1.4-3 2-3.5-1.5-11-.3-11 5 0 1.8 0 3 2 4.5V20h4v-2h3v2h4v-4c1-.5 1.7-1 2-2h2v-4h-2c0-1-.5-1.5-1-2V5z")
            traco("M2 9v1c0 1.1.9 2 2 2h1")
            traco("M16 11h.01")
        }
    }

    val PlayCircle: ImageVector by lazy {
        lucide("PlayCircle") {
            traco("M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0")
            traco("M10 8L16 12L10 16L10 8Z")
        }
    }

    val Plus: ImageVector by lazy {
        lucide("Plus") {
            traco("M5 12h14")
            traco("M12 5v14")
        }
    }

    val Printer: ImageVector by lazy {
        lucide("Printer") {
            traco("M6 18H4a2 2 0 0 1-2-2v-5a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2h-2")
            traco("M6 9V3a1 1 0 0 1 1-1h10a1 1 0 0 1 1 1v6")
            traco("M7 14H17A1 1 0 0 1 18 15V21A1 1 0 0 1 17 22H7A1 1 0 0 1 6 21V15A1 1 0 0 1 7 14Z")
        }
    }

    val Receipt: ImageVector by lazy {
        lucide("Receipt") {
            traco("M4 2v20l2-1 2 1 2-1 2 1 2-1 2 1 2-1 2 1V2l-2 1-2-1-2 1-2-1-2 1-2-1-2 1Z")
            traco("M16 8h-6a2 2 0 1 0 0 4h4a2 2 0 1 1 0 4H8")
            traco("M12 17.5v-11")
        }
    }

    val RefreshCw: ImageVector by lazy {
        lucide("RefreshCw") {
            traco("M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8")
            traco("M21 3v5h-5")
            traco("M21 12a9 9 0 0 1-9 9 9.75 9.75 0 0 1-6.74-2.74L3 16")
            traco("M8 16H3v5")
        }
    }

    val Search: ImageVector by lazy {
        lucide("Search") {
            traco("M3 11a8 8 0 1 0 16 0a8 8 0 1 0 -16 0")
            traco("m21 21-4.3-4.3")
        }
    }

    val Send: ImageVector by lazy {
        lucide("Send") {
            traco("M14.536 21.686a.5.5 0 0 0 .937-.024l6.5-19a.496.496 0 0 0-.635-.635l-19 6.5a.5.5 0 0 0-.024.937l7.93 3.18a2 2 0 0 1 1.112 1.11z")
            traco("m21.854 2.147-10.94 10.939")
        }
    }

    val Share2: ImageVector by lazy {
        lucide("Share2") {
            traco("M15 5a3 3 0 1 0 6 0a3 3 0 1 0 -6 0")
            traco("M3 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0")
            traco("M15 19a3 3 0 1 0 6 0a3 3 0 1 0 -6 0")
            traco("M8.59 13.51L15.42 17.49")
            traco("M15.41 6.51L8.59 10.49")
        }
    }

    val Shield: ImageVector by lazy {
        lucide("Shield") {
            traco("M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z")
        }
    }

    val Smartphone: ImageVector by lazy {
        lucide("Smartphone") {
            traco("M7 2H17A2 2 0 0 1 19 4V20A2 2 0 0 1 17 22H7A2 2 0 0 1 5 20V4A2 2 0 0 1 7 2Z")
            traco("M12 18h.01")
        }
    }

    val Sparkles: ImageVector by lazy {
        lucide("Sparkles") {
            traco("M9.937 15.5A2 2 0 0 0 8.5 14.063l-6.135-1.582a.5.5 0 0 1 0-.962L8.5 9.936A2 2 0 0 0 9.937 8.5l1.582-6.135a.5.5 0 0 1 .963 0L14.063 8.5A2 2 0 0 0 15.5 9.937l6.135 1.581a.5.5 0 0 1 0 .964L15.5 14.063a2 2 0 0 0-1.437 1.437l-1.582 6.135a.5.5 0 0 1-.963 0z")
            traco("M20 3v4")
            traco("M22 5h-4")
            traco("M4 17v2")
            traco("M5 18H3")
        }
    }

    val Sun: ImageVector by lazy {
        lucide("Sun") {
            traco("M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0")
            traco("M12 2v2")
            traco("M12 20v2")
            traco("m4.93 4.93 1.41 1.41")
            traco("m17.66 17.66 1.41 1.41")
            traco("M2 12h2")
            traco("M20 12h2")
            traco("m6.34 17.66-1.41 1.41")
            traco("m19.07 4.93-1.41 1.41")
        }
    }

    val Target: ImageVector by lazy {
        lucide("Target") {
            traco("M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0")
            traco("M6 12a6 6 0 1 0 12 0a6 6 0 1 0 -12 0")
            traco("M10 12a2 2 0 1 0 4 0a2 2 0 1 0 -4 0")
        }
    }

    val ThumbsDown: ImageVector by lazy {
        lucide("ThumbsDown") {
            traco("M17 14V2")
            traco("M9 18.12 10 14H4.17a2 2 0 0 1-1.92-2.56l2.33-8A2 2 0 0 1 6.5 2H20a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-2.76a2 2 0 0 0-1.79 1.11L12 22a3.13 3.13 0 0 1-3-3.88Z")
        }
    }

    val ThumbsUp: ImageVector by lazy {
        lucide("ThumbsUp") {
            traco("M7 10v12")
            traco("M15 5.88 14 10h5.83a2 2 0 0 1 1.92 2.56l-2.33 8A2 2 0 0 1 17.5 22H4a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2h2.76a2 2 0 0 0 1.79-1.11L12 2a3.13 3.13 0 0 1 3 3.88Z")
        }
    }

    val Trash2: ImageVector by lazy {
        lucide("Trash2") {
            traco("M3 6h18")
            traco("M19 6v14c0 1-1 2-2 2H7c-1 0-2-1-2-2V6")
            traco("M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2")
            traco("M10 11L10 17")
            traco("M14 11L14 17")
        }
    }

    val TrendingUp: ImageVector by lazy {
        lucide("TrendingUp") {
            traco("M22 7L13.5 15.5L8.5 10.5L2 17")
            traco("M16 7L22 7L22 13")
        }
    }

    val Tv: ImageVector by lazy {
        lucide("Tv") {
            traco("M4 7H20A2 2 0 0 1 22 9V20A2 2 0 0 1 20 22H4A2 2 0 0 1 2 20V9A2 2 0 0 1 4 7Z")
            traco("M17 2L12 7L7 2")
        }
    }

    val Undo2: ImageVector by lazy {
        lucide("Undo2") {
            traco("M9 14 4 9l5-5")
            traco("M4 9h10.5a5.5 5.5 0 0 1 5.5 5.5a5.5 5.5 0 0 1-5.5 5.5H11")
        }
    }

    val Users: ImageVector by lazy {
        lucide("Users") {
            traco("M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2")
            traco("M5 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0")
            traco("M22 21v-2a4 4 0 0 0-3-3.87")
            traco("M16 3.13a4 4 0 0 1 0 7.75")
        }
    }

    val Wallet: ImageVector by lazy {
        lucide("Wallet") {
            traco("M19 7V4a1 1 0 0 0-1-1H5a2 2 0 0 0 0 4h15a1 1 0 0 1 1 1v4h-3a2 2 0 0 0 0 4h3a1 1 0 0 0 1-1v-2a1 1 0 0 0-1-1")
            traco("M3 5v14a2 2 0 0 0 2 2h15a1 1 0 0 0 1-1v-4")
        }
    }

    val X: ImageVector by lazy {
        lucide("X") {
            traco("M18 6 6 18")
            traco("m6 6 12 12")
        }
    }

    val Zap: ImageVector by lazy {
        lucide("Zap") {
            traco("M4 14a1 1 0 0 1-.78-1.63l9.9-10.2a.5.5 0 0 1 .86.46l-1.92 6.02A1 1 0 0 0 13 10h7a1 1 0 0 1 .78 1.63l-9.9 10.2a.5.5 0 0 1-.86-.46l1.92-6.02A1 1 0 0 0 11 14z")
        }
    }

    val Home: ImageVector by lazy {
        lucide("Home") {
            traco("M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8")
            traco("M3 10a2 2 0 0 1 .709-1.528l7-5.999a2 2 0 0 1 2.582 0l7 5.999A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z")
        }
    }

    val CalendarDays: ImageVector by lazy {
        lucide("CalendarDays") {
            traco("M8 2v4")
            traco("M16 2v4")
            traco("M5 4H19A2 2 0 0 1 21 6V20A2 2 0 0 1 19 22H5A2 2 0 0 1 3 20V6A2 2 0 0 1 5 4Z")
            traco("M3 10h18")
            traco("M8 14h.01")
            traco("M12 14h.01")
            traco("M16 14h.01")
            traco("M8 18h.01")
            traco("M12 18h.01")
            traco("M16 18h.01")
        }
    }

    val SlidersHorizontal: ImageVector by lazy {
        lucide("SlidersHorizontal") {
            traco("M21 4L14 4")
            traco("M10 4L3 4")
            traco("M21 12L12 12")
            traco("M8 12L3 12")
            traco("M21 20L16 20")
            traco("M12 20L3 20")
            traco("M14 2L14 6")
            traco("M8 10L8 14")
            traco("M16 18L16 22")
        }
    }

    val Gauge: ImageVector by lazy {
        lucide("Gauge") {
            traco("m12 14 4-4")
            traco("M3.34 19a10 10 0 1 1 17.32 0")
        }
    }

    val Scale: ImageVector by lazy {
        lucide("Scale") {
            traco("m16 16 3-8 3 8c-.87.65-1.92 1-3 1s-2.13-.35-3-1Z")
            traco("m2 16 3-8 3 8c-.87.65-1.92 1-3 1s-2.13-.35-3-1Z")
            traco("M7 21h10")
            traco("M12 3v18")
            traco("M3 7h2c2 0 5-1 7-2 2 1 5 2 7 2h2")
        }
    }

    val RotateCcw: ImageVector by lazy {
        lucide("RotateCcw") {
            traco("M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8")
            traco("M3 3v5h5")
        }
    }
}
