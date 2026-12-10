package com.englishlearning.core.srs

import com.englishlearning.core.model.CardState
import com.englishlearning.core.model.FsrsCard
import com.englishlearning.core.model.FsrsRating
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FsrsSchedulerTest {
    private val scheduler = FsrsScheduler()
    private val now = 1_700_000_000_000L

    @Test
    fun `new card rated GOOD transitions to REVIEW with positive interval`() {
        val card = FsrsCard(wordId = "w_00001")
        val updated = scheduler.schedule(card, FsrsRating.GOOD, now)

        assertEquals(CardState.REVIEW, updated.state)
        assertEquals(1, updated.reps)
        assertTrue(updated.scheduledDays >= 1)
        assertTrue(updated.dueEpochMs > now)
    }

    @Test
    fun `new card rated AGAIN transitions to LEARNING and increments lapses`() {
        val card = FsrsCard(wordId = "w_00002")
        val updated = scheduler.schedule(card, FsrsRating.AGAIN, now)

        assertEquals(CardState.LEARNING, updated.state)
        assertEquals(1, updated.lapses)
        assertEquals(0, updated.scheduledDays)
    }

    @Test
    fun `review card rated EASY gets longer interval than HARD`() {
        val base = FsrsCard(
            wordId = "w_00003",
            stability = 5.0,
            difficulty = 5.0,
            reps = 2,
            state = CardState.REVIEW,
            lastReviewEpochMs = now - 5L * 86_400_000L
        )
        val hard = scheduler.schedule(base, FsrsRating.HARD, now)
        val easy = scheduler.schedule(base, FsrsRating.EASY, now)

        assertTrue(easy.scheduledDays > hard.scheduledDays)
    }

    @Test
    fun `preview intervals returns labels for all four ratings`() {
        val card = FsrsCard(wordId = "w_00004")
        val previews = scheduler.previewIntervals(card, now)

        assertEquals(4, previews.size)
        assertTrue(previews[FsrsRating.AGAIN]!!.contains("phút"))
        assertTrue(previews[FsrsRating.GOOD]!!.isNotBlank())
    }
}
