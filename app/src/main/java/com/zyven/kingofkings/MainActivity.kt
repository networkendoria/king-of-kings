package com.zyven.kingofkings

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.Animation
import android.view.animation.ScaleAnimation
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

private val NAME_RE = Regex("^[\\p{L}\\p{N} _]{3,16}$")
private const val SITE_URL = "https://networkendoria.github.io/kok-site-king-of-kings/"
private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

private val KOD_BILGI: String get() =
    T("Kayıt kodu, ilerlemenin bir fotoğrafıdır. Oyunu silip tekrar yüklersen ya da telefon değiştirirsen ") +
        T("bu kodu girerek devam edersin.\n\n") +
        T("• Kod, kopyaladığın andaki ilerlemeyi içerir. Çok ilerledikten sonra Menü'den yeni kod kopyala.\n") +
        T("• Kodu güvenli bir yere kaydet (notlar, kendine mesaj).\n") +
        T("• Kodu kimseyle paylaşma: kodu bilen biri ilerlemeni yükleyebilir.\n") +
        T("• Oyunu güncellerken silmene gerek yok: yeni sürümü üstüne kurman yeterli, ilerleme korunur. Yine de büyük bir güncellemeden önce kodunu kopyalaman iyi olur.\n") +
        T("• Kodu kaybedersen ilerlemeni geri getirmeyi garanti edemeyiz.")

class MainActivity : Activity() {

    private class JobRow(
        val root: LinearLayout,
        val badge: Medallion,
        val title: FitText,
        val sub: TextView,
        val bar: RoyalBar,
        val ms: TextView,
        val btn: RoyalButton
    )

    private lateinit var store: SaveStore
    private lateinit var settings: SharedPreferences
    private lateinit var screen: FrameLayout
    private lateinit var overlay: Overlay
    private val ui = Handler(Looper.getMainLooper())

    private var game: Game? = null
    private var gv: GameView? = null
    private var back: (() -> Boolean)? = null
    private var buyMode = 1
    private var tab = 0
    private var loopsOn = false

    @Volatile
    private var loadProgress = 0f

    // oyun ekranı parçaları
    private var panelHolder: FrameLayout? = null
    private var tabBar: LinearLayout? = null
    private var hintBar: TextView? = null
    private val tabViews = ArrayList<TabView>()
    private val pages = ArrayList<View>()
    private val jobRows = ArrayList<JobRow>()
    private val modeBtns = ArrayList<UiButton>()
    private var modeRow: LinearLayout? = null
    private var modeBtn: RoyalButton? = null
    private var profileBox: ProfileBox? = null
    private var arcadeAwayAt = 0L
    private var lastLevel = -1
    private var achCol: LinearLayout? = null
    private var achSig = ""
    private var tapTitle: TextView? = null
    private var tapSub: TextView? = null
    private var tapBtn: UiButton? = null
    private var promoBar: BarView? = null
    private var promoText: TextView? = null
    private var questCol: LinearLayout? = null
    private var questSig = ""
    private var claimBtns = ArrayList<UiButton>()
    private var soundBtn: ToggleRow? = null
    private var notifBtn: ToggleRow? = null
    private var musicBtn: ToggleRow? = null
    private var lastStep = -1
    private var promoBtn: UiButton? = null
    private var promoNote: TextView? = null
    private var promoNotified = false
    private var kartonCard: LinearLayout? = null
    private var kartonBtn: UiButton? = null
    private var kartonSub: TextView? = null
    private var kartonTick: Runnable? = null
    private var kartonRunning = false
    private var wheelView: WheelView? = null
    private var wheelBtn: RoyalButton? = null
    private var wheelStatus: TextView? = null
    private var wheelSpinning = false
    private var ticketBtn: RoyalButton? = null
    private var ticketStatus: TextView? = null
    private var coach: CoachView? = null
    private var gameRoot: View? = null
    private var updateChecked = false
    private val rectTmp = RectF()
    private val visRect = Rect()

    private val tabStyles = arrayOf(FrameStyle.WINE, FrameStyle.BRONZE, FrameStyle.PARCH, FrameStyle.BRONZE_CARD, FrameStyle.SLATE, FrameStyle.SLATE)
    private val tabNames = arrayOf("Yükseltme", "Geliştirme", "Hedefler", "Başarımlar", "Oyunlar")
    private val buyModes = intArrayOf(1, 5, 20, 25, Game.MODE_MAX)
    private val tabIcons = intArrayOf(Icons.COINS, Icons.UP, Icons.SCROLL, Icons.MEDAL, Icons.DICE)

    private val autosave = object : Runnable {
        override fun run() {
            saveNow()
            ui.postDelayed(this, 10000)
        }
    }

    private val refresher = object : Runnable {
        override fun run() {
            refresh()
            ui.postDelayed(this, 250)
        }
    }

    // ---------- ayarlar ----------

    private var soundOn: Boolean
        get() = settings.getBoolean("sound", true)
        set(v) {
            settings.edit().putBoolean("sound", v).apply()
            Sfx.enabled = v
        }

    private var musicOn: Boolean
        get() = settings.getBoolean("music", true)
        set(v) {
            settings.edit().putBoolean("music", v).apply()
            Music.enabled = v
            if (v) Music.start(this) else Music.pause()
        }

    private var notifOn: Boolean
        get() = settings.getBoolean("notif", true)
        set(v) {
            settings.edit().putBoolean("notif", v).apply()
        }

    // ---------- yaşam döngüsü ----------

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = SaveStore(this)
        settings = getSharedPreferences("kk_settings", Context.MODE_PRIVATE)
        Lang.load(this)
        Sfx.init(this)
        Sfx.enabled = soundOn
        Music.enabled = musicOn

        val root = FrameLayout(this)
        root.setBackgroundColor(Pal.BG)
        screen = FrameLayout(this)
        root.addView(screen, FrameLayout.LayoutParams(MATCH, MATCH))
        val ov = FrameLayout(this)
        root.addView(ov, FrameLayout.LayoutParams(MATCH, MATCH))
        val cv = CoachView(this)
        ov.addView(cv, FrameLayout.LayoutParams(MATCH, MATCH))
        coach = cv
        overlay = Overlay(this, ov)
        setContentView(root)

        showLoading()
    }

    override fun onPause() {
        super.onPause()
        gv?.running = false
        Music.pause()
        saveNow()
        stopLoops()
        val g = game
        if (g != null && g.save.tut >= 5 && notifOn && g.incomePerSec() > 0.0) {
            settings.edit().putString("char", g.rank.name).apply()
            Reminder.scheduleAll(this)
        }
    }

    override fun onResume() {
        super.onResume()
        Reminder.cancelAll(this)
        Music.start(this)
        val g = game
        if (g != null) {
            applyOffline()
            gv?.running = true
            startLoops()
        }
    }

    override fun onDestroy() {
        Music.release()
        stopLoops()
        super.onDestroy()
    }

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onBackPressed() {
        if (overlay.closeTop()) return
        val b = back
        if (b != null && b()) return
        if (game != null && tab != 0 && (game?.save?.tut ?: 0) >= 5) {
            showTab(0)
            return
        }
        super.onBackPressed()
    }

    // ---------- yardımcılar ----------

    private fun dp(v: Int): Int = dpi(v)

    private fun label(text: String, size: Float, color: Int, bold: Boolean): TextView {
        val t = TextView(this)
        t.text = text
        t.textSize = size
        t.setTextColor(color)
        if (bold) t.typeface = if (color == Pal.GOLD && size >= 18f) Fonts.deco(this) else Typeface.DEFAULT_BOLD
        return t
    }

    private fun lp(top: Int = 0, width: Int = MATCH): LinearLayout.LayoutParams {
        val p = LinearLayout.LayoutParams(width, WRAP)
        p.topMargin = dp(top)
        return p
    }

    private fun setScreen(content: View) {
        screen.removeAllViews()
        screen.addView(content, FrameLayout.LayoutParams(MATCH, MATCH))
    }

    private fun saveNow() {
        val g = game ?: return
        store.save(g.save)
    }

    private fun startLoops() {
        if (loopsOn) return
        loopsOn = true
        ui.postDelayed(autosave, 10000)
        ui.post(refresher)
    }

    private fun stopLoops() {
        loopsOn = false
        ui.removeCallbacks(autosave)
        ui.removeCallbacks(refresher)
    }

    private fun setT(t: TextView, s: String) {
        if (t.text.toString() != s) t.text = s
    }

    private fun pulse(v: View, on: Boolean) {
        if (on) {
            if (v.animation == null) {
                val a = ScaleAnimation(
                    1f, 1.07f, 1f, 1.07f,
                    Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f
                )
                a.duration = 500
                a.repeatCount = Animation.INFINITE
                a.repeatMode = Animation.REVERSE
                v.startAnimation(a)
            }
        } else if (v.animation != null) {
            v.clearAnimation()
        }
    }

    /** Arka plan görseli + koyu perde + ortalanmış sütun. */
    private fun backdropPage(): Pair<FrameLayout, LinearLayout> {
        val f = FrameLayout(this)
        val iv = ImageView(this)
        iv.setImageBitmap(Art.get(this, R.drawable.bg_sokak))
        iv.scaleType = ImageView.ScaleType.CENTER_CROP
        f.addView(iv, FrameLayout.LayoutParams(MATCH, MATCH))
        val dim = View(this)
        dim.setBackgroundColor(Color.argb(185, 20, 6, 12))
        f.addView(dim, FrameLayout.LayoutParams(MATCH, MATCH))
        val sc = ScrollView(this)
        sc.isFillViewport = true
        sc.isVerticalScrollBarEnabled = false
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER
        col.setPadding(dp(28), dp(28), dp(28), dp(28))
        sc.addView(col, FrameLayout.LayoutParams(MATCH, WRAP))
        f.addView(sc, FrameLayout.LayoutParams(MATCH, MATCH))
        return Pair(f, col)
    }

    private fun versionName(): String {
        return try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: ""
        } catch (e: Exception) {
            ""
        }
    }

    private fun styledInput(hint: String): EditText {
        val et = EditText(this)
        et.hint = hint
        et.setHintTextColor(Pal.SUB)
        et.setTextColor(Pal.TEXT)
        et.textSize = 16f
        val bg = GradientDrawable()
        bg.setColor(Color.parseColor("#12050A"))
        bg.cornerRadius = dpf(12f)
        bg.setStroke(dp(2), Color.parseColor("#9B6A2A"))
        et.background = bg
        et.setPadding(dp(14), dp(12), dp(14), dp(12))
        return et
    }

    // ---------- yükleme ekranı ----------

    private fun showLoading() {
        back = null
        val f = FrameLayout(this)
        f.setBackgroundColor(Pal.BG)
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER
        val logo = ImageView(this)
        logo.setImageResource(R.drawable.logo)
        logo.adjustViewBounds = true
        val lw = (resources.displayMetrics.widthPixels * 0.62f).toInt()
        col.addView(logo, LinearLayout.LayoutParams(lw, WRAP))
        val bar = BarView(this)
        col.addView(bar, LinearLayout.LayoutParams((lw * 0.9f).toInt(), dp(12)).also { it.topMargin = dp(28) })
        val msg = label(T("Hazırlanıyor..."), 13f, Pal.SUB, false)
        msg.gravity = Gravity.CENTER
        col.addView(msg, lp(10))
        f.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))
        val ver = label("v" + versionName(), 11f, Pal.SUB, false)
        val vlp = FrameLayout.LayoutParams(WRAP, WRAP)
        vlp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        vlp.bottomMargin = dp(18)
        f.addView(ver, vlp)
        setScreen(f)

        loadProgress = 0f
        val appCtx = applicationContext
        Thread {
            Art.preload(appCtx) { p -> loadProgress = p }
        }.start()

        val t0 = System.currentTimeMillis()
        val tick = object : Runnable {
            override fun run() {
                val el = (System.currentTimeMillis() - t0) / 1500f
                val shown = if (loadProgress < el) loadProgress else el
                bar.progress = shown
                if (shown >= 1f) {
                    route()
                } else {
                    ui.postDelayed(this, 30)
                }
            }
        }
        ui.post(tick)
    }

    private fun route() {
        val s = store.load()
        if (s == null) showIntro() else startGame(s)
    }

    // ---------- giriş ----------

    private fun showIntro() {
        stopLoops()
        game = null
        gv = null
        back = null
        val (f, col) = backdropPage()
        val logo = ImageView(this)
        logo.setImageResource(R.drawable.logo)
        logo.adjustViewBounds = true
        val lw = (resources.displayMetrics.widthPixels * 0.7f).toInt()
        col.addView(logo, LinearLayout.LayoutParams(lw, WRAP))

        val tag = label(T("Kapıcıdan Kralın Kralına"), 16f, Pal.GOLD, true)
        tag.gravity = Gravity.CENTER
        col.addView(tag, lp(6))

        val bNew = UiButton(this, T("Yeni oyuncuyum"), FrameStyle.GOLD)
        bNew.textSize = 18f
        bNew.setOnClickListener { showNewPlayer() }
        col.addView(bNew, lp(30))

        val bHave = UiButton(this, T("Hesabım var"), FrameStyle.SLATE)
        bHave.textSize = 18f
        bHave.setOnClickListener { showCode(false) }
        col.addView(bHave, lp(14))

        val note = label(T("İlerlemen bu telefonda saklanır. Kayıt koduyla başka telefona taşıyabilirsin."), 12f, Pal.SUB, false)
        note.gravity = Gravity.CENTER
        col.addView(note, lp(20))
        val ver = label("v" + versionName(), 11f, Pal.SUB, false)
        ver.gravity = Gravity.CENTER
        col.addView(ver, lp(10))
        setScreen(f)
    }

    private fun showNewPlayer() {
        back = {
            showIntro()
            true
        }
        val (f, col) = backdropPage()
        col.addView(label(T("Adın ne?"), 28f, Pal.GOLD, true), lp())
        col.addView(label(T("Oyunda bu isimle anılacaksın."), 14f, Pal.SUB, false), lp(4))

        val et = styledInput(T("Adın (3-16 karakter)"))
        et.filters = arrayOf<InputFilter>(InputFilter.LengthFilter(16))
        et.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        et.setSingleLine(true)
        col.addView(et, lp(22))

        val err = label("", 13f, Pal.RED, false)
        col.addView(err, lp(8))

        val go = UiButton(this, T("Başla"), FrameStyle.GOLD)
        go.setOnClickListener {
            val raw = et.text.toString().trim()
            if (!NAME_RE.matches(raw)) {
                err.text = T("İsim 3-16 karakter olmalı; sadece harf, rakam, boşluk ve _ kullanabilirsin.")
            } else {
                val d = store.newPlayer(raw)
                startGame(d)
            }
        }
        col.addView(go, lp(14))

        val bk = UiButton(this, T("Geri"), FrameStyle.SLATE)
        bk.setOnClickListener { showIntro() }
        col.addView(bk, lp(12))
        setScreen(f)
    }

    private fun showCode(fromGame: Boolean) {
        stopLoops()
        back = {
            if (fromGame) {
                val g = game
                if (g != null) startGame(g.save, false)
            } else {
                showIntro()
            }
            true
        }
        val (f, col) = backdropPage()
        col.addView(label(if (fromGame) T("İlerleme yükle") else T("Hesabını yükle"), 26f, Pal.GOLD, true), lp())
        col.addView(
            label(T("Kayıt kodunu aşağıya yapıştır. Kodun tamamını, tireleriyle ya da tiresiz girebilirsin."), 14f, Pal.SUB, false),
            lp(6)
        )

        val et = styledInput("KK1XX-XXXXX-...")
        et.minLines = 5
        et.gravity = Gravity.TOP
        et.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
            InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        et.setHorizontallyScrolling(false)
        col.addView(et, lp(16))

        val err = label("", 13f, Pal.RED, false)
        col.addView(err, lp(8))

        val paste = UiButton(this, T("Panodan yapıştır"), FrameStyle.SLATE)
        paste.setOnClickListener {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = cm.primaryClip
            val txt = if (clip != null && clip.itemCount > 0) clip.getItemAt(0).text else null
            if (txt == null) err.text = T("Panoda metin yok") else et.setText(txt.toString())
        }
        col.addView(paste, lp(8))

        val load = UiButton(this, T("Yükle"), FrameStyle.GOLD)
        load.setOnClickListener {
            val r = SaveCode.decode(et.text.toString())
            if (r is CodeResult.Err) {
                err.text = r.msg
            } else if (r is CodeResult.Ok) {
                val data = r.data
                if (fromGame) {
                    overlay.modal(
                        T("Emin misin?"),
                        T("Şu anki ilerlemenin üstüne yazılacak. Önce mevcut kodunu kopyalamak istersen Geri dön."),
                        Overlay.Btn(T("Evet, yükle")) { applyLoaded(data) },
                        Overlay.Btn(T("Vazgeç"))
                    )
                } else {
                    applyLoaded(data)
                }
            }
        }
        col.addView(load, lp(10))

        val bk = UiButton(this, T("Geri"), FrameStyle.SLATE)
        bk.setOnClickListener {
            if (fromGame) {
                val g = game
                if (g != null) startGame(g.save, false)
            } else {
                showIntro()
            }
        }
        col.addView(bk, lp(12))
        setScreen(f)
    }

    private fun applyLoaded(d: SaveData) {
        d.lastSeen = System.currentTimeMillis() // yüklenen kod için çevrimdışı kazanç verilmez
        d.tElapsed = android.os.SystemClock.elapsedRealtime()
        d.tBoot = TimeGuard.bootCount(this)
        d.tBootId = TimeGuard.bootId()
        store.save(d)
        startGame(d, false)
        overlay.toast(T("İlerleme yüklendi. Hoş geldin ") + d.name + "!")
    }

    // ---------- kayıt kodu ----------

    private fun copyCode() {
        val g = game ?: return
        saveNow()
        val code = SaveCode.encode(g.save)
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(T("King of Kings kayıt kodu"), code))
        overlay.toast(T("Kayıt kodu kopyalandı. Güvenli bir yere yapıştır!"))
    }

    private fun showCodeInfo(thenAsk: Boolean) {
        overlay.modal(
            T("Kayıt kodun hazır"),
            KOD_BILGI,
            Overlay.Btn(T("Kodu kopyala")) {
                copyCode()
                if (thenAsk) askNotif()
            },
            Overlay.Btn(T("Sonra")) {
                if (thenAsk) askNotif()
            }
        )
    }

    // ---------- bildirim ----------

    private fun requestNotifPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 7)
        }
    }

    private fun askNotif() {
        if (settings.getBoolean("asked_notif", false)) return
        settings.edit().putBoolean("asked_notif", true).apply()
        overlay.modal(
            T("Sana haber vereyim mi?"),
            T("Oyunu kapattığında her saniye için biraz kazanç birikir. Uzun süre uzak kalırsan sana hatırlatma bildirimi gönderirim. İstediğin zaman Menü'den kapatabilirsin."),
            Overlay.Btn(T("Evet, haber ver")) {
                notifOn = true
                requestNotifPermission()
            },
            Overlay.Btn(T("Hayır")) { notifOn = false }
        )
    }

    private var offlineBusy = false

    private fun applyOffline() {
        val g = game ?: return
        if (offlineBusy) return
        val r0 = TimeGuard.offline(this, g.save, 0L)
        if (!r0.unverified && !r0.skew && TimeGuard.isSameBoot(this, g.save)) {
            finishOffline(g, r0, false)
            return
        }
        // Telefon yeniden başlatılmış (ya da eski kayıt): gerçek saati internetten doğrula
        offlineBusy = true
        Thread {
            val srv = TimeGuard.fetchServerTime()
            ui.post {
                offlineBusy = false
                if (game === g) {
                    val r = TimeGuard.offline(this, g.save, srv)
                    if (srv > 0L) TimeGuard.setAnchor(srv)
                    finishOffline(g, r, srv > 0L)
                }
            }
        }.start()
    }

    private fun finishOffline(g: Game, r: TimeGuard.Result, verified: Boolean) {
        g.rollDay(TimeGuard.now(this, g.save))
        if (verified) g.save.tUnver = 0.0
        if (r.skew) {
            overlay.modal(
                T("Telefon saatin yanlış görünüyor"),
                T("Telefonunun saati gerçek saatten farklı. Bu yüzden bu seferlik çevrimdışı kazanç verilmedi. Saati otomatik ayara alırsan sorun kalkar."),
                Overlay.Btn(T("Tamam"))
            )
            saveNow()
            return
        }
        if (r.unverified) g.save.tUnver += r.seconds
        val e = g.applyOffline(r.seconds)
        saveNow()
        if (e > 0.0) {
            Sfx.play(Sfx.COIN, 0.6f, 1f)
            overlay.modal(
                T("Hoş geldin!"),
                T("Sen yokken çalışanların ₺") + Fmt.money(e) + T(" kazandı.\n(Oyun kapalıyken her saniye için ₺40 birikir.)"),
                Overlay.Btn(T("Harika"))
            )
        }
    }

    // ---------- oyun ekranı ----------

    private fun startGame(s: SaveData, offline: Boolean = true) {
        val g = Game(s)
        game = g
        g.rollDay(TimeGuard.now(this, s))
        buyMode = 1
        tab = 0
        lastStep = -1
        promoNotified = false
        showGame(g)
        gv?.running = true
        startLoops()
        if (offline) applyOffline()
        if (s.tut == 0) {
            ui.postDelayed({
                overlay.modal(
                    T("Yeni kapıcı!"),
                    T("Merhaba ") + s.name + T("! Bu apartmanın yeni kapıcısısın. Süpürgeni al, işe başla.\n\n") +
                        T("Hedefin: Kralın Kralı olmak. Yolun uzun, ama her büyük yol bir dokunuşla başlar."),
                    Overlay.Btn(T("Başlayalım"))
                )
            }, 500)
        }
        if (s.tut >= 5 && !settings.getBoolean("asked_notif", false)) {
            ui.postDelayed({ askNotif() }, 1800)
        }
        if (offline && s.tut >= 5 && g.rank.cardboard && (s.story and 1) == 0) {
            ui.postDelayed({ maybeCardStory(0) }, 1500)
        }
        if (s.tut >= 5 && !updateChecked) {
            updateChecked = true
            ui.postDelayed({ checkUpdate(false) }, 4000)
        }
    }

    // ---------- terfi ----------

    private fun onPromoClick() {
        val g = game ?: return
        if (!g.hasNextRank()) {
            if (!g.canCrown()) {
                overlay.toast(T("Taç için ₺") + Fmt.money(g.rank.promoTarget) + T(" kazanman gerekiyor"))
                return
            }
            val gain = g.crownGain()
            overlay.modal(
                T("Taç zamanı!"),
                T(g.rank.promoStory) + T("\n\nTaç giyersen +") + gain + T(" Taç kazanırsın. Her Taç kalıcı +%") +
                    (Game.CROWN_BONUS * 100).toInt() + T(" kazanç demek. Rütben Kapıcı'ya döner ve işlerin sıfırlanır; Taçların ve aldığın görev ödülleri kalır.") +
                    T("\n\nBiraz daha kazanırsan daha çok Taç alırsın: ") + (gain + 1) + T(" Taç için bu turda toplam ₺") +
                    Fmt.money(g.crownNextAt()) + T(" gerekir (şimdi ₺") + Fmt.money(g.save.life) + ").",
                Overlay.Btn(T("Taç giy")) { doCrown() },
                Overlay.Btn(T("Henüz değil"))
            )
            return
        }
        if (!g.canPromote()) {
            overlay.toast(T("Terfi için ₺") + Fmt.money(g.rank.promoTarget) + T(" kazanman gerekiyor"))
            return
        }
        overlay.modal(
            T("Terfi zamanı!"),
            T(g.rank.promoStory) + T("\n\nTerfi olunca işlerin ve dokunma yükseltmen sıfırlanır; karşılığında kalıcı +%25 kazanç bonusu alırsın."),
            Overlay.Btn(T("Terfi et")) { doPromote() },
            Overlay.Btn(T("Henüz değil"))
        )
    }

    private fun doCrown() {
        val g = game ?: return
        val gain = g.crownGain()
        if (!g.crown()) return
        saveNow()
        Sfx.play(Sfx.QUEST, 0.7f, 1f)
        val s = g.save
        startGame(s, false)
        overlay.modal(
            T("Taç giydin!"),
            "+" + gain + T(" Taç kazandın. Toplam Taç: ") + s.crowns + T(" (kalıcı +%") + (s.crowns * Game.CROWN_BONUS * 100).toInt() +
                T(" kazanç).\n\nYeniden Kapıcı olarak başlıyorsun, ama bu kez ünün seninle. Daha hızlı yükselirsin."),
            Overlay.Btn(T("Başla"))
        )
    }

    private fun doPromote() {
        val g = game ?: return
        if (!g.promote()) return
        saveNow()
        Sfx.play(Sfx.QUEST, 0.7f, 1f)
        val s = g.save
        startGame(s, false)
        val r = game?.rank ?: return
        overlay.modal(
            T("Yeni rütbe: ") + T(r.name),
            T(r.arrival) + T("\n\nKalıcı kazanç bonusun: +%") + (25 * s.rank) + T(". İşlerin sıfırlandı ama yeni bir dünya seni bekliyor."),
            Overlay.Btn(T("Başla")) { maybeCardStory(0) }
        )
    }

    // ---------- hikâye sahnesi: çöpte karton ----------

    private var storyTimers = ArrayList<Runnable>()

    /** Açık bir pencere varsa biraz bekleyip tekrar dener; sahne yalnızca bir kez gösterilir. */
    private fun maybeCardStory(tries: Int) {
        val g = game ?: return
        if (!g.rank.cardboard || (g.save.story and 1) != 0) return
        if (overlay.hasModal() || tries < 0) {
            if (tries < 8) ui.postDelayed({ maybeCardStory(tries + 1) }, 1500)
            return
        }
        showCardStory(g)
    }

    private fun showCardStory(g: Game) {
        val saved = gameRoot ?: return
        val s = g.save
        val (f, col) = backdropPage()
        col.addView(label(T("Sokakta"), 22f, Pal.GOLD, true), lp())
        val w = minOf(resources.displayMetrics.widthPixels - dp(56), dp(340))
        val player = FramePlayer(this, "cp", 60, 12)
        col.addView(player, lp(8, w))
        val cap = label("", 18f, Pal.TEXT, true)
        cap.gravity = Gravity.CENTER
        cap.minLines = 3
        col.addView(cap, lp(10))
        val actions = LinearLayout(this)
        actions.orientation = LinearLayout.VERTICAL
        col.addView(actions, lp(14))

        fun cleanup() {
            for (t in storyTimers) ui.removeCallbacks(t)
            storyTimers.clear()
            player.release()
        }
        fun finish() {
            cleanup()
            s.story = s.story or 1
            saveNow()
            Sfx.play(Sfx.UNLOCK, 0.7f, 1f)
            setScreen(saved)
            back = null
            overlay.toast(T("Karton Levha açıldı: Geliştirme sekmesinde"))
        }
        fun at(ms: Long, text: String, sfx: Int = -1) {
            val r = Runnable {
                cap.text = text
                if (sfx >= 0) Sfx.play(sfx, 0.6f, 1f)
            }
            storyTimers.add(r)
            ui.postDelayed(r, ms)
        }

        val skip = UiButton(this, T("Geç"), FrameStyle.SLATE)
        skip.textSize = 13f
        skip.setOnClickListener { finish() }
        actions.addView(skip, lp())

        player.onStart = {
            at(0, T("Çöpçü olarak sokaklara çıktın."))
            at(1300, T("Çuvalını omuzladın, maşanı aldın..."), Sfx.CLICK)
            at(2500, T("Çöpün arasında bir şey var."), Sfx.CLICK)
            at(3600, T("Sağlam bir karton!"), Sfx.COIN)
        }
        player.onEnd = {
            ui.post {
                cap.text = T("Belki bununla geçenlerden yardım isteyebilirsin.")
                actions.removeAllViews()
                val ok = UiButton(this, T("Kartonu al"), FrameStyle.GOLD)
                ok.setOnClickListener { finish() }
                actions.addView(ok, lp())
            }
        }
        back = {
            finish()
            true
        }
        setScreen(f)
    }

    // ---------- karton ----------

    private fun cooldownLeft(): Long {
        val g = game ?: return 0L
        return settings.getLong("karton_next", 0L) - TimeGuard.now(this, g.save)
    }

    private fun showCardboard() {
        val g = game ?: return
        if (!g.rank.cardboard || (g.save.story and 1) == 0) return
        val saved = gameRoot ?: return
        back = {
            setScreen(saved)
            back = null
            true
        }
        val (f, col) = backdropPage()
        col.addView(label(T("Karton Levha"), 26f, Pal.GOLD, true), lp())
        col.addView(label(T("Kartona parmağınla bir şey çiz. Geçenler görüp yardım edebilir."), 14f, Pal.SUB, false), lp(4))
        col.addView(label(T("Fikir: bir kalp, bir simit ya da üzgün bir yüz."), 12f, Pal.SUB, false), lp(2))

        val boxW = resources.displayMetrics.widthPixels - dp(56)
        val board = SignBoard(this)
        col.addView(board, lp(10, boxW))

        // kalem rengi
        val colors = intArrayOf(Color.parseColor("#2B1A0B"), Color.parseColor("#B3261E"), Color.parseColor("#1E4FA3"))
        val dots = ArrayList<View>()
        fun paintDots() {
            for ((i, d) in dots.withIndex()) {
                val on = board.color == colors[i]
                val gd = GradientDrawable()
                gd.shape = GradientDrawable.OVAL
                gd.setColor(colors[i])
                gd.setStroke(dp(if (on) 3 else 1), if (on) Color.WHITE else Color.parseColor("#80FFFFFF"))
                d.background = gd
            }
        }
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER
        for (c in colors) {
            val d = View(this)
            dots.add(d)
            d.setOnClickListener {
                board.color = c
                paintDots()
            }
            val dlp = LinearLayout.LayoutParams(dp(38), dp(38))
            dlp.setMargins(dp(8), 0, dp(8), 0)
            row.addView(d, dlp)
        }
        paintDots()
        col.addView(row, lp(10))

        val err = label("", 13f, Pal.RED, false)

        val tools = LinearLayout(this)
        tools.orientation = LinearLayout.HORIZONTAL
        val undo = UiButton(this, T("Geri al"), FrameStyle.SLATE)
        undo.textSize = 13f
        undo.setOnClickListener {
            board.undo()
            err.text = ""
        }
        val clr = UiButton(this, T("Temizle"), FrameStyle.SLATE)
        clr.textSize = 13f
        clr.setOnClickListener {
            board.clear()
            err.text = ""
        }
        val ulp = LinearLayout.LayoutParams(0, WRAP, 1f)
        ulp.setMargins(0, 0, dp(6), 0)
        tools.addView(undo, ulp)
        val clp = LinearLayout.LayoutParams(0, WRAP, 1f)
        clp.setMargins(dp(6), 0, 0, 0)
        tools.addView(clr, clp)
        col.addView(tools, lp(10))

        col.addView(err, lp(6))

        val go = UiButton(this, T("Kartonu göster"), FrameStyle.GOLD)
        go.setOnClickListener {
            if (!board.hasEnoughInk()) {
                err.text = T("Biraz daha çiz. Karton boş görünüyor.")
            } else {
                startCardScene(g, board, saved)
            }
        }
        col.addView(go, lp(8))

        val bk = UiButton(this, T("Geri"), FrameStyle.SLATE)
        bk.setOnClickListener {
            setScreen(saved)
            back = null
        }
        col.addView(bk, lp(8))
        setScreen(f)
    }

    private fun startCardScene(g: Game, drawn: SignBoard, saved: View) {
        settings.edit().putLong("karton_next", TimeGuard.now(this, g.save) + 5L * 60_000L).apply()
        val p = 0.2f + 0.6f * drawn.quality()
        val chance = if (p < 0.15f) 0.15f else if (p > 0.85f) 0.85f else p
        val base = maxOf(8.0, g.incomePerSec() * 6.0 + g.tapValue() * 8.0)

        val (f, col) = backdropPage()
        col.addView(label(T("Karton açık"), 24f, Pal.GOLD, true), lp())
        col.addView(label(T("Geçenler bakıyor..."), 14f, Pal.SUB, false), lp(2))
        val boxW = ((resources.displayMetrics.widthPixels - dp(56)) * 0.9f).toInt()
        val shown = SignBoard(this)
        shown.editable = false
        shown.strokes.addAll(drawn.strokes)
        col.addView(shown, lp(8, boxW))
        val bar = BarView(this)
        col.addView(bar, LinearLayout.LayoutParams(boxW, dp(10)).also { it.topMargin = dp(8) })
        val totalLabel = label(T("Toplanan: ₺0"), 16f, Pal.GREEN, true)
        col.addView(totalLabel, lp(8))
        val log = LinearLayout(this)
        log.orientation = LinearLayout.VERTICAL
        col.addView(log, LinearLayout.LayoutParams(boxW, WRAP).also { it.topMargin = dp(6) })
        setScreen(f)

        val who = arrayOf(T("Bir teyze"), T("Genç bir kız"), T("Takım elbiseli bir amca"), T("Okul çıkışı bir çocuk"), T("Bir esnaf"), T("Yaşlı bir amca"), T("Bir öğrenci"))
        val giveLines = arrayOf(
            T("Al evladım, Allah kolaylık versin."),
            T("Hadi sana bir simit parası."),
            T("Kendine dikkat et."),
            T("Bir zamanlar ben de böyleydim."),
            T("Güzel çizmişsin, al bakalım.")
        )
        val skipLines = arrayOf(T("telefonuna bakıp geçti."), T("acele ediyordu."), T("başını çevirdi."), T("baktı ama durmadı."))
        val rng = java.util.Random()
        val ticks = 17
        var n = 0
        var total = 0.0
        var count = 0
        kartonRunning = true

        fun addLog(msg: String, good: Boolean) {
            val tv = label(msg, 13f, if (good) Color.parseColor("#FFE9B0") else Pal.SUB, good)
            log.addView(tv, 0, lp(3))
            while (log.childCount > 5) log.removeViewAt(log.childCount - 1)
        }

        back = {
            kartonRunning = false
            val t = kartonTick
            if (t != null) ui.removeCallbacks(t)
            setScreen(saved)
            back = null
            true
        }

        val tick = object : Runnable {
            override fun run() {
                if (!kartonRunning) return
                n++
                bar.progress = n.toFloat() / ticks.toFloat()
                if (rng.nextFloat() < 0.7f) {
                    val w = who[rng.nextInt(who.size)]
                    if (rng.nextFloat() < chance) {
                        val amount = base * (0.6 + rng.nextDouble() * 0.8)
                        g.bonus(amount)
                        total += amount
                        count++
                        Sfx.play(Sfx.COIN, 0.6f, 0.95f + rng.nextFloat() * 0.2f)
                        addLog(w + " ₺" + Fmt.money(amount) + T(" verdi: \"") + giveLines[rng.nextInt(giveLines.size)] + "\"", true)
                        totalLabel.text = T("Toplanan: ₺") + Fmt.money(total)
                    } else if (rng.nextFloat() < 0.6f) {
                        addLog(w + " " + skipLines[rng.nextInt(skipLines.size)], false)
                    }
                }
                if (n >= ticks) {
                    kartonRunning = false
                    saveNow()
                    val msg = if (count == 0) {
                        T("Bu sefer kimse durmadı. Daha net bir çizimle tekrar deneyebilirsin.")
                    } else {
                        count.toString() + T(" kişi yardım etti. Toplam ₺") + Fmt.money(total) + T(" kazandın.\n\nSade ve net çizimler daha çok işe yarar. Karalama işe yaramaz.")
                    }
                    overlay.modal(
                        if (count == 0) T("Kimse bakmadı") else T("Karton işe yaradı!"),
                        msg,
                        Overlay.Btn(T("Tamam")) {
                            setScreen(saved)
                            back = null
                        }
                    )
                } else {
                    ui.postDelayed(this, 700)
                }
            }
        }
        kartonTick = tick
        ui.postDelayed(tick, 700)
    }

    // ---------- güncelleme ----------

    @Suppress("DEPRECATION")
    private fun versionCodeNow(): Int {
        return try {
            packageManager.getPackageInfo(packageName, 0).versionCode
        } catch (e: Exception) {
            0
        }
    }

    private var updating = false

    private fun checkUpdate(manual: Boolean) {
        if (updating) return
        Thread {
            val info = Updater.latest()
            runOnUiThread {
                val cur = versionCodeNow() - 100
                if (info != null && info.build > cur) {
                    if (Updater.isUnmetered(this)) {
                        // Wi-Fi: sormadan indir. Aynı sürüm için otomatik deneme bir kez yapılır (menüden her zaman elle denenir).
                        val last = settings.getInt("upd_auto_build", 0)
                        if (manual || last != info.build) {
                            settings.edit().putInt("upd_auto_build", info.build).apply()
                            startUpdate(true)
                        }
                    } else {
                        val mb = if (info.size > 0L) T(" (yaklaşık ") + (info.size / 1_048_576L + 1L) + " MB)" else ""
                        overlay.modal(
                            T("Yeni sürüm hazır!"),
                            T("Şu an mobil veri kullanıyorsun. Güncelleme") + mb + T(" mobil veriyle inecek. İlerlemen silinmez."),
                            Overlay.Btn(T("Mobil veriyle indir")) { startUpdate(false) },
                            Overlay.Btn(T("Wi-Fi'de güncelle"))
                        )
                    }
                } else if (manual) {
                    overlay.toast(if (info == null) T("Güncelleme kontrol edilemedi") else T("Oyun güncel"))
                }
            }
        }.start()
    }

    /** Güncellemeyi indirir ve sistem kurulum ekranını açar. */
    private fun startUpdate(quiet: Boolean) {
        if (updating) return
        updating = true
        overlay.toast(T("Güncelleme indiriliyor…"))
        val appCtx = applicationContext
        Thread {
            val f = Updater.download(appCtx)
            runOnUiThread {
                updating = false
                if (f == null) {
                    overlay.toast(T("Güncelleme indirilemedi (internet ya da GitHub sorunu)"))
                } else {
                    val err = Updater.install(appCtx, f)
                    if (err != null) {
                        overlay.modal(
                            T("Güncelleme kurulamadı"),
                            T("Uygulama içi kurulum başlatılamadı.\n\nHata: ") + err + T("\n\nİstersen tarayıcıyla indirebilirsin."),
                            Overlay.Btn(T("Tarayıcıyla indir")) {
                                try {
                                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Updater.APK)))
                                } catch (e: Exception) {
                                    overlay.toast(T("Tarayıcı açılamadı"))
                                }
                            },
                            Overlay.Btn(T("Kapat"))
                        )
                    } else if (!quiet) {
                        overlay.toast(T("İndirildi. Çıkan ekranda Güncelle'ye dokun"))
                    }
                }
            }
        }.start()
    }

    // ---------- öğretici perdesi ----------

    /** Hedef gerçekten ekranda görünüyorsa (kaydırma alanında kesilmemişse) alanını verir. */
    private fun rectOf(v: View?, out: RectF): Boolean {
        val c = coach ?: return false
        if (v == null || !v.isShown || v.width <= 0 || v.height <= 0) return false
        if (!v.getGlobalVisibleRect(visRect)) return false
        if (visRect.width() < v.width * 0.8f || visRect.height() < v.height * 0.8f) return false
        val b = IntArray(2)
        c.getLocationOnScreen(b)
        out.set(
            (visRect.left - b[0]).toFloat(), (visRect.top - b[1]).toFloat(),
            (visRect.right - b[0]).toFloat(), (visRect.bottom - b[1]).toFloat()
        )
        return true
    }

    private fun updateCoach(step: Int) {
        val c = coach ?: return
        var ok = false
        var msg = ""
        when (step) {
            0 -> {
                val v = gv
                if (v != null && rectOf(v, rectTmp)) {
                    val hb = RectF()
                    v.heroBounds(hb)
                    rectTmp.set(rectTmp.left + hb.left, rectTmp.top + hb.top, rectTmp.left + hb.right, rectTmp.top + hb.bottom)
                    ok = true
                    msg = T("Karaktere dokun!\nHer dokunuş para kazandırır.")
                }
            }
            1 -> if (jobRows.isNotEmpty() && tab == 0 && rectOf(jobRows[0].btn, rectTmp)) {
                ok = true
                msg = T("İlk işini satın al!\nÇalışanın sen yokken de kazanır.")
            }
            3 -> if (tab != 1) {
                if (rectOf(tabViews[1], rectTmp)) {
                    ok = true
                    msg = T("Yeni bölüm açıldı: Geliştirme.\nBuraya dokun.")
                }
            } else if (rectOf(tapBtn, rectTmp)) {
                ok = true
                msg = T("Süpürgeni yükselt!\nHer dokunuş daha çok kazandırır.")
            }
            4 -> if (tab != 2) {
                if (rectOf(tabViews[2], rectTmp)) {
                    ok = true
                    msg = T("Hedefler açıldı!\nBuraya dokun.")
                }
            } else if (claimBtns.isNotEmpty() && rectOf(claimBtns[0], rectTmp)) {
                ok = true
                msg = T("İlk görevini tamamladın!\nÖdülünü al.")
            }
        }
        c.show(if (ok) rectTmp else null, msg)
    }

    private fun showGame(g: Game) {
        back = null
        tabViews.clear()
        pages.clear()
        jobRows.clear()
        modeBtns.clear()
        modeBtn = null
        wheelView = null
        wheelBtn = null
        wheelStatus = null
        wheelSpinning = false
        ticketBtn = null
        ticketStatus = null
        lastLevel = -1
        achSig = ""
        claimBtns = ArrayList()
        questSig = ""

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setBackgroundColor(Pal.BG)

        val view = GameView(this, g)
        view.onTap = { _ ->
            Sfx.play(Sfx.TAP, 0.45f, 0.92f + (System.nanoTime() % 17L) / 100f)
        }
        gv = view
        view.onTouch = { tm, x, y -> botCheck(tm, x, y) }
        view.onMulti = { tapGuard?.reset() }
        view.onBonus = { _ ->
            Sfx.play(Sfx.COIN, 0.6f, 1.1f)
            saveNow()
        }
        val topFrame = FrameLayout(this)
        topFrame.addView(view, FrameLayout.LayoutParams(MATCH, MATCH))
        val pb = ProfileBox(this)
        pb.setOnClickListener { onProfileClick() }
        val pbs = dp(64)
        val pblp = FrameLayout.LayoutParams(pbs, dp(84))
        pblp.gravity = Gravity.TOP or Gravity.END
        pblp.topMargin = dp(8)
        pblp.rightMargin = dp(8)
        topFrame.addView(pb, pblp)
        profileBox = pb
        col.addView(topFrame, LinearLayout.LayoutParams(MATCH, 0, 1f))

        val hint = TextView(this)
        hint.setTextColor(FrameStyle.GOLD.text)
        hint.typeface = Typeface.DEFAULT_BOLD
        hint.textSize = 14f
        hint.gravity = Gravity.CENTER
        hint.background = BevelDrawable(this, FrameStyle.GOLD, 10f, false, 3f)
        hint.setPadding(dp(12), dp(8), dp(12), dp(11))
        val hlp = LinearLayout.LayoutParams(MATCH, WRAP)
        hlp.setMargins(dp(10), dp(6), dp(10), dp(2))
        col.addView(hint, hlp)
        hintBar = hint

        val holder = FrameLayout(this)
        val ph = (resources.displayMetrics.heightPixels * 0.40f).toInt()
        val plp = LinearLayout.LayoutParams(MATCH, ph)
        plp.setMargins(dp(6), dp(4), dp(6), 0)
        col.addView(holder, plp)
        panelHolder = holder

        pages.add(buildJobsPage(g))
        pages.add(buildPowerPage(g))
        pages.add(buildQuestPage())
        pages.add(buildAchPage())
        pages.add(FrameLayout(this)) // Oyunlar sekmesi artık tam ekran Oyun Salonu açar, bu sayfa kullanılmaz
        pages.add(buildMenuPage(g))

        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.setPadding(dp(4), dp(4), dp(4), dp(6))
        for (i in 0 until 5) {
            val tv = TabView(this, tabIcons[i], T(tabNames[i]))
            val idx = i
            tv.setOnClickListener { if (idx == 4) onArcadeTabClick() else onTabClick(idx) }
            tabViews.add(tv)
            val tlp = LinearLayout.LayoutParams(0, dp(62), 1f)
            tlp.setMargins(dp(3), dp(2), dp(3), dp(2))
            bar.addView(tv, tlp)
        }
        col.addView(bar, LinearLayout.LayoutParams(MATCH, WRAP))
        tabBar = bar

        gameRoot = col
        setScreen(col)
        showTab(0)
        refresh()
    }

    private fun tabUnlocked(i: Int, step: Int): Boolean {
        return when (i) {
            0 -> true
            1 -> step >= 3
            2 -> step >= 4
            3 -> step >= 5
            else -> step >= 5
        }
    }

    private fun onProfileClick() {
        val g = game ?: return
        if (g.save.tut < 5) {
            overlay.toast(T("Menü henüz kilitli"))
            return
        }
        if (tab == 5) showTab(0) else showTab(5)
    }

    private fun onTabClick(i: Int) {
        val g = game ?: return
        if (!tabUnlocked(i, g.save.tut)) {
            overlay.toast(T("Bu bölüm henüz kilitli"))
            return
        }
        showTab(i)
    }

    // ---------- Oyun Salonu (tam ekran mini oyunlar) ----------

    private fun onArcadeTabClick() {
        val g = game ?: return
        if (!tabUnlocked(4, g.save.tut)) {
            overlay.toast(T("Bu bölüm henüz kilitli"))
            return
        }
        val saved = gameRoot ?: return
        arcadeAwayAt = SystemClock.elapsedRealtime()
        openArcadeHome(g, saved)
    }

    /** Ana oyun ekranına geri döner ve Oyun Salonu'nda geçen süreyi ana oyunun kazancına ekler
     * (GameView ekrandan ayrılınca durduğu için, dönüşte geçen süreyi tek seferde telafi ederiz). */
    private fun exitArcade(g: Game, saved: View) {
        val now = SystemClock.elapsedRealtime()
        if (arcadeAwayAt > 0L) {
            val elapsed = ((now - arcadeAwayAt) / 1000.0).coerceIn(0.0, 86400.0)
            if (elapsed > 0.5) g.update(elapsed)
            arcadeAwayAt = 0L
        }
        setScreen(saved)
        back = null
        refresh()
    }

    private fun openArcadeHome(g: Game, saved: View) {
        back = { exitArcade(g, saved); true }
        setScreen(buildArcadePage(g, saved))
    }

    private fun arcadeFrame(): FrameLayout {
        val f = FrameLayout(this)
        f.setBackgroundColor(Pal.BG)
        return f
    }

    private fun arcadeCard(title: String, desc: String, locked: Boolean = false, action: () -> Unit): View {
        val c = vcol()
        c.background = RoyalCard(this)
        c.setPadding(dp(13), dp(12), dp(13), dp(14))
        c.isClickable = !locked
        c.alpha = if (locked) 0.55f else 1f
        val tt = label(title, 15.5f, Pal.GOLD_LIGHT, true)
        tt.typeface = Fonts.cinzel(this)
        tt.paint.isFakeBoldText = true
        c.addView(tt, LinearLayout.LayoutParams(WRAP, WRAP))
        c.addView(label(desc, 11.5f, Pal.SUB, false), lp(3))
        if (locked) {
            c.addView(label(T("Yakında"), 11f, Pal.GOLD, true), lp(6))
        } else {
            c.setOnClickListener { action() }
        }
        return c
    }

    private fun buildArcadePage(g: Game, saved: View): View {
        val f = arcadeFrame()
        val col = vcol()
        col.addView(royalTitle(this, T("Oyun Salonu"), 19f), LinearLayout.LayoutParams(WRAP, WRAP))
        col.addView(label(T("Bir oyun seç, ana oyunun kazancı sen oynarken de birikmeye devam eder."), 11.5f, Pal.SUB, false), lp(4))

        col.addView(arcadeCard(T("Şans Çarkı"), T("Günde bir kez çevir, ödülünü kap.")) { openWheelScreen(g, saved) }, lp(14))
        col.addView(arcadeCard(T("Hızlı Tıklama"), T("15 saniyede ne kadar çok dokunursan o kadar kazanırsın.")) { openTicketScreen(g, saved) }, lp(10))
        col.addView(arcadeCard(T("Kralın Kaçışı"), T("Engellerden kaç, altın topla. Rekorun: ") + g.save.runnerBest) { openRunnerScreen(g, saved) }, lp(10))
        col.addView(arcadeCard(T("Okçu Kral"), T("Hedefi vur, en yüksek skoru yap. Rekorun: ") + g.save.archeryBest) { openArcherScreen(g, saved) }, lp(10))

        val homeBtn = UiButton(this, T("Ana Oyuna Dön"), FrameStyle.SLATE)
        homeBtn.setOnClickListener { exitArcade(g, saved) }
        col.addView(homeBtn, lp(16))

        val sc = pageScroll(col)
        sc.setPadding(dp(16), dp(20), dp(16), dp(20))
        f.addView(sc, FrameLayout.LayoutParams(MATCH, MATCH))
        return f
    }

    private fun arcadeCardLocked(title: String, desc: String): View = arcadeCard(title, desc, true) {}

    private fun openWheelScreen(g: Game, saved: View) {
        back = { openArcadeHome(g, saved); true }
        setScreen(buildWheelPage(g, saved))
        refreshMinigames(g)
    }

    private fun openTicketScreen(g: Game, saved: View) {
        back = { openArcadeHome(g, saved); true }
        setScreen(buildTicketPage(g, saved))
        refreshMinigames(g)
    }

    private fun buildWheelPage(g: Game, saved: View): View {
        val f = arcadeFrame()
        val col = vcol()
        col.gravity = Gravity.CENTER_HORIZONTAL
        col.addView(royalTitle(this, T("Şans Çarkı"), 18f), LinearLayout.LayoutParams(WRAP, WRAP))
        col.addView(label(T("Günde bir kez oynanabilir, her gün yenilenir."), 11.5f, Pal.SUB, false), lp(2))
        val wv = WheelView(this)
        col.addView(wv, LinearLayout.LayoutParams(dp(200), dp(200)).also { it.topMargin = dp(16) })
        val wbtn = RoyalButton(this, T("Çevir"))
        wbtn.textSize = 15f
        wbtn.setOnClickListener { spinWheel() }
        col.addView(wbtn, LinearLayout.LayoutParams(dp(170), WRAP).also { it.topMargin = dp(16); it.gravity = Gravity.CENTER_HORIZONTAL })
        val wst = label("", 11.5f, Pal.SUB, false)
        wst.gravity = Gravity.CENTER
        col.addView(wst, lp(10))
        wheelView = wv
        wheelBtn = wbtn
        wheelStatus = wst

        val backBtn = UiButton(this, T("Oyun Salonuna Dön"), FrameStyle.SLATE)
        backBtn.setOnClickListener { openArcadeHome(g, saved) }
        col.addView(backBtn, lp(20))

        val sc = pageScroll(col)
        sc.setPadding(dp(16), dp(20), dp(16), dp(20))
        f.addView(sc, FrameLayout.LayoutParams(MATCH, MATCH))
        return f
    }

    private fun openRunnerScreen(g: Game, saved: View) {
        back = { openArcadeHome(g, saved); true }
        setScreen(buildRunnerPage(g, saved))
    }

    private fun buildRunnerPage(g: Game, saved: View): View {
        val f = arcadeFrame()
        val rv = RunnerView(this)
        f.addView(rv, FrameLayout.LayoutParams(MATCH, MATCH))

        val topRow = LinearLayout(this)
        topRow.orientation = LinearLayout.HORIZONTAL
        val quitBtn = UiButton(this, T("Oyun Salonuna Dön"), FrameStyle.SLATE)
        quitBtn.textSize = 12f
        quitBtn.setOnClickListener { openArcadeHome(g, saved) }
        topRow.addView(quitBtn, LinearLayout.LayoutParams(WRAP, WRAP))
        val tlp = FrameLayout.LayoutParams(WRAP, WRAP)
        tlp.gravity = Gravity.TOP or Gravity.END
        tlp.topMargin = dp(10)
        tlp.rightMargin = dp(10)
        f.addView(topRow, tlp)

        rv.onGameOver = { score, coinsCollected ->
            ui.post { rewardRunnerRun(g, rv, saved, score, coinsCollected) }
        }
        return f
    }

    /** Kralın Kaçışı ödülü: sınırsız deneme serbest, ama ₺ ödülü yalnızca o günün rekoru kırılınca verilir
     * (aynı/daha düşük skorla tekrar tekrar oynayıp para üretmeyi engeller). */
    private fun rewardRunnerRun(g: Game, rv: RunnerView, saved: View, score: Int, coinsCollected: Int) {
        val s = g.save
        if (s.runnerDay != s.dayKey) {
            s.runnerDay = s.dayKey
            s.runnerDayBest = 0
        }
        if (score > s.runnerBest) s.runnerBest = score
        val msg: String
        if (score > s.runnerDayBest) {
            s.runnerDayBest = score
            val mult = (0.4 + score / 50.0).coerceIn(0.4, 5.0)
            val amt = WheelGame.baseAmount(g) * mult
            g.grant(amt)
            Sfx.play(Sfx.UNLOCK, 0.6f, 1f)
            msg = T("Yeni günlük rekor!\nSkor: ") + score + T(" · Altın: ") + coinsCollected +
                T("\n\nKazandığın: ₺") + Fmt.money(amt)
        } else {
            msg = T("Skor: ") + score + T(" · Altın: ") + coinsCollected +
                T("\n\nBugünün rekoru (") + s.runnerDayBest + T(") geçilmedi, ödül yok.")
        }
        saveNow()
        overlay.modal(
            T("Oyun bitti"), msg,
            Overlay.Btn(T("Tekrar Dene")) { rv.reset() },
            Overlay.Btn(T("Oyun Salonuna Dön")) { openArcadeHome(g, saved) }
        )
    }

    private fun openArcherScreen(g: Game, saved: View) {
        back = { openArcadeHome(g, saved); true }
        setScreen(buildArcherPage(g, saved))
    }

    private fun buildArcherPage(g: Game, saved: View): View {
        val f = arcadeFrame()
        val av = ArcherView(this)
        f.addView(av, FrameLayout.LayoutParams(MATCH, MATCH))

        val topRow = LinearLayout(this)
        topRow.orientation = LinearLayout.HORIZONTAL
        val quitBtn = UiButton(this, T("Oyun Salonuna Dön"), FrameStyle.SLATE)
        quitBtn.textSize = 12f
        quitBtn.setOnClickListener { openArcadeHome(g, saved) }
        topRow.addView(quitBtn, LinearLayout.LayoutParams(WRAP, WRAP))
        val tlp = FrameLayout.LayoutParams(WRAP, WRAP)
        tlp.gravity = Gravity.TOP or Gravity.END
        tlp.topMargin = dp(10)
        tlp.rightMargin = dp(10)
        f.addView(topRow, tlp)

        av.onRoundOver = { score, bestHit ->
            ui.post { rewardArcherRound(g, av, saved, score, bestHit) }
        }
        return f
    }

    /** Okçu Kral ödülü: Kralın Kaçışı ile aynı mantık — sınırsız deneme, ödül yalnızca
     * o günün rekoru kırılınca verilir. */
    private fun rewardArcherRound(g: Game, av: ArcherView, saved: View, score: Int, bestHit: Int) {
        val s = g.save
        if (s.archeryDay != s.dayKey) {
            s.archeryDay = s.dayKey
            s.archeryDayBest = 0
        }
        if (score > s.archeryBest) s.archeryBest = score
        val msg: String
        if (score > s.archeryDayBest) {
            s.archeryDayBest = score
            val mult = (0.4 + score / 80.0).coerceIn(0.4, 5.0)
            val amt = WheelGame.baseAmount(g) * mult
            g.grant(amt)
            Sfx.play(Sfx.UNLOCK, 0.6f, 1f)
            msg = T("Yeni günlük rekor!\nSkor: ") + score +
                T("\n\nKazandığın: ₺") + Fmt.money(amt)
        } else {
            msg = T("Skor: ") + score +
                T("\n\nBugünün rekoru (") + s.archeryDayBest + T(") geçilmedi, ödül yok.")
        }
        saveNow()
        overlay.modal(
            T("Tur bitti"), msg,
            Overlay.Btn(T("Tekrar Dene")) { av.reset() },
            Overlay.Btn(T("Oyun Salonuna Dön")) { openArcadeHome(g, saved) }
        )
    }

    private fun buildTicketPage(g: Game, saved: View): View {
        val f = arcadeFrame()
        val col = vcol()
        col.gravity = Gravity.CENTER_HORIZONTAL
        col.addView(royalTitle(this, T("Hızlı Tıklama"), 18f), LinearLayout.LayoutParams(WRAP, WRAP))
        col.addView(label(T("15 saniyede ne kadar çok dokunursan o kadar kazanırsın."), 11.5f, Pal.SUB, false), lp(2))
        val tbtn = RoyalButton(this, T("Oyna"))
        tbtn.textSize = 15f
        tbtn.setOnClickListener { startTicketGame() }
        col.addView(tbtn, LinearLayout.LayoutParams(dp(170), WRAP).also { it.topMargin = dp(18); it.gravity = Gravity.CENTER_HORIZONTAL })
        val tst = label("", 11.5f, Pal.SUB, false)
        tst.gravity = Gravity.CENTER
        col.addView(tst, lp(10))
        ticketBtn = tbtn
        ticketStatus = tst

        val backBtn = UiButton(this, T("Oyun Salonuna Dön"), FrameStyle.SLATE)
        backBtn.setOnClickListener { openArcadeHome(g, saved) }
        col.addView(backBtn, lp(20))

        val sc = pageScroll(col)
        sc.setPadding(dp(16), dp(20), dp(16), dp(20))
        f.addView(sc, FrameLayout.LayoutParams(MATCH, MATCH))
        return f
    }

    private fun showTab(i: Int) {
        val holder = panelHolder ?: return
        tab = i
        holder.removeAllViews()
        holder.background = RoyalPanel(this)
        holder.setPadding(dp(13), dp(14), dp(13), dp(16))
        holder.addView(pages[i], FrameLayout.LayoutParams(MATCH, MATCH))
        for (k in tabViews.indices) tabViews[k].selectedTab = (k == i)
        profileBox?.open = (i == 5)
        refresh()
    }

    // ---------- sayfalar ----------

    private fun pageScroll(inner: LinearLayout): ScrollView {
        val sv = ScrollView(this)
        sv.isVerticalScrollBarEnabled = false
        sv.addView(inner, FrameLayout.LayoutParams(MATCH, WRAP))
        return sv
    }

    private fun vcol(): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        return c
    }

    private fun cardBox(style: FrameStyle): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.HORIZONTAL
        c.gravity = Gravity.CENTER_VERTICAL
        c.background = BevelDrawable(this, style, 12f, false, 3f)
        c.setPadding(dp(10), dp(8), dp(10), dp(11))
        return c
    }

    private fun buildJobsPage(g: Game): View {
        val col = vcol()
        val mr = LinearLayout(this)
        mr.orientation = LinearLayout.HORIZONTAL
        mr.gravity = Gravity.CENTER_VERTICAL
        val ttl = royalTitle(this, T("Yükseltmeler"), 17f)
        mr.addView(ttl, LinearLayout.LayoutParams(0, WRAP, 1f))
        val mb = RoyalButton(this, "×1")
        mb.textSize = 15f
        mb.minWidth = dp(76)
        mb.setOnClickListener {
            val i = buyModes.indexOf(buyMode)
            buyMode = buyModes[(i + 1) % buyModes.size]
            refresh()
        }
        val blp = LinearLayout.LayoutParams(WRAP, WRAP)
        blp.setMargins(dp(3), 0, dp(3), dp(8))
        modeBtn = mb
        mr.addView(mb, blp)
        modeRow = mr
        col.addView(mr, LinearLayout.LayoutParams(MATCH, WRAP))

        for (i in g.rank.gens.indices) {
            val row = makeJobRow(g, i)
            jobRows.add(row)
            val rlp = LinearLayout.LayoutParams(MATCH, WRAP)
            rlp.setMargins(dp(2), 0, dp(2), dp(7))
            col.addView(row.root, rlp)
        }
        return pageScroll(col)
    }

    private fun makeJobRow(g: Game, i: Int): JobRow {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.HORIZONTAL
        root.gravity = Gravity.CENTER_VERTICAL
        root.background = RoyalCard(this)
        root.setPadding(dp(9), dp(7), dp(9), dp(10))

        val badge = Medallion(this)
        root.addView(badge, LinearLayout.LayoutParams(dp(46), dp(46)))

        val mid = vcol()
        val title = FitText(this, 14f, 9f)
        title.typeface = Fonts.cinzel(this)
        title.paint.isFakeBoldText = true
        title.setTextColor(Pal.TEXT)
        title.text = T(g.rank.gens[i].name)
        val sub = label("", 11.5f, Pal.SUB, false)
        sub.setSingleLine(true)
        val bar = RoyalBar(this)
        val ms = label("", 10f, Pal.SUB, false)
        ms.gravity = Gravity.END
        ms.setSingleLine(true)
        mid.addView(title, LinearLayout.LayoutParams(MATCH, WRAP))
        mid.addView(sub, lp(1))
        mid.addView(bar, LinearLayout.LayoutParams(MATCH, dp(6)).also { it.topMargin = dp(4) })
        mid.addView(ms, lp(1))
        val mlp = LinearLayout.LayoutParams(0, WRAP, 1f)
        mlp.setMargins(dp(9), 0, dp(8), 0)
        root.addView(mid, mlp)

        val btn = RoyalButton(this, "")
        btn.textSize = 12f
        val idx = i
        btn.setOnClickListener {
            val gg = game
            if (gg != null) {
                if (gg.buy(idx, buyMode)) {
                    Sfx.play(Sfx.BUY, 0.55f, 1f)
                    saveNow()
                } else {
                    overlay.toast(T("Yeterli paran yok"))
                }
                refresh()
            }
        }
        root.addView(btn, LinearLayout.LayoutParams(dp(88), WRAP))
        return JobRow(root, badge, title, sub, bar, ms, btn)
    }

    private fun buildPowerPage(g: Game): View {
        val col = vcol()
        val card = cardBox(FrameStyle.BRONZE_CARD)
        val mid = vcol()
        val title = label(T(g.rank.tapName), 16f, Pal.TEXT, true)
        val sub = label("", 12f, Color.parseColor("#F3DDB8"), false)
        mid.addView(title, LinearLayout.LayoutParams(WRAP, WRAP))
        mid.addView(sub, lp(3))
        val mlp = LinearLayout.LayoutParams(0, WRAP, 1f)
        mlp.setMargins(0, 0, dp(8), 0)
        card.addView(mid, mlp)
        val btn = UiButton(this, "", FrameStyle.DISABLED)
        btn.textSize = 13f
        btn.setPadding(dp(10), dp(6), dp(10), dp(10))
        btn.minWidth = dp(96)
        btn.setOnClickListener {
            val gg = game
            if (gg != null) {
                if (gg.buyTapUpgrade()) {
                    Sfx.play(Sfx.BUY, 0.55f, 1f)
                    saveNow()
                } else if (gg.tapMaxed()) {
                    overlay.toast(T("En üst seviyedesin"))
                } else {
                    overlay.toast(T("Yeterli paran yok"))
                }
                refresh()
            }
        }
        card.addView(btn, LinearLayout.LayoutParams(WRAP, WRAP))
        tapTitle = title
        tapSub = sub
        tapBtn = btn
        val clp = LinearLayout.LayoutParams(MATCH, WRAP)
        clp.setMargins(0, 0, 0, dp(8))
        col.addView(card, clp)

        val promo = vcol()
        promo.background = BevelDrawable(this, FrameStyle.BRONZE_CARD, 12f, false, 3f)
        promo.setPadding(dp(12), dp(10), dp(12), dp(13))
        promo.addView(label(if (g.hasNextRank()) T("Terfi: ") + T(g.rank.nextName) else T("Taç Giy"), 16f, Pal.TEXT, true), LinearLayout.LayoutParams(WRAP, WRAP))
        val pt = label("", 12f, Color.parseColor("#F3DDB8"), false)
        promo.addView(pt, lp(3))
        val pb = BarView(this)
        promo.addView(pb, LinearLayout.LayoutParams(MATCH, dp(10)).also { it.topMargin = dp(8) })
        val pn = label("", 11f, Color.parseColor("#F3DDB8"), false)
        promo.addView(pn, lp(8))
        val pbtn = UiButton(this, T("Terfi et"), FrameStyle.DISABLED)
        pbtn.textSize = 15f
        pbtn.setOnClickListener { onPromoClick() }
        promo.addView(pbtn, lp(8))
        promoText = pt
        promoBar = pb
        promoNote = pn
        promoBtn = pbtn
        col.addView(promo, LinearLayout.LayoutParams(MATCH, WRAP))

        val kc = cardBox(FrameStyle.BRONZE_CARD)
        val kmid = vcol()
        kmid.addView(label(T("Karton Levha (demo)"), 16f, Pal.TEXT, true), LinearLayout.LayoutParams(WRAP, WRAP))
        val ksub = label(T("Kartona bir şey çiz, geçenler yardım etsin. (Sadece Çöpçü rütbesinde)"), 12f, Color.parseColor("#F3DDB8"), false)
        kmid.addView(ksub, lp(3))
        val klp = LinearLayout.LayoutParams(0, WRAP, 1f)
        klp.setMargins(0, 0, dp(8), 0)
        kc.addView(kmid, klp)
        val kb = UiButton(this, T("Çiz"), FrameStyle.GOOD)
        kb.textSize = 13f
        kb.setPadding(dp(14), dp(6), dp(14), dp(10))
        kb.setOnClickListener {
            if (cooldownLeft() > 0L) {
                overlay.toast(T("Karton biraz dinlensin: ") + (cooldownLeft() / 1000L + 1L) + " sn")
            } else {
                showCardboard()
            }
        }
        kc.addView(kb, LinearLayout.LayoutParams(WRAP, WRAP))
        kartonCard = kc
        kartonBtn = kb
        kartonSub = ksub
        val kclp = LinearLayout.LayoutParams(MATCH, WRAP)
        kclp.topMargin = dp(8)
        col.addView(kc, kclp)
        return pageScroll(col)
    }

    private fun buildQuestPage(): View {
        val col = vcol()
        questCol = col
        return pageScroll(col)
    }

    private fun buildAchPage(): View {
        val col = vcol()
        achCol = col
        return pageScroll(col)
    }

    private fun rebuildAch(g: Game) {
        val col = achCol ?: return
        col.removeAllViews()
        var n = 0
        for (a in Achievements.list) if (Achievements.has(g, a)) n++
        col.addView(
            label(T("Başarımlar  ") + n + "/" + Achievements.list.size, 15f, FrameStyle.BRONZE_CARD.text, true),
            LinearLayout.LayoutParams(WRAP, WRAP)
        )
        col.addView(
            label(T("Zor hedefler. Kazanınca rozet ve +") + Achievements.XP + T(" XP verir."), 11f, Color.parseColor("#E9BB78"), false),
            lp(1)
        )
        // kazanılmayanlar önce (yakın olan başta), kazanılanlar sonda
        val open = ArrayList<QuestDef>()
        val done = ArrayList<QuestDef>()
        for (a in Achievements.list) if (Achievements.has(g, a)) done.add(a) else open.add(a)
        open.sortByDescending { Quests.fraction(g, it) }
        for (a in open) col.addView(achCard(g, a, false), questLp())
        for (a in done) col.addView(achCard(g, a, true), questLp())
    }

    private fun achCard(g: Game, a: QuestDef, earned: Boolean): View {
        val card = cardBox(FrameStyle.PARCH_CARD)
        card.addView(MedalView(this, earned), LinearLayout.LayoutParams(dp(46), dp(46)))
        val mid = vcol()
        mid.addView(label(T(a.title), 14f, Pal.TEXT, true), LinearLayout.LayoutParams(WRAP, WRAP))
        mid.addView(label(T(a.desc), 12f, Pal.SUB, false), lp(1))
        if (earned) {
            mid.addView(label(T("Kazanıldı  ·  +") + Achievements.XP + " XP", 12f, Pal.GAIN, true), lp(4))
        } else {
            val pb = BarView(this)
            pb.progress = Quests.fraction(g, a)
            mid.addView(pb, LinearLayout.LayoutParams(MATCH, dp(7)).also { it.topMargin = dp(6) })
        }
        val mlp = LinearLayout.LayoutParams(0, WRAP, 1f)
        mlp.setMargins(dp(10), 0, 0, 0)
        card.addView(mid, mlp)
        return card
    }

    private fun refreshAch(g: Game, step: Int) {
        if (step >= 5) {
            for (a in Achievements.check(g)) {
                Sfx.play(Sfx.QUEST, 0.6f, 1.2f)
                overlay.toast(T("Başarım kazandın: ") + T(a.title) + "  (+" + Achievements.XP + " XP)")
                saveNow()
            }
        }
        val sb = StringBuilder()
        sb.append(g.save.ach).append('|')
        for (a in Achievements.list) {
            if (!Achievements.has(g, a)) sb.append((Quests.fraction(g, a) * 20f).toInt()).append(',')
        }
        val sig = sb.toString()
        if (sig != achSig) {
            achSig = sig
            rebuildAch(g)
        }
    }

    private fun rebuildQuests(g: Game) {
        val col = questCol ?: return
        col.removeAllViews()
        claimBtns = ArrayList()

        // Öğretici sırasında sadece ilk görev gösterilir: şaşıracak başka kart yok.
        if (g.save.tut == 4) {
            col.addView(label(T("İlk görevin"), 15f, Pal.TEXT, true), LinearLayout.LayoutParams(WRAP, WRAP))
            col.addView(questCard(g, Quests.perm[0], false), questLp())
            return
        }

        // Ödülü hazır olanlar en üstte
        var readyCount = 0
        for (q in Quests.perm) if (!Quests.isClaimed(g, q, false) && Quests.isDone(g, q)) readyCount++
        for (q in Quests.daily) if (!Quests.isClaimed(g, q, true) && Quests.isDone(g, q)) readyCount++
        if (readyCount > 0) {
            col.addView(label(T("Ödülü hazır"), 15f, Pal.TEXT, true), LinearLayout.LayoutParams(WRAP, WRAP))
            for (q in Quests.perm) {
                if (!Quests.isClaimed(g, q, false) && Quests.isDone(g, q)) col.addView(questCard(g, q, false), questLp())
            }
            for (q in Quests.daily) {
                if (!Quests.isClaimed(g, q, true) && Quests.isDone(g, q)) col.addView(questCard(g, q, true), questLp())
            }
        }

        col.addView(label(T("Günlük görevler"), 15f, Pal.TEXT, true), lp(if (readyCount > 0) 8 else 0))
        for (q in Quests.daily) {
            if (!Quests.isClaimed(g, q, true) && Quests.isDone(g, q)) continue
            col.addView(questCard(g, q, true), questLp())
        }

        col.addView(label(T("Hedefler"), 15f, Pal.TEXT, true), lp(8))
        var shown = 0
        for (q in Quests.perm) {
            if (shown >= 4) break
            if (Quests.isClaimed(g, q, false) || Quests.isDone(g, q)) continue
            col.addView(questCard(g, q, false), questLp())
            shown++
        }
        if (shown == 0) {
            col.addView(label(T("Şimdilik başka hedef yok. Yenileri geliyor!"), 13f, Pal.TEXT, false), lp(4))
        }
    }

    private fun questLp(): LinearLayout.LayoutParams {
        val p = LinearLayout.LayoutParams(MATCH, WRAP)
        p.setMargins(0, dp(5), 0, 0)
        return p
    }

    private fun questCard(g: Game, q: QuestDef, daily: Boolean): View {
        val card = cardBox(FrameStyle.PARCH_CARD)
        val mid = vcol()
        mid.addView(label(T(q.title), 14f, Pal.TEXT, true), LinearLayout.LayoutParams(WRAP, WRAP))
        mid.addView(label(T(q.desc), 12f, Pal.SUB, false), lp(1))
        val pb = BarView(this)
        pb.progress = Quests.fraction(g, q)
        mid.addView(pb, LinearLayout.LayoutParams(MATCH, dp(7)).also { it.topMargin = dp(6) })
        val mlp = LinearLayout.LayoutParams(0, WRAP, 1f)
        mlp.setMargins(0, 0, dp(8), 0)
        card.addView(mid, mlp)

        val claimed = Quests.isClaimed(g, q, daily)
        val done = Quests.isDone(g, q)
        val reward = "₺" + Fmt.money(Quests.reward(g, q))
        val b: UiButton
        if (claimed) {
            b = UiButton(this, T("Alındı"), FrameStyle.DISABLED)
        } else if (done) {
            b = UiButton(this, "Al\n" + reward, FrameStyle.GOOD)
            val qq = q
            val dd = daily
            b.setOnClickListener {
                val gg = game
                if (gg != null) {
                    val r = Quests.claim(gg, qq, dd)
                    if (r > 0.0) {
                        Sfx.play(Sfx.QUEST, 0.6f, 1f)
                        overlay.toast(T("Görev ödülü: +₺") + Fmt.money(r))
                        saveNow()
                        refresh()
                    }
                }
            }
            claimBtns.add(b)
        } else {
            b = UiButton(this, T("Ödül\n") + reward, FrameStyle.DISABLED)
        }
        b.textSize = 12f
        b.setPadding(dp(8), dp(5), dp(8), dp(9))
        b.minWidth = dp(78)
        card.addView(b, LinearLayout.LayoutParams(WRAP, WRAP))
        return card
    }

    private fun section(title: String): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        val t = label(title, 13f, Pal.GOLD, true)
        row.addView(t, LinearLayout.LayoutParams(WRAP, WRAP))
        val line = View(this)
        line.setBackgroundColor(Color.parseColor("#55F2B632"))
        val lpl = LinearLayout.LayoutParams(0, dp(1), 1f)
        lpl.leftMargin = dp(8)
        row.addView(line, lpl)
        return row
    }

    private fun infoRow(title: String, btn: String, style: FrameStyle, action: () -> Unit): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.addView(label(title, 14f, FrameStyle.SLATE.text, true), LinearLayout.LayoutParams(0, WRAP, 1f))
        val b = UiButton(this, btn, style)
        b.textSize = 13f
        b.minWidth = dp(96)
        b.setPadding(dp(10), dp(6), dp(10), dp(10))
        b.setOnClickListener { action() }
        row.addView(b, LinearLayout.LayoutParams(WRAP, WRAP))
        return row
    }

    private fun spinWheel() {
        val g = game ?: return
        val wv = wheelView ?: return
        if (wheelSpinning) return
        if (g.save.wheelDay == g.save.dayKey) {
            overlay.toast(T("Bugünlük çarkı çevirdin, yarın tekrar gel"))
            return
        }
        wheelSpinning = true
        wheelBtn?.applyOn(false)
        val idx = WheelGame.pickIndex()
        val st = WheelGame.starts()
        val sw = WheelGame.sweeps()
        val targetMid = st[idx] + sw[idx] / 2f
        val cur = wv.rotation
        val curMod = ((cur % 360f) + 360f) % 360f
        val desiredMod = ((360f - targetMid) % 360f + 360f) % 360f
        val delta = ((desiredMod - curMod) + 360f) % 360f
        val spins = 4 + (0..2).random()
        val startRot = cur
        val finalRot = cur + delta + spins * 360f
        Sfx.play(Sfx.CLICK, 0.5f, 1f)
        val anim = android.animation.ValueAnimator.ofFloat(startRot, finalRot)
        anim.duration = 3200
        anim.interpolator = android.view.animation.DecelerateInterpolator(1.6f)
        anim.addUpdateListener { a -> wv.rotation = a.animatedValue as Float }
        anim.addListener(object : android.animation.AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: android.animation.Animator) {
                wv.rotation = finalRot
                wheelSpinning = false
                g.save.wheelDay = g.save.dayKey
                val seg = WheelGame.segments[idx]
                if (seg.boostSec > 0.0) {
                    g.grantBoost(2.0, seg.boostSec)
                    Sfx.play(Sfx.QUEST, 0.7f, 1.1f)
                    overlay.modal(T("Şanslı günündesin!"), T("1 dakika boyunca kazancın ×2!"), Overlay.Btn(T("Harika")))
                } else {
                    val amt = WheelGame.baseAmount(g) * seg.mult
                    g.grant(amt)
                    Sfx.play(Sfx.COIN, 0.6f, 1f)
                    overlay.modal(T("Çark döndü!"), T("Kazandığın: ₺") + Fmt.money(amt), Overlay.Btn(T("Harika")))
                }
                saveNow()
                refresh()
            }
        })
        anim.start()
    }

    private fun startTicketGame() {
        val g = game ?: return
        if (g.save.ticketDay == g.save.dayKey) {
            overlay.toast(T("Bugünlük hakkın bitti, yarın tekrar gel"))
            return
        }
        var count = 0
        val col = vcol()
        col.addView(label(T("İlk dokununca 15 saniyelik sayaç başlar."), 12f, Pal.SUB, false), LinearLayout.LayoutParams(WRAP, WRAP))
        val timeTv = label("15", 30f, Pal.GOLD_LIGHT, true)
        timeTv.typeface = Fonts.deco(this)
        timeTv.gravity = Gravity.CENTER
        col.addView(timeTv, lp(6).also { it.width = MATCH })
        val cntTv = label("0", 42f, Pal.TEXT, true)
        cntTv.gravity = Gravity.CENTER
        col.addView(cntTv, lp(2).also { it.width = MATCH })
        val tapArea = LinearLayout(this)
        tapArea.gravity = Gravity.CENTER
        tapArea.background = RoyalCard(this)
        tapArea.isClickable = true
        val tapLbl = label(T("DOKUN"), 16f, Pal.GOLD_LIGHT, true)
        tapLbl.typeface = Fonts.cinzel(this)
        tapLbl.paint.isFakeBoldText = true
        tapArea.addView(tapLbl)
        col.addView(tapArea, LinearLayout.LayoutParams(MATCH, dp(130)).also { it.topMargin = dp(10) })

        var started = false
        var timer: android.os.CountDownTimer? = null
        tapArea.setOnClickListener {
            if (!started) {
                started = true
                Sfx.play(Sfx.CLICK, 0.5f, 1f)
                timer = object : android.os.CountDownTimer(15000, 100) {
                    override fun onTick(ms: Long) {
                        setT(timeTv, ((ms + 999) / 1000).toString())
                    }

                    override fun onFinish() {
                        overlay.closeTop()
                        finishTicketGame(count)
                    }
                }
                timer?.start()
            } else {
                count++
                setT(cntTv, count.toString())
                Sfx.play(Sfx.TAP, 0.4f, 0.9f + (count % 7) * 0.03f)
            }
        }
        overlay.modalView(T("Hızlı Tıklama"), col)
    }

    private fun finishTicketGame(count: Int) {
        val g = game ?: return
        g.save.ticketDay = g.save.dayKey
        g.save.ticketScore = count
        val amt = WheelGame.baseAmount(g) * (0.3 + count * 0.12)
        g.grant(amt)
        saveNow()
        Sfx.play(Sfx.COIN, 0.6f, 1f)
        overlay.modal(
            T("Süre bitti!"),
            count.toString() + T(" dokunuş.\n\nKazandığın: ₺") + Fmt.money(amt),
            Overlay.Btn(T("Harika"))
        )
        refresh()
    }

    private fun refreshMinigames(g: Game) {
        val wb = wheelBtn
        val ws = wheelStatus
        if (wb != null && ws != null) {
            val canWheel = g.save.wheelDay != g.save.dayKey
            wb.applyOn(canWheel && !wheelSpinning)
            setT(ws, if (canWheel) T("Bugün hakkın var!") else T("Yarın tekrar gel"))
        }
        val tb = ticketBtn
        val ts = ticketStatus
        if (tb != null && ts != null) {
            val canTicket = g.save.ticketDay != g.save.dayKey
            tb.applyOn(canTicket)
            setT(ts, if (canTicket) T("Bugün hakkın var!") else T("Bugünkü skorun: ") + g.save.ticketScore + T(" dokunuş · yarın tekrar gel"))
        }
    }

    private fun buildMenuPage(g: Game): View {
        val col = vcol()

        // Profil kartı: resim (taçlıysa taçlı), isim, düzenle, seviye ve XP, 3 rozet
        val card = LinearLayout(this)
        card.orientation = LinearLayout.HORIZONTAL
        card.gravity = Gravity.CENTER_VERTICAL
        card.background = BevelDrawable(this, FrameStyle.PARCH_CARD, 14f, true, 4f)
        card.setPadding(dp(12), dp(12), dp(12), dp(16))
        val av = AvatarView(this, g.save.avatar, g.save.crowns > 0, 84, 96)
        card.addView(av, LinearLayout.LayoutParams(WRAP, WRAP))

        val right = vcol()
        val nameRow = LinearLayout(this)
        nameRow.orientation = LinearLayout.HORIZONTAL
        nameRow.gravity = Gravity.CENTER_VERTICAL
        val nm = label(g.save.name, 20f, FrameStyle.PARCH_CARD.text, true)
        nm.setSingleLine(true)
        nameRow.addView(nm, LinearLayout.LayoutParams(0, WRAP, 1f))
        val pen = UiButton(this, "✎", FrameStyle.GOLD)
        pen.textSize = 15f
        pen.setPadding(dp(10), dp(3), dp(10), dp(7))
        pen.setOnClickListener { showProfileEdit() }
        nameRow.addView(pen, LinearLayout.LayoutParams(WRAP, WRAP))
        right.addView(nameRow, LinearLayout.LayoutParams(MATCH, WRAP))

        val lvRow = LinearLayout(this)
        lvRow.orientation = LinearLayout.HORIZONTAL
        lvRow.gravity = Gravity.CENTER_VERTICAL
        val lv = g.level()
        lvRow.addView(label(T("Seviye") + " " + lv, 13f, FrameStyle.PARCH_CARD.text, true), LinearLayout.LayoutParams(WRAP, WRAP))
        val xb = BarView(this)
        xb.progress = g.levelFrac()
        val xlp = LinearLayout.LayoutParams(0, dp(9), 1f)
        xlp.setMargins(dp(8), 0, dp(8), 0)
        lvRow.addView(xb, xlp)
        lvRow.addView(label((lv + 1).toString(), 13f, Pal.SUB, true), LinearLayout.LayoutParams(WRAP, WRAP))
        right.addView(lvRow, lp(8))

        val medals = LinearLayout(this)
        medals.orientation = LinearLayout.HORIZONTAL
        val earned = ArrayList<QuestDef>()
        for (a in Achievements.list.reversed()) if (Achievements.has(g, a) && earned.size < 3) earned.add(a)
        for (i in 0 until 3) {
            val mv = MedalView(this, i < earned.size, 40)
            val mlp = LinearLayout.LayoutParams(dp(40), dp(40))
            mlp.rightMargin = dp(8)
            medals.addView(mv, mlp)
        }
        right.addView(medals, lp(8))
        val rlp = LinearLayout.LayoutParams(0, WRAP, 1f)
        rlp.leftMargin = dp(12)
        card.addView(right, rlp)
        col.addView(card, LinearLayout.LayoutParams(MATCH, WRAP))

        // Oyun dili
        col.addView(
            infoRow(T("Oyun dili"), if (Lang.en) "English" else "Türkçe", FrameStyle.SLATE_CARD) { toggleLanguage() },
            lp(14)
        )

        // İlerleme kodu
        col.addView(infoRow(T("İlerleme kodum"), T("Kopyala"), FrameStyle.GOLD) { copyCode() }, lp(10))
        col.addView(infoRow(T("İlerleme kodu nedir?"), T("İncele"), FrameStyle.SLATE_CARD) { showCodeInfo(false) }, lp(8))
        col.addView(
            infoRow(T("Kodla ilerleme yükle"), T("Yükle"), FrameStyle.SLATE_CARD) {
                saveNow()
                showCode(true)
            },
            lp(8)
        )
        col.addView(
            infoRow(T("Bilgilendirme sitesi"), T("Link"), FrameStyle.SLATE_CARD) {
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SITE_URL)))
                } catch (e: Exception) {
                    overlay.toast(T("Tarayıcı açılamadı"))
                }
            },
            lp(8)
        )

        // Ayarlar
        col.addView(section(T("Ayarlar")), lp(16))
        val snd = ToggleRow(this, T("Ses efektleri"), T("Dokunma ve para sesleri"), Icons.SOUND)
        snd.setOnClickListener {
            soundOn = !soundOn
            refresh()
        }
        col.addView(snd, lp(8))
        soundBtn = snd

        val mus = ToggleRow(this, T("Müzik"), T("Arka plan müziği"), Icons.NOTE)
        mus.setOnClickListener {
            musicOn = !musicOn
            refresh()
        }
        col.addView(mus, lp(8))
        musicBtn = mus

        val nt = ToggleRow(this, T("Bildirimler"), T("Uzun süre uzak kalırsan hatırlatır"), Icons.BELL)
        nt.setOnClickListener {
            notifOn = !notifOn
            if (notifOn) requestNotifPermission()
            refresh()
        }
        col.addView(nt, lp(8))
        notifBtn = nt

        val upd = UiButton(this, T("Güncellemeleri kontrol et"), FrameStyle.SLATE_CARD)
        upd.setOnClickListener { checkUpdate(true) }
        col.addView(upd, lp(12))

        val ver = label("v" + versionName(), 18f, FrameStyle.SLATE.text, true)
        ver.gravity = Gravity.CENTER
        col.addView(ver, lp(16))
        val cp = label("© 2026 Zyven Studios", 12f, Pal.SUB, false)
        cp.gravity = Gravity.CENTER
        col.addView(cp, lp(2))
        return pageScroll(col)
    }

    private fun toggleLanguage() {
        Lang.en = !Lang.en
        settings.edit().putString("lang", if (Lang.en) "en" else "tr").apply()
        val g = game ?: return
        showGame(g)
        showTab(5)
    }

    private fun showProfileEdit() {
        val g = game ?: return
        val box = vcol()
        box.addView(label(T("Adın"), 13f, Pal.TEXT, true), LinearLayout.LayoutParams(WRAP, WRAP))
        val et = EditText(this)
        et.setText(g.save.name)
        et.setTextColor(Pal.TEXT)
        et.setHintTextColor(Pal.SUB)
        et.textSize = 16f
        et.filters = arrayOf<InputFilter>(InputFilter.LengthFilter(16))
        et.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        et.setSingleLine(true)
        box.addView(et, lp(4))
        val err = label("", 12f, Pal.RED, false)
        box.addView(err, lp(4))
        box.addView(label(T("Profil resmi"), 13f, Pal.TEXT, true), lp(10))
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER
        var pick = g.save.avatar
        val tiles = ArrayList<AvatarView>()
        for (k in 0..1) {
            val tile = AvatarView(this, k, g.save.crowns > 0, 84, 96)
            tile.selectedFrame = (k == pick)
            val kk = k
            tile.setOnClickListener {
                pick = kk
                for (i in tiles.indices) tiles[i].selectedFrame = (i == kk)
            }
            tiles.add(tile)
            val tlp = LinearLayout.LayoutParams(WRAP, WRAP)
            tlp.setMargins(dp(8), dp(6), dp(8), 0)
            row.addView(tile, tlp)
        }
        box.addView(row, LinearLayout.LayoutParams(MATCH, WRAP))
        overlay.modalView(
            T("Profilini düzenle"), box,
            Overlay.Btn(T("Kaydet"), action = {
                val raw = et.text.toString().trim()
                g.save.name = raw
                g.save.avatar = pick
                saveNow()
                showGame(g)
                showTab(5)
                overlay.toast(T("Profil güncellendi"))
            }, check = {
                val raw = et.text.toString().trim()
                if (!NAME_RE.matches(raw)) {
                    err.text = T("İsim 3-16 karakter olmalı; sadece harf, rakam, boşluk ve _ kullanabilirsin.")
                    false
                } else {
                    true
                }
            }),
            Overlay.Btn(T("Vazgeç"))
        )
    }

    // ---------- otomatik tıklama uyarısı ----------

    private var tapGuard: TapGuard? = null
    private var botStage = 0          // 0 uyarı yok, 1 ilk uyarı gösterildi, 2 ikinci uyarı gösterildi
    private var botWarnAt = 0L
    private var botLastHit = 0L

    private fun botCheck(tm: Long, x: Float, y: Float) {
        val tg = tapGuard ?: TapGuard(this).also { tapGuard = it }
        val now = android.os.SystemClock.uptimeMillis()
        if (botStage != 0 && now - botLastHit > 20_000L) {
            botStage = 0 // 20 saniye temiz geçtiyse koruma başa döner (hep çalışır)
        }
        if (!tg.record(tm, x, y)) return
        botLastHit = now
        if (botStage == 0) {
            botStage = 1
            botWarnAt = now
            tg.reset()
            overlay.warn(
                T("Otomatik tıklama algılandı"),
                T("Dokunuşların insan elinden gelmiyor gibi görünüyor. Oyunu otomatik tıklayıcı olmadan oyna.\n\nYanlış algılandıysa bu pencereyi kapatıp devam edebilirsin."),
                { t, px, py -> botCheck(t, px, py) },
                null
            )
        } else if (botStage == 1 && now - botWarnAt > 4000L) {
            botStage = 2
            tg.reset()
            overlay.closeTop()
            overlay.warn(
                T("Hile yapmayınız"),
                T("Otomatik tıklamaya devam ediyorsun. Otomatik tıklayıcı kullanmak hile sayılır ve oyunu herkes için adaletsiz yapar.\n\nLütfen otomatik tıklayıcıyı kapat ve oyunu elinle oyna."),
                { t, px, py -> botCheck(t, px, py) },
                null
            )
        }
    }

    // ---------- yenileme ----------

    private fun hintFor(step: Int): String {
        return when (step) {
            1 -> T("İlk işini satın al: yeşil düğmeye dokun.")
            2 -> T("Çalışanın işe başladı! Süpürge yükseltmesi için para biriktir.")
            3 -> T("Yeni sekme açıldı: Geliştirme'ye dokun, süpürgeni yükselt.")
            4 -> T("Hedefler açıldı! İlk görevin ödülünü al.")
            else -> ""
        }
    }

    private fun advance(g: Game, n: Int) {
        g.save.tut = n
        saveNow()
        Sfx.play(Sfx.UNLOCK, 0.5f, 1f)
        when (n) {
            1 -> overlay.toast(T("Harika! Şimdi ilk işini satın al"))
            2 -> overlay.toast(T("İlk çalışanın işe başladı"))
            3 -> overlay.toast(T("Yeni bölüm açıldı: Geliştirme"))
            4 -> overlay.toast(T("Yeni bölüm açıldı: Hedefler"))
            5 -> {
                overlay.toast(T("Öğretici bitti! Menü artık sağ üstteki profil kutusunda"))
                ui.postDelayed({ showCodeInfo(true) }, 900)
            }
        }
        if (n == 1) showTab(0)
        if (n == 3) showTab(0)
    }

    private fun refresh() {
        val g = game ?: return
        val view = gv ?: return
        val gr = gameRoot
        if (gr == null || gr.parent == null) {
            coach?.show(null, "")
            return
        }
        val s = g.save
        g.rollDay(TimeGuard.now(this, s))

        // öğretici ilerlemesi
        val firstCost = g.rank.gens[0].baseCost
        when (s.tut) {
            0 -> if (s.money >= firstCost) advance(g, 1)
            1 -> if (s.gens[0] >= 1) advance(g, 2)
            2 -> if (s.money >= g.tapUpgradeCost()) advance(g, 3)
            3 -> if (s.tapLevel >= 1) advance(g, 4)
            4 -> if (s.qDone != 0L) advance(g, 5)
        }
        val step = s.tut

        view.bonusEnabled = step >= 5
        if (step >= 5 && g.canPromote() && !promoNotified) {
            promoNotified = true
            Sfx.play(Sfx.QUEST, 0.6f, 1f)
            overlay.toast(T("Terfi hazır! Geliştirme sekmesine bak"))
        }

        // üst çubuk
        if (step == 0) {
            view.barProgress = (s.money / firstCost).toFloat()
            view.barText = T("İlk iş için ₺") + Fmt.money(s.money) + " / ₺" + Fmt.money(firstCost)
            view.pointHero = true
        } else if (step == 2) {
            val tc = g.tapUpgradeCost()
            view.barProgress = (s.money / tc).toFloat()
            view.barText = T("Süpürge yükseltmesi: ₺") + Fmt.money(s.money) + " / ₺" + Fmt.money(tc)
            view.pointHero = false
        } else {
            view.barProgress = -1f
            view.pointHero = false
        }

        // yerleşim
        if (step != lastStep) {
            lastStep = step
            val show = if (step == 0) View.GONE else View.VISIBLE
            panelHolder?.visibility = show
            tabBar?.visibility = show
            val hb = hintBar
            if (hb != null) {
                val ht = hintFor(step)
                hb.text = ht
                hb.visibility = View.GONE
            }
            modeRow?.visibility = if (step >= 5) View.VISIBLE else View.GONE
        }
        for (i in tabViews.indices) tabViews[i].locked = !tabUnlocked(i, step)

        // sekme ipuçları
        tabViews[1].glow = step == 3 && tab != 1
        tabViews[2].glow = step == 4 && tab != 2
        pulse(tabViews[1], step == 3 && tab != 1)
        pulse(tabViews[2], step == 4 && tab != 2)

        refreshJobs(g, step)
        refreshPower(g, step)
        refreshQuests(g, step)
        refreshAch(g, step)
        refreshMinigames(g)
        refreshMenu()
        val pbx = profileBox
        if (pbx != null) {
            val lv = g.level()
            pbx.level = lv
            pbx.profile = g.save.avatar
            pbx.crowned = g.save.crowns > 0
            pbx.xpFrac = g.levelFrac()
            if (lastLevel in 1 until lv && step >= 5) {
                Sfx.play(Sfx.UNLOCK, 0.5f, 1.3f)
                overlay.toast(T("Seviye atladın! Seviye ") + lv)
            }
            lastLevel = lv
        }
        updateCoach(step)
    }

    private fun refreshJobs(g: Game, step: Int) {
        val s = g.save
        for (i in jobRows.indices) {
            val row = jobRows[i]
            val def = g.rank.gens[i]
            val owned = s.gens[i]
            val visible = if (step == 1) {
                i == 0
            } else {
                i == 0 || owned > 0 || s.gens[i - 1] > 0 || s.money >= def.baseCost * 0.5
            }
            row.root.visibility = if (visible) View.VISIBLE else View.GONE
            if (!visible) continue

            row.badge.value = owned.toString()
            val nm = g.nextMilestone(owned)
            val k = g.buyCount(i, buyMode)
            val kk = if (k < 1) 1 else k
            // Kazanç önizlemesi: yalnızca okuma (oyun kuralı değişmez)
            val bg = g.perUnit(i) / g.milestoneMult(owned)
            val gain = bg * ((owned + kk) * g.milestoneMult(owned + kk) - owned * g.milestoneMult(owned))
            val lv = T("Sv") + " " + owned + " → " + (owned + kk) + "  ·  "
            val gs = "+" + Fmt.rate(gain) + T(" ₺/sn")
            val sb = SpannableStringBuilder(lv + gs)
            sb.setSpan(ForegroundColorSpan(Pal.GAIN), lv.length, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if (row.sub.text.toString() != sb.toString()) row.sub.text = sb
            setT(row.ms, if (nm > 0) T("×2 için ") + nm else T("Tam çarpan"))
            var prev = 0
            for (x in Game.MILESTONES) if (x <= owned) prev = x
            row.bar.progress = if (nm > 0) (owned - prev).toFloat() / (nm - prev).toFloat() else 1f

            val cost = g.bulkCost(i, kk)
            row.btn.set(T("Yükselt"), "₺" + Fmt.money(cost))
            row.btn.applyOn(k >= 1)
        }
        val mbb = modeBtn
        if (mbb != null) mbb.set(if (buyMode == Game.MODE_MAX) T("Maks") else "×" + buyMode)
        if (jobRows.isNotEmpty()) pulse(jobRows[0].btn, step == 1)
    }

    private fun refreshPower(g: Game, step: Int) {
        val tt = tapTitle ?: return
        val ts = tapSub ?: return
        val tb = tapBtn ?: return
        val s = g.save
        setT(tt, T(g.rank.tapName) + (if (Lang.en) "  ·  Lv " else "  ·  Sv ") + s.tapLevel + "/" + Game.TAP_MAX_LEVEL)
        setT(ts, T("Dokunuş başına ₺") + Fmt.rate(g.tapValue()))
        if (g.tapMaxed()) {
            setT(tb, T("En üst\nseviye"))
            tb.applyStyle(FrameStyle.DISABLED)
        } else {
            setT(tb, T("Yükselt\n₺") + Fmt.money(g.tapUpgradeCost()))
            tb.applyStyle(if (s.money >= g.tapUpgradeCost()) FrameStyle.GOOD else FrameStyle.DISABLED)
        }
        pulse(tb, step == 3 && tab == 1)
        val pbtn = promoBtn
        val pnote = promoNote
        if (pbtn != null && pnote != null) {
            if (!g.hasNextRank()) {
                val crownInfo = if (s.crowns > 0) T("  Taçların: ") + s.crowns + " (+%" + (s.crowns * Game.CROWN_BONUS * 100).toInt() + ")" else ""
                if (g.canCrown()) {
                    pbtn.applyStyle(FrameStyle.GOLD)
                    setT(pbtn, T("Taç giy"))
                    setT(pnote, T("Hazırsın! Şimdi +") + g.crownGain() + T(" Taç kazanırsın.") + crownInfo)
                } else {
                    pbtn.applyStyle(FrameStyle.DISABLED)
                    setT(pbtn, T("Taç giy"))
                    setT(pnote, T("Taç için ₺") + Fmt.money(g.rank.promoTarget) + T(" kazan.") + crownInfo)
                }
            } else if (g.canPromote()) {
                pbtn.applyStyle(FrameStyle.GOLD)
                setT(pbtn, T("Terfi et"))
                setT(pnote, T("Hazırsın! ") + T(g.rank.nextName) + T(" olmak için dokun."))
            } else {
                pbtn.applyStyle(FrameStyle.DISABLED)
                setT(pbtn, T("Terfi et"))
                setT(pnote, T("Terfi için ₺") + Fmt.money(g.rank.promoTarget) + T(" kazan."))
            }
        }
        val kc = kartonCard
        if (kc != null) kc.visibility = if (step >= 5 && g.rank.cardboard && (s.story and 1) != 0) View.VISIBLE else View.GONE
        val kb = kartonBtn
        if (kb != null) {
            val left = cooldownLeft()
            if (left > 0L) {
                setT(kb, T("Bekle\n") + (left / 60000L) + ":" + String.format(java.util.Locale.US, "%02d", (left / 1000L) % 60L))
                kb.applyStyle(FrameStyle.DISABLED)
            } else {
                setT(kb, T("Çiz"))
                kb.applyStyle(FrameStyle.GOOD)
            }
        }
        val p = g.promoProgress().toFloat()
        promoBar?.progress = p
        val pt = promoText
        if (pt != null) setT(pt, "₺" + Fmt.money(s.runEarned) + " / ₺" + Fmt.money(g.rank.promoTarget) + "  (%" + (p * 100f).toInt() + ")")
    }

    private fun refreshQuests(g: Game, step: Int) {
        val sb = StringBuilder()
        sb.append(step).append('|')
        for (q in Quests.daily) {
            sb.append((Quests.fraction(g, q) * 20f).toInt()).append(Quests.isClaimed(g, q, true)).append(',')
        }
        var n = 0
        for (q in Quests.perm) {
            if (Quests.isClaimed(g, q, false)) continue
            if (n >= 4) break
            sb.append(q.id).append(':').append((Quests.fraction(g, q) * 20f).toInt()).append(Quests.isDone(g, q)).append(',')
            n++
        }
        val sig = sb.toString()
        if (sig != questSig) {
            questSig = sig
            rebuildQuests(g)
        }
        // öğretici: ilk görev ödülü
        for ((i, b) in claimBtns.withIndex()) pulse(b, step == 4 && i == 0 && tab == 2)
        // sekmede "alınabilir ödül" göstergesi yok; Görevler sekmesine rozet yerine ipucu çubuğu yeterli
    }

    private fun refreshMenu() {
        val sb = soundBtn ?: return
        val nb = notifBtn ?: return
        sb.set(soundOn)
        musicBtn?.set(musicOn)
        nb.set(notifOn)
    }
}
