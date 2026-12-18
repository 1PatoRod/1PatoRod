package ar.patorod.casacontrol.ui.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Pantallas del panel. La navegación es simple: bloqueo → menú → sección. */
enum class CasaScreen { Lock, Menu, Tvs, TvRemote, Lights, Schedules }

/**
 * Raíz de la app nueva. Por ahora maneja el estado en memoria para poder probar la navegación;
 * después se conecta a los aparatos reales.
 */
@Composable
fun CasaApp(initial: CasaState, startScreen: CasaScreen = CasaScreen.Lock) {
    var screen by rememberSaveable { mutableStateOf(startScreen) }
    var state by remember { mutableStateOf(initial) }
    var remoteTvId by rememberSaveable { mutableStateOf(initial.tvs.firstOrNull()?.id) }

    when (screen) {
        CasaScreen.Lock -> LockScreen(state, onUnlock = { screen = CasaScreen.Menu })
        CasaScreen.Menu -> MenuScreen(state, onOpen = { screen = it }, onLock = { screen = CasaScreen.Lock })
        CasaScreen.Tvs -> TvsScreen(
            tvs = state.tvs,
            onBack = { screen = CasaScreen.Menu },
            onPower = { id -> state = state.copy(tvs = state.tvs.map { if (it.id == id) it.copy(on = !it.on) else it }) },
            onOpenApp = { id, app ->
                // Prender + abrir la app en un solo toque.
                state = state.copy(tvs = state.tvs.map { if (it.id == id) it.copy(on = true, nowShowing = app) else it })
            },
            onRemote = { id -> remoteTvId = id; screen = CasaScreen.TvRemote },
        )
        CasaScreen.TvRemote -> TvRemoteScreen(
            tv = state.tvs.first { it.id == remoteTvId },
            onBack = { screen = CasaScreen.Tvs },
        )
        CasaScreen.Lights -> LightsScreen(
            lights = state.lights,
            onBack = { screen = CasaScreen.Menu },
            onToggle = { id -> state = state.copy(lights = state.lights.map { if (it.id == id) it.copy(on = !it.on) else it }) },
            onAll = { on -> state = state.copy(lights = state.lights.map { it.copy(on = on) }) },
        )
        CasaScreen.Schedules -> SchedulesScreen(
            schedules = state.schedules,
            onBack = { screen = CasaScreen.Menu },
            onToggle = { id ->
                state = state.copy(schedules = state.schedules.map { if (it.id == id) it.copy(enabled = !it.enabled) else it })
            },
        )
    }
}

// ---------------------------------------------------------------- Bloqueo

/** Como la pantalla de bloqueo del celu: hora grande y casi nada más. Un toque en cualquier lado entra. */
@Composable
fun LockScreen(state: CasaState, onUnlock: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(PanelColors.Background)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onUnlock)
            .padding(32.dp),
    ) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(state.time, color = PanelColors.Text, fontSize = 112.sp, fontWeight = FontWeight.Thin, letterSpacing = (-2).sp)
            Text(state.date.replaceFirstChar { it.uppercase() }, color = PanelColors.TextDim, fontSize = 20.sp)
            state.summary?.let {
                Spacer(Modifier.height(28.dp))
                Text(it, color = PanelColors.Light, fontSize = 15.sp, textAlign = TextAlign.Center)
            }
        }
        Column(Modifier.align(Alignment.BottomCenter), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.KeyboardArrowUp, null, tint = PanelColors.TextDim)
            Text("Tocá para entrar", color = PanelColors.TextDim, fontSize = 14.sp)
        }
    }
}

// ---------------------------------------------------------------- Menú

private data class MenuItem(val screen: CasaScreen?, val label: String, val icon: ImageVector, val color: Color)

@Composable
fun MenuScreen(state: CasaState, onOpen: (CasaScreen) -> Unit, onLock: () -> Unit) {
    val items = listOf(
        MenuItem(CasaScreen.Tvs, "Teles", Icons.Rounded.Tv, PanelColors.Tv),
        MenuItem(CasaScreen.Lights, "Luces", Icons.Rounded.Lightbulb, PanelColors.Light),
        MenuItem(null, "Música", Icons.Rounded.MusicNote, PanelColors.Music),
        MenuItem(null, "Compu", Icons.Rounded.Computer, PanelColors.Pc),
        MenuItem(CasaScreen.Schedules, "Horarios", Icons.Rounded.Schedule, PanelColors.Schedule),
        MenuItem(null, "Apps", Icons.Rounded.Apps, PanelColors.Apps),
    )
    Column(
        Modifier.fillMaxSize().background(PanelColors.Background).padding(20.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(state.time, color = PanelColors.Text, fontSize = 28.sp, fontWeight = FontWeight.Light, modifier = Modifier.weight(1f))
            RoundIconButton(Icons.Rounded.Lock, "Bloquear", onClick = onLock)
        }
        Spacer(Modifier.weight(1f))
        // Los cuadros van abajo: quedan al alcance del pulgar.
        items.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { item ->
                    BigTile(item.label, item.icon, item.color, Modifier.weight(1f)) { item.screen?.let(onOpen) }
                }
            }
        }
    }
}

@Composable
private fun BigTile(label: String, icon: ImageVector, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .height(168.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(PanelColors.Card)
            .clickable(onClick = onClick)
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(Modifier.size(60.dp).clip(CircleShape).background(color.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = color, modifier = Modifier.size(32.dp))
        }
        Text(label, color = PanelColors.Text, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ---------------------------------------------------------------- Estructura común de sección

@Composable
private fun SectionScaffold(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().background(PanelColors.Background).padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            RoundIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Volver", onClick = onBack)
            Spacer(Modifier.width(16.dp))
            Text(title, color = PanelColors.Text, fontSize = 30.sp, fontWeight = FontWeight.SemiBold)
        }
        content()
    }
}

@Composable
private fun RoundIconButton(icon: ImageVector, description: String, size: Int = 52, tint: Color = PanelColors.Text, background: Color = PanelColors.Card, onClick: () -> Unit) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(background).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = tint, modifier = Modifier.size((size * 0.5f).dp)) }
}

// ---------------------------------------------------------------- Teles

@Composable
fun TvsScreen(
    tvs: List<Tv>,
    onBack: () -> Unit,
    onPower: (String) -> Unit,
    onOpenApp: (String, String) -> Unit,
    onRemote: (String) -> Unit,
) {
    SectionScaffold("Teles", onBack) {
        tvs.forEach { tv ->
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(if (tv.on) PanelColors.CardOn else PanelColors.Card).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tv.room, color = PanelColors.Text, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (tv.on) "Prendida${tv.nowShowing?.let { " · $it" } ?: ""}" else "Apagada",
                            color = if (tv.on) PanelColors.Tv else PanelColors.TextDim, fontSize = 15.sp,
                        )
                    }
                    RoundIconButton(
                        Icons.Rounded.PowerSettingsNew, if (tv.on) "Apagar" else "Prender", size = 60,
                        tint = if (tv.on) PanelColors.Background else PanelColors.Tv,
                        background = if (tv.on) PanelColors.Tv else PanelColors.Tv.copy(alpha = 0.15f),
                    ) { onPower(tv.id) }
                }
                // Un toque: prende la tele (si hace falta) y abre la app.
                StreamingApps.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { app ->
                            Box(
                                Modifier.weight(1f).height(64.dp).clip(RoundedCornerShape(20.dp))
                                    .background(PanelColors.Background.copy(alpha = 0.7f))
                                    .clickable { onOpenApp(tv.id, app) },
                                contentAlignment = Alignment.Center,
                            ) { Text(app, color = PanelColors.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable { onRemote(tv.id) }.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Rounded.SettingsRemote, null, tint = PanelColors.TextDim)
                    Spacer(Modifier.width(8.dp))
                    Text("Control remoto", color = PanelColors.TextDim, fontSize = 15.sp)
                }
            }
        }
    }
}

/** Control remoto completo de una tele Android TV. */
@Composable
fun TvRemoteScreen(tv: Tv, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(PanelColors.Background).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Volver", onClick = onBack)
            Spacer(Modifier.width(16.dp))
            Text(tv.room, color = PanelColors.Text, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            RoundIconButton(Icons.Rounded.PowerSettingsNew, "Prender o apagar", size = 56, tint = PanelColors.Danger, background = PanelColors.Danger.copy(alpha = 0.18f)) {}
        }

        Box(Modifier.size(300.dp).clip(CircleShape).background(PanelColors.Card), contentAlignment = Alignment.Center) {
            val arrow = Modifier.size(44.dp)
            Icon(Icons.Rounded.KeyboardArrowUp, "Arriba", tint = PanelColors.Text, modifier = Modifier.align(Alignment.TopCenter).padding(top = 22.dp).then(arrow))
            Icon(Icons.Rounded.KeyboardArrowDown, "Abajo", tint = PanelColors.Text, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp).then(arrow))
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Izquierda", tint = PanelColors.Text, modifier = Modifier.align(Alignment.CenterStart).padding(start = 22.dp).then(arrow))
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Derecha", tint = PanelColors.Text, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 22.dp).then(arrow))
            Box(Modifier.size(104.dp).clip(CircleShape).background(PanelColors.Tv), contentAlignment = Alignment.Center) {
                Text("OK", color = PanelColors.Background, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            RoundIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Atrás", size = 68) {}
            RoundIconButton(Icons.Rounded.Home, "Inicio", size = 68) {}
            RoundIconButton(Icons.AutoMirrored.Rounded.VolumeOff, "Silencio", size = 68) {}
        }

        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(PanelColors.Card).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundIconButton(Icons.AutoMirrored.Rounded.VolumeDown, "Bajar volumen", size = 68, background = PanelColors.CardOn) {}
            Text("Volumen", color = PanelColors.TextDim, fontSize = 16.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            RoundIconButton(Icons.AutoMirrored.Rounded.VolumeUp, "Subir volumen", size = 68, background = PanelColors.CardOn) {}
        }
    }
}

// ---------------------------------------------------------------- Luces

@Composable
fun LightsScreen(lights: List<Light>, onBack: () -> Unit, onToggle: (String) -> Unit, onAll: (Boolean) -> Unit) {
    SectionScaffold("Luces", onBack) {
        lights.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { light -> LightTile(light, Modifier.weight(1f)) { onToggle(light.id) } }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            PillButton("Prender todas", PanelColors.Light, filled = false, modifier = Modifier.weight(1f)) { onAll(true) }
            PillButton("Apagar todas", PanelColors.TextDim, filled = false, modifier = Modifier.weight(1f)) { onAll(false) }
        }
    }
}

@Composable
private fun LightTile(light: Light, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .height(168.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(if (light.on) PanelColors.Light else PanelColors.Card)
            .clickable(onClick = onClick)
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Icon(Icons.Rounded.Lightbulb, null, tint = if (light.on) PanelColors.Background else PanelColors.TextDim, modifier = Modifier.size(40.dp))
        Column {
            Text(light.name, color = if (light.on) PanelColors.Background else PanelColors.Text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            Text(if (light.on) "Prendida" else "Apagada", color = if (light.on) PanelColors.Background.copy(alpha = 0.7f) else PanelColors.TextDim, fontSize = 15.sp)
        }
    }
}

@Composable
private fun PillButton(label: String, color: Color, filled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(60.dp)
            .clip(RoundedCornerShape(50))
            .then(if (filled) Modifier.background(color) else Modifier.border(1.5.dp, color, RoundedCornerShape(50)))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = if (filled) PanelColors.Background else color, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
}

// ---------------------------------------------------------------- Horarios

@Composable
fun SchedulesScreen(schedules: List<Schedule>, onBack: () -> Unit, onToggle: (String) -> Unit) {
    SectionScaffold("Horarios", onBack) {
        schedules.forEach { s ->
            val (icon, color) = when (s.target) {
                ScheduleTarget.LIGHT -> Icons.Rounded.Lightbulb to PanelColors.Light
                ScheduleTarget.TV -> Icons.Rounded.Tv to PanelColors.Tv
                ScheduleTarget.ALL -> Icons.Rounded.PowerSettingsNew to PanelColors.Schedule
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(PanelColors.Card).clickable { onToggle(s.id) }.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(color.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = color)
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.time, color = if (s.enabled) PanelColors.Text else PanelColors.TextDim, fontSize = 32.sp, fontWeight = FontWeight.Light)
                    Text(s.description, color = if (s.enabled) PanelColors.Text else PanelColors.TextDim, fontSize = 16.sp)
                    Text(s.days, color = PanelColors.TextDim, fontSize = 13.sp)
                }
                Switch(
                    checked = s.enabled,
                    onCheckedChange = { onToggle(s.id) },
                    colors = SwitchDefaults.colors(checkedTrackColor = PanelColors.Schedule, checkedThumbColor = PanelColors.Background),
                )
            }
        }
        PillButton("Nuevo horario", PanelColors.Schedule, filled = true, modifier = Modifier.fillMaxWidth()) {}
        Text(
            "Elegís la hora, los días y qué se prende o se apaga.",
            color = PanelColors.TextDim, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}
