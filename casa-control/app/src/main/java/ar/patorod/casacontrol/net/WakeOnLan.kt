package ar.patorod.casacontrol.net

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

/**
 * Wake-on-LAN: prende la computadora (o una tele que lo soporte) mandando un
 * "paquete mágico" por broadcast en la red Wi-Fi local. No sale a internet.
 */
object WakeOnLan {

    private val MAC_REGEX = Regex("^([0-9A-Fa-f]{2})([:-]?[0-9A-Fa-f]{2}){5}$")

    fun isValidMac(mac: String): Boolean = MAC_REGEX.matches(mac.trim())

    /** Convierte "AA:BB:CC:DD:EE:FF", "AA-BB-..." o "AABBCC..." a 6 bytes. */
    fun parseMac(mac: String): ByteArray {
        val clean = mac.trim()
        require(isValidMac(clean)) { "MAC inválida: $mac" }
        val hex = clean.replace(":", "").replace("-", "")
        return ByteArray(6) { i -> hex.substring(i * 2, i * 2 + 2).toInt(16).toByte() }
    }

    /** 6 bytes 0xFF seguidos de la MAC repetida 16 veces (102 bytes). */
    fun buildMagicPacket(mac: ByteArray): ByteArray {
        require(mac.size == 6)
        val packet = ByteArray(6 + 16 * 6)
        for (i in 0 until 6) packet[i] = 0xFF.toByte()
        for (rep in 0 until 16) mac.copyInto(packet, 6 + rep * 6)
        return packet
    }

    suspend fun send(mac: String, broadcast: String = "255.255.255.255", port: Int = 9) =
        withContext(Dispatchers.IO) {
            val data = buildMagicPacket(parseMac(mac))
            DatagramSocket().use { socket ->
                socket.broadcast = true
                val address = InetAddress.getByName(broadcast)
                socket.send(DatagramPacket(data, data.size, address, port))
            }
        }
}
