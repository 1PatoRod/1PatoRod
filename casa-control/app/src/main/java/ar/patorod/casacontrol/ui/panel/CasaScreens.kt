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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.SystemUpdate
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

/*
 * Pantallas del panel, para el celular en HORIZONTAL.
 * Estilo: vidrio ("liquid glass") sobre el fondo del fantasmita, con celeste como acento.
 * Navegación: bloqueo → menú → sección; dentro de las secciones, la barra lateral salta entre ellas.
 */

enum class CasaScreen { Lock, Menu, Tvs, TvRemote, Lights, Music, Pc, Schedules, Apps }

/**
 * Raíz de la app nueva. Por ahora maneja el estado en memoria para probar la navegación;
 * después se conecta a los aparatos reales. La hora es la real del celular.
 */
@Composable
fun CasaApp(
    initial: CasaState,
    startScreen: CasaScreen = CasaScreen.Lock,
    update: UpdateUi = UpdateUi(),
) {
    var screen by rememberSaveable { mutableStateOf(startScreen) }
    var data by remember { mutableStateOf(initial) }
    var remoteTvId by rememberSaveable { mutableStateOf(initial.tvs.firstOrNull()?.id) }
    val (time, date, year) = rememberClock()
    val state = data.copy(time = time, date = date, year = year)
    val go: (CasaScreen) -> Unit = { screen = it }

    GlassBackground {
        when (screen) {
            CasaScreen.Lock -> LockScreen(state, onUnlock = { screen = CasaScreen.Menu })
            CasaScreen.Menu -> MenuScreen(state, onOpen = go, update = update)
            CasaScreen.Tvs, CasaScreen.TvRemote -> if (screen == CasaScreen.Tvs) {
                TvsScreen(
                    tvs = state.tvs,
                    onNavigate = go,
                    onPower = { id -> data = data.copy(tvs = data.tvs.map { if (it.id == id) it.copy(on = !it.on) else it }) },
                    onOpenApp = { id, app ->
                        // Prender + abrir la app en un solo toque.
                        data = data.copy(tvs = data.tvs.map { if (it.id == id) it.copy(on = true, nowShowing = app) else it })
                    },
                    onRemote = { id -> remoteTvId = id; screen = CasaScreen.TvRemote },
                )
            } else {
                TvRemoteScreen(tv = state.tvs.first { it.id == remoteTvId }, onNavigate = go)
            }
            CasaScreen.Lights -> LightsScreen(
                lights = state.lights,
                onNavigate = go,
                onToggle = { id -> data = data.copy(lights = data.lights.map { if (it.id == id) it.copy(on = !it.on) else it }) },
                onAll = { on -> data = data.copy(lights = data.lights.map { it.copy(on = on) }) },
            )
            CasaScreen.Schedules -> SchedulesScreen(
                schedules = state.schedules,
                onNavigate = go,
                onToggle = { id -> data = data.copy(schedules = data.schedules.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }) },
            )
            // Música, Compu y Apps: pendientes de diseño.
            CasaScreen.Music, CasaScreen.Pc, CasaScreen.Apps -> SectionScaffold(screen, "Próximamente", go) {}
        }
    }
}

// ---------------------------------------------------------------- Bloqueo

/** Como la pantalla de bloqueo del celu: el reloj de cartelitos y el fantasmita. Un toque entra. */
@Composable
fun LockScreen(state: CasaState, onUnlock: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onUnlock)
            .padding(horizontal = 48.dp, vertical = 24.dp),
    ) {
        CalendarClock(
            time = state.time, date = state.date, year = state.year, place = state.place,
            modifier = Modifier.width(520.dp).align(Alignment.CenterStart),
        )
        Column(Modifier.align(Alignment.BottomEnd), horizontalAlignment = Alignment.End) {
            state.summary?.let {
                Text(
                    it, color = PanelColors.Text, fontSize = 15.sp,
                    modifier = Modifier.glass(RoundedCornerShape(50)).padding(horizontal = 18.dp, vertical = 10.dp),
                )
                Spacer(Modifier.height(10.dp))
            }
            Text("Tocá para entrar", color = PanelColors.TextFaint, fontSize = 13.sp)
        }
    }
}

// ---------------------------------------------------------------- Menú

private data class Section(val screen: CasaScreen, val label: String, val icon: ImageVector)

private val Sections = listOf(
    Section(CasaScreen.Tvs, "Teles", Icons.Rounded.Tv),
    Section(CasaScreen.Lights, "Luces", Icons.Rounded.Lightbulb),
    Section(CasaScreen.Music, "Música", Icons.Rounded.MusicNote),
    Section(CasaScreen.Pc, "Compu", Icons.Rounded.Computer),
    Section(CasaScreen.Schedules, "Horarios", Icons.Rounded.Schedule),
    Section(CasaScreen.Apps, "Apps", Icons.Rounded.Apps),
)

@Composable
fun MenuScreen(state: CasaState, onOpen: (CasaScreen) -> Unit, update: UpdateUi = UpdateUi()) {
    Row(Modifier.fillMaxSize().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.width(170.dp).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.padding(top = 4.dp, start = 4.dp)) {
                Text(state.time, color = PanelColors.Text, fontSize = 48.sp, fontFamily = PanelFonts.Display, fontWeight = FontWeight.Bold)
                Text(state.date.substringBefore(",").replaceFirstChar { it.uppercase() }, color = PanelColors.TextDim, fontSize = 16.sp)
                state.summary?.let {
                    Spacer(Modifier.height(12.dp))
                    Text(it, color = PanelColors.Celeste, fontSize = 14.sp)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                UpdatePill(update)
                GlassIconButton(Icons.Rounded.Lock, "Bloquear", size = 56) { onOpen(CasaScreen.Lock) }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Sections.chunked(3).forEach { row ->
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    row.forEach { s -> MenuTile(s, Modifier.weight(1f).fillMaxHeight()) { onOpen(s.screen) } }
                }
            }
        }
    }
}

@Composable
private fun MenuTile(section: Section, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.glass(RoundedCornerShape(38.dp)).clickable(onClick = onClick).padding(22.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        IconBubble(section.icon, active = false, size = 60)
        Text(section.label, color = PanelColors.Text, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Estado de las actualizaciones para mostrar en el menú. */
data class UpdateUi(
    val version: String = "",
    val status: String? = null,
    val busy: Boolean = false,
    val onClick: () -> Unit = {},
)

@Composable
private fun UpdatePill(update: UpdateUi) {
    Column(Modifier.padding(start = 4.dp)) {
        Row(
            Modifier.glass(RoundedCornerShape(50)).clickable(enabled = !update.busy, onClick = update.onClick)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.SystemUpdate, null, tint = PanelColors.Celeste, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (update.busy) "Buscando…" else "Actualizar", color = PanelColors.Text, fontSize = 14.sp)
        }
        Text(
            update.status ?: "Versión ${update.version}",
            color = PanelColors.TextFaint, fontSize = 11.sp, maxLines = 2,
            modifier = Modifier.padding(start = 6.dp, top = 4.dp),
        )
    }
}

// ---------------------------------------------------------------- Piezas comunes

@Composable
private fun IconBubble(icon: ImageVector, active: Boolean, size: Int = 52) {
    Box(
        Modifier.size(size.dp).neon(active, CircleShape).clip(CircleShape).background(if (active) PanelColors.Celeste else PanelColors.GlassTintStrong),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (active) PanelColors.Background else PanelColors.Celeste, modifier = Modifier.size((size * 0.5f).dp))
    }
}

@Composable
private fun GlassIconButton(
    icon: ImageVector,
    description: String,
    size: Int = 52,
    tint: Color = PanelColors.Text,
    filled: Color? = null,
    onClick: () -> Unit,
) {
    val shape = CircleShape
    Box(
        Modifier
            .size(size.dp)
            .then(if (filled != null) Modifier.neon(true, shape, filled).clip(shape).background(filled) else Modifier.glass(shape))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = tint, modifier = Modifier.size((size * 0.46f).dp)) }
}

@Composable
private fun CelesteSwitch(checked: Boolean, onChange: () -> Unit) {
    Box(contentAlignment = Alignment.Center) {
    // Brillo de neón detrás del riel cuando está prendido.
    Box(Modifier.size(52.dp, 32.dp).neon(checked, RoundedCornerShape(50), strength = 0.8f))
    Switch(
        checked = checked,
        onCheckedChange = { onChange() },
        colors = SwitchDefaults.colors(
            checkedTrackColor = PanelColors.Celeste,
            checkedThumbColor = Color.White,
            uncheckedTrackColor = PanelColors.GlassTintStrong,
            uncheckedThumbColor = PanelColors.TextDim,
            uncheckedBorderColor = Color.Transparent,
        ),
    )
    }
}

@Composable
private fun PillButton(label: String, filled: Boolean, modifier: Modifier = Modifier, icon: ImageVector? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .height(56.dp)
            .then(modifier)
            .then(if (filled) Modifier.neon(true, shape).clip(shape).background(PanelColors.Celeste) else Modifier.glass(shape))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        val color = if (filled) PanelColors.Background else PanelColors.Text
        icon?.let { Icon(it, null, tint = color, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(label, color = color, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Barra lateral de vidrio: salta entre secciones sin volver al menú, como en el panel de referencia. */
@Composable
private fun SideRail(current: CasaScreen, onNavigate: (CasaScreen) -> Unit) {
    Column(
        Modifier.width(72.dp).fillMaxHeight().glass(RoundedCornerShape(36.dp)).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            RailItem(Icons.Rounded.GridView, "Menú", selected = false) { onNavigate(CasaScreen.Menu) }
            Sections.take(5).forEach { s ->
                val selected = s.screen == current || (current == CasaScreen.TvRemote && s.screen == CasaScreen.Tvs)
                RailItem(s.icon, s.label, selected) { onNavigate(s.screen) }
            }
        }
        RailItem(Icons.Rounded.Lock, "Bloquear", selected = false) { onNavigate(CasaScreen.Lock) }
    }
}

@Composable
private fun RailItem(icon: ImageVector, description: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).neon(selected, CircleShape).clip(CircleShape)
            .background(if (selected) PanelColors.Celeste else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = if (selected) PanelColors.Background else PanelColors.TextDim, modifier = Modifier.size(24.dp)) }
}

@Composable
private fun SectionScaffold(
    current: CasaScreen,
    title: String,
    onNavigate: (CasaScreen) -> Unit,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        SideRail(current, onNavigate)
        Column(
            Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = PanelColors.Text, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 4.dp))
                action?.invoke()
            }
            content()
        }
    }
}

// ---------------------------------------------------------------- Teles

@Composable
fun TvsScreen(
    tvs: List<Tv>,
    onNavigate: (CasaScreen) -> Unit,
    onPower: (String) -> Unit,
    onOpenApp: (String, String) -> Unit,
    onRemote: (String) -> Unit,
) {
    SectionScaffold(CasaScreen.Tvs, "Teles", onNavigate) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            tvs.forEach { tv -> TvCard(tv, Modifier.weight(1f), onPower, onOpenApp, onRemote) }
        }
    }
}

@Composable
private fun TvCard(
    tv: Tv,
    modifier: Modifier,
    onPower: (String) -> Unit,
    onOpenApp: (String, String) -> Unit,
    onRemote: (String) -> Unit,
) {
    Column(
        modifier.glass(RoundedCornerShape(38.dp)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBubble(Icons.Rounded.Tv, active = tv.on)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(tv.room, color = PanelColors.Text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    if (tv.on) "Prendida${tv.nowShowing?.let { " · $it" } ?: ""}" else "${tv.brand} · Apagada",
                    color = if (tv.on) PanelColors.Celeste else PanelColors.TextDim, fontSize = 14.sp,
                )
            }
            GlassIconButton(Icons.Rounded.SettingsRemote, "Control remoto", size = 48, tint = PanelColors.TextDim) { onRemote(tv.id) }
            Spacer(Modifier.width(10.dp))
            GlassIconButton(
                Icons.Rounded.PowerSettingsNew, if (tv.on) "Apagar" else "Prender", size = 56,
                tint = if (tv.on) PanelColors.Background else PanelColors.Celeste,
                filled = if (tv.on) PanelColors.Celeste else null,
            ) { onPower(tv.id) }
        }
        // Un toque: prende la tele (si hace falta) y abre la app.
        StreamingApps.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { app ->
                    val playing = tv.on && tv.nowShowing == app
                    Box(
                        Modifier.weight(1f).height(60.dp)
                            .then(
                                if (playing) Modifier.neon(true, RoundedCornerShape(24.dp), strength = 0.5f).clip(RoundedCornerShape(24.dp)).background(PanelColors.Background).border(1.5.dp, PanelColors.Celeste, RoundedCornerShape(24.dp))
                                    .background(PanelColors.CelesteDim)
                                else Modifier.glass(RoundedCornerShape(24.dp), strong = true),
                            )
                            .clickable { onOpenApp(tv.id, app) },
                        contentAlignment = Alignment.Center,
                    ) { Text(app, color = PanelColors.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

/** Control remoto completo de una tele Android TV. */
@Composable
fun TvRemoteScreen(tv: Tv, onNavigate: (CasaScreen) -> Unit) {
    SectionScaffold(CasaScreen.TvRemote, "${tv.room} · control", onNavigate, action = {
        GlassIconButton(Icons.Rounded.PowerSettingsNew, "Prender o apagar", size = 52, tint = PanelColors.Danger) {}
    }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(300.dp).glass(CircleShape), contentAlignment = Alignment.Center) {
                val arrow = Modifier.size(46.dp)
                Icon(Icons.Rounded.KeyboardArrowUp, "Arriba", tint = PanelColors.Text, modifier = Modifier.align(Alignment.TopCenter).padding(top = 20.dp).then(arrow))
                Icon(Icons.Rounded.KeyboardArrowDown, "Abajo", tint = PanelColors.Text, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp).then(arrow))
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Izquierda", tint = PanelColors.Text, modifier = Modifier.align(Alignment.CenterStart).padding(start = 20.dp).then(arrow))
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Derecha", tint = PanelColors.Text, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 20.dp).then(arrow))
                Box(Modifier.size(108.dp).neon(true, CircleShape).clip(CircleShape).background(PanelColors.Celeste), contentAlignment = Alignment.Center) {
                    Text("OK", color = PanelColors.Background, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Atrás", size = 72) {}
                    GlassIconButton(Icons.Rounded.Home, "Inicio", size = 72) {}
                    GlassIconButton(Icons.AutoMirrored.Rounded.VolumeOff, "Silencio", size = 72) {}
                }
                Row(
                    Modifier.fillMaxWidth().glass(RoundedCornerShape(50)).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassIconButton(Icons.AutoMirrored.Rounded.VolumeDown, "Bajar volumen", size = 68) {}
                    Text("Volumen", color = PanelColors.TextDim, fontSize = 16.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    GlassIconButton(Icons.AutoMirrored.Rounded.VolumeUp, "Subir volumen", size = 68) {}
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Luces

@Composable
fun LightsScreen(lights: List<Light>, onNavigate: (CasaScreen) -> Unit, onToggle: (String) -> Unit, onAll: (Boolean) -> Unit) {
    SectionScaffold(CasaScreen.Lights, "Luces", onNavigate, action = {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton("Prender todas", filled = false) { onAll(true) }
            PillButton("Apagar todas", filled = false) { onAll(false) }
        }
    }) {
        lights.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { light -> LightTile(light, Modifier.weight(1f)) { onToggle(light.id) } }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun LightTile(light: Light, modifier: Modifier, onToggle: () -> Unit) {
    Column(
        modifier
            .height(250.dp)
            .neon(light.on, RoundedCornerShape(38.dp), strength = 0.35f)
            .glass(RoundedCornerShape(38.dp), strong = light.on)
            .then(if (light.on) Modifier.border(1.5.dp, PanelColors.Celeste.copy(alpha = 0.6f), RoundedCornerShape(38.dp)) else Modifier)
            .clickable(onClick = onToggle)
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBubble(Icons.Rounded.Lightbulb, active = light.on)
            Spacer(Modifier.weight(1f))
            CelesteSwitch(light.on, onToggle)
        }
        Column {
            Text(light.name, color = PanelColors.Text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            Text(if (light.on) "Prendida" else "Apagada", color = if (light.on) PanelColors.Celeste else PanelColors.TextDim, fontSize = 15.sp)
        }
    }
}

// ---------------------------------------------------------------- Horarios

@Composable
fun SchedulesScreen(schedules: List<Schedule>, onNavigate: (CasaScreen) -> Unit, onToggle: (String) -> Unit) {
    SectionScaffold(CasaScreen.Schedules, "Horarios", onNavigate, action = {
        PillButton("Nuevo horario", filled = true, icon = Icons.Rounded.Add) {}
    }) {
        schedules.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { ScheduleCard(it, Modifier.weight(1f)) { onToggle(it.id) } }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ScheduleCard(s: Schedule, modifier: Modifier, onToggle: () -> Unit) {
    val icon = when (s.target) {
        ScheduleTarget.LIGHT -> Icons.Rounded.Lightbulb
        ScheduleTarget.TV -> Icons.Rounded.Tv
        ScheduleTarget.ALL -> Icons.Rounded.PowerSettingsNew
    }
    Row(
        modifier.glass(RoundedCornerShape(34.dp)).clickable(onClick = onToggle).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBubble(icon, active = s.enabled)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(s.time, color = if (s.enabled) PanelColors.Text else PanelColors.TextDim, fontSize = 34.sp, fontFamily = PanelFonts.Display, fontWeight = FontWeight.Bold)
            Text(s.description, color = if (s.enabled) PanelColors.Text else PanelColors.TextDim, fontSize = 16.sp, maxLines = 1)
            Text(s.days, color = PanelColors.TextFaint, fontSize = 13.sp)
        }
        CelesteSwitch(s.enabled, onToggle)
    }
}
