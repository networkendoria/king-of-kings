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
 * Şans Çarkı: 8 eşit dilim, biri "geçici bonus" (×2 kazanç, süreli), diğerleri ₺ çarpanı.
 * Ekonomiyi bozmamak için ödül miktarı oyunun o anki gelirine göre ölçeklenir (gelir ne kadar
 * yüksekse çark ödülü de o kadar büyür).
 */
object WheelGame {
    class Seg(val mult: Double, val label: String, val boostSec: Double = 0.0)

    val segments: List<Seg> = listOf(
        Seg(0.5, "×0,5"),
        Seg(1.0, "×1"),
        Seg(1.5, "×1,5"),
        Seg(1.0, "×1"),
        Seg(0.0, "★×2", boostSec = 60.0),
        Seg(1.0, "×1"),
        Seg(2.0, "×2"),
        Seg(3.0, "×3")
    )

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
        val sweep = 360f / n

        rect.set(cx - rad, cy - rad, cx + rad, cy + rad)
        p.style = Paint.Style.FILL
        for (i in 0 until n) {
            p.color = if (i % 2 == 0) Pal.CRIMSON_TOP else Pal.CRIMSON_BOTTOM
            c.drawArc(rect, i * sweep - 90f, sweep, true, p)
        }

        // dilim ayraçları
        p.style = Paint.Style.STROKE
        p.strokeWidth = context.dpf(1.3f)
        p.color = Pal.GOLD_LIGHT
        for (i in 0 until n) {
            val a = Math.toRadians((i * sweep - 90f).toDouble())
            c.drawLine(cx, cy, cx + rad * cos(a).toFloat(), cy + rad * sin(a).toFloat(), p)
        }
        // dış çember
        p.strokeWidth = context.dpf(3f)
        c.drawCircle(cx, cy, rad, p)

        // etiketler
        tp.textSize = context.dpf(12f)
        tp.color = Color.parseColor("#FFF3D0")
        for (i in 0 until n) {
            val mid = Math.toRadians((i * sweep + sweep / 2f - 90f).toDouble())
            val tx = cx + rad * 0.62f * cos(mid).toFloat()
            val ty = cy + rad * 0.62f * sin(mid).toFloat()
            c.save()
            c.rotate(i * sweep + sweep / 2f, tx, ty)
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
