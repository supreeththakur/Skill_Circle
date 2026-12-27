package com.skillcircle

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skillcircle.backend.BackendStatus
import com.skillcircle.data.SeedData
import com.skillcircle.model.AppRoute
import com.skillcircle.model.BottomTab
import com.skillcircle.model.MAX_REPORT_DETAILS_LENGTH
import com.skillcircle.model.REPORT_REASONS
import com.skillcircle.model.isUuid
import com.skillcircle.platform.PlatformBackHandler
import com.skillcircle.platform.bindAuthDeepLinkCallback
import com.skillcircle.platform.bindNativeAppleTabCallbacks
import com.skillcircle.platform.bindNotificationCallbacks
import com.skillcircle.platform.bindNotificationPermissionCallback
import com.skillcircle.platform.bindPushTokenCallback
import com.skillcircle.platform.consumePendingAuthDeepLink
import com.skillcircle.platform.consumePendingNotificationSwapTab
import com.skillcircle.platform.consumePendingNotificationThreadId
import com.skillcircle.platform.consumePendingNotificationTimetable
import com.skillcircle.platform.hasNestedOverlayBackHandler
import com.skillcircle.platform.pushTokenPlatformName
import com.skillcircle.platform.syncAppleChrome
import com.skillcircle.platform.syncBackOverlayState
import com.skillcircle.platform.triggerSelectionHaptic
import com.skillcircle.platform.usesNativeAppleChrome
import com.skillcircle.state.NavTransitionKind
import com.skillcircle.state.SkillCircleStore
import com.skillcircle.theme.AppBackground
import com.skillcircle.theme.BackgroundVariant
import com.skillcircle.theme.SkillCircleColors
import com.skillcircle.theme.SkillCircleTheme
import com.skillcircle.ui.components.FloatingTabBar
import com.skillcircle.ui.components.LocalHazeState
import com.skillcircle.ui.components.PrimaryButton
import com.skillcircle.ui.icons.CheckIcon
import com.skillcircle.ui.screens.AccountScreen
import com.skillcircle.ui.screens.AdminScreen
import com.skillcircle.ui.screens.ArticleDetailDialog
import com.skillcircle.ui.screens.BookmarksScreen
import com.skillcircle.ui.screens.ChatThreadScreen
import com.skillcircle.ui.screens.CommunityDetailScreen
import com.skillcircle.ui.screens.CommunityScreen
import com.skillcircle.ui.screens.CourseDetailDialog
import com.skillcircle.ui.screens.CreateAccountScreen
import com.skillcircle.ui.screens.HistoryScreen
import com.skillcircle.ui.screens.HomeScreen
import com.skillcircle.ui.screens.LoginScreen
import com.skillcircle.ui.screens.MentorProfileScreen
import com.skillcircle.ui.screens.MessagesInboxScreen
import com.skillcircle.ui.screens.NotificationsScreen
import com.skillcircle.ui.screens.OnboardingScreen
import com.skillcircle.ui.screens.PersonalAvailabilityScreen
import com.skillcircle.ui.screens.PersonalBioScreen
import com.skillcircle.ui.screens.PersonalCoreScreen
import com.skillcircle.ui.screens.PersonalDobScreen
import com.skillcircle.ui.screens.PersonaliseCoachingScreen
import com.skillcircle.ui.screens.PortfolioScreen
import com.skillcircle.ui.screens.RateClassSheet
import com.skillcircle.ui.screens.RequestSwapScreen
import com.skillcircle.ui.screens.ScheduleClassScreen
import com.skillcircle.ui.screens.ScheduleRecipientsScreen
import com.skillcircle.ui.screens.SearchExploreScreen
import com.skillcircle.ui.screens.SettingsScreen
import com.skillcircle.ui.screens.SplashScreen
import com.skillcircle.ui.screens.SwapScreen
import com.skillcircle.ui.screens.TimeTableScreen
import com.skillcircle.ui.screens.UploadPicturesScreen
import com.skillcircle.ui.screens.WalletScreen
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun backgroundVariantFor(route: AppRoute): BackgroundVariant = when (route) {
    AppRoute.Splash,
    AppRoute.Login,
    AppRoute.Home,
    AppRoute.Wallet,
    AppRoute.Notifications -> BackgroundVariant.WARM_GLOW

    AppRoute.Onboarding,
    AppRoute.CreateAccount,
    is AppRoute.PersonalDob,
    is AppRoute.PersonalCore,
    is AppRoute.PersonalAvailability,
    is AppRoute.PersonalBio,
    is AppRoute.UploadPictures,
    AppRoute.TimeTable -> BackgroundVariant.ONBOARDING_MINT

    is AppRoute.Search,
    is AppRoute.MentorProfile,
    is AppRoute.RequestSwap,
    AppRoute.Messages,
    is AppRoute.ChatThread -> BackgroundVariant.EXPLORE_SOFT

    else -> BackgroundVariant.ACCOUNT_ADMIN
}

private fun isPrimaryTabRoute(route: AppRoute): Boolean = when (route) {
    AppRoute.Home,
    is AppRoute.Search,
    is AppRoute.Swap,
    AppRoute.Messages,
    AppRoute.Account -> true
    else -> false
}

@Composable
fun SkillCircleApp() {
    val store = remember { SkillCircleStore() }
    val route = store.currentRoute

    // Active on both Android AND iOS so modals/dialogs/drawer/back follow the exact same order (#50).
    PlatformBackHandler(enabled = store.hasActiveOverlay || store.canNavigateBack) {
        store.handleBackPress()
    }

    SideEffect {
        syncBackOverlayState(
            hasModalOrDialog = store.hasActiveModalOrDialog,
            hasDrawer = store.isDrawerOpen
        )
    }

    DisposableEffect(store) {
        bindNativeAppleTabCallbacks(
            onSelectUserTab = { idx ->
                val tab = when (idx) {
                    0 -> BottomTab.HOME
                    1 -> BottomTab.EXPLORE
                    2 -> BottomTab.SWAP
                    3 -> BottomTab.MESSAGES
                    else -> BottomTab.ACCOUNT
                }
                store.selectBottomTab(tab)
            },
            onSelectAdminTab = { idx ->
                if (!store.isAdmin) return@bindNativeAppleTabCallbacks
                triggerSelectionHaptic()
                store.adminSelectedTab = idx.coerceIn(0, 3)
            }
        )
        bindNotificationCallbacks(
            onOpenThread = { threadId ->
                store.handleNotificationThreadOpen(threadId)
            },
            onForegroundChanged = { inForeground ->
                store.onAppForegroundChanged(inForeground)
            },
            onOpenSwap = { swapTab ->
                store.handleNotificationSwapOpen(swapTab)
            },
            onOpenTimetable = {
                store.handleNotificationTimetableOpen()
            }
        )
        bindNotificationPermissionCallback { granted ->
            store.onSystemNotificationPermissionChanged(granted)
        }
        consumePendingNotificationThreadId()?.let { threadId ->
            store.handleNotificationThreadOpen(threadId)
        }
        consumePendingNotificationSwapTab()?.let { swapTab ->
            store.handleNotificationSwapOpen(swapTab)
        }
        if (consumePendingNotificationTimetable()) {
            store.handleNotificationTimetableOpen()
        }
        bindPushTokenCallback { token ->
            store.registerPushToken(token, pushTokenPlatformName())
        }
        store.syncCurrentPushToken()
        bindAuthDeepLinkCallback { uri ->
            store.handleAuthDeepLink(uri)
        }
        consumePendingAuthDeepLink()?.let { uri ->
            store.handleAuthDeepLink(uri)
        }
        onDispose { }
    }

    LaunchedEffect(store.toastMessage) {
        if (store.toastMessage != null) {
            delay(2400)
            store.dismissToast()
        }
    }

    LaunchedEffect(store) {
        while (true) {
            store.checkWeeklyRolloutRefill()
            delay(60_000L)
        }
    }

    val showUserTabBar = when (route) {
        AppRoute.Home,
        is AppRoute.Search,
        is AppRoute.Swap,
        AppRoute.Messages,
        AppRoute.Account,
        is AppRoute.Community,
        is AppRoute.CommunityDetail,
        AppRoute.TimeTable -> true
        else -> false
    }
    val isAdminRoute = route == AppRoute.Admin && store.isAdmin

    val selectedTab: BottomTab? = when (route) {
        AppRoute.Home,
        is AppRoute.Community,
        is AppRoute.CommunityDetail,
        AppRoute.TimeTable -> BottomTab.HOME
        is AppRoute.Search -> BottomTab.EXPLORE
        is AppRoute.Swap -> BottomTab.SWAP
        AppRoute.Messages -> BottomTab.MESSAGES
        AppRoute.Account -> BottomTab.ACCOUNT
        else -> null
    }

    SkillCircleTheme {
        val density = LocalDensity.current
        val imeBottomPx = WindowInsets.ime.getBottom(density)
        val imeBottomDp = with(density) { imeBottomPx.toDp() }
        val isKeyboardOpen = imeBottomPx > with(density) { 48.dp.roundToPx() }
        // Avoid full-screen Haze offscreen capture on Android so low-end GPUs stay smooth at 60fps
        val composeHazeState: HazeState? = null

        val showAnyNativeBar = (showUserTabBar || isAdminRoute) && !isKeyboardOpen && store.rateSheetClass == null
        val activeTabIdx = when {
            isAdminRoute -> store.adminSelectedTab
            selectedTab == BottomTab.HOME -> 0
            selectedTab == BottomTab.EXPLORE -> 1
            selectedTab == BottomTab.SWAP -> 2
            selectedTab == BottomTab.MESSAGES -> 3
            selectedTab == BottomTab.ACCOUNT -> 4
            else -> 0
        }

        SideEffect {
            syncAppleChrome(
                showTabBar = showAnyNativeBar,
                isAdminBar = isAdminRoute,
                selectedTabIndex = activeTabIdx,
                hasUnreadMessages = store.unreadMessagesCount > 0,
                hasPendingSwaps = store.pendingReceivedSwapsCount > 0,
                toastMessage = store.toastMessage
            )
        }

        CompositionLocalProvider(LocalHazeState provides composeHazeState) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (usesNativeAppleChrome) {
                    // Dedicated iOS navigation stack host: keeps the underlying screen alive
                    // in its own keyed slot during edge-swipe and button back transitions so
                    // popped screens slide cleanly off the right edge with zero flash or re-pop.
                    IosNavigationStackHost(
                        store = store,
                        imeBottomDp = imeBottomDp,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    // Cached pastel ambient canvas (Android & Wasm)
                    AppBackground(
                        variant = backgroundVariantFor(route),
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (composeHazeState != null) {
                                    Modifier.hazeSource(state = composeHazeState, zIndex = 0f)
                                } else {
                                    Modifier
                                }
                            )
                    )

                    // Active screen layer (Android & Wasm)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = imeBottomDp)
                            .then(
                                if (composeHazeState != null) {
                                    Modifier.hazeSource(state = composeHazeState, zIndex = 1f)
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        AnimatedContent(
                            targetState = route,
                            transitionSpec = {
                                // Lightweight single-pass transitions for smooth low-end Android performance
                                when (store.navTransitionKind) {
                                    NavTransitionKind.TAB, NavTransitionKind.REPLACE ->
                                        fadeIn(tween(100)) togetherWith fadeOut(tween(80))
                                    NavTransitionKind.PUSH ->
                                        (slideInHorizontally(
                                            animationSpec = tween(175, easing = FastOutSlowInEasing),
                                            initialOffsetX = { full -> full / 5 }
                                        ) + fadeIn(tween(130))) togetherWith fadeOut(tween(110))
                                    NavTransitionKind.POP ->
                                        fadeIn(tween(130)) togetherWith
                                            (slideOutHorizontally(
                                                animationSpec = tween(175, easing = FastOutSlowInEasing),
                                                targetOffsetX = { full -> full / 4 }
                                            ) + fadeOut(tween(120)))
                                }
                            },
                            label = "liquidGlassRouteTransition"
                        ) { r ->
                            ScreenContent(store = store, route = r)
                        }
                    }
                }

                // Compose Floating 5-tab Liquid Glass Bar (Android & Wasm; iOS renders native SwiftUI Liquid Glass!)
                if (!usesNativeAppleChrome) {
                    AnimatedVisibility(
                        visible = showUserTabBar && !isKeyboardOpen && store.rateSheetClass == null,
                        enter = fadeIn(tween(120)),
                        exit = fadeOut(tween(100)),
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        FloatingTabBar(
                            selectedTab = selectedTab,
                            hasUnreadMessages = store.unreadMessagesCount > 0,
                            hasPendingSwaps = store.pendingReceivedSwapsCount > 0,
                            onSelectTab = { store.selectBottomTab(it) }
                        )
                    }
                }

                // 12_Rate_Class modal sheet overlay
                RateClassSheet(
                    scheduledClass = store.rateSheetClass,
                    balanceAfter = store.timeCredits + 1,
                    onSubmit = { cls, stars, tags, review ->
                        triggerSelectionHaptic()
                        store.completeClassWithRating(cls, stars, tags, review)
                    },
                    onDismiss = { store.rateSheetClass = null }
                )

                // Toast glass pill (Android & Wasm; iOS renders native SwiftUI Liquid Glass toast!)
                if (!usesNativeAppleChrome) {
                    AnimatedVisibility(
                        visible = store.toastMessage != null,
                        enter = fadeIn() + scaleIn(initialScale = 0.94f),
                        exit = fadeOut() + scaleOut(targetScale = 0.94f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(
                                bottom = maxOf(
                                    if (showUserTabBar && !isKeyboardOpen) 98.dp else 28.dp,
                                    imeBottomDp + 16.dp
                                ),
                                start = 24.dp,
                                end = 24.dp
                            )
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = SkillCircleColors.DarkGlassTop,
                            shadowElevation = 10.dp
                        ) {
                            Text(
                                text = store.toastMessage ?: "",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp)
                            )
                        }
                    }
                }
            }
        }

        // Global Modals
        val courseModal = store.selectedCourseModal
        if (courseModal != null) {
            // Read revision so progress bar & checkboxes recompose immediately on changes.
            @Suppress("UNUSED_VARIABLE")
            val progressRev = store.courseProgressRevision
            val liveCourse = store.courses.firstOrNull { it.id == courseModal.id } ?: courseModal
            CourseDetailDialog(
                course = liveCourse,
                progress = store.courseProgressFor(liveCourse),
                isBookmarked = store.isCourseBookmarked(liveCourse.id),
                isSignedIn = store.currentUserId != null,
                isReadOnlyOffline = store.isCatalogReadOnly,
                onBookmark = { store.toggleCourseBookmark(liveCourse.id) },
                onToggleEnroll = { store.toggleCourseEnrollment(liveCourse.id) },
                onToggleLesson = { idx -> store.toggleCourseLessonComplete(liveCourse.id, idx) },
                onDismiss = { store.selectedCourseModal = null }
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
                containerColor = SkillCircleColors.Base,
                shape = RoundedCornerShape(26.dp),
                title = { Text("Select language", fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SeedData.languageOptions.forEach { lang ->
                            val selected = store.selectedLanguage == lang
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) SkillCircleColors.Ink else Color.White.copy(alpha = 0.78f)
                                    )
                                    .clickable { store.updateLanguage(lang) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = lang,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) Color.White else SkillCircleColors.Ink
                                )
                                if (selected) {
                                    CheckIcon(tint = Color.White, size = 16.dp)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { store.showLanguageDialog = false }) {
                        Text("Close", color = SkillCircleColors.Ink, fontWeight = FontWeight.SemiBold)
                    }
                }
            )
        }

        if (store.showSettingsDialog) {
            var emailAlerts by remember { mutableStateOf(true) }
            AlertDialog(
                onDismissRequest = { store.showSettingsDialog = false },
                containerColor = SkillCircleColors.Base,
                shape = RoundedCornerShape(26.dp),
                title = { Text("SkillCircle settings", fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Chat & swap notifications", fontSize = 14.sp, color = SkillCircleColors.Ink)
                            Switch(
                                checked = store.notificationsEnabled,
                                onCheckedChange = { store.updateNotificationsEnabled(it) },
                                colors = SwitchDefaults.colors(checkedTrackColor = SkillCircleColors.Ink)
                            )
                        }
                        if (store.notificationsEnabled && !store.hasNotificationPermission) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Blocked by device settings",
                                    fontSize = 12.sp,
                                    color = SkillCircleColors.Secondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (store.notificationPermissionDenied) "Open settings" else "Allow",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SkillCircleColors.Accent,
                                    modifier = Modifier.clickable {
                                        store.requestNotificationPermissionIfNeeded(
                                            force = true,
                                            openSettingsIfDenied = true
                                        )
                                    }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Email swap alerts", fontSize = 14.sp, color = SkillCircleColors.Ink)
                            Switch(
                                checked = emailAlerts,
                                onCheckedChange = { emailAlerts = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = SkillCircleColors.Ink)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Account sync", fontSize = 14.sp, color = SkillCircleColors.Ink)
                            Text(
                                text = store.backendStatus.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = when (store.backendStatus) {
                                    BackendStatus.CONNECTED -> SkillCircleColors.Success
                                    BackendStatus.ERROR -> SkillCircleColors.Accent
                                    else -> SkillCircleColors.Secondary
                                }
                            )
                        }
                    }
                },
                confirmButton = {
                    PrimaryButton(
                        text = "Done",
                        height = 42.dp,
                        fontSize = 14,
                        onClick = {
                            store.refreshAccountSync()
                            store.showSettingsDialog = false
                        },
                        modifier = Modifier.width(116.dp)
                    )
                },
                dismissButton = {
                    TextButton(onClick = { store.showSettingsDialog = false }) {
                        Text("Close", color = SkillCircleColors.Secondary)
                    }
                }
            )
        }

        if (store.showHelpDialog) {
            AlertDialog(
                onDismissRequest = { store.showHelpDialog = false },
                containerColor = SkillCircleColors.Base,
                shape = RoundedCornerShape(26.dp),
                title = { Text("Help and feedback", fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink) },
                text = {
                    Text(
                        text = "Need help with a skill swap, class rating, or time credits?\n\nMessage \"Teams of SC\" directly in Chats or write to support@skillcircle.app.",
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = SkillCircleColors.Secondary
                    )
                },
                confirmButton = {
                    PrimaryButton(
                        text = "Message team",
                        height = 42.dp,
                        fontSize = 14,
                        onClick = {
                            store.showHelpDialog = false
                            store.navigate(AppRoute.ChatThread("thread_teams_sc"))
                        },
                        modifier = Modifier.width(142.dp)
                    )
                },
                dismissButton = {
                    TextButton(onClick = { store.showHelpDialog = false }) {
                        Text("Close", color = SkillCircleColors.Secondary)
                    }
                }
            )
        }

        if (store.showPolicyDialog) {
            AlertDialog(
                onDismissRequest = { store.showPolicyDialog = false },
                containerColor = SkillCircleColors.Base,
                shape = RoundedCornerShape(26.dp),
                title = { Text("Privacy and safety", fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink) },
                text = {
                    Text(
                        text = "SkillCircle is built around fair time-credit exchanges with zero monetary transactions. Your profile, swaps, and class schedules sync securely with your SkillCircle account and are visible only to peers you connect with.",
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = SkillCircleColors.Secondary
                    )
                },
                confirmButton = {
                    PrimaryButton(
                        text = "Got it",
                        height = 42.dp,
                        fontSize = 14,
                        onClick = { store.showPolicyDialog = false },
                        modifier = Modifier.width(104.dp)
                    )
                }
            )
        }

        // Report User dialog (#61)
        val reportTarget = store.reportTargetMentor
        if (reportTarget != null) {
            var selectedReason by remember(reportTarget.id) { mutableStateOf(REPORT_REASONS.first()) }
            var reportDetails by remember(reportTarget.id) { mutableStateOf("") }
            val submittedName = store.reportSubmittedTargetName
            val submittedReason = store.reportSubmittedReason
            val submissionError = store.reportSubmissionError
            val isSubmitting = store.isSubmittingReport
            val isConfirmed = submittedName != null
            val canBlockTarget = reportTarget.id != store.currentUserId &&
                !store.isUserBlocked(reportTarget.id) &&
                isUuid(reportTarget.id)
            AlertDialog(
                onDismissRequest = { if (!isSubmitting) store.dismissReportDialog() },
                containerColor = SkillCircleColors.Base,
                shape = RoundedCornerShape(26.dp),
                title = {
                    Text(
                        text = if (isConfirmed) "Report submitted" else "Report ${reportTarget.name}",
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Ink
                    )
                },
                text = {
                    if (isConfirmed) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Your report against $submittedName for \"$submittedReason\" has been saved for moderation review.",
                                color = SkillCircleColors.Ink,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Our team will review it. If you want to stop seeing or hearing from this member immediately, you can also block them.",
                                color = SkillCircleColors.Secondary,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Select a reason for reporting this member.",
                                color = SkillCircleColors.Secondary,
                                fontSize = 13.sp
                            )
                            REPORT_REASONS.forEach { reason ->
                                val selected = selectedReason == reason
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) SkillCircleColors.Ink else Color.White.copy(alpha = 0.78f))
                                        .clickable(enabled = !isSubmitting) {
                                            selectedReason = reason
                                            store.reportSubmissionError = null
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = reason,
                                        color = if (selected) Color.White else SkillCircleColors.Ink,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                            com.skillcircle.ui.components.GlassTextField(
                                value = reportDetails,
                                onValueChange = {
                                    if (it.length <= MAX_REPORT_DETAILS_LENGTH) {
                                        reportDetails = it
                                        store.reportSubmissionError = null
                                    }
                                },
                                placeholder = if (selectedReason == "Other") {
                                    "Describe the issue (required for Other)..."
                                } else {
                                    "Optional details for moderators..."
                                },
                                height = 74.dp,
                                singleLine = false
                            )
                            if (!submissionError.isNullOrBlank()) {
                                Text(
                                    text = submissionError,
                                    color = SkillCircleColors.Accent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    if (isConfirmed) {
                        PrimaryButton(
                            text = "Done",
                            height = 42.dp,
                            fontSize = 14,
                            onClick = { store.dismissReportDialog() },
                            modifier = Modifier.width(120.dp)
                        )
                    } else {
                        PrimaryButton(
                            text = if (isSubmitting) "Submitting..." else "Submit report",
                            height = 42.dp,
                            fontSize = 14,
                            enabled = !isSubmitting,
                            onClick = {
                                store.submitUserReport(reportTarget, selectedReason, reportDetails)
                            },
                            modifier = Modifier.width(148.dp)
                        )
                    }
                },
                dismissButton = {
                    if (isConfirmed && canBlockTarget) {
                        TextButton(
                            onClick = {
                                val targetId = reportTarget.id
                                val targetName = reportTarget.name
                                store.dismissReportDialog()
                                store.blockUser(targetId, targetName)
                            }
                        ) {
                            Text("Block user", color = SkillCircleColors.Accent)
                        }
                    } else if (!isConfirmed) {
                        TextButton(
                            enabled = !isSubmitting,
                            onClick = { store.dismissReportDialog() }
                        ) {
                            Text("Cancel", color = SkillCircleColors.Secondary)
                        }
                    }
                }
            )
        }

        // Password Reset completion dialog (#44)
        if (store.showPasswordResetModal) {
            var newPw by remember { mutableStateOf("") }
            var confirmPw by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { store.showPasswordResetModal = false },
                containerColor = SkillCircleColors.Base,
                shape = RoundedCornerShape(26.dp),
                title = { Text("Set new password", fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        com.skillcircle.ui.components.GlassTextField(
                            value = newPw,
                            onValueChange = { newPw = it },
                            placeholder = "New password (8+ chars)",
                            isPassword = true,
                            height = 48.dp
                        )
                        com.skillcircle.ui.components.GlassTextField(
                            value = confirmPw,
                            onValueChange = { confirmPw = it },
                            placeholder = "Confirm password",
                            isPassword = true,
                            height = 48.dp
                        )
                    }
                },
                confirmButton = {
                    PrimaryButton(
                        text = "Save password",
                        height = 42.dp,
                        fontSize = 14,
                        onClick = {
                            if (newPw != confirmPw) store.showToast("Passwords do not match.")
                            else store.changeAccountPassword(newPw)
                        },
                        modifier = Modifier.width(148.dp)
                    )
                },
                dismissButton = {
                    TextButton(onClick = { store.showPasswordResetModal = false }) {
                        Text("Cancel", color = SkillCircleColors.Secondary)
                    }
                }
            )
        }

        // Delete Account confirmation dialog (#55, #69)
        if (store.showDeleteAccountConfirm) {
            AlertDialog(
                onDismissRequest = {
                    if (!store.isDeletingAccount) store.showDeleteAccountConfirm = false
                },
                containerColor = SkillCircleColors.Base,
                shape = RoundedCornerShape(26.dp),
                title = { Text("Delete account?", fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink) },
                text = {
                    Text(
                        text = "This permanently deletes your sign-in account, profile, uploaded photos, swaps, chats, and saved data. This action cannot be undone.",
                        fontSize = 14.sp,
                        color = SkillCircleColors.Secondary
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = !store.isDeletingAccount,
                        onClick = {
                            store.deleteAccount {
                                store.showDeleteAccountConfirm = false
                            }
                        }
                    ) {
                        Text(
                            text = if (store.isDeletingAccount) "Deleting..." else "Delete permanently",
                            color = SkillCircleColors.Accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        enabled = !store.isDeletingAccount,
                        onClick = { store.showDeleteAccountConfirm = false }
                    ) {
                        Text("Cancel", color = SkillCircleColors.Ink)
                    }
                }
            )
        }
    }
}

@Composable
private fun ScreenContent(
    store: SkillCircleStore,
    route: AppRoute
) {
    when (route) {
        AppRoute.Splash -> SplashScreen(store)
        AppRoute.Onboarding -> OnboardingScreen(store)
        AppRoute.Login -> LoginScreen(store)
        AppRoute.CreateAccount -> CreateAccountScreen(store)
        is AppRoute.PersonalDob -> PersonalDobScreen(store, route.fromAccount)
        is AppRoute.PersonalCore -> PersonalCoreScreen(store, route.fromAccount)
        is AppRoute.PersonalAvailability -> PersonalAvailabilityScreen(store, route.fromAccount)
        is AppRoute.PersonalBio -> PersonalBioScreen(store, route.fromAccount)
        is AppRoute.UploadPictures -> UploadPicturesScreen(store, route.fromAccount)
        AppRoute.Home -> HomeScreen(store)
        is AppRoute.Search -> SearchExploreScreen(store, route.initialQuery, route.showResultsImmediately)
        is AppRoute.MentorProfile -> MentorProfileScreen(store, route.mentorId, route.searchContext)
        is AppRoute.RequestSwap -> RequestSwapScreen(store, route.mentorId)
        is AppRoute.Community -> CommunityScreen(store, route.initialCategory)
        is AppRoute.CommunityDetail -> CommunityDetailScreen(store, route.communityId)
        is AppRoute.Swap -> SwapScreen(store, route.initialTab)
        AppRoute.Messages -> MessagesInboxScreen(store)
        is AppRoute.ChatThread -> ChatThreadScreen(store, route.threadId)
        AppRoute.Account -> AccountScreen(store)
        is AppRoute.ScheduleClass -> ScheduleClassScreen(store, route.preselectedThreadId)
        AppRoute.ScheduleRecipients -> ScheduleRecipientsScreen(store)
        AppRoute.TimeTable -> TimeTableScreen(store)
        AppRoute.Wallet -> WalletScreen(store)
        AppRoute.Notifications -> NotificationsScreen(store)
        AppRoute.Admin -> AdminScreen(store)
        AppRoute.History -> HistoryScreen(store)
        AppRoute.Portfolio -> PortfolioScreen(store)
        AppRoute.PersonaliseCoaching -> PersonaliseCoachingScreen(store)
        AppRoute.Bookmarks -> BookmarksScreen(store)
        AppRoute.Settings -> SettingsScreen(store)
    }
}

private data class IosRouteEntry(
    val depth: Int,
    val route: AppRoute
)

private enum class IosActiveTransition {
    IDLE,
    DRAGGING,
    PUSH,
    POP,
    TAB,
    REPLACE
}

private enum class IosLayerRole {
    STATIC,
    UNDER_PUSH,
    TOP_PUSH,
    UNDER_POP,
    TOP_POP,
    UNDER_DRAG,
    TOP_DRAG,
    TAB_FROM,
    TAB_TO,
    REPLACE_FROM,
    REPLACE_TO
}

private data class IosRenderLayer(
    val entry: IosRouteEntry,
    val role: IosLayerRole
)

@Composable
private fun IosNavigationStackHost(
    store: SkillCircleStore,
    imeBottomDp: Dp,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val route = store.currentRoute
    val previousRoute = store.previousRoute
    val depth = store.backStackDepth
    val currentEntry = IosRouteEntry(depth = depth, route = route)
    val prevEntry = previousRoute?.let {
        IosRouteEntry(depth = (depth - 1).coerceAtLeast(1), route = it)
    }

    var lastObservedEntry by remember { mutableStateOf(currentEntry) }
    var settledEntry by remember { mutableStateOf(currentEntry) }
    var activeTransition by remember { mutableStateOf(IosActiveTransition.IDLE) }
    var transitionFrom by remember { mutableStateOf<IosRouteEntry?>(null) }
    var transitionTo by remember { mutableStateOf<IosRouteEntry?>(null) }
    var tabDir by remember { mutableIntStateOf(1) }
    var transitionProgress by remember { mutableFloatStateOf(0f) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var isSettling by remember { mutableStateOf(false) }
    var settleJob by remember { mutableStateOf<Job?>(null) }

    val canEdgeSwipeBack = prevEntry != null &&
        !isPrimaryTabRoute(route) &&
        !store.hasActiveOverlay &&
        !hasNestedOverlayBackHandler() &&
        activeTransition == IosActiveTransition.IDLE

    val currentCanSwipe by rememberUpdatedState(canEdgeSwipeBack)
    val currentEntryState = rememberUpdatedState(currentEntry)
    val currentPrevEntryState = rememberUpdatedState(prevEntry)

    val edgeSlopPx = with(density) { 40.dp.toPx() }
    val minFlickVelocityPx = with(density) { 450.dp.toPx() }

    LaunchedEffect(currentEntry) {
        if (currentEntry == lastObservedEntry) return@LaunchedEffect

        settleJob?.cancel()
        settleJob = null

        val from = lastObservedEntry
        val to = currentEntry
        val kind = store.navTransitionKind
        lastObservedEntry = to

        val nextTransition = when (kind) {
            NavTransitionKind.PUSH -> IosActiveTransition.PUSH
            NavTransitionKind.POP -> IosActiveTransition.POP
            NavTransitionKind.TAB -> IosActiveTransition.TAB
            NavTransitionKind.REPLACE -> IosActiveTransition.REPLACE
        }

        Snapshot.withMutableSnapshot {
            isSettling = false
            dragOffsetPx = 0f
            transitionFrom = from
            transitionTo = to
            tabDir = store.tabSlideDirection
            transitionProgress = 0f
            activeTransition = nextTransition
        }

        val durationMs = when (nextTransition) {
            IosActiveTransition.PUSH -> 260
            IosActiveTransition.POP -> 250
            IosActiveTransition.TAB -> 200
            IosActiveTransition.REPLACE -> 160
            IosActiveTransition.IDLE, IosActiveTransition.DRAGGING -> 1
        }

        animate(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing)
        ) { value, _ ->
            transitionProgress = value
        }

        Snapshot.withMutableSnapshot {
            settledEntry = to
            activeTransition = IosActiveTransition.IDLE
            transitionFrom = null
            transitionTo = null
            transitionProgress = 0f
        }
    }

    val swipeModifier = Modifier.pointerInput(currentEntry) {
        val widthPx = size.width.toFloat().coerceAtLeast(1f)
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (isSettling || !currentCanSwipe || hasNestedOverlayBackHandler() || down.position.x > edgeSlopPx) {
                return@awaitEachGesture
            }

            var detectedRightSwipe = false
            var initialOver = 0f
            val dragChange = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                if (over > 0f) {
                    detectedRightSwipe = true
                    initialOver = over
                    change.consume()
                }
            }
            if (dragChange == null || !detectedRightSwipe || !currentCanSwipe || hasNestedOverlayBackHandler()) return@awaitEachGesture

            val swipedEntry = currentEntryState.value
            val underEntry = currentPrevEntryState.value ?: return@awaitEachGesture
            val velocityTracker = VelocityTracker()
            velocityTracker.addPosition(down.uptimeMillis, down.position)
            velocityTracker.addPosition(dragChange.uptimeMillis, dragChange.position)

            Snapshot.withMutableSnapshot {
                transitionFrom = swipedEntry
                transitionTo = underEntry
                dragOffsetPx = initialOver.coerceIn(0f, widthPx)
                activeTransition = IosActiveTransition.DRAGGING
            }

            val completedDrag = horizontalDrag(dragChange.id) { change ->
                val delta = change.positionChange().x
                change.consume()
                velocityTracker.addPosition(change.uptimeMillis, change.position)
                dragOffsetPx = (dragOffsetPx + delta).coerceIn(0f, widthPx)
            }

            val velocityX = velocityTracker.calculateVelocity().x
            val startOffset = dragOffsetPx
            val shouldPop = completedDrag && (
                (startOffset > widthPx * 0.25f && velocityX > -minFlickVelocityPx) ||
                    (velocityX > minFlickVelocityPx && startOffset > edgeSlopPx)
                )

            isSettling = true
            settleJob = scope.launch {
                if (shouldPop) {
                    animate(
                        initialValue = startOffset,
                        targetValue = widthPx,
                        initialVelocity = velocityX.coerceAtLeast(0f),
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                            visibilityThreshold = 1f
                        )
                    ) { value, _ ->
                        dragOffsetPx = value.coerceIn(0f, widthPx)
                    }
                    if (currentEntryState.value == swipedEntry) {
                        triggerSelectionHaptic()
                        Snapshot.withMutableSnapshot {
                            if (store.navigateBack()) {
                                val nextEntry = IosRouteEntry(
                                    depth = store.backStackDepth,
                                    route = store.currentRoute
                                )
                                settledEntry = nextEntry
                                lastObservedEntry = nextEntry
                            }
                            activeTransition = IosActiveTransition.IDLE
                            transitionFrom = null
                            transitionTo = null
                            dragOffsetPx = 0f
                            isSettling = false
                        }
                    }
                } else {
                    animate(
                        initialValue = startOffset,
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium,
                            visibilityThreshold = 1f
                        )
                    ) { value, _ ->
                        dragOffsetPx = value.coerceIn(0f, widthPx)
                    }
                    if (currentEntryState.value == swipedEntry && activeTransition == IosActiveTransition.DRAGGING) {
                        Snapshot.withMutableSnapshot {
                            activeTransition = IosActiveTransition.IDLE
                            transitionFrom = null
                            transitionTo = null
                            dragOffsetPx = 0f
                            isSettling = false
                        }
                    }
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier.then(swipeModifier)
    ) {
        val containerWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
        val shadowWidthPx = with(density) { 18.dp.toPx() }

        val layers: List<IosRenderLayer> = when (activeTransition) {
            IosActiveTransition.IDLE -> listOf(
                IosRenderLayer(settledEntry, IosLayerRole.STATIC)
            )
            IosActiveTransition.DRAGGING -> {
                val from = transitionFrom
                val to = transitionTo
                if (from != null && to != null) {
                    listOf(
                        IosRenderLayer(to, IosLayerRole.UNDER_DRAG),
                        IosRenderLayer(from, IosLayerRole.TOP_DRAG)
                    )
                } else {
                    listOf(IosRenderLayer(settledEntry, IosLayerRole.STATIC))
                }
            }
            IosActiveTransition.PUSH -> {
                val from = transitionFrom
                val to = transitionTo
                if (from != null && to != null) {
                    listOf(
                        IosRenderLayer(from, IosLayerRole.UNDER_PUSH),
                        IosRenderLayer(to, IosLayerRole.TOP_PUSH)
                    )
                } else {
                    listOf(IosRenderLayer(settledEntry, IosLayerRole.STATIC))
                }
            }
            IosActiveTransition.POP -> {
                val from = transitionFrom
                val to = transitionTo
                if (from != null && to != null) {
                    listOf(
                        IosRenderLayer(to, IosLayerRole.UNDER_POP),
                        IosRenderLayer(from, IosLayerRole.TOP_POP)
                    )
                } else {
                    listOf(IosRenderLayer(settledEntry, IosLayerRole.STATIC))
                }
            }
            IosActiveTransition.TAB -> {
                val from = transitionFrom
                val to = transitionTo
                if (from != null && to != null) {
                    listOf(
                        IosRenderLayer(from, IosLayerRole.TAB_FROM),
                        IosRenderLayer(to, IosLayerRole.TAB_TO)
                    )
                } else {
                    listOf(IosRenderLayer(settledEntry, IosLayerRole.STATIC))
                }
            }
            IosActiveTransition.REPLACE -> {
                val from = transitionFrom
                val to = transitionTo
                if (from != null && to != null) {
                    listOf(
                        IosRenderLayer(from, IosLayerRole.REPLACE_FROM),
                        IosRenderLayer(to, IosLayerRole.REPLACE_TO)
                    )
                } else {
                    listOf(IosRenderLayer(settledEntry, IosLayerRole.STATIC))
                }
            }
        }

        for (layer in layers) {
            val role = layer.role
            val showLeadingShadow = role == IosLayerRole.TOP_PUSH ||
                role == IosLayerRole.TOP_POP ||
                role == IosLayerRole.TOP_DRAG
            val blockTouches = role == IosLayerRole.TOP_POP ||
                role == IosLayerRole.UNDER_PUSH ||
                role == IosLayerRole.UNDER_POP ||
                role == IosLayerRole.UNDER_DRAG

            key(layer.entry) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val w = containerWidthPx
                            val p = transitionProgress
                            val dragP = (dragOffsetPx / w).coerceIn(0f, 1f)
                            translationX = when (role) {
                                IosLayerRole.STATIC,
                                IosLayerRole.REPLACE_FROM,
                                IosLayerRole.REPLACE_TO -> 0f
                                IosLayerRole.UNDER_PUSH -> -w * 0.22f * p
                                IosLayerRole.TOP_PUSH -> w * (1f - p)
                                IosLayerRole.UNDER_POP -> -w * 0.22f * (1f - p)
                                IosLayerRole.TOP_POP -> w * p
                                IosLayerRole.UNDER_DRAG -> -w * 0.22f * (1f - dragP)
                                IosLayerRole.TOP_DRAG -> dragOffsetPx
                                IosLayerRole.TAB_FROM -> -tabDir * (w / 7f) * p
                                IosLayerRole.TAB_TO -> tabDir * (w / 7f) * (1f - p)
                            }
                            alpha = when (role) {
                                IosLayerRole.TAB_TO,
                                IosLayerRole.REPLACE_TO -> p
                                else -> 1f
                            }
                        }
                        .then(
                            if (blockTouches) {
                                Modifier.pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                drawContent()
                                val p = transitionProgress
                                val dragP = (dragOffsetPx / containerWidthPx).coerceIn(0f, 1f)
                                val scrimAlpha = when (role) {
                                    IosLayerRole.UNDER_PUSH -> 0.08f * p
                                    IosLayerRole.UNDER_POP -> 0.08f * (1f - p)
                                    IosLayerRole.UNDER_DRAG -> 0.08f * (1f - dragP)
                                    else -> 0f
                                }
                                if (scrimAlpha > 0.001f) {
                                    drawRect(Color.Black.copy(alpha = scrimAlpha))
                                }
                            }
                    ) {
                        AppBackground(
                            variant = backgroundVariantFor(layer.entry.route),
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = imeBottomDp)
                        ) {
                            ScreenContent(store = store, route = layer.entry.route)
                        }
                    }

                    if (showLeadingShadow) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(18.dp)
                                .fillMaxHeight()
                                .graphicsLayer { translationX = -shadowWidthPx }
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.14f))
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}
