package io.github.motalim_ai.zajil.update

import java.io.File
import org.json.JSONObject

/**
 * «رسالة»'s own update check, as the owner described it (2027-01-01): the
 * server's notice is only a trigger to look, and the version number is the
 * source of truth. GitHub Releases is what the app reads, so a notice can
 * never shut the app on its own.
 *
 * The app's screen waits only when all of these hold: a newer version is
 * confirmed, its APK is actually there to download, and it is newer than the
 * version the user was already asked for. No network, no release, no APK —
 * the app opens as usual.
 */
object ReleaseUpdate {
    /**
     * The owner's server, once he has one: a JSON body with `"update": true`
     * asks the app to check now. Empty means there is no server yet, and the
     * app checks by itself (once a day, as the update card does).
     */
    const val SIGNAL_URL = ""

    private const val RELEASES_API =
        "https://api.github.com/repos/bdalrhmnsfwtmbrwkabrhymta-stack/zajil-download-manager/releases/latest"

    /** A newer release the app can install: its version and its APK's address. */
    data class Latest(val versionCode: Int, val versionName: String, val apkUrl: String)

    /**
     * The newest release, or null when there is nothing to read: offline, a
     * 404, notes without a version code, or no APK among the assets.
     */
    fun latest(): Latest? = runCatching {
        val body = Https.bytes(RELEASES_API, 512 * 1024) ?: return null
        val json = JSONObject(body.toString(Charsets.UTF_8))
        val notes = json.optString("body", "")
        val code = Regex("versionCode\\s*=\\s*(\\d+)").find(notes)
            ?.groupValues?.get(1)?.toIntOrNull() ?: return null
        val name = Regex("versionName\\s*=\\s*(\\S+)").find(notes)?.groupValues?.get(1) ?: ""
        val assets = json.optJSONArray("assets") ?: return null
        var apk = ""
        for (i in 0 until assets.length()) {
            val url = assets.optJSONObject(i)?.optString("browser_download_url", "") ?: ""
            if (url.endsWith(".apk")) {
                apk = url
                break
            }
        }
        if (apk.isEmpty()) return null
        Latest(code, name, apk)
    }.getOrNull()

    /** True only when the owner's server says to look; no server or no answer is a no. */
    fun signalled(): Boolean = runCatching {
        if (SIGNAL_URL.isEmpty()) return false
        val body = Https.bytes(SIGNAL_URL, 8 * 1024) ?: return false
        JSONObject(body.toString(Charsets.UTF_8)).optBoolean("update", false)
    }.getOrDefault(false)

    /**
     * The release that should hold the app's screen: newer than [installedCode]
     * and newer than [lastSeen] (so a version the user was already asked for
     * never asks twice). Null for everything else.
     */
    fun blocking(installedCode: Int, lastSeen: Int): Latest? {
        val newest = latest() ?: return null
        if (newest.versionCode <= installedCode) return null
        if (newest.versionCode <= lastSeen) return null
        return newest
    }

    /** Writes the release's APK to [target]; the file when it arrived whole, else null. */
    fun download(latest: Latest, target: File): File? = runCatching {
        val sha = Https.toFile(latest.apkUrl, target, 512L * 1024 * 1024)
        if (sha == null || !target.exists() || target.length() < 1024) null else target
    }.getOrNull()
}
