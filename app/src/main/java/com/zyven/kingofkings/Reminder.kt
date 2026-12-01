package com.zyven.kingofkings

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

private const val CHANNEL = "kasa"

/** Oyun kapalıyken gönderilen hatırlatma bildirimleri. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getIntExtra("kind", 0)
        val titles = arrayOf("Kasan doldu!", "Kapıcı seni bekliyor!", "Günlük görevler yenilendi!")
        val texts = arrayOf(
            arrayOf(
                "Çalışanların 2 saatlik kazancı birikti. Gel ve topla.",
                "Kasa ağzına kadar dolu! Gel, paraları topla."
            ),
            arrayOf(
                "Merdivenler kirli, postalar yığıldı. Apartman sensiz olmuyor!",
                "Kapıcı kapıda nöbet tutuyor. Gel, kazancını al!",
                "Çalışanlar işini bitirdi, yeni emirlerini bekliyor."
            ),
            arrayOf(
                "Bugünün görevleri seni bekliyor. Ödülleri kaçırma!",
                "Yeni günün, yeni görevler. Terfi yolunda bir adım daha."
            )
        )
        val k = if (kind in 0..2) kind else 0
        val pick = texts[k][(System.currentTimeMillis() % texts[k].size).toInt()]

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Hatırlatmalar", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(context, CHANNEL) else Notification.Builder(context)
        b.setSmallIcon(R.drawable.ic_stat)
            .setContentTitle(titles[k])
            .setContentText(pick)
            .setContentIntent(open)
            .setAutoCancel(true)
        nm.notify(k + 1, b.build())
    }
}

object Reminder {
    private fun pending(ctx: Context, kind: Int): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, 10 + kind, Intent(ctx, ReminderReceiver::class.java).putExtra("kind", kind),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    /** Gece 00:00-08:00 arasına denk gelirse sabah 09:00'a kaydırır. */
    private fun avoidNight(t: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = t
        if (cal.get(Calendar.HOUR_OF_DAY) < 8) {
            cal.set(Calendar.HOUR_OF_DAY, 9)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
        }
        return cal.timeInMillis
    }

    /** Oyundan çıkınca: 2 saat sonra kasa dolu, 6 saat sonra "kapıcı bekliyor", 24 saat sonra günlük görevler. */
    fun scheduleAll(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = System.currentTimeMillis()
        val delays = longArrayOf(2L * 3600_000L, 6L * 3600_000L, 24L * 3600_000L)
        for (k in delays.indices) {
            am.set(AlarmManager.RTC, avoidNight(now + delays[k]), pending(ctx, k))
        }
    }

    fun cancelAll(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        for (k in 0..2) {
            am.cancel(pending(ctx, k))
            nm.cancel(k + 1)
        }
    }
}
