package com.vn.hieuly.core.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

@Serializable
data class AppUpdateInfo(
    val version: String,
    val tagName: String = "",
    val title: String = "",
    val releaseNotes: String = "",
    val assetName: String = "",
    val sizeBytes: Long = 0L,
    val downloadUrl: String = "",
    val htmlUrl: String = "",
    val source: String = "",
)

object AppUpdater {
    private val json = Json { ignoreUnknownKeys = true }

    fun isNewerVersion(remote: String, current: String): Boolean {
        val r = remote.trim().removePrefix("v").removePrefix("V").split(".").map { it.toIntOrNull() ?: 0 }
        val c = current.trim().removePrefix("v").removePrefix("V").split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(r.size, c.size)
        for (i in 0 until maxLen) {
            val rv = r.getOrElse(i) { 0 }
            val cv = c.getOrElse(i) { 0 }
            if (rv != cv) return rv > cv
        }
        return false
    }

    private const val GITHUB_LATEST_API = "https://api.github.com/repos/maihieupx/HIEULY/releases/latest"

    suspend fun checkForUpdate(
        okHttp: OkHttpClient,
        baseUrl: String,
        currentVersion: String,
    ): Result<AppUpdateInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            // 1) Try backend proxy first
            val backendInfo = runCatching {
                val url = "${baseUrl.trimEnd('/')}/api/app-version"
                val req = Request.Builder().url(url).get().build()
                okHttp.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) return@runCatching null
                    val text = res.body?.string().orEmpty()
                    if (text.isBlank()) return@runCatching null
                    json.decodeFromString<AppUpdateInfo>(text)
                }
            }.getOrNull()

            if (backendInfo != null &&
                backendInfo.downloadUrl.isNotBlank() &&
                isNewerVersion(backendInfo.version, currentVersion)
            ) {
                return@runCatching backendInfo
            }

            // 2) Direct GitHub Releases API fallback (resilient if Worker hits GitHub API rate limit)
            val ghInfo = runCatching {
                val req = Request.Builder()
                    .url(GITHUB_LATEST_API)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "HIEULY-Android-Updater/1.0")
                    .get()
                    .build()
                okHttp.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) return@runCatching null
                    val text = res.body?.string().orEmpty()
                    if (text.isBlank()) return@runCatching null
                    val root = json.parseToJsonElement(text).jsonObject
                    val tag = root["tag_name"]?.jsonPrimitive?.content?.trim().orEmpty()
                    val version = tag.removePrefix("v").removePrefix("V")
                    val assets = root["assets"]?.jsonArray.orEmpty()
                    val apk = assets
                        .mapNotNull { runCatching { it.jsonObject }.getOrNull() }
                        .firstOrNull {
                            it["name"]?.jsonPrimitive?.content?.lowercase()?.endsWith(".apk") == true
                        } ?: return@runCatching null
                    val downloadUrl = apk["browser_download_url"]?.jsonPrimitive?.content.orEmpty()
                    if (version.isBlank() || downloadUrl.isBlank()) return@runCatching null
                    AppUpdateInfo(
                        version = version,
                        tagName = tag,
                        title = root["name"]?.jsonPrimitive?.content.orEmpty().ifBlank { "HIEULY $tag" },
                        releaseNotes = root["body"]?.jsonPrimitive?.content.orEmpty(),
                        assetName = apk["name"]?.jsonPrimitive?.content.orEmpty(),
                        sizeBytes = apk["size"]?.jsonPrimitive?.longOrNull ?: 0L,
                        downloadUrl = downloadUrl,
                        htmlUrl = root["html_url"]?.jsonPrimitive?.content.orEmpty(),
                        source = "github-direct",
                    )
                }
            }.getOrNull()

            if (ghInfo != null && isNewerVersion(ghInfo.version, currentVersion)) {
                ghInfo
            } else {
                null
            }
        }
    }

    suspend fun downloadApk(
        context: Context,
        okHttp: OkHttpClient,
        downloadUrl: String,
        fileName: String,
        onProgress: (Float) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "updates").apply {
                if (exists()) deleteRecursively()
                mkdirs()
            }
            val safeName = fileName.ifBlank { "HIEULY-update.apk" }.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val target = File(dir, safeName)

            val req = Request.Builder()
                .url(downloadUrl)
                .header("Accept", "application/octet-stream")
                .build()
            okHttp.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    throw IOException("Không tải được bản cập nhật (HTTP ${res.code})")
                }
                val body = res.body ?: throw IOException("Dữ liệu APK trống")
                val total = body.contentLength()
                var readTotal = 0L
                val buf = ByteArray(16 * 1024)
                body.byteStream().use { input ->
                    FileOutputStream(target).use { output ->
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            output.write(buf, 0, n)
                            readTotal += n
                            if (total > 0L) {
                                withContext(Dispatchers.Main) {
                                    onProgress((readTotal.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                                }
                            }
                        }
                        output.flush()
                    }
                }
            }
            withContext(Dispatchers.Main) { onProgress(1f) }
            target
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    /** Launches Android package installer to update in place (preserves all login & app data!). */
    fun installApk(context: Context, apkFile: File): Boolean {
        if (!canInstallPackages(context)) {
            openInstallPermissionSettings(context)
            return false
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return true
    }
}
