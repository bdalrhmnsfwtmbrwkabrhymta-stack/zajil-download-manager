package io.github.motalim_ai.zajil.update

import java.io.File

/**
 * من فين التطبيق يعرف إن فيه نسخة جديدة (طلب المالك، 2027-01-01):
 * **السيرفر الأول**، ولو ما ردّش أو ردّ حاجة مش صالحة → **GitHub**، ولو
 * الاتنين فشلوا → null. مفيش استثناء بيطلع من هنا، ومفيش حالة بتمنع
 * التطبيق من إنه يفتح: العرض كله اختياري والمستخدم بيرفضه بزرار.
 */
object UpdateFeed {
    /** نسخة أحدث جاهزة للتنزيل: من السيرفر أو من GitHub. */
    data class Offer(
        val versionCode: Int,
        val versionName: String,
        val apkUrl: String,
        /** بصمة الملف؛ موجودة دايمًا من السيرفر، وممكن تغيب من GitHub. */
        val sha256: String?,
    )

    /**
     * أحدث نسخة أحدث من [installedCode]، أو null لو مفيش.
     * السيرفر اللي بيرد بنسخة قديمة أو مساوية ما بيمنعش السؤال لـGitHub.
     */
    fun latest(installedCode: Int): Offer? {
        ServerUpdate.latest()?.let { server ->
            if (server.versionCode > installedCode) {
                return Offer(server.versionCode, server.versionName, server.apkUrl, server.sha256)
            }
        }
        val github = ReleaseUpdate.latest() ?: return null
        if (github.versionCode <= installedCode) return null
        return Offer(github.versionCode, github.versionName, github.apkUrl, github.sha256)
    }

    /**
     * ينزّل الـAPK ويتحقق من بصمته قبل أي تثبيت. بصمة مش مطابقة أو ملف
     * ناقص = الملف بيتشال والنتيجة null — مفيش تثبيت لملف مش متحقَّق منه.
     */
    fun download(offer: Offer, target: File): File? = runCatching {
        val sha = Https.toFile(offer.apkUrl, target, 512L * 1024 * 1024) ?: return null
        if (target.length() < 1024) {
            target.delete()
            return null
        }
        if (offer.sha256 != null && !sha.equals(offer.sha256, ignoreCase = true)) {
            target.delete()
            return null
        }
        target
    }.getOrElse {
        target.delete()
        null
    }
}
