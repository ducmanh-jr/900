package com.englishlearning.core.adaptive

import com.englishlearning.core.model.AdaptiveDashboard
import com.englishlearning.core.model.ErrorCategory
import com.englishlearning.core.model.MissionAction
import com.englishlearning.core.model.RoadmapStage
import com.englishlearning.core.model.StudyMission
import com.englishlearning.core.model.ToeicAttemptRecord
import com.englishlearning.core.model.ToeicPart

/**
 * Computes personalized TOEIC 900 study plans from attempts, response speed,
 * FSRS due vocabulary, and 6-category mistake history.
 */
object AdaptiveStudyPlanner {

    fun buildDashboard(
        attempts: List<ToeicAttemptRecord>,
        diagnosticCompleted: Boolean,
        dueVocabCount: Int,
        unresolvedMistakesCount: Int,
        targetScore: Int = 900
    ): AdaptiveDashboard {
        val score = ToeicScoreEstimator.estimate(attempts, targetScore)

        val errorCounts = ErrorCategory.entries.associateWith { cat ->
            attempts.count { !it.isCorrect && it.errorCategory == cat }
        }.filterValues { it > 0 }
        val topError = errorCounts.maxByOrNull { it.value }?.key

        val missions = mutableListOf<StudyMission>()

        if (!diagnosticCompleted) {
            missions += StudyMission(
                id = "mission_diagnostic",
                title = "Làm Diagnostic Test (28 câu)",
                detail = "Đánh giá nhanh năng lực cả 7 Part để hệ thống thiết lập lộ trình đạt 900.",
                ctaLabel = "Bắt đầu đánh giá",
                priorityTag = "Ưu tiên số 1",
                action = MissionAction.DIAGNOSTIC_TEST
            )
        }

        if (dueVocabCount > 0) {
            missions += StudyMission(
                id = "mission_fsrs",
                title = "Ôn $dueVocabCount từ vựng đến hạn (FSRS)",
                detail = "Giữ trí nhớ dài hạn cho từ vựng công sở & TOEIC trước khi học bài mới.",
                ctaLabel = "Ôn Flashcard",
                priorityTag = "Hằng ngày",
                action = MissionAction.VOCAB_FSRS_REVIEW
            )
        }

        // Find weakest part with at least 2 attempts
        val practicedParts = score.partPerformances.filter { it.totalAttempts >= 2 }
        val weakestPart = practicedParts.minWithOrNull(
            compareBy<com.englishlearning.core.model.PartPerformance> { it.accuracyPercent }
                .thenByDescending { it.totalAttempts }
        )

        if (weakestPart != null && weakestPart.accuracyPercent < 80) {
            missions += StudyMission(
                id = "mission_weak_part_${weakestPart.part.code}",
                title = "Khắc phục ${weakestPart.part.titleVi}",
                detail = "Độ chính xác hiện tại ${weakestPart.accuracyPercent}% (${weakestPart.correctCount}/${weakestPart.totalAttempts}). Luyện 10 câu tập trung.",
                ctaLabel = "Luyện ngay",
                priorityTag = "Điểm yếu",
                action = MissionAction.PART_PRACTICE,
                targetPart = weakestPart.part
            )
        }

        // Detect accurate-but-slow trap (e.g. >75% accuracy but too slow)
        val slowTrapPart = score.partPerformances.firstOrNull { it.isSlowTrap }
        if (slowTrapPart != null) {
            missions += StudyMission(
                id = "mission_speed_${slowTrapPart.part.code}",
                title = "Tăng tốc độ ${slowTrapPart.part.titleVi}",
                detail = "Độ chính xác ${slowTrapPart.accuracyPercent}% tốt nhưng trung bình ${slowTrapPart.avgTimeSec}s/câu (mục tiêu ≤${slowTrapPart.part.targetSecondsPerQuestion}s).",
                ctaLabel = "Speed Drill",
                priorityTag = "Tốc độ",
                action = MissionAction.SPEED_DRILL,
                targetPart = slowTrapPart.part
            )
        }

        if (unresolvedMistakesCount >= 3) {
            val causeHint = topError?.labelVi ?: "các lỗi thường gặp"
            missions += StudyMission(
                id = "mission_mistakes",
                title = "Xử lý $unresolvedMistakesCount câu trong Sổ lỗi",
                detail = "Nguyên nhân phổ biến nhất: $causeHint. Luyện lại câu sai và bài tập tương tự.",
                ctaLabel = "Mở Sổ lỗi",
                priorityTag = "Sửa lỗi",
                action = MissionAction.MISTAKE_DRILL
            )
        }

        if (score.stage == RoadmapStage.INTERMEDIATE || score.stage == RoadmapStage.ADVANCED) {
            missions += StudyMission(
                id = "mission_paraphrase",
                title = "Luyện Paraphrasing Part 3, 4 & 7",
                detail = "Nắm vững các cặp diễn đạt tương đương giúp tránh bẫy từ khóa ở mức 650–850.",
                ctaLabel = "Học Paraphrase",
                priorityTag = "Chiến thuật",
                action = MissionAction.PARAPHRASE_DRILL
            )
        }

        if (score.stage == RoadmapStage.ADVANCED || score.stage == RoadmapStage.MASTERY || missions.size < 3) {
            missions += StudyMission(
                id = "mission_mock",
                title = "Thi thử chuẩn cấu trúc (200 câu · 120p)",
                detail = "Kiểm tra sức bền và phân bổ thời gian Listening (45p) + Reading (75p).",
                ctaLabel = "Vào phòng thi",
                priorityTag = if (score.stage == RoadmapStage.MASTERY) "Trọng tâm" else "Kiểm tra",
                action = MissionAction.MOCK_TEST
            )
        }

        val headline = when {
            !diagnosticCompleted -> "Hãy làm bài Diagnostic Test 28 câu để hệ thống đo trình độ hiện tại của bạn."
            weakestPart != null && weakestPart.accuracyPercent < 70 ->
                "Ưu tiên cải thiện ${weakestPart.part.titleVi} (${weakestPart.accuracyPercent}%) và duy trì phong độ các Part còn lại."
            slowTrapPart != null ->
                "Bạn làm khá chắc ${slowTrapPart.part.titleVi} (${slowTrapPart.accuracyPercent}%), cần đẩy nhanh tốc độ xuống ≤${slowTrapPart.part.targetSecondsPerQuestion}s/câu."
            score.totalScore >= targetScore ->
                "Phong độ đang chạm mốc ${score.totalScore}/990! Duy trì FSRS và làm Mock Test hằng tuần để giữ vững 900+."
            else ->
                "Đang ở ${score.stage.labelVi}. Tập trung luyện đều Listening + Reading và dọn Sổ lỗi hằng ngày."
        }

        return AdaptiveDashboard(
            estimatedScore = score,
            diagnosticCompleted = diagnosticCompleted,
            dueVocabCount = dueVocabCount,
            unresolvedMistakesCount = unresolvedMistakesCount,
            topErrorCategory = topError,
            errorBreakdown = errorCounts,
            missions = missions.take(5),
            recommendationHeadline = headline
        )
    }

    /**
     * Infers a likely default [ErrorCategory] when a user answers incorrectly,
     * which the user can later refine inside the Mistake Notebook.
     */
    fun inferErrorCategory(
        part: ToeicPart,
        timeSpentMs: Long,
        tags: List<String>
    ): ErrorCategory {
        val targetMs = part.targetSecondsPerQuestion * 1000L
        if (timeSpentMs > targetMs * 1.8) return ErrorCategory.TIME_PRESSURE
        return when (part) {
            ToeicPart.PART_1, ToeicPart.PART_2 -> ErrorCategory.LISTENING_SOUND
            ToeicPart.PART_3, ToeicPart.PART_4 -> {
                if ("paraphrase" in tags || "intent" in tags) ErrorCategory.PARAPHRASING
                else ErrorCategory.DISTRACTOR
            }
            ToeicPart.PART_5, ToeicPart.PART_6 -> {
                if ("vocab" in tags || "word-choice" in tags || "collocation" in tags) ErrorCategory.VOCABULARY
                else ErrorCategory.GRAMMAR
            }
            ToeicPart.PART_7 -> {
                if ("double-passage" in tags || "triple-passage" in tags || "inference" in tags) ErrorCategory.PARAPHRASING
                else ErrorCategory.DISTRACTOR
            }
        }
    }
}
