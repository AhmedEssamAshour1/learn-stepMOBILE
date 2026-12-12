package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.TutorQuickAction
import com.example.ui.components.FocusSoundSheet
import com.example.ui.components.LearnStepBottomBar
import com.example.ui.components.LearnStepButton
import com.example.ui.components.LearnStepSurface
import com.example.ui.components.ProfileSyncSheet
import com.example.ui.components.StarMilestonesSheet
import com.example.ui.components.learnStepNavItems
import com.example.ui.screens.AppearanceStudioScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MicroDrillsScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.TracksRoadmapScreen
import com.example.ui.screens.WorkbenchScreen
import com.example.ui.theme.LocalAppHaptics
import com.example.ui.theme.StepLearnThemeTokens
import kotlinx.coroutines.delay

object StepLearnRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_TRACKS = "tracks"
    const val ROUTE_WORKBENCH = "workbench"
    const val ROUTE_PRACTICE = "practice"
    const val ROUTE_PROFILE = "profile"
    const val ROUTE_MICRO_DRILLS = "micro_drills"
    const val ROUTE_APPEARANCE_STUDIO = "appearance_studio"
}

@Composable
fun MainScaffold(viewModel: StepLearnViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: StepLearnRoutes.ROUTE_HOME
    val haptics = LocalAppHaptics.current

    val learnerState by viewModel.learnerState.collectAsStateWithLifecycle()
    val weeklyCoachState by viewModel.weeklyCoachState.collectAsStateWithLifecycle()
    val dailyFiveMinutePlan by viewModel.dailyFiveMinutePlan.collectAsStateWithLifecycle()
    val microDrillQuestions by viewModel.microDrillQuestions.collectAsStateWithLifecycle()
    val selectedTrack by viewModel.selectedTrack.collectAsStateWithLifecycle()
    val trackUiState by viewModel.trackUiState.collectAsStateWithLifecycle()
    val workbenchState by viewModel.workbenchState.collectAsStateWithLifecycle()
    val nextStepHero by viewModel.nextStepHero.collectAsStateWithLifecycle()
    val dailyChallenge by viewModel.dailyChallenge.collectAsStateWithLifecycle()
    val focusState by viewModel.focusState.collectAsStateWithLifecycle()
    val practiceLessons by viewModel.practiceLessons.collectAsStateWithLifecycle()
    val localAiState by viewModel.localAiState.collectAsStateWithLifecycle()
    val trackCompletionCounts by viewModel.trackCompletionCounts.collectAsStateWithLifecycle()
    val streakSnapshot by viewModel.streakSnapshot.collectAsStateWithLifecycle()
    val deepLinkEvent by viewModel.deepLinkToWorkbenchEvent.collectAsStateWithLifecycle()
    val unlockCelebrationMessage by viewModel.unlockCelebrationMessage.collectAsStateWithLifecycle()
    val totalStars = learnerState.earnedStars + weeklyCoachState.microDrillBonusStars

    var showFocusSheet by rememberSaveable { mutableStateOf(false) }
    var showProfileSheet by rememberSaveable { mutableStateOf(false) }
    var showCoachStatusSheet by rememberSaveable { mutableStateOf(false) }
    var showStarsSheet by rememberSaveable { mutableStateOf(false) }

    fun navigateTopLevel(route: String) {
        if (route != currentRoute) {
            haptics.navigationTick()
        }
        if (route == StepLearnRoutes.ROUTE_WORKBENCH && workbenchState.lesson == null) {
            viewModel.openResumeOrFirstLesson()
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openMicroDrills(focusTrack: com.example.model.TrackId? = null) {
        viewModel.prepareMicroDrills(focusTrack)
        navController.navigate(StepLearnRoutes.ROUTE_MICRO_DRILLS) {
            launchSingleTop = true
        }
    }

    fun openAppearanceStudio() {
        haptics.navigationTick()
        navController.navigate(StepLearnRoutes.ROUTE_APPEARANCE_STUDIO) {
            launchSingleTop = true
        }
    }

    LaunchedEffect(deepLinkEvent) {
        if (deepLinkEvent > 0L) {
            navController.navigate(StepLearnRoutes.ROUTE_WORKBENCH) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    LaunchedEffect(unlockCelebrationMessage) {
        if (unlockCelebrationMessage != null) {
            haptics.stepSuccess()
            delay(6_000)
            viewModel.dismissUnlockCelebration()
        }
    }

    // Natural Android Back Navigation: close sheets first, then return to Home before exiting
    BackHandler(
        enabled = showFocusSheet ||
            showProfileSheet ||
            showCoachStatusSheet ||
            showStarsSheet ||
            currentRoute != StepLearnRoutes.ROUTE_HOME
    ) {
        when {
            showFocusSheet -> showFocusSheet = false
            showProfileSheet -> showProfileSheet = false
            showCoachStatusSheet -> showCoachStatusSheet = false
            showStarsSheet -> showStarsSheet = false
            currentRoute == StepLearnRoutes.ROUTE_MICRO_DRILLS ||
                currentRoute == StepLearnRoutes.ROUTE_APPEARANCE_STUDIO -> navController.popBackStack()
            currentRoute != StepLearnRoutes.ROUTE_HOME -> navigateTopLevel(StepLearnRoutes.ROUTE_HOME)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp
        val isKeyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
        val hideBottomPill = useNavRail ||
            currentRoute == StepLearnRoutes.ROUTE_MICRO_DRILLS ||
            currentRoute == StepLearnRoutes.ROUTE_APPEARANCE_STUDIO ||
            (currentRoute == StepLearnRoutes.ROUTE_WORKBENCH && isKeyboardVisible)

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
            ),
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            learnStepNavItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.labelAr
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.labelAr,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = StepLearnRoutes.ROUTE_HOME,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(StepLearnRoutes.ROUTE_HOME) {
                            HomeScreen(
                                learnerState = learnerState,
                                nextStepHero = nextStepHero,
                                dailyChallenge = dailyChallenge,
                                focusState = focusState,
                                dailyPlan = dailyFiveMinutePlan,
                                microDrillBonusStars = weeklyCoachState.microDrillBonusStars,
                                onContinueNextStep = {
                                    viewModel.openLesson(nextStepHero.trackId, nextStepHero.lessonId)
                                    navigateTopLevel(StepLearnRoutes.ROUTE_WORKBENCH)
                                },
                                onStartDailyChallenge = { track, lessonId ->
                                    viewModel.openLesson(track, lessonId)
                                    navigateTopLevel(StepLearnRoutes.ROUTE_WORKBENCH)
                                },
                                onOpenMicroDrills = { focusTrack -> openMicroDrills(focusTrack) },
                                onSelectTrack = { track ->
                                    viewModel.selectTrack(track)
                                    navigateTopLevel(StepLearnRoutes.ROUTE_TRACKS)
                                },
                                onOpenProfileSheet = { showProfileSheet = true },
                                onOpenStarsSheet = { showStarsSheet = true },
                                onOpenSettings = { navigateTopLevel(StepLearnRoutes.ROUTE_PROFILE) },
                                onOpenFocusSheet = { showFocusSheet = true },
                                onOpenCoachStatusSheet = { showCoachStatusSheet = true },
                                onToggleLanguage = viewModel::toggleLanguageQuick
                            )
                        }

                        composable(StepLearnRoutes.ROUTE_TRACKS) {
                            TracksRoadmapScreen(
                                selectedTrack = selectedTrack,
                                trackUiState = trackUiState,
                                learnerState = learnerState,
                                onSelectTrack = {
                                    haptics.navigationTick()
                                    viewModel.selectTrack(it)
                                },
                                onRetryLoad = { viewModel.loadTrack(selectedTrack) },
                                onOpenLesson = { track, lessonId ->
                                    haptics.navigationTick()
                                    viewModel.openLesson(track, lessonId)
                                    navigateTopLevel(StepLearnRoutes.ROUTE_WORKBENCH)
                                }
                            )
                        }

                        composable(StepLearnRoutes.ROUTE_WORKBENCH) {
                            WorkbenchScreen(
                                state = workbenchState,
                                learnerState = learnerState,
                                localAiState = localAiState,
                                onCodeChanged = viewModel::onCodeChanged,
                                onUndoCode = viewModel::undoCode,
                                onRedoCode = viewModel::redoCode,
                                onRunAndVerify = viewModel::runAndVerify,
                                onSelectStep = viewModel::selectStep,
                                onNextStep = viewModel::nextStep,
                                onRevealHint = viewModel::revealNextHint,
                                onApplySolution = viewModel::applyCurrentSolution,
                                onResetCode = viewModel::resetLessonCode,
                                onPrevLesson = viewModel::openPreviousLesson,
                                onNextLesson = viewModel::openNextLesson,
                                onToggleLayout = viewModel::toggleEditorLayout,
                                onBrowseTracks = { navigateTopLevel(StepLearnRoutes.ROUTE_TRACKS) },
                                onTriggerCoachAction = { action -> viewModel.askLocalTutor(action) },
                                onAskCoachQuestion = { q -> viewModel.askLocalTutor(TutorQuickAction.FREE_QUESTION, q) },
                                onStopCoachGeneration = viewModel::cancelTutorGeneration,
                                onClearCoachChat = viewModel::clearTutorChat,
                                onOpenModelManager = { navigateTopLevel(StepLearnRoutes.ROUTE_PROFILE) },
                                onShareProjectZip = viewModel::shareCurrentLessonProject,
                                onShareAchievementCard = { headline ->
                                    viewModel.shareAchievementCard(
                                        headlineAr = headline,
                                        trackId = workbenchState.lesson?.trackId
                                    )
                                },
                                modifier = Modifier.padding(bottom = if (hideBottomPill) 0.dp else 82.dp)
                            )
                        }

                        composable(StepLearnRoutes.ROUTE_PRACTICE) {
                            PracticeScreen(
                                dailyChallenge = dailyChallenge,
                                practiceLessons = practiceLessons,
                                learnerState = learnerState,
                                streakDays = weeklyCoachState.streakDays,
                                onOpenLesson = { track, lessonId ->
                                    viewModel.openLesson(track, lessonId)
                                    navigateTopLevel(StepLearnRoutes.ROUTE_WORKBENCH)
                                },
                                onOpenMicroDrills = { focusTrack -> openMicroDrills(focusTrack) },
                                onOpenFocusSheet = { showFocusSheet = true }
                            )
                        }

                        composable(StepLearnRoutes.ROUTE_MICRO_DRILLS) {
                            MicroDrillsScreen(
                                questions = microDrillQuestions,
                                streakDays = weeklyCoachState.streakDays,
                                onFinishSession = { correct, total, weakTrack, weakFamily ->
                                    viewModel.recordMicroDrillSession(correct, total, weakTrack, weakFamily)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(StepLearnRoutes.ROUTE_PROFILE) {
                            ProfileSettingsScreen(
                                learnerState = learnerState,
                                totalStars = totalStars,
                                localAiState = localAiState,
                                trackCompletionCounts = trackCompletionCounts,
                                streakSnapshot = streakSnapshot,
                                onSwitchProfile = viewModel::switchOrCreateProfile,
                                onSelectTheme = viewModel::setThemeMode,
                                onSelectDesignLanguage = viewModel::setDesignLanguage,
                                onSelectFontFamily = viewModel::setFontFamily,
                                onSelectFontSize = viewModel::setFontSize,
                                onSelectLanguage = viewModel::setLanguage,
                                onToggleHaptics = viewModel::setHapticsEnabled,
                                onSelectEditorLayout = viewModel::setEditorLayout,
                                onResetProgress = viewModel::resetActiveProgress,
                                onOpenAppearanceStudio = ::openAppearanceStudio,
                                onOpenFocusSheet = { showFocusSheet = true },
                                onOpenProfileSyncSheet = { showProfileSheet = true },
                                onRefreshDeviceAiProfile = viewModel::refreshDeviceAiProfile,
                                onToggleLocalAiWifiOnly = viewModel::setLocalAiWifiOnly,
                                onDownloadLocalModel = viewModel::startOrResumeModelDownload,
                                onPauseLocalModel = viewModel::pauseModelDownload,
                                onActivateLocalModel = viewModel::activateLocalModel,
                                onUnloadLocalModel = viewModel::unloadLocalModelToTier0,
                                onDeleteLocalModel = viewModel::deleteLocalModel,
                                onShareAchievementCard = {
                                    viewModel.shareAchievementCard(
                                        headlineAr = "تقدّمي في مسارات خطوة للتعلم",
                                        trackId = learnerState.lastTrackId
                                    )
                                },
                                modifier = Modifier.padding(bottom = if (useNavRail) 0.dp else 82.dp)
                            )
                        }

                        composable(StepLearnRoutes.ROUTE_APPEARANCE_STUDIO) {
                            AppearanceStudioScreen(
                                learnerState = learnerState,
                                totalStars = totalStars,
                                onSelectDesignLanguage = viewModel::setDesignLanguage,
                                onSelectTheme = viewModel::setThemeMode,
                                onSelectUiFont = viewModel::setFontFamily,
                                onSelectCodeFont = viewModel::setCodeFontFamily,
                                onSelectFontSize = viewModel::setFontSize,
                                onSelectDensity = viewModel::setLayoutDensity,
                                onSelectLanguage = viewModel::setLanguage,
                                onSelectEditorLayout = viewModel::setEditorLayout,
                                onToggleHaptics = viewModel::setHapticsEnabled,
                                onOpenFocusSheet = { showFocusSheet = true },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }

                // Calm celebratory unlock notification when new stars unlock a design language, palette, or font
                AnimatedVisibility(
                    visible = unlockCelebrationMessage != null,
                    enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    val extended = StepLearnThemeTokens.colors
                    LearnStepSurface(
                        containerColor = extended.successContainer,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        borderColor = extended.success.copy(alpha = 0.65f),
                        accentBorder = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unlock_celebration_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = extended.success,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = unlockCelebrationMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (currentRoute != StepLearnRoutes.ROUTE_APPEARANCE_STUDIO) {
                                TextButton(
                                    onClick = {
                                        viewModel.dismissUnlockCelebration()
                                        openAppearanceStudio()
                                    },
                                    modifier = Modifier.testTag("unlock_celebration_explore_btn")
                                ) {
                                    Text(
                                        text = "جرّبها الآن",
                                        color = extended.success
                                    )
                                }
                            }
                            IconButton(
                                onClick = viewModel::dismissUnlockCelebration,
                                modifier = Modifier.testTag("unlock_celebration_dismiss_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "إغلاق التنبيه",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Adaptive Thumb-Zone Bottom Navigation Bar (morphs per active DesignLanguage)
                if (!hideBottomPill) {
                    LearnStepBottomBar(
                        currentRoute = currentRoute,
                        onSelectRoute = { route ->
                            if (route == StepLearnRoutes.ROUTE_WORKBENCH) {
                                viewModel.openLesson(nextStepHero.trackId, nextStepHero.lessonId)
                            }
                            navigateTopLevel(route)
                        },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }

    if (showFocusSheet) {
        FocusSoundSheet(
            focusState = focusState,
            onSelectDuration = viewModel::selectFocusDuration,
            onToggleTimer = viewModel::toggleFocusTimer,
            onResetTimer = viewModel::resetFocusTimer,
            onToggleSound = viewModel::toggleAmbientSound,
            onVolumeChange = viewModel::setAmbientVolume,
            onDismiss = { showFocusSheet = false }
        )
    }

    if (showProfileSheet) {
        ProfileSyncSheet(
            learnerState = learnerState,
            onSwitchOrCreateProfile = viewModel::switchOrCreateProfile,
            onExportBackupJson = viewModel::exportProgressBackup,
            onImportBackupJson = viewModel::importProgressBackup,
            onDismiss = { showProfileSheet = false }
        )
    }

    if (showStarsSheet) {
        StarMilestonesSheet(
            learnerName = learnerState.learnerName,
            totalStars = totalStars,
            streakDays = maxOf(weeklyCoachState.streakDays, streakSnapshot.currentStreakDays),
            completedLessonsCount = learnerState.completedLessonIds.size,
            onOpenAppearanceStudio = ::openAppearanceStudio,
            onDismiss = { showStarsSheet = false }
        )
    }

    if (showCoachStatusSheet) {
        LocalCoachStatusSheet(
            aiState = localAiState,
            onOpenModelManager = {
                showCoachStatusSheet = false
                navigateTopLevel(StepLearnRoutes.ROUTE_PROFILE)
            },
            onDismiss = { showCoachStatusSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LocalCoachStatusSheet(
    aiState: LocalAiUiState,
    onOpenModelManager: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extended = StepLearnThemeTokens.colors
    val profile = aiState.deviceProfile

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(extended.successContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Psychology,
                        contentDescription = null,
                        tint = extended.success
                    )
                }
                Column {
                    Text(
                        text = "المدرب المحلي الذكي",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = aiState.engineStatusAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.success
                    )
                }
            }

            LearnStepSurface(
                containerColor = extended.successContainer,
                borderColor = extended.success.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "الطبقة 0 — نشطة دائمًا (0 MB)",
                        style = MaterialTheme.typography.titleSmall,
                        color = extended.success
                    )
                    Text(
                        text = "محرك SmartCodeCoach + FSRS يفحص المسارات الستة بأقل من 5ms بدون إنترنت.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            LearnStepSurface(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "تصنيف جهازك: ${profile.recommendedTier.labelAr}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "الذاكرة: ${profile.availableRamGbLabel} / ${profile.totalRamGbLabel} · مساحة حرة: ${profile.freeStorageGbLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = profile.summaryAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LearnStepButton(
                text = "إدارة وتنزيل النماذج المحلية (LiteRT-LM)",
                onClick = onOpenModelManager,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("status_sheet_open_model_manager_btn")
            )
        }
    }
}
