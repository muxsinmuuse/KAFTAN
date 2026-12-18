package com.kaftan.game

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val code: Int,
    val tag: String,
    val so: String,
    val en: String,
    val url: String,
    val size: Long
)

/** Update toos ah: wuxuu eegaa GitHub Release-ka ugu dambeeya (waa in repo-gu public yahay). */
object Updater {
    fun currentCode(ctx: Context): Int = try {
        PackageInfoCompat.getLongVersionCode(ctx.packageManager.getPackageInfo(ctx.packageName, 0)).toInt()
    } catch (e: Exception) {
        0
    }

    fun check(ctx: Context): UpdateInfo? {
        val conn = URL("https://api.github.com/repos/" + BuildConfig.REPO + "/releases/latest")
            .openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 10000
            conn.readTimeout = 10000
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            conn.setRequestProperty("User-Agent", "Kaftan-Updater")
            if (conn.responseCode != 200) return null
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val j = JSONObject(text)
            val tag = j.optString("tag_name", "")
            val code = tag.removePrefix("v").toIntOrNull() ?: return null
            if (code <= currentCode(ctx)) return null
            val assets = j.optJSONArray("assets") ?: return null
            var url = ""
            var size = 0L
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.optString("name").endsWith(".apk")) {
                    url = a.optString("browser_download_url")
                    size = a.optLong("size")
                    break
                }
            }
            if (url.isEmpty()) return null
            var so = ""
            var en = ""
            for (line in j.optString("body", "").lines()) {
                val l = line.trim()
                if (l.startsWith("SO:")) so = l.removePrefix("SO:").trim()
                else if (l.startsWith("EN:")) en = l.removePrefix("EN:").trim()
            }
            if (so.isEmpty()) so = en
            if (en.isEmpty()) en = so
            return UpdateInfo(code, tag, so, en, url, size)
        } finally {
            conn.disconnect()
        }
    }

    fun apkFile(ctx: Context, info: UpdateInfo): File {
        val dir = File(ctx.cacheDir, "updates")
        dir.mkdirs()
        return File(dir, "kaftan-" + info.tag + ".apk")
    }

    fun cleanOld(ctx: Context) {
        try {
            File(ctx.cacheDir, "updates").listFiles()?.forEach { it.delete() }
        } catch (e: Exception) {
        }
    }

    /** Haddii faylka horey u jiray oo cabbirkiisu sax yahay, mar kale lama soo dajiyo. */
    fun download(ctx: Context, info: UpdateInfo, onProgress: (Long) -> Unit): File? {
        val file = apkFile(ctx, info)
        if (file.exists() && info.size > 0 && file.length() == info.size) {
            onProgress(info.size)
            return file
        }
        val part = File(file.path + ".part")
        var conn: HttpURLConnection? = null
        try {
            conn = URL(info.url).openConnection() as HttpURLConnection
            conn.connectTimeout = 15000
            conn.readTimeout = 20000
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", "Kaftan-Updater")
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.use { input ->
                part.outputStream().use { out ->
                    val buf = ByteArray(32 * 1024)
                    var total = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        total += n
                        onProgress(total)
                    }
                }
            }
            if (file.exists()) file.delete()
            if (!part.renameTo(file)) return null
            return file
        } catch (e: Exception) {
            return null
        } finally {
            conn?.disconnect()
        }
    }

    /** true = rakibaadda waa la furay; false = fasax loo baahan yahay (settings ayaa la furay). */
    fun install(ctx: Context, file: File): Boolean {
        if (Build.VERSION.SDK_INT >= 26 && !ctx.packageManager.canRequestPackageInstalls()) {
            val i = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName))
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
            return false
        }
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
        val i = Intent(Intent.ACTION_VIEW)
        i.setDataAndType(uri, "application/vnd.android.package-archive")
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
        return true
    }
}
