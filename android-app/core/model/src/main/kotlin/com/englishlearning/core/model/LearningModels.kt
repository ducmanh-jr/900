package com.englishlearning.core.model

enum class FsrsRating(val value: Int) {
    AGAIN(1),
    HARD(2),
    GOOD(3),
    EASY(4)
}

enum class CardState(val value: Int) {
    NEW(0),
    LEARNING(1),
    REVIEW(2),
    RELEARNING(3)
}

data class FsrsCard(
    val wordId: String,
    val stability: Double = 0.0,
    val difficulty: Double = 0.0,
    val elapsedDays: Int = 0,
    val scheduledDays: Int = 0,
    val reps: Int = 0,
    val lapses: Int = 0,
    val state: CardState = CardState.NEW,
    val lastReviewEpochMs: Long? = null,
    val dueEpochMs: Long = 0L
)

data class WordItem(
    val id: String,
    val lemma: String,
    val pos: String,
    val cefrLevel: String,
    val ipaUs: String,
    val ipaUk: String,
    val viMeaning: String,
    val enMeaning: String,
    val exampleEn: String,
    val exampleVi: String,
    val topicTags: List<String>,
    val imagePath: String = ""
)

data class LessonSummary(
    val id: String,
    val topicId: String,
    val title: String,
    val level: String,
    val estimatedMinutes: Int,
    val completed: Boolean = false
)

data class ExerciseItem(
    val id: String,
    val lessonId: String,
    val type: String,
    val question: String,
    val audioText: String?,
    val options: List<String>,
    val correctIndex: Int,
    val acceptedAnswers: List<String>
)

data class DailySummary(
    val dueCount: Int,
    val newWordsTarget: Int,
    val streakDays: Int,
    val todayXp: Int,
    val dailyGoalXp: Int = 50,
    val aiTutorRemaining: Int = 5,
    val aiExplainRemaining: Int = 3
)

data class WeaknessItem(
    val category: String,
    val score: Int,
    val recommendation: String
)

// ==========================================
// TOEIC 990 PERSONALIZED LEARNING MODELS
// ==========================================

enum class ToeicPart(
    val code: String,
    val titleVi: String,
    val titleEn: String,
    val isListening: Boolean,
    val officialCount: Int,
    val targetSecondsPerQuestion: Int
) {
    PART_1("1", "Part 1 · Mô tả hình ảnh", "Photographs", true, 6, 18),
    PART_2("2", "Part 2 · Hỏi & Đáp", "Question-Response", true, 25, 15),
    PART_3("3", "Part 3 · Hội thoại", "Conversations", true, 39, 26),
    PART_4("4", "Part 4 · Bài nói ngắn", "Short Talks", true, 30, 26),
    PART_5("5", "Part 5 · Hoàn thành câu", "Incomplete Sentences", false, 30, 25),
    PART_6("6", "Part 6 · Hoàn thành đoạn văn", "Text Completion", false, 16, 35),
    PART_7("7", "Part 7 · Đọc hiểu", "Reading Comprehension", false, 54, 65);

    companion object {
        fun fromCode(code: String): ToeicPart =
            entries.firstOrNull { it.code == code.trim() } ?: PART_5
    }
}

enum class RoadmapStage(
    val id: String,
    val labelVi: String,
    val scoreRange: String,
    val summary: String,
    val graduationCriteria: String
) {
    FOUNDATION(
        id = "foundation",
        labelVi = "Giai đoạn 1 · Foundation",
        scoreRange = "0–550 TOEIC",
        summary = "Xây nền tảng từ vựng 8 chủ đề công việc, ngữ pháp cốt lõi và nhận diện âm thanh Part 1–2.",
        graduationCriteria = "Hoàn thành Diagnostic Test và đạt ≥70% câu mức 400."
    ),
    INTERMEDIATE(
        id = "intermediate",
        labelVi = "Giai đoạn 2 · Intermediate",
        scoreRange = "550–650 TOEIC",
        summary = "Làm chủ đủ 7 Part, luyện kỹ năng Paraphrasing và phản xạ hội thoại công sở.",
        graduationCriteria = "Đạt ≥70% ở cả Listening và Reading trên các câu mức 400–600."
    ),
    ADVANCED(
        id = "advanced",
        labelVi = "Giai đoạn 3 · Advanced",
        scoreRange = "650–800 TOEIC",
        summary = "Xử lý hội thoại nhiều người, ý định người nói, Part 7 đa đoạn, câu đảo ngữ & bẫy suy luận.",
        graduationCriteria = "Độ chính xác chung ≥78%, Part 7 ≥72% và đạt tốc độ mục tiêu."
    ),
    MASTERY(
        id = "mastery",
        labelVi = "Giai đoạn 4 · Mastery",
        scoreRange = "800–900+ TOEIC",
        summary = "Luyện đề 200 câu, phân tích 6 nguyên nhân sai, ôn FSRS hằng ngày và tối ưu tốc độ.",
        graduationCriteria = "Điểm ước tính ổn định ≥900/990 (Listening ~460 + Reading ~440)."
    )
}

enum class ToeicTopic(
    val tag: String,
    val labelVi: String,
    val description: String
) {
    ALL("all", "Tất cả", "Toàn bộ từ vựng"),
    OFFICE("toeic_office", "Office", "Văn phòng, thiết bị, nhân sự"),
    BUSINESS("toeic_business", "Business", "Kinh doanh, giao dịch, hợp đồng"),
    TRAVEL("toeic_travel", "Travel", "Du lịch, khách sạn, phương tiện"),
    FINANCE("toeic_finance", "Finance", "Ngân hàng, ngân sách, thanh toán"),
    EMPLOYMENT("toeic_employment", "Employment", "Tuyển dụng, đào tạo, nhân sự"),
    MARKETING("toeic_marketing", "Marketing", "Quảng cáo, chiến dịch, sản phẩm"),
    PURCHASING("toeic_purchasing", "Purchasing", "Mua sắm, đơn hàng, nhà cung cấp"),
    LOGISTICS("toeic_logistics", "Logistics", "Vận chuyển, kho hàng, giao nhận")
}

enum class ErrorCategory(
    val code: String,
    val labelVi: String,
    val adviceVi: String
) {
    VOCABULARY("VOCABULARY", "Thiếu từ vựng", "Lưu từ khóa vào FSRS và ôn lại theo lịch nhắc."),
    GRAMMAR("GRAMMAR", "Lỗi ngữ pháp", "Xem lại Grammar Hub (từ loại, thì, đảo ngữ, phân từ)."),
    LISTENING_SOUND("LISTENING_SOUND", "Nghe chưa ra âm", "Nghe lại từng câu tốc độ 0.85x và luyện Shadowing."),
    PARAPHRASING("PARAPHRASING", "Chưa nhận ra Paraphrase", "Ôn cặp diễn đạt tương đương trong Paraphrasing Studio."),
    DISTRACTOR("DISTRACTOR", "Bị đáp án gây nhiễu", "Loại trừ các phương án lặp từ hoặc sai chủ thể/thời gian."),
    TIME_PRESSURE("TIME_PRESSURE", "Thiếu thời gian", "Luyện Speed Drill giới hạn giây cho mỗi câu Part 5/7.")
}

data class ToeicQuestion(
    val id: String,
    val part: ToeicPart,
    val difficulty: String,
    val groupId: String,
    val skillTag: String,
    val literacySkill: String,
    val prompt: String,
    val passage: String,
    val audioText: String,
    val imageAsset: String,
    val options: List<String>,
    val correctIndex: Int,
    val evidence: String,
    val evidenceLocation: String,
    val explanationVi: String,
    val tacticHint: String,
    val tags: List<String>
)

data class ParaphrasePair(
    val id: String,
    val termA: String,
    val termB: String,
    val viMeaning: String,
    val partFocus: String,
    val exampleA: String,
    val exampleB: String
)

data class GrammarGuide(
    val id: String,
    val title: String,
    val level: String,
    val parts: String,
    val summary: String,
    val formula: String,
    val exampleEn: String,
    val exampleVi: String,
    val pitfall: String,
    val tags: List<String>
)

data class ToeicCollocation(
    val id: String,
    val phrase: String,
    val viMeaning: String,
    val category: String,
    val pattern: String,
    val parts: String,
    val exampleEn: String
)

data class TacticalCard(
    val id: String,
    val category: String,
    val title: String,
    val ruleVi: String,
    val exampleEn: String
)

data class ToeicAttemptRecord(
    val questionId: String,
    val part: ToeicPart,
    val difficulty: String,
    val skillTag: String,
    val selectedAnswer: Int,
    val isCorrect: Boolean,
    val timeSpentMs: Long,
    val errorCategory: ErrorCategory?,
    val attemptedAtMs: Long
)

data class PartPerformance(
    val part: ToeicPart,
    val totalAttempts: Int,
    val correctCount: Int,
    val accuracyPercent: Int,
    val avgTimeSec: Int,
    val isSlowTrap: Boolean
)

data class EstimatedToeicScore(
    val listeningScore: Int,
    val readingScore: Int,
    val totalScore: Int,
    val targetScore: Int = 900,
    val stage: RoadmapStage,
    val partPerformances: List<PartPerformance>
)

enum class MissionAction {
    DIAGNOSTIC_TEST,
    VOCAB_FSRS_REVIEW,
    PARAPHRASE_DRILL,
    PART_PRACTICE,
    MISTAKE_DRILL,
    SPEED_DRILL,
    MOCK_TEST
}

data class StudyMission(
    val id: String,
    val title: String,
    val detail: String,
    val ctaLabel: String,
    val priorityTag: String,
    val action: MissionAction,
    val targetPart: ToeicPart? = null
)

data class AdaptiveDashboard(
    val estimatedScore: EstimatedToeicScore,
    val diagnosticCompleted: Boolean,
    val dueVocabCount: Int,
    val unresolvedMistakesCount: Int,
    val topErrorCategory: ErrorCategory?,
    val errorBreakdown: Map<ErrorCategory, Int>,
    val missions: List<StudyMission>,
    val recommendationHeadline: String
)

enum class MockTestMode(
    val code: String,
    val titleVi: String,
    val questionCount: Int,
    val durationSeconds: Int
) {
    DIAGNOSTIC_28("diagnostic_28", "Diagnostic Test (28 câu)", 28, 20 * 60),
    MINI_READING_50("mini_reading_50", "Mini Reading Test (50 câu)", 50, 38 * 60),
    FULL_MOCK_200("full_mock_200", "Full TOEIC Mock (200 câu)", 200, 120 * 60)
}

data class MockTestSessionRecord(
    val id: String,
    val mode: MockTestMode,
    val status: String,
    val questionIds: List<String>,
    val answers: Map<String, Int>,
    val currentIndex: Int,
    val timeRemainingSec: Int,
    val estimatedListening: Int,
    val estimatedReading: Int,
    val estimatedTotal: Int,
    val startedAtMs: Long,
    val completedAtMs: Long?
)

data class MistakeRecord(
    val question: ToeicQuestion,
    val lastSelectedAnswer: Int,
    val errorCategory: ErrorCategory,
    val wrongCount: Int,
    val resolved: Boolean,
    val updatedAtMs: Long
)
