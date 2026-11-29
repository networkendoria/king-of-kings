package com.zyven.kingofkings

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

private val C_BG = Color.parseColor("#1B0A10")
private val C_PANEL = Color.parseColor("#240D15")
private val C_CARD = Color.parseColor("#33141F")
private val C_CARD2 = Color.parseColor("#3F1A28")
private val C_GOLD = Color.parseColor("#F2B632")
private val C_GOLD_DARK = Color.parseColor("#A9741B")
private val C_TEXT = Color.parseColor("#F5E9DA")
private val C_SUB = Color.parseColor("#B79C97")
private val C_RED = Color.parseColor("#FF6B6B")

private val NAME_RE = Regex("^[\\p{L}\\p{N} _]{3,16}$")
private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

private const val KOD_BILGI =
    "Kayıt kodu, ilerlemenin kendisidir. Oyunu silip tekrar yüklersen ya da telefon değiştirirsen " +
        "bu kodu girerek kaldığın yerden devam edersin.\n\n" +
        "• Kodu güvenli bir yere kaydet (notlar, kendine mesaj).\n" +
        "• Kodu kimseyle paylaşma: kodu bilen biri ilerlemeni yükleyebilir.\n" +
        "• Kod, kopyaladığın andaki ilerlemeyi içerir. Çok ilerledikten sonra yeni kod kopyala.\n" +
        "• Kodu kaybedersen ilerlemeni geri getirmeyi garanti edemeyiz."

class MainActivity : Activity() {

    private class Row(val title: TextView, val sub: TextView, val btn: Button)

    private lateinit var store: SaveStore
    private var game: Game? = null
    private val ui = Handler(Looper.getMainLooper())
    private var back: (() -> Boolean)? = null
    private var buyMode = 1

    private val rows = ArrayList<Row>()
    private var tapRow: Row? = null
    private var promoRow: Row? = null
    private var modeBtn: Button? = null

    private val autosave = object : Runnable {
        override fun run() {
            saveNow()
            ui.postDelayed(this, 10000)
        }
    }

    private val refresher = object : Runnable {
        override fun run() {
            refreshPanel()
            ui.postDelayed(this, 250)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = SaveStore(this)
        val s = store.load()
        if (s == null) showIntro() else startGame(s)
    }

    override fun onPause() {
        super.onPause()
        saveNow()
        stopLoops()
    }

    override fun onResume() {
        super.onResume()
        if (game != null) startLoops()
    }

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onBackPressed() {
        val b = back
        if (b != null && b()) return
        super.onBackPressed()
    }

    // ---------- yardımcılar ----------

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int, stroke: Int = 0): GradientDrawable {
        val d = GradientDrawable()
        d.setColor(color)
        d.cornerRadius = dp(radius).toFloat()
        if (stroke != 0) d.setStroke(dp(1), stroke)
        return d
    }

    private fun label(text: String, size: Float, color: Int, bold: Boolean): TextView {
        val t = TextView(this)
        t.text = text
        t.textSize = size
        t.setTextColor(color)
        if (bold) t.setTypeface(null, Typeface.BOLD)
        return t
    }

    private fun button(text: String, primary: Boolean): Button {
        val b = Button(this)
        b.text = text
        b.setAllCaps(false)
        b.stateListAnimator = null
        b.setTextColor(if (primary) C_BG else C_TEXT)
        b.background = rounded(if (primary) C_GOLD else C_CARD2, 14, if (primary) 0 else C_GOLD_DARK)
        b.setPadding(dp(16), dp(12), dp(16), dp(12))
        b.textSize = 16f
        b.setTypeface(null, Typeface.BOLD)
        return b
    }

    private fun input(hint: String): EditText {
        val e = EditText(this)
        e.hint = hint
        e.setHintTextColor(C_SUB)
        e.setTextColor(C_TEXT)
        e.background = rounded(C_CARD2, 12, C_GOLD_DARK)
        e.setPadding(dp(14), dp(12), dp(14), dp(12))
        return e
    }

    private fun lp(top: Int = 0, width: Int = MATCH): LinearLayout.LayoutParams {
        val p = LinearLayout.LayoutParams(width, WRAP)
        p.topMargin = dp(top)
        return p
    }

    private fun column(): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.gravity = Gravity.CENTER_HORIZONTAL
        c.setPadding(dp(24), dp(24), dp(24), dp(24))
        return c
    }

    private fun setScreen(content: View) {
        val sv = ScrollView(this)
        sv.setBackgroundColor(C_BG)
        sv.isFillViewport = true
        sv.addView(content, ViewGroup.LayoutParams(MATCH, WRAP))
        setContentView(sv)
    }

    private fun toast(s: String) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show()
    }

    private fun saveNow() {
        val g = game ?: return
        store.save(g.save)
    }

    private fun startLoops() {
        ui.removeCallbacks(autosave)
        ui.removeCallbacks(refresher)
        ui.postDelayed(autosave, 10000)
        ui.post(refresher)
    }

    private fun stopLoops() {
        ui.removeCallbacks(autosave)
        ui.removeCallbacks(refresher)
    }

    // ---------- giriş ekranları ----------

    private fun showIntro() {
        stopLoops()
        game = null
        back = null
        val col = column()
        col.gravity = Gravity.CENTER
        val logo = ImageView(this)
        logo.setImageResource(R.drawable.logo)
        logo.adjustViewBounds = true
        val lw = (resources.displayMetrics.widthPixels * 0.8f).toInt()
        col.addView(logo, LinearLayout.LayoutParams(lw, WRAP))

        val tag = label("Kapıcıdan Kralın Kralına", 16f, C_GOLD, true)
        tag.gravity = Gravity.CENTER
        col.addView(tag, lp(4))

        val bNew = button("Yeni oyuncuyum", true)
        bNew.setOnClickListener { showNewPlayer() }
        col.addView(bNew, lp(32))

        val bHave = button("Hesabım var", false)
        bHave.setOnClickListener { showCode(false) }
        col.addView(bHave, lp(12))

        val note = label("İlerlemen bu telefonda saklanır. Kayıt kodunla başka telefona taşıyabilirsin.", 12f, C_SUB, false)
        note.gravity = Gravity.CENTER
        col.addView(note, lp(20))
        setScreen(col)
    }

    private fun showNewPlayer() {
        back = {
            showIntro()
            true
        }
        val col = column()
        col.gravity = Gravity.CENTER
        col.addView(label("Adın ne?", 26f, C_GOLD, true), lp())
        val sub = label("Oyunda bu isimle anılacaksın.", 14f, C_SUB, false)
        col.addView(sub, lp(4))

        val et = input("Adın (3-16 karakter)")
        et.filters = arrayOf<InputFilter>(InputFilter.LengthFilter(16))
        et.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        et.setSingleLine(true)
        col.addView(et, lp(20))

        val err = label("", 13f, C_RED, false)
        col.addView(err, lp(8))

        val go = button("Başla", true)
        go.setOnClickListener {
            val raw = et.text.toString().trim()
            if (!NAME_RE.matches(raw)) {
                err.text = "İsim 3-16 karakter olmalı; sadece harf, rakam, boşluk ve _ kullanabilirsin."
            } else {
                val d = store.newPlayer(raw)
                startGame(d)
                showCodeInfo()
            }
        }
        col.addView(go, lp(12))

        val bk = button("Geri", false)
        bk.setOnClickListener { showIntro() }
        col.addView(bk, lp(10))
        setScreen(col)
    }

    private fun showCode(fromGame: Boolean) {
        stopLoops()
        back = {
            if (fromGame) {
                showGame()
                startLoops()
            } else {
                showIntro()
            }
            true
        }
        val col = column()
        col.gravity = Gravity.CENTER
        col.addView(label(if (fromGame) "İlerleme yükle" else "Hesabını yükle", 26f, C_GOLD, true), lp())
        val info = label(
            "Kayıt kodunu aşağıya yapıştır. Kodun tamamını, tireleriyle ya da tiresiz girebilirsin.",
            14f, C_SUB, false
        )
        col.addView(info, lp(6))

        val et = input("KK1XX-XXXXX-...")
        et.minLines = 5
        et.gravity = Gravity.TOP
        et.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
            InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        et.setHorizontallyScrolling(false)
        col.addView(et, lp(16))

        val err = label("", 13f, C_RED, false)
        col.addView(err, lp(8))

        val paste = button("Panodan yapıştır", false)
        paste.setOnClickListener {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = cm.primaryClip
            val txt = if (clip != null && clip.itemCount > 0) clip.getItemAt(0).text else null
            if (txt == null) err.text = "Panoda metin yok" else et.setText(txt.toString())
        }
        col.addView(paste, lp(8))

        val load = button("Yükle", true)
        load.setOnClickListener {
            val r = SaveCode.decode(et.text.toString())
            if (r is CodeResult.Err) {
                err.text = r.msg
            } else if (r is CodeResult.Ok) {
                val data = r.data
                if (fromGame) {
                    AlertDialog.Builder(this)
                        .setTitle("Emin misin?")
                        .setMessage("Şu anki ilerlemenin üstüne yazılacak. Önce mevcut kodunu kopyalamak istersen Geri dön.")
                        .setPositiveButton("Evet, yükle") { _, _ -> applyLoaded(data) }
                        .setNegativeButton("Vazgeç", null)
                        .show()
                } else {
                    applyLoaded(data)
                }
            }
        }
        col.addView(load, lp(10))

        val bk = button("Geri", false)
        bk.setOnClickListener {
            if (fromGame) {
                showGame()
                startLoops()
            } else {
                showIntro()
            }
        }
        col.addView(bk, lp(10))
        setScreen(col)
    }

    private fun applyLoaded(d: SaveData) {
        store.save(d)
        startGame(d)
        toast("İlerleme yüklendi. Hoş geldin " + d.name + "!")
    }

    // ---------- kayıt kodu iletişimi ----------

    private fun copyCode() {
        val g = game ?: return
        saveNow()
        val code = SaveCode.encode(g.save)
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("King of Kings kayıt kodu", code))
        toast("Kayıt kodu kopyalandı. Güvenli bir yere yapıştır!")
    }

    private fun showCodeInfo() {
        AlertDialog.Builder(this)
            .setTitle("Kayıt kodun hazır")
            .setMessage(KOD_BILGI)
            .setPositiveButton("Kodu kopyala") { _, _ -> copyCode() }
            .setNegativeButton("Sonra", null)
            .show()
    }

    private fun showMenu() {
        val items = arrayOf<CharSequence>("Kayıt kodunu kopyala", "Kodla ilerleme yükle", "Kayıt kodu nedir?")
        AlertDialog.Builder(this)
            .setTitle("Menü")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> copyCode()
                    1 -> {
                        saveNow()
                        showCode(true)
                    }
                    else -> showCodeInfo()
                }
            }
            .show()
    }

    // ---------- oyun ekranı ----------

    private fun startGame(s: SaveData) {
        game = Game(s)
        showGame()
        startLoops()
    }

    private fun makeRow(list: LinearLayout, onClick: () -> Unit): Row {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.HORIZONTAL
        box.gravity = Gravity.CENTER_VERTICAL
        box.background = rounded(C_CARD, 12, C_GOLD_DARK)
        box.setPadding(dp(12), dp(8), dp(8), dp(8))

        val left = LinearLayout(this)
        left.orientation = LinearLayout.VERTICAL
        val title = label("", 16f, C_TEXT, true)
        val sub = label("", 12f, C_SUB, false)
        left.addView(title)
        left.addView(sub)

        val btn = button("", true)
        btn.textSize = 13f
        btn.setPadding(dp(10), dp(6), dp(10), dp(6))
        btn.minWidth = dp(96)
        btn.setOnClickListener { onClick() }

        box.addView(left, LinearLayout.LayoutParams(0, WRAP, 1f))
        box.addView(btn, LinearLayout.LayoutParams(WRAP, WRAP))

        val p = LinearLayout.LayoutParams(MATCH, WRAP)
        p.topMargin = dp(8)
        list.addView(box, p)
        return Row(title, sub, btn)
    }

    private fun showGame() {
        val g = game ?: return
        back = null

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(C_BG)
        root.addView(GameView(this, g), LinearLayout.LayoutParams(MATCH, 0, 0.9f))

        val panel = LinearLayout(this)
        panel.orientation = LinearLayout.VERTICAL
        panel.setBackgroundColor(C_PANEL)
        panel.setPadding(dp(10), dp(8), dp(10), dp(8))

        val head = LinearLayout(this)
        head.orientation = LinearLayout.HORIZONTAL
        val mode = button("Alım ×1", false)
        mode.textSize = 14f
        mode.setPadding(dp(8), dp(6), dp(8), dp(6))
        val menu = button("Menü", false)
        menu.textSize = 14f
        menu.setPadding(dp(8), dp(6), dp(8), dp(6))
        val lpm = LinearLayout.LayoutParams(0, WRAP, 1f)
        val lpn = LinearLayout.LayoutParams(0, WRAP, 1f)
        lpn.leftMargin = dp(8)
        head.addView(mode, lpm)
        head.addView(menu, lpn)
        panel.addView(head, LinearLayout.LayoutParams(MATCH, WRAP))
        modeBtn = mode
        mode.setOnClickListener {
            buyMode = if (buyMode == 1) 10 else if (buyMode == 10) Game.MODE_MAX else 1
            mode.text = if (buyMode == Game.MODE_MAX) "Alım Maks" else "Alım ×" + buyMode
            refreshPanel()
        }
        menu.setOnClickListener { showMenu() }
        mode.text = if (buyMode == Game.MODE_MAX) "Alım Maks" else "Alım ×" + buyMode

        val sv = ScrollView(this)
        val list = LinearLayout(this)
        list.orientation = LinearLayout.VERTICAL
        sv.addView(list, ViewGroup.LayoutParams(MATCH, WRAP))
        panel.addView(sv, LinearLayout.LayoutParams(MATCH, 0, 1f))
        root.addView(panel, LinearLayout.LayoutParams(MATCH, 0, 1.1f))

        rows.clear()
        tapRow = makeRow(list) {
            if (g.buyTapUpgrade()) {
                refreshPanel()
                saveNow()
            }
        }
        for (i in g.rank.gens.indices) {
            rows.add(makeRow(list) {
                if (g.buy(i, buyMode)) {
                    refreshPanel()
                    saveNow()
                }
            })
        }
        promoRow = makeRow(list) { }

        setContentView(root)
        refreshPanel()
    }

    private fun refreshPanel() {
        val g = game ?: return
        val rank = g.rank

        for (i in rows.indices) {
            if (i >= rank.gens.size) break
            val r = rows[i]
            val def = rank.gens[i]
            val owned = g.save.gens[i]
            val n = g.buyCount(i, buyMode)
            val k = if (n < 1) 1 else n
            val cost = g.bulkCost(i, k)
            r.title.text = def.name + "  ×" + owned
            val nm = g.nextMilestone(owned)
            var s = def.desc + "\n+" + Fmt.rate(g.perUnit(i)) + "/sn her biri"
            if (owned > 0) s += " · toplam " + Fmt.rate(g.genIncome(i)) + "/sn"
            if (nm > 0) s += " · ×2 için " + nm + " adet"
            r.sub.text = s
            r.btn.text = "Al" + (if (k > 1) " ×" + k else "") + "\n₺" + Fmt.money(cost)
            r.btn.isEnabled = n >= 1
            r.btn.alpha = if (n >= 1) 1f else 0.45f
        }

        val tr = tapRow
        if (tr != null) {
            tr.title.text = rank.tapName + "  Sv " + g.save.tapLevel
            tr.sub.text = "Dokunuş başına +" + Fmt.rate(g.tapValue())
            if (g.tapMaxed()) {
                tr.btn.text = "MAKS"
                tr.btn.isEnabled = false
                tr.btn.alpha = 0.45f
            } else {
                val ok = g.save.money >= g.tapUpgradeCost()
                tr.btn.text = "Geliştir\n₺" + Fmt.money(g.tapUpgradeCost())
                tr.btn.isEnabled = ok
                tr.btn.alpha = if (ok) 1f else 0.45f
            }
        }

        val pr = promoRow
        if (pr != null) {
            pr.title.text = "Terfi: " + rank.nextName
            pr.sub.text = "Hedef: ₺" + Fmt.money(rank.promoTarget) + " kazanç · %" + (g.promoProgress() * 100.0).toInt()
            pr.btn.text = "Yakında"
            pr.btn.isEnabled = false
            pr.btn.alpha = 0.45f
        }
    }
}
