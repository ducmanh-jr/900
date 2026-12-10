package com.englishlearning.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.ChevronRight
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.englishlearning.app.ui.FluentCard
import com.englishlearning.app.ui.TagPill
import com.englishlearning.app.ui.ToeicUiState
import com.englishlearning.app.ui.ToeicViewModel
import com.englishlearning.app.ui.WordIllustration
import com.englishlearning.app.ui.theme.FluentColors
import com.englishlearning.core.model.FsrsRating
import com.englishlearning.core.model.ToeicTopic

@Composable
fun VocabularyScreen(
    uiState: ToeicUiState,
    viewModel: ToeicViewModel
) {
    val subTab = uiState.vocabSubTab // 0: FSRS Flashcards, 1: Paraphrasing Studio, 2: Collocations
    val filteredWords = remember(uiState.words, uiState.selectedTopic, uiState.vocabSearchQuery) {
        viewModel.filterWords(uiState.words, uiState.selectedTopic, uiState.vocabSearchQuery)
    }
    val activeWord = filteredWords.firstOrNull { it.id == uiState.selectedWordId } ?: filteredWords.firstOrNull()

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
                    label = { Text("Flashcard FSRS (${filteredWords.size})") }
                )
                FilterChip(
                    selected = subTab == 1,
                    onClick = { viewModel.selectVocabSubTab(1) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Paraphrasing (${uiState.paraphrases.size})") }
                )
                FilterChip(
                    selected = subTab == 2,
                    onClick = { viewModel.selectVocabSubTab(2) },
                    label = { Text("Collocations (${uiState.collocations.size})") }
                )
            }
        }

        if (subTab == 0) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ToeicTopic.entries.forEach { topic ->
                        FilterChip(
                            selected = uiState.selectedTopic == topic,
                            onClick = { viewModel.selectTopic(topic) },
                            label = { Text(topic.labelVi) }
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
                    placeholder = { Text("Tìm từ TOEIC (Anh hoặc Việt)...") },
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
                    FluentCard(onClick = { viewModel.flipCard() }) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (activeWord.imagePath.isNotBlank()) {
                                WordIllustration(
                                    imagePath = activeWord.imagePath,
                                    contentDescription = activeWord.lemma,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(175.dp)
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
                                    IconButton(onClick = { viewModel.speak(activeWord.lemma) }) {
                                        Icon(
                                            Icons.AutoMirrored.Outlined.VolumeUp,
                                            contentDescription = "Nghe phát âm",
                                            tint = FluentColors.OneDriveBlue
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = FluentColors.Divider)

                            if (!uiState.isCardFlipped) {
                                OutlinedButton(
                                    onClick = { viewModel.flipCard() },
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
                                                IconButton(onClick = { viewModel.speak(activeWord.exampleEn) }) {
                                                    Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null, tint = FluentColors.OneDriveBlue)
                                                }
                                            }
                                            if (activeWord.exampleVi.isNotBlank()) {
                                                Text(activeWord.exampleVi, style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary)
                                            }
                                        }
                                    }
                                }

                                Text("Đánh giá trí nhớ FSRS:", style = MaterialTheme.typography.labelMedium, color = FluentColors.TextSecondary)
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
                                        val interval = uiState.fsrsPreviews[rating] ?: ""
                                        Button(
                                            onClick = { viewModel.submitFsrsReview(rating) },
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
        } else if (subTab == 1) {
            // Paraphrasing Studio
            item {
                FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Paraphrasing Studio (Chìa khóa đạt 800–900+)", fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                        Text(
                            "Câu hỏi TOEIC Part 3, 4 và 7 hiếm khi lặp lại nguyên văn từ khóa. Hãy thuộc lòng các cặp diễn đạt tương đương này.",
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
        } else {
            // TOEIC Business Collocations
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
