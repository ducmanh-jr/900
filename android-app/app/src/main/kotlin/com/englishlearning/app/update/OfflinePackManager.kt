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
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

data class OfflinePackStatus(
    val totalVisualWords: Int = 0,
    val availableOfflineCount: Int = 0,
    val missingImagePaths: List<String> = emptyList(),
    val downloadedSizeMb: Float = 0f,
    val isDownloading: Boolean = false,
    val downloadProgressCount: Int = 0,
    val downloadTotalCount: Int = 0
)

@Singleton
class OfflinePackManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val offlineDir: File
        get() = File(context.filesDir, "vocab_images_offline").apply { mkdirs() }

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
        val totalBytes = downloadedFiles.values.sumOf { it.length() }
        OfflinePackStatus(
            totalVisualWords = uniquePaths.size,
            availableOfflineCount = available,
            missingImagePaths = missing,
            downloadedSizeMb = totalBytes / (1024f * 1024f)
        )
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
