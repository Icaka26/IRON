package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BadgeShapeKind
import com.example.data.IronTrophyKind
import com.example.data.MealItem
import com.example.data.PrType
import com.example.data.UserProfile
import com.example.data.WorkoutLog
import com.example.data.effectiveFoodWaterLiters
import com.example.data.estimateOneRepMaxKg
import com.example.data.formatHydrationVolume
import com.example.data.formatWeight
import com.example.data.normalizeExerciseKey
import com.example.ui.theme.IronJetBlack
import com.example.ui.theme.IronMonoFont
import com.example.ui.theme.IronWhite
import com.example.ui.theme.LocalIronColors
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class ExercisePersonalRecord(
    val exerciseKey: String,
    val exerciseName: String,
    val bestWeightKg: Double,
    val bestRepsAtPeak: Int,
    val estimated1RmKg: Double,
    val startWeightKg: Double,
    val upgradeDeltaKg: Double,
    val totalPrEvents: Int,
    val totalSetsLogged: Int,
    val bestDateLabel: String,
    val latestPrType: PrType
)

data class TrackedMilestoneBadge(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val requirement: String,
    val shape: BadgeShapeKind,
    val trophyKind: IronTrophyKind? = null,
    val unlocked: Boolean,
    val progressFraction: Float,
    val progressText: String,
    val shortChipLabel: String,
    val isPinnable: Boolean = true
)

data class CategoryMasteryProgress(
    val category: String,
    val unlockedCount: Int,
    val totalCount: Int,
    val fraction: Float
)

/**
 * Aggregates real Personal Records per exercise directly from the user's completed workout logs.
 */
fun computeExercisePersonalRecords(logs: List<WorkoutLog>): List<ExercisePersonalRecord> {
    val completed = logs.filter { it.completed && it.exerciseName.isNotBlank() && it.weightKg > 0.0 }
    if (completed.isEmpty()) return emptyList()

    val dateFmt = SimpleDateFormat("MMM d, yyyy", Locale.US)

    return completed
        .groupBy { normalizeExerciseKey(it.exerciseName) }
        .mapNotNull { (key, exLogs) ->
            if (key.isBlank()) return@mapNotNull null
            val chronological = exLogs.sortedBy { it.createdAt?.seconds ?: 0L }
            val startWeight = chronological.first().weightKg
            val bestLoadLog = exLogs.maxWithOrNull(compareBy<WorkoutLog> { it.weightKg }.thenBy { it.reps })
                ?: return@mapNotNull null
            val best1RmLog = exLogs.maxByOrNull { estimateOneRepMaxKg(it.weightKg, it.reps) } ?: bestLoadLog
            val est1Rm = estimateOneRepMaxKg(best1RmLog.weightKg, best1RmLog.reps)
            val upgradeDelta = ((bestLoadLog.weightKg - startWeight).coerceAtLeast(0.0) * 10.0).roundToInt() / 10.0
            val prCount = exLogs.count { it.prType != PrType.NONE.name }.coerceAtLeast(1)
            val dateLabel = bestLoadLog.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Recent"
            val latestPr = exLogs.firstOrNull { it.prType != PrType.NONE.name }?.let { PrType.fromRaw(it.prType) }
                ?: PrType.WEIGHT_PR

            ExercisePersonalRecord(
                exerciseKey = key,
                exerciseName = chronological.last().exerciseName,
                bestWeightKg = bestLoadLog.weightKg,
                bestRepsAtPeak = bestLoadLog.reps,
                estimated1RmKg = est1Rm,
                startWeightKg = startWeight,
                upgradeDeltaKg = upgradeDelta,
                totalPrEvents = prCount,
                totalSetsLogged = exLogs.size,
                bestDateLabel = dateLabel,
                latestPrType = latestPr
            )
        }
        .sortedByDescending { it.estimated1RmKg }
}

/**
 * Computes real progress tracking for all 6 PR Trophies and 25 Milestone Badges (31 tracked achievements).
 */
fun computeTrackedMilestones(
    profile: UserProfile,
    logs: List<WorkoutLog>,
    meals: List<MealItem> = emptyList()
): List<TrackedMilestoneBadge> {
    val unit = profile.unitSystem
    val completed = logs.filter { it.completed && it.weightKg > 0.0 }
    val maxSingleLoad = completed.maxOfOrNull { it.weightKg } ?: 0.0
    val best1Rm = completed.maxOfOrNull { estimateOneRepMaxKg(it.weightKg, it.reps) } ?: 0.0
    val peakStrength = maxOf(maxSingleLoad, best1Rm)
    val totalSets = completed.size
    val totalVolumeKg = completed.sumOf { it.weightKg * it.reps }.roundToInt()
    val maxSessionVolume = completed
        .groupBy { (it.createdAt?.seconds ?: 0L) / 86400L }
        .values
        .maxOfOrNull { dayLogs -> dayLogs.sumOf { it.weightKg * it.reps }.roundToInt() } ?: 0
    val uniqueDays = completed
        .map { (it.createdAt?.seconds ?: 0L) / 86400L }
        .distinct()
        .size
        .coerceAtLeast(profile.streakDays)
    val distinctExercises = completed.map { normalizeExerciseKey(it.exerciseName) }.distinct().size
    val eatenMealsCount = meals.count { it.eaten }
    val hydrationLiters = profile.waterLiters + effectiveFoodWaterLiters(meals)
    val prCount = logs.count { it.completed && it.prType != PrType.NONE.name }.coerceAtLeast(profile.lifetimeTrophies)
    val weightPrCount = logs.count { it.completed && it.prType == PrType.WEIGHT_PR.name }
        .coerceAtLeast(if (profile.totalLiftUpgradeKg >= 15.0) 3 else 0)

    fun frac(current: Double, target: Double): Float =
        if (target <= 0.0) 1f else (current / target).toFloat().coerceIn(0f, 1f)

    fun fracInt(current: Int, target: Int): Float =
        if (target <= 0) 1f else (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)

    return listOf(
        // --- 6 CORE PR TROPHIES ---
        TrackedMilestoneBadge(
            id = "trophy_bronze",
            title = "Bronze Trophy",
            subtitle = "First strength milestone forged",
            category = "Trophies",
            requirement = "Earn 1+ PR Trophy or complete 1 session",
            shape = BadgeShapeKind.SHIELD,
            trophyKind = IronTrophyKind.BRONZE,
            unlocked = prCount >= 1 || uniqueDays >= 1,
            progressFraction = fracInt(maxOf(prCount, uniqueDays), 1),
            progressText = "${maxOf(prCount, uniqueDays).coerceAtMost(1)} / 1 PR",
            shortChipLabel = "Bronze PR",
            isPinnable = false
        ),
        TrackedMilestoneBadge(
            id = "trophy_silver",
            title = "Silver Trophy",
            subtitle = "Consistent personal record breaker",
            category = "Trophies",
            requirement = "Earn 5+ PR Trophies",
            shape = BadgeShapeKind.SHIELD,
            trophyKind = IronTrophyKind.SILVER,
            unlocked = prCount >= 5,
            progressFraction = fracInt(prCount, 5),
            progressText = "${prCount.coerceAtMost(5)} / 5 PRs",
            shortChipLabel = "Silver PR",
            isPinnable = false
        ),
        TrackedMilestoneBadge(
            id = "trophy_gold",
            title = "Gold Trophy",
            subtitle = "Arena podium contender",
            category = "Trophies",
            requirement = "Earn 12+ PR Trophies",
            shape = BadgeShapeKind.SHIELD,
            trophyKind = IronTrophyKind.GOLD,
            unlocked = prCount >= 12,
            progressFraction = fracInt(prCount, 12),
            progressText = "${prCount.coerceAtMost(12)} / 12 PRs",
            shortChipLabel = "Gold PR",
            isPinnable = false
        ),
        TrackedMilestoneBadge(
            id = "trophy_iron_anvil",
            title = "Iron PR Anvil",
            subtitle = "Forged heavy Weight PR mastery",
            category = "Trophies",
            requirement = "Break 3+ Weight PRs or +15 kg gain",
            shape = BadgeShapeKind.SHIELD,
            trophyKind = IronTrophyKind.IRON_PR_ANVIL,
            unlocked = weightPrCount >= 3 || profile.totalLiftUpgradeKg >= 15.0,
            progressFraction = fracInt(weightPrCount, 3),
            progressText = "${weightPrCount.coerceAtMost(3)} / 3 Weight PRs",
            shortChipLabel = "Iron Anvil",
            isPinnable = false
        ),
        TrackedMilestoneBadge(
            id = "trophy_3_star",
            title = "3-Star Trophy",
            subtitle = "Monthly progression elite",
            category = "Trophies",
            requirement = "14+ day streak & 20+ PRs",
            shape = BadgeShapeKind.STAR,
            trophyKind = IronTrophyKind.THREE_STAR,
            unlocked = profile.streakDays >= 14 && prCount >= 20,
            progressFraction = ((fracInt(profile.streakDays, 14) + fracInt(prCount, 20)) / 2f),
            progressText = "${profile.streakDays}/14d • $prCount/20 PRs",
            shortChipLabel = "3-Star",
            isPinnable = false
        ),
        TrackedMilestoneBadge(
            id = "trophy_5_star",
            title = "5-Star Master",
            subtitle = "Grandmaster of IRON strength",
            category = "Trophies",
            requirement = "30+ day streak & 50+ PRs",
            shape = BadgeShapeKind.STAR,
            trophyKind = IronTrophyKind.FIVE_STAR_MASTER,
            unlocked = profile.streakDays >= 30 && prCount >= 50,
            progressFraction = ((fracInt(profile.streakDays, 30) + fracInt(prCount, 50)) / 2f),
            progressText = "${profile.streakDays}/30d • $prCount/50 PRs",
            shortChipLabel = "5-Star",
            isPinnable = false
        ),

        // --- STRENGTH SHIELDS & MEDALS (6) ---
        TrackedMilestoneBadge(
            id = "badge_first_iron",
            title = "First Iron",
            subtitle = "Complete your first working set",
            category = "Strength",
            requirement = "Log 1 completed working set",
            shape = BadgeShapeKind.SHIELD,
            unlocked = totalSets >= 1,
            progressFraction = fracInt(totalSets, 1),
            progressText = "${totalSets.coerceAtMost(1)} / 1 set",
            shortChipLabel = "First Iron"
        ),
        TrackedMilestoneBadge(
            id = "club_60kg",
            title = "60 KG Plate",
            subtitle = "Break the 60 kg / 135 lb barrier",
            category = "Strength",
            requirement = "Lift ${formatWeight(60.0, unit, 0)} or higher",
            shape = BadgeShapeKind.SHIELD,
            unlocked = maxSingleLoad >= 60.0,
            progressFraction = frac(maxSingleLoad, 60.0),
            progressText = "${formatWeight(maxSingleLoad.coerceAtMost(60.0), unit, 0)} / ${formatWeight(60.0, unit, 0)}",
            shortChipLabel = "60 KG"
        ),
        TrackedMilestoneBadge(
            id = "club_100kg",
            title = "100 KG Club",
            subtitle = "Join the triple-digit iron club",
            category = "Strength",
            requirement = "Hit ${formatWeight(100.0, unit, 0)} load or est. 1RM",
            shape = BadgeShapeKind.SHIELD,
            unlocked = peakStrength >= 100.0,
            progressFraction = frac(peakStrength, 100.0),
            progressText = "${formatWeight(peakStrength.coerceAtMost(100.0), unit, 0)} / ${formatWeight(100.0, unit, 0)}",
            shortChipLabel = "100 KG Club"
        ),
        TrackedMilestoneBadge(
            id = "club_140kg",
            title = "140 KG Titan",
            subtitle = "Three-plate compound dominance",
            category = "Strength",
            requirement = "Hit ${formatWeight(140.0, unit, 0)} load or est. 1RM",
            shape = BadgeShapeKind.SHIELD,
            unlocked = peakStrength >= 140.0,
            progressFraction = frac(peakStrength, 140.0),
            progressText = "${formatWeight(peakStrength.coerceAtMost(140.0), unit, 0)} / ${formatWeight(140.0, unit, 0)}",
            shortChipLabel = "140 KG"
        ),
        TrackedMilestoneBadge(
            id = "club_180kg",
            title = "180 KG Apex",
            subtitle = "Four-plate apex strength tier",
            category = "Strength",
            requirement = "Hit ${formatWeight(180.0, unit, 0)} load or est. 1RM",
            shape = BadgeShapeKind.SHIELD,
            unlocked = peakStrength >= 180.0,
            progressFraction = frac(peakStrength, 180.0),
            progressText = "${formatWeight(peakStrength.coerceAtMost(180.0), unit, 0)} / ${formatWeight(180.0, unit, 0)}",
            shortChipLabel = "180 KG"
        ),
        TrackedMilestoneBadge(
            id = "all_time_1rm",
            title = "All-Time 1RM",
            subtitle = if (best1Rm > 0.0) "Verified peak ${formatWeight(best1Rm, unit)}" else "Establish your verified peak 1RM",
            category = "Strength",
            requirement = "Complete any weighted working set",
            shape = BadgeShapeKind.MEDAL,
            unlocked = best1Rm > 0.0,
            progressFraction = if (best1Rm > 0.0) 1f else 0f,
            progressText = if (best1Rm > 0.0) formatWeight(best1Rm, unit) else "0 / 1 lift",
            shortChipLabel = if (best1Rm > 0.0) "${best1Rm.roundToInt()}kg 1RM" else "1RM Medal"
        ),

        // --- CONSISTENCY & STREAK STARS (6) ---
        TrackedMilestoneBadge(
            id = "streak_3d",
            title = "3-Day Spark",
            subtitle = "Ignite early training momentum",
            category = "Streak",
            requirement = "Reach a 3-day active streak",
            shape = BadgeShapeKind.STAR,
            unlocked = profile.streakDays >= 3,
            progressFraction = fracInt(profile.streakDays, 3),
            progressText = "${profile.streakDays.coerceAtMost(3)} / 3 days",
            shortChipLabel = "3d Streak"
        ),
        TrackedMilestoneBadge(
            id = "streak_7d",
            title = "7-Day Rhythm",
            subtitle = "A full disciplined week locked in",
            category = "Streak",
            requirement = "Reach a 7-day active streak",
            shape = BadgeShapeKind.STAR,
            unlocked = profile.streakDays >= 7,
            progressFraction = fracInt(profile.streakDays, 7),
            progressText = "${profile.streakDays.coerceAtMost(7)} / 7 days",
            shortChipLabel = "7d Streak"
        ),
        TrackedMilestoneBadge(
            id = "session_streak",
            title = "10-Session Streak",
            subtitle = "Double-digit training consistency",
            category = "Streak",
            requirement = "Complete 10 training sessions",
            shape = BadgeShapeKind.STAR,
            unlocked = uniqueDays >= 10,
            progressFraction = fracInt(uniqueDays, 10),
            progressText = "${uniqueDays.coerceAtMost(10)} / 10 sessions",
            shortChipLabel = "10 Sessions"
        ),
        TrackedMilestoneBadge(
            id = "streak_21d",
            title = "21-Day Habit",
            subtitle = "Training forged into daily identity",
            category = "Streak",
            requirement = "Reach a 21-day iron streak",
            shape = BadgeShapeKind.STAR,
            unlocked = profile.streakDays >= 21,
            progressFraction = fracInt(profile.streakDays, 21),
            progressText = "${profile.streakDays.coerceAtMost(21)} / 21 days",
            shortChipLabel = "21d Habit"
        ),
        TrackedMilestoneBadge(
            id = "streak_30d",
            title = "30-Day Unbroken",
            subtitle = "One full month unbroken",
            category = "Streak",
            requirement = "Reach a 30-day unbroken streak",
            shape = BadgeShapeKind.STAR,
            unlocked = profile.streakDays >= 30,
            progressFraction = fracInt(profile.streakDays, 30),
            progressText = "${profile.streakDays.coerceAtMost(30)} / 30 days",
            shortChipLabel = "30d Streak"
        ),
        TrackedMilestoneBadge(
            id = "streak_shield",
            title = "Smart Recovery",
            subtitle = "Protect your streak with planned rest",
            category = "Streak",
            requirement = "Configure at least 1 weekly rest day",
            shape = BadgeShapeKind.SHIELD,
            unlocked = profile.restDaysOfWeek.isNotEmpty(),
            progressFraction = if (profile.restDaysOfWeek.isNotEmpty()) 1f else 0f,
            progressText = "${profile.restDaysOfWeek.size} rest day(s)",
            shortChipLabel = "Rest Shield"
        ),

        // --- VOLUME & TONNAGE MEDALS (6) ---
        TrackedMilestoneBadge(
            id = "sets_10",
            title = "10 Working Sets",
            subtitle = "Foundational training volume",
            category = "Volume",
            requirement = "Log 10 completed sets",
            shape = BadgeShapeKind.MEDAL,
            unlocked = totalSets >= 10,
            progressFraction = fracInt(totalSets, 10),
            progressText = "${totalSets.coerceAtMost(10)} / 10 sets",
            shortChipLabel = "10 Sets"
        ),
        TrackedMilestoneBadge(
            id = "sets_50",
            title = "50 Working Sets",
            subtitle = "Steady hypertrophy workhorse",
            category = "Volume",
            requirement = "Log 50 completed sets",
            shape = BadgeShapeKind.MEDAL,
            unlocked = totalSets >= 50,
            progressFraction = fracInt(totalSets, 50),
            progressText = "${totalSets.coerceAtMost(50)} / 50 sets",
            shortChipLabel = "50 Sets"
        ),
        TrackedMilestoneBadge(
            id = "sets_200",
            title = "200 Set Grinder",
            subtitle = "Relentless iron volume mastery",
            category = "Volume",
            requirement = "Log 200 completed sets",
            shape = BadgeShapeKind.MEDAL,
            unlocked = totalSets >= 200,
            progressFraction = fracInt(totalSets, 200),
            progressText = "${totalSets.coerceAtMost(200)} / 200 sets",
            shortChipLabel = "200 Sets"
        ),
        TrackedMilestoneBadge(
            id = "volume_king",
            title = "Volume King",
            subtitle = "Dominate single-session tonnage",
            category = "Volume",
            requirement = "Lift ${formatWeight(1500.0, unit, 0)} in one session",
            shape = BadgeShapeKind.MEDAL,
            unlocked = maxSessionVolume >= 1500,
            progressFraction = frac(maxSessionVolume.toDouble(), 1500.0),
            progressText = "${formatWeight(maxSessionVolume.toDouble().coerceAtMost(1500.0), unit, 0)} / ${formatWeight(1500.0, unit, 0)}",
            shortChipLabel = "Volume King"
        ),
        TrackedMilestoneBadge(
            id = "tonnage_10k",
            title = "10-Ton Lifter",
            subtitle = "Move 10,000 kg cumulative tonnage",
            category = "Volume",
            requirement = "Accumulate ${formatWeight(10_000.0, unit, 0)} total volume",
            shape = BadgeShapeKind.SHIELD,
            unlocked = totalVolumeKg >= 10_000,
            progressFraction = frac(totalVolumeKg.toDouble(), 10_000.0),
            progressText = "${formatWeight(totalVolumeKg.toDouble().coerceAtMost(10_000.0), unit, 0)} / ${formatWeight(10_000.0, unit, 0)}",
            shortChipLabel = "10 Ton"
        ),
        TrackedMilestoneBadge(
            id = "tonnage_50k",
            title = "50-Ton Forge",
            subtitle = "Move 50,000 kg cumulative tonnage",
            category = "Volume",
            requirement = "Accumulate ${formatWeight(50_000.0, unit, 0)} total volume",
            shape = BadgeShapeKind.SHIELD,
            unlocked = totalVolumeKg >= 50_000,
            progressFraction = frac(totalVolumeKg.toDouble(), 50_000.0),
            progressText = "${formatWeight(totalVolumeKg.toDouble().coerceAtMost(50_000.0), unit, 0)} / ${formatWeight(50_000.0, unit, 0)}",
            shortChipLabel = "50 Ton"
        ),

        // --- PROGRESSION, VARIETY & FUEL (7) ---
        TrackedMilestoneBadge(
            id = "pr_hunter",
            title = "PR Hunter",
            subtitle = "Shatter your first personal record",
            category = "Progression",
            requirement = "Earn 1+ lifetime PR trophy",
            shape = BadgeShapeKind.STAR,
            unlocked = prCount >= 1,
            progressFraction = fracInt(prCount, 1),
            progressText = "${prCount.coerceAtMost(1)} / 1 PR",
            shortChipLabel = "$prCount PRs"
        ),
        TrackedMilestoneBadge(
            id = "lift_upgrader",
            title = "Most Improved",
            subtitle = "Progressive overload in action",
            category = "Progression",
            requirement = "Upgrade lifts by +${formatWeight(5.0, unit, 0)} total",
            shape = BadgeShapeKind.STAR,
            unlocked = profile.totalLiftUpgradeKg >= 5.0,
            progressFraction = frac(profile.totalLiftUpgradeKg, 5.0),
            progressText = "+${formatWeight(profile.totalLiftUpgradeKg.coerceAtMost(5.0), unit, 1)} / ${formatWeight(5.0, unit, 0)}",
            shortChipLabel = "+${profile.totalLiftUpgradeKg.roundToInt()}kg"
        ),
        TrackedMilestoneBadge(
            id = "versatile_5",
            title = "5-Lift Specialist",
            subtitle = "Balanced multi-movement training",
            category = "Variety",
            requirement = "Log sets across 5 distinct exercises",
            shape = BadgeShapeKind.MEDAL,
            unlocked = distinctExercises >= 5,
            progressFraction = fracInt(distinctExercises, 5),
            progressText = "${distinctExercises.coerceAtMost(5)} / 5 lifts",
            shortChipLabel = "5 Lifts"
        ),
        TrackedMilestoneBadge(
            id = "versatile_12",
            title = "Full Arsenal",
            subtitle = "Complete full-body exercise mastery",
            category = "Variety",
            requirement = "Log sets across 12 distinct exercises",
            shape = BadgeShapeKind.MEDAL,
            unlocked = distinctExercises >= 12,
            progressFraction = fracInt(distinctExercises, 12),
            progressText = "${distinctExercises.coerceAtMost(12)} / 12 lifts",
            shortChipLabel = "12 Lifts"
        ),
        TrackedMilestoneBadge(
            id = "hydro_hero",
            title = "Hydration Locked",
            subtitle = "Peak cellular hydration & recovery",
            category = "Fuel",
            requirement = "Reach ${formatHydrationVolume(2.5, unit)} daily hydration",
            shape = BadgeShapeKind.SHIELD,
            unlocked = hydrationLiters >= 2.5,
            progressFraction = frac(hydrationLiters, 2.5),
            progressText = "${formatHydrationVolume(hydrationLiters.coerceAtMost(2.5), unit)} / ${formatHydrationVolume(2.5, unit)}",
            shortChipLabel = "2.5L H2O"
        ),
        TrackedMilestoneBadge(
            id = "fuel_tracker",
            title = "Macro Disciplined",
            subtitle = "Precision daily nutrition execution",
            category = "Fuel",
            requirement = "Check off 3+ meals today",
            shape = BadgeShapeKind.MEDAL,
            unlocked = eatenMealsCount >= 3,
            progressFraction = fracInt(eatenMealsCount, 3),
            progressText = "${eatenMealsCount.coerceAtMost(3)} / 3 meals",
            shortChipLabel = "Fuel Lock"
        ),
        TrackedMilestoneBadge(
            id = "supp_stack",
            title = "Daily Stack",
            subtitle = "Consistent recovery supplementation",
            category = "Fuel",
            requirement = "Check off 2+ daily supplements",
            shape = BadgeShapeKind.SHIELD,
            unlocked = profile.supplementsChecked.size >= 2,
            progressFraction = fracInt(profile.supplementsChecked.size, 2),
            progressText = "${profile.supplementsChecked.size.coerceAtMost(2)} / 2 items",
            shortChipLabel = "Supp Stack"
        )
    )
}

fun computeCategoryMastery(items: List<TrackedMilestoneBadge>): List<CategoryMasteryProgress> {
    return items
        .groupBy { it.category }
        .map { (cat, list) ->
            val unlocked = list.count { it.unlocked }
            val total = list.size.coerceAtLeast(1)
            CategoryMasteryProgress(
                category = cat,
                unlockedCount = unlocked,
                totalCount = total,
                fraction = unlocked.toFloat() / total.toFloat()
            )
        }
}

/**
 * Animated Monochrome Badge & Trophy Artwork:
 * Precision sculpted obsidian/titanium/silver vector emblems with continuous metallic shimmer sweep
 * and breathing geometric halo rings for unlocked achievements, and crisp etched wireframes when locked.
 */
@Composable
fun AnimatedMonochromeBadgeArtwork(
    shape: BadgeShapeKind,
    trophyKind: IronTrophyKind? = null,
    unlocked: Boolean,
    isPinned: Boolean = false,
    size: Dp = 56.dp,
    animateShimmer: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = LocalIronColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "mono_badge_anim")

    val shimmerProgress by infiniteTransition.animateFloat(
        initialValue = -0.55f,
        targetValue = 1.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_sweep"
    )
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_halo"
    )

    // Strict monochrome editorial tones adapting gracefully to Light & Dark themes
    val primaryFill = when {
        !unlocked -> if (colors.isDark) Color(0xFF232730) else Color(0xFFE6E9EF)
        colors.isDark -> Color(0xFFF3F4F6)
        else -> IronJetBlack
    }
    val secondaryFill = when {
        !unlocked -> if (colors.isDark) Color(0xFF343A47) else Color(0xFFD0D5DF)
        colors.isDark -> Color(0xFFCBD5E1)
        else -> Color(0xFF2D313B)
    }
    val innerGlyphColor = when {
        !unlocked -> if (colors.isDark) Color(0xFF565E70) else Color(0xFF98A1B2)
        colors.isDark -> IronJetBlack
        else -> IronWhite
    }
    val ringStrokeColor = when {
        !unlocked -> if (colors.isDark) Color(0xFF343A47) else Color(0xFFCBD2DF)
        colors.isDark -> Color(0xFFE2E8F0)
        else -> IronJetBlack
    }
    val sheenColor = if (colors.isDark) Color(0xFF0F1115) else IronWhite

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val center = Offset(w * 0.5f, h * 0.5f)

        // Subtle breathing monochrome outer ring for unlocked or pinned badges
        if (unlocked) {
            val haloAlpha = if (isPinned) 0.22f + pulsePhase * 0.24f else 0.08f + pulsePhase * 0.14f
            val haloRadius = (w * 0.45f) + (pulsePhase * w * 0.035f)
            drawCircle(
                color = ringStrokeColor.copy(alpha = haloAlpha),
                radius = haloRadius,
                center = center,
                style = Stroke(width = w * 0.025f)
            )
            // Precision compass ticks around the monochrome badge perimeter
            for (i in 0 until 8) {
                val deg = i * 45.0 + (if (animateShimmer) pulsePhase * 6.0 else 0.0)
                val rad = deg * PI / 180.0
                val innerR = w * 0.455f
                val outerR = w * 0.495f
                drawLine(
                    color = ringStrokeColor.copy(alpha = 0.20f + pulsePhase * 0.18f),
                    start = Offset(center.x + (innerR * cos(rad)).toFloat(), center.y + (innerR * sin(rad)).toFloat()),
                    end = Offset(center.x + (outerR * cos(rad)).toFloat(), center.y + (outerR * sin(rad)).toFloat()),
                    strokeWidth = w * 0.018f,
                    cap = StrokeCap.Round
                )
            }
        }

        val metalBrush = if (unlocked && animateShimmer) {
            Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to primaryFill,
                    (shimmerProgress - 0.18f).coerceIn(0f, 1f) to primaryFill,
                    shimmerProgress.coerceIn(0f, 1f) to sheenColor.copy(alpha = 0.52f).compositeOverSafe(secondaryFill),
                    (shimmerProgress + 0.18f).coerceIn(0f, 1f) to secondaryFill,
                    1.0f to primaryFill
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(primaryFill, secondaryFill),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        }

        if (trophyKind != null) {
            drawMonochromeTrophy(
                kind = trophyKind,
                brush = metalBrush,
                outlineColor = ringStrokeColor,
                innerColor = innerGlyphColor,
                unlocked = unlocked
            )
        } else {
            when (shape) {
                BadgeShapeKind.SHIELD -> drawMonochromeShield(
                    brush = metalBrush,
                    outlineColor = ringStrokeColor,
                    innerColor = innerGlyphColor,
                    unlocked = unlocked
                )
                BadgeShapeKind.STAR -> drawMonochromeStarCrest(
                    brush = metalBrush,
                    outlineColor = ringStrokeColor,
                    innerColor = innerGlyphColor,
                    unlocked = unlocked
                )
                BadgeShapeKind.MEDAL -> drawMonochromeMedal(
                    brush = metalBrush,
                    outlineColor = ringStrokeColor,
                    innerColor = innerGlyphColor,
                    unlocked = unlocked
                )
            }
        }
    }
}

private fun Color.compositeOverSafe(background: Color): Color {
    val a = this.alpha
    val inv = 1f - a
    return Color(
        red = (this.red * a + background.red * inv).coerceIn(0f, 1f),
        green = (this.green * a + background.green * inv).coerceIn(0f, 1f),
        blue = (this.blue * a + background.blue * inv).coerceIn(0f, 1f),
        alpha = 1f
    )
}

private fun DrawScope.drawMonochromeTrophy(
    kind: IronTrophyKind,
    brush: Brush,
    outlineColor: Color,
    innerColor: Color,
    unlocked: Boolean
) {
    val w = size.width
    val h = size.height
    val handleStroke = Stroke(width = w * 0.045f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    val leftHandle = Path().apply {
        moveTo(w * 0.30f, h * 0.25f)
        cubicTo(w * 0.13f, h * 0.25f, w * 0.15f, h * 0.49f, w * 0.32f, h * 0.47f)
    }
    val rightHandle = Path().apply {
        moveTo(w * 0.70f, h * 0.25f)
        cubicTo(w * 0.87f, h * 0.25f, w * 0.85f, h * 0.49f, w * 0.68f, h * 0.47f)
    }
    drawPath(leftHandle, color = outlineColor.copy(alpha = if (unlocked) 0.85f else 0.45f), style = handleStroke)
    drawPath(rightHandle, color = outlineColor.copy(alpha = if (unlocked) 0.85f else 0.45f), style = handleStroke)

    val cup = Path().apply {
        moveTo(w * 0.27f, h * 0.18f)
        lineTo(w * 0.73f, h * 0.18f)
        lineTo(w * 0.67f, h * 0.49f)
        cubicTo(w * 0.65f, h * 0.60f, w * 0.35f, h * 0.60f, w * 0.33f, h * 0.49f)
        close()
    }
    if (unlocked) {
        drawPath(cup, brush = brush)
    } else {
        drawPath(cup, brush = brush)
        drawPath(cup, color = outlineColor, style = Stroke(width = w * 0.03f))
    }

    // Stem & Pedestal Base
    drawRect(brush = brush, topLeft = Offset(w * 0.445f, h * 0.57f), size = Size(w * 0.11f, h * 0.14f))
    drawRoundRect(
        brush = brush,
        topLeft = Offset(w * 0.28f, h * 0.71f),
        size = Size(w * 0.44f, h * 0.11f),
        cornerRadius = CornerRadius(w * 0.04f)
    )
    drawRoundRect(
        color = innerColor.copy(alpha = 0.78f),
        topLeft = Offset(w * 0.37f, h * 0.745f),
        size = Size(w * 0.26f, h * 0.04f),
        cornerRadius = CornerRadius(w * 0.02f)
    )

    // Engraved Monochrome Center Emblem
    when (kind) {
        IronTrophyKind.IRON_PR_ANVIL -> {
            val anvil = Path().apply {
                moveTo(w * 0.37f, h * 0.31f)
                lineTo(w * 0.63f, h * 0.31f)
                lineTo(w * 0.59f, h * 0.38f)
                lineTo(w * 0.55f, h * 0.38f)
                lineTo(w * 0.58f, h * 0.45f)
                lineTo(w * 0.42f, h * 0.45f)
                lineTo(w * 0.45f, h * 0.38f)
                lineTo(w * 0.40f, h * 0.38f)
                close()
            }
            drawPath(anvil, color = innerColor)
        }
        IronTrophyKind.THREE_STAR -> {
            drawMonoStar(Offset(w * 0.50f, h * 0.33f), w * 0.07f, innerColor)
            drawMonoStar(Offset(w * 0.38f, h * 0.39f), w * 0.05f, innerColor)
            drawMonoStar(Offset(w * 0.62f, h * 0.39f), w * 0.05f, innerColor)
        }
        IronTrophyKind.FIVE_STAR_MASTER -> {
            drawMonoStar(Offset(w * 0.50f, h * 0.28f), w * 0.06f, innerColor)
            drawMonoStar(Offset(w * 0.39f, h * 0.35f), w * 0.048f, innerColor)
            drawMonoStar(Offset(w * 0.61f, h * 0.35f), w * 0.048f, innerColor)
            drawMonoStar(Offset(w * 0.44f, h * 0.44f), w * 0.046f, innerColor)
            drawMonoStar(Offset(w * 0.56f, h * 0.44f), w * 0.046f, innerColor)
        }
        else -> {
            drawMonoStar(Offset(w * 0.50f, h * 0.36f), w * 0.09f, innerColor)
        }
    }
}

private fun DrawScope.drawMonochromeShield(
    brush: Brush,
    outlineColor: Color,
    innerColor: Color,
    unlocked: Boolean
) {
    val w = size.width
    val h = size.height
    val shield = Path().apply {
        moveTo(w * 0.50f, h * 0.14f)
        lineTo(w * 0.80f, h * 0.26f)
        lineTo(w * 0.76f, h * 0.56f)
        cubicTo(w * 0.73f, h * 0.72f, w * 0.58f, h * 0.82f, w * 0.50f, h * 0.86f)
        cubicTo(w * 0.42f, h * 0.82f, w * 0.27f, h * 0.72f, w * 0.24f, h * 0.56f)
        lineTo(w * 0.20f, h * 0.26f)
        close()
    }
    drawPath(shield, brush = brush)
    if (!unlocked) {
        drawPath(shield, color = outlineColor, style = Stroke(width = w * 0.028f))
    }
    // Inner engraved chevron + star
    val innerShield = Path().apply {
        moveTo(w * 0.50f, h * 0.22f)
        lineTo(w * 0.72f, h * 0.31f)
        lineTo(w * 0.69f, h * 0.54f)
        cubicTo(w * 0.66f, h * 0.66f, w * 0.56f, h * 0.74f, w * 0.50f, h * 0.78f)
        cubicTo(w * 0.44f, h * 0.74f, w * 0.34f, h * 0.66f, w * 0.31f, h * 0.54f)
        lineTo(w * 0.28f, h * 0.31f)
        close()
    }
    drawPath(innerShield, color = innerColor.copy(alpha = 0.26f), style = Stroke(width = w * 0.02f))
    drawMonoStar(Offset(w * 0.50f, h * 0.49f), w * 0.13f, innerColor)
}

private fun DrawScope.drawMonochromeStarCrest(
    brush: Brush,
    outlineColor: Color,
    innerColor: Color,
    unlocked: Boolean
) {
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.5f, h * 0.5f)
    drawCircle(
        color = outlineColor.copy(alpha = if (unlocked) 0.14f else 0.10f),
        radius = w * 0.38f,
        center = center
    )
    // Octagon crest behind star
    val crest = Path()
    for (i in 0 until 8) {
        val rad = (-90.0 + i * 45.0) * PI / 180.0
        val r = w * 0.34f
        val x = center.x + (r * cos(rad)).toFloat()
        val y = center.y + (r * sin(rad)).toFloat()
        if (i == 0) crest.moveTo(x, y) else crest.lineTo(x, y)
    }
    crest.close()
    drawPath(crest, brush = brush)
    if (!unlocked) {
        drawPath(crest, color = outlineColor, style = Stroke(width = w * 0.028f))
    }
    drawMonoStar(center, w * 0.19f, innerColor)
}

private fun DrawScope.drawMonochromeMedal(
    brush: Brush,
    outlineColor: Color,
    innerColor: Color,
    unlocked: Boolean
) {
    val w = size.width
    val h = size.height
    val ribbon = Path().apply {
        moveTo(w * 0.34f, h * 0.15f)
        lineTo(w * 0.66f, h * 0.15f)
        lineTo(w * 0.57f, h * 0.43f)
        lineTo(w * 0.43f, h * 0.43f)
        close()
    }
    drawPath(ribbon, color = outlineColor.copy(alpha = if (unlocked) 0.55f else 0.30f))
    val medalCenter = Offset(w * 0.50f, h * 0.60f)
    drawCircle(brush = brush, radius = w * 0.26f, center = medalCenter)
    if (!unlocked) {
        drawCircle(color = outlineColor, radius = w * 0.26f, center = medalCenter, style = Stroke(width = w * 0.028f))
    }
    drawCircle(
        color = innerColor.copy(alpha = 0.65f),
        radius = w * 0.19f,
        center = medalCenter,
        style = Stroke(width = w * 0.025f)
    )
    drawMonoStar(medalCenter, w * 0.105f, innerColor)
}

private fun DrawScope.drawMonoStar(center: Offset, outerRadius: Float, color: Color) {
    val innerRadius = outerRadius * 0.45f
    val path = Path()
    for (i in 0 until 10) {
        val angle = (-90.0 + i * 36.0) * PI / 180.0
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

/**
 * Animated Monochrome Radial Completion Ring for Hero Achievement Tracking.
 */
@Composable
fun AnimatedMonochromeProgressRing(
    progress: Float,
    centerLabel: String,
    subtitle: String,
    size: Dp = 94.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalIronColors.current
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

    val animatedProgress by animateFloatAsState(
        targetValue = if (revealed) progress.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "milestone_ring_progress"
    )

    val trackColor = if (colors.isDark) Color(0xFF282D38) else Color(0xFFE2E6EE)
    val activeColor = colors.primaryText

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = this.size.width * 0.085f
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerLabel,
                fontFamily = IronMonoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = colors.primaryText
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = colors.secondaryText
            )
        }
    }
}

/**
 * Interactive Badge & Trophy Inspection Modal:
 * Displays a large animated monochrome emblem, live progress bar, Pin/Unpin to Profile (up to 3),
 * and Share Achievement to IRON Arena.
 */
@Composable
fun MonochromeBadgeInspectionDialog(
    badge: TrackedMilestoneBadge,
    isPinned: Boolean,
    pinnedCount: Int,
    onTogglePin: () -> Unit,
    onShareAchievement: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalIronColors.current
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(badge.id) { entered = true }

    val badgeScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.72f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "badge_inspect_scale"
    )
    val animatedBar by animateFloatAsState(
        targetValue = if (entered) badge.progressFraction else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "badge_inspect_bar"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = null,
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (badge.unlocked) colors.primaryText else colors.surfaceSubtle,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Text(
                        text = if (badge.unlocked) "UNLOCKED • ${badge.category.uppercase(Locale.US)}"
                        else "IN PROGRESS • ${badge.category.uppercase(Locale.US)}",
                        fontFamily = IronMonoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = if (badge.unlocked) colors.surface else colors.secondaryText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                AnimatedMonochromeBadgeArtwork(
                    shape = badge.shape,
                    trophyKind = badge.trophyKind,
                    unlocked = badge.unlocked,
                    isPinned = isPinned,
                    size = 112.dp,
                    modifier = Modifier.scale(badgeScale)
                )

                Text(
                    text = badge.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.primaryText,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = badge.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center
                )

                // Live Achievement Progress Bar
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceElevated,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Requirement",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText
                            )
                            Text(
                                text = "${(badge.progressFraction * 100).roundToInt()}%",
                                fontFamily = IronMonoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = colors.primaryText
                            )
                        }
                        Text(
                            text = badge.requirement,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primaryText
                        )
                        LinearProgressIndicator(
                            progress = { animatedBar },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = colors.primaryText,
                            trackColor = colors.border
                        )
                        Text(
                            text = badge.progressText,
                            fontFamily = IronMonoFont,
                            fontSize = 11.sp,
                            color = colors.secondaryText
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))

                if (badge.isPinnable) {
                    IronPrimaryButton(
                        text = if (isPinned) "Unpin from Profile ($pinnedCount/3)" else "Pin Badge to Profile ($pinnedCount/3)",
                        onClick = onTogglePin,
                        testTag = "inspect_badge_pin_button"
                    )
                }

                if (badge.unlocked) {
                    IronSecondaryButton(
                        text = "Share Milestone to Arena",
                        onClick = onShareAchievement,
                        testTag = "inspect_badge_share_button"
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("inspect_badge_close_button")
            ) {
                Text("Close", color = colors.primaryText)
            }
        }
    )
}
