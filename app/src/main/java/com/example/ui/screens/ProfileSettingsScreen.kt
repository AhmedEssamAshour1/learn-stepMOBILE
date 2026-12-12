package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.LocalModelSpec
import com.example.data.local.LocalStreakSnapshot
import com.example.model.AppLanguageOption
import com.example.model.EditorLayoutMode
import com.example.model.FontSizeOption
import com.example.model.LearnerState
import com.example.model.TrackId
import com.example.ui.LocalAiUiState
import com.example.ui.components.LearnStepButton
import com.example.ui.components.LearnStepButtonStyle
import com.example.ui.components.LearnStepCard
import com.example.ui.components.LearnStepChip
import com.example.ui.components.LearnStepDivider
import com.example.ui.components.LearnStepSurface
import com.example.ui.components.LocalModelManagerCard
import com.example.ui.components.MixedBidiText
import com.example.ui.theme.AppFontOption
import com.example.ui.theme.AppearanceUnlockPolicy
import com.example.ui.theme.CodeFontFamily
import com.example.ui.theme.ColorPalette
import com.example.ui.theme.DesignLanguage
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LayoutDensityOption
import com.example.ui.theme.LocalAppHaptics
import com.example.ui.theme.StepLearnThemeTokens

@Composable
fun ProfileSettingsScreen(
    learnerState: LearnerState,
    totalStars: Int = learnerState.earnedStars,
    localAiState: LocalAiUiState = LocalAiUiState(),
    trackCompletionCounts: Map<TrackId, Int> = emptyMap(),
    streakSnapshot: LocalStreakSnapshot = LocalStreakSnapshot(),
    onSwitchProfile: (String) -> Unit,
    onSelectTheme: (String) -> Boolean,
    onSelectDesignLanguage: (String) -> Boolean = { false },
    onSelectFontFamily: (String) -> Boolean,
    onSelectFontSize: (String) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectEditorLayout: (String) -> Unit,
    onResetProgress: () -> Unit,
    onOpenAppearanceStudio: () -> Unit = {},
    onOpenFocusSheet: () -> Unit = {},
    onOpenProfileSyncSheet: () -> Unit = {},
    onRefreshDeviceAiProfile: () -> Unit = {},
    onToggleLocalAiWifiOnly: (Boolean) -> Unit = {},
    onDownloadLocalModel: (LocalModelSpec) -> Unit = {},
    onPauseLocalModel: (LocalModelSpec) -> Unit = {},
    onActivateLocalModel: (LocalModelSpec) -> Unit = {},
    onUnloadLocalModel: () -> Unit = {},
    onDeleteLocalModel: (LocalModelSpec) -> Unit = {},
    onShareAchievementCard: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptics = LocalAppHaptics.current
    val extended = StepLearnThemeTokens.colors
    var showAddProfileDialog by remember { mutableStateOf(false) }
    var newProfileName by remember { mutableStateOf("") }
    var showResetConfirm by remember { mutableStateOf(false) }
    var lockedAppearanceNotice by remember { mutableStateOf<String?>(null) }
    val nextMilestone = remember(totalStars) { AppearanceUnlockPolicy.nextMilestone(totalStars) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "ملف المتعلّم والتخصيص",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "افتح سمات جديدة بإنجاز الخطوات والدروس",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = extended.hintContainer,
                        border = BorderStroke(1.dp, extended.hint.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("earned_stars_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = extended.hint,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "$totalStars نجمة",
                                style = MaterialTheme.typography.labelLarge,
                                color = extended.hint
                            )
                        }
                    }
                }
            }

            if (nextMilestone != null) {
                item {
                    val remaining = AppearanceUnlockPolicy.starsRemaining(nextMilestone, totalStars)
                    LearnStepSurface(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        borderColor = extended.hint.copy(alpha = 0.35f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("next_appearance_milestone_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = extended.hint,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "المظهر القادم: «${nextMilestone.labelAr}» (${nextMilestone.category.labelAr}) — متبقي $remaining نجمة فقط",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Live Appearance Studio Hero Launcher
            item {
                val activeDesign = DesignLanguage.fromId(learnerState.designLanguageId)
                val activePalette = ColorPalette.fromId(learnerState.themeModeId)
                val activeUiFont = AppFontOption.fromId(learnerState.fontFamilyId)
                val activeCodeFont = CodeFontFamily.fromId(learnerState.codeFontFamilyId)
                val activeDensity = LayoutDensityOption.fromId(learnerState.densityId)

                LearnStepCard(
                    accentBorder = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("appearance_studio_launch_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "استوديو المظهر الحي",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "6 لغات تصميم · 7 ألوان · 15 خطًا · جرّب قبل الفتح",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "${activeDesign.labelAr} · ${activePalette.labelAr} · ${activeUiFont.labelAr} · ${activeCodeFont.labelEn} · ${activeDensity.labelAr}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    LearnStepButton(
                        text = "افتح استوديو المظهر والمعاينة الحية",
                        onClick = onOpenAppearanceStudio,
                        style = LearnStepButtonStyle.PRIMARY,
                        leadingIcon = Icons.Filled.Palette,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_appearance_studio_btn")
                    )
                }
            }

            // Quick Bottom Sheets Row (Focus & Sound + Profile & Backup Sync)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LearnStepSurface(
                        onClick = {
                            haptics.controlTap()
                            onOpenFocusSheet()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_open_focus_sheet_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SelfImprovement,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "مؤقت التركيز",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "5 / 12 د + 5 أصوات",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    LearnStepSurface(
                        onClick = {
                            haptics.controlTap()
                            onOpenProfileSyncSheet()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_open_sync_sheet_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudSync,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "الملفات والنسخ",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "تصدير واستعادة محلية",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Share Achievement Card PNG via native Android Share Sheet
            item {
                LearnStepButton(
                    text = "مشاركة بطاقة إنجازي (PNG)",
                    onClick = onShareAchievementCard,
                    style = LearnStepButtonStyle.OUTLINED,
                    leadingIcon = Icons.Filled.Share,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_share_achievement_btn")
                )
            }

            // Local AI & LiteRT-LM Model Manager (Part 5)
            item {
                LocalModelManagerCard(
                    aiState = localAiState,
                    onRefreshDeviceProfile = onRefreshDeviceAiProfile,
                    onToggleWifiOnly = onToggleLocalAiWifiOnly,
                    onDownloadOrResume = onDownloadLocalModel,
                    onPauseDownload = onPauseLocalModel,
                    onActivateModel = onActivateLocalModel,
                    onUnloadToTier0 = onUnloadLocalModel,
                    onDeleteModel = onDeleteLocalModel
                )
            }

            // Learner Profiles Card
            item {
                LearnStepCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "ملفات المتعلّمين",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        TextButton(
                            onClick = {
                                haptics.controlTap()
                                showAddProfileDialog = true
                            },
                            modifier = Modifier.testTag("add_profile_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ملف جديد")
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        learnerState.availableProfiles.forEach { profile ->
                            LearnStepChip(
                                label = profile,
                                selected = profile == learnerState.learnerName,
                                onClick = { onSwitchProfile(profile) },
                                modifier = Modifier.testTag("profile_chip_$profile")
                            )
                        }
                    }
                }
            }

            // 6 Star-Unlockable Design Languages Gallery
            item {
                LearnStepCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Layers,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "لغات التصميم (6 أنماط بصرية)",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "تُغيّر الحواف، الحدود، الظلال الصلبة أو الناعمة، وتأثير الزجاج عبر كامل التطبيق",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (lockedAppearanceNotice != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = extended.hintContainer,
                            border = BorderStroke(1.dp, extended.hint.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = lockedAppearanceNotice!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.hint,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DesignLanguage.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { language ->
                                    val unlocked = AppearanceUnlockPolicy.isUnlocked(language, totalStars)
                                    val isSelected = learnerState.designLanguageId == language.id
                                    DesignLanguagePreviewCard(
                                        language = language,
                                        unlocked = unlocked,
                                        isSelected = isSelected,
                                        earnedStars = totalStars,
                                        onClick = {
                                            if (unlocked) {
                                                lockedAppearanceNotice = null
                                                if (onSelectDesignLanguage(language.id)) {
                                                    haptics.stepSuccess()
                                                }
                                            } else {
                                                haptics.educationalError()
                                                val remaining = AppearanceUnlockPolicy.starsRemaining(language, totalStars)
                                                lockedAppearanceNotice = "تحتاج $remaining نجمة إضافية لفتح لغة التصميم «${language.labelAr}» (المطلوب ${language.requiredStars} نجمة)."
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // 7 Star-Unlockable Color Palettes Gallery (including Material You Dynamic Android)
            item {
                LearnStepCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Column {
                            Text(
                                text = "لوحات الألوان (7 سمات)",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "كل خطوة مكتملة تمنحك نجمة، وكل درس مكتمل يمنحك نجمتين إضافيتين",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ColorPalette.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { mode ->
                                    val unlocked = AppearanceUnlockPolicy.isUnlocked(mode, totalStars)
                                    val isSelected = learnerState.themeModeId == mode.id
                                    ThemeSwatchCard(
                                        mode = mode,
                                        unlocked = unlocked,
                                        isSelected = isSelected,
                                        earnedStars = totalStars,
                                        onClick = {
                                            if (unlocked) {
                                                lockedAppearanceNotice = null
                                                if (onSelectTheme(mode.id)) {
                                                    haptics.stepSuccess()
                                                }
                                            } else {
                                                haptics.educationalError()
                                                val remaining = AppearanceUnlockPolicy.starsRemaining(mode, totalStars)
                                                lockedAppearanceNotice = "تحتاج $remaining نجمة إضافية لفتح سمة «${mode.labelAr}» (المطلوب ${mode.requiredStars} نجمة)."
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Typography, Language & Tactile Preferences
            item {
                LearnStepCard(modifier = Modifier.fillMaxWidth()) {
                    // Font Family
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TextFields,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "خط الواجهة والقراءة",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        MixedBidiText(
                            text = "تظل جميع الأكواد والسطر البرمجي بخط `JetBrains Mono` وباتجاه `LTR` تلقائيًا.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppFontOption.entries.forEach { option ->
                                val unlocked = AppearanceUnlockPolicy.isUnlocked(option, totalStars)
                                LearnStepChip(
                                    label = if (unlocked) option.labelAr else "${option.labelAr} (${option.requiredStars} نجمة)",
                                    selected = learnerState.fontFamilyId == option.id,
                                    onClick = {
                                        if (unlocked) {
                                            lockedAppearanceNotice = null
                                            if (onSelectFontFamily(option.id)) {
                                                haptics.stepSuccess()
                                            }
                                        } else {
                                            haptics.controlTap()
                                            onOpenAppearanceStudio()
                                        }
                                    },
                                    modifier = Modifier.testTag("font_family_chip_${option.id}")
                                )
                            }
                        }
                    }

                    LearnStepDivider()

                    // Font Scale
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "حجم الخط",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FontSizeOption.entries.forEach { option ->
                                LearnStepChip(
                                    label = option.labelAr,
                                    selected = learnerState.fontSizeId == option.id,
                                    onClick = { onSelectFontSize(option.id) },
                                    modifier = Modifier.testTag("font_chip_${option.id}")
                                )
                            }
                        }
                    }

                    LearnStepDivider()

                    // Language & Direction
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "اتجاه الواجهة واللغة",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguageOption.entries.forEach { lang ->
                                LearnStepChip(
                                    label = lang.labelAr,
                                    selected = learnerState.languageId == lang.id,
                                    onClick = { onSelectLanguage(lang.id) },
                                    modifier = Modifier.testTag("lang_chip_${lang.id}")
                                )
                            }
                        }
                    }

                    LearnStepDivider()

                    // Workbench Layout
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "تخطيط المعمل الافتراضي",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EditorLayoutMode.entries.forEach { layout ->
                                LearnStepChip(
                                    label = layout.labelAr,
                                    selected = learnerState.editorLayoutId == layout.id,
                                    onClick = { onSelectEditorLayout(layout.id) },
                                    modifier = Modifier.testTag("layout_chip_${layout.id}")
                                )
                            }
                        }
                    }

                    LearnStepDivider()

                    // Haptics Switch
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
                                    text = "نبضات هادئة عند التنقل واجتياز الخطوات",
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
                            modifier = Modifier.testTag("haptics_toggle_switch")
                        )
                    }
                }
            }

            // Per-Track Progress Summary
            item {
                LearnStepCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "تقدّمك حسب المسار",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "السلسلة: ${streakSnapshot.currentStreakDays} يوم · الأطول: ${streakSnapshot.longestStreakDays}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    TrackId.entries.forEach { track ->
                        val done = trackCompletionCounts[track] ?: run {
                            val prefix = if (track == TrackId.ANGULAR) "ng-" else "${track.id}-"
                            learnerState.completedLessonIds.count { it.startsWith(prefix) }
                        }
                        val ratio = (done.toFloat() / track.defaultLessonCount.coerceAtLeast(1))
                            .coerceIn(0f, 1f)

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = track.titleAr,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "$done / ${track.defaultLessonCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = track.accentColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }

            // Local Data Reset
            item {
                OutlinedButton(
                    onClick = {
                        haptics.controlTap()
                        showResetConfirm = true
                    },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = extended.educationalError
                    ),
                    border = BorderStroke(1.dp, extended.educationalError.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reset_progress_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("إعادة تعيين تقدّم الملف الحالي")
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showAddProfileDialog) {
        AlertDialog(
            onDismissRequest = { showAddProfileDialog = false },
            title = { Text("إنشاء ملف متعلّم جديد") },
            text = {
                OutlinedTextField(
                    value = newProfileName,
                    onValueChange = { newProfileName = it },
                    label = { Text("اسم المتعلّم") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_profile_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newProfileName.isNotBlank()) {
                            haptics.stepSuccess()
                            onSwitchProfile(newProfileName)
                            newProfileName = ""
                            showAddProfileDialog = false
                        }
                    }
                ) {
                    Text("حفظ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddProfileDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("تأكيد إعادة التعيين") },
            text = {
                Text("سيتم مسح الدروس المكتملة والنجوم والمسودات المحفوظة للملف «${learnerState.learnerName}» فقط.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.educationalError()
                        onResetProgress()
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.educationalError,
                        contentColor = extended.onEducationalError
                    )
                ) {
                    Text("نعم، امسح التقدّم")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun DesignLanguagePreviewCard(
    language: DesignLanguage,
    unlocked: Boolean,
    isSelected: Boolean,
    earnedStars: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = StepLearnThemeTokens.colors
    val previewSpec = remember(language) { language.toSpec() }
    val borderColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        unlocked -> null
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    LearnStepSurface(
        spec = previewSpec,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
        borderColor = borderColor,
        accentBorder = isSelected,
        onClick = onClick,
        modifier = modifier
            .alpha(if (unlocked) 1f else 0.72f)
            .testTag("design_language_card_${language.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            fontFamily = if (previewSpec.useMonospaceAccents) {
                                JetBrainsMonoFontFamily
                            } else {
                                MaterialTheme.typography.labelSmall.fontFamily
                            },
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                when {
                    isSelected -> Icon(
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
                color = MaterialTheme.colorScheme.onSurface,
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

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = if (unlocked) extended.success else extended.hint,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = when {
                        language.requiredStars == 0 -> "مفتوح مجانًا"
                        unlocked -> "مفتوح (${language.requiredStars} نجمة)"
                        else -> "$earnedStars / ${language.requiredStars} نجمة"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (unlocked) extended.success else extended.hint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ThemeSwatchCard(
    mode: ColorPalette,
    unlocked: Boolean,
    isSelected: Boolean,
    earnedStars: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = StepLearnThemeTokens.colors
    val borderColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        unlocked -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    LearnStepSurface(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        borderColor = borderColor,
        accentBorder = isSelected,
        onClick = onClick,
        modifier = modifier
            .alpha(if (unlocked) 1f else 0.72f)
            .testTag("theme_chip_${mode.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Miniature Theme Palette Preview Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(mode.previewBg)
                    .border(1.dp, mode.previewSurface, RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(mode.previewSecondary)
                    )
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(mode.previewAccent)
                    )
                }

                when {
                    isSelected -> Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = mode.previewAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    !unlocked -> Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = mode.previewAccent.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = mode.labelAr,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = if (unlocked) extended.success else extended.hint,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = when {
                        mode.requiredStars == 0 -> "مفتوح مجانًا"
                        unlocked -> "مفتوح (${mode.requiredStars} نجمة)"
                        else -> "$earnedStars / ${mode.requiredStars} نجمة"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (unlocked) extended.success else extended.hint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
