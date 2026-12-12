package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.TrackAngularColor
import com.example.ui.theme.TrackCSharpColor
import com.example.ui.theme.TrackCssColor
import com.example.ui.theme.TrackDatabaseColor
import com.example.ui.theme.TrackHtmlColor
import com.example.ui.theme.TrackJsColor

enum class TrackId(
    val id: String,
    val assetFile: String,
    val titleAr: String,
    val shortCode: String,
    val subtitleAr: String,
    val defaultLessonCount: Int,
    val accentColor: Color
) {
    HTML(
        id = "html",
        assetFile = "curriculum/html-lessons.json",
        titleAr = "HTML القياسية",
        shortCode = "HTML",
        subtitleAr = "بنية صفحات الويب، الوسوم الدلالية، النماذج، والوسائط",
        defaultLessonCount = 54,
        accentColor = TrackHtmlColor
    ),
    CSS(
        id = "css",
        assetFile = "curriculum/css-lessons.json",
        titleAr = "CSS الحديثة",
        shortCode = "CSS",
        subtitleAr = "التنسيق، نموذج الصندوق، Flexbox، Grid، والتصميم المتجاوب",
        defaultLessonCount = 94,
        accentColor = TrackCssColor
    ),
    JS(
        id = "js",
        assetFile = "curriculum/js-lessons.json",
        titleAr = "JavaScript",
        shortCode = "JS",
        subtitleAr = "البرمجة التفاعلية، الدوال، DOM، البرمجة غير المتزامنة",
        defaultLessonCount = 119,
        accentColor = TrackJsColor
    ),
    ANGULAR(
        id = "angular",
        assetFile = "curriculum/angular-lessons.json",
        titleAr = "Angular 22",
        shortCode = "NG",
        subtitleAr = "TypeScript، المكونات المستقلة، Signals، ومشروع سينما خطوة",
        defaultLessonCount = 106,
        accentColor = TrackAngularColor
    ),
    CSHARP(
        id = "csharp",
        assetFile = "curriculum/csharp-lessons.json",
        titleAr = "أساسيات C#",
        shortCode = "C#",
        subtitleAr = "من أول برنامج إلى هياكل البيانات والأشجار والرسوم البيانية",
        defaultLessonCount = 117,
        accentColor = TrackCSharpColor
    ),
    DATABASE(
        id = "database",
        assetFile = "curriculum/database-lessons.json",
        titleAr = "قواعد البيانات SQL",
        shortCode = "SQL",
        subtitleAr = "تحليل الأنظمة، ERD، استعلامات SQL، ومشاريع الصيدلية والكاشير",
        defaultLessonCount = 124,
        accentColor = TrackDatabaseColor
    );

    companion object {
        fun fromId(id: String?): TrackId = entries.firstOrNull { it.id == id } ?: HTML
    }
}

data class ErrorRule(
    val pattern: String,
    val flags: String = "i",
    val type: String = "regex",
    val message: String
)

data class LessonStep(
    val id: String,
    val index: Int,
    val title: String,
    val type: String, // "edit", "build", "observe"
    val objective: String,
    val instruction: String,
    val explanation: String,
    val benefit: String,
    val from: String?,
    val to: String?,
    val expectedLine: String?,
    val solution: String?,
    val starterCode: String?,
    val expectedOutput: String?,
    val flow: String?,
    val hints: List<String>,
    val errorRules: List<ErrorRule>
)

data class Lesson(
    val id: String,
    val trackId: TrackId,
    val order: Int,
    val title: String,
    val sectionId: String,
    val sectionTitle: String,
    val duration: String,
    val level: String,
    val summary: String,
    val concept: String,
    val whyUse: String,
    val browserMechanics: String,
    val flow: String,
    val fileName: String,
    val starterCode: String,
    val expectedCode: String,
    val breakdown: List<String>,
    val steps: List<LessonStep>
)

data class CurriculumSection(
    val id: String,
    val title: String,
    val description: String,
    val badge: String,
    val lessons: List<Lesson>
)

data class TrackCurriculum(
    val trackId: TrackId,
    val title: String,
    val description: String,
    val totalLessons: Int,
    val sections: List<CurriculumSection>,
    val lessons: List<Lesson>
)

data class StepVerificationResult(
    val passed: Boolean,
    val headline: String,
    val detail: String,
    val isDiagnosticWarning: Boolean = false,
    val errorLine: Int? = null
)

data class SqlTableResult(
    val columns: List<String>,
    val rows: List<List<String>>
)

data class ExecutionResult(
    val consoleLines: List<String> = emptyList(),
    val sqlTables: List<SqlTableResult> = emptyList(),
    val htmlDocument: String? = null,
    val statusMessage: String = "",
    val errorMessage: String? = null,
    val errorLine: Int? = null
)

enum class EditorLayoutMode(val id: String, val labelAr: String) {
    STACKED("stacked", "عمودي (المحرر فوق المعاينة)"),
    SIDE_BY_SIDE("side", "جنبًا إلى جنب");

    companion object {
        fun fromId(id: String?): EditorLayoutMode = entries.firstOrNull { it.id == id } ?: STACKED
    }
}

enum class FontSizeOption(val id: String, val labelAr: String, val scale: Float) {
    SMALL("small", "0.85x · صغير", 0.85f),
    NORMAL("normal", "1.0x · قياسي", 1.0f),
    LARGE("large", "1.15x · كبير", 1.15f),
    EXTRA_LARGE("extra-large", "1.25x · كبير جدًا", 1.25f);

    companion object {
        fun fromId(id: String?): FontSizeOption = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

enum class AppLanguageOption(val id: String, val labelAr: String, val isRtl: Boolean) {
    ARABIC("ar", "العربية (RTL)", true),
    ENGLISH("en", "English (LTR)", false);

    companion object {
        fun fromId(id: String?): AppLanguageOption = entries.firstOrNull { it.id == id } ?: ARABIC
    }
}

data class LearnerState(
    val learnerName: String = "المتعلّم",
    val availableProfiles: List<String> = listOf("المتعلّم"),
    val completedLessonIds: Set<String> = emptySet(),
    val completedStepKeys: Set<String> = emptySet(),
    val lastTrackId: TrackId = TrackId.HTML,
    val lastLessonId: String? = null,
    val savedDrafts: Map<String, String> = emptyMap(),
    val themeModeId: String = "classic",
    val designLanguageId: String = "material_expressive",
    val fontFamilyId: String = "cairo",
    val codeFontFamilyId: String = "jetbrains_mono",
    val fontSizeId: String = "normal",
    val densityId: String = "comfortable",
    val languageId: String = "ar",
    val hapticsEnabled: Boolean = true,
    val editorLayoutId: String = "stacked"
) {
    /** Earn 1 star per completed step + 2 bonus stars per completed lesson. */
    val earnedStars: Int
        get() = completedStepKeys.size + (completedLessonIds.size * 2)
}
