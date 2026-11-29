package com.example.data.updates

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

data class QuietBoxRelease(val tag: String, val digest: String, val size: Long, val url: String)

class QuietBoxUpdates(private val context: Context) {
    companion object {
        const val REPOSITORY = "https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer"
        internal const val API = "https://api.github.com/repos/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases/latest"
        private const val MAX_APK_BYTES = 100L * 1024 * 1024
        private const val APK_TYPE = "application/vnd.android.package-archive"

        fun isNewer(tag: String, current: String): Boolean {
            fun version(value: String) = value.removePrefix("v").split('.').let { parts ->
                if (parts.size !in 2..3) null
                else parts.map { it.toIntOrNull()?.takeIf { n -> n >= 0 } }.takeIf { it.none { n -> n == null } }
            }
            val remote = version(tag) ?: return false
            val installed = version(current) ?: return false
            for (i in 0..2) {
                val diff = (remote.getOrNull(i) ?: 0).compareTo(installed.getOrNull(i) ?: 0)
                if (diff != 0) return diff > 0
            }
            return false
        }
    }

    @Suppress("DEPRECATION")
    val installedVersion: String
        get() = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

    suspend fun check(): QuietBoxRelease? = withContext(Dispatchers.IO) {
        val connection = connect(API)
        try {
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val tag = json.getString("tag_name")
            if (json.optBoolean("draft") || json.optBoolean("prerelease") || !isNewer(tag, installedVersion)) {
                return@withContext null
            }
            val assets = json.getJSONArray("assets")
            val apk = (0 until assets.length()).map { assets.getJSONObject(it) }
                .singleOrNull { it.optString("name") == "QuietBox.apk" }
                ?: throw IOException("This release has no APK.")
            val url = apk.getString("browser_download_url")
            val digest = apk.optString("digest").removePrefix("sha256:")
            val size = apk.optLong("size")
            if (url != "$REPOSITORY/releases/download/$tag/QuietBox.apk" ||
                !digest.matches(Regex("[a-f0-9]{64}")) || size !in 1..MAX_APK_BYTES
            ) throw IOException("The release APK could not be verified.")
            QuietBoxRelease(tag, digest, size, url)
        } finally {
            connection.disconnect()
        }
    }

    suspend fun download(release: QuietBoxRelease, onProgress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val directory = File(context.cacheDir, "updates")
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Could not create the update directory.")
        val temporary = File.createTempFile("download-", ".apk", context.cacheDir)
        val destination = File(directory, "QuietBox.apk")
        try {
            val connection = connect(release.url)
            try {
                val digest = MessageDigest.getInstance("SHA-256")
                var count = 0L
                connection.inputStream.use { source ->
                    temporary.outputStream().use { sink ->
                        val buffer = ByteArray(32 * 1024)
                        while (true) {
                            ensureActive()
                            val read = source.read(buffer)
                            if (read == -1) break
                            count += read
                            if (count > release.size) throw IOException("The APK size is invalid.")
                            digest.update(buffer, 0, read)
                            sink.write(buffer, 0, read)
                            onProgress(count.toFloat() / release.size)
                        }
                    }
                }
                if (count != release.size || digest.digest().toHex() != release.digest) {
                    throw IOException("The downloaded APK checksum does not match.")
                }
                verifyPackage(temporary, release.tag)
                if (!temporary.renameTo(destination)) throw IOException("Could not save the verified update.")
                destination
            } finally {
                connection.disconnect()
            }
        } finally {
            temporary.delete()
        }
    }

    fun install(file: File) {
        if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
            context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.fromParts("package", context.packageName, null)))
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
        context.startActivity(Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, APK_TYPE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        })
    }

    @Suppress("DEPRECATION")
    private fun verifyPackage(file: File, tag: String) {
        val pm = context.packageManager
        val flag = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val installed = pm.getPackageInfo(context.packageName, flag)
        val update = pm.getPackageArchiveInfo(file.absolutePath, flag)
            ?: throw IOException("Android could not read the APK.")
        fun signers(info: PackageInfo) = if (Build.VERSION.SDK_INT >= 28) {
            info.signingInfo?.apkContentsSigners
        } else info.signatures
        fun certs(info: PackageInfo) = signers(info)?.map { it.toByteArray().toHex() }?.toSet().orEmpty()
        fun versionCode(info: PackageInfo) = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
        if (update.packageName != context.packageName || update.versionName != tag.removePrefix("v") ||
            versionCode(update) <= versionCode(installed) ||
            certs(update).isEmpty() || certs(update) != certs(installed)
        ) throw IOException("The update does not match the installed QuietBox signing key or version.")
    }

    private fun connect(address: String): HttpsURLConnection {
        var current = URL(address)
        repeat(5) {
            val host = current.host.lowercase()
            if (current.protocol != "https" ||
                (host != "api.github.com" && host != "github.com" && !host.endsWith(".githubusercontent.com"))
            ) throw IOException("GitHub returned an unexpected download location.")
            val connection = (current.openConnection() as HttpsURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("User-Agent", "QuietBox Android")
            }
            when (val code = connection.responseCode) {
                200 -> return connection
                301, 302, 303, 307, 308 -> {
                    val location = connection.getHeaderField("Location")
                    connection.disconnect()
                    if (location.isNullOrEmpty()) throw IOException("GitHub did not provide a download location.")
                    current = URL(current, location)
                }
                else -> {
                    connection.disconnect()
                    if (code == 403 || code == 429) throw IOException("GitHub rate limit reached. Try again later.")
                    throw IOException("GitHub returned HTTP $code.")
                }
            }
        }
        throw IOException("Too many download redirects.")
    }

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
}
