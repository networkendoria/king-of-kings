package com.zyven.kingofkings

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** GitHub Releases'te daha yeni bir derleme var mı diye bakar; indirir ve kurulumu başlatır. */
object Updater {
    const val API = "https://api.github.com/repos/networkendoria/king-of-kings/releases/tags/dev-latest"
    const val APK = "https://github.com/networkendoria/king-of-kings/releases/download/dev-latest/KingOfKings.apk"

    class Info(val build: Int, val size: Long)

    /** Yayındaki derleme ve dosya boyutu; bulunamazsa null. Arka plan iş parçacığında çağrılmalı. */
    fun latest(): Info? {
        var conn: HttpURLConnection? = null
        try {
            conn = URL(API).openConnection() as HttpURLConnection
            conn.connectTimeout = 6000
            conn.readTimeout = 6000
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            if (conn.responseCode != 200) return null
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val o = JSONObject(text)
            val m = Regex("build=(\\d+)").find(o.optString("body", "")) ?: return null
            val b = m.groupValues[1].toIntOrNull() ?: return null
            var size = 0L
            val a = o.optJSONArray("assets")
            if (a != null) {
                for (i in 0 until a.length()) {
                    val x = a.optJSONObject(i) ?: continue
                    if (x.optString("name", "").endsWith(".apk")) size = x.optLong("size", 0L)
                }
            }
            return Info(b, size)
        } catch (e: Exception) {
            return null
        } finally {
            conn?.disconnect()
        }
    }

    /** Bağlantı ücretsiz/sınırsız mı (Wi-Fi gibi)? Mobil veri ya da ölçülü bağlantıda false. */
    fun isUnmetered(ctx: Context): Boolean =
        try {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            cm.activeNetworkInfo?.isConnected == true && !cm.isActiveNetworkMetered
        } catch (e: Throwable) {
            false
        }

    /** APK'yı indirir. Başarısızsa null. Arka plan iş parçacığında çağrılmalı. */
    fun download(ctx: Context): File? {
        var conn: HttpURLConnection? = null
        try {
            val dir = File(ctx.cacheDir, "update")
            dir.mkdirs()
            val tmp = File(dir, "KingOfKings.apk.part")
            val out = File(dir, "KingOfKings.apk")
            conn = URL(APK).openConnection() as HttpURLConnection
            conn.connectTimeout = 10000
            conn.readTimeout = 15000
            conn.instanceFollowRedirects = true
            if (conn.responseCode != 200) return null
            conn.inputStream.use { input ->
                tmp.outputStream().use { o -> input.copyTo(o) }
            }
            if (tmp.length() < 100_000L) return null
            if (out.exists()) out.delete()
            if (!tmp.renameTo(out)) return null
            return out
        } catch (e: Exception) {
            return null
        } finally {
            conn?.disconnect()
        }
    }

    /** İndirilen APK'yı sistem kurucusuna verir (kullanıcı "Güncelle"ye basar). */
    fun install(ctx: Context, apk: File): String? {
        try {
            val pi = ctx.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            val id = pi.createSession(params)
            val session = pi.openSession(id)
            session.openWrite("apk", 0, apk.length()).use { o ->
                apk.inputStream().use { it.copyTo(o) }
                session.fsync(o)
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val pend = PendingIntent.getBroadcast(ctx, id, Intent(ctx, InstallReceiver::class.java), flags)
            session.commit(pend.intentSender)
            session.close()
            return null
        } catch (e: Throwable) {
            return e.javaClass.simpleName + ": " + (e.message ?: "").take(80)
        }
    }
}

/** Kurucudan gelen sonucu işler: kullanıcı onayı gerekiyorsa onay ekranını açar. */
class InstallReceiver : BroadcastReceiver() {
    @Suppress("DEPRECATION")
    override fun onReceive(ctx: Context, intent: Intent) {
        Lang.load(ctx)
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val i = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                if (i != null) {
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    try {
                        ctx.startActivity(i)
                    } catch (e: Exception) {
                        Toast.makeText(ctx, T("Kurulum ekranı açılamadı"), Toast.LENGTH_LONG).show()
                    }
                }
            }
            PackageInstaller.STATUS_SUCCESS -> {}
            PackageInstaller.STATUS_FAILURE_BLOCKED -> {
                Toast.makeText(ctx, T("Güncellemeyi kurmak için bu uygulamaya izin ver"), Toast.LENGTH_LONG).show()
                try {
                    ctx.startActivity(
                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (e: Exception) {
                }
            }
            else -> Toast.makeText(ctx, T("Güncelleme kurulamadı. Menü'den tekrar dene"), Toast.LENGTH_LONG).show()
        }
    }
}
