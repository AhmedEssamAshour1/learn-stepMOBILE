package com.example.data

import android.content.Context
import com.example.data.local.DailyActivityEntity
import com.example.data.local.FsrsConceptEntity
import com.example.data.local.LocalLearningRepository
import com.example.data.local.LocalStreakSnapshot
import com.example.data.local.RoomLocalLearningRepository
import com.example.data.local.StepLearnDatabase
import com.example.engine.ErrorFamily
import com.example.engine.FsrsCardState
import com.example.engine.FsrsRating
import com.example.engine.FsrsScheduler
import com.example.model.TrackId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

data class WeeklyCoachState(
    val profileName: String = "المتعلّم",
    val cards: List<FsrsCardState> = emptyList(),
    val errorFamilyCounts: Map<ErrorFamily, Int> = emptyMap(),
    val streakDays: Int = 1,
    val longestStreakDays: Int = 1,
    val totalActiveDays: Int = 0,
    val lastActiveEpochDay: Long = 0L,
    val microDrillBonusStars: Int = 0,
    val microDrillsCompleted: Int = 0
)

/**
 * Adaptive coaching & streak repository delegating offline SQLite persistence to [LocalLearningRepository].
 */
class WeeklyCoachRepository(
    private val localRepository: LocalLearningRepository
) {

    constructor(
        context: Context,
        database: StepLearnDatabase = StepLearnDatabase.getInstance(context)
    ) : this(RoomLocalLearningRepository(database))

    fun observeProfile(profileName: String): Flow<WeeklyCoachState> {
        val safeProfile = profileName.ifBlank { ProgressRepository.DEFAULT_LEARNER_NAME }
        return combine(
            localRepository.observeFsrsConcepts(safeProfile),
            localRepository.observeErrorFamilyStats(safeProfile),
            localRepository.observeStreakSnapshot(safeProfile)
        ) { conceptRows, errorRows, streak ->
            val cards = conceptRows.map { row ->
                FsrsCardState(
                    conceptId = row.conceptId,
                    trackId = TrackId.fromId(row.trackId),
                    titleAr = row.titleAr,
                    stabilityDays = row.stabilityDays,
                    difficulty = row.difficulty,
                    reps = row.reps,
                    lapses = row.lapses,
                    lastReviewEpochMs = row.lastReviewEpochMs,
                    dueEpochMs = row.dueEpochMs,
                    lastErrorFamily = ErrorFamily.entries.firstOrNull { it.id == row.lastErrorFamilyId }
                )
            }
            val errorMap = linkedMapOf<ErrorFamily, Int>()
            errorRows.forEach { stat ->
                val family = ErrorFamily.entries.firstOrNull { it.id == stat.errorFamilyId }
                if (family != null && stat.occurrenceCount > 0) {
                    errorMap[family] = stat.occurrenceCount
                }
            }
            WeeklyCoachState(
                profileName = safeProfile,
                cards = cards,
                errorFamilyCounts = errorMap,
                streakDays = streak.currentStreakDays,
                longestStreakDays = streak.longestStreakDays,
                totalActiveDays = streak.totalActiveDays,
                lastActiveEpochDay = streak.lastActiveEpochDay,
                microDrillBonusStars = streak.microDrillBonusStars,
                microDrillsCompleted = streak.microDrillsCompleted
            )
        }
    }

    fun observeStreakSnapshot(
        profileName: String,
        recentDaysLimit: Int = 30
    ): Flow<LocalStreakSnapshot> {
        return localRepository.observeStreakSnapshot(profileName, recentDaysLimit)
    }

    fun observeRecentDailyActivity(
        profileName: String,
        limit: Int = 30
    ): Flow<List<DailyActivityEntity>> {
        return localRepository.observeStreakSnapshot(profileName, limit).map { it.recentDailyActivity }
    }

    suspend fun recordStepOutcome(
        profileName: String,
        conceptId: String,
        trackId: TrackId,
        titleAr: String,
        passed: Boolean,
        hintsUsed: Int,
        errorFamily: ErrorFamily?,
        lessonCompletedNow: Boolean = false,
        nowEpochMs: Long = System.currentTimeMillis()
    ) {
        val safeProfile = profileName.ifBlank { ProgressRepository.DEFAULT_LEARNER_NAME }
        val rating = when {
            !passed -> FsrsRating.AGAIN
            hintsUsed >= 2 -> FsrsRating.HARD
            hintsUsed == 0 -> FsrsRating.EASY
            else -> FsrsRating.GOOD
        }

        val existingRow = localRepository.getFsrsConceptOnce(safeProfile, conceptId)
        val baseCard = if (existingRow != null) {
            FsrsCardState(
                conceptId = existingRow.conceptId,
                trackId = TrackId.fromId(existingRow.trackId),
                titleAr = existingRow.titleAr,
                stabilityDays = existingRow.stabilityDays,
                difficulty = existingRow.difficulty,
                reps = existingRow.reps,
                lapses = existingRow.lapses,
                lastReviewEpochMs = existingRow.lastReviewEpochMs,
                dueEpochMs = existingRow.dueEpochMs,
                lastErrorFamily = ErrorFamily.entries.firstOrNull { it.id == existingRow.lastErrorFamilyId }
            )
        } else {
            FsrsCardState(
                conceptId = conceptId,
                trackId = trackId,
                titleAr = titleAr
            )
        }

        val updatedCard = FsrsScheduler.review(
            card = baseCard,
            rating = rating,
            nowEpochMs = nowEpochMs,
            errorFamily = errorFamily
        )

        localRepository.upsertFsrsConcept(
            profileName = safeProfile,
            concept = FsrsConceptEntity(
                profileName = safeProfile,
                conceptId = updatedCard.conceptId,
                trackId = updatedCard.trackId.id,
                titleAr = updatedCard.titleAr,
                stabilityDays = updatedCard.stabilityDays,
                difficulty = updatedCard.difficulty,
                reps = updatedCard.reps,
                lapses = updatedCard.lapses,
                lastReviewEpochMs = updatedCard.lastReviewEpochMs,
                dueEpochMs = updatedCard.dueEpochMs,
                lastErrorFamilyId = updatedCard.lastErrorFamily?.id
            )
        )

        if (errorFamily != null) {
            localRepository.adjustErrorFamilyCount(
                profileName = safeProfile,
                errorFamilyId = errorFamily.id,
                delta = if (!passed) 1 else -1,
                nowEpochMs = nowEpochMs
            )
        }

        localRepository.recordDailyStreakActivity(
            profileName = safeProfile,
            stepsDelta = if (passed) 1 else 0,
            lessonsDelta = if (lessonCompletedNow) 1 else 0,
            drillsDelta = 0,
            bonusStarsDelta = 0,
            nowEpochMs = nowEpochMs
        )
    }

    suspend fun recordMicroDrillSession(
        profileName: String,
        correctCount: Int,
        totalAnswered: Int,
        weakTrackId: TrackId?,
        weakFamily: ErrorFamily?,
        nowEpochMs: Long = System.currentTimeMillis()
    ) {
        val safeProfile = profileName.ifBlank { ProgressRepository.DEFAULT_LEARNER_NAME }
        val starsEarned = correctCount.coerceAtLeast(0)
        val answered = totalAnswered.coerceAtLeast(0)

        if (weakFamily != null && correctCount >= 2) {
            localRepository.adjustErrorFamilyCount(
                profileName = safeProfile,
                errorFamilyId = weakFamily.id,
                delta = -1,
                nowEpochMs = nowEpochMs
            )
        }

        if (weakTrackId != null && correctCount > 0) {
            val drillConceptId = "drill-${weakTrackId.id}"
            val existingRow = localRepository.getFsrsConceptOnce(safeProfile, drillConceptId)
            val base = if (existingRow != null) {
                FsrsCardState(
                    conceptId = existingRow.conceptId,
                    trackId = TrackId.fromId(existingRow.trackId),
                    titleAr = existingRow.titleAr,
                    stabilityDays = existingRow.stabilityDays,
                    difficulty = existingRow.difficulty,
                    reps = existingRow.reps,
                    lapses = existingRow.lapses,
                    lastReviewEpochMs = existingRow.lastReviewEpochMs,
                    dueEpochMs = existingRow.dueEpochMs,
                    lastErrorFamily = ErrorFamily.entries.firstOrNull { it.id == existingRow.lastErrorFamilyId }
                )
            } else {
                FsrsCardState(
                    conceptId = drillConceptId,
                    trackId = weakTrackId,
                    titleAr = "مراجعة سريعة · ${weakTrackId.titleAr}"
                )
            }
            val updated = FsrsScheduler.review(
                card = base,
                rating = if (correctCount * 2 >= answered.coerceAtLeast(1)) FsrsRating.GOOD else FsrsRating.HARD,
                nowEpochMs = nowEpochMs
            )
            localRepository.upsertFsrsConcept(
                profileName = safeProfile,
                concept = FsrsConceptEntity(
                    profileName = safeProfile,
                    conceptId = updated.conceptId,
                    trackId = updated.trackId.id,
                    titleAr = updated.titleAr,
                    stabilityDays = updated.stabilityDays,
                    difficulty = updated.difficulty,
                    reps = updated.reps,
                    lapses = updated.lapses,
                    lastReviewEpochMs = updated.lastReviewEpochMs,
                    dueEpochMs = updated.dueEpochMs,
                    lastErrorFamilyId = updated.lastErrorFamily?.id
                )
            )
        }

        localRepository.recordDailyStreakActivity(
            profileName = safeProfile,
            stepsDelta = 0,
            lessonsDelta = 0,
            drillsDelta = answered,
            bonusStarsDelta = starsEarned,
            nowEpochMs = nowEpochMs
        )
    }

    suspend fun resetProfileCoach(profileName: String) {
        localRepository.resetProfileCoachAndStreak(profileName)
    }

    companion object {
        const val MILLIS_PER_DAY = RoomLocalLearningRepository.MILLIS_PER_DAY
    }
}
