package com.englishlearning.app.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
fun ListeningScreen(
    uiState: ToeicUiState,
    viewModel: ToeicViewModel
) {
    val listeningParts = listOf(ToeicPart.PART_1, ToeicPart.PART_2, ToeicPart.PART_3, ToeicPart.PART_4)
    var selectedPart by remember { mutableStateOf(ToeicPart.PART_1) }

    val partQuestions = remember(uiState.allQuestions, selectedPart) {
        uiState.allQuestions.filter { it.part == selectedPart }
    }
    val visibleCountState = remember(selectedPart) { mutableIntStateOf(25) }
    val visibleLimit = visibleCountState.intValue

    LazyColumn(
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listeningParts.forEach { part ->
                    FilterChip(
                        selected = selectedPart == part,
                        onClick = { selectedPart = part },
                        label = { Text("P${part.code}") }
                    )
                }
            }
        }

        item {
            FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(selectedPart.titleVi, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                            Text("${partQuestions.size} câu sẵn sàng · Đề chuẩn ${selectedPart.officialCount} câu", style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary)
                        }
                        TagPill("Listening")
                    }

                    // Speed controls
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.Speed, contentDescription = null, modifier = Modifier.size(16.dp), tint = FluentColors.TextSecondary)
                        Text("Tốc độ:", style = MaterialTheme.typography.labelMedium, color = FluentColors.TextSecondary)
                        listOf(0.85f to "0.85x", 1.0f to "1.0x", 1.15f to "1.15x").forEach { (spd, label) ->
                            FilterChip(
                                selected = uiState.ttsSpeed == spd,
                                onClick = { viewModel.setTtsSpeed(spd) },
                                label = { Text(label) }
                            )
                        }
                    }

                    Button(
                        onClick = { viewModel.startPartPractice(selectedPart, count = 10) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Luyện 10 câu ${selectedPart.titleEn} (Transcript & Shadowing)")
                    }

                    OutlinedButton(
                        onClick = { viewModel.startListeningDictation(part = selectedPart, count = 8) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Nghe chép chính tả từng từ (Dictation · Part ${selectedPart.code})")
                    }

                    if (selectedPart == ToeicPart.PART_1) {
                        OutlinedButton(
                            onClick = { viewModel.startExpandedVisualListening(count = 10) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Part 1 Mở rộng · Luyện 3.653 Tranh Ngữ cảnh")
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
                    FluentIconBadge(icon = Icons.Outlined.Headphones)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            TagPill(q.id)
                            TagPill("Mức ${q.difficulty}", textColor = FluentColors.TextSecondary, bgColor = FluentColors.SubtleSurface)
                        }
                        Text(
                            q.skillTag,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = FluentColors.TextPrimary
                        )
                    }
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = FluentColors.TextSecondary)
                }
            }
        }
        if (partQuestions.size > visibleLimit) {
            item {
                OutlinedButton(
                    onClick = { visibleCountState.intValue += 25 },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Xem thêm (${visibleLimit}/${partQuestions.size} câu)")
                }
            }
        }
    }
}
