package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.CodeDiagnostic
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppHaptics
import com.example.ui.theme.StepLearnThemeTokens

/**
 * Calm, progressive Socratic diagnostic card powered by Tier 0 [SmartCodeCoachEngine].
 * Shows Stage 1 hint -> Stage 2 hint -> Guided Fix Hint (pointing to line/column without leaking the full answer).
 */
@Composable
fun SmartCoachDiagnosticCard(
    diagnostic: CodeDiagnostic,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val extended = StepLearnThemeTokens.colors
    val haptics = LocalAppHaptics.current
    var stage by remember(diagnostic) { mutableIntStateOf(1) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = extended.hintContainer,
        border = BorderStroke(1.dp, extended.hint.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("smart_coach_diagnostic_card")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Psychology,
                        contentDescription = null,
                        tint = extended.hint,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "المدرب الفوري · ${diagnostic.errorFamily.labelAr}",
                        style = MaterialTheme.typography.labelLarge,
                        color = extended.hint
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Text(
                        text = "L${diagnostic.lineNumber}:${diagnostic.column}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = extended.hint,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            // Stage 1 Hint (Arabic or English)
            MixedBidiText(
                text = if (isArabic) diagnostic.arabicHintStage1 else diagnostic.englishHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Stage 2 Progressive Hint
            if (stage >= 2) {
                MixedBidiText(
                    text = diagnostic.arabicHintStage2,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Guided Fix Hint chip (points to location without spoiling full code)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Build,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    MixedBidiText(
                        text = diagnostic.guidedFixHint,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (stage < 2 && isArabic) {
                TextButton(
                    onClick = {
                        haptics.controlTap()
                        stage = 2
                    },
                    modifier = Modifier.testTag("coach_reveal_stage2_btn")
                ) {
                    Text(
                        text = "توضيح أعمق (المرحلة 2)",
                        color = extended.hint,
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
            }
        }
    }
}
