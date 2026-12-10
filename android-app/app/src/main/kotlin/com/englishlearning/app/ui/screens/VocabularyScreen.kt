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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.englishlearning.app.ui.FluentCard
import com.englishlearning.app.ui.TagPill
import com.englishlearning.app.ui.ToeicUiState
import com.englishlearning.app.ui.ToeicViewModel
import com.englishlearning.app.ui.TreeConnectorRow
import com.englishlearning.app.ui.VocabCheckMode
import com.englishlearning.app.ui.WordIllustration
import com.englishlearning.app.ui.theme.FluentColors
import com.englishlearning.core.model.FsrsRating
import com.englishlearning.core.model.ToeicTopic
import com.englishlearning.core.model.WordItem

private data class VocabLeaf(
    val id: String,
    val title: String,
    val subtitle: String,
    val countLabel: String,
    val subActions: List<Pair<String, () -> Unit>> = emptyList(),
    val onOpen: () -> Unit
)

private data class VocabTreeBranch(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentColor: Color,
    val leaves: List<VocabLeaf>
)

@Composable
fun VocabularyScreen(
    uiState: ToeicUiState,
    viewModel: ToeicViewModel
) {
    val subTab = uiState.vocabSubTab // 0: Sơ đồ cây Từ vựng, 1: Thẻ học Flashcard, 2: Paraphrasing, 3: Collocations
    val filteredWords = remember(
        uiState.words,
        uiState.selectedTopic,
        uiState.selectedCefrFilter,
        uiState.selectedPosFilter,
        uiState.vocabSearchQuery
    ) {
        viewModel.filterWords(
            words = uiState.words,
            topic = uiState.selectedTopic,
            cefr = uiState.selectedCefrFilter,
            pos = uiState.selectedPosFilter,
            query = uiState.vocabSearchQuery
        )
    }

    val activeIdx = remember(filteredWords, uiState.selectedWordId) {
        filteredWords.indexOfFirst { it.id == uiState.selectedWordId }.coerceAtLeast(0)
    }
    val activeWord = filteredWords.getOrNull(activeIdx)

    LazyColumn(
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = subTab == 0,
                    onClick = { viewModel.selectVocabSubTab(0) },
                    leadingIcon = { Icon(Icons.Outlined.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Cây Từ vựng") }
                )
                FilterChip(
                    selected = subTab == 1,
                    onClick = { viewModel.selectVocabSubTab(1) },
                    label = { Text("Thẻ học (${filteredWords.size})") }
                )
                FilterChip(
                    selected = subTab == 2,
                    onClick = { viewModel.selectVocabSubTab(2) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Paraphrasing (${uiState.paraphrases.size})") }
                )
                FilterChip(
                    selected = subTab == 3,
                    onClick = { viewModel.selectVocabSubTab(3) },
                    label = { Text("Collocations (${uiState.collocations.size})") }
                )
            }
        }

        when (subTab) {
            0 -> {
                item {
                    VocabularyTreeSection(uiState = uiState, viewModel = viewModel)
                }
            }
            1 -> {
                // Active Branch Breadcrumb + Switch Branch button
                item {
                    val branchTitle = buildString {
                        append(if (uiState.selectedTopic == ToeicTopic.ALL) "Tất cả chủ đề" else uiState.selectedTopic.labelVi)
                        uiState.selectedCefrFilter?.let { append(" · $it") }
                        uiState.selectedPosFilter?.let { append(" · $it") }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = FluentColors.OneDriveBlueTint,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Nhánh đang học: $branchTitle", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = FluentColors.OneDriveBlueDark)
                                Text("Từ ${if (filteredWords.isEmpty()) 0 else activeIdx + 1} / ${filteredWords.size}", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                            }
                            TextButton(onClick = { viewModel.selectVocabSubTab(0) }) {
                                Text("Đổi nhánh cây")
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = uiState.vocabSearchQuery,
                        onValueChange = { viewModel.updateVocabSearch(it) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = CircleShape,
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = FluentColors.TextSecondary) },
                        placeholder = { Text("Tìm từ trong nhánh (Anh hoặc Việt)...") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = FluentColors.SurfaceCard,
                            unfocusedContainerColor = FluentColors.SurfaceCard,
                            focusedBorderColor = FluentColors.OneDriveBlue,
                            unfocusedBorderColor = FluentColors.SubtleBorder
                        )
                    )
                }

                if (activeWord != null) {
                    item {
                        FlashcardStudyCard(
                            activeWord = activeWord,
                            activeIndex = activeIdx,
                            totalCount = filteredWords.size,
                            isFlipped = uiState.isCardFlipped,
                            fsrsPreviews = uiState.fsrsPreviews,
                            onPrevious = { viewModel.previousWord() },
                            onNext = { viewModel.nextWord() },
                            onFlip = { viewModel.flipCard() },
                            onSpeak = { viewModel.speak(it) },
                            onRate = { viewModel.submitFsrsReview(it) }
                        )
                    }

                    // Neighboring words in the same branch for quick jump
                    item {
                        val windowWords = remember(filteredWords, activeIdx) {
                            if (filteredWords.isEmpty()) emptyList()
                            else (0 until minOf(12, filteredWords.size)).map { offset ->
                                filteredWords[(activeIdx + offset) % filteredWords.size]
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Từ tiếp theo trong nhánh (chạm để chuyển nhanh):", style = MaterialTheme.typography.labelMedium, color = FluentColors.TextSecondary)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                windowWords.forEach { w ->
                                    FilterChip(
                                        selected = w.id == activeWord.id,
                                        onClick = { viewModel.selectWord(w.id) },
                                        label = { Text(w.lemma) }
                                    )
                                }
                            }
                        }
                    }

                    // Section Check Card: Meaning + Writing + Pronunciation
                    item {
                        FluentCard(containerColor = FluentColors.SuccessTint, borderColor = FluentColors.SuccessGreen.copy(alpha = 0.35f)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Kiểm tra lại phần vừa học", fontWeight = FontWeight.Bold, color = FluentColors.SuccessGreen)
                                Text(
                                    "Kiểm tra nhanh nhóm từ quanh vị trí hiện tại để đảm bảo nhớ nghĩa, viết đúng chính tả và phát âm chuẩn.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Button(
                                    onClick = { viewModel.startVocabSectionCheck(VocabCheckMode.MIXED) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = FluentColors.SuccessGreen)
                                ) {
                                    Text("Kiểm tra tổng hợp (Nghĩa · Viết · Phát âm)")
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { viewModel.startVocabSectionCheck(VocabCheckMode.MEANING) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(vertical = 6.dp)
                                    ) { Text("Nghĩa", style = MaterialTheme.typography.labelSmall) }
                                    OutlinedButton(
                                        onClick = { viewModel.startVocabSectionCheck(VocabCheckMode.WRITING) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(vertical = 6.dp)
                                    ) { Text("Viết", style = MaterialTheme.typography.labelSmall) }
                                    OutlinedButton(
                                        onClick = { viewModel.startVocabSectionCheck(VocabCheckMode.PRONUNCIATION) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(vertical = 6.dp)
                                    ) { Text("Phát âm", style = MaterialTheme.typography.labelSmall) }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        FluentCard {
                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Không có từ phù hợp trong nhánh lọc hiện tại", fontWeight = FontWeight.SemiBold)
                                Button(
                                    onClick = { viewModel.openVocabBranch() },
                                    colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                                ) {
                                    Text("Xem toàn bộ 5.000 từ")
                                }
                            }
                        }
                    }
                }

                if (uiState.vocabSearchQuery.isNotBlank()) {
                    items(filteredWords.take(20), key = { it.id }) { item ->
                        FluentCard(onClick = {
                            viewModel.selectWord(item.id)
                            viewModel.updateVocabSearch("")
                        }) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.lemma, fontWeight = FontWeight.SemiBold, color = FluentColors.TextPrimary)
                                    Text(item.viMeaning, style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary, maxLines = 1)
                                }
                                Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = FluentColors.TextSecondary)
                            }
                        }
                    }
                }
            }
            2 -> {
                item {
                    FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Paraphrasing Studio (Chìa khóa đạt 800–900+)", fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                            Text(
                                "Câu hỏi TOEIC Part 3, 4 và 7 hiếm khi lặp lại nguyên văn từ khóa. Hãy thuộc lòng các cặp diễn đạt tương đương này.",
                                style = MaterialTheme.typography.bodySmall,
                                color = FluentColors.TextPrimary
                            )
                            Button(
                                onClick = { viewModel.startParaphraseCheck() },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                            ) {
                                Text("Kiểm tra Paraphrasing (Trắc nghiệm & Viết)")
                            }
                        }
                    }
                }
                items(uiState.paraphrases, key = { it.id }) { pair ->
                    FluentCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${pair.termA}  ↔  ${pair.termB}", fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                                TagPill(pair.partFocus)
                            }
                            Text(pair.viMeaning, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Surface(shape = RoundedCornerShape(10.dp), color = FluentColors.SubtleSurface) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("• Audio/Text: ${pair.exampleA}", style = MaterialTheme.typography.bodySmall)
                                    Text("• Answer choice: ${pair.exampleB}", style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                item {
                    FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("48 Cụm từ cố định (TOEIC Collocations)", fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                            Text(
                                "Các cụm Động từ + Danh từ & Danh từ ghép xuất hiện liên tục trong Part 3, 5 và 7.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Button(
                                onClick = { viewModel.startCollocationCheck() },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                            ) {
                                Text("Kiểm tra Collocations (Viết & Phát âm)")
                            }
                        }
                    }
                }
                items(uiState.collocations, key = { it.id }) { col ->
                    FluentCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(col.phrase, fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark, modifier = Modifier.weight(1f))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    TagPill(col.category)
                                    IconButton(onClick = { viewModel.speak(col.phrase) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "Nghe", tint = FluentColors.OneDriveBlue, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Text("${col.viMeaning} (${col.pattern} · ${col.parts})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            Surface(shape = RoundedCornerShape(10.dp), color = FluentColors.SubtleSurface) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(col.exampleEn, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { viewModel.speak(col.exampleEn) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null, tint = FluentColors.OneDriveBlue, modifier = Modifier.size(16.dp))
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

@Composable
private fun VocabularyTreeSection(
    uiState: ToeicUiState,
    viewModel: ToeicViewModel
) {
    var treeQuery by remember { mutableStateOf("") }
    val expanded = remember {
        mutableStateMapOf(
            "v_topics" to true,
            "v_cefr" to false,
            "v_pos" to false,
            "v_phrases" to false
        )
    }

    val branches = remember(uiState.words, uiState.paraphrases.size, uiState.collocations.size) {
        val topicLeaves = ToeicTopic.entries.filter { it != ToeicTopic.ALL }.map { topic ->
            val topicWords = uiState.words.filter { topic.tag in it.topicTags }
            val a1a2Count = topicWords.count { it.cefrLevel in setOf("A1", "A2") }
            val b1b2Count = topicWords.count { it.cefrLevel in setOf("B1", "B2") }
            VocabLeaf(
                id = "vt_${topic.tag}",
                title = topic.labelVi,
                subtitle = topic.description,
                countLabel = "${topicWords.size} từ",
                subActions = listOf(
                    "Tất cả (${topicWords.size})" to { viewModel.openVocabBranch(topic = topic) },
                    "A1–A2 ($a1a2Count)" to { viewModel.openVocabBranch(topic = topic, cefr = "A1-A2") },
                    "B1–B2 ($b1b2Count)" to { viewModel.openVocabBranch(topic = topic, cefr = "B1-B2") }
                ),
                onOpen = { viewModel.openVocabBranch(topic = topic) }
            )
        }

        val cefrLeaves = listOf(
            "A1" to "Nền tảng thiết yếu (0–400 TOEIC)",
            "A2" to "Giao tiếp công việc cơ bản (400–550)",
            "B1" to "Trung cấp văn phòng (550–700)",
            "B2" to "Trung cao cấp báo cáo & hợp đồng (700–850)",
            "C1" to "Từ vựng học thuật & chiến lược (850–990)"
        ).map { (lvl, desc) ->
            val cnt = uiState.words.count { it.cefrLevel.equals(lvl, ignoreCase = true) }
            VocabLeaf(
                id = "vc_$lvl",
                title = "Cấp độ $lvl",
                subtitle = desc,
                countLabel = "$cnt từ",
                onOpen = { viewModel.openVocabBranch(cefr = lvl) }
            )
        }

        val posLeaves = listOf(
            "noun" to "Danh từ (Nouns)",
            "verb" to "Động từ (Verbs)",
            "adjective" to "Tính từ (Adjectives)",
            "adverb" to "Trạng từ (Adverbs)"
        ).map { (posKey, label) ->
            val cnt = uiState.words.count { it.pos.contains(posKey, ignoreCase = true) }
            VocabLeaf(
                id = "vp_$posKey",
                title = label,
                subtitle = "Nhóm từ loại trọng tâm cho Part 5 Word Form",
                countLabel = "$cnt từ",
                onOpen = { viewModel.openVocabBranch(pos = posKey) }
            )
        }

        val phraseLeaves = listOf(
            VocabLeaf(
                id = "vph_para",
                title = "Paraphrasing Studio",
                subtitle = "24 cặp diễn đạt tương đương Part 3, 4 & 7",
                countLabel = "${uiState.paraphrases.size} cặp",
                onOpen = { viewModel.openParaphraseStudio() }
            ),
            VocabLeaf(
                id = "vph_col",
                title = "48 Cụm từ cố định (Collocations)",
                subtitle = "Họp, Tài chính, Nhân sự, Vận hành, Du lịch",
                countLabel = "${uiState.collocations.size} cụm",
                onOpen = { viewModel.openCollocationsStudio() }
            )
        )

        listOf(
            VocabTreeBranch(
                id = "v_topics",
                title = "Nhánh 1 · 8 Chủ đề Công sở TOEIC",
                subtitle = "Phân nhánh theo ngữ cảnh đi làm + chia cấp độ A1–B2 bên trong",
                accentColor = Color(0xFF0078D4),
                leaves = topicLeaves
            ),
            VocabTreeBranch(
                id = "v_cefr",
                title = "Nhánh 2 · Lộ trình Cấp độ CEFR (A1 → C1)",
                subtitle = "Học tăng dần từ nền tảng A1 tới mức 900+ (C1)",
                accentColor = Color(0xFF0F766E),
                leaves = cefrLeaves
            ),
            VocabTreeBranch(
                id = "v_pos",
                title = "Nhánh 3 · Phân loại theo Từ loại (Word Form)",
                subtitle = "Danh từ, Động từ, Tính từ, Trạng từ phục vụ Part 5",
                accentColor = Color(0xFF6D28D9),
                leaves = posLeaves
            ),
            VocabTreeBranch(
                id = "v_phrases",
                title = "Nhánh 4 · Paraphrasing & Collocations",
                subtitle = "Cụm từ ăn điểm trực tiếp trong đề thi thật",
                accentColor = Color(0xFF107C10),
                leaves = phraseLeaves
            )
        )
    }

    val q = treeQuery.trim()
    val filteredBranches = remember(branches, q) {
        if (q.isBlank()) branches
        else branches.mapNotNull { b ->
            val hits = b.leaves.filter {
                it.title.contains(q, ignoreCase = true) || it.subtitle.contains(q, ignoreCase = true)
            }
            if (hits.isEmpty()) null else b.copy(leaves = hits)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Sơ đồ cây Từ vựng Khoa học (${uiState.words.size} từ)", fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                Text(
                    "Chọn nhánh theo Chủ đề, Cấp độ hoặc Từ loại để vào thẳng bộ thẻ Flashcard có nút chuyển Từ trước / Từ sau.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        OutlinedTextField(
            value = treeQuery,
            onValueChange = { treeQuery = it },
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape,
            singleLine = true,
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = FluentColors.TextSecondary) },
            placeholder = { Text("Lọc nhánh từ vựng (vd: Finance, B2, Động từ)...") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = FluentColors.SurfaceCard,
                unfocusedContainerColor = FluentColors.SurfaceCard,
                focusedBorderColor = FluentColors.OneDriveBlue,
                unfocusedBorderColor = FluentColors.SubtleBorder
            )
        )

        filteredBranches.forEach { branch ->
            val isExpanded = q.isNotBlank() || (expanded[branch.id] == true)
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expanded[branch.id] = !(expanded[branch.id] ?: false) },
                    shape = RoundedCornerShape(16.dp),
                    color = FluentColors.SurfaceCard,
                    border = BorderStroke(1.dp, branch.accentColor.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(branch.accentColor)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(branch.title, fontWeight = FontWeight.Bold, color = FluentColors.TextPrimary)
                            Text(branch.subtitle, style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary)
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
                            TreeConnectorRow(
                                lineColor = branch.accentColor.copy(alpha = 0.35f),
                                isLast = idx == branch.leaves.lastIndex,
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
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(branch.accentColor.copy(alpha = 0.7f))
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(leaf.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                                Text(leaf.subtitle, style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                            }
                                            TagPill(leaf.countLabel)
                                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = FluentColors.TextSecondary, modifier = Modifier.size(18.dp))
                                        }
                                        if (leaf.subActions.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                leaf.subActions.forEach { (chipText, action) ->
                                                    Surface(
                                                        modifier = Modifier.clickable(onClick = action),
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = FluentColors.OneDriveBlueTint,
                                                        border = BorderStroke(1.dp, FluentColors.OneDriveBlue.copy(alpha = 0.2f))
                                                    ) {
                                                        Text(
                                                            text = chipText,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = FluentColors.OneDriveBlueDark,
                                                            fontWeight = FontWeight.Medium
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

@Composable
private fun FlashcardStudyCard(
    activeWord: WordItem,
    activeIndex: Int,
    totalCount: Int,
    isFlipped: Boolean,
    fsrsPreviews: Map<FsrsRating, String>,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onFlip: () -> Unit,
    onSpeak: (String) -> Unit,
    onRate: (FsrsRating) -> Unit
) {
    FluentCard(onClick = onFlip) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Previous / Counter / Next bar — ALWAYS accessible
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onPrevious,
                    enabled = totalCount > 1,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Từ trước", style = MaterialTheme.typography.labelMedium)
                }

                TagPill("${activeIndex + 1} / $totalCount")

                OutlinedButton(
                    onClick = onNext,
                    enabled = totalCount > 1,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("Từ sau", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.size(4.dp))
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }

            if (activeWord.imagePath.isNotBlank()) {
                WordIllustration(
                    imagePath = activeWord.imagePath,
                    contentDescription = activeWord.lemma,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        TagPill(activeWord.cefrLevel)
                        TagPill(activeWord.pos, textColor = FluentColors.TextSecondary, bgColor = FluentColors.SubtleSurface)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        activeWord.lemma,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = FluentColors.TextPrimary
                    )
                    Text(
                        "US ${activeWord.ipaUs.ifBlank { activeWord.ipaUk }}  ·  UK ${activeWord.ipaUk.ifBlank { activeWord.ipaUs }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = FluentColors.TextSecondary
                    )
                }
                Surface(shape = CircleShape, color = FluentColors.OneDriveBlueTint) {
                    IconButton(onClick = { onSpeak(activeWord.lemma) }) {
                        Icon(
                            Icons.AutoMirrored.Outlined.VolumeUp,
                            contentDescription = "Nghe phát âm",
                            tint = FluentColors.OneDriveBlue
                        )
                    }
                }
            }

            HorizontalDivider(color = FluentColors.Divider)

            if (!isFlipped) {
                OutlinedButton(
                    onClick = onFlip,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, FluentColors.OneDriveBlue)
                ) {
                    Text("Lật thẻ xem nghĩa & ví dụ", color = FluentColors.OneDriveBlue)
                }
            } else {
                Text(
                    activeWord.viMeaning,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = FluentColors.OneDriveBlueDark
                )
                if (activeWord.enMeaning.isNotBlank()) {
                    Text(
                        activeWord.enMeaning,
                        style = MaterialTheme.typography.bodySmall,
                        color = FluentColors.TextSecondary
                    )
                }
                if (activeWord.exampleEn.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = FluentColors.SubtleSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    activeWord.exampleEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FluentColors.TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onSpeak(activeWord.exampleEn) }) {
                                    Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null, tint = FluentColors.OneDriveBlue)
                                }
                            }
                            if (activeWord.exampleVi.isNotBlank()) {
                                Text(activeWord.exampleVi, style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary)
                            }
                        }
                    }
                }

                Text("Đánh giá trí nhớ FSRS (tự chuyển từ sau):", style = MaterialTheme.typography.labelMedium, color = FluentColors.TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val buttons = listOf(
                        Triple(FsrsRating.AGAIN, "Again", FluentColors.WarningAmber),
                        Triple(FsrsRating.HARD, "Hard", FluentColors.TextSecondary),
                        Triple(FsrsRating.GOOD, "Good", FluentColors.OneDriveBlue),
                        Triple(FsrsRating.EASY, "Easy", FluentColors.SuccessGreen)
                    )
                    buttons.forEach { (rating, label, color) ->
                        val interval = fsrsPreviews[rating] ?: ""
                        Button(
                            onClick = { onRate(rating) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = color)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                if (interval.isNotBlank()) {
                                    Text(interval, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
