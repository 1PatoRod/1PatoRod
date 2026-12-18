package ar.patorod.casacontrol.ui.panel

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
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
import kotlin.math.min
import kotlin.math.roundToInt

/*
 * "Liquid glass" estilo gota de agua, liviano para un celular lento:
 *  1. Detrás de cada tarjeta se dibuja el pedazo del fondo (apenas difuminado) un poco
 *     agrandado, como se ve a través de una gota: efecto lupa.
 *  2. Casi sin tinte: es transparente, no un vidrio gris.
 *  3. Encima, la luz de la gota: borde brillante arriba a la izquierda, reflejo ovalado,
 *     y la luz que se junta en el borde de abajo.
 * El fondo es fijo, así que se difuminó una sola vez al armar la app (nada se difumina en vivo).
 */

private class Backdrop(val image: ImageBitmap, val rootSize: IntSize)

private val LocalBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/** Fondo de la app (el fantasmita) y proveedor del vidrio para todo lo que va adentro. */
@Composable
fun GlassBackground(content: @Composable BoxScope.() -> Unit) {
    val sharp = ImageBitmap.imageResource(R.drawable.fondo_fantasma)
    val soft = ImageBitmap.imageResource(R.drawable.fondo_fantasma_blur)
    var size by remember { mutableStateOf(IntSize.Zero) }
    MaterialTheme(colorScheme = darkColorScheme(primary = PanelColors.Celeste)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(PanelColors.Background)
                .onGloballyPositioned { size = it.size },
        ) {
            Image(sharp, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            // Cortina: el fondo difuminado encima del nítido y un gris casi negro que lo apaga.
            Image(
                soft, contentDescription = null, contentScale = ContentScale.Crop, alpha = CURTAIN_BLUR_ALPHA,
                modifier = Modifier.fillMaxSize().drawWithContent { drawContent(); drawCurtainShade() },
            )
            CompositionLocalProvider(
                LocalBackdrop provides Backdrop(soft, size),
                LocalTextStyle provides TextStyle(fontFamily = PanelFonts.Inter),
            ) { content() }
        }
    }
}

private const val CURTAIN_BLUR_ALPHA = 0.7f
private val CurtainColor = Color(0xFF0A0B0D)

/** Gris casi negro, más cerrado a la izquierda (donde va el contenido) y más abierto donde está el fantasmita. */
private fun DrawScope.drawCurtainShade(width: Float = size.width) {
    drawRect(
        Brush.horizontalGradient(
            0f to CurtainColor.copy(alpha = 0.72f),
            0.55f to CurtainColor.copy(alpha = 0.55f),
            1f to CurtainColor.copy(alpha = 0.40f),
            startX = 0f, endX = width,
        ),
    )
}

/** Convierte cualquier elemento en una gota de vidrio. [strong] la hace un poco más lechosa (elementos activos). */
fun Modifier.glass(
    shape: Shape = RoundedCornerShape(36.dp),
    strong: Boolean = false,
): Modifier = composed {
    val backdrop = LocalBackdrop.current
    var position by remember { mutableStateOf(Offset.Zero) }
    this
        .shadow(18.dp, shape, ambientColor = Color.Black.copy(alpha = 0.5f), spotColor = Color.Black.copy(alpha = 0.6f))
        .onGloballyPositioned { position = it.positionInRoot() }
        .clip(shape)
        .drawWithContent {
            if (backdrop != null) drawLens(backdrop, position)
            drawRect(if (strong) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.025f))
            drawContent()
            drawDropLight(shape)
        }
}

/** El fondo visto a través de la gota: el mismo encuadre que el fondo nítido, agrandado un 8 % desde el centro. */
private fun DrawScope.drawLens(backdrop: Backdrop, position: Offset) {
    val root = backdrop.rootSize
    if (root.width == 0) return
    val img = backdrop.image
    val fit = max(root.width / img.width.toFloat(), root.height / img.height.toFloat())
    val dw = (img.width * fit).roundToInt()
    val dh = (img.height * fit).roundToInt()
    scale(1.08f, pivot = center) {
        translate(-position.x, -position.y) {
            drawImage(img, dstOffset = IntOffset((root.width - dw) / 2, (root.height - dh) / 2), dstSize = IntSize(dw, dh))
            // La misma cortina que el fondo, para que la gota muestre lo mismo que hay detrás.
            drawRect(
                Brush.horizontalGradient(
                    0f to CurtainColor.copy(alpha = 0.72f),
                    0.55f to CurtainColor.copy(alpha = 0.55f),
                    1f to CurtainColor.copy(alpha = 0.40f),
                    startX = 0f, endX = root.width.toFloat(),
                ),
                size = Size(root.width.toFloat(), root.height.toFloat()),
            )
        }
    }
}

/** Luces de la gota, dibujadas encima del contenido. */
private fun DrawScope.drawDropLight(shape: Shape) {
    val outline = shape.createOutline(size, layoutDirection, this)
    val w = size.width
    val h = size.height
    val edge = 1.dp.toPx()

    // Borde: muy brillante arriba a la izquierda, casi nada abajo a la derecha (y vuelve un poco abajo).
    drawOutline(
        outline,
        Brush.linearGradient(
            0f to Color.White.copy(alpha = 0.85f),
            0.35f to Color.White.copy(alpha = 0.18f),
            0.7f to Color.White.copy(alpha = 0.04f),
            1f to Color.White.copy(alpha = 0.35f),
            start = Offset.Zero, end = Offset(w, h),
        ),
        style = Stroke(width = edge * 1.4f),
    )
    // Brillo interno suave pegado al borde (grosor de la gota).
    for (i in 1..3) {
        drawOutline(
            outline,
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.10f / i),
                0.45f to Color.Transparent,
                1f to Color.White.copy(alpha = 0.07f / i),
            ),
            style = Stroke(width = edge * (4f * i)),
        )
    }
    // Reflejo difuso arriba a la izquierda, como la luz de una ventana en una gota.
    drawRect(
        Brush.radialGradient(
            0f to Color.White.copy(alpha = 0.13f),
            1f to Color.Transparent,
            center = Offset(w * 0.22f, 0f),
            radius = max(min(w * 0.55f, 280.dp.toPx()), 1f),
        ),
    )
    // La luz que atraviesa la gota se junta abajo: franja clara en el borde inferior.
    drawRect(
        Brush.verticalGradient(
            0.82f to Color.Transparent,
            1f to Color.White.copy(alpha = 0.10f),
            startY = 0f, endY = h,
        ),
    )
}
