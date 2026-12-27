package com.skillcircle.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skillcircle.model.AppRoute
import com.skillcircle.model.ChatMessage
import com.skillcircle.model.ChatThread
import com.skillcircle.model.MAX_COMMUNITY_NAME_LENGTH
import com.skillcircle.model.MAX_MESSAGE_LENGTH
import com.skillcircle.model.Mentor
import com.skillcircle.model.ScheduleInviteState
import com.skillcircle.model.formatScheduleProposalSummary
import com.skillcircle.model.isScheduleInviteSender
import com.skillcircle.model.resolveScheduleInviteAcceptanceLabel
import com.skillcircle.model.resolveThreadById
import com.skillcircle.model.resolveThreadPartnerId
import com.skillcircle.model.validateCommunityName
import com.skillcircle.platform.PlatformBackHandler
import com.skillcircle.state.SkillCircleStore
import com.skillcircle.theme.SkillCircleColors
import com.skillcircle.ui.components.DarkGlassCard
import com.skillcircle.ui.components.GlassAvatar
import com.skillcircle.ui.components.GlassCard
import com.skillcircle.ui.components.GlassChip
import com.skillcircle.ui.components.GlassIconButton
import com.skillcircle.ui.components.GlassTextField
import com.skillcircle.ui.components.PrimaryButton
import com.skillcircle.ui.components.SecondaryButton
import com.skillcircle.ui.components.initialsFromName
import com.skillcircle.ui.icons.CheckIcon
import com.skillcircle.ui.icons.ChevronBackIcon
import com.skillcircle.ui.icons.CloseXIcon
import com.skillcircle.ui.icons.MoreDotsIcon
import com.skillcircle.ui.icons.PlusIcon
import com.skillcircle.ui.icons.SearchLensIcon
import com.skillcircle.ui.icons.SendPlaneIcon
import kotlinx.coroutines.launch

@Composable
fun MessagesInboxScreen(
    store: SkillCircleStore,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }

    val visibleThreads = remember(store.threads.toList(), store.blockedUserIds.toList(), store.currentUserId) {
        store.visibleThreads
    }
    val filteredThreads = remember(searchQuery, visibleThreads) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) visibleThreads
        else visibleThreads.filter {
            it.title.lowercase().contains(q) || it.subtitlePreview.lowercase().contains(q)
        }
    }

    LazyColumn(
        state = store.listStateFor("chats"),
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Chats",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = SkillCircleColors.Ink,
                    letterSpacing = (-0.6).sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassIconButton(onClick = { showSearch = !showSearch }) {
                        SearchLensIcon(tint = SkillCircleColors.Ink, size = 19.dp)
                    }
                    GlassIconButton(onClick = { store.markAllThreadsRead() }) {
                        CheckIcon(tint = SkillCircleColors.Ink, size = 19.dp)
                    }
                }
            }
        }

        if (showSearch) {
            item {
                GlassTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Search chats or people",
                    shape = CircleShape,
                    leading = { SearchLensIcon(tint = SkillCircleColors.Secondary, size = 18.dp) },
                    trailing = {
                        if (searchQuery.isNotEmpty()) {
                            Box(modifier = Modifier.clickable { searchQuery = "" }) {
                                CloseXIcon(tint = SkillCircleColors.Secondary, size = 16.dp)
                            }
                        }
                    }
                )
            }
        }

        if (filteredThreads.isEmpty()) {
            item {
                GlassCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (searchQuery.isBlank()) "No conversations yet" else "No matching chats",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SkillCircleColors.Ink
                        )
                        PrimaryButton(
                            text = "Find skill partners",
                            height = 44.dp,
                            onClick = { store.navigate(AppRoute.Search()) },
                            modifier = Modifier.width(190.dp)
                        )
                    }
                }
            }
        } else {
            items(filteredThreads, key = { it.id }) { thread ->
                ChatThreadInboxRowCard(
                    thread = thread,
                    onClick = {
                        store.markThreadRead(thread.id)
                        store.navigate(AppRoute.ChatThread(thread.id))
                    }
                )
            }
        }
    }
}

@Composable
private fun ChatThreadInboxRowCard(
    thread: ChatThread,
    onClick: () -> Unit
) {
    GlassCard(
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                GlassAvatar(
                    initials = initialsFromName(thread.title),
                    size = 48.dp,
                    toneSeed = thread.id
                )
                if (thread.isOnline) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(SkillCircleColors.Success)
                            .border(2.dp, Color.White, CircleShape)
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = thread.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = SkillCircleColors.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = thread.subtitlePreview,
                    fontSize = 13.sp,
                    color = if (thread.hasUnread) SkillCircleColors.Ink else SkillCircleColors.Secondary,
                    fontWeight = if (thread.hasUnread) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = thread.timeLabel,
                    fontSize = 12.sp,
                    color = SkillCircleColors.Faint
                )
                Spacer(Modifier.height(6.dp))
                if (thread.hasUnread) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(SkillCircleColors.Accent)
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
fun ChatThreadScreen(
    store: SkillCircleStore,
    threadId: String,
    modifier: Modifier = Modifier
) {
    val thread: ChatThread? = resolveThreadById(store.threads, threadId)
    if (thread == null) {
        Column(modifier = modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.65f))
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(onClick = { store.navigateBack() }) {
                    ChevronBackIcon(tint = SkillCircleColors.Ink, size = 20.dp)
                }
                Spacer(Modifier.width(12.dp))
                Text("Chats", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
            }
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Conversation not found", color = SkillCircleColors.Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("This chat thread is unavailable or has been removed.", color = SkillCircleColors.Secondary, fontSize = 14.sp)
                    SecondaryButton(
                        text = "Go back",
                        height = 44.dp,
                        onClick = { store.navigateBack() },
                        modifier = Modifier.width(150.dp)
                    )
                }
            }
        }
        return
    }

    val chatPartnerId = resolveThreadPartnerId(
        currentUserId = store.currentUserId.orEmpty(),
        threadUserId = thread.creatorId.orEmpty(),
        threadPeerId = thread.peerId,
        threadMentorId = thread.mentorId
    )
    if (!chatPartnerId.isNullOrBlank() && store.isUserBlocked(chatPartnerId)) {
        Column(modifier = modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.65f))
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(onClick = { store.navigateBack() }) {
                    ChevronBackIcon(tint = SkillCircleColors.Ink, size = 20.dp)
                }
                Spacer(Modifier.width(12.dp))
                Text("Chats", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
            }
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("You blocked ${thread.title}", color = SkillCircleColors.Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("Unblock this member to view or resume this conversation.", color = SkillCircleColors.Secondary, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryButton(
                            text = "Go back",
                            height = 44.dp,
                            onClick = { store.navigateBack() },
                            modifier = Modifier.width(120.dp)
                        )
                        PrimaryButton(
                            text = "Unblock",
                            height = 44.dp,
                            onClick = { store.unblockUser(chatPartnerId) },
                            modifier = Modifier.width(120.dp)
                        )
                    }
                }
            }
        }
        return
    }
    val canModeratePartner = !chatPartnerId.isNullOrBlank() && chatPartnerId != store.currentUserId

    var messageInput by remember { mutableStateOf("") }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showEmojiTray by remember { mutableStateOf(false) }
    var showCreateCommunityDialog by remember { mutableStateOf(false) }
    var showAddCommunityDialog by remember { mutableStateOf(false) }
    var newCommunityName by remember { mutableStateOf("") }
    var newCommunityCategory by remember { mutableStateOf("Music") }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val imeBottomPx = WindowInsets.ime.getBottom(LocalDensity.current)
    var isInputFocused by remember { mutableStateOf(false) }
    var previousListHeight by remember { mutableIntStateOf(0) }

    // Total items = "Today" pill + messages
    val totalItemCount = thread.messages.size + 1

    LaunchedEffect(thread.id, thread.messages.size) {
        store.markThreadRead(thread.id)
    }

    LaunchedEffect(totalItemCount, imeBottomPx > 0, showEmojiTray, isInputFocused) {
        if (totalItemCount > 0) {
            listState.animateScrollToItem(totalItemCount - 1)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Frosted liquid glass chat header bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.72f),
                            Color.White.copy(alpha = 0.54f)
                        )
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .clickable { focusManager.clearFocus() }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(onClick = { store.navigateBack() }) {
                    ChevronBackIcon(tint = SkillCircleColors.Ink, size = 20.dp)
                }
                Spacer(Modifier.width(10.dp))
                GlassAvatar(
                    initials = initialsFromName(thread.title),
                    size = 42.dp,
                    toneSeed = thread.id
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = thread.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (thread.isOnline) {
                        Text(
                            text = "Online",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = SkillCircleColors.Success
                        )
                    }
                }
                Box {
                    GlassIconButton(onClick = { showMoreMenu = true }) {
                        MoreDotsIcon(tint = SkillCircleColors.Ink, size = 18.dp)
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Schedule class") },
                            onClick = {
                                showMoreMenu = false
                                store.navigate(AppRoute.ScheduleClass(preselectedThreadId = thread.id))
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Send class invite") },
                            onClick = {
                                showMoreMenu = false
                                store.sendScheduleInviteMessage(thread.id)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Create community") },
                            onClick = {
                                showMoreMenu = false
                                showCreateCommunityDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Add to community") },
                            onClick = {
                                showMoreMenu = false
                                showAddCommunityDialog = true
                            }
                        )
                        if (canModeratePartner && chatPartnerId != null) {
                            DropdownMenuItem(
                                text = { Text("Report user") },
                                onClick = {
                                    showMoreMenu = false
                                    val target = store.getMentor(chatPartnerId)
                                        ?: store.swapPartnerMentorById(chatPartnerId)
                                        ?: Mentor(
                                            id = chatPartnerId,
                                            name = thread.title,
                                            role = "SkillCircle Member",
                                            rating = 0f,
                                            experienceYears = 0,
                                            likesLabel = "0",
                                            swapsLabel = "0",
                                            reviewsCount = 0,
                                            avatar = thread.avatar,
                                            phone = "",
                                            email = "",
                                            linkedInUrl = "",
                                            description = "",
                                            achievements = emptyList(),
                                            categoryTags = emptyList()
                                        )
                                    store.openReportDialog(target)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Block user") },
                                onClick = {
                                    showMoreMenu = false
                                    store.blockUser(chatPartnerId, thread.title)
                                }
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.7f), thickness = 1.dp)
        }

        // Scrollable chat transcript
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .onSizeChanged { size ->
                    if (previousListHeight > 0 && size.height < previousListHeight && totalItemCount > 0) {
                        coroutineScope.launch {
                            listState.scrollToItem(totalItemCount - 1)
                        }
                    }
                    previousListHeight = size.height
                },
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
        ) {
            item(key = "day_pill") {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.72f))
                            .border(0.8.dp, Color.White, CircleShape)
                            .padding(horizontal = 16.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Today",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = SkillCircleColors.Secondary
                        )
                    }
                }
            }

            items(thread.messages, key = { it.id }) { msg ->
                when {
                    msg.isWelcomeBanner -> {
                        WelcomeGlassBanner(text = msg.text)
                    }
                    msg.scheduleInviteState != null -> {
                        ScheduledClassChatCard(
                            msg = msg,
                            currentUserId = store.currentUserId.orEmpty(),
                            partnerName = thread.title,
                            canAccept = store.canAcceptScheduleInvite(thread.id, msg),
                            isAccepting = store.isInviteAcceptanceInFlight(msg.id),
                            onAcceptInvite = { store.acceptScheduleInviteInThread(thread.id, msg.id) },
                            onViewTimetable = { store.navigate(AppRoute.TimeTable) }
                        )
                    }
                    else -> {
                        ChatMessageGlassBubble(msg = msg)
                    }
                }
            }
        }

        // Quick sticker / reply bar when toggled
        if (showEmojiTray) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.68f))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("👍", "🎸", "💻", "✨", "🙌").forEach { emoji ->
                    Text(
                        text = emoji,
                        fontSize = 22.sp,
                        modifier = Modifier.clickable {
                            messageInput += emoji
                        }
                    )
                }
                GlassChip(
                    label = "Send invite",
                    selected = true,
                    onClick = {
                        showEmojiTray = false
                        store.sendScheduleInviteMessage(thread.id)
                    }
                )
            }
        }

        // Bottom frosted glass composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(SkillCircleColors.GlassStrongTop, SkillCircleColors.GlassStrongBottom)
                        )
                    )
                    .border(1.dp, SkillCircleColors.GlassRim, CircleShape)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlusIcon(
                    tint = SkillCircleColors.Secondary,
                    size = 19.dp,
                    modifier = Modifier.clickable { showEmojiTray = !showEmojiTray }
                )
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (messageInput.isEmpty()) {
                        Text(
                            text = "Message",
                            fontSize = 15.sp,
                            color = SkillCircleColors.Faint
                        )
                    }
                    BasicTextField(
                        value = messageInput,
                        onValueChange = { if (it.length <= MAX_MESSAGE_LENGTH) messageInput = it },
                        textStyle = TextStyle(
                            color = SkillCircleColors.Ink,
                            fontSize = 15.sp
                        ),
                        cursorBrush = SolidColor(SkillCircleColors.Accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_message_input")
                            .onFocusChanged { isInputFocused = it.isFocused }
                    )
                }
                if (messageInput.length >= MAX_MESSAGE_LENGTH - 150) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${messageInput.length}/$MAX_MESSAGE_LENGTH",
                        fontSize = 10.sp,
                        color = if (messageInput.length >= MAX_MESSAGE_LENGTH) SkillCircleColors.Accent else SkillCircleColors.Faint
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Invite",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SkillCircleColors.Accent,
                    modifier = Modifier.clickable {
                        store.sendScheduleInviteMessage(thread.id)
                    }
                )
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(SkillCircleColors.Ink)
                    .testTag("chat_send_button")
                    .clickable {
                        if (messageInput.isNotBlank()) {
                            store.sendChatMessage(thread.id, messageInput)
                            messageInput = ""
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                SendPlaneIcon(tint = Color.White, size = 19.dp)
            }
        }
    }

    if (showCreateCommunityDialog) {
        PlatformBackHandler(enabled = true) { showCreateCommunityDialog = false }
        val communityNameError = if (newCommunityName.isNotBlank()) {
            validateCommunityName(newCommunityName, store.communities.map { it.name })
        } else {
            null
        }
        AlertDialog(
            onDismissRequest = { showCreateCommunityDialog = false },
            containerColor = SkillCircleColors.Base,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Create community", fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassTextField(
                        value = newCommunityName,
                        onValueChange = { if (it.length <= MAX_COMMUNITY_NAME_LENGTH) newCommunityName = it },
                        placeholder = "Community name"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = communityNameError.orEmpty(),
                            fontSize = 12.sp,
                            color = SkillCircleColors.Accent,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${newCommunityName.length}/$MAX_COMMUNITY_NAME_LENGTH",
                            fontSize = 11.sp,
                            color = SkillCircleColors.Faint
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Music", "Coding", "Design").forEach { cat ->
                            GlassChip(
                                label = cat,
                                selected = newCommunityCategory == cat,
                                onClick = { newCommunityCategory = cat }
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
                    enabled = newCommunityName.isNotBlank() && communityNameError == null,
                    onClick = {
                        if (store.createCommunity(newCommunityName, newCommunityCategory)) {
                            newCommunityName = ""
                            showCreateCommunityDialog = false
                        }
                    },
                    modifier = Modifier.width(110.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = { showCreateCommunityDialog = false }) {
                    Text("Cancel", color = SkillCircleColors.Secondary)
                }
            }
        )
    }

    if (showAddCommunityDialog) {
        PlatformBackHandler(enabled = true) { showAddCommunityDialog = false }
        AlertDialog(
            onDismissRequest = { showAddCommunityDialog = false },
            containerColor = SkillCircleColors.Base,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Add to community", fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    store.communities.take(5).forEach { group ->
                        GlassCard(
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(12.dp),
                            onClick = {
                                if (!group.joined) store.toggleJoinCommunity(group.id)
                                showAddCommunityDialog = false
                                store.showToast("${thread.title} invited to ${group.name}")
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(group.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = SkillCircleColors.Ink)
                                Text(
                                    text = if (group.joined) "Joined" else "Invite",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SkillCircleColors.Accent
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddCommunityDialog = false }) {
                    Text("Done", color = SkillCircleColors.Ink, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun WelcomeGlassBanner(text: String) {
    GlassCard(
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Welcome to SkillCircle",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = SkillCircleColors.Ink
            )
            Text(
                text = text,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = SkillCircleColors.Secondary,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ScheduledClassChatCard(
    msg: ChatMessage,
    currentUserId: String,
    partnerName: String,
    canAccept: Boolean,
    isAccepting: Boolean,
    onAcceptInvite: () -> Unit,
    onViewTimetable: () -> Unit
) {
    val isAccepted = msg.scheduleInviteState == ScheduleInviteState.ACCEPTED
    val isSender = isScheduleInviteSender(currentUserId, msg)
    val proposalSummary = formatScheduleProposalSummary(msg.scheduleProposal)
    val acceptanceLabel = resolveScheduleInviteAcceptanceLabel(currentUserId, msg, partnerName)
    GlassCard(
        cornerRadius = 22.dp,
        strong = true,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.widthIn(max = 300.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = when {
                    isAccepted -> "Class scheduled"
                    isSender -> "Invite sent"
                    else -> "Class invite"
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = SkillCircleColors.Secondary
            )
            Text(
                text = if (isAccepted) "$partnerName swap session" else "Confirm skill swap session",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = SkillCircleColors.Ink
            )
            if (proposalSummary != null) {
                Text(
                    text = proposalSummary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SkillCircleColors.Accent
                )
            }
            Text(
                text = if (isAccepted) acceptanceLabel else msg.text,
                fontSize = 13.sp,
                color = SkillCircleColors.Secondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            when {
                isAccepted -> {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(SkillCircleColors.Ink)
                            .clickable { onViewTimetable() }
                            .padding(horizontal = 18.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "View timetable",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
                canAccept -> {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (isAccepting) SkillCircleColors.Ink.copy(alpha = 0.55f)
                                else SkillCircleColors.Ink
                            )
                            .clickable(enabled = !isAccepting) { onAcceptInvite() }
                            .padding(horizontal = 18.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isAccepting) "Confirming..." else "Confirm schedule",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
                isSender -> {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.72f))
                            .border(0.8.dp, SkillCircleColors.Hairline, CircleShape)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Waiting for $partnerName",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SkillCircleColors.Secondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageGlassBubble(msg: ChatMessage) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (msg.senderIsMe) Alignment.End else Alignment.Start
    ) {
        if (msg.senderIsMe) {
            DarkGlassCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier.widthIn(max = 280.dp)
            ) {
                Text(
                    text = msg.text,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    color = Color.White
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = msg.timestamp,
                fontSize = 11.sp,
                color = SkillCircleColors.Faint,
                modifier = Modifier.padding(end = 6.dp)
            )
        } else {
            GlassCard(
                cornerRadius = 22.dp,
                strong = true,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier.widthIn(max = 285.dp)
            ) {
                Text(
                    text = msg.text,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    color = SkillCircleColors.Ink
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = msg.timestamp,
                fontSize = 11.sp,
                color = SkillCircleColors.Faint,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}
