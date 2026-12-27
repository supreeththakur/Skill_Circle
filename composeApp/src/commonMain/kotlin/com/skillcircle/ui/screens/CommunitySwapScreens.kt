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
import com.skillcircle.model.CommunityGroup
import com.skillcircle.model.MAX_COMMUNITY_NAME_LENGTH
import com.skillcircle.model.MAX_SWAP_NOTE_LENGTH
import com.skillcircle.model.SwapEntry
import com.skillcircle.model.SwapStatus
import com.skillcircle.model.SwapTab
import com.skillcircle.model.WorkshopItem
import com.skillcircle.model.WorkshopJoinGuard
import com.skillcircle.model.canAcceptOrDeclineSwap
import com.skillcircle.model.canCounterProposeSwap
import com.skillcircle.model.defaultFutureSwapDateTime
import com.skillcircle.model.evaluateWorkshopJoinGuard
import com.skillcircle.model.extractSwapMessage
import com.skillcircle.model.formatEpochMillisAsIsoUtc
import com.skillcircle.model.formatLocalSlotLabel
import com.skillcircle.model.formatSwapExpiryLabel
import com.skillcircle.model.resolveEffectiveSwapStatus
import com.skillcircle.model.resolveSwapDisplayTime
import com.skillcircle.model.validateCommunityName
import com.skillcircle.model.validateFutureDateTime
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
                GlassIconButton(onClick = { showCreateDialog = true }) {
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
            items(store.workshops, key = { it.id }) { workshop ->
                WorkshopGlassCard(
                    workshop = workshop,
                    availableCredits = store.timeCredits,
                    onToggleJoin = { store.toggleJoinWorkshop(workshop.id) }
                )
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
}

@Composable
private fun WorkshopGlassCard(
    workshop: WorkshopItem,
    availableCredits: Int,
    onToggleJoin: () -> Unit
) {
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
        onClick = onToggleJoin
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
                        text = workshop.host,
                        fontSize = 13.sp,
                        color = SkillCircleColors.Secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
                        text = "${workshop.filledSeats} of ${workshop.totalSeats} seats",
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
                    val joinGuard = evaluateWorkshopJoinGuard(
                        workshop = workshop,
                        availableCredits = availableCredits,
                        creditCost = workshop.creditCost
                    )
                    val isFull = joinGuard == WorkshopJoinGuard.ALREADY_FULL
                    val needsCredits = joinGuard == WorkshopJoinGuard.INSUFFICIENT_CREDITS
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                when {
                                    workshop.joined -> SkillCircleColors.Success
                                    isFull || needsCredits -> SkillCircleColors.Secondary
                                    else -> SkillCircleColors.Ink
                                }
                            )
                            .clickable(onClick = onToggleJoin)
                            .padding(horizontal = 22.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when {
                                workshop.joined -> "Joined"
                                workshop.waitlisted -> "Waitlisted"
                                isFull -> "Full"
                                else -> "Join"
                            },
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
    onToggleJoin: () -> Unit
) {
    GlassCard(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(18.dp),
        onClick = onToggleJoin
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
                Box(modifier = Modifier.height(32.dp)) {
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
