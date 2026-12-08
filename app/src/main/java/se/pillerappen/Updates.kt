package se.pillerappen

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Kollar om det finns en nyare version av appen bland releaserna på GitHub. */
object Updates {
    const val REPO = "felixarvid2/Piller-appen"
    private const val LATEST_URL = "https://api.github.com/repos/$REPO/releases/latest"

    data class Release(val version: String, val apkUrl: String, val pageUrl: String, val notes: String)

    fun currentVersion(ctx: Context): String =
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "0"

    /** "v1.2.3" -> [1, 2, 3]. Delar som inte är tal (t.ex. "-beta") ignoreras. */
    fun parse(version: String): List<Int> =
        version.trim().removePrefix("v").removePrefix("V")
            .substringBefore('-').split('.')
            .map { it.toIntOrNull() ?: 0 }

    /** true om [remote] är en senare version än [local]. */
    fun isNewer(remote: String, local: String): Boolean {
        val r = parse(remote)
        val l = parse(local)
        for (i in 0 until maxOf(r.size, l.size)) {
            val a = r.getOrElse(i) { 0 }
            val b = l.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }

    /** Hämtar senaste releasen. Kastar ett undantag om GitHub inte går att nå. */
    suspend fun fetchLatest(): Release = withContext(Dispatchers.IO) {
        val conn = URL(LATEST_URL).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            conn.setRequestProperty("User-Agent", "Piller-appen")
            val code = conn.responseCode
            if (code != 200) throw IllegalStateException("GitHub svarade $code")
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val pageUrl = json.getString("html_url")
            val assets = json.optJSONArray("assets")
            val apks = (0 until (assets?.length() ?: 0))
                .map { assets!!.getJSONObject(it) }
                .filter { it.getString("name").endsWith(".apk") }
            val apk = apks.firstOrNull { it.getString("name") == "Piller-appen.apk" } ?: apks.firstOrNull()
            Release(
                version = json.getString("tag_name").removePrefix("v"),
                apkUrl = apk?.getString("browser_download_url") ?: pageUrl,
                pageUrl = pageUrl,
                notes = json.optString("body", ""),
            )
        } finally {
            conn.disconnect()
        }
    }
}
