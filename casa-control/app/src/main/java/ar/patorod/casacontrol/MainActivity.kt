package ar.patorod.casacontrol

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ar.patorod.casacontrol.ui.HomeScreen

class MainActivity : ComponentActivity() {

    private val viewModel: HomeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Panel fijo: la pantalla no se apaga mientras la app está al frente.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enterImmersiveMode()

        // Como launcher, "atrás" no debe sacarnos de la pantalla de inicio.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit
        })

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                val devices by viewModel.devices.collectAsStateWithLifecycle()
                val pcMac by viewModel.pcMac.collectAsStateWithLifecycle()
                val apps by viewModel.apps.collectAsStateWithLifecycle()
                val message by viewModel.message.collectAsStateWithLifecycle()
                HomeScreen(
                    devices = devices,
                    pcMac = pcMac,
                    apps = apps,
                    message = message,
                    onSavePcMac = viewModel::savePcMac,
                    onWakePc = viewModel::wakePc,
                    onOpenSpotify = ::openSpotify,
                    onOpenApp = { launchPackage(it.packageName) },
                    onShowApps = viewModel::loadApps,
                    onMessageShown = viewModel::clearMessage,
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.startDiscovery()
    }

    override fun onStop() {
        viewModel.stopDiscovery()
        super.onStop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enterImmersiveMode()
    }

    private fun enterImmersiveMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private fun openSpotify() {
        if (!launchPackage(SPOTIFY_PACKAGE)) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, "market://details?id=$SPOTIFY_PACKAGE".toUri()))
            } catch (_: ActivityNotFoundException) {
                // Sin Play Store: no hay nada más que hacer.
            }
        }
    }

    private fun launchPackage(pkg: String): Boolean {
        val intent = packageManager.getLaunchIntentForPackage(pkg) ?: return false
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return true
    }

    private companion object {
        const val SPOTIFY_PACKAGE = "com.spotify.music"
    }
}
