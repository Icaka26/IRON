package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExercisePrescription
import com.example.data.WorkoutLog
import com.example.ui.theme.IronMonoFont
import com.example.ui.theme.LocalIronColors
import com.example.ui.theme.MuscleHeatFreshGreen
import com.example.ui.theme.MuscleHeatHighOrange
import com.example.ui.theme.MuscleHeatLightLime
import com.example.ui.theme.MuscleHeatModerateYellow
import com.example.ui.theme.MuscleHeatOvertrainedBlack
import com.example.ui.theme.MuscleHeatPeakRed
import java.util.Locale
import kotlin.math.roundToInt

enum class MuscleGroup(val label: String, val isFront: Boolean) {
    CHEST("Chest", true),
    FRONT_DELTS("Shoulders", true),
    BICEPS("Biceps", true),
    FOREARMS("Forearms", true),
    ABS("Abs", true),
    OBLIQUES("Obliques", true),
    QUADS("Quads", true),
    TRAPS("Traps", false),
    REAR_DELTS("Rear Delts", false),
    UPPER_BACK("Upper Back", false),
    LATS("Lats", false),
    TRICEPS("Triceps", false),
    LOWER_BACK("Lower Back", false),
    GLUTES("Glutes", false),
    HAMSTRINGS("Hamstrings", false),
    CALVES("Calves", false)
}

enum class MuscleVolumeZone(
    val shortLabel: String,
    val scienceCue: String
) {
    FRESH("Fresh • Ready", "Under MEV — primed to train"),
    OPTIMAL("Optimal MAV", "Hypertrophy sweet spot"),
    HIGH("High Stimulus", "Strong overload — fuel & sleep"),
    PEAK_MRV("Peak MRV", "Near max recoverable volume"),
    OVERTRAINED("TOO MUCH", "Exceeds MRV — deload / rest 48–72h")
}

data class MuscleActivation(
    val primary: Set<MuscleGroup>,
    val secondary: Set<MuscleGroup>,
    val intensityMap: Map<MuscleGroup, Float> = emptyMap(),
    val setCounts: Map<MuscleGroup, Int> = emptyMap(),
    val isWeeklyVolume: Boolean = false
) {
    /**
     * Returns 0f (fresh green) -> 0.5f (optimal yellow) -> 0.72f (high orange)
     * -> 0.90f (peak red) -> 1.15f (black / too much overtrained).
     */
    fun intensityOf(group: MuscleGroup): Float {
        intensityMap[group]?.let { return it.coerceIn(0f, 1.25f) }
        return when {
            group in primary -> 0.88f
            group in secondary -> 0.48f
            else -> 0.08f
        }
    }

    fun setsOf(group: MuscleGroup): Int = setCounts[group] ?: when {
        group in primary -> 4
        group in secondary -> 2
        else -> 0
    }

    fun zoneOf(group: MuscleGroup): MuscleVolumeZone {
        val sets = setCounts[group]
        if (sets != null) {
            return if (isWeeklyVolume) {
                when {
                    sets <= 5 -> MuscleVolumeZone.FRESH
                    sets <= 12 -> MuscleVolumeZone.OPTIMAL
                    sets <= 16 -> MuscleVolumeZone.HIGH
                    sets <= 20 -> MuscleVolumeZone.PEAK_MRV
                    else -> MuscleVolumeZone.OVERTRAINED
                }
            } else {
                when {
                    sets <= 2 -> MuscleVolumeZone.FRESH
                    sets <= 5 -> MuscleVolumeZone.OPTIMAL
                    sets <= 8 -> MuscleVolumeZone.HIGH
                    sets <= 10 -> MuscleVolumeZone.PEAK_MRV
                    else -> MuscleVolumeZone.OVERTRAINED
                }
            }
        }
        val t = intensityOf(group)
        return when {
            t >= 1.0f -> MuscleVolumeZone.OVERTRAINED
            t >= 0.82f -> MuscleVolumeZone.PEAK_MRV
            t >= 0.62f -> MuscleVolumeZone.HIGH
            t >= 0.35f -> MuscleVolumeZone.OPTIMAL
            else -> MuscleVolumeZone.FRESH
        }
    }
}

private fun sessionSetsToIntensity(sets: Float): Float = when {
    sets <= 0f -> 0.06f
    sets <= 2f -> 0.14f + (sets / 2f) * 0.18f        // Green / Lime (Fresh)
    sets <= 5f -> 0.38f + ((sets - 2f) / 3f) * 0.20f // Yellow (Optimal session)
    sets <= 8f -> 0.62f + ((sets - 5f) / 3f) * 0.18f // Orange (High stimulus)
    sets <= 10f -> 0.82f + ((sets - 8f) / 2f) * 0.16f // Red (Peak session limit)
    else -> 1.15f                                     // Black (Too Much / junk volume)
}

private fun weeklySetsToIntensity(sets: Float): Float = when {
    sets <= 0f -> 0.06f
    sets <= 5f -> 0.14f + (sets / 5f) * 0.20f          // Green / Lime (Under MEV)
    sets <= 12f -> 0.38f + ((sets - 5f) / 7f) * 0.22f  // Yellow (Optimal MAV)
    sets <= 16f -> 0.62f + ((sets - 12f) / 4f) * 0.18f // Orange (High MAV)
    sets <= 20f -> 0.82f + ((sets - 16f) / 4f) * 0.16f // Red (Peak MRV)
    else -> 1.15f                                      // Black (Too Much / Overtrained)
}

fun musclesForExercise(exerciseName: String): MuscleActivation {
    val n = exerciseName.lowercase(Locale.US)
    return when {
        listOf("incline", "upper chest").any { it in n } -> MuscleActivation(
            primary = setOf(MuscleGroup.CHEST, MuscleGroup.FRONT_DELTS),
            secondary = setOf(MuscleGroup.TRICEPS)
        )
        listOf("bench", "chest", "pec", "fly", "push-up", "pushup", "dip").any { it in n } -> MuscleActivation(
            primary = setOf(MuscleGroup.CHEST),
            secondary = setOf(MuscleGroup.FRONT_DELTS, MuscleGroup.TRICEPS)
        )
        listOf("overhead", "ohp", "military", "shoulder press", "arnold", "lateral raise", "delt").any { it in n } -> MuscleActivation(
            primary = setOf(MuscleGroup.FRONT_DELTS, MuscleGroup.REAR_DELTS),
            secondary = setOf(MuscleGroup.TRICEPS, MuscleGroup.TRAPS)
        )
        listOf("face pull", "rear delt", "reverse fly").any { it in n } -> MuscleActivation(
            primary = setOf(MuscleGroup.REAR_DELTS, MuscleGroup.UPPER_BACK),
            secondary = setOf(MuscleGroup.TRAPS, MuscleGroup.BICEPS)
        )
        listOf("pull-up", "pullup", "chin-up", "pulldown", "lat").any { it in n } -> MuscleActivation(
            primary = setOf(MuscleGroup.LATS, MuscleGroup.UPPER_BACK),
            secondary = setOf(MuscleGroup.BICEPS, MuscleGroup.REAR_DELTS, MuscleGroup.FOREARMS)
        )
        listOf("row", "t-bar", "back").any { it in n } -> MuscleActivation(
            primary = setOf(MuscleGroup.UPPER_BACK, MuscleGroup.LATS),
            secondary = setOf(MuscleGroup.REAR_DELTS, MuscleGroup.BICEPS, MuscleGroup.LOWER_BACK, MuscleGroup.FOREARMS)
        )
        listOf("shrug", "trap").any { it in n } -> MuscleActivation(
            primary = setOf(MuscleGroup.TRAPS),
            secondary = setOf(MuscleGroup.UPPER_BACK, MuscleGroup.FOREARMS)
        )
        listOf("romanian", "rdl", "leg curl", "hamstring", "good morning").any { it in n } -> MuscleActivation(
            primary = setOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES),
            secondary = setOf(MuscleGroup.LOWER_BACK, MuscleGroup.FOREARMS)
        )
        listOf("deadlift").any { it in n } -> MuscleActivation(
            primary = setOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES, MuscleGroup.LOWER_BACK),
            secondary = setOf(MuscleGroup.QUADS, MuscleGroup.TRAPS, MuscleGroup.LATS, MuscleGroup.FOREARMS)
        )
        listOf("squat", "leg press", "lunge", "quad", "extension", "hack").any { it in n } -> MuscleActivation(
            primary = setOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
            secondary = setOf(MuscleGroup.HAMSTRINGS, MuscleGroup.ABS, MuscleGroup.CALVES)
        )
        listOf("hip thrust", "glute").any { it in n } -> MuscleActivation(
            primary = setOf(MuscleGroup.GLUTES),
            secondary = setOf(MuscleGroup.HAMSTRINGS, MuscleGroup.QUADS)
        )
        listOf("calf", "calves").any { it in n } -> MuscleActivation(
            primary = setOf(MuscleGroup.CALVES),
            secondary = setOf(MuscleGroup.HAMSTRINGS)
        )
        listOf("tricep", "pushdown", "skull", "overhead ext", "close grip").any { it in n } -> MuscleActivation(
            primary = setOf(MuscleGroup.TRICEPS),
            secondary = setOf(MuscleGroup.FRONT_DELTS)
        )
        listOf("hammer").any { it in n } -> MuscleActivation(
            primary = setOf(MuscleGroup.BICEPS, MuscleGroup.FOREARMS),
            secondary = emptySet()
        )
        listOf("curl", "bicep").any { it in n } -> MuscleActivation(
            primary = setOf(MuscleGroup.BICEPS),
            secondary = setOf(MuscleGroup.FOREARMS)
        )
        listOf("ab", "crunch", "plank", "core", "leg raise", "russian").any { it in n } -> MuscleActivation(
            primary = setOf(MuscleGroup.ABS, MuscleGroup.OBLIQUES),
            secondary = setOf(MuscleGroup.LOWER_BACK)
        )
        else -> MuscleActivation(
            primary = setOf(MuscleGroup.CHEST, MuscleGroup.QUADS),
            secondary = setOf(MuscleGroup.ABS, MuscleGroup.FRONT_DELTS)
        )
    }
}

fun musclesForPlan(exercises: List<ExercisePrescription>): MuscleActivation {
    if (exercises.isEmpty()) {
        return MuscleActivation(emptySet(), emptySet())
    }
    val rawSets = mutableMapOf<MuscleGroup, Float>()
    val primary = mutableSetOf<MuscleGroup>()
    val secondary = mutableSetOf<MuscleGroup>()
    exercises.forEach { ex ->
        val act = musclesForExercise(ex.name)
        val sets = ex.sets.coerceAtLeast(1).toFloat()
        act.primary.forEach { mg ->
            primary += mg
            rawSets[mg] = (rawSets[mg] ?: 0f) + sets
        }
        act.secondary.forEach { mg ->
            secondary += mg
            rawSets[mg] = (rawSets[mg] ?: 0f) + sets * 0.5f
        }
    }
    val scores = rawSets.mapValues { (_, v) -> sessionSetsToIntensity(v) }
    val setCounts = rawSets.mapValues { (_, v) -> v.roundToInt().coerceAtLeast(1) }
    return MuscleActivation(
        primary = primary,
        secondary = secondary - primary,
        intensityMap = scores,
        setCounts = setCounts,
        isWeeklyVolume = false
    )
}

/**
 * Computes Green-to-Black muscle volume scores from a single workout's completed logs.
 */
fun musclesForSessionLogs(logs: List<WorkoutLog>): MuscleActivation {
    if (logs.isEmpty()) return MuscleActivation(emptySet(), emptySet())
    val rawSets = mutableMapOf<MuscleGroup, Float>()
    val primary = mutableSetOf<MuscleGroup>()
    val secondary = mutableSetOf<MuscleGroup>()
    logs.filter { it.completed }.forEach { log ->
        val act = musclesForExercise(log.exerciseName)
        act.primary.forEach { mg ->
            primary += mg
            rawSets[mg] = (rawSets[mg] ?: 0f) + 1f
        }
        act.secondary.forEach { mg ->
            secondary += mg
            rawSets[mg] = (rawSets[mg] ?: 0f) + 0.5f
        }
    }
    val scores = rawSets.mapValues { (_, v) -> sessionSetsToIntensity(v) }
    val setCounts = rawSets.mapValues { (_, v) -> v.roundToInt().coerceAtLeast(1) }
    return MuscleActivation(
        primary = primary,
        secondary = secondary - primary,
        intensityMap = scores,
        setCounts = setCounts,
        isWeeklyVolume = false
    )
}

/**
 * Computes rolling 7-day science-based hypertrophy volume (MEV -> MAV -> MRV -> Overtrained Black)
 * across all muscle groups using real logged sets (primary = 1.0 set, secondary = 0.5 fractional set).
 */
fun musclesForWeeklyLogs(
    logs: List<WorkoutLog>,
    fallbackPlanExercises: List<ExercisePrescription> = emptyList()
): MuscleActivation {
    val sevenDaysAgoMs = System.currentTimeMillis() - 7L * 86_400_000L
    val recentLogs = logs.filter { log ->
        log.completed && ((log.createdAt?.toDate()?.time ?: System.currentTimeMillis()) >= sevenDaysAgoMs)
    }
    if (recentLogs.isEmpty() && fallbackPlanExercises.isNotEmpty()) {
        return musclesForPlan(fallbackPlanExercises)
    }
    if (recentLogs.isEmpty()) {
        return MuscleActivation(emptySet(), emptySet(), isWeeklyVolume = true)
    }
    val rawSets = mutableMapOf<MuscleGroup, Float>()
    val primary = mutableSetOf<MuscleGroup>()
    val secondary = mutableSetOf<MuscleGroup>()
    recentLogs.forEach { log ->
        val act = musclesForExercise(log.exerciseName)
        act.primary.forEach { mg ->
            primary += mg
            rawSets[mg] = (rawSets[mg] ?: 0f) + 1f
        }
        act.secondary.forEach { mg ->
            secondary += mg
            rawSets[mg] = (rawSets[mg] ?: 0f) + 0.5f
        }
    }
    val scores = rawSets.mapValues { (_, v) -> weeklySetsToIntensity(v) }
    val setCounts = rawSets.mapValues { (_, v) -> v.roundToInt().coerceAtLeast(1) }
    return MuscleActivation(
        primary = primary,
        secondary = secondary - primary,
        intensityMap = scores,
        setCounts = setCounts,
        isWeeklyVolume = true
    )
}

/**
 * Maps intensity onto the science-based Green -> Yellow -> Orange -> Red -> Black (Too Much) spectrum.
 */
fun muscleHeatColor(intensity: Float, isDark: Boolean): Color {
    return when {
        intensity >= 1.0f -> MuscleHeatOvertrainedBlack
        intensity >= 0.82f -> MuscleHeatPeakRed
        intensity >= 0.62f -> MuscleHeatHighOrange
        intensity >= 0.38f -> MuscleHeatModerateYellow.copy(alpha = if (isDark) 0.88f else 0.90f)
        intensity >= 0.16f -> MuscleHeatLightLime.copy(alpha = if (isDark) 0.76f else 0.82f)
        else -> MuscleHeatFreshGreen.copy(alpha = if (isDark) 0.42f else 0.36f)
    }
}

/**
 * Precision Front & Back Anatomical Muscle Heatmap Card for Plans, Exercise Details, and Post-Workout Summaries.
 * Uses Green -> Yellow -> Orange -> Red -> Black (Overtrained / Too Much) shading + science-based set statistics.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnatomicalMuscleMapCard(
    activation: MuscleActivation,
    title: String = "Muscle Intensity Heatmap",
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    figureHeight: Dp = 186.dp,
    compact: Boolean = false
) {
    val colors = LocalIronColors.current
    val baseOutline = if (colors.isDark) Color(0xFF3A4050) else Color(0xFFCBD2DF)
    val bodyShell = if (colors.isDark) Color(0xFF1A1D24) else Color(0xFFF2F4F8)

    val rankedMuscles = (activation.primary + activation.secondary)
        .distinct()
        .sortedByDescending { activation.intensityOf(it) }
    val overtrainedMuscles = rankedMuscles.filter { activation.zoneOf(it) == MuscleVolumeZone.OVERTRAINED }
    val mrvCap = if (activation.isWeeklyVolume) 20f else 10f

    IronCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.primaryText
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                }
            }
            // Green -> Yellow -> Orange -> Red -> Black (Too Much) Legend Bar
            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .width(114.dp)
                        .height(8.dp)
                        .clip(CircleShape)
                        .border(0.6.dp, colors.border, CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MuscleHeatFreshGreen,
                                    MuscleHeatModerateYellow,
                                    MuscleHeatHighOrange,
                                    MuscleHeatPeakRed,
                                    MuscleHeatOvertrainedBlack
                                )
                            )
                        )
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    modifier = Modifier.width(114.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Fresh", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = MuscleHeatFreshGreen, fontWeight = FontWeight.SemiBold)
                    Text("MAV", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = colors.secondaryText)
                    Text("Too Much", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = colors.primaryText, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surfaceSubtle)
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnatomicalBodyFigure(
                    isFront = true,
                    activation = activation,
                    isDark = colors.isDark,
                    bodyShell = bodyShell,
                    baseOutline = baseOutline,
                    modifier = Modifier
                        .width(figureHeight * 0.62f)
                        .height(figureHeight)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "FRONT",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = colors.secondaryText
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnatomicalBodyFigure(
                    isFront = false,
                    activation = activation,
                    isDark = colors.isDark,
                    bodyShell = bodyShell,
                    baseOutline = baseOutline,
                    modifier = Modifier
                        .width(figureHeight * 0.62f)
                        .height(figureHeight)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "BACK",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = colors.secondaryText
                )
            }
        }

        if (!compact && rankedMuscles.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))

            if (overtrainedMuscles.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MuscleHeatOvertrainedBlack,
                    border = BorderStroke(1.dp, MuscleHeatPeakRed),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IronIcon(IronIconType.WARNING, "Overtraining alert", size = 15.dp, tint = MuscleHeatPeakRed)
                        Text(
                            text = "Overtraining Zone (${overtrainedMuscles.joinToString { it.label }}): Exceeds science MRV — deload or rest 48–72h.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            lineHeight = 15.sp
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (activation.isWeeklyVolume) "SCIENCE VOLUME (7-DAY SETS HIT)" else "SESSION VOLUME LOAD (SETS HIT)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    color = colors.secondaryText
                )
                Text(
                    text = if (activation.isWeeklyVolume) "Target: 10–20/wk" else "Sweet spot: 3–8/session",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = colors.subtleText
                )
            }

            Spacer(Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                rankedMuscles.take(6).forEach { mg ->
                    val heat = activation.intensityOf(mg)
                    val setsHit = activation.setsOf(mg)
                    val zone = activation.zoneOf(mg)
                    val heatColor = muscleHeatColor(heat, colors.isDark)
                    val isBlack = zone == MuscleVolumeZone.OVERTRAINED
                    val fillFraction = (setsHit / mrvCap).coerceIn(0.08f, 1f)

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceSubtle,
                        border = BorderStroke(
                            1.dp,
                            if (isBlack) MuscleHeatPeakRed else colors.border
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(heatColor)
                                            .then(
                                                if (isBlack) Modifier.border(1.dp, MuscleHeatPeakRed, CircleShape)
                                                else Modifier
                                            )
                                    )
                                    Text(
                                        text = mg.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.primaryText
                                    )
                                    Text(
                                        text = "$setsHit sets",
                                        fontFamily = IronMonoFont,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.secondaryText
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isBlack) MuscleHeatOvertrainedBlack else heatColor.copy(alpha = 0.16f),
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (isBlack) MuscleHeatPeakRed else heatColor.copy(alpha = 0.65f)
                                    )
                                ) {
                                    Text(
                                        text = zone.shortLabel,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isBlack) Color.White else colors.primaryText,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(5.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(colors.border.copy(alpha = 0.65f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fillFraction)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(heatColor)
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = zone.scienceCue,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = colors.secondaryText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnatomicalBodyFigure(
    isFront: Boolean,
    activation: MuscleActivation,
    isDark: Boolean,
    bodyShell: Color,
    baseOutline: Color,
    modifier: Modifier = Modifier
) {
    fun muscleFill(mg: MuscleGroup): Color = muscleHeatColor(activation.intensityOf(mg), isDark)

    fun muscleStroke(mg: MuscleGroup): Color {
        val intensity = activation.intensityOf(mg)
        return when {
            intensity >= 1.0f -> MuscleHeatPeakRed
            intensity >= 0.75f -> Color(0xFFB91C1C)
            intensity >= 0.45f -> Color(0xFFB45309)
            else -> baseOutline
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val thin = Stroke(width = (w * 0.014f).coerceAtLeast(1.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Head & Neck (monochrome anatomical silhouette)
        drawOval(
            color = bodyShell,
            topLeft = Offset(w * 0.39f, h * 0.02f),
            size = Size(w * 0.22f, h * 0.105f)
        )
        drawOval(
            color = baseOutline,
            topLeft = Offset(w * 0.39f, h * 0.02f),
            size = Size(w * 0.22f, h * 0.105f),
            style = thin
        )
        // Neck
        drawRoundRect(
            color = bodyShell,
            topLeft = Offset(w * 0.445f, h * 0.118f),
            size = Size(w * 0.11f, h * 0.045f),
            cornerRadius = CornerRadius(w * 0.03f)
        )

        // Base torso silhouette shell
        val torsoShell = Path().apply {
            moveTo(w * 0.26f, h * 0.17f)
            lineTo(w * 0.74f, h * 0.17f)
            cubicTo(w * 0.73f, h * 0.31f, w * 0.67f, h * 0.40f, w * 0.67f, h * 0.48f)
            lineTo(w * 0.70f, h * 0.55f)
            lineTo(w * 0.30f, h * 0.55f)
            lineTo(w * 0.33f, h * 0.48f)
            cubicTo(w * 0.33f, h * 0.40f, w * 0.27f, h * 0.31f, w * 0.26f, h * 0.17f)
            close()
        }
        drawPath(torsoShell, bodyShell)
        drawPath(torsoShell, baseOutline, style = thin)

        // Hands & Feet subtle anchors
        drawOval(bodyShell, Offset(w * 0.07f, h * 0.47f), Size(w * 0.08f, h * 0.06f))
        drawOval(bodyShell, Offset(w * 0.85f, h * 0.47f), Size(w * 0.08f, h * 0.06f))
        drawOval(bodyShell, Offset(w * 0.29f, h * 0.935f), Size(w * 0.14f, h * 0.045f))
        drawOval(bodyShell, Offset(w * 0.57f, h * 0.935f), Size(w * 0.14f, h * 0.045f))

        if (isFront) {
            // --- FRONT ANATOMY ---
            drawSymmetricMuscle(w, h, muscleFill(MuscleGroup.FRONT_DELTS), muscleStroke(MuscleGroup.FRONT_DELTS), thin) { side ->
                Path().apply {
                    val sx = if (side < 0) 0.25f else 0.75f
                    val ox = if (side < 0) 0.15f else 0.85f
                    val ix = if (side < 0) 0.31f else 0.69f
                    moveTo(w * ix, h * 0.165f)
                    cubicTo(w * sx, h * 0.16f, w * ox, h * 0.195f, w * ox, h * 0.265f)
                    cubicTo(w * sx, h * 0.275f, w * ix, h * 0.24f, w * ix, h * 0.165f)
                    close()
                }
            }

            drawSymmetricMuscle(w, h, muscleFill(MuscleGroup.CHEST), muscleStroke(MuscleGroup.CHEST), thin) { side ->
                Path().apply {
                    val mid = if (side < 0) 0.49f else 0.51f
                    val out = if (side < 0) 0.29f else 0.71f
                    val topOut = if (side < 0) 0.32f else 0.68f
                    moveTo(w * mid, h * 0.185f)
                    lineTo(w * topOut, h * 0.185f)
                    cubicTo(w * out, h * 0.21f, w * out, h * 0.275f, w * (if (side < 0) 0.34f else 0.66f), h * 0.295f)
                    lineTo(w * mid, h * 0.29f)
                    close()
                }
            }

            drawSymmetricMuscle(w, h, muscleFill(MuscleGroup.BICEPS), muscleStroke(MuscleGroup.BICEPS), thin) { side ->
                val x = if (side < 0) w * 0.145f else w * 0.755f
                Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = x, top = h * 0.265f,
                            right = x + w * 0.10f, bottom = h * 0.385f,
                            cornerRadius = CornerRadius(w * 0.045f)
                        )
                    )
                }
            }

            drawSymmetricMuscle(w, h, muscleFill(MuscleGroup.FOREARMS), muscleStroke(MuscleGroup.FOREARMS), thin) { side ->
                val x = if (side < 0) w * 0.095f else w * 0.815f
                Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = x, top = h * 0.385f,
                            right = x + w * 0.09f, bottom = h * 0.485f,
                            cornerRadius = CornerRadius(w * 0.04f)
                        )
                    )
                }
            }

            drawSymmetricMuscle(w, h, muscleFill(MuscleGroup.OBLIQUES), muscleStroke(MuscleGroup.OBLIQUES), thin) { side ->
                Path().apply {
                    val outTop = if (side < 0) 0.31f else 0.69f
                    val inTop = if (side < 0) 0.40f else 0.60f
                    val outBot = if (side < 0) 0.34f else 0.66f
                    val inBot = if (side < 0) 0.41f else 0.59f
                    moveTo(w * outTop, h * 0.305f)
                    lineTo(w * inTop, h * 0.305f)
                    lineTo(w * inBot, h * 0.475f)
                    lineTo(w * outBot, h * 0.46f)
                    close()
                }
            }

            val absFill = muscleFill(MuscleGroup.ABS)
            val absStroke = muscleStroke(MuscleGroup.ABS)
            for (row in 0 until 3) {
                val topY = h * (0.31f + row * 0.056f)
                val blockH = h * 0.046f
                drawRoundRect(absFill, Offset(w * 0.415f, topY), Size(w * 0.076f, blockH), CornerRadius(w * 0.018f))
                drawRoundRect(absStroke, Offset(w * 0.415f, topY), Size(w * 0.076f, blockH), CornerRadius(w * 0.018f), style = thin)
                drawRoundRect(absFill, Offset(w * 0.509f, topY), Size(w * 0.076f, blockH), CornerRadius(w * 0.018f))
                drawRoundRect(absStroke, Offset(w * 0.509f, topY), Size(w * 0.076f, blockH), CornerRadius(w * 0.018f), style = thin)
            }

            drawSymmetricMuscle(w, h, muscleFill(MuscleGroup.QUADS), muscleStroke(MuscleGroup.QUADS), thin) { side ->
                Path().apply {
                    val outer = if (side < 0) 0.295f else 0.705f
                    val inner = if (side < 0) 0.485f else 0.515f
                    val kneeOut = if (side < 0) 0.32f else 0.68f
                    val kneeIn = if (side < 0) 0.455f else 0.545f
                    moveTo(w * outer, h * 0.535f)
                    lineTo(w * inner, h * 0.545f)
                    cubicTo(w * inner, h * 0.64f, w * kneeIn, h * 0.70f, w * kneeIn, h * 0.735f)
                    lineTo(w * kneeOut, h * 0.735f)
                    cubicTo(w * (if (side < 0) 0.28f else 0.72f), h * 0.66f, w * outer, h * 0.59f, w * outer, h * 0.535f)
                    close()
                }
            }

            drawSymmetricMuscle(w, h, muscleFill(MuscleGroup.CALVES), muscleStroke(MuscleGroup.CALVES), thin) { side ->
                val x = if (side < 0) w * 0.325f else w * 0.565f
                Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = x, top = h * 0.755f,
                            right = x + w * 0.11f, bottom = h * 0.925f,
                            cornerRadius = CornerRadius(w * 0.05f)
                        )
                    )
                }
            }
        } else {
            // --- BACK ANATOMY ---
            val trapsPath = Path().apply {
                moveTo(w * 0.50f, h * 0.135f)
                lineTo(w * 0.67f, h * 0.185f)
                lineTo(w * 0.50f, h * 0.295f)
                lineTo(w * 0.33f, h * 0.185f)
                close()
            }
            drawPath(trapsPath, muscleFill(MuscleGroup.TRAPS))
            drawPath(trapsPath, muscleStroke(MuscleGroup.TRAPS), style = thin)

            drawSymmetricMuscle(w, h, muscleFill(MuscleGroup.REAR_DELTS), muscleStroke(MuscleGroup.REAR_DELTS), thin) { side ->
                Path().apply {
                    val ix = if (side < 0) 0.32f else 0.68f
                    val ox = if (side < 0) 0.155f else 0.845f
                    moveTo(w * ix, h * 0.175f)
                    cubicTo(w * ox, h * 0.175f, w * ox, h * 0.245f, w * (if (side < 0) 0.21f else 0.79f), h * 0.265f)
                    lineTo(w * ix, h * 0.245f)
                    close()
                }
            }

            val upperBackPath = Path().apply {
                moveTo(w * 0.35f, h * 0.22f)
                lineTo(w * 0.65f, h * 0.22f)
                lineTo(w * 0.60f, h * 0.335f)
                lineTo(w * 0.40f, h * 0.335f)
                close()
            }
            drawPath(upperBackPath, muscleFill(MuscleGroup.UPPER_BACK))
            drawPath(upperBackPath, muscleStroke(MuscleGroup.UPPER_BACK), style = thin)

            drawSymmetricMuscle(w, h, muscleFill(MuscleGroup.LATS), muscleStroke(MuscleGroup.LATS), thin) { side ->
                Path().apply {
                    val out = if (side < 0) 0.27f else 0.73f
                    val midIn = if (side < 0) 0.41f else 0.59f
                    val low = if (side < 0) 0.35f else 0.65f
                    moveTo(w * out, h * 0.255f)
                    lineTo(w * midIn, h * 0.295f)
                    lineTo(w * midIn, h * 0.415f)
                    lineTo(w * low, h * 0.42f)
                    cubicTo(w * (if (side < 0) 0.28f else 0.72f), h * 0.36f, w * out, h * 0.30f, w * out, h * 0.255f)
                    close()
                }
            }

            val lowerBack = Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = w * 0.405f, top = h * 0.365f,
                        right = w * 0.595f, bottom = h * 0.485f,
                        cornerRadius = CornerRadius(w * 0.04f)
                    )
                )
            }
            drawPath(lowerBack, muscleFill(MuscleGroup.LOWER_BACK))
            drawPath(lowerBack, muscleStroke(MuscleGroup.LOWER_BACK), style = thin)

            drawSymmetricMuscle(w, h, muscleFill(MuscleGroup.TRICEPS), muscleStroke(MuscleGroup.TRICEPS), thin) { side ->
                val x = if (side < 0) w * 0.145f else w * 0.755f
                Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = x, top = h * 0.265f,
                            right = x + w * 0.10f, bottom = h * 0.385f,
                            cornerRadius = CornerRadius(w * 0.045f)
                        )
                    )
                }
            }

            drawSymmetricMuscle(w, h, muscleFill(MuscleGroup.FOREARMS), muscleStroke(MuscleGroup.FOREARMS), thin) { side ->
                val x = if (side < 0) w * 0.095f else w * 0.815f
                Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = x, top = h * 0.385f,
                            right = x + w * 0.09f, bottom = h * 0.485f,
                            cornerRadius = CornerRadius(w * 0.04f)
                        )
                    )
                }
            }

            drawSymmetricMuscle(w, h, muscleFill(MuscleGroup.GLUTES), muscleStroke(MuscleGroup.GLUTES), thin) { side ->
                val x = if (side < 0) w * 0.305f else w * 0.508f
                Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = x, top = h * 0.495f,
                            right = x + w * 0.188f, bottom = h * 0.595f,
                            cornerRadius = CornerRadius(w * 0.075f)
                        )
                    )
                }
            }

            drawSymmetricMuscle(w, h, muscleFill(MuscleGroup.HAMSTRINGS), muscleStroke(MuscleGroup.HAMSTRINGS), thin) { side ->
                val x = if (side < 0) w * 0.315f else w * 0.535f
                Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = x, top = h * 0.605f,
                            right = x + w * 0.15f, bottom = h * 0.745f,
                            cornerRadius = CornerRadius(w * 0.06f)
                        )
                    )
                }
            }

            drawSymmetricMuscle(w, h, muscleFill(MuscleGroup.CALVES), muscleStroke(MuscleGroup.CALVES), thin) { side ->
                Path().apply {
                    val cx = if (side < 0) 0.38f else 0.62f
                    moveTo(w * cx, h * 0.755f)
                    cubicTo(w * (cx + 0.07f), h * 0.785f, w * (cx + 0.055f), h * 0.875f, w * cx, h * 0.925f)
                    cubicTo(w * (cx - 0.055f), h * 0.875f, w * (cx - 0.07f), h * 0.785f, w * cx, h * 0.755f)
                    close()
                }
            }
        }
    }
}

private fun DrawScope.drawSymmetricMuscle(
    w: Float,
    h: Float,
    fill: Color,
    strokeColor: Color,
    stroke: Stroke,
    builder: (side: Int) -> Path
) {
    @Suppress("UNUSED_VARIABLE") val unusedW = w
    @Suppress("UNUSED_VARIABLE") val unusedH = h
    val left = builder(-1)
    drawPath(left, fill)
    drawPath(left, strokeColor, style = stroke)
    val right = builder(1)
    drawPath(right, fill)
    drawPath(right, strokeColor, style = stroke)
}
