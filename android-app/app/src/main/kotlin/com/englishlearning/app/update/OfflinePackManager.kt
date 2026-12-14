package com.englishlearning.app.update

import android.content.Context
import com.englishlearning.core.model.WordItem
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.ZipInputStream
import javax.inject.Inject
import javax.inject.Singleton

data class OfflinePackStatus(
    val totalVisualWords: Int = 0,
    val availableOfflineCount: Int = 0,
    val missingImagePaths: List<String> = emptyList(),
    val downloadedSizeMb: Float = 0f,
    val isDownloading: Boolean = false,
    val downloadProgressCount: Int = 0,
    val downloadTotalCount: Int = 0,
    val pro3dModelCount: Int = 0,
    val pro3dExpectedCount: Int = 14,
    val pro3dSizeMb: Float = 0f,
    val proResourcesVersion: Int = 0,
    val isUpdatingProResources: Boolean = false,
    val proUpdateMessage: String = ""
)

@Singleton
class OfflinePackManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences("toeic990_pro_resources", Context.MODE_PRIVATE)

    private val offlineDir: File
        get() = File(context.filesDir, "vocab_images_offline").apply { mkdirs() }

    private val proDir: File
        get() = File(context.filesDir, "pro_resources").apply { mkdirs() }

    private fun toLocalFileName(imagePath: String): String = when {
        imagePath.startsWith("atlas:") -> "wa_${imagePath.removePrefix("atlas:")}"
        imagePath.startsWith("arasaac:") -> "ar_${imagePath.removePrefix("arasaac:")}.png"
        imagePath.startsWith("openmoji:") -> "om_${imagePath.removePrefix("openmoji:")}.png"
        else -> imagePath.substringAfterLast('/')
    }

    private fun toRemoteUrl(imagePath: String): String = when {
        imagePath.startsWith("atlas:") ->
            "https://raw.githubusercontent.com/designfuchen/word-atlas/main/public/atlas/img/${imagePath.removePrefix("atlas:")}"
        imagePath.startsWith("arasaac:") -> {
            val pid = imagePath.removePrefix("arasaac:")
            "https://static.arasaac.org/pictograms/$pid/${pid}_300.png"
        }
        imagePath.startsWith("openmoji:") -> {
            val hex = imagePath.removePrefix("openmoji:")
            "https://cdn.jsdelivr.net/npm/openmoji@15.1.0/color/72x72/$hex.png"
        }
        else ->
            "https://raw.githubusercontent.com/dnizfor/vocabulary-flashcard-dataset/main/$imagePath"
    }

    suspend fun inspectStatus(words: List<WordItem>): OfflinePackStatus = withContext(Dispatchers.IO) {
        val assetNames = try {
            context.assets.list("vocab_images")?.toSet() ?: emptySet()
        } catch (_: Exception) {
            emptySet()
        }
        val dir = offlineDir
        val downloadedFiles = dir.listFiles()?.associateBy { it.name } ?: emptyMap()

        val uniquePaths = words
            .map { it.imagePath.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { toLocalFileName(it) }

        val missing = mutableListOf<String>()
        var available = 0
        for (path in uniquePaths) {
            val fname = toLocalFileName(path)
            val inAssets = fname in assetNames
            val inOfflineDir = downloadedFiles[fname]?.let { it.length() > 0L } == true
            if (inAssets || inOfflineDir) {
                available++
            } else {
                missing += path
            }
        }
        val totalImgBytes = downloadedFiles.values.sumOf { it.length() }

        val modelsDir = File(proDir, "models")
        val proModelFiles = modelsDir.listFiles()?.filter { it.extension.equals("glb", true) && it.length() > 0L } ?: emptyList()
        val totalProBytes = proDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

        OfflinePackStatus(
            totalVisualWords = uniquePaths.size,
            availableOfflineCount = available,
            missingImagePaths = missing,
            downloadedSizeMb = totalImgBytes / (1024f * 1024f),
            pro3dModelCount = proModelFiles.size,
            pro3dExpectedCount = prefs.getInt("expected_models", 14).coerceAtLeast(14),
            pro3dSizeMb = totalProBytes / (1024f * 1024f),
            proResourcesVersion = prefs.getInt("pro_version", 0)
        )
    }

    suspend fun downloadProResourcePacks(
        onStatus: (String) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            onStatus("Đang kiểm tra gói tài nguyên 3D & Studio mới nhất...")
            val manifestUrl = "https://raw.githubusercontent.com/ducmanh-jr/900/main/releases/packs/resource_manifest.json?t=${System.currentTimeMillis()}"
            val conn = (URL(manifestUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "TOEIC990-Android")
            }
            val manifestText = try {
                if (conn.responseCode !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("HTTP ${conn.responseCode} khi tải manifest tài nguyên"))
                }
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }

            val root = JSONObject(manifestText.trim().trimStart('\uFEFF'))
            val remoteVer = root.optInt("version", 1)
            val packs = root.optJSONArray("packs") ?: return@withContext Result.success(0)

            var totalExtracted = 0
            var expectedModels = 14
            val proCanonical = proDir.canonicalPath
            val offlineCanonical = offlineDir.canonicalPath

            for (i in 0 until packs.length()) {
                val pack = packs.getJSONObject(i)
                val packId = pack.optString("id", "pack_$i")
                val title = pack.optString("titleVi", "Gói Tài nguyên Pro")
                val targetDirName = pack.optString("targetDir", "pro_resources")
                val destRoot = if (targetDirName == "vocab_images_offline") offlineDir else proDir
                val destCanonical = if (targetDirName == "vocab_images_offline") offlineCanonical else proCanonical
                val url = pack.optString("url", "")
                val expectedSha = pack.optString("sha256", "")
                val modelList = pack.optJSONArray("modelFiles")
                if (modelList != null) expectedModels = modelList.length().coerceAtLeast(14)
                if (url.isBlank()) continue

                if (expectedSha.isNotBlank() && prefs.getString("pack_sha_$packId", "") == expectedSha) {
                    onStatus("Đã có sẵn (${i + 1}/${packs.length()}): $title")
                    continue
                }

                onStatus("Đang tải (${i + 1}/${packs.length()}): $title...")
                val tmpZip = File(context.cacheDir, "pro_pack_$i.zip")
                val zConn = (URL("$url?t=${System.currentTimeMillis()}").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 90_000
                    setRequestProperty("User-Agent", "TOEIC990-Android")
                }
                try {
                    if (zConn.responseCode !in 200..299) {
                        return@withContext Result.failure(IllegalStateException("Tải gói $title thất bại (HTTP ${zConn.responseCode})"))
                    }
                    val digest = MessageDigest.getInstance("SHA-256")
                    val buf = ByteArray(16 * 1024)
                    zConn.inputStream.use { input ->
                        FileOutputStream(tmpZip).use { out ->
                            while (coroutineContext.isActive) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                out.write(buf, 0, read)
                                digest.update(buf, 0, read)
                            }
                        }
                    }
                    if (expectedSha.isNotBlank()) {
                        val actual = digest.digest().joinToString("") { "%02x".format(it) }
                        if (!actual.equals(expectedSha.trim(), ignoreCase = true)) {
                            tmpZip.delete()
                            return@withContext Result.failure(IllegalStateException("Gói $title không khớp SHA-256"))
                        }
                    }
                } finally {
                    zConn.disconnect()
                }

                onStatus("Đang giải nén (${i + 1}/${packs.length()}): $title...")
                ZipInputStream(tmpZip.inputStream().buffered()).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            val outFile = File(destRoot, entry.name)
                            if (outFile.canonicalPath.startsWith(destCanonical + File.separator)) {
                                outFile.parentFile?.mkdirs()
                                FileOutputStream(outFile).use { fos ->
                                    zis.copyTo(fos)
                                }
                                totalExtracted++
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
                tmpZip.delete()
                if (expectedSha.isNotBlank()) {
                    prefs.edit().putString("pack_sha_$packId", expectedSha).apply()
                }
            }

            prefs.edit()
                .putInt("pro_version", remoteVer)
                .putInt("expected_models", expectedModels)
                .apply()

            Result.success(totalExtracted)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadMissingImages(
        missingPaths: List<String>,
        onProgress: (done: Int, total: Int) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        if (missingPaths.isEmpty()) return@withContext 0
        val dir = offlineDir
        val total = missingPaths.size
        val doneCounter = AtomicInteger(0)
        val successCounter = AtomicInteger(0)
        val semaphore = Semaphore(8)

        coroutineScope {
            missingPaths.map { imgPath ->
                async {
                    if (!isActive) return@async
                    semaphore.withPermit {
                        if (!isActive) return@withPermit
                        val fname = toLocalFileName(imgPath)
                        val target = File(dir, fname)
                        if (target.exists() && target.length() > 0L) {
                            successCounter.incrementAndGet()
                        } else {
                            val url = toRemoteUrl(imgPath)
                            try {
                                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                                    connectTimeout = 8_000
                                    readTimeout = 12_000
                                    setRequestProperty("User-Agent", "TOEIC990-Android")
                                }
                                try {
                                    if (conn.responseCode in 200..299) {
                                        val bytes = conn.inputStream.use { it.readBytes() }
                                        if (bytes.size > 200) {
                                            target.writeBytes(bytes)
                                            successCounter.incrementAndGet()
                                        }
                                    }
                                } finally {
                                    conn.disconnect()
                                }
                            } catch (_: Exception) {
                            }
                        }
                        val done = doneCounter.incrementAndGet()
                        if (done % 10 == 0 || done == total) {
                            onProgress(done, total)
                        }
                    }
                }
            }.awaitAll()
        }
        successCounter.get()
    }

    fun clearDownloadedImages(): Int {
        val files = offlineDir.listFiles() ?: return 0
        var deleted = 0
        for (f in files) {
            if (f.delete()) deleted++
        }
        return deleted
    }
}
