package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import com.example.R
import com.example.data.ActivityLevelOption
import com.example.data.EmailTemplatePreview
import com.example.data.GenderOption
import com.example.data.GoalPhase
import com.example.data.IronEmailTemplates
import com.example.data.MealItem
import com.example.data.PrivateBodyVaultStore
import com.example.data.ProgressEntry
import com.example.data.UNIT_EU_METRIC
import com.example.data.UNIT_US_IMPERIAL
import com.example.data.UserProfile
import com.example.data.WorkoutLog
import com.example.data.WorkoutPlan
import com.example.data.calculateDailyTargets
import com.example.data.formatHeight
import com.example.data.formatRemainingFreeze
import com.example.data.formatWeight
import com.example.data.isHolidayActive
import com.example.data.weekdayShortLabel
import com.example.ui.components.IronAnvilEmblem
import com.example.ui.components.IronBadge
import com.example.ui.components.IronCard
import com.example.ui.components.IronIcon
import com.example.ui.components.IronIconType
import com.example.ui.components.IronPrimaryButton
import com.example.ui.components.IronSecondaryButton
import com.example.ui.components.IronSegmentedControl
import com.example.ui.components.StreakProtectionDialog
import com.example.ui.theme.IronGold
import com.example.ui.theme.IronMonoFont
import com.example.ui.theme.IronWhite
import com.example.ui.theme.LocalIronColors
import com.example.ui.theme.MuscleHeatHighOrange
import com.example.viewmodel.RestTimerState
import java.util.Locale

@Composable
fun HealthAndSettingsScreen(
    profile: UserProfile,
    monthlyRank: Int,
    vaultStore: PrivateBodyVaultStore,
    initialSubTab: Int = 0, // 0 = Profile (Screen 22), 1 = Settings, 2 = Wearables
    plans: List<WorkoutPlan> = emptyList(),
    logs: List<WorkoutLog> = emptyList(),
    meals: List<MealItem> = emptyList(),
    progressEntries: List<ProgressEntry> = emptyList(),
    databaseEmails: List<String> = emptyList(),
    isCloudGoogleLinked: Boolean = true,
    onLinkGoogleCloudSync: () -> Unit = {},
    onTogglePinBadge: (String) -> Unit = {},
    onOpenCalendarHistory: () -> Unit = {},
    onOpenPrMilestones: () -> Unit = {},
    onLaunchPinnedSplit: () -> Unit = {},
    onToggleDarkMode: (Boolean) -> Unit,
    onUpdateUnitSystem: (String) -> Unit,
    onToggleRestDay: (Int) -> Unit,
    onSetHolidayMode: (Boolean, Int) -> Unit,
    onOpenEditProfile: () -> Unit,
    onToggleTwoFactor: (Boolean) -> Unit,
    onSyncHardwareSteps: () -> Unit,
    onSaveManualHealth: (steps: Int, sleepMinutes: Int, source: String) -> Unit,
    onUpdateProfile: ((UserProfile) -> UserProfile) -> Unit,
    onSendTestAlert: () -> Unit,
    onSendMissedWorkoutAlert: () -> Unit = onSendTestAlert,
    onSendHydrationAlert: () -> Unit = onSendTestAlert,
    onSendArenaAlert: () -> Unit = onSendTestAlert,
    restTimer: RestTimerState = RestTimerState(),
    onAdjustRestTimer: (Int) -> Unit = {},
    onWatchLogSets: (exerciseName: String, reps: Int, setsCount: Int) -> Unit = { _, _, _ -> },
    onSignOut: () -> Unit,
    onClose: (() -> Unit)? = null
) {
    if (onClose != null) {
        BackHandler(onBack = onClose)
    }
    val colors = LocalIronColors.current
    val context = LocalContext.current
    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    var showManageVaultPinDialog by remember { mutableStateOf(false) }
    var showStreakDialog by remember { mutableStateOf(false) }
    var hasVaultPinState by remember { mutableStateOf(vaultStore.hasVaultPin()) }
    var stepsInput by remember(profile.dailySteps) { mutableStateOf(profile.dailySteps.toString()) }
    var sleepHoursInput by remember(profile.sleepMinutes) {
        mutableStateOf(String.format(Locale.US, "%.1f", profile.sleepMinutes / 60.0))
    }
    var selectedSource by remember(profile.wearableSource) { mutableStateOf(profile.wearableSource) }
    var bioInput by remember(profile.bio) { mutableStateOf(profile.bio) }
    var previewEmailTemplate by remember { mutableStateOf<EmailTemplatePreview?>(null) }

    val activityRecognitionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onSyncHardwareSteps()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onSendTestAlert()
    }

    val emailTemplates = remember(profile, monthlyRank) {
        IronEmailTemplates.buildAll(profile, monthlyRank)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .then(if (onClose != null) Modifier.windowInsetsPadding(WindowInsets.safeDrawing) else Modifier),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .testTag("utility_hub_screen"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onClose != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .clickable(onClick = onClose)
                                .testTag("utility_hub_back_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IronIcon(IronIconType.BACK, "Back", size = 16.dp, tint = colors.primaryText)
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Back",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primaryText
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (subTab) {
                                0 -> "Athlete Profile"
                                1 -> "Security & Studio"
                                else -> "Wearables & Health"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.primaryText
                        )
                        Text(
                            text = when (subTab) {
                                0 -> "Weight trend, 6 Trophies vs. 25 Badges & pinned split"
                                1 -> "Settings, 2FA, Vault auto-lock, Resend news & support"
                                else -> "Step sensor telemetry, sleep recovery & fatigue alerts"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                }
            }

            item {
                IronSegmentedControl(
                    options = listOf("Profile", "Settings", "Wearables"),
                    selectedIndex = subTab,
                    onSelect = { subTab = it }
                )
            }

            if (subTab == 0) {
                // --- SUB-TAB 0: DEDICATED ATHLETE PROFILE (SCREEN 22) ---
                item {
                    ProfileOverviewSection(
                        profile = profile,
                        monthlyRank = monthlyRank,
                        plans = plans,
                        logs = logs,
                        meals = meals,
                        progressEntries = progressEntries,
                        onOpenEditProfile = onOpenEditProfile,
                        onOpenStreakDialog = { showStreakDialog = true },
                        onOpenCalendarHistory = onOpenCalendarHistory,
                        onOpenPrMilestones = onOpenPrMilestones,
                        onTogglePinBadge = onTogglePinBadge,
                        onLaunchPinnedSplit = onLaunchPinnedSplit
                    )
                }
            } else if (subTab == 1) {
                // --- SUB-TAB 1: SETTINGS, SECURITY, RESEND NEWS & SUPPORT ---
                item {
                    IronCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IronIcon(
                                type = if (profile.darkMode) IronIconType.MOON else IronIconType.SUN,
                                contentDescription = "Appearance theme",
                                size = 20.dp,
                                tint = colors.primaryText
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Appearance", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        SettingsSwitchRow(
                            title = "Dark Mode",
                            subtitle = "Switch IRON between deep obsidian dark and stark editorial white",
                            checked = profile.darkMode,
                            testTag = "settings_dark_mode_switch",
                            onCheckedChange = { onToggleDarkMode(it) }
                        )
                        HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 10.dp))
                        val uiPrefs = remember(context) {
                            context.applicationContext.getSharedPreferences("iron_ui_prefs", android.content.Context.MODE_PRIVATE)
                        }
                        var askToSaveOrder by remember(uiPrefs) {
                            mutableStateOf(!uiPrefs.getBoolean("skip_reorder_save_prompt", false))
                        }
                        SettingsSwitchRow(
                            title = "Ask to Save Exercise Order",
                            subtitle = "Prompt to save or reset when you reorder exercises during a workout",
                            checked = askToSaveOrder,
                            testTag = "settings_ask_reorder_switch",
                            onCheckedChange = { shouldAsk ->
                                askToSaveOrder = shouldAsk
                                uiPrefs.edit().putBoolean("skip_reorder_save_prompt", !shouldAsk).apply()
                            }
                        )
                    }
                }

                // Measurement Units (European Metric vs American Imperial)
                item {
                    val isUs = profile.unitSystem == UNIT_US_IMPERIAL
                    IronCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IronIcon(IronIconType.HEIGHT_RULER, "Measurement Units", size = 19.dp, tint = colors.primaryText)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Measurement Units", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Body: ${formatWeight(profile.weightKg, profile.unitSystem)} • ${formatHeight(profile.heightCm, profile.unitSystem)}",
                            fontFamily = IronMonoFont,
                            fontSize = 12.sp,
                            color = colors.secondaryText
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        IronSegmentedControl(
                            options = listOf("Europe (kg, cm, L)", "American (lbs, ft, oz)"),
                            selectedIndex = if (isUs) 1 else 0,
                            onSelect = { idx ->
                                onUpdateUnitSystem(if (idx == 1) UNIT_US_IMPERIAL else UNIT_EU_METRIC)
                            }
                        )
                    }
                }

                // Workout Streak Shield (Rest Days, Holiday Timeout & 16h Freeze)
                item {
                    val freezeRemaining = formatRemainingFreeze(profile.streakFreezeUntilMs)
                    val holidayActive = isHolidayActive(profile)
                    IronCard(
                        onClick = { showStreakDialog = true },
                        modifier = Modifier.testTag("settings_streak_shield_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                IronIcon(
                                    type = IronIconType.STREAK_FLAME,
                                    contentDescription = "Streak Shield",
                                    size = 20.dp,
                                    tint = MuscleHeatHighOrange,
                                    filled = true
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "${profile.streakDays}-Day Streak Shield",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.primaryText
                                    )
                                    Text(
                                        text = when {
                                            freezeRemaining != null -> "16h Freeze active ($freezeRemaining left)"
                                            holidayActive -> "Holiday Timeout active — streak paused"
                                            else -> "Rest days: ${profile.restDaysOfWeek.joinToString(", ") { weekdayShortLabel(it) }}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.secondaryText
                                    )
                                }
                            }
                            IronBadge(text = "Configure")
                        }
                    }
                }

                // Enhanced Security & Privacy Center (2FA, Auto-Lock Vault, Cloud Sync, Activity Log, Data Export)
                item {
                    SecurityAndPrivacyCenterCard(
                        profile = profile,
                        vaultStore = vaultStore,
                        hasVaultPinState = hasVaultPinState,
                        isCloudGoogleLinked = isCloudGoogleLinked,
                        onLinkGoogleCloudSync = onLinkGoogleCloudSync,
                        onToggleTwoFactor = onToggleTwoFactor,
                        onOpenManageVaultPin = { showManageVaultPinDialog = true }
                    )
                }

                // Profile, Bio & Privacy
                item {
                    IronCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IronIcon(IronIconType.SHIELD, "Privacy", size = 19.dp, tint = colors.primaryText)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Profile & Privacy", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${profile.displayName}" + if (profile.handle.isNotBlank()) " • @${profile.handle}" else "",
                            fontFamily = IronMonoFont,
                            fontSize = 12.sp,
                            color = colors.secondaryText
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        IronPrimaryButton(
                            text = "Edit Name, @Handle, Banner & Photo",
                            onClick = onOpenEditProfile,
                            testTag = "settings_edit_profile_button"
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = bioInput,
                            onValueChange = { bioInput = it.take(120) },
                            label = { Text("Athlete Bio (Shown on TikTok Profile)") },
                            singleLine = true,
                            colors = ironTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        IronSecondaryButton(
                            text = "Save Bio",
                            onClick = { onUpdateProfile { it.copy(bio = bioInput.trim()) } }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        SettingsSwitchRow(
                            title = "Public Arena Profile",
                            subtitle = "Allow athletes to follow you and see your lift upgrades",
                            checked = profile.publicProfile,
                            onCheckedChange = { enabled -> onUpdateProfile { it.copy(publicProfile = enabled) } }
                        )
                        HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 8.dp))
                        SettingsSwitchRow(
                            title = "Hide Weight Stats",
                            subtitle = "Keep body weight hidden from public Arena profiles",
                            checked = profile.hideWeightStats,
                            onCheckedChange = { enabled -> onUpdateProfile { it.copy(hideWeightStats = enabled) } }
                        )
                    }
                }

                // Goal Phase Quick Switcher
                item {
                    IronCard {
                        Text("Active Goal Phase", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                        Text(
                            text = "Switching phase auto-recalculates your daily calorie and macro targets.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            GoalPhase.entries.forEach { phase ->
                                val selected = profile.goalPhase == phase.name
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) colors.buttonBg else colors.surfaceElevated,
                                    border = BorderStroke(1.dp, if (selected) colors.buttonBg else colors.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val targets = calculateDailyTargets(
                                                weightKg = profile.weightKg,
                                                heightCm = profile.heightCm,
                                                birthYear = profile.dobYear,
                                                gender = GenderOption.fromRaw(profile.gender),
                                                activityLevel = ActivityLevelOption.fromRaw(profile.activityLevel),
                                                goalPhase = phase
                                            )
                                            onUpdateProfile {
                                                it.copy(
                                                    goalPhase = phase.name,
                                                    dailyCalories = targets.calories,
                                                    proteinTargetG = targets.proteinG,
                                                    carbsTargetG = targets.carbsG,
                                                    fatsTargetG = targets.fatsG
                                                )
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = phase.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (selected) colors.buttonFg else colors.primaryText
                                        )
                                        Text(
                                            text = phase.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (selected) colors.buttonFg.copy(alpha = 0.78f) else colors.secondaryText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Smart Push Notification Preferences
                item {
                    IronCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IronIcon(IronIconType.BELL, "Notifications", size = 19.dp, tint = colors.primaryText)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Smart Push Notifications", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        SettingsSwitchRow(
                            title = "Meal, Pre-Workout & Hydration",
                            subtitle = "Macro timing and hydration check-in reminders",
                            checked = profile.mealReminders,
                            onCheckedChange = { en -> onUpdateProfile { it.copy(mealReminders = en, hydrationReminders = en) } }
                        )
                        HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 8.dp))
                        SettingsSwitchRow(
                            title = "Training Start & Rest Timer Alerts",
                            subtitle = "Lock-screen live countdown and rest-complete buzz",
                            checked = profile.timerAlerts,
                            onCheckedChange = { en -> onUpdateProfile { it.copy(timerAlerts = en, trainingStartReminders = en) } }
                        )
                        HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 8.dp))
                        SettingsSwitchRow(
                            title = "PR Milestones & Arena Social",
                            subtitle = "New PR trophies, likes, comments, and followers",
                            checked = profile.prAlerts,
                            onCheckedChange = { en -> onUpdateProfile { it.copy(prAlerts = en, socialAlerts = en) } }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        val runWithNotifPerm: (() -> Unit) -> Unit = { action ->
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                action()
                            }
                        }
                        Text(
                            text = "Instant Coaching & Alert Notifications",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.secondaryText
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IronSecondaryButton(
                                text = "Missed Gym Nudge",
                                onClick = { runWithNotifPerm(onSendMissedWorkoutAlert) },
                                modifier = Modifier.weight(1f),
                                testTag = "send_missed_workout_notif_button"
                            )
                            IronSecondaryButton(
                                text = "Drink Water Alert",
                                onClick = { runWithNotifPerm(onSendHydrationAlert) },
                                modifier = Modifier.weight(1f),
                                testTag = "send_hydration_notif_button"
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IronSecondaryButton(
                                text = "Arena Message Alert",
                                onClick = { runWithNotifPerm(onSendArenaAlert) },
                                modifier = Modifier.weight(1f),
                                testTag = "send_arena_notif_button"
                            )
                            IronPrimaryButton(
                                text = "Fuel Reminder",
                                onClick = { runWithNotifPerm(onSendTestAlert) },
                                modifier = Modifier.weight(1f),
                                testTag = "send_fuel_notif_button"
                            )
                        }
                    }
                }

                // Automated Editorial Email Templates
                item {
                    IronCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IronIcon(IronIconType.EMAIL, "Email templates", size = 19.dp, tint = colors.primaryText)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Automated Email Digests", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Preview IRON's minimalist black-and-white automated email templates.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        emailTemplates.forEach { tpl ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceElevated,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable { previewEmailTemplate = tpl }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tpl.category, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                                        Text(tpl.subject, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText, maxLines = 1)
                                    }
                                    IronBadge(text = "Preview")
                                }
                            }
                        }
                    }
                }

                // Resend App News Broadcast Studio (Broadcasts "What's New" to all database emails)
                item {
                    AppNewsBroadcastStudioCard(
                        profile = profile,
                        vaultStore = vaultStore,
                        databaseEmails = databaseEmails
                    )
                }

                // Help & Support via Resend Email
                item {
                    ResendSupportCard(
                        profile = profile,
                        vaultStore = vaultStore
                    )
                }

                // Sign Out
                item {
                    IronSecondaryButton(
                        text = "Sign Out of IRON",
                        onClick = onSignOut,
                        testTag = "settings_sign_out_button"
                    )
                }
            } else {
                // --- SUB-TAB 2: WEARABLES & HEALTH TELEMETRY ---
                item {
                    IronCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IronIcon(IronIconType.WATCH, "Wearable Sync", size = 22.dp, tint = colors.primaryText)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Wearable & Device Sync", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                                    Text(
                                        text = "Source: ${profile.wearableSource}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.secondaryText
                                    )
                                }
                            }
                            IronBadge(text = "Active")
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.surfaceElevated,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    IronIcon(IronIconType.STEPS, "Steps", size = 18.dp, tint = colors.primaryText)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = String.format(Locale.US, "%,d", profile.dailySteps),
                                        fontFamily = IronMonoFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp,
                                        color = colors.primaryText
                                    )
                                    Text("Daily Steps", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (profile.sleepMinutes < 390) colors.fatigueBg else colors.surfaceElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (profile.sleepMinutes < 390) colors.fatigueBorder else colors.border
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    IronIcon(
                                        type = IronIconType.SLEEP,
                                        contentDescription = "Sleep",
                                        size = 18.dp,
                                        tint = if (profile.sleepMinutes < 390) colors.fatigueAmber else colors.primaryText
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "${profile.sleepMinutes / 60}h ${profile.sleepMinutes % 60}m",
                                        fontFamily = IronMonoFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp,
                                        color = if (profile.sleepMinutes < 390) colors.fatigueAmber else colors.primaryText
                                    )
                                    Text("Last Night Sleep", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        IronPrimaryButton(
                            text = "Sync Live Device Step Sensor",
                            testTag = "sync_hardware_steps_button",
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    activityRecognitionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                                } else {
                                    onSyncHardwareSteps()
                                }
                            }
                        )
                    }
                }

                // Interactive Smartwatch & Smart Band Companion Sync
                item {
                    WatchAndBandCompanionCard(
                        profile = profile,
                        meals = meals,
                        plans = plans,
                        restTimer = restTimer,
                        onAdjustRestTimer = onAdjustRestTimer,
                        onWatchLogSets = onWatchLogSets
                    )
                }

                // Connected Wearable Platforms
                item {
                    IronCard {
                        Text("Connected Platforms", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                        Spacer(modifier = Modifier.height(10.dp))
                        listOf(
                            "Google Health Connect",
                            "Wear OS / Pixel Watch",
                            "Apple Watch (iOS Companion)",
                            "Garmin / Fitbit Bridge"
                        ).forEach { platform ->
                            val active = selectedSource == platform
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) colors.surfaceElevated else colors.surface,
                                border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) colors.primaryText else colors.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable { selectedSource = platform }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(platform, style = MaterialTheme.typography.bodyMedium, color = colors.primaryText)
                                    IronBadge(text = if (active) "Selected" else "Select")
                                }
                            }
                        }
                    }
                }

                // Manual Steps & Sleep Logger
                item {
                    IronCard {
                        Text("Update Steps & Sleep Recovery", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = stepsInput,
                                onValueChange = { stepsInput = it.filter(Char::isDigit).take(6) },
                                label = { Text("Steps") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = ironTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = sleepHoursInput,
                                onValueChange = { sleepHoursInput = it.filter { c -> c.isDigit() || c == '.' }.take(4) },
                                label = { Text("Sleep (hrs)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = ironTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        IronPrimaryButton(
                            text = "Save Health Telemetry",
                            testTag = "save_health_telemetry_button",
                            onClick = {
                                val steps = stepsInput.toIntOrNull() ?: profile.dailySteps
                                val hrs = (sleepHoursInput.toDoubleOrNull() ?: 7.5).coerceIn(0.0, 24.0)
                                onSaveManualHealth(steps, (hrs * 60).toInt(), selectedSource)
                            }
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    // Editorial Email Template Preview Modal (IRON Gym Header Banner on TOP of EVERY Email!)
    previewEmailTemplate?.let { tpl ->
        AlertDialog(
            onDismissRequest = { previewEmailTemplate = null },
            containerColor = colors.surface,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_iron_email_header_banner),
                        contentDescription = "IRON Email Header Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(124.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                    )
                    Text(tpl.subject, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tpl.headline, style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                    tpl.bodyParagraphs.forEach { p ->
                        Text(p, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                    }
                    Surface(
                        color = colors.surfaceElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            tpl.statHighlights.forEach { (k, v) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(k, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                                    Text(
                                        text = v,
                                        fontFamily = IronMonoFont,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (k.contains("Rank") || k.contains("Upgrade")) IronGold else colors.primaryText
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { previewEmailTemplate = null }) {
                    Text("Done", color = colors.primaryText, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showManageVaultPinDialog) {
        var newPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showManageVaultPinDialog = false },
            containerColor = colors.surface,
            title = {
                Text(
                    text = if (hasVaultPinState) "Update IRON Vault PIN" else "Set IRON Vault PIN",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.primaryText
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Protects your private on-device body progress photos alongside Face Scan & Phone PIN.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = {
                            newPin = it.filter(Char::isDigit).take(6)
                            pinError = null
                        },
                        label = { Text("New Vault PIN (4–6 digits)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        colors = ironTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = {
                            confirmPin = it.filter(Char::isDigit).take(6)
                            pinError = null
                        },
                        label = { Text("Confirm Vault PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        colors = ironTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!pinError.isNullOrBlank()) {
                        Text(pinError!!, style = MaterialTheme.typography.bodySmall, color = colors.allergyRed)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when {
                            newPin.length < 4 -> pinError = "PIN must be at least 4 digits."
                            newPin != confirmPin -> pinError = "PINs do not match."
                            else -> {
                                vaultStore.setVaultPin(newPin)
                                hasVaultPinState = true
                                newPin = ""
                                confirmPin = ""
                                showManageVaultPinDialog = false
                            }
                        }
                    }
                ) {
                    Text("Save PIN", color = colors.primaryText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row {
                    if (hasVaultPinState) {
                        TextButton(
                            onClick = {
                                vaultStore.clearVaultPin()
                                hasVaultPinState = false
                                showManageVaultPinDialog = false
                            }
                        ) {
                            Text("Remove", color = colors.allergyRed)
                        }
                    }
                    TextButton(onClick = { showManageVaultPinDialog = false }) {
                        Text("Cancel", color = colors.secondaryText)
                    }
                }
            }
        )
    }

    if (showStreakDialog) {
        StreakProtectionDialog(
            profile = profile,
            workoutLogs = logs,
            onToggleRestDay = onToggleRestDay,
            onSetHolidayMode = onSetHolidayMode,
            onOpenCalendarHistory = onOpenCalendarHistory,
            onDismiss = { showStreakDialog = false }
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String = ""
) {
    val colors = LocalIronColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.buttonFg,
                checkedTrackColor = colors.buttonBg,
                uncheckedThumbColor = colors.surface,
                uncheckedTrackColor = colors.border
            )
        )
    }
}

/**
 * Interactive Smartwatch & Smart Band Companion Sync:
 * - Toggle Round Watch vs Smart Band form factor
 * - Face 0: Daily Calories & Macros Wheel
 * - Face 1: Daily Steps Ring (optional toggle: user decides whether to show Steps on watch)
 * - Face 2: Live Rest Timer (during training, with +15s & Skip)
 * - Face 3: Rep + Set Wrist Logger (Slide Up/Down vertical drag OR Tap −/+ buttons + OK button)
 */
@Composable
private fun WatchAndBandCompanionCard(
    profile: UserProfile,
    meals: List<MealItem>,
    plans: List<WorkoutPlan>,
    restTimer: RestTimerState,
    onAdjustRestTimer: (Int) -> Unit,
    onWatchLogSets: (exerciseName: String, reps: Int, setsCount: Int) -> Unit
) {
    val colors = LocalIronColors.current
    var isSmartBand by remember { mutableStateOf(false) }
    var showStepsOnWatch by remember { mutableStateOf(true) }
    var useSlidePicker by remember { mutableStateOf(true) } // Slide up/down vs Tap −/+ for watch ergonomics
    var watchFaceIndex by remember { mutableIntStateOf(0) } // 0 = Fuel Wheel, 1 = Steps, 2 = Rest, 3 = Reps+Sets
    var watchSets by remember { mutableIntStateOf(3) }
    var watchReps by remember { mutableIntStateOf(8) }
    var watchLogConfirm by remember { mutableStateOf<String?>(null) }

    // Ensure valid face if user turns off Steps
    val activeFace = if (!showStepsOnWatch && watchFaceIndex == 1) 0 else watchFaceIndex

    val eatenKcal = remember(meals) { meals.filter { it.eaten }.sumOf { it.calories } }
    val eatenP = remember(meals) { meals.filter { it.eaten }.sumOf { it.proteinG } }
    val eatenC = remember(meals) { meals.filter { it.eaten }.sumOf { it.carbsG } }
    val eatenF = remember(meals) { meals.filter { it.eaten }.sumOf { it.fatsG } }
    val activeLiftName = remember(plans) {
        plans.firstOrNull()?.parsedExercises()?.firstOrNull()?.name ?: "Barbell Bench Press"
    }

    IronCard(modifier = Modifier.testTag("watch_band_companion_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Watch & Smart Band Sync", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                Text(
                    text = "Live companion dial for calories/macros wheel, optional steps, rest countdown & wrist set logger.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
            }
            IronBadge(text = if (isSmartBand) "Band" else "Watch")
        }

        Spacer(Modifier.height(12.dp))

        // Form Factor Toggle: Round Watch vs Smart Band
        IronSegmentedControl(
            options = listOf("Round Watch", "Smart Band"),
            selectedIndex = if (isSmartBand) 1 else 0,
            onSelect = { isSmartBand = it == 1 }
        )

        Spacer(Modifier.height(14.dp))

        // Monochrome Hardware Watch / Band Frame Preview
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val bezelShape = if (isSmartBand) RoundedCornerShape(42.dp) else CircleShape
            val bezelWidth = if (isSmartBand) 176.dp else 238.dp
            val bezelHeight = if (isSmartBand) 268.dp else 238.dp

            Box(
                modifier = Modifier
                    .width(bezelWidth)
                    .height(bezelHeight)
                    .clip(bezelShape)
                    .background(Color(0xFF0B0B0D))
                    .border(4.dp, Color(0xFF3A3A40), bezelShape)
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                when (activeFace) {
                    0 -> {
                        // FACE 0: CALORIES & MACROS WHEEL
                        val calFrac = if (profile.dailyCalories > 0) (eatenKcal.toFloat() / profile.dailyCalories.toFloat()).coerceIn(0f, 1f) else 0f
                        val pFrac = if (profile.proteinTargetG > 0) (eatenP.toFloat() / profile.proteinTargetG.toFloat()).coerceIn(0f, 1f) else 0f
                        val cFrac = if (profile.carbsTargetG > 0) (eatenC.toFloat() / profile.carbsTargetG.toFloat()).coerceIn(0f, 1f) else 0f
                        val fFrac = if (profile.fatsTargetG > 0) (eatenF.toFloat() / profile.fatsTargetG.toFloat()).coerceIn(0f, 1f) else 0f

                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                                val strokeOuter = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                                val strokeInner = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                                val minDim = size.minDimension
                                val outerOffset = Offset((size.width - minDim) / 2f, (size.height - minDim) / 2f)
                                val outerSize = Size(minDim, minDim)

                                // Outer calorie track + active white arc
                                drawArc(
                                    color = Color(0xFF26262B),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = outerOffset,
                                    size = outerSize,
                                    style = strokeOuter
                                )
                                drawArc(
                                    color = IronWhite,
                                    startAngle = -90f,
                                    sweepAngle = (360f * calFrac).coerceAtLeast(12f),
                                    useCenter = false,
                                    topLeft = outerOffset,
                                    size = outerSize,
                                    style = strokeOuter
                                )

                                // Inner 3-segment macro wheel (P / C / F in crisp monochrome greys)
                                val inset = 13.dp.toPx()
                                val innerDim = (minDim - inset * 2).coerceAtLeast(24f)
                                val innerOffset = Offset((size.width - innerDim) / 2f, (size.height - innerDim) / 2f)
                                val innerSize = Size(innerDim, innerDim)

                                drawArc(Color(0xFF232328), -90f, 110f, false, innerOffset, innerSize, style = strokeInner)
                                drawArc(Color(0xFFD4D4D8), -90f, (110f * pFrac).coerceAtLeast(10f), false, innerOffset, innerSize, style = strokeInner)

                                drawArc(Color(0xFF232328), 30f, 110f, false, innerOffset, innerSize, style = strokeInner)
                                drawArc(Color(0xFFA1A1AA), 30f, (110f * cFrac).coerceAtLeast(10f), false, innerOffset, innerSize, style = strokeInner)

                                drawArc(Color(0xFF232328), 150f, 110f, false, innerOffset, innerSize, style = strokeInner)
                                drawArc(Color(0xFF71717A), 150f, (110f * fFrac).coerceAtLeast(10f), false, innerOffset, innerSize, style = strokeInner)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("FUEL", fontFamily = IronMonoFont, fontSize = 9.sp, letterSpacing = 1.5.sp, color = Color(0xFFA1A1AA))
                                Text(
                                    text = "$eatenKcal",
                                    fontFamily = IronMonoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    color = IronWhite
                                )
                                Text(
                                    text = "/ ${profile.dailyCalories} kcal",
                                    fontFamily = IronMonoFont,
                                    fontSize = 10.sp,
                                    color = Color(0xFF9CA3AF)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "P${eatenP} · C${eatenC} · F${eatenF}",
                                    fontFamily = IronMonoFont,
                                    fontSize = 9.sp,
                                    color = Color(0xFFD4D4D8)
                                )
                            }
                        }
                    }

                    1 -> {
                        // FACE 1: OPTIONAL STEPS RING
                        val stepGoal = 10_000f
                        val stepFrac = (profile.dailySteps / stepGoal).coerceIn(0f, 1f)
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                                val minDim = size.minDimension
                                val offset = Offset((size.width - minDim) / 2f, (size.height - minDim) / 2f)
                                val ringSize = Size(minDim, minDim)
                                val st = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                                drawArc(Color(0xFF26262B), -90f, 360f, false, offset, ringSize, style = st)
                                drawArc(IronWhite, -90f, (360f * stepFrac).coerceAtLeast(14f), false, offset, ringSize, style = st)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                IronIcon(IronIconType.STEPS, "Watch steps", size = 18.dp, tint = IronWhite)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = String.format(Locale.US, "%,d", profile.dailySteps),
                                    fontFamily = IronMonoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    color = IronWhite
                                )
                                Text(
                                    text = "of 10,000 steps",
                                    fontFamily = IronMonoFont,
                                    fontSize = 10.sp,
                                    color = Color(0xFFA1A1AA)
                                )
                            }
                        }
                    }

                    2 -> {
                        // FACE 2: LIVE REST TIMER ON WRIST
                        val sec = if (restTimer.active) restTimer.remainingSeconds else 90
                        val total = if (restTimer.active && restTimer.totalSeconds > 0) restTimer.totalSeconds else 90
                        val frac = (sec.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                        val fmt = String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60)

                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                                val minDim = size.minDimension
                                val offset = Offset((size.width - minDim) / 2f, (size.height - minDim) / 2f)
                                val ringSize = Size(minDim, minDim)
                                val st = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                                drawArc(Color(0xFF26262B), -90f, 360f, false, offset, ringSize, style = st)
                                drawArc(IronWhite, -90f, 360f * frac, false, offset, ringSize, style = st)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (restTimer.active) "RESTING" else "REST READY",
                                    fontFamily = IronMonoFont,
                                    fontSize = 9.sp,
                                    letterSpacing = 1.4.sp,
                                    color = Color(0xFFA1A1AA)
                                )
                                Text(
                                    text = fmt,
                                    fontFamily = IronMonoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 28.sp,
                                    color = IronWhite
                                )
                                Spacer(Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xFF232328),
                                    modifier = Modifier.clickable { onAdjustRestTimer(15) }
                                ) {
                                    Text(
                                        text = "+15s",
                                        fontFamily = IronMonoFont,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = IronWhite,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        // FACE 3: WRIST REP + SET LOGGER (SLIDE UP/DOWN OR TAP BUTTONS + OK)
                        Column(
                            modifier = Modifier.fillMaxSize().padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = activeLiftName.take(18),
                                fontFamily = IronMonoFont,
                                fontSize = 10.sp,
                                color = Color(0xFFA1A1AA),
                                maxLines = 1
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // SETS DIAL
                                WatchNumberWheel(
                                    label = "SETS",
                                    value = watchSets,
                                    useSlideGesture = useSlidePicker,
                                    onDelta = { d -> watchSets = (watchSets + d).coerceIn(1, 10) }
                                )
                                Text("×", fontFamily = IronMonoFont, fontSize = 16.sp, color = Color(0xFF71717A))
                                // REPS DIAL
                                WatchNumberWheel(
                                    label = "REPS",
                                    value = watchReps,
                                    useSlideGesture = useSlidePicker,
                                    onDelta = { d -> watchReps = (watchReps + d).coerceIn(1, 50) }
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = IronWhite,
                                modifier = Modifier
                                    .clickable {
                                        onWatchLogSets(activeLiftName, watchReps, watchSets)
                                        watchLogConfirm = "Logged $watchSets×$watchReps"
                                    }
                                    .testTag("watch_log_ok_button")
                            ) {
                                Text(
                                    text = "OK",
                                    fontFamily = IronMonoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Color(0xFF0B0B0D),
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!watchLogConfirm.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "✓ $watchLogConfirm synced to IRON workout log",
                fontFamily = IronMonoFont,
                fontSize = 11.sp,
                color = colors.primaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(12.dp))

        // Watch Screen Switcher Pills
        val faceOptions = buildList {
            add(0 to "Fuel Wheel")
            if (showStepsOnWatch) add(1 to "Steps")
            add(2 to "Rest")
            add(3 to "Reps+Sets")
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            faceOptions.forEach { (idx, label) ->
                val sel = activeFace == idx
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (sel) colors.buttonBg else colors.surfaceElevated,
                    border = BorderStroke(1.dp, if (sel) colors.buttonBg else colors.border),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { watchFaceIndex = idx }
                        .testTag("watch_face_tab_$idx")
                ) {
                    Text(
                        text = label,
                        fontFamily = IronMonoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (sel) colors.buttonFg else colors.primaryText,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = colors.border)
        Spacer(Modifier.height(10.dp))

        SettingsSwitchRow(
            title = "Show Steps Ring on Watch",
            subtitle = "Optional — turn off if you only want calories, macros & lifting",
            checked = showStepsOnWatch,
            onCheckedChange = { showStepsOnWatch = it },
            testTag = "watch_show_steps_switch"
        )
        Spacer(Modifier.height(8.dp))
        SettingsSwitchRow(
            title = "Slide Up/Down for Reps & Sets",
            subtitle = if (useSlidePicker) "Drag vertically on numbers then tap OK" else "Tap − / + buttons (no swiping) then tap OK",
            checked = useSlidePicker,
            onCheckedChange = { useSlidePicker = it },
            testTag = "watch_slide_picker_switch"
        )
    }
}

@Composable
private fun WatchNumberWheel(
    label: String,
    value: Int,
    useSlideGesture: Boolean,
    onDelta: (Int) -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF18181C))
            .border(1.dp, Color(0xFF32323A), RoundedCornerShape(12.dp))
            .then(
                if (useSlideGesture) {
                    Modifier.pointerInput(Unit) {
                        var accum = 0f
                        detectVerticalDragGestures(
                            onDragEnd = { accum = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                accum += dragAmount
                                if (accum <= -24f) {
                                    onDelta(1)
                                    accum = 0f
                                } else if (accum >= 24f) {
                                    onDelta(-1)
                                    accum = 0f
                                }
                            }
                        )
                    }
                } else Modifier
            )
            .padding(vertical = 6.dp)
    ) {
        Text(label, fontFamily = IronMonoFont, fontSize = 8.sp, color = Color(0xFF9CA3AF))
        if (!useSlideGesture) {
            Text(
                text = "+",
                fontFamily = IronMonoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = IronWhite,
                modifier = Modifier
                    .clickable { onDelta(1) }
                    .padding(horizontal = 12.dp, vertical = 2.dp)
            )
        } else {
            Text("▲", fontSize = 8.sp, color = Color(0xFF71717A))
        }
        Text(
            text = "$value",
            fontFamily = IronMonoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = IronWhite
        )
        if (!useSlideGesture) {
            Text(
                text = "−",
                fontFamily = IronMonoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = IronWhite,
                modifier = Modifier
                    .clickable { onDelta(-1) }
                    .padding(horizontal = 12.dp, vertical = 2.dp)
            )
        } else {
            Text("▼", fontSize = 8.sp, color = Color(0xFF71717A))
        }
    }
}

