package com.englishlearning.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.englishlearning.app.ui.FluentCard
import com.englishlearning.app.ui.FluentIconBadge
import com.englishlearning.app.ui.TagPill
import com.englishlearning.app.ui.ToeicUiState
import com.englishlearning.app.ui.ToeicViewModel
import com.englishlearning.app.ui.theme.FluentColors
import com.englishlearning.core.model.ToeicPart

@Composable
fun ReadingScreen(
    uiState: ToeicUiState,
    viewModel: ToeicViewModel
) {
    val mode = uiState.readingSubMode // 0: Practice Part 5-7, 1: Grammar Hub, 2: Tactical & Confusables
    var selectedPart by remember { mutableStateOf(ToeicPart.PART_5) }
    val readingParts = listOf(ToeicPart.PART_5, ToeicPart.PART_6, ToeicPart.PART_7)

    val partQuestions = remember(uiState.allQuestions, selectedPart) {
        uiState.allQuestions.filter { it.part == selectedPart }
    }
    val visibleCountState = remember(selectedPart) { mutableIntStateOf(30) }
    val visibleLimit = visibleCountState.intValue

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
                    selected = mode == 0,
                    onClick = { viewModel.selectReadingSubMode(0) },
                    label = { Text("Luyện Part 5–7") }
                )
                FilterChip(
                    selected = mode == 1,
                    onClick = { viewModel.selectReadingSubMode(1) },
                    leadingIcon = { Icon(Icons.Outlined.School, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Grammar Hub (${uiState.grammarGuides.size})") }
                )
                FilterChip(
                    selected = mode == 2,
                    onClick = { viewModel.selectReadingSubMode(2) },
                    label = { Text("Chiến thuật & Từ dễ nhầm (${uiState.tacticalCards.size})") }
                )
            }
        }

        if (mode == 0) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    readingParts.forEach { part ->
                        FilterChip(
                            selected = selectedPart == part,
                            onClick = { selectedPart = part },
                            label = { Text("Part ${part.code}") }
                        )
                    }
                }
            }

            item {
                FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(selectedPart.titleVi, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                        Text(
                            "${partQuestions.size} câu sẵn sàng · Hỗ trợ chạm vào từ để tra nghĩa FSRS & Highlight bằng chứng sau khi trả lời.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FluentColors.TextPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.startPartPractice(selectedPart, count = 10) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Luyện 10 câu")
                            }
                            OutlinedButton(
                                onClick = { viewModel.startPartPractice(selectedPart, count = 10, isSpeedDrill = true) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, FluentColors.OneDriveBlue)
                            ) {
                                Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(18.dp), tint = FluentColors.OneDriveBlue)
                                Spacer(Modifier.size(4.dp))
                                Text("Speed Drill", color = FluentColors.OneDriveBlue)
                            }
                        }
                        if (selectedPart == ToeicPart.PART_7) {
                            OutlinedButton(
                                onClick = { viewModel.openReadingTranslationStudio() },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Đọc sâu & Dịch từng câu (Part 7 Studio)")
                            }
                        }
                    }
                }
            }

            items(partQuestions.take(visibleLimit), key = { it.id }) { q ->
                FluentCard(onClick = { viewModel.startSingleQuestionPractice(q) }) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FluentIconBadge(icon = Icons.AutoMirrored.Outlined.MenuBook)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TagPill(q.id)
                                TagPill("Mức ${q.difficulty}", textColor = FluentColors.TextSecondary, bgColor = FluentColors.SubtleSurface)
                                if (q.evidence.isNotBlank()) {
                                    TagPill("Có bằng chứng", textColor = FluentColors.SuccessGreen, bgColor = FluentColors.SuccessTint)
                                }
                            }
                            Text(
                                text = q.skillTag,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = FluentColors.TextPrimary
                            )
                            Text(
                                text = q.prompt,
                                style = MaterialTheme.typography.bodySmall,
                                color = FluentColors.TextSecondary,
                                maxLines = 2
                            )
                        }
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = FluentColors.TextSecondary)
                    }
                }
            }
            if (partQuestions.size > visibleLimit) {
                item {
                    OutlinedButton(
                        onClick = { visibleCountState.intValue += 30 },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Xem thêm (${visibleLimit}/${partQuestions.size} câu)")
                    }
                }
            }
        } else if (mode == 1) {
            items(uiState.grammarGuides, key = { it.id }) { guide ->
                FluentCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TagPill(guide.level)
                            TagPill(guide.parts, textColor = FluentColors.TextSecondary, bgColor = FluentColors.SubtleSurface)
                        }
                        Text(guide.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FluentColors.TextPrimary)
                        Text(guide.summary, style = MaterialTheme.typography.bodySmall, color = FluentColors.TextPrimary)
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
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(guide.exampleEn, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                Text(guide.exampleVi, style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                            }
                        }
                        Text(
                            text = "Bẫy hay gặp: ${guide.pitfall}",
                            style = MaterialTheme.typography.labelSmall,
                            color = FluentColors.WarningAmber
                        )
                        Button(
                            onClick = { viewModel.practiceGrammarGuide(guide) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Luyện ngay câu dạng này")
                        }
                    }
                }
            }
        } else {
            items(uiState.tacticalCards, key = { it.id }) { card ->
                FluentCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TagPill(card.category)
                        Text(card.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FluentColors.TextPrimary)
                        Text(card.ruleVi, style = MaterialTheme.typography.bodySmall, color = FluentColors.TextPrimary)
                        Surface(shape = RoundedCornerShape(10.dp), color = FluentColors.SubtleSurface) {
                            Text(
                                text = card.exampleEn,
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = FluentColors.OneDriveBlueDark
                            )
                        }
                    }
                }
            }
        }
    }
}
