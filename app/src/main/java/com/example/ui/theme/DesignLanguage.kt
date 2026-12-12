package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Six distinct visual design languages that transform geometry, borders, shadows,
 * glass/blur rendering, dividers, typography accents, and spatial density across Learn Step.
 */
enum class DesignLanguage(
    override val id: String,
    override val labelAr: String,
    override val labelEn: String,
    val taglineAr: String,
    override val requiredStars: Int
) : UnlockableAppearance {
    MATERIAL_EXPRESSIVE(
        id = "material_expressive",
        labelAr = "ماتيريال التعبيرية",
        labelEn = "Material Expressive",
        taglineAr = "حواف ناعمة وعمق لوني متوازن لتجربة أندرويد أصلية هادئة",
        requiredStars = 0
    ),
    SWISS_EDITORIAL(
        id = "swiss_editorial",
        labelAr = "السويسري التحريري",
        labelEn = "Swiss Editorial",
        taglineAr = "خطوط هندسية حادة وفواصل شعرية 0.5dp بتركيز طباعي نقي",
        requiredStars = 0
    ),
    CYBER_BENTO(
        id = "cyber_bento",
        labelAr = "سايبر بنتو",
        labelEn = "Cyber Bento",
        taglineAr = "بطاقات شبكية دقيقة مع وسوم برمجية أحادية العرض وحدود متوهجة",
        requiredStars = 4
    ),
    LIQUID_GLASS(
        id = "liquid_glass",
        labelAr = "الزجاج السائل",
        labelEn = "Liquid Glass",
        taglineAr = "طبقات زجاجية شفافة وضبابية حقيقية على Android 12+ وحواف مضيئة",
        requiredStars = 8
    ),
    NEO_BRUTALISM(
        id = "neo_brutalism",
        labelAr = "النيو-بروتالية",
        labelEn = "Neo-Brutalism",
        taglineAr = "حدود جريئة بسمك عالٍ وظل صلب مزاح 4dp بشخصية بصرية لافتة",
        requiredStars = 14
    ),
    TACTILE_CLAY(
        id = "tactile_clay",
        labelAr = "الطين اللمسي",
        labelEn = "Tactile Clay",
        taglineAr = "أسطح ناعمة ثلاثية الأبعاد بظل مزدوج دافئ وحواف مستديرة بارزة",
        requiredStars = 22
    );

    override val category: AppearanceCategory
        get() = AppearanceCategory.DESIGN_LANGUAGE

    fun toSpec(): DesignLanguageSpec = when (this) {
        MATERIAL_EXPRESSIVE -> DesignLanguageSpec(
            language = this,
            cardCornerRadius = 20.dp,
            buttonCornerRadius = 14.dp,
            chipCornerRadius = 999.dp,
            borderWidth = 1.dp,
            useHardOffsetShadow = false,
            hardShadowOffset = 0.dp,
            useGlassEffect = false,
            useHairlineDividers = false,
            useMonospaceAccents = false,
            useSoftDualShadow = false,
            tonalElevation = 2.dp,
            contentPaddingScale = 1.0f
        )

        SWISS_EDITORIAL -> DesignLanguageSpec(
            language = this,
            cardCornerRadius = 4.dp,
            buttonCornerRadius = 4.dp,
            chipCornerRadius = 4.dp,
            borderWidth = 0.5.dp,
            useHardOffsetShadow = false,
            hardShadowOffset = 0.dp,
            useGlassEffect = false,
            useHairlineDividers = true,
            useMonospaceAccents = false,
            useSoftDualShadow = false,
            tonalElevation = 0.dp,
            contentPaddingScale = 1.08f
        )

        CYBER_BENTO -> DesignLanguageSpec(
            language = this,
            cardCornerRadius = 14.dp,
            buttonCornerRadius = 10.dp,
            chipCornerRadius = 8.dp,
            borderWidth = 1.25.dp,
            useHardOffsetShadow = false,
            hardShadowOffset = 0.dp,
            useGlassEffect = false,
            useHairlineDividers = false,
            useMonospaceAccents = true,
            useSoftDualShadow = false,
            tonalElevation = 1.dp,
            contentPaddingScale = 0.94f
        )

        LIQUID_GLASS -> DesignLanguageSpec(
            language = this,
            cardCornerRadius = 24.dp,
            buttonCornerRadius = 18.dp,
            chipCornerRadius = 999.dp,
            borderWidth = 1.dp,
            useHardOffsetShadow = false,
            hardShadowOffset = 0.dp,
            useGlassEffect = true,
            useHairlineDividers = false,
            useMonospaceAccents = false,
            useSoftDualShadow = false,
            tonalElevation = 0.dp,
            contentPaddingScale = 1.04f
        )

        NEO_BRUTALISM -> DesignLanguageSpec(
            language = this,
            cardCornerRadius = 6.dp,
            buttonCornerRadius = 6.dp,
            chipCornerRadius = 6.dp,
            borderWidth = 2.5.dp,
            useHardOffsetShadow = true,
            hardShadowOffset = 4.dp,
            useGlassEffect = false,
            useHairlineDividers = false,
            useMonospaceAccents = true,
            useSoftDualShadow = false,
            tonalElevation = 0.dp,
            contentPaddingScale = 1.0f
        )

        TACTILE_CLAY -> DesignLanguageSpec(
            language = this,
            cardCornerRadius = 26.dp,
            buttonCornerRadius = 18.dp,
            chipCornerRadius = 16.dp,
            borderWidth = 1.5.dp,
            useHardOffsetShadow = false,
            hardShadowOffset = 0.dp,
            useGlassEffect = false,
            useHairlineDividers = false,
            useMonospaceAccents = false,
            useSoftDualShadow = true,
            tonalElevation = 6.dp,
            contentPaddingScale = 1.06f
        )
    }

    companion object {
        fun fromId(id: String?): DesignLanguage =
            entries.firstOrNull { it.id == id } ?: MATERIAL_EXPRESSIVE
    }
}

/**
 * Concrete visual geometry, border, elevation, shadow, blur, and spacing tokens
 * supplied via [LocalDesignLanguageSpec] across all Learn Step surfaces and controls.
 */
@Immutable
data class DesignLanguageSpec(
    val language: DesignLanguage,
    val cardCornerRadius: Dp,
    val buttonCornerRadius: Dp,
    val chipCornerRadius: Dp,
    val borderWidth: Dp,
    val useHardOffsetShadow: Boolean,
    val hardShadowOffset: Dp,
    val useGlassEffect: Boolean,
    val useHairlineDividers: Boolean,
    val useMonospaceAccents: Boolean,
    val useSoftDualShadow: Boolean,
    val tonalElevation: Dp,
    val contentPaddingScale: Float
) {
    fun toMaterialShapes(): Shapes {
        val xs = (cardCornerRadius * 0.4f).coerceAtLeast(2.dp)
        val sm = buttonCornerRadius.coerceAtLeast(4.dp)
        val md = cardCornerRadius
        val lg = (cardCornerRadius + 4.dp).coerceAtMost(32.dp)
        val xl = (cardCornerRadius + 8.dp).coerceAtMost(36.dp)
        return Shapes(
            extraSmall = RoundedCornerShape(xs),
            small = RoundedCornerShape(sm),
            medium = RoundedCornerShape(md),
            large = RoundedCornerShape(lg),
            extraLarge = RoundedCornerShape(xl)
        )
    }
}

val LocalDesignLanguageSpec = staticCompositionLocalOf {
    DesignLanguage.MATERIAL_EXPRESSIVE.toSpec()
}

val StepLearnThemeTokens.designSpec: DesignLanguageSpec
    @Composable
    @ReadOnlyComposable
    get() = LocalDesignLanguageSpec.current
