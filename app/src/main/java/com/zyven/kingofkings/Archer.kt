package com.zyven.kingofkings

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View

/**
 * Okçu Kral: tam ekran, kod içinde çizilen basit bir nişancılık oyunu.
 * Hedef yatayda ileri geri hareket eder. Parmakla basılı tutup nişan noktasını
 * sürükleyebilirsin; bıraktığında ok o noktaya doğru fırlar. Hedef, ok havadayken
 * de hareket etmeye devam ettiği için isabet için hedefin önünü kesmek (liderlik) gerekir.
 * Döngü GameView ile aynı mantıkla View'in attach/detach durumuna bağlıdır:
 * ekran görünürken çalışır, ekrandan ayrılınca tamamen durur.
 */
class ArcherView(ctx: Context) : View(ctx) {

    var onRoundOver: ((score: Int, bestHit: Int) -> Unit)? = null

    private class Arrow(var startX: Float, var startY: Float, var aimX: Float, var aimY: Float, var t: Float = 0f)

    private val arrowTravelTime = 0.32f
    private val maxArrows = 6

    private var looping = false
    private var started = false
    private var roundOver = false
    private var last = 0L

    private var targetX = 0f
    private var targetY = 0f
    private var targetDir = 1f
    private var targetSpeed = 0f

    private var aiming = false
    private var aimX = 0f
    private var aimY = 0f

    private var arrowsLeft = maxArrows
    private var score = 0
    private var bestHit = 0
    private var flying: Arrow? = null
    private var lastHitLabel = ""
    private var lastHitTimer = 0f

    private val rng = java.util.Random()
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        tp.typeface = Fonts.cinzel(ctx)
        tp.isFakeBoldText = true
        tp.textAlign = Paint.Align.LEFT
        tp.color = Pal.GOLD_LIGHT
        isClickable = true
    }

    private val frame = object : Runnable {
        override fun run() {
            if (looping) {
                step()
                invalidate()
                postOnAnimation(this)
            }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        looping = true
        last = System.nanoTime()
        postOnAnimation(frame)
    }

    override fun onDetachedFromWindow() {
        looping = false
        removeCallbacks(frame)
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        targetY = h * 0.22f
        targetSpeed = context.dpf(95f)
        reset()
    }

    fun reset() {
        targetX = width * 0.5f
        targetDir = if (rng.nextBoolean()) 1f else -1f
        arrowsLeft = maxArrows
        score = 0
        bestHit = 0
        flying = null
        roundOver = false
        started = true
        aiming = false
        lastHitLabel = ""
        lastHitTimer = 0f
    }

    private fun targetRadius(): Float = context.dpf(22f)

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (roundOver || !started || arrowsLeft <= 0 || flying != null) return true
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                aiming = true
                aimX = event.x
                aimY = event.y
            }
            MotionEvent.ACTION_MOVE -> {
                if (aiming) {
                    aimX = event.x
                    aimY = event.y
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (aiming) {
                    aiming = false
                    fire(aimX, aimY)
                }
            }
        }
        return true
    }

    private fun fire(toX: Float, toY: Float) {
        if (arrowsLeft <= 0) return
        arrowsLeft--
        Sfx.play(Sfx.CLICK, 0.5f, 1.05f)
        flying = Arrow(width * 0.5f, height.toFloat(), toX, toY.coerceAtMost(height * 0.85f))
    }

    private fun step() {
        val now = System.nanoTime()
        var dt = (now - last) / 1_000_000_000f
        last = now
        if (dt > 0.07f) dt = 0.07f
        if (!started || width <= 0) return

        if (lastHitTimer > 0f) lastHitTimer -= dt

        if (!roundOver) {
            targetX += targetDir * targetSpeed * dt
            val margin = targetRadius() + context.dpf(10f)
            if (targetX < margin) { targetX = margin; targetDir = 1f }
            if (targetX > width - margin) { targetX = width - margin; targetDir = -1f }
        }

        val f = flying
        if (f != null) {
            f.t += dt
            if (f.t >= arrowTravelTime) {
                resolveHit(f.aimX)
                flying = null
                if (arrowsLeft <= 0) {
                    roundOver = true
                    onRoundOver?.invoke(score, bestHit)
                }
            }
        }
    }

    private fun resolveHit(arrowX: Float) {
        val d = Math.abs(arrowX - targetX)
        val r = targetRadius()
        val hit: Int
        val label: String
        when {
            d < r * 0.35f -> { hit = 50; label = T("TAM İSABET! +50") }
            d < r * 0.8f -> { hit = 25; label = T("İyi atış +25") }
            d < r * 1.6f -> { hit = 10; label = T("Sıyırdı +10") }
            else -> { hit = 0; label = T("Iska") }
        }
        if (hit > 0) Sfx.play(Sfx.COIN, 0.5f, 1.1f) else Sfx.play(Sfx.TAP, 0.4f, 0.7f)
        score += hit
        if (hit > bestHit) bestHit = hit
        lastHitLabel = label
        lastHitTimer = 1.1f
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        p.style = Paint.Style.FILL
        p.color = Pal.BG
        c.drawRect(0f, 0f, w, h, p)

        // hedef (iç içe halkalar)
        val r = targetRadius()
        p.color = Color.parseColor("#F4E4B0")
        c.drawCircle(targetX, targetY, r, p)
        p.color = Pal.CRIMSON_TOP
        c.drawCircle(targetX, targetY, r * 0.66f, p)
        p.color = Color.parseColor("#F4E4B0")
        c.drawCircle(targetX, targetY, r * 0.33f, p)
        p.color = Pal.GOLD_LIGHT
        p.style = Paint.Style.STROKE
        p.strokeWidth = context.dpf(2f)
        c.drawCircle(targetX, targetY, r, p)
        p.style = Paint.Style.FILL

        // nişan çizgisi
        if (aiming) {
            p.color = Color.parseColor("#88D6B23A")
            p.strokeWidth = context.dpf(2.5f)
            p.style = Paint.Style.STROKE
            c.drawLine(w * 0.5f, h, aimX, aimY, p)
            p.style = Paint.Style.FILL
            p.color = Pal.GOLD_LIGHT
            c.drawCircle(aimX, aimY, context.dpf(6f), p)
        }

        // uçan ok
        val f = flying
        if (f != null) {
            val frac = (f.t / arrowTravelTime).coerceIn(0f, 1f)
            val ax = f.startX + (f.aimX - f.startX) * frac
            val ay = f.startY + (f.aimY - f.startY) * frac
            p.color = Pal.GOLD_LIGHT
            c.drawCircle(ax, ay, context.dpf(5f), p)
        }

        // yay (oyuncu)
        p.color = Pal.GOLD_DARK
        c.drawRoundRect(w * 0.5f - context.dpf(14f), h - context.dpf(26f), w * 0.5f + context.dpf(14f), h - context.dpf(6f), context.dpf(6f), context.dpf(6f), p)

        tp.textSize = context.dpf(15f)
        c.drawText(T("Skor: ") + score, context.dpf(10f), context.dpf(22f), tp)
        c.drawText(T("Ok: ") + arrowsLeft, context.dpf(10f), context.dpf(42f), tp)

        if (lastHitTimer > 0f && lastHitLabel.isNotEmpty()) {
            tp.textAlign = Paint.Align.CENTER
            tp.textSize = context.dpf(17f)
            c.drawText(lastHitLabel, w * 0.5f, h * 0.45f, tp)
            tp.textAlign = Paint.Align.LEFT
        }
    }
}
