package ar.patorod.casacontrol

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import ar.patorod.casacontrol.ui.panel.CasaApp
import ar.patorod.casacontrol.ui.panel.SampleCasa
import ar.patorod.casacontrol.ui.panel.UpdateUi
import ar.patorod.casacontrol.update.UpdateManager
import ar.patorod.casacontrol.update.UpdateState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val updates by lazy { UpdateManager(this) }
    private var periodicCheck: Job? = null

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
            val scope = rememberCoroutineScope()
            val state by updates.state.collectAsStateWithLifecycle()
            // Por ahora las pantallas usan datos de ejemplo; después se conectan a los aparatos reales.
            CasaApp(
                initial = SampleCasa.state,
                update = UpdateUi(
                    version = BuildConfig.VERSION_NAME,
                    status = describe(state),
                    busy = state is UpdateState.Checking || state is UpdateState.Downloading,
                    onClick = {
                        if (state is UpdateState.NeedsPermission) updates.openPermissionSettings()
                        else scope.launch { updates.checkAndInstall() }
                    },
                ),
            )
        }
    }

    override fun onStart() {
        super.onStart()
        // Busca actualizaciones al abrir y después cada 6 horas mientras el panel está prendido.
        periodicCheck = lifecycleScope.launch {
            while (true) {
                updates.checkAndInstall()
                delay(CHECK_EVERY_MS)
            }
        }
    }

    override fun onStop() {
        periodicCheck?.cancel()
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

    private fun describe(state: UpdateState): String? = when (state) {
        UpdateState.Idle, UpdateState.Checking -> null
        UpdateState.UpToDate -> "Versión ${BuildConfig.VERSION_NAME} · al día"
        is UpdateState.Downloading -> "Bajando ${state.versionName}… ${state.percent}%"
        is UpdateState.Installing -> "Instalando ${state.versionName}…"
        UpdateState.NeedsPermission -> "Tocá para permitir que se actualice sola"
        is UpdateState.Error -> "No se pudo actualizar: ${state.message}"
    }

    private companion object {
        const val CHECK_EVERY_MS = 6 * 60 * 60 * 1000L
    }
}
