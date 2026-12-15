package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class IronRepository(
    private val db: FirebaseFirestore,
    private val localStore: LocalIronSessionStore? = null
) {

    constructor(context: Context, localUid: String? = null) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        localStore = localUid?.takeIf { it.startsWith("local_") }?.let { LocalIronSessionStore(context, it) }
    )

    private val auth = Firebase.auth

    private val isLocalMode: Boolean
        get() = auth.currentUser == null && localStore != null

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun safeDocId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    private fun <T> Flow<T>.handleObserveErrors(uid: String, path: String, op: OperationType): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    // --- 1. USER PROFILE & MONTHLY ROLLOVER ---

    fun observeUserProfile(): Flow<UserProfile?> = flow {
        if (isLocalMode) {
            emitAll(localStore!!.profile)
            return@flow
        }
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .handleObserveErrors(uid, path, OperationType.GET)
        )
    }

    suspend fun saveUserProfile(
        profile: UserProfile,
        isNewProfile: Boolean
    ): Result<Unit> {
        if (isLocalMode) {
            localStore!!.saveProfile(profile)
            return Result.success(Unit)
        }
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val athleteRef = db.collection("athleteProfiles").document(uid)
            path = userRef.path
            val safeName = profile.displayName.trim().ifBlank { "IRON Athlete" }.take(60)
            val safeHandle = sanitizeAthleteHandle(profile.handle, safeName)
            val safeBannerUri = profile.bannerUri.trim().take(600)
            val safeAvatarUri = profile.avatarUri.trim().take(600)
            val safeBio = profile.bio.trim().take(240)
            val safeUnitSystem = if (profile.unitSystem == UNIT_US_IMPERIAL || profile.weightUnit == "LBS") UNIT_US_IMPERIAL else UNIT_EU_METRIC
            val safeRestDays = profile.restDaysOfWeek.filter { it in 1..7 }.distinct().sorted().take(6)
            val monthKey = profile.trophyMonthKey.ifBlank { currentMonthKey() }
            val safeAllergies = profile.allergies.map { it.trim().take(40) }.filter { it.isNotBlank() }.distinct().take(20)
            val safeSupplements = profile.supplementsChecked.map { it.trim().take(40) }.filter { it.isNotBlank() }.distinct().take(20)
            val safeCustomSupps = profile.customSupplements.map { it.trim().take(40) }.filter { it.isNotBlank() }.distinct().take(15)
            val safeDrinks = profile.loggedDrinks.take(30)
            val safeExerciseUpgrades = profile.exerciseUpgrades.entries.take(30).associate { it.key.take(50) to it.value.coerceIn(0.0, 1000.0) }
            val safePinnedBadges = profile.pinnedBadges.map { it.trim().take(32) }.filter { it.isNotBlank() }.distinct().take(3)

            val existingUserSnap = userRef.get().await()
            if (!existingUserSnap.exists() || isNewProfile) {
                val userPayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "handle" to safeHandle,
                    "bannerUri" to safeBannerUri,
                    "avatarUri" to safeAvatarUri,
                    "email" to profile.email.take(120),
                    "phone" to profile.phone.take(30),
                    "bio" to safeBio,
                    "dobDay" to profile.dobDay.coerceIn(1, 31),
                    "dobMonth" to profile.dobMonth.coerceIn(1, 12),
                    "dobYear" to profile.dobYear.coerceIn(1920, 2026),
                    "gender" to GenderOption.fromRaw(profile.gender).name,
                    "weightKg" to profile.weightKg.coerceIn(20.0, 400.0),
                    "heightCm" to profile.heightCm.coerceIn(90.0, 260.0),
                    "weightUnit" to if (safeUnitSystem == UNIT_US_IMPERIAL) "LBS" else "KG",
                    "heightUnit" to if (safeUnitSystem == UNIT_US_IMPERIAL) "FT" else "CM",
                    "unitSystem" to safeUnitSystem,
                    "activityLevel" to ActivityLevelOption.fromRaw(profile.activityLevel).name,
                    "allergies" to safeAllergies,
                    "goalPhase" to GoalPhase.fromRaw(profile.goalPhase).name,
                    "dailyCalories" to profile.dailyCalories.coerceIn(800, 8000),
                    "proteinTargetG" to profile.proteinTargetG.coerceIn(30, 600),
                    "carbsTargetG" to profile.carbsTargetG.coerceIn(0, 1200),
                    "fatsTargetG" to profile.fatsTargetG.coerceIn(15, 400),
                    "onboardingCompleted" to profile.onboardingCompleted,
                    "publicProfile" to profile.publicProfile,
                    "hideWeightStats" to profile.hideWeightStats,
                    "darkMode" to profile.darkMode,
                    "twoFactorEnabled" to profile.twoFactorEnabled,
                    "pinnedBadges" to safePinnedBadges,
                    "streakDays" to profile.streakDays.coerceAtLeast(1),
                    "restDaysOfWeek" to safeRestDays,
                    "holidayModeEnabled" to profile.holidayModeEnabled,
                    "holidayUntilMs" to profile.holidayUntilMs.coerceAtLeast(0L),
                    "streakFreezeUntilMs" to profile.streakFreezeUntilMs.coerceAtLeast(0L),
                    "monthlyTrophies" to profile.monthlyTrophies.coerceAtLeast(0),
                    "lifetimeTrophies" to profile.lifetimeTrophies.coerceAtLeast(0),
                    "trophyMonthKey" to monthKey,
                    "totalLiftUpgradeKg" to profile.totalLiftUpgradeKg.coerceIn(0.0, 50000.0),
                    "bestUpgradeExercise" to profile.bestUpgradeExercise.take(100),
                    "bestUpgradeDeltaKg" to profile.bestUpgradeDeltaKg.coerceIn(0.0, 1000.0),
                    "bestUpgradePercent" to profile.bestUpgradePercent.coerceIn(0.0, 10000.0),
                    "exerciseUpgrades" to safeExerciseUpgrades,
                    "wearableSource" to profile.wearableSource.take(60),
                    "dailySteps" to profile.dailySteps.coerceIn(0, 200000),
                    "sleepMinutes" to profile.sleepMinutes.coerceIn(0, 1440),
                    "waterLiters" to profile.waterLiters.coerceIn(0.0, 25.0),
                    "loggedDrinks" to safeDrinks,
                    "supplementsChecked" to safeSupplements,
                    "customSupplements" to safeCustomSupps,
                    "mealReminders" to profile.mealReminders,
                    "preWorkoutReminders" to profile.preWorkoutReminders,
                    "hydrationReminders" to profile.hydrationReminders,
                    "trainingStartReminders" to profile.trainingStartReminders,
                    "timerAlerts" to profile.timerAlerts,
                    "socialAlerts" to profile.socialAlerts,
                    "prAlerts" to profile.prAlerts,
                    "weeklyDigestEmail" to profile.weeklyDigestEmail,
                    "monthlyRecapEmail" to profile.monthlyRecapEmail,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(userPayload).await()
            } else {
                val updatePayload = mapOf(
                    "displayName" to safeName,
                    "handle" to safeHandle,
                    "bannerUri" to safeBannerUri,
                    "avatarUri" to safeAvatarUri,
                    "email" to profile.email.take(120),
                    "phone" to profile.phone.take(30),
                    "bio" to safeBio,
                    "dobDay" to profile.dobDay.coerceIn(1, 31),
                    "dobMonth" to profile.dobMonth.coerceIn(1, 12),
                    "dobYear" to profile.dobYear.coerceIn(1920, 2026),
                    "gender" to GenderOption.fromRaw(profile.gender).name,
                    "weightKg" to profile.weightKg.coerceIn(20.0, 400.0),
                    "heightCm" to profile.heightCm.coerceIn(90.0, 260.0),
                    "weightUnit" to if (safeUnitSystem == UNIT_US_IMPERIAL) "LBS" else "KG",
                    "heightUnit" to if (safeUnitSystem == UNIT_US_IMPERIAL) "FT" else "CM",
                    "unitSystem" to safeUnitSystem,
                    "activityLevel" to ActivityLevelOption.fromRaw(profile.activityLevel).name,
                    "allergies" to safeAllergies,
                    "goalPhase" to GoalPhase.fromRaw(profile.goalPhase).name,
                    "dailyCalories" to profile.dailyCalories.coerceIn(800, 8000),
                    "proteinTargetG" to profile.proteinTargetG.coerceIn(30, 600),
                    "carbsTargetG" to profile.carbsTargetG.coerceIn(0, 1200),
                    "fatsTargetG" to profile.fatsTargetG.coerceIn(15, 400),
                    "onboardingCompleted" to profile.onboardingCompleted,
                    "publicProfile" to profile.publicProfile,
                    "hideWeightStats" to profile.hideWeightStats,
                    "darkMode" to profile.darkMode,
                    "twoFactorEnabled" to profile.twoFactorEnabled,
                    "pinnedBadges" to safePinnedBadges,
                    "streakDays" to profile.streakDays.coerceAtLeast(1),
                    "restDaysOfWeek" to safeRestDays,
                    "holidayModeEnabled" to profile.holidayModeEnabled,
                    "holidayUntilMs" to profile.holidayUntilMs.coerceAtLeast(0L),
                    "streakFreezeUntilMs" to profile.streakFreezeUntilMs.coerceAtLeast(0L),
                    "monthlyTrophies" to profile.monthlyTrophies.coerceAtLeast(0),
                    "lifetimeTrophies" to profile.lifetimeTrophies.coerceAtLeast(0),
                    "trophyMonthKey" to monthKey,
                    "totalLiftUpgradeKg" to profile.totalLiftUpgradeKg.coerceIn(0.0, 50000.0),
                    "bestUpgradeExercise" to profile.bestUpgradeExercise.take(100),
                    "bestUpgradeDeltaKg" to profile.bestUpgradeDeltaKg.coerceIn(0.0, 1000.0),
                    "bestUpgradePercent" to profile.bestUpgradePercent.coerceIn(0.0, 10000.0),
                    "exerciseUpgrades" to safeExerciseUpgrades,
                    "wearableSource" to profile.wearableSource.take(60),
                    "dailySteps" to profile.dailySteps.coerceIn(0, 200000),
                    "sleepMinutes" to profile.sleepMinutes.coerceIn(0, 1440),
                    "waterLiters" to profile.waterLiters.coerceIn(0.0, 25.0),
                    "loggedDrinks" to safeDrinks,
                    "supplementsChecked" to safeSupplements,
                    "customSupplements" to safeCustomSupps,
                    "mealReminders" to profile.mealReminders,
                    "preWorkoutReminders" to profile.preWorkoutReminders,
                    "hydrationReminders" to profile.hydrationReminders,
                    "trainingStartReminders" to profile.trainingStartReminders,
                    "timerAlerts" to profile.timerAlerts,
                    "socialAlerts" to profile.socialAlerts,
                    "prAlerts" to profile.prAlerts,
                    "weeklyDigestEmail" to profile.weeklyDigestEmail,
                    "monthlyRecapEmail" to profile.monthlyRecapEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.update(updatePayload).await()
            }

            // Sync PII-free AthleteProfile for IRON Arena & Most-Improved Leaderboard
            path = athleteRef.path
            val athleteSnap = athleteRef.get().await()
            if (!athleteSnap.exists()) {
                athleteRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "handle" to safeHandle,
                        "bannerUri" to safeBannerUri,
                        "avatarUri" to safeAvatarUri,
                        "bio" to safeBio,
                        "goalPhase" to GoalPhase.fromRaw(profile.goalPhase).name,
                        "publicProfile" to profile.publicProfile,
                        "hideWeightStats" to profile.hideWeightStats,
                        "monthlyTrophies" to profile.monthlyTrophies.coerceAtLeast(0),
                        "lifetimeTrophies" to profile.lifetimeTrophies.coerceAtLeast(0),
                        "trophyMonthKey" to monthKey,
                        "totalLiftUpgradeKg" to profile.totalLiftUpgradeKg.coerceIn(0.0, 50000.0),
                        "bestUpgradeExercise" to profile.bestUpgradeExercise.take(100),
                        "bestUpgradeDeltaKg" to profile.bestUpgradeDeltaKg.coerceIn(0.0, 1000.0),
                        "bestUpgradePercent" to profile.bestUpgradePercent.coerceIn(0.0, 10000.0),
                        "exerciseUpgrades" to safeExerciseUpgrades,
                        "streakDays" to profile.streakDays.coerceAtLeast(1),
                        "pinnedBadges" to safePinnedBadges,
                        "followersCount" to 0,
                        "followingCount" to 0,
                        "totalLikesCount" to 0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                athleteRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "handle" to safeHandle,
                        "bannerUri" to safeBannerUri,
                        "avatarUri" to safeAvatarUri,
                        "bio" to safeBio,
                        "goalPhase" to GoalPhase.fromRaw(profile.goalPhase).name,
                        "publicProfile" to profile.publicProfile,
                        "hideWeightStats" to profile.hideWeightStats,
                        "monthlyTrophies" to profile.monthlyTrophies.coerceAtLeast(0),
                        "lifetimeTrophies" to profile.lifetimeTrophies.coerceAtLeast(0),
                        "trophyMonthKey" to monthKey,
                        "totalLiftUpgradeKg" to profile.totalLiftUpgradeKg.coerceIn(0.0, 50000.0),
                        "bestUpgradeExercise" to profile.bestUpgradeExercise.take(100),
                        "bestUpgradeDeltaKg" to profile.bestUpgradeDeltaKg.coerceIn(0.0, 1000.0),
                        "bestUpgradePercent" to profile.bestUpgradePercent.coerceIn(0.0, 10000.0),
                        "exerciseUpgrades" to safeExerciseUpgrades,
                        "streakDays" to profile.streakDays.coerceAtLeast(1),
                        "pinnedBadges" to safePinnedBadges,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun archiveMonthIfRolledOver(profile: UserProfile, currentRank: Int): Result<Unit> {
        val nowKey = currentMonthKey()
        if (profile.trophyMonthKey.isBlank() || profile.trophyMonthKey == nowKey) {
            return Result.success(Unit)
        }
        if (isLocalMode) {
            if (profile.monthlyTrophies > 0) localStore!!.addArchive(profile, currentRank)
            localStore!!.saveProfile(profile.copy(monthlyTrophies = 0, trophyMonthKey = nowKey))
            return Result.success(Unit)
        }
        var path = "users/${profile.userId}/trophyArchives"
        return try {
            val uid = requireUserId()
            if (profile.monthlyTrophies > 0) {
                val archiveId = safeDocId("arc")
                val archiveRef = db.collection("users").document(uid)
                    .collection("trophyArchives").document(archiveId)
                path = archiveRef.path
                archiveRef.set(
                    mapOf(
                        "userId" to uid,
                        "monthKey" to profile.trophyMonthKey,
                        "monthLabel" to formatMonthLabel(profile.trophyMonthKey),
                        "trophies" to profile.monthlyTrophies,
                        "finalRank" to currentRank.coerceAtLeast(1),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            saveUserProfile(
                profile.copy(monthlyTrophies = 0, trophyMonthKey = nowKey),
                isNewProfile = false
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- 2. WORKOUT PLANS & LOGS ---

    fun observeWorkoutPlans(): Flow<List<WorkoutPlan>> = flow {
        if (isLocalMode) {
            emitAll(localStore!!.plans)
            return@flow
        }
        val uid = requireUserId()
        val path = "users/$uid/workoutPlans"
        emitAll(
            db.collection("users").document(uid).collection("workoutPlans")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(WorkoutPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleObserveErrors(uid, path, OperationType.LIST)
        )
    }

    suspend fun saveWorkoutPlan(
        title: String,
        splitType: String,
        daysPerWeek: Int,
        focusDay: String,
        exercises: List<ExercisePrescription>,
        sourceAuthorName: String? = null
    ): Result<Unit> {
        if (isLocalMode) {
            localStore!!.savePlan(title, splitType, daysPerWeek, focusDay, exercises, sourceAuthorName)
            return Result.success(Unit)
        }
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workoutPlans"
        return try {
            val uid = requireUserId()
            val docId = safeDocId("plan")
            val ref = db.collection("users").document(uid).collection("workoutPlans").document(docId)
            path = ref.path
            val exerciseMaps = exercises.take(20).map { ex ->
                mapOf(
                    "name" to ex.name.take(100),
                    "sets" to ex.sets.coerceIn(1, 10),
                    "reps" to ex.reps.coerceIn(1, 50),
                    "targetWeightKg" to ex.targetWeightKg.coerceIn(0.0, 500.0),
                    "restSeconds" to ex.restSeconds.coerceIn(30, 300),
                    "progressionNote" to ex.progressionNote.take(160)
                )
            }
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().ifBlank { "Custom IRON Split" }.take(120),
                "splitType" to splitType.trim().ifBlank { "Custom" }.take(60),
                "daysPerWeek" to daysPerWeek.coerceIn(1, 7),
                "focusDay" to focusDay.trim().take(120),
                "exercises" to exerciseMaps,
                "sourceAuthorName" to sourceAuthorName?.trim()?.take(60),
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateWorkoutPlanExercises(
        planId: String,
        exercises: List<ExercisePrescription>
    ): Result<Unit> {
        if (isLocalMode) {
            localStore!!.updatePlanExercises(planId, exercises)
            return Result.success(Unit)
        }
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workoutPlans/$planId"
        return try {
            val uid = requireUserId()
            if (planId.isBlank()) return Result.failure(IllegalArgumentException("Plan ID is missing"))
            val ref = db.collection("users").document(uid).collection("workoutPlans").document(planId)
            path = ref.path
            val exerciseMaps = exercises.take(20).map { ex ->
                mapOf(
                    "name" to ex.name.take(100),
                    "sets" to ex.sets.coerceIn(1, 10),
                    "reps" to ex.reps.coerceIn(1, 50),
                    "targetWeightKg" to ex.targetWeightKg.coerceIn(0.0, 500.0),
                    "restSeconds" to ex.restSeconds.coerceIn(30, 300),
                    "progressionNote" to ex.progressionNote.take(160)
                )
            }
            ref.update(
                mapOf(
                    "exercises" to exerciseMaps,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeWorkoutLogs(): Flow<List<WorkoutLog>> = flow {
        if (isLocalMode) {
            emitAll(localStore!!.logs)
            return@flow
        }
        val uid = requireUserId()
        val path = "users/$uid/workoutLogs"
        emitAll(
            db.collection("users").document(uid).collection("workoutLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { snap -> snap.toObjects(WorkoutLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleObserveErrors(uid, path, OperationType.LIST)
        )
    }

    suspend fun logCompletedSet(
        exerciseName: String,
        weightKg: Double,
        reps: Int,
        setNumber: Int,
        totalSets: Int,
        prType: PrType,
        currentProfile: UserProfile,
        previousLogs: List<WorkoutLog>,
        setType: String = SetTypeTag.NORMAL.name
    ): Result<Unit> {
        if (isLocalMode) {
            localStore!!.addLog(exerciseName, weightKg, reps, setNumber, totalSets, prType, currentProfile, previousLogs, setType)
            return Result.success(Unit)
        }
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workoutLogs"
        return try {
            val uid = requireUserId()
            val docId = safeDocId("set")
            val ref = db.collection("users").document(uid).collection("workoutLogs").document(docId)
            path = ref.path
            val monthKey = currentMonthKey()
            val trophies = prType.trophies
            val cleanName = exerciseName.trim().ifBlank { "Exercise" }.take(100)
            val cleanWeight = weightKg.coerceIn(0.0, 1000.0)
            val cleanReps = reps.coerceIn(1, 500)

            val payload = mapOf(
                "userId" to uid,
                "exerciseName" to cleanName,
                "weightKg" to cleanWeight,
                "reps" to cleanReps,
                "setNumber" to setNumber.coerceIn(1, 50),
                "totalSets" to totalSets.coerceIn(1, 50),
                "prType" to prType.name,
                "trophiesAwarded" to trophies,
                "monthKey" to monthKey,
                "completed" to true,
                "setType" to setType,
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()

            // Recompute lift upgrades including this new set
            val simulatedNewLog = WorkoutLog(
                id = docId,
                userId = uid,
                exerciseName = cleanName,
                weightKg = cleanWeight,
                reps = cleanReps,
                setNumber = setNumber,
                totalSets = totalSets,
                prType = prType.name,
                trophiesAwarded = trophies,
                monthKey = monthKey,
                completed = true,
                setType = setType,
                createdAt = com.google.firebase.Timestamp.now()
            )
            val upgrades = computeLiftUpgrades(listOf(simulatedNewLog) + previousLogs)

            val updatedMonthly = if (trophies > 0) {
                if (currentProfile.trophyMonthKey == monthKey) currentProfile.monthlyTrophies + trophies else trophies
            } else {
                currentProfile.monthlyTrophies
            }
            val updatedLifetime = currentProfile.lifetimeTrophies + trophies

            saveUserProfile(
                currentProfile.copy(
                    monthlyTrophies = updatedMonthly,
                    lifetimeTrophies = updatedLifetime,
                    trophyMonthKey = monthKey,
                    totalLiftUpgradeKg = upgrades.totalUpgradeKg,
                    bestUpgradeExercise = upgrades.bestExercise,
                    bestUpgradeDeltaKg = upgrades.bestDeltaKg,
                    bestUpgradePercent = upgrades.bestPercent,
                    exerciseUpgrades = upgrades.perExerciseUpgrades
                ),
                isNewProfile = false
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- 3. ALLERGY-SAFE & CUSTOM MEALS ---

    fun observeMeals(): Flow<List<MealItem>> = flow {
        if (isLocalMode) {
            emitAll(localStore!!.meals)
            return@flow
        }
        val uid = requireUserId()
        val path = "users/$uid/meals"
        emitAll(
            db.collection("users").document(uid).collection("meals")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(MealItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleObserveErrors(uid, path, OperationType.LIST)
        )
    }

    suspend fun replaceDailyMeals(meals: List<GeneratedMeal>): Result<Unit> {
        if (isLocalMode) {
            localStore!!.replaceMeals(meals)
            return Result.success(Unit)
        }
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/meals"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("meals")
            val existingDocs = colRef.get().await().documents
            existingDocs.forEach { doc ->
                doc.reference.delete().await()
            }
            meals.forEach { meal ->
                val docId = safeDocId("meal")
                val ref = colRef.document(docId)
                path = ref.path
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "mealSlot" to meal.mealSlot.take(40),
                        "title" to meal.title.take(120),
                        "description" to meal.description.take(600),
                        "calories" to meal.calories.coerceIn(0, 5000),
                        "proteinG" to meal.proteinG.coerceIn(0, 400),
                        "carbsG" to meal.carbsG.coerceIn(0, 600),
                        "fatsG" to meal.fatsG.coerceIn(0, 300),
                        "waterMl" to meal.waterMl.coerceIn(0, 3000),
                        "isCustom" to false,
                        "allergySafeTags" to meal.allergySafeTags.take(15),
                        "ingredients" to meal.ingredients.take(25),
                        "eaten" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addCustomMeal(
        mealSlot: String,
        title: String,
        description: String,
        calories: Int,
        proteinG: Int,
        carbsG: Int,
        fatsG: Int,
        waterMl: Int,
        ingredients: List<String>,
        eaten: Boolean = false
    ): Result<Unit> {
        if (isLocalMode) {
            localStore!!.addCustomMeal(mealSlot, title, description, calories, proteinG, carbsG, fatsG, waterMl, ingredients, eaten)
            return Result.success(Unit)
        }
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/meals"
        return try {
            val uid = requireUserId()
            val docId = safeDocId("cmeal")
            val ref = db.collection("users").document(uid).collection("meals").document(docId)
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "mealSlot" to mealSlot.trim().ifBlank { "Custom Meal" }.take(40),
                    "title" to title.trim().ifBlank { "Custom Food" }.take(120),
                    "description" to description.trim().take(600),
                    "calories" to calories.coerceIn(0, 5000),
                    "proteinG" to proteinG.coerceIn(0, 400),
                    "carbsG" to carbsG.coerceIn(0, 600),
                    "fatsG" to fatsG.coerceIn(0, 300),
                    "waterMl" to waterMl.coerceIn(0, 3000),
                    "isCustom" to true,
                    "allergySafeTags" to listOf("Custom"),
                    "ingredients" to ingredients.map { it.trim().take(80) }.filter { it.isNotBlank() }.take(20),
                    "eaten" to eaten,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMeal(mealId: String): Result<Unit> {
        if (isLocalMode) {
            localStore!!.deleteMeal(mealId)
            return Result.success(Unit)
        }
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/meals/$mealId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("meals").document(mealId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMealAfterSwap(mealId: String, swapped: GeneratedMeal): Result<Unit> {
        if (isLocalMode) {
            localStore!!.updateMealAfterSwap(mealId, swapped)
            return Result.success(Unit)
        }
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/meals/$mealId"
        return try {
            val uid = requireUserId()
            require(mealId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("meals").document(mealId)
            path = ref.path
            ref.update(
                mapOf(
                    "title" to swapped.title.take(120),
                    "description" to swapped.description.take(600),
                    "calories" to swapped.calories.coerceIn(0, 5000),
                    "proteinG" to swapped.proteinG.coerceIn(0, 400),
                    "carbsG" to swapped.carbsG.coerceIn(0, 600),
                    "fatsG" to swapped.fatsG.coerceIn(0, 300),
                    "waterMl" to swapped.waterMl.coerceIn(0, 3000),
                    "allergySafeTags" to swapped.allergySafeTags.take(15),
                    "ingredients" to swapped.ingredients.take(25),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMealEaten(mealId: String, eaten: Boolean): Result<Unit> {
        if (isLocalMode) {
            localStore!!.toggleMealEaten(mealId, eaten)
            return Result.success(Unit)
        }
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/meals/$mealId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("meals").document(mealId)
            path = ref.path
            ref.update(
                mapOf(
                    "eaten" to eaten,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- 4. PROGRESS TIMELINE & TROPHY ARCHIVES ---

    fun observeProgressEntries(): Flow<List<ProgressEntry>> = flow {
        if (isLocalMode) {
            emitAll(localStore!!.progress)
            return@flow
        }
        val uid = requireUserId()
        val path = "users/$uid/progressEntries"
        emitAll(
            db.collection("users").document(uid).collection("progressEntries")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(ProgressEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleObserveErrors(uid, path, OperationType.LIST)
        )
    }

    suspend fun addProgressEntry(
        dateLabel: String,
        weightKg: Double,
        photoUri: String?,
        note: String?
    ): Result<Unit> {
        if (isLocalMode) {
            localStore!!.addProgress(dateLabel, weightKg, photoUri, note)
            return Result.success(Unit)
        }
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/progressEntries"
        return try {
            val uid = requireUserId()
            val docId = safeDocId("prog")
            val ref = db.collection("users").document(uid).collection("progressEntries").document(docId)
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "dateLabel" to dateLabel.trim().ifBlank { "Today" }.take(40),
                "weightKg" to weightKg.coerceIn(20.0, 400.0),
                "photoUri" to photoUri?.take(600),
                "note" to note?.trim()?.take(300),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeTrophyArchives(): Flow<List<TrophyArchive>> = flow {
        if (isLocalMode) {
            emitAll(localStore!!.archives)
            return@flow
        }
        val uid = requireUserId()
        val path = "users/$uid/trophyArchives"
        emitAll(
            db.collection("users").document(uid).collection("trophyArchives")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(TrophyArchive::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleObserveErrors(uid, path, OperationType.LIST)
        )
    }

    // --- 5. IRON ARENA LEADERBOARD (MOST IMPROVED LIFT), FOLLOWING, FEED & CHAT ---

    fun observePublicLeaderboard(): Flow<List<AthleteProfile>> = flow {
        if (isLocalMode) {
            emitAll(localStore!!.leaderboard)
            return@flow
        }
        val uid = requireUserId()
        val path = "athleteProfiles"
        emitAll(
            db.collection("athleteProfiles")
                .whereEqualTo("publicProfile", true)
                .snapshots()
                .map { snap ->
                    val currentKey = currentMonthKey()
                    snap.toObjects(AthleteProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { athlete ->
                            if (athlete.trophyMonthKey != currentKey) athlete.copy(monthlyTrophies = 0)
                            else athlete
                        }
                        .sortedWith(
                            compareByDescending<AthleteProfile> { it.totalLiftUpgradeKg }
                                .thenByDescending { it.bestUpgradePercent }
                                .thenByDescending { it.monthlyTrophies }
                        )
                }
                .handleObserveErrors(uid, path, OperationType.LIST)
        )
    }

    fun observeFollowing(): Flow<List<FollowingRelation>> = flow {
        if (isLocalMode) {
            emitAll(localStore!!.following)
            return@flow
        }
        val uid = requireUserId()
        val path = "users/$uid/following"
        emitAll(
            db.collection("users").document(uid).collection("following")
                .snapshots()
                .map { snap -> snap.toObjects(FollowingRelation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleObserveErrors(uid, path, OperationType.LIST)
        )
    }

    suspend fun toggleFollow(target: AthleteProfile, currentlyFollowing: Boolean): Result<Unit> {
        if (isLocalMode) {
            localStore!!.toggleFollow(target, currentlyFollowing)
            return Result.success(Unit)
        }
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/following/${target.userId}"
        return try {
            val uid = requireUserId()
            if (target.userId == uid || target.userId.isBlank()) return Result.success(Unit)
            val followRef = db.collection("users").document(uid).collection("following").document(target.userId)
            val targetAthleteRef = db.collection("athleteProfiles").document(target.userId)
            val myAthleteRef = db.collection("athleteProfiles").document(uid)
            path = followRef.path

            if (currentlyFollowing) {
                followRef.delete().await()
                if (target.publicProfile) {
                    targetAthleteRef.update(
                        mapOf(
                            "followersCount" to (target.followersCount - 1).coerceAtLeast(0),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                myAthleteRef.update(
                    mapOf(
                        "followingCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                followRef.set(
                    mapOf(
                        "userId" to uid,
                        "targetUid" to target.userId,
                        "targetName" to target.displayName.take(60),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (target.publicProfile) {
                    targetAthleteRef.update(
                        mapOf(
                            "followersCount" to (target.followersCount + 1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                myAthleteRef.update(
                    mapOf(
                        "followingCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeArenaPosts(): Flow<List<ArenaPost>> = flow {
        if (isLocalMode) {
            emitAll(localStore!!.posts)
            return@flow
        }
        val uid = requireUserId()
        val path = "arenaPosts"
        emitAll(
            db.collection("arenaPosts")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ArenaPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleObserveErrors(uid, path, OperationType.LIST)
        )
    }

    suspend fun publishArenaPost(
        authorName: String,
        postType: String,
        title: String,
        body: String,
        mediaUri: String? = null,
        mediaType: String = "NONE",
        exerciseName: String? = null,
        liftDeltaKg: Double? = null,
        prWeightKg: Double? = null,
        prReps: Int? = null,
        trophiesAwarded: Int? = null,
        splitTitle: String? = null,
        splitExercises: List<ExercisePrescription>? = null
    ): Result<Unit> {
        if (isLocalMode) {
            localStore!!.publishPost(authorName, postType, title, body, mediaUri, mediaType, exerciseName, liftDeltaKg, prWeightKg, prReps, trophiesAwarded, splitTitle, splitExercises)
            return Result.success(Unit)
        }
        var path = "arenaPosts"
        return try {
            val uid = requireUserId()
            val docId = safeDocId("post")
            val ref = db.collection("arenaPosts").document(docId)
            path = ref.path
            val exerciseMaps = splitExercises?.take(15)?.map { ex ->
                mapOf(
                    "name" to ex.name.take(100),
                    "sets" to ex.sets.coerceIn(1, 10),
                    "reps" to ex.reps.coerceIn(1, 50),
                    "targetWeightKg" to ex.targetWeightKg.coerceIn(0.0, 500.0),
                    "restSeconds" to ex.restSeconds.coerceIn(30, 300),
                    "progressionNote" to ex.progressionNote.take(160)
                )
            }
            val safeMediaType = if (mediaType in listOf("IMAGE", "VIDEO")) mediaType else "NONE"
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to authorName.trim().ifBlank { "IRON Athlete" }.take(60),
                "postType" to postType,
                "title" to title.trim().ifBlank { "IRON Lift Clip" }.take(140),
                "body" to body.trim().ifBlank { "Forging strength." }.take(1000),
                "visibility" to "PUBLIC",
                "mediaUri" to mediaUri?.take(700),
                "mediaType" to safeMediaType,
                "exerciseName" to exerciseName?.trim()?.take(100),
                "liftDeltaKg" to liftDeltaKg?.coerceIn(0.0, 1000.0),
                "prWeightKg" to prWeightKg,
                "prReps" to prReps,
                "trophiesAwarded" to trophiesAwarded,
                "splitTitle" to splitTitle?.take(120),
                "splitExercises" to exerciseMaps,
                "likesCount" to 0,
                "commentsCount" to 0,
                "sharesCount" to 0,
                "likedByUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLikePost(post: ArenaPost): Result<Unit> {
        if (isLocalMode) {
            localStore!!.toggleLike(post.id)
            return Result.success(Unit)
        }
        var path = "arenaPosts/${post.id}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("arenaPosts").document(post.id)
            path = ref.path
            val alreadyLiked = uid in post.likedByUids
            val newLikedBy = if (alreadyLiked) {
                post.likedByUids.filter { it != uid }
            } else {
                (post.likedByUids + uid).distinct().take(200)
            }
            val newLikesCount = if (alreadyLiked) (post.likesCount - 1).coerceAtLeast(0) else post.likesCount + 1
            ref.update(
                mapOf(
                    "likedByUids" to newLikedBy,
                    "likesCount" to newLikesCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementPostShare(post: ArenaPost): Result<Unit> {
        if (isLocalMode) {
            localStore!!.incrementShare(post.id)
            return Result.success(Unit)
        }
        var path = "arenaPosts/${post.id}"
        return try {
            requireUserId()
            val ref = db.collection("arenaPosts").document(post.id)
            path = ref.path
            ref.update(
                mapOf(
                    "sharesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observePostComments(postId: String): Flow<List<ArenaComment>> = flow {
        if (isLocalMode) {
            emitAll(localStore!!.commentsByPost.map { it[postId].orEmpty() })
            return@flow
        }
        val uid = requireUserId()
        val path = "arenaPosts/$postId/comments"
        emitAll(
            db.collection("arenaPosts").document(postId).collection("comments")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ArenaComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .handleObserveErrors(uid, path, OperationType.LIST)
        )
    }

    suspend fun addComment(postId: String, authorName: String, text: String): Result<Unit> {
        if (isLocalMode) {
            localStore!!.addComment(postId, authorName, text)
            return Result.success(Unit)
        }
        var path = "arenaPosts/$postId/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(400)
            if (cleanText.isBlank()) return Result.success(Unit)
            val commentId = safeDocId("cmt")
            val commentRef = db.collection("arenaPosts").document(postId)
                .collection("comments").document(commentId)
            path = commentRef.path
            commentRef.set(
                mapOf(
                    "postId" to postId,
                    "authorId" to uid,
                    "authorName" to authorName.trim().ifBlank { "IRON Athlete" }.take(60),
                    "text" to cleanText,
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("arenaPosts").document(postId).update(
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- 6. COMMUNITY CHANNELS & DIRECT MESSAGES ---

    fun observeCommunityChannels(): Flow<List<ChatChannel>> = flow {
        if (isLocalMode) {
            emitAll(localStore!!.channels.map { list -> list.filter { it.publicChannel } })
            return@flow
        }
        val uid = requireUserId()
        val path = "chatChannels"
        emitAll(
            db.collection("chatChannels")
                .whereEqualTo("publicChannel", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatChannel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .handleObserveErrors(uid, path, OperationType.LIST)
        )
    }

    fun observeDirectMessageChannels(): Flow<List<ChatChannel>> = flow {
        if (isLocalMode) {
            emitAll(localStore!!.channels.map { list -> list.filter { !it.publicChannel } })
            return@flow
        }
        val uid = requireUserId()
        val path = "chatChannels"
        emitAll(
            db.collection("chatChannels")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatChannel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { !it.publicChannel }
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .handleObserveErrors(uid, path, OperationType.LIST)
        )
    }

    suspend fun createOrOpenChannel(
        channelId: String,
        name: String,
        channelType: String,
        publicChannel: Boolean,
        memberUids: List<String>
    ): Result<String> {
        if (isLocalMode) {
            return Result.success(localStore!!.createOrOpenChannel(channelId, name, channelType, publicChannel, memberUids))
        }
        var path = "chatChannels/$channelId"
        return try {
            val uid = requireUserId()
            val safeId = channelId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100)
            val ref = db.collection("chatChannels").document(safeId)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val finalMembers = (memberUids + uid).distinct().take(50)
                ref.set(
                    mapOf(
                        "name" to name.trim().ifBlank { "Training Room" }.take(80),
                        "channelType" to if (channelType == "DM") "DM" else "COMMUNITY",
                        "publicChannel" to publicChannel,
                        "memberUids" to finalMembers,
                        "lastMessage" to "Channel started",
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(safeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeMessages(channel: ChatChannel): Flow<List<ChatMessage>> = flow {
        if (isLocalMode) {
            emitAll(localStore!!.messagesByChannel.map { it[channel.id].orEmpty() })
            return@flow
        }
        val uid = requireUserId()
        val path = "chatChannels/${channel.id}/messages"
        val baseQuery = db.collection("chatChannels").document(channel.id).collection("messages")
        val scopedQuery = if (channel.publicChannel) {
            baseQuery.whereEqualTo("publicChannel", true)
        } else {
            baseQuery.whereArrayContains("memberUids", uid)
        }
        emitAll(
            scopedQuery.snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .handleObserveErrors(uid, path, OperationType.LIST)
        )
    }

    suspend fun sendMessage(channel: ChatChannel, senderName: String, text: String): Result<Unit> {
        if (isLocalMode) {
            localStore!!.sendMessage(channel, senderName, text)
            return Result.success(Unit)
        }
        var path = "chatChannels/${channel.id}/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(600)
            if (cleanText.isBlank()) return Result.success(Unit)
            val msgId = safeDocId("msg")
            val msgRef = db.collection("chatChannels").document(channel.id)
                .collection("messages").document(msgId)
            path = msgRef.path
            val members = if (channel.publicChannel) emptyList() else (channel.memberUids + uid).distinct().take(50)
            msgRef.set(
                mapOf(
                    "channelId" to channel.id,
                    "senderId" to uid,
                    "senderName" to senderName.trim().ifBlank { "IRON Athlete" }.take(60),
                    "text" to cleanText,
                    "publicChannel" to channel.publicChannel,
                    "memberUids" to members,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("chatChannels").document(channel.id).update(
                mapOf(
                    "lastMessage" to cleanText.take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
