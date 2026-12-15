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

enum class ActivityLevelOption(val label: String, val multiplier: Double) {
    SEDENTARY("Sedentary", 1.2),
    LIGHT("Lightly Active", 1.375),
    MODERATE("Moderately Active", 1.55),
    VERY_ACTIVE("Very Active", 1.725),
    ATHLETE("Elite Athlete", 1.9);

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
    val cue: String
)

val EXERCISE_CATALOG = listOf(
    ExerciseCatalogItem("Barbell Bench Press", "Chest • Push", 4, 8, 80.0, 120, "Retract scapulae, lower to mid-chest, drive bar explosively."),
    ExerciseCatalogItem("Incline Dumbbell Press", "Upper Chest • Push", 4, 10, 30.0, 90, "30-degree bench angle, deep stretch at bottom."),
    ExerciseCatalogItem("Overhead Barbell Press", "Shoulders • Push", 4, 6, 50.0, 120, "Brace core and glutes, press bar vertically overhead."),
    ExerciseCatalogItem("Weighted Dips", "Chest & Triceps", 3, 10, 15.0, 90, "Slight forward lean, break parallel with elbows."),
    ExerciseCatalogItem("Cable Chest Fly", "Chest Isolation", 3, 12, 20.0, 90, "Soft elbows, squeeze pecs together at centerline."),
    ExerciseCatalogItem("Tricep Rope Pushdown", "Triceps", 3, 12, 25.0, 90, "Pin elbows to ribs, lock out and flare rope at bottom."),
    ExerciseCatalogItem("Barbell Back Squat", "Quads & Glutes • Legs", 4, 6, 100.0, 120, "Brace diaphragm, knees track over toes, hit full depth."),
    ExerciseCatalogItem("Romanian Deadlift", "Hamstrings & Glutes", 4, 8, 90.0, 120, "Hinge hips back keeping shins vertical and bar close."),
    ExerciseCatalogItem("Conventional Deadlift", "Posterior Chain • Pull", 3, 5, 130.0, 150, "Pull slack out of bar, push floor away with legs."),
    ExerciseCatalogItem("Leg Press", "Quads • Legs", 4, 10, 180.0, 120, "Control descent without lower back rounding off pad."),
    ExerciseCatalogItem("Bulgarian Split Squat", "Quads & Glutes", 3, 10, 22.5, 90, "Tall torso, drive through full front foot."),
    ExerciseCatalogItem("Seated Leg Curl", "Hamstrings", 3, 12, 45.0, 90, "Full knee extension start, hard squeeze at bottom."),
    ExerciseCatalogItem("Barbell Bent-Over Row", "Upper Back • Pull", 4, 8, 75.0, 120, "45-degree torso hinge, pull bar to lower sternum."),
    ExerciseCatalogItem("Weighted Pull-Ups", "Lats • Pull", 4, 8, 10.0, 120, "Full dead hang stretch, drive elbows down to ribs."),
    ExerciseCatalogItem("Lat Pulldown", "Lats • Pull", 4, 10, 65.0, 90, "Chest proud, pull bar to upper collarbone."),
    ExerciseCatalogItem("Seated Cable Row", "Mid Back • Pull", 3, 12, 60.0, 90, "Pause 1 second at full scapular retraction."),
    ExerciseCatalogItem("Face Pulls", "Rear Delts", 3, 15, 20.0, 90, "Pull rope toward forehead with external rotation."),
    ExerciseCatalogItem("Dumbbell Lateral Raise", "Side Delts", 4, 15, 12.0, 90, "Lead with elbows in scapular plane, control descent."),
    ExerciseCatalogItem("Barbell Bicep Curl", "Biceps", 3, 10, 35.0, 90, "Keep elbows locked at sides, zero torso swing."),
    ExerciseCatalogItem("Hammer Dumbbell Curl", "Brachialis & Forearms", 3, 12, 16.0, 90, "Neutral grip, controlled 2-second negative.")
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
