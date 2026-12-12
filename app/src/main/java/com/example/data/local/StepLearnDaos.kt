package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * DAO for [UserProgressEntity], FSRS concept memory, and error-family telemetry.
 */
@Dao
interface UserProgressDao {

    @Query("SELECT * FROM user_progress ORDER BY profile_name ASC")
    fun observeAllProfiles(): Flow<List<UserProgressEntity>>

    @Query("SELECT * FROM user_progress WHERE profile_name = :profileName LIMIT 1")
    fun observeUserProgress(profileName: String): Flow<UserProgressEntity?>

    @Query("SELECT * FROM user_progress WHERE profile_name = :profileName LIMIT 1")
    suspend fun getUserProgressOnce(profileName: String): UserProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserProgress(progress: UserProgressEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun ensureUserProgressExists(progress: UserProgressEntity): Long

    @Query(
        """
        UPDATE user_progress
        SET last_track_id = :trackId,
            last_lesson_id = :lessonId,
            updated_at_epoch_ms = :updatedAtEpochMs
        WHERE profile_name = :profileName
        """
    )
    suspend fun updateLastOpened(
        profileName: String,
        trackId: String,
        lessonId: String,
        updatedAtEpochMs: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE user_progress
        SET total_completed_steps = :completedSteps,
            total_completed_lessons = :completedLessons,
            earned_stars = :earnedStars,
            updated_at_epoch_ms = :updatedAtEpochMs
        WHERE profile_name = :profileName
        """
    )
    suspend fun updateAggregateCounters(
        profileName: String,
        completedSteps: Int,
        completedLessons: Int,
        earnedStars: Int,
        updatedAtEpochMs: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM user_progress WHERE profile_name = :profileName")
    suspend fun deleteUserProgress(profileName: String)

    // FSRS Concept Memory
    @Query("SELECT * FROM fsrs_concepts WHERE profile_name = :profileName ORDER BY due_epoch_ms ASC")
    fun observeFsrsConcepts(profileName: String): Flow<List<FsrsConceptEntity>>

    @Query(
        """
        SELECT * FROM fsrs_concepts
        WHERE profile_name = :profileName AND concept_id = :conceptId
        LIMIT 1
        """
    )
    suspend fun getFsrsConceptOnce(profileName: String, conceptId: String): FsrsConceptEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFsrsConcept(concept: FsrsConceptEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFsrsConcepts(concepts: List<FsrsConceptEntity>)

    @Query("DELETE FROM fsrs_concepts WHERE profile_name = :profileName")
    suspend fun deleteFsrsConceptsForProfile(profileName: String)

    // Error Family Telemetry
    @Query("SELECT * FROM error_family_stats WHERE profile_name = :profileName AND occurrence_count > 0")
    fun observeErrorFamilyStats(profileName: String): Flow<List<ErrorFamilyStatEntity>>

    @Query(
        """
        SELECT * FROM error_family_stats
        WHERE profile_name = :profileName AND error_family_id = :errorFamilyId
        LIMIT 1
        """
    )
    suspend fun getErrorFamilyStatOnce(profileName: String, errorFamilyId: String): ErrorFamilyStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertErrorFamilyStat(stat: ErrorFamilyStatEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertErrorFamilyStats(stats: List<ErrorFamilyStatEntity>)

    @Query("DELETE FROM error_family_stats WHERE profile_name = :profileName")
    suspend fun deleteErrorFamilyStatsForProfile(profileName: String)
}

/**
 * DAO for [LessonStateEntity] (completion states, step counters, saved drafts)
 * and granular [StepCompletionEntity] records.
 */
@Dao
interface LessonStateDao {

    @Query("SELECT * FROM lesson_states WHERE profile_name = :profileName ORDER BY last_opened_epoch_ms DESC")
    fun observeLessonStates(profileName: String): Flow<List<LessonStateEntity>>

    @Query("SELECT lesson_id FROM lesson_states WHERE profile_name = :profileName AND is_completed = 1")
    fun observeCompletedLessonIds(profileName: String): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM lesson_states WHERE profile_name = :profileName AND is_completed = 1")
    suspend fun countCompletedLessons(profileName: String): Int

    @Query(
        """
        SELECT * FROM lesson_states
        WHERE profile_name = :profileName AND lesson_id = :lessonId
        LIMIT 1
        """
    )
    fun observeLessonState(profileName: String, lessonId: String): Flow<LessonStateEntity?>

    @Query(
        """
        SELECT * FROM lesson_states
        WHERE profile_name = :profileName AND lesson_id = :lessonId
        LIMIT 1
        """
    )
    suspend fun getLessonStateOnce(profileName: String, lessonId: String): LessonStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLessonState(entity: LessonStateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLessonStates(entities: List<LessonStateEntity>)

    @Query(
        """
        SELECT track_id, COUNT(*) AS completed_count
        FROM lesson_states
        WHERE profile_name = :profileName AND is_completed = 1
        GROUP BY track_id
        """
    )
    fun observeCompletedLessonsCountByTrack(profileName: String): Flow<List<TrackCompletionCount>>

    @Query("SELECT * FROM step_completions WHERE profile_name = :profileName")
    fun observeStepCompletions(profileName: String): Flow<List<StepCompletionEntity>>

    @Query(
        """
        SELECT * FROM step_completions
        WHERE profile_name = :profileName AND lesson_id = :lessonId
        ORDER BY completed_at_epoch_ms ASC
        """
    )
    fun observeStepCompletionsForLesson(profileName: String, lessonId: String): Flow<List<StepCompletionEntity>>

    @Query("SELECT COUNT(*) FROM step_completions WHERE profile_name = :profileName")
    suspend fun countTotalCompletedSteps(profileName: String): Int

    @Query(
        """
        SELECT COUNT(*) FROM step_completions
        WHERE profile_name = :profileName AND lesson_id = :lessonId
        """
    )
    suspend fun countCompletedStepsForLesson(profileName: String, lessonId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStepCompletion(entity: StepCompletionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStepCompletions(entities: List<StepCompletionEntity>)

    @Query("DELETE FROM lesson_states WHERE profile_name = :profileName")
    suspend fun deleteLessonStatesForProfile(profileName: String)

    @Query("DELETE FROM step_completions WHERE profile_name = :profileName")
    suspend fun deleteStepCompletionsForProfile(profileName: String)
}

/**
 * DAO for [StreakEntity] and [DailyActivityEntity] offline learning streaks and history.
 */
@Dao
interface StreakDao {

    @Query("SELECT * FROM streaks WHERE profile_name = :profileName LIMIT 1")
    fun observeStreak(profileName: String): Flow<StreakEntity?>

    @Query("SELECT * FROM streaks WHERE profile_name = :profileName LIMIT 1")
    suspend fun getStreakOnce(profileName: String): StreakEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStreak(streak: StreakEntity)

    @Query("DELETE FROM streaks WHERE profile_name = :profileName")
    suspend fun deleteStreakForProfile(profileName: String)

    @Query(
        """
        SELECT * FROM daily_activity_log
        WHERE profile_name = :profileName
        ORDER BY epoch_day DESC
        LIMIT :limit
        """
    )
    fun observeRecentDailyActivity(profileName: String, limit: Int = 30): Flow<List<DailyActivityEntity>>

    @Query(
        """
        SELECT * FROM daily_activity_log
        WHERE profile_name = :profileName AND epoch_day = :epochDay
        LIMIT 1
        """
    )
    suspend fun getDailyActivityOnce(profileName: String, epochDay: Long): DailyActivityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyActivity(activity: DailyActivityEntity)

    @Query("DELETE FROM daily_activity_log WHERE profile_name = :profileName")
    suspend fun deleteDailyActivityForProfile(profileName: String)
}
