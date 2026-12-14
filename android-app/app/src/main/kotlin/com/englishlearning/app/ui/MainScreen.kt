package com.englishlearning.app.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.englishlearning.app.ui.screens.AiTutorDialog
import com.englishlearning.app.ui.screens.AppUpdateDialog
import com.englishlearning.app.ui.screens.CreditsLicensesDialog
import com.englishlearning.app.ui.screens.AllDaysUsageDialog
import com.englishlearning.app.ui.screens.DashboardScreen
import com.englishlearning.app.ui.screens.GlobalDictionarySearchDialog
import com.englishlearning.app.ui.screens.GrammarScreen
import com.englishlearning.app.ui.screens.GrammarStudyDialog
import com.englishlearning.app.ui.screens.HandsFreeAudioDialog
import com.englishlearning.app.ui.screens.IpaStudioDialog
import com.englishlearning.app.ui.screens.LearningTreeScreen
import com.englishlearning.app.ui.screens.MicroLessonRunnerScreen
import com.englishlearning.app.ui.screens.MockExamRunnerScreen
import com.englishlearning.app.ui.screens.MockResultScreen
import com.englishlearning.app.ui.screens.OnboardingWelcomeDialog
import com.englishlearning.app.ui.screens.PracticeHubScreen
import com.englishlearning.app.ui.screens.PracticeRunnerScreen
import com.englishlearning.app.ui.screens.ProfileScreen
import com.englishlearning.app.ui.screens.ReadingTranslationStudioScreen
import com.englishlearning.app.ui.screens.RewardCelebrationDialog
import com.englishlearning.app.ui.screens.RoadmapDialog
import com.englishlearning.app.ui.screens.SectionCheckRunnerScreen
import com.englishlearning.app.ui.screens.SentenceDictationRunnerScreen
import com.englishlearning.app.ui.screens.ShopAndWalletDialog
import com.englishlearning.app.ui.screens.StudyGoalsAndReminderDialog
import com.englishlearning.app.ui.screens.TacticalCardsDialog
import com.englishlearning.app.ui.screens.TapWordLookupDialog
import com.englishlearning.app.ui.screens.TextVocabExtractorDialog
import com.englishlearning.app.ui.screens.VisualContextStudioDialog
import com.englishlearning.app.ui.screens.VocabularyScreen
import com.englishlearning.app.ui.effects.CoinAmountRow
import com.englishlearning.app.ui.theme.FluentColors
import com.englishlearning.app.ui.theme.FluentOneDriveTheme
import com.englishlearning.core.model.MockTestMode
import com.englishlearning.core.model.ToeicTopic

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: ToeicViewModel = hiltViewModel()) {
    val summary by viewModel.dailySummary.collectAsState()
    val dashboard by viewModel.adaptiveDashboard.collectAsState()
    val mistakes by viewModel.mistakes.collectAsState()
    val lessons by viewModel.lessons.collectAsState()
    val activeMockSession by viewModel.activeMockSession.collectAsState()
    val completedMocks by viewModel.completedMockSessions.collectAsState()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsState()
    val recentActivities by viewModel.recentActivities.collectAsState()
    val weakSkills by viewModel.weakSkills.collectAsState()
    val uiState by viewModel.uiState.collectAsState()

    FluentOneDriveTheme(
        themeMode = uiState.themeMode,
        activeThemeId = uiState.wallet.activeThemeId
    ) {
    val snackbarHostState = remember { SnackbarHostState() }
    val appContext = LocalContext.current

    BackHandler(
        enabled = uiState.showShopDialog ||
            uiState.showGlobalSearch ||
            uiState.showGoalsDialog ||
            uiState.showLearningTreeDialog ||
            uiState.showAllDaysUsageDialog ||
            uiState.showUpdateDialog ||
            uiState.showRoadmapDialog ||
            uiState.showLicensesDialog ||
            uiState.showIpaStudio ||
            uiState.showVisualContextStudio ||
            uiState.textVocabExtractor != null ||
            uiState.activeGrammarLesson != null ||
            uiState.activeTacticalCategory != null ||
            uiState.vocabUnitUnlockPromptIndex != null ||
            uiState.rewardCelebration != null ||
            uiState.pendingCooldownGateId != null ||
            uiState.handsFreeState != null ||
            uiState.aiTutorState != null ||
            uiState.tappedWordLookup != null ||
            (uiState.selectedTab == 1 && uiState.vocabSubTab != 0) ||
            (uiState.selectedTab == 2 && uiState.grammarSubTab != 0) ||
            (uiState.selectedTab == 3 && uiState.practiceHubTab != 0) ||
            uiState.selectedTab != 0
    ) {
        when {
            uiState.tappedWordLookup != null -> viewModel.dismissWordLookup()
            uiState.showShopDialog -> viewModel.closeShopDialog()
            uiState.showGlobalSearch -> viewModel.closeGlobalSearch()
            uiState.showGoalsDialog -> viewModel.closeGoalsDialog()
            uiState.showLearningTreeDialog -> viewModel.closeLearningTreeDialog()
            uiState.showAllDaysUsageDialog -> viewModel.closeAllDaysUsageDialog()
            uiState.showUpdateDialog -> viewModel.dismissUpdateDialog()
            uiState.showRoadmapDialog -> viewModel.setShowRoadmapDialog(false)
            uiState.showLicensesDialog -> viewModel.setShowLicensesDialog(false)
            uiState.showIpaStudio -> viewModel.closeIpaStudio()
            uiState.showVisualContextStudio -> viewModel.closeVisualContextStudio()
            uiState.textVocabExtractor != null -> viewModel.closeTextVocabExtractor()
            uiState.activeGrammarLesson != null -> viewModel.closeGrammarLesson()
            uiState.activeTacticalCategory != null -> viewModel.closeTacticalSheet()
            uiState.vocabUnitUnlockPromptIndex != null -> viewModel.dismissVocabUnlockPrompt()
            uiState.rewardCelebration != null -> viewModel.dismissRewardCelebration()
            uiState.pendingCooldownGateId != null -> viewModel.dismissCooldownDialog()
            uiState.handsFreeState != null -> viewModel.closeHandsFreeAudio()
            uiState.aiTutorState != null -> viewModel.closeAiTutor()
            uiState.selectedTab == 1 && uiState.vocabSubTab != 0 -> viewModel.selectVocabSubTab(0)
            uiState.selectedTab == 2 && uiState.grammarSubTab != 0 -> viewModel.selectGrammarSubTab(0)
            uiState.selectedTab == 3 && uiState.practiceHubTab != 0 -> viewModel.selectPracticeHubTab(0)
            uiState.selectedTab != 0 -> viewModel.selectTab(0)
        }
    }
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumeTick by remember { mutableIntStateOf(0) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val json = viewModel.exportBackupJson()
                    appContext.contentResolver.openOutputStream(uri)?.use { os ->
                        os.write(json.toByteArray(Charsets.UTF_8))
                    }
                    withContext(Dispatchers.Main) {
                        viewModel.showToast("Đã xuất tệp sao lưu tiến độ TOEIC 990 thành công!")
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        viewModel.showToast("Không thể ghi tệp sao lưu: ${e.localizedMessage}")
                    }
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val content = appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    if (!content.isNullOrBlank()) {
                        viewModel.importBackupJson(content)
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        viewModel.showToast("Không thể đọc tệp sao lưu: ${e.localizedMessage}")
                    }
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeTick++
                viewModel.refreshScreenTime()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(lifecycleOwner) {
        while (true) {
            kotlinx.coroutines.delay(30_000L)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                viewModel.refreshScreenTime(addForegroundSeconds = 30)
            }
        }
    }
    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    // Full-screen overlays
    val activePractice = uiState.activePractice
    if (activePractice != null) {
        PracticeRunnerScreen(
            state = activePractice,
            ttsSpeed = uiState.ttsSpeed,
            viewModel = viewModel
        )
        uiState.tappedWordLookup?.let { lookup ->
            TapWordLookupDialog(
                lookup = lookup,
                onSpeak = { viewModel.speak(it) },
                onSaveToFsrs = { viewModel.saveTappedWordToFsrs() },
                onDismiss = { viewModel.dismissWordLookup() }
            )
        }
        return@FluentOneDriveTheme
    }

    val activeSectionCheck = uiState.activeSectionCheck
    if (activeSectionCheck != null) {
        SectionCheckRunnerScreen(state = activeSectionCheck, viewModel = viewModel)
        return@FluentOneDriveTheme
    }

    val activeDictation = uiState.activeDictation
    if (activeDictation != null) {
        SentenceDictationRunnerScreen(
            state = activeDictation,
            ttsSpeed = uiState.ttsSpeed,
            preferredAccentIndex = uiState.preferredAccentIndex,
            viewModel = viewModel
        )
        uiState.tappedWordLookup?.let { lookup ->
            TapWordLookupDialog(
                lookup = lookup,
                onSpeak = { viewModel.speak(it) },
                onSaveToFsrs = { viewModel.saveTappedWordToFsrs() },
                onDismiss = { viewModel.dismissWordLookup() }
            )
        }
        return@FluentOneDriveTheme
    }

    val activeReadingTranslation = uiState.readingTranslation
    if (activeReadingTranslation != null) {
        ReadingTranslationStudioScreen(
            state = activeReadingTranslation,
            preferredAccentIndex = uiState.preferredAccentIndex,
            viewModel = viewModel
        )
        uiState.tappedWordLookup?.let { lookup ->
            TapWordLookupDialog(
                lookup = lookup,
                onSpeak = { viewModel.speak(it) },
                onSaveToFsrs = { viewModel.saveTappedWordToFsrs() },
                onDismiss = { viewModel.dismissWordLookup() }
            )
        }
        return@FluentOneDriveTheme
    }

    val activeMicro = uiState.activeMicroLesson
    if (activeMicro != null) {
        MicroLessonRunnerScreen(
            state = activeMicro,
            onSpeak = { viewModel.speak(it) },
            onSelectOption = { viewModel.answerMicroMultipleChoice(it) },
            onSubmitBlank = { viewModel.submitMicroFillBlank(it) },
            onNext = { viewModel.nextMicroExercise() },
            onCheckPronunciation = { viewModel.startMicroLessonFollowUpCheck(VocabCheckMode.PRONUNCIATION) },
            onCheckWriting = { viewModel.startMicroLessonFollowUpCheck(VocabCheckMode.WRITING) },
            onClose = { viewModel.closeMicroLesson() }
        )
        return@FluentOneDriveTheme
    }

    val activeMock = uiState.activeMock
    if (activeMock != null) {
        MockExamRunnerScreen(state = activeMock, viewModel = viewModel)
        return@FluentOneDriveTheme
    }

    val mockResult = uiState.mockResult
    if (mockResult != null) {
        MockResultScreen(
            result = mockResult,
            onSpeakQuestion = { viewModel.speakQuestionAudio(it) },
            onWordTap = { viewModel.lookupTappedWord(it) },
            onClose = { viewModel.closeMockResult() }
        )
        uiState.tappedWordLookup?.let { lookup ->
            TapWordLookupDialog(
                lookup = lookup,
                onSpeak = { viewModel.speak(it) },
                onSaveToFsrs = { viewModel.saveTappedWordToFsrs() },
                onDismiss = { viewModel.dismissWordLookup() }
            )
        }
        return@FluentOneDriveTheme
    }

    val tabs = listOf(
        "Home" to Icons.Outlined.Home,
        "Từ vựng" to Icons.Outlined.Style,
        "Ngữ pháp" to Icons.Outlined.School,
        "Luyện & Thi" to Icons.AutoMirrored.Outlined.MenuBook,
        "Cá nhân" to Icons.Outlined.Person
    )
    val titles = listOf(
        "TOEIC 990",
        "Từ vựng",
        "Ngữ pháp",
        "Luyện & Thi",
        "Cá nhân"
    )

    if (uiState.showIpaStudio) {
        IpaStudioDialog(
            preferredAccentIndex = uiState.preferredAccentIndex,
            viewModel = viewModel,
            onDismiss = { viewModel.closeIpaStudio() }
        )
        uiState.tappedWordLookup?.let { lookup ->
            TapWordLookupDialog(
                lookup = lookup,
                onSpeak = { viewModel.speak(it) },
                onSaveToFsrs = { viewModel.saveTappedWordToFsrs() },
                onDismiss = { viewModel.dismissWordLookup() }
            )
        }
    }

    uiState.textVocabExtractor?.let { extractorState ->
        TextVocabExtractorDialog(
            state = extractorState,
            viewModel = viewModel
        )
        uiState.tappedWordLookup?.let { lookup ->
            TapWordLookupDialog(
                lookup = lookup,
                onSpeak = { viewModel.speak(it) },
                onSaveToFsrs = { viewModel.saveTappedWordToFsrs() },
                onDismiss = { viewModel.dismissWordLookup() }
            )
        }
    }

    if (uiState.showVisualContextStudio) {
        VisualContextStudioDialog(
            uiState = uiState,
            viewModel = viewModel,
            onDismiss = { viewModel.closeVisualContextStudio() }
        )
        uiState.tappedWordLookup?.let { lookup ->
            TapWordLookupDialog(
                lookup = lookup,
                onSpeak = { viewModel.speak(it) },
                onSaveToFsrs = { viewModel.saveTappedWordToFsrs() },
                onDismiss = { viewModel.dismissWordLookup() }
            )
        }
    }

    if (uiState.showGoalsDialog) {
        StudyGoalsAndReminderDialog(
            initialGoals = uiState.studyGoals,
            onSave = { viewModel.saveStudyGoalsAndReminder(it) },
            onSendTestNotification = { viewModel.sendTestStudyReminder() },
            onDismiss = { viewModel.closeGoalsDialog() }
        )
    }

    if (uiState.showGlobalSearch) {
        GlobalDictionarySearchDialog(
            uiState = uiState,
            viewModel = viewModel,
            onDismiss = { viewModel.closeGlobalSearch() }
        )
        uiState.tappedWordLookup?.let { lookup ->
            TapWordLookupDialog(
                lookup = lookup,
                onSpeak = { viewModel.speak(it) },
                onSaveToFsrs = { viewModel.saveTappedWordToFsrs() },
                onDismiss = { viewModel.dismissWordLookup() }
            )
        }
    }

    if (uiState.showLearningTreeDialog) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { viewModel.closeLearningTreeDialog() },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Scaffold(
                containerColor = FluentColors.CanvasBackground,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = FluentColors.CanvasBackground),
                        navigationIcon = {
                            IconButton(onClick = { viewModel.closeLearningTreeDialog() }) {
                                Icon(androidx.compose.material.icons.Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null)
                            }
                        },
                        title = { Text("Sơ đồ cây 4 Giai đoạn", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) },
                        actions = {
                            androidx.compose.material3.TextButton(onClick = { viewModel.closeLearningTreeDialog() }) {
                                Text("Đóng")
                            }
                        }
                    )
                }
            ) { dlgPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(dlgPadding).padding(horizontal = 16.dp)) {
                    LearningTreeScreen(dashboard = dashboard, lessons = lessons, uiState = uiState, viewModel = viewModel)
                }
            }
        }
    }

    if (uiState.showOnboarding) {
        OnboardingWelcomeDialog(
            initialTargetScore = dashboard.estimatedScore.targetScore,
            onSelectTargetScore = { viewModel.updateTargetScore(it) },
            onEnableReminder = { viewModel.openGoalsDialog() },
            onStartDiagnostic = {
                viewModel.completeOnboarding()
                viewModel.startMockTest(MockTestMode.DIAGNOSTIC_28)
            },
            onDismiss = { viewModel.completeOnboarding() }
        )
    }

    uiState.rewardCelebration?.let { celebration ->
        RewardCelebrationDialog(
            celebration = celebration,
            confettiStyleId = uiState.wallet.activeConfettiId,
            onDismiss = { viewModel.dismissRewardCelebration() }
        )
    }

    if (uiState.showShopDialog) {
        ShopAndWalletDialog(
            uiState = uiState,
            viewModel = viewModel
        )
    }

    uiState.pendingCooldownGateId?.let { gateId ->
        val mins = (uiState.pendingCooldownSec / 60).coerceAtLeast(1)
        val bypassFee = com.englishlearning.core.database.EconomyMath.computeCooldownBypassFee(uiState.pendingCooldownSec)
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { viewModel.dismissCooldownDialog() },
            title = { Text("Đang trong thời gian hồi ải", fontWeight = FontWeight.Bold) },
            text = {
                Text("Hãy đợi $mins phút để thi lại miễn phí, dùng $bypassFee Xu thi lại ngay, hoặc vào Sổ lỗi sửa ít nhất 1 câu sai để mở khóa miễn phí tức thì!")
            },
            confirmButton = {
                androidx.compose.material3.Button(onClick = { viewModel.bypassCooldownWithTokensAndStart(gateId) }) {
                    CoinAmountRow(text = "Thi ngay ($bypassFee", textColor = androidx.compose.ui.graphics.Color.White, iconSize = 15.dp)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    androidx.compose.material3.TextButton(onClick = {
                        viewModel.dismissCooldownDialog()
                        viewModel.openMistakeNotebook()
                    }) {
                        Text("Sửa Sổ lỗi")
                    }
                    androidx.compose.material3.TextButton(onClick = { viewModel.dismissCooldownDialog() }) {
                        Text("Để sau")
                    }
                }
            }
        )
    }

    uiState.handsFreeState?.let { hfState ->
        HandsFreeAudioDialog(
            state = hfState,
            viewModel = viewModel
        )
    }

    uiState.aiTutorState?.let { tutorState ->
        AiTutorDialog(
            state = tutorState,
            viewModel = viewModel
        )
    }

    if (uiState.showAllDaysUsageDialog) {
        AllDaysUsageDialog(
            history = uiState.usageHistory,
            hasUsagePermission = uiState.hasUsagePermission,
            onRequestPermission = {
                runCatching { appContext.startActivity(viewModel.createUsageAccessIntent()) }
            },
            onDismiss = { viewModel.closeAllDaysUsageDialog() }
        )
    }

    Scaffold(
        containerColor = FluentColors.CanvasBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = FluentColors.CanvasBackground,
                    titleContentColor = FluentColors.TextPrimary
                ),
                navigationIcon = {
                    val inSubView = (uiState.selectedTab == 1 && uiState.vocabSubTab != 0) ||
                        (uiState.selectedTab == 2 && uiState.grammarSubTab != 0) ||
                        (uiState.selectedTab == 3 && uiState.practiceHubTab != 0)
                    if (inSubView) {
                        IconButton(
                            onClick = {
                                when (uiState.selectedTab) {
                                    1 -> viewModel.selectVocabSubTab(0)
                                    2 -> viewModel.selectGrammarSubTab(0)
                                    3 -> viewModel.selectPracticeHubTab(0)
                                }
                            }
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Quay lại",
                                tint = FluentColors.OneDriveBlueDark
                            )
                        }
                    }
                },
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = titles[uiState.selectedTab.coerceIn(titles.indices)],
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = FluentColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = { viewModel.openAiTutor() },
                                shape = CircleShape,
                                color = FluentColors.AccentVioletTint,
                                border = BorderStroke(1.dp, FluentColors.AccentViolet.copy(alpha = 0.25f)),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Outlined.AutoAwesome,
                                        contentDescription = "Gia sư AI",
                                        tint = FluentColors.AccentViolet,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Surface(
                                onClick = { viewModel.openGlobalSearch() },
                                shape = CircleShape,
                                color = FluentColors.SurfaceCard,
                                border = BorderStroke(1.dp, FluentColors.SubtleBorder),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Outlined.Search,
                                        contentDescription = "Tra từ nhanh",
                                        tint = FluentColors.TextPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Surface(
                                onClick = { viewModel.openShopDialog(subTab = 0) },
                                shape = CircleShape,
                                color = FluentColors.WarningTint,
                                border = BorderStroke(1.dp, FluentColors.WarningAmber.copy(alpha = 0.45f))
                            ) {
                                CoinAmountRow(
                                    text = "${uiState.wallet.tokens}",
                                    textColor = FluentColors.WarningAmber,
                                    textStyle = MaterialTheme.typography.labelSmall,
                                    iconSize = 16.dp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                color = FluentColors.SurfaceCard,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, FluentColors.Divider)
            ) {
                NavigationBar(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    tonalElevation = 0.dp
                ) {
                    tabs.forEachIndexed { idx, (label, icon) ->
                        val badgeCount = when (idx) {
                            1 -> summary.dueCount
                            3 -> mistakes.count { !it.resolved }
                            else -> 0
                        }
                        NavigationBarItem(
                            selected = uiState.selectedTab == idx,
                            onClick = { viewModel.selectTab(idx) },
                            alwaysShowLabel = false,
                            icon = {
                                if (badgeCount > 0) {
                                    BadgedBox(badge = {
                                        Badge { Text(if (badgeCount > 99) "99+" else "$badgeCount") }
                                    }) {
                                        Icon(icon, contentDescription = label)
                                    }
                                } else {
                                    Icon(icon, contentDescription = label)
                                }
                            },
                            label = {
                                Text(
                                    label,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (uiState.selectedTab == idx) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = FluentColors.OneDriveBlue,
                                selectedTextColor = FluentColors.OneDriveBlue,
                                unselectedIconColor = FluentColors.TextSecondary,
                                unselectedTextColor = FluentColors.TextSecondary,
                                indicatorColor = FluentColors.OneDriveBlueIndicator
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        androidx.compose.foundation.layout.Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            val updInfo = uiState.availableUpdate
            if (updInfo != null && (uiState.isDownloadingUpdate || uiState.downloadedApkPath != null)) {
                val isReady = uiState.downloadedApkPath != null && !uiState.isDownloadingUpdate
                Surface(
                    onClick = { viewModel.openUpdateDialog() },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isReady) FluentColors.SuccessTint else FluentColors.OneDriveBlueTint,
                    border = BorderStroke(
                        1.dp,
                        if (isReady) FluentColors.SuccessGreen.copy(alpha = 0.35f)
                        else FluentColors.OneDriveBlue.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 4.dp)
                ) {
                    androidx.compose.foundation.layout.Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isReady) {
                                "Đã tải xong v${updInfo.versionName} · Chạm để Cài đặt & Khởi động lại!"
                            } else {
                                "Đang tự động cập nhật v${updInfo.versionName} (${uiState.updateDownloadProgress}%) · Bạn cứ học bình thường"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isReady) FluentColors.SuccessGreen else FluentColors.OneDriveBlueDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isReady && updInfo.releaseNotes.isNotBlank()) {
                            Text(
                                text = "Mới: ${updInfo.releaseNotes}",
                                style = MaterialTheme.typography.labelSmall,
                                color = FluentColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else if (uiState.isDownloadingUpdate) {
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = { (uiState.updateDownloadProgress / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                color = FluentColors.OneDriveBlue,
                                trackColor = FluentColors.SurfaceCard
                            )
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(
                    targetState = uiState.selectedTab,
                    transitionSpec = {
                        if (targetState >= initialState) {
                            (slideInHorizontally { it / 5 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 5 } + fadeOut())
                        } else {
                            (slideInHorizontally { -it / 5 } + fadeIn()) togetherWith (slideOutHorizontally { it / 5 } + fadeOut())
                        }
                    },
                    label = "mainTabTransition"
                ) { currentTab ->
                    when (currentTab) {
                        0 -> DashboardScreen(
                            dashboard = dashboard,
                        dailySummary = summary,
                        recentActivities = recentActivities,
                        weakSkills = weakSkills,
                        pendingSyncCount = pendingSyncCount,
                        totalQuestionsCount = uiState.allQuestions.size,
                        currentVersionLabel = viewModel.currentAppVersionLabel,
                        availableUpdate = uiState.availableUpdate,
                        isCheckingUpdate = uiState.isCheckingUpdate,
                        onLaunchMission = { viewModel.triggerMission(it) },
                        onStartDiagnostic = { viewModel.startMockTest(MockTestMode.DIAGNOSTIC_28) },
                        onStartQuick10 = { viewModel.startQuick10() },
                        onOpenDueVocab = {
                            if (summary.dueCount > 0) viewModel.openDueFsrsVocabulary()
                            else viewModel.openTopicVocabulary(ToeicTopic.ALL)
                        },
                        onOpenMistakes = { viewModel.openMistakeNotebook() },
                        onOpenRoadmap = { viewModel.setShowRoadmapDialog(true) },
                        onOpenLicenses = { viewModel.setShowLicensesDialog(true) },
                        onTriggerSync = { viewModel.triggerSync() },
                        onOpenUpdateDialog = { viewModel.openUpdateDialog() },
                        onCheckForUpdate = { viewModel.checkForAppUpdate(silent = false) },
                        onUpdateTargetScore = { viewModel.updateTargetScore(it) },
                        onStartSkillDrill = { viewModel.startSkillTagPractice(it) },
                        vocabBookmark = uiState.vocabBookmark,
                        onResumeVocab = { viewModel.resumeLastVocabSession() },
                        studyGoals = uiState.studyGoals,
                        onOpenGoalsDialog = { viewModel.openGoalsDialog() },
                        onOpenLearningTree = { viewModel.openLearningTreeDialog() },
                        hasUsagePermission = uiState.hasUsagePermission,
                        todayAppMinutes = uiState.todayAppMinutes,
                        todayPhoneMinutes = uiState.todayPhoneMinutes,
                        usageHistory = uiState.usageHistory,
                        onRequestUsagePermission = {
                            runCatching { appContext.startActivity(viewModel.createUsageAccessIntent()) }
                        },
                        onOpenAllDaysUsage = { viewModel.openAllDaysUsageDialog() },
                        dailyBountyClaimed = uiState.wallet.dailyBountyClaimedDate == java.time.LocalDate.now().toString(),
                        wallet = uiState.wallet,
                        onClaimDailyBounty = { viewModel.claimDailyBountyChest() },
                        onOpenShop3D = { viewModel.openShopDialog(subTab = 0) },
                        onExportBackup = {
                            val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                            exportBackupLauncher.launch("toeic990-backup-$stamp.json")
                        },
                        onImportBackup = {
                            importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        }
                    )
                    1 -> VocabularyScreen(uiState = uiState, viewModel = viewModel)
                    2 -> GrammarScreen(uiState = uiState, viewModel = viewModel)
                    3 -> PracticeHubScreen(
                        dashboard = dashboard,
                        uiState = uiState,
                        mistakes = mistakes,
                        viewModel = viewModel,
                        activeMockSession = activeMockSession?.first,
                        completedMockSessions = completedMocks
                    )
                    else -> ProfileScreen(
                        dashboard = dashboard,
                        uiState = uiState,
                        viewModel = viewModel,
                        onExportBackup = {
                            val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                            exportBackupLauncher.launch("toeic990-backup-$stamp.json")
                        },
                        onImportBackup = {
                            importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        }
                    )
                }
            }
            }
        }
    }

    uiState.activeGrammarLesson?.let { guide ->
        GrammarStudyDialog(
            guide = guide,
            onPracticeNow = { viewModel.practiceGrammarGuide(guide) },
            onDismiss = { viewModel.closeGrammarLesson() }
        )
    }

    uiState.activeTacticalCategory?.let { category ->
        TacticalCardsDialog(
            cards = uiState.tacticalCards,
            categoryFilter = category,
            onDismiss = { viewModel.closeTacticalSheet() }
        )
    }

    if (uiState.showRoadmapDialog) {
        RoadmapDialog(
            currentStage = dashboard.estimatedScore.stage,
            onDismiss = { viewModel.setShowRoadmapDialog(false) }
        )
    }

    if (uiState.showLicensesDialog) {
        CreditsLicensesDialog(
            attributions = uiState.attributions,
            onDismiss = { viewModel.setShowLicensesDialog(false) }
        )
    }

    val updateInfo = uiState.availableUpdate
    if (uiState.showUpdateDialog && updateInfo != null) {
        val context = LocalContext.current
        val canInstallNow = remember(resumeTick, uiState.downloadedApkPath) {
            viewModel.canInstallPackages()
        }
        AppUpdateDialog(
            currentVersionLabel = viewModel.currentAppVersionLabel,
            updateInfo = updateInfo,
            isDownloading = uiState.isDownloadingUpdate,
            downloadProgress = uiState.updateDownloadProgress,
            downloadedApkPath = uiState.downloadedApkPath,
            errorMessage = uiState.updateErrorMessage,
            canInstallPackages = canInstallNow,
            onDownload = { viewModel.downloadAndPrepareUpdate() },
            onInstallOrGrantPermission = {
                viewModel.buildInstallIntentOrSettings()?.let { intent ->
                    context.startActivity(intent)
                }
            },
            onDismiss = { viewModel.dismissUpdateDialog() }
        )
    }
    }
}
