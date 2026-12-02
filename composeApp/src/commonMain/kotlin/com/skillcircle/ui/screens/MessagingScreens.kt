package com.skillcircle.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skillcircle.data.SeedData
import com.skillcircle.model.AppRoute
import com.skillcircle.model.ChatMessage
import com.skillcircle.model.ChatThread
import com.skillcircle.model.ScheduleInviteState
import com.skillcircle.state.SkillCircleStore
import com.skillcircle.theme.SkillCircleColors
import com.skillcircle.ui.components.BronzeTopBar
import com.skillcircle.ui.components.OutlinedAuthField
import com.skillcircle.ui.components.UserAvatarImage
import com.skillcircle.ui.icons.BackArrowIcon
import com.skillcircle.ui.icons.HamburgerMenuIcon
import com.skillcircle.ui.icons.MicIcon
import com.skillcircle.ui.icons.PaperclipIcon
import com.skillcircle.ui.icons.SearchLensIcon
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource

@Composable
fun MessagesInboxScreen(store: SkillCircleStore) {
    var showSearchField by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredThreads = remember(searchQuery, store.threads.toList()) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) store.threads.toList()
        else store.threads.filter {
            it.title.lowercase().contains(q) || it.subtitlePreview.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkillCircleColors.CreamBg)
    ) {
        BronzeTopBar(
            leading = {
                BackArrowIcon(
                    tint = Color.White,
                    size = 24.dp,
                    modifier = Modifier.clickable { store.navigateBack() }
                )
            },
            center = {
                Text(
                    text = "Message",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
            },
            trailing = {
                SearchLensIcon(
                    tint = Color.White,
                    size = 24.dp,
                    modifier = Modifier.clickable { showSearchField = !showSearchField }
                )
            }
        )

        // Sub-header bar matching Messaging.svg
        Surface(
            color = Color.White,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showSearchField) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(SkillCircleColors.GrayPill)
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text("Filter conversations...", fontSize = 13.sp, color = SkillCircleColors.MutedGrayText)
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 14.sp, color = SkillCircleColors.InkBlack),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                } else {
                    HamburgerMenuIcon(
                        tint = SkillCircleColors.BronzeBar,
                        size = 22.dp,
                        modifier = Modifier.clickable { store.isDrawerOpen = true }
                    )
                }
                Text(
                    text = "•••",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = SkillCircleColors.BronzeBar,
                    modifier = Modifier.clickable {
                        store.markAllThreadsRead()
                    }
                )
            }
        }

        if (filteredThreads.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (searchQuery.isBlank()) {
                        "No Supabase chats yet.\nAccept a swap or open a mentor's profile to start messaging."
                    } else {
                        "No conversations matching \"$searchQuery\"."
                    },
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center,
                    color = Color(0xFF5D5748)
                )
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(filteredThreads, key = { it.id }) { thread ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            store.markThreadRead(thread.id)
                            store.navigate(AppRoute.ChatThread(thread.id))
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(thread.avatar),
                            contentDescription = thread.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(54.dp).clip(CircleShape)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = thread.title,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = SkillCircleColors.InkBlack
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = thread.subtitlePreview,
                                fontSize = 12.sp,
                                color = Color(0xFF423E34),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = thread.timeLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = SkillCircleColors.InkBlack
                            )
                            Spacer(Modifier.height(6.dp))
                            if (thread.hasUnread) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(SkillCircleColors.CardYellow)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = SkillCircleColors.DividerLight, thickness = 1.dp)
                }
            }
        }
        }
    }
}

@Composable
fun ChatThreadScreen(store: SkillCircleStore, threadId: String) {
    val thread: ChatThread? = store.threads.find { it.id == threadId } ?: store.threads.firstOrNull()
    if (thread == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(SkillCircleColors.CreamBg)
        ) {
            BronzeTopBar(
                leading = {
                    BackArrowIcon(
                        tint = Color.White,
                        size = 24.dp,
                        modifier = Modifier.clickable { store.navigateBack() }
                    )
                },
                center = {
                    Text("Messages", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                }
            )
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("Chat thread is loading from Supabase...", fontSize = 14.sp, color = Color(0xFF5D5748))
            }
        }
        return
    }
    var messageInput by remember { mutableStateOf("") }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showEmojiTray by remember { mutableStateOf(false) }
    var showCreateCommunityDialog by remember { mutableStateOf(false) }
    var showAddCommunityDialog by remember { mutableStateOf(false) }
    var newCommunityName by remember { mutableStateOf("") }
    var newCommunityCategory by remember { mutableStateOf("MUSICIAN") }

    val hasAcceptedInvite = thread.messages.any { it.scheduleInviteState == ScheduleInviteState.ACCEPTED }
    val totalItemCount = thread.messages.size + if (hasAcceptedInvite) 1 else 0
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val imeBottomPx = WindowInsets.ime.getBottom(LocalDensity.current)
    var isInputFocused by remember { mutableStateOf(false) }
    var previousListHeight by remember { mutableIntStateOf(0) }

    LaunchedEffect(totalItemCount, imeBottomPx > 0, showEmojiTray, isInputFocused) {
        if (totalItemCount > 0) {
            listState.animateScrollToItem(totalItemCount - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkillCircleColors.CreamBg)
    ) {
        BronzeTopBar(
            leading = {
                BackArrowIcon(
                    tint = Color.White,
                    size = 24.dp,
                    modifier = Modifier.clickable { store.navigateBack() }
                )
            },
            center = {
                Text(
                    text = "Message",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
            },
            trailing = {
                SearchLensIcon(
                    tint = Color.White,
                    size = 24.dp,
                    modifier = Modifier.clickable { store.navigate(AppRoute.Search()) }
                )
            }
        )

        // Contact Sub-bar (Messaging-1..6.svg)
        Surface(
            color = Color.White,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { focusManager.clearFocus() }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(thread.avatar),
                    contentDescription = thread.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(44.dp).clip(CircleShape)
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = thread.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.InkBlack
                    )
                    if (thread.isOnline) {
                        Text(
                            text = "Online",
                            fontSize = 11.sp,
                            color = Color(0xFF423E34)
                        )
                    }
                }
                Box {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (showMoreMenu) SkillCircleColors.BronzeBar else Color.Transparent,
                        modifier = Modifier.clickable { showMoreMenu = true }
                    ) {
                        Text(
                            text = "•••",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (showMoreMenu) Color.White else SkillCircleColors.BronzeBar,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        modifier = Modifier.background(Color.White)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "🏛  SCHEDULE CLASS",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF7B3B2B),
                                    textDecoration = TextDecoration.Underline
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                store.navigate(AppRoute.ScheduleClass(preselectedThreadId = thread.id))
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("📞  CALL", fontSize = 12.sp, fontWeight = FontWeight.Medium) },
                            onClick = {
                                showMoreMenu = false
                                store.activeCallThreadName = thread.title
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("❖  CREATE COMMUNITY", fontSize = 12.sp, fontWeight = FontWeight.Medium) },
                            onClick = {
                                showMoreMenu = false
                                showCreateCommunityDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("⊕  ADD IN COMMUNITY", fontSize = 12.sp, fontWeight = FontWeight.Medium) },
                            onClick = {
                                showMoreMenu = false
                                showAddCommunityDialog = true
                            }
                        )
                    }
                }
            }
        }

        // Chat Transcript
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
                }
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 14.dp)
        ) {
            items(thread.messages, key = { it.id }) { msg ->
                when {
                    msg.isWelcomeBanner -> {
                        WelcomeChatCard(text = msg.text)
                        Spacer(Modifier.height(10.dp))
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = SkillCircleColors.EspressoButton
                            ) {
                                Text(
                                    text = "TODAY",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    msg.scheduleInviteState != null -> {
                        ScheduleInviteBubble(
                            msg = msg,
                            thread = thread,
                            store = store,
                            onTapToSchedule = {
                                store.acceptScheduleInviteInThread(thread.id, msg.id)
                            }
                        )
                    }
                    else -> {
                        StandardChatBubble(msg = msg, thread = thread, store = store)
                    }
                }
            }

            if (hasAcceptedInvite) {
                item {
                    Text(
                        text = buildAnnotatedString {
                            append("For detailed timetable information, please visit the '")
                            withStyle(SpanStyle(color = SkillCircleColors.CoralOrange, fontWeight = FontWeight.SemiBold)) {
                                append("Timetable")
                            }
                            append("' section located in the ")
                            withStyle(SpanStyle(color = SkillCircleColors.CoralOrange, fontWeight = FontWeight.SemiBold)) {
                                append("MENU")
                            }
                            append(" on our ")
                            withStyle(SpanStyle(color = SkillCircleColors.CoralOrange, fontWeight = FontWeight.SemiBold)) {
                                append("HOMEPAGE")
                            }
                            append(". You'll find comprehensive details of all the scheduled classes and their respective timings there. Explore it now to plan your classes effectively")
                        },
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        textAlign = TextAlign.Center,
                        color = SkillCircleColors.InkBlack,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clickable { store.navigate(AppRoute.TimeTable) }
                    )
                }
            }
        }

        if (showEmojiTray) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SkillCircleColors.PastelYellow)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf("👋", "🎸", "🎨", "📅", "✨", "🙌", "🔥").forEach { emoji ->
                    Text(
                        text = emoji,
                        fontSize = 22.sp,
                        modifier = Modifier.clickable { messageInput += emoji }
                    )
                }
            }
        }

        // Bottom Composer Card matching Messaging-1.svg
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 24.dp, max = 96.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 12.dp)
                ) {
                    if (messageInput.isEmpty()) {
                        Text(
                            text = "Type your message here...",
                            color = Color(0xFF7D7B74),
                            fontSize = 15.sp
                        )
                    }
                    BasicTextField(
                        value = messageInput,
                        onValueChange = { messageInput = it },
                        textStyle = TextStyle(color = SkillCircleColors.InkBlack, fontSize = 15.sp),
                        cursorBrush = SolidColor(SkillCircleColors.EspressoButton),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focusState ->
                                isInputFocused = focusState.isFocused
                                if (focusState.isFocused && totalItemCount > 0) {
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(totalItemCount - 1)
                                    }
                                }
                            }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.White,
                        shadowElevation = 2.dp,
                        border = BorderStroke(1.dp, Color(0xFFD9D9D9)),
                        modifier = Modifier.size(28.dp).clickable {
                            store.sendScheduleInviteMessage(thread.id)
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("+", fontSize = 18.sp, color = Color(0xFF8C8C8C))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "☺",
                        fontSize = 21.sp,
                        color = Color(0xFF777777),
                        modifier = Modifier.clickable { showEmojiTray = !showEmojiTray }
                    )
                    Spacer(Modifier.width(12.dp))
                    PaperclipIcon(
                        size = 19.dp,
                        modifier = Modifier.clickable {
                            store.sendChatMessage(thread.id, "Shared my SkillCircle syllabus & notes 📎")
                        }
                    )
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(SkillCircleColors.AcceptYellow)
                            .clickable {
                                store.sendChatMessage(thread.id, "🎤 Voice note: Excited for our upcoming session!")
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        MicIcon(tint = SkillCircleColors.InkBlack, size = 16.dp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = {
                            store.sendChatMessage(thread.id, messageInput)
                            messageInput = ""
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SkillCircleColors.AcceptYellow,
                            contentColor = SkillCircleColors.InkBlack
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("Send Now", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showCreateCommunityDialog) {
        AlertDialog(
            onDismissRequest = { showCreateCommunityDialog = false },
            containerColor = SkillCircleColors.CreamLight,
            title = { Text("Create Community", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedAuthField(
                        value = newCommunityName,
                        onValueChange = { newCommunityName = it },
                        placeholder = "Community Name"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SeedData.communityCategories.take(3).forEach { cat ->
                            val sel = newCommunityCategory == cat
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (sel) SkillCircleColors.EspressoButton else SkillCircleColors.PastelYellow,
                                modifier = Modifier.clickable { newCommunityCategory = cat }
                            ) {
                                Text(
                                    cat.take(8),
                                    fontSize = 10.sp,
                                    color = if (sel) Color.White else SkillCircleColors.InkBlack,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    store.createCommunity(newCommunityName, newCommunityCategory)
                    newCommunityName = ""
                    showCreateCommunityDialog = false
                }) { Text("Create", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateCommunityDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddCommunityDialog) {
        AlertDialog(
            onDismissRequest = { showAddCommunityDialog = false },
            containerColor = SkillCircleColors.CreamLight,
            title = { Text("Add ${thread.title} to Community", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    store.communities.take(5).forEach { group ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SkillCircleColors.PastelYellow,
                            modifier = Modifier.fillMaxWidth().clickable {
                                showAddCommunityDialog = false
                                store.showToast("Invited ${thread.title} to ${group.name}")
                            }
                        ) {
                            Text(
                                text = "${group.name} (${group.category})",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddCommunityDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun WelcomeChatCard(text: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "🌟 Welcome to SkillCircle! 🌟",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = SkillCircleColors.InkBlack
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = text.removePrefix("Welcome to SkillCircle! ").trim(),
            fontSize = 12.sp,
            lineHeight = 17.sp,
            textAlign = TextAlign.Center,
            color = SkillCircleColors.InkBlack
        )
    }
}

@Composable
private fun StandardChatBubble(
    msg: ChatMessage,
    thread: ChatThread,
    store: SkillCircleStore
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (msg.senderIsMe) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!msg.senderIsMe) {
            Image(
                painter = painterResource(thread.avatar),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(28.dp).clip(CircleShape)
            )
            Spacer(Modifier.width(8.dp))
        }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (msg.senderIsMe) Color.White else SkillCircleColors.CardYellow,
            shadowElevation = 2.dp
        ) {
            Text(
                text = msg.text,
                fontSize = 14.sp,
                color = SkillCircleColors.InkBlack,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
        if (msg.senderIsMe) {
            Spacer(Modifier.width(8.dp))
            UserAvatarImage(profile = store.userProfile, size = 28.dp)
        }
    }
}

@Composable
private fun ScheduleInviteBubble(
    msg: ChatMessage,
    thread: ChatThread,
    store: SkillCircleStore,
    onTapToSchedule: () -> Unit
) {
    val isIncomingAccepted = !msg.senderIsMe && msg.scheduleInviteState == ScheduleInviteState.ACCEPTED
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isIncomingAccepted) Arrangement.Start else Arrangement.End,
        verticalAlignment = Alignment.Bottom
    ) {
        if (isIncomingAccepted) {
            Image(
                painter = painterResource(thread.avatar),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(28.dp).clip(CircleShape)
            )
            Spacer(Modifier.width(8.dp))
        }
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 5.dp,
            modifier = Modifier.fillMaxWidth(0.76f)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = msg.text,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    color = SkillCircleColors.InkBlack
                )
                Spacer(Modifier.height(10.dp))
                if (msg.scheduleInviteState == ScheduleInviteState.ACCEPTED) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(SkillCircleColors.UnswapGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "ACCEPTED",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFFFFCA08), Color(0xFFB48C48))
                                )
                            )
                            .clickable(onClick = onTapToSchedule),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Tap To Schedule",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }
        if (!isIncomingAccepted) {
            Spacer(Modifier.width(8.dp))
            UserAvatarImage(profile = store.userProfile, size = 28.dp)
        }
    }
}
