package com.example.engine

import com.example.model.TrackId

/**
 * Single step frame for [VisualTraceScrubber] showing line-by-line execution state
 * and highlighting variables that changed on this step.
 */
data class TraceFrame(
    val stepIndex: Int,
    val lineNumber: Int,
    val codeLine: String,
    val explanationAr: String,
    val variables: Map<String, String>,
    val changedKeys: Set<String>,
    val outputSoFar: List<String>
)

/**
 * Offline line-by-line execution tracer for C#, JavaScript, and SQL queries.
 */
object VisualTraceEngine {

    fun buildTrace(trackId: TrackId, code: String): List<TraceFrame> {
        if (code.isBlank()) return emptyList()
        return when (trackId) {
            TrackId.CSHARP -> traceImperative(code, isCSharp = true)
            TrackId.JS, TrackId.ANGULAR -> traceImperative(code, isCSharp = false)
            TrackId.DATABASE -> traceSqlQuery(code)
            TrackId.HTML, TrackId.CSS -> emptyList()
        }
    }

    private fun traceImperative(code: String, isCSharp: Boolean): List<TraceFrame> {
        val frames = mutableListOf<TraceFrame>()
        val vars = linkedMapOf<String, String>()
        val outputs = mutableListOf<String>()

        val lines = code.lines()
        lines.forEachIndexed { idx, raw ->
            val trimmed = raw.substringBefore("//").trim()
            if (trimmed.isEmpty() || trimmed == "{" || trimmed == "}") return@forEachIndexed

            val prevVars = vars.toMap()
            val stmt = trimmed.removeSuffix(";").trim()
            var explanation = "تنفيذ السطر ${idx + 1}"

            // C# or JS variable declaration
            val declPattern = if (isCSharp) {
                Regex("""^(?:int|double|decimal|float|string|bool|var|long)\s+([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.+)$""")
            } else {
                Regex("""^(?:const|let|var)\s+([A-Za-z_$][A-Za-z0-9_$]*)\s*=\s*(.+)$""")
            }
            val declMatch = declPattern.find(stmt)

            val assignMatch = Regex("""^([A-Za-z_$][A-Za-z0-9_$]*)\s*=\s*(.+)$""").find(stmt)
            val incMatch = Regex("""^([A-Za-z_$][A-Za-z0-9_$]*)\s*(\+\+|--)$""").find(stmt)
            val printMatch = if (isCSharp) {
                Regex("""^Console\.Write(?:Line)?\s*\((.*)\)$""").find(stmt)
            } else {
                Regex("""^console\.log\s*\((.*)\)$""").find(stmt)
            }

            when {
                declMatch != null -> {
                    val name = declMatch.groupValues[1]
                    val evaluated = evalSimpleValue(declMatch.groupValues[2], vars)
                    vars[name] = evaluated
                    explanation = "تعريف المتغير `$name` وتخزين القيمة `$evaluated` في الذاكرة."
                }

                printMatch != null -> {
                    val evaluated = evalSimpleValue(printMatch.groupValues[1], vars)
                    outputs.add(evaluated)
                    explanation = "طباعة القيمة `$evaluated` في وحدة المخرجات."
                }

                incMatch != null -> {
                    val name = incMatch.groupValues[1]
                    val op = incMatch.groupValues[2]
                    val oldVal = vars[name]?.toIntOrNull() ?: 0
                    val nextVal = if (op == "++") oldVal + 1 else oldVal - 1
                    vars[name] = nextVal.toString()
                    explanation = "تحديث قيمة `$name` إلى `$nextVal`."
                }

                assignMatch != null && !stmt.startsWith("if") -> {
                    val name = assignMatch.groupValues[1]
                    val evaluated = evalSimpleValue(assignMatch.groupValues[2], vars)
                    vars[name] = evaluated
                    explanation = "تغيير قيمة المتغير `$name` لتصبح `$evaluated`."
                }

                stmt.startsWith("if") -> {
                    explanation = "فحص الشرط في السطر ${idx + 1} لتحديد مسار التنفيذ."
                }

                stmt.startsWith("for") || stmt.startsWith("while") -> {
                    explanation = "بداية حلقة تكرار عند السطر ${idx + 1}."
                }
            }

            val changed = vars.keys.filter { k -> prevVars[k] != vars[k] }.toSet()
            frames.add(
                TraceFrame(
                    stepIndex = frames.size,
                    lineNumber = idx + 1,
                    codeLine = trimmed,
                    explanationAr = explanation,
                    variables = vars.toMap(),
                    changedKeys = changed,
                    outputSoFar = outputs.toList()
                )
            )
        }

        return frames
    }

    /**
     * Traces SQL logical query execution order (FROM -> JOIN -> WHERE -> GROUP BY -> SELECT -> ORDER BY -> LIMIT)
     * so learners see how SQLite processes each clause step by step!
     */
    private fun traceSqlQuery(code: String): List<TraceFrame> {
        val normalized = code.replace("\r\n", "\n").trim()
        val upper = normalized.uppercase()
        val frames = mutableListOf<TraceFrame>()
        val state = linkedMapOf<String, String>()

        fun lineOf(keyword: String): Int {
            val idx = upper.indexOf(keyword)
            if (idx < 0) return 1
            return normalized.substring(0, idx).count { it == '\n' } + 1
        }

        // 1. FROM
        val fromMatch = Regex("""(?i)\bFROM\s+([A-Za-z_][A-Za-z0-9_]*)""").find(normalized)
        if (fromMatch != null) {
            val table = fromMatch.groupValues[1]
            state["الجدول المصدر"] = table
            state["المرحلة"] = "1. قراءة الجدول"
            frames.add(
                TraceFrame(
                    stepIndex = frames.size,
                    lineNumber = lineOf("FROM"),
                    codeLine = "FROM $table",
                    explanationAr = "تبدأ قاعدة البيانات SQLite بتحميل صفوف الجدول `$table` أولاً.",
                    variables = state.toMap(),
                    changedKeys = setOf("الجدول المصدر", "المرحلة"),
                    outputSoFar = listOf("تحميل جدول $table")
                )
            )
        }

        // 2. JOIN
        val joinMatch = Regex("""(?i)\b(?:INNER\s+|LEFT\s+)?JOIN\s+([A-Za-z_][A-Za-z0-9_]*)""").find(normalized)
        if (joinMatch != null) {
            val joined = joinMatch.groupValues[1]
            state["الربط JOIN"] = joined
            state["المرحلة"] = "2. دمج الجداول"
            frames.add(
                TraceFrame(
                    stepIndex = frames.size,
                    lineNumber = lineOf("JOIN"),
                    codeLine = joinMatch.value.trim(),
                    explanationAr = "دمج صفوف الجدول الأساسي مع جدول `$joined` وفق شرط الربط `ON`.",
                    variables = state.toMap(),
                    changedKeys = setOf("الربط JOIN", "المرحلة"),
                    outputSoFar = listOf("دمج البيانات مع $joined")
                )
            )
        }

        // 3. WHERE
        val whereMatch = Regex("""(?i)\bWHERE\s+([^\n;]+)""").find(normalized)
        if (whereMatch != null) {
            val cond = whereMatch.groupValues[1].trim()
            state["شرط التصفية"] = cond
            state["المرحلة"] = "3. تصفية الصفوف"
            frames.add(
                TraceFrame(
                    stepIndex = frames.size,
                    lineNumber = lineOf("WHERE"),
                    codeLine = "WHERE $cond",
                    explanationAr = "استبعاد الصفوف التي لا تحقق الشرط `$cond` قبل اختيار الأعمدة.",
                    variables = state.toMap(),
                    changedKeys = setOf("شرط التصفية", "المرحلة"),
                    outputSoFar = listOf("تطبيق شرط: $cond")
                )
            )
        }

        // 4. GROUP BY
        val groupMatch = Regex("""(?i)\bGROUP\s+BY\s+([^\n;]+)""").find(normalized)
        if (groupMatch != null) {
            val cols = groupMatch.groupValues[1].trim()
            state["التجميع GROUP BY"] = cols
            state["المرحلة"] = "4. تجميع المجموعات"
            frames.add(
                TraceFrame(
                    stepIndex = frames.size,
                    lineNumber = lineOf("GROUP"),
                    codeLine = "GROUP BY $cols",
                    explanationAr = "تجميع الصفوف المتشابهة حسب `$cols` لحساب الدوال التجميعية.",
                    variables = state.toMap(),
                    changedKeys = setOf("التجميع GROUP BY", "المرحلة"),
                    outputSoFar = listOf("تجميع حسب $cols")
                )
            )
        }

        // 5. SELECT
        val selectMatch = Regex("""(?i)\bSELECT\s+(.+?)(?=\s+FROM|\s*;|$)""").find(normalized.replace("\n", " "))
        if (selectMatch != null) {
            val cols = selectMatch.groupValues[1].trim()
            state["الأعمدة المختارة"] = cols
            state["المرحلة"] = "5. إسقاط الأعمدة"
            frames.add(
                TraceFrame(
                    stepIndex = frames.size,
                    lineNumber = lineOf("SELECT"),
                    codeLine = "SELECT $cols",
                    explanationAr = "اختيار الأعمدة المطلوبة `$cols` لإظهارها في جدول النتائج.",
                    variables = state.toMap(),
                    changedKeys = setOf("الأعمدة المختارة", "المرحلة"),
                    outputSoFar = listOf("تجهيز الأعمدة: $cols")
                )
            )
        }

        // 6. ORDER BY / LIMIT
        val orderMatch = Regex("""(?i)\bORDER\s+BY\s+([^\n;]+)""").find(normalized)
        if (orderMatch != null) {
            val ord = orderMatch.groupValues[1].trim()
            state["الترتيب"] = ord
            state["المرحلة"] = "6. ترتيب النتيجة"
            frames.add(
                TraceFrame(
                    stepIndex = frames.size,
                    lineNumber = lineOf("ORDER"),
                    codeLine = "ORDER BY $ord",
                    explanationAr = "ترتيب الصفوف النهائية حسب `$ord` قبل العرض النهائي.",
                    variables = state.toMap(),
                    changedKeys = setOf("الترتيب", "المرحلة"),
                    outputSoFar = listOf("ترتيب النتائج: $ord")
                )
            )
        }

        // Fallback for DDL/DML statements (CREATE / INSERT / UPDATE)
        if (frames.isEmpty()) {
            normalized.lines().filter { it.isNotBlank() }.forEachIndexed { idx, line ->
                state["الأمر"] = line.trim().take(28)
                frames.add(
                    TraceFrame(
                        stepIndex = idx,
                        lineNumber = idx + 1,
                        codeLine = line.trim(),
                        explanationAr = "تنفيذ عبارة SQL في السطر ${idx + 1} على قاعدة SQLite المحلية.",
                        variables = state.toMap(),
                        changedKeys = setOf("الأمر"),
                        outputSoFar = listOf("تم تنفيذ السطر ${idx + 1}")
                    )
                )
            }
        }

        return frames
    }

    private fun evalSimpleValue(raw: String, vars: Map<String, String>): String {
        val expr = raw.trim()
        if (expr.startsWith("$\"") && expr.endsWith("\"") && expr.length >= 3) {
            val inner = expr.substring(2, expr.length - 1)
            return Regex("""\{([^}]+)\}""").replace(inner) { m ->
                val key = m.groupValues[1].trim()
                vars[key] ?: key
            }
        }
        if ((expr.startsWith("\"") && expr.endsWith("\"")) ||
            (expr.startsWith("'") && expr.endsWith("'")) ||
            (expr.startsWith("`") && expr.endsWith("`"))
        ) {
            return expr.substring(1, expr.length - 1)
        }
        // Simple binary integer arithmetic a * b, a + b, a - b
        val binMatch = Regex("""^([A-Za-z0-9_]+)\s*([+\-*/])\s*([A-Za-z0-9_]+)$""").find(expr)
        if (binMatch != null) {
            val leftRaw = vars[binMatch.groupValues[1]] ?: binMatch.groupValues[1]
            val rightRaw = vars[binMatch.groupValues[3]] ?: binMatch.groupValues[3]
            val l = leftRaw.toDoubleOrNull()
            val r = rightRaw.toDoubleOrNull()
            if (l != null && r != null) {
                val res = when (binMatch.groupValues[2]) {
                    "+" -> l + r
                    "-" -> l - r
                    "*" -> l * r
                    "/" -> if (r != 0.0) l / r else 0.0
                    else -> 0.0
                }
                return if (res % 1.0 == 0.0) res.toLong().toString() else res.toString()
            }
        }
        return vars[expr] ?: expr
    }
}
