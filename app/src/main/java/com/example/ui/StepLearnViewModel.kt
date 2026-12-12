package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ArabicSocraticPromptBuilder
import com.example.ai.DeviceAiProfile
import com.example.ai.DeviceAiProfiler
import com.example.ai.DeviceAiTier
import com.example.ai.LiteRtLocalTutorEngine
import com.example.ai.LocalAiCatalog
import com.example.ai.LocalModelDownloadManager
import com.example.ai.LocalModelSpec
import com.example.ai.LocalTutorEngine
import com.example.ai.ModelDownloadState
import com.example.ai.TutorBackendType
import com.example.ai.TutorChatMessage
import com.example.ai.TutorLessonContext
import com.example.ai.TutorQuickAction
import com.example.data.CurriculumRepository
import com.example.data.ProgressRepository
import com.example.data.WeeklyCoachRepository
import com.example.data.WeeklyCoachState
import com.example.data.local.LocalLearningRepository
import com.example.data.local.LocalStreakSnapshot
import com.example.data.local.RoomLocalLearningRepository
import com.example.engine.AmbientSoundType
import com.example.engine.CSharpMiniEngine
import com.example.engine.CodeDiagnostic
import com.example.engine.DailyFiveMinutePlan
import com.example.engine.ErrorFamily
import com.example.engine.FsrsScheduler
import com.example.engine.LearningAgentsEngine
import com.example.engine.MicroDrillGenerator
import com.example.engine.MicroDrillQuestion
import com.example.engine.SmartCodeCoachEngine
import com.example.engine.SqlSandboxEngine
import com.example.engine.StepVerifier
import com.example.engine.TraceFrame
import com.example.engine.VisualTraceEngine
import com.example.engine.WebPreviewBuilder
import com.example.model.EditorLayoutMode
import com.example.model.ExecutionResult
import com.example.model.LearnerState
import com.example.model.Lesson
import com.example.model.StepVerificationResult
import com.example.model.TrackCurriculum
import com.example.model.TrackId
import com.example.service.FocusSessionController
import com.example.service.FocusSessionForegroundService
import com.example.share.ProjectShareExporter
import com.example.ui.theme.AppearanceUnlockPolicy
import com.example.ui.theme.CodeFontFamily
import com.example.ui.theme.ColorPalette
import com.example.ui.theme.DesignLanguage
import com.example.ui.theme.LayoutDensityOption
import com.example.ui.theme.UiFontFamily
import com.example.widget.StepLearnWidgetStore
import com.example.widget.WidgetSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

sealed interface TrackUiState {
    data object Loading : TrackUiState
    data class Ready(val curriculum: TrackCurriculum) : TrackUiState
    data class Error(val message: String) : TrackUiState
}

data class NextStepHeroUiState(
    val trackId: TrackId = TrackId.HTML,
    val lessonId: String? = null,
    val lessonTitle: String = "مقدمة في HTML وبنية صفحات الويب",
    val stepTitle: String = "ابدأ أول خطوة عملية",
    val completedStepsInLesson: Int = 0,
    val totalStepsInLesson: Int = 3,
    val hasStartedBefore: Boolean = false
)

data class DailyChallengeUiState(
    val trackId: TrackId = TrackId.HTML,
    val lessonId: String = "html-01-introduction",
    val title: String = "مقدمة في HTML وبنية صفحات الويب",
    val subtitle: String = "تحدٍّ عملي سريع خلال 3 دقائق لتنشيط مهاراتك اليومية",
    val estimatedMinutes: Int = 3,
    val rewardStars: Int = 3,
    val isCompletedToday: Boolean = false
)

data class FocusSessionUiState(
    val selectedMinutes: Int = 5,
    val totalSeconds: Int = 5 * 60,
    val remainingSeconds: Int = 5 * 60,
    val isRunning: Boolean = false,
    val completedSessions: Int = 0,
    val activeSounds: Set<AmbientSoundType> = emptySet(),
    val volume: Float = 0.45f
) {
    val progress: Float
        get() = if (totalSeconds > 0) {
            1f - (remainingSeconds.toFloat() / totalSeconds.toFloat())
        } else 0f

    val formattedTime: String
        get() {
            val mins = remainingSeconds / 60
            val secs = remainingSeconds % 60
            return "%02d:%02d".format(mins, secs)
        }
}

data class WorkbenchUiState(
    val isLoading: Boolean = false,
    val lesson: Lesson? = null,
    val lessonIndexInTrack: Int = 0,
    val totalLessonsInTrack: Int = 0,
    val currentStepIndex: Int = 0,
    val editorCode: String = "",
    val undoStack: List<String> = emptyList(),
    val redoStack: List<String> = emptyList(),
    val revealedHintsCount: Int = 0,
    val executionResult: ExecutionResult = ExecutionResult(),
    val verificationResult: StepVerificationResult? = null,
    val diagnostic: CodeDiagnostic? = null,
    val traceFrames: List<TraceFrame> = emptyList(),
    val hasPrevLesson: Boolean = false,
    val hasNextLesson: Boolean = false,
    val errorMessage: String? = null
) {
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
}

data class LocalAiUiState(
    val deviceProfile: DeviceAiProfile = DeviceAiProfile(),
    val wifiOnly: Boolean = true,
    val downloadStates: Map<String, ModelDownloadState> = emptyMap(),
    val activeBackend: TutorBackendType = TutorBackendType.TIER_0_INSTANT,
    val loadedModelId: String? = null,
    val isLoadingModel: Boolean = false,
    val engineStatusAr: String = "الطبقة 0 الفورية نشطة (0 MB)",
    val isStreaming: Boolean = false,
    val chatMessages: List<TutorChatMessage> = emptyList(),
    val lastErrorAr: String? = null
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class StepLearnViewModel(application: Application) : AndroidViewModel(application) {

    private val localLearningRepository: LocalLearningRepository = RoomLocalLearningRepository(application)
    private val curriculumRepository = CurriculumRepository(application)
    private val progressRepository = ProgressRepository(application, localLearningRepository)
    private val weeklyCoachRepository = WeeklyCoachRepository(localLearningRepository)
    private val modelDownloadManager = LocalModelDownloadManager(application)
    private val localTutorEngine: LocalTutorEngine = LiteRtLocalTutorEngine(application)

    val learnerState: StateFlow<LearnerState> = progressRepository.learnerState.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LearnerState()
    )

    val weeklyCoachState: StateFlow<WeeklyCoachState> = learnerState
        .map { it.learnerName }
        .distinctUntilChanged()
        .flatMapLatest { profile -> weeklyCoachRepository.observeProfile(profile) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WeeklyCoachState()
        )

    val trackCompletionCounts: StateFlow<Map<TrackId, Int>> = learnerState
        .map { it.learnerName }
        .distinctUntilChanged()
        .flatMapLatest { profile -> localLearningRepository.observeTrackCompletionCounts(profile) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap()
        )

    val streakSnapshot: StateFlow<LocalStreakSnapshot> = learnerState
        .map { it.learnerName }
        .distinctUntilChanged()
        .flatMapLatest { profile -> localLearningRepository.observeStreakSnapshot(profile) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LocalStreakSnapshot()
        )

    val dailyFiveMinutePlan: StateFlow<DailyFiveMinutePlan> = combine(
        learnerState,
        weeklyCoachState
    ) { learner, coach ->
        LearningAgentsEngine.buildDailyFiveMinutePlan(
            cards = coach.cards,
            errorCounts = coach.errorFamilyCounts,
            completedStepsCount = learner.completedStepKeys.size,
            completedLessonsCount = learner.completedLessonIds.size,
            lastTrackId = learner.lastTrackId,
            lastLessonId = learner.lastLessonId,
            streakDays = coach.streakDays,
            nowEpochMs = System.currentTimeMillis()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DailyFiveMinutePlan()
    )

    private val _microDrillQuestions = MutableStateFlow<List<MicroDrillQuestion>>(
        MicroDrillGenerator.generateDeck(emptyMap(), emptyList())
    )
    val microDrillQuestions: StateFlow<List<MicroDrillQuestion>> = _microDrillQuestions.asStateFlow()

    private val _selectedTrack = MutableStateFlow(TrackId.HTML)
    val selectedTrack: StateFlow<TrackId> = _selectedTrack.asStateFlow()

    private val _trackUiState = MutableStateFlow<TrackUiState>(TrackUiState.Loading)
    val trackUiState: StateFlow<TrackUiState> = _trackUiState.asStateFlow()

    private val _workbenchState = MutableStateFlow(WorkbenchUiState())
    val workbenchState: StateFlow<WorkbenchUiState> = _workbenchState.asStateFlow()

    private val _nextStepHero = MutableStateFlow(NextStepHeroUiState())
    val nextStepHero: StateFlow<NextStepHeroUiState> = _nextStepHero.asStateFlow()

    private val _dailyChallenge = MutableStateFlow(DailyChallengeUiState())
    val dailyChallenge: StateFlow<DailyChallengeUiState> = _dailyChallenge.asStateFlow()

    val focusState: StateFlow<FocusSessionUiState> = FocusSessionController.state

    private val _practiceLessons = MutableStateFlow<List<Lesson>>(emptyList())
    val practiceLessons: StateFlow<List<Lesson>> = _practiceLessons.asStateFlow()

    private val _localAiState = MutableStateFlow(
        LocalAiUiState(deviceProfile = DeviceAiProfiler.profile(application))
    )
    val localAiState: StateFlow<LocalAiUiState> = _localAiState.asStateFlow()

    private val _deepLinkToWorkbenchEvent = MutableStateFlow(0L)
    val deepLinkToWorkbenchEvent: StateFlow<Long> = _deepLinkToWorkbenchEvent.asStateFlow()

    private val _unlockCelebrationMessage = MutableStateFlow<String?>(null)
    val unlockCelebrationMessage: StateFlow<String?> = _unlockCelebrationMessage.asStateFlow()

    private var draftSaveJob: Job? = null
    private var tutorGenerationJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            progressRepository.ensureInitializedAndMigrateLegacyIfNeeded()
        }
        loadTrack(TrackId.HTML)
        refreshDailyChallengeAndPractice()
        observeLearnerForHero()
        observeLocalAiEngine()
        observeWidgetSnapshot()
        observeStarUnlocks()
    }

    private fun observeLocalAiEngine() {
        viewModelScope.launch {
            modelDownloadManager.downloadStates.collectLatest { states ->
                _localAiState.update { it.copy(downloadStates = states) }
            }
        }
        viewModelScope.launch {
            modelDownloadManager.wifiOnlyFlow.collectLatest { wifiOnly ->
                _localAiState.update { it.copy(wifiOnly = wifiOnly) }
            }
        }
        viewModelScope.launch {
            combine(
                localTutorEngine.activeBackend,
                localTutorEngine.loadedModelId,
                localTutorEngine.isLoadingModel,
                localTutorEngine.engineStatusAr
            ) { backend, modelId, loading, status ->
                listOf(backend, modelId, loading, status)
            }.collectLatest { tuple ->
                _localAiState.update {
                    it.copy(
                        activeBackend = tuple[0] as TutorBackendType,
                        loadedModelId = tuple[1] as String?,
                        isLoadingModel = tuple[2] as Boolean,
                        engineStatusAr = tuple[3] as String
                    )
                }
            }
        }
        // Auto-activate preferred installed model on non-low-tier devices
        viewModelScope.launch {
            modelDownloadManager.preferredModelIdFlow.collectLatest { preferredId ->
                val profile = _localAiState.value.deviceProfile
                if (profile.recommendedTier == DeviceAiTier.LOW_TIER_INSTANT) return@collectLatest
                val spec = LocalAiCatalog.findById(preferredId) ?: return@collectLatest
                val file = modelDownloadManager.installedModelFile(spec.id) ?: return@collectLatest
                if (_localAiState.value.loadedModelId != spec.id && !_localAiState.value.isLoadingModel) {
                    localTutorEngine.loadModel(spec, file)
                }
            }
        }
    }

    private fun observeLearnerForHero() {
        viewModelScope.launch {
            learnerState.collectLatest { state ->
                runCatching {
                    val track = curriculumRepository.getTrack(state.lastTrackId)
                    val targetLesson = state.lastLessonId?.let { id ->
                        track.lessons.firstOrNull { it.id == id }
                    } ?: track.lessons.firstOrNull { it.id !in state.completedLessonIds }
                        ?: track.lessons.firstOrNull()

                    if (targetLesson != null) {
                        val doneSteps = targetLesson.steps.count { s ->
                            "${targetLesson.id}::${s.id}" in state.completedStepKeys
                        }
                        val nextStep = targetLesson.steps.firstOrNull { s ->
                            "${targetLesson.id}::${s.id}" !in state.completedStepKeys
                        } ?: targetLesson.steps.firstOrNull()

                        _nextStepHero.value = NextStepHeroUiState(
                            trackId = targetLesson.trackId,
                            lessonId = targetLesson.id,
                            lessonTitle = targetLesson.title,
                            stepTitle = nextStep?.title ?: "طبّق الكود التفاعلي",
                            completedStepsInLesson = doneSteps,
                            totalStepsInLesson = targetLesson.steps.size.coerceAtLeast(1),
                            hasStartedBefore = state.lastLessonId != null || state.completedStepKeys.isNotEmpty()
                        )
                    }

                    val daily = _dailyChallenge.value
                    _dailyChallenge.value = daily.copy(
                        isCompletedToday = daily.lessonId in state.completedLessonIds
                    )
                }
            }
        }
    }

    private fun observeWidgetSnapshot() {
        viewModelScope.launch(Dispatchers.IO) {
            combine(
                learnerState,
                weeklyCoachState,
                nextStepHero
            ) { learner, coach, hero ->
                WidgetSnapshot(
                    streakDays = coach.streakDays.coerceAtLeast(1),
                    totalStars = learner.earnedStars + coach.microDrillBonusStars,
                    trackId = hero.trackId,
                    lessonId = hero.lessonId ?: "html-01-introduction",
                    lessonTitle = hero.lessonTitle,
                    stepTitle = hero.stepTitle
                )
            }.collectLatest { snapshot ->
                runCatching {
                    StepLearnWidgetStore.saveAndRefresh(getApplication(), snapshot)
                }
            }
        }
    }

    private fun observeStarUnlocks() {
        viewModelScope.launch {
            var lastProfile: String? = null
            var lastStars: Int? = null
            combine(
                learnerState,
                weeklyCoachState
            ) { learner, coach ->
                learner.learnerName to (learner.earnedStars + coach.microDrillBonusStars)
            }.distinctUntilChanged().collect { (profile, stars) ->
                val prevProfile = lastProfile
                val prevStars = lastStars
                if (prevProfile == profile && prevStars != null && stars > prevStars) {
                    val newlyUnlocked = AppearanceUnlockPolicy.newlyUnlockedBetween(prevStars, stars)
                    if (newlyUnlocked.isNotEmpty()) {
                        _unlockCelebrationMessage.value =
                            AppearanceUnlockPolicy.formatCelebrationMessageAr(newlyUnlocked)
                    }
                }
                lastProfile = profile
                lastStars = stars
            }
        }
    }

    fun dismissUnlockCelebration() {
        _unlockCelebrationMessage.value = null
    }

    fun handleDeepLink(trackId: TrackId, lessonId: String?) {
        openLesson(trackId, lessonId)
        _deepLinkToWorkbenchEvent.update { it + 1L }
    }

    fun shareCurrentLessonProject() {
        val current = _workbenchState.value
        val lesson = current.lesson ?: return
        ProjectShareExporter.shareLessonProjectZip(
            context = getApplication(),
            lesson = lesson,
            code = current.editorCode,
            learnerName = learnerState.value.learnerName
        )
    }

    fun shareAchievementCard(headlineAr: String, trackId: TrackId? = null) {
        val learner = learnerState.value
        val coach = weeklyCoachState.value
        ProjectShareExporter.shareAchievementCard(
            context = getApplication(),
            learnerName = learner.learnerName,
            headlineAr = headlineAr,
            trackId = trackId,
            earnedStars = learner.earnedStars + coach.microDrillBonusStars,
            streakDays = coach.streakDays.coerceAtLeast(1),
            completedLessons = learner.completedLessonIds.size
        )
    }

    private fun refreshDailyChallengeAndPractice() {
        viewModelScope.launch {
            val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            val tracks = TrackId.entries
            val dailyTrack = tracks[dayOfYear % tracks.size]

            runCatching {
                val trackData = curriculumRepository.getTrack(dailyTrack)
                if (trackData.lessons.isNotEmpty()) {
                    val picked = trackData.lessons[dayOfYear % trackData.lessons.size]
                    val estMins = (picked.steps.size).coerceIn(1, 5)
                    _dailyChallenge.value = DailyChallengeUiState(
                        trackId = dailyTrack,
                        lessonId = picked.id,
                        title = picked.title,
                        subtitle = picked.summary.ifBlank { picked.concept }.take(120),
                        estimatedMinutes = estMins,
                        rewardStars = picked.steps.size.coerceAtLeast(2) + 2,
                        isCompletedToday = picked.id in learnerState.value.completedLessonIds
                    )
                }
            }

            // Build curated practical drill feed across all 6 tracks
            val curated = mutableListOf<Lesson>()
            for (t in TrackId.entries) {
                runCatching {
                    val data = curriculumRepository.getTrack(t)
                    curated.addAll(data.lessons.take(4))
                }
            }
            _practiceLessons.value = curated
        }
    }

    fun selectTrack(trackId: TrackId) {
        if (_selectedTrack.value == trackId && _trackUiState.value is TrackUiState.Ready) return
        _selectedTrack.value = trackId
        loadTrack(trackId)
    }

    fun loadTrack(trackId: TrackId) {
        _selectedTrack.value = trackId
        _trackUiState.value = TrackUiState.Loading
        viewModelScope.launch {
            runCatching { curriculumRepository.getTrack(trackId) }
                .onSuccess { curriculum ->
                    _trackUiState.value = TrackUiState.Ready(curriculum)
                }
                .onFailure { err ->
                    _trackUiState.value = TrackUiState.Error(
                        err.message ?: "تعذّر تحميل بيانات المسار"
                    )
                }
        }
    }

    fun openLesson(trackId: TrackId, lessonId: String? = null) {
        cancelTutorGeneration()
        clearTutorChat()
        _workbenchState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching { curriculumRepository.getTrack(trackId) }
                .onSuccess { curriculum ->
                    _selectedTrack.value = trackId
                    _trackUiState.value = TrackUiState.Ready(curriculum)
                    val lessons = curriculum.lessons
                    val index = if (lessonId != null) {
                        lessons.indexOfFirst { it.id == lessonId }.takeIf { it >= 0 } ?: 0
                    } else {
                        0
                    }
                    val lesson = lessons.getOrNull(index)
                    if (lesson == null) {
                        _workbenchState.value = WorkbenchUiState(
                            isLoading = false,
                            errorMessage = "لم يتم العثور على دروس في هذا المسار."
                        )
                        return@onSuccess
                    }

                    progressRepository.recordLastOpened(trackId, lesson.id)
                    val state = learnerState.value
                    val savedDraft = state.savedDrafts[lesson.id]
                    val initialCode = savedDraft?.takeIf { it.isNotEmpty() } ?: lesson.starterCode
                    val resumeStepIdx = lesson.steps.indexOfFirst { s ->
                        "${lesson.id}::${s.id}" !in state.completedStepKeys
                    }.takeIf { it >= 0 } ?: 0

                    val preview = buildExecution(trackId, initialCode, lesson)
                    val trace = VisualTraceEngine.buildTrace(trackId, initialCode)
                    _workbenchState.value = WorkbenchUiState(
                        isLoading = false,
                        lesson = lesson,
                        lessonIndexInTrack = index,
                        totalLessonsInTrack = lessons.size,
                        currentStepIndex = resumeStepIdx,
                        editorCode = initialCode,
                        revealedHintsCount = 0,
                        executionResult = preview,
                        verificationResult = null,
                        diagnostic = null,
                        traceFrames = trace,
                        hasPrevLesson = index > 0,
                        hasNextLesson = index < lessons.lastIndex
                    )
                }
                .onFailure { err ->
                    _workbenchState.value = WorkbenchUiState(
                        isLoading = false,
                        errorMessage = err.message ?: "تعذّر فتح الدرس"
                    )
                }
        }
    }

    fun openResumeOrFirstLesson() {
        val existingLesson = _workbenchState.value.lesson
        if (existingLesson != null) return
        val hero = _nextStepHero.value
        openLesson(hero.trackId, hero.lessonId ?: learnerState.value.lastLessonId)
    }

    fun onCodeChanged(newCode: String) {
        val prev = _workbenchState.value.editorCode
        if (newCode == prev) return
        _workbenchState.update { state ->
            val nextUndo = (state.undoStack + prev).takeLast(40)
            state.copy(
                editorCode = newCode,
                undoStack = nextUndo,
                redoStack = emptyList(),
                verificationResult = null
            )
        }
        scheduleDraftSave(newCode)
    }

    fun undoCode() {
        val current = _workbenchState.value
        val previousCode = current.undoStack.lastOrNull() ?: return
        val remainingUndo = current.undoStack.dropLast(1)
        val nextRedo = (current.redoStack + current.editorCode).takeLast(40)
        _workbenchState.update {
            it.copy(
                editorCode = previousCode,
                undoStack = remainingUndo,
                redoStack = nextRedo,
                verificationResult = null
            )
        }
        scheduleDraftSave(previousCode)
    }

    fun redoCode() {
        val current = _workbenchState.value
        val nextCode = current.redoStack.lastOrNull() ?: return
        val remainingRedo = current.redoStack.dropLast(1)
        val nextUndo = (current.undoStack + current.editorCode).takeLast(40)
        _workbenchState.update {
            it.copy(
                editorCode = nextCode,
                undoStack = nextUndo,
                redoStack = remainingRedo,
                verificationResult = null
            )
        }
        scheduleDraftSave(nextCode)
    }

    private fun scheduleDraftSave(code: String) {
        val lesson = _workbenchState.value.lesson ?: return
        draftSaveJob?.cancel()
        draftSaveJob = viewModelScope.launch {
            delay(450)
            progressRepository.saveDraft(
                lessonId = lesson.id,
                code = code,
                trackId = lesson.trackId
            )
        }
    }

    fun runAndVerify() {
        val current = _workbenchState.value
        val lesson = current.lesson ?: return
        val step = lesson.steps.getOrNull(current.currentStepIndex)

        viewModelScope.launch {
            val execResult = withContext(Dispatchers.Default) {
                buildExecution(lesson.trackId, current.editorCode, lesson)
            }
            val traceFrames = withContext(Dispatchers.Default) {
                VisualTraceEngine.buildTrace(lesson.trackId, current.editorCode)
            }
            val verification = if (step != null) {
                StepVerifier.verify(current.editorCode, step, execResult)
            } else {
                StepVerificationResult(
                    passed = true,
                    headline = "تم تشغيل الكود",
                    detail = "يمكنك التجربة بحرية في المحرر."
                )
            }

            // Tier 0 (<5ms) SmartCodeCoachEngine diagnostic when verification fails or detects issues
            val diagnostic = if (!verification.passed) {
                SmartCodeCoachEngine.analyze(
                    code = current.editorCode,
                    trackId = lesson.trackId,
                    step = step,
                    executionResult = execResult
                )
            } else {
                null
            }

            val mergedVerification = if (!verification.passed && diagnostic != null && verification.errorLine == null) {
                verification.copy(errorLine = diagnostic.lineNumber)
            } else {
                verification
            }

            _workbenchState.update {
                it.copy(
                    executionResult = execResult,
                    verificationResult = mergedVerification,
                    diagnostic = diagnostic,
                    traceFrames = traceFrames
                )
            }

            val existingSteps = if (mergedVerification.passed && step != null) {
                learnerState.value.completedStepKeys + "${lesson.id}::${step.id}"
            } else {
                learnerState.value.completedStepKeys
            }
            val allDone = mergedVerification.passed && step != null &&
                lesson.steps.all { s -> "${lesson.id}::${s.id}" in existingSteps }
            val newlyCompletedLesson = allDone && (lesson.id !in learnerState.value.completedLessonIds)

            // Update FSRS concept memory + 15 error-family analytics + daily streak in Room
            weeklyCoachRepository.recordStepOutcome(
                profileName = learnerState.value.learnerName,
                conceptId = lesson.id,
                trackId = lesson.trackId,
                titleAr = lesson.title,
                passed = mergedVerification.passed,
                hintsUsed = current.revealedHintsCount,
                errorFamily = diagnostic?.errorFamily,
                lessonCompletedNow = newlyCompletedLesson
            )

            if (mergedVerification.passed && step != null) {
                progressRepository.markStepCompleted(
                    lessonId = lesson.id,
                    stepId = step.id,
                    allStepsComplete = allDone,
                    trackId = lesson.trackId,
                    totalStepsCount = lesson.steps.size,
                    hintsUsed = current.revealedHintsCount
                )
            }
        }
    }

    fun selectStep(index: Int) {
        cancelTutorGeneration()
        clearTutorChat()
        val current = _workbenchState.value
        val lesson = current.lesson ?: return
        val bounded = index.coerceIn(0, (lesson.steps.size - 1).coerceAtLeast(0))
        val targetStep = lesson.steps.getOrNull(bounded)
        val updatedCode = if (targetStep?.starterCode != null && current.editorCode.isBlank()) {
            targetStep.starterCode
        } else {
            current.editorCode
        }
        _workbenchState.update {
            it.copy(
                currentStepIndex = bounded,
                editorCode = updatedCode,
                revealedHintsCount = 0,
                verificationResult = null
            )
        }
    }

    fun nextStep() {
        val current = _workbenchState.value
        val lesson = current.lesson ?: return
        if (current.currentStepIndex < lesson.steps.lastIndex) {
            selectStep(current.currentStepIndex + 1)
        } else if (current.hasNextLesson) {
            openNextLesson()
        }
    }

    fun revealNextHint() {
        val current = _workbenchState.value
        val maxHints = current.lesson?.steps?.getOrNull(current.currentStepIndex)?.hints?.size ?: 0
        if (current.revealedHintsCount < maxHints) {
            _workbenchState.update { it.copy(revealedHintsCount = it.revealedHintsCount + 1) }
        }
    }

    fun applyCurrentSolution() {
        val current = _workbenchState.value
        val lesson = current.lesson ?: return
        val step = lesson.steps.getOrNull(current.currentStepIndex) ?: return
        val updated = StepVerifier.applySolution(current.editorCode, step)
        onCodeChanged(updated)
        viewModelScope.launch {
            val execResult = withContext(Dispatchers.Default) {
                buildExecution(lesson.trackId, updated, lesson)
            }
            _workbenchState.update {
                it.copy(
                    editorCode = updated,
                    executionResult = execResult,
                    verificationResult = null
                )
            }
        }
    }

    fun resetLessonCode() {
        val lesson = _workbenchState.value.lesson ?: return
        val initial = lesson.starterCode
        onCodeChanged(initial)
        viewModelScope.launch {
            val execResult = withContext(Dispatchers.Default) {
                buildExecution(lesson.trackId, initial, lesson)
            }
            _workbenchState.update {
                it.copy(
                    editorCode = initial,
                    executionResult = execResult,
                    verificationResult = null,
                    revealedHintsCount = 0
                )
            }
        }
    }

    fun openNextLesson() {
        val current = _workbenchState.value
        val lesson = current.lesson ?: return
        viewModelScope.launch {
            val curriculum = curriculumRepository.getTrack(lesson.trackId)
            val next = curriculum.lessons.getOrNull(current.lessonIndexInTrack + 1)
            if (next != null) {
                openLesson(lesson.trackId, next.id)
            }
        }
    }

    fun openPreviousLesson() {
        val current = _workbenchState.value
        val lesson = current.lesson ?: return
        viewModelScope.launch {
            val curriculum = curriculumRepository.getTrack(lesson.trackId)
            val prev = curriculum.lessons.getOrNull(current.lessonIndexInTrack - 1)
            if (prev != null) {
                openLesson(lesson.trackId, prev.id)
            }
        }
    }

    fun toggleEditorLayout() {
        val current = EditorLayoutMode.fromId(learnerState.value.editorLayoutId)
        val next = if (current == EditorLayoutMode.STACKED) {
            EditorLayoutMode.SIDE_BY_SIDE
        } else {
            EditorLayoutMode.STACKED
        }
        viewModelScope.launch {
            progressRepository.setEditorLayout(next.id)
        }
    }

    private fun currentTotalStars(): Int =
        learnerState.value.earnedStars + weeklyCoachState.value.microDrillBonusStars

    fun setThemeMode(modeId: String): Boolean {
        val target = ColorPalette.fromId(modeId)
        if (!AppearanceUnlockPolicy.isUnlocked(target, currentTotalStars())) {
            return false
        }
        viewModelScope.launch { progressRepository.setThemeMode(target.id) }
        return true
    }

    fun setDesignLanguage(languageId: String): Boolean {
        val target = DesignLanguage.fromId(languageId)
        if (!AppearanceUnlockPolicy.isUnlocked(target, currentTotalStars())) {
            return false
        }
        viewModelScope.launch { progressRepository.setDesignLanguage(target.id) }
        return true
    }

    fun setFontFamily(fontId: String): Boolean {
        val target = UiFontFamily.fromId(fontId)
        if (!AppearanceUnlockPolicy.isUnlocked(target, currentTotalStars())) {
            return false
        }
        viewModelScope.launch { progressRepository.setFontFamily(target.id) }
        return true
    }

    fun setCodeFontFamily(codeFontId: String): Boolean {
        val target = CodeFontFamily.fromId(codeFontId)
        if (!AppearanceUnlockPolicy.isUnlocked(target, currentTotalStars())) {
            return false
        }
        viewModelScope.launch { progressRepository.setCodeFontFamily(target.id) }
        return true
    }

    fun setFontSize(sizeId: String) {
        viewModelScope.launch { progressRepository.setFontSize(sizeId) }
    }

    fun setLayoutDensity(densityId: String) {
        val target = LayoutDensityOption.fromId(densityId)
        viewModelScope.launch { progressRepository.setLayoutDensity(target.id) }
    }

    fun setLanguage(languageId: String) {
        viewModelScope.launch { progressRepository.setLanguage(languageId) }
    }

    fun toggleLanguageQuick() {
        val next = if (learnerState.value.languageId == "ar") "en" else "ar"
        setLanguage(next)
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { progressRepository.setHapticsEnabled(enabled) }
    }

    fun setEditorLayout(layoutId: String) {
        viewModelScope.launch { progressRepository.setEditorLayout(layoutId) }
    }

    fun switchOrCreateProfile(name: String) {
        viewModelScope.launch { progressRepository.switchOrCreateProfile(name) }
    }

    fun resetActiveProgress() {
        viewModelScope.launch {
            progressRepository.resetActiveProgress()
            weeklyCoachRepository.resetProfileCoach(learnerState.value.learnerName)
        }
    }

    fun prepareMicroDrills(focusTrack: TrackId? = null) {
        val coach = weeklyCoachState.value
        val now = System.currentTimeMillis()
        val dueCards = coach.cards.filter { FsrsScheduler.isDue(it, now) }
        _microDrillQuestions.value = MicroDrillGenerator.generateDeck(
            weakErrorFamilies = coach.errorFamilyCounts,
            dueCards = dueCards,
            focusTrack = focusTrack,
            deckSize = 6
        )
    }

    fun recordMicroDrillSession(
        correctCount: Int,
        totalAnswered: Int,
        weakTrack: TrackId?,
        weakFamily: ErrorFamily?
    ) {
        viewModelScope.launch {
            weeklyCoachRepository.recordMicroDrillSession(
                profileName = learnerState.value.learnerName,
                correctCount = correctCount,
                totalAnswered = totalAnswered,
                weakTrackId = weakTrack,
                weakFamily = weakFamily
            )
        }
    }

    // Focus Timer & Ambient Sound Mixer backed by FocusSessionForegroundService
    fun selectFocusDuration(minutes: Int) {
        FocusSessionController.selectDuration(minutes)
        FocusSessionForegroundService.syncService(getApplication())
    }

    fun toggleFocusTimer() {
        FocusSessionController.toggleTimer()
        FocusSessionForegroundService.syncService(getApplication())
    }

    fun resetFocusTimer() {
        FocusSessionController.resetTimer()
        FocusSessionForegroundService.syncService(getApplication())
    }

    fun toggleAmbientSound(sound: AmbientSoundType) {
        FocusSessionController.toggleSound(sound)
        FocusSessionForegroundService.syncService(getApplication())
    }

    fun setAmbientVolume(volume: Float) {
        FocusSessionController.setVolume(volume)
        FocusSessionForegroundService.syncService(getApplication())
    }

    fun exportProgressBackup(): String = progressRepository.exportBackupJson(learnerState.value)

    fun importProgressBackup(rawJson: String, onResult: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            val res = progressRepository.importBackupJson(rawJson)
            onResult(res)
        }
    }

    // Local AI Model Management & Socratic Streaming Tutor (Part 5)
    fun refreshDeviceAiProfile() {
        modelDownloadManager.refreshDiskStates()
        val fresh = DeviceAiProfiler.profile(getApplication())
        _localAiState.update { it.copy(deviceProfile = fresh, lastErrorAr = null) }
    }

    fun setLocalAiWifiOnly(enabled: Boolean) {
        viewModelScope.launch { modelDownloadManager.setWifiOnly(enabled) }
    }

    fun startOrResumeModelDownload(spec: LocalModelSpec) {
        val state = _localAiState.value
        if (!DeviceAiProfiler.isModelSupportedOnDevice(state.deviceProfile, spec)) {
            _localAiState.update {
                it.copy(lastErrorAr = "ذاكرة هذا الجهاز أقل من المطلوب لنموذج ${spec.shortName}. الطبقة 0 الفورية مفعّلة بالكامل.")
            }
            return
        }
        if (!DeviceAiProfiler.hasEnoughStorageFor(state.deviceProfile, spec)) {
            _localAiState.update {
                it.copy(lastErrorAr = "المساحة التخزينية الحرة غير كافية لتحميل ${spec.shortName} (يُفضّل توفر ${spec.minFreeStorageMb} MB).")
            }
            return
        }
        _localAiState.update { it.copy(lastErrorAr = null) }
        modelDownloadManager.startOrResumeDownload(spec, wifiOnly = state.wifiOnly)
    }

    fun pauseModelDownload(spec: LocalModelSpec) {
        modelDownloadManager.pauseDownload(spec)
    }

    fun activateLocalModel(spec: LocalModelSpec) {
        val file = modelDownloadManager.installedModelFile(spec.id)
        if (file == null) {
            _localAiState.update { it.copy(lastErrorAr = "ملف ${spec.shortName} غير موجود بعد. ابدأ التحميل أولاً.") }
            return
        }
        viewModelScope.launch {
            _localAiState.update { it.copy(lastErrorAr = null) }
            val result = localTutorEngine.loadModel(spec, file)
            result.onSuccess {
                modelDownloadManager.setPreferredModelId(spec.id)
            }.onFailure { err ->
                _localAiState.update {
                    it.copy(lastErrorAr = err.message ?: "تعذّر تفعيل النموذج المحلي — تم الإبقاء على الطبقة 0 الفورية.")
                }
            }
        }
    }

    fun unloadLocalModelToTier0() {
        cancelTutorGeneration()
        viewModelScope.launch {
            localTutorEngine.unload()
            modelDownloadManager.setPreferredModelId(null)
            _localAiState.update { it.copy(lastErrorAr = null) }
        }
    }

    fun deleteLocalModel(spec: LocalModelSpec) {
        cancelTutorGeneration()
        viewModelScope.launch {
            if (_localAiState.value.loadedModelId == spec.id) {
                localTutorEngine.unload()
                modelDownloadManager.setPreferredModelId(null)
            }
            modelDownloadManager.deleteModel(spec)
            refreshDeviceAiProfile()
        }
    }

    fun askLocalTutor(action: TutorQuickAction, customQuestion: String? = null) {
        val wb = _workbenchState.value
        val lesson = wb.lesson ?: return
        val step = lesson.steps.getOrNull(wb.currentStepIndex)

        val currentUserTurns = _localAiState.value.chatMessages.count { it.isUser }
        if (currentUserTurns >= ArabicSocraticPromptBuilder.MAX_STUDENT_QUESTIONS_PER_LESSON) return

        cancelTutorGeneration()

        val diagnostic = wb.diagnostic ?: SmartCodeCoachEngine.analyze(
            code = wb.editorCode,
            trackId = lesson.trackId,
            step = step,
            executionResult = wb.executionResult
        )
        val context = TutorLessonContext(
            trackId = lesson.trackId,
            lessonId = lesson.id,
            lessonTitle = lesson.title,
            lessonConcept = lesson.concept.ifBlank { lesson.summary },
            stepTitle = step?.title ?: lesson.title,
            stepObjective = step?.objective.orEmpty(),
            stepInstruction = step?.instruction.orEmpty(),
            expectedSolution = step?.solution ?: step?.to ?: step?.expectedLine,
            studentCode = wb.editorCode,
            diagnostic = diagnostic,
            executionResult = wb.executionResult
        )

        val userBubbleText = when (action) {
            TutorQuickAction.FREE_QUESTION -> customQuestion?.trim().orEmpty().ifBlank { action.labelAr }
            else -> action.labelAr
        }

        val nowId = System.currentTimeMillis()
        val userMsg = TutorChatMessage(id = "u-$nowId", isUser = true, text = userBubbleText)
        val activeBackend = _localAiState.value.activeBackend
        val loadedName = LocalAiCatalog.findById(_localAiState.value.loadedModelId)?.shortName
        val backendTag = if (loadedName != null && activeBackend != TutorBackendType.TIER_0_INSTANT) {
            "$loadedName (${if (activeBackend == TutorBackendType.LITERT_GPU) "GPU" else "CPU"})"
        } else {
            "الطبقة 0 (فوري)"
        }
        val assistantMsgId = "a-${nowId + 1}"
        val assistantPlaceholder = TutorChatMessage(
            id = assistantMsgId,
            isUser = false,
            text = "",
            backendTag = backendTag,
            isStreaming = true
        )

        _localAiState.update { state ->
            state.copy(
                isStreaming = true,
                chatMessages = state.chatMessages + userMsg + assistantPlaceholder
            )
        }

        tutorGenerationJob = viewModelScope.launch {
            try {
                localTutorEngine.streamTutorReply(
                    context = context,
                    action = action,
                    userQuestion = customQuestion
                ).collect { chunk ->
                    _localAiState.update { state ->
                        val updated = state.chatMessages.map { msg ->
                            if (msg.id != assistantMsgId) {
                                msg
                            } else if (chunk.startsWith(LiteRtLocalTutorEngine.FALLBACK_REPLACE_SENTINEL)) {
                                msg.copy(
                                    text = chunk.removePrefix(LiteRtLocalTutorEngine.FALLBACK_REPLACE_SENTINEL),
                                    backendTag = "الطبقة 0 (حماية عربية)",
                                    isFallbackToTier0 = true
                                )
                            } else {
                                msg.copy(text = msg.text + chunk)
                            }
                        }
                        state.copy(chatMessages = updated)
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                val safeFallback = ArabicSocraticPromptBuilder.buildTier0FallbackReply(
                    context = context,
                    action = action,
                    userQuestion = customQuestion
                )
                _localAiState.update { state ->
                    val updated = state.chatMessages.map { msg ->
                        if (msg.id == assistantMsgId) {
                            msg.copy(
                                text = safeFallback,
                                backendTag = "الطبقة 0 (حماية تلقائية)",
                                isStreaming = false,
                                isFallbackToTier0 = true
                            )
                        } else msg
                    }
                    state.copy(chatMessages = updated)
                }
            } finally {
                _localAiState.update { state ->
                    val finalized = state.chatMessages.map { msg ->
                        if (msg.id == assistantMsgId) msg.copy(isStreaming = false) else msg
                    }
                    state.copy(isStreaming = false, chatMessages = finalized)
                }
            }
        }
    }

    fun cancelTutorGeneration() {
        localTutorEngine.cancelActiveGeneration()
        tutorGenerationJob?.cancel()
        tutorGenerationJob = null
        _localAiState.update { state ->
            if (!state.isStreaming) state
            else state.copy(
                isStreaming = false,
                chatMessages = state.chatMessages.map { it.copy(isStreaming = false) }
            )
        }
    }

    fun clearTutorChat() {
        cancelTutorGeneration()
        _localAiState.update { it.copy(chatMessages = emptyList()) }
    }

    override fun onCleared() {
        cancelTutorGeneration()
        localTutorEngine.shutdown()
        super.onCleared()
    }

    private fun buildExecution(trackId: TrackId, code: String, lesson: Lesson): ExecutionResult {
        return when (trackId) {
            TrackId.DATABASE -> SqlSandboxEngine.execute(code)
            TrackId.CSHARP -> CSharpMiniEngine.execute(code)
            TrackId.HTML, TrackId.CSS, TrackId.JS, TrackId.ANGULAR -> ExecutionResult(
                htmlDocument = WebPreviewBuilder.buildHtmlDocument(trackId, code, lesson),
                statusMessage = "تم تحديث المعاينة الحية."
            )
        }
    }
}
