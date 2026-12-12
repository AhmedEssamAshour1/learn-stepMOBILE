package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.LessonStateEntity
import com.example.data.local.LocalLearningRepository
import com.example.data.local.LocalLessonDetailSnapshot
import com.example.data.local.LocalProgressSnapshot
import com.example.data.local.RoomLocalLearningRepository
import com.example.data.local.StepCompletionEntity
import com.example.data.local.StepLearnDatabase
import com.example.model.LearnerState
import com.example.model.TrackId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.stepLearnDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "steplearn_learner_prefs"
)

/**
 * High-level learner state repository composing [LocalLearningRepository] (Room SQLite)
 * with Preferences DataStore (UI theme, typography, language, haptics, and layout settings).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ProgressRepository(
    private val context: Context,
    private val localRepository: LocalLearningRepository
) {

    constructor(
        context: Context,
        database: StepLearnDatabase = StepLearnDatabase.getInstance(context)
    ) : this(context, RoomLocalLearningRepository(database))

    private object Keys {
        val ACTIVE_LEARNER = stringPreferencesKey("active_learner")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DESIGN_LANGUAGE = stringPreferencesKey("design_language")
        val FONT_FAMILY = stringPreferencesKey("font_family")
        val CODE_FONT_FAMILY = stringPreferencesKey("code_font_family")
        val FONT_SIZE = stringPreferencesKey("font_size")
        val LAYOUT_DENSITY = stringPreferencesKey("layout_density")
        val LANGUAGE = stringPreferencesKey("language")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val EDITOR_LAYOUT = stringPreferencesKey("editor_layout")
        val MIGRATED_TO_ROOM_V1 = booleanPreferencesKey("migrated_to_room_v1")

        // Legacy DataStore keys retained only for one-time migration into Room
        val LEGACY_PROFILES = stringSetPreferencesKey("learner_profiles")
        val LEGACY_LAST_TRACK = stringPreferencesKey("last_track")
        val LEGACY_LAST_LESSON = stringPreferencesKey("last_lesson")
        fun legacyCompletedLessons(profile: String) = stringSetPreferencesKey("completed_lessons_$profile")
        fun legacyCompletedSteps(profile: String) = stringSetPreferencesKey("completed_steps_$profile")
        fun legacyDraftsJson(profile: String) = stringPreferencesKey("drafts_json_$profile")
    }

    private data class UiPrefsSnapshot(
        val activeLearner: String,
        val themeModeId: String,
        val designLanguageId: String,
        val fontFamilyId: String,
        val codeFontFamilyId: String,
        val fontSizeId: String,
        val densityId: String,
        val languageId: String,
        val hapticsEnabled: Boolean,
        val editorLayoutId: String
    )

    private val uiPrefsFlow: Flow<UiPrefsSnapshot> = context.stepLearnDataStore.data.map { prefs ->
        UiPrefsSnapshot(
            activeLearner = prefs[Keys.ACTIVE_LEARNER]?.ifBlank { DEFAULT_LEARNER_NAME } ?: DEFAULT_LEARNER_NAME,
            themeModeId = prefs[Keys.THEME_MODE] ?: "classic",
            designLanguageId = prefs[Keys.DESIGN_LANGUAGE] ?: "material_expressive",
            fontFamilyId = prefs[Keys.FONT_FAMILY] ?: "cairo",
            codeFontFamilyId = prefs[Keys.CODE_FONT_FAMILY] ?: "jetbrains_mono",
            fontSizeId = prefs[Keys.FONT_SIZE] ?: "normal",
            densityId = prefs[Keys.LAYOUT_DENSITY] ?: "comfortable",
            languageId = prefs[Keys.LANGUAGE] ?: "ar",
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            editorLayoutId = prefs[Keys.EDITOR_LAYOUT] ?: "stacked"
        )
    }

    val learnerState: Flow<LearnerState> = uiPrefsFlow.flatMapLatest { ui ->
        localRepository.observeProgressSnapshot(ui.activeLearner).map { progress ->
            LearnerState(
                learnerName = ui.activeLearner,
                availableProfiles = progress.availableProfiles,
                completedLessonIds = progress.completedLessonIds,
                completedStepKeys = progress.completedStepKeys,
                lastTrackId = progress.lastTrackId,
                lastLessonId = progress.lastLessonId,
                savedDrafts = progress.savedDrafts,
                themeModeId = ui.themeModeId,
                designLanguageId = ui.designLanguageId,
                fontFamilyId = ui.fontFamilyId,
                codeFontFamilyId = ui.codeFontFamilyId,
                fontSizeId = ui.fontSizeId,
                densityId = ui.densityId,
                languageId = ui.languageId,
                hapticsEnabled = ui.hapticsEnabled,
                editorLayoutId = ui.editorLayoutId
            )
        }
    }

    fun observeTrackCompletionCounts(profileName: String): Flow<Map<TrackId, Int>> {
        return localRepository.observeTrackCompletionCounts(profileName)
    }

    fun observeLessonDetail(profileName: String, lessonId: String): Flow<LocalLessonDetailSnapshot> {
        return localRepository.observeLessonDetail(profileName, lessonId)
    }

    /**
     * Ensures the default profile exists in Room and migrates any legacy DataStore progress once.
     */
    suspend fun ensureInitializedAndMigrateLegacyIfNeeded() {
        val prefs = context.stepLearnDataStore.data.first()
        val active = prefs[Keys.ACTIVE_LEARNER]?.ifBlank { DEFAULT_LEARNER_NAME } ?: DEFAULT_LEARNER_NAME
        localRepository.ensureProfile(DEFAULT_LEARNER_NAME)
        localRepository.ensureProfile(active)

        if (prefs[Keys.MIGRATED_TO_ROOM_V1] == true) return

        val legacyProfiles = (prefs[Keys.LEGACY_PROFILES] ?: setOf(active)).toMutableSet().apply {
            add(active)
        }
        val legacyTrack = TrackId.fromId(prefs[Keys.LEGACY_LAST_TRACK])
        val legacyLesson = prefs[Keys.LEGACY_LAST_LESSON]
        val now = System.currentTimeMillis()

        legacyProfiles.forEach { profile ->
            val safeProfile = profile.trim().ifBlank { DEFAULT_LEARNER_NAME }
            val legacyLessons = prefs[Keys.legacyCompletedLessons(safeProfile)].orEmpty()
            val legacySteps = prefs[Keys.legacyCompletedSteps(safeProfile)].orEmpty()
            val legacyDrafts = parseDraftsMap(prefs[Keys.legacyDraftsJson(safeProfile)])

            if (legacyLessons.isEmpty() && legacySteps.isEmpty() && legacyDrafts.isEmpty() && legacyLesson == null) {
                localRepository.ensureProfile(safeProfile)
            } else {
                val stepsByLesson = legacySteps.groupBy { it.substringBefore("::") }
                val allLessonIds = legacyLessons + stepsByLesson.keys + legacyDrafts.keys

                val lessonEntities = allLessonIds.map { lessonId ->
                    val isDone = lessonId in legacyLessons
                    val stepCount = stepsByLesson[lessonId]?.size ?: 0
                    LessonStateEntity(
                        profileName = safeProfile,
                        lessonId = lessonId,
                        trackId = inferTrackIdFromLessonId(lessonId).id,
                        isCompleted = isDone,
                        completedStepsCount = stepCount,
                        totalStepsCount = stepCount,
                        savedDraftCode = legacyDrafts[lessonId],
                        lastOpenedEpochMs = now,
                        completedAtEpochMs = if (isDone) now else null
                    )
                }

                val stepEntities = legacySteps.mapNotNull { key ->
                    val parts = key.split("::", limit = 2)
                    val lessonId = parts.getOrNull(0)?.trim().orEmpty()
                    val stepId = parts.getOrNull(1)?.trim().orEmpty()
                    if (lessonId.isEmpty() || stepId.isEmpty()) null
                    else StepCompletionEntity(
                        profileName = safeProfile,
                        lessonId = lessonId,
                        stepId = stepId,
                        trackId = inferTrackIdFromLessonId(lessonId).id,
                        completedAtEpochMs = now
                    )
                }

                localRepository.replaceProfileProgressSnapshot(
                    profileName = safeProfile,
                    lastTrackId = if (safeProfile == active) legacyTrack else TrackId.HTML,
                    lastLessonId = if (safeProfile == active) legacyLesson else null,
                    lessonStates = lessonEntities,
                    stepCompletions = stepEntities,
                    nowEpochMs = now
                )
            }
        }

        context.stepLearnDataStore.edit { mutable ->
            mutable[Keys.MIGRATED_TO_ROOM_V1] = true
        }
    }

    suspend fun recordLastOpened(trackId: TrackId, lessonId: String) {
        val active = currentActiveProfile()
        localRepository.recordLessonOpened(active, trackId, lessonId)
    }

    suspend fun markStepCompleted(
        lessonId: String,
        stepId: String,
        allStepsComplete: Boolean,
        trackId: TrackId = inferTrackIdFromLessonId(lessonId),
        totalStepsCount: Int = 0,
        hintsUsed: Int = 0
    ) {
        val active = currentActiveProfile()
        localRepository.markStepCompleted(
            profileName = active,
            trackId = trackId,
            lessonId = lessonId,
            stepId = stepId,
            allStepsComplete = allStepsComplete,
            totalStepsCount = totalStepsCount,
            hintsUsed = hintsUsed
        )
    }

    suspend fun saveDraft(
        lessonId: String,
        code: String,
        trackId: TrackId = inferTrackIdFromLessonId(lessonId)
    ) {
        val active = currentActiveProfile()
        localRepository.saveLessonDraft(
            profileName = active,
            trackId = trackId,
            lessonId = lessonId,
            code = code
        )
    }

    suspend fun setThemeMode(modeId: String) {
        context.stepLearnDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = modeId
        }
    }

    suspend fun setDesignLanguage(designLanguageId: String) {
        context.stepLearnDataStore.edit { prefs ->
            prefs[Keys.DESIGN_LANGUAGE] = designLanguageId
        }
    }

    suspend fun setFontFamily(fontId: String) {
        context.stepLearnDataStore.edit { prefs ->
            prefs[Keys.FONT_FAMILY] = fontId
        }
    }

    suspend fun setCodeFontFamily(codeFontId: String) {
        context.stepLearnDataStore.edit { prefs ->
            prefs[Keys.CODE_FONT_FAMILY] = codeFontId
        }
    }

    suspend fun setFontSize(sizeId: String) {
        context.stepLearnDataStore.edit { prefs ->
            prefs[Keys.FONT_SIZE] = sizeId
        }
    }

    suspend fun setLayoutDensity(densityId: String) {
        context.stepLearnDataStore.edit { prefs ->
            prefs[Keys.LAYOUT_DENSITY] = densityId
        }
    }

    suspend fun setLanguage(languageId: String) {
        context.stepLearnDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = languageId
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.stepLearnDataStore.edit { prefs ->
            prefs[Keys.HAPTICS_ENABLED] = enabled
        }
    }

    suspend fun setEditorLayout(layoutId: String) {
        context.stepLearnDataStore.edit { prefs ->
            prefs[Keys.EDITOR_LAYOUT] = layoutId
        }
    }

    suspend fun switchOrCreateProfile(name: String) {
        val cleaned = name.trim().take(28)
        if (cleaned.isEmpty()) return
        localRepository.ensureProfile(cleaned)
        context.stepLearnDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_LEARNER] = cleaned
        }
    }

    suspend fun resetActiveProgress() {
        val active = currentActiveProfile()
        localRepository.resetProfileProgress(active)
    }

    fun exportBackupJson(state: LearnerState): String {
        val obj = JSONObject()
        obj.put("schema", "learnstep-backup-v2-room")
        obj.put("learnerName", state.learnerName)
        obj.put("lastTrackId", state.lastTrackId.id)
        obj.put("lastLessonId", state.lastLessonId ?: "")
        obj.put("themeModeId", state.themeModeId)
        obj.put("designLanguageId", state.designLanguageId)
        obj.put("fontFamilyId", state.fontFamilyId)
        obj.put("codeFontFamilyId", state.codeFontFamilyId)
        obj.put("fontSizeId", state.fontSizeId)
        obj.put("densityId", state.densityId)
        obj.put("languageId", state.languageId)
        obj.put("hapticsEnabled", state.hapticsEnabled)
        obj.put("completedLessons", JSONArray(state.completedLessonIds.toList()))
        obj.put("completedSteps", JSONArray(state.completedStepKeys.toList()))
        return obj.toString(2)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> = runCatching {
        val obj = JSONObject(rawJson.trim())
        val name = obj.optString("learnerName", DEFAULT_LEARNER_NAME)
            .trim()
            .ifBlank { DEFAULT_LEARNER_NAME }
            .take(28)
        val lessonsArr = obj.optJSONArray("completedLessons") ?: JSONArray()
        val stepsArr = obj.optJSONArray("completedSteps") ?: JSONArray()

        val lessons = mutableSetOf<String>()
        for (i in 0 until lessonsArr.length()) {
            val id = lessonsArr.optString(i, "").trim()
            if (id.isNotEmpty()) lessons.add(id)
        }
        val steps = mutableSetOf<String>()
        for (i in 0 until stepsArr.length()) {
            val key = stepsArr.optString(i, "").trim()
            if (key.isNotEmpty()) steps.add(key)
        }
        val lastTrack = TrackId.fromId(obj.optString("lastTrackId", ""))
        val lastLesson = obj.optString("lastLessonId", "").takeIf { it.isNotBlank() }
        val now = System.currentTimeMillis()

        val stepsByLesson = steps.groupBy { it.substringBefore("::") }
        val allLessonIds = lessons + stepsByLesson.keys

        val lessonEntities = allLessonIds.map { lessonId ->
            val isDone = lessonId in lessons
            val stepCount = stepsByLesson[lessonId]?.size ?: 0
            LessonStateEntity(
                profileName = name,
                lessonId = lessonId,
                trackId = inferTrackIdFromLessonId(lessonId).id,
                isCompleted = isDone,
                completedStepsCount = stepCount,
                totalStepsCount = stepCount,
                lastOpenedEpochMs = now,
                completedAtEpochMs = if (isDone) now else null
            )
        }

        val stepEntities = steps.mapNotNull { key ->
            val parts = key.split("::", limit = 2)
            val lessonId = parts.getOrNull(0)?.trim().orEmpty()
            val stepId = parts.getOrNull(1)?.trim().orEmpty()
            if (lessonId.isEmpty() || stepId.isEmpty()) null
            else StepCompletionEntity(
                profileName = name,
                lessonId = lessonId,
                stepId = stepId,
                trackId = inferTrackIdFromLessonId(lessonId).id,
                completedAtEpochMs = now
            )
        }

        localRepository.replaceProfileProgressSnapshot(
            profileName = name,
            lastTrackId = lastTrack,
            lastLessonId = lastLesson,
            lessonStates = lessonEntities,
            stepCompletions = stepEntities,
            nowEpochMs = now
        )

        context.stepLearnDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_LEARNER] = name
        }
        lessons.size
    }

    private suspend fun currentActiveProfile(): String {
        val prefs = context.stepLearnDataStore.data.first()
        return prefs[Keys.ACTIVE_LEARNER]?.ifBlank { DEFAULT_LEARNER_NAME } ?: DEFAULT_LEARNER_NAME
    }

    private fun parseDraftsMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = linkedMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                result[key] = obj.optString(key, "")
            }
            result
        }.getOrDefault(emptyMap())
    }

    companion object {
        const val DEFAULT_LEARNER_NAME = LocalProgressSnapshot.DEFAULT_PROFILE_NAME

        fun inferTrackIdFromLessonId(lessonId: String): TrackId {
            val lower = lessonId.lowercase()
            return when {
                lower.startsWith("ng-") || lower.startsWith("angular-") -> TrackId.ANGULAR
                lower.startsWith("cs-") || lower.startsWith("csharp-") -> TrackId.CSHARP
                lower.startsWith("db-") || lower.startsWith("database-") || lower.startsWith("sql-") -> TrackId.DATABASE
                lower.startsWith("js-") -> TrackId.JS
                lower.startsWith("css-") -> TrackId.CSS
                else -> TrackId.HTML
            }
        }
    }
}
