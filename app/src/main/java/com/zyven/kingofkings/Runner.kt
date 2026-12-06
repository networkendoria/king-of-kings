package com.zyven.kingofkings

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View

/**
 * Kralın Kaçışı: tam ekran, kod içinde çizilen basit bir koşu (endless runner) oyunu.
 * Karakter otomatik koşar, dokununca zıplar; engellerden kaçar, altın toplar.
 * Döngü GameView ile aynı mantıkla View'in attach/detach durumuna bağlıdır (CPU/RAM tasarrufu):
 * ekran görünürken çalışır, ekrandan ayrılınca tamamen durur.
 */
class RunnerView(ctx: Context) : View(ctx) {

    var onGameOver: ((score: Int, coins: Int) -> Unit)? = null

    private class Obstacle(var x: Float, val w: Float, val h: Float)
    private class Coin(var x: Float, var y: Float)

    private var looping = false
    private var started = false
    private var gameOver = false
    private var last = 0L

    private var groundY = 0f
    private var playerSize = 0f
    private var playerX = 0f
    private var playerY = 0f
    private var playerVy = 0f
    private var onGround = true

    private var baseSpeed = 0f
    private var speed = 0f
    private var elapsed = 0f
    private var coins = 0
    private var spawnTimer = 1.0f
    private var coinTimer = 0.8f

    private val obstacles = ArrayList<Obstacle>()
    private val coinList = ArrayList<Coin>()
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
        groundY = h * 0.76f
        playerSize = context.dpf(36f)
        playerX = w * 0.16f
        baseSpeed = context.dpf(180f)
        reset()
    }

    fun reset() {
        obstacles.clear()
        coinList.clear()
        playerY = groundY - playerSize
        playerVy = 0f
        onGround = true
        speed = baseSpeed
        elapsed = 0f
        coins = 0
        spawnTimer = 1.0f
        coinTimer = 0.8f
        gameOver = false
        started = true
    }

    fun scoreValue(): Int = (elapsed * 10f).toInt() + coins * 25

    private fun jump() {
        if (gameOver) return
        if (onGround) {
            playerVy = -context.dpf(640f)
            onGround = false
            Sfx.play(Sfx.CLICK, 0.4f, 1.15f)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) jump()
        return true
    }

    private fun step() {
        val now = System.nanoTime()
        var dt = (now - last) / 1_000_000_000f
        last = now
        if (dt > 0.07f) dt = 0.07f
        if (gameOver || !started || width <= 0) return
        elapsed += dt
        speed = baseSpeed + elapsed * context.dpf(6.5f)

        playerVy += context.dpf(1750f) * dt
        playerY += playerVy * dt
        if (playerY >= groundY - playerSize) {
            playerY = groundY - playerSize
            playerVy = 0f
            onGround = true
        }

        spawnTimer -= dt
        if (spawnTimer <= 0f) {
            val w = width.toFloat()
            val oh = context.dpf(24f + rng.nextInt(22))
            val ow = context.dpf(16f + rng.nextInt(14))
            obstacles.add(Obstacle(w + ow, ow, oh))
            spawnTimer = (1.0f - minOf(elapsed * 0.012f, 0.55f)) + rng.nextFloat() * 0.45f
        }
        coinTimer -= dt
        if (coinTimer <= 0f) {
            val w = width.toFloat()
            val cy = groundY - playerSize - context.dpf(14f + rng.nextInt(55))
            coinList.add(Coin(w + context.dpf(10f), cy))
            coinTimer = 0.9f + rng.nextFloat() * 0.9f
        }

        var hit = false
        val io = obstacles.iterator()
        while (io.hasNext()) {
            val o = io.next()
            o.x -= speed * dt
            if (o.x + o.w < 0f) { io.remove(); continue }
            if (!hit) {
                val oy1 = groundY - o.h
                if (playerX + playerSize > o.x && playerX < o.x + o.w && playerY + playerSize > oy1) {
                    hit = true
                }
            }
        }
        if (hit) {
            gameOver = true
            Sfx.play(Sfx.TAP, 0.5f, 0.6f)
            onGameOver?.invoke(scoreValue(), coins)
            return
        }

        val ic = coinList.iterator()
        while (ic.hasNext()) {
            val c = ic.next()
            c.x -= speed * dt
            if (c.x < -context.dpf(20f)) { ic.remove(); continue }
            val dx = c.x - (playerX + playerSize / 2f)
            val dy = c.y - (playerY + playerSize / 2f)
            val r = playerSize * 0.7f
            if (dx * dx + dy * dy < r * r) {
                coins++
                Sfx.play(Sfx.COIN, 0.5f, 1.2f)
                ic.remove()
            }
        }
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        p.style = Paint.Style.FILL
        p.color = Pal.BG
        c.drawRect(0f, 0f, w, h, p)

        p.color = Pal.GOLD_DARK
        c.drawRect(0f, groundY, w, groundY + context.dpf(4f), p)
        p.color = Color.parseColor("#120308")
        c.drawRect(0f, groundY + context.dpf(4f), w, h, p)

        p.color = Pal.CRIMSON_TOP
        for (o in obstacles) c.drawRect(o.x, groundY - o.h, o.x + o.w, groundY, p)

        p.color = Pal.GOLD_LIGHT
        for (cn in coinList) c.drawCircle(cn.x, cn.y, context.dpf(8f), p)

        p.color = if (gameOver) Color.parseColor("#7A1F2A") else Pal.GOLD_LIGHT
        c.drawRoundRect(playerX, playerY, playerX + playerSize, playerY + playerSize, context.dpf(7f), context.dpf(7f), p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = context.dpf(2f)
        p.color = Color.parseColor("#5B0F1C")
        c.drawRoundRect(playerX, playerY, playerX + playerSize, playerY + playerSize, context.dpf(7f), context.dpf(7f), p)
        p.style = Paint.Style.FILL

        tp.textSize = context.dpf(15f)
        c.drawText(T("Skor: ") + scoreValue(), context.dpf(10f), context.dpf(22f), tp)
        c.drawText(T("Altın: ") + coins, context.dpf(10f), context.dpf(42f), tp)
    }
}
