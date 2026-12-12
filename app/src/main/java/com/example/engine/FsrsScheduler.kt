package com.example.engine

import com.example.model.TrackId
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

enum class FsrsRating(val value: Int, val labelAr: String) {
    AGAIN(1, "إعادة قريبًا"),
    HARD(2, "صعب"),
    GOOD(3, "متقن"),
    EASY(4, "سهل جدًا")
}

/**
 * Memory state for a single concept or lesson under the lightweight FSRS algorithm.
 */
data class FsrsCardState(
    val conceptId: String,
    val trackId: TrackId,
    val titleAr: String,
    val stabilityDays: Double = 0.5,
    val difficulty: Double = 5.0,
    val reps: Int = 0,
    val lapses: Int = 0,
    val lastReviewEpochMs: Long = 0L,
    val dueEpochMs: Long = 0L,
    val lastErrorFamily: ErrorFamily? = null
)

/**
 * Lightweight Kotlin implementation of the Free Spaced Repetition Scheduler (FSRS-4.5 inspired)
 * for computing concept retention, optimal review intervals, and forgetting urgency offline.
 */
object FsrsScheduler {

    private const val DAY_MS = 86_400_000L
    private const val DEFAULT_TARGET_RETENTION = 0.90

    // Compact FSRS initial stabilities (in days) for AGAIN, HARD, GOOD, EASY
    private val initialStability = doubleArrayOf(0.4, 1.1, 3.0, 7.5)

    /**
     * Power forgetting curve: R(t, S) = (1 + t / (9 * S)) ^ -1
     * Returns probability of recall in [0.0, 1.0].
     */
    fun retrievability(card: FsrsCardState, nowEpochMs: Long): Double {
        if (card.reps == 0 || card.lastReviewEpochMs <= 0L) return 0.5
        val elapsedDays = max(0.0, (nowEpochMs - card.lastReviewEpochMs).toDouble() / DAY_MS.toDouble())
        val stability = max(0.1, card.stabilityDays)
        return (1.0 + elapsedDays / (9.0 * stability)).pow(-1.0).coerceIn(0.0, 1.0)
    }

    /**
     * Updates a concept card's stability, difficulty, lapses, and next due timestamp after a review.
     */
    fun review(
        card: FsrsCardState,
        rating: FsrsRating,
        nowEpochMs: Long,
        errorFamily: ErrorFamily? = null,
        targetRetention: Double = DEFAULT_TARGET_RETENTION
    ): FsrsCardState {
        val clampedRetention = targetRetention.coerceIn(0.75, 0.97)

        val newDifficulty: Double
        val newStability: Double
        val newReps: Int
        val newLapses: Int

        if (card.reps == 0) {
            newDifficulty = (6.2 - (rating.value - 3) * 0.85).coerceIn(1.0, 10.0)
            newStability = initialStability[rating.value - 1]
            newReps = 1
            newLapses = if (rating == FsrsRating.AGAIN) 1 else 0
        } else {
            val r = retrievability(card, nowEpochMs)
            // Mean-reverting difficulty update
            val rawDiff = card.difficulty - 0.65 * (rating.value - 3)
            newDifficulty = (0.85 * rawDiff + 0.15 * 5.0).coerceIn(1.0, 10.0)

            if (rating == FsrsRating.AGAIN) {
                newStability = max(0.25, card.stabilityDays * 0.42 * (1.0 + (1.0 - r) * 0.35))
                newReps = card.reps + 1
                newLapses = card.lapses + 1
            } else {
                val hardPenalty = if (rating == FsrsRating.HARD) 0.72 else 1.0
                val easyBonus = if (rating == FsrsRating.EASY) 1.38 else 1.0
                val difficultyFactor = (11.0 - newDifficulty) / 10.0
                val recallBoost = 1.0 + (1.0 - r) * 1.45
                val growth = 1.0 + (0.95 * difficultyFactor * recallBoost * hardPenalty * easyBonus)
                newStability = (card.stabilityDays * growth).coerceIn(0.5, 180.0)
                newReps = card.reps + 1
                newLapses = card.lapses
            }
        }

        val intervalDays = computeIntervalDays(newStability, clampedRetention, rating)
        val nextDueMs = nowEpochMs + (intervalDays * DAY_MS)

        return card.copy(
            stabilityDays = newStability,
            difficulty = newDifficulty,
            reps = newReps,
            lapses = newLapses,
            lastReviewEpochMs = nowEpochMs,
            dueEpochMs = nextDueMs,
            lastErrorFamily = if (rating == FsrsRating.AGAIN || rating == FsrsRating.HARD) {
                errorFamily ?: card.lastErrorFamily
            } else {
                null
            }
        )
    }

    fun isDue(card: FsrsCardState, nowEpochMs: Long): Boolean {
        return card.dueEpochMs <= nowEpochMs
    }

    /**
     * Higher score = higher priority to review today (combines low retention, overdue state, and lapses).
     */
    fun urgencyScore(card: FsrsCardState, nowEpochMs: Long): Double {
        val r = retrievability(card, nowEpochMs)
        val overdueBoost = if (isDue(card, nowEpochMs)) 0.35 else 0.0
        val lapseBoost = (card.lapses * 0.08).coerceAtMost(0.4)
        return ((1.0 - r) + overdueBoost + lapseBoost).coerceIn(0.0, 2.0)
    }

    private fun computeIntervalDays(
        stability: Double,
        targetRetention: Double,
        rating: FsrsRating
    ): Long {
        if (rating == FsrsRating.AGAIN) return 0L // Review again within the same day
        val rawDays = stability * 9.0 * ((1.0 / targetRetention) - 1.0)
        return max(1, rawDays.roundToInt()).toLong()
    }
}
