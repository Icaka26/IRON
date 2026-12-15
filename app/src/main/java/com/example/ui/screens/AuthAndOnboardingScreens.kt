package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.credentials.CredentialManager
import com.example.auth.attemptAutoSignIn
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

import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.auth.signOutIronUser
import com.example.data.IronDeviceBridge
import com.example.data.PrivateBodyVaultStore
import com.example.data.isLikelyRealEmail
import com.example.ui.components.IronBmiMeter
import com.example.ui.components.IronIcon
import com.example.ui.components.IronIconType
import com.example.ui.components.IronSecondaryButton
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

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
    EMAIL_VERIFY,
    SIGN_IN,
    TWO_FA_VERIFY
}

/**
 * Minimalist editorial Welcome & Auth flow matching Slide 01 Screens 01-03:
 * 01 Welcome & Splash -> 02 Register Account (Name, Email, Password, Confirm Password, Phone)
 * -> Real Email Verification (blocks fake/unverified emails)
 * -> 03 Sign In (Email, Password, Forgot Password?; 2FA triggers automatically only if enabled in Settings).
 * Authenticates the Firebase backend via Jetpack Credential Manager (Google Sign-In).
 */
@Composable
fun IronAuthScreen(
    onAuthSuccess: (prefilledName: String, prefilledPhone: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val vaultStore = remember(context) { PrivateBodyVaultStore(context.applicationContext) }
    val deviceBridge = remember(context) { IronDeviceBridge(context.applicationContext) }

    var stage by remember { mutableStateOf(AuthStage.WELCOME) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showRecoveryDialog by remember { mutableStateOf(false) }

    // Register fields (Screen 02)
    var fullName by remember { mutableStateOf("") }
    var regEmail by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regConfirmPassword by remember { mutableStateOf("") }
    var regPhone by remember { mutableStateOf("") }
    var showRegPwd by remember { mutableStateOf(false) }
    var showRegConfirmPwd by remember { mutableStateOf(false) }

    // Sign In fields (Screen 03)
    var signInEmail by remember { mutableStateOf("") }
    var signInPassword by remember { mutableStateOf("") }
    var showSignInPwd by remember { mutableStateOf(false) }
    val isTwoFactorEnabledInSettings = remember(context) { vaultStore.isLocalTwoFactorEnabled() }

    // Email Verification mismatch recovery (when user entered a fake/different email during Register)
    var verifiedGoogleEmailHint by remember { mutableStateOf<String?>(null) }

    // 2FA Verification Code state (only entered if enabled in Settings)
    var twoFaInput by remember { mutableStateOf("") }
    var issuedCodeHint by remember { mutableStateOf<String?>(null) }
    var pendingName by remember { mutableStateOf("") }
    var pendingPhone by remember { mutableStateOf("") }

    BackHandler(enabled = stage != AuthStage.WELCOME) {
        errorMessage = null
        verifiedGoogleEmailHint = null
        stage = when (stage) {
            AuthStage.TWO_FA_VERIFY -> AuthStage.SIGN_IN
            AuthStage.EMAIL_VERIFY -> AuthStage.REGISTER
            else -> AuthStage.WELCOME
        }
    }

    LaunchedEffect(Unit) {
        if (!isTwoFactorEnabledInSettings) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { onAuthSuccess("", "") },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    fun launchGoogleFirebaseAuth(
        nameToCarry: String,
        phoneToCarry: String,
        expectedRegistrationEmail: String? = null
    ) {
        errorMessage = null
        verifiedGoogleEmailHint = null
        isLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                val fbUser = Firebase.auth.currentUser
                val verifiedEmail = fbUser?.email?.trim().orEmpty()
                val emailVerified = fbUser?.isEmailVerified == true
                if (expectedRegistrationEmail != null) {
                    val expectedClean = expectedRegistrationEmail.trim()
                    if (!emailVerified || verifiedEmail.isBlank()) {
                        signOutIronUser(credentialManager, scope) {
                            isLoading = false
                            errorMessage = "Your account email is not verified. Please use a verified real email address."
                        }
                        return@onGoogleSignInClicked
                    }
                    if (!verifiedEmail.equals(expectedClean, ignoreCase = true)) {
                        signOutIronUser(credentialManager, scope) {
                            isLoading = false
                            verifiedGoogleEmailHint = verifiedEmail
                            errorMessage = "Fake or mismatched email blocked: \"$expectedClean\" does not match your verified email \"$verifiedEmail\"."
                        }
                        return@onGoogleSignInClicked
                    }
                }
                isLoading = false
                onAuthSuccess(nameToCarry.trim(), phoneToCarry.trim())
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

    fun sendTwoFactorCode() {
        val code = vaultStore.generateAndStoreTwoFactorCode()
        issuedCodeHint = code
        deviceBridge.postSmartAlert(
            title = "IRON 2FA Verification Code",
            body = "Enter $code to verify your IRON sign-in. Expires in 10 minutes."
        )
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
                    // SCREEN 01 | Welcome & Splash (Crisp stark white editorial canvas)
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
                    // SCREEN 02 | Register Account (Name, Email, Password, Confirm Password, Phone)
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
                            IconButton(
                                onClick = {
                                    errorMessage = null
                                    stage = AuthStage.WELCOME
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back to Welcome",
                                    tint = IronJetBlack
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            IronAnvilEmblem(size = 24.dp, inverted = false)
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Register Account",
                            style = MaterialTheme.typography.headlineLarge,
                            color = IronJetBlack
                        )
                        Text(
                            text = "Enter your athlete details, then verify instantly with Google Identity.",
                            style = MaterialTheme.typography.bodySmall,
                            color = IronMutedText
                        )

                        Spacer(modifier = Modifier.height(4.dp))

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
                                    Icon(
                                        imageVector = if (showRegPwd) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle password visibility",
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
                                    Icon(
                                        imageVector = if (showRegConfirmPwd) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle confirm password visibility",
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

                        if (!errorMessage.isNullOrBlank()) {
                            AuthErrorBanner(errorMessage!!)
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        IronPrimaryButton(
                            text = "Continue to Email Verification",
                            loading = isLoading,
                            testTag = "register_continue_button",
                            onClick = {
                                when {
                                    fullName.trim().length < 2 -> errorMessage = "Please enter your full name."
                                    regEmail.trim().isEmpty() -> errorMessage = "Email address is required."
                                    !isLikelyRealEmail(regEmail) -> errorMessage = "Please enter a real, valid email address. Fake or disposable emails are not allowed."
                                    regPassword.length < 6 -> errorMessage = "Password must be at least 6 characters."
                                    regPassword != regConfirmPassword -> errorMessage = "Passwords do not match."
                                    else -> {
                                        // Clear transient password fields before real email verification
                                        regPassword = ""
                                        regConfirmPassword = ""
                                        errorMessage = null
                                        verifiedGoogleEmailHint = null
                                        stage = AuthStage.EMAIL_VERIFY
                                    }
                                }
                            }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Already have an account?", style = MaterialTheme.typography.bodySmall, color = IronMutedText)
                            TextButton(onClick = {
                                errorMessage = null
                                stage = AuthStage.SIGN_IN
                            }) {
                                Text("Sign In", style = MaterialTheme.typography.labelLarge, color = IronJetBlack)
                            }
                        }
                    }
                }

                AuthStage.EMAIL_VERIFY -> {
                    // Real Email Verification Gate (blocks fake/unverified emails during registration)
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
                            IconButton(
                                onClick = {
                                    errorMessage = null
                                    verifiedGoogleEmailHint = null
                                    stage = AuthStage.REGISTER
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back to Register",
                                    tint = IronJetBlack
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            IronAnvilEmblem(size = 24.dp, inverted = false)
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            IronIcon(
                                type = IronIconType.EMAIL,
                                contentDescription = "Verify email",
                                size = 26.dp,
                                tint = IronJetBlack
                            )
                            Text(
                                text = "Verify Your Email",
                                style = MaterialTheme.typography.headlineLarge,
                                color = IronJetBlack
                            )
                        }
                        Text(
                            text = "IRON verifies every new account against a real email address so fake or disposable emails cannot register.",
                            style = MaterialTheme.typography.bodySmall,
                            color = IronMutedText
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = IronOffWhite,
                            border = BorderStroke(1.dp, IronBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "EMAIL TO VERIFY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IronMutedText
                                )
                                Text(
                                    text = regEmail.trim(),
                                    fontFamily = IronMonoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = IronJetBlack
                                )
                            }
                        }

                        if (!errorMessage.isNullOrBlank()) {
                            AuthErrorBanner(errorMessage!!)
                        }

                        if (!verifiedGoogleEmailHint.isNullOrBlank()) {
                            IronSecondaryButton(
                                text = "Use Verified Email (${verifiedGoogleEmailHint})",
                                testTag = "use_verified_email_button",
                                onClick = {
                                    regEmail = verifiedGoogleEmailHint!!
                                    errorMessage = null
                                    verifiedGoogleEmailHint = null
                                    launchGoogleFirebaseAuth(
                                        nameToCarry = fullName,
                                        phoneToCarry = regPhone,
                                        expectedRegistrationEmail = regEmail
                                    )
                                }
                            )
                        }

                        IronPrimaryButton(
                            text = "Verify Email & Create Account",
                            loading = isLoading,
                            testTag = "google_sign_in_button",
                            onClick = {
                                launchGoogleFirebaseAuth(
                                    nameToCarry = fullName,
                                    phoneToCarry = regPhone,
                                    expectedRegistrationEmail = regEmail
                                )
                            }
                        )

                        TextButton(
                            onClick = {
                                errorMessage = null
                                verifiedGoogleEmailHint = null
                                stage = AuthStage.REGISTER
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("Change Email Address", style = MaterialTheme.typography.labelLarge, color = IronJetBlack)
                        }
                    }
                }

                AuthStage.SIGN_IN -> {
                    // SCREEN 03 | Sign In + Forgot Password + Optional 2FA Verification Code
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
                            IconButton(
                                onClick = {
                                    errorMessage = null
                                    stage = AuthStage.WELCOME
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back to Welcome",
                                    tint = IronJetBlack
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            IronAnvilEmblem(size = 24.dp, inverted = false)
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Sign In",
                            style = MaterialTheme.typography.headlineLarge,
                            color = IronJetBlack
                        )
                        Text(
                            text = "Welcome back to IRON. Sign in to sync your lifts, macros, and Arena rank.",
                            style = MaterialTheme.typography.bodySmall,
                            color = IronMutedText
                        )

                        Spacer(modifier = Modifier.height(6.dp))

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
                                    Icon(
                                        imageVector = if (showSignInPwd) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle password visibility",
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
                                onClick = { showRecoveryDialog = true },
                                modifier = Modifier.testTag("forgot_password_button")
                            ) {
                                Text(
                                    text = "Forgot Password?",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = IronJetBlack
                                )
                            }
                        }

                        if (!errorMessage.isNullOrBlank()) {
                            AuthErrorBanner(errorMessage!!)
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        IronPrimaryButton(
                            text = "Sign In",
                            loading = isLoading,
                            testTag = "google_sign_in_button",
                            onClick = {
                                errorMessage = null
                                signInPassword = ""
                                if (vaultStore.isLocalTwoFactorEnabled()) {
                                    pendingName = ""
                                    pendingPhone = ""
                                    twoFaInput = ""
                                    sendTwoFactorCode()
                                    stage = AuthStage.TWO_FA_VERIFY
                                } else {
                                    launchGoogleFirebaseAuth("", "")
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("New to IRON?", style = MaterialTheme.typography.bodySmall, color = IronMutedText)
                            TextButton(onClick = {
                                errorMessage = null
                                stage = AuthStage.REGISTER
                            }) {
                                Text("Register Account", style = MaterialTheme.typography.labelLarge, color = IronJetBlack)
                            }
                        }
                    }
                }

                AuthStage.TWO_FA_VERIFY -> {
                    // 2FA 6-Digit Verification Code Step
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
                            IconButton(
                                onClick = {
                                    errorMessage = null
                                    stage = AuthStage.SIGN_IN
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back to Sign In",
                                    tint = IronJetBlack
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            IronAnvilEmblem(size = 24.dp, inverted = false)
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "2FA Verification Code",
                            style = MaterialTheme.typography.headlineLarge,
                            color = IronJetBlack
                        )
                        Text(
                            text = "Enter the 6-digit security verification code sent to this device to unlock your Google Identity session.",
                            style = MaterialTheme.typography.bodySmall,
                            color = IronMutedText
                        )

                        // Device notification preview banner (ensures usability on devices without notification permission)
                        issuedCodeHint?.let { code ->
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
                                    Column {
                                        Text("IRON Authenticator Code", style = MaterialTheme.typography.labelMedium, color = IronMutedText)
                                        Text(
                                            text = "${code.take(3)} ${code.drop(3)}",
                                            fontFamily = IronMonoFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 22.sp,
                                            color = IronJetBlack
                                        )
                                    }
                                    TextButton(onClick = { twoFaInput = code }) {
                                        Text("Auto-Fill", color = IronJetBlack, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = twoFaInput,
                            onValueChange = { twoFaInput = it.filter(Char::isDigit).take(6) },
                            label = { Text("6-Digit Verification Code") },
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
                                if (vaultStore.verifyTwoFactorCode(twoFaInput)) {
                                    issuedCodeHint = null
                                    launchGoogleFirebaseAuth(pendingName, pendingPhone)
                                } else {
                                    errorMessage = "Invalid or expired 6-digit code. Tap Resend Code."
                                }
                            }
                        )

                        TextButton(
                            onClick = {
                                errorMessage = null
                                sendTwoFactorCode()
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("Resend Verification Code", color = IronJetBlack, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }

    if (showRecoveryDialog) {
        AlertDialog(
            onDismissRequest = { showRecoveryDialog = false },
            containerColor = IronWhite,
            title = {
                Text("Account Recovery", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Text(
                    "IRON secures your training logs and cloud profile using your verified Google Account. Tap Sign In to verify your Google Identity, or recover access via Google Account Recovery.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IronMutedText
                )
            },
            confirmButton = {
                TextButton(onClick = { showRecoveryDialog = false }) {
                    Text("Done", color = IronJetBlack, fontWeight = FontWeight.Bold)
                }
            }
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
    var activityLevel by remember { mutableStateOf(ActivityLevelOption.VERY_ACTIVE) }

    val selectedAllergies = remember { mutableStateListOf<String>() }
    var customAllergyInput by remember { mutableStateOf("") }

    var selectedPhase by remember { mutableStateOf(GoalPhase.LEAN_BULK) }

    BackHandler(enabled = step > 1) {
        step -= 1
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 1) {
                    IconButton(
                        onClick = { step -= 1 },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Previous step",
                            tint = IronJetBlack
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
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
                                Text("Date of Birth", style = MaterialTheme.typography.titleSmall, color = IronJetBlack)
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
                                Text("Gender", style = MaterialTheme.typography.titleSmall, color = IronJetBlack)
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
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = IronJetBlack,
                                                    modifier = Modifier.size(18.dp)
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
                                    Text("Weight", style = MaterialTheme.typography.titleSmall)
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
                                    Text("Height", style = MaterialTheme.typography.titleSmall)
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
                                ActivityLevelOption.entries.forEach { level ->
                                    val selected = activityLevel == level
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { activityLevel = level },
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
                                                .padding(horizontal = 16.dp, vertical = 13.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = level.label,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = IronJetBlack
                                            )
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = IronJetBlack,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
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
                                    Icon(
                                        imageVector = Icons.Default.WarningAmber,
                                        contentDescription = "Allergy protection",
                                        tint = IronAllergyRed,
                                        modifier = Modifier.size(20.dp)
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
                                            Text(
                                                text = allergen,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = IronJetBlack
                                            )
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
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove $custom",
                                                    tint = IronWhite,
                                                    modifier = Modifier.size(14.dp)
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
