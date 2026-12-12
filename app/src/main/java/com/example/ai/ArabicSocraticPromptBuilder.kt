package com.example.ai

import com.example.engine.SmartCodeCoachEngine
import com.example.model.TrackId

data class TutorValidationResult(
    val isValid: Boolean,
    val cleanedText: String,
    val rejectReason: String? = null
)

/**
 * Strict Arabic Socratic Grounding Gate & Safety Filter for LiteRT-LM local tutoring.
 * Ensures every prompt is compact, grounded in SmartCodeCoachEngine diagnostics, explains in clear Arabic,
 * never leaks the full solution verbatim, and cleanly falls back to Tier 0 if generation fails quality checks.
 */
object ArabicSocraticPromptBuilder {

    const val MAX_STUDENT_QUESTIONS_PER_LESSON = 4

    val systemInstruction: String = """
        أنت «مدرب خطوة السقراطي» لتعليم البرمجة بالعربية بأسلوب هادئ وواضح ومباشر.
        القواعد الصارمة:
        1) اشرح بعربية مبسطة ومختصرة جدًا (بحد أقصى 4 جمل قصيرة).
        2) ضع أي رمز أو كود برمجي بين علامتي `...` فقط.
        3) وجّه المتعلم لاكتشاف الحل بنفسه؛ يُمنع منعًا باتًا كتابة الحل الكامل أو الكود النهائي جاهزًا للنسخ.
        4) التزم بالتشخيص الدقيق المرفق من محرك الفحص (رقم السطر وفئة الخطأ) دون تخمين.
    """.trimIndent()

    fun buildPrompt(
        context: TutorLessonContext,
        action: TutorQuickAction,
        userQuestion: String? = null
    ): String {
        val actionDirective = when (action) {
            TutorQuickAction.EXPLAIN_ERROR ->
                "اشرح سبب الخطأ للمتعلم بلغة عربية سهلة وأشر لمكانه بدون إعطائه الحل الكامل."
            TutorQuickAction.NEXT_STEP_HINT ->
                "قدّم تلميحًا سقراطيًا صغيرًا للخطوة التالية فقط دون كتابة الكود النهائي."
            TutorQuickAction.DIFFERENT_EXAMPLE ->
                "أعطِ مثالًا مختلفًا تمامًا (بقيم وأسماء مختلفة عن الدرس) يوضّح نفس الفكرة في سطرين فقط."
            TutorQuickAction.FREE_QUESTION ->
                "أجب عن سؤال المتعلم بوضوح وربط مباشر بالدرس دون كشف الحل الكامل."
        }

        val trimmedCode = context.studentCode.trim().take(480)
        val diag = context.diagnostic
        val diagSummary = if (diag != null) {
            "السطر ${diag.lineNumber} (عمود ${diag.column}) | الفئة: ${diag.errorFamily.labelAr} (${diag.errorFamily.id}) | تلميح الطبقة 0: ${diag.arabicHintStage1}"
        } else {
            "لا يوجد خطأ صياغي مكتشف حاليًا."
        }

        val actualOut = buildString {
            val exec = context.executionResult
            if (exec != null) {
                if (!exec.errorMessage.isNullOrBlank()) {
                    append("خطأ تشغيل: ${exec.errorMessage.take(160)}")
                } else if (exec.consoleLines.isNotEmpty()) {
                    append("الناتج المطبوع: ${exec.consoleLines.joinToString(" | ").take(160)}")
                } else if (exec.sqlTables.isNotEmpty()) {
                    val rowCount = exec.sqlTables.sumOf { it.rows.size }
                    append("صفوف SQL: $rowCount صف")
                } else if (exec.statusMessage.isNotBlank()) {
                    append(exec.statusMessage.take(120))
                }
            }
        }.ifBlank { "لم يتم التشغيل بعد" }

        return buildString {
            appendLine("المسار: ${context.trackId.titleAr} (${context.trackId.shortCode})")
            appendLine("الدرس: ${context.lessonTitle}")
            if (context.lessonConcept.isNotBlank()) {
                appendLine("المفهوم: ${context.lessonConcept.take(180)}")
            }
            appendLine("الخطوة الحالية: ${context.stepTitle}")
            if (context.stepObjective.isNotBlank()) {
                appendLine("هدف الخطوة: ${context.stepObjective.take(160)}")
            }
            appendLine("التشخيص الفوري: $diagSummary")
            appendLine("المخرج الفعلي: $actualOut")
            appendLine("كود المتعلم:")
            appendLine("```")
            appendLine(trimmedCode.ifBlank { "// فارغ" })
            appendLine("```")
            if (!userQuestion.isNullOrBlank()) {
                appendLine("سؤال المتعلم: ${userQuestion.trim().take(200)}")
            }
            append("المطلوب: $actionDirective")
        }
    }

    /**
     * Strips Qwen3 `<think>...</think>` internal reasoning traces cleanly so only the final Arabic reply is shown.
     */
    fun stripReasoningTags(raw: String): String {
        val withoutClosedThink = raw.replace(Regex("(?s)<think>.*?</think>"), "")
        val openIdx = withoutClosedThink.indexOf("<think>")
        return if (openIdx >= 0) {
            withoutClosedThink.substring(0, openIdx)
        } else {
            withoutClosedThink
        }.trim()
    }

    /**
     * Safety & Arabic quality gate:
     * 1) Rejects empty/too-short responses.
     * 2) Rejects responses lacking real Arabic prose.
     * 3) Rejects degenerate looping/garbled output.
     * 4) Rejects verbatim leakage of the step's full solution.
     */
    fun validateArabicTutorOutput(
        rawOutput: String,
        expectedSolution: String?
    ): TutorValidationResult {
        val cleaned = stripReasoningTags(rawOutput)
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()

        if (cleaned.length < 18) {
            return TutorValidationResult(false, cleaned, "too_short")
        }

        val arabicCharCount = cleaned.count { it in '\u0600'..'\u06FF' }
        val letterCount = cleaned.count { it.isLetter() }.coerceAtLeast(1)
        val arabicRatio = arabicCharCount.toDouble() / letterCount.toDouble()
        if (arabicCharCount < 8 || arabicRatio < 0.25) {
            return TutorValidationResult(false, cleaned, "insufficient_arabic")
        }

        // Detect degenerate repeated-word or repeated-character loops from quantized LLMs (Unicode/Arabic-safe)
        if (Regex("(.)\\1{9,}").containsMatchIn(cleaned) ||
            Regex("(?:^|\\s)(\\S{3,})(?:\\s+\\1){4,}(?=\\s|$)").containsMatchIn(cleaned)
        ) {
            return TutorValidationResult(false, cleaned, "repetition_loop")
        }

        // Prevent verbatim full solution leakage
        val normalizedSolution = expectedSolution
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            .orEmpty()
        if (normalizedSolution.length >= 18) {
            val normalizedReply = cleaned.replace(Regex("\\s+"), " ")
            if (normalizedReply.contains(normalizedSolution, ignoreCase = true)) {
                return TutorValidationResult(false, cleaned, "solution_leak")
            }
        }

        return TutorValidationResult(true, cleaned)
    }

    /**
     * Deterministic Tier 0 (0MB) Socratic fallback guaranteed to respond instantaneously in clean Arabic
     * whenever no neural model is installed, RAM is low, or a neural response fails the safety gate.
     */
    fun buildTier0FallbackReply(
        context: TutorLessonContext,
        action: TutorQuickAction,
        userQuestion: String? = null
    ): String {
        val diag = context.diagnostic ?: SmartCodeCoachEngine.analyze(
            code = context.studentCode,
            trackId = context.trackId,
            step = null,
            executionResult = context.executionResult
        )

        return when (action) {
            TutorQuickAction.EXPLAIN_ERROR -> {
                if (diag != null) {
                    buildString {
                        appendLine("التركيز الآن على السطر ${diag.lineNumber} (${diag.errorFamily.labelAr}):")
                        appendLine("• ${diag.arabicHintStage1}")
                        appendLine("• ${diag.arabicHintStage2}")
                        append("توجيه سريع: ${diag.guidedFixHint}")
                    }
                } else {
                    "كودك يبدو سليمًا من ناحية الصياغة! جرّب مقارنة الناتج الحالي مع هدف خطوة «${context.stepTitle}» وتأكد من تحديث القيمة المطلوبة."
                }
            }

            TutorQuickAction.NEXT_STEP_HINT -> {
                val tokens = diag?.suggestedTokens?.take(3).orEmpty()
                val tokenLine = if (tokens.isNotEmpty()) {
                    "جرّب الاستعانة بهذه الرموز من الشريط السفلي: ${tokens.joinToString(" · ") { "`$it`" }}."
                } else {
                    "ركّز على تطبيق جزء واحد فقط من هدف الخطوة ثم اضغط «تشغيل وفحص» لترى النتيجة فورًا."
                }
                buildString {
                    appendLine("تلميح للخطوة «${context.stepTitle}»:")
                    if (context.stepObjective.isNotBlank()) {
                        appendLine("• الهدف: ${context.stepObjective.take(140)}")
                    }
                    if (diag != null) {
                        appendLine("• انتبه للسطر ${diag.lineNumber}: ${diag.guidedFixHint}")
                    }
                    append(tokenLine)
                }
            }

            TutorQuickAction.DIFFERENT_EXAMPLE -> buildDifferentExampleAr(context.trackId)

            TutorQuickAction.FREE_QUESTION -> {
                val q = userQuestion?.trim().orEmpty()
                val concept = context.lessonConcept.ifBlank { context.stepObjective }.take(180)
                buildString {
                    if (q.isNotBlank()) {
                        appendLine("بخصوص سؤالك حول «${context.lessonTitle}»:")
                    }
                    if (concept.isNotBlank()) {
                        appendLine("• الفكرة الأساسية هنا: $concept")
                    }
                    if (diag != null) {
                        appendLine("• ملاحظة من فحص كودك الحالي (سطر ${diag.lineNumber}): ${diag.arabicHintStage1}")
                    }
                    append("جرّب تعديل السطر المقصود واضغط «تشغيل وفحص» لنتحقق معًا من الأثر مباشرة.")
                }
            }
        }
    }

    private fun buildDifferentExampleAr(trackId: TrackId): String = when (trackId) {
        TrackId.HTML ->
            "مثال مختلف بنفس الفكرة (بطاقة كتاب):\nنفتح الوسم باسم العنصر ثم نكتب المحتوى ونغلقه بنفس الاسم مثل `<h2>كتاب البرمجة</h2>` و`<p>ملخص قصير</p>`.\nلاحظ كيف يتطابق وسم الفتح والإغلاق دائمًا."
        TrackId.CSS ->
            "مثال مختلف بنفس الفكرة (تنسيق زر):\nنكتب المحدد ثم `{` ثم الخاصية متبوعة بـ `:` والقيمة و`;` مثل `.note { color: #2bb07f; padding: 12px; }`.\nحافظ دائمًا على النقطتين والفاصلة المنقوطة في كل سطر."
        TrackId.JS ->
            "مثال مختلف بنفس الفكرة (حساب فاتورة قهوة):\nنعرّف القيم أولاً بـ `const cups = 3;` ثم نحسب `const total = cups * 15;` ونطبع النتيجة عبر `console.log(total);`.\nلاحظ تطابق اسم المتغير عند الطباعة."
        TrackId.ANGULAR ->
            "مثال مختلف بنفس الفكرة (عدّاد مقاعد في Angular 22):\nنعرّف الحالة بإشارة `seats = signal(8);` ونقرأها داخل القالب بـ `{{ seats() }}`، ونعرض رسالة شرطية باستخدام `@if (seats() > 0) { ... }`."
        TrackId.DATABASE ->
            "مثال مختلف بنفس الفكرة (استعلام جدول الكتب):\nنبدأ باختيار الأعمدة عبر `SELECT title, pages` ثم نحدد الجدول `FROM books` ثم نضيف التصفية `WHERE pages > 100;`.\nتذكّر الترتيب المنطقي: `FROM` ثم `WHERE` ثم `SELECT`."
        TrackId.CSHARP ->
            "مثال مختلف بنفس الفكرة (بطاقة متدرب في C#):\nنحدد نوع المتغير قبل اسمه مثل `string track = \"C#\";` و`int score = 95;` ثم نطبع بـ `Console.WriteLine($\"{track}: {score}\");` مع إنهاء كل سطر بـ `;`."
    }
}
