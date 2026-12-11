package com.englishlearning.core.adaptive

import com.englishlearning.core.model.ErrorCategory
import com.englishlearning.core.model.MissionAction
import com.englishlearning.core.model.MockTestMode
import com.englishlearning.core.model.RoadmapStage
import com.englishlearning.core.model.ToeicAttemptRecord
import com.englishlearning.core.model.ToeicPart
import com.englishlearning.core.model.ToeicQuestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AdaptiveEngineTest {

    @Test
    fun `score estimator distinguishes high performance from low performance`() {
        val highAttempts = ToeicPart.entries.flatMap { part ->
            (1..4).map { idx ->
                ToeicAttemptRecord(
                    questionId = "${part.code}_$idx",
                    part = part,
                    difficulty = "800",
                    skillTag = "test",
                    selectedAnswer = 0,
                    isCorrect = true,
                    timeSpentMs = 15_000L,
                    errorCategory = null,
                    attemptedAtMs = 1000L
                )
            }
        }
        val highScore = ToeicScoreEstimator.estimate(highAttempts)
        assertEquals(990, highScore.totalScore)
        assertEquals(RoadmapStage.MASTERY, highScore.stage)

        val lowAttempts = highAttempts.mapIndexed { i, rec ->
            rec.copy(isCorrect = i % 3 == 0, errorCategory = ErrorCategory.GRAMMAR)
        }
        val lowScore = ToeicScoreEstimator.estimate(lowAttempts)
        assertTrue(lowScore.totalScore < 600)
    }

    @Test
    fun `planner detects slow accuracy trap and weak part`() {
        val attempts = listOf(
            // Part 5 accurate (100%) but very slow (>35s target)
            ToeicAttemptRecord("p5_1", ToeicPart.PART_5, "600", "grammar", 0, true, 45_000L, null, 1L),
            ToeicAttemptRecord("p5_2", ToeicPart.PART_5, "600", "grammar", 0, true, 48_000L, null, 2L),
            ToeicAttemptRecord("p5_3", ToeicPart.PART_5, "600", "grammar", 0, true, 50_000L, null, 3L),
            // Part 3 weak (33%)
            ToeicAttemptRecord("p3_1", ToeicPart.PART_3, "600", "conv", 1, false, 18_000L, ErrorCategory.PARAPHRASING, 4L),
            ToeicAttemptRecord("p3_2", ToeicPart.PART_3, "600", "conv", 1, false, 19_000L, ErrorCategory.PARAPHRASING, 5L),
            ToeicAttemptRecord("p3_3", ToeicPart.PART_3, "600", "conv", 0, true, 17_000L, null, 6L)
        )

        val dashboard = AdaptiveStudyPlanner.buildDashboard(
            attempts = attempts,
            diagnosticCompleted = true,
            dueVocabCount = 8,
            unresolvedMistakesCount = 4
        )

        assertTrue(dashboard.missions.any { it.action == MissionAction.VOCAB_FSRS_REVIEW })
        assertTrue(dashboard.missions.any { it.action == MissionAction.PART_PRACTICE && it.targetPart == ToeicPart.PART_3 })
        assertTrue(dashboard.missions.any { it.action == MissionAction.SPEED_DRILL && it.targetPart == ToeicPart.PART_5 })
        assertEquals(ErrorCategory.PARAPHRASING, dashboard.topErrorCategory)
    }

    @Test
    fun `mock exam builder builds exact 200-question stratified exam preserving groups`() {
        val bank = buildSyntheticBank()
        val exam = MockExamBuilder.buildExam(bank, MockTestMode.FULL_MOCK_200, random = Random(42))

        assertEquals(200, exam.size)
        assertEquals(200, exam.map { it.id }.toSet().size)
        assertEquals(6, exam.count { it.part == ToeicPart.PART_1 })
        assertEquals(25, exam.count { it.part == ToeicPart.PART_2 })
        assertEquals(39, exam.count { it.part == ToeicPart.PART_3 })
        assertEquals(30, exam.count { it.part == ToeicPart.PART_4 })
        assertEquals(30, exam.count { it.part == ToeicPart.PART_5 })
        assertEquals(16, exam.count { it.part == ToeicPart.PART_6 })
        assertEquals(54, exam.count { it.part == ToeicPart.PART_7 })
    }

    @Test
    fun `word matcher tolerates filler words and slight edits`() {
        val result = WordMatcher.match(
            expected = "Please confirm your reservation before Friday.",
            spoken = "um please confirm your reservations before friday"
        )
        assertTrue(result.passed)
        assertEquals(100, result.accuracyPercent)

        val failResult = WordMatcher.match(
            expected = "Please confirm your reservation before Friday.",
            spoken = "hello world"
        )
        assertFalse(failResult.passed)

        val scrambled = WordMatcher.match(
            expected = "Please confirm your reservation before Friday.",
            spoken = "Friday before reservation your confirm please"
        )
        assertFalse(scrambled.passed)

        val contracted = WordMatcher.match(
            expected = "Do not forget to bring your badge.",
            spoken = "don't forget to bring your badge"
        )
        assertTrue(contracted.passed)
    }

    @Test
    fun `sentence typing evaluator tracks exact wrong and missing words with LCS alignment`() {
        val eval = SentenceTypingEvaluator.evaluate(
            expectedSentence = "Please submit the quarterly report before Friday.",
            typedSentence = "Please sumbit quarterly report before"
        )
        assertFalse(eval.passed)
        assertEquals(7, eval.totalWords)
        assertEquals(4, eval.exactCount) // Please, quarterly, report, before
        assertEquals(SentenceTypingEvaluator.WordDiffStatus.EXACT, eval.wordDiffs[0].status)
        assertEquals(SentenceTypingEvaluator.WordDiffStatus.WRONG, eval.wordDiffs[1].status)
        assertEquals("sumbit", eval.wordDiffs[1].typedWord)
        assertEquals(SentenceTypingEvaluator.WordDiffStatus.MISSING, eval.wordDiffs[2].status) // "the"
        assertEquals(SentenceTypingEvaluator.WordDiffStatus.MISSING, eval.wordDiffs[6].status) // "Friday."

        val hint1 = SentenceTypingEvaluator.revealNextWordHint(
            expectedSentence = "Please submit the quarterly report.",
            currentInput = "please"
        )
        assertEquals("Please submit ", hint1)

        val perfect = SentenceTypingEvaluator.evaluate(
            expectedSentence = "Please submit the quarterly report.",
            typedSentence = "please submit the quarterly report"
        )
        assertTrue(perfect.passed)
        assertEquals(100, perfect.accuracyPercent)
    }

    @Test
    fun `score estimator returns 0 for unassessed section and respects 400 ceiling`() {
        val emptyScore = ToeicScoreEstimator.estimate(emptyList())
        assertEquals(0, emptyScore.listeningScore)
        assertEquals(0, emptyScore.readingScore)

        val onlyReadingEasy = (1..10).map { i ->
            ToeicAttemptRecord(
                questionId = "P5_$i",
                part = ToeicPart.PART_5,
                difficulty = "400",
                skillTag = "grammar",
                selectedAnswer = 0,
                isCorrect = true,
                timeSpentMs = 15_000L,
                errorCategory = null,
                attemptedAtMs = i.toLong()
            )
        }
        val score = ToeicScoreEstimator.estimate(onlyReadingEasy)
        assertEquals(0, score.listeningScore)
        assertTrue(score.readingScore in 150..320)

        // 1-2 lucky guesses must NOT inflate score to 500
        val tinyAttempts = listOf(
            ToeicAttemptRecord("p1_1", ToeicPart.PART_1, "800", "photo", 0, true, 5_000L, null, 1L),
            ToeicAttemptRecord("p5_1", ToeicPart.PART_5, "800", "grammar", 0, true, 5_000L, null, 2L)
        )
        val tinyScore = ToeicScoreEstimator.estimate(tinyAttempts)
        assertEquals(0, tinyScore.totalScore)
    }

    @Test
    fun `diagnostic 28 preserves grouped passages without fragmenting`() {
        val bank = buildSyntheticBank()
        val diag = MockExamBuilder.buildExam(bank, MockTestMode.DIAGNOSTIC_28, random = Random(7))
        assertEquals(28, diag.size)
        for (part in listOf(ToeicPart.PART_3, ToeicPart.PART_4, ToeicPart.PART_6, ToeicPart.PART_7)) {
            val pickedByGroup = diag.filter { it.part == part }.groupBy { it.groupId }
            assertTrue(pickedByGroup.isNotEmpty())
            for ((gid, qs) in pickedByGroup) {
                val fullGroupSize = bank.count { it.groupId == gid }
                assertEquals("Group $gid for $part must remain whole", fullGroupSize, qs.size)
            }
        }
    }

    private fun buildSyntheticBank(): List<ToeicQuestion> {
        val list = mutableListOf<ToeicQuestion>()
        fun addQ(id: String, part: ToeicPart, groupId: String) {
            list += ToeicQuestion(
                id = id,
                part = part,
                difficulty = "600",
                groupId = groupId,
                skillTag = "Skill",
                literacySkill = "",
                prompt = "Question $id",
                passage = "",
                audioText = "",
                imageAsset = "",
                options = listOf("A", "B", "C", "D"),
                correctIndex = 0,
                evidence = "",
                evidenceLocation = "",
                explanationVi = "Giải thích",
                tacticHint = "",
                tags = emptyList()
            )
        }
        (1..12).forEach { addQ("P1-$it", ToeicPart.PART_1, "P1-$it") }
        (1..40).forEach { addQ("P2-$it", ToeicPart.PART_2, "P2-$it") }
        (1..18).forEach { g -> (1..3).forEach { q -> addQ("P3-$g-$q", ToeicPart.PART_3, "P3-$g") } }
        (1..14).forEach { g -> (1..3).forEach { q -> addQ("P4-$g-$q", ToeicPart.PART_4, "P4-$g") } }
        (1..50).forEach { addQ("P5-$it", ToeicPart.PART_5, "P5-$it") }
        (1..6).forEach { g -> (1..4).forEach { q -> addQ("P6-$g-$q", ToeicPart.PART_6, "P6-$g") } }
        (1..12).forEach { g -> (1..3).forEach { q -> addQ("P7-$g-$q", ToeicPart.PART_7, "P7-$g") } }
        (13..22).forEach { g -> (1..4).forEach { q -> addQ("P7-$g-$q", ToeicPart.PART_7, "P7-$g") } }
        return list
    }
}
