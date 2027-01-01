package io.github.motalim_ai.zajil.update

import java.io.File
import org.json.JSONObject

/**
 * GitHub Releases — the **fallback** source for «رسالة»'s own update (owner's
 * request, 2027-01-01): [ServerUpdate] is asked first, and this is read only
 * when the server does not answer. Nothing here ever holds the app's screen;
 * [UpdateFeed] turns what it finds into an offer the user can decline.
 *
 * No network, no release, no APK: null, and the app opens as usual.
 */
object ReleaseUpdate {
    private const val RELEASES_API =
        "https://api.github.com/repos/bdalrhmnsfwtmbrwkabrhymta-stack/zajil-download-manager/releases/latest"

    /** A newer release the app can install: its version and its APK's address. */
    data class Latest(
        val versionCode: Int,
        val versionName: String,
        val apkUrl: String,
        /** بصمة الـAPK من ملاحظات الإصدار، لو مكتوبة (sha256=…). */
        val sha256: String? = null,
        /** حجم ملف الـAPK بالبايت من قائمة الأصول. */
        val size: Long = 0L,
    )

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
        var apkSize = 0L
        // الـrelease أولًا (طلب المالك، 2027-01-01): الإصدار الواحد فيه
        // rassala-debug.apk وrassala-release.apk، و«أول ملف APK» كان بيطلع
        // الـdebug — موقّع بمفتاح تاني ونفس الباكدج بلا لاحقة، فأندرويد
        // كان بيرفض التثبيت فوق نسخة الإصدار. التحديث لازم يكون نسخة الإصدار.
        var fallback = ""
        var fallbackSize = 0L
        for (i in 0 until assets.length()) {
            val url = assets.optJSONObject(i)?.optString("browser_download_url", "") ?: ""
            if (!url.endsWith(".apk")) continue
            if (url.contains("release", ignoreCase = true)) {
                apk = url
                apkSize = assets.optJSONObject(i)?.optLong("size", 0L) ?: 0L
                break
            }
            if (fallback.isEmpty()) {
                fallback = url
                fallbackSize = assets.optJSONObject(i)?.optLong("size", 0L) ?: 0L
            }
        }
        if (apk.isEmpty()) {
            apk = fallback
            apkSize = fallbackSize
        }
        if (apk.isEmpty()) return null
        val sha = Regex("sha256\\s*=\\s*([0-9a-fA-F]{64})").find(notes)?.groupValues?.get(1)?.lowercase()
        Latest(code, name, apk, sha, apkSize)
    }.getOrNull()

    /** Writes the release's APK to [target]; the file when it arrived whole, else null. */
    fun download(latest: Latest, target: File): File? = runCatching {
        val sha = Https.toFile(latest.apkUrl, target, 512L * 1024 * 1024)
        if (sha == null || !target.exists() || target.length() < 1024) null else target
    }.getOrNull()
}
