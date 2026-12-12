package com.example

import com.example.engine.AmbientSoundType
import com.example.model.TrackId
import com.example.service.FocusSessionController
import com.example.share.ProjectShareExporter
import com.example.widget.StepLearnDeepLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream

/**
 * Part 6 JVM unit tests covering:
 * - True Offline-First bundled assets (6 curricula + 4 local fonts, zero bundled .litertlm blobs)
 * - Glance Home Widget deep-link URI round-trip (`steplearn://lesson/<trackId>/<lessonId>`)
 * - ProjectShareExporter ZIP packaging & Achievement summary generation
 * - FocusSessionController timer countdown, ambient mix, and foreground-work eligibility
 */
class StepLearnPart6Test {

    @Test
    fun offlineAssets_allSixCurriculaAndFourFontsBundled_noModelBlobsInAssets() {
        // Resolve app/src/main cleanly whether Gradle executes from project root or :app module
        val mainDir = listOf(File("src/main"), File("app/src/main")).firstOrNull { it.exists() }
        assertNotNull("Expected app/src/main directory to exist", mainDir)

        val curriculumDir = File(mainDir!!, "assets/curriculum")
        val expectedTracks = listOf(
            "html-lessons.json",
            "css-lessons.json",
            "js-lessons.json",
            "database-lessons.json",
            "csharp-lessons.json",
            "angular-lessons.json"
        )
        expectedTracks.forEach { fileName ->
            val file = File(curriculumDir, fileName)
            assertTrue("Missing offline curriculum file: $fileName", file.exists() && file.length() > 1024)
        }

        val fontDir = File(mainDir, "res/font")
        val expectedFonts = listOf(
            "cairo.ttf",
            "ibm_plex_sans_arabic.ttf",
            "jetbrains_mono.ttf",
            "noto_sans_arabic.ttf"
        )
        expectedFonts.forEach { fontFile ->
            val file = File(fontDir, fontFile)
            assertTrue("Missing bundled offline font: $fontFile", file.exists() && file.length() > 10_000)
        }

        // Verify zero large .litertlm neural model binaries inside assets/ (keeps base APK lean)
        val assetsRoot = File(mainDir, "assets")
        val bundledModels = assetsRoot.walkTopDown().filter { it.isFile && it.name.endsWith(".litertlm") }.toList()
        assertTrue("Expected zero .litertlm files bundled in assets/, found: $bundledModels", bundledModels.isEmpty())
    }

    @Test
    fun deepLink_buildAndParseRoundTrip_preservesTrackAndLesson() {
        val uri = StepLearnDeepLink.buildLessonUriString(TrackId.CSHARP, "cs-03-loops")
        assertEquals("steplearn://lesson/csharp/cs-03-loops", uri)

        val parsed = StepLearnDeepLink.parseUriString(uri)
        assertNotNull(parsed)
        assertEquals(TrackId.CSHARP, parsed!!.trackId)
        assertEquals("cs-03-loops", parsed.lessonId)
    }

    @Test
    fun deepLink_handlesTrackOnlyAndRejectsForeignScheme() {
        val trackOnlyUri = StepLearnDeepLink.buildLessonUriString(TrackId.ANGULAR, null)
        assertEquals("steplearn://lesson/angular", trackOnlyUri)

        val parsed = StepLearnDeepLink.parseUriString(trackOnlyUri)
        assertNotNull(parsed)
        assertEquals(TrackId.ANGULAR, parsed!!.trackId)
        assertNull(parsed.lessonId)

        assertNull(StepLearnDeepLink.parseUriString("https://example.com/lesson/html/html-01"))
        assertNull(StepLearnDeepLink.parseUriString(""))
        assertNull(StepLearnDeepLink.parseUriString(null))
    }

    @Test
    fun projectShareExporter_createsValidZipWithCodeAndArabicReadme() {
        val sampleCode = "SELECT name, score FROM learners WHERE score >= 90;"
        val zipBytes = ProjectShareExporter.createProjectZipBytes(
            fileName = "query.sql",
            code = sampleCode,
            lessonTitle = "تصفية النتائج باستخدام WHERE",
            trackId = TrackId.DATABASE,
            learnerName = "أحمد"
        )

        assertTrue(zipBytes.isNotEmpty())
        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = String(zis.readBytes(), StandardCharsets.UTF_8)
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        assertEquals(sampleCode, entries["query.sql"])
        val readme = entries["README.txt"]
        assertNotNull(readme)
        assertTrue(readme!!.contains("أحمد"))
        assertTrue(readme.contains("تصفية النتائج باستخدام WHERE"))
        assertTrue(readme.contains("SQL"))
    }

    @Test
    fun projectShareExporter_sanitizesUnsafeFileNamesAndBuildsAchievementSummary() {
        assertEquals("index.html", ProjectShareExporter.sanitizeFileName("index.html"))
        assertEquals("my_lesson_file.cs", ProjectShareExporter.sanitizeFileName("my lesson/file?.cs"))
        assertEquals("fallback_name", ProjectShareExporter.sanitizeFileName("   ///   ", fallback = "fallback_name"))

        val summary = ProjectShareExporter.buildAchievementSummaryText(
            learnerName = "سارة",
            headlineAr = "أنجزت: مقدمة في Angular 22",
            trackId = TrackId.ANGULAR,
            earnedStars = 42,
            streakDays = 7,
            completedLessons = 14
        )
        assertTrue(summary.contains("سارة"))
        assertTrue(summary.contains("42"))
        assertTrue(summary.contains("7"))
        assertTrue(summary.contains("14"))
    }

    @Test
    fun focusSessionController_managesDurationTimerCompletionAndAmbientMix() {
        FocusSessionController.stopSessionCompletely()

        FocusSessionController.selectDuration(12)
        assertEquals(12, FocusSessionController.state.value.selectedMinutes)
        assertEquals(12 * 60, FocusSessionController.state.value.remainingSeconds)
        assertFalse(FocusSessionController.hasActiveForegroundWork())

        // Start timer
        assertTrue(FocusSessionController.toggleTimer())
        assertTrue(FocusSessionController.state.value.isRunning)
        assertTrue(FocusSessionController.hasActiveForegroundWork())

        // Tick 1 second
        assertFalse(FocusSessionController.tickOneSecond())
        assertEquals(12 * 60 - 1, FocusSessionController.state.value.remainingSeconds)

        // Toggle ambient sound + clamp volume
        FocusSessionController.toggleSound(AmbientSoundType.RAIN)
        FocusSessionController.setVolume(1.5f)
        assertTrue(AmbientSoundType.RAIN in FocusSessionController.state.value.activeSounds)
        assertEquals(1f, FocusSessionController.state.value.volume, 0.001f)

        // Pause timer -> ambient sound alone still qualifies as active foreground work
        assertFalse(FocusSessionController.toggleTimer())
        assertTrue(FocusSessionController.hasActiveForegroundWork())

        // Stop completely -> clears active foreground work
        FocusSessionController.stopSessionCompletely()
        assertFalse(FocusSessionController.state.value.isRunning)
        assertTrue(FocusSessionController.state.value.activeSounds.isEmpty())
        assertFalse(FocusSessionController.hasActiveForegroundWork())
    }
}
