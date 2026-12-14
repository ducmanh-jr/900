package com.englishlearning.core.database

import android.content.Context
import androidx.room.withTransaction
import dagger.hilt.android.qualifiers.ApplicationContext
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

data class SkillWeakness(
    val skillTag: String,
    val partCode: String,
    val totalAttempts: Int,
    val accuracyPercent: Int
)

data class BackupRestoreSummary(
    val vocabRestored: Int,
    val attemptsRestored: Int,
    val mistakesRestored: Int,
    val mocksRestored: Int
)

data class VocabBookmark(
    val topicTag: String = "all",
    val cefrFilter: String? = null,
    val posFilter: String? = null,
    val unitIndex: Int = 0,
    val wordId: String? = null,
    val wordLemma: String? = null,
    val updatedAtMs: Long = 0L
)

data class StudyGoalSettings(
    val dailyTargetXp: Int = 50,
    val weeklyTargetXp: Int = 300,
    val weeklyTargetDays: Int = 5,
    val monthlyTargetXp: Int = 1200,
    val monthlyTargetDays: Int = 20,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0
)

@Singleton
class LearningRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userDb: UserDatabase,
    private val seedReader: SeedContentReader,
    private val tokenEconomyManager: TokenEconomyManager
) {
    private val prefs by lazy {
        context.getSharedPreferences("toeic990_vocab_roadmap", Context.MODE_PRIVATE)
    }
    private val goalPrefs by lazy {
        context.getSharedPreferences("toeic990_study_goals", Context.MODE_PRIVATE)
    }
    private val dao = userDb.learningDao()
    private val scheduler = FsrsScheduler()
    private val localUserId = "local-toeic-user"
    private val deviceId = "android-device-01"

    private val cachedQuestions: List<ToeicQuestion> by lazy { seedReader.getAllToeicQuestions() }
    private val questionById: Map<String, ToeicQuestion> by lazy { cachedQuestions.associateBy { it.id } }

    fun getSeedWords(): List<WordItem> = seedReader.getAllWords(5000)

    fun getWordFamily(lemma: String): List<Pair<String, String>> = seedReader.getWordFamily(lemma)

    fun searchWordIdsFts(query: String): Set<String> = seedReader.searchWordIdsFts(query)

    fun lookupWordBySurface(surface: String): WordItem? = seedReader.lookupWordBySurface(surface)

    fun getAllToeicQuestions(): List<ToeicQuestion> = cachedQuestions

    fun getParaphrases(): List<ParaphrasePair> = seedReader.getParaphrases()

    fun getGrammarGuides(): List<GrammarGuide> = seedReader.getGrammarGuides()

    fun getCollocations(): List<ToeicCollocation> = seedReader.getCollocations()

    fun getTacticalCards(): List<TacticalCard> = seedReader.getTacticalCards()

    fun getExercisesForLesson(lessonId: String) = seedReader.getExercisesForLesson(lessonId)

    fun getAttributions(): List<LicenseAttribution> = seedReader.getOpenDataAttributions()

    fun getRandomSentencePairs(difficulty: String? = null, limit: Int = 10): List<SentencePairItem> =
        seedReader.getRandomSentencePairs(difficulty, limit)

    fun observeLearnedWordIds(): Flow<Set<String>> =
        dao.observeAllVocabulary(localUserId).map { list ->
            list.filter { it.reps > 0 }.map { it.contentWordId }.toSet()
        }

    fun saveVocabBookmark(bookmark: VocabBookmark) {
        prefs.edit()
            .putString("topic_tag", bookmark.topicTag)
            .putString("cefr_filter", bookmark.cefrFilter)
            .putString("pos_filter", bookmark.posFilter)
            .putInt("unit_index", bookmark.unitIndex)
            .putString("word_id", bookmark.wordId)
            .putString("word_lemma", bookmark.wordLemma)
            .putLong("updated_at_ms", bookmark.updatedAtMs)
            .apply()
    }

    fun getVocabBookmark(): VocabBookmark? {
        val wordId = prefs.getString("word_id", null) ?: return null
        if (wordId.isBlank()) return null
        return VocabBookmark(
            topicTag = prefs.getString("topic_tag", "all") ?: "all",
            cefrFilter = prefs.getString("cefr_filter", null),
            posFilter = prefs.getString("pos_filter", null),
            unitIndex = prefs.getInt("unit_index", 0).coerceAtLeast(0),
            wordId = wordId,
            wordLemma = prefs.getString("word_lemma", null),
            updatedAtMs = prefs.getLong("updated_at_ms", 0L)
        )
    }

    fun getStudyGoalSettings(): StudyGoalSettings = StudyGoalSettings(
        dailyTargetXp = goalPrefs.getInt("daily_target_xp", 50).coerceAtLeast(10),
        weeklyTargetXp = goalPrefs.getInt("weekly_target_xp", 300).coerceAtLeast(50),
        weeklyTargetDays = goalPrefs.getInt("weekly_target_days", 5).coerceIn(1, 7),
        monthlyTargetXp = goalPrefs.getInt("monthly_target_xp", 1200).coerceAtLeast(100),
        monthlyTargetDays = goalPrefs.getInt("monthly_target_days", 20).coerceIn(1, 31),
        reminderEnabled = goalPrefs.getBoolean("reminder_enabled", false),
        reminderHour = goalPrefs.getInt("reminder_hour", 20).coerceIn(0, 23),
        reminderMinute = goalPrefs.getInt("reminder_minute", 0).coerceIn(0, 59)
    )

    fun saveStudyGoalSettings(settings: StudyGoalSettings) {
        goalPrefs.edit()
            .putInt("daily_target_xp", settings.dailyTargetXp)
            .putInt("weekly_target_xp", settings.weeklyTargetXp)
            .putInt("weekly_target_days", settings.weeklyTargetDays)
            .putInt("monthly_target_xp", settings.monthlyTargetXp)
            .putInt("monthly_target_days", settings.monthlyTargetDays)
            .putBoolean("reminder_enabled", settings.reminderEnabled)
            .putInt("reminder_hour", settings.reminderHour)
            .putInt("reminder_minute", settings.reminderMinute)
            .apply()
    }

    // UX Preferences: Theme, Auto-play, Reading Font Scale, Grammar Progress, Onboarding
    fun getThemeMode(): Int = goalPrefs.getInt("theme_mode", 0)
    fun saveThemeMode(mode: Int) { goalPrefs.edit().putInt("theme_mode", mode.coerceIn(0, 2)).apply() }

    fun getAutoPlayVocabAudio(): Boolean = goalPrefs.getBoolean("auto_play_vocab", false)
    fun saveAutoPlayVocabAudio(enabled: Boolean) { goalPrefs.edit().putBoolean("auto_play_vocab", enabled).apply() }

    fun getReadingFontScale(): Float = goalPrefs.getFloat("reading_font_scale", 1.0f).coerceIn(0.85f, 1.3f)
    fun saveReadingFontScale(scale: Float) { goalPrefs.edit().putFloat("reading_font_scale", scale.coerceIn(0.85f, 1.3f)).apply() }

    fun isOnboardingCompleted(): Boolean = goalPrefs.getBoolean("onboarding_completed", false)
    fun setOnboardingCompleted(done: Boolean = true) { goalPrefs.edit().putBoolean("onboarding_completed", done).apply() }

    fun getCompletedGrammarIds(): Set<String> =
        goalPrefs.getStringSet("completed_grammar_ids", emptySet())?.toSet() ?: emptySet()

    fun toggleCompletedGrammarId(id: String): Set<String> {
        val current = getCompletedGrammarIds().toMutableSet()
        if (!current.add(id)) current.remove(id)
        goalPrefs.edit().putStringSet("completed_grammar_ids", current).apply()
        return current
    }

    fun markGrammarCompleted(id: String): Set<String> {
        val current = getCompletedGrammarIds().toMutableSet()
        current.add(id)
        goalPrefs.edit().putStringSet("completed_grammar_ids", current).apply()
        return current
    }

    // 4-Skill Mastery Unlock & Reward Badges
    fun isStrictUnlockEnabled(): Boolean = goalPrefs.getBoolean("strict_unlock_enabled", true)
    fun setStrictUnlockEnabled(enabled: Boolean) {
        goalPrefs.edit().putBoolean("strict_unlock_enabled", enabled).apply()
    }

    fun getUnlockedVocabUnitMax(): Int = goalPrefs.getInt("unlocked_vocab_unit_max", 0).coerceAtLeast(0)
    fun unlockVocabUnitUpTo(unitIndex: Int): Int {
        val next = maxOf(getUnlockedVocabUnitMax(), unitIndex)
        goalPrefs.edit().putInt("unlocked_vocab_unit_max", next).apply()
        return next
    }

    fun getUnlockedGrammarStageMax(): Int = goalPrefs.getInt("unlocked_grammar_stage_max", 0).coerceAtLeast(0)
    fun unlockGrammarStageUpTo(stageIndex: Int): Int {
        val next = maxOf(getUnlockedGrammarStageMax(), stageIndex)
        goalPrefs.edit().putInt("unlocked_grammar_stage_max", next).apply()
        return next
    }

    fun getUnlockedRewardBadges(): Set<String> =
        goalPrefs.getStringSet("unlocked_reward_badges", emptySet())?.toSet() ?: emptySet()

    fun addRewardBadge(badgeId: String): Set<String> {
        val current = getUnlockedRewardBadges().toMutableSet()
        current.add(badgeId)
        goalPrefs.edit().putStringSet("unlocked_reward_badges", current).apply()
        return current
    }

    fun getGeminiApiKey(): String = goalPrefs.getString("gemini_api_key", "") ?: ""
    fun saveGeminiApiKey(key: String) {
        goalPrefs.edit().putString("gemini_api_key", key.trim()).apply()
    }

    fun getAiProviderMode(): String = goalPrefs.getString("ai_provider_mode", "AUTO_FREE") ?: "AUTO_FREE"
    fun saveAiProviderMode(mode: String) {
        goalPrefs.edit().putString("ai_provider_mode", mode).apply()
    }

    fun getCustomAiEndpoint(): String = goalPrefs.getString("custom_ai_endpoint", "") ?: ""
    fun saveCustomAiEndpoint(endpoint: String) {
        goalPrefs.edit().putString("custom_ai_endpoint", endpoint.trim()).apply()
    }

    data class DailyUsageRecord(
        val date: String,
        val appMinutes: Int,
        val phoneMinutes: Int,
        val rewardedHours: Int = 0
    )

    fun getUsageHistory(): List<DailyUsageRecord> {
        val raw = goalPrefs.getString("daily_usage_history_v1", "[]") ?: "[]"
        return try {
            val arr = org.json.JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val date = obj.optString("date", "")
                if (date.isBlank()) null
                else DailyUsageRecord(
                    date = date,
                    appMinutes = obj.optInt("appMinutes", 0),
                    phoneMinutes = obj.optInt("phoneMinutes", 0),
                    rewardedHours = obj.optInt("rewardedHours", 0)
                )
            }.sortedByDescending { it.date }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveUsageHistory(records: List<DailyUsageRecord>) {
        val arr = org.json.JSONArray()
        records.sortedByDescending { it.date }.take(365).forEach { r ->
            arr.put(
                org.json.JSONObject()
                    .put("date", r.date)
                    .put("appMinutes", r.appMinutes)
                    .put("phoneMinutes", r.phoneMinutes)
                    .put("rewardedHours", r.rewardedHours)
            )
        }
        goalPrefs.edit().putString("daily_usage_history_v1", arr.toString()).apply()
    }

    fun upsertDailyUsage(date: String, appMinutes: Int, phoneMinutes: Int) {
        val list = getUsageHistory().toMutableList()
        val idx = list.indexOfFirst { it.date == date }
        if (idx >= 0) {
            val existing = list[idx]
            list[idx] = existing.copy(
                appMinutes = maxOf(existing.appMinutes, appMinutes).coerceIn(0, 24 * 60),
                phoneMinutes = maxOf(existing.phoneMinutes, phoneMinutes).coerceIn(0, 24 * 60)
            )
        } else {
            list.add(
                DailyUsageRecord(
                    date = date,
                    appMinutes = appMinutes.coerceIn(0, 24 * 60),
                    phoneMinutes = phoneMinutes.coerceIn(0, 24 * 60),
                    rewardedHours = 0
                )
            )
        }
        saveUsageHistory(list)
    }

    fun addInternalSessionSeconds(seconds: Int): Int {
        if (seconds <= 0) return getUsageHistory().firstOrNull { it.date == LocalDate.now().toString() }?.appMinutes ?: 0
        val today = LocalDate.now().toString()
        val key = "internal_sec_$today"
        val totalSec = goalPrefs.getInt(key, 0) + seconds
        goalPrefs.edit().putInt(key, totalSec).apply()
        val mins = (totalSec / 60).coerceIn(0, 24 * 60)
        upsertDailyUsage(today, mins, mins)
        return mins
    }

    fun tryClaimHourlyReward(date: String, completedHours: Int): Int? {
        if (completedHours < 1) return null
        val list = getUsageHistory().toMutableList()
        val idx = list.indexOfFirst { it.date == date }
        val current = if (idx >= 0) list[idx] else DailyUsageRecord(date, completedHours * 60, completedHours * 60, 0)
        if (completedHours > current.rewardedHours) {
            val updated = current.copy(rewardedHours = completedHours)
            if (idx >= 0) list[idx] = updated else list.add(updated)
            saveUsageHistory(list)
            return completedHours
        }
        return null
    }

    suspend fun awardBonusXp(xpAmount: Int, reason: String) {
        if (xpAmount <= 0) return
        val today = LocalDate.now().toString()
        val existing = dao.getRecentActivity(localUserId).firstOrNull { it.activityDate == today }
        val updated = if (existing != null) {
            existing.copy(xpEarned = existing.xpEarned + xpAmount)
        } else {
            DailyActivityEntity(
                userId = localUserId,
                activityDate = today,
                minutesLearned = 5,
                wordsReviewed = 0,
                wordsLearned = 0,
                xpEarned = xpAmount,
                goalCompleted = true
            )
        }
        dao.upsertDailyActivity(updated)
        dao.insertXpTransaction(
            XpTransactionEntity(
                id = UUID.randomUUID().toString(),
                userId = localUserId,
                amount = xpAmount,
                reason = reason,
                idempotencyKey = "$reason-$today-${System.currentTimeMillis()}",
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun getTotalActivityXp(): Int =
        dao.getRecentActivity(localUserId).sumOf { it.xpEarned }

    /**
     * Local-first safeguard: never discards pending Outbox events while Cloud sync is offline.
     * Returns the count of preserved queued events.
     */
    suspend fun syncPendingEvents(): Int = dao.observePendingSyncCountOnce()

    suspend fun updateTargetScore(targetScore: Int) {
        val now = System.currentTimeMillis()
        val prev = dao.getProfile(localUserId) ?: ToeicProfileEntity(userId = localUserId)
        dao.upsertProfile(
            prev.copy(
                targetScore = targetScore.coerceIn(450, 990),
                updatedAt = now
            )
        )
    }

    fun observeRecentDailyActivities(): Flow<List<DailyActivityEntity>> =
        dao.observeRecentActivity(localUserId).map { list ->
            list.sortedBy { it.activityDate }
        }

    fun observeWeakSkills(): Flow<List<SkillWeakness>> =
        dao.observeToeicAttempts(localUserId).map { list ->
            list.filter { it.skillTag.isNotBlank() }
                .groupBy { it.skillTag }
                .map { (tag, items) ->
                    val total = items.size
                    val correct = items.count { it.isCorrect }
                    val acc = if (total == 0) 0 else (correct * 100) / total
                    SkillWeakness(
                        skillTag = tag,
                        partCode = items.first().part,
                        totalAttempts = total,
                        accuracyPercent = acc
                    )
                }
                .filter { it.totalAttempts >= 2 && it.accuracyPercent < 80 }
                .sortedWith(compareBy<SkillWeakness> { it.accuracyPercent }.thenByDescending { it.totalAttempts })
                .take(6)
        }

    suspend fun exportBackupJson(): String {
        val profile = dao.getProfile(localUserId)
        val vocab = dao.getAllVocabulary(localUserId)
        val lessons = dao.getAllLessonProgress(localUserId)
        val activities = dao.getRecentActivity(localUserId)
        val attempts = dao.getToeicAttempts(localUserId)
        val mistakes = dao.getAllMistakes(localUserId)
        val mocks = dao.getAllMockSessions(localUserId)

        val root = JSONObject().apply {
            put("formatVersion", 1)
            put("app", "TOEIC990")
            put("exportedAtMs", System.currentTimeMillis())
            put(
                "profile",
                JSONObject().apply {
                    put("targetScore", profile?.targetScore ?: 900)
                    put("diagnosticCompleted", profile?.diagnosticCompleted ?: false)
                    put("currentStage", profile?.currentStage ?: "foundation")
                    put("updatedAt", profile?.updatedAt ?: 0L)
                }
            )
            put(
                "vocabulary",
                JSONArray().apply {
                    vocab.forEach { v ->
                        put(
                            JSONObject().apply {
                                put("id", v.id)
                                put("contentWordId", v.contentWordId)
                                put("stability", v.stability)
                                put("difficulty", v.difficulty)
                                put("elapsedDays", v.elapsedDays)
                                put("scheduledDays", v.scheduledDays)
                                put("reps", v.reps)
                                put("lapses", v.lapses)
                                put("state", v.state)
                                put("lastReviewAt", v.lastReviewAt ?: JSONObject.NULL)
                                put("dueAt", v.dueAt)
                                put("schedulerVersion", v.schedulerVersion)
                                put("updatedAt", v.updatedAt)
                            }
                        )
                    }
                }
            )
            put(
                "lessons",
                JSONArray().apply {
                    lessons.forEach { l ->
                        put(
                            JSONObject().apply {
                                put("id", l.id)
                                put("lessonId", l.lessonId)
                                put("status", l.status)
                                put("score", l.score)
                                put("completedAt", l.completedAt ?: JSONObject.NULL)
                                put("updatedAt", l.updatedAt)
                            }
                        )
                    }
                }
            )
            put(
                "dailyActivities",
                JSONArray().apply {
                    activities.forEach { d ->
                        put(
                            JSONObject().apply {
                                put("activityDate", d.activityDate)
                                put("minutesLearned", d.minutesLearned)
                                put("wordsReviewed", d.wordsReviewed)
                                put("wordsLearned", d.wordsLearned)
                                put("xpEarned", d.xpEarned)
                                put("goalCompleted", d.goalCompleted)
                            }
                        )
                    }
                }
            )
            put(
                "attempts",
                JSONArray().apply {
                    attempts.take(1000).forEach { a ->
                        put(
                            JSONObject().apply {
                                put("id", a.id)
                                put("questionId", a.questionId)
                                put("part", a.part)
                                put("difficulty", a.difficulty)
                                put("skillTag", a.skillTag)
                                put("selectedAnswer", a.selectedAnswer)
                                put("isCorrect", a.isCorrect)
                                put("timeSpentMs", a.timeSpentMs)
                                put("errorCategory", a.errorCategory ?: JSONObject.NULL)
                                put("sessionId", a.sessionId)
                                put("sessionMode", a.sessionMode)
                                put("attemptedAt", a.attemptedAt)
                            }
                        )
                    }
                }
            )
            put(
                "mistakes",
                JSONArray().apply {
                    mistakes.forEach { m ->
                        put(
                            JSONObject().apply {
                                put("id", m.id)
                                put("questionId", m.questionId)
                                put("part", m.part)
                                put("skillTag", m.skillTag)
                                put("lastSelectedAnswer", m.lastSelectedAnswer)
                                put("errorCategory", m.errorCategory)
                                put("wrongCount", m.wrongCount)
                                put("resolved", m.resolved)
                                put("updatedAt", m.updatedAt)
                            }
                        )
                    }
                }
            )
            put(
                "mockSessions",
                JSONArray().apply {
                    mocks.forEach { s ->
                        put(
                            JSONObject().apply {
                                put("id", s.id)
                                put("mode", s.mode)
                                put("status", s.status)
                                put("questionIdsJson", s.questionIdsJson)
                                put("answersJson", s.answersJson)
                                put("currentIndex", s.currentIndex)
                                put("timeRemainingSec", s.timeRemainingSec)
                                put("estimatedListening", s.estimatedListening)
                                put("estimatedReading", s.estimatedReading)
                                put("estimatedTotal", s.estimatedTotal)
                                put("startedAt", s.startedAt)
                                put("completedAt", s.completedAt ?: JSONObject.NULL)
                            }
                        )
                    }
                }
            )
            put("wallet", tokenEconomyManager.exportWalletJson())
        }
        return root.toString(2)
    }

    suspend fun importBackupJson(rawJson: String): BackupRestoreSummary {
        val root = JSONObject(rawJson)
        require(root.has("vocabulary") || root.has("profile") || root.has("attempts")) {
            "Tệp sao lưu không đúng định dạng TOEIC 990."
        }
        var vocabCount = 0
        var attemptCount = 0
        var mistakeCount = 0
        var mockCount = 0

        userDb.withTransaction {
            root.optJSONObject("profile")?.let { p ->
                dao.upsertProfile(
                    ToeicProfileEntity(
                        userId = localUserId,
                        targetScore = p.optInt("targetScore", 900).coerceIn(450, 990),
                        diagnosticCompleted = p.optBoolean("diagnosticCompleted", false),
                        currentStage = p.optString("currentStage", "foundation"),
                        updatedAt = p.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
            root.optJSONArray("vocabulary")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertVocabulary(
                        UserVocabularyEntity(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            userId = localUserId,
                            contentWordId = o.getString("contentWordId"),
                            stability = o.optDouble("stability", 0.4),
                            difficulty = o.optDouble("difficulty", 5.0),
                            elapsedDays = o.optInt("elapsedDays", 0),
                            scheduledDays = o.optInt("scheduledDays", 0),
                            reps = o.optInt("reps", 0),
                            lapses = o.optInt("lapses", 0),
                            state = o.optInt("state", 0),
                            lastReviewAt = if (o.isNull("lastReviewAt")) null else o.optLong("lastReviewAt"),
                            dueAt = o.optLong("dueAt", System.currentTimeMillis()),
                            schedulerVersion = o.optString("schedulerVersion", FsrsScheduler.SCHEDULER_VERSION),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                    vocabCount++
                }
            }
            root.optJSONArray("lessons")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertLessonProgress(
                        LessonProgressEntity(
                            id = o.optString("id", "$localUserId-${o.getString("lessonId")}"),
                            userId = localUserId,
                            lessonId = o.getString("lessonId"),
                            status = o.optString("status", "completed"),
                            score = o.optInt("score", 100),
                            completedAt = if (o.isNull("completedAt")) null else o.optLong("completedAt"),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
            root.optJSONArray("dailyActivities")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertDailyActivity(
                        DailyActivityEntity(
                            userId = localUserId,
                            activityDate = o.getString("activityDate"),
                            minutesLearned = o.optInt("minutesLearned", 1),
                            wordsReviewed = o.optInt("wordsReviewed", 0),
                            wordsLearned = o.optInt("wordsLearned", 0),
                            xpEarned = o.optInt("xpEarned", 0),
                            goalCompleted = o.optBoolean("goalCompleted", false)
                        )
                    )
                }
            }
            root.optJSONArray("attempts")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.insertToeicAttempt(
                        ToeicAttemptEntity(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            userId = localUserId,
                            questionId = o.getString("questionId"),
                            part = o.optString("part", "5"),
                            difficulty = o.optString("difficulty", "600"),
                            skillTag = o.optString("skillTag", ""),
                            selectedAnswer = o.optInt("selectedAnswer", 0),
                            isCorrect = o.optBoolean("isCorrect", false),
                            timeSpentMs = o.optLong("timeSpentMs", 15_000L),
                            errorCategory = if (o.isNull("errorCategory")) null else o.optString("errorCategory"),
                            sessionId = o.optString("sessionId", "restored"),
                            sessionMode = o.optString("sessionMode", "practice"),
                            attemptedAt = o.optLong("attemptedAt", System.currentTimeMillis())
                        )
                    )
                    attemptCount++
                }
            }
            root.optJSONArray("mistakes")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertMistake(
                        MistakeEntryEntity(
                            id = o.optString("id", "$localUserId-${o.getString("questionId")}"),
                            userId = localUserId,
                            questionId = o.getString("questionId"),
                            part = o.optString("part", "5"),
                            skillTag = o.optString("skillTag", ""),
                            lastSelectedAnswer = o.optInt("lastSelectedAnswer", 0),
                            errorCategory = o.optString("errorCategory", "DISTRACTOR"),
                            wrongCount = o.optInt("wrongCount", 1),
                            resolved = o.optBoolean("resolved", false),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                    mistakeCount++
                }
            }
            root.optJSONArray("mockSessions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertMockSession(
                        MockSessionEntity(
                            id = o.getString("id"),
                            userId = localUserId,
                            mode = o.optString("mode", "diagnostic_28"),
                            status = o.optString("status", "completed"),
                            questionIdsJson = o.optString("questionIdsJson", "[]"),
                            answersJson = o.optString("answersJson", "{}"),
                            currentIndex = o.optInt("currentIndex", 0),
                            timeRemainingSec = o.optInt("timeRemainingSec", 0),
                            estimatedListening = o.optInt("estimatedListening", 0),
                            estimatedReading = o.optInt("estimatedReading", 0),
                            estimatedTotal = o.optInt("estimatedTotal", 0),
                            startedAt = o.optLong("startedAt", System.currentTimeMillis()),
                            completedAt = if (o.isNull("completedAt")) null else o.optLong("completedAt")
                        )
                    )
                    mockCount++
                }
            }
        }
        tokenEconomyManager.importWalletJson(root.optJSONObject("wallet"))
        return BackupRestoreSummary(vocabCount, attemptCount, mistakeCount, mockCount)
    }

    fun observeDueWordIds(): Flow<Set<String>> =
        dao.observeAllVocabulary(localUserId).map { list ->
            val now = System.currentTimeMillis()
            list.filter { it.dueAt <= now }.map { it.contentWordId }.toSet()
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
                    payloadJson = JSONObject()
                        .put("question_id", question.id)
                        .put("part", question.part.code)
                        .put("is_correct", isCorrect)
                        .put("time_ms", timeSpentMs)
                        .toString(),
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
        val now = System.currentTimeMillis()
        userDb.withTransaction {
            dao.upsertMistake(existing.copy(resolved = true, updatedAt = now))
            dao.enqueueSync(
                SyncQueueEntity(
                    eventType = "MISTAKE_RESOLVED",
                    payloadJson = JSONObject()
                        .put("question_id", questionId)
                        .put("resolved_at", now)
                        .toString(),
                    idempotencyKey = "sync-res-$questionId-$now",
                    createdAt = now
                )
            )
        }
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
        timeRemainingSec: Int,
        perQuestionTimeMs: Map<String, Long> = emptyMap()
    ): MockTestSessionRecord {
        val now = System.currentTimeMillis()
        val today = LocalDate.now().toString()
        val existing = dao.getMockSession(sessionId)
        val mode = MockTestMode.entries.firstOrNull { it.code == existing?.mode } ?: MockTestMode.FULL_MOCK_200

        val obj = JSONObject()
        answers.forEach { (k, v) -> obj.put(k, v) }

        val elapsedSec = (mode.durationSeconds - timeRemainingSec).coerceAtLeast(30)
        val answeredCount = answers.size.coerceAtLeast(1)
        val fallbackAvgTimeMs = ((elapsedSec * 1000L) / answeredCount).coerceIn(4_000L, 120_000L)
        val sessionModeStr = if (mode == MockTestMode.DIAGNOSTIC_28) "diagnostic" else "mock_test"

        // Score ALL questions in the exam: unanswered items count as incorrect (selected = -1)
        val sessionAttempts = questions.map { q ->
            val selected = answers[q.id] ?: -1
            val isCorrect = selected >= 0 && selected == q.correctIndex
            val qTimeMs = (perQuestionTimeMs[q.id] ?: if (selected >= 0) fallbackAvgTimeMs else 0L)
                .coerceAtLeast(0L)
            val errCat = if (isCorrect) {
                null
            } else if (selected < 0) {
                ErrorCategory.TIME_PRESSURE
            } else {
                AdaptiveStudyPlanner.inferErrorCategory(q.part, qTimeMs, q.tags)
            }
            ToeicAttemptRecord(
                questionId = q.id,
                part = q.part,
                difficulty = q.difficulty,
                skillTag = q.skillTag,
                selectedAnswer = selected,
                isCorrect = isCorrect,
                timeSpentMs = qTimeMs,
                errorCategory = errCat,
                attemptedAtMs = now
            )
        }

        val score = ToeicScoreEstimator.estimate(sessionAttempts)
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

        userDb.withTransaction {
            for (rec in sessionAttempts) {
                if (rec.selectedAnswer < 0) continue
                val q = questions.firstOrNull { it.id == rec.questionId } ?: continue
                dao.insertToeicAttempt(
                    ToeicAttemptEntity(
                        id = UUID.randomUUID().toString(),
                        userId = localUserId,
                        questionId = q.id,
                        part = q.part.code,
                        difficulty = q.difficulty,
                        skillTag = q.skillTag,
                        selectedAnswer = rec.selectedAnswer,
                        isCorrect = rec.isCorrect,
                        timeSpentMs = rec.timeSpentMs,
                        errorCategory = rec.errorCategory?.code,
                        sessionId = sessionId,
                        sessionMode = sessionModeStr,
                        attemptedAt = now
                    )
                )
                val existingMistake = dao.getMistake(localUserId, q.id)
                if (!rec.isCorrect && rec.errorCategory != null) {
                    dao.upsertMistake(
                        MistakeEntryEntity(
                            id = existingMistake?.id ?: "$localUserId-${q.id}",
                            userId = localUserId,
                            questionId = q.id,
                            part = q.part.code,
                            skillTag = q.skillTag,
                            lastSelectedAnswer = rec.selectedAnswer,
                            errorCategory = rec.errorCategory!!.code,
                            wrongCount = (existingMistake?.wrongCount ?: 0) + 1,
                            resolved = false,
                            updatedAt = now
                        )
                    )
                } else if (rec.isCorrect && existingMistake != null && !existingMistake.resolved) {
                    dao.upsertMistake(existingMistake.copy(resolved = true, updatedAt = now))
                }
            }

            val totalXpEarned: Int = sessionAttempts.sumOf { rec ->
                val pts: Int = when {
                    rec.isCorrect -> 5
                    rec.selectedAnswer >= 0 -> 2
                    else -> 0
                }
                pts
            }.coerceAtLeast(10)
            val realMinutes = (elapsedSec / 60).coerceAtLeast(1)
            val recent = dao.getRecentActivity(localUserId).firstOrNull { it.activityDate == today }
            val newXp = (recent?.xpEarned ?: 0) + totalXpEarned
            dao.upsertDailyActivity(
                DailyActivityEntity(
                    userId = localUserId,
                    activityDate = today,
                    minutesLearned = (recent?.minutesLearned ?: 0) + realMinutes,
                    wordsReviewed = recent?.wordsReviewed ?: 0,
                    wordsLearned = recent?.wordsLearned ?: 0,
                    xpEarned = newXp,
                    goalCompleted = newXp >= 50
                )
            )
            dao.insertXpTransaction(
                XpTransactionEntity(
                    id = UUID.randomUUID().toString(),
                    userId = localUserId,
                    amount = totalXpEarned,
                    reason = "mock_${mode.code}_completed",
                    idempotencyKey = "xp-mock-$sessionId",
                    createdAt = now
                )
            )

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

            dao.upsertMockSession(completed)
            dao.enqueueSync(
                SyncQueueEntity(
                    eventType = "MOCK_SESSION_COMPLETED",
                    payloadJson = JSONObject()
                        .put("session_id", sessionId)
                        .put("mode", mode.code)
                        .put("listening", score.listeningScore)
                        .put("reading", score.readingScore)
                        .put("total", score.totalScore)
                        .toString(),
                    idempotencyKey = "sync-mock-$sessionId",
                    createdAt = now
                )
            )
        }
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
        return combine(
            dao.observeToeicAttempts(localUserId),
            dao.observeProfile(localUserId),
            dao.observeAllVocabulary(localUserId),
            dao.observeMistakes(localUserId)
        ) { attempts, profile, allVocab, mistakes ->
            val now = System.currentTimeMillis()
            val dueVocabCount = allVocab.count { it.dueAt <= now }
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
                dueVocabCount = dueVocabCount,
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
                    payloadJson = JSONObject()
                        .put("lesson_id", lessonId)
                        .put("score", score)
                        .put("completed_at", now)
                        .toString(),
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
        val todayDate = LocalDate.now()
        val today = todayDate.toString()
        return combine(
            dao.observeAllVocabulary(localUserId),
            dao.observeDailyActivity(localUserId, today)
        ) { allVocab, todayActivity ->
            val now = System.currentTimeMillis()
            val dueCount = allVocab.count { it.dueAt <= now }
            val recentList = dao.getRecentActivity(localUserId)
            val activeDates = recentList.filter { it.xpEarned > 0 }.map { it.activityDate }.toSet()
            var streak = 0
            var cursor = if (today in activeDates) todayDate else todayDate.minusDays(1)
            while (cursor.toString() in activeDates) {
                streak++
                cursor = cursor.minusDays(1)
            }
            DailySummary(
                dueCount = dueCount,
                newWordsTarget = 10,
                streakDays = streak,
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
                    payloadJson = JSONObject()
                        .put("word_id", wordId)
                        .put("rating", rating.value)
                        .put("stability", updated.stability)
                        .put("difficulty", updated.difficulty)
                        .put("reviewed_at", now)
                        .toString(),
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
