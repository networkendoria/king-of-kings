package com.zyven.kingofkings

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Şans Çarkı: dilim boyutu ödülle ters orantılı (büyük ödül = küçük, nadir dilim; küçük ödül = büyük,
 * sık dilim). Görünen dilim büyüklüğü, kazanma ihtimaliyle birebir aynıdır (ne görürsen o kadar şansın var).
 * Ekonomiyi bozmamak için ödül miktarı oyunun o anki gelirine göre ölçeklenir.
 */
object WheelGame {
    class Seg(val mult: Double, val label: String, val weight: Float, val boostSec: Double = 0.0)

    val segments: List<Seg> = listOf(
        Seg(0.5, "×0,5", 5f),
        Seg(1.0, "×1", 5f),
        Seg(1.0, "×1", 4f),
        Seg(1.5, "×1,5", 3f),
        Seg(2.0, "×2", 2f),
        Seg(0.0, "★×2", 1.5f, boostSec = 60.0),
        Seg(3.0, "×3", 1f)
    )

    private val totalWeight: Float = segments.sumOf { it.weight.toDouble() }.toFloat()

    /** Her dilimin derecesi (ödülle ters orantılı: büyük ödül → küçük dilim → düşük ihtimal). */
    fun sweeps(): FloatArray = FloatArray(segments.size) { segments[it].weight / totalWeight * 360f }

    /** Her dilimin başlangıç derecesi (üstten, saat yönünde), sweeps() ile aynı sırada. */
    fun starts(): FloatArray {
        val sw = sweeps()
        val st = FloatArray(sw.size)
        var acc = 0f
        for (i in sw.indices) {
            st[i] = acc
            acc += sw[i]
        }
        return st
    }

    /** Görünen dilim büyüklüğüyle birebir orantılı rastgele seçim. */
    fun pickIndex(): Int {
        var r = Math.random().toFloat() * totalWeight
        for (i in segments.indices) {
            r -= segments[i].weight
            if (r <= 0f) return i
        }
        return segments.size - 1
    }

    /** Gelire göre ölçeklenen taban ödül (çok erken oyunda bile boş kalmasın diye sabit bir alt sınır var). */
    fun baseAmount(g: Game): Double = 40.0 + g.incomePerSec() * 15.0
}

/** Şans Çarkının kendisi: kodla çizilir, View.rotation ile döndürülür. */
class WheelView(ctx: Context) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    init {
        tp.typeface = Fonts.cinzel(ctx)
        tp.isFakeBoldText = true
        tp.textAlign = Paint.Align.CENTER
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val cx = w / 2f
        val cy = h / 2f
        val rad = min(w, h) / 2f - context.dpf(5f)
        val segs = WheelGame.segments
        val n = segs.size
        val sw = WheelGame.sweeps()
        val st = WheelGame.starts()

        rect.set(cx - rad, cy - rad, cx + rad, cy + rad)
        p.style = Paint.Style.FILL
        for (i in 0 until n) {
            p.color = if (i % 2 == 0) Pal.CRIMSON_TOP else Pal.CRIMSON_BOTTOM
            c.drawArc(rect, st[i] - 90f, sw[i], true, p)
        }

        // dilim ayraçları
        p.style = Paint.Style.STROKE
        p.strokeWidth = context.dpf(1.3f)
        p.color = Pal.GOLD_LIGHT
        for (i in 0 until n) {
            val a = Math.toRadians((st[i] - 90f).toDouble())
            c.drawLine(cx, cy, cx + rad * cos(a).toFloat(), cy + rad * sin(a).toFloat(), p)
        }
        // dış çember
        p.strokeWidth = context.dpf(3f)
        c.drawCircle(cx, cy, rad, p)

        // etiketler (her zaman dik okunur; alt yarıda 180° düzeltme uygulanır)
        tp.color = Color.parseColor("#FFF3D0")
        for (i in 0 until n) {
            val mid = st[i] + sw[i] / 2f
            tp.textSize = context.dpf(if (sw[i] < 28f) 9f else 12f)
            val rad0 = Math.toRadians((mid - 90f).toDouble())
            val tx = cx + rad * 0.62f * cos(rad0).toFloat()
            val ty = cy + rad * 0.62f * sin(rad0).toFloat()
            val normMid = ((mid % 360f) + 360f) % 360f
            var textRot = mid
            if (normMid > 90f && normMid < 270f) textRot += 180f
            c.save()
            c.rotate(textRot, tx, ty)
            c.drawText(segs[i].label, tx, ty + tp.textSize * 0.34f, tp)
            c.restore()
        }

        // merkez madalyon
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#12050A")
        c.drawCircle(cx, cy, rad * 0.15f, p)
        p.style = Paint.Style.STROKE
        p.color = Pal.GOLD_LIGHT
        p.strokeWidth = context.dpf(2f)
        c.drawCircle(cx, cy, rad * 0.15f, p)
    }
}
