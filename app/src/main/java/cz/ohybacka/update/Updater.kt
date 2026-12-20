package cz.ohybacka.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import cz.ohybacka.BuildConfig
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(val versionCode: Int, val versionName: String, val apkUrl: String, val notes: String, val changes: String? = null)

object Updater {
    const val TAG = "Latest&Greatest"
    val releasePage = "https://github.com/${BuildConfig.GH_REPO}/releases/tag/Latest%26Greatest"
    val apkDirect = "https://github.com/${BuildConfig.GH_REPO}/releases/download/Latest%26Greatest/engineer-tool.apk"

    /** Zjistí poslední vydání na GitHubu; vrací null, pokud není novější verze. */
    fun check(): UpdateInfo? {
        val url = URL("https://api.github.com/repos/${BuildConfig.GH_REPO}/releases/tags/Latest%26Greatest")
        val con = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000; readTimeout = 8000
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        try {
            if (con.responseCode != 200) return null
            val js = JSONObject(con.inputStream.bufferedReader().readText())
            val body = js.optString("body")
            val code = Regex("versionCode:\\s*(\\d+)").find(body)?.groupValues?.get(1)?.toIntOrNull() ?: return null
            val name = Regex("Verze:\\s*([0-9.]+)").find(body)?.groupValues?.get(1) ?: "0.$code"
            val assets = js.optJSONArray("assets") ?: return null
            var apk: String? = null
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.optString("name") == "engineer-tool.apk") { apk = a.optString("browser_download_url"); break }
                if (apk == null && a.optString("name").endsWith(".apk")) apk = a.optString("browser_download_url")
            }
            if (apk == null || code <= BuildConfig.VERSION_CODE) return null
            val changes = body.substringAfter("Změny:", "").substringBefore("\n\n").trim().ifBlank { null }
            return UpdateInfo(code, name, apk, body, changes)
        } finally {
            con.disconnect()
        }
    }

    /** Stáhne APK do cache, průběh 0..1. */
    fun download(ctx: Context, info: UpdateInfo, progress: (Float) -> Unit): File {
        val dir = File(ctx.cacheDir, "updates").apply { mkdirs() }
        val out = File(dir, "engineer-tool.apk")
        var u = URL(info.apkUrl)
        var con: HttpURLConnection
        var hops = 0
        while (true) {
            con = (u.openConnection() as HttpURLConnection).apply { instanceFollowRedirects = false; connectTimeout = 15000; readTimeout = 30000 }
            val rc = con.responseCode
            if (rc in 300..399 && hops < 5) {
                u = URL(u, con.getHeaderField("Location")); con.disconnect(); hops++; continue
            }
            if (rc != 200) throw IllegalStateException("HTTP $rc")
            break
        }
        val total = con.contentLengthLong
        con.inputStream.use { input ->
            out.outputStream().use { o ->
                val buf = ByteArray(64 * 1024)
                var done = 0L
                var last = -1
                while (true) {
                    val n = input.read(buf); if (n < 0) break
                    o.write(buf, 0, n); done += n
                    if (total > 0) {
                        val pct = (done * 100 / total).toInt()
                        if (pct != last) { last = pct; progress(pct / 100f) }
                    }
                }
            }
        }
        con.disconnect()
        return out
    }

    fun canInstall(ctx: Context) = ctx.packageManager.canRequestPackageInstalls()

    fun openInstallPermission(ctx: Context) {
        ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun install(ctx: Context, apk: File) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", apk)
        ctx.startActivity(Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun invite(ctx: Context) {
        val text = "Ahoj, posílám ti aplikaci Engineer Tool (Ohýbačka): šablony řezů pro ohyby a T-spoje trubek, k tisku na A4.\n\n" +
            "Stáhni si ji tady: $apkDirect\n\n" +
            "Při instalaci povol v telefonu „Instalovat neznámé aplikace“ pro prohlížeč nebo správce souborů. Aplikace se pak sama aktualizuje."
        val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
        ctx.startActivity(Intent.createChooser(send, "Pozvat do Engineer Tool").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
