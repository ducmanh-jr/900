package com.englishlearning.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.englishlearning.app.audio.TtsManager
import com.englishlearning.app.update.AppUpdateInfo
import com.englishlearning.app.update.AppUpdateManager
import com.englishlearning.app.update.UpdateCheckResult
import com.englishlearning.core.adaptive.MockExamBuilder
import com.englishlearning.core.adaptive.ToeicScoreEstimator
import com.englishlearning.core.adaptive.WordMatcher
import com.englishlearning.core.database.LearningRepository
import com.englishlearning.core.database.LicenseAttribution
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
    val questionStartedAtMs: Long = System.currentTimeMillis(),
    val lastElapsedSec: Int = 0,
    val isSpeedDrill: Boolean = false,
    val shadowingResult: WordMatcher.MatchResult? = null,
    val shadowingSpokenText: String = "",
    val finished: Boolean = false
)

data class ActiveMockState(
    val sessionId: String,
    val mode: MockTestMode,
    val questions: List<ToeicQuestion>,
    val answers: Map<String, Int>,
    val currentIndex: Int,
    val timeRemainingSec: Int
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
    val correctCount: Int = 0,
    val lastAnswerCorrect: Boolean? = null,
    val finished: Boolean = false
)

data class ToeicUiState(
    val selectedTab: Int = 0,
    val vocabSubTab: Int = 0,
    val practiceHubTab: Int = 0,
    val words: List<WordItem> = emptyList(),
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
                    listeningScore = 200,
                    readingScore = 200,
                    totalScore = 400,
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
            val result = appUpdateManager.downloadApk(info.apkUrl) { pct ->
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

    fun stopAudio() {
        ttsManager.stop()
    }

    fun parseDialogueLines(audioText: String): List<String> = ttsManager.parseDialogueLines(audioText)

    // ==========================
    // VOCABULARY & FSRS
    // ==========================
    fun selectTopic(topic: ToeicTopic) {
        _uiState.update { state ->
            val filtered = filterWords(state.words, topic, state.selectedCefrFilter, state.selectedPosFilter, state.vocabSearchQuery)
            state.copy(
                selectedTopic = topic,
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
        _uiState.update { state ->
            val filtered = filterWords(state.words, state.selectedTopic, state.selectedCefrFilter, state.selectedPosFilter, query)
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
        val filtered = filterWords(state.words, state.selectedTopic, state.selectedCefrFilter, state.selectedPosFilter, state.vocabSearchQuery)
        if (filtered.isEmpty()) return
        val idx = filtered.indexOfFirst { it.id == state.selectedWordId }.coerceAtLeast(0)
        val prevIdx = if (idx - 1 < 0) filtered.lastIndex else idx - 1
        selectWord(filtered[prevIdx].id)
    }

    fun nextWord() {
        val state = _uiState.value
        val filtered = filterWords(state.words, state.selectedTopic, state.selectedCefrFilter, state.selectedPosFilter, state.vocabSearchQuery)
        if (filtered.isEmpty()) return
        val idx = filtered.indexOfFirst { it.id == state.selectedWordId }.coerceAtLeast(0)
        val nextIdx = (idx + 1) % filtered.size
        selectWord(filtered[nextIdx].id)
    }

    fun flipCard() {
        _uiState.update { it.copy(isCardFlipped = !it.isCardFlipped) }
    }

    private fun refreshSelectedWordPreviews() {
        val wordId = _uiState.value.selectedWordId ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val previews = repository.getFsrsIntervalPreviews(wordId)
            _uiState.update { it.copy(fsrsPreviews = previews) }
        }
    }

    fun submitFsrsReview(rating: FsrsRating) {
        val state = _uiState.value
        val filtered = filterWords(state.words, state.selectedTopic, state.selectedCefrFilter, state.selectedPosFilter, state.vocabSearchQuery)
        val idx = filtered.indexOfFirst { it.id == state.selectedWordId }.coerceAtLeast(0)
        val word = filtered.getOrNull(idx) ?: return

        viewModelScope.launch(Dispatchers.IO) {
            repository.recordWordReview(word.id, rating)
            val nextWord = filtered.getOrNull((idx + 1) % filtered.size.coerceAtLeast(1))
            val nextPreviews = if (nextWord != null) repository.getFsrsIntervalPreviews(nextWord.id) else emptyMap()
            _uiState.update {
                it.copy(
                    selectedWordId = nextWord?.id,
                    isCardFlipped = false,
                    fsrsPreviews = nextPreviews
                )
            }
        }
    }

    fun filterWords(
        words: List<WordItem>,
        topic: ToeicTopic,
        cefr: String? = null,
        pos: String? = null,
        query: String = ""
    ): List<WordItem> {
        return words.filter { w ->
            val matchesTopic = topic == ToeicTopic.ALL || topic.tag in w.topicTags
            val matchesCefr = cefr == null || when (cefr) {
                "A1-A2" -> w.cefrLevel in setOf("A1", "A2")
                "B1-B2" -> w.cefrLevel in setOf("B1", "B2")
                "C1-C2" -> w.cefrLevel in setOf("C1", "C2")
                else -> w.cefrLevel.equals(cefr, ignoreCase = true)
            }
            val matchesPos = pos == null || w.pos.contains(pos, ignoreCase = true)
            val matchesQuery = query.isBlank() ||
                w.lemma.contains(query, ignoreCase = true) ||
                w.viMeaning.contains(query, ignoreCase = true)
            matchesTopic && matchesCefr && matchesPos && matchesQuery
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
            // Keep grouped items together
            val groups = pool.groupBy { it.groupId }.values.shuffled()
            val acc = mutableListOf<ToeicQuestion>()
            for (g in groups) {
                if (acc.size >= count) break
                acc += g
            }
            acc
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
            _uiState.value.allQuestions.filter { it.groupId == question.groupId }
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
                    lastElapsedSec = (elapsedMs / 1000L).toInt()
                )
            )
        }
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
        ttsManager.stop()
        _uiState.update { it.copy(activeMock = mock.copy(currentIndex = safeIdx)) }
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
        viewModelScope.launch(Dispatchers.IO) {
            repository.completeMockSession(
                sessionId = mock.sessionId,
                questions = mock.questions,
                answers = mock.answers,
                timeRemainingSec = mock.timeRemainingSec
            )
            val correctCount = mock.questions.count { q -> mock.answers[q.id] == q.correctIndex }
            val sessionAttempts = mock.questions.mapNotNull { q ->
                val sel = mock.answers[q.id] ?: return@mapNotNull null
                com.englishlearning.core.model.ToeicAttemptRecord(
                    questionId = q.id,
                    part = q.part,
                    difficulty = q.difficulty,
                    skillTag = q.skillTag,
                    selectedAnswer = sel,
                    isCorrect = sel == q.correctIndex,
                    timeSpentMs = q.part.targetSecondsPerQuestion * 1000L,
                    errorCategory = null,
                    attemptedAtMs = System.currentTimeMillis()
                )
            }
            val score = ToeicScoreEstimator.estimate(sessionAttempts)
            _uiState.update {
                it.copy(
                    activeMock = null,
                    mockResult = MockResultSummary(
                        mode = mock.mode,
                        questions = mock.questions,
                        answers = mock.answers,
                        estimatedScore = score,
                        correctCount = correctCount
                    )
                )
            }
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
            MissionAction.VOCAB_FSRS_REVIEW -> openTopicVocabulary(ToeicTopic.ALL)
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

    fun openReadingPart(part: ToeicPart, title: String? = null, tagFilter: String? = null, difficulty: String? = null) {
        startFilteredPartPractice(
            part = part,
            title = title ?: part.titleVi,
            difficulty = difficulty,
            tagFilter = tagFilter,
            count = 10
        )
    }

    fun openMistakeNotebook() {
        _uiState.update { it.copy(selectedTab = 3, practiceHubTab = 2) }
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
        count: Int = 10
    ) {
        val partPool = _uiState.value.allQuestions.filter { it.part == part }
        val filtered = partPool.filter { q ->
            (difficulty == null || q.difficulty == difficulty) &&
                (tagFilter == null || q.tags.any { it.contains(tagFilter, ignoreCase = true) } || q.skillTag.contains(tagFilter, ignoreCase = true))
        }.ifEmpty { partPool }

        val selected = if (part in setOf(ToeicPart.PART_3, ToeicPart.PART_4, ToeicPart.PART_6, ToeicPart.PART_7)) {
            val groups = filtered.groupBy { it.groupId }.values.shuffled()
            val acc = mutableListOf<ToeicQuestion>()
            for (g in groups) {
                if (acc.size >= count) break
                acc += g
            }
            acc
        } else {
            filtered.shuffled().take(count)
        }
        launchPractice(title = title, questions = selected, sessionMode = "practice", isSpeedDrill = false)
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
            repository.syncPendingEvents()
            _uiState.update { it.copy(toastMessage = "Đã đồng bộ hàng đợi Outbox!") }
        }
    }
}
