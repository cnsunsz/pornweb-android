package com.pornweb.android.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import com.google.gson.JsonParser
import com.pornweb.android.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

data class AppUpdateInfo(
    val version: String,
    val tagName: String,
    val releaseNotes: String,
    val apkUrl: String?,
    val apkName: String?,
    val apkSizeBytes: Long,
    val htmlUrl: String
)

sealed interface UpdateCheckResult {
    data class Available(val info: AppUpdateInfo) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data class Skipped(val reason: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

class AppUpdater(private val context: Context) {
    private val prefs = context.getSharedPreferences("pw_updater", Context.MODE_PRIVATE)

    // Dedicated client with NO PornWeb auth/baseUrl interceptors so tokens never leak to GitHub.
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val _availableUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    val availableUpdate = _availableUpdate.asStateFlow()

    var ignoredVersion: String
        get() = prefs.getString(KEY_IGNORED_VERSION, null).orEmpty()
        set(value) {
            prefs.edit().putString(KEY_IGNORED_VERSION, value).apply()
        }

    fun ignoreVersion(version: String) {
        ignoredVersion = version
    }

    suspend fun checkLatest(force: Boolean = false): UpdateCheckResult {
        if (!force) {
            val last = prefs.getLong(KEY_LAST_CHECK_AT, 0L)
            if (System.currentTimeMillis() - last < AUTO_CHECK_INTERVAL_MS) {
                return UpdateCheckResult.Skipped("throttled")
            }
        }
        return withContext(Dispatchers.IO) {
            try {
                val req = Request.Builder()
                    .url(LATEST_RELEASE_API)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "PornWeb-Android/${BuildConfig.VERSION_NAME}")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext UpdateCheckResult.Error("检查更新失败 (HTTP ${resp.code})")
                    }
                    val body = resp.body?.string().orEmpty()
                    if (body.isBlank()) {
                        return@withContext UpdateCheckResult.Error("更新接口返回为空")
                    }
                    val root = JsonParser.parseString(body).asJsonObject
                    val tagName = root.get("tag_name")?.asString?.trim().orEmpty()
                    if (tagName.isEmpty()) {
                        return@withContext UpdateCheckResult.Error("未解析到版本号")
                    }
                    val remoteVersion = tagName.removePrefix("v").removePrefix("V").trim()
                    val htmlUrl = root.get("html_url")?.asString?.trim().orEmpty()
                        .ifBlank { RELEASES_PAGE_URL }
                    val rawNotes = root.get("body")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                    val cleanNotes = cleanReleaseNotes(rawNotes)

                    var apkUrl: String? = null
                    var apkName: String? = null
                    var apkSize = 0L
                    val assets = root.getAsJsonArray("assets")
                    if (assets != null) {
                        var fallbackUrl: String? = null
                        var fallbackName: String? = null
                        var fallbackSize = 0L
                        for (el in assets) {
                            if (!el.isJsonObject) continue
                            val obj = el.asJsonObject
                            val name = obj.get("name")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                            val dl = obj.get("browser_download_url")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                            val sz = obj.get("size")?.takeIf { !it.isJsonNull }?.asLong ?: 0L
                            if (dl.isBlank() || !name.endsWith(".apk", ignoreCase = true)) continue
                            if (name.contains("release", ignoreCase = true)) {
                                apkUrl = dl
                                apkName = name
                                apkSize = sz
                                break
                            }
                            if (fallbackUrl == null) {
                                fallbackUrl = dl
                                fallbackName = name
                                fallbackSize = sz
                            }
                        }
                        if (apkUrl == null) {
                            apkUrl = fallbackUrl
                            apkName = fallbackName
                            apkSize = fallbackSize
                        }
                    }

                    prefs.edit().putLong(KEY_LAST_CHECK_AT, System.currentTimeMillis()).apply()

                    val info = AppUpdateInfo(
                        version = remoteVersion,
                        tagName = tagName,
                        releaseNotes = cleanNotes,
                        apkUrl = apkUrl,
                        apkName = apkName,
                        apkSizeBytes = apkSize,
                        htmlUrl = htmlUrl
                    )

                    if (compareVersions(remoteVersion, BuildConfig.VERSION_NAME) > 0) {
                        _availableUpdate.value = info
                        if (!force && remoteVersion == ignoredVersion) {
                            UpdateCheckResult.Skipped("ignored")
                        } else {
                            UpdateCheckResult.Available(info)
                        }
                    } else {
                        _availableUpdate.value = null
                        UpdateCheckResult.UpToDate
                    }
                }
            } catch (e: Exception) {
                UpdateCheckResult.Error(e.localizedMessage ?: "网络请求失败")
            }
        }
    }

    fun existingDownloadedApk(info: AppUpdateInfo): File? {
        val target = apkTargetFile(info)
        if (!target.exists() || target.length() <= 0L) return null
        if (info.apkSizeBytes > 0L && target.length() != info.apkSizeBytes) return null
        return target
    }

    suspend fun downloadApk(
        info: AppUpdateInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val url = info.apkUrl
        if (url.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("未找到 APK 下载链接"))
        }
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean stale APKs from previous versions
        val target = apkTargetFile(info)
        dir.listFiles()?.forEach { f ->
            if (f.name != target.name) {
                runCatching { f.delete() }
            }
        }
        if (existingDownloadedApk(info) != null) {
            onProgress(target.length(), target.length())
            return@withContext Result.success(target)
        }
        val partFile = File(dir, "${target.name}.part")
        runCatching { partFile.delete() }
        try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "PornWeb-Android/${BuildConfig.VERSION_NAME}")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("下载失败 (HTTP ${resp.code})"))
                }
                val body = resp.body
                    ?: return@withContext Result.failure(IllegalStateException("下载响应为空"))
                val total = body.contentLength().takeIf { it > 0L } ?: info.apkSizeBytes
                var downloaded = 0L
                var lastEmit = 0L
                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            if (!coroutineContext.isActive) {
                                runCatching { partFile.delete() }
                                return@withContext Result.failure(IllegalStateException("已取消下载"))
                            }
                            val n = input.read(buf)
                            if (n < 0) break
                            output.write(buf, 0, n)
                            downloaded += n
                            val now = System.currentTimeMillis()
                            if (now - lastEmit >= 120L || (total > 0L && downloaded >= total)) {
                                lastEmit = now
                                onProgress(downloaded, total)
                            }
                        }
                        output.flush()
                    }
                }
                if (target.exists()) target.delete()
                if (!partFile.renameTo(target)) {
                    partFile.copyTo(target, overwrite = true)
                    partFile.delete()
                }
                onProgress(downloaded, if (total > 0L) total else downloaded)
                Result.success(target)
            }
        } catch (e: Exception) {
            runCatching { partFile.delete() }
            Result.failure(e)
        }
    }

    /** Launches system APK installer (or prompts for unknown-sources permission first on Android 8+). */
    fun installApk(activityContext: Context, apkFile: File): Boolean {
        if (!apkFile.exists()) {
            Toast.makeText(activityContext, "安装包不存在，请重新下载", Toast.LENGTH_SHORT).show()
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !activityContext.packageManager.canRequestPackageInstalls()
        ) {
            Toast.makeText(activityContext, "请先允许「安装未知应用」，返回后再点立即安装", Toast.LENGTH_LONG).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${activityContext.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { activityContext.startActivity(intent) }
            return false
        }
        val uri = FileProvider.getUriForFile(
            activityContext,
            "${activityContext.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            activityContext.startActivity(intent)
            true
        } catch (e: Exception) {
            Toast.makeText(activityContext, "无法启动安装器：${e.localizedMessage}", Toast.LENGTH_LONG).show()
            false
        }
    }

    fun openInBrowser(activityContext: Context, url: String) {
        runCatching {
            activityContext.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private fun apkTargetFile(info: AppUpdateInfo): File {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val safeVer = info.version.replace(Regex("[^0-9A-Za-z._-]"), "_")
        return File(dir, "PornWeb-$safeVer-release.apk")
    }

    companion object {
        private const val LATEST_RELEASE_API =
            "https://api.github.com/repos/cnsunsz/pornweb-android/releases/latest"
        private const val RELEASES_PAGE_URL =
            "https://github.com/cnsunsz/pornweb-android/releases/latest"
        private const val AUTO_CHECK_INTERVAL_MS = 4L * 60L * 60L * 1000L
        private const val KEY_LAST_CHECK_AT = "last_check_at"
        private const val KEY_IGNORED_VERSION = "ignored_version"

        fun compareVersions(remote: String, local: String): Int {
            val rParts = remote.split(".", "-", "_").mapNotNull { it.toIntOrNull() }
            val lParts = local.split(".", "-", "_").mapNotNull { it.toIntOrNull() }
            val maxLen = maxOf(rParts.size, lParts.size)
            for (i in 0 until maxLen) {
                val r = rParts.getOrElse(i) { 0 }
                val l = lParts.getOrElse(i) { 0 }
                if (r != l) return r.compareTo(l)
            }
            return 0
        }

        private fun cleanReleaseNotes(raw: String): String {
            if (raw.isBlank()) return "优化界面体验与稳定性修复。"
            val trimmed = raw
                .substringBefore("\n---")
                .lines()
                .map { it.trimEnd() }
                .filterNot { it.startsWith("## v") || it.startsWith("## V") }
                .joinToString("\n")
                .replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1")
                .replace(Regex("`([^`]+)`"), "$1")
                .replace(Regex("^###\\s*", RegexOption.MULTILINE), "")
                .trim()
            return trimmed.ifBlank { "优化界面体验与稳定性修复。" }
        }
    }
}
