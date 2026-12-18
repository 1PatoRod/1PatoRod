package ar.patorod.casacontrol.ui.panel

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Reloj de cartelitos, como los relojes mecánicos "flip": cada número va en su tarjeta,
 * con la línea del medio, y la tarjeta se da vuelta cuando cambia el número.
 */
@Composable
fun FlipClock(time: String, digitWidth: Dp = 124.dp, digitHeight: Dp = 168.dp) {
    val (hh, mm) = time.split(":").let { it[0].padStart(2, '0') to it.getOrElse(1) { "00" } }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FlipDigit(hh[0], digitWidth, digitHeight)
        FlipDigit(hh[1], digitWidth, digitHeight)
        Column(Modifier.width(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(22.dp)) {
            Box(Modifier.size(14.dp).clip(CircleShape).background(PanelColors.TextDim))
            Box(Modifier.size(14.dp).clip(CircleShape).background(PanelColors.TextDim))
        }
        FlipDigit(mm[0], digitWidth, digitHeight)
        FlipDigit(mm[1], digitWidth, digitHeight)
    }
}

@Composable
private fun FlipDigit(digit: Char, width: Dp, height: Dp) {
    var shown by remember { mutableStateOf(digit) }
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(digit) {
        if (digit != shown) {
            rotation.animateTo(90f, tween(160))
            shown = digit
            rotation.snapTo(-90f)
            rotation.animateTo(0f, tween(160))
        }
    }
    Box(
        Modifier
            .size(width, height)
            .graphicsLayer {
                rotationX = rotation.value
                cameraDistance = 16 * density
            }
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF242A35), Color(0xFF1B2029), Color(0xFF151920)))),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Text(
            shown.toString(),
            color = PanelColors.Text,
            fontSize = (height.value * 0.72f).sp,
            fontWeight = FontWeight.Bold,
        )
        // Línea del medio, donde "se parte" el cartelito.
        Box(Modifier.align(Alignment.Center).fillMaxWidth().height(3.dp).background(PanelColors.Background))
    }
}

/** Hora y fecha actuales, actualizadas cada pocos segundos. */
@Composable
fun rememberClock(): Pair<String, String> {
    val locale = remember { Locale.forLanguageTag("es-AR") }
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm", locale) }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", locale) }
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(5_000)
        }
    }
    return now.format(timeFmt) to now.format(dateFmt)
}
