package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.EXERCISE_CATALOG
import com.example.data.EXERCISE_EQUIPMENT_FILTERS
import com.example.data.EXERCISE_MUSCLE_FILTERS
import com.example.data.ExerciseCatalogItem
import com.example.data.ExercisePrescription
import com.example.data.PostWorkoutSummaryData
import com.example.data.UNIT_EU_METRIC
import com.example.data.formatWeight
import com.example.data.kgToDisplayWeight
import com.example.data.weightUnitLabel
import com.example.ui.components.AnatomicalMuscleMapCard
import com.example.ui.components.IronBadge
import com.example.ui.components.IronCard
import com.example.ui.components.IronIcon
import com.example.ui.components.IronIconType
import com.example.ui.components.IronPrimaryButton
import com.example.ui.components.IronSecondaryButton
import com.example.ui.components.ExerciseArtImage
import com.example.ui.components.musclesForSessionLogs
import com.example.ui.theme.IronGold
import com.example.ui.theme.IronMonoFont
import com.example.ui.theme.LocalIronColors
import java.util.Locale

/**
 * SCREEN 10A — Exercise Library & Swap:
 * Searchable catalog filterable by Muscle Group and Equipment to add or swap exercises mid-session.
 */
@Composable
fun ExerciseLibrarySwapDialog(
    replacingExerciseName: String?,
    unitSystem: String = UNIT_EU_METRIC,
    onSelectExercise: (ExercisePrescription) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalIronColors.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedMuscle by remember { mutableStateOf("All") }
    var selectedEquipment by remember { mutableStateOf("All") }

    val filteredCatalog = remember(searchQuery, selectedMuscle, selectedEquipment) {
        EXERCISE_CATALOG.filter { item ->
            val matchesQuery = searchQuery.isBlank() ||
                item.name.contains(searchQuery, ignoreCase = true) ||
                item.muscleGroup.contains(searchQuery, ignoreCase = true) ||
                item.equipment.contains(searchQuery, ignoreCase = true)
            val matchesMuscle = selectedMuscle == "All" || item.muscleCategory.equals(selectedMuscle, ignoreCase = true)
            val matchesEquipment = selectedEquipment == "All" || item.equipment.equals(selectedEquipment, ignoreCase = true)
            matchesQuery && matchesMuscle && matchesEquipment
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .navigationBarsPadding(),
            color = colors.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("exercise_library_close_button")
                    ) {
                        IronIcon(IronIconType.BACK, "Close Exercise Library", size = 20.dp, tint = colors.primaryText)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (replacingExerciseName != null) "Swap Exercise" else "Exercise Library",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.primaryText
                        )
                        Text(
                            text = if (replacingExerciseName != null) {
                                "Replacing $replacingExerciseName • ${filteredCatalog.size} options"
                            } else {
                                "Filter by muscle group & equipment • ${filteredCatalog.size} exercises"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                HorizontalDivider(color = colors.border)

                // Search & Filters
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it.take(40) },
                        placeholder = { Text("Search exercise, muscle, or gear...") },
                        singleLine = true,
                        leadingIcon = {
                            IronIcon(IronIconType.SEARCH, "Search", size = 18.dp, tint = colors.secondaryText)
                        },
                        colors = ironTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("exercise_library_search_input")
                    )

                    // Muscle Group Filter Pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EXERCISE_MUSCLE_FILTERS.forEach { muscle ->
                            val sel = muscle == selectedMuscle
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (sel) colors.buttonBg else colors.surfaceElevated,
                                border = BorderStroke(1.dp, if (sel) colors.buttonBg else colors.border),
                                modifier = Modifier
                                    .clickable { selectedMuscle = muscle }
                                    .testTag("filter_muscle_${muscle.lowercase(Locale.US)}")
                            ) {
                                Text(
                                    text = muscle,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (sel) colors.buttonFg else colors.primaryText,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    // Equipment Filter Pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EXERCISE_EQUIPMENT_FILTERS.forEach { gear ->
                            val sel = gear == selectedEquipment
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (sel) colors.accentTint else colors.surfaceElevated,
                                border = BorderStroke(1.dp, if (sel) colors.accent else colors.border),
                                modifier = Modifier
                                    .clickable { selectedEquipment = gear }
                                    .testTag("filter_gear_${gear.lowercase(Locale.US)}")
                            ) {
                                Text(
                                    text = gear,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (sel) colors.accent else colors.secondaryText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = colors.border)

                // Filtered Exercise Results
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (filteredCatalog.isEmpty()) {
                        item {
                            IronCard {
                                Text(
                                    text = "No matching exercises found. Try clearing a muscle or equipment filter.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.secondaryText
                                )
                            }
                        }
                    } else {
                        items(filteredCatalog, key = { it.name }) { item ->
                            ExerciseLibraryRowCard(
                                item = item,
                                unitSystem = unitSystem,
                                actionLabel = if (replacingExerciseName != null) "Swap" else "Add",
                                onPick = {
                                    onSelectExercise(
                                        ExercisePrescription(
                                            name = item.name,
                                            sets = item.defaultSets,
                                            reps = item.defaultReps,
                                            targetWeightKg = item.defaultWeightKg,
                                            restSeconds = item.defaultRestSeconds,
                                            progressionNote = item.cue
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseLibraryRowCard(
    item: ExerciseCatalogItem,
    unitSystem: String,
    actionLabel: String,
    onPick: () -> Unit
) {
    val colors = LocalIronColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPick)
            .testTag("library_pick_${item.name.lowercase(Locale.US).replace(" ", "_")}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExerciseArtImage(
                exerciseName = item.name,
                contentDescription = item.name,
                cornerRadius = 10.dp,
                modifier = Modifier.size(54.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IronBadge(
                        text = item.muscleCategory,
                        containerColor = colors.accentTint,
                        contentColor = colors.accent,
                        borderColor = colors.accentBorder
                    )
                    IronBadge(text = item.equipment)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${item.defaultSets}×${item.defaultReps} • ${formatWeight(item.defaultWeightKg, unitSystem, decimals = 0)} • ${item.cue}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.buttonBg
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.buttonFg,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

/**
 * SCREEN 13B — Post-Workout Summary:
 * End-of-session duration, total volume, PRs broken, Green-to-Red muscle intensity heatmap,
 * exercise breakdown, and Community share button.
 */
@Composable
fun PostWorkoutSummaryDialog(
    summary: PostWorkoutSummaryData,
    unitSystem: String = UNIT_EU_METRIC,
    onShareToCommunity: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalIronColors.current
    val durationMin = (summary.durationSeconds / 60).coerceAtLeast(1)
    val durationFormatted = formatStopwatchMmSs(summary.durationSeconds.coerceAtLeast(60))
    val volumeDisplay = kgToDisplayWeight(summary.totalVolumeKg, unitSystem)
    val wUnit = weightUnitLabel(unitSystem)
    val sessionHeatmap = remember(summary.sessionLogs) { musclesForSessionLogs(summary.sessionLogs) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .navigationBarsPadding(),
            color = colors.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SESSION COMPLETE",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.2.sp,
                            color = colors.accent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = summary.sessionTitle.ifBlank { "IRON Training Session" },
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("post_workout_close_button")
                    ) {
                        IronIcon(IronIconType.CLOSE, "Close Summary", size = 20.dp, tint = colors.primaryText)
                    }
                }
                HorizontalDivider(color = colors.border)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Nano Banana Workout Finish Visual Banner
                    Image(
                        painter = painterResource(id = R.drawable.img_iron_workout_finish_banner),
                        contentDescription = "Workout Session Complete Artwork",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(142.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                    )

                    // Hero Metrics Row: Duration, Volume, PRs Broken
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryHeroStatCard(
                            label = "Duration",
                            value = durationFormatted,
                            sub = "$durationMin min",
                            modifier = Modifier.weight(1f)
                        )
                        SummaryHeroStatCard(
                            label = "Total Volume",
                            value = String.format(Locale.US, "%,.0f", volumeDisplay),
                            sub = "$wUnit • ${summary.totalSets} sets",
                            modifier = Modifier.weight(1f)
                        )
                        SummaryHeroStatCard(
                            label = "PRs Broken",
                            value = "${summary.prsBroken.size}",
                            sub = if (summary.prsBroken.isNotEmpty()) "+${summary.prsBroken.sumOf { it.trophiesAwarded }} Trophies" else "Streak +16h",
                            highlightGold = summary.prsBroken.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // PRs Broken Callout Card
                    if (summary.prsBroken.isNotEmpty()) {
                        IronCard(
                            containerColor = colors.goldTint,
                            borderColor = colors.goldBorder
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IronIcon(IronIconType.STAR_PR, "PRs", size = 18.dp, tint = IronGold, filled = true)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "PR Milestones Broken (${summary.prsBroken.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.primaryText
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            summary.prsBroken.forEach { pr ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = pr.exerciseName,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.primaryText
                                    )
                                    Text(
                                        text = "${formatWeight(pr.weightKg, unitSystem)} × ${pr.reps} (+${pr.trophiesAwarded})",
                                        fontFamily = IronMonoFont,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.goldDeep
                                    )
                                }
                            }
                        }
                    }

                    // Green-to-Red Muscle Intensity Heatmap
                    AnatomicalMuscleMapCard(
                        activation = sessionHeatmap,
                        title = "Muscle Intensity Heatmap",
                        subtitle = "Green (Fresh) -> Red (Peak Load) • ${summary.completedAtLabel}",
                        figureHeight = 184.dp
                    )

                    // Exercise Breakdown List
                    IronCard {
                        Text(
                            text = "Exercise Breakdown",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.primaryText
                        )
                        Spacer(Modifier.height(10.dp))
                        if (summary.exerciseBreakdowns.isEmpty()) {
                            Text(
                                text = "Session logged and streak protected for 16 hours. Log working sets next session to populate tonnage metrics.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                summary.exerciseBreakdowns.forEach { item ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.surfaceElevated,
                                        border = BorderStroke(1.dp, if (item.hasPr) colors.goldBorder else colors.border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = item.exerciseName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = colors.primaryText
                                                    )
                                                    if (item.hasPr) {
                                                        Spacer(Modifier.width(6.dp))
                                                        IronIcon(IronIconType.STAR_PR, "PR", size = 14.dp, tint = IronGold, filled = true)
                                                    }
                                                }
                                                Text(
                                                    text = "${item.setsCompleted} sets • Peak ${formatWeight(item.peakWeightKg, unitSystem)}",
                                                    fontFamily = IronMonoFont,
                                                    fontSize = 11.sp,
                                                    color = colors.secondaryText
                                                )
                                            }
                                            Text(
                                                text = "${String.format(Locale.US, "%,.0f", kgToDisplayWeight(item.totalVolumeKg, unitSystem))} $wUnit",
                                                fontFamily = IronMonoFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = colors.accent
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                }

                // Bottom CTA Bar: Share to Community + Done
                HorizontalDivider(color = colors.border)
                Surface(color = colors.surface, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IronSecondaryButton(
                            text = "Done",
                            onClick = onDismiss,
                            modifier = Modifier.weight(0.8f),
                            testTag = "post_workout_done_button"
                        )
                        IronPrimaryButton(
                            text = "Share to Community",
                            onClick = onShareToCommunity,
                            modifier = Modifier.weight(1.4f),
                            testTag = "post_workout_share_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryHeroStatCard(
    label: String,
    value: String,
    sub: String,
    highlightGold: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalIronColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlightGold) colors.goldTint else colors.surface,
        border = BorderStroke(1.dp, if (highlightGold) colors.goldBorder else colors.border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                fontFamily = IronMonoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = if (highlightGold) colors.goldDeep else colors.accent
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
