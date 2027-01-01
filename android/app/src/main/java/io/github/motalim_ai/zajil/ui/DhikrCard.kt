package io.github.motalim_ai.zajil.ui

import android.content.Context
import android.media.AudioManager
import android.media.MediaPlayer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.motalim_ai.zajil.downloads.Prefs
import kotlinx.coroutines.delay

/**
 * كارت التذكير أثناء التحميل (طلب المستخدم، 2027-01-01): يظهر عشر ثواني،
 * يختفي، وبعد نصف دقيقة يظهر اللي بعده — بتبديل ناعم. النص هو نص المقطع
 * المختار بالحرف، والصوت بيتقال مع ظهوره.
 *
 * كارت للقراءة بس: مفيش زرار جواه، وما بيغطّي أي زرار — بيقف في مساره جوه
 * الصفحة تحت الكارت الأزرق مباشرة.
 */
@Composable
fun DhikrWhileDownloading(prefs: Prefs, active: Boolean) {
    if (!prefs.dhikrWhileDownloading) return
    val context = LocalContext.current
    val voice = DownloadVoice.fromId(prefs.downloadVoice)
    var visible by remember(active) { mutableStateOf(false) }
    var turn by remember { mutableIntStateOf(0) }

    // الدورة: تظهر → تفضل DHIKR_SHOW_MS → تختفي → بعد DHIKR_GAP_MS تظهر تاني.
    LaunchedEffect(active) {
        if (!active) {
            visible = false
            return@LaunchedEffect
        }
        while (true) {
            turn++
            visible = true
            playDhikr(context, voice.sound)
            delay(DHIKR_SHOW_MS)
            visible = false
            delay(DHIKR_GAP_MS)
        }
    }

    val c = Z.colors
    AnimatedVisibility(
        visible = visible && active,
        enter = fadeIn() + slideInVertically { it / 3 },
        exit = fadeOut() + slideOutVertically { it / 3 },
        modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp),
    ) {
        val top = if (c.dark) Color(0xFF0F5132) else Color(0xFFD8F3E3)
        val bottom = if (c.dark) Color(0xFF123B2B) else Color(0xFFF3FBF6)
        val ink = if (c.dark) Color(0xFFF4FBF6) else Color(0xFF0F5132)
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(top, bottom)))
                .padding(horizontal = 22.dp, vertical = 20.dp),
        ) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // أيقونة رفيعة، مش كرتونية.
                ZIcon(LineIcon.Star, ink.copy(alpha = 0.75f), 20.dp)
                // خط النسخ مباشرة: النص الديني بخط أهدى من خط الواجهة، وما
                // بياخدش خط التطبيق المختار (ده للواجهة).
                Text(
                    voice.text,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        fontFamily = familyFor(AppFontChoice.NASKH),
                        fontSize = 23.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ink,
                        lineHeight = 34.sp,
                    ),
                )
            }
        }
    }
}

/**
 * يشغّل المقطع، إلا لو الموبايل أو التطبيق في وضع صامت: ساعتها النص يظهر
 * لوحده زي ما طلب المستخدم — ممنوع الصوت يشتغل غصب عنه.
 */
internal fun playDhikr(context: Context, resId: Int) {
    runCatching {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        if (audio.getStreamVolume(AudioManager.STREAM_MUSIC) == 0) return
        MediaPlayer.create(context, resId)?.apply {
            setVolume(0.7f, 0.7f)
            setOnCompletionListener { it.release() }
            start()
        }
    }
}
