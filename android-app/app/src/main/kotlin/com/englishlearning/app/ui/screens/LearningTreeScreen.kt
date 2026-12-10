package com.englishlearning.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.englishlearning.app.ui.FluentCard
import com.englishlearning.app.ui.TagPill
import com.englishlearning.app.ui.ToeicUiState
import com.englishlearning.app.ui.ToeicViewModel
import com.englishlearning.app.ui.TreeConnectorRow
import com.englishlearning.app.ui.theme.FluentColors
import com.englishlearning.core.model.AdaptiveDashboard
import com.englishlearning.core.model.LessonSummary
import com.englishlearning.core.model.MockTestMode
import com.englishlearning.core.model.RoadmapStage
import com.englishlearning.core.model.ToeicPart
import com.englishlearning.core.model.ToeicTopic

private data class TreeLeaf(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val completed: Boolean = false,
    val onOpen: () -> Unit
)

private data class TreeGroup(
    val id: String,
    val title: String,
    val leaves: List<TreeLeaf>
)

private data class TreeStageBranch(
    val id: String,
    val stage: RoadmapStage?,
    val title: String,
    val subtitle: String,
    val accentColor: Color,
    val groups: List<TreeGroup>
)

@Composable
fun LearningTreeScreen(
    dashboard: AdaptiveDashboard,
    lessons: List<LessonSummary>,
    uiState: ToeicUiState,
    viewModel: ToeicViewModel
) {
    var searchQuery by remember { mutableStateOf("") }
    val currentStage = dashboard.estimatedScore.stage

    // Only expand the current active/incomplete stage by default
    val expandedBranches = remember(currentStage) {
        mutableStateMapOf(
            "stage_foundation" to (currentStage == RoadmapStage.FOUNDATION),
            "stage_intermediate" to (currentStage == RoadmapStage.INTERMEDIATE),
            "stage_advanced" to (currentStage == RoadmapStage.ADVANCED),
            "stage_mastery" to (currentStage == RoadmapStage.MASTERY),
            "stage_micro" to false
        )
    }

    // Inside a stage, only auto-expand the FIRST incomplete group (others stay collapsed until tapped)
    val expandedGroups = remember(currentStage) {
        mutableStateMapOf(
            "f_vocab" to (currentStage == RoadmapStage.FOUNDATION),
            "i_vocab" to (currentStage == RoadmapStage.INTERMEDIATE),
            "a_grammar" to (currentStage == RoadmapStage.ADVANCED),
            "m_mastery" to (currentStage == RoadmapStage.MASTERY)
        )
    }

    val partAccMap = remember(dashboard.estimatedScore.partPerformances) {
        dashboard.estimatedScore.partPerformances.associateBy { it.part }
    }

    val tree = remember(
        uiState.words.size,
        uiState.allQuestions.size,
        uiState.paraphrases.size,
        uiState.collocations.size,
        uiState.tacticalCards.size,
        lessons,
        partAccMap
    ) {
        listOf(
            TreeStageBranch(
                id = "stage_foundation",
                stage = RoadmapStage.FOUNDATION,
                title = "Giai đoạn 1 · Foundation (0–550)",
                subtitle = "Từ vựng 8 chủ đề, Ngữ pháp cốt lõi & Nghe cơ bản",
                accentColor = Color(0xFF0078D4),
                groups = listOf(
                    TreeGroup(
                        id = "f_vocab",
                        title = "Từ vựng TOEIC theo 8 Chủ đề",
                        leaves = ToeicTopic.entries.filter { it != ToeicTopic.ALL }.map { topic ->
                            val cnt = uiState.words.count { topic.tag in it.topicTags }
                            TreeLeaf(
                                id = "topic_${topic.tag}",
                                title = topic.labelVi,
                                subtitle = "${topic.description} ($cnt từ)",
                                badge = "Mở thẻ",
                                onOpen = { viewModel.openTopicVocabulary(topic) }
                            )
                        }
                    ),
                    TreeGroup(
                        id = "f_grammar",
                        title = "Ngữ pháp Nền tảng (Part 5)",
                        leaves = listOf(
                            TreeLeaf("gram_word_form", "Từ loại & Khung câu (Word Form)", "Danh từ, Động từ, Tính từ, Trạng từ", "Bài học", onOpen = { viewModel.openGrammarLesson("gram_word_form") }),
                            TreeLeaf("gram_pronouns", "Đại từ, Hạn định từ & Lượng từ", "their vs them, another/other, a number of", "Bài học", onOpen = { viewModel.openGrammarLesson("gram_pronouns") }),
                            TreeLeaf("gram_adj_adv", "Vị trí Tính từ & Trạng từ", "make/keep + O + Adj, Adv + V3/Adj", "Bài học", onOpen = { viewModel.openGrammarLesson("gram_adj_adv") }),
                            TreeLeaf("gram_sv_agreement", "Hòa hợp Chủ ngữ – Động từ", "Bẫy cụm giới từ of/in/on", "Bài học", onOpen = { viewModel.openGrammarLesson("gram_sv_agreement") }),
                            TreeLeaf("gram_tenses", "Thì động từ & Mốc thời gian", "Hiện tại/Quá khứ/Tương lai hoàn thành", "Bài học", onOpen = { viewModel.openGrammarLesson("gram_tenses") }),
                            TreeLeaf("gram_passive", "Chủ động & Bị động (Active/Passive)", "Nhận biết qua tân ngữ & nội động từ", "Bài học", onOpen = { viewModel.openGrammarLesson("gram_passive") }),
                            TreeLeaf("gram_gerund_inf", "Danh động từ & To-V", "avoid + V-ing vs decide + to-V, look forward to + V-ing", "Bài học", onOpen = { viewModel.openGrammarLesson("gram_gerund_inf") })
                        )
                    ),
                    TreeGroup(
                        id = "f_listen",
                        title = "Nghe Phản xạ Cơ bản (Mức 400)",
                        leaves = listOf(
                            TreeLeaf("f_p1", "Part 1 · Mô tả hình ảnh", "Hành động đang diễn ra & trạng thái đồ vật", "${partAccMap[ToeicPart.PART_1]?.accuracyPercent ?: 0}%", completed = (partAccMap[ToeicPart.PART_1]?.accuracyPercent ?: 0) >= 80, onOpen = { viewModel.openListeningPart(ToeicPart.PART_1, "400") }),
                            TreeLeaf("f_p2", "Part 2 · Hỏi & Đáp cơ bản", "Who / Where / When / Why & câu hỏi Yes-No", "${partAccMap[ToeicPart.PART_2]?.accuracyPercent ?: 0}%", completed = (partAccMap[ToeicPart.PART_2]?.accuracyPercent ?: 0) >= 80, onOpen = { viewModel.openListeningPart(ToeicPart.PART_2, "400") })
                        )
                    )
                )
            ),
            TreeStageBranch(
                id = "stage_intermediate",
                stage = RoadmapStage.INTERMEDIATE,
                title = "Giai đoạn 2 · Intermediate (550–650)",
                subtitle = "${uiState.paraphrases.size} Paraphrases, ${uiState.collocations.size} Collocations, Part 3–4 & Part 6",
                accentColor = Color(0xFF0F766E),
                groups = listOf(
                    TreeGroup(
                        id = "i_vocab",
                        title = "Diễn đạt Tương đương & Cụm từ",
                        leaves = listOf(
                            TreeLeaf("i_para", "${uiState.paraphrases.size} Cặp Paraphrasing trọng tâm", "purchase = buy, postpone = delay, complimentary = free", "Học ngay", onOpen = { viewModel.openParaphraseStudio() }),
                            TreeLeaf("i_colloc", "${uiState.collocations.size} Cụm từ cố định (Collocations)", "Cuộc họp, Tài chính, Nhân sự, Vận hành, Du lịch", "Học ngay", onOpen = { viewModel.openCollocationsStudio() })
                        )
                    ),
                    TreeGroup(
                        id = "i_listen_read",
                        title = "Kỹ năng Trung cấp 7 Part (Mức 600)",
                        leaves = listOf(
                            TreeLeaf("i_p3", "Part 3 · Hội thoại công sở", "Phân biệt giọng Nam/Nữ + Shadowing từng câu", "${partAccMap[ToeicPart.PART_3]?.accuracyPercent ?: 0}%", completed = (partAccMap[ToeicPart.PART_3]?.accuracyPercent ?: 0) >= 80, onOpen = { viewModel.openListeningPart(ToeicPart.PART_3, "600") }),
                            TreeLeaf("i_p4", "Part 4 · Bài nói ngắn & Thông báo", "Voicemail, thông báo sân bay, hướng dẫn", "${partAccMap[ToeicPart.PART_4]?.accuracyPercent ?: 0}%", completed = (partAccMap[ToeicPart.PART_4]?.accuracyPercent ?: 0) >= 80, onOpen = { viewModel.openListeningPart(ToeicPart.PART_4, "600") }),
                            TreeLeaf("i_prep", "Giới từ vs Liên từ (Part 5–6)", "Despite vs Although, Because vs Because of", "Bài học", onOpen = { viewModel.openGrammarLesson("gram_prep_conj") }),
                            TreeLeaf("gram_connectors", "Trạng từ nối & Dấu câu", "Clause; however, Clause vs Although Clause", "Bài học", onOpen = { viewModel.openGrammarLesson("gram_connectors") }),
                            TreeLeaf("gram_comparison", "Cấu trúc So sánh & Nhấn mạnh", "much/far/even + -er, The more..., the more...", "Bài học", onOpen = { viewModel.openGrammarLesson("gram_comparison") }),
                            TreeLeaf("i_p6", "Part 6 · Hoàn thành đoạn văn", "Điền từ vựng & câu liên kết mạch văn", "${partAccMap[ToeicPart.PART_6]?.accuracyPercent ?: 0}%", completed = (partAccMap[ToeicPart.PART_6]?.accuracyPercent ?: 0) >= 80, onOpen = { viewModel.openReadingPart(ToeicPart.PART_6, "Part 6 · Mức 600", difficulty = "600") })
                        )
                    )
                )
            ),
            TreeStageBranch(
                id = "stage_advanced",
                stage = RoadmapStage.ADVANCED,
                title = "Giai đoạn 3 · Advanced (650–800)",
                subtitle = "Ngữ pháp bẫy 800+, Đọc hiểu đa đoạn Part 7 & Từ dễ nhầm",
                accentColor = Color(0xFF6D28D9),
                groups = listOf(
                    TreeGroup(
                        id = "a_grammar",
                        title = "Ngữ pháp Nâng cao (750–900)",
                        leaves = listOf(
                            TreeLeaf("gram_participle", "Phân từ & Rút gọn mệnh đề", "V-ing chủ động vs V3-ed bị động đầu câu", "Bài học", onOpen = { viewModel.openGrammarLesson("gram_participle") }),
                            TreeLeaf("gram_reduced_clause", "Lược bỏ sau liên từ (Once/While/When)", "Once approved, ... / While waiting, ...", "Bài học", onOpen = { viewModel.openGrammarLesson("gram_reduced_clause") }),
                            TreeLeaf("gram_relative", "Mệnh đề quan hệ & Prep + Which/Whom", "many of which, whose + Noun", "Bài học", onOpen = { viewModel.openGrammarLesson("gram_relative") }),
                            TreeLeaf("gram_noun_clause", "Mệnh đề Danh ngữ & Câu hỏi gián tiếp", "Whether + S + V, Ask wh-word + S + V", "Bài học", onOpen = { viewModel.openGrammarLesson("gram_noun_clause") }),
                            TreeLeaf("gram_inversion", "Cấu trúc Đảo ngữ (Inversion)", "Not until, Seldom, Had S + V3...", "Bài học", onOpen = { viewModel.openGrammarLesson("gram_inversion") }),
                            TreeLeaf("gram_subjunctive", "Thức giả định (Mandative Subjunctive)", "insist / require / essential that + S + V-bare", "Bài học", onOpen = { viewModel.openGrammarLesson("gram_subjunctive") }),
                            TreeLeaf("gram_parallel", "Cấu trúc song song & Tương quan", "not only...but also, neither...nor", "Bài học", onOpen = { viewModel.openGrammarLesson("gram_parallel") }),
                            TreeLeaf("gram_logical", "Điều kiện & Nhượng bộ (Unless / Provided that)", "Phân biệt In case vs In case of, Provided that", "Bài học", onOpen = { viewModel.openGrammarLesson("gram_logical") })
                        )
                    ),
                    TreeGroup(
                        id = "a_part7",
                        title = "Đọc hiểu Part 7 & Thẻ chiến thuật",
                        leaves = listOf(
                            TreeLeaf("a_p7_single", "Part 7 · Đọc hiểu 1 đoạn (Single)", "Email, thông báo, quảng cáo kèm highlight bằng chứng", "Luyện ngay", onOpen = { viewModel.openReadingPart(ToeicPart.PART_7, "Part 7 · 1 đoạn", tagFilter = "single-passage") }),
                            TreeLeaf("a_p7_double", "Part 7 · Đọc hiểu 2 đoạn (Double)", "Liên kết dữ kiện giữa 2 văn bản", "Luyện ngay", onOpen = { viewModel.openReadingPart(ToeicPart.PART_7, "Part 7 · 2 đoạn", tagFilter = "double-passage") }),
                            TreeLeaf("a_p7_triple", "Part 7 · Đọc hiểu 3 đoạn (Triple)", "Suy luận chéo 3 tài liệu mức 800+", "Luyện ngay", onOpen = { viewModel.openReadingPart(ToeicPart.PART_7, "Part 7 · 3 đoạn", tagFilter = "triple-passage") }),
                            TreeLeaf("a_confuse", "${uiState.tacticalCards.size} Thẻ Chiến thuật & Từ dễ nhầm (900+)", "Công thức Part 1–7 & cặp từ bẫy điểm cao", "Xem thẻ mẹo", onOpen = { viewModel.openTacticalSheet("ALL") })
                        )
                    )
                )
            ),
            TreeStageBranch(
                id = "stage_mastery",
                stage = RoadmapStage.MASTERY,
                title = "Giai đoạn 4 · Mastery (800–900+)",
                subtitle = "Chẩn đoán, Xử lý Sổ lỗi, Speed Drill & Thi thử 200 câu",
                accentColor = Color(0xFF107C10),
                groups = listOf(
                    TreeGroup(
                        id = "m_mastery",
                        title = "Tối ưu điểm 900+",
                        leaves = listOf(
                            TreeLeaf("m_diag", "Diagnostic Test (28 câu · 7 Part)", "Đo lại trình độ thực tế sau mỗi chặng học", if (dashboard.diagnosticCompleted) "Đã làm" else "Nên làm", completed = dashboard.diagnosticCompleted, onOpen = { viewModel.startMockTest(MockTestMode.DIAGNOSTIC_28) }),
                            TreeLeaf("m_mistakes", "Sổ lỗi 6 Nguyên nhân", "Lọc theo V/G/L/P/D/T & luyện câu tương tự", "${dashboard.unresolvedMistakesCount} câu", onOpen = { viewModel.openMistakeNotebook() }),
                            TreeLeaf("m_speed_p5", "Speed Drill Part 5 (≤25s/câu)", "Rèn phản xạ ngữ pháp tốc độ cao", "Tốc độ", onOpen = { viewModel.startPartPractice(ToeicPart.PART_5, count = 12, isSpeedDrill = true) }),
                            TreeLeaf("m_speed_p7", "Speed Drill Part 7 (Đọc lướt tìm chứng cứ)", "Tối ưu tốc độ đọc hiểu không dịch từng từ", "Tốc độ", onOpen = { viewModel.startPartPractice(ToeicPart.PART_7, count = 10, isSpeedDrill = true) }),
                            TreeLeaf("m_mock200", "Thi thử chuẩn 200 câu (120p)", "Listening 45p + Reading 75p, tự động lưu làm tiếp", "Thi thật", onOpen = { viewModel.startMockTest(MockTestMode.FULL_MOCK_200) })
                        )
                    )
                )
            ),
            TreeStageBranch(
                id = "stage_micro",
                stage = null,
                title = "Giáo trình Vi mô TOEIC (${lessons.count { it.completed }}/${lessons.size} hoàn thành)",
                subtitle = "14 bài học thực chiến 4 giai đoạn theo 8 chủ đề, Paraphrase & Collocation",
                accentColor = Color(0xFFD83B01),
                groups = listOf(
                    TreeGroup(
                        id = "micro_all",
                        title = "Danh sách Bài học ngắn",
                        leaves = lessons.map { lesson ->
                            TreeLeaf(
                                id = lesson.id,
                                title = lesson.title,
                                subtitle = "Cấp độ ${lesson.level} · ${lesson.estimatedMinutes} phút",
                                badge = if (lesson.completed) "Xong" else "Học",
                                completed = lesson.completed,
                                onOpen = { viewModel.openMicroLesson(lesson) }
                            )
                        }
                    )
                )
            )
        )
    }

    val query = searchQuery.trim()
    val filteredTree = remember(tree, query) {
        if (query.isBlank()) tree
        else tree.mapNotNull { branch ->
            val matchingGroups = branch.groups.mapNotNull { grp ->
                val matchingLeaves = grp.leaves.filter {
                    it.title.contains(query, ignoreCase = true) ||
                        it.subtitle.contains(query, ignoreCase = true) ||
                        grp.title.contains(query, ignoreCase = true)
                }
                if (matchingLeaves.isEmpty()) null else grp.copy(leaves = matchingLeaves)
            }
            if (matchingGroups.isEmpty()) null else branch.copy(groups = matchingGroups)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(FluentColors.SurfaceCard),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.AccountTree, contentDescription = null, tint = FluentColors.OneDriveBlue)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Sơ đồ cây Học tập TOEIC 900", fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                        Text(
                            "Các nhánh thu gọn theo mặc định — chạm vào từng giai đoạn hoặc nhóm để mở đúng nội dung cần học.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FluentColors.TextPrimary
                        )
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = FluentColors.TextSecondary) },
                placeholder = { Text("Tìm nhanh (vd: Đảo ngữ, Office, Part 7, Collocation)...") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = FluentColors.SurfaceCard,
                    unfocusedContainerColor = FluentColors.SurfaceCard,
                    focusedBorderColor = FluentColors.OneDriveBlue,
                    unfocusedBorderColor = FluentColors.SubtleBorder
                )
            )
        }

        filteredTree.forEach { branch ->
            val isCurrent = branch.stage == currentStage
            val isExpanded = query.isNotBlank() || (expandedBranches[branch.id] == true)

            item(key = branch.id) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                expandedBranches[branch.id] = !(expandedBranches[branch.id] ?: false)
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCurrent) branch.accentColor.copy(alpha = 0.08f) else FluentColors.SurfaceCard,
                        border = BorderStroke(
                            width = if (isCurrent) 1.5.dp else 1.dp,
                            color = if (isCurrent) branch.accentColor else FluentColors.SubtleBorder
                        )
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
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(branch.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = FluentColors.TextPrimary)
                                    if (isCurrent) {
                                        TagPill("Đang học", textColor = branch.accentColor, bgColor = FluentColors.SurfaceCard)
                                    }
                                }
                                Text(branch.subtitle, style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                            }
                            Icon(
                                imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = FluentColors.TextSecondary
                            )
                        }
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            branch.groups.forEachIndexed { gIdx, group ->
                                val isGroupExpanded = query.isNotBlank() || (expandedGroups[group.id] == true)
                                TreeConnectorRow(
                                    lineColor = branch.accentColor.copy(alpha = 0.45f),
                                    isLast = gIdx == branch.groups.lastIndex && !isGroupExpanded,
                                    isGroupHeader = true
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 4.dp)
                                            .clickable {
                                                expandedGroups[group.id] = !(expandedGroups[group.id] ?: false)
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                        color = FluentColors.SubtleSurface,
                                        border = BorderStroke(1.dp, FluentColors.SubtleBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${group.title} (${group.leaves.size})",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = branch.accentColor,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                imageVector = if (isGroupExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                                contentDescription = null,
                                                tint = FluentColors.TextSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                AnimatedVisibility(visible = isGroupExpanded) {
                                    Column(modifier = Modifier.padding(start = 14.dp)) {
                                        group.leaves.forEachIndexed { lIdx, leaf ->
                                            TreeConnectorRow(
                                                lineColor = branch.accentColor.copy(alpha = 0.30f),
                                                isLast = lIdx == group.leaves.lastIndex,
                                                isGroupHeader = false
                                            ) {
                                                Surface(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(bottom = 6.dp)
                                                        .clickable(onClick = leaf.onOpen),
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = FluentColors.SurfaceCard,
                                                    border = BorderStroke(1.dp, FluentColors.SubtleBorder)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        if (leaf.completed) {
                                                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = FluentColors.SuccessGreen, modifier = Modifier.size(18.dp))
                                                        } else {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(7.dp)
                                                                    .clip(CircleShape)
                                                                    .background(branch.accentColor.copy(alpha = 0.7f))
                                                            )
                                                        }
                                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            Text(leaf.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = FluentColors.TextPrimary)
                                                            Text(leaf.subtitle, style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                                        }
                                                        TagPill(
                                                            text = leaf.badge,
                                                            textColor = if (leaf.completed) FluentColors.SuccessGreen else FluentColors.OneDriveBlueDark,
                                                            bgColor = if (leaf.completed) FluentColors.SuccessTint else FluentColors.OneDriveBlueTint
                                                        )
                                                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = FluentColors.TextSecondary, modifier = Modifier.size(16.dp))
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
