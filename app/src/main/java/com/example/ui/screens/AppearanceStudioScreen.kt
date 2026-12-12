package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguageOption
import com.example.model.EditorLayoutMode
import com.example.model.FontSizeOption
import com.example.model.LearnerState
import com.example.ui.components.LearnStepButton
import com.example.ui.components.LearnStepButtonStyle
import com.example.ui.components.LearnStepCard
import com.example.ui.components.LearnStepChip
import com.example.ui.components.LearnStepDivider
import com.example.ui.components.LearnStepSurface
import com.example.ui.components.LiveAppearancePreviewCard
import com.example.ui.theme.AppearanceUnlockPolicy
import com.example.ui.theme.CodeFontFamily
import com.example.ui.theme.ColorPalette
import com.example.ui.theme.DesignLanguage
import com.example.ui.theme.LayoutDensityOption
import com.example.ui.theme.LocalAppHaptics
import com.example.ui.theme.LocalCodeFontFamily
import com.example.ui.theme.StepLearnThemeTokens
import com.example.ui.theme.UiFontFamily
import com.example.ui.theme.UnlockableAppearance

private enum class StudioTab(
    val id: String,
    val labelAr: String,
    val icon: ImageVector
) {
    DESIGN_LANGUAGES("design_languages", "لغات التصميم (6)", Icons.Filled.Layers),
    COLOR_PALETTES("color_palettes", "الألوان (7)", Icons.Filled.Palette),
    UI_FONTS("ui_fonts", "خطوط الواجهة (10)", Icons.Filled.TextFields),
    CODE_FONTS("code_fonts", "خطوط الكود (5)", Icons.Filled.Code),
    COMFORT_LANGUAGE("comfort_language", "الراحة واللغة", Icons.Filled.Tune)
}

/**
 * Interactive Appearance Studio with a pinned [LiveAppearancePreviewCard],
 * 5 organized customization tabs, and "Try Before Unlock" previewing for star-locked items.
 */
@Composable
fun AppearanceStudioScreen(
    learnerState: LearnerState,
    totalStars: Int,
    onSelectDesignLanguage: (String) -> Boolean,
    onSelectTheme: (String) -> Boolean,
    onSelectUiFont: (String) -> Boolean,
    onSelectCodeFont: (String) -> Boolean,
    onSelectFontSize: (String) -> Unit,
    onSelectDensity: (String) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onSelectEditorLayout: (String) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onOpenFocusSheet: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalAppHaptics.current
    val extended = StepLearnThemeTokens.colors

    var activeTabId by rememberSaveable { mutableStateOf(StudioTab.DESIGN_LANGUAGES.id) }
    val activeTab = StudioTab.entries.firstOrNull { it.id == activeTabId } ?: StudioTab.DESIGN_LANGUAGES

    // Temporary Try-Before-Unlock overrides (affect ONLY LiveAppearancePreviewCard)
    var previewDesignOverride by remember { mutableStateOf<DesignLanguage?>(null) }
    var previewPaletteOverride by remember { mutableStateOf<ColorPalette?>(null) }
    var previewUiFontOverride by remember { mutableStateOf<UiFontFamily?>(null) }
    var previewCodeFontOverride by remember { mutableStateOf<CodeFontFamily?>(null) }
    var lastLockedPreviewItem by remember { mutableStateOf<UnlockableAppearance?>(null) }

    val committedDesign = DesignLanguage.fromId(learnerState.designLanguageId)
    val committedPalette = ColorPalette.fromId(learnerState.themeModeId)
    val committedUiFont = UiFontFamily.fromId(learnerState.fontFamilyId)
    val committedCodeFont = CodeFontFamily.fromId(learnerState.codeFontFamilyId)
    val committedFontSize = FontSizeOption.fromId(learnerState.fontSizeId)
    val committedDensity = LayoutDensityOption.fromId(learnerState.densityId)
    val committedLanguage = AppLanguageOption.fromId(learnerState.languageId)

    val effectivePreviewDesign = previewDesignOverride ?: committedDesign
    val effectivePreviewPalette = previewPaletteOverride ?: committedPalette
    val effectivePreviewUiFont = previewUiFontOverride ?: committedUiFont
    val effectivePreviewCodeFont = previewCodeFontOverride ?: committedCodeFont

    // Compute currently active locked item if any temporary override is still locked
    val activeLockedBannerItem: UnlockableAppearance? = lastLockedPreviewItem?.takeIf { item ->
        !AppearanceUnlockPolicy.isUnlocked(item, totalStars) && when (item) {
            is DesignLanguage -> previewDesignOverride == item
            is ColorPalette -> previewPaletteOverride == item
            is UiFontFamily -> previewUiFontOverride == item
            is CodeFontFamily -> previewCodeFontOverride == item
            else -> false
        }
    }

    fun clearAllLockedPreviews() {
        previewDesignOverride = null
        previewPaletteOverride = null
        previewUiFontOverride = null
        previewCodeFontOverride = null
        lastLockedPreviewItem = null
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = {
                            haptics.navigationTick()
                            onBack()
                        },
                        modifier = Modifier.testTag("appearance_studio_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع إلى الإعدادات",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Column {
                        Text(
                            text = "استوديو المظهر الحي",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "جرّب أي تصميم أو خط فورًا قبل الفتح",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = extended.hintContainer,
                    border = BorderStroke(1.dp, extended.hint.copy(alpha = 0.45f)),
                    modifier = Modifier.testTag("studio_stars_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = extended.hint,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$totalStars نجمة",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = extended.hint
                        )
                    }
                }
            }

            // Pinned Real-Time Live Lesson Preview Card
            LiveAppearancePreviewCard(
                previewDesign = effectivePreviewDesign,
                previewPalette = effectivePreviewPalette,
                previewUiFont = effectivePreviewUiFont,
                previewCodeFont = effectivePreviewCodeFont,
                previewFontScale = committedFontSize.scale,
                previewDensity = committedDensity,
                previewIsRtl = committedLanguage.isRtl,
                earnedStars = totalStars,
                lockedPreviewItem = activeLockedBannerItem,
                onResetLockedPreview = {
                    haptics.controlTap()
                    clearAllLockedPreviews()
                }
            )

            // 5 Organized Studio Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("appearance_studio_tabs"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioTab.entries.forEach { tab ->
                    LearnStepChip(
                        label = tab.labelAr,
                        selected = tab == activeTab,
                        leadingIcon = tab.icon,
                        onClick = { activeTabId = tab.id },
                        modifier = Modifier.testTag("studio_tab_${tab.id}")
                    )
                }
            }

            // Scrollable Tab Content
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (activeTab) {
                    StudioTab.DESIGN_LANGUAGES -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                DesignLanguage.entries.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        pair.forEach { language ->
                                            val unlocked = AppearanceUnlockPolicy.isUnlocked(language, totalStars)
                                            val isApplied = committedDesign == language
                                            val isPreviewing = previewDesignOverride == language
                                            StudioDesignLanguageCard(
                                                language = language,
                                                unlocked = unlocked,
                                                isApplied = isApplied,
                                                isPreviewing = isPreviewing,
                                                earnedStars = totalStars,
                                                onClick = {
                                                    if (unlocked) {
                                                        previewDesignOverride = null
                                                        if (lastLockedPreviewItem is DesignLanguage) {
                                                            lastLockedPreviewItem = null
                                                        }
                                                        if (onSelectDesignLanguage(language.id)) {
                                                            haptics.stepSuccess()
                                                        }
                                                    } else {
                                                        haptics.controlTap()
                                                        previewDesignOverride = language
                                                        lastLockedPreviewItem = language
                                                    }
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    StudioTab.COLOR_PALETTES -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                ColorPalette.entries.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        pair.forEach { palette ->
                                            val unlocked = AppearanceUnlockPolicy.isUnlocked(palette, totalStars)
                                            val isApplied = committedPalette == palette
                                            val isPreviewing = previewPaletteOverride == palette
                                            StudioPaletteCard(
                                                palette = palette,
                                                unlocked = unlocked,
                                                isApplied = isApplied,
                                                isPreviewing = isPreviewing,
                                                earnedStars = totalStars,
                                                onClick = {
                                                    if (unlocked) {
                                                        previewPaletteOverride = null
                                                        if (lastLockedPreviewItem is ColorPalette) {
                                                            lastLockedPreviewItem = null
                                                        }
                                                        if (onSelectTheme(palette.id)) {
                                                            haptics.stepSuccess()
                                                        }
                                                    } else {
                                                        haptics.controlTap()
                                                        previewPaletteOverride = palette
                                                        lastLockedPreviewItem = palette
                                                    }
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    StudioTab.UI_FONTS -> {
                        items(UiFontFamily.entries.size) { idx ->
                            val font = UiFontFamily.entries[idx]
                            val unlocked = AppearanceUnlockPolicy.isUnlocked(font, totalStars)
                            val isApplied = committedUiFont == font
                            val isPreviewing = previewUiFontOverride == font
                            StudioUiFontRow(
                                font = font,
                                unlocked = unlocked,
                                isApplied = isApplied,
                                isPreviewing = isPreviewing,
                                earnedStars = totalStars,
                                onClick = {
                                    if (unlocked) {
                                        previewUiFontOverride = null
                                        if (lastLockedPreviewItem is UiFontFamily) {
                                            lastLockedPreviewItem = null
                                        }
                                        if (onSelectUiFont(font.id)) {
                                            haptics.stepSuccess()
                                        }
                                    } else {
                                        haptics.controlTap()
                                        previewUiFontOverride = font
                                        lastLockedPreviewItem = font
                                    }
                                }
                            )
                        }
                    }

                    StudioTab.CODE_FONTS -> {
                        items(CodeFontFamily.entries.size) { idx ->
                            val codeFont = CodeFontFamily.entries[idx]
                            val unlocked = AppearanceUnlockPolicy.isUnlocked(codeFont, totalStars)
                            val isApplied = committedCodeFont == codeFont
                            val isPreviewing = previewCodeFontOverride == codeFont
                            StudioCodeFontRow(
                                codeFont = codeFont,
                                unlocked = unlocked,
                                isApplied = isApplied,
                                isPreviewing = isPreviewing,
                                earnedStars = totalStars,
                                onClick = {
                                    if (unlocked) {
                                        previewCodeFontOverride = null
                                        if (lastLockedPreviewItem is CodeFontFamily) {
                                            lastLockedPreviewItem = null
                                        }
                                        if (onSelectCodeFont(codeFont.id)) {
                                            haptics.stepSuccess()
                                        }
                                    } else {
                                        haptics.controlTap()
                                        previewCodeFontOverride = codeFont
                                        lastLockedPreviewItem = codeFont
                                    }
                                }
                            )
                        }
                    }

                    StudioTab.COMFORT_LANGUAGE -> {
                        item {
                            LearnStepCard(modifier = Modifier.fillMaxWidth()) {
                                // Font Scale (0.85x · 1.0x · 1.15x · 1.25x)
                                Text(
                                    text = "حجم الخط",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FontSizeOption.entries.forEach { option ->
                                        LearnStepChip(
                                            label = option.labelAr,
                                            selected = learnerState.fontSizeId == option.id,
                                            onClick = { onSelectFontSize(option.id) },
                                            modifier = Modifier.testTag("studio_font_scale_${option.id}")
                                        )
                                    }
                                }

                                LearnStepDivider()

                                // Layout Density (Compact · Comfortable · Roomy)
                                Text(
                                    text = "كثافة المسافات والبطاقات",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LayoutDensityOption.entries.forEach { option ->
                                        LearnStepChip(
                                            label = option.labelAr,
                                            selected = learnerState.densityId == option.id,
                                            onClick = { onSelectDensity(option.id) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("studio_density_${option.id}")
                                        )
                                    }
                                }

                                LearnStepDivider()

                                // Language & RTL / LTR Direction
                                Text(
                                    text = "اللغة واتجاه الواجهة",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AppLanguageOption.entries.forEach { lang ->
                                        LearnStepChip(
                                            label = lang.labelAr,
                                            selected = learnerState.languageId == lang.id,
                                            onClick = { onSelectLanguage(lang.id) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("studio_lang_${lang.id}")
                                        )
                                    }
                                }

                                LearnStepDivider()

                                // Editor Layout Mode
                                Text(
                                    text = "تخطيط معمل الكود",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    EditorLayoutMode.entries.forEach { layout ->
                                        LearnStepChip(
                                            label = layout.labelAr,
                                            selected = learnerState.editorLayoutId == layout.id,
                                            onClick = { onSelectEditorLayout(layout.id) },
                                            modifier = Modifier.testTag("studio_editor_layout_${layout.id}")
                                        )
                                    }
                                }

                                LearnStepDivider()

                                // Haptics Toggle
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Vibration,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                        Column {
                                            Text(
                                                text = "التغذية اللمسية (Haptics)",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                text = "نبضات هادئة عند النقر واجتياز الخطوات",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = learnerState.hapticsEnabled,
                                        onCheckedChange = { enabled ->
                                            onToggleHaptics(enabled)
                                            if (enabled) haptics.stepSuccess()
                                        },
                                        modifier = Modifier.testTag("studio_haptics_switch")
                                    )
                                }

                                LearnStepDivider()

                                // Focus & Ambient Sound Quick Launcher
                                LearnStepButton(
                                    text = "أصوات التركيز والمؤقت الهادئ",
                                    onClick = onOpenFocusSheet,
                                    style = LearnStepButtonStyle.TONAL,
                                    leadingIcon = Icons.Filled.SelfImprovement,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("studio_open_focus_btn")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioDesignLanguageCard(
    language: DesignLanguage,
    unlocked: Boolean,
    isApplied: Boolean,
    isPreviewing: Boolean,
    earnedStars: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = StepLearnThemeTokens.colors
    val previewSpec = remember(language) { language.toSpec() }
    val codeFont = LocalCodeFontFamily.current
    val highlightBorder = when {
        isPreviewing -> extended.hint
        isApplied -> MaterialTheme.colorScheme.primary
        unlocked -> null
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    LearnStepSurface(
        spec = previewSpec,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
        borderColor = highlightBorder,
        accentBorder = isApplied || isPreviewing,
        onClick = onClick,
        modifier = modifier
            .alpha(if (unlocked || isPreviewing) 1f else 0.78f)
            .testTag("studio_design_card_${language.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(previewSpec.chipCornerRadius))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = when (language) {
                            DesignLanguage.MATERIAL_EXPRESSIVE -> "M3"
                            DesignLanguage.SWISS_EDITORIAL -> "0.5dp"
                            DesignLanguage.CYBER_BENTO -> "BENTO"
                            DesignLanguage.LIQUID_GLASS -> "GLASS"
                            DesignLanguage.NEO_BRUTALISM -> "4dp"
                            DesignLanguage.TACTILE_CLAY -> "CLAY"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = if (previewSpec.useMonospaceAccents) codeFont else MaterialTheme.typography.labelSmall.fontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                when {
                    isApplied -> Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    !unlocked -> Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = extended.hint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (previewSpec.useHairlineDividers) {
                LearnStepDivider(spec = previewSpec)
            }

            Text(
                text = language.labelAr,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = language.taglineAr,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            StarStatusLabel(
                requiredStars = language.requiredStars,
                earnedStars = earnedStars,
                unlocked = unlocked,
                isPreviewing = isPreviewing
            )
        }
    }
}

@Composable
private fun StudioPaletteCard(
    palette: ColorPalette,
    unlocked: Boolean,
    isApplied: Boolean,
    isPreviewing: Boolean,
    earnedStars: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = StepLearnThemeTokens.colors
    val borderColor = when {
        isPreviewing -> extended.hint
        isApplied -> MaterialTheme.colorScheme.primary
        unlocked -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    LearnStepSurface(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        borderColor = borderColor,
        accentBorder = isApplied || isPreviewing,
        onClick = onClick,
        modifier = modifier
            .alpha(if (unlocked || isPreviewing) 1f else 0.78f)
            .testTag("studio_palette_card_${palette.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.previewBg)
                    .border(1.dp, palette.previewSurface, RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(palette.previewSecondary)
                    )
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(palette.previewAccent)
                    )
                }

                when {
                    isApplied -> Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = palette.previewAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    !unlocked -> Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = palette.previewAccent.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = palette.labelAr,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            StarStatusLabel(
                requiredStars = palette.requiredStars,
                earnedStars = earnedStars,
                unlocked = unlocked,
                isPreviewing = isPreviewing
            )
        }
    }
}

@Composable
private fun StudioUiFontRow(
    font: UiFontFamily,
    unlocked: Boolean,
    isApplied: Boolean,
    isPreviewing: Boolean,
    earnedStars: Int,
    onClick: () -> Unit
) {
    val extended = StepLearnThemeTokens.colors
    val borderColor = when {
        isPreviewing -> extended.hint
        isApplied -> MaterialTheme.colorScheme.primary
        else -> null
    }

    LearnStepSurface(
        containerColor = MaterialTheme.colorScheme.surface,
        borderColor = borderColor,
        accentBorder = isApplied || isPreviewing,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (unlocked || isPreviewing) 1f else 0.80f)
            .testTag("studio_ui_font_${font.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = font.labelAr,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = font.resolveFontFamily()
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "خطوة هادئة نحو إتقان البرمجة · ${font.descriptionAr}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = font.resolveFontFamily()
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                StarStatusLabel(
                    requiredStars = font.requiredStars,
                    earnedStars = earnedStars,
                    unlocked = unlocked,
                    isPreviewing = isPreviewing
                )
            }

            when {
                isApplied -> Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                !unlocked -> Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = extended.hint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun StudioCodeFontRow(
    codeFont: CodeFontFamily,
    unlocked: Boolean,
    isApplied: Boolean,
    isPreviewing: Boolean,
    earnedStars: Int,
    onClick: () -> Unit
) {
    val extended = StepLearnThemeTokens.colors
    val borderColor = when {
        isPreviewing -> extended.hint
        isApplied -> MaterialTheme.colorScheme.primary
        else -> null
    }

    LearnStepSurface(
        containerColor = MaterialTheme.colorScheme.surface,
        borderColor = borderColor,
        accentBorder = isApplied || isPreviewing,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (unlocked || isPreviewing) 1f else 0.80f)
            .testTag("studio_code_font_${codeFont.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = codeFont.labelEn,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = codeFont.resolveFontFamily(),
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = codeFont.descriptionAr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                when {
                    isApplied -> Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    !unlocked -> Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = extended.hint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Strict LTR specimen rendered in this specific code font
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = extended.codeSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "val step = (a != 0) -> println(\"LearnStep\")",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = codeFont.resolveFontFamily()
                        ),
                        color = extended.codeAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            StarStatusLabel(
                requiredStars = codeFont.requiredStars,
                earnedStars = earnedStars,
                unlocked = unlocked,
                isPreviewing = isPreviewing
            )
        }
    }
}

@Composable
private fun StarStatusLabel(
    requiredStars: Int,
    earnedStars: Int,
    unlocked: Boolean,
    isPreviewing: Boolean
) {
    val extended = StepLearnThemeTokens.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            tint = if (unlocked) extended.success else extended.hint,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = when {
                isPreviewing && !unlocked -> "معاينة مؤقتة ($earnedStars / $requiredStars نجمة)"
                requiredStars == 0 -> "مفتوح مجانًا"
                unlocked -> "مفتوح ($requiredStars نجمة)"
                else -> "$earnedStars / $requiredStars نجمة · اضغط للمعاينة"
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (unlocked) extended.success else extended.hint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
