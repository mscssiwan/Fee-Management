package com.example.ui.screens

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AppRegistration
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GoogleAuthHelper
import com.example.data.GoogleAuthOutcome
import com.example.data.InstitutionEntity
import com.example.data.LogoStorageHelper
import com.example.ui.components.InstitutionLogoImage
import com.example.ui.theme.FeeLedgerTheme
import com.example.ui.theme.LocalLedgerPalette
import kotlinx.coroutines.launch

enum class AuthMode {
    SIGN_IN,
    SIGN_UP,
    FORGOT_PASSWORD
}

@Composable
fun AuthScreen(
    authError: String?,
    authSuccess: String?,
    recoveryInstitution: InstitutionEntity?,
    onSignIn: (code: String, userIdOrEmail: String, password: String) -> Unit,
    onSignUp: (
        name: String,
        code: String,
        email: String,
        mobile: String,
        adminUserId: String,
        password: String,
        recoveryQuestion: String,
        recoveryAnswer: String,
        seedSample: Boolean,
        logoPath: String
    ) -> Unit,
    onLookupRecovery: (identifier: String) -> Unit,
    onResetPassword: (answer: String, newPassword: String) -> Unit,
    onClearRecovery: () -> Unit,
    onClearMessages: () -> Unit,
    onEnterDemo: () -> Unit,
    autoSyncOnLogin: Boolean = false,
    onToggleAutoSync: (Boolean) -> Unit = {},
    isGoogleBusy: Boolean = false,
    onGoogleAuthorized: (String) -> Unit = {},
    onGoogleError: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalLedgerPalette.current
    var mode by remember { mutableStateOf(AuthMode.SIGN_UP) }
    var isLaunchingGoogle by remember { mutableStateOf(false) }

    val googleConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        isLaunchingGoogle = false
        when (val outcome = GoogleAuthHelper.parseConsentResult(context, result.data)) {
            is GoogleAuthOutcome.Authorized -> onGoogleAuthorized(outcome.accessToken)
            is GoogleAuthOutcome.Failed -> onGoogleError(outcome.message)
            is GoogleAuthOutcome.NeedsConsent -> onGoogleError("Google permission was not completed.")
        }
    }

    val startGoogleAuth: () -> Unit = {
        val activity = context as? Activity
        if (activity == null) {
            onGoogleError("Google Sign-In requires an active screen context.")
        } else {
            onClearMessages()
            isLaunchingGoogle = true
            scope.launch {
                when (val outcome = GoogleAuthHelper.authorize(activity)) {
                    is GoogleAuthOutcome.Authorized -> {
                        isLaunchingGoogle = false
                        onGoogleAuthorized(outcome.accessToken)
                    }
                    is GoogleAuthOutcome.NeedsConsent -> {
                        googleConsentLauncher.launch(
                            IntentSenderRequest.Builder(outcome.intentSender).build()
                        )
                    }
                    is GoogleAuthOutcome.Failed -> {
                        isLaunchingGoogle = false
                        onGoogleError(outcome.message)
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.heroStart, palette.heroMid, MaterialTheme.colorScheme.background),
                    endY = 760f
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Brand Hero Header with uploaded MSCS logo
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(2.5.dp, palette.gold),
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(86.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_school_crest),
                        contentDescription = stringResource(R.string.cd_school_crest),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.padding(4.dp)
                    )
                }
                Text(
                    text = "FeeLedger",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Maa Savitri Consultancy Services • School Fee Portal",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center
                )
            }

            // Main Auth Card
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 3 Mode Buttons: Sign Up | Sign In | Forgot Password
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AuthTabButton(
                            label = "Sign Up",
                            selected = mode == AuthMode.SIGN_UP,
                            accent = palette.teal,
                            onClick = {
                                mode = AuthMode.SIGN_UP
                                onClearRecovery()
                            },
                            testTag = "auth_tab_signup",
                            modifier = Modifier.weight(1f)
                        )
                        AuthTabButton(
                            label = "Sign In",
                            selected = mode == AuthMode.SIGN_IN,
                            accent = palette.expected.accent,
                            onClick = {
                                mode = AuthMode.SIGN_IN
                                onClearRecovery()
                            },
                            testTag = "auth_tab_signin",
                            modifier = Modifier.weight(1f)
                        )
                        AuthTabButton(
                            label = "Forgot",
                            selected = mode == AuthMode.FORGOT_PASSWORD,
                            accent = palette.violet,
                            onClick = {
                                mode = AuthMode.FORGOT_PASSWORD
                                onClearMessages()
                            },
                            testTag = "auth_tab_forgot",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Feedback Banners
                    if (!authError.isNullOrBlank()) {
                        Surface(
                            color = palette.critical.container,
                            border = BorderStroke(1.dp, palette.critical.border),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = palette.critical.accent, modifier = Modifier.size(18.dp))
                                Text(authError, style = MaterialTheme.typography.bodySmall, color = palette.critical.onContainer)
                            }
                        }
                    }

                    if (!authSuccess.isNullOrBlank()) {
                        Surface(
                            color = palette.received.container,
                            border = BorderStroke(1.dp, palette.received.border),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.received.accent, modifier = Modifier.size(18.dp))
                                Text(authSuccess, style = MaterialTheme.typography.bodySmall, color = palette.received.onContainer)
                            }
                        }
                    }

                    if (mode == AuthMode.SIGN_UP || mode == AuthMode.SIGN_IN) {
                        val busy = isGoogleBusy || isLaunchingGoogle
                        Surface(
                            color = Color(0xFFF0F7FF),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, palette.expected.accent.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = startGoogleAuth,
                                    enabled = !busy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = Color(0xFF1F2937)
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFFD1D5DB)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("google_oauth_signup_btn")
                                ) {
                                    if (busy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = palette.expected.accent
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Setting up your private Google Sheet...", fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Email,
                                            contentDescription = null,
                                            tint = Color(0xFFEA4335),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (mode == AuthMode.SIGN_UP) "Sign Up with Gmail (Auto Sheet)" else "Continue with Gmail",
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Text(
                                    text = "Automatically creates a private Google Sheet in your own Drive — zero data mix-up between schools.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.expected.onContainer.copy(alpha = 0.85f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = "OR USE SCHOOL ID",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.mutedText,
                                fontWeight = FontWeight.SemiBold
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }

                    when (mode) {
                        AuthMode.SIGN_IN -> SignInForm(
                            autoSyncOnLogin = autoSyncOnLogin,
                            onToggleAutoSync = onToggleAutoSync,
                            onSignIn = onSignIn,
                            onForgotClick = {
                                mode = AuthMode.FORGOT_PASSWORD
                                onClearMessages()
                            },
                            onSwitchToSignUp = {
                                mode = AuthMode.SIGN_UP
                                onClearMessages()
                            }
                        )

                        AuthMode.SIGN_UP -> SignUpForm(
                            onSignUp = onSignUp,
                            onSwitchToSignIn = {
                                mode = AuthMode.SIGN_IN
                                onClearMessages()
                            }
                        )

                        AuthMode.FORGOT_PASSWORD -> ForgotPasswordForm(
                            recoveryInstitution = recoveryInstitution,
                            onLookup = onLookupRecovery,
                            onResetPassword = onResetPassword,
                            onBackToSignIn = {
                                mode = AuthMode.SIGN_IN
                                onClearRecovery()
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Instant Demo Workspace Entry
                    OutlinedButton(
                        onClick = onEnterDemo,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("enter_demo_btn")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = palette.delayed.accent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Try Demo School (24 Students)", fontWeight = FontWeight.SemiBold)
                    }

                    Text(
                        text = "Roles supported: School Admin • Principal • Cashier\nLocal offline storage + private per-school Google Sheet sync",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun AuthTabButton(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (selected) accent else Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.height(44.dp).testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SignInForm(
    autoSyncOnLogin: Boolean,
    onToggleAutoSync: (Boolean) -> Unit,
    onSignIn: (code: String, userIdOrEmail: String, password: String) -> Unit,
    onForgotClick: () -> Unit,
    onSwitchToSignUp: () -> Unit
) {
    val palette = LocalLedgerPalette.current
    var schoolCode by remember { mutableStateOf("") }
    var userIdOrEmail by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "Institution Sign In",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Admin, Principal, or Cashier — sign in with your School Code & User ID.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.mutedText
        )

        OutlinedTextField(
            value = schoolCode,
            onValueChange = { schoolCode = it.uppercase() },
            label = { Text("School Code (required for Principal / Cashier)") },
            placeholder = { Text("e.g. SVM2026") },
            leadingIcon = { Icon(Icons.Rounded.School, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("signin_code_input")
        )
        OutlinedTextField(
            value = userIdOrEmail,
            onValueChange = { userIdOrEmail = it },
            label = { Text("User ID or Admin Email") },
            leadingIcon = { Icon(Icons.Rounded.AccountCircle, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("signin_user_input")
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "Toggle password")
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("signin_password_input")
        )

        Surface(
            color = palette.expected.container.copy(alpha = 0.55f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, palette.expected.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-sync Google Sheet on Login", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = palette.expected.onContainer)
                    Text("One-login automatic data transfer", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                }
                Switch(
                    checked = autoSyncOnLogin,
                    onCheckedChange = onToggleAutoSync,
                    modifier = Modifier.testTag("signin_autosync_switch")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onForgotClick, modifier = Modifier.testTag("forgot_password_link")) {
                Text("Forgot Password?", color = palette.violet, fontWeight = FontWeight.SemiBold)
            }
            TextButton(onClick = onSwitchToSignUp) {
                Text("New School? Sign Up", color = palette.teal, fontWeight = FontWeight.SemiBold)
            }
        }

        Button(
            onClick = { onSignIn(schoolCode, userIdOrEmail, password) },
            colors = ButtonDefaults.buttonColors(containerColor = palette.expected.accent, contentColor = Color.White),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("signin_submit_btn")
        ) {
            Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Sign In", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SignUpForm(
    onSignUp: (
        name: String,
        code: String,
        email: String,
        mobile: String,
        adminUserId: String,
        password: String,
        recoveryQuestion: String,
        recoveryAnswer: String,
        seedSample: Boolean,
        logoPath: String
    ) -> Unit,
    onSwitchToSignIn: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalLedgerPalette.current
    var instName by remember { mutableStateOf("") }
    var instCode by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var adminUserId by remember { mutableStateOf("admin") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var recoveryQ by remember { mutableStateOf("What is your school founding year?") }
    var recoveryA by remember { mutableStateOf("") }
    var seedSample by remember { mutableStateOf(true) }
    var logoPath by remember { mutableStateOf("") }
    var isSavingLogo by remember { mutableStateOf(false) }
    var logoError by remember { mutableStateOf<String?>(null) }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isSavingLogo = true
            logoError = null
            scope.launch {
                LogoStorageHelper.saveLogoFromUri(context, uri)
                    .onSuccess { savedPath -> logoPath = savedPath }
                    .onFailure { logoError = it.message ?: "Could not save selected logo" }
                isSavingLogo = false
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text(
            "Register New Institution",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Create your School Admin account to manage class-wise fees and issue Principal/Cashier logins.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.mutedText
        )

        // Institute Logo Upload Card (zero-permission Android Photo Picker)
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(
                width = 1.dp,
                color = if (logoPath.isNotBlank()) palette.teal.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, palette.gold),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isSavingLogo) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        } else {
                            InstitutionLogoImage(
                                logoPath = logoPath,
                                contentDescription = stringResource(R.string.cd_school_crest),
                                modifier = Modifier.fillMaxSize().padding(4.dp)
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (logoPath.isNotBlank()) "School Logo Selected" else "Institute Logo (Local Display)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (logoPath.isNotBlank()) "Saved privately on this device"
                        else "Upload PNG/JPG to show your school logo in app",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (logoPath.isNotBlank()) palette.teal else palette.mutedText
                    )
                    if (!logoError.isNullOrBlank()) {
                        Text(
                            text = logoError.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.critical.accent
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                logoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isSavingLogo,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.teal.copy(alpha = 0.7f)),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(48.dp).testTag("signup_upload_logo_btn")
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = palette.teal, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (logoPath.isNotBlank()) "Change Logo" else "Upload Logo",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.teal
                            )
                        }
                        if (logoPath.isNotBlank()) {
                            IconButton(
                                onClick = { logoPath = ""; logoError = null },
                                modifier = Modifier.testTag("signup_remove_logo_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove logo",
                                    tint = palette.critical.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = instName,
            onValueChange = { instName = it },
            label = { Text("School / Institution Name *") },
            leadingIcon = { Icon(Icons.Rounded.School, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("signup_name_input")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = instCode,
                onValueChange = { instCode = it.uppercase().take(12) },
                label = { Text("School Code *") },
                placeholder = { Text("SVM26") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(0.9f).testTag("signup_code_input")
            )
            OutlinedTextField(
                value = adminUserId,
                onValueChange = { adminUserId = it.lowercase() },
                label = { Text("Admin User ID *") },
                leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1.1f).testTag("signup_adminid_input")
            )
        }
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Admin Email *") },
            leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("signup_email_input")
        )
        OutlinedTextField(
            value = mobile,
            onValueChange = { mobile = it.filter { c -> c.isDigit() }.take(10) },
            label = { Text("Official Mobile") },
            leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Admin Password (min 6 chars) *") },
            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "Toggle password")
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("signup_password_input")
        )
        OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            label = { Text("Confirm Password *") },
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            isError = confirmPassword.isNotEmpty() && confirmPassword != password,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("signup_confirm_password_input")
        )

        OutlinedTextField(
            value = recoveryQ,
            onValueChange = { recoveryQ = it },
            label = { Text("Security Question (for Forgot Password) *") },
            leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = recoveryA,
            onValueChange = { recoveryA = it },
            label = { Text("Security Answer *") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("signup_recovery_answer_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Pre-load sample class data?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("Turn off to start with an empty school ledger", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
            }
            Switch(checked = seedSample, onCheckedChange = { seedSample = it })
        }

        Button(
            onClick = {
                onSignUp(instName, instCode, email, mobile, adminUserId, password, recoveryQ, recoveryA, seedSample, logoPath)
            },
            enabled = !isSavingLogo && password == confirmPassword && instName.isNotBlank() && instCode.length >= 3 && password.length >= 6 && recoveryA.length >= 2,
            colors = ButtonDefaults.buttonColors(containerColor = palette.teal, contentColor = Color.White),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("signup_submit_btn")
        ) {
            Icon(Icons.Rounded.AppRegistration, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Create Institution Account", fontWeight = FontWeight.Bold)
        }

        TextButton(onClick = onSwitchToSignIn, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Already registered? Sign In", color = palette.expected.accent)
        }
    }
}

@Composable
private fun ForgotPasswordForm(
    recoveryInstitution: InstitutionEntity?,
    onLookup: (String) -> Unit,
    onResetPassword: (answer: String, newPassword: String) -> Unit,
    onBackToSignIn: () -> Unit
) {
    val palette = LocalLedgerPalette.current
    var identifier by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmNew by remember { mutableStateOf("") }
    var showPw by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "Forgot Admin Password",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Verify your institution's security question to set a new Admin password. (Principal & Cashier passwords are reset by School Admin inside Admin → Staff Accounts.)",
            style = MaterialTheme.typography.bodySmall,
            color = palette.mutedText
        )

        if (recoveryInstitution == null) {
            OutlinedTextField(
                value = identifier,
                onValueChange = { identifier = it },
                label = { Text("School Code, Email, or Admin User ID") },
                leadingIcon = { Icon(Icons.Rounded.School, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("forgot_identifier_input")
            )
            Button(
                onClick = { onLookup(identifier) },
                enabled = identifier.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = palette.violet, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("forgot_lookup_btn")
            ) {
                Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Verify Institution", fontWeight = FontWeight.Bold)
            }
        } else {
            Surface(
                color = palette.expected.container,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, palette.expected.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(recoveryInstitution.institutionName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.expected.onContainer)
                    Text("Code: ${recoveryInstitution.institutionCode} • Admin ID: ${recoveryInstitution.adminUserId}", style = MaterialTheme.typography.labelSmall, color = palette.expected.onContainer.copy(alpha = 0.8f))
                    Spacer(Modifier.height(4.dp))
                    Text("Security Question: ${recoveryInstitution.recoveryQuestion}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = palette.expected.onContainer)
                }
            }
            OutlinedTextField(
                value = answer,
                onValueChange = { answer = it },
                label = { Text("Your Security Answer") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("forgot_answer_input")
            )
            OutlinedTextField(
                value = newPassword,
                onValueChange = { newPassword = it },
                label = { Text("New Password (min 6 chars)") },
                visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPw = !showPw }) {
                        Icon(if (showPw) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "Toggle password")
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("forgot_new_password_input")
            )
            OutlinedTextField(
                value = confirmNew,
                onValueChange = { confirmNew = it },
                label = { Text("Confirm New Password") },
                visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                isError = confirmNew.isNotEmpty() && confirmNew != newPassword,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onResetPassword(answer, newPassword) },
                enabled = answer.isNotBlank() && newPassword.length >= 6 && newPassword == confirmNew,
                colors = ButtonDefaults.buttonColors(containerColor = palette.violet, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("forgot_reset_submit_btn")
            ) {
                Icon(Icons.Rounded.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Reset Password", fontWeight = FontWeight.Bold)
            }
        }

        TextButton(onClick = onBackToSignIn, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Back to Sign In", color = palette.expected.accent)
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun AuthScreenPreview() {
    FeeLedgerTheme {
        AuthScreen(
            authError = null,
            authSuccess = null,
            recoveryInstitution = null,
            onSignIn = { _, _, _ -> },
            onSignUp = { _, _, _, _, _, _, _, _, _, _ -> },
            onLookupRecovery = {},
            onResetPassword = { _, _ -> },
            onClearRecovery = {},
            onClearMessages = {},
            onEnterDemo = {}
        )
    }
}
