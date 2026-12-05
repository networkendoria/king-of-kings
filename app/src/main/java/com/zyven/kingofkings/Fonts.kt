package com.zyven.kingofkings

import android.content.Context
import android.graphics.Typeface

/** Özel yazı tipleri (assets/fonts). Yüklenemezse sistem yazı tipine düşer. SIL OFL lisanslı: Cinzel, Cinzel Decorative. */
object Fonts {
    private var deco: Typeface? = null
    private var cin: Typeface? = null

    private fun load(ctx: Context, path: String): Typeface =
        try {
            Typeface.createFromAsset(ctx.applicationContext.assets, path)
        } catch (e: Throwable) {
            Typeface.DEFAULT_BOLD
        }

    /** Ana başlıklar. */
    fun deco(ctx: Context): Typeface {
        val d = deco
        if (d != null) return d
        val t = load(ctx, "fonts/CinzelDecorative-Bold.ttf")
        deco = t
        return t
    }

    /** Kart başlıkları, düğmeler. */
    fun cinzel(ctx: Context): Typeface {
        val d = cin
        if (d != null) return d
        val t = load(ctx, "fonts/Cinzel.ttf")
        cin = t
        return t
    }
}
