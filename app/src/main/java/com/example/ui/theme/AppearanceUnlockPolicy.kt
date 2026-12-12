package com.example.ui.theme

/**
 * High-level personalization category for star-powered unlocking.
 */
enum class AppearanceCategory(val labelAr: String, val labelEn: String) {
    DESIGN_LANGUAGE("لغة تصميم", "Design Language"),
    COLOR_PALETTE("لوحة ألوان", "Color Palette"),
    FONT_FAMILY("خط واجهة", "UI Font"),
    CODE_FONT("خط كود", "Code Font")
}

/**
 * Common contract implemented by every star-unlockable appearance option
 * ([DesignLanguage], [ColorPalette], [UiFontFamily], [CodeFontFamily]).
 */
interface UnlockableAppearance {
    val id: String
    val labelAr: String
    val labelEn: String
    val requiredStars: Int
    val category: AppearanceCategory
}

/**
 * Immutable bundle representing all active appearance selections saved in DataStore.
 */
data class AppearancePreferences(
    val designLanguage: DesignLanguage = DesignLanguage.MATERIAL_EXPRESSIVE,
    val colorPalette: ColorPalette = ColorPalette.CLASSIC,
    val uiFont: UiFontFamily = UiFontFamily.CAIRO,
    val codeFont: CodeFontFamily = CodeFontFamily.JETBRAINS_MONO,
    val fontScale: Float = 1.0f,
    val density: LayoutDensityOption = LayoutDensityOption.COMFORTABLE
)

/**
 * Centralized Star-Powered Personalization policy connecting every [DesignLanguage],
 * [ColorPalette], [UiFontFamily], and [CodeFontFamily] to its required star threshold.
 */
object AppearanceUnlockPolicy {

    /** Returns all registered appearance options across design languages, palettes, UI fonts, and code fonts. */
    fun allUnlockables(): List<UnlockableAppearance> = buildList {
        addAll(DesignLanguage.entries)
        addAll(ColorPalette.entries)
        addAll(UiFontFamily.entries)
        addAll(CodeFontFamily.entries)
    }

    /** True when the learner has earned at least [option.requiredStars]. */
    fun isUnlocked(option: UnlockableAppearance, earnedStars: Int): Boolean {
        return earnedStars.coerceAtLeast(0) >= option.requiredStars.coerceAtLeast(0)
    }

    /** How many more stars are needed to unlock [option] (0 if already unlocked). */
    fun starsRemaining(option: UnlockableAppearance, earnedStars: Int): Int {
        return (option.requiredStars - earnedStars.coerceAtLeast(0)).coerceAtLeast(0)
    }

    /**
     * Returns every appearance option whose star threshold was crossed strictly
     * between [oldStars] and [newStars], ordered by required stars ascending.
     * Used to trigger a gentle celebratory unlock notification as soon as new stars are earned.
     */
    fun newlyUnlockedBetween(oldStars: Int, newStars: Int): List<UnlockableAppearance> {
        val safeOld = oldStars.coerceAtLeast(0)
        val safeNew = newStars.coerceAtLeast(0)
        if (safeNew <= safeOld) return emptyList()

        return allUnlockables()
            .filter { option ->
                option.requiredStars in (safeOld + 1)..safeNew
            }
            .sortedWith(compareBy<UnlockableAppearance> { it.requiredStars }.thenBy { it.category.ordinal })
    }

    /** Returns the closest still-locked appearance milestone above [earnedStars], if any. */
    fun nextMilestone(earnedStars: Int): UnlockableAppearance? {
        val safeStars = earnedStars.coerceAtLeast(0)
        return allUnlockables()
            .filter { it.requiredStars > safeStars }
            .minWithOrNull(compareBy<UnlockableAppearance> { it.requiredStars }.thenBy { it.category.ordinal })
    }

    /** Formats a calm, motivating Arabic celebration string (zero emojis) for newly unlocked items. */
    fun formatCelebrationMessageAr(unlocked: List<UnlockableAppearance>): String {
        if (unlocked.isEmpty()) return ""
        return if (unlocked.size == 1) {
            val item = unlocked.first()
            "مبارك! فتحت ${item.category.labelAr} جديدة: «${item.labelAr}»"
        } else {
            val names = unlocked.joinToString(" و«", prefix = "«", postfix = "»") { it.labelAr }
            "مبارك! فتحت ${unlocked.size} مظاهر جديدة: $names"
        }
    }
}
