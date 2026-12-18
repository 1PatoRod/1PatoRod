package ar.patorod.casacontrol.ui.panel

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import ar.patorod.casacontrol.R

/** Paleta: grises de vidrio sobre fondo oscuro, con celeste como único color de acento. */
object PanelColors {
    val Background = Color(0xFF040B04)
    val Celeste = Color(0xFF5CC8F7)
    val CelesteDim = Color(0x335CC8F7)
    val Text = Color(0xFFF2F4F7)
    val TextDim = Color(0xFFA3ACB9)
    val TextFaint = Color(0xFF6B7380)
    val ClockPanel = Color(0xFF141416)
    val ClockDigit = Color(0xFFE9E9EA)
    val Danger = Color(0xFFFF7A7A)

    /** Vidrio: blanco muy transparente encima del fondo difuminado. */
    val GlassTint = Color(0x1FFFFFFF)
    val GlassTintStrong = Color(0x33FFFFFF)
    val GlassEdgeLight = Color(0x66FFFFFF)
    val GlassEdgeDark = Color(0x14FFFFFF)
}

/** Inter (licencia SIL OFL, ver licenses/Inter-OFL.txt). */
object PanelFonts {
    val Inter = FontFamily(
        Font(R.font.inter_regular, FontWeight.Normal),
        Font(R.font.inter_medium, FontWeight.Medium),
        Font(R.font.inter_semibold, FontWeight.SemiBold),
    )
    val Display = FontFamily(Font(R.font.inter_display_bold, FontWeight.Bold))
}
