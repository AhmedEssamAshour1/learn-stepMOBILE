package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.AccessoryKey
import com.example.engine.AutocompleteSuggestion
import com.example.engine.SmartAutocompleteEngine
import com.example.engine.TapBuildBlock
import com.example.engine.TapToBuildBlockGenerator
import com.example.model.EditorLayoutMode
import com.example.model.LearnerState
import com.example.model.Lesson
import com.example.model.LessonStep
import com.example.model.StepVerificationResult
import com.example.ai.TutorQuickAction
import com.example.ui.LocalAiUiState
import com.example.ui.WorkbenchUiState
import com.example.ui.components.CodingAccessoryBar
import com.example.ui.components.LivePreviewPane
import com.example.ui.components.LocalCoachBottomSheet
import com.example.ui.components.LocalCodeEditor
import com.example.ui.components.MixedBidiText
import com.example.ui.components.QuickPeekPreviewSheet
import com.example.ui.components.SmartCoachDiagnosticCard
import com.example.ui.components.TapToBuildPanel
import com.example.ui.components.VisualTraceScrubber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppHaptics
import com.example.ui.theme.StepLearnThemeTokens
import kotlinx.coroutines.launch

private enum class FiveStepPhase(val number: Int, val labelAr: String) {
    IDEA(1, "الفكرة"),
    BUILD(2, "ابنِ"),
    TRY(3, "جرّب"),
    VERIFY(4, "تأكيد"),
    PROJECT(5, "مشروع")
}

@Composable
fun WorkbenchScreen(
    state: WorkbenchUiState,
    learnerState: LearnerState,
    localAiState: LocalAiUiState = LocalAiUiState(),
    onCodeChanged: (String) -> Unit,
    onUndoCode: () -> Unit,
    onRedoCode: () -> Unit,
    onRunAndVerify: () -> Unit,
    onSelectStep: (Int) -> Unit,
    onNextStep: () -> Unit,
    onRevealHint: () -> Unit,
    onApplySolution: () -> Unit,
    onResetCode: () -> Unit,
    onPrevLesson: () -> Unit,
    onNextLesson: () -> Unit,
    onToggleLayout: () -> Unit,
    onBrowseTracks: () -> Unit,
    onTriggerCoachAction: (TutorQuickAction) -> Unit = {},
    onAskCoachQuestion: (String) -> Unit = {},
    onStopCoachGeneration: () -> Unit = {},
    onClearCoachChat: () -> Unit = {},
    onOpenModelManager: () -> Unit = {},
    onShareProjectZip: () -> Unit = {},
    onShareAchievementCard: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val layoutMode = EditorLayoutMode.fromId(learnerState.editorLayoutId)
    val haptics = LocalAppHaptics.current

    LaunchedEffect(state.verificationResult) {
        val result = state.verificationResult ?: return@LaunchedEffect
        if (result.passed) {
            haptics.stepSuccess()
        } else {
            haptics.educationalError()
        }
    }

    when {
        state.isLoading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "جارٍ فتح استوديو الدرس...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        state.lesson == null -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = state.errorMessage ?: "اختر درسًا من المسارات لبدء التطبيق العملي",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Button(
                        onClick = onBrowseTracks,
                        modifier = Modifier.testTag("workbench_open_tracks_btn")
                    ) {
                        Text(stringResource(R.string.cta_browse_tracks))
                    }
                }
            }
        }

        else -> {
            val lesson = state.lesson
            val activeStep = lesson.steps.getOrNull(state.currentStepIndex)
            val scope = rememberCoroutineScope()
            val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })

            var showQuickPeekSheet by rememberSaveable(lesson.id) { mutableStateOf(false) }
            var showLocalCoachSheet by rememberSaveable(lesson.id) { mutableStateOf(false) }
            var conceptExpanded by rememberSaveable(lesson.id) { mutableStateOf(false) }
            var activePhaseIndex by rememberSaveable(lesson.id, state.currentStepIndex) {
                mutableIntStateOf(
                    resolveDefaultPhaseIndex(
                        step = activeStep,
                        stepIndex = state.currentStepIndex,
                        totalSteps = lesson.steps.size
                    )
                )
            }

            // Tap-to-Build toggle: automatically ON for "build" steps, toggleable anytime
            val isBuildStep = activeStep?.type?.equals("build", ignoreCase = true) == true
            var tapToBuildEnabled by rememberSaveable(lesson.id, state.currentStepIndex) {
                mutableStateOf(isBuildStep)
            }
            val appliedBlockIds = remember(lesson.id, state.currentStepIndex) {
                mutableStateListOf<String>()
            }
            val tapBuildBlocks = remember(lesson.id, activeStep?.id) {
                TapToBuildBlockGenerator.generateBlocks(activeStep, lesson)
            }

            // Track exact TextFieldValue (text + cursor selection) for Accessory Bar insertions
            var editorFieldValue by remember(lesson.id) {
                mutableStateOf(
                    TextFieldValue(
                        text = state.editorCode,
                        selection = TextRange(state.editorCode.length)
                    )
                )
            }
            LaunchedEffect(state.editorCode) {
                if (editorFieldValue.text != state.editorCode) {
                    val safeCursor = editorFieldValue.selection.end.coerceIn(0, state.editorCode.length)
                    editorFieldValue = TextFieldValue(
                        text = state.editorCode,
                        selection = TextRange(safeCursor)
                    )
                }
            }

            val suggestions = remember(
                editorFieldValue.text,
                editorFieldValue.selection.end,
                lesson.trackId,
                activeStep?.id,
                state.diagnostic
            ) {
                val base = SmartAutocompleteEngine.suggest(
                    code = editorFieldValue.text,
                    cursorPosition = editorFieldValue.selection.end,
                    trackId = lesson.trackId,
                    step = activeStep
                )
                val coachTokens = state.diagnostic?.suggestedTokens.orEmpty().map { tok ->
                    AutocompleteSuggestion(label = tok.trim(), insertText = tok)
                }
                (coachTokens + base).distinctBy { it.label.lowercase() }.take(8)
            }

            val highlightedErrorLine = state.diagnostic?.lineNumber
                ?: state.verificationResult?.errorLine
                ?: state.executionResult.errorLine

            fun insertAtCursor(
                insertText: String,
                replaceLength: Int = 0,
                cursorBackOffset: Int = 0
            ) {
                val current = editorFieldValue
                val selStart = minOf(current.selection.start, current.selection.end)
                    .coerceIn(0, current.text.length)
                val selEnd = maxOf(current.selection.start, current.selection.end)
                    .coerceIn(0, current.text.length)
                val startReplace = (selStart - replaceLength).coerceAtLeast(0)
                val updatedText = buildString {
                    append(current.text.substring(0, startReplace))
                    append(insertText)
                    append(current.text.substring(selEnd))
                }
                val newCursor = (startReplace + insertText.length - cursorBackOffset)
                    .coerceIn(0, updatedText.length)
                editorFieldValue = TextFieldValue(
                    text = updatedText,
                    selection = TextRange(newCursor)
                )
                onCodeChanged(updatedText)
            }

            fun insertTapBlock(block: TapBuildBlock) {
                val currentText = editorFieldValue.text
                val needsNewline = currentText.isNotBlank() &&
                    !currentText.endsWith("\n") &&
                    !currentText.endsWith(" ")
                val separator = if (needsNewline) "\n" else ""
                val fragment = "$separator${block.codeFragment}"
                val updated = currentText + fragment
                editorFieldValue = TextFieldValue(
                    text = updated,
                    selection = TextRange(updated.length)
                )
                appliedBlockIds.add(block.id)
                onCodeChanged(updated)
            }

            Column(
                modifier = modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Main Scrollable Studio Body
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 1040.dp)
                ) {
                    val useSideBySide = layoutMode == EditorLayoutMode.SIDE_BY_SIDE && maxWidth >= 600.dp

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 1. Compact Lesson Header + 5-Step Methodology Strip
                        CompactLessonHeader(
                            lesson = lesson,
                            lessonIndex = state.lessonIndexInTrack,
                            totalLessons = state.totalLessonsInTrack,
                            hasPrev = state.hasPrevLesson,
                            hasNext = state.hasNextLesson,
                            layoutMode = layoutMode,
                            onPrevLesson = onPrevLesson,
                            onNextLesson = onNextLesson,
                            onToggleLayout = onToggleLayout,
                            onOpenLocalCoach = {
                                haptics.controlTap()
                                showLocalCoachSheet = true
                            },
                            onShareProjectZip = {
                                haptics.controlTap()
                                onShareProjectZip()
                            }
                        )

                        FiveStepMethodologyBar(
                            activePhaseIndex = activePhaseIndex,
                            verificationPassed = state.verificationResult?.passed == true,
                            onSelectPhase = { phaseIdx ->
                                haptics.navigationTick()
                                activePhaseIndex = phaseIdx
                                when (FiveStepPhase.entries[phaseIdx]) {
                                    FiveStepPhase.IDEA -> {
                                        conceptExpanded = true
                                        scope.launch { pagerState.animateScrollToPage(0) }
                                    }
                                    FiveStepPhase.BUILD -> {
                                        conceptExpanded = false
                                        scope.launch { pagerState.animateScrollToPage(0) }
                                    }
                                    FiveStepPhase.TRY -> {
                                        onRunAndVerify()
                                        if (!useSideBySide) {
                                            scope.launch { pagerState.animateScrollToPage(1) }
                                        }
                                    }
                                    FiveStepPhase.VERIFY -> {
                                        onRunAndVerify()
                                        scope.launch { pagerState.animateScrollToPage(0) }
                                    }
                                    FiveStepPhase.PROJECT -> {
                                        val lastIdx = lesson.steps.lastIndex.coerceAtLeast(0)
                                        if (state.currentStepIndex != lastIdx) {
                                            onSelectStep(lastIdx)
                                        }
                                        scope.launch { pagerState.animateScrollToPage(0) }
                                    }
                                }
                            }
                        )

                        if (useSideBySide) {
                            // Wide-Screen / Tablet Side-by-Side Split
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ConceptAccordionCard(
                                        lesson = lesson,
                                        expanded = conceptExpanded,
                                        onToggle = { conceptExpanded = !conceptExpanded }
                                    )
                                    if (activeStep != null) {
                                        StepInstructionCard(
                                            lesson = lesson,
                                            step = activeStep,
                                            currentStepIndex = state.currentStepIndex,
                                            completedStepKeys = learnerState.completedStepKeys,
                                            revealedHintsCount = state.revealedHintsCount,
                                            verificationResult = state.verificationResult,
                                            hasNextStepOrLesson = state.currentStepIndex < lesson.steps.lastIndex || state.hasNextLesson,
                                            onSelectStep = onSelectStep,
                                            onRevealHint = onRevealHint,
                                            onNextStep = onNextStep,
                                            onShareAchievement = {
                                                onShareAchievementCard("أنجزت: ${lesson.title}")
                                            }
                                        )
                                    }
                                    if (state.diagnostic != null && state.verificationResult?.passed != true) {
                                        SmartCoachDiagnosticCard(
                                            diagnostic = state.diagnostic,
                                            isArabic = learnerState.languageId == "ar"
                                        )
                                    }
                                    if (tapToBuildEnabled && tapBuildBlocks.isNotEmpty()) {
                                        TapToBuildPanel(
                                            blocks = tapBuildBlocks,
                                            appliedBlockIds = appliedBlockIds,
                                            onTapBlock = ::insertTapBlock,
                                            onUndoLastBlock = {
                                                if (appliedBlockIds.isNotEmpty()) {
                                                    appliedBlockIds.removeAt(appliedBlockIds.lastIndex)
                                                }
                                                onUndoCode()
                                            }
                                        )
                                    }
                                    LocalCodeEditor(
                                        fileName = lesson.fileName,
                                        trackId = lesson.trackId,
                                        value = editorFieldValue,
                                        onValueChange = { updated ->
                                            editorFieldValue = updated
                                            onCodeChanged(updated.text)
                                        },
                                        errorLine = highlightedErrorLine
                                    )
                                    EditorActionBar(
                                        tapToBuildAvailable = tapBuildBlocks.isNotEmpty(),
                                        tapToBuildEnabled = tapToBuildEnabled,
                                        onToggleTapToBuild = { tapToBuildEnabled = !tapToBuildEnabled },
                                        onRunAndVerify = {
                                            haptics.controlTap()
                                            onRunAndVerify()
                                        },
                                        onQuickPeek = {
                                            haptics.controlTap()
                                            onRunAndVerify()
                                            showQuickPeekSheet = true
                                        },
                                        onApplySolution = {
                                            haptics.controlTap()
                                            onApplySolution()
                                        },
                                        onResetCode = {
                                            haptics.controlTap()
                                            appliedBlockIds.clear()
                                            onResetCode()
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    LivePreviewPane(
                                        trackId = lesson.trackId,
                                        executionResult = state.executionResult,
                                        webViewHeight = 360.dp
                                    )
                                    if (state.traceFrames.isNotEmpty()) {
                                        VisualTraceScrubber(
                                            trackId = lesson.trackId,
                                            frames = state.traceFrames
                                        )
                                    }
                                }
                            }
                        } else {
                            // Mobile-First Segmented Code | Preview Switcher + HorizontalPager
                            CodePreviewSegmentedTabs(
                                selectedPage = pagerState.currentPage,
                                hasError = highlightedErrorLine != null,
                                onSelectPage = { target ->
                                    haptics.navigationTick()
                                    if (target == 1) onRunAndVerify()
                                    scope.launch { pagerState.animateScrollToPage(target) }
                                },
                                onQuickPeek = {
                                    haptics.controlTap()
                                    onRunAndVerify()
                                    showQuickPeekSheet = true
                                }
                            )

                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .testTag("workbench_horizontal_pager")
                            ) { page ->
                                if (page == 0) {
                                    // PAGE 0: Code Studio + Instruction + Tap-to-Build + Editor
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        ConceptAccordionCard(
                                            lesson = lesson,
                                            expanded = conceptExpanded,
                                            onToggle = { conceptExpanded = !conceptExpanded }
                                        )

                                        if (activeStep != null) {
                                            StepInstructionCard(
                                                lesson = lesson,
                                                step = activeStep,
                                                currentStepIndex = state.currentStepIndex,
                                                completedStepKeys = learnerState.completedStepKeys,
                                                revealedHintsCount = state.revealedHintsCount,
                                                verificationResult = state.verificationResult,
                                                hasNextStepOrLesson = state.currentStepIndex < lesson.steps.lastIndex || state.hasNextLesson,
                                                onSelectStep = onSelectStep,
                                                onRevealHint = onRevealHint,
                                                onNextStep = onNextStep,
                                                onShareAchievement = {
                                                    onShareAchievementCard("أنجزت: ${lesson.title}")
                                                }
                                            )
                                        }

                                        if (state.diagnostic != null && state.verificationResult?.passed != true) {
                                            SmartCoachDiagnosticCard(
                                                diagnostic = state.diagnostic,
                                                isArabic = learnerState.languageId == "ar"
                                            )
                                        }

                                        if (tapToBuildEnabled && tapBuildBlocks.isNotEmpty()) {
                                            TapToBuildPanel(
                                                blocks = tapBuildBlocks,
                                                appliedBlockIds = appliedBlockIds,
                                                onTapBlock = ::insertTapBlock,
                                                onUndoLastBlock = {
                                                    if (appliedBlockIds.isNotEmpty()) {
                                                        appliedBlockIds.removeAt(appliedBlockIds.lastIndex)
                                                    }
                                                    onUndoCode()
                                                }
                                            )
                                        }

                                        LocalCodeEditor(
                                            fileName = lesson.fileName,
                                            trackId = lesson.trackId,
                                            value = editorFieldValue,
                                            onValueChange = { updated ->
                                                editorFieldValue = updated
                                                onCodeChanged(updated.text)
                                            },
                                            errorLine = highlightedErrorLine
                                        )

                                        EditorActionBar(
                                            tapToBuildAvailable = tapBuildBlocks.isNotEmpty(),
                                            tapToBuildEnabled = tapToBuildEnabled,
                                            onToggleTapToBuild = { tapToBuildEnabled = !tapToBuildEnabled },
                                            onRunAndVerify = {
                                                haptics.controlTap()
                                                onRunAndVerify()
                                            },
                                            onQuickPeek = {
                                                haptics.controlTap()
                                                onRunAndVerify()
                                                showQuickPeekSheet = true
                                            },
                                            onApplySolution = {
                                                haptics.controlTap()
                                                onApplySolution()
                                            },
                                            onResetCode = {
                                                haptics.controlTap()
                                                appliedBlockIds.clear()
                                                onResetCode()
                                            }
                                        )

                                        Spacer(modifier = Modifier.height(10.dp))
                                    }
                                } else {
                                    // PAGE 1: Full Offline Live Preview / Output
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        LivePreviewPane(
                                            trackId = lesson.trackId,
                                            executionResult = state.executionResult,
                                            webViewHeight = 320.dp
                                        )

                                        if (state.traceFrames.isNotEmpty()) {
                                            VisualTraceScrubber(
                                                trackId = lesson.trackId,
                                                frames = state.traceFrames
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    haptics.controlTap()
                                                    onRunAndVerify()
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.PlayArrow,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("تحديث المعاينة والفحص")
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    haptics.navigationTick()
                                                    scope.launch { pagerState.animateScrollToPage(0) }
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Code,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("للكود")
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Keyboard-Docked Smart Coding Accessory Bar (visible on Code view with imePadding)
                if (pagerState.currentPage == 0 || layoutMode == EditorLayoutMode.SIDE_BY_SIDE) {
                    CodingAccessoryBar(
                        trackId = lesson.trackId,
                        suggestions = suggestions,
                        canUndo = state.canUndo,
                        canRedo = state.canRedo,
                        onInsertKey = { key: AccessoryKey ->
                            insertAtCursor(
                                insertText = key.insertText,
                                cursorBackOffset = key.cursorBackOffset
                            )
                        },
                        onApplySuggestion = { suggestion: AutocompleteSuggestion ->
                            insertAtCursor(
                                insertText = suggestion.insertText,
                                replaceLength = suggestion.replaceLength,
                                cursorBackOffset = suggestion.cursorBackOffset
                            )
                        },
                        onInsertTab = { insertAtCursor("  ") },
                        onUndo = onUndoCode,
                        onRedo = onRedoCode
                    )
                }
            }

            if (showQuickPeekSheet) {
                QuickPeekPreviewSheet(
                    trackId = lesson.trackId,
                    executionResult = state.executionResult,
                    onDismiss = { showQuickPeekSheet = false }
                )
            }

            if (showLocalCoachSheet) {
                LocalCoachBottomSheet(
                    lessonTitle = lesson.title,
                    stepTitle = activeStep?.title ?: lesson.title,
                    aiState = localAiState,
                    onTriggerQuickAction = onTriggerCoachAction,
                    onAskQuestion = onAskCoachQuestion,
                    onStopGeneration = onStopCoachGeneration,
                    onClearChat = onClearCoachChat,
                    onOpenModelManager = {
                        showLocalCoachSheet = false
                        onOpenModelManager()
                    },
                    onDismiss = { showLocalCoachSheet = false }
                )
            }
        }
    }
}

private fun resolveDefaultPhaseIndex(
    step: LessonStep?,
    stepIndex: Int,
    totalSteps: Int
): Int = when {
    step?.type.equals("observe", ignoreCase = true) -> 0
    totalSteps >= 3 && stepIndex == totalSteps - 1 -> 4
    step?.type.equals("build", ignoreCase = true) -> 1
    else -> 1
}

@Composable
private fun CompactLessonHeader(
    lesson: Lesson,
    lessonIndex: Int,
    totalLessons: Int,
    hasPrev: Boolean,
    hasNext: Boolean,
    layoutMode: EditorLayoutMode,
    onPrevLesson: () -> Unit,
    onNextLesson: () -> Unit,
    onToggleLayout: () -> Unit,
    onOpenLocalCoach: () -> Unit,
    onShareProjectZip: () -> Unit
) {
    val extended = StepLearnThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = lesson.trackId.accentColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, lesson.trackId.accentColor.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = lesson.trackId.shortCode,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = lesson.trackId.accentColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lesson.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "درس ${lessonIndex + 1} من $totalLessons",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = extended.successContainer,
                    border = BorderStroke(1.dp, extended.success.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenLocalCoach)
                        .testTag("workbench_open_coach_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Psychology,
                            contentDescription = "فتح المدرب المحلي",
                            tint = extended.success,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "المدرب",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = extended.success
                        )
                    }
                }
                IconButton(
                    onClick = onShareProjectZip,
                    modifier = Modifier.testTag("workbench_share_zip_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "تصدير ومشاركة كود المشروع بصيغة ZIP",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = onToggleLayout,
                    modifier = Modifier.testTag("workbench_layout_toggle")
                ) {
                    Icon(
                        imageVector = if (layoutMode == EditorLayoutMode.STACKED) {
                            Icons.Filled.ViewColumn
                        } else {
                            Icons.Filled.Splitscreen
                        },
                        contentDescription = stringResource(R.string.cd_toggle_layout),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onPrevLesson,
                    enabled = hasPrev,
                    modifier = Modifier.testTag("workbench_prev_lesson")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_previous),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onNextLesson,
                    enabled = hasNext,
                    modifier = Modifier.testTag("workbench_next_lesson")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = stringResource(R.string.cd_next),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact 5-Step Methodology Progress Strip: 1 الفكرة · 2 ابنِ · 3 جرّب · 4 تأكيد · 5 مشروع
 */
@Composable
private fun FiveStepMethodologyBar(
    activePhaseIndex: Int,
    verificationPassed: Boolean,
    onSelectPhase: (Int) -> Unit
) {
    val extended = StepLearnThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("five_step_methodology_bar"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FiveStepPhase.entries.forEachIndexed { idx, phase ->
            val isActive = idx == activePhaseIndex
            val isCompleted = idx < activePhaseIndex || (idx == 3 && verificationPassed)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = when {
                    isActive -> MaterialTheme.colorScheme.primary
                    isCompleted -> extended.successContainer
                    else -> MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = when {
                        isActive -> MaterialTheme.colorScheme.primary
                        isCompleted -> extended.success.copy(alpha = 0.5f)
                        else -> MaterialTheme.colorScheme.outline
                    }
                ),
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onSelectPhase(idx) }
                    .testTag("five_step_phase_${phase.number}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isActive -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)
                                    isCompleted -> extended.success.copy(alpha = 0.22f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = phase.number.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = when {
                                isActive -> MaterialTheme.colorScheme.onPrimary
                                isCompleted -> extended.success
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    Text(
                        text = phase.labelAr,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = when {
                            isActive -> MaterialTheme.colorScheme.onPrimary
                            isCompleted -> extended.success
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CodePreviewSegmentedTabs(
    selectedPage: Int,
    hasError: Boolean,
    onSelectPage: (Int) -> Unit,
    onQuickPeek: () -> Unit
) {
    val extended = StepLearnThemeTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SegmentedTabPill(
                    label = "الكود",
                    icon = Icons.Filled.Code,
                    selected = selectedPage == 0,
                    showBadgeDot = hasError,
                    badgeColor = extended.educationalError,
                    onClick = { onSelectPage(0) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("workbench_tab_code")
                )
                SegmentedTabPill(
                    label = "المعاينة / الناتج",
                    icon = Icons.Filled.Visibility,
                    selected = selectedPage == 1,
                    showBadgeDot = false,
                    badgeColor = extended.success,
                    onClick = { onSelectPage(1) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("workbench_tab_preview")
                )
            }
        }

        // Quick Peek Button (Instant ModalBottomSheet without losing editor state)
        Surface(
            onClick = onQuickPeek,
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
            modifier = Modifier
                .height(48.dp)
                .testTag("workbench_quick_peek_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Visibility,
                    contentDescription = "معاينة سريعة منبثقة",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "نظرة سريعة",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
private fun SegmentedTabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    showBadgeDot: Boolean,
    badgeColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showBadgeDot) {
                Spacer(modifier = Modifier.width(5.dp))
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                )
            }
        }
    }
}

@Composable
private fun EditorActionBar(
    tapToBuildAvailable: Boolean,
    tapToBuildEnabled: Boolean,
    onToggleTapToBuild: () -> Unit,
    onRunAndVerify: () -> Unit,
    onQuickPeek: () -> Unit,
    onApplySolution: () -> Unit,
    onResetCode: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = onRunAndVerify,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("workbench_run_btn")
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = stringResource(R.string.cd_run),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = stringResource(R.string.action_run_verify),
                style = MaterialTheme.typography.labelLarge
            )
        }

        if (tapToBuildAvailable) {
            Surface(
                onClick = onToggleTapToBuild,
                shape = RoundedCornerShape(12.dp),
                color = if (tapToBuildEnabled) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    1.dp,
                    if (tapToBuildEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("workbench_toggle_tap_build_btn")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Extension,
                        contentDescription = "تبديل وضع البناء باللبنات",
                        tint = if (tapToBuildEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onApplySolution,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp),
            modifier = Modifier
                .height(48.dp)
                .testTag("workbench_apply_solution_btn")
        ) {
            Icon(
                imageVector = Icons.Filled.AutoFixHigh,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = "الحل", style = MaterialTheme.typography.labelMedium)
        }

        IconButton(
            onClick = onResetCode,
            modifier = Modifier
                .size(48.dp)
                .testTag("workbench_reset_btn")
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = stringResource(R.string.cd_reset),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ConceptAccordionCard(
    lesson: Lesson,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    var activeTab by rememberSaveable(lesson.id) { mutableIntStateOf(0) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("workbench_concept_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "شرح الدرس والفكرة الأساسية",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val tabs = buildList {
                        add("الفكرة" to lesson.concept.ifBlank { lesson.summary })
                        if (lesson.whyUse.isNotBlank()) add("لماذا؟" to lesson.whyUse)
                        if (lesson.browserMechanics.isNotBlank()) add("كيف يعمل" to lesson.browserMechanics)
                        if (lesson.breakdown.isNotEmpty()) {
                            add("تفكيك الكود" to lesson.breakdown.joinToString("\n• ", prefix = "• "))
                        }
                    }

                    if (tabs.size > 1) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            tabs.forEachIndexed { idx, pair ->
                                val selected = idx == activeTab.coerceIn(0, tabs.lastIndex)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { activeTab = idx }
                                ) {
                                    Text(
                                        text = pair.first,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    val bodyText = tabs.getOrNull(activeTab.coerceIn(0, (tabs.size - 1).coerceAtLeast(0)))?.second.orEmpty()
                    if (bodyText.isNotBlank()) {
                        MixedBidiText(
                            text = bodyText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (lesson.flow.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MixedBidiText(
                                text = lesson.flow,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepInstructionCard(
    lesson: Lesson,
    step: LessonStep,
    currentStepIndex: Int,
    completedStepKeys: Set<String>,
    revealedHintsCount: Int,
    verificationResult: StepVerificationResult?,
    hasNextStepOrLesson: Boolean,
    onSelectStep: (Int) -> Unit,
    onRevealHint: () -> Unit,
    onNextStep: () -> Unit,
    onShareAchievement: () -> Unit = {}
) {
    val extended = StepLearnThemeTokens.colors
    val haptics = LocalAppHaptics.current

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Lesson Step Selector Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                lesson.steps.forEachIndexed { idx, s ->
                    val isDone = "${lesson.id}::${s.id}" in completedStepKeys
                    val isCurrent = idx == currentStepIndex
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = when {
                            isCurrent -> MaterialTheme.colorScheme.primary
                            isDone -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                haptics.navigationTick()
                                onSelectStep(idx)
                            }
                            .testTag("step_pill_${idx + 1}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isDone) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isCurrent) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = "خطوة ${idx + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isCurrent -> MaterialTheme.colorScheme.onPrimary
                                    isDone -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = step.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                val typeLabel = when (step.type.lowercase()) {
                    "observe" -> "ملاحظة وفهم"
                    "build" -> "بناء عملي"
                    else -> "تعديل مباشر"
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = typeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (step.instruction.isNotBlank()) {
                MixedBidiText(
                    text = step.instruction,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (step.explanation.isNotBlank() && step.explanation != step.instruction) {
                MixedBidiText(
                    text = step.explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Verification Feedback Banner using calm educational colors
            if (verificationResult != null) {
                val containerColor = if (verificationResult.passed) {
                    extended.successContainer
                } else {
                    extended.educationalErrorContainer
                }
                val accentColor = if (verificationResult.passed) {
                    extended.success
                } else {
                    extended.educationalError
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = containerColor,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("workbench_verification_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (verificationResult.passed) {
                                    Icons.Filled.CheckCircle
                                } else {
                                    Icons.Filled.ErrorOutline
                                },
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = verificationResult.headline,
                                style = MaterialTheme.typography.titleSmall,
                                color = accentColor
                            )
                        }
                        MixedBidiText(
                            text = verificationResult.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (verificationResult.passed) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (hasNextStepOrLesson) {
                                    Button(
                                        onClick = {
                                            haptics.navigationTick()
                                            onNextStep()
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("workbench_next_step_btn")
                                    ) {
                                        Text(
                                            text = if (currentStepIndex < lesson.steps.lastIndex) {
                                                stringResource(R.string.action_next_step)
                                            } else {
                                                stringResource(R.string.action_next_lesson)
                                            }
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        haptics.controlTap()
                                        onShareAchievement()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("workbench_share_achievement_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = "مشاركة بطاقة الإنجاز",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("مشاركة الإنجاز")
                                }
                            }
                        }
                    }
                }
            }

            // Progressive Hints Section with calm amber tint
            if (step.hints.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 0 until revealedHintsCount.coerceAtMost(step.hints.size)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = extended.hintContainer,
                            border = BorderStroke(1.dp, extended.hint.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MixedBidiText(
                                text = "تلميح ${i + 1}: ${step.hints[i]}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (revealedHintsCount < step.hints.size) {
                        TextButton(
                            onClick = {
                                haptics.controlTap()
                                onRevealHint()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("workbench_hint_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lightbulb,
                                contentDescription = stringResource(R.string.cd_hint),
                                tint = extended.hint,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (revealedHintsCount == 0) {
                                    "اطلب تلميحًا ذكيًا (1/${step.hints.size})"
                                } else {
                                    "تلميح إضافي (${revealedHintsCount + 1}/${step.hints.size})"
                                },
                                color = extended.hint
                            )
                        }
                    }
                }
            }
        }
    }
}
