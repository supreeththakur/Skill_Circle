package com.skillcircle.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skillcircle.data.SeedData
import com.skillcircle.model.BottomTab
import com.skillcircle.model.Mentor
import com.skillcircle.model.UserProfile
import com.skillcircle.theme.SkillCircleColors
import com.skillcircle.ui.icons.BackArrowIcon
import com.skillcircle.ui.icons.BookmarkRibbonIcon
import com.skillcircle.ui.icons.ChatBubbleOutlineIcon
import com.skillcircle.ui.icons.CrownBadgeIcon
import com.skillcircle.ui.icons.FilterFunnelIcon
import com.skillcircle.ui.icons.ForwardArrowIcon
import com.skillcircle.ui.icons.HamburgerMenuIcon
import com.skillcircle.ui.icons.HeartOutlineIcon
import com.skillcircle.ui.icons.HomeNavIcon
import com.skillcircle.ui.icons.PersonNavIcon
import com.skillcircle.ui.icons.SearchLensIcon
import com.skillcircle.ui.icons.StarNavIcon
import com.skillcircle.ui.icons.StarRatingRow
import com.skillcircle.ui.icons.StopwatchIcon
import com.skillcircle.ui.icons.SwapArrowsIcon
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

@Composable
fun BronzeTopBar(
    modifier: Modifier = Modifier,
    leading: @Composable () -> Unit = {},
    center: @Composable RowScope.() -> Unit = {},
    trailing: @Composable () -> Unit = {}
) {
    Surface(
        color = SkillCircleColors.BronzeBar,
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(64.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leading()
            Spacer(Modifier.width(12.dp))
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                content = center
            )
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun WhiteTopBar(
    title: String,
    titleColor: Color = SkillCircleColors.InkBlack,
    useMenuIcon: Boolean = false,
    onLeadingClick: () -> Unit,
    leadingTint: Color = SkillCircleColors.InkBlack,
    trailing: @Composable () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        color = SkillCircleColors.White,
        shadowElevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(62.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onLeadingClick),
                contentAlignment = Alignment.Center
            ) {
                if (useMenuIcon) {
                    HamburgerMenuIcon(tint = leadingTint, size = 24.dp)
                } else {
                    BackArrowIcon(tint = leadingTint, size = 24.dp)
                }
            }
            if (title.isNotEmpty()) {
                Spacer(Modifier.width(14.dp))
                Text(
                    text = title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium,
                    color = titleColor,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            trailing()
        }
    }
}

@Composable
fun SkillCircleBottomNavBar(
    selectedTab: BottomTab?,
    hasUnreadMessages: Boolean,
    hasPendingSwaps: Boolean,
    hasAccountBadge: Boolean,
    onSelectTab: (BottomTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SkillCircleColors.BronzeBar,
        shadowElevation = 10.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(68.dp)
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavTabItem(
                selected = selectedTab == BottomTab.HOME,
                showDot = false,
                onClick = { onSelectTab(BottomTab.HOME) }
            ) {
                HomeNavIcon(tint = Color.White, size = 25.dp)
            }
            NavTabItem(
                selected = selectedTab == BottomTab.MESSAGES,
                showDot = hasUnreadMessages,
                onClick = { onSelectTab(BottomTab.MESSAGES) }
            ) {
                StarNavIcon(tint = Color.White, size = 25.dp)
            }
            NavTabItem(
                selected = selectedTab == BottomTab.SWAP,
                showDot = hasPendingSwaps,
                onClick = { onSelectTab(BottomTab.SWAP) }
            ) {
                SwapArrowsIcon(tint = Color.White, size = 25.dp)
            }
            NavTabItem(
                selected = selectedTab == BottomTab.ACCOUNT,
                showDot = hasAccountBadge,
                onClick = { onSelectTab(BottomTab.ACCOUNT) }
            ) {
                PersonNavIcon(tint = Color.White, size = 25.dp)
            }
        }
    }
}

@Composable
private fun NavTabItem(
    selected: Boolean,
    showDot: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(CircleShape)
            .background(if (selected) SkillCircleColors.ActiveNavPill else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        icon()
        if (showDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 9.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(SkillCircleColors.BadgeRed)
            )
        }
    }
}

@Composable
fun EspressoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = SkillCircleColors.EspressoButton,
    contentColor: Color = Color.White,
    height: Dp = 50.dp,
    cornerRadius: Dp = 10.dp,
    fontSize: Int = 16
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(cornerRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
        modifier = modifier.height(height)
    ) {
        Text(
            text = text,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
fun CircularBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(38.dp)
            .shadow(3.dp, CircleShape)
            .clip(CircleShape)
            .background(SkillCircleColors.CreamBg)
            .border(1.3.dp, SkillCircleColors.InkBlack, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        BackArrowIcon(tint = SkillCircleColors.InkBlack, size = 20.dp)
    }
}

@Composable
fun FilterPillButton(
    onClick: () -> Unit,
    activeCount: Int = 0,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = SkillCircleColors.CreamLight,
        border = BorderStroke(1.dp, SkillCircleColors.BronzeBar),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterFunnelIcon(tint = SkillCircleColors.EspressoButton, size = 14.dp)
            Spacer(Modifier.width(5.dp))
            Text(
                text = if (activeCount > 0) "FILTER ($activeCount)" else "FILTER",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = SkillCircleColors.EspressoButton
            )
        }
    }
}

@Composable
fun OutlinedAuthField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(SkillCircleColors.CreamBg)
            .border(1.4.dp, SkillCircleColors.InkBlack, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = SkillCircleColors.MutedGrayText,
                        fontSize = 15.sp
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = SkillCircleColors.InkBlack,
                        fontSize = 15.sp
                    ),
                    cursorBrush = SolidColor(SkillCircleColors.EspressoButton),
                    visualTransformation = if (isPassword && !passwordVisible) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
    }
}

@Composable
fun YellowFormBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    minHeight: Dp = 48.dp,
    singleLine: Boolean = true
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(minHeight)
            .clip(RoundedCornerShape(10.dp))
            .background(SkillCircleColors.FieldYellow)
            .border(1.4.dp, SkillCircleColors.InkBlack, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                color = Color(0xFF6B6244),
                fontSize = 14.sp
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = TextStyle(
                color = SkillCircleColors.InkBlack,
                fontSize = 14.sp
            ),
            cursorBrush = SolidColor(SkillCircleColors.EspressoButton),
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun UserAvatarImage(
    profile: UserProfile,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val custom: ImageBitmap? = profile.customPrimaryBitmap
    val presetIdx = profile.primaryPhotoPresetIndex
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFFE0E0E0)),
        contentAlignment = Alignment.Center
    ) {
        when {
            custom != null -> {
                Image(
                    bitmap = custom,
                    contentDescription = profile.fullName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            presetIdx in SeedData.presetAvatars.indices -> {
                Image(
                    painter = painterResource(SeedData.presetAvatars[presetIdx].second),
                    contentDescription = profile.fullName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                PersonNavIcon(tint = Color.White, size = size * 0.62f)
            }
        }
    }
}

@Composable
fun OverlappingAvatars(
    avatars: List<DrawableResource>,
    avatarSize: Dp = 26.dp,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        avatars.take(3).forEachIndexed { idx, res ->
            Image(
                painter = painterResource(res),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .offset(x = (-6 * idx).dp)
                    .size(avatarSize)
                    .clip(CircleShape)
                    .border(1.3.dp, Color.White, CircleShape)
            )
        }
    }
}

@Composable
fun MentorListCard(
    mentor: Mentor,
    isBookmarked: Boolean,
    primaryButtonText: String,
    primaryButtonColor: Color,
    primaryButtonTextColor: Color = Color.White,
    secondaryButtonText: String? = null,
    secondaryButtonColor: Color = SkillCircleColors.ButtonGray,
    secondaryButtonTextColor: Color = SkillCircleColors.InkBlack,
    cardBackground: Color = SkillCircleColors.CardYellow,
    onCardClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onPrimaryClick: () -> Unit,
    onSecondaryClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cardBackground,
        shadowElevation = 5.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Image(
                painter = painterResource(mentor.avatar),
                contentDescription = mentor.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(98.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = mentor.name,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.InkBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    BookmarkRibbonIcon(
                        filled = isBookmarked,
                        tint = SkillCircleColors.InkBlack,
                        size = 19.dp,
                        modifier = Modifier
                            .clickable(onClick = onBookmarkClick)
                            .padding(2.dp)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(
                        text = "${mentor.role}  —  ",
                        fontSize = 14.sp,
                        color = SkillCircleColors.InkBlack
                    )
                    StarRatingRow(rating = mentor.rating, starSize = 13.dp)
                }
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Experience = ",
                        fontSize = 12.sp,
                        color = SkillCircleColors.InkBlack
                    )
                    Text(
                        text = "${mentor.experienceYears}year +",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.ExperienceGreen
                    )
                }
                Spacer(Modifier.height(7.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HeartOutlineIcon(size = 15.dp)
                        Spacer(Modifier.width(4.dp))
                        Text(mentor.likesLabel, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SwapArrowsIcon(tint = SkillCircleColors.InkBlack, size = 15.dp)
                        Spacer(Modifier.width(4.dp))
                        Text(mentor.swapsLabel, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ChatBubbleOutlineIcon(size = 15.dp)
                        Spacer(Modifier.width(4.dp))
                        Text("${mentor.reviewsCount}", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onPrimaryClick,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryButtonColor,
                        contentColor = primaryButtonTextColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) {
                    Text(
                        text = primaryButtonText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    )
                }
                if (secondaryButtonText != null && onSecondaryClick != null) {
                    Spacer(Modifier.height(7.dp))
                    Button(
                        onClick = onSecondaryClick,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = secondaryButtonColor,
                            contentColor = secondaryButtonTextColor
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) {
                        Text(
                            text = secondaryButtonText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SkillCircleCalendarCard(
    monthIndex: Int,
    year: Int,
    selectedDay: Int,
    highlightedDays: Set<Int> = emptySet(),
    backgroundColor: Color = SkillCircleColors.White,
    selectedIsCoralGradient: Boolean = true,
    showYearInTitle: Boolean = false,
    mondayFirst: Boolean = true,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDayClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val monthNames = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    val safeMonth = monthIndex.coerceIn(0, 11)
    val daysInMonth = daysInMonth(year, safeMonth)
    val prevMonthIdx = if (safeMonth == 0) 11 else safeMonth - 1
    val prevYear = if (safeMonth == 0) year - 1 else year
    val daysInPrevMonth = daysInMonth(prevYear, prevMonthIdx)

    // dayOfWeekSun0: 0 = Sunday .. 6 = Saturday
    val firstDaySun0 = dayOfWeekSunday0(year, safeMonth + 1, 1)
    val leadingCount = if (mondayFirst) (firstDaySun0 + 6) % 7 else firstDaySun0
    val headers = if (mondayFirst) {
        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    } else {
        listOf("S", "M", "T", "W", "T", "F", "S")
    }

    val cells = buildList {
        for (i in leadingCount downTo 1) {
            add((daysInPrevMonth - i + 1) to false)
        }
        for (d in 1..daysInMonth) {
            add(d to true)
        }
        var nextDay = 1
        while (size % 7 != 0 || size < 35) {
            add(nextDay++ to false)
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = backgroundColor,
        shadowElevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onPreviousMonth),
                    contentAlignment = Alignment.Center
                ) {
                    BackArrowIcon(tint = SkillCircleColors.InkBlack, size = 20.dp)
                }
                Text(
                    text = if (showYearInTitle) "${monthNames[safeMonth]}, $year" else monthNames[safeMonth],
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Medium,
                    color = SkillCircleColors.InkBlack
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onNextMonth),
                    contentAlignment = Alignment.Center
                ) {
                    ForwardArrowIcon(tint = SkillCircleColors.InkBlack, size = 20.dp)
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                headers.forEach { label ->
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.InkBlack,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            cells.chunked(7).forEach { week ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    week.forEach { (dayNum, inCurrentMonth) ->
                        val isSelected = inCurrentMonth && dayNum == selectedDay
                        val isExtraMarked = inCurrentMonth && dayNum in highlightedDays && !isSelected
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val badgeModifier = when {
                                isSelected && selectedIsCoralGradient -> Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFFFF6D3D), Color(0xFFFFAC8C))
                                        )
                                    )
                                isSelected -> Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(SkillCircleColors.InkBlack)
                                isExtraMarked -> Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .border(1.4.dp, SkillCircleColors.CoralOrange, CircleShape)
                                else -> Modifier.size(34.dp).clip(CircleShape)
                            }
                            Box(
                                modifier = badgeModifier.clickable(enabled = inCurrentMonth) {
                                    onDayClick(dayNum)
                                },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$dayNum",
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = when {
                                        isSelected && !selectedIsCoralGradient -> Color.White
                                        isSelected -> SkillCircleColors.InkBlack
                                        inCurrentMonth -> SkillCircleColors.InkBlack
                                        else -> Color(0xFF9E9B92)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun isLeapYear(year: Int): Boolean =
    (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

private fun daysInMonth(year: Int, monthZeroBased: Int): Int = when (monthZeroBased) {
    0, 2, 4, 6, 7, 9, 11 -> 31
    3, 5, 8, 10 -> 30
    1 -> if (isLeapYear(year)) 29 else 28
    else -> 30
}

private fun dayOfWeekSunday0(year: Int, month1Based: Int, day: Int): Int {
    val t = intArrayOf(0, 3, 2, 5, 0, 3, 5, 1, 4, 6, 2, 4)
    val y = if (month1Based < 3) year - 1 else year
    return (y + y / 4 - y / 100 + y / 400 + t[month1Based - 1] + day) % 7
}

@Composable
fun SkillCircleDrawerOverlay(
    isOpen: Boolean,
    isPremium: Boolean,
    hasTimeTableDot: Boolean,
    onDismiss: () -> Unit,
    onPersonalDetails: () -> Unit,
    onCommunity: () -> Unit,
    onPremium: () -> Unit,
    onTimeTable: () -> Unit,
    onHistory: () -> Unit,
    onPortfolio: () -> Unit,
    onPersonaliseCoaching: () -> Unit,
    onPolicy: () -> Unit,
    onHelp: () -> Unit,
    onLogout: () -> Unit
) {
    if (!isOpen) return
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.28f))
            .clickable(onClick = onDismiss)
    ) {
        Surface(
            shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
            color = Color.White,
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.64f)
                .clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BackArrowIcon(
                        tint = SkillCircleColors.InkBlack,
                        size = 24.dp,
                        modifier = Modifier.clickable(onClick = onDismiss)
                    )
                    Spacer(Modifier.width(24.dp))
                    Text(
                        text = "Menu",
                        fontSize = 23.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SkillCircleColors.InkNavy
                    )
                }
                HorizontalDivider(color = Color(0xFF9C9C9C), thickness = 0.9.dp)
                Spacer(Modifier.height(10.dp))

                DrawerRowItem(
                    label = "Personal Details",
                    onClick = onPersonalDetails,
                    leading = {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .border(1.8.dp, SkillCircleColors.InkBlack, RoundedCornerShape(5.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            PersonNavIcon(tint = SkillCircleColors.InkBlack, size = 15.dp)
                        }
                    }
                )
                DrawerRowItem(
                    label = "Community",
                    onClick = onCommunity,
                    leading = {
                        Canvas(modifier = Modifier.size(22.dp)) {
                            val r = size.width * 0.13f
                            drawCircle(SkillCircleColors.InkBlack, r, Offset(size.width * 0.25f, size.height * 0.25f))
                            drawCircle(SkillCircleColors.InkBlack, r, Offset(size.width * 0.75f, size.height * 0.25f))
                            drawCircle(SkillCircleColors.InkBlack, r, Offset(size.width * 0.25f, size.height * 0.75f))
                            drawCircle(SkillCircleColors.InkBlack, r, Offset(size.width * 0.75f, size.height * 0.75f))
                            drawCircle(SkillCircleColors.InkBlack, r * 1.15f, Offset(size.width * 0.5f, size.height * 0.5f))
                        }
                    }
                )
                DrawerRowItem(
                    label = "Premium",
                    onClick = onPremium,
                    leading = {
                        Canvas(modifier = Modifier.size(22.dp)) {
                            val w = size.width
                            val h = size.height
                            val p = androidx.compose.ui.graphics.Path().apply {
                                moveTo(w * 0.12f, h * 0.78f)
                                lineTo(w * 0.08f, h * 0.30f)
                                lineTo(w * 0.34f, h * 0.52f)
                                lineTo(w * 0.50f, h * 0.18f)
                                lineTo(w * 0.66f, h * 0.52f)
                                lineTo(w * 0.92f, h * 0.30f)
                                lineTo(w * 0.88f, h * 0.78f)
                                close()
                            }
                            drawPath(p, SkillCircleColors.InkBlack)
                        }
                    }
                )
                DrawerRowItem(
                    label = "Time Table",
                    showRedDot = hasTimeTableDot,
                    onClick = onTimeTable,
                    leading = { StopwatchIcon(tint = SkillCircleColors.InkBlack, size = 22.dp) }
                )
                DrawerRowItem(
                    label = "History",
                    onClick = onHistory,
                    leading = {
                        Canvas(modifier = Modifier.size(22.dp)) {
                            val s = size.width * 0.10f
                            drawArc(
                                color = SkillCircleColors.InkBlack,
                                startAngle = -30f,
                                sweepAngle = 300f,
                                useCenter = false,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(s, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                            )
                            drawLine(SkillCircleColors.InkBlack, Offset(size.width * 0.5f, size.height * 0.3f), Offset(size.width * 0.5f, size.height * 0.55f), s)
                            drawLine(SkillCircleColors.InkBlack, Offset(size.width * 0.5f, size.height * 0.55f), Offset(size.width * 0.7f, size.height * 0.65f), s)
                        }
                    }
                )
                DrawerRowItem(
                    label = "Portfolio",
                    showPremiumCrown = !isPremium,
                    onClick = onPortfolio,
                    leading = {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .background(SkillCircleColors.InkBlack, RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Box(Modifier.width(10.dp).height(1.8.dp).background(Color.White))
                                Box(Modifier.width(7.dp).height(1.8.dp).background(Color.White))
                            }
                        }
                    }
                )
                DrawerRowItem(
                    label = "Personalise\nCoaching",
                    showPremiumCrown = !isPremium,
                    onClick = onPersonaliseCoaching,
                    leading = { PersonNavIcon(tint = SkillCircleColors.InkBlack, size = 22.dp) }
                )

                Spacer(Modifier.weight(1f))

                Text(
                    text = "Privacy Policy • Terms of Service",
                    fontSize = 11.sp,
                    color = SkillCircleColors.InkBlack,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onPolicy)
                        .padding(vertical = 10.dp)
                )
                HorizontalDivider(color = SkillCircleColors.InkBlack, thickness = 1.dp)

                DrawerRowItem(
                    label = "Help and feedback",
                    showDivider = false,
                    onClick = onHelp,
                    leading = {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(SkillCircleColors.InkBlack),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("?", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                )
                DrawerRowItem(
                    label = "Log out",
                    showDivider = false,
                    onClick = onLogout,
                    leading = { BackArrowIcon(tint = SkillCircleColors.InkBlack, size = 20.dp) }
                )
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun DrawerRowItem(
    label: String,
    showRedDot: Boolean = false,
    showPremiumCrown: Boolean = false,
    showDivider: Boolean = true,
    onClick: () -> Unit,
    leading: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.width(26.dp), contentAlignment = Alignment.Center) {
                leading()
            }
            Spacer(Modifier.width(16.dp))
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = SkillCircleColors.InkBlack,
                modifier = Modifier.weight(1f)
            )
            if (showRedDot) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(SkillCircleColors.BadgeRed)
                )
            }
            if (showPremiumCrown) {
                CrownBadgeIcon(size = 20.dp)
            }
        }
        if (showDivider) {
            HorizontalDivider(color = Color(0xFFD5D5D5), thickness = 0.8.dp)
        }
    }
}

@Composable
fun FilterMentorsDialog(
    minExperience: Int,
    minRating: Float,
    onApply: (Int, Float) -> Unit,
    onDismiss: () -> Unit
) {
    var exp = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(minExperience) }
    var rating = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(minRating) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SkillCircleColors.CreamLight,
        title = {
            Text("Filter Skill Mentors", fontWeight = FontWeight.Bold, color = SkillCircleColors.InkNavy)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Minimum Experience", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "All", 3 to "3+ yrs", 5 to "5+ yrs", 7 to "7+ yrs").forEach { (yrs, lbl) ->
                        val active = exp.value == yrs
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) SkillCircleColors.EspressoButton else SkillCircleColors.PastelYellow,
                            modifier = Modifier.clickable { exp.value = yrs }
                        ) {
                            Text(
                                lbl,
                                color = if (active) Color.White else SkillCircleColors.InkBlack,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                Text("Minimum Rating", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0f to "Any", 4.5f to "4.5★+", 4.8f to "4.8★+").forEach { (r, lbl) ->
                        val active = rating.value == r
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) SkillCircleColors.EspressoButton else SkillCircleColors.PastelYellow,
                            modifier = Modifier.clickable { rating.value = r }
                        ) {
                            Text(
                                lbl,
                                color = if (active) Color.White else SkillCircleColors.InkBlack,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(exp.value, rating.value) }) {
                Text("Apply", fontWeight = FontWeight.Bold, color = SkillCircleColors.EspressoButton)
            }
        },
        dismissButton = {
            TextButton(onClick = { onApply(0, 0f) }) {
                Text("Reset", color = SkillCircleColors.MutedGrayText)
            }
        }
    )
}
