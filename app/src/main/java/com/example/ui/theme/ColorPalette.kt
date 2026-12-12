package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Seven star-unlockable color palettes for Learn Step, including Material You dynamic colors
 * (`DYNAMIC_ANDROID`) on Android 12+ with graceful fallback on older Android versions.
 */
enum class ColorPalette(
    override val id: String,
    override val labelAr: String,
    override val labelEn: String,
    override val requiredStars: Int,
    val isLight: Boolean,
    val isDynamicAndroid: Boolean = false,
    val previewBg: Color,
    val previewSurface: Color,
    val previewAccent: Color,
    val previewSecondary: Color
) : UnlockableAppearance {
    CLASSIC(
        id = "classic",
        labelAr = "غابة OLED الكلاسيكية",
        labelEn = "Classic OLED Forest",
        requiredStars = 0,
        isLight = false,
        previewBg = ClassicBg,
        previewSurface = ClassicSurfaceMid,
        previewAccent = ClassicLime,
        previewSecondary = ClassicEmerald
    ),
    EMERALD(
        id = "emerald",
        labelAr = "الزمرد النباتي",
        labelEn = "Botanical Emerald",
        requiredStars = 0,
        isLight = false,
        previewBg = EmeraldBg,
        previewSurface = EmeraldSurfaceMid,
        previewAccent = EmeraldPrimary,
        previewSecondary = EmeraldSecondary
    ),
    OCEAN(
        id = "ocean",
        labelAr = "أعماق المحيط",
        labelEn = "Ocean Midnight",
        requiredStars = 0,
        isLight = false,
        previewBg = OceanBg,
        previewSurface = OceanSurfaceMid,
        previewAccent = OceanPrimary,
        previewSecondary = OceanSecondary
    ),
    VIOLET(
        id = "violet",
        labelAr = "سديم البنفسج",
        labelEn = "Nebula Violet",
        requiredStars = 5,
        isLight = false,
        previewBg = VioletBg,
        previewSurface = VioletSurfaceMid,
        previewAccent = VioletPrimary,
        previewSecondary = VioletSecondary
    ),
    DYNAMIC_ANDROID(
        id = "dynamic_android",
        labelAr = "ألوان أندرويد التكيفية",
        labelEn = "Material You Dynamic",
        requiredStars = 10,
        isLight = false,
        isDynamicAndroid = true,
        previewBg = Color(0xFF121A1F),
        previewSurface = Color(0xFF1F2D36),
        previewAccent = Color(0xFF8CD9FF),
        previewSecondary = Color(0xFF56C2A3)
    ),
    PAPER(
        id = "paper",
        labelAr = "الورق النهاري",
        labelEn = "Warm Paper Light",
        requiredStars = 12,
        isLight = true,
        previewBg = PaperBg,
        previewSurface = PaperSurfaceLow,
        previewAccent = PaperPrimary,
        previewSecondary = PaperSecondary
    ),
    GRAPHITE(
        id = "graphite",
        labelAr = "الجرافيت عالي التباين",
        labelEn = "High-Contrast Graphite",
        requiredStars = 20,
        isLight = false,
        previewBg = GraphiteBg,
        previewSurface = GraphiteSurfaceMid,
        previewAccent = GraphitePrimary,
        previewSecondary = GraphiteSecondary
    );

    override val category: AppearanceCategory
        get() = AppearanceCategory.COLOR_PALETTE

    fun isUnlocked(earnedStars: Int): Boolean =
        AppearanceUnlockPolicy.isUnlocked(this, earnedStars)

    companion object {
        fun fromId(id: String?): ColorPalette =
            entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

/**
 * Backward-compatible alias preserving references to [AppThemeMode] across existing screens.
 */
typealias AppThemeMode = ColorPalette
