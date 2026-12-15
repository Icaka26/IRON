package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import android.content.Context
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.text.TextStyle
import com.example.data.AthleteProfile
import com.example.data.EXERCISE_CATALOG
import com.example.data.ExercisePrescription
import com.example.data.PrMilestoneCelebration
import com.example.data.PrType
import com.example.data.SetTypeTag
import com.example.data.UNIT_EU_METRIC
import com.example.data.WorkoutLog
import com.example.data.WorkoutPlan
import com.example.data.calculatePlatesPerSide
import com.example.data.displayWeightToKg
import com.example.data.estimateOneRepMaxKg
import com.example.data.evaluateSetPr
import com.example.data.formatWeight
import com.example.data.formatWeightDelta
import com.example.data.kgToDisplayWeight
import com.example.data.normalizeExerciseKey
import com.example.data.weightUnitHeader
import com.example.data.weightUnitLabel
import com.example.ui.components.AnatomicalMuscleMapCard
import com.example.ui.components.AthleteAvatarBadge
import com.example.ui.components.IronAnvilEmblem
import com.example.ui.components.IronBadge
import com.example.ui.components.IronCard
import com.example.ui.components.IronGoldTrophyArtwork
import com.example.ui.components.IronIcon
import com.example.ui.components.IronIconType
import com.example.ui.components.IronPrimaryButton
import com.example.ui.components.IronRotaryTimerDial
import com.example.ui.components.IronSecondaryButton
import com.example.ui.components.IronSegmentedControl
import com.example.ui.components.WeightTrendGraph
import com.example.ui.components.ExerciseArtImage
import com.example.ui.components.exerciseDrawableFor
import com.example.ui.components.exerciseTargetMusclesFor
import com.example.ui.components.musclesForExercise
import com.example.ui.components.musclesForPlan
import com.example.ui.components.musclesForWeeklyLogs
import com.example.ui.theme.IronBronze
import com.example.ui.theme.IronGold
import com.example.ui.theme.IronJetBlack
import com.example.ui.theme.IronMonoFont
import com.example.ui.theme.IronSilver
import com.example.ui.theme.IronWhite
import com.example.ui.theme.LocalIronColors
import com.example.ui.theme.MuscleHeatHighOrange
import com.example.viewmodel.ActiveWorkoutSessionState
import com.example.viewmodel.AiTaskState
import com.example.viewmodel.FormGuideState
import com.example.viewmodel.RestTimerState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SPLIT_OPTIONS = listOf(
    "Push / Pull / Legs",
    "Upper / Lower",
    "Arnold Split",
    "Full Body Strength"
)

private val FOCUS_DAY_OPTIONS = listOf(
    "Push Day (Chest & Triceps)",
    "Pull Day (Back & Biceps)",
    "Leg Day (Quads, Hamstrings & Glutes)",
    "Upper Power (Strength Focus)",
    "Chest & Back (Arnold Day 1)"
)

private val REST_TIMER_PRESETS = listOf(
    60 to "1:00",
    90 to "1:30",
    105 to "1:45",
    120 to "2:00",
    150 to "2:30",
    180 to "3:00"
)

/**
 * Science-based automatic rest time (NSCA / Schoenfeld hypertrophy & strength protocols).
 * Returns (recommendedSeconds, conciseScienceExplanation).
 */
fun calculateScienceRest(
    exerciseName: String,
    reps: Int,
    setType: SetTypeTag = SetTypeTag.NORMAL
): Pair<Int, String> {
    if (setType == SetTypeTag.WARMUP) return 60 to "Warm-up • ATP & CNS priming"
    if (setType == SetTypeTag.DROP) return 45 to "Drop set • metabolic density"
    if (setType == SetTypeTag.SUPERSET) return 30 to "Superset • quick swap to paired lift"

    val n = exerciseName.lowercase(Locale.US)
    val isCompound = listOf(
        "bench", "squat", "deadlift", "row", "press", "pull-up", "pullup", "chin-up",
        "pulldown", "dip", "rdl", "romanian", "lunge", "hip thrust", "leg press",
        "hack", "t-bar", "overhead", "ohp", "military", "clean", "snatch"
    ).any { it in n }

    val (baseSec, baseReason) = when {
        isCompound && reps <= 5 -> 180 to "Heavy compound • CNS & ATP recovery"
        isCompound && reps <= 10 -> 120 to "Compound hypertrophy • mechanical load"
        isCompound -> 90 to "High-rep compound • volume recovery"
        reps <= 8 -> 90 to "Heavy isolation • tension recovery"
        else -> 60 to "Isolation hypertrophy • metabolic pump"
    }

    return if (setType == SetTypeTag.FAILURE) {
        (baseSec + 30).coerceAtMost(240) to "$baseReason + Failure buffer"
    } else {
        baseSec to baseReason
    }
}

fun formatRestShort(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return String.format(Locale.US, "%d:%02d", m, s)
}

fun formatStopwatchHms(totalSeconds: Int): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}

fun formatStopwatchMmSs(totalSeconds: Int): String {
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrainingScreen(
    plans: List<WorkoutPlan>,
    logs: List<WorkoutLog>,
    unitSystem: String = UNIT_EU_METRIC,
    aiState: AiTaskState,
    restTimer: RestTimerState,
    workoutSession: ActiveWorkoutSessionState,
    exerciseRestPrefs: Map<String, Int>,
    onStartWorkoutSession: (planTitle: String) -> Unit,
    onFinishWorkoutSession: () -> Unit,
    onGenerateSplit: (splitType: String, daysPerWeek: Int, focusDay: String) -> Unit,
    onSaveCustomWorkout: (title: String, focusDay: String, daysPerWeek: Int, exercises: List<ExercisePrescription>) -> Unit,
    onSavePlanExerciseOrder: (plan: WorkoutPlan, reorderedExercises: List<ExercisePrescription>) -> Unit,
    onLogSet: (exerciseName: String, weightKg: Double, reps: Int, setNum: Int, totalSets: Int, restSec: Int, setType: String) -> Unit,
    onPublishSplit: (WorkoutPlan) -> Unit,
    onOpenExerciseDetail: (
        exerciseName: String,
        targetWeightKg: Double,
        targetSets: Int,
        targetReps: Int,
        restSeconds: Int,
        startInActiveLogMode: Boolean
    ) -> Unit,
    onOpenExerciseLibrary: (replacingName: String?) -> Unit = {},
    onOpenCalendarHistory: () -> Unit = {},
    onOpenLockScreen: () -> Unit = {},
    streakDays: Int = 1,
    streakFrozen: Boolean = false,
    onOpenStreakModal: () -> Unit = {},
    onOpenTimer: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalIronColors.current
    val wUnit = weightUnitLabel(unitSystem)
    val uiPrefs = remember(context) {
        context.applicationContext.getSharedPreferences("iron_ui_prefs", Context.MODE_PRIVATE)
    }
    var skipReorderPrompt by remember(uiPrefs) {
        mutableStateOf(uiPrefs.getBoolean("skip_reorder_save_prompt", false))
    }

    // Tab Order: 0 = My Workout (first), 1 = Custom (second), 2 = AI Plan (last)
    var subTab by remember { mutableIntStateOf(0) }

    // AI Plan Builder state
    var selectedSplit by remember { mutableStateOf(SPLIT_OPTIONS.first()) }
    var daysPerWeek by remember { mutableIntStateOf(4) }
    var selectedFocus by remember { mutableStateOf(FOCUS_DAY_OPTIONS.first()) }

    // Custom Workout Builder state
    var customTitle by remember { mutableStateOf("My Hypertrophy Push") }
    var customFocus by remember { mutableStateOf("Chest, Shoulders & Triceps") }
    var customDays by remember { mutableIntStateOf(4) }
    var catalogQuery by remember { mutableStateOf("") }
    var customExName by remember { mutableStateOf("") }
    var customExSets by remember { mutableStateOf("4") }
    var customExReps by remember { mutableStateOf("8") }
    var customExWeight by remember { mutableStateOf("80") }
    var customExRestSec by remember { mutableIntStateOf(90) }
    val customExercises = remember {
        mutableStateListOf(
            ExercisePrescription("Barbell Bench Press", 4, 8, 80.0, 120, "Control descent, drive explosively"),
            ExercisePrescription("Incline Dumbbell Press", 4, 10, 30.0, 90, "30-degree incline stretch"),
            ExercisePrescription("Dumbbell Lateral Raise", 4, 15, 12.0, 90, "Lead with elbows")
        )
    }

    val activePlan = plans.firstOrNull()
    val exercises = remember(activePlan) { activePlan?.parsedExercises().orEmpty() }

    // Reorderable working copy of active plan exercises (switchable anytime before or during workout)
    val workingExercises = remember { mutableStateListOf<ExercisePrescription>() }
    LaunchedEffect(activePlan?.id, exercises) {
        workingExercises.clear()
        workingExercises.addAll(exercises)
    }
    val isOrderModified = exercises.size == workingExercises.size &&
        workingExercises.map { it.name } != exercises.map { it.name }

    var showSaveOrderDialog by remember { mutableStateOf(false) }
    var pendingAfterOrderAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun resetWorkingOrderToSaved() {
        workingExercises.clear()
        workingExercises.addAll(exercises)
    }

    fun moveWorkingExercise(fromIdx: Int, toIdx: Int) {
        if (fromIdx !in workingExercises.indices || toIdx !in workingExercises.indices || fromIdx == toIdx) return
        val item = workingExercises.removeAt(fromIdx)
        workingExercises.add(toIdx, item)
    }

    fun handleActionWithUnsavedOrderCheck(actionAfter: () -> Unit) {
        if (!isOrderModified) {
            actionAfter()
            return
        }
        val skipNow = uiPrefs.getBoolean("skip_reorder_save_prompt", false)
        skipReorderPrompt = skipNow
        if (skipNow) {
            // User opted out of prompt: automatically reset unsaved temporary swaps
            resetWorkingOrderToSaved()
            actionAfter()
        } else {
            pendingAfterOrderAction = actionAfter
            showSaveOrderDialog = true
        }
    }

    // Manual quick-add set logger state
    var customExerciseInput by remember { mutableStateOf("Barbell Bench Press") }
    var customWeightInput by remember { mutableStateOf("95.0") }
    var customRepsInput by remember { mutableStateOf("8") }
    var quickRestSeconds by remember { mutableIntStateOf(90) }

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
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Training", style = MaterialTheme.typography.headlineLarge, color = colors.primaryText)
                            Text(
                                text = activePlan?.focusDay ?: "My workout, custom builder & AI plans",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.accentTint,
                                border = BorderStroke(1.dp, colors.accentBorder),
                                modifier = Modifier
                                    .clickable(onClick = onOpenCalendarHistory)
                                    .testTag("training_open_history_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IronIcon(
                                        type = IronIconType.TREND_UP,
                                        contentDescription = "Calendar History & AI PR Day",
                                        tint = colors.accent,
                                        size = 15.dp
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "History",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.accent
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (restTimer.active) colors.buttonBg else colors.surfaceElevated,
                                border = BorderStroke(1.dp, if (restTimer.active) colors.buttonBg else colors.border),
                                modifier = Modifier
                                    .clickable(onClick = onOpenTimer)
                                    .testTag("training_open_timer_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IronIcon(
                                        type = IronIconType.TIMER,
                                        contentDescription = "Rest Timer",
                                        tint = if (restTimer.active) colors.buttonFg else colors.primaryText,
                                        size = 16.dp
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (restTimer.active) {
                                            String.format(Locale.US, "%02d:%02d", restTimer.remainingSeconds / 60, restTimer.remainingSeconds % 60)
                                        } else "Timer",
                                        fontFamily = IronMonoFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (restTimer.active) colors.buttonFg else colors.primaryText
                                    )
                                }
                            }
                        }
                    }

                    // Workout Day Streak Strip (Crisp Monochrome Momentum Bar)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenStreakModal)
                            .testTag("training_workout_day_fire_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                IronIcon(
                                    type = if (streakFrozen) IronIconType.SNOWFLAKE else IronIconType.STREAK_FLAME,
                                    contentDescription = "Workout Day Streak",
                                    size = 18.dp,
                                    tint = colors.primaryText,
                                    filled = !streakFrozen
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (workoutSession.active) {
                                        "Workout Day Live • Day $streakDays Fire Streak"
                                    } else if (streakFrozen) {
                                        "Day $streakDays Streak Frozen (16h Shield Active)"
                                    } else {
                                        "Workout Day • Day $streakDays Fire Streak"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "Consistency >",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (streakFrozen) Color(0xFF0284C7) else MuscleHeatHighOrange
                            )
                        }
                    }
                }
            }

            item {
                IronSegmentedControl(
                    options = listOf("My Workout", "Custom", "AI Plan"),
                    selectedIndex = subTab,
                    onSelect = { targetTab ->
                        if (subTab == 0 && targetTab != 0 && isOrderModified) {
                            handleActionWithUnsavedOrderCheck { subTab = targetTab }
                        } else {
                            subTab = targetTab
                        }
                    }
                )
            }

            when (subTab) {
                2 -> {
                    // --- TAB 2: AI WORKOUT PLAN GENERATOR (LAST) ---
                    item {
                        IronCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IronIcon(
                                    type = IronIconType.AI_SPARK,
                                    contentDescription = "IRON AI",
                                    tint = IronGold,
                                    size = 20.dp,
                                    filled = true
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("AI Workout Plan Generator", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Choose a training split to generate an AI workout plan with exercises, sets, reps, and target weights.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                            Spacer(modifier = Modifier.height(14.dp))

                            Text("Training Split", style = MaterialTheme.typography.labelLarge, color = colors.primaryText)
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SPLIT_OPTIONS.forEach { split ->
                                    val selected = split == selectedSplit
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) colors.buttonBg else colors.surfaceElevated,
                                        border = BorderStroke(1.dp, if (selected) colors.buttonBg else colors.border),
                                        modifier = Modifier.clickable { selectedSplit = split }
                                    ) {
                                        Text(
                                            text = split,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) colors.buttonFg else colors.primaryText,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Days Per Week: $daysPerWeek", style = MaterialTheme.typography.labelLarge, color = colors.primaryText)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(3, 4, 5, 6).forEach { d ->
                                    val selected = d == daysPerWeek
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) colors.buttonBg else colors.surfaceElevated,
                                        border = BorderStroke(1.dp, if (selected) colors.buttonBg else colors.border),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { daysPerWeek = d }
                                    ) {
                                        Text(
                                            text = "${d}d",
                                            fontFamily = IronMonoFont,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            color = if (selected) colors.buttonFg else colors.primaryText,
                                            modifier = Modifier.padding(vertical = 10.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Session Focus", style = MaterialTheme.typography.labelLarge, color = colors.primaryText)
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                FOCUS_DAY_OPTIONS.forEach { focus ->
                                    val selected = focus == selectedFocus
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) colors.surfaceElevated else colors.surface,
                                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) colors.primaryText else colors.border),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedFocus = focus }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(focus, style = MaterialTheme.typography.bodyMedium, color = colors.primaryText)
                                            if (selected) {
                                                IronIcon(IronIconType.CHECK, "Selected", size = 16.dp, tint = colors.primaryText)
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            if (aiState is AiTaskState.Error) {
                                Surface(
                                    color = colors.allergyBg,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, colors.allergyBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = aiState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.allergyRed,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                            }

                            IronPrimaryButton(
                                text = if (aiState is AiTaskState.Loading) aiState.label else "Generate AI Workout Plan",
                                loading = aiState is AiTaskState.Loading,
                                testTag = "generate_ai_split_button",
                                onClick = { onGenerateSplit(selectedSplit, daysPerWeek, selectedFocus) }
                            )
                        }
                    }

                    if (activePlan != null) {
                        item {
                            IronCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(activePlan.focusDay, style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                                        Text(
                                            text = "${activePlan.splitType} • ${activePlan.daysPerWeek} days/week • Tap any lift for form & rank",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.secondaryText
                                        )
                                    }
                                    IronBadge(text = "Active")
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                exercises.forEach { ex ->
                                    val savedRest = exerciseRestPrefs[normalizeExerciseKey(ex.name)] ?: ex.restSeconds
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = colors.surfaceElevated,
                                        border = BorderStroke(1.dp, colors.border),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .clickable {
                                                // Viewing plan BEFORE starting workout -> Screen 10C (Progress & Ranks)
                                                onOpenExerciseDetail(ex.name, ex.targetWeightKg, ex.sets, ex.reps, savedRest, false)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            ExerciseArtImage(
                                                exerciseName = ex.name,
                                                contentDescription = "${ex.name} diagram",
                                                modifier = Modifier.size(52.dp),
                                                cornerRadius = 8.dp
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(ex.name, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                                                Text(
                                                    text = "${ex.sets}×${ex.reps} @ ${formatWeight(ex.targetWeightKg, unitSystem)} • Rest ${formatRestShort(savedRest)}",
                                                    fontFamily = IronMonoFont,
                                                    fontSize = 11.sp,
                                                    color = colors.secondaryText
                                                )
                                                if (ex.progressionNote.isNotBlank()) {
                                                    Text(
                                                        text = ex.progressionNote,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = colors.subtleText,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            IronIcon(IronIconType.ARROW_RIGHT, "Open progress and ranks", size = 16.dp, tint = colors.secondaryText)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    IronPrimaryButton(
                                        text = if (workoutSession.active) "Open My Workout" else "Start Workout",
                                        onClick = {
                                            onStartWorkoutSession(activePlan.focusDay.ifBlank { activePlan.title })
                                            subTab = 0
                                        },
                                        modifier = Modifier.weight(1f),
                                        testTag = "start_workout_button"
                                    )
                                    IronSecondaryButton(
                                        text = "Share Split",
                                        onClick = { onPublishSplit(activePlan) },
                                        modifier = Modifier.weight(1f),
                                        testTag = "publish_split_button"
                                    )
                                }
                            }
                        }
                        if (exercises.isNotEmpty()) {
                            item {
                                AnatomicalMuscleMapCard(
                                    activation = remember(exercises) { musclesForPlan(exercises) },
                                    title = "Plan Muscle Map",
                                    subtitle = activePlan.focusDay
                                )
                            }
                        }
                    }
                }

                1 -> {
                    // --- TAB 1: CUSTOM WORKOUT BUILDER ---
                    item {
                        IronCard {
                            Text("Custom Workout Builder", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                            Text(
                                text = "Pick illustrated lifts from the library or type your own exercises, sets, weight, and rest timer.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = customTitle,
                                onValueChange = { customTitle = it.take(50) },
                                label = { Text("Workout Name") },
                                singleLine = true,
                                colors = ironTextFieldColors(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = customFocus,
                                    onValueChange = { customFocus = it.take(50) },
                                    label = { Text("Focus Day") },
                                    singleLine = true,
                                    colors = ironTextFieldColors(),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1.6f)
                                )
                                OutlinedTextField(
                                    value = customDays.toString(),
                                    onValueChange = { customDays = (it.filter(Char::isDigit).toIntOrNull() ?: 4).coerceIn(1, 7) },
                                    label = { Text("Days/Wk") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = ironTextFieldColors(),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(0.7f)
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Selected Exercises (${customExercises.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.primaryText
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            if (customExercises.isEmpty()) {
                                Text(
                                    text = "Tap any exercise from the visual library below or add a custom exercise.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    customExercises.forEachIndexed { idx, ex ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = colors.surfaceElevated,
                                            border = BorderStroke(1.dp, colors.border),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                ExerciseArtImage(
                                                    exerciseName = ex.name,
                                                    contentDescription = ex.name,
                                                    cornerRadius = 8.dp,
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clickable {
                                                            onOpenExerciseDetail(ex.name, ex.targetWeightKg, ex.sets, ex.reps, ex.restSeconds, false)
                                                        }
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(ex.name, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                                                    Text(
                                                        text = "${ex.sets}×${ex.reps} @ ${formatWeight(ex.targetWeightKg, unitSystem)} • Rest ${formatRestShort(ex.restSeconds)}",
                                                        fontFamily = IronMonoFont,
                                                        fontSize = 11.sp,
                                                        color = colors.secondaryText
                                                    )
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(
                                                        onClick = {
                                                            if (idx > 0) {
                                                                val moved = customExercises.removeAt(idx)
                                                                customExercises.add(idx - 1, moved)
                                                            }
                                                        },
                                                        enabled = idx > 0,
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        IronIcon(
                                                            IronIconType.CHEVRON_UP,
                                                            "Move up",
                                                            size = 15.dp,
                                                            tint = if (idx > 0) colors.primaryText else colors.border
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            if (idx < customExercises.lastIndex) {
                                                                val moved = customExercises.removeAt(idx)
                                                                customExercises.add(idx + 1, moved)
                                                            }
                                                        },
                                                        enabled = idx < customExercises.lastIndex,
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        IronIcon(
                                                            IronIconType.CHEVRON_DOWN,
                                                            "Move down",
                                                            size = 15.dp,
                                                            tint = if (idx < customExercises.lastIndex) colors.primaryText else colors.border
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { customExercises.removeAt(idx) },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        IronIcon(IronIconType.TRASH, "Remove exercise", size = 15.dp, tint = colors.secondaryText)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            IronPrimaryButton(
                                text = "Save Custom Workout & Start",
                                testTag = "save_custom_workout_button",
                                onClick = {
                                    onSaveCustomWorkout(customTitle, customFocus, customDays, customExercises.toList())
                                    onStartWorkoutSession(customFocus.ifBlank { customTitle })
                                    subTab = 0
                                }
                            )
                        }
                    }

                    // Live Anatomical Muscle Map for the Custom Workout being built
                    if (customExercises.isNotEmpty()) {
                        item {
                            AnatomicalMuscleMapCard(
                                activation = musclesForPlan(customExercises.toList()),
                                title = "Custom Plan Muscle Map",
                                subtitle = "Updates live as you add or remove lifts"
                            )
                        }
                    }

                    // Add Custom Exercise manually
                    item {
                        IronCard {
                            Text("Add Custom Exercise", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = customExName,
                                onValueChange = { customExName = it.take(50) },
                                label = { Text("Exercise Name") },
                                placeholder = { Text("e.g. Pendlay Row, Hack Squat") },
                                singleLine = true,
                                colors = ironTextFieldColors(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = customExSets,
                                    onValueChange = { customExSets = it.filter(Char::isDigit).take(2) },
                                    label = { Text("Sets") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = ironTextFieldColors(),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = customExReps,
                                    onValueChange = { customExReps = it.filter(Char::isDigit).take(2) },
                                    label = { Text("Reps") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = ironTextFieldColors(),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = customExWeight,
                                    onValueChange = { customExWeight = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                                    label = { Text(wUnit) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    colors = ironTextFieldColors(),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Rest Timer Between Sets", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                            Spacer(modifier = Modifier.height(6.dp))
                            RestPresetSelectorRow(
                                selectedSeconds = customExRestSec,
                                onSelect = { customExRestSec = it }
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            IronSecondaryButton(
                                text = "+ Add to Custom Workout",
                                onClick = {
                                    if (customExName.isNotBlank()) {
                                        val entered = customExWeight.toDoubleOrNull() ?: kgToDisplayWeight(60.0, unitSystem)
                                        customExercises.add(
                                            ExercisePrescription(
                                                name = customExName.trim(),
                                                sets = (customExSets.toIntOrNull() ?: 4).coerceIn(1, 12),
                                                reps = (customExReps.toIntOrNull() ?: 8).coerceIn(1, 50),
                                                targetWeightKg = displayWeightToKg(entered, unitSystem).coerceIn(0.0, 500.0),
                                                restSeconds = customExRestSec,
                                                progressionNote = "Custom lift target"
                                            )
                                        )
                                        customExName = ""
                                    }
                                }
                            )
                        }
                    }

                    // Illustrated Exercise Catalog Picker
                    item {
                        IronCard {
                            Text("Visual Exercise Library", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                            Text(
                                text = "Tap + to add to your custom workout, or tap the image to inspect form & leaderboard.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = catalogQuery,
                                onValueChange = { catalogQuery = it.take(40) },
                                placeholder = { Text("Search Bench, Squat, Pull-Ups, Curl...") },
                                leadingIcon = {
                                    IronIcon(IronIconType.SEARCH, "Search", size = 18.dp, tint = colors.secondaryText)
                                },
                                singleLine = true,
                                colors = ironTextFieldColors(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            val filtered = EXERCISE_CATALOG.filter {
                                catalogQuery.isBlank() ||
                                    it.name.contains(catalogQuery, ignoreCase = true) ||
                                    it.muscleGroup.contains(catalogQuery, ignoreCase = true)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                filtered.take(10).forEach { item ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.surfaceElevated,
                                        border = BorderStroke(1.dp, colors.border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            ExerciseArtImage(
                                                exerciseName = item.name,
                                                contentDescription = item.name,
                                                cornerRadius = 8.dp,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clickable {
                                                        onOpenExerciseDetail(
                                                            item.name,
                                                            item.defaultWeightKg,
                                                            item.defaultSets,
                                                            item.defaultReps,
                                                            item.defaultRestSeconds,
                                                            false
                                                        )
                                                    }
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable {
                                                        onOpenExerciseDetail(
                                                            item.name,
                                                            item.defaultWeightKg,
                                                            item.defaultSets,
                                                            item.defaultReps,
                                                            item.defaultRestSeconds,
                                                            false
                                                        )
                                                    }
                                            ) {
                                                Text(item.name, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                                                Text(
                                                    text = "${item.muscleGroup} • ${item.defaultSets}×${item.defaultReps} • ${formatRestShort(item.defaultRestSeconds)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.secondaryText
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = colors.buttonBg,
                                                modifier = Modifier.clickable {
                                                    customExercises.add(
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
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    IronIcon(IronIconType.PLUS, "Add ${item.name}", size = 15.dp, tint = colors.buttonFg)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    // --- TAB 0: MY WORKOUT (FIRST — ACTIVE LOG / PLAN PREVIEW + ANYTIME REORDER) ---
                    item {
                        IronCard(
                            containerColor = if (workoutSession.active) colors.surface else colors.surfaceElevated,
                            borderColor = if (workoutSession.active) colors.primaryText else colors.border
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = if (workoutSession.active) "My Workout" else (activePlan?.focusDay?.ifBlank { "My Workout" } ?: "My Workout"),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colors.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (workoutSession.active) {
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = colors.buttonBg
                                        ) {
                                            Text(
                                                text = formatStopwatchHms(workoutSession.elapsedSeconds),
                                                fontFamily = IronMonoFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = colors.buttonFg,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                                if (workoutSession.active) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.surface,
                                        border = BorderStroke(1.dp, colors.border),
                                        modifier = Modifier
                                            .clickable {
                                                handleActionWithUnsavedOrderCheck {
                                                    onFinishWorkoutSession()
                                                }
                                            }
                                            .testTag("finish_workout_button")
                                    ) {
                                        Text(
                                            text = "Finish",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.primaryText,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                        )
                                    }
                                } else {
                                    IronBadge(text = "Ready")
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (workoutSession.active) {
                                    "Tap any exercise to log sets, or use ↑ ↓ arrows anytime to switch exercise order."
                                } else if (workingExercises.isNotEmpty()) {
                                    "Tap any exercise to inspect Strength Growth, 1RM & Leaderboard, or use ↑ ↓ arrows to reorder before starting."
                                } else {
                                    "No workout loaded yet. Build a Custom workout or generate an AI Workout Plan."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            if (workingExercises.isEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IronPrimaryButton(
                                        text = "Build Custom",
                                        onClick = { subTab = 1 },
                                        modifier = Modifier.weight(1f),
                                        testTag = "my_workout_open_custom_button"
                                    )
                                    IronSecondaryButton(
                                        text = "AI Workout Plan",
                                        onClick = { subTab = 2 },
                                        modifier = Modifier.weight(1f),
                                        testTag = "my_workout_open_ai_plan_button"
                                    )
                                }
                            } else if (workoutSession.active) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IronSecondaryButton(
                                        text = "+ Library / Add",
                                        onClick = { onOpenExerciseLibrary(null) },
                                        modifier = Modifier.weight(1f),
                                        testTag = "active_add_exercise_library_button"
                                    )
                                    IronSecondaryButton(
                                        text = "Lock Screen",
                                        onClick = onOpenLockScreen,
                                        modifier = Modifier.weight(1f),
                                        testTag = "active_lock_screen_button"
                                    )
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IronPrimaryButton(
                                        text = "Start Workout",
                                        testTag = "active_log_start_workout_button",
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            onStartWorkoutSession(activePlan?.focusDay ?: "IRON Training Session")
                                        }
                                    )
                                    IronSecondaryButton(
                                        text = "+ Add",
                                        onClick = { onOpenExerciseLibrary(null) },
                                        modifier = Modifier.width(86.dp),
                                        testTag = "my_workout_add_library_button"
                                    )
                                    if (activePlan != null) {
                                        IronSecondaryButton(
                                            text = "Share",
                                            onClick = { onPublishSplit(activePlan) },
                                            modifier = Modifier.width(82.dp),
                                            testTag = "my_workout_share_button"
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (workingExercises.isNotEmpty() || logs.isNotEmpty()) {
                        item {
                            var showWeeklyScienceMap by remember(logs.isNotEmpty()) { mutableStateOf(logs.isNotEmpty()) }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(true to "7-Day Science Volume", false to "Today's Split").forEach { (weekly, label) ->
                                        val selected = showWeeklyScienceMap == weekly
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) colors.buttonBg else colors.surface,
                                            border = BorderStroke(1.dp, if (selected) colors.buttonBg else colors.border),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { showWeeklyScienceMap = weekly }
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) colors.buttonFg else colors.secondaryText,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                                val mapActivation = remember(showWeeklyScienceMap, logs, workingExercises.toList()) {
                                    if (showWeeklyScienceMap) {
                                        musclesForWeeklyLogs(logs, workingExercises.toList())
                                    } else {
                                        musclesForPlan(workingExercises.toList())
                                    }
                                }
                                AnatomicalMuscleMapCard(
                                    activation = mapActivation,
                                    title = if (showWeeklyScienceMap) "Science Muscle Volume (7 Days)" else "Today's Target Muscles",
                                    subtitle = if (showWeeklyScienceMap) {
                                        "Green (Fresh) → Yellow (MAV) → Red (MRV) → Black (Too Much)"
                                    } else {
                                        activePlan?.focusDay ?: "Active Session"
                                    },
                                    figureHeight = 162.dp
                                )
                            }
                        }

                        if (isOrderModified) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.goldTint,
                                    border = BorderStroke(1.dp, colors.goldBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("unsaved_order_banner")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Exercise order changed",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.primaryText
                                            )
                                            Text(
                                                text = "Unsaved • resets automatically unless saved",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.secondaryText
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = colors.surface,
                                                border = BorderStroke(1.dp, colors.border),
                                                modifier = Modifier
                                                    .clickable { resetWorkingOrderToSaved() }
                                                    .testTag("reset_exercise_order_chip")
                                            ) {
                                                Text(
                                                    text = "Reset",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colors.primaryText,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = colors.buttonBg,
                                                modifier = Modifier
                                                    .clickable {
                                                        if (activePlan != null) {
                                                            onSavePlanExerciseOrder(activePlan, workingExercises.toList())
                                                        }
                                                    }
                                                    .testTag("save_exercise_order_chip")
                                            ) {
                                                Text(
                                                    text = "Save",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colors.buttonFg,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        itemsIndexed(workingExercises, key = { idx, item -> "${item.name}_$idx" }) { index, ex ->
                            val exLogs = logs.filter { it.exerciseName.equals(ex.name, ignoreCase = true) && it.completed }
                            val latestLog = exLogs.firstOrNull()
                            val lastSummary = if (latestLog != null) {
                                "Last: ${formatWeight(latestLog.weightKg, unitSystem, decimals = 0)} × ${latestLog.reps}"
                            } else {
                                "Target: ${formatWeight(ex.targetWeightKg, unitSystem, decimals = 0)} × ${ex.reps}"
                            }
                            val savedRest = exerciseRestPrefs[normalizeExerciseKey(ex.name)] ?: ex.restSeconds
                            val isFinished = normalizeExerciseKey(ex.name) in workoutSession.finishedExercises
                            val setsLoggedToday = exLogs.count {
                                val ts = it.createdAt?.seconds ?: 0L
                                (System.currentTimeMillis() / 1000L - ts) < 6 * 3600L
                            }
                            val inProgress = workoutSession.active && (setsLoggedToday > 0 || isFinished)

                            // Crisp exercise card with anytime ↑ ↓ position switchers
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surface,
                                border = BorderStroke(
                                    width = if (inProgress && !isFinished) 1.5.dp else 1.dp,
                                    color = if (inProgress && !isFinished) colors.primaryText else colors.border
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val latestPeak = exLogs.maxOfOrNull { it.weightKg } ?: ex.targetWeightKg
                                        onOpenExerciseDetail(
                                            ex.name,
                                            latestPeak,
                                            ex.sets,
                                            ex.reps,
                                            savedRest,
                                            workoutSession.active
                                        )
                                    }
                                    .testTag("exercise_row_${ex.name.lowercase().replace(" ", "_")}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Anytime Move Up / Move Down Switcher Column
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (index > 0) colors.surfaceElevated else Color.Transparent,
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clickable(enabled = index > 0) {
                                                    moveWorkingExercise(index, index - 1)
                                                }
                                                .testTag("move_exercise_up_$index")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                IronIcon(
                                                    type = IronIconType.CHEVRON_UP,
                                                    contentDescription = "Move ${ex.name} up",
                                                    size = 14.dp,
                                                    tint = if (index > 0) colors.primaryText else colors.border
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (index < workingExercises.lastIndex) colors.surfaceElevated else Color.Transparent,
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clickable(enabled = index < workingExercises.lastIndex) {
                                                    moveWorkingExercise(index, index + 1)
                                                }
                                                .testTag("move_exercise_down_$index")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                IronIcon(
                                                    type = IronIconType.CHEVRON_DOWN,
                                                    contentDescription = "Move ${ex.name} down",
                                                    size = 14.dp,
                                                    tint = if (index < workingExercises.lastIndex) colors.primaryText else colors.border
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    // Status indicator dot/ring
                                    Box(
                                        modifier = Modifier.size(18.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isFinished) {
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(IronGold),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                IronIcon(IronIconType.CHECK, "Finished", size = 11.dp, tint = IronJetBlack)
                                            }
                                        } else if (inProgress) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.goldTint)
                                                    .border(1.5.dp, IronGold, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(colors.primaryText)
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = "${index + 1}",
                                                fontFamily = IronMonoFont,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.secondaryText
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ex.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.primaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "${ex.sets} Sets • $lastSummary",
                                            fontFamily = IronMonoFont,
                                            fontSize = 12.sp,
                                            color = colors.secondaryText
                                        )
                                    }

                                    if (workoutSession.active) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(if (inProgress) colors.goldTint else Color.Transparent)
                                                .border(
                                                    width = if (inProgress) 2.dp else 1.dp,
                                                    color = if (isFinished) IronGold else if (inProgress) colors.primaryText else colors.border,
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (setsLoggedToday > 0) {
                                                Text(
                                                    text = "$setsLoggedToday",
                                                    fontFamily = IronMonoFont,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.primaryText
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                    } else {
                                        IronBadge(text = "Progress")
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = colors.accentTint,
                                        border = BorderStroke(1.dp, colors.accentBorder),
                                        modifier = Modifier
                                            .clickable { onOpenExerciseLibrary(ex.name) }
                                            .testTag("swap_exercise_${index}")
                                    ) {
                                        Text(
                                            text = "Swap",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.accent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    IronIcon(IronIconType.ARROW_RIGHT, "Open exercise", size = 15.dp, tint = colors.secondaryText)
                                }
                            }
                        }

                        if (workoutSession.active) {
                            item {
                                val defaultRest = restTimer.remainingSeconds.takeIf { restTimer.active } ?: 90
                                IronPrimaryButton(
                                    text = "Start Timer • ${formatStopwatchMmSs(defaultRest)}",
                                    onClick = onOpenTimer,
                                    testTag = "active_log_start_timer_button"
                                )
                            }
                        }
                    }

                    // Quick Custom Set & PR Logger (always available, with 1:30–2:00 rest picker)
                    item {
                        IronCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IronIcon(
                                    type = IronIconType.STAR_PR,
                                    contentDescription = "PR Detection",
                                    tint = IronGold,
                                    size = 18.dp,
                                    filled = true
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Quick Set & PR Logger", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Lift heavier—even for 1 rep (+3 Trophies)—or hit more reps (+1 Trophy). Choose your rest timer before Set 1.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = customExerciseInput,
                                onValueChange = { customExerciseInput = it.take(50) },
                                label = { Text("Exercise") },
                                singleLine = true,
                                colors = ironTextFieldColors(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quick_log_exercise_input")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = customWeightInput,
                                    onValueChange = { customWeightInput = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                                    label = { Text("Weight ($wUnit)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    colors = ironTextFieldColors(),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_log_weight_input")
                                )
                                OutlinedTextField(
                                    value = customRepsInput,
                                    onValueChange = { customRepsInput = it.filter(Char::isDigit).take(3) },
                                    label = { Text("Reps") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = ironTextFieldColors(),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_log_reps_input")
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Rest Timer Duration (Set 1 Default 1:30–2:00)", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                            Spacer(modifier = Modifier.height(6.dp))
                            RestPresetSelectorRow(
                                selectedSeconds = quickRestSeconds,
                                onSelect = { quickRestSeconds = it }
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            IronPrimaryButton(
                                text = "Complete Set & Start ${formatRestShort(quickRestSeconds)} Timer",
                                testTag = "quick_log_submit_button",
                                onClick = {
                                    val wDisplay = customWeightInput.toDoubleOrNull() ?: kgToDisplayWeight(60.0, unitSystem)
                                    val wKg = displayWeightToKg(wDisplay, unitSystem)
                                    val r = (customRepsInput.toIntOrNull() ?: 1).coerceIn(1, 200)
                                    val name = customExerciseInput.trim().ifBlank { "Barbell Bench Press" }
                                    onLogSet(name, wKg, r, 1, 4, quickRestSeconds)
                                }
                            )
                        }
                    }

                    // Recent Session History (Tap any logged lift to open its Progress & Ranks Window!)
                    if (logs.isNotEmpty()) {
                        item {
                            Text("Session History (Tap any lift for Progress & Ranks)", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                        }
                        items(logs.take(12), key = { it.id }) { log ->
                            val isPr = log.prType != PrType.NONE.name
                            IronCard(
                                containerColor = if (isPr) colors.goldTint else colors.surface,
                                borderColor = if (isPr) colors.goldBorder else colors.border,
                                onClick = {
                                    onOpenExerciseDetail(log.exerciseName, log.weightKg, log.totalSets, log.reps, 90, workoutSession.active)
                                },
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        if (isPr) {
                                            IronIcon(
                                                type = IronIconType.STAR_PR,
                                                contentDescription = "PR Star",
                                                tint = IronGold,
                                                size = 18.dp,
                                                filled = true
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                        }
                                        Column {
                                            Text(log.exerciseName, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                                            Text(
                                                text = "Set ${log.setNumber}/${log.totalSets} • ${formatWeight(log.weightKg, unitSystem)} × ${log.reps} reps",
                                                fontFamily = IronMonoFont,
                                                fontSize = 12.sp,
                                                color = colors.secondaryText
                                            )
                                        }
                                    }
                                    if (isPr) {
                                        IronBadge(
                                            text = "PR +${log.trophiesAwarded}",
                                            containerColor = colors.buttonBg,
                                            contentColor = IronGold,
                                            borderColor = colors.buttonBg
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    // Save / Reset Exercise Order Prompt with White Bottom "Don't ask me this again" Button
    if (showSaveOrderDialog) {
        Dialog(
            onDismissRequest = {
                showSaveOrderDialog = false
                pendingAfterOrderAction = null
            }
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Save New Exercise Order?",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.primaryText
                    )
                    Text(
                        text = "You changed the order of exercises in this workout. Save this new order to your plan, or reset back to your original order?",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    IronPrimaryButton(
                        text = "Save New Order",
                        testTag = "dialog_save_exercise_order_button",
                        onClick = {
                            if (activePlan != null) {
                                onSavePlanExerciseOrder(activePlan, workingExercises.toList())
                            }
                            showSaveOrderDialog = false
                            val next = pendingAfterOrderAction
                            pendingAfterOrderAction = null
                            next?.invoke()
                        }
                    )
                    IronSecondaryButton(
                        text = "Reset to Original Order",
                        testTag = "dialog_reset_exercise_order_button",
                        onClick = {
                            resetWorkingOrderToSaved()
                            showSaveOrderDialog = false
                            val next = pendingAfterOrderAction
                            pendingAfterOrderAction = null
                            next?.invoke()
                        }
                    )
                    // Crisp White Bottom Button: "Don't ask me this again"
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = IronWhite,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                uiPrefs.edit().putBoolean("skip_reorder_save_prompt", true).apply()
                                skipReorderPrompt = true
                                resetWorkingOrderToSaved()
                                showSaveOrderDialog = false
                                val next = pendingAfterOrderAction
                                pendingAfterOrderAction = null
                                next?.invoke()
                            }
                            .testTag("dialog_dont_ask_order_again_button")
                    ) {
                        Text(
                            text = "Don't ask me this again",
                            style = MaterialTheme.typography.labelLarge,
                            color = IronJetBlack,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 13.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RestPresetSelectorRow(
    selectedSeconds: Int,
    onSelect: (Int) -> Unit
) {
    val colors = LocalIronColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        REST_TIMER_PRESETS.forEach { (sec, label) ->
            val selected = selectedSeconds == sec
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (selected) colors.buttonBg else colors.surfaceElevated,
                border = BorderStroke(1.dp, if (selected) colors.buttonBg else colors.border),
                modifier = Modifier.clickable { onSelect(sec) }
            ) {
                Text(
                    text = label,
                    fontFamily = IronMonoFont,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 12.sp,
                    color = if (selected) colors.buttonFg else colors.primaryText,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun ActiveExerciseLogCard(
    exercise: ExercisePrescription,
    exerciseLogs: List<WorkoutLog>,
    onOpenDetail: () -> Unit,
    onLogSet: (weightKg: Double, reps: Int, setNumber: Int, chosenRestSec: Int) -> Unit
) {
    val colors = LocalIronColors.current
    val currentMax = exerciseLogs.maxOfOrNull { it.weightKg } ?: exercise.targetWeightKg
    val nextSetNum = (exerciseLogs.count { it.completed } % exercise.sets) + 1
    var weightText by remember(exercise.name, currentMax) {
        mutableStateOf(String.format(Locale.US, "%.1f", currentMax))
    }
    var repsText by remember(exercise.name) { mutableStateOf(exercise.reps.toString()) }
    // Default Set 1 rest timer sits right in 1:30–2:00 range (90s or 120s) and user can adjust before logging Set 1!
    var chosenRestSeconds by remember(exercise.name, exercise.restSeconds) {
        mutableIntStateOf(exercise.restSeconds.coerceIn(90, 120))
    }

    IronCard {
        // Clickable exercise header with visual demonstration thumbnail
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenDetail),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExerciseArtImage(
                exerciseName = exercise.name,
                contentDescription = "${exercise.name} form visual",
                cornerRadius = 10.dp,
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(exercise.name, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                Text(
                    text = "Target: ${exercise.sets}×${exercise.reps} • Tap for graph & lift rank",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
            }
            IronBadge(text = "Set $nextSetNum/${exercise.sets}")
        }

        Spacer(modifier = Modifier.height(10.dp))

        // First-Set Rest Timer Selector (explicitly highlighted when entering Set 1!)
        Surface(
            color = if (nextSetNum == 1) colors.goldTint else colors.surfaceElevated,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, if (nextSetNum == 1) colors.goldBorder else colors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IronIcon(IronIconType.TIMER, "Set rest interval", size = 14.dp, tint = colors.primaryText)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (nextSetNum == 1) "Set 1 Rest Timer (Choose 1:30–2:00+)" else "Rest Interval",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primaryText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = formatRestShort(chosenRestSeconds),
                        fontFamily = IronMonoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = colors.goldDeep
                    )
                }
                RestPresetSelectorRow(
                    selectedSeconds = chosenRestSeconds,
                    onSelect = { chosenRestSeconds = it }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = weightText,
                onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                label = { Text("kg") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = ironTextFieldColors(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = repsText,
                onValueChange = { repsText = it.filter(Char::isDigit).take(3) },
                label = { Text("Reps") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = ironTextFieldColors(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(0.8f)
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.buttonBg,
                modifier = Modifier
                    .height(54.dp)
                    .clickable {
                        val w = weightText.toDoubleOrNull() ?: exercise.targetWeightKg
                        val r = (repsText.toIntOrNull() ?: exercise.reps).coerceIn(1, 200)
                        onLogSet(w, r, nextSetNum, chosenRestSeconds)
                    }
                    .testTag("log_set_button_${exercise.name.lowercase().replace(" ", "_")}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IronIcon(IronIconType.CHECK, "Complete set", tint = colors.buttonFg, size = 16.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Log", color = colors.buttonFg, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

private data class EditableSetRow(
    val setNumber: Int,
    val setType: SetTypeTag = SetTypeTag.NORMAL,
    val previousLabel: String,
    val weightText: String,
    val repsText: String,
    val completed: Boolean
)

/**
 * 3-Stage Exercise Modal matching Screens 12B & 12C:
 * - Screen 12C (Progress & Ranks before starting): Strength Growth graph, Default Rest presets,
 *   Per-Exercise Leaderboard Podium, Recent PR History, and Form Guide.
 * - Screen 12B (Set & Weight Log when active): Tappable Set-Type tags (W/N/D/F), Plate Calculator per side,
 *   Gold Star PR tags (Weight PR / Rep PR), persistent Exercise Form/Notes field, Swap button, and Rest Timer bar.
 */
@Composable
fun ExerciseDetailWindowDialog(
    exerciseName: String,
    initialWeightKg: Double,
    targetSets: Int,
    targetReps: Int,
    initialRestSeconds: Int,
    startInActiveLogMode: Boolean,
    unitSystem: String = UNIT_EU_METRIC,
    workoutSession: ActiveWorkoutSessionState,
    restTimer: RestTimerState,
    currentUserId: String,
    allLogs: List<WorkoutLog>,
    leaderboard: List<AthleteProfile>,
    formGuideState: FormGuideState,
    onRequestFormGuide: (String) -> Unit,
    onSetDefaultRest: (exerciseName: String, seconds: Int) -> Unit,
    onStartWorkoutSession: () -> Unit,
    onFinishExercise: (exerciseName: String) -> Unit,
    onAdjustRestTimer: (deltaSeconds: Int) -> Unit,
    onLogSet: (exerciseName: String, weightKg: Double, reps: Int, setNum: Int, totalSets: Int, restSec: Int) -> Unit,
    onOpenAthleteProfile: (AthleteProfile) -> Unit,
    onShareLiftMedia: (exerciseName: String, liftDeltaKg: Double) -> Unit,
    onSwapExercise: (exerciseName: String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalIronColors.current
    val notePrefs = remember(context) {
        context.applicationContext.getSharedPreferences("iron_ui_prefs", Context.MODE_PRIVATE)
    }
    val exerciseKey = remember(exerciseName) { normalizeExerciseKey(exerciseName) }
    val exerciseActivation = remember(exerciseName) { musclesForExercise(exerciseName) }
    var activeLogMode by remember(exerciseName, startInActiveLogMode) {
        mutableStateOf(startInActiveLogMode)
    }

    val matchingLogs = remember(allLogs, exerciseName) {
        allLogs.filter { it.exerciseName.equals(exerciseName, ignoreCase = true) && it.completed }
    }
    val chronological = remember(matchingLogs) {
        matchingLogs.sortedBy { it.createdAt?.seconds ?: 0L }
    }
    val dateFmt = remember { SimpleDateFormat("MMM d", Locale.US) }
    val trendPoints = remember(matchingLogs) {
        matchingLogs.take(12).mapIndexed { idx, log ->
            val label = log.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Set ${matchingLogs.size - idx}"
            label to log.weightKg
        }
    }

    val startWeight = chronological.firstOrNull()?.weightKg ?: initialWeightKg
    val peakWeight = chronological.maxOfOrNull { it.weightKg } ?: initialWeightKg
    val best1Rm = chronological.maxOfOrNull { estimateOneRepMaxKg(it.weightKg, it.reps) }
        ?: estimateOneRepMaxKg(initialWeightKg, targetReps)
    val sessionsCount = chronological
        .map { (it.createdAt?.seconds ?: 0L) / 86400L }
        .distinct()
        .size
        .coerceAtLeast(if (matchingLogs.isNotEmpty()) 1 else 0)
    val upgradeDeltaKg = (peakWeight - startWeight).coerceAtLeast(0.0)
    val upgradePercent = if (startWeight > 0.0 && upgradeDeltaKg > 0.0) (upgradeDeltaKg / startWeight) * 100.0 else 0.0

    var autoRestEnabled by remember(exerciseName) { mutableStateOf(true) }
    var restSeconds by remember(exerciseName, initialRestSeconds) {
        mutableIntStateOf(initialRestSeconds.coerceIn(45, 300))
    }
    var showCustomRestRow by remember { mutableStateOf(false) }
    var customRestInput by remember { mutableStateOf(restSeconds.toString()) }

    // Screen 12B Persistent Form Notes & Plate Calculator state
    var exerciseNotes by remember(exerciseKey) {
        mutableStateOf(notePrefs.getString("exercise_note_$exerciseKey", "").orEmpty())
    }
    var showPlateCalc by remember { mutableStateOf(false) }

    // Screen 12B Editable Set Table State (Unit-aware KG or LBS + W/N/D/F Set-Type Tags)
    val setRows = remember(exerciseName, targetSets, unitSystem) {
        val prevLogs = chronological.takeLast(targetSets.coerceAtLeast(4))
        mutableStateListOf<EditableSetRow>().apply {
            val count = targetSets.coerceIn(3, 6)
            for (i in 1..count) {
                val prev = prevLogs.getOrNull(i - 1)
                val prevLabel = if (prev != null) {
                    "${formatWeight(prev.weightKg, unitSystem, decimals = 0)} × ${prev.reps}"
                } else {
                    "${formatWeight(initialWeightKg, unitSystem, decimals = 0)} × $targetReps"
                }
                val defWKg = prev?.weightKg ?: initialWeightKg
                val defWDisplay = kgToDisplayWeight(defWKg, unitSystem)
                val defR = prev?.reps ?: targetReps
                add(
                    EditableSetRow(
                        setNumber = i,
                        setType = if (i == 1 && count >= 4) SetTypeTag.WARMUP else SetTypeTag.NORMAL,
                        previousLabel = prevLabel,
                        weightText = String.format(Locale.US, "%.0f", defWDisplay),
                        repsText = defR.toString(),
                        completed = false
                    )
                )
            }
        }
    }

    val nextPendingSet = setRows.firstOrNull { !it.completed } ?: setRows.lastOrNull()
    val nextSetReps = nextPendingSet?.repsText?.toIntOrNull() ?: targetReps
    val nextSetType = nextPendingSet?.setType ?: SetTypeTag.NORMAL
    val (scienceAutoRestSeconds, scienceAutoRestReason) = remember(exerciseName, nextSetReps, nextSetType) {
        calculateScienceRest(exerciseName, nextSetReps, nextSetType)
    }

    // Per-Exercise Leaderboard (ranked by lift upgrade or overall strength)
    val exerciseLeaderboard = remember(leaderboard, exerciseKey) {
        val withSpecific = leaderboard.mapNotNull { athlete ->
            val gain = athlete.exerciseUpgrades[exerciseKey] ?: return@mapNotNull null
            if (gain > 0.0) athlete to gain else null
        }.sortedByDescending { it.second }
        if (withSpecific.isNotEmpty()) {
            withSpecific
        } else {
            leaderboard
                .filter { it.totalLiftUpgradeKg > 0.0 || it.monthlyTrophies > 0 }
                .sortedByDescending { it.totalLiftUpgradeKg }
                .map { it to it.totalLiftUpgradeKg }
        }
    }

    LaunchedEffect(exerciseName) {
        onRequestFormGuide(exerciseName)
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
                // Top Modal Bar (Adapts cleanly between Screen 10B Active Set Log & Screen 10C Progress & Ranks)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("exercise_detail_close_button")
                    ) {
                        IronIcon(IronIconType.BACK, "Back", size = 20.dp, tint = colors.primaryText)
                    }

                    if (activeLogMode) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = exerciseName,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (workoutSession.active) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.buttonBg
                                ) {
                                    Text(
                                        text = formatStopwatchMmSs(workoutSession.elapsedSeconds),
                                        fontFamily = IronMonoFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = colors.buttonFg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.accentTint,
                                border = BorderStroke(1.dp, colors.accentBorder),
                                modifier = Modifier
                                    .clickable {
                                        onDismiss()
                                        onSwapExercise(exerciseName)
                                    }
                                    .testTag("modal_swap_exercise_button")
                            ) {
                                Text(
                                    text = "Swap",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                            IconButton(
                                onClick = { activeLogMode = false },
                                modifier = Modifier.size(36.dp)
                            ) {
                                IronIcon(IronIconType.TREND_UP, "View Progress & Ranks", size = 18.dp, tint = colors.primaryText)
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier
                                    .clickable {
                                        onFinishExercise(exerciseName)
                                        onDismiss()
                                    }
                                    .testTag("finish_exercise_button")
                            ) {
                                Text(
                                    text = "Finish",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primaryText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "$exerciseName — Progress & Ranks",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp)
                        )
                        IconButton(
                            onClick = { onShareLiftMedia(exerciseName, upgradeDeltaKg) },
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("exercise_detail_share_media_button")
                        ) {
                            IronIcon(IronIconType.VIDEO_REEL, "Post lift video or photo", size = 19.dp, tint = colors.primaryText)
                        }
                    }
                }
                HorizontalDivider(color = colors.border)

                if (activeLogMode) {
                    // ==============================================================
                    // SCREEN 10B: 02 / SET & WEIGHT LOG (Matching image_556fed2f.png Middle)
                    // ==============================================================
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Anatomical Muscle Map showing exact Front & Back Primary/Secondary muscles hit!
                        AnatomicalMuscleMapCard(
                            activation = exerciseActivation,
                            title = "MUSCLE IMPACT & ACTIVITY",
                            subtitle = "$exerciseName • $sessionsCount Session${if (sessionsCount == 1) "" else "s"} Logged",
                            figureHeight = 166.dp
                        )

                        // SET (W/N/D/F) | PREVIOUS | KG/LBS | REPS | [✓] Table Card (Screen 12B)
                        IronCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("TYPE", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText, modifier = Modifier.width(42.dp))
                                Text("PREVIOUS", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText, modifier = Modifier.weight(1.2f))
                                Text(weightUnitHeader(unitSystem), style = MaterialTheme.typography.labelSmall, color = colors.secondaryText, textAlign = TextAlign.Center, modifier = Modifier.width(62.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("REPS", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText, textAlign = TextAlign.Center, modifier = Modifier.width(52.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("[✓]", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText, textAlign = TextAlign.Center, modifier = Modifier.width(36.dp))
                            }
                            HorizontalDivider(color = colors.border)
                            Spacer(modifier = Modifier.height(6.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                setRows.forEachIndexed { idx, row ->
                                    val enteredWDisplay = row.weightText.toDoubleOrNull() ?: 0.0
                                    val enteredWKg = displayWeightToKg(enteredWDisplay, unitSystem)
                                    val enteredReps = row.repsText.toIntOrNull() ?: 0
                                    val predictedPr = if (enteredWKg > 0.0 && enteredReps > 0 && row.setType != SetTypeTag.WARMUP) {
                                        evaluateSetPr(exerciseName, enteredWKg, enteredReps, matchingLogs)
                                    } else PrType.NONE

                                    val tagBg = when (row.setType) {
                                        SetTypeTag.WARMUP -> colors.surfaceSubtle
                                        SetTypeTag.NORMAL -> colors.surface
                                        SetTypeTag.DROP -> colors.surfaceElevated
                                        SetTypeTag.SUPERSET -> colors.surfaceElevated
                                        SetTypeTag.FAILURE -> colors.buttonBg
                                    }
                                    val tagFg = when (row.setType) {
                                        SetTypeTag.WARMUP -> colors.secondaryText
                                        SetTypeTag.NORMAL -> colors.primaryText
                                        SetTypeTag.DROP -> colors.primaryText
                                        SetTypeTag.SUPERSET -> colors.primaryText
                                        SetTypeTag.FAILURE -> colors.buttonFg
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // Tappable Set-Type Tag (W / N / D / F)
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = tagBg,
                                                border = BorderStroke(1.dp, tagFg.copy(alpha = 0.45f)),
                                                modifier = Modifier
                                                    .width(36.dp)
                                                    .height(34.dp)
                                                    .clickable {
                                                        setRows[idx] = row.copy(setType = row.setType.next())
                                                    }
                                                    .testTag("set_type_tag_${row.setNumber}")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = row.setType.code,
                                                        fontFamily = IronMonoFont,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = tagFg
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Column(modifier = Modifier.weight(1.2f)) {
                                                Text(
                                                    text = row.previousLabel,
                                                    fontFamily = IronMonoFont,
                                                    fontSize = 11.sp,
                                                    color = colors.secondaryText,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (predictedPr != PrType.NONE) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        IronIcon(IronIconType.STAR_PR, "PR Tag", size = 11.dp, tint = IronGold, filled = true)
                                                        Spacer(modifier = Modifier.width(3.dp))
                                                        Text(
                                                            text = if (predictedPr == PrType.WEIGHT_PR) "Weight PR" else "Rep PR",
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = colors.goldDeep
                                                        )
                                                    }
                                                }
                                            }
                                            CompactNumericCell(
                                                value = row.weightText,
                                                isDecimal = true,
                                                onValueChange = { updated ->
                                                    setRows[idx] = row.copy(weightText = updated)
                                                },
                                                modifier = Modifier.width(62.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            CompactNumericCell(
                                                value = row.repsText,
                                                isDecimal = false,
                                                onValueChange = { updated ->
                                                    setRows[idx] = row.copy(repsText = updated)
                                                },
                                                modifier = Modifier.width(52.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (row.completed) colors.buttonBg else colors.surfaceElevated)
                                                    .border(
                                                        1.dp,
                                                        if (row.completed) colors.buttonBg else colors.border,
                                                        RoundedCornerShape(8.dp)
                                                    )
                                                    .clickable {
                                                        val wDisplay = row.weightText.toDoubleOrNull() ?: kgToDisplayWeight(initialWeightKg, unitSystem)
                                                        val wKg = displayWeightToKg(wDisplay, unitSystem)
                                                        val r = (row.repsText.toIntOrNull() ?: targetReps).coerceIn(1, 200)
                                                        if (!row.completed) {
                                                            setRows[idx] = row.copy(completed = true)
                                                            val effectiveRest = if (autoRestEnabled) {
                                                                calculateScienceRest(exerciseName, r, row.setType).first
                                                            } else {
                                                                restSeconds
                                                            }
                                                            onLogSet(exerciseName, wKg, r, row.setNumber, setRows.size, effectiveRest, row.setType.name)
                                                        } else {
                                                            setRows[idx] = row.copy(completed = false)
                                                        }
                                                    }
                                                    .testTag("set_check_${row.setNumber}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (row.completed) {
                                                    IronIcon(IronIconType.CHECK, "Set ${row.setNumber} complete", size = 17.dp, tint = colors.buttonFg)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Tap set tag to cycle: W (Warm-up) • N (Normal) • D (Dropset) • SS (Superset) • F (Failure)",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = colors.subtleText
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.surfaceElevated,
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            val last = setRows.lastOrNull()
                                            val prevWeight = last?.weightText?.toDoubleOrNull() ?: kgToDisplayWeight(initialWeightKg, unitSystem)
                                            val dropWeight = (prevWeight * 0.75).coerceAtLeast(5.0)
                                            setRows.add(
                                                EditableSetRow(
                                                    setNumber = setRows.size + 1,
                                                    setType = SetTypeTag.DROP,
                                                    previousLabel = "Dropset (-25% load)",
                                                    weightText = String.format(Locale.US, "%.0f", dropWeight),
                                                    repsText = ((last?.repsText?.toIntOrNull() ?: targetReps) + 2).toString(),
                                                    completed = false
                                                )
                                            )
                                        }
                                        .testTag("add_dropset_button")
                                ) {
                                    Text(
                                        text = "+ Dropset (D)",
                                        fontFamily = IronMonoFont,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.primaryText,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.surfaceElevated,
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            val last = setRows.lastOrNull()
                                            setRows.add(
                                                EditableSetRow(
                                                    setNumber = setRows.size + 1,
                                                    setType = SetTypeTag.SUPERSET,
                                                    previousLabel = "Superset pair (30s swap)",
                                                    weightText = last?.weightText ?: String.format(Locale.US, "%.0f", kgToDisplayWeight(initialWeightKg, unitSystem)),
                                                    repsText = last?.repsText ?: targetReps.toString(),
                                                    completed = false
                                                )
                                            )
                                        }
                                        .testTag("add_superset_button")
                                ) {
                                    Text(
                                        text = "+ Superset (SS)",
                                        fontFamily = IronMonoFont,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.primaryText,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceElevated,
                                border = BorderStroke(1.dp, if (autoRestEnabled) colors.primaryText else colors.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { autoRestEnabled = !autoRestEnabled }
                                    .testTag("active_log_auto_rest_toggle")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        IronIcon(IronIconType.REST_TIMER, "Auto rest timer", size = 16.dp, tint = colors.primaryText)
                                        Column {
                                            Text(
                                                text = if (autoRestEnabled) {
                                                    "Auto Rest (Science): ${formatStopwatchMmSs(scienceAutoRestSeconds)}"
                                                } else {
                                                    "Manual Rest: ${formatStopwatchMmSs(restSeconds)}"
                                                },
                                                fontFamily = IronMonoFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = colors.primaryText
                                            )
                                            Text(
                                                text = if (autoRestEnabled) scienceAutoRestReason else "Tap to re-enable automatic science rest",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.sp,
                                                color = colors.secondaryText
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (autoRestEnabled) colors.buttonBg else colors.surfaceSubtle
                                    ) {
                                        Text(
                                            text = if (autoRestEnabled) "AUTO" else "MANUAL",
                                            fontFamily = IronMonoFont,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (autoRestEnabled) colors.buttonFg else colors.secondaryText,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.surfaceElevated,
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            val last = setRows.lastOrNull()
                                            setRows.add(
                                                EditableSetRow(
                                                    setNumber = setRows.size + 1,
                                                    setType = SetTypeTag.NORMAL,
                                                    previousLabel = last?.previousLabel ?: "${formatWeight(initialWeightKg, unitSystem, decimals = 0)} × $targetReps",
                                                    weightText = last?.weightText ?: String.format(Locale.US, "%.0f", kgToDisplayWeight(initialWeightKg, unitSystem)),
                                                    repsText = last?.repsText ?: targetReps.toString(),
                                                    completed = false
                                                )
                                            )
                                        }
                                        .testTag("add_set_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 11.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IronIcon(IronIconType.PLUS, "Add set", size = 15.dp, tint = colors.primaryText)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add Set", style = MaterialTheme.typography.labelLarge, color = colors.primaryText)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (showPlateCalc) colors.accentTint else colors.surfaceElevated,
                                    border = BorderStroke(1.dp, if (showPlateCalc) colors.accent else colors.border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { showPlateCalc = !showPlateCalc }
                                        .testTag("plate_calculator_toggle_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 11.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IronIcon(IronIconType.DUMBBELL, "Plate Calculator", size = 15.dp, tint = if (showPlateCalc) colors.accent else colors.primaryText)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Plates / Side",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (showPlateCalc) colors.accent else colors.primaryText
                                        )
                                    }
                                }
                            }
                        }

                        // Expandable Plate Calculator Breakdown Per Side (Screen 12B)
                        if (showPlateCalc) {
                            val activeRow = setRows.firstOrNull { !it.completed } ?: setRows.lastOrNull()
                            val activeWDisplay = activeRow?.weightText?.toDoubleOrNull() ?: kgToDisplayWeight(initialWeightKg, unitSystem)
                            val activeWKg = displayWeightToKg(activeWDisplay, unitSystem)
                            val breakdown = remember(activeWKg, unitSystem) {
                                calculatePlatesPerSide(activeWKg, unitSystem)
                            }
                            IronCard(
                                containerColor = colors.accentTint.copy(alpha = 0.45f),
                                borderColor = colors.accentBorder
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Plate Calculator (Per Side)", style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                                    Text(
                                        text = "Bar: ${breakdown.barWeight.toInt()} ${breakdown.unitLabel}",
                                        fontFamily = IronMonoFont,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.accent
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                if (breakdown.platesPerSide.isEmpty()) {
                                    Text(
                                        text = "Empty Olympic bar (${breakdown.barWeight.toInt()} ${breakdown.unitLabel}) — no extra plates needed.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.secondaryText
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        breakdown.platesPerSide.forEach { pc ->
                                            val label = if (pc.plateWeight % 1.0 == 0.0) {
                                                "${pc.plateWeight.toInt()}${breakdown.unitLabel}"
                                            } else {
                                                "${pc.plateWeight}${breakdown.unitLabel}"
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = colors.buttonBg,
                                                modifier = Modifier.height((36 + (pc.plateWeight.toFloat() / 25f * 18f)).coerceIn(36f, 54f).dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(horizontal = 12.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "${pc.countPerSide}× $label",
                                                        fontFamily = IronMonoFont,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp,
                                                        color = colors.buttonFg
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Loaded Total: ${breakdown.achievedTotal} ${breakdown.unitLabel} (both sides + bar)" +
                                            if (breakdown.remainder > 0.0) " • Δ ${breakdown.remainder} ${breakdown.unitLabel}" else "",
                                        fontFamily = IronMonoFont,
                                        fontSize = 11.sp,
                                        color = colors.secondaryText
                                    )
                                }
                            }
                        }

                        // Persistent Exercise Form / Notes Field (Screen 12B)
                        IronCard(contentPadding = PaddingValues(14.dp)) {
                            Text("Exercise Form & Cue Notes", style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = exerciseNotes,
                                onValueChange = { updated ->
                                    val clean = updated.take(220)
                                    exerciseNotes = clean
                                    notePrefs.edit().putString("exercise_note_$exerciseKey", clean).apply()
                                },
                                placeholder = { Text("e.g. Seat pin #4, retract shoulder blades, 2s pause on chest...") },
                                maxLines = 3,
                                colors = ironTextFieldColors(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("exercise_form_notes_input")
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    // Sticky Bottom Rest Timer Progress Bar (matching Screen 10B footer!)
                    HorizontalDivider(color = colors.border)
                    Surface(
                        color = colors.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IronIcon(IronIconType.TIMER, "Rest timer", size = 17.dp, tint = colors.primaryText)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    val displaySec = if (restTimer.active) restTimer.remainingSeconds else restSeconds
                                    Text(
                                        text = "Rest Timer • ${formatStopwatchMmSs(displaySec)}",
                                        fontFamily = IronMonoFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = colors.primaryText
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    RestBumpChip("+15s") {
                                        if (restTimer.active) onAdjustRestTimer(15)
                                        else {
                                            restSeconds = (restSeconds + 15).coerceAtMost(300)
                                            onSetDefaultRest(exerciseName, restSeconds)
                                        }
                                    }
                                    RestBumpChip("+30s") {
                                        if (restTimer.active) onAdjustRestTimer(30)
                                        else {
                                            restSeconds = (restSeconds + 30).coerceAtMost(300)
                                            onSetDefaultRest(exerciseName, restSeconds)
                                        }
                                    }
                                }
                            }
                            val timerProgress = if (restTimer.active && restTimer.totalSeconds > 0) {
                                (1f - (restTimer.remainingSeconds.toFloat() / restTimer.totalSeconds.toFloat())).coerceIn(0f, 1f)
                            } else {
                                val doneCount = setRows.count { it.completed }
                                (doneCount.toFloat() / setRows.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                            }
                            LinearProgressIndicator(
                                progress = { timerProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                                color = IronGold,
                                trackColor = colors.border
                            )
                        }
                    }
                } else {
                    // ==============================================================
                    // SCREEN 10C: 03 / STRENGTH PROGRESS, REST TIMER & LEADERBOARD
                    // (Shown when viewing plan BEFORE starting workout — matches image_3e3dac0f.png!)
                    // ==============================================================
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // 0. Anatomical Muscle Map showing Primary & Secondary muscles worked
                        AnatomicalMuscleMapCard(
                            activation = exerciseActivation,
                            title = "MUSCLES WORKED",
                            subtitle = exerciseName,
                            figureHeight = 166.dp
                        )

                        // 1. STRENGTH GROWTH Card
                        IronCard(contentPadding = PaddingValues(16.dp)) {
                            Text(
                                text = "STRENGTH GROWTH",
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 0.8.sp,
                                color = colors.secondaryText
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "+${String.format(Locale.US, "%.0f", upgradePercent)}% Strength • Est. 1RM: ${formatWeight(best1Rm, unitSystem)} • $sessionsCount Sessions",
                                fontFamily = IronMonoFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = colors.primaryText
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            if (trendPoints.isEmpty()) {
                                Text(
                                    text = "Start your workout and log working sets to plot your strength curve and Est. 1RM progression.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText
                                )
                            } else {
                                WeightTrendGraph(
                                    weightsKg = trendPoints.map { it.first to kgToDisplayWeight(it.second, unitSystem) },
                                    unitSuffix = weightUnitLabel(unitSystem),
                                    highlightPeakGold = true
                                )
                            }
                        }

                        // 2. SET REST TIMER Card (Auto Science | 1:00 | 1:30 | 2:00 | 3:00 | Custom)
                        IronCard(contentPadding = PaddingValues(16.dp)) {
                            Text(
                                text = "SCIENCE REST TIMER",
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 0.8.sp,
                                color = colors.secondaryText
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IronIcon(IronIconType.REST_TIMER, "Rest timer", size = 16.dp, tint = colors.primaryText)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (autoRestEnabled) {
                                        "Auto (Science): ${formatStopwatchMmSs(scienceAutoRestSeconds)}"
                                    } else {
                                        "Manual Rest: ${formatStopwatchMmSs(restSeconds)}"
                                    },
                                    fontFamily = IronMonoFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = colors.primaryText
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (autoRestEnabled) {
                                    "$scienceAutoRestReason • adjusts per set type & reps"
                                } else {
                                    "Fixed timer override active • tap Auto for science-based rest"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (autoRestEnabled && !showCustomRestRow) colors.buttonBg else colors.surfaceElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (autoRestEnabled && !showCustomRestRow) colors.buttonBg else colors.border
                                    ),
                                    modifier = Modifier
                                        .clickable {
                                            showCustomRestRow = false
                                            autoRestEnabled = true
                                            restSeconds = scienceAutoRestSeconds
                                            onSetDefaultRest(exerciseName, scienceAutoRestSeconds)
                                        }
                                        .testTag("rest_timer_auto_science_chip")
                                ) {
                                    Text(
                                        text = "Auto (${formatStopwatchMmSs(scienceAutoRestSeconds)})",
                                        fontFamily = IronMonoFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (autoRestEnabled && !showCustomRestRow) colors.buttonFg else colors.primaryText,
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                                    )
                                }
                                listOf(60 to "1:00", 90 to "1:30", 120 to "2:00", 180 to "3:00").forEach { (sec, label) ->
                                    val selected = !autoRestEnabled && restSeconds == sec && !showCustomRestRow
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = if (selected) colors.buttonBg else colors.surfaceElevated,
                                        border = BorderStroke(1.dp, if (selected) colors.buttonBg else colors.border),
                                        modifier = Modifier.clickable {
                                            showCustomRestRow = false
                                            autoRestEnabled = false
                                            restSeconds = sec
                                            onSetDefaultRest(exerciseName, sec)
                                        }
                                    ) {
                                        Text(
                                            text = label,
                                            fontFamily = IronMonoFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = if (selected) colors.buttonFg else colors.primaryText,
                                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (showCustomRestRow) colors.buttonBg else colors.surfaceElevated,
                                    border = BorderStroke(1.dp, if (showCustomRestRow) colors.buttonBg else colors.border),
                                    modifier = Modifier.clickable { showCustomRestRow = !showCustomRestRow }
                                ) {
                                    Text(
                                        text = "Custom",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (showCustomRestRow) colors.buttonFg else colors.primaryText,
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                                    )
                                }
                            }
                            if (showCustomRestRow) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = customRestInput,
                                        onValueChange = { customRestInput = it.filter(Char::isDigit).take(3) },
                                        label = { Text("Seconds (30–300)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = ironTextFieldColors(),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.buttonBg,
                                        modifier = Modifier
                                            .height(52.dp)
                                            .clickable {
                                                val sec = (customRestInput.toIntOrNull() ?: 90).coerceIn(30, 300)
                                                autoRestEnabled = false
                                                restSeconds = sec
                                                showCustomRestRow = false
                                                onSetDefaultRest(exerciseName, sec)
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("Set", color = colors.buttonFg, style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }

                        // 3. EXERCISE LEADERBOARD Card (3-Tile Podium + #4/#5 Rows matching image_3e3dac0f.png!)
                        IronCard(contentPadding = PaddingValues(16.dp)) {
                            Text(
                                text = "${exerciseName.uppercase(Locale.US)} LEADERBOARD",
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 0.8.sp,
                                color = colors.secondaryText
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$exerciseName Leaderboard",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.primaryText
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            if (exerciseLeaderboard.isEmpty()) {
                                Text(
                                    text = "No athletes have logged upgrades on $exerciseName yet. Log progressive sets to claim #1!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText
                                )
                            } else {
                                // 3-Tile Podium Row (2nd Silver left, 1st Gold elevated center, 3rd Bronze right)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    exerciseLeaderboard.getOrNull(1)?.let { (ath, delta) ->
                                        ExercisePodiumTile(
                                            rank = 2,
                                            name = if (ath.userId == currentUserId) "${ath.displayName} (You)" else ath.displayName,
                                            metric = formatWeightDelta(delta, unitSystem),
                                            metal = IronSilver,
                                            elevated = false,
                                            onClick = {
                                                onDismiss()
                                                onOpenAthleteProfile(ath)
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    exerciseLeaderboard.getOrNull(0)?.let { (ath, delta) ->
                                        ExercisePodiumTile(
                                            rank = 1,
                                            name = if (ath.userId == currentUserId) "${ath.displayName} (You)" else ath.displayName,
                                            metric = formatWeightDelta(delta, unitSystem),
                                            metal = IronGold,
                                            elevated = true,
                                            onClick = {
                                                onDismiss()
                                                onOpenAthleteProfile(ath)
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    exerciseLeaderboard.getOrNull(2)?.let { (ath, delta) ->
                                        ExercisePodiumTile(
                                            rank = 3,
                                            name = if (ath.userId == currentUserId) "${ath.displayName} (You)" else ath.displayName,
                                            metric = formatWeightDelta(delta, unitSystem),
                                            metal = IronBronze,
                                            elevated = false,
                                            onClick = {
                                                onDismiss()
                                                onOpenAthleteProfile(ath)
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                // #4 & #5 Ranked Rows below podium
                                val restRows = exerciseLeaderboard.drop(3).take(4)
                                if (restRows.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        restRows.forEachIndexed { idx, (ath, delta) ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = colors.surfaceElevated,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        onDismiss()
                                                        onOpenAthleteProfile(ath)
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "#${idx + 4}  ${ath.displayName} — ${formatWeightDelta(delta, unitSystem)}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Medium,
                                                        color = colors.primaryText
                                                    )
                                                    IronIcon(IronIconType.TROPHY, "Rank", size = 15.dp, tint = IronGold, filled = true)
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Ranked by $exerciseName lift upgrade & 1RM progress",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.secondaryText
                                )
                            }
                        }

                        // 3B. RECENT PR HISTORY Card (Screen 12C)
                        val prHistory = remember(matchingLogs) {
                            matchingLogs.filter { it.prType != PrType.NONE.name }.take(6)
                        }
                        IronCard(contentPadding = PaddingValues(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IronIcon(IronIconType.STAR_PR, "Recent PRs", size = 18.dp, tint = IronGold, filled = true)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Recent PR History", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            if (prHistory.isEmpty()) {
                                Text(
                                    text = "No PR records yet for $exerciseName. Hit a new weight or rep best to record your first Gold Star PR.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    prHistory.forEach { pr ->
                                        val dLabel = pr.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Recent"
                                        val est1 = estimateOneRepMaxKg(pr.weightKg, pr.reps)
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = colors.goldTint,
                                            border = BorderStroke(1.dp, colors.goldBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(
                                                        text = "${formatWeight(pr.weightKg, unitSystem)} × ${pr.reps} reps",
                                                        fontFamily = IronMonoFont,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = colors.primaryText
                                                    )
                                                    Text(
                                                        text = "$dLabel • Est. 1RM ${formatWeight(est1, unitSystem)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.secondaryText
                                                    )
                                                }
                                                IronBadge(
                                                    text = if (pr.prType == PrType.WEIGHT_PR.name) "Weight PR ★" else "Rep PR ★",
                                                    containerColor = colors.buttonBg,
                                                    contentColor = IronGold,
                                                    borderColor = colors.buttonBg
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 4. Compact Form & Biomechanics Card
                        IronCard(contentPadding = PaddingValues(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IronIcon(IronIconType.ACTIVE_LOG, "Form Guide", size = 18.dp, tint = IronGold, filled = true)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Form & Setup Guide", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            when (formGuideState) {
                                is FormGuideState.Loading, is FormGuideState.Idle -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = colors.primaryText,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Loading biomechanics cues...", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                                    }
                                }
                                is FormGuideState.Error -> {
                                    Text(formGuideState.message, style = MaterialTheme.typography.bodySmall, color = colors.allergyRed)
                                }
                                is FormGuideState.Loaded -> {
                                    val g = formGuideState.guide
                                    Text("Muscles: ${g.targetMuscles}", style = MaterialTheme.typography.labelLarge, color = colors.primaryText)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    g.setupSteps.forEach { step ->
                                        Text("• $step", style = MaterialTheme.typography.bodySmall, color = colors.primaryText)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("Avoid: ${g.commonMistake}", style = MaterialTheme.typography.bodySmall, color = colors.allergyRed)
                                }
                            }
                        }

                        // CTA to jump into Active Set Logging!
                        IronPrimaryButton(
                            text = if (workoutSession.active) "Open Set & Weight Log" else "Start Workout & Log Sets",
                            testTag = "exercise_start_logging_button",
                            onClick = {
                                if (!workoutSession.active) {
                                    onStartWorkoutSession()
                                }
                                activeLogMode = true
                            }
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactNumericCell(
    value: String,
    isDecimal: Boolean,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalIronColors.current
    androidx.compose.foundation.text.BasicTextField(
        value = value,
        onValueChange = { raw ->
            val filtered = if (isDecimal) raw.filter { it.isDigit() || it == '.' }.take(5) else raw.filter(Char::isDigit).take(3)
            onValueChange(filtered)
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (isDecimal) KeyboardType.Decimal else KeyboardType.Number
        ),
        textStyle = TextStyle(
            fontFamily = IronMonoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = colors.primaryText,
            textAlign = TextAlign.Center
        ),
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                innerTextField()
            }
        },
        modifier = modifier
    )
}

@Composable
private fun RestBumpChip(label: String, onClick: () -> Unit) {
    val colors = LocalIronColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontFamily = IronMonoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = colors.primaryText,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun ExercisePodiumTile(
    rank: Int,
    name: String,
    metric: String,
    metal: Color,
    elevated: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalIronColors.current
    val tintBg = when (rank) {
        1 -> colors.goldTint
        2 -> colors.surfaceElevated
        else -> Color(0xFFCD7F32).copy(alpha = 0.08f)
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tintBg,
        border = BorderStroke(if (elevated) 1.5.dp else 1.dp, metal.copy(alpha = 0.65f)),
        modifier = modifier
            .height(if (elevated) 104.dp else 90.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            IronIcon(
                type = IronIconType.TROPHY,
                contentDescription = "Rank $rank",
                size = if (elevated) 24.dp else 20.dp,
                tint = metal,
                filled = true
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$rank. $name",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = "— $metric",
                fontFamily = IronMonoFont,
                fontSize = 11.sp,
                color = colors.secondaryText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StatMiniColumn(label: String, value: String) {
    val colors = LocalIronColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontFamily = IronMonoFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = colors.primaryText)
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
    }
}

/**
 * Precision Rotary Rest Timer matching Screen 12 (Open State) & Screen 11 (Closed Phone / Lock Screen Live Activity).
 */
@Composable
fun PrecisionRestTimerOverlay(
    state: RestTimerState,
    workoutSession: ActiveWorkoutSessionState = ActiveWorkoutSessionState(),
    onAdjustSeconds: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onSkip: () -> Unit,
    onTogglePauseWorkout: () -> Unit = {},
    onFinishWorkout: () -> Unit = {},
    onToggleLockScreenPreview: (Boolean) -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalIronColors.current
    BackHandler { onClose() }

    if (state.lockScreenPreview) {
        val currentTime = remember { SimpleDateFormat("h:mm", Locale.US).format(Date()) }
        val mins = state.remainingSeconds / 60
        val secs = state.remainingSeconds % 60
        val formatted = String.format(Locale.US, "%02d:%02d", mins, secs)
        val progress = if (state.totalSeconds > 0) {
            (state.remainingSeconds.toFloat() / state.totalSeconds.toFloat()).coerceIn(0f, 1f)
        } else 0f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0A0A0A), Color(0xFF1A1F24), Color(0xFF0A0A0A))
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IronIcon(IronIconType.LOCK, "Lock Screen Mode", tint = IronWhite.copy(alpha = 0.7f), size = 16.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Lock Screen Live Activity", style = MaterialTheme.typography.labelSmall, color = IronWhite.copy(alpha = 0.7f))
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = IronWhite.copy(alpha = 0.14f),
                            modifier = Modifier.clickable { onToggleLockScreenPreview(false) }
                        ) {
                            Text(
                                text = "Open App View",
                                style = MaterialTheme.typography.labelSmall,
                                color = IronWhite,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                    Text(
                        text = "IRON — Live Workout",
                        style = MaterialTheme.typography.labelMedium,
                        color = IronWhite.copy(alpha = 0.75f),
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = currentTime,
                        fontFamily = IronMonoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 68.sp,
                        color = IronWhite,
                        letterSpacing = (-2).sp
                    )
                }

                // Compact Dark Lock Screen Live Activity Widget
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF141416),
                    border = BorderStroke(1.dp, IronWhite.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier.size(48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val stroke = 3.5.dp.toPx()
                                        drawArc(
                                            color = Color.White.copy(alpha = 0.18f),
                                            startAngle = 0f,
                                            sweepAngle = 360f,
                                            useCenter = false,
                                            topLeft = Offset(stroke / 2, stroke / 2),
                                            size = Size(size.width - stroke, size.height - stroke),
                                            style = Stroke(stroke)
                                        )
                                        drawArc(
                                            color = IronGold,
                                            startAngle = -90f,
                                            sweepAngle = progress * 360f,
                                            useCenter = false,
                                            topLeft = Offset(stroke / 2, stroke / 2),
                                            size = Size(size.width - stroke, size.height - stroke),
                                            style = Stroke(stroke, cap = StrokeCap.Round)
                                        )
                                    }
                                    IronAnvilEmblem(size = 20.dp, inverted = true)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "${state.exerciseName} • ${state.setLabel}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = IronWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formatted,
                                        fontFamily = IronMonoFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 24.sp,
                                        color = IronWhite
                                    )
                                }
                            }
                            IconButton(
                                onClick = onTogglePause,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(IronWhite.copy(alpha = 0.14f))
                            ) {
                                IronIcon(
                                    type = if (state.paused) IronIconType.PLAY else IronIconType.PAUSE,
                                    contentDescription = if (state.paused) "Resume" else "Pause",
                                    tint = IronWhite,
                                    size = 18.dp
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LockQuickChip("-15s", Modifier.weight(1f)) { onAdjustSeconds(-15) }
                            LockQuickChip("+15s", Modifier.weight(1f)) { onAdjustSeconds(15) }
                            LockQuickChip("Skip", Modifier.weight(1f), highlighted = true) { onSkip() }
                        }

                        // Screen 11: Active Workout Elapsed Timer + Quick Pause / Finish Controls
                        if (workoutSession.active) {
                            HorizontalDivider(color = IronWhite.copy(alpha = 0.14f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = workoutSession.planTitle.ifBlank { "Active Session" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IronWhite.copy(alpha = 0.72f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Session ${formatStopwatchHms(workoutSession.elapsedSeconds)}" +
                                            if (workoutSession.paused) " • PAUSED" else "",
                                        fontFamily = IronMonoFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = IronWhite
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LockQuickChip(
                                        label = if (workoutSession.paused) "Resume" else "Pause",
                                        modifier = Modifier.width(78.dp),
                                        onClick = onTogglePauseWorkout
                                    )
                                    LockQuickChip(
                                        label = "Finish",
                                        modifier = Modifier.width(76.dp),
                                        highlighted = true,
                                        onClick = {
                                            onFinishWorkout()
                                            onClose()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        // Open App Precision Rotary Timer View (Light & Dark aware)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                        IronIcon(IronIconType.CLOSE, "Minimize Timer", tint = colors.primaryText, size = 20.dp)
                    }
                    Text("Live Workout", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                    IconButton(
                        onClick = { onToggleLockScreenPreview(true) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("timer_lock_screen_preview_button")
                    ) {
                        IronIcon(IronIconType.LOCK, "Lock Screen Live Activity", tint = colors.primaryText, size = 20.dp)
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IronBadge(text = "${state.exerciseName} • ${state.setLabel}")
                    Spacer(modifier = Modifier.height(24.dp))
                    IronRotaryTimerDial(
                        remainingSeconds = state.remainingSeconds,
                        totalSeconds = state.totalSeconds,
                        paused = state.paused,
                        size = 264.dp
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Surface(
                        color = colors.surfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Text(
                            text = state.nextSetPreview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.primaryText,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TimerDeltaPill("-15s", Modifier.weight(1f)) { onAdjustSeconds(-15) }
                        TimerDeltaPill("+15s", Modifier.weight(1f)) { onAdjustSeconds(15) }
                        TimerDeltaPill("+30s", Modifier.weight(1f)) { onAdjustSeconds(30) }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IronSecondaryButton(
                            text = if (state.paused) "Resume" else "Pause",
                            onClick = onTogglePause,
                            modifier = Modifier.weight(1f),
                            testTag = "timer_pause_button"
                        )
                        IronPrimaryButton(
                            text = "Skip",
                            onClick = onSkip,
                            modifier = Modifier.weight(1f),
                            testTag = "timer_skip_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerDeltaPill(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = LocalIronColors.current
    Surface(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = IronMonoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = colors.primaryText
            )
        }
    }
}

@Composable
private fun LockQuickChip(
    label: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(44.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (highlighted) IronWhite else IronWhite.copy(alpha = 0.12f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = IronMonoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = if (highlighted) IronJetBlack else IronWhite
            )
        }
    }
}

/**
 * Dramatic Metallic Gold PR Milestone Celebration Overlay (Zero stock emojis — custom gold trophy artwork).
 */
@Composable
fun PrMilestoneCelebrationDialog(
    celebration: PrMilestoneCelebration,
    onShareToArena: () -> Unit,
    onOpenPrMilestones: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE80A0A0A))
            .clickable(onClick = onDismiss)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF141210),
            border = BorderStroke(1.5.dp, IronGold.copy(alpha = 0.7f)),
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier.padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IronGoldTrophyArtwork(size = 116.dp)

                Text(
                    text = "NEW PR MILESTONE!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = IronGold,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${celebration.exerciseName}\n${String.format(Locale.US, "%.1f", celebration.weightKg)} kg × ${celebration.reps} Rep${if (celebration.reps == 1) "" else "s"}",
                    fontFamily = IronMonoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = IronWhite,
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = IronGold.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, IronGold.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "+${celebration.prType.trophies} Monthly Trophies • ${celebration.prType.label}",
                        style = MaterialTheme.typography.labelLarge,
                        color = IronGold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = IronGold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clickable(onClick = onShareToArena)
                        .testTag("pr_share_to_arena_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Share PR Trophy Card to Arena",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = IronJetBlack
                        )
                    }
                }
                if (onOpenPrMilestones != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = IronWhite.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, IronWhite.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clickable(onClick = onOpenPrMilestones)
                            .testTag("pr_open_milestones_hall_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "View PR Trophy Milestones",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = IronWhite
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = IronWhite.copy(alpha = 0.08f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clickable(onClick = onDismiss)
                        .testTag("pr_dismiss_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Back to Workout",
                            style = MaterialTheme.typography.labelLarge,
                            color = IronWhite
                        )
                    }
                }
            }
        }
    }
}
