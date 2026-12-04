package com.zyven.kingofkings

import android.content.Context
import android.view.accessibility.AccessibilityManager
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * Otomatik tıklayıcı tespiti. Sadece insan elinin yapamayacağı dokunuş örüntülerini yakalar:
 *  A) son 24 dokunuş neredeyse aynı noktada ve aralıkları neredeyse birebir eşit,
 *  B) son 24 dokunuş saniyede 14'ten hızlı (tek parmakla sürdürülemez),
 *  C) dokunuş gönderebilen bir erişilebilirlik hizmeti açıkken, son 24 dokunuş saniyede 6'dan hızlı ve çok düzenli.
 * Normal oyuncu (hızlı da olsa) bu örüntülere girmez.
 */
class TapGuard(private val ctx: Context) {
    private val n = 24
    private val ts = LongArray(n)
    private val xs = FloatArray(n)
    private val ys = FloatArray(n)
    private var cnt = 0
    private var head = 0
    private var gestureSvc = false
    private var svcChecked = 0L

    /** Bir dokunuşu kaydeder. Otomatik tıklama örüntüsü varsa true döner. */
    fun record(timeMs: Long, x: Float, y: Float): Boolean {
        ts[head] = timeMs
        xs[head] = x
        ys[head] = y
        head = (head + 1) % n
        if (cnt < n) cnt++
        if (cnt < n) return false

        // en eskiden en yeniye sırayla
        val first = head
        var sum = 0.0
        val gaps = DoubleArray(n - 1)
        for (i in 0 until n - 1) {
            val a = (first + i) % n
            val b = (first + i + 1) % n
            val g = (ts[b] - ts[a]).toDouble()
            gaps[i] = g
            sum += g
        }
        val mean = sum / (n - 1)
        if (mean > 400.0) return false // yavaş dokunuş: ilgisiz
        var v = 0.0
        for (g in gaps) v += (g - mean) * (g - mean)
        val sd = sqrt(v / (n - 1))

        var spread = 0f
        val fx = xs[first]
        val fy = ys[first]
        for (i in 1 until n) {
            val k = (first + i) % n
            val d = hypot(xs[k] - fx, ys[k] - fy)
            if (d > spread) spread = d
        }
        val px = ctx.resources.displayMetrics.density

        if (spread <= 3f * px && sd < 12.0) return true      // A
        if (mean < 70.0) return true                          // B
        if (mean < 160.0 && sd < 40.0 && hasGestureService()) return true // C
        return false
    }

    fun reset() {
        cnt = 0
        head = 0
    }

    private fun hasGestureService(): Boolean {
        val now = System.currentTimeMillis()
        if (now - svcChecked < 5000L) return gestureSvc
        svcChecked = now
        gestureSvc = try {
            val am = ctx.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
            var found = false
            for (s in am.getEnabledAccessibilityServiceList(0xFFFFFFFF.toInt())) {
                // 0x20 = CAPABILITY_CAN_PERFORM_GESTURES
                if ((s.capabilities and 0x20) != 0) found = true
            }
            found
        } catch (e: Throwable) {
            false
        }
        return gestureSvc
    }
}
