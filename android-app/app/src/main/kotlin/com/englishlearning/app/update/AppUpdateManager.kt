package com.englishlearning.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.englishlearning.app.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val releaseNotes: String,
    val publishedAt: String,
    val apkSha256: String = ""
)

sealed interface UpdateCheckResult {
    data class Available(val info: AppUpdateInfo) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

@Singleton
class AppUpdateManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val currentVersionCode: Int get() = BuildConfig.VERSION_CODE
    val currentVersionName: String get() = BuildConfig.VERSION_NAME

    suspend fun checkForUpdate(): UpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val sep = if (BuildConfig.UPDATE_MANIFEST_URL.contains("?")) "&" else "?"
            val manifestUrl = "${BuildConfig.UPDATE_MANIFEST_URL}${sep}t=${System.currentTimeMillis()}"
            val conn = (URL(manifestUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "TOEIC990-Android/${BuildConfig.VERSION_NAME}")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    return@withContext UpdateCheckResult.Error("HTTP $code khi kiểm tra phiên bản")
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body.trim().trimStart('\uFEFF'))
                val remoteCode = json.optInt("versionCode", 0)
                val remoteName = json.optString("versionName", "")
                val apkUrl = json.optString("apkUrl", "")
                val notes = json.optString("releaseNotes", "")
                val publishedAt = json.optString("publishedAt", "")
                val apkSha256 = json.optString("apkSha256", "")

                if (remoteCode > BuildConfig.VERSION_CODE && apkUrl.isNotBlank()) {
                    UpdateCheckResult.Available(
                        AppUpdateInfo(
                            versionCode = remoteCode,
                            versionName = remoteName,
                            apkUrl = apkUrl,
                            releaseNotes = notes,
                            publishedAt = publishedAt,
                            apkSha256 = apkSha256
                        )
                    )
                } else {
                    UpdateCheckResult.UpToDate
                }
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.localizedMessage ?: "Không thể kết nối máy chủ cập nhật")
        }
    }

    suspend fun findCachedValidApk(expectedSha256: String): File? = withContext(Dispatchers.IO) {
        val outFile = File(File(context.cacheDir, "updates"), "toeic990-update.apk")
        if (!outFile.exists() || outFile.length() <= 0L) return@withContext null
        if (expectedSha256.isBlank()) return@withContext outFile
        return@withContext try {
            val digest = MessageDigest.getInstance("SHA-256")
            val buf = ByteArray(16 * 1024)
            outFile.inputStream().use { input ->
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    digest.update(buf, 0, read)
                }
            }
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            if (actual.equals(expectedSha256.trim(), ignoreCase = true)) outFile else null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun downloadApk(
        apkUrl: String,
        expectedSha256: String = "",
        onProgress: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(updatesDir, "toeic990-update.apk")
            if (outFile.exists()) outFile.delete()

            val sep = if (apkUrl.contains("?")) "&" else "?"
            val conn = (URL("$apkUrl${sep}t=${System.currentTimeMillis()}").openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 60_000
                instanceFollowRedirects = true
                setRequestProperty("Cache-Control", "no-cache")
            }
            try {
                if (conn.responseCode !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("Tải APK thất bại (HTTP ${conn.responseCode})"))
                }

                val totalBytes = conn.contentLengthLong
                var downloadedBytes = 0L
                val buffer = ByteArray(16 * 1024)
                val digest = MessageDigest.getInstance("SHA-256")

                conn.inputStream.use { input ->
                    FileOutputStream(outFile).use { output ->
                        while (coroutineContext.isActive) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            downloadedBytes += read
                            val pct = if (totalBytes > 0) {
                                ((downloadedBytes * 100) / totalBytes).toInt().coerceIn(0, 99)
                            } else {
                                ((downloadedBytes / (350 * 1024L)).toInt()).coerceIn(5, 95)
                            }
                            onProgress(pct)
                        }
                        output.flush()
                    }
                }
                if (expectedSha256.isNotBlank()) {
                    val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
                    if (!actualHash.equals(expectedSha256.trim(), ignoreCase = true)) {
                        outFile.delete()
                        return@withContext Result.failure(IllegalStateException("File APK tải về không khớp chữ ký SHA-256"))
                    }
                }
                onProgress(100)
                Result.success(outFile)
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun canInstallPackages(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    fun createUnknownSourcesIntent(): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun createInstallApkIntent(apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
