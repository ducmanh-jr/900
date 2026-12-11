package com.englishlearning.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.englishlearning.app.ui.FluentCard
import com.englishlearning.app.ui.TagPill
import com.englishlearning.app.ui.ToeicUiState
import com.englishlearning.app.ui.ToeicViewModel
import com.englishlearning.app.ui.theme.FluentColors
import com.englishlearning.core.model.GrammarGuide
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GrammarScreen(
    uiState: ToeicUiState,
    viewModel: ToeicViewModel
) {
    val guides = uiState.grammarGuides
    if (guides.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Đang tải chuyên đề Ngữ pháp...", color = FluentColors.TextSecondary)
        }
        return
    }

    val pagerState = rememberPagerState(pageCount = { guides.size })
    val scope = rememberCoroutineScope()
    val animatedProgress by animateFloatAsState(
        targetValue = (pagerState.currentPage + 1).toFloat() / guides.size.coerceAtLeast(1),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "grammarProgress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Swipe hint + Animated Progress
        FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.School, contentDescription = null, tint = FluentColors.OneDriveBlueDark, modifier = Modifier.size(18.dp))
                        Text(
                            "Chuyên đề ${pagerState.currentPage + 1} / ${guides.size}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = FluentColors.OneDriveBlueDark
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.Swipe, contentDescription = null, tint = FluentColors.OneDriveBlue, modifier = Modifier.size(15.dp))
                        Text("Lướt trái / phải để chuyển bài", style = MaterialTheme.typography.labelSmall, color = FluentColors.OneDriveBlueDark)
                    }
                }
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = FluentColors.OneDriveBlue,
                    trackColor = Color.White
                )
            }
        }

        // Quick topic jump chips
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            guides.forEachIndexed { idx, g ->
                FilterChip(
                    selected = pagerState.currentPage == idx,
                    onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                    label = {
                        Text(
                            "${idx + 1}. ${g.title.substringBefore("(").trim()}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        // Swipeable HorizontalPager
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 4.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.weight(1f)
        ) { pageIdx ->
            val guide = guides[pageIdx]
            val pageOffset = ((pagerState.currentPage - pageIdx) + pagerState.currentPageOffsetFraction).absoluteValue
            val scale = 1f - (pageOffset * 0.05f).coerceIn(0f, 0.08f)
            val alpha = 1f - (pageOffset * 0.25f).coerceIn(0f, 0.35f)

            GrammarSwipeCard(
                guide = guide,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        this.alpha = alpha
                    },
                onSpeak = { viewModel.speak(it) },
                onWordTap = { viewModel.lookupTappedWord(it) },
                onPracticeNow = { viewModel.practiceGrammarGuide(guide) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GrammarSwipeCard(
    guide: GrammarGuide,
    modifier: Modifier = Modifier,
    onSpeak: (String) -> Unit,
    onWordTap: (String) -> Unit,
    onPracticeNow: () -> Unit
) {
    var showPitfall by remember(guide.id) { mutableStateOf(true) }

    FluentCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TagPill("Mức ${guide.level}", textColor = FluentColors.OneDriveBlueDark, bgColor = FluentColors.OneDriveBlueTint)
                TagPill(guide.parts, textColor = FluentColors.SuccessGreen, bgColor = FluentColors.SuccessTint)
            }

            Text(
                text = guide.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = FluentColors.TextPrimary
            )

            Text(
                text = guide.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = FluentColors.TextSecondary
            )

            // Visual Grammar Diagram tailored to each topic
            GrammarVisualDiagram(guide = guide)

            // Formula Card
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = FluentColors.OneDriveBlueTint,
                border = BorderStroke(1.dp, FluentColors.OneDriveBlue.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = FluentColors.OneDriveBlueDark, modifier = Modifier.size(16.dp))
                        Text("Công thức cốt lõi", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                    }
                    Text(
                        text = guide.formula,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = FluentColors.TextPrimary
                    )
                }
            }

            // Bilingual Example with Audio + Tap-to-lookup
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = FluentColors.SubtleSurface,
                border = BorderStroke(1.dp, FluentColors.SubtleBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ví dụ minh họa (chạm từ để tra nghĩa)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = FluentColors.TextSecondary)
                        IconButton(onClick = { onSpeak(guide.exampleEn) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "Nghe ví dụ", tint = FluentColors.OneDriveBlue, modifier = Modifier.size(18.dp))
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        guide.exampleEn.split(Regex("\\s+")).filter { it.isNotBlank() }.forEach { tok ->
                            Surface(
                                onClick = {
                                    val clean = tok.replace(Regex("^[^a-zA-Z']+|[^a-zA-Z']+$"), "")
                                    if (clean.isNotBlank()) onWordTap(clean)
                                },
                                shape = RoundedCornerShape(6.dp),
                                color = Color.White
                            ) {
                                Text(
                                    text = tok,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                    Text(
                        text = guide.exampleVi,
                        style = MaterialTheme.typography.bodySmall,
                        color = FluentColors.OneDriveBlueDark
                    )
                }
            }

            // Pitfall warning
            AnimatedVisibility(
                visible = showPitfall && guide.pitfall.isNotBlank(),
                enter = fadeIn() + scaleIn(initialScale = 0.96f),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FluentColors.WarningTint,
                    border = BorderStroke(1.dp, FluentColors.WarningAmber.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = FluentColors.WarningAmber, modifier = Modifier.size(18.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Bẫy thường gặp trong TOEIC", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = FluentColors.WarningAmber)
                            Text(guide.pitfall, style = MaterialTheme.typography.bodySmall, color = FluentColors.TextPrimary)
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onPracticeNow,
                colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Luyện ngay câu hỏi Part 5–6 chủ đề này")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GrammarVisualDiagram(guide: GrammarGuide) {
    val key = "${guide.id} ${guide.title}".lowercase()
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, FluentColors.SubtleBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Sơ đồ trực quan",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = FluentColors.OneDriveBlueDark
            )

            when {
                key.contains("tense") || key.contains("thì") -> {
                    // Timeline visual
                    Box(modifier = Modifier.fillMaxWidth().height(54.dp)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val y = size.height * 0.45f
                            drawLine(Color(0xFF94A3B8), Offset(16f, y), Offset(size.width - 16f, y), strokeWidth = 5f)
                            drawCircle(Color(0xFFD83B01), radius = 12f, center = Offset(size.width * 0.18f, y))
                            drawCircle(Color(0xFF0078D4), radius = 14f, center = Offset(size.width * 0.50f, y))
                            drawCircle(Color(0xFF107C10), radius = 12f, center = Offset(size.width * 0.82f, y))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Quá khứ (V2/ed)", style = MaterialTheme.typography.labelSmall, color = Color(0xFFD83B01), fontWeight = FontWeight.SemiBold)
                            Text("Hiện tại (V/s/es)", style = MaterialTheme.typography.labelSmall, color = Color(0xFF0078D4), fontWeight = FontWeight.Bold)
                            Text("Tương lai (will V)", style = MaterialTheme.typography.labelSmall, color = Color(0xFF107C10), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                key.contains("passive") || key.contains("bị động") -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DiagramBlock("Chủ ngữ (S)", Color(0xFFE5F1FB), FluentColors.OneDriveBlueDark)
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = FluentColors.OneDriveBlue, modifier = Modifier.size(18.dp))
                        DiagramBlock("be + V3/ed", Color(0xFFF1F8F1), FluentColors.SuccessGreen)
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = FluentColors.OneDriveBlue, modifier = Modifier.size(18.dp))
                        DiagramBlock("(by O)", Color(0xFFFFF8E6), FluentColors.WarningAmber)
                    }
                }
                key.contains("word") || key.contains("từ loại") || key.contains("pos") -> {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DiagramBlock("Danh từ: -tion, -ment, -ness", Color(0xFFE5F1FB), FluentColors.OneDriveBlueDark)
                        DiagramBlock("Tính từ: -able, -ive, -ful", Color(0xFFF1F8F1), FluentColors.SuccessGreen)
                        DiagramBlock("Trạng từ: -ly", Color(0xFFFFF8E6), FluentColors.WarningAmber)
                        DiagramBlock("Động từ: -ize, -ate, -ify", Color(0xFFF3E8FF), Color(0xFF6D28D9))
                    }
                }
                key.contains("preposition") || key.contains("giới từ") -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        DiagramBlock("AT · Giờ cụ thể / Địa điểm nhỏ (at 9 AM, at the gate)", Color(0xFFFCE8E6), FluentColors.ErrorRed)
                        DiagramBlock("ON · Ngày / Thứ / Bề mặt (on Monday, on May 5)", Color(0xFFFFF8E6), FluentColors.WarningAmber)
                        DiagramBlock("IN · Tháng / Năm / Không gian lớn (in 2026, in the office)", Color(0xFFE5F1FB), FluentColors.OneDriveBlueDark)
                    }
                }
                key.contains("conditional") || key.contains("điều kiện") -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DiagramBlock("IF + Điều kiện", Color(0xFFE5F1FB), FluentColors.OneDriveBlueDark)
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = FluentColors.OneDriveBlue, modifier = Modifier.size(18.dp))
                        DiagramBlock("Kết quả (will/would)", Color(0xFFF1F8F1), FluentColors.SuccessGreen)
                    }
                }
                else -> {
                    // Generic structural breakdown from formula
                    val parts = guide.formula.split("+", "→", "->").map { it.trim() }.filter { it.isNotBlank() }.take(4)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        parts.forEachIndexed { i, p ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                DiagramBlock(p, if (i % 2 == 0) Color(0xFFE5F1FB) else Color(0xFFF1F8F1), if (i % 2 == 0) FluentColors.OneDriveBlueDark else FluentColors.SuccessGreen)
                                if (i < parts.lastIndex) {
                                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp), tint = FluentColors.TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagramBlock(text: String, bg: Color, textColor: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(1.dp, textColor.copy(alpha = 0.25f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}
