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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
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
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/*
 * Tarjetas de AGUA, livianas para un celular lento (nada se difumina en vivo):
 *  1. Lente: detrás de cada gota se ve el fondo agrandado. En el borde se agranda más,
 *     como el contorno de una gota de agua que deforma lo que tiene atrás.
 *  2. Casi transparente, con un toque frío de agua.
 *  3. Luz: borde brillante arriba a la izquierda, reflejo difuso y luz juntada abajo.
 *  4. Neón: los elementos activos brillan en celeste y esa luz se refleja en las gotas cercanas.
 */

private class Backdrop(val image: ImageBitmap, val rootSize: IntSize)

private val LocalBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/** Luces de neón activas en pantalla (en coordenadas de la pantalla), para que las gotas las reflejen. */
private class NeonLight(val bounds: Rect, val color: Color, val strength: Float)

private val LocalNeonLights = staticCompositionLocalOf<SnapshotStateMap<Any, NeonLight>?> { null }

private const val CURTAIN_BLUR_ALPHA = 0.7f
private val CurtainColor = Color(0xFF0A0B0D)
private val WaterTint = Color(0xFF9FE6FF)

/** Fondo de la app (el fantasmita con la cortina) y proveedor del agua y el neón para todo lo de adentro. */
@Composable
fun GlassBackground(content: @Composable BoxScope.() -> Unit) {
    val sharp = ImageBitmap.imageResource(R.drawable.fondo_fantasma)
    val soft = ImageBitmap.imageResource(R.drawable.fondo_fantasma_blur)
    var size by remember { mutableStateOf(IntSize.Zero) }
    val lights = remember { mutableStateMapOf<Any, NeonLight>() }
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
                modifier = Modifier.fillMaxSize().drawWithContent { drawContent(); drawCurtainShade(size.width.toFloat()) },
            )
            CompositionLocalProvider(
                LocalBackdrop provides Backdrop(soft, size),
                LocalNeonLights provides lights,
                LocalTextStyle provides TextStyle(fontFamily = PanelFonts.Inter),
            ) { content() }
        }
    }
}

/** Gris casi negro, más cerrado a la izquierda (donde va el contenido) y más abierto donde está el fantasmita. */
private fun DrawScope.drawCurtainShade(width: Float, height: Float = size.height) {
    drawRect(
        Brush.horizontalGradient(
            0f to CurtainColor.copy(alpha = 0.72f),
            0.55f to CurtainColor.copy(alpha = 0.55f),
            1f to CurtainColor.copy(alpha = 0.40f),
            startX = 0f, endX = width,
        ),
        size = Size(width, height),
    )
}

// ------------------------------------------------------------------ Agua

/** Convierte cualquier elemento en una gota de agua. [strong] la hace un poco más lechosa. */
fun Modifier.glass(
    shape: Shape = RoundedCornerShape(36.dp),
    strong: Boolean = false,
): Modifier = composed {
    val backdrop = LocalBackdrop.current
    val lights = LocalNeonLights.current
    var position by remember { mutableStateOf(Offset.Zero) }
    this
        .shadow(18.dp, shape, ambientColor = Color.Black.copy(alpha = 0.5f), spotColor = Color.Black.copy(alpha = 0.6f))
        .onGloballyPositioned { position = it.positionInRoot() }
        .clip(shape)
        .drawWithContent {
            val outline = shape.createOutline(size, layoutDirection, this)
            if (backdrop != null) drawWaterLens(backdrop, position, outline)
            drawRect(if (strong) Color.White.copy(alpha = 0.09f) else WaterTint.copy(alpha = 0.035f))
            drawContent()
            drawDropLight(outline)
            lights?.values?.forEach { drawNeonReflection(it, position, outline) }
        }
}

/** El fondo visto a través del agua: agrandado en el centro y más todavía en el borde. */
private fun DrawScope.drawWaterLens(backdrop: Backdrop, position: Offset, outline: Outline) {
    val root = backdrop.rootSize
    if (root.width == 0) return
    fun DrawScope.backgroundAt(magnify: Float) {
        val img = backdrop.image
        val fit = max(root.width / img.width.toFloat(), root.height / img.height.toFloat())
        val dw = (img.width * fit).roundToInt()
        val dh = (img.height * fit).roundToInt()
        scale(magnify, pivot = center) {
            translate(-position.x, -position.y) {
                drawImage(img, dstOffset = IntOffset((root.width - dw) / 2, (root.height - dh) / 2), dstSize = IntSize(dw, dh))
                drawCurtainShade(root.width.toFloat(), root.height.toFloat())
            }
        }
    }
    backgroundAt(1.06f)

    // Contorno de la gota: una franja donde el fondo se deforma más y se oscurece un poco.
    val ring = 9.dp.toPx()
    if (min(size.width, size.height) > ring * 4) {
        val outer = Path().apply { addOutline(outline) }
        val innerOutline = when (outline) {
            is Outline.Rounded -> outline.roundRect.let { r ->
                androidx.compose.ui.geometry.RoundRect(
                    r.left + ring, r.top + ring, r.right - ring, r.bottom - ring,
                    androidx.compose.ui.geometry.CornerRadius(max(r.topLeftCornerRadius.x - ring, 0f)),
                )
            }.let { Outline.Rounded(it) }
            else -> Outline.Rectangle(Rect(ring, ring, size.width - ring, size.height - ring))
        }
        val inner = Path().apply { addOutline(innerOutline) }
        val band = Path().apply { op(outer, inner, PathOperation.Difference) }
        clipPath(band) {
            backgroundAt(1.22f)
            drawRect(Color.Black.copy(alpha = 0.18f))
        }
    }
}

/** Luces propias de la gota, dibujadas encima del contenido. */
private fun DrawScope.drawDropLight(outline: Outline) {
    val w = size.width
    val h = size.height
    val edge = 1.dp.toPx()
    // Borde: muy brillante arriba a la izquierda, casi nada abajo a la derecha (y vuelve un poco abajo).
    drawOutline(
        outline,
        Brush.linearGradient(
            0f to Color.White.copy(alpha = 0.9f),
            0.3f to Color.White.copy(alpha = 0.16f),
            0.7f to Color.White.copy(alpha = 0.03f),
            1f to Color.White.copy(alpha = 0.4f),
            start = Offset.Zero, end = Offset(w, h),
        ),
        style = Stroke(width = edge * 1.4f),
    )
    // Brillo interno pegado al borde (el espesor del agua).
    for (i in 1..3) {
        drawOutline(
            outline,
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.12f / i),
                0.4f to Color.Transparent,
                1f to WaterTint.copy(alpha = 0.10f / i),
            ),
            style = Stroke(width = edge * (4f * i)),
        )
    }
    // Reflejo difuso arriba a la izquierda.
    drawRect(
        Brush.radialGradient(
            0f to Color.White.copy(alpha = 0.12f),
            1f to Color.Transparent,
            center = Offset(w * 0.22f, 0f),
            radius = max(min(w * 0.55f, 280.dp.toPx()), 1f),
        ),
    )
    // La luz que atraviesa el agua se junta abajo.
    drawRect(Brush.verticalGradient(0.8f to Color.Transparent, 1f to WaterTint.copy(alpha = 0.12f), startY = 0f, endY = h))
}

/** La luz de un neón cercano tiñe el lado de la gota que mira hacia él, y más fuerte el borde. */
private fun DrawScope.drawNeonReflection(light: NeonLight, position: Offset, outline: Outline) {
    val c = light.bounds.center - position
    // Distancia desde el borde de esta gota hasta el neón.
    val dx = max(max(-c.x, c.x - size.width), 0f)
    val dy = max(max(-c.y, c.y - size.height), 0f)
    val reach = 300.dp.toPx()
    val intensity = (1f - sqrt(dx * dx + dy * dy) / reach).coerceIn(0f, 1f).pow(1.6f) * light.strength
    if (intensity <= 0.01f) return
    val radius = reach * 0.8f + light.bounds.maxDimension
    drawRect(Brush.radialGradient(0f to light.color.copy(alpha = 0.13f * intensity), 1f to Color.Transparent, center = c, radius = radius * 0.8f))
    drawOutline(
        outline,
        Brush.radialGradient(0f to light.color.copy(alpha = 0.95f * intensity), 1f to Color.Transparent, center = c, radius = radius),
        style = Stroke(width = 1.6.dp.toPx()),
    )
}

// ------------------------------------------------------------------ Neón

/**
 * Brillo de neón alrededor de un elemento activo, y registro de esa luz para que las gotas
 * cercanas la reflejen. Va ANTES del clip/fondo del elemento, para que el brillo salga afuera.
 */
fun Modifier.neon(
    active: Boolean,
    shape: Shape,
    color: Color = PanelColors.Celeste,
    strength: Float = 1f,
): Modifier = composed {
    val lights = LocalNeonLights.current
    val key = remember { Any() }
    DisposableEffect(active, lights) {
        if (!active) lights?.remove(key)
        onDispose { lights?.remove(key) }
    }
    if (!active) return@composed this
    this
        .onGloballyPositioned { lights?.set(key, NeonLight(it.boundsInRoot(), color, strength)) }
        .drawBehind {
            val path = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawBehind)) }.asAndroidPath()
            drawIntoCanvas { canvas ->
                val paint = Paint().asFrameworkPaint()
                paint.isAntiAlias = true
                paint.color = color.copy(alpha = 0.9f * strength).toArgb()
                // Dos capas: halo ancho y suave + brillo cercano intenso.
                paint.setShadowLayer(26.dp.toPx(), 0f, 0f, color.copy(alpha = 0.75f * strength).toArgb())
                canvas.nativeCanvas.drawPath(path, paint)
                paint.setShadowLayer(9.dp.toPx(), 0f, 0f, color.copy(alpha = 0.95f * strength).toArgb())
                canvas.nativeCanvas.drawPath(path, paint)
            }
        }
}
