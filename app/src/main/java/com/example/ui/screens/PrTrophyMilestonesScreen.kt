package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BadgeShapeKind
import com.example.data.IronTrophyKind
import com.example.data.MealItem
import com.example.data.PrMilestoneCelebration
import com.example.data.PrType
import com.example.data.TrophyArchive
import com.example.data.UserProfile
import com.example.data.WorkoutLog
import com.example.data.formatWeight
import com.example.data.formatWeightDelta
import com.example.ui.components.AnimatedMonochromeBadgeArtwork
import com.example.ui.components.AnimatedMonochromeProgressRing
import com.example.ui.components.CategoryMasteryProgress
import com.example.ui.components.ExercisePersonalRecord
import com.example.ui.components.IronCard
import com.example.ui.components.IronIcon
import com.example.ui.components.IronIconType
import com.example.ui.components.IronPrimaryButton
import com.example.ui.components.IronSecondaryButton
import com.example.ui.components.IronSegmentedControl
import com.example.ui.components.MonochromeBadgeInspectionDialog
import com.example.ui.components.TrackedMilestoneBadge
import com.example.ui.components.computeCategoryMastery
import com.example.ui.components.computeExercisePersonalRecords
import com.example.ui.components.computeTrackedMilestones
import com.example.ui.components.ExerciseArtImage
import com.example.ui.theme.IronJetBlack
import com.example.ui.theme.IronMonoFont
import com.example.ui.theme.IronWhite
import com.example.ui.theme.LocalIronColors
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Full-screen PR Trophy Milestones experience:
 * Showcases personal records per exercise, animated monochrome milestone badges & trophies,
 * live achievement progress tracking, and 3-badge profile pinning.
 */
@Composable
fun PrTrophyMilestonesScreen(
    profile: UserProfile,
    logs: List<WorkoutLog>,
    meals: List<MealItem>,
    archives: List<TrophyArchive>,
    monthlyRank: Int,
    onTogglePinBadge: (String) -> Unit,
    onOpenExerciseDetail: (exerciseName: String, peakWeightKg: Double) -> Unit,
    onSharePrMilestone: (PrMilestoneCelebration) -> Unit,
    onShareBadgeMilestone: (title: String, body: String) -> Unit,
    onOpenAiPrDayPlanner: () -> Unit,
    onNavigateToTrain: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val colors = LocalIronColors.current
    val unitSystem = profile.unitSystem

    val personalRecords = remember(logs) { computeExercisePersonalRecords(logs) }
    val trackedMilestones = remember(profile, logs, meals) { computeTrackedMilestones(profile, logs, meals) }
    val categoryMastery = remember(trackedMilestones) { computeCategoryMastery(trackedMilestones) }
    val recentPrEvents = remember(logs) {
        logs.filter { it.completed && it.prType != PrType.NONE.name }.take(12)
    }

    val unlockedCount = remember(trackedMilestones) { trackedMilestones.count { it.unlocked } }
    val totalMilestones = trackedMilestones.size.coerceAtLeast(1)
    val completionFraction = unlockedCount.toFloat() / totalMilestones.toFloat()
    val best1RmKg = remember(personalRecords) { personalRecords.maxOfOrNull { it.estimated1RmKg } ?: 0.0 }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Personal Records, 1 = Monochrome Badges, 2 = Tracker
    var prSearchQuery by remember { mutableStateOf("") }
    var prSortMode by remember { mutableIntStateOf(0) } // 0 = Est. 1RM, 1 = Most Improved, 2 = PR Count
    var badgeCategoryFilter by remember { mutableStateOf("All") }
    var unlockedOnly by remember { mutableStateOf(false) }
    var inspectedBadge by remember { mutableStateOf<TrackedMilestoneBadge?>(null) }

    var contentVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { contentVisible = true }

    val badgeCategories = remember(trackedMilestones) {
        listOf("All") + trackedMilestones.map { it.category }.distinct()
    }
    val filteredBadges = remember(trackedMilestones, badgeCategoryFilter, unlockedOnly) {
        trackedMilestones.filter { badge ->
            val catOk = badgeCategoryFilter == "All" || badge.category == badgeCategoryFilter
            val unlockOk = !unlockedOnly || badge.unlocked
            catOk && unlockOk
        }
    }
    val filteredPrs = remember(personalRecords, prSearchQuery, prSortMode) {
        val q = prSearchQuery.trim()
        val matching = if (q.isBlank()) personalRecords
        else personalRecords.filter { it.exerciseName.contains(q, ignoreCase = true) }
        when (prSortMode) {
            1 -> matching.sortedByDescending { it.upgradeDeltaKg }
            2 -> matching.sortedByDescending { it.totalPrEvents }
            else -> matching.sortedByDescending { it.estimated1RmKg }
        }
    }
    val nextClosestLocked = remember(trackedMilestones) {
        trackedMilestones
            .filter { !it.unlocked }
            .sortedByDescending { it.progressFraction }
            .take(4)
    }
    val pinnedMilestones = remember(trackedMilestones, profile.pinnedBadges) {
        profile.pinnedBadges.mapNotNull { pinId -> trackedMilestones.firstOrNull { it.id == pinId } }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .testTag("pr_trophy_milestones_screen"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Editorial Header Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pr_milestones_back_button")
                        ) {
                            IronIcon(
                                type = IronIconType.BACK,
                                contentDescription = "Back",
                                size = 20.dp,
                                tint = colors.primaryText
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Column {
                            Text(
                                text = "PR Trophy Milestones",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Personal Records • Monochrome Hall & Tracker",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.primaryText,
                        modifier = Modifier
                            .clickable(onClick = onOpenAiPrDayPlanner)
                            .testTag("pr_milestones_plan_pr_day_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IronIcon(
                                type = IronIconType.CALENDAR,
                                contentDescription = "Plan PR Day",
                                size = 14.dp,
                                tint = colors.surface
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "PR Day",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.surface
                            )
                        }
                    }
                }
            }

            // Editorial Monochrome Hero Trophy Showcase Card
            item {
                AnimatedVisibility(
                    visible = contentVisible,
                    enter = fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 8 }
                ) {
                    MonochromeHeroShowcaseCard(
                        monthlyTrophies = profile.monthlyTrophies,
                        lifetimeTrophies = profile.lifetimeTrophies,
                        monthlyRank = monthlyRank,
                        best1RmKg = best1RmKg,
                        totalLiftUpgradeKg = profile.totalLiftUpgradeKg,
                        unitSystem = unitSystem,
                        unlockedCount = unlockedCount,
                        totalMilestones = totalMilestones,
                        completionFraction = completionFraction,
                        pinnedMilestones = pinnedMilestones,
                        onInspectPinned = { inspectedBadge = it }
                    )
                }
            }

            // 3-Tab Segmented Switcher
            item {
                IronSegmentedControl(
                    options = listOf(
                        "PRs (${personalRecords.size})",
                        "Badges ($unlockedCount/$totalMilestones)",
                        "Tracker"
                    ),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }

            // --- TAB 0: PERSONAL RECORDS VAULT ---
            if (selectedTab == 0) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = prSearchQuery,
                            onValueChange = { prSearchQuery = it.take(40) },
                            placeholder = { Text("Search personal records (e.g., Bench, Squat)") },
                            singleLine = true,
                            leadingIcon = {
                                IronIcon(
                                    type = IronIconType.SEARCH,
                                    contentDescription = "Search PRs",
                                    size = 18.dp,
                                    tint = colors.secondaryText
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pr_milestones_search_input")
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Heaviest 1RM", "Most Improved", "Most PRs").forEachIndexed { idx, label ->
                                val selected = prSortMode == idx
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) colors.primaryText else colors.surface,
                                    border = BorderStroke(1.dp, if (selected) colors.primaryText else colors.border),
                                    modifier = Modifier
                                        .clickable { prSortMode = idx }
                                        .testTag("pr_sort_chip_$idx")
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.surface else colors.primaryText,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (filteredPrs.isEmpty()) {
                    item {
                        IronCard(modifier = Modifier.testTag("pr_milestones_empty_state")) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AnimatedMonochromeBadgeArtwork(
                                    shape = BadgeShapeKind.SHIELD,
                                    trophyKind = IronTrophyKind.IRON_PR_ANVIL,
                                    unlocked = false,
                                    size = 76.dp
                                )
                                Text(
                                    text = if (prSearchQuery.isBlank()) "No Personal Records Logged Yet"
                                    else "No Matching Lifts Found",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.primaryText,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (prSearchQuery.isBlank()) {
                                        "Complete sets in Train to forge verified Weight PRs, Rep PRs, and unlock monochrome badges automatically."
                                    } else {
                                        "Try clearing your search or log a new set for \"$prSearchQuery\"."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(2.dp))
                                IronPrimaryButton(
                                    text = "Start Workout & Log First PR",
                                    onClick = {
                                        onClose()
                                        onNavigateToTrain()
                                    },
                                    testTag = "pr_empty_start_workout_button"
                                )
                            }
                        }
                    }
                } else {
                    items(filteredPrs, key = { it.exerciseKey }) { pr ->
                        PersonalRecordShowcaseCard(
                            record = pr,
                            unitSystem = unitSystem,
                            onOpenExercise = { onOpenExerciseDetail(pr.exerciseName, pr.bestWeightKg) },
                            onSharePr = {
                                onSharePrMilestone(
                                    PrMilestoneCelebration(
                                        exerciseName = pr.exerciseName,
                                        weightKg = pr.bestWeightKg,
                                        reps = pr.bestRepsAtPeak,
                                        prType = pr.latestPrType
                                    )
                                )
                            }
                        )
                    }
                }

                // Monthly Trophy Archive Shelf
                if (archives.isNotEmpty()) {
                    item {
                        IronCard(modifier = Modifier.testTag("pr_monthly_archive_card")) {
                            Text(
                                text = "Monthly Trophy Archive",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.primaryText
                            )
                            Text(
                                text = "Historical monthly PR trophy seasons permanently recorded",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                archives.forEach { arch ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.surfaceElevated)
                                            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = arch.monthLabel.ifBlank { arch.monthKey },
                                                style = MaterialTheme.typography.labelLarge,
                                                color = colors.primaryText
                                            )
                                            Text(
                                                text = "Final Season Rank #${arch.finalRank}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.secondaryText
                                            )
                                        }
                                        Text(
                                            text = "${arch.trophies} Trophies",
                                            fontFamily = IronMonoFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = colors.primaryText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // --- TAB 1: ANIMATED MONOCHROME BADGES GALLERY ---
            if (selectedTab == 1) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tap any badge to inspect or pin (up to 3)",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (unlockedOnly) colors.primaryText else colors.surface,
                                border = BorderStroke(1.dp, if (unlockedOnly) colors.primaryText else colors.border),
                                modifier = Modifier
                                    .clickable { unlockedOnly = !unlockedOnly }
                                    .testTag("badges_unlocked_filter_toggle")
                            ) {
                                Text(
                                    text = if (unlockedOnly) "Unlocked ✓" else "Unlocked Only",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (unlockedOnly) colors.surface else colors.primaryText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            badgeCategories.forEach { cat ->
                                val selected = cat == badgeCategoryFilter
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) colors.primaryText else colors.surface,
                                    border = BorderStroke(1.dp, if (selected) colors.primaryText else colors.border),
                                    modifier = Modifier
                                        .clickable { badgeCategoryFilter = cat }
                                        .testTag("badge_category_${cat.lowercase(Locale.US)}")
                                ) {
                                    Text(
                                        text = cat,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.surface else colors.primaryText,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (filteredBadges.isEmpty()) {
                    item {
                        IronCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "No badges match this filter yet",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.primaryText
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Turn off \"Unlocked Only\" to inspect locked milestones and see how close you are.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(filteredBadges.chunked(2)) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { badge ->
                                val isPinned = badge.id in profile.pinnedBadges
                                MonochromeBadgeGridCard(
                                    badge = badge,
                                    isPinned = isPinned,
                                    onClick = { inspectedBadge = badge },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // --- TAB 2: ACHIEVEMENT TRACKER & MASTERY ---
            if (selectedTab == 2) {
                // Spotlight: Closest Milestones to Unlock Next
                item {
                    IronCard(modifier = Modifier.testTag("tracker_next_milestones_card")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Up Next — Closest to Unlock",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.primaryText
                                )
                                Text(
                                    text = "Ranked by your live completion progress",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.secondaryText
                                )
                            }
                            Text(
                                text = "${(completionFraction * 100).roundToInt()}%",
                                fontFamily = IronMonoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = colors.primaryText
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        if (nextClosestLocked.isEmpty()) {
                            Text(
                                text = "Every single IRON Trophy & Monochrome Badge is unlocked. Elite mastery achieved!",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                nextClosestLocked.forEach { item ->
                                    NextMilestoneRow(
                                        badge = item,
                                        onClick = { inspectedBadge = item }
                                    )
                                }
                            }
                        }
                    }
                }

                // Category Mastery Breakdown Card
                item {
                    IronCard(modifier = Modifier.testTag("tracker_category_mastery_card")) {
                        Text(
                            text = "Category Mastery",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.primaryText
                        )
                        Text(
                            text = "Achievement completion across all IRON training pillars",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText
                        )
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            categoryMastery.forEach { mastery ->
                                CategoryMasteryBarRow(
                                    mastery = mastery,
                                    onClick = {
                                        badgeCategoryFilter = mastery.category
                                        unlockedOnly = false
                                        selectedTab = 1
                                    }
                                )
                            }
                        }
                    }
                }

                // Recent PR Milestones Timeline
                item {
                    IronCard(modifier = Modifier.testTag("tracker_recent_pr_timeline_card")) {
                        Text(
                            text = "Recent PR Milestones Log",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.primaryText
                        )
                        Spacer(Modifier.height(10.dp))
                        if (recentPrEvents.isEmpty()) {
                            Text(
                                text = "Break a Weight PR or Rep PR during any session and it will appear here in chronological order.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                        } else {
                            val fmt = remember { SimpleDateFormat("MMM d", Locale.US) }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                recentPrEvents.forEachIndexed { index, log ->
                                    val prType = PrType.fromRaw(log.prType)
                                    val dateStr = log.createdAt?.toDate()?.let { fmt.format(it) } ?: "Today"
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.surfaceElevated)
                                            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                                            .clickable { onOpenExerciseDetail(log.exerciseName, log.weightKg) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(colors.primaryText),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${index + 1}",
                                                fontFamily = IronMonoFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = colors.surface
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = log.exerciseName,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = colors.primaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${formatWeight(log.weightKg, unitSystem)} × ${log.reps} • ${prType.label} • $dateStr",
                                                fontFamily = IronMonoFont,
                                                fontSize = 11.sp,
                                                color = colors.secondaryText
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = colors.primaryText
                                        ) {
                                            Text(
                                                text = "+${log.trophiesAwarded.coerceAtLeast(prType.trophies)}",
                                                fontFamily = IronMonoFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = colors.surface,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }

        // Interactive Monochrome Badge Inspection Dialog
        inspectedBadge?.let { badge ->
            val isPinned = badge.id in profile.pinnedBadges
            MonochromeBadgeInspectionDialog(
                badge = badge,
                isPinned = isPinned,
                pinnedCount = profile.pinnedBadges.size,
                onTogglePin = { onTogglePinBadge(badge.id) },
                onShareAchievement = {
                    onShareBadgeMilestone(
                        "Unlocked ${badge.title} Milestone",
                        "Earned the ${badge.title} monochrome badge in IRON (${badge.requirement} — ${badge.progressText})."
                    )
                    inspectedBadge = null
                },
                onDismiss = { inspectedBadge = null }
            )
        }
    }
}

@Composable
private fun MonochromeHeroShowcaseCard(
    monthlyTrophies: Int,
    lifetimeTrophies: Int,
    monthlyRank: Int,
    best1RmKg: Double,
    totalLiftUpgradeKg: Double,
    unitSystem: String,
    unlockedCount: Int,
    totalMilestones: Int,
    completionFraction: Float,
    pinnedMilestones: List<TrackedMilestoneBadge>,
    onInspectPinned: (TrackedMilestoneBadge) -> Unit
) {
    val colors = LocalIronColors.current
    val gridLineColor = colors.primaryText.copy(alpha = if (colors.isDark) 0.06f else 0.045f)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.2.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pr_milestones_hero_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val step = 28.dp.toPx()
                    var x = -size.height
                    while (x < size.width + size.height) {
                        drawLine(
                            color = gridLineColor,
                            start = Offset(x, 0f),
                            end = Offset(x + size.height * 0.45f, size.height),
                            strokeWidth = 1.dp.toPx()
                        )
                        x += step
                    }
                }
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    AnimatedMonochromeBadgeArtwork(
                        shape = BadgeShapeKind.SHIELD,
                        trophyKind = IronTrophyKind.IRON_PR_ANVIL,
                        unlocked = true,
                        isPinned = true,
                        size = 72.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "MONOCHROME HALL",
                            fontFamily = IronMonoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp,
                            color = colors.secondaryText
                        )
                        Text(
                            text = "$lifetimeTrophies PR Trophies",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.primaryText
                        )
                        Text(
                            text = "$monthlyTrophies this month • Rank #$monthlyRank",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                }

                AnimatedMonochromeProgressRing(
                    progress = completionFraction,
                    centerLabel = "$unlockedCount/$totalMilestones",
                    subtitle = "Unlocked",
                    size = 86.dp
                )
            }

            // Crisp 3-metric Monochrome Telemetry Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MonoMetricTile(
                    label = "Peak Est. 1RM",
                    value = if (best1RmKg > 0.0) formatWeight(best1RmKg, unitSystem) else "—",
                    modifier = Modifier.weight(1f)
                )
                MonoMetricTile(
                    label = "Total Lift Gain",
                    value = if (totalLiftUpgradeKg > 0.0) formatWeightDelta(totalLiftUpgradeKg, unitSystem) else "0.0",
                    modifier = Modifier.weight(1f)
                )
                MonoMetricTile(
                    label = "Completion",
                    value = "${(completionFraction * 100).roundToInt()}%",
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = colors.border)

            // Pinned Profile Monochrome Badges Strip (up to 3)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pinned on Profile (${pinnedMilestones.size}/3)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.primaryText
                )
                if (pinnedMilestones.isEmpty()) {
                    Text(
                        text = "Tap any badge to pin",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                }
            }

            if (pinnedMilestones.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pinnedMilestones.take(3).forEach { badge ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceElevated,
                            border = BorderStroke(1.dp, colors.primaryText.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onInspectPinned(badge) }
                                .testTag("hero_pinned_badge_${badge.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AnimatedMonochromeBadgeArtwork(
                                    shape = badge.shape,
                                    trophyKind = badge.trophyKind,
                                    unlocked = badge.unlocked,
                                    isPinned = true,
                                    size = 38.dp
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = badge.shortChipLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
private fun MonoMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalIronColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontFamily = IronMonoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PersonalRecordShowcaseCard(
    record: ExercisePersonalRecord,
    unitSystem: String,
    onOpenExercise: () -> Unit,
    onSharePr: () -> Unit
) {
    val colors = LocalIronColors.current
    IronCard(
        onClick = onOpenExercise,
        modifier = Modifier.testTag("pr_record_card_${record.exerciseKey}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExerciseArtImage(
                exerciseName = record.exerciseName,
                contentDescription = record.exerciseName,
                cornerRadius = 10.dp,
                modifier = Modifier.size(50.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.exerciseName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Best: ${formatWeight(record.bestWeightKg, unitSystem)} × ${record.bestRepsAtPeak} • ${record.bestDateLabel}",
                    fontFamily = IronMonoFont,
                    fontSize = 11.sp,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatWeight(record.estimated1RmKg, unitSystem),
                    fontFamily = IronMonoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = colors.primaryText
                )
                Text(
                    text = "Est. 1RM",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = colors.secondaryText
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surfaceElevated,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Text(
                        text = "${record.totalPrEvents} PR${if (record.totalPrEvents == 1) "" else "s"} • ${record.totalSetsLogged} sets",
                        fontFamily = IronMonoFont,
                        fontSize = 10.sp,
                        color = colors.primaryText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (record.upgradeDeltaKg > 0.0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.primaryText
                    ) {
                        Text(
                            text = formatWeightDelta(record.upgradeDeltaKg, unitSystem),
                            fontFamily = IronMonoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.surface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .clickable(onClick = onSharePr)
                    .testTag("share_pr_${record.exerciseKey}")
            ) {
                Text(
                    text = "Share PR",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.primaryText,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun MonochromeBadgeGridCard(
    badge: TrackedMilestoneBadge,
    isPinned: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalIronColors.current
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(badge.id) { entered = true }

    val animatedProgress by animateFloatAsState(
        targetValue = if (entered) badge.progressFraction else 0f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "grid_badge_bar_${badge.id}"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (badge.unlocked) colors.surface else colors.surfaceElevated,
        border = BorderStroke(
            width = if (isPinned) 1.6.dp else 1.dp,
            color = when {
                isPinned -> colors.primaryText
                badge.unlocked -> colors.primaryText.copy(alpha = 0.28f)
                else -> colors.border
            }
        ),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("mono_badge_card_${badge.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = badge.category.uppercase(Locale.US),
                    fontFamily = IronMonoFont,
                    fontSize = 9.sp,
                    color = colors.secondaryText,
                    maxLines = 1
                )
                if (isPinned) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.primaryText
                    ) {
                        Text(
                            text = "PINNED",
                            fontFamily = IronMonoFont,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.surface,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else if (badge.unlocked) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(colors.primaryText),
                        contentAlignment = Alignment.Center
                    ) {
                        IronIcon(
                            type = IronIconType.CHECK,
                            contentDescription = "Unlocked",
                            size = 10.dp,
                            tint = colors.surface
                        )
                    }
                }
            }

            AnimatedMonochromeBadgeArtwork(
                shape = badge.shape,
                trophyKind = badge.trophyKind,
                unlocked = badge.unlocked,
                isPinned = isPinned,
                size = 62.dp
            )

            Text(
                text = badge.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (badge.unlocked) colors.primaryText else colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
                color = if (badge.unlocked) colors.primaryText else colors.secondaryText,
                trackColor = colors.border
            )

            Text(
                text = badge.progressText,
                fontFamily = IronMonoFont,
                fontSize = 10.sp,
                color = colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun NextMilestoneRow(
    badge: TrackedMilestoneBadge,
    onClick: () -> Unit
) {
    val colors = LocalIronColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("next_milestone_${badge.id}")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedMonochromeBadgeArtwork(
                shape = badge.shape,
                trophyKind = badge.trophyKind,
                unlocked = false,
                size = 44.dp,
                animateShimmer = false
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = badge.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${(badge.progressFraction * 100).roundToInt()}%",
                        fontFamily = IronMonoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = colors.primaryText
                    )
                }
                LinearProgressIndicator(
                    progress = { badge.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                    color = colors.primaryText,
                    trackColor = colors.border
                )
                Text(
                    text = "${badge.requirement} • ${badge.progressText}",
                    fontFamily = IronMonoFont,
                    fontSize = 10.sp,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CategoryMasteryBarRow(
    mastery: CategoryMasteryProgress,
    onClick: () -> Unit
) {
    val colors = LocalIronColors.current
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(mastery.category) { revealed = true }

    val animatedFraction by animateFloatAsState(
        targetValue = if (revealed) mastery.fraction else 0f,
        animationSpec = tween(durationMillis = 540, easing = FastOutSlowInEasing),
        label = "mastery_${mastery.category}"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = mastery.category,
                style = MaterialTheme.typography.labelLarge,
                color = colors.primaryText
            )
            Text(
                text = "${mastery.unlockedCount} / ${mastery.totalCount} unlocked",
                fontFamily = IronMonoFont,
                fontSize = 11.sp,
                color = colors.secondaryText
            )
        }
        LinearProgressIndicator(
            progress = { animatedFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = colors.primaryText,
            trackColor = colors.border
        )
    }
}
