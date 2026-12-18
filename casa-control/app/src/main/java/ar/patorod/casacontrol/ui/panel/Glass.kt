package ar.patorod.casacontrol.ui.panel

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import ar.patorod.casacontrol.R
import kotlin.math.max
import kotlin.math.roundToInt

/*
 * "Liquid glass" liviano: el fondo es fijo, así que se difuminó una sola vez al armar la app
 * (fondo_fantasma_blur.jpg). Cada tarjeta dibuja el pedazo del fondo difuminado que tiene detrás,
 * más un tinte blanco y un borde de luz. Funciona en cualquier Android y no gasta batería
 * difuminando en tiempo real, algo importante en un celular lento.
 */

private class Backdrop(val blurred: ImageBitmap, val rootSize: IntSize)

private val LocalBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/** Fondo de la app (el fantasmita) y proveedor del vidrio para todo lo que va adentro. */
@Composable
fun GlassBackground(content: @Composable BoxScope.() -> Unit) {
    val sharp = ImageBitmap.imageResource(R.drawable.fondo_fantasma)
    val blurred = ImageBitmap.imageResource(R.drawable.fondo_fantasma_blur)
    var size by remember { mutableStateOf(IntSize.Zero) }
    val typography = remember {
        val base = Typography()
        Typography(bodyLarge = base.bodyLarge.copy(fontFamily = PanelFonts.Inter))
    }
    MaterialTheme(colorScheme = darkColorScheme(primary = PanelColors.Celeste), typography = typography) {
        Box(
            Modifier
                .fillMaxSize()
                .background(PanelColors.Background)
                .onGloballyPositioned { size = it.size },
        ) {
            Image(sharp, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            CompositionLocalProvider(
                LocalBackdrop provides Backdrop(blurred, size),
                androidx.compose.material3.LocalTextStyle provides TextStyle(fontFamily = PanelFonts.Inter),
            ) { content() }
        }
    }
}

/** Convierte cualquier elemento en una placa de vidrio. */
fun Modifier.glass(
    shape: Shape = RoundedCornerShape(28.dp),
    strong: Boolean = false,
): Modifier = composed {
        val backdrop = LocalBackdrop.current
        var position by remember { mutableStateOf(Offset.Zero) }
        this
            .onGloballyPositioned { position = it.positionInRoot() }
            .clip(shape)
            .drawBehind {
                if (backdrop != null && backdrop.rootSize.width > 0) {
                    // Misma escala "Crop" que el fondo nítido, para que el pedazo coincida.
                    val root = backdrop.rootSize
                    val img = backdrop.blurred
                    val scale = max(root.width / img.width.toFloat(), root.height / img.height.toFloat())
                    val dw = (img.width * scale).roundToInt()
                    val dh = (img.height * scale).roundToInt()
                    val left = (root.width - dw) / 2
                    val top = (root.height - dh) / 2
                    translate(-position.x, -position.y) {
                        drawImage(
                            img,
                            dstOffset = IntOffset(left, top),
                            dstSize = IntSize(dw, dh),
                        )
                    }
                }
                drawRect(if (strong) PanelColors.GlassTintStrong else PanelColors.GlassTint)
                // Brillo suave arriba, como la luz que pega en el vidrio.
                drawRect(Brush.verticalGradient(listOf(PanelColors.GlassEdgeDark, androidx.compose.ui.graphics.Color.Transparent)))
            }
            .border(
                1.dp,
                Brush.linearGradient(listOf(PanelColors.GlassEdgeLight, PanelColors.GlassEdgeDark, PanelColors.GlassEdgeLight.copy(alpha = 0.2f))),
                shape,
            )
    }
