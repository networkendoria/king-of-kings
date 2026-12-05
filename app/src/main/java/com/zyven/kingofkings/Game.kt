package com.zyven.kingofkings

import java.util.Locale
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow

/** Sayı biçimleme: 1.2K, 3.45M ... */
object Fmt {
    private val suffix = arrayOf("", "K", "M", "B", "T", "Qa", "Qi", "Sx")

    fun money(v: Double): String {
        if (v.isNaN() || v < 0.0) return "0"
        if (v < 1000.0) return v.toLong().toString()
        return big(v)
    }

    fun rate(v: Double): String {
        if (v.isNaN() || v < 0.0) return "0"
        if (v < 10.0) return String.format(Locale.US, "%.1f", v)
        if (v < 1000.0) return v.toLong().toString()
        return big(v)
    }

    private fun big(v: Double): String {
        var x = v
        var i = 0
        while (x >= 1000.0 && i < suffix.size - 1) {
            x /= 1000.0
            i++
        }
        return String.format(Locale.US, "%.2f%s", x, suffix[i])
    }
}

class GenDef(val name: String, val desc: String, val baseCost: Double, val baseIncome: Double)

class RankDef(
    val name: String,
    val nextName: String,
    val place: String,
    val bgRes: Int,
    val heroRes: Int,
    val gens: List<GenDef>,
    val promoTarget: Double,
    val tapName: String,
    val lines: List<String>,
    val promoStory: String,
    val arrival: String,
    val cardboard: Boolean = false
)

object Ranks {
    val list: List<RankDef> = listOf(
        RankDef(
            name = "Kapıcı",
            nextName = "Çöpçü",
            place = "Apartman",
            bgRes = R.drawable.bg_apartman,
            heroRes = R.drawable.char_kapici,
            gens = listOf(
                GenDef("Merdiveni Süpür", "Her gün aynı merdiven, aynı toz.", 30.0, 0.5),
                GenDef("Postaları Dağıt", "Kapı kapı zarfları teslim et.", 300.0, 4.0),
                GenDef("Çöpleri Topla", "Sabahın köründe çöp torbaları.", 3300.0, 32.0),
                GenDef("Asansörü Boya", "Apartman biraz parlasın.", 35000.0, 240.0),
                GenDef("Apartman Yöneticisi", "Aidatı toplayan kişi artık sensin.", 400000.0, 1800.0)
            ),
            promoTarget = 2_500_000.0,
            tapName = "Daha İyi Süpürge",
            lines = listOf(
                "Merdivenler tertemiz!",
                "Yönetici bugün neşeli.",
                "Posta kutuları dolmuş...",
                "Bir gün bu apartmanın sahibi olurum.",
                "Süpürge elimden hiç düşmüyor."
            ),
            promoStory = "Apartman yöneticisi seni çağırdı: \"Aferin sana! Ama bu apartman artık sana dar. Sokağa çık, mahalleye hizmet et.\"",
            arrival = "Apartman yöneticisine veda ettin."
        ),
        RankDef(
            name = "Çöpçü",
            nextName = "Pazar Esnafı",
            place = "Sokak",
            bgRes = R.drawable.bg_sokak,
            heroRes = R.drawable.char_copcu,
            gens = listOf(
                GenDef("Kutuları Karıştır", "Bir şişe, bir kutu... her şey para eder.", 40.0, 0.7),
                GenDef("Kâğıt Topla", "Eski gazete, karton, kâğıt.", 400.0, 6.0),
                GenDef("Şişe Biriktir", "Depozitolu şişeler köşede bekliyor.", 4500.0, 50.0),
                GenDef("Hurdacıyla Anlaş", "Topladığını kilo hesabıyla sat.", 50000.0, 380.0),
                GenDef("Mahalle Çöp Rotası", "Bütün sokaklar senin rotan.", 550000.0, 2800.0)
            ),
            promoTarget = 6_000_000.0,
            tapName = "Daha Büyük Çuval",
            lines = listOf(
                "Bu sokak bana emanet.",
                "Kutuda neler var bakalım...",
                "Karton bulursam kıymetli.",
                "Herkes çöpe bakar, ben fırsata.",
                "Bir gün kral olacağım!"
            ),
            promoStory = "Pazar yerinin esnafları seni tanıyor artık: \"Sen çalışkan birisin. Gel, tezgâh aç!\"",
            arrival = "Sokaklar artık senin. Çöpün arasında fırsat var!",
            cardboard = true
        ),
        RankDef(
            name = "Pazar Esnafı",
            nextName = "Köy Muhtarı",
            place = "Pazar Yeri",
            bgRes = R.drawable.bg_pazar,
            heroRes = R.drawable.char_esnaf,
            gens = listOf(
                GenDef("Tezgâhı Kur", "Sabah erkenden kasa, branda, terazi.", 60.0, 0.5),
                GenDef("Meyve Sat", "Taze mevsim meyvesi, tatlı fiyat.", 650.0, 4.5),
                GenDef("Müşteri Kazan", "Bir kere gelen, yine gelir.", 7500.0, 40.0),
                GenDef("Toptancıyla Anlaş", "Mal sana uygun fiyata gelsin.", 90000.0, 310.0),
                GenDef("Esnaf Başı Ol", "Pazar yerinin sözü artık sende.", 1050000.0, 2400.0)
            ),
            promoTarget = 18_000_000.0,
            tapName = "Daha Hızlı Terazi",
            lines = listOf(
                "Taze taze, gelin bakın!",
                "Kilosu on lira, kaçırmayın!",
                "Pazarın en güzel tezgâhı bu.",
                "Müşteri velinimettir.",
                "Bir gün muhtar bile benden alışveriş yapar."
            ),
            promoStory = "Köyün muhtarı pazarda gezerken tezgâhına uğradı: \"Böyle çalışkan bir esnafı köyümüzde görmek isterim. Gel, köye hizmet et!\"",
            arrival = "Pazarın kalabalığına karıştın. Tezgâhın seni bekliyor!"
        ),
        RankDef(
            name = "Köy Muhtarı",
            nextName = "Taç",
            place = "Köy Meydanı",
            bgRes = R.drawable.bg_koy,
            heroRes = R.drawable.char_muhtar,
            gens = listOf(
                GenDef("Meydanı Düzenle", "Çınarın altı herkesin buluşma yeri.", 90.0, 0.6),
                GenDef("Dilekçeleri Dinle", "Herkesin bir derdi var.", 1000.0, 6.0),
                GenDef("Yol ve Su İşleri", "Çeşme aksın, yol düzgün olsun.", 12000.0, 52.0),
                GenDef("Köy Odası Toplantısı", "Kararlar çay eşliğinde alınır.", 150000.0, 420.0),
                GenDef("Köy Bayramı", "Bütün köy sana teşekkür ediyor.", 1800000.0, 3300.0)
            ),
            promoTarget = 40_000_000.0,
            tapName = "Daha Büyük Mühür",
            lines = listOf(
                "Köyün derdi benim derdim.",
                "Çay demlendi, gelin oturun.",
                "Bu yol bu sene yapılacak, söz.",
                "Muhtarlık bir makam değil, bir emanet.",
                "Köyden krallığa giden yol uzun..."
            ),
            promoStory = "Köylüler çınarın altında toplandı. Yaşlı bir amca elinde bir taç tutuyor: \"Bu köy seni kral yapmak istiyor. Ama gerçek krallık hâlâ uzakta. Tacı tak, adın seninle başa dönsün.\"",
            arrival = "Köy seni muhtar seçti. Çınarın altında çay hazır!"
        )
    )
}

/** Oyun kuralları. Ekranla ilgisi yok, sadece sayılar. */
class Game(val save: SaveData) {
    companion object {
        const val GROWTH = 1.15
        const val MODE_MAX = -1
        val MILESTONES = intArrayOf(25, 50, 100, 200, 400)
        const val TAP_BASE_COST = 100.0
        const val OFFLINE_CAP_SEC = 86_400.0   // en fazla 24 saat sayılır
        const val OFFLINE_PER_SEC = 40.0 // oyun kapalıyken her saniye için sabit kazanç (₺)
        const val TAP_COST_GROWTH = 2.6
        const val TAP_MAX_LEVEL = 40
        const val CROWN_BONUS = 0.5
        const val CROWN_UNIT = 60_000_000.0
    }

    val rank: RankDef get() = Ranks.list[save.rank.coerceIn(0, Ranks.list.size - 1)]

    fun milestoneMult(owned: Int): Double {
        var m = 1.0
        for (x in MILESTONES) if (owned >= x) m *= 2.0
        return m
    }

    /** Bir sonraki çarpan eşiği, yoksa -1. */
    fun nextMilestone(owned: Int): Int {
        for (x in MILESTONES) if (owned < x) return x
        return -1
    }

    private fun globalMult(): Double = (1.0 + save.crowns * CROWN_BONUS) * (1.0 + 0.25 * save.rank)

    fun perUnit(i: Int): Double {
        val def = rank.gens[i]
        return def.baseIncome * milestoneMult(save.gens[i]) * globalMult()
    }

    fun genIncome(i: Int): Double = perUnit(i) * save.gens[i]

    fun incomePerSec(): Double {
        var s = 0.0
        for (i in rank.gens.indices) s += genIncome(i)
        return s
    }

    fun tapValue(): Double = (1.0 + save.tapLevel) * globalMult() + incomePerSec() * 0.03

    private fun add(v: Double) {
        save.money += v
        save.runEarned += v
        save.totalEarned += v
        save.life += v
        save.dEarn += v
    }

    /** Görev ödülü gibi, kazanç sayılmayan para. */
    fun grant(v: Double) {
        save.money += v
    }

    /** Gün değiştiyse günlük görev sayaçlarını sıfırlar. */
    fun rollDay(nowMs: Long) {
        val off = java.util.TimeZone.getDefault().getOffset(nowMs)
        val day = ((nowMs + off) / 86_400_000L).toInt()
        if (day > save.dayKey) {
            save.dayKey = day
            save.dTaps = 0L
            save.dBuys = 0L
            save.dEarn = 0.0
            save.dClaim = 0
        }
    }

    /** Oyun kapalıyken geçen süre için kazanç (her saniye için sabit ₺; çalışan sayısı ya da çarpanlar etkilemez). Kazanılan parayı döndürür. */
    fun applyOffline(seconds: Double): Double {
        var s = seconds
        if (s < 60.0) return 0.0
        if (s > OFFLINE_CAP_SEC) s = OFFLINE_CAP_SEC
        val v = OFFLINE_PER_SEC * s
        add(v)
        return v
    }

    /** Profil XP'si: toplam kazancın logaritması (her ×10 kazanç yaklaşık 100 XP) + alınan her görev için 25 XP, her başarım için 40 XP. Sadece görseldir, dengeyi etkilemez. */
    fun xp(): Int {
        val a = (30.0 * ln(1.0 + save.totalEarned / 500.0) / ln(2.0)).toInt()
        return a + 25 * java.lang.Long.bitCount(save.qDone) + Achievements.XP * java.lang.Long.bitCount(save.ach)
    }

    fun level(): Int = xp() / 100 + 1

    fun levelFrac(): Float = (xp() % 100) / 100f

    fun tap(): Double {
        val v = tapValue()
        add(v)
        save.taps++
        save.dTaps++
        return v
    }

    // Mini oyun ödülü: geçici kazanç çarpanı. Kayıtta tutulmaz, yalnızca bu oturum için geçerlidir.
    @Volatile var boostUntil = 0L
    @Volatile var boostMult = 1.0

    fun boostActive(nowElapsed: Long): Boolean = boostUntil > nowElapsed

    fun boostLeftSec(nowElapsed: Long): Double =
        if (boostActive(nowElapsed)) (boostUntil - nowElapsed) / 1000.0 else 0.0

    /** Mini oyun ödülü olarak geçici kazanç çarpanı verir (yenisi eskisinin üstüne eklenmez, üst sınırla değiştirir). */
    fun grantBoost(mult: Double, seconds: Double) {
        val now = android.os.SystemClock.elapsedRealtime()
        val until = now + (seconds * 1000.0).toLong()
        if (!boostActive(now) || until > boostUntil) {
            boostMult = mult
        }
        if (until > boostUntil) boostUntil = until
    }

    fun effectiveIncomePerSec(): Double {
        val base = incomePerSec()
        val now = android.os.SystemClock.elapsedRealtime()
        return if (boostActive(now)) base * boostMult else base
    }

    fun update(dt: Double) {
        val inc = effectiveIncomePerSec()
        if (inc > 0.0) add(inc * dt)
    }

    fun bulkCost(i: Int, k: Int): Double {
        val def = rank.gens[i]
        val owned = save.gens[i]
        return def.baseCost * GROWTH.pow(owned.toDouble()) * (GROWTH.pow(k.toDouble()) - 1.0) / (GROWTH - 1.0)
    }

    fun maxAffordable(i: Int): Int {
        val def = rank.gens[i]
        val c0 = def.baseCost * GROWTH.pow(save.gens[i].toDouble())
        if (save.money < c0) return 0
        var k = floor(ln(1.0 + save.money * (GROWTH - 1.0) / c0) / ln(GROWTH)).toInt()
        while (k > 0 && bulkCost(i, k) > save.money) k--
        return k
    }

    /** Seçilen alım moduna göre şu an kaç adet alınabilir. */
    fun buyCount(i: Int, mode: Int): Int {
        val m = maxAffordable(i)
        return if (mode == MODE_MAX) m else if (m < mode) m else mode
    }

    fun buy(i: Int, mode: Int): Boolean {
        val k = buyCount(i, mode)
        if (k < 1) return false
        val c = bulkCost(i, k)
        if (save.money < c) return false
        save.money -= c
        save.gens[i] += k
        save.buys += k
        save.dBuys += k
        return true
    }

    fun tapUpgradeCost(): Double = TAP_BASE_COST * TAP_COST_GROWTH.pow(save.tapLevel.toDouble())

    fun tapMaxed(): Boolean = save.tapLevel >= TAP_MAX_LEVEL

    fun buyTapUpgrade(): Boolean {
        if (tapMaxed()) return false
        val c = tapUpgradeCost()
        if (save.money < c) return false
        save.money -= c
        save.tapLevel++
        return true
    }

    /** Bahşiş gibi kazanç sayılan anlık para. */
    fun bonus(v: Double) {
        add(v)
    }

    fun hasNextRank(): Boolean = save.rank + 1 < Ranks.list.size

    fun canPromote(): Boolean = hasNextRank() && save.runEarned >= rank.promoTarget

    /** Yeni rütbeye geçer: işler ve süpürge sıfırlanır, kalıcı +%25 bonus kazanılır. */
    fun promote(): Boolean {
        if (!canPromote()) return false
        save.rank++
        for (i in save.gens.indices) save.gens[i] = 0
        save.tapLevel = 0
        save.runEarned = 0.0
        save.money = rank.gens[0].baseCost
        return true
    }

    /** Son rütbedeyken hedefe ulaşıldıysa Taç giyilebilir. */
    fun canCrown(): Boolean = !hasNextRank() && save.runEarned >= rank.promoTarget

    /** Şimdi giyilirse kazanılacak Taç sayısı (daha çok kazandıkça artar). */
    fun crownGain(): Int {
        val n = floor(kotlin.math.sqrt(save.life / CROWN_UNIT)).toInt()
        return if (n < 1) 1 else n
    }

    /** Bir sonraki Taç adedi için gereken toplam kazanç. */
    fun crownNextAt(): Double {
        val n = (crownGain() + 1).toDouble()
        return CROWN_UNIT * n * n
    }

    /** Taç giyer: rütbe başa döner, Taçlar kalıcıdır. */
    fun crown(): Boolean {
        if (!canCrown()) return false
        save.crowns += crownGain()
        save.rank = 0
        for (i in save.gens.indices) save.gens[i] = 0
        save.tapLevel = 0
        save.runEarned = 0.0
        save.life = 0.0
        save.money = rank.gens[0].baseCost
        return true
    }

    fun promoProgress(): Double {
        val t = rank.promoTarget
        return if (t <= 0.0) 0.0 else (save.runEarned / t).coerceIn(0.0, 1.0)
    }
}
