package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Offline-first Room SQLite database storing [UserProgressEntity], [LessonStateEntity],
 * [StreakEntity], granular step completions, daily activity logs, FSRS concept memory,
 * and error telemetry.
 */
@Database(
    entities = [
        UserProgressEntity::class,
        LessonStateEntity::class,
        StepCompletionEntity::class,
        StreakEntity::class,
        DailyActivityEntity::class,
        FsrsConceptEntity::class,
        ErrorFamilyStatEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class StepLearnDatabase : RoomDatabase() {

    abstract fun userProgressDao(): UserProgressDao
    abstract fun lessonStateDao(): LessonStateDao
    abstract fun streakDao(): StreakDao

    companion object {
        private const val DATABASE_NAME = "steplearn_offline.db"

        @Volatile
        private var INSTANCE: StepLearnDatabase? = null

        fun getInstance(context: Context): StepLearnDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StepLearnDatabase::class.java,
                    DATABASE_NAME
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        /**
         * Creates an isolated in-memory Room database for deterministic local JVM / Robolectric tests.
         */
        fun buildInMemory(context: Context): StepLearnDatabase {
            return Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                StepLearnDatabase::class.java
            )
                .allowMainThreadQueries()
                .build()
        }
    }
}
