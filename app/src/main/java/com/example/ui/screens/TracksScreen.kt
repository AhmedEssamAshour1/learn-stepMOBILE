package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CurriculumSection
import com.example.model.LearnerState
import com.example.model.Lesson
import com.example.model.TrackId
import com.example.ui.TrackUiState
import com.example.ui.components.LearnStepButton
import com.example.ui.components.LearnStepCard
import com.example.ui.components.LearnStepChip
import com.example.ui.components.LearnStepDivider
import com.example.ui.components.LearnStepSurface
import com.example.ui.theme.LocalCodeFontFamily
import com.example.ui.theme.LocalDesignLanguageSpec
import com.example.ui.theme.StepLearnThemeTokens

private enum class LessonFilter(val label: String) {
    ALL("الكل"),
    TODO("القادمة"),
    DONE("المكتملة")
}

private enum class RoadmapNodeStatus {
    COMPLETED,
    CURRENT,
    UPCOMING
}

/** Named alias matching the UI-3 design-system naming convention. */
@Composable
fun TracksRoadmapScreen(
    selectedTrack: TrackId,
    trackUiState: TrackUiState,
    learnerState: LearnerState,
    onSelectTrack: (TrackId) -> Unit,
    onRetryLoad: () -> Unit,
    onOpenLesson: (TrackId, String) -> Unit,
    modifier: Modifier = Modifier
) {
    TracksScreen(
        selectedTrack = selectedTrack,
        trackUiState = trackUiState,
        learnerState = learnerState,
        onSelectTrack = onSelectTrack,
        onRetryLoad = onRetryLoad,
        onOpenLesson = onOpenLesson,
        modifier = modifier
    )
}

@Composable
fun TracksScreen(
    selectedTrack: TrackId,
    trackUiState: TrackUiState,
    learnerState: LearnerState,
    onSelectTrack: (TrackId) -> Unit,
    onRetryLoad: () -> Unit,
    onOpenLesson: (TrackId, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterMode by rememberSaveable { mutableStateOf(LessonFilter.ALL) }
    val designSpec = LocalDesignLanguageSpec.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
        ) {
            // 6 Design-Language-Aware Track Selector Cards
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(TrackId.entries) { track ->
                    val prefix = if (track == TrackId.ANGULAR) "ng-" else "${track.id}-"
                    val done = learnerState.completedLessonIds.count { it.startsWith(prefix) }
                    TrackSelectorCard(
                        track = track,
                        doneCount = done,
                        selected = track == selectedTrack,
                        onClick = { onSelectTrack(track) }
                    )
                }
            }

            // Search + Completion Filter Chips
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث في خريطة ${selectedTrack.titleAr}...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = stringResource(R.string.cd_search)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(designSpec.buttonCornerRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tracks_search_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LessonFilter.entries.forEach { mode ->
                        LearnStepChip(
                            label = mode.label,
                            selected = filterMode == mode,
                            onClick = { filterMode = mode },
                            modifier = Modifier.testTag("lesson_filter_${mode.name.lowercase()}")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            if (designSpec.useHairlineDividers) {
                LearnStepDivider(
                    spec = designSpec,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            when (trackUiState) {
                is TrackUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "جارٍ رسم خريطة ${selectedTrack.titleAr}...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is TrackUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LearnStepCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = trackUiState.message,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.error
                                )
                                LearnStepButton(
                                    text = "إعادة المحاولة",
                                    onClick = onRetryLoad,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                is TrackUiState.Ready -> {
                    val curriculum = trackUiState.curriculum
                    val query = searchQuery.trim().lowercase()

                    // Identify the single pulsing "current" lesson in this track
                    val currentLessonId = remember(curriculum, learnerState.completedLessonIds, learnerState.lastLessonId) {
                        if (learnerState.lastTrackId == selectedTrack &&
                            learnerState.lastLessonId != null &&
                            learnerState.lastLessonId !in learnerState.completedLessonIds &&
                            curriculum.lessons.any { it.id == learnerState.lastLessonId }
                        ) {
                            learnerState.lastLessonId
                        } else {
                            curriculum.lessons.firstOrNull { it.id !in learnerState.completedLessonIds }?.id
                                ?: curriculum.lessons.firstOrNull()?.id
                        }
                    }

                    val filteredSections = remember(curriculum, query, filterMode, learnerState.completedLessonIds) {
                        curriculum.sections.mapNotNull { sec ->
                            val matching = sec.lessons.filter { lesson ->
                                val matchesText = query.isEmpty() ||
                                    lesson.title.lowercase().contains(query) ||
                                    lesson.sectionTitle.lowercase().contains(query) ||
                                    lesson.concept.lowercase().contains(query)
                                val isDone = lesson.id in learnerState.completedLessonIds
                                val matchesFilter = when (filterMode) {
                                    LessonFilter.ALL -> true
                                    LessonFilter.TODO -> !isDone
                                    LessonFilter.DONE -> isDone
                                }
                                matchesText && matchesFilter
                            }
                            if (matching.isEmpty()) null else sec.copy(lessons = matching)
                        }
                    }

                    val completedInTrack = curriculum.lessons.count { it.id in learnerState.completedLessonIds }
                    val trackProgress = if (curriculum.lessons.isNotEmpty()) {
                        completedInTrack.toFloat() / curriculum.lessons.size
                    } else 0f

                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            TrackSummaryBanner(
                                title = curriculum.title,
                                description = curriculum.description,
                                completedCount = completedInTrack,
                                totalCount = curriculum.lessons.size,
                                progress = trackProgress,
                                accentColor = selectedTrack.accentColor
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        if (filteredSections.isEmpty()) {
                            item {
                                LearnStepCard(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "لا توجد دروس مطابقة للبحث الحالي",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "جرّب مسح عبارة البحث أو تغيير مرشح الإكمال.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            filteredSections.forEach { section ->
                                item(key = "header_${section.id}") {
                                    UnitNodeHeader(
                                        section = section,
                                        completedIds = learnerState.completedLessonIds,
                                        accentColor = selectedTrack.accentColor
                                    )
                                }
                                items(
                                    items = section.lessons.withIndex().toList(),
                                    key = { (_, lesson) -> lesson.id }
                                ) { (idxInSection, lesson) ->
                                    val status = when {
                                        lesson.id in learnerState.completedLessonIds -> RoadmapNodeStatus.COMPLETED
                                        lesson.id == currentLessonId -> RoadmapNodeStatus.CURRENT
                                        else -> RoadmapNodeStatus.UPCOMING
                                    }
                                    val completedSteps = lesson.steps.count { s ->
                                        "${lesson.id}::${s.id}" in learnerState.completedStepKeys
                                    }
                                    VisualRoadmapNodeRow(
                                        lesson = lesson,
                                        status = status,
                                        isFirstInUnit = idxInSection == 0,
                                        isLastInUnit = idxInSection == section.lessons.lastIndex,
                                        completedStepCount = completedSteps,
                                        accentColor = selectedTrack.accentColor,
                                        onClick = { onOpenLesson(selectedTrack, lesson.id) }
                                    )
                                }
                                item(key = "spacer_${section.id}") {
                                    Spacer(modifier = Modifier.height(14.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackSelectorCard(
    track: TrackId,
    doneCount: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val codeFont = LocalCodeFontFamily.current
    val designSpec = LocalDesignLanguageSpec.current

    LearnStepSurface(
        cornerRadius = designSpec.cardCornerRadius.coerceAtMost(18.dp),
        containerColor = if (selected) track.accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        borderColor = if (selected) track.accentColor else null,
        accentBorder = selected,
        onClick = onClick,
        modifier = Modifier
            .width(128.dp)
            .testTag("track_chip_${track.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = trackIcon(track),
                    contentDescription = null,
                    tint = track.accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = track.shortCode,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = codeFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = track.accentColor
                )
            }
            Text(
                text = track.titleAr,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$doneCount / ${track.defaultLessonCount}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = codeFont),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TrackSummaryBanner(
    title: String,
    description: String,
    completedCount: Int,
    totalCount: Int,
    progress: Float,
    accentColor: Color
) {
    val codeFont = LocalCodeFontFamily.current
    val percent = (progress * 100f).toInt().coerceIn(0, 100)

    LearnStepCard(
        borderColor = accentColor.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = codeFont,
                    fontWeight = FontWeight.Bold
                ),
                color = accentColor
            )
        }
        if (description.isNotBlank()) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = accentColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Text(
            text = "أكملت $completedCount من $totalCount درسًا",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun UnitNodeHeader(
    section: CurriculumSection,
    completedIds: Set<String>,
    accentColor: Color
) {
    val doneInSection = section.lessons.count { it.id in completedIds }
    val codeFont = LocalCodeFontFamily.current
    val designSpec = LocalDesignLanguageSpec.current

    LearnStepSurface(
        cornerRadius = designSpec.buttonCornerRadius,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = section.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(designSpec.chipCornerRadius),
                color = MaterialTheme.colorScheme.surface
            ) {
                Text(
                    text = "$doneInSection / ${section.lessons.size}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = codeFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun VisualRoadmapNodeRow(
    lesson: Lesson,
    status: RoadmapNodeStatus,
    isFirstInUnit: Boolean,
    isLastInUnit: Boolean,
    completedStepCount: Int,
    accentColor: Color,
    onClick: () -> Unit
) {
    val extended = StepLearnThemeTokens.colors
    val designSpec = LocalDesignLanguageSpec.current
    val codeFont = LocalCodeFontFamily.current

    val infiniteTransition = rememberInfiniteTransition(label = "current_node_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.32f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val railLineColor = when (status) {
        RoadmapNodeStatus.COMPLETED -> extended.success
        RoadmapNodeStatus.CURRENT -> accentColor
        RoadmapNodeStatus.UPCOMING -> MaterialTheme.colorScheme.outline
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Start Visual Vertical Node Timeline Column (Completed ✓ · Pulsing Current · Upcoming)
        Column(
            modifier = Modifier
                .width(44.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .weight(1f)
                    .background(if (isFirstInUnit) Color.Transparent else railLineColor)
            )

            Box(
                modifier = Modifier.size(34.dp),
                contentAlignment = Alignment.Center
            ) {
                if (status == RoadmapNodeStatus.CURRENT) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.24f))
                    )
                }

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            when (status) {
                                RoadmapNodeStatus.COMPLETED -> extended.success
                                RoadmapNodeStatus.CURRENT -> accentColor
                                RoadmapNodeStatus.UPCOMING -> MaterialTheme.colorScheme.surface
                            }
                        )
                        .border(
                            width = 2.dp,
                            color = when (status) {
                                RoadmapNodeStatus.COMPLETED -> extended.success
                                RoadmapNodeStatus.CURRENT -> accentColor
                                RoadmapNodeStatus.UPCOMING -> MaterialTheme.colorScheme.outline
                            },
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    when (status) {
                        RoadmapNodeStatus.COMPLETED -> Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = stringResource(R.string.cd_completed),
                            tint = extended.onSuccess,
                            modifier = Modifier.size(16.dp)
                        )
                        RoadmapNodeStatus.CURRENT -> Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "الدرس الحالي",
                            tint = Color(0xFF09140D),
                            modifier = Modifier.size(16.dp)
                        )
                        RoadmapNodeStatus.UPCOMING -> Text(
                            text = "${lesson.order + 1}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = codeFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .weight(1f)
                    .background(if (isLastInUnit) Color.Transparent else railLineColor.copy(alpha = 0.65f))
            )
        }

        // Design-Language-Aware Lesson Node Card
        LearnStepCard(
            containerColor = when (status) {
                RoadmapNodeStatus.CURRENT -> MaterialTheme.colorScheme.surfaceVariant
                else -> MaterialTheme.colorScheme.surface
            },
            borderColor = when (status) {
                RoadmapNodeStatus.COMPLETED -> extended.success.copy(alpha = 0.50f)
                RoadmapNodeStatus.CURRENT -> accentColor
                RoadmapNodeStatus.UPCOMING -> null
            },
            accentBorder = status == RoadmapNodeStatus.CURRENT,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            onClick = onClick,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 5.dp)
                .testTag("lesson_card_${lesson.id}")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lesson.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (status == RoadmapNodeStatus.CURRENT) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (status == RoadmapNodeStatus.CURRENT) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(designSpec.chipCornerRadius),
                        color = accentColor.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = "التالي",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${lesson.steps.size} خطوات",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (completedStepCount > 0 && status != RoadmapNodeStatus.COMPLETED) {
                    Text(
                        text = "أنجزت $completedStepCount/${lesson.steps.size}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = if (designSpec.useMonospaceAccents) codeFont else MaterialTheme.typography.labelSmall.fontFamily
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (lesson.duration.isNotBlank()) {
                    Text(
                        text = lesson.duration,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
