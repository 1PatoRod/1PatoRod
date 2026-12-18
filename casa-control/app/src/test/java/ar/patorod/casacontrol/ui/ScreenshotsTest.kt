package ar.patorod.casacontrol.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import ar.patorod.casacontrol.discovery.DeviceKind
import ar.patorod.casacontrol.discovery.DiscoveredDevice
import ar.patorod.casacontrol.ui.panel.LightsScreen
import ar.patorod.casacontrol.ui.panel.LockScreen
import ar.patorod.casacontrol.ui.panel.MenuScreen
import ar.patorod.casacontrol.ui.panel.SampleCasa
import ar.patorod.casacontrol.ui.panel.SchedulesScreen
import ar.patorod.casacontrol.ui.panel.TvRemoteScreen
import ar.patorod.casacontrol.ui.panel.TvsScreen
import org.junit.Rule
import org.junit.Test

/** Capturas de pantalla sin celular. Generarlas con: ./gradlew recordPaparazziDebug */
class ScreenshotsTest {

    // Pantalla de 1080x2408 como la del Galaxy A13.
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(screenWidth = 1080, screenHeight = 2408, xdpi = 400, ydpi = 400),
        showSystemUi = false,
        maxPercentDifference = 0.1,
    )

    @Test
    fun actual() = paparazzi.snapshot {
        MaterialTheme(colorScheme = darkColorScheme()) {
            HomeScreen(
                devices = listOf(
                    DiscoveredDevice(DeviceKind.ANDROID_TV, "Philips Living", "192.168.0.20", 6466),
                    DiscoveredDevice(DeviceKind.ANDROID_TV, "Noblex Dormitorio", "192.168.0.21", 6466),
                    DiscoveredDevice(DeviceKind.CAST, "Philips Living", "192.168.0.20", 8009),
                ),
                pcMac = "",
                apps = emptyList(),
                message = null,
                onSavePcMac = {}, onWakePc = {}, onOpenSpotify = {}, onOpenApp = {}, onShowApps = {}, onMessageShown = {},
            )
        }
    }

    private fun shot(content: @androidx.compose.runtime.Composable () -> Unit) = paparazzi.snapshot {
        MaterialTheme(colorScheme = darkColorScheme()) { content() }
    }

    private val casa = SampleCasa.state
    private val casaConTele = casa.copy(tvs = casa.tvs.map { if (it.id == "living") it.copy(on = true, nowShowing = "Netflix") else it })

    @Test fun v2_1_bloqueo() = shot { LockScreen(casa, onUnlock = {}) }
    @Test fun v2_2_menu() = shot { MenuScreen(casa, onOpen = {}, onLock = {}) }
    @Test fun v2_3_teles() = shot { TvsScreen(casaConTele.tvs, {}, {}, { _, _ -> }, {}) }
    @Test fun v2_4_controlRemoto() = shot { TvRemoteScreen(casaConTele.tvs.first(), onBack = {}) }
    @Test fun v2_5_luces() = shot { LightsScreen(casa.lights, {}, {}, {}) }
    @Test fun v2_6_horarios() = shot { SchedulesScreen(casa.schedules, {}, {}) }
}
