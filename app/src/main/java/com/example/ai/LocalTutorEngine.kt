package com.example.ai

import android.content.Context
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.Executors

/**
 * Abstraction for the offline on-device Socratic coding tutor.
 * Supports streaming chunks (`Flow<String>`), immediate cancellation, GPU-with-CPU fallback,
 * and guaranteed Tier 0 instant fallback when no neural model is loaded.
 */
interface LocalTutorEngine {
    val activeBackend: StateFlow<TutorBackendType>
    val loadedModelId: StateFlow<String?>
    val isLoadingModel: StateFlow<Boolean>
    val engineStatusAr: StateFlow<String>

    suspend fun loadModel(spec: LocalModelSpec, modelFile: File): Result<TutorBackendType>

    fun streamTutorReply(
        context: TutorLessonContext,
        action: TutorQuickAction,
        userQuestion: String? = null
    ): Flow<String>

    fun cancelActiveGeneration()

    suspend fun unload()

    fun shutdown()
}

/**
 * Production LiteRT-LM on-device tutor engine:
 * - Runs all native `Engine` / `Conversation` calls on a dedicated single-thread executor guarded by a `Mutex`.
 * - Attempts `Backend.GPU()` first and transparently falls back to `Backend.CPU()` on any device without OpenCL/GPU support.
 * - Never closes an `Engine` whose `initialize()` threw.
 * - Cancels streaming cleanly via `conversation.cancelProcess()` when a lesson step changes or the coroutine is cancelled.
 * - Applies [ArabicSocraticPromptBuilder] grounding & safety validation, falling back seamlessly to Tier 0 if generation fails.
 */
class LiteRtLocalTutorEngine(private val appContext: Context) : LocalTutorEngine {

    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "steplearn-litert-lm").apply { isDaemon = true }
    }
    private val engineDispatcher = executor.asCoroutineDispatcher()
    private val lifecycleScope = CoroutineScope(SupervisorJob() + engineDispatcher)
    private val mutex = Mutex()

    private var engine: Engine? = null
    private var activeConversation: Conversation? = null
    @Volatile
    private var isStreaming = false

    private val _activeBackend = MutableStateFlow(TutorBackendType.TIER_0_INSTANT)
    override val activeBackend: StateFlow<TutorBackendType> = _activeBackend.asStateFlow()

    private val _loadedModelId = MutableStateFlow<String?>(null)
    override val loadedModelId: StateFlow<String?> = _loadedModelId.asStateFlow()

    private val _isLoadingModel = MutableStateFlow(false)
    override val isLoadingModel: StateFlow<Boolean> = _isLoadingModel.asStateFlow()

    private val _engineStatusAr = MutableStateFlow("الطبقة 0 الفورية نشطة (0 MB)")
    override val engineStatusAr: StateFlow<String> = _engineStatusAr.asStateFlow()

    override suspend fun loadModel(spec: LocalModelSpec, modelFile: File): Result<TutorBackendType> {
        return withContext(engineDispatcher) {
            mutex.withLock {
                if (!modelFile.exists() || modelFile.length() < LocalModelDownloadManager.MIN_VALID_MODEL_BYTES) {
                    return@withLock Result.failure(IllegalStateException("ملف النموذج غير موجود أو غير مكتمل."))
                }
                if (_loadedModelId.value == spec.id && engine != null) {
                    return@withLock Result.success(_activeBackend.value)
                }

                _isLoadingModel.value = true
                _engineStatusAr.value = "جارٍ تهيئة ${spec.shortName} محليًا..."
                releaseInternal()

                // 1) Try GPU acceleration first; if initialization fails, never call close() on failed engine -> fallback to CPU
                val gpuEngine = tryInitializeBackend(modelFile, Backend.GPU())
                if (gpuEngine != null) {
                    engine = gpuEngine
                    _loadedModelId.value = spec.id
                    _activeBackend.value = TutorBackendType.LITERT_GPU
                    _engineStatusAr.value = "${spec.shortName} جاهز (تسريع GPU · بدون إنترنت)"
                    _isLoadingModel.value = false
                    return@withLock Result.success(TutorBackendType.LITERT_GPU)
                }

                // 2) Safe automatic fallback to CPU backend
                _engineStatusAr.value = "التحويل التلقائي لمعالج CPU لتشغيل ${spec.shortName}..."
                val cpuEngine = tryInitializeBackend(modelFile, Backend.CPU())
                if (cpuEngine != null) {
                    engine = cpuEngine
                    _loadedModelId.value = spec.id
                    _activeBackend.value = TutorBackendType.LITERT_CPU
                    _engineStatusAr.value = "${spec.shortName} جاهز (معالج CPU · بدون إنترنت)"
                    _isLoadingModel.value = false
                    return@withLock Result.success(TutorBackendType.LITERT_CPU)
                }

                // 3) Graceful fallback to Tier 0 Instant
                _loadedModelId.value = null
                _activeBackend.value = TutorBackendType.TIER_0_INSTANT
                _engineStatusAr.value = "تعذّر تحميل النموذج — تم تفعيل الطبقة 0 الفورية بأمان"
                _isLoadingModel.value = false
                Result.failure(IllegalStateException("تعذّر تهيئة LiteRT-LM على GPU وCPU؛ الطبقة 0 الفورية مستمرة بالعمل."))
            }
        }
    }

    private fun tryInitializeBackend(modelFile: File, backend: Backend): Engine? {
        return runCatching {
            val config = EngineConfig(
                modelPath = modelFile.absolutePath,
                backend = backend,
                cacheDir = appContext.cacheDir.path
            )
            // Only return engine after initialize() succeeds so failed engines are never closed
            Engine(config).also { it.initialize() }
        }.getOrNull()
    }

    override fun streamTutorReply(
        context: TutorLessonContext,
        action: TutorQuickAction,
        userQuestion: String?
    ): Flow<String> = flow {
        val loadedEngine = engine
        if (loadedEngine == null) {
            // Instant 0MB Tier 0 Socratic reply streamed smoothly word-by-word
            val fallback = ArabicSocraticPromptBuilder.buildTier0FallbackReply(context, action, userQuestion)
            streamTextSmoothly(fallback).forEach { chunk ->
                emit(chunk)
                delay(18)
            }
            return@flow
        }

        val prompt = ArabicSocraticPromptBuilder.buildPrompt(context, action, userQuestion)
        val rawAccumulator = StringBuilder()
        var streamedVisibleLength = 0
        var neuralSucceeded = false

        mutex.withLock {
            val currentEngine = engine ?: return@withLock
            var conversation: Conversation? = null
            try {
                isStreaming = true
                conversation = currentEngine.createConversation(
                    ConversationConfig(
                        systemInstruction = Contents.of(ArabicSocraticPromptBuilder.systemInstruction),
                        samplerConfig = SamplerConfig(
                            topK = 24,
                            topP = 0.90,
                            temperature = 0.35
                        )
                    )
                )
                activeConversation = conversation

                conversation.sendMessageAsync(prompt).collect { message ->
                    val piece = message.toString()
                    rawAccumulator.append(piece)

                    // Stream clean visible Arabic text while hiding any Qwen3 <think>...</think> tags
                    val visible = ArabicSocraticPromptBuilder.stripReasoningTags(rawAccumulator.toString())
                    if (visible.length > streamedVisibleLength) {
                        val delta = visible.substring(streamedVisibleLength)
                        streamedVisibleLength = visible.length
                        emit(delta)
                    }
                }
                neuralSucceeded = true
            } catch (e: CancellationException) {
                runCatching { conversation?.cancelProcess() }
                throw e
            } catch (_: Exception) {
                neuralSucceeded = false
            } finally {
                isStreaming = false
                runCatching { conversation?.close() }
                if (activeConversation === conversation) {
                    activeConversation = null
                }
            }
        }

        // Strict Arabic Socratic quality & anti-solution-leak gate
        val validation = ArabicSocraticPromptBuilder.validateArabicTutorOutput(
            rawOutput = rawAccumulator.toString(),
            expectedSolution = context.expectedSolution
        )
        if (!neuralSucceeded || !validation.isValid) {
            val safeFallback = ArabicSocraticPromptBuilder.buildTier0FallbackReply(context, action, userQuestion)
            emit("$FALLBACK_REPLACE_SENTINEL$safeFallback")
        }
    }.flowOn(engineDispatcher)

    override fun cancelActiveGeneration() {
        if (isStreaming) {
            lifecycleScope.launch {
                runCatching { activeConversation?.cancelProcess() }
            }
        }
    }

    override suspend fun unload() {
        withContext(engineDispatcher) {
            mutex.withLock {
                releaseInternal()
                _loadedModelId.value = null
                _activeBackend.value = TutorBackendType.TIER_0_INSTANT
                _engineStatusAr.value = "الطبقة 0 الفورية نشطة (0 MB)"
            }
        }
    }

    override fun shutdown() {
        lifecycleScope.launch {
            mutex.withLock {
                releaseInternal()
            }
            executor.shutdown()
        }.invokeOnCompletion {
            lifecycleScope.cancel()
        }
    }

    private suspend fun releaseInternal() {
        while (isStreaming) {
            runCatching { activeConversation?.cancelProcess() }
            delay(80)
        }
        runCatching { activeConversation?.close() }
        activeConversation = null
        runCatching { engine?.close() }
        engine = null
    }

    companion object {
        /**
         * Sentinel emitted when the neural safety gate rejects a reply (e.g., solution leak or poor Arabic)
         * so the ViewModel seamlessly replaces the streamed buffer with the verified Tier 0 Socratic reply.
         */
        const val FALLBACK_REPLACE_SENTINEL = "\u0000TIER0_REPLACE\u0000"

        internal fun streamTextSmoothly(text: String): List<String> {
            if (text.isBlank()) return emptyList()
            val words = text.split(Regex("(?<=\\s)"))
            return words.chunked(3).map { it.joinToString("") }
        }
    }
}

/**
 * Pure Kotlin deterministic Tier 0 tutor engine used as an ultra-fast fallback and in JVM unit tests.
 */
class Tier0FallbackTutorEngine : LocalTutorEngine {
    override val activeBackend: StateFlow<TutorBackendType> = MutableStateFlow(TutorBackendType.TIER_0_INSTANT)
    override val loadedModelId: StateFlow<String?> = MutableStateFlow(null)
    override val isLoadingModel: StateFlow<Boolean> = MutableStateFlow(false)
    override val engineStatusAr: StateFlow<String> = MutableStateFlow("الطبقة 0 الفورية نشطة (0 MB)")

    override suspend fun loadModel(spec: LocalModelSpec, modelFile: File): Result<TutorBackendType> {
        return Result.success(TutorBackendType.TIER_0_INSTANT)
    }

    override fun streamTutorReply(
        context: TutorLessonContext,
        action: TutorQuickAction,
        userQuestion: String?
    ): Flow<String> = flow {
        val reply = ArabicSocraticPromptBuilder.buildTier0FallbackReply(context, action, userQuestion)
        LiteRtLocalTutorEngine.streamTextSmoothly(reply).forEach { emit(it) }
    }

    override fun cancelActiveGeneration() = Unit
    override suspend fun unload() = Unit
    override fun shutdown() = Unit
}
