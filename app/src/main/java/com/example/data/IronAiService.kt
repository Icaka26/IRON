package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "IronAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class GeneratedWorkoutSplit(
    val title: String,
    val focusDay: String,
    val exercises: List<ExercisePrescription>
)

data class GeneratedMeal(
    val mealSlot: String,
    val title: String,
    val description: String,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatsG: Int,
    val waterMl: Int,
    val allergySafeTags: List<String>,
    val ingredients: List<String>
)

data class ExerciseFormGuide(
    val targetMuscles: String,
    val setupSteps: List<String>,
    val commonMistake: String,
    val recommendedRestRange: String
)

class IronAiService {

    private val workoutSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Concise workout split title"),
            "focusDay" to Schema.string(description = "Today's specific focus session, e.g. Push Day (Chest & Triceps)"),
            "exercises" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Exercise name"),
                        "sets" to Schema.integer(description = "Target working sets (2-6)"),
                        "reps" to Schema.integer(description = "Target reps per set (3-20)"),
                        "targetWeightKg" to Schema.double(description = "Recommended progressive overload weight in kg"),
                        "restSeconds" to Schema.integer(description = "Rest timer duration in seconds (90-120 recommended)"),
                        "progressionNote" to Schema.string(description = "Short coaching cue or progressive overload tip")
                    )
                ),
                description = "5 structured exercises for this training session"
            )
        )
    )

    private val mealObjectSchema = Schema.obj(
        properties = mapOf(
            "mealSlot" to Schema.string(description = "Breakfast, Lunch, Pre-Workout, Post-Workout, or Dinner"),
            "title" to Schema.string(description = "Clean editorial meal name"),
            "description" to Schema.string(description = "Brief 1-2 sentence prep and nutrition summary"),
            "calories" to Schema.integer(description = "Total kilocalories"),
            "proteinG" to Schema.integer(description = "Protein in grams"),
            "carbsG" to Schema.integer(description = "Carbohydrates in grams"),
            "fatsG" to Schema.integer(description = "Fats in grams"),
            "waterMl" to Schema.integer(description = "Estimated natural water/hydration content in milliliters from the food & liquids in this meal (80-600)"),
            "allergySafeTags" to Schema.array(
                items = Schema.string(),
                description = "Verified allergy-safe tags e.g. Nut-Free, Lactose-Free"
            ),
            "ingredients" to Schema.array(
                items = Schema.string(),
                description = "4 to 7 clear ingredients with weights/quantities"
            )
        )
    )

    private val mealPlanSchema = Schema.obj(
        properties = mapOf(
            "meals" to Schema.array(
                items = mealObjectSchema,
                description = "4 balanced daily meals totaling the athlete's target daily calories and macros"
            )
        )
    )

    private val formGuideSchema = Schema.obj(
        properties = mapOf(
            "targetMuscles" to Schema.string(description = "Primary and secondary muscles worked"),
            "setupSteps" to Schema.array(
                items = Schema.string(),
                description = "3 crisp biomechanics execution steps"
            ),
            "commonMistake" to Schema.string(description = "One key form mistake to avoid"),
            "recommendedRestRange" to Schema.string(description = "Optimal rest window e.g. 1:30 - 2:00 min")
        )
    )

    private fun workoutConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = workoutSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun mealPlanConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = mealPlanSchema
        maxOutputTokens = 6144
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun singleMealConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = mealObjectSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val bodyScanSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "One-sentence encouraging overall physique progress takeaway"),
            "insights" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "index" to Schema.integer(description = "Point number 1 to 4"),
                        "title" to Schema.string(description = "Short 2-4 word focus area e.g. Waist & Core Definition"),
                        "detail" to Schema.string(description = "Concise 1-sentence positive, respectful coaching observation starting with direct feedback like 'You have improved...'")
                    )
                ),
                description = "Exactly 4 concise numbered physique & posture progress observations (1, 2, 3, 4)"
            )
        )
    )

    private fun formGuideConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = formGuideSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun bodyScanConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = bodyScanSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val workoutSystemInstruction = content {
        text(
            "You are IRON AI, an elite strength and hypertrophy coach. " +
                "Generate concise, scientifically grounded progressive overload training sessions with realistic kg loads tailored to the athlete's weight, goal phase, and lift history."
        )
    }

    private val nutritionSystemInstruction = content {
        text(
            "You are IRON AI, a sports performance nutritionist. " +
                "SAFETY CRITICAL: Strictly exclude EVERY listed user allergy and intolerance from every ingredient, sauce, and garnish. " +
                "Hit the requested calorie and protein/carb/fat macro targets closely using whole, athlete-friendly foods, and accurately estimate natural waterMl hydration from each meal."
        )
    }

    private val primaryWorkoutModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = workoutConfig(ThinkingLevel.LOW),
            systemInstruction = workoutSystemInstruction
        )
    }

    private val fallbackWorkoutModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = workoutConfig(ThinkingLevel.MINIMAL),
            systemInstruction = workoutSystemInstruction
        )
    }

    private val primaryMealPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = mealPlanConfig(ThinkingLevel.LOW),
            systemInstruction = nutritionSystemInstruction
        )
    }

    private val fallbackMealPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = mealPlanConfig(ThinkingLevel.MINIMAL),
            systemInstruction = nutritionSystemInstruction
        )
    }

    private val primaryMealSwapModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = singleMealConfig(ThinkingLevel.LOW),
            systemInstruction = nutritionSystemInstruction
        )
    }

    private val fallbackMealSwapModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = singleMealConfig(ThinkingLevel.MINIMAL),
            systemInstruction = nutritionSystemInstruction
        )
    }

    private val formGuideModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = formGuideConfig(ThinkingLevel.MINIMAL),
            systemInstruction = workoutSystemInstruction
        )
    }

    private val bodyScanSystemInstruction = content {
        text(
            "You are IRON AI, a supportive, respectful sports physique & posture coach. " +
                "Analyze the athlete's private progress photo(s) strictly for fitness composition, posture, muscle symmetry, and conditioning trends. " +
                "Provide exactly 4 brief, encouraging, numbered observations (1, 2, 3, 4) such as 'You have improved definition around your waist and core.' " +
                "Never shame or diagnose medical conditions; keep tone constructive, motivating, and concise."
        )
    }

    private val primaryBodyScanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = bodyScanConfig(ThinkingLevel.LOW),
            systemInstruction = bodyScanSystemInstruction
        )
    }

    private val fallbackBodyScanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = bodyScanConfig(ThinkingLevel.MINIMAL),
            systemInstruction = bodyScanSystemInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun streamJsonWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String
    ): String {
        suspend fun runStream(model: GenerativeModel): String {
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            return buffer.toString()
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { runStream(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) { runStream(fallback) }
    }

    private suspend fun streamContentWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        input: Content
    ): String {
        suspend fun runStream(model: GenerativeModel): String {
            val buffer = StringBuilder()
            model.generateContentStream(input).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            return buffer.toString()
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { runStream(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary vision model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary vision model hit transient error; falling back", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) { runStream(fallback) }
    }

    suspend fun analyzeBodyProgressPhotos(
        day1Bitmap: Bitmap,
        latestBitmap: Bitmap?,
        day1Label: String,
        latestLabel: String?,
        weightDeltaKg: Double,
        goalPhase: GoalPhase
    ): BodyScanResult {
        val input = content {
            image(day1Bitmap)
            if (latestBitmap != null) {
                image(latestBitmap)
            }
            text(
                buildString {
                    if (latestBitmap != null && latestLabel != null) {
                        appendLine("Compare Photo 1 ($day1Label) and Photo 2 ($latestLabel) for an IRON athlete in a ${goalPhase.title} phase.")
                        appendLine("Body weight delta between photos: ${String.format(java.util.Locale.US, "%+.1f", weightDeltaKg)} kg.")
                    } else {
                        appendLine("Analyze this private baseline fitness check-in photo ($day1Label) for an IRON athlete in a ${goalPhase.title} phase.")
                    }
                    appendLine("Return a 1-sentence summary and exactly 4 numbered insights (index 1, 2, 3, 4) covering waist/core, upper body/shoulders, posture/symmetry, and next training focus.")
                }
            )
        }

        val rawJson = streamContentWithFallback(primaryBodyScanModel, fallbackBodyScanModel, input)
        if (rawJson.isBlank()) throw IllegalStateException("AI returned an empty body scan.")

        val json = JSONObject(rawJson)
        val summary = json.optString("summary", "Solid visible conditioning and posture trajectory.")
        val arr = json.optJSONArray("insights")
        val parsed = if (arr != null) {
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                BodyScanInsight(
                    index = obj.optInt("index", idx + 1).coerceIn(1, 6),
                    title = obj.optString("title", "Focus Area ${idx + 1}").take(50),
                    detail = obj.optString("detail", "").take(220)
                )
            }.filter { it.detail.isNotBlank() }.take(4)
        } else emptyList()

        val timeLabel = java.text.SimpleDateFormat("MMM d, h:mm a", java.util.Locale.US).format(java.util.Date())
        return BodyScanResult(
            summary = summary.take(220),
            insights = parsed,
            scannedAtLabel = timeLabel
        )
    }

    suspend fun generateWorkoutSplit(
        profile: UserProfile,
        splitType: String,
        daysPerWeek: Int,
        focusDay: String,
        recentLogs: List<WorkoutLog>
    ): GeneratedWorkoutSplit {
        val phase = GoalPhase.fromRaw(profile.goalPhase)
        val historySummary = recentLogs.take(12).joinToString("; ") {
            "${it.exerciseName}: ${it.weightKg}kg x ${it.reps}"
        }.ifBlank { "No prior logs yet; estimate conservative intermediate starting weights for ${profile.weightKg}kg body weight." }

        val prompt = buildString {
            appendLine("Build a precision training session for an IRON athlete.")
            appendLine("Split Type: $splitType ($daysPerWeek days/week)")
            appendLine("Requested Focus Session: $focusDay")
            appendLine("Athlete Biometrics: ${profile.weightKg}kg, ${profile.heightCm}cm, Gender=${profile.gender}, Activity=${profile.activityLevel}")
            appendLine("Goal Phase: ${phase.title} (${phase.subtitle})")
            appendLine("Recent Lift History (apply +2.5kg or +1-2 rep progressive overload where appropriate): $historySummary")
            appendLine("Return 5 structured exercises with exact sets, reps, targetWeightKg, restSeconds (90 to 120 seconds default), and a concise progressionNote.")
        }

        val rawJson = streamJsonWithFallback(primaryWorkoutModel, fallbackWorkoutModel, prompt)
        if (rawJson.isBlank()) throw IllegalStateException("AI returned an empty workout split.")

        val json = JSONObject(rawJson)
        val title = json.optString("title", "$splitType — $focusDay").take(120)
        val focus = json.optString("focusDay", focusDay).take(120)
        val arr = json.getJSONArray("exercises")
        val exercises = (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            ExercisePrescription(
                name = obj.optString("name", "Compound Lift ${idx + 1}").take(100),
                sets = obj.optInt("sets", 4).coerceIn(2, 6),
                reps = obj.optInt("reps", 8).coerceIn(1, 25),
                targetWeightKg = obj.optDouble("targetWeightKg", 60.0).coerceIn(0.0, 400.0),
                restSeconds = obj.optInt("restSeconds", 90).coerceIn(30, 300),
                progressionNote = obj.optString("progressionNote", "Control eccentric, explode concentric.").take(160)
            )
        }
        return GeneratedWorkoutSplit(title = title, focusDay = focus, exercises = exercises)
    }

    suspend fun generateExerciseFormGuide(exerciseName: String): ExerciseFormGuide {
        val prompt = "Provide a concise biomechanical form guide for \"$exerciseName\": targetMuscles, 3 crisp setupSteps, 1 commonMistake, and recommendedRestRange (e.g. 1:30 - 2:00 min)."
        val buffer = StringBuilder()
        withTimeout(25_000L) {
            formGuideModel.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
        }
        val raw = buffer.toString()
        if (raw.isBlank()) throw IllegalStateException("AI returned an empty form guide.")
        val json = JSONObject(raw)
        val stepsArr = json.optJSONArray("setupSteps")
        val steps = if (stepsArr != null) {
            (0 until stepsArr.length()).mapNotNull { stepsArr.optString(it).takeIf { s -> s.isNotBlank() } }.take(4)
        } else emptyList()
        return ExerciseFormGuide(
            targetMuscles = json.optString("targetMuscles", "Primary Movers & Stabilizers"),
            setupSteps = steps,
            commonMistake = json.optString("commonMistake", "Avoid rushing the eccentric tempo."),
            recommendedRestRange = json.optString("recommendedRestRange", "1:30 - 2:00 min")
        )
    }

    suspend fun generateAllergySafeMealPlan(profile: UserProfile): List<GeneratedMeal> {
        val phase = GoalPhase.fromRaw(profile.goalPhase)
        val allergyList = if (profile.allergies.isEmpty()) "None" else profile.allergies.joinToString(", ")

        val prompt = buildString {
            appendLine("Create a 4-meal daily nutrition plan (Breakfast, Lunch, Post-Workout, Dinner) for an IRON athlete.")
            appendLine("Goal Phase: ${phase.title} (${phase.subtitle})")
            appendLine("Exact Daily Targets: ${profile.dailyCalories} kcal | ${profile.proteinTargetG}g Protein | ${profile.carbsTargetG}g Carbs | ${profile.fatsTargetG}g Fats")
            appendLine("STRICT ALLERGY & DIETARY EXCLUSIONS (NEVER INCLUDE ANY OF THESE OR THEIR DERIVATIVES): $allergyList")
            appendLine("Estimate realistic waterMl (100-450 ml) natural food water content for every meal.")
            appendLine("Ensure the sum of the 4 meals matches the daily calorie and macro targets closely, and include clear allergySafeTags for each meal.")
        }

        val rawJson = streamJsonWithFallback(primaryMealPlanModel, fallbackMealPlanModel, prompt)
        if (rawJson.isBlank()) throw IllegalStateException("AI returned an empty meal plan.")

        val json = JSONObject(rawJson)
        val mealsArray = json.getJSONArray("meals")
        return (0 until mealsArray.length()).map { idx ->
            parseMealObject(mealsArray.getJSONObject(idx), profile.allergies)
        }
    }

    suspend fun swapAllergySafeMeal(profile: UserProfile, originalMeal: MealItem): GeneratedMeal {
        val allergyList = if (profile.allergies.isEmpty()) "None" else profile.allergies.joinToString(", ")
        val prompt = buildString {
            appendLine("Generate ONE completely different meal swap for the ${originalMeal.mealSlot} slot.")
            appendLine("Meal to replace (do NOT repeat its main dish): ${originalMeal.title}")
            appendLine("MUST MATCH MACROS CLOSELY: ${originalMeal.calories} kcal, ${originalMeal.proteinG}g Protein, ${originalMeal.carbsG}g Carbs, ${originalMeal.fatsG}g Fats.")
            appendLine("STRICT ALLERGY & DIETARY EXCLUSIONS (NEVER INCLUDE): $allergyList")
            appendLine("Keep the mealSlot as '${originalMeal.mealSlot}', estimate waterMl, and tag it clearly as allergy-safe.")
        }

        val rawJson = streamJsonWithFallback(primaryMealSwapModel, fallbackMealSwapModel, prompt)
        if (rawJson.isBlank()) throw IllegalStateException("AI returned an empty meal swap.")

        return parseMealObject(JSONObject(rawJson), profile.allergies)
    }

    private fun parseMealObject(obj: JSONObject, userAllergies: List<String>): GeneratedMeal {
        val tagsArr = obj.optJSONArray("allergySafeTags")
        val tags = if (tagsArr != null) {
            (0 until tagsArr.length()).mapNotNull { tagsArr.optString(it).takeIf { s -> s.isNotBlank() } }.take(12)
        } else {
            userAllergies.map { "$it Safe" }.take(12)
        }
        val ingArr = obj.optJSONArray("ingredients")
        val ingredients = if (ingArr != null) {
            (0 until ingArr.length()).mapNotNull { ingArr.optString(it).takeIf { s -> s.isNotBlank() } }.take(20)
        } else {
            emptyList()
        }
        return GeneratedMeal(
            mealSlot = obj.optString("mealSlot", "Meal").take(40),
            title = obj.optString("title", "Performance Plate").take(120),
            description = obj.optString("description", "Balanced high-protein athlete meal.").take(550),
            calories = obj.optInt("calories", 650).coerceIn(50, 4000),
            proteinG = obj.optInt("proteinG", 45).coerceIn(0, 350),
            carbsG = obj.optInt("carbsG", 65).coerceIn(0, 500),
            fatsG = obj.optInt("fatsG", 18).coerceIn(0, 250),
            waterMl = obj.optInt("waterMl", 220).coerceIn(0, 2000),
            allergySafeTags = tags,
            ingredients = ingredients
        )
    }

    private val prDaySchema = Schema.obj(
        properties = mapOf(
            "scheduledDateLabel" to Schema.string(description = "Recommended upcoming PR Day date label e.g. This Saturday (Peak Recovery)"),
            "headline" to Schema.string(description = "Short punchy PR day title"),
            "primaryLift" to Schema.string(description = "Main compound lift selected for 1RM attempt"),
            "currentEstimated1RmKg" to Schema.double(description = "Athlete's current estimated 1RM in kg"),
            "targetNewPrKg" to Schema.double(description = "Target new 1RM PR weight in kg"),
            "readinessRationale" to Schema.string(description = "1-2 sentences explaining why this date and target are optimal based on lift trend and recovery"),
            "warmups" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "label" to Schema.string(description = "Warm-up set name e.g. Bar Groove, Ramp 1"),
                        "percentLabel" to Schema.string(description = "Percent of 1RM e.g. 50%, 70%, 82%, 90%"),
                        "weightKg" to Schema.double(description = "Weight in kg"),
                        "reps" to Schema.integer(description = "Reps (1-8)"),
                        "restSeconds" to Schema.integer(description = "Rest seconds (60-180)")
                    )
                ),
                description = "4 progressive warm-up ramp sets leading into 1RM attempts"
            ),
            "attempts" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "attemptNumber" to Schema.integer(description = "1, 2, or 3"),
                        "tierLabel" to Schema.string(description = "Opener, Target PR, or Stretch PR"),
                        "targetWeightKg" to Schema.double(description = "Attempt weight in kg"),
                        "confidenceNote" to Schema.string(description = "Short tactical cue for this attempt")
                    )
                ),
                description = "3 structured 1RM PR attempts (Opener, Target PR, Stretch PR)"
            )
        )
    )

    private fun prDayConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = prDaySchema
        maxOutputTokens = 3072
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryPrDayModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = prDayConfig(ThinkingLevel.LOW),
            systemInstruction = workoutSystemInstruction
        )
    }

    private val fallbackPrDayModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = prDayConfig(ThinkingLevel.MINIMAL),
            systemInstruction = workoutSystemInstruction
        )
    }

    suspend fun generateAutoPrDayPlan(
        profile: UserProfile,
        recentLogs: List<WorkoutLog>,
        requestedLift: String? = null
    ): AiPrDayPlan {
        val grouped = recentLogs
            .filter { it.completed && it.weightKg > 0.0 }
            .groupBy { it.exerciseName }
            .entries
            .sortedByDescending { it.value.size }
            .take(6)
            .joinToString("; ") { (name, list) ->
                val best = list.maxOf { estimateOneRepMaxKg(it.weightKg, it.reps) }
                val peak = list.maxOf { it.weightKg }
                "$name: peak ${peak}kg, est 1RM ${best}kg (${list.size} sets)"
            }
            .ifBlank { "No recent logs yet; base on ${profile.weightKg}kg bodyweight intermediate Barbell Bench Press (est 1RM ${(profile.weightKg * 1.1).toInt()}kg)." }

        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_YEAR, 3)
        val suggestedDate = java.text.SimpleDateFormat("EEE, MMM d", java.util.Locale.US).format(cal.time)

        val prompt = buildString {
            appendLine("Auto-schedule an optimal upcoming 1RM PR Test Day for an IRON athlete.")
            appendLine("Suggested peak-recovery date window: around $suggestedDate (Rest days: ${profile.restDaysOfWeek.joinToString { weekdayShortLabel(it) }})")
            appendLine("Athlete: ${profile.weightKg}kg, Goal Phase=${GoalPhase.fromRaw(profile.goalPhase).title}, Streak=${profile.streakDays}d, Sleep=${profile.sleepMinutes / 60}h")
            if (!requestedLift.isNullOrBlank()) {
                appendLine("Preferred lift to peak: $requestedLift")
            }
            appendLine("Recent lift telemetry: $grouped")
            appendLine("Return 4 progressive warm-up ramp sets (50%, 70%, 82%, 90%) and 3 1RM attempts (Attempt 1 Opener ~95%, Attempt 2 Target PR ~102.5%, Attempt 3 Stretch PR ~105%).")
        }

        val rawJson = streamJsonWithFallback(primaryPrDayModel, fallbackPrDayModel, prompt)
        if (rawJson.isBlank()) throw IllegalStateException("AI returned an empty PR Day plan.")

        val json = JSONObject(rawJson)
        val warmArr = json.optJSONArray("warmups")
        val warmups = if (warmArr != null) {
            (0 until warmArr.length()).mapNotNull { i ->
                val o = warmArr.optJSONObject(i) ?: return@mapNotNull null
                PrWarmupStep(
                    label = o.optString("label", "Warm-up ${i + 1}").take(40),
                    percentLabel = o.optString("percentLabel", "${50 + i * 12}%").take(16),
                    weightKg = o.optDouble("weightKg", 40.0).coerceIn(20.0, 400.0),
                    reps = o.optInt("reps", 5).coerceIn(1, 15),
                    restSeconds = o.optInt("restSeconds", 90).coerceIn(45, 240)
                )
            }
        } else emptyList()

        val attArr = json.optJSONArray("attempts")
        val attempts = if (attArr != null) {
            (0 until attArr.length()).mapNotNull { i ->
                val o = attArr.optJSONObject(i) ?: return@mapNotNull null
                PrAttemptStep(
                    attemptNumber = o.optInt("attemptNumber", i + 1).coerceIn(1, 5),
                    tierLabel = o.optString("tierLabel", "Attempt ${i + 1}").take(32),
                    targetWeightKg = o.optDouble("targetWeightKg", 90.0).coerceIn(20.0, 450.0),
                    confidenceNote = o.optString("confidenceNote", "Controlled descent, explosive lockout.").take(140)
                )
            }
        } else emptyList()

        return AiPrDayPlan(
            scheduledDateLabel = json.optString("scheduledDateLabel", suggestedDate).take(48),
            headline = json.optString("headline", "Peak 1RM Test Day").take(80),
            primaryLift = json.optString("primaryLift", requestedLift ?: "Barbell Bench Press").take(64),
            currentEstimated1RmKg = json.optDouble("currentEstimated1RmKg", 90.0).coerceIn(20.0, 400.0),
            targetNewPrKg = json.optDouble("targetNewPrKg", 95.0).coerceIn(20.0, 450.0),
            readinessRationale = json.optString("readinessRationale", "Volume trend and recovery support a safe 1RM peak attempt.").take(260),
            warmups = warmups,
            attempts = attempts
        )
    }
}
