package ar.patorod.casacontrol.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleaseTagsTest {
    @Test
    fun leeElNumeroDeVersionDelTag() {
        assertEquals(1012, ReleaseTags.versionCodeOf("casa-v1012"))
        assertNull(ReleaseTags.versionCodeOf("v1.0"))
        assertNull(ReleaseTags.versionCodeOf("casa-vabc"))
    }

    @Test
    fun leeElHashDelArchivoSha256() {
        val hash = "a".repeat(64)
        assertEquals(hash, ReleaseTags.parseSha256("$hash  casacontrol.apk\n"))
        assertEquals(hash, ReleaseTags.parseSha256(hash.uppercase()))
        assertNull(ReleaseTags.parseSha256("no es un hash"))
    }
}
