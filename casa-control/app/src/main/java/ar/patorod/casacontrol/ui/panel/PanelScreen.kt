package ar.patorod.casacontrol.ui.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Paleta del panel: fondo oscuro (cuida la batería en pantallas AMOLED como la del A13) y un acento por tipo de aparato. */
object PanelColors {
    val Background = Color(0xFF0E1116)
    val Card = Color(0xFF1A1F27)
    val CardOn = Color(0xFF242B36)
    val Text = Color(0xFFF2F4F7)
    val TextDim = Color(0xFF98A2B3)
    val Tv = Color(0xFF5B8DEF)
    val Light = Color(0xFFF5B83D)
    val Music = Color(0xFF3DD68C)
    val Pc = Color(0xFFB57BFF)
    val Game = Color(0xFFEF6B6B)
}

data class TvTile(val room: String, val brand: String, val on: Boolean, val nowShowing: String?)
data class LightTile(val name: String, val on: Boolean, val brightness: Int)

data class PanelState(
    val time: String,
    val date: String,
    val wifiName: String,
    val tvs: List<TvTile>,
    val lights: List<LightTile>,
    val nowPlaying: String?,
    val playingOn: String?,
    val pcOn: Boolean,
    val playStationOn: Boolean,
)

@Composable
fun PanelScreen(state: PanelState) {
    Column(
        Modifier
            .fillMaxSize()
            .background(PanelColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Header(state)

        SectionLabel("Teles")
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            state.tvs.forEach { TvCard(it, Modifier.weight(1f).fillMaxHeight()) }
        }

        SectionLabel("Música")
        MusicCard(state.nowPlaying, state.playingOn)

        SectionLabel("Luces")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            state.lights.forEach { LightCard(it, Modifier.weight(1f)) }
            AddCard("Agregar luz", Modifier.weight(1f))
        }

        SectionLabel("Equipos")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DeviceToggleCard("Compu", Icons.Rounded.Computer, PanelColors.Pc, state.pcOn, Modifier.weight(1f))
            DeviceToggleCard("Play", Icons.Rounded.SportsEsports, PanelColors.Game, state.playStationOn, Modifier.weight(1f))
            DeviceToggleCard("Apps", Icons.Rounded.Apps, PanelColors.TextDim, null, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Header(state: PanelState) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            Text(state.time, color = PanelColors.Text, fontSize = 56.sp, fontWeight = FontWeight.Light)
            Text(state.date, color = PanelColors.TextDim, fontSize = 16.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Wifi, null, tint = PanelColors.Music, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(state.wifiName, color = PanelColors.TextDim, fontSize = 14.sp)
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text.uppercase(), color = PanelColors.TextDim, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.5.sp)
}

@Composable
private fun Tile(modifier: Modifier = Modifier, on: Boolean = false, content: @Composable () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .background(if (on) PanelColors.CardOn else PanelColors.Card)
            .clickable { }
            .padding(16.dp),
    ) { content() }
}

@Composable
private fun IconBubble(icon: ImageVector, color: Color, active: Boolean) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (active) color else color.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (active) PanelColors.Background else color)
    }
}

@Composable
private fun TvCard(tv: TvTile, modifier: Modifier) {
    Tile(modifier, on = tv.on) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBubble(Icons.Rounded.Tv, PanelColors.Tv, tv.on)
                Spacer(Modifier.weight(1f))
                Icon(Icons.Rounded.PowerSettingsNew, "Encender", tint = if (tv.on) PanelColors.Tv else PanelColors.TextDim)
            }
            Text(tv.room, color = PanelColors.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(
                if (tv.on) tv.nowShowing ?: "Encendida" else "${tv.brand} · Apagada",
                color = PanelColors.TextDim, fontSize = 13.sp, maxLines = 1,
            )
            if (tv.on) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallButton(Icons.Rounded.VolumeDown)
                    SmallButton(Icons.Rounded.VolumeUp)
                    SmallButton(Icons.Rounded.VolumeOff)
                }
            }
        }
    }
}

@Composable
private fun SmallButton(icon: ImageVector) {
    Box(
        Modifier.size(36.dp).clip(CircleShape).background(PanelColors.Background.copy(alpha = 0.6f)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = PanelColors.Text, modifier = Modifier.size(20.dp)) }
}

@Composable
private fun MusicCard(nowPlaying: String?, playingOn: String?) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF14382A), PanelColors.Card)))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBubble(Icons.Rounded.MusicNote, PanelColors.Music, nowPlaying != null)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(nowPlaying ?: "Nada sonando", color = PanelColors.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(playingOn?.let { "Sonando en $it" } ?: "Tocá para elegir dónde suena", color = PanelColors.TextDim, fontSize = 13.sp)
            }
            Box(
                Modifier.clip(RoundedCornerShape(50)).border(1.dp, PanelColors.Music, RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) { Text("Cambiar", color = PanelColors.Music, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun LightCard(light: LightTile, modifier: Modifier) {
    Tile(modifier.height(140.dp), on = light.on) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            IconBubble(Icons.Rounded.Lightbulb, PanelColors.Light, light.on)
            Column {
                Text(light.name, color = PanelColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(if (light.on) "${light.brightness}%" else "Apagada", color = PanelColors.TextDim, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun AddCard(label: String, modifier: Modifier) {
    Box(
        modifier
            .height(140.dp)
            .clip(RoundedCornerShape(24.dp))
            .border(1.5.dp, PanelColors.Card, RoundedCornerShape(24.dp))
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.Add, null, tint = PanelColors.TextDim)
            Text(label, color = PanelColors.TextDim, fontSize = 13.sp)
        }
    }
}

@Composable
private fun DeviceToggleCard(label: String, icon: ImageVector, color: Color, on: Boolean?, modifier: Modifier) {
    Tile(modifier, on = on == true) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            IconBubble(icon, color, on == true)
            Text(label, color = PanelColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(
                when (on) { null -> "Abrir"; true -> "Encendida"; false -> "Apagada" },
                color = PanelColors.TextDim, fontSize = 13.sp,
            )
        }
    }
}

/** Control remoto de una tele Android TV: pantalla que se abre al tocar una tele. */
@Composable
fun TvRemoteScreen(tv: TvTile, apps: List<String>) {
    Column(
        Modifier.fillMaxSize().background(PanelColors.Background).padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.ArrowBack, "Volver", tint = PanelColors.Text)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(tv.room, color = PanelColors.Text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Text("${tv.brand} · ${tv.nowShowing ?: "Encendida"}", color = PanelColors.TextDim, fontSize = 13.sp)
            }
            Box(Modifier.size(48.dp).clip(CircleShape).background(PanelColors.Game.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.PowerSettingsNew, "Apagar", tint = PanelColors.Game)
            }
        }

        // Accesos directos a apps de la tele
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            apps.forEach { app ->
                Box(
                    Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(16.dp)).background(PanelColors.Card),
                    contentAlignment = Alignment.Center,
                ) { Text(app, color = PanelColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
            }
        }

        // Cruceta
        Box(Modifier.size(300.dp).clip(CircleShape).background(PanelColors.Card), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.KeyboardArrowUp, "Arriba", tint = PanelColors.Text, modifier = Modifier.align(Alignment.TopCenter).padding(top = 20.dp).size(40.dp))
            Icon(Icons.Rounded.KeyboardArrowDown, "Abajo", tint = PanelColors.Text, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp).size(40.dp))
            Icon(Icons.Rounded.KeyboardArrowLeft, "Izquierda", tint = PanelColors.Text, modifier = Modifier.align(Alignment.CenterStart).padding(start = 20.dp).size(40.dp))
            Icon(Icons.Rounded.KeyboardArrowRight, "Derecha", tint = PanelColors.Text, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 20.dp).size(40.dp))
            Box(Modifier.size(100.dp).clip(CircleShape).background(PanelColors.Tv), contentAlignment = Alignment.Center) {
                Text("OK", color = PanelColors.Background, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundKey(Icons.Rounded.ArrowBack, "Atrás")
            RoundKey(Icons.Rounded.Home, "Inicio")
            RoundKey(Icons.Rounded.VolumeOff, "Silencio")
        }

        // Volumen
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(PanelColors.Card).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundKey(Icons.Rounded.VolumeDown, "Bajar volumen")
            Text("Volumen", color = PanelColors.TextDim, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            RoundKey(Icons.Rounded.VolumeUp, "Subir volumen")
        }
    }
}

@Composable
private fun RoundKey(icon: ImageVector, description: String) {
    Box(Modifier.size(64.dp).clip(CircleShape).background(PanelColors.CardOn), contentAlignment = Alignment.Center) {
        Icon(icon, description, tint = PanelColors.Text, modifier = Modifier.size(28.dp))
    }
}

/** Datos de ejemplo para las capturas y la vista previa. */
object SamplePanel {
    val livingTv = TvTile("Living", "Philips", on = true, nowShowing = "Netflix")
    val state = PanelState(
        time = "21:04",
        date = "Viernes 18 de diciembre",
        wifiName = "Casa",
        tvs = listOf(livingTv, TvTile("Dormitorio", "Noblex", on = false, nowShowing = null)),
        lights = listOf(LightTile("Living", on = true, brightness = 70), LightTile("Cocina", on = false, brightness = 0)),
        nowPlaying = "Lo que suena ahora",
        playingOn = "Tele del living",
        pcOn = false,
        playStationOn = false,
    )
    val tvApps = listOf("Netflix", "YouTube", "Disney+", "Prime")
}
