package com.zyven.kingofkings

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs

/**
 * Saat koruması. Telefonun saatini değiştirerek hile yapmayı zorlaştırır.
 *  - Aynı açılışta (yeniden başlatma yok) geçen süre, telefon saatine değil "açılıştan beri geçen süre" sayacına bakılır.
 *    Bu sayaç saat ayarından etkilenmez.
 *  - Telefon yeniden başlatıldıysa internetten gerçek saat alınır; fark 5 dakikadan büyükse çevrimdışı kazanç verilmez.
 *  - İnternet yoksa yeniden başlatma sonrası en fazla 30 dakikalık çevrimdışı kazanç verilir.
 */
object TimeGuard {
    const val SKEW_MS = 5L * 60_000L
    const val NO_NET_CAP_SEC = 1800.0

    // Bu çalıştırmada internetten alınan gerçek saat (süreç boyunca geçerli)
    @Volatile private var srvWall = 0L
    @Volatile private var srvEl = 0L

    fun bootCount(ctx: Context): Int =
        try {
            Settings.Global.getInt(ctx.contentResolver, "boot_count", -1)
        } catch (e: Exception) {
            -1
        }

    private fun sameBoot(ctx: Context, s: SaveData): Boolean {
        if (s.tElapsed <= 0L) return false
        val el = SystemClock.elapsedRealtime()
        if (el < s.tElapsed) return false
        val b = bootCount(ctx)
        return b == s.tBoot
    }

    /** Güvenilir "şimdi" (ms). Saat ayarıyla oynanmış olsa bile ileri/geri sıçramaz. */
    fun now(ctx: Context, s: SaveData): Long {
        val el = SystemClock.elapsedRealtime()
        if (srvWall > 0L) return srvWall + (el - srvEl)
        if (sameBoot(ctx, s) && s.lastSeen > 0L) return s.lastSeen + (el - s.tElapsed)
        return System.currentTimeMillis()
    }

    /** Kayıt anında çağrılır: güvenilir zamanı ve açılış bilgisini kayda yazar. */
    fun stamp(ctx: Context, s: SaveData) {
        val t = now(ctx, s)
        s.lastSeen = t
        s.tElapsed = SystemClock.elapsedRealtime()
        s.tBoot = bootCount(ctx)
    }

    /** İnternetten gerçek saati alır (bloklar; arka plan iş parçacığında çağır). Alınamazsa 0. */
    fun fetchServerTime(): Long {
        val urls = arrayOf("https://www.google.com/generate_204", "https://api.github.com")
        for (u in urls) {
            var c: HttpURLConnection? = null
            try {
                c = URL(u).openConnection() as HttpURLConnection
                c.requestMethod = "HEAD"
                c.connectTimeout = 3000
                c.readTimeout = 3000
                c.useCaches = false
                c.responseCode
                val d = c.date
                if (d > 0L) return d
            } catch (e: Exception) {
                // sıradaki adresi dene
            } finally {
                try {
                    c?.disconnect()
                } catch (e: Exception) {
                }
            }
        }
        return 0L
    }

    fun setAnchor(serverMs: Long) {
        srvWall = serverMs
        srvEl = SystemClock.elapsedRealtime()
    }

    class Result(val seconds: Double, val skew: Boolean)

    /**
     * Oyundan ayrıldığımız andan beri geçen güvenilir süreyi hesaplar.
     * serverMs: internetten alınan saat (0 = alınamadı). Yalnızca yeniden başlatma durumunda kullanılır.
     */
    fun offline(ctx: Context, s: SaveData, serverMs: Long): Result {
        val seen = s.lastSeen
        if (seen <= 0L) return Result(0.0, false)
        if (sameBoot(ctx, s)) {
            val sec = (SystemClock.elapsedRealtime() - s.tElapsed) / 1000.0
            return Result(if (sec < 0.0) 0.0 else sec, false)
        }
        val phone = System.currentTimeMillis()
        if (serverMs > 0L) {
            if (abs(serverMs - phone) > SKEW_MS) return Result(0.0, true)
            val sec = (serverMs - seen) / 1000.0
            return Result(if (sec < 0.0) 0.0 else sec, false)
        }
        val sec = (phone - seen) / 1000.0
        if (sec < 0.0) return Result(0.0, false)
        return Result(if (sec > NO_NET_CAP_SEC) NO_NET_CAP_SEC else sec, false)
    }
}
