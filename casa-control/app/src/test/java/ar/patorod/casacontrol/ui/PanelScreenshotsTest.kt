package ar.patorod.casacontrol.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import ar.patorod.casacontrol.ui.panel.LightsScreen
import ar.patorod.casacontrol.ui.panel.LockScreen
import ar.patorod.casacontrol.ui.panel.MenuScreen
import ar.patorod.casacontrol.ui.panel.SampleCasa
import ar.patorod.casacontrol.ui.panel.SchedulesScreen
import ar.patorod.casacontrol.ui.panel.TvRemoteScreen
import ar.patorod.casacontrol.ui.panel.TvsScreen
import com.android.resources.ScreenOrientation
import org.junit.Rule
import org.junit.Test

/** Capturas del panel con el A13 en horizontal (2408x1080). Generarlas con: ./gradlew recordPaparazziDebug */
class PanelScreenshotsTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 2408, screenHeight = 1080, xdpi = 400, ydpi = 400,
            orientation = ScreenOrientation.LANDSCAPE,
        ),
        showSystemUi = false,
        maxPercentDifference = 0.1,
    )

    private fun shot(content: @Composable () -> Unit) = paparazzi.snapshot {
        MaterialTheme(colorScheme = darkColorScheme()) { content() }
    }

    private val casa = SampleCasa.state
    private val casaConTele = casa.copy(tvs = casa.tvs.map { if (it.id == "living") it.copy(on = true, nowShowing = "Netflix") else it })

    @Test fun h1_bloqueo() = shot { LockScreen(casa, onUnlock = {}) }
    @Test fun h2_menu() = shot { MenuScreen(casa, onOpen = {}, onLock = {}) }
    @Test fun h3_teles() = shot { TvsScreen(casaConTele.tvs, {}, {}, { _, _ -> }, {}) }
    @Test fun h4_controlRemoto() = shot { TvRemoteScreen(casaConTele.tvs.first(), onBack = {}) }
    @Test fun h5_luces() = shot { LightsScreen(casa.lights, {}, {}, {}) }
    @Test fun h6_horarios() = shot { SchedulesScreen(casa.schedules, {}, {}) }
}
