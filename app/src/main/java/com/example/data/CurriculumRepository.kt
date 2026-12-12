package com.example.data

import android.content.Context
import com.example.model.CurriculumSection
import com.example.model.ErrorRule
import com.example.model.Lesson
import com.example.model.LessonStep
import com.example.model.TrackCurriculum
import com.example.model.TrackId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class CurriculumRepository(private val context: Context) {

    private val cache = mutableMapOf<TrackId, TrackCurriculum>()
    private val mutex = Mutex()

    suspend fun getTrack(trackId: TrackId): TrackCurriculum = mutex.withLock {
        cache[trackId]?.let { return it }
        val loaded = withContext(Dispatchers.IO) {
            parseTrackFromAssets(trackId)
        }
        cache[trackId] = loaded
        loaded
    }

    suspend fun findLesson(trackId: TrackId, lessonId: String): Lesson? {
        val track = getTrack(trackId)
        return track.lessons.firstOrNull { it.id == lessonId } ?: track.lessons.firstOrNull()
    }

    private fun parseTrackFromAssets(trackId: TrackId): TrackCurriculum {
        val raw = context.assets.open(trackId.assetFile).bufferedReader(Charsets.UTF_8).use {
            it.readText()
        }
        val root = JSONObject(raw)
        val title = root.optString("title", trackId.titleAr)
        val description = root.optString("description", trackId.subtitleAr)

        // Parse optional modules map (Angular, Database)
        val moduleMeta = linkedMapOf<String, Triple<String, String, String>>()
        val modulesObj = root.optJSONObject("modules")
        if (modulesObj != null) {
            val keys = modulesObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val mod = modulesObj.optJSONObject(key) ?: continue
                moduleMeta[key] = Triple(
                    mod.optString("title", key),
                    mod.optString("description", ""),
                    mod.optString("badge", "")
                )
            }
        }

        // Parse optional units array (C#)
        val unitMeta = linkedMapOf<String, String>()
        val unitsArr = root.optJSONArray("units")
        if (unitsArr != null) {
            for (i in 0 until unitsArr.length()) {
                val u = unitsArr.optJSONObject(i) ?: continue
                val uid = u.optString("id", "unit-$i")
                unitMeta[uid] = u.optString("title", uid)
            }
        }

        val lessonsJson = root.optJSONArray("lessons") ?: JSONArray()
        val lessons = ArrayList<Lesson>(lessonsJson.length())

        for (i in 0 until lessonsJson.length()) {
            val obj = lessonsJson.optJSONObject(i) ?: continue
            val id = obj.optString("id", "${trackId.id}-$i")
            val moduleKey = obj.optString("module", "")
            val unitKey = obj.optString("unitId", "")
            val skill = obj.optString("skill", "")
            val phase = obj.optString("phase", "")

            val sectionId = when {
                moduleKey.isNotBlank() -> moduleKey
                unitKey.isNotBlank() -> unitKey
                skill.isNotBlank() -> skill
                else -> "general"
            }

            val sectionTitle = when {
                moduleMeta.containsKey(moduleKey) -> moduleMeta[moduleKey]!!.first
                unitMeta.containsKey(unitKey) -> unitMeta[unitKey]!!
                skill.isNotBlank() -> skill
                phase.isNotBlank() -> phase
                else -> trackId.titleAr
            }

            val breakdown = mutableListOf<String>()
            val breakdownArr = obj.optJSONArray("breakdown")
            if (breakdownArr != null) {
                for (b in 0 until breakdownArr.length()) {
                    val item = breakdownArr.optString(b, "").trim()
                    if (item.isNotEmpty()) breakdown.add(item)
                }
            }

            val stepsArr = obj.optJSONArray("steps") ?: JSONArray()
            val steps = ArrayList<LessonStep>(stepsArr.length())
            for (s in 0 until stepsArr.length()) {
                val stepObj = stepsArr.optJSONObject(s) ?: continue
                steps.add(parseStep(stepObj, s))
            }

            val defaultFile = when (trackId) {
                TrackId.HTML -> "index.html"
                TrackId.CSS -> "styles.css"
                TrackId.JS -> "script.js"
                TrackId.ANGULAR -> "src/app/app.ts"
                TrackId.CSHARP -> "Program.cs"
                TrackId.DATABASE -> "query.sql"
            }

            lessons.add(
                Lesson(
                    id = id,
                    trackId = trackId,
                    order = obj.optInt("order", i),
                    title = obj.optString("title", "درس ${i + 1}"),
                    sectionId = sectionId,
                    sectionTitle = sectionTitle,
                    duration = obj.optString("duration", ""),
                    level = obj.optString("level", ""),
                    summary = obj.optString("summary", ""),
                    concept = obj.optString("concept", ""),
                    whyUse = obj.optString("whyUse", ""),
                    browserMechanics = obj.optString("browserMechanics", ""),
                    flow = obj.optString("flow", ""),
                    fileName = obj.optString("file", defaultFile).ifBlank { defaultFile },
                    starterCode = obj.optString("code", ""),
                    expectedCode = obj.optString("expected", ""),
                    breakdown = breakdown,
                    steps = steps
                )
            )
        }

        // Build ordered sections preserving module/unit ordering
        val grouped = lessons.groupBy { it.sectionId }
        val sectionOrder = linkedSetOf<String>()
        sectionOrder.addAll(moduleMeta.keys)
        sectionOrder.addAll(unitMeta.keys)
        lessons.forEach { sectionOrder.add(it.sectionId) }

        val sections = sectionOrder.mapNotNull { secId ->
            val secLessons = grouped[secId] ?: return@mapNotNull null
            val meta = moduleMeta[secId]
            val secTitle = meta?.first ?: unitMeta[secId] ?: secLessons.first().sectionTitle
            val secDesc = meta?.second ?: ""
            val secBadge = meta?.third?.ifBlank { "${secLessons.size} درس" } ?: "${secLessons.size} درس"
            CurriculumSection(
                id = secId,
                title = secTitle,
                description = secDesc,
                badge = secBadge,
                lessons = secLessons
            )
        }

        return TrackCurriculum(
            trackId = trackId,
            title = title,
            description = description,
            totalLessons = root.optInt("totalLessons", lessons.size),
            sections = sections,
            lessons = lessons
        )
    }

    private fun parseStep(obj: JSONObject, index: Int): LessonStep {
        val hints = mutableListOf<String>()
        val hintsArr = obj.optJSONArray("hints")
        if (hintsArr != null) {
            for (h in 0 until hintsArr.length()) {
                val text = hintsArr.optString(h, "").trim()
                if (text.isNotEmpty()) hints.add(text)
            }
        }

        val rules = mutableListOf<ErrorRule>()
        val rulesArr = obj.optJSONArray("errorRules")
        if (rulesArr != null) {
            for (r in 0 until rulesArr.length()) {
                val rObj = rulesArr.optJSONObject(r) ?: continue
                val pattern = rObj.optString("pattern", "")
                val message = rObj.optString("message", "")
                if (pattern.isNotBlank() && message.isNotBlank()) {
                    rules.add(
                        ErrorRule(
                            pattern = pattern,
                            flags = rObj.optString("flags", "i"),
                            type = rObj.optString("type", "regex"),
                            message = message
                        )
                    )
                }
            }
        }

        val challengeObj = obj.optJSONObject("challenge")
        val expectedOutput = challengeObj?.optString("output", "")?.takeIf { it.isNotEmpty() }

        val instruction = obj.optString("instruction", "")
            .ifBlank { obj.optString("task", "") }
            .ifBlank { obj.optString("objective", "") }

        return LessonStep(
            id = obj.optString("id", "step-${index + 1}"),
            index = index,
            title = obj.optString("title", "الخطوة ${index + 1}"),
            type = obj.optString("type", "edit"),
            objective = obj.optString("objective", ""),
            instruction = instruction,
            explanation = obj.optString("explanation", ""),
            benefit = obj.optString("benefit", ""),
            from = obj.optString("from", "").takeIf { it.isNotEmpty() },
            to = obj.optString("to", "").takeIf { it.isNotEmpty() },
            expectedLine = obj.optString("expectedLine", "")
                .ifBlank { obj.optString("expected", "") }
                .takeIf { it.isNotEmpty() },
            solution = obj.optString("solution", "")
                .ifBlank { obj.optString("code", "") }
                .takeIf { it.isNotEmpty() },
            starterCode = if (obj.has("starterCode")) obj.optString("starterCode", "") else null,
            expectedOutput = expectedOutput,
            flow = obj.optString("flow", "").takeIf { it.isNotEmpty() },
            hints = hints,
            errorRules = rules
        )
    }
}
