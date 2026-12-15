package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserProfile
import com.example.data.WorkoutLog
import com.example.data.formatRemainingFreeze
import com.example.data.isHolidayActive
import com.example.data.isTodayScheduledRestDay
import com.example.data.weekdayShortLabel
import androidx.compose.foundation.verticalScroll
import com.example.ui.theme.IronForgeOrange
import com.example.ui.theme.IronGold
import com.example.ui.theme.IronMonoFont
import com.example.ui.theme.LocalIronColors
import com.example.ui.theme.MuscleHeatHighOrange
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class HeatmapDayCell(
    val dayKey: String,
    val isoDayOfWeek: Int, // 1=Mon .. 7=Sun
    val setsLogged: Int,
    val isFuture: Boolean,
    val isToday: Boolean,
    val isScheduledRestDay: Boolean
)

/**
 * GitHub Contributions-style 52-week Workout Activity Graph.
 * Shows Mon/Wed/Fri row labels, month headers across the year, emerald intensity squares (0..4),
 * plus Rest Day & 16-Hour Freeze / Holiday indicators.
 */
@Composable
fun WorkoutActivityHeatmapCard(
    workoutLogs: List<WorkoutLog>,
    profile: UserProfile,
    onOpenStreakSettings: () -> Unit,
    showOuterCard: Boolean = true,
    showShieldButton: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = LocalIronColors.current
    val dayFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val monthFmt = remember { SimpleDateFormat("MMM", Locale.US) }

    val freezeRemaining = remember(profile.streakFreezeUntilMs) {
        formatRemainingFreeze(profile.streakFreezeUntilMs)
    }
    val holidayActive = remember(profile.holidayModeEnabled, profile.holidayUntilMs) {
        isHolidayActive(profile)
    }
    val todayIsRest = remember(profile.restDaysOfWeek) {
        isTodayScheduledRestDay(profile.restDaysOfWeek)
    }

    // Aggregate completed sets per calendar day
    val countsByDay = remember(workoutLogs) {
        val map = mutableMapOf<String, Int>()
        workoutLogs.filter { it.completed }.forEach { log ->
            val date = log.createdAt?.toDate() ?: Date()
            val key = dayFmt.format(date)
            map[key] = (map[key] ?: 0) + 1
        }
        map
    }

    val totalWorkoutsYear = remember(countsByDay) { countsByDay.size }

    // Build 53 week columns ending on the current week (Sunday..Saturday rows like GitHub)
    val (weeks, monthLabels) = remember(countsByDay, profile.restDaysOfWeek) {
        val todayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayKey = dayFmt.format(todayCal.time)
        val todayMs = todayCal.timeInMillis

        // Align start to Sunday 52 weeks ago
        val startCal = (todayCal.clone() as Calendar).apply {
            add(Calendar.WEEK_OF_YEAR, -52)
            set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
        }

        val weekCols = mutableListOf<List<HeatmapDayCell>>()
        val labels = mutableListOf<String>()
        var lastMonth = -1

        val cursor = startCal.clone() as Calendar
        for (w in 0 until 53) {
            val col = mutableListOf<HeatmapDayCell>()
            val colMonth = cursor.get(Calendar.MONTH)
            if (colMonth != lastMonth) {
                labels.add(monthFmt.format(cursor.time))
                lastMonth = colMonth
            } else {
                labels.add("")
            }
            for (d in 0 until 7) {
                val key = dayFmt.format(cursor.time)
                val calDow = cursor.get(Calendar.DAY_OF_WEEK)
                val isoDow = if (calDow == Calendar.SUNDAY) 7 else calDow - 1
                val isFuture = cursor.timeInMillis > todayMs
                col.add(
                    HeatmapDayCell(
                        dayKey = key,
                        isoDayOfWeek = isoDow,
                        setsLogged = countsByDay[key] ?: 0,
                        isFuture = isFuture,
                        isToday = key == todayKey,
                        isScheduledRestDay = isoDow in profile.restDaysOfWeek
                    )
                )
                cursor.add(Calendar.DAY_OF_YEAR, 1)
            }
            weekCols.add(col)
        }
        weekCols to labels
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(Unit) {
        scrollState.scrollTo(scrollState.maxValue)
    }

    val emptyCellColor = if (colors.isDark) Color(0xFF16161A) else Color(0xFFF4F4F5)
    val emptyBorderColor = if (colors.isDark) Color(0xFF2E2E36) else Color(0xFFDFDFE4)
    val restTintColor = if (colors.isDark) Color(0xFF202026) else Color(0xFFE4E4E8)
    val level1 = if (colors.isDark) Color(0xFF3F3F46) else Color(0xFFD4D4D8)
    val level2 = if (colors.isDark) Color(0xFF71717A) else Color(0xFFA1A1AA)
    val level3 = if (colors.isDark) Color(0xFFB4B4BC) else Color(0xFF52525B)
    val level4 = if (colors.isDark) Color(0xFFFAFAFC) else Color(0xFF0E0E10)
    val freezeColor = if (colors.isDark) Color(0xFFA1A1AA) else Color(0xFF52525B)

    val content: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$totalWorkoutsYear workout day${if (totalWorkoutsYear == 1) "" else "s"} in the last year",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.primaryText
                    )
                    Spacer(Modifier.height(2.dp))
                    val statusSummary = when {
                        freezeRemaining != null -> "16h Freeze Active • $freezeRemaining left"
                        holidayActive -> "Holiday Timeout Active • Streak Paused"
                        todayIsRest -> "Scheduled Rest Day • Streak Protected"
                        else -> "${profile.streakDays}-day fire streak • ${profile.restDaysOfWeek.joinToString("/") { weekdayShortLabel(it) }} rest"
                    }
                    Text(
                        text = statusSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            freezeRemaining != null -> freezeColor
                            holidayActive -> IronGold
                            else -> colors.secondaryText
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (showShieldButton) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceSubtle,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .clickable(onClick = onOpenStreakSettings)
                            .testTag("streak_settings_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IronIcon(
                                type = if (freezeRemaining != null) IronIconType.SNOWFLAKE
                                else if (holidayActive) IronIconType.HOLIDAY
                                else IronIconType.STREAK_FLAME,
                                contentDescription = "Streak Shield",
                                size = 14.dp,
                                tint = if (freezeRemaining != null) freezeColor else MuscleHeatHighOrange,
                                filled = freezeRemaining == null && !holidayActive
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Streak Shield",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.primaryText
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Bordered GitHub-style matrix box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (colors.isDark) Color(0xFF0A0C10) else colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.Top) {
                        Column(
                            modifier = Modifier.padding(top = 17.dp, end = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val dayLabels = listOf("", "Mon", "", "Wed", "", "Fri", "")
                            dayLabels.forEach { lbl ->
                                Box(
                                    modifier = Modifier.height(11.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (lbl.isNotEmpty()) {
                                        Text(
                                            text = lbl,
                                            fontSize = 9.sp,
                                            lineHeight = 10.sp,
                                            color = colors.secondaryText
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(scrollState),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            weeks.forEachIndexed { colIndex, days ->
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                    horizontalAlignment = Alignment.Start
                                ) {
                                    Box(modifier = Modifier.height(14.dp)) {
                                        val mLbl = monthLabels[colIndex]
                                        if (mLbl.isNotEmpty()) {
                                            Text(
                                                text = mLbl,
                                                fontSize = 9.sp,
                                                lineHeight = 11.sp,
                                                color = colors.secondaryText,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    days.forEach { cell ->
                                        if (cell.isFuture) {
                                            Spacer(Modifier.size(11.dp))
                                        } else {
                                            val fill = when {
                                                cell.isToday && freezeRemaining != null && cell.setsLogged == 0 -> freezeColor.copy(alpha = 0.7f)
                                                cell.setsLogged >= 12 -> level4
                                                cell.setsLogged >= 7 -> level3
                                                cell.setsLogged >= 3 -> level2
                                                cell.setsLogged >= 1 -> level1
                                                cell.isScheduledRestDay -> restTintColor
                                                else -> emptyCellColor
                                            }
                                            val cellBorder = when {
                                                cell.isToday && freezeRemaining != null -> freezeColor
                                                cell.isToday -> MuscleHeatHighOrange
                                                cell.setsLogged > 0 -> Color.Transparent
                                                else -> emptyBorderColor
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(11.dp)
                                                    .clip(RoundedCornerShape(2.5.dp))
                                                    .background(fill)
                                                    .border(
                                                        width = if (cell.isToday) 1.2.dp else 0.7.dp,
                                                        color = cellBorder,
                                                        shape = RoundedCornerShape(2.5.dp)
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (freezeRemaining != null) "Streak frozen ($freezeRemaining)"
                            else "Rest days & 16h freeze protect streak",
                            fontSize = 10.sp,
                            color = colors.secondaryText
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text("Less", fontSize = 10.sp, color = colors.secondaryText)
                            listOf(emptyCellColor, level1, level2, level3, level4).forEachIndexed { idx, col ->
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(col)
                                        .border(
                                            0.7.dp,
                                            if (idx == 0) emptyBorderColor else Color.Transparent,
                                            RoundedCornerShape(2.dp)
                                        )
                                )
                            }
                            Text("More", fontSize = 10.sp, color = colors.secondaryText)
                        }
                    }
                }
            }
        }
    }

    if (showOuterCard) {
        IronCard(
            modifier = modifier
                .fillMaxWidth()
                .testTag("workout_activity_heatmap_card")
        ) {
            content()
        }
    } else {
        Box(modifier = modifier.fillMaxWidth().testTag("workout_activity_heatmap_card")) {
            content()
        }
    }
}

/**
 * Interactive Streak & Training Consistency Dialog:
 * - Shows how you have trained (GitHub-style 52-week consistency heatmap)
 * - Shows active Fire Streak + live 16-Hour Post-Workout Streak Freeze countdown
 * - Lets user pick weekly Rest Days (Mon..Sun) so resting never resets the streak
 * - Lets user activate/cancel Holiday Mode Timeout (3d, 7d, 14d)
 * - Optional shortcut to full Calendar History & AI PR Day
 */
@Composable
fun StreakProtectionDialog(
    profile: UserProfile,
    workoutLogs: List<WorkoutLog> = emptyList(),
    onToggleRestDay: (Int) -> Unit,
    onSetHolidayMode: (enabled: Boolean, days: Int) -> Unit,
    onOpenCalendarHistory: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val colors = LocalIronColors.current
    val freezeRemaining = formatRemainingFreeze(profile.streakFreezeUntilMs)
    val holidayActive = isHolidayActive(profile)
    val dateFmt = remember { SimpleDateFormat("MMM d", Locale.US) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IronIcon(
                    type = IronIconType.STREAK_FLAME,
                    contentDescription = null,
                    size = 24.dp,
                    tint = MuscleHeatHighOrange,
                    filled = true
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "${profile.streakDays}-Day Fire Streak",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = colors.primaryText
                    )
                    Text(
                        text = "Training Consistency • Rest Days • 16h Freeze",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 0. GitHub-style Training Consistency Heatmap ("How You've Trained")
                WorkoutActivityHeatmapCard(
                    workoutLogs = workoutLogs,
                    profile = profile,
                    onOpenStreakSettings = {},
                    showOuterCard = false,
                    showShieldButton = false
                )

                if (onOpenCalendarHistory != null) {
                    IronSecondaryButton(
                        text = "Open Full Calendar History & PR Day",
                        onClick = {
                            onDismiss()
                            onOpenCalendarHistory()
                        },
                        testTag = "streak_open_calendar_history_button"
                    )
                }

                HorizontalDivider(color = colors.border)

                // 1. Automatic 16-Hour Post-Workout Freeze Status
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceSubtle,
                    border = BorderStroke(
                        1.dp,
                        if (freezeRemaining != null) colors.primaryText else colors.border
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IronIcon(
                            type = IronIconType.SNOWFLAKE,
                            contentDescription = "16h Freeze",
                            size = 20.dp,
                            tint = if (freezeRemaining != null) colors.primaryText else colors.secondaryText
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (freezeRemaining != null) "16-Hour Streak Freeze ACTIVE" else "16-Hour Post-Workout Freeze",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.primaryText
                            )
                            Text(
                                text = if (freezeRemaining != null) {
                                    "Protected for $freezeRemaining — triggered when you finished your workout."
                                } else {
                                    "Finish any workout session to lock & freeze your streak for 16 hours automatically."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                        }
                    }
                }

                HorizontalDivider(color = colors.border)

                // 2. Scheduled Rest Days (Mon - Sun)
                Column {
                    Text(
                        text = "Scheduled Rest Days",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.primaryText
                    )
                    Text(
                        text = "Resting on selected days keeps your fire streak alive.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        (1..7).forEach { isoDay ->
                            val isRest = isoDay in profile.restDaysOfWeek
                            Surface(
                                shape = CircleShape,
                                color = if (isRest) colors.buttonBg else colors.surfaceSubtle,
                                border = BorderStroke(1.dp, if (isRest) colors.buttonBg else colors.border),
                                modifier = Modifier
                                    .size(36.dp)
                                    .clickable { onToggleRestDay(isoDay) }
                                    .testTag("rest_day_toggle_$isoDay")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = weekdayShortLabel(isoDay).take(2),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isRest) colors.buttonFg else colors.primaryText
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.border)

                // 3. Holiday Mode Timeout
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IronIcon(IronIconType.HOLIDAY, null, size = 18.dp, tint = IronGold)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Holiday Timeout",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.primaryText
                            )
                        }
                        if (holidayActive) {
                            Text(
                                text = "Until ${dateFmt.format(Date(profile.holidayUntilMs))}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = IronGold
                            )
                        }
                    }
                    Text(
                        text = "Going on vacation or travel? Pause streak decay without losing progress.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (holidayActive) {
                            IronSecondaryButton(
                                text = "End Holiday Mode",
                                onClick = { onSetHolidayMode(false, 0) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "end_holiday_button"
                            )
                        } else {
                            listOf(3, 7, 14).forEach { days ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.surfaceSubtle,
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSetHolidayMode(true, days) }
                                        .testTag("holiday_${days}d_button")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${days}d Break",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.primaryText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", fontWeight = FontWeight.Bold, color = colors.accent)
            }
        }
    )
}
