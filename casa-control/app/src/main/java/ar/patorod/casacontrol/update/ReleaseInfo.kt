package ar.patorod.casacontrol.update

/** Una versión publicada en GitHub Releases. Los tags tienen la forma "casa-v<versionCode>". */
data class ReleaseInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val sha256Url: String,
)

object ReleaseTags {
    const val PREFIX = "casa-v"
    const val APK_ASSET = "casacontrol.apk"
    const val SHA_ASSET = "casacontrol.apk.sha256"

    /** "casa-v1012" → 1012; cualquier otro tag → null. */
    fun versionCodeOf(tag: String): Int? =
        tag.takeIf { it.startsWith(PREFIX) }?.removePrefix(PREFIX)?.toIntOrNull()

    /** Primera palabra de un archivo .sha256 ("abc123  casacontrol.apk" → "abc123"), si es un hash válido. */
    fun parseSha256(text: String): String? =
        text.trim().split(Regex("\\s+")).firstOrNull()?.lowercase()?.takeIf { it.matches(Regex("^[0-9a-f]{64}$")) }
}
