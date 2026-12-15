package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutIronUser
import com.example.data.AthleteProfile
import com.example.data.IronAiService
import com.example.data.IronDeviceBridge
import com.example.data.IronRepository
import com.example.data.PrivateBodyVaultStore
import com.example.data.configureAppCheck
import com.example.data.normalizeExerciseKey
import com.example.ui.components.IronAnvilEmblem
import com.example.ui.components.IronIcon
import com.example.ui.components.IronIconType
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExerciseDetailWindowDialog
import com.example.ui.screens.HealthAndSettingsScreen
import com.example.ui.screens.IronArenaScreen
import com.example.ui.screens.IronAuthScreen
import com.example.ui.screens.IronOnboardingFlow
import com.example.ui.screens.NutritionAndProgressScreen
import com.example.ui.screens.PrMilestoneCelebrationDialog
import com.example.ui.screens.PrecisionRestTimerOverlay
import com.example.ui.screens.TrainingScreen
import com.example.ui.theme.IronTheme
import com.example.ui.theme.LocalIronColors
import com.example.viewmodel.DataUiState
import com.example.viewmodel.IronViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private data class IronNavDestination(
    val route: String,
    val label: String,
    val iconType: IronIconType
)

private val IRON_DESTINATIONS = listOf(
    IronNavDestination("home", "Home", IronIconType.HOME),
    IronNavDestination("train", "Train", IronIconType.TRAIN),
    IronNavDestination("fuel", "Fuel", IronIconType.FUEL),
    IronNavDestination("arena", "Arena", IronIconType.ARENA),
    IronNavDestination("settings", "Settings", IronIconType.SETTINGS)
)

private data class SelectedExerciseModal(
    val name: String,
    val weightKg: Double,
    val sets: Int,
    val reps: Int,
    val restSeconds: Int,
    val startInActiveLogMode: Boolean = false
)

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)

        // STEP 2: Enable Edge-to-Edge with crisp light monochrome system bars initially.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )

        setContent {
            IronAppRoot(
                onUpdateSystemBars = { isDark ->
                    if (isDark) {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                        )
                    } else {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
                            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun IronAppRoot(
    onUpdateSystemBars: (Boolean) -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var prefilledName by remember { mutableStateOf("") }
    var prefilledPhone by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        SideEffect { onUpdateSystemBars(false) }
        IronTheme(darkTheme = false) {
            IronAuthScreen(
                onAuthSuccess = { name, phone ->
                    prefilledName = name
                    prefilledPhone = phone
                    currentUser = Firebase.auth.currentUser
                }
            )
        }
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            IronAuthenticatedShell(
                currentUserId = uid,
                initialDisplayName = prefilledName.ifBlank { currentUser?.displayName.orEmpty() },
                initialPhone = prefilledPhone,
                onUpdateSystemBars = onUpdateSystemBars
            )
        }
    }
}

@Composable
private fun IronAuthenticatedShell(
    currentUserId: String,
    initialDisplayName: String,
    initialPhone: String,
    onUpdateSystemBars: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val vaultStore = remember(context) { PrivateBodyVaultStore(context.applicationContext) }

    val viewModel: IronViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                IronViewModel(
                    currentUserId = currentUserId,
                    repository = IronRepository(context.applicationContext),
                    aiService = IronAiService(),
                    deviceBridge = IronDeviceBridge(context.applicationContext),
                    vaultStore = vaultStore
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val plansState by viewModel.workoutPlansState.collectAsStateWithLifecycle()
    val logsState by viewModel.workoutLogsState.collectAsStateWithLifecycle()
    val mealsState by viewModel.mealsState.collectAsStateWithLifecycle()
    val progressState by viewModel.progressEntriesState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val followingState by viewModel.followingState.collectAsStateWithLifecycle()
    val archivesState by viewModel.trophyArchivesState.collectAsStateWithLifecycle()
    val arenaPostsState by viewModel.arenaPostsState.collectAsStateWithLifecycle()
    val communityChannelsState by viewModel.communityChannelsState.collectAsStateWithLifecycle()
    val dmChannelsState by viewModel.dmChannelsState.collectAsStateWithLifecycle()
    val selectedPostForComments by viewModel.selectedPostForComments.collectAsStateWithLifecycle()
    val activeCommentsState by viewModel.activePostCommentsState.collectAsStateWithLifecycle()
    val selectedChannel by viewModel.selectedChannel.collectAsStateWithLifecycle()
    val activeMessagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()

    val aiWorkoutState by viewModel.aiWorkoutState.collectAsStateWithLifecycle()
    val aiMealState by viewModel.aiMealState.collectAsStateWithLifecycle()
    val formGuideState by viewModel.formGuideState.collectAsStateWithLifecycle()
    val swappingMealId by viewModel.swappingMealId.collectAsStateWithLifecycle()
    val restTimer by viewModel.restTimer.collectAsStateWithLifecycle()
    val workoutSession by viewModel.workoutSession.collectAsStateWithLifecycle()
    val exerciseRestPrefs by viewModel.exerciseRestPrefs.collectAsStateWithLifecycle()
    val vaultPhotos by viewModel.vaultPhotos.collectAsStateWithLifecycle()
    val bodyScanState by viewModel.bodyScanState.collectAsStateWithLifecycle()
    val prCelebration by viewModel.prCelebration.collectAsStateWithLifecycle()
    val monthlyRank by viewModel.currentMonthlyRank.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val isDarkMode = (profileState as? DataUiState.Success)?.data?.darkMode == true

    SideEffect {
        onUpdateSystemBars(isDarkMode)
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var settingsSubTab by remember { mutableIntStateOf(0) }
    var showTimerModal by remember { mutableStateOf(false) }
    var activeExerciseModal by remember { mutableStateOf<SelectedExerciseModal?>(null) }
    var arenaPostPrefill by remember { mutableStateOf<Pair<String, Double>?>(null) }
    var arenaTransformationPrefill by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var arenaProfileToOpen by remember { mutableStateOf<AthleteProfile?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    LaunchedEffect(restTimer.active) {
        if (restTimer.active) {
            showTimerModal = true
        }
    }

    IronTheme(darkTheme = isDarkMode) {
        val colors = LocalIronColors.current

        when (val pState = profileState) {
            is DataUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IronAnvilEmblem(size = 56.dp)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "IRON",
                            style = MaterialTheme.typography.headlineMedium,
                            letterSpacing = 5.sp,
                            color = colors.primaryText
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = colors.primaryText,
                            strokeWidth = 2.dp
                        )
                    }
                }
            }

            is DataUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IronAnvilEmblem(size = 52.dp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Unable to load IRON profile", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(pState.message, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                    }
                }
            }

            is DataUiState.Success -> {
                val profile = pState.data
                if (profile == null || !profile.onboardingCompleted) {
                    IronOnboardingFlow(
                        initialDisplayName = initialDisplayName,
                        initialPhone = initialPhone,
                        onFinishOnboarding = { name, phone, day, month, year, gender, weightKg, heightCm, wUnit, hUnit, activity, allergies, phase ->
                            viewModel.completeOnboarding(
                                displayName = name,
                                phone = phone,
                                dobDay = day,
                                dobMonth = month,
                                dobYear = year,
                                gender = gender,
                                weightKg = weightKg,
                                heightCm = heightCm,
                                weightUnit = wUnit,
                                heightUnit = hUnit,
                                activityLevel = activity,
                                allergies = allergies,
                                goalPhase = phase
                            )
                        }
                    )
                } else {
                    val plans = (plansState as? DataUiState.Success)?.data.orEmpty()
                    val logs = (logsState as? DataUiState.Success)?.data.orEmpty()
                    val meals = (mealsState as? DataUiState.Success)?.data.orEmpty()
                    val progress = (progressState as? DataUiState.Success)?.data.orEmpty()
                    val leaderboard = (leaderboardState as? DataUiState.Success)?.data.orEmpty()
                    val following = (followingState as? DataUiState.Success)?.data.orEmpty()
                    val archives = (archivesState as? DataUiState.Success)?.data.orEmpty()
                    val arenaPosts = (arenaPostsState as? DataUiState.Success)?.data.orEmpty()
                    val communityChannels = (communityChannelsState as? DataUiState.Success)?.data.orEmpty()
                    val dmChannels = (dmChannelsState as? DataUiState.Success)?.data.orEmpty()
                    val activeComments = (activeCommentsState as? DataUiState.Success)?.data.orEmpty()
                    val activeMessages = (activeMessagesState as? DataUiState.Success)?.data.orEmpty()

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useNavRail = maxWidth >= 700.dp

                        Scaffold(
                            containerColor = colors.background,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                            bottomBar = {
                                if (!useNavRail) {
                                    Column {
                                        HorizontalDivider(color = colors.border, thickness = 1.dp)
                                        NavigationBar(
                                            containerColor = colors.surface,
                                            tonalElevation = 0.dp,
                                            windowInsets = WindowInsets.navigationBars
                                        ) {
                                            IRON_DESTINATIONS.forEachIndexed { idx, dest ->
                                                val selected = selectedTab == idx
                                                NavigationBarItem(
                                                    selected = selected,
                                                    onClick = { selectedTab = idx },
                                                    icon = {
                                                        IronIcon(
                                                            type = dest.iconType,
                                                            contentDescription = dest.label,
                                                            size = 21.dp,
                                                            tint = if (selected) colors.primaryText else colors.secondaryText,
                                                            filled = selected
                                                        )
                                                    },
                                                    label = {
                                                        Text(
                                                            text = dest.label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                        )
                                                    },
                                                    colors = NavigationBarItemDefaults.colors(
                                                        selectedIconColor = colors.primaryText,
                                                        selectedTextColor = colors.primaryText,
                                                        indicatorColor = colors.surfaceSubtle,
                                                        unselectedIconColor = colors.secondaryText,
                                                        unselectedTextColor = colors.secondaryText
                                                    ),
                                                    modifier = Modifier.testTag("nav_tab_${dest.route}")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                if (useNavRail) {
                                    NavigationRail(
                                        containerColor = colors.surfaceElevated,
                                        modifier = Modifier.fillMaxHeight()
                                    ) {
                                        Spacer(modifier = Modifier.height(16.dp))
                                        IronAnvilEmblem(size = 30.dp)
                                        Spacer(modifier = Modifier.height(24.dp))
                                        IRON_DESTINATIONS.forEachIndexed { idx, dest ->
                                            val selected = selectedTab == idx
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { selectedTab = idx },
                                                icon = {
                                                    IronIcon(
                                                        type = dest.iconType,
                                                        contentDescription = dest.label,
                                                        size = 21.dp,
                                                        tint = if (selected) colors.primaryText else colors.secondaryText,
                                                        filled = selected
                                                    )
                                                },
                                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                                colors = NavigationRailItemDefaults.colors(
                                                    selectedIconColor = colors.primaryText,
                                                    selectedTextColor = colors.primaryText,
                                                    indicatorColor = colors.surfaceSubtle,
                                                    unselectedIconColor = colors.secondaryText,
                                                    unselectedTextColor = colors.secondaryText
                                                )
                                            )
                                        }
                                    }
                                }

                                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                    when (selectedTab) {
                                        0 -> DashboardScreen(
                                            profile = profile,
                                            plans = plans,
                                            recentLogs = logs,
                                            meals = meals,
                                            progressEntries = progress,
                                            monthlyRank = monthlyRank,
                                            onToggleDarkMode = { enabled -> viewModel.toggleDarkMode(enabled) },
                                            onToggleRestDay = { isoDay -> viewModel.toggleRestDayOfWeek(isoDay) },
                                            onSetHolidayMode = { enabled, days -> viewModel.setHolidayMode(enabled, days) },
                                            onLogBeverage = { name, vol, hyd, kcal, p, c, f, cat ->
                                                viewModel.logBeverage(name, vol, hyd, kcal, p, c, f, cat)
                                            },
                                            onToggleSupplement = { supp -> viewModel.toggleSupplement(supp) },
                                            onAddCustomSupplement = { supp -> viewModel.addCustomSupplement(supp) },
                                            onOpenExerciseDetail = { name, w, sets, reps, restSec ->
                                                viewModel.clearExerciseFormGuide()
                                                val prefRest = exerciseRestPrefs[normalizeExerciseKey(name)] ?: restSec
                                                activeExerciseModal = SelectedExerciseModal(
                                                    name = name,
                                                    weightKg = w,
                                                    sets = sets,
                                                    reps = reps,
                                                    restSeconds = prefRest,
                                                    startInActiveLogMode = false
                                                )
                                            },
                                            onOpenMyProfile = {
                                                val me = (leaderboard.firstOrNull { it.userId == currentUserId }
                                                    ?: AthleteProfile(
                                                        id = currentUserId,
                                                        userId = currentUserId,
                                                        displayName = profile.displayName,
                                                        handle = profile.handle,
                                                        bio = profile.bio,
                                                        bannerUri = profile.bannerUri,
                                                        avatarUri = profile.avatarUri,
                                                        goalPhase = profile.goalPhase,
                                                        monthlyTrophies = profile.monthlyTrophies,
                                                        lifetimeTrophies = profile.lifetimeTrophies,
                                                        totalLiftUpgradeKg = profile.totalLiftUpgradeKg,
                                                        bestUpgradeExercise = profile.bestUpgradeExercise,
                                                        bestUpgradeDeltaKg = profile.bestUpgradeDeltaKg,
                                                        bestUpgradePercent = profile.bestUpgradePercent,
                                                        exerciseUpgrades = profile.exerciseUpgrades,
                                                        streakDays = profile.streakDays,
                                                        followingCount = following.size
                                                    )).copy(
                                                        displayName = profile.displayName,
                                                        handle = profile.handle,
                                                        bio = profile.bio,
                                                        bannerUri = profile.bannerUri,
                                                        avatarUri = profile.avatarUri,
                                                        pinnedBadges = profile.pinnedBadges
                                                    )
                                                arenaProfileToOpen = me
                                                selectedTab = 3
                                            },
                                            onNavigateToTrain = { selectedTab = 1 },
                                            onNavigateToNutrition = { selectedTab = 2 },
                                            onNavigateToArena = { selectedTab = 3 },
                                            onNavigateToSettings = {
                                                settingsSubTab = 0
                                                selectedTab = 4
                                            },
                                            onOpenQuickTimer = {
                                                if (!restTimer.active) {
                                                    viewModel.startRestTimer(
                                                        seconds = 90,
                                                        exerciseName = plans.firstOrNull()?.parsedExercises()?.firstOrNull()?.name ?: "Barbell Bench Press",
                                                        setLabel = "Set 1 of 4",
                                                        nextSetPreview = "Next: Ready to lift"
                                                    )
                                                }
                                                showTimerModal = true
                                            }
                                        )

                                        1 -> TrainingScreen(
                                            plans = plans,
                                            logs = logs,
                                            unitSystem = profile.unitSystem,
                                            aiState = aiWorkoutState,
                                            restTimer = restTimer,
                                            workoutSession = workoutSession,
                                            exerciseRestPrefs = exerciseRestPrefs,
                                            onStartWorkoutSession = { planTitle ->
                                                viewModel.startWorkoutSession(planTitle)
                                            },
                                            onFinishWorkoutSession = {
                                                viewModel.finishWorkoutSession()
                                            },
                                            onGenerateSplit = { split, days, focus ->
                                                viewModel.generateAiWorkoutSplit(split, days, focus)
                                            },
                                            onSaveCustomWorkout = { title, focus, days, exList ->
                                                viewModel.saveCustomWorkoutPlan(title, focus, days, exList)
                                            },
                                            onSavePlanExerciseOrder = { plan, reordered ->
                                                viewModel.updateActivePlanExercises(plan, reordered)
                                            },
                                            onLogSet = { name, weight, reps, setNum, totalSets, restSec ->
                                                viewModel.logCompletedSet(name, weight, reps, setNum, totalSets, restSec)
                                            },
                                            onPublishSplit = { plan -> viewModel.publishWorkoutSplitToArena(plan) },
                                            onOpenExerciseDetail = { name, w, sets, reps, restSec, startActive ->
                                                viewModel.clearExerciseFormGuide()
                                                val prefRest = exerciseRestPrefs[normalizeExerciseKey(name)] ?: restSec
                                                activeExerciseModal = SelectedExerciseModal(
                                                    name = name,
                                                    weightKg = w,
                                                    sets = sets,
                                                    reps = reps,
                                                    restSeconds = prefRest,
                                                    startInActiveLogMode = startActive
                                                )
                                            },
                                            onOpenTimer = {
                                                if (!restTimer.active) {
                                                    viewModel.startRestTimer(
                                                        seconds = 90,
                                                        exerciseName = plans.firstOrNull()?.parsedExercises()?.firstOrNull()?.name ?: "Barbell Bench Press",
                                                        setLabel = "Set 1 of 4",
                                                        nextSetPreview = "Next: Working Set"
                                                    )
                                                }
                                                showTimerModal = true
                                            }
                                        )

                                        2 -> NutritionAndProgressScreen(
                                            profile = profile,
                                            meals = meals,
                                            progressEntries = progress,
                                            vaultStore = vaultStore,
                                            vaultPhotos = vaultPhotos,
                                            bodyScanState = bodyScanState,
                                            aiMealState = aiMealState,
                                            swappingMealId = swappingMealId,
                                            onGenerateMeals = { viewModel.generateAiMealPlan() },
                                            onAddCustomMeal = { slot, title, desc, kcal, p, c, f, waterMl, ing, eaten ->
                                                viewModel.addCustomMeal(slot, title, desc, kcal, p, c, f, waterMl, ing, eaten)
                                            },
                                            onDeleteMeal = { mealId -> viewModel.deleteMeal(mealId) },
                                            onSwapMeal = { meal -> viewModel.swapMealWithAi(meal) },
                                            onToggleMealEaten = { meal -> viewModel.toggleMealEaten(meal) },
                                            onAdjustWater = { delta -> viewModel.addWater(delta) },
                                            onLogBeverage = { name, vol, hyd, kcal, p, c, f, cat ->
                                                viewModel.logBeverage(name, vol, hyd, kcal, p, c, f, cat)
                                            },
                                            onToggleSupplement = { supp -> viewModel.toggleSupplement(supp) },
                                            onAddCustomSupplement = { supp -> viewModel.addCustomSupplement(supp) },
                                            onAddProgressEntry = { w, uri, note -> viewModel.addProgressCheckIn(w, uri, note) },
                                            onImportVaultPhoto = { uri, weightKg, note ->
                                                viewModel.importPrivateVaultPhoto(uri, weightKg, note)
                                            },
                                            onDeleteVaultPhoto = { photoId ->
                                                viewModel.deletePrivateVaultPhoto(photoId)
                                            },
                                            onScanVaultWithAi = { day1, latest ->
                                                viewModel.scanPrivateBodyPhotosWithAi(day1, latest)
                                            },
                                            onShareVaultTransformation = { day1, latest ->
                                                viewModel.shareVaultTransformationToArena(day1, latest) { uriStr, title, caption ->
                                                    arenaTransformationPrefill = Triple(uriStr, title, caption)
                                                    selectedTab = 3
                                                }
                                            }
                                        )

                                        3 -> IronArenaScreen(
                                            currentUserId = currentUserId,
                                            profile = profile,
                                            workoutLogs = logs,
                                            posts = arenaPosts,
                                            leaderboard = leaderboard,
                                            following = following,
                                            archives = archives,
                                            communityChannels = communityChannels,
                                            dmChannels = dmChannels,
                                            selectedPostForComments = selectedPostForComments,
                                            activeComments = activeComments,
                                            selectedChannel = selectedChannel,
                                            activeMessages = activeMessages,
                                            externalPostExercisePrefill = arenaPostPrefill,
                                            onConsumeExternalPostPrefill = { arenaPostPrefill = null },
                                            externalTransformationPrefill = arenaTransformationPrefill,
                                            onConsumeExternalTransformationPrefill = { arenaTransformationPrefill = null },
                                            externalProfileToOpen = arenaProfileToOpen,
                                            onConsumeExternalProfile = { arenaProfileToOpen = null },
                                            onTogglePinnedBadge = { badgeId -> viewModel.togglePinnedBadge(badgeId) },
                                            onToggleLike = { post -> viewModel.toggleLikePost(post) },
                                            onSharePost = { post -> viewModel.recordPostShare(post) },
                                            onOpenComments = { postId -> viewModel.openPostComments(postId) },
                                            onAddComment = { postId, text -> viewModel.addPostComment(postId, text) },
                                            onCloneSplit = { post -> viewModel.cloneSplitFromPost(post) },
                                            onPublishMediaOrUpdate = { title, body, uri, mediaType, exName, deltaKg ->
                                                viewModel.publishMediaOrUpdateToArena(title, body, uri, mediaType, exName, deltaKg)
                                            },
                                            onToggleFollow = { athlete, isFollowing -> viewModel.toggleFollowAthlete(athlete, isFollowing) },
                                            onUpdateIdentity = { name, handle, bio, bannerUri, avatarUri ->
                                                viewModel.updateAthleteIdentity(name, handle, bio, bannerUri, avatarUri)
                                            },
                                            onToggleRestDay = { isoDay -> viewModel.toggleRestDayOfWeek(isoDay) },
                                            onSetHolidayMode = { enabled, days -> viewModel.setHolidayMode(enabled, days) },
                                            onOpenExerciseDetail = { exName ->
                                                viewModel.clearExerciseFormGuide()
                                                val prefRest = exerciseRestPrefs[normalizeExerciseKey(exName)] ?: 90
                                                activeExerciseModal = SelectedExerciseModal(
                                                    name = exName,
                                                    weightKg = 80.0,
                                                    sets = 4,
                                                    reps = 8,
                                                    restSeconds = prefRest,
                                                    startInActiveLogMode = false
                                                )
                                            },
                                            onSelectChannel = { channel -> viewModel.selectChatChannel(channel) },
                                            onStartDm = { athlete -> viewModel.startDmWithAthlete(athlete) },
                                            onCreateGroupChat = { name -> viewModel.createCommunityGroupChat(name) },
                                            onSendMessage = { text -> viewModel.sendChatMessage(text) }
                                        )

                                        else -> HealthAndSettingsScreen(
                                            profile = profile,
                                            monthlyRank = monthlyRank,
                                            vaultStore = vaultStore,
                                            initialSubTab = settingsSubTab,
                                            onToggleDarkMode = { enabled -> viewModel.toggleDarkMode(enabled) },
                                            onUpdateUnitSystem = { unitSys -> viewModel.updateUnitSystem(unitSys) },
                                            onToggleRestDay = { isoDay -> viewModel.toggleRestDayOfWeek(isoDay) },
                                            onSetHolidayMode = { enabled, days -> viewModel.setHolidayMode(enabled, days) },
                                            onOpenEditProfile = {
                                                val me = (leaderboard.firstOrNull { it.userId == currentUserId }
                                                    ?: AthleteProfile(
                                                        id = currentUserId,
                                                        userId = currentUserId,
                                                        displayName = profile.displayName,
                                                        handle = profile.handle,
                                                        bio = profile.bio,
                                                        bannerUri = profile.bannerUri,
                                                        avatarUri = profile.avatarUri,
                                                        goalPhase = profile.goalPhase,
                                                        monthlyTrophies = profile.monthlyTrophies,
                                                        lifetimeTrophies = profile.lifetimeTrophies,
                                                        totalLiftUpgradeKg = profile.totalLiftUpgradeKg,
                                                        bestUpgradeExercise = profile.bestUpgradeExercise,
                                                        bestUpgradeDeltaKg = profile.bestUpgradeDeltaKg,
                                                        bestUpgradePercent = profile.bestUpgradePercent,
                                                        exerciseUpgrades = profile.exerciseUpgrades,
                                                        streakDays = profile.streakDays,
                                                        followingCount = following.size
                                                    )).copy(
                                                        displayName = profile.displayName,
                                                        handle = profile.handle,
                                                        bio = profile.bio,
                                                        bannerUri = profile.bannerUri,
                                                        avatarUri = profile.avatarUri,
                                                        pinnedBadges = profile.pinnedBadges
                                                    )
                                                arenaProfileToOpen = me
                                                selectedTab = 3
                                            },
                                            onToggleTwoFactor = { enabled -> viewModel.toggleTwoFactor(enabled) },
                                            onSyncHardwareSteps = { viewModel.syncHardwareSteps() },
                                            onSaveManualHealth = { steps, sleepMins, src ->
                                                viewModel.saveManualHealthMetrics(steps, sleepMins, src)
                                            },
                                            onUpdateProfile = { transform -> viewModel.updateProfile(transform) },
                                            onSendTestAlert = { viewModel.sendTestPushNotification() },
                                            onSignOut = {
                                                signOutIronUser(credentialManager, scope)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // 3-Stage Exercise Modal (Screen 10C Progress & Ranks before starting; Screen 10B Set & Weight Log when workout active!)
                        activeExerciseModal?.let { modal ->
                            ExerciseDetailWindowDialog(
                                exerciseName = modal.name,
                                initialWeightKg = modal.weightKg,
                                targetSets = modal.sets,
                                targetReps = modal.reps,
                                initialRestSeconds = modal.restSeconds,
                                startInActiveLogMode = modal.startInActiveLogMode,
                                unitSystem = profile.unitSystem,
                                workoutSession = workoutSession,
                                restTimer = restTimer,
                                currentUserId = currentUserId,
                                allLogs = logs,
                                leaderboard = leaderboard,
                                formGuideState = formGuideState,
                                onRequestFormGuide = { name -> viewModel.loadExerciseFormGuide(name) },
                                onSetDefaultRest = { exName, sec ->
                                    viewModel.setExerciseRestSeconds(exName, sec)
                                },
                                onStartWorkoutSession = {
                                    viewModel.startWorkoutSession(
                                        plans.firstOrNull()?.title ?: "Active Workout"
                                    )
                                },
                                onFinishExercise = { exName ->
                                    viewModel.markExerciseFinished(exName)
                                },
                                onAdjustRestTimer = { delta ->
                                    viewModel.adjustRestTimer(delta)
                                },
                                onLogSet = { name, w, reps, setNum, totalSets, restSec ->
                                    viewModel.logCompletedSet(name, w, reps, setNum, totalSets, restSec)
                                },
                                onOpenAthleteProfile = { athlete ->
                                    arenaProfileToOpen = athlete
                                    selectedTab = 3
                                },
                                onShareLiftMedia = { exName, deltaKg ->
                                    activeExerciseModal = null
                                    arenaPostPrefill = exName to deltaKg
                                    selectedTab = 3
                                },
                                onDismiss = { activeExerciseModal = null }
                            )
                        }

                        // Full-screen Precision Rotary Rest Timer + Lock Screen Live Activity Overlay
                        if (showTimerModal && restTimer.active) {
                            PrecisionRestTimerOverlay(
                                state = restTimer,
                                onAdjustSeconds = { delta -> viewModel.adjustRestTimer(delta) },
                                onTogglePause = { viewModel.togglePauseRestTimer() },
                                onSkip = {
                                    viewModel.skipRestTimer()
                                    showTimerModal = false
                                },
                                onToggleLockScreenPreview = { enabled -> viewModel.setLockScreenPreview(enabled) },
                                onClose = { showTimerModal = false }
                            )
                        }

                        // Dramatic Metallic Gold PR Milestone Celebration Overlay
                        if (prCelebration != null) {
                            PrMilestoneCelebrationDialog(
                                celebration = prCelebration!!,
                                onShareToArena = { viewModel.sharePrToArena(prCelebration!!) },
                                onDismiss = { viewModel.dismissPrCelebration() }
                            )
                        }
                    }
                }
            }
        }
    }
}
