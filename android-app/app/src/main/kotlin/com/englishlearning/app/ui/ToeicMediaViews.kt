package com.englishlearning.app.ui

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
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
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 2.dp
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
    if (imageAsset.startsWith("images/") || imageAsset.startsWith("atlas:")) {
        WordIllustration(
            imagePath = imageAsset,
            contentDescription = "Visual Context",
            modifier = modifier
                .fillMaxWidth()
                .height(210.dp)
        )
        return
    }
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

    var zoomOpen by remember(imageAsset) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 180.dp, max = 230.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(FluentColors.SubtleSurface)
            .clickable(enabled = bitmap != null) { zoomOpen = true },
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
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ZoomIn,
                        contentDescription = "Phóng to",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Text("Phóng to", style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        } else {
            Icon(
                imageVector = Icons.Outlined.Image,
                contentDescription = null,
                tint = FluentColors.TextSecondary.copy(alpha = 0.4f)
            )
        }
    }

    val bmpFull = bitmap
    if (zoomOpen && bmpFull != null) {
        Dialog(onDismissRequest = { zoomOpen = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = FluentColors.CanvasBackground,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ảnh Part 1 (Chế độ soi chi tiết)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        IconButton(onClick = { zoomOpen = false }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Đóng")
                        }
                    }
                    Image(
                        bitmap = bmpFull,
                        contentDescription = "Zoomed Part 1 photo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 260.dp, max = 460.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            }
        }
    }
}

/**
 * Interactive Part 6/7 passage text:
 * - Automatically splits Double/Triple Passages into selectable Document tabs.
 * - Highlights [evidence] span when [highlightEvidence] is true (and auto-jumps to its tab).
 * - Allows tapping any English word to trigger offline dictionary lookup without deprecated APIs.
 */
@Composable
fun TappablePassageText(
    passage: String,
    evidence: String,
    highlightEvidence: Boolean,
    onWordTap: (String) -> Unit
) {
    val documents = remember(passage) { splitMultiDocuments(passage) }
    var selectedDocTab by remember(passage) { mutableIntStateOf(0) }

    LaunchedEffect(passage, evidence, highlightEvidence) {
        if (highlightEvidence && evidence.isNotBlank() && documents.size > 1) {
            val matchTab = documents.indexOfFirst { (_, body) ->
                body.contains(evidence, ignoreCase = true)
            }
            if (matchTab >= 0) {
                selectedDocTab = matchTab
            }
        }
    }

    val activeText = remember(documents, selectedDocTab, passage) {
        if (documents.size <= 1) passage
        else if (selectedDocTab >= documents.size) passage
        else documents[selectedDocTab].second
    }

    val evidenceRange = remember(activeText, evidence, highlightEvidence) {
        if (!highlightEvidence || evidence.isBlank()) null
        else {
            val idx = activeText.indexOf(evidence, ignoreCase = true)
            if (idx >= 0) idx until (idx + evidence.length) else null
        }
    }

    val annotated = remember(activeText, evidenceRange) {
        buildAnnotatedString {
            append(activeText)
            val wordRegex = Regex("[A-Za-z][A-Za-z'-]*")
            wordRegex.findAll(activeText).forEach { m ->
                addStringAnnotation(
                    tag = "WORD",
                    annotation = m.value,
                    start = m.range.first,
                    end = m.range.last + 1
                )
            }
            val blankRegex = Regex("_{3,}(?:\\s*\\[\\d+])?|\\[\\d+]")
            blankRegex.findAll(activeText).forEach { m ->
                addStyle(
                    style = SpanStyle(
                        background = FluentColors.OneDriveBlueIndicator,
                        color = FluentColors.OneDriveBlueDark,
                        fontWeight = FontWeight.Bold
                    ),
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

    var textLayoutResult by remember(annotated) { mutableStateOf<TextLayoutResult?>(null) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = FluentColors.SubtleSurface,
        border = BorderStroke(1.dp, FluentColors.SubtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (documents.size > 1) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    documents.forEachIndexed { idx, (label, _) ->
                        FilterChip(
                            selected = selectedDocTab == idx,
                            onClick = { selectedDocTab = idx },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    FilterChip(
                        selected = selectedDocTab == documents.size,
                        onClick = { selectedDocTab = documents.size },
                        label = { Text("Xem chung", style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            Text(
                text = "Chạm vào bất kỳ từ nào để tra nghĩa offline",
                style = MaterialTheme.typography.labelSmall,
                color = FluentColors.TextSecondary
            )
            Text(
                text = annotated,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = FluentColors.TextPrimary,
                    lineHeight = 22.sp
                ),
                onTextLayout = { textLayoutResult = it },
                modifier = Modifier.pointerInput(annotated) {
                    detectTapGestures { tapOffset ->
                        val layout = textLayoutResult ?: return@detectTapGestures
                        val charOffset = layout.getOffsetForPosition(tapOffset)
                        annotated.getStringAnnotations(tag = "WORD", start = charOffset, end = charOffset)
                            .firstOrNull()
                            ?.let { onWordTap(it.item) }
                    }
                }
            )
        }
    }
}

private val DOC_HEADER_REGEX = Regex(
    "(?m)^(DOCUMENT\\s+\\d+[^\\n]*|(?:E-?MAIL|ANNOUNCEMENT|NOTICE|MEMO|SCHEDULE|ONLINE\\s+CHAT|TEXT\\s+MESSAGE|ARTICLE|ADVERTISEMENT|WEB\\s+PAGE|INVOICE|RECEIPT|FORM|LETTER|REVIEW)(?:\\s*[—–-].*)?)$"
)

private fun splitMultiDocuments(passage: String): List<Pair<String, String>> {
    val matches = DOC_HEADER_REGEX.findAll(passage).toList()
    if (matches.size < 2) return listOf("Văn bản" to passage)

    val docs = mutableListOf<Pair<String, String>>()
    matches.forEachIndexed { idx, m ->
        val start = m.range.first
        val end = if (idx + 1 < matches.size) matches[idx + 1].range.first else passage.length
        val chunk = passage.substring(start, end).trim()
        if (chunk.isNotBlank()) {
            val rawHeader = m.value.trim().take(24)
            val shortLabel = if (rawHeader.startsWith("DOCUMENT", ignoreCase = true)) {
                "Tài liệu ${idx + 1}"
            } else {
                "${idx + 1}. $rawHeader"
            }
            docs += shortLabel to chunk
        }
    }
    return if (docs.size >= 2) docs else listOf("Văn bản" to passage)
}

@Composable
fun GraphicTableCard(rawTableText: String) {
    val lines = remember(rawTableText) {
        rawTableText.lines().map { it.trim() }.filter { it.isNotBlank() }
    }
    val headerLine = lines.firstOrNull().orEmpty()
    val tableTitle = headerLine
        .removePrefix("[TABLE:")
        .removeSuffix("]")
        .trim()
        .ifBlank { "Biểu đồ / Lịch trình đính kèm" }
    val dataRows = remember(lines) {
        lines.drop(if (headerLine.startsWith("[TABLE:")) 1 else 0)
            .map { row -> row.split("|").map { it.trim() }.filter { it.isNotEmpty() } }
            .filter { it.isNotEmpty() }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = FluentColors.SurfaceCard,
        border = BorderStroke(1.dp, FluentColors.OneDriveBlue.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Surface(
                color = FluentColors.OneDriveBlueTint,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = tableTitle,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = FluentColors.OneDriveBlueDark
                )
            }
            dataRows.forEachIndexed { rIdx, cols ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (rIdx % 2 == 0) FluentColors.CanvasBackground else FluentColors.SubtleSurface)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    cols.forEachIndexed { cIdx, cell ->
                        Text(
                            text = cell,
                            modifier = Modifier.weight(if (cIdx == 0) 1.2f else 1f),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (cIdx == 0) FontWeight.SemiBold else FontWeight.Normal,
                            color = FluentColors.TextPrimary
                        )
                    }
                }
                if (rIdx < dataRows.lastIndex) {
                    HorizontalDivider(color = FluentColors.Divider)
                }
            }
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
