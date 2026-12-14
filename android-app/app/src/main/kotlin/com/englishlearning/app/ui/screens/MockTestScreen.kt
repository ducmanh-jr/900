package com.englishlearning.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.englishlearning.app.ui.FluentCard
import com.englishlearning.app.ui.TagPill
import com.englishlearning.app.ui.ToeicUiState
import com.englishlearning.app.ui.ToeicViewModel
import com.englishlearning.app.ui.TreeConnectorRow
import com.englishlearning.app.ui.VocabCheckMode
import com.englishlearning.app.ui.theme.FluentColors
import com.englishlearning.core.model.MockTestMode
import com.englishlearning.core.model.MockTestSessionRecord
import com.englishlearning.core.model.ToeicTopic
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MockTestScreen(
    uiState: ToeicUiState,
    activeSession: MockTestSessionRecord?,
    completedSessions: List<MockTestSessionRecord>,
    viewModel: ToeicViewModel
) {
    // 0: Kiểm tra kiến thức vừa học, 1: Phòng thi thử TOEIC
    var selectedSection by rememberSaveable { mutableIntStateOf(0) }
    var showSkillModes by remember { mutableStateOf(false) }
    var showVocabPairsBranch by remember { mutableStateOf(false) }
    var expandedExamModeCode by remember {
        mutableStateOf<String?>(
            if (completedSessions.isEmpty()) MockTestMode.DIAGNOSTIC_28.code else null
        )
    }
    var showHistory by remember { mutableStateOf(false) }

    val activeBranchWords = remember(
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

    val activeBranchLabel = remember(
        uiState.selectedTopic,
        uiState.selectedCefrFilter,
        uiState.selectedPosFilter
    ) {
        buildString {
            append(
                if (uiState.selectedTopic == ToeicTopic.ALL) "Toàn bộ từ vựng"
                else "Chủ đề ${uiState.selectedTopic.labelVi}"
            )
            uiState.selectedCefrFilter?.let { append(" · $it") }
            uiState.selectedPosFilter?.let { append(" · ${it.uppercase()}") }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (activeSession != null) {
                    item {
                        ActiveExamResumeBanner(
                            session = activeSession,
                            onResume = { viewModel.resumeActiveMock() },
                            onDiscard = { viewModel.discardActiveMock() }
                        )
                    }
                }

                if (selectedSection == 0) {
            item {
                FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                    Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            TagPill(
                                text = "Kiểm tra Từ vựng đang học",
                                textColor = FluentColors.OneDriveBlueDark,
                                bgColor = FluentColors.OneDriveBlueIndicator
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = activeBranchLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = FluentColors.TextPrimary
                            )
                            Text(
                                text = "${activeBranchWords.size} từ trong nhánh hiện tại · Tách biệt hoàn toàn khỏi màn hình Học",
                                style = MaterialTheme.typography.bodySmall,
                                color = FluentColors.TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { viewModel.startVocabSectionCheck(VocabCheckMode.MIXED) },
                        enabled = activeBranchWords.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Outlined.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Kiểm tra Tổng hợp (Nghĩa · Viết · Phát âm)")
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showSkillModes = !showSkillModes }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Chọn riêng từng kỹ năng (Nghĩa, Viết, Phát âm)",
                            style = MaterialTheme.typography.labelLarge,
                            color = FluentColors.OneDriveBlueDark
                        )
                        Icon(
                            imageVector = if (showSkillModes) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = FluentColors.OneDriveBlueDark
                        )
                    }

                    AnimatedVisibility(visible = showSkillModes) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            SkillCheckRow(
                                icon = Icons.AutoMirrored.Outlined.MenuBook,
                                title = "Trắc nghiệm Nghĩa EN ↔ VI",
                                subtitle = "Đo khả năng nhận diện nghĩa theo ngữ cảnh TOEIC",
                                enabled = activeBranchWords.isNotEmpty(),
                                onClick = { viewModel.startVocabSectionCheck(VocabCheckMode.MEANING) }
                            )
                            SkillCheckRow(
                                icon = Icons.Outlined.Spellcheck,
                                title = "Kiểm tra Viết chính tả (Spelling)",
                                subtitle = "Nghe/đọc gợi ý và tự gõ lại đúng chính tả từ vựng",
                                enabled = activeBranchWords.isNotEmpty(),
                                onClick = { viewModel.startVocabSectionCheck(VocabCheckMode.WRITING) }
                            )
                            SkillCheckRow(
                                icon = Icons.Outlined.Mic,
                                title = "Kiểm tra Phát âm (STT)",
                                subtitle = "Đọc to từ vựng để kiểm tra độ chuẩn âm tiết",
                                enabled = activeBranchWords.isNotEmpty(),
                                onClick = { viewModel.startVocabSectionCheck(VocabCheckMode.PRONUNCIATION) }
                            )
                        }
                    }
                    }
                }
            }

            item {
                FluentCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showVocabPairsBranch = !showVocabPairsBranch },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Kiểm tra Paraphrasing & Collocations",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = FluentColors.TextPrimary
                            )
                            Text(
                                text = "Chạm để mở kiểm tra cụm đồng nghĩa và kết hợp từ",
                                style = MaterialTheme.typography.bodySmall,
                                color = FluentColors.TextSecondary
                            )
                        }
                        Icon(
                            imageVector = if (showVocabPairsBranch) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = FluentColors.TextSecondary
                        )
                    }

                    AnimatedVisibility(visible = showVocabPairsBranch) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            TreeConnectorRow(
                                lineColor = FluentColors.OneDriveBlue,
                                isLast = false,
                                isGroupHeader = false
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = FluentColors.SubtleSurface,
                                    border = BorderStroke(1.dp, FluentColors.SubtleBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Paraphrasing (${uiState.paraphrases.size} cặp)",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Chọn cụm từ đồng nghĩa hay bẫy Part 3/4/7",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = FluentColors.TextSecondary
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.startParaphraseCheck() },
                                            enabled = uiState.paraphrases.isNotEmpty(),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Kiểm tra")
                                        }
                                    }
                                }
                            }

                            TreeConnectorRow(
                                lineColor = FluentColors.SuccessGreen,
                                isLast = true,
                                isGroupHeader = false
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = FluentColors.SubtleSurface,
                                    border = BorderStroke(1.dp, FluentColors.SubtleBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Collocations (${uiState.collocations.size} cụm)",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Kiểm tra kết hợp từ tự nhiên trong Part 5 & 6",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = FluentColors.TextSecondary
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.startCollocationCheck() },
                                            enabled = uiState.collocations.isNotEmpty(),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Kiểm tra")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            }
        } else {
            item {
                FluentCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Phòng Thi thử TOEIC",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = FluentColors.TextPrimary
                    )
                    Text(
                        text = "Chọn 1 bài thi để mở thông tin chi tiết và bắt đầu tính giờ.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FluentColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    val modes = MockTestMode.entries
                    modes.forEachIndexed { index, mode ->
                        val isExpanded = expandedExamModeCode == mode.code
                        TreeConnectorRow(
                            lineColor = if (mode == MockTestMode.FULL_MOCK_200) {
                                FluentColors.OneDriveBlue
                            } else {
                                FluentColors.OneDriveBlueDark
                            },
                            isLast = index == modes.lastIndex,
                            isGroupHeader = false
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isExpanded) FluentColors.OneDriveBlueTint else FluentColors.SubtleSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isExpanded) FluentColors.OneDriveBlue else FluentColors.SubtleBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expandedExamModeCode = if (isExpanded) null else mode.code
                                    }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = mode.titleVi,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = FluentColors.TextPrimary
                                            )
                                            Text(
                                                text = "${mode.questionCount} câu · ${mode.durationSeconds / 60} phút",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = FluentColors.TextSecondary
                                            )
                                        }
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                            contentDescription = null,
                                            tint = FluentColors.TextSecondary
                                        )
                                    }

                                    AnimatedVisibility(visible = isExpanded) {
                                        Column(modifier = Modifier.padding(top = 10.dp)) {
                                            HorizontalDivider(color = FluentColors.Divider)
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = examModeDescription(mode),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = FluentColors.TextSecondary
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Button(
                                                onClick = { viewModel.startMockTest(mode) },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(
                                                    Icons.Outlined.PlayArrow,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.size(6.dp))
                                                Text("Bắt đầu thi")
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

            item {
                FluentCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showHistory = !showHistory },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Outlined.History,
                                contentDescription = null,
                                tint = FluentColors.OneDriveBlueDark
                            )
                            Column {
                                Text(
                                    text = "Lịch sử thi & Điểm ước tính (${completedSessions.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Chạm để xem kết quả các lần làm bài trước",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FluentColors.TextSecondary
                                )
                            }
                        }
                        Icon(
                            imageVector = if (showHistory) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = FluentColors.TextSecondary
                        )
                    }

                    AnimatedVisibility(visible = showHistory) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.startMockMistakeReplay() },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Thi lại Toàn bộ Câu Sai (Mistake Replay)")
                            }
                            if (completedSessions.size >= 2) {
                                val chronological = completedSessions.reversed().takeLast(10)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = FluentColors.SubtleSurface,
                                    border = BorderStroke(1.dp, FluentColors.SubtleBorder)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Biểu đồ Tiến bộ Điểm (${chronological.size} lần gần nhất)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                                        val lineColor = FluentColors.OneDriveBlue
                                        val dotColor = FluentColors.SuccessGreen
                                        Canvas(modifier = Modifier.fillMaxWidth().height(84.dp)) {
                                            val pts = chronological.mapIndexed { idx, s ->
                                                val x = if (chronological.size == 1) size.width / 2f else (idx.toFloat() / (chronological.size - 1)) * (size.width - 24f) + 12f
                                                val y = size.height - ((s.estimatedTotal.toFloat() / 990f).coerceIn(0f, 1f) * (size.height - 20f)) - 10f
                                                Offset(x, y)
                                            }
                                            for (i in 0 until pts.lastIndex) {
                                                drawLine(lineColor, pts[i], pts[i + 1], strokeWidth = 5f)
                                            }
                                            pts.forEach { pt ->
                                                drawCircle(dotColor, radius = 8f, center = pt)
                                            }
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Đầu: ${chronological.first().estimatedTotal}", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                            Text("Mới nhất: ${chronological.last().estimatedTotal}/990", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                                        }
                                    }
                                }
                            }
                            if (completedSessions.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = FluentColors.OneDriveBlueTint,
                                        modifier = Modifier.size(56.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Outlined.Quiz,
                                                contentDescription = null,
                                                tint = FluentColors.OneDriveBlue,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Chưa có bài thi nào hoàn thành. Hãy thử bài Diagnostic 28 câu để xác định trình độ đầu vào.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = FluentColors.TextSecondary
                                    )
                                    Button(
                                        onClick = { viewModel.startMockTest(MockTestMode.DIAGNOSTIC_28) },
                                        colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Bắt đầu Đo trình độ (28 câu)", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            } else {
                                completedSessions.forEach { session ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = FluentColors.SubtleSurface,
                                        border = BorderStroke(1.dp, FluentColors.SubtleBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { viewModel.openCompletedMockReview(session) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = session.mode.titleVi,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = "Nghe ${session.estimatedListening} · Đọc ${session.estimatedReading} · ${formatExamDate(session.completedAtMs ?: session.startedAtMs)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = FluentColors.TextSecondary
                                                )
                                                Text(
                                                    text = "Chạm để xem lại chi tiết từng câu",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = FluentColors.OneDriveBlueDark
                                                )
                                            }
                                            TagPill(
                                                text = "${session.estimatedTotal}/990",
                                                textColor = FluentColors.OneDriveBlueDark,
                                                bgColor = FluentColors.OneDriveBlueIndicator
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "Lưu ý: Điểm là ước tính luyện tập nội bộ, không phải quy đổi chính thức của ETS.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FluentColors.TextSecondary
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

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            FilterChip(
                selected = selectedSection == 0,
                onClick = { selectedSection = 0 },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.AssignmentTurnedIn,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Kiểm tra kiến thức") }
            )
            FilterChip(
                selected = selectedSection == 1,
                onClick = { selectedSection = 1 },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Quiz,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Thi thử TOEIC (${MockTestMode.entries.size})") }
            )
        }
    }
}

@Composable
private fun ActiveExamResumeBanner(
    session: MockTestSessionRecord,
    onResume: () -> Unit,
    onDiscard: () -> Unit
) {
    FluentCard(containerColor = FluentColors.WarningTint) {
        Column(modifier = Modifier.padding(14.dp)) {
        Text(
            text = "Bạn có bài thi đang làm dở",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = FluentColors.WarningAmber
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${session.mode.titleVi} · Đã trả lời ${session.answers.size}/${session.questionIds.size} câu",
            style = MaterialTheme.typography.bodySmall,
            color = FluentColors.TextPrimary
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onResume,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FluentColors.WarningAmber)
            ) {
                Text("Tiếp tục làm")
            }
            TextButton(onClick = onDiscard) {
                Text("Hủy bài", color = FluentColors.TextSecondary)
            }
        }
        }
    }
}

@Composable
private fun SkillCheckRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = FluentColors.CanvasBackground,
        border = BorderStroke(1.dp, FluentColors.SubtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = FluentColors.OneDriveBlueDark,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = FluentColors.TextPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = FluentColors.TextSecondary
                    )
                }
            }
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    Icons.Outlined.EditNote,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.size(4.dp))
                Text("Làm")
            }
        }
    }
}

private fun examModeDescription(mode: MockTestMode): String = when (mode) {
    MockTestMode.DIAGNOSTIC_28 ->
        "Bài đánh giá nhanh 28 câu trải đều cả 7 Part TOEIC để xác định điểm yếu theo Part và lập lộ trình cá nhân hóa."
    MockTestMode.MINI_READING_50 ->
        "Luyện tốc độ và độ bền cho Part 5–6–7 với đồng hồ đếm ngược 38 phút chuẩn áp lực phòng thi."
    MockTestMode.FULL_MOCK_200 ->
        "Đề mô phỏng đầy đủ 200 câu (100 Listening + 100 Reading) trong 120 phút để kiểm tra sức bền hướng tới mốc 900+."
}

private fun formatExamDate(epochMs: Long): String {
    val fmt = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
    return fmt.format(Date(epochMs))
}
