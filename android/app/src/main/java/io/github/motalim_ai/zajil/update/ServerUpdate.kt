package io.github.motalim_ai.zajil.update

import org.json.JSONObject

/**
 * نسخة جديدة من سيرفر المالك (طلبه، 2027-01-01): `latest.json` على
 * `/app/latest.json` فيه `versionCode` و`versionName` و`apk` و`sha256`،
 * والـAPK نفسه على `/app/rassala-<versionCode>.apk`.
 *
 * أي فشل — السيرفر واقف، مفيش رد، رد مش JSON، رقم إصدار مش صحيح، أو مفيش
 * sha256 — بيرجع null، و[UpdateFeed] بيجرّب GitHub بعده. عمره ما بيرمي
 * استثناء برّه، وعمره ما بيمنع التطبيق من إنه يفتح.
 */
object ServerUpdate {
    const val BASE = "https://2009.tail8bfb3b.ts.net"

    private const val LATEST = "$BASE/app/latest.json"

    /**
     * مهلة قصيرة عن المسار العادي: سيرفر مش بيرد ما يخليش فتح التطبيق
     * يستنى ٢٠ ثانية. ٣ ثواني للاتصال و٥ للقراءة، وبعدها GitHub.
     */
    private const val CONNECT_MS = 3_000
    private const val READ_MS = 5_000

    /** نسخة السيرفر: رقمها، اسمها، مكان الـAPK، وبصمة الملف. */
    data class Latest(
        val versionCode: Int,
        val versionName: String,
        val apkUrl: String,
        val sha256: String,
    )

    /** آخر نسخة على السيرفر، أو null لو مفيش إجابة تصلح. */
    fun latest(): Latest? = runCatching {
        val body = Https.bytes(LATEST, 32 * 1024, CONNECT_MS, READ_MS) ?: return null
        val json = JSONObject(body.toString(Charsets.UTF_8))
        val code = json.optInt("versionCode", 0)
        if (code <= 0) return null
        val apk = json.optString("apk", "")
        val sha = json.optString("sha256", "").lowercase()
        // الملف لازم يبقى موجود وعنده بصمة: من غيرها مفيش تحقق، ومن غير
        // تحقق مفيش تثبيت.
        if (apk.isEmpty() || sha.length != 64 || sha.any { it !in "0123456789abcdef" }) return null
        Latest(
            versionCode = code,
            versionName = json.optString("versionName", ""),
            apkUrl = if (apk.startsWith("http")) apk else "$BASE$apk",
            sha256 = sha,
        )
    }.getOrNull()
}
