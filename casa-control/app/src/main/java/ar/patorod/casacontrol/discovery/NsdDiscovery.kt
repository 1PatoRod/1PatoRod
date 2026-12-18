package ar.patorod.casacontrol.discovery

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.ArrayDeque
import java.util.concurrent.Executors

/**
 * Busca aparatos en la red Wi-Fi con mDNS/DNS-SD (lo mismo que usan Google TV,
 * Chromecast, Spotify Connect y Matter). Todo ocurre dentro de la red local.
 */
class NsdDiscovery(context: Context) {

    private val appContext = context.applicationContext
    private val nsd = appContext.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val wifi = appContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private var multicastLock: WifiManager.MulticastLock? = null

    private val _devices = MutableStateFlow<Map<String, DiscoveredDevice>>(emptyMap())
    val devices: StateFlow<Map<String, DiscoveredDevice>> = _devices.asStateFlow()

    private val listeners = mutableMapOf<DeviceKind, NsdManager.DiscoveryListener>()

    // Antes de Android 14 NsdManager resuelve un servicio por vez: usamos una cola.
    private val resolveQueue = ArrayDeque<Pair<DeviceKind, NsdServiceInfo>>()
    private var resolving = false
    private val executor = Executors.newSingleThreadExecutor()

    fun start() {
        if (listeners.isNotEmpty()) return
        multicastLock = wifi.createMulticastLock("casacontrol-mdns").apply {
            setReferenceCounted(false)
            acquire()
        }
        DeviceKind.entries.forEach { kind ->
            val listener = discoveryListener(kind)
            listeners[kind] = listener
            nsd.discoverServices(kind.serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    fun stop() {
        listeners.values.forEach { runCatching { nsd.stopServiceDiscovery(it) } }
        listeners.clear()
        synchronized(resolveQueue) {
            resolveQueue.clear()
            resolving = false
        }
        multicastLock?.takeIf { it.isHeld }?.release()
        multicastLock = null
    }

    private fun discoveryListener(kind: DeviceKind) = object : NsdManager.DiscoveryListener {
        override fun onDiscoveryStarted(serviceType: String) = Unit
        override fun onDiscoveryStopped(serviceType: String) = Unit
        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
            Log.w(TAG, "No se pudo buscar $serviceType ($errorCode)")
        }
        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit

        override fun onServiceFound(info: NsdServiceInfo) {
            synchronized(resolveQueue) { resolveQueue.add(kind to info) }
            resolveNext()
        }

        override fun onServiceLost(info: NsdServiceInfo) {
            _devices.update { it - "${kind.name}|${info.serviceName}" }
        }
    }

    private fun resolveNext() {
        val next = synchronized(resolveQueue) {
            if (resolving) return
            val item = resolveQueue.poll() ?: return
            resolving = true
            item
        }
        val (kind, info) = next
        @Suppress("DEPRECATION")
        nsd.resolveService(info, object : NsdManager.ResolveListener {
            override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                add(kind, serviceInfo, resolved = false)
                done()
            }

            override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                add(kind, serviceInfo, resolved = true)
                done()
            }

            private fun done() {
                synchronized(resolveQueue) { resolving = false }
                executor.execute { resolveNext() }
            }
        })
    }

    private fun add(kind: DeviceKind, info: NsdServiceInfo, resolved: Boolean) {
        val host = if (!resolved) null else if (Build.VERSION.SDK_INT >= 34) {
            info.hostAddresses.firstOrNull()?.hostAddress
        } else {
            @Suppress("DEPRECATION")
            info.host?.hostAddress
        }
        val attrs = info.attributes.mapValues { (_, v) -> v?.toString(Charsets.UTF_8) ?: "" }
        val device = DiscoveredDevice(kind, info.serviceName, host, info.port, attrs)
        _devices.update { it + (device.key to device) }
    }

    private companion object {
        const val TAG = "NsdDiscovery"
    }
}
