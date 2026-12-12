package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import com.example.ui.theme.AppearanceUnlockPolicy
import com.example.ui.theme.CodeFontFamily
import com.example.ui.theme.ColorPalette
import com.example.ui.theme.DesignLanguage
import com.example.ui.theme.LayoutDensityOption
import com.example.ui.theme.LocalCodeFontFamily
import com.example.ui.theme.LocalDesignLanguageSpec
import com.example.ui.theme.StepLearnTheme
import com.example.ui.theme.StepLearnThemeTokens
import com.example.ui.theme.UiFontFamily
import com.example.ui.theme.UnlockableAppearance

/**
 * Interactive miniature lesson card rendered inside an isolated [StepLearnTheme] so learners can
 * immediately preview any combination of Design Language, Color Palette, UI Font, Code Font,
 * Font Scale, Layout Density, and RTL/LTR direction — including locked items ("Try Before Unlock").
 */
@Composable
fun LiveAppearancePreviewCard(
    previewDesign: DesignLanguage,
    previewPalette: ColorPalette,
    previewUiFont: UiFontFamily,
    previewCodeFont: CodeFontFamily,
    previewFontScale: Float,
    previewDensity: LayoutDensityOption,
    previewIsRtl: Boolean,
    earnedStars: Int,
    lockedPreviewItem: UnlockableAppearance?,
    onResetLockedPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_appearance_preview_container"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Isolated live theme preview stage
        StepLearnTheme(
            themeMode = previewPalette,
            designLanguage = previewDesign,
            fontOption = previewUiFont,
            codeFontOption = previewCodeFont,
            fontScale = previewFontScale,
            density = previewDensity,
            isRtl = previewIsRtl,
            hapticsEnabled = false
        ) {
            val previewColors = StepLearnThemeTokens.colors
            val previewCodeFamily = LocalCodeFontFamily.current
            val previewSpec = LocalDesignLanguageSpec.current

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .padding(10.dp)
                    .testTag("live_appearance_preview_card")
            ) {
                LearnStepCard(
                    accentBorder = true,
                    contentPadding = PaddingValues((12f * previewSpec.contentPaddingScale).dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Header: Track + step pill & stars badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(previewSpec.chipCornerRadius))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (previewIsRtl) "الخطوة 2 من 5 · JS" else "Step 2 of 5 · JS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = if (previewSpec.useMonospaceAccents) {
                                        previewCodeFamily
                                    } else {
                                        MaterialTheme.typography.labelSmall.fontFamily
                                    },
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = previewColors.hint,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (previewIsRtl) "$earnedStars نجمة" else "$earnedStars Stars",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = previewColors.hint
                            )
                        }
                    }

                    // Arabic Title + Mixed Arabic/Code explanation
                    Text(
                        text = if (previewIsRtl) {
                            "بناء بطاقة تفاعلية خطوة بخطوة"
                        } else {
                            "Build an Interactive Card Step-by-Step"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    MixedBidiText(
                        text = if (previewIsRtl) {
                            "عدّل قيمة `signal(1)` داخل <h2> ثم اضغط تشغيل لمشاهدة النتيجة فورًا."
                        } else {
                            "Update `signal(1)` inside <h2> and press Run to inspect live output."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Strict LTR Code Line using chosen CodeFontFamily
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Surface(
                            shape = RoundedCornerShape(previewSpec.buttonCornerRadius.coerceAtMost(12.dp)),
                            color = previewColors.codeSurface,
                            border = BorderStroke(
                                width = previewSpec.borderWidth.coerceAtMost(1.5.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "const progress = signal(72); // ${previewCodeFont.labelEn}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = previewCodeFamily,
                                    fontSize = (12.5f * previewFontScale).sp
                                ),
                                color = previewColors.codeAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }

                    // Bottom Row: Action Button + Live Progress Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LearnStepButton(
                            text = if (previewIsRtl) "تشغيل" else "Run",
                            onClick = {},
                            leadingIcon = Icons.Filled.PlayArrow,
                            modifier = Modifier.testTag("preview_sample_run_btn")
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = previewDesign.labelAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "72%",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = previewCodeFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = previewColors.success
                                )
                            }
                            LinearProgressIndicator(
                                progress = { 0.72f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = previewColors.success,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Try-Before-Unlock Status Bar (shown only when previewing a locked option)
        if (lockedPreviewItem != null) {
            val extended = StepLearnThemeTokens.colors
            val remaining = AppearanceUnlockPolicy.starsRemaining(lockedPreviewItem, earnedStars)
            val progressRatio = if (lockedPreviewItem.requiredStars > 0) {
                (earnedStars.toFloat() / lockedPreviewItem.requiredStars.toFloat()).coerceIn(0f, 1f)
            } else {
                1f
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = extended.hintContainer,
                border = BorderStroke(1.dp, extended.hint.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("try_before_unlock_banner")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = extended.hint,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "مقفل · تبقّى $remaining نجوم لفتح «${lockedPreviewItem.labelAr}»",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = extended.hint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        TextButton(
                            onClick = onResetLockedPreview,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("reset_locked_preview_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                tint = extended.hint,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "رجوع للمطبّق",
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.hint
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { progressRatio },
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = extended.hint,
                            trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                        )
                        Text(
                            text = "$earnedStars / ${lockedPreviewItem.requiredStars} نجمة",
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.hint
                        )
                    }
                }
            }
        }
    }
}
