package com.zyven.kingofkings

/** kind: 0 dokunma, 1 toplam kazanç, 2 toplam iş sayısı, 3 süpürge seviyesi, 4 saniyelik gelir, 5 rütbe, 6 Taç sayısı, 10+i = i. işten adet, 20 bugün dokunma, 21 bugün alım, 22 bugün kazanç */
class QuestDef(
    val id: Int,
    val title: String,
    val desc: String,
    val kind: Int,
    val target: Double,
    val base: Double,
    val secs: Double
)

object Quests {
    const val K_TAPS = 0
    const val K_EARN = 1
    const val K_JOBS = 2
    const val K_TAPLV = 3
    const val K_INCOME = 4
    const val K_GEN = 10
    const val K_RANK = 5
    const val K_CROWNS = 6
    const val K_BUYS = 7
    const val K_ANYGEN = 30
    const val K_LAST = 31
    const val K_DTAPS = 20
    const val K_DBUYS = 21
    const val K_DEARN = 22

    val perm: List<QuestDef> = listOf(
        QuestDef(0, "İlk Adım", "Karaktere 30 kez dokun", K_TAPS, 30.0, 50.0, 0.0),
        QuestDef(1, "Çalışkan Eller", "Toplam 100 kez dokun", K_TAPS, 100.0, 120.0, 0.0),
        QuestDef(2, "Ekip Kuruluyor", "Toplam 10 iş birimi satın al", K_JOBS, 10.0, 200.0, 20.0),
        QuestDef(3, "Süpürge Ustası", "Dokunma yükseltmeni 3. seviyeye çıkar", K_TAPLV, 3.0, 350.0, 30.0),
        QuestDef(4, "Küçük Servet", "Toplam ₺5.000 kazan", K_EARN, 5000.0, 600.0, 40.0),
        QuestDef(5, "Uzmanlaşma", "Aynı işten 10 adet sahip ol", K_ANYGEN, 10.0, 900.0, 60.0),
        QuestDef(6, "Çalışma Düzeni", "Saniyede ₺100 gelire ulaş", K_INCOME, 100.0, 2500.0, 60.0),
        QuestDef(7, "Bin Dokunuş", "Toplam 1.000 kez dokun", K_TAPS, 1000.0, 3000.0, 60.0),
        QuestDef(8, "Patronluk", "Sıradaki son işi de aç", K_LAST, 1.0, 8000.0, 120.0),
        QuestDef(9, "Yarım Milyon", "Toplam ₺500.000 kazan", K_EARN, 500000.0, 20000.0, 300.0),
        QuestDef(10, "Terfi Yolunda", "Toplam ₺2.500.000 kazan", K_EARN, 2500000.0, 60000.0, 600.0),
        QuestDef(11, "Sokağa Çıktın", "Çöpçü ol", K_RANK, 1.0, 400.0, 0.0),
        QuestDef(12, "Tezgâh Açtın", "Pazar Esnafı ol", K_RANK, 2.0, 1200.0, 0.0),
        QuestDef(13, "Köyün Seçtiği", "Köy Muhtarı ol", K_RANK, 3.0, 3500.0, 0.0),
        QuestDef(14, "Taçlı Başlangıç", "İlk Tacını giy", K_CROWNS, 1.0, 10000.0, 0.0)
    )

    val daily: List<QuestDef> = listOf(
        QuestDef(0, "Günlük Dokunuş", "Bugün 150 kez dokun", K_DTAPS, 150.0, 100.0, 90.0),
        QuestDef(1, "Günlük Alışveriş", "Bugün 5 iş birimi satın al", K_DBUYS, 5.0, 150.0, 120.0),
        QuestDef(2, "Günlük Kazanç", "Bugün ₺5.000 kazan", K_DEARN, 5000.0, 250.0, 150.0)
    )

    fun progress(g: Game, q: QuestDef): Double {
        val s = g.save
        return when {
            q.kind == K_TAPS -> s.taps.toDouble()
            q.kind == K_EARN -> s.totalEarned
            q.kind == K_JOBS -> {
                var n = 0
                for (x in s.gens) n += x
                n.toDouble()
            }
            q.kind == K_ANYGEN -> {
                var mx = 0
                for (x in s.gens) if (x > mx) mx = x
                mx.toDouble()
            }
            q.kind == K_LAST -> s.gens[4].toDouble()
            q.kind == K_TAPLV -> s.tapLevel.toDouble()
            q.kind == K_RANK -> s.rank.toDouble()
            q.kind == K_CROWNS -> s.crowns.toDouble()
            q.kind == K_BUYS -> s.buys.toDouble()
            q.kind == K_INCOME -> g.incomePerSec()
            q.kind >= K_GEN && q.kind < K_DTAPS -> s.gens[(q.kind - K_GEN).coerceIn(0, GEN_MAX - 1)].toDouble()
            q.kind == K_DTAPS -> s.dTaps.toDouble()
            q.kind == K_DBUYS -> s.dBuys.toDouble()
            q.kind == K_DEARN -> s.dEarn
            else -> 0.0
        }
    }

    fun fraction(g: Game, q: QuestDef): Float {
        val f = progress(g, q) / q.target
        return if (f < 0.0) 0f else if (f > 1.0) 1f else f.toFloat()
    }

    fun isDone(g: Game, q: QuestDef): Boolean = progress(g, q) >= q.target

    fun isClaimed(g: Game, q: QuestDef, daily: Boolean): Boolean {
        return if (daily) (g.save.dClaim shr q.id) and 1 == 1 else (g.save.qDone shr q.id) and 1L == 1L
    }

    fun reward(g: Game, q: QuestDef): Double = q.base + g.incomePerSec() * q.secs

    /** Ödülü verir ve verilen parayı döndürür. */
    fun claim(g: Game, q: QuestDef, daily: Boolean): Double {
        if (isClaimed(g, q, daily) || !isDone(g, q)) return 0.0
        val r = reward(g, q)
        g.grant(r)
        if (daily) g.save.dClaim = g.save.dClaim or (1 shl q.id) else g.save.qDone = g.save.qDone or (1L shl q.id)
        return r
    }

    fun anyClaimable(g: Game): Boolean {
        for (q in perm) if (!isClaimed(g, q, false) && isDone(g, q)) return true
        for (q in daily) if (!isClaimed(g, q, true) && isDone(g, q)) return true
        return false
    }
}

/** Zor, uzun vadeli başarımlar. Ödülü rozet ve XP'dir (para yok). Şartı sağlanınca kendiliğinden kazanılır. */
object Achievements {
    const val XP = 40

    val list: List<QuestDef> = listOf(
        QuestDef(0, "On Bin Dokunuş", "Toplam 10.000 kez dokun", Quests.K_TAPS, 10_000.0, 0.0, 0.0),
        QuestDef(1, "Yüz Bin Dokunuş", "Toplam 100.000 kez dokun", Quests.K_TAPS, 100_000.0, 0.0, 0.0),
        QuestDef(2, "Alışveriş Tutkunu", "Toplam 1.000 iş birimi satın al", Quests.K_BUYS, 1_000.0, 0.0, 0.0),
        QuestDef(3, "Büyük İmparatorluk", "Toplam 10.000 iş birimi satın al", Quests.K_BUYS, 10_000.0, 0.0, 0.0),
        QuestDef(4, "Süpürge Efendisi", "Dokunma yükseltmeni 20. seviyeye çıkar", Quests.K_TAPLV, 20.0, 0.0, 0.0),
        QuestDef(5, "Dokunmanın Sınırı", "Dokunma yükseltmeni 40. seviyeye çıkar", Quests.K_TAPLV, 40.0, 0.0, 0.0),
        QuestDef(6, "Uzmanın Uzmanı", "Aynı işten 100 adet sahip ol", Quests.K_ANYGEN, 100.0, 0.0, 0.0),
        QuestDef(7, "Usta Kadro", "Aynı işten 400 adet sahip ol", Quests.K_ANYGEN, 400.0, 0.0, 0.0),
        QuestDef(8, "Milyarder", "Toplam ₺1 milyar kazan", Quests.K_EARN, 1e9, 0.0, 0.0),
        QuestDef(9, "Trilyoner", "Toplam ₺1 trilyon kazan", Quests.K_EARN, 1e12, 0.0, 0.0),
        QuestDef(10, "Para Makinesi", "Saniyede ₺100.000 gelire ulaş", Quests.K_INCOME, 1e5, 0.0, 0.0),
        QuestDef(11, "Altın Çağ", "Saniyede ₺10 milyon gelire ulaş", Quests.K_INCOME, 1e7, 0.0, 0.0),
        QuestDef(12, "Taç Koleksiyoncusu", "5 Taç topla", Quests.K_CROWNS, 5.0, 0.0, 0.0),
        QuestDef(13, "Taçların Efendisi", "25 Taç topla", Quests.K_CROWNS, 25.0, 0.0, 0.0)
    )

    fun has(g: Game, a: QuestDef): Boolean = (g.save.ach shr a.id) and 1L == 1L

    /** Şartı sağlanan yeni başarımları kaydeder ve listesini döndürür. */
    fun check(g: Game): List<QuestDef> {
        var out: ArrayList<QuestDef>? = null
        for (a in list) {
            if (has(g, a)) continue
            if (Quests.progress(g, a) >= a.target) {
                g.save.ach = g.save.ach or (1L shl a.id)
                if (out == null) out = ArrayList()
                out.add(a)
            }
        }
        return out ?: emptyList()
    }
}
