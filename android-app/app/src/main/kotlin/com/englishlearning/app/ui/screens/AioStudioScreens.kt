package com.englishlearning.app.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.englishlearning.app.ai.AiProviderMode
import com.englishlearning.app.ai.TutorMode
import com.englishlearning.app.ui.effects.CelebrationConfetti3DOverlay
import com.englishlearning.app.ui.effects.BitcoinCoin3D
import com.englishlearning.app.ui.effects.CoinAmountRow
import com.englishlearning.app.ui.effects.Holographic3DCard
import com.englishlearning.app.ui.effects.LottieFxBadge
import com.englishlearning.app.ui.effects.Tactile3DButton
import com.englishlearning.app.ui.effects.Trophy3DCoin
import com.englishlearning.app.ui.AiTutorState
import com.englishlearning.app.ui.FluentCard
import com.englishlearning.app.ui.HandsFreeAudioState
import com.englishlearning.app.ui.Part1AssetImage
import com.englishlearning.app.ui.ReadingTranslationState
import com.englishlearning.app.ui.RewardCelebrationState
import com.englishlearning.app.ui.TagPill
import com.englishlearning.app.ui.TextVocabExtractorState
import com.englishlearning.app.ui.ToeicUiState
import com.englishlearning.app.ui.ToeicViewModel
import com.englishlearning.app.ui.WordIllustration
import com.englishlearning.app.ui.theme.FluentColors
import com.englishlearning.core.database.StudyGoalSettings
import com.englishlearning.core.model.MockTestMode
import com.englishlearning.core.model.ToeicPart
import com.englishlearning.core.model.ToeicTopic

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextVocabExtractorDialog(
    state: TextVocabExtractorState,
    viewModel: ToeicViewModel
) {
    Dialog(
        onDismissRequest = { viewModel.closeTextVocabExtractor() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            containerColor = FluentColors.CanvasBackground,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = FluentColors.CanvasBackground),
                    navigationIcon = {
                        IconButton(onClick = { viewModel.closeTextVocabExtractor() }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Đóng")
                        }
                    },
                    title = {
                        Text(
                            "Trích xuất Từ vựng từ Văn bản",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                "Dán bất kỳ email, bài báo hoặc đoạn Part 7 nào. Hệ thống tự động tách lọc từ vựng TOEIC kèm IPA, nghĩa & lưu vào FSRS hoàn toàn offline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = FluentColors.OneDriveBlueDark
                            )
                            OutlinedTextField(
                                value = state.sourceText,
                                onValueChange = { viewModel.updateExtractorText(it) },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 4,
                                maxLines = 8,
                                label = { Text("Đoạn văn bản tiếng Anh") },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = FluentColors.OneDriveBlue,
                                    unfocusedBorderColor = FluentColors.SubtleBorder,
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
                                )
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.extractVocabFromText() },
                                    enabled = !state.isProcessing && state.sourceText.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Trích xuất từ vựng")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.startTypingFromExtractedText() },
                                    enabled = state.sourceText.isNotBlank()
                                ) {
                                    Icon(Icons.Outlined.Keyboard, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Gõ câu")
                                }
                            }
                            if (state.isProcessing) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = FluentColors.OneDriveBlue)
                            }
                        }
                    }
                }

                if (state.extractedWords.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Tìm thấy ${state.extractedWords.size} từ vựng",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Button(
                                onClick = { viewModel.saveAllExtractedWordsToFsrs() },
                                colors = ButtonDefaults.buttonColors(containerColor = FluentColors.SuccessGreen),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Lưu tất cả FSRS")
                            }
                        }
                    }

                    items(state.extractedWords, key = { it.id }) { w ->
                        val isSaved = w.id in state.savedWordIds
                        FluentCard(onClick = { viewModel.lookupTappedWord(w.lemma) }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(w.lemma, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        TagPill(w.cefrLevel, textColor = FluentColors.OneDriveBlueDark, bgColor = FluentColors.OneDriveBlueTint)
                                        Text(w.pos, style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                    }
                                    Text(
                                        "${w.ipaUs.ifBlank { w.ipaUk }} · ${w.viMeaning}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = FluentColors.TextPrimary
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { viewModel.speak(w.lemma) }) {
                                        Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "Nghe", tint = FluentColors.OneDriveBlue)
                                    }
                                    IconButton(
                                        onClick = { viewModel.saveExtractedWordToFsrs(w.id) },
                                        enabled = !isSaved
                                    ) {
                                        Icon(
                                            if (isSaved) Icons.Outlined.CheckCircle else Icons.Outlined.BookmarkAdd,
                                            contentDescription = "Lưu FSRS",
                                            tint = if (isSaved) FluentColors.SuccessGreen else FluentColors.TextSecondary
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReadingTranslationStudioScreen(
    state: ReadingTranslationState,
    preferredAccentIndex: Int,
    viewModel: ToeicViewModel
) {
    val passageQ = state.passages.getOrNull(state.passageIndex) ?: return

    Scaffold(
        containerColor = FluentColors.CanvasBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = FluentColors.CanvasBackground),
                navigationIcon = {
                    IconButton(onClick = { viewModel.closeReadingTranslationStudio() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Đóng")
                    }
                },
                title = {
                    Column {
                        Text("Đọc sâu & Dịch từng câu (Part 7)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Bài ${state.passageIndex + 1} / ${state.passages.size} · ${passageQ.id} · Mức ${passageQ.difficulty}",
                            style = MaterialTheme.typography.labelSmall,
                            color = FluentColors.TextSecondary
                        )
                    }
                },
                actions = {
                    Surface(
                        onClick = { viewModel.togglePreferredAccent() },
                        shape = CircleShape,
                        color = FluentColors.SurfaceCard,
                        border = BorderStroke(1.dp, FluentColors.SubtleBorder),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Text(
                            text = if (preferredAccentIndex == 0) "US" else "UK",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { viewModel.selectReadingTranslationPassage((state.passageIndex - 1).coerceAtLeast(0)) },
                        enabled = state.passageIndex > 0
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Bài trước")
                    }
                    TagPill("${state.sentences.size} câu", textColor = FluentColors.OneDriveBlueDark, bgColor = FluentColors.OneDriveBlueTint)
                    OutlinedButton(
                        onClick = { viewModel.selectReadingTranslationPassage((state.passageIndex + 1).coerceAtMost(state.passages.lastIndex)) },
                        enabled = state.passageIndex < state.passages.lastIndex
                    ) {
                        Text("Bài sau")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }

            item {
                FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Translate, contentDescription = null, tint = FluentColors.OneDriveBlueDark, modifier = Modifier.size(18.dp))
                            Text("Hướng dẫn luyện đọc hiểu sâu:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                        }
                        Text(
                            "Nghe từng câu, chạm vào bất kỳ từ nào để tra từ điển chuyên sâu (IPA, Word Family, Collocations), tự viết bản dịch tiếng Việt và mở từ khóa trọng tâm để đối chiếu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FluentColors.TextPrimary
                        )
                    }
                }
            }

            itemsIndexed(state.sentences) { idx, sentence ->
                val isRevealed = idx in state.revealedSentences
                val keywords = state.sentenceKeywords[idx].orEmpty()
                val draftTranslation = state.userTranslations[idx].orEmpty()

                FluentCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TagPill("Câu ${idx + 1}", textColor = FluentColors.OneDriveBlueDark, bgColor = FluentColors.OneDriveBlueTint)
                            IconButton(onClick = { viewModel.speak(sentence) }) {
                                Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "Nghe câu", tint = FluentColors.OneDriveBlue)
                            }
                        }

                        // Tappable words in the sentence
                        val tokens = sentence.split(Regex("\\s+")).filter { it.isNotBlank() }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            tokens.forEach { tok ->
                                Surface(
                                    onClick = {
                                        val clean = tok.replace(Regex("^[^a-zA-Z']+|[^a-zA-Z']+$"), "")
                                        if (clean.isNotBlank()) viewModel.lookupTappedWord(clean)
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    color = FluentColors.SubtleSurface
                                ) {
                                    Text(
                                        text = tok,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = FluentColors.TextPrimary
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = draftTranslation,
                            onValueChange = { viewModel.updateSentenceTranslation(idx, it) },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            label = { Text("Bản dịch tiếng Việt của bạn") },
                            placeholder = { Text("Tự dịch câu này để rèn đọc hiểu...") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = FluentColors.OneDriveBlue,
                                unfocusedBorderColor = FluentColors.SubtleBorder
                            )
                        )

                        TextButton(onClick = { viewModel.toggleRevealSentenceAnalysis(idx) }) {
                            Icon(
                                if (isRevealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isRevealed) "Ẩn từ khóa & giải thích" else "Xem từ khóa trọng tâm & ngữ cảnh")
                        }

                        if (isRevealed) {
                            HorizontalDivider(color = FluentColors.Divider)
                            if (keywords.isNotEmpty()) {
                                Text("Từ vựng trọng tâm trong câu:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                                keywords.forEach { kw ->
                                    Text(
                                        "• ${kw.lemma} (${kw.pos}) ${kw.ipaUs}: ${kw.viMeaning}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = FluentColors.TextPrimary
                                    )
                                }
                            }
                            if (passageQ.explanationVi.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = FluentColors.SuccessTint
                                ) {
                                    Text(
                                        text = "Ngữ cảnh & Giải thích bài đọc: ${passageQ.explanationVi}",
                                        modifier = Modifier.padding(10.dp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = FluentColors.TextPrimary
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisualContextStudioDialog(
    uiState: ToeicUiState,
    viewModel: ToeicViewModel,
    onDismiss: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0: 25 Ảnh Ngữ cảnh Part 1, 1: 2.373 Từ vựng có ảnh
    var visualQuizMode by remember { mutableStateOf(false) }
    var selectedTopic by remember { mutableStateOf(ToeicTopic.ALL) }
    var visibleLimit by remember { mutableIntStateOf(25) }

    val part1Scenes = remember(uiState.allQuestions) {
        uiState.allQuestions.filter { it.part == ToeicPart.PART_1 && it.imageAsset.isNotBlank() }
    }

    val visualWords = remember(uiState.words, selectedTopic) {
        uiState.words.filter { w ->
            w.imagePath.isNotBlank() && (selectedTopic == ToeicTopic.ALL || selectedTopic.tag in w.topicTags)
        }
    }

    // Visual Quiz state
    var quizIndex by remember { mutableIntStateOf(0) }
    var selectedQuizOption by remember { mutableStateOf<Int?>(null) }
    var quizScore by remember { mutableIntStateOf(0) }
    val quizTarget = visualWords.getOrNull(quizIndex % visualWords.size.coerceAtLeast(1))
    val quizOptions = remember(quizTarget?.id, visualWords.size) {
        if (quizTarget == null) emptyList()
        else {
            val distractors = visualWords.filter { it.id != quizTarget.id }.shuffled().take(3)
            (listOf(quizTarget) + distractors).shuffled()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            containerColor = FluentColors.CanvasBackground,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = FluentColors.CanvasBackground),
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Outlined.Close, contentDescription = "Đóng")
                        }
                    },
                    title = {
                        Column {
                            Text("Học qua Hình ảnh Ngữ cảnh", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${part1Scenes.size} ảnh bối cảnh công sở · ${visualWords.size} từ có minh họa",
                                style = MaterialTheme.typography.labelSmall,
                                color = FluentColors.TextSecondary
                            )
                        }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Ảnh bối cảnh (${part1Scenes.size})") }
                        )
                        FilterChip(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            leadingIcon = { Icon(Icons.Outlined.Quiz, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Từ vựng qua ảnh (${visualWords.size})") }
                        )
                    }
                }

                if (activeTab == 0) {
                    items(part1Scenes, key = { it.id }) { scene ->
                        val correctDesc = scene.options.getOrNull(scene.correctIndex).orEmpty()
                        FluentCard {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TagPill("Ngữ cảnh ${scene.id}", textColor = FluentColors.OneDriveBlueDark, bgColor = FluentColors.OneDriveBlueTint)
                                    Text(scene.skillTag, style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                }

                                Part1AssetImage(
                                    imageAsset = scene.imageAsset,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                )

                                if (correctDesc.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = FluentColors.SuccessTint
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("Mô tả chuẩn:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = FluentColors.SuccessGreen)
                                            Text(correctDesc, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { viewModel.speakQuestionAudio(scene) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Nghe 4 câu")
                                    }
                                    Button(
                                        onClick = { viewModel.startPart1SceneDictation(scene) },
                                        colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Outlined.Keyboard, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Gõ mô tả")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = !visualQuizMode,
                                onClick = { visualQuizMode = false },
                                label = { Text("Khám phá từ có ảnh") }
                            )
                            FilterChip(
                                selected = visualQuizMode,
                                onClick = { visualQuizMode = true },
                                label = { Text("Đoán từ qua ảnh") }
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ToeicTopic.entries.forEach { t ->
                                FilterChip(
                                    selected = selectedTopic == t,
                                    onClick = {
                                        selectedTopic = t
                                        visibleLimit = 25
                                        quizIndex = 0
                                        selectedQuizOption = null
                                    },
                                    label = { Text(t.labelVi) }
                                )
                            }
                        }
                    }

                    if (visualQuizMode && quizTarget != null) {
                        item {
                            FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TagPill("Câu ${quizIndex + 1} · Visual Quiz", textColor = FluentColors.OneDriveBlueDark, bgColor = Color.White)
                                        TagPill("Đúng: $quizScore", textColor = FluentColors.SuccessGreen, bgColor = FluentColors.SuccessTint)
                                    }

                                    WordIllustration(
                                        imagePath = quizTarget.imagePath,
                                        contentDescription = "Visual Quiz",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(190.dp)
                                    )

                                    Text(
                                        "Gợi ý nghĩa: ${quizTarget.viMeaning}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = FluentColors.OneDriveBlueDark
                                    )

                                    quizOptions.forEachIndexed { idx, opt ->
                                        val answered = selectedQuizOption != null
                                        val isCorrect = opt.id == quizTarget.id
                                        val isChosen = selectedQuizOption == idx
                                        val bg = when {
                                            !answered -> FluentColors.SurfaceCard
                                            isCorrect -> FluentColors.SuccessTint
                                            isChosen -> FluentColors.ErrorTint
                                            else -> FluentColors.SurfaceCard
                                        }
                                        val border = when {
                                            !answered -> FluentColors.SubtleBorder
                                            isCorrect -> FluentColors.SuccessGreen
                                            isChosen -> FluentColors.ErrorRed
                                            else -> FluentColors.SubtleBorder
                                        }
                                        Surface(
                                            onClick = {
                                                if (selectedQuizOption == null) {
                                                    selectedQuizOption = idx
                                                    if (isCorrect) quizScore++
                                                    viewModel.speak(quizTarget.lemma)
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(10.dp),
                                            color = bg,
                                            border = BorderStroke(1.5.dp, border)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("${opt.lemma} (${opt.pos})", fontWeight = FontWeight.SemiBold)
                                                if (answered) {
                                                    Text(opt.ipaUs.ifBlank { opt.ipaUk }, style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                                }
                                            }
                                        }
                                    }

                                    if (selectedQuizOption != null) {
                                        Button(
                                            onClick = {
                                                quizIndex++
                                                selectedQuizOption = null
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Ảnh tiếp theo")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(visualWords.take(visibleLimit), key = { it.id }) { w ->
                            FluentCard(onClick = { viewModel.lookupTappedWord(w.lemma) }) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    WordIllustration(
                                        imagePath = w.imagePath,
                                        contentDescription = w.lemma,
                                        modifier = Modifier.size(84.dp),
                                        cornerRadiusDp = 10
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(w.lemma, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            TagPill(w.cefrLevel, textColor = FluentColors.OneDriveBlueDark, bgColor = FluentColors.OneDriveBlueTint)
                                        }
                                        Text("${w.ipaUs.ifBlank { w.ipaUk }} · ${w.pos}", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                        Text(w.viMeaning, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                        if (w.exampleEn.isNotBlank()) {
                                            Text(w.exampleEn, style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary, maxLines = 2)
                                        }
                                    }
                                    IconButton(onClick = { viewModel.speak(w.lemma) }) {
                                        Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "Nghe", tint = FluentColors.OneDriveBlue)
                                    }
                                }
                            }
                        }
                        if (visualWords.size > visibleLimit) {
                            item {
                                OutlinedButton(
                                    onClick = { visibleLimit += 25 },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Xem thêm (${visibleLimit}/${visualWords.size} từ có ảnh)")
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
fun StudyGoalsAndReminderDialog(
    initialGoals: StudyGoalSettings,
    onSave: (StudyGoalSettings) -> Unit,
    onSendTestNotification: () -> Unit,
    onDismiss: () -> Unit
) {
    var dailyXp by remember { mutableIntStateOf(initialGoals.dailyTargetXp) }
    var weeklyXp by remember { mutableIntStateOf(initialGoals.weeklyTargetXp) }
    var weeklyDays by remember { mutableIntStateOf(initialGoals.weeklyTargetDays) }
    var monthlyXp by remember { mutableIntStateOf(initialGoals.monthlyTargetXp) }
    var monthlyDays by remember { mutableIntStateOf(initialGoals.monthlyTargetDays) }
    var reminderEnabled by remember { mutableStateOf(initialGoals.reminderEnabled) }
    var hour by remember { mutableIntStateOf(initialGoals.reminderHour) }
    var minute by remember { mutableIntStateOf(initialGoals.reminderMinute) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        reminderEnabled = granted
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            containerColor = FluentColors.CanvasBackground,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = FluentColors.CanvasBackground),
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Outlined.Close, contentDescription = "Đóng")
                        }
                    },
                    title = {
                        Text("Mục tiêu & Nhắc giờ học", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    },
                    actions = {
                        TextButton(onClick = {
                            onSave(
                                StudyGoalSettings(
                                    dailyTargetXp = dailyXp,
                                    weeklyTargetXp = weeklyXp,
                                    weeklyTargetDays = weeklyDays,
                                    monthlyTargetXp = monthlyXp,
                                    monthlyTargetDays = monthlyDays,
                                    reminderEnabled = reminderEnabled,
                                    reminderHour = hour,
                                    reminderMinute = minute
                                )
                            )
                        }) {
                            Text("Lưu", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    FluentCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("1. Mục tiêu Mỗi ngày (XP)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(30 to "30 XP (Nhẹ)", 50 to "50 XP (Chuẩn)", 100 to "100 XP (Tăng tốc)", 150 to "150 XP (900+)").forEach { (xp, lbl) ->
                                    FilterChip(
                                        selected = dailyXp == xp,
                                        onClick = { dailyXp = xp },
                                        label = { Text(lbl) }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    FluentCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("2. Mục tiêu Mỗi tuần", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Tổng XP tuần:", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(150, 300, 500, 800).forEach { xp ->
                                    FilterChip(selected = weeklyXp == xp, onClick = { weeklyXp = xp }, label = { Text("$xp XP") })
                                }
                            }
                            Text("Số ngày học tối thiểu / tuần:", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(3, 5, 6, 7).forEach { d ->
                                    FilterChip(selected = weeklyDays == d, onClick = { weeklyDays = d }, label = { Text("$d ngày") })
                                }
                            }
                        }
                    }
                }

                item {
                    FluentCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("3. Mục tiêu Mỗi tháng", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Tổng XP tháng:", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(600, 1200, 2000, 3000).forEach { xp ->
                                    FilterChip(selected = monthlyXp == xp, onClick = { monthlyXp = xp }, label = { Text("$xp XP") })
                                }
                            }
                            Text("Số ngày học / tháng:", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(12, 16, 20, 25).forEach { d ->
                                    FilterChip(selected = monthlyDays == d, onClick = { monthlyDays = d }, label = { Text("$d ngày") })
                                }
                            }
                        }
                    }
                }

                item {
                    FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = FluentColors.OneDriveBlueDark)
                                    Column {
                                        Text("Nhắc giờ học hằng ngày", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                                        Text("Tự động gửi thông báo khi đến giờ học", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                    }
                                }
                                Switch(
                                    checked = reminderEnabled,
                                    onCheckedChange = { wantEnable ->
                                        if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            reminderEnabled = wantEnable
                                        }
                                    }
                                )
                            }

                            val formattedTime = String.format(java.util.Locale.US, "%02d:%02d", hour, minute)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Giờ nhắc: $formattedTime", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = {
                                        val totalMin = (hour * 60 + minute - 15 + 1440) % 1440
                                        hour = totalMin / 60
                                        minute = totalMin % 60
                                    }) { Text("-15p") }
                                    OutlinedButton(onClick = {
                                        val totalMin = (hour * 60 + minute + 15) % 1440
                                        hour = totalMin / 60
                                        minute = totalMin % 60
                                    }) { Text("+15p") }
                                }
                            }

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(7 to 0, 12 to 30, 19 to 30, 20 to 0, 21 to 0, 22 to 0).forEach { (h, m) ->
                                    val lbl = String.format(java.util.Locale.US, "%02d:%02d", h, m)
                                    FilterChip(
                                        selected = hour == h && minute == m,
                                        onClick = { hour = h; minute = m },
                                        label = { Text(lbl) }
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    onSendTestNotification()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Gửi thông báo thử ngay")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalDictionarySearchDialog(
    uiState: ToeicUiState,
    viewModel: ToeicViewModel,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val results = remember(query, uiState.words) {
        val q = query.trim()
        if (q.length < 2) uiState.words.take(20)
        else viewModel.filterWords(words = uiState.words, topic = ToeicTopic.ALL, query = q).take(40)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            containerColor = FluentColors.CanvasBackground,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = FluentColors.CanvasBackground),
                    navigationIcon = {
                        IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, contentDescription = "Đóng") }
                    },
                    title = {
                        Text("Tra từ nhanh (5.000 từ & Gia đình từ)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    placeholder = { Text("Nhập từ tiếng Anh hoặc nghĩa tiếng Việt...") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FluentColors.OneDriveBlue,
                        unfocusedBorderColor = FluentColors.SubtleBorder
                    )
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(results, key = { it.id }) { w ->
                        FluentCard(onClick = { viewModel.lookupTappedWord(w.lemma) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(w.lemma, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        TagPill(w.cefrLevel, textColor = FluentColors.OneDriveBlueDark, bgColor = FluentColors.OneDriveBlueTint)
                                        Text(w.pos, style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                    }
                                    Text("${w.ipaUs.ifBlank { w.ipaUk }} · ${w.viMeaning}", style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { viewModel.speak(w.lemma) }) {
                                    Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "Nghe", tint = FluentColors.OneDriveBlue)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingWelcomeDialog(
    initialTargetScore: Int,
    onSelectTargetScore: (Int) -> Unit,
    onEnableReminder: () -> Unit,
    onStartDiagnostic: () -> Unit,
    onDismiss: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    var target by remember { mutableIntStateOf(initialTargetScore) }

    Dialog(onDismissRequest = onDismiss) {
        FluentCard {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TagPill("Bước ${step + 1} / 3 · Thiết lập lộ trình", textColor = FluentColors.OneDriveBlueDark, bgColor = FluentColors.OneDriveBlueTint)
                when (step) {
                    0 -> {
                        Text("Mục tiêu TOEIC của bạn?", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Hệ thống sẽ cá nhân hóa bài học Từ vựng, Ngữ pháp & Luyện đề theo mốc điểm này.", style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(650, 750, 850, 900, 950).forEach { pt ->
                                FilterChip(selected = target == pt, onClick = { target = pt; onSelectTargetScore(pt) }, label = { Text("$pt") })
                            }
                        }
                    }
                    1 -> {
                        Text("Duy trì thói quen mỗi ngày", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Chỉ 10–15 phút mỗi ngày với FSRS v5 và Lộ trình Unit 15 từ sẽ giúp bạn nhớ sâu mà không nhàm chán.", style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary)
                        OutlinedButton(onClick = onEnableReminder, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Cài giờ nhắc học hằng ngày")
                        }
                    }
                    else -> {
                        Text("Kiểm tra đầu vào (Diagnostic)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Làm nhanh 28 câu trải đều 7 Part để xác định trình độ hiện tại, hoặc bỏ qua để vào học ngay.", style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary)
                        Button(
                            onClick = onStartDiagnostic,
                            colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Làm Diagnostic 28 câu ngay")
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = onDismiss) { Text("Bỏ qua") }
                    Button(
                        onClick = {
                            if (step < 2) step++ else onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                    ) {
                        Text(if (step < 2) "Tiếp theo" else "Vào học ngay")
                    }
                }
            }
        }
    }
}

@Composable
fun RewardCelebrationDialog(
    celebration: RewardCelebrationState,
    confettiStyleId: String = "default",
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var trophyVisible by remember { mutableStateOf(false) }
    val trophyScale by animateFloatAsState(
        targetValue = if (trophyVisible) 1f else 0.3f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "trophyBounce3D"
    )

    LaunchedEffect(celebration) {
        trophyVisible = true
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            // Real Physics 3D Konfetti Cannons & Fireworks
            CelebrationConfetti3DOverlay(styleId = confettiStyleId)

            Holographic3DCard(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth()
            ) {
                FluentCard {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(148.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .graphicsLayer {
                                    scaleX = trophyScale
                                    scaleY = trophyScale
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BitcoinCoin3D(
                                size = 104.dp,
                                spinContinuously = true
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LottieFxBadge(assetName = "lottie_party.json", modifier = Modifier.size(24.dp))
                            Text(
                                text = celebration.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = FluentColors.OneDriveBlueDark
                            )
                        }
                        Text(
                            text = celebration.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = FluentColors.TextSecondary
                        )

                        if (celebration.unlockedNextLabel.isNotBlank()) {
                            TagPill(
                                text = celebration.unlockedNextLabel,
                                textColor = FluentColors.SuccessGreen,
                                bgColor = FluentColors.SuccessTint
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = FluentColors.OneDriveBlueTint,
                            border = BorderStroke(1.dp, FluentColors.OneDriveBlue.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    LottieFxBadge(assetName = "lottie_gift.json", modifier = Modifier.size(22.dp))
                                    if (celebration.tokenBonus > 0) {
                                        CoinAmountRow(
                                            text = "+${celebration.tokenBonus}",
                                            textColor = FluentColors.WarningAmber,
                                            textStyle = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            iconSize = 20.dp
                                        )
                                    }
                                    if (celebration.xpBonus > 0) {
                                        Text(
                                            "+${celebration.xpBonus} XP",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = FluentColors.OneDriveBlue
                                        )
                                    }
                                }
                                celebration.unlockedBadge?.let { badge ->
                                    Text(
                                        "Huy hiệu mới (${badge.tierLabel}): ${badge.title}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = FluentColors.TextPrimary
                                    )
                                    Text(
                                        badge.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FluentColors.TextSecondary
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Tuyệt vời! Tiếp tục học")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HandsFreeAudioDialog(
    state: HandsFreeAudioState,
    viewModel: ToeicViewModel
) {
    val activeWord = state.words.getOrNull(state.currentIndex)

    Dialog(
        onDismissRequest = { viewModel.closeHandsFreeAudio() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            containerColor = FluentColors.CanvasBackground,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = FluentColors.CanvasBackground),
                    navigationIcon = {
                        IconButton(onClick = { viewModel.closeHandsFreeAudio() }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Đóng")
                        }
                    },
                    title = {
                        Column {
                            Text(state.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("Từ ${state.currentIndex + 1} / ${state.words.size}", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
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
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (activeWord != null) {
                    FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Headphones, contentDescription = null, tint = FluentColors.OneDriveBlueDark, modifier = Modifier.size(18.dp))
                                Text("Chế độ Nghe Rảnh Tay (Podcast)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                            }
                            if (activeWord.imagePath.isNotBlank()) {
                                WordIllustration(
                                    imagePath = activeWord.imagePath,
                                    contentDescription = activeWord.lemma,
                                    modifier = Modifier.fillMaxWidth().height(170.dp)
                                )
                            }
                            Text(activeWord.lemma, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = FluentColors.TextPrimary)
                            Text("${activeWord.ipaUs.ifBlank { activeWord.ipaUk }} · ${activeWord.pos} · ${activeWord.cefrLevel}", style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary)
                            Text(activeWord.viMeaning, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = FluentColors.OneDriveBlueDark)
                            if (activeWord.exampleEn.isNotBlank()) {
                                Text(activeWord.exampleEn, style = MaterialTheme.typography.bodySmall, color = FluentColors.TextPrimary)
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = { viewModel.stepHandsFreeWord(-1) }, shape = CircleShape) {
                        Icon(Icons.Outlined.SkipPrevious, contentDescription = "Từ trước")
                    }
                    Button(
                        onClick = { viewModel.toggleHandsFreePlayPause() },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue),
                        modifier = Modifier.size(64.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(
                            if (state.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = if (state.isPlaying) "Tạm dừng" else "Phát",
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    OutlinedButton(onClick = { viewModel.stepHandsFreeWord(1) }, shape = CircleShape) {
                        Icon(Icons.Outlined.SkipNext, contentDescription = "Từ sau")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiTutorDialog(
    state: AiTutorState,
    viewModel: ToeicViewModel
) {
    var input by remember { mutableStateOf("") }
    var showKeyConfig by remember { mutableStateOf(false) }
    var keyDraft by remember(state.geminiApiKey) { mutableStateOf(state.geminiApiKey) }
    var endpointDraft by remember(state.customEndpoint) { mutableStateOf(state.customEndpoint) }
    var providerDraft by remember(state.providerMode) { mutableStateOf(state.providerMode) }
    val listState = rememberLazyListState()

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                viewModel.sendTutorMessage(spoken)
            }
        }
    }

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    val quickPrompts = remember(state.selectedMode) {
        when (state.selectedMode) {
            TutorMode.CHAT -> listOf("Hôm nay học gì?", "Ngữ pháp bị động", "postpone", "despite vs although")
            TutorMode.GRAMMAR_CHECK -> listOf(
                "i look forward to meet you tomorrow",
                "we enjoy to buy new equipments despite of the cost",
                "every employees need to submit the report"
            )
            TutorMode.SENTENCE_ANALYZER -> listOf(
                "The quarterly budget report must be submitted by Friday.",
                "Despite the delay, the shipment arrived ahead of schedule."
            )
            TutorMode.ROLEPLAY -> listOf(
                "Hello, I would like to confirm my hotel reservation.",
                "In my previous job, I managed a marketing campaign.",
                "My order arrived damaged and I need a replacement."
            )
            TutorMode.QUIZ_GEN -> listOf("postpone", "invoice", "Ngữ pháp bị động", "Ngẫu nhiên TOEIC")
            TutorMode.ROADMAP -> listOf("Lộ trình 7 ngày", "Điểm yếu của tôi", "Mục tiêu 900")
        }
    }

    Dialog(
        onDismissRequest = { viewModel.closeAiTutor() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            containerColor = FluentColors.CanvasBackground,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = FluentColors.CanvasBackground),
                    navigationIcon = {
                        IconButton(onClick = { viewModel.closeAiTutor() }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Đóng")
                        }
                    },
                    title = {
                        Column {
                            Text("Gia sư AI TOEIC 990", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${state.providerMode.labelVi} · Tiếng Anh",
                                style = MaterialTheme.typography.labelSmall,
                                color = FluentColors.OneDriveBlueDark
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { showKeyConfig = !showKeyConfig }) {
                            Icon(Icons.Outlined.Settings, contentDescription = "Cấu hình AI")
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showKeyConfig) {
                    FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Nguồn AI Miễn phí (Phạm vi Tiếng Anh / TOEIC)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                AiProviderMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = providerDraft == mode,
                                        onClick = { providerDraft = mode },
                                        label = { Text(mode.labelVi, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = keyDraft,
                                onValueChange = { keyDraft = it },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Gemini API Key (Miễn phí Google AI Studio - tùy chọn)") },
                                placeholder = { Text("AIza... (để trống nếu dùng Free AI / Offline)") }
                            )
                            OutlinedTextField(
                                value = endpointDraft,
                                onValueChange = { endpointDraft = it },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Kaggle / HuggingFace / Local LLM URL (tùy chọn)") },
                                placeholder = { Text("https://.../v1/chat/completions") }
                            )
                            Text(
                                "Mẹo: Bạn có thể chạy file kaggle/toeic_ai_tutor_finetune.ipynb miễn phí trên Kaggle GPU để tự train model Qwen2.5-TOEIC và dán link API vào đây.",
                                style = MaterialTheme.typography.labelSmall,
                                color = FluentColors.OneDriveBlueDark
                            )
                            Button(
                                onClick = {
                                    viewModel.saveAiProviderConfig(providerDraft, keyDraft, endpointDraft)
                                    showKeyConfig = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                            ) {
                                Text("Lưu cấu hình AI")
                            }
                        }
                    }
                }

                // 6 Tutor Modes
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TutorMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.selectedMode == mode,
                            onClick = { viewModel.setTutorMode(mode) },
                            label = {
                                Text(
                                    mode.labelVi,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (state.selectedMode == mode) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        )
                    }
                }

                // Quick prompts for current mode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickPrompts.forEach { quick ->
                        Surface(
                            onClick = { viewModel.sendTutorMessage(quick) },
                            shape = RoundedCornerShape(16.dp),
                            color = FluentColors.SubtleSurface,
                            border = BorderStroke(1.dp, FluentColors.SubtleBorder)
                        ) {
                            Text(
                                text = quick,
                                style = MaterialTheme.typography.labelSmall,
                                color = FluentColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                maxLines = 1
                            )
                        }
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.messages, key = { it.id }) { msg ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (msg.isUser) FluentColors.OneDriveBlue else FluentColors.SubtleSurface,
                                border = if (msg.isUser) null else BorderStroke(1.dp, FluentColors.SubtleBorder),
                                modifier = Modifier.fillMaxWidth(0.90f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        msg.badge?.let { b ->
                                            Text(b, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                                        } ?: Spacer(Modifier.width(1.dp))
                                        msg.englishAudioText?.takeIf { it.isNotBlank() && !msg.isUser }?.let { audioText ->
                                            IconButton(
                                                onClick = { viewModel.speak(audioText) },
                                                modifier = Modifier.size(26.dp)
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Outlined.VolumeUp,
                                                    contentDescription = "Nghe phát âm",
                                                    tint = FluentColors.OneDriveBlue,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (msg.isUser) Color.White else FluentColors.TextPrimary
                                    )

                                    if (!msg.isUser && msg.id != "welcome" && (msg.badge?.contains("Offline", ignoreCase = true) == true)) {
                                        val lastUserPrompt = state.messages
                                            .takeWhile { it.id != msg.id }
                                            .lastOrNull { it.isUser }
                                            ?.text
                                        if (!lastUserPrompt.isNullOrBlank()) {
                                            TextButton(
                                                onClick = { viewModel.sendTutorMessage(lastUserPrompt, forceCloudAi = true) },
                                                enabled = !state.isThinking,
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                            ) {
                                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Hỏi sâu hơn bằng AI Cloud", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }

                                    msg.quiz?.let { quiz ->
                                        HorizontalDivider(color = FluentColors.SubtleBorder)
                                        Text(quiz.question, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                        quiz.options.forEachIndexed { idx, opt ->
                                            val isSelected = quiz.selectedIndex == idx
                                            val isCorrect = idx == quiz.correctIndex
                                            val answered = quiz.selectedIndex != null
                                            val bg = when {
                                                answered && isCorrect -> FluentColors.SuccessGreen.copy(alpha = 0.16f)
                                                answered && isSelected && !isCorrect -> FluentColors.ErrorRed.copy(alpha = 0.16f)
                                                else -> FluentColors.CanvasBackground
                                            }
                                            val borderColor = when {
                                                answered && isCorrect -> FluentColors.SuccessGreen
                                                answered && isSelected && !isCorrect -> FluentColors.ErrorRed
                                                else -> FluentColors.SubtleBorder
                                            }
                                            Surface(
                                                onClick = { viewModel.answerTutorQuiz(msg.id, idx) },
                                                enabled = !answered,
                                                shape = RoundedCornerShape(10.dp),
                                                color = bg,
                                                border = BorderStroke(1.dp, borderColor),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = "${'A' + idx}. $opt",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                                )
                                            }
                                        }
                                        if (quiz.selectedIndex != null) {
                                            Text(
                                                text = (if (quiz.selectedIndex == quiz.correctIndex) "Chính xác! (+10 XP) " else "Chưa đúng. ") + quiz.explanationVi,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (quiz.selectedIndex == quiz.correctIndex) FluentColors.SuccessGreen else FluentColors.ErrorRed
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.isThinking) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = FluentColors.OneDriveBlue)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Nói tiếng Anh với Gia sư AI...")
                            }
                            runCatching { voiceLauncher.launch(intent) }
                        },
                        enabled = !state.isThinking
                    ) {
                        Icon(Icons.Outlined.Mic, contentDescription = "Nói tiếng Anh", tint = FluentColors.OneDriveBlue)
                    }
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text(state.selectedMode.hintVi, maxLines = 1) },
                        shape = CircleShape
                    )
                    IconButton(
                        onClick = {
                            if (input.isNotBlank()) {
                                viewModel.sendTutorMessage(input)
                                input = ""
                            }
                        },
                        enabled = !state.isThinking && input.isNotBlank()
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Gửi", tint = FluentColors.OneDriveBlue)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllDaysUsageDialog(
    history: List<com.englishlearning.core.database.LearningRepository.DailyUsageRecord>,
    hasUsagePermission: Boolean,
    onRequestPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    val totalAppMinutes = history.sumOf { it.appMinutes }
    val totalRewardedHours = history.sumOf { it.rewardedHours }
    val bestDay = history.maxByOrNull { it.appMinutes }

    fun formatDuration(mins: Int): String {
        val h = mins / 60
        val m = mins % 60
        return if (h > 0) "${h}g ${m}p" else "${m} phút"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            containerColor = FluentColors.CanvasBackground,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = FluentColors.CanvasBackground),
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Outlined.Close, contentDescription = "Đóng")
                        }
                    },
                    title = {
                        Column {
                            Text("Lịch sử Thời gian học (Tất cả ngày)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("Đánh giá theo mốc 1h – 24h · Thưởng +100 XP mỗi giờ", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                        }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!hasUsagePermission) {
                    item {
                        FluentCard(containerColor = FluentColors.WarningTint) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Chưa cấp quyền Truy cập Dữ liệu Sử dụng (Usage Access)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = FluentColors.WarningAmber
                                )
                                Text(
                                    "Hiện tại app đang đo thời gian mở app nội bộ. Cấp quyền để đo chính xác cả tổng thời gian dùng điện thoại và đồng bộ từ Android.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FluentColors.TextPrimary
                                )
                                Button(
                                    onClick = onRequestPermission,
                                    colors = ButtonDefaults.buttonColors(containerColor = FluentColors.WarningAmber),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Mở Cài đặt cấp quyền")
                                }
                            }
                        }
                    }
                }

                item {
                    FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Tổng hợp ${history.size} ngày đã lưu", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlueDark)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("Tổng học trên app", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                    Text(formatDuration(totalAppMinutes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FluentColors.OneDriveBlue)
                                }
                                Column {
                                    Text("Mốc giờ thưởng", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                    Text("$totalRewardedHours giờ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FluentColors.WarningAmber)
                                }
                                Column {
                                    Text("Kỷ lục 1 ngày", style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                    Text(formatDuration(bestDay?.appMinutes ?: 0), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FluentColors.SuccessGreen)
                                }
                            }
                        }
                    }
                }

                if (history.isEmpty()) {
                    item {
                        FluentCard {
                            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Chưa có dữ liệu ngày nào. Hãy tiếp tục học để hệ thống ghi nhận!", style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary)
                            }
                        }
                    }
                } else {
                    items(history, key = { it.date }) { rec ->
                        val evalLabel = when {
                            rec.appMinutes >= 120 -> "Xuất sắc (≥ 2h)"
                            rec.appMinutes >= 60 -> "Đạt chuẩn (≥ 1h)"
                            rec.appMinutes >= 20 -> "Khá tốt"
                            else -> "Khởi động"
                        }
                        val evalColor = when {
                            rec.appMinutes >= 120 -> FluentColors.AccentViolet
                            rec.appMinutes >= 60 -> FluentColors.SuccessGreen
                            rec.appMinutes >= 20 -> FluentColors.OneDriveBlue
                            else -> FluentColors.TextSecondary
                        }
                        FluentCard {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(rec.date, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    TagPill(evalLabel, textColor = evalColor, bgColor = evalColor.copy(alpha = 0.12f))
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Học TOEIC: ${formatDuration(rec.appMinutes)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = FluentColors.OneDriveBlueDark)
                                    if (rec.phoneMinutes > 0) {
                                        Text("Điện thoại: ${formatDuration(rec.phoneMinutes)}", style = MaterialTheme.typography.bodySmall, color = FluentColors.TextSecondary)
                                    }
                                }
                                val barFraction = (rec.appMinutes / 180f).coerceIn(0.03f, 1f)
                                LinearProgressIndicator(
                                    progress = { barFraction },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = evalColor,
                                    trackColor = FluentColors.SubtleSurface
                                )
                                if (rec.rewardedHours > 0) {
                                    Text("Đã nhận thưởng ${rec.rewardedHours} mốc giờ (+${rec.rewardedHours * 100} XP)", style = MaterialTheme.typography.labelSmall, color = FluentColors.WarningAmber, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
