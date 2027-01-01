package io.github.motalim_ai.zajil.ui

import androidx.annotation.RawRes
import io.github.motalim_ai.zajil.R

/**
 * تذكيرات التطبيق (طلب المستخدم، 2027-01-01): كارت صغير أثناء التحميل،
 * وتذكير دوري بالصلاة على النبي. كل مقطع صوتي معاه **نصه بالحرف** — لو
 * المستخدم غيّر الصوت، النص يتغيّر معاه (قاعدته الصريحة).
 *
 * المقاطع في `res/raw` (Opus 24k، صوت المستخدم نفسه)، والـCI بيفكّها من
 * `android/app/artwork/voices` قبل البناء.
 */
enum class DownloadVoice(val id: String, @RawRes val sound: Int, val text: String) {
    WAITING(
        "WAITING",
        R.raw.dhikr_waiting,
        "ما دام مستني… استغل الوقت واستغفر",
    ),
    WAIT_A_BIT(
        "WAIT_A_BIT",
        R.raw.dhikr_dl_1,
        "طالما بتحمّل… استنى شوية، واستغفر ربنا في الوقت ده",
    ),
    STILL_LOADING(
        "STILL_LOADING",
        R.raw.dhikr_dl_2,
        "لسه بتحمّل… خدها فرصة واستغفر",
    ),
    USE_THE_WAIT(
        "USE_THE_WAIT",
        R.raw.dhikr_dl_3,
        "استغل وقت الانتظار… واستغفر ربنا",
    ),
    FREE_TIME(
        "FREE_TIME",
        R.raw.dhikr_dl_4,
        "استغل الوقت الفاضي ده… واستغفر ربنا فيه",
    ),
    TIME_IS_FREE(
        "TIME_IS_FREE",
        R.raw.dhikr_dl_5,
        "الوقت ده فاضي… استغفر ربنا فيه واستفيد بيه",
    );

    companion object {
        /** الافتراضي اللي اختاره المستخدم بنفسه. */
        val DEFAULT = WAITING

        fun fromId(id: String?): DownloadVoice =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: DEFAULT
    }
}

/** أصوات الصلاة على النبي — أربع نسخ، والمستخدم يختار واحدة. */
enum class SalahVoice(val id: String, @RawRes val sound: Int, val text: String) {
    SALI(
        "SALI",
        R.raw.dhikr_salah_1,
        "صلّي على النبي ﷺ",
    ),
    ALLAHUMMA(
        "ALLAHUMMA",
        R.raw.dhikr_salah_2,
        "اللهم صلّي وسلّم على نبينا محمد",
    ),
    SALI_ALLAHUMMA(
        "SALI_ALLAHUMMA",
        R.raw.dhikr_salah_3,
        "صلّي على النبي… اللهم صلّي عليه وسلّم",
    ),
    AALI_MUHAMMAD(
        "AALI_MUHAMMAD",
        R.raw.dhikr_salah_4,
        "اللهم صلّي على محمد وعلى آل محمد",
    );

    companion object {
        /** افتراضي مؤقت لحد ما المستخدم يختار. */
        val DEFAULT = SALI

        fun fromId(id: String?): SalahVoice =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: DEFAULT
    }
}

/** فواصل التذكير الدوري بالدقائق؛ 0 = مقفول. */
val SALAH_INTERVALS = listOf(0, 30, 60, 120, 180)

/** كل قد إيه الكارت يفضل ظاهر، وقد إيه يستنى قبل اللي بعده. */
const val DHIKR_SHOW_MS = 10_000L
const val DHIKR_GAP_MS = 30_000L
