package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.DailyFiveMinutePlan
import com.example.model.LearnerState
import com.example.model.TrackId
import com.example.ui.DailyChallengeUiState
import com.example.ui.FocusSessionUiState
import com.example.ui.NextStepHeroUiState
import com.example.ui.components.LearnStepButton
import com.example.ui.components.LearnStepButtonStyle
import com.example.ui.components.LearnStepCard
import com.example.ui.components.LearnStepSurface
import com.example.ui.components.MixedBidiText
import com.example.ui.theme.LocalAppHaptics
import com.example.ui.theme.LocalCodeFontFamily
import com.example.ui.theme.LocalDesignLanguageSpec
import com.example.ui.theme.StepLearnThemeTokens

@Composable
fun HomeScreen(
    learnerState: LearnerState,
    nextStepHero: NextStepHeroUiState,
    dailyChallenge: DailyChallengeUiState,
    focusState: FocusSessionUiState,
    dailyPlan: DailyFiveMinutePlan = DailyFiveMinutePlan(),
    microDrillBonusStars: Int = 0,
    onContinueNextStep: () -> Unit,
    onStartDailyChallenge: (TrackId, String) -> Unit,
    onOpenMicroDrills: (TrackId?) -> Unit = {},
    onSelectTrack: (TrackId) -> Unit,
    onOpenProfileSheet: () -> Unit,
    onOpenStarsSheet: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenFocusSheet: () -> Unit,
    onOpenCoachStatusSheet: () -> Unit,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalAppHaptics.current
    val designSpec = LocalDesignLanguageSpec.current
    val totalStars = learnerState.earnedStars + microDrillBonusStars
    val trackRows = TrackId.entries.chunked(2)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy((16f * designSpec.contentPaddingScale).dp)
        ) {
            // 1. Mobile-First Adaptive Top Bar
            item {
                HomeTopBar(
                    learnerName = learnerState.learnerName,
                    earnedStars = totalStars,
                    isArabic = learnerState.languageId == "ar",
                    onOpenProfileSheet = {
                        haptics.navigationTick()
                        onOpenProfileSheet()
                    },
                    onOpenStarsSheet = {
                        haptics.navigationTick()
                        onOpenStarsSheet()
                    },
                    onToggleLanguage = {
                        haptics.navigationTick()
                        onToggleLanguage()
                    },
                    onOpenSettings = {
                        haptics.navigationTick()
                        onOpenSettings()
                    }
                )
            }

            // 2. Hero Card: "استكمل خطوتك التالية"
            item {
                NextStepHeroCard(
                    hero = nextStepHero,
                    onContinue = {
                        haptics.stepSuccess()
                        onContinueNextStep()
                    }
                )
            }

            // 3. Daily Quick Challenge Card (1-5 min)
            item {
                DailyChallengeCard(
                    challenge = dailyChallenge,
                    onStart = {
                        haptics.navigationTick()
                        onStartDailyChallenge(dailyChallenge.trackId, dailyChallenge.lessonId)
                    }
                )
            }

            // 4. FSRS Daily 5-Minute Adaptive Plan + 60s Micro-Drills + Live Local AI Status
            item {
                FsrsDailyFiveMinutePlanCard(
                    plan = dailyPlan,
                    onRunPlanAction = {
                        haptics.navigationTick()
                        val action = dailyPlan.primaryAction
                        if (action.isMicroDrillRecommended) {
                            onOpenMicroDrills(action.trackId)
                        } else if (!action.lessonId.isNullOrBlank()) {
                            onStartDailyChallenge(action.trackId, action.lessonId)
                        } else {
                            onContinueNextStep()
                        }
                    },
                    onOpenMicroDrills = {
                        haptics.controlTap()
                        onOpenMicroDrills(dailyPlan.primaryAction.trackId)
                    },
                    onOpenCoachStatus = {
                        haptics.navigationTick()
                        onOpenCoachStatusSheet()
                    }
                )
            }

            // 5. Quick 2-Column Grid of All 6 Tracks with Progress Percentages
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "المسارات الستة",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "614 درسًا تفاعليًا",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        trackRows.forEach { rowTracks ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowTracks.forEach { track ->
                                    val prefix = if (track == TrackId.ANGULAR) "ng-" else "${track.id}-"
                                    val done = learnerState.completedLessonIds.count { it.startsWith(prefix) }
                                    val percent = ((done * 100f) / track.defaultLessonCount.coerceAtLeast(1))
                                        .toInt()
                                        .coerceIn(0, 100)
                                    QuickTrackGridCard(
                                        track = track,
                                        percent = percent,
                                        doneCount = done,
                                        onClick = {
                                            haptics.navigationTick()
                                            onSelectTrack(track)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Focus & Ambient Sound Quick Trigger Card
            item {
                FocusShortcutCard(
                    focusState = focusState,
                    onOpenFocusSheet = {
                        haptics.navigationTick()
                        onOpenFocusSheet()
                    }
                )
            }
        }
    }
}

@Composable
private fun HomeTopBar(
    learnerName: String,
    earnedStars: Int,
    isArabic: Boolean,
    onOpenProfileSheet: () -> Unit,
    onOpenStarsSheet: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val extended = StepLearnThemeTokens.colors
    val designSpec = LocalDesignLanguageSpec.current
    val codeFont = LocalCodeFontFamily.current

    val glowTransition = rememberInfiniteTransition(label = "stars_badge_glow")
    val glowAlpha by glowTransition.animateFloat(
        initialValue = 0.38f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "stars_glow_alpha"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Profile Selector Pill -> opens ProfileSyncSheet
        LearnStepSurface(
            cornerRadius = designSpec.chipCornerRadius,
            containerColor = MaterialTheme.colorScheme.surface,
            onClick = onOpenProfileSheet,
            modifier = Modifier.testTag("home_profile_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = learnerName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 96.dp)
                )
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "تبديل المتعلّم",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Right cluster: Glowing Stars Badge + Quick Language Toggle + Settings Button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Glowing Clickable Stars Badge -> opens StarMilestonesSheet
            LearnStepSurface(
                cornerRadius = designSpec.chipCornerRadius,
                containerColor = extended.hintContainer,
                borderColor = extended.hint.copy(alpha = glowAlpha),
                accentBorder = true,
                onClick = onOpenStarsSheet,
                modifier = Modifier.testTag("home_stars_counter")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "إنجازاتك والنجوم المكتسبة",
                        tint = extended.hint,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$earnedStars",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = codeFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = extended.hint
                    )
                }
            }

            // Quick Language Toggle (عربي / EN)
            LearnStepSurface(
                cornerRadius = designSpec.buttonCornerRadius,
                containerColor = MaterialTheme.colorScheme.surface,
                onClick = onToggleLanguage,
                modifier = Modifier.testTag("home_lang_toggle")
            ) {
                Text(
                    text = if (isArabic) "EN" else "عربي",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp)
                )
            }

            // Settings Button -> navigates to Settings / Profile
            LearnStepSurface(
                cornerRadius = designSpec.buttonCornerRadius,
                containerColor = MaterialTheme.colorScheme.surface,
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("home_settings_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "الإعدادات واستوديو المظهر",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .size(21.dp)
                        .align(Alignment.Center)
                )
            }
        }
    }
}

@Composable
private fun NextStepHeroCard(
    hero: NextStepHeroUiState,
    onContinue: () -> Unit
) {
    val extended = StepLearnThemeTokens.colors
    val designSpec = LocalDesignLanguageSpec.current
    val codeFont = LocalCodeFontFamily.current
    val progress = (hero.completedStepsInLesson.toFloat() / hero.totalStepsInLesson.coerceAtLeast(1))
        .coerceIn(0f, 1f)

    val heroGradient = if (extended.isLight) {
        Brush.linearGradient(
            colors = listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.96f),
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.92f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                extended.surfaceLow,
                extended.surfaceMid,
                extended.surfaceHigh
            )
        )
    }

    val heroTitleColor = if (extended.isLight) MaterialTheme.colorScheme.onPrimary else Color(0xFFF3FAF5)
    val heroSubColor = if (extended.isLight) {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
    } else {
        Color(0xFFB4CABD)
    }
    val progressTint = if (extended.isLight) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary

    LearnStepSurface(
        spec = designSpec,
        cornerRadius = designSpec.cardCornerRadius,
        containerColor = MaterialTheme.colorScheme.surface,
        borderColor = hero.trackId.accentColor.copy(alpha = 0.55f),
        accentBorder = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_hero_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroGradient)
                .padding((18f * designSpec.contentPaddingScale).dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(designSpec.chipCornerRadius),
                    color = Color.Black.copy(alpha = if (extended.isLight) 0.18f else 0.30f),
                    border = BorderStroke(1.dp, hero.trackId.accentColor.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = trackIcon(hero.trackId),
                            contentDescription = null,
                            tint = if (extended.isLight) MaterialTheme.colorScheme.onPrimary else hero.trackId.accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "استكمل خطوتك التالية · ${hero.trackId.titleAr}",
                            style = MaterialTheme.typography.labelMedium,
                            color = heroTitleColor
                        )
                    }
                }

                Text(
                    text = "${hero.completedStepsInLesson}/${hero.totalStepsInLesson}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = codeFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = progressTint
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = hero.lessonTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = heroTitleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                MixedBidiText(
                    text = hero.stepTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = heroSubColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            LinearProgressIndicator(
                progress = { progress.coerceAtLeast(0.06f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = progressTint,
                trackColor = Color.White.copy(alpha = 0.24f)
            )

            LearnStepButton(
                text = if (hero.hasStartedBefore) "استكمل الآن" else "ابدأ الآن",
                leadingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                style = if (extended.isLight) LearnStepButtonStyle.TONAL else LearnStepButtonStyle.PRIMARY,
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("home_primary_cta")
            )
        }
    }
}

@Composable
private fun DailyChallengeCard(
    challenge: DailyChallengeUiState,
    onStart: () -> Unit
) {
    val extended = StepLearnThemeTokens.colors
    val designSpec = LocalDesignLanguageSpec.current
    val codeFont = LocalCodeFontFamily.current

    LearnStepCard(
        onClick = onStart,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_daily_challenge_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = extended.hint,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "تحدي اليوم السريع (1–5 دقائق)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Surface(
                shape = RoundedCornerShape(designSpec.chipCornerRadius),
                color = if (challenge.isCompletedToday) extended.successContainer else extended.hintContainer
            ) {
                Text(
                    text = if (challenge.isCompletedToday) "مكتمل" else "+${challenge.rewardStars} نجوم",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (challenge.isCompletedToday) extended.success else extended.hint,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Text(
            text = challenge.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        MixedBidiText(
            text = challenge.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(designSpec.buttonCornerRadius.coerceAtMost(8.dp)),
                    color = challenge.trackId.accentColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = challenge.trackId.shortCode,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = codeFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = challenge.trackId.accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "${challenge.estimatedMinutes} دقائق",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "ابدأ التحدي",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickTrackGridCard(
    track: TrackId,
    percent: Int,
    doneCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val designSpec = LocalDesignLanguageSpec.current
    val codeFont = LocalCodeFontFamily.current

    LearnStepCard(
        onClick = onClick,
        contentPadding = PaddingValues(13.dp),
        modifier = modifier.testTag("track_card_${track.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(designSpec.buttonCornerRadius.coerceAtMost(10.dp)))
                    .background(track.accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = trackIcon(track),
                    contentDescription = null,
                    tint = track.accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(designSpec.chipCornerRadius),
                color = track.accentColor.copy(alpha = 0.16f)
            ) {
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = codeFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = track.accentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = track.titleAr,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$doneCount / ${track.defaultLessonCount} درس",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = if (designSpec.useMonospaceAccents) codeFont else MaterialTheme.typography.labelSmall.fontFamily
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LinearProgressIndicator(
            progress = { (percent / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = track.accentColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun FocusShortcutCard(
    focusState: FocusSessionUiState,
    onOpenFocusSheet: () -> Unit
) {
    val designSpec = LocalDesignLanguageSpec.current

    LearnStepCard(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        onClick = onOpenFocusSheet,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_focus_shortcut")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(designSpec.buttonCornerRadius.coerceAtMost(12.dp)))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (focusState.isRunning) Icons.Filled.Timer else Icons.Filled.SelfImprovement,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = if (focusState.isRunning) {
                            "جلسة تركيز نشطة · ${focusState.formattedTime}"
                        } else {
                            "مؤقت التركيز وأصوات الخلفية"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (focusState.activeSounds.isEmpty()) {
                            "5 أو 12 دقيقة + 5 أصوات تركيز هادئة"
                        } else {
                            "الأصوات النشطة: ${focusState.activeSounds.joinToString(" · ") { it.labelAr }}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun FsrsDailyFiveMinutePlanCard(
    plan: DailyFiveMinutePlan,
    onRunPlanAction: () -> Unit,
    onOpenMicroDrills: () -> Unit,
    onOpenCoachStatus: () -> Unit
) {
    val extended = StepLearnThemeTokens.colors
    val designSpec = LocalDesignLanguageSpec.current

    LearnStepCard(
        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_fsrs_plan_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.Psychology,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = plan.headlineAr,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Local AI Live Status Pill (preserves quick access to LocalCoachStatusSheet)
                LearnStepSurface(
                    cornerRadius = designSpec.chipCornerRadius,
                    containerColor = extended.successContainer,
                    borderColor = extended.success.copy(alpha = 0.45f),
                    onClick = onOpenCoachStatus,
                    modifier = Modifier.testTag("home_coach_status_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(extended.success)
                        )
                        Text(
                            text = plan.tier.labelAr,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = extended.success
                        )
                    }
                }
            }
        }

        Text(
            text = plan.primaryAction.titleAr,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        MixedBidiText(
            text = plan.primaryAction.reasonAr,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LearnStepButton(
                text = "نفّذ خطة الـ 5 دقائق",
                onClick = onRunPlanAction,
                style = LearnStepButtonStyle.PRIMARY,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("fsrs_plan_start_btn")
            )

            LearnStepSurface(
                cornerRadius = designSpec.buttonCornerRadius,
                containerColor = extended.hintContainer,
                borderColor = extended.hint.copy(alpha = 0.55f),
                onClick = onOpenMicroDrills,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("home_micro_drills_btn")
            ) {
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = "تحدي 60 ثانية",
                        tint = extended.hint,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "60 ثانية",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = extended.hint
                    )
                }
            }
        }
    }
}

fun trackIcon(track: TrackId): ImageVector = when (track) {
    TrackId.HTML -> Icons.Filled.Code
    TrackId.CSS -> Icons.Outlined.Layers
    TrackId.JS -> Icons.Filled.Terminal
    TrackId.ANGULAR -> Icons.Filled.School
    TrackId.CSHARP -> Icons.Filled.CheckCircle
    TrackId.DATABASE -> Icons.Filled.Storage
}
