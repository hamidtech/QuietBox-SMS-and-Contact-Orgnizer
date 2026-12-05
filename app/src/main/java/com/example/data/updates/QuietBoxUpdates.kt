package com.example.data.updates

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection

class QuietBoxUpdates(private val context: Context) {
    companion object {
        const val REPOSITORY = "https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer"
        internal const val API = "https://api.github.com/repos/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases/latest"
        private const val MAX_APK_BYTES = 100L * 1024 * 1024
        private val RELEASE_TAG = Regex("v[0-9]+[.][0-9]+([.][0-9]+)?")
        private val INSTALLED_PREVIEW = Regex("(v?[0-9]+[.][0-9]+[.][0-9]+)-rc[.][1-9][0-9]*")
        private val SHA256 = Regex("[a-f0-9]{64}")

        fun isNewer(tag: String, current: String): Boolean {
            fun version(value: String) = value.removePrefix("v").split('.').let { parts ->
                if (parts.size !in 2..3) null
                else parts.map { it.toIntOrNull()?.takeIf { n -> n >= 0 } }.takeIf { it.none { n -> n == null } }
            }
            val remote = version(tag) ?: return false
            val preview = INSTALLED_PREVIEW.matchEntire(current)
            val installed = version(preview?.groupValues?.get(1) ?: current) ?: return false
            for (i in 0..2) {
                val diff = (remote.getOrNull(i) ?: 0).compareTo(installed.getOrNull(i) ?: 0)
                if (diff != 0) return diff > 0
            }
            return preview != null
        }

        internal fun releasePage(json: JSONObject, current: String): String? {
            val tag = json.getString("tag_name")
            if (json.optBoolean("draft") || json.optBoolean("prerelease") ||
                !RELEASE_TAG.matches(tag) || !isNewer(tag, current)
            ) {
                return null
            }
            val assets = json.getJSONArray("assets")
            val apk = (0 until assets.length()).map { assets.getJSONObject(it) }
                .singleOrNull { it.optString("name") == "QuietBox.apk" }
                ?: throw IOException("This release has no APK.")
            val url = apk.getString("browser_download_url")
            val digest = apk.optString("digest")
            val size = apk.optLong("size")
            if (url != "$REPOSITORY/releases/download/$tag/QuietBox.apk" ||
                !digest.startsWith("sha256:") || !SHA256.matches(digest.removePrefix("sha256:")) || size !in 1..MAX_APK_BYTES
            ) throw IOException("The release APK metadata is invalid.")
            return "$REPOSITORY/releases/tag/$tag"
        }
    }

    @Suppress("DEPRECATION")
    val installedVersion: String
        get() = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

    suspend fun check(): String? = withContext(Dispatchers.IO) {
        val connection = connect()
        try {
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            releasePage(json, installedVersion)
        } finally {
            connection.disconnect()
        }
    }

    private fun connect(): HttpsURLConnection {
        val connection = (URL(API).openConnection() as HttpsURLConnection).apply {
            instanceFollowRedirects = false
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("User-Agent", "QuietBox Android")
        }
        val code = connection.responseCode
        if (code == 200) return connection
        connection.disconnect()
        if (code == 403 || code == 429) throw IOException("GitHub rate limit reached. Try again later.")
        throw IOException("GitHub returned HTTP $code.")
    }
}
