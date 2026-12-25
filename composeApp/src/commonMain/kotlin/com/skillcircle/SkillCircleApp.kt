package com.skillcircle

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skillcircle.backend.BackendStatus
import com.skillcircle.data.SeedData
import com.skillcircle.model.AppRoute
import com.skillcircle.model.BottomTab
import com.skillcircle.platform.PlatformBackHandler
import com.skillcircle.platform.bindNativeAppleTabCallbacks
import com.skillcircle.platform.bindNotificationCallbacks
import com.skillcircle.platform.consumePendingNotificationThreadId
import com.skillcircle.platform.syncAppleChrome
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
import com.skillcircle.ui.screens.SplashScreen
import com.skillcircle.ui.screens.SwapScreen
import com.skillcircle.ui.screens.TimeTableScreen
import com.skillcircle.ui.screens.UploadPicturesScreen
import com.skillcircle.ui.screens.WalletScreen
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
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
    val previousRoute = store.previousRoute
    val scope = rememberCoroutineScope()

    PlatformBackHandler(
        enabled = !usesNativeAppleChrome && (
            store.isDrawerOpen ||
                store.selectedCourseModal != null ||
                store.selectedArticleModal != null ||
                store.showLanguageDialog ||
                store.showSettingsDialog ||
                store.showHelpDialog ||
                store.showPolicyDialog ||
                store.activeCallThreadName != null ||
                store.rateSheetClass != null ||
                store.canNavigateBack
            )
    ) {
        when {
            store.rateSheetClass != null -> store.rateSheetClass = null
            store.selectedCourseModal != null -> store.selectedCourseModal = null
            store.selectedArticleModal != null -> store.selectedArticleModal = null
            store.activeCallThreadName != null -> store.activeCallThreadName = null
            store.showLanguageDialog -> store.showLanguageDialog = false
            store.showSettingsDialog -> store.showSettingsDialog = false
            store.showHelpDialog -> store.showHelpDialog = false
            store.showPolicyDialog -> store.showPolicyDialog = false
            else -> store.navigateBack()
        }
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
            }
        )
        consumePendingNotificationThreadId()?.let { threadId ->
            store.handleNotificationThreadOpen(threadId)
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
        AppRoute.TimeTable -> true
        else -> false
    }
    val isAdminRoute = route == AppRoute.Admin && store.isAdmin

    val selectedTab: BottomTab? = when (route) {
        AppRoute.Home,
        is AppRoute.Community,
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

        // Edge-swipe back is strictly iOS-only; Android relies exclusively on system back navigation
        val canEdgeSwipeBack = usesNativeAppleChrome &&
            previousRoute != null &&
            !isPrimaryTabRoute(route) &&
            store.rateSheetClass == null

        var activeSwipeRoute by remember { mutableStateOf<AppRoute?>(null) }
        var dragOffsetPx by remember { mutableFloatStateOf(0f) }
        var isSettling by remember { mutableStateOf(false) }
        var suppressPopFromRoute by remember { mutableStateOf<AppRoute?>(null) }

        LaunchedEffect(route) {
            if (activeSwipeRoute != route) {
                activeSwipeRoute = null
                dragOffsetPx = 0f
                isSettling = false
            }
            if (suppressPopFromRoute != null && suppressPopFromRoute != route) {
                suppressPopFromRoute = null
            }
        }

        val currentCanSwipe by rememberUpdatedState(canEdgeSwipeBack)
        val edgeSlopPx = with(density) { 40.dp.toPx() }
        val minFlickVelocityPx = with(density) { 450.dp.toPx() }

        val rootSwipeModifier = if (usesNativeAppleChrome) {
            Modifier.pointerInput(route) {
                val widthPx = size.width.toFloat().coerceAtLeast(1f)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (isSettling || !currentCanSwipe || down.position.x > edgeSlopPx) {
                        return@awaitEachGesture
                    }

                    var detectedRightSwipe = false
                    val dragChange = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                        if (over > 0f) {
                            detectedRightSwipe = true
                            change.consume()
                        }
                    }
                    if (dragChange == null || !detectedRightSwipe) return@awaitEachGesture

                    val swipedRoute = route
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(dragChange.uptimeMillis, dragChange.position)
                    activeSwipeRoute = swipedRoute
                    dragOffsetPx = dragChange.positionChange().x.coerceIn(0f, widthPx)

                    val completedDrag = horizontalDrag(dragChange.id) { change ->
                        val delta = change.positionChange().x
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        dragOffsetPx = (dragOffsetPx + delta).coerceIn(0f, widthPx)
                    }

                    val velocityX = velocityTracker.calculateVelocity().x
                    val startOffset = dragOffsetPx
                    val shouldPop = completedDrag && (
                        startOffset > widthPx * 0.25f ||
                            (velocityX > minFlickVelocityPx && startOffset > edgeSlopPx)
                        )

                    isSettling = true
                    scope.launch {
                        if (shouldPop) {
                            animate(
                                initialValue = startOffset,
                                targetValue = widthPx,
                                initialVelocity = velocityX.coerceAtLeast(0f),
                                animationSpec = tween(
                                    durationMillis = 155,
                                    easing = FastOutSlowInEasing
                                )
                            ) { value, _ ->
                                dragOffsetPx = value
                            }
                            triggerSelectionHaptic()
                            Snapshot.withMutableSnapshot {
                                suppressPopFromRoute = swipedRoute
                                activeSwipeRoute = null
                                dragOffsetPx = 0f
                                isSettling = false
                                store.navigateBack()
                            }
                        } else {
                            animate(
                                initialValue = startOffset,
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ) { value, _ ->
                                dragOffsetPx = value
                            }
                            activeSwipeRoute = null
                            dragOffsetPx = 0f
                            isSettling = false
                        }
                    }
                }
            }
        } else {
            Modifier
        }

        CompositionLocalProvider(LocalHazeState provides composeHazeState) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .then(rootSwipeModifier)
            ) {
                val containerWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
                val isSwipingThisRoute = activeSwipeRoute == route && previousRoute != null && dragOffsetPx > 0.5f
                val swipeProgress = if (isSwipingThisRoute) (dragOffsetPx / containerWidthPx).coerceIn(0f, 1f) else 0f
                val peekRoute = if (isSwipingThisRoute) previousRoute else null

                // Cached pastel ambient canvas (no HazeSource on iOS!)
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

                // Peek-underneath previous route during iOS left-edge swipe back
                if (peekRoute != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = imeBottomDp)
                            .graphicsLayer {
                                translationX = -containerWidthPx * 0.22f * (1f - swipeProgress)
                            }
                    ) {
                        AppBackground(
                            variant = backgroundVariantFor(peekRoute),
                            modifier = Modifier.fillMaxSize()
                        )
                        ScreenContent(store = store, route = peekRoute)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.08f * (1f - swipeProgress)))
                        )
                    }
                }

                // Active screen layer
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = imeBottomDp)
                        .graphicsLayer {
                            translationX = if (isSwipingThisRoute) dragOffsetPx else 0f
                        }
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
                            if (suppressPopFromRoute != null && initialState == suppressPopFromRoute) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else if (!usesNativeAppleChrome) {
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
                            } else when (store.navTransitionKind) {
                                NavTransitionKind.TAB -> {
                                    val dir = store.tabSlideDirection
                                    (slideInHorizontally(
                                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                                        initialOffsetX = { full -> dir * (full / 7) }
                                    ) + fadeIn(tween(170))) togetherWith
                                        (slideOutHorizontally(
                                            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                                            targetOffsetX = { full -> -dir * (full / 7) }
                                        ) + fadeOut(tween(150)))
                                }
                                NavTransitionKind.PUSH -> {
                                    (slideInHorizontally(
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        ),
                                        initialOffsetX = { it }
                                    ) + fadeIn(tween(110))) togetherWith
                                        (slideOutHorizontally(
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            ),
                                            targetOffsetX = { -it / 4 }
                                        ) + fadeOut(tween(130)))
                                }
                                NavTransitionKind.POP -> {
                                    (slideInHorizontally(
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        ),
                                        initialOffsetX = { -it / 4 }
                                    ) + fadeIn(tween(110))) togetherWith
                                        (slideOutHorizontally(
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            ),
                                            targetOffsetX = { it }
                                        ) + fadeOut(tween(130)))
                                }
                                NavTransitionKind.REPLACE -> {
                                    fadeIn(tween(160)) togetherWith fadeOut(tween(140))
                                }
                            }
                        },
                        label = "liquidGlassRouteTransition"
                    ) { r ->
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (usesNativeAppleChrome && previousRoute != null && !isPrimaryTabRoute(r)) {
                                // Solid canvas inside pushed routes prevents translucent card bleed during slide/swipe
                                AppBackground(
                                    variant = backgroundVariantFor(r),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            ScreenContent(store = store, route = r)
                        }
                    }

                    // Soft iOS edge-drag shadow divider when swiping back
                    if (isSwipingThisRoute) {
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .fillMaxHeight()
                                .graphicsLayer { translationX = -18.dp.toPx() }
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.14f))
                                    )
                                )
                        )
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
            CourseDetailDialog(
                course = courseModal,
                isBookmarked = store.isCourseBookmarked(courseModal.id),
                onBookmark = { store.toggleCourseBookmark(courseModal.id) },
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
                                onCheckedChange = { store.setNotificationsEnabled(it) },
                                colors = SwitchDefaults.colors(checkedTrackColor = SkillCircleColors.Ink)
                            )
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

        val activeCallTarget = store.activeCallThreadName
        if (activeCallTarget != null) {
            AlertDialog(
                onDismissRequest = { store.activeCallThreadName = null },
                containerColor = SkillCircleColors.DarkGlassTop,
                shape = RoundedCornerShape(26.dp),
                title = {
                    Text(
                        text = "SkillCircle Session Call",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Connecting to $activeCallTarget...",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "HD peer session audio",
                            color = Color.White.copy(alpha = 0.68f),
                            fontSize = 13.sp
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { store.activeCallThreadName = null }) {
                        Text(
                            text = "End call",
                            color = SkillCircleColors.Accent,
                            fontWeight = FontWeight.Bold
                        )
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
        is AppRoute.PersonalBio -> PersonalBioScreen(store, route.fromAccount)
        is AppRoute.UploadPictures -> UploadPicturesScreen(store, route.fromAccount)
        AppRoute.Home -> HomeScreen(store)
        is AppRoute.Search -> SearchExploreScreen(store, route.initialQuery, route.showResultsImmediately)
        is AppRoute.MentorProfile -> MentorProfileScreen(store, route.mentorId, route.searchContext)
        is AppRoute.RequestSwap -> RequestSwapScreen(store, route.mentorId)
        is AppRoute.Community -> CommunityScreen(store, route.initialCategory)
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
    }
}
