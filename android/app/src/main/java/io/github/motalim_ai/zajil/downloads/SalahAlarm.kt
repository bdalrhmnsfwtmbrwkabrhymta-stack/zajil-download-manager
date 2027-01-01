package io.github.motalim_ai.zajil.downloads

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * التذكير الدوري بالصلاة على النبي (طلب المستخدم، 2027-01-01): منبّه متكرر
 * كل الفاصل اللي اختاره، بيصحّي [SalahReceiver] اللي بيبعت إشعار واحد بس
 * في المرة — مفيش تكرار ولا تراكم.
 *
 * بيتعاد ضبطه كل مرة التطبيق يفتح، فلو المستخدم غيّر الفاصل أو قفل الميزة
 * بيتظبط على طول. الفاصل 0 = مقفول.
 */
object SalahAlarm {
    private const val REQUEST = 4_301

    fun schedule(context: Context, minutes: Int) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = PendingIntent.getBroadcast(
            context,
            REQUEST,
            Intent(context, SalahReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0),
        )
        // أول ما يتقفل، بنلغي أي حاجة متظبطة.
        if (minutes <= 0) {
            manager.cancel(pending)
            return
        }
        val every = minutes * 60_000L
        manager.setInexactRepeating(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + every, every, pending)
    }
}
