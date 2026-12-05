package com.zyven.kingofkings

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.TextView

/**
 * Kraliyet görsel kiti (bordo-siyah-altın). Hepsi kodla çizilir; mevcut BevelDrawable/UiButton'a dokunmaz.
 * Köşe rengi (accent) ileride rütbeye göre değiştirilebilir.
 */

/** Büyük panel: bordo degrade, katmanlı altın kenar, dört köşede altın köşebent. */
class RoyalPanel(private val ctx: Context, private val accent: Int = Pal.GOLD_LIGHT) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val r = RectF()
    private val path = Path()
    private var a = 255

    override fun draw(c: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return
        val l = b.left.toFloat()
        val t = b.top.toFloat()
        val rt = b.right.toFloat()
        val bt = b.bottom.toFloat()
        val rad = ctx.dpf(14f)

        p.style = Paint.Style.FILL
        p.shader = LinearGradient(0f, t, 0f, bt, Pal.PANEL_TOP, Pal.PANEL_BOTTOM, Shader.TileMode.CLAMP)
        p.alpha = a
        r.set(l, t, rt, bt)
        c.drawRoundRect(r, rad, rad, p)
        p.shader = null

        p.style = Paint.Style.STROKE
        // dış koyu çizgi
        p.strokeWidth = ctx.dpf(1f)
        p.color = Color.parseColor("#0B0306")
        r.set(l + 0.5f, t + 0.5f, rt - 0.5f, bt - 0.5f)
        c.drawRoundRect(r, rad, rad, p)
        // altın iç çizgi
        val d1 = ctx.dpf(2.5f)
        p.strokeWidth = ctx.dpf(2f)
        p.color = Color.parseColor("#7A5316")
        r.set(l + d1, t + d1, rt - d1, bt - d1)
        c.drawRoundRect(r, rad - d1, rad - d1, p)
        // koyu ara çizgi
        val d2 = ctx.dpf(4.5f)
        p.strokeWidth = ctx.dpf(1f)
        p.color = Color.parseColor("#14060B")
        r.set(l + d2, t + d2, rt - d2, bt - d2)
        c.drawRoundRect(r, rad - d2, rad - d2, p)
        // soluk altın ince çizgi
        val d3 = ctx.dpf(5.5f)
        p.color = Color.argb(100, 185, 138, 46)
        r.set(l + d3, t + d3, rt - d3, bt - d3)
        c.drawRoundRect(r, rad - d3, rad - d3, p)

        // köşebentler
        val inset = ctx.dpf(7.5f)
        val len = ctx.dpf(13f)
        p.strokeWidth = ctx.dpf(2f)
        p.strokeCap = Paint.Cap.ROUND
        p.strokeJoin = Paint.Join.ROUND
        p.color = accent
        corner(c, l + inset, t + inset, len, 1f, 1f)
        corner(c, rt - inset, t + inset, len, -1f, 1f)
        corner(c, l + inset, bt - inset, len, 1f, -1f)
        corner(c, rt - inset, bt - inset, len, -1f, -1f)
        // üst ve alt orta süs (küçük elmas)
        val mx = (l + rt) / 2f
        diamond(c, mx, t + inset, ctx.dpf(3.2f))
        diamond(c, mx, bt - inset, ctx.dpf(3.2f))
        p.style = Paint.Style.FILL
        p.strokeCap = Paint.Cap.BUTT
    }

    private fun corner(c: Canvas, x: Float, y: Float, len: Float, sx: Float, sy: Float) {
        path.reset()
        path.moveTo(x + sx * len, y)
        path.lineTo(x, y)
        path.lineTo(x, y + sy * len)
        c.drawPath(path, p)
    }

    private fun diamond(c: Canvas, x: Float, y: Float, s: Float) {
        path.reset()
        path.moveTo(x, y - s)
        path.lineTo(x + s, y)
        path.lineTo(x, y + s)
        path.lineTo(x - s, y)
        path.close()
        p.style = Paint.Style.FILL
        c.drawPath(path, p)
        p.style = Paint.Style.STROKE
    }

    override fun setAlpha(alpha: Int) {
        a = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {}

    @Suppress("OVERRIDE_DEPRECATION")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** Küçük kart: bordo degrade, ince altın iç çizgi, alt kalınlık. */
class RoyalCard(private val ctx: Context) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val r = RectF()
    private var a = 255

    override fun draw(c: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return
        val depth = ctx.dpf(3f)
        val rad = ctx.dpf(12f)
        val l = b.left.toFloat()
        val rt = b.right.toFloat()
        val t = b.top.toFloat()
        val bt = b.bottom.toFloat() - depth

        p.style = Paint.Style.FILL
        p.shader = null
        p.color = Color.parseColor("#0B0306")
        p.alpha = a
        r.set(l, t + depth, rt, b.bottom.toFloat())
        c.drawRoundRect(r, rad, rad, p)

        p.shader = LinearGradient(0f, t, 0f, bt, Pal.CARD_TOP, Pal.CARD_BOTTOM, Shader.TileMode.CLAMP)
        p.alpha = a
        r.set(l, t, rt, bt)
        c.drawRoundRect(r, rad, rad, p)
        p.shader = null

        p.style = Paint.Style.STROKE
        p.strokeWidth = ctx.dpf(1f)
        p.color = Color.argb(153, 185, 138, 46)
        r.set(l + 1.5f, t + 1.5f, rt - 1.5f, bt - 1.5f)
        c.drawRoundRect(r, rad - 1.5f, rad - 1.5f, p)
        p.style = Paint.Style.FILL
    }

    override fun setAlpha(alpha: Int) {
        a = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {}

    @Suppress("OVERRIDE_DEPRECATION")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** Düğme yüzü: açıkken bordo-kızıl + altın kenar, pasifken gri-kahve. Basılınca aşağı iner. */
class RoyalFace(private val ctx: Context) : Drawable() {
    var on = true
        set(v) {
            if (v != field) {
                field = v
                invalidateSelf()
            }
        }
    private var pressed = false
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val r = RectF()
    private var a = 255

    override fun draw(c: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return
        val depth = ctx.dpf(3f)
        val rad = ctx.dpf(11f)
        val off = if (pressed) depth * 0.7f else 0f
        val l = b.left.toFloat()
        val rt = b.right.toFloat()
        val t = b.top.toFloat() + off
        val bt = b.bottom.toFloat() - depth + off

        p.style = Paint.Style.FILL
        p.shader = null
        p.color = if (on) Color.parseColor("#2A0508") else Color.parseColor("#140D10")
        p.alpha = a
        r.set(l, b.top.toFloat() + depth, rt, b.bottom.toFloat())
        c.drawRoundRect(r, rad, rad, p)

        val top = if (on) Pal.CRIMSON_TOP else Color.parseColor("#4A3A40")
        val bot = if (on) Pal.CRIMSON_BOTTOM else Color.parseColor("#2C2226")
        p.shader = LinearGradient(0f, t, 0f, bt, top, bot, Shader.TileMode.CLAMP)
        p.alpha = a
        r.set(l, t, rt, bt)
        c.drawRoundRect(r, rad, rad, p)
        p.shader = null

        // üst parlama
        p.shader = LinearGradient(
            0f, t, 0f, t + (bt - t) * 0.5f,
            Color.argb(if (on) 70 else 30, 255, 255, 255), Color.argb(0, 255, 255, 255), Shader.TileMode.CLAMP
        )
        r.set(l + 2f, t + 2f, rt - 2f, t + (bt - t) * 0.5f)
        c.drawRoundRect(r, rad - 2f, rad - 2f, p)
        p.shader = null

        p.style = Paint.Style.STROKE
        p.strokeWidth = ctx.dpf(1.4f)
        p.color = if (on) Pal.GOLD_LIGHT else Color.parseColor("#6D5B61")
        r.set(l + 0.7f, t + 0.7f, rt - 0.7f, bt - 0.7f)
        c.drawRoundRect(r, rad, rad, p)
        p.style = Paint.Style.FILL
    }

    override fun isStateful(): Boolean = true

    override fun onStateChange(state: IntArray): Boolean {
        var pr = false
        for (s in state) if (s == android.R.attr.state_pressed) pr = true
        if (pr != pressed) {
            pressed = pr
            invalidateSelf()
            return true
        }
        return false
    }

    override fun setAlpha(alpha: Int) {
        a = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {}

    @Suppress("OVERRIDE_DEPRECATION")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** Kraliyet düğmesi. set(üst yazı, alt yazı) ile içerik; applyOn ile açık/pasif görünüm. */
class RoyalButton(ctx: Context, label: String = "") : TextView(ctx) {
    private val face = RoyalFace(ctx)
    private var top = ""
    private var bottom: String? = null
    private var isOn = true

    init {
        gravity = Gravity.CENTER
        typeface = Fonts.cinzel(ctx)
        paint.isFakeBoldText = true
        textSize = 13f
        background = face
        isClickable = true
        setPadding(ctx.dpi(10), ctx.dpi(6), ctx.dpi(10), ctx.dpi(6) + ctx.dpi(3))
        set(label, null)
    }

    fun set(topText: String, bottomText: String? = null) {
        if (topText == top && bottomText == bottom && text.isNotEmpty()) return
        top = topText
        bottom = bottomText
        render()
    }

    fun applyOn(on: Boolean) {
        if (on == isOn && face.on == on) return
        isOn = on
        face.on = on
        render()
    }

    private fun render() {
        val main = if (isOn) Color.parseColor("#FFF3D0") else Color.parseColor("#A8979C")
        val sb = SpannableStringBuilder(top)
        sb.setSpan(ForegroundColorSpan(main), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        val bt = bottom
        if (bt != null && bt.isNotEmpty()) {
            val start = sb.length + 1
            sb.append("\n").append(bt)
            val col = if (isOn) Pal.GOLD_LIGHT else Color.parseColor("#A8979C")
            sb.setSpan(ForegroundColorSpan(col), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(StyleSpan(Typeface.BOLD), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(RelativeSizeSpan(0.92f), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        text = sb
    }

    override fun performClick(): Boolean {
        Sfx.play(Sfx.CLICK, 0.5f, 1f)
        return super.performClick()
    }
}

/** Yuvarlak madalyon (altın halka) ve içinde sayı. */
class Medallion(ctx: Context) : View(ctx) {
    var value: String = "0"
        set(v) {
            if (v != field) {
                field = v
                invalidate()
            }
        }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        tp.typeface = Fonts.cinzel(ctx)
        tp.isFakeBoldText = true
        tp.textAlign = Paint.Align.CENTER
        tp.color = Pal.GOLD_LIGHT
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f) return
        val cx = w / 2f
        val cy = h / 2f
        val rad = (if (w < h) w else h) / 2f - context.dpf(1f)

        p.style = Paint.Style.FILL
        p.color = Pal.GOLD_DARK
        c.drawCircle(cx, cy, rad, p)
        p.color = Color.parseColor("#14060B")
        c.drawCircle(cx, cy, rad - context.dpf(1.2f), p)
        p.color = Pal.GOLD_LIGHT
        c.drawCircle(cx, cy, rad - context.dpf(2.6f), p)
        p.shader = RadialGradient(
            cx, cy - rad * 0.2f, rad,
            Color.parseColor("#4A1A2B"), Color.parseColor("#1B0710"), Shader.TileMode.CLAMP
        )
        c.drawCircle(cx, cy, rad - context.dpf(4.2f), p)
        p.shader = null

        val n = value.length
        val sp = if (n <= 2) 17f else if (n == 3) 14f else 11.5f
        tp.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, resources.displayMetrics)
        val fm = tp.fontMetrics
        c.drawText(value, cx, cy - (fm.ascent + fm.descent) / 2f, tp)
    }
}

/** İlerleme çubuğu: koyu oluk, ince çizgi, altın dolgu. */
class RoyalBar(ctx: Context) : View(ctx) {
    var progress = 0f
        set(v) {
            val x = if (v < 0f) 0f else if (v > 1f) 1f else v
            if (x != field) {
                field = x
                invalidate()
            }
        }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val r = RectF()

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val rad = h / 2f
        p.style = Paint.Style.FILL
        p.shader = null
        p.color = Color.parseColor("#12050A")
        r.set(0f, 0f, w, h)
        c.drawRoundRect(r, rad, rad, p)
        val inset = context.dpf(1.2f)
        val fw = (w - inset * 2f) * progress
        if (fw > 0f) {
            val ih = h - inset * 2f
            r.set(inset, inset, inset + (if (fw < ih) ih else fw), h - inset)
            p.shader = LinearGradient(
                0f, inset, 0f, h - inset,
                Color.parseColor("#FFE08A"), Color.parseColor("#D18A12"), Shader.TileMode.CLAMP
            )
            c.drawRoundRect(r, rad - inset, rad - inset, p)
            p.shader = null
        }
        p.style = Paint.Style.STROKE
        p.strokeWidth = context.dpf(1f)
        p.color = Color.parseColor("#000000")
        r.set(0.5f, 0.5f, w - 0.5f, h - 0.5f)
        c.drawRoundRect(r, rad, rad, p)
        p.style = Paint.Style.FILL
    }
}

/** Sığana kadar küçülen tek satır yazı (uzun iş adları için). */
class FitText(ctx: Context, private val maxSp: Float, private val minSp: Float) : TextView(ctx) {
    init {
        maxLines = 1
        setSingleLine(true)
        ellipsize = android.text.TextUtils.TruncateAt.END
        setTextSize(TypedValue.COMPLEX_UNIT_SP, maxSp)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val avail = MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight
        if (avail > 0 && text.isNotEmpty()) {
            val dm = resources.displayMetrics
            val tmp = Paint(paint)
            var s = maxSp
            tmp.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, s, dm)
            while (s > minSp && tmp.measureText(text.toString()) > avail) {
                s -= 0.5f
                tmp.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, s, dm)
            }
            if (Math.abs(textSize - tmp.textSize) > 0.4f) setTextSize(TypedValue.COMPLEX_UNIT_PX, tmp.textSize)
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }
}

/** Ana başlık: Cinzel Decorative, altın, hafif gölge. */
fun royalTitle(ctx: Context, text: String, sizeSp: Float): TextView {
    val t = TextView(ctx)
    t.text = text
    t.typeface = Fonts.deco(ctx)
    t.textSize = sizeSp
    t.setTextColor(Pal.GOLD_LIGHT)
    t.setShadowLayer(ctx.dpf(2f), 0f, ctx.dpf(1.5f), Color.parseColor("#AA000000"))
    return t
}
