package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ProgressRepository
import com.example.data.WeeklyCoachRepository
import com.example.data.local.DailyActivityEntity
import com.example.data.local.ErrorFamilyStatEntity
import com.example.data.local.FsrsConceptEntity
import com.example.data.local.LessonStateEntity
import com.example.data.local.StepCompletionEntity
import com.example.data.local.StepLearnDatabase
import com.example.data.local.StreakEntity
import com.example.data.local.UserProgressEntity
import com.example.engine.ErrorFamily
import com.example.model.TrackId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric + Room in-memory SQLite tests verifying:
 * - UserProgressEntity/UserProgressDao, LessonStateEntity/LessonStateDao, StreakEntity/StreakDao
 * - Foreign key CASCADE cleanup when deleting a learner profile
 * - Multi-day streak progression, longest-streak retention after a gap, and daily activity ledger
 * - ProgressRepository & WeeklyCoachRepository end-to-end offline persistence & JSON backup import
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomPersistenceTest {

    private lateinit var context: Context
    private lateinit var database: StepLearnDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = StepLearnDatabase.buildInMemory(context)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun userProgressDao_persistsProfilesLastOpenedAndCascadesOnDelete() = runTest {
        val userDao = database.userProgressDao()
        val lessonDao = database.lessonStateDao()
        val streakDao = database.streakDao()

        userDao.upsertUserProgress(
            UserProgressEntity(profileName = "عمر", lastTrackId = TrackId.JS.id, lastLessonId = "js-01")
        )
        userDao.updateLastOpened(profileName = "عمر", trackId = TrackId.ANGULAR.id, lessonId = "ng-04-signals")

        val profile = userDao.observeUserProgress("عمر").first()
        assertNotNull(profile)
        assertEquals(TrackId.ANGULAR.id, profile!!.lastTrackId)
        assertEquals("ng-04-signals", profile.lastLessonId)

        // Attach child records across all tables
        lessonDao.upsertLessonState(
            LessonStateEntity(
                profileName = "عمر",
                lessonId = "ng-04-signals",
                trackId = TrackId.ANGULAR.id,
                isCompleted = true,
                completedStepsCount = 3,
                totalStepsCount = 3
            )
        )
        lessonDao.upsertStepCompletion(
            StepCompletionEntity(
                profileName = "عمر",
                lessonId = "ng-04-signals",
                stepId = "step-1",
                trackId = TrackId.ANGULAR.id
            )
        )
        streakDao.upsertStreak(StreakEntity(profileName = "عمر", currentStreakDays = 5, longestStreakDays = 8))
        streakDao.upsertDailyActivity(DailyActivityEntity(profileName = "عمر", epochDay = 20_500L, stepsCompleted = 3))
        userDao.upsertFsrsConcept(
            FsrsConceptEntity(
                profileName = "عمر",
                conceptId = "ng-04-signals",
                trackId = TrackId.ANGULAR.id,
                titleAr = "Signals في Angular 22"
            )
        )
        userDao.upsertErrorFamilyStat(
            ErrorFamilyStatEntity(
                profileName = "عمر",
                errorFamilyId = ErrorFamily.DELIMITER.id,
                occurrenceCount = 2
            )
        )

        // Delete profile -> ForeignKey.CASCADE must wipe all child tables cleanly
        userDao.deleteUserProgress("عمر")
        assertNull(userDao.getUserProgressOnce("عمر"))
        assertTrue(lessonDao.observeLessonStates("عمر").first().isEmpty())
        assertTrue(lessonDao.observeStepCompletions("عمر").first().isEmpty())
        assertNull(streakDao.getStreakOnce("عمر"))
        assertTrue(streakDao.observeRecentDailyActivity("عمر").first().isEmpty())
        assertTrue(userDao.observeFsrsConcepts("عمر").first().isEmpty())
        assertTrue(userDao.observeErrorFamilyStats("عمر").first().isEmpty())
    }

    @Test
    fun lessonStateDao_tracksStepsCompletionStatesDraftsAndPerTrackCounts() = runTest {
        val userDao = database.userProgressDao()
        val lessonDao = database.lessonStateDao()
        val profile = "سارة"
        userDao.ensureUserProgressExists(UserProgressEntity(profileName = profile))

        lessonDao.upsertStepCompletions(
            listOf(
                StepCompletionEntity(profileName = profile, lessonId = "html-01", stepId = "s1", trackId = TrackId.HTML.id),
                StepCompletionEntity(profileName = profile, lessonId = "html-01", stepId = "s2", trackId = TrackId.HTML.id)
            )
        )
        assertEquals(2, lessonDao.countCompletedStepsForLesson(profile, "html-01"))

        lessonDao.upsertLessonStates(
            listOf(
                LessonStateEntity(
                    profileName = profile,
                    lessonId = "html-01",
                    trackId = TrackId.HTML.id,
                    isCompleted = true,
                    completedStepsCount = 2,
                    totalStepsCount = 2,
                    savedDraftCode = "<h1>مرحبًا</h1>"
                ),
                LessonStateEntity(
                    profileName = profile,
                    lessonId = "html-02",
                    trackId = TrackId.HTML.id,
                    isCompleted = true,
                    completedStepsCount = 3,
                    totalStepsCount = 3
                ),
                LessonStateEntity(
                    profileName = profile,
                    lessonId = "cs-01",
                    trackId = TrackId.CSHARP.id,
                    isCompleted = false,
                    completedStepsCount = 1,
                    totalStepsCount = 4,
                    savedDraftCode = "Console.WriteLine(\"Hi\");"
                )
            )
        )

        val completedIds = lessonDao.observeCompletedLessonIds(profile).first().toSet()
        assertEquals(setOf("html-01", "html-02"), completedIds)

        val trackCounts = lessonDao.observeCompletedLessonsCountByTrack(profile).first()
            .associate { it.trackId to it.completedCount }
        assertEquals(2, trackCounts[TrackId.HTML.id])
        assertNull(trackCounts[TrackId.CSHARP.id])

        val csharpDraft = lessonDao.observeLessonState(profile, "cs-01").first()?.savedDraftCode
        assertEquals("Console.WriteLine(\"Hi\");", csharpDraft)
    }

    @Test
    fun streakDaoAndCoachRepo_tracksConsecutiveStreaksLongestRecordGapResetAndDailyLedger() = runTest {
        val coachRepo = WeeklyCoachRepository(context, database)
        val profile = "أحمد"
        val day100 = 100L * WeeklyCoachRepository.MILLIS_PER_DAY + 3_600_000L
        val day101 = 101L * WeeklyCoachRepository.MILLIS_PER_DAY + 7_200_000L
        val day102 = 102L * WeeklyCoachRepository.MILLIS_PER_DAY + 1_800_000L
        val day105 = 105L * WeeklyCoachRepository.MILLIS_PER_DAY + 1_800_000L // 3-day gap

        coachRepo.recordStepOutcome(
            profileName = profile,
            conceptId = "js-01",
            trackId = TrackId.JS,
            titleAr = "المتغيرات",
            passed = false,
            hintsUsed = 1,
            errorFamily = ErrorFamily.DELIMITER,
            nowEpochMs = day100
        )
        coachRepo.recordStepOutcome(
            profileName = profile,
            conceptId = "js-01",
            trackId = TrackId.JS,
            titleAr = "المتغيرات",
            passed = true,
            hintsUsed = 0,
            errorFamily = null,
            lessonCompletedNow = true,
            nowEpochMs = day100 + 60_000L
        )
        coachRepo.recordStepOutcome(
            profileName = profile,
            conceptId = "js-02",
            trackId = TrackId.JS,
            titleAr = "الدوال",
            passed = true,
            hintsUsed = 0,
            errorFamily = null,
            nowEpochMs = day101
        )
        coachRepo.recordMicroDrillSession(
            profileName = profile,
            correctCount = 5,
            totalAnswered = 6,
            weakTrackId = TrackId.JS,
            weakFamily = ErrorFamily.DELIMITER,
            nowEpochMs = day102
        )

        val midState = coachRepo.observeProfile(profile).first()
        assertEquals(3, midState.streakDays)
        assertEquals(3, midState.longestStreakDays)
        assertEquals(3, midState.totalActiveDays)
        assertEquals(5, midState.microDrillBonusStars)
        assertEquals(6, midState.microDrillsCompleted)
        assertFalse(ErrorFamily.DELIMITER in midState.errorFamilyCounts)

        // Day 105 (missed days 103 & 104): current streak resets to 1, longest stays 3, total active becomes 4
        coachRepo.recordStepOutcome(
            profileName = profile,
            conceptId = "sql-01",
            trackId = TrackId.DATABASE,
            titleAr = "SELECT الأساسية",
            passed = true,
            hintsUsed = 1,
            errorFamily = null,
            nowEpochMs = day105
        )

        val afterGap = coachRepo.observeProfile(profile).first()
        assertEquals(1, afterGap.streakDays)
        assertEquals(3, afterGap.longestStreakDays)
        assertEquals(4, afterGap.totalActiveDays)
        assertTrue(afterGap.cards.any { it.conceptId == "sql-01" })

        val dailyHistory = coachRepo.observeRecentDailyActivity(profile, limit = 10).first()
        assertEquals(4, dailyHistory.size)
        assertEquals(105L, dailyHistory.first().epochDay)
        val day100Entry = dailyHistory.first { it.epochDay == 100L }
        assertEquals(1, day100Entry.stepsCompleted)
        assertEquals(1, day100Entry.lessonsCompleted)
    }

    @Test
    fun progressRepository_syncsUserProgressAggregatesDraftsBackupRoundTripAndResetInRoom() = runTest {
        val repo = ProgressRepository(context, database)
        repo.ensureInitializedAndMigrateLegacyIfNeeded()
        repo.switchOrCreateProfile("ليلى")

        repo.recordLastOpened(TrackId.DATABASE, "db-02-where")
        repo.saveDraft("db-02-where", "SELECT * FROM users WHERE active = 1;", TrackId.DATABASE)
        repo.markStepCompleted(
            lessonId = "db-02-where",
            stepId = "step-1",
            allStepsComplete = false,
            trackId = TrackId.DATABASE,
            totalStepsCount = 2
        )
        repo.markStepCompleted(
            lessonId = "db-02-where",
            stepId = "step-2",
            allStepsComplete = true,
            trackId = TrackId.DATABASE,
            totalStepsCount = 2
        )

        val state = repo.learnerState.first()
        assertEquals("ليلى", state.learnerName)
        assertEquals(TrackId.DATABASE, state.lastTrackId)
        assertEquals("db-02-where", state.lastLessonId)
        assertTrue("db-02-where" in state.completedLessonIds)
        assertEquals(setOf("db-02-where::step-1", "db-02-where::step-2"), state.completedStepKeys)
        assertEquals("SELECT * FROM users WHERE active = 1;", state.savedDrafts["db-02-where"])
        assertEquals(4, state.earnedStars)

        // Verify aggregate counters synced directly on UserProgressEntity in SQLite
        val progressRow = database.userProgressDao().getUserProgressOnce("ليلى")
        assertNotNull(progressRow)
        assertEquals(2, progressRow!!.totalCompletedSteps)
        assertEquals(1, progressRow.totalCompletedLessons)
        assertEquals(4, progressRow.earnedStars)

        val trackCounts = repo.observeTrackCompletionCounts("ليلى").first()
        assertEquals(1, trackCounts[TrackId.DATABASE])

        // Export JSON backup -> reset active progress -> re-import cleanly into Room
        val backupJson = repo.exportBackupJson(state)
        repo.resetActiveProgress()
        val cleared = repo.learnerState.first()
        assertTrue(cleared.completedLessonIds.isEmpty())
        assertTrue(cleared.completedStepKeys.isEmpty())
        assertTrue(cleared.savedDrafts.isEmpty())
        assertEquals(0, database.userProgressDao().getUserProgressOnce("ليلى")!!.earnedStars)

        val importResult = repo.importBackupJson(backupJson)
        assertTrue(importResult.isSuccess)
        assertEquals(1, importResult.getOrNull())

        val restored = repo.learnerState.first()
        assertTrue("db-02-where" in restored.completedLessonIds)
        assertEquals(2, restored.completedStepKeys.size)
        assertEquals(TrackId.DATABASE, restored.lastTrackId)
        assertEquals(4, database.userProgressDao().getUserProgressOnce("ليلى")!!.earnedStars)
    }

    @Test
    fun localLearningRepository_exposesReactiveProgressLessonDetailAndStreakSnapshots() = runTest {
        val localRepo = com.example.data.local.RoomLocalLearningRepository(database)
        val profile = "خالد"
        val day200 = 200L * com.example.data.local.RoomLocalLearningRepository.MILLIS_PER_DAY + 10_000L
        val day201 = 201L * com.example.data.local.RoomLocalLearningRepository.MILLIS_PER_DAY + 20_000L

        localRepo.ensureProfile(profile)
        localRepo.recordLessonOpened(profile, TrackId.ANGULAR, "ng-01-signals", nowEpochMs = day200)
        localRepo.saveLessonDraft(profile, TrackId.ANGULAR, "ng-01-signals", "const count = signal(0);", nowEpochMs = day200)
        localRepo.markStepCompleted(
            profileName = profile,
            trackId = TrackId.ANGULAR,
            lessonId = "ng-01-signals",
            stepId = "step-1",
            allStepsComplete = true,
            totalStepsCount = 1,
            hintsUsed = 0,
            nowEpochMs = day200
        )
        localRepo.recordDailyStreakActivity(
            profileName = profile,
            stepsDelta = 1,
            lessonsDelta = 1,
            nowEpochMs = day200
        )
        localRepo.recordDailyStreakActivity(
            profileName = profile,
            drillsDelta = 4,
            bonusStarsDelta = 3,
            nowEpochMs = day201
        )

        val progress = localRepo.observeProgressSnapshot(profile).first()
        assertEquals(profile, progress.profileName)
        assertEquals(TrackId.ANGULAR, progress.lastTrackId)
        assertEquals("ng-01-signals", progress.lastLessonId)
        assertEquals(1, progress.totalCompletedLessons)
        assertEquals(1, progress.totalCompletedSteps)
        assertEquals(3, progress.earnedStars)
        assertEquals(1, progress.completedCountByTrack[TrackId.ANGULAR])
        assertEquals("const count = signal(0);", progress.savedDrafts["ng-01-signals"])

        val lessonDetail = localRepo.observeLessonDetail(profile, "ng-01-signals").first()
        assertTrue(lessonDetail.isCompleted)
        assertEquals(setOf("step-1"), lessonDetail.completedStepIds)
        assertEquals("const count = signal(0);", lessonDetail.savedDraftCode)

        val streak = localRepo.observeStreakSnapshot(profile, recentDaysLimit = 7).first()
        assertEquals(2, streak.currentStreakDays)
        assertEquals(2, streak.longestStreakDays)
        assertEquals(2, streak.totalActiveDays)
        assertEquals(3, streak.microDrillBonusStars)
        assertEquals(4, streak.microDrillsCompleted)
        assertEquals(2, streak.recentDailyActivity.size)
        assertEquals(201L, streak.recentDailyActivity.first().epochDay)
    }
}
