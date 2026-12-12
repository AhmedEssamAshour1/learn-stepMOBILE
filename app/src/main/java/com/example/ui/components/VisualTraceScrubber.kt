package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.TraceFrame
import com.example.model.TrackId
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppHaptics
import com.example.ui.theme.StepLearnThemeTokens
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Mobile-first Visual Trace Scrubber allowing learners to scrub line-by-line through C#, JS,
 * and SQL query execution with live variable change highlighting and auto-play.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VisualTraceScrubber(
    trackId: TrackId,
    frames: List<TraceFrame>,
    modifier: Modifier = Modifier
) {
    if (frames.isEmpty()) return

    val haptics = LocalAppHaptics.current
    val extended = StepLearnThemeTokens.colors
    var currentIndex by remember(frames) { mutableIntStateOf(0) }
    var isAutoPlaying by remember(frames) { mutableStateOf(false) }

    val safeIdx = currentIndex.coerceIn(0, frames.lastIndex)
    val frame = frames[safeIdx]

    LaunchedEffect(isAutoPlaying, safeIdx, frames.size) {
        if (isAutoPlaying) {
            delay(1_150)
            if (safeIdx < frames.lastIndex) {
                currentIndex = safeIdx + 1
            } else {
                isAutoPlaying = false
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("visual_trace_scrubber")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(trackId.accentColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timeline,
                            contentDescription = null,
                            tint = trackId.accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "التتبّع البصري للتنفيذ",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "خطوة ${safeIdx + 1} من ${frames.size} · السطر ${frame.lineNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = trackId.shortCode,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Active Code Line Spotlight (Strict LTR)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = extended.codeSurface,
                border = BorderStroke(1.dp, extended.codeAccent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = extended.codeAccent.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "L${frame.lineNumber}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = extended.codeAccent,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = frame.codeLine,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 13.sp
                            ),
                            color = extended.codeInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Arabic Explanation of Active Execution Frame
            MixedBidiText(
                text = frame.explanationAr,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Live Variables & Memory Watch (Changed Variables Highlighted!)
            if (frame.variables.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "حالة المتغيرات والذاكرة في هذه الخطوة:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        frame.variables.forEach { (key, value) ->
                            val isChanged = key in frame.changedKeys
                            val chipBg by animateColorAsState(
                                targetValue = if (isChanged) {
                                    extended.successContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                label = "traceVarBg"
                            )
                            val chipBorder = if (isChanged) {
                                extended.success
                            } else {
                                MaterialTheme.colorScheme.outline
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = chipBg,
                                border = BorderStroke(if (isChanged) 1.5.dp else 1.dp, chipBorder),
                                modifier = Modifier.testTag("trace_var_$key")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "$key =",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (isChanged) extended.success else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Touch Scrubber Slider + Prev / Auto-Play / Next Controls
            if (frames.size > 1) {
                Slider(
                    value = safeIdx.toFloat(),
                    onValueChange = { raw ->
                        isAutoPlaying = false
                        val nextIdx = raw.roundToInt().coerceIn(0, frames.lastIndex)
                        if (nextIdx != safeIdx) {
                            haptics.navigationTick()
                            currentIndex = nextIdx
                        }
                    },
                    valueRange = 0f..frames.lastIndex.toFloat(),
                    steps = (frames.size - 2).coerceAtLeast(0),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trace_scrubber_slider")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = {
                        isAutoPlaying = false
                        haptics.controlTap()
                        currentIndex = (safeIdx - 1).coerceAtLeast(0)
                    },
                    enabled = safeIdx > 0,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("trace_prev_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.NavigateBefore,
                        contentDescription = "الخطوة السابقة"
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Surface(
                    onClick = {
                        haptics.controlTap()
                        if (!isAutoPlaying && safeIdx >= frames.lastIndex) {
                            currentIndex = 0
                        }
                        isAutoPlaying = !isAutoPlaying
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("trace_autoplay_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isAutoPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isAutoPlaying) "إيقاف التشغيل التلقائي" else "تشغيل تلقائي",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isAutoPlaying) "إيقاف" else "تشغيل تلقائي",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                FilledTonalIconButton(
                    onClick = {
                        isAutoPlaying = false
                        haptics.controlTap()
                        currentIndex = (safeIdx + 1).coerceAtMost(frames.lastIndex)
                    },
                    enabled = safeIdx < frames.lastIndex,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("trace_next_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                        contentDescription = "الخطوة التالية"
                    )
                }
            }
        }
    }
}
