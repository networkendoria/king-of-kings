package com.zyven.kingofkings

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.view.View

/**
 * Kare kare oynatıcı (şeffaf WebP kareleri). Android'in kendi video/animasyon bileşenlerini
 * kullanmaz, böylece eski telefonlarda da aynı çalışır. Kareler arka planda yüklenir; hepsi
 * yüklenince oynatma başlar.
 */
class FramePlayer(ctx: Context, private val prefix: String, private val count: Int, private val fps: Int) : View(ctx) {

    private val frames = arrayOfNulls<Bitmap>(count)
    @Volatile private var loaded = 0
    @Volatile private var dead = false
    private var startAt = 0L
    private var started = false
    private var ended = false
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val dst = RectF()
    private val appCtx = ctx.applicationContext

    var onStart: (() -> Unit)? = null
    var onEnd: (() -> Unit)? = null

    init {
        val res = appCtx.resources
        val pkg = appCtx.packageName
        Thread {
            for (i in 0 until count) {
                if (dead) return@Thread
                val id = res.getIdentifier(String.format("%s_%03d", prefix, i), "drawable", pkg)
                if (id != 0) {
                    val o = BitmapFactory.Options()
                    o.inScaled = false
                    frames[i] = BitmapFactory.decodeResource(res, id, o)
                }
                loaded = i + 1
            }
            postInvalidate()
        }.start()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val first = frames[0]
        val h = if (first != null) (w.toFloat() * first.height.toFloat() / first.width.toFloat()).toInt() else w
        setMeasuredDimension(w, h)
    }

    override fun onDraw(c: Canvas) {
        if (dead) return
        if (loaded < count) {
            postInvalidateOnAnimation()
            return
        }
        if (!started) {
            started = true
            startAt = SystemClock.uptimeMillis()
            requestLayout()
            onStart?.invoke()
        }
        var idx = ((SystemClock.uptimeMillis() - startAt) * fps / 1000L).toInt()
        if (idx >= count - 1) {
            idx = count - 1
            if (!ended) {
                ended = true
                onEnd?.invoke()
            }
        }
        val bmp = frames[idx] ?: return
        dst.set(0f, 0f, width.toFloat(), height.toFloat())
        c.drawBitmap(bmp, null, dst, paint)
        if (!ended) postInvalidateOnAnimation()
    }

    /** Sahne kapanırken belleği bırak. */
    fun release() {
        dead = true
        for (i in frames.indices) frames[i] = null
    }
}
