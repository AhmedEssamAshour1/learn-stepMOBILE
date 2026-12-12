package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// ── Bundled Local UI Font Families (100% Offline-First, Android-safe static TTFs) ──

val CairoFontFamily = FontFamily(
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Medium),
    Font(R.font.cairo, FontWeight.SemiBold),
    Font(R.font.cairo, FontWeight.Bold),
    Font(R.font.cairo, FontWeight.ExtraBold)
)

val NotoSansArabicFontFamily = FontFamily(
    Font(R.font.noto_sans_arabic, FontWeight.Normal),
    Font(R.font.noto_sans_arabic, FontWeight.Medium),
    Font(R.font.noto_sans_arabic, FontWeight.SemiBold),
    Font(R.font.noto_sans_arabic, FontWeight.Bold)
)

val TajawalFontFamily = FontFamily(
    Font(R.font.tajawal, FontWeight.Normal),
    Font(R.font.tajawal, FontWeight.Medium),
    Font(R.font.tajawal, FontWeight.SemiBold),
    Font(R.font.tajawal, FontWeight.Bold)
)

val AlmaraiFontFamily = FontFamily(
    Font(R.font.almarai, FontWeight.Normal),
    Font(R.font.almarai, FontWeight.Medium),
    Font(R.font.almarai, FontWeight.SemiBold),
    Font(R.font.almarai, FontWeight.Bold)
)

val IbmPlexSansArabicFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Bold)
)

val ReadexProFontFamily = FontFamily(
    Font(R.font.readex_pro, FontWeight.Normal),
    Font(R.font.readex_pro, FontWeight.Medium),
    Font(R.font.readex_pro, FontWeight.SemiBold),
    Font(R.font.readex_pro, FontWeight.Bold)
)

val RubikFontFamily = FontFamily(
    Font(R.font.rubik, FontWeight.Normal),
    Font(R.font.rubik, FontWeight.Medium),
    Font(R.font.rubik, FontWeight.SemiBold),
    Font(R.font.rubik, FontWeight.Bold)
)

val ChangaFontFamily = FontFamily(
    Font(R.font.changa, FontWeight.Normal),
    Font(R.font.changa, FontWeight.Medium),
    Font(R.font.changa, FontWeight.SemiBold),
    Font(R.font.changa, FontWeight.Bold)
)

val AmiriFontFamily = FontFamily(
    Font(R.font.amiri, FontWeight.Normal),
    Font(R.font.amiri, FontWeight.Medium),
    Font(R.font.amiri, FontWeight.SemiBold),
    Font(R.font.amiri, FontWeight.Bold)
)

// ── Bundled Local Monospace Code Font Families (LTR Always) ──

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val IbmPlexMonoFontFamily = FontFamily(
    Font(R.font.ibm_plex_mono, FontWeight.Normal),
    Font(R.font.ibm_plex_mono, FontWeight.Medium),
    Font(R.font.ibm_plex_mono, FontWeight.Bold)
)

val FiraCodeFontFamily = FontFamily(
    Font(R.font.fira_code, FontWeight.Normal),
    Font(R.font.fira_code, FontWeight.Medium),
    Font(R.font.fira_code, FontWeight.Bold)
)

val CascadiaCodeFontFamily = FontFamily(
    Font(R.font.cascadia_code, FontWeight.Normal),
    Font(R.font.cascadia_code, FontWeight.Medium),
    Font(R.font.cascadia_code, FontWeight.Bold)
)

val SourceCodeProFontFamily = FontFamily(
    Font(R.font.source_code_pro, FontWeight.Normal),
    Font(R.font.source_code_pro, FontWeight.Medium),
    Font(R.font.source_code_pro, FontWeight.Bold)
)

/**
 * 10 UI font families (3 free + 7 star-unlockable) supporting crisp Arabic & bilingual reading.
 */
enum class UiFontFamily(
    override val id: String,
    override val labelAr: String,
    override val labelEn: String,
    val descriptionAr: String,
    override val requiredStars: Int
) : UnlockableAppearance {
    CAIRO(
        id = "cairo",
        labelAr = "Cairo (افتراضي)",
        labelEn = "Cairo (Default)",
        descriptionAr = "هندسي عصري واضح للقراءة العربية",
        requiredStars = 0
    ),
    NOTO(
        id = "noto",
        labelAr = "Noto Sans Arabic",
        labelEn = "Noto Sans Arabic",
        descriptionAr = "متوازن وهادئ متوافق مع أندرويد",
        requiredStars = 0
    ),
    SYSTEM(
        id = "system",
        labelAr = "خط الجهاز",
        labelEn = "System Default",
        descriptionAr = "خط النظام الافتراضي الخفيف",
        requiredStars = 0
    ),
    TAJAWAL(
        id = "tajawal",
        labelAr = "Tajawal",
        labelEn = "Tajawal",
        descriptionAr = "عربي حديث بلمسة هندسية ناعمة",
        requiredStars = 3
    ),
    ALMARAI(
        id = "almarai",
        labelAr = "Almarai",
        labelEn = "Almarai",
        descriptionAr = "واضح جدًا في العناوين والشاشات الصغيرة",
        requiredStars = 4
    ),
    IBM_PLEX(
        id = "ibm",
        labelAr = "IBM Plex Sans Arabic",
        labelEn = "IBM Plex Sans Arabic",
        descriptionAr = "تحريري احترافي مريح للدروس الطويلة",
        requiredStars = 6
    ),
    READEX_PRO(
        id = "readex_pro",
        labelAr = "Readex Pro",
        labelEn = "Readex Pro",
        descriptionAr = "مصمم لرفع سهولة القراءة والتركيز",
        requiredStars = 9
    ),
    RUBIK(
        id = "rubik",
        labelAr = "Rubik",
        labelEn = "Rubik",
        descriptionAr = "حروف مستديرة دافئة وعصرية",
        requiredStars = 12
    ),
    CHANGA(
        id = "changa",
        labelAr = "Changa",
        labelEn = "Changa",
        descriptionAr = "شخصية عربية جريئة للعناوين والبطاقات",
        requiredStars = 15
    ),
    AMIRI(
        id = "amiri",
        labelAr = "Amiri",
        labelEn = "Amiri",
        descriptionAr = "نسخ عربي كلاسيكي بروح تحريرية راقية",
        requiredStars = 18
    );

    override val category: AppearanceCategory
        get() = AppearanceCategory.FONT_FAMILY

    fun resolveFontFamily(): FontFamily = when (this) {
        CAIRO -> CairoFontFamily
        NOTO -> NotoSansArabicFontFamily
        SYSTEM -> FontFamily.SansSerif
        TAJAWAL -> TajawalFontFamily
        ALMARAI -> AlmaraiFontFamily
        IBM_PLEX -> IbmPlexSansArabicFontFamily
        READEX_PRO -> ReadexProFontFamily
        RUBIK -> RubikFontFamily
        CHANGA -> ChangaFontFamily
        AMIRI -> AmiriFontFamily
    }

    companion object {
        fun fromId(id: String?): UiFontFamily = entries.firstOrNull { it.id == id } ?: CAIRO
    }
}

/** Backward-compatible alias preserving existing references to [AppFontOption]. */
typealias AppFontOption = UiFontFamily

/**
 * 5 monospace code font families (always rendered LTR in editors, inline spans, and consoles).
 */
enum class CodeFontFamily(
    override val id: String,
    override val labelAr: String,
    override val labelEn: String,
    val descriptionAr: String,
    override val requiredStars: Int
) : UnlockableAppearance {
    JETBRAINS_MONO(
        id = "jetbrains_mono",
        labelAr = "JetBrains Mono",
        labelEn = "JetBrains Mono",
        descriptionAr = "خط برمجي قياسي بحروف عالية الوضوح",
        requiredStars = 0
    ),
    IBM_PLEX_MONO(
        id = "ibm_plex_mono",
        labelAr = "IBM Plex Mono",
        labelEn = "IBM Plex Mono",
        descriptionAr = "أحادي العرض أنيق متناغم مع الواجهة",
        requiredStars = 6
    ),
    FIRA_CODE(
        id = "fira_code",
        labelAr = "Fira Code",
        labelEn = "Fira Code",
        descriptionAr = "محبوب المطورين لقراءة الرموز والوسوم",
        requiredStars = 9
    ),
    CASCADIA_CODE(
        id = "cascadia_code",
        labelAr = "Cascadia Code",
        labelEn = "Cascadia Code",
        descriptionAr = "خط محررات حديث ناعم ومريح للعين",
        requiredStars = 12
    ),
    SOURCE_CODE_PRO(
        id = "source_code_pro",
        labelAr = "Source Code Pro",
        labelEn = "Source Code Pro",
        descriptionAr = "كلاسيكي دقيق للكتابة البرمجية الطويلة",
        requiredStars = 15
    );

    override val category: AppearanceCategory
        get() = AppearanceCategory.CODE_FONT

    fun resolveFontFamily(): FontFamily = when (this) {
        JETBRAINS_MONO -> JetBrainsMonoFontFamily
        IBM_PLEX_MONO -> IbmPlexMonoFontFamily
        FIRA_CODE -> FiraCodeFontFamily
        CASCADIA_CODE -> CascadiaCodeFontFamily
        SOURCE_CODE_PRO -> SourceCodeProFontFamily
    }

    companion object {
        fun fromId(id: String?): CodeFontFamily =
            entries.firstOrNull { it.id == id } ?: JETBRAINS_MONO
    }
}

/**
 * Layout density options scaling card padding and vertical rhythm across the interface.
 */
enum class LayoutDensityOption(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val paddingMultiplier: Float
) {
    COMPACT("compact", "مضغوط", "Compact", 0.85f),
    COMFORTABLE("comfortable", "مريح", "Comfortable", 1.0f),
    ROOMY("roomy", "رحب", "Roomy", 1.18f);

    companion object {
        fun fromId(id: String?): LayoutDensityOption =
            entries.firstOrNull { it.id == id } ?: COMFORTABLE
    }
}

val LocalCodeFontFamily = staticCompositionLocalOf { JetBrainsMonoFontFamily }

val LocalLayoutDensity = staticCompositionLocalOf { LayoutDensityOption.COMFORTABLE }

val StepLearnThemeTokens.codeFontFamily: FontFamily
    @Composable
    @ReadOnlyComposable
    get() = LocalCodeFontFamily.current

val StepLearnThemeTokens.density: LayoutDensityOption
    @Composable
    @ReadOnlyComposable
    get() = LocalLayoutDensity.current

fun buildStepLearnTypography(
    uiFontFamily: FontFamily = CairoFontFamily,
    scale: Float = 1f
): Typography = Typography(
    displaySmall = TextStyle(
        fontFamily = uiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (28f * scale).sp,
        lineHeight = (36f * scale).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = uiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (22f * scale).sp,
        lineHeight = (30f * scale).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = uiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (19f * scale).sp,
        lineHeight = (26f * scale).sp
    ),
    titleLarge = TextStyle(
        fontFamily = uiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (17f * scale).sp,
        lineHeight = (24f * scale).sp
    ),
    titleMedium = TextStyle(
        fontFamily = uiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (15f * scale).sp,
        lineHeight = (22f * scale).sp
    ),
    titleSmall = TextStyle(
        fontFamily = uiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (13.5f * scale).sp,
        lineHeight = (19f * scale).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = uiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (15f * scale).sp,
        lineHeight = (24f * scale).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = uiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (13.5f * scale).sp,
        lineHeight = (21f * scale).sp
    ),
    bodySmall = TextStyle(
        fontFamily = uiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (12f * scale).sp,
        lineHeight = (18f * scale).sp
    ),
    labelLarge = TextStyle(
        fontFamily = uiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (13.5f * scale).sp,
        lineHeight = (18f * scale).sp
    ),
    labelMedium = TextStyle(
        fontFamily = uiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (12f * scale).sp,
        lineHeight = (16f * scale).sp
    ),
    labelSmall = TextStyle(
        fontFamily = uiFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (11f * scale).sp,
        lineHeight = (15f * scale).sp
    )
)
