package com.example.ai

import com.example.engine.CodeDiagnostic
import com.example.model.ExecutionResult
import com.example.model.TrackId

enum class DeviceAiTier(
    val id: String,
    val labelAr: String,
    val subtitleAr: String
) {
    LOW_TIER_INSTANT(
        id = "low",
        labelAr = "الطبقة 0 (فوري · 0 MB)",
        subtitleAr = "يعمل بمحرك SmartCodeCoach الفوري (<5ms) بدون إجهاد الذاكرة."
    ),
    STANDARD_TIER_LITE(
        id = "standard",
        labelAr = "الطبقة 1 (عصبي خفيف · Qwen3-0.6B)",
        subtitleAr = "مناسب لأغلب هواتف أندرويد (4–6 GB RAM) لشرح الأخطاء بعربية طبيعية."
    ),
    PRO_TIER_ADVANCED(
        id = "pro",
        labelAr = "الطبقة 2 (عصبي متقدم · 6GB+ RAM)",
        subtitleAr = "يدعم Qwen3-0.6B الخفيف وخيار Qwen2.5-1.5B-Instruct للشروحات العميقة."
    )
}

enum class NetworkTransportType(val labelAr: String) {
    WIFI("واي فاي (Wi-Fi)"),
    CELLULAR("بيانات الهاتف"),
    OFFLINE("غير متصل")
}

data class LocalModelSpec(
    val id: String,
    val displayNameAr: String,
    val shortName: String,
    val tier: DeviceAiTier,
    val repoId: String,
    val fileName: String,
    val downloadUrl: String,
    val expectedSizeMb: Int,
    val sizeLabelAr: String,
    val minRamMb: Long,
    val minFreeStorageMb: Long,
    val licenseLabel: String,
    val descriptionAr: String
)

object LocalAiCatalog {

    val QWEN3_0_6B = LocalModelSpec(
        id = "qwen3-0.6b",
        displayNameAr = "Qwen3-0.6B (المدرب العربي الخفيف)",
        shortName = "Qwen3-0.6B",
        tier = DeviceAiTier.STANDARD_TIER_LITE,
        repoId = "litert-community/Qwen3-0.6B",
        fileName = "Qwen3-0.6B.litertlm",
        downloadUrl = "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/Qwen3-0.6B.litertlm",
        expectedSizeMb = 586,
        sizeLabelAr = "~474–586 MB",
        minRamMb = 3_584L,
        minFreeStorageMb = 950L,
        licenseLabel = "Apache 2.0 · مفتوح بدون تسجيل",
        descriptionAr = "موصى به لأغلب الأجهزة (4GB+ RAM). يشرح أخطاء المسارات الستة بعربية طبيعية متدفقة دون كشف الحل الكامل."
    )

    val QWEN25_1_5B = LocalModelSpec(
        id = "qwen2.5-1.5b",
        displayNameAr = "Qwen2.5-1.5B-Instruct (المتقدم)",
        shortName = "Qwen2.5-1.5B",
        tier = DeviceAiTier.PRO_TIER_ADVANCED,
        repoId = "litert-community/Qwen2.5-1.5B-Instruct",
        fileName = "Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.litertlm",
        downloadUrl = "https://huggingface.co/litert-community/Qwen2.5-1.5B-Instruct/resolve/main/Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.litertlm",
        expectedSizeMb = 1_150,
        sizeLabelAr = "~1.1 GB",
        minRamMb = 6_144L,
        minFreeStorageMb = 1_800L,
        licenseLabel = "Apache 2.0 · مفتوح بدون تسجيل",
        descriptionAr = "خيار متقدم لهواتف 6GB+ RAM لشروحات أعمق لمفاهيم C# وAngular 22 Signals واستعلامات SQL المركّبة."
    )

    val allModels: List<LocalModelSpec> = listOf(QWEN3_0_6B, QWEN25_1_5B)

    fun findById(id: String?): LocalModelSpec? = allModels.firstOrNull { it.id == id }
}

data class DeviceAiProfile(
    val totalRamMb: Long = 4_096L,
    val availableRamMb: Long = 1_800L,
    val freeStorageMb: Long = 4_096L,
    val networkType: NetworkTransportType = NetworkTransportType.OFFLINE,
    val recommendedTier: DeviceAiTier = DeviceAiTier.STANDARD_TIER_LITE,
    val recommendedModel: LocalModelSpec? = LocalAiCatalog.QWEN3_0_6B,
    val summaryAr: String = ""
) {
    val totalRamGbLabel: String
        get() = "%.1f GB".format(totalRamMb / 1024.0)

    val availableRamGbLabel: String
        get() = "%.1f GB".format(availableRamMb / 1024.0)

    val freeStorageGbLabel: String
        get() = "%.1f GB".format(freeStorageMb / 1024.0)
}

enum class ModelDownloadStatus(val labelAr: String) {
    NOT_INSTALLED("غير محمّل"),
    QUEUED("في انتظار الاتصال"),
    DOWNLOADING("جارٍ التحميل..."),
    PAUSED("متوقف مؤقتًا"),
    VERIFYING("جارٍ التحقق من الملف..."),
    INSTALLED("جاهز بدون إنترنت"),
    FAILED("تعذّر التحميل")
}

data class ModelDownloadState(
    val modelId: String,
    val status: ModelDownloadStatus = ModelDownloadStatus.NOT_INSTALLED,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val installedPath: String? = null,
    val errorMessage: String? = null
) {
    val progressFraction: Float
        get() = when {
            status == ModelDownloadStatus.INSTALLED -> 1f
            totalBytes > 0L -> (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }

    val downloadedMb: Int
        get() = (downloadedBytes / (1024L * 1024L)).toInt()

    val totalMb: Int
        get() = (totalBytes / (1024L * 1024L)).toInt()
}

enum class TutorBackendType(val labelAr: String) {
    TIER_0_INSTANT("الطبقة 0 · فوري (0 MB)"),
    LITERT_GPU("LiteRT-LM · تسريع GPU"),
    LITERT_CPU("LiteRT-LM · معالج CPU")
}

enum class TutorQuickAction(val id: String, val labelAr: String) {
    EXPLAIN_ERROR("explain_error", "اشرح خطئي"),
    NEXT_STEP_HINT("next_step_hint", "تلميح خطوة تالية"),
    DIFFERENT_EXAMPLE("different_example", "مثال مختلف"),
    FREE_QUESTION("free_question", "اسأل سؤالاً")
}

data class TutorChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val backendTag: String = "",
    val isStreaming: Boolean = false,
    val isFallbackToTier0: Boolean = false
)

data class TutorLessonContext(
    val trackId: TrackId,
    val lessonId: String,
    val lessonTitle: String,
    val lessonConcept: String,
    val stepTitle: String,
    val stepObjective: String,
    val stepInstruction: String,
    val expectedSolution: String?,
    val studentCode: String,
    val diagnostic: CodeDiagnostic?,
    val executionResult: ExecutionResult?
)
