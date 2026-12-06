package com.zyven.kingofkings

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View

/**
 * Kralın Kaçışı: tam ekran, kod içinde çizilen basit bir koşu (endless runner) oyunu.
 * Karakter otomatik koşar, dokununca zıplar; engellerden kaçar, altın toplar.
 * Döngü GameView ile aynı mantıkla View'in attach/detach durumuna bağlıdır (CPU/RAM tasarrufu):
 * ekran görünürken çalışır, ekrandan ayrılınca tamamen durur.
 *
 * Engel-aralığı güvenli bir minimumun altına düşmez (her zaman zıplamaya yetecek süre bırakılır)
 * ve altınlar artık rastgele/alakasız yerlerde değil, ya o anki engelin tam üstünde (zıplayınca
 * toplanacak şekilde) ya da engelsiz, yerde koşarken kendiliğinden toplanan kısa bir dizi halinde çıkar.
 */
class RunnerView(ctx: Context) : View(ctx) {

    var onGameOver: ((score: Int, coins: Int) -> Unit)? = null

    private class Obstacle(var x: Float, val w: Float, val h: Float, val art: Bitmap)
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
    private var maxJumpRise = 0f

    private var baseSpeed = 0f
    private var speed = 0f
    private var elapsed = 0f
    private var coins = 0
    private var spawnTimer = 1.1f

    private val obstacles = ArrayList<Obstacle>()
    private val coinList = ArrayList<Coin>()
    private val rng = java.util.Random()

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG)
    private val srcRect = Rect()
    private val dstRect = RectF()

    private val kingArt: Bitmap by lazy { Art.get(context, R.drawable.runner_king) }
    private val coinArt: Bitmap by lazy { Art.get(context, R.drawable.runner_coin) }
    private val obstacleArts: List<Bitmap> by lazy {
        listOf(Art.get(context, R.drawable.runner_obstacle1), Art.get(context, R.drawable.runner_obstacle2))
    }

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
        // zıplama fiziğiyle birebir uyumlu azami zıplama yüksekliği: v^2 / (2g)
        val vy = context.dpf(640f)
        val gAcc = context.dpf(1750f)
        maxJumpRise = (vy * vy) / (2f * gAcc)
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
        spawnTimer = 1.1f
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

    private fun spawnObstacle(): Obstacle {
        val w = width.toFloat()
        val oh = context.dpf(24f + rng.nextInt(22))
        val ow = context.dpf(16f + rng.nextInt(14))
        val art = obstacleArts[rng.nextInt(obstacleArts.size)]
        val o = Obstacle(w + ow, ow, oh, art)
        obstacles.add(o)
        return o
    }

    /** Engel üstüne, tam o engeli atlarken toplanacak şekilde tek bir altın koyar
     * (azami zıplama yüksekliğinin içinde kalır, asla erişilemez yerde çıkmaz). */
    private fun spawnCoinAboveObstacle(o: Obstacle) {
        val margin = context.dpf(26f)
        val desired = groundY - o.h - margin
        val minY = groundY - maxJumpRise * 0.85f // güvenli üst sınır (tam tepe değil, biraz pay bırak)
        val cy = desired.coerceAtLeast(minY)
        coinList.add(Coin(o.x + o.w / 2f, cy))
    }

    /** Engelsiz, yere yakın bir dizi altın: koşarken zıplamadan kendiliğinden toplanır. */
    private fun spawnGroundCoinRow() {
        val w = width.toFloat()
        val cy = groundY - playerSize * 0.55f
        val count = 2 + rng.nextInt(2)
        for (i in 0 until count) {
            coinList.add(Coin(w + context.dpf(30f) + i * context.dpf(34f), cy))
        }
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
            val r = rng.nextFloat()
            if (r < 0.78f) {
                val o = spawnObstacle()
                if (r < 0.40f) spawnCoinAboveObstacle(o)
            } else {
                spawnGroundCoinRow()
            }
            // güvenli minimum boşluk: hız ne olursa olsun tepki/zıplama için yeterli süre kalır
            // (süre arttıkça biraz sıkışır ama asla 0.85sn'nin altına inmez)
            spawnTimer = (1.35f - minOf(elapsed * 0.008f, 0.5f)) + rng.nextFloat() * 0.5f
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
            val r = playerSize * 0.75f
            if (dx * dx + dy * dy < r * r) {
                coins++
                Sfx.play(Sfx.COIN, 0.5f, 1.2f)
                ic.remove()
            }
        }
    }

    private fun drawBmp(c: Canvas, bmp: Bitmap, cx: Float, bottomY: Float, boxW: Float, boxH: Float) {
        val ratio = bmp.width.toFloat() / bmp.height.toFloat()
        var dw = boxW
        var dh = dw / ratio
        if (dh < boxH) { dh = boxH; dw = dh * ratio }
        srcRect.set(0, 0, bmp.width, bmp.height)
        dstRect.set(cx - dw / 2f, bottomY - dh, cx + dw / 2f, bottomY)
        c.drawBitmap(bmp, srcRect, dstRect, p)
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

        for (o in obstacles) drawBmp(c, o.art, o.x + o.w / 2f, groundY, o.w * 1.35f, o.h * 1.15f)
        for (cn in coinList) drawBmp(c, coinArt, cn.x, cn.y + context.dpf(10f), context.dpf(22f), context.dpf(22f))

        drawBmp(c, kingArt, playerX + playerSize / 2f, playerY + playerSize, playerSize * 1.7f, playerSize * 1.7f)

        tp.textSize = context.dpf(15f)
        c.drawText(T("Skor: ") + scoreValue(), context.dpf(10f), context.dpf(22f), tp)
        c.drawText(T("Altın: ") + coins, context.dpf(10f), context.dpf(42f), tp)
    }
}
