package ar.patorod.casacontrol

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ar.patorod.casacontrol.discovery.DiscoveredDevice
import ar.patorod.casacontrol.discovery.NsdDiscovery
import ar.patorod.casacontrol.net.WakeOnLan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class InstalledApp(val label: String, val packageName: String)

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private val discovery = NsdDiscovery(app)
    private val prefs = app.getSharedPreferences("casacontrol", Context.MODE_PRIVATE)

    val devices: StateFlow<List<DiscoveredDevice>> = discovery.devices
        .map { map -> map.values.sortedWith(compareBy({ it.kind.ordinal }, { it.name })) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _pcMac = MutableStateFlow(prefs.getString(KEY_PC_MAC, "") ?: "")
    val pcMac: StateFlow<String> = _pcMac.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _apps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val apps: StateFlow<List<InstalledApp>> = _apps.asStateFlow()

    fun startDiscovery() = discovery.start()
    fun stopDiscovery() = discovery.stop()

    fun savePcMac(mac: String) {
        _pcMac.value = mac
        prefs.edit { putString(KEY_PC_MAC, mac.trim()) }
    }

    fun wakePc() {
        val mac = _pcMac.value
        if (!WakeOnLan.isValidMac(mac)) {
            _message.value = "Cargá la MAC de la compu (ej. AA:BB:CC:DD:EE:FF)"
            return
        }
        viewModelScope.launch {
            _message.value = runCatching { WakeOnLan.send(mac) }
                .fold({ "Señal de encendido enviada a la compu" }, { "No se pudo enviar: ${it.message}" })
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    fun loadApps() {
        val pm = getApplication<Application>().packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val own = getApplication<Application>().packageName
        _apps.value = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .map { InstalledApp(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .filter { it.packageName != own }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    override fun onCleared() {
        discovery.stop()
    }

    private companion object {
        const val KEY_PC_MAC = "pc_mac"
    }
}
