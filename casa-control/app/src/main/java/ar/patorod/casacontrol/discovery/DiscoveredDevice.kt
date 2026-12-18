package ar.patorod.casacontrol.discovery

/** Qué tipo de aparato anuncia cada servicio mDNS en la red local. */
enum class DeviceKind(val serviceType: String, val label: String) {
    ANDROID_TV("_androidtvremote2._tcp.", "Tele (Android TV / Google TV)"),
    CAST("_googlecast._tcp.", "Chromecast / Cast integrado"),
    SPOTIFY("_spotify-connect._tcp.", "Parlante o tele con Spotify Connect"),
    MATTER("_matter._tcp.", "Aparato Matter ya emparejado"),
    MATTER_NEW("_matterc._udp.", "Aparato Matter esperando emparejamiento"),
    KDE_CONNECT("_kdeconnect._udp.", "Computadora con KDE Connect"),
}

data class DiscoveredDevice(
    val kind: DeviceKind,
    val name: String,
    val host: String?,
    val port: Int,
    val attributes: Map<String, String> = emptyMap(),
) {
    /** Identificador estable para no duplicar el mismo aparato. */
    val key: String get() = "${kind.name}|$name"

    /** Modelo o fabricante, si el aparato lo anuncia (Cast usa "md", Android TV a veces "bt"). */
    val model: String? get() = attributes["md"] ?: attributes["fn"]
}
