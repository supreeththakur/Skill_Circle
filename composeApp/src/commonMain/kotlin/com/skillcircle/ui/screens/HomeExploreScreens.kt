package com.skillcircle.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skillcircle.backend.BackendStatus
import com.skillcircle.model.AppRoute
import com.skillcircle.model.Course
import com.skillcircle.model.ExploreArticle
import com.skillcircle.model.Mentor
import com.skillcircle.resources.Res
import com.skillcircle.resources.avatar_group_1
import com.skillcircle.resources.avatar_group_2
import com.skillcircle.resources.avatar_group_3
import com.skillcircle.resources.ic_medal_ribbon
import com.skillcircle.state.SkillCircleStore
import com.skillcircle.theme.SkillCircleColors
import com.skillcircle.ui.components.BronzeTopBar
import com.skillcircle.ui.components.EspressoButton
import com.skillcircle.ui.components.FilterMentorsDialog
import com.skillcircle.ui.components.FilterPillButton
import com.skillcircle.ui.components.MentorListCard
import com.skillcircle.ui.components.OverlappingAvatars
import com.skillcircle.ui.icons.BackArrowIcon
import com.skillcircle.ui.icons.BookmarkRibbonIcon
import com.skillcircle.ui.icons.ChatBubbleOutlineIcon
import com.skillcircle.ui.icons.CrownBadgeIcon
import com.skillcircle.ui.icons.ExclamationHexIcon
import com.skillcircle.ui.icons.HamburgerMenuIcon
import com.skillcircle.ui.icons.HeartOutlineIcon
import com.skillcircle.ui.icons.MicIcon
import com.skillcircle.ui.icons.SearchLensIcon
import com.skillcircle.ui.icons.SwapArrowsIcon
import org.jetbrains.compose.resources.painterResource

@Composable
fun HomeScreen(store: SkillCircleStore) {
    var showAllCourses by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkillCircleColors.CreamBg)
    ) {
        BronzeTopBar(
            leading = {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable { store.isDrawerOpen = true },
                    contentAlignment = Alignment.Center
                ) {
                    HamburgerMenuIcon(tint = Color.White, size = 25.dp)
                }
            },
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SearchLensIcon(
                        tint = Color.White,
                        size = 24.dp,
                        modifier = Modifier.clickable { store.navigate(AppRoute.Search()) }
                    )
                    CrownBadgeIcon(
                        size = 26.dp,
                        modifier = Modifier.clickable { store.navigate(AppRoute.Premium) }
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 22.dp)
        ) {
            Text(
                text = "Swap, learn, grow",
                fontSize = 31.sp,
                fontWeight = FontWeight.Medium,
                color = SkillCircleColors.InkNavy
            )

            Spacer(Modifier.height(18.dp))

            // Most Collaborated Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SkillCircleColors.CardYellow,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        store.navigate(AppRoute.Search(initialQuery = "", showResultsImmediately = true))
                    }
            ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Most Collaborated",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            textDecoration = TextDecoration.Underline,
                            color = SkillCircleColors.InkBlack
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OverlappingAvatars(
                                avatars = listOf(
                                    Res.drawable.avatar_group_1,
                                    Res.drawable.avatar_group_2,
                                    Res.drawable.avatar_group_3
                                ),
                                avatarSize = 24.dp
                            )
                            Text(
                                text = "100 +",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SkillCircleColors.InkBlack
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Discover the most accomplished and influential professionals",
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                        color = SkillCircleColors.InkBlack
                    )
                    Spacer(Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                HeartOutlineIcon(size = 18.dp)
                                Spacer(Modifier.width(5.dp))
                                Text("20k+", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SwapArrowsIcon(tint = SkillCircleColors.InkBlack, size = 18.dp)
                                Spacer(Modifier.width(5.dp))
                                Text("500+", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ChatBubbleOutlineIcon(size = 18.dp)
                                Spacer(Modifier.width(5.dp))
                                Text("1k+", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                        Text(
                            text = "See more",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = TextDecoration.Underline,
                            color = SkillCircleColors.InkBlack
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "Free Learning",
                    fontSize = 29.sp,
                    fontWeight = FontWeight.Medium,
                    color = SkillCircleColors.InkNavy
                )
                Text(
                    text = if (showAllCourses) "Show less" else "See more",
                    fontSize = 16.sp,
                    textDecoration = TextDecoration.Underline,
                    color = SkillCircleColors.InkNavy,
                    modifier = Modifier.clickable { showAllCourses = !showAllCourses }
                )
            }

            Spacer(Modifier.height(16.dp))

            if (store.backendStatus == BackendStatus.ERROR && store.lastBackendError != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFFEDE6),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = store.lastBackendError ?: "Supabase sync error",
                            fontSize = 12.sp,
                            color = SkillCircleColors.BadgeRed,
                            modifier = Modifier.weight(1f).padding(end = 10.dp)
                        )
                        Text(
                            text = "Retry",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = SkillCircleColors.EspressoButton,
                            modifier = Modifier.clickable { store.retryBackendSync() }
                        )
                    }
                }
            }

            val displayedCourses = if (showAllCourses) store.courses else store.courses.take(2)
            if (displayedCourses.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SkillCircleColors.CreamLight,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (store.backendStatus == BackendStatus.CONNECTING) {
                            "Loading courses from Supabase..."
                        } else {
                            "No courses synced yet. Ensure supabase/schema.sql has been executed in Supabase SQL Editor."
                        },
                        fontSize = 13.sp,
                        color = Color(0xFF4F4B41),
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            displayedCourses.forEach { course ->
                FreeLearningCourseCard(
                    course = course,
                    isBookmarked = store.isCourseBookmarked(course.id),
                    onClick = { store.selectedCourseModal = course },
                    onBookmark = { store.toggleCourseBookmark(course.id) }
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun FreeLearningCourseCard(
    course: Course,
    isBookmarked: Boolean,
    onClick: () -> Unit,
    onBookmark: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        border = BorderStroke(6.dp, SkillCircleColors.CardYellow),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SkillCircleColors.CardYellow)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Image(
                    painter = painterResource(course.thumbnail),
                    contentDescription = course.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            }
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = course.studentsLabel,
                        fontSize = 13.sp,
                        color = Color(0xFF4F4C44)
                    )
                    Text(
                        text = course.durationLabel,
                        fontSize = 13.sp,
                        color = Color(0xFF4F4C44)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = course.title,
                    fontSize = 19.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SkillCircleColors.InkNavy
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "-  ${course.instructor}",
                        fontSize = 13.sp,
                        color = Color(0xFF4F4C44)
                    )
                    BookmarkRibbonIcon(
                        filled = isBookmarked,
                        tint = SkillCircleColors.InkBlack,
                        size = 20.dp,
                        modifier = Modifier.clickable(onClick = onBookmark).padding(2.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchExploreScreen(
    store: SkillCircleStore,
    initialQuery: String,
    showResultsImmediately: Boolean
) {
    var query by remember(initialQuery) { mutableStateOf(initialQuery) }
    var showingResults by remember(initialQuery, showResultsImmediately) {
        mutableStateOf(showResultsImmediately || initialQuery.isNotBlank())
    }
    var showFilterDialog by remember { mutableStateOf(false) }
    var showVoiceSheet by remember { mutableStateOf(false) }

    val filteredMentors = remember(
        query,
        store.minExperienceFilter,
        store.minRatingFilter,
        store.mentors
    ) {
        store.mentors.filter { m ->
            val q = query.trim().lowercase()
            val matchesText = q.isEmpty() ||
                m.name.lowercase().contains(q) ||
                m.role.lowercase().contains(q) ||
                m.categoryTags.any { it.lowercase().contains(q) }
            val matchesExp = m.experienceYears >= store.minExperienceFilter
            val matchesRating = m.rating >= store.minRatingFilter
            matchesText && matchesExp && matchesRating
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(SkillCircleColors.CreamBg),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search here!",
                                color = Color(0xFF756C54),
                                fontSize = 15.sp
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = {
                                query = it
                                showingResults = it.isNotBlank() || showResultsImmediately
                            },
                            singleLine = true,
                            textStyle = TextStyle(color = SkillCircleColors.InkBlack, fontSize = 15.sp),
                            cursorBrush = SolidColor(SkillCircleColors.EspressoButton),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (query.isNotEmpty() || showingResults) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(28.dp)
                                .background(SkillCircleColors.InkBlack)
                        )
                        Box(
                            modifier = Modifier
                                .width(48.dp)
                                .height(40.dp)
                                .clickable { showingResults = true },
                            contentAlignment = Alignment.Center
                        ) {
                            SearchLensIcon(tint = SkillCircleColors.InkBlack, size = 20.dp)
                        }
                    }
                }
            },
            trailing = {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(SkillCircleColors.CreamBg)
                        .clickable { showVoiceSheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    MicIcon(tint = SkillCircleColors.InkBlack, size = 18.dp)
                }
            }
        )

        if (!showingResults && query.isBlank()) {
            // Explore view (Search.svg)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Explore !",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.InkNavy
                    )
                    Text(
                        text = "Browse All Mentors",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SkillCircleColors.EspressoButton,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier.clickable { showingResults = true }
                    )
                }

                // Quick skill tags to jump directly to Musician search etc.
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("Musician", "Designer", "Coder", "Fitness Coach", "Dancer")) { tag ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = SkillCircleColors.PastelYellow,
                            border = BorderStroke(1.dp, SkillCircleColors.BorderYellow),
                            modifier = Modifier.clickable {
                                query = tag
                                showingResults = true
                            }
                        ) {
                            Text(
                                text = tag,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SkillCircleColors.InkBlack,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                val featured = store.articles.first()
                FeaturedArticleCard(
                    article = featured,
                    onReadMore = { store.selectedArticleModal = featured }
                )

                val secondary = store.articles[1]
                SecondaryArticleCard(
                    article = secondary,
                    onClick = { store.selectedArticleModal = secondary }
                )
            }
        } else {
            // Search Results (Musician search.svg)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (query.isNotBlank()) {
                        Text(
                            text = "${filteredMentors.size} result(s) for \"$query\"",
                            fontSize = 13.sp,
                            color = SkillCircleColors.MutedGrayText
                        )
                    } else {
                        Text(
                            text = "Top Mentors (${filteredMentors.size})",
                            fontSize = 13.sp,
                            color = SkillCircleColors.MutedGrayText
                        )
                    }
                    val activeFilters = (if (store.minExperienceFilter > 0) 1 else 0) +
                        (if (store.minRatingFilter > 0f) 1 else 0)
                    FilterPillButton(
                        activeCount = activeFilters,
                        onClick = { showFilterDialog = true }
                    )
                }

                if (filteredMentors.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("No mentors match \"$query\"", fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(10.dp))
                            EspressoButton(
                                text = "Show All Mentors",
                                onClick = {
                                    query = ""
                                    store.minExperienceFilter = 0
                                    store.minRatingFilter = 0f
                                }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 22.dp)
                    ) {
                        items(filteredMentors, key = { it.id }) { mentor ->
                            val sent = store.hasSentSwapTo(mentor.id)
                            MentorListCard(
                                mentor = mentor,
                                isBookmarked = store.isMentorBookmarked(mentor.id),
                                primaryButtonText = if (sent) "UNSWAP" else "SWAP",
                                primaryButtonColor = if (sent) SkillCircleColors.UnswapGreen else SkillCircleColors.EspressoButton,
                                onCardClick = {
                                    store.navigate(
                                        AppRoute.MentorProfile(
                                            mentorId = mentor.id,
                                            searchContext = query.ifBlank { mentor.role }
                                        )
                                    )
                                },
                                onBookmarkClick = { store.toggleMentorBookmark(mentor.id) },
                                onPrimaryClick = { store.toggleSendSwap(mentor.id) }
                            )
                        }
                    }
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

    if (showVoiceSheet) {
        AlertDialog(
            onDismissRequest = { showVoiceSheet = false },
            containerColor = SkillCircleColors.CreamLight,
            title = { Text("Voice Skill Search", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Tap a spoken query suggestion to search instantly:", fontSize = 13.sp)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Musician", "Designer", "Coder", "Fitness Coach", "Dancer", "Stock Trader").forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SkillCircleColors.CardYellow,
                                modifier = Modifier.clickable {
                                    query = item
                                    showingResults = true
                                    showVoiceSheet = false
                                }
                            ) {
                                Text(
                                    item,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showVoiceSheet = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun FeaturedArticleCard(
    article: ExploreArticle,
    onReadMore: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SkillCircleColors.CardYellow,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onReadMore)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Image(
                painter = painterResource(article.coverImage),
                contentDescription = article.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = article.title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = SkillCircleColors.InkBlack
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = article.excerpt,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = SkillCircleColors.InkBlack
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (article.authorAvatar != null) {
                        Image(
                            painter = painterResource(article.authorAvatar),
                            contentDescription = article.authorName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(34.dp).clip(CircleShape)
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(
                        text = article.authorName ?: "",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.InkBlack
                    )
                }
                Text(
                    text = "Read More",
                    fontSize = 14.sp,
                    textDecoration = TextDecoration.Underline,
                    color = SkillCircleColors.InkBlack
                )
            }
        }
    }
}

@Composable
private fun SecondaryArticleCard(
    article: ExploreArticle,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SkillCircleColors.CardYellow,
        shadowElevation = 5.dp,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(article.coverImage),
                contentDescription = article.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 112.dp, height = 104.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = article.title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = SkillCircleColors.InkBlack
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = article.excerpt,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    color = Color(0xFF332D1B)
                )
            }
        }
    }
}

@Composable
fun MentorProfileScreen(
    store: SkillCircleStore,
    mentorId: String,
    searchContext: String
) {
    val mentor: Mentor? = store.getMentor(mentorId) ?: store.mentors.firstOrNull()
    if (mentor == null) {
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
                    Text("Mentor Profile", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                }
            )
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("Mentor data is syncing from Supabase...", fontSize = 14.sp, color = Color(0xFF5D5748))
            }
        }
        return
    }
    val sent = store.hasSentSwapTo(mentor.id)
    val bookmarked = store.isMentorBookmarked(mentor.id)
    val uriHandler = LocalUriHandler.current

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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .background(SkillCircleColors.CreamBg)
                        .clickable {
                            store.navigate(AppRoute.Search(initialQuery = searchContext, showResultsImmediately = true))
                        }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = searchContext.ifBlank { mentor.role },
                        fontSize = 16.sp,
                        color = SkillCircleColors.InkBlack
                    )
                }
            },
            trailing = {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(SkillCircleColors.CreamBg)
                        .clickable {
                            store.navigate(AppRoute.Search(initialQuery = mentor.role, showResultsImmediately = true))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    MicIcon(tint = SkillCircleColors.InkBlack, size = 18.dp)
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Image(
                            painter = painterResource(mentor.avatar),
                            contentDescription = mentor.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(102.dp).clip(CircleShape)
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = mentor.name,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = SkillCircleColors.InkBlack,
                                    modifier = Modifier.weight(1f)
                                )
                                BookmarkRibbonIcon(
                                    filled = bookmarked,
                                    tint = SkillCircleColors.InkBlack,
                                    size = 20.dp,
                                    modifier = Modifier.clickable { store.toggleMentorBookmark(mentor.id) }
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                HeartOutlineIcon(size = 16.dp)
                                Spacer(Modifier.width(5.dp))
                                Text(mentor.likesLabel, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(SkillCircleColors.BorderYellow)
                                )
                                Spacer(Modifier.width(8.dp))
                                SwapArrowsIcon(tint = SkillCircleColors.InkBlack, size = 16.dp)
                                Spacer(Modifier.width(5.dp))
                                Text(mentor.swapsLabel, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { store.toggleSendSwap(mentor.id) },
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (sent) SkillCircleColors.UnswapGreen else SkillCircleColors.EspressoButton,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.fillMaxWidth().height(34.dp)
                            ) {
                                Text(
                                    text = if (sent) "UNSWAP" else "S W A P",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.sp
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { store.openChatWithMentor(mentor) },
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SkillCircleColors.ButtonGray,
                                    contentColor = SkillCircleColors.InkBlack
                                ),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.fillMaxWidth().height(34.dp)
                            ) {
                                Text(
                                    text = "M E S S A G E",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(26.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("About", fontSize = 24.sp, color = SkillCircleColors.InkNavy)
                        Spacer(Modifier.width(10.dp))
                        ExclamationHexIcon(size = 20.dp)
                    }
                    Spacer(Modifier.height(12.dp))
                    ProfileContactRow("📞", mentor.phone)
                    Spacer(Modifier.height(8.dp))
                    ProfileContactRow("💬", mentor.email)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🔗", fontSize = 14.sp)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = mentor.linkedInUrl,
                            fontSize = 14.sp,
                            color = SkillCircleColors.LinkBlue,
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier.clickable {
                                runCatching { uriHandler.openUri(mentor.linkedInUrl) }
                            }
                        )
                    }

                    Spacer(Modifier.height(26.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Description", fontSize = 24.sp, color = SkillCircleColors.InkNavy)
                        Spacer(Modifier.width(10.dp))
                        ExclamationHexIcon(size = 20.dp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = mentor.description,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = SkillCircleColors.InkBlack
                    )

                    Spacer(Modifier.height(24.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Achievements", fontSize = 24.sp, color = SkillCircleColors.InkNavy)
                        Spacer(Modifier.width(8.dp))
                        Image(
                            painter = painterResource(Res.drawable.ic_medal_ribbon),
                            contentDescription = null,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    mentor.achievements.forEach { ach ->
                        Row(modifier = Modifier.padding(vertical = 3.dp)) {
                            Text("•  ", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(ach, fontSize = 14.sp, lineHeight = 19.sp, color = SkillCircleColors.InkBlack)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileContactRow(icon: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 14.sp)
        Spacer(Modifier.width(12.dp))
        Text(value, fontSize = 14.sp, color = SkillCircleColors.MutedGrayText)
    }
}

@Composable
fun CourseDetailDialog(
    course: Course,
    isBookmarked: Boolean,
    onBookmark: () -> Unit,
    onDismiss: () -> Unit,
    onStartLearning: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SkillCircleColors.CreamLight,
        title = {
            Text(course.title, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = SkillCircleColors.InkNavy)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(
                    painter = painterResource(course.thumbnail),
                    contentDescription = course.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(14.dp))
                )
                Text("${course.instructor} • ${course.durationLabel} • ${course.studentsLabel}", fontSize = 12.sp, color = SkillCircleColors.MutedGrayText)
                Text(course.summary, fontSize = 13.sp, lineHeight = 19.sp)
                HorizontalDivider(color = SkillCircleColors.DividerLight)
                Text("Course Modules", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                course.lessons.forEach { lesson ->
                    Text("• $lesson", fontSize = 13.sp, color = SkillCircleColors.InkBlack)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onStartLearning) {
                Text("Enroll Free", fontWeight = FontWeight.Bold, color = SkillCircleColors.EspressoButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onBookmark) {
                Text(if (isBookmarked) "Saved ✓" else "Save")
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
        containerColor = SkillCircleColors.CreamLight,
        title = {
            Text(article.title, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = SkillCircleColors.InkNavy)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(article.coverImage),
                    contentDescription = article.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(14.dp))
                )
                if (article.authorName != null) {
                    Text("By ${article.authorName}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SkillCircleColors.BronzeBar)
                }
                Text(article.fullBody, fontSize = 13.sp, lineHeight = 19.sp, color = SkillCircleColors.InkBlack)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", fontWeight = FontWeight.Bold, color = SkillCircleColors.EspressoButton)
            }
        }
    )
}
