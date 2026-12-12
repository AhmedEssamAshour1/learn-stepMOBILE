package com.example.widget

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.glance.appwidget.updateAll
import com.example.model.TrackId
import kotlinx.coroutines.flow.first

private val Context.widgetSnapshotStore: DataStore<Preferences> by preferencesDataStore(
    name = "steplearn_widget_snapshot"
)

data class WidgetSnapshot(
    val streakDays: Int = 1,
    val totalStars: Int = 0,
    val trackId: TrackId = TrackId.HTML,
    val lessonId: String = "html-01-introduction",
    val lessonTitle: String = "مقدمة في HTML وبنية صفحات الويب",
    val stepTitle: String = "ابدأ أول خطوة عملية"
)

data class LessonDeepLinkTarget(
    val trackId: TrackId,
    val lessonId: String?
)

/**
 * Pure deep-link URI builder & parser shared between the Glance Home Widget and MainActivity.
 * Format: `steplearn://lesson/<trackId>/<lessonId>`
 */
object StepLearnDeepLink {
    const val SCHEME = "steplearn"
    const val HOST_LESSON = "lesson"
    const val EXTRA_TRACK_ID = "extra_steplearn_track_id"
    const val EXTRA_LESSON_ID = "extra_steplearn_lesson_id"

    fun buildLessonUriString(trackId: TrackId, lessonId: String?): String {
        val safeLesson = lessonId?.trim().orEmpty()
        return if (safeLesson.isNotEmpty()) {
            "$SCHEME://$HOST_LESSON/${trackId.id}/$safeLesson"
        } else {
            "$SCHEME://$HOST_LESSON/${trackId.id}"
        }
    }

    fun buildLessonUri(trackId: TrackId, lessonId: String?): Uri {
        return Uri.parse(buildLessonUriString(trackId, lessonId))
    }

    fun parseUriString(rawUri: String?): LessonDeepLinkTarget? {
        if (rawUri.isNullOrBlank()) return null
        val prefix = "$SCHEME://$HOST_LESSON/"
        if (!rawUri.startsWith(prefix)) return null
        val rest = rawUri.removePrefix(prefix).trim('/')
        if (rest.isBlank()) return null
        val parts = rest.split('/')
        val track = TrackId.fromId(parts[0])
        val lessonId = parts.getOrNull(1)?.takeIf { it.isNotBlank() }
        return LessonDeepLinkTarget(trackId = track, lessonId = lessonId)
    }
}

/**
 * Offline DataStore bridge keeping the Jetpack Glance Home Screen Widget up to date
 * whenever stars, streak, or the active "خطوتك التالية" lesson changes.
 */
object StepLearnWidgetStore {

    private val streakKey = intPreferencesKey("widget_streak_days")
    private val starsKey = intPreferencesKey("widget_total_stars")
    private val trackIdKey = stringPreferencesKey("widget_track_id")
    private val lessonIdKey = stringPreferencesKey("widget_lesson_id")
    private val lessonTitleKey = stringPreferencesKey("widget_lesson_title")
    private val stepTitleKey = stringPreferencesKey("widget_step_title")

    suspend fun saveAndRefresh(context: Context, snapshot: WidgetSnapshot) {
        context.widgetSnapshotStore.edit { prefs ->
            prefs[streakKey] = snapshot.streakDays.coerceAtLeast(1)
            prefs[starsKey] = snapshot.totalStars.coerceAtLeast(0)
            prefs[trackIdKey] = snapshot.trackId.id
            prefs[lessonIdKey] = snapshot.lessonId
            prefs[lessonTitleKey] = snapshot.lessonTitle
            prefs[stepTitleKey] = snapshot.stepTitle
        }
        runCatching {
            StepLearnGlanceWidget().updateAll(context)
        }
    }

    suspend fun readSnapshot(context: Context): WidgetSnapshot {
        return runCatching {
            val prefs = context.widgetSnapshotStore.data.first()
            WidgetSnapshot(
                streakDays = prefs[streakKey] ?: 1,
                totalStars = prefs[starsKey] ?: 0,
                trackId = TrackId.fromId(prefs[trackIdKey]),
                lessonId = prefs[lessonIdKey] ?: "html-01-introduction",
                lessonTitle = prefs[lessonTitleKey] ?: "مقدمة في HTML وبنية صفحات الويب",
                stepTitle = prefs[stepTitleKey] ?: "ابدأ أول خطوة عملية"
            )
        }.getOrDefault(WidgetSnapshot())
    }
}
