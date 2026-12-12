package com.example

import androidx.compose.ui.unit.dp
import com.example.model.FontSizeOption
import com.example.ui.theme.AppearanceUnlockPolicy
import com.example.ui.theme.CodeFontFamily
import com.example.ui.theme.ColorPalette
import com.example.ui.theme.DesignLanguage
import com.example.ui.theme.LayoutDensityOption
import com.example.ui.theme.UiFontFamily
import com.example.ui.theme.resolveIsLight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceUnlockPolicyTest {

    @Test
    fun allSixDesignLanguagesHaveExpectedStarThresholdsAndSpecs() {
        assertEquals(6, DesignLanguage.entries.size)
        assertEquals(0, DesignLanguage.MATERIAL_EXPRESSIVE.requiredStars)
        assertEquals(0, DesignLanguage.SWISS_EDITORIAL.requiredStars)
        assertEquals(4, DesignLanguage.CYBER_BENTO.requiredStars)
        assertEquals(8, DesignLanguage.LIQUID_GLASS.requiredStars)
        assertEquals(14, DesignLanguage.NEO_BRUTALISM.requiredStars)
        assertEquals(22, DesignLanguage.TACTILE_CLAY.requiredStars)

        val neo = DesignLanguage.NEO_BRUTALISM.toSpec()
        assertTrue(neo.useHardOffsetShadow)
        assertEquals(4.dp, neo.hardShadowOffset)
        assertEquals(2.5.dp, neo.borderWidth)

        val glass = DesignLanguage.LIQUID_GLASS.toSpec()
        assertTrue(glass.useGlassEffect)
        assertFalse(glass.useHardOffsetShadow)

        val swiss = DesignLanguage.SWISS_EDITORIAL.toSpec()
        assertTrue(swiss.useHairlineDividers)
        assertEquals(0.5.dp, swiss.borderWidth)
        assertEquals(4.dp, swiss.cardCornerRadius)

        val bento = DesignLanguage.CYBER_BENTO.toSpec()
        assertTrue(bento.useMonospaceAccents)

        val clay = DesignLanguage.TACTILE_CLAY.toSpec()
        assertTrue(clay.useSoftDualShadow)
        assertEquals(26.dp, clay.cardCornerRadius)

        val expressive = DesignLanguage.MATERIAL_EXPRESSIVE.toSpec()
        assertEquals(20.dp, expressive.cardCornerRadius)
        assertFalse(expressive.useHardOffsetShadow)
        assertFalse(expressive.useGlassEffect)
    }

    @Test
    fun allSevenColorPalettesHaveExpectedThresholdsAndDynamicResolution() {
        assertEquals(7, ColorPalette.entries.size)
        assertEquals(0, ColorPalette.CLASSIC.requiredStars)
        assertEquals(0, ColorPalette.EMERALD.requiredStars)
        assertEquals(0, ColorPalette.OCEAN.requiredStars)
        assertEquals(5, ColorPalette.VIOLET.requiredStars)
        assertEquals(10, ColorPalette.DYNAMIC_ANDROID.requiredStars)
        assertEquals(12, ColorPalette.PAPER.requiredStars)
        assertEquals(20, ColorPalette.GRAPHITE.requiredStars)

        assertTrue(ColorPalette.DYNAMIC_ANDROID.isDynamicAndroid)
        assertFalse(ColorPalette.CLASSIC.isDynamicAndroid)

        assertFalse(ColorPalette.CLASSIC.resolveIsLight(systemIsDark = false))
        assertTrue(ColorPalette.PAPER.resolveIsLight(systemIsDark = true))
        assertFalse(ColorPalette.DYNAMIC_ANDROID.resolveIsLight(systemIsDark = true))
        assertTrue(ColorPalette.DYNAMIC_ANDROID.resolveIsLight(systemIsDark = false))
    }

    @Test
    fun allTenUiFontsAndFiveCodeFontsHaveExpectedThresholdsAndScales() {
        assertEquals(10, UiFontFamily.entries.size)
        assertEquals(0, UiFontFamily.CAIRO.requiredStars)
        assertEquals(0, UiFontFamily.NOTO.requiredStars)
        assertEquals(0, UiFontFamily.SYSTEM.requiredStars)
        assertEquals(3, UiFontFamily.TAJAWAL.requiredStars)
        assertEquals(4, UiFontFamily.ALMARAI.requiredStars)
        assertEquals(6, UiFontFamily.IBM_PLEX.requiredStars)
        assertEquals(9, UiFontFamily.READEX_PRO.requiredStars)
        assertEquals(12, UiFontFamily.RUBIK.requiredStars)
        assertEquals(15, UiFontFamily.CHANGA.requiredStars)
        assertEquals(18, UiFontFamily.AMIRI.requiredStars)

        assertEquals(5, CodeFontFamily.entries.size)
        assertEquals(0, CodeFontFamily.JETBRAINS_MONO.requiredStars)
        assertEquals(6, CodeFontFamily.IBM_PLEX_MONO.requiredStars)
        assertEquals(9, CodeFontFamily.FIRA_CODE.requiredStars)
        assertEquals(12, CodeFontFamily.CASCADIA_CODE.requiredStars)
        assertEquals(15, CodeFontFamily.SOURCE_CODE_PRO.requiredStars)

        // FontScale & LayoutDensity tokens
        assertEquals(listOf(0.85f, 1.0f, 1.15f, 1.25f), FontSizeOption.entries.map { it.scale })
        assertEquals(3, LayoutDensityOption.entries.size)
        assertTrue(LayoutDensityOption.COMPACT.paddingMultiplier < LayoutDensityOption.COMFORTABLE.paddingMultiplier)
        assertTrue(LayoutDensityOption.COMFORTABLE.paddingMultiplier < LayoutDensityOption.ROOMY.paddingMultiplier)

        // Total registered unlockables = 6 + 7 + 10 + 5 = 28
        assertEquals(28, AppearanceUnlockPolicy.allUnlockables().size)
    }

    @Test
    fun isUnlockedAndStarsRemainingHandleBoundariesAndNegativeInputs() {
        assertTrue(AppearanceUnlockPolicy.isUnlocked(DesignLanguage.MATERIAL_EXPRESSIVE, 0))
        assertTrue(AppearanceUnlockPolicy.isUnlocked(UiFontFamily.CAIRO, 0))
        assertTrue(AppearanceUnlockPolicy.isUnlocked(CodeFontFamily.JETBRAINS_MONO, 0))

        assertFalse(AppearanceUnlockPolicy.isUnlocked(UiFontFamily.TAJAWAL, 2))
        assertEquals(1, AppearanceUnlockPolicy.starsRemaining(UiFontFamily.TAJAWAL, 2))
        assertTrue(AppearanceUnlockPolicy.isUnlocked(UiFontFamily.TAJAWAL, 3))

        assertFalse(AppearanceUnlockPolicy.isUnlocked(CodeFontFamily.FIRA_CODE, 8))
        assertEquals(1, AppearanceUnlockPolicy.starsRemaining(CodeFontFamily.FIRA_CODE, 8))
        assertTrue(AppearanceUnlockPolicy.isUnlocked(CodeFontFamily.FIRA_CODE, 9))

        assertEquals(10, AppearanceUnlockPolicy.starsRemaining(ColorPalette.DYNAMIC_ANDROID, -5))
        assertFalse(AppearanceUnlockPolicy.isUnlocked(ColorPalette.DYNAMIC_ANDROID, -5))
    }

    @Test
    fun newlyUnlockedBetweenDetectsExactThresholdCrossingsAcrossAllCategories() {
        // Crossing 3 stars unlocks Tajawal UI font
        assertEquals(
            listOf(UiFontFamily.TAJAWAL),
            AppearanceUnlockPolicy.newlyUnlockedBetween(oldStars = 2, newStars = 3)
        )

        // Crossing 4 stars unlocks Cyber Bento (Design) and Almarai (UI Font)
        assertEquals(
            listOf(DesignLanguage.CYBER_BENTO, UiFontFamily.ALMARAI),
            AppearanceUnlockPolicy.newlyUnlockedBetween(oldStars = 3, newStars = 4)
        )

        // Crossing 6 stars unlocks IBM Plex Sans Arabic and IBM Plex Mono
        assertEquals(
            listOf(UiFontFamily.IBM_PLEX, CodeFontFamily.IBM_PLEX_MONO),
            AppearanceUnlockPolicy.newlyUnlockedBetween(oldStars = 5, newStars = 6)
        )

        // No-op when stars stay equal or decrease
        assertTrue(AppearanceUnlockPolicy.newlyUnlockedBetween(10, 10).isEmpty())
        assertTrue(AppearanceUnlockPolicy.newlyUnlockedBetween(12, 8).isEmpty())
        assertTrue(AppearanceUnlockPolicy.newlyUnlockedBetween(0, 2).isEmpty())
    }

    @Test
    fun nextMilestoneAdvancesAcrossAllTiersAndReturnsNullAtMax() {
        assertEquals(UiFontFamily.TAJAWAL, AppearanceUnlockPolicy.nextMilestone(0))
        assertEquals(DesignLanguage.CYBER_BENTO, AppearanceUnlockPolicy.nextMilestone(3))
        assertEquals(ColorPalette.VIOLET, AppearanceUnlockPolicy.nextMilestone(4))
        assertEquals(UiFontFamily.IBM_PLEX, AppearanceUnlockPolicy.nextMilestone(5))
        assertEquals(DesignLanguage.LIQUID_GLASS, AppearanceUnlockPolicy.nextMilestone(6))
        assertEquals(UiFontFamily.READEX_PRO, AppearanceUnlockPolicy.nextMilestone(8))
        assertEquals(ColorPalette.DYNAMIC_ANDROID, AppearanceUnlockPolicy.nextMilestone(9))
        assertEquals(ColorPalette.PAPER, AppearanceUnlockPolicy.nextMilestone(10))
        assertEquals(DesignLanguage.NEO_BRUTALISM, AppearanceUnlockPolicy.nextMilestone(12))
        assertEquals(UiFontFamily.CHANGA, AppearanceUnlockPolicy.nextMilestone(14))
        assertEquals(UiFontFamily.AMIRI, AppearanceUnlockPolicy.nextMilestone(15))
        assertEquals(ColorPalette.GRAPHITE, AppearanceUnlockPolicy.nextMilestone(18))
        assertEquals(DesignLanguage.TACTILE_CLAY, AppearanceUnlockPolicy.nextMilestone(20))
        assertNull(AppearanceUnlockPolicy.nextMilestone(22))
        assertNull(AppearanceUnlockPolicy.nextMilestone(100))
    }

    @Test
    fun celebrationMessageFormatsCleanArabicWithZeroEmojis() {
        assertEquals("", AppearanceUnlockPolicy.formatCelebrationMessageAr(emptyList()))

        val single = AppearanceUnlockPolicy.formatCelebrationMessageAr(listOf(CodeFontFamily.FIRA_CODE))
        assertTrue(single.contains(CodeFontFamily.FIRA_CODE.labelAr))
        assertTrue(single.contains("مبارك"))
        assertFalse(containsEmoji(single))

        val multi = AppearanceUnlockPolicy.formatCelebrationMessageAr(
            listOf(DesignLanguage.CYBER_BENTO, UiFontFamily.ALMARAI)
        )
        assertTrue(multi.contains(DesignLanguage.CYBER_BENTO.labelAr))
        assertTrue(multi.contains(UiFontFamily.ALMARAI.labelAr))
        assertFalse(containsEmoji(multi))
    }

    private fun containsEmoji(text: String): Boolean {
        return text.codePoints().anyMatch { cp ->
            (cp in 0x1F300..0x1FAFF) || (cp in 0x2600..0x27BF)
        }
    }
}
