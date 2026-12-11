package com.englishlearning.core.adaptive

import com.englishlearning.core.model.EstimatedToeicScore
import com.englishlearning.core.model.PartPerformance
import com.englishlearning.core.model.RoadmapStage
import com.englishlearning.core.model.ToeicAttemptRecord
import com.englishlearning.core.model.ToeicPart
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Smart multi-factor TOEIC score estimator (0/5-495 per section, 0/10-990 total)
 * combining:
 * 1. Minimum Evidence Gate: requires >= 3 attempts in a section before projecting a score.
 * 2. IRT-inspired Difficulty Calibration & Ceiling: 800-level mastery weighs more than 400-level.
 * 3. Exponential Recency Decay + Momentum: recent attempts have higher influence.
 * 4. Part Coverage Blending: unattempted parts use a conservative prior so acing only 1 easy part
 *    cannot unrealistically inflate the full section score.
 * 5. Bayesian Sample-Size Shrinkage: small sample sizes shrink toward a realistic baseline (0.18).
 */
object ToeicScoreEstimator {

    private const val MIN_SECTION_ATTEMPTS = 3
    private const val BAYESIAN_FULL_CONFIDENCE_N = 12.0
    private const val CONSERVATIVE_PRIOR_RATIO = 0.18
    private const val UNATTEMPTED_PART_PRIOR = 0.30

    private fun difficultyWeight(difficulty: String): Double = when (difficulty.trim()) {
        "800" -> 1.50
        "600" -> 1.22
        else -> 1.0
    }

    /**
     * Prevents achieving a 495/495 projection solely from easy 400-level items.
     */
    private fun difficultyCeilingRatio(difficulty: String): Double = when (difficulty.trim()) {
        "800" -> 1.00
        "600" -> 0.86
        else -> 0.68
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

        val listeningScore = computeSectionScore(
            sectionAttempts = attempts.filter { it.part.isListening },
            sectionParts = ToeicPart.entries.filter { it.isListening }
        )
        val readingScore = computeSectionScore(
            sectionAttempts = attempts.filter { !it.part.isListening },
            sectionParts = ToeicPart.entries.filter { !it.isListening }
        )
        val totalScore = listeningScore + readingScore

        val stage = resolveStage(attempts, partPerformances, totalScore, targetScore)

        return EstimatedToeicScore(
            listeningScore = listeningScore,
            readingScore = readingScore,
            totalScore = totalScore,
            targetScore = targetScore,
            stage = stage,
            partPerformances = partPerformances
        )
    }

    private fun computeSectionScore(
        sectionAttempts: List<ToeicAttemptRecord>,
        sectionParts: List<ToeicPart>
    ): Int {
        // Require minimum evidence before projecting any score (prevents phantom 500 from 1-2 lucky guesses)
        if (sectionAttempts.size < MIN_SECTION_ATTEMPTS) return 0

        val maxTs = sectionAttempts.maxOf { it.attemptedAtMs }
        val minTs = sectionAttempts.minOf { it.attemptedAtMs }
        val spanMs = (maxTs - minTs).coerceAtLeast(1L).toDouble()

        val byPart = sectionAttempts.groupBy { it.part }
        val fullSectionShare = sectionParts.sumOf { it.officialCount }.toDouble().coerceAtLeast(1.0)

        var coveredRatioSum = 0.0
        var coveredShare = 0.0

        for (part in sectionParts) {
            val partList = byPart[part].orEmpty()
            val partShare = part.officialCount.toDouble()
            if (partList.isEmpty()) continue

            var earned = 0.0
            var maxPossible = 0.0
            for (attempt in partList) {
                val ageFactor = if (maxTs > minTs) {
                    val normAge = (maxTs - attempt.attemptedAtMs).toDouble() / spanMs
                    exp(-0.55 * normAge) // older attempts retain ~58% weight vs latest
                } else {
                    1.0
                }
                val itemWeight = difficultyWeight(attempt.difficulty) * ageFactor
                val ceiling = difficultyCeilingRatio(attempt.difficulty)
                maxPossible += itemWeight
                if (attempt.isCorrect) {
                    val targetMs = attempt.part.targetSecondsPerQuestion * 1000L
                    val speedFactor = when {
                        attempt.timeSpentMs > targetMs * 1.6 -> 0.86
                        attempt.timeSpentMs > targetMs * 1.25 -> 0.94
                        else -> 1.0
                    }
                    earned += itemWeight * ceiling * speedFactor
                }
            }
            if (maxPossible > 0.0) {
                coveredShare += partShare
                coveredRatioSum += (earned / maxPossible).coerceIn(0.0, 1.0) * partShare
            }
        }

        val coveredAvgRatio = if (coveredShare <= 0.0) 0.0 else (coveredRatioSum / coveredShare).coerceIn(0.0, 1.0)
        val unattemptedShare = (fullSectionShare - coveredShare).coerceAtLeast(0.0)
        // Blend attempted parts with a conservative prior for unattempted parts
        val unattemptedRatio = (coveredAvgRatio * 0.55).coerceAtMost(UNATTEMPTED_PART_PRIOR)
        val coverageCalibratedRatio = ((coveredRatioSum + unattemptedShare * unattemptedRatio) / fullSectionShare)
            .coerceIn(0.0, 1.0)

        // Bayesian shrinkage for small sample sizes (< 12 attempts in this section)
        val sampleConfidence = (sectionAttempts.size / BAYESIAN_FULL_CONFIDENCE_N).coerceIn(0.0, 1.0)
        val effectiveRatio = sampleConfidence * coverageCalibratedRatio +
            (1.0 - sampleConfidence) * CONSERVATIVE_PRIOR_RATIO

        val raw = 5.0 + effectiveRatio * 490.0
        return roundToNearest5(raw)
    }

    private fun resolveStage(
        attempts: List<ToeicAttemptRecord>,
        partStats: List<PartPerformance>,
        totalScore: Int,
        targetScore: Int
    ): RoadmapStage {
        if (attempts.size < 14) return RoadmapStage.FOUNDATION

        val part7Stat = partStats.firstOrNull { it.part == ToeicPart.PART_7 }
        val hasStrongPart7 = (part7Stat?.totalAttempts ?: 0) >= 4 && (part7Stat?.accuracyPercent ?: 0) >= 72
        val slowTraps = partStats.count { it.isSlowTrap }
        val masteryFloor = targetScore.coerceIn(850, 920)

        return when {
            totalScore >= masteryFloor && hasStrongPart7 && slowTraps <= 1 -> RoadmapStage.MASTERY
            totalScore >= 670 -> RoadmapStage.ADVANCED
            totalScore >= 530 -> RoadmapStage.INTERMEDIATE
            else -> RoadmapStage.FOUNDATION
        }
    }
}
