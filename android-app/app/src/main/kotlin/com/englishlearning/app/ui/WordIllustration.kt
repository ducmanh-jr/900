package com.englishlearning.app.ui

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.englishlearning.app.ui.effects.ShimmerBox
import com.englishlearning.app.ui.theme.FluentColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private object VocabImageCache {
    val cache = LruCache<String, ImageBitmap>(120)
}

@Composable
fun WordIllustration(
    imagePath: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadiusDp: Int = 14
) {
    if (imagePath.isBlank()) return
    val context = LocalContext.current
    var bitmap by remember(imagePath) { mutableStateOf(VocabImageCache.cache.get(imagePath)) }
    var isLoading by remember(imagePath) { mutableStateOf(bitmap == null) }

    LaunchedEffect(imagePath) {
        if (bitmap == null) {
            isLoading = true
            val loaded = withContext(Dispatchers.IO) {
                val isAtlas = imagePath.startsWith("atlas:")
                val isArasaac = imagePath.startsWith("arasaac:")
                val isOpenMoji = imagePath.startsWith("openmoji:")
                val fileName = when {
                    isAtlas -> "wa_${imagePath.removePrefix("atlas:")}"
                    isArasaac -> "ar_${imagePath.removePrefix("arasaac:")}.png"
                    isOpenMoji -> "om_${imagePath.removePrefix("openmoji:")}.png"
                    else -> imagePath.substringAfterLast('/')
                }
                // 1. Check bundled APK assets
                try {
                    context.assets.open("vocab_images/$fileName").use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                } catch (_: Exception) {
                    null
                } ?: run {
                    // 2. Check permanent offline pack directory (filesDir) & cacheDir
                    val offlineDir = File(context.filesDir, "vocab_images_offline").apply { mkdirs() }
                    val offlineFile = File(offlineDir, fileName)
                    val cacheDir = File(context.cacheDir, "vocab_images_cache").apply { mkdirs() }
                    val cachedFile = File(cacheDir, fileName)
                    if (offlineFile.exists() && offlineFile.length() > 0L) {
                        BitmapFactory.decodeFile(offlineFile.absolutePath)?.asImageBitmap()
                    } else if (cachedFile.exists() && cachedFile.length() > 0L) {
                        BitmapFactory.decodeFile(cachedFile.absolutePath)?.asImageBitmap()
                    } else {
                        // 3. Download once with strict timeouts & save to permanent offlineDir
                        try {
                            val url = when {
                                isAtlas ->
                                    "https://raw.githubusercontent.com/designfuchen/word-atlas/main/public/atlas/img/${imagePath.removePrefix("atlas:")}"
                                isArasaac -> {
                                    val pid = imagePath.removePrefix("arasaac:")
                                    "https://static.arasaac.org/pictograms/$pid/${pid}_300.png"
                                }
                                isOpenMoji -> {
                                    val hex = imagePath.removePrefix("openmoji:")
                                    "https://cdn.jsdelivr.net/npm/openmoji@15.1.0/color/72x72/$hex.png"
                                }
                                else ->
                                    "https://raw.githubusercontent.com/dnizfor/vocabulary-flashcard-dataset/main/$imagePath"
                            }
                            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                                connectTimeout = 8_000
                                readTimeout = 10_000
                            }
                            try {
                                if (conn.responseCode in 200..299) {
                                    val bytes = conn.inputStream.use { it.readBytes() }
                                    if (bytes.isNotEmpty()) {
                                        offlineFile.writeBytes(bytes)
                                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                                    } else null
                                } else null
                            } finally {
                                conn.disconnect()
                            }
                        } catch (_: Exception) {
                            null
                        }
                    }
                }
            }
            if (loaded != null) {
                VocabImageCache.cache.put(imagePath, loaded)
                bitmap = loaded
            }
            isLoading = false
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadiusDp.dp))
            .background(FluentColors.SubtleSurface),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (isLoading) {
            ShimmerBox(modifier = Modifier.fillMaxSize(), cornerRadius = cornerRadiusDp.dp)
        } else {
            Icon(
                imageVector = Icons.Outlined.Image,
                contentDescription = contentDescription,
                tint = FluentColors.TextSecondary.copy(alpha = 0.4f)
            )
        }
    }
}
