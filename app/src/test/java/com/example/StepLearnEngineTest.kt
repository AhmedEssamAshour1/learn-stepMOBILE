package com.example

import com.example.engine.AmbientSampleGenerator
import com.example.engine.AmbientSoundType
import com.example.engine.CSharpMiniEngine
import com.example.engine.CodeSyntaxHighlighter
import com.example.engine.CodingAccessorySpec
import com.example.engine.SmartAutocompleteEngine
import com.example.engine.StepVerifier
import com.example.engine.SyntaxPalette
import com.example.engine.TapToBuildBlockGenerator
import com.example.engine.WebPreviewBuilder
import com.example.model.ErrorRule
import com.example.model.LearnerState
import com.example.model.Lesson
import com.example.model.LessonStep
import com.example.model.TrackId
import com.example.ui.FocusSessionUiState
import com.example.ui.components.BidiTextFormatter
import com.example.ui.theme.AppFontOption
import com.example.ui.theme.AppThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StepLearnEngineTest {

    @Test
    fun stepVerifierDetectsRegexErrorRuleBeforeSuccess() {
        val step = LessonStep(
            id = "step-1",
            index = 0,
            title = "اختبار العنوان",
            type = "edit",
            objective = "",
            instruction = "",
            explanation = "",
            benefit = "أحسنت!",
            from = "<title>صفحة التجربة</title>",
            to = "<title>صفحتي الأولى</title>",
            expectedLine = "<title>صفحتي الأولى</title>",
            solution = null,
            starterCode = null,
            expectedOutput = null,
            flow = null,
            hints = listOf("تلميح أول"),
            errorRules = listOf(
                ErrorRule(
                    pattern = "<title\\b[^>]*>(?:(?!</title>)[\\s\\S])*$",
                    flags = "i",
                    message = "نسيت إغلاق وسم title"
                )
            )
        )

        val broken = StepVerifier.verify("<head>\n<title>صفحتي الأولى\n</head>", step)
        assertFalse(broken.passed)
        assertTrue(broken.isDiagnosticWarning)
        assertEquals("نسيت إغلاق وسم title", broken.detail)
        assertEquals(2, broken.errorLine)

        val fixed = StepVerifier.verify("<head><title>صفحتي الأولى</title></head>", step)
        assertTrue(fixed.passed)
        assertEquals(null, fixed.errorLine)
    }

    @Test
    fun stepVerifierAppliesEditSolutionCleanly() {
        val step = LessonStep(
            id = "s1",
            index = 0,
            title = "تغيير اللون",
            type = "edit",
            objective = "",
            instruction = "",
            explanation = "",
            benefit = "",
            from = "tomato",
            to = "teal",
            expectedLine = "teal",
            solution = null,
            starterCode = null,
            expectedOutput = null,
            flow = null,
            hints = emptyList(),
            errorRules = emptyList()
        )
        val updated = StepVerifier.applySolution(".card h1 { color: tomato; }", step)
        assertEquals(".card h1 { color: teal; }", updated)
    }

    @Test
    fun csharpMiniEngineExecutesVariablesInterpolationAndConditionals() {
        val code = """
            string city = "الرياض";
            int tickets = 2;
            int price = 45;
            int total = tickets * price;
            if (total >= 80) {
                Console.WriteLine($"المدينة: {city} - الإجمالي: {total}");
            }
        """.trimIndent()

        val result = CSharpMiniEngine.execute(code)
        assertEquals(null, result.errorMessage)
        assertEquals(listOf("المدينة: الرياض - الإجمالي: 90"), result.consoleLines)
    }

    @Test
    fun sevenThemesRespectStarUnlockThresholds() {
        assertEquals(7, AppThemeMode.entries.size)
        assertTrue(AppThemeMode.CLASSIC.isUnlocked(0))
        assertTrue(AppThemeMode.EMERALD.isUnlocked(0))
        assertTrue(AppThemeMode.OCEAN.isUnlocked(0))

        assertFalse(AppThemeMode.VIOLET.isUnlocked(4))
        assertTrue(AppThemeMode.VIOLET.isUnlocked(5))

        assertFalse(AppThemeMode.DYNAMIC_ANDROID.isUnlocked(9))
        assertTrue(AppThemeMode.DYNAMIC_ANDROID.isUnlocked(10))

        assertFalse(AppThemeMode.PAPER.isUnlocked(11))
        assertTrue(AppThemeMode.PAPER.isUnlocked(12))
        assertTrue(AppThemeMode.PAPER.isLight)

        assertFalse(AppThemeMode.GRAPHITE.isUnlocked(19))
        assertTrue(AppThemeMode.GRAPHITE.isUnlocked(20))

        val learner = LearnerState(
            completedStepKeys = setOf("l1::s1", "l1::s2", "l1::s3"),
            completedLessonIds = setOf("l1")
        )
        assertEquals(5, learner.earnedStars)
        assertTrue(AppThemeMode.VIOLET.isUnlocked(learner.earnedStars))
    }

    @Test
    fun fontOptionsResolveAllTenSupportedChoices() {
        assertEquals(10, AppFontOption.entries.size)
        assertEquals(AppFontOption.CAIRO, AppFontOption.fromId("cairo"))
        assertEquals(AppFontOption.NOTO, AppFontOption.fromId("noto"))
        assertEquals(AppFontOption.SYSTEM, AppFontOption.fromId("system"))
        assertEquals(AppFontOption.TAJAWAL, AppFontOption.fromId("tajawal"))
        assertEquals(AppFontOption.ALMARAI, AppFontOption.fromId("almarai"))
        assertEquals(AppFontOption.IBM_PLEX, AppFontOption.fromId("ibm"))
        assertEquals(AppFontOption.READEX_PRO, AppFontOption.fromId("readex_pro"))
        assertEquals(AppFontOption.RUBIK, AppFontOption.fromId("rubik"))
        assertEquals(AppFontOption.CHANGA, AppFontOption.fromId("changa"))
        assertEquals(AppFontOption.AMIRI, AppFontOption.fromId("amiri"))
        assertEquals(AppFontOption.CAIRO, AppFontOption.fromId("unknown"))
    }

    @Test
    fun bidiFormatterIsolatesHtmlTagsBacktickCodeAndIdentifiers() {
        val sample = "بدّل `<title>صفحة</title>` واستخدم <h1> و Console.WriteLine() داخل HTML."
        val segments = BidiTextFormatter.parseSegments(sample)

        assertTrue(segments.any { it.text == "<title>صفحة</title>" && it.isCode && it.isLtrIsolated })
        assertTrue(segments.any { it.text == "<h1>" && it.isCode && it.isLtrIsolated })
        assertTrue(segments.any { it.text == "Console.WriteLine()" && it.isCode && it.isLtrIsolated })
        assertTrue(segments.any { it.text == "HTML" && it.isLtrIsolated })

        val isolated = BidiTextFormatter.formatPlainIsolated("افتح <h1>الآن</h1>")
        assertTrue(isolated.contains("\u2066<h1>\u2069"))
        assertTrue(isolated.contains("\u2066</h1>\u2069"))
    }

    @Test
    fun ambientSampleGeneratorSynthesizesAllFiveSoundscapesAndHandlesSilence() {
        assertEquals(5, AmbientSoundType.entries.size)
        val generator = AmbientSampleGenerator(sampleRate = 22_050)
        val buffer = ShortArray(512)

        generator.fillBuffer(buffer, emptySet(), 0.7f)
        assertTrue(buffer.all { it == 0.toShort() })

        generator.fillBuffer(buffer, setOf(AmbientSoundType.RAIN), 0f)
        assertTrue(buffer.all { it == 0.toShort() })

        AmbientSoundType.entries.forEach { sound ->
            generator.fillBuffer(buffer, setOf(sound), 0.6f)
            assertTrue("Expected audio energy for ${sound.id}", buffer.any { it != 0.toShort() })
        }

        generator.fillBuffer(buffer, AmbientSoundType.entries.toSet(), 0.8f)
        assertTrue(buffer.any { it != 0.toShort() })
    }

    @Test
    fun focusSessionUiStateFormatsTimerAndComputesProgress() {
        val start5 = FocusSessionUiState(
            selectedMinutes = 5,
            totalSeconds = 300,
            remainingSeconds = 300
        )
        assertEquals("05:00", start5.formattedTime)
        assertEquals(0f, start5.progress, 0.001f)

        val halfway12 = FocusSessionUiState(
            selectedMinutes = 12,
            totalSeconds = 720,
            remainingSeconds = 360,
            isRunning = true
        )
        assertEquals("06:00", halfway12.formattedTime)
        assertEquals(0.5f, halfway12.progress, 0.001f)

        val nearlyDone = FocusSessionUiState(
            selectedMinutes = 5,
            totalSeconds = 300,
            remainingSeconds = 9
        )
        assertEquals("00:09", nearlyDone.formattedTime)
        assertEquals(291f / 300f, nearlyDone.progress, 0.001f)
    }

    @Test
    fun codingAccessorySpecProvidesRequiredSymbolsForAllSixTracks() {
        assertEquals(
            listOf("<", ">", "</>", "=", "\"", "'", "class=\"\"", "id=\"\""),
            CodingAccessorySpec.keysFor(TrackId.HTML).map { it.label }
        )
        assertEquals(
            listOf("{", "}", ":", ";", "#", ".", "px", "%"),
            CodingAccessorySpec.keysFor(TrackId.CSS).map { it.label }
        )
        val jsLabels = CodingAccessorySpec.keysFor(TrackId.JS).map { it.label }
        assertTrue(jsLabels.containsAll(listOf("(", ")", "{", "}", "=>", ";", "const ", "signal(", "@if")))
        assertEquals(jsLabels, CodingAccessorySpec.keysFor(TrackId.ANGULAR).map { it.label })

        assertEquals(
            listOf("SELECT", "FROM", "WHERE", "JOIN", "*", "=", ";", "'"),
            CodingAccessorySpec.keysFor(TrackId.DATABASE).map { it.label }
        )
        assertEquals(
            listOf("{", "}", ";", "(", ")", "Console.WriteLine(", "int ", "string "),
            CodingAccessorySpec.keysFor(TrackId.CSHARP).map { it.label }
        )
    }

    @Test
    fun syntaxHighlighterAppliesSpansForAllSixLanguages() {
        val palette = SyntaxPalette.forTheme(isLight = false)
        val samples = mapOf(
            TrackId.HTML to "<h1 class=\"hero\">مرحبا</h1>",
            TrackId.CSS to ".card { color: #2bb07f; padding: 16px; }",
            TrackId.JS to "const count = 42; console.log('hi');",
            TrackId.ANGULAR to "@Component({ standalone: true }) count = signal(1); @if (count()) {}",
            TrackId.DATABASE to "SELECT name FROM products WHERE price > 10;",
            TrackId.CSHARP to "int total = 5; Console.WriteLine(\"Hello\");"
        )

        samples.forEach { (track, code) ->
            val annotated = CodeSyntaxHighlighter.highlight(code, track, palette)
            assertEquals(code, annotated.text)
            assertTrue("Expected syntax spans for ${track.id}", annotated.spanStyles.isNotEmpty())
        }
    }

    @Test
    fun smartAutocompleteAndTapToBuildGenerateRelevantMobileSuggestions() {
        val sqlPrefix = "SEL"
        val sqlSuggestions = SmartAutocompleteEngine.suggest(
            code = sqlPrefix,
            cursorPosition = sqlPrefix.length,
            trackId = TrackId.DATABASE
        )
        assertTrue(sqlSuggestions.isNotEmpty())
        assertEquals("SELECT * FROM ", sqlSuggestions.first().insertText)
        assertEquals(3, sqlSuggestions.first().replaceLength)

        val step = LessonStep(
            id = "s-build",
            index = 0,
            title = "بناء استعلام",
            type = "build",
            objective = "",
            instruction = "",
            explanation = "",
            benefit = "",
            from = null,
            to = "SELECT name FROM products WHERE price > 20;",
            expectedLine = null,
            solution = null,
            starterCode = null,
            expectedOutput = null,
            flow = null,
            hints = emptyList(),
            errorRules = emptyList()
        )
        val dummyLesson = Lesson(
            id = "db-1",
            trackId = TrackId.DATABASE,
            order = 1,
            title = "استعلام",
            sectionId = "sec-1",
            sectionTitle = "الوحدة 1",
            duration = "5 د",
            level = "مبتدئ",
            summary = "",
            concept = "",
            whyUse = "",
            browserMechanics = "",
            flow = "",
            fileName = "query.sql",
            starterCode = "",
            expectedCode = "",
            breakdown = emptyList(),
            steps = listOf(step)
        )
        val blocks = TapToBuildBlockGenerator.generateBlocks(step, dummyLesson)
        assertTrue("Expected multiple touch blocks for SQL query", blocks.size >= 3)
        assertTrue(blocks.first().codeFragment.startsWith("SELECT"))
    }

    @Test
    fun angularOfflineSimulatorRendersSignalsAndControlFlowLocally() {
        val angularCode = """
            @Component({
              standalone: true,
              template: `
                <h2>{{ cinemaName() }}</h2>
                @if (seats()) { <p>المقاعد المتاحة: {{ seats() }}</p> }
                <button (click)="book()">احجز</button>
              `
            })
            export class CinemaCard {
              cinemaName = signal('سينما خطوة');
              seats = signal(12);
            }
        """.trimIndent()
        val lesson = Lesson(
            id = "ng-1",
            trackId = TrackId.ANGULAR,
            order = 1,
            title = "Signals",
            sectionId = "s1",
            sectionTitle = "Signals",
            duration = "4 د",
            level = "متوسط",
            summary = "",
            concept = "",
            whyUse = "",
            browserMechanics = "",
            flow = "",
            fileName = "cinema.component.ts",
            starterCode = angularCode,
            expectedCode = angularCode,
            breakdown = emptyList(),
            steps = emptyList()
        )

        val html = WebPreviewBuilder.buildHtmlDocument(TrackId.ANGULAR, angularCode, lesson)
        assertNotNull(html)
        assertTrue(html.contains("Angular 22 Signals Active"))
        assertTrue(html.contains("سينما خطوة"))
        assertTrue(html.contains("المقاعد المتاحة: 12"))
        assertFalse(html.contains("https://cdn"))
    }
}
