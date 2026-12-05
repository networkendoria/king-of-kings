package com.zyven.kingofkings

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.SystemClock
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import kotlin.math.sin

/** Oyun sahnesi: arka plan, karakter, dokunma efektleri ve üstteki bilgi çubuğu. */
class GameView(context: Context, private val game: Game) : View(context) {

    private class Floater(var x: Float, var y: Float, val text: String, var life: Float)
    private class Spark(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float)

    private val bg: Bitmap = Art.get(context, game.rank.bgRes)
    private val hero: Bitmap = Art.get(context, game.rank.heroRes)

    /** Öğretici çubuğu (0..1). Negatifse terfi çubuğu gösterilir. */
    var barProgress = -1f
    var barText = ""
    /** Karakterin üstünde "Dokun" ipucu göster. */
    var pointHero = false
    /** Her dokunuşta çağrılır (ses vb. için). */
    var onTap: ((Double) -> Unit)? = null
    var onTouch: ((Long, Float, Float) -> Unit)? = null
    var onMulti: (() -> Unit)? = null
    /** Etkinlik duraklatılınca oyun ilerlemesi durur. */
    var running = true

    /** Öğretici bitince altın bahşiş olayı açılır. */
    var bonusEnabled = false
    var onBonus: ((Double) -> Unit)? = null

    private var speech: String? = null
    private var speechLeft = 0f
    private var nextSpeech = 6f
    private var bonusLife = 0f
    private var bonusX = 0f
    private var bonusY = 0f
    private var nextBonus = 30f
    private val bubbleRect = RectF()

    /** Karakterin ekrandaki alanı (bu görünümün koordinatlarında). */
    fun heroBounds(out: RectF) {
        out.set(heroDst)
    }

    private val floaters = ArrayList<Floater>()
    private val sparks = ArrayList<Spark>()
    private val rng = java.util.Random()

    private var t = 0f
    private var squash = 0f
    private var last = 0L

    private val src = Rect()
    private val dst = RectF()
    private val heroDst = RectF()
    private val bar = RectF()
    private val arrow = Path()

    private val bmpPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val shade = Paint()
    private val text = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)

    private val gold = Color.rgb(242, 182, 50)
    private val cream = Color.rgb(245, 233, 218)

    private val frame = object : Runnable {
        override fun run() {
            step()
            invalidate()
            postOnAnimation(this)
        }
    }

    private fun sp(v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, resources.displayMetrics)

    private fun dp(v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics)

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        last = System.nanoTime()
        postOnAnimation(frame)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(frame)
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        shade.shader = LinearGradient(
            0f, 0f, 0f, h * 0.38f,
            Color.argb(215, 0, 0, 0), Color.argb(0, 0, 0, 0), Shader.TileMode.CLAMP
        )
    }

    private fun step() {
        val now = System.nanoTime()
        var dt = (now - last) / 1_000_000_000f
        last = now
        if (dt > 0.1f) dt = 0.1f
        t += dt
        squash = if (squash - dt * 6f > 0f) squash - dt * 6f else 0f
        if (!running) return
        game.update(dt.toDouble())

        // karakter konuşması
        if (speechLeft > 0f) {
            speechLeft -= dt
            if (speechLeft <= 0f) speech = null
        } else if (!pointHero && barProgress < 0f) {
            nextSpeech -= dt
            if (nextSpeech <= 0f) {
                val ls = game.rank.lines
                if (ls.isNotEmpty()) {
                    speech = T(ls[rng.nextInt(ls.size)])
                    speechLeft = 4f
                }
                nextSpeech = 12f + rng.nextFloat() * 10f
            }
        }

        // altın bahşiş
        if (bonusLife > 0f) {
            bonusLife -= dt
        } else if (bonusEnabled) {
            nextBonus -= dt
            if (nextBonus <= 0f && width > 0) {
                bonusX = width * (0.18f + rng.nextFloat() * 0.64f)
                bonusY = height * (0.34f + rng.nextFloat() * 0.26f)
                bonusLife = 7f
                nextBonus = 35f + rng.nextFloat() * 35f
            }
        }

        var i = floaters.size - 1
        while (i >= 0) {
            val f = floaters[i]
            f.life -= dt
            f.y -= dp(70f) * dt
            if (f.life <= 0f) floaters.removeAt(i)
            i--
        }
        i = sparks.size - 1
        while (i >= 0) {
            val s = sparks[i]
            s.life -= dt
            s.x += s.vx * dt
            s.y += s.vy * dt
            s.vy += dp(500f) * dt
            if (s.life <= 0f) sparks.removeAt(i)
            i--
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val a = e.actionMasked
        if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
            val idx = e.actionIndex
            // Koruma yalnızca tek parmakla gelen dokunuşa bakar; çok parmaklı dokunuş robot sayılmaz
            if (a == MotionEvent.ACTION_DOWN) onTouch?.invoke(e.eventTime, e.getX(idx), e.getY(idx)) else onMulti?.invoke()
            tapAt(e.getX(idx), e.getY(idx))
        }
        return true
    }

    private fun tapAt(x: Float, y: Float) {
        if (bonusLife > 0f) {
            val dx = x - bonusX
            val dy = y - bonusY
            val rr = dp(48f)
            if (dx * dx + dy * dy <= rr * rr) {
                val b = maxOf(25.0, game.incomePerSec() * 45.0) * (0.8 + rng.nextDouble() * 0.4)
                game.bonus(b)
                bonusLife = 0f
                onBonus?.invoke(b)
                floaters.add(Floater(bonusX, bonusY - dp(20f), T("Bahşiş +") + Fmt.money(b), 1.4f))
                for (k in 0 until 12) {
                    sparks.add(
                        Spark(
                            bonusX, bonusY,
                            (rng.nextFloat() - 0.5f) * dp(420f),
                            -rng.nextFloat() * dp(360f),
                            0.6f
                        )
                    )
                }
                return
            }
        }
        val v = game.tap()
        onTap?.invoke(v)
        floaters.add(Floater(x, y - dp(20f), "+" + Fmt.money(v), 0.9f))
        for (k in 0 until 5) {
            sparks.add(
                Spark(
                    x, y,
                    (rng.nextFloat() - 0.5f) * dp(260f),
                    -rng.nextFloat() * dp(260f),
                    0.5f
                )
            )
        }
        squash = 1f
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        // arka plan (ortala ve kırp)
        val scale = if (w / bg.width > h / bg.height) w / bg.width else h / bg.height
        val sw = w / scale
        val sh = h / scale
        src.set(
            ((bg.width - sw) / 2f).toInt(),
            ((bg.height - sh) / 2f).toInt(),
            ((bg.width + sw) / 2f).toInt(),
            ((bg.height + sh) / 2f).toInt()
        )
        dst.set(0f, 0f, w, h)
        c.drawBitmap(bg, src, dst, bmpPaint)
        c.drawRect(0f, 0f, w, h * 0.38f, shade)

        // karakter
        val heroH = h * 0.46f
        val heroW = heroH * hero.width / hero.height
        val bottom = h * 0.95f
        val cx = w / 2f
        val bob = sin(t * 2.2f) * h * 0.006f
        heroDst.set(cx - heroW / 2f, bottom - heroH, cx + heroW / 2f, bottom)
        c.save()
        c.translate(0f, bob)
        c.scale(1f + 0.05f * squash, 1f - 0.07f * squash, cx, bottom)
        c.drawBitmap(hero, null, heroDst, bmpPaint)
        c.restore()

        // kıvılcımlar
        fill.color = gold
        for (s in sparks) {
            fill.alpha = (255 * (s.life / 0.5f)).toInt().coerceIn(0, 255)
            c.drawCircle(s.x, s.y, dp(3f), fill)
        }
        fill.alpha = 255

        // konuşma balonu
        val sp0 = speech
        if (sp0 != null) {
            val a = if (speechLeft < 0.5f) speechLeft / 0.5f else 1f
            text.textAlign = Paint.Align.CENTER
            text.typeface = Typeface.DEFAULT_BOLD
            text.textSize = sp(14f)
            val tw = text.measureText(sp0)
            val bw0 = tw + dp(28f)
            var left = cx - bw0 / 2f
            if (left < dp(8f)) left = dp(8f)
            if (left + bw0 > w - dp(8f)) left = w - dp(8f) - bw0
            val top = heroDst.top + bob - dp(54f)
            bubbleRect.set(left, top, left + bw0, top + dp(38f))
            fill.color = Color.argb((235 * a).toInt(), 255, 248, 232)
            c.drawRoundRect(bubbleRect, dp(12f), dp(12f), fill)
            arrow.reset()
            arrow.moveTo(cx - dp(8f), top + dp(37f))
            arrow.lineTo(cx + dp(8f), top + dp(37f))
            arrow.lineTo(cx, top + dp(48f))
            arrow.close()
            c.drawPath(arrow, fill)
            text.color = Color.argb((255 * a).toInt(), 58, 36, 16)
            c.drawText(sp0, left + bw0 / 2f, top + dp(24f), text)
            fill.alpha = 255
        }

        // altın bahşiş
        if (bonusLife > 0f) {
            val a = if (bonusLife < 1.5f) bonusLife / 1.5f else 1f
            val r = dp(26f) + sin(t * 6f) * dp(3f)
            fill.color = Color.argb((90 * a).toInt(), 255, 214, 110)
            c.drawCircle(bonusX, bonusY, r + dp(14f), fill)
            fill.color = Color.argb((255 * a).toInt(), 242, 182, 50)
            c.drawCircle(bonusX, bonusY, r, fill)
            text.textAlign = Paint.Align.CENTER
            text.typeface = Typeface.DEFAULT_BOLD
            text.textSize = sp(24f)
            text.color = Color.argb((255 * a).toInt(), 110, 66, 8)
            c.drawText("₺", bonusX, bonusY + dp(9f), text)
            fill.alpha = 255
        }

        // bilgi çubuğu
        text.textAlign = Paint.Align.CENTER
        text.typeface = Typeface.DEFAULT_BOLD
        text.setShadowLayer(dp(3f), 0f, dp(1f), Color.BLACK)

        text.typeface = Fonts.deco(context)
        text.color = gold
        text.textSize = sp(20f)
        val rankLine = T(game.rank.name).uppercase() + "  ·  " + T(game.rank.place)
        // sağ üstteki profil kutusuna çarpmasın: sığmıyorsa küçült
        val room = w - 2f * dp(80f)
        val tw = text.measureText(rankLine)
        if (tw > room) text.textSize = maxOf(sp(12f), sp(20f) * room / tw)
        c.drawText(rankLine, cx, dp(30f), text)

        text.color = Color.WHITE
        text.typeface = Fonts.cinzel(context)
        text.isFakeBoldText = true
        text.textSize = sp(38f)
        c.drawText("₺" + Fmt.money(game.save.money), cx, dp(74f), text)
        text.typeface = Typeface.DEFAULT_BOLD
        text.isFakeBoldText = false

        val nowEl = SystemClock.elapsedRealtime()
        val boosted = game.boostActive(nowEl)
        text.color = if (boosted) Color.rgb(255, 214, 110) else Color.rgb(140, 220, 160)
        text.textSize = sp(15f)
        val rateLine = "+" + Fmt.rate(game.effectiveIncomePerSec()) + " / sn" + (if (boosted) "  ×" + game.boostMult.toInt().toString() else "")
        c.drawText(rateLine, cx, dp(98f), text)

        // alt çubuk: öğretici ya da terfi ilerlemesi
        val bw = w * 0.62f
        val by = dp(112f)
        val tut = barProgress >= 0f
        val p = if (tut) barProgress.coerceIn(0f, 1f) else game.promoProgress().toFloat()
        val bh = if (tut) dp(10f) else dp(7f)
        bar.set(cx - bw / 2f, by, cx + bw / 2f, by + bh)
        fill.color = Color.argb(170, 0, 0, 0)
        c.drawRoundRect(bar, bh / 2f, bh / 2f, fill)
        if (p > 0f) {
            bar.set(cx - bw / 2f, by, cx - bw / 2f + bw * p, by + bh)
            fill.color = gold
            c.drawRoundRect(bar, bh / 2f, bh / 2f, fill)
        }
        text.color = cream
        text.textSize = sp(if (tut) 12f else 11f)
        text.typeface = Typeface.DEFAULT_BOLD
        val lab = if (tut) barText
        else if (game.canCrown()) T("Taç hazır: Geliştirme sekmesine dokun!")
        else if (game.canPromote()) T("Terfi hazır: Geliştirme sekmesine dokun!")
        else if (!game.hasNextRank()) T("Taç: %") + (p * 100f).toInt()
        else T("Terfi: ") + T(game.rank.nextName) + "  %" + (p * 100f).toInt()
        c.drawText(lab, cx, by + bh + dp(16f), text)

        // "Dokun" ipucu
        if (pointHero) {
            val hy = heroDst.top + bob - dp(14f) + sin(t * 5f) * dp(5f)
            text.color = Color.WHITE
            text.textSize = sp(20f)
            c.drawText(T("Karaktere dokun!"), cx, hy - dp(18f), text)
            arrow.reset()
            arrow.moveTo(cx - dp(12f), hy - dp(8f))
            arrow.lineTo(cx + dp(12f), hy - dp(8f))
            arrow.lineTo(cx, hy + dp(8f))
            arrow.close()
            fill.color = gold
            c.drawPath(arrow, fill)
        }

        // uçan sayılar
        text.textSize = sp(22f)
        for (f in floaters) {
            text.color = gold
            text.alpha = (255 * (f.life / 0.9f)).toInt().coerceIn(0, 255)
            c.drawText(f.text, f.x, f.y, text)
        }
        text.alpha = 255
        text.clearShadowLayer()
    }
}
