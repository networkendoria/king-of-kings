package com.zyven.kingofkings

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs

/**
 * Saat koruması. Telefonun saatini değiştirerek hile yapmayı zorlaştırır.
 *  1) Aynı açılışta (telefon yeniden başlamadan) geçen süre, telefon saatine değil "açılıştan beri geçen süre"
 *     sayacına bakılır; bu sayaç saat ayarından etkilenmez. Açılış, iki ayrı bilgiyle (açılış sayısı + açılış kimliği) izlenir.
 *  2) Telefon yeniden başlamışsa gerçek saat internetten alınır. İki ayrı siteden gelen saat birbirini tutmalıdır.
 *     Telefon saati gerçek saatten 5 dk'dan fazla farklıysa o sefer çevrimdışı kazanç verilmez.
 *  3) İnternet yoksa: en fazla 30 dk kazanç verilir ve doğrulanmamış toplam kredi 1 saatle sınırlıdır
 *     (internetle doğrulanana kadar tekrar tekrar yeniden başlatarak biriktirilemez).
 *  4) Doğrulanamayan durumda güvenilir saat yeniden başlatma başına en fazla 1 saat ilerler.
 */
object TimeGuard {
    const val SKEW_MS = 5L * 60_000L
    const val AGREE_MS = 2L * 60_000L
    const val NO_NET_CAP_SEC = 1800.0
    const val UNVER_TOTAL_SEC = 3600.0
    const val UNVER_ADVANCE_MS = 3600_000L

    // Bu çalıştırmada internetten alınan gerçek saat (süreç boyunca geçerli)
    @Volatile private var srvWall = 0L
    @Volatile private var srvEl = 0L

    fun bootCount(ctx: Context): Int =
        try {
            Settings.Global.getInt(ctx.contentResolver, "boot_count", -1)
        } catch (e: Exception) {
            -1
        }

    /** Her açılışta değişen kimlik; okunamazsa 0. */
    fun bootId(): Int =
        try {
            val s = java.io.File("/proc/sys/kernel/random/boot_id").readText().trim()
            if (s.isEmpty()) 0 else s.hashCode()
        } catch (e: Throwable) {
            0
        }

    fun isSameBoot(ctx: Context, s: SaveData): Boolean = sameBoot(ctx, s)

    private fun sameBoot(ctx: Context, s: SaveData): Boolean {
        if (s.tElapsed <= 0L) return false
        if (SystemClock.elapsedRealtime() < s.tElapsed) return false
        if (bootCount(ctx) != s.tBoot) return false
        val id = bootId()
        if (id != s.tBootId) return false
        return true
    }

    /** Güvenilir "şimdi" (ms). Saat ayarıyla oynanmış olsa bile ileri/geri sıçramaz. */
    fun now(ctx: Context, s: SaveData): Long {
        val el = SystemClock.elapsedRealtime()
        if (srvWall > 0L) return srvWall + (el - srvEl)
        if (sameBoot(ctx, s) && s.lastSeen > 0L) return s.lastSeen + (el - s.tElapsed)
        val wall = System.currentTimeMillis()
        if (s.lastSeen <= 0L) return wall
        // Doğrulanmamış yeniden başlatma: güvenilir saat en fazla 1 saat ilerler, geri gitmez
        val d = wall - s.lastSeen
        val adv = if (d < 0L) 0L else if (d > UNVER_ADVANCE_MS) UNVER_ADVANCE_MS else d
        return s.lastSeen + adv
    }

    /** Kayıt anında çağrılır: güvenilir zamanı ve açılış bilgisini kayda yazar. */
    fun stamp(ctx: Context, s: SaveData) {
        val t = now(ctx, s)
        s.lastSeen = t
        s.tElapsed = SystemClock.elapsedRealtime()
        s.tBoot = bootCount(ctx)
        s.tBootId = bootId()
    }

    private fun fetchOne(u: String): Long {
        var c: HttpURLConnection? = null
        try {
            c = URL(u).openConnection() as HttpURLConnection
            c.requestMethod = "HEAD"
            c.connectTimeout = 3000
            c.readTimeout = 3000
            c.useCaches = false
            c.responseCode
            return c.date
        } catch (e: Exception) {
            return 0L
        } finally {
            try {
                c?.disconnect()
            } catch (e: Exception) {
            }
        }
    }

    /**
     * İnternetten gerçek saati alır (bloklar; arka plan iş parçacığında çağır).
     * İki site de cevap verirse biri diğerinden 2 dk'dan fazla farklıysa güvenilmez sayılır (0 döner).
     */
    fun fetchServerTime(): Long {
        val a = fetchOne("https://www.google.com/generate_204")
        val b = fetchOne("https://api.github.com")
        if (a > 0L && b > 0L) {
            return if (abs(a - b) <= AGREE_MS) (a + b) / 2L else 0L
        }
        return if (a > 0L) a else b
    }

    fun setAnchor(serverMs: Long) {
        srvWall = serverMs
        srvEl = SystemClock.elapsedRealtime()
    }

    /**
     * seconds: verilecek çevrimdışı süre. skew: saat uyuşmazlığı. unverified: bu süre internetle doğrulanmadı.
     */
    class Result(val seconds: Double, val skew: Boolean, val unverified: Boolean)

    /**
     * Oyundan ayrıldığımız andan beri geçen güvenilir süreyi hesaplar.
     * serverMs: internetten alınan saat (0 = alınamadı). Yalnızca yeniden başlatma durumunda kullanılır.
     */
    fun offline(ctx: Context, s: SaveData, serverMs: Long): Result {
        val seen = s.lastSeen
        if (seen <= 0L) return Result(0.0, false, false)
        if (sameBoot(ctx, s)) {
            val sec = (SystemClock.elapsedRealtime() - s.tElapsed) / 1000.0
            return Result(if (sec < 0.0) 0.0 else sec, false, false)
        }
        val phone = System.currentTimeMillis()
        if (serverMs > 0L) {
            if (abs(serverMs - phone) > SKEW_MS) return Result(0.0, true, false)
            val sec = (serverMs - seen) / 1000.0
            return Result(if (sec < 0.0) 0.0 else sec, false, false)
        }
        var sec = (phone - seen) / 1000.0
        if (sec < 0.0) return Result(0.0, false, true)
        if (sec > NO_NET_CAP_SEC) sec = NO_NET_CAP_SEC
        val left = UNVER_TOTAL_SEC - s.tUnver
        if (left <= 0.0) return Result(0.0, false, true)
        if (sec > left) sec = left
        return Result(sec, false, true)
    }
}
