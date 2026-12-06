package com.zyven.kingofkings

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import java.util.zip.CRC32
import java.util.zip.DataFormatException
import java.util.zip.Deflater
import java.util.zip.Inflater

/** Kayıt paketinde ayrılan bina yuvası sayısı (ileride rütbeler büyüdükçe artırılır). */
const val GEN_MAX = 8

const val CODE_PREFIX = "KK1"
private const val B32 = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
private const val MAX_RAW = 65536

/** Oyuncunun tüm ilerlemesi. Sürümlüdür: ileride alan eklense bile eski kodlar yüklenir. */
class SaveData(var playerId: String, var name: String, var createdAt: Long) {
    var money = 0.0
    var runEarned = 0.0
    var totalEarned = 0.0
    var rank = 0
    var gens = IntArray(GEN_MAX)
    var tapLevel = 0
    var taps = 0L
    var crowns = 0
    var story = 0          // görülen hikâye sahneleri (bit 0: Çöpçü'de karton bulma)
    var life = 0.0         // son Taç'tan beri kazanılan toplam para (Taç kazancını belirler)
    var lastSeen = 0L      // güvenilir zaman damgası (ms)
    var tElapsed = 0L      // kayıt anındaki açılıştan beri geçen süre (saat koruması)
    var tBoot = 0          // kayıt anındaki telefon açılış sayısı
    var tBootId = 0        // kayıt anındaki açılış kimliğinin özeti (varsa)
    var avatar = 0         // profil resmi: 0 erkek, 1 kız çöp adam
    var ach = 0L           // kazanılan başarımlar (bit maskesi)
    var tUnver = 0.0       // internetle doğrulanmadan verilen çevrimdışı süre (sn)

    // v2 alanları
    var tut = 5            // öğretici adımı (0-4 sürüyor, 5 bitti). Eski kayıtlar bitmiş sayılır.
    var buys = 0L
    var qDone = 0L         // alınmış kalıcı görevler (bit maskesi)
    var dayKey = 0
    var dTaps = 0L
    var dBuys = 0L
    var dEarn = 0.0
    var dClaim = 0         // alınmış günlük görevler (bit maskesi)
    var wheelDay = -1      // Şans Çarkı'nın son çevrildiği gün (dayKey); farklıysa yeniden çevrilebilir
    var ticketDay = -1     // Hızlı Tıklama'nın son oynandığı gün
    var ticketScore = 0    // Hızlı Tıklama'da bugün alınan en iyi skor (dokunma sayısı)

    // Oyun Salonu (v0.13.0): Kralın Kaçışı ve Okçu Kral sınırsız denenebilir;
    // ödül sadece o günün en iyi skoru geçildiğinde verilir (kötüye kullanmayı önler).
    var runnerBest = 0     // Kralın Kaçışı'nda bugüne dek alınan en yüksek skor (görsel, sadece rekor gösterimi)
    var runnerDay = -1     // Kralın Kaçışı'nda ödülün son hesaplandığı gün (dayKey)
    var runnerDayBest = 0  // Kralın Kaçışı'nda bugünkü en iyi (ödül almış) skor
    var archeryBest = 0
    var archeryDay = -1
    var archeryDayBest = 0

    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("v", VERSION)
        o.put("id", playerId)
        o.put("name", name)
        o.put("created", createdAt)
        o.put("money", money)
        o.put("run", runEarned)
        o.put("total", totalEarned)
        o.put("rank", rank)
        o.put("tap", tapLevel)
        o.put("taps", taps)
        o.put("crowns", crowns)
        o.put("life", life)
        o.put("story", story)
        o.put("seen", lastSeen)
        o.put("tel", tElapsed)
        o.put("tbt", tBoot)
        o.put("tbi", tBootId)
        o.put("tun", tUnver)
        o.put("ach", ach)
        o.put("av", avatar)
        o.put("tut", tut)
        o.put("buys", buys)
        o.put("qdone", qDone)
        o.put("day", dayKey)
        o.put("dtaps", dTaps)
        o.put("dbuys", dBuys)
        o.put("dearn", dEarn)
        o.put("dclaim", dClaim)
        o.put("wday", wheelDay)
        o.put("tkday", ticketDay)
        o.put("tksc", ticketScore)
        o.put("rnbest", runnerBest)
        o.put("rnday", runnerDay)
        o.put("rndbest", runnerDayBest)
        o.put("arbest", archeryBest)
        o.put("arday", archeryDay)
        o.put("ardbest", archeryDayBest)
        val a = JSONArray()
        for (g in gens) a.put(g)
        o.put("gens", a)
        return o
    }

    companion object {
        const val VERSION = 2

        fun cleanName(raw: String): String {
            val s = raw.trim().filter { it.isLetterOrDigit() || it == ' ' || it == '_' }.take(16).trim()
            return if (s.length >= 3) s else "Oyuncu"
        }

        private fun fin(x: Double): Double =
            if (x.isNaN() || x.isInfinite() || x < 0.0) 0.0 else if (x > 1e300) 1e300 else x

        fun fromJson(o: JSONObject): SaveData {
            val ver = o.optInt("v", 0)
            if (ver < 1 || ver > VERSION) throw IllegalArgumentException(T("Bu kod başka bir oyun sürümüne ait"))
            val id = o.optString("id", "")
            if (id.length != 20) throw IllegalArgumentException(T("Kod bozuk"))
            val d = SaveData(id, cleanName(o.optString("name", "")), o.optLong("created", 0L))
            d.money = fin(o.optDouble("money", 0.0))
            d.runEarned = fin(o.optDouble("run", 0.0))
            d.totalEarned = fin(o.optDouble("total", 0.0))
            d.rank = o.optInt("rank", 0).coerceIn(0, 50)
            d.tapLevel = o.optInt("tap", 0).coerceIn(0, 1000)
            d.taps = o.optLong("taps", 0L).coerceAtLeast(0L)
            d.crowns = o.optInt("crowns", 0).coerceIn(0, 1000000)
            d.story = o.optInt("story", 0).coerceIn(0, 255)
            d.life = if (o.has("life")) fin(o.optDouble("life", 0.0)) else d.totalEarned
            d.lastSeen = o.optLong("seen", 0L)
            d.tElapsed = o.optLong("tel", 0L).coerceAtLeast(0L)
            d.tBoot = o.optInt("tbt", 0)
            d.tBootId = o.optInt("tbi", 0)
            d.tUnver = fin(o.optDouble("tun", 0.0))
            d.ach = o.optLong("ach", 0L).coerceAtLeast(0L)
            d.avatar = o.optInt("av", 0).coerceIn(0, 1)
            d.tut = o.optInt("tut", 5).coerceIn(0, 5)
            d.buys = o.optLong("buys", 0L).coerceAtLeast(0L)
            d.qDone = o.optLong("qdone", 0L).coerceAtLeast(0L)
            d.dayKey = o.optInt("day", 0)
            d.dTaps = o.optLong("dtaps", 0L).coerceAtLeast(0L)
            d.dBuys = o.optLong("dbuys", 0L).coerceAtLeast(0L)
            d.dEarn = fin(o.optDouble("dearn", 0.0))
            d.dClaim = o.optInt("dclaim", 0).coerceAtLeast(0)
            d.wheelDay = o.optInt("wday", -1)
            d.ticketDay = o.optInt("tkday", -1)
            d.ticketScore = o.optInt("tksc", 0).coerceIn(0, 100000)
            d.runnerBest = o.optInt("rnbest", 0).coerceIn(0, 10_000_000)
            d.runnerDay = o.optInt("rnday", -1)
            d.runnerDayBest = o.optInt("rndbest", 0).coerceIn(0, 10_000_000)
            d.archeryBest = o.optInt("arbest", 0).coerceIn(0, 10_000_000)
            d.archeryDay = o.optInt("arday", -1)
            d.archeryDayBest = o.optInt("ardbest", 0).coerceIn(0, 10_000_000)
            val a = o.optJSONArray("gens")
            if (a != null) {
                val n = if (a.length() < GEN_MAX) a.length() else GEN_MAX
                for (i in 0 until n) d.gens[i] = a.optInt(i, 0).coerceIn(0, 100000)
            }
            return d
        }
    }
}

/** Cihazda kayıt saklama. */
class SaveStore(context: Context) {
    private val ctx = context.applicationContext
    private val prefs = context.getSharedPreferences("kk_save", Context.MODE_PRIVATE)

    fun load(): SaveData? {
        val s = prefs.getString("save", null) ?: return null
        return try {
            SaveData.fromJson(JSONObject(s))
        } catch (e: Exception) {
            null
        }
    }

    fun save(d: SaveData) {
        TimeGuard.stamp(ctx, d)
        prefs.edit().putString("save", d.toJson().toString()).apply()
    }

    fun newPlayer(name: String): SaveData {
        val d = SaveData(randomId(), SaveData.cleanName(name), System.currentTimeMillis())
        d.tut = 0
        save(d)
        return d
    }

    private fun randomId(): String {
        val r = SecureRandom()
        val sb = StringBuilder()
        for (i in 0 until 20) sb.append(B32[r.nextInt(32)])
        return sb.toString()
    }
}

sealed class CodeResult {
    class Ok(val data: SaveData) : CodeResult()
    class Err(val msg: String) : CodeResult()
}

/**
 * Kayıt kodu: kayıt paketi -> sıkıştır -> sağlama toplamı (CRC32) ekle -> Base32 (karışan harfler yok).
 * Bu aşamada kod ilerlemenin kendisidir (sunucu yok). Sunucu aşamasında rastgele hesap koduna dönüşecek.
 */
object SaveCode {
    fun encode(d: SaveData): String {
        val raw = d.toJson().toString().toByteArray(Charsets.UTF_8)
        val comp = deflate(raw)
        val crc = CRC32()
        crc.update(comp, 0, comp.size)
        val c = crc.value
        val out = ByteArray(comp.size + 4)
        System.arraycopy(comp, 0, out, 0, comp.size)
        out[comp.size] = ((c shr 24) and 0xFF).toByte()
        out[comp.size + 1] = ((c shr 16) and 0xFF).toByte()
        out[comp.size + 2] = ((c shr 8) and 0xFF).toByte()
        out[comp.size + 3] = (c and 0xFF).toByte()
        val full = CODE_PREFIX + b32enc(out)
        val sb = StringBuilder()
        var i = 0
        while (i < full.length) {
            if (i > 0) sb.append('-')
            sb.append(full, i, if (i + 5 < full.length) i + 5 else full.length)
            i += 5
        }
        return sb.toString()
    }

    fun decode(text: String): CodeResult {
        var s = text.uppercase().filter { it.isLetterOrDigit() }
        s = s.replace('O', '0').replace('I', '1').replace('L', '1')
        if (s.isEmpty()) return CodeResult.Err(T("Kod boş"))
        if (!s.startsWith(CODE_PREFIX)) return CodeResult.Err(T("Bu bir King of Kings kayıt kodu değil"))
        val bytes = b32dec(s.substring(CODE_PREFIX.length))
            ?: return CodeResult.Err(T("Koddaki bir karakter hatalı, tekrar kontrol et"))
        if (bytes.size < 8) return CodeResult.Err(T("Kod eksik, tamamını yapıştırdığından emin ol"))
        val n = bytes.size - 4
        val crc = CRC32()
        crc.update(bytes, 0, n)
        val expected = ((bytes[n].toLong() and 0xFF) shl 24) or
            ((bytes[n + 1].toLong() and 0xFF) shl 16) or
            ((bytes[n + 2].toLong() and 0xFF) shl 8) or
            (bytes[n + 3].toLong() and 0xFF)
        if (crc.value != expected) return CodeResult.Err(T("Kod hatalı ya da eksik. Tamamını doğru yapıştırdığından emin ol"))
        val comp = bytes.copyOfRange(0, n)
        val raw = inflate(comp) ?: return CodeResult.Err(T("Kod bozuk"))
        return try {
            CodeResult.Ok(SaveData.fromJson(JSONObject(String(raw, Charsets.UTF_8))))
        } catch (e: IllegalArgumentException) {
            CodeResult.Err(e.message ?: T("Kod bozuk"))
        } catch (e: Exception) {
            CodeResult.Err(T("Kod bozuk"))
        }
    }

    private fun deflate(raw: ByteArray): ByteArray {
        val def = Deflater(Deflater.BEST_COMPRESSION)
        def.setInput(raw)
        def.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        while (!def.finished()) {
            val n = def.deflate(buf)
            out.write(buf, 0, n)
        }
        def.end()
        return out.toByteArray()
    }

    private fun inflate(comp: ByteArray): ByteArray? {
        val inf = Inflater()
        inf.setInput(comp)
        val out = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        try {
            while (!inf.finished()) {
                val n = inf.inflate(buf)
                if (n == 0 && (inf.needsInput() || inf.needsDictionary())) return null
                out.write(buf, 0, n)
                if (out.size() > MAX_RAW) return null
            }
        } catch (e: DataFormatException) {
            return null
        } finally {
            inf.end()
        }
        return out.toByteArray()
    }

    private fun b32enc(data: ByteArray): String {
        val sb = StringBuilder()
        var buffer = 0
        var bits = 0
        for (b in data) {
            buffer = (buffer shl 8) or (b.toInt() and 0xFF)
            bits += 8
            while (bits >= 5) {
                sb.append(B32[(buffer shr (bits - 5)) and 31])
                bits -= 5
            }
            buffer = buffer and ((1 shl bits) - 1)
        }
        if (bits > 0) sb.append(B32[(buffer shl (5 - bits)) and 31])
        return sb.toString()
    }

    private fun b32dec(s: String): ByteArray? {
        val out = ByteArrayOutputStream()
        var buffer = 0
        var bits = 0
        for (c in s) {
            val v = B32.indexOf(c)
            if (v < 0) return null
            buffer = (buffer shl 5) or v
            bits += 5
            if (bits >= 8) {
                out.write((buffer shr (bits - 8)) and 0xFF)
                bits -= 8
                buffer = buffer and ((1 shl bits) - 1)
            }
        }
        return out.toByteArray()
    }
}
