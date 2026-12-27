package com.skillcircle.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skillcircle.backend.BackendStatus
import com.skillcircle.data.SeedData
import com.skillcircle.model.AppRoute
import com.skillcircle.model.CatalogSource
import com.skillcircle.model.CommunityComment
import com.skillcircle.model.CommunityGroup
import com.skillcircle.model.CommunityMemberItem
import com.skillcircle.model.CommunityPost
import com.skillcircle.model.CommunityPreview
import com.skillcircle.model.MAX_COMMENT_LENGTH
import com.skillcircle.model.MAX_COMMUNITY_NAME_LENGTH
import com.skillcircle.model.MAX_POST_LENGTH
import com.skillcircle.model.MAX_SWAP_NOTE_LENGTH
import com.skillcircle.model.MAX_WORKSHOP_LOCATION_LENGTH
import com.skillcircle.model.MAX_WORKSHOP_TITLE_LENGTH
import com.skillcircle.model.SwapEntry
import com.skillcircle.model.SwapStatus
import com.skillcircle.model.SwapTab
import com.skillcircle.model.WorkshopAction
import com.skillcircle.model.WorkshopAttendeeItem
import com.skillcircle.model.WorkshopItem
import com.skillcircle.model.WorkshopJoinGuard
import com.skillcircle.model.canAcceptOrDeclineSwap
import com.skillcircle.model.canCounterProposeSwap
import com.skillcircle.model.canDeleteCommunityContent
import com.skillcircle.model.canPostInCommunity
import com.skillcircle.model.defaultFutureSwapDateTime
import com.skillcircle.model.evaluateWorkshopJoinGuard
import com.skillcircle.model.extractSwapMessage
import com.skillcircle.model.formatEpochMillisAsIsoUtc
import com.skillcircle.model.formatLocalSlotLabel
import com.skillcircle.model.formatMemberCountSummary
import com.skillcircle.model.formatNotificationTimestamp
import com.skillcircle.model.formatSwapExpiryLabel
import com.skillcircle.model.formatWorkshopCostLabel
import com.skillcircle.model.linkableWorkshopsForCommunity
import com.skillcircle.model.resolveEffectiveSwapStatus
import com.skillcircle.model.resolveSwapDisplayTime
import com.skillcircle.model.resolveWorkshopAction
import com.skillcircle.model.validateCommunityName
import com.skillcircle.model.validateFutureDateTime
import com.skillcircle.model.workshopsForCommunity
import com.skillcircle.platform.PlatformBackHandler
import com.skillcircle.platform.currentEpochMillis
import com.skillcircle.platform.currentLocalDate
import com.skillcircle.platform.currentTimeMinutesOfDay
import com.skillcircle.platform.currentTimezoneLabel
import com.skillcircle.platform.epochMillisToLocalDateTime
import com.skillcircle.platform.localDateTimeToEpochMillis
import com.skillcircle.state.SkillCircleStore
import com.skillcircle.theme.SkillCircleColors
import com.skillcircle.ui.components.GlassAvatar
import com.skillcircle.ui.components.GlassCard
import com.skillcircle.ui.components.GlassChip
import com.skillcircle.ui.components.GlassIconButton
import com.skillcircle.ui.components.GlassSegmentedControl
import com.skillcircle.ui.components.GlassTag
import com.skillcircle.ui.components.GlassTextField
import com.skillcircle.ui.components.PrimaryButton
import com.skillcircle.ui.components.SecondaryButton
import com.skillcircle.ui.components.SkillCircleDateTimePickerDialog
import com.skillcircle.ui.components.initialsFromName
import com.skillcircle.ui.icons.CalendarIcon
import com.skillcircle.ui.icons.ChatBubbleOutlineIcon
import com.skillcircle.ui.icons.CheckIcon
import com.skillcircle.ui.icons.ChevronBackIcon
import com.skillcircle.ui.icons.ChevronRightIcon
import com.skillcircle.ui.icons.LockIcon
import com.skillcircle.ui.icons.MapPinIcon
import com.skillcircle.ui.icons.PlusIcon
import com.skillcircle.ui.icons.UsersGroupIcon
import org.jetbrains.compose.resources.painterResource

@Composable
fun CommunityScreen(
    store: SkillCircleStore,
    initialCategory: String = "",
    modifier: Modifier = Modifier
) {
    var segmentIdx by remember { mutableStateOf(if (initialCategory.isNotBlank()) 1 else 0) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showCreateWorkshopDialog by remember { mutableStateOf(false) }
    var attendeesTarget by remember { mutableStateOf<WorkshopItem?>(null) }

    LazyColumn(
        state = store.listStateFor("community"),
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row: "Community" + circular "+" button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Community",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = SkillCircleColors.Ink,
                    letterSpacing = (-0.6).sp
                )
                GlassIconButton(
                    onClick = {
                        if (segmentIdx == 0) showCreateWorkshopDialog = true
                        else showCreateDialog = true
                    }
                ) {
                    PlusIcon(tint = SkillCircleColors.Ink, size = 19.dp)
                }
            }
        }

        // Segmented Control: Workshops / Groups
        item {
            GlassSegmentedControl(
                options = listOf("Workshops", "Groups"),
                selectedIndex = segmentIdx,
                onSelect = { segmentIdx = it }
            )
        }

        if (store.backendStatus == BackendStatus.ERROR || store.catalogSource == CatalogSource.SEED_FALLBACK) {
            item {
                OfflineCatalogBanner(
                    title = if (store.isCatalogReadOnly) store.offlineCatalogTitle else "Sync paused",
                    message = if (store.isCatalogReadOnly) {
                        store.offlineCatalogMessage
                    } else {
                        store.lastBackendError ?: "Tap Retry to sync."
                    },
                    onRetry = { store.retryBackendSync() }
                )
            }
        }

        if (segmentIdx == 0) {
            if (store.workshops.isEmpty()) {
                item {
                    GlassCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "No workshops yet",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SkillCircleColors.Ink
                            )
                            Text(
                                text = "Host a peer workshop to share skills with the community.",
                                fontSize = 13.sp,
                                color = SkillCircleColors.Secondary
                            )
                            PrimaryButton(
                                text = "Create workshop",
                                height = 42.dp,
                                onClick = { showCreateWorkshopDialog = true },
                                modifier = Modifier.width(180.dp)
                            )
                        }
                    }
                }
            } else {
                items(store.workshops, key = { it.id }) { workshop ->
                    val linkedGroup = workshop.communityId?.let { cid ->
                        store.communities.firstOrNull { it.id == cid }
                    }
                    WorkshopGlassCard(
                        workshop = workshop,
                        availableCredits = store.timeCredits,
                        currentUserId = store.currentUserId,
                        linkedCommunityName = linkedGroup?.name,
                        onOpenCommunity = linkedGroup?.let { grp ->
                            { store.navigate(AppRoute.CommunityDetail(grp.id)) }
                        },
                        onViewAttendees = {
                            attendeesTarget = workshop
                            store.loadWorkshopAttendees(workshop.id)
                        },
                        onToggleJoin = { store.toggleJoinWorkshop(workshop.id) }
                    )
                }
            }
        } else if (store.communities.isEmpty() && store.backendStatus == BackendStatus.ERROR) {
            item {
                GlassCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "You're offline",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SkillCircleColors.Ink
                        )
                        Text(
                            text = "Connect to the internet and tap Retry to load communities.",
                            fontSize = 13.sp,
                            color = SkillCircleColors.Secondary
                        )
                        SecondaryButton(
                            text = "Retry",
                            height = 42.dp,
                            onClick = { store.retryBackendSync() },
                            modifier = Modifier.width(150.dp)
                        )
                    }
                }
            }
        } else {
            items(store.communities, key = { it.id }) { group ->
                CommunityGroupGlassCard(
                    group = group,
                    onOpenDetail = { store.navigate(AppRoute.CommunityDetail(group.id)) },
                    onToggleJoin = { store.toggleJoinCommunity(group.id) }
                )
            }
        }
    }

    if (showCreateDialog) {
        CreateCommunityGlassDialog(
            existingNames = store.communities.map { it.name },
            onCreate = { name, category ->
                if (store.createCommunity(name, category)) {
                    segmentIdx = 1
                    showCreateDialog = false
                }
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    if (showCreateWorkshopDialog) {
        CreateGroupWorkshopDialog(
            groupName = null,
            onCreate = { title, dateTimeLabel, location, totalSeats, creditCost ->
                store.createWorkshop(
                    title = title,
                    dateTimeLabel = dateTimeLabel,
                    location = location,
                    totalSeats = totalSeats,
                    creditCost = creditCost,
                    communityId = null,
                    onCreated = {
                        segmentIdx = 0
                        showCreateWorkshopDialog = false
                    }
                )
            },
            onDismiss = { showCreateWorkshopDialog = false }
        )
    }

    attendeesTarget?.let { targetWs ->
        val latestWs = store.workshops.firstOrNull { it.id == targetWs.id } ?: targetWs
        WorkshopAttendeesDialog(
            workshop = latestWs,
            attendees = store.workshopAttendees.toList(),
            isLoading = store.isLoadingWorkshopAttendees,
            errorMessage = store.workshopAttendeesError,
            onRetry = { store.loadWorkshopAttendees(latestWs.id) },
            onDismiss = {
                attendeesTarget = null
                store.clearWorkshopAttendees()
            }
        )
    }
}

@Composable
private fun WorkshopGlassCard(
    workshop: WorkshopItem,
    availableCredits: Int,
    onToggleJoin: () -> Unit,
    currentUserId: String? = null,
    linkedCommunityName: String? = null,
    onOpenCommunity: (() -> Unit)? = null,
    onUnlinkCommunity: (() -> Unit)? = null,
    onViewAttendees: (() -> Unit)? = null
) {
    val isHost = !currentUserId.isNullOrBlank() && workshop.hostId == currentUserId
    val action = resolveWorkshopAction(workshop, availableCredits, currentUserId)
    val boxColor = when (workshop.toneIndex % 3) {
        0 -> SkillCircleColors.TagPeachBg
        1 -> SkillCircleColors.TagBlueBg
        else -> SkillCircleColors.TagMintBg
    }
    val progress = (workshop.filledSeats.toFloat() / workshop.totalSeats.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)

    GlassCard(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(18.dp),
        onClick = {
            if (isHost && onViewAttendees != null) onViewAttendees()
            else onToggleJoin()
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(boxColor)
                        .border(0.8.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    UsersGroupIcon(tint = SkillCircleColors.Ink, size = 23.dp)
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = workshop.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${workshop.host} · ${formatWorkshopCostLabel(workshop.creditCost)}",
                        fontSize = 13.sp,
                        color = SkillCircleColors.Secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isHost) {
                    Spacer(Modifier.width(8.dp))
                    GlassTag(
                        text = "Hosting",
                        backgroundColor = SkillCircleColors.TagPeachBg,
                        textColor = SkillCircleColors.TagPeachText
                    )
                } else if (!linkedCommunityName.isNullOrBlank()) {
                    Spacer(Modifier.width(8.dp))
                    GlassTag(
                        text = linkedCommunityName,
                        backgroundColor = SkillCircleColors.TagBlueBg,
                        textColor = SkillCircleColors.TagBlueText,
                        modifier = Modifier.then(
                            if (onOpenCommunity != null) Modifier.clickable(onClick = onOpenCommunity)
                            else Modifier
                        )
                    )
                }
            }

            if (onUnlinkCommunity != null || (isHost && !linkedCommunityName.isNullOrBlank())) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!linkedCommunityName.isNullOrBlank()) {
                        GlassTag(
                            text = linkedCommunityName,
                            backgroundColor = SkillCircleColors.TagBlueBg,
                            textColor = SkillCircleColors.TagBlueText,
                            modifier = Modifier.then(
                                if (onOpenCommunity != null) Modifier.clickable(onClick = onOpenCommunity)
                                else Modifier
                            )
                        )
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    if (onUnlinkCommunity != null) {
                        Text(
                            text = "Unlink from group",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = SkillCircleColors.Secondary,
                            modifier = Modifier.clickable(onClick = onUnlinkCommunity)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CalendarIcon(tint = SkillCircleColors.Secondary, size = 15.dp)
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = workshop.dateTime,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = SkillCircleColors.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MapPinIcon(tint = SkillCircleColors.Secondary, size = 15.dp)
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = workshop.location,
                            fontSize = 13.sp,
                            color = SkillCircleColors.Secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (workshop.waitlistCount > 0) {
                            "${workshop.filledSeats} of ${workshop.totalSeats} seats · ${workshop.waitlistCount} waitlisted"
                        } else {
                            "${workshop.filledSeats} of ${workshop.totalSeats} seats"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.Secondary
                    )
                    Spacer(Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .width(114.dp)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.72f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress)
                                .clip(CircleShape)
                                .background(SkillCircleColors.Ink)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    val buttonText = when (action) {
                        WorkshopAction.HOST_MANAGE -> "Attendees"
                        WorkshopAction.LEAVE -> "Joined"
                        WorkshopAction.LEAVE_WAITLIST -> "Waitlisted"
                        WorkshopAction.JOIN_WAITLIST -> "Join waitlist"
                        WorkshopAction.INSUFFICIENT_CREDITS -> if (workshop.waitlisted) "Claim seat" else "Join"
                        WorkshopAction.JOIN -> if (workshop.waitlisted) "Claim seat" else "Join"
                    }
                    val buttonColor = when (action) {
                        WorkshopAction.HOST_MANAGE -> SkillCircleColors.Ink
                        WorkshopAction.LEAVE -> SkillCircleColors.Success
                        WorkshopAction.JOIN_WAITLIST -> SkillCircleColors.Accent
                        WorkshopAction.LEAVE_WAITLIST, WorkshopAction.INSUFFICIENT_CREDITS -> SkillCircleColors.Secondary
                        WorkshopAction.JOIN -> SkillCircleColors.Ink
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(buttonColor)
                            .clickable {
                                if (action == WorkshopAction.HOST_MANAGE && onViewAttendees != null) {
                                    onViewAttendees()
                                } else {
                                    onToggleJoin()
                                }
                            }
                            .padding(horizontal = 20.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = buttonText,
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

@Composable
private fun CommunityGroupGlassCard(
    group: CommunityGroup,
    onOpenDetail: () -> Unit,
    onToggleJoin: () -> Unit
) {
    GlassCard(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(18.dp),
        onClick = onOpenDetail
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.name,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${group.memberCountLabel} members · ${group.category}",
                        fontSize = 13.sp,
                        color = SkillCircleColors.Secondary
                    )
                }
                GlassTag(
                    text = group.category,
                    backgroundColor = SkillCircleColors.TagBlueBg,
                    textColor = SkillCircleColors.TagBlueText
                )
            }
            Text(
                text = group.description,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = SkillCircleColors.Secondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.width(70.dp).height(32.dp)) {
                        group.memberAvatars.take(3).forEachIndexed { idx, res ->
                            Image(
                                painter = painterResource(res),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .offset(x = (idx * 20).dp)
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, Color.White, CircleShape)
                            )
                        }
                    }
                    Text(
                        text = if (group.joined) "Open discussion" else "Preview",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.Secondary
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (group.joined) SkillCircleColors.Success else SkillCircleColors.Ink)
                        .clickable(onClick = onToggleJoin)
                        .padding(horizontal = 20.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (group.joined) "Joined" else "Join",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun CommunityDetailScreen(
    store: SkillCircleStore,
    communityId: String,
    modifier: Modifier = Modifier
) {
    val group = store.communities.firstOrNull { it.id == communityId }
    var activeTab by remember(communityId) { mutableStateOf(0) }
    var postDraft by remember(communityId) { mutableStateOf("") }
    var showCreateEventDialog by remember(communityId) { mutableStateOf(false) }
    var showLinkWorkshopDialog by remember(communityId) { mutableStateOf(false) }
    val today = remember { currentLocalDate() }
    val currentUserId = store.currentUserId

    PlatformBackHandler(enabled = true) { store.navigateBack() }

    LaunchedEffect(communityId, group?.joined, currentUserId) {
        store.loadCommunityDetail(communityId)
    }

    val postsRev = store.postsRevision
    val membersRev = store.communityMembersRevision
    val previewRev = store.communityPreviewRevision
    val blockedSnapshot = store.blockedUserIds.toList()

    val posts = remember(communityId, postsRev, blockedSnapshot) {
        store.postsForCommunity(communityId)
    }
    val members = remember(communityId, membersRev) {
        store.membersForCommunity(communityId)
    }
    val preview: CommunityPreview? = remember(communityId, previewRev) {
        store.previewForCommunity(communityId)
    }
    val groupWorkshops = remember(store.workshops.toList(), communityId) {
        workshopsForCommunity(store.workshops, communityId)
    }
    val linkableWorkshops = remember(store.workshops.toList(), currentUserId, communityId) {
        linkableWorkshopsForCommunity(store.workshops, currentUserId, communityId)
    }
    var groupAttendeesTarget by remember { mutableStateOf<WorkshopItem?>(null) }

    if (group == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            GlassIconButton(onClick = { store.navigateBack() }) {
                ChevronBackIcon(tint = SkillCircleColors.Ink, size = 19.dp)
            }
            GlassCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Community not found",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Ink
                    )
                    Text(
                        text = "This group may have been removed or is not available offline.",
                        fontSize = 13.sp,
                        color = SkillCircleColors.Secondary
                    )
                    SecondaryButton(
                        text = "Go back",
                        height = 42.dp,
                        onClick = { store.navigateBack() }
                    )
                }
            }
        }
        return
    }

    val isMember = group.joined
    val canPost = canPostInCommunity(
        isSignedIn = !currentUserId.isNullOrBlank(),
        isMember = isMember,
        isCatalogReadOnly = store.isCatalogReadOnly
    )
    val memberCountLabel = formatMemberCountSummary(
        memberCount = preview?.memberCount ?: members.size,
        fallbackLabel = group.memberCountLabel
    )
    val postCount = if (isMember) posts.size else (preview?.postCount ?: 0)
    val eventCount = groupWorkshops.size.coerceAtLeast(preview?.workshopCount ?: 0)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(onClick = { store.navigateBack() }) {
                    ChevronBackIcon(tint = SkillCircleColors.Ink, size = 19.dp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.name,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$memberCountLabel · ${group.category}",
                        fontSize = 12.sp,
                        color = SkillCircleColors.Secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isMember) SkillCircleColors.Success else SkillCircleColors.Ink)
                        .clickable { store.toggleJoinCommunity(group.id) }
                        .padding(horizontal = 18.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isMember) "Joined" else "Join",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }

        // Overview hero card
        item {
            GlassCard(
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassTag(
                            text = group.category,
                            backgroundColor = SkillCircleColors.TagBlueBg,
                            textColor = SkillCircleColors.TagBlueText
                        )
                        if (!currentUserId.isNullOrBlank() && group.createdBy == currentUserId) {
                            GlassTag(
                                text = "Creator",
                                backgroundColor = SkillCircleColors.TagMintBg,
                                textColor = SkillCircleColors.TagMintText
                            )
                        }
                        if (!isMember) {
                            GlassTag(
                                text = "Preview only",
                                backgroundColor = SkillCircleColors.TagPeachBg,
                                textColor = SkillCircleColors.TagPeachText
                            )
                        }
                    }
                    Text(
                        text = group.description,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = SkillCircleColors.Secondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CommunityStatPill(
                            label = if ((preview?.memberCount ?: members.size) == 1) "member" else "members",
                            value = (preview?.memberCount ?: members.size).toString(),
                            modifier = Modifier.weight(1f)
                        )
                        CommunityStatPill(
                            label = if (postCount == 1) "post" else "posts",
                            value = postCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        CommunityStatPill(
                            label = if (eventCount == 1) "event" else "events",
                            value = eventCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (!isMember) {
            // Non-member preview-only view
            item {
                GlassCard(
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(SkillCircleColors.TagPeachBg),
                                contentAlignment = Alignment.Center
                            ) {
                                LockIcon(tint = SkillCircleColors.TagPeachText, size = 18.dp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Members-only discussion & roster",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SkillCircleColors.Ink
                                )
                                Text(
                                    text = "Join to read posts, add comments, view members, and post updates.",
                                    fontSize = 13.sp,
                                    color = SkillCircleColors.Secondary
                                )
                            }
                        }

                        // Visual redacted teaser bars (no private content exposed)
                        repeat(2) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.55f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(SkillCircleColors.Hairline)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(96.dp)
                                            .height(10.dp)
                                            .clip(CircleShape)
                                            .background(SkillCircleColors.Hairline)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.92f)
                                        .height(10.dp)
                                        .clip(CircleShape)
                                        .background(SkillCircleColors.Hairline)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.65f)
                                        .height(10.dp)
                                        .clip(CircleShape)
                                        .background(SkillCircleColors.Hairline)
                                )
                            }
                        }

                        PrimaryButton(
                            text = "Join ${group.name}",
                            height = 48.dp,
                            onClick = { store.toggleJoinCommunity(group.id) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Upcoming group events",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = SkillCircleColors.Ink
                )
            }

            if (groupWorkshops.isEmpty()) {
                item {
                    GlassCard {
                        Text(
                            text = "No linked workshops yet. Join the group to host or link one.",
                            fontSize = 13.sp,
                            color = SkillCircleColors.Secondary
                        )
                    }
                }
            } else {
                items(groupWorkshops, key = { it.id }) { workshop ->
                    WorkshopGlassCard(
                        workshop = workshop,
                        availableCredits = store.timeCredits,
                        currentUserId = currentUserId,
                        onViewAttendees = {
                            groupAttendeesTarget = workshop
                            store.loadWorkshopAttendees(workshop.id)
                        },
                        onToggleJoin = { store.toggleJoinWorkshop(workshop.id) }
                    )
                }
            }
        } else {
            // Member view: Discussion / Members / Events
            item {
                GlassSegmentedControl(
                    options = listOf(
                        "Posts (${posts.size})",
                        "Members (${members.size})",
                        "Events (${groupWorkshops.size})"
                    ),
                    selectedIndex = activeTab,
                    onSelect = { activeTab = it }
                )
            }

            when (activeTab) {
                0 -> {
                    item {
                        GlassCard(
                            cornerRadius = 24.dp,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Start a discussion",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SkillCircleColors.Ink
                                )
                                GlassTextField(
                                    value = postDraft,
                                    onValueChange = { if (it.length <= MAX_POST_LENGTH) postDraft = it },
                                    placeholder = "Share a tip, question, or progress update...",
                                    singleLine = false,
                                    height = 88.dp,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${postDraft.length}/$MAX_POST_LENGTH",
                                        fontSize = 11.sp,
                                        color = SkillCircleColors.Faint
                                    )
                                    PrimaryButton(
                                        text = "Post",
                                        height = 40.dp,
                                        fontSize = 14,
                                        enabled = canPost && postDraft.isNotBlank(),
                                        onClick = {
                                            store.createCommunityPost(group.id, postDraft) {
                                                postDraft = ""
                                            }
                                        },
                                        modifier = Modifier.width(108.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (posts.isEmpty()) {
                        item {
                            GlassCard {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (store.isLoadingCommunityDetail) "Loading posts..." else "No posts yet",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SkillCircleColors.Ink
                                    )
                                    Text(
                                        text = "Kick off the conversation with your fellow members.",
                                        fontSize = 13.sp,
                                        color = SkillCircleColors.Secondary
                                    )
                                }
                            }
                        }
                    } else {
                        items(posts, key = { it.id }) { post ->
                            val comments = remember(post.id, postsRev, blockedSnapshot) {
                                store.commentsForPost(post.id)
                            }
                            CommunityPostCard(
                                post = post,
                                comments = comments,
                                today = today,
                                currentUserId = currentUserId,
                                communityCreatorId = group.createdBy,
                                canComment = canPost,
                                onDeletePost = { store.deleteCommunityPost(group.id, post.id) },
                                onSubmitComment = { text, onDone ->
                                    store.createCommunityComment(group.id, post.id, text, onDone)
                                },
                                onDeleteComment = { commentId ->
                                    store.deleteCommunityComment(group.id, post.id, commentId)
                                }
                            )
                        }
                    }
                }

                1 -> {
                    item {
                        Text(
                            text = memberCountLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SkillCircleColors.Secondary
                        )
                    }
                    if (members.isEmpty()) {
                        item {
                            GlassCard {
                                Text(
                                    text = if (store.isLoadingCommunityDetail) {
                                        "Loading members..."
                                    } else {
                                        "No members visible yet. Pull to refresh or reopen the group."
                                    },
                                    fontSize = 13.sp,
                                    color = SkillCircleColors.Secondary
                                )
                            }
                        }
                    } else {
                        items(members, key = { it.userId }) { member ->
                            CommunityMemberCard(
                                member = member,
                                isSelf = member.userId == currentUserId,
                                onClick = {
                                    if (member.userId != currentUserId) {
                                        store.navigate(AppRoute.MentorProfile(member.userId))
                                    }
                                }
                            )
                        }
                    }
                }

                else -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PrimaryButton(
                                text = "Create event",
                                height = 44.dp,
                                fontSize = 14,
                                enabled = canPost,
                                onClick = { showCreateEventDialog = true },
                                modifier = Modifier.weight(1f)
                            )
                            SecondaryButton(
                                text = "Link workshop",
                                height = 44.dp,
                                fontSize = 14,
                                onClick = { showLinkWorkshopDialog = true },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (groupWorkshops.isEmpty()) {
                        item {
                            GlassCard {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "No group events yet",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SkillCircleColors.Ink
                                    )
                                    Text(
                                        text = "Create a workshop for this group or link one you host.",
                                        fontSize = 13.sp,
                                        color = SkillCircleColors.Secondary
                                    )
                                }
                            }
                        }
                    } else {
                        items(groupWorkshops, key = { it.id }) { workshop ->
                            WorkshopGlassCard(
                                workshop = workshop,
                                availableCredits = store.timeCredits,
                                currentUserId = currentUserId,
                                onViewAttendees = {
                                    groupAttendeesTarget = workshop
                                    store.loadWorkshopAttendees(workshop.id)
                                },
                                onToggleJoin = { store.toggleJoinWorkshop(workshop.id) },
                                onUnlinkCommunity = if (!currentUserId.isNullOrBlank() && workshop.hostId == currentUserId) {
                                    { store.linkWorkshopToCommunity(workshop.id, null) }
                                } else {
                                    null
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateEventDialog) {
        CreateGroupWorkshopDialog(
            groupName = group.name,
            onCreate = { title, dateTimeLabel, location, totalSeats, creditCost ->
                store.createWorkshop(
                    title = title,
                    dateTimeLabel = dateTimeLabel,
                    location = location,
                    totalSeats = totalSeats,
                    creditCost = creditCost,
                    communityId = group.id,
                    onCreated = { showCreateEventDialog = false }
                )
            },
            onDismiss = { showCreateEventDialog = false }
        )
    }

    groupAttendeesTarget?.let { targetWs ->
        val latestWs = store.workshops.firstOrNull { it.id == targetWs.id } ?: targetWs
        WorkshopAttendeesDialog(
            workshop = latestWs,
            attendees = store.workshopAttendees.toList(),
            isLoading = store.isLoadingWorkshopAttendees,
            errorMessage = store.workshopAttendeesError,
            onRetry = { store.loadWorkshopAttendees(latestWs.id) },
            onDismiss = {
                groupAttendeesTarget = null
                store.clearWorkshopAttendees()
            }
        )
    }

    if (showLinkWorkshopDialog) {
        LinkWorkshopDialog(
            groupName = group.name,
            workshops = linkableWorkshops,
            onSelect = { workshopId ->
                store.linkWorkshopToCommunity(workshopId, group.id) {
                    showLinkWorkshopDialog = false
                }
            },
            onDismiss = { showLinkWorkshopDialog = false }
        )
    }
}

@Composable
private fun CommunityStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.72f), shape)
            .border(0.8.dp, Color.White.copy(alpha = 0.9f), shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = SkillCircleColors.Ink
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = SkillCircleColors.Secondary
        )
    }
}

@Composable
private fun CommunityPostCard(
    post: CommunityPost,
    comments: List<CommunityComment>,
    today: com.skillcircle.model.CalendarDate,
    currentUserId: String?,
    communityCreatorId: String?,
    canComment: Boolean,
    onDeletePost: () -> Unit,
    onSubmitComment: (String, () -> Unit) -> Unit,
    onDeleteComment: (String) -> Unit
) {
    var showComments by remember(post.id) { mutableStateOf(comments.isNotEmpty()) }
    var commentDraft by remember(post.id) { mutableStateOf("") }
    val (timeLabel, _) = remember(post.createdAt, today) {
        formatNotificationTimestamp(post.createdAt, today, ::epochMillisToLocalDateTime)
    }
    val canDeletePost = canDeleteCommunityContent(currentUserId, post.authorId, communityCreatorId)

    LaunchedEffect(comments.size) {
        if (comments.isNotEmpty()) showComments = true
    }

    GlassCard(
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassAvatar(
                    initials = initialsFromName(post.authorName),
                    size = 38.dp,
                    toneSeed = post.authorId.ifBlank { post.authorName }
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = post.authorName.ifBlank { "Member" },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = timeLabel,
                        fontSize = 11.sp,
                        color = SkillCircleColors.Faint
                    )
                }
                if (canDeletePost) {
                    Text(
                        text = "Delete",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.Accent,
                        modifier = Modifier.clickable(onClick = onDeletePost)
                    )
                }
            }

            Text(
                text = post.body,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = SkillCircleColors.Ink
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showComments = !showComments }
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ChatBubbleOutlineIcon(tint = SkillCircleColors.Secondary, size = 15.dp)
                Text(
                    text = when {
                        comments.isEmpty() -> "Reply"
                        comments.size == 1 -> "1 comment"
                        else -> "${comments.size} comments"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SkillCircleColors.Secondary
                )
            }

            if (showComments) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.56f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    comments.forEach { comment ->
                        val (cTime, _) = formatNotificationTimestamp(
                            comment.createdAt,
                            today,
                            ::epochMillisToLocalDateTime
                        )
                        val canDelCmt = canDeleteCommunityContent(
                            currentUserId,
                            comment.authorId,
                            communityCreatorId
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            GlassAvatar(
                                initials = initialsFromName(comment.authorName),
                                size = 28.dp,
                                toneSeed = comment.authorId.ifBlank { comment.authorName }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${comment.authorName.ifBlank { "Member" }} · $cTime",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SkillCircleColors.Secondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (canDelCmt) {
                                        Text(
                                            text = "Delete",
                                            fontSize = 11.sp,
                                            color = SkillCircleColors.Accent,
                                            modifier = Modifier.clickable { onDeleteComment(comment.id) }
                                        )
                                    }
                                }
                                Text(
                                    text = comment.body,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    color = SkillCircleColors.Ink
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassTextField(
                            value = commentDraft,
                            onValueChange = { if (it.length <= MAX_COMMENT_LENGTH) commentDraft = it },
                            placeholder = "Write a comment...",
                            height = 42.dp,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (canComment && commentDraft.isNotBlank()) SkillCircleColors.Ink
                                    else SkillCircleColors.Faint.copy(alpha = 0.45f)
                                )
                                .clickable(enabled = canComment && commentDraft.isNotBlank()) {
                                    onSubmitComment(commentDraft) { commentDraft = "" }
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Send",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommunityMemberCard(
    member: CommunityMemberItem,
    isSelf: Boolean,
    onClick: () -> Unit
) {
    GlassCard(
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(14.dp),
        onClick = if (isSelf) null else onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassAvatar(
                initials = initialsFromName(member.name),
                size = 42.dp,
                toneSeed = member.userId
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = member.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SkillCircleColors.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = listOfNotNull(
                    member.username.takeIf { it.isNotBlank() }?.let { "@$it" },
                    member.occupation.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = SkillCircleColors.Secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (member.isCreator) {
                GlassTag(
                    text = "Creator",
                    backgroundColor = SkillCircleColors.TagMintBg,
                    textColor = SkillCircleColors.TagMintText
                )
            } else if (isSelf) {
                GlassTag(
                    text = "You",
                    backgroundColor = SkillCircleColors.TagBlueBg,
                    textColor = SkillCircleColors.TagBlueText
                )
            } else {
                ChevronRightIcon(tint = SkillCircleColors.Faint, size = 16.dp)
            }
        }
    }
}

@Composable
private fun CreateGroupWorkshopDialog(
    groupName: String?,
    onCreate: (title: String, dateTimeLabel: String, location: String, totalSeats: Int, creditCost: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val today = remember { currentLocalDate() }
    val timezoneLabel = remember { currentTimezoneLabel() }
    val initialSlot = remember(today) { defaultFutureSwapDateTime(today) }
    var title by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("Online") }
    var seatsText by remember { mutableStateOf("15") }
    var creditCost by remember { mutableStateOf(1) }
    var selectedDate by remember { mutableStateOf(initialSlot.first) }
    var selectedHour24 by remember { mutableStateOf(initialSlot.second) }
    var selectedMinute by remember { mutableStateOf(initialSlot.third) }
    var showDatePicker by remember { mutableStateOf(false) }

    val formattedTime = formatLocalSlotLabel(selectedDate, selectedHour24, selectedMinute, timezoneLabel)
    val parsedSeats = seatsText.trim().toIntOrNull() ?: 15
    val canSubmit = title.trim().length >= 3 && parsedSeats in 1..500

    PlatformBackHandler(enabled = true) { onDismiss() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SkillCircleColors.Base,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = if (!groupName.isNullOrBlank()) "Create event for $groupName" else "Create workshop",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = SkillCircleColors.Ink
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassTextField(
                    value = title,
                    onValueChange = { if (it.length <= MAX_WORKSHOP_TITLE_LENGTH) title = it },
                    placeholder = "Workshop title"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.78f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(14.dp))
                        .clickable { showDatePicker = true }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CalendarIcon(tint = SkillCircleColors.Secondary, size = 16.dp)
                    Text(
                        text = formattedTime,
                        fontSize = 13.sp,
                        color = SkillCircleColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlassTextField(
                    value = location,
                    onValueChange = { if (it.length <= MAX_WORKSHOP_LOCATION_LENGTH) location = it },
                    placeholder = "Location or Online"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassTextField(
                        value = seatsText,
                        onValueChange = { raw -> seatsText = raw.filter { it.isDigit() }.take(3) },
                        placeholder = "Seats",
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 1, 2, 3).forEach { cost ->
                            GlassChip(
                                label = if (cost == 0) "Free" else "${cost}cr",
                                selected = creditCost == cost,
                                onClick = { creditCost = cost }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            PrimaryButton(
                text = "Create",
                height = 42.dp,
                fontSize = 14,
                enabled = canSubmit,
                onClick = {
                    onCreate(
                        title.trim(),
                        formattedTime,
                        location.trim().ifBlank { "Online" },
                        parsedSeats.coerceIn(1, 500),
                        creditCost
                    )
                },
                modifier = Modifier.width(120.dp)
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SkillCircleColors.Secondary, fontWeight = FontWeight.SemiBold)
            }
        }
    )

    if (showDatePicker) {
        SkillCircleDateTimePickerDialog(
            initialDate = selectedDate,
            initialHour24 = selectedHour24,
            initialMinute = selectedMinute,
            title = "Event date & time",
            timezoneLabel = timezoneLabel,
            onConfirm = { date, hour24, minute ->
                selectedDate = date
                selectedHour24 = hour24
                selectedMinute = minute
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }
}

@Composable
private fun WorkshopAttendeesDialog(
    workshop: WorkshopItem,
    attendees: List<WorkshopAttendeeItem>,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val joinedAttendees = attendees.filter { it.status == "JOINED" }
    val waitlistedAttendees = attendees
        .filter { it.status == "WAITLISTED" }
        .sortedBy { it.waitlistPosition ?: Int.MAX_VALUE }

    PlatformBackHandler(enabled = true) { onDismiss() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SkillCircleColors.Base,
        shape = RoundedCornerShape(26.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Attendees",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = SkillCircleColors.Ink
                )
                Text(
                    text = "${workshop.title} · ${workshop.filledSeats}/${workshop.totalSeats} seats",
                    fontSize = 13.sp,
                    color = SkillCircleColors.Secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when {
                    isLoading -> {
                        Text(
                            text = "Loading attendee list...",
                            fontSize = 13.sp,
                            color = SkillCircleColors.Secondary
                        )
                    }
                    !errorMessage.isNullOrBlank() -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = errorMessage,
                                fontSize = 13.sp,
                                color = SkillCircleColors.Accent
                            )
                            SecondaryButton(
                                text = "Retry",
                                height = 38.dp,
                                onClick = onRetry,
                                modifier = Modifier.width(120.dp)
                            )
                        }
                    }
                    joinedAttendees.isEmpty() && waitlistedAttendees.isEmpty() -> {
                        Text(
                            text = "No attendees have joined or waitlisted yet.",
                            fontSize = 13.sp,
                            color = SkillCircleColors.Secondary
                        )
                    }
                    else -> {
                        if (joinedAttendees.isNotEmpty()) {
                            Text(
                                text = "Joined (${joinedAttendees.size})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SkillCircleColors.Secondary
                            )
                            joinedAttendees.forEachIndexed { idx, att ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White.copy(alpha = 0.72f))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    GlassAvatar(
                                        initials = initialsFromName(att.name),
                                        size = 34.dp,
                                        toneSeed = att.userId
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = att.name,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SkillCircleColors.Ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val detail = att.occupation.ifBlank {
                                            att.username.takeIf { it.isNotBlank() }?.let { "@$it" }.orEmpty()
                                        }
                                        if (detail.isNotBlank()) {
                                            Text(
                                                text = detail,
                                                fontSize = 12.sp,
                                                color = SkillCircleColors.Secondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    GlassTag(
                                        text = "Joined",
                                        backgroundColor = SkillCircleColors.TagMintBg,
                                        textColor = SkillCircleColors.Success
                                    )
                                }
                            }
                        }
                        if (waitlistedAttendees.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Waitlist (${waitlistedAttendees.size})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SkillCircleColors.Secondary
                            )
                            waitlistedAttendees.forEachIndexed { idx, att ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White.copy(alpha = 0.72f))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    GlassAvatar(
                                        initials = initialsFromName(att.name),
                                        size = 34.dp,
                                        toneSeed = att.userId
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = att.name,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SkillCircleColors.Ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val detail = att.occupation.ifBlank {
                                            att.username.takeIf { it.isNotBlank() }?.let { "@$it" }.orEmpty()
                                        }
                                        if (detail.isNotBlank()) {
                                            Text(
                                                text = detail,
                                                fontSize = 12.sp,
                                                color = SkillCircleColors.Secondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    GlassTag(
                                        text = "#${att.waitlistPosition ?: (idx + 1)}",
                                        backgroundColor = SkillCircleColors.TagPeachBg,
                                        textColor = SkillCircleColors.TagPeachText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            PrimaryButton(
                text = "Done",
                height = 40.dp,
                fontSize = 14,
                onClick = onDismiss,
                modifier = Modifier.width(100.dp)
            )
        }
    )
}

@Composable
private fun LinkWorkshopDialog(
    groupName: String,
    workshops: List<WorkshopItem>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    PlatformBackHandler(enabled = true) { onDismiss() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SkillCircleColors.Base,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = "Link a workshop",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = SkillCircleColors.Ink
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (workshops.isEmpty()) {
                    Text(
                        text = "You don't host any unlinked workshops yet. Tap \"Create event\" to make one for $groupName.",
                        fontSize = 13.sp,
                        color = SkillCircleColors.Secondary
                    )
                } else {
                    Text(
                        text = "Choose one of your hosted workshops to display in $groupName.",
                        fontSize = 13.sp,
                        color = SkillCircleColors.Secondary
                    )
                    workshops.forEach { ws ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.82f))
                                .border(0.8.dp, Color.White, RoundedCornerShape(14.dp))
                                .clickable { onSelect(ws.id) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ws.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SkillCircleColors.Ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${ws.dateTime} · ${ws.location}",
                                    fontSize = 12.sp,
                                    color = SkillCircleColors.Secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            ChevronRightIcon(tint = SkillCircleColors.Faint, size = 16.dp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = SkillCircleColors.Ink, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun CreateCommunityGlassDialog(
    existingNames: List<String>,
    onCreate: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Music") }
    val nameError = if (name.isNotBlank()) validateCommunityName(name, existingNames) else null

    PlatformBackHandler(enabled = true) { onDismiss() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SkillCircleColors.Base,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = "Create skill circle",
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = SkillCircleColors.Ink
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassTextField(
                    value = name,
                    onValueChange = { if (it.length <= MAX_COMMUNITY_NAME_LENGTH) name = it },
                    placeholder = "Circle or workshop title"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = nameError.orEmpty(),
                        fontSize = 12.sp,
                        color = SkillCircleColors.Accent,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${name.length}/$MAX_COMMUNITY_NAME_LENGTH",
                        fontSize = 11.sp,
                        color = SkillCircleColors.Faint
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SeedData.exploreCategories.drop(1).take(3).forEach { cat ->
                        GlassChip(
                            label = cat,
                            selected = category == cat,
                            onClick = { category = cat }
                        )
                    }
                }
            }
        },
        confirmButton = {
            PrimaryButton(
                text = "Create",
                height = 42.dp,
                fontSize = 14,
                enabled = name.isNotBlank() && nameError == null,
                onClick = { onCreate(name, category) },
                modifier = Modifier.width(120.dp)
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SkillCircleColors.Secondary, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
fun SwapScreen(
    store: SkillCircleStore,
    initialTab: SwapTab = SwapTab.RECEIVED,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(initialTab) }
    var counterTarget by remember { mutableStateOf<SwapEntry?>(null) }
    val currentUserId = store.currentUserId.orEmpty()
    val nowMs = currentEpochMillis()

    LaunchedEffect(initialTab) {
        selectedTab = initialTab
    }

    LaunchedEffect(selectedTab) {
        store.onSwapTabViewed(selectedTab)
    }

    val visibleSwaps = remember(store.swaps.toList(), store.blockedUserIds.toList(), store.currentUserId) {
        store.visibleSwaps
    }
    val receivedList = visibleSwaps.filter { !it.isSentByMe }
    val sentList = visibleSwaps.filter { it.isSentByMe }
    val shownList = if (selectedTab == SwapTab.RECEIVED) receivedList else sentList
    val userMainTeach = store.parsedTeachSkills().firstOrNull()?.name
        ?: store.userProfile.skillOwned.ifBlank { "Python Basics" }

    LazyColumn(
        state = store.listStateFor("swaps"),
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Swaps",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = SkillCircleColors.Ink,
                letterSpacing = (-0.6).sp
            )
        }

        // Segmented Control: "Received N" / "Sent N"
        item {
            val segIndex = if (selectedTab == SwapTab.RECEIVED) 0 else 1
            GlassSegmentedControl(
                options = listOf("Received ${receivedList.size}", "Sent ${sentList.size}"),
                selectedIndex = segIndex,
                onSelect = { idx ->
                    selectedTab = if (idx == 0) SwapTab.RECEIVED else SwapTab.SEND
                }
            )
        }

        if (shownList.isEmpty()) {
            item {
                GlassCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (selectedTab == SwapTab.RECEIVED) {
                                "No incoming swap requests yet"
                            } else {
                                "No sent swap requests yet"
                            },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SkillCircleColors.Ink
                        )
                        PrimaryButton(
                            text = "Explore matches",
                            height = 46.dp,
                            onClick = { store.navigate(AppRoute.Search()) },
                            modifier = Modifier.width(190.dp)
                        )
                    }
                }
            }
        } else {
            items(shownList, key = { it.id }) { entry ->
                val mentor = store.getMentor(entry.mentorId)
                val partnerName = entry.partnerDisplayName(mentor?.name)
                val fallbackLearn = mentor?.role
                    ?: entry.note.substringBefore(" |").substringBefore(" •").substringAfter("↔", "").trim()
                        .ifBlank { "Skill Swap" }
                val (teachText, learnText, timeText) = parseSwapDetails(
                    entry = entry,
                    fallbackTeach = userMainTeach,
                    fallbackLearn = fallbackLearn
                )
                SwapRequestGlassCard(
                    entry = entry,
                    currentUserId = currentUserId,
                    nowMs = nowMs,
                    mentorName = partnerName,
                    mentorId = entry.mentorId,
                    timeSubtitle = timeText,
                    youTeach = teachText,
                    youLearn = learnText,
                    onOpenProfile = { store.navigate(AppRoute.MentorProfile(entry.mentorId, fallbackLearn)) },
                    onAccept = { store.acceptReceivedSwap(entry.id) },
                    onDecline = { store.declineReceivedSwap(entry.id) },
                    onCounterPropose = { counterTarget = entry },
                    onUnswap = { store.unswap(entry.id) },
                    onMessage = {
                        when {
                            entry.mentorId.isBlank() -> store.showToast("Member not found")
                            mentor != null -> store.openChatWithMentor(mentor)
                            else -> store.openChatWithSwapPartner(entry)
                        }
                    }
                )
            }
        }
    }

    counterTarget?.let { target ->
        val partnerName = target.partnerDisplayName(store.getMentor(target.mentorId)?.name)
        CounterProposeSwapDialog(
            partnerName = partnerName,
            preferredFreeDays = store.freeDays.toList(),
            onConfirm = { newTimeLabel, message, startAtIso ->
                store.counterProposeSwap(
                    swapId = target.id,
                    newTimeLabel = newTimeLabel,
                    message = message,
                    counterStartAtIso = startAtIso
                )
                counterTarget = null
            },
            onDismiss = { counterTarget = null }
        )
    }
}

private fun parseSwapDetails(
    entry: SwapEntry,
    fallbackTeach: String,
    fallbackLearn: String
): Triple<String, String, String> {
    val viewerTimezone = currentTimezoneLabel()
    val effectiveIso = entry.counterProposedStartAt
        ?.takeIf { entry.status == SwapStatus.COUNTER_PROPOSED && it.isNotBlank() }
        ?: entry.proposedStartAt
    val effectiveFallbackLabel = entry.counterProposedTime
        ?.takeIf { entry.status == SwapStatus.COUNTER_PROPOSED && it.isNotBlank() }
        ?: entry.proposedTime
    val localizedTime = resolveSwapDisplayTime(
        proposedStartAt = effectiveIso,
        fallbackProposedTime = effectiveFallbackLabel,
        timezoneLabel = viewerTimezone,
        toLocalDateTime = ::epochMillisToLocalDateTime
    )
    if (entry.teachSkill.isNotBlank() || entry.learnSkill.isNotBlank() || localizedTime.isNotBlank() || entry.mode.isNotBlank()) {
        val rawTeach = entry.teachSkill.ifBlank { fallbackTeach }
        val rawLearn = entry.learnSkill.ifBlank { fallbackLearn }
        val youTeach = if (entry.isSentByMe) rawTeach else rawLearn
        val youLearn = if (entry.isSentByMe) rawLearn else rawTeach
        val timeText = listOf(localizedTime.trim(), entry.mode.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" • ")
            .ifBlank { "Proposed time pending" }
        return Triple(youTeach, youLearn, timeText)
    }
    val cleanNote = entry.note.substringBefore(" |").trim()
    return if (cleanNote.contains("↔")) {
        val mainPart = cleanNote.substringBefore(" •").trim()
        val rawTeach = mainPart.substringBefore("↔").trim().ifBlank { fallbackTeach }
        val rawLearn = mainPart.substringAfter("↔").trim().ifBlank { fallbackLearn }
        val youTeach = if (entry.isSentByMe) rawTeach else rawLearn
        val youLearn = if (entry.isSentByMe) rawLearn else rawTeach
        val time = cleanNote.substringAfter("•", "Proposed time pending").trim().ifBlank { "Proposed time pending" }
        Triple(youTeach, youLearn, time)
    } else if (cleanNote.contains("•")) {
        Triple(fallbackTeach, fallbackLearn, cleanNote.ifBlank { "Proposed time pending" })
    } else {
        Triple(fallbackTeach, fallbackLearn, "Proposed time pending")
    }
}

@Composable
private fun SwapRequestGlassCard(
    entry: SwapEntry,
    currentUserId: String,
    nowMs: Long,
    mentorName: String,
    mentorId: String,
    timeSubtitle: String,
    youTeach: String,
    youLearn: String,
    onOpenProfile: () -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onCounterPropose: () -> Unit,
    onUnswap: () -> Unit,
    onMessage: () -> Unit
) {
    val effectiveStatus = resolveEffectiveSwapStatus(entry.status, entry.expiresAt, nowMs)
    val effectiveSenderId = entry.senderId ?: if (entry.isSentByMe) currentUserId else entry.mentorId
    val canRespond = currentUserId.isNotBlank() && canAcceptOrDeclineSwap(
        currentUserId = currentUserId,
        swapSenderId = effectiveSenderId,
        swapRecipientId = entry.recipientId,
        status = effectiveStatus,
        counterProposedBy = entry.counterProposedBy
    )
    val canCounter = currentUserId.isNotBlank() && canCounterProposeSwap(
        currentUserId = currentUserId,
        swapSenderId = effectiveSenderId,
        swapRecipientId = entry.recipientId,
        status = effectiveStatus,
        counterProposedBy = entry.counterProposedBy
    )
    val expiryLabel = formatSwapExpiryLabel(effectiveStatus, entry.expiresAt, nowMs)
    val proposalMessage = extractSwapMessage(entry)
    val viewerTimezone = currentTimezoneLabel()
    val originalTimeLabel = resolveSwapDisplayTime(
        proposedStartAt = entry.proposedStartAt,
        fallbackProposedTime = entry.proposedTime,
        timezoneLabel = viewerTimezone,
        toLocalDateTime = ::epochMillisToLocalDateTime
    )
    val counterTimeLabel = resolveSwapDisplayTime(
        proposedStartAt = entry.counterProposedStartAt,
        fallbackProposedTime = entry.counterProposedTime.orEmpty(),
        timezoneLabel = viewerTimezone,
        toLocalDateTime = ::epochMillisToLocalDateTime
    )
    val counterSentByMe = currentUserId.isNotBlank() && entry.counterProposedBy == currentUserId

    val (statusLabel, badgeBg, badgeFg) = when {
        !entry.isSentByMe && effectiveStatus == SwapStatus.PENDING ->
            Triple("New", SkillCircleColors.Accent, Color.White)
        effectiveStatus == SwapStatus.ACCEPTED ->
            Triple("Accepted", SkillCircleColors.Success, Color.White)
        effectiveStatus == SwapStatus.DECLINED ->
            Triple("Declined", Color.White.copy(alpha = 0.72f), SkillCircleColors.Secondary)
        effectiveStatus == SwapStatus.COUNTER_PROPOSED ->
            Triple(
                if (canRespond) "Counter received" else "Counter proposed",
                SkillCircleColors.Ink,
                Color.White
            )
        effectiveStatus == SwapStatus.EXPIRED ->
            Triple("Expired", Color.White.copy(alpha = 0.72f), SkillCircleColors.Secondary)
        else ->
            Triple(
                if (effectiveStatus == SwapStatus.SEEN) "Seen" else "Pending",
                Color.White.copy(alpha = 0.78f),
                SkillCircleColors.Secondary
            )
    }

    GlassCard(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(18.dp),
        onClick = onOpenProfile
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassAvatar(
                    initials = initialsFromName(mentorName),
                    size = 44.dp,
                    toneSeed = mentorId
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mentorName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = timeSubtitle,
                        fontSize = 13.sp,
                        color = SkillCircleColors.Secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!expiryLabel.isNullOrBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = expiryLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = SkillCircleColors.Faint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(badgeBg)
                        .border(
                            width = if (
                                badgeBg == SkillCircleColors.Accent ||
                                badgeBg == SkillCircleColors.Success ||
                                badgeBg == SkillCircleColors.Ink
                            ) 0.dp else 0.8.dp,
                            color = Color.White,
                            shape = CircleShape
                        )
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = statusLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeFg
                    )
                }
            }

            // Inner You teach / You learn white glass pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SwapSkillBox(
                    caption = "You teach",
                    value = youTeach,
                    modifier = Modifier.weight(1f)
                )
                SwapSkillBox(
                    caption = "You learn",
                    value = youLearn,
                    modifier = Modifier.weight(1f)
                )
            }

            if (effectiveStatus == SwapStatus.COUNTER_PROPOSED && counterTimeLabel.isNotBlank()) {
                val counterShape = RoundedCornerShape(14.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(counterShape)
                        .background(Color.White.copy(alpha = 0.78f), counterShape)
                        .border(0.8.dp, SkillCircleColors.Ink.copy(alpha = 0.14f), counterShape)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = if (counterSentByMe) {
                            "Your counter-proposal"
                        } else {
                            "$mentorName proposed a new time"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SkillCircleColors.Secondary
                    )
                    Text(
                        text = counterTimeLabel,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Ink
                    )
                    if (originalTimeLabel.isNotBlank() && originalTimeLabel != counterTimeLabel) {
                        Text(
                            text = "Original: $originalTimeLabel",
                            fontSize = 12.sp,
                            color = SkillCircleColors.Faint
                        )
                    }
                    if (entry.counterMessage.isNotBlank()) {
                        Text(
                            text = entry.counterMessage.trim(),
                            fontSize = 13.sp,
                            color = SkillCircleColors.Secondary
                        )
                    }
                }
            }

            if (proposalMessage.isNotBlank()) {
                Text(
                    text = proposalMessage,
                    fontSize = 13.sp,
                    color = SkillCircleColors.Secondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Bottom action buttons
            if (canRespond) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SecondaryButton(
                            text = "Decline",
                            height = 44.dp,
                            fontSize = 14,
                            onClick = onDecline,
                            modifier = Modifier.weight(0.85f)
                        )
                        PrimaryButton(
                            text = "Accept",
                            height = 44.dp,
                            fontSize = 14,
                            leading = { CheckIcon(tint = Color.White, size = 17.dp) },
                            onClick = onAccept,
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                    if (canCounter) {
                        SecondaryButton(
                            text = "Counter propose time",
                            height = 42.dp,
                            fontSize = 13,
                            leading = { CalendarIcon(tint = SkillCircleColors.Ink, size = 15.dp) },
                            onClick = onCounterPropose,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (effectiveStatus == SwapStatus.ACCEPTED) {
                        SecondaryButton(
                            text = "View profile",
                            height = 44.dp,
                            fontSize = 14,
                            onClick = onOpenProfile,
                            modifier = Modifier.weight(0.95f)
                        )
                        PrimaryButton(
                            text = "Message",
                            height = 44.dp,
                            fontSize = 14,
                            leading = { ChatBubbleOutlineIcon(tint = Color.White, size = 16.dp) },
                            onClick = onMessage,
                            modifier = Modifier.weight(1.25f)
                        )
                    } else if (
                        entry.isSentByMe &&
                        (effectiveStatus == SwapStatus.PENDING ||
                            effectiveStatus == SwapStatus.SEEN ||
                            effectiveStatus == SwapStatus.COUNTER_PROPOSED)
                    ) {
                        SecondaryButton(
                            text = "Withdraw",
                            height = 44.dp,
                            fontSize = 14,
                            onClick = onUnswap,
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryButton(
                            text = "View profile",
                            height = 44.dp,
                            fontSize = 14,
                            onClick = onOpenProfile,
                            modifier = Modifier.weight(1.2f)
                        )
                    } else {
                        PrimaryButton(
                            text = "View profile",
                            height = 44.dp,
                            fontSize = 14,
                            onClick = onOpenProfile,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CounterProposeSwapDialog(
    partnerName: String,
    preferredFreeDays: List<Int>,
    onConfirm: (newTimeLabel: String, message: String, startAtIso: String) -> Unit,
    onDismiss: () -> Unit
) {
    val today = remember { currentLocalDate() }
    val timezoneLabel = remember { currentTimezoneLabel() }
    val defaultSlot = remember(today, preferredFreeDays) {
        defaultFutureSwapDateTime(today, preferredFreeDays)
    }
    var selectedDate by remember { mutableStateOf(defaultSlot.first) }
    var selectedHour24 by remember { mutableStateOf(defaultSlot.second) }
    var selectedMinute by remember { mutableStateOf(defaultSlot.third) }
    var counterMessage by remember { mutableStateOf("") }
    var showDateTimePicker by remember { mutableStateOf(false) }

    val timeLabel = formatLocalSlotLabel(selectedDate, selectedHour24, selectedMinute, timezoneLabel)
    val timeValidationError = validateFutureDateTime(
        date = selectedDate,
        hour24 = selectedHour24,
        minute = selectedMinute,
        today = currentLocalDate(),
        nowMinutesOfDay = currentTimeMinutesOfDay()
    )

    PlatformBackHandler(enabled = true) { onDismiss() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SkillCircleColors.Base,
        shape = RoundedCornerShape(26.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Counter propose time",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = SkillCircleColors.Ink
                )
                Text(
                    text = "Suggest another time to $partnerName",
                    fontSize = 13.sp,
                    color = SkillCircleColors.Secondary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassCard(
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    onClick = { showDateTimePicker = true }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CalendarIcon(tint = SkillCircleColors.Ink, size = 18.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Proposed time",
                                fontSize = 11.sp,
                                color = SkillCircleColors.Secondary
                            )
                            Text(
                                text = timeLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SkillCircleColors.Ink
                            )
                        }
                        Text(
                            text = "Change",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SkillCircleColors.Accent
                        )
                    }
                }
                if (timeValidationError != null) {
                    Text(
                        text = timeValidationError,
                        fontSize = 12.sp,
                        color = SkillCircleColors.Accent
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Message (optional)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = SkillCircleColors.Secondary
                        )
                        Text(
                            text = "${counterMessage.length}/$MAX_SWAP_NOTE_LENGTH",
                            fontSize = 11.sp,
                            color = SkillCircleColors.Faint
                        )
                    }
                    GlassTextField(
                        value = counterMessage,
                        onValueChange = { if (it.length <= MAX_SWAP_NOTE_LENGTH) counterMessage = it },
                        placeholder = "Share why this time works better...",
                        singleLine = false,
                        height = 88.dp,
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }
        },
        confirmButton = {
            PrimaryButton(
                text = "Send counter",
                height = 42.dp,
                fontSize = 14,
                enabled = timeValidationError == null,
                onClick = {
                    val freshNowMs = currentEpochMillis()
                    val freshEpochMs = localDateTimeToEpochMillis(selectedDate, selectedHour24, selectedMinute)
                    if (freshEpochMs <= freshNowMs) {
                        showDateTimePicker = true
                        return@PrimaryButton
                    }
                    onConfirm(
                        formatLocalSlotLabel(selectedDate, selectedHour24, selectedMinute, timezoneLabel),
                        counterMessage.trim(),
                        formatEpochMillisAsIsoUtc(freshEpochMs)
                    )
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SkillCircleColors.Secondary)
            }
        }
    )

    if (showDateTimePicker) {
        SkillCircleDateTimePickerDialog(
            initialDate = selectedDate,
            initialHour24 = selectedHour24,
            initialMinute = selectedMinute,
            title = "Counter-proposed time",
            timezoneLabel = timezoneLabel,
            onConfirm = { date, hour24, minute ->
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
private fun SwapSkillBox(
    caption: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.72f), shape)
            .border(0.8.dp, Color.White.copy(alpha = 0.9f), shape)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = caption,
            fontSize = 12.sp,
            color = SkillCircleColors.Secondary
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = SkillCircleColors.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
