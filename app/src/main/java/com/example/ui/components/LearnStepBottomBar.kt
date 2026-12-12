package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.StepLearnRoutes
import com.example.ui.theme.DesignLanguage
import com.example.ui.theme.DesignLanguageSpec
import com.example.ui.theme.LocalAppHaptics
import com.example.ui.theme.LocalCodeFontFamily
import com.example.ui.theme.LocalDesignLanguageSpec
import com.example.ui.theme.StepLearnThemeTokens

data class LearnStepNavItem(
    val route: String,
    val labelAr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val isCenterPrimary: Boolean = false
)

val learnStepNavItems = listOf(
    LearnStepNavItem(
        route = StepLearnRoutes.ROUTE_HOME,
        labelAr = "الرئيسية",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    LearnStepNavItem(
        route = StepLearnRoutes.ROUTE_TRACKS,
        labelAr = "المسارات",
        selectedIcon = Icons.AutoMirrored.Filled.MenuBook,
        unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook,
        testTag = "nav_tracks"
    ),
    LearnStepNavItem(
        route = StepLearnRoutes.ROUTE_WORKBENCH,
        labelAr = "الدرس",
        selectedIcon = Icons.Filled.PlayArrow,
        unselectedIcon = Icons.Filled.PlayArrow,
        testTag = "nav_workbench",
        isCenterPrimary = true
    ),
    LearnStepNavItem(
        route = StepLearnRoutes.ROUTE_PRACTICE,
        labelAr = "تطبيق",
        selectedIcon = Icons.Filled.Bolt,
        unselectedIcon = Icons.Outlined.Bolt,
        testTag = "nav_practice"
    ),
    LearnStepNavItem(
        route = StepLearnRoutes.ROUTE_PROFILE,
        labelAr = "حالتي",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTag = "nav_profile"
    )
)

/**
 * Android-First thumb-zone bottom navigation bar that morphs its silhouette, geometry,
 * borders, shadows, and glass effects automatically from [LocalDesignLanguageSpec].
 * Always respects [navigationBarsPadding] so system gesture bars never overlap destinations.
 */
@Composable
fun LearnStepBottomBar(
    currentRoute: String,
    onSelectRoute: (String) -> Unit,
    modifier: Modifier = Modifier,
    spec: DesignLanguageSpec = LocalDesignLanguageSpec.current
) {
    val haptics = LocalAppHaptics.current

    when (spec.language) {
        // SWISS EDITORIAL: Crisp flat edge-to-edge dock with 0.5dp top hairline divider
        DesignLanguage.SWISS_EDITORIAL -> {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("floating_pill_nav")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LearnStepDivider(spec = spec)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BottomBarDestinations(
                            currentRoute = currentRoute,
                            spec = spec,
                            onSelect = { route ->
                                if (route != currentRoute) haptics.navigationTick()
                                onSelectRoute(route)
                            }
                        )
                    }
                }
            }
        }

        // FLOATING ARCHITECTURES: Material Expressive, Liquid Glass, Cyber Bento, Neo-Brutalism, Tactile Clay
        else -> {
            val dockCorner = when (spec.language) {
                DesignLanguage.MATERIAL_EXPRESSIVE -> 30.dp
                DesignLanguage.LIQUID_GLASS -> 32.dp
                DesignLanguage.TACTILE_CLAY -> 28.dp
                DesignLanguage.CYBER_BENTO -> 16.dp
                DesignLanguage.NEO_BRUTALISM -> 8.dp
                DesignLanguage.SWISS_EDITORIAL -> 4.dp
            }
            val containerAlpha = when (spec.language) {
                DesignLanguage.LIQUID_GLASS -> 0.88f
                else -> 0.97f
            }

            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                LearnStepSurface(
                    spec = spec,
                    cornerRadius = dockCorner,
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = containerAlpha),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    accentBorder = spec.language == DesignLanguage.CYBER_BENTO,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .testTag("floating_pill_nav")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BottomBarDestinations(
                            currentRoute = currentRoute,
                            spec = spec,
                            onSelect = { route ->
                                if (route != currentRoute) haptics.navigationTick()
                                onSelectRoute(route)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.BottomBarDestinations(
    currentRoute: String,
    spec: DesignLanguageSpec,
    onSelect: (String) -> Unit
) {
    val extended = StepLearnThemeTokens.colors
    val codeFont = LocalCodeFontFamily.current
    val itemCorner = when (spec.language) {
        DesignLanguage.MATERIAL_EXPRESSIVE -> 22.dp
        DesignLanguage.LIQUID_GLASS -> 24.dp
        DesignLanguage.TACTILE_CLAY -> 20.dp
        DesignLanguage.CYBER_BENTO -> 10.dp
        DesignLanguage.NEO_BRUTALISM -> 6.dp
        DesignLanguage.SWISS_EDITORIAL -> 4.dp
    }

    learnStepNavItems.forEach { item ->
        val selected = currentRoute == item.route
        val interactionSource = remember { MutableInteractionSource() }

        if (item.isCenterPrimary) {
            val scale by animateFloatAsState(
                targetValue = if (selected) 1.03f else 1.0f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "center_cta_scale"
            )
            val ctaShape = RoundedCornerShape(itemCorner)
            val hardOffset = if (spec.useHardOffsetShadow) 2.5.dp else 0.dp
            val hardShadowColor = MaterialTheme.colorScheme.onSurface.copy(
                alpha = if (extended.isLight) 0.9f else 0.65f
            )

            Box(
                modifier = Modifier
                    .scale(scale)
                    .padding(end = hardOffset, bottom = hardOffset)
                    .then(
                        if (spec.useHardOffsetShadow) {
                            Modifier.drawBehind {
                                val off = hardOffset.toPx()
                                val rad = itemCorner.toPx()
                                drawRoundRect(
                                    color = hardShadowColor,
                                    topLeft = Offset(off, off),
                                    size = Size(size.width, size.height),
                                    cornerRadius = CornerRadius(rad, rad)
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
                    .height(50.dp)
                    .clip(ctaShape)
                    .background(MaterialTheme.colorScheme.primary, ctaShape)
                    .then(
                        when {
                            spec.useHardOffsetShadow -> Modifier.border(
                                BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface),
                                ctaShape
                            )
                            spec.useGlassEffect -> Modifier.border(
                                BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                ctaShape
                            )
                            spec.useMonospaceAccents -> Modifier.border(
                                BorderStroke(1.25.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.35f)),
                                ctaShape
                            )
                            else -> Modifier
                        }
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = ripple(),
                        role = Role.Button,
                        onClick = { onSelect(item.route) }
                    )
                    .testTag(item.testTag),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = item.selectedIcon,
                        contentDescription = item.labelAr,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = item.labelAr,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1
                    )
                }
            }
        } else {
            val tabShape = RoundedCornerShape(itemCorner)
            val activeBg by animateColorAsState(
                targetValue = when {
                    !selected -> Color.Transparent
                    spec.useHairlineDividers -> MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                    spec.useGlassEffect -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.58f)
                    else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                },
                label = "nav_tab_bg"
            )
            val activeTint by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                label = "nav_tab_tint"
            )

            val selectedBorder = when {
                !selected -> null
                spec.useHardOffsetShadow -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurface)
                spec.useMonospaceAccents -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                spec.useHairlineDividers -> BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                else -> null
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clip(tabShape)
                    .background(activeBg, tabShape)
                    .then(if (selectedBorder != null) Modifier.border(selectedBorder, tabShape) else Modifier)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = ripple(),
                        role = Role.Tab,
                        onClick = { onSelect(item.route) }
                    )
                    .testTag(item.testTag),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = item.labelAr,
                    tint = activeTint,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = item.labelAr,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontFamily = if (spec.useMonospaceAccents && selected) codeFont else MaterialTheme.typography.labelSmall.fontFamily
                    ),
                    color = activeTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
