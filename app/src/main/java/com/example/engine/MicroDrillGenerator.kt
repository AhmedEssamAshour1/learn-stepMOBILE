package com.example.engine

import com.example.model.TrackId

enum class MicroDrillKind(val labelAr: String) {
    PREDICT_OUTPUT("توقّع الناتج"),
    SPOT_ERROR("اكتشف الخطأ في سطر"),
    CHOOSE_SYNTAX("اختر الوسم / الصيغة الصحيحة")
}

data class MicroDrillQuestion(
    val id: String,
    val trackId: TrackId,
    val kind: MicroDrillKind,
    val errorFamily: ErrorFamily,
    val promptAr: String,
    val codeSnippet: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationAr: String
)

/**
 * Generates curated 60-second Micro-Drills covering all 6 tracks and dynamically prioritizing
 * weak concepts and recurring error families reported by [FsrsScheduler] and [WeeklyCoachRepository].
 */
object MicroDrillGenerator {

    private val curatedBank: List<MicroDrillQuestion> = listOf(
        // HTML
        MicroDrillQuestion(
            id = "md-html-1",
            trackId = TrackId.HTML,
            kind = MicroDrillKind.CHOOSE_SYNTAX,
            errorFamily = ErrorFamily.HTML_TAG,
            promptAr = "أي وسم HTML يُستخدم لإنشاء رابط تشعبي ينتقل لصفحة أخرى؟",
            codeSnippet = "<!-- نريد رابطًا إلى صفحة الدروس -->\n<___ href=\"/tracks\">استكشف المسارات</___>",
            options = listOf("<a href=\"...\">", "<link href=\"...\">", "<nav href=\"...\">"),
            correctIndex = 0,
            explanationAr = "الوسم `<a>` مع السمة `href` هو الوسم القياسي للروابط التشعبية داخل محتوى الصفحة."
        ),
        MicroDrillQuestion(
            id = "md-html-2",
            trackId = TrackId.HTML,
            kind = MicroDrillKind.SPOT_ERROR,
            errorFamily = ErrorFamily.DELIMITER,
            promptAr = "اكتشف الخطأ في هذا السطر من كود HTML:",
            codeSnippet = "<header>\n  <h1>مرحبًا بك في خطوة\n</header>",
            options = listOf("نسيان وسم الإغلاق </h1>", "وسم <header> غير صحيح", "يجب وضع <h1> خارج <header>"),
            correctIndex = 0,
            explanationAr = "فُتح الوسم `<h1>` بدون إغلاقه بـ `</h1>` قبل نهاية `</header>`."
        ),

        // CSS
        MicroDrillQuestion(
            id = "md-css-1",
            trackId = TrackId.CSS,
            kind = MicroDrillKind.CHOOSE_SYNTAX,
            errorFamily = ErrorFamily.CSS_PROPERTY,
            promptAr = "ما الخاصية المناسبة لتوسيط العناصر أفقيًا داخل حاوية Flexbox؟",
            codeSnippet = ".toolbar {\n  display: flex;\n  _______________;\n}",
            options = listOf("justify-content: center", "text-align: middle", "flex-center: true"),
            correctIndex = 0,
            explanationAr = "خاصية `justify-content: center;` توسّط العناصر على المحور الرئيسي في Flexbox."
        ),
        MicroDrillQuestion(
            id = "md-css-2",
            trackId = TrackId.CSS,
            kind = MicroDrillKind.SPOT_ERROR,
            errorFamily = ErrorFamily.SYNTAX,
            promptAr = "ما الخطأ الصياغي الذي يمنع تطبيق خاصية اللون في قاعدة CSS التالية؟",
            codeSnippet = ".badge {\n  color #2bb07f;\n  padding: 8px;\n}",
            options = listOf("نسيان النقطتين : بعد color", "استخدام # غير مسموح", "يجب حذف الفاصلة المنقوطة ;"),
            correctIndex = 0,
            explanationAr = "تتطلب كل قاعدة CSS نقطتين `:` بين اسم الخاصية وقيمتها: `color: #2bb07f;`."
        ),

        // JavaScript
        MicroDrillQuestion(
            id = "md-js-1",
            trackId = TrackId.JS,
            kind = MicroDrillKind.PREDICT_OUTPUT,
            errorFamily = ErrorFamily.OUTPUT,
            promptAr = "ماذا سيطبع كود JavaScript التالي في وحدة التحكم؟",
            codeSnippet = "const price = 25;\nconst qty = 3;\nconsole.log(price * qty);",
            options = listOf("75", "253", "price * qty"),
            correctIndex = 0,
            explanationAr = "العملية الحسابية `25 * 3` تُقيَّم عدديًا وتطبع `75`."
        ),
        MicroDrillQuestion(
            id = "md-js-2",
            trackId = TrackId.JS,
            kind = MicroDrillKind.SPOT_ERROR,
            errorFamily = ErrorFamily.TYPO,
            promptAr = "اكتشف الخطأ الإملائي في تعريف المتغير التالي:",
            codeSnippet = "cnst title = \"StepLearn\";\nconsole.log(title);",
            options = listOf("cnst يجب أن تكون const", "علامات التنصيص خاطئة", "console.log لا تقبل متغيرًا"),
            correctIndex = 0,
            explanationAr = "الكلمة المفتاحية الصحيحة في JavaScript هي `const` وليس `cnst`."
        ),

        // SQL / Database
        MicroDrillQuestion(
            id = "md-sql-1",
            trackId = TrackId.DATABASE,
            kind = MicroDrillKind.CHOOSE_SYNTAX,
            errorFamily = ErrorFamily.SQL_CLAUSE,
            promptAr = "أي عبارة SQL تُستخدم لتصفية المنتجات التي يزيد سعرها عن 20؟",
            codeSnippet = "SELECT name, price\nFROM products\n_____ price > 20;",
            options = listOf("WHERE", "FILTER", "WHEN"),
            correctIndex = 0,
            explanationAr = "تُستخدم عبارة `WHERE` لتصفية الصفوف قبل إظهار النتائج في SQLite."
        ),
        MicroDrillQuestion(
            id = "md-sql-2",
            trackId = TrackId.DATABASE,
            kind = MicroDrillKind.SPOT_ERROR,
            errorFamily = ErrorFamily.TYPO,
            promptAr = "لماذا سيفشل تنفيذ هذا الاستعلام في SQLite؟",
            codeSnippet = "SELCT name FROM students WHERE score >= 90;",
            options = listOf("خطأ إملائي في SELCT (الصحيح SELECT)", "الرمز >= غير صالح في SQL", "يجب حذف ; في النهاية"),
            correctIndex = 0,
            explanationAr = "كلمة `SELECT` كُتبت خطأً بدون حرف E الثاني (`SELCT`)."
        ),

        // C#
        MicroDrillQuestion(
            id = "md-cs-1",
            trackId = TrackId.CSHARP,
            kind = MicroDrillKind.PREDICT_OUTPUT,
            errorFamily = ErrorFamily.CSHARP_TYPE,
            promptAr = "ما الناتج الذي سيطبعه برنامج C# التالي؟",
            codeSnippet = "int points = 10;\npoints += 5;\nConsole.WriteLine($\"النقاط: {points}\");",
            options = listOf("النقاط: 15", "النقاط: 105", "النقاط: {points}"),
            correctIndex = 0,
            explanationAr = "العامل `+=` يضيف 5 إلى `points` فتصبح 15، ثم يدمجها النص المفسّر `$\"...\"`."
        ),
        MicroDrillQuestion(
            id = "md-cs-2",
            trackId = TrackId.CSHARP,
            kind = MicroDrillKind.SPOT_ERROR,
            errorFamily = ErrorFamily.SYNTAX,
            promptAr = "ما الذي ينقص هذا السطر حتى يعمل بشكل صحيح في C#؟",
            codeSnippet = "string city = \"الرياض\"\nConsole.WriteLine(city);",
            options = listOf("الفاصلة المنقوطة ; في نهاية السطر 1", "استبدال string بـ var إجباريًا", "إضافة $ قبل city"),
            correctIndex = 0,
            explanationAr = "في لغة C# يجب إنهاء جملة تعريف المتغير بفاصلة منقوطة `;`."
        ),

        // Angular 22
        MicroDrillQuestion(
            id = "md-ng-1",
            trackId = TrackId.ANGULAR,
            kind = MicroDrillKind.CHOOSE_SYNTAX,
            errorFamily = ErrorFamily.ANGULAR_SIGNAL,
            promptAr = "كيف نقرأ القيمة الحالية لإشارة Angular 22 داخل القالب؟",
            codeSnippet = "tickets = signal(4);\n<!-- داخل القالب -->\n<p>المتبقي: {{ _______ }}</p>",
            options = listOf("tickets()", "tickets.value", "@tickets"),
            correctIndex = 0,
            explanationAr = "تُقرأ إشارة `signal` في Angular 22 باستدعائها كدالة `tickets()`."
        ),
        MicroDrillQuestion(
            id = "md-ng-2",
            trackId = TrackId.ANGULAR,
            kind = MicroDrillKind.CHOOSE_SYNTAX,
            errorFamily = ErrorFamily.ANGULAR_CONTROL_FLOW,
            promptAr = "ما الصيغة الحديثة للشرط داخل قوالب Angular 22؟",
            codeSnippet = "_______ (isLoggedIn()) {\n  <p>مرحبًا بعودتك</p>\n}",
            options = listOf("@if", "*ngIf", "#if"),
            correctIndex = 0,
            explanationAr = "يعتمد Angular الحديث على صيغة التحكم المدمجة `@if (condition) { ... }`."
        )
    )

    fun generateDeck(
        weakErrorFamilies: Map<ErrorFamily, Int>,
        dueCards: List<FsrsCardState>,
        focusTrack: TrackId? = null,
        deckSize: Int = 6
    ): List<MicroDrillQuestion> {
        val dueTracks = dueCards.map { it.trackId }.toSet()
        return curatedBank
            .sortedByDescending { q ->
                var score = 0
                if (focusTrack != null && q.trackId == focusTrack) score += 50
                score += (weakErrorFamilies[q.errorFamily] ?: 0) * 15
                if (q.trackId in dueTracks) score += 20
                score
            }
            .take(deckSize.coerceIn(1, curatedBank.size))
    }
}
