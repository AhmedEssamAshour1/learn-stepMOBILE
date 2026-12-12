package com.example.ai

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

private val Context.localAiDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "steplearn_local_ai_prefs"
)

/**
 * On-demand downloader for ungated LiteRT-LM `.litertlm` models into `context.filesDir/models/`.
 * Backed by WorkManager + OkHttp with HTTP Range pause/resume, Wi-Fi-only toggle (default ON),
 * file completion verification, and one-tap model deletion to reclaim storage anytime.
 */
class LocalModelDownloadManager(private val context: Context) {

    private val workManager = WorkManager.getInstance(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val wifiOnlyKey = booleanPreferencesKey("local_ai_wifi_only")
    private val preferredModelIdKey = stringPreferencesKey("local_ai_preferred_model_id")

    val wifiOnlyFlow: Flow<Boolean> = context.localAiDataStore.data.map { prefs ->
        prefs[wifiOnlyKey] ?: true
    }

    val preferredModelIdFlow: Flow<String?> = context.localAiDataStore.data.map { prefs ->
        prefs[preferredModelIdKey]
    }

    private val _downloadStates = MutableStateFlow<Map<String, ModelDownloadState>>(emptyMap())
    val downloadStates: StateFlow<Map<String, ModelDownloadState>> = _downloadStates.asStateFlow()

    init {
        refreshDiskStates()
        observeWorkManagerStates()
    }

    fun modelsDirectory(): File = File(context.filesDir, "models").apply { mkdirs() }

    fun modelFileFor(spec: LocalModelSpec): File = File(modelsDirectory(), spec.fileName)

    fun partFileFor(spec: LocalModelSpec): File = File(modelsDirectory(), "${spec.fileName}.part")

    fun installedModelFile(modelId: String): File? {
        val spec = LocalAiCatalog.findById(modelId) ?: return null
        val file = modelFileFor(spec)
        return file.takeIf { it.exists() && it.length() >= MIN_VALID_MODEL_BYTES }
    }

    fun refreshDiskStates() {
        val updated = LocalAiCatalog.allModels.associate { spec ->
            val finalFile = modelFileFor(spec)
            val partFile = partFileFor(spec)
            val existing = _downloadStates.value[spec.id]
            val state = when {
                finalFile.exists() && finalFile.length() >= MIN_VALID_MODEL_BYTES -> ModelDownloadState(
                    modelId = spec.id,
                    status = ModelDownloadStatus.INSTALLED,
                    downloadedBytes = finalFile.length(),
                    totalBytes = finalFile.length(),
                    installedPath = finalFile.absolutePath
                )

                existing?.status == ModelDownloadStatus.DOWNLOADING ||
                    existing?.status == ModelDownloadStatus.QUEUED -> existing

                partFile.exists() && partFile.length() > 0L -> ModelDownloadState(
                    modelId = spec.id,
                    status = ModelDownloadStatus.PAUSED,
                    downloadedBytes = partFile.length(),
                    totalBytes = spec.expectedSizeMb.toLong() * 1024L * 1024L
                )

                else -> ModelDownloadState(
                    modelId = spec.id,
                    status = ModelDownloadStatus.NOT_INSTALLED,
                    downloadedBytes = 0L,
                    totalBytes = spec.expectedSizeMb.toLong() * 1024L * 1024L
                )
            }
            spec.id to state
        }
        _downloadStates.value = updated
    }

    suspend fun setWifiOnly(enabled: Boolean) {
        context.localAiDataStore.edit { it[wifiOnlyKey] = enabled }
    }

    suspend fun setPreferredModelId(modelId: String?) {
        context.localAiDataStore.edit { prefs ->
            if (modelId == null) prefs.remove(preferredModelIdKey)
            else prefs[preferredModelIdKey] = modelId
        }
    }

    fun startOrResumeDownload(spec: LocalModelSpec, wifiOnly: Boolean) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .setRequiresStorageNotLow(true)
            .build()

        val request = OneTimeWorkRequestBuilder<ModelDownloadWorker>()
            .setConstraints(constraints)
            .setInputData(
                workDataOf(
                    ModelDownloadWorker.KEY_MODEL_ID to spec.id,
                    ModelDownloadWorker.KEY_DOWNLOAD_URL to spec.downloadUrl,
                    ModelDownloadWorker.KEY_FILE_NAME to spec.fileName,
                    ModelDownloadWorker.KEY_EXPECTED_MB to spec.expectedSizeMb
                )
            )
            .addTag(workTagFor(spec.id))
            .build()

        val partBytes = partFileFor(spec).takeIf { it.exists() }?.length() ?: 0L
        _downloadStates.update { map ->
            map + (
                spec.id to ModelDownloadState(
                    modelId = spec.id,
                    status = ModelDownloadStatus.QUEUED,
                    downloadedBytes = partBytes,
                    totalBytes = spec.expectedSizeMb.toLong() * 1024L * 1024L
                )
                )
        }

        workManager.enqueueUniqueWork(
            uniqueWorkNameFor(spec.id),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    /**
     * Pauses download cleanly while preserving the `.part` file so Resume continues via HTTP Range.
     */
    fun pauseDownload(spec: LocalModelSpec) {
        workManager.cancelUniqueWork(uniqueWorkNameFor(spec.id))
        val partBytes = partFileFor(spec).takeIf { it.exists() }?.length() ?: 0L
        _downloadStates.update { map ->
            map + (
                spec.id to ModelDownloadState(
                    modelId = spec.id,
                    status = if (partBytes > 0L) ModelDownloadStatus.PAUSED else ModelDownloadStatus.NOT_INSTALLED,
                    downloadedBytes = partBytes,
                    totalBytes = spec.expectedSizeMb.toLong() * 1024L * 1024L
                )
                )
        }
    }

    /**
     * Cancels any active work and deletes both `.litertlm` and `.part` files to reclaim device storage.
     */
    suspend fun deleteModel(spec: LocalModelSpec) {
        workManager.cancelUniqueWork(uniqueWorkNameFor(spec.id))
        withContext(Dispatchers.IO) {
            modelFileFor(spec).delete()
            partFileFor(spec).delete()
        }
        _downloadStates.update { map ->
            map + (
                spec.id to ModelDownloadState(
                    modelId = spec.id,
                    status = ModelDownloadStatus.NOT_INSTALLED,
                    downloadedBytes = 0L,
                    totalBytes = spec.expectedSizeMb.toLong() * 1024L * 1024L
                )
                )
        }
    }

    private fun observeWorkManagerStates() {
        LocalAiCatalog.allModels.forEach { spec ->
            scope.launch {
                workManager.getWorkInfosForUniqueWorkFlow(uniqueWorkNameFor(spec.id))
                    .collectLatest { infos ->
                        val info = infos.firstOrNull() ?: return@collectLatest
                        val finalFile = modelFileFor(spec)
                        val partFile = partFileFor(spec)
                        val defaultTotal = spec.expectedSizeMb.toLong() * 1024L * 1024L

                        val nextState = when (info.state) {
                            WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> ModelDownloadState(
                                modelId = spec.id,
                                status = ModelDownloadStatus.QUEUED,
                                downloadedBytes = partFile.takeIf { it.exists() }?.length() ?: 0L,
                                totalBytes = defaultTotal
                            )

                            WorkInfo.State.RUNNING -> {
                                val dl = info.progress.getLong(ModelDownloadWorker.KEY_DOWNLOADED_BYTES, 0L)
                                val tot = info.progress.getLong(ModelDownloadWorker.KEY_TOTAL_BYTES, defaultTotal)
                                val verifying = info.progress.getBoolean(ModelDownloadWorker.KEY_VERIFYING, false)
                                ModelDownloadState(
                                    modelId = spec.id,
                                    status = if (verifying) ModelDownloadStatus.VERIFYING else ModelDownloadStatus.DOWNLOADING,
                                    downloadedBytes = dl,
                                    totalBytes = tot.coerceAtLeast(1L)
                                )
                            }

                            WorkInfo.State.SUCCEEDED -> {
                                if (finalFile.exists() && finalFile.length() >= MIN_VALID_MODEL_BYTES) {
                                    ModelDownloadState(
                                        modelId = spec.id,
                                        status = ModelDownloadStatus.INSTALLED,
                                        downloadedBytes = finalFile.length(),
                                        totalBytes = finalFile.length(),
                                        installedPath = finalFile.absolutePath
                                    )
                                } else {
                                    ModelDownloadState(
                                        modelId = spec.id,
                                        status = ModelDownloadStatus.FAILED,
                                        errorMessage = "فشل التحقق من اكتمال ملف النموذج."
                                    )
                                }
                            }

                            WorkInfo.State.FAILED -> {
                                val err = info.outputData.getString(ModelDownloadWorker.KEY_ERROR_MSG)
                                    ?: "تعذّر إكمال التحميل. يمكنك الاستئناف من نفس النقطة."
                                ModelDownloadState(
                                    modelId = spec.id,
                                    status = ModelDownloadStatus.FAILED,
                                    downloadedBytes = partFile.takeIf { it.exists() }?.length() ?: 0L,
                                    totalBytes = defaultTotal,
                                    errorMessage = err
                                )
                            }

                            WorkInfo.State.CANCELLED -> {
                                val partBytes = partFile.takeIf { it.exists() }?.length() ?: 0L
                                if (finalFile.exists() && finalFile.length() >= MIN_VALID_MODEL_BYTES) {
                                    ModelDownloadState(
                                        modelId = spec.id,
                                        status = ModelDownloadStatus.INSTALLED,
                                        downloadedBytes = finalFile.length(),
                                        totalBytes = finalFile.length(),
                                        installedPath = finalFile.absolutePath
                                    )
                                } else {
                                    ModelDownloadState(
                                        modelId = spec.id,
                                        status = if (partBytes > 0L) ModelDownloadStatus.PAUSED else ModelDownloadStatus.NOT_INSTALLED,
                                        downloadedBytes = partBytes,
                                        totalBytes = defaultTotal
                                    )
                                }
                            }
                        }

                        _downloadStates.update { it + (spec.id to nextState) }
                    }
            }
        }
    }

    companion object {
        const val MIN_VALID_MODEL_BYTES = 20L * 1024L * 1024L // >= 20MB sanity guard for .litertlm bundles
        private fun uniqueWorkNameFor(modelId: String) = "steplearn_model_dl_$modelId"
        private fun workTagFor(modelId: String) = "model_download_$modelId"
    }
}

/**
 * Resumable WorkManager + OkHttp downloader storing ungated `.litertlm` files strictly inside `filesDir/models/`.
 */
class ModelDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val modelId = inputData.getString(KEY_MODEL_ID) ?: return@withContext Result.failure()
        val url = inputData.getString(KEY_DOWNLOAD_URL) ?: return@withContext Result.failure()
        val fileName = inputData.getString(KEY_FILE_NAME) ?: return@withContext Result.failure()
        val expectedMb = inputData.getInt(KEY_EXPECTED_MB, 500)

        val modelsDir = File(applicationContext.filesDir, "models").apply { mkdirs() }
        val finalFile = File(modelsDir, fileName)
        val partFile = File(modelsDir, "$fileName.part")

        if (finalFile.exists() && finalFile.length() >= LocalModelDownloadManager.MIN_VALID_MODEL_BYTES) {
            return@withContext Result.success(
                workDataOf(KEY_MODEL_ID to modelId, KEY_FINAL_PATH to finalFile.absolutePath)
            )
        }

        val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        var existingBytes = if (partFile.exists()) partFile.length() else 0L

        try {
            val reqBuilder = Request.Builder()
                .url(url)
                .header("User-Agent", "StepLearn-Android/1.0")
            if (existingBytes > 0L) {
                reqBuilder.header("Range", "bytes=$existingBytes-")
            }

            client.newCall(reqBuilder.build()).execute().use { response ->
                // Recover gracefully if server reports 416 Range Not Satisfiable
                if (response.code == 416) {
                    partFile.delete()
                    return@withContext Result.retry()
                }
                if (!response.isSuccessful && response.code != 206) {
                    return@withContext Result.failure(
                        workDataOf(KEY_ERROR_MSG to "رمز استجابة الخادم: ${response.code}")
                    )
                }

                val isResumed = response.code == 206 && existingBytes > 0L
                if (!isResumed) {
                    existingBytes = 0L
                }

                val body = response.body
                    ?: return@withContext Result.failure(workDataOf(KEY_ERROR_MSG to "استجابة فارغة من الخادم."))

                val contentLength = body.contentLength()
                val totalBytes = when {
                    contentLength > 0L -> existingBytes + contentLength
                    else -> expectedMb.toLong() * 1024L * 1024L
                }

                var downloaded = existingBytes
                var lastReported = downloaded
                val buffer = ByteArray(64 * 1024)

                FileOutputStream(partFile, isResumed).use { out ->
                    body.byteStream().use { input ->
                        while (true) {
                            if (isStopped) {
                                out.flush()
                                return@withContext Result.failure(
                                    workDataOf(KEY_ERROR_MSG to "تم إيقاف التحميل مؤقتًا.")
                                )
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            out.write(buffer, 0, read)
                            downloaded += read

                            if (downloaded - lastReported >= 512 * 1024L || downloaded >= totalBytes) {
                                lastReported = downloaded
                                setProgress(
                                    workDataOf(
                                        KEY_DOWNLOADED_BYTES to downloaded,
                                        KEY_TOTAL_BYTES to totalBytes,
                                        KEY_VERIFYING to false
                                    )
                                )
                            }
                        }
                        out.flush()
                    }
                }

                // Verify completeness before atomically promoting `.part` -> `.litertlm`
                setProgress(
                    workDataOf(
                        KEY_DOWNLOADED_BYTES to downloaded,
                        KEY_TOTAL_BYTES to totalBytes,
                        KEY_VERIFYING to true
                    )
                )

                val expectedMin = LocalModelDownloadManager.MIN_VALID_MODEL_BYTES
                val lengthValid = contentLength <= 0L || partFile.length() == existingBytes + contentLength
                if (partFile.length() < expectedMin || !lengthValid) {
                    return@withContext Result.failure(
                        workDataOf(KEY_ERROR_MSG to "الملف غير مكتمل (${partFile.length() / (1024 * 1024)} MB). اضغط استئناف.")
                    )
                }

                if (finalFile.exists()) finalFile.delete()
                val renamed = partFile.renameTo(finalFile)
                if (!renamed) {
                    partFile.copyTo(finalFile, overwrite = true)
                    partFile.delete()
                }

                Result.success(
                    workDataOf(
                        KEY_MODEL_ID to modelId,
                        KEY_FINAL_PATH to finalFile.absolutePath
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                workDataOf(KEY_ERROR_MSG to (e.message ?: "تعذّر الاتصال بخادم النموذج. يمكنك الاستئناف لاحقًا."))
            )
        }
    }

    companion object {
        const val KEY_MODEL_ID = "model_id"
        const val KEY_DOWNLOAD_URL = "download_url"
        const val KEY_FILE_NAME = "file_name"
        const val KEY_EXPECTED_MB = "expected_mb"
        const val KEY_DOWNLOADED_BYTES = "downloaded_bytes"
        const val KEY_TOTAL_BYTES = "total_bytes"
        const val KEY_VERIFYING = "verifying"
        const val KEY_FINAL_PATH = "final_path"
        const val KEY_ERROR_MSG = "error_msg"
    }
}
