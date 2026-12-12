package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.LearnerState
import com.example.ui.theme.LocalAppHaptics
import com.example.ui.theme.LocalCodeFontFamily
import com.example.ui.theme.LocalDesignLanguageSpec
import com.example.ui.theme.StepLearnThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSyncSheet(
    learnerState: LearnerState,
    onSwitchOrCreateProfile: (String) -> Unit,
    onExportBackupJson: () -> String,
    onImportBackupJson: (String, (Result<Int>) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalAppHaptics.current
    val extended = StepLearnThemeTokens.colors
    val designSpec = LocalDesignLanguageSpec.current
    val codeFont = LocalCodeFontFamily.current
    val clipboard = LocalClipboardManager.current

    var newProfileName by remember { mutableStateOf("") }
    var importText by remember { mutableStateOf("") }
    var showImportBox by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isErrorStatus by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Column {
                        Text(
                            text = "ملفات المتعلّمين والنسخ الاحتياطي",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "كل ملف يحتفظ بتقدّمه ومسوداته ونجومه بشكل مستقل",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Active Summary Strip
            LearnStepSurface(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                cornerRadius = designSpec.buttonCornerRadius,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الملف النشط: ${learnerState.learnerName}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = extended.hint,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${learnerState.earnedStars} نجمة · ${learnerState.completedLessonIds.size} درس",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = if (designSpec.useMonospaceAccents) codeFont else MaterialTheme.typography.labelMedium.fontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = extended.hint
                        )
                    }
                }
            }

            // Switch Existing Profiles
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                learnerState.availableProfiles.forEach { profile ->
                    LearnStepChip(
                        label = profile,
                        selected = profile == learnerState.learnerName,
                        onClick = { onSwitchOrCreateProfile(profile) },
                        modifier = Modifier.testTag("sheet_profile_chip_$profile")
                    )
                }
            }

            // Add New Learner Inline
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newProfileName,
                    onValueChange = { newProfileName = it },
                    placeholder = { Text("اسم متعلّم جديد...") },
                    singleLine = true,
                    shape = RoundedCornerShape(designSpec.buttonCornerRadius),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_new_profile_input")
                )
                LearnStepButton(
                    text = "إضافة",
                    leadingIcon = Icons.Filled.Add,
                    onClick = {
                        if (newProfileName.isNotBlank()) {
                            haptics.stepSuccess()
                            onSwitchOrCreateProfile(newProfileName)
                            statusMessage = "تم إنشاء وتفعيل الملف «${newProfileName.trim()}»"
                            isErrorStatus = false
                            newProfileName = ""
                        }
                    },
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("sheet_add_profile_btn")
                )
            }

            LearnStepDivider(spec = designSpec)

            // Backup & Restore Actions
            LearnStepSurface(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "النسخ الاحتياطي المحلي للتقدّم",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LearnStepButton(
                            text = "نسخ التقدّم",
                            leadingIcon = Icons.Filled.ContentCopy,
                            style = LearnStepButtonStyle.OUTLINED,
                            onClick = {
                                val json = onExportBackupJson()
                                clipboard.setText(AnnotatedString(json))
                                statusMessage = "تم نسخ نسخة التقدّم الاحتياطية (JSON) إلى الحافظة."
                                isErrorStatus = false
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("backup_copy_btn")
                        )

                        LearnStepButton(
                            text = "استعادة نسخة",
                            leadingIcon = Icons.Filled.CloudDownload,
                            style = LearnStepButtonStyle.OUTLINED,
                            onClick = {
                                showImportBox = !showImportBox
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("backup_restore_toggle_btn")
                        )
                    }

                    if (showImportBox) {
                        OutlinedTextField(
                            value = importText,
                            onValueChange = { importText = it },
                            placeholder = { Text("ألصق نص النسخة الاحتياطية (JSON) هنا...") },
                            minLines = 3,
                            maxLines = 5,
                            shape = RoundedCornerShape(designSpec.buttonCornerRadius),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("backup_import_input")
                        )
                        LearnStepButton(
                            text = "تأكيد الاستعادة",
                            onClick = {
                                onImportBackupJson(importText) { result ->
                                    result.onSuccess { count ->
                                        haptics.stepSuccess()
                                        statusMessage = "تمت استعادة التقدّم بنجاح ($count درس مكتمل)."
                                        isErrorStatus = false
                                        importText = ""
                                        showImportBox = false
                                    }.onFailure {
                                        haptics.educationalError()
                                        statusMessage = "صيغة النسخة الاحتياطية غير صالحة. تأكد من لصق JSON كامل."
                                        isErrorStatus = true
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("backup_import_confirm_btn")
                        )
                    }

                    if (statusMessage != null) {
                        LearnStepSurface(
                            cornerRadius = designSpec.buttonCornerRadius.coerceAtMost(10.dp),
                            containerColor = if (isErrorStatus) extended.educationalErrorContainer else extended.successContainer,
                            borderColor = if (isErrorStatus) extended.educationalError.copy(alpha = 0.45f) else extended.success.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = statusMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isErrorStatus) extended.educationalError else extended.success,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
