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

    @Test
    fun `forgetting a mature review card never increases stability`() {
        val mature = FsrsCard(
            wordId = "w_00005",
            stability = 30.0,
            difficulty = 4.5,
            reps = 6,
            state = CardState.REVIEW,
            lastReviewEpochMs = now - 25L * 86_400_000L
        )
        val lapsed = scheduler.schedule(mature, FsrsRating.AGAIN, now)
        assertEquals(CardState.RELEARNING, lapsed.state)
        assertTrue(lapsed.stability < mature.stability)
        assertEquals(1, lapsed.lapses)
    }

    @Test
    fun `very mature card preview formats year intervals cleanly`() {
        val veteran = FsrsCard(
            wordId = "w_00006",
            stability = 400.0,
            difficulty = 2.5,
            reps = 10,
            state = CardState.REVIEW,
            lastReviewEpochMs = now - 300L * 86_400_000L
        )
        val previews = scheduler.previewIntervals(veteran, now)
        assertTrue(previews[FsrsRating.EASY]!!.contains("năm"))
    }
}
