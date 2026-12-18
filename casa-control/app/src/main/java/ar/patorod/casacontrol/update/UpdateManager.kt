package ar.patorod.casacontrol.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import ar.patorod.casacontrol.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Downloading(val versionName: String, val percent: Int) : UpdateState
    data class Installing(val versionName: String) : UpdateState
    /** Falta el permiso "Instalar apps desconocidas" para CasaControl. */
    data object NeedsPermission : UpdateState
    data class Error(val message: String) : UpdateState
}

/**
 * Actualización automática desde GitHub Releases del repo público.
 *
 * Seguridad:
 *  - Solo HTTPS (el tráfico sin cifrar está bloqueado en toda la app).
 *  - Se verifica el SHA-256 publicado junto al APK antes de instalar.
 *  - Android solo acepta la actualización si está firmada con la MISMA clave que la app instalada,
 *    así que un APK de otra persona nunca reemplaza a CasaControl.
 */
class UpdateManager(context: Context) {

    private val app = context.applicationContext
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    /** Busca una versión nueva y, si la hay, la baja e instala. */
    suspend fun checkAndInstall() {
        if (_state.value is UpdateState.Checking || _state.value is UpdateState.Downloading) return
        _state.value = UpdateState.Checking
        _state.value = runCatching {
            val release = findLatest() ?: return@runCatching UpdateState.UpToDate
            if (release.versionCode <= BuildConfig.VERSION_CODE) return@runCatching UpdateState.UpToDate
            if (!app.packageManager.canRequestPackageInstalls()) return@runCatching UpdateState.NeedsPermission
            val apk = download(release)
            install(apk, release)
            UpdateState.Installing(release.versionName)
        }.getOrElse { UpdateState.Error(it.message ?: "Error desconocido") }
    }

    /** Abre el ajuste de Android para permitir que CasaControl instale sus actualizaciones. */
    fun openPermissionSettings() {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        app.startActivity(intent)
    }

    private suspend fun findLatest(): ReleaseInfo? = withContext(Dispatchers.IO) {
        val json = httpGet("https://api.github.com/repos/${BuildConfig.UPDATE_REPO}/releases?per_page=20")
        val releases = JSONArray(json)
        var best: ReleaseInfo? = null
        for (i in 0 until releases.length()) {
            val r = releases.getJSONObject(i)
            if (r.optBoolean("draft") || r.optBoolean("prerelease")) continue
            val code = ReleaseTags.versionCodeOf(r.optString("tag_name")) ?: continue
            val assets = r.optJSONArray("assets") ?: continue
            var apk: String? = null
            var sha: String? = null
            for (j in 0 until assets.length()) {
                val a = assets.getJSONObject(j)
                when (a.optString("name")) {
                    ReleaseTags.APK_ASSET -> apk = a.optString("browser_download_url")
                    ReleaseTags.SHA_ASSET -> sha = a.optString("browser_download_url")
                }
            }
            if (apk != null && sha != null && (best == null || code > best.versionCode)) {
                best = ReleaseInfo(code, r.optString("name").ifBlank { "v$code" }, apk, sha)
            }
        }
        best
    }

    private suspend fun download(release: ReleaseInfo): File = withContext(Dispatchers.IO) {
        val expected = ReleaseTags.parseSha256(httpGet(release.sha256Url))
            ?: error("La versión publicada no trae un hash válido")
        val file = File(app.cacheDir, "update.apk")
        val digest = MessageDigest.getInstance("SHA-256")
        val conn = open(release.apkUrl)
        try {
            val total = conn.contentLengthLong
            conn.inputStream.use { input ->
                file.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        digest.update(buf, 0, n)
                        done += n
                        if (total > 0) _state.value = UpdateState.Downloading(release.versionName, (done * 100 / total).toInt())
                    }
                }
            }
        } finally {
            conn.disconnect()
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        if (actual != expected) {
            file.delete()
            error("El archivo bajado no coincide con el publicado; no se instala")
        }
        file
    }

    private fun install(apk: File, release: ReleaseInfo) {
        val installer = app.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(app.packageName)
            // Desde Android 12, una app puede actualizarse a sí misma sin preguntar
            // (después de la primera vez que la instala ella misma).
            if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            apk.inputStream().use { input ->
                session.openWrite("casacontrol.apk", 0, apk.length()).use { out ->
                    input.copyTo(out)
                    session.fsync(out)
                }
            }
            val intent = Intent(app, InstallResultReceiver::class.java).putExtra(InstallResultReceiver.EXTRA_VERSION, release.versionName)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val pending = PendingIntent.getBroadcast(app, sessionId, intent, flags)
            session.commit(pending.intentSender)
        }
    }

    private fun httpGet(url: String): String {
        val conn = open(url)
        try {
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun open(url: String): HttpURLConnection {
        require(url.startsWith("https://")) { "Solo se aceptan descargas por HTTPS" }
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 30_000
        conn.instanceFollowRedirects = true
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.setRequestProperty("User-Agent", "CasaControl-updater")
        if (conn.responseCode !in 200..299) {
            val code = conn.responseCode
            conn.disconnect()
            error("GitHub respondió $code")
        }
        return conn
    }
}
