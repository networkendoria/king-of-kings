package com.zyven.kingofkings

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.SoundPool

/** Görseller bir kez yüklenir ve bellekte tutulur (yükleme ekranında önceden hazırlanır). */
object Art {
    private val cache = HashMap<Int, Bitmap>()

    val preloadList = intArrayOf(
        R.drawable.logo,
        R.drawable.bg_sokak,
        R.drawable.bg_apartman,
        R.drawable.char_kapici
    )

    fun get(ctx: Context, id: Int): Bitmap {
        synchronized(cache) {
            val hit = cache[id]
            if (hit != null) return hit
        }
        val bmp = BitmapFactory.decodeResource(ctx.resources, id)
        synchronized(cache) {
            cache[id] = bmp
        }
        return bmp
    }

    /** Arka plan iş parçacığında çağrılır. */
    fun preload(ctx: Context, onProgress: (Float) -> Unit) {
        val n = preloadList.size
        for (i in 0 until n) {
            get(ctx, preloadList[i])
            onProgress((i + 1).toFloat() / n.toFloat())
        }
    }
}

/** Kısık, kısa oyun sesleri. */
object Sfx {
    const val TAP = 0
    const val CLICK = 1
    const val COIN = 2
    const val BUY = 3
    const val QUEST = 4
    const val UNLOCK = 5

    var enabled = true
    private var pool: SoundPool? = null
    private val ids = IntArray(6)

    fun init(ctx: Context) {
        if (pool != null) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val sp = SoundPool.Builder().setMaxStreams(5).setAudioAttributes(attrs).build()
        ids[TAP] = sp.load(ctx, R.raw.sfx_tap, 1)
        ids[CLICK] = sp.load(ctx, R.raw.sfx_click, 1)
        ids[COIN] = sp.load(ctx, R.raw.sfx_coin, 1)
        ids[BUY] = sp.load(ctx, R.raw.sfx_buy, 1)
        ids[QUEST] = sp.load(ctx, R.raw.sfx_quest, 1)
        ids[UNLOCK] = sp.load(ctx, R.raw.sfx_unlock, 1)
        pool = sp
    }

    fun play(kind: Int, volume: Float, rate: Float) {
        if (!enabled) return
        val sp = pool ?: return
        sp.play(ids[kind], volume, volume, 1, 0, rate)
    }

    fun release() {
        pool?.release()
        pool = null
    }
}
