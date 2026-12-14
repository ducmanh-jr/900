package com.englishlearning.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.englishlearning.app.ui.ActiveMicroLessonState
import com.englishlearning.app.ui.ActiveMockState
import com.englishlearning.app.ui.FluentCard
import com.englishlearning.app.ui.GraphicTableCard
import com.englishlearning.app.ui.MockResultSummary
import com.englishlearning.app.ui.Part1AssetImage
import com.englishlearning.app.ui.PracticeSessionState
import com.englishlearning.app.ui.SectionCheckState
import com.englishlearning.app.ui.SectionCheckType
import com.englishlearning.app.ui.TagPill
import com.englishlearning.app.ui.effects.AnimatedAudioWaveform
import com.englishlearning.app.ui.effects.BitcoinCoin3D
import com.englishlearning.app.ui.effects.LottieFxBadge
import com.englishlearning.app.ui.TappablePassageText
import com.englishlearning.app.ui.TappedWordLookupState
import com.englishlearning.app.ui.ToeicViewModel
import com.englishlearning.app.ui.VocabCheckMode
import com.englishlearning.app.ui.theme.FluentColors
import com.englishlearning.app.update.AppUpdateInfo
import com.englishlearning.core.database.LicenseAttribution
import com.englishlearning.core.model.GrammarGuide
import com.englishlearning.core.model.RoadmapStage
import com.englishlearning.core.model.TacticalCard
import com.englishlearning.core.model.ToeicPart
import com.englishlearning.core.model.ToeicQuestion
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PracticeRunnerScreen(
    state: PracticeSessionState,
    ttsSpeed: Float,
    viewModel: ToeicViewModel
) {
    val q = state.questions.getOrNull(state.currentIndex)
    val ttsState by viewModel.ttsPlaybackState.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    var shadowingInput by remember(state.currentIndex) { mutableStateOf("") }
    var selectedShadowIdx by remember(state.currentIndex) { mutableIntStateOf(0) }
    var drillElapsedSec by remember(state.currentIndex) { mutableIntStateOf(0) }

    BackHandler { viewModel.closePractice() }

    LaunchedEffect(state.currentIndex, state.selectedOption, state.isSpeedDrill) {
        if (state.isSpeedDrill && state.selectedOption == null && !state.finished) {
            drillElapsedSec = 0
            while (true) {
                delay(1000L)
                drillElapsedSec++
            }
        }
    }

    val dialogueLines = remember(q?.id, q?.audioText) {
        if (q != null && q.audioText.isNotBlank()) viewModel.parseDialogueLines(q.audioText) else emptyList()
    }

    val sttLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                .orEmpty()
            if (spoken.isNotBlank() && q != null) {
                shadowingInput = spoken
                val chosenLine = dialogueLines.getOrNull(selectedShadowIdx) ?: dialogueLines.firstOrNull()
                val targetLine = chosenLine
                    ?.replace(Regex("^[MW][12]?:\\s*", RegexOption.IGNORE_CASE), "")
                    ?: q.options.getOrNull(q.correctIndex).orEmpty()
                viewModel.evaluateShadowing(targetLine, spoken)
            }
        }
    }

    Scaffold(
        containerColor = FluentColors.CanvasBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = FluentColors.CanvasBackground),
                title = { Text(state.title, style = MaterialTheme.typography.titleMedium, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.closePractice() }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Đóng")
                    }
                }
            )
        }
    ) { padding ->
        if (state.finished || q == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                FluentCard {
                    Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val pct = if (state.questions.isEmpty()) 0 else (state.correctCount * 100) / state.questions.size
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LottieFxBadge(
                                assetName = if (pct >= 80) "lottie_trophy.json" else "lottie_star.json",
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                "Hoàn thành phiên luyện tập!",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = FluentColors.SuccessGreen
                            )
                        }
                        Text(
                            "Kết quả: ${state.correctCount}/${state.questions.size} câu đúng ($pct%). Dữ liệu đã được cập nhật vào Adaptive Engine & Sổ lỗi.",
                            style = MaterialTheme.typography.bodyMedium
                        )

                        HorizontalDivider(color = FluentColors.Divider)

                        if (state.wrongQuestionIds.isNotEmpty()) {
                            Button(
                                onClick = { viewModel.retryWrongFromPractice() },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = FluentColors.WarningAmber)
                            ) {
                                Text("Ôn lại ${state.wrongQuestionIds.size} câu vừa sai")
                            }
                        }

                        var showExtraChecks by remember { mutableStateOf(false) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showExtraChecks = !showExtraChecks }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Kiểm tra thêm (Phát âm · Viết)",
                                style = MaterialTheme.typography.labelLarge,
                                color = FluentColors.OneDriveBlueDark
                            )
                            Icon(
                                imageVector = if (showExtraChecks) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = FluentColors.OneDriveBlueDark
                            )
                        }
                        AnimatedVisibility(visible = showExtraChecks) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.startPracticeFollowUpCheck(VocabCheckMode.PRONUNCIATION) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Outlined.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Phát âm", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.startPracticeFollowUpCheck(VocabCheckMode.WRITING) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Kiểm tra Viết", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        Button(
                            onClick = { viewModel.closePractice() },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                        ) {
                            Text("Quay lại")
                        }
                    }
                }
            }
            return@Scaffold
        }

        val isAnswered = state.selectedOption != null

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LinearProgressIndicator(
                progress = { (state.currentIndex + 1).toFloat() / state.questions.size.coerceAtLeast(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = FluentColors.OneDriveBlue,
                trackColor = FluentColors.OneDriveBlueIndicator
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TagPill("Câu ${state.currentIndex + 1}/${state.questions.size}")
                    TagPill("Part ${q.part.code}")
                    TagPill("Mức ${q.difficulty}", textColor = FluentColors.TextSecondary, bgColor = FluentColors.SubtleSurface)
                    if (state.comboStreak >= 2) {
                        TagPill(
                            text = if (state.comboStreak >= 3) "Combo ${state.comboStreak} (x1.5)" else "Chuỗi ${state.comboStreak}",
                            textColor = FluentColors.WarningAmber,
                            bgColor = FluentColors.WarningTint
                        )
                    }
                }
                if (state.isSpeedDrill) {
                    val targetSec = q.part.targetSecondsPerQuestion
                    val overLimit = drillElapsedSec > targetSec
                    TagPill(
                        text = if (isAnswered) "${state.lastElapsedSec}s / ${targetSec}s" else "${drillElapsedSec}s / ${targetSec}s",
                        textColor = if (overLimit) FluentColors.WarningAmber else FluentColors.OneDriveBlueDark,
                        bgColor = if (overLimit) FluentColors.WarningTint else FluentColors.OneDriveBlueTint
                    )
                }
            }

            if (q.groupId.isNotBlank() && q.part in setOf(ToeicPart.PART_3, ToeicPart.PART_4, ToeicPart.PART_6, ToeicPart.PART_7)) {
                val groupSiblings = remember(state.questions, q.groupId) {
                    state.questions.filter { it.groupId == q.groupId }
                }
                if (groupSiblings.size > 1) {
                    val posInGroup = groupSiblings.indexOfFirst { it.id == q.id }.coerceAtLeast(0) + 1
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = FluentColors.OneDriveBlueTint,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Cụm ${q.part.titleEn}: Câu $posInGroup/${groupSiblings.size} (${q.groupId})",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = FluentColors.OneDriveBlueDark
                        )
                    }
                }
            }

            if (q.imageAsset.isNotBlank()) {
                Part1AssetImage(imageAsset = q.imageAsset)
            }

            if (q.audioText.isNotBlank()) {
                FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Audio Listening (${ttsSpeed}x)", fontWeight = FontWeight.SemiBold, color = FluentColors.OneDriveBlueDark)
                                AnimatedAudioWaveform(
                                    isPlaying = ttsState.isPlaying,
                                    modifier = Modifier
                                        .fillMaxWidth(0.75f)
                                        .height(22.dp),
                                    barColor = FluentColors.OneDriveBlue
                                )
                                if (ttsState.isPlaying) {
                                    Text(
                                        text = if (ttsState.totalLines > 1 && ttsState.activeLineIndex >= 0) {
                                            "Đang phát lượt ${ttsState.activeLineIndex + 1}/${ttsState.totalLines}..."
                                        } else {
                                            "Đang phát audio..."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FluentColors.OneDriveBlue
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(onClick = { viewModel.speakQuestionAudio(q) }) {
                                    Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "Nghe", tint = FluentColors.OneDriveBlue)
                                }
                                IconButton(onClick = { viewModel.stopAudio() }) {
                                    Icon(Icons.Outlined.Stop, contentDescription = "Dừng", tint = FluentColors.TextSecondary)
                                }
                            }
                        }
                        if (!isAnswered) {
                            Text(
                                "Transcript đang ẩn để rèn phản xạ nghe. Sau khi chọn đáp án bạn có thể xem lại từng câu và luyện Shadowing.",
                                style = MaterialTheme.typography.labelSmall,
                                color = FluentColors.TextSecondary
                            )
                        }
                    }
                }
            }

            if (q.passage.isNotBlank()) {
                if (q.passage.trimStart().startsWith("[TABLE:")) {
                    GraphicTableCard(rawTableText = q.passage)
                } else {
                    val uiState by viewModel.uiState.collectAsState()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Cỡ chữ:", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                        TextButton(onClick = { viewModel.setReadingFontScale(uiState.readingFontScale - 0.1f) }) { Text("A-") }
                        TextButton(onClick = { viewModel.setReadingFontScale(uiState.readingFontScale + 0.1f) }) { Text("A+") }
                    }
                    TappablePassageText(
                        passage = q.passage,
                        evidence = q.evidence,
                        highlightEvidence = isAnswered,
                        onWordTap = { viewModel.lookupTappedWord(it) }
                    )
                }
            }

            FluentCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val haptic = LocalHapticFeedback.current
                    val practiceCrossed = remember(q.id) { mutableStateMapOf<Int, Boolean>() }
                    Text(q.skillTag, style = MaterialTheme.typography.labelMedium, color = FluentColors.OneDriveBlue)
                    Text(q.prompt, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = FluentColors.TextPrimary)
                    if (!isAnswered) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Nhấn giữ đáp án để gạch bỏ.",
                                style = MaterialTheme.typography.labelSmall,
                                color = FluentColors.TextSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = { viewModel.usePracticeHint() },
                                enabled = !state.revealedHint,
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Icon(Icons.Outlined.Lightbulb, contentDescription = null, modifier = Modifier.size(13.dp), tint = FluentColors.WarningAmber)
                                Spacer(Modifier.size(3.dp))
                                Text(
                                    "Gợi ý (${uiState.wallet.hintCharges})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FluentColors.WarningAmber
                                )
                            }
                            OutlinedButton(
                                onClick = { viewModel.usePracticeLifeline5050() },
                                enabled = state.eliminatedIndices.isEmpty() && q.options.size >= 4,
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Icon(Icons.Outlined.ContentCut, contentDescription = null, modifier = Modifier.size(13.dp), tint = FluentColors.OneDriveBlueDark)
                                Spacer(Modifier.size(3.dp))
                                Text(
                                    "50/50 (${uiState.wallet.lifeline5050})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FluentColors.OneDriveBlueDark
                                )
                            }
                        }
                        if (state.revealedHint) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = FluentColors.WarningTint,
                                border = BorderStroke(1.dp, FluentColors.WarningAmber.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Gợi ý trọng tâm: ${q.tacticHint.ifBlank { q.evidence.ifBlank { q.skillTag } }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FluentColors.TextPrimary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }

                    q.options.forEachIndexed { idx, opt ->
                        val letter = ('A' + idx).toString()
                        val isSelected = state.selectedOption == idx
                        val isCorrectChoice = idx == q.correctIndex
                        val isEliminated = idx in state.eliminatedIndices && !isAnswered
                        val isCrossed = (practiceCrossed[idx] == true && !isAnswered) || isEliminated

                        val borderColor = when {
                            !isAnswered -> FluentColors.SubtleBorder
                            isCorrectChoice -> FluentColors.SuccessGreen
                            isSelected -> FluentColors.WarningAmber
                            else -> FluentColors.SubtleBorder
                        }
                        val bgColor = when {
                            !isAnswered -> FluentColors.SurfaceCard
                            isCorrectChoice -> FluentColors.SuccessTint
                            isSelected -> FluentColors.WarningTint
                            else -> FluentColors.SurfaceCard
                        }

                        @OptIn(ExperimentalFoundationApi::class)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (isCrossed) 0.38f else 1f)
                                .combinedClickable(
                                    enabled = !isAnswered && !isEliminated,
                                    onClick = {
                                        haptic.performHapticFeedback(
                                            if (isCorrectChoice) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress
                                        )
                                        viewModel.selectPracticeOption(idx)
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        practiceCrossed[idx] = !isCrossed
                                    }
                                ),
                            shape = RoundedCornerShape(12.dp),
                            color = bgColor,
                            border = BorderStroke(1.dp, borderColor)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TagPill(letter)
                                Text(
                                    text = if ((q.part == ToeicPart.PART_1 || q.part == ToeicPart.PART_2) && !isAnswered) {
                                        "Lựa chọn $letter (Nghe audio)"
                                    } else {
                                        opt
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    textDecoration = if (isCrossed) TextDecoration.LineThrough else TextDecoration.None,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            if (isAnswered) {
                val correct = state.selectedOption == q.correctIndex
                FluentCard(
                    containerColor = if (correct) FluentColors.SuccessTint else FluentColors.WarningTint,
                    borderColor = if (correct) FluentColors.SuccessGreen.copy(alpha = 0.35f) else FluentColors.WarningAmber.copy(alpha = 0.35f)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (correct) "Chính xác!" else "Chưa đúng (Đã lưu vào Sổ lỗi)",
                                fontWeight = FontWeight.Bold,
                                color = if (correct) FluentColors.SuccessGreen else FluentColors.WarningAmber
                            )
                            Text("${state.lastElapsedSec}s", style = MaterialTheme.typography.labelMedium, color = FluentColors.TextSecondary)
                        }
                        Text(q.explanationVi, style = MaterialTheme.typography.bodySmall, color = FluentColors.TextPrimary)
                        if (q.tacticHint.isNotBlank()) {
                            Text(q.tacticHint, style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                        }
                    }
                }

                // Transcript & Shadowing section for Listening
                if (q.audioText.isNotBlank()) {
                    val lines = dialogueLines
                    val activeShadowRaw = lines.getOrNull(selectedShadowIdx) ?: lines.firstOrNull()
                    val firstLineClean = activeShadowRaw
                        ?.replace(Regex("^[MW][12]?:\\s*", RegexOption.IGNORE_CASE), "")
                        ?: q.options.getOrNull(q.correctIndex).orEmpty()

                    FluentCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Transcript (Chạm để nghe · Chọn câu để Shadowing)", fontWeight = FontWeight.SemiBold)
                            lines.forEachIndexed { lineIdx, line ->
                                val isChosen = selectedShadowIdx == lineIdx
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedShadowIdx = lineIdx
                                            val clean = line.replace(Regex("^[MW][12]?:\\s*", RegexOption.IGNORE_CASE), "")
                                            viewModel.speak(clean)
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isChosen) FluentColors.OneDriveBlueTint else FluentColors.SubtleSurface,
                                    border = if (isChosen) BorderStroke(1.dp, FluentColors.OneDriveBlue) else null
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp), tint = FluentColors.OneDriveBlue)
                                        Text(line, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                        if (isChosen) {
                                            TagPill("Shadowing")
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = FluentColors.Divider)
                            Text("Luyện Shadowing (Đọc nhại câu mẫu)", fontWeight = FontWeight.SemiBold)
                            Text("Câu mẫu: \"$firstLineClean\"", style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary)

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toLanguageTag())
                                            putExtra(RecognizerIntent.EXTRA_PROMPT, firstLineClean)
                                        }
                                        try {
                                            sttLauncher.launch(intent)
                                        } catch (_: Exception) {
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Outlined.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Nói (STT)")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.evaluateShadowing(firstLineClean, shadowingInput) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Chấm câu")
                                }
                            }

                            OutlinedTextField(
                                value = shadowingInput,
                                onValueChange = { shadowingInput = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Hoặc nhập câu bạn nghe/nói được") },
                                singleLine = true
                            )

                            state.shadowingResult?.let { match ->
                                Text(
                                    text = "Khớp ${match.accuracyPercent}% (${if (match.passed) "Đạt" else "Thử lại"})",
                                    fontWeight = FontWeight.Bold,
                                    color = if (match.passed) FluentColors.SuccessGreen else FluentColors.WarningAmber
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    match.origWords.forEachIndexed { idx, w ->
                                        val ok = match.origMatched.getOrElse(idx) { false }
                                        TagPill(
                                            text = w,
                                            textColor = if (ok) FluentColors.SuccessGreen else FluentColors.WarningAmber,
                                            bgColor = if (ok) FluentColors.SuccessTint else FluentColors.WarningTint
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = { viewModel.nextPracticeQuestion() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                ) {
                    Text(if (state.currentIndex + 1 >= state.questions.size) "Hoàn thành phiên" else "Câu tiếp theo")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun MockExamRunnerScreen(
    state: ActiveMockState,
    viewModel: ToeicViewModel
) {
    var showNavigator by remember { mutableStateOf(false) }
    val flaggedIds = remember(state.sessionId) { mutableStateMapOf<String, Boolean>() }
    val crossedOut = remember(state.sessionId) { mutableStateMapOf<String, Set<Int>>() }
    val uiState by viewModel.uiState.collectAsState()
    val haptic = LocalHapticFeedback.current

    val q = state.questions.getOrNull(state.currentIndex)
    val mins = state.timeRemainingSec / 60
    val secs = state.timeRemainingSec % 60
    val timeLabel = String.format(Locale.US, "%02d:%02d", mins, secs)
    val lowTimeWarning = state.timeRemainingSec <= 300

    BackHandler { viewModel.pauseAndExitMock() }

    Scaffold(
        containerColor = FluentColors.CanvasBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = FluentColors.CanvasBackground),
                title = {
                    Column {
                        Text(state.mode.titleVi, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                        Text(
                            text = "Còn lại $timeLabel${if (lowTimeWarning) " (!)" else ""} · Đã làm ${state.answers.size}/${state.questions.size}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (lowTimeWarning) FontWeight.Bold else FontWeight.Normal,
                            color = if (lowTimeWarning) FluentColors.ErrorRed else FluentColors.OneDriveBlue
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.pauseAndExitMock() }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Tạm dừng")
                    }
                },
                actions = {
                    IconButton(onClick = { showNavigator = true }) {
                        Icon(Icons.Outlined.GridView, contentDescription = "Danh sách câu")
                    }
                    TextButton(onClick = { viewModel.submitMockExam() }) {
                        Text("Nộp bài", fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlue)
                    }
                }
            )
        }
    ) { padding ->
        if (q == null) return@Scaffold

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TagPill("Câu ${state.currentIndex + 1}/${state.questions.size}")
                    TagPill("Part ${q.part.code}")
                }
                val isFlagged = flaggedIds[q.id] == true
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        flaggedIds[q.id] = !isFlagged
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (isFlagged) FluentColors.WarningAmber else FluentColors.SubtleBorder)
                ) {
                    Icon(
                        Icons.Outlined.Flag,
                        contentDescription = "Gắn cờ",
                        tint = if (isFlagged) FluentColors.WarningAmber else FluentColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.size(4.dp))
                    Text(if (isFlagged) "Đã gắn cờ" else "Gắn cờ", style = MaterialTheme.typography.labelSmall)
                }
            }

            if (q.imageAsset.isNotBlank()) {
                Part1AssetImage(imageAsset = q.imageAsset)
            }

            if (q.audioText.isNotBlank()) {
                val groupKey = q.groupId.ifBlank { q.id }
                val alreadyPlayed = groupKey in state.playedAudioGroupIds
                FluentCard(containerColor = if (alreadyPlayed) FluentColors.SubtleSurface else FluentColors.OneDriveBlueTint) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (alreadyPlayed) {
                                    "Audio Part ${q.part.code} · Đã phát (Chuẩn 1 lần thi thật)"
                                } else {
                                    "Audio Part ${q.part.code} (Thi thử phát 1 lần · ẩn transcript)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        IconButton(onClick = { viewModel.playMockAudio(q) }) {
                            Icon(
                                Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = "Nghe",
                                tint = if (alreadyPlayed) FluentColors.TextSecondary else FluentColors.OneDriveBlue
                            )
                        }
                    }
                }
            }

            if (q.passage.isNotBlank()) {
                if (q.passage.trimStart().startsWith("[TABLE:")) {
                    GraphicTableCard(rawTableText = q.passage)
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Cỡ chữ:", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                        TextButton(onClick = { viewModel.setReadingFontScale(uiState.readingFontScale - 0.1f) }) { Text("A-") }
                        TextButton(onClick = { viewModel.setReadingFontScale(uiState.readingFontScale + 0.1f) }) { Text("A+") }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = FluentColors.SubtleSurface,
                        border = BorderStroke(1.dp, FluentColors.SubtleBorder)
                    ) {
                        Text(
                            text = q.passage,
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = (14f * uiState.readingFontScale).sp,
                                lineHeight = (21f * uiState.readingFontScale).sp
                            )
                        )
                    }
                }
            }

            FluentCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(q.prompt, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    val chosen = state.answers[q.id]
                    val crossedForQ = crossedOut[q.id] ?: emptySet()
                    Text("Mẹo: Nhấn giữ đáp án để gạch bỏ phương án loại trừ.", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                    q.options.forEachIndexed { idx, opt ->
                        val letter = ('A' + idx).toString()
                        val selected = chosen == idx
                        val isCrossed = idx in crossedForQ && !selected
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (isCrossed) 0.45f else 1f)
                                .combinedClickable(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.selectMockAnswer(q.id, idx)
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        crossedOut[q.id] = if (idx in crossedForQ) crossedForQ - idx else crossedForQ + idx
                                    }
                                ),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) FluentColors.OneDriveBlueTint else FluentColors.SurfaceCard,
                            border = BorderStroke(1.dp, if (selected) FluentColors.OneDriveBlue else FluentColors.SubtleBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TagPill(letter)
                                Text(
                                    text = if (q.part == ToeicPart.PART_1 || q.part == ToeicPart.PART_2) "Lựa chọn $letter (Nghe audio)" else opt,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textDecoration = if (isCrossed) TextDecoration.LineThrough else TextDecoration.None
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.jumpToMockIndex(state.currentIndex - 1) },
                    enabled = state.currentIndex > 0,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Câu trước")
                }
                Button(
                    onClick = {
                        if (state.currentIndex + 1 >= state.questions.size) viewModel.submitMockExam()
                        else viewModel.jumpToMockIndex(state.currentIndex + 1)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                ) {
                    Text(if (state.currentIndex + 1 >= state.questions.size) "Nộp bài" else "Câu tiếp")
                }
            }
        }
    }

    if (showNavigator) {
        val flaggedCount = flaggedIds.count { it.value }
        AlertDialog(
            onDismissRequest = { showNavigator = false },
            title = { Text("Điều hướng ${state.questions.size} câu (${flaggedCount} gắn cờ)") },
            text = {
                Box(modifier = Modifier.height(320.dp).verticalScroll(rememberScrollState())) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.questions.forEachIndexed { idx, item ->
                            val answered = state.answers.containsKey(item.id)
                            val flagged = flaggedIds[item.id] == true
                            val isCurrent = idx == state.currentIndex
                            val chipBg = when {
                                isCurrent -> FluentColors.OneDriveBlue
                                flagged -> FluentColors.WarningTint
                                answered -> FluentColors.SuccessTint
                                else -> FluentColors.SubtleSurface
                            }
                            val chipText = when {
                                isCurrent -> Color.White
                                flagged -> FluentColors.WarningAmber
                                answered -> FluentColors.SuccessGreen
                                else -> FluentColors.TextSecondary
                            }
                            Surface(
                                onClick = {
                                    viewModel.jumpToMockIndex(idx)
                                    showNavigator = false
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = chipBg,
                                border = BorderStroke(1.dp, if (flagged) FluentColors.WarningAmber else FluentColors.SubtleBorder)
                            ) {
                                Text(
                                    text = if (flagged) "${idx + 1}*" else "${idx + 1}",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = chipText
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNavigator = false }) { Text("Đóng") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MockResultScreen(
    result: MockResultSummary,
    onSpeakQuestion: (ToeicQuestion) -> Unit = {},
    onWordTap: (String) -> Unit = {},
    onClose: () -> Unit
) {
    val score = result.estimatedScore
    var reviewFilter by remember { mutableIntStateOf(1) } // 0: Tất cả, 1: Câu sai, 2: Bỏ trống
    var expandedQuestionId by remember { mutableStateOf<String?>(null) }

    BackHandler { onClose() }

    val wrongQuestions = remember(result) {
        result.questions.filter { q ->
            val sel = result.answers[q.id]
            sel != null && sel != q.correctIndex
        }
    }
    val blankQuestions = remember(result) {
        result.questions.filter { q -> !result.answers.containsKey(q.id) }
    }
    val reviewedList = remember(result, reviewFilter) {
        when (reviewFilter) {
            1 -> wrongQuestions
            2 -> blankQuestions
            else -> result.questions
        }
    }

    Scaffold(
        containerColor = FluentColors.CanvasBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = FluentColors.CanvasBackground),
                title = { Text("Kết quả ${result.mode.titleVi}") },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Outlined.Close, contentDescription = "Đóng")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Điểm ước tính bài thi", style = MaterialTheme.typography.labelLarge, color = FluentColors.TextSecondary)
                        Text("${score.totalScore} / 990", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                        val lText = if (score.listeningScore > 0) "${score.listeningScore}/495" else "-- (Chưa thi)"
                        val rText = if (score.readingScore > 0) "${score.readingScore}/495" else "-- (Chưa thi)"
                        Text("Listening $lText · Reading $rText", fontWeight = FontWeight.SemiBold)
                        Text("Đúng ${result.correctCount}/${result.questions.size} · Sai ${wrongQuestions.size} · Bỏ trống ${blankQuestions.size} · ${score.stage.labelVi}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            items(score.partPerformances) { stat ->
                if (stat.totalAttempts > 0) {
                    FluentCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stat.part.titleVi, fontWeight = FontWeight.Medium)
                            Text("${stat.correctCount}/${stat.totalAttempts} (${stat.accuracyPercent}%)", fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Xem lại chi tiết từng câu hỏi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = reviewFilter == 1,
                            onClick = { reviewFilter = 1 },
                            label = { Text("Câu sai (${wrongQuestions.size})") }
                        )
                        FilterChip(
                            selected = reviewFilter == 2,
                            onClick = { reviewFilter = 2 },
                            label = { Text("Bỏ trống (${blankQuestions.size})") }
                        )
                        FilterChip(
                            selected = reviewFilter == 0,
                            onClick = { reviewFilter = 0 },
                            label = { Text("Tất cả (${result.questions.size})") }
                        )
                    }
                }
            }

            itemsIndexed(reviewedList, key = { _, q -> q.id }) { idx, q ->
                val sel = result.answers[q.id]
                val isCorrect = sel == q.correctIndex
                val isOpen = expandedQuestionId == q.id
                FluentCard(onClick = { expandedQuestionId = if (isOpen) null else q.id }) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                TagPill("Part ${q.part.code}")
                                TagPill(
                                    text = when {
                                        sel == null -> "Bỏ trống"
                                        isCorrect -> "Đúng"
                                        else -> "Sai"
                                    },
                                    textColor = when {
                                        isCorrect -> FluentColors.SuccessGreen
                                        else -> FluentColors.WarningAmber
                                    },
                                    bgColor = when {
                                        isCorrect -> FluentColors.SuccessTint
                                        else -> FluentColors.WarningTint
                                    }
                                )
                            }
                            Icon(
                                imageVector = if (isOpen) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = FluentColors.TextSecondary
                            )
                        }
                        Text("${idx + 1}. ${q.prompt}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)

                        AnimatedVisibility(visible = isOpen) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (q.imageAsset.isNotBlank()) {
                                    Part1AssetImage(imageAsset = q.imageAsset)
                                }
                                if (q.audioText.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Transcript: ${q.audioText}", style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary, modifier = Modifier.weight(1f))
                                        IconButton(onClick = { onSpeakQuestion(q) }) {
                                            Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "Nghe", tint = FluentColors.OneDriveBlue)
                                        }
                                    }
                                }
                                if (q.passage.isNotBlank()) {
                                    if (q.passage.trimStart().startsWith("[TABLE:")) {
                                        GraphicTableCard(rawTableText = q.passage)
                                    } else {
                                        TappablePassageText(
                                            passage = q.passage,
                                            evidence = q.evidence,
                                            highlightEvidence = true,
                                            onWordTap = onWordTap
                                        )
                                    }
                                }
                                val chosenTxt = sel?.let { q.options.getOrNull(it) } ?: "(Chưa trả lời)"
                                val rightTxt = q.options.getOrNull(q.correctIndex) ?: ""
                                Surface(shape = RoundedCornerShape(10.dp), color = FluentColors.SubtleSurface, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Bạn chọn: $chosenTxt", style = MaterialTheme.typography.bodySmall, color = if (isCorrect) FluentColors.SuccessGreen else FluentColors.WarningAmber)
                                        Text("Đáp án đúng: $rightTxt", style = MaterialTheme.typography.bodySmall, color = FluentColors.SuccessGreen, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                Text(q.explanationVi, style = MaterialTheme.typography.bodySmall, color = FluentColors.TextPrimary)
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onClose,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                ) {
                    Text("Về Dashboard cập nhật lộ trình")
                }
            }
        }
    }
}

@Composable
fun TapWordLookupDialog(
    lookup: TappedWordLookupState,
    onSpeak: (String) -> Unit,
    onSaveToFsrs: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(lookup.word?.lemma ?: lookup.query, fontWeight = FontWeight.Bold)
                IconButton(onClick = { onSpeak(lookup.word?.lemma ?: lookup.query) }) {
                    Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "Nghe", tint = FluentColors.OneDriveBlue)
                }
            }
        },
        text = {
            if (lookup.word == null) {
                Text("Chưa tìm thấy '${lookup.query}' trong từ điển offline 5.000 từ.")
            } else {
                val w = lookup.word
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (w.imagePath.isNotBlank()) {
                        com.englishlearning.app.ui.WordIllustration(
                            imagePath = w.imagePath,
                            contentDescription = w.lemma,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp),
                            cornerRadiusDp = 10
                        )
                    }
                    val ipaLine = buildString {
                        if (w.ipaUs.isNotBlank()) append("US ${w.ipaUs}")
                        if (w.ipaUk.isNotBlank() && w.ipaUk != w.ipaUs) {
                            if (isNotEmpty()) append(" · ")
                            append("UK ${w.ipaUk}")
                        }
                        if (isEmpty()) append("—")
                        append(" · ${w.pos} · ${w.cefrLevel}")
                    }
                    Text(ipaLine, color = FluentColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
                    Text(w.viMeaning, fontWeight = FontWeight.SemiBold, color = FluentColors.OneDriveBlueDark)
                    if (w.enMeaning.isNotBlank()) {
                        Text(w.enMeaning, style = MaterialTheme.typography.bodySmall)
                    }
                    if (w.exampleEn.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = FluentColors.SubtleSurface
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("VD: ${w.exampleEn}", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextPrimary)
                                if (w.exampleVi.isNotBlank()) {
                                    Text(w.exampleVi, style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                }
                            }
                        }
                    }

                    if (lookup.wordFamily.isNotEmpty()) {
                        Text("Gia đình từ (Word Family · chạm để nghe):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = FluentColors.TextPrimary)
                        lookup.wordFamily.take(6).forEach { (form, pos) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSpeak(form) }
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (pos.isNotBlank()) "• $form ($pos)" else "• $form",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FluentColors.OneDriveBlueDark
                                )
                                Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "Nghe", tint = FluentColors.OneDriveBlue, modifier = Modifier.size(15.dp))
                            }
                        }
                    }

                    if (lookup.relatedCollocations.isNotEmpty()) {
                        Text("Collocations liên quan (chạm để nghe):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = FluentColors.TextPrimary)
                        lookup.relatedCollocations.forEach { col ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSpeak(col.phrase) }
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("• ${col.phrase}: ${col.viMeaning}", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary, modifier = Modifier.weight(1f))
                                Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "Nghe", tint = FluentColors.OneDriveBlue, modifier = Modifier.size(15.dp))
                            }
                        }
                    }

                    if (lookup.relatedParaphrases.isNotEmpty()) {
                        Text("Từ đồng nghĩa / Paraphrase:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = FluentColors.TextPrimary)
                        lookup.relatedParaphrases.forEach { p ->
                            Text("• ${p.termA} ↔ ${p.termB}", style = MaterialTheme.typography.labelSmall, color = FluentColors.SuccessGreen)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (lookup.word != null) {
                Button(
                    onClick = onSaveToFsrs,
                    enabled = !lookup.savedToFsrs,
                    colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                ) {
                    Icon(if (lookup.savedToFsrs) Icons.Outlined.CheckCircle else Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(if (lookup.savedToFsrs) "Đã lưu FSRS" else "Lưu vào FSRS")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Đóng") }
        }
    )
}

@Composable
fun RoadmapDialog(
    currentStage: RoadmapStage,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lộ trình 4 Giai đoạn đạt 900 TOEIC") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RoadmapStage.entries.forEach { stage ->
                    val isCurrent = stage == currentStage
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isCurrent) FluentColors.OneDriveBlueTint else FluentColors.SubtleSurface,
                        border = BorderStroke(1.dp, if (isCurrent) FluentColors.OneDriveBlue else FluentColors.SubtleBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(stage.labelVi, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                if (isCurrent) TagPill("Hiện tại")
                            }
                            Text(stage.scoreRange, style = MaterialTheme.typography.labelSmall, color = FluentColors.OneDriveBlueDark)
                            Text(stage.summary, style = MaterialTheme.typography.bodySmall)
                            Text("Tiêu chí vượt cấp: ${stage.graduationCriteria}", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Đóng") }
        }
    )
}

@Composable
fun CreditsLicensesDialog(
    attributions: List<LicenseAttribution>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nguồn Dữ liệu & Giấy phép") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Ứng dụng sử dụng câu hỏi mô phỏng tự biên soạn và dữ liệu mở hợp lệ; không sử dụng đề thi bản quyền của ETS.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
                HorizontalDivider(color = FluentColors.Divider)
                attributions.forEach { attr ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${attr.sourceName} (${attr.licenseIdentifier})", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                        Text(attr.attributionText, style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Đóng") }
        }
    )
}

@Composable
fun AppUpdateDialog(
    currentVersionLabel: String,
    updateInfo: AppUpdateInfo,
    isDownloading: Boolean,
    downloadProgress: Int,
    downloadedApkPath: String?,
    errorMessage: String?,
    canInstallPackages: Boolean,
    onDownload: () -> Unit,
    onInstallOrGrantPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    val hasDownloaded = !downloadedApkPath.isNullOrBlank()
    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        title = {
            Text("Có bản cập nhật mới v${updateInfo.versionName}", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Phiên bản hiện tại: $currentVersionLabel → Mới: v${updateInfo.versionName} (${updateInfo.versionCode})",
                    style = MaterialTheme.typography.bodySmall,
                    color = FluentColors.OneDriveBlueDark
                )
                if (updateInfo.releaseNotes.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(10.dp), color = FluentColors.SubtleSurface) {
                        Text(
                            text = updateInfo.releaseNotes,
                            modifier = Modifier.padding(10.dp),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Text(
                    "Cài đặt cập nhật sẽ ghi đè ứng dụng và giữ nguyên toàn bộ từ vựng FSRS, điểm thi và sổ lỗi của bạn.",
                    style = MaterialTheme.typography.labelSmall,
                    color = FluentColors.TextSecondary
                )
                if (isDownloading) {
                    LinearProgressIndicator(
                        progress = { downloadProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = FluentColors.OneDriveBlue
                    )
                    Text("Đang tải gói APK... $downloadProgress%", style = MaterialTheme.typography.labelSmall)
                }
                if (hasDownloaded && !canInstallPackages) {
                    Text(
                        "Android yêu cầu cấp quyền 'Cài đặt ứng dụng không rõ nguồn gốc' cho TOEIC 990 trước khi cài bản cập nhật.",
                        style = MaterialTheme.typography.labelSmall,
                        color = FluentColors.WarningAmber
                    )
                }
                if (!errorMessage.isNullOrBlank()) {
                    Text(errorMessage, style = MaterialTheme.typography.labelSmall, color = FluentColors.WarningAmber)
                }
            }
        },
        confirmButton = {
            if (hasDownloaded) {
                Button(
                    onClick = onInstallOrGrantPermission,
                    colors = ButtonDefaults.buttonColors(containerColor = FluentColors.SuccessGreen)
                ) {
                    Text(if (canInstallPackages) "Cài đặt ngay" else "Cấp quyền & Cài đặt")
                }
            } else {
                Button(
                    onClick = onDownload,
                    enabled = !isDownloading,
                    colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                ) {
                    Text(if (isDownloading) "Đang tải..." else "Tải & Cập nhật")
                }
            }
        },
        dismissButton = {
            if (!isDownloading) {
                TextButton(onClick = onDismiss) { Text("Để sau") }
            }
        }
    )
}

@Composable
fun GrammarStudyDialog(
    guide: GrammarGuide,
    onPracticeNow: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(guide.title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TagPill(guide.level)
                    TagPill(guide.parts, textColor = FluentColors.TextSecondary, bgColor = FluentColors.SubtleSurface)
                }
                Text(guide.summary, style = MaterialTheme.typography.bodySmall)
                Surface(shape = RoundedCornerShape(10.dp), color = FluentColors.OneDriveBlueTint) {
                    Text(
                        text = "Công thức: ${guide.formula}",
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = FluentColors.OneDriveBlueDark
                    )
                }
                Surface(shape = RoundedCornerShape(10.dp), color = FluentColors.SubtleSurface) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(guide.exampleEn, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        Text(guide.exampleVi, style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                    }
                }
                Text("Bẫy cần tránh: ${guide.pitfall}", style = MaterialTheme.typography.labelSmall, color = FluentColors.WarningAmber)
            }
        },
        confirmButton = {
            Button(
                onClick = onPracticeNow,
                colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
            ) {
                Text("Luyện ngay câu dạng này")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Đóng") }
        }
    )
}

@Composable
fun TacticalCardsDialog(
    cards: List<TacticalCard>,
    categoryFilter: String? = null,
    onDismiss: () -> Unit
) {
    val shownCards = remember(cards, categoryFilter) {
        if (categoryFilter.isNullOrBlank()) cards
        else cards.filter { c ->
            c.category.contains(categoryFilter, ignoreCase = true) ||
                c.title.contains(categoryFilter, ignoreCase = true)
        }.ifEmpty { cards }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (categoryFilter.isNullOrBlank()) "Chiến thuật & Từ dễ nhầm (900+)"
                else "Chiến thuật · $categoryFilter"
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                shownCards.forEach { card ->
                    Surface(shape = RoundedCornerShape(10.dp), color = FluentColors.SubtleSurface) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            TagPill(card.category)
                            Text(card.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text(card.ruleVi, style = MaterialTheme.typography.bodySmall)
                            Text("VD: ${card.exampleEn}", style = MaterialTheme.typography.labelSmall, color = FluentColors.OneDriveBlueDark)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Đóng") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MicroLessonRunnerScreen(
    state: ActiveMicroLessonState,
    onSpeak: (String) -> Unit,
    onSelectOption: (Int) -> Unit,
    onSubmitBlank: (String) -> Unit,
    onNext: () -> Unit,
    onCheckPronunciation: () -> Unit,
    onCheckWriting: () -> Unit,
    onClose: () -> Unit
) {
    var blankInput by remember(state.currentIndex) { mutableStateOf("") }
    BackHandler { onClose() }
    Scaffold(
        containerColor = FluentColors.CanvasBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = FluentColors.CanvasBackground),
                title = { Text(state.lesson.title, style = MaterialTheme.typography.titleMedium, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Outlined.Close, contentDescription = "Đóng")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (state.finished) {
                FluentCard {
                    Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Hoàn thành bài học!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = FluentColors.SuccessGreen)
                        Text("Bạn trả lời đúng ${state.correctCount}/${state.exercises.size} câu (+15 XP).")
                        HorizontalDivider(color = FluentColors.Divider)
                        var showExtraLessonChecks by remember { mutableStateOf(false) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showExtraLessonChecks = !showExtraLessonChecks }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Kiểm tra thêm (Phát âm · Viết)",
                                style = MaterialTheme.typography.labelLarge,
                                color = FluentColors.OneDriveBlueDark
                            )
                            Icon(
                                imageVector = if (showExtraLessonChecks) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = FluentColors.OneDriveBlueDark
                            )
                        }
                        AnimatedVisibility(visible = showExtraLessonChecks) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onCheckPronunciation,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("Kiểm tra Phát âm", style = MaterialTheme.typography.labelMedium) }
                                OutlinedButton(
                                    onClick = onCheckWriting,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("Kiểm tra Viết", style = MaterialTheme.typography.labelMedium) }
                            }
                        }
                        Button(
                            onClick = onClose,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                        ) { Text("Quay lại Sơ đồ cây") }
                    }
                }
            } else {
                val ex = state.exercises.getOrNull(state.currentIndex)
                if (ex == null) {
                    Text("Chưa có bài tập cho bài học này.")
                    Button(onClick = onClose) { Text("Quay lại") }
                } else {
                    LinearProgressIndicator(
                        progress = { (state.currentIndex + 1).toFloat() / state.exercises.size.coerceAtLeast(1) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = FluentColors.OneDriveBlue,
                        trackColor = FluentColors.OneDriveBlueIndicator
                    )
                    Text("Câu ${state.currentIndex + 1}/${state.exercises.size}", style = MaterialTheme.typography.labelLarge, color = FluentColors.TextSecondary)
                    FluentCard {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(ex.question, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                val audio = ex.audioText
                                if (!audio.isNullOrBlank()) {
                                    IconButton(onClick = { onSpeak(audio) }) {
                                        Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "Nghe", tint = FluentColors.OneDriveBlue)
                                    }
                                }
                            }
                            if (ex.options.isNotEmpty()) {
                                val answered = state.lastAnswerCorrect != null
                                ex.options.forEachIndexed { idx, opt ->
                                    val isRight = idx == ex.correctIndex
                                    val isPicked = idx == state.selectedOptionIndex
                                    val borderCol = when {
                                        !answered -> FluentColors.SubtleBorder
                                        isRight -> FluentColors.SuccessGreen
                                        isPicked -> FluentColors.WarningAmber
                                        else -> FluentColors.SubtleBorder
                                    }
                                    val bgCol = when {
                                        !answered -> FluentColors.SurfaceCard
                                        isRight -> FluentColors.SuccessTint
                                        isPicked -> FluentColors.WarningTint
                                        else -> FluentColors.SurfaceCard
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = !answered) { onSelectOption(idx) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = bgCol,
                                        border = BorderStroke(1.dp, borderCol)
                                    ) {
                                        Text(
                                            text = opt,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            color = FluentColors.TextPrimary
                                        )
                                    }
                                }
                            } else {
                                OutlinedTextField(
                                    value = blankInput,
                                    onValueChange = { blankInput = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Nhập từ còn thiếu") }
                                )
                                Button(
                                    onClick = { onSubmitBlank(blankInput) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                                ) { Text("Kiểm tra") }
                            }
                            state.lastAnswerCorrect?.let { correct ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (correct) FluentColors.SuccessTint else FluentColors.WarningTint,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (correct) "Chính xác!" else "Chưa đúng, hãy xem lại nhé!",
                                        modifier = Modifier.padding(12.dp),
                                        color = if (correct) FluentColors.SuccessGreen else FluentColors.WarningAmber,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Button(
                                    onClick = onNext,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                                ) {
                                    Text(if (state.currentIndex + 1 >= state.exercises.size) "Hoàn thành" else "Câu tiếp theo")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SectionCheckRunnerScreen(
    state: SectionCheckState,
    viewModel: ToeicViewModel
) {
    val item = state.items.getOrNull(state.currentIndex)
    BackHandler { viewModel.closeSectionCheck() }

    val sttLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                .orEmpty()
            if (spoken.isNotBlank()) {
                viewModel.evaluateSectionCheckPronunciation(spoken)
            }
        }
    }

    Scaffold(
        containerColor = FluentColors.CanvasBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = FluentColors.CanvasBackground),
                title = { Text(state.title, style = MaterialTheme.typography.titleMedium, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.closeSectionCheck() }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Đóng")
                    }
                }
            )
        }
    ) { padding ->
        if (state.finished || item == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                FluentCard {
                    Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val passed = state.gatePassed != false
                        Text(
                            text = when (state.gatePassed) {
                                true -> "Mở khóa Thành công!"
                                false -> "Chưa đạt điều kiện mở khóa"
                                null -> "Hoàn thành Kiểm tra!"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (passed) FluentColors.SuccessGreen else FluentColors.WarningAmber
                        )
                        val pct = if (state.items.isEmpty()) 0 else (state.passedCount * 100) / state.items.size
                        Text(
                            text = "Bạn đạt ${state.passedCount}/${state.items.size} câu ($pct%)." +
                                if (state.gateResultNote.isNotBlank()) "\n${state.gateResultNote}" else "",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (state.gatePassed == false) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.closeSectionCheck()
                                    viewModel.openMistakeNotebook()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Vào Sổ lỗi ôn & mở khóa ngay") }
                        }
                        Button(
                            onClick = { viewModel.closeSectionCheck() },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                        ) { Text("Xong") }
                    }
                }
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LinearProgressIndicator(
                progress = { (state.currentIndex + 1).toFloat() / state.items.size.coerceAtLeast(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = FluentColors.OneDriveBlue,
                trackColor = FluentColors.OneDriveBlueIndicator
            )

            if (state.gateTargetId != null) {
                FluentCard(
                    containerColor = FluentColors.OneDriveBlueTint,
                    borderColor = FluentColors.OneDriveBlue.copy(alpha = 0.25f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LottieFxBadge(
                            assetName = "lottie_trophy.json",
                            modifier = Modifier.size(38.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "Cổng Thử thách 4 Kỹ năng",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = FluentColors.OneDriveBlueDark
                            )
                            Text(
                                "Đạt Điểm Tổng hợp >= 75% (Chính xác, Bao phủ & Tốc độ) để mở khóa và nhận thưởng Xu.",
                                style = MaterialTheme.typography.labelSmall,
                                color = FluentColors.TextSecondary
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TagPill("Mục ${state.currentIndex + 1}/${state.items.size}")
                TagPill(item.badge)
            }

            FluentCard {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(item.promptTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (item.ipaHint.isNotBlank()) {
                                Text(item.ipaHint, style = MaterialTheme.typography.bodySmall, color = FluentColors.OneDriveBlueDark)
                            }
                            if (item.subtitleHint.isNotBlank()) {
                                Text(item.subtitleHint, style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary)
                            }
                        }
                        if (item.audioText.isNotBlank()) {
                            Surface(shape = CircleShape, color = FluentColors.OneDriveBlueTint) {
                                IconButton(onClick = { viewModel.speak(item.audioText) }) {
                                    Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "Nghe", tint = FluentColors.OneDriveBlue)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = FluentColors.Divider)

                    when (item.type) {
                        SectionCheckType.MEANING_MCQ -> {
                            val answered = state.selectedOption != null
                            item.options.forEachIndexed { idx, opt ->
                                val isSel = state.selectedOption == idx
                                val isCorrect = idx == item.correctOptionIndex
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !answered) { viewModel.selectSectionCheckMcq(idx) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = when {
                                        !answered -> FluentColors.SurfaceCard
                                        isCorrect -> FluentColors.SuccessTint
                                        isSel -> FluentColors.WarningTint
                                        else -> FluentColors.SurfaceCard
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            !answered -> FluentColors.SubtleBorder
                                            isCorrect -> FluentColors.SuccessGreen
                                            isSel -> FluentColors.WarningAmber
                                            else -> FluentColors.SubtleBorder
                                        }
                                    )
                                ) {
                                    Text(opt, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            if (answered) {
                                val ok = state.selectedOption == item.correctOptionIndex
                                Text(
                                    text = if (ok) "Chính xác!" else "Chưa đúng · Đáp án: ${item.expectedText}",
                                    fontWeight = FontWeight.Bold,
                                    color = if (ok) FluentColors.SuccessGreen else FluentColors.WarningAmber
                                )
                                Button(
                                    onClick = { viewModel.nextSectionCheckItem() },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                                ) { Text(if (state.currentIndex + 1 >= state.items.size) "Hoàn thành" else "Tiếp theo") }
                            }
                        }

                        SectionCheckType.WRITING_SPELLING -> {
                            OutlinedTextField(
                                value = state.writingInput,
                                onValueChange = { viewModel.updateSectionCheckWriting(it) },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = state.writingPassed == null,
                                label = { Text("Gõ câu trả lời tiếng Anh") },
                                singleLine = true
                            )
                            if (state.writingPassed == null) {
                                Button(
                                    onClick = { viewModel.submitSectionCheckWriting() },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                                ) { Text("Kiểm tra viết") }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (state.writingPassed) FluentColors.SuccessTint else FluentColors.WarningTint
                                ) {
                                    Text(
                                        text = if (state.writingPassed) "Chính xác tuyệt đối! (${item.expectedText})"
                                        else "Chưa khớp. Đáp án đúng là: ${item.expectedText}",
                                        modifier = Modifier.padding(12.dp),
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (state.writingPassed) FluentColors.SuccessGreen else FluentColors.WarningAmber
                                    )
                                }
                                Button(
                                    onClick = { viewModel.nextSectionCheckItem() },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                                ) { Text(if (state.currentIndex + 1 >= state.items.size) "Hoàn thành" else "Tiếp theo") }
                            }
                        }

                        SectionCheckType.PRONUNCIATION -> {
                            var manualSpeech by remember(state.currentIndex) { mutableStateOf("") }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toLanguageTag())
                                            putExtra(RecognizerIntent.EXTRA_PROMPT, item.expectedText)
                                        }
                                        try {
                                            sttLauncher.launch(intent)
                                        } catch (_: Exception) {
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                                ) {
                                    Icon(Icons.Outlined.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Nói để chấm (Micro)")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.evaluateSectionCheckPronunciation(manualSpeech) },
                                    shape = RoundedCornerShape(10.dp)
                                ) { Text("Chấm") }
                            }
                            OutlinedTextField(
                                value = manualSpeech,
                                onValueChange = { manualSpeech = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Hoặc nhập kết quả nhận diện giọng nói") },
                                singleLine = true
                            )
                            state.pronunciationResult?.let { match ->
                                Text(
                                    text = "Độ chuẩn phát âm: ${match.accuracyPercent}% (${if (match.passed) "Đạt" else "Thử đọc lại"})",
                                    fontWeight = FontWeight.Bold,
                                    color = if (match.passed) FluentColors.SuccessGreen else FluentColors.WarningAmber
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    match.origWords.forEachIndexed { idx, w ->
                                        val ok = match.origMatched.getOrElse(idx) { false }
                                        TagPill(
                                            text = w,
                                            textColor = if (ok) FluentColors.SuccessGreen else FluentColors.WarningAmber,
                                            bgColor = if (ok) FluentColors.SuccessTint else FluentColors.WarningTint
                                        )
                                    }
                                }
                            }
                            Button(
                                onClick = { viewModel.nextSectionCheckItem() },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                            ) { Text(if (state.currentIndex + 1 >= state.items.size) "Hoàn thành" else "Tiếp theo") }
                        }
                    }
                }
            }
        }
    }
}
