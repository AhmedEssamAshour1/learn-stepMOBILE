package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.DeviceAiProfiler
import com.example.ai.DeviceAiTier
import com.example.ai.LocalAiCatalog
import com.example.ai.LocalModelSpec
import com.example.ai.ModelDownloadState
import com.example.ai.ModelDownloadStatus
import com.example.ai.TutorBackendType
import com.example.ui.LocalAiUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppHaptics
import com.example.ui.theme.StepLearnThemeTokens

/**
 * Local AI & LiteRT-LM Model Management Panel displayed inside ProfileSettingsScreen.
 * Shows DeviceAiProfiler telemetry, Wi-Fi-only switch, Tier 0 status, and on-demand download/pause/resume/activate/delete
 * controls for Qwen3-0.6B and Qwen2.5-1.5B-Instruct stored strictly inside `filesDir/models/`.
 */
@Composable
fun LocalModelManagerCard(
    aiState: LocalAiUiState,
    onRefreshDeviceProfile: () -> Unit,
    onToggleWifiOnly: (Boolean) -> Unit,
    onDownloadOrResume: (LocalModelSpec) -> Unit,
    onPauseDownload: (LocalModelSpec) -> Unit,
    onActivateModel: (LocalModelSpec) -> Unit,
    onUnloadToTier0: () -> Unit,
    onDeleteModel: (LocalModelSpec) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = StepLearnThemeTokens.colors
    val haptics = LocalAppHaptics.current
    var pendingDeleteSpec by remember { mutableStateOf<LocalModelSpec?>(null) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("local_model_manager_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Section Title + Refresh Device Profile
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Psychology,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Column {
                        Text(
                            text = "إدارة الذكاء الاصطناعي المحلي",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "مجاني 100% · مفتوح الأوزان · يعمل بدون إنترنت",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = {
                        haptics.controlTap()
                        onRefreshDeviceProfile()
                    },
                    modifier = Modifier.testTag("refresh_device_profiler_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "تحديث فحص الجهاز",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Hardware Profile Summary
            val profile = aiState.deviceProfile
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "تصنيف جهازك التلقائي",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = extended.successContainer
                        ) {
                            Text(
                                text = profile.recommendedTier.labelAr,
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.success,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HardwareMetricChip(
                            icon = Icons.Filled.Memory,
                            label = "الذاكرة",
                            value = "${profile.availableRamGbLabel} / ${profile.totalRamGbLabel}",
                            modifier = Modifier.weight(1f)
                        )
                        HardwareMetricChip(
                            icon = Icons.Filled.SdStorage,
                            label = "مساحة حرة",
                            value = profile.freeStorageGbLabel,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Wifi,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "الاتصال الحالي: ${profile.networkType.labelAr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = profile.summaryAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Wi-Fi Only Switch (Default ON)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Wifi,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Column {
                        Text(
                            text = "التحميل عبر Wi-Fi فقط",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "يحمي باقة بيانات الهاتف عند تنزيل النماذج العصبية",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = aiState.wifiOnly,
                    onCheckedChange = { enabled ->
                        haptics.navigationTick()
                        onToggleWifiOnly(enabled)
                    },
                    modifier = Modifier.testTag("local_ai_wifi_only_switch")
                )
            }

            // Tier 0 Always-On Strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = extended.successContainer,
                border = BorderStroke(1.dp, extended.success.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "الطبقة 0: SmartCodeCoach + FSRS (0 MB)",
                            style = MaterialTheme.typography.titleSmall,
                            color = extended.success
                        )
                        Text(
                            text = "مفعّلة دائمًا على 100% من الأجهزة (<5ms) وتعمل كحماية فورية.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (aiState.activeBackend != TutorBackendType.TIER_0_INSTANT) {
                        TextButton(onClick = {
                            haptics.controlTap()
                            onUnloadToTier0()
                        }) {
                            Text("استخدمها فقط")
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "نشطة",
                            tint = extended.success,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Neural Models (Tier 1 Qwen3-0.6B + Tier 2 Qwen2.5-1.5B-Instruct)
            LocalAiCatalog.allModels.forEach { spec ->
                val dlState = aiState.downloadStates[spec.id] ?: ModelDownloadState(modelId = spec.id)
                val isLoaded = aiState.loadedModelId == spec.id &&
                    aiState.activeBackend != TutorBackendType.TIER_0_INSTANT
                val isRecommended = profile.recommendedModel?.id == spec.id
                val supportedByRam = DeviceAiProfiler.isModelSupportedOnDevice(profile, spec)
                val enoughStorage = DeviceAiProfiler.hasEnoughStorageFor(profile, spec)

                NeuralModelItemCard(
                    spec = spec,
                    downloadState = dlState,
                    isLoaded = isLoaded,
                    isLoadingModel = aiState.isLoadingModel,
                    activeBackend = aiState.activeBackend,
                    isRecommended = isRecommended,
                    supportedByRam = supportedByRam,
                    enoughStorage = enoughStorage,
                    isLowTierDevice = profile.recommendedTier == DeviceAiTier.LOW_TIER_INSTANT,
                    onDownloadOrResume = {
                        haptics.controlTap()
                        onDownloadOrResume(spec)
                    },
                    onPause = {
                        haptics.controlTap()
                        onPauseDownload(spec)
                    },
                    onActivate = {
                        haptics.stepSuccess()
                        onActivateModel(spec)
                    },
                    onRequestDelete = {
                        haptics.controlTap()
                        pendingDeleteSpec = spec
                    }
                )
            }

            if (aiState.lastErrorAr != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = extended.hintContainer,
                    border = BorderStroke(1.dp, extended.hint.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = aiState.lastErrorAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.hint,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }

    pendingDeleteSpec?.let { spec ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSpec = null },
            title = { Text("حذف النموذج المحلي") },
            text = {
                Text("سيتم حذف ملف «${spec.shortName}» من ذاكرة التطبيق لتحرير ${spec.sizeLabelAr}، وستستمر الطبقة 0 الفورية بالعمل كالمعتاد.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.educationalError()
                        onDeleteModel(spec)
                        pendingDeleteSpec = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.educationalError,
                        contentColor = extended.onEducationalError
                    )
                ) {
                    Text("حذف الملف")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSpec = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun HardwareMetricChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun NeuralModelItemCard(
    spec: LocalModelSpec,
    downloadState: ModelDownloadState,
    isLoaded: Boolean,
    isLoadingModel: Boolean,
    activeBackend: TutorBackendType,
    isRecommended: Boolean,
    supportedByRam: Boolean,
    enoughStorage: Boolean,
    isLowTierDevice: Boolean,
    onDownloadOrResume: () -> Unit,
    onPause: () -> Unit,
    onActivate: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val extended = StepLearnThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (isLoaded) 1.5.dp else 1.dp,
            color = if (isLoaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("model_card_${spec.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = spec.displayNameAr,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${spec.sizeLabelAr} · ${spec.licenseLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val badgeText = when {
                    isLoaded -> activeBackend.labelAr
                    isRecommended -> "موصى به"
                    else -> "خيار متقدم"
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isLoaded) extended.successContainer else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLoaded) extended.success else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = spec.descriptionAr,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!supportedByRam || isLowTierDevice) {
                Text(
                    text = "تنبيه الذاكرة: يتطلب هذا النموذج ${spec.minRamMb / 1024}GB RAM على الأقل. يُنصح بالاكتفاء بالطبقة 0 الفورية على هذا الجهاز.",
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.hint
                )
            } else if (!enoughStorage && downloadState.status != ModelDownloadStatus.INSTALLED) {
                Text(
                    text = "المساحة الحرة الحالية قد لا تكفي (يُفضّل توفر ${spec.minFreeStorageMb} MB حرة).",
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.hint
                )
            }

            // Progress Bar for active/paused downloads
            if (downloadState.status == ModelDownloadStatus.DOWNLOADING ||
                downloadState.status == ModelDownloadStatus.PAUSED ||
                downloadState.status == ModelDownloadStatus.QUEUED ||
                downloadState.status == ModelDownloadStatus.VERIFYING
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = downloadState.status.labelAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${downloadState.downloadedMb} / ${downloadState.totalMb.coerceAtLeast(spec.expectedSizeMb)} MB",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LinearProgressIndicator(
                        progress = { downloadState.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (downloadState.status == ModelDownloadStatus.FAILED && !downloadState.errorMessage.isNullOrBlank()) {
                Text(
                    text = downloadState.errorMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.educationalError
                )
            }

            // Action Buttons Row (48dp touch height)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (downloadState.status) {
                    ModelDownloadStatus.NOT_INSTALLED, ModelDownloadStatus.FAILED -> {
                        Button(
                            onClick = onDownloadOrResume,
                            enabled = supportedByRam && !isLowTierDevice,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("download_model_btn_${spec.id}")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (downloadState.downloadedBytes > 0L) "استئناف التحميل" else "تحميل النموذج")
                        }
                    }

                    ModelDownloadStatus.QUEUED, ModelDownloadStatus.DOWNLOADING -> {
                        OutlinedButton(
                            onClick = onPause,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pause_model_btn_${spec.id}")
                        ) {
                            Icon(Icons.Filled.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إيقاف مؤقت")
                        }
                    }

                    ModelDownloadStatus.PAUSED -> {
                        Button(
                            onClick = onDownloadOrResume,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("resume_model_btn_${spec.id}")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("استئناف")
                        }
                        OutlinedButton(
                            onClick = onRequestDelete,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف الملف المؤقت", modifier = Modifier.size(18.dp))
                        }
                    }

                    ModelDownloadStatus.VERIFYING -> {
                        Button(
                            onClick = {},
                            enabled = false,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("جارٍ التحقق من سلامة الملف...")
                        }
                    }

                    ModelDownloadStatus.INSTALLED -> {
                        Button(
                            onClick = onActivate,
                            enabled = !isLoaded && !isLoadingModel,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("activate_model_btn_${spec.id}")
                        ) {
                            Text(
                                when {
                                    isLoaded -> "مفعّل الآن"
                                    isLoadingModel -> "جارٍ التهيئة..."
                                    else -> "تفعيل النموذج"
                                }
                            )
                        }
                        OutlinedButton(
                            onClick = onRequestDelete,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = extended.educationalError),
                            border = BorderStroke(1.dp, extended.educationalError.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("delete_model_btn_${spec.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "حذف النموذج لتحرير المساحة",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
