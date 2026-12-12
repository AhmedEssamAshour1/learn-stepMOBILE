package com.example.engine

import com.example.model.ExecutionResult
import com.example.model.LessonStep
import com.example.model.TrackId
import kotlin.math.min

/**
 * 15 structured diagnostic error families tracked across all 6 languages by SmartCodeCoachEngine
 * and FsrsScheduler / LearningAgentsEngine.
 */
enum class ErrorFamily(val id: String, val labelAr: String) {
    DELIMITER("delimiter", "الأقواس والوسوم غير المغلقة"),
    TYPO("typo", "الأخطاء الإملائية في الكلمات المفتاحية"),
    SYNTAX("syntax", "قواعد الصياغة والفاصلة المنقوطة"),
    SCOPE("scope", "النطاق وتداخل الكتل"),
    NAME("name", "أسماء المتغيرات والمعرّفات"),
    OUTPUT("output", "تطابق المخرجات المتوقعة"),
    INCOMPLETE("incomplete", "اكتمال الكود المطلوب"),
    HTML_TAG("html_tag", "بنية وسوم HTML والسمات"),
    CSS_PROPERTY("css_property", "خصائص وقيم CSS"),
    JS_FUNCTION("js_function", "دوال وتراكيب JavaScript"),
    ANGULAR_SIGNAL("angular_signal", "إشارات Angular 22 (Signals)"),
    ANGULAR_CONTROL_FLOW("angular_control_flow", "تحكم القوالب @if / @for"),
    SQL_CLAUSE("sql_clause", "ترتيب وعبارات SQL"),
    CSHARP_TYPE("csharp_type", "أنواع البيانات في C#"),
    RUNTIME_LOGIC("runtime_logic", "منطق التشغيل والحساب")
}

/**
 * Structured 0MB instant (<5ms) diagnostic result produced by [SmartCodeCoachEngine].
 */
data class CodeDiagnostic(
    val errorFamily: ErrorFamily,
    val lineNumber: Int,
    val column: Int,
    val arabicHintStage1: String,
    val arabicHintStage2: String,
    val englishHint: String,
    val suggestedTokens: List<String>,
    val guidedFixHint: String
)

/**
 * Tier 0 (0MB, <5ms) deterministic offline code coach inspired by Learn Step's smart-code-coach.js
 * and extended across all 6 tracks (HTML, CSS, JavaScript, SQL, C#, Angular 22).
 */
object SmartCodeCoachEngine {

    private val voidHtmlTags = setOf(
        "area", "base", "br", "col", "embed", "hr", "img", "input",
        "link", "meta", "param", "source", "track", "wbr", "!doctype"
    )

    private val htmlTagVocab = listOf(
        "html", "head", "title", "body", "header", "nav", "main", "section", "article", "footer",
        "h1", "h2", "h3", "h4", "p", "span", "div", "a", "img", "ul", "ol", "li",
        "button", "form", "input", "label", "table", "thead", "tbody", "tr", "th", "td", "strong", "em"
    )

    private val cssPropertyVocab = listOf(
        "color", "background", "background-color", "display", "flex-direction", "justify-content",
        "align-items", "gap", "padding", "margin", "border", "border-radius", "width", "height",
        "max-width", "font-size", "font-weight", "line-height", "text-align", "grid-template-columns",
        "position", "box-shadow", "opacity", "transition"
    )

    private val jsKeywordVocab = listOf(
        "const", "let", "var", "function", "return", "if", "else", "for", "while",
        "switch", "case", "console", "document", "window", "true", "false", "null", "async", "await"
    )

    private val angularVocab = listOf(
        "signal", "computed", "effect", "standalone", "template", "selector", "imports",
        "input", "output", "@Component", "@if", "@for", "@else", "@switch"
    )

    private val sqlKeywordVocab = listOf(
        "SELECT", "FROM", "WHERE", "JOIN", "INNER", "LEFT", "ORDER", "GROUP", "BY",
        "LIMIT", "INSERT", "INTO", "VALUES", "UPDATE", "SET", "DELETE", "CREATE", "TABLE",
        "COUNT", "SUM", "AVG", "DISTINCT", "HAVING", "AND", "OR", "AS"
    )

    private val csharpVocab = listOf(
        "Console", "WriteLine", "Write", "string", "int", "double", "decimal", "bool",
        "var", "if", "else", "for", "foreach", "while", "return", "true", "false", "void", "List"
    )

    fun analyze(
        code: String,
        trackId: TrackId,
        step: LessonStep? = null,
        executionResult: ExecutionResult? = null
    ): CodeDiagnostic? {
        val trimmed = code.trim()

        // 1. Incomplete / empty editor check
        if (trimmed.isEmpty() || trimmed == "// TODO" || trimmed == "...") {
            val starterTokens = defaultTokensFor(trackId, step)
            return CodeDiagnostic(
                errorFamily = ErrorFamily.INCOMPLETE,
                lineNumber = 1,
                column = 1,
                arabicHintStage1 = "المحرر ما زال فارغًا — ابدأ بكتابة أول سطر للخطوة الحالية.",
                arabicHintStage2 = "استعن بشرائح الإكمال الذكي فوق لوحة المفاتيح أو لبنات البناء للبدء بسرعة.",
                englishHint = "The editor is empty. Start by writing the first line for this step.",
                suggestedTokens = starterTokens,
                guidedFixHint = "ابدأ عند السطر 1 باستخدام أحد الرموز المقترحة في الشريط السفلي."
            )
        }

        // 2. Unclosed quotes / brackets / HTML tags (delimiter family)
        detectDelimiterIssue(code, trackId)?.let { return it }

        // 3. Language-specific syntax & typo checks
        when (trackId) {
            TrackId.HTML -> {
                detectHtmlIssues(code)?.let { return it }
            }
            TrackId.CSS -> {
                detectCssIssues(code)?.let { return it }
            }
            TrackId.JS -> {
                detectJsIssues(code)?.let { return it }
            }
            TrackId.ANGULAR -> {
                detectAngularIssues(code)?.let { return it }
            }
            TrackId.DATABASE -> {
                detectSqlIssues(code, executionResult)?.let { return it }
            }
            TrackId.CSHARP -> {
                detectCSharpIssues(code, executionResult)?.let { return it }
            }
        }

        // 4. Runtime execution error fallback
        if (executionResult?.errorMessage != null) {
            val errLine = executionResult.errorLine ?: 1
            return CodeDiagnostic(
                errorFamily = ErrorFamily.RUNTIME_LOGIC,
                lineNumber = errLine,
                column = 1,
                arabicHintStage1 = "حدث خطأ أثناء تشغيل الكود في السطر $errLine — راجع القيم والعمليات هناك.",
                arabicHintStage2 = executionResult.errorMessage,
                englishHint = "Runtime error on line $errLine: ${executionResult.errorMessage}",
                suggestedTokens = defaultTokensFor(trackId, step),
                guidedFixHint = "افحص السطر $errLine وتأكد من صحة الأسماء وأنواع البيانات قبل إعادة التشغيل."
            )
        }

        // 5. Expected runtime output mismatch (output family)
        val expectedOutput = step?.expectedOutput?.trim()
        if (!expectedOutput.isNullOrBlank() && executionResult != null) {
            val actual = executionResult.consoleLines.joinToString("\n").trim()
            if (actual != expectedOutput) {
                val printLine = findLineContaining(code, "WriteLine")
                    ?: findLineContaining(code, "console.log")
                    ?: code.lines().size
                return CodeDiagnostic(
                    errorFamily = ErrorFamily.OUTPUT,
                    lineNumber = printLine,
                    column = 1,
                    arabicHintStage1 = "الكود يعمل بدون أخطاء صياغية، لكن الناتج المطبوع يختلف عن المطلوب.",
                    arabicHintStage2 = "قارن النص أو القيمة المحسوبة في السطر $printLine مع الناتج المتوقع للخطوة.",
                    englishHint = "Your code ran cleanly, but the printed output does not match the expected output yet.",
                    suggestedTokens = listOf(if (trackId == TrackId.CSHARP) "Console.WriteLine(" else "console.log("),
                    guidedFixHint = "راجع السطر $printLine: الناتج الحالي «${actual.ifBlank { "فارغ" }}» يحتاج مطابقة المطلوب."
                )
            }
        }

        // 6. Unmodified `step.from` edit target (incomplete family)
        val fromTarget = step?.from?.trim()
        if (!fromTarget.isNullOrEmpty() && code.contains(fromTarget)) {
            val targetLine = findLineContaining(code, fromTarget) ?: 1
            val col = (code.lines().getOrNull(targetLine - 1)?.indexOf(fromTarget) ?: 0) + 1
            return CodeDiagnostic(
                errorFamily = ErrorFamily.INCOMPLETE,
                lineNumber = targetLine,
                column = col,
                arabicHintStage1 = "ما زالت القيمة القديمة موجودة في السطر $targetLine — عدّلها لتطبيق هدف الخطوة.",
                arabicHintStage2 = "ابحث عن `$fromTarget` في السطر $targetLine واستبدله حسب وصف المهمة.",
                englishHint = "The original value on line $targetLine hasn't been updated yet.",
                suggestedTokens = extractGuidedTokens(step, trackId),
                guidedFixHint = "انتقل إلى السطر $targetLine (العمود $col) وعدّل الجزء المظلل بدون حذف البنية المحيطة."
            )
        }

        return null
    }

    private fun detectDelimiterIssue(code: String, trackId: TrackId): CodeDiagnostic? {
        // Check unmatched quotes per line first (skip HTML/Angular multiline template backticks)
        val lines = code.lines()
        lines.forEachIndexed { idx, line ->
            val stripped = line.replace("\\\"", "").replace("\\'", "")
            val dq = stripped.count { it == '"' }
            if (dq % 2 != 0 && !line.trimStart().startsWith("//") && !line.trimStart().startsWith("--")) {
                val col = line.indexOf('"') + 1
                return CodeDiagnostic(
                    errorFamily = ErrorFamily.DELIMITER,
                    lineNumber = idx + 1,
                    column = col.coerceAtLeast(1),
                    arabicHintStage1 = "يوجد نص مفتوح بعلامة تنصيص مزدوجة `\"` لم يُغلق في السطر ${idx + 1}.",
                    arabicHintStage2 = "أغلق علامة التنصيص `\"` في نهاية القيمة النصية داخل السطر ${idx + 1}.",
                    englishHint = "Unclosed double quote (\") detected on line ${idx + 1}.",
                    suggestedTokens = listOf("\"", "\";"),
                    guidedFixHint = "السطر ${idx + 1}، العمود $col: أضف علامة `\"` لإغلاق النص."
                )
            }
            if (trackId == TrackId.DATABASE || trackId == TrackId.JS || trackId == TrackId.ANGULAR) {
                val sq = stripped.count { it == '\'' }
                if (sq % 2 != 0 && !line.trimStart().startsWith("//") && !line.trimStart().startsWith("--")) {
                    val col = line.indexOf('\'') + 1
                    return CodeDiagnostic(
                        errorFamily = ErrorFamily.DELIMITER,
                        lineNumber = idx + 1,
                        column = col.coerceAtLeast(1),
                        arabicHintStage1 = "علامة التنصيص المفردة `'` مفتوحة بدون إغلاق في السطر ${idx + 1}.",
                        arabicHintStage2 = "تأكد من إغلاق النص بعلامة `'` في السطر ${idx + 1}.",
                        englishHint = "Unclosed single quote (') on line ${idx + 1}.",
                        suggestedTokens = listOf("'", "';"),
                        guidedFixHint = "السطر ${idx + 1}، العمود $col: أضف `'` في نهاية القيمة."
                    )
                }
            }
        }

        // Balanced brackets stack (), {}, []
        data class BracketEntry(val ch: Char, val line: Int, val col: Int)
        val stack = ArrayDeque<BracketEntry>()
        var inSingle = false
        var inDouble = false
        var lineNo = 1
        var colNo = 0

        for (i in code.indices) {
            val c = code[i]
            if (c == '\n') {
                lineNo++
                colNo = 0
                continue
            }
            colNo++
            val prevEscaped = i > 0 && code[i - 1] == '\\'
            if (c == '"' && !inSingle && !prevEscaped) {
                inDouble = !inDouble
                continue
            }
            if (c == '\'' && !inDouble && !prevEscaped) {
                inSingle = !inSingle
                continue
            }
            if (inSingle || inDouble) continue

            when (c) {
                '(', '{', '[' -> stack.addLast(BracketEntry(c, lineNo, colNo))
                ')', '}', ']' -> {
                    val expectedOpen = when (c) {
                        ')' -> '('
                        '}' -> '{'
                        else -> '['
                    }
                    if (stack.isEmpty() || stack.last().ch != expectedOpen) {
                        return CodeDiagnostic(
                            errorFamily = ErrorFamily.DELIMITER,
                            lineNumber = lineNo,
                            column = colNo,
                            arabicHintStage1 = "يوجد قوس إغلاق `$c` زائد أو غير متطابق في السطر $lineNo.",
                            arabicHintStage2 = "تأكد أن كل قوس فتح يقابله قوس إغلاق من نفس النوع قبل السطر $lineNo.",
                            englishHint = "Unexpected closing bracket '$c' at line $lineNo, column $colNo.",
                            suggestedTokens = listOf("$expectedOpen", "$c"),
                            guidedFixHint = "راجع القوس `$c` عند السطر $lineNo، العمود $colNo."
                        )
                    }
                    stack.removeLast()
                }
            }
        }

        if (stack.isNotEmpty()) {
            val unclosed = stack.last()
            val closer = when (unclosed.ch) {
                '(' -> ")"
                '{' -> "}"
                else -> "]"
            }
            return CodeDiagnostic(
                errorFamily = ErrorFamily.DELIMITER,
                lineNumber = unclosed.line,
                column = unclosed.col,
                arabicHintStage1 = "فتحت القوس `${unclosed.ch}` في السطر ${unclosed.line} ولم تغلقه بعد.",
                arabicHintStage2 = "أضف قوس الإغلاق `$closer` لإغلاق الكتلة أو التعبير بشكل صحيح.",
                englishHint = "Unclosed '${unclosed.ch}' opened at line ${unclosed.line}, column ${unclosed.col}.",
                suggestedTokens = listOf(closer, "$closer;"),
                guidedFixHint = "أضف `$closer` لمقابلة `${unclosed.ch}` المفتوح في السطر ${unclosed.line}."
            )
        }

        // HTML tag balance check
        if (trackId == TrackId.HTML) {
            return detectUnclosedHtmlTag(code)
        }
        return null
    }

    private fun detectUnclosedHtmlTag(code: String): CodeDiagnostic? {
        data class OpenTag(val name: String, val line: Int, val col: Int)
        val stack = ArrayDeque<OpenTag>()
        val tagRegex = Regex("""<(/?)([A-Za-z][A-Za-z0-9-]*)([^>]*?)(/?)>""")

        // Also catch raw `<tag` missing `>`
        code.lines().forEachIndexed { idx, line ->
            val lt = line.count { it == '<' }
            val gt = line.count { it == '>' }
            if (lt > gt) {
                val col = line.lastIndexOf('<') + 1
                return CodeDiagnostic(
                    errorFamily = ErrorFamily.DELIMITER,
                    lineNumber = idx + 1,
                    column = col.coerceAtLeast(1),
                    arabicHintStage1 = "يوجد وسم HTML ناقص علامة الإغلاق `>` في السطر ${idx + 1}.",
                    arabicHintStage2 = "أكمل كتابة الوسم بإضافة `>` في السطر ${idx + 1}.",
                    englishHint = "Missing closing '>' for HTML tag on line ${idx + 1}.",
                    suggestedTokens = listOf(">", "</>"),
                    guidedFixHint = "السطر ${idx + 1}، العمود $col: أغلق الوسم بعلامة `>`."
                )
            }
        }

        for (m in tagRegex.findAll(code)) {
            val isClosing = m.groupValues[1] == "/"
            val name = m.groupValues[2].lowercase()
            val isSelfClosing = m.groupValues[4] == "/" || name in voidHtmlTags
            if (isSelfClosing) continue

            val pos = offsetToLineCol(code, m.range.first)
            if (!isClosing) {
                stack.addLast(OpenTag(name, pos.first, pos.second))
            } else {
                val matchIdx = stack.indexOfLast { it.name == name }
                if (matchIdx == stack.lastIndex && matchIdx >= 0) {
                    stack.removeLast()
                } else if (matchIdx >= 0) {
                    val unclosedInner = stack.last()
                    return CodeDiagnostic(
                        errorFamily = ErrorFamily.DELIMITER,
                        lineNumber = unclosedInner.line,
                        column = unclosedInner.col,
                        arabicHintStage1 = "فتحت الوسم `<${unclosedInner.name}>` في السطر ${unclosedInner.line} ولم تغلقه قبل `</$name>`.",
                        arabicHintStage2 = "أضف وسم الإغلاق `</${unclosedInner.name}>` قبل `</$name>`.",
                        englishHint = "Unclosed HTML tag <${unclosedInner.name}> opened on line ${unclosedInner.line} before closing </$name>.",
                        suggestedTokens = listOf("</${unclosedInner.name}>", "</>"),
                        guidedFixHint = "أضف `</${unclosedInner.name}>` لإغلاق الوسم المفتوح في السطر ${unclosedInner.line}."
                    )
                } else {
                    return CodeDiagnostic(
                        errorFamily = ErrorFamily.DELIMITER,
                        lineNumber = pos.first,
                        column = pos.second,
                        arabicHintStage1 = "وسم الإغلاق `</$name>` في السطر ${pos.first} لا يقابله وسم فتح مفتوح.",
                        arabicHintStage2 = "تأكد من وجود وسم الفتح `<$name>` قبل `</$name>` بنفس الاسم.",
                        englishHint = "Closing tag </$name> on line ${pos.first} has no matching opening tag.",
                        suggestedTokens = listOf("<$name>", "</$name>"),
                        guidedFixHint = "راجع السطر ${pos.first}: تأكد من تطابق وسم الفتح مع `</$name>`."
                    )
                }
            }
        }

        if (stack.isNotEmpty()) {
            val open = stack.last()
            return CodeDiagnostic(
                errorFamily = ErrorFamily.DELIMITER,
                lineNumber = open.line,
                column = open.col,
                arabicHintStage1 = "فتحت الوسم `<${open.name}>` في السطر ${open.line} ولم تغلقه.",
                arabicHintStage2 = "أضف وسم الإغلاق `</${open.name}>` بعد المحتوى مباشرة.",
                englishHint = "Unclosed HTML tag <${open.name}> opened on line ${open.line}.",
                suggestedTokens = listOf("</${open.name}>", "</>"),
                guidedFixHint = "أضف `</${open.name}>` لإغلاق الوسم المفتوح في السطر ${open.line}."
            )
        }
        return null
    }

    private fun detectHtmlIssues(code: String): CodeDiagnostic? {
        val tagRegex = Regex("""<([A-Za-z][A-Za-z0-9-]*)""")
        for (m in tagRegex.findAll(code)) {
            val tag = m.groupValues[1].lowercase()
            if (tag !in htmlTagVocab && tag !in voidHtmlTags && !tag.startsWith("app-")) {
                val closest = findClosestWord(tag, htmlTagVocab, maxDistance = 1)
                if (closest != null) {
                    val (line, col) = offsetToLineCol(code, m.range.first)
                    return CodeDiagnostic(
                        errorFamily = ErrorFamily.TYPO,
                        lineNumber = line,
                        column = col,
                        arabicHintStage1 = "يبدو أن اسم الوسم `<$tag>` في السطر $line يحتوي على خطأ إملائي بسيط.",
                        arabicHintStage2 = "هل تقصد الوسم القياسي `<$closest>` بدلاً من `<$tag>`؟",
                        englishHint = "Possible typo in HTML tag <$tag> on line $line. Did you mean <$closest>?",
                        suggestedTokens = listOf("<$closest>", "</$closest>"),
                        guidedFixHint = "السطر $line: راجع تهجئة الوسم `<$tag>` (الأقرب: `<$closest>`)."
                    )
                }
            }
        }
        return null
    }

    private fun detectCssIssues(code: String): CodeDiagnostic? {
        var insideBlock = false
        code.lines().forEachIndexed { idx, raw ->
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("/*") || line.startsWith("*")) return@forEachIndexed
            if (line.contains("{")) {
                insideBlock = true
                return@forEachIndexed
            }
            if (line.contains("}")) {
                insideBlock = false
                return@forEachIndexed
            }
            if (insideBlock) {
                if (!line.contains(":")) {
                    return CodeDiagnostic(
                        errorFamily = ErrorFamily.SYNTAX,
                        lineNumber = idx + 1,
                        column = 1,
                        arabicHintStage1 = "السطر ${idx + 1} داخل قاعدة CSS يفتقد النقطتين `:` بين الخاصية والقيمة.",
                        arabicHintStage2 = "تُكتب خصائص CSS بصيغة `property: value;`.",
                        englishHint = "Missing colon ':' in CSS declaration on line ${idx + 1}.",
                        suggestedTokens = listOf(":", ";"),
                        guidedFixHint = "أضف `:` بين اسم الخاصية وقيمتها في السطر ${idx + 1}."
                    )
                }
                val propName = line.substringBefore(":").trim().lowercase()
                if (propName.isNotEmpty() && !propName.startsWith("--") && propName !in cssPropertyVocab) {
                    val closest = findClosestWord(propName, cssPropertyVocab, maxDistance = 2)
                    if (closest != null) {
                        return CodeDiagnostic(
                            errorFamily = ErrorFamily.TYPO,
                            lineNumber = idx + 1,
                            column = 1,
                            arabicHintStage1 = "خاصية CSS `$propName` في السطر ${idx + 1} غير معروفة — يبدو أنه خطأ إملائي.",
                            arabicHintStage2 = "هل تقصد الخاصية `$closest`؟",
                            englishHint = "Unknown CSS property '$propName' on line ${idx + 1}. Did you mean '$closest'?",
                            suggestedTokens = listOf("$closest: ", ";"),
                            guidedFixHint = "السطر ${idx + 1}: صحّح اسم الخاصية `$propName` إلى `$closest`."
                        )
                    }
                }
                if (!line.endsWith(";") && !line.endsWith("}")) {
                    return CodeDiagnostic(
                        errorFamily = ErrorFamily.CSS_PROPERTY,
                        lineNumber = idx + 1,
                        column = line.length,
                        arabicHintStage1 = "ينقص السطر ${idx + 1} فاصلة منقوطة `;` في نهاية خاصية CSS.",
                        arabicHintStage2 = "أضف `;` في نهاية السطر ${idx + 1} لفصل الخصائص بوضوح.",
                        englishHint = "Missing semicolon ';' at the end of CSS rule on line ${idx + 1}.",
                        suggestedTokens = listOf(";"),
                        guidedFixHint = "أضف `;` في نهاية السطر ${idx + 1}."
                    )
                }
            }
        }
        return null
    }

    private fun detectJsIssues(code: String): CodeDiagnostic? {
        // Typo check on leading words of statements (e.g. `cnst`, `fucntion`, `cosole`)
        val declaredVars = mutableSetOf<String>()
        val declRegex = Regex("""\b(?:const|let|var|function)\s+([A-Za-z_$][A-Za-z0-9_$]*)""")
        declRegex.findAll(code).forEach { declaredVars.add(it.groupValues[1]) }

        code.lines().forEachIndexed { idx, raw ->
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("//")) return@forEachIndexed

            val firstWord = Regex("""^([A-Za-z_$][A-Za-z0-9_$]*)""").find(line)?.groupValues?.get(1)
            if (firstWord != null && firstWord !in jsKeywordVocab && firstWord !in declaredVars) {
                val closest = findClosestWord(firstWord, jsKeywordVocab, maxDistance = 2)
                if (closest != null) {
                    return CodeDiagnostic(
                        errorFamily = ErrorFamily.TYPO,
                        lineNumber = idx + 1,
                        column = 1,
                        arabicHintStage1 = "الكلمة `$firstWord` في السطر ${idx + 1} تبدو خطأً إملائيًا في JavaScript.",
                        arabicHintStage2 = "هل تقصد `$closest` بدلاً من `$firstWord`؟",
                        englishHint = "Possible typo '$firstWord' on line ${idx + 1}. Did you mean '$closest'?",
                        suggestedTokens = listOf("$closest ", ";"),
                        guidedFixHint = "السطر ${idx + 1}: استبدل `$firstWord` بالكلمة الصحيحة `$closest`."
                    )
                }
            }

            // Detect undeclared variable inside console.log(ident)
            val logArg = Regex("""console\.log\s*\(\s*([A-Za-z_$][A-Za-z0-9_$]*)\s*\)""").find(line)?.groupValues?.get(1)
            if (logArg != null && logArg !in declaredVars && logArg !in jsKeywordVocab) {
                val closestVar = findClosestWord(logArg, declaredVars.toList(), maxDistance = 2)
                val col = line.indexOf(logArg) + 1
                return CodeDiagnostic(
                    errorFamily = ErrorFamily.NAME,
                    lineNumber = idx + 1,
                    column = col.coerceAtLeast(1),
                    arabicHintStage1 = "المتغير `$logArg` في السطر ${idx + 1} غير معرّف في هذا النطاق.",
                    arabicHintStage2 = if (closestVar != null) {
                        "لديك متغير باسم مشابه هو `$closestVar` — هل تقصده؟"
                    } else {
                        "عرّف المتغير أولاً باستخدام `const $logArg = ...;` أو ضع النص داخل علامتي تنصيص."
                    },
                    englishHint = "Identifier '$logArg' on line ${idx + 1} is not defined in scope.",
                    suggestedTokens = listOfNotNull(closestVar, "const ", "\"$logArg\""),
                    guidedFixHint = "السطر ${idx + 1}: تحقق من تعريف `$logArg` قبل طباعته."
                )
            }
        }
        return null
    }

    private fun detectAngularIssues(code: String): CodeDiagnostic? {
        // Check typo on Angular primitives like `sgnal(`, `computd(`, `@iff`
        val wordRegex = Regex("""(@?[A-Za-z][A-Za-z0-9_]*)""")
        code.lines().forEachIndexed { idx, raw ->
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("//")) return@forEachIndexed
            for (m in wordRegex.findAll(line)) {
                val w = m.groupValues[1]
                if (w !in angularVocab && w !in jsKeywordVocab && (w.startsWith("@") || line.contains("$w("))) {
                    val closest = findClosestWord(w, angularVocab, maxDistance = 2)
                    if (closest != null) {
                        return CodeDiagnostic(
                            errorFamily = if (closest.startsWith("@")) ErrorFamily.ANGULAR_CONTROL_FLOW else ErrorFamily.TYPO,
                            lineNumber = idx + 1,
                            column = m.range.first + 1,
                            arabicHintStage1 = "تأكد من كتابة تعبير Angular 22 `$w` في السطر ${idx + 1}.",
                            arabicHintStage2 = "الصيغة الصحيحة في Angular 22 هي `$closest`.",
                            englishHint = "Possible Angular 22 typo '$w' on line ${idx + 1}. Did you mean '$closest'?",
                            suggestedTokens = listOf(if (closest == "signal") "signal()" else closest),
                            guidedFixHint = "السطر ${idx + 1}: صحّح `$w` إلى `$closest`."
                        )
                    }
                }
            }
        }
        return null
    }

    private fun detectSqlIssues(code: String, executionResult: ExecutionResult?): CodeDiagnostic? {
        val lines = code.lines()
        val firstNonEmptyIdx = lines.indexOfFirst { it.trim().isNotEmpty() && !it.trim().startsWith("--") }
        if (firstNonEmptyIdx >= 0) {
            val firstLine = lines[firstNonEmptyIdx].trim()
            val firstWord = firstLine.split(Regex("\\s+")).firstOrNull()?.uppercase().orEmpty()
            if (firstWord.isNotEmpty() && firstWord !in sqlKeywordVocab) {
                val closest = findClosestWord(firstWord, sqlKeywordVocab, maxDistance = 2)
                if (closest != null) {
                    return CodeDiagnostic(
                        errorFamily = ErrorFamily.TYPO,
                        lineNumber = firstNonEmptyIdx + 1,
                        column = 1,
                        arabicHintStage1 = "الأمر `$firstWord` في السطر ${firstNonEmptyIdx + 1} يحتوي على خطأ إملائي.",
                        arabicHintStage2 = "الكلمة المفتاحية الصحيحة في SQL هي `$closest`.",
                        englishHint = "SQL keyword typo '$firstWord' on line ${firstNonEmptyIdx + 1}. Did you mean '$closest'?",
                        suggestedTokens = listOf("$closest ", "FROM ", "WHERE "),
                        guidedFixHint = "السطر ${firstNonEmptyIdx + 1}: استبدل `$firstWord` بـ `$closest`."
                    )
                }
            }
            val upperAll = code.uppercase()
            if (upperAll.startsWith("SELECT") && !upperAll.contains("FROM") && !upperAll.contains("(")) {
                return CodeDiagnostic(
                    errorFamily = ErrorFamily.SQL_CLAUSE,
                    lineNumber = firstNonEmptyIdx + 1,
                    column = firstLine.length,
                    arabicHintStage1 = "استعلام `SELECT` يحتاج إلى تحديد الجدول باستخدام `FROM`.",
                    arabicHintStage2 = "أضف `FROM اسم_الجدول` مثل `FROM products` أو `FROM students`.",
                    englishHint = "SELECT query is missing a FROM clause specifying the table.",
                    suggestedTokens = listOf("FROM ", "WHERE ", ";"),
                    guidedFixHint = "أضف عبارة `FROM` بعد أسماء الأعمدة في السطر ${firstNonEmptyIdx + 1}."
                )
            }
        }

        if (executionResult?.errorMessage != null) {
            val err = executionResult.errorMessage
            val isNameErr = err.contains("no such table", ignoreCase = true) ||
                err.contains("no such column", ignoreCase = true)
            return CodeDiagnostic(
                errorFamily = if (isNameErr) ErrorFamily.NAME else ErrorFamily.SYNTAX,
                lineNumber = executionResult.errorLine ?: (firstNonEmptyIdx + 1).coerceAtLeast(1),
                column = 1,
                arabicHintStage1 = if (isNameErr) {
                    "اسم الجدول أو العمود غير موجود في قاعدة البيانات المحلية."
                } else {
                    "تحقق من صياغة استعلام SQL وترتيب عباراته."
                },
                arabicHintStage2 = err,
                englishHint = err,
                suggestedTokens = listOf("SELECT ", "FROM ", "WHERE ", "products", "students"),
                guidedFixHint = "راجع أسماء الجداول المتاحة (`products`, `medicines`, `students`, `sales`) والفاصلة المنقوطة `;`."
            )
        }
        return null
    }

    private fun detectCSharpIssues(code: String, executionResult: ExecutionResult?): CodeDiagnostic? {
        val declaredVars = mutableSetOf<String>()
        val declRegex = Regex("""\b(?:int|double|decimal|float|string|bool|var|long)\s+([A-Za-z_][A-Za-z0-9_]*)""")
        declRegex.findAll(code).forEach { declaredVars.add(it.groupValues[1]) }

        code.lines().forEachIndexed { idx, raw ->
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("//") || line == "{" || line == "}") return@forEachIndexed

            // Typo check on Console / WriteLine / types
            val leadingIdent = Regex("""^([A-Za-z_][A-Za-z0-9_]*)""").find(line)?.groupValues?.get(1)
            if (leadingIdent != null && leadingIdent !in csharpVocab && leadingIdent !in declaredVars) {
                val closest = findClosestWord(leadingIdent, csharpVocab, maxDistance = 2)
                if (closest != null) {
                    return CodeDiagnostic(
                        errorFamily = ErrorFamily.TYPO,
                        lineNumber = idx + 1,
                        column = 1,
                        arabicHintStage1 = "يبدو أن `$leadingIdent` في السطر ${idx + 1} يحتوي على خطأ إملائي في C#.",
                        arabicHintStage2 = "هل تقصد `$closest`؟ تذكّر أن C# حساسة لحالة الأحرف (Capital/Small).",
                        englishHint = "Possible C# typo '$leadingIdent' on line ${idx + 1}. Did you mean '$closest'?",
                        suggestedTokens = listOf(if (closest == "Console") "Console.WriteLine(" else "$closest "),
                        guidedFixHint = "السطر ${idx + 1}: صحّح `$leadingIdent` إلى `$closest`."
                    )
                }
            }

            // Case-sensitivity / typo check for Console.WriteLine
            if (line.contains("console.writeline", ignoreCase = true) && !line.contains("Console.WriteLine")) {
                return CodeDiagnostic(
                    errorFamily = ErrorFamily.TYPO,
                    lineNumber = idx + 1,
                    column = 1,
                    arabicHintStage1 = "لغة C# حساسة لحالة الأحرف في `Console.WriteLine`.",
                    arabicHintStage2 = "اكتب الحرف الأول كبيرًا في `Console` و`WriteLine` بالسطر ${idx + 1}.",
                    englishHint = "C# is case-sensitive: use 'Console.WriteLine' on line ${idx + 1}.",
                    suggestedTokens = listOf("Console.WriteLine("),
                    guidedFixHint = "السطر ${idx + 1}: استبدل الصيغة الحالية بـ `Console.WriteLine(...)`."
                )
            }

            // Missing semicolon on C# statements (not control flow / braces)
            val isControl = line.startsWith("if") || line.startsWith("else") ||
                line.startsWith("for") || line.startsWith("while") ||
                line.startsWith("using ") || line.endsWith("{") || line.endsWith("}")
            if (!isControl && !line.endsWith(";")) {
                return CodeDiagnostic(
                    errorFamily = ErrorFamily.SYNTAX,
                    lineNumber = idx + 1,
                    column = line.length,
                    arabicHintStage1 = "نسيان الفاصلة المنقوطة `;` في نهاية السطر ${idx + 1}.",
                    arabicHintStage2 = "في C# تنتهي كل جملة تنفيذية بفاصلة منقوطة `;`.",
                    englishHint = "Missing semicolon ';' at the end of line ${idx + 1}.",
                    suggestedTokens = listOf(";"),
                    guidedFixHint = "أضف `;` في نهاية السطر ${idx + 1}."
                )
            }
        }

        if (executionResult?.errorMessage != null) {
            val line = executionResult.errorLine ?: 1
            return CodeDiagnostic(
                errorFamily = ErrorFamily.CSHARP_TYPE,
                lineNumber = line,
                column = 1,
                arabicHintStage1 = "حدثت مشكلة أثناء تشغيل كود C# في السطر $line.",
                arabicHintStage2 = executionResult.errorMessage,
                englishHint = executionResult.errorMessage,
                suggestedTokens = listOf(";", "Console.WriteLine(", "int ", "string "),
                guidedFixHint = "راجع السطر $line وتأكد من توافق أنواع المتغيرات والأقواس."
            )
        }
        return null
    }

    /**
     * Exact Levenshtein edit distance used for instant (<1ms) typo suggestions.
     */
    fun levenshteinDistance(a: String, b: String): Int {
        val s = a.lowercase()
        val t = b.lowercase()
        if (s == t) return 0
        if (s.isEmpty()) return t.length
        if (t.isEmpty()) return s.length

        var prev = IntArray(t.length + 1) { it }
        var curr = IntArray(t.length + 1)

        for (i in 1..s.length) {
            curr[0] = i
            for (j in 1..t.length) {
                val cost = if (s[i - 1] == t[j - 1]) 0 else 1
                curr[j] = min(
                    min(curr[j - 1] + 1, prev[j] + 1),
                    prev[j - 1] + cost
                )
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[t.length]
    }

    private fun findClosestWord(word: String, vocabulary: List<String>, maxDistance: Int): String? {
        if (word.length < 2) return null
        var best: String? = null
        var bestDist = maxDistance + 1
        for (candidate in vocabulary) {
            val dist = levenshteinDistance(word, candidate)
            if (dist in 1..maxDistance && dist < bestDist) {
                bestDist = dist
                best = candidate
            }
        }
        return best
    }

    private fun offsetToLineCol(code: String, offset: Int): Pair<Int, Int> {
        val safe = offset.coerceIn(0, code.length)
        val before = code.substring(0, safe)
        val line = before.count { it == '\n' } + 1
        val lastNl = before.lastIndexOf('\n')
        val col = if (lastNl < 0) safe + 1 else safe - lastNl
        return line to col
    }

    private fun findLineContaining(code: String, needle: String): Int? {
        val idx = code.indexOf(needle, ignoreCase = true)
        if (idx < 0) return null
        return offsetToLineCol(code, idx).first
    }

    private fun defaultTokensFor(trackId: TrackId, step: LessonStep?): List<String> {
        val stepHintTokens = extractGuidedTokens(step, trackId)
        if (stepHintTokens.isNotEmpty()) return stepHintTokens
        return when (trackId) {
            TrackId.HTML -> listOf("<h1>", "</h1>", "<p>")
            TrackId.CSS -> listOf("color: ", "display: flex;", ";")
            TrackId.JS -> listOf("const ", "console.log(", ";")
            TrackId.ANGULAR -> listOf("signal(", "@if", "standalone: true")
            TrackId.DATABASE -> listOf("SELECT ", "FROM ", "WHERE ")
            TrackId.CSHARP -> listOf("Console.WriteLine(", "int ", "string ")
        }
    }

    private fun extractGuidedTokens(step: LessonStep?, trackId: TrackId): List<String> {
        val raw = step?.to ?: step?.expectedLine ?: step?.solution ?: return emptyList()
        val tokens = Regex("""</?[A-Za-z][A-Za-z0-9-]*>|@[a-z]+|[A-Za-z_][A-Za-z0-9_.-]{2,}(?:\()?""")
            .findAll(raw)
            .map { it.value }
            .distinct()
            .take(3)
            .toList()
        return tokens.ifEmpty {
            listOf(CodingAccessorySpec.keysFor(trackId).first().insertText)
        }
    }
}
