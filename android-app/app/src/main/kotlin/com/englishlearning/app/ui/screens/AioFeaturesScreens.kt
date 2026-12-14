package com.englishlearning.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Hearing
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Refresh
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.englishlearning.app.ui.FluentCard
import com.englishlearning.app.ui.SentenceDictationState
import com.englishlearning.app.ui.TagPill
import com.englishlearning.app.ui.ToeicViewModel
import com.englishlearning.app.ui.theme.FluentColors
import com.englishlearning.core.adaptive.SentenceTypingEvaluator
import com.englishlearning.core.adaptive.WordMatcher
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SentenceDictationRunnerScreen(
    state: SentenceDictationState,
    ttsSpeed: Float,
    preferredAccentIndex: Int,
    viewModel: ToeicViewModel
) {
    val item = state.items.getOrNull(state.currentIndex)
    BackHandler { viewModel.closeDictation() }

    // Auto-play audio when moving to a new item in Dictation mode
    LaunchedEffect(state.currentIndex, state.finished) {
        if (!state.finished && item != null && state.isDictationMode) {
            viewModel.speak(item.englishSentence)
        }
    }

    Scaffold(
        containerColor = FluentColors.CanvasBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = FluentColors.CanvasBackground),
                navigationIcon = {
                    IconButton(onClick = { viewModel.closeDictation() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Đóng")
                    }
                },
                title = {
                    Column {
                        Text(state.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        if (!state.finished && item != null) {
                            Text(
                                "Câu ${state.currentIndex + 1} / ${state.items.size} · Đạt ${state.passedCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = FluentColors.TextSecondary
                            )
                        }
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
        if (state.finished || item == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = FluentColors.SuccessGreen,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            "Hoàn thành Gõ câu & Dictation!",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = FluentColors.OneDriveBlueDark
                        )
                        Text(
                            "Bạn đạt ${state.passedCount} / ${state.items.size} câu (≥85% từng từ).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FluentColors.TextPrimary
                        )
                        Button(
                            onClick = { viewModel.closeDictation() },
                            colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Quay lại")
                        }
                    }
                }
            }
            return@Scaffold
        }

        val progress = (state.currentIndex + 1).toFloat() / state.items.size.coerceAtLeast(1)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = FluentColors.OneDriveBlue,
                    trackColor = FluentColors.SubtleBorder
                )
            }

            // Mode toggle (Dictation vs Look & Type)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = state.isDictationMode,
                        onClick = { if (!state.isDictationMode) viewModel.toggleDictationMode() },
                        leadingIcon = { Icon(Icons.Outlined.Hearing, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Nghe & Gõ (Dictation)") }
                    )
                    FilterChip(
                        selected = !state.isDictationMode,
                        onClick = { if (state.isDictationMode) viewModel.toggleDictationMode() },
                        leadingIcon = { Icon(Icons.Outlined.Keyboard, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Nhìn & Gõ câu") }
                    )
                }
            }

            // Audio & Sentence Card
            item {
                FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TagPill(item.badge, textColor = FluentColors.OneDriveBlueDark, bgColor = Color.White)
                            if (item.ipaOrNote.isNotBlank()) {
                                Text(item.ipaOrNote, style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { viewModel.speak(item.englishSentence) },
                                colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Nghe câu mẫu")
                            }
                            listOf(0.85f to "0.85x", 1.0f to "1.0x", 1.15f to "1.15x").forEach { (spd, lbl) ->
                                FilterChip(
                                    selected = ttsSpeed == spd,
                                    onClick = { viewModel.setTtsSpeed(spd) },
                                    label = { Text(lbl) }
                                )
                            }
                        }

                        if (!state.isDictationMode || state.evaluation != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, FluentColors.SubtleBorder)
                            ) {
                                Text(
                                    text = item.englishSentence,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = FluentColors.TextPrimary
                                )
                            }
                        } else {
                            Text(
                                "Chế độ Dictation đang ẩn câu tiếng Anh để luyện nghe chép. Chuyển sang 'Nhìn & Gõ' nếu muốn xem câu mẫu.",
                                style = MaterialTheme.typography.bodySmall,
                                color = FluentColors.TextSecondary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { viewModel.toggleDictationVietnameseHint() }) {
                                Icon(
                                    if (state.showVietnameseHint) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (state.showVietnameseHint) "Ẩn nghĩa tiếng Việt" else "Xem gợi ý nghĩa tiếng Việt")
                            }
                        }

                        if (state.showVietnameseHint) {
                            Text(
                                text = item.vietnameseHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = FluentColors.OneDriveBlueDark
                            )
                        }
                    }
                }
            }

            // Typing Box
            item {
                FluentCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = state.typedInput,
                            onValueChange = { viewModel.updateDictationInput(it) },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            label = { Text("Gõ lại câu tiếng Anh bạn nghe được") },
                            placeholder = { Text("Ví dụ: Please submit the report before Friday.") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = FluentColors.OneDriveBlue,
                                unfocusedBorderColor = FluentColors.SubtleBorder
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.revealDictationHint() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Gợi ý 1 từ")
                            }
                            Button(
                                onClick = { viewModel.checkDictationAnswer() },
                                enabled = state.typedInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Kiểm tra")
                            }
                        }
                    }
                }
            }

            // Word-by-word Diff Result
            state.evaluation?.let { eval ->
                item {
                    val accentColor = if (eval.passed) FluentColors.SuccessGreen else FluentColors.ErrorRed
                    val bgTint = if (eval.passed) FluentColors.SuccessTint else FluentColors.ErrorTint
                    FluentCard(containerColor = bgTint) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (eval.passed) "Chuẩn xác! (${eval.accuracyPercent}%)" else "Cần sửa thêm (${eval.accuracyPercent}%)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor
                                )
                                TagPill("${eval.exactCount}/${eval.totalWords} từ đúng", textColor = accentColor, bgColor = Color.White)
                            }

                            Text(
                                "Chạm vào bất kỳ từ nào bên dưới để tra phiên âm IPA & nghĩa offline:",
                                style = MaterialTheme.typography.labelSmall,
                                color = FluentColors.TextSecondary
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                eval.wordDiffs.forEach { diff ->
                                    val (chipBg, chipBorder, chipText) = when (diff.status) {
                                        SentenceTypingEvaluator.WordDiffStatus.EXACT ->
                                            Triple(Color(0xFFE6F4EA), Color(0xFF81C995), FluentColors.SuccessGreen)
                                        SentenceTypingEvaluator.WordDiffStatus.WRONG ->
                                            Triple(Color(0xFFFCE8E6), Color(0xFFF28B82), FluentColors.ErrorRed)
                                        SentenceTypingEvaluator.WordDiffStatus.MISSING ->
                                            Triple(Color(0xFFFEF7E0), Color(0xFFFDD663), Color(0xFFB06000))
                                    }
                                    Surface(
                                        onClick = {
                                            if (diff.cleanWord.isNotBlank()) {
                                                viewModel.lookupTappedWord(diff.cleanWord)
                                            }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = chipBg,
                                        border = BorderStroke(1.dp, chipBorder)
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                                            Text(
                                                text = diff.expectedWord,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = chipText
                                            )
                                            val typedStr = diff.typedWord
                                            if (diff.status == SentenceTypingEvaluator.WordDiffStatus.WRONG && !typedStr.isNullOrBlank()) {
                                                Text(
                                                    text = typedStr,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    textDecoration = TextDecoration.LineThrough,
                                                    color = FluentColors.TextSecondary
                                                )
                                            } else if (diff.status == SentenceTypingEvaluator.WordDiffStatus.MISSING) {
                                                Text(
                                                    text = "thiếu",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFFB06000)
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
                                    onClick = { viewModel.retryDictationItem() },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Gõ lại")
                                }
                                Button(
                                    onClick = { viewModel.nextDictationItem() },
                                    colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (state.currentIndex >= state.items.lastIndex) "Hoàn thành" else "Câu tiếp theo")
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
fun IpaStudioDialog(
    preferredAccentIndex: Int,
    viewModel: ToeicViewModel,
    onDismiss: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0: Bảng 44 âm IPA, 1: Minimal Pairs
    var selectedCategory by remember { mutableStateOf(IpaCategory.MONOPHTHONG) }
    var selectedPhoneme by remember { mutableStateOf(IpaPhonemeCatalog.phonemes.first()) }
    var spokenResult by remember { mutableStateOf<WordMatcher.MatchResult?>(null) }
    var spokenText by remember { mutableStateOf("") }

    // Minimal Pair state
    var pairIndex by remember { mutableIntStateOf(0) }
    var targetIsA by remember { mutableStateOf(true) }
    var selectedPairChoice by remember { mutableStateOf<Boolean?>(null) } // true = A, false = B
    var pairScore by remember { mutableIntStateOf(0) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val matches = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                spokenText = spoken
                spokenResult = WordMatcher.match(selectedPhoneme.phraseExample, spoken)
            }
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
                        Text("IPA Studio · 44 Âm & Minimal Pairs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            leadingIcon = { Icon(Icons.Outlined.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Bảng 44 âm IPA") }
                        )
                        FilterChip(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            leadingIcon = { Icon(Icons.Outlined.Hearing, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Thử thách phân biệt âm") }
                        )
                    }
                }

                if (activeTab == 0) {
                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IpaCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = {
                                        selectedCategory = cat
                                        val first = IpaPhonemeCatalog.phonemes.firstOrNull { it.category == cat }
                                        if (first != null) {
                                            selectedPhoneme = first
                                            spokenResult = null
                                            spokenText = ""
                                        }
                                    },
                                    label = { Text(cat.titleVi) }
                                )
                            }
                        }
                    }

                    // Interactive Phoneme Grid
                    item {
                        val catPhonemes = IpaPhonemeCatalog.phonemes.filter { it.category == selectedCategory }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            catPhonemes.forEach { ph ->
                                val isSelected = selectedPhoneme.symbol == ph.symbol
                                Surface(
                                    onClick = {
                                        selectedPhoneme = ph
                                        spokenResult = null
                                        spokenText = ""
                                        viewModel.speak(ph.sampleWord)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) FluentColors.OneDriveBlue else FluentColors.SurfaceCard,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) FluentColors.OneDriveBlue else FluentColors.SubtleBorder
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "/${ph.symbol}/",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else FluentColors.OneDriveBlueDark
                                        )
                                        Text(
                                            text = ph.sampleWord,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) Color.White.copy(alpha = 0.9f) else FluentColors.TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Selected Phoneme Detail Card
                    item {
                        FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            "/${selectedPhoneme.symbol}/  ·  ${selectedPhoneme.sampleWord} ${selectedPhoneme.sampleIpa}",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = FluentColors.OneDriveBlueDark
                                        )
                                        Text(
                                            selectedPhoneme.category.titleVi,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FluentColors.TextSecondary
                                        )
                                    }
                                    IconButton(onClick = { viewModel.speak(selectedPhoneme.sampleWord) }) {
                                        Icon(
                                            Icons.AutoMirrored.Outlined.VolumeUp,
                                            contentDescription = "Nghe từ mẫu",
                                            tint = FluentColors.OneDriveBlue
                                        )
                                    }
                                }

                                Text(
                                    "Khẩu hình & Mẹo phát âm: ${selectedPhoneme.tipVi}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FluentColors.TextPrimary
                                )

                                HorizontalDivider(color = FluentColors.SubtleBorder)

                                Text(
                                    "Từ vựng TOEIC chứa âm /${selectedPhoneme.symbol}/ (chạm để nghe):",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FluentColors.TextSecondary
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    selectedPhoneme.toeicExamples.forEach { w ->
                                        Surface(
                                            onClick = {
                                                viewModel.speak(w)
                                                viewModel.lookupTappedWord(w)
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color.White,
                                            border = BorderStroke(1.dp, FluentColors.SubtleBorder)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null, modifier = Modifier.size(14.dp), tint = FluentColors.OneDriveBlue)
                                                Text(w, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, FluentColors.SubtleBorder)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            "Cụm từ thực hành: \"${selectedPhoneme.phraseExample}\"",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = { viewModel.speak(selectedPhoneme.phraseExample) }) {
                                                Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Nghe cụm")
                                            }
                                            Button(
                                                onClick = {
                                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toLanguageTag())
                                                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Đọc cụm: ${selectedPhoneme.phraseExample}")
                                                    }
                                                    try {
                                                        speechLauncher.launch(intent)
                                                    } catch (_: Exception) {
                                                        viewModel.showToast("Thiết bị chưa hỗ trợ nhận diện giọng nói Google Speech.")
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue)
                                            ) {
                                                Icon(Icons.Outlined.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Đọc thử")
                                            }
                                        }

                                        spokenResult?.let { match ->
                                            val ok = match.passed
                                            Text(
                                                text = if (ok) "Chuẩn ${match.accuracyPercent}%! Bạn đọc: \"$spokenText\""
                                                else "Độ khớp ${match.accuracyPercent}%. Máy nghe: \"$spokenText\"",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (ok) FluentColors.SuccessGreen else FluentColors.ErrorRed
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Tab 1: Minimal Pair Listening Challenge
                    val pairs = IpaPhonemeCatalog.minimalPairs
                    val currentPair = pairs[pairIndex % pairs.size]
                    val targetWord = if (targetIsA) currentPair.wordA else currentPair.wordB

                    item {
                        FluentCard(containerColor = FluentColors.OneDriveBlueTint) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TagPill("Cặp ${pairIndex + 1}/${pairs.size} · ${currentPair.pairLabel}", textColor = FluentColors.OneDriveBlueDark, bgColor = Color.White)
                                    TagPill("Đúng: $pairScore", textColor = FluentColors.SuccessGreen, bgColor = FluentColors.SuccessTint)
                                }

                                Text(
                                    "Bấm nghe từ được đọc, sau đó chọn đúng từ bạn nghe thấy để rèn phản xạ phân biệt âm dễ nhầm trong TOEIC Part 1–4.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FluentColors.TextSecondary
                                )

                                Button(
                                    onClick = { viewModel.speak(targetWord) },
                                    colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Phát âm từ cần chọn")
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    listOf(true to Triple(currentPair.wordA, currentPair.ipaA, currentPair.meaningA), false to Triple(currentPair.wordB, currentPair.ipaB, currentPair.meaningB))
                                        .forEach { (isA, info) ->
                                            val (word, ipa, meaning) = info
                                            val answered = selectedPairChoice != null
                                            val isChosen = selectedPairChoice == isA
                                            val isTarget = targetIsA == isA
                                            val bg = when {
                                                !answered -> FluentColors.SurfaceCard
                                                isTarget -> FluentColors.SuccessTint
                                                isChosen -> FluentColors.ErrorTint
                                                else -> FluentColors.SurfaceCard
                                            }
                                            val border = when {
                                                !answered -> FluentColors.SubtleBorder
                                                isTarget -> FluentColors.SuccessGreen
                                                isChosen -> FluentColors.ErrorRed
                                                else -> FluentColors.SubtleBorder
                                            }
                                            Surface(
                                                onClick = {
                                                    if (selectedPairChoice == null) {
                                                        selectedPairChoice = isA
                                                        if (isA == targetIsA) pairScore++
                                                    } else {
                                                        viewModel.speak(word)
                                                    }
                                                },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(12.dp),
                                                color = bg,
                                                border = BorderStroke(1.5.dp, border)
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(14.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(word, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                                    Text(ipa, style = MaterialTheme.typography.bodySmall, color = FluentColors.OneDriveBlueDark)
                                                    if (answered) {
                                                        Text(meaning, style = MaterialTheme.typography.labelSmall, color = FluentColors.TextSecondary)
                                                    }
                                                }
                                            }
                                        }
                                }

                                if (selectedPairChoice != null) {
                                    val isCorrect = selectedPairChoice == targetIsA
                                    Text(
                                        text = if (isCorrect) "Chính xác! ${currentPair.tipVi}" else "Chưa đúng — Đáp án là \"$targetWord\". ${currentPair.tipVi}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isCorrect) FluentColors.SuccessGreen else FluentColors.ErrorRed
                                    )
                                    Button(
                                        onClick = {
                                            pairIndex = (pairIndex + 1) % pairs.size
                                            selectedPairChoice = null
                                            targetIsA = (System.currentTimeMillis() % 2L) == 0L
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = FluentColors.OneDriveBlue),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Cặp âm tiếp theo")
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
