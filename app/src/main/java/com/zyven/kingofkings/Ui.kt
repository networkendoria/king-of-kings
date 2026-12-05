package com.zyven.kingofkings

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.sin

/** Renkler */
object Pal {
    val BG = Color.parseColor("#1B0A10")
    val GOLD = Color.parseColor("#F2B632")
    val TEXT = Color.parseColor("#F5E9DA")
    val SUB = Color.parseColor("#C0A59E")
    val RED = Color.parseColor("#FF6B6B")
    val GREEN = Color.parseColor("#8CDCA0")
    val INK = Color.parseColor("#3A2410")

    // Kraliyet teması (Royal.kt)
    val GOLD_LIGHT = Color.parseColor("#FFD66E")
    val GOLD_DARK = Color.parseColor("#8A5A12")
    val PANEL_TOP = Color.parseColor("#2E0F1B")
    val PANEL_BOTTOM = Color.parseColor("#1A0710")
    val CARD_TOP = Color.parseColor("#3A1523")
    val CARD_BOTTOM = Color.parseColor("#220B14")
    val CRIMSON_TOP = Color.parseColor("#9A2236")
    val CRIMSON_BOTTOM = Color.parseColor("#5B0F1C")
    val GAIN = Color.parseColor("#8CDCA0")
}

fun Context.dpf(v: Float): Float = v * resources.displayMetrics.density
fun Context.dpi(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

/** Bir çerçeve/düğme görünümü: üst yüz rengi, alt yüz rengi, parlak kenar, koyu kalınlık, perçin rengi, yazı rengi. */
class FrameStyle(
    val faceTop: Int,
    val faceBottom: Int,
    val rimLight: Int,
    val rimDark: Int,
    val stud: Int,
    val text: Int
) {
    companion object {
        private fun c(s: String): Int = Color.parseColor(s)

        val GOLD = FrameStyle(c("#FFD66E"), c("#D79A22"), c("#FFF3C2"), c("#6B3F0A"), c("#FFF3C2"), c("#2A1604"))
        val GOOD = FrameStyle(c("#58C877"), c("#25823F"), c("#C4F7D0"), c("#0C3A1B"), c("#C4F7D0"), c("#FFFFFF"))
        val DISABLED = FrameStyle(c("#5E4C52"), c("#3C2F34"), c("#8F7C82"), c("#1F171A"), c("#8F7C82"), c("#BBA9AD"))
        val WINE = FrameStyle(c("#4B1C2C"), c("#2C0F1A"), c("#C98B1E"), c("#12050A"), c("#F0C77A"), c("#F5E9DA"))
        val CARD = FrameStyle(c("#5A2536"), c("#3A1523"), c("#9B6A2A"), c("#14060B"), c("#F0C77A"), c("#F5E9DA"))
        val BRONZE = FrameStyle(c("#7A4D26"), c("#44270F"), c("#E2AE62"), c("#1B0E06"), c("#F6D08A"), c("#FBEFD9"))
        val BRONZE_CARD = FrameStyle(c("#8D5B2E"), c("#5A3416"), c("#E9BB78"), c("#24130A"), c("#F6D08A"), c("#FBEFD9"))
        val PARCH = FrameStyle(c("#F2E0B9"), c("#D8BC87"), c("#FFF8E2"), c("#6B4A22"), c("#8B5E2B"), c("#3A2410"))
        val PARCH_CARD = FrameStyle(c("#FFF5DA"), c("#EBD7A6"), c("#FFFFFF"), c("#8B6A38"), c("#B08A4A"), c("#3A2410"))
        val SLATE = FrameStyle(c("#33415A"), c("#1B2436"), c("#8197BA"), c("#0A0E16"), c("#B3C5E0"), c("#EAF0FA"))
        val ALERT = FrameStyle(c("#4A1414"), c("#2B0A0A"), c("#E0693A"), c("#0E0303"), c("#F6B08A"), c("#FFEDE4"))
        val ALERT_PLATE = FrameStyle(c("#E24B3B"), c("#A31F1A"), c("#FFC2B2"), c("#4A0B08"), c("#FFC2B2"), c("#FFFFFF"))
        val SLATE_CARD = FrameStyle(c("#3C4B67"), c("#222C42"), c("#8EA3C6"), c("#0B101A"), c("#B3C5E0"), c("#EAF0FA"))
    }
}

/** Yarı 3 boyutlu görünüm: kalın alt kenar, degrade yüz, parlama, kenar çizgisi, isteğe bağlı perçinler. */
class BevelDrawable(
    private val ctx: Context,
    private var style: FrameStyle,
    private val radiusDp: Float,
    private val studs: Boolean,
    private val depthDp: Float
) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val rect2 = RectF()
    private var pressed = false
    private var a = 255
    private var faceShader: LinearGradient? = null
    private var glossShader: LinearGradient? = null
    private var lastTop = -1f
    private var lastBottom = -1f
    private var lastStyle: FrameStyle? = null

    fun setStyle(s: FrameStyle) {
        if (s !== style) {
            style = s
            invalidateSelf()
        }
    }

    override fun draw(c: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return
        val d = ctx.dpf(depthDp)
        val r = ctx.dpf(radiusDp)
        val off = if (pressed) d * 0.7f else 0f
        val left = b.left.toFloat()
        val right = b.right.toFloat()

        // kalınlık (alt kenar)
        rect.set(left, b.top.toFloat() + d, right, b.bottom.toFloat())
        p.shader = null
        p.style = Paint.Style.FILL
        p.color = style.rimDark
        p.alpha = a
        c.drawRoundRect(rect, r, r, p)

        // yüz
        val top = b.top.toFloat() + off
        val bottom = b.bottom.toFloat() - d + off
        rect.set(left, top, right, bottom)
        if (faceShader == null || lastTop != top || lastBottom != bottom || lastStyle !== style) {
            faceShader = LinearGradient(0f, top, 0f, bottom, style.faceTop, style.faceBottom, Shader.TileMode.CLAMP)
            val gl = top + (bottom - top) * 0.5f
            glossShader = LinearGradient(
                0f, top, 0f, gl,
                Color.argb(95, 255, 255, 255), Color.argb(0, 255, 255, 255), Shader.TileMode.CLAMP
            )
            lastTop = top
            lastBottom = bottom
            lastStyle = style
        }
        p.shader = faceShader
        p.alpha = a
        c.drawRoundRect(rect, r, r, p)

        // parlama
        val sw = ctx.dpf(1.5f)
        rect2.set(left + sw, top + sw, right - sw, top + (bottom - top) * 0.5f)
        p.shader = glossShader
        p.alpha = a
        c.drawRoundRect(rect2, r - sw, r - sw, p)
        p.shader = null

        // kenar çizgisi
        p.style = Paint.Style.STROKE
        p.strokeWidth = sw
        p.color = style.rimLight
        p.alpha = (a * 0.8f).toInt()
        rect2.set(left + sw / 2f, top + sw / 2f, right - sw / 2f, bottom - sw / 2f)
        c.drawRoundRect(rect2, r, r, p)
        p.style = Paint.Style.FILL

        // perçinler
        if (studs && b.width() > ctx.dpf(60f) && bottom - top > ctx.dpf(40f)) {
            val inset = ctx.dpf(8f)
            val sr = ctx.dpf(2.6f)
            val xs = floatArrayOf(left + inset, right - inset)
            val ys = floatArrayOf(top + inset, bottom - inset)
            for (x in xs) for (y in ys) {
                p.color = style.rimDark
                p.alpha = a
                c.drawCircle(x, y + 1f, sr + 0.6f, p)
                p.color = style.stud
                p.alpha = a
                c.drawCircle(x, y, sr, p)
            }
        }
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

/** Özel düğme. */
class UiButton(
    ctx: Context,
    label: CharSequence,
    style: FrameStyle
) : TextView(ctx) {
    private val bev = BevelDrawable(ctx, style, 12f, false, 4f)
    private var cur: FrameStyle = style

    init {
        text = label
        gravity = Gravity.CENTER
        typeface = Typeface.DEFAULT_BOLD
        textSize = 16f
        setTextColor(style.text)
        background = bev
        isClickable = true
        val h = ctx.dpi(16)
        setPadding(h, ctx.dpi(10), h, ctx.dpi(10) + ctx.dpi(4))
    }

    fun applyStyle(s: FrameStyle) {
        if (s === cur) return
        cur = s
        bev.setStyle(s)
        setTextColor(s.text)
    }

    override fun performClick(): Boolean {
        Sfx.play(Sfx.CLICK, 0.5f, 1f)
        return super.performClick()
    }
}

/** Basit çizimli simgeler. */
object Icons {
    const val COINS = 0
    const val UP = 1
    const val SCROLL = 2
    const val MENU = 3
    const val LOCK = 4
    const val SOUND = 5
    const val NOTE = 6
    const val BELL = 7
    const val WARN = 8
    const val MEDAL = 9

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val r = RectF()

    fun draw(c: Canvas, kind: Int, cx: Float, cy: Float, s: Float, color: Int, ink: Int) {
        p.shader = null
        p.strokeCap = Paint.Cap.ROUND
        p.strokeJoin = Paint.Join.ROUND
        when (kind) {
            COINS -> {
                for (i in 0 until 3) {
                    val y = cy + (1 - i) * s * 0.24f
                    r.set(cx - s * 0.38f, y - s * 0.14f, cx + s * 0.38f, y + s * 0.14f)
                    p.style = Paint.Style.FILL
                    p.color = color
                    c.drawOval(r, p)
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = s * 0.06f
                    p.color = ink
                    c.drawOval(r, p)
                }
            }
            UP -> {
                p.style = Paint.Style.STROKE
                p.strokeWidth = s * 0.15f
                p.color = color
                for (i in 0 until 2) {
                    val y = cy + (i - 0.5f) * s * 0.42f
                    path.reset()
                    path.moveTo(cx - s * 0.34f, y + s * 0.14f)
                    path.lineTo(cx, y - s * 0.16f)
                    path.lineTo(cx + s * 0.34f, y + s * 0.14f)
                    c.drawPath(path, p)
                }
            }
            SCROLL -> {
                r.set(cx - s * 0.32f, cy - s * 0.42f, cx + s * 0.32f, cy + s * 0.42f)
                p.style = Paint.Style.FILL
                p.color = color
                c.drawRoundRect(r, s * 0.1f, s * 0.1f, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = s * 0.09f
                p.color = ink
                path.reset()
                path.moveTo(cx - s * 0.15f, cy + s * 0.02f)
                path.lineTo(cx - s * 0.03f, cy + s * 0.16f)
                path.lineTo(cx + s * 0.17f, cy - s * 0.16f)
                c.drawPath(path, p)
            }
            MENU -> {
                p.style = Paint.Style.STROKE
                p.strokeWidth = s * 0.13f
                p.color = color
                for (i in -1..1) {
                    val y = cy + i * s * 0.28f
                    c.drawLine(cx - s * 0.36f, y, cx + s * 0.36f, y, p)
                }
            }
            LOCK -> {
                p.style = Paint.Style.STROKE
                p.strokeWidth = s * 0.11f
                p.color = color
                r.set(cx - s * 0.2f, cy - s * 0.42f, cx + s * 0.2f, cy + s * 0.12f)
                c.drawArc(r, 180f, 180f, false, p)
                c.drawLine(cx - s * 0.2f, cy - s * 0.15f, cx - s * 0.2f, cy, p)
                c.drawLine(cx + s * 0.2f, cy - s * 0.15f, cx + s * 0.2f, cy, p)
                p.style = Paint.Style.FILL
                r.set(cx - s * 0.32f, cy - s * 0.04f, cx + s * 0.32f, cy + s * 0.4f)
                c.drawRoundRect(r, s * 0.08f, s * 0.08f, p)
                p.color = ink
                c.drawCircle(cx, cy + s * 0.16f, s * 0.06f, p)
            }
            MEDAL -> {
                p.style = Paint.Style.FILL
                p.color = color
                c.drawCircle(cx, cy - s * 0.08f, s * 0.3f, p)
                path.reset()
                path.moveTo(cx - s * 0.2f, cy + s * 0.12f)
                path.lineTo(cx - s * 0.3f, cy + s * 0.46f)
                path.lineTo(cx - s * 0.06f, cy + s * 0.34f)
                path.close()
                path.moveTo(cx + s * 0.2f, cy + s * 0.12f)
                path.lineTo(cx + s * 0.3f, cy + s * 0.46f)
                path.lineTo(cx + s * 0.06f, cy + s * 0.34f)
                path.close()
                c.drawPath(path, p)
                p.color = ink
                c.drawCircle(cx, cy - s * 0.08f, s * 0.12f, p)
            }
            WARN -> {
                p.style = Paint.Style.FILL
                p.color = color
                path.reset()
                path.moveTo(cx, cy - s * 0.4f)
                path.lineTo(cx + s * 0.44f, cy + s * 0.34f)
                path.lineTo(cx - s * 0.44f, cy + s * 0.34f)
                path.close()
                c.drawPath(path, p)
                p.color = ink
                r.set(cx - s * 0.04f, cy - s * 0.14f, cx + s * 0.04f, cy + s * 0.12f)
                c.drawRoundRect(r, s * 0.03f, s * 0.03f, p)
                c.drawCircle(cx, cy + s * 0.22f, s * 0.045f, p)
            }
            SOUND -> {
                p.style = Paint.Style.FILL
                p.color = color
                path.reset()
                path.moveTo(cx - s * 0.36f, cy - s * 0.14f)
                path.lineTo(cx - s * 0.16f, cy - s * 0.14f)
                path.lineTo(cx + s * 0.06f, cy - s * 0.34f)
                path.lineTo(cx + s * 0.06f, cy + s * 0.34f)
                path.lineTo(cx - s * 0.16f, cy + s * 0.14f)
                path.lineTo(cx - s * 0.36f, cy + s * 0.14f)
                path.close()
                c.drawPath(path, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = s * 0.09f
                for (i in 1..2) {
                    val rr = s * (0.14f + 0.14f * i)
                    r.set(cx + s * 0.06f - rr, cy - rr, cx + s * 0.06f + rr, cy + rr)
                    c.drawArc(r, -45f, 90f, false, p)
                }
            }
            NOTE -> {
                p.style = Paint.Style.STROKE
                p.strokeWidth = s * 0.1f
                p.color = color
                c.drawLine(cx + s * 0.14f, cy - s * 0.36f, cx + s * 0.14f, cy + s * 0.2f, p)
                c.drawLine(cx + s * 0.14f, cy - s * 0.36f, cx + s * 0.38f, cy - s * 0.24f, p)
                p.style = Paint.Style.FILL
                r.set(cx - s * 0.14f, cy + s * 0.1f, cx + s * 0.16f, cy + s * 0.36f)
                c.drawOval(r, p)
            }
            BELL -> {
                p.style = Paint.Style.FILL
                p.color = color
                path.reset()
                path.moveTo(cx - s * 0.34f, cy + s * 0.2f)
                path.quadTo(cx - s * 0.26f, cy + s * 0.04f, cx - s * 0.26f, cy - s * 0.1f)
                path.quadTo(cx - s * 0.26f, cy - s * 0.36f, cx, cy - s * 0.36f)
                path.quadTo(cx + s * 0.26f, cy - s * 0.36f, cx + s * 0.26f, cy - s * 0.1f)
                path.quadTo(cx + s * 0.26f, cy + s * 0.04f, cx + s * 0.34f, cy + s * 0.2f)
                path.close()
                c.drawPath(path, p)
                c.drawCircle(cx, cy + s * 0.32f, s * 0.08f, p)
            }
        }
    }
}

/** Alt sekme düğmesi. */
class TabView(ctx: Context, private val kind: Int, private val label: String) : View(ctx) {
    var selectedTab = false
        set(v) {
            field = v
            invalidate()
        }
    var locked = false
        set(v) {
            field = v
            invalidate()
        }
    var glow = false
        set(v) {
            field = v
            invalidate()
        }

    private val bgSel = BevelDrawable(ctx, FrameStyle.GOLD, 12f, false, 3f)
    private val bgOff = BevelDrawable(ctx, FrameStyle.SLATE, 12f, false, 3f)
    private val bgLock = BevelDrawable(ctx, FrameStyle.DISABLED, 12f, false, 3f)
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG)
    private val gp = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rr = RectF()
    private val pressedState = intArrayOf(android.R.attr.state_pressed)
    private val normalState = intArrayOf()

    init {
        isClickable = true
        tp.textAlign = Paint.Align.CENTER
        tp.typeface = Typeface.DEFAULT_BOLD
        tp.textSize = ctx.dpf(11f)
        gp.style = Paint.Style.STROKE
        gp.strokeWidth = ctx.dpf(3f)
    }

    override fun performClick(): Boolean {
        if (!locked) Sfx.play(Sfx.CLICK, 0.5f, 1f)
        return super.performClick()
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val bg = if (locked) bgLock else if (selectedTab) bgSel else bgOff
        bg.setBounds(0, 0, width, height)
        bg.setState(if (isPressed && !locked) pressedState else normalState)
        bg.draw(c)

        val fg: Int
        val ink: Int
        if (locked) {
            fg = Color.parseColor("#9A888D")
            ink = Color.parseColor("#3C2F34")
        } else if (selectedTab) {
            fg = Color.parseColor("#2A1604")
            ink = Color.parseColor("#FFD66E")
        } else {
            fg = Color.parseColor("#EAF0FA")
            ink = Color.parseColor("#1B2436")
        }
        Icons.draw(c, if (locked) Icons.LOCK else kind, w / 2f, h * 0.36f, h * 0.38f, fg, ink)
        tp.color = fg
        c.drawText(label, w / 2f, h * 0.80f, tp)

        if (glow && !locked) {
            val k = 0.55f + 0.45f * sin(System.nanoTime() / 1.8e8f)
            gp.color = Color.argb((255 * k).toInt(), 255, 224, 138)
            rr.set(2f, 2f, w - 2f, h - 2f)
            c.drawRoundRect(rr, ctx().dpf(12f), ctx().dpf(12f), gp)
            postInvalidateOnAnimation()
        }
    }

    private fun ctx(): Context = context
}

/** İlerleme çubuğu. */
class BarView(ctx: Context) : View(ctx) {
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
        r.set(0f, 0f, w, h)
        p.shader = null
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#12050A")
        c.drawRoundRect(r, rad, rad, p)
        val inset = context.dpf(1.5f)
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
    }
}

/** En fazla belirli bir yüksekliğe kadar büyüyen kaydırma alanı. */
class MaxHeightScroll(ctx: Context, private val maxH: Int) : ScrollView(ctx) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, View.MeasureSpec.makeMeasureSpec(maxH, View.MeasureSpec.AT_MOST))
    }
}

/** Oyunun kendi uyarı ve bilgi pencereleri (Android'in hazır pencereleri kullanılmaz). */
class Overlay(private val ctx: Context, private val host: FrameLayout) {
    class Btn(val label: String, val check: (() -> Boolean)? = null, val action: (() -> Unit)? = null)

    private val modals = ArrayList<View>()
    private var toastView: View? = null
    private val h = Handler(Looper.getMainLooper())

    fun hasModal(): Boolean = modals.isNotEmpty()

    fun closeTop(): Boolean {
        if (modals.isEmpty()) return false
        val v = modals.removeAt(modals.size - 1)
        host.removeView(v)
        return true
    }

    fun toast(msg: String) {
        val old = toastView
        if (old != null) host.removeView(old)
        val tv = TextView(ctx)
        tv.text = msg
        tv.setTextColor(Pal.TEXT)
        tv.textSize = 14f
        tv.typeface = Typeface.DEFAULT_BOLD
        tv.gravity = Gravity.CENTER
        tv.background = BevelDrawable(ctx, FrameStyle.WINE, 14f, false, 3f)
        tv.setPadding(ctx.dpi(18), ctx.dpi(10), ctx.dpi(18), ctx.dpi(13))
        val lp = FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        lp.topMargin = ctx.dpi(90)
        lp.leftMargin = ctx.dpi(20)
        lp.rightMargin = ctx.dpi(20)
        tv.alpha = 0f
        host.addView(tv, lp)
        toastView = tv
        tv.animate().alpha(1f).setDuration(150).start()
        h.postDelayed({
            if (toastView === tv) {
                tv.animate().alpha(0f).setDuration(250).withEndAction {
                    host.removeView(tv)
                    if (toastView === tv) toastView = null
                }.start()
            }
        }, 2400)
    }

    fun modal(title: String, body: String, vararg buttons: Btn) {
        val b = TextView(ctx)
        b.text = body
        b.textSize = 15f
        b.setTextColor(Pal.TEXT)
        b.setLineSpacing(0f, 1.15f)
        val maxH = (ctx.resources.displayMetrics.heightPixels * 0.42f).toInt()
        val sc = MaxHeightScroll(ctx, maxH)
        sc.isVerticalScrollBarEnabled = false
        sc.addView(b)
        modalView(title, sc, *buttons)
    }

    /** Başlık, istediğin bir içerik görünümü ve düğmelerden oluşan pencere. */
    fun modalView(title: String, content: View, vararg buttons: Btn) {
        val dim = FrameLayout(ctx)
        dim.setBackgroundColor(Color.argb(190, 0, 0, 0))
        dim.isClickable = true

        val card = LinearLayout(ctx)
        card.orientation = LinearLayout.VERTICAL
        card.background = BevelDrawable(ctx, FrameStyle.WINE, 18f, true, 5f)
        card.setPadding(ctx.dpi(18), ctx.dpi(18), ctx.dpi(18), ctx.dpi(23))

        val t = TextView(ctx)
        t.text = title
        t.gravity = Gravity.CENTER
        t.typeface = Typeface.DEFAULT_BOLD
        t.textSize = 18f
        t.setTextColor(FrameStyle.GOLD.text)
        t.background = BevelDrawable(ctx, FrameStyle.GOLD, 10f, false, 3f)
        t.setPadding(ctx.dpi(12), ctx.dpi(8), ctx.dpi(12), ctx.dpi(11))
        card.addView(t, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val slp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        slp.topMargin = ctx.dpi(14)
        card.addView(content, slp)

        for ((i, bt) in buttons.withIndex()) {
            val ub = UiButton(ctx, bt.label, if (i == 0) FrameStyle.GOLD else FrameStyle.SLATE)
            ub.setOnClickListener {
                val ck = bt.check
                if (ck != null && !ck.invoke()) return@setOnClickListener
                if (modals.remove(dim)) host.removeView(dim)
                bt.action?.invoke()
            }
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lp.topMargin = ctx.dpi(if (i == 0) 16 else 10)
            card.addView(ub, lp)
        }

        val w = (ctx.resources.displayMetrics.widthPixels * 0.88f).toInt()
        val clp = FrameLayout.LayoutParams(w, ViewGroup.LayoutParams.WRAP_CONTENT)
        clp.gravity = Gravity.CENTER
        dim.addView(card, clp)
        host.addView(dim, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        modals.add(dim)

        dim.alpha = 0f
        card.scaleX = 0.92f
        card.scaleY = 0.92f
        dim.animate().alpha(1f).setDuration(160).start()
        card.animate().scaleX(1f).scaleY(1f).setDuration(160).start()
        Sfx.play(Sfx.UNLOCK, 0.35f, 1.2f)
    }

    /** Ciddi uyarı penceresi: kırmızı 3 boyutlu çerçeve, sağ üstte çarpı. onDimTouch: pencerenin arkasındaki dokunuşlar. */
    fun warn(title: String, body: String, onDimTouch: ((Long, Float, Float) -> Unit)?, onClose: (() -> Unit)?) {
        val dim = FrameLayout(ctx)
        dim.setBackgroundColor(Color.argb(200, 20, 0, 0))
        dim.isClickable = true
        if (onDimTouch != null) {
            dim.setOnTouchListener { _, e ->
                if (e.actionMasked == android.view.MotionEvent.ACTION_DOWN) onDimTouch(e.eventTime, e.x, e.y)
                true
            }
        }
        val card = LinearLayout(ctx)
        card.orientation = LinearLayout.VERTICAL
        card.background = BevelDrawable(ctx, FrameStyle.ALERT, 18f, true, 5f)
        card.setPadding(ctx.dpi(18), ctx.dpi(18), ctx.dpi(18), ctx.dpi(23))

        val head = LinearLayout(ctx)
        head.orientation = LinearLayout.HORIZONTAL
        head.gravity = Gravity.CENTER_VERTICAL
        head.background = BevelDrawable(ctx, FrameStyle.ALERT_PLATE, 10f, false, 3f)
        head.setPadding(ctx.dpi(10), ctx.dpi(8), ctx.dpi(8), ctx.dpi(11))
        val ic = object : View(ctx) {
            override fun onMeasure(a: Int, b: Int) {
                setMeasuredDimension(ctx.dpi(30), ctx.dpi(30))
            }

            override fun onDraw(c: Canvas) {
                val s = width.toFloat()
                Icons.draw(c, Icons.WARN, s / 2f, s / 2f, s, Color.parseColor("#FFE9A8"), Color.parseColor("#5A1410"))
            }
        }
        head.addView(ic, LinearLayout.LayoutParams(ctx.dpi(30), ctx.dpi(30)))
        val t = TextView(ctx)
        t.text = title
        t.typeface = Typeface.DEFAULT_BOLD
        t.textSize = 17f
        t.setTextColor(FrameStyle.ALERT_PLATE.text)
        val tl = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        tl.leftMargin = ctx.dpi(8)
        head.addView(t, tl)
        val x = UiButton(ctx, "✕", FrameStyle.ALERT)
        x.textSize = 16f
        x.setPadding(ctx.dpi(12), ctx.dpi(4), ctx.dpi(12), ctx.dpi(8))
        x.setOnClickListener {
            if (modals.remove(dim)) host.removeView(dim)
            onClose?.invoke()
        }
        head.addView(x, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        card.addView(head, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val b = TextView(ctx)
        b.text = body
        b.textSize = 15f
        b.setTextColor(FrameStyle.ALERT.text)
        b.setLineSpacing(0f, 1.15f)
        val bl = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        bl.topMargin = ctx.dpi(14)
        card.addView(b, bl)

        val wd = (ctx.resources.displayMetrics.widthPixels * 0.88f).toInt()
        val clp = FrameLayout.LayoutParams(wd, ViewGroup.LayoutParams.WRAP_CONTENT)
        clp.gravity = Gravity.CENTER
        dim.addView(card, clp)
        host.addView(dim, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        modals.add(dim)
        dim.alpha = 0f
        card.scaleX = 0.92f
        card.scaleY = 0.92f
        dim.animate().alpha(1f).setDuration(160).start()
        card.animate().scaleX(1f).scaleY(1f).setDuration(160).start()
        Sfx.play(Sfx.UNLOCK, 0.4f, 0.8f)
    }
}

/** Açık/kapalı kaydırıcı: yeşil = açık. */
class PillSwitch(ctx: Context) : View(ctx) {
    var on = false
        set(v) {
            field = v
            invalidate()
        }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val r = RectF()

    override fun onMeasure(w: Int, h: Int) {
        setMeasuredDimension(context.dpi(54), context.dpi(30))
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        r.set(0f, 0f, w, h)
        p.style = Paint.Style.FILL
        p.color = if (on) Color.parseColor("#25823F") else Color.parseColor("#2A2230")
        c.drawRoundRect(r, h / 2f, h / 2f, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = context.dpf(2f)
        p.color = if (on) Color.parseColor("#C4F7D0") else Color.parseColor("#6D6275")
        r.inset(p.strokeWidth / 2f, p.strokeWidth / 2f)
        c.drawRoundRect(r, h / 2f, h / 2f, p)
        val kr = h * 0.34f
        val kx = if (on) w - h / 2f else h / 2f
        p.style = Paint.Style.FILL
        p.color = if (on) Color.parseColor("#F4FFF6") else Color.parseColor("#A99FB0")
        c.drawCircle(kx, h / 2f, kr, p)
    }
}

/** Ayar satırı: solda başlık ve açıklama, sağda açma/kapama kaydırıcısı. */
class ToggleRow(ctx: Context, title: String, desc: String, icon: Int) : LinearLayout(ctx) {
    private val sw = PillSwitch(ctx)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = BevelDrawable(ctx, FrameStyle.SLATE_CARD, 12f, false, 3f)
        setPadding(ctx.dpi(12), ctx.dpi(10), ctx.dpi(14), ctx.dpi(13))
        isClickable = true
        val ic = object : View(ctx) {
            override fun onMeasure(w: Int, h: Int) {
                setMeasuredDimension(ctx.dpi(34), ctx.dpi(34))
            }

            override fun onDraw(c: Canvas) {
                val s = width.toFloat()
                Icons.draw(c, icon, s / 2f, s / 2f, s * 0.8f, Pal.GOLD, FrameStyle.SLATE_CARD.rimDark)
            }
        }
        addView(ic, LayoutParams(ctx.dpi(34), ctx.dpi(34)))
        val col = LinearLayout(ctx)
        col.orientation = VERTICAL
        val t = TextView(ctx)
        t.text = title
        t.textSize = 15f
        t.typeface = Typeface.DEFAULT_BOLD
        t.setTextColor(FrameStyle.SLATE_CARD.text)
        col.addView(t)
        val d = TextView(ctx)
        d.text = desc
        d.textSize = 11f
        d.setTextColor(Color.parseColor("#9FB0CC"))
        col.addView(d)
        val cp = LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        cp.leftMargin = ctx.dpi(10)
        addView(col, cp)
        addView(sw, LayoutParams(ctx.dpi(54), ctx.dpi(30)))
    }

    fun set(on: Boolean) {
        sw.on = on
    }

    override fun performClick(): Boolean {
        Sfx.play(Sfx.CLICK, 0.5f, 1f)
        return super.performClick()
    }
}

/** Profil resimleri: iki çöp adam (0 erkek, 1 kız) ve taç çizimi. Hepsi kodla çizilir. */
object AvatarArt {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clip = Path()
    private val r = RectF()
    private val ink = Color.parseColor("#1B1B24")

    private fun thick(c: Canvas, ctx: Context, x1: Float, y1: Float, x2: Float, y2: Float, w: Float, fill: Int) {
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        p.color = ink
        p.strokeWidth = w + ctx.dpf(3f)
        c.drawLine(x1, y1, x2, y2, p)
        p.color = fill
        p.strokeWidth = w
        c.drawLine(x1, y1, x2, y2, p)
    }

    /** (l, t, r, b) alanına, köşeleri yuvarlak bir portre çizer. */
    fun portrait(c: Canvas, ctx: Context, l: Float, t: Float, rt: Float, b: Float, profile: Int) {
        r.set(l, t, rt, b)
        clip.reset()
        clip.addRoundRect(r, ctx.dpf(9f), ctx.dpf(9f), Path.Direction.CW)
        c.save()
        c.clipPath(clip)

        val girl = profile == 1
        val skyTop = if (girl) Color.parseColor("#FFB46B") else Color.parseColor("#6EC3FF")
        val skyBot = if (girl) Color.parseColor("#E5603A") else Color.parseColor("#2F7BD8")
        val shirt = if (girl) Color.parseColor("#A25BD6") else Color.parseColor("#2FA86B")
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(0f, t, 0f, b, skyTop, skyBot, Shader.TileMode.CLAMP)
        c.drawRect(l, t, rt, b, p)
        p.shader = null

        val cx = (l + rt) / 2f
        val ph = b - t
        val pw = rt - l
        val neckY = t + ph * 0.56f
        thick(c, ctx, cx, neckY, cx, b + ph * 0.1f, pw * 0.22f, shirt)
        thick(c, ctx, cx, neckY + ph * 0.10f, cx - pw * 0.40f, b + ph * 0.05f, pw * 0.13f, shirt)
        thick(c, ctx, cx, neckY + ph * 0.10f, cx + pw * 0.40f, b + ph * 0.05f, pw * 0.13f, shirt)
        val hr = pw * 0.27f
        val hy = t + ph * 0.34f
        val hair = Color.parseColor("#5A3418")
        if (girl) {
            // arkadaki saç ve at kuyruğu
            p.style = Paint.Style.FILL
            p.color = hair
            c.drawCircle(cx, hy - hr * 0.05f, hr * 1.12f, p)
            r.set(cx + hr * 0.7f, hy - hr * 0.2f, cx + hr * 1.75f, hy + hr * 1.25f)
            c.drawOval(r, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = ctx.dpf(2f)
            p.color = ink
            c.drawOval(r, p)
        }
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#FFE2B8")
        c.drawCircle(cx, hy, hr, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = ctx.dpf(2.2f)
        p.color = ink
        c.drawCircle(cx, hy, hr, p)
        if (girl) {
            // kâkül
            p.style = Paint.Style.FILL
            p.color = hair
            r.set(cx - hr * 1.02f, hy - hr * 1.02f, cx + hr * 1.02f, hy + hr * 0.5f)
            c.drawArc(r, 185f, 170f, true, p)
        }
        // yüz
        p.style = Paint.Style.FILL
        p.color = ink
        c.drawCircle(cx - hr * 0.38f, hy + hr * 0.05f, hr * 0.11f, p)
        c.drawCircle(cx + hr * 0.38f, hy + hr * 0.05f, hr * 0.11f, p)
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        p.strokeWidth = ctx.dpf(2f)
        r.set(cx - hr * 0.45f, hy + hr * 0.08f, cx + hr * 0.45f, hy + hr * 0.66f)
        c.drawArc(r, 20f, 140f, false, p)
        if (girl) {
            // pembe fiyonk
            p.style = Paint.Style.FILL
            p.color = Color.parseColor("#FF6FA8")
            val bx = cx + hr * 0.95f
            val by = hy - hr * 0.55f
            r.set(bx - hr * 0.55f, by - hr * 0.28f, bx, by + hr * 0.28f)
            c.drawOval(r, p)
            r.set(bx, by - hr * 0.28f, bx + hr * 0.55f, by + hr * 0.28f)
            c.drawOval(r, p)
            p.color = Color.parseColor("#D8322B")
            c.drawCircle(bx, by, hr * 0.14f, p)
        }
        c.restore()
    }

    /** Sol üst köşeye eğik altın taç. (x, y) tacın sol üst noktası, s genişliği. */
    fun crown(c: Canvas, ctx: Context, x: Float, y: Float, s: Float) {
        c.save()
        c.rotate(-20f, x + s / 2f, y + s / 2f)
        val h = s * 0.8f
        val path = Path()
        path.moveTo(x, y + h)
        path.lineTo(x, y + h * 0.25f)
        path.lineTo(x + s * 0.25f, y + h * 0.58f)
        path.lineTo(x + s * 0.5f, y)
        path.lineTo(x + s * 0.75f, y + h * 0.58f)
        path.lineTo(x + s, y + h * 0.25f)
        path.lineTo(x + s, y + h)
        path.close()
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#FFD66E")
        c.drawPath(path, p)
        p.style = Paint.Style.STROKE
        p.strokeJoin = Paint.Join.ROUND
        p.strokeWidth = ctx.dpf(2f)
        p.color = Color.parseColor("#6B3F0A")
        c.drawPath(path, p)
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#E24B3B")
        c.drawCircle(x + s * 0.5f, y + h * 0.72f, s * 0.07f, p)
        c.restore()
    }
}

/** Profil resmi çerçevesi: Menü'deki kart ve seçim ekranı için. */
class AvatarView(ctx: Context, var profile: Int, var crowned: Boolean, private val w: Int, private val h: Int) : View(ctx) {
    var selectedFrame = false
        set(v) {
            field = v
            invalidate()
        }
    private val bg = BevelDrawable(ctx, FrameStyle.GOLD, 14f, false, 3f)
    private val bgSel = BevelDrawable(ctx, FrameStyle.GOOD, 14f, false, 3f)

    override fun onMeasure(a: Int, b: Int) {
        setMeasuredDimension(context.dpi(w), context.dpi(h))
    }

    override fun onDraw(c: Canvas) {
        val fr = if (selectedFrame) bgSel else bg
        fr.setBounds(0, 0, width, height)
        fr.draw(c)
        val m = context.dpf(5f)
        AvatarArt.portrait(c, context, m, m, width - m, height - context.dpf(8f), profile)
        if (crowned) AvatarArt.crown(c, context, context.dpf(1f), context.dpf(1f), width * 0.34f)
    }
}

/** Sağ üstteki profil fotoğrafı (Subway Surfers tarzı): portre, seviye rozeti ve XP çubuğu; dokununca Menü açılır. */
class ProfileBox(ctx: Context) : View(ctx) {
    /** 0: erkek, 1: kız çöp adam. */
    var profile = 0
        set(v) {
            if (v != field) {
                field = v
                invalidate()
            }
        }
    var crowned = false
        set(v) {
            if (v != field) {
                field = v
                invalidate()
            }
        }
    var open = false
        set(v) {
            field = v
            invalidate()
        }
    var level = 1
        set(v) {
            if (v != field) {
                field = v
                invalidate()
            }
        }
    var xpFrac = 0f
        set(v) {
            if (v != field) {
                field = v
                invalidate()
            }
        }

    private val frame = BevelDrawable(ctx, FrameStyle.GOLD, 14f, false, 3f)
    private val frameOpen = BevelDrawable(ctx, FrameStyle.GOOD, 14f, false, 3f)
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val r = RectF()
    private val pressedState = intArrayOf(android.R.attr.state_pressed)
    private val normalState = intArrayOf()

    init {
        isClickable = true
    }

    override fun performClick(): Boolean {
        Sfx.play(Sfx.CLICK, 0.5f, 1f)
        return super.performClick()
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val fr = if (open) frameOpen else frame
        fr.setBounds(0, 0, width, height)
        fr.setState(if (isPressed) pressedState else normalState)
        fr.draw(c)

        val m = context.dpf(5f)
        AvatarArt.portrait(c, context, m, m, w - m, h - context.dpf(24f), profile)

        // XP çubuğu ve seviye rozeti
        val barH = context.dpf(9f)
        val barTop = h - context.dpf(18f)
        val barL = w * 0.34f
        val barR = w - m - context.dpf(1f)
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#1B1B24")
        r.set(barL, barTop, barR, barTop + barH)
        c.drawRoundRect(r, barH / 2f, barH / 2f, p)
        val f = if (xpFrac < 0f) 0f else if (xpFrac > 1f) 1f else xpFrac
        if (f > 0f) {
            p.color = Color.parseColor("#58C877")
            r.set(barL + context.dpf(1.5f), barTop + context.dpf(1.5f), barL + context.dpf(1.5f) + (barR - barL - context.dpf(3f)) * f, barTop + barH - context.dpf(1.5f))
            c.drawRoundRect(r, barH / 2f, barH / 2f, p)
        }
        val br = context.dpf(11f)
        val bx = m + br
        val by = barTop + barH / 2f
        p.color = Color.parseColor("#1B1B24")
        c.drawCircle(bx, by, br + context.dpf(1.5f), p)
        p.color = Color.parseColor("#FFD66E")
        c.drawCircle(bx, by, br, p)
        p.color = Color.parseColor("#2A1604")
        p.typeface = Typeface.DEFAULT_BOLD
        p.textAlign = Paint.Align.CENTER
        p.textSize = context.dpf(if (level >= 100) 9f else 12f)
        c.drawText(level.toString(), bx, by + context.dpf(4.2f), p)
        p.textAlign = Paint.Align.LEFT

        if (crowned) AvatarArt.crown(c, context, context.dpf(1f), context.dpf(1f), w * 0.34f)
    }
}

/** Başarım rozeti: kazanıldıysa altın madalya, kazanılmadıysa gri ve kilitli. */
class MedalView(ctx: Context, private val earned: Boolean, private val sizeDp: Int = 46) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onMeasure(w: Int, h: Int) {
        setMeasuredDimension(context.dpi(sizeDp), context.dpi(sizeDp))
    }

    override fun onDraw(c: Canvas) {
        val s = width.toFloat()
        val cx = s / 2f
        val cy = s / 2f
        p.style = Paint.Style.FILL
        p.color = if (earned) Color.parseColor("#6B3F0A") else Color.parseColor("#4A3F44")
        c.drawCircle(cx, cy, s * 0.46f, p)
        p.shader = LinearGradient(0f, 0f, 0f, s, if (earned) Color.parseColor("#FFE08A") else Color.parseColor("#8F8187"),
            if (earned) Color.parseColor("#D79A22") else Color.parseColor("#5E4C52"), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, s * 0.40f, p)
        p.shader = null
        if (earned) {
            Icons.draw(c, Icons.MEDAL, cx, cy, s * 0.62f, Color.parseColor("#FFF3C2"), Color.parseColor("#6B3F0A"))
        } else {
            Icons.draw(c, Icons.LOCK, cx, cy, s * 0.6f, Color.parseColor("#C9BBC0"), Color.parseColor("#4A3F44"))
        }
    }
}
