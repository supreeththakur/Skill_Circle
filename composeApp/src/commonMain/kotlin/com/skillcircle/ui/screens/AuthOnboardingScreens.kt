package com.skillcircle.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skillcircle.data.SeedData
import com.skillcircle.model.AppRoute
import com.skillcircle.platform.rememberPhotoPicker
import com.skillcircle.resources.Res
import com.skillcircle.resources.avatar_3d_blonde
import com.skillcircle.resources.avatar_3d_bun
import com.skillcircle.resources.avatar_3d_curly
import com.skillcircle.resources.avatar_3d_hijab
import com.skillcircle.state.SkillCircleStore
import com.skillcircle.theme.SkillCircleColors
import com.skillcircle.ui.components.CircularBackButton
import com.skillcircle.ui.components.EspressoButton
import com.skillcircle.ui.components.OutlinedAuthField
import com.skillcircle.ui.components.SkillCircleCalendarCard
import com.skillcircle.ui.components.YellowFormBox
import com.skillcircle.ui.icons.CrosshairGpsIcon
import com.skillcircle.ui.icons.ExclamationHexIcon
import com.skillcircle.ui.icons.EyePasswordIcon
import com.skillcircle.ui.icons.UploadTrayIcon
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

@Composable
fun SplashScreen(store: SkillCircleStore) {
    LaunchedEffect(Unit) {
        delay(1500)
        store.finishSplash()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "splash")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinner"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        SkillCircleColors.SplashYellowTop,
                        SkillCircleColors.SplashYellowBottom
                    )
                )
            )
            .clickable { store.finishSplash() }
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = SkillCircleColors.EspressoDark, fontWeight = FontWeight.Black)) {
                    append("Skill")
                }
                withStyle(SpanStyle(color = Color(0xFF5D4716), fontWeight = FontWeight.ExtraBold)) {
                    append("Circle")
                }
            },
            fontSize = 44.sp,
            letterSpacing = (-1).sp
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 36.dp, vertical = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Canvas(modifier = Modifier.size(30.dp).rotate(rotation)) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(Color.Transparent, SkillCircleColors.EspressoDark)
                    ),
                    startAngle = 0f,
                    sweepAngle = 290f,
                    useCenter = false,
                    style = Stroke(width = 7f, cap = StrokeCap.Round)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Unlock your full potential and discover endless possibilities with SkillCircle",
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = SkillCircleColors.InkBlack,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun OnboardingScreen(store: SkillCircleStore) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        SkillCircleColors.SplashYellowTop,
                        SkillCircleColors.SplashYellowBottom
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Tilted 3D Avatar Collage matching Loading.svg
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 26.dp)
            ) {
                TiltedAvatarCard(
                    avatar = Res.drawable.avatar_3d_bun,
                    bgColor = SkillCircleColors.PeachCard,
                    rotation = -7f,
                    sizeDp = 112,
                    modifier = Modifier.align(Alignment.TopStart).offset(x = 34.dp, y = 42.dp)
                )
                TiltedAvatarCard(
                    avatar = Res.drawable.avatar_3d_curly,
                    bgColor = SkillCircleColors.PinkCard,
                    rotation = 8f,
                    sizeDp = 82,
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = (-32).dp, y = 18.dp)
                )
                TiltedAvatarCard(
                    avatar = Res.drawable.avatar_3d_blonde,
                    bgColor = SkillCircleColors.CharcoalCard,
                    rotation = 11f,
                    sizeDp = 104,
                    modifier = Modifier.align(Alignment.CenterStart).offset(x = (-14).dp, y = 48.dp)
                )
                TiltedAvatarCard(
                    avatar = Res.drawable.avatar_3d_hijab,
                    bgColor = SkillCircleColors.BlushCard,
                    rotation = -14f,
                    sizeDp = 188,
                    modifier = Modifier.align(Alignment.BottomEnd).offset(x = 12.dp, y = (-8).dp)
                )
            }

            Column(modifier = Modifier.padding(bottom = 30.dp)) {
                Text(
                    text = "Let's Get\nStarted",
                    fontSize = 46.sp,
                    lineHeight = 50.sp,
                    fontWeight = FontWeight.Black,
                    color = SkillCircleColors.InkBlack
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Unlock a world of limitless skills and knowledge with our free skill swapping app, where sharing is caring!",
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = SkillCircleColors.InkBlack
                )
                Spacer(Modifier.height(26.dp))
                EspressoButton(
                    text = "Join Now",
                    onClick = { store.navigate(AppRoute.CreateAccount) },
                    modifier = Modifier.fillMaxWidth(),
                    height = 52.dp,
                    fontSize = 18
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Already have an account? ",
                        fontSize = 15.sp,
                        color = Color(0xFF4D4220)
                    )
                    Text(
                        text = "Login",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.InkBlack,
                        modifier = Modifier.clickable { store.navigate(AppRoute.Login) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TiltedAvatarCard(
    avatar: DrawableResource,
    bgColor: Color,
    rotation: Float,
    sizeDp: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape((sizeDp * 0.20f).dp),
        color = bgColor,
        shadowElevation = 10.dp,
        modifier = modifier
            .size(sizeDp.dp)
            .rotate(rotation)
    ) {
        Image(
            painter = painterResource(avatar),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().padding(4.dp)
        )
    }
}

@Composable
fun LoginScreen(store: SkillCircleStore) {
    var identifier by remember { mutableStateOf(if (store.rememberPassword) store.rememberedEmail else "") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf(store.rememberedEmail) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkillCircleColors.CreamBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 18.dp)
    ) {
        CircularBackButton(onClick = { store.navigateBack() })
        Spacer(Modifier.height(26.dp))
        Text(
            text = "Hi, Welcome Back! 👋",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = SkillCircleColors.InkBlack
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Hello again, You have been missed!",
            fontSize = 14.sp,
            color = SkillCircleColors.InkBlack
        )
        Spacer(Modifier.height(38.dp))

        Text("Email", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = SkillCircleColors.InkBlack)
        Spacer(Modifier.height(8.dp))
        OutlinedAuthField(
            value = identifier,
            onValueChange = { identifier = it },
            placeholder = "Email, phone & username"
        )

        Spacer(Modifier.height(20.dp))
        Text("Password", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = SkillCircleColors.InkBlack)
        Spacer(Modifier.height(8.dp))
        OutlinedAuthField(
            value = password,
            onValueChange = { password = it },
            placeholder = "Password",
            isPassword = true,
            passwordVisible = showPassword,
            trailing = {
                EyePasswordIcon(
                    visible = showPassword,
                    modifier = Modifier.clickable { showPassword = !showPassword }
                )
            }
        )

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { store.rememberPassword = !store.rememberPassword }
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (store.rememberPassword) SkillCircleColors.AcceptYellow else Color.Transparent)
                        .border(1.8.dp, SkillCircleColors.AcceptYellow, RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (store.rememberPassword) {
                        Text("✓", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.InkBlack)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text("Remember Password", fontSize = 12.sp, color = Color(0xFF4F4B41))
            }
            Text(
                text = "Forgot Password ?",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = SkillCircleColors.BadgeRed,
                modifier = Modifier.clickable { showForgotDialog = true }
            )
        }

        Spacer(Modifier.height(26.dp))
        EspressoButton(
            text = if (store.isAuthBusy) "SIGNING IN..." else "LOGIN",
            onClick = {
                if (identifier.isBlank() || password.isBlank()) {
                    store.showToast("Please enter email and password")
                } else {
                    store.completeLogin(identifier, password)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            height = 48.dp
        )

        Spacer(Modifier.height(30.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFF7B776B))
            Text("  or  ", fontSize = 15.sp, color = SkillCircleColors.InkBlack)
            HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFF7B776B))
        }

        Spacer(Modifier.height(26.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SocialButton("G", Color(0xFFDB4437)) {
                store.showToast("Use Email/Password login or enable Google OAuth in Supabase Auth")
            }
            SocialButton("f", Color(0xFF3B5998)) {
                store.showToast("Use Email/Password login or enable Facebook OAuth in Supabase Auth")
            }
            SocialButton("", Color.Black) {
                store.showToast("Use Email/Password login or enable Apple OAuth in Supabase Auth")
            }
        }
    }

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            containerColor = SkillCircleColors.CreamLight,
            title = { Text("Reset Password", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Enter your SkillCircle account email to receive a password reset link.", fontSize = 13.sp)
                    OutlinedAuthField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        placeholder = "Email address"
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showForgotDialog = false
                    store.sendPasswordReset(resetEmail)
                }) {
                    Text("Send Link", color = SkillCircleColors.EspressoButton, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SocialButton(symbol: String, tint: Color, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = Color.White,
        shadowElevation = 3.dp,
        modifier = Modifier.size(48.dp).clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(symbol, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = tint)
        }
    }
}

@Composable
fun CreateAccountScreen(store: SkillCircleStore) {
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkillCircleColors.CreamBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Create account",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = SkillCircleColors.InkBlack
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Create an account and enjoy a world of learning and connections.",
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = SkillCircleColors.InkBlack
        )
        Spacer(Modifier.height(26.dp))

        OutlinedAuthField(firstName, { firstName = it }, "First name")
        Spacer(Modifier.height(16.dp))
        OutlinedAuthField(lastName, { lastName = it }, "Last name")
        Spacer(Modifier.height(16.dp))
        OutlinedAuthField(phone, { phone = it }, "Phone")
        Spacer(Modifier.height(16.dp))
        OutlinedAuthField(email, { email = it }, "Email")
        Spacer(Modifier.height(16.dp))
        OutlinedAuthField(
            value = password,
            onValueChange = { password = it },
            placeholder = "Password",
            isPassword = true,
            passwordVisible = showPassword,
            trailing = {
                EyePasswordIcon(
                    visible = showPassword,
                    modifier = Modifier.clickable { showPassword = !showPassword }
                )
            }
        )

        Spacer(Modifier.height(30.dp))
        EspressoButton(
            text = if (store.isAuthBusy) "Creating Account..." else "Create Account",
            onClick = {
                if (firstName.isBlank() || email.isBlank() || password.length < 6) {
                    store.showToast("Enter first name, valid email, and 6+ character password")
                } else {
                    store.beginRegistration(firstName, lastName, phone, email, password)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            height = 50.dp
        )

        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Text("Already have an account? ", fontSize = 14.sp, color = Color(0xFF4D4A3F))
            Text(
                text = "Login",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = SkillCircleColors.InkNavy,
                modifier = Modifier.clickable { store.navigate(AppRoute.Login) }
            )
        }
    }
}

@Composable
fun PersonalDobScreen(store: SkillCircleStore, fromAccount: Boolean) {
    val profile = store.userProfile

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkillCircleColors.CreamBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 26.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Date of Birth",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = SkillCircleColors.InkBlack
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Enter your date of birth for better skill matching and personalized recommendations.",
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = SkillCircleColors.InkBlack
            )
            Spacer(Modifier.height(34.dp))

            SkillCircleCalendarCard(
                monthIndex = profile.dobMonthIndex,
                year = profile.dobYear,
                selectedDay = profile.dobDay,
                backgroundColor = SkillCircleColors.PastelYellow,
                selectedIsCoralGradient = false,
                showYearInTitle = true,
                mondayFirst = false,
                onPreviousMonth = {
                    val m = profile.dobMonthIndex
                    val newM = if (m == 0) 11 else m - 1
                    val newY = if (m == 0) profile.dobYear - 1 else profile.dobYear
                    store.updateProfile { copy(dobMonthIndex = newM, dobYear = newY) }
                },
                onNextMonth = {
                    val m = profile.dobMonthIndex
                    val newM = (m + 1) % 12
                    val newY = if (m == 11) profile.dobYear + 1 else profile.dobYear
                    store.updateProfile { copy(dobMonthIndex = newM, dobYear = newY) }
                },
                onDayClick = { day ->
                    store.updateProfile { copy(dobDay = day) }
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularBackButton(onClick = { store.navigateBack() })
            Spacer(Modifier.width(24.dp))
            EspressoButton(
                text = "Next",
                onClick = { store.navigate(AppRoute.PersonalCore(fromAccount)) },
                modifier = Modifier.width(136.dp),
                height = 46.dp
            )
        }
    }
}

@Composable
fun PersonalCoreScreen(store: SkillCircleStore, fromAccount: Boolean) {
    val profile = store.userProfile
    var showOccMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkillCircleColors.CreamBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 26.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Personal Details",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = SkillCircleColors.InkBlack
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Provide your personal details to enhance your SkillCircle experience and connect with like-minded individuals.",
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = SkillCircleColors.InkBlack
        )

        Spacer(Modifier.height(26.dp))
        Text("Occupation*", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
        Spacer(Modifier.height(8.dp))
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SkillCircleColors.FieldYellow)
                    .border(1.4.dp, SkillCircleColors.InkBlack, RoundedCornerShape(10.dp))
                    .clickable { showOccMenu = true }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = SkillCircleColors.InkBlack)
                Text(
                    text = profile.occupation.ifBlank { "Select" },
                    fontSize = 16.sp,
                    color = SkillCircleColors.InkBlack,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = SkillCircleColors.InkBlack)
            }
            DropdownMenu(
                expanded = showOccMenu,
                onDismissRequest = { showOccMenu = false },
                modifier = Modifier.background(SkillCircleColors.CreamLight)
            ) {
                SeedData.occupations.forEach { occ ->
                    DropdownMenuItem(
                        text = { Text(occ, color = SkillCircleColors.InkBlack) },
                        onClick = {
                            store.updateProfile { copy(occupation = occ) }
                            showOccMenu = false
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Text("Skill Owned*", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
        Spacer(Modifier.height(8.dp))
        YellowFormBox(
            value = profile.skillOwned,
            onValueChange = { store.updateProfile { copy(skillOwned = it) } },
            placeholder = "Web developer , Fitness Coach ,etc"
        )

        Spacer(Modifier.height(22.dp))
        Text("Experience*", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SkillCircleColors.FieldYellow)
                .border(1.4.dp, SkillCircleColors.InkBlack, RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "|◁",
                fontSize = 18.sp,
                color = if (profile.experienceYears > 0) SkillCircleColors.InkBlack else Color(0xFF756C50),
                modifier = Modifier
                    .clickable {
                        if (profile.experienceYears > 0) {
                            store.updateProfile { copy(experienceYears = experienceYears - 1) }
                        }
                    }
                    .padding(6.dp)
            )
            Text(
                text = "${profile.experienceYears}",
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF4F4A3B)
            )
            Text(
                text = "▷|",
                fontSize = 18.sp,
                color = SkillCircleColors.InkBlack,
                modifier = Modifier
                    .clickable {
                        store.updateProfile { copy(experienceYears = experienceYears + 1) }
                    }
                    .padding(6.dp)
            )
        }

        Spacer(Modifier.height(22.dp))
        Text("Location *", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SkillCircleColors.FieldYellow)
                .border(1.4.dp, SkillCircleColors.InkBlack, RoundedCornerShape(10.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                YellowFormBox(
                    value = profile.location,
                    onValueChange = { store.updateProfile { copy(location = it) } },
                    placeholder = "City, Country",
                    modifier = Modifier.border(0.dp, Color.Transparent)
                )
            }
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(50.dp)
                    .border(BorderStroke(1.2.dp, SkillCircleColors.InkBlack))
                    .clickable {
                        store.updateProfile { copy(location = "Bengaluru, India") }
                        store.showToast("Location detected: Bengaluru, India")
                    },
                contentAlignment = Alignment.Center
            ) {
                CrosshairGpsIcon(size = 22.dp)
            }
        }

        Spacer(Modifier.height(34.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularBackButton(onClick = { store.navigateBack() })
            Spacer(Modifier.width(24.dp))
            EspressoButton(
                text = "Next",
                onClick = { store.navigate(AppRoute.PersonalBio(fromAccount)) },
                modifier = Modifier.width(136.dp),
                height = 46.dp
            )
        }
    }
}

@Composable
fun PersonalBioScreen(store: SkillCircleStore, fromAccount: Boolean) {
    val profile = store.userProfile
    val wordCount = remember(profile.description) {
        profile.description.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkillCircleColors.CreamBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 26.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Personal Details",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = SkillCircleColors.InkBlack
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Provide your personal details to enhance your SkillCircle experience and connect with like-minded individuals.",
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = SkillCircleColors.InkBlack
        )

        Spacer(Modifier.height(26.dp))
        Text("Work Link*", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
        Spacer(Modifier.height(8.dp))
        YellowFormBox(
            value = profile.workLink,
            onValueChange = { store.updateProfile { copy(workLink = it) } },
            placeholder = "E.x.LinkedIn Profile: [Enter your LinkedIn profile URL]",
            minHeight = 52.dp,
            singleLine = false
        )

        Spacer(Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text("Description*", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            Text(
                text = "$wordCount/100 words",
                fontSize = 13.sp,
                color = if (wordCount > 100) SkillCircleColors.BadgeRed else SkillCircleColors.InkBlack
            )
        }
        Spacer(Modifier.height(8.dp))
        YellowFormBox(
            value = profile.description,
            onValueChange = { store.updateProfile { copy(description = it) } },
            placeholder = "Add something about yourself...",
            minHeight = 114.dp,
            singleLine = false
        )

        Spacer(Modifier.height(22.dp))
        Text("Achievements*", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
        Spacer(Modifier.height(8.dp))
        YellowFormBox(
            value = profile.achievements,
            onValueChange = { store.updateProfile { copy(achievements = it) } },
            placeholder = "Add your achievements...",
            minHeight = 114.dp,
            singleLine = false
        )

        Spacer(Modifier.height(28.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularBackButton(onClick = { store.navigateBack() })
            Spacer(Modifier.width(24.dp))
            EspressoButton(
                text = "Next",
                onClick = { store.navigate(AppRoute.UploadPictures(fromAccount)) },
                modifier = Modifier.width(136.dp),
                height = 46.dp
            )
        }
    }
}

@Composable
fun UploadPicturesScreen(store: SkillCircleStore, fromAccount: Boolean) {
    val profile = store.userProfile
    var activeSlot by remember { mutableStateOf<Int?>(null) }

    val primaryLauncher = rememberPhotoPicker { bmp, rawBytes, _ ->
        if (bmp != null) {
            store.setPrimaryCustomPhoto(bmp, -1, rawBytes)
            store.showToast("Primary photo selected!")
        }
    }
    val secondaryLauncher = rememberPhotoPicker { bmp, rawBytes, _ ->
        if (bmp != null) {
            store.setSecondaryCustomPhoto(bmp, -1, rawBytes)
            store.showToast("Second photo selected!")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkillCircleColors.CreamBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 26.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Upload your Pictures",
            fontSize = 29.sp,
            fontWeight = FontWeight.Bold,
            color = SkillCircleColors.InkBlack
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Personalize your account with a profile picture upload",
            fontSize = 14.sp,
            color = SkillCircleColors.InkBlack
        )
        Spacer(Modifier.height(24.dp))

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = SkillCircleColors.PastelYellow,
            shadowElevation = 5.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                DashedUploadSlot(
                    heightDp = 192,
                    label = "Upload Picture",
                    customBitmap = profile.customPrimaryBitmap,
                    presetIndex = profile.primaryPhotoPresetIndex,
                    onClick = { activeSlot = 1 }
                )
                DashedUploadSlot(
                    heightDp = 82,
                    label = null,
                    customBitmap = profile.customSecondaryBitmap,
                    presetIndex = profile.secondaryPhotoPresetIndex,
                    onClick = { activeSlot = 2 }
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ExclamationHexIcon(size = 24.dp)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Please upload a minimum of 1 picture from the available 2",
                fontSize = 13.sp,
                fontStyle = FontStyle.Italic,
                color = SkillCircleColors.InkBlack,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 18.dp)
            )
        }

        Spacer(Modifier.height(34.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularBackButton(onClick = { store.navigateBack() })
            Spacer(Modifier.width(24.dp))
            EspressoButton(
                text = "Done",
                onClick = {
                    val hasPrimary = profile.customPrimaryBitmap != null || profile.primaryPhotoPresetIndex >= 0
                    val hasSecondary = profile.customSecondaryBitmap != null || profile.secondaryPhotoPresetIndex >= 0
                    if (!hasPrimary && !hasSecondary) {
                        // Auto-assign default clean avatar if user taps Done immediately
                        store.setPrimaryCustomPhoto(null, 0)
                    }
                    if (fromAccount) {
                        store.replaceRoot(AppRoute.Home)
                        store.navigate(AppRoute.Account)
                        store.showToast("Profile updated!")
                    } else {
                        store.completeOnboardingSetup()
                    }
                },
                modifier = Modifier.width(136.dp),
                height = 46.dp
            )
        }
    }

    if (activeSlot != null) {
        val slot = activeSlot!!
        AlertDialog(
            onDismissRequest = { activeSlot = null },
            containerColor = SkillCircleColors.CreamLight,
            title = { Text("Choose Picture #$slot", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    EspressoButton(
                        text = "Pick from Device Photos",
                        onClick = {
                            activeSlot = null
                            if (slot == 1) primaryLauncher() else secondaryLauncher()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        height = 44.dp
                    )
                    Text("Or choose a SkillCircle avatar:", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SeedData.presetAvatars.take(4).forEachIndexed { idx, (_, res) ->
                            Image(
                                painter = painterResource(res),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.5.dp, SkillCircleColors.BronzeBar, RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (slot == 1) {
                                            store.setPrimaryCustomPhoto(null, idx)
                                        } else {
                                            store.setSecondaryCustomPhoto(null, idx)
                                        }
                                        activeSlot = null
                                    }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeSlot = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun DashedUploadSlot(
    heightDp: Int,
    label: String?,
    customBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    presetIndex: Int,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SkillCircleColors.BronzeMuted,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (customBitmap != null) {
                Image(
                    bitmap = customBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp))
                )
            } else if (presetIndex in SeedData.presetAvatars.indices) {
                Image(
                    painter = painterResource(SeedData.presetAvatars[presetIndex].second),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp))
                )
            } else {
                Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.85f),
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f)
                        )
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    UploadTrayIcon(size = if (label != null) 42.dp else 26.dp)
                    if (label != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = label,
                            fontSize = 15.sp,
                            color = SkillCircleColors.InkBlack
                        )
                    }
                }
            }
        }
    }
}
