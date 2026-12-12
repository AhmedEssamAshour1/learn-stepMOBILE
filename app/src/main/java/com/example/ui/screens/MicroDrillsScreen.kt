package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.ErrorFamily
import com.example.engine.MicroDrillQuestion
import com.example.model.TrackId
import com.example.ui.components.MixedBidiText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppHaptics
import com.example.ui.theme.StepLearnThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 60-Second Rapid Micro-Drills Screen with swipeable challenge cards
 * (Predict Output / Spot Error / Choose Syntax), countdown ring, streak badge, and star rewards.
 */
@Composable
fun MicroDrillsScreen(
    questions: List<MicroDrillQuestion>,
    streakDays: Int,
    onFinishSession: (correctCount: Int, totalAnswered: Int, weakTrack: TrackId?, weakFamily: ErrorFamily?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val haptics = LocalAppHaptics.current
    val extended = StepLearnThemeTokens.colors
    val scope = rememberCoroutineScope()

    var remainingSeconds by remember(questions) { mutableIntStateOf(60) }
    var sessionFinished by remember(questions) { mutableStateOf(false) }
    var reportedSession by remember(questions) { mutableStateOf(false) }
    val selectedAnswers = remember(questions) { mutableStateMapOf<String, Int>() }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { questions.size.coerceAtLeast(1) })

    val correctCount = questions.count { q -> selectedAnswers[q.id] == q.correctIndex }

    LaunchedEffect(sessionFinished, questions) {
        while (!sessionFinished && remainingSeconds > 0) {
            delay(1_000)
            remainingSeconds--
            if (remainingSeconds <= 0) {
                sessionFinished = true
            }
        }
    }

    LaunchedEffect(sessionFinished) {
        if (sessionFinished && !reportedSession) {
            reportedSession = true
            val firstQ = questions.firstOrNull()
            onFinishSession(
                correctCount,
                selectedAnswers.size,
                firstQ?.trackId,
                firstQ?.errorFamily
            )
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Bar: Back + Title + Streak + 60s Ring
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            haptics.navigationTick()
                            onBack()
                        },
                        modifier = Modifier.testTag("micro_drills_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع"
                        )
                    }
                    Column {
                        Text(
                            text = "تحدي الـ 60 ثانية",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "اسحب البطاقات أو أجب بسرعة لكسب النجوم",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Streak Pill
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = extended.hintContainer,
                        border = BorderStroke(1.dp, extended.hint.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = "سلسلة الأيام",
                                tint = extended.hint,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "$streakDays يوم",
                                style = MaterialTheme.typography.labelMedium,
                                color = extended.hint
                            )
                        }
                    }

                    // 60-Second Countdown Ring
                    val ringColor = if (remainingSeconds <= 10) {
                        extended.educationalError
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("micro_drills_timer_ring"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = (remainingSeconds / 60f) * 360f,
                                useCenter = false,
                                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "${remainingSeconds}s",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = ringColor
                        )
                    }
                }
            }

            if (sessionFinished || questions.isEmpty()) {
                // Summary Reward Card
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, extended.success.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("micro_drills_summary_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = extended.hint,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "جولة رائعة!",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "أجبت بشكل صحيح على $correctCount من ${questions.size} بطاقات",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = extended.hintContainer
                            ) {
                                Text(
                                    text = "+$correctCount نجوم مضافة",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = extended.hint,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = extended.successContainer
                            ) {
                                Text(
                                    text = "سلسلة $streakDays يوم نشطة",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = extended.success,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    haptics.navigationTick()
                                    selectedAnswers.clear()
                                    remainingSeconds = 60
                                    sessionFinished = false
                                    reportedSession = false
                                    scope.launch { pagerState.scrollToPage(0) }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("micro_drills_restart_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("جولة جديدة")
                            }
                            Button(
                                onClick = onBack,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("عودة")
                            }
                        }
                    }
                }
            } else {
                // Progress Dots + Score
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "بطاقة ${pagerState.currentPage + 1} من ${questions.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = extended.hint,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$correctCount نجوم",
                            style = MaterialTheme.typography.labelLarge,
                            color = extended.hint
                        )
                    }
                }

                // Swipeable Card Deck (HorizontalPager)
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("micro_drills_pager")
                ) { page ->
                    val q = questions[page]
                    val chosen = selectedAnswers[q.id]
                    val isAnswered = chosen != null

                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Kind + Track Badges
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = q.kind.labelAr,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = q.trackId.accentColor.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = q.trackId.shortCode,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = q.trackId.accentColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            MixedBidiText(
                                text = q.promptAr,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            // Code Snippet Box (Strict LTR + JetBrains Mono)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = extended.codeSurface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = q.codeSnippet,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 13.5.sp,
                                            lineHeight = 21.sp
                                        ),
                                        color = extended.codeInk,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }

                            // Interactive Choice Buttons (minHeight = 48.dp)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                q.options.forEachIndexed { optIdx, optionText ->
                                    val isCorrectOption = optIdx == q.correctIndex
                                    val isChosen = chosen == optIdx
                                    val bgColor = when {
                                        !isAnswered -> MaterialTheme.colorScheme.surfaceVariant
                                        isCorrectOption -> extended.successContainer
                                        isChosen -> extended.educationalErrorContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    }
                                    val borderColor = when {
                                        !isAnswered -> MaterialTheme.colorScheme.outline
                                        isCorrectOption -> extended.success
                                        isChosen -> extended.educationalError
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = bgColor,
                                        border = BorderStroke(1.dp, borderColor),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(enabled = !isAnswered) {
                                                selectedAnswers[q.id] = optIdx
                                                if (optIdx == q.correctIndex) {
                                                    haptics.stepSuccess()
                                                } else {
                                                    haptics.educationalError()
                                                }
                                            }
                                            .testTag("micro_drill_option_${page}_$optIdx")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            MixedBidiText(
                                                text = optionText,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isAnswered && (isCorrectOption || isChosen)) {
                                                Icon(
                                                    imageVector = if (isCorrectOption) {
                                                        Icons.Filled.CheckCircle
                                                    } else {
                                                        Icons.Filled.ErrorOutline
                                                    },
                                                    contentDescription = null,
                                                    tint = if (isCorrectOption) extended.success else extended.educationalError,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (isAnswered) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    MixedBidiText(
                                        text = q.explanationAr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }

                                Button(
                                    onClick = {
                                        haptics.navigationTick()
                                        if (page < questions.lastIndex) {
                                            scope.launch { pagerState.animateScrollToPage(page + 1) }
                                        } else {
                                            sessionFinished = true
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("micro_drill_next_btn")
                                ) {
                                    Text(if (page < questions.lastIndex) "البطاقة التالية" else "عرض النتيجة")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
