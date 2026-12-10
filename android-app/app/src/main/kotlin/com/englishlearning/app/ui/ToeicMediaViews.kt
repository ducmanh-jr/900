package com.englishlearning.app.ui

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.englishlearning.app.ui.theme.FluentColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object Part1ImageCache {
    val cache = LruCache<String, ImageBitmap>(30)
}

@Composable
fun FluentCard(
    modifier: Modifier = Modifier,
    borderColor: Color = FluentColors.SubtleBorder,
    containerColor: Color = FluentColors.SurfaceCard,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp
    ) {
        content()
    }
}

@Composable
fun FluentIconBadge(
    icon: ImageVector,
    tint: Color = FluentColors.OneDriveBlue,
    bg: Color = FluentColors.OneDriveBlueTint
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun TagPill(
    text: String,
    textColor: Color = FluentColors.OneDriveBlueDark,
    bgColor: Color = FluentColors.OneDriveBlueTint
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Displays local Part 1 workplace photograph from assets/part1/<imageAsset>.
 */
@Composable
fun Part1AssetImage(
    imageAsset: String,
    modifier: Modifier = Modifier
) {
    if (imageAsset.isBlank()) return
    val context = LocalContext.current
    var bitmap by remember(imageAsset) { mutableStateOf(Part1ImageCache.cache.get(imageAsset)) }

    LaunchedEffect(imageAsset) {
        if (bitmap == null) {
            val loaded = withContext(Dispatchers.IO) {
                try {
                    context.assets.open("part1/$imageAsset").use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                } catch (_: Exception) {
                    null
                }
            }
            if (loaded != null) {
                Part1ImageCache.cache.put(imageAsset, loaded)
                bitmap = loaded
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 180.dp, max = 230.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(FluentColors.SubtleSurface),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = "TOEIC Part 1 photograph",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Image,
                contentDescription = null,
                tint = FluentColors.TextSecondary.copy(alpha = 0.4f)
            )
        }
    }
}

/**
 * Interactive Part 6/7 passage text:
 * - Highlights [evidence] span when [highlightEvidence] is true.
 * - Allows tapping any English word to trigger offline dictionary lookup.
 */
@Suppress("DEPRECATION")
@Composable
fun TappablePassageText(
    passage: String,
    evidence: String,
    highlightEvidence: Boolean,
    onWordTap: (String) -> Unit
) {
    val evidenceRange = remember(passage, evidence, highlightEvidence) {
        if (!highlightEvidence || evidence.isBlank()) null
        else {
            val idx = passage.indexOf(evidence)
            if (idx >= 0) idx until (idx + evidence.length) else null
        }
    }

    val annotated = remember(passage, evidenceRange) {
        buildAnnotatedString {
            append(passage)
            val wordRegex = Regex("[A-Za-z][A-Za-z'-]*")
            wordRegex.findAll(passage).forEach { m ->
                addStringAnnotation(
                    tag = "WORD",
                    annotation = m.value,
                    start = m.range.first,
                    end = m.range.last + 1
                )
            }
            if (evidenceRange != null) {
                addStyle(
                    style = SpanStyle(
                        background = Color(0xFFFFF1A8),
                        color = Color(0xFF1F2328),
                        fontWeight = FontWeight.SemiBold
                    ),
                    start = evidenceRange.first,
                    end = evidenceRange.last + 1
                )
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = FluentColors.SubtleSurface,
        border = BorderStroke(1.dp, FluentColors.SubtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Chạm vào bất kỳ từ nào để tra nghĩa offline",
                style = MaterialTheme.typography.labelSmall,
                color = FluentColors.TextSecondary
            )
            ClickableText(
                text = annotated,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = FluentColors.TextPrimary,
                    lineHeight = 22.sp
                ),
                onClick = { offset ->
                    annotated.getStringAnnotations(tag = "WORD", start = offset, end = offset)
                        .firstOrNull()?.let { onWordTap(it.item) }
                }
            )
        }
    }
}

@Composable
fun TreeConnectorRow(
    lineColor: Color,
    isLast: Boolean,
    isGroupHeader: Boolean,
    content: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(
            modifier = Modifier
                .width(20.dp)
                .fillMaxHeight()
        ) {
            val midX = size.width * 0.35f
            val midY = if (isGroupHeader) size.height * 0.55f else size.height * 0.45f
            val stroke = 2.dp.toPx()

            drawLine(
                color = lineColor,
                start = Offset(midX, 0f),
                end = Offset(midX, if (isLast && !isGroupHeader) midY else size.height),
                strokeWidth = stroke
            )
            drawLine(
                color = lineColor,
                start = Offset(midX, midY),
                end = Offset(size.width, midY),
                strokeWidth = stroke
            )
        }
        Spacer(Modifier.width(4.dp))
        Box(modifier = Modifier.weight(1f)) {
            content()
        }
    }
}
