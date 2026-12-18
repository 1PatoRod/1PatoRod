package ar.patorod.casacontrol.ui.panel

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.shadow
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
 * Reloj estilo calendario de cartelitos: dos paneles (horas y minutos) con números grandes,
 * la línea del medio con puntos celestes en las puntas y, abajo, la barra del día y la fecha.
 */
@Composable
fun CalendarClock(time: String, date: String, year: String, place: String, modifier: Modifier = Modifier) {
    val (hh, mm) = time.split(":").let { it[0].padStart(2, '0') to it.getOrElse(1) { "00" } }
    val weekday = date.substringBefore(",").trim()
    val month = date.substringAfterLast(" de ").trim()
    val dayProgress = ((hh.toIntOrNull() ?: 0) * 60 + (mm.toIntOrNull() ?: 0)) / 1440f

    Column(
        modifier
            .shadow(32.dp, RoundedCornerShape(44.dp))
            .clip(RoundedCornerShape(44.dp))
            .background(PanelColors.ClockPanel)
            .padding(bottom = 22.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(200.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FlipPanel(hh, Modifier.weight(1f))
            FlipPanel(mm, Modifier.weight(1f))
        }
        Column(Modifier.padding(horizontal = 30.dp).padding(top = 18.dp)) {
            // Barra del día: cuánto pasó de hoy.
            Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(PanelColors.Background)) {
                Box(Modifier.fillMaxWidth(dayProgress.coerceIn(0.02f, 1f)).fillMaxHeight().neon(true, RoundedCornerShape(50), strength = 0.8f).clip(RoundedCornerShape(50)).background(PanelColors.Celeste))
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(weekday.uppercase(), color = PanelColors.ClockDigit, fontSize = 21.sp, fontWeight = FontWeight.Medium)
                    Text(place.uppercase(), color = PanelColors.TextFaint, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(month.uppercase(), color = PanelColors.ClockDigit, fontSize = 21.sp, fontWeight = FontWeight.Medium)
                    Text(year, color = PanelColors.TextFaint, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

/** Un panel con dos números; se da vuelta (como un cartelito) cuando cambia el valor. */
@Composable
private fun FlipPanel(value: String, modifier: Modifier, dotSize: Dp = 10.dp) {
    var shown by remember { mutableStateOf(value) }
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(value) {
        if (value != shown) {
            rotation.animateTo(90f, tween(180))
            shown = value
            rotation.snapTo(-90f)
            rotation.animateTo(0f, tween(180))
        }
    }
    Box(
        modifier
            .fillMaxHeight()
            .graphicsLayer {
                rotationX = rotation.value
                cameraDistance = 16 * density
            }
            .clip(RoundedCornerShape(bottomStart = 40.dp, bottomEnd = 40.dp, topStart = 44.dp, topEnd = 44.dp))
            .background(PanelColors.Background.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            shown,
            color = PanelColors.ClockDigit,
            fontFamily = PanelFonts.Display,
            fontWeight = FontWeight.Bold,
            fontSize = 150.sp,
            letterSpacing = (-4).sp,
            modifier = Modifier.padding(top = 6.dp),
        )
        // Línea del medio con los puntos celestes en las puntas.
        Box(Modifier.align(Alignment.Center).fillMaxWidth().height(2.dp).background(PanelColors.ClockPanel))
        Box(Modifier.align(Alignment.CenterStart).padding(start = 10.dp).size(dotSize).neon(true, CircleShape).clip(CircleShape).background(PanelColors.Celeste))
        Box(Modifier.align(Alignment.CenterEnd).padding(end = 10.dp).size(dotSize).neon(true, CircleShape).clip(CircleShape).background(PanelColors.Celeste))
    }
}

/** Hora y fecha actuales, actualizadas cada pocos segundos. */
@Composable
fun rememberClock(): Triple<String, String, String> {
    val locale = remember { Locale.forLanguageTag("es-AR") }
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm", locale) }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", locale) }
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(5_000)
        }
    }
    return Triple(now.format(timeFmt), now.format(dateFmt), now.year.toString())
}
