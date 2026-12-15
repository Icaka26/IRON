package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.EmailDispatchResult
import com.example.data.GoalPhase
import com.example.data.MealItem
import com.example.data.PrivateBodyVaultStore
import com.example.data.ProgressEntry
import com.example.data.ResendEmailService
import com.example.data.UserProfile
import com.example.data.WorkoutLog
import com.example.data.WorkoutPlan
import com.example.data.computeIronTrophies
import com.example.data.computeTwentyFiveBadges
import com.example.data.formatHeight
import com.example.data.formatRemainingFreeze
import com.example.data.formatWeight
import com.example.data.isLikelyRealEmail
import com.example.data.kgToDisplayWeight
import com.example.data.weightUnitLabel
import com.example.ui.components.AthleteAvatarBadge
import com.example.ui.components.IronBadge
import com.example.ui.components.IronBmiMeter
import com.example.ui.components.IronCard
import com.example.ui.components.IronIcon
import com.example.ui.components.IronIconType
import com.example.ui.components.IronPrimaryButton
import com.example.ui.components.IronSecondaryButton
import com.example.ui.components.TrophiesAndBadgesShowcaseCard
import com.example.ui.components.WeightTrendGraph
import com.example.ui.components.ExerciseArtImage
import com.example.ui.theme.IronGold
import com.example.ui.theme.IronMonoFont
import com.example.ui.theme.LocalIronColors
import com.example.ui.theme.MuscleHeatHighOrange
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * SCREEN 22 — Dedicated Athlete Profile Showcase:
 * Banner + Avatar + @Handle + Bio, Fire Streak chip, Weight Trend & BMI,
 * Separated 6 Trophies vs. 25 Badges showcase (with 3-badge pinning), and Pinned Split card.
 */
@Composable
fun ProfileOverviewSection(
    profile: UserProfile,
    monthlyRank: Int,
    plans: List<WorkoutPlan>,
    logs: List<WorkoutLog>,
    meals: List<MealItem>,
    progressEntries: List<ProgressEntry>,
    onOpenEditProfile: () -> Unit,
    onOpenStreakDialog: () -> Unit,
    onOpenCalendarHistory: () -> Unit,
    onOpenPrMilestones: () -> Unit = {},
    onTogglePinBadge: (String) -> Unit,
    onLaunchPinnedSplit: () -> Unit
) {
    val colors = LocalIronColors.current
    val unitSystem = profile.unitSystem
    val trophies = remember(profile, logs) { computeIronTrophies(profile, logs) }
    val badges = remember(profile, logs, meals) { computeTwentyFiveBadges(profile, logs, meals) }
    val activePlan = plans.firstOrNull()
    val freezeRemaining = remember(profile.streakFreezeUntilMs) { formatRemainingFreeze(profile.streakFreezeUntilMs) }
    val completedSets = remember(logs) { logs.count { it.completed } }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Hero Athlete Card
        IronCard(modifier = Modifier.testTag("profile_hero_card")) {
            if (profile.bannerUri.isNotBlank()) {
                AsyncImage(
                    model = Uri.parse(profile.bannerUri),
                    contentDescription = "Profile Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                )
                Spacer(Modifier.height(12.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (profile.avatarUri.isNotBlank()) {
                        AsyncImage(
                            model = Uri.parse(profile.avatarUri),
                            contentDescription = "Athlete Avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .border(2.dp, colors.accent, CircleShape)
                        )
                    } else {
                        AthleteAvatarBadge(name = profile.displayName, size = 58.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.displayName.ifBlank { "IRON Athlete" },
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                if (profile.handle.isNotBlank()) append("@${profile.handle} • ")
                                append(GoalPhase.fromRaw(profile.goalPhase).title)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (profile.bio.isNotBlank()) {
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = profile.bio,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.surfaceSubtle,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .clickable(onClick = onOpenStreakDialog)
                        .testTag("profile_streak_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IronIcon(
                            type = if (freezeRemaining != null) IronIconType.SNOWFLAKE else IronIconType.STREAK_FLAME,
                            contentDescription = "Streak",
                            size = 15.dp,
                            tint = colors.primaryText,
                            filled = freezeRemaining == null
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${profile.streakDays}d",
                            fontFamily = IronMonoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = colors.primaryText
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileStatBox("Rank", "#$monthlyRank", Modifier.weight(1f))
                ProfileStatBox(
                    label = "PR Trophies",
                    value = "${profile.lifetimeTrophies}",
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenPrMilestones)
                        .testTag("profile_trophies_stat_button")
                )
                ProfileStatBox("Sets Logged", "$completedSets", Modifier.weight(1f))
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IronPrimaryButton(
                    text = "Edit Profile",
                    onClick = onOpenEditProfile,
                    modifier = Modifier.weight(1f),
                    testTag = "profile_edit_button"
                )
                IronSecondaryButton(
                    text = "History & PR Day",
                    onClick = onOpenCalendarHistory,
                    modifier = Modifier.weight(1f),
                    testTag = "profile_calendar_history_button"
                )
            }
        }

        // Body Weight Trend & BMI Card
        IronCard(modifier = Modifier.testTag("profile_weight_trend_card")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Weight Trend & BMI", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                Text(
                    text = "${formatWeight(profile.weightKg, unitSystem)} • ${formatHeight(profile.heightCm, unitSystem)}",
                    fontFamily = IronMonoFont,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.accent
                )
            }
            Spacer(Modifier.height(10.dp))
            IronBmiMeter(weightKg = profile.weightKg, heightCm = profile.heightCm, compact = true)
            if (progressEntries.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                WeightTrendGraph(
                    weightsKg = progressEntries.map { it.dateLabel to kgToDisplayWeight(it.weightKg, unitSystem) },
                    unitSuffix = weightUnitLabel(unitSystem),
                    highlightPeakGold = false
                )
            }
        }

        // Separated 6 Trophies vs. 25 Badges Showcase (Pin up to 3) + Full PR Trophy Milestones Screen Launcher
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TrophiesAndBadgesShowcaseCard(
                trophies = trophies,
                badges = badges,
                pinnedBadgeIds = profile.pinnedBadges,
                onTogglePinBadge = onTogglePinBadge
            )
            IronSecondaryButton(
                text = "Open PR Trophy Milestones & Tracker",
                onClick = onOpenPrMilestones,
                testTag = "profile_open_pr_milestones_button"
            )
        }

        // Pinned Training Split Card
        IronCard(modifier = Modifier.testTag("profile_pinned_split_card")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pinned Split", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                    Text(
                        text = activePlan?.let { "${it.title} • ${it.focusDay}" }
                            ?: "No active split pinned yet",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (activePlan != null) {
                    IronBadge(
                        text = "${activePlan.daysPerWeek}d/wk",
                        containerColor = colors.accentTint,
                        contentColor = colors.accent,
                        borderColor = colors.accentBorder
                    )
                }
            }
            val exercises = activePlan?.parsedExercises().orEmpty()
            if (exercises.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    exercises.take(4).forEach { ex ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surfaceElevated)
                                .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExerciseArtImage(
                                exerciseName = ex.name,
                                contentDescription = ex.name,
                                cornerRadius = 8.dp,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ex.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${ex.sets}×${ex.reps} @ ${formatWeight(ex.targetWeightKg, unitSystem)}",
                                    fontFamily = IronMonoFont,
                                    fontSize = 11.sp,
                                    color = colors.secondaryText
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            IronPrimaryButton(
                text = if (activePlan != null) "Launch Pinned Split" else "Build or Generate Split",
                onClick = onLaunchPinnedSplit,
                testTag = "profile_launch_split_button"
            )
        }
    }
}

@Composable
private fun ProfileStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = LocalIronColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontFamily = IronMonoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = colors.primaryText
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText
            )
        }
    }
}

/**
 * Security & Privacy Center:
 * Covers key protections people often overlook:
 * - Optional Google Cloud Sync vs. Private On-Device Email/Phone Session
 * - 2FA Verification Code toggle + Brute-Force OTP Lockout status
 * - Private Body Vault PIN + Auto-Lock Vault on Background toggle
 * - Timestamped Recent Security Activity Log
 * - Exportable Account Data Summary
 */
@Composable
fun SecurityAndPrivacyCenterCard(
    profile: UserProfile,
    vaultStore: PrivateBodyVaultStore,
    hasVaultPinState: Boolean,
    isCloudGoogleLinked: Boolean,
    onLinkGoogleCloudSync: () -> Unit,
    onToggleTwoFactor: (Boolean) -> Unit,
    onOpenManageVaultPin: () -> Unit
) {
    val colors = LocalIronColors.current
    var autoLockVault by remember(vaultStore) { mutableStateOf(vaultStore.isSessionAutoLockEnabled()) }
    var securityEvents by remember(vaultStore) { mutableStateOf(vaultStore.loadSecurityEvents()) }
    var showExportDialog by remember { mutableStateOf(false) }

    IronCard(modifier = Modifier.testTag("settings_security_center_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IronIcon(IronIconType.LOCK, "Account Security", size = 19.dp, tint = colors.accent)
                Spacer(Modifier.width(8.dp))
                Text("Security & Privacy Center", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            }
            IronBadge(
                text = "Protected",
                containerColor = colors.accentTint,
                contentColor = colors.accent,
                borderColor = colors.accentBorder
            )
        }

        Spacer(Modifier.height(10.dp))

        // Cloud Sync / Local Session Indicator
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.surfaceElevated,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isCloudGoogleLinked) "Google Cloud Sync Active" else "Private On-Device Account",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.primaryText
                        )
                        Text(
                            text = if (isCloudGoogleLinked) {
                                "Workouts, meals & profile sync across devices via Google Sign-In."
                            } else {
                                "Signed in via Email/Phone OTP without Google. Link Google anytime for multi-device backup."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                }
                if (!isCloudGoogleLinked) {
                    IronSecondaryButton(
                        text = "Connect Google Cloud Sync (Optional)",
                        onClick = onLinkGoogleCloudSync,
                        testTag = "settings_link_google_sync_button"
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // 2FA Switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text("2FA Verification Code on Sign In", style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                Text(
                    text = if (ResendEmailService.isConfigured()) {
                        "Sends a 6-digit verification code via Resend or phone notification"
                    } else {
                        "Sends a 6-digit verification code (Preview code: 000000 until RESEND_API_KEY is set)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
            }
            Switch(
                checked = profile.twoFactorEnabled,
                onCheckedChange = { enabled ->
                    vaultStore.recordSecurityEvent(if (enabled) "Enabled 2FA Sign-In Codes" else "Disabled 2FA Sign-In Codes")
                    securityEvents = vaultStore.loadSecurityEvents()
                    onToggleTwoFactor(enabled)
                },
                modifier = Modifier.testTag("settings_2fa_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.buttonFg,
                    checkedTrackColor = colors.buttonBg,
                    uncheckedThumbColor = colors.surface,
                    uncheckedTrackColor = colors.border
                )
            )
        }

        HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 10.dp))

        // Auto-Lock Vault Switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Auto-Lock Private Vault", style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                Text(
                    text = "Re-lock private physique photos whenever you leave the vault tab + 5-attempt OTP brute-force lockout active.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
            }
            Switch(
                checked = autoLockVault,
                onCheckedChange = { enabled ->
                    autoLockVault = enabled
                    vaultStore.setSessionAutoLockEnabled(enabled)
                    vaultStore.recordSecurityEvent(if (enabled) "Auto-Lock Vault enabled" else "Auto-Lock Vault disabled")
                    securityEvents = vaultStore.loadSecurityEvents()
                },
                modifier = Modifier.testTag("settings_autolock_vault_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.buttonFg,
                    checkedTrackColor = colors.buttonBg,
                    uncheckedThumbColor = colors.surface,
                    uncheckedTrackColor = colors.border
                )
            )
        }

        HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 10.dp))

        // Vault PIN Management
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text("Private Body Vault PIN", style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                Text(
                    text = if (hasVaultPinState) {
                        "Face Scan / Phone PIN + Salted SHA-256 Vault PIN active"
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
                    .clickable(onClick = onOpenManageVaultPin)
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

        if (securityEvents.isNotEmpty()) {
            HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 10.dp))
            Text("Recent Security Activity", style = MaterialTheme.typography.labelLarge, color = colors.primaryText)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                securityEvents.take(4).forEach { ev ->
                    Text(
                        text = "• $ev",
                        fontFamily = IronMonoFont,
                        fontSize = 11.sp,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        IronSecondaryButton(
            text = "Export Account Data Summary",
            onClick = { showExportDialog = true },
            testTag = "settings_export_data_button"
        )
    }

    if (showExportDialog) {
        val summaryText = remember(profile) {
            buildString {
                appendLine("IRON ACCOUNT DATA EXPORT")
                appendLine("Name: ${profile.displayName}")
                if (profile.handle.isNotBlank()) appendLine("Handle: @${profile.handle}")
                if (profile.email.isNotBlank()) appendLine("Email: ${profile.email}")
                if (profile.phone.isNotBlank()) appendLine("Phone: ${profile.phone}")
                appendLine("Goal: ${GoalPhase.fromRaw(profile.goalPhase).title} (${profile.dailyCalories} kcal)")
                appendLine("Body: ${formatWeight(profile.weightKg, profile.unitSystem)} • ${formatHeight(profile.heightCm, profile.unitSystem)}")
                appendLine("Streak: ${profile.streakDays} days • Monthly Trophies: ${profile.monthlyTrophies}")
                appendLine("2FA Enabled: ${profile.twoFactorEnabled}")
                appendLine("Vault PIN Set: $hasVaultPinState")
                appendLine("Allergies: ${profile.allergies.joinToString().ifBlank { "None" }}")
            }
        }
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            containerColor = colors.surface,
            title = { Text("Account Data Summary", style = MaterialTheme.typography.titleLarge, color = colors.primaryText) },
            text = {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surfaceElevated,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = summaryText,
                        fontFamily = IronMonoFont,
                        fontSize = 11.sp,
                        color = colors.primaryText,
                        modifier = Modifier
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Close", color = colors.accent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

/**
 * Resend App News Broadcast Studio:
 * Sends custom "What's New in IRON" updates to every valid email stored in the database,
 * featuring the Nano Banana IRON News artwork banner.
 */
@Composable
fun AppNewsBroadcastStudioCard(
    profile: UserProfile,
    vaultStore: PrivateBodyVaultStore,
    databaseEmails: List<String>
) {
    val colors = LocalIronColors.current
    val scope = rememberCoroutineScope()

    val allRecipients = remember(profile.email, databaseEmails, vaultStore) {
        (vaultStore.loadDirectoryEmails() + databaseEmails + listOf(profile.email))
            .map { it.trim().lowercase(Locale.US) }
            .filter { isLikelyRealEmail(it) }
            .distinct()
    }

    var versionTag by remember { mutableStateOf("v2.4") }
    var headline by remember { mutableStateOf("IRON Update: Cleaner Home, Streak Heatmap & Phone OTP") }
    var highlightsRaw by remember {
        mutableStateOf(
            "Email or Phone Sign-In with instant OTP notifications\n" +
                "Top-right Fire Streak with full workout consistency graph\n" +
                "Natural meal colors, Exercise Library Swap & AI PR Day"
        )
    }
    var bodyNote by remember {
        mutableStateOf("Thanks for training with IRON. Here is everything new in our latest release.")
    }
    var sending by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    IronCard(modifier = Modifier.testTag("settings_news_broadcast_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IronIcon(IronIconType.EMAIL, "App News Broadcast", size = 19.dp, tint = colors.accent)
                Spacer(Modifier.width(8.dp))
                Text("App News Broadcast (Resend)", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            }
            IronBadge(
                text = "${allRecipients.size} DB Emails",
                containerColor = colors.accentTint,
                contentColor = colors.accent,
                borderColor = colors.accentBorder
            )
        }

        Spacer(Modifier.height(10.dp))

        // Attached IRON Gym Email Header Banner (Top of every email)
        Image(
            painter = painterResource(id = R.drawable.img_iron_email_header_banner),
            contentDescription = "IRON Email Top Header Banner",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, colors.border, RoundedCornerShape(12.dp))
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = "Send custom release notes & app news via Resend to every registered email in the database.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText
        )

        Spacer(Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = versionTag,
                onValueChange = { versionTag = it.take(18) },
                label = { Text("Version") },
                singleLine = true,
                colors = ironTextFieldColors(),
                modifier = Modifier.weight(0.35f)
            )
            OutlinedTextField(
                value = headline,
                onValueChange = { headline = it.take(100) },
                label = { Text("News Headline") },
                singleLine = true,
                colors = ironTextFieldColors(),
                modifier = Modifier.weight(0.65f)
            )
        }

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = highlightsRaw,
            onValueChange = { highlightsRaw = it.take(500) },
            label = { Text("What Changed (one bullet per line)") },
            minLines = 3,
            maxLines = 5,
            colors = ironTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = bodyNote,
            onValueChange = { bodyNote = it.take(400) },
            label = { Text("Announcement Note") },
            minLines = 2,
            maxLines = 3,
            colors = ironTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        if (!statusBanner.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.accentTint,
                border = BorderStroke(1.dp, colors.accentBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = statusBanner!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.accent,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        IronPrimaryButton(
            text = if (sending) "Broadcasting via Resend..." else "Send News to All Database Emails",
            loading = sending,
            testTag = "settings_send_news_broadcast_button",
            onClick = {
                scope.launch {
                    sending = true
                    statusBanner = null
                    val bullets = highlightsRaw.lines().map { it.trim() }.filter { it.isNotBlank() }
                    val res = ResendEmailService.sendAppNewsBroadcast(
                        recipients = allRecipients,
                        headline = headline,
                        versionTag = versionTag,
                        highlights = bullets,
                        bodyNote = bodyNote
                    )
                    vaultStore.recordSecurityEvent("Broadcasted IRON News (${versionTag}) to ${res.totalRecipients} email(s)")
                    statusBanner = res.summaryMessage
                    sending = false
                }
            }
        )
    }
}

/**
 * Resend Help & Support Card:
 * Lets athletes send categorized support tickets, bug reports, or security help requests via Resend email.
 */
@Composable
fun ResendSupportCard(
    profile: UserProfile,
    vaultStore: PrivateBodyVaultStore
) {
    val colors = LocalIronColors.current
    val scope = rememberCoroutineScope()
    val categories = remember { listOf("Bug Report", "Login & Security", "Feature Idea", "Account Help") }

    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var replyEmail by remember(profile.email) { mutableStateOf(profile.email) }
    var message by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    IronCard(modifier = Modifier.testTag("settings_resend_support_card")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IronIcon(IronIconType.SHIELD, "Help & Support", size = 19.dp, tint = colors.accent)
            Spacer(Modifier.width(8.dp))
            Text("Help & Support (Resend Email)", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Need help with your account, security, or found a bug? Send a ticket directly via Resend.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText
        )

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            categories.forEach { cat ->
                val sel = cat == selectedCategory
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (sel) colors.buttonBg else colors.surfaceElevated,
                    border = BorderStroke(1.dp, if (sel) colors.buttonBg else colors.border),
                    modifier = Modifier.clickable { selectedCategory = cat }
                ) {
                    Text(
                        text = cat,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                        color = if (sel) colors.buttonFg else colors.primaryText,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = replyEmail,
            onValueChange = { replyEmail = it.take(100) },
            label = { Text("Your Reply-To Email") },
            placeholder = { Text("you@example.com") },
            singleLine = true,
            colors = ironTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = message,
            onValueChange = { message = it.take(1000) },
            label = { Text("How can we help?") },
            placeholder = { Text("Describe the issue or idea...") },
            minLines = 3,
            maxLines = 5,
            colors = ironTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("support_message_input")
        )

        if (!feedback.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isError) colors.allergyBg else colors.accentTint,
                border = BorderStroke(1.dp, if (isError) colors.allergyBorder else colors.accentBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = feedback!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isError) colors.allergyRed else colors.accent,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        IronPrimaryButton(
            text = if (sending) "Sending Ticket..." else "Send Support Request via Resend",
            loading = sending,
            testTag = "settings_send_support_button",
            onClick = {
                scope.launch {
                    sending = true
                    feedback = null
                    isError = false
                    when (
                        val res = ResendEmailService.sendSupportRequest(
                            fromUserEmail = replyEmail,
                            athleteName = profile.displayName,
                            category = selectedCategory,
                            message = message
                        )
                    ) {
                        is EmailDispatchResult.SentViaResend -> {
                            vaultStore.recordSecurityEvent("Sent Support Ticket ($selectedCategory)")
                            feedback = "Support ticket delivered via Resend! We'll reply to ${replyEmail.ifBlank { "your account" }}."
                            message = ""
                        }
                        is EmailDispatchResult.PreviewAdminMode -> {
                            vaultStore.recordSecurityEvent("Logged Support Ticket ($selectedCategory)")
                            feedback = res.reason
                            message = ""
                        }
                        is EmailDispatchResult.Failed -> {
                            isError = true
                            feedback = res.message
                        }
                    }
                    sending = false
                }
            }
        )
    }
}
