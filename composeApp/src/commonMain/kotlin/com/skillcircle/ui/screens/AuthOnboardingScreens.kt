package com.skillcircle.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skillcircle.data.SeedData
import com.skillcircle.model.AVAILABILITY_TIME_PRESETS
import com.skillcircle.model.AppLinks
import com.skillcircle.model.AppRoute
import com.skillcircle.model.CalendarDate
import com.skillcircle.model.MAX_BIO_LENGTH
import com.skillcircle.model.MAX_EMAIL_LENGTH
import com.skillcircle.model.MAX_LOCATION_LENGTH
import com.skillcircle.model.MAX_NAME_LENGTH
import com.skillcircle.model.MAX_PASSWORD_LENGTH
import com.skillcircle.model.MAX_PHONE_INPUT_LENGTH
import com.skillcircle.model.MAX_SKILL_NAME_LENGTH
import com.skillcircle.model.SKILL_KIND_TEACH
import com.skillcircle.model.SKILL_KIND_WANT
import com.skillcircle.model.SKILL_TAXONOMY_CATEGORIES
import com.skillcircle.model.SkillCatalogOption
import com.skillcircle.model.daysInGregorianMonth
import com.skillcircle.model.dobBounds
import com.skillcircle.model.filterSkillCatalog
import com.skillcircle.model.formatHour12
import com.skillcircle.model.hasExactSkillCatalogMatch
import com.skillcircle.model.resolveCompletenessSetupRoute
import com.skillcircle.model.validateEmail
import com.skillcircle.model.validateOnboardingCompleteness
import com.skillcircle.model.validatePasswordStrength
import com.skillcircle.model.validatePhone
import com.skillcircle.model.validateProfileDob
import com.skillcircle.model.validateTextLength
import com.skillcircle.model.validateUsernameFull
import com.skillcircle.model.normalizeUsername
import com.skillcircle.platform.PlatformBackHandler
import com.skillcircle.platform.currentLocalDate
import com.skillcircle.platform.rememberPhotoPicker
import com.skillcircle.state.SkillCircleStore
import com.skillcircle.theme.SkillCircleColors
import com.skillcircle.ui.components.DarkGlassCard
import com.skillcircle.ui.components.GlassAvatar
import com.skillcircle.ui.components.GlassCard
import com.skillcircle.ui.components.GlassChip
import com.skillcircle.ui.components.GlassIconButton
import com.skillcircle.ui.components.GlassTag
import com.skillcircle.ui.components.GlassTextField
import com.skillcircle.ui.components.GlassTopBar
import com.skillcircle.ui.components.PrimaryButton
import com.skillcircle.ui.components.ProfileCompletenessCard
import com.skillcircle.ui.components.SecondaryButton
import com.skillcircle.ui.components.SkillCircleCalendarCard
import com.skillcircle.ui.icons.CheckIcon
import com.skillcircle.ui.icons.ChevronBackIcon
import com.skillcircle.ui.icons.ChevronRightIcon
import com.skillcircle.ui.icons.CloseXIcon
import com.skillcircle.ui.icons.EyePasswordIcon
import com.skillcircle.ui.icons.LockIcon
import com.skillcircle.ui.icons.MailIcon
import com.skillcircle.ui.icons.PersonNavIcon
import com.skillcircle.ui.icons.SkillCircleLogoMark
import com.skillcircle.ui.icons.SwapArrowsIcon
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource

@Composable
fun SplashScreen(store: SkillCircleStore) {
    LaunchedEffect(Unit) {
        delay(1100)
        store.finishSplash()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "splashLoader")
    val barFraction by infiniteTransition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "barFraction"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable { store.finishSplash(fromTap = true) }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SkillCircleLogoMark(size = 76.dp)
            Spacer(Modifier.height(22.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)) {
                        append("Skill")
                    }
                    withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = SkillCircleColors.Ink)) {
                        append("Circle")
                    }
                },
                fontSize = 32.sp,
                letterSpacing = (-0.6).sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Teach what you know. Learn what you don't.",
                fontSize = 14.sp,
                color = SkillCircleColors.Secondary,
                textAlign = TextAlign.Center
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.7f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(barFraction)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(SkillCircleColors.Ink)
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = "Made in Belagavi",
                fontSize = 12.sp,
                color = SkillCircleColors.Faint
            )
        }
    }
}

@Composable
fun OnboardingScreen(store: SkillCircleStore) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Floating overlapping skill swap preview cards
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 18.dp)
        ) {
            GlassCard(
                strong = false,
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .align(Alignment.TopStart)
                    .padding(top = 24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassAvatar(initials = "AK", size = 46.dp, toneSeed = "Ananya")
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Ananya Kulkarni", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = SkillCircleColors.Ink)
                        Text("Teaches Classical Guitar", fontSize = 13.sp, color = SkillCircleColors.Secondary)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassTag("Guitar")
                    GlassTag("Music theory")
                }
            }

            GlassCard(
                strong = false,
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .align(Alignment.CenterEnd)
                    .offset(y = 26.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassAvatar(initials = "RN", size = 46.dp, toneSeed = "Rahul")
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Rahul Naik", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = SkillCircleColors.Ink)
                        Text("Wants to learn Guitar", fontSize = 13.sp, color = SkillCircleColors.Secondary)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassTag("Python")
                    GlassTag("Web basics")
                }
            }

            // Center glass swap badge between cards
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-42).dp)
                    .size(46.dp)
                    .shadow(10.dp, CircleShape, ambientColor = SkillCircleColors.ShadowTint.copy(alpha = 0.16f))
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(listOf(SkillCircleColors.GlassStrongTop, SkillCircleColors.GlassStrongBottom)),
                        CircleShape
                    )
                    .border(1.dp, SkillCircleColors.GlassRim, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                SwapArrowsIcon(tint = SkillCircleColors.Ink, size = 20.dp)
            }

            DarkGlassCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 26.dp)
            ) {
                Text("+1 credit", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }

        Column(modifier = Modifier.padding(bottom = 8.dp)) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = SkillCircleColors.Ink, fontWeight = FontWeight.Bold)) {
                        append("Swap skills,\n")
                    }
                    withStyle(SpanStyle(color = SkillCircleColors.Accent, fontWeight = FontWeight.Bold)) {
                        append("not money.")
                    }
                },
                fontSize = 36.sp,
                lineHeight = 41.sp,
                letterSpacing = (-0.8).sp
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Teach for an hour and earn a credit. Spend it to learn skills across SkillCircle.",
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = SkillCircleColors.Secondary
            )
            Spacer(Modifier.height(24.dp))
            PrimaryButton(
                text = "Get started",
                onClick = { store.navigate(AppRoute.CreateAccount) },
                modifier = Modifier.fillMaxWidth(),
                height = 54.dp,
                fontSize = 16
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "I already have an account",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = SkillCircleColors.Ink,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { store.navigate(AppRoute.Login) }
                    .padding(vertical = 6.dp)
            )
        }
    }
}

@Composable
fun LoginScreen(store: SkillCircleStore) {
    val prefillEmail = store.prefillLoginEmail()
    var identifier by remember { mutableStateOf(prefillEmail) }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf(prefillEmail) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            SkillCircleLogoMark(size = 24.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Skill") }
                    withStyle(SpanStyle(fontWeight = FontWeight.Normal)) { append("Circle") }
                },
                fontSize = 19.sp,
                color = SkillCircleColors.Ink
            )
        }

        Spacer(Modifier.height(26.dp))
        Text(
            text = "Welcome back",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.6).sp,
            color = SkillCircleColors.Ink
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Log in to continue swapping skills.",
            fontSize = 15.sp,
            color = SkillCircleColors.Secondary
        )

        Spacer(Modifier.height(22.dp))

        GlassCard(cornerRadius = 26.dp, contentPadding = PaddingValues(18.dp)) {
            Text("Email", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = SkillCircleColors.Secondary)
            Spacer(Modifier.height(8.dp))
            GlassTextField(
                value = identifier,
                onValueChange = { identifier = it },
                placeholder = "you@email.com",
                leading = { MailIcon(tint = SkillCircleColors.Secondary, size = 19.dp) },
                inputTestTag = "login_email_input"
            )

            Spacer(Modifier.height(16.dp))
            Text("Password", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = SkillCircleColors.Secondary)
            Spacer(Modifier.height(8.dp))
            GlassTextField(
                value = password,
                onValueChange = { password = it },
                placeholder = "••••••••",
                isPassword = true,
                passwordVisible = showPassword,
                leading = { LockIcon(tint = SkillCircleColors.Secondary, size = 19.dp) },
                trailing = {
                    EyePasswordIcon(
                        visible = showPassword,
                        tint = SkillCircleColors.Secondary,
                        size = 19.dp,
                        modifier = Modifier.clickable { showPassword = !showPassword }
                    )
                },
                inputTestTag = "login_password_input"
            )

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { store.setRememberPasswordEnabled(!store.rememberPassword) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (store.rememberPassword) SkillCircleColors.Ink else Color.White.copy(alpha = 0.7f))
                            .border(
                                1.2.dp,
                                if (store.rememberPassword) SkillCircleColors.Ink else SkillCircleColors.Faint,
                                RoundedCornerShape(6.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (store.rememberPassword) {
                            CheckIcon(tint = Color.White, size = 13.dp)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("Remember me", fontSize = 13.sp, color = SkillCircleColors.Secondary)
                }
                Text(
                    text = "Forgot password?",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SkillCircleColors.Accent,
                    modifier = Modifier.clickable { showForgotDialog = true }
                )
            }

            Spacer(Modifier.height(22.dp))
            PrimaryButton(
                text = if (store.isAuthBusy) "Signing in..." else "Log in",
                onClick = {
                    if (identifier.isBlank() || password.isBlank()) {
                        store.showToast("Please enter email and password")
                    } else {
                        store.completeLogin(identifier, password)
                    }
                },
                enabled = !store.isAuthBusy,
                modifier = Modifier.fillMaxWidth().testTag("login_submit_button"),
                height = 52.dp
            )
        }

        Spacer(Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = SkillCircleColors.Hairline)
            Text("  or  ", fontSize = 13.sp, color = SkillCircleColors.Faint)
            HorizontalDivider(modifier = Modifier.weight(1f), color = SkillCircleColors.Hairline)
        }

        Spacer(Modifier.height(26.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("New to SkillCircle?", fontSize = 13.sp, color = SkillCircleColors.Secondary)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Create an account",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = SkillCircleColors.Ink,
                modifier = Modifier.clickable { store.navigate(AppRoute.CreateAccount) }
            )
        }
    }

    if (showForgotDialog) {
        PlatformBackHandler(enabled = true) { showForgotDialog = false }
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            containerColor = SkillCircleColors.Base,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Reset password", fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Enter your SkillCircle account email to receive a password reset link.",
                        fontSize = 13.sp,
                        color = SkillCircleColors.Secondary
                    )
                    GlassTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        placeholder = "Email address",
                        leading = { MailIcon(size = 18.dp) }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val err = validateEmail(resetEmail)
                    if (err != null) {
                        store.showToast(err)
                    } else {
                        showForgotDialog = false
                        store.sendPasswordReset(resetEmail)
                    }
                }) {
                    Text("Send link", color = SkillCircleColors.Accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) {
                    Text("Cancel", color = SkillCircleColors.Secondary)
                }
            }
        )
    }
}

@Composable
fun CreateAccountScreen(store: SkillCircleStore) {
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        StepHeader(
            stepText = "Step 1 of 5",
            progress = 0.20f,
            onBack = { store.navigateBack() }
        )

        Spacer(Modifier.height(16.dp))
        Text(
            text = "Create account",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.6).sp,
            color = SkillCircleColors.Ink
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Earn time credits by sharing what you know.",
            fontSize = 15.sp,
            color = SkillCircleColors.Secondary
        )

        Spacer(Modifier.height(18.dp))
        GlassCard(cornerRadius = 26.dp, contentPadding = PaddingValues(18.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassTextField(
                    value = firstName,
                    onValueChange = { if (it.length <= MAX_NAME_LENGTH) firstName = it },
                    placeholder = "First name",
                    leading = { PersonNavIcon(size = 18.dp, tint = SkillCircleColors.Secondary) },
                    modifier = Modifier.weight(1f),
                    inputTestTag = "register_first_name_input"
                )
                GlassTextField(
                    value = lastName,
                    onValueChange = { if (it.length <= MAX_NAME_LENGTH) lastName = it },
                    placeholder = "Last name",
                    modifier = Modifier.weight(1f),
                    inputTestTag = "register_last_name_input"
                )
            }
            Spacer(Modifier.height(12.dp))
            GlassTextField(
                value = username,
                onValueChange = { raw ->
                    username = raw.replace(" ", "").removePrefix("@").lowercase().take(24)
                },
                placeholder = "Username * (e.g. aarav_dev)",
                leading = {
                    Text(
                        text = "@",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Secondary
                    )
                },
                inputTestTag = "register_username_input"
            )
            val usernameError = if (username.isNotBlank()) validateUsernameFull(username) else null
            if (usernameError != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = usernameError,
                    fontSize = 12.sp,
                    color = SkillCircleColors.Accent
                )
            }
            Spacer(Modifier.height(12.dp))
            GlassTextField(
                value = phone,
                onValueChange = { if (it.length <= MAX_PHONE_INPUT_LENGTH) phone = it },
                placeholder = "Phone (optional)",
                inputTestTag = "register_phone_input"
            )
            val phoneError = if (phone.isNotBlank()) validatePhone(phone, required = false) else null
            if (phoneError != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = phoneError,
                    fontSize = 12.sp,
                    color = SkillCircleColors.Accent
                )
            }
            Spacer(Modifier.height(12.dp))
            GlassTextField(
                value = email,
                onValueChange = { if (it.length <= MAX_EMAIL_LENGTH) email = it },
                placeholder = "Email",
                leading = { MailIcon(size = 18.dp) },
                inputTestTag = "register_email_input"
            )
            val emailError = if (email.isNotBlank()) validateEmail(email) else null
            if (emailError != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = emailError,
                    fontSize = 12.sp,
                    color = SkillCircleColors.Accent
                )
            }
            Spacer(Modifier.height(12.dp))
            GlassTextField(
                value = password,
                onValueChange = { if (it.length <= MAX_PASSWORD_LENGTH) password = it },
                placeholder = "Password (8+ chars, letter & number)",
                isPassword = true,
                passwordVisible = showPassword,
                leading = { LockIcon(size = 18.dp) },
                trailing = {
                    EyePasswordIcon(
                        visible = showPassword,
                        size = 18.dp,
                        modifier = Modifier.clickable { showPassword = !showPassword }
                    )
                },
                inputTestTag = "register_password_input"
            )
            val passwordError = if (password.isNotBlank()) validatePasswordStrength(password) else null
            if (passwordError != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = passwordError,
                    fontSize = 12.sp,
                    color = SkillCircleColors.Accent
                )
            }
            Spacer(Modifier.height(20.dp))
            PrimaryButton(
                text = if (store.isAuthBusy) "Creating account..." else "Continue",
                onClick = {
                    val err = validateTextLength(firstName, "First name", MAX_NAME_LENGTH, required = true)
                        ?: validateTextLength(lastName, "Last name", MAX_NAME_LENGTH, required = false)
                        ?: validateEmail(email)
                        ?: validatePhone(phone, required = false)
                        ?: validateUsernameFull(username)
                        ?: validatePasswordStrength(password)
                    if (err != null) {
                        store.showToast(err)
                    } else {
                        store.beginRegistration(firstName, lastName, username, phone, email, password)
                    }
                },
                enabled = !store.isAuthBusy,
                modifier = Modifier.fillMaxWidth().testTag("register_continue_button")
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Privacy Policy",
                    fontSize = 12.sp,
                    color = SkillCircleColors.Secondary,
                    modifier = Modifier.clickable { store.openExternalLink(AppLinks.PRIVACY_POLICY_URL) }
                )
                Text("  ·  ", fontSize = 12.sp, color = SkillCircleColors.Faint)
                Text(
                    text = "Terms of Service",
                    fontSize = 12.sp,
                    color = SkillCircleColors.Secondary,
                    modifier = Modifier.clickable { store.openExternalLink(AppLinks.TERMS_OF_SERVICE_URL) }
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Text("Already have an account? ", fontSize = 14.sp, color = SkillCircleColors.Secondary)
            Text(
                text = "Log in",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = SkillCircleColors.Ink,
                modifier = Modifier.clickable { store.navigate(AppRoute.Login) }
            )
        }
    }
}

@Composable
fun PersonalDobScreen(store: SkillCircleStore, fromAccount: Boolean) {
    // Streamlined transition: direct date of birth glass view into Your skills (Step 2 of 3)
    val profile = store.userProfile
    val today = remember { currentLocalDate() }
    val (minDob, maxDob) = remember(today) { dobBounds(today) }
    var dobMonthIndex by remember(profile.dobMonthIndex) { mutableStateOf(profile.dobMonthIndex.coerceIn(0, 11)) }
    var dobYear by remember(profile.dobYear) { mutableStateOf(profile.dobYear) }
    var dobDay by remember(profile.dobDay) { mutableStateOf(profile.dobDay) }
    val dobError = validateProfileDob(dobYear, dobMonthIndex, dobDay, today)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            StepHeader(
                stepText = if (fromAccount) "Details" else "Step 2 of 5",
                progress = 0.40f,
                onBack = { store.navigateBack() }
            )
            Spacer(Modifier.height(14.dp))
            Text("Your birth date", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
            Spacer(Modifier.height(6.dp))
            Text(
                "Used to personalize your profile and verify eligibility.",
                fontSize = 14.sp,
                color = SkillCircleColors.Secondary
            )
            Spacer(Modifier.height(20.dp))
            SkillCircleCalendarCard(
                monthIndex = dobMonthIndex,
                year = dobYear,
                selectedDay = dobDay,
                showYearInTitle = true,
                mondayFirst = false,
                minDate = minDob,
                maxDate = maxDob,
                onPreviousMonth = {
                    val newM = if (dobMonthIndex == 0) 11 else dobMonthIndex - 1
                    val newY = if (dobMonthIndex == 0) dobYear - 1 else dobYear
                    if (newY > minDob.year || (newY == minDob.year && newM >= minDob.month - 1)) {
                        val maxDayInMonth = daysInGregorianMonth(newY, newM + 1)
                        val clampedDay = dobDay.coerceIn(1, maxDayInMonth)
                        dobMonthIndex = newM
                        dobYear = newY
                        dobDay = if (newY == minDob.year && newM == minDob.month - 1) {
                            clampedDay.coerceAtLeast(minDob.dayOfMonth)
                        } else {
                            clampedDay
                        }
                    }
                },
                onNextMonth = {
                    val newM = (dobMonthIndex + 1) % 12
                    val newY = if (dobMonthIndex == 11) dobYear + 1 else dobYear
                    if (newY < maxDob.year || (newY == maxDob.year && newM <= maxDob.month - 1)) {
                        val maxDayInMonth = daysInGregorianMonth(newY, newM + 1)
                        val clampedDay = dobDay.coerceIn(1, maxDayInMonth)
                        dobMonthIndex = newM
                        dobYear = newY
                        dobDay = if (newY == maxDob.year && newM == maxDob.month - 1) {
                            clampedDay.coerceAtMost(maxDob.dayOfMonth)
                        } else {
                            clampedDay
                        }
                    }
                },
                onDayClick = { day ->
                    val candidate = CalendarDate(dobYear, dobMonthIndex + 1, day)
                    if (candidate in minDob..maxDob) {
                        dobDay = day
                    }
                }
            )
            if (dobError != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = dobError,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = SkillCircleColors.Accent
                )
            }
        }
        PrimaryButton(
            text = "Continue to skills",
            onClick = {
                val err = validateProfileDob(dobYear, dobMonthIndex, dobDay, today)
                if (err != null) {
                    store.showToast(err)
                    return@PrimaryButton
                }
                if (dobYear != profile.dobYear || dobMonthIndex != profile.dobMonthIndex || dobDay != profile.dobDay) {
                    val chosenMonth = dobMonthIndex
                    val chosenYear = dobYear
                    val chosenDay = dobDay
                    store.updateProfile(
                        onSuccess = { store.navigate(AppRoute.PersonalCore(fromAccount)) }
                    ) {
                        copy(dobMonthIndex = chosenMonth, dobYear = chosenYear, dobDay = chosenDay)
                    }
                } else {
                    store.navigate(AppRoute.PersonalCore(fromAccount))
                }
            },
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        )
    }
}

/**
 * Screen 04: Sign up / Edit Skills matching 04_Signup_Skills.png
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalCoreScreen(store: SkillCircleStore, fromAccount: Boolean) {
    val teachSkills = remember(store.userSkillsRevision, store.userProfile.skillOwned) {
        store.parsedTeachSkills()
    }
    val wantSkillEntries = remember(store.userSkillsRevision, store.userProfile.achievements) {
        store.parsedWantSkillEntries()
    }
    val taxonomyCatalog = remember(store.userSkillsRevision, store.skillTaxonomy.size) {
        store.availableSkillCatalogOptions()
    }
    var showAddTeachDialog by remember { mutableStateOf(false) }
    var showAddWantDialog by remember { mutableStateOf(false) }
    var showValidationErrors by remember { mutableStateOf(false) }
    val completeness = store.profileCompleteness
    val quickTaxonomyOptions = remember(taxonomyCatalog) {
        val preferredIds = listOf("guitar", "cooking", "photography", "kannada", "python", "ui_ux")
        val preferred = preferredIds.mapNotNull { pid -> taxonomyCatalog.firstOrNull { it.id == pid } }
        (preferred + taxonomyCatalog).distinctBy { it.id }.take(6)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        StepHeader(
            stepText = if (fromAccount) "My skills" else "Step 3 of 5",
            progress = 0.60f,
            onBack = { store.navigateBack() }
        )

        Spacer(Modifier.height(14.dp))
        Text(
            text = "Your skills",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.6).sp,
            color = SkillCircleColors.Ink
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Add at least one skill you can teach and one skill you want to learn.",
            fontSize = 15.sp,
            color = SkillCircleColors.Secondary
        )

        Spacer(Modifier.height(16.dp))
        ProfileCompletenessCard(
            completeness = completeness,
            title = if (fromAccount) "Profile completeness" else "Onboarding progress",
            strong = false,
            onMissingItemClick = { item ->
                val target = resolveCompletenessSetupRoute(item, fromAccount = fromAccount)
                if (target != AppRoute.PersonalCore(fromAccount = fromAccount)) {
                    store.navigate(target)
                }
            }
        )

        Spacer(Modifier.height(16.dp))

        // I can teach card
        GlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("I can teach", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                Text(
                    text = if (teachSkills.isEmpty()) "Required" else "${teachSkills.size} added",
                    fontSize = 13.sp,
                    fontWeight = if (teachSkills.isEmpty()) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (teachSkills.isEmpty()) SkillCircleColors.Accent else SkillCircleColors.Faint
                )
            }
            Spacer(Modifier.height(12.dp))
            if (teachSkills.isEmpty()) {
                val teachMessage = if (showValidationErrors) {
                    "Add at least one skill you can teach to continue."
                } else {
                    "Required: add at least one skill you can teach for 1 credit / hr."
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (showValidationErrors) SkillCircleColors.TagPeachBg
                            else Color.White.copy(alpha = 0.65f)
                        )
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = teachMessage,
                        fontSize = 13.sp,
                        fontWeight = if (showValidationErrors) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (showValidationErrors) SkillCircleColors.TagPeachText else SkillCircleColors.Secondary
                    )
                }
            }
            teachSkills.forEach { entry ->
                val nextLevel = SeedData.skillLevels[
                    (SeedData.skillLevels.indexOfFirst { it.equals(entry.level, ignoreCase = true) } + 1)
                        .mod(SeedData.skillLevels.size)
                ]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.80f))
                        .border(0.8.dp, Color.White, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = SkillCircleColors.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entry.category.isNotBlank()) {
                            Text(
                                text = entry.category,
                                fontSize = 11.sp,
                                color = SkillCircleColors.Faint
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(SkillCircleColors.Base)
                            .border(0.8.dp, SkillCircleColors.Hairline, RoundedCornerShape(10.dp))
                            .clickable {
                                store.updateSkillLevel(
                                    kind = SKILL_KIND_TEACH,
                                    skillId = entry.skillId,
                                    name = entry.name,
                                    newLevel = nextLevel
                                )
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = entry.level,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = SkillCircleColors.Secondary
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    CloseXIcon(
                        tint = SkillCircleColors.Faint,
                        size = 14.dp,
                        modifier = Modifier.clickable {
                            store.removeTeachSkill(entry.name, entry.skillId)
                        }
                    )
                }
            }
            Text(
                text = "+ Add a skill",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = SkillCircleColors.Accent,
                modifier = Modifier
                    .clickable { showAddTeachDialog = true }
                    .padding(vertical = 4.dp)
            )
        }

        Spacer(Modifier.height(14.dp))

        // I want to learn card
        GlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("I want to learn", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                Text(
                    text = if (wantSkillEntries.isEmpty()) "Required" else "${wantSkillEntries.size} added",
                    fontSize = 13.sp,
                    fontWeight = if (wantSkillEntries.isEmpty()) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (wantSkillEntries.isEmpty()) SkillCircleColors.Accent else SkillCircleColors.Faint
                )
            }
            Spacer(Modifier.height(12.dp))
            if (wantSkillEntries.isEmpty()) {
                val learnMessage = if (showValidationErrors) {
                    "Choose at least one skill you want to learn to continue."
                } else {
                    "Required: choose at least one skill you want to learn."
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (showValidationErrors) SkillCircleColors.TagPeachBg
                            else Color.White.copy(alpha = 0.65f)
                        )
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = learnMessage,
                        fontSize = 13.sp,
                        fontWeight = if (showValidationErrors) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (showValidationErrors) SkillCircleColors.TagPeachText else SkillCircleColors.Secondary
                    )
                }
            }
            wantSkillEntries.forEach { entry ->
                val nextLevel = SeedData.skillLevels[
                    (SeedData.skillLevels.indexOfFirst { it.equals(entry.level, ignoreCase = true) } + 1)
                        .mod(SeedData.skillLevels.size)
                ]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.80f))
                        .border(0.8.dp, Color.White, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = SkillCircleColors.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entry.category.isNotBlank()) {
                            Text(
                                text = entry.category,
                                fontSize = 11.sp,
                                color = SkillCircleColors.Faint
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(SkillCircleColors.Base)
                            .border(0.8.dp, SkillCircleColors.Hairline, RoundedCornerShape(10.dp))
                            .clickable {
                                store.updateSkillLevel(
                                    kind = SKILL_KIND_WANT,
                                    skillId = entry.skillId,
                                    name = entry.name,
                                    newLevel = nextLevel
                                )
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = entry.level,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = SkillCircleColors.Secondary
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    CloseXIcon(
                        tint = SkillCircleColors.Faint,
                        size = 14.dp,
                        modifier = Modifier.clickable {
                            store.removeWantSkill(entry.name, entry.skillId)
                        }
                    )
                }
            }
            if (quickTaxonomyOptions.isNotEmpty()) {
                Text(
                    text = "Popular skills",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = SkillCircleColors.Faint
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickTaxonomyOptions.forEach { option ->
                        val selected = wantSkillEntries.any {
                            it.skillId.equals(option.id, ignoreCase = true) ||
                                it.name.equals(option.name, ignoreCase = true)
                        }
                        GlassChip(
                            label = option.name,
                            selected = selected,
                            onClick = {
                                store.toggleWantSkill(
                                    skill = option.name,
                                    level = "Beginner",
                                    skillId = option.id,
                                    category = option.category
                                )
                            }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            Text(
                text = "+ Browse or suggest skill",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = SkillCircleColors.Accent,
                modifier = Modifier
                    .clickable { showAddWantDialog = true }
                    .padding(vertical = 4.dp)
            )
        }

        if (fromAccount) {
            Spacer(Modifier.height(14.dp))
            GlassCard(
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(16.dp),
                onClick = { store.navigate(AppRoute.PersonalAvailability(fromAccount = true)) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Availability",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = SkillCircleColors.Ink
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = if (store.freeDays.isEmpty()) {
                                "Required for matching — tap to choose your free days"
                            } else {
                                store.myAvailabilitySummary()
                            },
                            fontSize = 13.sp,
                            color = if (store.freeDays.isEmpty()) SkillCircleColors.Accent else SkillCircleColors.Secondary
                        )
                    }
                    ChevronRightIcon(tint = SkillCircleColors.Secondary, size = 18.dp)
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        PrimaryButton(
            text = if (fromAccount) "Save skills" else "Continue to availability",
            onClick = {
                if (fromAccount) {
                    val missingSkillsMessage = when {
                        teachSkills.isEmpty() -> "Skills saved — add a teach skill to enable matching."
                        wantSkillEntries.isEmpty() -> "Skills saved — add a learn skill to enable matching."
                        else -> "Skills saved"
                    }
                    store.navigateBack()
                    store.showToast(missingSkillsMessage)
                } else {
                    when {
                        teachSkills.isEmpty() -> {
                            showValidationErrors = true
                            store.showToast("Add at least one skill you can teach to continue.")
                        }
                        wantSkillEntries.isEmpty() -> {
                            showValidationErrors = true
                            store.showToast("Choose at least one skill you want to learn to continue.")
                        }
                        else -> store.navigate(AppRoute.PersonalAvailability(fromAccount = false))
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            height = 54.dp
        )
        Spacer(Modifier.height(16.dp))
    }

    if (showAddTeachDialog) {
        SkillTaxonomyPickerDialog(
            title = "Add a skill you teach",
            catalog = taxonomyCatalog,
            defaultLevel = "Intermediate",
            onDismiss = { showAddTeachDialog = false },
            onConfirm = { option, customName, category, level ->
                val targetName = option?.name ?: customName
                val err = validateTextLength(targetName, "Skill name", MAX_SKILL_NAME_LENGTH, required = true)
                if (err != null) {
                    store.showToast(err)
                } else if (
                    store.addTeachSkill(
                        name = targetName,
                        level = level,
                        skillId = option?.id.orEmpty(),
                        category = option?.category ?: category
                    )
                ) {
                    showAddTeachDialog = false
                }
            }
        )
    }

    if (showAddWantDialog) {
        SkillTaxonomyPickerDialog(
            title = "Add a skill to learn",
            catalog = taxonomyCatalog,
            defaultLevel = "Beginner",
            onDismiss = { showAddWantDialog = false },
            onConfirm = { option, customName, category, level ->
                val targetName = option?.name ?: customName
                val err = validateTextLength(targetName, "Skill name", MAX_SKILL_NAME_LENGTH, required = true)
                if (err != null) {
                    store.showToast(err)
                } else if (
                    store.addWantSkill(
                        name = targetName,
                        level = level,
                        skillId = option?.id.orEmpty(),
                        category = option?.category ?: category
                    )
                ) {
                    showAddWantDialog = false
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalAvailabilityScreen(store: SkillCircleStore, fromAccount: Boolean) {
    val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")
    var showValidationErrors by remember { mutableStateOf(false) }
    val completeness = store.profileCompleteness

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        StepHeader(
            stepText = if (fromAccount) "Availability" else "Step 4 of 5",
            progress = 0.80f,
            onBack = { store.navigateBack() }
        )

        Spacer(Modifier.height(14.dp))
        Text(
            text = "Your availability",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.6).sp,
            color = SkillCircleColors.Ink
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Choose at least one day and time window so peers can schedule swaps with you.",
            fontSize = 15.sp,
            color = SkillCircleColors.Secondary
        )

        Spacer(Modifier.height(16.dp))
        ProfileCompletenessCard(
            completeness = completeness,
            title = if (fromAccount) "Profile completeness" else "Onboarding progress",
            strong = false,
            onMissingItemClick = { item ->
                val target = resolveCompletenessSetupRoute(item, fromAccount = fromAccount)
                if (target != AppRoute.PersonalAvailability(fromAccount = fromAccount)) {
                    store.navigate(target)
                }
            }
        )

        Spacer(Modifier.height(16.dp))

        GlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("When are you free?", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                Text(
                    text = if (store.freeDays.isEmpty()) "Required" else "${store.freeDays.size} days",
                    fontSize = 13.sp,
                    fontWeight = if (store.freeDays.isEmpty()) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (store.freeDays.isEmpty()) SkillCircleColors.Accent else SkillCircleColors.Faint
                )
            }
            Spacer(Modifier.height(12.dp))
            if (store.freeDays.isEmpty()) {
                val availabilityMessage = if (showValidationErrors) {
                    "Select at least one day you are available to swap."
                } else {
                    "Required: tap at least one day below so matches can book time with you."
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (showValidationErrors) SkillCircleColors.TagPeachBg
                            else Color.White.copy(alpha = 0.65f)
                        )
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = availabilityMessage,
                        fontSize = 13.sp,
                        fontWeight = if (showValidationErrors) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (showValidationErrors) SkillCircleColors.TagPeachText else SkillCircleColors.Secondary
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                dayLetters.forEachIndexed { idx, letter ->
                    val active = idx in store.freeDays
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (active) SkillCircleColors.Ink else Color.White.copy(alpha = 0.80f))
                            .border(0.8.dp, Color.White, CircleShape)
                            .clickable { store.toggleFreeDay(idx) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = letter,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) Color.White else SkillCircleColors.Secondary
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Time range",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = SkillCircleColors.Secondary
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AVAILABILITY_TIME_PRESETS.forEach { preset ->
                    val selected = store.defaultAvailabilityStartHour == preset.startHour &&
                        store.defaultAvailabilityEndHour == preset.endHour
                    GlassChip(
                        label = preset.label,
                        selected = selected,
                        onClick = { store.updateAvailabilityTimeRange(preset.startHour, preset.endHour, showSavedToast = false) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.72f))
                        .border(0.8.dp, Color.White, RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("From", fontSize = 11.sp, color = SkillCircleColors.Secondary)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable(enabled = store.defaultAvailabilityStartHour > 0) {
                                    store.updateAvailabilityTimeRange(
                                        store.defaultAvailabilityStartHour - 1,
                                        store.defaultAvailabilityEndHour,
                                        showSavedToast = false
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) { Text("−", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink) }
                        Text(
                            text = formatHour12(store.defaultAvailabilityStartHour),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SkillCircleColors.Ink
                        )
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable(enabled = store.defaultAvailabilityStartHour + 1 < store.defaultAvailabilityEndHour) {
                                    store.updateAvailabilityTimeRange(
                                        store.defaultAvailabilityStartHour + 1,
                                        store.defaultAvailabilityEndHour,
                                        showSavedToast = false
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) { Text("+", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink) }
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.72f))
                        .border(0.8.dp, Color.White, RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("To", fontSize = 11.sp, color = SkillCircleColors.Secondary)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable(enabled = store.defaultAvailabilityEndHour - 1 > store.defaultAvailabilityStartHour) {
                                    store.updateAvailabilityTimeRange(
                                        store.defaultAvailabilityStartHour,
                                        store.defaultAvailabilityEndHour - 1,
                                        showSavedToast = false
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) { Text("−", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink) }
                        Text(
                            text = formatHour12(store.defaultAvailabilityEndHour),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SkillCircleColors.Ink
                        )
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable(enabled = store.defaultAvailabilityEndHour < 24) {
                                    store.updateAvailabilityTimeRange(
                                        store.defaultAvailabilityStartHour,
                                        store.defaultAvailabilityEndHour + 1,
                                        showSavedToast = false
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) { Text("+", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink) }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Preferred mode",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = SkillCircleColors.Secondary
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Online", "In person", "Both").forEach { mode ->
                    GlassChip(
                        label = mode,
                        selected = store.preferredSwapMode == mode,
                        onClick = { store.updatePreferredSwapMode(mode) }
                    )
                }
            }
            if (store.freeDays.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Shown on your profile: ${store.myAvailabilitySummary()}",
                    fontSize = 12.sp,
                    color = SkillCircleColors.Secondary
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        PrimaryButton(
            text = if (fromAccount) "Save availability" else "Continue",
            onClick = {
                if (fromAccount) {
                    val msg = if (store.freeDays.isEmpty()) {
                        "Select at least one day to enable matching."
                    } else {
                        "Availability saved"
                    }
                    store.navigateBack()
                    store.showToast(msg)
                } else {
                    if (store.freeDays.isEmpty()) {
                        showValidationErrors = true
                        store.showToast("Select at least one day you are available to swap.")
                        return@PrimaryButton
                    }
                    store.navigate(AppRoute.PersonalBio(fromAccount = false))
                }
            },
            modifier = Modifier.fillMaxWidth(),
            height = 54.dp
        )
        Spacer(Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkillTaxonomyPickerDialog(
    title: String,
    catalog: List<SkillCatalogOption>,
    defaultLevel: String,
    onDismiss: () -> Unit,
    onConfirm: (selectedOption: SkillCatalogOption?, customName: String, category: String, level: String) -> Unit
) {
    PlatformBackHandler(enabled = true) { onDismiss() }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf("All") }
    var customCategory by remember { mutableStateOf("Other") }
    var selectedOption by remember { mutableStateOf<SkillCatalogOption?>(null) }
    var selectedLevel by remember { mutableStateOf(defaultLevel) }
    val filteredOptions = remember(catalog, searchQuery, selectedCategoryFilter) {
        filterSkillCatalog(catalog, searchQuery, selectedCategoryFilter)
    }
    val hasExactMatch = remember(catalog, searchQuery) {
        hasExactSkillCatalogMatch(catalog, searchQuery)
    }
    val trimmedQuery = searchQuery.trim()
    val suggestMode = selectedOption == null && trimmedQuery.isNotEmpty() && !hasExactMatch

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SkillCircleColors.Base,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassTextField(
                    value = searchQuery,
                    onValueChange = { raw ->
                        if (raw.length <= MAX_SKILL_NAME_LENGTH) {
                            searchQuery = raw
                            if (selectedOption != null && !selectedOption!!.name.equals(raw.trim(), ignoreCase = true)) {
                                selectedOption = null
                            }
                        }
                    },
                    placeholder = "Search skills or suggest your own..."
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (listOf("All") + SKILL_TAXONOMY_CATEGORIES.filter { it != "Other" }).forEach { cat ->
                        GlassChip(
                            label = cat,
                            selected = selectedCategoryFilter == cat,
                            onClick = {
                                selectedCategoryFilter = cat
                                if (cat != "All") customCategory = cat
                            }
                        )
                    }
                }
                Text(
                    text = "Level",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SkillCircleColors.Secondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SeedData.skillLevels.forEach { lvl ->
                        GlassChip(
                            label = lvl,
                            selected = selectedLevel == lvl,
                            onClick = { selectedLevel = lvl }
                        )
                    }
                }
                if (filteredOptions.isNotEmpty()) {
                    Text(
                        text = "Choose from catalog",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SkillCircleColors.Secondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filteredOptions.take(24).forEach { option ->
                            val isSelected = selectedOption?.id == option.id
                            GlassChip(
                                label = option.name,
                                selected = isSelected,
                                onClick = {
                                    selectedOption = option
                                    searchQuery = option.name
                                    customCategory = option.category
                                }
                            )
                        }
                    }
                }
                if (suggestMode) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.80f))
                            .border(0.8.dp, SkillCircleColors.Hairline, RoundedCornerShape(14.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Not listed? Suggest \"$trimmedQuery\" as a custom skill",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SkillCircleColors.Ink
                        )
                        Text(
                            text = "Pick a category (${trimmedQuery.length}/$MAX_SKILL_NAME_LENGTH chars)",
                            fontSize = 11.sp,
                            color = SkillCircleColors.Faint
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SKILL_TAXONOMY_CATEGORIES.forEach { cat ->
                                GlassChip(
                                    label = cat,
                                    selected = customCategory == cat,
                                    onClick = { customCategory = cat }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val matched = selectedOption ?: catalog.firstOrNull {
                    it.name.equals(trimmedQuery, ignoreCase = true) ||
                        it.id.equals(trimmedQuery, ignoreCase = true)
                }
                onConfirm(matched, trimmedQuery, customCategory, selectedLevel)
            }) {
                Text(
                    text = if (suggestMode) "Suggest & add" else "Add",
                    fontWeight = FontWeight.Bold,
                    color = SkillCircleColors.Ink
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SkillCircleColors.Secondary)
            }
        }
    )
}

@Composable
fun PersonalBioScreen(store: SkillCircleStore, fromAccount: Boolean) {
    val profile = store.userProfile
    var firstName by remember { mutableStateOf(profile.firstName) }
    var lastName by remember { mutableStateOf(profile.lastName) }
    var username by remember { mutableStateOf(profile.username) }
    var location by remember { mutableStateOf(profile.location) }
    var bio by remember { mutableStateOf(profile.description) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        StepHeader(
            stepText = if (fromAccount) "Personal details" else "Step 5 of 5",
            progress = 0.92f,
            onBack = { store.navigateBack() }
        )
        Spacer(Modifier.height(16.dp))
        Text("About you", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
        Spacer(Modifier.height(6.dp))
        Text("Share your city and background for local skill swaps.", fontSize = 14.sp, color = SkillCircleColors.Secondary)
        Spacer(Modifier.height(18.dp))

        GlassCard(cornerRadius = 26.dp, contentPadding = PaddingValues(18.dp)) {
            GlassTextField(
                value = firstName,
                onValueChange = { if (it.length <= MAX_NAME_LENGTH) firstName = it },
                placeholder = "First name"
            )
            Spacer(Modifier.height(12.dp))
            GlassTextField(
                value = lastName,
                onValueChange = { if (it.length <= MAX_NAME_LENGTH) lastName = it },
                placeholder = "Last name"
            )
            Spacer(Modifier.height(12.dp))
            GlassTextField(
                value = username,
                onValueChange = { raw ->
                    username = raw.replace(" ", "").removePrefix("@").lowercase().take(24)
                },
                placeholder = if (profile.username.isBlank()) "Add a username * (e.g. aarav_dev)" else "Username",
                leading = {
                    Text(
                        text = "@",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Secondary
                    )
                }
            )
            val bioUsernameError = if (username.isNotBlank()) validateUsernameFull(username) else null
            if (bioUsernameError != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = bioUsernameError,
                    fontSize = 12.sp,
                    color = SkillCircleColors.Accent
                )
            }
            Spacer(Modifier.height(12.dp))
            GlassTextField(
                value = location,
                onValueChange = { if (it.length <= MAX_LOCATION_LENGTH) location = it },
                placeholder = "City / Neighborhood (e.g. Belagavi)"
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${location.length}/$MAX_LOCATION_LENGTH",
                fontSize = 11.sp,
                color = SkillCircleColors.Faint
            )
            Spacer(Modifier.height(8.dp))
            GlassTextField(
                value = bio,
                onValueChange = { if (it.length <= MAX_BIO_LENGTH) bio = it },
                placeholder = "Short bio about what you teach...",
                singleLine = false,
                height = 100.dp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${bio.length}/$MAX_BIO_LENGTH",
                fontSize = 11.sp,
                color = SkillCircleColors.Faint
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                text = if (fromAccount) "Save profile" else "Continue",
                onClick = {
                    val cleanUsername = normalizeUsername(username)
                    val err = validateTextLength(firstName, "First name", MAX_NAME_LENGTH, required = false)
                        ?: validateTextLength(lastName, "Last name", MAX_NAME_LENGTH, required = false)
                        ?: (if (cleanUsername.isNotBlank()) validateUsernameFull(cleanUsername) else null)
                        ?: validateTextLength(location, "Location", MAX_LOCATION_LENGTH, required = false)
                        ?: validateTextLength(bio, "Bio", MAX_BIO_LENGTH, required = false)
                    if (err != null) {
                        store.showToast(err)
                        return@PrimaryButton
                    }
                    val trimmedFirst = firstName.trim()
                    val trimmedLast = lastName.trim()
                    val trimmedLocation = location.trim()
                    val trimmedBio = bio.trim()
                    store.updateProfile(
                        onSuccess = {
                            if (fromAccount) {
                                store.navigateBack()
                                store.showToast("Profile updated!")
                            } else {
                                store.navigate(AppRoute.UploadPictures(fromAccount = false))
                            }
                        }
                    ) {
                        copy(
                            firstName = trimmedFirst,
                            lastName = trimmedLast,
                            username = cleanUsername.ifBlank { this.username },
                            location = trimmedLocation,
                            description = trimmedBio
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun UploadPicturesScreen(store: SkillCircleStore, fromAccount: Boolean) {
    val profile = store.userProfile
    val launcher = rememberPhotoPicker(
        onImagePicked = { bmp, rawBytes, _ ->
            if (bmp == null || rawBytes == null) {
                store.showToast("Could not load selected image. Please try another photo.")
                return@rememberPhotoPicker
            }
            if (store.setPrimaryCustomPhoto(bmp, -1, rawBytes)) {
                store.showToast("Profile picture selected!")
            }
        },
        onError = { message ->
            store.showToast(message)
        }
    )

    val completeness = store.profileCompleteness
    val onboardingErr = if (!fromAccount) {
        validateOnboardingCompleteness(
            teachSkills = store.parsedTeachSkills(),
            wantSkills = store.parsedWantSkills(),
            freeDays = store.freeDays.toList()
        )
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            StepHeader(
                stepText = if (fromAccount) "Photo" else "Final step",
                progress = 1f,
                onBack = { store.navigateBack() }
            )
            Spacer(Modifier.height(16.dp))
            Text("Profile photo", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
            Spacer(Modifier.height(6.dp))
            Text("Optional photo, or keep your glass initials badge.", fontSize = 14.sp, color = SkillCircleColors.Secondary)
            Spacer(Modifier.height(22.dp))

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(24.dp),
                onClick = { launcher() }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val custom: ImageBitmap? = profile.customPrimaryBitmap
                    if (custom != null) {
                        Image(
                            bitmap = custom,
                            contentDescription = profile.fullName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(104.dp).clip(CircleShape)
                        )
                    } else {
                        GlassAvatar(initials = profile.initials, size = 104.dp, fontSizeSp = 34)
                    }
                    Spacer(Modifier.height(16.dp))
                    SecondaryButton(text = "Choose from photos", onClick = { launcher() })
                }
            }

            if (!fromAccount) {
                Spacer(Modifier.height(16.dp))
                ProfileCompletenessCard(
                    completeness = completeness,
                    title = "Ready to swap?",
                    onMissingItemClick = { item ->
                        store.navigate(resolveCompletenessSetupRoute(item, fromAccount = false))
                    }
                )
                if (onboardingErr != null) {
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SkillCircleColors.TagPeachBg)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = onboardingErr,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SkillCircleColors.TagPeachText
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        PrimaryButton(
            text = when {
                store.isAuthBusy -> "Saving..."
                fromAccount -> "Done"
                onboardingErr != null -> "Finish missing details"
                else -> "Start swapping"
            },
            onClick = {
                if (fromAccount) {
                    store.replaceRoot(AppRoute.Home)
                    store.navigate(AppRoute.Account)
                } else if (onboardingErr != null) {
                    store.showToast(onboardingErr)
                    store.openFinishSetup(fromAccount = false)
                } else {
                    store.completeOnboardingSetup()
                }
            },
            enabled = !store.isAuthBusy,
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        )
    }
}

@Composable
private fun StepHeader(
    stepText: String,
    progress: Float,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(onClick = onBack) {
                ChevronBackIcon(size = 20.dp)
            }
            Text(stepText, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = SkillCircleColors.Secondary)
        }
        Spacer(Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.55f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(SkillCircleColors.Ink)
            )
        }
    }
}
