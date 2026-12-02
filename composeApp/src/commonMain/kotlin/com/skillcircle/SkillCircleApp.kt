package com.skillcircle

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skillcircle.backend.BackendStatus
import com.skillcircle.backend.SupabaseConfig
import com.skillcircle.data.SeedData
import com.skillcircle.model.AppRoute
import com.skillcircle.model.BottomTab
import com.skillcircle.platform.PlatformBackHandler
import com.skillcircle.state.SkillCircleStore
import com.skillcircle.theme.SkillCircleColors
import com.skillcircle.theme.SkillCircleTheme
import com.skillcircle.ui.components.OutlinedAuthField
import com.skillcircle.ui.components.SkillCircleBottomNavBar
import com.skillcircle.ui.components.SkillCircleDrawerOverlay
import com.skillcircle.ui.screens.AccountScreen
import com.skillcircle.ui.screens.ArticleDetailDialog
import com.skillcircle.ui.screens.BookmarksScreen
import com.skillcircle.ui.screens.ChatThreadScreen
import com.skillcircle.ui.screens.CommunityScreen
import com.skillcircle.ui.screens.CourseDetailDialog
import com.skillcircle.ui.screens.CreateAccountScreen
import com.skillcircle.ui.screens.HistoryScreen
import com.skillcircle.ui.screens.HomeScreen
import com.skillcircle.ui.screens.LoginScreen
import com.skillcircle.ui.screens.MentorProfileScreen
import com.skillcircle.ui.screens.MessagesInboxScreen
import com.skillcircle.ui.screens.OnboardingScreen
import com.skillcircle.ui.screens.PersonalBioScreen
import com.skillcircle.ui.screens.PersonalCoreScreen
import com.skillcircle.ui.screens.PersonalDobScreen
import com.skillcircle.ui.screens.PersonaliseCoachingScreen
import com.skillcircle.ui.screens.PortfolioScreen
import com.skillcircle.ui.screens.PremiumScreen
import com.skillcircle.ui.screens.ScheduleClassScreen
import com.skillcircle.ui.screens.ScheduleRecipientsScreen
import com.skillcircle.ui.screens.SearchExploreScreen
import com.skillcircle.ui.screens.SplashScreen
import com.skillcircle.ui.screens.SwapScreen
import com.skillcircle.ui.screens.TimeTableScreen
import com.skillcircle.ui.screens.UploadPicturesScreen
import kotlinx.coroutines.delay

@Composable
fun SkillCircleApp() {
    val store = remember { SkillCircleStore() }
    val route = store.currentRoute

    PlatformBackHandler(enabled = store.canNavigateBack || store.isDrawerOpen) {
        store.navigateBack()
    }

    LaunchedEffect(store.toastMessage) {
        if (store.toastMessage != null) {
            delay(2400)
            store.dismissToast()
        }
    }

    val showBottomBar = when (route) {
        AppRoute.Splash,
        AppRoute.Onboarding,
        AppRoute.Login,
        AppRoute.CreateAccount,
        is AppRoute.PersonalDob,
        is AppRoute.PersonalCore,
        is AppRoute.PersonalBio,
        is AppRoute.UploadPictures -> false
        else -> true
    }

    val selectedTab: BottomTab? = when (route) {
        AppRoute.Home,
        is AppRoute.Community,
        AppRoute.TimeTable,
        AppRoute.History,
        AppRoute.Portfolio,
        AppRoute.PersonaliseCoaching -> BottomTab.HOME
        AppRoute.Messages,
        is AppRoute.ChatThread -> BottomTab.MESSAGES
        is AppRoute.Swap -> BottomTab.SWAP
        AppRoute.Account,
        is AppRoute.ScheduleClass,
        AppRoute.ScheduleRecipients,
        AppRoute.Bookmarks -> BottomTab.ACCOUNT
        is AppRoute.Search,
        is AppRoute.MentorProfile,
        AppRoute.Premium -> null
        else -> null
    }

    SkillCircleTheme {
        val density = LocalDensity.current
        var bottomBarHeightPx by remember { mutableIntStateOf(0) }
        val imeBottomPx = WindowInsets.ime.getBottom(density)
        val effectiveBottomPx = if (showBottomBar) {
            maxOf(bottomBarHeightPx, imeBottomPx)
        } else {
            imeBottomPx
        }
        val effectiveBottomDp = with(density) { effectiveBottomPx.toDp() }
        val isImeCoveringBottomBar = showBottomBar && bottomBarHeightPx > 0 && imeBottomPx > bottomBarHeightPx / 2

        Box(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = SkillCircleColors.CreamBg,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = effectiveBottomDp)
                ) {
                    AnimatedContent(
                        targetState = route,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "routeTransition"
                    ) { r ->
                        when (r) {
                            AppRoute.Splash -> SplashScreen(store)
                            AppRoute.Onboarding -> OnboardingScreen(store)
                            AppRoute.Login -> LoginScreen(store)
                            AppRoute.CreateAccount -> CreateAccountScreen(store)
                            is AppRoute.PersonalDob -> PersonalDobScreen(store, r.fromAccount)
                            is AppRoute.PersonalCore -> PersonalCoreScreen(store, r.fromAccount)
                            is AppRoute.PersonalBio -> PersonalBioScreen(store, r.fromAccount)
                            is AppRoute.UploadPictures -> UploadPicturesScreen(store, r.fromAccount)
                            AppRoute.Home -> HomeScreen(store)
                            is AppRoute.Search -> SearchExploreScreen(store, r.initialQuery, r.showResultsImmediately)
                            is AppRoute.MentorProfile -> MentorProfileScreen(store, r.mentorId, r.searchContext)
                            is AppRoute.Community -> CommunityScreen(store, r.initialCategory)
                            is AppRoute.Swap -> SwapScreen(store, r.initialTab)
                            AppRoute.Messages -> MessagesInboxScreen(store)
                            is AppRoute.ChatThread -> ChatThreadScreen(store, r.threadId)
                            AppRoute.Account -> AccountScreen(store)
                            is AppRoute.ScheduleClass -> ScheduleClassScreen(store)
                            AppRoute.ScheduleRecipients -> ScheduleRecipientsScreen(store)
                            AppRoute.TimeTable -> TimeTableScreen(store)
                            AppRoute.Premium -> PremiumScreen(store)
                            AppRoute.History -> HistoryScreen(store)
                            AppRoute.Portfolio -> PortfolioScreen(store)
                            AppRoute.PersonaliseCoaching -> PersonaliseCoachingScreen(store)
                            AppRoute.Bookmarks -> BookmarksScreen(store)
                        }
                    }
                }
            }

            if (showBottomBar && !isImeCoveringBottomBar) {
                SkillCircleBottomNavBar(
                    selectedTab = selectedTab,
                    hasUnreadMessages = store.unreadMessagesCount > 0,
                    hasPendingSwaps = store.pendingReceivedSwapsCount > 0,
                    hasAccountBadge = store.hasScheduledClassDot,
                    onSelectTab = { store.selectBottomTab(it) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .onSizeChanged { bottomBarHeightPx = it.height }
                )
            }

            // Side Menu Drawer Overlay (menu.svg)
            SkillCircleDrawerOverlay(
                isOpen = store.isDrawerOpen,
                isPremium = store.isPremium,
                hasTimeTableDot = store.hasScheduledClassDot,
                onDismiss = { store.isDrawerOpen = false },
                onPersonalDetails = { store.navigate(AppRoute.PersonalCore(fromAccount = true)) },
                onCommunity = { store.navigate(AppRoute.Community()) },
                onPremium = { store.navigate(AppRoute.Premium) },
                onTimeTable = { store.navigate(AppRoute.TimeTable) },
                onHistory = { store.navigate(AppRoute.History) },
                onPortfolio = { store.navigate(AppRoute.Portfolio) },
                onPersonaliseCoaching = { store.navigate(AppRoute.PersonaliseCoaching) },
                onPolicy = {
                    store.isDrawerOpen = false
                    store.showPolicyDialog = true
                },
                onHelp = {
                    store.isDrawerOpen = false
                    store.showHelpDialog = true
                },
                onLogout = { store.logout() }
            )

            // Toast notification pill
            AnimatedVisibility(
                visible = store.toastMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = maxOf(if (showBottomBar) 82.dp else 26.dp, effectiveBottomDp + 16.dp), start = 24.dp, end = 24.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SkillCircleColors.EspressoDark,
                    shadowElevation = 8.dp
                ) {
                    Text(
                        text = store.toastMessage ?: "",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Global Modals
        val courseModal = store.selectedCourseModal
        if (courseModal != null) {
            CourseDetailDialog(
                course = courseModal,
                isBookmarked = store.isCourseBookmarked(courseModal.id),
                onBookmark = { store.toggleCourseBookmark(courseModal.id) },
                onDismiss = { store.selectedCourseModal = null },
                onStartLearning = {
                    store.selectedCourseModal = null
                    store.showToast("Enrolled in \"${courseModal.title}\"")
                }
            )
        }

        val articleModal = store.selectedArticleModal
        if (articleModal != null) {
            ArticleDetailDialog(
                article = articleModal,
                onDismiss = { store.selectedArticleModal = null }
            )
        }

        if (store.showLanguageDialog) {
            AlertDialog(
                onDismissRequest = { store.showLanguageDialog = false },
                containerColor = SkillCircleColors.CreamLight,
                title = { Text("Select Language", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SeedData.languageOptions.forEach { lang ->
                            val selected = store.selectedLanguage == lang
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) SkillCircleColors.CardYellow else Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { store.updateLanguage(lang) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(lang, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                                    if (selected) Text("✓", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { store.showLanguageDialog = false }) { Text("Close") }
                }
            )
        }

        if (store.showSettingsDialog) {
            var pushNotifs by remember { mutableStateOf(true) }
            var emailAlerts by remember { mutableStateOf(true) }
            var sbUrl by remember { mutableStateOf(SupabaseConfig.url) }
            var sbKey by remember { mutableStateOf(SupabaseConfig.anonKey) }
            AlertDialog(
                onDismissRequest = { store.showSettingsDialog = false },
                containerColor = SkillCircleColors.CreamLight,
                title = { Text("SkillCircle Settings", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Swap & Class Reminders", fontSize = 14.sp)
                            Switch(checked = pushNotifs, onCheckedChange = { pushNotifs = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Gmail Swap Alerts", fontSize = 14.sp)
                            Switch(checked = emailAlerts, onCheckedChange = { emailAlerts = it })
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Supabase Backend: ${store.backendStatus.label}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = when (store.backendStatus) {
                                BackendStatus.CONNECTED -> SkillCircleColors.UnswapGreen
                                BackendStatus.ERROR -> SkillCircleColors.BadgeRed
                                else -> SkillCircleColors.EspressoButton
                            }
                        )
                        store.lastBackendError?.let { err ->
                            Text(
                                text = err,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = SkillCircleColors.BadgeRed
                            )
                        }
                        OutlinedAuthField(
                            value = sbUrl,
                            onValueChange = { sbUrl = it },
                            placeholder = "https://YOUR_ID.supabase.co"
                        )
                        OutlinedAuthField(
                            value = sbKey,
                            onValueChange = { sbKey = it },
                            placeholder = "Supabase Publishable / Anon Key"
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        store.configureSupabase(sbUrl, sbKey)
                        store.showSettingsDialog = false
                    }) { Text("Save & Sync", fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { store.showSettingsDialog = false }) { Text("Cancel") }
                }
            )
        }

        if (store.showHelpDialog) {
            AlertDialog(
                onDismissRequest = { store.showHelpDialog = false },
                containerColor = SkillCircleColors.CreamLight,
                title = { Text("Help & Support", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Need help with a skill swap or scheduled session?\n\nReach the SkillCircle support team at support@skillcircle.app or message \"Teams of SC\" directly in your Messages tab.",
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        store.showHelpDialog = false
                        store.navigate(AppRoute.ChatThread("thread_teams_sc"))
                    }) { Text("Message Teams of SC", fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { store.showHelpDialog = false }) { Text("Close") }
                }
            )
        }

        if (store.showPolicyDialog) {
            AlertDialog(
                onDismissRequest = { store.showPolicyDialog = false },
                containerColor = SkillCircleColors.CreamLight,
                title = { Text("Privacy Policy & Terms", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "SkillCircle respects your privacy. Profile details, swap requests, and class schedules are stored securely on your device and shared only with peers you choose to swap with.",
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                },
                confirmButton = {
                    TextButton(onClick = { store.showPolicyDialog = false }) { Text("Got It") }
                }
            )
        }

        if (store.activeCallThreadName != null) {
            val callee = store.activeCallThreadName!!
            AlertDialog(
                onDismissRequest = { store.activeCallThreadName = null },
                containerColor = SkillCircleColors.EspressoDark,
                title = { Text("SkillCircle Audio Call", color = Color.White, fontWeight = FontWeight.Bold) },
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text("Calling $callee...", color = SkillCircleColors.CardYellow, fontSize = 16.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("Ringing • HD Peer Audio", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
                    }
                },
                confirmButton = {
                    TextButton(onClick = { store.activeCallThreadName = null }) {
                        Text("End Call", color = SkillCircleColors.BadgeRed, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    }
}
