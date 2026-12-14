package com.englishlearning.app

import com.englishlearning.core.database.RankLadder
import com.englishlearning.core.database.ShopCatalog
import com.englishlearning.core.database.SkillGemType
import org.junit.Assert.assertEquals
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
    fun shopCatalogIncludesAllCoreGameItemsAndThemes() {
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
}
