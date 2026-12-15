package com.englishlearning.app

import com.englishlearning.app.ui.VocabUnlockRules
import com.englishlearning.core.model.ToeicTopic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VocabUnlockRulesTest {

    @Test
    fun strictModeAtUnit1LocksAllSecondaryBranchesAndAdvancedLevels() {
        val strict = true
        val unitMax = 0 // Only Unit 1 unlocked

        assertTrue(
            VocabUnlockRules.isUnlocked(
                strict,
                unitMax,
                VocabUnlockRules.requiredUnitMaxForBranch(ToeicTopic.ALL, null, null)
            )
        )

        VocabUnlockRules.orderedTopics.forEach { topic ->
            val req = VocabUnlockRules.requiredUnitMaxForBranch(topic, null, null)
            assertFalse("Topic ${topic.name} should be locked at unitMax=0", VocabUnlockRules.isUnlocked(strict, unitMax, req))
        }

        listOf("A1", "A2", "B1", "B2", "C1").forEach { lvl ->
            val req = VocabUnlockRules.requiredUnitMaxForCefr(lvl)
            assertFalse("CEFR $lvl should be locked at unitMax=0", VocabUnlockRules.isUnlocked(strict, unitMax, req))
        }

        listOf("noun", "verb", "adjective", "adverb").forEach { pos ->
            val req = VocabUnlockRules.requiredUnitMaxForPos(pos)
            assertFalse("POS $pos should be locked at unitMax=0", VocabUnlockRules.isUnlocked(strict, unitMax, req))
        }

        assertFalse(VocabUnlockRules.isUnlocked(strict, unitMax, VocabUnlockRules.REQ_STUDIO_BASIC))
        assertFalse(VocabUnlockRules.isUnlocked(strict, unitMax, VocabUnlockRules.REQ_COLLOCATIONS))
        assertFalse(VocabUnlockRules.isUnlocked(strict, unitMax, VocabUnlockRules.REQ_PARAPHRASE))
    }

    @Test
    fun strictModeUnlocksBranchesProgressivelyWithUnitMilestones() {
        val strict = true

        // After completing Unit 1 (unlockedVocabUnitMax = 1)
        assertTrue(VocabUnlockRules.isUnlocked(strict, 1, VocabUnlockRules.REQ_TOPIC_MIN))
        assertTrue(VocabUnlockRules.isUnlocked(strict, 1, VocabUnlockRules.REQ_CEFR_A1))
        assertTrue(VocabUnlockRules.isUnlocked(strict, 1, VocabUnlockRules.REQ_POS_NOUN))
        assertTrue(VocabUnlockRules.isUnlocked(strict, 1, VocabUnlockRules.REQ_STUDIO_BASIC))
        assertFalse(VocabUnlockRules.isUnlocked(strict, 1, VocabUnlockRules.REQ_CEFR_A2))
        assertFalse(VocabUnlockRules.isUnlocked(strict, 1, VocabUnlockRules.REQ_COLLOCATIONS))
        assertFalse(VocabUnlockRules.isUnlocked(strict, 1, VocabUnlockRules.REQ_PARAPHRASE))

        // Topic + B1-B2 sub-filter enforces CEFR B1 threshold
        val firstTopic = VocabUnlockRules.orderedTopics.first()
        val b1b2Req = VocabUnlockRules.requiredUnitMaxForBranch(firstTopic, "B1-B2", null)
        assertEquals(VocabUnlockRules.REQ_CEFR_B1, b1b2Req)
        assertFalse(VocabUnlockRules.isUnlocked(strict, 2, b1b2Req))
        assertTrue(VocabUnlockRules.isUnlocked(strict, 4, b1b2Req))

        // C1 unlocks at milestone 10
        assertFalse(VocabUnlockRules.isUnlocked(strict, 9, VocabUnlockRules.REQ_CEFR_C1))
        assertTrue(VocabUnlockRules.isUnlocked(strict, 10, VocabUnlockRules.REQ_CEFR_C1))
    }

    @Test
    fun freeModeUnlocksEverythingRegardlessOfUnitMax() {
        val strict = false
        val unitMax = 0
        assertTrue(VocabUnlockRules.isUnlocked(strict, unitMax, VocabUnlockRules.REQ_CEFR_C1))
        assertTrue(VocabUnlockRules.isUnlocked(strict, unitMax, VocabUnlockRules.REQ_PARAPHRASE))
        assertTrue(VocabUnlockRules.isUnlocked(strict, unitMax, VocabUnlockRules.REQ_COLLOCATIONS))
    }
}
