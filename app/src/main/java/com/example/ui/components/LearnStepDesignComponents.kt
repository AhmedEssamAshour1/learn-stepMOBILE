package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DesignLanguageSpec
import com.example.ui.theme.LocalAppHaptics
import com.example.ui.theme.LocalCodeFontFamily
import com.example.ui.theme.LocalDesignLanguageSpec
import com.example.ui.theme.StepLearnThemeTokens

enum class LearnStepButtonStyle {
    PRIMARY,
    TONAL,
    OUTLINED
}

/**
 * Core design-language-aware surface primitive for Learn Step.
 * Automatically adapts corner geometry, borders, Neo-Brutalist 4dp hard offset shadows,
 * Liquid Glass RenderEffect blur (Android 12+ with translucent fallback), Tactile Clay dual
 * shadows, Swiss Editorial 0.5dp hairlines, and Cyber Bento borders from [LocalDesignLanguageSpec].
 */
@Composable
fun LearnStepSurface(
    modifier: Modifier = Modifier,
    spec: DesignLanguageSpec = LocalDesignLanguageSpec.current,
    cornerRadius: Dp = spec.cardCornerRadius,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color? = null,
    accentBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val extended = StepLearnThemeTokens.colors
    val shape = RoundedCornerShape(cornerRadius)
    val effectiveBorderColor = borderColor ?: when {
        accentBorder -> MaterialTheme.colorScheme.primary
        spec.useHardOffsetShadow -> MaterialTheme.colorScheme.onSurface.copy(
            alpha = if (extended.isLight) 0.90f else 0.78f
        )
        spec.useMonospaceAccents -> MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
        spec.useSoftDualShadow -> MaterialTheme.colorScheme.onSurface.copy(
            alpha = if (extended.isLight) 0.10f else 0.14f
        )
        else -> MaterialTheme.colorScheme.outline
    }

    val hardShadowColor = if (accentBorder) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (extended.isLight) 0.92f else 0.85f)
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = if (extended.isLight) 0.86f else 0.62f)
    }

    val interactionSource = remember { MutableInteractionSource() }
    val clickModifier = if (onClick != null) {
        Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.Button,
                onClick = onClick
            )
    } else {
        Modifier
    }

    when {
        // NEO_BRUTALISM: Crisp bold border + solid 4dp hard offset shadow
        spec.useHardOffsetShadow -> {
            val shadowOffset = spec.hardShadowOffset
            Box(
                modifier = modifier
                    .padding(end = shadowOffset, bottom = shadowOffset)
                    .drawBehind {
                        val offsetPx = shadowOffset.toPx()
                        val radiusPx = cornerRadius.toPx()
                        drawRoundRect(
                            color = hardShadowColor,
                            topLeft = Offset(offsetPx, offsetPx),
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(radiusPx, radiusPx)
                        )
                    }
                    .clip(shape)
                    .background(containerColor, shape)
                    .border(BorderStroke(spec.borderWidth, effectiveBorderColor), shape)
                    .then(clickModifier)
            ) {
                CompositionLocalProvider(LocalContentColor provides contentColor) {
                    content()
                }
            }
        }

        // LIQUID_GLASS: Frosted RenderEffect blur layer on Android 12+ with high-contrast scrim fallback
        spec.useGlassEffect -> {
            val glassTintAlpha = if (extended.isLight) 0.76f else 0.62f
            val fallbackAlpha = if (extended.isLight) 0.90f else 0.82f
            val primaryGlow = MaterialTheme.colorScheme.primary
            val highlightColor = if (extended.isLight) Color.White else Color.White.copy(alpha = 0.34f)
            val glassBorderBrush = Brush.linearGradient(
                colors = listOf(
                    highlightColor,
                    effectiveBorderColor.copy(alpha = 0.36f),
                    primaryGlow.copy(alpha = if (accentBorder) 0.55f else 0.22f)
                )
            )

            Box(
                modifier = modifier
                    .clip(shape)
                    .border(spec.borderWidth, glassBorderBrush, shape)
                    .then(clickModifier)
            ) {
                // Dedicated frosted backdrop layer so foreground typography remains razor-sharp
                val backdropModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            renderEffect = BlurEffect(
                                radiusX = 20f,
                                radiusY = 20f,
                                edgeTreatment = TileMode.Clamp
                            )
                        }
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    containerColor.copy(alpha = glassTintAlpha),
                                    containerColor.copy(alpha = (glassTintAlpha - 0.10f).coerceAtLeast(0.45f))
                                )
                            )
                        )
                } else {
                    Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    containerColor.copy(alpha = fallbackAlpha),
                                    containerColor.copy(alpha = (fallbackAlpha - 0.08f).coerceAtLeast(0.68f))
                                )
                            )
                        )
                }

                Box(modifier = backdropModifier)

                // Subtle top specular highlight band
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (extended.isLight) 0.32f else 0.09f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                CompositionLocalProvider(LocalContentColor provides contentColor) {
                    content()
                }
            }
        }

        // TACTILE_CLAY: Soft dual-shadow claymorphic surface (light top-start rim + soft bottom-end depth)
        spec.useSoftDualShadow -> {
            val topLight = if (extended.isLight) {
                Color.White.copy(alpha = 0.85f)
            } else {
                Color.White.copy(alpha = 0.11f)
            }
            val bottomDepth = if (extended.isLight) {
                Color(0xFF0A241A).copy(alpha = 0.12f)
            } else {
                Color.Black.copy(alpha = 0.42f)
            }
            val clayPadding = 3.dp

            Box(
                modifier = modifier
                    .padding(clayPadding)
                    .drawBehind {
                        val radiusPx = cornerRadius.toPx()
                        val shiftPx = 3.dp.toPx()
                        drawRoundRect(
                            color = bottomDepth,
                            topLeft = Offset(shiftPx, shiftPx),
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(radiusPx, radiusPx)
                        )
                        drawRoundRect(
                            color = topLight,
                            topLeft = Offset(-shiftPx * 0.55f, -shiftPx * 0.55f),
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(radiusPx, radiusPx)
                        )
                    }
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                containerColor,
                                containerColor.copy(alpha = 0.94f)
                            )
                        ),
                        shape
                    )
                    .border(
                        width = spec.borderWidth,
                        brush = Brush.verticalGradient(listOf(topLight, effectiveBorderColor)),
                        shape = shape
                    )
                    .then(clickModifier)
            ) {
                CompositionLocalProvider(LocalContentColor provides contentColor) {
                    content()
                }
            }
        }

        // MATERIAL_EXPRESSIVE, SWISS_EDITORIAL, CYBER_BENTO
        else -> {
            Surface(
                modifier = modifier.then(
                    if (onClick != null) Modifier.defaultMinSize(minHeight = 48.dp) else Modifier
                ),
                shape = shape,
                color = containerColor,
                contentColor = contentColor,
                tonalElevation = spec.tonalElevation,
                border = if (spec.borderWidth > 0.dp) {
                    BorderStroke(spec.borderWidth, effectiveBorderColor)
                } else {
                    null
                }
            ) {
                Box(modifier = if (onClick != null) clickModifier else Modifier) {
                    content()
                }
            }
        }
    }
}

/**
 * Design-language-aware card wrapper applying scaled internal padding and optional hairline accents.
 */
@Composable
fun LearnStepCard(
    modifier: Modifier = Modifier,
    spec: DesignLanguageSpec = LocalDesignLanguageSpec.current,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color? = null,
    accentBorder: Boolean = false,
    contentPadding: PaddingValues? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val scaledPad = (16f * spec.contentPaddingScale).dp
    val resolvedPadding = contentPadding ?: PaddingValues(scaledPad)

    CompositionLocalProvider(LocalDesignLanguageSpec provides spec) {
        LearnStepSurface(
            modifier = modifier,
            spec = spec,
            cornerRadius = spec.cardCornerRadius,
            containerColor = containerColor,
            contentColor = contentColor,
            borderColor = borderColor,
            accentBorder = accentBorder,
            onClick = onClick,
            enabled = enabled
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(resolvedPadding),
                verticalArrangement = Arrangement.spacedBy((10f * spec.contentPaddingScale).dp),
                content = content
            )
        }
    }
}

/**
 * Design-language-aware button with guaranteed 48dp minimum touch target, ripple feedback,
 * and automatic haptic confirmation via [LocalAppHaptics].
 */
@Composable
fun LearnStepButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: LearnStepButtonStyle = LearnStepButtonStyle.PRIMARY,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    spec: DesignLanguageSpec = LocalDesignLanguageSpec.current
) {
    val haptics = LocalAppHaptics.current
    val containerColor = when (style) {
        LearnStepButtonStyle.PRIMARY -> MaterialTheme.colorScheme.primary
        LearnStepButtonStyle.TONAL -> MaterialTheme.colorScheme.primaryContainer
        LearnStepButtonStyle.OUTLINED -> Color.Transparent
    }
    val contentColor = when (style) {
        LearnStepButtonStyle.PRIMARY -> MaterialTheme.colorScheme.onPrimary
        LearnStepButtonStyle.TONAL -> MaterialTheme.colorScheme.onPrimaryContainer
        LearnStepButtonStyle.OUTLINED -> MaterialTheme.colorScheme.primary
    }
    val borderColor = when (style) {
        LearnStepButtonStyle.PRIMARY -> if (spec.useHardOffsetShadow) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
        }
        LearnStepButtonStyle.TONAL -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        LearnStepButtonStyle.OUTLINED -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    }

    val buttonSpec = if (spec.useHardOffsetShadow) {
        spec.copy(hardShadowOffset = 3.dp)
    } else {
        spec
    }

    LearnStepSurface(
        modifier = modifier.defaultMinSize(minHeight = 48.dp),
        spec = buttonSpec,
        cornerRadius = spec.buttonCornerRadius,
        containerColor = if (enabled) containerColor else containerColor.copy(alpha = 0.45f),
        contentColor = if (enabled) contentColor else contentColor.copy(alpha = 0.6f),
        borderColor = borderColor,
        accentBorder = style == LearnStepButtonStyle.PRIMARY && spec.useMonospaceAccents,
        onClick = {
            haptics.controlTap()
            onClick()
        },
        enabled = enabled
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Design-language-aware selectable chip with guaranteed 48dp interactive touch target,
 * automatic monospace accenting for technical tags in Cyber Bento / Neo-Brutalism, and haptics.
 */
@Composable
fun LearnStepChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    isTechnicalCodeLabel: Boolean = false,
    enabled: Boolean = true,
    spec: DesignLanguageSpec = LocalDesignLanguageSpec.current
) {
    val haptics = LocalAppHaptics.current
    val extended = StepLearnThemeTokens.colors
    val shape = RoundedCornerShape(spec.chipCornerRadius)
    val containerColor = when {
        selected -> MaterialTheme.colorScheme.primaryContainer
        spec.useGlassEffect -> MaterialTheme.colorScheme.surfaceVariant.copy(
            alpha = if (extended.isLight) 0.78f else 0.58f
        )
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderColor = when {
        selected -> MaterialTheme.colorScheme.primary
        spec.useHardOffsetShadow -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
        spec.useMonospaceAccents -> MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
        else -> MaterialTheme.colorScheme.outline
    }
    val borderWidth = if (selected) {
        spec.borderWidth.coerceAtLeast(1.5.dp)
    } else {
        spec.borderWidth
    }

    val codeFont = LocalCodeFontFamily.current
    val chipLabelStyle = if (isTechnicalCodeLabel && spec.useMonospaceAccents) {
        MaterialTheme.typography.labelMedium.copy(
            fontFamily = codeFont,
            fontWeight = FontWeight.SemiBold
        )
    } else {
        MaterialTheme.typography.labelMedium.copy(
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }

    val interactionSource = remember { MutableInteractionSource() }
    val hardOffset = if (spec.useHardOffsetShadow) 2.dp else 0.dp
    val hardShadowColor = MaterialTheme.colorScheme.onSurface.copy(
        alpha = if (extended.isLight) 0.85f else 0.58f
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .padding(end = hardOffset, bottom = hardOffset)
            .then(
                if (spec.useHardOffsetShadow) {
                    Modifier.drawBehind {
                        val offsetPx = hardOffset.toPx()
                        val rPx = spec.chipCornerRadius.toPx().coerceAtMost(size.height / 2f)
                        drawRoundRect(
                            color = hardShadowColor,
                            topLeft = Offset(offsetPx, offsetPx),
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(rPx, rPx)
                        )
                    }
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(containerColor, shape)
            .border(BorderStroke(borderWidth, borderColor), shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.Button,
                onClick = {
                    haptics.navigationTick()
                    onClick()
                }
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else contentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = chipLabelStyle,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Divider adapting thickness to [LocalDesignLanguageSpec] (0.5dp hairlines in Swiss Editorial,
 * bold 1.5dp rule in Neo-Brutalism, subtle 1dp elsewhere).
 */
@Composable
fun LearnStepDivider(
    modifier: Modifier = Modifier,
    spec: DesignLanguageSpec = LocalDesignLanguageSpec.current
) {
    val thickness = when {
        spec.useHairlineDividers -> 0.5.dp
        spec.useHardOffsetShadow -> 1.5.dp
        else -> 1.dp
    }
    val color = when {
        spec.useHardOffsetShadow -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
        spec.useHairlineDividers -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    HorizontalDivider(
        modifier = modifier.height(thickness),
        thickness = thickness,
        color = color
    )
}
