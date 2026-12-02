package com.zyven.kingofkings

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Karton levha: parmakla üstüne çizilir. Noktalar 0..1 aralığında (görünümün oranı olarak)
 * saklanır; böylece küçük ya da büyük gösterilse de aynı çizim çıkar.
 */
class SignBoard(ctx: Context) : View(ctx) {

    class Stroke(val color: Int) {
        val xs = ArrayList<Float>()
        val ys = ArrayList<Float>()
    }

    val strokes = ArrayList<Stroke>()
    var editable = true
    var color: Int = Color.parseColor("#2B1A0B")
    var onChange: (() -> Unit)? = null

    private val bmp: Bitmap = Art.get(ctx, R.drawable.prop_karton)
    private val src = Rect(0, 0, bmp.width, bmp.height)
    private val dst = RectF()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private var points = 0

    companion object {
        // Kartonun yazılabilir kısmı (görünümün oranı olarak)
        const val AL = 0.12f
        const val AT = 0.22f
        const val AR = 0.90f
        const val AB = 0.74f
        const val MAX_STROKES = 40
        const val MAX_POINTS = 3500
    }

    init {
        pen.style = Paint.Style.STROKE
        pen.strokeCap = Paint.Cap.ROUND
        pen.strokeJoin = Paint.Join.ROUND
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = (w.toFloat() * bmp.height.toFloat() / bmp.width.toFloat()).toInt()
        setMeasuredDimension(w, h)
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        dst.set(0f, 0f, w, h)
        c.drawBitmap(bmp, src, dst, paint)
        pen.strokeWidth = max(3f, w * 0.016f)
        for (s in strokes) {
            pen.color = s.color
            pen.style = Paint.Style.STROKE
            val n = s.xs.size
            if (n == 0) continue
            if (n == 1) {
                pen.style = Paint.Style.FILL
                c.drawCircle(s.xs[0] * w, s.ys[0] * h, pen.strokeWidth * 0.6f, pen)
                continue
            }
            path.reset()
            path.moveTo(s.xs[0] * w, s.ys[0] * h)
            for (i in 1 until n) {
                val px = s.xs[i - 1] * w
                val py = s.ys[i - 1] * h
                val cx = s.xs[i] * w
                val cy = s.ys[i] * h
                path.quadTo(px, py, (px + cx) / 2f, (py + cy) / 2f)
            }
            path.lineTo(s.xs[n - 1] * w, s.ys[n - 1] * h)
            c.drawPath(path, pen)
        }
    }

    private fun clampX(x: Float): Float = min(AR, max(AL, x / max(1f, width.toFloat())))
    private fun clampY(y: Float): Float = min(AB, max(AT, y / max(1f, height.toFloat())))

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (!editable) return false
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (strokes.size >= MAX_STROKES || points >= MAX_POINTS) return true
                parent?.requestDisallowInterceptTouchEvent(true)
                val s = Stroke(color)
                s.xs.add(clampX(e.x))
                s.ys.add(clampY(e.y))
                strokes.add(s)
                points++
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (strokes.isEmpty() || points >= MAX_POINTS) return true
                val s = strokes[strokes.size - 1]
                for (i in 0 until e.historySize) addPoint(s, e.getHistoricalX(i), e.getHistoricalY(i))
                addPoint(s, e.x, e.y)
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                onChange?.invoke()
                return true
            }
        }
        return true
    }

    private fun addPoint(s: Stroke, x: Float, y: Float) {
        val nx = clampX(x)
        val ny = clampY(y)
        val n = s.xs.size
        if (n > 0) {
            val dx = (nx - s.xs[n - 1]) * width
            val dy = (ny - s.ys[n - 1]) * height
            if (dx * dx + dy * dy < 9f) return
        }
        s.xs.add(nx)
        s.ys.add(ny)
        points++
    }

    fun undo() {
        if (strokes.isEmpty()) return
        val s = strokes.removeAt(strokes.size - 1)
        points -= s.xs.size
        if (points < 0) points = 0
        invalidate()
        onChange?.invoke()
    }

    fun clear() {
        strokes.clear()
        points = 0
        invalidate()
        onChange?.invoke()
    }

    /** Çizilen toplam çizgi uzunluğu (yazılabilir alanın genişliği = 1). */
    fun inkLength(): Float {
        val aw = AR - AL
        var len = 0f
        for (s in strokes) {
            for (i in 1 until s.xs.size) {
                val dx = (s.xs[i] - s.xs[i - 1]) / aw
                val dy = (s.ys[i] - s.ys[i - 1]) / aw * (bmp.height.toFloat() / bmp.width.toFloat())
                len += sqrt(dx * dx + dy * dy)
            }
        }
        return len
    }

    fun hasEnoughInk(): Boolean = strokes.isNotEmpty() && inkLength() >= 0.5f

    /**
     * Çizimin geçenleri ikna etme puanı (0..1). Çizimi "tanımaz"; emek ve netliğe bakar:
     * yeterli çizgi, karton üzerinde makul bir alan, birkaç ayrı çizgi. Üstünü karalamak puan kırar.
     */
    fun quality(): Float {
        val len = inkLength()
        val n = strokes.size
        val gx = 16
        val gy = 10
        val seen = BooleanArray(gx * gy)
        var minX = 1f
        var maxX = 0f
        var minY = 1f
        var maxY = 0f
        val aw = AR - AL
        val ah = AB - AT
        for (s in strokes) {
            for (i in s.xs.indices) {
                val ax = (s.xs[i] - AL) / aw
                val ay = (s.ys[i] - AT) / ah
                if (ax < minX) minX = ax
                if (ax > maxX) maxX = ax
                if (ay < minY) minY = ay
                if (ay > maxY) maxY = ay
                // iki nokta arasını da doldur
                if (i > 0) {
                    val px = (s.xs[i - 1] - AL) / aw
                    val py = (s.ys[i - 1] - AT) / ah
                    val steps = max(1, (max(abs(ax - px) * gx, abs(ay - py) * gy) * 2f).toInt())
                    for (k in 0..steps) {
                        val t = k.toFloat() / steps.toFloat()
                        mark(seen, gx, gy, px + (ax - px) * t, py + (ay - py) * t)
                    }
                } else {
                    mark(seen, gx, gy, ax, ay)
                }
            }
        }
        var cells = 0
        for (b in seen) if (b) cells++
        val cf = cells.toFloat() / (gx * gy).toFloat()
        val box = if (maxX > minX && maxY > minY) (maxX - minX) * (maxY - minY) else 0f

        var sc = 0.10f
        sc += 0.30f * min(1f, len / 3f)
        sc += 0.20f * min(1f, box / 0.35f)
        sc += 0.15f * (if (n in 2..8) 1f else if (n == 1) 0.5f else 0.3f)
        sc += 0.20f * (
            if (cf in 0.10f..0.45f) 1f
            else if (cf < 0.10f) cf / 0.10f
            else max(0f, 1f - (cf - 0.45f) / 0.35f)
            )
        if (cf > 0.6f) sc -= 0.30f
        if (len > 12f) sc -= 0.15f
        return if (sc < 0f) 0f else if (sc > 1f) 1f else sc
    }

    private fun mark(seen: BooleanArray, gx: Int, gy: Int, ax: Float, ay: Float) {
        val ix = min(gx - 1, max(0, (ax * gx).toInt()))
        val iy = min(gy - 1, max(0, (ay * gy).toInt()))
        seen[iy * gx + ix] = true
    }
}
