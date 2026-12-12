package com.example.ai

import android.app.ActivityManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.StatFs
import java.io.File

/**
 * Profiles Android hardware capabilities (total/available RAM, free internal storage, and network type)
 * to recommend the safest free on-device AI tier without stressing low-memory devices.
 */
object DeviceAiProfiler {

    const val LOW_TIER_MAX_RAM_MB = 3_584L // < 3.5 GB -> Tier 0 Instant only
    const val PRO_TIER_MIN_RAM_MB = 6_144L // >= 6.0 GB -> Pro Tier (optional 1.5B model)

    fun profile(context: Context): DeviceAiProfile {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        val totalRamMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(1_024L)
        val availableRamMb = (memInfo.availMem / (1024L * 1024L)).coerceAtLeast(256L)

        val modelsDir = File(context.filesDir, "models").apply { mkdirs() }
        val freeStorageMb = runCatching {
            val stat = StatFs(modelsDir.absolutePath)
            stat.availableBytes / (1024L * 1024L)
        }.getOrDefault(1_024L)

        val networkType = detectNetworkType(context)

        return classifyDevice(
            totalRamMb = totalRamMb,
            availableRamMb = availableRamMb,
            freeStorageMb = freeStorageMb,
            networkType = networkType
        )
    }

    /**
     * Pure deterministic classifier used both at runtime and in JVM unit tests.
     */
    fun classifyDevice(
        totalRamMb: Long,
        availableRamMb: Long,
        freeStorageMb: Long,
        networkType: NetworkTransportType
    ): DeviceAiProfile {
        val tier = when {
            totalRamMb < LOW_TIER_MAX_RAM_MB -> DeviceAiTier.LOW_TIER_INSTANT
            totalRamMb >= PRO_TIER_MIN_RAM_MB -> DeviceAiTier.PRO_TIER_ADVANCED
            else -> DeviceAiTier.STANDARD_TIER_LITE
        }

        val recommendedModel = when (tier) {
            DeviceAiTier.LOW_TIER_INSTANT -> null
            DeviceAiTier.STANDARD_TIER_LITE -> LocalAiCatalog.QWEN3_0_6B
            DeviceAiTier.PRO_TIER_ADVANCED -> LocalAiCatalog.QWEN3_0_6B
        }

        val summaryAr = when (tier) {
            DeviceAiTier.LOW_TIER_INSTANT ->
                "ذاكرة جهازك (${"%.1f".format(totalRamMb / 1024.0)} GB) مثالية للطبقة 0 الفورية (0 MB) لضمان سرعة عالية دون استهلاك الذاكرة."
            DeviceAiTier.STANDARD_TIER_LITE ->
                "جهازك (${"%.1f".format(totalRamMb / 1024.0)} GB RAM) يدعم النموذج العربي الخفيف Qwen3-0.6B محليًا بالكامل مع تسريع GPU/CPU تلقائي."
            DeviceAiTier.PRO_TIER_ADVANCED ->
                "جهازك (${"%.1f".format(totalRamMb / 1024.0)} GB RAM) يدعم Qwen3-0.6B الخفيف وكذلك نموذج Qwen2.5-1.5B المتقدم للشروحات العميقة."
        }

        return DeviceAiProfile(
            totalRamMb = totalRamMb,
            availableRamMb = availableRamMb,
            freeStorageMb = freeStorageMb,
            networkType = networkType,
            recommendedTier = tier,
            recommendedModel = recommendedModel,
            summaryAr = summaryAr
        )
    }

    fun hasEnoughStorageFor(profile: DeviceAiProfile, spec: LocalModelSpec): Boolean {
        return profile.freeStorageMb >= spec.minFreeStorageMb
    }

    fun isModelSupportedOnDevice(profile: DeviceAiProfile, spec: LocalModelSpec): Boolean {
        return profile.totalRamMb >= spec.minRamMb
    }

    private fun detectNetworkType(context: Context): NetworkTransportType {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return NetworkTransportType.OFFLINE
            val active = cm.activeNetwork ?: return NetworkTransportType.OFFLINE
            val caps = cm.getNetworkCapabilities(active) ?: return NetworkTransportType.OFFLINE
            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkTransportType.WIFI
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkTransportType.CELLULAR
                else -> NetworkTransportType.OFFLINE
            }
        }.getOrDefault(NetworkTransportType.OFFLINE)
    }
}
