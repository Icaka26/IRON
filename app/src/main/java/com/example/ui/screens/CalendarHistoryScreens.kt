package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AiPrDayPlan
import com.example.data.BIG_THREE_PR_LIFTS
import com.example.data.PrType
import com.example.data.SavedWeekArchiveItem
import com.example.data.ScheduledPrDayMarker
import com.example.data.SetTypeTag
import com.example.data.UNIT_EU_METRIC
import com.example.data.UserProfile
import com.example.data.WorkoutLog
import com.example.data.WorkoutPlan
import com.example.data.buildBigThreePrDayPlan
import com.example.data.formatWeight
import com.example.data.kgToDisplayWeight
import com.example.data.weightUnitLabel
import com.example.ui.components.AnatomicalMuscleMapCard
import com.example.ui.components.ExerciseArtImage
import com.example.ui.components.IronBadge
import com.example.ui.components.IronCard
import com.example.ui.components.IronIcon
import com.example.ui.components.IronIconType
import com.example.ui.components.IronPrimaryButton
import com.example.ui.components.IronSecondaryButton
import com.example.ui.components.IronSegmentedControl
import com.example.ui.components.musclesForSessionLogs
import com.example.ui.theme.IronGold
import com.example.ui.theme.IronMonoFont
import com.example.ui.theme.LocalIronColors
import com.example.ui.theme.MuscleHeatFreshGreen
import com.example.viewmodel.PrDayUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class DaySessionGroup(
    val dayKey: String,
    val dateLabel: String,
    val timestampMs: Long,
    val logs: List<WorkoutLog>,
    val totalVolumeKg: Double,
    val prCount: Int
)

/**
 * BRANCH 5 (TAB 5) — SCREENS 21 & 21B: Workout Calendar, AI PR Day Auto-Plan & Saved Week Archive:
 * - Embeddable directly as Tab 5 in the main 5-tab navigation shell (or inside CalendarHistoryDialog)
 * - Top Bar with `Now` quick jump (plus `<- Go Back` in modal mode or `Profile & Settings` utility shortcut in tab mode)
 * - Start Date to Today interactive calendar & timeline (Screen 21)
 * - AI Auto-Scheduled PR Day (Screen 21B) with warm-up progression + 1RM attempts
 * - Saved Past Week Plans (from start date to end date) & Saved Session Detail View
 */
@Composable
fun CalendarTabScreen(
    profile: UserProfile,
    plans: List<WorkoutPlan>,
    logs: List<WorkoutLog>,
    prDayState: PrDayUiState,
    initialSubTab: Int = 0,
    isModal: Boolean = false,
    onGenerateAiPrDay: (String?) -> Unit,
    onLoadPrDayIntoWorkout: (AiPrDayPlan) -> Unit,
    onOpenUtilityHub: () -> Unit = {},
    onDismiss: () -> Unit = {}
) {
    val colors = LocalIronColors.current
    val unitSystem = profile.unitSystem
    val wUnit = weightUnitLabel(unitSystem)

    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) } // 0 = Calendar (21), 1 = Big-3 PR Day (No AI), 2 = Weeks Plan
    var monthOffset by remember { mutableIntStateOf(0) } // 0 = current month
    var selectedSessionDetail by remember { mutableStateOf<DaySessionGroup?>(null) }
    var selectedWeekDetail by remember { mutableStateOf<SavedWeekArchiveItem?>(null) }
    var scheduledExtraPrDays by remember { mutableStateOf<List<ScheduledPrDayMarker>>(emptyList()) }

    val dayFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val prettyFmt = remember { SimpleDateFormat("EEE, MMM d, yyyy", Locale.US) }
    val shortDateFmt = remember { SimpleDateFormat("MMM d", Locale.US) }
    val monthHeaderFmt = remember { SimpleDateFormat("MMMM yyyy", Locale.US) }

    val completedLogs = remember(logs) { logs.filter { it.completed } }

    // Group completed logs by day (Start Date to Today timeline)
    val daySessions = remember(completedLogs) {
        completedLogs
            .groupBy { log ->
                val ms = (log.createdAt?.seconds ?: (System.currentTimeMillis() / 1000L)) * 1000L
                dayFmt.format(Date(ms))
            }
            .map { (key, list) ->
                val ms = (list.first().createdAt?.seconds ?: (System.currentTimeMillis() / 1000L)) * 1000L
                DaySessionGroup(
                    dayKey = key,
                    dateLabel = prettyFmt.format(Date(ms)),
                    timestampMs = ms,
                    logs = list,
                    totalVolumeKg = list.sumOf { it.weightKg * it.reps },
                    prCount = list.count { it.prType != PrType.NONE.name }
                )
            }
            .sortedByDescending { it.timestampMs }
    }

    val startDateLabel = remember(profile, daySessions) {
        val earliestLogMs = daySessions.minOfOrNull { it.timestampMs }
        val profileCreatedMs = profile.createdAt?.toDate()?.time
        val startMs = listOfNotNull(earliestLogMs, profileCreatedMs).minOrNull() ?: System.currentTimeMillis()
        shortDateFmt.format(Date(startMs))
    }
    val todayLabel = remember { shortDateFmt.format(Date()) }
    val activeDayKeys = remember(daySessions) { daySessions.map { it.dayKey }.toSet() }
    val prDayKeys = remember(daySessions) { daySessions.filter { it.prCount > 0 }.map { it.dayKey }.toSet() }

    // Build Saved Past Week Plans (from start date to end date)
    val savedWeeks = remember(completedLogs, plans) {
        val groupedByWeek = completedLogs.groupBy { log ->
            val cal = Calendar.getInstance()
            cal.timeInMillis = (log.createdAt?.seconds ?: (System.currentTimeMillis() / 1000L)) * 1000L
            cal.firstDayOfWeek = Calendar.MONDAY
            "${cal.get(Calendar.YEAR)}-W${cal.get(Calendar.WEEK_OF_YEAR)}"
        }
        val fromLogs = groupedByWeek.map { (wkId, wkLogs) ->
            val cal = Calendar.getInstance()
            cal.timeInMillis = (wkLogs.first().createdAt?.seconds ?: (System.currentTimeMillis() / 1000L)) * 1000L
            cal.firstDayOfWeek = Calendar.MONDAY
            cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            val startStr = shortDateFmt.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 6)
            val endStr = shortDateFmt.format(cal.time)
            val uniqueDays = wkLogs.map { dayFmt.format(Date((it.createdAt?.seconds ?: 0L) * 1000L)) }.distinct().size
            val matchedPlan = plans.firstOrNull()?.title?.ifBlank { "IRON Weekly Split" } ?: "IRON Weekly Split"
            SavedWeekArchiveItem(
                weekId = wkId,
                startDateLabel = startStr,
                endDateLabel = endStr,
                planTitle = matchedPlan,
                sessionsCount = uniqueDays.coerceAtLeast(1),
                totalSets = wkLogs.size,
                totalVolumeKg = wkLogs.sumOf { it.weightKg * it.reps },
                prCount = wkLogs.count { it.prType != PrType.NONE.name },
                logs = wkLogs
            )
        }.sortedByDescending { it.weekId }

        if (fromLogs.isNotEmpty()) {
            fromLogs
        } else {
            // Show saved plans even if no sets logged yet
            plans.mapIndexed { idx, p ->
                val created = p.createdAt?.toDate() ?: Date()
                val cal = Calendar.getInstance().apply { time = created }
                val startStr = shortDateFmt.format(cal.time)
                cal.add(Calendar.DAY_OF_YEAR, 6)
                val endStr = shortDateFmt.format(cal.time)
                SavedWeekArchiveItem(
                    weekId = "plan_${p.id}_$idx",
                    startDateLabel = startStr,
                    endDateLabel = endStr,
                    planTitle = p.title.ifBlank { p.focusDay },
                    sessionsCount = p.daysPerWeek,
                    totalSets = p.parsedExercises().sumOf { it.sets },
                    totalVolumeKg = p.parsedExercises().sumOf { it.sets * it.reps * it.targetWeightKg },
                    prCount = 0,
                    logs = emptyList()
                )
            }
        }
    }

    Surface(
        modifier = if (isModal) {
            Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .navigationBarsPadding()
        } else {
            Modifier
                .fillMaxSize()
                .background(colors.background)
        },
        color = colors.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar with `<- Go Back` (modal) or `Utility` (Tab 5) and `Now` quick jump (Screen 21 spec)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isModal) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .clickable(onClick = onDismiss)
                            .testTag("calendar_go_back_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IronIcon(IronIconType.BACK, "Go Back", size = 15.dp, tint = colors.primaryText)
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Go Back",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.primaryText
                            )
                        }
                    }
                } else {
                    Column {
                        Text(
                            text = "Calendar & PR Day",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.primaryText
                        )
                        Text(
                            text = "Done days, Big-3 PR schedule & saved weeks",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText
                        )
                    }
                }

                if (isModal) {
                    Text(
                        text = "History & PR Day",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primaryText
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isModal) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .clickable(onClick = onOpenUtilityHub)
                                .testTag("calendar_open_utility_button")
                        ) {
                            Box(modifier = Modifier.padding(8.dp)) {
                                IronIcon(
                                    type = IronIconType.PROFILE,
                                    contentDescription = "Open Profile & Settings",
                                    size = 18.dp,
                                    tint = colors.primaryText
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.buttonBg,
                        modifier = Modifier
                            .clickable {
                                monthOffset = 0
                                subTab = 0
                            }
                            .testTag("calendar_now_button")
                    ) {
                        Text(
                            text = "Now",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.buttonFg,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
                HorizontalDivider(color = colors.border)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    IronSegmentedControl(
                        options = listOf("Calendar", "Big-3 PR Day", "Weeks Plan"),
                        selectedIndex = subTab,
                        onSelect = { subTab = it }
                    )
                }

                when (subTab) {
                    0 -> {
                        // --- SCREEN 21: CALENDAR HISTORY + START DATE TO TODAY TIMELINE ---
                        val displayCal = remember(monthOffset) {
                            Calendar.getInstance().apply {
                                set(Calendar.DAY_OF_MONTH, 1)
                                add(Calendar.MONTH, monthOffset)
                            }
                        }
                        val monthLabel = monthHeaderFmt.format(displayCal.time)
                        val daysInMonth = displayCal.getActualMaximum(Calendar.DAY_OF_MONTH)
                        val firstDow = (displayCal.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Mon=0 .. Sun=6
                        val todayKey = dayFmt.format(Date())

                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Start Date to Today Summary Strip
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.accentTint,
                                    border = BorderStroke(1.dp, colors.accentBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "TRAINING TIMELINE",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.8.sp,
                                                color = colors.accent
                                            )
                                            Text(
                                                text = "$startDateLabel -> $todayLabel (Today)",
                                                fontFamily = IronMonoFont,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.primaryText
                                            )
                                        }
                                        IronBadge(
                                            text = "${daySessions.size} Sessions",
                                            containerColor = colors.surface,
                                            contentColor = colors.accent,
                                            borderColor = colors.accentBorder
                                        )
                                    }
                                }
                            }

                            // Monthly Interactive Calendar Grid
                            item {
                                IronCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(onClick = { monthOffset -= 1 }, modifier = Modifier.size(36.dp)) {
                                            IronIcon(IronIconType.BACK, "Previous Month", size = 16.dp, tint = colors.primaryText)
                                        }
                                        Text(
                                            text = monthLabel,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.primaryText
                                        )
                                        IconButton(
                                            onClick = { if (monthOffset < 0) monthOffset += 1 },
                                            enabled = monthOffset < 0,
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            IronIcon(
                                                IronIconType.ARROW_RIGHT,
                                                "Next Month",
                                                size = 16.dp,
                                                tint = if (monthOffset < 0) colors.primaryText else colors.border
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                                            Text(
                                                text = d,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.secondaryText,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))

                                    val totalCells = firstDow + daysInMonth
                                    val rows = (totalCells + 6) / 7
                                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        for (r in 0 until rows) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                for (c in 0 until 7) {
                                                    val dayNum = r * 7 + c - firstDow + 1
                                                    if (dayNum !in 1..daysInMonth) {
                                                        Spacer(modifier = Modifier.weight(1f))
                                                    } else {
                                                        val cellCal = (displayCal.clone() as Calendar).apply {
                                                            set(Calendar.DAY_OF_MONTH, dayNum)
                                                        }
                                                        val key = dayFmt.format(cellCal.time)
                                                        val isToday = key == todayKey
                                                        val hasWorkout = key in activeDayKeys
                                                        val hasPr = key in prDayKeys
                                                        val isPlannedPr = scheduledExtraPrDays.any { it.dateKey == key }

                                                        Box(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .aspectRatio(1f)
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .background(
                                                                    when {
                                                                        hasPr || isPlannedPr -> colors.goldTint
                                                                        hasWorkout -> colors.buttonBg
                                                                        isToday -> colors.surfaceSubtle
                                                                        else -> colors.surfaceElevated
                                                                    }
                                                                )
                                                                .border(
                                                                    width = if (isToday || hasPr || isPlannedPr) 1.5.dp else 0.5.dp,
                                                                    color = when {
                                                                        hasPr || isPlannedPr -> IronGold
                                                                        isToday -> colors.primaryText
                                                                        hasWorkout -> colors.buttonBg
                                                                        else -> colors.border
                                                                    },
                                                                    shape = RoundedCornerShape(8.dp)
                                                                )
                                                                .clickable(enabled = hasWorkout) {
                                                                    selectedSessionDetail = daySessions.firstOrNull { it.dayKey == key }
                                                                },
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                                Text(
                                                                    text = "$dayNum",
                                                                    fontFamily = IronMonoFont,
                                                                    fontSize = 11.sp,
                                                                    fontWeight = if (isToday || hasWorkout || isPlannedPr) FontWeight.Bold else FontWeight.Medium,
                                                                    color = when {
                                                                        hasWorkout && !hasPr && !isPlannedPr -> colors.buttonFg
                                                                        else -> colors.primaryText
                                                                    }
                                                                )
                                                                if (hasPr || isPlannedPr) {
                                                                    Text(
                                                                        text = "PR",
                                                                        fontFamily = IronMonoFont,
                                                                        fontSize = 7.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = colors.goldDeep
                                                                    )
                                                                } else if (hasWorkout) {
                                                                    Text(
                                                                        text = "✓",
                                                                        fontSize = 8.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = colors.buttonFg
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Timeline Sessions List
                            item {
                                Text(
                                    text = "Session Timeline ($startDateLabel -> $todayLabel)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.primaryText
                                )
                            }

                            if (daySessions.isEmpty()) {
                                item {
                                    IronCard {
                                        Text(
                                            text = "No completed training sessions yet. Finish your first workout to populate your timeline and muscle heatmaps.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.secondaryText
                                        )
                                    }
                                }
                            } else {
                                items(daySessions, key = { it.dayKey }) { session ->
                                    val dropCount = session.logs.count { SetTypeTag.fromRaw(it.setType) == SetTypeTag.DROP }
                                    val superCount = session.logs.count { SetTypeTag.fromRaw(it.setType) == SetTypeTag.SUPERSET }
                                    IronCard(
                                        onClick = { selectedSessionDetail = session },
                                        contentPadding = PaddingValues(14.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = session.dateLabel,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = colors.primaryText
                                                    )
                                                    IronBadge(
                                                        text = "Done ✓",
                                                        containerColor = colors.buttonBg,
                                                        contentColor = colors.buttonFg,
                                                        borderColor = colors.buttonBg
                                                    )
                                                }
                                                Spacer(Modifier.height(3.dp))
                                                Text(
                                                    text = "${session.logs.size} sets • ${String.format(Locale.US, "%,.0f", kgToDisplayWeight(session.totalVolumeKg, unitSystem))} $wUnit • ${session.logs.map { it.exerciseName }.distinct().take(2).joinToString(", ")}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.secondaryText,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (dropCount > 0 || superCount > 0) {
                                                    Spacer(Modifier.height(5.dp))
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        if (dropCount > 0) {
                                                            IronBadge(text = "$dropCount Dropset")
                                                        }
                                                        if (superCount > 0) {
                                                            IronBadge(text = "$superCount Superset")
                                                        }
                                                    }
                                                }
                                            }
                                            if (session.prCount > 0) {
                                                IronBadge(
                                                    text = "${session.prCount} PR",
                                                    containerColor = colors.goldTint,
                                                    contentColor = colors.goldDeep,
                                                    borderColor = colors.goldBorder
                                                )
                                            }
                                            Spacer(Modifier.width(6.dp))
                                            IronIcon(IronIconType.ARROW_RIGHT, "Open session", size = 15.dp, tint = colors.secondaryText)
                                        }
                                    }
                                }
                            }

                            item { Spacer(Modifier.height(16.dp)) }
                        }
                    }

                    1 -> {
                        // --- BIG-3 ONLY PR DAY PLANNER (NO AI — BENCH PRESS, SQUAT, DEADLIFT ONLY) ---
                        var selectedLift by remember { mutableStateOf(BIG_THREE_PR_LIFTS.first()) }
                        var cadenceWeeks by remember { mutableIntStateOf(6) }
                        var customDaysAhead by remember { mutableStateOf<Int?>(null) }

                        val computedPlan = remember(selectedLift, completedLogs, profile, cadenceWeeks, customDaysAhead) {
                            buildBigThreePrDayPlan(
                                requestedLift = selectedLift,
                                logs = completedLogs,
                                profile = profile,
                                cadenceWeeks = cadenceWeeks,
                                customDaysFromNow = customDaysAhead
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            IronCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IronIcon(IronIconType.TROPHY, "Big-3 PR Day", size = 20.dp, tint = IronGold, filled = true)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Big-3 PR Day Schedule", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "PR Day is strictly for the Big 3 powerlifts — Bench Press, Squat, and Deadlift. Calculated instantly from your logs & chosen testing cycle (no AI needed).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText
                                )
                                Spacer(Modifier.height(12.dp))
                                Text("Select Big-3 Lift", style = MaterialTheme.typography.labelMedium, color = colors.primaryText)
                                Spacer(Modifier.height(6.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    BIG_THREE_PR_LIFTS.forEach { lift ->
                                        val sel = lift == selectedLift
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (sel) colors.buttonBg else colors.surfaceElevated,
                                            border = BorderStroke(if (sel) 1.5.dp else 1.dp, if (sel) colors.buttonBg else colors.border),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { selectedLift = lift }
                                                .testTag("pr_lift_${lift.lowercase(Locale.US).replace(" ", "_")}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                ExerciseArtImage(
                                                    exerciseName = lift,
                                                    contentDescription = lift,
                                                    cornerRadius = 8.dp,
                                                    modifier = Modifier.size(38.dp)
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Text(
                                                    text = lift,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (sel) colors.buttonFg else colors.primaryText,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (sel) {
                                                    IronIcon(IronIconType.CHECK, "Selected", size = 15.dp, tint = colors.buttonFg)
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(14.dp))
                                Text("How often do you test PRs?", style = MaterialTheme.typography.labelMedium, color = colors.primaryText)
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        2 to "2 Wks",
                                        4 to "4 Wks",
                                        6 to "6 Wks",
                                        8 to "8 Wks"
                                    ).forEach { (wks, lbl) ->
                                        val active = customDaysAhead == null && cadenceWeeks == wks
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (active) colors.buttonBg else colors.surfaceElevated,
                                            border = BorderStroke(1.dp, if (active) colors.buttonBg else colors.border),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    cadenceWeeks = wks
                                                    customDaysAhead = null
                                                }
                                        ) {
                                            Text(
                                                text = lbl,
                                                fontFamily = IronMonoFont,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (active) colors.buttonFg else colors.primaryText,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(vertical = 8.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
                                Text("Or test sooner / add custom PR day:", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        3 to "In 3d",
                                        7 to "In 7d",
                                        14 to "In 14d",
                                        21 to "In 21d"
                                    ).forEach { (days, lbl) ->
                                        val active = customDaysAhead == days
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (active) colors.buttonBg else colors.surfaceElevated,
                                            border = BorderStroke(1.dp, if (active) colors.buttonBg else colors.border),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { customDaysAhead = days }
                                        ) {
                                            Text(
                                                text = lbl,
                                                fontFamily = IronMonoFont,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (active) colors.buttonFg else colors.primaryText,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(vertical = 7.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(12.dp))
                                IronSecondaryButton(
                                    text = "+ Add This PR Day to Calendar (${computedPlan.scheduledDateLabel})",
                                    testTag = "add_custom_pr_day_calendar_button",
                                    onClick = {
                                        val offsetDays = customDaysAhead ?: (cadenceWeeks * 7)
                                        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offsetDays.coerceAtMost(60)) }
                                        val marker = ScheduledPrDayMarker(
                                            id = "${selectedLift}_${System.currentTimeMillis()}",
                                            liftName = selectedLift,
                                            dateKey = dayFmt.format(cal.time),
                                            dateLabel = computedPlan.scheduledDateLabel,
                                            targetWeightKg = computedPlan.targetNewPrKg,
                                            cadenceLabel = if (customDaysAhead != null) "Custom (+${customDaysAhead}d)" else "Every ${cadenceWeeks}w"
                                        )
                                        scheduledExtraPrDays = (scheduledExtraPrDays + marker).distinctBy { "${it.liftName}_${it.dateKey}" }
                                        onGenerateAiPrDay(selectedLift)
                                    }
                                )
                            }

                            if (scheduledExtraPrDays.isNotEmpty()) {
                                IronCard {
                                    Text("Scheduled Big-3 PR Days (${scheduledExtraPrDays.size})", style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                                    Spacer(Modifier.height(6.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        scheduledExtraPrDays.forEach { m ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(m.liftName, style = MaterialTheme.typography.labelLarge, color = colors.primaryText)
                                                    Text("${m.dateLabel} • ${m.cadenceLabel}", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                                                }
                                                IronBadge(
                                                    text = formatWeight(m.targetWeightKg, unitSystem),
                                                    containerColor = colors.goldTint,
                                                    contentColor = colors.goldDeep,
                                                    borderColor = colors.goldBorder
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Instant Science-Calculated Readiness & Target Card
                            IronCard(
                                containerColor = colors.surfaceElevated,
                                borderColor = colors.primaryText
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IronBadge(
                                        text = "Recommended: ${computedPlan.scheduledDateLabel}",
                                        containerColor = colors.buttonBg,
                                        contentColor = colors.buttonFg,
                                        borderColor = colors.buttonBg
                                    )
                                    IronBadge(
                                        text = "Target: ${formatWeight(computedPlan.targetNewPrKg, unitSystem)}",
                                        containerColor = colors.goldTint,
                                        contentColor = colors.goldDeep,
                                        borderColor = colors.goldBorder
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(computedPlan.headline, style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                                Text(
                                    text = "${computedPlan.primaryLift} • Est. 1RM: ${formatWeight(computedPlan.currentEstimated1RmKg, unitSystem)}",
                                    fontFamily = IronMonoFont,
                                    fontSize = 12.sp,
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(computedPlan.readinessRationale, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                            }

                            // Warm-Up Ramp Plan
                            IronCard {
                                Text("Warm-Up Progression Ramp", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                                Spacer(Modifier.height(8.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    computedPlan.warmups.forEach { step ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = colors.surfaceElevated,
                                            border = BorderStroke(1.dp, colors.border),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(step.label, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                                                    Text(
                                                        text = "${step.percentLabel} • Rest ${formatRestShort(step.restSeconds)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.secondaryText
                                                    )
                                                }
                                                Text(
                                                    text = "${formatWeight(step.weightKg, unitSystem)} × ${step.reps}",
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

                            // 1RM Attempt Ladder
                            IronCard {
                                Text("1RM Attempt Plan", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                                Spacer(Modifier.height(8.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    computedPlan.attempts.forEach { att ->
                                        val isTarget = att.attemptNumber == 2
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isTarget) colors.goldTint else colors.surfaceElevated,
                                            border = BorderStroke(1.dp, if (isTarget) colors.goldBorder else colors.border),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                    Text(
                                                        text = "Attempt ${att.attemptNumber} • ${att.tierLabel}",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = colors.primaryText
                                                    )
                                                    Text(
                                                        text = att.confidenceNote,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = colors.secondaryText
                                                    )
                                                }
                                                Text(
                                                    text = formatWeight(att.targetWeightKg, unitSystem),
                                                    fontFamily = IronMonoFont,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp,
                                                    color = if (isTarget) colors.goldDeep else colors.primaryText
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                IronPrimaryButton(
                                    text = "Start ${computedPlan.primaryLift} PR Session",
                                    testTag = "load_pr_day_into_workout_button",
                                    onClick = {
                                        onLoadPrDayIntoWorkout(computedPlan)
                                        onDismiss()
                                    }
                                )
                            }

                            Spacer(Modifier.height(16.dp))
                        }
                    }

                    else -> {
                        // --- SCREEN 22 ARCHIVE: SAVED PAST WEEK PLANS (START TO END) ---
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Text(
                                    text = "Saved Week Plans (Start -> End)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.primaryText
                                )
                            }

                            if (savedWeeks.isEmpty()) {
                                item {
                                    IronCard {
                                        Text(
                                            text = "Your weekly plans and completed training weeks will archive here automatically.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.secondaryText
                                        )
                                    }
                                }
                            } else {
                                items(savedWeeks, key = { it.weekId }) { week ->
                                    val wkDrops = week.logs.count { SetTypeTag.fromRaw(it.setType) == SetTypeTag.DROP }
                                    val wkSupers = week.logs.count { SetTypeTag.fromRaw(it.setType) == SetTypeTag.SUPERSET }
                                    IronCard(
                                        onClick = { selectedWeekDetail = week },
                                        contentPadding = PaddingValues(14.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    IronBadge(
                                                        text = "${week.startDateLabel} -> ${week.endDateLabel}",
                                                        containerColor = colors.surfaceElevated,
                                                        contentColor = colors.primaryText,
                                                        borderColor = colors.border
                                                    )
                                                    if (week.logs.isNotEmpty()) {
                                                        IronBadge(
                                                            text = "Saved ✓",
                                                            containerColor = colors.buttonBg,
                                                            contentColor = colors.buttonFg,
                                                            borderColor = colors.buttonBg
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.height(6.dp))
                                                Text(week.planTitle, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                                                Text(
                                                    text = "${week.sessionsCount} days • ${week.totalSets} sets • ${String.format(Locale.US, "%,.0f", kgToDisplayWeight(week.totalVolumeKg, unitSystem))} $wUnit",
                                                    fontFamily = IronMonoFont,
                                                    fontSize = 11.sp,
                                                    color = colors.secondaryText
                                                )
                                                if (wkDrops > 0 || wkSupers > 0) {
                                                    Spacer(Modifier.height(4.dp))
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        if (wkDrops > 0) IronBadge(text = "$wkDrops Dropset")
                                                        if (wkSupers > 0) IronBadge(text = "$wkSupers Superset")
                                                    }
                                                }
                                            }
                                            if (week.prCount > 0) {
                                                IronBadge(
                                                    text = "${week.prCount} PR",
                                                    containerColor = colors.goldTint,
                                                    contentColor = colors.goldDeep,
                                                    borderColor = colors.goldBorder
                                                )
                                            }
                                            Spacer(Modifier.width(6.dp))
                                            IronIcon(IronIconType.ARROW_RIGHT, "Open week detail", size = 15.dp, tint = colors.secondaryText)
                                        }
                                    }
                                }
                            }

                            item { Spacer(Modifier.height(16.dp)) }
                        }
                    }
                }
            }
        }

    // Saved Session Detail View Modal
    selectedSessionDetail?.let { session ->
        SavedSessionDetailDialog(
            title = session.dateLabel,
            subtitle = "${session.logs.size} sets • ${String.format(Locale.US, "%,.0f", kgToDisplayWeight(session.totalVolumeKg, unitSystem))} $wUnit",
            logs = session.logs,
            unitSystem = unitSystem,
            onDismiss = { selectedSessionDetail = null }
        )
    }

    // Saved Week Detail View Modal
    selectedWeekDetail?.let { week ->
        SavedSessionDetailDialog(
            title = "${week.startDateLabel} -> ${week.endDateLabel}",
            subtitle = "${week.planTitle} • ${week.totalSets} sets • ${String.format(Locale.US, "%,.0f", kgToDisplayWeight(week.totalVolumeKg, unitSystem))} $wUnit",
            logs = week.logs,
            unitSystem = unitSystem,
            onDismiss = { selectedWeekDetail = null }
        )
    }
}

@Composable
fun CalendarHistoryDialog(
    profile: UserProfile,
    plans: List<WorkoutPlan>,
    logs: List<WorkoutLog>,
    prDayState: PrDayUiState,
    initialSubTab: Int = 0,
    onGenerateAiPrDay: (String?) -> Unit,
    onLoadPrDayIntoWorkout: (AiPrDayPlan) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CalendarTabScreen(
            profile = profile,
            plans = plans,
            logs = logs,
            prDayState = prDayState,
            initialSubTab = initialSubTab,
            isModal = true,
            onGenerateAiPrDay = onGenerateAiPrDay,
            onLoadPrDayIntoWorkout = onLoadPrDayIntoWorkout,
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun SavedSessionDetailDialog(
    title: String,
    subtitle: String,
    logs: List<WorkoutLog>,
    unitSystem: String,
    onDismiss: () -> Unit
) {
    val colors = LocalIronColors.current
    val heatmap = remember(logs) { musclesForSessionLogs(logs) }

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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(44.dp)) {
                        IronIcon(IronIconType.BACK, "Back", size = 20.dp, tint = colors.primaryText)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                    }
                }
                HorizontalDivider(color = colors.border)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (logs.isNotEmpty()) {
                        AnatomicalMuscleMapCard(
                            activation = heatmap,
                            title = "Session Muscle Heatmap",
                            subtitle = "Green (Fresh) -> Red (Peak Load)",
                            figureHeight = 164.dp
                        )
                    }

                    if (logs.isEmpty()) {
                        IronCard {
                            Text(
                                text = "Saved plan archived with no completed set logs during this week.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                        }
                    } else {
                        val grouped = logs.groupBy { it.exerciseName }
                        grouped.forEach { (exName, exLogs) ->
                            IronCard(contentPadding = PaddingValues(14.dp)) {
                                Text(exName, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                                Spacer(Modifier.height(6.dp))
                                exLogs.forEachIndexed { idx, l ->
                                    val isPr = l.prType != PrType.NONE.name
                                    val sType = SetTypeTag.fromRaw(l.setType)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "Set ${idx + 1} • ${formatWeight(l.weightKg, unitSystem)} × ${l.reps} reps",
                                                fontFamily = IronMonoFont,
                                                fontSize = 12.sp,
                                                color = colors.primaryText
                                            )
                                            if (sType != SetTypeTag.NORMAL) {
                                                IronBadge(text = sType.fullName)
                                            }
                                        }
                                        if (isPr) {
                                            IronBadge(
                                                text = "PR ★",
                                                containerColor = colors.goldTint,
                                                contentColor = colors.goldDeep,
                                                borderColor = colors.goldBorder
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
