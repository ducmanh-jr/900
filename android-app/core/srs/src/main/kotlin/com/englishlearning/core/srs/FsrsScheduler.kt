package com.englishlearning.core.srs

import com.englishlearning.core.model.CardState
import com.englishlearning.core.model.FsrsCard
import com.englishlearning.core.model.FsrsRating
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * FSRS v5 Spaced Repetition Scheduler.
 * Keeps scheduling deterministic and independent of UI/Database layers.
 */
class FsrsScheduler(
    private val requestRetention: Double = 0.9,
    private val maxIntervalDays: Int = 36500
) {
    // Default FSRS-5 weights
    private val w = doubleArrayOf(
        0.40255, 1.18385, 3.173, 15.69105,
        7.1949, 0.5345, 1.4604, 0.0046,
        1.54575, 0.1192, 1.01925, 1.9395,
        0.11, 0.29605, 2.2698, 0.2315,
        2.9898, 0.51655, 0.6621
    )

    companion object {
        const val SCHEDULER_VERSION = "fsrs-v5"
        private const val DAY_MS = 86_400_000L
        private const val MINUTE_MS = 60_000L
    }

    fun schedule(card: FsrsCard, rating: FsrsRating, nowEpochMs: Long): FsrsCard {
        val lastReview = card.lastReviewEpochMs
        val elapsedDaysExact = if (lastReview == null) {
            0.0
        } else {
            max(0.0, (nowEpochMs - lastReview).toDouble() / DAY_MS)
        }
        val elapsedDays = elapsedDaysExact.toInt()

        return when (card.state) {
            CardState.NEW -> scheduleNewCard(card, rating, nowEpochMs, elapsedDays)
            CardState.LEARNING, CardState.RELEARNING -> {
                if (elapsedDaysExact >= 1.0 && card.stability > 0.0 && card.difficulty > 0.0) {
                    scheduleReviewCard(card, rating, nowEpochMs, elapsedDays, elapsedDaysExact)
                } else {
                    scheduleLearningCard(card, rating, nowEpochMs, elapsedDays)
                }
            }
            CardState.REVIEW -> scheduleReviewCard(card, rating, nowEpochMs, elapsedDays, elapsedDaysExact)
        }
    }

    private fun initialDifficulty(rating: FsrsRating): Double =
        constrainDifficulty(w[4] - exp(w[5] * (rating.value - 1)) + 1.0)

    private fun scheduleNewCard(
        card: FsrsCard,
        rating: FsrsRating,
        nowEpochMs: Long,
        elapsedDays: Int
    ): FsrsCard {
        val initDifficulty = initialDifficulty(rating)
        val initStability = max(0.1, w[rating.value - 1])

        return when (rating) {
            FsrsRating.AGAIN -> card.copy(
                stability = initStability,
                difficulty = initDifficulty,
                elapsedDays = elapsedDays,
                scheduledDays = 0,
                reps = card.reps + 1,
                lapses = card.lapses + 1,
                state = CardState.LEARNING,
                lastReviewEpochMs = nowEpochMs,
                dueEpochMs = nowEpochMs + 1 * MINUTE_MS
            )
            FsrsRating.HARD -> card.copy(
                stability = initStability,
                difficulty = initDifficulty,
                elapsedDays = elapsedDays,
                scheduledDays = 0,
                reps = card.reps + 1,
                state = CardState.LEARNING,
                lastReviewEpochMs = nowEpochMs,
                dueEpochMs = nowEpochMs + 5 * MINUTE_MS
            )
            FsrsRating.GOOD -> {
                val interval = nextInterval(initStability)
                card.copy(
                    stability = initStability,
                    difficulty = initDifficulty,
                    elapsedDays = elapsedDays,
                    scheduledDays = interval,
                    reps = card.reps + 1,
                    state = CardState.REVIEW,
                    lastReviewEpochMs = nowEpochMs,
                    dueEpochMs = nowEpochMs + interval * DAY_MS
                )
            }
            FsrsRating.EASY -> {
                val interval = max(4, nextInterval(initStability))
                card.copy(
                    stability = initStability,
                    difficulty = initDifficulty,
                    elapsedDays = elapsedDays,
                    scheduledDays = interval,
                    reps = card.reps + 1,
                    state = CardState.REVIEW,
                    lastReviewEpochMs = nowEpochMs,
                    dueEpochMs = nowEpochMs + interval * DAY_MS
                )
            }
        }
    }

    private fun scheduleLearningCard(
        card: FsrsCard,
        rating: FsrsRating,
        nowEpochMs: Long,
        elapsedDays: Int
    ): FsrsCard {
        val nextStability = max(0.1, card.stability * exp(w[17] * (rating.value - 3 + w[18])))
        val nextDifficulty = nextDifficulty(card.difficulty, rating)

        return when (rating) {
            FsrsRating.AGAIN -> card.copy(
                stability = nextStability,
                difficulty = nextDifficulty,
                elapsedDays = elapsedDays,
                scheduledDays = 0,
                reps = card.reps + 1,
                lapses = card.lapses + 1,
                state = CardState.RELEARNING,
                lastReviewEpochMs = nowEpochMs,
                dueEpochMs = nowEpochMs + 5 * MINUTE_MS
            )
            FsrsRating.HARD -> card.copy(
                stability = nextStability,
                difficulty = nextDifficulty,
                elapsedDays = elapsedDays,
                scheduledDays = 0,
                reps = card.reps + 1,
                state = CardState.LEARNING,
                lastReviewEpochMs = nowEpochMs,
                dueEpochMs = nowEpochMs + 10 * MINUTE_MS
            )
            FsrsRating.GOOD, FsrsRating.EASY -> {
                val baseInterval = nextInterval(nextStability)
                val interval = if (rating == FsrsRating.EASY) max(baseInterval + 1, 4) else baseInterval
                card.copy(
                    stability = nextStability,
                    difficulty = nextDifficulty,
                    elapsedDays = elapsedDays,
                    scheduledDays = interval,
                    reps = card.reps + 1,
                    state = CardState.REVIEW,
                    lastReviewEpochMs = nowEpochMs,
                    dueEpochMs = nowEpochMs + interval * DAY_MS
                )
            }
        }
    }

    private fun scheduleReviewCard(
        card: FsrsCard,
        rating: FsrsRating,
        nowEpochMs: Long,
        elapsedDays: Int,
        elapsedDaysExact: Double
    ): FsrsCard {
        val retrievability = forgettingCurve(elapsedDaysExact, card.stability)
        val nextDifficulty = nextDifficulty(card.difficulty, rating)

        if (rating == FsrsRating.AGAIN) {
            val longTermForget = w[11] * card.difficulty.pow(-w[12]) *
                ((card.stability + 1.0).pow(w[13]) - 1.0) *
                exp(w[14] * (1.0 - retrievability))
            val shortTermCap = card.stability / exp(w[17] * w[18])
            val forgetStability = max(0.1, min(longTermForget, shortTermCap))
            return card.copy(
                stability = forgetStability,
                difficulty = nextDifficulty,
                elapsedDays = elapsedDays,
                scheduledDays = 0,
                reps = card.reps + 1,
                lapses = card.lapses + 1,
                state = CardState.RELEARNING,
                lastReviewEpochMs = nowEpochMs,
                dueEpochMs = nowEpochMs + 5 * MINUTE_MS
            )
        }

        val hardPenalty = if (rating == FsrsRating.HARD) w[15] else 1.0
        val easyBonus = if (rating == FsrsRating.EASY) w[16] else 1.0
        val recallStability = card.stability * (
            1.0 + exp(w[8]) *
                (11.0 - nextDifficulty) *
                card.stability.pow(-w[9]) *
                (exp((1.0 - retrievability) * w[10]) - 1.0) *
                hardPenalty *
                easyBonus
            )

        val interval = applyLightFuzz(nextInterval(recallStability), card.reps, card.wordId)
        return card.copy(
            stability = recallStability,
            difficulty = nextDifficulty,
            elapsedDays = elapsedDays,
            scheduledDays = interval,
            reps = card.reps + 1,
            state = CardState.REVIEW,
            lastReviewEpochMs = nowEpochMs,
            dueEpochMs = nowEpochMs + interval * DAY_MS
        )
    }

    fun previewIntervals(card: FsrsCard, nowEpochMs: Long): Map<FsrsRating, String> =
        FsrsRating.entries.associateWith { rating ->
            val next = schedule(card, rating, nowEpochMs)
            val deltaMs = max(MINUTE_MS, next.dueEpochMs - nowEpochMs)
            val minutes = deltaMs / MINUTE_MS
            val days = next.scheduledDays
            when {
                days >= 365 -> "${days / 365} năm"
                days >= 30 -> "${days / 30} tháng"
                days >= 1 -> "$days ngày"
                else -> "$minutes phút"
            }
        }

    private fun forgettingCurve(elapsedDaysExact: Double, stability: Double): Double {
        val factor = 19.0 / 81.0
        val decay = -0.5
        return (1.0 + factor * elapsedDaysExact / max(0.1, stability)).pow(decay)
    }

    private fun nextDifficulty(currentDifficulty: Double, rating: FsrsRating): Double {
        val deltaD = -w[6] * (rating.value - 3)
        val nextD = currentDifficulty + deltaD * (10.0 - currentDifficulty) / 9.0
        // FSRS v5 mean reversion pulls toward initial difficulty of Easy (D_0(4)), not w[4]
        val easyBaseline = initialDifficulty(FsrsRating.EASY)
        val meanReverted = w[7] * easyBaseline + (1.0 - w[7]) * nextD
        return constrainDifficulty(meanReverted)
    }

    private fun constrainDifficulty(d: Double): Double = min(10.0, max(1.0, d))

    private fun applyLightFuzz(intervalDays: Int, reps: Int, wordId: String): Int {
        if (intervalDays < 4) return intervalDays
        val delta = max(1, (intervalDays * 0.05).roundToInt())
        val hash = ((wordId.hashCode() * 31 + reps) and 0x7fffffff) % (2 * delta + 1) - delta
        return min(maxIntervalDays, max(2, intervalDays + hash))
    }

    private fun nextInterval(stability: Double): Int {
        val factor = 19.0 / 81.0
        val raw = (stability / factor) * (requestRetention.pow(-2.0) - 1.0)
        return min(maxIntervalDays, max(1, raw.roundToInt()))
    }
}
