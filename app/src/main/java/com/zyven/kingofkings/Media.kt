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
        R.drawable.char_kapici,
        R.drawable.char_copcu,
        R.drawable.prop_karton,
        R.drawable.portrait_king,
        R.drawable.portrait_queen,
        R.drawable.runner_king,
        R.drawable.runner_coin,
        R.drawable.runner_obstacle1,
        R.drawable.runner_obstacle2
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
    private val tapIds = IntArray(3)
    private var tapN = 0

    fun init(ctx: Context) {
        if (pool != null) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val sp = SoundPool.Builder().setMaxStreams(10).setAudioAttributes(attrs).build()
        ids[TAP] = sp.load(ctx, R.raw.sfx_tap, 1)
        for (i in tapIds.indices) tapIds[i] = sp.load(ctx, R.raw.sfx_tap, 1)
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
        if (kind == TAP) {
            // Art arda dokunmada aynı örnek kesilmesin diye 3 kopya dönüşümlü çalınır.
            tapN = (tapN + 1) % tapIds.size
            sp.play(tapIds[tapN], volume, volume, 1, 0, rate)
        } else {
            sp.play(ids[kind], volume, volume, 1, 0, rate)
        }
    }

    fun release() {
        pool?.release()
        pool = null
    }
}

/** Arka plan müziği: hafif, döngüde çalar. */
object Music {
    var enabled = true
    private var mp: android.media.MediaPlayer? = null

    fun start(ctx: Context) {
        if (!enabled) return
        try {
            if (mp == null) {
                val p = android.media.MediaPlayer.create(ctx.applicationContext, R.raw.bgm_kapici)
                if (p == null) return
                p.isLooping = true
                p.setVolume(0.28f, 0.28f)
                mp = p
            }
            val p2 = mp
            if (p2 != null && !p2.isPlaying) p2.start()
        } catch (e: Exception) {
        }
    }

    fun pause() {
        try {
            val p = mp
            if (p != null && p.isPlaying) p.pause()
        } catch (e: Exception) {
        }
    }

    fun release() {
        try {
            mp?.release()
        } catch (e: Exception) {
        }
        mp = null
    }
}
