package com.example

import com.example.ai.ArabicSocraticPromptBuilder
import com.example.ai.DeviceAiProfiler
import com.example.ai.DeviceAiTier
import com.example.ai.LocalAiCatalog
import com.example.ai.NetworkTransportType
import com.example.ai.Tier0FallbackTutorEngine
import com.example.ai.TutorBackendType
import com.example.ai.TutorLessonContext
import com.example.ai.TutorQuickAction
import com.example.engine.SmartCodeCoachEngine
import com.example.model.ExecutionResult
import com.example.model.TrackId
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StepLearnLocalAiTest {

    @Test
    fun deviceAiProfilerClassifiesLowStandardAndProTiersAccurately() {
        // Low Tier (< 3.5 GB RAM) -> Tier 0 Instant only
        val low = DeviceAiProfiler.classifyDevice(
            totalRamMb = 3_072L,
            availableRamMb = 900L,
            freeStorageMb = 4_000L,
            networkType = NetworkTransportType.WIFI
        )
        assertEquals(DeviceAiTier.LOW_TIER_INSTANT, low.recommendedTier)
        assertNull(low.recommendedModel)
        assertFalse(DeviceAiProfiler.isModelSupportedOnDevice(low, LocalAiCatalog.QWEN3_0_6B))

        // Standard Tier (4GB - 6GB RAM) -> Recommends Qwen3-0.6B
        val standard = DeviceAiProfiler.classifyDevice(
            totalRamMb = 4_096L,
            availableRamMb = 1_800L,
            freeStorageMb = 2_400L,
            networkType = NetworkTransportType.WIFI
        )
        assertEquals(DeviceAiTier.STANDARD_TIER_LITE, standard.recommendedTier)
        assertEquals(LocalAiCatalog.QWEN3_0_6B, standard.recommendedModel)
        assertTrue(DeviceAiProfiler.isModelSupportedOnDevice(standard, LocalAiCatalog.QWEN3_0_6B))
        assertFalse(DeviceAiProfiler.isModelSupportedOnDevice(standard, LocalAiCatalog.QWEN25_1_5B))
        assertTrue(DeviceAiProfiler.hasEnoughStorageFor(standard, LocalAiCatalog.QWEN3_0_6B))

        // Pro Tier (6GB+ RAM) -> Supports both Qwen3-0.6B and optional Qwen2.5-1.5B-Instruct
        val pro = DeviceAiProfiler.classifyDevice(
            totalRamMb = 8_192L,
            availableRamMb = 4_200L,
            freeStorageMb = 6_000L,
            networkType = NetworkTransportType.CELLULAR
        )
        assertEquals(DeviceAiTier.PRO_TIER_ADVANCED, pro.recommendedTier)
        assertNotNull(pro.recommendedModel)
        assertTrue(DeviceAiProfiler.isModelSupportedOnDevice(pro, LocalAiCatalog.QWEN3_0_6B))
        assertTrue(DeviceAiProfiler.isModelSupportedOnDevice(pro, LocalAiCatalog.QWEN25_1_5B))
        assertTrue(DeviceAiProfiler.hasEnoughStorageFor(pro, LocalAiCatalog.QWEN25_1_5B))

        // Insufficient free storage check
        val tightStorage = DeviceAiProfiler.classifyDevice(
            totalRamMb = 8_192L,
            availableRamMb = 4_000L,
            freeStorageMb = 500L,
            networkType = NetworkTransportType.WIFI
        )
        assertFalse(DeviceAiProfiler.hasEnoughStorageFor(tightStorage, LocalAiCatalog.QWEN3_0_6B))
    }

    @Test
    fun localAiCatalogUsesUngatedLitertCommunityUrlsOnly() {
        assertEquals(2, LocalAiCatalog.allModels.size)
        LocalAiCatalog.allModels.forEach { spec ->
            assertTrue(spec.downloadUrl.startsWith("https://huggingface.co/litert-community/"))
            assertTrue(spec.fileName.endsWith(".litertlm"))
            assertTrue(spec.licenseLabel.contains("Apache 2.0"))
        }
    }

    @Test
    fun arabicSocraticPromptBuilderGroundsDiagnosticAndStripsThinkTags() {
        val code = "int total = 15\nConsole.WriteLine(total);"
        val diag = SmartCodeCoachEngine.analyze(code, TrackId.CSHARP)
        assertNotNull(diag)

        val ctx = TutorLessonContext(
            trackId = TrackId.CSHARP,
            lessonId = "cs-02",
            lessonTitle = "المتغيرات والطباعة في C#",
            lessonConcept = "في C# ننهي كل جملة بفاصلة منقوطة.",
            stepTitle = "تعريف المتغير total",
            stepObjective = "أضف الفاصلة المنقوطة في نهاية السطر الأول",
            stepInstruction = "راجع نهاية السطر الأول",
            expectedSolution = "int total = 15;\nConsole.WriteLine(total);",
            studentCode = code,
            diagnostic = diag,
            executionResult = ExecutionResult(errorMessage = "Missing semicolon", errorLine = 1)
        )

        val prompt = ArabicSocraticPromptBuilder.buildPrompt(ctx, TutorQuickAction.EXPLAIN_ERROR)
        assertTrue(prompt.contains("السطر 1"))
        assertTrue(prompt.contains("قواعد الصياغة"))
        assertTrue(prompt.contains("int total = 15"))
        assertTrue(prompt.contains("Missing semicolon"))
        assertTrue(ArabicSocraticPromptBuilder.systemInstruction.contains("يُمنع منعًا باتًا كتابة الحل الكامل"))

        // Strips Qwen3 <think>...</think> reasoning block cleanly
        val withThink = "<think>internal english reasoning...</think>\nلاحظ السطر 1 في كودك، ينقصه الرمز `;` في النهاية."
        val cleaned = ArabicSocraticPromptBuilder.stripReasoningTags(withThink)
        assertFalse(cleaned.contains("<think>"))
        assertTrue(cleaned.startsWith("لاحظ السطر 1"))
    }

    @Test
    fun safetyGateRejectsSolutionLeakNonArabicAndLoopsAndAcceptsValidArabicSocraticReply() {
        val expectedSolution = "SELECT name, price FROM products WHERE price > 20;"

        // 1. Valid Arabic Socratic reply -> accepted
        val valid = ArabicSocraticPromptBuilder.validateArabicTutorOutput(
            rawOutput = "تأكد من إضافة شرط التصفية باستخدام `WHERE` بعد تحديد الجدول `products` لمقارنة السعر.",
            expectedSolution = expectedSolution
        )
        assertTrue(valid.isValid)

        // 2. Verbatim solution leakage -> rejected
        val leaked = ArabicSocraticPromptBuilder.validateArabicTutorOutput(
            rawOutput = "انسخ هذا الحل مباشرة: SELECT name, price FROM products WHERE price > 20;",
            expectedSolution = expectedSolution
        )
        assertFalse(leaked.isValid)
        assertEquals("solution_leak", leaked.rejectReason)

        // 3. English-only output -> rejected
        val englishOnly = ArabicSocraticPromptBuilder.validateArabicTutorOutput(
            rawOutput = "Check your WHERE clause right after FROM products to filter rows properly.",
            expectedSolution = expectedSolution
        )
        assertFalse(englishOnly.isValid)
        assertEquals("insufficient_arabic", englishOnly.rejectReason)

        // 4. Too short output -> rejected
        val tooShort = ArabicSocraticPromptBuilder.validateArabicTutorOutput(
            rawOutput = "جرب ثانية",
            expectedSolution = expectedSolution
        )
        assertFalse(tooShort.isValid)
        assertEquals("too_short", tooShort.rejectReason)

        // 5. Degenerate repetition loop -> rejected
        val looped = ArabicSocraticPromptBuilder.validateArabicTutorOutput(
            rawOutput = "راجع السطر راجع السطر راجع راجع راجع راجع راجع راجع الآن",
            expectedSolution = expectedSolution
        )
        assertFalse(looped.isValid)
        assertEquals("repetition_loop", looped.rejectReason)
    }

    @Test
    fun tier0FallbackTutorEngineStreamsValidArabicForAllActionsAndTracks() = runBlocking {
        val engine = Tier0FallbackTutorEngine()
        assertEquals(TutorBackendType.TIER_0_INSTANT, engine.activeBackend.value)

        for (track in TrackId.entries) {
            val ctx = TutorLessonContext(
                trackId = track,
                lessonId = "${track.id}-01",
                lessonTitle = "درس ${track.titleAr}",
                lessonConcept = "تعلم أساسيات ${track.titleAr} خطوة بخطوة.",
                stepTitle = "الخطوة الأولى",
                stepObjective = "اكتب أول سطر صحيح",
                stepInstruction = "طبّق المطلوب في المحرر",
                expectedSolution = null,
                studentCode = "",
                diagnostic = SmartCodeCoachEngine.analyze("", track),
                executionResult = null
            )

            for (action in TutorQuickAction.entries) {
                val chunks = engine.streamTutorReply(
                    context = ctx,
                    action = action,
                    userQuestion = if (action == TutorQuickAction.FREE_QUESTION) "كيف أبدأ؟" else null
                ).toList()

                assertTrue("Expected streamed chunks for ${track.id}/${action.id}", chunks.isNotEmpty())
                val fullText = chunks.joinToString("")
                val check = ArabicSocraticPromptBuilder.validateArabicTutorOutput(fullText, null)
                assertTrue(
                    "Tier 0 fallback must always pass Arabic quality gate (${track.id}/${action.id}): $fullText",
                    check.isValid
                )
            }
        }
    }
}
