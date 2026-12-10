package com.englishlearning.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.englishlearning.app.ui.FluentCard
import com.englishlearning.app.ui.Part1AssetImage
import com.englishlearning.app.ui.TagPill
import com.englishlearning.app.ui.TappablePassageText
import com.englishlearning.app.ui.ToeicUiState
import com.englishlearning.app.ui.ToeicViewModel
import com.englishlearning.app.ui.theme.FluentColors
import com.englishlearning.core.model.ErrorCategory
import com.englishlearning.core.model.MistakeRecord

@Composable
fun MistakeNotebookScreen(
    uiState: ToeicUiState,
    mistakes: List<MistakeRecord>,
    viewModel: ToeicViewModel
) {
    val selectedCategory = uiState.selectedMistakeFilter
    var showResolved by remember { mutableStateOf(false) }

    val filtered = remember(mistakes, selectedCategory, showResolved) {
        mistakes.filter { m ->
            (showResolved || !m.resolved) && (selectedCategory == null || m.errorCategory == selectedCategory)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FluentCard(containerColor = FluentColors.WarningTint, borderColor = FluentColors.WarningAmber.copy(alpha = 0.25f)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = FluentColors.WarningAmber)
                        Text("Sổ lỗi phân tích 6 nguyên nhân", fontWeight = FontWeight.Bold, color = FluentColors.WarningAmber)
                    }
                    Text(
                        "Đừng chỉ xem lại đáp án đúng — hãy gắn đúng nguyên nhân sai để hệ thống cá nhân hóa lộ trình đạt 900 TOEIC.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FluentColors.TextPrimary
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { viewModel.selectMistakeFilter(null) },
                    label = { Text("Tất cả (${mistakes.count { showResolved || !it.resolved }})") }
                )
                ErrorCategory.entries.forEach { cat ->
                    val count = mistakes.count { (showResolved || !it.resolved) && it.errorCategory == cat }
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { viewModel.selectMistakeFilter(cat) },
                        label = { Text("${cat.labelVi} ($count)") }
                    )
                }
                FilterChip(
                    selected = showResolved,
                    onClick = { showResolved = !showResolved },
                    label = { Text("Hiện câu đã xử lý") }
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                FluentCard {
                    Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Chưa có câu sai nào trong mục này", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Khi làm bài Nghe, Đọc hoặc Thi thử có câu trả lời sai, câu hỏi sẽ tự động xuất hiện tại đây kèm nguyên nhân gợi ý.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FluentColors.TextSecondary
                        )
                    }
                }
            }
        } else {
            item {
                OutlinedButton(
                    onClick = {
                        val title = selectedCategory?.labelVi?.let { "Ôn Sổ lỗi · $it" } ?: "Ôn tổng hợp Sổ lỗi"
                        viewModel.startMistakeBatchPractice(filtered.map { it.question }, title)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Luyện tất cả ${filtered.size} lỗi đang lọc")
                }
            }

            items(filtered, key = { it.question.id }) { item ->
                val q = item.question
                val wrongText = q.options.getOrNull(item.lastSelectedAnswer) ?: "?"
                val correctText = q.options.getOrNull(q.correctIndex) ?: "?"
                var showContext by remember(q.id) { mutableStateOf(false) }

                FluentCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TagPill("Part ${q.part.code}")
                                TagPill("Sai ${item.wrongCount} lần", textColor = FluentColors.WarningAmber, bgColor = FluentColors.WarningTint)
                            }
                            if (item.resolved) {
                                TagPill("Đã khắc phục", textColor = FluentColors.SuccessGreen, bgColor = FluentColors.SuccessTint)
                            }
                        }

                        Text(q.prompt, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)

                        if (q.imageAsset.isNotBlank() || q.audioText.isNotBlank() || q.passage.isNotBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showContext = !showContext }
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (q.audioText.isNotBlank()) "Xem ngữ cảnh Audio / Transcript" else "Xem ảnh / đoạn văn gốc",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = FluentColors.OneDriveBlueDark
                                )
                                Icon(
                                    imageVector = if (showContext) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = null,
                                    tint = FluentColors.OneDriveBlueDark
                                )
                            }
                            AnimatedVisibility(visible = showContext) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (q.imageAsset.isNotBlank()) {
                                        Part1AssetImage(imageAsset = q.imageAsset)
                                    }
                                    if (q.audioText.isNotBlank()) {
                                        Surface(shape = RoundedCornerShape(10.dp), color = FluentColors.OneDriveBlueTint, modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(q.audioText, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                                IconButton(onClick = { viewModel.speakQuestionAudio(q) }) {
                                                    Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "Nghe", tint = FluentColors.OneDriveBlue)
                                                }
                                            }
                                        }
                                    }
                                    if (q.passage.isNotBlank()) {
                                        TappablePassageText(
                                            passage = q.passage,
                                            evidence = q.evidence,
                                            highlightEvidence = true,
                                            onWordTap = { viewModel.lookupTappedWord(it) }
                                        )
                                    }
                                }
                            }
                        }

                        Surface(shape = RoundedCornerShape(10.dp), color = FluentColors.SubtleSurface) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("• Bạn chọn: $wrongText", style = MaterialTheme.typography.bodySmall, color = FluentColors.WarningAmber)
                                Text("• Đáp án đúng: $correctText", style = MaterialTheme.typography.bodySmall, color = FluentColors.SuccessGreen, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Text(q.explanationVi, style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary)

                        HorizontalDivider(color = FluentColors.Divider)
                        Text("Gắn nguyên nhân sai:", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ErrorCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = item.errorCategory == cat,
                                    onClick = { viewModel.updateMistakeCategory(q.id, cat) },
                                    label = { Text(cat.labelVi, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.startSimilarMistakeDrill(q) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Luyện câu tương tự")
                            }
                            if (!item.resolved) {
                                OutlinedButton(
                                    onClick = { viewModel.resolveMistake(q.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, FluentColors.SuccessGreen)
                                ) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = FluentColors.SuccessGreen)
                                    Spacer(Modifier.size(4.dp))
                                    Text("Đã hiểu", color = FluentColors.SuccessGreen)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
