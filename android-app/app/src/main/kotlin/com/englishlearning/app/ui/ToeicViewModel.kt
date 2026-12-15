package com.englishlearning.app.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.englishlearning.app.ai.AiProviderMode
import com.englishlearning.app.ai.AiTutorEngine
import com.englishlearning.app.ai.TutorChatMessage
import com.englishlearning.app.ai.TutorMode
import com.englishlearning.app.audio.GameSfx
import com.englishlearning.app.audio.GameSoundManager
import com.englishlearning.app.audio.TtsManager
import com.englishlearning.app.audio.TtsPlaybackState
import com.englishlearning.app.notification.StudyReminderScheduler
import com.englishlearning.app.update.AppUpdateInfo
import com.englishlearning.app.update.AppUpdateManager
import com.englishlearning.app.update.OfflinePackManager
import com.englishlearning.app.update.OfflinePackStatus
import com.englishlearning.app.update.UpdateCheckResult
import com.englishlearning.app.usage.ScreenTimeTracker
import com.englishlearning.app.widget.ToeicAppWidgetProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import com.englishlearning.core.adaptive.MockExamBuilder
import com.englishlearning.core.adaptive.SentenceTypingEvaluator
import com.englishlearning.core.adaptive.ToeicScoreEstimator
import com.englishlearning.core.adaptive.WordMatcher
import com.englishlearning.core.database.DailyActivityEntity
import com.englishlearning.core.database.EconomyMath
import com.englishlearning.core.database.LearningRepository
import com.englishlearning.core.database.LicenseAttribution
import com.englishlearning.core.database.SkillWeakness
import com.englishlearning.core.database.SkillGemType
import com.englishlearning.core.database.StudyGoalSettings
import com.englishlearning.core.database.TokenEconomyManager
import com.englishlearning.core.database.WalletState
import com.englishlearning.core.database.VocabBookmark
import com.englishlearning.core.model.AdaptiveDashboard
import com.englishlearning.core.model.DailySummary
import com.englishlearning.core.model.ErrorCategory
import com.englishlearning.core.model.EstimatedToeicScore
import com.englishlearning.core.model.ExerciseItem
import com.englishlearning.core.model.FsrsRating
import com.englishlearning.core.model.GrammarGuide
import com.englishlearning.core.model.LessonSummary
import com.englishlearning.core.model.MissionAction
import com.englishlearning.core.model.MistakeRecord
import com.englishlearning.core.model.MockTestMode
import com.englishlearning.core.model.MockTestSessionRecord
import com.englishlearning.core.model.ParaphrasePair
import com.englishlearning.core.model.RoadmapStage
import com.englishlearning.core.model.StudyMission
import com.englishlearning.core.model.TacticalCard
import com.englishlearning.core.model.ToeicCollocation
import com.englishlearning.core.model.ToeicPart
import com.englishlearning.core.model.ToeicQuestion
import com.englishlearning.core.model.ToeicTopic
import com.englishlearning.core.model.WordItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

private const val VOCAB_UNIT_SIZE = 15

data class PracticeSessionState(
    val sessionId: String,
    val title: String,
    val sessionMode: String,
    val questions: List<ToeicQuestion>,
    val currentIndex: Int = 0,
    val selectedOption: Int? = null,
    val correctCount: Int = 0,
    val wrongQuestionIds: List<String> = emptyList(),
    val questionStartedAtMs: Long = System.currentTimeMillis(),
    val lastElapsedSec: Int = 0,
    val isSpeedDrill: Boolean = false,
    val shadowingResult: WordMatcher.MatchResult? = null,
    val shadowingSpokenText: String = "",
    val comboStreak: Int = 0,
    val eliminatedIndices: Set<Int> = emptySet(),
    val revealedHint: Boolean = false,
    val tokensEarnedThisSession: Int = 0,
    val finished: Boolean = false
)

enum class SectionCheckType { MEANING_MCQ, WRITING_SPELLING, PRONUNCIATION }

enum class VocabCheckMode { MIXED, MEANING, WRITING, PRONUNCIATION }

data class SectionCheckItem(
    val id: String,
    val type: SectionCheckType,
    val badge: String,
    val promptTitle: String,
    val subtitleHint: String,
    val ipaHint: String = "",
    val audioText: String = "",
    val options: List<String> = emptyList(),
    val correctOptionIndex: Int = 0,
    val expectedText: String = "",
    val acceptedAnswers: List<String> = emptyList()
)

data class SectionCheckState(
    val title: String,
    val items: List<SectionCheckItem>,
    val currentIndex: Int = 0,
    val selectedOption: Int? = null,
    val writingInput: String = "",
    val writingPassed: Boolean? = null,
    val pronunciationResult: WordMatcher.MatchResult? = null,
    val spokenInput: String = "",
    val passedCount: Int = 0,
    val onPaceCount: Int = 0,
    val itemStartedAtMs: Long = System.currentTimeMillis(),
    val finished: Boolean = false,
    val gatePassed: Boolean? = null,
    val gateResultNote: String = "",
    val gateTargetId: String? = null // e.g. "vocab_unit_0" or "grammar_stage_0"
)

data class RewardBadgeSpec(
    val id: String,
    val title: String,
    val description: String,
    val tierLabel: String
)

object RewardCatalog {
    val badges = listOf(
        RewardBadgeSpec("unit_1_master", "Khởi hành Thần tốc", "Vượt qua bài thi 4 kỹ năng mở khóa Unit 2 Từ vựng", "Đồng"),
        RewardBadgeSpec("unit_3_master", "Chiến binh Từ vựng", "Vượt qua 3 chặng đầu (45 từ) với 4 kỹ năng", "Bạc"),
        RewardBadgeSpec("unit_5_master", "Cao thủ Công sở", "Mở khóa tới Unit 6+ trong lộ trình Từ vựng", "Vàng"),
        RewardBadgeSpec("grammar_stage_1", "Nền tảng Vững chắc", "Mở khóa Giai đoạn 2 Ngữ pháp TOEIC", "Đồng"),
        RewardBadgeSpec("grammar_stage_2", "Chinh phục Trung cấp", "Mở khóa Giai đoạn 3 Ngữ pháp TOEIC", "Bạc"),
        RewardBadgeSpec("grammar_stage_3", "Bậc thầy 900+", "Mở khóa Giai đoạn 4 Tinh thông Ngữ pháp", "Vàng"),
        RewardBadgeSpec("four_skill_ace", "Toàn diện Nghe·Nói·Đọc·Viết", "Đạt điểm tuyệt đối 100% trong bài thi mở khóa 4 kỹ năng", "Kim cương"),
        RewardBadgeSpec("hourly_1h", "Siêng năng 1 Giờ", "Học tập trung trên app đủ 1 giờ trong ngày", "Đồng"),
        RewardBadgeSpec("hourly_2h", "Bền bỉ 2 Giờ", "Đạt mốc 2 giờ học tiếng Anh trong ngày", "Bạc"),
        RewardBadgeSpec("hourly_3h", "Chiến thần 3+ Giờ", "Đạt mốc 3 giờ+ học tập trong một ngày", "Kim cương")
    )
}

data class RewardCelebrationState(
    val title: String,
    val subtitle: String,
    val xpBonus: Int,
    val unlockedBadge: RewardBadgeSpec?,
    val unlockedNextLabel: String,
    val tokenBonus: Int = 0,
    val glbModelName: String = "bitcoin"
)

data class HandsFreeAudioState(
    val title: String,
    val words: List<WordItem>,
    val currentIndex: Int = 0,
    val isPlaying: Boolean = true
)

data class AiTutorState(
    val messages: List<TutorChatMessage> = emptyList(),
    val isThinking: Boolean = false,
    val geminiApiKey: String = "",
    val providerMode: AiProviderMode = AiProviderMode.AUTO_FREE,
    val customEndpoint: String = "",
    val selectedMode: TutorMode = TutorMode.CHAT
)

data class ActiveMockState(
    val sessionId: String,
    val mode: MockTestMode,
    val questions: List<ToeicQuestion>,
    val answers: Map<String, Int>,
    val currentIndex: Int,
    val timeRemainingSec: Int,
    val questionEnteredAtMs: Long = System.currentTimeMillis(),
    val perQuestionTimeMs: Map<String, Long> = emptyMap(),
    val playedAudioGroupIds: Set<String> = emptySet()
)

data class MockResultSummary(
    val mode: MockTestMode,
    val questions: List<ToeicQuestion>,
    val answers: Map<String, Int>,
    val estimatedScore: EstimatedToeicScore,
    val correctCount: Int
)

data class TappedWordLookupState(
    val query: String,
    val word: WordItem?,
    val savedToFsrs: Boolean = false,
    val wordFamily: List<Pair<String, String>> = emptyList(),
    val relatedCollocations: List<ToeicCollocation> = emptyList(),
    val relatedParaphrases: List<ParaphrasePair> = emptyList()
)

data class ActiveMicroLessonState(
    val lesson: LessonSummary,
    val exercises: List<ExerciseItem>,
    val currentIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val correctCount: Int = 0,
    val lastAnswerCorrect: Boolean? = null,
    val finished: Boolean = false
)

data class SentenceDictationItem(
    val id: String,
    val badge: String,
    val englishSentence: String,
    val vietnameseHint: String,
    val ipaOrNote: String = ""
)

data class SentenceDictationState(
    val title: String,
    val items: List<SentenceDictationItem>,
    val currentIndex: Int = 0,
    val isDictationMode: Boolean = true, // true = Nghe & Gõ, false = Nhìn & Gõ
    val showVietnameseHint: Boolean = false,
    val typedInput: String = "",
    val evaluation: SentenceTypingEvaluator.TypingEvaluation? = null,
    val passedCount: Int = 0,
    val finished: Boolean = false
)

data class TextVocabExtractorState(
    val sourceText: String = "",
    val extractedWords: List<WordItem> = emptyList(),
    val savedWordIds: Set<String> = emptySet(),
    val isProcessing: Boolean = false
)

data class ReadingTranslationState(
    val passages: List<ToeicQuestion> = emptyList(),
    val passageIndex: Int = 0,
    val sentences: List<String> = emptyList(),
    val userTranslations: Map<Int, String> = emptyMap(),
    val revealedSentences: Set<Int> = emptySet(),
    val sentenceKeywords: Map<Int, List<WordItem>> = emptyMap()
)

data class ToeicUiState(
    val selectedTab: Int = 0,
    val vocabSubTab: Int = 0,
    val practiceHubTab: Int = 0,
    val readingSubMode: Int = 0,
    val selectedMistakeFilter: ErrorCategory? = null,
    val words: List<WordItem> = emptyList(),
    val onlyDueWordsFilter: Boolean = false,
    val selectedWordFamily: List<Pair<String, String>> = emptyList(),
    val selectedTopic: ToeicTopic = ToeicTopic.ALL,
    val selectedCefrFilter: String? = null,
    val selectedPosFilter: String? = null,
    val selectedVocabUnitIndex: Int? = null,
    val skipLearnedWords: Boolean = false,
    val vocabBookmark: VocabBookmark? = null,
    val vocabSearchQuery: String = "",
    val selectedWordId: String? = null,
    val isCardFlipped: Boolean = false,
    val fsrsPreviews: Map<FsrsRating, String> = emptyMap(),
    val allQuestions: List<ToeicQuestion> = emptyList(),
    val paraphrases: List<ParaphrasePair> = emptyList(),
    val grammarGuides: List<GrammarGuide> = emptyList(),
    val collocations: List<ToeicCollocation> = emptyList(),
    val tacticalCards: List<TacticalCard> = emptyList(),
    val attributions: List<LicenseAttribution> = emptyList(),
    val ttsSpeed: Float = 1.0f,
    val preferredAccentIndex: Int = 0, // 0 = US, 1 = UK
    val activePractice: PracticeSessionState? = null,
    val activeSectionCheck: SectionCheckState? = null,
    val activeMicroLesson: ActiveMicroLessonState? = null,
    val activeGrammarLesson: GrammarGuide? = null,
    val activeTacticalCategory: String? = null,
    val activeDictation: SentenceDictationState? = null,
    val showIpaStudio: Boolean = false,
    val textVocabExtractor: TextVocabExtractorState? = null,
    val readingTranslation: ReadingTranslationState? = null,
    val showVisualContextStudio: Boolean = false,
    val activeMock: ActiveMockState? = null,
    val mockResult: MockResultSummary? = null,
    val tappedWordLookup: TappedWordLookupState? = null,
    val showRoadmapDialog: Boolean = false,
    val showLicensesDialog: Boolean = false,
    val studyGoals: StudyGoalSettings = StudyGoalSettings(),
    val showGoalsDialog: Boolean = false,
    val offlinePackStatus: OfflinePackStatus = OfflinePackStatus(),
    val themeMode: Int = 0, // 0: System, 1: Light, 2: Dark
    val autoPlayVocabAudio: Boolean = false,
    val readingFontScale: Float = 1.0f,
    val showOnboarding: Boolean = false,
    val showGlobalSearch: Boolean = false,
    val showLearningTreeDialog: Boolean = false,
    val grammarSubTab: Int = 0, // 0: Cây Lộ trình, 1: Thẻ học Ngữ pháp
    val selectedGrammarIndex: Int = 0,
    val completedGrammarIds: Set<String> = emptySet(),
    val strictUnlockEnabled: Boolean = true,
    val unlockedVocabUnitMax: Int = 0,
    val unlockedGrammarStageMax: Int = 0,
    val vocabUnitUnlockPromptIndex: Int? = null,
    val unlockedRewardBadges: Set<String> = emptySet(),
    val rewardCelebration: RewardCelebrationState? = null,
    val hasUsagePermission: Boolean = false,
    val todayAppMinutes: Int = 0,
    val todayPhoneMinutes: Int = 0,
    val usageHistory: List<LearningRepository.DailyUsageRecord> = emptyList(),
    val showAllDaysUsageDialog: Boolean = false,
    val wallet: WalletState = WalletState(),
    val showShopDialog: Boolean = false,
    val shopSubTab: Int = 0,
    val pendingCooldownGateId: String? = null,
    val pendingCooldownSec: Int = 0,
    val gameSfxEnabled: Boolean = true,
    val handsFreeState: HandsFreeAudioState? = null,
    val aiTutorState: AiTutorState? = null,
    val availableUpdate: AppUpdateInfo? = null,
    val showUpdateDialog: Boolean = false,
    val isCheckingUpdate: Boolean = false,
    val isDownloadingUpdate: Boolean = false,
    val updateDownloadProgress: Int = 0,
    val downloadedApkPath: String? = null,
    val updateErrorMessage: String? = null,
    val toastMessage: String? = null
)

@HiltViewModel
class ToeicViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repository: LearningRepository,
    private val ttsManager: TtsManager,
    private val appUpdateManager: AppUpdateManager,
    private val studyReminderScheduler: StudyReminderScheduler,
    private val offlinePackManager: OfflinePackManager,
    private val aiTutorEngine: AiTutorEngine,
    private val screenTimeTracker: ScreenTimeTracker,
    private val tokenEconomyManager: TokenEconomyManager,
    private val gameSoundManager: GameSoundManager
) : ViewModel() {

    val dailySummary: StateFlow<DailySummary> = repository.observeDailySummary()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DailySummary(0, 10, 0, 0))

    val adaptiveDashboard: StateFlow<AdaptiveDashboard> = repository.observeAdaptiveDashboard()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            AdaptiveDashboard(
                estimatedScore = EstimatedToeicScore(
                    listeningScore = 0,
                    readingScore = 0,
                    totalScore = 0,
                    targetScore = 900,
                    stage = RoadmapStage.FOUNDATION,
                    partPerformances = emptyList()
                ),
                diagnosticCompleted = false,
                dueVocabCount = 0,
                unresolvedMistakesCount = 0,
                topErrorCategory = null,
                errorBreakdown = emptyMap(),
                missions = emptyList(),
                recommendationHeadline = "Đang tải dữ liệu lộ trình TOEIC 900..."
            )
        )

    val dueWordIds: StateFlow<Set<String>> = repository.observeDueWordIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val learnedWordIds: StateFlow<Set<String>> = repository.observeLearnedWordIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val ttsPlaybackState: StateFlow<TtsPlaybackState> = ttsManager.playbackState

    val recentActivities: StateFlow<List<DailyActivityEntity>> = repository.observeRecentDailyActivities()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weakSkills: StateFlow<List<SkillWeakness>> = repository.observeWeakSkills()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mistakes: StateFlow<List<MistakeRecord>> = repository.observeMistakes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lessons: StateFlow<List<LessonSummary>> = repository.observeLessons()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeMockSession: StateFlow<Pair<MockTestSessionRecord, List<ToeicQuestion>>?> =
        repository.observeActiveMockSession()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val completedMockSessions: StateFlow<List<MockTestSessionRecord>> =
        repository.observeCompletedMockSessions()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingSyncCount: StateFlow<Int> = repository.observePendingSyncCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _uiState = MutableStateFlow(ToeicUiState())
    val uiState: StateFlow<ToeicUiState> = _uiState.asStateFlow()

    private var mockTimerJob: Job? = null
    @Volatile
    private var lastUserInteractionEpochMs: Long = System.currentTimeMillis()
    private var sessionCorrectWarmupCount: Int = 0
    private var sessionVocabWarmupCount: Int = 0

    fun markUserActivity() {
        lastUserInteractionEpochMs = System.currentTimeMillis()
    }

    init {
        loadSeedContent()
        checkForAppUpdate(silent = true)
        refreshScreenTime()
    }

    fun openAllDaysUsageDialog() {
        refreshScreenTime()
        _uiState.update { it.copy(showAllDaysUsageDialog = true) }
    }

    fun closeAllDaysUsageDialog() {
        _uiState.update { it.copy(showAllDaysUsageDialog = false) }
    }

    fun createUsageAccessIntent(): android.content.Intent =
        screenTimeTracker.createUsageAccessIntent()

    fun refreshScreenTime(addForegroundSeconds: Int = 0) {
        viewModelScope.launch(Dispatchers.IO) {
            val hasPerm = screenTimeTracker.hasUsageStatsPermission()
            val todayStr = java.time.LocalDate.now().toString()
            val isUserRecentlyActive = (System.currentTimeMillis() - lastUserInteractionEpochMs) <= 180_000L
            if (addForegroundSeconds > 0 && isUserRecentlyActive) {
                repository.addInternalSessionSeconds(addForegroundSeconds)
            }
            if (hasPerm) {
                val measured = screenTimeTracker.queryTodayAndRecentDays(daysBack = 30)
                measured.forEach { day ->
                    repository.upsertDailyUsage(day.date, day.appMinutes, day.phoneMinutes)
                }
            }
            val history = repository.getUsageHistory()
            val todayRec = history.firstOrNull { it.date == todayStr }
            val appMin = todayRec?.appMinutes ?: 0
            val phoneMin = todayRec?.phoneMinutes ?: appMin
            // Anti-idle guard: hourly milestone awards require real active interaction in session
            val completedHours = if (isUserRecentlyActive) (appMin / 60).coerceIn(0, 6) else 0
            val newlyRewardedHour = if (completedHours > 0) repository.tryClaimHourlyReward(todayStr, completedHours) else null

            var celebration: RewardCelebrationState? = null
            var updatedBadges = _uiState.value.unlockedRewardBadges
            if (newlyRewardedHour != null) {
                val xp = 100
                val hourlyTokens = when {
                    newlyRewardedHour >= 3 -> 150
                    newlyRewardedHour == 2 -> 120
                    else -> 100
                }
                repository.awardBonusXp(xp, "Thưởng mốc ${newlyRewardedHour}h học tập")
                val earnedTok = tokenEconomyManager.earnTokens(
                    baseTokens = hourlyTokens,
                    reasonVi = "Học tập trung mốc ${newlyRewardedHour}h hôm nay",
                    streakDays = dailySummary.value.streakDays,
                    allowBooster = false
                )
                tokenEconomyManager.addXpAndCheckRankUps(xp)
                val badgeId = when {
                    newlyRewardedHour >= 3 -> "hourly_3h"
                    newlyRewardedHour == 2 -> "hourly_2h"
                    else -> "hourly_1h"
                }
                updatedBadges = repository.addRewardBadge(badgeId)
                val badgeSpec = RewardCatalog.badges.firstOrNull { it.id == badgeId }
                gameSoundManager.play(GameSfx.RANK_UP)
                celebration = RewardCelebrationState(
                    title = "Đạt mốc $newlyRewardedHour giờ học hôm nay!",
                    subtitle = "Hệ thống tự động ghi nhận thời gian học tập trung của bạn và trao thưởng mốc $newlyRewardedHour giờ.",
                    xpBonus = xp,
                    unlockedBadge = badgeSpec,
                    unlockedNextLabel = "Mốc tiếp theo: ${newlyRewardedHour + 1} giờ (+100 XP · +120 Xu)",
                    tokenBonus = earnedTok,
                    glbModelName = "bitcoin"
                )
            }

            _uiState.update { state ->
                state.copy(
                    hasUsagePermission = hasPerm,
                    todayAppMinutes = appMin,
                    todayPhoneMinutes = phoneMin,
                    usageHistory = history,
                    unlockedRewardBadges = updatedBadges,
                    wallet = tokenEconomyManager.loadWallet(),
                    rewardCelebration = celebration ?: state.rewardCelebration
                )
            }
        }
    }

    val currentAppVersionLabel: String
        get() = "v${appUpdateManager.currentVersionName} (${appUpdateManager.currentVersionCode})"

    fun checkForAppUpdate(silent: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingUpdate = true, updateErrorMessage = null) }
            when (val res = appUpdateManager.checkForUpdate()) {
                is UpdateCheckResult.Available -> {
                    val cachedFile = appUpdateManager.findCachedValidApk(res.info.apkSha256)
                    if (cachedFile != null) {
                        _uiState.update {
                            it.copy(
                                isCheckingUpdate = false,
                                availableUpdate = res.info,
                                downloadedApkPath = cachedFile.absolutePath,
                                updateDownloadProgress = 100,
                                showUpdateDialog = !silent,
                                toastMessage = if (silent) "Đã tải sẵn bản mới v${res.info.versionName}. Chạm thanh thông báo để cài đặt!" else it.toastMessage
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isCheckingUpdate = false,
                                availableUpdate = res.info,
                                showUpdateDialog = !silent
                            )
                        }
                        // Automatically download APK silently in background while user continues studying
                        downloadAndPrepareUpdate()
                    }
                }
                UpdateCheckResult.UpToDate -> {
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            availableUpdate = null,
                            toastMessage = if (silent) it.toastMessage else "Bạn đang dùng phiên bản mới nhất ($currentAppVersionLabel)."
                        )
                    }
                }
                is UpdateCheckResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            updateErrorMessage = if (silent) null else res.message,
                            toastMessage = if (silent) it.toastMessage else res.message
                        )
                    }
                }
            }
        }
    }

    fun openUpdateDialog() {
        _uiState.update { it.copy(showUpdateDialog = true) }
    }

    fun dismissUpdateDialog() {
        _uiState.update { it.copy(showUpdateDialog = false) }
    }

    fun downloadAndPrepareUpdate() {
        val info = _uiState.value.availableUpdate ?: return
        if (_uiState.value.isDownloadingUpdate) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloadingUpdate = true,
                    updateDownloadProgress = 0,
                    updateErrorMessage = null
                )
            }
            val result = appUpdateManager.downloadApk(
                apkUrl = info.apkUrl,
                expectedSha256 = info.apkSha256
            ) { pct ->
                _uiState.update { it.copy(updateDownloadProgress = pct) }
            }
            result.fold(
                onSuccess = { file ->
                    _uiState.update {
                        it.copy(
                            isDownloadingUpdate = false,
                            updateDownloadProgress = 100,
                            downloadedApkPath = file.absolutePath
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isDownloadingUpdate = false,
                            updateErrorMessage = err.localizedMessage ?: "Lỗi tải file APK"
                        )
                    }
                }
            )
        }
    }

    fun canInstallPackages(): Boolean = appUpdateManager.canInstallPackages()

    fun buildInstallIntentOrSettings(): android.content.Intent? {
        val path = _uiState.value.downloadedApkPath ?: return null
        val file = java.io.File(path)
        if (!file.exists()) return null
        return if (appUpdateManager.canInstallPackages()) {
            appUpdateManager.createInstallApkIntent(file)
        } else {
            appUpdateManager.createUnknownSourcesIntent()
        }
    }

    private fun loadSeedContent() {
        viewModelScope.launch(Dispatchers.IO) {
            val words = repository.getSeedWords()
            val questions = repository.getAllToeicQuestions()
            val paraphrases = repository.getParaphrases()
            val grammar = repository.getGrammarGuides()
            val collocations = repository.getCollocations()
            val tacticalCards = repository.getTacticalCards()
            val attributions = repository.getAttributions()
            val goals = repository.getStudyGoalSettings()
            if (goals.reminderEnabled) {
                studyReminderScheduler.scheduleDailyReminder(goals.reminderHour, goals.reminderMinute)
            }
            val strictUnlock = repository.isStrictUnlockEnabled()
            val unlockedVocabMax = repository.getUnlockedVocabUnitMax()
            val rawBookmark = repository.getVocabBookmark()
            val bookmark = if (rawBookmark != null && strictUnlock && rawBookmark.unitIndex > unlockedVocabMax) {
                null
            } else {
                rawBookmark
            }
            val restoredTopic = if (bookmark != null) {
                ToeicTopic.entries.firstOrNull { it.tag == bookmark.topicTag } ?: ToeicTopic.ALL
            } else ToeicTopic.ALL
            val restoredWord = if (bookmark?.wordId != null) {
                words.firstOrNull { it.id == bookmark.wordId }
            } else null
            val initialWord = restoredWord ?: words.firstOrNull()
            val firstId = initialWord?.id
            val previews = if (firstId != null) repository.getFsrsIntervalPreviews(firstId) else emptyMap()
            val family = if (initialWord != null) repository.getWordFamily(initialWord.lemma) else emptyList()
            _uiState.update {
                it.copy(
                    words = words,
                    selectedTopic = if (restoredWord != null) restoredTopic else ToeicTopic.ALL,
                    selectedCefrFilter = if (restoredWord != null) bookmark?.cefrFilter else null,
                    selectedPosFilter = if (restoredWord != null) bookmark?.posFilter else null,
                    selectedVocabUnitIndex = if (restoredWord != null) bookmark?.unitIndex else 0,
                    vocabBookmark = bookmark,
                    selectedWordId = firstId,
                    fsrsPreviews = previews,
                    selectedWordFamily = family,
                    allQuestions = questions,
                    paraphrases = paraphrases,
                    grammarGuides = grammar,
                    collocations = collocations,
                    tacticalCards = tacticalCards,
                    attributions = attributions,
                    studyGoals = goals,
                    themeMode = repository.getThemeMode(),
                    autoPlayVocabAudio = repository.getAutoPlayVocabAudio(),
                    readingFontScale = repository.getReadingFontScale(),
                    showOnboarding = !repository.isOnboardingCompleted(),
                    completedGrammarIds = repository.getCompletedGrammarIds(),
                    strictUnlockEnabled = repository.isStrictUnlockEnabled(),
                    unlockedVocabUnitMax = repository.getUnlockedVocabUnitMax(),
                    unlockedGrammarStageMax = repository.getUnlockedGrammarStageMax(),
                    unlockedRewardBadges = repository.getUnlockedRewardBadges(),
                    gameSfxEnabled = gameSoundManager.soundEnabled
                )
            }
            val totalXp = repository.getTotalActivityXp()
            val unlockedUnits = repository.getUnlockedVocabUnitMax() + repository.getUnlockedGrammarStageMax()
            tokenEconomyManager.migrateLegacyUserIfNeeded(totalXp, unlockedUnits)
            val acts = recentActivities.value
            val todayAct = acts.firstOrNull { it.activityDate == java.time.LocalDate.now().toString() }
            val yestAct = acts.firstOrNull { it.activityDate == java.time.LocalDate.now().minusDays(1).toString() }
            val contractMsg = tokenEconomyManager.evaluateFocusContractIfNeeded(
                todayXp = todayAct?.xpEarned ?: 0,
                dailyGoalXp = goals.dailyTargetXp,
                yesterdayXp = yestAct?.xpEarned ?: 0,
                streakDays = dailySummary.value.streakDays
            )
            _uiState.update { state ->
                state.copy(
                    wallet = tokenEconomyManager.loadWallet(),
                    toastMessage = contractMsg ?: state.toastMessage
                )
            }
        }
    }

    private fun syncWalletAndHandleRankUps(xpDelta: Int = 0, extraCelebration: RewardCelebrationState? = null) {
        val rankUps = if (xpDelta > 0) tokenEconomyManager.addXpAndCheckRankUps(xpDelta) else emptyList()
        val acts = recentActivities.value
        val todayStr = java.time.LocalDate.now().toString()
        val yestStr = java.time.LocalDate.now().minusDays(1).toString()
        val todayActXp = (acts.firstOrNull { it.activityDate == todayStr }?.xpEarned ?: 0) + xpDelta
        val yestActXp = acts.firstOrNull { it.activityDate == yestStr }?.xpEarned ?: 0
        val contractMsg = tokenEconomyManager.evaluateFocusContractIfNeeded(
            todayXp = todayActXp,
            dailyGoalXp = _uiState.value.studyGoals.dailyTargetXp,
            yesterdayXp = yestActXp,
            streakDays = dailySummary.value.streakDays
        )
        if (contractMsg != null) {
            gameSoundManager.play(GameSfx.COIN)
        }
        val updatedWallet = tokenEconomyManager.loadWallet()
        val rankCelebration = rankUps.lastOrNull()?.let { tier ->
            gameSoundManager.play(GameSfx.RANK_UP)
            RewardCelebrationState(
                title = "Thăng hạng Rank ${tier.rank}: ${tier.titleVi}!",
                subtitle = "Chúc mừng bạn đã vượt mốc ${tier.minXp} XP! ${tier.unlockFeatureVi}.",
                xpBonus = 0,
                unlockedBadge = null,
                unlockedNextLabel = "Thưởng: +${tier.bonusTokens} Xu",
                tokenBonus = tier.bonusTokens,
                glbModelName = "bitcoin"
            )
        }
        _uiState.update { state ->
            state.copy(
                wallet = updatedWallet,
                rewardCelebration = extraCelebration ?: rankCelebration ?: state.rewardCelebration,
                toastMessage = contractMsg ?: state.toastMessage
            )
        }
    }

    fun selectTab(index: Int) {
        markUserActivity()
        ttsManager.stop()
        val cur = _uiState.value
        if (cur.selectedTab == index) {
            when (index) {
                1 -> _uiState.update { it.copy(vocabSubTab = 0) }
                2 -> _uiState.update { it.copy(grammarSubTab = 0) }
                3 -> _uiState.update { it.copy(practiceHubTab = 0) }
                else -> Unit
            }
        } else {
            _uiState.update { it.copy(selectedTab = index) }
        }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun updateTargetScore(targetScore: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateTargetScore(targetScore)
            _uiState.update { it.copy(toastMessage = "Đã đặt mục tiêu TOEIC mới: $targetScore/990") }
        }
    }

    fun startSkillTagPractice(skillTag: String) {
        val matching = _uiState.value.allQuestions.filter {
            it.skillTag.equals(skillTag, ignoreCase = true)
        }
        if (matching.isEmpty()) {
            showToast("Chưa có câu hỏi thuộc kỹ năng '$skillTag'.")
            return
        }
        val grouped = matching.groupBy { it.groupId.ifBlank { it.id } }.values.shuffled()
        val acc = mutableListOf<ToeicQuestion>()
        for (g in grouped) {
            if (acc.isNotEmpty() && acc.size + g.size > 10) continue
            acc += g.sortedBy { it.id }
            if (acc.size >= 8) break
        }
        val finalQs = if (acc.isEmpty()) grouped.first().sortedBy { it.id } else acc
        launchPractice(
            title = "Khắc phục · $skillTag",
            questions = finalQs,
            sessionMode = "practice",
            isSpeedDrill = false
        )
    }

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val res = repository.importBackupJson(rawJson)
                _uiState.update {
                    it.copy(
                        toastMessage = "Đã khôi phục ${res.vocabRestored} từ FSRS, ${res.attemptsRestored} lượt câu, ${res.mistakesRestored} sổ lỗi, ${res.mocksRestored} đề thi!"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(toastMessage = "Khôi phục thất bại: ${e.localizedMessage ?: "Tệp JSON không hợp lệ"}")
                }
            }
        }
    }

    // ==========================
    // AUDIO & TTS
    // ==========================
    fun setTtsSpeed(speed: Float) {
        _uiState.update { it.copy(ttsSpeed = speed) }
    }

    fun togglePreferredAccent() {
        val next = if (_uiState.value.preferredAccentIndex == 0) 1 else 0
        val label = if (next == 0) "Anh - Mỹ (US)" else "Anh - Anh (UK)"
        _uiState.update { it.copy(preferredAccentIndex = next, toastMessage = "Giọng đọc: $label") }
    }

    fun speak(text: String) {
        ttsManager.speak(
            text = text,
            speed = _uiState.value.ttsSpeed,
            accentIndex = _uiState.value.preferredAccentIndex
        )
    }

    fun speakDialogue(audioText: String) {
        ttsManager.speakDialogue(
            rawAudioText = audioText,
            speed = _uiState.value.ttsSpeed,
            preferredAccentIndex = _uiState.value.preferredAccentIndex
        )
    }

    fun speakQuestionAudio(q: ToeicQuestion) {
        val speed = _uiState.value.ttsSpeed
        val accent = _uiState.value.preferredAccentIndex
        when (q.part) {
            ToeicPart.PART_3, ToeicPart.PART_4 -> ttsManager.speakDialogue(q.audioText, speed = speed, preferredAccentIndex = accent)
            ToeicPart.PART_1 -> {
                val segments = ttsManager.parseDialogueLines(q.audioText)
                if (segments.size > 1) ttsManager.speakWithPauses(segments, speed = speed, pauseMs = 380L, accentIndex = accent)
                else ttsManager.speak(q.audioText, speed = speed, accentIndex = accent)
            }
            ToeicPart.PART_2 -> {
                val cleanPrompt = q.audioText.ifBlank { q.prompt }
                val optSegments = q.options.mapIndexed { idx, opt -> "${'A' + idx}. $opt" }
                ttsManager.speakWithPauses(listOf(cleanPrompt) + optSegments, speed = speed, pauseMs = 420L, accentIndex = accent)
            }
            else -> ttsManager.speak(q.audioText.ifBlank { q.prompt }, speed = speed, accentIndex = accent)
        }
    }

    fun playMockAudio(q: ToeicQuestion) {
        val mock = _uiState.value.activeMock ?: return
        val groupKey = q.groupId.ifBlank { q.id }
        if (groupKey in mock.playedAudioGroupIds) {
            _uiState.update { it.copy(toastMessage = "Phòng thi thật TOEIC chỉ phát audio 1 lần cho mỗi câu/đoạn.") }
            return
        }
        _uiState.update {
            it.copy(activeMock = mock.copy(playedAudioGroupIds = mock.playedAudioGroupIds + groupKey))
        }
        speakQuestionAudio(q)
    }

    fun stopAudio() {
        ttsManager.stop()
    }

    fun parseDialogueLines(audioText: String): List<String> = ttsManager.parseDialogueLines(audioText)

    // ==========================
    // VOCABULARY & FSRS
    // ==========================
    fun selectTopic(topic: ToeicTopic) {
        val dueIds = dueWordIds.value
        _uiState.update { state ->
            val filtered = filterWords(
                words = state.words,
                topic = topic,
                cefr = state.selectedCefrFilter,
                pos = state.selectedPosFilter,
                query = state.vocabSearchQuery,
                onlyDue = state.onlyDueWordsFilter,
                dueWordIds = dueIds
            )
            state.copy(
                selectedTopic = topic,
                selectedWordId = filtered.firstOrNull()?.id ?: state.selectedWordId,
                isCardFlipped = false
            )
        }
        refreshSelectedWordPreviews()
    }

    fun openDueFsrsVocabulary() {
        val dueIds = dueWordIds.value
        _uiState.update { state ->
            val filtered = filterWords(
                words = state.words,
                topic = ToeicTopic.ALL,
                onlyDue = true,
                dueWordIds = dueIds
            )
            state.copy(
                selectedTab = 1,
                vocabSubTab = 1,
                onlyDueWordsFilter = true,
                selectedTopic = ToeicTopic.ALL,
                selectedCefrFilter = null,
                selectedPosFilter = null,
                vocabSearchQuery = "",
                selectedWordId = filtered.firstOrNull()?.id ?: state.selectedWordId,
                isCardFlipped = false
            )
        }
        refreshSelectedWordPreviews()
    }

    fun setOnlyDueWordsFilter(onlyDue: Boolean) {
        val dueIds = dueWordIds.value
        _uiState.update { state ->
            val filtered = filterWords(
                words = state.words,
                topic = state.selectedTopic,
                cefr = state.selectedCefrFilter,
                pos = state.selectedPosFilter,
                query = state.vocabSearchQuery,
                onlyDue = onlyDue,
                dueWordIds = dueIds
            )
            state.copy(
                onlyDueWordsFilter = onlyDue,
                selectedWordId = filtered.firstOrNull()?.id ?: state.selectedWordId,
                isCardFlipped = false
            )
        }
        refreshSelectedWordPreviews()
    }

    fun accessibleWordsSlice(
        words: List<WordItem>,
        topic: ToeicTopic,
        cefr: String? = null,
        pos: String? = null,
        query: String = "",
        onlyDue: Boolean = false,
        dueWordIds: Set<String> = emptySet(),
        strictUnlock: Boolean = _uiState.value.strictUnlockEnabled,
        unlockedUnitMax: Int = _uiState.value.unlockedVocabUnitMax
    ): List<WordItem> {
        if (onlyDue) {
            return filterWords(words, topic, cefr, pos, query, onlyDue = true, dueWordIds = dueWordIds)
        }
        val branchAll = filterWords(words, topic, cefr, pos, query = "")
        val capped = if (strictUnlock) {
            branchAll.take(((unlockedUnitMax + 1) * VOCAB_UNIT_SIZE).coerceAtLeast(VOCAB_UNIT_SIZE))
        } else {
            branchAll
        }
        return if (query.isBlank()) capped else filterWords(capped, ToeicTopic.ALL, null, null, query)
    }

    fun openVocabBranch(
        topic: ToeicTopic = ToeicTopic.ALL,
        cefr: String? = null,
        pos: String? = null
    ) {
        val state = _uiState.value
        val reqMax = VocabUnlockRules.requiredUnitMaxForBranch(topic, cefr, pos)
        if (!VocabUnlockRules.isUnlocked(state.strictUnlockEnabled, state.unlockedVocabUnitMax, reqMax)) {
            val branchLabel = buildString {
                append(if (topic == ToeicTopic.ALL) "nhánh này" else topic.labelVi)
                cefr?.let { append(" ($it)") }
                pos?.let { append(" ($it)") }
            }
            showToast(VocabUnlockRules.lockToastMessage(reqMax, branchLabel))
            return
        }
        val learned = learnedWordIds.value
        val filtered = accessibleWordsSlice(state.words, topic, cefr, pos)
        val bookmark = state.vocabBookmark
        val bookmarkMatches = bookmark != null &&
            bookmark.topicTag == topic.tag &&
            bookmark.cefrFilter == cefr &&
            bookmark.posFilter == pos &&
            filtered.any { it.id == bookmark.wordId }

        val targetWord = if (bookmarkMatches) {
            filtered.firstOrNull { it.id == bookmark!!.wordId }
        } else {
            filtered.firstOrNull { it.id !in learned } ?: filtered.firstOrNull()
        }
        val targetIdx = if (targetWord != null) filtered.indexOfFirst { it.id == targetWord.id }.coerceAtLeast(0) else 0
        val unitIdx = targetIdx / VOCAB_UNIT_SIZE

        _uiState.update {
            it.copy(
                selectedTab = 1,
                vocabSubTab = 1,
                onlyDueWordsFilter = false,
                selectedTopic = topic,
                selectedCefrFilter = cefr,
                selectedPosFilter = pos,
                selectedVocabUnitIndex = unitIdx,
                vocabSearchQuery = "",
                selectedWordId = targetWord?.id ?: it.selectedWordId,
                isCardFlipped = false
            )
        }
        if (targetWord != null) {
            persistVocabBookmark(topic, cefr, pos, unitIdx, targetWord)
        }
        refreshSelectedWordPreviews()
    }

    fun openVocabUnit(
        topic: ToeicTopic = _uiState.value.selectedTopic,
        cefr: String? = _uiState.value.selectedCefrFilter,
        pos: String? = _uiState.value.selectedPosFilter,
        unitIndex: Int
    ) {
        val state = _uiState.value
        if (state.strictUnlockEnabled && unitIndex > state.unlockedVocabUnitMax) {
            showToast("Hãy hoàn thành Unit ${state.unlockedVocabUnitMax + 1} rồi Kiểm tra hoặc dùng 60 Xu để mở Unit ${unitIndex + 1}!")
            return
        }
        val learned = learnedWordIds.value
        val filtered = filterWords(state.words, topic, cefr, pos, "")
        if (filtered.isEmpty()) return
        val safeUnit = unitIndex.coerceIn(0, ((filtered.size - 1) / VOCAB_UNIT_SIZE).coerceAtLeast(0))
        val fromIdx = safeUnit * VOCAB_UNIT_SIZE
        val toIdx = minOf(filtered.size, fromIdx + VOCAB_UNIT_SIZE)
        val unitWords = filtered.subList(fromIdx, toIdx)
        val targetWord = unitWords.firstOrNull { it.id !in learned } ?: unitWords.firstOrNull()

        _uiState.update {
            it.copy(
                selectedTab = 1,
                vocabSubTab = 1,
                onlyDueWordsFilter = false,
                selectedTopic = topic,
                selectedCefrFilter = cefr,
                selectedPosFilter = pos,
                selectedVocabUnitIndex = safeUnit,
                vocabSearchQuery = "",
                selectedWordId = targetWord?.id ?: it.selectedWordId,
                isCardFlipped = false
            )
        }
        if (targetWord != null) {
            persistVocabBookmark(topic, cefr, pos, safeUnit, targetWord)
        }
        refreshSelectedWordPreviews()
    }

    fun resumeLastVocabSession() {
        val state = _uiState.value
        val bookmark = state.vocabBookmark ?: repository.getVocabBookmark()
        if (bookmark == null) {
            openVocabUnit(ToeicTopic.ALL, null, null, 0)
            return
        }
        val topic = ToeicTopic.entries.firstOrNull { it.tag == bookmark.topicTag } ?: ToeicTopic.ALL
        if (state.strictUnlockEnabled && bookmark.unitIndex > state.unlockedVocabUnitMax) {
            openVocabUnit(topic, bookmark.cefrFilter, bookmark.posFilter, state.unlockedVocabUnitMax)
            return
        }
        _uiState.update { s ->
            val exists = s.words.any { it.id == bookmark.wordId }
            val fallback = s.words.firstOrNull()
            s.copy(
                selectedTab = 1,
                vocabSubTab = 1,
                onlyDueWordsFilter = false,
                selectedTopic = topic,
                selectedCefrFilter = bookmark.cefrFilter,
                selectedPosFilter = bookmark.posFilter,
                selectedVocabUnitIndex = bookmark.unitIndex,
                vocabSearchQuery = "",
                selectedWordId = if (exists) bookmark.wordId else fallback?.id,
                isCardFlipped = false
            )
        }
        refreshSelectedWordPreviews()
    }

    fun toggleSkipLearnedWords() {
        _uiState.update { it.copy(skipLearnedWords = !it.skipLearnedWords) }
    }

    private fun persistVocabBookmark(
        topic: ToeicTopic,
        cefr: String?,
        pos: String?,
        unitIndex: Int,
        word: WordItem
    ) {
        val bm = VocabBookmark(
            topicTag = topic.tag,
            cefrFilter = cefr,
            posFilter = pos,
            unitIndex = unitIndex,
            wordId = word.id,
            wordLemma = word.lemma,
            updatedAtMs = System.currentTimeMillis()
        )
        _uiState.update { it.copy(vocabBookmark = bm) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveVocabBookmark(bm)
            ToeicAppWidgetProvider.refreshAll(appContext)
        }
    }

    fun updateVocabSearch(query: String) {
        val dueIds = dueWordIds.value
        _uiState.update { state ->
            val filtered = accessibleWordsSlice(
                words = state.words,
                topic = state.selectedTopic,
                cefr = state.selectedCefrFilter,
                pos = state.selectedPosFilter,
                query = query,
                onlyDue = state.onlyDueWordsFilter,
                dueWordIds = dueIds,
                strictUnlock = state.strictUnlockEnabled,
                unlockedUnitMax = state.unlockedVocabUnitMax
            )
            state.copy(
                vocabSearchQuery = query,
                selectedWordId = filtered.firstOrNull()?.id ?: state.selectedWordId,
                isCardFlipped = false
            )
        }
        refreshSelectedWordPreviews()
    }

    private fun rewardStudiedWord(word: WordItem?) {
        if (word == null) return
        val earnedTok = tokenEconomyManager.earnVocabWord(word.id, dailySummary.value.streakDays)
        if (earnedTok > 0) {
            gameSoundManager.play(GameSfx.COIN, 0.45f)
            sessionVocabWarmupCount++
            if (sessionVocabWarmupCount >= 5) {
                val qw = tokenEconomyManager.tryClaimQuickWinWarmup(dailySummary.value.streakDays)
                if (qw != null) {
                    _uiState.update { it.copy(toastMessage = "Khởi động Thần tốc 5 từ: +$qw Xu Bitcoin thưởng nóng!") }
                }
            }
        }
        syncWalletAndHandleRankUps(xpDelta = if (earnedTok > 0) 2 else 0)
    }

    fun selectWord(wordId: String) {
        markUserActivity()
        val state = _uiState.value
        val allInBranch = filterWords(
            words = state.words,
            topic = state.selectedTopic,
            cefr = state.selectedCefrFilter,
            pos = state.selectedPosFilter,
            query = "",
            onlyDue = state.onlyDueWordsFilter,
            dueWordIds = dueWordIds.value
        )
        val rawIdx = allInBranch.indexOfFirst { it.id == wordId }
        if (state.strictUnlockEnabled && !state.onlyDueWordsFilter && rawIdx >= 0 && rawIdx / VOCAB_UNIT_SIZE > state.unlockedVocabUnitMax) {
            showToast("Phần ${rawIdx / VOCAB_UNIT_SIZE + 1} đang khóa! Hãy học xong Phần ${state.unlockedVocabUnitMax + 1} rồi kiểm tra hoặc mở bằng Xu.")
            return
        }
        val filtered = accessibleWordsSlice(
            words = state.words,
            topic = state.selectedTopic,
            cefr = state.selectedCefrFilter,
            pos = state.selectedPosFilter,
            query = state.vocabSearchQuery,
            onlyDue = state.onlyDueWordsFilter,
            dueWordIds = dueWordIds.value
        )
        val idx = filtered.indexOfFirst { it.id == wordId }
        val unitIdx = if (idx >= 0) idx / VOCAB_UNIT_SIZE else (state.selectedVocabUnitIndex ?: 0)
        _uiState.update {
            it.copy(
                selectedWordId = wordId,
                selectedVocabUnitIndex = unitIdx,
                isCardFlipped = false
            )
        }
        val word = state.words.firstOrNull { it.id == wordId }
        if (word != null && !state.onlyDueWordsFilter && state.vocabSearchQuery.isBlank()) {
            persistVocabBookmark(state.selectedTopic, state.selectedCefrFilter, state.selectedPosFilter, unitIdx, word)
        }
        refreshSelectedWordPreviews()
    }

    fun previousWord() {
        val state = _uiState.value
        val filtered = accessibleWordsSlice(
            words = state.words,
            topic = state.selectedTopic,
            cefr = state.selectedCefrFilter,
            pos = state.selectedPosFilter,
            query = state.vocabSearchQuery,
            onlyDue = state.onlyDueWordsFilter,
            dueWordIds = dueWordIds.value
        )
        if (filtered.isEmpty()) return
        val idx = filtered.indexOfFirst { it.id == state.selectedWordId }.coerceAtLeast(0)
        val prevIdx = if (idx - 1 < 0) filtered.lastIndex else idx - 1
        selectWord(filtered[prevIdx].id)
    }

    fun nextWord() {
        val state = _uiState.value
        val dueIds = dueWordIds.value
        val filtered = accessibleWordsSlice(
            words = state.words,
            topic = state.selectedTopic,
            cefr = state.selectedCefrFilter,
            pos = state.selectedPosFilter,
            query = state.vocabSearchQuery,
            onlyDue = state.onlyDueWordsFilter,
            dueWordIds = dueIds
        )
        if (filtered.isEmpty()) return
        val idx = filtered.indexOfFirst { it.id == state.selectedWordId }.coerceAtLeast(0)
        val studiedWord = filtered.getOrNull(idx)
        val alreadyLearned = learnedWordIds.value
        var justLearnedCurrent = false
        if (studiedWord != null && state.isCardFlipped) {
            rewardStudiedWord(studiedWord)
            if (studiedWord.id !in alreadyLearned) {
                justLearnedCurrent = true
                viewModelScope.launch(Dispatchers.IO) {
                    repository.recordWordReview(studiedWord.id, FsrsRating.GOOD)
                }
            }
        }

        val allBranch = filterWords(state.words, state.selectedTopic, state.selectedCefrFilter, state.selectedPosFilter, "")
        val isAtFrontierEnd = state.strictUnlockEnabled && !state.onlyDueWordsFilter &&
            idx >= filtered.lastIndex && filtered.size < allBranch.size

        if (isAtFrontierEnd) {
            val frontierUnit = state.unlockedVocabUnitMax
            val unitStart = frontierUnit * VOCAB_UNIT_SIZE
            val unitSlice = filtered.subList(unitStart.coerceAtMost(filtered.size), filtered.size)
            val learnedInUnit = unitSlice.count { it.id in alreadyLearned || (justLearnedCurrent && it.id == studiedWord?.id) }
            val requiredToPass = minOf(10, unitSlice.size)
            if (learnedInUnit >= requiredToPass) {
                _uiState.update { it.copy(vocabUnitUnlockPromptIndex = frontierUnit, isCardFlipped = false) }
            } else {
                _uiState.update {
                    it.copy(
                        isCardFlipped = false,
                        toastMessage = "Đã học $learnedInUnit/${unitSlice.size} từ trong Phần ${frontierUnit + 1}. Hãy lật thẻ học từ mới để mở khóa Phần ${frontierUnit + 2}!"
                    )
                }
            }
            return
        }

        val nextIdx = (idx + 1) % filtered.size
        selectWord(filtered[nextIdx].id)
    }

    fun dismissVocabUnlockPrompt() {
        _uiState.update { it.copy(vocabUnitUnlockPromptIndex = null) }
    }

    fun flipCard() {
        markUserActivity()
        gameSoundManager.play(GameSfx.FLIP, 0.65f)
        val state = _uiState.value
        val flippingToBack = !state.isCardFlipped
        _uiState.update { it.copy(isCardFlipped = flippingToBack) }
        if (flippingToBack) {
            val word = state.words.firstOrNull { it.id == state.selectedWordId }
            rewardStudiedWord(word)
        }
    }

    private fun refreshSelectedWordPreviews() {
        val state = _uiState.value
        val word = state.words.firstOrNull { it.id == state.selectedWordId } ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val previews = repository.getFsrsIntervalPreviews(word.id)
            val family = repository.getWordFamily(word.lemma)
            _uiState.update { it.copy(fsrsPreviews = previews, selectedWordFamily = family) }
        }
    }

    fun submitFsrsReview(rating: FsrsRating) {
        markUserActivity()
        val state = _uiState.value
        val dueIds = dueWordIds.value
        val filtered = filterWords(
            words = state.words,
            topic = state.selectedTopic,
            cefr = state.selectedCefrFilter,
            pos = state.selectedPosFilter,
            query = state.vocabSearchQuery,
            onlyDue = state.onlyDueWordsFilter,
            dueWordIds = dueIds
        )
        val idx = filtered.indexOfFirst { it.id == state.selectedWordId }.coerceAtLeast(0)
        val word = filtered.getOrNull(idx) ?: return
        rewardStudiedWord(word)

        viewModelScope.launch(Dispatchers.IO) {
            repository.recordWordReview(word.id, rating)
            val remainingDue = if (state.onlyDueWordsFilter) dueIds - word.id else dueIds
            val nextPool = filterWords(
                words = state.words,
                topic = state.selectedTopic,
                cefr = state.selectedCefrFilter,
                pos = state.selectedPosFilter,
                query = state.vocabSearchQuery,
                onlyDue = state.onlyDueWordsFilter,
                dueWordIds = remainingDue
            )
            val nextWord = if (state.onlyDueWordsFilter) {
                nextPool.firstOrNull()
            } else {
                filtered.getOrNull((idx + 1) % filtered.size.coerceAtLeast(1))
            }
            val nextIdx = if (nextWord != null) filtered.indexOfFirst { it.id == nextWord.id }.coerceAtLeast(0) else 0
            val nextUnitIdx = nextIdx / VOCAB_UNIT_SIZE
            val nextPreviews = if (nextWord != null) repository.getFsrsIntervalPreviews(nextWord.id) else emptyMap()
            val nextFamily = if (nextWord != null) repository.getWordFamily(nextWord.lemma) else emptyList()
            val updatedBookmark = if (nextWord != null && !state.onlyDueWordsFilter && state.vocabSearchQuery.isBlank()) {
                VocabBookmark(
                    topicTag = state.selectedTopic.tag,
                    cefrFilter = state.selectedCefrFilter,
                    posFilter = state.selectedPosFilter,
                    unitIndex = nextUnitIdx,
                    wordId = nextWord.id,
                    wordLemma = nextWord.lemma,
                    updatedAtMs = System.currentTimeMillis()
                ).also { repository.saveVocabBookmark(it) }
            } else state.vocabBookmark
            _uiState.update {
                it.copy(
                    selectedWordId = nextWord?.id,
                    selectedVocabUnitIndex = if (!state.onlyDueWordsFilter) nextUnitIdx else it.selectedVocabUnitIndex,
                    vocabBookmark = updatedBookmark,
                    isCardFlipped = false,
                    fsrsPreviews = nextPreviews,
                    selectedWordFamily = nextFamily
                )
            }
        }
    }

    fun filterWords(
        words: List<WordItem>,
        topic: ToeicTopic,
        cefr: String? = null,
        pos: String? = null,
        query: String = "",
        onlyDue: Boolean = false,
        dueWordIds: Set<String> = emptySet()
    ): List<WordItem> {
        val ftsMatches = if (query.trim().length >= 2) repository.searchWordIdsFts(query) else emptySet()
        val filtered = words.filter { w ->
            val matchesDue = !onlyDue || w.id in dueWordIds
            val matchesTopic = topic == ToeicTopic.ALL || topic.tag in w.topicTags
            val matchesCefr = cefr == null || when (cefr) {
                "A1-A2" -> w.cefrLevel in setOf("A1", "A2")
                "B1-B2" -> w.cefrLevel in setOf("B1", "B2")
                "C1-C2" -> w.cefrLevel in setOf("C1", "C2")
                else -> w.cefrLevel.equals(cefr, ignoreCase = true)
            }
            val matchesPos = pos == null || w.pos.contains(pos, ignoreCase = true)
            val matchesQuery = query.isBlank() ||
                w.id in ftsMatches ||
                w.lemma.contains(query, ignoreCase = true) ||
                w.viMeaning.contains(query, ignoreCase = true)
            matchesDue && matchesTopic && matchesCefr && matchesPos && matchesQuery
        }
        // Deduplicate homographs by lemma (e.g., mail noun/verb) keeping the richest entry
        val byLemma = LinkedHashMap<String, WordItem>(filtered.size)
        for (w in filtered) {
            val key = w.lemma.trim().lowercase()
            val existing = byLemma[key]
            if (existing == null) {
                byLemma[key] = w
            } else {
                val existingScore = (if (existing.imagePath.isNotBlank()) 2 else 0) + if (existing.exampleEn.isNotBlank()) 1 else 0
                val newScore = (if (w.imagePath.isNotBlank()) 2 else 0) + if (w.exampleEn.isNotBlank()) 1 else 0
                if (newScore > existingScore) byLemma[key] = w
            }
        }
        return byLemma.values.toList()
    }

    // ==========================
    // TAP-TO-LOOKUP IN PASSAGES
    // ==========================
    fun lookupTappedWord(surface: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val word = repository.lookupWordBySurface(surface)
            val family = if (word != null) repository.getWordFamily(word.id) else emptyList()
            val lemmaLower = (word?.lemma ?: surface).trim().lowercase()
            val cols = if (lemmaLower.length >= 3) {
                _uiState.value.collocations.filter {
                    it.phrase.contains(lemmaLower, ignoreCase = true)
                }.take(3)
            } else emptyList()
            val paras = if (lemmaLower.length >= 3) {
                _uiState.value.paraphrases.filter {
                    it.termA.contains(lemmaLower, ignoreCase = true) ||
                        it.termB.contains(lemmaLower, ignoreCase = true)
                }.take(3)
            } else emptyList()
            _uiState.update {
                it.copy(
                    tappedWordLookup = TappedWordLookupState(
                        query = surface,
                        word = word,
                        wordFamily = family,
                        relatedCollocations = cols,
                        relatedParaphrases = paras
                    )
                )
            }
        }
    }

    fun dismissWordLookup() {
        _uiState.update { it.copy(tappedWordLookup = null) }
    }

    fun saveTappedWordToFsrs() {
        val word = _uiState.value.tappedWordLookup?.word ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveWordToFsrsQueue(word.id)
            _uiState.update {
                it.copy(
                    tappedWordLookup = it.tappedWordLookup?.copy(savedToFsrs = true),
                    toastMessage = "Đã lưu '${word.lemma}' vào hàng đợi FSRS!"
                )
            }
        }
    }

    // ==========================
    // PRACTICE RUNNER (PART 1-7)
    // ==========================
    fun startPartPractice(part: ToeicPart, count: Int = 10, isSpeedDrill: Boolean = false) {
        val pool = _uiState.value.allQuestions.filter { it.part == part }
        val selected = if (part in setOf(ToeicPart.PART_3, ToeicPart.PART_4, ToeicPart.PART_6, ToeicPart.PART_7)) {
            val groups = pool.groupBy { it.groupId.ifBlank { it.id } }.values.shuffled()
            val acc = mutableListOf<ToeicQuestion>()
            for (g in groups) {
                if (acc.isNotEmpty() && acc.size + g.size > count + 2) continue
                acc += g.sortedBy { it.id }
                if (acc.size >= count) break
            }
            if (acc.isEmpty() && groups.isNotEmpty()) groups.first().sortedBy { it.id } else acc
        } else {
            pool.shuffled().take(count)
        }
        launchPractice(
            title = if (isSpeedDrill) "Speed Drill · ${part.titleVi}" else part.titleVi,
            questions = selected,
            sessionMode = "practice",
            isSpeedDrill = isSpeedDrill
        )
    }

    fun startSingleQuestionPractice(question: ToeicQuestion) {
        val group = if (question.groupId.isNotBlank()) {
            _uiState.value.allQuestions.filter { it.groupId == question.groupId }.sortedBy { it.id }
        } else {
            listOf(question)
        }
        val list = if (group.isEmpty()) listOf(question) else group
        launchPractice(
            title = question.part.titleVi,
            questions = list,
            sessionMode = "practice",
            isSpeedDrill = false
        )
    }

    fun startMistakeBatchPractice(questions: List<ToeicQuestion>, title: String) {
        val ordered = questions.distinctBy { it.id }.take(15)
        if (ordered.isEmpty()) return
        launchPractice(
            title = title,
            questions = ordered,
            sessionMode = "mistake_review",
            isSpeedDrill = false
        )
    }

    fun startQuick10() {
        val all = _uiState.value.allQuestions
        val mixed = (
            all.filter { it.part == ToeicPart.PART_2 }.shuffled().take(3) +
                all.filter { it.part == ToeicPart.PART_5 }.shuffled().take(4) +
                all.filter { it.part == ToeicPart.PART_7 }.shuffled().take(3)
            )
        launchPractice("Luyện nhanh 10 câu (Mixed)", mixed, "practice", false)
    }

    fun startSimilarMistakeDrill(question: ToeicQuestion) {
        val similar = repository.buildSimilarQuestions(question, count = 6)
        val combined = (listOf(question) + similar).distinctBy { it.id }
        launchPractice(
            title = "Luyện câu tương tự · ${question.skillTag}",
            questions = combined,
            sessionMode = "mistake_review",
            isSpeedDrill = false
        )
    }

    private fun launchPractice(
        title: String,
        questions: List<ToeicQuestion>,
        sessionMode: String,
        isSpeedDrill: Boolean
    ) {
        if (questions.isEmpty()) {
            _uiState.update { it.copy(toastMessage = "Chưa có câu hỏi phù hợp trong ngân hàng đề.") }
            return
        }
        ttsManager.stop()
        _uiState.update {
            it.copy(
                activePractice = PracticeSessionState(
                    sessionId = UUID.randomUUID().toString(),
                    title = title,
                    sessionMode = sessionMode,
                    questions = questions,
                    questionStartedAtMs = System.currentTimeMillis(),
                    isSpeedDrill = isSpeedDrill
                )
            )
        }
    }

    fun selectPracticeOption(optionIndex: Int) {
        markUserActivity()
        val active = _uiState.value.activePractice ?: return
        if (active.selectedOption != null) return
        val q = active.questions.getOrNull(active.currentIndex) ?: return
        val now = System.currentTimeMillis()
        val rawElapsedMs = (now - active.questionStartedAtMs).coerceAtLeast(0L)
        val elapsedMs = rawElapsedMs.coerceAtLeast(500L)
        val isCorrect = optionIndex == q.correctIndex
        val nextCombo = if (isCorrect) active.comboStreak + 1 else 0
        val minHumanMs = if (q.part == ToeicPart.PART_1 || q.part == ToeicPart.PART_2) 900L else 1200L
        val isSpamTooFast = rawElapsedMs < minHumanMs
        val baseTok = if (isCorrect && !isSpamTooFast) (if (nextCombo >= 5) 8 else 5) else 0
        val precisionMult = if (baseTok > 0) {
            EconomyMath.precisionComboMultiplier(nextCombo, rawElapsedMs, q.part.targetSecondsPerQuestion)
        } else 1.0
        val earnedTok = if (baseTok > 0) {
            tokenEconomyManager.earnTokens(
                baseTokens = baseTok,
                reasonVi = if (nextCombo >= 5) "Fever ${nextCombo}x Luyện tập Part ${q.part.code}" else "Trả lời đúng Part ${q.part.code}",
                streakDays = dailySummary.value.streakDays,
                precisionMultiplier = precisionMult
            )
        } else 0
        if (isCorrect) gameSoundManager.play(GameSfx.COIN, 0.55f) else gameSoundManager.play(GameSfx.ERROR, 0.45f)

        var quickWinNote: String? = null
        if (isCorrect && !isSpamTooFast) {
            sessionCorrectWarmupCount++
            if (sessionCorrectWarmupCount >= 3) {
                val qw = tokenEconomyManager.tryClaimQuickWinWarmup(dailySummary.value.streakDays)
                if (qw != null) {
                    quickWinNote = "Khởi động 3 câu chuẩn xác: +$qw Xu thưởng nóng!"
                }
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            repository.recordToeicAttempt(
                question = q,
                selectedAnswer = optionIndex,
                timeSpentMs = elapsedMs,
                sessionId = active.sessionId,
                sessionMode = active.sessionMode
            )
            if (isCorrect) {
                repository.awardBonusXp(5, "practice-correct")
                syncWalletAndHandleRankUps(xpDelta = 5)
            }
        }

        _uiState.update {
            it.copy(
                activePractice = active.copy(
                    selectedOption = optionIndex,
                    correctCount = active.correctCount + if (isCorrect) 1 else 0,
                    wrongQuestionIds = if (isCorrect) active.wrongQuestionIds else active.wrongQuestionIds + q.id,
                    lastElapsedSec = (elapsedMs / 1000L).toInt(),
                    comboStreak = nextCombo,
                    tokensEarnedThisSession = active.tokensEarnedThisSession + earnedTok
                ),
                toastMessage = when {
                    quickWinNote != null -> quickWinNote
                    isCorrect && isSpamTooFast ->
                        "Phản xạ siêu nhanh! Hãy đọc kỹ tối thiểu ${minHumanMs / 1000.0}s để tích Xu chuẩn."
                    else -> it.toastMessage
                }
            )
        }
    }

    fun retryWrongFromPractice() {
        val active = _uiState.value.activePractice ?: return
        val wrongQs = active.questions.filter { it.id in active.wrongQuestionIds }
        if (wrongQs.isEmpty()) return
        launchPractice(
            title = "Ôn lại ${wrongQs.size} câu vừa sai",
            questions = wrongQs,
            sessionMode = "mistake_review",
            isSpeedDrill = false
        )
    }

    fun evaluateShadowing(expected: String, spoken: String) {
        val active = _uiState.value.activePractice ?: return
        val result = WordMatcher.match(expected, spoken)
        _uiState.update {
            it.copy(
                activePractice = active.copy(
                    shadowingResult = result,
                    shadowingSpokenText = spoken
                )
            )
        }
        if (result.passed) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.recordListeningPractice("shadow-${active.currentIndex}")
            }
        }
    }

    fun nextPracticeQuestion() {
        markUserActivity()
        val active = _uiState.value.activePractice ?: return
        ttsManager.stop()
        val nextIdx = active.currentIndex + 1
        if (nextIdx >= active.questions.size) {
            val acc = if (active.questions.isNotEmpty()) (active.correctCount * 100) / active.questions.size else 0
            var bonusTok = 0
            if (active.questions.size >= 5 && acc >= 80) {
                bonusTok = tokenEconomyManager.earnTokens(20, "Hoàn thành phiên luyện tập $acc%", dailySummary.value.streakDays)
                gameSoundManager.play(GameSfx.CHEST)
            }
            var extraToast: String? = null
            if (active.sessionMode == "mistake_review" && active.correctCount > 0) {
                tokenEconomyManager.clearCooldownsAfterReview()
                extraToast = "Ôn Sổ lỗi tốt! Đã gỡ thời gian chờ thi mở khóa để bạn thử lại ngay."
            } else if (active.questions.isNotEmpty()) {
                val partLabel = active.questions.first().part.titleVi
                extraToast = "Hoàn tất $partLabel ($acc%) · Củng cố phản xạ & điểm TOEIC dự đoán!"
            }
            syncWalletAndHandleRankUps(xpDelta = if (bonusTok > 0) 20 else 5)
            _uiState.update {
                it.copy(
                    activePractice = active.copy(
                        finished = true,
                        tokensEarnedThisSession = active.tokensEarnedThisSession + bonusTok
                    ),
                    toastMessage = extraToast ?: it.toastMessage
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    activePractice = active.copy(
                        currentIndex = nextIdx,
                        selectedOption = null,
                        eliminatedIndices = emptySet(),
                        revealedHint = false,
                        questionStartedAtMs = System.currentTimeMillis(),
                        lastElapsedSec = 0,
                        shadowingResult = null,
                        shadowingSpokenText = ""
                    )
                )
            }
        }
    }

    fun closePractice() {
        ttsManager.stop()
        _uiState.update { it.copy(activePractice = null) }
    }

    // ==========================
    // MISTAKE NOTEBOOK
    // ==========================
    fun updateMistakeCategory(questionId: String, category: ErrorCategory) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateMistakeCategory(questionId, category)
        }
    }

    fun resolveMistake(questionId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.resolveMistake(questionId)
        }
    }

    // ==========================
    // DIAGNOSTIC & MOCK TEST ENGINE
    // ==========================
    fun startMockTest(mode: MockTestMode) {
        viewModelScope.launch(Dispatchers.IO) {
            val (session, questions) = repository.createMockSession(mode)
            _uiState.update {
                it.copy(
                    mockResult = null,
                    activeMock = ActiveMockState(
                        sessionId = session.id,
                        mode = mode,
                        questions = questions,
                        answers = session.answers,
                        currentIndex = session.currentIndex,
                        timeRemainingSec = session.timeRemainingSec
                    )
                )
            }
            startMockTimer()
        }
    }

    fun resumeActiveMock() {
        val pair = activeMockSession.value ?: return
        val (session, questions) = pair
        _uiState.update {
            it.copy(
                mockResult = null,
                activeMock = ActiveMockState(
                    sessionId = session.id,
                    mode = session.mode,
                    questions = questions,
                    answers = session.answers,
                    currentIndex = session.currentIndex.coerceIn(0, (questions.size - 1).coerceAtLeast(0)),
                    timeRemainingSec = session.timeRemainingSec
                )
            )
        }
        startMockTimer()
    }

    fun discardActiveMock() {
        val sessionId = activeMockSession.value?.first?.id ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.abandonMockSession(sessionId)
        }
    }

    private fun startMockTimer() {
        mockTimerJob?.cancel()
        mockTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val mock = _uiState.value.activeMock ?: break
                val nextSec = (mock.timeRemainingSec - 1).coerceAtLeast(0)
                _uiState.update { it.copy(activeMock = mock.copy(timeRemainingSec = nextSec)) }
                if (nextSec % 10 == 0) {
                    launch(Dispatchers.IO) {
                        repository.saveMockSessionProgress(
                            mock.sessionId,
                            mock.answers,
                            mock.currentIndex,
                            nextSec
                        )
                    }
                }
                if (nextSec == 0) {
                    submitMockExam()
                    break
                }
            }
        }
    }

    fun selectMockAnswer(questionId: String, optionIndex: Int) {
        val mock = _uiState.value.activeMock ?: return
        val updatedAnswers = mock.answers.toMutableMap().apply { put(questionId, optionIndex) }
        _uiState.update { it.copy(activeMock = mock.copy(answers = updatedAnswers)) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveMockSessionProgress(
                mock.sessionId,
                updatedAnswers,
                mock.currentIndex,
                mock.timeRemainingSec
            )
        }
    }

    fun jumpToMockIndex(index: Int) {
        val mock = _uiState.value.activeMock ?: return
        val safeIdx = index.coerceIn(0, (mock.questions.size - 1).coerceAtLeast(0))
        val now = System.currentTimeMillis()
        val leavingQ = mock.questions.getOrNull(mock.currentIndex)
        val updatedTimes = mock.perQuestionTimeMs.toMutableMap()
        if (leavingQ != null) {
            val delta = (now - mock.questionEnteredAtMs).coerceIn(0L, 300_000L)
            updatedTimes[leavingQ.id] = (updatedTimes[leavingQ.id] ?: 0L) + delta
        }
        ttsManager.stop()
        _uiState.update {
            it.copy(
                activeMock = mock.copy(
                    currentIndex = safeIdx,
                    questionEnteredAtMs = now,
                    perQuestionTimeMs = updatedTimes
                )
            )
        }
    }

    fun pauseAndExitMock() {
        val mock = _uiState.value.activeMock ?: return
        mockTimerJob?.cancel()
        ttsManager.stop()
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveMockSessionProgress(
                mock.sessionId,
                mock.answers,
                mock.currentIndex,
                mock.timeRemainingSec
            )
        }
        _uiState.update { it.copy(activeMock = null) }
    }

    fun submitMockExam() {
        val mock = _uiState.value.activeMock ?: return
        mockTimerJob?.cancel()
        ttsManager.stop()
        val now = System.currentTimeMillis()
        val finalTimes = mock.perQuestionTimeMs.toMutableMap()
        mock.questions.getOrNull(mock.currentIndex)?.let { currentQ ->
            val delta = (now - mock.questionEnteredAtMs).coerceIn(0L, 300_000L)
            finalTimes[currentQ.id] = (finalTimes[currentQ.id] ?: 0L) + delta
        }
        viewModelScope.launch(Dispatchers.IO) {
            val savedRecord = repository.completeMockSession(
                sessionId = mock.sessionId,
                questions = mock.questions,
                answers = mock.answers,
                timeRemainingSec = mock.timeRemainingSec,
                perQuestionTimeMs = finalTimes
            )
            val correctCount = mock.questions.count { q -> mock.answers[q.id] == q.correctIndex }
            val sessionAttempts = mock.questions.map { q ->
                val sel = mock.answers[q.id] ?: -1
                val qTimeMs = finalTimes[q.id] ?: 0L
                com.englishlearning.core.model.ToeicAttemptRecord(
                    questionId = q.id,
                    part = q.part,
                    difficulty = q.difficulty,
                    skillTag = q.skillTag,
                    selectedAnswer = sel,
                    isCorrect = sel >= 0 && sel == q.correctIndex,
                    timeSpentMs = qTimeMs,
                    errorCategory = null,
                    attemptedAtMs = now
                )
            }
            val score = ToeicScoreEstimator.estimate(sessionAttempts)
            val passRatio = if (mock.questions.isNotEmpty()) correctCount.toFloat() / mock.questions.size else 0f
            val baseMockTok = when {
                passRatio < 0.50f -> 25
                savedRecord.mode == MockTestMode.FULL_MOCK_200 -> 250
                savedRecord.mode == MockTestMode.MINI_READING_50 -> 100
                else -> 60
            }
            val earnedTok = tokenEconomyManager.earnTokens(
                baseTokens = baseMockTok,
                reasonVi = "Hoàn thành ${savedRecord.mode.titleVi} ($correctCount/${mock.questions.size})",
                streakDays = dailySummary.value.streakDays
            )
            repository.awardBonusXp(50, "mock-${savedRecord.mode.code}")
            gameSoundManager.play(GameSfx.CHEST)
            syncWalletAndHandleRankUps(xpDelta = 50)
            _uiState.update {
                it.copy(
                    activeMock = null,
                    toastMessage = "+$earnedTok Xu từ bài thi ${savedRecord.mode.titleVi}!",
                    mockResult = MockResultSummary(
                        mode = savedRecord.mode,
                        questions = mock.questions,
                        answers = mock.answers,
                        estimatedScore = score,
                        correctCount = correctCount
                    )
                )
            }
        }
    }

    fun openCompletedMockReview(session: MockTestSessionRecord) {
        val allQMap = _uiState.value.allQuestions.associateBy { it.id }
        val qs = session.questionIds.mapNotNull { allQMap[it] }
        if (qs.isEmpty()) {
            _uiState.update { it.copy(toastMessage = "Không tìm thấy câu hỏi của bài thi này.") }
            return
        }
        val attempts = qs.map { q ->
            val sel = session.answers[q.id] ?: -1
            com.englishlearning.core.model.ToeicAttemptRecord(
                questionId = q.id,
                part = q.part,
                difficulty = q.difficulty,
                skillTag = q.skillTag,
                selectedAnswer = sel,
                isCorrect = sel >= 0 && sel == q.correctIndex,
                timeSpentMs = q.part.targetSecondsPerQuestion * 1000L,
                errorCategory = null,
                attemptedAtMs = session.completedAtMs ?: session.startedAtMs
            )
        }
        val score = ToeicScoreEstimator.estimate(attempts)
        val correctCount = qs.count { q -> session.answers[q.id] == q.correctIndex }
        _uiState.update {
            it.copy(
                mockResult = MockResultSummary(
                    mode = session.mode,
                    questions = qs,
                    answers = session.answers,
                    estimatedScore = score,
                    correctCount = correctCount
                )
            )
        }
    }

    fun closeMockResult() {
        _uiState.update { it.copy(mockResult = null) }
    }

    // ==========================
    // MISSIONS & DIALOGS
    // ==========================
    fun triggerMission(mission: StudyMission) {
        when (mission.action) {
            MissionAction.DIAGNOSTIC_TEST -> startMockTest(MockTestMode.DIAGNOSTIC_28)
            MissionAction.VOCAB_FSRS_REVIEW -> openDueFsrsVocabulary()
            MissionAction.PARAPHRASE_DRILL -> openParaphraseStudio()
            MissionAction.PART_PRACTICE -> startPartPractice(mission.targetPart ?: ToeicPart.PART_5, count = 10)
            MissionAction.SPEED_DRILL -> startPartPractice(mission.targetPart ?: ToeicPart.PART_5, count = 10, isSpeedDrill = true)
            MissionAction.MISTAKE_DRILL -> openMistakeNotebook()
            MissionAction.MOCK_TEST -> openMockTestHub()
        }
    }

    fun openMockTestHub() {
        markUserActivity()
        _uiState.update { it.copy(selectedTab = 3, practiceHubTab = 4) }
    }

    // ==========================
    // LEARNING TREE DEEP-LINKS
    // ==========================
    private fun isVocabSubTabUnlocked(subTab: Int): Boolean {
        val state = _uiState.value
        val (reqMax, label) = when (subTab) {
            2 -> VocabUnlockRules.REQ_PARAPHRASE to "Paraphrasing Studio"
            3 -> VocabUnlockRules.REQ_COLLOCATIONS to "48 Collocations"
            else -> return true
        }
        if (!VocabUnlockRules.isUnlocked(state.strictUnlockEnabled, state.unlockedVocabUnitMax, reqMax)) {
            showToast(VocabUnlockRules.lockToastMessage(reqMax, label))
            return false
        }
        return true
    }

    fun selectVocabSubTab(subTab: Int) {
        if (!isVocabSubTabUnlocked(subTab)) return
        _uiState.update { it.copy(vocabSubTab = subTab) }
    }

    fun selectPracticeHubTab(subTab: Int) {
        _uiState.update { it.copy(practiceHubTab = subTab) }
    }

    fun selectReadingSubMode(mode: Int) {
        _uiState.update { it.copy(readingSubMode = mode) }
    }

    fun selectMistakeFilter(category: ErrorCategory?) {
        _uiState.update { it.copy(selectedMistakeFilter = category) }
    }

    fun openListeningHub() {
        _uiState.update { it.copy(selectedTab = 3, practiceHubTab = 1) }
    }

    fun openReadingHub(subMode: Int = 0) {
        _uiState.update { it.copy(selectedTab = 3, practiceHubTab = 2, readingSubMode = subMode) }
    }

    fun openMistakeNotebook(category: ErrorCategory? = null) {
        _uiState.update { it.copy(selectedTab = 3, practiceHubTab = 3, selectedMistakeFilter = category) }
    }

    fun openTopicVocabulary(topic: ToeicTopic) {
        openVocabBranch(topic = topic, cefr = null, pos = null)
    }

    fun openParaphraseStudio() {
        if (!isVocabSubTabUnlocked(2)) return
        _uiState.update { it.copy(selectedTab = 1, vocabSubTab = 2) }
    }

    fun openCollocationsStudio() {
        if (!isVocabSubTabUnlocked(3)) return
        _uiState.update { it.copy(selectedTab = 1, vocabSubTab = 3) }
    }

    fun openListeningPart(part: ToeicPart, difficulty: String? = null) {
        startFilteredPartPractice(
            part = part,
            title = if (difficulty != null) "${part.titleVi} · Mức $difficulty" else part.titleVi,
            difficulty = difficulty,
            count = 10
        )
    }

    fun openReadingPart(part: ToeicPart, title: String? = null, tagFilter: String? = null, difficulty: String? = null, isSpeedDrill: Boolean = false) {
        startFilteredPartPractice(
            part = part,
            title = title ?: part.titleVi,
            difficulty = difficulty,
            tagFilter = tagFilter,
            count = 10,
            isSpeedDrill = isSpeedDrill
        )
    }

    fun openGrammarLesson(guideId: String) {
        val guide = _uiState.value.grammarGuides.firstOrNull { it.id == guideId } ?: return
        _uiState.update { it.copy(activeGrammarLesson = guide) }
    }

    fun closeGrammarLesson() {
        _uiState.update { it.copy(activeGrammarLesson = null) }
    }

    fun practiceGrammarGuide(guide: GrammarGuide) {
        val p5Pool = _uiState.value.allQuestions.filter { it.part == ToeicPart.PART_5 || it.part == ToeicPart.PART_6 }
        val matching = p5Pool.filter { q ->
            q.tags.any { t -> guide.tags.any { gt -> t.contains(gt, ignoreCase = true) || gt.contains(t, ignoreCase = true) } } ||
                guide.tags.any { gt -> q.skillTag.contains(gt, ignoreCase = true) }
        }
        val selected = (if (matching.isNotEmpty()) matching else p5Pool).shuffled().take(10)
        _uiState.update { it.copy(activeGrammarLesson = null) }
        launchPractice(
            title = "Luyện ${guide.title}",
            questions = selected,
            sessionMode = "practice",
            isSpeedDrill = false
        )
    }

    fun openTacticalSheet(categoryKeyword: String) {
        _uiState.update { it.copy(activeTacticalCategory = categoryKeyword) }
    }

    fun closeTacticalSheet() {
        _uiState.update { it.copy(activeTacticalCategory = null) }
    }

    fun startFilteredPartPractice(
        part: ToeicPart,
        title: String,
        difficulty: String? = null,
        tagFilter: String? = null,
        count: Int = 10,
        isSpeedDrill: Boolean = false
    ) {
        val partPool = _uiState.value.allQuestions.filter { it.part == part }
        val filtered = partPool.filter { q ->
            (difficulty == null || q.difficulty == difficulty) &&
                (tagFilter == null || q.tags.any { it.contains(tagFilter, ignoreCase = true) } || q.skillTag.contains(tagFilter, ignoreCase = true))
        }.ifEmpty { partPool }

        val selected = if (part in setOf(ToeicPart.PART_3, ToeicPart.PART_4, ToeicPart.PART_6, ToeicPart.PART_7)) {
            val groups = filtered.groupBy { it.groupId.ifBlank { it.id } }.values.shuffled()
            val acc = mutableListOf<ToeicQuestion>()
            for (g in groups) {
                if (acc.isNotEmpty() && acc.size + g.size > count + 2) continue
                acc += g.sortedBy { it.id }
                if (acc.size >= count) break
            }
            if (acc.isEmpty() && groups.isNotEmpty()) groups.first().sortedBy { it.id } else acc
        } else {
            filtered.shuffled().take(count)
        }
        launchPractice(title = title, questions = selected, sessionMode = "practice", isSpeedDrill = isSpeedDrill)
    }

    // ==========================
    // MICRO-LESSONS RUNNER
    // ==========================
    fun openMicroLesson(lesson: LessonSummary) {
        viewModelScope.launch(Dispatchers.IO) {
            val exercises = repository.getExercisesForLesson(lesson.id)
            _uiState.update {
                it.copy(
                    activeMicroLesson = ActiveMicroLessonState(
                        lesson = lesson,
                        exercises = exercises
                    )
                )
            }
        }
    }

    fun answerMicroMultipleChoice(optionIndex: Int) {
        val active = _uiState.value.activeMicroLesson ?: return
        if (active.lastAnswerCorrect != null) return
        val ex = active.exercises.getOrNull(active.currentIndex) ?: return
        val isCorrect = optionIndex == ex.correctIndex
        _uiState.update {
            it.copy(
                activeMicroLesson = active.copy(
                    selectedOptionIndex = optionIndex,
                    correctCount = active.correctCount + if (isCorrect) 1 else 0,
                    lastAnswerCorrect = isCorrect
                )
            )
        }
    }

    fun submitMicroFillBlank(answer: String) {
        val active = _uiState.value.activeMicroLesson ?: return
        if (active.lastAnswerCorrect != null) return
        val ex = active.exercises.getOrNull(active.currentIndex) ?: return
        val isCorrect = ex.acceptedAnswers.any { it.equals(answer.trim(), ignoreCase = true) }
        _uiState.update {
            it.copy(
                activeMicroLesson = active.copy(
                    selectedOptionIndex = null,
                    correctCount = active.correctCount + if (isCorrect) 1 else 0,
                    lastAnswerCorrect = isCorrect
                )
            )
        }
    }

    fun nextMicroExercise() {
        val active = _uiState.value.activeMicroLesson ?: return
        val nextIdx = active.currentIndex + 1
        if (nextIdx >= active.exercises.size) {
            val score = if (active.exercises.isEmpty()) 100 else (active.correctCount * 100) / active.exercises.size
            viewModelScope.launch(Dispatchers.IO) {
                repository.completeLesson(active.lesson.id, score)
            }
            _uiState.update { it.copy(activeMicroLesson = active.copy(finished = true)) }
        } else {
            _uiState.update {
                it.copy(
                    activeMicroLesson = active.copy(
                        currentIndex = nextIdx,
                        selectedOptionIndex = null,
                        lastAnswerCorrect = null
                    )
                )
            }
        }
    }

    fun closeMicroLesson() {
        _uiState.update { it.copy(activeMicroLesson = null) }
    }

    fun setShowRoadmapDialog(show: Boolean) {
        _uiState.update { it.copy(showRoadmapDialog = show) }
    }

    fun setShowLicensesDialog(show: Boolean) {
        _uiState.update { it.copy(showLicensesDialog = show) }
    }

    fun triggerSync() {
        viewModelScope.launch(Dispatchers.IO) {
            val pending = repository.syncPendingEvents()
            val msg = if (pending == 0) {
                "Không có sự kiện chờ đồng bộ."
            } else {
                "Đang giữ an toàn $pending sự kiện trong Outbox nội bộ (sẵn sàng khi kết nối Cloud)."
            }
            _uiState.update { it.copy(toastMessage = msg) }
        }
    }

    // ==========================
    // SECTION CHECK (MEANING, WRITING, PRONUNCIATION)
    // ==========================
    fun startVocabSectionCheck(mode: VocabCheckMode) {
        val state = _uiState.value
        val filtered = filterWords(
            words = state.words,
            topic = state.selectedTopic,
            cefr = state.selectedCefrFilter,
            pos = state.selectedPosFilter,
            query = state.vocabSearchQuery,
            onlyDue = state.onlyDueWordsFilter,
            dueWordIds = dueWordIds.value
        )
        if (filtered.isEmpty()) {
            _uiState.update { it.copy(toastMessage = "Không có từ nào để kiểm tra.") }
            return
        }
        val activeIdx = filtered.indexOfFirst { it.id == state.selectedWordId }.coerceAtLeast(0)
        val windowStart = (activeIdx - 5).coerceAtLeast(0)
        val window = filtered.subList(windowStart, minOf(filtered.size, windowStart + 10)).ifEmpty { filtered.take(10) }.shuffled()
        val distractorPool = (filtered + state.words.take(80)).distinctBy { it.id }

        val items = mutableListOf<SectionCheckItem>()
        window.forEachIndexed { idx, w ->
            val includeMeaning = mode == VocabCheckMode.MEANING || (mode == VocabCheckMode.MIXED && idx % 3 == 0)
            val includeWriting = mode == VocabCheckMode.WRITING || (mode == VocabCheckMode.MIXED && idx % 3 == 1)
            val includePron = mode == VocabCheckMode.PRONUNCIATION || (mode == VocabCheckMode.MIXED && idx % 3 == 2)

            if (includeMeaning) {
                val distractors = distractorPool
                    .filter { it.id != w.id && it.viMeaning.isNotBlank() && it.viMeaning != w.viMeaning }
                    .shuffled()
                    .take(3)
                    .map { it.viMeaning }
                val rawOpts = (listOf(w.viMeaning) + distractors).shuffled()
                val correctIdx = rawOpts.indexOf(w.viMeaning).coerceAtLeast(0)
                items += SectionCheckItem(
                    id = "chk-mcq-${w.id}",
                    type = SectionCheckType.MEANING_MCQ,
                    badge = "Kiểm tra Nghĩa",
                    promptTitle = "Nghĩa của '${w.lemma}' là gì?",
                    subtitleHint = "${w.pos} · ${w.cefrLevel}",
                    ipaHint = w.ipaUs.ifBlank { w.ipaUk },
                    audioText = w.lemma,
                    options = rawOpts,
                    correctOptionIndex = correctIdx,
                    expectedText = w.viMeaning
                )
            }
            if (includeWriting) {
                val clozeHint = if (w.exampleEn.contains(w.lemma, ignoreCase = true)) {
                    w.exampleEn.replace(Regex("\\b${Regex.escape(w.lemma)}\\w*", RegexOption.IGNORE_CASE), "_____")
                } else {
                    "Gõ từ tiếng Anh tương ứng với nghĩa bên trên (gợi ý: bắt đầu bằng '${w.lemma.take(1)}...', ${w.lemma.length} chữ cái)."
                }
                items += SectionCheckItem(
                    id = "chk-write-${w.id}",
                    type = SectionCheckType.WRITING_SPELLING,
                    badge = "Kiểm tra Viết chính tả",
                    promptTitle = w.viMeaning,
                    subtitleHint = clozeHint,
                    ipaHint = "${w.ipaUs.ifBlank { w.ipaUk }} (${w.pos})",
                    audioText = w.lemma,
                    expectedText = w.lemma,
                    acceptedAnswers = listOf(w.lemma)
                )
            }
            if (includePron) {
                items += SectionCheckItem(
                    id = "chk-pron-${w.id}",
                    type = SectionCheckType.PRONUNCIATION,
                    badge = "Kiểm tra Phát âm",
                    promptTitle = w.lemma,
                    subtitleHint = w.viMeaning,
                    ipaHint = w.ipaUs.ifBlank { w.ipaUk },
                    audioText = w.lemma,
                    expectedText = w.lemma
                )
            }
        }

        launchSectionCheck(
            title = when (mode) {
                VocabCheckMode.MIXED -> "Kiểm tra tổng hợp phần vừa học"
                VocabCheckMode.MEANING -> "Kiểm tra Nghĩa từ vựng"
                VocabCheckMode.WRITING -> "Kiểm tra Viết chính tả"
                VocabCheckMode.PRONUNCIATION -> "Kiểm tra Phát âm"
            },
            items = items
        )
    }

    fun startParaphraseCheck() {
        val list = _uiState.value.paraphrases.shuffled().take(6)
        if (list.isEmpty()) return
        val all = _uiState.value.paraphrases
        val items = list.mapIndexed { idx, pair ->
            val primarySynonym = pair.termB.split("/").first().trim()
            if (idx % 2 == 0) {
                val distractors = all.filter { it.id != pair.id }.shuffled().take(3).map { it.termB }
                val opts = (listOf(pair.termB) + distractors).shuffled()
                SectionCheckItem(
                    id = "chk-para-mcq-${pair.id}",
                    type = SectionCheckType.MEANING_MCQ,
                    badge = "Kiểm tra Paraphrasing",
                    promptTitle = "Cụm nào diễn đạt tương đương với '${pair.termA}' (${pair.viMeaning})?",
                    subtitleHint = pair.exampleA,
                    audioText = pair.exampleA,
                    options = opts,
                    correctOptionIndex = opts.indexOf(pair.termB).coerceAtLeast(0),
                    expectedText = pair.termB
                )
            } else {
                val accepted = pair.termB.split("/").map { it.trim() }.filter { it.isNotBlank() }
                SectionCheckItem(
                    id = "chk-para-write-${pair.id}",
                    type = SectionCheckType.WRITING_SPELLING,
                    badge = "Kiểm tra Viết Paraphrase",
                    promptTitle = "Viết lại từ/cụm đồng nghĩa với '${pair.termA}' (${pair.viMeaning}):",
                    subtitleHint = "Gợi ý trong bài: ${pair.exampleB}",
                    audioText = pair.exampleB,
                    expectedText = primarySynonym,
                    acceptedAnswers = accepted
                )
            }
        }
        launchSectionCheck("Kiểm tra Paraphrasing vừa học", items)
    }

    fun startCollocationCheck() {
        val list = _uiState.value.collocations.shuffled().take(6)
        if (list.isEmpty()) return
        val items = list.mapIndexed { idx, col ->
            if (idx % 2 == 0) {
                val words = col.phrase.split(" ")
                val keyWord = words.lastOrNull() ?: col.phrase
                val maskedPhrase = if (words.size > 1) words.dropLast(1).joinToString(" ") + " _____" else "_____"
                SectionCheckItem(
                    id = "chk-col-write-${col.id}",
                    type = SectionCheckType.WRITING_SPELLING,
                    badge = "Kiểm tra Viết Collocation",
                    promptTitle = "Hoàn thành cụm: \"$maskedPhrase\" (${col.viMeaning})",
                    subtitleHint = "Ví dụ: ${col.exampleEn.replace(keyWord, "_____", ignoreCase = true)}",
                    audioText = col.phrase,
                    expectedText = keyWord,
                    acceptedAnswers = listOf(keyWord, col.phrase)
                )
            } else {
                SectionCheckItem(
                    id = "chk-col-pron-${col.id}",
                    type = SectionCheckType.PRONUNCIATION,
                    badge = "Kiểm tra Phát âm Collocation",
                    promptTitle = col.phrase,
                    subtitleHint = "${col.viMeaning} · VD: ${col.exampleEn}",
                    audioText = col.phrase,
                    expectedText = col.phrase
                )
            }
        }
        launchSectionCheck("Kiểm tra Collocations vừa học", items)
    }

    fun startPracticeFollowUpCheck(mode: VocabCheckMode) {
        val questions = _uiState.value.activePractice?.questions.orEmpty()
        if (questions.isEmpty()) return
        val items = questions.take(6).mapNotNull { q ->
            val correctAns = q.options.getOrNull(q.correctIndex).orEmpty()
            val spokenTarget = if (q.audioText.isNotBlank()) {
                parseDialogueLines(q.audioText).firstOrNull()
                    ?.replace(Regex("^[MW][12]?:\\s*", RegexOption.IGNORE_CASE), "")
                    ?: correctAns
            } else if (q.prompt.contains("_____") && correctAns.isNotBlank()) {
                q.prompt.replace("_____", correctAns)
            } else {
                correctAns
            }
            if (mode == VocabCheckMode.PRONUNCIATION) {
                if (spokenTarget.isBlank()) return@mapNotNull null
                SectionCheckItem(
                    id = "chk-p-pron-${q.id}",
                    type = SectionCheckType.PRONUNCIATION,
                    badge = "Kiểm tra Phát âm (${q.part.titleEn})",
                    promptTitle = spokenTarget,
                    subtitleHint = q.skillTag,
                    audioText = spokenTarget,
                    expectedText = spokenTarget
                )
            } else {
                if (correctAns.isBlank()) return@mapNotNull null
                val answerWords = correctAns.split(Regex("\\s+")).filter { it.isNotBlank() }
                val targetWord = if (answerWords.size > 2) {
                    answerWords.maxByOrNull { it.replace(Regex("[^A-Za-z]"), "").length }
                        ?.replace(Regex("[^A-Za-z'-]"), "")
                        ?: correctAns
                } else {
                    correctAns
                }
                val promptTxt = when {
                    q.prompt.contains("_____") -> q.prompt
                    answerWords.size > 2 -> "Điền từ khóa còn thiếu: ${correctAns.replace(targetWord, "_____", ignoreCase = true)}"
                    else -> "Nghe / xem gợi ý và gõ lại đáp án đúng: ${q.prompt}"
                }
                SectionCheckItem(
                    id = "chk-p-write-${q.id}",
                    type = SectionCheckType.WRITING_SPELLING,
                    badge = "Kiểm tra Viết (${q.part.titleEn})",
                    promptTitle = promptTxt,
                    subtitleHint = "Chủ điểm: ${q.skillTag} (bắt đầu bằng '${targetWord.take(2)}...', ${targetWord.length} chữ cái)",
                    audioText = spokenTarget,
                    expectedText = targetWord,
                    acceptedAnswers = listOf(targetWord, correctAns).distinct()
                )
            }
        }
        _uiState.update { it.copy(activePractice = null) }
        launchSectionCheck(
            title = if (mode == VocabCheckMode.PRONUNCIATION) "Kiểm tra Phát âm phần vừa học" else "Kiểm tra Viết phần vừa học",
            items = items
        )
    }

    fun startMicroLessonFollowUpCheck(mode: VocabCheckMode) {
        val active = _uiState.value.activeMicroLesson ?: return
        val items = active.exercises.mapNotNull { ex ->
            val target = ex.acceptedAnswers.firstOrNull()
                ?: ex.options.getOrNull(ex.correctIndex)
                ?: return@mapNotNull null
            val sentence = ex.audioText ?: target
            if (mode == VocabCheckMode.PRONUNCIATION) {
                SectionCheckItem(
                    id = "chk-m-pron-${ex.id}",
                    type = SectionCheckType.PRONUNCIATION,
                    badge = "Kiểm tra Phát âm Bài học",
                    promptTitle = sentence,
                    subtitleHint = active.lesson.title,
                    audioText = sentence,
                    expectedText = sentence
                )
            } else {
                SectionCheckItem(
                    id = "chk-m-write-${ex.id}",
                    type = SectionCheckType.WRITING_SPELLING,
                    badge = "Kiểm tra Viết Bài học",
                    promptTitle = ex.question,
                    subtitleHint = "Nghe và gõ đáp án tiếng Anh chính xác.",
                    audioText = sentence,
                    expectedText = target,
                    acceptedAnswers = (ex.acceptedAnswers + target).distinct()
                )
            }
        }
        _uiState.update { it.copy(activeMicroLesson = null) }
        launchSectionCheck(
            title = if (mode == VocabCheckMode.PRONUNCIATION) "Kiểm tra Phát âm Bài vừa học" else "Kiểm tra Viết Bài vừa học",
            items = items
        )
    }

    private fun launchSectionCheck(title: String, items: List<SectionCheckItem>) {
        if (items.isEmpty()) {
            _uiState.update { it.copy(toastMessage = "Chưa đủ dữ liệu để tạo bài kiểm tra cho phần này.") }
            return
        }
        ttsManager.stop()
        _uiState.update {
            it.copy(
                activeSectionCheck = SectionCheckState(
                    title = title,
                    items = items
                )
            )
        }
    }

    fun selectSectionCheckMcq(optionIndex: Int) {
        markUserActivity()
        val check = _uiState.value.activeSectionCheck ?: return
        if (check.selectedOption != null) return
        val item = check.items.getOrNull(check.currentIndex) ?: return
        val ok = optionIndex == item.correctOptionIndex
        val onPace = (System.currentTimeMillis() - check.itemStartedAtMs) <= 25_000L
        _uiState.update {
            it.copy(
                activeSectionCheck = check.copy(
                    selectedOption = optionIndex,
                    passedCount = check.passedCount + if (ok) 1 else 0,
                    onPaceCount = check.onPaceCount + if (ok && onPace) 1 else 0
                )
            )
        }
    }

    fun updateSectionCheckWriting(text: String) {
        val check = _uiState.value.activeSectionCheck ?: return
        _uiState.update { it.copy(activeSectionCheck = check.copy(writingInput = text)) }
    }

    fun submitSectionCheckWriting() {
        markUserActivity()
        val check = _uiState.value.activeSectionCheck ?: return
        if (check.writingPassed != null) return
        val item = check.items.getOrNull(check.currentIndex) ?: return
        val trimmed = check.writingInput.trim()
        if (trimmed.isEmpty()) return
        val ok = item.acceptedAnswers.any { it.equals(trimmed, ignoreCase = true) } ||
            item.expectedText.equals(trimmed, ignoreCase = true)
        val onPace = (System.currentTimeMillis() - check.itemStartedAtMs) <= 35_000L
        _uiState.update {
            it.copy(
                activeSectionCheck = check.copy(
                    writingPassed = ok,
                    passedCount = check.passedCount + if (ok) 1 else 0,
                    onPaceCount = check.onPaceCount + if (ok && onPace) 1 else 0
                )
            )
        }
    }

    fun evaluateSectionCheckPronunciation(spoken: String) {
        markUserActivity()
        val check = _uiState.value.activeSectionCheck ?: return
        val item = check.items.getOrNull(check.currentIndex) ?: return
        val result = WordMatcher.match(item.expectedText, spoken)
        val alreadyPassed = check.pronunciationResult?.passed == true
        val onPace = (System.currentTimeMillis() - check.itemStartedAtMs) <= 30_000L
        _uiState.update {
            it.copy(
                activeSectionCheck = check.copy(
                    spokenInput = spoken,
                    pronunciationResult = result,
                    passedCount = check.passedCount + if (!alreadyPassed && result.passed) 1 else 0,
                    onPaceCount = check.onPaceCount + if (!alreadyPassed && result.passed && onPace) 1 else 0
                )
            )
        }
        if (result.passed) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.recordListeningPractice("check-${item.id}")
            }
        }
    }

    fun nextSectionCheckItem() {
        val check = _uiState.value.activeSectionCheck ?: return
        ttsManager.stop()
        val nextIdx = check.currentIndex + 1
        if (nextIdx >= check.items.size) {
            val gateId = check.gateTargetId
            val quizAcc = check.passedCount.toDouble() / check.items.size.coerceAtLeast(1)
            val coverageRatio = when {
                gateId?.startsWith("vocab_unit_") == true -> {
                    val uIdx = gateId.removePrefix("vocab_unit_").toIntOrNull() ?: 0
                    val st = _uiState.value
                    val filtered = filterWords(st.words, st.selectedTopic, st.selectedCefrFilter, st.selectedPosFilter, "")
                    val fromIdx = uIdx * VOCAB_UNIT_SIZE
                    val toIdx = minOf(filtered.size, fromIdx + VOCAB_UNIT_SIZE)
                    if (fromIdx < toIdx) {
                        val unitSlice = filtered.subList(fromIdx, toIdx)
                        val learned = learnedWordIds.value
                        unitSlice.count { it.id in learned }.toDouble() / unitSlice.size.coerceAtLeast(1)
                    } else 1.0
                }
                gateId?.startsWith("grammar_stage_") == true -> {
                    val sIdx = gateId.removePrefix("grammar_stage_").toIntOrNull() ?: 0
                    val st = _uiState.value
                    val sItems = grammarStageItems(st.grammarGuides, sIdx)
                    if (sItems.isNotEmpty()) {
                        sItems.count { it.id in st.completedGrammarIds }.toDouble() / sItems.size
                    } else 1.0
                }
                else -> 1.0
            }
            val speedCompliance = check.onPaceCount.toDouble() / check.items.size.coerceAtLeast(1)
            val masteryScore = EconomyMath.computeWeightedMasteryScore(
                quizAccuracy = quizAcc,
                unitCoverage = coverageRatio,
                speedCompliance = speedCompliance
            )
            val masteryPct = (masteryScore * 100).toInt()
            val gatePassed = gateId != null && masteryScore >= 0.75

            viewModelScope.launch(Dispatchers.IO) {
                if (check.passedCount > 0) {
                    repository.recordListeningPractice("section-check-${System.currentTimeMillis()}")
                }
                if (gatePassed && gateId != null) {
                    tokenEconomyManager.clearGateFailure(gateId)
                    val isPerfect = check.passedCount == check.items.size
                    val bonusXp = if (isPerfect) 150 else 100
                    val gateBaseTokens = if (isPerfect) 150 else 80
                    val earnedTok = tokenEconomyManager.earnTokens(
                        baseTokens = gateBaseTokens,
                        reasonVi = "Vượt ải mở khóa ($gateId)",
                        streakDays = dailySummary.value.streakDays,
                        precisionMultiplier = if (isPerfect) 1.25 else 1.0
                    )
                    repository.awardBonusXp(bonusXp, "gate-unlock-$gateId")
                    gameSoundManager.play(GameSfx.CHEST)

                    var nextLabel = ""
                    var earnedBadgeId: String? = null
                    var newVocabMax = _uiState.value.unlockedVocabUnitMax
                    var newGrammarMax = _uiState.value.unlockedGrammarStageMax

                    if (gateId.startsWith("vocab_unit_")) {
                        val uIdx = gateId.removePrefix("vocab_unit_").toIntOrNull() ?: 0
                        newVocabMax = repository.unlockVocabUnitUpTo(uIdx + 1)
                        nextLabel = "Đã mở khóa Unit ${uIdx + 2} Từ vựng!"
                        earnedBadgeId = when (uIdx) {
                            0 -> "unit_1_master"
                            2 -> "unit_3_master"
                            4 -> "unit_5_master"
                            else -> null
                        }
                    } else if (gateId.startsWith("grammar_stage_")) {
                        val sIdx = gateId.removePrefix("grammar_stage_").toIntOrNull() ?: 0
                        newGrammarMax = repository.unlockGrammarStageUpTo(sIdx + 1)
                        nextLabel = "Đã mở khóa Giai đoạn ${sIdx + 2} Ngữ pháp!"
                        earnedBadgeId = when (sIdx) {
                            0 -> "grammar_stage_1"
                            1 -> "grammar_stage_2"
                            2 -> "grammar_stage_3"
                            else -> null
                        }
                    }

                    var badges = _uiState.value.unlockedRewardBadges
                    if (earnedBadgeId != null) {
                        badges = repository.addRewardBadge(earnedBadgeId)
                    }
                    if (isPerfect) {
                        badges = repository.addRewardBadge("four_skill_ace")
                        if (earnedBadgeId == null) earnedBadgeId = "four_skill_ace"
                    }
                    val badgeSpec = RewardCatalog.badges.firstOrNull { it.id == earnedBadgeId }
                    val celebration = RewardCelebrationState(
                        title = if (isPerfect) "Tuyệt đối 100%! Mở khóa thành công" else "Vượt ải 4 Kỹ năng thành công!",
                        subtitle = "Đạt ${check.passedCount}/${check.items.size} câu · Điểm Tổng hợp $masteryPct% (>= 75%).",
                        xpBonus = bonusXp,
                        unlockedBadge = badgeSpec,
                        unlockedNextLabel = nextLabel,
                        tokenBonus = earnedTok,
                        glbModelName = "bitcoin"
                    )

                    _uiState.update {
                        it.copy(
                            activeSectionCheck = check.copy(
                                finished = true,
                                gatePassed = true,
                                gateResultNote = "Đạt $masteryPct% Điểm Tổng hợp (>= 75%). $nextLabel"
                            ),
                            unlockedVocabUnitMax = newVocabMax,
                            unlockedGrammarStageMax = newGrammarMax,
                            unlockedRewardBadges = badges
                        )
                    }
                    syncWalletAndHandleRankUps(xpDelta = bonusXp, extraCelebration = celebration)
                } else {
                    if (gateId != null) {
                        val (cdMin, pityGranted) = tokenEconomyManager.recordGateFailure(gateId)
                        val fee = EconomyMath.computeCooldownBypassFee(cdMin * 60)
                        gameSoundManager.play(GameSfx.ERROR)
                        val pityNote = if (pityGranted) " Hệ thống Pity tặng bạn 1 lượt 50/50!" else ""
                        _uiState.update {
                            it.copy(
                                activeSectionCheck = check.copy(
                                    finished = true,
                                    gatePassed = false,
                                    gateResultNote = "Điểm tổng hợp $masteryPct% (cần >= 75%). Hãy ôn lại hoặc sửa Sổ lỗi để mở khóa."
                                ),
                                wallet = tokenEconomyManager.loadWallet(),
                                toastMessage = "Điểm tổng hợp $masteryPct% (cần >= 75%). Hồi ${cdMin}p (hoặc dùng $fee Xu thi lại ngay).$pityNote"
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                activeSectionCheck = check.copy(
                                    finished = true,
                                    gatePassed = null,
                                    gateResultNote = ""
                                )
                            )
                        }
                    }
                }
            }
        } else {
            _uiState.update {
                it.copy(
                    activeSectionCheck = check.copy(
                        currentIndex = nextIdx,
                        selectedOption = null,
                        writingInput = "",
                        writingPassed = null,
                        pronunciationResult = null,
                        spokenInput = "",
                        itemStartedAtMs = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun closeSectionCheck() {
        ttsManager.stop()
        _uiState.update { it.copy(activeSectionCheck = null) }
    }

    // ==========================
    // AIO FEATURES: SENTENCE TYPING & DICTATION + IPA STUDIO
    // ==========================
    fun startListeningDictation(part: ToeicPart? = null, count: Int = 8) {
        val listeningParts = setOf(ToeicPart.PART_1, ToeicPart.PART_2, ToeicPart.PART_3, ToeicPart.PART_4)
        val pool = _uiState.value.allQuestions.filter { q ->
            (if (part != null) q.part == part else q.part in listeningParts) && q.audioText.isNotBlank()
        }
        val items = mutableListOf<SentenceDictationItem>()
        for (q in pool.shuffled()) {
            val rawLines = ttsManager.parseDialogueLines(q.audioText)
                .map { it.replace(Regex("^[MW][12]?:\\s*", RegexOption.IGNORE_CASE), "").trim() }
                .filter { it.length in 18..140 }
            val pickedLine = rawLines.firstOrNull() ?: continue
            items += SentenceDictationItem(
                id = "dict_${q.id}",
                badge = "Part ${q.part.code} · Mức ${q.difficulty}",
                englishSentence = pickedLine,
                vietnameseHint = q.explanationVi.ifBlank { q.prompt },
                ipaOrNote = q.skillTag.ifBlank { q.part.titleVi }
            )
            if (items.size >= count) break
        }
        if (items.isEmpty()) {
            showToast("Chưa tìm thấy câu nghe phù hợp để chép chính tả.")
            return
        }
        val title = if (part != null) "Dictation · Part ${part.code}" else "Nghe chép chính tả (Dictation)"
        _uiState.update {
            it.copy(
                activeDictation = SentenceDictationState(
                    title = title,
                    items = items,
                    isDictationMode = true
                )
            )
        }
    }

    fun startVocabSentenceTyping(topic: ToeicTopic = ToeicTopic.ALL, count: Int = 8) {
        val wordPool = _uiState.value.words.filter { w ->
            w.exampleEn.isNotBlank() &&
                w.exampleEn.length in 16..130 &&
                (topic == ToeicTopic.ALL || topic.tag in w.topicTags)
        }
        val colPool = if (topic == ToeicTopic.ALL) _uiState.value.collocations.filter { it.exampleEn.isNotBlank() } else emptyList()

        val items = mutableListOf<SentenceDictationItem>()
        wordPool.shuffled().take(count).forEach { w ->
            items += SentenceDictationItem(
                id = "typing_w_${w.id}",
                badge = "${w.lemma} (${w.pos})",
                englishSentence = w.exampleEn.trim(),
                vietnameseHint = w.exampleVi.ifBlank { "${w.lemma}: ${w.viMeaning}" },
                ipaOrNote = "US ${w.ipaUs.ifBlank { w.ipaUk }}"
            )
        }
        if (items.size < count && colPool.isNotEmpty()) {
            colPool.shuffled().take(count - items.size).forEach { col ->
                items += SentenceDictationItem(
                    id = "typing_c_${col.id}",
                    badge = "Collocation · ${col.phrase}",
                    englishSentence = col.exampleEn.trim(),
                    vietnameseHint = col.viMeaning,
                    ipaOrNote = col.phrase
                )
            }
        }
        if (items.isEmpty()) {
            showToast("Chưa có câu mẫu cho chủ đề này.")
            return
        }
        _uiState.update {
            it.copy(
                activeDictation = SentenceDictationState(
                    title = "Luyện gõ câu · ${topic.labelVi}",
                    items = items.shuffled().take(count),
                    isDictationMode = false,
                    showVietnameseHint = true
                )
            )
        }
    }

    fun toggleDictationMode() {
        val state = _uiState.value.activeDictation ?: return
        _uiState.update {
            it.copy(activeDictation = state.copy(isDictationMode = !state.isDictationMode))
        }
    }

    fun toggleDictationVietnameseHint() {
        val state = _uiState.value.activeDictation ?: return
        _uiState.update {
            it.copy(activeDictation = state.copy(showVietnameseHint = !state.showVietnameseHint))
        }
    }

    fun updateDictationInput(input: String) {
        val state = _uiState.value.activeDictation ?: return
        _uiState.update {
            it.copy(activeDictation = state.copy(typedInput = input))
        }
    }

    fun revealDictationHint() {
        val state = _uiState.value.activeDictation ?: return
        val item = state.items.getOrNull(state.currentIndex) ?: return
        val hinted = SentenceTypingEvaluator.revealNextWordHint(item.englishSentence, state.typedInput)
        _uiState.update {
            it.copy(activeDictation = state.copy(typedInput = hinted))
        }
    }

    fun checkDictationAnswer() {
        val state = _uiState.value.activeDictation ?: return
        val item = state.items.getOrNull(state.currentIndex) ?: return
        val eval = SentenceTypingEvaluator.evaluate(item.englishSentence, state.typedInput)
        val alreadyEvaluated = state.evaluation != null
        val newPassed = if (!alreadyEvaluated && eval.passed) state.passedCount + 1 else state.passedCount
        _uiState.update {
            it.copy(
                activeDictation = state.copy(
                    evaluation = eval,
                    passedCount = newPassed
                )
            )
        }
        if (eval.passed) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.recordListeningPractice("dict-${item.id}")
            }
        }
    }

    fun retryDictationItem() {
        val state = _uiState.value.activeDictation ?: return
        _uiState.update {
            it.copy(
                activeDictation = state.copy(
                    typedInput = "",
                    evaluation = null
                )
            )
        }
    }

    fun nextDictationItem() {
        val state = _uiState.value.activeDictation ?: return
        ttsManager.stop()
        val nextIdx = state.currentIndex + 1
        if (nextIdx >= state.items.size) {
            _uiState.update { it.copy(activeDictation = state.copy(finished = true)) }
        } else {
            _uiState.update {
                it.copy(
                    activeDictation = state.copy(
                        currentIndex = nextIdx,
                        typedInput = "",
                        evaluation = null
                    )
                )
            }
        }
    }

    fun closeDictation() {
        ttsManager.stop()
        _uiState.update { it.copy(activeDictation = null) }
    }

    fun openIpaStudio() {
        _uiState.update { it.copy(showIpaStudio = true) }
    }

    fun closeIpaStudio() {
        ttsManager.stop()
        _uiState.update { it.copy(showIpaStudio = false) }
    }

    // ==========================
    // TEXT-TO-VOCAB EXTRACTOR (OFFLINE)
    // ==========================
    private val extractorStopWords = setOf(
        "the", "and", "for", "with", "this", "that", "from", "have", "has", "had",
        "been", "will", "would", "could", "should", "your", "their", "there", "here",
        "into", "about", "which", "where", "when", "what", "who", "whom", "whose",
        "are", "was", "were", "not", "but", "you", "they", "them", "our", "his", "her",
        "she", "him", "its", "can", "may", "might", "also", "more", "most", "some",
        "any", "all", "each", "than", "then", "very", "just", "only", "please"
    )

    fun openTextVocabExtractor() {
        _uiState.update {
            it.copy(
                textVocabExtractor = TextVocabExtractorState(
                    sourceText = "Dear Valued Clients,\nPlease be advised that our quarterly budget meeting has been postponed until next Friday. All department managers must submit their revised proposals before the deadline."
                )
            )
        }
    }

    fun closeTextVocabExtractor() {
        _uiState.update { it.copy(textVocabExtractor = null) }
    }

    fun updateExtractorText(text: String) {
        val current = _uiState.value.textVocabExtractor ?: return
        _uiState.update { it.copy(textVocabExtractor = current.copy(sourceText = text)) }
    }

    fun extractVocabFromText() {
        val current = _uiState.value.textVocabExtractor ?: return
        val raw = current.sourceText
        if (raw.isBlank()) {
            showToast("Vui lòng dán hoặc nhập đoạn văn bản tiếng Anh.")
            return
        }
        _uiState.update { it.copy(textVocabExtractor = current.copy(isProcessing = true)) }
        viewModelScope.launch(Dispatchers.IO) {
            val tokens = Regex("[A-Za-z']{3,}")
                .findAll(raw)
                .map { it.value.trim('\'').lowercase() }
                .filter { it.length >= 3 && it !in extractorStopWords }
                .distinct()
                .take(80)
                .toList()

            val cefrOrder = mapOf("C1" to 0, "B2" to 1, "B1" to 2, "A2" to 3, "A1" to 4)
            val found = mutableMapOf<String, WordItem>()
            for (tok in tokens) {
                val w = repository.lookupWordBySurface(tok)
                if (w != null && w.lemma.lowercase() !in extractorStopWords) {
                    found[w.id] = w
                }
            }
            val sorted = found.values.sortedWith(
                compareBy<WordItem> { cefrOrder[it.cefrLevel.uppercase()] ?: 5 }
                    .thenBy { it.lemma }
            )
            _uiState.update { state ->
                val latest = state.textVocabExtractor ?: return@update state
                state.copy(
                    textVocabExtractor = latest.copy(
                        extractedWords = sorted,
                        isProcessing = false
                    ),
                    toastMessage = if (sorted.isEmpty()) "Không tìm thấy từ vựng TOEIC phù hợp trong đoạn văn." else "Đã trích xuất ${sorted.size} từ vựng TOEIC!"
                )
            }
        }
    }

    fun saveExtractedWordToFsrs(wordId: String) {
        val current = _uiState.value.textVocabExtractor ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveWordToFsrsQueue(wordId)
            _uiState.update { state ->
                val latest = state.textVocabExtractor ?: return@update state
                state.copy(
                    textVocabExtractor = latest.copy(savedWordIds = latest.savedWordIds + wordId),
                    toastMessage = "Đã lưu từ vào hàng đợi ôn tập FSRS!"
                )
            }
        }
    }

    fun saveAllExtractedWordsToFsrs() {
        val current = _uiState.value.textVocabExtractor ?: return
        val toSave = current.extractedWords.map { it.id }.filter { it !in current.savedWordIds }
        if (toSave.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            toSave.forEach { repository.saveWordToFsrsQueue(it) }
            _uiState.update { state ->
                val latest = state.textVocabExtractor ?: return@update state
                state.copy(
                    textVocabExtractor = latest.copy(savedWordIds = latest.savedWordIds + toSave),
                    toastMessage = "Đã lưu ${toSave.size} từ vào hàng đợi FSRS!"
                )
            }
        }
    }

    fun startTypingFromExtractedText() {
        val current = _uiState.value.textVocabExtractor ?: return
        val sentences = current.sourceText
            .split(Regex("(?<=[.!?])\\s+|\\n+"))
            .map { it.trim() }
            .filter { it.length >= 12 && it.contains(' ') }
            .take(10)
        if (sentences.isEmpty()) {
            showToast("Đoạn văn chưa có câu hoàn chỉnh (≥12 ký tự) để luyện gõ.")
            return
        }
        val items = sentences.mapIndexed { idx, s ->
            SentenceDictationItem(
                id = "custom_txt_$idx",
                badge = "Câu ${idx + 1} · Văn bản tự nhập",
                englishSentence = s,
                vietnameseHint = "Đoạn văn bạn đã nhập ở Trình trích xuất từ vựng.",
                ipaOrNote = ""
            )
        }
        _uiState.update {
            it.copy(
                textVocabExtractor = null,
                activeDictation = SentenceDictationState(
                    title = "Gõ câu từ Văn bản của bạn",
                    items = items,
                    isDictationMode = false,
                    showVietnameseHint = false
                )
            )
        }
    }

    // ==========================
    // PART 7 BILINGUAL READING & TRANSLATION STUDIO
    // ==========================
    fun openReadingTranslationStudio(questionId: String? = null) {
        val passages = _uiState.value.allQuestions
            .filter { it.part == ToeicPart.PART_7 && it.passage.isNotBlank() }
            .distinctBy { it.groupId.ifBlank { it.id } }
            .take(40)
        if (passages.isEmpty()) {
            showToast("Chưa có bài đọc Part 7 sẵn sàng.")
            return
        }
        val startIdx = if (questionId != null) {
            passages.indexOfFirst { it.id == questionId }.takeIf { it >= 0 } ?: 0
        } else 0
        loadReadingTranslationPassage(passages, startIdx)
    }

    fun selectReadingTranslationPassage(index: Int) {
        val current = _uiState.value.readingTranslation ?: return
        if (index !in current.passages.indices) return
        loadReadingTranslationPassage(current.passages, index)
    }

    private fun loadReadingTranslationPassage(passages: List<ToeicQuestion>, index: Int) {
        val q = passages[index]
        val sentences = q.passage
            .replace("\r\n", "\n")
            .split(Regex("(?<=[.!?])\\s+|\\n+"))
            .map { it.trim() }
            .filter { it.length >= 10 }
            .take(16)

        _uiState.update {
            it.copy(
                readingTranslation = ReadingTranslationState(
                    passages = passages,
                    passageIndex = index,
                    sentences = sentences
                )
            )
        }
        // Extract TOEIC keywords per sentence in background
        viewModelScope.launch(Dispatchers.IO) {
            val kwMap = mutableMapOf<Int, List<WordItem>>()
            sentences.forEachIndexed { sIdx, sentence ->
                val tokens = Regex("[A-Za-z']{4,}")
                    .findAll(sentence)
                    .map { it.value.trim('\'').lowercase() }
                    .filter { it !in extractorStopWords }
                    .distinct()
                    .take(12)
                val words = tokens.toList().mapNotNull { repository.lookupWordBySurface(it) }
                    .distinctBy { it.id }
                    .take(5)
                if (words.isNotEmpty()) {
                    kwMap[sIdx] = words
                }
            }
            _uiState.update { state ->
                val latest = state.readingTranslation ?: return@update state
                if (latest.passageIndex != index) return@update state
                state.copy(readingTranslation = latest.copy(sentenceKeywords = kwMap))
            }
        }
    }

    fun updateSentenceTranslation(sentenceIdx: Int, text: String) {
        val current = _uiState.value.readingTranslation ?: return
        _uiState.update {
            it.copy(
                readingTranslation = current.copy(
                    userTranslations = current.userTranslations + (sentenceIdx to text)
                )
            )
        }
    }

    fun toggleRevealSentenceAnalysis(sentenceIdx: Int) {
        val current = _uiState.value.readingTranslation ?: return
        val nextSet = if (sentenceIdx in current.revealedSentences) {
            current.revealedSentences - sentenceIdx
        } else {
            current.revealedSentences + sentenceIdx
        }
        _uiState.update {
            it.copy(readingTranslation = current.copy(revealedSentences = nextSet))
        }
    }

    fun closeReadingTranslationStudio() {
        ttsManager.stop()
        _uiState.update { it.copy(readingTranslation = null) }
    }

    // ==========================
    // VISUAL CONTEXT STUDIO (CONTEXTUAL IMAGES & SCENES)
    // ==========================
    fun openVisualContextStudio() {
        _uiState.update { it.copy(showVisualContextStudio = true) }
    }

    fun closeVisualContextStudio() {
        ttsManager.stop()
        _uiState.update { it.copy(showVisualContextStudio = false) }
    }

    fun startPart1SceneDictation(part1Question: ToeicQuestion) {
        val correctText = part1Question.options.getOrNull(part1Question.correctIndex)?.trim()
            ?: part1Question.audioText.trim()
        if (correctText.isBlank()) return
        val item = SentenceDictationItem(
            id = "p1_scene_${part1Question.id}",
            badge = "Ảnh ngữ cảnh Part 1 · ${part1Question.id}",
            englishSentence = correctText,
            vietnameseHint = part1Question.explanationVi.ifBlank { "Mô tả bức ảnh ngữ cảnh công sở TOEIC Part 1." },
            ipaOrNote = part1Question.skillTag
        )
        _uiState.update {
            it.copy(
                showVisualContextStudio = false,
                activeDictation = SentenceDictationState(
                    title = "Gõ câu mô tả Ảnh Ngữ cảnh",
                    items = listOf(item),
                    isDictationMode = true,
                    showVietnameseHint = false
                )
            )
        }
    }

    fun startTatoebaDictation(difficulty: String? = null, count: Int = 10) {
        viewModelScope.launch(Dispatchers.IO) {
            val pairs = repository.getRandomSentencePairs(difficulty = difficulty, limit = count)
            if (pairs.isEmpty()) {
                _uiState.update { it.copy(toastMessage = "Chưa có dữ liệu câu song ngữ Tatoeba.") }
                return@launch
            }
            val items = pairs.map { sp ->
                SentenceDictationItem(
                    id = "tat_${sp.id}",
                    badge = "Tatoeba · Mức ${sp.difficulty} (${sp.wordCount} từ)",
                    englishSentence = sp.enText,
                    vietnameseHint = sp.viText,
                    ipaOrNote = "CC-BY 2.0"
                )
            }
            val diffLabel = when (difficulty) {
                "400" -> "Cơ bản"
                "600" -> "Trung bình"
                "800" -> "Nâng cao"
                else -> "Ngẫu nhiên"
            }
            _uiState.update {
                it.copy(
                    activeDictation = SentenceDictationState(
                        title = "Tatoeba Dictation · $diffLabel",
                        items = items,
                        isDictationMode = true,
                        showVietnameseHint = false
                    )
                )
            }
        }
    }
    fun openGoalsDialog() {
        _uiState.update { it.copy(showGoalsDialog = true) }
    }

    fun closeGoalsDialog() {
        _uiState.update { it.copy(showGoalsDialog = false) }
    }

    fun saveStudyGoalsAndReminder(settings: StudyGoalSettings) {
        repository.saveStudyGoalSettings(settings)
        if (settings.reminderEnabled) {
            studyReminderScheduler.scheduleDailyReminder(settings.reminderHour, settings.reminderMinute)
        } else {
            studyReminderScheduler.cancelDailyReminder()
        }
        val timeText = String.format(java.util.Locale.US, "%02d:%02d", settings.reminderHour, settings.reminderMinute)
        val msg = if (settings.reminderEnabled) {
            "Đã lưu mục tiêu & bật nhắc học lúc $timeText hằng ngày!"
        } else {
            "Đã lưu mục tiêu Ngày / Tuần / Tháng!"
        }
        _uiState.update { it.copy(studyGoals = settings, showGoalsDialog = false, toastMessage = msg) }
    }

    fun sendTestStudyReminder() {
        if (!studyReminderScheduler.hasNotificationPermission()) {
            showToast("Vui lòng cấp quyền Thông báo để nhận nhắc nhở giờ học.")
            return
        }
        studyReminderScheduler.sendReminderNotificationNow(isTest = true)
        showToast("Đã gửi thông báo thử — kiểm tra thanh thông báo của bạn!")
    }

    // ==========================
    // OFFLINE PACK MANAGER (PROFILE TAB)
    // ==========================
    private var offlineDownloadJob: Job? = null

    fun refreshOfflinePackStatus() {
        val words = _uiState.value.words
        if (words.isEmpty()) return
        viewModelScope.launch {
            val status = offlinePackManager.inspectStatus(words)
            _uiState.update { current ->
                current.copy(
                    offlinePackStatus = if (current.offlinePackStatus.isDownloading) {
                        current.offlinePackStatus
                    } else {
                        status
                    }
                )
            }
        }
    }

    fun downloadAllMissingImages() {
        if (offlineDownloadJob?.isActive == true) return
        val words = _uiState.value.words
        if (words.isEmpty()) return
        offlineDownloadJob = viewModelScope.launch {
            val status = offlinePackManager.inspectStatus(words)
            val missing = status.missingImagePaths
            if (missing.isEmpty()) {
                _uiState.update { it.copy(offlinePackStatus = status, toastMessage = "Kho ảnh offline đã đầy đủ 100%!") }
                return@launch
            }
            _uiState.update {
                it.copy(
                    offlinePackStatus = status.copy(
                        isDownloading = true,
                        downloadProgressCount = 0,
                        downloadTotalCount = missing.size
                    )
                )
            }
            val downloaded = offlinePackManager.downloadMissingImages(missing) { done, total ->
                _uiState.update { state ->
                    state.copy(
                        offlinePackStatus = state.offlinePackStatus.copy(
                            isDownloading = true,
                            downloadProgressCount = done,
                            downloadTotalCount = total
                        )
                    )
                }
            }
            val updatedStatus = offlinePackManager.inspectStatus(words)
            _uiState.update {
                it.copy(
                    offlinePackStatus = updatedStatus,
                    toastMessage = "Đã tải xong $downloaded ảnh ngữ cảnh về máy!"
                )
            }
        }
    }

    fun cancelMissingImagesDownload() {
        offlineDownloadJob?.cancel()
        offlineDownloadJob = null
        viewModelScope.launch {
            val updated = offlinePackManager.inspectStatus(_uiState.value.words)
            _uiState.update {
                it.copy(
                    offlinePackStatus = updated,
                    toastMessage = "Đã tạm dừng tải. Tiến độ đã tải được giữ nguyên."
                )
            }
        }
    }

    fun clearDownloadedOfflineImages() {
        viewModelScope.launch(Dispatchers.IO) {
            val deleted = offlinePackManager.clearDownloadedImages()
            val updated = offlinePackManager.inspectStatus(_uiState.value.words)
            _uiState.update {
                it.copy(
                    offlinePackStatus = updated,
                    toastMessage = "Đã xóa $deleted ảnh tải thêm (vẫn giữ 550 ảnh gốc trong app)."
                )
            }
        }
    }

    fun updateAllProResourcesAndImages() {
        if (offlineDownloadJob?.isActive == true) return
        val words = _uiState.value.words
        offlineDownloadJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    offlinePackStatus = state.offlinePackStatus.copy(
                        isUpdatingProResources = true,
                        proUpdateMessage = "Đang kết nối kho ảnh ngữ cảnh Full HD..."
                    )
                )
            }
            val proRes = offlinePackManager.downloadProResourcePacks { msg ->
                _uiState.update { state ->
                    state.copy(
                        offlinePackStatus = state.offlinePackStatus.copy(
                            isUpdatingProResources = true,
                            proUpdateMessage = msg
                        )
                    )
                }
            }
            val proOkCount = proRes.getOrNull() ?: 0
            val proErr = proRes.exceptionOrNull()?.localizedMessage

            val status = offlinePackManager.inspectStatus(words)
            val missing = status.missingImagePaths
            var downloadedImgs = 0
            if (missing.isNotEmpty()) {
                _uiState.update {
                    it.copy(
                        offlinePackStatus = status.copy(
                            isUpdatingProResources = true,
                            isDownloading = true,
                            downloadProgressCount = 0,
                            downloadTotalCount = missing.size,
                            proUpdateMessage = "Đang tải ${missing.size} ảnh từ vựng offline..."
                        )
                    )
                }
                downloadedImgs = offlinePackManager.downloadMissingImages(missing) { done, total ->
                    _uiState.update { state ->
                        state.copy(
                            offlinePackStatus = state.offlinePackStatus.copy(
                                isUpdatingProResources = true,
                                isDownloading = true,
                                downloadProgressCount = done,
                                downloadTotalCount = total,
                                proUpdateMessage = "Đang tải ảnh $done/$total..."
                            )
                        )
                    }
                }
            }

            val finalStatus = offlinePackManager.inspectStatus(words)
            if (proOkCount > 0) {
                gameSoundManager.reloadProAudio()
                gameSoundManager.play(GameSfx.CHEST)
            }
            val summaryMsg = when {
                proErr != null -> "Ảnh: +$downloadedImgs · Gói ảnh offline lỗi: $proErr"
                else -> "Cập nhật hoàn tất: +$proOkCount tài nguyên & Ảnh Full HD!"
            }
            _uiState.update {
                it.copy(
                    offlinePackStatus = finalStatus,
                    toastMessage = summaryMsg
                )
            }
        }
    }

    // ==========================
    // UX SETTINGS, GRAMMAR ROADMAP, GLOBAL SEARCH & ONBOARDING
    // ==========================
    fun setThemeMode(mode: Int) {
        repository.saveThemeMode(mode)
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun toggleAutoPlayVocabAudio() {
        val next = !_uiState.value.autoPlayVocabAudio
        repository.saveAutoPlayVocabAudio(next)
        _uiState.update {
            it.copy(
                autoPlayVocabAudio = next,
                toastMessage = if (next) "Đã bật tự phát âm khi chuyển thẻ" else "Đã tắt tự phát âm"
            )
        }
    }

    fun setReadingFontScale(scale: Float) {
        val clamped = scale.coerceIn(0.85f, 1.3f)
        repository.saveReadingFontScale(clamped)
        _uiState.update { it.copy(readingFontScale = clamped) }
    }

    fun completeOnboarding() {
        repository.setOnboardingCompleted(true)
        _uiState.update { it.copy(showOnboarding = false) }
    }

    fun openGlobalSearch() {
        _uiState.update { it.copy(showGlobalSearch = true) }
    }

    fun closeGlobalSearch() {
        _uiState.update { it.copy(showGlobalSearch = false) }
    }

    fun openLearningTreeDialog() {
        _uiState.update { it.copy(showLearningTreeDialog = true) }
    }

    fun closeLearningTreeDialog() {
        _uiState.update { it.copy(showLearningTreeDialog = false) }
    }

    fun selectGrammarSubTab(tab: Int) {
        _uiState.update { it.copy(grammarSubTab = tab) }
    }

    fun openGrammarLessonByIndex(index: Int) {
        val safeIdx = index.coerceIn(0, (_uiState.value.grammarGuides.size - 1).coerceAtLeast(0))
        _uiState.update {
            it.copy(
                selectedTab = 2,
                grammarSubTab = 1,
                selectedGrammarIndex = safeIdx
            )
        }
    }

    fun toggleGrammarCompleted(id: String) {
        val updated = repository.toggleCompletedGrammarId(id)
        _uiState.update { it.copy(completedGrammarIds = updated) }
    }

    fun markGrammarCompleted(id: String) {
        val wasCompleted = id in _uiState.value.completedGrammarIds
        val updated = repository.markGrammarCompleted(id)
        _uiState.update { it.copy(completedGrammarIds = updated) }
        if (!wasCompleted) {
            val earnedTok = tokenEconomyManager.earnTokens(25, "Hoàn thành chuyên đề Ngữ pháp", dailySummary.value.streakDays)
            gameSoundManager.play(GameSfx.COIN, 0.55f)
            viewModelScope.launch(Dispatchers.IO) {
                repository.awardBonusXp(20, "grammar-$id")
            }
            syncWalletAndHandleRankUps(xpDelta = 20)
            _uiState.update { it.copy(toastMessage = "+$earnedTok Xu · +20 XP!") }
        }
    }

    fun saveWordDirectlyToFsrs(surface: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val word = repository.lookupWordBySurface(surface)
            if (word == null) {
                _uiState.update { it.copy(toastMessage = "Chưa tìm thấy '$surface' trong từ điển 5.000 từ.") }
            } else {
                repository.saveWordToFsrsQueue(word.id)
                _uiState.update { it.copy(toastMessage = "Đã lưu nhanh '${word.lemma}' vào FSRS!") }
            }
        }
    }

    fun toggleStrictUnlock() {
        val next = !_uiState.value.strictUnlockEnabled
        repository.setStrictUnlockEnabled(next)
        _uiState.update {
            it.copy(
                strictUnlockEnabled = next,
                toastMessage = if (next) "Đã bật chế độ Mở khóa theo 4 kỹ năng" else "Đã tắt khóa lộ trình (mở tự do)"
            )
        }
    }

    fun dismissRewardCelebration() {
        _uiState.update { it.copy(rewardCelebration = null) }
    }

    fun startVocabUnitGateExam(unitIndex: Int) {
        val gateId = "vocab_unit_$unitIndex"
        val remSec = tokenEconomyManager.getGateCooldownRemainingSec(gateId)
        if (remSec > 0) {
            _uiState.update { it.copy(pendingCooldownGateId = gateId, pendingCooldownSec = remSec) }
            return
        }
        val state = _uiState.value
        val filtered = filterWords(
            words = state.words,
            topic = state.selectedTopic,
            cefr = state.selectedCefrFilter,
            pos = state.selectedPosFilter,
            query = ""
        )
        val fromIdx = unitIndex * VOCAB_UNIT_SIZE
        val toIdx = minOf(filtered.size, fromIdx + VOCAB_UNIT_SIZE)
        if (fromIdx >= toIdx) {
            showToast("Không đủ từ trong Unit ${unitIndex + 1} để thi mở khóa.")
            return
        }
        val unitWords = filtered.subList(fromIdx, toIdx).shuffled()
        val distractorPool = (unitWords + state.words.shuffled().take(80)).distinctBy { it.id }
        fun wordAt(idx: Int): WordItem = unitWords[idx % unitWords.size]

        val items = mutableListOf<SectionCheckItem>()
        // 1-2: Nghe phát âm -> chọn nghĩa đúng
        for (i in 0..1) {
            val w = wordAt(i)
            val dist = distractorPool.filter { it.id != w.id && it.viMeaning.isNotBlank() && it.viMeaning != w.viMeaning }.shuffled().take(3).map { it.viMeaning }
            val opts = (listOf(w.viMeaning) + dist).shuffled()
            items += SectionCheckItem(
                id = "gate_l_${i}_${w.id}",
                type = SectionCheckType.MEANING_MCQ,
                badge = "Câu ${items.size + 1}/10 · Nghe hiểu",
                promptTitle = "Nghe phát âm và chọn nghĩa tiếng Việt đúng:",
                subtitleHint = "Bấm nút Nghe ở trên để kiểm tra phản xạ nghe",
                ipaHint = "",
                audioText = w.lemma,
                options = opts,
                correctOptionIndex = opts.indexOf(w.viMeaning).coerceAtLeast(0),
                expectedText = w.viMeaning
            )
        }
        // 3-4: Từ vựng Anh -> chọn nghĩa Việt
        for (i in 2..3) {
            val w = wordAt(i)
            val dist = distractorPool.filter { it.id != w.id && it.viMeaning.isNotBlank() && it.viMeaning != w.viMeaning }.shuffled().take(3).map { it.viMeaning }
            val opts = (listOf(w.viMeaning) + dist).shuffled()
            items += SectionCheckItem(
                id = "gate_en2vi_${i}_${w.id}",
                type = SectionCheckType.MEANING_MCQ,
                badge = "Câu ${items.size + 1}/10 · Nghĩa từ vựng",
                promptTitle = "Từ \"${w.lemma}\" (${w.pos}) có nghĩa là gì?",
                subtitleHint = w.exampleEn,
                ipaHint = w.ipaUs.ifBlank { w.ipaUk },
                audioText = w.lemma,
                options = opts,
                correctOptionIndex = opts.indexOf(w.viMeaning).coerceAtLeast(0),
                expectedText = w.viMeaning
            )
        }
        // 5-6: Nghĩa Việt -> chọn từ tiếng Anh đúng
        for (i in 4..5) {
            val w = wordAt(i)
            val dist = distractorPool.filter { it.id != w.id && it.lemma.isNotBlank() && it.lemma != w.lemma }.shuffled().take(3).map { it.lemma }
            val opts = (listOf(w.lemma) + dist).shuffled()
            items += SectionCheckItem(
                id = "gate_vi2en_${i}_${w.id}",
                type = SectionCheckType.MEANING_MCQ,
                badge = "Câu ${items.size + 1}/10 · Chọn từ chuẩn",
                promptTitle = "Từ nào có nghĩa là: \"${w.viMeaning}\"?",
                subtitleHint = w.enMeaning.ifBlank { w.exampleEn },
                ipaHint = "${w.pos} · ${w.cefrLevel}",
                audioText = w.lemma,
                options = opts,
                correctOptionIndex = opts.indexOf(w.lemma).coerceAtLeast(0),
                expectedText = w.lemma
            )
        }
        // 7-8: Điền từ vào câu ngữ cảnh (cloze MCQ)
        for (i in 6..7) {
            val w = wordAt(i)
            val masked = if (w.exampleEn.contains(w.lemma, ignoreCase = true)) {
                w.exampleEn.replace(Regex("\\b${Regex.escape(w.lemma)}\\w*", RegexOption.IGNORE_CASE), "_____")
            } else {
                "Nghĩa: ${w.viMeaning}"
            }
            val dist = distractorPool.filter { it.id != w.id && it.lemma.isNotBlank() && it.lemma != w.lemma }.shuffled().take(3).map { it.lemma }
            val opts = (listOf(w.lemma) + dist).shuffled()
            items += SectionCheckItem(
                id = "gate_ctx_${i}_${w.id}",
                type = SectionCheckType.MEANING_MCQ,
                badge = "Câu ${items.size + 1}/10 · Ngữ cảnh câu",
                promptTitle = masked,
                subtitleHint = "Gợi ý nghĩa: ${w.exampleVi.ifBlank { w.viMeaning }}",
                ipaHint = w.pos,
                audioText = w.lemma,
                options = opts,
                correctOptionIndex = opts.indexOf(w.lemma).coerceAtLeast(0),
                expectedText = w.lemma
            )
        }
        // 9: Viết chính tả từ vựng
        run {
            val w = wordAt(8)
            val cloze = if (w.exampleEn.contains(w.lemma, ignoreCase = true)) {
                w.exampleEn.replace(Regex("\\b${Regex.escape(w.lemma)}\\w*", RegexOption.IGNORE_CASE), "_____")
            } else {
                "Gợi ý chữ cái đầu: '${w.lemma.take(1)}...' (${w.lemma.length} ký tự)"
            }
            items += SectionCheckItem(
                id = "gate_write_${w.id}",
                type = SectionCheckType.WRITING_SPELLING,
                badge = "Câu ${items.size + 1}/10 · Viết chính tả",
                promptTitle = "Viết từ tiếng Anh: \"${w.viMeaning}\"",
                subtitleHint = cloze,
                ipaHint = "${w.ipaUs.ifBlank { w.ipaUk }} (${w.pos})",
                audioText = w.lemma,
                expectedText = w.lemma,
                acceptedAnswers = listOf(w.lemma)
            )
        }
        // 10: Phát âm chuẩn
        run {
            val w = wordAt(9)
            items += SectionCheckItem(
                id = "gate_speak_${w.id}",
                type = SectionCheckType.PRONUNCIATION,
                badge = "Câu ${items.size + 1}/10 · Phát âm",
                promptTitle = w.lemma,
                subtitleHint = w.viMeaning,
                ipaHint = w.ipaUs.ifBlank { w.ipaUk },
                audioText = w.lemma,
                expectedText = w.lemma
            )
        }

        ttsManager.stop()
        _uiState.update {
            it.copy(
                vocabUnitUnlockPromptIndex = null,
                activeSectionCheck = SectionCheckState(
                    title = "Kiểm tra Unit ${unitIndex + 1} (10 câu)",
                    items = items,
                    gateTargetId = "vocab_unit_$unitIndex"
                )
            )
        }
    }

    fun startGrammarStageGateExam(stageIndex: Int, stageTitle: String, guidesInStage: List<GrammarGuide>) {
        val gateId = "grammar_stage_$stageIndex"
        val remSec = tokenEconomyManager.getGateCooldownRemainingSec(gateId)
        if (remSec > 0) {
            _uiState.update { it.copy(pendingCooldownGateId = gateId, pendingCooldownSec = remSec) }
            return
        }
        val state = _uiState.value
        val shuffledGuides = guidesInStage.ifEmpty { state.grammarGuides }.shuffled()
        if (shuffledGuides.isEmpty()) return
        fun guideAt(idx: Int): GrammarGuide = shuffledGuides[idx % shuffledGuides.size]

        val stageKeywords = shuffledGuides.flatMap { it.tags + it.title.split(" ", "(", ")", "/").filter { t -> t.length >= 3 } }.distinct()
        val p5All = state.allQuestions.filter { it.part == ToeicPart.PART_5 || it.part == ToeicPart.PART_6 }
        val p5Matched = p5All.filter { q ->
            stageKeywords.any { kw -> q.skillTag.contains(kw, true) || q.explanationVi.contains(kw, true) }
        }.shuffled()
        val p5Pool = (p5Matched + p5All.shuffled()).distinctBy { it.id }

        val items = mutableListOf<SectionCheckItem>()
        // 1-2: Nghe câu ví dụ Ngữ pháp -> chọn ý nghĩa
        for (i in 0..1) {
            val g = guideAt(i)
            val otherVi = state.grammarGuides.filter { it.id != g.id && it.exampleVi != g.exampleVi }.shuffled().take(3).map { it.exampleVi }
            val opts = (listOf(g.exampleVi) + otherVi).shuffled()
            items += SectionCheckItem(
                id = "gg_l_${i}_${g.id}",
                type = SectionCheckType.MEANING_MCQ,
                badge = "Câu ${items.size + 1}/10 · Nghe câu mẫu",
                promptTitle = "Nghe câu ví dụ và chọn ý nghĩa đúng:",
                subtitleHint = "Chuyên đề: ${g.title}",
                audioText = g.exampleEn,
                options = opts,
                correctOptionIndex = opts.indexOf(g.exampleVi).coerceAtLeast(0),
                expectedText = g.exampleVi
            )
        }
        // 3-6: 4 câu Trắc nghiệm TOEIC Part 5/6 ngẫu nhiên gắn với Giai đoạn
        p5Pool.take(4).forEachIndexed { idx, q ->
            items += SectionCheckItem(
                id = "gg_p5_${idx}_${q.id}",
                type = SectionCheckType.MEANING_MCQ,
                badge = "Câu ${items.size + 1}/10 · Thực chiến Part ${q.part.code}",
                promptTitle = q.prompt,
                subtitleHint = q.skillTag,
                options = q.options,
                correctOptionIndex = q.correctIndex,
                expectedText = q.options.getOrElse(q.correctIndex) { "" }
            )
        }
        // 7-8: Nhận diện Công thức & Bẫy Ngữ pháp
        for (i in 2..3) {
            val g = guideAt(i)
            val distFormulas = state.grammarGuides.filter { it.id != g.id && it.formula != g.formula }.shuffled().take(3).map { it.formula }
            val opts = (listOf(g.formula) + distFormulas).shuffled()
            items += SectionCheckItem(
                id = "gg_f_${i}_${g.id}",
                type = SectionCheckType.MEANING_MCQ,
                badge = "Câu ${items.size + 1}/10 · Công thức Ngữ pháp",
                promptTitle = "Công thức chuẩn cho \"${g.title}\" là gì?",
                subtitleHint = g.summary,
                audioText = g.exampleEn,
                options = opts,
                correctOptionIndex = opts.indexOf(g.formula).coerceAtLeast(0),
                expectedText = g.formula
            )
        }
        // 9: Phát âm chuẩn câu Ngữ pháp
        run {
            val gSpeak = guideAt(4)
            items += SectionCheckItem(
                id = "gg_s_${gSpeak.id}",
                type = SectionCheckType.PRONUNCIATION,
                badge = "Câu ${items.size + 1}/10 · Nói chuẩn cấu trúc",
                promptTitle = "Đọc to câu: ${gSpeak.exampleEn}",
                subtitleHint = gSpeak.exampleVi,
                audioText = gSpeak.exampleEn,
                expectedText = gSpeak.exampleEn
            )
        }
        // 10: Viết từ khóa cấu trúc
        val wWrite = state.words.filter { it.pos.contains("verb", true) || it.pos.contains("noun", true) || it.pos.contains("adj", true) }.shuffled().firstOrNull()
        if (wWrite != null) {
            items += SectionCheckItem(
                id = "gg_w_${wWrite.id}",
                type = SectionCheckType.WRITING_SPELLING,
                badge = "Câu ${items.size + 1}/10 · Viết chính tả",
                promptTitle = "Gõ đúng từ tiếng Anh: ${wWrite.viMeaning}",
                subtitleHint = "Từ loại: ${wWrite.pos}",
                ipaHint = wWrite.ipaUs.ifBlank { wWrite.ipaUk },
                audioText = wWrite.lemma,
                expectedText = wWrite.lemma,
                acceptedAnswers = listOf(wWrite.lemma)
            )
        }

        ttsManager.stop()
        _uiState.update {
            it.copy(
                activeSectionCheck = SectionCheckState(
                    title = "Kiểm tra · $stageTitle (${items.size} câu)",
                    items = items,
                    gateTargetId = "grammar_stage_$stageIndex"
                )
            )
        }
    }

    // ==========================
    // HANDS-FREE AUDIO / PODCAST MODE
    // ==========================
    private var handsFreeJob: Job? = null

    fun startHandsFreeAudio(onlyDue: Boolean = false) {
        val state = _uiState.value
        val dueIds = dueWordIds.value
        val pool = if (onlyDue && dueIds.isNotEmpty()) {
            state.words.filter { it.id in dueIds }
        } else {
            filterWords(
                words = state.words,
                topic = state.selectedTopic,
                cefr = state.selectedCefrFilter,
                pos = state.selectedPosFilter,
                query = ""
            ).take(40)
        }
        if (pool.isEmpty()) {
            showToast("Chưa có từ vựng để phát rảnh tay.")
            return
        }
        val title = if (onlyDue) "Nghe rảnh tay · Từ đến hạn FSRS (${pool.size})" else "Nghe rảnh tay · ${state.selectedTopic.labelVi} (${pool.size} từ)"
        _uiState.update {
            it.copy(handsFreeState = HandsFreeAudioState(title = title, words = pool, currentIndex = 0, isPlaying = true))
        }
        runHandsFreeLoop()
    }

    private fun runHandsFreeLoop() {
        handsFreeJob?.cancel()
        handsFreeJob = viewModelScope.launch {
            while (true) {
                val hf = _uiState.value.handsFreeState ?: break
                if (!hf.isPlaying) break
                val w = hf.words.getOrNull(hf.currentIndex) ?: break
                ttsManager.speakBilingualWord(
                    englishWord = w.lemma,
                    viMeaning = w.viMeaning,
                    exampleEn = w.exampleEn,
                    speed = _uiState.value.ttsSpeed,
                    accentIndex = _uiState.value.preferredAccentIndex
                )
                // Wait proportional to sentence length (approx 5.5 - 7.5 seconds) before advancing
                delay(6500L)
                val latest = _uiState.value.handsFreeState ?: break
                if (!latest.isPlaying) break
                val nextIdx = (latest.currentIndex + 1) % latest.words.size
                _uiState.update { it.copy(handsFreeState = latest.copy(currentIndex = nextIdx)) }
            }
        }
    }

    fun toggleHandsFreePlayPause() {
        val hf = _uiState.value.handsFreeState ?: return
        val nextPlaying = !hf.isPlaying
        _uiState.update { it.copy(handsFreeState = hf.copy(isPlaying = nextPlaying)) }
        if (nextPlaying) {
            runHandsFreeLoop()
        } else {
            handsFreeJob?.cancel()
            ttsManager.stop()
        }
    }

    fun stepHandsFreeWord(delta: Int) {
        val hf = _uiState.value.handsFreeState ?: return
        if (hf.words.isEmpty()) return
        val nextIdx = (hf.currentIndex + delta + hf.words.size) % hf.words.size
        _uiState.update { it.copy(handsFreeState = hf.copy(currentIndex = nextIdx)) }
        if (hf.isPlaying) runHandsFreeLoop()
    }

    fun closeHandsFreeAudio() {
        handsFreeJob?.cancel()
        handsFreeJob = null
        ttsManager.stop()
        _uiState.update { it.copy(handsFreeState = null) }
    }

    // ==========================
    // EXPANDED VISUAL PART 1 (100+ SCENES) & MOCK MISTAKE REPLAY
    // ==========================
    fun startExpandedVisualListening(count: Int = 10) {
        val visualPool = _uiState.value.words.filter {
            it.imagePath.isNotBlank() && it.exampleEn.isNotBlank() && it.exampleEn.length in 18..110
        }.shuffled()
        if (visualPool.size < 4) {
            showToast("Chưa đủ dữ liệu hình ảnh ngữ cảnh.")
            return
        }
        val targets = visualPool.take(count)
        val questions = targets.mapIndexed { idx, w ->
            val distractors = visualPool.filter { it.id != w.id }.shuffled().take(3).map { it.exampleEn }
            val opts = (listOf(w.exampleEn) + distractors).shuffled()
            val correctIdx = opts.indexOf(w.exampleEn).coerceAtLeast(0)
            val audioLines = opts.mapIndexed { oIdx, text -> "${'A' + oIdx}. $text" }.joinToString("\n")
            ToeicQuestion(
                id = "vis_p1_${w.id}_$idx",
                part = ToeicPart.PART_1,
                difficulty = "400",
                groupId = "vis_${w.id}",
                skillTag = "Visual Scene · ${w.lemma}",
                literacySkill = "Nghe mô tả ngữ cảnh",
                prompt = "Nghe 4 câu mô tả và chọn câu khớp với bức ảnh minh họa từ '${w.lemma}':",
                passage = "",
                audioText = audioLines,
                imageAsset = w.imagePath,
                options = opts,
                correctIndex = correctIdx,
                evidence = w.exampleEn,
                evidenceLocation = "Visual Context",
                explanationVi = "${w.lemma} (${w.pos}): ${w.viMeaning}. Câu đúng: ${w.exampleVi.ifBlank { w.exampleEn }}",
                tacticHint = "Quan sát kỹ hành động/đối tượng chính trong ảnh và nghe động từ/danh từ khóa.",
                tags = listOf("visual_p1")
            )
        }
        ttsManager.stop()
        _uiState.update {
            it.copy(
                activePractice = PracticeSessionState(
                    sessionId = UUID.randomUUID().toString(),
                    title = "Part 1 Mở rộng · Tranh Ngữ cảnh (${questions.size} câu)",
                    sessionMode = "practice",
                    questions = questions
                )
            )
        }
    }

    fun startMockMistakeReplay() {
        val wrongIds = mistakes.value.filter { !it.resolved }.map { it.question.id }.toSet()
        val qs = _uiState.value.allQuestions.filter { it.id in wrongIds }.shuffled().take(25)
        if (qs.isEmpty()) {
            showToast("Tuyệt vời! Bạn chưa có câu sai tồn đọng nào để thi lại.")
            return
        }
        ttsManager.stop()
        _uiState.update {
            it.copy(
                activePractice = PracticeSessionState(
                    sessionId = UUID.randomUUID().toString(),
                    title = "Thi lại Toàn bộ Câu Sai (${qs.size} câu)",
                    sessionMode = "mistake_replay",
                    questions = qs,
                    isSpeedDrill = true
                )
            )
        }
    }

    // ==========================
    // HYBRID FREE AI TUTOR
    // ==========================
    fun openAiTutor() {
        val savedKey = repository.getGeminiApiKey()
        val savedProvider = AiProviderMode.fromId(repository.getAiProviderMode())
        val savedEndpoint = repository.getCustomAiEndpoint()
        val existing = _uiState.value.aiTutorState
        val initialMessages = existing?.messages?.ifEmpty { null } ?: listOf(
            TutorChatMessage(
                id = "welcome",
                isUser = false,
                text = "Xin chào! Tôi là Gia sư AI TOEIC 990 miễn phí (hỗ trợ Tiếng Anh thực chiến).\nHãy chọn chế độ phía trên: Gia sư, Sửa câu, Phân tích, Hội thoại, Tạo Quiz hoặc Lộ trình 7 ngày!",
                badge = savedProvider.labelVi
            )
        )
        _uiState.update {
            it.copy(
                aiTutorState = AiTutorState(
                    messages = initialMessages,
                    geminiApiKey = savedKey,
                    providerMode = savedProvider,
                    customEndpoint = savedEndpoint,
                    selectedMode = existing?.selectedMode ?: TutorMode.CHAT
                )
            )
        }
    }

    fun closeAiTutor() {
        _uiState.update { it.copy(aiTutorState = null) }
    }

    fun setTutorMode(mode: TutorMode) {
        _uiState.update { state ->
            state.copy(aiTutorState = state.aiTutorState?.copy(selectedMode = mode))
        }
    }

    fun saveGeminiApiKey(key: String) {
        repository.saveGeminiApiKey(key)
        _uiState.update { state ->
            state.copy(
                aiTutorState = state.aiTutorState?.copy(geminiApiKey = key.trim()),
                toastMessage = if (key.isBlank()) "Đã chuyển về chế độ Gia sư Offline 100%" else "Đã lưu Gemini Free Key!"
            )
        }
    }

    fun saveAiProviderConfig(providerMode: AiProviderMode, geminiKey: String, customEndpoint: String) {
        repository.saveAiProviderMode(providerMode.id)
        repository.saveGeminiApiKey(geminiKey)
        repository.saveCustomAiEndpoint(customEndpoint)
        _uiState.update { state ->
            state.copy(
                aiTutorState = state.aiTutorState?.copy(
                    providerMode = providerMode,
                    geminiApiKey = geminiKey.trim(),
                    customEndpoint = customEndpoint.trim()
                ),
                toastMessage = "Đã lưu cấu hình AI: ${providerMode.labelVi}"
            )
        }
    }

    fun answerTutorQuiz(messageId: String, optionIndex: Int) {
        val current = _uiState.value.aiTutorState ?: return
        var gainedXp = false
        val updatedMessages = current.messages.map { msg ->
            if (msg.id == messageId && msg.quiz != null && msg.quiz.selectedIndex == null) {
                if (optionIndex == msg.quiz.correctIndex) gainedXp = true
                msg.copy(quiz = msg.quiz.copy(selectedIndex = optionIndex))
            } else msg
        }
        _uiState.update { it.copy(aiTutorState = current.copy(messages = updatedMessages)) }
        if (gainedXp) {
            viewModelScope.launch {
                repository.awardBonusXp(10, "AI Tutor Quiz")
                _uiState.update { it.copy(toastMessage = "+10 XP từ Quiz Gia sư AI!") }
            }
        }
    }

    fun sendTutorMessage(text: String, forceCloudAi: Boolean = false) {
        val current = _uiState.value.aiTutorState ?: return
        val trimmed = text.trim()
        if (trimmed.isEmpty() || current.isThinking) return
        val userMsg = TutorChatMessage(id = UUID.randomUUID().toString(), isUser = true, text = trimmed)
        _uiState.update {
            it.copy(
                aiTutorState = current.copy(
                    messages = current.messages + userMsg,
                    isThinking = true
                )
            )
        }
        viewModelScope.launch {
            val reply = aiTutorEngine.reply(
                userQuery = trimmed,
                mode = current.selectedMode,
                providerMode = current.providerMode,
                geminiApiKey = current.geminiApiKey,
                customEndpoint = current.customEndpoint,
                history = current.messages,
                dashboard = adaptiveDashboard.value,
                words = _uiState.value.words,
                grammarGuides = _uiState.value.grammarGuides,
                collocations = _uiState.value.collocations,
                paraphrases = _uiState.value.paraphrases,
                tacticalCards = _uiState.value.tacticalCards,
                forceCloudAi = forceCloudAi
            )
            val botMsg = TutorChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                text = reply.text,
                badge = reply.badge,
                englishAudioText = reply.englishAudioText,
                quiz = reply.quiz
            )
            _uiState.update { state ->
                val latest = state.aiTutorState ?: return@update state
                state.copy(
                    aiTutorState = latest.copy(
                        messages = latest.messages + botMsg,
                        isThinking = false
                    )
                )
            }
        }
    }

    // ==========================
    // RPG TOKEN ECONOMY & 3D SHOP
    // ==========================
    fun openShopDialog(subTab: Int = 0) {
        _uiState.update {
            it.copy(
                showShopDialog = true,
                shopSubTab = subTab,
                wallet = tokenEconomyManager.loadWallet()
            )
        }
    }

    fun closeShopDialog() {
        _uiState.update { it.copy(showShopDialog = false) }
    }

    fun selectShopSubTab(idx: Int) {
        _uiState.update { it.copy(shopSubTab = idx) }
    }

    fun buyOrEquipShopItem(itemId: String) {
        val (ok, msg) = tokenEconomyManager.buyShopItem(itemId)
        if (ok) gameSoundManager.play(GameSfx.COIN) else gameSoundManager.play(GameSfx.ERROR)
        _uiState.update {
            it.copy(
                wallet = tokenEconomyManager.loadWallet(),
                toastMessage = msg
            )
        }
    }

    fun equipDefaultCosmetic() {
        tokenEconomyManager.equipCosmetic("default")
        _uiState.update {
            it.copy(
                wallet = tokenEconomyManager.loadWallet(),
                toastMessage = "Đã khôi phục giao diện Trắng sứ mặc định"
            )
        }
    }

    private fun grammarStageItems(guides: List<GrammarGuide>, stageIndex: Int): List<GrammarGuide> {
        val s1 = guides.filter { it.level.contains("400") || it.level.contains("Cơ bản", true) }
        val s2 = guides.filter { g -> g !in s1 && (g.level.contains("550") || g.level.contains("600")) }
        val s3 = guides.filter { g -> g !in s1 && g !in s2 && (g.level.contains("650") || g.level.contains("700")) }
        val s4 = guides.filter { g -> g !in s1 && g !in s2 && g !in s3 }
        val stages = listOf(s1, s2, s3, s4).filter { it.isNotEmpty() }
        return stages.getOrElse(stageIndex) { emptyList() }
    }

    fun unlockVocabUnitWithTokens(unitIndex: Int) {
        val state = _uiState.value
        val filtered = filterWords(state.words, state.selectedTopic, state.selectedCefrFilter, state.selectedPosFilter, "")
        val fromIdx = unitIndex * VOCAB_UNIT_SIZE
        val toIdx = minOf(filtered.size, fromIdx + VOCAB_UNIT_SIZE)
        val covRatio = if (fromIdx < toIdx) {
            val unitSlice = filtered.subList(fromIdx, toIdx)
            val learned = learnedWordIds.value
            unitSlice.count { it.id in learned }.toDouble() / unitSlice.size.coerceAtLeast(1)
        } else 0.0
        val dynamicCost = tokenEconomyManager.getDynamicUnlockPrice(60, unitIndex, covRatio)

        val (ok, msg) = tokenEconomyManager.tryUnlockWithTokens(
            tokenCost = dynamicCost,
            reasonVi = "Mở nhanh Phần ${unitIndex + 2} Từ vựng"
        )
        if (ok) {
            val newMax = repository.unlockVocabUnitUpTo(unitIndex + 1)
            gameSoundManager.play(GameSfx.UNLOCK)
            _uiState.update {
                it.copy(
                    unlockedVocabUnitMax = newMax,
                    vocabUnitUnlockPromptIndex = null,
                    wallet = tokenEconomyManager.loadWallet(),
                    rewardCelebration = RewardCelebrationState(
                        title = "Mở khóa bằng Xu Bitcoin!",
                        subtitle = "Đã dùng $dynamicCost Xu mở cổng sang Phần ${unitIndex + 2}.",
                        xpBonus = 0,
                        unlockedBadge = null,
                        unlockedNextLabel = "Đã mở khóa Phần ${unitIndex + 2} Từ vựng!",
                        glbModelName = "bitcoin"
                    )
                )
            }
        } else {
            gameSoundManager.play(GameSfx.ERROR)
            _uiState.update { it.copy(toastMessage = msg) }
        }
    }

    fun unlockGrammarStageWithTokens(stageIndex: Int) {
        val state = _uiState.value
        val sItems = grammarStageItems(state.grammarGuides, stageIndex)
        val covRatio = if (sItems.isNotEmpty()) {
            sItems.count { it.id in state.completedGrammarIds }.toDouble() / sItems.size
        } else 0.0
        val dynamicCost = tokenEconomyManager.getDynamicUnlockPrice(120, stageIndex, covRatio)

        val (ok, msg) = tokenEconomyManager.tryUnlockWithTokens(
            tokenCost = dynamicCost,
            reasonVi = "Mở nhanh Giai đoạn ${stageIndex + 2} Ngữ pháp"
        )
        if (ok) {
            val newMax = repository.unlockGrammarStageUpTo(stageIndex + 1)
            gameSoundManager.play(GameSfx.CHEST)
            _uiState.update {
                it.copy(
                    unlockedGrammarStageMax = newMax,
                    wallet = tokenEconomyManager.loadWallet(),
                    rewardCelebration = RewardCelebrationState(
                        title = "Mở khóa Giai đoạn Ngữ pháp!",
                        subtitle = "Đã dùng $dynamicCost Xu mở cổng sang Giai đoạn ${stageIndex + 2}.",
                        xpBonus = 0,
                        unlockedBadge = null,
                        unlockedNextLabel = "Đã mở khóa Giai đoạn ${stageIndex + 2} Ngữ pháp!",
                        glbModelName = "bitcoin"
                    )
                )
            }
        } else {
            gameSoundManager.play(GameSfx.ERROR)
            _uiState.update { it.copy(toastMessage = msg) }
        }
    }

    fun claimDailyBountyChest() {
        val earned = tokenEconomyManager.claimDailyBountyChest(dailySummary.value.streakDays)
        if (earned == null) {
            _uiState.update { it.copy(toastMessage = "Bạn đã nhận thưởng Mục tiêu Ngày hôm nay rồi!") }
            return
        }
        gameSoundManager.play(GameSfx.CHEST)
        syncWalletAndHandleRankUps(
            xpDelta = 30,
            extraCelebration = RewardCelebrationState(
                title = "Hoàn thành Mục tiêu Ngày!",
                subtitle = "Chúc mừng bạn đã hoàn thành mục tiêu học hôm nay!",
                xpBonus = 30,
                unlockedBadge = null,
                unlockedNextLabel = "Thưởng Xu Mục tiêu hàng ngày",
                tokenBonus = earned,
                glbModelName = "bitcoin"
            )
        )
    }

    fun startFocusContract(stakeAmount: Int = 50) {
        val (ok, msg) = tokenEconomyManager.startFocusContract(stakeAmount)
        if (ok) gameSoundManager.play(GameSfx.COIN) else gameSoundManager.play(GameSfx.ERROR)
        _uiState.update { it.copy(wallet = tokenEconomyManager.loadWallet(), toastMessage = msg) }
    }

    fun usePracticeLifeline5050() {
        val active = _uiState.value.activePractice ?: return
        if (active.selectedOption != null || active.eliminatedIndices.isNotEmpty()) return
        val q = active.questions.getOrNull(active.currentIndex) ?: return
        val wrongIndices = q.options.indices.filter { it != q.correctIndex }.shuffled().take(2).toSet()
        if (wrongIndices.isEmpty()) return
        if (!tokenEconomyManager.consumeLifeline5050()) {
            gameSoundManager.play(GameSfx.ERROR)
            _uiState.update { it.copy(toastMessage = "Hết lượt 50/50! Hãy mua thêm trong Cửa hàng.") }
            return
        }
        gameSoundManager.play(GameSfx.COIN, 0.5f)
        _uiState.update {
            it.copy(
                wallet = tokenEconomyManager.loadWallet(),
                activePractice = active.copy(eliminatedIndices = wrongIndices)
            )
        }
    }

    fun usePracticeHint() {
        markUserActivity()
        val active = _uiState.value.activePractice ?: return
        if (active.selectedOption != null || active.revealedHint) return
        if (!tokenEconomyManager.consumeHintCharge()) {
            gameSoundManager.play(GameSfx.ERROR)
            _uiState.update { it.copy(toastMessage = "Hết lượt Gợi ý! Hãy mua thêm trong Sàn Công cụ.") }
            return
        }
        gameSoundManager.play(GameSfx.COIN, 0.5f)
        _uiState.update {
            it.copy(
                wallet = tokenEconomyManager.loadWallet(),
                activePractice = active.copy(revealedHint = true)
            )
        }
    }

    fun dismissCooldownDialog() {
        _uiState.update { it.copy(pendingCooldownGateId = null, pendingCooldownSec = 0) }
    }

    fun bypassCooldownWithTokensAndStart(gateId: String) {
        val remSec = tokenEconomyManager.getGateCooldownRemainingSec(gateId)
            .takeIf { it > 0 } ?: _uiState.value.pendingCooldownSec
        val fee = EconomyMath.computeCooldownBypassFee(remSec)
        if (!tokenEconomyManager.bypassGateCooldownWithTokens(gateId, fee)) {
            gameSoundManager.play(GameSfx.ERROR)
            _uiState.update { it.copy(toastMessage = "Không đủ $fee Xu để bỏ qua thời gian hồi.") }
            return
        }
        gameSoundManager.play(GameSfx.COIN)
        _uiState.update {
            it.copy(
                pendingCooldownGateId = null,
                pendingCooldownSec = 0,
                wallet = tokenEconomyManager.loadWallet()
            )
        }
        if (gateId.startsWith("vocab_unit_")) {
            val uIdx = gateId.removePrefix("vocab_unit_").toIntOrNull() ?: 0
            startVocabUnitGateExam(uIdx)
        } else {
            _uiState.update { it.copy(toastMessage = "Đã bỏ qua thời gian hồi! Chạm Thi 4 Kỹ năng để bắt đầu.") }
        }
    }

    fun toggleGameSfx() {
        val next = !gameSoundManager.soundEnabled
        gameSoundManager.soundEnabled = next
        _uiState.update { it.copy(gameSfxEnabled = next) }
    }
}
