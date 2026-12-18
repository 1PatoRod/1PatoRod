package ar.patorod.casacontrol.net

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WakeOnLanTest {

    @Test
    fun aceptaFormatosComunesDeMac() {
        assertTrue(WakeOnLan.isValidMac("AA:BB:CC:DD:EE:FF"))
        assertTrue(WakeOnLan.isValidMac("aa-bb-cc-dd-ee-ff"))
        assertTrue(WakeOnLan.isValidMac("AABBCCDDEEFF"))
        assertFalse(WakeOnLan.isValidMac("AA:BB:CC:DD:EE"))
        assertFalse(WakeOnLan.isValidMac("ZZ:BB:CC:DD:EE:FF"))
        assertFalse(WakeOnLan.isValidMac(""))
    }

    @Test
    fun paqueteMagicoTieneElFormatoCorrecto() {
        val mac = WakeOnLan.parseMac("01:23:45:67:89:AB")
        val packet = WakeOnLan.buildMagicPacket(mac)
        assertEquals(102, packet.size)
        for (i in 0 until 6) assertEquals(0xFF.toByte(), packet[i])
        for (rep in 0 until 16) {
            for (i in 0 until 6) assertEquals(mac[i], packet[6 + rep * 6 + i])
        }
    }
}
