package com.englishlearning.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.englishlearning.app.audio.TtsManager
import com.englishlearning.app.audio.TtsPlaybackState
import com.englishlearning.app.update.AppUpdateInfo
import com.englishlearning.app.update.AppUpdateManager
import com.englishlearning.app.update.UpdateCheckResult
import com.englishlearning.core.adaptive.MockExamBuilder
import com.englishlearning.core.adaptive.ToeicScoreEstimator
import com.englishlearning.core.adaptive.WordMatcher
import com.englishlearning.core.database.DailyActivityEntity
import com.englishlearning.core.database.LearningRepository
import com.englishlearning.core.database.LicenseAttribution
import com.englishlearning.core.database.SkillWeakness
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
    val finished: Boolean = false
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
    val savedToFsrs: Boolean = false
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
    val activePractice: PracticeSessionState? = null,
    val activeSectionCheck: SectionCheckState? = null,
    val activeMicroLesson: ActiveMicroLessonState? = null,
    val activeGrammarLesson: GrammarGuide? = null,
    val activeTacticalCategory: String? = null,
    val activeMock: ActiveMockState? = null,
    val mockResult: MockResultSummary? = null,
    val tappedWordLookup: TappedWordLookupState? = null,
    val showRoadmapDialog: Boolean = false,
    val showLicensesDialog: Boolean = false,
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
    private val repository: LearningRepository,
    private val ttsManager: TtsManager,
    private val appUpdateManager: AppUpdateManager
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

    init {
        loadSeedContent()
        checkForAppUpdate(silent = true)
    }

    val currentAppVersionLabel: String
        get() = "v${appUpdateManager.currentVersionName} (${appUpdateManager.currentVersionCode})"

    fun checkForAppUpdate(silent: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingUpdate = true, updateErrorMessage = null) }
            when (val res = appUpdateManager.checkForUpdate()) {
                is UpdateCheckResult.Available -> {
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            availableUpdate = res.info,
                            showUpdateDialog = true
                        )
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
            val firstId = words.firstOrNull()?.id
            val previews = if (firstId != null) repository.getFsrsIntervalPreviews(firstId) else emptyMap()
            _uiState.update {
                it.copy(
                    words = words,
                    selectedWordId = firstId,
                    fsrsPreviews = previews,
                    allQuestions = questions,
                    paraphrases = paraphrases,
                    grammarGuides = grammar,
                    collocations = collocations,
                    tacticalCards = tacticalCards,
                    attributions = attributions
                )
            }
        }
    }

    fun selectTab(index: Int) {
        ttsManager.stop()
        _uiState.update { it.copy(selectedTab = index) }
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

    fun speak(text: String) {
        ttsManager.speak(text, speed = _uiState.value.ttsSpeed)
    }

    fun speakDialogue(audioText: String) {
        ttsManager.speakDialogue(audioText, speed = _uiState.value.ttsSpeed)
    }

    fun speakQuestionAudio(q: ToeicQuestion) {
        val speed = _uiState.value.ttsSpeed
        when (q.part) {
            ToeicPart.PART_3, ToeicPart.PART_4 -> ttsManager.speakDialogue(q.audioText, speed = speed)
            ToeicPart.PART_1 -> {
                val segments = ttsManager.parseDialogueLines(q.audioText)
                if (segments.size > 1) ttsManager.speakWithPauses(segments, speed = speed, pauseMs = 380L)
                else ttsManager.speak(q.audioText, speed = speed)
            }
            ToeicPart.PART_2 -> {
                val cleanPrompt = q.audioText.ifBlank { q.prompt }
                val optSegments = q.options.mapIndexed { idx, opt -> "${'A' + idx}. $opt" }
                ttsManager.speakWithPauses(listOf(cleanPrompt) + optSegments, speed = speed, pauseMs = 420L)
            }
            else -> ttsManager.speak(q.audioText.ifBlank { q.prompt }, speed = speed)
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
                selectedTab = 2,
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

    fun openVocabBranch(
        topic: ToeicTopic = ToeicTopic.ALL,
        cefr: String? = null,
        pos: String? = null
    ) {
        _uiState.update { state ->
            val filtered = filterWords(state.words, topic, cefr, pos, "")
            state.copy(
                selectedTab = 2,
                vocabSubTab = 1,
                onlyDueWordsFilter = false,
                selectedTopic = topic,
                selectedCefrFilter = cefr,
                selectedPosFilter = pos,
                vocabSearchQuery = "",
                selectedWordId = filtered.firstOrNull()?.id ?: state.selectedWordId,
                isCardFlipped = false
            )
        }
        refreshSelectedWordPreviews()
    }

    fun updateVocabSearch(query: String) {
        val dueIds = dueWordIds.value
        _uiState.update { state ->
            val filtered = filterWords(
                words = state.words,
                topic = state.selectedTopic,
                cefr = state.selectedCefrFilter,
                pos = state.selectedPosFilter,
                query = query,
                onlyDue = state.onlyDueWordsFilter,
                dueWordIds = dueIds
            )
            state.copy(
                vocabSearchQuery = query,
                selectedWordId = filtered.firstOrNull()?.id ?: state.selectedWordId,
                isCardFlipped = false
            )
        }
        refreshSelectedWordPreviews()
    }

    fun selectWord(wordId: String) {
        _uiState.update { it.copy(selectedWordId = wordId, isCardFlipped = false) }
        refreshSelectedWordPreviews()
    }

    fun previousWord() {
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
        if (filtered.isEmpty()) return
        val idx = filtered.indexOfFirst { it.id == state.selectedWordId }.coerceAtLeast(0)
        val prevIdx = if (idx - 1 < 0) filtered.lastIndex else idx - 1
        selectWord(filtered[prevIdx].id)
    }

    fun nextWord() {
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
        if (filtered.isEmpty()) return
        val idx = filtered.indexOfFirst { it.id == state.selectedWordId }.coerceAtLeast(0)
        val nextIdx = (idx + 1) % filtered.size
        selectWord(filtered[nextIdx].id)
    }

    fun flipCard() {
        _uiState.update { it.copy(isCardFlipped = !it.isCardFlipped) }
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
            val nextPreviews = if (nextWord != null) repository.getFsrsIntervalPreviews(nextWord.id) else emptyMap()
            val nextFamily = if (nextWord != null) repository.getWordFamily(nextWord.lemma) else emptyList()
            _uiState.update {
                it.copy(
                    selectedWordId = nextWord?.id,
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
        return words.filter { w ->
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
    }

    // ==========================
    // TAP-TO-LOOKUP IN PASSAGES
    // ==========================
    fun lookupTappedWord(surface: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val word = repository.lookupWordBySurface(surface)
            _uiState.update {
                it.copy(tappedWordLookup = TappedWordLookupState(query = surface, word = word))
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
        val active = _uiState.value.activePractice ?: return
        if (active.selectedOption != null) return
        val q = active.questions.getOrNull(active.currentIndex) ?: return
        val now = System.currentTimeMillis()
        val elapsedMs = (now - active.questionStartedAtMs).coerceAtLeast(500L)
        val isCorrect = optionIndex == q.correctIndex

        viewModelScope.launch(Dispatchers.IO) {
            repository.recordToeicAttempt(
                question = q,
                selectedAnswer = optionIndex,
                timeSpentMs = elapsedMs,
                sessionId = active.sessionId,
                sessionMode = active.sessionMode
            )
        }

        _uiState.update {
            it.copy(
                activePractice = active.copy(
                    selectedOption = optionIndex,
                    correctCount = active.correctCount + if (isCorrect) 1 else 0,
                    wrongQuestionIds = if (isCorrect) active.wrongQuestionIds else active.wrongQuestionIds + q.id,
                    lastElapsedSec = (elapsedMs / 1000L).toInt()
                )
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
        val active = _uiState.value.activePractice ?: return
        ttsManager.stop()
        val nextIdx = active.currentIndex + 1
        if (nextIdx >= active.questions.size) {
            _uiState.update { it.copy(activePractice = active.copy(finished = true)) }
        } else {
            _uiState.update {
                it.copy(
                    activePractice = active.copy(
                        currentIndex = nextIdx,
                        selectedOption = null,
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
            _uiState.update {
                it.copy(
                    activeMock = null,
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
            MissionAction.MOCK_TEST -> selectTab(4)
        }
    }

    // ==========================
    // LEARNING TREE DEEP-LINKS
    // ==========================
    fun selectVocabSubTab(subTab: Int) {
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
        _uiState.update { it.copy(selectedTab = 2, vocabSubTab = 2) }
    }

    fun openCollocationsStudio() {
        _uiState.update { it.copy(selectedTab = 2, vocabSubTab = 3) }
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
        val window = filtered.subList(windowStart, minOf(filtered.size, windowStart + 6)).ifEmpty { filtered.take(6) }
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
        val check = _uiState.value.activeSectionCheck ?: return
        if (check.selectedOption != null) return
        val item = check.items.getOrNull(check.currentIndex) ?: return
        val ok = optionIndex == item.correctOptionIndex
        _uiState.update {
            it.copy(
                activeSectionCheck = check.copy(
                    selectedOption = optionIndex,
                    passedCount = check.passedCount + if (ok) 1 else 0
                )
            )
        }
    }

    fun updateSectionCheckWriting(text: String) {
        val check = _uiState.value.activeSectionCheck ?: return
        _uiState.update { it.copy(activeSectionCheck = check.copy(writingInput = text)) }
    }

    fun submitSectionCheckWriting() {
        val check = _uiState.value.activeSectionCheck ?: return
        if (check.writingPassed != null) return
        val item = check.items.getOrNull(check.currentIndex) ?: return
        val trimmed = check.writingInput.trim()
        if (trimmed.isEmpty()) return
        val ok = item.acceptedAnswers.any { it.equals(trimmed, ignoreCase = true) } ||
            item.expectedText.equals(trimmed, ignoreCase = true)
        _uiState.update {
            it.copy(
                activeSectionCheck = check.copy(
                    writingPassed = ok,
                    passedCount = check.passedCount + if (ok) 1 else 0
                )
            )
        }
    }

    fun evaluateSectionCheckPronunciation(spoken: String) {
        val check = _uiState.value.activeSectionCheck ?: return
        val item = check.items.getOrNull(check.currentIndex) ?: return
        val result = WordMatcher.match(item.expectedText, spoken)
        val alreadyPassed = check.pronunciationResult?.passed == true
        _uiState.update {
            it.copy(
                activeSectionCheck = check.copy(
                    spokenInput = spoken,
                    pronunciationResult = result,
                    passedCount = check.passedCount + if (!alreadyPassed && result.passed) 1 else 0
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
            if (check.passedCount > 0) {
                viewModelScope.launch(Dispatchers.IO) {
                    repository.recordListeningPractice("section-check-${System.currentTimeMillis()}")
                }
            }
            _uiState.update { it.copy(activeSectionCheck = check.copy(finished = true)) }
        } else {
            _uiState.update {
                it.copy(
                    activeSectionCheck = check.copy(
                        currentIndex = nextIdx,
                        selectedOption = null,
                        writingInput = "",
                        writingPassed = null,
                        pronunciationResult = null,
                        spokenInput = ""
                    )
                )
            }
        }
    }

    fun closeSectionCheck() {
        ttsManager.stop()
        _uiState.update { it.copy(activeSectionCheck = null) }
    }
}
