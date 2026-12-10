package com.englishlearning.core.database

import androidx.room.withTransaction
import com.englishlearning.core.adaptive.AdaptiveStudyPlanner
import com.englishlearning.core.adaptive.MockExamBuilder
import com.englishlearning.core.adaptive.ToeicScoreEstimator
import com.englishlearning.core.model.AdaptiveDashboard
import com.englishlearning.core.model.CardState
import com.englishlearning.core.model.DailySummary
import com.englishlearning.core.model.ErrorCategory
import com.englishlearning.core.model.FsrsCard
import com.englishlearning.core.model.FsrsRating
import com.englishlearning.core.model.GrammarGuide
import com.englishlearning.core.model.LessonSummary
import com.englishlearning.core.model.MistakeRecord
import com.englishlearning.core.model.MockTestMode
import com.englishlearning.core.model.MockTestSessionRecord
import com.englishlearning.core.model.ParaphrasePair
import com.englishlearning.core.model.TacticalCard
import com.englishlearning.core.model.ToeicAttemptRecord
import com.englishlearning.core.model.ToeicCollocation
import com.englishlearning.core.model.ToeicPart
import com.englishlearning.core.model.ToeicQuestion
import com.englishlearning.core.model.WeaknessItem
import com.englishlearning.core.model.WordItem
import com.englishlearning.core.srs.FsrsScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LearningRepository @Inject constructor(
    private val userDb: UserDatabase,
    private val seedReader: SeedContentReader
) {
    private val dao = userDb.learningDao()
    private val scheduler = FsrsScheduler()
    private val localUserId = "local-toeic-user"
    private val deviceId = "android-device-01"

    private val cachedQuestions: List<ToeicQuestion> by lazy { seedReader.getAllToeicQuestions() }
    private val questionById: Map<String, ToeicQuestion> by lazy { cachedQuestions.associateBy { it.id } }

    fun getSeedWords(): List<WordItem> = seedReader.getAllWords()

    fun lookupWordBySurface(surface: String): WordItem? = seedReader.lookupWordBySurface(surface)

    fun getAllToeicQuestions(): List<ToeicQuestion> = cachedQuestions

    fun getParaphrases(): List<ParaphrasePair> = seedReader.getParaphrases()

    fun getGrammarGuides(): List<GrammarGuide> = seedReader.getGrammarGuides()

    fun getCollocations(): List<ToeicCollocation> = seedReader.getCollocations()

    fun getTacticalCards(): List<TacticalCard> = seedReader.getTacticalCards()

    fun getExercisesForLesson(lessonId: String) = seedReader.getExercisesForLesson(lessonId)

    fun getAttributions(): List<LicenseAttribution> = seedReader.getOpenDataAttributions()

    suspend fun syncPendingEvents() {
        dao.clearSyncQueue()
    }

    suspend fun getFsrsIntervalPreviews(wordId: String): Map<FsrsRating, String> {
        val existing = dao.getVocabulary(localUserId, wordId)
        val card = if (existing == null) FsrsCard(wordId = wordId) else entityToCard(existing)
        return scheduler.previewIntervals(card, System.currentTimeMillis())
    }

    suspend fun saveWordToFsrsQueue(wordId: String) {
        val now = System.currentTimeMillis()
        val existing = dao.getVocabulary(localUserId, wordId)
        if (existing == null) {
            dao.upsertVocabulary(
                UserVocabularyEntity(
                    id = UUID.randomUUID().toString(),
                    userId = localUserId,
                    contentWordId = wordId,
                    stability = 0.4,
                    difficulty = 5.0,
                    elapsedDays = 0,
                    scheduledDays = 0,
                    reps = 0,
                    lapses = 0,
                    state = CardState.NEW.value,
                    lastReviewAt = null,
                    dueAt = now,
                    schedulerVersion = FsrsScheduler.SCHEDULER_VERSION,
                    updatedAt = now
                )
            )
        }
    }

    suspend fun recordToeicAttempt(
        question: ToeicQuestion,
        selectedAnswer: Int,
        timeSpentMs: Long,
        sessionId: String,
        sessionMode: String,
        explicitErrorCategory: ErrorCategory? = null
    ) {
        val now = System.currentTimeMillis()
        val today = LocalDate.now().toString()
        val isCorrect = selectedAnswer == question.correctIndex
        val errorCategory = if (isCorrect) {
            null
        } else {
            explicitErrorCategory ?: AdaptiveStudyPlanner.inferErrorCategory(
                part = question.part,
                timeSpentMs = timeSpentMs,
                tags = question.tags
            )
        }

        userDb.withTransaction {
            dao.insertToeicAttempt(
                ToeicAttemptEntity(
                    id = UUID.randomUUID().toString(),
                    userId = localUserId,
                    questionId = question.id,
                    part = question.part.code,
                    difficulty = question.difficulty,
                    skillTag = question.skillTag,
                    selectedAnswer = selectedAnswer,
                    isCorrect = isCorrect,
                    timeSpentMs = timeSpentMs,
                    errorCategory = errorCategory?.code,
                    sessionId = sessionId,
                    sessionMode = sessionMode,
                    attemptedAt = now
                )
            )

            val existingMistake = dao.getMistake(localUserId, question.id)
            if (!isCorrect && errorCategory != null) {
                dao.upsertMistake(
                    MistakeEntryEntity(
                        id = existingMistake?.id ?: "$localUserId-${question.id}",
                        userId = localUserId,
                        questionId = question.id,
                        part = question.part.code,
                        skillTag = question.skillTag,
                        lastSelectedAnswer = selectedAnswer,
                        errorCategory = errorCategory.code,
                        wrongCount = (existingMistake?.wrongCount ?: 0) + 1,
                        resolved = false,
                        updatedAt = now
                    )
                )
            } else if (isCorrect && existingMistake != null && !existingMistake.resolved) {
                dao.upsertMistake(existingMistake.copy(resolved = true, updatedAt = now))
            }

            val xpDelta = if (isCorrect) 5 else 2
            dao.insertXpTransaction(
                XpTransactionEntity(
                    id = UUID.randomUUID().toString(),
                    userId = localUserId,
                    amount = xpDelta,
                    reason = "toeic_p${question.part.code}_attempt",
                    idempotencyKey = "xp-q-${question.id}-$now",
                    createdAt = now
                )
            )
            val recent = dao.getRecentActivity(localUserId).firstOrNull { it.activityDate == today }
            val newXp = (recent?.xpEarned ?: 0) + xpDelta
            dao.upsertDailyActivity(
                DailyActivityEntity(
                    userId = localUserId,
                    activityDate = today,
                    minutesLearned = (recent?.minutesLearned ?: 0) + 1,
                    wordsReviewed = recent?.wordsReviewed ?: 0,
                    wordsLearned = recent?.wordsLearned ?: 0,
                    xpEarned = newXp,
                    goalCompleted = newXp >= 50
                )
            )
            dao.enqueueSync(
                SyncQueueEntity(
                    eventType = "TOEIC_ATTEMPT",
                    payloadJson = """{"question_id":"${question.id}","part":"${question.part.code}","is_correct":$isCorrect,"time_ms":$timeSpentMs}""",
                    idempotencyKey = "sync-att-${question.id}-$now",
                    createdAt = now
                )
            )
        }
    }

    suspend fun updateMistakeCategory(questionId: String, category: ErrorCategory) {
        val existing = dao.getMistake(localUserId, questionId) ?: return
        dao.upsertMistake(
            existing.copy(errorCategory = category.code, updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun resolveMistake(questionId: String) {
        val existing = dao.getMistake(localUserId, questionId) ?: return
        dao.upsertMistake(existing.copy(resolved = true, updatedAt = System.currentTimeMillis()))
    }

    fun observeMistakes(): Flow<List<MistakeRecord>> =
        dao.observeMistakes(localUserId).map { list ->
            list.mapNotNull { entity ->
                val q = questionById[entity.questionId] ?: return@mapNotNull null
                MistakeRecord(
                    question = q,
                    lastSelectedAnswer = entity.lastSelectedAnswer,
                    errorCategory = ErrorCategory.entries.firstOrNull { it.code == entity.errorCategory }
                        ?: ErrorCategory.DISTRACTOR,
                    wrongCount = entity.wrongCount,
                    resolved = entity.resolved,
                    updatedAtMs = entity.updatedAt
                )
            }
        }

    fun buildSimilarQuestions(target: ToeicQuestion, count: Int = 6): List<ToeicQuestion> {
        val samePart = cachedQuestions.filter { it.part == target.part && it.id != target.id }
        val sameSkill = samePart.filter { it.skillTag == target.skillTag || it.tags.any { t -> t in target.tags } }
        val pool = (sameSkill.shuffled() + samePart.shuffled()).distinctBy { it.id }
        return pool.take(count)
    }

    suspend fun createMockSession(mode: MockTestMode): Pair<MockTestSessionRecord, List<ToeicQuestion>> {
        val recentAttempts = dao.getToeicAttempts(localUserId).take(150).map { it.questionId }.toSet()
        val questions = MockExamBuilder.buildExam(cachedQuestions, mode, recentAttempts)
        val now = System.currentTimeMillis()
        val sessionId = UUID.randomUUID().toString()
        val idsJson = JSONArray(questions.map { it.id }).toString()

        val entity = MockSessionEntity(
            id = sessionId,
            userId = localUserId,
            mode = mode.code,
            status = "in_progress",
            questionIdsJson = idsJson,
            answersJson = "{}",
            currentIndex = 0,
            timeRemainingSec = mode.durationSeconds,
            estimatedListening = 0,
            estimatedReading = 0,
            estimatedTotal = 0,
            startedAt = now,
            completedAt = null
        )
        dao.upsertMockSession(entity)
        return entityToSessionRecord(entity) to questions
    }

    suspend fun saveMockSessionProgress(
        sessionId: String,
        answers: Map<String, Int>,
        currentIndex: Int,
        timeRemainingSec: Int
    ) {
        val existing = dao.getMockSession(sessionId) ?: return
        val obj = JSONObject()
        answers.forEach { (k, v) -> obj.put(k, v) }
        dao.upsertMockSession(
            existing.copy(
                answersJson = obj.toString(),
                currentIndex = currentIndex,
                timeRemainingSec = timeRemainingSec
            )
        )
    }

    suspend fun abandonMockSession(sessionId: String) {
        val existing = dao.getMockSession(sessionId) ?: return
        dao.upsertMockSession(existing.copy(status = "abandoned"))
    }

    suspend fun completeMockSession(
        sessionId: String,
        questions: List<ToeicQuestion>,
        answers: Map<String, Int>,
        timeRemainingSec: Int
    ): MockTestSessionRecord {
        val now = System.currentTimeMillis()
        val existing = dao.getMockSession(sessionId)
        val mode = MockTestMode.entries.firstOrNull { it.code == existing?.mode } ?: MockTestMode.FULL_MOCK_200

        val obj = JSONObject()
        answers.forEach { (k, v) -> obj.put(k, v) }

        val sessionAttempts = questions.mapNotNull { q ->
            val selected = answers[q.id] ?: return@mapNotNull null
            ToeicAttemptRecord(
                questionId = q.id,
                part = q.part,
                difficulty = q.difficulty,
                skillTag = q.skillTag,
                selectedAnswer = selected,
                isCorrect = selected == q.correctIndex,
                timeSpentMs = q.part.targetSecondsPerQuestion * 1000L,
                errorCategory = if (selected == q.correctIndex) null else AdaptiveStudyPlanner.inferErrorCategory(q.part, q.part.targetSecondsPerQuestion * 1000L, q.tags),
                attemptedAtMs = now
            )
        }

        // Persist each answered item into attempt log & mistake notebook
        for (q in questions) {
            val sel = answers[q.id] ?: continue
            recordToeicAttempt(
                question = q,
                selectedAnswer = sel,
                timeSpentMs = q.part.targetSecondsPerQuestion * 1000L,
                sessionId = sessionId,
                sessionMode = if (mode == MockTestMode.DIAGNOSTIC_28) "diagnostic" else "mock_test"
            )
        }

        val score = ToeicScoreEstimator.estimate(sessionAttempts)
        if (mode == MockTestMode.DIAGNOSTIC_28) {
            val prevProfile = dao.getProfile(localUserId) ?: ToeicProfileEntity(userId = localUserId)
            dao.upsertProfile(
                prevProfile.copy(
                    diagnosticCompleted = true,
                    currentStage = score.stage.id,
                    updatedAt = now
                )
            )
        }

        val completed = (existing ?: MockSessionEntity(
            id = sessionId,
            userId = localUserId,
            mode = mode.code,
            status = "completed",
            questionIdsJson = JSONArray(questions.map { it.id }).toString(),
            answersJson = obj.toString(),
            currentIndex = questions.lastIndex.coerceAtLeast(0),
            timeRemainingSec = timeRemainingSec,
            estimatedListening = score.listeningScore,
            estimatedReading = score.readingScore,
            estimatedTotal = score.totalScore,
            startedAt = now,
            completedAt = now
        )).copy(
            status = "completed",
            answersJson = obj.toString(),
            timeRemainingSec = timeRemainingSec,
            estimatedListening = score.listeningScore,
            estimatedReading = score.readingScore,
            estimatedTotal = score.totalScore,
            completedAt = now
        )
        dao.upsertMockSession(completed)
        return entityToSessionRecord(completed)
    }

    fun observeActiveMockSession(): Flow<Pair<MockTestSessionRecord, List<ToeicQuestion>>?> =
        dao.observeActiveMockSession(localUserId).map { entity ->
            if (entity == null) null
            else {
                val record = entityToSessionRecord(entity)
                val qs = record.questionIds.mapNotNull { questionById[it] }
                if (qs.isEmpty()) null else record to qs
            }
        }

    fun observeCompletedMockSessions(): Flow<List<MockTestSessionRecord>> =
        dao.observeCompletedMockSessions(localUserId).map { list -> list.map(::entityToSessionRecord) }

    fun observeAdaptiveDashboard(): Flow<AdaptiveDashboard> {
        val now = System.currentTimeMillis()
        return combine(
            dao.observeToeicAttempts(localUserId),
            dao.observeProfile(localUserId),
            dao.observeDueVocabulary(localUserId, now),
            dao.observeMistakes(localUserId)
        ) { attempts, profile, dueVocab, mistakes ->
            val domainAttempts = attempts.map {
                ToeicAttemptRecord(
                    questionId = it.questionId,
                    part = ToeicPart.fromCode(it.part),
                    difficulty = it.difficulty,
                    skillTag = it.skillTag,
                    selectedAnswer = it.selectedAnswer,
                    isCorrect = it.isCorrect,
                    timeSpentMs = it.timeSpentMs,
                    errorCategory = it.errorCategory?.let { code ->
                        ErrorCategory.entries.firstOrNull { e -> e.code == code }
                    },
                    attemptedAtMs = it.attemptedAt
                )
            }
            val unresolvedCount = mistakes.count { !it.resolved }
            AdaptiveStudyPlanner.buildDashboard(
                attempts = domainAttempts,
                diagnosticCompleted = profile?.diagnosticCompleted ?: false,
                dueVocabCount = dueVocab.size,
                unresolvedMistakesCount = unresolvedCount,
                targetScore = profile?.targetScore ?: 900
            )
        }
    }

    suspend fun recordListeningPractice(wordId: String) {
        val now = System.currentTimeMillis()
        val today = LocalDate.now().toString()
        userDb.withTransaction {
            dao.insertXpTransaction(
                XpTransactionEntity(
                    id = UUID.randomUUID().toString(),
                    userId = localUserId,
                    amount = 5,
                    reason = "listening_practice",
                    idempotencyKey = "xp-listen-$wordId-$now",
                    createdAt = now
                )
            )
            val recent = dao.getRecentActivity(localUserId).firstOrNull { it.activityDate == today }
            val newXp = (recent?.xpEarned ?: 0) + 5
            dao.upsertDailyActivity(
                DailyActivityEntity(
                    userId = localUserId,
                    activityDate = today,
                    minutesLearned = (recent?.minutesLearned ?: 0) + 1,
                    wordsReviewed = recent?.wordsReviewed ?: 0,
                    wordsLearned = recent?.wordsLearned ?: 0,
                    xpEarned = newXp,
                    goalCompleted = newXp >= 50
                )
            )
        }
    }

    suspend fun completeLesson(lessonId: String, score: Int) {
        val now = System.currentTimeMillis()
        val today = LocalDate.now().toString()
        userDb.withTransaction {
            dao.upsertLessonProgress(
                LessonProgressEntity(
                    id = "$localUserId-$lessonId",
                    userId = localUserId,
                    lessonId = lessonId,
                    status = "completed",
                    score = score,
                    completedAt = now,
                    updatedAt = now
                )
            )
            dao.insertXpTransaction(
                XpTransactionEntity(
                    id = UUID.randomUUID().toString(),
                    userId = localUserId,
                    amount = 15,
                    reason = "lesson_completed",
                    idempotencyKey = "xp-lesson-$lessonId-$now",
                    createdAt = now
                )
            )
            val recent = dao.getRecentActivity(localUserId).firstOrNull { it.activityDate == today }
            val newXp = (recent?.xpEarned ?: 0) + 15
            dao.upsertDailyActivity(
                DailyActivityEntity(
                    userId = localUserId,
                    activityDate = today,
                    minutesLearned = (recent?.minutesLearned ?: 0) + 5,
                    wordsReviewed = recent?.wordsReviewed ?: 0,
                    wordsLearned = recent?.wordsLearned ?: 0,
                    xpEarned = newXp,
                    goalCompleted = newXp >= 50
                )
            )
            dao.enqueueSync(
                SyncQueueEntity(
                    eventType = "LESSON_COMPLETED",
                    payloadJson = """{"lesson_id":"$lessonId","score":$score,"completed_at":$now}""",
                    idempotencyKey = "sync-lesson-$lessonId-$now",
                    createdAt = now
                )
            )
        }
    }

    fun observeLessons(): Flow<List<LessonSummary>> =
        dao.observeLessonProgress(localUserId).map { progressList ->
            val completedIds = progressList.filter { it.status == "completed" }.map { it.lessonId }.toSet()
            seedReader.getLessons().map { lesson ->
                lesson.copy(completed = lesson.id in completedIds)
            }
        }

    fun observeDailySummary(): Flow<DailySummary> {
        val today = LocalDate.now().toString()
        val now = System.currentTimeMillis()
        return combine(
            dao.observeDueVocabulary(localUserId, now),
            dao.observeDailyActivity(localUserId, today)
        ) { dueList, todayActivity ->
            DailySummary(
                dueCount = dueList.size,
                newWordsTarget = 10,
                streakDays = if ((todayActivity?.xpEarned ?: 0) > 0) 1 else 0,
                todayXp = todayActivity?.xpEarned ?: 0
            )
        }
    }

    fun observePendingSyncCount(): Flow<Int> = dao.observePendingSyncCount()

    suspend fun recordWordReview(wordId: String, rating: FsrsRating) {
        val now = System.currentTimeMillis()
        val today = LocalDate.now().toString()

        userDb.withTransaction {
            val existing = dao.getVocabulary(localUserId, wordId)
            val currentCard = if (existing == null) FsrsCard(wordId = wordId) else entityToCard(existing)

            val updated = scheduler.schedule(currentCard, rating, now)
            val vocabEntityId = existing?.id ?: UUID.randomUUID().toString()

            dao.upsertVocabulary(
                UserVocabularyEntity(
                    id = vocabEntityId,
                    userId = localUserId,
                    contentWordId = wordId,
                    stability = updated.stability,
                    difficulty = updated.difficulty,
                    elapsedDays = updated.elapsedDays,
                    scheduledDays = updated.scheduledDays,
                    reps = updated.reps,
                    lapses = updated.lapses,
                    state = updated.state.value,
                    lastReviewAt = updated.lastReviewEpochMs,
                    dueAt = updated.dueEpochMs,
                    schedulerVersion = FsrsScheduler.SCHEDULER_VERSION,
                    updatedAt = now
                )
            )

            val logId = UUID.randomUUID().toString()
            dao.insertReviewLog(
                ReviewLogEntity(
                    id = logId,
                    userVocabularyId = vocabEntityId,
                    rating = rating.value,
                    reviewedAt = now,
                    elapsedDays = updated.elapsedDays,
                    scheduledDays = updated.scheduledDays,
                    schedulerVersion = FsrsScheduler.SCHEDULER_VERSION,
                    deviceId = deviceId
                )
            )

            val xpDelta = if (rating == FsrsRating.AGAIN) 1 else 2
            dao.insertXpTransaction(
                XpTransactionEntity(
                    id = UUID.randomUUID().toString(),
                    userId = localUserId,
                    amount = xpDelta,
                    reason = "flashcard_review",
                    idempotencyKey = "xp-$logId",
                    createdAt = now
                )
            )

            val recent = dao.getRecentActivity(localUserId).firstOrNull { it.activityDate == today }
            val newXp = (recent?.xpEarned ?: 0) + xpDelta
            dao.upsertDailyActivity(
                DailyActivityEntity(
                    userId = localUserId,
                    activityDate = today,
                    minutesLearned = (recent?.minutesLearned ?: 0) + 1,
                    wordsReviewed = (recent?.wordsReviewed ?: 0) + 1,
                    wordsLearned = (recent?.wordsLearned ?: 0) + if (existing == null) 1 else 0,
                    xpEarned = newXp,
                    goalCompleted = newXp >= 50
                )
            )

            dao.enqueueSync(
                SyncQueueEntity(
                    eventType = "REVIEW_LOG",
                    payloadJson = """{"word_id":"$wordId","rating":${rating.value},"reviewed_at":$now}""",
                    idempotencyKey = "sync-$logId",
                    createdAt = now
                )
            )
        }
    }

    suspend fun computeWeaknesses(): List<WeaknessItem> {
        val allVocab = dao.getAllVocabulary(localUserId)
        val totalLapses = allVocab.sumOf { it.lapses }
        val vocabScore = (totalLapses * 15).coerceIn(10, 95)
        return listOf(
            WeaknessItem(
                category = "Từ vựng dễ quên (FSRS Lapses)",
                score = if (allVocab.isEmpty()) 25 else vocabScore,
                recommendation = "Ôn lại các từ có số lần bấm 'Again' cao."
            )
        )
    }

    private fun entityToCard(existing: UserVocabularyEntity) = FsrsCard(
        wordId = existing.contentWordId,
        stability = existing.stability,
        difficulty = existing.difficulty,
        elapsedDays = existing.elapsedDays,
        scheduledDays = existing.scheduledDays,
        reps = existing.reps,
        lapses = existing.lapses,
        state = CardState.entries.firstOrNull { it.value == existing.state } ?: CardState.NEW,
        lastReviewEpochMs = existing.lastReviewAt,
        dueEpochMs = existing.dueAt
    )

    private fun entityToSessionRecord(e: MockSessionEntity): MockTestSessionRecord {
        val qIds = mutableListOf<String>()
        try {
            val arr = JSONArray(e.questionIdsJson)
            for (i in 0 until arr.length()) qIds += arr.optString(i)
        } catch (_: Exception) {
        }
        val ansMap = mutableMapOf<String, Int>()
        try {
            val obj = JSONObject(e.answersJson)
            obj.keys().forEach { key -> ansMap[key] = obj.optInt(key) }
        } catch (_: Exception) {
        }
        return MockTestSessionRecord(
            id = e.id,
            mode = MockTestMode.entries.firstOrNull { it.code == e.mode } ?: MockTestMode.FULL_MOCK_200,
            status = e.status,
            questionIds = qIds,
            answers = ansMap,
            currentIndex = e.currentIndex,
            timeRemainingSec = e.timeRemainingSec,
            estimatedListening = e.estimatedListening,
            estimatedReading = e.estimatedReading,
            estimatedTotal = e.estimatedTotal,
            startedAtMs = e.startedAt,
            completedAtMs = e.completedAt
        )
    }
}
