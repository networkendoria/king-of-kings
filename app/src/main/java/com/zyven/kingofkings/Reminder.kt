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

/** Oyun kapalıyken gönderilen hatırlatma bildirimleri (karakterin ağzından, abartısız). */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Lang.load(context)
        val kind = intent.getIntExtra("kind", 0)
        val who = context.getSharedPreferences("kk_settings", Context.MODE_PRIVATE).getString("char", "Kapıcı") ?: "Kapıcı"
        val titles = arrayOf(
            T(who) + T(" sıkıldı"),
            T(who) + T(" seni bekliyor!"),
            T("Çalışanların seni özledi"),
            T(who) + T(" seni özledi"),
            T("Çalışanların seni bekliyor"),
            T("Günlük görevler yenilendi!")
        )
        val texts = arrayOf(
            when (who) {
                "Çöpçü" -> arrayOf(
                    T("Sokak sessiz, kutular bekliyor. Bir uğrar mısın?"),
                    T("Çuvalım boş kaldı. Gel, yeni emirlerin var mı?")
                )
                "Pazar Esnafı" -> arrayOf(
                    T("Tezgâh hazır ama müşteri bekliyor. Bir uğrar mısın?"),
                    T("Teraziyi kurdum, emir bekliyorum. Gel bir bak.")
                )
                "Köy Muhtarı" -> arrayOf(
                    T("Çaylar soğudu, köylü dilekçesini bekliyor. Bir uğrar mısın?"),
                    T("Meydan sakin, mühür masada. Gel, yeni emirlerin var mı?")
                )
                else -> arrayOf(
                    T("Süpürgeyi elime aldım ama emir bekliyorum. Bir uğrar mısın?"),
                    T("Merdivenler kendi kendine süpürülmüyor. Gel, yeni emirlerin var mı?")
                )
            },
            arrayOf(
                T("Biriken kazancın hazır. Gel, bir bakalım."),
                T("Çalışanlar mola verdi, yeni emirlerini bekliyor.")
            ),
            arrayOf(
                T("Biraz oldu, işler seni bekliyor. Gel, bir bak."),
                T("Biriken kazancını almaya gel.")
            ),
            arrayOf(
                T("Biraz uzun oldu. Terfiye yaklaşıyorsun, bir uğra!"),
                T("Hikâye seni bekliyor. Kaldığın yerden devam edelim.")
            ),
            arrayOf(
                T("Dün başladığın iş yarım kaldı. Gel, kazancını gör."),
                T("Bugün de çalıştık. Gel, kazancını gör.")
            ),
            arrayOf(
                T("Bugünün görevleri seni bekliyor. Ödülleri kaçırma!"),
                T("Yeni gün, yeni görevler. Terfi yolunda bir adım daha.")
            )
        )
        val k = if (kind in 0..5) kind else 0
        val pick = texts[k][(System.currentTimeMillis() % texts[k].size).toInt()]

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, T("Hatırlatmalar"), NotificationManager.IMPORTANCE_DEFAULT)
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
        // Hep aynı numara: yeni bildirim eskisinin yerine geçer, bildirim çekmecesi dolmaz.
        nm.notify(1, b.build())
    }
}

object Reminder {
    private fun pending(ctx: Context, kind: Int): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, 10 + kind, Intent(ctx, ReminderReceiver::class.java).putExtra("kind", kind),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    private const val COUNT = 6

    /** Sessiz saat: 22:00 - 09:00. */
    private fun inQuiet(t: Long): Boolean {
        val cal = Calendar.getInstance()
        cal.timeInMillis = t
        val h = cal.get(Calendar.HOUR_OF_DAY)
        return h >= 22 || h < 9
    }

    private fun morning(t: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = t
        if (cal.get(Calendar.HOUR_OF_DAY) >= 22) cal.add(Calendar.DAY_OF_YEAR, 1)
        cal.set(Calendar.HOUR_OF_DAY, 9)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        return cal.timeInMillis
    }

    /**
     * Oyundan çıkınca sırayla: 20 dk, 1 sa, 2 sa, 4 sa, 8 sa, 24 sa sonra.
     * Sessiz saate (22:00-09:00) denk gelenler atlanır; sadece ilki sabah 09:00'a kaydırılır.
     */
    fun scheduleAll(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = System.currentTimeMillis()
        val delays = longArrayOf(20L * 60_000L, 3600_000L, 2L * 3600_000L, 4L * 3600_000L, 8L * 3600_000L, 24L * 3600_000L)
        var shifted = false
        for (k in delays.indices) {
            var at = now + delays[k]
            if (inQuiet(at)) {
                if (shifted) continue
                shifted = true
                at = morning(at)
            }
            am.set(AlarmManager.RTC, at, pending(ctx, k))
        }
    }

    fun cancelAll(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        for (k in 0 until COUNT) am.cancel(pending(ctx, k))
        nm.cancel(1)
    }
}
