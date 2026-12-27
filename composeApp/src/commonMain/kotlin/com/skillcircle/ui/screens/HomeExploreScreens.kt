package com.skillcircle.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skillcircle.data.SeedData
import com.skillcircle.model.AppRoute
import com.skillcircle.model.CatalogSource
import com.skillcircle.model.Course
import com.skillcircle.model.CourseProgressSummary
import com.skillcircle.model.ExploreArticle
import com.skillcircle.model.ExploreSortOption
import com.skillcircle.model.MAX_SWAP_NOTE_LENGTH
import com.skillcircle.model.Mentor
import com.skillcircle.model.ReciprocalMatchResult
import com.skillcircle.model.ScheduledClass
import com.skillcircle.model.SwapRequestGuard
import com.skillcircle.model.WEEKDAY_SHORT_NAMES_MON_FIRST
import com.skillcircle.model.availableExploreLanguages
import com.skillcircle.model.defaultFutureSwapDateTime
import com.skillcircle.model.emptyExploreMessage
import com.skillcircle.model.filterAndSortExploreMentors
import com.skillcircle.model.findBookedSwapConflict
import com.skillcircle.model.formatAvailabilitySummary
import com.skillcircle.model.formatEnrollmentCountLabel
import com.skillcircle.model.formatEpochMillisAsIsoUtc
import com.skillcircle.model.formatLocalSlotLabel
import com.skillcircle.model.formatReviewCountLabel
import com.skillcircle.model.generateProposedSwapSlots
import com.skillcircle.model.resolveCompletenessSetupRoute
import com.skillcircle.model.resolveScheduledClassDate
import com.skillcircle.model.selectNextUpcomingClass
import com.skillcircle.model.swapRequestGuardMessage
import com.skillcircle.model.validateFutureDateTime
import com.skillcircle.platform.PlatformBackHandler
import com.skillcircle.platform.currentEpochMillis
import com.skillcircle.platform.currentLocalDate
import com.skillcircle.platform.currentTimeMinutesOfDay
import com.skillcircle.platform.currentTimezoneLabel
import com.skillcircle.platform.localDateTimeToEpochMillis
import com.skillcircle.backend.BackendStatus
import com.skillcircle.state.SkillCircleStore
import com.skillcircle.theme.SkillCircleColors
import com.skillcircle.ui.components.DarkGlassCard
import com.skillcircle.ui.components.FilterMentorsDialog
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
import com.skillcircle.ui.components.SkillCircleDateTimePickerDialog
import com.skillcircle.ui.components.initialsFromName
import com.skillcircle.ui.icons.BellIcon
import com.skillcircle.ui.icons.BookmarkRibbonIcon
import com.skillcircle.ui.icons.CalendarIcon
import com.skillcircle.ui.icons.ChatBubbleOutlineIcon
import com.skillcircle.ui.icons.CheckIcon
import com.skillcircle.ui.icons.CloseXIcon
import com.skillcircle.ui.icons.FilterSlidersIcon
import com.skillcircle.ui.icons.MoreDotsIcon
import com.skillcircle.ui.icons.SearchLensIcon
import com.skillcircle.ui.icons.SendPlaneIcon
import com.skillcircle.ui.icons.SingleStarIcon
import com.skillcircle.ui.icons.SkillCircleLogoMark
import com.skillcircle.ui.icons.StarRatingRow
import com.skillcircle.ui.icons.SwapArrowsIcon
import com.skillcircle.ui.icons.UsersGroupIcon
import com.skillcircle.ui.icons.VideoCamIcon
import org.jetbrains.compose.resources.painterResource

private fun levelForMentor(mentor: Mentor): String = when {
    mentor.experienceYears >= 8 -> "Advanced"
    mentor.experienceYears >= 4 -> "Intermediate"
    mentor.experienceYears > 0 -> "Beginner friendly"
    else -> mentor.teachSkillLevels.values.firstOrNull().orEmpty()
}

@Composable
internal fun OfflineCatalogBanner(
    title: String,
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = SkillCircleColors.Accent
                )
                Text(
                    text = message,
                    fontSize = 12.sp,
                    color = SkillCircleColors.Secondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            SecondaryButton(
                text = "Retry",
                height = 36.dp,
                fontSize = 13,
                onClick = onRetry,
                modifier = Modifier.width(84.dp)
            )
        }
    }
}

@Composable
fun HomeScreen(
    store: SkillCircleStore,
    modifier: Modifier = Modifier
) {
    var activeJoinClass by remember { mutableStateOf<ScheduledClass?>(null) }
    val firstName = store.userProfile.firstName.trim().ifBlank { "Friend" }
    val today = remember { currentLocalDate() }
    val allClasses = store.scheduledClasses.toList()
    val nextClass = remember(allClasses, today) { selectNextUpcomingClass(allClasses, today) }
    val nextClassDate = remember(nextClass) { nextClass?.let(::resolveScheduledClassDate) }
    val nextWorkshop = store.workshops.firstOrNull()

    LazyColumn(
        state = store.listStateFor("home"),
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Brand bar + search & bell icons
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SkillCircleLogoMark(size = 28.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "SkillCircle",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SkillCircleColors.Ink,
                        letterSpacing = (-0.2).sp
                    )
                }
                GlassIconButton(onClick = { store.navigate(AppRoute.Search()) }) {
                    SearchLensIcon(tint = SkillCircleColors.Ink, size = 19.dp)
                }
                Spacer(Modifier.width(10.dp))
                GlassIconButton(
                    showBadgeDot = store.unreadNotificationsCount > 0,
                    onClick = { store.navigate(AppRoute.Notifications) }
                ) {
                    BellIcon(tint = SkillCircleColors.Ink, size = 19.dp)
                }
            }
        }

        // Greeting
        item {
            Text(
                text = "Good evening, $firstName",
                fontSize = 31.sp,
                fontWeight = FontWeight.Bold,
                color = SkillCircleColors.Ink,
                letterSpacing = (-0.6).sp,
                lineHeight = 36.sp,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        // Live sync / offline catalog banner when connection drops or fallback catalog is shown
        if (store.backendStatus == BackendStatus.ERROR || store.catalogSource == CatalogSource.SEED_FALLBACK) {
            item {
                OfflineCatalogBanner(
                    title = if (store.isCatalogReadOnly) store.offlineCatalogTitle else "Sync paused",
                    message = if (store.isCatalogReadOnly) {
                        store.offlineCatalogMessage
                    } else {
                        store.lastBackendError ?: "Tap Retry to sync."
                    },
                    onRetry = { store.retryBackendSync() },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }

        // Finish setup prompt for existing incomplete users (#64)
        if (store.showFinishSetupPrompt) {
            item(key = "home_finish_setup_prompt") {
                ProfileCompletenessCard(
                    completeness = store.profileCompleteness,
                    title = "Finish setting up your profile",
                    strong = true,
                    actionLabel = "Finish setup",
                    onActionClick = { store.openFinishSetup(fromAccount = true) },
                    onMissingItemClick = { item ->
                        store.navigate(resolveCompletenessSetupRoute(item, fromAccount = true))
                    },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }

        // Dark Time Credits Hero Card
        item {
            DarkGlassCard(
                cornerRadius = 28.dp,
                contentPadding = PaddingValues(22.dp),
                onClick = { store.navigate(AppRoute.Wallet) },
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Time credits",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                        SkillCircleLogoMark(
                            size = 28.dp,
                            primaryColor = Color.White,
                            accentColor = SkillCircleColors.Accent
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = "${store.timeCredits}",
                                fontSize = 48.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                letterSpacing = (-1.2).sp,
                                lineHeight = 50.sp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "hours",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.padding(bottom = 7.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable { store.navigate(AppRoute.Wallet) }
                                .padding(horizontal = 20.dp, vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "View wallet",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SkillCircleColors.Ink,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val rollout = store.weeklyRollout
                    Text(
                        text = if (store.timeCredits == 0) "Credits exhausted" else "+${store.earnedThisWeek} earned this week",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (store.timeCredits == 0) Color(0xFFFFB59C) else Color(0xFF8BE2B6)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Refills every Sunday · Next in ${rollout.countdownLabel}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Next class card
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Next class",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = SkillCircleColors.Ink
                )
                GlassCard(
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(16.dp),
                    onClick = { store.navigate(AppRoute.TimeTable) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .size(width = 56.dp, height = 58.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(SkillCircleColors.Ink),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = (nextClassDate?.shortMonthName ?: today.shortMonthName).uppercase(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.65f),
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                text = "${nextClassDate?.dayOfMonth ?: today.dayOfMonth}",
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = nextClass?.topic ?: "No upcoming session",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = SkillCircleColors.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = if (nextClass != null) {
                                    nextClass.timingLabel
                                } else {
                                    "Schedule a swap class"
                                },
                                fontSize = 13.sp,
                                color = SkillCircleColors.Secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        if (nextClass != null) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(SkillCircleColors.Ink)
                                    .clickable { activeJoinClass = nextClass }
                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Join",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(SkillCircleColors.Ink)
                                    .clickable { store.navigate(AppRoute.ScheduleClass()) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Schedule",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // Best matches for you horizontal carousel (full-bleed edge-to-edge scrolling)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Best matches for you",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Ink
                    )
                    Text(
                        text = "See all",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.Secondary,
                        modifier = Modifier.clickable {
                            store.navigate(AppRoute.Search())
                        }
                    )
                }

                if (store.mentors.isEmpty() && store.directoryUsers.isEmpty() && store.backendStatus == BackendStatus.ERROR) {
                    GlassCard(
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(18.dp),
                        modifier = Modifier.padding(horizontal = 20.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "You're offline",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = SkillCircleColors.Ink
                            )
                            Text(
                                text = "Connect to the internet and tap Retry to load recommended mentors.",
                                fontSize = 13.sp,
                                color = SkillCircleColors.Secondary
                            )
                        }
                    }
                } else {
                    val rankedMentors = remember(
                        store.directoryUsers.toList(),
                        store.mentors.toList(),
                        store.blockedUserIds.toList(),
                        store.currentUserId,
                        store.userProfile.skillOwned,
                        store.userProfile.achievements,
                        store.userSkillsRevision,
                        store.userProfile.experienceYears,
                        store.selectedLanguage,
                        store.preferredSwapMode,
                        store.freeDays.toList()
                    ) {
                        store.rankedMatchCandidates(
                            store.directoryUsers.toList() + store.mentors.toList()
                        ).take(6)
                    }
                    if (store.showFinishSetupPrompt && rankedMentors.isEmpty()) {
                        GlassCard(
                            cornerRadius = 22.dp,
                            contentPadding = PaddingValues(18.dp),
                            modifier = Modifier.padding(horizontal = 20.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Complete setup to unlock matches",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SkillCircleColors.Ink
                                )
                                Text(
                                    text = "Add a teach skill, a learn skill, and your availability so we can recommend the right people.",
                                    fontSize = 13.sp,
                                    color = SkillCircleColors.Secondary
                                )
                                PrimaryButton(
                                    text = "Finish setup",
                                    height = 44.dp,
                                    fontSize = 14,
                                    onClick = { store.openFinishSetup(fromAccount = true) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    } else {
                        if (store.showFinishSetupPrompt) {
                            Text(
                                text = "Finish your skills & availability for personalized matches.",
                                fontSize = 13.sp,
                                color = SkillCircleColors.Secondary,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
                            )
                        }
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(rankedMentors, key = { _, pair -> pair.first.id }) { _, (mentor, match) ->
                                BestMatchGlassCard(
                                    mentor = mentor,
                                    match = match,
                                    onClick = { store.navigate(AppRoute.MentorProfile(mentor.id, mentor.role)) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Upcoming workshops (no GPS/distance data claimed #36, #62)
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Upcoming workshops",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Ink
                    )
                    Text(
                        text = "Explore",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.Secondary,
                        modifier = Modifier.clickable { store.navigate(AppRoute.Community()) }
                    )
                }
                GlassCard(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                    onClick = { store.navigate(AppRoute.Community()) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UsersGroupIcon(tint = SkillCircleColors.Ink, size = 20.dp)
                        Spacer(Modifier.width(14.dp))
                        Text(
                            text = if (nextWorkshop != null) {
                                "${nextWorkshop.title} · ${nextWorkshop.dateTime.substringBefore(" ·")}"
                            } else {
                                "Explore neighborhood workshops"
                            },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = SkillCircleColors.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    activeJoinClass?.let { cls ->
        JoinClassGlassDialog(
            scheduledClass = cls,
            onMarkCompleted = {
                activeJoinClass = null
                store.rateSheetClass = cls
            },
            onDismiss = { activeJoinClass = null }
        )
    }
}

@Composable
private fun BestMatchGlassCard(
    mentor: Mentor,
    match: ReciprocalMatchResult,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier.width(214.dp),
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                GlassAvatar(
                    initials = initialsFromName(mentor.name),
                    size = 44.dp,
                    toneSeed = mentor.id
                )
                if (match.score > 0) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(SkillCircleColors.Ink)
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${match.score}%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = mentor.name,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = SkillCircleColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = match.reason,
                fontSize = 13.sp,
                color = SkillCircleColors.Secondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (mentor.rating > 0f) {
                    StarRatingRow(
                        rating = mentor.rating,
                        starSize = 14.dp
                    )
                    Spacer(Modifier.width(6.dp))
                    val mentorLevel = levelForMentor(mentor)
                    val metaLabel = if (mentorLevel.isNotEmpty()) {
                        "${mentor.rating} · $mentorLevel"
                    } else {
                        "${mentor.rating}"
                    }
                    Text(
                        text = metaLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.Secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    val mentorLevel = levelForMentor(mentor)
                    Text(
                        text = if (mentorLevel.isNotEmpty()) "No reviews yet · $mentorLevel" else "No reviews yet",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.Secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun JoinClassGlassDialog(
    scheduledClass: ScheduledClass,
    onMarkCompleted: () -> Unit,
    onDismiss: () -> Unit,
    onReschedule: (() -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
    onReportNoShow: (() -> Unit)? = null,
    statusNote: String? = null,
    reasonNote: String? = null
) {
    PlatformBackHandler(enabled = true) { onDismiss() }

    val isPeer = !scheduledClass.partnerId.isNullOrBlank()
    val creditNote = if (isPeer) {
        "1 time credit moves only after both sides confirm (or 48h after the first confirmation)."
    } else {
        "1 time credit transfers when the session is marked completed."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SkillCircleColors.Base,
        shape = RoundedCornerShape(26.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VideoCamIcon(tint = SkillCircleColors.Accent, size = 22.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Live session room",
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = SkillCircleColors.Ink
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = scheduledClass.topic,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = SkillCircleColors.Ink
                )
                Text(
                    text = "With ${scheduledClass.partnerName} · ${scheduledClass.timingLabel}",
                    fontSize = 14.sp,
                    color = SkillCircleColors.Secondary
                )
                if (!statusNote.isNullOrBlank()) {
                    Text(
                        text = statusNote,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SkillCircleColors.TagBlueText
                    )
                }
                if (!reasonNote.isNullOrBlank()) {
                    Text(
                        text = reasonNote,
                        fontSize = 12.sp,
                        color = SkillCircleColors.Secondary
                    )
                }
                Text(
                    text = creditNote,
                    fontSize = 13.sp,
                    color = SkillCircleColors.Faint
                )
                if (onReschedule != null || onCancel != null || onReportNoShow != null) {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onReschedule != null) {
                            TextButton(onClick = onReschedule) {
                                Text(
                                    "Reschedule",
                                    color = SkillCircleColors.Ink,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                        if (onCancel != null) {
                            TextButton(onClick = onCancel) {
                                Text(
                                    "Cancel",
                                    color = Color(0xFFB42318),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                        if (onReportNoShow != null) {
                            TextButton(onClick = onReportNoShow) {
                                Text(
                                    "No-show",
                                    color = SkillCircleColors.Secondary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            PrimaryButton(
                text = if (scheduledClass.partnerConfirmedCompletion && !scheduledClass.userConfirmedCompletion) {
                    "Confirm done"
                } else {
                    "Mark completed"
                },
                height = 44.dp,
                fontSize = 14,
                onClick = onMarkCompleted,
                modifier = Modifier.width(156.dp)
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = SkillCircleColors.Secondary, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchExploreScreen(
    store: SkillCircleStore,
    initialQuery: String = "",
    @Suppress("UNUSED_PARAMETER") showResultsImmediately: Boolean = false,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf(initialQuery) }
    var showFilterDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialQuery) {
        if (initialQuery.isNotBlank()) query = initialQuery
    }

    LaunchedEffect(query) {
        if (query.isNotBlank()) kotlinx.coroutines.delay(180)
        store.searchDirectoryByQuery(query)
    }

    val effectiveFilter = remember(store.exploreFilter, store.minExperienceFilter, store.minRatingFilter) {
        store.exploreFilter.copy(
            minExperience = maxOf(store.exploreFilter.minExperience, store.minExperienceFilter),
            minRating = maxOf(store.exploreFilter.minRating, store.minRatingFilter)
        )
    }
    val selectedCategory = effectiveFilter.category
    val activeFilters = remember(effectiveFilter) { effectiveFilter.activeFilters() }
    val availableLanguages = remember(store.directoryUsers.toList(), store.mentors.toList()) {
        availableExploreLanguages(
            baseLanguages = SeedData.languageOptions,
            candidates = store.directoryUsers.toList() + store.mentors.toList()
        )
    }

    val filteredMentors = remember(
        query,
        store.mentors.toList(),
        store.directoryUsers.toList(),
        store.blockedUserIds.toList(),
        effectiveFilter,
        store.reviewsRevision,
        store.currentUserId,
        store.userProfile.username,
        store.userProfile.skillOwned,
        store.userProfile.achievements,
        store.userSkillsRevision,
        store.userProfile.experienceYears,
        store.selectedLanguage,
        store.preferredSwapMode,
        store.freeDays.toList()
    ) {
        filterAndSortExploreMentors(
            candidates = store.directoryUsers.toList() + store.mentors.toList(),
            rawQuery = query,
            filter = effectiveFilter,
            currentUserId = store.currentUserId,
            blockedUserIds = store.blockedUserIds.toSet(),
            matchScoreFor = { store.computeMatchFor(it).score },
            ratingFor = { store.realRatingFor(it.id, it.rating) },
            reviewsCountFor = { mentor ->
                val loaded = store.reviewsByUserId[mentor.id]
                loaded?.size ?: mentor.reviewsCount
            }
        )
    }

    LazyColumn(
        state = store.listStateFor("explore"),
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Explore",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = SkillCircleColors.Ink,
                    letterSpacing = (-0.6).sp
                )
                GlassIconButton(
                    showBadgeDot = activeFilters.isNotEmpty(),
                    onClick = { showFilterDialog = true }
                ) {
                    FilterSlidersIcon(tint = SkillCircleColors.Ink, size = 19.dp)
                }
            }
        }

        // Pill glass search bar with lens
        item {
            GlassTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Search @username, name, or skill",
                shape = CircleShape,
                height = 50.dp,
                modifier = Modifier.padding(horizontal = 20.dp),
                leading = { SearchLensIcon(tint = SkillCircleColors.Secondary, size = 19.dp) },
                trailing = {
                    if (query.isNotEmpty()) {
                        Box(modifier = Modifier.clickable { query = "" }) {
                            CloseXIcon(tint = SkillCircleColors.Secondary, size = 18.dp)
                        }
                    }
                },
                inputTestTag = "search_query_input"
            )
        }

        // Horizontal category chips (full-bleed edge-to-edge scrolling)
        item {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(SeedData.exploreCategories, key = { _, cat -> cat }) { _, category ->
                    GlassChip(
                        label = category,
                        selected = selectedCategory == category,
                        onClick = {
                            store.exploreFilter = store.exploreFilter.copy(category = category)
                        }
                    )
                }
            }
        }

        // Quick sort chips (Best match, Highest rated, Most experienced)
        item {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    Text(
                        text = "Sort:",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SkillCircleColors.Secondary,
                        modifier = Modifier.padding(end = 2.dp)
                    )
                }
                itemsIndexed(ExploreSortOption.entries, key = { _, opt -> opt.name }) { _, option ->
                    GlassChip(
                        label = option.label,
                        selected = store.exploreFilter.sortBy == option,
                        onClick = {
                            store.exploreFilter = store.exploreFilter.copy(sortBy = option)
                        }
                    )
                }
            }
        }

        // Active filter chips (tap to remove one filter)
        if (activeFilters.isNotEmpty()) {
            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(activeFilters, key = { _, f -> f.kind.name }) { _, activeFilter ->
                        GlassChip(
                            label = "${activeFilter.label} ×",
                            selected = true,
                            onClick = {
                                val next = effectiveFilter.withoutFilter(activeFilter.kind)
                                store.exploreFilter = next
                                store.minExperienceFilter = next.minExperience
                                store.minRatingFilter = next.minRating
                            }
                        )
                    }
                }
            }
        }

        // Offline catalog notice (cached or sample read-only mode)
        if (store.backendStatus == BackendStatus.ERROR || store.catalogSource == CatalogSource.SEED_FALLBACK) {
            item {
                OfflineCatalogBanner(
                    title = if (store.isCatalogReadOnly) store.offlineCatalogTitle else "Sync paused",
                    message = if (store.isCatalogReadOnly) {
                        store.offlineCatalogMessage
                    } else {
                        store.lastBackendError ?: "Tap Retry to sync."
                    },
                    onRetry = { store.retryBackendSync() },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }

        // Caption count (honest wording — no fake "near you" claim #62)
        item {
            val subject = if (selectedCategory == "All") "skills" else selectedCategory
            Text(
                text = "${filteredMentors.size} ${if (filteredMentors.size == 1) "member teaches" else "members teach"} $subject · Sorted by ${effectiveFilter.sortBy.label.lowercase()}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = SkillCircleColors.Secondary,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        if (filteredMentors.isEmpty()) {
            val isOfflineEmpty = store.mentors.isEmpty() && store.directoryUsers.isEmpty() && store.backendStatus == BackendStatus.ERROR
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isOfflineEmpty) "You're offline" else "No matching skill partners found",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SkillCircleColors.Ink
                        )
                        if (isOfflineEmpty) {
                            Text(
                                text = "Connect to the internet and tap Retry to load mentors and courses.",
                                fontSize = 13.sp,
                                color = SkillCircleColors.Secondary
                            )
                            SecondaryButton(
                                text = "Retry",
                                height = 42.dp,
                                onClick = { store.retryBackendSync() },
                                modifier = Modifier.width(150.dp)
                            )
                        } else {
                            Text(
                                text = emptyExploreMessage(effectiveFilter, query),
                                fontSize = 13.sp,
                                color = SkillCircleColors.Secondary
                            )
                            if (activeFilters.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    activeFilters.forEach { activeFilter ->
                                        GlassChip(
                                            label = "Remove ${activeFilter.label} ×",
                                            selected = false,
                                            onClick = {
                                                val next = effectiveFilter.withoutFilter(activeFilter.kind)
                                                store.exploreFilter = next
                                                store.minExperienceFilter = next.minExperience
                                                store.minRatingFilter = next.minRating
                                            }
                                        )
                                    }
                                }
                            }
                            SecondaryButton(
                                text = "Reset filters",
                                height = 42.dp,
                                onClick = {
                                    query = ""
                                    store.minExperienceFilter = 0
                                    store.minRatingFilter = 0f
                                    store.exploreFilter = store.exploreFilter.resetFilters()
                                },
                                modifier = Modifier.width(150.dp)
                            )
                        }
                    }
                }
            }
        } else {
            itemsIndexed(filteredMentors, key = { _, mentor -> mentor.id }) { _, mentor ->
                val match = store.computeMatchFor(mentor)
                val loadedReviews = store.reviewsByUserId[mentor.id]
                val displayRating = store.realRatingFor(mentor.id, mentor.rating)
                val displayReviewsCount = loadedReviews?.size ?: mentor.reviewsCount
                ExplorePersonGlassCard(
                    mentor = mentor,
                    matchReason = match.reason,
                    matchScore = match.score,
                    displayRating = displayRating,
                    displayReviewsCount = displayReviewsCount,
                    isBookmarked = store.isMentorBookmarked(mentor.id),
                    onBookmark = { store.toggleMentorBookmark(mentor.id) },
                    onClick = { store.navigate(AppRoute.MentorProfile(mentor.id, mentor.role)) },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }

        // Free Learning Courses (full-bleed edge-to-edge scrolling)
        val visibleCourses = store.courses.filter { it.isPublished || store.isAdmin }
        if (visibleCourses.isNotEmpty() && query.isEmpty()) {
            item {
                // Read revision so progress badges update live when lessons/enrollment change.
                @Suppress("UNUSED_VARIABLE")
                val progressRev = store.courseProgressRevision
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Free learning guides",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Ink,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(visibleCourses, key = { _, course -> course.id }) { _, course ->
                            val progress = store.courseProgressFor(course)
                            GlassCard(
                                modifier = Modifier.width(244.dp),
                                cornerRadius = 22.dp,
                                contentPadding = PaddingValues(14.dp),
                                onClick = { store.selectedCourseModal = course }
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = course.category.uppercase(),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SkillCircleColors.Accent
                                        )
                                        if (!course.isPublished) {
                                            GlassTag(text = "Draft", dark = true)
                                        } else if (progress.isCompleted) {
                                            GlassTag(
                                                text = "Done",
                                                backgroundColor = SkillCircleColors.TagMintBg,
                                                textColor = SkillCircleColors.TagMintText
                                            )
                                        } else if (progress.enrolled) {
                                            GlassTag(
                                                text = "${progress.completedCount}/${progress.totalCount}",
                                                backgroundColor = SkillCircleColors.TagBlueBg,
                                                textColor = SkillCircleColors.TagBlueText
                                            )
                                        }
                                    }
                                    Text(
                                        text = course.title,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SkillCircleColors.Ink,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${course.instructor} · ${course.durationLabel} · ${formatEnrollmentCountLabel(course.enrolledCount)}",
                                        fontSize = 12.sp,
                                        color = SkillCircleColors.Secondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (progress.enrolled || progress.completedCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .clip(CircleShape)
                                                .background(SkillCircleColors.Ink.copy(alpha = 0.08f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(progress.fraction)
                                                    .height(5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (progress.isCompleted) SkillCircleColors.Success
                                                        else SkillCircleColors.Accent
                                                    )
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

        // Reading & guides (backend-managed articles, #67)
        val visibleArticles = store.articles.filter { it.isPublished || store.isAdmin }
        if (visibleArticles.isNotEmpty() && query.isEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Reading & guides",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Ink,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(visibleArticles, key = { _, article -> article.id }) { _, article ->
                            GlassCard(
                                modifier = Modifier.width(260.dp),
                                cornerRadius = 22.dp,
                                contentPadding = PaddingValues(14.dp),
                                onClick = { store.selectedArticleModal = article }
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Image(
                                        painter = painterResource(article.coverImage),
                                        contentDescription = article.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(104.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (article.isFeatured) {
                                            GlassTag(
                                                text = "Featured",
                                                backgroundColor = SkillCircleColors.TagPeachBg,
                                                textColor = SkillCircleColors.TagPeachText
                                            )
                                        }
                                        if (!article.isPublished) {
                                            GlassTag(text = "Draft", dark = true)
                                        }
                                    }
                                    Text(
                                        text = article.title,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SkillCircleColors.Ink,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = article.excerpt,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        color = SkillCircleColors.Secondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterDialog) {
        FilterMentorsDialog(
            filter = effectiveFilter,
            categories = SeedData.exploreCategories,
            languages = availableLanguages,
            onApply = { updated ->
                store.exploreFilter = updated
                store.minExperienceFilter = updated.minExperience
                store.minRatingFilter = updated.minRating
                showFilterDialog = false
            },
            onDismiss = { showFilterDialog = false }
        )
    }
}

@Composable
private fun ExplorePersonGlassCard(
    mentor: Mentor,
    matchReason: String,
    matchScore: Int,
    displayRating: Float,
    displayReviewsCount: Int,
    isBookmarked: Boolean,
    onBookmark: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassAvatar(
                initials = initialsFromName(mentor.name),
                size = 48.dp,
                toneSeed = mentor.id
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mentor.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = SkillCircleColors.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = matchReason,
                    fontSize = 13.sp,
                    color = SkillCircleColors.Secondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val secondaryParts = buildList {
                    if (mentor.effectiveUsername.isNotBlank()) add("@${mentor.effectiveUsername}")
                    else levelForMentor(mentor).takeIf { it.isNotBlank() }?.let { add(it) }
                    mentor.preferredMode.trim().takeIf { it.isNotBlank() }?.let { add(it) }
                    mentor.language.trim().takeIf { it.isNotBlank() }?.let { add(it) }
                }
                if (secondaryParts.isNotEmpty()) {
                    Text(
                        text = secondaryParts.joinToString(" · "),
                        fontSize = 12.sp,
                        color = SkillCircleColors.Faint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (displayRating > 0f) {
                        SingleStarIcon(
                            filled = true,
                            tint = SkillCircleColors.Accent,
                            size = 14.dp
                        )
                        Spacer(Modifier.width(5.dp))
                        val ratingLabel = if (displayReviewsCount > 0) {
                            "$displayRating ($displayReviewsCount)"
                        } else {
                            "$displayRating"
                        }
                        Text(
                            text = ratingLabel,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SkillCircleColors.Ink
                        )
                    } else {
                        Text(
                            text = "No reviews yet",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SkillCircleColors.Secondary
                        )
                    }
                    Text(
                        text = buildString {
                            if (matchScore > 0) append(" · $matchScore% match")
                            append(" · 1 credit / hr")
                        },
                        fontSize = 13.sp,
                        color = SkillCircleColors.Secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            GlassIconButton(
                size = 40.dp,
                onClick = onBookmark
            ) {
                BookmarkRibbonIcon(
                    filled = isBookmarked,
                    tint = if (isBookmarked) SkillCircleColors.Accent else SkillCircleColors.Ink,
                    size = 18.dp
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MentorProfileScreen(
    store: SkillCircleStore,
    mentorId: String,
    @Suppress("UNUSED_PARAMETER") searchContext: String = "",
    modifier: Modifier = Modifier
) {
    val mentor = store.getMentor(mentorId)
        ?: store.swapPartnerMentorById(mentorId)
    if (mentor == null) {
        Column(modifier = modifier.fillMaxSize()) {
            GlassTopBar(title = "Profile", onBack = { store.navigateBack() })
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Profile not found", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                    Text("This member could not be found or is no longer available.", fontSize = 14.sp, color = SkillCircleColors.Secondary)
                    SecondaryButton(text = "Go back", height = 44.dp, onClick = { store.navigateBack() }, modifier = Modifier.width(150.dp))
                }
            }
        }
        return
    }
    if (store.isUserBlocked(mentor.id)) {
        Column(modifier = modifier.fillMaxSize()) {
            GlassTopBar(title = "Profile", onBack = { store.navigateBack() })
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                GlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(22.dp)) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("You blocked ${mentor.name}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                        Text(
                            text = "Unblock this member to view their profile, swap skills, or message them.",
                            fontSize = 14.sp,
                            color = SkillCircleColors.Secondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SecondaryButton(text = "Go back", height = 42.dp, onClick = { store.navigateBack() }, modifier = Modifier.width(120.dp))
                            PrimaryButton(text = "Unblock", height = 42.dp, onClick = { store.unblockUser(mentor.id) }, modifier = Modifier.width(120.dp))
                        }
                    }
                }
            }
        }
        return
    }
    val isSelfProfile = store.isSelfProfile(mentor.id)
    val hasAcceptedSwap = store.hasAcceptedSwapWith(mentor.id)
    LaunchedEffect(mentor.id, hasAcceptedSwap, store.currentUserId) {
        store.loadReviewsFor(mentor.id)
        store.loadAvailabilityFor(mentor.id)
        if (!isSelfProfile) {
            store.loadContactFor(mentor.id, force = true)
        }
    }
    @Suppress("UNUSED_VARIABLE")
    val contactRev = store.contactRevision
    val unlockedContact = store.contactFor(mentor.id)
    val contactLoaded = store.hasLoadedContact(mentor.id)
    val contactLoading = store.isContactLoading(mentor.id)
    val contactError = store.hasContactLoadError(mentor.id)
    val isBookmarked = store.isMentorBookmarked(mentor.id)
    var showMenu by remember { mutableStateOf(false) }

    val teachesList = mentor.teachSkills.ifEmpty { (listOf(mentor.role) + mentor.categoryTags.take(2)).distinct() }
    val wantsList = mentor.wantSkills
    val profileReviews = remember(mentor.id, store.reviewsRevision) { store.reviewsFor(mentor.id) }
    val displayedRating = store.realRatingFor(mentor.id, mentor.rating)
    val swapsDone = mentor.swapsLabel.filter { it.isDigit() }.ifBlank { "0" }
    val mentorAvailabilitySlots = remember(mentor.id, store.availabilityRevision) {
        store.availabilityFor(mentor.id)
    }
    val availabilityLabel = remember(mentorAvailabilitySlots, mentor.freeDays, mentor.preferredMode) {
        formatAvailabilitySummary(
            slots = mentorAvailabilitySlots,
            fallbackFreeDays = mentor.freeDays,
            preferredMode = mentor.preferredMode
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        GlassTopBar(
            title = "",
            onBack = { store.navigateBack() },
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassIconButton(onClick = { store.toggleMentorBookmark(mentor.id) }) {
                        BookmarkRibbonIcon(
                            filled = isBookmarked,
                            tint = if (isBookmarked) SkillCircleColors.Accent else SkillCircleColors.Ink,
                            size = 18.dp
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box {
                        GlassIconButton(onClick = { showMenu = true }) {
                            MoreDotsIcon(tint = SkillCircleColors.Ink, size = 18.dp)
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Schedule a class") },
                                onClick = {
                                    showMenu = false
                                    store.navigate(AppRoute.ScheduleClass())
                                }
                            )
                            if (mentor.id != store.currentUserId) {
                                DropdownMenuItem(
                                    text = { Text("Report user issue") },
                                    onClick = {
                                        showMenu = false
                                        store.openReportDialog(mentor)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Block user") },
                                    onClick = {
                                        showMenu = false
                                        store.blockUser(mentor.id, mentor.name)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(store.scrollStateFor("mentor_profile_${mentor.id}"))
                .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header card with stats
            GlassCard(cornerRadius = 26.dp, contentPadding = PaddingValues(22.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GlassAvatar(
                        initials = initialsFromName(mentor.name),
                        size = 82.dp,
                        toneSeed = mentor.id
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = mentor.name,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Ink
                    )
                    Spacer(Modifier.height(2.dp))
                    val profileSubtitle = if (mentor.effectiveUsername.isNotBlank()) {
                        "@${mentor.effectiveUsername} · ${mentor.role}"
                    } else if (store.catalogSource == CatalogSource.SEED_FALLBACK) {
                        "${mentor.role} · Sample catalog"
                    } else {
                        "${mentor.role} · SkillCircle Member"
                    }
                    Text(
                        text = profileSubtitle,
                        fontSize = 14.sp,
                        color = SkillCircleColors.Secondary
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileStatColumn(
                            value = if (displayedRating > 0f) "$displayedRating" else "—",
                            label = "Rating",
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            Modifier
                                .width(1.dp)
                                .height(32.dp)
                                .background(SkillCircleColors.Hairline)
                        )
                        ProfileStatColumn(
                            value = "${mentor.experienceYears}y",
                            label = "Experience",
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            Modifier
                                .width(1.dp)
                                .height(32.dp)
                                .background(SkillCircleColors.Hairline)
                        )
                        ProfileStatColumn(
                            value = swapsDone,
                            label = "Swaps",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Teaches & Wants to learn tags card
            GlassCard(cornerRadius = 24.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Teaches",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.Secondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        teachesList.forEach { tag ->
                            GlassTag(text = tag, dark = true)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Wants to learn",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.Secondary
                    )
                    if (wantsList.isEmpty()) {
                        Text(
                            text = "Not specified yet",
                            fontSize = 14.sp,
                            color = SkillCircleColors.Secondary
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            wantsList.forEach { tag ->
                                GlassTag(text = tag, dark = false)
                            }
                        }
                    }
                }
            }

            // Availability & Reviews card (real data only #36, #57, #60)
            GlassCard(cornerRadius = 24.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Availability",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.Secondary
                    )
                    Text(
                        text = availabilityLabel,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SkillCircleColors.Ink
                    )
                    if (mentorAvailabilitySlots.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            mentorAvailabilitySlots.forEach { slot ->
                                GlassTag(text = slot.formatLabel(), dark = false)
                            }
                        }
                    }
                }
            }

            GlassCard(cornerRadius = 24.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Contact details",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.Secondary
                    )
                    when {
                        isSelfProfile -> {
                            Text(
                                text = "Visibility: ${store.contactVisibility.label}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SkillCircleColors.Ink
                            )
                            Text(
                                text = store.contactVisibility.description,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = SkillCircleColors.Secondary
                            )
                            TextButton(
                                onClick = { store.navigate(AppRoute.Settings) },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(
                                    text = "Manage in Account settings",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SkillCircleColors.Accent
                                )
                            }
                        }
                        store.currentUserId == null || !store.isLoggedIn -> {
                            Text(
                                text = "Sign in and accept a swap to view phone and email.",
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = SkillCircleColors.Secondary
                            )
                        }
                        contactLoading && !contactLoaded -> {
                            Text(
                                text = "Checking contact visibility...",
                                fontSize = 13.sp,
                                color = SkillCircleColors.Secondary
                            )
                        }
                        contactError -> {
                            Text(
                                text = "Could not load contact details right now.",
                                fontSize = 13.sp,
                                color = SkillCircleColors.Secondary
                            )
                        }
                        unlockedContact != null -> {
                            val phone = unlockedContact.phone.trim()
                            val email = unlockedContact.email.trim()
                            if (phone.isEmpty() && email.isEmpty()) {
                                Text(
                                    text = "No phone or email added yet.",
                                    fontSize = 13.sp,
                                    color = SkillCircleColors.Secondary
                                )
                            } else {
                                if (phone.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Phone", fontSize = 13.sp, color = SkillCircleColors.Secondary)
                                        Text(
                                            text = phone,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SkillCircleColors.Ink
                                        )
                                    }
                                }
                                if (email.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Email", fontSize = 13.sp, color = SkillCircleColors.Secondary)
                                        Text(
                                            text = email,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SkillCircleColors.Ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        else -> {
                            Text(
                                text = if (hasAcceptedSwap) {
                                    "This member has chosen to keep their phone and email hidden."
                                } else {
                                    "Phone and email are visible only after a swap is accepted, or if this member enables sharing in Account settings."
                                },
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = SkillCircleColors.Secondary
                            )
                        }
                    }
                }
            }

            GlassCard(cornerRadius = 24.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Reviews",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = SkillCircleColors.Ink
                        )
                        Text(
                            text = formatReviewCountLabel(profileReviews.size),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = SkillCircleColors.Secondary
                        )
                    }
                    if (profileReviews.isEmpty()) {
                        Text(
                            text = "No reviews yet. Complete a session with ${mentor.name.substringBefore(" ")} to leave the first review.",
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = SkillCircleColors.Secondary
                        )
                    } else {
                        profileReviews.take(5).forEach { rev ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    GlassAvatar(
                                        initials = initialsFromName(rev.reviewerName),
                                        size = 34.dp,
                                        toneSeed = rev.reviewerId
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = rev.reviewerName,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SkillCircleColors.Ink
                                        )
                                        StarRatingRow(rating = rev.stars.toFloat(), starSize = 13.dp)
                                    }
                                }
                                if (rev.tags.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        rev.tags.forEach { tag ->
                                            GlassTag(text = tag, dark = false)
                                        }
                                    }
                                }
                                if (rev.reviewText.isNotBlank()) {
                                    Text(
                                        text = rev.reviewText,
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp,
                                        color = SkillCircleColors.Secondary
                                    )
                                }
                            }
                        }
                    }
                    if (mentor.achievements.isNotEmpty()) {
                        Text(
                            text = mentor.achievements.joinToString(" · "),
                            fontSize = 13.sp,
                            color = SkillCircleColors.Faint
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }

        // Bottom fixed buttons: Message + Request swap
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isSelfProfile) {
                PrimaryButton(
                    text = "This is your profile",
                    height = 52.dp,
                    enabled = false,
                    onClick = {},
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                SecondaryButton(
                    text = "Message",
                    height = 52.dp,
                    leading = { ChatBubbleOutlineIcon(tint = SkillCircleColors.Ink, size = 18.dp) },
                    onClick = { store.openChatWithMentor(mentor) },
                    modifier = Modifier.weight(1f)
                )
                PrimaryButton(
                    text = "Request swap",
                    height = 52.dp,
                    leading = { SwapArrowsIcon(tint = Color.White, size = 18.dp) },
                    onClick = { store.navigate(AppRoute.RequestSwap(mentor.id)) },
                    modifier = Modifier.weight(1.25f)
                )
            }
        }
    }
}

@Composable
private fun ProfileStatColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = SkillCircleColors.Ink
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = SkillCircleColors.Secondary
        )
    }
}

@Composable
fun RequestSwapScreen(
    store: SkillCircleStore,
    mentorId: String,
    modifier: Modifier = Modifier
) {
    val mentor = store.getMentor(mentorId)
        ?: store.swapPartnerMentorById(mentorId)
    if (mentor == null) {
        Column(modifier = modifier.fillMaxSize()) {
            GlassTopBar(title = "Request a swap", onBack = { store.navigateBack() })
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Member not found", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                    Text("Cannot create a swap request without a valid member profile.", fontSize = 14.sp, color = SkillCircleColors.Secondary)
                    SecondaryButton(text = "Go back", height = 44.dp, onClick = { store.navigateBack() }, modifier = Modifier.width(150.dp))
                }
            }
        }
        return
    }
    if (store.isUserBlocked(mentor.id)) {
        Column(modifier = modifier.fillMaxSize()) {
            GlassTopBar(title = "Request a swap", onBack = { store.navigateBack() })
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                GlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(22.dp)) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("You blocked ${mentor.name}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                        Text(
                            text = "Unblock this member to view their profile, swap skills, or message them.",
                            fontSize = 14.sp,
                            color = SkillCircleColors.Secondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SecondaryButton(text = "Go back", height = 42.dp, onClick = { store.navigateBack() }, modifier = Modifier.width(120.dp))
                            PrimaryButton(text = "Unblock", height = 42.dp, onClick = { store.unblockUser(mentor.id) }, modifier = Modifier.width(120.dp))
                        }
                    }
                }
            }
        }
        return
    }
    LaunchedEffect(mentor.id) {
        store.loadAvailabilityFor(mentor.id)
        store.loadBookedSlotsFor(mentor.id)
    }
    val learnOptions = remember(mentor.id) {
        (listOf(mentor.role) + mentor.categoryTags).distinct()
    }
    val teachOptions = remember(store.userProfile.skillOwned, store.userSkillsRevision) {
        store.parsedTeachSkills().map { it.name }.ifEmpty {
            listOf(store.userProfile.occupation.ifBlank { "General Mentoring" })
        }
    }
    val timezoneLabel = remember { currentTimezoneLabel() }
    val today = remember { currentLocalDate() }
    val nowMinutes = remember { currentTimeMinutesOfDay() }
    val recipientSlots = remember(mentor.id, store.availabilityRevision) {
        store.availabilityFor(mentor.id)
    }
    val recipientBookedSlots = remember(mentor.id, store.bookedSlotsRevision) {
        store.bookedSlotsFor(mentor.id)
    }
    val proposedSlots = remember(
        mentor.id,
        recipientSlots,
        mentor.freeDays,
        recipientBookedSlots,
        store.scheduledClasses.size,
        store.swaps.size,
        today,
        nowMinutes
    ) {
        generateProposedSwapSlots(
            today = today,
            nowMinutesOfDay = nowMinutes,
            recipientSlots = recipientSlots,
            recipientFreeDays = mentor.freeDays,
            bookedSlots = recipientBookedSlots,
            slotEpochMsProvider = { d, h, m -> localDateTimeToEpochMillis(d, h, m) },
            daysAhead = 14,
            maxSlots = 12
        ).map { slot ->
            val conflict = findBookedSwapConflict(
                date = slot.date,
                hour24 = slot.hour24,
                minute = slot.minute,
                slotEpochMs = localDateTimeToEpochMillis(slot.date, slot.hour24, slot.minute),
                myClasses = store.scheduledClasses,
                mySwaps = store.swaps,
                recipientBookedSlots = recipientBookedSlots
            )
            slot.copy(isBooked = slot.isBooked || conflict != null)
        }
    }
    val initialSlot = remember(mentor.id, mentor.freeDays, today) {
        defaultFutureSwapDateTime(today, mentor.freeDays)
    }

    var learnIdx by remember { mutableStateOf(0) }
    var teachIdx by remember { mutableStateOf(0) }
    var userPickedCustomTime by remember(mentor.id) { mutableStateOf(false) }
    var selectedDate by remember(mentor.id) { mutableStateOf(initialSlot.first) }
    var selectedHour24 by remember(mentor.id) { mutableStateOf(initialSlot.second) }
    var selectedMinute by remember(mentor.id) { mutableStateOf(initialSlot.third) }
    LaunchedEffect(proposedSlots, userPickedCustomTime) {
        if (!userPickedCustomTime) {
            val firstOpen = proposedSlots.firstOrNull { !it.isBooked }
            if (firstOpen != null) {
                selectedDate = firstOpen.date
                selectedHour24 = firstOpen.hour24
                selectedMinute = firstOpen.minute
            }
        }
    }
    var showDateTimePicker by remember { mutableStateOf(false) }
    var mode by remember(mentor.id, mentor.preferredMode, store.preferredSwapMode) {
        mutableStateOf(
            when {
                mentor.preferredMode == "In person" -> "In person"
                mentor.preferredMode == "Online" -> "Online"
                store.preferredSwapMode == "In person" -> "In person"
                else -> "Online"
            }
        )
    }
    var message by remember {
        mutableStateOf(
            "Hi ${mentor.name.substringBefore(" ")}, I can help you with ${teachOptions.first()} in return."
        )
    }
    val proposedTimeLabel = formatLocalSlotLabel(selectedDate, selectedHour24, selectedMinute, timezoneLabel)
    val proposedStartEpochMs = localDateTimeToEpochMillis(selectedDate, selectedHour24, selectedMinute)
    val bookingConflictError = findBookedSwapConflict(
        date = selectedDate,
        hour24 = selectedHour24,
        minute = selectedMinute,
        slotEpochMs = proposedStartEpochMs,
        myClasses = store.scheduledClasses,
        mySwaps = store.swaps,
        recipientBookedSlots = recipientBookedSlots
    )
    val timeValidationError = validateFutureDateTime(
        date = selectedDate,
        hour24 = selectedHour24,
        minute = selectedMinute,
        today = currentLocalDate(),
        nowMinutesOfDay = currentTimeMinutesOfDay()
    ) ?: if (proposedStartEpochMs <= currentEpochMillis()) {
        "Proposed time must be in the future."
    } else {
        bookingConflictError
    }
    val mentorAvailabilityHint = remember(recipientSlots, mentor.freeDays, mentor.preferredMode) {
        formatAvailabilitySummary(
            slots = recipientSlots,
            fallbackFreeDays = mentor.freeDays,
            preferredMode = mentor.preferredMode
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        GlassTopBar(
            title = "Request a swap",
            onBack = { store.navigateBack() }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(store.scrollStateFor("request_swap_${mentor.id}"))
                .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Mentor summary card
            GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassAvatar(
                        initials = initialsFromName(mentor.name),
                        size = 50.dp,
                        toneSeed = mentor.id
                    )
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = mentor.name,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = SkillCircleColors.Ink
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = mentor.role,
                            fontSize = 14.sp,
                            color = SkillCircleColors.Secondary
                        )
                    }
                }
            }

            // Form card: You learn / You teach / Proposed time / Mode
            GlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(18.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { learnIdx = (learnIdx + 1) % learnOptions.size }
                    ) {
                        Text("You learn", fontSize = 13.sp, color = SkillCircleColors.Secondary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = learnOptions[learnIdx],
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = SkillCircleColors.Ink
                        )
                    }

                    HorizontalDivider(color = SkillCircleColors.Hairline)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { teachIdx = (teachIdx + 1) % teachOptions.size }
                    ) {
                        Text("You teach", fontSize = 13.sp, color = SkillCircleColors.Secondary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = teachOptions[teachIdx],
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = SkillCircleColors.Ink
                        )
                    }

                    HorizontalDivider(color = SkillCircleColors.Hairline)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDateTimePicker = true },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Proposed time", fontSize = 13.sp, color = SkillCircleColors.Secondary)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = proposedTimeLabel,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (timeValidationError == null) SkillCircleColors.Ink else SkillCircleColors.Accent
                            )
                            if (timeValidationError != null) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = timeValidationError,
                                    fontSize = 12.sp,
                                    color = SkillCircleColors.Accent
                                )
                            } else {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Available: $mentorAvailabilityHint · Tap to customize",
                                    fontSize = 12.sp,
                                    color = SkillCircleColors.Secondary
                                )
                            }
                        }
                        CalendarIcon(tint = SkillCircleColors.Secondary, size = 20.dp)
                    }

                    if (proposedSlots.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Suggested slots from availability",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = SkillCircleColors.Secondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                proposedSlots.forEach { slot ->
                                    val isSelected = selectedDate == slot.date &&
                                        selectedHour24 == slot.hour24 &&
                                        selectedMinute == slot.minute
                                    GlassChip(
                                        label = if (slot.isBooked) "${slot.formatChipLabel()} · Booked" else slot.formatChipLabel(),
                                        selected = isSelected && !slot.isBooked,
                                        onClick = {
                                            if (slot.isBooked) {
                                                store.showToast("That time slot is already booked. Please choose a different time.")
                                            } else {
                                                userPickedCustomTime = true
                                                selectedDate = slot.date
                                                selectedHour24 = slot.hour24
                                                selectedMinute = slot.minute
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("Online", "In person").forEach { option ->
                            GlassChip(
                                label = option,
                                selected = mode == option,
                                onClick = { mode = option }
                            )
                        }
                    }
                }
            }

            // Message box
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Message",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.Secondary
                    )
                    Text(
                        text = "${message.length}/$MAX_SWAP_NOTE_LENGTH",
                        fontSize = 11.sp,
                        color = SkillCircleColors.Faint
                    )
                }
                GlassTextField(
                    value = message,
                    onValueChange = { if (it.length <= MAX_SWAP_NOTE_LENGTH) message = it },
                    placeholder = "Introduce yourself and your schedule...",
                    singleLine = false,
                    height = 100.dp,
                    shape = RoundedCornerShape(22.dp),
                    inputTestTag = "swap_message_input"
                )
            }

            // Cost info box (Time credits only)
            GlassCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SkillCircleLogoMark(size = 26.dp)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "Cost: 1 credit for 1 hour",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SkillCircleColors.Ink
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (store.timeCredits == 0) {
                                "Credits exhausted · Refills Sunday in ${store.weeklyRollout.countdownLabel}"
                            } else {
                                "Your balance after: ${maxOf(0, store.timeCredits - 1)} credits"
                            },
                            fontSize = 13.sp,
                            color = if (store.timeCredits == 0) SkillCircleColors.Accent else SkillCircleColors.Secondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }

        val swapGuard = store.swapRequestGuardFor(mentor.id)
        val swapBlockReason = swapRequestGuardMessage(swapGuard, store.weeklyRollout.countdownLabel)
        val canSendSwap = swapGuard == SwapRequestGuard.ALLOW && timeValidationError == null
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val shownBlockReason = when {
                !swapBlockReason.isNullOrBlank() && swapGuard != SwapRequestGuard.INSUFFICIENT_CREDITS -> swapBlockReason
                timeValidationError != null -> timeValidationError
                else -> null
            }
            if (!shownBlockReason.isNullOrBlank()) {
                Text(
                    text = shownBlockReason,
                    fontSize = 13.sp,
                    color = SkillCircleColors.Accent,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            PrimaryButton(
                text = when {
                    swapGuard == SwapRequestGuard.SELF_REQUEST -> "Cannot swap with yourself"
                    swapGuard == SwapRequestGuard.ALREADY_PENDING -> "Request pending"
                    swapGuard == SwapRequestGuard.INCOMING_PENDING -> "Respond in Received"
                    swapGuard == SwapRequestGuard.ALREADY_ACCEPTED -> "Already accepted"
                    swapGuard == SwapRequestGuard.INSUFFICIENT_CREDITS -> "No time credits left"
                    swapGuard == SwapRequestGuard.IN_FLIGHT -> "Sending request..."
                    bookingConflictError != null -> "Slot already booked"
                    timeValidationError != null -> "Choose a future time"
                    else -> "Send request"
                },
                enabled = canSendSwap,
                leading = { SendPlaneIcon(tint = Color.White, size = 18.dp) },
                modifier = Modifier.fillMaxWidth().testTag("swap_send_button"),
                onClick = {
                    val freshNowMs = currentEpochMillis()
                    val freshEpochMs = localDateTimeToEpochMillis(selectedDate, selectedHour24, selectedMinute)
                    if (freshEpochMs <= freshNowMs) {
                        store.showToast("Proposed time must be in the future.")
                        showDateTimePicker = true
                        return@PrimaryButton
                    }
                    store.sendSwapProposal(
                        mentorId = mentor.id,
                        learnSkill = learnOptions[learnIdx],
                        teachSkill = teachOptions[teachIdx],
                        proposedTime = formatLocalSlotLabel(selectedDate, selectedHour24, selectedMinute, timezoneLabel),
                        mode = mode,
                        message = message,
                        proposedStartAt = formatEpochMillisAsIsoUtc(freshEpochMs),
                        proposedDate = selectedDate,
                        proposedHour24 = selectedHour24,
                        proposedMinute = selectedMinute
                    )
                }
            )
        }
    }

    if (showDateTimePicker) {
        SkillCircleDateTimePickerDialog(
            initialDate = selectedDate,
            initialHour24 = selectedHour24,
            initialMinute = selectedMinute,
            title = "Proposed swap time",
            timezoneLabel = timezoneLabel,
            onConfirm = { date, hour24, minute ->
                userPickedCustomTime = true
                selectedDate = date
                selectedHour24 = hour24
                selectedMinute = minute
                showDateTimePicker = false
            },
            onDismiss = { showDateTimePicker = false }
        )
    }
}

@Composable
fun CourseDetailDialog(
    course: Course,
    progress: CourseProgressSummary,
    isBookmarked: Boolean,
    isSignedIn: Boolean,
    isReadOnlyOffline: Boolean,
    onBookmark: () -> Unit,
    onToggleEnroll: () -> Unit,
    onToggleLesson: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SkillCircleColors.Base,
        shape = RoundedCornerShape(26.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = course.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = SkillCircleColors.Ink,
                    modifier = Modifier.weight(1f)
                )
                GlassIconButton(size = 36.dp, onClick = onBookmark) {
                    BookmarkRibbonIcon(
                        filled = isBookmarked,
                        tint = if (isBookmarked) SkillCircleColors.Accent else SkillCircleColors.Ink,
                        size = 17.dp
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(course.thumbnail),
                    contentDescription = course.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, Color.White, RoundedCornerShape(16.dp))
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassTag(text = course.category)
                    if (!course.isPublished) {
                        GlassTag(text = "Draft", dark = true)
                    }
                    if (progress.isCompleted) {
                        GlassTag(
                            text = "Completed",
                            backgroundColor = SkillCircleColors.TagMintBg,
                            textColor = SkillCircleColors.TagMintText
                        )
                    }
                }
                Text(
                    text = "${course.instructor} · ${course.durationLabel} · ${formatEnrollmentCountLabel(course.enrolledCount)}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SkillCircleColors.Secondary
                )
                Text(
                    text = course.summary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = SkillCircleColors.Ink
                )
                // Progress summary bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SkillCircleColors.White.copy(alpha = 0.65f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Your progress",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SkillCircleColors.Ink
                        )
                        Text(
                            text = progress.statusLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (progress.isCompleted) SkillCircleColors.Success else SkillCircleColors.Secondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(SkillCircleColors.Ink.copy(alpha = 0.1f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.fraction)
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (progress.isCompleted) SkillCircleColors.Success
                                    else SkillCircleColors.Accent
                                )
                        )
                    }
                }
                if (isReadOnlyOffline) {
                    Text(
                        text = "Offline read-only mode. Reconnect to enroll or save lesson progress.",
                        fontSize = 12.sp,
                        color = SkillCircleColors.Accent
                    )
                } else if (!isSignedIn) {
                    Text(
                        text = "Sign in to enroll and track completed lessons across devices.",
                        fontSize = 12.sp,
                        color = SkillCircleColors.Secondary
                    )
                }
                Text(
                    text = "Lessons (tap to mark complete)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SkillCircleColors.Ink
                )
                course.lessons.forEachIndexed { idx, lesson ->
                    val done = idx in progress.completedIndices
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (done) SkillCircleColors.TagMintBg.copy(alpha = 0.8f)
                                else SkillCircleColors.White.copy(alpha = 0.55f)
                            )
                            .clickable(enabled = !isReadOnlyOffline) { onToggleLesson(idx) }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (done) SkillCircleColors.Success else Color.Transparent)
                                .border(
                                    width = 1.5.dp,
                                    color = if (done) SkillCircleColors.Success else SkillCircleColors.Faint,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
                                CheckIcon(tint = Color.White, size = 13.dp)
                            }
                        }
                        Text(
                            text = lesson,
                            fontSize = 13.sp,
                            fontWeight = if (done) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (done) SkillCircleColors.TagMintText else SkillCircleColors.Ink,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (!progress.enrolled && !isReadOnlyOffline) {
                PrimaryButton(
                    text = if (isSignedIn) "Enroll" else "Close",
                    height = 42.dp,
                    fontSize = 14,
                    onClick = { if (isSignedIn) onToggleEnroll() else onDismiss() },
                    modifier = Modifier.width(120.dp)
                )
            } else {
                PrimaryButton(
                    text = "Done",
                    height = 42.dp,
                    fontSize = 14,
                    onClick = onDismiss,
                    modifier = Modifier.width(104.dp)
                )
            }
        },
        dismissButton = {
            if (progress.enrolled && !isReadOnlyOffline) {
                TextButton(onClick = onToggleEnroll) {
                    Text("Unenroll", color = SkillCircleColors.Secondary)
                }
            } else if (!progress.enrolled && isSignedIn && !isReadOnlyOffline) {
                TextButton(onClick = onDismiss) {
                    Text("Close", color = SkillCircleColors.Secondary)
                }
            }
        }
    )
}

@Composable
fun ArticleDetailDialog(
    article: ExploreArticle,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SkillCircleColors.Base,
        shape = RoundedCornerShape(26.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = article.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = SkillCircleColors.Ink
                )
                if (!article.isPublished) {
                    GlassTag(text = "Draft", dark = true)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(article.coverImage),
                    contentDescription = article.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
                article.authorName?.let {
                    Text(
                        text = "By $it",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SkillCircleColors.Accent
                    )
                }
                Text(
                    text = article.fullBody,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = SkillCircleColors.Secondary
                )
            }
        },
        confirmButton = {
            PrimaryButton(
                text = "Close",
                height = 42.dp,
                fontSize = 14,
                onClick = onDismiss,
                modifier = Modifier.width(110.dp)
            )
        }
    )
}
