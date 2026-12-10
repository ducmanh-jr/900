package com.englishlearning.core.adaptive

import com.englishlearning.core.model.MockTestMode
import com.englishlearning.core.model.ToeicPart
import com.englishlearning.core.model.ToeicQuestion
import kotlin.math.abs
import kotlin.random.Random

/**
 * Stratified TOEIC Exam Builder.
 * - Full 200-question TOEIC Mock Test (P1:6, P2:25, P3:39, P4:30, P5:30, P6:16, P7:54)
 *   keeping grouped Part 3/4/6/7 passages intact, balancing difficulty strata, and avoiding recent items.
 * - 28-question Diagnostic Test preserving group integrity for Part 3/4/6/7:
 *   P1:4, P2:4, P3:3 (1 group), P4:3 (1 group), P5:6, P6:4 (1 group), P7:4 (1 group or 2x2) = 28.
 * - 50-question Mini Reading Test (P5:16, P6:12, P7:22).
 */
object MockExamBuilder {

    private data class QuestionUnit(
        val groupId: String,
        val questions: List<ToeicQuestion>
    ) {
        val size: Int get() = questions.size
        val part: ToeicPart get() = questions.first().part
        val primarySkill: String get() = questions.first().skillTag
        val avgDiffScore: Double
            get() = questions.map {
                when (it.difficulty.trim()) {
                    "800" -> 800.0
                    "600" -> 600.0
                    else -> 400.0
                }
            }.average()
    }

    private val fullBlueprint: Map<ToeicPart, Int> = mapOf(
        ToeicPart.PART_1 to 6,
        ToeicPart.PART_2 to 25,
        ToeicPart.PART_3 to 39,
        ToeicPart.PART_4 to 30,
        ToeicPart.PART_5 to 30,
        ToeicPart.PART_6 to 16,
        ToeicPart.PART_7 to 54
    )

    private val miniReadingBlueprint: Map<ToeicPart, Int> = mapOf(
        ToeicPart.PART_5 to 16,
        ToeicPart.PART_6 to 12,
        ToeicPart.PART_7 to 22
    )

    private val diagnosticBlueprint: Map<ToeicPart, Int> = mapOf(
        ToeicPart.PART_1 to 4,
        ToeicPart.PART_2 to 4,
        ToeicPart.PART_3 to 3,
        ToeicPart.PART_4 to 3,
        ToeicPart.PART_5 to 6,
        ToeicPart.PART_6 to 4,
        ToeicPart.PART_7 to 4
    )

    fun buildExam(
        bank: List<ToeicQuestion>,
        mode: MockTestMode,
        recentQuestionIds: Set<String> = emptySet(),
        random: Random = Random.Default
    ): List<ToeicQuestion> = when (mode) {
        MockTestMode.DIAGNOSTIC_28 -> buildFromBlueprint(bank, diagnosticBlueprint, recentQuestionIds, random)
        MockTestMode.MINI_READING_50 -> buildFromBlueprint(bank, miniReadingBlueprint, recentQuestionIds, random)
        MockTestMode.FULL_MOCK_200 -> buildFromBlueprint(bank, fullBlueprint, recentQuestionIds, random)
    }

    private fun buildFromBlueprint(
        bank: List<ToeicQuestion>,
        blueprint: Map<ToeicPart, Int>,
        recentIds: Set<String>,
        random: Random
    ): List<ToeicQuestion> {
        val selected = mutableListOf<ToeicQuestion>()
        for ((part, targetCount) in blueprint) {
            val units = bank
                .filter { it.part == part }
                .groupBy { it.groupId.ifBlank { it.id } }
                .map { (gid, qs) -> QuestionUnit(gid, qs.sortedBy { it.id }) }

            val chosenUnits = selectBalancedUnits(units, targetCount, recentIds, random)
            if (chosenUnits != null) {
                selected += interleaveUnits(chosenUnits).flatMap { it.questions }
            } else {
                // Fallback without splitting grouped passages whenever possible
                val orderedUnits = units.sortedBy { u -> u.questions.count { it.id in recentIds } }
                val acc = mutableListOf<ToeicQuestion>()
                for (u in orderedUnits) {
                    if (acc.size + u.size <= targetCount) acc += u.questions
                    if (acc.size == targetCount) break
                }
                if (acc.size < targetCount) {
                    val usedIds = acc.map { it.id }.toSet()
                    acc += bank
                        .filter { it.part == part && it.id !in usedIds }
                        .shuffled(random)
                        .take(targetCount - acc.size)
                }
                selected += acc
            }
        }
        return selected
    }

    /**
     * Generates candidate exact-sum subsets across shuffled unit orders and picks the candidate
     * with the lowest recent overlap, closest mean difficulty to ~620, and widest skill diversity.
     */
    private fun selectBalancedUnits(
        units: List<QuestionUnit>,
        targetCount: Int,
        recentIds: Set<String>,
        random: Random
    ): List<QuestionUnit>? {
        var bestCandidate: List<QuestionUnit>? = null
        var bestPenalty = Double.MAX_VALUE

        repeat(45) { attempt ->
            val ordered = units
                .shuffled(random)
                .map { unit ->
                    val recentRatio = unit.questions.count { it.id in recentIds }.toDouble() / unit.size
                    val jitter = if (attempt > 0) random.nextDouble(0.0, 0.25) else 0.0
                    unit to (recentRatio + jitter)
                }
                .sortedBy { it.second }
                .map { it.first }
            val dp = HashMap<Int, List<QuestionUnit>>()
            dp[0] = emptyList()
            for (unit in ordered) {
                val currentSums = dp.keys.sortedDescending()
                for (sum in currentSums) {
                    val next = sum + unit.size
                    if (next <= targetCount && !dp.containsKey(next)) {
                        dp[next] = dp.getValue(sum) + unit
                    }
                }
                val match = dp[targetCount]
                if (match != null) {
                    val flat = match.flatMap { it.questions }
                    val recentHits = flat.count { it.id in recentIds }.toDouble()
                    val meanDiff = match.map { it.avgDiffScore }.average()
                    val diffPenalty = abs(meanDiff - 620.0) / 200.0
                    val uniqueSkills = match.map { it.primarySkill }.toSet().size.toDouble()
                    val repetitionPenalty = (match.size - uniqueSkills) * 0.2
                    val penalty = recentHits * 3.0 + diffPenalty + repetitionPenalty
                    if (penalty < bestPenalty) {
                        bestPenalty = penalty
                        bestCandidate = match
                    }
                    break
                }
            }
        }
        return bestCandidate
    }

    /**
     * Spreads units with identical skill tags apart so consecutive questions feel varied.
     */
    private fun interleaveUnits(units: List<QuestionUnit>): List<QuestionUnit> {
        if (units.size <= 2) return units
        val remaining = units.toMutableList()
        val arranged = mutableListOf<QuestionUnit>()
        var lastSkill: String? = null
        while (remaining.isNotEmpty()) {
            val idx = remaining.indexOfFirst { it.primarySkill != lastSkill }
            val chosen = if (idx >= 0) remaining.removeAt(idx) else remaining.removeAt(0)
            arranged += chosen
            lastSkill = chosen.primarySkill
        }
        return arranged
    }
}
