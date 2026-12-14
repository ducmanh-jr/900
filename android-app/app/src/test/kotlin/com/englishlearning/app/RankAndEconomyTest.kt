package com.englishlearning.app

import com.englishlearning.core.database.EconomyMath
import com.englishlearning.core.database.RankLadder
import com.englishlearning.core.database.ShopCatalog
import com.englishlearning.core.database.SkillGemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RankAndEconomyTest {

    @Test
    fun rankLadderStartsWithFastEarlyMilestones50_100_150() {
        val rank1 = RankLadder.resolveTier(0)
        assertEquals(1, rank1.rank)

        val rank2 = RankLadder.resolveTier(50)
        assertEquals(2, rank2.rank)
        assertEquals(50, rank2.minXp)

        val rank3 = RankLadder.resolveTier(100)
        assertEquals(3, rank3.rank)
        assertEquals(100, rank3.minXp)

        val rank4 = RankLadder.resolveTier(150)
        assertEquals(4, rank4.rank)
        assertEquals(150, rank4.minXp)

        val maxRank = RankLadder.resolveTier(10_000)
        assertEquals(9, maxRank.rank)
        assertNull(RankLadder.nextTier(10_000))
    }

    @Test
    fun rankLadderNextTierAdvancesCorrectly() {
        val cur = RankLadder.resolveTier(75)
        val next = RankLadder.nextTier(75)
        assertEquals(2, cur.rank)
        assertNotNull(next)
        assertEquals(3, next?.rank)
        assertEquals(100, next?.minXp)
    }

    @Test
    fun shopCatalogIncludesAllCoreAcademicToolsAndThemes() {
        val ids = ShopCatalog.items.map { it.id }.toSet()
        assertTrue(ids.contains("streak_freeze"))
        assertTrue(ids.contains("booster_2x"))
        assertTrue(ids.contains("pack_5050"))
        assertTrue(ids.contains("pack_hint"))
        assertTrue(ids.contains("theme_sakura"))
        assertTrue(ids.contains("theme_mint"))
        assertTrue(ids.contains("theme_midnight_gold"))
        assertTrue(ids.contains("confetti_galaxy"))
        assertTrue(ids.contains("confetti_golden"))
        assertEquals(4, SkillGemType.entries.size)
    }

    @Test
    fun diminishingReturnsAndHalvingEnforceInflationControl() {
        assertEquals(1.0, EconomyMath.diminishingReturnFactor(30, 50), 1e-6)
        assertEquals(1.0, EconomyMath.diminishingReturnFactor(50, 50), 1e-6)
        val at65 = EconomyMath.diminishingReturnFactor(65, 50)
        val at120 = EconomyMath.diminishingReturnFactor(120, 50)
        assertTrue(at65 in 0.15..0.99)
        assertEquals(0.15, at120, 1e-6)

        assertEquals(1.0, EconomyMath.halvingFactor(1), 1e-6)
        assertEquals(0.88, EconomyMath.halvingFactor(5), 1e-6)
        assertEquals(0.76, EconomyMath.halvingFactor(9), 1e-6)
        assertEquals(0.76, EconomyMath.halvingFactor(15), 1e-6)
    }

    @Test
    fun precisionComboRewardsAccuracyUnderTargetPace() {
        val fast0 = EconomyMath.precisionComboMultiplier(0, 8_000L, 18)
        val fast8 = EconomyMath.precisionComboMultiplier(8, 8_000L, 18)
        val slow8 = EconomyMath.precisionComboMultiplier(8, 45_000L, 18)
        assertEquals(1.15, fast0, 1e-6)
        assertTrue(fast8 > fast0)
        assertTrue(fast8 > slow8)
    }

    @Test
    fun dynamicUnlockPriceRewardsStudiedCoverageAndAppliesBondingCurve() {
        val step0Skip = EconomyMath.computeDynamicUnlockPrice(60, 0, 0.10, 0)
        val step0Mid = EconomyMath.computeDynamicUnlockPrice(60, 0, 0.60, 0)
        val step0Studied = EconomyMath.computeDynamicUnlockPrice(60, 0, 0.90, 0)
        val step2StudiedDiscount = EconomyMath.computeDynamicUnlockPrice(60, 2, 0.90, 20)

        assertEquals(90, step0Skip)
        assertEquals(51, step0Mid)
        assertEquals(33, step0Studied)
        assertTrue(step2StudiedDiscount >= 15)
        assertTrue(step0Skip > step0Mid && step0Mid > step0Studied)
    }

    @Test
    fun weightedMasteryAndExponentialBackoffBehaveDeterministically() {
        val mHigh = EconomyMath.computeWeightedMasteryScore(1.0, 1.0, 1.0)
        val mPassOnlyQuizNoStudy = EconomyMath.computeWeightedMasteryScore(0.75, 0.0, 1.0)
        val mPassWithStudy = EconomyMath.computeWeightedMasteryScore(0.75, 0.80, 1.0)
        assertEquals(1.0, mHigh, 1e-6)
        assertTrue(mPassOnlyQuizNoStudy < 0.75)
        assertTrue(mPassWithStudy >= 0.75)

        assertEquals(5, EconomyMath.computeBackoffCooldownMinutes(1))
        assertEquals(10, EconomyMath.computeBackoffCooldownMinutes(2))
        assertEquals(20, EconomyMath.computeBackoffCooldownMinutes(3))
        assertEquals(40, EconomyMath.computeBackoffCooldownMinutes(4))
        assertEquals(40, EconomyMath.computeBackoffCooldownMinutes(8))

        assertEquals(5, EconomyMath.computeCooldownBypassFee(30))
        assertEquals(10, EconomyMath.computeCooldownBypassFee(300))
        assertEquals(40, EconomyMath.computeCooldownBypassFee(2400))
    }

    @Test
    fun sha256ShortChainProducesDeterministicTamperEvidentHashes() {
        val h1 = EconomyMath.sha256Short("GENESIS|25|1000|Test|20")
        val h1Repeat = EconomyMath.sha256Short("GENESIS|25|1000|Test|20")
        val hTampered = EconomyMath.sha256Short("GENESIS|9999|1000|Test|20")
        assertEquals(12, h1.length)
        assertEquals(h1, h1Repeat)
        assertNotEquals(h1, hTampered)
    }
}
