package com.skillcircle.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skillcircle.data.SeedData
import com.skillcircle.model.AppRoute
import com.skillcircle.model.CommunityGroup
import com.skillcircle.model.SwapStatus
import com.skillcircle.model.SwapTab
import com.skillcircle.state.SkillCircleStore
import com.skillcircle.theme.SkillCircleColors
import com.skillcircle.ui.components.BronzeTopBar
import com.skillcircle.ui.components.FilterMentorsDialog
import com.skillcircle.ui.components.FilterPillButton
import com.skillcircle.ui.components.MentorListCard
import com.skillcircle.ui.components.OverlappingAvatars
import com.skillcircle.ui.icons.BackArrowIcon
import com.skillcircle.ui.icons.ExclamationHexIcon
import com.skillcircle.ui.icons.MicIcon
import com.skillcircle.ui.icons.SearchLensIcon

@Composable
fun CommunityScreen(store: SkillCircleStore, initialCategory: String) {
    var searchQuery by remember(initialCategory) { mutableStateOf(initialCategory) }
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory.uppercase()) }
    var joinedOnlyFilter by remember { mutableStateOf(false) }

    val showingResults = selectedCategory.isNotBlank() || searchQuery.isNotBlank() || joinedOnlyFilter

    val visibleCommunities = remember(
        searchQuery,
        selectedCategory,
        joinedOnlyFilter,
        store.communities.toList()
    ) {
        store.communities.filter { group ->
            val q = searchQuery.trim().lowercase()
            val matchesCat = selectedCategory.isBlank() ||
                group.category.equals(selectedCategory, ignoreCase = true) ||
                group.category.lowercase().contains(q)
            val matchesQuery = q.isEmpty() ||
                group.name.lowercase().contains(q) ||
                group.category.lowercase().contains(q) ||
                group.description.lowercase().contains(q)
            val matchesJoined = !joinedOnlyFilter || group.joined
            (matchesCat || (q.isNotEmpty() && matchesQuery)) && matchesJoined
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
                    modifier = Modifier.clickable {
                        if (showingResults) {
                            selectedCategory = ""
                            searchQuery = ""
                            joinedOnlyFilter = false
                        } else {
                            store.navigateBack()
                        }
                    }
                )
            },
            center = {
                Text(
                    text = "Community",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
            }
        )

        // White Search Sub-bar matching Community.svg & Community-1.svg
        Surface(
            color = Color.White,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SearchLensIcon(
                    tint = SkillCircleColors.InkBlack,
                    size = 22.dp,
                    modifier = Modifier.clickable {
                        if (searchQuery.isBlank()) selectedCategory = "GRAPHIC DESIGNER"
                    }
                )
                Spacer(Modifier.width(14.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(SkillCircleColors.GrayPill)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search here!",
                            color = Color(0xFF6B6860),
                            fontSize = 15.sp
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                            if (it.isBlank()) selectedCategory = ""
                        },
                        singleLine = true,
                        textStyle = TextStyle(color = SkillCircleColors.InkBlack, fontSize = 15.sp),
                        cursorBrush = SolidColor(SkillCircleColors.EspressoButton),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.width(12.dp))
                Surface(
                    shape = CircleShape,
                    color = SkillCircleColors.AcceptYellow,
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(36.dp).clickable {
                        searchQuery = "Graphic Designer"
                        selectedCategory = "GRAPHIC DESIGNER"
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MicIcon(tint = SkillCircleColors.InkBlack, size = 18.dp)
                    }
                }
            }
        }

        if (!showingResults) {
            // Community.svg Most Searched categories
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Most Searched",
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.InkNavy
                    )
                    FilterPillButton(
                        activeCount = if (joinedOnlyFilter) 1 else 0,
                        onClick = { joinedOnlyFilter = !joinedOnlyFilter }
                    )
                }

                SeedData.communityCategories.forEach { category ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(2.2.dp, SkillCircleColors.BorderYellow),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(62.dp)
                            .clickable {
                                selectedCategory = category
                                searchQuery = category.lowercase()
                                    .split(" ")
                                    .joinToString(" ") { word ->
                                        word.replaceFirstChar { it.uppercaseChar() }
                                    }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = category,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.6.sp,
                                color = SkillCircleColors.InkBlack
                            )
                        }
                    }
                }
            }
        } else {
            // Community-1.svg Results
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Results",
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF3E4552)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = SkillCircleColors.PastelYellow,
                            modifier = Modifier.clickable {
                                selectedCategory = ""
                                searchQuery = ""
                                joinedOnlyFilter = false
                            }
                        ) {
                            Text(
                                text = "CATEGORIES",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SkillCircleColors.EspressoButton,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                        FilterPillButton(
                            activeCount = if (joinedOnlyFilter) 1 else 0,
                            onClick = { joinedOnlyFilter = !joinedOnlyFilter }
                        )
                    }
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(visibleCommunities, key = { it.id }) { group ->
                        CommunityGroupCard(
                            group = group,
                            onJoinToggle = { store.toggleJoinCommunity(group.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommunityGroupCard(
    group: CommunityGroup,
    onJoinToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SkillCircleColors.CardYellow,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = group.name,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Medium,
                    color = SkillCircleColors.InkBlack,
                    modifier = Modifier.weight(1f)
                )
                Column(horizontalAlignment = Alignment.End) {
                    if (group.badgeCountLabel != null) {
                        Text(
                            text = group.badgeCountLabel,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = SkillCircleColors.InkBlack
                        )
                    }
                    OverlappingAvatars(avatars = group.memberAvatars, avatarSize = 24.dp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = group.description,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = SkillCircleColors.InkBlack
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onJoinToggle,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (group.joined) SkillCircleColors.UnswapGreen else SkillCircleColors.EspressoButton,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 16.dp),
                modifier = Modifier.fillMaxWidth().height(42.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (group.joined) "Requested ✓" else "Ask to Join",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    Text(
                        text = group.memberCountLabel,
                        fontSize = 9.sp,
                        color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.align(Alignment.BottomEnd)
                    )
                }
            }
        }
    }
}

@Composable
fun SwapScreen(store: SkillCircleStore, initialTab: SwapTab) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var sendStatusFilter by remember { mutableStateOf<SwapStatus?>(null) }
    var showStatusMenu by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }

    val sendEntries = remember(
        store.swaps.toList(),
        sendStatusFilter,
        store.minExperienceFilter,
        store.minRatingFilter
    ) {
        store.swaps.filter { entry ->
            if (!entry.isSentByMe) return@filter false
            val mentor = store.getMentor(entry.mentorId) ?: return@filter false
            val matchesStatus = sendStatusFilter == null || entry.status == sendStatusFilter
            val matchesExp = mentor.experienceYears >= store.minExperienceFilter
            val matchesRating = mentor.rating >= store.minRatingFilter
            matchesStatus && matchesExp && matchesRating
        }
    }

    val receivedEntries = remember(
        store.swaps.toList(),
        store.minExperienceFilter,
        store.minRatingFilter
    ) {
        store.swaps.filter { entry ->
            if (entry.isSentByMe) return@filter false
            val mentor = store.getMentor(entry.mentorId) ?: return@filter false
            mentor.experienceYears >= store.minExperienceFilter &&
                mentor.rating >= store.minRatingFilter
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
                    text = "SWAP",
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

        // SEND / RECEIVED Tab Header
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
                SwapTabHeader(
                    title = "SEND",
                    selected = activeTab == SwapTab.SEND,
                    onClick = { activeTab = SwapTab.SEND },
                    modifier = Modifier.weight(1f)
                )
                SwapTabHeader(
                    title = "RECEIVED",
                    selected = activeTab == SwapTab.RECEIVED,
                    onClick = { activeTab = SwapTab.RECEIVED },
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(color = SkillCircleColors.DividerLight, thickness = 1.dp)
        }

        // Controls row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterPillButton(
                    activeCount = (if (store.minExperienceFilter > 0) 1 else 0) +
                        (if (store.minRatingFilter > 0f) 1 else 0),
                    onClick = { showFilterDialog = true }
                )
                if (activeTab == SwapTab.SEND && sendStatusFilter != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SkillCircleColors.CardYellow,
                        modifier = Modifier.clickable { sendStatusFilter = null }
                    ) {
                        Text(
                            text = "${sendStatusFilter?.label} ✕",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (activeTab == SwapTab.SEND) {
                Box {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (showStatusMenu) SkillCircleColors.CardYellow else Color.Transparent)
                            .clickable { showStatusMenu = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "⋮",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = SkillCircleColors.BronzeBar
                        )
                    }
                    DropdownMenu(
                        expanded = showStatusMenu,
                        onDismissRequest = { showStatusMenu = false },
                        modifier = Modifier
                            .background(SkillCircleColors.PastelYellow)
                            .border(1.2.dp, SkillCircleColors.InkBlack, RoundedCornerShape(6.dp))
                    ) {
                        val items = listOf(
                            null to "All",
                            SwapStatus.SEEN to "Seen",
                            SwapStatus.ACCEPTED to "Accepted",
                            SwapStatus.DECLINED to "Declined"
                        )
                        items.forEachIndexed { idx, (statusVal, label) ->
                            val isSelected = sendStatusFilter == statusVal
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = label,
                                        fontSize = 14.sp,
                                        textDecoration = if (isSelected) TextDecoration.Underline else TextDecoration.None,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = SkillCircleColors.InkBlack,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                },
                                onClick = {
                                    sendStatusFilter = statusVal
                                    showStatusMenu = false
                                }
                            )
                            if (idx < items.lastIndex) {
                                HorizontalDivider(color = SkillCircleColors.InkBlack, thickness = 0.8.dp)
                            }
                        }
                    }
                }
            }
        }

        if (activeTab == SwapTab.SEND) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(sendEntries, key = { it.id }) { entry ->
                    val mentor = store.getMentor(entry.mentorId) ?: return@items
                    MentorListCard(
                        mentor = mentor,
                        isBookmarked = store.isMentorBookmarked(mentor.id),
                        primaryButtonText = "UNSWAP",
                        primaryButtonColor = SkillCircleColors.UnswapGreen,
                        cardBackground = SkillCircleColors.CardYellow,
                        onCardClick = { store.navigate(AppRoute.MentorProfile(mentor.id, mentor.role)) },
                        onBookmarkClick = { store.toggleMentorBookmark(mentor.id) },
                        onPrimaryClick = { store.unswap(entry.id) }
                    )
                }

                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ExclamationHexIcon(size = 22.dp)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = buildAnnotatedString {
                                append("The Response of the person will be notified to you your provided ")
                                withStyle(SpanStyle(color = SkillCircleColors.CoralOrange, fontWeight = FontWeight.Medium)) {
                                    append("gmail")
                                }
                                append(" account for more information\nContact on ")
                                withStyle(SpanStyle(color = SkillCircleColors.CoralOrange, fontWeight = FontWeight.Medium)) {
                                    append("Help and Support")
                                }
                                append(" .")
                            },
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            textAlign = TextAlign.Center,
                            color = SkillCircleColors.InkBlack,
                            modifier = Modifier
                                .padding(horizontal = 24.dp)
                                .clickable { store.showHelpDialog = true }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(receivedEntries, key = { it.id }) { entry ->
                    val mentor = store.getMentor(entry.mentorId) ?: return@items
                    val accepted = entry.status == SwapStatus.ACCEPTED
                    MentorListCard(
                        mentor = mentor,
                        isBookmarked = store.isMentorBookmarked(mentor.id),
                        primaryButtonText = if (accepted) "MESSAGE" else "ACCEPT",
                        primaryButtonColor = if (accepted) SkillCircleColors.UnswapGreen else SkillCircleColors.AcceptYellow,
                        primaryButtonTextColor = if (accepted) Color.White else SkillCircleColors.InkBlack,
                        secondaryButtonText = if (accepted) null else "DELETE",
                        secondaryButtonColor = Color(0xFF9E9E9E),
                        secondaryButtonTextColor = SkillCircleColors.InkBlack,
                        cardBackground = Color.White,
                        onCardClick = { store.navigate(AppRoute.MentorProfile(mentor.id, mentor.role)) },
                        onBookmarkClick = { store.toggleMentorBookmark(mentor.id) },
                        onPrimaryClick = {
                            if (accepted) {
                                store.openChatWithMentor(mentor)
                            } else {
                                store.acceptReceivedSwap(entry.id)
                            }
                        },
                        onSecondaryClick = if (accepted) null else {
                            { store.declineReceivedSwap(entry.id) }
                        }
                    )
                }
            }
        }
    }

    if (showFilterDialog) {
        FilterMentorsDialog(
            minExperience = store.minExperienceFilter,
            minRating = store.minRatingFilter,
            onApply = { exp, rating ->
                store.minExperienceFilter = exp
                store.minRatingFilter = rating
                showFilterDialog = false
            },
            onDismiss = { showFilterDialog = false }
        )
    }
}

@Composable
private fun SwapTabHeader(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = if (selected) SkillCircleColors.InkBlack else Color(0xFF837D6A)
        )
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .height(3.dp)
                .background(if (selected) SkillCircleColors.AcceptYellow else Color.Transparent)
        )
    }
}
