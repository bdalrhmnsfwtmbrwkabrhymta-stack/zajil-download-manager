package io.github.motalim_ai.zajil.downloads

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.motalim_ai.zajil.R
import io.github.motalim_ai.zajil.downloads
import io.github.motalim_ai.zajil.ui.SalahVoice

/**
 * إشعار «صلّي على النبي» (طلب المستخدم، 2027-01-01): نص واحد بس، من غير أي
 * صوت غصب عن المستخدم — الضغط عليه بيفتح التطبيق.
 *
 * لو الإشعارات مش مسموحة (أندرويد ١٣ وفوق) ما بيحصلش حاجة خالص: مفيش أي
 * طلب إذن من هنا.
 */
class SalahReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runCatching {
            val prefs = context.downloads.prefs.prefs.value
            if (!prefs.salahReminders || prefs.salahIntervalMinutes <= 0) return
            val text = SalahVoice.fromId(prefs.salahVoice).text
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                manager.createNotificationChannel(
                    NotificationChannel(CHANNEL, "تذكير", NotificationManager.IMPORTANCE_LOW),
                )
            }
            val open = PendingIntent.getActivity(
                context,
                0,
                context.packageManager.getLaunchIntentForPackage(context.packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or
                    (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0),
            )
            val notification = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_zajil)
                .setContentTitle(text)
                .setContentText("اضغط لفتح رسالة")
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(open)
                .build()
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    private companion object {
        const val CHANNEL = "salah"
        const val NOTIFICATION_ID = 4_301
    }
}
