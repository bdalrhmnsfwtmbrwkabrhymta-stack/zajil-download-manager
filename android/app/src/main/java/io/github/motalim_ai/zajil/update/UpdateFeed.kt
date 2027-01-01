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
        /** حجم الملف بالبايت من قائمة الإصدارات، لو معروف: بيقول «التحميل ما كمّلش» بدقة. */
        val size: Long? = null,
    )

    /**
     * أحدث نسخة أحدث من [installedCode]، أو null لو مفيش.
     * السيرفر اللي بيرد بنسخة قديمة أو مساوية ما بيمنعش السؤال لـGitHub.
     */
    fun latest(installedCode: Int): Offer? {
        // السيرفر بس (قرار المالك، 2027-01-01): GitHub اتشال من مسار
        // التحديث خالص — أي مسار عام معناه إن الـAPK مكشوف. السيرفر مش
        // متاح = مفيش عرض تحديث، والتطبيق بيفتح عادي من غير أي رسالة.
        val server = ServerUpdate.latest() ?: return null
        if (server.versionCode <= installedCode) return null
        return Offer(server.versionCode, server.versionName, server.apkUrl, server.sha256)
    }

    /**
     * ينزّل الـAPK ويتحقق من بصمته قبل أي تثبيت. بصمة مش مطابقة أو ملف
     * ناقص = الملف بيتشال والنتيجة null — مفيش تثبيت لملف مش متحقَّق منه.
     */
    /** سبب فشل التحديث، بلغة المستخدم — رسالة واحدة لكل حالة بدل «خطأ» المبهمة. */
    enum class Reason { Download, NotApk, WrongApp, NotNewer, Install }

    /** نتيجة تنزيل التحديث: الملف الجاهز، أو السبب الحقيقي للفشل. */
    sealed interface Outcome {
        data class Ready(val file: File) : Outcome
        data class Failed(val reason: Reason) : Outcome
    }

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

    /** مثل [download] لكن بيرجّع السبب لما يفشل، عشان الرسالة تقول الحقيقة. */
    fun fetch(offer: Offer, target: File): Outcome {
        val sha = runCatching { Https.toFile(offer.apkUrl, target, 512L * 1024 * 1024) }.getOrNull()
        if (sha == null || !target.exists() || target.length() < 1024) {
            target.delete()
            return Outcome.Failed(Reason.Download)
        }
        // الحجم المتوقع من قائمة الإصدارات: أي فرق = التحميل ما كمّلش.
        if (offer.size != null && offer.size > 0 && target.length() != offer.size) {
            target.delete()
            return Outcome.Failed(Reason.Download)
        }
        if (offer.sha256 != null && !sha.equals(offer.sha256, ignoreCase = true)) {
            target.delete()
            return Outcome.Failed(Reason.Download)
        }
        return Outcome.Ready(target)
    }
}
