package com.example.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityLevelOption
import com.example.data.AiPrDayPlan
import com.example.data.ArenaComment
import com.example.data.ArenaPost
import com.example.data.AthleteProfile
import com.example.data.BodyScanResult
import com.example.data.ChatChannel
import com.example.data.ChatMessage
import com.example.data.ExerciseFormGuide
import com.example.data.ExercisePrescription
import com.example.data.ExerciseSessionBreakdown
import com.example.data.FollowingRelation
import com.example.data.GenderOption
import com.example.data.GoalPhase
import com.example.data.IronAiService
import com.example.data.IronDeviceBridge
import com.example.data.IronRepository
import com.example.data.MealItem
import com.example.data.PostWorkoutSummaryData
import com.example.data.PrMilestoneCelebration
import com.example.data.PrType
import com.example.data.PrivateBodyVaultStore
import com.example.data.PrivateVaultPhoto
import com.example.data.ProgressEntry
import com.example.data.SetTypeTag
import com.example.data.TrophyArchive
import com.example.data.UserProfile
import com.example.data.STREAK_FREEZE_DURATION_MS
import com.example.data.UNIT_EU_METRIC
import com.example.data.UNIT_US_IMPERIAL
import com.example.data.WorkoutLog
import com.example.data.WorkoutPlan
import com.example.data.buildBigThreePrDayPlan
import com.example.data.normalizeExerciseKey
import com.example.data.calculateDailyTargets
import com.example.data.currentMonthKey
import com.example.data.evaluateSetPr
import com.example.data.isHolidayActive
import com.example.data.isTodayScheduledRestDay
import com.example.data.sanitizeAthleteHandle
import com.example.data.weekdayShortLabel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "IronViewModel"

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface AiTaskState {
    data object Idle : AiTaskState
    data class Loading(val label: String) : AiTaskState
    data class Success(val message: String) : AiTaskState
    data class Error(val message: String) : AiTaskState
}

sealed interface FormGuideState {
    data object Idle : FormGuideState
    data object Loading : FormGuideState
    data class Loaded(val exerciseName: String, val guide: ExerciseFormGuide) : FormGuideState
    data class Error(val message: String) : FormGuideState
}

sealed interface BodyScanUiState {
    data object Idle : BodyScanUiState
    data object Scanning : BodyScanUiState
    data class Ready(val result: BodyScanResult) : BodyScanUiState
    data class Error(val message: String) : BodyScanUiState
}

sealed interface PrDayUiState {
    data object Idle : PrDayUiState
    data object Loading : PrDayUiState
    data class Ready(val plan: AiPrDayPlan) : PrDayUiState
    data class Error(val message: String) : PrDayUiState
}

data class ActiveWorkoutSessionState(
    val active: Boolean = false,
    val paused: Boolean = false,
    val planTitle: String = "",
    val startedAtEpochSec: Long = 0L,
    val elapsedSeconds: Int = 0,
    val finishedExercises: Set<String> = emptySet()
)

data class RestTimerState(
    val active: Boolean = false,
    val paused: Boolean = false,
    val totalSeconds: Int = 90,
    val remainingSeconds: Int = 90,
    val exerciseName: String = "Bench Press",
    val setLabel: String = "Set 1 of 4",
    val nextSetPreview: String = "Next: 95.0 kg × 8 reps",
    val lockScreenPreview: Boolean = false
)

class IronViewModel(
    val currentUserId: String,
    private val repository: IronRepository,
    private val aiService: IronAiService,
    private val deviceBridge: IronDeviceBridge,
    val vaultStore: PrivateBodyVaultStore
) : ViewModel() {

    private fun <T> Flow<T>.toSafeStateFlow(
        initial: DataUiState<T> = DataUiState.Loading
    ): StateFlow<DataUiState<T>> =
        this.map<T, DataUiState<T>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(DataUiState.Error(root.message ?: "Failed to sync data"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = initial
            )

    val profileState: StateFlow<DataUiState<UserProfile?>> =
        repository.observeUserProfile().toSafeStateFlow()

    val workoutPlansState: StateFlow<DataUiState<List<WorkoutPlan>>> =
        repository.observeWorkoutPlans().toSafeStateFlow()

    val workoutLogsState: StateFlow<DataUiState<List<WorkoutLog>>> =
        repository.observeWorkoutLogs().toSafeStateFlow()

    val mealsState: StateFlow<DataUiState<List<MealItem>>> =
        repository.observeMeals().toSafeStateFlow()

    val progressEntriesState: StateFlow<DataUiState<List<ProgressEntry>>> =
        repository.observeProgressEntries().toSafeStateFlow()

    val leaderboardState: StateFlow<DataUiState<List<AthleteProfile>>> =
        repository.observePublicLeaderboard().toSafeStateFlow()

    val followingState: StateFlow<DataUiState<List<FollowingRelation>>> =
        repository.observeFollowing().toSafeStateFlow()

    val trophyArchivesState: StateFlow<DataUiState<List<TrophyArchive>>> =
        repository.observeTrophyArchives().toSafeStateFlow()

    val arenaPostsState: StateFlow<DataUiState<List<ArenaPost>>> =
        repository.observeArenaPosts().toSafeStateFlow()

    val communityChannelsState: StateFlow<DataUiState<List<ChatChannel>>> =
        repository.observeCommunityChannels().toSafeStateFlow()

    val dmChannelsState: StateFlow<DataUiState<List<ChatChannel>>> =
        repository.observeDirectMessageChannels().toSafeStateFlow()

    private val _selectedPostForComments = MutableStateFlow<String?>(null)
    val selectedPostForComments: StateFlow<String?> = _selectedPostForComments.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activePostCommentsState: StateFlow<DataUiState<List<ArenaComment>>> =
        _selectedPostForComments
            .flatMapLatest { postId ->
                if (postId.isNullOrBlank()) flowOf(emptyList())
                else repository.observePostComments(postId)
            }
            .toSafeStateFlow(DataUiState.Success(emptyList()))

    private val _selectedChannel = MutableStateFlow<ChatChannel?>(null)
    val selectedChannel: StateFlow<ChatChannel?> = _selectedChannel.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeMessagesState: StateFlow<DataUiState<List<ChatMessage>>> =
        _selectedChannel
            .flatMapLatest { channel ->
                if (channel == null) flowOf(emptyList())
                else repository.observeMessages(channel)
            }
            .toSafeStateFlow(DataUiState.Success(emptyList()))

    private val _aiWorkoutState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val aiWorkoutState: StateFlow<AiTaskState> = _aiWorkoutState.asStateFlow()

    private val _aiMealState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val aiMealState: StateFlow<AiTaskState> = _aiMealState.asStateFlow()

    private val _formGuideState = MutableStateFlow<FormGuideState>(FormGuideState.Idle)
    val formGuideState: StateFlow<FormGuideState> = _formGuideState.asStateFlow()

    private val _swappingMealId = MutableStateFlow<String?>(null)
    val swappingMealId: StateFlow<String?> = _swappingMealId.asStateFlow()

    private val _restTimer = MutableStateFlow(RestTimerState())
    val restTimer: StateFlow<RestTimerState> = _restTimer.asStateFlow()

    private val _prCelebration = MutableStateFlow<PrMilestoneCelebration?>(null)
    val prCelebration: StateFlow<PrMilestoneCelebration?> = _prCelebration.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _workoutSession = MutableStateFlow(ActiveWorkoutSessionState())
    val workoutSession: StateFlow<ActiveWorkoutSessionState> = _workoutSession.asStateFlow()

    private val _exerciseRestPrefs = MutableStateFlow<Map<String, Int>>(emptyMap())
    val exerciseRestPrefs: StateFlow<Map<String, Int>> = _exerciseRestPrefs.asStateFlow()

    private val _vaultPhotos = MutableStateFlow<List<PrivateVaultPhoto>>(emptyList())
    val vaultPhotos: StateFlow<List<PrivateVaultPhoto>> = _vaultPhotos.asStateFlow()

    private val _bodyScanState = MutableStateFlow<BodyScanUiState>(BodyScanUiState.Idle)
    val bodyScanState: StateFlow<BodyScanUiState> = _bodyScanState.asStateFlow()

    private val _postWorkoutSummary = MutableStateFlow<PostWorkoutSummaryData?>(null)
    val postWorkoutSummary: StateFlow<PostWorkoutSummaryData?> = _postWorkoutSummary.asStateFlow()

    private val _prDayState = MutableStateFlow<PrDayUiState>(PrDayUiState.Idle)
    val prDayState: StateFlow<PrDayUiState> = _prDayState.asStateFlow()

    val currentUserProfile: UserProfile
        get() = (profileState.value as? DataUiState.Success)?.data ?: defaultSeedProfile()

    val currentMonthlyRank: StateFlow<Int> = combine(
        profileState,
        leaderboardState
    ) { _, boardState ->
        val board = (boardState as? DataUiState.Success)?.data.orEmpty()
        val idx = board.indexOfFirst { it.userId == currentUserId }
        if (idx >= 0) idx + 1 else (board.size + 1)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 1)

    private var timerJob: Job? = null
    private var workoutStopwatchJob: Job? = null

    init {
        ensureDefaultCommunityChannel()
        checkMonthlyRollover()
        refreshVaultPhotos()
    }

    private fun defaultSeedProfile(): UserProfile {
        val fbUser = Firebase.auth.currentUser
        return UserProfile(
            userId = currentUserId,
            displayName = fbUser?.displayName?.takeIf { it.isNotBlank() } ?: "Alex",
            email = fbUser?.email.orEmpty(),
            trophyMonthKey = currentMonthKey()
        )
    }

    private fun ensureDefaultCommunityChannel() {
        viewModelScope.launch {
            repository.createOrOpenChannel(
                channelId = "iron_global_arena",
                name = "IRON Strength Hall",
                channelType = "COMMUNITY",
                publicChannel = true,
                memberUids = listOf(currentUserId)
            )
        }
    }

    private fun checkMonthlyRollover() {
        viewModelScope.launch {
            profileState.collect { state ->
                val prof = (state as? DataUiState.Success)?.data ?: return@collect
                if (prof.onboardingCompleted && prof.trophyMonthKey != currentMonthKey()) {
                    repository.archiveMonthIfRolledOver(prof, currentMonthlyRank.value)
                }
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    // --- ONBOARDING, PROFILE & DARK MODE ---

    fun completeOnboarding(
        displayName: String,
        phone: String,
        email: String = "",
        dobDay: Int,
        dobMonth: Int,
        dobYear: Int,
        gender: GenderOption,
        weightKg: Double,
        heightCm: Double,
        weightUnit: String,
        heightUnit: String,
        activityLevel: ActivityLevelOption,
        allergies: List<String>,
        goalPhase: GoalPhase,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val targets = calculateDailyTargets(
                weightKg = weightKg,
                heightCm = heightCm,
                birthYear = dobYear,
                gender = gender,
                activityLevel = activityLevel,
                goalPhase = goalPhase
            )
            val fbUser = Firebase.auth.currentUser
            val cleanName = displayName.trim().ifBlank { fbUser?.displayName ?: "Athlete" }
            val resolvedEmail = email.trim().ifBlank { fbUser?.email.orEmpty() }
            if (resolvedEmail.isNotBlank()) {
                vaultStore.registerEmailInDirectory(resolvedEmail)
            }
            val chosenUnit = if (weightUnit == "LBS" || heightUnit == "FT") UNIT_US_IMPERIAL else UNIT_EU_METRIC
            val profile = UserProfile(
                userId = currentUserId,
                displayName = cleanName,
                handle = sanitizeAthleteHandle("", cleanName),
                email = resolvedEmail,
                phone = phone.trim(),
                dobDay = dobDay,
                dobMonth = dobMonth,
                dobYear = dobYear,
                gender = gender.name,
                weightKg = weightKg,
                heightCm = heightCm,
                weightUnit = if (chosenUnit == UNIT_US_IMPERIAL) "LBS" else "KG",
                heightUnit = if (chosenUnit == UNIT_US_IMPERIAL) "FT" else "CM",
                unitSystem = chosenUnit,
                activityLevel = activityLevel.name,
                allergies = allergies,
                goalPhase = goalPhase.name,
                dailyCalories = targets.calories,
                proteinTargetG = targets.proteinG,
                carbsTargetG = targets.carbsG,
                fatsTargetG = targets.fatsG,
                onboardingCompleted = true,
                publicProfile = true,
                streakDays = 1,
                restDaysOfWeek = listOf(7),
                trophyMonthKey = currentMonthKey()
            )
            val result = repository.saveUserProfile(profile, isNewProfile = true)
            if (result.isSuccess) {
                vaultStore.markLocalOnboardingFinished()
                val todayLabel = SimpleDateFormat("MMM d", Locale.US).format(Date())
                repository.addProgressEntry(
                    dateLabel = todayLabel,
                    weightKg = weightKg,
                    photoUri = null,
                    note = "Starting IRON ${goalPhase.title} phase"
                )
                onComplete()
            } else {
                _toastMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to save profile"
            }
        }
    }

    /**
     * When a user signs in via Sign In (not Register) and no profile record exists yet on this device,
     * silently bootstrap a clean ready-to-use profile so they land straight on Home without re-asking
     * for Name, DOB, Gender, Weight, or Height.
     */
    fun ensureDefaultProfileForReturningSignIn(
        displayName: String,
        phone: String,
        email: String
    ) {
        viewModelScope.launch {
            val fbUser = Firebase.auth.currentUser
            val derivedFromEmail = email.trim().substringBefore("@")
                .replace(Regex("[^a-zA-Z0-9 ]"), " ")
                .trim()
                .split(" ")
                .firstOrNull { it.isNotBlank() }
                ?.replaceFirstChar { it.uppercaseChar() }
                .orEmpty()
            val cleanName = displayName.trim()
                .ifBlank { fbUser?.displayName.orEmpty().trim() }
                .ifBlank { derivedFromEmail }
                .ifBlank { "Athlete" }
            val resolvedEmail = email.trim().ifBlank { fbUser?.email.orEmpty() }
            if (resolvedEmail.isNotBlank()) {
                vaultStore.registerEmailInDirectory(resolvedEmail)
            }
            val defaultPhase = GoalPhase.LEAN_BULK
            val defaultActivity = ActivityLevelOption.MODERATE
            val targets = calculateDailyTargets(
                weightKg = 76.0,
                heightCm = 178.0,
                birthYear = 2000,
                gender = GenderOption.MALE,
                activityLevel = defaultActivity,
                goalPhase = defaultPhase
            )
            val profile = UserProfile(
                userId = currentUserId,
                displayName = cleanName,
                handle = sanitizeAthleteHandle("", cleanName),
                email = resolvedEmail,
                phone = phone.trim(),
                dobDay = 14,
                dobMonth = 5,
                dobYear = 2000,
                gender = GenderOption.MALE.name,
                weightKg = 76.0,
                heightCm = 178.0,
                weightUnit = "KG",
                heightUnit = "CM",
                unitSystem = UNIT_EU_METRIC,
                activityLevel = defaultActivity.name,
                allergies = emptyList(),
                goalPhase = defaultPhase.name,
                dailyCalories = targets.calories,
                proteinTargetG = targets.proteinG,
                carbsTargetG = targets.carbsG,
                fatsTargetG = targets.fatsG,
                onboardingCompleted = true,
                publicProfile = true,
                streakDays = 1,
                restDaysOfWeek = listOf(7),
                trophyMonthKey = currentMonthKey()
            )
            val result = repository.saveUserProfile(profile, isNewProfile = true)
            if (result.isSuccess) {
                vaultStore.markLocalOnboardingFinished()
            }
        }
    }

    fun updateProfile(transform: (UserProfile) -> UserProfile) {
        viewModelScope.launch {
            val updated = transform(currentUserProfile)
            val res = repository.saveUserProfile(updated, isNewProfile = false)
            if (res.isFailure) {
                _toastMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update settings"
            }
        }
    }

    fun toggleDarkMode(enabled: Boolean) {
        updateProfile { it.copy(darkMode = enabled) }
    }

    fun updateUnitSystem(unitSystem: String) {
        val safe = if (unitSystem == UNIT_US_IMPERIAL) UNIT_US_IMPERIAL else UNIT_EU_METRIC
        updateProfile {
            it.copy(
                unitSystem = safe,
                weightUnit = if (safe == UNIT_US_IMPERIAL) "LBS" else "KG",
                heightUnit = if (safe == UNIT_US_IMPERIAL) "FT" else "CM"
            )
        }
        _toastMessage.value = if (safe == UNIT_US_IMPERIAL) {
            "Switched to American Imperial (lbs, ft/in, fl oz)"
        } else {
            "Switched to European Metric (kg, cm, L)"
        }
    }

    fun updateAthleteIdentity(
        displayName: String,
        handle: String,
        bio: String,
        bannerUri: String,
        avatarUri: String
    ) {
        val safeName = displayName.trim().ifBlank { currentUserProfile.displayName }.take(60)
        val safeHandle = sanitizeAthleteHandle(handle, safeName)
        val safeBio = bio.trim().take(240)
        updateProfile {
            it.copy(
                displayName = safeName,
                handle = safeHandle,
                bio = safeBio,
                bannerUri = bannerUri.trim().take(600),
                avatarUri = avatarUri.trim().take(600)
            )
        }
        _toastMessage.value = "Profile updated (@$safeHandle)"
    }

    fun toggleRestDayOfWeek(isoDay: Int) {
        if (isoDay !in 1..7) return
        val current = currentUserProfile.restDaysOfWeek
        val next = if (isoDay in current) {
            current - isoDay
        } else {
            if (current.size >= 5) {
                _toastMessage.value = "Keep at least 2 training days per week."
                return
            }
            (current + isoDay).sorted()
        }
        updateProfile { it.copy(restDaysOfWeek = next) }
        val dayName = weekdayShortLabel(isoDay)
        _toastMessage.value = if (isoDay in next) {
            "$dayName marked as Rest Day — your streak stays safe"
        } else {
            "$dayName set back to Training Day"
        }
    }

    fun setHolidayMode(enabled: Boolean, durationDays: Int = 7) {
        val untilMs = if (enabled) {
            System.currentTimeMillis() + durationDays.coerceIn(1, 60) * 24L * 60L * 60L * 1000L
        } else 0L
        updateProfile {
            it.copy(
                holidayModeEnabled = enabled,
                holidayUntilMs = untilMs
            )
        }
        _toastMessage.value = if (enabled) {
            "Holiday timeout active ($durationDays days) — streak safely paused"
        } else {
            "Holiday mode turned off — welcome back!"
        }
    }

    fun toggleTwoFactor(enabled: Boolean) {
        vaultStore.setLocalTwoFactorEnabled(enabled)
        updateProfile { it.copy(twoFactorEnabled = enabled) }
        _toastMessage.value = if (enabled) {
            "2FA Verification Code protection enabled"
        } else {
            "2FA Verification Code disabled"
        }
    }

    fun togglePinnedBadge(badgeId: String) {
        val current = currentUserProfile.pinnedBadges
        val next = when {
            badgeId in current -> current - badgeId
            current.size >= 3 -> {
                _toastMessage.value = "You can pin up to 3 badges on your profile. Unpin one first."
                return
            }
            else -> current + badgeId
        }
        updateProfile { it.copy(pinnedBadges = next) }
        _toastMessage.value = if (badgeId in next) {
            "Badge pinned to your profile (${next.size}/3)"
        } else {
            "Badge removed from profile showcase"
        }
    }

    // --- ACTIVE WORKOUT SESSION (STOPWATCH + PER-EXERCISE REST PREF + 16H STREAK FREEZE) ---

    fun startWorkoutSession(planTitle: String) {
        if (!_workoutSession.value.active) {
            _workoutSession.value = ActiveWorkoutSessionState(
                active = true,
                paused = false,
                planTitle = planTitle,
                startedAtEpochSec = System.currentTimeMillis() / 1000L,
                elapsedSeconds = 0,
                finishedExercises = emptySet()
            )
            workoutStopwatchJob?.cancel()
            workoutStopwatchJob = viewModelScope.launch {
                while (_workoutSession.value.active) {
                    delay(1000L)
                    if (!_workoutSession.value.paused) {
                        _workoutSession.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
                    }
                }
            }
            _toastMessage.value = "Workout started — tap any exercise to log sets"
        }
    }

    fun togglePauseWorkoutSession() {
        if (!_workoutSession.value.active) return
        _workoutSession.update { it.copy(paused = !it.paused) }
    }

    fun finishWorkoutSession() {
        workoutStopwatchJob?.cancel()
        val snap = _workoutSession.value
        val elapsed = snap.elapsedSeconds
        val startedSec = snap.startedAtEpochSec
        _workoutSession.value = ActiveWorkoutSessionState()
        skipRestTimer()

        val allLogs = (workoutLogsState.value as? DataUiState.Success)?.data.orEmpty()
        val cutoffSec = if (startedSec > 0L) startedSec - 120L else (System.currentTimeMillis() / 1000L) - 3 * 3600L
        val sessionLogs = allLogs.filter { it.completed && (it.createdAt?.seconds ?: Long.MAX_VALUE) >= cutoffSec }
        val prsBroken = sessionLogs.filter { it.prType != PrType.NONE.name }
        val totalVol = sessionLogs.sumOf { it.weightKg * it.reps }
        val breakdowns = sessionLogs
            .groupBy { it.exerciseName }
            .map { (name, list) ->
                ExerciseSessionBreakdown(
                    exerciseName = name,
                    setsCompleted = list.size,
                    peakWeightKg = list.maxOfOrNull { it.weightKg } ?: 0.0,
                    totalVolumeKg = list.sumOf { it.weightKg * it.reps },
                    hasPr = list.any { it.prType != PrType.NONE.name }
                )
            }
            .sortedByDescending { it.totalVolumeKg }

        val timeFmt = SimpleDateFormat("MMM d • h:mm a", Locale.US)
        _postWorkoutSummary.value = PostWorkoutSummaryData(
            sessionTitle = snap.planTitle.ifBlank { "IRON Training Session" },
            durationSeconds = elapsed.coerceAtLeast(60),
            totalSets = sessionLogs.size,
            totalVolumeKg = totalVol,
            prsBroken = prsBroken,
            sessionLogs = sessionLogs,
            exerciseBreakdowns = breakdowns,
            completedAtLabel = timeFmt.format(Date())
        )

        val mins = (elapsed / 60).coerceAtLeast(1)
        val freezeUntil = System.currentTimeMillis() + STREAK_FREEZE_DURATION_MS
        val alreadyFrozenToday = currentUserProfile.streakFreezeUntilMs > System.currentTimeMillis()
        updateProfile {
            it.copy(
                streakDays = if (alreadyFrozenToday) it.streakDays else (it.streakDays + 1),
                streakFreezeUntilMs = freezeUntil,
                holidayModeEnabled = false,
                holidayUntilMs = 0L
            )
        }
        _toastMessage.value = "Workout finished ($mins min) • Streak frozen for 16h!"
    }

    fun dismissPostWorkoutSummary() {
        _postWorkoutSummary.value = null
    }

    fun sharePostWorkoutSummaryToArena(summary: PostWorkoutSummaryData) {
        viewModelScope.launch {
            val mins = (summary.durationSeconds / 60).coerceAtLeast(1)
            val volStr = String.format(Locale.US, "%,.0f", summary.totalVolumeKg)
            val prNote = if (summary.prsBroken.isNotEmpty()) {
                " • ${summary.prsBroken.size} new PR${if (summary.prsBroken.size == 1) "" else "s"} broken!"
            } else ""
            val res = repository.publishArenaPost(
                authorName = currentUserProfile.displayName,
                postType = "PROGRESS_UPDATE",
                title = "${currentUserProfile.displayName} finished ${summary.sessionTitle}",
                body = "Duration: ${mins}m • ${summary.totalSets} sets • $volStr kg total volume$prNote"
            )
            _postWorkoutSummary.value = null
            _toastMessage.value = if (res.isSuccess) "Workout Summary shared to IRON Arena!" else "Failed to share summary"
        }
    }

    fun addExerciseToActivePlan(exercise: ExercisePrescription) {
        val activePlan = (workoutPlansState.value as? DataUiState.Success)?.data?.firstOrNull()
        if (activePlan == null) {
            saveCustomWorkoutPlan(
                title = "My Training Session",
                focusDay = exercise.name,
                daysPerWeek = 4,
                exercises = listOf(exercise)
            )
            return
        }
        val next = activePlan.parsedExercises() + exercise
        updateActivePlanExercises(activePlan, next)
        _toastMessage.value = "Added ${exercise.name} to ${activePlan.focusDay.ifBlank { activePlan.title }}"
    }

    fun swapExerciseInActivePlan(oldExerciseName: String, replacement: ExercisePrescription) {
        val activePlan = (workoutPlansState.value as? DataUiState.Success)?.data?.firstOrNull() ?: return
        val current = activePlan.parsedExercises()
        val idx = current.indexOfFirst { it.name.equals(oldExerciseName, ignoreCase = true) }
        val updated = if (idx >= 0) {
            current.toMutableList().apply { set(idx, replacement) }
        } else {
            current + replacement
        }
        updateActivePlanExercises(activePlan, updated)
        _toastMessage.value = "Swapped $oldExerciseName -> ${replacement.name}"
    }

    fun generateAiAutoPrDay(
        requestedLift: String? = null,
        cadenceWeeks: Int = 6,
        customDaysFromNow: Int? = null
    ) {
        val recentLogs = (workoutLogsState.value as? DataUiState.Success)?.data.orEmpty()
        val plan = buildBigThreePrDayPlan(
            requestedLift = requestedLift ?: "Barbell Bench Press",
            logs = recentLogs,
            profile = currentUserProfile,
            cadenceWeeks = cadenceWeeks,
            customDaysFromNow = customDaysFromNow
        )
        _prDayState.value = PrDayUiState.Ready(plan)
        if (currentUserProfile.prAlerts) {
            deviceBridge.postSmartAlert(
                title = "Big-3 PR Day Scheduled",
                body = "${plan.primaryLift} test set for ${plan.scheduledDateLabel} (Target: ${String.format(Locale.US, "%.1f", plan.targetNewPrKg)} kg)."
            )
        }
        _toastMessage.value = "${plan.primaryLift} PR Day added for ${plan.scheduledDateLabel}"
    }

    fun loadPrDayIntoWorkout(plan: AiPrDayPlan) {
        val exercises = mutableListOf<ExercisePrescription>()
        plan.warmups.forEach { w ->
            exercises.add(
                ExercisePrescription(
                    name = plan.primaryLift,
                    sets = 1,
                    reps = w.reps,
                    targetWeightKg = w.weightKg,
                    restSeconds = w.restSeconds,
                    progressionNote = "${w.label} (${w.percentLabel} warm-up)"
                )
            )
        }
        plan.attempts.forEach { a ->
            exercises.add(
                ExercisePrescription(
                    name = "${plan.primaryLift} (${a.tierLabel})",
                    sets = 1,
                    reps = 1,
                    targetWeightKg = a.targetWeightKg,
                    restSeconds = 180,
                    progressionNote = a.confidenceNote
                )
            )
        }
        saveCustomWorkoutPlan(
            title = "PR Day: ${plan.primaryLift}",
            focusDay = "${plan.headline} (${plan.scheduledDateLabel})",
            daysPerWeek = 4,
            exercises = exercises.ifEmpty {
                listOf(ExercisePrescription(plan.primaryLift, 3, 1, plan.targetNewPrKg, 180, plan.readinessRationale))
            }
        )
    }

    fun markExerciseFinished(exerciseName: String) {
        val key = normalizeExerciseKey(exerciseName)
        _workoutSession.update { it.copy(finishedExercises = it.finishedExercises + key) }
    }

    fun setExerciseRestSeconds(exerciseName: String, seconds: Int) {
        val key = normalizeExerciseKey(exerciseName)
        val clamped = seconds.coerceIn(30, 300)
        _exerciseRestPrefs.update { it + (key to clamped) }
        _toastMessage.value = "Default rest for $exerciseName set to ${clamped / 60}:${String.format(Locale.US, "%02d", clamped % 60)}"
    }

    // --- PRIVATE ON-DEVICE BODY VAULT & GEMINI VISION AI SCAN (1, 2, 3, 4) ---

    fun refreshVaultPhotos() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val loaded = vaultStore.loadVaultPhotos()
            _vaultPhotos.value = loaded
        }
    }

    fun importPrivateVaultPhoto(
        uri: Uri,
        weightKg: Double,
        note: String,
        autoScanWithAi: Boolean = true
    ) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                vaultStore.importPrivatePhoto(uri, weightKg, note)
                val updated = vaultStore.loadVaultPhotos()
                _vaultPhotos.value = updated
                _toastMessage.value = "Saved privately on your phone (never uploaded)"
                if (autoScanWithAi && updated.isNotEmpty()) {
                    val day1 = updated.first()
                    val latest = if (updated.size >= 2) updated.last() else null
                    runBodyScanInternal(day1, latest)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Vault import failed", e)
                _toastMessage.value = e.localizedMessage ?: "Could not save private photo"
            }
        }
    }

    fun deletePrivateVaultPhoto(photoId: String) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val remaining = vaultStore.deletePrivatePhoto(photoId)
            _vaultPhotos.value = remaining
            if (remaining.isEmpty()) _bodyScanState.value = BodyScanUiState.Idle
            _toastMessage.value = "Private photo permanently deleted from device"
        }
    }

    fun scanPrivateBodyPhotosWithAi(day1: PrivateVaultPhoto, latest: PrivateVaultPhoto?) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runBodyScanInternal(day1, latest)
        }
    }

    private suspend fun runBodyScanInternal(day1: PrivateVaultPhoto, latest: PrivateVaultPhoto?) {
        _bodyScanState.value = BodyScanUiState.Scanning
        val bmp1 = vaultStore.decodeVaultBitmapForAi(day1, 896)
        val bmp2 = latest?.let { vaultStore.decodeVaultBitmapForAi(it, 896) }
        try {
            if (bmp1 == null) {
                _bodyScanState.value = BodyScanUiState.Error("Private photo file could not be opened.")
                return
            }
            val deltaKg = if (latest != null) latest.weightKg - day1.weightKg else 0.0
            val result = aiService.analyzeBodyProgressPhotos(
                day1Bitmap = bmp1,
                latestBitmap = bmp2,
                day1Label = "Day ${day1.dayNumber} (${day1.dateLabel}, ${String.format(Locale.US, "%.1f", day1.weightKg)} kg)",
                latestLabel = latest?.let { "Day ${it.dayNumber} (${it.dateLabel}, ${String.format(Locale.US, "%.1f", it.weightKg)} kg)" },
                weightDeltaKg = deltaKg,
                goalPhase = GoalPhase.fromRaw(currentUserProfile.goalPhase)
            )
            _bodyScanState.value = BodyScanUiState.Ready(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Private AI body scan failed", e)
            _bodyScanState.value = BodyScanUiState.Error(e.localizedMessage ?: "AI scan timed out — tap to retry.")
        } finally {
            bmp1?.recycle()
            bmp2?.recycle()
        }
    }

    fun shareVaultTransformationToArena(
        day1: PrivateVaultPhoto,
        latest: PrivateVaultPhoto,
        onReady: (collageUri: String, title: String, caption: String) -> Unit
    ) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val uriStr = vaultStore.createDay1VsLatestCollage(
                    day1 = day1,
                    latest = latest,
                    athleteName = currentUserProfile.displayName
                )
                val delta = latest.weightKg - day1.weightKg
                val title = "Day ${day1.dayNumber} vs Day ${latest.dayNumber} Transformation"
                val caption = "From ${day1.dateLabel} (${String.format(Locale.US, "%.1f", day1.weightKg)} kg) to ${latest.dateLabel} (${String.format(Locale.US, "%.1f", latest.weightKg)} kg, ${String.format(Locale.US, "%+.1f", delta)} kg). Forged with IRON."
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    onReady(uriStr, title, caption)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Collage creation failed", e)
                _toastMessage.value = "Could not build transformation image"
            }
        }
    }

    // --- AI & CUSTOM WORKOUT BUILDER + ACTIVE SET TRACKER ---

    fun generateAiWorkoutSplit(
        splitType: String,
        daysPerWeek: Int,
        focusDay: String
    ) {
        viewModelScope.launch {
            _aiWorkoutState.value = AiTaskState.Loading("Forging $focusDay with IRON AI...")
            try {
                val recentLogs = (workoutLogsState.value as? DataUiState.Success)?.data.orEmpty()
                val generated = aiService.generateWorkoutSplit(
                    profile = currentUserProfile,
                    splitType = splitType,
                    daysPerWeek = daysPerWeek,
                    focusDay = focusDay,
                    recentLogs = recentLogs
                )
                val saveRes = repository.saveWorkoutPlan(
                    title = generated.title,
                    splitType = splitType,
                    daysPerWeek = daysPerWeek,
                    focusDay = generated.focusDay,
                    exercises = generated.exercises
                )
                if (saveRes.isSuccess) {
                    _aiWorkoutState.value = AiTaskState.Success("Generated ${generated.focusDay}")
                    _toastMessage.value = "AI Split saved to your training plan"
                } else {
                    _aiWorkoutState.value = AiTaskState.Error(
                        saveRes.exceptionOrNull()?.localizedMessage ?: "Failed to save workout plan"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI workout generation timed out", e)
                _aiWorkoutState.value = AiTaskState.Error("Workout generation timed out. Tap to retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI workout generation failed", e)
                _aiWorkoutState.value = AiTaskState.Error(
                    e.localizedMessage ?: "Unable to generate workout split right now."
                )
            }
        }
    }

    fun saveCustomWorkoutPlan(
        title: String,
        focusDay: String,
        daysPerWeek: Int,
        exercises: List<ExercisePrescription>
    ) {
        if (exercises.isEmpty()) {
            _toastMessage.value = "Add at least one exercise to save your workout."
            return
        }
        viewModelScope.launch {
            val res = repository.saveWorkoutPlan(
                title = title.trim().ifBlank { "My Custom Split" },
                splitType = "Custom Workout",
                daysPerWeek = daysPerWeek.coerceIn(1, 7),
                focusDay = focusDay.trim().ifBlank { title.trim().ifBlank { "Custom Session" } },
                exercises = exercises
            )
            _toastMessage.value = if (res.isSuccess) {
                "Custom workout saved and set active"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to save custom workout"
            }
        }
    }

    fun updateActivePlanExercises(
        plan: WorkoutPlan,
        reorderedExercises: List<ExercisePrescription>
    ) {
        if (reorderedExercises.isEmpty() || plan.id.isBlank()) return
        viewModelScope.launch {
            val res = repository.updateWorkoutPlanExercises(plan.id, reorderedExercises)
            _toastMessage.value = if (res.isSuccess) {
                "Exercise order saved to ${plan.focusDay.ifBlank { plan.title }}"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to save exercise order"
            }
        }
    }

    fun loadExerciseFormGuide(exerciseName: String) {
        val current = _formGuideState.value
        if (current is FormGuideState.Loaded && current.exerciseName.equals(exerciseName, ignoreCase = true)) {
            return
        }
        viewModelScope.launch {
            _formGuideState.value = FormGuideState.Loading
            try {
                val guide = aiService.generateExerciseFormGuide(exerciseName)
                _formGuideState.value = FormGuideState.Loaded(exerciseName, guide)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Form guide generation failed", e)
                _formGuideState.value = FormGuideState.Error(
                    e.localizedMessage ?: "Unable to fetch AI form guide right now."
                )
            }
        }
    }

    fun clearExerciseFormGuide() {
        _formGuideState.value = FormGuideState.Idle
    }

    fun logCompletedSet(
        exerciseName: String,
        weightKg: Double,
        reps: Int,
        setNumber: Int,
        totalSets: Int,
        restSeconds: Int,
        setType: String = SetTypeTag.NORMAL.name
    ) {
        viewModelScope.launch {
            val previousLogs = (workoutLogsState.value as? DataUiState.Success)?.data.orEmpty()
            val prType = evaluateSetPr(exerciseName, weightKg, reps, previousLogs)
            val result = repository.logCompletedSet(
                exerciseName = exerciseName,
                weightKg = weightKg,
                reps = reps,
                setNumber = setNumber,
                totalSets = totalSets,
                prType = prType,
                currentProfile = currentUserProfile,
                previousLogs = previousLogs,
                setType = setType
            )
            if (result.isSuccess) {
                deviceBridge.pulseHaptic(heavy = prType != PrType.NONE)
                if (prType != PrType.NONE) {
                    _prCelebration.value = PrMilestoneCelebration(
                        exerciseName = exerciseName,
                        weightKg = weightKg,
                        reps = reps,
                        prType = prType
                    )
                    if (currentUserProfile.prAlerts) {
                        deviceBridge.postSmartAlert(
                            title = "NEW PR MILESTONE!",
                            body = "$exerciseName: ${String.format(Locale.US, "%.1f", weightKg)} kg × $reps (+${prType.trophies} Monthly Trophies)"
                        )
                    }
                }
                val nextSetNum = (setNumber + 1).coerceAtMost(totalSets)
                startRestTimer(
                    seconds = restSeconds,
                    exerciseName = exerciseName,
                    setLabel = "Set $setNumber of $totalSets",
                    nextSetPreview = "Next: $exerciseName • Set $nextSetNum (${String.format(Locale.US, "%.1f", weightKg)} kg × $reps)"
                )
            } else {
                _toastMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to log set"
            }
        }
    }

    fun dismissPrCelebration() {
        _prCelebration.value = null
    }

    fun sharePrToArena(pr: PrMilestoneCelebration) {
        viewModelScope.launch {
            val res = repository.publishArenaPost(
                authorName = currentUserProfile.displayName,
                postType = "PR_MILESTONE",
                title = "${currentUserProfile.displayName} — New ${pr.exerciseName} PR",
                body = "Hit ${String.format(Locale.US, "%.1f", pr.weightKg)} kg × ${pr.reps} rep${if (pr.reps == 1) "" else "s"} (${pr.prType.label}) and earned +${pr.prType.trophies} Monthly Trophies.",
                exerciseName = pr.exerciseName,
                prWeightKg = pr.weightKg,
                prReps = pr.reps,
                trophiesAwarded = pr.prType.trophies
            )
            _prCelebration.value = null
            _toastMessage.value = if (res.isSuccess) "PR Trophy Card shared to IRON Arena" else "Failed to share PR"
        }
    }

    // --- PRECISION ROTARY REST TIMER (OPEN & LOCK SCREEN LIVE ACTIVITY) ---

    fun startRestTimer(
        seconds: Int = 90,
        exerciseName: String = "Bench Press",
        setLabel: String = "Set 1 of 4",
        nextSetPreview: String = "Next: 95.0 kg × 8 reps"
    ) {
        val safeSec = seconds.coerceIn(15, 300)
        _restTimer.value = RestTimerState(
            active = true,
            paused = false,
            totalSeconds = safeSec,
            remainingSeconds = safeSec,
            exerciseName = exerciseName,
            setLabel = setLabel,
            nextSetPreview = nextSetPreview,
            lockScreenPreview = false
        )
        runTimerTicker()
    }

    private fun runTimerTicker() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                val state = _restTimer.value
                if (!state.active) {
                    deviceBridge.clearLiveWorkoutNotification()
                    break
                }
                if (currentUserProfile.timerAlerts) {
                    deviceBridge.updateLiveWorkoutNotification(
                        exerciseLabel = "${state.exerciseName} • ${state.setLabel}",
                        remainingSeconds = state.remainingSeconds,
                        paused = state.paused
                    )
                }
                if (state.paused) {
                    delay(250L)
                    continue
                }
                if (state.remainingSeconds <= 0) {
                    deviceBridge.pulseHaptic(heavy = true)
                    deviceBridge.clearLiveWorkoutNotification()
                    if (currentUserProfile.timerAlerts) {
                        deviceBridge.postSmartAlert(
                            title = "Rest Complete — Time to Lift",
                            body = state.nextSetPreview
                        )
                    }
                    _restTimer.update { it.copy(active = false, remainingSeconds = 0) }
                    _toastMessage.value = "Rest complete! Next set ready."
                    break
                }
                delay(1000L)
                _restTimer.update { current ->
                    if (!current.paused && current.active) {
                        current.copy(remainingSeconds = (current.remainingSeconds - 1).coerceAtLeast(0))
                    } else current
                }
            }
        }
    }

    fun adjustRestTimer(deltaSeconds: Int) {
        deviceBridge.pulseHaptic(heavy = false)
        _restTimer.update { current ->
            val nextRemaining = (current.remainingSeconds + deltaSeconds).coerceIn(0, 600)
            val nextTotal = maxOf(current.totalSeconds, nextRemaining).coerceAtLeast(15)
            current.copy(remainingSeconds = nextRemaining, totalSeconds = nextTotal)
        }
    }

    fun togglePauseRestTimer() {
        deviceBridge.pulseHaptic(heavy = false)
        _restTimer.update { it.copy(paused = !it.paused) }
    }

    fun skipRestTimer() {
        deviceBridge.pulseHaptic(heavy = false)
        timerJob?.cancel()
        deviceBridge.clearLiveWorkoutNotification()
        _restTimer.update { it.copy(active = false, paused = false, lockScreenPreview = false) }
    }

    fun setLockScreenPreview(enabled: Boolean) {
        _restTimer.update { it.copy(lockScreenPreview = enabled) }
    }

    // --- AI NUTRITION, CUSTOM MEALS, DRINKS (WATER/MONSTER/MILK) & SUPPLEMENTS ---

    fun generateAiMealPlan() {
        viewModelScope.launch {
            _aiMealState.value = AiTaskState.Loading("Building allergy-safe daily macros...")
            try {
                val meals = aiService.generateAllergySafeMealPlan(currentUserProfile)
                val saveRes = repository.replaceDailyMeals(meals)
                if (saveRes.isSuccess) {
                    _aiMealState.value = AiTaskState.Success("Generated ${meals.size} allergy-safe meals")
                    _toastMessage.value = "Allergy-safe meal plan updated"
                } else {
                    _aiMealState.value = AiTaskState.Error(
                        saveRes.exceptionOrNull()?.localizedMessage ?: "Failed to save meal plan"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI meal plan generation timed out", e)
                _aiMealState.value = AiTaskState.Error("Meal generation timed out. Tap to retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI meal plan generation failed", e)
                _aiMealState.value = AiTaskState.Error(
                    e.localizedMessage ?: "Unable to generate meal plan right now."
                )
            }
        }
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
        markEatenNow: Boolean = false
    ) {
        viewModelScope.launch {
            val res = repository.addCustomMeal(
                mealSlot = mealSlot,
                title = title,
                description = description,
                calories = calories,
                proteinG = proteinG,
                carbsG = carbsG,
                fatsG = fatsG,
                waterMl = waterMl,
                ingredients = ingredients,
                eaten = markEatenNow
            )
            _toastMessage.value = if (res.isSuccess) {
                if (markEatenNow && waterMl > 0) "Logged $title (+${waterMl}ml hydration)" else "Added $title to your meal plan"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to save custom meal"
            }
        }
    }

    fun deleteMeal(mealId: String) {
        viewModelScope.launch {
            val res = repository.deleteMeal(mealId)
            if (res.isSuccess) _toastMessage.value = "Meal removed"
        }
    }

    fun swapMealWithAi(meal: MealItem) {
        viewModelScope.launch {
            _swappingMealId.value = meal.id
            try {
                val swapped = aiService.swapAllergySafeMeal(currentUserProfile, meal)
                val res = repository.updateMealAfterSwap(meal.id, swapped)
                if (res.isSuccess) {
                    _toastMessage.value = "Swapped to ${swapped.title} (identical macros)"
                } else {
                    _toastMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save swapped meal"
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI meal swap timed out", e)
                _toastMessage.value = "Meal swap timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI meal swap failed", e)
                _toastMessage.value = e.localizedMessage ?: "Failed to swap meal"
            } finally {
                _swappingMealId.value = null
            }
        }
    }

    fun toggleMealEaten(meal: MealItem) {
        viewModelScope.launch {
            val nextEaten = !meal.eaten
            val res = repository.toggleMealEaten(meal.id, nextEaten)
            if (res.isSuccess && nextEaten && meal.waterMl > 0 && !meal.mealSlot.equals("Drink", ignoreCase = true)) {
                _toastMessage.value = "Eaten • +${meal.waterMl}ml food water added to hydration"
            }
        }
    }

    fun addWater(deltaLiters: Double) {
        val next = (currentUserProfile.waterLiters + deltaLiters).coerceIn(0.0, 15.0)
        updateProfile { it.copy(waterLiters = next) }
    }

    fun logBeverage(
        name: String,
        volumeMl: Int,
        hydrationMl: Int,
        calories: Int,
        proteinG: Int,
        carbsG: Int,
        fatsG: Int,
        category: String
    ) {
        viewModelScope.launch {
            val timeLabel = SimpleDateFormat("h:mm a", Locale.US).format(Date())
            val drinkEntry = mapOf<String, Any>(
                "name" to name.take(50),
                "volumeMl" to volumeMl.coerceIn(10, 2000),
                "hydrationMl" to hydrationMl.coerceIn(0, 2000),
                "calories" to calories.coerceIn(0, 2000),
                "category" to category,
                "timeLabel" to timeLabel
            )
            val updatedDrinks = (listOf(drinkEntry) + currentUserProfile.loggedDrinks).take(25)
            val nextWater = (currentUserProfile.waterLiters + (hydrationMl / 1000.0)).coerceIn(0.0, 15.0)
            repository.saveUserProfile(
                currentUserProfile.copy(
                    waterLiters = nextWater,
                    loggedDrinks = updatedDrinks
                ),
                isNewProfile = false
            )
            // If beverage has calories/macros (e.g. Milk, Monster Energy, Protein Shake), also count in Daily Macros!
            if (calories > 0 || proteinG > 0 || carbsG > 0 || fatsG > 0) {
                repository.addCustomMeal(
                    mealSlot = "Drink",
                    title = "$name (${volumeMl}ml)",
                    description = "Beverage logged • +${hydrationMl}ml hydration",
                    calories = calories,
                    proteinG = proteinG,
                    carbsG = carbsG,
                    fatsG = fatsG,
                    waterMl = 0, // Already counted via profile.waterLiters so no double-counting
                    ingredients = listOf("$volumeMl ml $name"),
                    eaten = true
                )
            }
            _toastMessage.value = "Logged $name (+${hydrationMl}ml hydration" +
                if (calories > 0) " • ${calories} kcal)" else ")"
        }
    }

    fun toggleSupplement(name: String) {
        val current = currentUserProfile.supplementsChecked
        val updated = if (name in current) current - name else (current + name).take(20)
        updateProfile { it.copy(supplementsChecked = updated) }
    }

    fun addCustomSupplement(name: String) {
        val clean = name.trim().take(40)
        if (clean.isBlank()) return
        val existingCustom = currentUserProfile.customSupplements
        if (clean !in existingCustom) {
            updateProfile {
                it.copy(
                    customSupplements = (existingCustom + clean).take(15),
                    supplementsChecked = (it.supplementsChecked + clean).distinct().take(20)
                )
            }
            _toastMessage.value = "Added $clean to your daily stack"
        }
    }

    // --- PROGRESS TIMELINE ---

    fun addProgressCheckIn(weightKg: Double, photoUri: String?, note: String) {
        viewModelScope.launch {
            val todayLabel = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())
            val res = repository.addProgressEntry(
                dateLabel = todayLabel,
                weightKg = weightKg,
                photoUri = photoUri,
                note = note.ifBlank { null }
            )
            if (res.isSuccess) {
                updateProfile { it.copy(weightKg = weightKg) }
                _toastMessage.value = "Progress entry saved"
            } else {
                _toastMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to log progress"
            }
        }
    }

    // --- IRON ARENA SOCIAL, MEDIA (PHOTO & VIDEO), CLONING & CHAT ---

    fun publishWorkoutSplitToArena(plan: WorkoutPlan) {
        viewModelScope.launch {
            val exercises = plan.parsedExercises()
            val res = repository.publishArenaPost(
                authorName = currentUserProfile.displayName,
                postType = "WORKOUT_SPLIT",
                title = "${currentUserProfile.displayName}'s ${plan.title}",
                body = "${plan.splitType} • ${plan.daysPerWeek} days/wk • ${plan.focusDay}. Tap below to clone directly into your IRON plan.",
                splitTitle = plan.title,
                splitExercises = exercises
            )
            _toastMessage.value = if (res.isSuccess) "Split published to IRON Arena!" else "Failed to publish split"
        }
    }

    fun publishMediaOrUpdateToArena(
        title: String,
        body: String,
        mediaUri: String? = null,
        mediaType: String = "NONE",
        exerciseName: String? = null,
        liftDeltaKg: Double? = null
    ) {
        viewModelScope.launch {
            val postType = if (!mediaUri.isNullOrBlank()) "LIFT_MEDIA" else "PROGRESS_UPDATE"
            val res = repository.publishArenaPost(
                authorName = currentUserProfile.displayName,
                postType = postType,
                title = title,
                body = body,
                mediaUri = mediaUri,
                mediaType = mediaType,
                exerciseName = exerciseName,
                liftDeltaKg = liftDeltaKg
            )
            _toastMessage.value = if (res.isSuccess) "Posted to IRON Arena" else "Failed to post update"
        }
    }

    fun cloneSplitFromPost(post: ArenaPost) {
        viewModelScope.launch {
            val parsed = post.splitExercises.mapNotNull { map ->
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
            if (parsed.isEmpty()) {
                _toastMessage.value = "This post does not contain a structured split."
                return@launch
            }
            val res = repository.saveWorkoutPlan(
                title = post.splitTitle.ifBlank { post.title },
                splitType = "Cloned from Arena",
                daysPerWeek = 4,
                focusDay = post.splitTitle.ifBlank { post.title },
                exercises = parsed,
                sourceAuthorName = post.authorName
            )
            _toastMessage.value = if (res.isSuccess) {
                "Copied \"${post.splitTitle.ifBlank { post.title }}\" to My Plan!"
            } else {
                "Failed to copy split"
            }
        }
    }

    fun toggleLikePost(post: ArenaPost) {
        viewModelScope.launch {
            repository.toggleLikePost(post)
        }
    }

    fun recordPostShare(post: ArenaPost) {
        viewModelScope.launch {
            repository.incrementPostShare(post)
        }
    }

    fun openPostComments(postId: String?) {
        _selectedPostForComments.value = postId
    }

    fun addPostComment(postId: String, text: String) {
        viewModelScope.launch {
            val res = repository.addComment(postId, currentUserProfile.displayName, text)
            if (res.isFailure) {
                _toastMessage.value = "Failed to send comment"
            }
        }
    }

    fun toggleFollowAthlete(target: AthleteProfile, currentlyFollowing: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleFollow(target, currentlyFollowing)
            if (res.isSuccess) {
                _toastMessage.value = if (currentlyFollowing) "Unfollowed ${target.displayName}" else "Following ${target.displayName}"
            }
        }
    }

    fun selectChatChannel(channel: ChatChannel?) {
        _selectedChannel.value = channel
    }

    fun startDmWithAthlete(target: AthleteProfile) {
        viewModelScope.launch {
            val sortedIds = listOf(currentUserId, target.userId).sorted()
            val dmId = "dm_${sortedIds[0].take(16)}_${sortedIds[1].take(16)}"
            val res = repository.createOrOpenChannel(
                channelId = dmId,
                name = "${currentUserProfile.displayName} & ${target.displayName}",
                channelType = "DM",
                publicChannel = false,
                memberUids = sortedIds
            )
            if (res.isSuccess) {
                _selectedChannel.value = ChatChannel(
                    id = res.getOrThrow(),
                    name = target.displayName,
                    channelType = "DM",
                    publicChannel = false,
                    memberUids = sortedIds,
                    createdBy = currentUserId
                )
            }
        }
    }

    fun createCommunityGroupChat(groupName: String) {
        viewModelScope.launch {
            val clean = groupName.trim().take(60)
            if (clean.isBlank()) return@launch
            val id = "grp_${clean.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "_").take(24)}_${System.currentTimeMillis() % 10000}"
            val res = repository.createOrOpenChannel(
                channelId = id,
                name = clean,
                channelType = "COMMUNITY",
                publicChannel = true,
                memberUids = listOf(currentUserId)
            )
            if (res.isSuccess) {
                _toastMessage.value = "Created group chat \"$clean\""
            }
        }
    }

    fun sendChatMessage(text: String) {
        val channel = _selectedChannel.value ?: return
        viewModelScope.launch {
            val res = repository.sendMessage(channel, currentUserProfile.displayName, text)
            if (res.isFailure) {
                _toastMessage.value = "Failed to send message"
            }
        }
    }

    // --- WEARABLE & HARDWARE STEP SYNC ---

    fun syncHardwareSteps() {
        deviceBridge.readHardwareStepSensor { steps ->
            if (steps != null && steps >= 0) {
                updateProfile {
                    it.copy(
                        dailySteps = steps,
                        wearableSource = "Android Step Sensor (Live)"
                    )
                }
                _toastMessage.value = "Synced $steps live steps from device sensor"
            } else {
                _toastMessage.value = "No hardware step counter detected — use manual sync below"
            }
        }
    }

    fun saveManualHealthMetrics(steps: Int, sleepMinutes: Int, source: String) {
        updateProfile {
            it.copy(
                dailySteps = steps.coerceIn(0, 200000),
                sleepMinutes = sleepMinutes.coerceIn(0, 1440),
                wearableSource = source.take(60)
            )
        }
        _toastMessage.value = "Health telemetry updated"
    }

    fun sendTestPushNotification() {
        deviceBridge.postSmartAlert(
            title = "IRON Smart Alert",
            body = "Pre-workout fuel reminder: ${currentUserProfile.dailyCalories} kcal target active for ${GoalPhase.fromRaw(currentUserProfile.goalPhase).title}."
        )
        _toastMessage.value = "Smart alert sent to notification shade"
    }

    fun sendMissedWorkoutNotification(daysMissedOverride: Int? = null) {
        val logs = (workoutLogsState.value as? DataUiState.Success)?.data.orEmpty()
        val lastMs = logs.maxOfOrNull { (it.createdAt?.seconds ?: 0L) * 1000L } ?: 0L
        val computedDays = if (lastMs > 0L) {
            ((System.currentTimeMillis() - lastMs) / 86_400_000L).toInt().coerceAtLeast(2)
        } else 3
        val days = daysMissedOverride ?: computedDays
        deviceBridge.postMissedWorkoutAlert(daysMissed = days)
        _toastMessage.value = "Missed-workout check-in notification sent!"
    }

    fun sendHydrationReminderNotification() {
        deviceBridge.postHydrationAlert(
            currentLiters = currentUserProfile.waterLiters,
            targetLiters = 3.0
        )
        _toastMessage.value = "Drink Water notification sent!"
    }

    fun sendSampleArenaMessageNotification(
        sender: String = "Marcus Vance",
        channel: String = "#iron-general",
        preview: String = "Just hit 135 kg Bench PR! Dropped my Push split + dropset finisher in Arena — join our Iron Forge Crew!"
    ) {
        deviceBridge.postArenaMessageAlert(
            sender = sender,
            channel = channel,
            preview = preview
        )
        _toastMessage.value = "Arena message notification sent to your phone!"
    }

    private var coachingNudgeChecked = false

    fun checkSmartCoachingNudgesIfNeeded() {
        if (coachingNudgeChecked) return
        val profile = (profileState.value as? DataUiState.Success)?.data ?: return
        val logs = (workoutLogsState.value as? DataUiState.Success)?.data ?: return
        coachingNudgeChecked = true

        val onHoliday = isHolidayActive(profile)
        val isRestDay = isTodayScheduledRestDay(profile.restDaysOfWeek)
        val lastLogMs = logs.maxOfOrNull { (it.createdAt?.seconds ?: 0L) * 1000L } ?: 0L
        val daysSinceTrain = if (lastLogMs > 0L) ((System.currentTimeMillis() - lastLogMs) / 86_400_000L).toInt() else 0

        if (!onHoliday && !isRestDay && profile.trainingStartReminders && daysSinceTrain >= 2) {
            deviceBridge.postMissedWorkoutAlert(daysSinceTrain)
        }
        if (profile.hydrationReminders && profile.waterLiters < 1.5) {
            deviceBridge.postHydrationAlert(profile.waterLiters, 3.0)
        }
    }

    fun logQuickWatchSets(
        exerciseName: String,
        reps: Int,
        setsCount: Int,
        weightKg: Double = 60.0
    ) {
        viewModelScope.launch {
            val safeSets = setsCount.coerceIn(1, 10)
            val safeReps = reps.coerceIn(1, 50)
            val previousLogs = (workoutLogsState.value as? DataUiState.Success)?.data.orEmpty()
            for (s in 1..safeSets) {
                val prType = if (s == safeSets) evaluateSetPr(exerciseName, weightKg, safeReps, previousLogs) else PrType.NONE
                repository.logCompletedSet(
                    exerciseName = exerciseName,
                    weightKg = weightKg,
                    reps = safeReps,
                    setNumber = s,
                    totalSets = safeSets,
                    prType = prType,
                    currentProfile = currentUserProfile,
                    previousLogs = previousLogs,
                    setType = SetTypeTag.NORMAL.name
                )
            }
            deviceBridge.pulseHaptic(heavy = false)
            startRestTimer(
                seconds = 90,
                exerciseName = "$exerciseName (Watch)",
                setLabel = "$safeSets×$safeReps logged",
                nextSetPreview = "Synced from Watch Companion"
            )
            _toastMessage.value = "Watch logged $safeSets sets × $safeReps reps of $exerciseName!"
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        workoutStopwatchJob?.cancel()
        deviceBridge.clearLiveWorkoutNotification()
        super.onCleared()
    }
}
