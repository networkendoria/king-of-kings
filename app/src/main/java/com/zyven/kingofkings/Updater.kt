package com.zyven.kingofkings

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** GitHub Releases'te daha yeni bir derleme var mı diye bakar. */
object Updater {
    const val API = "https://api.github.com/repos/networkendoria/king-of-kings/releases/tags/dev-latest"
    const val APK = "https://github.com/networkendoria/king-of-kings/releases/download/dev-latest/KingOfKings.apk"

    /** Yayındaki derleme numarası; bulunamazsa null. Arka plan iş parçacığında çağrılmalı. */
    fun latestBuild(): Int? {
        var conn: HttpURLConnection? = null
        try {
            conn = URL(API).openConnection() as HttpURLConnection
            conn.connectTimeout = 6000
            conn.readTimeout = 6000
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            if (conn.responseCode != 200) return null
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val body = JSONObject(text).optString("body", "")
            val m = Regex("build=(\\d+)").find(body) ?: return null
            return m.groupValues[1].toIntOrNull()
        } catch (e: Exception) {
            return null
        } finally {
            conn?.disconnect()
        }
    }
}
