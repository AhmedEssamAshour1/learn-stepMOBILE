package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ai.ArabicSocraticPromptBuilder
import com.example.ai.LocalAiCatalog
import com.example.ai.TutorBackendType
import com.example.ai.TutorChatMessage
import com.example.ai.TutorQuickAction
import com.example.ui.LocalAiUiState
import com.example.ui.theme.LocalAppHaptics
import com.example.ui.theme.StepLearnThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalCoachBottomSheet(
    lessonTitle: String,
    stepTitle: String,
    aiState: LocalAiUiState,
    onTriggerQuickAction: (TutorQuickAction) -> Unit,
    onAskQuestion: (String) -> Unit,
    onStopGeneration: () -> Unit,
    onClearChat: () -> Unit,
    onOpenModelManager: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extended = StepLearnThemeTokens.colors
    val haptics = LocalAppHaptics.current
    val context = LocalContext.current
    val listState = rememberLazyListState()

    var showQuestionInput by rememberSaveable { mutableStateOf(false) }
    var questionText by rememberSaveable { mutableStateOf("") }
    var isVoiceListening by remember { mutableStateOf(false) }
    var voiceStatusNotice by remember { mutableStateOf<String?>(null) }
    var selectedVoiceLocale by remember { mutableStateOf(VoiceLocaleOption.AR_EG) }

    val voiceController = remember(context) {
        VoiceQuestionController(
            context = context,
            onPartialText = { partial -> questionText = partial.take(200) },
            onFinalText = { spoken ->
                questionText = spoken.take(200)
                voiceStatusNotice = null
            },
            onListeningChanged = { active -> isVoiceListening = active },
            onError = { msg -> voiceStatusNotice = msg }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceStatusNotice = null
            voiceController.startListening(selectedVoiceLocale)
        } else {
            voiceStatusNotice = "لم يتم منح صلاحية الميكروفون؛ يمكنك كتابة سؤالك نصيًا كالمعتاد."
        }
    }

    DisposableEffect(Unit) {
        onDispose { voiceController.stopListening() }
    }

    fun toggleVoiceDictation() {
        if (isVoiceListening) {
            voiceController.stopListening()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            voiceStatusNotice = null
            voiceController.startListening(selectedVoiceLocale)
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val userTurnCount = aiState.chatMessages.count { it.isUser }
    val remainingTurns = (ArabicSocraticPromptBuilder.MAX_STUDENT_QUESTIONS_PER_LESSON - userTurnCount)
        .coerceAtLeast(0)

    LaunchedEffect(aiState.chatMessages.size, aiState.chatMessages.lastOrNull()?.text?.length) {
        if (aiState.chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(aiState.chatMessages.lastIndex)
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            onStopGeneration()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
                .testTag("local_coach_bottom_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Model status + Manage button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(extended.successContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Psychology,
                            contentDescription = null,
                            tint = extended.success,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "المدرب المحلي السقراطي",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = aiState.engineStatusAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.success,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (aiState.chatMessages.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                haptics.controlTap()
                                onClearChat()
                            },
                            modifier = Modifier.testTag("coach_clear_chat_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "بدء محادثة جديدة",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                haptics.navigationTick()
                                onDismiss()
                                onOpenModelManager()
                            }
                            .testTag("coach_open_model_manager_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "إدارة النموذج المحلي",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "النموذج",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Active backend + lesson context strip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Memory,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        val loadedName = LocalAiCatalog.findById(aiState.loadedModelId)?.shortName
                        val backendLabel = if (loadedName != null && aiState.activeBackend != TutorBackendType.TIER_0_INSTANT) {
                            "$loadedName · ${aiState.activeBackend.labelAr}"
                        } else {
                            aiState.activeBackend.labelAr
                        }
                        Text(
                            text = backendLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = "أسئلة متبقية: $remainingTurns/${ArabicSocraticPromptBuilder.MAX_STUDENT_QUESTIONS_PER_LESSON}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 4 Quick Action Buttons (2x2 thumb-friendly grid, 48dp height)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickCoachActionTile(
                        label = TutorQuickAction.EXPLAIN_ERROR.labelAr,
                        icon = Icons.Filled.BugReport,
                        enabled = !aiState.isStreaming && remainingTurns > 0,
                        onClick = {
                            haptics.controlTap()
                            onTriggerQuickAction(TutorQuickAction.EXPLAIN_ERROR)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("coach_action_explain_error")
                    )
                    QuickCoachActionTile(
                        label = TutorQuickAction.NEXT_STEP_HINT.labelAr,
                        icon = Icons.Filled.Lightbulb,
                        enabled = !aiState.isStreaming && remainingTurns > 0,
                        onClick = {
                            haptics.controlTap()
                            onTriggerQuickAction(TutorQuickAction.NEXT_STEP_HINT)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("coach_action_next_hint")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickCoachActionTile(
                        label = TutorQuickAction.DIFFERENT_EXAMPLE.labelAr,
                        icon = Icons.Filled.AutoAwesome,
                        enabled = !aiState.isStreaming && remainingTurns > 0,
                        onClick = {
                            haptics.controlTap()
                            onTriggerQuickAction(TutorQuickAction.DIFFERENT_EXAMPLE)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("coach_action_diff_example")
                    )
                    QuickCoachActionTile(
                        label = TutorQuickAction.FREE_QUESTION.labelAr,
                        icon = Icons.Filled.QuestionAnswer,
                        enabled = remainingTurns > 0,
                        highlighted = showQuestionInput,
                        onClick = {
                            haptics.controlTap()
                            showQuestionInput = !showQuestionInput
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("coach_action_ask_question")
                    )
                }
            }

            if (aiState.isStreaming) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(
                        onClick = {
                            haptics.controlTap()
                            onStopGeneration()
                        },
                        modifier = Modifier.testTag("coach_stop_streaming_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.StopCircle,
                            contentDescription = "إيقاف التوليد",
                            tint = extended.educationalError,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("إيقاف", color = extended.educationalError)
                    }
                }
            }

            // Conversation Feed
            if (aiState.chatMessages.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extended.surfaceLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "مرتبط الآن بدرس: $lessonTitle",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        MixedBidiText(
                            text = "الخطوة الحالية: «$stepTitle». اختر أحد الأزرار الأربعة أعلاه ليوجّهك المدرب خطوة بخطوة بدون كشف الحل الكامل.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 300.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(aiState.chatMessages, key = { it.id }) { msg ->
                        TutorMessageBubble(message = msg)
                    }
                }
            }

            // Optional Free-Form Socratic Question Bar + Built-in Free SpeechRecognizer Mic
            AnimatedVisibility(visible = showQuestionInput) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VoiceLocaleOption.entries.forEach { locale ->
                            FilterChip(
                                selected = selectedVoiceLocale == locale,
                                onClick = {
                                    haptics.navigationTick()
                                    selectedVoiceLocale = locale
                                },
                                label = { Text(locale.labelAr, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("voice_locale_${locale.tag}")
                            )
                        }
                    }

                    if (isVoiceListening) {
                        Text(
                            text = "جارٍ الاستماع لصوتك (${selectedVoiceLocale.labelAr})... تحدّث الآن",
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.success
                        )
                    } else if (!voiceStatusNotice.isNullOrBlank()) {
                        Text(
                            text = voiceStatusNotice!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.hint
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isVoiceListening) extended.educationalErrorContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (isVoiceListening) extended.educationalError else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !aiState.isStreaming && remainingTurns > 0) {
                                    haptics.controlTap()
                                    toggleVoiceDictation()
                                }
                                .testTag("coach_voice_mic_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isVoiceListening) Icons.Filled.MicOff else Icons.Filled.Mic,
                                    contentDescription = if (isVoiceListening) "إيقاف الإملاء الصوتي" else "اسأل بالصوت",
                                    tint = if (isVoiceListening) extended.educationalError else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = questionText,
                            onValueChange = { questionText = it.take(200) },
                            placeholder = {
                                Text(
                                    text = if (remainingTurns > 0) "اكتب أو انطق سؤالك حول هذه الخطوة..." else "وصلت للحد الأقصى (4 أسئلة للخطوة)",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            enabled = !aiState.isStreaming && remainingTurns > 0,
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("coach_question_input")
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (!aiState.isStreaming && questionText.isNotBlank() && remainingTurns > 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(
                                    enabled = !aiState.isStreaming && questionText.isNotBlank() && remainingTurns > 0
                                ) {
                                    haptics.controlTap()
                                    voiceController.stopListening()
                                    val q = questionText.trim()
                                    questionText = ""
                                    onAskQuestion(q)
                                }
                                .testTag("coach_send_question_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "إرسال السؤال",
                                    tint = if (!aiState.isStreaming && questionText.isNotBlank() && remainingTurns > 0) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCoachActionTile(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TutorMessageBubble(message: TutorChatMessage) {
    val extended = StepLearnThemeTokens.colors
    val containerColor = if (message.isUser) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        extended.surfaceLow
    }
    val borderColor = if (message.isUser) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.outline
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (message.isUser) "أنت" else "مدرب خطوة",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (message.isUser) MaterialTheme.colorScheme.primary else extended.success
                )
                if (!message.isUser && message.backendTag.isNotBlank()) {
                    Text(
                        text = if (message.isStreaming) "${message.backendTag} · يكتب..." else message.backendTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            MixedBidiText(
                text = if (message.isStreaming && message.text.isBlank()) "جارٍ تحليل كودك محليًا..." else message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (message.isFallbackToTier0) {
                Text(
                    text = "تم التوجيه السريع عبر الطبقة 0 الفورية لضمان دقة عربية كاملة.",
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.hint
                )
            }
        }
    }
}
