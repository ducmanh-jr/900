package com.englishlearning.core.adaptive

import com.englishlearning.core.model.EstimatedToeicScore
import com.englishlearning.core.model.PartPerformance
import com.englishlearning.core.model.RoadmapStage
import com.englishlearning.core.model.ToeicAttemptRecord
import com.englishlearning.core.model.ToeicPart
import kotlin.math.roundToInt

/**
 * Estimates practice TOEIC Listening (5-495), Reading (5-495), and Total (10-990)
 * from difficulty-weighted accuracy and response time across Parts 1-7.
 * Note: Official ETS TOEIC scores use statistical equating; this is an internal practice estimator.
 */
object ToeicScoreEstimator {

    private fun difficultyWeight(difficulty: String): Double = when (difficulty.trim()) {
        "800" -> 1.35
        "600" -> 1.15
        else -> 1.0
    }

    private fun roundToNearest5(raw: Double, minScore: Int = 5, maxScore: Int = 495): Int {
        val clamped = raw.coerceIn(minScore.toDouble(), maxScore.toDouble())
        return ((clamped / 5.0).roundToInt() * 5).coerceIn(minScore, maxScore)
    }

    fun estimate(
        attempts: List<ToeicAttemptRecord>,
        targetScore: Int = 900
    ): EstimatedToeicScore {
        val byPart = attempts.groupBy { it.part }
        val partPerformances = ToeicPart.entries.map { part ->
            val list = byPart[part].orEmpty()
            val total = list.size
            val correct = list.count { it.isCorrect }
            val accuracy = if (total == 0) 0 else ((correct * 100.0) / total).roundToInt()
            val avgTimeSec = if (total == 0) 0 else (list.sumOf { it.timeSpentMs } / total / 1000L).toInt()
            val isSlowTrap = total >= 3 && accuracy >= 75 && avgTimeSec > (part.targetSecondsPerQuestion * 1.25)
            PartPerformance(
                part = part,
                totalAttempts = total,
                correctCount = correct,
                accuracyPercent = accuracy,
                avgTimeSec = avgTimeSec,
                isSlowTrap = isSlowTrap
            )
        }

        val listeningAttempts = attempts.filter { it.part.isListening }
        val readingAttempts = attempts.filter { !it.part.isListening }

        val listeningScore = computeSectionScore(listeningAttempts)
        val readingScore = computeSectionScore(readingAttempts)
        val totalScore = listeningScore + readingScore

        val stage = resolveStage(attempts, partPerformances, totalScore)

        return EstimatedToeicScore(
            listeningScore = listeningScore,
            readingScore = readingScore,
            totalScore = totalScore,
            targetScore = targetScore,
            stage = stage,
            partPerformances = partPerformances
        )
    }

    private fun computeSectionScore(sectionAttempts: List<ToeicAttemptRecord>): Int {
        if (sectionAttempts.isEmpty()) return 200
        var weightedEarned = 0.0
        var weightedMax = 0.0
        for (attempt in sectionAttempts) {
            val w = difficultyWeight(attempt.difficulty)
            weightedMax += w
            if (attempt.isCorrect) {
                val targetMs = attempt.part.targetSecondsPerQuestion * 1000L
                val speedFactor = if (attempt.timeSpentMs > targetMs * 1.6) 0.90 else 1.0
                weightedEarned += w * speedFactor
            }
        }
        val ratio = if (weightedMax <= 0.0) 0.4 else (weightedEarned / weightedMax).coerceIn(0.0, 1.0)
        // Smooth practice projection onto 5..495
        val raw = 50.0 + ratio * 445.0
        return roundToNearest5(raw)
    }

    private fun resolveStage(
        attempts: List<ToeicAttemptRecord>,
        partStats: List<PartPerformance>,
        totalScore: Int
    ): RoadmapStage {
        if (attempts.size < 14) return RoadmapStage.FOUNDATION

        val part7Stat = partStats.firstOrNull { it.part == ToeicPart.PART_7 }
        val hasStrongPart7 = (part7Stat?.totalAttempts ?: 0) >= 4 && (part7Stat?.accuracyPercent ?: 0) >= 72
        val slowTraps = partStats.count { it.isSlowTrap }

        return when {
            totalScore >= 820 && hasStrongPart7 && slowTraps <= 1 -> RoadmapStage.MASTERY
            totalScore >= 670 -> RoadmapStage.ADVANCED
            totalScore >= 530 -> RoadmapStage.INTERMEDIATE
            else -> RoadmapStage.FOUNDATION
        }
    }
}
