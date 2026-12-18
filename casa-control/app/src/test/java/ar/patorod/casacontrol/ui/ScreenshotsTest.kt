package ar.patorod.casacontrol.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import ar.patorod.casacontrol.discovery.DeviceKind
import ar.patorod.casacontrol.discovery.DiscoveredDevice
import ar.patorod.casacontrol.ui.panel.PanelScreen
import ar.patorod.casacontrol.ui.panel.SamplePanel
import ar.patorod.casacontrol.ui.panel.TvRemoteScreen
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

    @Test
    fun propuestaPanel() = paparazzi.snapshot {
        MaterialTheme(colorScheme = darkColorScheme()) { PanelScreen(SamplePanel.state) }
    }

    @Test
    fun propuestaControlTele() = paparazzi.snapshot {
        MaterialTheme(colorScheme = darkColorScheme()) { TvRemoteScreen(SamplePanel.livingTv, SamplePanel.tvApps) }
    }
}
