package com.englishlearning.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import com.englishlearning.app.ui.FluentCard
import com.englishlearning.app.ui.TagPill
import com.englishlearning.app.ui.ToeicUiState
import com.englishlearning.app.ui.ToeicViewModel
import com.englishlearning.app.ui.TreeConnectorRow
import com.englishlearning.app.ui.VocabUnlockRules
import com.englishlearning.app.ui.WordIllustration
import com.englishlearning.app.ui.effects.CoinAmountRow
import com.englishlearning.app.ui.effects.CoinBitcoinIcon
import com.englishlearning.app.ui.theme.FluentColors
import com.englishlearning.core.database.EconomyMath
import com.englishlearning.core.model.FsrsRating
import com.englishlearning.core.model.ToeicTopic
import com.englishlearning.core.model.WordItem

private data class VocabSubAction(
    val label: String,
    val requiredUnitMax: Int = 0,
    val onClick: () -> Unit
)

private data class VocabLeaf(
    val id: String,
    val title: String,
    val subtitle: String,
    val countLabel: String,
    val requiredUnitMax: Int = 0,
    val subActions: List<VocabSubAction> = emptyList(),
    val onOpen: () -> Unit
)

private data class VocabTreeBranch(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentColor: Color,
    val requiredUnitMax: Int = 0,
    val isUnitsBranch: Boolean = false,
    val leaves: List<VocabLeaf> = emptyList()
)

@Composable
fun VocabularyScreen(
    uiState: ToeicUiState,
    viewModel: ToeicViewModel
) {
    // 100% pure learning space — all quizzes/checks live cleanly in the dedicated 'Thi & Kiểm tra' tab
    val subTab = uiState.vocabSubTab // 0: Cây Từ vựng, 1: Thẻ học Flashcard, 2: Paraphrasing, 3: Collocations
    val dueWordIds by viewModel.dueWordIds.collectAsState()
    val learnedWordIds by viewModel.learnedWordIds.collectAsState()
    val filteredWords = remember(
        uiState.words,
        uiState.selectedTopic,
        uiState.selectedCefrFilter,
        uiState.selectedPosFilter,
        uiState.vocabSearchQuery,
        uiState.onlyDueWordsFilter,
        uiState.skipLearnedWords,
        uiState.strictUnlockEnabled,
        uiState.unlockedVocabUnitMax,
        dueWordIds,
        learnedWordIds
    ) {
        val base = viewModel.accessibleWordsSlice(
            words = uiState.words,
            topic = uiState.selectedTopic,
            cefr = uiState.selectedCefrFilter,
            pos = uiState.selectedPosFilter,
            query = uiState.vocabSearchQuery,
            onlyDue = uiState.onlyDueWordsFilter,
            dueWordIds = dueWordIds,
            strictUnlock = uiState.strictUnlockEnabled,
            unlockedUnitMax = uiState.unlockedVocabUnitMax
        )
        if (uiState.skipLearnedWords && !uiState.onlyDueWordsFilter && uiState.vocabSearchQuery.isBlank()) {
            base.filter { it.id !in learnedWordIds }.ifEmpty { base }
        } else {
            base
        }
    }

    uiState.vocabUnitUnlockPromptIndex?.let { promptUnitIdx ->
        val branchPool = viewModel.filterWords(uiState.words, uiState.selectedTopic, uiState.selectedCefrFilter, uiState.selectedPosFilter, "")
        val pStart = promptUnitIdx * 15
        val pEnd = minOf(branchPool.size, pStart + 15)
        val pSlice = if (pStart < pEnd) branchPool.subList(pStart, pEnd) else emptyList()
        val pDone = pSlice.count { it.id in learnedWordIds }
        val pCov = pDone.toDouble() / pSlice.size.coerceAtLeast(1)
        val promptPrice = EconomyMath.computeDynamicUnlockPrice(60, promptUnitIdx, pCov, uiState.wallet.currentRank.shopDiscountPercent)
        AlertDialog(
            onDismissRequest = { viewModel.dismissVocabUnlockPrompt() },
            title = {
                Text("Hoàn thành Phần ${promptUnitIdx + 1}!", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CoinBitcoinIcon(size = 64.dp)
                    Text(
                        "Bạn đã học xong các từ trong Phần ${promptUnitIdx + 1}. Làm bài kiểm tra tổng hợp 10 câu để mở Phần ${promptUnitIdx + 2} miễn phí (+80~150 Xu), hoặc dùng $promptPrice Xu mở ngay!"
                    )
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.startVocabUnitGateExam(promptUnitIdx) }) {
                    Text("Kiểm tra ngay (10 câu)")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { viewModel.unlockVocabUnitWithTokens(promptUnitIdx) }) {
                        CoinAmountRow(text = "Mở bằng $promptPrice", textColor = FluentColors.WarningAmber, iconSize = 15.dp)
                    }
                    TextButton(onClick = { viewModel.dismissVocabUnlockPrompt() }) {
                        Text("Kiểm tra sau")
                    }
                }
            }
        )
    }

    val activeIdx = remember(filteredWords, uiState.selectedWordId) {
        filteredWords.indexOfFirst { it.id == uiState.selectedWordId }.coerceAtLeast(0)
    }
    val activeWord = filteredWords.getOrNull(activeIdx)

    LaunchedEffect(subTab, activeWord?.id, uiState.autoPlayVocabAudio) {
        if (subTab == 1 && uiState.autoPlayVocabAudio && activeWord != null) {
            viewModel.speak(activeWord.lemma)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (subTab != 0) {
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
                        onClick = { viewModel.selectVocabSubTab(0) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Quay lại Cây Từ vựng",
                            tint = FluentColors.OneDriveBlueDark,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Thoát · Về Cây Từ vựng",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = FluentColors.OneDriveBlueDark
                        )
                    }
                    if (subTab == 1 && activeWord != null) {
                        Text(
                            "Unit ${(activeIdx / 15) + 1} · ${(activeIdx % 15) + 1}/15",
                            style = MaterialTheme.typography.labelSmall,
                            color = FluentColors.TextSecondary,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                }
            }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (subTab) {
            0 -> {
                item {
                    VocabUnifiedTreeSection(
                        uiState = uiState,
                        learnedWordIds = learnedWordIds,
                        viewModel = viewModel
                    )
                }
            }
            1 -> {
                // Unit Completion Celebration Banner (only shown when unit finished)
                val currentUnitIdx = activeIdx / 15
                val unitStart = currentUnitIdx * 15
                val unitEnd = minOf(filteredWords.size, unitStart + 15)
                val unitSlice = if (unitStart < unitEnd) filteredWords.subList(unitStart, unitEnd) else emptyList()
                val unitCompleted = unitSlice.isNotEmpty() && unitSlice.all { it.id in learnedWordIds }
                if (unitCompleted) {
                    item {
                        FluentCard(containerColor = FluentColors.SuccessTint) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "Chúc mừng! Bạn đã hoàn thành Unit ${currentUnitIdx + 1} (${unitSlice.size} từ)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = FluentColors.SuccessGreen
                                )
                                val allBranchTotal = remember(uiState.words, uiState.selectedTopic, uiState.selectedCefrFilter, uiState.selectedPosFilter) {
                                    viewModel.filterWords(uiState.words, uiState.selectedTopic, uiState.selectedCefrFilter, uiState.selectedPosFilter, "").size
                                }
                                val nextUnitLocked = uiState.strictUnlockEnabled && (currentUnitIdx + 1) > uiState.unlockedVocabUnitMax
                                val hasNextUnitInBranch = unitEnd < allBranchTotal
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (hasNextUnitInBranch && !nextUnitLocked) {
                                        Button(
                                            onClick = { viewModel.openVocabUnit(unitIndex = currentUnitIdx + 1) },
                                            colors = ButtonDefaults.buttonColors(containerColor = FluentColors.SuccessGreen),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Sang Phần ${currentUnitIdx + 2} →")
                                        }
                                    } else if (hasNextUnitInBranch && nextUnitLocked) {
                                        Button(
                                            onClick = { viewModel.startVocabUnitGateExam(currentUnitIdx) },
                                            colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Kiểm tra mở Phần ${currentUnitIdx + 2}")
                                        }
                                        val flashCov = unitSlice.count { it.id in learnedWordIds }.toDouble() / unitSlice.size.coerceAtLeast(1)
                                        val flashPrice = EconomyMath.computeDynamicUnlockPrice(
                                            basePrice = 60,
                                            stepIndex = currentUnitIdx,
                                            coverageRatio = flashCov,
                                            rankDiscountPercent = uiState.wallet.currentRank.shopDiscountPercent
                                        )
                                        OutlinedButton(
                                            onClick = { viewModel.unlockVocabUnitWithTokens(currentUnitIdx) },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            CoinAmountRow(text = "Mở nhanh $flashPrice", textColor = FluentColors.WarningAmber, iconSize = 14.dp)
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { viewModel.startVocabSectionCheck(com.englishlearning.app.ui.VocabCheckMode.MIXED) },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Kiểm tra ôn tập")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (activeWord != null) {
                    item {
                        FlashcardStudyCard(
                            activeWord = activeWord,
                            activeIndex = activeIdx,
                            totalCount = filteredWords.size,
                            isFlipped = uiState.isCardFlipped,
                            fsrsPreviews = uiState.fsrsPreviews,
                            wordFamily = uiState.selectedWordFamily,
                            onPrevious = { viewModel.previousWord() },
                            onNext = { viewModel.nextWord() },
                            onFlip = { viewModel.flipCard() },
                            onSpeak = { viewModel.speak(it) },
                            onRate = { viewModel.submitFsrsReview(it) }
                        )
                    }

                    // Active Branch Breadcrumb moved below the Flashcard
                    item {
                        val branchTitle = buildString {
                            if (uiState.onlyDueWordsFilter) append("Đến hạn ôn FSRS")
                            else append(if (uiState.selectedTopic == ToeicTopic.ALL) "Tất cả chủ đề" else uiState.selectedTopic.labelVi)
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
                                val unitNum = (activeIdx / 15) + 1
                                val posInUnit = (activeIdx % 15) + 1
                                val curUIdx = activeIdx / 15
                                val nextLocked = uiState.strictUnlockEnabled && (curUIdx + 1) > uiState.unlockedVocabUnitMax
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Unit $unitNum · $branchTitle", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = FluentColors.OneDriveBlueDark)
                                    Text("Từ $posInUnit/15 trong chặng · Tổng ${if (filteredWords.isEmpty()) 0 else activeIdx + 1}/${filteredWords.size}", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedButton(
                                        onClick = {
                                            if (nextLocked) viewModel.startVocabUnitGateExam(curUIdx)
                                            else viewModel.startVocabSectionCheck(com.englishlearning.app.ui.VocabCheckMode.MIXED)
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Icon(Icons.Outlined.Quiz, contentDescription = null, modifier = Modifier.size(13.dp), tint = FluentColors.OneDriveBlueDark)
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            if (nextLocked) "Kiểm tra U${curUIdx + 2}" else "Kiểm tra",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FluentColors.OneDriveBlueDark
                                        )
                                    }
                                    TextButton(
                                        onClick = { viewModel.selectVocabSubTab(0) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text("Lộ trình", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }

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
                                val dupLemmas = remember(windowWords) {
                                    windowWords.groupingBy { it.lemma.lowercase() }.eachCount().filterValues { it > 1 }.keys
                                }
                                windowWords.forEach { w ->
                                    val label = if (w.lemma.lowercase() in dupLemmas && w.pos.isNotBlank()) {
                                        "${w.lemma} (${w.pos})"
                                    } else {
                                        w.lemma
                                    }
                                    FilterChip(
                                        selected = w.id == activeWord.id,
                                        onClick = { viewModel.selectWord(w.id) },
                                        label = { Text(label) }
                                    )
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

                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = uiState.autoPlayVocabAudio,
                            onClick = { viewModel.toggleAutoPlayVocabAudio() },
                            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Tự đọc") }
                        )
                        FilterChip(
                            selected = uiState.skipLearnedWords,
                            onClick = { viewModel.toggleSkipLearnedWords() },
                            label = { Text("Chỉ từ chưa học") }
                        )
                        if (dueWordIds.isNotEmpty() || uiState.onlyDueWordsFilter) {
                            FilterChip(
                                selected = uiState.onlyDueWordsFilter,
                                onClick = { viewModel.setOnlyDueWordsFilter(!uiState.onlyDueWordsFilter) },
                                label = { Text("Đến hạn FSRS (${dueWordIds.size})") }
                            )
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
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Paraphrasing Studio (Chìa khóa đạt 800–900+)", fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                            Text(
                                "Câu hỏi TOEIC Part 3, 4 và 7 hiếm khi lặp lại nguyên văn từ khóa. Hãy học các cặp diễn đạt tương đương này trước khi vào tab Kiểm tra.",
                                style = MaterialTheme.typography.bodySmall,
                                color = FluentColors.TextPrimary
                            )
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
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("48 Cụm từ cố định (TOEIC Collocations)", fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                            Text(
                                "Các cụm Động từ + Danh từ & Danh từ ghép xuất hiện liên tục trong Part 3, 5 và 7.",
                                style = MaterialTheme.typography.bodySmall
                            )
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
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
            val paraUnlocked = VocabUnlockRules.isUnlocked(
                uiState.strictUnlockEnabled,
                uiState.unlockedVocabUnitMax,
                VocabUnlockRules.REQ_PARAPHRASE
            )
            val collocUnlocked = VocabUnlockRules.isUnlocked(
                uiState.strictUnlockEnabled,
                uiState.unlockedVocabUnitMax,
                VocabUnlockRules.REQ_COLLOCATIONS
            )
            FilterChip(
                selected = subTab == 2,
                onClick = { viewModel.selectVocabSubTab(2) },
                leadingIcon = {
                    Icon(
                        if (paraUnlocked) Icons.AutoMirrored.Outlined.CompareArrows else Icons.Outlined.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Paraphrasing (${uiState.paraphrases.size})") }
            )
            FilterChip(
                selected = subTab == 3,
                onClick = { viewModel.selectVocabSubTab(3) },
                leadingIcon = if (collocUnlocked) null else {
                    { Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(15.dp)) }
                },
                label = { Text("Collocations (${uiState.collocations.size})") }
            )
        }
    }
}

@Composable
private fun VocabUnifiedTreeSection(
    uiState: ToeicUiState,
    learnedWordIds: Set<String>,
    viewModel: ToeicViewModel
) {
    val totalWords = uiState.words.size.coerceAtLeast(1)
    val learnedCount = uiState.words.count { it.id in learnedWordIds }
    val bm = uiState.vocabBookmark
    val bmTopic = if (bm != null) {
        ToeicTopic.entries.firstOrNull { it.tag == bm.topicTag } ?: ToeicTopic.ALL
    } else uiState.selectedTopic
    val bmBranchLabel = buildString {
        append(if (bmTopic == ToeicTopic.ALL) "Tất cả chủ đề" else bmTopic.labelVi)
        bm?.cefrFilter?.let { append(" · $it") }
        bm?.posFilter?.let { append(" · $it") }
    }

    val activeBranchWords = remember(uiState.words, uiState.selectedTopic, uiState.selectedCefrFilter, uiState.selectedPosFilter) {
        viewModel.filterWords(
            words = uiState.words,
            topic = uiState.selectedTopic,
            cefr = uiState.selectedCefrFilter,
            pos = uiState.selectedPosFilter,
            query = ""
        )
    }
    val units = remember(activeBranchWords) { activeBranchWords.chunked(15) }
    var showAllUnits by remember { mutableStateOf(false) }
    val currentUnitIdx = (uiState.selectedVocabUnitIndex ?: 0).coerceIn(0, (units.size - 1).coerceAtLeast(0))
    val hasBranchFilter = uiState.selectedTopic != ToeicTopic.ALL ||
        uiState.selectedCefrFilter != null ||
        uiState.selectedPosFilter != null

    val branchHeader = buildString {
        append(if (uiState.selectedTopic == ToeicTopic.ALL) "Toàn bộ lộ trình" else uiState.selectedTopic.labelVi)
        uiState.selectedCefrFilter?.let { append(" · $it") }
        uiState.selectedPosFilter?.let { append(" · $it") }
    }

    var treeQuery by remember { mutableStateOf("") }
    // Unified tree: only Branch 1 (Units roadmap) is expanded initially
    val expanded = remember {
        mutableStateMapOf(
            "v_units" to true,
            "v_topics" to false,
            "v_cefr" to false,
            "v_pos" to false,
            "v_phrases" to false
        )
    }
    val expandedLeaves = remember { mutableStateMapOf<String, Boolean>() }

    val branches = remember(
        uiState.words,
        uiState.paraphrases.size,
        uiState.collocations.size,
        units.size,
        branchHeader
    ) {
        val topicLeaves = VocabUnlockRules.orderedTopics.mapIndexed { idx, topic ->
            val topicWords = uiState.words.filter { topic.tag in it.topicTags }
            val a1a2Count = topicWords.count { it.cefrLevel in setOf("A1", "A2") }
            val b1b2Count = topicWords.count { it.cefrLevel in setOf("B1", "B2") }
            val reqTopic = VocabUnlockRules.requiredUnitMaxForTopic(idx)
            VocabLeaf(
                id = "vt_${topic.tag}",
                title = topic.labelVi,
                subtitle = topic.description,
                countLabel = "${topicWords.size} từ",
                requiredUnitMax = reqTopic,
                subActions = listOf(
                    VocabSubAction("Tất cả (${topicWords.size})", reqTopic) { viewModel.openVocabBranch(topic = topic) },
                    VocabSubAction("A1–A2 ($a1a2Count)", maxOf(reqTopic, VocabUnlockRules.REQ_CEFR_A1)) {
                        viewModel.openVocabBranch(topic = topic, cefr = "A1-A2")
                    },
                    VocabSubAction("B1–B2 ($b1b2Count)", maxOf(reqTopic, VocabUnlockRules.REQ_CEFR_B1)) {
                        viewModel.openVocabBranch(topic = topic, cefr = "B1-B2")
                    }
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
                requiredUnitMax = VocabUnlockRules.requiredUnitMaxForCefr(lvl),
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
                requiredUnitMax = VocabUnlockRules.requiredUnitMaxForPos(posKey),
                onOpen = { viewModel.openVocabBranch(pos = posKey) }
            )
        }

        val phraseLeaves = listOf(
            VocabLeaf(
                id = "vph_ipa",
                title = "IPA Studio · 44 Âm & Minimal Pairs",
                subtitle = "Bảng âm chuẩn quốc tế, luyện nói & nghe phân biệt cặp âm dễ nhầm",
                countLabel = "44 âm",
                requiredUnitMax = VocabUnlockRules.REQ_STUDIO_BASIC,
                onOpen = { viewModel.openIpaStudio() }
            ),
            VocabLeaf(
                id = "vph_visual",
                title = "Học qua Hình ảnh Ngữ cảnh",
                subtitle = "25 ảnh công sở Part 1 & 2.373+ từ vựng có minh họa + Visual Quiz",
                countLabel = "${uiState.words.count { it.imagePath.isNotBlank() }} ảnh",
                requiredUnitMax = VocabUnlockRules.REQ_STUDIO_BASIC,
                onOpen = { viewModel.openVisualContextStudio() }
            ),
            VocabLeaf(
                id = "vph_handsfree",
                title = "Nghe Rảnh Tay (Podcast Mode)",
                subtitle = "Tự động đọc Anh → Việt → Ví dụ liên tục khi đi đường hoặc trước khi ngủ",
                countLabel = "Audio",
                requiredUnitMax = VocabUnlockRules.REQ_STUDIO_BASIC,
                onOpen = { viewModel.startHandsFreeAudio(onlyDue = false) }
            ),
            VocabLeaf(
                id = "vph_col",
                title = "48 Cụm từ cố định (Collocations)",
                subtitle = "Họp, Tài chính, Nhân sự, Vận hành, Du lịch",
                countLabel = "${uiState.collocations.size} cụm",
                requiredUnitMax = VocabUnlockRules.REQ_COLLOCATIONS,
                onOpen = { viewModel.openCollocationsStudio() }
            ),
            VocabLeaf(
                id = "vph_typing",
                title = "Luyện gõ câu mẫu (Sentence Typing)",
                subtitle = "Gõ lại câu ví dụ theo từ vựng & Collocations, chấm lỗi từng từ",
                countLabel = "AIO Mode",
                requiredUnitMax = VocabUnlockRules.REQ_COLLOCATIONS,
                onOpen = { viewModel.startVocabSentenceTyping(topic = uiState.selectedTopic, count = 8) }
            ),
            VocabLeaf(
                id = "vph_para",
                title = "Paraphrasing Studio",
                subtitle = "24 cặp diễn đạt tương đương Part 3, 4 & 7",
                countLabel = "${uiState.paraphrases.size} cặp",
                requiredUnitMax = VocabUnlockRules.REQ_PARAPHRASE,
                onOpen = { viewModel.openParaphraseStudio() }
            ),
            VocabLeaf(
                id = "vph_extract",
                title = "Trích xuất Từ vựng từ Văn bản",
                subtitle = "Dán email/bài đọc bất kỳ để lọc từ TOEIC, lưu FSRS & luyện gõ câu",
                countLabel = "Offline",
                requiredUnitMax = VocabUnlockRules.REQ_PARAPHRASE,
                onOpen = { viewModel.openTextVocabExtractor() }
            ),
            VocabLeaf(
                id = "vph_tatoeba",
                title = "Kho 5.684 câu song ngữ Tatoeba",
                subtitle = "Luyện nghe chép chính tả & gõ câu Anh–Việt ngẫu nhiên không trùng lặp",
                countLabel = "5.684 câu",
                requiredUnitMax = VocabUnlockRules.REQ_PARAPHRASE,
                onOpen = { viewModel.startTatoebaDictation(null, 10) }
            )
        )

        listOf(
            VocabTreeBranch(
                id = "v_units",
                title = "Nhánh 1 · Lộ trình chính theo Unit ($branchHeader)",
                subtitle = "${units.size} Unit · Mỗi Unit 15 từ trọng tâm theo tần suất",
                accentColor = FluentColors.OneDriveBlue,
                requiredUnitMax = 0,
                isUnitsBranch = true
            ),
            VocabTreeBranch(
                id = "v_topics",
                title = "Nhánh 2 · 8 Chủ đề Công sở TOEIC",
                subtitle = "Mở khóa sau Unit 1 · Chạm chủ đề để chọn cấp độ",
                accentColor = Color(0xFF0078D4),
                requiredUnitMax = VocabUnlockRules.REQ_TOPIC_MIN,
                leaves = topicLeaves
            ),
            VocabTreeBranch(
                id = "v_cefr",
                title = "Nhánh 3 · Lộ trình Cấp độ CEFR (A1 → C1)",
                subtitle = "Mở dần từ nền tảng A1 tới 900+ (C1) theo tiến độ Unit",
                accentColor = Color(0xFF0F766E),
                requiredUnitMax = VocabUnlockRules.REQ_CEFR_A1,
                leaves = cefrLeaves
            ),
            VocabTreeBranch(
                id = "v_pos",
                title = "Nhánh 4 · Phân loại theo Từ loại (Word Form)",
                subtitle = "Danh từ, Động từ, Tính từ, Trạng từ cho Part 5",
                accentColor = Color(0xFF6D28D9),
                requiredUnitMax = VocabUnlockRules.REQ_POS_NOUN,
                leaves = posLeaves
            ),
            VocabTreeBranch(
                id = "v_phrases",
                title = "Nhánh 5 · Paraphrasing, Collocations & Studio",
                subtitle = "Kỹ năng nâng cao & luyện nghe/gõ mở theo tiến độ Unit",
                accentColor = Color(0xFF107C10),
                requiredUnitMax = VocabUnlockRules.REQ_STUDIO_BASIC,
                leaves = phraseLeaves
            )
        )
    }

    val q = treeQuery.trim()
    val filteredBranches = remember(branches, q, units) {
        if (q.isBlank()) {
            branches
        } else {
            branches.mapNotNull { b ->
                if (b.isUnitsBranch) {
                    val matchesBranchOrUnit = b.title.contains(q, ignoreCase = true) ||
                        b.subtitle.contains(q, ignoreCase = true) ||
                        units.indices.any { idx ->
                            "Unit ${idx + 1}".contains(q, ignoreCase = true) ||
                                units[idx].any { w -> w.lemma.contains(q, ignoreCase = true) }
                        }
                    if (matchesBranchOrUnit) b else null
                } else {
                    val hits = b.leaves.filter {
                        it.title.contains(q, ignoreCase = true) || it.subtitle.contains(q, ignoreCase = true)
                    }
                    when {
                        hits.isNotEmpty() -> b.copy(leaves = hits)
                        b.title.contains(q, ignoreCase = true) -> b
                        else -> null
                    }
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 1. Resume Banner Card
        FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Lộ trình Từ vựng · Phủ ${((learnedCount * 100f) / totalWords).toInt()}% vốn đọc Part 5–7",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = FluentColors.OneDriveBlueDark
                    )
                    TagPill("$learnedCount / $totalWords từ")
                }

                LinearProgressIndicator(
                    progress = { (learnedCount.toFloat() / totalWords).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = FluentColors.OneDriveBlue,
                    trackColor = Color.White
                )

                if (bm != null && !bm.wordLemma.isNullOrBlank()) {
                    Text(
                        "Vị trí buổi trước: Unit ${bm.unitIndex + 1} · $bmBranchLabel · Đang dừng ở \"${bm.wordLemma}\"",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = FluentColors.TextPrimary
                    )
                } else {
                    Text(
                        "Bắt đầu từ Unit 1 (15 từ/chặng) — hệ thống sẽ tự ghi nhớ vị trí của bạn cho các buổi học sau.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FluentColors.TextSecondary
                    )
                }

                Button(
                    onClick = { viewModel.resumeLastVocabSession() },
                    colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        if (bm != null && !bm.wordLemma.isNullOrBlank())
                            "Học tiếp Unit ${bm.unitIndex + 1} · \"${bm.wordLemma}\""
                        else
                            "Bắt đầu Unit 1 ngay"
                    )
                }
            }
        }

        // 2. Unified Search Bar
        OutlinedTextField(
            value = treeQuery,
            onValueChange = { treeQuery = it },
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape,
            singleLine = true,
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = FluentColors.TextSecondary) },
            placeholder = { Text("Lọc lộ trình & nhánh (vd: Unit, Finance, B2, Động từ)...") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = FluentColors.SurfaceCard,
                unfocusedContainerColor = FluentColors.SurfaceCard,
                focusedBorderColor = FluentColors.OneDriveBlue,
                unfocusedBorderColor = FluentColors.SubtleBorder
            )
        )

        // 3. Single Unified 5-Branch Tree
        filteredBranches.forEach { branch ->
            val branchLocked = !VocabUnlockRules.isUnlocked(
                uiState.strictUnlockEnabled,
                uiState.unlockedVocabUnitMax,
                branch.requiredUnitMax
            )
            val isExpanded = !branchLocked && (q.isNotBlank() || (expanded[branch.id] == true))
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (branchLocked) {
                                viewModel.showToast(
                                    VocabUnlockRules.lockToastMessage(branch.requiredUnitMax, branch.title)
                                )
                            } else {
                                expanded[branch.id] = !(expanded[branch.id] ?: false)
                            }
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = if (branchLocked) FluentColors.SubtleSurface.copy(alpha = 0.72f) else FluentColors.SurfaceCard,
                    border = BorderStroke(
                        1.dp,
                        if (branchLocked) FluentColors.SubtleBorder else branch.accentColor.copy(alpha = 0.4f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (branchLocked) {
                            Icon(
                                Icons.Outlined.Lock,
                                contentDescription = "Đã khóa",
                                modifier = Modifier.size(16.dp),
                                tint = FluentColors.TextSecondary
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(branch.accentColor)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                branch.title,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (branchLocked) FluentColors.TextSecondary else FluentColors.TextPrimary
                            )
                            Text(branch.subtitle, style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                        }
                        if (branchLocked) {
                            TagPill(
                                text = VocabUnlockRules.lockHint(branch.requiredUnitMax),
                                textColor = FluentColors.TextSecondary,
                                bgColor = FluentColors.SurfaceCard
                            )
                        } else {
                            Icon(
                                if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = FluentColors.TextSecondary
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = isExpanded) {
                    if (branch.isUnitsBranch) {
                        VocabUnitsBranchContent(
                            units = units,
                            currentUnitIdx = currentUnitIdx,
                            showAllUnits = showAllUnits,
                            onToggleShowAll = { showAllUnits = !showAllUnits },
                            hasBranchFilter = hasBranchFilter,
                            searchQuery = q,
                            uiState = uiState,
                            learnedWordIds = learnedWordIds,
                            viewModel = viewModel
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            branch.leaves.forEachIndexed { idx, leaf ->
                                val leafLocked = !VocabUnlockRules.isUnlocked(
                                    uiState.strictUnlockEnabled,
                                    uiState.unlockedVocabUnitMax,
                                    leaf.requiredUnitMax
                                )
                                val hasSub = !leafLocked && leaf.subActions.isNotEmpty()
                                val leafOpen = !leafLocked && (q.isNotBlank() || (expandedLeaves[leaf.id] == true))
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
                                                when {
                                                    leafLocked -> viewModel.showToast(
                                                        VocabUnlockRules.lockToastMessage(leaf.requiredUnitMax, leaf.title)
                                                    )
                                                    hasSub -> expandedLeaves[leaf.id] = !leafOpen
                                                    else -> leaf.onOpen()
                                                }
                                            },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (leafLocked) FluentColors.SubtleSurface.copy(alpha = 0.68f) else FluentColors.SurfaceCard,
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
                                                if (leafLocked) {
                                                    Icon(
                                                        Icons.Outlined.Lock,
                                                        contentDescription = "Đã khóa",
                                                        modifier = Modifier.size(14.dp),
                                                        tint = FluentColors.TextSecondary
                                                    )
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(7.dp)
                                                            .clip(CircleShape)
                                                            .background(branch.accentColor.copy(alpha = 0.7f))
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        leaf.title,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (leafLocked) FluentColors.TextSecondary else FluentColors.TextPrimary
                                                    )
                                                    Text(leaf.subtitle, style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                                }
                                                if (leafLocked) {
                                                    TagPill(
                                                        text = VocabUnlockRules.lockHint(leaf.requiredUnitMax),
                                                        textColor = FluentColors.TextSecondary,
                                                        bgColor = FluentColors.SurfaceCard
                                                    )
                                                } else {
                                                    TagPill(leaf.countLabel)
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
                                            }
                                            AnimatedVisibility(visible = hasSub && leafOpen) {
                                                Row(
                                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    leaf.subActions.forEach { sub ->
                                                        val subLocked = !VocabUnlockRules.isUnlocked(
                                                            uiState.strictUnlockEnabled,
                                                            uiState.unlockedVocabUnitMax,
                                                            sub.requiredUnitMax
                                                        )
                                                        Surface(
                                                            modifier = Modifier.clickable {
                                                                if (subLocked) {
                                                                    viewModel.showToast(
                                                                        VocabUnlockRules.lockToastMessage(
                                                                            sub.requiredUnitMax,
                                                                            "${leaf.title} (${sub.label})"
                                                                        )
                                                                    )
                                                                } else {
                                                                    sub.onClick()
                                                                }
                                                            },
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = if (subLocked) FluentColors.SubtleSurface else FluentColors.OneDriveBlueTint,
                                                            border = BorderStroke(
                                                                1.dp,
                                                                if (subLocked) FluentColors.SubtleBorder else FluentColors.OneDriveBlue.copy(alpha = 0.25f)
                                                            )
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                            ) {
                                                                if (subLocked) {
                                                                    Icon(
                                                                        Icons.Outlined.Lock,
                                                                        contentDescription = null,
                                                                        modifier = Modifier.size(12.dp),
                                                                        tint = FluentColors.TextSecondary
                                                                    )
                                                                }
                                                                Text(
                                                                    text = sub.label,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = if (subLocked) FluentColors.TextSecondary else FluentColors.OneDriveBlueDark,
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
}

@Composable
private fun VocabUnitsBranchContent(
    units: List<List<WordItem>>,
    currentUnitIdx: Int,
    showAllUnits: Boolean,
    onToggleShowAll: () -> Unit,
    hasBranchFilter: Boolean,
    searchQuery: String,
    uiState: ToeicUiState,
    learnedWordIds: Set<String>,
    viewModel: ToeicViewModel
) {
    if (units.isEmpty()) return

    val displayUnits = remember(units, currentUnitIdx, showAllUnits, searchQuery) {
        if (searchQuery.isNotBlank()) {
            val matched = units.mapIndexedNotNull { i, list ->
                val hit = "Unit ${i + 1}".contains(searchQuery, ignoreCase = true) ||
                    list.any { it.lemma.contains(searchQuery, ignoreCase = true) }
                if (hit) i to list else null
            }
            matched.ifEmpty {
                val start = (currentUnitIdx - 1).coerceAtLeast(0)
                val end = minOf(units.size, start + 4)
                (start until end).map { i -> i to units[i] }
            }
        } else if (showAllUnits) {
            units.mapIndexed { i, list -> i to list }
        } else {
            val start = (currentUnitIdx - 1).coerceAtLeast(0)
            val end = minOf(units.size, start + 4)
            (start until end).map { i -> i to units[i] }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (hasBranchFilter || (units.size > 4 && searchQuery.isBlank())) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasBranchFilter) {
                    TextButton(
                        onClick = { viewModel.openVocabBranch() },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("← Về toàn bộ lộ trình")
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                if (units.size > 4 && searchQuery.isBlank()) {
                    TextButton(
                        onClick = onToggleShowAll,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(if (showAllUnits) "Thu gọn" else "Xem tất cả (${units.size})")
                    }
                }
            }
        }

        displayUnits.forEach { (uIdx, unitWords) ->
            val doneInUnit = unitWords.count { it.id in learnedWordIds }
            val isDone = doneInUnit >= unitWords.size
            val isLocked = uiState.strictUnlockEnabled && uIdx > uiState.unlockedVocabUnitMax
            val isFrontier = uIdx == uiState.unlockedVocabUnitMax && uIdx + 1 < units.size
            val isCurrent = uIdx == currentUnitIdx && !isLocked
            val previewWords = unitWords.take(3).joinToString(", ") { it.lemma }

            Surface(
                onClick = {
                    if (isLocked) {
                        viewModel.showToast("Hãy vượt qua bài Thi 4 Kỹ năng ở Unit ${uiState.unlockedVocabUnitMax + 1} để mở khóa Unit ${uIdx + 1}!")
                    } else {
                        viewModel.openVocabUnit(
                            topic = uiState.selectedTopic,
                            cefr = uiState.selectedCefrFilter,
                            pos = uiState.selectedPosFilter,
                            unitIndex = uIdx
                        )
                    }
                },
                shape = RoundedCornerShape(10.dp),
                color = when {
                    isLocked -> FluentColors.SubtleSurface.copy(alpha = 0.65f)
                    isCurrent -> FluentColors.OneDriveBlueTint
                    else -> FluentColors.SubtleSurface
                },
                border = BorderStroke(
                    1.dp,
                    if (isCurrent) FluentColors.OneDriveBlue else FluentColors.SubtleBorder
                )
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isLocked) {
                                Icon(Icons.Outlined.Lock, contentDescription = "Đã khóa", modifier = Modifier.size(15.dp), tint = FluentColors.TextSecondary)
                            }
                            Text(
                                "Unit ${uIdx + 1} · $previewWords...",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isLocked) FluentColors.TextSecondary else if (isCurrent) FluentColors.OneDriveBlueDark else FluentColors.TextPrimary
                            )
                        }
                        TagPill(
                            text = when {
                                isLocked -> "Khóa"
                                isDone -> "Hoàn thành"
                                else -> "$doneInUnit/${unitWords.size} từ"
                            },
                            textColor = when {
                                isLocked -> FluentColors.TextSecondary
                                isDone -> FluentColors.SuccessGreen
                                else -> FluentColors.OneDriveBlueDark
                            },
                            bgColor = when {
                                isLocked -> FluentColors.SubtleSurface
                                isDone -> FluentColors.SuccessTint
                                else -> FluentColors.SurfaceCard
                            }
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (doneInUnit.toFloat() / unitWords.size.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = if (isDone) FluentColors.SuccessGreen else FluentColors.OneDriveBlue,
                        trackColor = FluentColors.SurfaceCard
                    )
                }
            }

            if (isFrontier && uiState.strictUnlockEnabled) {
                val dynamicUnitPrice = EconomyMath.computeDynamicUnlockPrice(
                    basePrice = 60,
                    stepIndex = uIdx,
                    coverageRatio = doneInUnit.toDouble() / unitWords.size.coerceAtLeast(1),
                    rankDiscountPercent = uiState.wallet.currentRank.shopDiscountPercent
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { viewModel.startVocabUnitGateExam(uIdx) },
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
                            "Kiểm tra mở Unit ${uIdx + 2}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = FluentColors.OneDriveBlueDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = { viewModel.unlockVocabUnitWithTokens(uIdx) },
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        border = BorderStroke(1.dp, FluentColors.WarningAmber.copy(alpha = 0.65f)),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(Icons.Outlined.LockOpen, contentDescription = null, modifier = Modifier.size(13.dp), tint = FluentColors.WarningAmber)
                        Spacer(Modifier.width(3.dp))
                        CoinAmountRow(
                            text = "$dynamicUnitPrice",
                            textColor = FluentColors.WarningAmber,
                            textStyle = MaterialTheme.typography.labelSmall,
                            iconSize = 13.dp
                        )
                    }
                }
            } else if (!isLocked && !isFrontier) {
                val nextAlreadyUnlocked = uiState.strictUnlockEnabled && (uIdx + 1) <= uiState.unlockedVocabUnitMax && (uIdx + 1) < units.size
                OutlinedButton(
                    onClick = { viewModel.startVocabUnitGateExam(uIdx) },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (nextAlreadyUnlocked) FluentColors.SuccessTint else Color.Transparent
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (nextAlreadyUnlocked) FluentColors.SuccessGreen.copy(alpha = 0.45f) else FluentColors.SubtleBorder
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                ) {
                    Icon(
                        if (nextAlreadyUnlocked) Icons.Outlined.CheckCircle else Icons.Outlined.Quiz,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = if (nextAlreadyUnlocked) FluentColors.SuccessGreen else FluentColors.TextSecondary
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        if (nextAlreadyUnlocked) "Đã mở Unit ${uIdx + 2} · Kiểm tra lại" else "Kiểm tra Unit ${uIdx + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (nextAlreadyUnlocked) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (nextAlreadyUnlocked) FluentColors.SuccessGreen else FluentColors.TextSecondary
                    )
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
    wordFamily: List<Pair<String, String>>,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onFlip: () -> Unit,
    onSpeak: (String) -> Unit,
    onRate: (FsrsRating) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var dragOffsetX by remember(activeWord.id) { mutableFloatStateOf(0f) }
    val animatedDragX by animateFloatAsState(
        targetValue = dragOffsetX,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "cardSwipeX"
    )
    val flipAngle by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "flip3DAngle"
    )
    val visualRotY = if (flipAngle <= 90f) flipAngle else flipAngle - 180f
    val showBackContent = flipAngle > 90f

    AnimatedContent(
        targetState = activeWord,
        transitionSpec = {
            (fadeIn() + slideInHorizontally { it / 5 }) togetherWith
                (fadeOut() + slideOutHorizontally { -it / 5 })
        },
        label = "flashcardWordTransition"
    ) { wordToShow ->
    FluentCard(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onFlip()
        },
        modifier = Modifier
            .pointerInput(wordToShow.id, totalCount) {
                var totalDrag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        totalDrag += dragAmount
                        dragOffsetX = totalDrag.coerceIn(-180f, 180f)
                    },
                    onDragEnd = {
                        if (totalCount > 1) {
                            if (totalDrag < -90f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNext()
                            } else if (totalDrag > 90f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPrevious()
                            }
                        }
                        dragOffsetX = 0f
                    },
                    onDragCancel = { dragOffsetX = 0f }
                )
            }
            .graphicsLayer {
                translationX = animatedDragX * 0.45f
                rotationZ = (animatedDragX / 55f).coerceIn(-3.5f, 3.5f)
                rotationY = visualRotY + (animatedDragX / 22f).coerceIn(-8f, 8f)
                cameraDistance = 15f * density
            }
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(FluentColors.OneDriveBlue, FluentColors.AccentViolet, FluentColors.AccentTeal)
                        )
                    )
            )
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

            if (wordToShow.imagePath.isNotBlank()) {
                WordIllustration(
                    imagePath = wordToShow.imagePath,
                    contentDescription = wordToShow.lemma,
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
                        val (cefrText, cefrBg) = when (wordToShow.cefrLevel.uppercase()) {
                            "A1", "A2" -> FluentColors.SuccessGreen to FluentColors.SuccessTint
                            "C1", "C2" -> FluentColors.AccentViolet to FluentColors.AccentVioletTint
                            else -> FluentColors.OneDriveBlueDark to FluentColors.OneDriveBlueTint
                        }
                        val (posText, posBg) = when {
                            wordToShow.pos.contains("verb", ignoreCase = true) -> FluentColors.AccentCoral to FluentColors.AccentCoralTint
                            wordToShow.pos.contains("adj", ignoreCase = true) || wordToShow.pos.contains("adv", ignoreCase = true) -> FluentColors.AccentViolet to FluentColors.AccentVioletTint
                            else -> FluentColors.AccentTeal to FluentColors.AccentTealTint
                        }
                        TagPill(wordToShow.cefrLevel, textColor = cefrText, bgColor = cefrBg)
                        TagPill(wordToShow.pos, textColor = posText, bgColor = posBg)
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

            if (!showBackContent) {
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
                if (wordFamily.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Gia đình từ (Word Family · Part 5):",
                            style = MaterialTheme.typography.labelSmall,
                            color = FluentColors.TextSecondary
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            wordFamily.forEach { (form, formType) ->
                                val tagLabel = if (formType.isNotBlank()) "$form ($formType)" else form
                                TagPill(tagLabel, textColor = FluentColors.OneDriveBlueDark, bgColor = FluentColors.OneDriveBlueTint)
                            }
                        }
                    }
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
            }
        }
    }
    }
}
