package com.example

import com.example.engine.ErrorFamily
import com.example.engine.FsrsCardState
import com.example.engine.FsrsRating
import com.example.engine.FsrsScheduler
import com.example.engine.LearnerMasteryTier
import com.example.engine.LearningAgentsEngine
import com.example.engine.MicroDrillGenerator
import com.example.engine.MicroDrillKind
import com.example.engine.SmartCodeCoachEngine
import com.example.engine.VisualTraceEngine
import com.example.model.ExecutionResult
import com.example.model.LessonStep
import com.example.model.TrackId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StepLearnCoachAndFsrsTest {

    private fun dummyStep(
        from: String? = null,
        to: String? = null,
        expectedOutput: String? = null
    ) = LessonStep(
        id = "step-test",
        index = 0,
        title = "خطوة اختبار",
        type = "edit",
        objective = "",
        instruction = "",
        explanation = "",
        benefit = "",
        from = from,
        to = to,
        expectedLine = to,
        solution = null,
        starterCode = null,
        expectedOutput = expectedOutput,
        flow = null,
        hints = emptyList(),
        errorRules = emptyList()
    )

    @Test
    fun allFifteenErrorFamiliesAreDefined() {
        assertEquals(15, ErrorFamily.entries.size)
        assertTrue(ErrorFamily.entries.all { it.id.isNotBlank() && it.labelAr.isNotBlank() })
    }

    @Test
    fun smartCoachDetectsDelimitersAcrossLanguages() {
        // Unclosed HTML tag
        val htmlDiag = SmartCodeCoachEngine.analyze(
            code = "<header>\n  <h1>مرحبًا\n</header>",
            trackId = TrackId.HTML
        )
        assertNotNull(htmlDiag)
        assertEquals(ErrorFamily.DELIMITER, htmlDiag!!.errorFamily)
        assertEquals(2, htmlDiag.lineNumber)
        assertTrue(htmlDiag.arabicHintStage1.isNotBlank())
        assertTrue(htmlDiag.arabicHintStage2.isNotBlank())
        assertTrue(htmlDiag.englishHint.isNotBlank())
        assertTrue(htmlDiag.guidedFixHint.isNotBlank())
        assertTrue(htmlDiag.suggestedTokens.contains("</h1>"))

        // Unclosed brace in CSS
        val cssDiag = SmartCodeCoachEngine.analyze(
            code = ".card {\n  color: #2bb07f;",
            trackId = TrackId.CSS
        )
        assertNotNull(cssDiag)
        assertEquals(ErrorFamily.DELIMITER, cssDiag!!.errorFamily)
        assertEquals(1, cssDiag.lineNumber)
        assertTrue(cssDiag.suggestedTokens.contains("}"))

        // Unclosed double quote in C#
        val csQuoteDiag = SmartCodeCoachEngine.analyze(
            code = "string city = \"الرياض;\nConsole.WriteLine(city);",
            trackId = TrackId.CSHARP
        )
        assertNotNull(csQuoteDiag)
        assertEquals(ErrorFamily.DELIMITER, csQuoteDiag!!.errorFamily)
        assertEquals(1, csQuoteDiag.lineNumber)
        assertTrue(csQuoteDiag.suggestedTokens.contains("\""))

        // Unclosed single quote in SQL
        val sqlQuoteDiag = SmartCodeCoachEngine.analyze(
            code = "SELECT * FROM students WHERE city = 'Cairo;",
            trackId = TrackId.DATABASE
        )
        assertNotNull(sqlQuoteDiag)
        assertEquals(ErrorFamily.DELIMITER, sqlQuoteDiag!!.errorFamily)
        assertEquals(1, sqlQuoteDiag.lineNumber)
    }

    @Test
    fun smartCoachDetectsTyposWithLevenshteinAcrossAllSixLanguages() {
        assertEquals(0, SmartCodeCoachEngine.levenshteinDistance("SELECT", "select"))
        assertEquals(1, SmartCodeCoachEngine.levenshteinDistance("SELCT", "SELECT"))
        assertEquals(1, SmartCodeCoachEngine.levenshteinDistance("cnst", "const"))
        assertEquals(2, SmartCodeCoachEngine.levenshteinDistance("colro", "color"))

        // HTML typo
        val htmlTypo = SmartCodeCoachEngine.analyze("<hader>عنوان</hader>", TrackId.HTML)
        assertNotNull(htmlTypo)
        assertEquals(ErrorFamily.TYPO, htmlTypo!!.errorFamily)
        assertTrue(htmlTypo.suggestedTokens.contains("<header>"))

        // CSS property typo
        val cssTypo = SmartCodeCoachEngine.analyze(".btn {\n  colro: #2bb07f;\n}", TrackId.CSS)
        assertNotNull(cssTypo)
        assertEquals(ErrorFamily.TYPO, cssTypo!!.errorFamily)
        assertEquals(2, cssTypo.lineNumber)
        assertTrue(cssTypo.suggestedTokens.any { it.contains("color") })

        // JS keyword typo
        val jsTypo = SmartCodeCoachEngine.analyze("cnst score = 10;\nconsole.log(score);", TrackId.JS)
        assertNotNull(jsTypo)
        assertEquals(ErrorFamily.TYPO, jsTypo!!.errorFamily)
        assertEquals(1, jsTypo.lineNumber)
        assertTrue(jsTypo.suggestedTokens.any { it.contains("const") })

        // Angular signal & control-flow typos
        val ngSignalTypo = SmartCodeCoachEngine.analyze("count = sgnal(0);", TrackId.ANGULAR)
        assertNotNull(ngSignalTypo)
        assertEquals(ErrorFamily.TYPO, ngSignalTypo!!.errorFamily)
        assertTrue(ngSignalTypo.suggestedTokens.contains("signal()"))

        val ngControlTypo = SmartCodeCoachEngine.analyze("@iff (ready()) {\n  <p>جاهز</p>\n}", TrackId.ANGULAR)
        assertNotNull(ngControlTypo)
        assertEquals(ErrorFamily.ANGULAR_CONTROL_FLOW, ngControlTypo!!.errorFamily)
        assertTrue(ngControlTypo.suggestedTokens.contains("@if"))

        // SQL keyword typo
        val sqlTypo = SmartCodeCoachEngine.analyze("SELCT name FROM products;", TrackId.DATABASE)
        assertNotNull(sqlTypo)
        assertEquals(ErrorFamily.TYPO, sqlTypo!!.errorFamily)
        assertTrue(sqlTypo.suggestedTokens.any { it.startsWith("SELECT") })

        // C# case sensitivity & typo
        val csCaseTypo = SmartCodeCoachEngine.analyze("console.writeline(\"مرحبا\");", TrackId.CSHARP)
        assertNotNull(csCaseTypo)
        assertEquals(ErrorFamily.TYPO, csCaseTypo!!.errorFamily)
        assertTrue(csCaseTypo.suggestedTokens.contains("Console.WriteLine("))
    }

    @Test
    fun smartCoachDetectsSyntaxNameOutputAndIncompleteIssues() {
        // CSS missing colon (syntax)
        val cssSyntax = SmartCodeCoachEngine.analyze(".box {\n  color #fff;\n}", TrackId.CSS)
        assertNotNull(cssSyntax)
        assertEquals(ErrorFamily.SYNTAX, cssSyntax!!.errorFamily)
        assertEquals(2, cssSyntax.lineNumber)

        // C# missing semicolon (syntax)
        val csSyntax = SmartCodeCoachEngine.analyze("int total = 15\nConsole.WriteLine(total);", TrackId.CSHARP)
        assertNotNull(csSyntax)
        assertEquals(ErrorFamily.SYNTAX, csSyntax!!.errorFamily)
        assertEquals(1, csSyntax.lineNumber)
        assertTrue(csSyntax.suggestedTokens.contains(";"))

        // SQL missing FROM clause
        val sqlClause = SmartCodeCoachEngine.analyze("SELECT name, price;", TrackId.DATABASE)
        assertNotNull(sqlClause)
        assertEquals(ErrorFamily.SQL_CLAUSE, sqlClause!!.errorFamily)
        assertTrue(sqlClause.suggestedTokens.any { it.startsWith("FROM") })

        // JS undeclared variable (name)
        val jsName = SmartCodeCoachEngine.analyze("const total = 42;\nconsole.log(totl);", TrackId.JS)
        assertNotNull(jsName)
        assertEquals(ErrorFamily.NAME, jsName!!.errorFamily)
        assertEquals(2, jsName.lineNumber)
        assertTrue(jsName.suggestedTokens.contains("total"))

        // Output mismatch
        val stepWithExpected = dummyStep(expectedOutput = "الناتج: 90")
        val csExec = ExecutionResult(consoleLines = listOf("الناتج: 45"))
        val outputDiag = SmartCodeCoachEngine.analyze(
            code = "int x = 45;\nConsole.WriteLine(\"الناتج: 45\");",
            trackId = TrackId.CSHARP,
            step = stepWithExpected,
            executionResult = csExec
        )
        assertNotNull(outputDiag)
        assertEquals(ErrorFamily.OUTPUT, outputDiag!!.errorFamily)
        assertEquals(2, outputDiag.lineNumber)

        // Incomplete: empty editor and unmodified step.from
        val emptyDiag = SmartCodeCoachEngine.analyze("   ", TrackId.HTML)
        assertNotNull(emptyDiag)
        assertEquals(ErrorFamily.INCOMPLETE, emptyDiag!!.errorFamily)

        val unchangedStep = dummyStep(from = "tomato", to = "teal")
        val unchangedDiag = SmartCodeCoachEngine.analyze(
            code = ".title {\n  color: tomato;\n}",
            trackId = TrackId.CSS,
            step = unchangedStep
        )
        assertNotNull(unchangedDiag)
        assertEquals(ErrorFamily.INCOMPLETE, unchangedDiag!!.errorFamily)
        assertEquals(2, unchangedDiag.lineNumber)

        // Clean valid code returns null diagnostic
        val cleanDiag = SmartCodeCoachEngine.analyze(
            code = "int x = 90;\nConsole.WriteLine(\"الناتج: 90\");",
            trackId = TrackId.CSHARP,
            step = stepWithExpected,
            executionResult = ExecutionResult(consoleLines = listOf("الناتج: 90"))
        )
        assertNull(cleanDiag)
    }

    @Test
    fun smartCoachRunsUnderFiveMillisecondsPerAnalysis() {
        val sample = """
            const price = 25;
            const quantity = 4;
            const total = price * quantity;
            console.log(total);
        """.trimIndent()
        // Warm up JIT
        repeat(20) { SmartCodeCoachEngine.analyze(sample, TrackId.JS) }

        val startNs = System.nanoTime()
        val iterations = 100
        repeat(iterations) {
            SmartCodeCoachEngine.analyze(sample, TrackId.JS)
        }
        val avgMs = (System.nanoTime() - startNs) / 1_000_000.0 / iterations
        assertTrue("Expected <5ms average latency, got ${avgMs}ms", avgMs < 5.0)
    }

    @Test
    fun fsrsSchedulerOrdersInitialStabilitiesAndModelsForgettingCurve() {
        val t0 = 1_700_000_000_000L
        val dayMs = 86_400_000L
        val baseCard = FsrsCardState(
            conceptId = "js-01",
            trackId = TrackId.JS,
            titleAr = "المتغيرات في JS"
        )

        val again = FsrsScheduler.review(baseCard, FsrsRating.AGAIN, t0, ErrorFamily.SYNTAX)
        val hard = FsrsScheduler.review(baseCard, FsrsRating.HARD, t0, ErrorFamily.TYPO)
        val good = FsrsScheduler.review(baseCard, FsrsRating.GOOD, t0)
        val easy = FsrsScheduler.review(baseCard, FsrsRating.EASY, t0)

        assertTrue(again.stabilityDays < hard.stabilityDays)
        assertTrue(hard.stabilityDays < good.stabilityDays)
        assertTrue(good.stabilityDays < easy.stabilityDays)

        // AGAIN marks lapse and schedules same-day review
        assertEquals(1, again.lapses)
        assertEquals(ErrorFamily.SYNTAX, again.lastErrorFamily)
        assertTrue(FsrsScheduler.isDue(again, t0))

        // GOOD clears lastErrorFamily and schedules future review
        assertNull(good.lastErrorFamily)
        assertFalse(FsrsScheduler.isDue(good, t0))
        assertTrue(good.dueEpochMs > t0)

        // Forgetting curve: R(0, S) == 1.0 and R(9*S, S) == 0.5
        assertEquals(1.0, FsrsScheduler.retrievability(good, t0), 0.0001)
        val halfLifeMs = (9.0 * good.stabilityDays * dayMs).toLong()
        assertEquals(0.5, FsrsScheduler.retrievability(good, t0 + halfLifeMs), 0.01)

        // Repeated GOOD grows stability, then AGAIN reduces stability and raises urgency
        val afterSecondGood = FsrsScheduler.review(good, FsrsRating.GOOD, t0 + 3 * dayMs)
        assertTrue(afterSecondGood.stabilityDays > good.stabilityDays)
        assertEquals(2, afterSecondGood.reps)

        val lapsed = FsrsScheduler.review(afterSecondGood, FsrsRating.AGAIN, t0 + 10 * dayMs, ErrorFamily.SCOPE)
        assertTrue(lapsed.stabilityDays < afterSecondGood.stabilityDays)
        assertEquals(1, lapsed.lapses)
        assertTrue(
            FsrsScheduler.urgencyScore(lapsed, t0 + 10 * dayMs) >
                FsrsScheduler.urgencyScore(afterSecondGood, t0 + 3 * dayMs)
        )
    }

    @Test
    fun learningAgentsEngineClassifiesTiersAndBuildsDailyFiveMinutePlan() {
        val now = 1_700_500_000_000L
        val dayMs = 86_400_000L

        // Beginner -> GUIDED
        assertEquals(
            LearnerMasteryTier.GUIDED,
            LearningAgentsEngine.classifyTier(
                completedStepsCount = 3,
                completedLessonsCount = 1,
                cards = emptyList(),
                errorCounts = mapOf(ErrorFamily.DELIMITER to 2),
                nowEpochMs = now
            )
        )

        // Intermediate -> REVIEWED
        assertEquals(
            LearnerMasteryTier.REVIEWED,
            LearningAgentsEngine.classifyTier(
                completedStepsCount = 12,
                completedLessonsCount = 3,
                cards = emptyList(),
                errorCounts = mapOf(ErrorFamily.TYPO to 3),
                nowEpochMs = now
            )
        )

        // Advanced with strong recent retention & low error rate -> INDEPENDENT
        val freshCard = FsrsScheduler.review(
            FsrsCardState("cs-01", TrackId.CSHARP, "الأساسيات"),
            FsrsRating.EASY,
            now - dayMs
        )
        assertEquals(
            LearnerMasteryTier.INDEPENDENT,
            LearningAgentsEngine.classifyTier(
                completedStepsCount = 45,
                completedLessonsCount = 12,
                cards = listOf(freshCard),
                errorCounts = mapOf(ErrorFamily.SYNTAX to 4),
                nowEpochMs = now
            )
        )

        // Plan prioritizes overdue concept first
        val overdueCard = FsrsCardState(
            conceptId = "sql-where",
            trackId = TrackId.DATABASE,
            titleAr = "تصفية الصفوف بـ WHERE",
            stabilityDays = 1.0,
            reps = 2,
            lapses = 1,
            lastReviewEpochMs = now - 7 * dayMs,
            dueEpochMs = now - 3 * dayMs,
            lastErrorFamily = ErrorFamily.SQL_CLAUSE
        )
        val planDue = LearningAgentsEngine.buildDailyFiveMinutePlan(
            cards = listOf(freshCard, overdueCard),
            errorCounts = mapOf(ErrorFamily.SQL_CLAUSE to 4),
            completedStepsCount = 14,
            completedLessonsCount = 3,
            lastTrackId = TrackId.HTML,
            lastLessonId = "html-01",
            streakDays = 5,
            nowEpochMs = now
        )
        assertEquals("خطوتك القادمة · 5 دقائق", planDue.headlineAr)
        assertEquals(1, planDue.dueConceptsCount)
        assertEquals(ErrorFamily.SQL_CLAUSE, planDue.weakestErrorFamily)
        assertEquals("sql-where", planDue.primaryAction.lessonId)
        assertEquals(TrackId.DATABASE, planDue.primaryAction.trackId)

        // When no cards are due, plan recommends a Micro-Drill for the weakest error family
        val planDrill = LearningAgentsEngine.buildDailyFiveMinutePlan(
            cards = listOf(freshCard),
            errorCounts = mapOf(ErrorFamily.ANGULAR_SIGNAL to 5),
            completedStepsCount = 10,
            completedLessonsCount = 2,
            lastTrackId = TrackId.HTML,
            lastLessonId = "html-01",
            streakDays = 2,
            nowEpochMs = now
        )
        assertTrue(planDrill.primaryAction.isMicroDrillRecommended)
        assertEquals(TrackId.ANGULAR, planDrill.primaryAction.trackId)
    }

    @Test
    fun visualTraceEngineTracesCSharpJsAndSqlLogicalOrder() {
        // C# trace tracks variable evolution and changedKeys
        val csCode = """
            int price = 20;
            int qty = 3;
            int total = price * qty;
            Console.WriteLine($"المجموع: {total}");
        """.trimIndent()
        val csFrames = VisualTraceEngine.buildTrace(TrackId.CSHARP, csCode)
        assertEquals(4, csFrames.size)
        assertEquals(setOf("price"), csFrames[0].changedKeys)
        assertEquals("60", csFrames[2].variables["total"])
        assertEquals(setOf("total"), csFrames[2].changedKeys)
        assertEquals(listOf("المجموع: 60"), csFrames[3].outputSoFar)

        // JS trace handles increment
        val jsCode = """
            let count = 1;
            count++;
            console.log(count);
        """.trimIndent()
        val jsFrames = VisualTraceEngine.buildTrace(TrackId.JS, jsCode)
        assertEquals(3, jsFrames.size)
        assertEquals("2", jsFrames[1].variables["count"])
        assertEquals(listOf("2"), jsFrames[2].outputSoFar)

        // SQL trace follows logical clause execution order: FROM -> WHERE -> SELECT -> ORDER BY
        val sqlCode = """
            SELECT name, price
            FROM products
            WHERE price > 20
            ORDER BY price DESC;
        """.trimIndent()
        val sqlFrames = VisualTraceEngine.buildTrace(TrackId.DATABASE, sqlCode)
        assertEquals(4, sqlFrames.size)
        assertTrue(sqlFrames[0].codeLine.startsWith("FROM"))
        assertTrue(sqlFrames[1].codeLine.startsWith("WHERE"))
        assertTrue(sqlFrames[2].codeLine.startsWith("SELECT"))
        assertTrue(sqlFrames[3].codeLine.startsWith("ORDER BY"))
    }

    @Test
    fun microDrillGeneratorPrioritizesWeakErrorFamiliesAndCoversAllTracks() {
        val fullDeck = MicroDrillGenerator.generateDeck(
            weakErrorFamilies = emptyMap(),
            dueCards = emptyList(),
            deckSize = 12
        )
        assertEquals(12, fullDeck.size)
        assertEquals(TrackId.entries.toSet(), fullDeck.map { it.trackId }.toSet())
        assertTrue(fullDeck.any { it.kind == MicroDrillKind.PREDICT_OUTPUT })
        assertTrue(fullDeck.any { it.kind == MicroDrillKind.SPOT_ERROR })
        assertTrue(fullDeck.any { it.kind == MicroDrillKind.CHOOSE_SYNTAX })

        val prioritized = MicroDrillGenerator.generateDeck(
            weakErrorFamilies = mapOf(ErrorFamily.ANGULAR_SIGNAL to 5),
            dueCards = listOf(FsrsCardState("ng-01", TrackId.ANGULAR, "Signals")),
            deckSize = 6
        )
        assertEquals(6, prioritized.size)
        assertEquals(ErrorFamily.ANGULAR_SIGNAL, prioritized.first().errorFamily)
        assertEquals(TrackId.ANGULAR, prioritized.first().trackId)
    }
}
