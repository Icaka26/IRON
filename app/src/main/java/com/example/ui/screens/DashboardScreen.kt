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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.net.Uri
import androidx.compose.ui.graphics.Color
import coil.compose.AsyncImage
import com.example.data.BEVERAGE_PRESETS
import com.example.data.BeveragePreset
import com.example.data.DEFAULT_SUPPLEMENTS_LIST
import com.example.data.GoalPhase
import com.example.data.MealItem
import com.example.data.ProgressEntry
import com.example.data.UserProfile
import com.example.data.WorkoutLog
import com.example.data.WorkoutPlan
import com.example.data.effectiveFoodWaterLiters
import com.example.data.formatHeight
import com.example.data.formatHydrationVolume
import com.example.data.formatRemainingFreeze
import com.example.data.formatSmallDrinkVolume
import com.example.data.formatWeight
import com.example.data.formatWeightDelta
import com.example.data.isHolidayActive
import com.example.data.isTodayScheduledRestDay
import com.example.data.kgToDisplayWeight
import com.example.data.weightUnitLabel
import com.example.ui.components.AthleteAvatarBadge
import com.example.ui.components.IronBadge
import com.example.ui.components.IronBmiMeter
import com.example.ui.components.IronCard
import com.example.ui.components.IronIcon
import com.example.ui.components.IronIconType
import com.example.ui.components.IronPrimaryButton
import com.example.ui.components.IronSecondaryButton
import com.example.ui.components.MacroProgressRing
import com.example.ui.components.StreakProtectionDialog
import com.example.ui.components.WeightTrendGraph
import com.example.ui.components.WorkoutActivityHeatmapCard
import com.example.ui.components.ExerciseArtImage
import com.example.ui.theme.IronGold
import com.example.ui.theme.IronMonoFont
import com.example.ui.theme.LocalIronColors
import com.example.ui.theme.MuscleHeatHighOrange
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    profile: UserProfile,
    plans: List<WorkoutPlan>,
    recentLogs: List<WorkoutLog>,
    meals: List<MealItem>,
    progressEntries: List<ProgressEntry>,
    monthlyRank: Int,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleRestDay: (Int) -> Unit,
    onSetHolidayMode: (Boolean, Int) -> Unit,
    onLogBeverage: (name: String, volumeMl: Int, hydrationMl: Int, calories: Int, proteinG: Int, carbsG: Int, fatsG: Int, category: String) -> Unit,
    onToggleSupplement: (String) -> Unit,
    onAddCustomSupplement: (String) -> Unit,
    onOpenExerciseDetail: (exerciseName: String, targetWeightKg: Double, targetSets: Int, targetReps: Int, restSeconds: Int) -> Unit,
    onOpenMyProfile: () -> Unit,
    onNavigateToTrain: () -> Unit,
    onNavigateToNutrition: () -> Unit,
    onNavigateToArena: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onOpenWearables: () -> Unit = {},
    onOpenQuickTimer: () -> Unit,
    onOpenCalendarHistory: () -> Unit = {},
    onOpenAiPrDay: () -> Unit = {},
    onOpenPrMilestones: () -> Unit = {}
) {
    val colors = LocalIronColors.current
    val unitSystem = profile.unitSystem
    val eatenMeals = meals.filter { it.eaten }
    val consumedCalories = eatenMeals.sumOf { it.calories }
    val consumedProtein = eatenMeals.sumOf { it.proteinG }
    val consumedCarbs = eatenMeals.sumOf { it.carbsG }
    val consumedFats = eatenMeals.sumOf { it.fatsG }
    val foodWaterLiters = effectiveFoodWaterLiters(meals)
    val totalHydrationLiters = profile.waterLiters + foodWaterLiters
    val hydrationGoalLiters = 3.5

    val activePlan = plans.firstOrNull()
    val goalPhase = GoalPhase.fromRaw(profile.goalPhase)
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    var showDrinkDialog by remember { mutableStateOf(false) }
    var showAddSupplementDialog by remember { mutableStateOf(false) }
    var showStreakDialog by remember { mutableStateOf(false) }
    val freezeRemaining = remember(profile.streakFreezeUntilMs) { formatRemainingFreeze(profile.streakFreezeUntilMs) }
    val holidayActive = remember(profile.holidayModeEnabled, profile.holidayUntilMs) { isHolidayActive(profile) }
    val todayIsRest = remember(profile.restDaysOfWeek) { isTodayScheduledRestDay(profile.restDaysOfWeek) }
    val allSupplements = remember(profile.customSupplements) {
        (DEFAULT_SUPPLEMENTS_LIST + profile.customSupplements).distinct()
    }
    val recentDrinks = remember(profile.loggedDrinks) { profile.parsedDrinks().take(4) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // SCREEN 08 | CENTRAL APP SHELL HEADER (Crisp Monochrome Editorial Bar)
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_central_header_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onOpenMyProfile)
                                    .padding(end = 8.dp)
                                    .testTag("home_my_profile_button")
                            ) {
                                if (profile.avatarUri.isNotBlank()) {
                                    AsyncImage(
                                        model = Uri.parse(profile.avatarUri),
                                        contentDescription = "My Profile Avatar",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .border(1.dp, colors.border, CircleShape)
                                    )
                                } else {
                                    AthleteAvatarBadge(name = profile.displayName, size = 40.dp)
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (profile.handle.isNotBlank()) "@${profile.handle}" else "IRON",
                                        style = MaterialTheme.typography.labelSmall,
                                        letterSpacing = if (profile.handle.isNotBlank()) 0.4.sp else 2.2.sp,
                                        color = colors.secondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$greeting, ${profile.displayName.substringBefore(" ")}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { onToggleDarkMode(!profile.darkMode) },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("home_dark_mode_toggle")
                                ) {
                                    IronIcon(
                                        type = if (profile.darkMode) IronIconType.SUN else IronIconType.MOON,
                                        contentDescription = if (profile.darkMode) "Switch to Light Mode" else "Switch to Dark Mode",
                                        size = 18.dp,
                                        tint = colors.primaryText
                                    )
                                }
                                IconButton(
                                    onClick = onOpenQuickTimer,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("home_quick_timer_button")
                                ) {
                                    IronIcon(
                                        type = IronIconType.TIMER,
                                        contentDescription = "Open Rest Timer",
                                        size = 18.dp,
                                        tint = colors.primaryText
                                    )
                                }
                                // Top-right Streak Pill (08B — crisp monochrome surface, tap for 52-Week Heatmap & Streak Shield)
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = colors.surfaceSubtle,
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier
                                        .clickable { showStreakDialog = true }
                                        .testTag("home_streak_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IronIcon(
                                            type = when {
                                                freezeRemaining != null -> IronIconType.SNOWFLAKE
                                                holidayActive -> IronIconType.HOLIDAY
                                                else -> IronIconType.STREAK_FLAME
                                            },
                                            contentDescription = "Workout Streak & Training Consistency",
                                            size = 15.dp,
                                            tint = colors.primaryText,
                                            filled = freezeRemaining == null && !holidayActive
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = when {
                                                freezeRemaining != null -> "${profile.streakDays} • Frozen"
                                                holidayActive -> "${profile.streakDays} • Away"
                                                todayIsRest -> "${profile.streakDays} • Rest"
                                                else -> "${profile.streakDays}"
                                            },
                                            fontFamily = IronMonoFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = colors.primaryText
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = colors.border, thickness = 1.dp)

                        // Compact Phase + Independent Utility Quick-Launch Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${goalPhase.title} • ${String.format(Locale.US, "%,d", profile.dailyCalories)} kcal • Rank #$monthlyRank",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.buttonBg,
                                modifier = Modifier
                                    .clickable(onClick = onNavigateToSettings)
                                    .testTag("home_open_utility_hub_button")
                            ) {
                                Text(
                                    text = "Settings & Hub",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.buttonFg,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Quick Branch & Independent Utility Shortcut Strip (08B Streak, 13C PR Milestones, 21B AI PR Day, 22 Profile, 19 Wearables)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HomeUtilityShortcutChip(
                        label = "52-W Heatmap",
                        icon = IronIconType.STREAK_FLAME,
                        onClick = { showStreakDialog = true },
                        testTag = "home_chip_heatmap"
                    )
                    HomeUtilityShortcutChip(
                        label = "PR Milestones",
                        icon = IronIconType.TROPHY,
                        onClick = onOpenPrMilestones,
                        testTag = "home_chip_pr_milestones"
                    )
                    HomeUtilityShortcutChip(
                        label = "AI PR Day",
                        icon = IronIconType.CALENDAR,
                        onClick = onOpenAiPrDay,
                        testTag = "home_chip_ai_pr_day"
                    )
                    HomeUtilityShortcutChip(
                        label = "Profile & Badges",
                        icon = IronIconType.PROFILE,
                        onClick = onOpenMyProfile,
                        testTag = "home_chip_profile"
                    )
                    HomeUtilityShortcutChip(
                        label = "Wearables",
                        icon = IronIconType.HEALTH_SYNC,
                        onClick = onOpenWearables,
                        testTag = "home_chip_wearables"
                    )
                }
            }

            // Recovery Fatigue Banner when sleep < 6.5h
            if (profile.sleepMinutes < 390) {
                item {
                    Surface(
                        color = colors.fatigueBg,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.fatigueBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onNavigateToSettings)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IronIcon(
                                type = IronIconType.SLEEP,
                                contentDescription = "Recovery fatigue indicator",
                                tint = colors.fatigueAmber,
                                size = 20.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Recovery Fatigue Indicator",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.fatigueAmber
                                )
                                Text(
                                    text = "Sleep logged at ${profile.sleepMinutes / 60}h ${profile.sleepMinutes % 60}m. Consider 10% lower volume or longer rest.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.fatigueAmber
                                )
                            }
                        }
                    }
                }
            }

            // Daily Macros Hero Card
            item {
                IronCard(
                    onClick = onNavigateToNutrition,
                    modifier = Modifier.testTag("dashboard_macros_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daily Macros",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.primaryText
                        )
                        IronBadge(text = "${String.format(Locale.US, "%,d", profile.dailyCalories)} kcal")
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        MacroProgressRing(
                            consumedCalories = consumedCalories,
                            targetCalories = profile.dailyCalories,
                            size = 110.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MacroLinearRow("Protein", consumedProtein, profile.proteinTargetG, "g")
                            MacroLinearRow("Carbs", consumedCarbs, profile.carbsTargetG, "g")
                            MacroLinearRow("Fats", consumedFats, profile.fatsTargetG, "g")
                        }
                    }
                }
            }

            // NEW: Hydration & Drinks Card on Home (Water, Monster, Milk, Coffee, Shake + Auto Food Water!)
            item {
                IronCard(modifier = Modifier.testTag("home_hydration_card")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IronIcon(
                                type = IronIconType.WATER_DROP,
                                contentDescription = "Hydration",
                                size = 20.dp,
                                tint = colors.primaryText,
                                filled = true
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Hydration & Drinks",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.primaryText
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.buttonBg,
                            modifier = Modifier
                                .clickable { showDrinkDialog = true }
                                .testTag("home_add_drink_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IronIcon(
                                    type = IronIconType.PLUS,
                                    contentDescription = "Log drink",
                                    size = 13.dp,
                                    tint = colors.buttonFg
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Add Drink",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.buttonFg,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = formatHydrationVolume(totalHydrationLiters, unitSystem),
                            fontFamily = IronMonoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            color = colors.primaryText
                        )
                        Text(
                            text = "Goal ${formatHydrationVolume(hydrationGoalLiters, unitSystem)}",
                            fontFamily = IronMonoFont,
                            fontSize = 12.sp,
                            color = colors.secondaryText
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LinearProgressIndicator(
                        progress = { (totalHydrationLiters / hydrationGoalLiters).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape),
                        color = colors.primaryText,
                        trackColor = colors.border
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Explicit breakdown showing automatic food water contribution
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Drinks: ${formatHydrationVolume(profile.waterLiters, unitSystem)}",
                            fontFamily = IronMonoFont,
                            fontSize = 11.sp,
                            color = colors.secondaryText
                        )
                        Text(
                            text = "From Eaten Meals: +${formatSmallDrinkVolume((foodWaterLiters * 1000).toInt(), unitSystem)}",
                            fontFamily = IronMonoFont,
                            fontSize = 11.sp,
                            color = colors.goldDeep,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 1-Tap Quick Drink Chips (Water, Monster Zero, Monster, Whole Milk, Protein Shake, Coffee)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val quickPresets = listOf(
                            BEVERAGE_PRESETS[0], // Water 250ml
                            BEVERAGE_PRESETS[2], // Monster Zero Ultra
                            BEVERAGE_PRESETS[3], // Monster Energy
                            BEVERAGE_PRESETS[4], // Whole Milk
                            BEVERAGE_PRESETS[6], // Whey Protein Shake
                            BEVERAGE_PRESETS[7]  // Black Coffee
                        )
                        quickPresets.forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceElevated,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier
                                    .clickable {
                                        onLogBeverage(
                                            preset.name,
                                            preset.volumeMl,
                                            preset.hydrationMl,
                                            preset.calories,
                                            preset.proteinG,
                                            preset.carbsG,
                                            preset.fatsG,
                                            preset.category
                                        )
                                    }
                                    .testTag("quick_drink_${preset.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IronIcon(
                                        type = beverageIconType(preset.category),
                                        contentDescription = preset.name,
                                        size = 15.dp,
                                        tint = colors.primaryText
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = preset.name.replace(" Zero Ultra", " Zero").replace("Whey ", ""),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.primaryText,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "+${preset.hydrationMl}ml" + if (preset.calories > 0) " • ${preset.calories}k" else "",
                                            fontFamily = IronMonoFont,
                                            fontSize = 10.sp,
                                            color = colors.secondaryText
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (recentDrinks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = colors.border)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Recent: " + recentDrinks.joinToString(" • ") { "${it.name} (+${it.hydrationMl}ml)" },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // NEW: Daily Supplements Stack right on Home
            item {
                IronCard(modifier = Modifier.testTag("home_supplements_card")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IronIcon(
                                type = IronIconType.CAPSULE,
                                contentDescription = "Supplements",
                                size = 19.dp,
                                tint = colors.primaryText
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Daily Supplements",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.primaryText
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.surfaceElevated,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .clickable { showAddSupplementDialog = true }
                                .testTag("home_add_supplement_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IronIcon(
                                    type = IronIconType.PLUS,
                                    contentDescription = "Add supplement",
                                    size = 13.dp,
                                    tint = colors.primaryText
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add", style = MaterialTheme.typography.labelSmall, color = colors.primaryText)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        allSupplements.forEach { supp ->
                            val checked = supp in profile.supplementsChecked
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (checked) colors.buttonBg else colors.surfaceElevated,
                                border = BorderStroke(1.dp, if (checked) colors.buttonBg else colors.border),
                                modifier = Modifier
                                    .clickable { onToggleSupplement(supp) }
                                    .testTag("home_supp_${supp.lowercase().replace(" ", "_")}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (checked) {
                                        IronIcon(
                                            type = IronIconType.CHECK,
                                            contentDescription = "Taken",
                                            size = 13.dp,
                                            tint = colors.buttonFg
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                    }
                                    Text(
                                        text = supp,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (checked) colors.buttonFg else colors.primaryText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // PR Trophy Milestones & Most Improved Rank Card
            item {
                IronCard(
                    containerColor = colors.surface,
                    borderColor = colors.border,
                    onClick = onOpenPrMilestones,
                    modifier = Modifier.testTag("home_pr_milestones_card")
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
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.primaryText),
                                contentAlignment = Alignment.Center
                            ) {
                                IronIcon(
                                    type = IronIconType.TROPHY,
                                    contentDescription = "PR Trophy Milestones",
                                    tint = colors.surface,
                                    size = 21.dp
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "PR Trophy Milestones • Rank #$monthlyRank",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.primaryText
                                )
                                Text(
                                    text = if (profile.totalLiftUpgradeKg > 0.0) {
                                        "${profile.lifetimeTrophies} Trophies • ${formatWeightDelta(profile.totalLiftUpgradeKg, unitSystem)} gain • ${profile.bestUpgradeExercise}"
                                    } else {
                                        "${profile.lifetimeTrophies} Trophies • Personal records & monochrome badges"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IronIcon(
                            type = IronIconType.ARROW_RIGHT,
                            contentDescription = "Open PR Trophy Milestones",
                            size = 18.dp,
                            tint = colors.primaryText
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = colors.primaryText,
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onOpenPrMilestones)
                                .testTag("home_open_pr_milestones_button")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "View PR Milestones",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.surface
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = colors.surfaceElevated,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onNavigateToArena)
                                .testTag("home_open_arena_leaderboard_button")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Arena Leaderboard",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primaryText
                                )
                            }
                        }
                    }
                }
            }

            // Today's Split Card (Tapping ANY exercise opens the Custom Exercise Detail Window!)
            item {
                IronCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Today's Split",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.primaryText
                            )
                            Text(
                                text = activePlan?.focusDay ?: "Start My Workout, Build Custom, or AI Workout Plan",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                        }
                        Text(
                            text = "All Lifts",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primaryText,
                            modifier = Modifier.clickable(onClick = onNavigateToTrain)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val exercises = activePlan?.parsedExercises().orEmpty()
                    if (exercises.isEmpty()) {
                        Surface(
                            color = colors.surfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "No active workout yet. Build your own custom routine or generate an AI workout plan.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.secondaryText
                                )
                                IronPrimaryButton(
                                    text = "Open Training & Plans",
                                    onClick = onNavigateToTrain,
                                    testTag = "dashboard_generate_split_cta"
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            exercises.take(5).forEach { ex ->
                                val exLogs = recentLogs.filter { it.exerciseName.equals(ex.name, ignoreCase = true) }
                                val latestPeak = exLogs.maxOfOrNull { it.weightKg } ?: ex.targetWeightKg
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.surfaceElevated,
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onOpenExerciseDetail(
                                                ex.name,
                                                latestPeak,
                                                ex.sets,
                                                ex.reps,
                                                ex.restSeconds
                                            )
                                        }
                                        .testTag("home_exercise_row_${ex.name.lowercase().replace(" ", "_")}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ExerciseArtImage(
                                            exerciseName = ex.name,
                                            contentDescription = "${ex.name} demonstration",
                                            cornerRadius = 8.dp,
                                            modifier = Modifier.size(46.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = ex.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.primaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${ex.sets}×${ex.reps} @ ${formatWeight(latestPeak, unitSystem)} • Tap for trend & rank",
                                                fontFamily = IronMonoFont,
                                                fontSize = 11.sp,
                                                color = colors.secondaryText
                                            )
                                        }
                                        IronIcon(
                                            type = IronIconType.ARROW_RIGHT,
                                            contentDescription = "Open exercise details",
                                            size = 16.dp,
                                            tint = colors.secondaryText
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            IronPrimaryButton(
                                text = "Start Active Workout",
                                onClick = onNavigateToTrain,
                                testTag = "dashboard_start_workout_cta"
                            )
                        }
                    }
                }
            }

            // Body Metrics, BMI & Weight Trend Card on Home
            item {
                IronCard(
                    onClick = onNavigateToNutrition,
                    modifier = Modifier.testTag("home_body_trend_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IronIcon(
                                type = IronIconType.BODY_SCALE,
                                contentDescription = "Body weight and BMI",
                                size = 19.dp,
                                tint = colors.primaryText
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Body & BMI",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.primaryText
                            )
                        }
                        Text(
                            text = "${formatWeight(profile.weightKg, unitSystem)} • ${formatHeight(profile.heightCm, unitSystem)}",
                            fontFamily = IronMonoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = colors.primaryText
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    IronBmiMeter(
                        weightKg = profile.weightKg,
                        heightCm = profile.heightCm,
                        compact = true
                    )
                    if (progressEntries.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        WeightTrendGraph(
                            weightsKg = progressEntries.map { it.dateLabel to kgToDisplayWeight(it.weightKg, unitSystem) },
                            unitSuffix = weightUnitLabel(unitSystem),
                            highlightPeakGold = false
                        )
                    }
                }
            }

            // Wearable Telemetry Summary Row (Steps & Sleep)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IronCard(
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToSettings,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        IronIcon(
                            type = IronIconType.STEPS,
                            contentDescription = "Daily steps",
                            size = 18.dp,
                            tint = colors.primaryText
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = String.format(Locale.US, "%,d", profile.dailySteps),
                            fontFamily = IronMonoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = colors.primaryText
                        )
                        Text(
                            text = "Daily Steps",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }

                    IronCard(
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToSettings,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        IronIcon(
                            type = IronIconType.SLEEP,
                            contentDescription = "Sleep logged",
                            size = 18.dp,
                            tint = colors.primaryText
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${profile.sleepMinutes / 60}h ${profile.sleepMinutes % 60}m",
                            fontFamily = IronMonoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = colors.primaryText
                        )
                        Text(
                            text = "Sleep Recovery",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }

    // Add Drink / Custom Beverage Dialog (Water, Monster, Milk, Coffee, Shake, or Custom)
    if (showDrinkDialog) {
        LogDrinkDialog(
            onDismiss = { showDrinkDialog = false },
            onLogBeverage = { name, vol, hyd, kcal, p, c, f, cat ->
                onLogBeverage(name, vol, hyd, kcal, p, c, f, cat)
                showDrinkDialog = false
            }
        )
    }

    // Add Custom Supplement Dialog
    if (showAddSupplementDialog) {
        var newSuppName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSupplementDialog = false },
            containerColor = colors.surface,
            title = {
                Text("Add Supplement", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
            },
            text = {
                OutlinedTextField(
                    value = newSuppName,
                    onValueChange = { newSuppName = it.take(40) },
                    label = { Text("Supplement Name") },
                    placeholder = { Text("e.g. L-Citrulline 6g, Zinc, Pre-Workout") },
                    singleLine = true,
                    colors = ironTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newSuppName.isNotBlank()) {
                            onAddCustomSupplement(newSuppName)
                            showAddSupplementDialog = false
                        }
                    }
                ) {
                    Text("Add to Stack", color = colors.primaryText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddSupplementDialog = false }) {
                    Text("Cancel", color = colors.secondaryText)
                }
            }
        )
    }

    if (showStreakDialog) {
        StreakProtectionDialog(
            profile = profile,
            workoutLogs = recentLogs,
            onToggleRestDay = onToggleRestDay,
            onSetHolidayMode = onSetHolidayMode,
            onOpenCalendarHistory = onOpenCalendarHistory,
            onDismiss = { showStreakDialog = false }
        )
    }
}

fun beverageIconType(category: String): IronIconType = when (category.uppercase(Locale.US)) {
    "ENERGY" -> IronIconType.ENERGY_CAN
    "MILK" -> IronIconType.MILK_BOTTLE
    "COFFEE" -> IronIconType.COFFEE_CUP
    "SHAKE" -> IronIconType.SHAKER_CUP
    else -> IronIconType.WATER_DROP
}

@Composable
fun LogDrinkDialog(
    onDismiss: () -> Unit,
    onLogBeverage: (name: String, volumeMl: Int, hydrationMl: Int, calories: Int, proteinG: Int, carbsG: Int, fatsG: Int, category: String) -> Unit
) {
    val colors = LocalIronColors.current
    var showCustomForm by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }
    var customVol by remember { mutableStateOf("350") }
    var customHydration by remember { mutableStateOf("300") }
    var customKcal by remember { mutableStateOf("0") }
    var customProtein by remember { mutableStateOf("0") }
    var customCarbs by remember { mutableStateOf("0") }
    var customFats by remember { mutableStateOf("0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (showCustomForm) "Custom Drink" else "Log Drink & Hydration",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.primaryText
                )
                TextButton(onClick = { showCustomForm = !showCustomForm }) {
                    Text(
                        text = if (showCustomForm) "Presets" else "+ Custom",
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        text = {
            if (!showCustomForm) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Beverages auto-sync hydration to Home and add calories/macros to Daily Macros.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                    BEVERAGE_PRESETS.forEach { preset: BeveragePreset ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surfaceElevated,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onLogBeverage(
                                        preset.name,
                                        preset.volumeMl,
                                        preset.hydrationMl,
                                        preset.calories,
                                        preset.proteinG,
                                        preset.carbsG,
                                        preset.fatsG,
                                        preset.category
                                    )
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    IronIcon(
                                        type = beverageIconType(preset.category),
                                        contentDescription = preset.name,
                                        size = 18.dp,
                                        tint = colors.primaryText
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "${preset.name} (${preset.volumeMl}ml)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.primaryText
                                        )
                                        Text(
                                            text = if (preset.calories > 0) {
                                                "+${preset.hydrationMl}ml water • ${preset.calories} kcal • ${preset.proteinG}P ${preset.carbsG}C ${preset.fatsG}F"
                                            } else {
                                                "+${preset.hydrationMl}ml pure hydration"
                                            },
                                            fontFamily = IronMonoFont,
                                            fontSize = 11.sp,
                                            color = colors.secondaryText
                                        )
                                    }
                                }
                                IronIcon(
                                    type = IronIconType.PLUS,
                                    contentDescription = "Add",
                                    size = 16.dp,
                                    tint = colors.primaryText
                                )
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it.take(40) },
                        label = { Text("Drink Name") },
                        placeholder = { Text("e.g. Chocolate Milk, Red Bull, Oat Latte") },
                        singleLine = true,
                        colors = ironTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customVol,
                            onValueChange = { customVol = it.filter(Char::isDigit).take(4) },
                            label = { Text("Size (ml)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = ironTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = customHydration,
                            onValueChange = { customHydration = it.filter(Char::isDigit).take(4) },
                            label = { Text("Water (ml)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = ironTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customKcal,
                            onValueChange = { customKcal = it.filter(Char::isDigit).take(4) },
                            label = { Text("kcal") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = ironTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = customProtein,
                            onValueChange = { customProtein = it.filter(Char::isDigit).take(3) },
                            label = { Text("P (g)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = ironTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customCarbs,
                            onValueChange = { customCarbs = it.filter(Char::isDigit).take(3) },
                            label = { Text("C (g)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = ironTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = customFats,
                            onValueChange = { customFats = it.filter(Char::isDigit).take(3) },
                            label = { Text("F (g)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = ironTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (showCustomForm) {
                TextButton(
                    onClick = {
                        if (customName.isNotBlank()) {
                            onLogBeverage(
                                customName.trim(),
                                customVol.toIntOrNull() ?: 350,
                                customHydration.toIntOrNull() ?: 300,
                                customKcal.toIntOrNull() ?: 0,
                                customProtein.toIntOrNull() ?: 0,
                                customCarbs.toIntOrNull() ?: 0,
                                customFats.toIntOrNull() ?: 0,
                                "WATER"
                            )
                        }
                    }
                ) {
                    Text("Log Drink", color = colors.primaryText, fontWeight = FontWeight.Bold)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Close", color = colors.primaryText, fontWeight = FontWeight.Bold)
                }
            }
        }
    )
}

@Composable
private fun MacroLinearRow(
    label: String,
    current: Int,
    target: Int,
    unit: String
) {
    val colors = LocalIronColors.current
    val progress = if (target > 0) (current.toFloat() / target.toFloat()).coerceIn(0f, 1f) else 0f
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.secondaryText
            )
            Text(
                text = "$current / $target$unit",
                fontFamily = IronMonoFont,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.primaryText
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = colors.primaryText,
            trackColor = colors.border
        )
    }
}

@Composable
private fun HomeUtilityShortcutChip(
    label: String,
    icon: IronIconType,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalIronColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IronIcon(
                type = icon,
                contentDescription = label,
                size = 15.dp,
                tint = colors.accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.primaryText
            )
        }
    }
}

