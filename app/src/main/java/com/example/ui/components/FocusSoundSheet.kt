package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.engine.AmbientSoundType
import com.example.ui.FocusSessionUiState
import com.example.ui.theme.LocalAppHaptics
import com.example.ui.theme.LocalCodeFontFamily
import com.example.ui.theme.LocalDesignLanguageSpec
import com.example.ui.theme.StepLearnThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusSoundSheet(
    focusState: FocusSessionUiState,
    onSelectDuration: (Int) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onToggleSound: (AmbientSoundType) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalAppHaptics.current
    val extended = StepLearnThemeTokens.colors
    val designSpec = LocalDesignLanguageSpec.current
    val codeFont = LocalCodeFontFamily.current
    val context = LocalContext.current

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Service runs smoothly regardless of notification grant
    }

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = focusState.progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450),
        label = "focus_ring_progress"
    )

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
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "جلسة التركيز والأصوات الهادئة",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "مؤقت هادئ مع خلاط 5 أصوات طبيعية بدون إنترنت",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (focusState.completedSessions > 0) {
                    Surface(
                        shape = RoundedCornerShape(designSpec.chipCornerRadius),
                        color = extended.successContainer
                    ) {
                        Text(
                            text = "${focusState.completedSessions} جلسة",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = extended.success,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Duration Chips: 5 min / 12 min
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(5, 12).forEach { mins ->
                    LearnStepChip(
                        label = "$mins دقائق",
                        selected = focusState.selectedMinutes == mins,
                        onClick = { onSelectDuration(mins) },
                        modifier = Modifier.testTag("focus_duration_$mins")
                    )
                }
            }

            // Animated Focus Ring
            val trackColor = MaterialTheme.colorScheme.surfaceVariant
            val ringColor = MaterialTheme.colorScheme.primary
            val secondaryRing = MaterialTheme.colorScheme.secondary

            Box(
                modifier = Modifier.size(168.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(168.dp)) {
                    val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke
                    )
                    drawArc(
                        color = if (focusState.isRunning) ringColor else secondaryRing,
                        startAngle = -90f,
                        sweepAngle = (animatedProgress * 360f).coerceAtLeast(if (focusState.isRunning) 4f else 0f),
                        useCenter = false,
                        style = stroke
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = focusState.formattedTime,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = codeFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 32.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (focusState.isRunning) "قيد التركيز" else "جاهز للبدء",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Timer Controls
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LearnStepButton(
                    text = if (focusState.isRunning) "إيقاف مؤقت" else "ابدأ الجلسة",
                    leadingIcon = if (focusState.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    style = LearnStepButtonStyle.PRIMARY,
                    onClick = {
                        haptics.stepSuccess()
                        if (!focusState.isRunning) requestNotificationPermissionIfNeeded()
                        onToggleTimer()
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("focus_start_pause_btn")
                )

                LearnStepSurface(
                    cornerRadius = designSpec.buttonCornerRadius,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    onClick = {
                        haptics.controlTap()
                        onResetTimer()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("focus_reset_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "إعادة ضبط المؤقت",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(22.dp)
                            .align(Alignment.Center)
                    )
                }
            }

            LearnStepDivider(spec = designSpec)

            // 5-Channel Ambient Sound Mixer
            LearnStepSurface(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "خلاط أصوات التركيز (5 أصوات)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AmbientSoundType.entries.take(3).forEach { sound ->
                            val active = sound in focusState.activeSounds
                            LearnStepChip(
                                label = sound.labelAr,
                                selected = active,
                                leadingIcon = soundIcon(sound),
                                onClick = { onToggleSound(sound) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sound_chip_${sound.id}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AmbientSoundType.entries.drop(3).forEach { sound ->
                            val active = sound in focusState.activeSounds
                            LearnStepChip(
                                label = sound.labelAr,
                                selected = active,
                                leadingIcon = soundIcon(sound),
                                onClick = { onToggleSound(sound) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sound_chip_${sound.id}")
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    // Volume Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "مستوى الصوت",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Slider(
                            value = focusState.volume,
                            onValueChange = onVolumeChange,
                            valueRange = 0f..1f,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sound_volume_slider")
                        )
                        Text(
                            text = "${(focusState.volume * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = codeFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private fun soundIcon(type: AmbientSoundType): ImageVector = when (type) {
    AmbientSoundType.WHITE -> Icons.Filled.GraphicEq
    AmbientSoundType.BROWN -> Icons.Filled.Waves
    AmbientSoundType.RAIN -> Icons.Filled.WaterDrop
    AmbientSoundType.FOREST -> Icons.Filled.Forest
    AmbientSoundType.CAFE -> Icons.Filled.Coffee
}
