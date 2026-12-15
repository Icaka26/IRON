package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import coil.compose.AsyncImage
import com.example.data.DEFAULT_SUPPLEMENTS_LIST
import com.example.data.GoalPhase
import com.example.data.MealItem
import com.example.data.PrivateBodyVaultStore
import com.example.data.PrivateVaultPhoto
import com.example.data.ProgressEntry
import com.example.data.UserProfile
import com.example.data.effectiveFoodWaterLiters
import com.example.data.formatHeight
import com.example.data.formatHydrationVolume
import com.example.data.formatSmallDrinkVolume
import com.example.data.formatWeight
import com.example.data.kgToDisplayWeight
import com.example.data.weightUnitLabel
import com.example.ui.components.IronBadge
import com.example.ui.components.IronBmiMeter
import com.example.ui.components.IronCard
import com.example.ui.components.IronIcon
import com.example.ui.components.IronIconType
import com.example.ui.components.IronPrimaryButton
import com.example.ui.components.IronSecondaryButton
import com.example.ui.components.IronSegmentedControl
import com.example.ui.components.WeightTrendGraph
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.FoodBerryRose
import com.example.ui.theme.FoodBerryRoseBg
import com.example.ui.theme.FoodGrainGold
import com.example.ui.theme.FoodGrainGoldBg
import com.example.ui.theme.FoodLeafGreen
import com.example.ui.theme.FoodLeafGreenBg
import com.example.ui.theme.FoodOceanTeal
import com.example.ui.theme.FoodOceanTealBg
import com.example.ui.theme.FoodProteinTerracotta
import com.example.ui.theme.FoodProteinTerracottaBg
import com.example.ui.theme.IronGold
import com.example.ui.theme.IronJetBlack
import com.example.ui.theme.IronMonoFont
import com.example.ui.theme.IronWhite
import com.example.ui.theme.LocalIronColors
import com.example.viewmodel.AiTaskState
import com.example.viewmodel.BodyScanUiState
import java.io.File
import java.util.Locale

private val MEAL_SLOT_OPTIONS = listOf("Breakfast", "Lunch", "Pre-Workout", "Post-Workout", "Dinner", "Snack")

private data class NaturalFoodPalette(
    val accent: Color,
    val bg: Color,
    val border: Color,
    val tag: String
)

private fun naturalMealPalette(meal: MealItem, isDark: Boolean): NaturalFoodPalette {
    val combined = "${meal.mealSlot} ${meal.title} ${meal.description}".lowercase(Locale.US)
    val label = when {
        combined.contains("salmon") || combined.contains("tuna") || combined.contains("fish") ||
            combined.contains("shrimp") || combined.contains("cod") || combined.contains("drink") ->
            "Omega & Fresh"
        combined.contains("salad") || combined.contains("avocado") || combined.contains("spinach") ||
            combined.contains("broccoli") || combined.contains("greens") || combined.contains("veggie") ->
            "Whole Greens"
        combined.contains("berry") || combined.contains("yogurt") || combined.contains("smoothie") ||
            combined.contains("fruit") || combined.contains("snack") ->
            "Fresh Fruit"
        combined.contains("oat") || combined.contains("breakfast") || combined.contains("pancake") ||
            combined.contains("toast") || combined.contains("rice") || combined.contains("pasta") ->
            "Complex Fuel"
        else ->
            "Lean Protein"
    }
    return NaturalFoodPalette(
        accent = if (isDark) Color(0xFFE4E4E7) else Color(0xFF18181B),
        bg = if (isDark) Color(0xFF1E1E24) else Color(0xFFF4F4F5),
        border = if (isDark) Color(0xFF3A3A44) else Color(0xFFDFDFE4),
        tag = label
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NutritionAndProgressScreen(
    profile: UserProfile,
    meals: List<MealItem>,
    progressEntries: List<ProgressEntry>,
    vaultStore: PrivateBodyVaultStore,
    vaultPhotos: List<PrivateVaultPhoto>,
    bodyScanState: BodyScanUiState,
    aiMealState: AiTaskState,
    swappingMealId: String?,
    onGenerateMeals: () -> Unit,
    onAddCustomMeal: (
        mealSlot: String,
        title: String,
        description: String,
        calories: Int,
        proteinG: Int,
        carbsG: Int,
        fatsG: Int,
        waterMl: Int,
        ingredients: List<String>,
        markEatenNow: Boolean
    ) -> Unit,
    onDeleteMeal: (String) -> Unit,
    onSwapMeal: (MealItem) -> Unit,
    onToggleMealEaten: (MealItem) -> Unit,
    onAdjustWater: (Double) -> Unit,
    onLogBeverage: (name: String, volumeMl: Int, hydrationMl: Int, calories: Int, proteinG: Int, carbsG: Int, fatsG: Int, category: String) -> Unit,
    onToggleSupplement: (String) -> Unit,
    onAddCustomSupplement: (String) -> Unit,
    onAddProgressEntry: (weightKg: Double, photoUri: String?, note: String) -> Unit,
    onImportVaultPhoto: (uri: Uri, weightKg: Double, note: String) -> Unit,
    onDeleteVaultPhoto: (photoId: String) -> Unit,
    onScanVaultWithAi: (day1: PrivateVaultPhoto, latest: PrivateVaultPhoto?) -> Unit,
    onShareVaultTransformation: (day1: PrivateVaultPhoto, latest: PrivateVaultPhoto) -> Unit
) {
    val colors = LocalIronColors.current
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) } // 0 = Meal Plan, 1 = Body Timeline, 2 = Private Vault
    var selectedMealDetail by remember { mutableStateOf<MealItem?>(null) }
    var showCustomMealDialog by remember { mutableStateOf(false) }
    var showDrinkDialog by remember { mutableStateOf(false) }
    var showCheckInDialog by remember { mutableStateOf(false) }

    // Private Body Vault unlock & dialog state (always starts locked!)
    var vaultUnlocked by remember { mutableStateOf(false) }
    var vaultLockStatus by remember { mutableStateOf<String?>(null) }
    var showVaultPinDialog by remember { mutableStateOf(false) }
    var showAddVaultPhotoDialog by remember { mutableStateOf(false) }

    fun launchBiometricVaultUnlock() {
        val activity = context as? FragmentActivity
        if (activity == null) {
            vaultLockStatus = "Use your IRON Vault PIN to unlock."
            showVaultPinDialog = true
            return
        }
        val biometricManager = BiometricManager.from(activity)
        val authenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        }
        val canAuth = biometricManager.canAuthenticate(authenticators)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            vaultLockStatus = "No Face Scan or phone screen lock enrolled — use your IRON Vault PIN."
            showVaultPinDialog = true
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    vaultLockStatus = null
                    vaultUnlocked = true
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                    ) {
                        vaultLockStatus = errString.toString()
                    }
                }

                override fun onAuthenticationFailed() {
                    vaultLockStatus = "Face or fingerprint not recognized. Try again or use PIN."
                }
            }
        )
        val infoBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Private Body Vault")
            .setSubtitle("Verify with Face Scan, Fingerprint, or Phone PIN")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            infoBuilder.setAllowedAuthenticators(authenticators)
        } else {
            @Suppress("DEPRECATION")
            infoBuilder.setDeviceCredentialAllowed(true)
        }
        prompt.authenticate(infoBuilder.build())
    }

    val foodWaterLiters = effectiveFoodWaterLiters(meals)
    val totalHydrationLiters = profile.waterLiters + foodWaterLiters
    val allSupplements = remember(profile.customSupplements) {
        (DEFAULT_SUPPLEMENTS_LIST + profile.customSupplements).distinct()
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
                        text = when (subTab) {
                            0 -> "Nutrition Engine"
                            1 -> "Body Timeline"
                            else -> "Private Body Vault"
                        },
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.primaryText
                    )
                    Text(
                        text = when (subTab) {
                            0 -> "AI meal plans, custom meal builder & food-synced hydration"
                            1 -> "Side-by-side dated progress photos paired with weight & BMI trends"
                            else -> "On-device Face Scan / PIN locked physique photos & private body scan"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                }
            }

            item {
                IronSegmentedControl(
                    options = listOf("Meal Plan", "Body Timeline", "Private Vault"),
                    selectedIndex = subTab,
                    onSelect = { nextTab ->
                        if (subTab == 2 && nextTab != 2) {
                            vaultUnlocked = false
                        }
                        subTab = nextTab
                    }
                )
            }

            if (subTab == 0) {
                val eatenCalories = remember(meals) { meals.filter { it.eaten }.sumOf { it.calories } }
                val eatenProtein = remember(meals) { meals.filter { it.eaten }.sumOf { it.proteinG } }
                val eatenCarbs = remember(meals) { meals.filter { it.eaten }.sumOf { it.carbsG } }
                val eatenFats = remember(meals) { meals.filter { it.eaten }.sumOf { it.fatsG } }
                val calProgress = if (profile.dailyCalories > 0) (eatenCalories.toFloat() / profile.dailyCalories.toFloat()).coerceIn(0f, 1f) else 0f

                // Clean Scannable Fuel Summary Card
                item {
                    IronCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = GoalPhase.fromRaw(profile.goalPhase).title.uppercase(Locale.US),
                                    style = MaterialTheme.typography.labelSmall,
                                    letterSpacing = 1.sp,
                                    color = colors.secondaryText
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "${String.format(Locale.US, "%,d", eatenCalories)} / ${String.format(Locale.US, "%,d", profile.dailyCalories)}",
                                    fontFamily = IronMonoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 24.sp,
                                    color = colors.primaryText
                                )
                            }
                            Text(
                                text = "kcal eaten",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.secondaryText
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { calProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = colors.primaryText,
                            trackColor = colors.border
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MacroPillStat("Protein", "${eatenProtein}/${profile.proteinTargetG}g", Modifier.weight(1f))
                            MacroPillStat("Carbs", "${eatenCarbs}/${profile.carbsTargetG}g", Modifier.weight(1f))
                            MacroPillStat("Fats", "${eatenFats}/${profile.fatsTargetG}g", Modifier.weight(1f))
                        }

                        if (profile.allergies.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Allergy guard: excluding ${profile.allergies.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText
                            )
                        }

                        if (aiMealState is AiTaskState.Error) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = aiMealState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.allergyRed
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        IronPrimaryButton(
                            text = if (aiMealState is AiTaskState.Loading) aiMealState.label else "Generate AI Meal Plan",
                            loading = aiMealState is AiTaskState.Loading,
                            testTag = "generate_ai_meals_button",
                            onClick = onGenerateMeals
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IronSecondaryButton(
                                text = "+ Custom Meal",
                                onClick = { showCustomMealDialog = true },
                                modifier = Modifier.weight(1f),
                                testTag = "add_custom_meal_button"
                            )
                            IronSecondaryButton(
                                text = "+ Log Drink",
                                onClick = { showDrinkDialog = true },
                                modifier = Modifier.weight(1f),
                                testTag = "fuel_log_drink_button"
                            )
                        }
                    }
                }

                // Clean Scannable Meal Cards
                if (meals.isEmpty()) {
                    item {
                        IronCard(containerColor = colors.surfaceElevated) {
                            Text(
                                text = "Generate your daily meal plan or tap \"+ Custom Meal\" to start tracking calories, macros, and water.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.secondaryText
                            )
                        }
                    }
                } else {
                    items(meals, key = { it.id }) { meal ->
                        val isSwapping = swappingMealId == meal.id
                        val isDrink = meal.mealSlot.equals("Drink", ignoreCase = true)
                        IronCard(
                            onClick = { selectedMealDetail = meal },
                            containerColor = if (meal.eaten) colors.surfaceElevated else colors.surface,
                            borderColor = if (meal.eaten) colors.primaryText.copy(alpha = 0.25f) else colors.border,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Clean Eaten Checkbox on the left for instant scan & 1-tap log
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clickable { onToggleMealEaten(meal) }
                                        .testTag("meal_eaten_${meal.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(if (meal.eaten) colors.buttonBg else colors.surfaceElevated)
                                            .border(1.5.dp, if (meal.eaten) colors.buttonBg else colors.border, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (meal.eaten) {
                                            IronIcon(IronIconType.CHECK, "Meal eaten", size = 14.dp, tint = colors.buttonFg)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = buildString {
                                            append(meal.mealSlot.uppercase(Locale.US))
                                            if (meal.isCustom) append(" • CUSTOM")
                                            if (meal.waterMl > 0 && !isDrink) append(" • +${meal.waterMl}ml")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        letterSpacing = 0.7.sp,
                                        color = colors.secondaryText
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = meal.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (meal.eaten) colors.secondaryText else colors.primaryText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${meal.calories} kcal  ·  ${meal.proteinG}P  ${meal.carbsG}C  ${meal.fatsG}F",
                                        fontFamily = IronMonoFont,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.primaryText
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (!isDrink) {
                                        IconButton(
                                            onClick = { if (!isSwapping) onSwapMeal(meal) },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .testTag("swap_meal_${meal.id}")
                                        ) {
                                            if (isSwapping) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(15.dp),
                                                    strokeWidth = 2.dp,
                                                    color = colors.primaryText
                                                )
                                            } else {
                                                IronIcon(IronIconType.SWAP, "Swap meal", size = 17.dp, tint = colors.secondaryText)
                                            }
                                        }
                                    }
                                    if (meal.isCustom || isDrink) {
                                        IconButton(
                                            onClick = { onDeleteMeal(meal.id) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            IronIcon(IronIconType.TRASH, "Delete meal", size = 16.dp, tint = colors.secondaryText)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Combined Hydration & Supplements Card (Synced with Home)
                item {
                    IronCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IronIcon(IronIconType.WATER_DROP, "Hydration", size = 19.dp, tint = colors.primaryText, filled = true)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Total Hydration", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                            }
                            Text(
                                text = "${formatHydrationVolume(totalHydrationLiters, profile.unitSystem)} / ${formatHydrationVolume(3.5, profile.unitSystem)}",
                                fontFamily = IronMonoFont,
                                fontWeight = FontWeight.Bold,
                                color = colors.primaryText
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Drinks ${formatHydrationVolume(profile.waterLiters, profile.unitSystem)} + Eaten Foods +${formatSmallDrinkVolume((foodWaterLiters * 1000).toInt(), profile.unitSystem)}",
                            fontFamily = IronMonoFont,
                            fontSize = 11.sp,
                            color = colors.goldDeep
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (totalHydrationLiters / 3.5).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(CircleShape),
                            color = colors.primaryText,
                            trackColor = colors.border
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IronSecondaryButton("-250 ml", { onAdjustWater(-0.25) }, Modifier.weight(1f))
                            IronPrimaryButton("+250 ml", { onAdjustWater(0.25) }, Modifier.weight(1f), testTag = "add_water_button")
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = colors.border)
                        Spacer(modifier = Modifier.height(14.dp))

                        Text("Daily Supplements", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            allSupplements.forEach { supp ->
                                val checked = supp in profile.supplementsChecked
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (checked) colors.buttonBg else colors.surfaceElevated,
                                    border = BorderStroke(1.dp, if (checked) colors.buttonBg else colors.border),
                                    modifier = Modifier.clickable { onToggleSupplement(supp) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (checked) {
                                            IronIcon(IronIconType.CHECK, "Checked", size = 14.dp, tint = colors.buttonFg)
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = supp,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (checked) colors.buttonFg else colors.primaryText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (subTab == 1) {
                // --- SUB-TAB 1: PROGRESS PHOTOS & BODY WEIGHT TIMELINE ---
                item {
                    IronCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Body Weight & BMI", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                                Text(
                                    text = "${formatWeight(profile.weightKg, profile.unitSystem)} • ${formatHeight(profile.heightCm, profile.unitSystem)}",
                                    fontFamily = IronMonoFont,
                                    fontSize = 13.sp,
                                    color = colors.secondaryText
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.buttonBg,
                                modifier = Modifier
                                    .clickable { showCheckInDialog = true }
                                    .testTag("log_progress_checkin_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IronIcon(IronIconType.CAMERA, "Add check-in", tint = colors.buttonFg, size = 16.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Check-In", style = MaterialTheme.typography.labelMedium, color = colors.buttonFg)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        IronBmiMeter(
                            weightKg = profile.weightKg,
                            heightCm = profile.heightCm,
                            modifier = Modifier.testTag("timeline_bmi_card")
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        if (progressEntries.isEmpty()) {
                            Text(
                                text = "Log your first weigh-in and progress photo to plot your transformation graph.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                        } else {
                            WeightTrendGraph(
                                weightsKg = progressEntries.map { it.dateLabel to kgToDisplayWeight(it.weightKg, profile.unitSystem) },
                                unitSuffix = weightUnitLabel(profile.unitSystem),
                                highlightPeakGold = false
                            )
                        }
                    }
                }

                // Side-by-Side Comparison Card
                val withPhotos = progressEntries.filter { it.photoUri.isNotBlank() }
                if (withPhotos.size >= 2) {
                    item {
                        val latest = withPhotos.first()
                        val earliest = withPhotos.last()
                        IronCard {
                            Text("Side-by-Side Comparison", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ComparisonPhotoTile(earliest, "Before", Modifier.weight(1f))
                                ComparisonPhotoTile(latest, "Latest", Modifier.weight(1f))
                            }
                        }
                    }
                }

                items(progressEntries, key = { it.id }) { entry ->
                    IronCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (entry.photoUri.isNotBlank()) {
                                AsyncImage(
                                    model = Uri.parse(entry.photoUri),
                                    contentDescription = "Progress photo ${entry.dateLabel}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surfaceElevated)
                                        .border(1.dp, colors.border, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    IronIcon(IronIconType.BODY_SCALE, "Weight log", size = 22.dp, tint = colors.secondaryText)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.dateLabel, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                                Text(
                                    text = formatWeight(entry.weightKg, profile.unitSystem),
                                    fontFamily = IronMonoFont,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primaryText
                                )
                                if (entry.note.isNotBlank()) {
                                    Text(
                                        text = entry.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.secondaryText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // --- SUB-TAB 2: PRIVATE ON-DEVICE BODY VAULT (FACE SCAN / PIN + PRIVATE AI SCAN 1,2,3,4) ---
                if (!vaultUnlocked) {
                    item {
                        IronCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(colors.surfaceElevated)
                                        .border(1.5.dp, colors.border, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    IronIcon(
                                        type = IronIconType.LOCK,
                                        contentDescription = "Private Body Vault Locked",
                                        size = 28.dp,
                                        tint = colors.primaryText
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                IronBadge(
                                    text = "ON-DEVICE ONLY • ZERO CLOUD UPLOAD",
                                    containerColor = colors.goldTint,
                                    contentColor = colors.goldDeep,
                                    borderColor = colors.goldBorder
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Private Body Progress Vault",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.primaryText,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Your physique photos are stored strictly inside your phone's private sandbox. Nobody can view them without your Face Scan, Fingerprint, Phone PIN, or IRON Vault PIN.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText,
                                    textAlign = TextAlign.Center
                                )
                                if (vaultPhotos.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "${vaultPhotos.size} private photo${if (vaultPhotos.size == 1) "" else "s"} safely locked on this device",
                                        fontFamily = IronMonoFont,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.primaryText
                                    )
                                }
                                if (!vaultLockStatus.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Surface(
                                        color = colors.allergyBg,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, colors.allergyBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = vaultLockStatus!!,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.allergyRed,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(18.dp))
                                IronPrimaryButton(
                                    text = "Unlock with Face Scan / Phone PIN",
                                    testTag = "vault_biometric_unlock_button",
                                    onClick = { launchBiometricVaultUnlock() }
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                IronSecondaryButton(
                                    text = if (vaultStore.hasVaultPin()) "Unlock with IRON Vault PIN" else "Set 4-Digit IRON Vault PIN",
                                    testTag = "vault_pin_unlock_button",
                                    onClick = { showVaultPinDialog = true }
                                )
                            }
                        }
                    }
                } else {
                    // Vault Unlocked Header + Add Photo + Lock
                    item {
                        IronCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IronIcon(IronIconType.SHIELD, "Unlocked Vault", size = 18.dp, tint = colors.goldDeep)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text("Vault Unlocked", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                                        Text(
                                            text = "Saved locally on device • Private to you",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.secondaryText
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.surfaceElevated,
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier
                                        .clickable { vaultUnlocked = false }
                                        .testTag("vault_lock_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IronIcon(IronIconType.LOCK, "Lock vault", size = 14.dp, tint = colors.primaryText)
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("Lock", style = MaterialTheme.typography.labelMedium, color = colors.primaryText)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            IronPrimaryButton(
                                text = "+ Add Private Body Photo",
                                testTag = "vault_add_photo_button",
                                onClick = { showAddVaultPhotoDialog = true }
                            )
                        }
                    }

                    // Day 1 vs Day X Side-by-Side Transformation Comparison + Share to Arena Media
                    if (vaultPhotos.isEmpty()) {
                        item {
                            IronCard(containerColor = colors.surfaceElevated) {
                                Text(
                                    text = "Add your Day 1 private physique photo above. When you add future check-ins, IRON shows your Day 1 vs Today transformation side-by-side and scans your progress privately with 1–4 coaching points.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.secondaryText
                                )
                            }
                        }
                    } else {
                        val day1 = vaultPhotos.first()
                        val latest = if (vaultPhotos.size >= 2) vaultPhotos.last() else null

                        item {
                            IronCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = if (latest != null) "Day ${day1.dayNumber} vs Day ${latest.dayNumber}" else "Day 1 Baseline",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = colors.primaryText
                                        )
                                        Text(
                                            text = if (latest != null) {
                                                val delta = latest.weightKg - day1.weightKg
                                                "Weight change: ${String.format(Locale.US, "%+.1f", delta)} kg"
                                            } else {
                                                "Add a second photo later to unlock Day 1 vs Today comparison"
                                            },
                                            fontFamily = IronMonoFont,
                                            fontSize = 12.sp,
                                            color = colors.goldDeep
                                        )
                                    }
                                    IronBadge(text = "PRIVATE")
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                if (latest != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        VaultPhotoCompareTile(
                                            photo = day1,
                                            badgeText = "DAY ${day1.dayNumber}",
                                            highlightGold = false,
                                            modifier = Modifier.weight(1f)
                                        )
                                        VaultPhotoCompareTile(
                                            photo = latest,
                                            badgeText = "DAY ${latest.dayNumber}",
                                            highlightGold = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                } else {
                                    VaultPhotoCompareTile(
                                        photo = day1,
                                        badgeText = "DAY 1",
                                        highlightGold = true,
                                        modifier = Modifier.fillMaxWidth(0.62f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                IronPrimaryButton(
                                    text = if (bodyScanState is BodyScanUiState.Scanning) {
                                        "Scanning Physique..."
                                    } else {
                                        "Private Body Scan (1–4 Insights)"
                                    },
                                    loading = bodyScanState is BodyScanUiState.Scanning,
                                    testTag = "vault_ai_scan_button",
                                    onClick = { onScanVaultWithAi(day1, latest) }
                                )

                                if (latest != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    IronSecondaryButton(
                                        text = "Share Day ${day1.dayNumber} vs Day ${latest.dayNumber} to IRON Arena",
                                        testTag = "vault_share_transformation_button",
                                        onClick = { onShareVaultTransformation(day1, latest) }
                                    )
                                }
                            }
                        }

                        // Private Body Scan Results Card (1, 2, 3, 4 — Only visible inside unlocked vault!)
                        item {
                            IronCard(
                                containerColor = colors.surface,
                                borderColor = if (bodyScanState is BodyScanUiState.Ready) colors.goldBorder else colors.border
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IronIcon(IronIconType.BODY_SCALE, "Private Body Scan", size = 18.dp, tint = IronGold)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Private Progress Scan", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                                    }
                                    IronBadge(text = "ONLY YOU")
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                when (bodyScanState) {
                                    is BodyScanUiState.Idle -> {
                                        Text(
                                            text = "Tap \"Private Body Scan\" above to analyze your physique photos and receive 4 short numbered observations (1, 2, 3, 4) covering waist, symmetry, shoulders, and next training focus.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.secondaryText
                                        )
                                    }

                                    is BodyScanUiState.Scanning -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = colors.primaryText
                                            )
                                            Text(
                                                text = "Analyzing waist definition, shoulders, posture & symmetry...",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.secondaryText
                                            )
                                        }
                                    }

                                    is BodyScanUiState.Error -> {
                                        Surface(
                                            color = colors.allergyBg,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, colors.allergyBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = bodyScanState.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.allergyRed,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }

                                    is BodyScanUiState.Ready -> {
                                        Text(
                                            text = bodyScanState.result.summary,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.primaryText
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            bodyScanState.result.insights.forEach { insight ->
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = colors.surfaceElevated,
                                                    border = BorderStroke(1.dp, colors.border),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(12.dp),
                                                        verticalAlignment = Alignment.Top
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(26.dp)
                                                                .clip(CircleShape)
                                                                .background(colors.buttonBg),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(
                                                                text = "${insight.index}",
                                                                fontFamily = IronMonoFont,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 12.sp,
                                                                color = colors.buttonFg
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.width(10.dp))
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = insight.title,
                                                                style = MaterialTheme.typography.titleSmall,
                                                                color = colors.primaryText
                                                            )
                                                            Spacer(modifier = Modifier.height(2.dp))
                                                            Text(
                                                                text = insight.detail,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = colors.secondaryText
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Full List of Private Local Photos
                        item {
                            Text(
                                text = "Private Vault History (${vaultPhotos.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.primaryText
                            )
                        }
                        items(vaultPhotos.reversed(), key = { it.id }) { photo ->
                            IronCard(contentPadding = PaddingValues(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AsyncImage(
                                        model = File(photo.filePath),
                                        contentDescription = "Private Day ${photo.dayNumber} photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Day ${photo.dayNumber} • ${photo.dateLabel}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.primaryText
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.1f kg", photo.weightKg),
                                            fontFamily = IronMonoFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = colors.primaryText
                                        )
                                        if (photo.note.isNotBlank()) {
                                            Text(
                                                text = photo.note,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.secondaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onDeleteVaultPhoto(photo.id) },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        IronIcon(IronIconType.TRASH, "Delete private photo", size = 18.dp, tint = colors.secondaryText)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    // Meal Detail & 1-Tap Swap Dialog (with Natural Food Color Palette)
    selectedMealDetail?.let { meal ->
        val isSwapping = swappingMealId == meal.id
        val palette = naturalMealPalette(meal, colors.isDark)
        AlertDialog(
            onDismissRequest = { selectedMealDetail = null },
            containerColor = colors.surface,
            title = {
                Column {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IronBadge(
                            text = meal.mealSlot,
                            containerColor = palette.bg,
                            contentColor = palette.accent,
                            borderColor = palette.border
                        )
                        IronBadge(text = palette.tag)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(meal.title, style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(meal.description, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
                    Surface(
                        color = palette.bg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${meal.calories} kcal • ${meal.proteinG}g P • ${meal.carbsG}g C • ${meal.fatsG}g F • +${meal.waterMl}ml H2O",
                            fontFamily = IronMonoFont,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    if (meal.ingredients.isNotEmpty()) {
                        Text("Ingredients", style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                        meal.ingredients.forEach { ing ->
                            Text("• $ing", style = MaterialTheme.typography.bodySmall, color = colors.primaryText)
                        }
                    }
                }
            },
            confirmButton = {
                IronPrimaryButton(
                    text = if (isSwapping) "Swapping..." else "Swap Meal (Identical Macros)",
                    loading = isSwapping,
                    onClick = {
                        onSwapMeal(meal)
                        selectedMealDetail = null
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { selectedMealDetail = null }) {
                    Text("Close", color = colors.secondaryText)
                }
            }
        )
    }

    // Custom Meal Builder Dialog
    if (showCustomMealDialog) {
        CustomMealDialog(
            onDismiss = { showCustomMealDialog = false },
            onSave = { slot, title, desc, kcal, p, c, f, waterMl, ingredients, eaten ->
                onAddCustomMeal(slot, title, desc, kcal, p, c, f, waterMl, ingredients, eaten)
                showCustomMealDialog = false
            }
        )
    }

    // Beverage Dialog (Monster, Milk, Water, Coffee, Shake, Custom)
    if (showDrinkDialog) {
        LogDrinkDialog(
            onDismiss = { showDrinkDialog = false },
            onLogBeverage = { name, vol, hyd, kcal, p, c, f, cat ->
                onLogBeverage(name, vol, hyd, kcal, p, c, f, cat)
                showDrinkDialog = false
            }
        )
    }

    // Progress Check-In Dialog with Zero-Permission Android Photo Picker
    if (showCheckInDialog) {
        ProgressCheckInDialog(
            initialWeightKg = profile.weightKg,
            onDismiss = { showCheckInDialog = false },
            onSave = { w, uri, note ->
                onAddProgressEntry(w, uri, note)
                showCheckInDialog = false
            }
        )
    }

    // IRON Vault PIN Setup / Unlock Dialog (Salted SHA-256 fallback)
    if (showVaultPinDialog) {
        VaultPinDialog(
            hasExistingPin = vaultStore.hasVaultPin(),
            onVerifyPin = { pin -> vaultStore.verifyVaultPin(pin) },
            onSetNewPin = { pin -> vaultStore.setVaultPin(pin) },
            onUnlocked = {
                vaultLockStatus = null
                vaultUnlocked = true
                showVaultPinDialog = false
            },
            onDismiss = { showVaultPinDialog = false }
        )
    }

    // Add Private Vault Photo Dialog (Zero-Permission Android Photo Picker -> Copied to App-Private Sandbox)
    if (showAddVaultPhotoDialog) {
        AddPrivateVaultPhotoDialog(
            initialWeightKg = profile.weightKg,
            nextDayNumber = (vaultPhotos.lastOrNull()?.dayNumber ?: 0) + 1,
            onDismiss = { showAddVaultPhotoDialog = false },
            onSave = { uri, weightKg, note ->
                onImportVaultPhoto(uri, weightKg, note)
                showAddVaultPhotoDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomMealDialog(
    onDismiss: () -> Unit,
    onSave: (
        mealSlot: String,
        title: String,
        description: String,
        calories: Int,
        proteinG: Int,
        carbsG: Int,
        fatsG: Int,
        waterMl: Int,
        ingredients: List<String>,
        markEatenNow: Boolean
    ) -> Unit
) {
    val colors = LocalIronColors.current
    var selectedSlot by remember { mutableStateOf("Lunch") }
    var title by remember { mutableStateOf("") }
    var calories by remember { mutableStateOf("650") }
    var protein by remember { mutableStateOf("48") }
    var carbs by remember { mutableStateOf("72") }
    var fats by remember { mutableStateOf("18") }
    var waterMl by remember { mutableStateOf("220") }
    var ingredientsRaw by remember { mutableStateOf("") }
    var markEaten by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text("Build Custom Meal", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MEAL_SLOT_OPTIONS.forEach { slot ->
                        val sel = slot == selectedSlot
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (sel) colors.buttonBg else colors.surfaceElevated,
                            border = BorderStroke(1.dp, if (sel) colors.buttonBg else colors.border),
                            modifier = Modifier.clickable { selectedSlot = slot }
                        ) {
                            Text(
                                text = slot,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sel) colors.buttonFg else colors.primaryText,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    label = { Text("Meal Name") },
                    placeholder = { Text("e.g. Chicken, Jasmine Rice & Avocado") },
                    singleLine = true,
                    colors = ironTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = calories,
                        onValueChange = { calories = it.filter(Char::isDigit).take(4) },
                        label = { Text("kcal") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = ironTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = waterMl,
                        onValueChange = { waterMl = it.filter(Char::isDigit).take(4) },
                        label = { Text("Food Water ml") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = ironTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = protein,
                        onValueChange = { protein = it.filter(Char::isDigit).take(3) },
                        label = { Text("P (g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = ironTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = carbs,
                        onValueChange = { carbs = it.filter(Char::isDigit).take(3) },
                        label = { Text("C (g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = ironTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fats,
                        onValueChange = { fats = it.filter(Char::isDigit).take(3) },
                        label = { Text("F (g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = ironTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = ingredientsRaw,
                    onValueChange = { ingredientsRaw = it.take(120) },
                    label = { Text("Ingredients (comma separated)") },
                    placeholder = { Text("200g chicken, 180g rice, spinach") },
                    singleLine = true,
                    colors = ironTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mark eaten now (+water to hydration)",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.primaryText
                    )
                    Switch(
                        checked = markEaten,
                        onCheckedChange = { markEaten = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.buttonFg,
                            checkedTrackColor = colors.buttonBg
                        )
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (title.isNotBlank()) {
                        val ingredients = ingredientsRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }
                        onSave(
                            selectedSlot,
                            title.trim(),
                            "Custom meal • Auto-tracks macros & natural food hydration.",
                            calories.toIntOrNull() ?: 500,
                            protein.toIntOrNull() ?: 35,
                            carbs.toIntOrNull() ?: 55,
                            fats.toIntOrNull() ?: 15,
                            waterMl.toIntOrNull() ?: 200,
                            ingredients,
                            markEaten
                        )
                    }
                }
            ) {
                Text("Save Meal", color = colors.primaryText, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.secondaryText)
            }
        }
    )
}

@Composable
private fun MacroPillStat(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = LocalIronColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
            Text(value, fontFamily = IronMonoFont, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.primaryText)
        }
    }
}

@Composable
private fun ComparisonPhotoTile(entry: ProgressEntry, tag: String, modifier: Modifier = Modifier) {
    val colors = LocalIronColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.8f)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, colors.border, RoundedCornerShape(12.dp))
        ) {
            AsyncImage(
                model = Uri.parse(entry.photoUri),
                contentDescription = "$tag progress photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                color = colors.buttonBg.copy(alpha = 0.85f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.buttonFg,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        Text(
            text = "${entry.dateLabel} • ${String.format(Locale.US, "%.1f", entry.weightKg)} kg",
            fontFamily = IronMonoFont,
            fontSize = 11.sp,
            color = colors.secondaryText
        )
    }
}

@Composable
private fun ProgressCheckInDialog(
    initialWeightKg: Double,
    onDismiss: () -> Unit,
    onSave: (weightKg: Double, photoUri: String?, note: String) -> Unit
) {
    val colors = LocalIronColors.current
    val context = LocalContext.current
    var weightText by remember { mutableStateOf(String.format(Locale.US, "%.1f", initialWeightKg)) }
    var noteText by remember { mutableStateOf("") }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            selectedPhotoUri = uri
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Log Body Check-In", style = MaterialTheme.typography.titleLarge, color = colors.primaryText) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                    label = { Text("Body Weight (kg)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = ironTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it.take(120) },
                    label = { Text("Note (Optional)") },
                    placeholder = { Text("Morning fasted check-in") },
                    singleLine = true,
                    colors = ironTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                IronSecondaryButton(
                    text = if (selectedPhotoUri != null) "Photo Attached • Change" else "Attach Progress Photo",
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val w = (weightText.toDoubleOrNull() ?: initialWeightKg).coerceIn(25.0, 350.0)
                    onSave(w, selectedPhotoUri?.toString(), noteText)
                }
            ) {
                Text("Save Entry", color = colors.primaryText, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.secondaryText)
            }
        }
    )
}

@Composable
private fun VaultPhotoCompareTile(
    photo: PrivateVaultPhoto,
    badgeText: String,
    highlightGold: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalIronColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.76f)
                .clip(RoundedCornerShape(12.dp))
                .border(
                    width = if (highlightGold) 1.5.dp else 1.dp,
                    color = if (highlightGold) IronGold else colors.border,
                    shape = RoundedCornerShape(12.dp)
                )
        ) {
            AsyncImage(
                model = File(photo.filePath),
                contentDescription = "$badgeText private body photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                color = if (highlightGold) IronGold else IronJetBlack.copy(alpha = 0.86f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = badgeText,
                    fontFamily = IronMonoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = if (highlightGold) IronJetBlack else IronWhite,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }
        Text(
            text = "${photo.dateLabel} • ${String.format(Locale.US, "%.1f", photo.weightKg)} kg",
            fontFamily = IronMonoFont,
            fontSize = 11.sp,
            color = colors.secondaryText
        )
    }
}

@Composable
private fun VaultPinDialog(
    hasExistingPin: Boolean,
    onVerifyPin: (String) -> Boolean,
    onSetNewPin: (String) -> Unit,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalIronColors.current
    var pinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text(
                text = if (hasExistingPin) "Enter IRON Vault PIN" else "Create IRON Vault PIN",
                style = MaterialTheme.typography.titleLarge,
                color = colors.primaryText
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (hasExistingPin) {
                        "Enter your 4–6 digit PIN to unlock your on-device body photos."
                    } else {
                        "Set a 4–6 digit PIN as a secure local lock alongside Face Scan / Phone PIN."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = {
                        pinInput = it.filter(Char::isDigit).take(6)
                        errorMsg = null
                    },
                    label = { Text("Vault PIN (4–6 digits)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = ironTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_pin_input")
                )
                if (!hasExistingPin) {
                    OutlinedTextField(
                        value = confirmPinInput,
                        onValueChange = {
                            confirmPinInput = it.filter(Char::isDigit).take(6)
                            errorMsg = null
                        },
                        label = { Text("Confirm Vault PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        colors = ironTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vault_pin_confirm_input")
                    )
                }
                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.allergyRed
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (hasExistingPin) {
                        if (onVerifyPin(pinInput)) {
                            pinInput = ""
                            onUnlocked()
                        } else {
                            errorMsg = "Incorrect PIN. Please try again."
                        }
                    } else {
                        when {
                            pinInput.length < 4 -> errorMsg = "PIN must be at least 4 digits."
                            pinInput != confirmPinInput -> errorMsg = "PINs do not match."
                            else -> {
                                onSetNewPin(pinInput)
                                pinInput = ""
                                confirmPinInput = ""
                                onUnlocked()
                            }
                        }
                    }
                }
            ) {
                Text(
                    text = if (hasExistingPin) "Unlock" else "Save & Unlock",
                    color = colors.primaryText,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.secondaryText)
            }
        }
    )
}

@Composable
private fun AddPrivateVaultPhotoDialog(
    initialWeightKg: Double,
    nextDayNumber: Int,
    onDismiss: () -> Unit,
    onSave: (uri: Uri, weightKg: Double, note: String) -> Unit
) {
    val colors = LocalIronColors.current
    var weightText by remember { mutableStateOf(String.format(Locale.US, "%.1f", initialWeightKg)) }
    var noteText by remember { mutableStateOf("") }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) selectedUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Column {
                IronBadge(text = "DAY $nextDayNumber • LOCAL SANDBOX")
                Spacer(modifier = Modifier.height(6.dp))
                Text("Save Private Body Photo", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Copied securely inside IRON's private phone storage and automatically scanned for 1–4 progress insights.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                    label = { Text("Current Weight (kg)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = ironTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it.take(100) },
                    label = { Text("Private Note (Optional)") },
                    placeholder = { Text("Morning fasted • natural lighting") },
                    singleLine = true,
                    colors = ironTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                IronSecondaryButton(
                    text = if (selectedUri != null) "Private Photo Selected • Change" else "Choose Private Photo",
                    onClick = {
                        picker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = selectedUri != null,
                onClick = {
                    val uri = selectedUri ?: return@TextButton
                    val w = (weightText.toDoubleOrNull() ?: initialWeightKg).coerceIn(25.0, 350.0)
                    onSave(uri, w, noteText.trim())
                }
            ) {
                Text(
                    text = "Save Privately",
                    color = if (selectedUri != null) colors.primaryText else colors.secondaryText,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.secondaryText)
            }
        }
    )
}
