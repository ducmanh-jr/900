package com.englishlearning.core.adaptive

import com.englishlearning.core.model.MockTestMode
import com.englishlearning.core.model.ToeicPart
import com.englishlearning.core.model.ToeicQuestion
import kotlin.random.Random

/**
 * Stratified TOEIC Exam Builder (ported cleanly from MIT-licensed mock-exam-builder logic).
 * Builds:
 * - Full 200-question TOEIC Mock Test (P1:6, P2:25, P3:39, P4:30, P5:30, P6:16, P7:54)
 *   keeping grouped Part 3/4/6/7 passages intact via exact subset selection.
 * - 28-question Diagnostic Test (4 questions per Part across 400/600/800).
 * - 50-question Mini Reading Test (P5:16, P6:12, P7:22).
 */
object MockExamBuilder {

    private data class QuestionUnit(
        val groupId: String,
        val questions: List<ToeicQuestion>
    ) {
        val size: Int get() = questions.size
        val part: ToeicPart get() = questions.first().part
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

    fun buildExam(
        bank: List<ToeicQuestion>,
        mode: MockTestMode,
        recentQuestionIds: Set<String> = emptySet(),
        random: Random = Random.Default
    ): List<ToeicQuestion> = when (mode) {
        MockTestMode.DIAGNOSTIC_28 -> buildDiagnostic(bank, random)
        MockTestMode.MINI_READING_50 -> buildFromBlueprint(bank, miniReadingBlueprint, recentQuestionIds, random)
        MockTestMode.FULL_MOCK_200 -> buildFromBlueprint(bank, fullBlueprint, recentQuestionIds, random)
    }

    private fun buildDiagnostic(
        bank: List<ToeicQuestion>,
        random: Random
    ): List<ToeicQuestion> {
        val result = mutableListOf<ToeicQuestion>()
        for (part in ToeicPart.entries) {
            val partQuestions = bank.filter { it.part == part }
            val picked = mutableListOf<ToeicQuestion>()
            // Aim for balanced 400 / 600 / 800 sampling (4 items per Part)
            for (diff in listOf("400", "600", "800", "600")) {
                val candidate = partQuestions
                    .filter { it.difficulty == diff && it.id !in picked.map { p -> p.id } }
                    .shuffled(random)
                    .firstOrNull()
                    ?: partQuestions.filter { it.id !in picked.map { p -> p.id } }.shuffled(random).firstOrNull()
                if (candidate != null) picked += candidate
            }
            result += picked
        }
        return result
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

            val chosenUnits = selectExactUnits(units, targetCount, recentIds, random)
            if (chosenUnits != null) {
                selected += chosenUnits.flatMap { it.questions }
            } else {
                // Fallback: take up to targetCount flatly if bank is filtered/smaller
                selected += bank.filter { it.part == part }.shuffled(random).take(targetCount)
            }
        }
        return selected
    }

    private fun selectExactUnits(
        units: List<QuestionUnit>,
        targetCount: Int,
        recentIds: Set<String>,
        random: Random
    ): List<QuestionUnit>? {
        repeat(40) {
            val ordered = units.shuffled(random).sortedBy { unit ->
                unit.questions.count { it.id in recentIds }.toDouble() / unit.size
            }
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
                if (dp.containsKey(targetCount)) {
                    return dp[targetCount]
                }
            }
        }
        return null
    }
}
