package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.credentials.CredentialManager
import com.example.auth.attemptAutoSignIn
import com.example.auth.onFederatedOAuthClicked
import com.example.auth.onGoogleSignInClicked
import com.example.data.ActivityLevelOption
import com.example.data.GenderOption
import com.example.data.GoalPhase
import com.example.data.calculateDailyTargets
import com.example.ui.components.IronAnvilEmblem
import com.example.ui.components.IronPrimaryButton
import com.example.ui.components.IronSegmentedControl
import com.example.ui.components.IronStepProgressBar
import com.example.ui.theme.IronAllergyRed
import com.example.ui.theme.IronAllergyRedBg
import com.example.ui.theme.IronAllergyRedBorder
import com.example.ui.theme.IronBorder
import com.example.ui.theme.IronJetBlack
import com.example.ui.theme.IronMonoFont
import com.example.ui.theme.IronMutedText
import com.example.ui.theme.IronOffWhite
import com.example.ui.theme.IronSurfaceSubtle
import com.example.ui.theme.IronWhite
import java.util.Locale

import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.auth.signOutIronUser
import com.example.data.EmailCodePurpose
import com.example.data.EmailDispatchResult
import com.example.data.IronDeviceBridge
import com.example.data.PrivateBodyVaultStore
import com.example.data.ResendEmailService
import com.example.data.isLikelyRealEmail
import com.example.ui.components.IronBmiMeter
import com.example.ui.components.IronIcon
import com.example.ui.components.IronIconType
import com.example.ui.components.IronSecondaryButton
import com.example.ui.theme.IronGold
import com.example.ui.theme.IronGoldDeep
import com.example.ui.theme.IronGoldTint
import kotlinx.coroutines.launch

private val PRESET_ALLERGIES = listOf(
    "Nut Allergy",
    "Lactose-Free",
    "Gluten-Free",
    "Shellfish",
    "Egg-Free",
    "Soy-Free"
)

private enum class AuthStage {
    WELCOME,
    REGISTER,
    CODE_VERIFY,
    SIGN_IN,
    TWO_FA_VERIFY,
    FORGOT_PASSWORD_EMAIL,
    FORGOT_PASSWORD_CODE,
    FORGOT_PASSWORD_NEW_PWD
}

/**
 * Clean Editorial Auth flow (Email OR Phone switch on top, ZERO forced Google Sign-In popups):
 * - Welcome -> Register / Sign In
 * - Top Email | Phone switch directly above the credential field
 * - Email mode: Resend 6-digit verification email (+ preview admin code 000000)
 * - Phone mode: Instant 6-digit Android system notification (+ preview admin code 000000)
 * - Optional "Continue with Google (Cloud Sync)" secondary button at the bottom
 */
@Composable
fun IronAuthScreen(
    onAuthSuccess: (prefilledName: String, prefilledPhone: String, prefilledEmail: String, isNewRegistration: Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val vaultStore = remember(context) { PrivateBodyVaultStore(context.applicationContext) }
    val deviceBridge = remember(context) { IronDeviceBridge(context.applicationContext) }

    var stage by remember { mutableStateOf(AuthStage.WELCOME) }
    // 0 = Email, 1 = Phone (switch right on top of Sign In & Register!)
    var authChannelTab by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var isSendingCode by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successNotice by remember { mutableStateOf<String?>(null) }
    var dispatchStatusNote by remember { mutableStateOf<String?>(null) }
    var previewAdminActive by remember { mutableStateOf(!ResendEmailService.isConfigured()) }
    var latestPhoneCodeHint by remember { mutableStateOf<String?>(null) }

    // Pending phone notification request when asking POST_NOTIFICATIONS runtime permission
    var pendingPhoneDispatch by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        pendingPhoneDispatch?.invoke()
        pendingPhoneDispatch = null
    }

    // Register fields (Screen 02)
    var fullName by remember { mutableStateOf("") }
    var regEmail by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regConfirmPassword by remember { mutableStateOf("") }
    var regPhone by remember { mutableStateOf(vaultStore.lastKnownPhone()) }
    var showRegPwd by remember { mutableStateOf(false) }
    var showRegConfirmPwd by remember { mutableStateOf(false) }
    var verifyCodeInput by remember { mutableStateOf("") }
    var verifyIsPhoneMode by remember { mutableStateOf(false) }
    var verifyFromRegister by remember { mutableStateOf(true) }
    var verifyTargetDisplay by remember { mutableStateOf("") }

    // Sign In fields (Screen 03)
    var signInEmail by remember { mutableStateOf(vaultStore.lastKnownEmail()) }
    var signInPhone by remember { mutableStateOf(vaultStore.lastKnownPhone()) }
    var signInPassword by remember { mutableStateOf("") }
    var showSignInPwd by remember { mutableStateOf(false) }

    // 2FA Verification Code state (only triggered when enabled in Settings)
    var twoFaInput by remember { mutableStateOf("") }
    var twoFaTarget by remember { mutableStateOf("") }
    var pendingName by remember { mutableStateOf("") }
    var pendingPhone by remember { mutableStateOf("") }
    var pendingEmail by remember { mutableStateOf("") }

    // 3-Step Password Reset state (Email -> 6-Digit Code -> 2x New Password)
    var resetEmail by remember { mutableStateOf("") }
    var resetCodeInput by remember { mutableStateOf("") }
    var resetNewPassword by remember { mutableStateOf("") }
    var resetConfirmPassword by remember { mutableStateOf("") }
    var showResetNewPwd by remember { mutableStateOf(false) }
    var showResetConfirmPwd by remember { mutableStateOf(false) }

    BackHandler(enabled = stage != AuthStage.WELCOME) {
        errorMessage = null
        dispatchStatusNote = null
        latestPhoneCodeHint = null
        stage = when (stage) {
            AuthStage.TWO_FA_VERIFY -> AuthStage.SIGN_IN
            AuthStage.CODE_VERIFY -> if (verifyFromRegister) AuthStage.REGISTER else AuthStage.SIGN_IN
            AuthStage.FORGOT_PASSWORD_EMAIL -> AuthStage.SIGN_IN
            AuthStage.FORGOT_PASSWORD_CODE -> AuthStage.FORGOT_PASSWORD_EMAIL
            AuthStage.FORGOT_PASSWORD_NEW_PWD -> AuthStage.FORGOT_PASSWORD_CODE
            else -> AuthStage.WELCOME
        }
    }

    fun finishEmailOrPhoneSignIn(
        method: String,
        email: String,
        phone: String,
        name: String,
        isNewRegistration: Boolean
    ) {
        val session = vaultStore.saveVerifiedLocalSession(
            method = method,
            email = email,
            phone = phone,
            displayName = name,
            isNewRegistration = isNewRegistration
        )
        onAuthSuccess(session.displayName, session.phone, session.email, isNewRegistration)
    }

    fun launchOptionalGoogleSignIn(
        nameToCarry: String,
        phoneToCarry: String,
        emailToCarry: String,
        fromRegister: Boolean
    ) {
        errorMessage = null
        isLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                if (emailToCarry.isNotBlank()) vaultStore.registerEmailInDirectory(emailToCarry)
                onAuthSuccess(nameToCarry.trim(), phoneToCarry.trim(), emailToCarry.trim(), fromRegister)
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
            }
        )
    }

    fun launchFederatedSocialAuth(
        providerId: String,
        providerDisplayName: String,
        nameToCarry: String,
        phoneToCarry: String,
        emailToCarry: String,
        fromRegister: Boolean
    ) {
        errorMessage = null
        isLoading = true
        onFederatedOAuthClicked(
            context = context,
            providerId = providerId,
            providerDisplayName = providerDisplayName,
            onAuthSuccess = {
                isLoading = false
                if (emailToCarry.isNotBlank()) vaultStore.registerEmailInDirectory(emailToCarry)
                onAuthSuccess(nameToCarry.trim(), phoneToCarry.trim(), emailToCarry.trim(), fromRegister)
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
            }
        )
    }

    fun dispatchPhoneOtpWithNotification(
        targetPhone: String,
        fromRegister: Boolean
    ) {
        val cleanPhone = vaultStore.sanitizePhoneNumber(targetPhone)
        if (!vaultStore.isLikelyPhoneNumber(cleanPhone)) {
            errorMessage = "Enter a valid phone number (7–15 digits, e.g. +1 555 014 2890)."
            return
        }
        errorMessage = null
        dispatchStatusNote = null
        val trigger: () -> Unit = {
            val code = vaultStore.issueEmailCode(EmailCodePurpose.PHONE_OTP)
            deviceBridge.postOtpNotification(code = code, targetLabel = cleanPhone)
            deviceBridge.pulseHaptic(heavy = false)
            verifyIsPhoneMode = true
            verifyFromRegister = fromRegister
            verifyTargetDisplay = cleanPhone
            verifyCodeInput = ""
            previewAdminActive = true
            latestPhoneCodeHint = code
            dispatchStatusNote = "6-digit code sent via phone notification to $cleanPhone"
            stage = AuthStage.CODE_VERIFY
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingPhoneDispatch = trigger
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            trigger()
        }
    }

    fun dispatchResendCode(
        targetEmail: String,
        purpose: EmailCodePurpose,
        onDispatched: () -> Unit = {}
    ) {
        errorMessage = null
        dispatchStatusNote = null
        latestPhoneCodeHint = null
        isSendingCode = true
        val generatedCode = vaultStore.issueEmailCode(purpose)
        scope.launch {
            val result = ResendEmailService.sendVerificationCode(
                recipientEmail = targetEmail,
                purpose = purpose,
                sixDigitCode = generatedCode
            )
            isSendingCode = false
            when (result) {
                is EmailDispatchResult.SentViaResend -> {
                    previewAdminActive = false
                    dispatchStatusNote = "6-digit code sent via Resend to ${targetEmail.trim()}"
                    onDispatched()
                }
                is EmailDispatchResult.PreviewAdminMode -> {
                    previewAdminActive = true
                    dispatchStatusNote = "Preview mode active — check notification or use admin code ${result.adminCode}"
                    deviceBridge.postOtpNotification(code = result.adminCode, targetLabel = targetEmail.trim())
                    onDispatched()
                }
                is EmailDispatchResult.Failed -> {
                    errorMessage = result.message
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(IronWhite)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = stage,
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxSize(),
            label = "iron_auth_stage"
        ) { currentStage ->
            when (currentStage) {
                AuthStage.WELCOME -> {
                    // SCREEN 01 | Welcome & Splash (Crisp white editorial canvas)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 28.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.weight(1.15f))

                        IronAnvilEmblem(size = 56.dp, inverted = false)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "IRON",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            letterSpacing = 5.sp,
                            color = IronJetBlack
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "FORGE YOUR BODY.\nFUEL YOUR POTENTIAL.",
                            style = MaterialTheme.typography.labelMedium.copy(
                                lineHeight = 18.sp,
                                letterSpacing = 1.2.sp
                            ),
                            color = IronMutedText,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.weight(1.25f))

                        IronPrimaryButton(
                            text = "Register Account",
                            testTag = "auth_open_register_button",
                            onClick = {
                                errorMessage = null
                                stage = AuthStage.REGISTER
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        IronSecondaryButton(
                            text = "Sign In",
                            testTag = "auth_open_signin_button",
                            onClick = {
                                errorMessage = null
                                stage = AuthStage.SIGN_IN
                            }
                        )
                    }
                }

                AuthStage.REGISTER -> {
                    // SCREEN 02 | Register Account with Email | Phone Switch right on top!
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 26.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AuthGoBackButton(
                                onClick = {
                                    errorMessage = null
                                    stage = AuthStage.WELCOME
                                },
                                testTag = "register_go_back_button"
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            IronAnvilEmblem(size = 24.dp, inverted = false)
                        }

                        Text(
                            text = "Register Account",
                            style = MaterialTheme.typography.headlineLarge,
                            color = IronJetBlack
                        )
                        Text(
                            text = if (authChannelTab == 0) {
                                "Create your IRON account with Email and a 6-digit verification code."
                            } else {
                                "Register with your Phone number — we will send a 6-digit notification code."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = IronMutedText
                        )

                        // Email | Phone Switch right on top of credential entry
                        IronSegmentedControl(
                            options = listOf("Email", "Phone"),
                            selectedIndex = authChannelTab,
                            onSelect = {
                                authChannelTab = it
                                errorMessage = null
                            }
                        )

                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it.take(50) },
                            label = { Text("Full Name") },
                            placeholder = { Text("Alex K.") },
                            singleLine = true,
                            colors = ironTextFieldColors(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_name_input")
                        )

                        if (authChannelTab == 0) {
                            OutlinedTextField(
                                value = regEmail,
                                onValueChange = { regEmail = it.take(80) },
                                label = { Text("Email") },
                                placeholder = { Text("athlete@iron.app") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                colors = ironTextFieldColors(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_email_input")
                            )

                            OutlinedTextField(
                                value = regPassword,
                                onValueChange = { regPassword = it.take(64) },
                                label = { Text("Password") },
                                singleLine = true,
                                visualTransformation = if (showRegPwd) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                trailingIcon = {
                                    IconButton(onClick = { showRegPwd = !showRegPwd }) {
                                        IronIcon(
                                            type = if (showRegPwd) IronIconType.EYE_OFF else IronIconType.EYE,
                                            contentDescription = "Toggle password visibility",
                                            size = 19.dp,
                                            tint = IronMutedText
                                        )
                                    }
                                },
                                colors = ironTextFieldColors(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_password_input")
                            )

                            OutlinedTextField(
                                value = regConfirmPassword,
                                onValueChange = { regConfirmPassword = it.take(64) },
                                label = { Text("Confirm Password") },
                                singleLine = true,
                                visualTransformation = if (showRegConfirmPwd) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                trailingIcon = {
                                    IconButton(onClick = { showRegConfirmPwd = !showRegConfirmPwd }) {
                                        IronIcon(
                                            type = if (showRegConfirmPwd) IronIconType.EYE_OFF else IronIconType.EYE,
                                            contentDescription = "Toggle confirm password visibility",
                                            size = 19.dp,
                                            tint = IronMutedText
                                        )
                                    }
                                },
                                colors = ironTextFieldColors(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_confirm_password_input")
                            )

                            OutlinedTextField(
                                value = regPhone,
                                onValueChange = { regPhone = it.take(24) },
                                label = { Text("Phone Number (Optional)") },
                                placeholder = { Text("+1 555 014 2890") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                colors = ironTextFieldColors(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_phone_input")
                            )
                        } else {
                            OutlinedTextField(
                                value = regPhone,
                                onValueChange = { regPhone = it.take(24) },
                                label = { Text("Phone Number") },
                                placeholder = { Text("+1 555 014 2890") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                colors = ironTextFieldColors(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_phone_primary_input")
                            )
                        }

                        if (!errorMessage.isNullOrBlank()) {
                            AuthErrorBanner(errorMessage!!)
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        IronPrimaryButton(
                            text = if (isSendingCode) "Sending 6-Digit Code..." else "Send Verification Code",
                            loading = isSendingCode,
                            testTag = "register_continue_button",
                            onClick = {
                                if (fullName.trim().length < 2) {
                                    errorMessage = "Please enter your full name."
                                    return@IronPrimaryButton
                                }
                                if (authChannelTab == 0) {
                                    when {
                                        regEmail.trim().isEmpty() -> errorMessage = "Email address is required."
                                        !isLikelyRealEmail(regEmail) -> errorMessage = "Please enter a real, valid email address."
                                        regPassword.length < 6 -> errorMessage = "Password must be at least 6 characters."
                                        regPassword != regConfirmPassword -> errorMessage = "Passwords do not match."
                                        else -> {
                                            vaultStore.saveAccountPassword(regEmail.trim(), regPassword)
                                            regPassword = ""
                                            regConfirmPassword = ""
                                            verifyIsPhoneMode = false
                                            verifyFromRegister = true
                                            verifyTargetDisplay = regEmail.trim()
                                            verifyCodeInput = ""
                                            dispatchResendCode(
                                                targetEmail = regEmail.trim(),
                                                purpose = EmailCodePurpose.REGISTER_VERIFY
                                            ) {
                                                stage = AuthStage.CODE_VERIFY
                                            }
                                        }
                                    }
                                } else {
                                    dispatchPhoneOtpWithNotification(
                                        targetPhone = regPhone,
                                        fromRegister = true
                                    )
                                }
                            }
                        )

                        SocialAuthProvidersSection(
                            label = "OR REGISTER WITH",
                            enabled = !isLoading && !isSendingCode,
                            onGoogleClick = {
                                launchOptionalGoogleSignIn(fullName, regPhone, regEmail, fromRegister = true)
                            },
                            onFacebookClick = {
                                launchFederatedSocialAuth("facebook.com", "Facebook", fullName, regPhone, regEmail, fromRegister = true)
                            },
                            onGitHubClick = {
                                launchFederatedSocialAuth("github.com", "GitHub", fullName, regPhone, regEmail, fromRegister = true)
                            },
                            tagPrefix = "register"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Already have an account?", style = MaterialTheme.typography.bodySmall, color = IronMutedText)
                            TextButton(onClick = {
                                errorMessage = null
                                successNotice = null
                                stage = AuthStage.SIGN_IN
                            }) {
                                Text("Sign In", style = MaterialTheme.typography.labelLarge, color = IronJetBlack)
                            }
                        }
                    }
                }

                AuthStage.CODE_VERIFY -> {
                    // Unified 6-Digit Verification Step (Resend Email OR Phone Notification)
                    val activePurpose = if (verifyIsPhoneMode) EmailCodePurpose.PHONE_OTP else EmailCodePurpose.REGISTER_VERIFY
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 26.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AuthGoBackButton(
                                onClick = {
                                    errorMessage = null
                                    dispatchStatusNote = null
                                    stage = if (verifyFromRegister) AuthStage.REGISTER else AuthStage.SIGN_IN
                                },
                                testTag = "verify_code_go_back_button"
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            IronAnvilEmblem(size = 24.dp, inverted = false)
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            IronIcon(
                                type = if (verifyIsPhoneMode) IronIconType.BELL else IronIconType.EMAIL,
                                contentDescription = "Verify code",
                                size = 24.dp,
                                tint = IronJetBlack
                            )
                            Text(
                                text = if (verifyIsPhoneMode) "Verify Phone Code" else "Verify Your Email",
                                style = MaterialTheme.typography.headlineLarge,
                                color = IronJetBlack
                            )
                        }
                        Text(
                            text = if (verifyIsPhoneMode) {
                                "We posted a 6-digit verification notification for $verifyTargetDisplay. Enter it below to enter IRON."
                            } else {
                                "Enter the 6-digit code sent via Resend to $verifyTargetDisplay to finish creating your account."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = IronMutedText
                        )

                        if (verifyIsPhoneMode && !latestPhoneCodeHint.isNullOrBlank()) {
                            Surface(
                                color = IronOffWhite,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, IronBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "NOTIFICATION CODE SENT",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IronMutedText
                                        )
                                        Text(
                                            text = "${latestPhoneCodeHint!!.take(3)} ${latestPhoneCodeHint!!.drop(3)}",
                                            fontFamily = IronMonoFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 22.sp,
                                            color = IronJetBlack
                                        )
                                    }
                                    TextButton(onClick = { verifyCodeInput = latestPhoneCodeHint.orEmpty() }) {
                                        Text("Auto-Fill", fontWeight = FontWeight.Bold, color = IronJetBlack)
                                    }
                                }
                            }
                        } else if (previewAdminActive) {
                            AdminPreviewCodeCard(
                                onAutoFill = { verifyCodeInput = ResendEmailService.PREVIEW_ADMIN_CODE }
                            )
                        } else if (!dispatchStatusNote.isNullOrBlank()) {
                            AuthStatusBanner(dispatchStatusNote!!)
                        }

                        OutlinedTextField(
                            value = verifyCodeInput,
                            onValueChange = { verifyCodeInput = it.filter(Char::isDigit).take(6) },
                            label = { Text("6-Digit Verification Code") },
                            placeholder = { Text("000000") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = ironTextFieldColors(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_verify_code_input")
                        )

                        if (!errorMessage.isNullOrBlank()) {
                            AuthErrorBanner(errorMessage!!)
                        }

                        IronPrimaryButton(
                            text = if (verifyFromRegister) "Verify & Create Account" else "Verify & Sign In",
                            loading = isLoading,
                            testTag = "verify_code_submit_button",
                            onClick = {
                                val lockoutSec = vaultStore.otpLockoutRemainingSeconds(activePurpose)
                                if (lockoutSec > 0) {
                                    errorMessage = "Too many wrong attempts. Try again in ${lockoutSec}s."
                                    return@IronPrimaryButton
                                }
                                val ok = vaultStore.verifyEmailCode(
                                    purpose = activePurpose,
                                    inputCode = verifyCodeInput,
                                    allowPreviewAdminCode = verifyIsPhoneMode || !ResendEmailService.isConfigured()
                                )
                                if (ok) {
                                    errorMessage = null
                                    latestPhoneCodeHint = null
                                    if (verifyIsPhoneMode) {
                                        finishEmailOrPhoneSignIn(
                                            method = "phone",
                                            email = regEmail.trim(),
                                            phone = verifyTargetDisplay,
                                            name = fullName.trim(),
                                            isNewRegistration = verifyFromRegister
                                        )
                                    } else {
                                        finishEmailOrPhoneSignIn(
                                            method = "email",
                                            email = verifyTargetDisplay,
                                            phone = regPhone.trim(),
                                            name = fullName.trim(),
                                            isNewRegistration = verifyFromRegister
                                        )
                                    }
                                } else {
                                    val rem = vaultStore.otpLockoutRemainingSeconds(activePurpose)
                                    errorMessage = if (rem > 0) {
                                        "Too many failed attempts. Locked for ${rem}s for security."
                                    } else {
                                        "Invalid or expired 6-digit code. Check your notification/email or tap Resend."
                                    }
                                }
                            }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    errorMessage = null
                                    stage = if (verifyFromRegister) AuthStage.REGISTER else AuthStage.SIGN_IN
                                }
                            ) {
                                Text(
                                    text = if (verifyIsPhoneMode) "Change Phone" else "Change Email",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = IronMutedText
                                )
                            }
                            TextButton(
                                enabled = !isSendingCode,
                                onClick = {
                                    if (verifyIsPhoneMode) {
                                        dispatchPhoneOtpWithNotification(verifyTargetDisplay, verifyFromRegister)
                                    } else {
                                        dispatchResendCode(verifyTargetDisplay, EmailCodePurpose.REGISTER_VERIFY)
                                    }
                                },
                                modifier = Modifier.testTag("register_resend_code_button")
                            ) {
                                Text(
                                    text = if (isSendingCode) "Sending..." else "Resend 6-Digit Code",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = IronJetBlack
                                )
                            }
                        }
                    }
                }

                AuthStage.SIGN_IN -> {
                    // SCREEN 03 | Sign In with Email | Phone Switch right on top (NO forced Google popup!)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 26.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AuthGoBackButton(
                                onClick = {
                                    errorMessage = null
                                    successNotice = null
                                    stage = AuthStage.WELCOME
                                },
                                testTag = "signin_go_back_button"
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            IronAnvilEmblem(size = 24.dp, inverted = false)
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Sign In",
                            style = MaterialTheme.typography.headlineLarge,
                            color = IronJetBlack
                        )
                        Text(
                            text = if (authChannelTab == 0) {
                                "Sign in with your Email & password. No Google popup required."
                            } else {
                                "Sign in with your Phone number using an instant 6-digit notification code."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = IronMutedText
                        )

                        // Email | Phone Switch right on top of the Email input!
                        IronSegmentedControl(
                            options = listOf("Email", "Phone"),
                            selectedIndex = authChannelTab,
                            onSelect = {
                                authChannelTab = it
                                errorMessage = null
                            }
                        )

                        if (!successNotice.isNullOrBlank()) {
                            AuthStatusBanner(successNotice!!)
                        }

                        if (authChannelTab == 0) {
                            OutlinedTextField(
                                value = signInEmail,
                                onValueChange = { signInEmail = it.take(80) },
                                label = { Text("Email") },
                                placeholder = { Text("athlete@iron.app") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                colors = ironTextFieldColors(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signin_email_input")
                            )

                            OutlinedTextField(
                                value = signInPassword,
                                onValueChange = { signInPassword = it.take(64) },
                                label = { Text("Password") },
                                singleLine = true,
                                visualTransformation = if (showSignInPwd) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                trailingIcon = {
                                    IconButton(onClick = { showSignInPwd = !showSignInPwd }) {
                                        IronIcon(
                                            type = if (showSignInPwd) IronIconType.EYE_OFF else IronIconType.EYE,
                                            contentDescription = "Toggle password visibility",
                                            size = 19.dp,
                                            tint = IronMutedText
                                        )
                                    }
                                },
                                colors = ironTextFieldColors(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signin_password_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        errorMessage = null
                                        successNotice = null
                                        dispatchStatusNote = null
                                        resetEmail = signInEmail.trim().ifBlank { vaultStore.lastKnownEmail() }
                                        resetCodeInput = ""
                                        resetNewPassword = ""
                                        resetConfirmPassword = ""
                                        stage = AuthStage.FORGOT_PASSWORD_EMAIL
                                    },
                                    modifier = Modifier.testTag("forgot_password_button")
                                ) {
                                    Text(
                                        text = "Forgot Password?",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = IronJetBlack
                                    )
                                }
                            }
                        } else {
                            OutlinedTextField(
                                value = signInPhone,
                                onValueChange = { signInPhone = it.take(24) },
                                label = { Text("Phone Number") },
                                placeholder = { Text("+1 555 014 2890") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                colors = ironTextFieldColors(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signin_phone_input")
                            )
                        }

                        if (!errorMessage.isNullOrBlank()) {
                            AuthErrorBanner(errorMessage!!)
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        IronPrimaryButton(
                            text = when {
                                isSendingCode -> "Sending Code..."
                                authChannelTab == 1 -> "Send 6-Digit Notification Code"
                                else -> "Sign In with Email"
                            },
                            loading = isSendingCode,
                            testTag = "signin_primary_button",
                            onClick = {
                                errorMessage = null
                                successNotice = null
                                if (authChannelTab == 1) {
                                    dispatchPhoneOtpWithNotification(
                                        targetPhone = signInPhone,
                                        fromRegister = false
                                    )
                                } else {
                                    val cleanEmail = signInEmail.trim()
                                    if (!isLikelyRealEmail(cleanEmail)) {
                                        errorMessage = "Enter a valid email address."
                                        return@IronPrimaryButton
                                    }
                                    if (signInPassword.length < 6) {
                                        errorMessage = "Enter your password (at least 6 characters)."
                                        return@IronPrimaryButton
                                    }
                                    if (vaultStore.hasSavedPassword(cleanEmail)) {
                                        if (!vaultStore.verifyAccountPassword(cleanEmail, signInPassword)) {
                                            errorMessage = "Incorrect password. Try again or tap Forgot Password?."
                                            return@IronPrimaryButton
                                        }
                                    } else {
                                        vaultStore.saveAccountPassword(cleanEmail, signInPassword)
                                    }
                                    signInPassword = ""
                                    if (vaultStore.isLocalTwoFactorEnabled()) {
                                        pendingName = ""
                                        pendingPhone = ""
                                        pendingEmail = cleanEmail
                                        twoFaInput = ""
                                        twoFaTarget = cleanEmail
                                        dispatchResendCode(cleanEmail, EmailCodePurpose.TWO_FACTOR_LOGIN) {
                                            stage = AuthStage.TWO_FA_VERIFY
                                        }
                                    } else {
                                        finishEmailOrPhoneSignIn(
                                            method = "email",
                                            email = cleanEmail,
                                            phone = "",
                                            name = "",
                                            isNewRegistration = false
                                        )
                                    }
                                }
                            }
                        )

                        SocialAuthProvidersSection(
                            label = "OR SIGN IN WITH",
                            enabled = !isLoading && !isSendingCode,
                            onGoogleClick = {
                                launchOptionalGoogleSignIn("", signInPhone, signInEmail, fromRegister = false)
                            },
                            onFacebookClick = {
                                launchFederatedSocialAuth("facebook.com", "Facebook", "", signInPhone, signInEmail, fromRegister = false)
                            },
                            onGitHubClick = {
                                launchFederatedSocialAuth("github.com", "GitHub", "", signInPhone, signInEmail, fromRegister = false)
                            },
                            tagPrefix = "signin"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("New to IRON?", style = MaterialTheme.typography.bodySmall, color = IronMutedText)
                            TextButton(onClick = {
                                errorMessage = null
                                successNotice = null
                                stage = AuthStage.REGISTER
                            }) {
                                Text("Register Account", style = MaterialTheme.typography.labelLarge, color = IronJetBlack)
                            }
                        }
                    }
                }

                AuthStage.TWO_FA_VERIFY -> {
                    // 2FA 6-Digit Verification Code Step (Sent via Resend when 2FA is enabled in Settings)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 26.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AuthGoBackButton(
                                onClick = {
                                    errorMessage = null
                                    dispatchStatusNote = null
                                    stage = AuthStage.SIGN_IN
                                },
                                testTag = "two_fa_go_back_button"
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            IronAnvilEmblem(size = 24.dp, inverted = false)
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "2FA Verification Code",
                            style = MaterialTheme.typography.headlineLarge,
                            color = IronJetBlack
                        )
                        Text(
                            text = "Enter the 6-digit security code sent to ${twoFaTarget.ifBlank { "your email" }} to finish signing in.",
                            style = MaterialTheme.typography.bodySmall,
                            color = IronMutedText
                        )

                        if (previewAdminActive) {
                            AdminPreviewCodeCard(
                                onAutoFill = { twoFaInput = ResendEmailService.PREVIEW_ADMIN_CODE }
                            )
                        } else if (!dispatchStatusNote.isNullOrBlank()) {
                            AuthStatusBanner(dispatchStatusNote!!)
                        }

                        OutlinedTextField(
                            value = twoFaInput,
                            onValueChange = { twoFaInput = it.filter(Char::isDigit).take(6) },
                            label = { Text("6-Digit 2FA Code") },
                            placeholder = { Text("000000") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = ironTextFieldColors(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("two_fa_code_input")
                        )

                        if (!errorMessage.isNullOrBlank()) {
                            AuthErrorBanner(errorMessage!!)
                        }

                        IronPrimaryButton(
                            text = "Verify & Sign In",
                            loading = isLoading,
                            testTag = "two_fa_verify_button",
                            onClick = {
                                val lockoutSec = vaultStore.otpLockoutRemainingSeconds(EmailCodePurpose.TWO_FACTOR_LOGIN)
                                if (lockoutSec > 0) {
                                    errorMessage = "Too many wrong attempts. Try again in ${lockoutSec}s."
                                    return@IronPrimaryButton
                                }
                                val ok = vaultStore.verifyEmailCode(
                                    purpose = EmailCodePurpose.TWO_FACTOR_LOGIN,
                                    inputCode = twoFaInput,
                                    allowPreviewAdminCode = !ResendEmailService.isConfigured()
                                )
                                if (ok) {
                                    errorMessage = null
                                    finishEmailOrPhoneSignIn(
                                        method = "email",
                                        email = pendingEmail.ifBlank { twoFaTarget },
                                        phone = pendingPhone,
                                        name = pendingName,
                                        isNewRegistration = false
                                    )
                                } else {
                                    errorMessage = "Invalid or expired 6-digit code. Tap Resend 6-Digit Code."
                                }
                            }
                        )

                        TextButton(
                            enabled = !isSendingCode,
                            onClick = {
                                val target = twoFaTarget.ifBlank { signInEmail.trim() }
                                dispatchResendCode(target, EmailCodePurpose.TWO_FACTOR_LOGIN)
                            },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .testTag("two_fa_resend_button")
                        ) {
                            Text(
                                text = if (isSendingCode) "Sending..." else "Resend 6-Digit Code",
                                color = IronJetBlack,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                AuthStage.FORGOT_PASSWORD_EMAIL -> {
                    // PASSWORD RESET STEP 1 | Enter email to receive 6-digit Resend code
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 26.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AuthGoBackButton(
                                onClick = {
                                    errorMessage = null
                                    stage = AuthStage.SIGN_IN
                                },
                                testTag = "reset_email_go_back_button"
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            IronAnvilEmblem(size = 24.dp, inverted = false)
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Reset Password",
                            style = MaterialTheme.typography.headlineLarge,
                            color = IronJetBlack
                        )
                        Text(
                            text = "Enter your account email and we will send a 6-digit verification code via Resend before you set a new password.",
                            style = MaterialTheme.typography.bodySmall,
                            color = IronMutedText
                        )

                        OutlinedTextField(
                            value = resetEmail,
                            onValueChange = { resetEmail = it.take(80) },
                            label = { Text("Account Email") },
                            placeholder = { Text("athlete@iron.app") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            colors = ironTextFieldColors(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reset_email_input")
                        )

                        if (!errorMessage.isNullOrBlank()) {
                            AuthErrorBanner(errorMessage!!)
                        }

                        IronPrimaryButton(
                            text = if (isSendingCode) "Sending 6-Digit Code..." else "Send 6-Digit Reset Code",
                            loading = isSendingCode,
                            testTag = "reset_send_code_button",
                            onClick = {
                                val clean = resetEmail.trim()
                                if (!isLikelyRealEmail(clean)) {
                                    errorMessage = "Please enter a valid email address."
                                    return@IronPrimaryButton
                                }
                                resetCodeInput = ""
                                dispatchResendCode(clean, EmailCodePurpose.PASSWORD_RESET) {
                                    stage = AuthStage.FORGOT_PASSWORD_CODE
                                }
                            }
                        )
                    }
                }

                AuthStage.FORGOT_PASSWORD_CODE -> {
                    // PASSWORD RESET STEP 2 | Enter 6-digit code first & verify before password fields appear
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 26.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AuthGoBackButton(
                                onClick = {
                                    errorMessage = null
                                    dispatchStatusNote = null
                                    stage = AuthStage.FORGOT_PASSWORD_EMAIL
                                },
                                testTag = "reset_code_go_back_button"
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            IronAnvilEmblem(size = 24.dp, inverted = false)
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Enter Reset Code",
                            style = MaterialTheme.typography.headlineLarge,
                            color = IronJetBlack
                        )
                        Text(
                            text = "Enter the 6-digit code sent to ${resetEmail.trim()}. Once verified, you will set your new password.",
                            style = MaterialTheme.typography.bodySmall,
                            color = IronMutedText
                        )

                        if (previewAdminActive) {
                            AdminPreviewCodeCard(
                                onAutoFill = { resetCodeInput = ResendEmailService.PREVIEW_ADMIN_CODE }
                            )
                        } else if (!dispatchStatusNote.isNullOrBlank()) {
                            AuthStatusBanner(dispatchStatusNote!!)
                        }

                        OutlinedTextField(
                            value = resetCodeInput,
                            onValueChange = { resetCodeInput = it.filter(Char::isDigit).take(6) },
                            label = { Text("6-Digit Reset Code") },
                            placeholder = { Text("000000") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = ironTextFieldColors(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reset_code_input")
                        )

                        if (!errorMessage.isNullOrBlank()) {
                            AuthErrorBanner(errorMessage!!)
                        }

                        IronPrimaryButton(
                            text = "Verify Code & Continue",
                            testTag = "reset_verify_code_button",
                            onClick = {
                                val lockoutSec = vaultStore.otpLockoutRemainingSeconds(EmailCodePurpose.PASSWORD_RESET)
                                if (lockoutSec > 0) {
                                    errorMessage = "Too many wrong attempts. Try again in ${lockoutSec}s."
                                    return@IronPrimaryButton
                                }
                                val ok = vaultStore.verifyEmailCode(
                                    purpose = EmailCodePurpose.PASSWORD_RESET,
                                    inputCode = resetCodeInput,
                                    allowPreviewAdminCode = !ResendEmailService.isConfigured()
                                )
                                if (ok) {
                                    errorMessage = null
                                    dispatchStatusNote = null
                                    resetNewPassword = ""
                                    resetConfirmPassword = ""
                                    stage = AuthStage.FORGOT_PASSWORD_NEW_PWD
                                } else {
                                    errorMessage = "Incorrect or expired 6-digit code. Check your email or tap Resend."
                                }
                            }
                        )

                        TextButton(
                            enabled = !isSendingCode,
                            onClick = {
                                dispatchResendCode(resetEmail.trim(), EmailCodePurpose.PASSWORD_RESET)
                            },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .testTag("reset_resend_code_button")
                        ) {
                            Text(
                                text = if (isSendingCode) "Sending..." else "Resend 6-Digit Code",
                                color = IronJetBlack,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                AuthStage.FORGOT_PASSWORD_NEW_PWD -> {
                    // PASSWORD RESET STEP 3 | Enter new password 2 times and save it
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 26.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AuthGoBackButton(
                                onClick = {
                                    errorMessage = null
                                    stage = AuthStage.SIGN_IN
                                },
                                testTag = "reset_new_pwd_go_back_button"
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            IronAnvilEmblem(size = 24.dp, inverted = false)
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IronIcon(IronIconType.CHECK, "Code verified", size = 22.dp, tint = IronGold)
                            Text(
                                text = "New Password",
                                style = MaterialTheme.typography.headlineLarge,
                                color = IronJetBlack
                            )
                        }
                        Text(
                            text = "Code verified for ${resetEmail.trim()}. Enter your new password twice below to save the change.",
                            style = MaterialTheme.typography.bodySmall,
                            color = IronMutedText
                        )

                        OutlinedTextField(
                            value = resetNewPassword,
                            onValueChange = { resetNewPassword = it.take(64) },
                            label = { Text("New Password") },
                            singleLine = true,
                            visualTransformation = if (showResetNewPwd) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            trailingIcon = {
                                IconButton(onClick = { showResetNewPwd = !showResetNewPwd }) {
                                    IronIcon(
                                        type = if (showResetNewPwd) IronIconType.EYE_OFF else IronIconType.EYE,
                                        contentDescription = "Toggle new password visibility",
                                        size = 19.dp,
                                        tint = IronMutedText
                                    )
                                }
                            },
                            colors = ironTextFieldColors(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reset_new_password_input")
                        )

                        OutlinedTextField(
                            value = resetConfirmPassword,
                            onValueChange = { resetConfirmPassword = it.take(64) },
                            label = { Text("Confirm New Password") },
                            singleLine = true,
                            visualTransformation = if (showResetConfirmPwd) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            trailingIcon = {
                                IconButton(onClick = { showResetConfirmPwd = !showResetConfirmPwd }) {
                                    IronIcon(
                                        type = if (showResetConfirmPwd) IronIconType.EYE_OFF else IronIconType.EYE,
                                        contentDescription = "Toggle confirm new password visibility",
                                        size = 19.dp,
                                        tint = IronMutedText
                                    )
                                }
                            },
                            colors = ironTextFieldColors(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reset_confirm_password_input")
                        )

                        if (!errorMessage.isNullOrBlank()) {
                            AuthErrorBanner(errorMessage!!)
                        }

                        IronPrimaryButton(
                            text = "Change Password",
                            testTag = "reset_save_password_button",
                            onClick = {
                                when {
                                    resetNewPassword.length < 6 -> errorMessage = "New password must be at least 6 characters."
                                    resetNewPassword != resetConfirmPassword -> errorMessage = "Passwords do not match. Please enter the same password twice."
                                    else -> {
                                        vaultStore.saveAccountPassword(resetEmail.trim(), resetNewPassword)
                                        vaultStore.recordSecurityEvent("Password changed for ${resetEmail.trim()}")
                                        signInEmail = resetEmail.trim()
                                        signInPassword = ""
                                        resetNewPassword = ""
                                        resetConfirmPassword = ""
                                        errorMessage = null
                                        successNotice = "Password updated! Sign in with your new password."
                                        stage = AuthStage.SIGN_IN
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminPreviewCodeCard(onAutoFill: () -> Unit) {
    Surface(
        color = IronGoldTint,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, IronGold),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ADMIN PREVIEW CODE (NO RESEND KEY YET)",
                    style = MaterialTheme.typography.labelSmall,
                    color = IronGoldDeep
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "000 000",
                    fontFamily = IronMonoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = IronJetBlack
                )
                Text(
                    text = "Add RESEND_API_KEY in AI Studio Secrets for live emails",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = IronMutedText
                )
            }
            TextButton(
                onClick = onAutoFill,
                modifier = Modifier.testTag("admin_autofill_code_button")
            ) {
                Text("Use 000000", color = IronJetBlack, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AuthStatusBanner(message: String) {
    Surface(
        color = IronOffWhite,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, IronBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = IronJetBlack,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun AuthErrorBanner(message: String) {
    Surface(
        color = IronAllergyRedBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, IronAllergyRedBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = IronAllergyRed,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}

/**
 * 4-step Onboarding matching Screens 04-07:
 * 1/4 DOB & Gender, 2/4 Weight & Height, 3/4 Allergies & Exclusions, 4/4 Choose Goal Phase.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IronOnboardingFlow(
    initialDisplayName: String,
    initialPhone: String,
    onGoBack: () -> Unit = {},
    onFinishOnboarding: (
        displayName: String,
        phone: String,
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
        goalPhase: GoalPhase
    ) -> Unit
) {
    var step by remember { mutableIntStateOf(1) } // 1 = DOB & Gender, 2 = Weight & Height, 3 = Allergies, 4 = Goal Phase
    var saving by remember { mutableStateOf(false) }

    var displayName by remember { mutableStateOf(initialDisplayName.ifBlank { "Alex" }) }
    var dobDayText by remember { mutableStateOf("14") }
    var dobMonthText by remember { mutableStateOf("05") }
    var dobYearText by remember { mutableStateOf("2001") }
    var gender by remember { mutableStateOf(GenderOption.MALE) }

    var weightUnit by remember { mutableStateOf("KG") }
    var weightInput by remember { mutableStateOf("76") }
    var heightUnit by remember { mutableStateOf("CM") }
    var heightInput by remember { mutableStateOf("180") }
    var activityLevel by remember { mutableStateOf(ActivityLevelOption.MODERATE) }

    val selectedAllergies = remember { mutableStateListOf<String>() }
    var customAllergyInput by remember { mutableStateOf("") }

    var selectedPhase by remember { mutableStateOf(GoalPhase.LEAN_BULK) }

    BackHandler {
        if (step > 1) step -= 1 else onGoBack()
    }

    val resolvedWeightKg = remember(weightInput, weightUnit) {
        val raw = weightInput.toDoubleOrNull() ?: 76.0
        if (weightUnit == "LBS") (raw * 0.453592).coerceIn(30.0, 300.0) else raw.coerceIn(30.0, 300.0)
    }
    val resolvedHeightCm = remember(heightInput, heightUnit) {
        val raw = heightInput.toDoubleOrNull() ?: 180.0
        if (heightUnit == "FT") (raw * 30.48).coerceIn(120.0, 240.0) else raw.coerceIn(120.0, 240.0)
    }
    val resolvedYear = (dobYearText.toIntOrNull() ?: 2001).coerceIn(1940, 2015)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(IronWhite)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AuthGoBackButton(
                    onClick = { if (step > 1) step -= 1 else onGoBack() },
                    testTag = "onboarding_go_back_button"
                )
                IronStepProgressBar(
                    step = step,
                    totalSteps = 4,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                label = "onboarding_step"
            ) { currentStep ->
                when (currentStep) {
                    1 -> {
                        // Screen 04: DOB & Gender
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Text(
                                text = "DOB & Gender",
                                style = MaterialTheme.typography.headlineLarge,
                                color = IronJetBlack
                            )
                            Text(
                                text = "Calibrates your baseline metabolic rate and recovery profile.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = IronMutedText
                            )

                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it.take(40) },
                                label = { Text("Athlete Name") },
                                singleLine = true,
                                colors = ironTextFieldColors(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_name_input")
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    IronIcon(IronIconType.CALENDAR, "Date of Birth", size = 18.dp, tint = IronJetBlack)
                                    Text("Date of Birth", style = MaterialTheme.typography.titleSmall, color = IronJetBlack)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = dobDayText,
                                        onValueChange = { dobDayText = it.filter(Char::isDigit).take(2) },
                                        label = { Text("DD") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = ironTextFieldColors(),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = dobMonthText,
                                        onValueChange = { dobMonthText = it.filter(Char::isDigit).take(2) },
                                        label = { Text("MM") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = ironTextFieldColors(),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = dobYearText,
                                        onValueChange = { dobYearText = it.filter(Char::isDigit).take(4) },
                                        label = { Text("YYYY") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = ironTextFieldColors(),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1.4f)
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    IronIcon(IronIconType.GENDER, "Gender", size = 18.dp, tint = IronJetBlack)
                                    Text("Gender", style = MaterialTheme.typography.titleSmall, color = IronJetBlack)
                                }
                                GenderOption.entries.forEach { option ->
                                    val selected = gender == option
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { gender = option },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) IronOffWhite else IronWhite,
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) IronJetBlack else IronBorder
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = option.label,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = IronJetBlack
                                            )
                                            if (selected) {
                                                IronIcon(
                                                    type = IronIconType.CHECK,
                                                    contentDescription = "Selected",
                                                    size = 18.dp,
                                                    tint = IronJetBlack
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        // Screen 05: Weight, Height & Activity Level
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Text(
                                text = "Weight & Height",
                                style = MaterialTheme.typography.headlineLarge,
                                color = IronJetBlack
                            )
                            Text(
                                text = "Sets your daily caloric baseline and strength progression targets.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = IronMutedText
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        IronIcon(IronIconType.BODY_SCALE, "Weight", size = 18.dp, tint = IronJetBlack)
                                        Text("Weight", style = MaterialTheme.typography.titleSmall)
                                    }
                                    UnitToggleChip(
                                        left = "KG",
                                        right = "LBS",
                                        selected = weightUnit,
                                        onSelect = { newUnit ->
                                            if (newUnit != weightUnit) {
                                                val curr = weightInput.toDoubleOrNull() ?: 76.0
                                                val converted = if (newUnit == "LBS") curr * 2.20462 else curr / 2.20462
                                                weightInput = String.format(Locale.US, "%.0f", converted)
                                                weightUnit = newUnit
                                            }
                                        }
                                    )
                                }
                                OutlinedTextField(
                                    value = weightInput,
                                    onValueChange = { weightInput = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                                    suffix = { Text(weightUnit.lowercase(), fontFamily = IronMonoFont) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    colors = ironTextFieldColors(),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        IronIcon(IronIconType.HEIGHT_RULER, "Height", size = 18.dp, tint = IronJetBlack)
                                        Text("Height", style = MaterialTheme.typography.titleSmall)
                                    }
                                    UnitToggleChip(
                                        left = "CM",
                                        right = "FT",
                                        selected = heightUnit,
                                        onSelect = { newUnit ->
                                            if (newUnit != heightUnit) {
                                                val curr = heightInput.toDoubleOrNull() ?: 180.0
                                                val converted = if (newUnit == "FT") curr / 30.48 else curr * 30.48
                                                heightInput = if (newUnit == "FT") {
                                                    String.format(Locale.US, "%.1f", converted)
                                                } else {
                                                    String.format(Locale.US, "%.0f", converted)
                                                }
                                                heightUnit = newUnit
                                            }
                                        }
                                    )
                                }
                                OutlinedTextField(
                                    value = heightInput,
                                    onValueChange = { heightInput = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                                    suffix = { Text(heightUnit.lowercase(), fontFamily = IronMonoFont) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    colors = ironTextFieldColors(),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Live BMI Calculation Card
                            val liveWeightKg = (weightInput.toDoubleOrNull() ?: 76.0).let {
                                if (weightUnit == "LBS") it / 2.20462 else it
                            }.coerceIn(25.0, 350.0)
                            val liveHeightCm = (heightInput.toDoubleOrNull() ?: 180.0).let {
                                if (heightUnit == "FT") it * 30.48 else it
                            }.coerceIn(100.0, 250.0)
                            IronBmiMeter(
                                weightKg = liveWeightKg,
                                heightCm = liveHeightCm,
                                modifier = Modifier.testTag("onboarding_bmi_card")
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Activity Level", style = MaterialTheme.typography.titleSmall, color = IronJetBlack)
                                Text(
                                    text = "Pick the level that matches your typical week — it calibrates your daily calorie burn (TDEE).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IronMutedText
                                )
                                ActivityLevelOption.entries.forEach { level ->
                                    val selected = activityLevel == level
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { activityLevel = level }
                                            .testTag("activity_level_${level.name.lowercase()}"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) IronJetBlack else IronWhite,
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) IronJetBlack else IronBorder
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = level.label,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (selected) IronWhite else IronJetBlack
                                                    )
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = if (selected) IronWhite.copy(alpha = 0.16f) else IronSurfaceSubtle
                                                    ) {
                                                        Text(
                                                            text = "×${String.format(Locale.US, "%.2f", level.multiplier)}",
                                                            fontFamily = IronMonoFont,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (selected) IronWhite else IronJetBlack,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                if (selected) {
                                                    IronIcon(
                                                        type = IronIconType.CHECK,
                                                        contentDescription = "Selected",
                                                        size = 18.dp,
                                                        tint = IronWhite
                                                    )
                                                }
                                            }
                                            Text(
                                                text = level.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (selected) IronWhite.copy(alpha = 0.82f) else IronMutedText
                                            )
                                            Text(
                                                text = "${level.weeklyWorkouts}  •  ${level.dailyStepsHint}",
                                                fontFamily = IronMonoFont,
                                                fontSize = 11.sp,
                                                color = if (selected) IronWhite.copy(alpha = 0.72f) else IronJetBlack
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }

                    3 -> {
                        // Screen 06: Allergies & Dietary Exclusions
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = "Allergies & Exclusions",
                                style = MaterialTheme.typography.headlineLarge,
                                color = IronJetBlack
                            )
                            Surface(
                                color = IronAllergyRedBg,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, IronAllergyRedBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IronIcon(
                                        type = IronIconType.WARNING,
                                        contentDescription = "Allergy protection",
                                        size = 20.dp,
                                        tint = IronAllergyRed
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "IRON strictly excludes every enabled allergen across all generated meal plans and 1-tap meal swaps.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = IronAllergyRed
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                PRESET_ALLERGIES.forEach { allergen ->
                                    val enabled = allergen in selectedAllergies
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (enabled) selectedAllergies.remove(allergen)
                                                else selectedAllergies.add(allergen)
                                            },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (enabled) IronOffWhite else IronWhite,
                                        border = BorderStroke(
                                            if (enabled) 1.5.dp else 1.dp,
                                            if (enabled) IronJetBlack else IronBorder
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                val allergyIcon = when {
                                                    allergen.contains("Nut", ignoreCase = true) -> IronIconType.NUT_FREE
                                                    allergen.contains("Lactose", ignoreCase = true) || allergen.contains("Dairy", ignoreCase = true) -> IronIconType.DAIRY_FREE
                                                    allergen.contains("Gluten", ignoreCase = true) -> IronIconType.GLUTEN_FREE
                                                    else -> IronIconType.SHIELD
                                                }
                                                IronIcon(
                                                    type = allergyIcon,
                                                    contentDescription = allergen,
                                                    size = 22.dp,
                                                    tint = IronJetBlack
                                                )
                                                Text(
                                                    text = allergen,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = IronJetBlack
                                                )
                                            }
                                            Switch(
                                                checked = enabled,
                                                onCheckedChange = { checked ->
                                                    if (checked && allergen !in selectedAllergies) selectedAllergies.add(allergen)
                                                    else if (!checked) selectedAllergies.remove(allergen)
                                                },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = IronWhite,
                                                    checkedTrackColor = IronJetBlack,
                                                    uncheckedThumbColor = IronWhite,
                                                    uncheckedTrackColor = IronBorder
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            // Custom allergy input
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = customAllergyInput,
                                    onValueChange = { customAllergyInput = it.take(32) },
                                    label = { Text("Add Custom Exclusion") },
                                    placeholder = { Text("e.g. Sesame, Kiwi, Pork") },
                                    singleLine = true,
                                    colors = ironTextFieldColors(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    modifier = Modifier
                                        .height(54.dp)
                                        .clickable {
                                            val clean = customAllergyInput.trim()
                                            if (clean.isNotBlank() && clean !in selectedAllergies) {
                                                selectedAllergies.add(clean)
                                                customAllergyInput = ""
                                            }
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = IronJetBlack
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 18.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("Add", color = IronWhite, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }

                            val customOnly = selectedAllergies.filter { it !in PRESET_ALLERGIES }
                            if (customOnly.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    customOnly.forEach { custom ->
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = IronJetBlack,
                                            modifier = Modifier.clickable { selectedAllergies.remove(custom) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(custom, color = IronWhite, style = MaterialTheme.typography.labelMedium)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                IronIcon(
                                                    type = IronIconType.CLOSE,
                                                    contentDescription = "Remove $custom",
                                                    size = 14.dp,
                                                    tint = IronWhite
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // Screen 07: Choose Goal Phase with auto-calculated macros
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Choose Goal Phase",
                                style = MaterialTheme.typography.headlineLarge,
                                color = IronJetBlack
                            )
                            Text(
                                text = "Auto-calculated daily calories and P / C / F targets from your biometrics.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = IronMutedText
                            )

                            GoalPhase.entries.forEach { phase ->
                                val targets = calculateDailyTargets(
                                    weightKg = resolvedWeightKg,
                                    heightCm = resolvedHeightCm,
                                    birthYear = resolvedYear,
                                    gender = gender,
                                    activityLevel = activityLevel,
                                    goalPhase = phase
                                )
                                val selected = selectedPhase == phase
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedPhase = phase }
                                        .testTag("goal_phase_${phase.name.lowercase()}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) IronJetBlack else IronWhite,
                                    border = BorderStroke(
                                        if (selected) 2.dp else 1.dp,
                                        if (selected) IronJetBlack else IronBorder
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = phase.title,
                                                    style = MaterialTheme.typography.titleLarge,
                                                    color = if (selected) IronWhite else IronJetBlack
                                                )
                                                Text(
                                                    text = phase.subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (selected) IronWhite.copy(alpha = 0.72f) else IronMutedText
                                                )
                                            }
                                            Text(
                                                text = "${String.format(Locale.US, "%,d", targets.calories)} kcal",
                                                fontFamily = IronMonoFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                color = if (selected) IronWhite else IronJetBlack
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            MacroChipSmall("P ${targets.proteinG}g", inverted = selected)
                                            MacroChipSmall("C ${targets.carbsG}g", inverted = selected)
                                            MacroChipSmall("F ${targets.fatsG}g", inverted = selected)
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            IronPrimaryButton(
                text = if (step < 4) "Next" else "Enter IRON",
                loading = saving,
                testTag = if (step < 4) "onboarding_next_button" else "onboarding_finish_button",
                onClick = {
                    if (step < 4) {
                        step += 1
                    } else {
                        saving = true
                        onFinishOnboarding(
                            displayName.trim().ifBlank { "Athlete" },
                            initialPhone,
                            (dobDayText.toIntOrNull() ?: 14).coerceIn(1, 31),
                            (dobMonthText.toIntOrNull() ?: 5).coerceIn(1, 12),
                            resolvedYear,
                            gender,
                            resolvedWeightKg,
                            resolvedHeightCm,
                            weightUnit,
                            heightUnit,
                            activityLevel,
                            selectedAllergies.toList(),
                            selectedPhase
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun MacroChipSmall(text: String, inverted: Boolean) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (inverted) IronWhite.copy(alpha = 0.14f) else IronSurfaceSubtle
    ) {
        Text(
            text = text,
            fontFamily = IronMonoFont,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (inverted) IronWhite else IronJetBlack,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun UnitToggleChip(
    left: String,
    right: String,
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(IronSurfaceSubtle)
            .border(1.dp, IronBorder, RoundedCornerShape(8.dp))
            .padding(2.dp)
    ) {
        listOf(left, right).forEach { unit ->
            val isSel = unit == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isSel) IronJetBlack else IronSurfaceSubtle)
                    .clickable { onSelect(unit) }
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = unit,
                    fontFamily = IronMonoFont,
                    fontSize = 11.sp,
                    color = if (isSel) IronWhite else IronMutedText
                )
            }
        }
    }
}

@Composable
private fun AuthGoBackButton(
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = IronOffWhite,
        border = BorderStroke(1.dp, IronBorder),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IronIcon(
                type = IronIconType.BACK,
                contentDescription = "Go Back",
                size = 16.dp,
                tint = IronJetBlack
            )
            Text(
                text = "Go Back",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = IronJetBlack
            )
        }
    }
}

private enum class SocialProviderKind { GOOGLE, FACEBOOK, GITHUB }

@Composable
private fun SocialAuthProvidersSection(
    label: String,
    enabled: Boolean,
    onGoogleClick: () -> Unit,
    onFacebookClick: () -> Unit,
    onGitHubClick: () -> Unit,
    tagPrefix: String
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = IronBorder)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.sp,
                color = IronMutedText
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = IronBorder)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SocialProviderButton(
                kind = SocialProviderKind.GOOGLE,
                name = "Google",
                enabled = enabled,
                onClick = onGoogleClick,
                testTag = "${tagPrefix}_google_button",
                modifier = Modifier.weight(1f)
            )
            SocialProviderButton(
                kind = SocialProviderKind.FACEBOOK,
                name = "Facebook",
                enabled = enabled,
                onClick = onFacebookClick,
                testTag = "${tagPrefix}_facebook_button",
                modifier = Modifier.weight(1f)
            )
            SocialProviderButton(
                kind = SocialProviderKind.GITHUB,
                name = "GitHub",
                enabled = enabled,
                onClick = onGitHubClick,
                testTag = "${tagPrefix}_github_button",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SocialProviderButton(
    kind: SocialProviderKind,
    name: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = IronWhite,
        border = BorderStroke(1.dp, IronBorder),
        modifier = modifier
            .height(48.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Canvas(modifier = Modifier.size(18.dp)) {
                val u = size.minDimension / 24f
                val stroke = Stroke(
                    width = (2.1f * u).coerceAtLeast(1.4.dp.toPx()),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                when (kind) {
                    SocialProviderKind.GOOGLE -> {
                        drawArc(
                            color = IronJetBlack,
                            startAngle = -35f,
                            sweepAngle = -290f,
                            useCenter = false,
                            topLeft = Offset(3.5f * u, 3.5f * u),
                            size = Size(17f * u, 17f * u),
                            style = stroke
                        )
                        drawLine(
                            color = IronJetBlack,
                            start = Offset(12f * u, 12f * u),
                            end = Offset(20.2f * u, 12f * u),
                            strokeWidth = stroke.width,
                            cap = StrokeCap.Round
                        )
                    }
                    SocialProviderKind.FACEBOOK -> {
                        val fPath = Path().apply {
                            moveTo(15.6f * u, 4.2f * u)
                            lineTo(13.2f * u, 4.2f * u)
                            cubicTo(11f * u, 4.2f * u, 10f * u, 5.6f * u, 10f * u, 8f * u)
                            lineTo(10f * u, 20f * u)
                        }
                        drawPath(fPath, IronJetBlack, style = stroke)
                        drawLine(
                            color = IronJetBlack,
                            start = Offset(7.4f * u, 11.4f * u),
                            end = Offset(14.8f * u, 11.4f * u),
                            strokeWidth = stroke.width,
                            cap = StrokeCap.Round
                        )
                    }
                    SocialProviderKind.GITHUB -> {
                        val head = Path().apply {
                            moveTo(8.5f * u, 18.6f * u)
                            cubicTo(4.2f * u, 19.6f * u, 4.2f * u, 16.4f * u, 2.8f * u, 15.8f * u)
                            moveTo(15.2f * u, 20.5f * u)
                            lineTo(15.2f * u, 17f * u)
                            cubicTo(15.2f * u, 16f * u, 14.8f * u, 15.2f * u, 14.2f * u, 14.8f * u)
                            cubicTo(17.2f * u, 14.4f * u, 20f * u, 13.3f * u, 20f * u, 8.8f * u)
                            cubicTo(20f * u, 7.6f * u, 19.5f * u, 6.5f * u, 18.7f * u, 5.7f * u)
                            cubicTo(19f * u, 4.8f * u, 18.9f * u, 3.8f * u, 18.5f * u, 3f * u)
                            cubicTo(18.5f * u, 3f * u, 17.4f * u, 2.7f * u, 15.2f * u, 4.2f * u)
                            cubicTo(13.1f * u, 3.6f * u, 10.9f * u, 3.6f * u, 8.8f * u, 4.2f * u)
                            cubicTo(6.6f * u, 2.7f * u, 5.5f * u, 3f * u, 5.5f * u, 3f * u)
                            cubicTo(5.1f * u, 3.8f * u, 5f * u, 4.8f * u, 5.3f * u, 5.7f * u)
                            cubicTo(4.5f * u, 6.5f * u, 4f * u, 7.6f * u, 4f * u, 8.8f * u)
                            cubicTo(4f * u, 13.3f * u, 6.8f * u, 14.4f * u, 9.8f * u, 14.8f * u)
                            cubicTo(9.2f * u, 15.3f * u, 8.8f * u, 16.1f * u, 8.8f * u, 17f * u)
                            lineTo(8.8f * u, 20.5f * u)
                        }
                        drawPath(head, IronJetBlack, style = stroke)
                    }
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = IronJetBlack,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ironTextFieldColors(): androidx.compose.material3.TextFieldColors {
    val colors = com.example.ui.theme.LocalIronColors.current
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.primaryText,
        unfocusedBorderColor = colors.border,
        focusedLabelColor = colors.primaryText,
        unfocusedLabelColor = colors.secondaryText,
        cursorColor = colors.primaryText,
        focusedTextColor = colors.primaryText,
        unfocusedTextColor = colors.primaryText,
        focusedPlaceholderColor = colors.subtleText,
        unfocusedPlaceholderColor = colors.subtleText,
        focusedContainerColor = colors.surface,
        unfocusedContainerColor = colors.surface
    )
}
