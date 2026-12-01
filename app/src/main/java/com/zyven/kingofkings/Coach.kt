package com.zyven.kingofkings

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.MotionEvent
import android.view.View
import kotlin.math.sin

/**
 * Öğretici perdesi: ekranı karartır, sadece hedef düğmeyi parlak bırakır ve yanında açıklama gösterir.
 * Hedefin üstündeki dokunuşlar alttaki düğmeye geçer, diğer yerlere dokunmak engellenir.
 */
class CoachView(ctx: Context) : View(ctx) {
    private val hole = RectF()
    private val tmp = RectF()
    private var hasTarget = false
    private var text = ""
    private val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG)
    private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tp = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val arrow = Path()
    private val bubble = BevelDrawable(ctx, FrameStyle.GOLD, 14f, false, 4f)

    init {
        dimPaint.color = Color.argb(200, 6, 2, 4)
        ring.style = Paint.Style.STROKE
        ring.strokeWidth = ctx.dpf(3.5f)
        arrowPaint.style = Paint.Style.FILL
        arrowPaint.color = Color.parseColor("#FFD66E")
        tp.color = Color.parseColor("#2A1604")
        tp.typeface = Typeface.DEFAULT_BOLD
        tp.textSize = ctx.dpf(16f)
        visibility = View.GONE
    }

    /** Hedefi (bu görünümün koordinatlarında) göster; null ise gizle. */
    fun show(target: RectF?, msg: String) {
        if (target == null) {
            if (hasTarget || visibility != View.GONE) {
                hasTarget = false
                visibility = View.GONE
            }
            return
        }
        hole.set(target)
        text = msg
        hasTarget = true
        if (visibility != View.VISIBLE) visibility = View.VISIBLE
        invalidate()
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (!hasTarget) return false
        val pad = context.dpf(6f)
        tmp.set(hole.left - pad, hole.top - pad, hole.right + pad, hole.bottom + pad)
        return !tmp.contains(e.x, e.y)
    }

    override fun onDraw(c: Canvas) {
        if (!hasTarget) return
        val w = width.toFloat()
        val h = height.toFloat()
        val k = 0.5f + 0.5f * sin(System.nanoTime() / 2.2e8f)
        val grow = context.dpf(4f) + context.dpf(4f) * k
        tmp.set(hole.left - grow, hole.top - grow, hole.right + grow, hole.bottom + grow)
        val r = context.dpf(14f)

        // karartma (hedef yeri açık)
        path.reset()
        path.fillType = Path.FillType.EVEN_ODD
        path.addRect(0f, 0f, w, h, Path.Direction.CW)
        path.addRoundRect(tmp, r, r, Path.Direction.CW)
        c.drawPath(path, dimPaint)

        // parlayan çerçeve
        ring.color = Color.argb((140 + 115 * k).toInt(), 255, 214, 110)
        c.drawRoundRect(tmp, r, r, ring)

        // açıklama balonu
        val bw = minOf(w - context.dpf(32f), context.dpf(300f))
        val inner = (bw - context.dpf(28f)).toInt()
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, inner)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, 1.1f)
            .build()
        val bh = layout.height + context.dpf(28f) + context.dpf(4f)
        val gap = context.dpf(30f)
        val above = tmp.centerY() > h * 0.5f
        val top = if (above) tmp.top - gap - bh else tmp.bottom + gap
        var left = tmp.centerX() - bw / 2f
        val margin = context.dpf(16f)
        if (left < margin) left = margin
        if (left + bw > w - margin) left = w - margin - bw

        bubble.setBounds(left.toInt(), top.toInt(), (left + bw).toInt(), (top + bh).toInt())
        bubble.draw(c)
        c.save()
        c.translate(left + context.dpf(14f), top + context.dpf(12f))
        layout.draw(c)
        c.restore()

        // ok: balondan hedefe
        val ax = tmp.centerX().coerceIn(left + context.dpf(24f), left + bw - context.dpf(24f))
        val aw = context.dpf(12f)
        val bob = context.dpf(4f) * k
        arrow.reset()
        if (above) {
            val y0 = top + bh - context.dpf(4f)
            arrow.moveTo(ax - aw, y0)
            arrow.lineTo(ax + aw, y0)
            arrow.lineTo(ax, y0 + context.dpf(16f) + bob)
        } else {
            val y0 = top
            arrow.moveTo(ax - aw, y0)
            arrow.lineTo(ax + aw, y0)
            arrow.lineTo(ax, y0 - context.dpf(16f) - bob)
        }
        arrow.close()
        c.drawPath(arrow, arrowPaint)

        postInvalidateOnAnimation()
    }
}
