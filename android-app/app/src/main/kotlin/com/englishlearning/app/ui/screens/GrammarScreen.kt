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
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.englishlearning.app.ui.FluentCard
import com.englishlearning.app.ui.TagPill
import com.englishlearning.app.ui.effects.CoinAmountRow
import com.englishlearning.app.ui.effects.PulseHaloNode
import com.englishlearning.app.ui.effects.Tactile3DButton
import com.englishlearning.app.ui.ToeicUiState
import com.englishlearning.app.ui.ToeicViewModel
import com.englishlearning.app.ui.TreeConnectorRow
import com.englishlearning.app.ui.theme.FluentColors
import com.englishlearning.core.database.EconomyMath
import com.englishlearning.core.model.GrammarGuide
import com.englishlearning.core.model.ToeicPart
import com.englishlearning.core.model.ToeicQuestion
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private data class GrammarTreeStage(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentColor: Color,
    val items: List<Pair<Int, GrammarGuide>>
)

@Composable
fun GrammarScreen(
    uiState: ToeicUiState,
    viewModel: ToeicViewModel
) {
    val guides = uiState.grammarGuides
    if (guides.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Đang tải lộ trình Ngữ pháp...", color = FluentColors.TextSecondary)
        }
        return
    }

    val subTab = uiState.grammarSubTab // 0: Cây Lộ trình Ngữ pháp, 1: Thẻ học Trực quan

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (subTab != 0) {
            Surface(
                color = FluentColors.SurfaceCard,
                border = BorderStroke(1.dp, FluentColors.SubtleBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { viewModel.selectGrammarSubTab(0) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Quay lại Cây Ngữ pháp",
                            tint = FluentColors.OneDriveBlueDark,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Thoát · Về Cây Ngữ pháp",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = FluentColors.OneDriveBlueDark
                        )
                    }
                    Text(
                        "${uiState.completedGrammarIds.size}/${guides.size} bài",
                        style = MaterialTheme.typography.labelSmall,
                        color = FluentColors.TextSecondary,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }
            }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (subTab == 0) {
                GrammarTreeRoadmapSection(
                    guides = guides,
                    completedIds = uiState.completedGrammarIds,
                    selectedIndex = uiState.selectedGrammarIndex,
                    strictUnlockEnabled = uiState.strictUnlockEnabled,
                    unlockedStageMax = uiState.unlockedGrammarStageMax,
                    rankDiscountPercent = uiState.wallet.currentRank.shopDiscountPercent,
                    onOpenLesson = { idx -> viewModel.openGrammarLessonByIndex(idx) },
                    onStartStageGateExam = { sIdx, sTitle, sGuides ->
                        viewModel.startGrammarStageGateExam(sIdx, sTitle, sGuides)
                    },
                    onLockedClick = { reqStage ->
                        viewModel.showToast("Hãy vượt qua bài Thi 4 Kỹ năng ở Giai đoạn $reqStage để mở khóa!")
                    },
                    onUnlockStageWithTokens = { sIdx ->
                        viewModel.unlockGrammarStageWithTokens(sIdx)
                    }
                )
            } else {
                GrammarSwipePagerSection(
                    guides = guides,
                    uiState = uiState,
                    viewModel = viewModel
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = subTab == 0,
                onClick = { viewModel.selectGrammarSubTab(0) },
                leadingIcon = { Icon(Icons.Outlined.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Cây Lộ trình (${uiState.completedGrammarIds.size}/${guides.size})") }
            )
            FilterChip(
                selected = subTab == 1,
                onClick = { viewModel.selectGrammarSubTab(1) },
                leadingIcon = { Icon(Icons.Outlined.School, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Thẻ học Trực quan") }
            )
        }
    }
}

@Composable
private fun GrammarTreeRoadmapSection(
    guides: List<GrammarGuide>,
    completedIds: Set<String>,
    selectedIndex: Int,
    strictUnlockEnabled: Boolean,
    unlockedStageMax: Int,
    rankDiscountPercent: Int = 0,
    onOpenLesson: (Int) -> Unit,
    onStartStageGateExam: (Int, String, List<GrammarGuide>) -> Unit,
    onLockedClick: (Int) -> Unit,
    onUnlockStageWithTokens: (Int) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val expanded = remember {
        mutableStateMapOf(
            "g_stage1" to true,
            "g_stage2" to false,
            "g_stage3" to false,
            "g_stage4" to false
        )
    }

    val stages = remember(guides) {
        val indexed = guides.mapIndexed { idx, g -> idx to g }
        val s1 = indexed.filter { (_, g) -> g.level.contains("400") || g.level.contains("Cơ bản", true) }
        val s2 = indexed.filter { pair -> pair !in s1 && (pair.second.level.contains("550") || pair.second.level.contains("600")) }
        val s3 = indexed.filter { pair -> pair !in s1 && pair !in s2 && (pair.second.level.contains("650") || pair.second.level.contains("700")) }
        val s4 = indexed.filter { pair -> pair !in s1 && pair !in s2 && pair !in s3 }

        listOf(
            GrammarTreeStage("g_stage1", "Giai đoạn 1 · Nền tảng (400–550)", "Từ loại, Thì cơ bản, Chủ-Vị & Câu đơn", Color(0xFF0078D4), s1),
            GrammarTreeStage("g_stage2", "Giai đoạn 2 · Trung cấp (550–650)", "Bị động, Giới từ, Liên từ & So sánh", Color(0xFF0F766E), s2),
            GrammarTreeStage("g_stage3", "Giai đoạn 3 · Nâng cao (650–800)", "Mệnh đề quan hệ, Phân từ & Điều kiện", Color(0xFF6D28D9), s3),
            GrammarTreeStage("g_stage4", "Giai đoạn 4 · Tinh thông (800–900+)", "Đảo ngữ, Giả định thức & Bẫy Part 5–6", Color(0xFF107C10), s4)
        ).filter { it.items.isNotEmpty() }
    }

    val q = query.trim()
    val filteredStages = remember(stages, q) {
        if (q.isBlank()) stages
        else stages.mapNotNull { st ->
            val hits = st.items.filter { (_, g) ->
                g.title.contains(q, true) || g.summary.contains(q, true) || g.formula.contains(q, true)
            }
            if (hits.isEmpty()) null else st.copy(items = hits)
        }
    }

    val doneCount = guides.count { it.id in completedIds }
    val nextIdx = guides.indexOfFirst { it.id !in completedIds }.let { if (it >= 0) it else selectedIndex }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Lộ trình Ngữ pháp TOEIC 900", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                        TagPill("$doneCount / ${guides.size} bài", textColor = FluentColors.OneDriveBlueDark, bgColor = FluentColors.SurfaceCard)
                    }
                    LinearProgressIndicator(
                        progress = { (doneCount.toFloat() / guides.size.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        color = FluentColors.OneDriveBlue,
                        trackColor = FluentColors.SurfaceCard
                    )
                    Tactile3DButton(
                        onClick = { onOpenLesson(nextIdx) }
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Học tiếp bài ${nextIdx + 1}: ${guides[nextIdx].title.substringBefore("(").trim()}",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = FluentColors.TextSecondary) },
                placeholder = { Text("Tìm chuyên đề ngữ pháp (vd: Bị động, Thì, Điều kiện)...") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = FluentColors.SurfaceCard,
                    unfocusedContainerColor = FluentColors.SurfaceCard,
                    focusedBorderColor = FluentColors.OneDriveBlue,
                    unfocusedBorderColor = FluentColors.SubtleBorder
                )
            )
        }

        filteredStages.forEachIndexed { stageIdx, stage ->
            item(key = stage.id) {
                val isExpanded = q.isNotBlank() || (expanded[stage.id] == true)
                val stageDone = stage.items.count { (_, g) -> g.id in completedIds }
                val isStageLocked = strictUnlockEnabled && stageIdx > unlockedStageMax
                val isFrontierStage = strictUnlockEnabled && stageIdx == unlockedStageMax && stageIdx + 1 < filteredStages.size
                Column(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isStageLocked) onLockedClick(unlockedStageMax + 1)
                                else expanded[stage.id] = !(expanded[stage.id] ?: false)
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isStageLocked) FluentColors.SubtleSurface else FluentColors.SurfaceCard,
                        border = BorderStroke(1.dp, if (isStageLocked) FluentColors.SubtleBorder else stage.accentColor.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isStageLocked) {
                                Icon(Icons.Outlined.Lock, contentDescription = "Đã khóa", tint = FluentColors.TextSecondary, modifier = Modifier.size(16.dp))
                            } else {
                                PulseHaloNode(
                                    isActive = isFrontierStage,
                                    color = stage.accentColor,
                                    modifier = Modifier.size(18.dp)
                                ) {
                                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(stage.accentColor))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stage.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = if (isStageLocked) FluentColors.TextSecondary else FluentColors.TextPrimary)
                                Text(stage.subtitle, style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                            }
                            TagPill(if (isStageLocked) "Khóa" else "$stageDone/${stage.items.size}")
                            if (!isStageLocked) {
                                Icon(
                                    if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = null,
                                    tint = FluentColors.TextSecondary
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = isExpanded && !isStageLocked) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            stage.items.forEachIndexed { idx, (globalIdx, guide) ->
                                val isDone = guide.id in completedIds
                                TreeConnectorRow(
                                    lineColor = stage.accentColor.copy(alpha = 0.35f),
                                    isLast = idx == stage.items.lastIndex,
                                    isGroupHeader = false
                                ) {
                                    Surface(
                                        onClick = { onOpenLesson(globalIdx) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isDone) FluentColors.SuccessTint else FluentColors.SurfaceCard,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isDone) FluentColors.SuccessGreen.copy(alpha = 0.35f) else FluentColors.SubtleBorder
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                if (isDone) Icons.Outlined.CheckCircle else Icons.Outlined.School,
                                                contentDescription = null,
                                                tint = if (isDone) FluentColors.SuccessGreen else stage.accentColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    "${globalIdx + 1}. ${guide.title}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = FluentColors.TextPrimary
                                                )
                                                Text(
                                                    guide.summary,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = FluentColors.TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(
                                                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = FluentColors.TextSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Compact Gate Check & Unlock Strip cleanly placed right BETWEEN current Stage and locked Next Stage
                    if (isFrontierStage) {
                        val stagePrice = EconomyMath.computeDynamicUnlockPrice(
                            basePrice = 120,
                            stepIndex = stageIdx,
                            coverageRatio = stageDone.toDouble() / stage.items.size.coerceAtLeast(1),
                            rankDiscountPercent = rankDiscountPercent
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onStartStageGateExam(stageIdx, stage.title, stage.items.map { it.second })
                                },
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                border = BorderStroke(1.dp, FluentColors.OneDriveBlue.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                            ) {
                                Icon(Icons.Outlined.Quiz, contentDescription = null, modifier = Modifier.size(14.dp), tint = FluentColors.OneDriveBlueDark)
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "Kiểm tra mở GĐ ${stageIdx + 2}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FluentColors.OneDriveBlueDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (strictUnlockEnabled) {
                                OutlinedButton(
                                    onClick = { onUnlockStageWithTokens(stageIdx) },
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    border = BorderStroke(1.dp, FluentColors.WarningAmber.copy(alpha = 0.65f)),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(Icons.Outlined.LockOpen, contentDescription = null, modifier = Modifier.size(13.dp), tint = FluentColors.WarningAmber)
                                    Spacer(Modifier.width(3.dp))
                                    CoinAmountRow(
                                        text = "$stagePrice",
                                        textColor = FluentColors.WarningAmber,
                                        textStyle = MaterialTheme.typography.labelSmall,
                                        iconSize = 13.dp
                                    )
                                }
                            }
                        }
                    } else if (!isStageLocked) {
                        val nextStageUnlocked = strictUnlockEnabled && (stageIdx + 1) <= unlockedStageMax && (stageIdx + 1) < filteredStages.size
                        OutlinedButton(
                            onClick = {
                                onStartStageGateExam(stageIdx, stage.title, stage.items.map { it.second })
                            },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (nextStageUnlocked) FluentColors.SuccessTint else Color.Transparent
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (nextStageUnlocked) FluentColors.SuccessGreen.copy(alpha = 0.45f) else FluentColors.SubtleBorder
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .height(32.dp)
                        ) {
                            Icon(
                                if (nextStageUnlocked) Icons.Outlined.CheckCircle else Icons.Outlined.Quiz,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = if (nextStageUnlocked) FluentColors.SuccessGreen else FluentColors.TextSecondary
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                if (nextStageUnlocked) "Đã mở GĐ ${stageIdx + 2} · Kiểm tra lại" else "Kiểm tra nhanh Giai đoạn ${stageIdx + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (nextStageUnlocked) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (nextStageUnlocked) FluentColors.SuccessGreen else FluentColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GrammarSwipePagerSection(
    guides: List<GrammarGuide>,
    uiState: ToeicUiState,
    viewModel: ToeicViewModel
) {
    val pagerState = rememberPagerState(
        initialPage = uiState.selectedGrammarIndex.coerceIn(0, (guides.size - 1).coerceAtLeast(0)),
        pageCount = { guides.size }
    )
    LaunchedEffect(uiState.selectedGrammarIndex) {
        val target = uiState.selectedGrammarIndex.coerceIn(0, (guides.size - 1).coerceAtLeast(0))
        if (pagerState.currentPage != target) {
            pagerState.animateScrollToPage(target)
        }
    }
    val scope = rememberCoroutineScope()
    val animatedProgress by animateFloatAsState(
        targetValue = (pagerState.currentPage + 1).toFloat() / guides.size.coerceAtLeast(1),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "grammarProgress"
    )

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            val miniQuizQ = remember(guide.id, uiState.allQuestions) {
                pickMiniQuizQuestion(guide, uiState.allQuestions)
            }

            GrammarSwipeCard(
                guide = guide,
                isCompleted = guide.id in uiState.completedGrammarIds,
                miniQuizQuestion = miniQuizQ,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        this.alpha = alpha
                    },
                onSpeak = { viewModel.speak(it) },
                onWordTap = { viewModel.lookupTappedWord(it) },
                onToggleCompleted = { viewModel.toggleGrammarCompleted(guide.id) },
                onPracticeNow = {
                    viewModel.markGrammarCompleted(guide.id)
                    viewModel.practiceGrammarGuide(guide)
                }
            )
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            guides.forEachIndexed { idx, g ->
                FilterChip(
                    selected = pagerState.currentPage == idx,
                    onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                    label = { Text("${idx + 1}. ${g.title.substringBefore("(").trim()}", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }

        FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Bài ${pagerState.currentPage + 1} / ${guides.size}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = FluentColors.OneDriveBlueDark
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.Swipe, contentDescription = null, tint = FluentColors.OneDriveBlue, modifier = Modifier.size(14.dp))
                        Text("Lướt chuyển bài", style = MaterialTheme.typography.labelSmall, color = FluentColors.OneDriveBlueDark)
                        OutlinedButton(
                            onClick = {
                                val frontierStageIdx = uiState.unlockedGrammarStageMax
                                val s1 = guides.filter { it.level.contains("400") || it.level.contains("Cơ bản", true) }
                                val s2 = guides.filter { g -> g !in s1 && (g.level.contains("550") || g.level.contains("600")) }
                                val s3 = guides.filter { g -> g !in s1 && g !in s2 && (g.level.contains("650") || g.level.contains("700")) }
                                val s4 = guides.filter { g -> g !in s1 && g !in s2 && g !in s3 }
                                val stageList = listOf(s1, s2, s3, s4).filter { it.isNotEmpty() }
                                val targetIdx = frontierStageIdx.coerceIn(0, (stageList.size - 1).coerceAtLeast(0))
                                val targetGuides = stageList.getOrElse(targetIdx) { guides }
                                viewModel.startGrammarStageGateExam(targetIdx, "Giai đoạn ${targetIdx + 1}", targetGuides)
                            },
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Icon(Icons.Outlined.Quiz, contentDescription = null, modifier = Modifier.size(12.dp), tint = FluentColors.OneDriveBlueDark)
                            Spacer(Modifier.width(3.dp))
                            Text("Kiểm tra", style = MaterialTheme.typography.labelSmall, color = FluentColors.OneDriveBlueDark)
                        }
                    }
                }
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                    color = FluentColors.OneDriveBlue,
                    trackColor = FluentColors.SurfaceCard
                )
            }
        }
    }
}

private fun pickMiniQuizQuestion(guide: GrammarGuide, allQuestions: List<ToeicQuestion>): ToeicQuestion? {
    val p5 = allQuestions.filter { it.part == ToeicPart.PART_5 || it.part == ToeicPart.PART_6 }
    if (p5.isEmpty()) return null
    val keywords = guide.tags + guide.title.split(" ", "(", ")", "/").filter { it.length >= 3 }
    return p5.firstOrNull { q ->
        keywords.any { kw ->
            q.skillTag.contains(kw, ignoreCase = true) || q.explanationVi.contains(kw, ignoreCase = true)
        }
    } ?: p5[guide.id.hashCode().absoluteValue % p5.size]
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GrammarSwipeCard(
    guide: GrammarGuide,
    isCompleted: Boolean,
    miniQuizQuestion: ToeicQuestion?,
    modifier: Modifier = Modifier,
    onSpeak: (String) -> Unit,
    onWordTap: (String) -> Unit,
    onToggleCompleted: () -> Unit,
    onPracticeNow: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var selectedMiniOption by remember(guide.id) { mutableStateOf<Int?>(null) }

    FluentCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(FluentColors.AccentTeal, FluentColors.OneDriveBlue, FluentColors.AccentViolet)
                        )
                    )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (lvlText, lvlBg) = when {
                    guide.level.contains("800") -> FluentColors.AccentViolet to FluentColors.AccentVioletTint
                    guide.level.contains("600") -> FluentColors.OneDriveBlueDark to FluentColors.OneDriveBlueTint
                    else -> FluentColors.AccentTeal to FluentColors.AccentTealTint
                }
                TagPill("Mức ${guide.level}", textColor = lvlText, bgColor = lvlBg)
                TagPill(guide.parts, textColor = FluentColors.SuccessGreen, bgColor = FluentColors.SuccessTint)
            }

            Text(guide.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = FluentColors.TextPrimary)
            Text(guide.summary, style = MaterialTheme.typography.bodyMedium, color = FluentColors.TextSecondary)

            GrammarVisualDiagram(guide = guide)

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = FluentColors.AccentVioletTint,
                border = BorderStroke(1.dp, FluentColors.AccentViolet.copy(alpha = 0.28f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = FluentColors.AccentViolet, modifier = Modifier.size(16.dp))
                        Text("Công thức cốt lõi", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = FluentColors.AccentViolet)
                    }
                    Text(guide.formula, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = FluentColors.TextPrimary)
                }
            }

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
                                color = FluentColors.SurfaceCard
                            ) {
                                Text(tok, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                    Text(guide.exampleVi, style = MaterialTheme.typography.bodySmall, color = FluentColors.OneDriveBlueDark)
                }
            }

            AnimatedVisibility(
                visible = guide.pitfall.isNotBlank(),
                enter = fadeIn() + scaleIn(initialScale = 0.96f),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FluentColors.WarningTint,
                    border = BorderStroke(1.dp, FluentColors.WarningAmber.copy(alpha = 0.35f))
                ) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = FluentColors.WarningAmber, modifier = Modifier.size(18.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Bẫy thường gặp trong TOEIC", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = FluentColors.WarningAmber)
                            Text(guide.pitfall, style = MaterialTheme.typography.bodySmall, color = FluentColors.TextPrimary)
                        }
                    }
                }
            }

            // Mini-Quiz 1 câu chốt kiến thức ngay cuối thẻ
            if (miniQuizQuestion != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FluentColors.SubtleSurface,
                    border = BorderStroke(1.dp, FluentColors.SubtleBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Quiz, contentDescription = null, tint = FluentColors.OneDriveBlueDark, modifier = Modifier.size(16.dp))
                            Text("Kiểm tra nhanh tại chỗ", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                        }
                        Text(miniQuizQuestion.prompt, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            miniQuizQuestion.options.forEachIndexed { optIdx, optText ->
                                val answered = selectedMiniOption != null
                                val isCorrect = optIdx == miniQuizQuestion.correctIndex
                                val isChosen = selectedMiniOption == optIdx
                                val bg = when {
                                    !answered -> FluentColors.SurfaceCard
                                    isCorrect -> FluentColors.SuccessTint
                                    isChosen -> FluentColors.ErrorTint
                                    else -> FluentColors.SurfaceCard
                                }
                                val border = when {
                                    !answered -> FluentColors.SubtleBorder
                                    isCorrect -> FluentColors.SuccessGreen
                                    isChosen -> FluentColors.ErrorRed
                                    else -> FluentColors.SubtleBorder
                                }
                                Surface(
                                    onClick = {
                                        if (selectedMiniOption == null) {
                                            selectedMiniOption = optIdx
                                            haptic.performHapticFeedback(
                                                if (isCorrect) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = bg,
                                    border = BorderStroke(1.dp, border)
                                ) {
                                    Text(
                                        text = "${'A' + optIdx}. $optText",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                        if (selectedMiniOption != null && miniQuizQuestion.explanationVi.isNotBlank()) {
                            Text(miniQuizQuestion.explanationVi, style = MaterialTheme.typography.labelSmall, color = FluentColors.OneDriveBlueDark)
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleCompleted()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = if (isCompleted) FluentColors.SuccessGreen else FluentColors.TextSecondary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isCompleted) "Đã thuộc" else "Đánh dấu thuộc")
                }
                Button(
                    onClick = onPracticeNow,
                    colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Luyện 10 câu")
                }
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
        color = FluentColors.SubtleSurface,
        border = BorderStroke(1.dp, FluentColors.SubtleBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Sơ đồ trực quan", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
            when {
                key.contains("tense") || key.contains("thì") -> {
                    Box(modifier = Modifier.fillMaxWidth().height(54.dp)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val y = size.height * 0.45f
                            drawLine(Color(0xFF94A3B8), Offset(16f, y), Offset(size.width - 16f, y), strokeWidth = 5f)
                            drawCircle(Color(0xFFD83B01), radius = 12f, center = Offset(size.width * 0.18f, y))
                            drawCircle(Color(0xFF0078D4), radius = 14f, center = Offset(size.width * 0.50f, y))
                            drawCircle(Color(0xFF107C10), radius = 12f, center = Offset(size.width * 0.82f, y))
                        }
                        Row(modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Quá khứ (V2/ed)", style = MaterialTheme.typography.labelSmall, color = FluentColors.WarningAmber, fontWeight = FontWeight.SemiBold)
                            Text("Hiện tại (V/s/es)", style = MaterialTheme.typography.labelSmall, color = FluentColors.OneDriveBlue, fontWeight = FontWeight.Bold)
                            Text("Tương lai (will V)", style = MaterialTheme.typography.labelSmall, color = FluentColors.SuccessGreen, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                key.contains("passive") || key.contains("bị động") -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        DiagramBlock("Chủ ngữ (S)", FluentColors.OneDriveBlueIndicator, FluentColors.OneDriveBlueDark)
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = FluentColors.OneDriveBlue, modifier = Modifier.size(18.dp))
                        DiagramBlock("be + V3/ed", FluentColors.SuccessTint, FluentColors.SuccessGreen)
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = FluentColors.OneDriveBlue, modifier = Modifier.size(18.dp))
                        DiagramBlock("(by O)", FluentColors.WarningTint, FluentColors.WarningAmber)
                    }
                }
                key.contains("word") || key.contains("từ loại") || key.contains("pos") -> {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DiagramBlock("Danh từ: -tion, -ment, -ness", FluentColors.OneDriveBlueIndicator, FluentColors.OneDriveBlueDark)
                        DiagramBlock("Tính từ: -able, -ive, -ful", FluentColors.SuccessTint, FluentColors.SuccessGreen)
                        DiagramBlock("Trạng từ: -ly", FluentColors.WarningTint, FluentColors.WarningAmber)
                        DiagramBlock("Động từ: -ize, -ate, -ify", FluentColors.SubtleSurface, FluentColors.TextPrimary)
                    }
                }
                key.contains("preposition") || key.contains("giới từ") -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        DiagramBlock("AT · Giờ cụ thể / Điểm nhỏ (at 9 AM, at the gate)", FluentColors.ErrorTint, FluentColors.ErrorRed)
                        DiagramBlock("ON · Ngày / Thứ / Bề mặt (on Monday, on May 5)", FluentColors.WarningTint, FluentColors.WarningAmber)
                        DiagramBlock("IN · Tháng / Năm / Không gian lớn (in 2026, in the office)", FluentColors.OneDriveBlueIndicator, FluentColors.OneDriveBlueDark)
                    }
                }
                key.contains("conditional") || key.contains("điều kiện") -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        DiagramBlock("IF + Điều kiện", FluentColors.OneDriveBlueIndicator, FluentColors.OneDriveBlueDark)
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = FluentColors.OneDriveBlue, modifier = Modifier.size(18.dp))
                        DiagramBlock("Kết quả (will/would)", FluentColors.SuccessTint, FluentColors.SuccessGreen)
                    }
                }
                else -> {
                    val parts = guide.formula.split("+", "→", "->").map { it.trim() }.filter { it.isNotBlank() }.take(4)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        parts.forEachIndexed { i, p ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                DiagramBlock(p, if (i % 2 == 0) FluentColors.OneDriveBlueIndicator else FluentColors.SuccessTint, if (i % 2 == 0) FluentColors.OneDriveBlueDark else FluentColors.SuccessGreen)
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
    Surface(shape = RoundedCornerShape(8.dp), color = bg, border = BorderStroke(1.dp, textColor.copy(alpha = 0.25f))) {
        Text(text = text, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = textColor)
    }
}
