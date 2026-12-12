package com.example.engine

import com.example.model.ExecutionResult

/**
 * Lightweight on-device C# Foundations interpreter supporting top-level statements,
 * Console.Write / WriteLine, variables (int, double, decimal, string, bool, var),
 * basic arithmetic, string interpolation, and simple conditionals.
 */
object CSharpMiniEngine {

    fun execute(code: String): ExecutionResult {
        val trimmed = code.trim()
        if (trimmed.isEmpty()) {
            return ExecutionResult(statusMessage = "اكتب كود C# ثم اضغط شغّل وافحص.")
        }

        val variables = mutableMapOf<String, Any>()
        val outputBuilder = StringBuilder()
        val numberedLines = code.lines().mapIndexedNotNull { idx, raw ->
            val stripped = stripLineComment(raw).trim()
            if (stripped.isEmpty()) null else (idx + 1) to stripped
        }

        var currentLineNumber = 1
        return try {
            var skipElseBlock = false
            var skipCurrentBranch = false
            var braceDepthSkipping = 0

            for ((lineNo, rawLine) in numberedLines) {
                currentLineNumber = lineNo
                if (rawLine == "{" || rawLine == "}") {
                    if (rawLine == "}" && braceDepthSkipping > 0) {
                        braceDepthSkipping--
                        if (braceDepthSkipping == 0) skipCurrentBranch = false
                    }
                    continue
                }

                if (rawLine.startsWith("else")) {
                    if (skipElseBlock) {
                        skipCurrentBranch = true
                        if (rawLine.contains("{")) braceDepthSkipping = 1
                    } else {
                        skipCurrentBranch = false
                    }
                    continue
                }

                if (skipCurrentBranch) {
                    if (rawLine.endsWith("}")) {
                        skipCurrentBranch = false
                        braceDepthSkipping = 0
                    }
                    continue
                }

                if (rawLine.startsWith("if")) {
                    val condStart = rawLine.indexOf('(')
                    val condEnd = rawLine.lastIndexOf(')')
                    if (condStart in 0 until condEnd) {
                        val condExpr = rawLine.substring(condStart + 1, condEnd)
                        val result = evalBoolean(condExpr, variables)
                        skipElseBlock = result
                        if (!result) {
                            skipCurrentBranch = true
                            if (rawLine.contains("{")) braceDepthSkipping = 1
                        }
                    }
                    continue
                }

                executeStatement(rawLine, variables, outputBuilder)
            }

            val outputLines = if (outputBuilder.isEmpty()) {
                emptyList()
            } else {
                outputBuilder.toString().trimEnd('\n').split('\n')
            }

            ExecutionResult(
                consoleLines = outputLines,
                statusMessage = if (outputLines.isEmpty()) {
                    "تم تنفيذ الكود بدون مخرجات طباعة."
                } else {
                    "تم تشغيل برنامج C# محليًا بنجاح."
                }
            )
        } catch (e: Exception) {
            ExecutionResult(
                errorMessage = "ملاحظة في تشغيل C# (سطر $currentLineNumber): ${e.message ?: "تحقق من الفاصلة المنقوطة والأقواس"}",
                errorLine = currentLineNumber
            )
        }
    }

    private fun executeStatement(
        statement: String,
        vars: MutableMap<String, Any>,
        out: StringBuilder
    ) {
        val stmt = statement.removeSuffix(";").trim()
        if (stmt.isEmpty()) return

        // Console.WriteLine(...) or Console.Write(...)
        val writeLineMatch = Regex("""^Console\.WriteLine\s*\((.*)\)$""").find(stmt)
        if (writeLineMatch != null) {
            val arg = writeLineMatch.groupValues[1].trim()
            val value = if (arg.isEmpty()) "" else formatValue(evalExpression(arg, vars))
            out.append(value).append('\n')
            return
        }

        val writeMatch = Regex("""^Console\.Write\s*\((.*)\)$""").find(stmt)
        if (writeMatch != null) {
            val arg = writeMatch.groupValues[1].trim()
            val value = if (arg.isEmpty()) "" else formatValue(evalExpression(arg, vars))
            out.append(value)
            return
        }

        // Variable declaration: int x = 5; string name = "Ali"; var total = a + b;
        val declMatch = Regex("""^(?:int|double|decimal|float|string|bool|var|long)\s+([a-zA-Z_][a-zA-Z0-9_]*)\s*=\s*(.+)$""").find(stmt)
        if (declMatch != null) {
            val name = declMatch.groupValues[1]
            val expr = declMatch.groupValues[2].trim()
            vars[name] = evalExpression(expr, vars)
            return
        }

        // Increment / decrement: count++; count--;
        val incMatch = Regex("""^([a-zA-Z_][a-zA-Z0-9_]*)\s*(\+\+|--)$""").find(stmt)
        if (incMatch != null) {
            val name = incMatch.groupValues[1]
            val op = incMatch.groupValues[2]
            val current = (vars[name] as? Number)?.toDouble() ?: 0.0
            val updated = if (op == "++") current + 1 else current - 1
            vars[name] = if (vars[name] is Int) updated.toInt() else updated
            return
        }

        // Reassignment: x = x + 1; or x += 2;
        val compoundMatch = Regex("""^([a-zA-Z_][a-zA-Z0-9_]*)\s*(\+=|-=|\*=|/=)\s*(.+)$""").find(stmt)
        if (compoundMatch != null) {
            val name = compoundMatch.groupValues[1]
            val op = compoundMatch.groupValues[2]
            val rhs = evalExpression(compoundMatch.groupValues[3].trim(), vars)
            val lhs = vars[name] ?: 0
            vars[name] = when (op) {
                "+=" -> applyPlus(lhs, rhs)
                "-=" -> toNum(lhs) - toNum(rhs)
                "*=" -> toNum(lhs) * toNum(rhs)
                "/=" -> toNum(lhs) / toNum(rhs)
                else -> rhs
            }
            return
        }

        val assignMatch = Regex("""^([a-zA-Z_][a-zA-Z0-9_]*)\s*=\s*(.+)$""").find(stmt)
        if (assignMatch != null) {
            val name = assignMatch.groupValues[1]
            vars[name] = evalExpression(assignMatch.groupValues[2].trim(), vars)
        }
    }

    private fun evalExpression(raw: String, vars: Map<String, Any>): Any {
        val expr = raw.trim()
        if (expr.isEmpty()) return ""

        // Interpolated string: $"Hello {name}"
        if (expr.startsWith("$\"") && expr.endsWith("\"") && expr.length >= 3) {
            val inner = expr.substring(2, expr.length - 1)
            return Regex("""\{([^}]+)\}""").replace(inner) { m ->
                formatValue(evalExpression(m.groupValues[1], vars))
            }
        }

        // String literal
        if (expr.startsWith("\"") && expr.endsWith("\"") && expr.length >= 2 && !hasTopLevelOperator(expr)) {
            return expr.substring(1, expr.length - 1)
        }

        // Boolean literal
        if (expr == "true") return true
        if (expr == "false") return false

        // Numeric literal (including decimal suffix m/M)
        val numClean = expr.removeSuffix("m").removeSuffix("M").removeSuffix("d").removeSuffix("f")
        numClean.toIntOrNull()?.let { return it }
        numClean.toDoubleOrNull()?.let { return it }

        // Property .Length
        if (expr.endsWith(".Length")) {
            val target = expr.removeSuffix(".Length").trim()
            val v = evalExpression(target, vars)
            return formatValue(v).length
        }

        // Comparison operators
        for (op in listOf("==", "!=", ">=", "<=", ">", "<")) {
            val idx = findTopLevelOp(expr, op)
            if (idx > 0) {
                val left = evalExpression(expr.substring(0, idx), vars)
                val right = evalExpression(expr.substring(idx + op.length), vars)
                return when (op) {
                    "==" -> formatValue(left) == formatValue(right)
                    "!=" -> formatValue(left) != formatValue(right)
                    ">=" -> toNum(left) >= toNum(right)
                    "<=" -> toNum(left) <= toNum(right)
                    ">" -> toNum(left) > toNum(right)
                    "<" -> toNum(left) < toNum(right)
                    else -> false
                }
            }
        }

        // Addition / Subtraction
        val plusIdx = findLastTopLevelChar(expr, '+')
        if (plusIdx > 0) {
            val left = evalExpression(expr.substring(0, plusIdx), vars)
            val right = evalExpression(expr.substring(plusIdx + 1), vars)
            return applyPlus(left, right)
        }

        val minusIdx = findLastTopLevelChar(expr, '-')
        if (minusIdx > 0) {
            val left = evalExpression(expr.substring(0, minusIdx), vars)
            val right = evalExpression(expr.substring(minusIdx + 1), vars)
            return if (left is Int && right is Int) left - right else toNum(left) - toNum(right)
        }

        // Multiplication / Division / Modulo
        val mulIdx = findLastTopLevelChar(expr, '*')
        if (mulIdx > 0) {
            val left = evalExpression(expr.substring(0, mulIdx), vars)
            val right = evalExpression(expr.substring(mulIdx + 1), vars)
            return if (left is Int && right is Int) left * right else toNum(left) * toNum(right)
        }

        val divIdx = findLastTopLevelChar(expr, '/')
        if (divIdx > 0) {
            val left = evalExpression(expr.substring(0, divIdx), vars)
            val right = evalExpression(expr.substring(divIdx + 1), vars)
            return if (left is Int && right is Int && right != 0) left / right else toNum(left) / toNum(right)
        }

        // Variable lookup
        vars[expr]?.let { return it }

        return expr
    }

    private fun evalBoolean(expr: String, vars: Map<String, Any>): Boolean {
        val trimmed = expr.trim()
        if (trimmed.startsWith("!")) {
            return !evalBoolean(trimmed.substring(1), vars)
        }
        val andIdx = findTopLevelOp(trimmed, "&&")
        if (andIdx > 0) {
            return evalBoolean(trimmed.substring(0, andIdx), vars) &&
                evalBoolean(trimmed.substring(andIdx + 2), vars)
        }
        val orIdx = findTopLevelOp(trimmed, "||")
        if (orIdx > 0) {
            return evalBoolean(trimmed.substring(0, orIdx), vars) ||
                evalBoolean(trimmed.substring(orIdx + 2), vars)
        }
        return when (val v = evalExpression(trimmed, vars)) {
            is Boolean -> v
            is Number -> v.toDouble() != 0.0
            else -> v.toString().equals("true", ignoreCase = true)
        }
    }

    private fun applyPlus(left: Any, right: Any): Any {
        if (left is String || right is String) {
            return formatValue(left) + formatValue(right)
        }
        return if (left is Int && right is Int) left + right else toNum(left) + toNum(right)
    }

    private fun toNum(v: Any): Double = when (v) {
        is Number -> v.toDouble()
        else -> v.toString().toDoubleOrNull() ?: 0.0
    }

    private fun formatValue(v: Any): String = when (v) {
        is Double -> if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
        is Boolean -> if (v) "True" else "False"
        else -> v.toString()
    }

    private fun hasTopLevelOperator(expr: String): Boolean =
        findLastTopLevelChar(expr, '+') > 0

    private fun findLastTopLevelChar(expr: String, target: Char): Int {
        var inQuotes = false
        var depth = 0
        var lastIdx = -1
        for (i in expr.indices) {
            val c = expr[i]
            if (c == '"' && (i == 0 || expr[i - 1] != '\\')) inQuotes = !inQuotes
            if (!inQuotes) {
                when (c) {
                    '(' -> depth++
                    ')' -> depth--
                    target -> if (depth == 0) lastIdx = i
                }
            }
        }
        return lastIdx
    }

    private fun findTopLevelOp(expr: String, op: String): Int {
        var inQuotes = false
        var depth = 0
        var i = 0
        while (i <= expr.length - op.length) {
            val c = expr[i]
            if (c == '"' && (i == 0 || expr[i - 1] != '\\')) inQuotes = !inQuotes
            if (!inQuotes) {
                if (c == '(') depth++
                else if (c == ')') depth--
                else if (depth == 0 && expr.startsWith(op, i)) return i
            }
            i++
        }
        return -1
    }

    private fun stripLineComment(line: String): String {
        var inQuotes = false
        for (i in 0 until line.length - 1) {
            if (line[i] == '"' && (i == 0 || line[i - 1] != '\\')) inQuotes = !inQuotes
            if (!inQuotes && line[i] == '/' && line[i + 1] == '/') {
                return line.substring(0, i)
            }
        }
        return line
    }
}
