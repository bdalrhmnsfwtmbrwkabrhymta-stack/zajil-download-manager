package io.github.motalim_ai.zajil.ui

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.motalim_ai.zajil.R

/**
 * خطوط التطبيق (طلب المالك، 2027-01-01): نفس قايمة «متعلم» بالظبط، **من غير
 * «كوفي»** لأنه اتشال من متعلم لإنه مش مقروء. الخط الافتراضي هو خط رسالة نفسه
 * (IBM Plex Sans Arabic) اللي التطبيق متبني عليه من الأول.
 *
 * الخطوط في الـAPK (رخصة OFL 1.1)، مش بتتحمّل من النت.
 */
enum class AppFontChoice(val id: String) {
    /** خط التطبيق نفسه — الافتراضي. */
    PLEX("PLEX"),

    /** الإسكندرية — خط متعلم الأصلي. */
    ALEXANDRIA("ALEXANDRIA"),

    /** القاهرة. */
    CAIRO("CAIRO"),

    /** نسخ — للقراءة الطويلة. */
    NASKH("NASKH"),

    /** خط جهاز المستخدم زي ما هو. */
    DEVICE("DEVICE");

    companion object {
        fun fromId(id: String?): AppFontChoice =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: PLEX
    }
}

private val Alexandria = FontFamily(
    Font(R.font.alexandria_regular, FontWeight.Normal),
    Font(R.font.alexandria_bold, FontWeight.Bold),
)

private val Cairo = FontFamily(
    Font(R.font.cairo_regular, FontWeight.Normal),
    Font(R.font.cairo_bold, FontWeight.Bold),
)

private val Naskh = FontFamily(
    Font(R.font.noto_naskh_regular, FontWeight.Normal),
    Font(R.font.noto_naskh_bold, FontWeight.Bold),
)

/** الخط اللي بيتكتب بيه كل نص في التطبيق. */
fun familyFor(choice: AppFontChoice): FontFamily = when (choice) {
    AppFontChoice.PLEX -> Plex
    AppFontChoice.ALEXANDRIA -> Alexandria
    AppFontChoice.CAIRO -> Cairo
    AppFontChoice.NASKH -> Naskh
    AppFontChoice.DEVICE -> FontFamily.Default
}

/**
 * الخط الحالي — بيقراه [ZText] في كل نص، فالتغيير في الإعدادات بيوصل لكل
 * الشاشات فورًا من غير إعادة تشغيل.
 */
val LocalAppFont = compositionLocalOf { Plex }
