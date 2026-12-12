package com.example.engine

import android.database.sqlite.SQLiteDatabase
import com.example.model.ExecutionResult
import com.example.model.SqlTableResult

object SqlSandboxEngine {

    private val seedStatements = listOf(
        """
        CREATE TABLE products (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            name TEXT NOT NULL,
            category TEXT NOT NULL,
            price REAL NOT NULL,
            stock INTEGER NOT NULL
        );
        """.trimIndent(),
        """
        INSERT INTO products (name, category, price, stock) VALUES
            ('قهوة مختصة', 'مشروبات', 28.0, 40),
            ('شاي أخضر', 'مشروبات', 14.5, 65),
            ('دفتر ملاحظات', 'قرطاسية', 18.0, 120),
            ('قلم حبر', 'قرطاسية', 6.0, 200),
            ('سماعة مكتبية', 'إلكترونيات', 145.0, 15);
        """.trimIndent(),
        """
        CREATE TABLE medicines (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            name TEXT NOT NULL,
            dosage TEXT NOT NULL,
            price REAL NOT NULL,
            quantity INTEGER NOT NULL
        );
        """.trimIndent(),
        """
        INSERT INTO medicines (name, dosage, price, quantity) VALUES
            ('باراسيتامول', '500mg', 12.0, 80),
            ('فيتامين د', '1000IU', 45.0, 35),
            ('أوميجا 3', '1000mg', 68.0, 22);
        """.trimIndent(),
        """
        CREATE TABLE students (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            full_name TEXT NOT NULL,
            grade TEXT NOT NULL,
            score INTEGER NOT NULL
        );
        """.trimIndent(),
        """
        INSERT INTO students (full_name, grade, score) VALUES
            ('سارة المنصور', 'الأول الثانوي', 95),
            ('عمر الحربي', 'الأول الثانوي', 88),
            ('ليان السعيد', 'الثاني الثانوي', 92),
            ('يوسف الشمري', 'الثاني الثانوي', 79);
        """.trimIndent(),
        """
        CREATE TABLE sales (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            product_id INTEGER NOT NULL,
            quantity INTEGER NOT NULL,
            total REAL NOT NULL,
            sale_date TEXT NOT NULL
        );
        """.trimIndent(),
        """
        INSERT INTO sales (product_id, quantity, total, sale_date) VALUES
            (1, 2, 56.0, '2026-03-01'),
            (2, 3, 43.5, '2026-03-01'),
            (3, 5, 90.0, '2026-03-02'),
            (5, 1, 145.0, '2026-03-03');
        """.trimIndent()
    )

    fun execute(sqlScript: String): ExecutionResult {
        val cleaned = sqlScript.trim()
        if (cleaned.isEmpty()) {
            return ExecutionResult(
                statusMessage = "اكتب استعلام SQL ثم اضغط شغّل وافحص."
            )
        }

        val db = SQLiteDatabase.create(null)
        return try {
            seedStatements.forEach { db.execSQL(it) }

            val statements = splitSqlStatements(cleaned)
            val tables = mutableListOf<SqlTableResult>()
            val logs = mutableListOf<String>()

            for (stmt in statements) {
                val trimmed = stmt.trim()
                if (trimmed.isEmpty()) continue
                val upper = trimmed.uppercase()
                val isQuery = upper.startsWith("SELECT") ||
                    upper.startsWith("WITH") ||
                    upper.startsWith("PRAGMA") ||
                    upper.startsWith("EXPLAIN")

                if (isQuery) {
                    db.rawQuery(trimmed, null).use { cursor ->
                        val cols = cursor.columnNames.toList()
                        val rows = mutableListOf<List<String>>()
                        var count = 0
                        while (cursor.moveToNext() && count < 100) {
                            val row = List(cols.size) { colIdx ->
                                if (cursor.isNull(colIdx)) "NULL" else cursor.getString(colIdx) ?: ""
                            }
                            rows.add(row)
                            count++
                        }
                        tables.add(SqlTableResult(columns = cols, rows = rows))
                        logs.add("تم استرجاع ${rows.size} صفًا (${cols.size} عمود).")
                    }
                } else {
                    db.execSQL(trimmed)
                    logs.add("تم تنفيذ الأمر بنجاح: ${trimmed.lineSequence().first().take(48)}")
                }
            }

            ExecutionResult(
                consoleLines = logs,
                sqlTables = tables,
                statusMessage = if (tables.isNotEmpty()) {
                    "تم تنفيذ الاستعلام عبر SQLite المحلي بنجاح."
                } else {
                    "تم تنفيذ أوامر SQL بنجاح."
                }
            )
        } catch (e: Exception) {
            ExecutionResult(
                errorMessage = "خطأ في SQL: ${e.message ?: "تعذّر تنفيذ الاستعلام"}"
            )
        } finally {
            db.close()
        }
    }

    private fun splitSqlStatements(sql: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inSingleQuote = false
        var inDoubleQuote = false

        var i = 0
        while (i < sql.length) {
            val c = sql[i]
            if (c == '\'' && !inDoubleQuote) {
                inSingleQuote = !inSingleQuote
                current.append(c)
            } else if (c == '"' && !inSingleQuote) {
                inDoubleQuote = !inDoubleQuote
                current.append(c)
            } else if (c == ';' && !inSingleQuote && !inDoubleQuote) {
                result.add(current.toString())
                current.clear()
            } else {
                current.append(c)
            }
            i++
        }
        if (current.isNotBlank()) {
            result.add(current.toString())
        }
        return result
    }
}
