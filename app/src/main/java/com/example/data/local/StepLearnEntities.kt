package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.TrackId

/**
 * Primary offline-first user progress entity storing each learner profile's
 * active pointer (last track/lesson) and aggregate progress counters.
 */
@Entity(tableName = "user_progress")
data class UserProgressEntity(
    @PrimaryKey
    @ColumnInfo(name = "profile_name")
    val profileName: String,
    @ColumnInfo(name = "last_track_id")
    val lastTrackId: String = TrackId.HTML.id,
    @ColumnInfo(name = "last_lesson_id")
    val lastLessonId: String? = null,
    @ColumnInfo(name = "total_completed_steps")
    val totalCompletedSteps: Int = 0,
    @ColumnInfo(name = "total_completed_lessons")
    val totalCompletedLessons: Int = 0,
    @ColumnInfo(name = "earned_stars")
    val earnedStars: Int = 0,
    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

/**
 * Tracks per-lesson completion state, step progress counters, and latest saved code draft.
 */
@Entity(
    tableName = "lesson_states",
    primaryKeys = ["profile_name", "lesson_id"],
    foreignKeys = [
        ForeignKey(
            entity = UserProgressEntity::class,
            parentColumns = ["profile_name"],
            childColumns = ["profile_name"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["profile_name"]),
        Index(value = ["profile_name", "track_id"]),
        Index(value = ["profile_name", "is_completed"])
    ]
)
data class LessonStateEntity(
    @ColumnInfo(name = "profile_name")
    val profileName: String,
    @ColumnInfo(name = "lesson_id")
    val lessonId: String,
    @ColumnInfo(name = "track_id")
    val trackId: String,
    @ColumnInfo(name = "is_completed")
    val isCompleted: Boolean = false,
    @ColumnInfo(name = "completed_steps_count")
    val completedStepsCount: Int = 0,
    @ColumnInfo(name = "total_steps_count")
    val totalStepsCount: Int = 0,
    @ColumnInfo(name = "saved_draft_code")
    val savedDraftCode: String? = null,
    @ColumnInfo(name = "last_opened_epoch_ms")
    val lastOpenedEpochMs: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "completed_at_epoch_ms")
    val completedAtEpochMs: Long? = null
)

/**
 * Tracks granular completion of every individual step within a lesson.
 */
@Entity(
    tableName = "step_completions",
    primaryKeys = ["profile_name", "lesson_id", "step_id"],
    foreignKeys = [
        ForeignKey(
            entity = UserProgressEntity::class,
            parentColumns = ["profile_name"],
            childColumns = ["profile_name"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["profile_name"]),
        Index(value = ["profile_name", "lesson_id"])
    ]
)
data class StepCompletionEntity(
    @ColumnInfo(name = "profile_name")
    val profileName: String,
    @ColumnInfo(name = "lesson_id")
    val lessonId: String,
    @ColumnInfo(name = "step_id")
    val stepId: String,
    @ColumnInfo(name = "track_id")
    val trackId: String,
    @ColumnInfo(name = "hints_used")
    val hintsUsed: Int = 0,
    @ColumnInfo(name = "completed_at_epoch_ms")
    val completedAtEpochMs: Long = System.currentTimeMillis()
) {
    /** Canonical composite key matching `LearnerState.completedStepKeys`. */
    fun toStepKey(): String = "$lessonId::$stepId"
}

/**
 * Stores daily learning streak statistics and micro-drill rewards for each learner profile.
 */
@Entity(
    tableName = "streaks",
    foreignKeys = [
        ForeignKey(
            entity = UserProgressEntity::class,
            parentColumns = ["profile_name"],
            childColumns = ["profile_name"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class StreakEntity(
    @PrimaryKey
    @ColumnInfo(name = "profile_name")
    val profileName: String,
    @ColumnInfo(name = "current_streak_days")
    val currentStreakDays: Int = 1,
    @ColumnInfo(name = "longest_streak_days")
    val longestStreakDays: Int = 1,
    @ColumnInfo(name = "last_active_epoch_day")
    val lastActiveEpochDay: Long = 0L,
    @ColumnInfo(name = "total_active_days")
    val totalActiveDays: Int = 0,
    @ColumnInfo(name = "micro_drill_bonus_stars")
    val microDrillBonusStars: Int = 0,
    @ColumnInfo(name = "micro_drills_completed")
    val microDrillsCompleted: Int = 0,
    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

/**
 * Daily activity ledger recording steps, lessons, and drills completed per UTC epoch day.
 */
@Entity(
    tableName = "daily_activity_log",
    primaryKeys = ["profile_name", "epoch_day"],
    foreignKeys = [
        ForeignKey(
            entity = UserProgressEntity::class,
            parentColumns = ["profile_name"],
            childColumns = ["profile_name"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["profile_name", "epoch_day"])
    ]
)
data class DailyActivityEntity(
    @ColumnInfo(name = "profile_name")
    val profileName: String,
    @ColumnInfo(name = "epoch_day")
    val epochDay: Long,
    @ColumnInfo(name = "steps_completed")
    val stepsCompleted: Int = 0,
    @ColumnInfo(name = "lessons_completed")
    val lessonsCompleted: Int = 0,
    @ColumnInfo(name = "drills_answered")
    val drillsAnswered: Int = 0,
    @ColumnInfo(name = "last_activity_epoch_ms")
    val lastActivityEpochMs: Long = System.currentTimeMillis()
)

/**
 * Structured FSRS spaced-repetition concept memory stored locally per profile.
 */
@Entity(
    tableName = "fsrs_concepts",
    primaryKeys = ["profile_name", "concept_id"],
    foreignKeys = [
        ForeignKey(
            entity = UserProgressEntity::class,
            parentColumns = ["profile_name"],
            childColumns = ["profile_name"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["profile_name"]),
        Index(value = ["profile_name", "due_epoch_ms"])
    ]
)
data class FsrsConceptEntity(
    @ColumnInfo(name = "profile_name")
    val profileName: String,
    @ColumnInfo(name = "concept_id")
    val conceptId: String,
    @ColumnInfo(name = "track_id")
    val trackId: String,
    @ColumnInfo(name = "title_ar")
    val titleAr: String,
    @ColumnInfo(name = "stability_days")
    val stabilityDays: Double = 0.5,
    @ColumnInfo(name = "difficulty")
    val difficulty: Double = 5.0,
    @ColumnInfo(name = "reps")
    val reps: Int = 0,
    @ColumnInfo(name = "lapses")
    val lapses: Int = 0,
    @ColumnInfo(name = "last_review_epoch_ms")
    val lastReviewEpochMs: Long = 0L,
    @ColumnInfo(name = "due_epoch_ms")
    val dueEpochMs: Long = 0L,
    @ColumnInfo(name = "last_error_family_id")
    val lastErrorFamilyId: String? = null
)

/**
 * Normalized per-profile error-family counts powering adaptive Micro-Drills and coaching.
 */
@Entity(
    tableName = "error_family_stats",
    primaryKeys = ["profile_name", "error_family_id"],
    foreignKeys = [
        ForeignKey(
            entity = UserProgressEntity::class,
            parentColumns = ["profile_name"],
            childColumns = ["profile_name"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["profile_name"])
    ]
)
data class ErrorFamilyStatEntity(
    @ColumnInfo(name = "profile_name")
    val profileName: String,
    @ColumnInfo(name = "error_family_id")
    val errorFamilyId: String,
    @ColumnInfo(name = "occurrence_count")
    val occurrenceCount: Int = 0,
    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

/**
 * SQLite projection for completed lesson counts grouped by curriculum track.
 */
data class TrackCompletionCount(
    @ColumnInfo(name = "track_id")
    val trackId: String,
    @ColumnInfo(name = "completed_count")
    val completedCount: Int
)
