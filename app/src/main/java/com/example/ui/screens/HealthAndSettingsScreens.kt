package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import com.example.data.ActivityLevelOption
import com.example.data.EmailTemplatePreview
import com.example.data.GenderOption
import com.example.data.GoalPhase
import com.example.data.IronEmailTemplates
import com.example.data.PrivateBodyVaultStore
import com.example.data.UNIT_EU_METRIC
import com.example.data.UNIT_US_IMPERIAL
import com.example.data.UserProfile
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
import com.example.ui.theme.IronForgeOrange
import com.example.ui.theme.IronGold
import com.example.ui.theme.IronMonoFont
import com.example.ui.theme.LocalIronColors
import java.util.Locale

@Composable
fun HealthAndSettingsScreen(
    profile: UserProfile,
    monthlyRank: Int,
    vaultStore: PrivateBodyVaultStore,
    initialSubTab: Int = 0, // 0 = Settings (Primary), 1 = Wearables & Health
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
    onSignOut: () -> Unit
) {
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
            .background(colors.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = if (subTab == 0) "Settings" else "Wearables & Health",
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.primaryText
                    )
                    Text(
                        text = if (subTab == 0) {
                            "Dark mode, privacy controls, goal phase & smart alerts"
                        } else {
                            "Device step telemetry, recovery sleep & wearable integrations"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                }
            }

            item {
                IronSegmentedControl(
                    options = listOf("Settings", "Wearables & Health"),
                    selectedIndex = subTab,
                    onSelect = { subTab = it }
                )
            }

            if (subTab == 0) {
                // --- SUB-TAB 0: SETTINGS & DARK MODE (PRIMARY) ---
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
                                    tint = IronForgeOrange,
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

                // Account Security: 2FA Verification Code & Private Body Vault Lock
                item {
                    IronCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IronIcon(IronIconType.LOCK, "Account Security", size = 19.dp, tint = colors.primaryText)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Account Security & Vault", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        SettingsSwitchRow(
                            title = "2FA Verification Code on Sign In",
                            subtitle = "Require a 6-digit verification code whenever signing into IRON",
                            checked = profile.twoFactorEnabled,
                            testTag = "settings_2fa_switch",
                            onCheckedChange = { onToggleTwoFactor(it) }
                        )
                        HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text("Private Body Vault Lock", style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                                Text(
                                    text = if (hasVaultPinState) {
                                        "Face Scan / Phone PIN + 4-digit IRON Vault PIN active"
                                    } else {
                                        "Uses Face Scan / Phone PIN — tap to add backup Vault PIN"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceElevated,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier
                                    .clickable { showManageVaultPinDialog = true }
                                    .testTag("settings_vault_pin_button")
                            ) {
                                Text(
                                    text = if (hasVaultPinState) "Update PIN" else "Set PIN",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.primaryText,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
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
                        IronSecondaryButton(
                            text = "Send Test Smart Notification",
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSendTestAlert()
                                }
                            }
                        )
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

                // Sign Out
                item {
                    IronSecondaryButton(
                        text = "Sign Out of IRON",
                        onClick = onSignOut,
                        testTag = "settings_sign_out_button"
                    )
                }
            } else {
                // --- SUB-TAB 1: WEARABLES & HEALTH TELEMETRY ---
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

    // Editorial Email Template Preview Modal
    previewEmailTemplate?.let { tpl ->
        AlertDialog(
            onDismissRequest = { previewEmailTemplate = null },
            containerColor = colors.surface,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IronAnvilEmblem(size = 24.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("IRON", style = MaterialTheme.typography.titleSmall, letterSpacing = 2.sp, color = colors.primaryText)
                    }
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
            onToggleRestDay = onToggleRestDay,
            onSetHolidayMode = onSetHolidayMode,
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
