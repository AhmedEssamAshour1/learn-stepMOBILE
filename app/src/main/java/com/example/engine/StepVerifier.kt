package com.example.engine

import com.example.model.ExecutionResult
import com.example.model.LessonStep
import com.example.model.StepVerificationResult

object StepVerifier {

    fun verify(
        code: String,
        step: LessonStep,
        executionResult: ExecutionResult? = null
    ): StepVerificationResult {
        // Observe steps confirm conceptual understanding
        if (step.type.equals("observe", ignoreCase = true)) {
            return StepVerificationResult(
                passed = true,
                headline = "تم استيعاب الخطوة",
                detail = step.benefit.ifBlank { "أحسنت! انتقل الآن إلى الخطوة العملية التالية." }
            )
        }

        // Check step-specific regex diagnostic rules first
        for (rule in step.errorRules) {
            val match = runCatching {
                val options = mutableSetOf<RegexOption>()
                if (rule.flags.contains('i', ignoreCase = true)) options.add(RegexOption.IGNORE_CASE)
                if (rule.flags.contains('m', ignoreCase = true)) options.add(RegexOption.MULTILINE)
                Regex(rule.pattern, options).find(code)
            }.getOrNull()

            if (match != null) {
                val lineNumber = lineNumberForOffset(code, match.range.first)
                return StepVerificationResult(
                    passed = false,
                    headline = "ملاحظة في صياغة الكود (سطر $lineNumber)",
                    detail = rule.message,
                    isDiagnosticWarning = true,
                    errorLine = lineNumber
                )
            }
        }

        val normalizedCode = normalizeCode(code)

        // Check C# expected runtime output if available
        if (!step.expectedOutput.isNullOrBlank() && executionResult != null && executionResult.errorMessage == null) {
            val actualOut = executionResult.consoleLines.joinToString("\n").trim()
            val targetOut = step.expectedOutput.trim()
            if (actualOut == targetOut) {
                return StepVerificationResult(
                    passed = true,
                    headline = "ممتاز! المخرجات مطابقة تمامًا",
                    detail = step.benefit.ifBlank { "حققت المخرجات المتوقعة بنجاح." }
                )
            }
        }

        val targets = listOfNotNull(
            step.to,
            step.expectedLine,
            step.solution
        ).map { it.trim() }.filter { it.isNotEmpty() }.distinct()

        if (targets.isEmpty()) {
            val hasCode = code.trim().isNotEmpty()
            return if (hasCode && executionResult?.errorMessage == null) {
                StepVerificationResult(
                    passed = true,
                    headline = "تم تشغيل الكود بنجاح",
                    detail = step.benefit.ifBlank { "يمكنك المتابعة إلى الخطوة التالية." }
                )
            } else if (executionResult?.errorMessage != null) {
                val errLine = executionResult.errorLine ?: findLikelyErrorLine(code, step)
                StepVerificationResult(
                    passed = false,
                    headline = "تحقق من خطأ التشغيل",
                    detail = executionResult.errorMessage,
                    isDiagnosticWarning = true,
                    errorLine = errLine
                )
            } else {
                StepVerificationResult(
                    passed = false,
                    headline = "المحرر فارغ حاليًا",
                    detail = "اكتب الكود المطلوب في المحرر ثم اضغط شغّل وافحص.",
                    errorLine = 1
                )
            }
        }

        val passed = targets.any { target ->
            val normTarget = normalizeCode(target)
            normTarget.isNotEmpty() && (
                normalizedCode.contains(normTarget, ignoreCase = false) ||
                    normalizeLoose(code).contains(normalizeLoose(target), ignoreCase = true)
                )
        }

        return if (passed) {
            StepVerificationResult(
                passed = true,
                headline = "أحسنت! خطوة مكتملة بنجاح",
                detail = step.benefit.ifBlank { "التعديل صحيح ومطابق لهدف هذه الخطوة." }
            )
        } else {
            val primaryTarget = step.to ?: step.expectedLine ?: step.solution ?: ""
            val hintPreview = executionResult?.errorMessage
                ?: step.hints.firstOrNull()
                ?: "تحقق من كتابة التعديل المطلوب بدقة: $primaryTarget"
            val detectedLine = executionResult?.errorLine ?: findLikelyErrorLine(code, step)
            StepVerificationResult(
                passed = false,
                headline = if (detectedLine != null) {
                    "قريب جدًا — راجع السطر $detectedLine"
                } else {
                    "قريب جدًا — لم يكتمل التعديل بعد"
                },
                detail = hintPreview,
                errorLine = detectedLine
            )
        }
    }

    private fun lineNumberForOffset(code: String, offset: Int): Int {
        val safe = offset.coerceIn(0, code.length)
        return code.substring(0, safe).count { it == '\n' } + 1
    }

    private fun findLikelyErrorLine(code: String, step: LessonStep): Int? {
        if (code.isBlank()) return 1
        val fromText = step.from?.trim()
        if (!fromText.isNullOrEmpty()) {
            val idx = code.indexOf(fromText, ignoreCase = true)
            if (idx >= 0) return lineNumberForOffset(code, idx)
        }
        // Check for obvious unbalanced quotes or brackets per line
        val lines = code.lines()
        lines.forEachIndexed { idx, line ->
            val opens = line.count { it == '(' || it == '{' }
            val closes = line.count { it == ')' || it == '}' }
            val openTags = line.count { it == '<' }
            val closeTags = line.count { it == '>' }
            if (openTags > closeTags) return idx + 1
            if (opens > closes && !line.trimEnd().endsWith("{")) return idx + 1
        }
        return lines.indexOfLast { it.isNotBlank() }.takeIf { it >= 0 }?.plus(1) ?: 1
    }

    fun applySolution(currentCode: String, step: LessonStep): String {
        val from = step.from
        val to = step.to
        if (!from.isNullOrEmpty() && !to.isNullOrEmpty()) {
            if (currentCode.contains(from)) {
                return currentCode.replaceFirst(from, to)
            }
            if (currentCode.contains(to)) {
                return currentCode
            }
        }

        val solution = step.solution ?: step.expectedLine ?: step.to
        if (!solution.isNullOrBlank()) {
            if (currentCode.isBlank() || step.type.equals("build", ignoreCase = true)) {
                return solution
            }
            if (!currentCode.contains(solution)) {
                return "$currentCode\n$solution".trim()
            }
        }
        return currentCode
    }

    private fun normalizeCode(text: String): String =
        text.replace("\r\n", "\n")
            .replace(Regex("[ \\t]+"), " ")
            .trim()

    private fun normalizeLoose(text: String): String =
        text.replace("\r\n", "\n")
            .replace("\"", "'")
            .replace(Regex("\\s+"), " ")
            .trim()
}
