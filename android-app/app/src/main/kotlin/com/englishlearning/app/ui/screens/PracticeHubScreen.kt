package com.englishlearning.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.englishlearning.app.ui.TagPill
import com.englishlearning.app.ui.ToeicUiState
import com.englishlearning.app.ui.ToeicViewModel
import com.englishlearning.app.ui.TreeConnectorRow
import com.englishlearning.app.ui.theme.FluentColors
import com.englishlearning.core.model.AdaptiveDashboard
import com.englishlearning.core.model.ErrorCategory
import com.englishlearning.core.model.MistakeRecord
import com.englishlearning.core.model.MockTestSessionRecord
import com.englishlearning.core.model.ToeicPart

private data class PracticeLeaf(
    val id: String,
    val title: String,
    val subtitle: String,
    val badgeText: String,
    val subActions: List<Pair<String, () -> Unit>> = emptyList(),
    val onOpen: () -> Unit
)

private data class PracticeBranch(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentColor: Color,
    val leaves: List<PracticeLeaf>
)

@Composable
fun PracticeHubScreen(
    dashboard: AdaptiveDashboard,
    uiState: ToeicUiState,
    mistakes: List<MistakeRecord>,
    viewModel: ToeicViewModel,
    activeMockSession: MockTestSessionRecord? = null,
    completedMockSessions: List<MockTestSessionRecord> = emptyList()
) {
    val unresolvedCount = mistakes.count { !it.resolved }

    Column(modifier = Modifier.fillMaxSize()) {
        if (uiState.practiceHubTab != 0) {
            Surface(
                color = FluentColors.SurfaceCard,
                border = BorderStroke(1.dp, FluentColors.SubtleBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { viewModel.selectPracticeHubTab(0) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Về Cây Luyện tập",
                            tint = FluentColors.OneDriveBlueDark,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Thoát · Về Cây Luyện tập",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = FluentColors.OneDriveBlueDark
                        )
                    }
                    Text(
                        when (uiState.practiceHubTab) {
                            1 -> "Nghe (Part 1–4)"
                            2 -> "Đọc (Part 5–7)"
                            3 -> "Sổ lỗi ($unresolvedCount)"
                            else -> "Phòng Thi"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = FluentColors.TextSecondary,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }
            }
        }
        androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (uiState.practiceHubTab) {
                0 -> PracticeTreeSection(
                    dashboard = dashboard,
                    uiState = uiState,
                    mistakes = mistakes,
                    viewModel = viewModel
                )
                1 -> ListeningScreen(uiState = uiState, viewModel = viewModel)
                2 -> ReadingScreen(uiState = uiState, viewModel = viewModel)
                3 -> MistakeNotebookScreen(uiState = uiState, mistakes = mistakes, viewModel = viewModel)
                else -> MockTestScreen(
                    uiState = uiState,
                    activeSession = activeMockSession,
                    completedSessions = completedMockSessions,
                    viewModel = viewModel
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = uiState.practiceHubTab == 0,
                onClick = { viewModel.selectPracticeHubTab(0) },
                leadingIcon = { Icon(Icons.Outlined.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Cây Luyện tập") }
            )
            FilterChip(
                selected = uiState.practiceHubTab == 1,
                onClick = { viewModel.selectPracticeHubTab(1) },
                label = { Text("Nghe (P1–4)") }
            )
            FilterChip(
                selected = uiState.practiceHubTab == 2,
                onClick = { viewModel.selectPracticeHubTab(2) },
                label = { Text("Đọc (P5–7)") }
            )
            FilterChip(
                selected = uiState.practiceHubTab == 3,
                onClick = { viewModel.selectPracticeHubTab(3) },
                label = { Text("Sổ lỗi ($unresolvedCount)") }
            )
            FilterChip(
                selected = uiState.practiceHubTab == 4,
                onClick = { viewModel.selectPracticeHubTab(4) },
                label = { Text("Phòng Thi & Kiểm tra") }
            )
        }
    }
}

@Composable
private fun PracticeTreeSection(
    dashboard: AdaptiveDashboard,
    uiState: ToeicUiState,
    mistakes: List<MistakeRecord>,
    viewModel: ToeicViewModel
) {
    var query by remember { mutableStateOf("") }
    // Expand ONLY the single weakest / priority incomplete branch at startup
    val score = dashboard.estimatedScore
    val priorityBranchId = remember(score.listeningScore, score.readingScore) {
        if (score.listeningScore <= score.readingScore) "p_listen" else "p_read"
    }
    val expanded = remember(priorityBranchId) {
        mutableStateMapOf(
            "p_listen" to (priorityBranchId == "p_listen"),
            "p_read" to (priorityBranchId == "p_read"),
            "p_support" to false,
            "p_mistakes" to false
        )
    }
    // Keep Part sub-options collapsed until the user taps that Part row
    val expandedLeaves = remember { mutableStateMapOf<String, Boolean>() }

    val partStats = remember(score.partPerformances) {
        score.partPerformances.associateBy { it.part }
    }
    val partCounts = remember(uiState.allQuestions) {
        ToeicPart.entries.associateWith { p -> uiState.allQuestions.count { it.part == p } }
    }

    fun statBadge(part: ToeicPart): String {
        val st = partStats[part]
        return if (st != null && st.totalAttempts > 0) "${st.accuracyPercent}% · ${partCounts[part] ?: 0}"
        else "${partCounts[part] ?: 0} câu"
    }

    val branches = remember(partStats, partCounts, mistakes, uiState.grammarGuides.size, uiState.tacticalCards.size) {
        listOf(
            PracticeBranch(
                id = "p_listen",
                title = "Nhánh 1 · Luyện Nghe (Part 1–4)",
                subtitle = "Chạm một Part để chọn mức độ & luyện Shadowing",
                accentColor = FluentColors.AccentTeal,
                leaves = listOf(
                    PracticeLeaf(
                        id = "pl_1",
                        title = "Part 1 · Mô tả hình ảnh",
                        subtitle = "25 ảnh công sở offline · Quan sát hành động & trạng thái",
                        badgeText = statBadge(ToeicPart.PART_1),
                        subActions = listOf(
                            "10 câu hỗn hợp" to { viewModel.openListeningPart(ToeicPart.PART_1) },
                            "Mức 400" to { viewModel.openListeningPart(ToeicPart.PART_1, "400") },
                            "Mức 600" to { viewModel.openListeningPart(ToeicPart.PART_1, "600") },
                            "Mức 800" to { viewModel.openListeningPart(ToeicPart.PART_1, "800") }
                        ),
                        onOpen = { viewModel.openListeningPart(ToeicPart.PART_1) }
                    ),
                    PracticeLeaf(
                        id = "pl_2",
                        title = "Part 2 · Hỏi & Đáp",
                        subtitle = "Bẫy đồng âm, câu hỏi WH & câu trả lời gián tiếp",
                        badgeText = statBadge(ToeicPart.PART_2),
                        subActions = listOf(
                            "10 câu hỗn hợp" to { viewModel.openListeningPart(ToeicPart.PART_2) },
                            "Mức 400" to { viewModel.openListeningPart(ToeicPart.PART_2, "400") },
                            "Mức 600" to { viewModel.openListeningPart(ToeicPart.PART_2, "600") },
                            "Mức 800" to { viewModel.openListeningPart(ToeicPart.PART_2, "800") }
                        ),
                        onOpen = { viewModel.openListeningPart(ToeicPart.PART_2) }
                    ),
                    PracticeLeaf(
                        id = "pl_3",
                        title = "Part 3 · Hội thoại công sở",
                        subtitle = "Hội thoại theo cụm 3 câu · Paraphrasing & ý định",
                        badgeText = statBadge(ToeicPart.PART_3),
                        subActions = listOf(
                            "Luyện theo cụm" to { viewModel.openListeningPart(ToeicPart.PART_3) },
                            "Mức 600" to { viewModel.openListeningPart(ToeicPart.PART_3, "600") },
                            "Mức 800" to { viewModel.openListeningPart(ToeicPart.PART_3, "800") }
                        ),
                        onOpen = { viewModel.openListeningPart(ToeicPart.PART_3) }
                    ),
                    PracticeLeaf(
                        id = "pl_4",
                        title = "Part 4 · Bài nói ngắn",
                        subtitle = "Thông báo, Voicemail, hướng dẫn tại sân bay & văn phòng",
                        badgeText = statBadge(ToeicPart.PART_4),
                        subActions = listOf(
                            "Luyện theo cụm" to { viewModel.openListeningPart(ToeicPart.PART_4) },
                            "Mức 600" to { viewModel.openListeningPart(ToeicPart.PART_4, "600") },
                            "Mức 800" to { viewModel.openListeningPart(ToeicPart.PART_4, "800") }
                        ),
                        onOpen = { viewModel.openListeningPart(ToeicPart.PART_4) }
                    )
                )
            ),
            PracticeBranch(
                id = "p_read",
                title = "Nhánh 2 · Luyện Đọc (Part 5–7)",
                subtitle = "Chạm từ tra nghĩa offline, Highlight bằng chứng & Speed Drill",
                accentColor = FluentColors.OneDriveBlue,
                leaves = listOf(
                    PracticeLeaf(
                        id = "pr_5",
                        title = "Part 5 · Hoàn thành câu",
                        subtitle = "Từ loại, thì, bị động, đảo ngữ, giả định thức",
                        badgeText = statBadge(ToeicPart.PART_5),
                        subActions = listOf(
                            "Mức 400" to { viewModel.openReadingPart(ToeicPart.PART_5, "Part 5 · Mức 400", difficulty = "400") },
                            "Mức 600" to { viewModel.openReadingPart(ToeicPart.PART_5, "Part 5 · Mức 600", difficulty = "600") },
                            "Mức 800" to { viewModel.openReadingPart(ToeicPart.PART_5, "Part 5 · Mức 800", difficulty = "800") },
                            "Speed Drill (≤25s)" to { viewModel.openReadingPart(ToeicPart.PART_5, "Speed Drill · Part 5", isSpeedDrill = true) },
                            "Đảo ngữ" to { viewModel.openReadingPart(ToeicPart.PART_5, "Part 5 · Đảo ngữ", tagFilter = "inversion") }
                        ),
                        onOpen = { viewModel.openReadingPart(ToeicPart.PART_5) }
                    ),
                    PracticeLeaf(
                        id = "pr_6",
                        title = "Part 6 · Hoàn thành đoạn văn",
                        subtitle = "Điền từ theo ngữ cảnh & chọn câu chèn vào đoạn văn",
                        badgeText = statBadge(ToeicPart.PART_6),
                        subActions = listOf(
                            "Mức 600" to { viewModel.openReadingPart(ToeicPart.PART_6, "Part 6 · Mức 600", difficulty = "600") },
                            "Mức 800" to { viewModel.openReadingPart(ToeicPart.PART_6, "Part 6 · Mức 800", difficulty = "800") },
                            "Speed Drill" to { viewModel.openReadingPart(ToeicPart.PART_6, "Speed Drill · Part 6", isSpeedDrill = true) }
                        ),
                        onOpen = { viewModel.openReadingPart(ToeicPart.PART_6) }
                    ),
                    PracticeLeaf(
                        id = "pr_7",
                        title = "Part 7 · Đọc hiểu văn bản",
                        subtitle = "Email, thông báo, hóa đơn, bài đọc đơn / đôi / ba đoạn",
                        badgeText = statBadge(ToeicPart.PART_7),
                        subActions = listOf(
                            "1 đoạn (Single)" to { viewModel.openReadingPart(ToeicPart.PART_7, "Part 7 · 1 đoạn", tagFilter = "single-passage") },
                            "2 đoạn (Double)" to { viewModel.openReadingPart(ToeicPart.PART_7, "Part 7 · 2 đoạn", tagFilter = "double-passage") },
                            "3 đoạn (Triple)" to { viewModel.openReadingPart(ToeicPart.PART_7, "Part 7 · 3 đoạn", tagFilter = "triple-passage") },
                            "Speed Drill" to { viewModel.openReadingPart(ToeicPart.PART_7, "Speed Drill · Part 7", isSpeedDrill = true) }
                        ),
                        onOpen = { viewModel.openReadingPart(ToeicPart.PART_7) }
                    )
                )
            ),
            PracticeBranch(
                id = "p_support",
                title = "Nhánh 3 · Chuyên đề Ngữ pháp & Chiến thuật",
                subtitle = "Công thức ăn điểm 800–900+ và từ dễ nhầm",
                accentColor = FluentColors.AccentViolet,
                leaves = listOf(
                    PracticeLeaf(
                        id = "ps_gram",
                        title = "Grammar Hub · Chuyên đề Ngữ pháp",
                        subtitle = "Công thức, ví dụ Anh–Việt & bẫy hay gặp ở Part 5–6",
                        badgeText = "${uiState.grammarGuides.size} bài",
                        onOpen = { viewModel.openReadingHub(subMode = 1) }
                    ),
                    PracticeLeaf(
                        id = "ps_tac",
                        title = "Thẻ Chiến thuật & Từ dễ nhầm 900+",
                        subtitle = "affect/effect, complimentary/complementary, stationery...",
                        badgeText = "${uiState.tacticalCards.size} thẻ",
                        onOpen = { viewModel.openReadingHub(subMode = 2) }
                    ),
                    PracticeLeaf(
                        id = "ps_dictation",
                        title = "Nghe chép chính tả (Dictation P1–4)",
                        subtitle = "Nghe & gõ lại từng từ câu TOEIC, chấm lỗi & tra IPA tại chỗ",
                        badgeText = "AIO Mode",
                        onOpen = { viewModel.startListeningDictation(part = null, count = 8) }
                    ),
                    PracticeLeaf(
                        id = "ps_ipa",
                        title = "IPA Studio · 44 Âm & Minimal Pairs",
                        subtitle = "Khắc phục lỗi nghe âm (LISTENING_SOUND) & luyện phát âm",
                        badgeText = "44 âm",
                        onOpen = { viewModel.openIpaStudio() }
                    ),
                    PracticeLeaf(
                        id = "ps_read_trans",
                        title = "Đọc sâu & Dịch từng câu (Part 7)",
                        subtitle = "Nghe từng câu bài đọc Part 7, tự dịch & đối chiếu từ khóa TOEIC",
                        badgeText = "AIO Mode",
                        onOpen = { viewModel.openReadingTranslationStudio() }
                    ),
                    PracticeLeaf(
                        id = "ps_visual",
                        title = "Học qua Hình ảnh Ngữ cảnh",
                        subtitle = "25 ảnh công sở Part 1 (nghe & gõ mô tả) + 2.373 từ có ảnh minh họa",
                        badgeText = "Visual",
                        onOpen = { viewModel.openVisualContextStudio() }
                    ),
                    PracticeLeaf(
                        id = "ps_tatoeba",
                        title = "Kho 5.684 câu song ngữ Tatoeba",
                        subtitle = "Nghe chép chính tả & gõ câu đa cấp độ (Cơ bản / Trung bình / Nâng cao)",
                        badgeText = "5.684 câu",
                        subActions = listOf(
                            "Cơ bản" to { viewModel.startTatoebaDictation("400", 10) },
                            "Trung bình" to { viewModel.startTatoebaDictation("600", 10) },
                            "Nâng cao" to { viewModel.startTatoebaDictation("800", 10) }
                        ),
                        onOpen = { viewModel.startTatoebaDictation(null, 10) }
                    )
                )
            ),
            PracticeBranch(
                id = "p_mistakes",
                title = "Nhánh 4 · Sổ lỗi theo 6 Nguyên nhân",
                subtitle = "Chạm từng nguyên nhân để lọc & luyện câu tương tự",
                accentColor = FluentColors.ErrorRed,
                leaves = ErrorCategory.entries.map { cat ->
                    val cnt = mistakes.count { !it.resolved && it.errorCategory == cat }
                    PracticeLeaf(
                        id = "pm_${cat.code}",
                        title = cat.labelVi,
                        subtitle = cat.adviceVi,
                        badgeText = "$cnt lỗi",
                        onOpen = { viewModel.openMistakeNotebook(cat) }
                    )
                }
            )
        )
    }

    val q = query.trim()
    val filtered = remember(branches, q) {
        if (q.isBlank()) branches
        else branches.mapNotNull { b ->
            val hits = b.leaves.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.subtitle.contains(q, ignoreCase = true) ||
                    it.subActions.any { (lbl, _) -> lbl.contains(q, ignoreCase = true) }
            }
            if (hits.isEmpty()) null else b.copy(leaves = hits)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = FluentColors.TextSecondary) },
                placeholder = { Text("Tìm dạng bài (vd: Part 7, 3 đoạn, Đảo ngữ, Speed Drill)...") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = FluentColors.SurfaceCard,
                    unfocusedContainerColor = FluentColors.SurfaceCard,
                    focusedBorderColor = FluentColors.OneDriveBlue,
                    unfocusedBorderColor = FluentColors.SubtleBorder
                )
            )
        }

        filtered.forEach { branch ->
            val isExpanded = q.isNotBlank() || (expanded[branch.id] == true)
            item(key = branch.id) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expanded[branch.id] = !(expanded[branch.id] ?: false) },
                        shape = RoundedCornerShape(14.dp),
                        color = FluentColors.SurfaceCard,
                        border = BorderStroke(1.dp, branch.accentColor.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(branch.accentColor)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(branch.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = FluentColors.TextPrimary)
                                Text(branch.subtitle, style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                            }
                            Icon(
                                if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = FluentColors.TextSecondary
                            )
                        }
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            branch.leaves.forEachIndexed { idx, leaf ->
                                val hasSub = leaf.subActions.isNotEmpty()
                                val leafOpen = q.isNotBlank() || (expandedLeaves[leaf.id] == true)
                                TreeConnectorRow(
                                    lineColor = branch.accentColor.copy(alpha = 0.35f),
                                    isLast = idx == branch.leaves.lastIndex,
                                    isGroupHeader = false
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 6.dp)
                                            .clickable {
                                                if (hasSub) expandedLeaves[leaf.id] = !leafOpen
                                                else leaf.onOpen()
                                            },
                                        shape = RoundedCornerShape(12.dp),
                                        color = FluentColors.SurfaceCard,
                                        border = BorderStroke(1.dp, FluentColors.SubtleBorder)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .clip(CircleShape)
                                                        .background(branch.accentColor.copy(alpha = 0.7f))
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(leaf.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                                    Text(leaf.subtitle, style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                                }
                                                TagPill(leaf.badgeText)
                                                Icon(
                                                    if (hasSub) {
                                                        if (leafOpen) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore
                                                    } else {
                                                        Icons.AutoMirrored.Outlined.KeyboardArrowRight
                                                    },
                                                    contentDescription = null,
                                                    tint = FluentColors.TextSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            AnimatedVisibility(visible = hasSub && leafOpen) {
                                                Row(
                                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    leaf.subActions.forEach { (lbl, act) ->
                                                        Surface(
                                                            modifier = Modifier.clickable(onClick = act),
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = FluentColors.OneDriveBlueTint,
                                                            border = BorderStroke(1.dp, FluentColors.OneDriveBlue.copy(alpha = 0.25f))
                                                        ) {
                                                            Text(
                                                                text = lbl,
                                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = FluentColors.OneDriveBlueDark,
                                                                fontWeight = FontWeight.SemiBold
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
