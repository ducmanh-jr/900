package com.englishlearning.core.database

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "user_vocabulary",
    indices = [Index(value = ["userId", "contentWordId"], unique = true), Index(value = ["dueAt"])]
)
data class UserVocabularyEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val contentWordId: String,
    val stability: Double,
    val difficulty: Double,
    val elapsedDays: Int,
    val scheduledDays: Int,
    val reps: Int,
    val lapses: Int,
    val state: Int,
    val lastReviewAt: Long?,
    val dueAt: Long,
    val schedulerVersion: String,
    val updatedAt: Long
)

@Entity(tableName = "review_logs")
data class ReviewLogEntity(
    @PrimaryKey val id: String,
    val userVocabularyId: String,
    val rating: Int,
    val reviewedAt: Long,
    val elapsedDays: Int,
    val scheduledDays: Int,
    val schedulerVersion: String,
    val deviceId: String,
    val syncStatus: String = "PENDING"
)

@Entity(
    tableName = "lesson_progress",
    indices = [Index(value = ["userId", "lessonId"], unique = true)]
)
data class LessonProgressEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val lessonId: String,
    val status: String,
    val score: Int,
    val completedAt: Long?,
    val updatedAt: Long
)

@Entity(tableName = "daily_activity", primaryKeys = ["userId", "activityDate"])
data class DailyActivityEntity(
    val userId: String,
    val activityDate: String,
    val minutesLearned: Int,
    val wordsReviewed: Int,
    val wordsLearned: Int,
    val xpEarned: Int,
    val goalCompleted: Boolean
)

@Entity(tableName = "xp_transactions")
data class XpTransactionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val amount: Int,
    val reason: String,
    val idempotencyKey: String,
    val createdAt: Long
)

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey(autoGenerate = true) val seq: Long = 0,
    val eventType: String,
    val payloadJson: String,
    val idempotencyKey: String,
    val createdAt: Long,
    val retryCount: Int = 0
)

@Entity(tableName = "toeic_profile")
data class ToeicProfileEntity(
    @PrimaryKey val userId: String,
    val targetScore: Int = 900,
    val diagnosticCompleted: Boolean = false,
    val currentStage: String = "foundation",
    val updatedAt: Long = 0L
)

@Entity(
    tableName = "toeic_attempts",
    indices = [Index(value = ["userId", "part"]), Index(value = ["attemptedAt"])]
)
data class ToeicAttemptEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val questionId: String,
    val part: String,
    val difficulty: String,
    val skillTag: String,
    val selectedAnswer: Int,
    val isCorrect: Boolean,
    val timeSpentMs: Long,
    val errorCategory: String?,
    val sessionId: String,
    val sessionMode: String,
    val attemptedAt: Long
)

@Entity(
    tableName = "mistake_entries",
    indices = [Index(value = ["userId", "questionId"], unique = true)]
)
data class MistakeEntryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val questionId: String,
    val part: String,
    val skillTag: String,
    val lastSelectedAnswer: Int,
    val errorCategory: String,
    val wrongCount: Int,
    val resolved: Boolean,
    val updatedAt: Long
)

@Entity(tableName = "mock_sessions")
data class MockSessionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val mode: String,
    val status: String,
    val questionIdsJson: String,
    val answersJson: String,
    val currentIndex: Int,
    val timeRemainingSec: Int,
    val estimatedListening: Int,
    val estimatedReading: Int,
    val estimatedTotal: Int,
    val startedAt: Long,
    val completedAt: Long?
)

@Dao
interface UserLearningDao {
    @Query("SELECT * FROM user_vocabulary WHERE userId = :userId AND dueAt <= :nowEpochMs ORDER BY dueAt ASC")
    fun observeDueVocabulary(userId: String, nowEpochMs: Long): Flow<List<UserVocabularyEntity>>

    @Query("SELECT * FROM user_vocabulary WHERE userId = :userId AND contentWordId = :wordId LIMIT 1")
    suspend fun getVocabulary(userId: String, wordId: String): UserVocabularyEntity?

    @Query("SELECT * FROM user_vocabulary WHERE userId = :userId")
    suspend fun getAllVocabulary(userId: String): List<UserVocabularyEntity>

    @Query("SELECT * FROM user_vocabulary WHERE userId = :userId ORDER BY dueAt ASC")
    fun observeAllVocabulary(userId: String): Flow<List<UserVocabularyEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVocabulary(entity: UserVocabularyEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertReviewLog(entity: ReviewLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLessonProgress(entity: LessonProgressEntity)

    @Query("SELECT * FROM lesson_progress WHERE userId = :userId")
    fun observeLessonProgress(userId: String): Flow<List<LessonProgressEntity>>

    @Query("SELECT * FROM lesson_progress WHERE userId = :userId")
    suspend fun getAllLessonProgress(userId: String): List<LessonProgressEntity>

    @Query("SELECT * FROM daily_activity WHERE userId = :userId AND activityDate = :date LIMIT 1")
    fun observeDailyActivity(userId: String, date: String): Flow<DailyActivityEntity?>

    @Query("SELECT * FROM daily_activity WHERE userId = :userId ORDER BY activityDate DESC LIMIT 14")
    fun observeRecentActivity(userId: String): Flow<List<DailyActivityEntity>>

    @Query("SELECT * FROM daily_activity WHERE userId = :userId ORDER BY activityDate DESC LIMIT 30")
    suspend fun getRecentActivity(userId: String): List<DailyActivityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyActivity(entity: DailyActivityEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertXpTransaction(entity: XpTransactionEntity)

    @Insert
    suspend fun enqueueSync(event: SyncQueueEntity)

    @Query("SELECT COUNT(*) FROM sync_queue")
    fun observePendingSyncCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sync_queue")
    suspend fun observePendingSyncCountOnce(): Int

    @Query("DELETE FROM sync_queue")
    suspend fun clearSyncQueue()

    // TOEIC 990 Queries
    @Query("SELECT * FROM toeic_profile WHERE userId = :userId LIMIT 1")
    fun observeProfile(userId: String): Flow<ToeicProfileEntity?>

    @Query("SELECT * FROM toeic_profile WHERE userId = :userId LIMIT 1")
    suspend fun getProfile(userId: String): ToeicProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: ToeicProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertToeicAttempt(attempt: ToeicAttemptEntity)

    @Query("SELECT * FROM toeic_attempts WHERE userId = :userId ORDER BY attemptedAt DESC")
    fun observeToeicAttempts(userId: String): Flow<List<ToeicAttemptEntity>>

    @Query("SELECT * FROM toeic_attempts WHERE userId = :userId ORDER BY attemptedAt DESC")
    suspend fun getToeicAttempts(userId: String): List<ToeicAttemptEntity>

    @Query("SELECT * FROM mistake_entries WHERE userId = :userId AND questionId = :questionId LIMIT 1")
    suspend fun getMistake(userId: String, questionId: String): MistakeEntryEntity?

    @Query("SELECT * FROM mistake_entries WHERE userId = :userId ORDER BY resolved ASC, updatedAt DESC")
    fun observeMistakes(userId: String): Flow<List<MistakeEntryEntity>>

    @Query("SELECT * FROM mistake_entries WHERE userId = :userId")
    suspend fun getAllMistakes(userId: String): List<MistakeEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMistake(entry: MistakeEntryEntity)

    @Query("SELECT * FROM mock_sessions WHERE userId = :userId")
    suspend fun getAllMockSessions(userId: String): List<MockSessionEntity>

    @Query("SELECT * FROM mock_sessions WHERE userId = :userId AND status = 'in_progress' ORDER BY startedAt DESC LIMIT 1")
    fun observeActiveMockSession(userId: String): Flow<MockSessionEntity?>

    @Query("SELECT * FROM mock_sessions WHERE userId = :userId AND status = 'completed' ORDER BY completedAt DESC LIMIT 20")
    fun observeCompletedMockSessions(userId: String): Flow<List<MockSessionEntity>>

    @Query("SELECT * FROM mock_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getMockSession(sessionId: String): MockSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMockSession(session: MockSessionEntity)
}

@Database(
    entities = [
        UserVocabularyEntity::class,
        ReviewLogEntity::class,
        LessonProgressEntity::class,
        DailyActivityEntity::class,
        XpTransactionEntity::class,
        SyncQueueEntity::class,
        ToeicProfileEntity::class,
        ToeicAttemptEntity::class,
        MistakeEntryEntity::class,
        MockSessionEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class UserDatabase : RoomDatabase() {
    abstract fun learningDao(): UserLearningDao
}
