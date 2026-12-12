package com.example.data.local

import android.content.Context
import androidx.room.withTransaction
import com.example.model.TrackId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * Aggregated reactive snapshot of a learner's offline progress derived from Room DAOs.
 */
data class LocalProgressSnapshot(
    val profileName: String = DEFAULT_PROFILE_NAME,
    val availableProfiles: List<String> = listOf(DEFAULT_PROFILE_NAME),
    val lastTrackId: TrackId = TrackId.HTML,
    val lastLessonId: String? = null,
    val totalCompletedSteps: Int = 0,
    val totalCompletedLessons: Int = 0,
    val earnedStars: Int = 0,
    val lessonStates: List<LessonStateEntity> = emptyList(),
    val completedLessonIds: Set<String> = emptySet(),
    val completedStepKeys: Set<String> = emptySet(),
    val savedDrafts: Map<String, String> = emptyMap(),
    val completedCountByTrack: Map<TrackId, Int> = emptyMap()
) {
    companion object {
        const val DEFAULT_PROFILE_NAME = "المتعلّم"
    }
}

/**
 * Reactive snapshot of a single lesson's completion state, step audit trail, and saved draft.
 */
data class LocalLessonDetailSnapshot(
    val lessonId: String,
    val lessonState: LessonStateEntity? = null,
    val completedSteps: List<StepCompletionEntity> = emptyList()
) {
    val isCompleted: Boolean get() = lessonState?.isCompleted == true
    val savedDraftCode: String? get() = lessonState?.savedDraftCode
    val completedStepIds: Set<String> get() = completedSteps.map { it.stepId }.toSet()
}

/**
 * Reactive snapshot of a learner's streak statistics and recent daily activity ledger.
 */
data class LocalStreakSnapshot(
    val profileName: String = LocalProgressSnapshot.DEFAULT_PROFILE_NAME,
    val currentStreakDays: Int = 1,
    val longestStreakDays: Int = 1,
    val totalActiveDays: Int = 0,
    val lastActiveEpochDay: Long = 0L,
    val microDrillBonusStars: Int = 0,
    val microDrillsCompleted: Int = 0,
    val recentDailyActivity: List<DailyActivityEntity> = emptyList()
)

/**
 * Local repository contract abstracting Room DAOs ([UserProgressDao], [LessonStateDao],
 * [StreakDao]) and exposing reactive [Flow] streams + transactional `suspend` mutations for the UI layer.
 */
interface LocalLearningRepository {

    fun observeAllProfileNames(): Flow<List<String>>
    fun observeUserProgress(profileName: String): Flow<UserProgressEntity?>
    fun observeProgressSnapshot(profileName: String): Flow<LocalProgressSnapshot>
    fun observeLessonDetail(profileName: String, lessonId: String): Flow<LocalLessonDetailSnapshot>
    fun observeTrackCompletionCounts(profileName: String): Flow<Map<TrackId, Int>>
    fun observeStreakSnapshot(profileName: String, recentDaysLimit: Int = 30): Flow<LocalStreakSnapshot>
    fun observeFsrsConcepts(profileName: String): Flow<List<FsrsConceptEntity>>
    fun observeErrorFamilyStats(profileName: String): Flow<List<ErrorFamilyStatEntity>>

    suspend fun ensureProfile(profileName: String)

    suspend fun recordLessonOpened(
        profileName: String,
        trackId: TrackId,
        lessonId: String,
        nowEpochMs: Long = System.currentTimeMillis()
    )

    suspend fun saveLessonDraft(
        profileName: String,
        trackId: TrackId,
        lessonId: String,
        code: String,
        nowEpochMs: Long = System.currentTimeMillis()
    )

    suspend fun markStepCompleted(
        profileName: String,
        trackId: TrackId,
        lessonId: String,
        stepId: String,
        allStepsComplete: Boolean,
        totalStepsCount: Int = 0,
        hintsUsed: Int = 0,
        nowEpochMs: Long = System.currentTimeMillis()
    )

    suspend fun recordDailyStreakActivity(
        profileName: String,
        stepsDelta: Int = 0,
        lessonsDelta: Int = 0,
        drillsDelta: Int = 0,
        bonusStarsDelta: Int = 0,
        nowEpochMs: Long = System.currentTimeMillis()
    ): StreakEntity

    suspend fun getFsrsConceptOnce(profileName: String, conceptId: String): FsrsConceptEntity?

    suspend fun upsertFsrsConcept(profileName: String, concept: FsrsConceptEntity)

    suspend fun adjustErrorFamilyCount(
        profileName: String,
        errorFamilyId: String,
        delta: Int,
        nowEpochMs: Long = System.currentTimeMillis()
    )

    suspend fun replaceProfileProgressSnapshot(
        profileName: String,
        lastTrackId: TrackId,
        lastLessonId: String?,
        lessonStates: List<LessonStateEntity>,
        stepCompletions: List<StepCompletionEntity>,
        nowEpochMs: Long = System.currentTimeMillis()
    )

    suspend fun resetProfileProgress(
        profileName: String,
        nowEpochMs: Long = System.currentTimeMillis()
    )

    suspend fun resetProfileCoachAndStreak(profileName: String)
}

/**
 * Room-backed offline-first implementation of [LocalLearningRepository].
 * Keeps all multi-table mutations atomic via [StepLearnDatabase.withTransaction].
 */
class RoomLocalLearningRepository(
    private val database: StepLearnDatabase,
    private val userProgressDao: UserProgressDao = database.userProgressDao(),
    private val lessonStateDao: LessonStateDao = database.lessonStateDao(),
    private val streakDao: StreakDao = database.streakDao()
) : LocalLearningRepository {

    constructor(context: Context) : this(StepLearnDatabase.getInstance(context))

    override fun observeAllProfileNames(): Flow<List<String>> {
        return userProgressDao.observeAllProfiles().map { profiles ->
            profiles.map { it.profileName }
        }
    }

    override fun observeUserProgress(profileName: String): Flow<UserProgressEntity?> {
        return userProgressDao.observeUserProgress(normalizeProfile(profileName))
    }

    override fun observeProgressSnapshot(profileName: String): Flow<LocalProgressSnapshot> {
        val safeProfile = normalizeProfile(profileName)
        return combine(
            userProgressDao.observeAllProfiles(),
            userProgressDao.observeUserProgress(safeProfile),
            lessonStateDao.observeLessonStates(safeProfile),
            lessonStateDao.observeStepCompletions(safeProfile),
            observeTrackCompletionCounts(safeProfile)
        ) { allProfiles, activeProfile, lessonStates, stepCompletions, trackCounts ->
            val profiles = allProfiles.map { it.profileName }.toMutableSet().apply {
                add(LocalProgressSnapshot.DEFAULT_PROFILE_NAME)
                add(safeProfile)
            }.toList().sorted()

            val completedLessons = lessonStates
                .asSequence()
                .filter { it.isCompleted }
                .map { it.lessonId }
                .toSet()

            val completedSteps = stepCompletions
                .asSequence()
                .map { it.toStepKey() }
                .toSet()

            val drafts = buildMap {
                lessonStates.forEach { state ->
                    val code = state.savedDraftCode
                    if (!code.isNullOrEmpty()) {
                        put(state.lessonId, code)
                    }
                }
            }

            val totalSteps = activeProfile?.totalCompletedSteps?.takeIf { it > 0 } ?: completedSteps.size
            val totalLessons = activeProfile?.totalCompletedLessons?.takeIf { it > 0 } ?: completedLessons.size
            val earnedStars = activeProfile?.earnedStars?.takeIf { it > 0 }
                ?: (completedSteps.size + completedLessons.size * 2)

            LocalProgressSnapshot(
                profileName = safeProfile,
                availableProfiles = profiles,
                lastTrackId = TrackId.fromId(activeProfile?.lastTrackId),
                lastLessonId = activeProfile?.lastLessonId,
                totalCompletedSteps = totalSteps,
                totalCompletedLessons = totalLessons,
                earnedStars = earnedStars,
                lessonStates = lessonStates,
                completedLessonIds = completedLessons,
                completedStepKeys = completedSteps,
                savedDrafts = drafts,
                completedCountByTrack = trackCounts
            )
        }
    }

    override fun observeLessonDetail(profileName: String, lessonId: String): Flow<LocalLessonDetailSnapshot> {
        val safeProfile = normalizeProfile(profileName)
        return combine(
            lessonStateDao.observeLessonState(safeProfile, lessonId),
            lessonStateDao.observeStepCompletionsForLesson(safeProfile, lessonId)
        ) { lessonState, steps ->
            LocalLessonDetailSnapshot(
                lessonId = lessonId,
                lessonState = lessonState,
                completedSteps = steps
            )
        }
    }

    override fun observeTrackCompletionCounts(profileName: String): Flow<Map<TrackId, Int>> {
        val safeProfile = normalizeProfile(profileName)
        return lessonStateDao.observeCompletedLessonsCountByTrack(safeProfile).map { rows ->
            rows.associate { TrackId.fromId(it.trackId) to it.completedCount }
        }
    }

    override fun observeStreakSnapshot(
        profileName: String,
        recentDaysLimit: Int
    ): Flow<LocalStreakSnapshot> {
        val safeProfile = normalizeProfile(profileName)
        return combine(
            streakDao.observeStreak(safeProfile),
            streakDao.observeRecentDailyActivity(safeProfile, recentDaysLimit.coerceAtLeast(1))
        ) { streak, dailyLog ->
            LocalStreakSnapshot(
                profileName = safeProfile,
                currentStreakDays = (streak?.currentStreakDays ?: 1).coerceAtLeast(1),
                longestStreakDays = (streak?.longestStreakDays ?: 1).coerceAtLeast(1),
                totalActiveDays = (streak?.totalActiveDays ?: 0).coerceAtLeast(0),
                lastActiveEpochDay = streak?.lastActiveEpochDay ?: 0L,
                microDrillBonusStars = (streak?.microDrillBonusStars ?: 0).coerceAtLeast(0),
                microDrillsCompleted = (streak?.microDrillsCompleted ?: 0).coerceAtLeast(0),
                recentDailyActivity = dailyLog
            )
        }
    }

    override fun observeFsrsConcepts(profileName: String): Flow<List<FsrsConceptEntity>> {
        return userProgressDao.observeFsrsConcepts(normalizeProfile(profileName))
    }

    override fun observeErrorFamilyStats(profileName: String): Flow<List<ErrorFamilyStatEntity>> {
        return userProgressDao.observeErrorFamilyStats(normalizeProfile(profileName))
    }

    override suspend fun ensureProfile(profileName: String) {
        val safeProfile = normalizeProfile(profileName)
        userProgressDao.ensureUserProgressExists(UserProgressEntity(profileName = safeProfile))
    }

    override suspend fun recordLessonOpened(
        profileName: String,
        trackId: TrackId,
        lessonId: String,
        nowEpochMs: Long
    ) {
        val safeProfile = normalizeProfile(profileName)
        database.withTransaction {
            userProgressDao.ensureUserProgressExists(
                UserProgressEntity(
                    profileName = safeProfile,
                    lastTrackId = trackId.id,
                    lastLessonId = lessonId,
                    updatedAtEpochMs = nowEpochMs
                )
            )
            userProgressDao.updateLastOpened(
                profileName = safeProfile,
                trackId = trackId.id,
                lessonId = lessonId,
                updatedAtEpochMs = nowEpochMs
            )
            val existing = lessonStateDao.getLessonStateOnce(safeProfile, lessonId)
            if (existing == null) {
                lessonStateDao.upsertLessonState(
                    LessonStateEntity(
                        profileName = safeProfile,
                        lessonId = lessonId,
                        trackId = trackId.id,
                        lastOpenedEpochMs = nowEpochMs
                    )
                )
            } else {
                lessonStateDao.upsertLessonState(
                    existing.copy(
                        trackId = trackId.id,
                        lastOpenedEpochMs = nowEpochMs
                    )
                )
            }
        }
    }

    override suspend fun saveLessonDraft(
        profileName: String,
        trackId: TrackId,
        lessonId: String,
        code: String,
        nowEpochMs: Long
    ) {
        val safeProfile = normalizeProfile(profileName)
        database.withTransaction {
            userProgressDao.ensureUserProgressExists(
                UserProgressEntity(
                    profileName = safeProfile,
                    lastTrackId = trackId.id,
                    lastLessonId = lessonId,
                    updatedAtEpochMs = nowEpochMs
                )
            )
            val existing = lessonStateDao.getLessonStateOnce(safeProfile, lessonId)
            lessonStateDao.upsertLessonState(
                (existing ?: LessonStateEntity(
                    profileName = safeProfile,
                    lessonId = lessonId,
                    trackId = trackId.id
                )).copy(
                    trackId = trackId.id,
                    savedDraftCode = code,
                    lastOpenedEpochMs = nowEpochMs
                )
            )
        }
    }

    override suspend fun markStepCompleted(
        profileName: String,
        trackId: TrackId,
        lessonId: String,
        stepId: String,
        allStepsComplete: Boolean,
        totalStepsCount: Int,
        hintsUsed: Int,
        nowEpochMs: Long
    ) {
        val safeProfile = normalizeProfile(profileName)
        database.withTransaction {
            userProgressDao.ensureUserProgressExists(
                UserProgressEntity(
                    profileName = safeProfile,
                    lastTrackId = trackId.id,
                    lastLessonId = lessonId,
                    updatedAtEpochMs = nowEpochMs
                )
            )
            lessonStateDao.upsertStepCompletion(
                StepCompletionEntity(
                    profileName = safeProfile,
                    lessonId = lessonId,
                    stepId = stepId,
                    trackId = trackId.id,
                    hintsUsed = hintsUsed.coerceAtLeast(0),
                    completedAtEpochMs = nowEpochMs
                )
            )
            val doneStepsCount = lessonStateDao.countCompletedStepsForLesson(safeProfile, lessonId)
            val existing = lessonStateDao.getLessonStateOnce(safeProfile, lessonId)
            val isNowCompleted = (existing?.isCompleted == true) || allStepsComplete
            val resolvedTotal = maxOf(totalStepsCount, existing?.totalStepsCount ?: 0, doneStepsCount)

            lessonStateDao.upsertLessonState(
                LessonStateEntity(
                    profileName = safeProfile,
                    lessonId = lessonId,
                    trackId = trackId.id,
                    isCompleted = isNowCompleted,
                    completedStepsCount = doneStepsCount,
                    totalStepsCount = resolvedTotal,
                    savedDraftCode = existing?.savedDraftCode,
                    lastOpenedEpochMs = nowEpochMs,
                    completedAtEpochMs = if (isNowCompleted) existing?.completedAtEpochMs ?: nowEpochMs else null
                )
            )
            syncAggregateCountersLocked(safeProfile, nowEpochMs)
        }
    }

    override suspend fun recordDailyStreakActivity(
        profileName: String,
        stepsDelta: Int,
        lessonsDelta: Int,
        drillsDelta: Int,
        bonusStarsDelta: Int,
        nowEpochMs: Long
    ): StreakEntity {
        val safeProfile = normalizeProfile(profileName)
        return database.withTransaction {
            userProgressDao.ensureUserProgressExists(UserProgressEntity(profileName = safeProfile))

            val today = nowEpochMs / MILLIS_PER_DAY
            val existing = streakDao.getStreakOnce(safeProfile)
            val lastDay = existing?.lastActiveEpochDay ?: 0L
            val currentStreak = (existing?.currentStreakDays ?: 0).coerceAtLeast(0)

            val nextStreak = when {
                lastDay == 0L -> 1
                lastDay == today -> currentStreak.coerceAtLeast(1)
                today - lastDay == 1L -> currentStreak + 1
                else -> 1
            }
            val nextLongest = maxOf(existing?.longestStreakDays ?: 1, nextStreak)
            val isNewActiveDay = lastDay != today
            val nextTotalActiveDays = (existing?.totalActiveDays ?: 0) + if (isNewActiveDay) 1 else 0

            val updatedStreak = StreakEntity(
                profileName = safeProfile,
                currentStreakDays = nextStreak,
                longestStreakDays = nextLongest,
                lastActiveEpochDay = today,
                totalActiveDays = nextTotalActiveDays,
                microDrillBonusStars = (existing?.microDrillBonusStars ?: 0) + bonusStarsDelta.coerceAtLeast(0),
                microDrillsCompleted = (existing?.microDrillsCompleted ?: 0) + drillsDelta.coerceAtLeast(0),
                updatedAtEpochMs = nowEpochMs
            )
            streakDao.upsertStreak(updatedStreak)

            val existingDay = streakDao.getDailyActivityOnce(safeProfile, today)
            streakDao.upsertDailyActivity(
                DailyActivityEntity(
                    profileName = safeProfile,
                    epochDay = today,
                    stepsCompleted = (existingDay?.stepsCompleted ?: 0) + stepsDelta.coerceAtLeast(0),
                    lessonsCompleted = (existingDay?.lessonsCompleted ?: 0) + lessonsDelta.coerceAtLeast(0),
                    drillsAnswered = (existingDay?.drillsAnswered ?: 0) + drillsDelta.coerceAtLeast(0),
                    lastActivityEpochMs = nowEpochMs
                )
            )
            updatedStreak
        }
    }

    override suspend fun getFsrsConceptOnce(profileName: String, conceptId: String): FsrsConceptEntity? {
        return userProgressDao.getFsrsConceptOnce(normalizeProfile(profileName), conceptId)
    }

    override suspend fun upsertFsrsConcept(profileName: String, concept: FsrsConceptEntity) {
        val safeProfile = normalizeProfile(profileName)
        database.withTransaction {
            userProgressDao.ensureUserProgressExists(UserProgressEntity(profileName = safeProfile))
            userProgressDao.upsertFsrsConcept(concept.copy(profileName = safeProfile))
        }
    }

    override suspend fun adjustErrorFamilyCount(
        profileName: String,
        errorFamilyId: String,
        delta: Int,
        nowEpochMs: Long
    ) {
        val safeProfile = normalizeProfile(profileName)
        database.withTransaction {
            userProgressDao.ensureUserProgressExists(UserProgressEntity(profileName = safeProfile))
            val prev = userProgressDao.getErrorFamilyStatOnce(safeProfile, errorFamilyId)?.occurrenceCount ?: 0
            val next = (prev + delta).coerceAtLeast(0)
            userProgressDao.upsertErrorFamilyStat(
                ErrorFamilyStatEntity(
                    profileName = safeProfile,
                    errorFamilyId = errorFamilyId,
                    occurrenceCount = next,
                    updatedAtEpochMs = nowEpochMs
                )
            )
        }
    }

    override suspend fun replaceProfileProgressSnapshot(
        profileName: String,
        lastTrackId: TrackId,
        lastLessonId: String?,
        lessonStates: List<LessonStateEntity>,
        stepCompletions: List<StepCompletionEntity>,
        nowEpochMs: Long
    ) {
        val safeProfile = normalizeProfile(profileName)
        val completedLessonsCount = lessonStates.count { it.isCompleted }
        val completedStepsCount = stepCompletions.size
        database.withTransaction {
            userProgressDao.upsertUserProgress(
                UserProgressEntity(
                    profileName = safeProfile,
                    lastTrackId = lastTrackId.id,
                    lastLessonId = lastLessonId,
                    totalCompletedSteps = completedStepsCount,
                    totalCompletedLessons = completedLessonsCount,
                    earnedStars = completedStepsCount + (completedLessonsCount * 2),
                    updatedAtEpochMs = nowEpochMs
                )
            )
            lessonStateDao.deleteStepCompletionsForProfile(safeProfile)
            lessonStateDao.deleteLessonStatesForProfile(safeProfile)
            if (lessonStates.isNotEmpty()) {
                lessonStateDao.upsertLessonStates(lessonStates.map { it.copy(profileName = safeProfile) })
            }
            if (stepCompletions.isNotEmpty()) {
                lessonStateDao.upsertStepCompletions(stepCompletions.map { it.copy(profileName = safeProfile) })
            }
        }
    }

    override suspend fun resetProfileProgress(profileName: String, nowEpochMs: Long) {
        val safeProfile = normalizeProfile(profileName)
        database.withTransaction {
            lessonStateDao.deleteStepCompletionsForProfile(safeProfile)
            lessonStateDao.deleteLessonStatesForProfile(safeProfile)
            val existing = userProgressDao.getUserProgressOnce(safeProfile)
            if (existing != null) {
                userProgressDao.upsertUserProgress(
                    existing.copy(
                        lastTrackId = TrackId.HTML.id,
                        lastLessonId = null,
                        totalCompletedSteps = 0,
                        totalCompletedLessons = 0,
                        earnedStars = 0,
                        updatedAtEpochMs = nowEpochMs
                    )
                )
            }
        }
    }

    override suspend fun resetProfileCoachAndStreak(profileName: String) {
        val safeProfile = normalizeProfile(profileName)
        database.withTransaction {
            userProgressDao.deleteFsrsConceptsForProfile(safeProfile)
            userProgressDao.deleteErrorFamilyStatsForProfile(safeProfile)
            streakDao.deleteStreakForProfile(safeProfile)
            streakDao.deleteDailyActivityForProfile(safeProfile)
        }
    }

    private suspend fun syncAggregateCountersLocked(profileName: String, nowEpochMs: Long) {
        val totalSteps = lessonStateDao.countTotalCompletedSteps(profileName)
        val totalLessons = lessonStateDao.countCompletedLessons(profileName)
        val stars = totalSteps + (totalLessons * 2)
        userProgressDao.updateAggregateCounters(
            profileName = profileName,
            completedSteps = totalSteps,
            completedLessons = totalLessons,
            earnedStars = stars,
            updatedAtEpochMs = nowEpochMs
        )
    }

    private fun normalizeProfile(raw: String): String {
        return raw.trim().ifBlank { LocalProgressSnapshot.DEFAULT_PROFILE_NAME }.take(28)
    }

    companion object {
        const val MILLIS_PER_DAY = 86_400_000L
    }
}
