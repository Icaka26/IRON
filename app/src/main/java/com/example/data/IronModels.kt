package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

enum class GenderOption(val label: String) {
    MALE("Male"),
    FEMALE("Female"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String): GenderOption =
            entries.firstOrNull { it.name == raw } ?: MALE
    }
}

enum class ActivityLevelOption(
    val label: String,
    val multiplier: Double,
    val description: String,
    val weeklyWorkouts: String,
    val dailyStepsHint: String
) {
    SEDENTARY(
        label = "Sedentary",
        multiplier = 1.2,
        description = "Desk job or mostly sitting with little daily movement.",
        weeklyWorkouts = "0–1 workouts / wk",
        dailyStepsHint = "< 4,000 steps / day"
    ),
    LIGHT(
        label = "Lightly Active",
        multiplier = 1.375,
        description = "Light walks, casual errands, or beginner gym sessions.",
        weeklyWorkouts = "1–3 workouts / wk",
        dailyStepsHint = "4,000–7,000 steps / day"
    ),
    MODERATE(
        label = "Moderately Active",
        multiplier = 1.55,
        description = "Consistent gym training plus regular daily movement.",
        weeklyWorkouts = "3–5 workouts / wk",
        dailyStepsHint = "7,000–10,000 steps / day"
    ),
    VERY_ACTIVE(
        label = "Very Active",
        multiplier = 1.725,
        description = "Hard daily lifting, sports, or a physically active job.",
        weeklyWorkouts = "6–7 intense sessions / wk",
        dailyStepsHint = "10,000–14,000 steps / day"
    ),
    ATHLETE(
        label = "Elite Athlete",
        multiplier = 1.9,
        description = "Two-a-day training blocks or heavy physical labor every day.",
        weeklyWorkouts = "2× daily training",
        dailyStepsHint = "14,000+ steps / day"
    );

    companion object {
        fun fromRaw(raw: String): ActivityLevelOption =
            entries.firstOrNull { it.name == raw } ?: VERY_ACTIVE
    }
}

enum class GoalPhase(
    val title: String,
    val deltaKcal: Int,
    val subtitle: String,
    val proteinPerKg: Double,
    val fatRatio: Double
) {
    BULK("Bulk", 500, "+500 kcal • Max Muscle", 2.0, 0.25),
    LEAN_BULK("Lean Bulk", 250, "+250 kcal • Controlled Growth", 2.1, 0.25),
    MAINTENANCE("Maintenance", 0, "0 kcal • Equilibrium", 2.0, 0.27),
    CUT("Cut", -350, "-350 kcal • Steady Fat Loss", 2.2, 0.25),
    AGGRESSIVE_CUT("Aggressive Cut", -600, "-600 kcal • Rapid Fat Loss", 2.4, 0.22);

    companion object {
        fun fromRaw(raw: String): GoalPhase =
            entries.firstOrNull { it.name == raw } ?: LEAN_BULK
    }
}

data class MacroTargets(
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatsG: Int
)

fun calculateDailyTargets(
    weightKg: Double,
    heightCm: Double,
    birthYear: Int,
    gender: GenderOption,
    activityLevel: ActivityLevelOption,
    goalPhase: GoalPhase
): MacroTargets {
    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
    val age = (currentYear - birthYear).coerceIn(16, 85)
    val genderOffset = when (gender) {
        GenderOption.MALE -> 5.0
        GenderOption.FEMALE -> -161.0
        GenderOption.OTHER -> -78.0
    }
    val bmr = (10.0 * weightKg) + (6.25 * heightCm) - (5.0 * age) + genderOffset
    val tdee = bmr * activityLevel.multiplier
    val calories = (tdee + goalPhase.deltaKcal).roundToInt().coerceIn(1200, 6500)
    val proteinG = (weightKg * goalPhase.proteinPerKg).roundToInt().coerceIn(70, 350)
    val fatsG = ((calories * goalPhase.fatRatio) / 9.0).roundToInt().coerceIn(35, 200)
    val remainingKcal = (calories - (proteinG * 4) - (fatsG * 9)).coerceAtLeast(160)
    val carbsG = (remainingKcal / 4.0).roundToInt().coerceIn(40, 800)
    return MacroTargets(calories, proteinG, carbsG, fatsG)
}

fun currentMonthKey(): String {
    val cal = Calendar.getInstance()
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH) + 1
    return String.format(Locale.US, "%04d-%02d", year, month)
}

fun daysUntilMonthReset(): Int {
    val cal = Calendar.getInstance()
    val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val today = cal.get(Calendar.DAY_OF_MONTH)
    return (maxDay - today + 1).coerceAtLeast(1)
}

fun formatMonthLabel(monthKey: String): String {
    val parts = monthKey.split("-")
    if (parts.size != 2) return monthKey
    val monthNames = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )
    val mIndex = (parts[1].toIntOrNull() ?: 1).coerceIn(1, 12) - 1
    return "${monthNames[mIndex]} ${parts[0]}"
}

// --- EUROPEAN METRIC (kg, cm, L) vs AMERICAN IMPERIAL (lbs, ft/in, fl oz) ---
const val UNIT_EU_METRIC = "EU_METRIC"
const val UNIT_US_IMPERIAL = "US_IMPERIAL"
const val KG_TO_LBS = 2.20462262
const val LITER_TO_FL_OZ = 33.8140227
const val STREAK_FREEZE_DURATION_MS = 16L * 60L * 60L * 1000L

fun isImperialUnit(unitSystem: String, weightUnit: String = "KG"): Boolean =
    unitSystem == UNIT_US_IMPERIAL || (unitSystem.isBlank() && weightUnit == "LBS")

fun weightUnitLabel(unitSystem: String): String =
    if (unitSystem == UNIT_US_IMPERIAL) "lbs" else "kg"

fun weightUnitHeader(unitSystem: String): String =
    if (unitSystem == UNIT_US_IMPERIAL) "LBS" else "KG"

fun kgToDisplayWeight(kg: Double, unitSystem: String): Double {
    val raw = if (unitSystem == UNIT_US_IMPERIAL) kg * KG_TO_LBS else kg
    return (raw * 10.0).roundToInt() / 10.0
}

fun displayWeightToKg(displayVal: Double, unitSystem: String): Double {
    val raw = if (unitSystem == UNIT_US_IMPERIAL) displayVal / KG_TO_LBS else displayVal
    return (raw * 10.0).roundToInt() / 10.0
}

fun formatWeight(kg: Double, unitSystem: String, decimals: Int = 1): String {
    val v = kgToDisplayWeight(kg, unitSystem)
    val pattern = if (decimals <= 0) "%.0f %s" else "%.${decimals}f %s"
    return String.format(Locale.US, pattern, v, weightUnitLabel(unitSystem))
}

fun formatWeightDelta(deltaKg: Double, unitSystem: String, showPlus: Boolean = true): String {
    val v = kgToDisplayWeight(deltaKg, unitSystem)
    val sign = if (showPlus && v >= 0.0) "+" else ""
    return String.format(Locale.US, "%s%.1f %s", sign, v, weightUnitLabel(unitSystem))
}

fun formatHeight(cm: Double, unitSystem: String): String {
    return if (unitSystem == UNIT_US_IMPERIAL) {
        val totalInches = (cm / 2.54).roundToInt().coerceAtLeast(36)
        val feet = totalInches / 12
        val inches = totalInches % 12
        "${feet}'${inches}\""
    } else {
        "${cm.roundToInt()} cm"
    }
}

fun formatHydrationVolume(liters: Double, unitSystem: String): String {
    return if (unitSystem == UNIT_US_IMPERIAL) {
        val oz = (liters * LITER_TO_FL_OZ).roundToInt()
        "$oz fl oz"
    } else {
        String.format(Locale.US, "%.2f L", liters)
    }
}

fun formatSmallDrinkVolume(ml: Int, unitSystem: String): String {
    return if (unitSystem == UNIT_US_IMPERIAL) {
        val oz = ((ml / 1000.0) * LITER_TO_FL_OZ).roundToInt().coerceAtLeast(1)
        "$oz oz"
    } else {
        "${ml} ml"
    }
}

fun sanitizeAthleteHandle(raw: String, fallbackName: String = "athlete"): String {
    val cleaned = raw.trim().removePrefix("@").lowercase(Locale.US)
        .replace(Regex("[^a-z0-9._]"), "")
        .take(28)
    if (cleaned.isNotBlank()) return cleaned
    return fallbackName.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "").ifBlank { "iron_athlete" }.take(24)
}

fun formatRemainingFreeze(freezeUntilMs: Long, nowMs: Long = System.currentTimeMillis()): String? {
    val remaining = freezeUntilMs - nowMs
    if (remaining <= 0L) return null
    val totalMins = (remaining / 60_000L).toInt()
    val hours = totalMins / 60
    val mins = totalMins % 60
    return if (hours > 0) "${hours}h ${mins}m" else "${mins.coerceAtLeast(1)}m"
}

fun isHolidayActive(profile: UserProfile, nowMs: Long = System.currentTimeMillis()): Boolean =
    profile.holidayModeEnabled && (profile.holidayUntilMs == 0L || profile.holidayUntilMs > nowMs)

fun isTodayScheduledRestDay(restDaysOfWeek: List<Int>): Boolean {
    // Convert Calendar.DAY_OF_WEEK (Sun=1, Mon=2..Sat=7) -> ISO (Mon=1..Sun=7)
    val calDay = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
    val isoDay = if (calDay == Calendar.SUNDAY) 7 else calDay - 1
    return isoDay in restDaysOfWeek
}

fun weekdayShortLabel(isoDay: Int): String = when (isoDay) {
    1 -> "Mon"
    2 -> "Tue"
    3 -> "Wed"
    4 -> "Thu"
    5 -> "Fri"
    6 -> "Sat"
    else -> "Sun"
}

// --- BMI (BODY MASS INDEX) & REAL EMAIL VALIDATION ---

fun calculateBmi(weightKg: Double, heightCm: Double): Double {
    val heightM = (heightCm / 100.0).coerceIn(0.9, 2.6)
    val safeWeight = weightKg.coerceIn(20.0, 400.0)
    val raw = safeWeight / (heightM * heightM)
    return (raw * 10.0).roundToInt() / 10.0
}

fun bmiCategory(bmi: Double): String = when {
    bmi < 18.5 -> "Underweight"
    bmi < 25.0 -> "Healthy"
    bmi < 30.0 -> "Overweight"
    else -> "High / Athletic"
}

private val BLOCKED_FAKE_EMAIL_DOMAINS = setOf(
    "test.com", "example.com", "fake.com", "fake.org", "fake.net",
    "asdf.com", "abc.com", "123.com", "none.com", "noemail.com",
    "mailinator.com", "tempmail.com", "guerrillamail.com", "yopmail.com",
    "10minutemail.com", "throwaway.email", "trashmail.com", "sharklasers.com"
)

private val STRICT_EMAIL_REGEX = Regex("^[A-Za-z0-9._%+\\-]{2,}@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,12}$")

fun isLikelyRealEmail(rawEmail: String): Boolean {
    val email = rawEmail.trim().lowercase(Locale.US)
    if (email.length < 6 || email.length > 100) return false
    if (!STRICT_EMAIL_REGEX.matches(email)) return false
    val parts = email.split("@")
    if (parts.size != 2) return false
    val local = parts[0]
    val domain = parts[1]
    if (domain.startsWith(".") || domain.endsWith(".") || ".." in domain || ".." in local) return false
    if (domain in BLOCKED_FAKE_EMAIL_DOMAINS) return false
    if (local in setOf("test", "fake", "asdf", "aaaa", "1234", "none", "example")) return false
    return true
}

/**
 * Curated beverage presets for quick hydration + macro logging (Water, Monster, Milk, Coffee, Protein Shake, Electrolytes).
 */
data class BeveragePreset(
    val id: String,
    val name: String,
    val volumeMl: Int,
    val hydrationMl: Int,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatsG: Int,
    val category: String // WATER, ENERGY, MILK, COFFEE, SHAKE
)

val BEVERAGE_PRESETS = listOf(
    BeveragePreset("water_250", "Water", 250, 250, 0, 0, 0, 0, "WATER"),
    BeveragePreset("water_500", "Water Bottle", 500, 500, 0, 0, 0, 0, "WATER"),
    BeveragePreset("monster_zero", "Monster Zero Ultra", 500, 440, 10, 0, 2, 0, "ENERGY"),
    BeveragePreset("monster_orig", "Monster Energy", 500, 420, 210, 0, 54, 0, "ENERGY"),
    BeveragePreset("whole_milk", "Whole Milk", 250, 225, 150, 8, 12, 8, "MILK"),
    BeveragePreset("skim_milk", "Skim Milk", 250, 230, 90, 8, 12, 0, "MILK"),
    BeveragePreset("protein_shake", "Whey Protein Shake", 350, 300, 140, 26, 4, 2, "SHAKE"),
    BeveragePreset("black_coffee", "Black Coffee", 250, 235, 5, 0, 0, 0, "COFFEE"),
    BeveragePreset("electrolytes", "Electrolyte Mix", 500, 500, 15, 0, 4, 0, "WATER")
)

val DEFAULT_SUPPLEMENTS_LIST = listOf(
    "Creatine Monohydrate 5g",
    "Whey Protein",
    "Electrolytes",
    "Vitamin D3 + K2",
    "Omega-3 Fish Oil",
    "Magnesium Glycinate"
)

data class ExerciseCatalogItem(
    val name: String,
    val muscleGroup: String,
    val defaultSets: Int,
    val defaultReps: Int,
    val defaultWeightKg: Double,
    val defaultRestSeconds: Int,
    val cue: String,
    val muscleCategory: String = "Chest",
    val equipment: String = "Barbell"
)

val EXERCISE_MUSCLE_FILTERS = listOf("All", "Chest", "Back", "Legs", "Shoulders", "Arms", "Core")
val EXERCISE_EQUIPMENT_FILTERS = listOf("All", "Barbell", "Dumbbell", "Cable", "Machine", "Bodyweight")

val EXERCISE_CATALOG = listOf(
    ExerciseCatalogItem("Barbell Bench Press", "Chest • Push", 4, 8, 80.0, 120, "Retract scapulae, lower to mid-chest, drive bar explosively.", "Chest", "Barbell"),
    ExerciseCatalogItem("Incline Dumbbell Press", "Upper Chest • Push", 4, 10, 30.0, 90, "30-degree bench angle, deep stretch at bottom.", "Chest", "Dumbbell"),
    ExerciseCatalogItem("Incline Barbell Press", "Upper Chest • Push", 4, 8, 70.0, 120, "Touch upper sternum, keep elbows stacked under wrists.", "Chest", "Barbell"),
    ExerciseCatalogItem("Cable Chest Fly", "Chest Isolation", 3, 12, 20.0, 90, "Soft elbows, squeeze pecs together at centerline.", "Chest", "Cable"),
    ExerciseCatalogItem("Machine Chest Press", "Chest • Push", 3, 10, 75.0, 90, "Seat aligned with mid-chest, slow controlled eccentric.", "Chest", "Machine"),
    ExerciseCatalogItem("Weighted Dips", "Chest & Triceps", 3, 10, 15.0, 90, "Slight forward lean, break parallel with elbows.", "Chest", "Bodyweight"),
    ExerciseCatalogItem("Overhead Barbell Press", "Shoulders • Push", 4, 6, 50.0, 120, "Brace core and glutes, press bar vertically overhead.", "Shoulders", "Barbell"),
    ExerciseCatalogItem("Seated Dumbbell Shoulder Press", "Shoulders • Push", 4, 10, 24.0, 90, "Slight scapular plane angle, full lockout overhead.", "Shoulders", "Dumbbell"),
    ExerciseCatalogItem("Dumbbell Lateral Raise", "Side Delts", 4, 15, 12.0, 90, "Lead with elbows in scapular plane, control descent.", "Shoulders", "Dumbbell"),
    ExerciseCatalogItem("Cable Lateral Raise", "Side Delts", 3, 15, 10.0, 75, "Constant tension across bottom range, avoid shrugging.", "Shoulders", "Cable"),
    ExerciseCatalogItem("Face Pulls", "Rear Delts", 3, 15, 20.0, 90, "Pull rope toward forehead with external rotation.", "Shoulders", "Cable"),
    ExerciseCatalogItem("Barbell Bent-Over Row", "Upper Back • Pull", 4, 8, 75.0, 120, "45-degree torso hinge, pull bar to lower sternum.", "Back", "Barbell"),
    ExerciseCatalogItem("Weighted Pull-Ups", "Lats • Pull", 4, 8, 10.0, 120, "Full dead hang stretch, drive elbows down to ribs.", "Back", "Bodyweight"),
    ExerciseCatalogItem("Lat Pulldown", "Lats • Pull", 4, 10, 65.0, 90, "Chest proud, pull bar to upper collarbone.", "Back", "Cable"),
    ExerciseCatalogItem("Seated Cable Row", "Mid Back • Pull", 3, 12, 60.0, 90, "Pause 1 second at full scapular retraction.", "Back", "Cable"),
    ExerciseCatalogItem("Single-Arm Dumbbell Row", "Lats & Mid Back", 3, 10, 34.0, 90, "Pull dumbbell toward hip pocket with braced torso.", "Back", "Dumbbell"),
    ExerciseCatalogItem("Chest-Supported Machine Row", "Upper Back • Pull", 3, 12, 55.0, 90, "Zero momentum, squeeze shoulder blades together.", "Back", "Machine"),
    ExerciseCatalogItem("Barbell Back Squat", "Quads & Glutes • Legs", 4, 6, 100.0, 120, "Brace diaphragm, knees track over toes, hit full depth.", "Legs", "Barbell"),
    ExerciseCatalogItem("Conventional Deadlift", "Posterior Chain • Pull", 3, 5, 130.0, 150, "Pull slack out of bar, push floor away with legs.", "Legs", "Barbell"),
    ExerciseCatalogItem("Romanian Deadlift", "Hamstrings & Glutes", 4, 8, 90.0, 120, "Hinge hips back keeping shins vertical and bar close.", "Legs", "Barbell"),
    ExerciseCatalogItem("Leg Press", "Quads • Legs", 4, 10, 180.0, 120, "Control descent without lower back rounding off pad.", "Legs", "Machine"),
    ExerciseCatalogItem("Hack Squat", "Quads • Legs", 3, 10, 110.0, 120, "Full knee flexion, drive smoothly through mid-foot.", "Legs", "Machine"),
    ExerciseCatalogItem("Bulgarian Split Squat", "Quads & Glutes", 3, 10, 22.5, 90, "Tall torso, drive through full front foot.", "Legs", "Dumbbell"),
    ExerciseCatalogItem("Seated Leg Curl", "Hamstrings", 3, 12, 45.0, 90, "Full knee extension start, hard squeeze at bottom.", "Legs", "Machine"),
    ExerciseCatalogItem("Standing Calf Raise", "Calves", 4, 15, 60.0, 60, "2-second pause at bottom stretch, explosive top hold.", "Legs", "Machine"),
    ExerciseCatalogItem("Barbell Bicep Curl", "Biceps", 3, 10, 35.0, 90, "Keep elbows locked at sides, zero torso swing.", "Arms", "Barbell"),
    ExerciseCatalogItem("Hammer Dumbbell Curl", "Brachialis & Forearms", 3, 12, 16.0, 90, "Neutral grip, controlled 2-second negative.", "Arms", "Dumbbell"),
    ExerciseCatalogItem("Tricep Rope Pushdown", "Triceps", 3, 12, 25.0, 90, "Pin elbows to ribs, lock out and flare rope at bottom.", "Arms", "Cable"),
    ExerciseCatalogItem("Overhead Cable Tricep Extension", "Triceps Long Head", 3, 12, 22.5, 90, "Deep stretch behind head, lock elbows smoothly.", "Arms", "Cable"),
    ExerciseCatalogItem("Hanging Leg Raise", "Core & Abs", 3, 12, 0.0, 60, "Posterior pelvic tilt at top, avoid swinging.", "Core", "Bodyweight"),
    ExerciseCatalogItem("Cable Crunch", "Abs", 3, 15, 35.0, 60, "Round ribcage toward pelvis with hips stationary.", "Core", "Cable")
)

data class LoggedDrinkItem(
    val name: String,
    val volumeMl: Int,
    val hydrationMl: Int,
    val calories: Int,
    val category: String,
    val timeLabel: String
)

fun normalizeExerciseKey(name: String): String =
    name.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').take(50)

data class LiftUpgradeSummary(
    val totalUpgradeKg: Double,
    val bestExercise: String,
    val bestDeltaKg: Double,
    val bestPercent: Double,
    val perExerciseUpgrades: Map<String, Double>
)

/**
 * Computes how much an athlete has upgraded every lift from their earliest logged set to their highest peak load.
 */
fun computeLiftUpgrades(logs: List<WorkoutLog>): LiftUpgradeSummary {
    val valid = logs.filter { it.completed && it.exerciseName.isNotBlank() && it.weightKg > 0.0 }
    if (valid.isEmpty()) {
        return LiftUpgradeSummary(0.0, "", 0.0, 0.0, emptyMap())
    }
    val grouped = valid.groupBy { normalizeExerciseKey(it.exerciseName) }
    var totalDelta = 0.0
    var bestExName = ""
    var bestDelta = 0.0
    var bestPct = 0.0
    val perExMap = mutableMapOf<String, Double>()

    grouped.forEach { (key, exLogs) ->
        if (key.isBlank()) return@forEach
        // Logs arrive newest-first from Firestore; sort oldest-first
        val chronological = exLogs.sortedBy { it.createdAt?.seconds ?: 0L }
        val startWeight = chronological.first().weightKg
        val peakWeight = chronological.maxOf { it.weightKg }
        val delta = (peakWeight - startWeight).coerceAtLeast(0.0)
        if (delta > 0.0) {
            totalDelta += delta
            perExMap[key] = ((delta * 10.0).roundToInt() / 10.0)
            val pct = if (startWeight > 0.0) (delta / startWeight) * 100.0 else 0.0
            if (delta > bestDelta) {
                bestDelta = delta
                bestPct = pct
                bestExName = chronological.last().exerciseName
            }
        }
    }

    return LiftUpgradeSummary(
        totalUpgradeKg = (totalDelta * 10.0).roundToInt() / 10.0,
        bestExercise = bestExName,
        bestDeltaKg = (bestDelta * 10.0).roundToInt() / 10.0,
        bestPercent = (bestPct * 10.0).roundToInt() / 10.0,
        perExerciseUpgrades = perExMap.entries.sortedByDescending { it.value }.take(25).associate { it.key to it.value }
    )
}

fun effectiveFoodWaterLiters(meals: List<MealItem>): Double {
    val totalMl = meals
        .filter { it.eaten && !it.mealSlot.equals("Drink", ignoreCase = true) }
        .sumOf { it.waterMl.coerceAtLeast(0) }
    return totalMl / 1000.0
}

fun estimateOneRepMaxKg(weightKg: Double, reps: Int): Double {
    if (weightKg <= 0.0) return 0.0
    val safeReps = reps.coerceIn(1, 30)
    val est = if (safeReps == 1) weightKg else weightKg * (1.0 + safeReps / 30.0)
    return (est * 10.0).roundToInt() / 10.0
}

enum class BadgeIconKind {
    TROPHY,
    FLAME,
    MEDAL,
    CROWN_BARBELL,
    STAR_PR,
    TREND_UP
}

data class IronAchievementBadge(
    val id: String,
    val title: String,
    val subtitle: String,
    val detailLine: String,
    val iconKind: BadgeIconKind,
    val unlocked: Boolean,
    val shortChipLabel: String
)

fun computeAchievementBadges(
    profile: UserProfile,
    logs: List<WorkoutLog>
): List<IronAchievementBadge> {
    val completed = logs.filter { it.completed && it.weightKg > 0.0 }
    val maxSingleLoad = completed.maxByOrNull { it.weightKg }
    val max1RmLog = completed.maxByOrNull { estimateOneRepMaxKg(it.weightKg, it.reps) }
    val best1Rm = max1RmLog?.let { estimateOneRepMaxKg(it.weightKg, it.reps) } ?: 0.0

    // Group volume by exercise + month/day proxy (or per recent session)
    val sessionVolumes = completed
        .groupBy { (it.createdAt?.seconds ?: 0L) / 86400L }
        .values
        .map { dayLogs -> dayLogs.sumOf { it.weightKg * it.reps }.roundToInt() }
    val maxSessionVolume = sessionVolumes.maxOrNull() ?: 0

    val totalSessions = completed
        .map { (it.createdAt?.seconds ?: 0L) / 86400L }
        .distinct()
        .size
        .coerceAtLeast(profile.streakDays)

    val hit100Kg = (maxSingleLoad?.weightKg ?: 0.0) >= 100.0 || best1Rm >= 100.0
    val dateFmt = java.text.SimpleDateFormat("MMM d, yyyy", Locale.US)
    val clubDate = maxSingleLoad?.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "In Progress"

    return listOf(
        IronAchievementBadge(
            id = "club_100kg",
            title = "100 KG Club",
            subtitle = if (maxSingleLoad != null) {
                "Milestone: ${String.format(Locale.US, "%.1f", maxSingleLoad.weightKg)} kg × ${maxSingleLoad.reps} rep${if (maxSingleLoad.reps == 1) "" else "s"}"
            } else {
                "Log a 100 kg lift or 1RM to unlock"
            },
            detailLine = if (hit100Kg) "Gold badge on: $clubDate" else "Target: 100.0 kg milestone",
            iconKind = BadgeIconKind.TROPHY,
            unlocked = hit100Kg,
            shortChipLabel = "100 KG Club"
        ),
        IronAchievementBadge(
            id = "session_streak",
            title = if (totalSessions >= 10) "10-Session Streak" else "${totalSessions}-Session Streak",
            subtitle = "${profile.streakDays} consecutive active days",
            detailLine = if (totalSessions >= 10) "Gold consistency badge unlocked" else "${(10 - totalSessions).coerceAtLeast(1)} sessions to Gold",
            iconKind = BadgeIconKind.FLAME,
            unlocked = totalSessions >= 3 || profile.streakDays >= 1,
            shortChipLabel = "${profile.streakDays}d Streak"
        ),
        IronAchievementBadge(
            id = "all_time_1rm",
            title = if (best1Rm > 0.0) "All-Time 1RM: ${String.format(Locale.US, "%.1f", best1Rm)} kg" else "All-Time 1RM",
            subtitle = max1RmLog?.exerciseName?.let { "Est. 1RM • $it" } ?: "Est. 1RM",
            detailLine = if (best1Rm > 0.0) "Verified peak strength" else "Complete your first heavy set",
            iconKind = BadgeIconKind.MEDAL,
            unlocked = best1Rm > 0.0,
            shortChipLabel = if (best1Rm > 0.0) "${String.format(Locale.US, "%.0f", best1Rm)}kg 1RM" else "1RM Medal"
        ),
        IronAchievementBadge(
            id = "volume_king",
            title = if (maxSessionVolume > 0) "Volume King: ${String.format(Locale.US, "%,d", maxSessionVolume)} kg" else "Volume King",
            subtitle = "Max session volume",
            detailLine = if (maxSessionVolume >= 1500) "Elite workload badge unlocked" else "Build session tonnage to 1,500+ kg",
            iconKind = BadgeIconKind.CROWN_BARBELL,
            unlocked = maxSessionVolume > 0,
            shortChipLabel = "Volume King"
        ),
        IronAchievementBadge(
            id = "pr_hunter",
            title = "PR Trophy Hunter",
            subtitle = "${profile.lifetimeTrophies} lifetime PR trophies earned",
            detailLine = "${profile.monthlyTrophies} earned this month",
            iconKind = BadgeIconKind.STAR_PR,
            unlocked = profile.lifetimeTrophies >= 1,
            shortChipLabel = "${profile.lifetimeTrophies} PRs"
        ),
        IronAchievementBadge(
            id = "lift_upgrader",
            title = "Most Improved Lifter",
            subtitle = "+${String.format(Locale.US, "%.1f", profile.totalLiftUpgradeKg)} kg total lift upgrade",
            detailLine = if (profile.bestUpgradeExercise.isNotBlank()) "Top gain: ${profile.bestUpgradeExercise}" else "Beat your starting load to unlock",
            iconKind = BadgeIconKind.TREND_UP,
            unlocked = profile.totalLiftUpgradeKg > 0.0,
            shortChipLabel = "+${String.format(Locale.US, "%.0f", profile.totalLiftUpgradeKg)}kg Gain"
        )
    )
}

fun badgeDisplayLabel(badgeId: String): Pair<String, BadgeIconKind> = when (badgeId) {
    "club_100kg" -> "100 KG Club" to BadgeIconKind.TROPHY
    "session_streak" -> "10-Session Streak" to BadgeIconKind.FLAME
    "all_time_1rm" -> "All-Time 1RM" to BadgeIconKind.MEDAL
    "volume_king" -> "Volume King" to BadgeIconKind.CROWN_BARBELL
    "pr_hunter" -> "PR Hunter" to BadgeIconKind.STAR_PR
    "lift_upgrader" -> "Lift Upgrader" to BadgeIconKind.TREND_UP
    else -> badgeId.replace("_", " ").take(18) to BadgeIconKind.TROPHY
}

data class PrivateVaultPhoto(
    val id: String,
    val fileName: String,
    val filePath: String,
    val dateLabel: String,
    val dayNumber: Int,
    val weightKg: Double,
    val note: String,
    val timestampMs: Long
)

data class BodyScanInsight(
    val index: Int,
    val title: String,
    val detail: String
)

data class BodyScanResult(
    val summary: String,
    val insights: List<BodyScanInsight>,
    val scannedAtLabel: String
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Athlete",
    val handle: String = "",
    val bannerUri: String = "",
    val avatarUri: String = "",
    val email: String = "",
    val phone: String = "",
    val bio: String = "Forging strength every session.",
    val dobDay: Int = 14,
    val dobMonth: Int = 5,
    val dobYear: Int = 2000,
    val gender: String = GenderOption.MALE.name,
    val weightKg: Double = 76.0,
    val heightCm: Double = 180.0,
    val weightUnit: String = "KG",
    val heightUnit: String = "CM",
    val unitSystem: String = UNIT_EU_METRIC,
    val activityLevel: String = ActivityLevelOption.VERY_ACTIVE.name,
    val allergies: List<String> = emptyList(),
    val goalPhase: String = GoalPhase.LEAN_BULK.name,
    val dailyCalories: Int = 2780,
    val proteinTargetG: Int = 165,
    val carbsTargetG: Int = 340,
    val fatsTargetG: Int = 78,
    val onboardingCompleted: Boolean = false,
    val publicProfile: Boolean = true,
    val hideWeightStats: Boolean = false,
    val darkMode: Boolean = false,
    val twoFactorEnabled: Boolean = false,
    val pinnedBadges: List<String> = emptyList(),
    val streakDays: Int = 1,
    val restDaysOfWeek: List<Int> = listOf(7),
    val holidayModeEnabled: Boolean = false,
    val holidayUntilMs: Long = 0L,
    val streakFreezeUntilMs: Long = 0L,
    val monthlyTrophies: Int = 0,
    val lifetimeTrophies: Int = 0,
    val trophyMonthKey: String = currentMonthKey(),
    val totalLiftUpgradeKg: Double = 0.0,
    val bestUpgradeExercise: String = "",
    val bestUpgradeDeltaKg: Double = 0.0,
    val bestUpgradePercent: Double = 0.0,
    val exerciseUpgrades: Map<String, Double> = emptyMap(),
    val wearableSource: String = "Android Step Sensor",
    val dailySteps: Int = 0,
    val sleepMinutes: Int = 465,
    val waterLiters: Double = 1.25,
    val loggedDrinks: List<Map<String, Any>> = emptyList(),
    val supplementsChecked: List<String> = emptyList(),
    val customSupplements: List<String> = emptyList(),
    val mealReminders: Boolean = true,
    val preWorkoutReminders: Boolean = true,
    val hydrationReminders: Boolean = true,
    val trainingStartReminders: Boolean = true,
    val timerAlerts: Boolean = true,
    val socialAlerts: Boolean = true,
    val prAlerts: Boolean = true,
    val weeklyDigestEmail: Boolean = true,
    val monthlyRecapEmail: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedDrinks(): List<LoggedDrinkItem> = loggedDrinks.mapNotNull { map ->
        val name = map["name"] as? String ?: return@mapNotNull null
        LoggedDrinkItem(
            name = name,
            volumeMl = (map["volumeMl"] as? Number)?.toInt() ?: 250,
            hydrationMl = (map["hydrationMl"] as? Number)?.toInt() ?: 250,
            calories = (map["calories"] as? Number)?.toInt() ?: 0,
            category = map["category"] as? String ?: "WATER",
            timeLabel = map["timeLabel"] as? String ?: ""
        )
    }
}

@Keep
@IgnoreExtraProperties
data class AthleteProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Athlete",
    val handle: String = "",
    val bannerUri: String = "",
    val avatarUri: String = "",
    val bio: String = "",
    val goalPhase: String = GoalPhase.LEAN_BULK.name,
    val publicProfile: Boolean = true,
    val hideWeightStats: Boolean = false,
    val monthlyTrophies: Int = 0,
    val lifetimeTrophies: Int = 0,
    val trophyMonthKey: String = currentMonthKey(),
    val totalLiftUpgradeKg: Double = 0.0,
    val bestUpgradeExercise: String = "",
    val bestUpgradeDeltaKg: Double = 0.0,
    val bestUpgradePercent: Double = 0.0,
    val exerciseUpgrades: Map<String, Double> = emptyMap(),
    val streakDays: Int = 1,
    val pinnedBadges: List<String> = emptyList(),
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val totalLikesCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExercisePrescription(
    val name: String = "",
    val sets: Int = 4,
    val reps: Int = 8,
    val targetWeightKg: Double = 60.0,
    val restSeconds: Int = 90,
    val progressionNote: String = ""
)

@Keep
@IgnoreExtraProperties
data class WorkoutPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val splitType: String = "Push / Pull / Legs",
    val daysPerWeek: Int = 4,
    val focusDay: String = "Push Day (Chest & Triceps)",
    val exercises: List<Map<String, Any>> = emptyList(),
    val sourceAuthorName: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedExercises(): List<ExercisePrescription> = exercises.mapNotNull { map ->
        val name = map["name"] as? String ?: return@mapNotNull null
        ExercisePrescription(
            name = name,
            sets = (map["sets"] as? Number)?.toInt() ?: 4,
            reps = (map["reps"] as? Number)?.toInt() ?: 8,
            targetWeightKg = (map["targetWeightKg"] as? Number)?.toDouble() ?: 60.0,
            restSeconds = (map["restSeconds"] as? Number)?.toInt() ?: 90,
            progressionNote = map["progressionNote"] as? String ?: ""
        )
    }
}

enum class PrType(val label: String, val trophies: Int) {
    NONE("Standard Set", 0),
    REP_PR("Rep PR", 1),
    WEIGHT_PR("Weight / 1RM PR", 3);

    companion object {
        fun fromRaw(raw: String): PrType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

@Keep
@IgnoreExtraProperties
data class WorkoutLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val exerciseName: String = "",
    val weightKg: Double = 0.0,
    val reps: Int = 1,
    val setNumber: Int = 1,
    val totalSets: Int = 4,
    val prType: String = PrType.NONE.name,
    val trophiesAwarded: Int = 0,
    val monthKey: String = currentMonthKey(),
    val completed: Boolean = true,
    val setType: String = SetTypeTag.NORMAL.name,
    @ServerTimestamp val createdAt: Timestamp? = null
)

fun evaluateSetPr(
    exerciseName: String,
    weightKg: Double,
    reps: Int,
    previousLogs: List<WorkoutLog>
): PrType {
    val matching = previousLogs.filter {
        it.exerciseName.equals(exerciseName, ignoreCase = true) && it.completed
    }
    if (matching.isEmpty()) {
        return if (weightKg > 0.0) PrType.WEIGHT_PR else PrType.REP_PR
    }
    val maxWeight = matching.maxOf { it.weightKg }
    if (weightKg > maxWeight) {
        return PrType.WEIGHT_PR
    }
    val maxRepsAtOrAboveWeight = matching
        .filter { it.weightKg >= weightKg }
        .maxOfOrNull { it.reps } ?: 0
    if (reps > maxRepsAtOrAboveWeight) {
        return PrType.REP_PR
    }
    return PrType.NONE
}

@Keep
@IgnoreExtraProperties
data class MealItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mealSlot: String = "Post-Workout",
    val title: String = "",
    val description: String = "",
    val calories: Int = 0,
    val proteinG: Int = 0,
    val carbsG: Int = 0,
    val fatsG: Int = 0,
    val waterMl: Int = 180,
    val isCustom: Boolean = false,
    val allergySafeTags: List<String> = emptyList(),
    val ingredients: List<String> = emptyList(),
    val eaten: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProgressEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateLabel: String = "",
    val weightKg: Double = 75.0,
    val photoUri: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowingRelation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetUid: String = "",
    val targetName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TrophyArchive(
    @DocumentId val id: String = "",
    val userId: String = "",
    val monthKey: String = "",
    val monthLabel: String = "",
    val trophies: Int = 0,
    val finalRank: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ArenaPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val postType: String = "PR_MILESTONE",
    val title: String = "",
    val body: String = "",
    val visibility: String = "PUBLIC",
    val mediaUri: String = "",
    val mediaType: String = "NONE", // NONE, IMAGE, VIDEO
    val exerciseName: String = "",
    val liftDeltaKg: Double = 0.0,
    val prWeightKg: Double = 0.0,
    val prReps: Int = 1,
    val trophiesAwarded: Int = 0,
    val splitTitle: String = "",
    val splitExercises: List<Map<String, Any>> = emptyList(),
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val sharesCount: Int = 0,
    val likedByUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ArenaComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatChannel(
    @DocumentId val id: String = "",
    val name: String = "",
    val channelType: String = "COMMUNITY",
    val publicChannel: Boolean = true,
    val memberUids: List<String> = emptyList(),
    val lastMessage: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val publicChannel: Boolean = true,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class PrMilestoneCelebration(
    val exerciseName: String,
    val weightKg: Double,
    val reps: Int,
    val prType: PrType
)

data class EmailTemplatePreview(
    val id: String,
    val category: String,
    val subject: String,
    val headline: String,
    val bodyParagraphs: List<String>,
    val statHighlights: List<Pair<String, String>>,
    val ctaLabel: String
)

object IronEmailTemplates {
    fun buildAll(profile: UserProfile, currentRank: Int): List<EmailTemplatePreview> {
        val phase = GoalPhase.fromRaw(profile.goalPhase)
        val allergySummary = if (profile.allergies.isEmpty()) "None" else profile.allergies.joinToString(", ")
        val sleepHours = profile.sleepMinutes / 60
        val sleepMins = profile.sleepMinutes % 60
        return listOf(
            EmailTemplatePreview(
                id = "welcome",
                category = "Welcome & Verification",
                subject = "Welcome to IRON — Your Athlete Profile Is Verified",
                headline = "Forge Your Body. Fuel Your Potential.",
                bodyParagraphs = listOf(
                    "Welcome ${profile.displayName}. Your IRON athlete account is active and synchronized via Google Identity.",
                    "Your AI Nutrition Engine is calibrated to ${phase.title} (${profile.dailyCalories} kcal/day) with strict allergy guards: $allergySummary."
                ),
                statHighlights = listOf(
                    "Goal Phase" to phase.title,
                    "Daily Target" to "${profile.dailyCalories} kcal",
                    "Macros" to "${profile.proteinTargetG}P • ${profile.carbsTargetG}C • ${profile.fatsTargetG}F"
                ),
                ctaLabel = "Launch Today's Split"
            ),
            EmailTemplatePreview(
                id = "password_reset",
                category = "Account Security",
                subject = "IRON Security — Instant Account Access & Recovery",
                headline = "Secure Account Recovery",
                bodyParagraphs = listOf(
                    "Your IRON account is protected with passwordless Google Identity & Credential Manager verification.",
                    "If you need to restore access on a new phone, sign in with your verified Google account or use your recovery verification link."
                ),
                statHighlights = listOf(
                    "Protected Email" to (profile.email.ifBlank { "Verified Google Account" }),
                    "Auth Method" to "Google Identity",
                    "Status" to "Protected"
                ),
                ctaLabel = "Verify Account Access"
            ),
            EmailTemplatePreview(
                id = "weekly_digest",
                category = "Weekly Performance Digest",
                subject = "IRON Weekly Digest — ${profile.streakDays}-Day Streak & +${String.format(Locale.US, "%.1f", profile.totalLiftUpgradeKg)}kg Gains",
                headline = "Weekly Performance Telemetry",
                bodyParagraphs = listOf(
                    "Strong consistency this week, ${profile.displayName}. Your body weight, lift progression, hydration, and wearable telemetry are summarized below.",
                    if (profile.sleepMinutes < 390) "Recovery Note: Sleep averaged ${sleepHours}h ${sleepMins}m. Prioritize 7.5+ hours tonight to protect strength progression."
                    else "Recovery Optimal: Sleep averaged ${sleepHours}h ${sleepMins}m — prime readiness for progressive overload."
                ),
                statHighlights = listOf(
                    "Body Weight" to String.format(Locale.US, "%.1f kg", profile.weightKg),
                    "Total Lift Upgrade" to "+${String.format(Locale.US, "%.1f", profile.totalLiftUpgradeKg)} kg",
                    "Avg Sleep" to "${sleepHours}h ${sleepMins}m",
                    "Arena Rank" to "#$currentRank"
                ),
                ctaLabel = "Open Performance Dashboard"
            ),
            EmailTemplatePreview(
                id = "monthly_reset",
                category = "Monthly Reset Recap",
                subject = "IRON Arena — Monthly Progression Leaderboard Reset",
                headline = "Month Complete. New Progression Season.",
                bodyParagraphs = listOf(
                    "On the 1st of the month, your ${profile.monthlyTrophies} monthly PR trophies and +${String.format(Locale.US, "%.1f", profile.totalLiftUpgradeKg)} kg lift upgrades archive into your Lifetime Cabinet.",
                    "Every athlete starts a fresh progression race on the 1st. Log your baseline set to enter the leaderboard!"
                ),
                statHighlights = listOf(
                    "Season Rank" to "#$currentRank",
                    "Lift Upgrades" to "+${String.format(Locale.US, "%.1f", profile.totalLiftUpgradeKg)} kg",
                    "Lifetime Trophies" to "${profile.lifetimeTrophies}",
                    "Next Reset" to "In ${daysUntilMonthReset()} days"
                ),
                ctaLabel = "Enter IRON Arena"
            )
        )
    }
}

// --- SCREEN 12B: SET TYPE TAGS (W/N/D/F) & PLATE CALCULATOR ---

enum class SetTypeTag(val code: String, val fullName: String) {
    WARMUP("W", "Warm-up"),
    NORMAL("N", "Normal"),
    DROP("D", "Drop Set"),
    SUPERSET("SS", "Superset"),
    FAILURE("F", "Failure");

    fun next(): SetTypeTag = when (this) {
        NORMAL -> WARMUP
        WARMUP -> DROP
        DROP -> SUPERSET
        SUPERSET -> FAILURE
        FAILURE -> NORMAL
    }

    companion object {
        fun fromRaw(raw: String): SetTypeTag =
            entries.firstOrNull { it.name == raw || it.code.equals(raw, ignoreCase = true) } ?: NORMAL
    }
}

data class PlateCount(
    val plateWeight: Double,
    val countPerSide: Int
)

data class PlateBreakdown(
    val barWeight: Double,
    val unitLabel: String,
    val platesPerSide: List<PlateCount>,
    val achievedTotal: Double,
    val remainder: Double
)

fun calculatePlatesPerSide(totalWeightKg: Double, unitSystem: String): PlateBreakdown {
    val isImperial = unitSystem == UNIT_US_IMPERIAL
    val bar = if (isImperial) 45.0 else 20.0
    val unit = if (isImperial) "lb" else "kg"
    val totalDisplay = if (isImperial) kgToDisplayWeight(totalWeightKg, UNIT_US_IMPERIAL) else totalWeightKg
    val standardPlates = if (isImperial) {
        listOf(45.0, 35.0, 25.0, 10.0, 5.0, 2.5)
    } else {
        listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)
    }

    if (totalDisplay <= bar) {
        return PlateBreakdown(
            barWeight = bar,
            unitLabel = unit,
            platesPerSide = emptyList(),
            achievedTotal = bar,
            remainder = 0.0
        )
    }

    var remainingPerSide = (totalDisplay - bar) / 2.0
    val result = mutableListOf<PlateCount>()
    var addedPerSide = 0.0

    for (plate in standardPlates) {
        val count = (remainingPerSide / plate).toInt()
        if (count > 0) {
            result.add(PlateCount(plate, count))
            addedPerSide += count * plate
            remainingPerSide -= count * plate
        }
    }

    val achieved = bar + (addedPerSide * 2.0)
    val rem = ((totalDisplay - achieved) * 10.0).roundToInt() / 10.0
    return PlateBreakdown(
        barWeight = bar,
        unitLabel = unit,
        platesPerSide = result,
        achievedTotal = (achieved * 10.0).roundToInt() / 10.0,
        remainder = rem.coerceAtLeast(0.0)
    )
}

// --- TROPHIES (6) VS 25 BADGES SEPARATION ---

enum class IronTrophyKind {
    BRONZE,
    SILVER,
    GOLD,
    IRON_PR_ANVIL,
    THREE_STAR,
    FIVE_STAR_MASTER
}

data class IronTrophyItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val requirement: String,
    val kind: IronTrophyKind,
    val unlocked: Boolean,
    val countLabel: String
)

fun computeIronTrophies(profile: UserProfile, logs: List<WorkoutLog>): List<IronTrophyItem> {
    val prCount = logs.count { it.completed && it.prType != PrType.NONE.name }.coerceAtLeast(profile.lifetimeTrophies)
    val weightPrCount = logs.count { it.completed && it.prType == PrType.WEIGHT_PR.name }
    val totalSessions = logs.filter { it.completed }.map { (it.createdAt?.seconds ?: 0L) / 86400L }.distinct().size
        .coerceAtLeast(profile.streakDays)

    return listOf(
        IronTrophyItem(
            id = "trophy_bronze",
            title = "Bronze Trophy",
            subtitle = "First strength milestone",
            requirement = "Earn 1+ PR Trophy",
            kind = IronTrophyKind.BRONZE,
            unlocked = prCount >= 1 || totalSessions >= 1,
            countLabel = if (prCount >= 1) "Unlocked" else "$totalSessions/1"
        ),
        IronTrophyItem(
            id = "trophy_silver",
            title = "Silver Trophy",
            subtitle = "Consistent lifter",
            requirement = "Earn 5+ PR Trophies",
            kind = IronTrophyKind.SILVER,
            unlocked = prCount >= 5,
            countLabel = "$prCount/5"
        ),
        IronTrophyItem(
            id = "trophy_gold",
            title = "Gold Trophy",
            subtitle = "Arena podium contender",
            requirement = "Earn 12+ PR Trophies",
            kind = IronTrophyKind.GOLD,
            unlocked = prCount >= 12,
            countLabel = "$prCount/12"
        ),
        IronTrophyItem(
            id = "trophy_iron_anvil",
            title = "Iron PR Trophy",
            subtitle = "Forged heavy Weight PR",
            requirement = "Break 3+ Weight PRs",
            kind = IronTrophyKind.IRON_PR_ANVIL,
            unlocked = weightPrCount >= 3 || profile.totalLiftUpgradeKg >= 15.0,
            countLabel = "${weightPrCount.coerceAtLeast(if (profile.totalLiftUpgradeKg >= 15.0) 3 else 0)}/3"
        ),
        IronTrophyItem(
            id = "trophy_3_star",
            title = "3-Star Trophy",
            subtitle = "Monthly progression elite",
            requirement = "14+ day streak & 20+ PRs",
            kind = IronTrophyKind.THREE_STAR,
            unlocked = profile.streakDays >= 14 && prCount >= 20,
            countLabel = "${profile.streakDays}d • $prCount PR"
        ),
        IronTrophyItem(
            id = "trophy_5_star",
            title = "5-Star Master",
            subtitle = "Grandmaster of IRON",
            requirement = "30+ day streak & 50+ PRs",
            kind = IronTrophyKind.FIVE_STAR_MASTER,
            unlocked = profile.streakDays >= 30 && prCount >= 50,
            countLabel = "${profile.streakDays}d • $prCount PR"
        )
    )
}

enum class BadgeShapeKind {
    SHIELD,
    STAR,
    MEDAL
}

data class IronMilestoneBadge(
    val id: String,
    val title: String,
    val category: String,
    val requirement: String,
    val shape: BadgeShapeKind,
    val tierColorHex: Long,
    val unlocked: Boolean,
    val shortChipLabel: String
)

/**
 * Computes all 25 flat-vector milestone badges (shields, stars, and medals) distinct from the 6 Trophies.
 */
fun computeTwentyFiveBadges(
    profile: UserProfile,
    logs: List<WorkoutLog>,
    meals: List<MealItem> = emptyList()
): List<IronMilestoneBadge> {
    val completed = logs.filter { it.completed && it.weightKg > 0.0 }
    val maxSingleLoad = completed.maxOfOrNull { it.weightKg } ?: 0.0
    val best1Rm = completed.maxOfOrNull { estimateOneRepMaxKg(it.weightKg, it.reps) } ?: 0.0
    val totalSets = completed.size
    val totalVolumeKg = completed.sumOf { it.weightKg * it.reps }.roundToInt()
    val maxSessionVolume = completed
        .groupBy { (it.createdAt?.seconds ?: 0L) / 86400L }
        .values
        .maxOfOrNull { dayLogs -> dayLogs.sumOf { it.weightKg * it.reps }.roundToInt() } ?: 0
    val uniqueDays = completed.map { (it.createdAt?.seconds ?: 0L) / 86400L }.distinct().size.coerceAtLeast(profile.streakDays)
    val distinctExercises = completed.map { normalizeExerciseKey(it.exerciseName) }.distinct().size
    val eatenMealsCount = meals.count { it.eaten }
    val hydrationLiters = profile.waterLiters + effectiveFoodWaterLiters(meals)
    val blue = 0xFF1E3A8A
    val teal = 0xFF0F766E
    val emerald = 0xFF15803D
    val gold = 0xFFD4AF37
    val crimson = 0xFFB91C1C
    val indigo = 0xFF4338CA

    return listOf(
        // Strength Shields (1–6)
        IronMilestoneBadge("badge_first_iron", "First Iron", "Strength", "Log your first set", BadgeShapeKind.SHIELD, blue, totalSets >= 1, "First Iron"),
        IronMilestoneBadge("club_60kg", "60 KG Plate", "Strength", "Lift 60 kg or higher", BadgeShapeKind.SHIELD, blue, maxSingleLoad >= 60.0, "60 KG"),
        IronMilestoneBadge("club_100kg", "100 KG Club", "Strength", "Hit 100 kg load or 1RM", BadgeShapeKind.SHIELD, gold, maxSingleLoad >= 100.0 || best1Rm >= 100.0, "100 KG Club"),
        IronMilestoneBadge("club_140kg", "140 KG Titan", "Strength", "Hit 140 kg load or 1RM", BadgeShapeKind.SHIELD, crimson, maxSingleLoad >= 140.0 || best1Rm >= 140.0, "140 KG"),
        IronMilestoneBadge("club_180kg", "180 KG Apex", "Strength", "Hit 180 kg load or 1RM", BadgeShapeKind.SHIELD, indigo, maxSingleLoad >= 180.0 || best1Rm >= 180.0, "180 KG"),
        IronMilestoneBadge("all_time_1rm", "All-Time 1RM", "Strength", "Record a verified 1RM", BadgeShapeKind.MEDAL, gold, best1Rm > 0.0, if (best1Rm > 0) "${best1Rm.roundToInt()}kg 1RM" else "1RM Medal"),

        // Consistency & Streak Stars (7–12)
        IronMilestoneBadge("streak_3d", "3-Day Spark", "Streak", "3 active training days", BadgeShapeKind.STAR, emerald, profile.streakDays >= 3, "3d Streak"),
        IronMilestoneBadge("streak_7d", "7-Day Rhythm", "Streak", "Full week streak", BadgeShapeKind.STAR, emerald, profile.streakDays >= 7, "7d Streak"),
        IronMilestoneBadge("session_streak", "10-Session Streak", "Streak", "10+ completed sessions", BadgeShapeKind.STAR, gold, uniqueDays >= 10, "${uniqueDays}d Streak"),
        IronMilestoneBadge("streak_21d", "21-Day Habit", "Streak", "21-day iron streak", BadgeShapeKind.STAR, blue, profile.streakDays >= 21, "21d Habit"),
        IronMilestoneBadge("streak_30d", "30-Day Unbroken", "Streak", "30-day unbroken streak", BadgeShapeKind.STAR, indigo, profile.streakDays >= 30, "30d Streak"),
        IronMilestoneBadge("streak_shield", "Smart Recovery", "Streak", "Configure rest days", BadgeShapeKind.SHIELD, teal, profile.restDaysOfWeek.isNotEmpty(), "Rest Shield"),

        // Volume & Tonnage Medals (13–18)
        IronMilestoneBadge("sets_10", "10 Working Sets", "Volume", "Complete 10 sets", BadgeShapeKind.MEDAL, blue, totalSets >= 10, "10 Sets"),
        IronMilestoneBadge("sets_50", "50 Working Sets", "Volume", "Complete 50 sets", BadgeShapeKind.MEDAL, indigo, totalSets >= 50, "50 Sets"),
        IronMilestoneBadge("sets_200", "200 Set Grinder", "Volume", "Complete 200 sets", BadgeShapeKind.MEDAL, crimson, totalSets >= 200, "200 Sets"),
        IronMilestoneBadge("volume_king", "Volume King", "Volume", "1,500+ kg in one session", BadgeShapeKind.MEDAL, gold, maxSessionVolume >= 1500, "Volume King"),
        IronMilestoneBadge("tonnage_10k", "10-Ton Lifter", "Volume", "Move 10,000+ kg total", BadgeShapeKind.SHIELD, blue, totalVolumeKg >= 10_000, "10 Ton"),
        IronMilestoneBadge("tonnage_50k", "50-Ton Forge", "Volume", "Move 50,000+ kg total", BadgeShapeKind.SHIELD, crimson, totalVolumeKg >= 50_000, "50 Ton"),

        // Progression, Variety & Nutrition (19–25)
        IronMilestoneBadge("pr_hunter", "PR Hunter", "Progression", "Break your first PR", BadgeShapeKind.STAR, gold, profile.lifetimeTrophies >= 1, "${profile.lifetimeTrophies} PRs"),
        IronMilestoneBadge("lift_upgrader", "Most Improved", "Progression", "Upgrade a lift by +5 kg", BadgeShapeKind.STAR, blue, profile.totalLiftUpgradeKg >= 5.0, "+${profile.totalLiftUpgradeKg.roundToInt()}kg Gain"),
        IronMilestoneBadge("versatile_5", "5-Lift Specialist", "Variety", "Train 5+ distinct lifts", BadgeShapeKind.MEDAL, teal, distinctExercises >= 5, "5 Lifts"),
        IronMilestoneBadge("versatile_12", "Full Arsenal", "Variety", "Train 12+ distinct lifts", BadgeShapeKind.MEDAL, indigo, distinctExercises >= 12, "12 Lifts"),
        IronMilestoneBadge("hydro_hero", "Hydration Locked", "Fuel", "Reach 2.5L daily water", BadgeShapeKind.SHIELD, teal, hydrationLiters >= 2.5, "2.5L H2O"),
        IronMilestoneBadge("fuel_tracker", "Macro Disciplined", "Fuel", "Check off 3+ meals", BadgeShapeKind.MEDAL, emerald, eatenMealsCount >= 3, "Fuel Lock"),
        IronMilestoneBadge("supp_stack", "Daily Stack", "Fuel", "Log 2+ supplements", BadgeShapeKind.SHIELD, emerald, profile.supplementsChecked.size >= 2, "Supp Stack")
    )
}

// --- SCREEN 13B: POST-WORKOUT SUMMARY DATA ---

data class ExerciseSessionBreakdown(
    val exerciseName: String,
    val setsCompleted: Int,
    val peakWeightKg: Double,
    val totalVolumeKg: Double,
    val hasPr: Boolean
)

data class PostWorkoutSummaryData(
    val sessionTitle: String,
    val durationSeconds: Int,
    val totalSets: Int,
    val totalVolumeKg: Double,
    val prsBroken: List<WorkoutLog>,
    val sessionLogs: List<WorkoutLog>,
    val exerciseBreakdowns: List<ExerciseSessionBreakdown>,
    val completedAtLabel: String
)

// --- SCREENS 21, 21B & 22: CALENDAR HISTORY, AI AUTO PR DAY & SAVED WEEK ARCHIVE ---

data class PrWarmupStep(
    val label: String,
    val percentLabel: String,
    val weightKg: Double,
    val reps: Int,
    val restSeconds: Int
)

data class PrAttemptStep(
    val attemptNumber: Int,
    val tierLabel: String,
    val targetWeightKg: Double,
    val confidenceNote: String
)

data class AiPrDayPlan(
    val scheduledDateLabel: String,
    val headline: String,
    val primaryLift: String,
    val currentEstimated1RmKg: Double,
    val targetNewPrKg: Double,
    val readinessRationale: String,
    val warmups: List<PrWarmupStep>,
    val attempts: List<PrAttemptStep>
)

data class SavedWeekArchiveItem(
    val weekId: String,
    val startDateLabel: String,
    val endDateLabel: String,
    val planTitle: String,
    val sessionsCount: Int,
    val totalSets: Int,
    val totalVolumeKg: Double,
    val prCount: Int,
    val logs: List<WorkoutLog>
)

/**
 * Strictly the Big-3 Powerlifts allowed for PR Day testing (Bench Press, Squat, Deadlift only).
 */
val BIG_THREE_PR_LIFTS: List<String> = listOf(
    "Barbell Bench Press",
    "Barbell Back Squat",
    "Barbell Deadlift"
)

data class ScheduledPrDayMarker(
    val id: String,
    val liftName: String,
    val dateKey: String,
    val dateLabel: String,
    val targetWeightKg: Double,
    val cadenceLabel: String
)

/**
 * Deterministic, science-based Big-3 PR Day calculator (NO AI required).
 * Computes recommended test date from last logged heavy lift + user-chosen cadence,
 * avoids scheduled rest days, and generates exact warm-up pyramid + 3 attempt targets.
 */
fun buildBigThreePrDayPlan(
    requestedLift: String,
    logs: List<WorkoutLog>,
    profile: UserProfile,
    cadenceWeeks: Int = 6,
    customDaysFromNow: Int? = null
): AiPrDayPlan {
    val lift = BIG_THREE_PR_LIFTS.firstOrNull { it.equals(requestedLift, ignoreCase = true) }
        ?: when {
            requestedLift.contains("squat", ignoreCase = true) -> "Barbell Back Squat"
            requestedLift.contains("deadlift", ignoreCase = true) -> "Barbell Deadlift"
            else -> "Barbell Bench Press"
        }

    val keywords = when (lift) {
        "Barbell Back Squat" -> listOf("squat")
        "Barbell Deadlift" -> listOf("deadlift")
        else -> listOf("bench")
    }

    val matching = logs.filter { log ->
        log.completed && log.weightKg > 0.0 && keywords.any { kw -> log.exerciseName.contains(kw, ignoreCase = true) }
    }

    val defaultBase1Rm = when (lift) {
        "Barbell Back Squat" -> (profile.weightKg * 1.35).coerceIn(60.0, 220.0)
        "Barbell Deadlift" -> (profile.weightKg * 1.65).coerceIn(70.0, 260.0)
        else -> (profile.weightKg * 1.05).coerceIn(45.0, 180.0)
    }

    val est1Rm = matching.maxOfOrNull { estimateOneRepMaxKg(it.weightKg, it.reps) } ?: defaultBase1Rm
    fun roundToPlate(kg: Double): Double = (kg / 2.5).roundToInt() * 2.5

    val safe1Rm = roundToPlate(est1Rm.coerceAtLeast(20.0))
    val targetPr = roundToPlate((safe1Rm * 1.025).coerceAtLeast(safe1Rm + 2.5))

    // Calculate recommended days until PR test based on last Big-3 session & chosen cadence
    val nowMs = System.currentTimeMillis()
    val lastSessionMs = matching.maxOfOrNull { (it.createdAt?.seconds ?: 0L) * 1000L } ?: 0L
    val daysSinceLast = if (lastSessionMs > 0L) ((nowMs - lastSessionMs) / 86_400_000L).toInt().coerceAtLeast(0) else 0
    val cadenceDays = (cadenceWeeks.coerceIn(1, 12)) * 7

    val rawDaysAhead = customDaysFromNow?.coerceIn(1, 90)
        ?: when {
            matching.size < 3 -> 7 // Ready after a 1-week lead-in
            daysSinceLast >= cadenceDays -> 2 // Cycle complete -> peak in 2 days
            else -> (cadenceDays - daysSinceLast).coerceIn(2, cadenceDays)
        }

    // Shift off any scheduled rest day so PR Day lands on an active training day
    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, rawDaysAhead) }
    repeat(7) {
        val calDow = cal.get(Calendar.DAY_OF_WEEK)
        val isoDay = if (calDow == Calendar.SUNDAY) 7 else calDow - 1
        if (isoDay in profile.restDaysOfWeek) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
    }
    val dateFmt = SimpleDateFormat("EEE, MMM d", Locale.US)
    val dateLabel = dateFmt.format(cal.time)

    val sleepHours = profile.sleepMinutes / 60.0
    val readinessNote = buildString {
        if (customDaysFromNow != null) {
            append("Custom PR test scheduled in $rawDaysAhead days. ")
        } else {
            append("Every $cadenceWeeks-week strength block selected (${matching.size} logged $lift sets analyzed). ")
        }
        if (sleepHours >= 7.0) {
            append("Sleep recovery (${String.format(Locale.US, "%.1f", sleepHours)}h) supports CNS peaking. Taper heavy volume 48h prior.")
        } else {
            append("Aim for 7.5h+ sleep and extra carbs 24h before test day to maximize neural drive.")
        }
    }

    val warmups = listOf(
        PrWarmupStep("Bar & Groove", "45%", roundToPlate(safe1Rm * 0.45).coerceAtLeast(20.0), 5, 90),
        PrWarmupStep("Speed Prep", "65%", roundToPlate(safe1Rm * 0.65).coerceAtLeast(20.0), 3, 120),
        PrWarmupStep("Neural Primer", "80%", roundToPlate(safe1Rm * 0.80).coerceAtLeast(20.0), 2, 150),
        PrWarmupStep("Heavy Single", "90%", roundToPlate(safe1Rm * 0.90).coerceAtLeast(20.0), 1, 180)
    )

    val attempts = listOf(
        PrAttemptStep(
            attemptNumber = 1,
            tierLabel = "Opener (97%)",
            targetWeightKg = roundToPlate(safe1Rm * 0.97).coerceAtLeast(20.0),
            confidenceNote = "Confident groove opener — lock technique & bar speed."
        ),
        PrAttemptStep(
            attemptNumber = 2,
            tierLabel = "Target PR (+2.5%)",
            targetWeightKg = targetPr,
            confidenceNote = "Primary new 1RM PR milestone after 3–4 min full CNS rest."
        ),
        PrAttemptStep(
            attemptNumber = 3,
            tierLabel = "Stretch PR (+5%)",
            targetWeightKg = roundToPlate((safe1Rm * 1.05).coerceAtLeast(targetPr + 2.5)),
            confidenceNote = "Only attempt if Attempt 2 moved cleanly with zero breakdown."
        )
    )

    return AiPrDayPlan(
        scheduledDateLabel = dateLabel,
        headline = "$lift Peak 1RM Test",
        primaryLift = lift,
        currentEstimated1RmKg = safe1Rm,
        targetNewPrKg = targetPr,
        readinessRationale = readinessNote,
        warmups = warmups,
        attempts = attempts
    )
}

