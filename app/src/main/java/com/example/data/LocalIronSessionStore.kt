package com.example.data

import android.content.Context
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Date
import java.util.UUID

/**
 * Reactive on-device JSON persistence store used ONLY when the athlete signs in via
 * verified Email or Phone OTP (without linking Google Cloud Sync yet).
 *
 * When signed in with Google (`Firebase.auth.currentUser != null`), IronRepository uses
 * Firebase Firestore directly so all cloud rules remain strictly gated behind Google Sign-In.
 */
class LocalIronSessionStore(context: Context, private val localUid: String) {
    private val safeUid = localUid.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(48)
    private val storeDir = File(context.applicationContext.filesDir, "iron_local_accounts/$safeUid").apply { mkdirs() }
    private val dataFile = File(storeDir, "iron_state.json")

    private val _profile = MutableStateFlow<UserProfile?>(null)
    val profile: StateFlow<UserProfile?> = _profile.asStateFlow()

    private val _plans = MutableStateFlow<List<WorkoutPlan>>(emptyList())
    val plans: StateFlow<List<WorkoutPlan>> = _plans.asStateFlow()

    private val _logs = MutableStateFlow<List<WorkoutLog>>(emptyList())
    val logs: StateFlow<List<WorkoutLog>> = _logs.asStateFlow()

    private val _meals = MutableStateFlow<List<MealItem>>(emptyList())
    val meals: StateFlow<List<MealItem>> = _meals.asStateFlow()

    private val _progress = MutableStateFlow<List<ProgressEntry>>(emptyList())
    val progress: StateFlow<List<ProgressEntry>> = _progress.asStateFlow()

    private val _archives = MutableStateFlow<List<TrophyArchive>>(emptyList())
    val archives: StateFlow<List<TrophyArchive>> = _archives.asStateFlow()

    private val _leaderboard = MutableStateFlow<List<AthleteProfile>>(emptyList())
    val leaderboard: StateFlow<List<AthleteProfile>> = _leaderboard.asStateFlow()

    private val _following = MutableStateFlow<List<FollowingRelation>>(emptyList())
    val following: StateFlow<List<FollowingRelation>> = _following.asStateFlow()

    private val _posts = MutableStateFlow<List<ArenaPost>>(emptyList())
    val posts: StateFlow<List<ArenaPost>> = _posts.asStateFlow()

    private val _commentsByPost = MutableStateFlow<Map<String, List<ArenaComment>>>(emptyMap())
    val commentsByPost: StateFlow<Map<String, List<ArenaComment>>> = _commentsByPost.asStateFlow()

    private val _channels = MutableStateFlow<List<ChatChannel>>(emptyList())
    val channels: StateFlow<List<ChatChannel>> = _channels.asStateFlow()

    private val _messagesByChannel = MutableStateFlow<Map<String, List<ChatMessage>>>(emptyMap())
    val messagesByChannel: StateFlow<Map<String, List<ChatMessage>>> = _messagesByChannel.asStateFlow()

    init {
        loadFromDisk()
    }

    private fun loadFromDisk() {
        if (!dataFile.exists()) return
        runCatching {
            val root = JSONObject(dataFile.readText(Charsets.UTF_8))
            root.optJSONObject("profile")?.let { p ->
                _profile.value = parseProfile(p)
            }
            root.optJSONArray("plans")?.let { arr ->
                _plans.value = (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::parsePlan) }
            }
            root.optJSONArray("logs")?.let { arr ->
                _logs.value = (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::parseLog) }
            }
            root.optJSONArray("meals")?.let { arr ->
                _meals.value = (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::parseMeal) }
            }
            root.optJSONArray("progress")?.let { arr ->
                _progress.value = (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::parseProgress) }
            }
            root.optJSONArray("posts")?.let { arr ->
                _posts.value = (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::parsePost) }
            }
            refreshSelfLeaderboard()
        }
    }

    private fun persistToDisk() {
        runCatching {
            val root = JSONObject()
            _profile.value?.let { root.put("profile", serializeProfile(it)) }
            root.put("plans", JSONArray().apply { _plans.value.forEach { put(serializePlan(it)) } })
            root.put("logs", JSONArray().apply { _logs.value.take(250).forEach { put(serializeLog(it)) } })
            root.put("meals", JSONArray().apply { _meals.value.forEach { put(serializeMeal(it)) } })
            root.put("progress", JSONArray().apply { _progress.value.take(100).forEach { put(serializeProgress(it)) } })
            root.put("posts", JSONArray().apply { _posts.value.take(60).forEach { put(serializePost(it)) } })
            dataFile.writeText(root.toString(), Charsets.UTF_8)
        }
    }

    private fun refreshSelfLeaderboard() {
        val p = _profile.value ?: return
        val self = AthleteProfile(
            id = localUid,
            userId = localUid,
            displayName = p.displayName.ifBlank { "IRON Athlete" },
            handle = p.handle,
            bio = p.bio,
            bannerUri = p.bannerUri,
            avatarUri = p.avatarUri,
            goalPhase = p.goalPhase,
            publicProfile = p.publicProfile,
            hideWeightStats = p.hideWeightStats,
            monthlyTrophies = p.monthlyTrophies,
            lifetimeTrophies = p.lifetimeTrophies,
            trophyMonthKey = p.trophyMonthKey,
            totalLiftUpgradeKg = p.totalLiftUpgradeKg,
            bestUpgradeExercise = p.bestUpgradeExercise,
            bestUpgradeDeltaKg = p.bestUpgradeDeltaKg,
            bestUpgradePercent = p.bestUpgradePercent,
            exerciseUpgrades = p.exerciseUpgrades,
            pinnedBadges = p.pinnedBadges,
            streakDays = p.streakDays,
            followingCount = _following.value.size
        )
        _leaderboard.value = listOf(self)
    }

    fun saveProfile(profile: UserProfile) {
        val clean = profile.copy(
            id = localUid,
            userId = localUid,
            updatedAt = Timestamp.now(),
            createdAt = profile.createdAt ?: Timestamp.now()
        )
        _profile.value = clean
        refreshSelfLeaderboard()
        persistToDisk()
    }

    fun savePlan(
        title: String,
        splitType: String,
        daysPerWeek: Int,
        focusDay: String,
        exercises: List<ExercisePrescription>,
        sourceAuthorName: String?
    ) {
        val id = "plan_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val maps = exercises.take(20).map { it.toMap() }
        val entry = WorkoutPlan(
            id = id,
            userId = localUid,
            title = title.trim().ifBlank { "Custom IRON Split" }.take(120),
            splitType = splitType.trim().ifBlank { "Custom" }.take(60),
            daysPerWeek = daysPerWeek.coerceIn(1, 7),
            focusDay = focusDay.trim().take(120),
            exercises = maps,
            sourceAuthorName = sourceAuthorName.orEmpty(),
            active = true,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        _plans.value = listOf(entry) + _plans.value
        persistToDisk()
    }

    fun updatePlanExercises(planId: String, exercises: List<ExercisePrescription>) {
        val maps = exercises.take(20).map { it.toMap() }
        _plans.value = _plans.value.map {
            if (it.id == planId) it.copy(exercises = maps, updatedAt = Timestamp.now()) else it
        }
        persistToDisk()
    }

    fun addLog(
        exerciseName: String,
        weightKg: Double,
        reps: Int,
        setNumber: Int,
        totalSets: Int,
        prType: PrType,
        currentProfile: UserProfile,
        previousLogs: List<WorkoutLog>,
        setType: String = SetTypeTag.NORMAL.name
    ) {
        val id = "set_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val monthKey = currentMonthKey()
        val trophies = prType.trophies
        val log = WorkoutLog(
            id = id,
            userId = localUid,
            exerciseName = exerciseName.trim().ifBlank { "Exercise" }.take(100),
            weightKg = weightKg.coerceIn(0.0, 1000.0),
            reps = reps.coerceIn(1, 500),
            setNumber = setNumber.coerceIn(1, 50),
            totalSets = totalSets.coerceIn(1, 50),
            prType = prType.name,
            trophiesAwarded = trophies,
            monthKey = monthKey,
            completed = true,
            setType = setType,
            createdAt = Timestamp.now()
        )
        _logs.value = listOf(log) + _logs.value
        val upgrades = computeLiftUpgrades(listOf(log) + previousLogs)
        val updatedMonthly = if (trophies > 0) {
            if (currentProfile.trophyMonthKey == monthKey) currentProfile.monthlyTrophies + trophies else trophies
        } else currentProfile.monthlyTrophies
        saveProfile(
            currentProfile.copy(
                monthlyTrophies = updatedMonthly,
                lifetimeTrophies = currentProfile.lifetimeTrophies + trophies,
                trophyMonthKey = monthKey,
                totalLiftUpgradeKg = upgrades.totalUpgradeKg,
                bestUpgradeExercise = upgrades.bestExercise,
                bestUpgradeDeltaKg = upgrades.bestDeltaKg,
                bestUpgradePercent = upgrades.bestPercent,
                exerciseUpgrades = upgrades.perExerciseUpgrades
            )
        )
    }

    fun replaceMeals(generated: List<GeneratedMeal>) {
        _meals.value = generated.mapIndexed { idx, meal ->
            MealItem(
                id = "meal_${idx}_${UUID.randomUUID().toString().replace("-", "").take(8)}",
                userId = localUid,
                mealSlot = meal.mealSlot.take(40),
                title = meal.title.take(120),
                description = meal.description.take(600),
                calories = meal.calories.coerceIn(0, 5000),
                proteinG = meal.proteinG.coerceIn(0, 400),
                carbsG = meal.carbsG.coerceIn(0, 600),
                fatsG = meal.fatsG.coerceIn(0, 300),
                waterMl = meal.waterMl.coerceIn(0, 3000),
                isCustom = false,
                allergySafeTags = meal.allergySafeTags.take(15),
                ingredients = meal.ingredients.take(25),
                eaten = false,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        }
        persistToDisk()
    }

    fun addCustomMeal(
        mealSlot: String,
        title: String,
        description: String,
        calories: Int,
        proteinG: Int,
        carbsG: Int,
        fatsG: Int,
        waterMl: Int,
        ingredients: List<String>,
        eaten: Boolean
    ) {
        val meal = MealItem(
            id = "cmeal_${UUID.randomUUID().toString().replace("-", "").take(10)}",
            userId = localUid,
            mealSlot = mealSlot.trim().ifBlank { "Custom Meal" }.take(40),
            title = title.trim().ifBlank { "Custom Food" }.take(120),
            description = description.trim().take(600),
            calories = calories.coerceIn(0, 5000),
            proteinG = proteinG.coerceIn(0, 400),
            carbsG = carbsG.coerceIn(0, 600),
            fatsG = fatsG.coerceIn(0, 300),
            waterMl = waterMl.coerceIn(0, 3000),
            isCustom = true,
            allergySafeTags = listOf("Custom"),
            ingredients = ingredients.take(20),
            eaten = eaten,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        _meals.value = listOf(meal) + _meals.value
        persistToDisk()
    }

    fun deleteMeal(mealId: String) {
        _meals.value = _meals.value.filterNot { it.id == mealId }
        persistToDisk()
    }

    fun updateMealAfterSwap(mealId: String, swapped: GeneratedMeal) {
        _meals.value = _meals.value.map { m ->
            if (m.id == mealId) m.copy(
                title = swapped.title.take(120),
                description = swapped.description.take(600),
                calories = swapped.calories.coerceIn(0, 5000),
                proteinG = swapped.proteinG.coerceIn(0, 400),
                carbsG = swapped.carbsG.coerceIn(0, 600),
                fatsG = swapped.fatsG.coerceIn(0, 300),
                waterMl = swapped.waterMl.coerceIn(0, 3000),
                allergySafeTags = swapped.allergySafeTags.take(15),
                ingredients = swapped.ingredients.take(25),
                updatedAt = Timestamp.now()
            ) else m
        }
        persistToDisk()
    }

    fun toggleMealEaten(mealId: String, eaten: Boolean) {
        _meals.value = _meals.value.map { if (it.id == mealId) it.copy(eaten = eaten, updatedAt = Timestamp.now()) else it }
        persistToDisk()
    }

    fun addProgress(dateLabel: String, weightKg: Double, photoUri: String?, note: String?) {
        val entry = ProgressEntry(
            id = "prog_${UUID.randomUUID().toString().replace("-", "").take(10)}",
            userId = localUid,
            dateLabel = dateLabel.trim().ifBlank { "Today" }.take(40),
            weightKg = weightKg.coerceIn(20.0, 400.0),
            photoUri = photoUri.orEmpty().take(600),
            note = note.orEmpty().trim().take(300),
            createdAt = Timestamp.now()
        )
        _progress.value = listOf(entry) + _progress.value
        persistToDisk()
    }

    fun addArchive(profile: UserProfile, currentRank: Int) {
        val archive = TrophyArchive(
            id = "arc_${UUID.randomUUID().toString().replace("-", "").take(10)}",
            userId = localUid,
            monthKey = profile.trophyMonthKey,
            monthLabel = formatMonthLabel(profile.trophyMonthKey),
            trophies = profile.monthlyTrophies,
            finalRank = currentRank.coerceAtLeast(1),
            createdAt = Timestamp.now()
        )
        _archives.value = listOf(archive) + _archives.value
    }

    fun publishPost(
        authorName: String,
        postType: String,
        title: String,
        body: String,
        mediaUri: String?,
        mediaType: String,
        exerciseName: String?,
        liftDeltaKg: Double?,
        prWeightKg: Double?,
        prReps: Int?,
        trophiesAwarded: Int?,
        splitTitle: String?,
        splitExercises: List<ExercisePrescription>?
    ) {
        val post = ArenaPost(
            id = "post_${UUID.randomUUID().toString().replace("-", "").take(10)}",
            authorId = localUid,
            authorName = authorName.trim().ifBlank { "IRON Athlete" }.take(60),
            postType = postType,
            title = title.trim().ifBlank { "IRON Lift Clip" }.take(140),
            body = body.trim().ifBlank { "Forging strength." }.take(1000),
            visibility = "PUBLIC",
            mediaUri = mediaUri.orEmpty().take(700),
            mediaType = if (mediaType in listOf("IMAGE", "VIDEO")) mediaType else "NONE",
            exerciseName = exerciseName.orEmpty().take(100),
            liftDeltaKg = liftDeltaKg ?: 0.0,
            prWeightKg = prWeightKg ?: 0.0,
            prReps = prReps ?: 1,
            trophiesAwarded = trophiesAwarded ?: 0,
            splitTitle = splitTitle.orEmpty().take(120),
            splitExercises = splitExercises?.take(15)?.map { it.toMap() }.orEmpty(),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        _posts.value = listOf(post) + _posts.value
        persistToDisk()
    }

    fun toggleLike(postId: String) {
        _posts.value = _posts.value.map { p ->
            if (p.id == postId) {
                val liked = localUid in p.likedByUids
                val next = if (liked) p.likedByUids - localUid else p.likedByUids + localUid
                p.copy(likedByUids = next, likesCount = next.size)
            } else p
        }
        persistToDisk()
    }

    fun incrementShare(postId: String) {
        _posts.value = _posts.value.map { if (it.id == postId) it.copy(sharesCount = it.sharesCount + 1) else it }
        persistToDisk()
    }

    fun addComment(postId: String, authorName: String, text: String) {
        val comment = ArenaComment(
            id = "cmt_${UUID.randomUUID().toString().replace("-", "").take(10)}",
            postId = postId,
            authorId = localUid,
            authorName = authorName.trim().ifBlank { "IRON Athlete" },
            text = text.trim().take(400),
            visibility = "PUBLIC",
            createdAt = Timestamp.now()
        )
        val cur = _commentsByPost.value[postId].orEmpty()
        _commentsByPost.value = _commentsByPost.value + (postId to (cur + comment))
        _posts.value = _posts.value.map { if (it.id == postId) it.copy(commentsCount = it.commentsCount + 1) else it }
    }

    fun toggleFollow(target: AthleteProfile, currentlyFollowing: Boolean) {
        _following.value = if (currentlyFollowing) {
            _following.value.filterNot { it.targetUid == target.userId }
        } else {
            _following.value + FollowingRelation(
                id = target.userId,
                userId = localUid,
                targetUid = target.userId,
                targetName = target.displayName,
                createdAt = Timestamp.now()
            )
        }
        refreshSelfLeaderboard()
    }

    fun createOrOpenChannel(
        channelId: String,
        name: String,
        channelType: String,
        publicChannel: Boolean,
        memberUids: List<String>
    ): String {
        val safeId = channelId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100)
        if (_channels.value.none { it.id == safeId }) {
            val ch = ChatChannel(
                id = safeId,
                name = name.trim().ifBlank { "Training Room" }.take(80),
                channelType = if (channelType == "DM") "DM" else "COMMUNITY",
                publicChannel = publicChannel,
                memberUids = (memberUids + localUid).distinct(),
                lastMessage = "Channel started",
                createdBy = localUid,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            _channels.value = listOf(ch) + _channels.value
        }
        return safeId
    }

    fun sendMessage(channel: ChatChannel, senderName: String, text: String) {
        val cleanText = text.trim().take(600)
        if (cleanText.isBlank()) return
        val msg = ChatMessage(
            id = "msg_${UUID.randomUUID().toString().replace("-", "").take(10)}",
            channelId = channel.id,
            senderId = localUid,
            senderName = senderName.trim().ifBlank { "IRON Athlete" },
            text = cleanText,
            publicChannel = channel.publicChannel,
            memberUids = channel.memberUids,
            createdAt = Timestamp.now()
        )
        val cur = _messagesByChannel.value[channel.id].orEmpty()
        _messagesByChannel.value = _messagesByChannel.value + (channel.id to (cur + msg))
        _channels.value = _channels.value.map {
            if (it.id == channel.id) it.copy(lastMessage = cleanText, updatedAt = Timestamp.now()) else it
        }
    }

    private fun ExercisePrescription.toMap(): Map<String, Any> = mapOf(
        "name" to name.take(100),
        "sets" to sets.coerceIn(1, 10),
        "reps" to reps.coerceIn(1, 50),
        "targetWeightKg" to targetWeightKg.coerceIn(0.0, 500.0),
        "restSeconds" to restSeconds.coerceIn(30, 300),
        "progressionNote" to progressionNote.take(160)
    )

    // --- JSON SERIALIZERS ---

    private fun serializeProfile(p: UserProfile): JSONObject = JSONObject().apply {
        put("userId", p.userId)
        put("displayName", p.displayName)
        put("handle", p.handle)
        put("bannerUri", p.bannerUri)
        put("avatarUri", p.avatarUri)
        put("email", p.email)
        put("phone", p.phone)
        put("bio", p.bio)
        put("dobDay", p.dobDay)
        put("dobMonth", p.dobMonth)
        put("dobYear", p.dobYear)
        put("gender", p.gender)
        put("weightKg", p.weightKg)
        put("heightCm", p.heightCm)
        put("weightUnit", p.weightUnit)
        put("heightUnit", p.heightUnit)
        put("unitSystem", p.unitSystem)
        put("activityLevel", p.activityLevel)
        put("allergies", JSONArray(p.allergies))
        put("goalPhase", p.goalPhase)
        put("dailyCalories", p.dailyCalories)
        put("proteinTargetG", p.proteinTargetG)
        put("carbsTargetG", p.carbsTargetG)
        put("fatsTargetG", p.fatsTargetG)
        put("onboardingCompleted", p.onboardingCompleted)
        put("publicProfile", p.publicProfile)
        put("hideWeightStats", p.hideWeightStats)
        put("darkMode", p.darkMode)
        put("twoFactorEnabled", p.twoFactorEnabled)
        put("pinnedBadges", JSONArray(p.pinnedBadges))
        put("streakDays", p.streakDays)
        put("restDaysOfWeek", JSONArray(p.restDaysOfWeek))
        put("holidayModeEnabled", p.holidayModeEnabled)
        put("holidayUntilMs", p.holidayUntilMs)
        put("streakFreezeUntilMs", p.streakFreezeUntilMs)
        put("monthlyTrophies", p.monthlyTrophies)
        put("lifetimeTrophies", p.lifetimeTrophies)
        put("trophyMonthKey", p.trophyMonthKey)
        put("totalLiftUpgradeKg", p.totalLiftUpgradeKg)
        put("bestUpgradeExercise", p.bestUpgradeExercise)
        put("bestUpgradeDeltaKg", p.bestUpgradeDeltaKg)
        put("bestUpgradePercent", p.bestUpgradePercent)
        put("wearableSource", p.wearableSource)
        put("dailySteps", p.dailySteps)
        put("sleepMinutes", p.sleepMinutes)
        put("waterLiters", p.waterLiters)
        put("loggedDrinks", JSONArray().apply {
            p.loggedDrinks.forEach { map ->
                put(JSONObject().apply { map.forEach { (k, v) -> put(k, v) } })
            }
        })
        put("supplementsChecked", JSONArray(p.supplementsChecked))
        put("customSupplements", JSONArray(p.customSupplements))
        put("createdAtMs", p.createdAt?.toDate()?.time ?: System.currentTimeMillis())
    }

    private fun parseProfile(j: JSONObject): UserProfile = UserProfile(
        id = localUid,
        userId = j.optString("userId", localUid),
        displayName = j.optString("displayName", "IRON Athlete"),
        handle = j.optString("handle", ""),
        bannerUri = j.optString("bannerUri", ""),
        avatarUri = j.optString("avatarUri", ""),
        email = j.optString("email", ""),
        phone = j.optString("phone", ""),
        bio = j.optString("bio", ""),
        dobDay = j.optInt("dobDay", 14),
        dobMonth = j.optInt("dobMonth", 5),
        dobYear = j.optInt("dobYear", 2002),
        gender = j.optString("gender", GenderOption.MALE.name),
        weightKg = j.optDouble("weightKg", 76.0),
        heightCm = j.optDouble("heightCm", 180.0),
        weightUnit = j.optString("weightUnit", "KG"),
        heightUnit = j.optString("heightUnit", "CM"),
        unitSystem = j.optString("unitSystem", UNIT_EU_METRIC),
        activityLevel = j.optString("activityLevel", ActivityLevelOption.VERY_ACTIVE.name),
        allergies = j.optJSONArray("allergies").toStringList(),
        goalPhase = j.optString("goalPhase", GoalPhase.LEAN_BULK.name),
        dailyCalories = j.optInt("dailyCalories", 2780),
        proteinTargetG = j.optInt("proteinTargetG", 170),
        carbsTargetG = j.optInt("carbsTargetG", 320),
        fatsTargetG = j.optInt("fatsTargetG", 78),
        onboardingCompleted = j.optBoolean("onboardingCompleted", false),
        publicProfile = j.optBoolean("publicProfile", true),
        hideWeightStats = j.optBoolean("hideWeightStats", false),
        darkMode = j.optBoolean("darkMode", false),
        twoFactorEnabled = j.optBoolean("twoFactorEnabled", false),
        pinnedBadges = j.optJSONArray("pinnedBadges").toStringList(),
        streakDays = j.optInt("streakDays", 1),
        restDaysOfWeek = j.optJSONArray("restDaysOfWeek").toIntList().ifEmpty { listOf(7) },
        holidayModeEnabled = j.optBoolean("holidayModeEnabled", false),
        holidayUntilMs = j.optLong("holidayUntilMs", 0L),
        streakFreezeUntilMs = j.optLong("streakFreezeUntilMs", 0L),
        monthlyTrophies = j.optInt("monthlyTrophies", 0),
        lifetimeTrophies = j.optInt("lifetimeTrophies", 0),
        trophyMonthKey = j.optString("trophyMonthKey", currentMonthKey()),
        totalLiftUpgradeKg = j.optDouble("totalLiftUpgradeKg", 0.0),
        bestUpgradeExercise = j.optString("bestUpgradeExercise", ""),
        bestUpgradeDeltaKg = j.optDouble("bestUpgradeDeltaKg", 0.0),
        bestUpgradePercent = j.optDouble("bestUpgradePercent", 0.0),
        wearableSource = j.optString("wearableSource", "Android Step Sensor"),
        dailySteps = j.optInt("dailySteps", 0),
        sleepMinutes = j.optInt("sleepMinutes", 450),
        waterLiters = j.optDouble("waterLiters", 0.0),
        loggedDrinks = j.optJSONArray("loggedDrinks").toMapList(),
        supplementsChecked = j.optJSONArray("supplementsChecked").toStringList(),
        customSupplements = j.optJSONArray("customSupplements").toStringList(),
        createdAt = Timestamp(Date(j.optLong("createdAtMs", System.currentTimeMillis())))
    )

    private fun serializePlan(p: WorkoutPlan): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("title", p.title)
        put("splitType", p.splitType)
        put("focusDay", p.focusDay)
        put("daysPerWeek", p.daysPerWeek)
        put("exercises", JSONArray().apply {
            p.exercises.forEach { map ->
                put(JSONObject().apply { map.forEach { (k, v) -> put(k, v) } })
            }
        })
        put("createdAtMs", p.createdAt?.toDate()?.time ?: System.currentTimeMillis())
    }

    private fun parsePlan(j: JSONObject): WorkoutPlan = WorkoutPlan(
        id = j.optString("id"),
        userId = localUid,
        title = j.optString("title"),
        splitType = j.optString("splitType"),
        focusDay = j.optString("focusDay"),
        daysPerWeek = j.optInt("daysPerWeek", 4),
        exercises = j.optJSONArray("exercises").toMapList(),
        createdAt = Timestamp(Date(j.optLong("createdAtMs", System.currentTimeMillis())))
    )

    private fun serializeLog(l: WorkoutLog): JSONObject = JSONObject().apply {
        put("id", l.id)
        put("exerciseName", l.exerciseName)
        put("weightKg", l.weightKg)
        put("reps", l.reps)
        put("setNumber", l.setNumber)
        put("totalSets", l.totalSets)
        put("prType", l.prType)
        put("trophiesAwarded", l.trophiesAwarded)
        put("monthKey", l.monthKey)
        put("completed", l.completed)
        put("createdAtMs", l.createdAt?.toDate()?.time ?: System.currentTimeMillis())
    }

    private fun parseLog(j: JSONObject): WorkoutLog = WorkoutLog(
        id = j.optString("id"),
        userId = localUid,
        exerciseName = j.optString("exerciseName"),
        weightKg = j.optDouble("weightKg", 0.0),
        reps = j.optInt("reps", 1),
        setNumber = j.optInt("setNumber", 1),
        totalSets = j.optInt("totalSets", 4),
        prType = j.optString("prType", PrType.NONE.name),
        trophiesAwarded = j.optInt("trophiesAwarded", 0),
        monthKey = j.optString("monthKey", currentMonthKey()),
        completed = j.optBoolean("completed", true),
        createdAt = Timestamp(Date(j.optLong("createdAtMs", System.currentTimeMillis())))
    )

    private fun serializeMeal(m: MealItem): JSONObject = JSONObject().apply {
        put("id", m.id)
        put("mealSlot", m.mealSlot)
        put("title", m.title)
        put("description", m.description)
        put("calories", m.calories)
        put("proteinG", m.proteinG)
        put("carbsG", m.carbsG)
        put("fatsG", m.fatsG)
        put("waterMl", m.waterMl)
        put("isCustom", m.isCustom)
        put("ingredients", JSONArray(m.ingredients))
        put("eaten", m.eaten)
    }

    private fun parseMeal(j: JSONObject): MealItem = MealItem(
        id = j.optString("id"),
        userId = localUid,
        mealSlot = j.optString("mealSlot"),
        title = j.optString("title"),
        description = j.optString("description"),
        calories = j.optInt("calories", 0),
        proteinG = j.optInt("proteinG", 0),
        carbsG = j.optInt("carbsG", 0),
        fatsG = j.optInt("fatsG", 0),
        waterMl = j.optInt("waterMl", 150),
        isCustom = j.optBoolean("isCustom", false),
        ingredients = j.optJSONArray("ingredients").toStringList(),
        eaten = j.optBoolean("eaten", false)
    )

    private fun serializeProgress(p: ProgressEntry): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("weightKg", p.weightKg)
        put("photoUri", p.photoUri)
        put("note", p.note)
        put("dateLabel", p.dateLabel)
        put("createdAtMs", p.createdAt?.toDate()?.time ?: System.currentTimeMillis())
    }

    private fun parseProgress(j: JSONObject): ProgressEntry = ProgressEntry(
        id = j.optString("id"),
        userId = localUid,
        weightKg = j.optDouble("weightKg", 75.0),
        photoUri = j.optString("photoUri", ""),
        note = j.optString("note", ""),
        dateLabel = j.optString("dateLabel", ""),
        createdAt = Timestamp(Date(j.optLong("createdAtMs", System.currentTimeMillis())))
    )

    private fun serializePost(p: ArenaPost): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("authorName", p.authorName)
        put("postType", p.postType)
        put("title", p.title)
        put("body", p.body)
        put("mediaUri", p.mediaUri)
        put("mediaType", p.mediaType)
        put("exerciseName", p.exerciseName)
        put("liftDeltaKg", p.liftDeltaKg)
        put("likesCount", p.likesCount)
        put("commentsCount", p.commentsCount)
        put("sharesCount", p.sharesCount)
        put("likedByUids", JSONArray(p.likedByUids))
    }

    private fun parsePost(j: JSONObject): ArenaPost = ArenaPost(
        id = j.optString("id"),
        authorId = localUid,
        authorName = j.optString("authorName"),
        postType = j.optString("postType", "PR_MILESTONE"),
        title = j.optString("title"),
        body = j.optString("body"),
        mediaUri = j.optString("mediaUri", ""),
        mediaType = j.optString("mediaType", "NONE"),
        exerciseName = j.optString("exerciseName", ""),
        liftDeltaKg = j.optDouble("liftDeltaKg", 0.0),
        likesCount = j.optInt("likesCount", 0),
        commentsCount = j.optInt("commentsCount", 0),
        sharesCount = j.optInt("sharesCount", 0),
        likedByUids = j.optJSONArray("likedByUids").toStringList()
    )

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { optString(it).takeIf { s -> s.isNotBlank() } }
    }

    private fun JSONArray?.toIntList(): List<Int> {
        if (this == null) return emptyList()
        return (0 until length()).map { optInt(it) }
    }

    private fun JSONArray?.toMapList(): List<Map<String, Any>> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { idx ->
            val obj = optJSONObject(idx) ?: return@mapNotNull null
            val map = mutableMapOf<String, Any>()
            obj.keys().forEach { k ->
                val v = obj.opt(k)
                if (v != null && v != JSONObject.NULL) {
                    map[k] = v
                }
            }
            map
        }
    }
}
