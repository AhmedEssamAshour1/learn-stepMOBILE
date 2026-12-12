package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AppearanceUnlockPolicy
import com.example.ui.theme.LocalCodeFontFamily
import com.example.ui.theme.LocalDesignLanguageSpec
import com.example.ui.theme.StepLearnThemeTokens

/**
 * Calm, motivating ModalBottomSheet opened by tapping the glowing Stars badge on HomeScreen.
 * Summarizes earned stars, streak days, completed lessons, unlocked appearance items,
 * and the closest next unlockable Design Language / Palette / Font milestone.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StarMilestonesSheet(
    learnerName: String,
    totalStars: Int,
    streakDays: Int,
    completedLessonsCount: Int,
    onOpenAppearanceStudio: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extended = StepLearnThemeTokens.colors
    val designSpec = LocalDesignLanguageSpec.current
    val codeFont = LocalCodeFontFamily.current

    val allUnlockables = remember { AppearanceUnlockPolicy.allUnlockables() }
    val unlockedCount = remember(totalStars) {
        allUnlockables.count { AppearanceUnlockPolicy.isUnlocked(it, totalStars) }
    }
    val nextMilestone = remember(totalStars) {
        AppearanceUnlockPolicy.nextMilestone(totalStars)
    }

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
                .padding(bottom = 24.dp)
                .testTag("stars_milestones_sheet"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(extended.hintContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = extended.hint,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "إنجازاتك ومظاهرك",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "مرحباً $learnerName · كل خطوة تفتح لك مظهراً جديداً",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 3 Compact Stats Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MilestoneStatTile(
                    icon = Icons.Filled.Star,
                    value = "$totalStars",
                    label = "نجمة مكتسبة",
                    tint = extended.hint,
                    modifier = Modifier.weight(1f)
                )
                MilestoneStatTile(
                    icon = Icons.Filled.LocalFireDepartment,
                    value = "$streakDays",
                    label = "أيام متتالية",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MilestoneStatTile(
                    icon = Icons.Filled.CheckCircle,
                    value = "$completedLessonsCount",
                    label = "درس مكتمل",
                    tint = extended.success,
                    modifier = Modifier.weight(1f)
                )
            }

            LearnStepDivider(spec = designSpec)

            // Next Unlockable Milestone Card
            if (nextMilestone != null) {
                val remaining = AppearanceUnlockPolicy.starsRemaining(nextMilestone, totalStars)
                val progress = if (nextMilestone.requiredStars > 0) {
                    (totalStars.toFloat() / nextMilestone.requiredStars.toFloat()).coerceIn(0f, 1f)
                } else {
                    1f
                }

                LearnStepSurface(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    borderColor = extended.hint.copy(alpha = 0.45f),
                    accentBorder = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stars_next_milestone_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LockOpen,
                                    contentDescription = null,
                                    tint = extended.hint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "المظهر القادم القريب من الفتح",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = extended.hint
                                )
                            }
                            Text(
                                text = "$totalStars / ${nextMilestone.requiredStars}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = codeFont,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${nextMilestone.category.labelAr}: ${nextMilestone.labelAr}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "متبقّي $remaining ${if (remaining == 1) "نجمة" else "نجوم"} فقط لفتح «${nextMilestone.labelEn}»",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        LinearProgressIndicator(
                            progress = { progress.coerceAtLeast(0.06f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = extended.hint,
                            trackColor = MaterialTheme.colorScheme.surface
                        )
                    }
                }
            } else {
                LearnStepSurface(
                    containerColor = extended.successContainer,
                    borderColor = extended.success.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = extended.success,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "أكملت فتح جميع لغات التصميم والألوان والخطوط! استمتع بالتخصيص الكامل في الاستوديو.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Unlocked Counter Summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "المظاهر المفتوحة حتى الآن",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$unlockedCount / ${allUnlockables.size}",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = codeFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Open Appearance Studio CTA
            LearnStepButton(
                text = "افتح استوديو المظهر الحي",
                leadingIcon = Icons.Filled.AutoAwesome,
                onClick = {
                    onDismiss()
                    onOpenAppearanceStudio()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("stars_sheet_open_studio_btn")
            )
        }
    }
}

@Composable
private fun MilestoneStatTile(
    icon: ImageVector,
    value: String,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val codeFont = LocalCodeFontFamily.current
    val spec = LocalDesignLanguageSpec.current

    LearnStepSurface(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        cornerRadius = spec.buttonCornerRadius,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = codeFont,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
