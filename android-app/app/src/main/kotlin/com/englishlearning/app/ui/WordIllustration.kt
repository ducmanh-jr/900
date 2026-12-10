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
import com.englishlearning.app.ui.theme.FluentColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

private object VocabImageCache {
    val cache = LruCache<String, ImageBitmap>(80)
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

    LaunchedEffect(imagePath) {
        if (bitmap == null) {
            val loaded = withContext(Dispatchers.IO) {
                val fileName = imagePath.substringAfterLast('/')
                try {
                    context.assets.open("vocab_images/$fileName").use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                } catch (_: Exception) {
                    try {
                        val url = "https://raw.githubusercontent.com/dnizfor/vocabulary-flashcard-dataset/main/$imagePath"
                        URL(url).openStream().use { stream ->
                            BitmapFactory.decodeStream(stream)?.asImageBitmap()
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
            }
            if (loaded != null) {
                VocabImageCache.cache.put(imagePath, loaded)
                bitmap = loaded
            }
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
        } else {
            Icon(
                imageVector = Icons.Outlined.Image,
                contentDescription = contentDescription,
                tint = FluentColors.TextSecondary.copy(alpha = 0.4f)
            )
        }
    }
}
