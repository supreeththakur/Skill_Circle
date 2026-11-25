package com.skillcircle.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skillcircle.data.SeedData
import com.skillcircle.model.AppRoute
import com.skillcircle.model.ScheduledClass
import com.skillcircle.resources.Res
import com.skillcircle.resources.membership_texture
import com.skillcircle.resources.premium_macbook
import com.skillcircle.state.SkillCircleStore
import com.skillcircle.theme.SkillCircleColors
import com.skillcircle.ui.components.EspressoButton
import com.skillcircle.ui.components.OutlinedAuthField
import com.skillcircle.ui.components.SkillCircleCalendarCard
import com.skillcircle.ui.components.UserAvatarImage
import com.skillcircle.ui.components.WhiteTopBar
import com.skillcircle.ui.icons.BookmarkRibbonIcon
import com.skillcircle.ui.icons.ExclamationHexIcon
import com.skillcircle.ui.icons.GearIcon
import com.skillcircle.ui.icons.PersonNavIcon
import com.skillcircle.ui.icons.StopwatchIcon
import org.jetbrains.compose.resources.painterResource

@Composable
fun AccountScreen(store: SkillCircleStore) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        WhiteTopBar(
            title = "",
            useMenuIcon = true,
            onLeadingClick = { store.isDrawerOpen = true },
            trailing = { UserAvatarImage(profile = store.userProfile, size = 40.dp) }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                Text(
                    text = "My Account",
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Medium,
                    color = SkillCircleColors.InkNavy
                )
                Spacer(Modifier.height(16.dp))

                // Swaps & Likes Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.45f)
                            .height(82.dp)
                            .shadow(6.dp, RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFFFF1A8B), Color(0xFFFF7A45), Color(0xFFFFD61F))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        val padded = store.swapsCount.toString().padStart(2, '0')
                        Text(
                            text = "Swaps :   $padded",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(82.dp)
                            .shadow(6.dp, RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF3E3B39)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Likes :  ${store.likesCount}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                // Textured Coral Take Membership Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp)
                        .shadow(6.dp, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .background(SkillCircleColors.CoralOrange)
                        .clickable { store.navigate(AppRoute.Premium) },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(Res.drawable.membership_texture),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().alpha(0.32f)
                    )
                    Text(
                        text = if (store.isPremium) "SkillCircle\nPremium Active" else "Take\nMembership",
                        fontFamily = FontFamily.Serif,
                        fontSize = 31.sp,
                        lineHeight = 40.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
            }

            HorizontalDivider(color = Color(0xFF9E9E9E), thickness = 0.8.dp)
            AccountActionRow(
                label = "Personal Details",
                onClick = { store.navigate(AppRoute.PersonalCore(fromAccount = true)) },
                icon = {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .border(2.2.dp, SkillCircleColors.AcceptYellow, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        PersonNavIcon(tint = SkillCircleColors.AcceptYellow, size = 18.dp)
                    }
                }
            )
            AccountActionRow(
                label = "Schedule Classes",
                showRedDot = store.hasScheduledClassDot,
                onClick = { store.navigate(AppRoute.ScheduleClass()) },
                icon = { StopwatchIcon(tint = SkillCircleColors.AcceptYellow, size = 28.dp) }
            )
            AccountActionRow(
                label = "Settings",
                onClick = { store.showSettingsDialog = true },
                icon = { GearIcon(tint = SkillCircleColors.AcceptYellow, size = 28.dp) }
            )
            AccountActionRow(
                label = "Language",
                onClick = { store.showLanguageDialog = true },
                icon = {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .border(2.dp, SkillCircleColors.AcceptYellow, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("文", color = SkillCircleColors.AcceptYellow, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            )
            AccountActionRow(
                label = "Reference",
                onClick = { store.navigate(AppRoute.Bookmarks) },
                icon = {
                    BookmarkRibbonIcon(
                        filled = true,
                        tint = SkillCircleColors.AcceptYellow,
                        size = 26.dp
                    )
                }
            )
        }
    }
}

@Composable
private fun AccountActionRow(
    label: String,
    showRedDot: Boolean = false,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.width(34.dp), contentAlignment = Alignment.Center) {
                icon()
            }
            Spacer(Modifier.width(24.dp))
            Text(
                text = label,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                color = SkillCircleColors.InkBlack,
                modifier = Modifier.weight(1f)
            )
            if (showRedDot) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(SkillCircleColors.BadgeRed)
                )
            }
        }
        HorizontalDivider(color = Color(0xFF9E9E9E), thickness = 0.8.dp)
    }
}

@Composable
fun ScheduleClassScreen(store: SkillCircleStore) {
    var showDaysPopover by remember { mutableStateOf(false) }
    var showTimingsMenu by remember { mutableStateOf(false) }
    val monthNames = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        WhiteTopBar(
            title = "",
            useMenuIcon = false,
            onLeadingClick = { store.navigateBack() },
            trailing = { UserAvatarImage(profile = store.userProfile, size = 40.dp) }
        )

        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StopwatchIcon(tint = SkillCircleColors.AcceptYellow, size = 28.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Schedule Class",
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.InkNavy
                    )
                }

                Spacer(Modifier.height(22.dp))

                // Days row (Account-1.svg)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.White,
                        border = BorderStroke(1.2.dp, SkillCircleColors.InkBlack),
                        modifier = Modifier.clickable { showDaysPopover = !showDaysPopover }
                    ) {
                        Text(
                            text = if (showDaysPopover) "Days ^" else "Days ⌄",
                            fontSize = 16.sp,
                            color = SkillCircleColors.InkBlack,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.width(24.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(SkillCircleColors.PastelYellow.copy(alpha = 0.7f))
                            .clickable { showDaysPopover = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${store.draftDayOfMonth} , ${monthNames[store.draftMonthIndex]}, ${store.draftYear}",
                            fontSize = 13.sp,
                            color = SkillCircleColors.InkBlack
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Timings row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White,
                            border = BorderStroke(1.2.dp, SkillCircleColors.InkBlack),
                            modifier = Modifier.clickable { showTimingsMenu = true }
                        ) {
                            Text(
                                text = "Timings ⌄",
                                fontSize = 16.sp,
                                color = SkillCircleColors.InkBlack,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showTimingsMenu,
                            onDismissRequest = { showTimingsMenu = false },
                            modifier = Modifier.background(SkillCircleColors.CreamLight)
                        ) {
                            SeedData.timingOptions.forEach { slot ->
                                DropdownMenuItem(
                                    text = { Text(slot) },
                                    onClick = {
                                        store.draftSelectedTiming = slot
                                        showTimingsMenu = false
                                    }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(SkillCircleColors.PastelYellow.copy(alpha = 0.7f))
                            .clickable { showTimingsMenu = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = store.draftSelectedTiming,
                            fontSize = 13.sp,
                            color = SkillCircleColors.InkBlack
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                // Note Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .background(Color(0xFFFFF8D6))
                        .border(1.4.dp, SkillCircleColors.BorderYellow)
                        .padding(14.dp)
                ) {
                    if (store.draftNote.isEmpty()) {
                        Text("Add Note ...", color = Color(0xFF9C9476), fontSize = 16.sp)
                    }
                    BasicTextField(
                        value = store.draftNote,
                        onValueChange = { store.draftNote = it },
                        textStyle = TextStyle(color = SkillCircleColors.InkBlack, fontSize = 13.sp, lineHeight = 18.sp),
                        cursorBrush = SolidColor(SkillCircleColors.EspressoButton),
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(Modifier.height(22.dp))

                SkillCircleCalendarCard(
                    monthIndex = store.draftMonthIndex,
                    year = store.draftYear,
                    selectedDay = store.draftDayOfMonth,
                    backgroundColor = Color(0xFFFFF6CE),
                    selectedIsCoralGradient = true,
                    showYearInTitle = false,
                    mondayFirst = true,
                    onPreviousMonth = {
                        val m = store.draftMonthIndex
                        store.draftMonthIndex = if (m == 0) 11 else m - 1
                        if (m == 0) store.draftYear -= 1
                    },
                    onNextMonth = {
                        val m = store.draftMonthIndex
                        store.draftMonthIndex = (m + 1) % 12
                        if (m == 11) store.draftYear += 1
                    },
                    onDayClick = { store.draftDayOfMonth = it }
                )

                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = { store.navigate(AppRoute.ScheduleRecipients) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SkillCircleColors.AcceptYellow,
                        contentColor = SkillCircleColors.InkBlack
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Select Recipients", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Days Popover Overlay matching Account-2.svg
            if (showDaysPopover) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.14f))
                        .clickable { showDaysPopover = false }
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFFFF7D4),
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .padding(top = 112.dp, start = 24.dp)
                            .width(248.dp)
                            .clickable(enabled = false) {}
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                ExclamationHexIcon(size = 20.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Choose your preferred dates and create a personalized class schedule that fits your availability.",
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp,
                                    color = SkillCircleColors.InkBlack
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SkillCircleColors.AcceptYellow,
                                border = BorderStroke(1.2.dp, SkillCircleColors.InkBlack),
                                modifier = Modifier.fillMaxWidth(0.76f)
                            ) {
                                Text(
                                    text = "Total Days",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            ScheduleStepperPill(
                                value = store.draftTotalDays,
                                onDecrement = { if (store.draftTotalDays > 1) store.draftTotalDays -= 1 },
                                onIncrement = { store.draftTotalDays += 1 }
                            )
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SkillCircleColors.AcceptYellow,
                                border = BorderStroke(1.2.dp, SkillCircleColors.InkBlack),
                                modifier = Modifier.fillMaxWidth(0.76f)
                            ) {
                                Text(
                                    text = "Gap In Days",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            ScheduleStepperPill(
                                value = store.draftGapDays,
                                onDecrement = { if (store.draftGapDays > 0) store.draftGapDays -= 1 },
                                onIncrement = { store.draftGapDays += 1 }
                            )
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = { showDaysPopover = false },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SkillCircleColors.UnswapGreen,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text("Done", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleStepperPill(
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.2.dp, SkillCircleColors.InkBlack),
        modifier = Modifier.fillMaxWidth(0.86f).height(30.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("|◁", fontSize = 13.sp, modifier = Modifier.clickable(onClick = onDecrement))
            Text("$value", fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text("▷|", fontSize = 13.sp, modifier = Modifier.clickable(onClick = onIncrement))
        }
    }
}

@Composable
fun ScheduleRecipientsScreen(store: SkillCircleStore) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        WhiteTopBar(
            title = "",
            useMenuIcon = false,
            leadingTint = SkillCircleColors.BronzeBar,
            onLeadingClick = { store.navigateBack() },
            trailing = { UserAvatarImage(profile = store.userProfile, size = 40.dp) }
        )

        // Bronze SELECTED header (Account-3.svg / Account-4.svg)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(SkillCircleColors.BronzeBar)
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SELECTED",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Medium,
                    color = SkillCircleColors.InkNavy
                )
                Text(
                    text = "${store.selectedRecipientThreadIds.size}",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = SkillCircleColors.InkNavy
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 10.dp)
        ) {
            items(store.threads, key = { it.id }) { thread ->
                val isSelected = thread.id in store.selectedRecipientThreadIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { store.toggleScheduleRecipient(thread.id) }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(thread.avatar),
                        contentDescription = thread.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(54.dp).clip(CircleShape)
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = thread.title,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = SkillCircleColors.InkBlack
                        )
                        Text(
                            text = thread.subtitlePreview,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = Color(0xFF423E34)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .border(2.6.dp, SkillCircleColors.AcceptYellow, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(SkillCircleColors.AcceptYellow)
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = { store.sendScheduledClassToRecipients() },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SkillCircleColors.AcceptYellow,
                contentColor = SkillCircleColors.InkNavy
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .height(52.dp)
        ) {
            Text("SENT", fontSize = 22.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun TimeTableScreen(store: SkillCircleStore) {
    var selectedMonthIdx by remember { mutableStateOf(6) } // July
    var selectedYear by remember { mutableStateOf(2023) }
    var selectedDay by remember { mutableStateOf(1) }
    var showCustomizePopover by remember { mutableStateOf(false) }
    var showCustomizeEditor by remember { mutableStateOf(false) }
    var activeMeetingDialog by remember { mutableStateOf<ScheduledClass?>(null) }
    var customTiming by remember { mutableStateOf("4:00 - 6:00 pm") }
    var customTopic by remember { mutableStateOf("Guitar & App Design Swap") }

    val monthNames = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    val currentMonthName = monthNames[selectedMonthIdx]
    val scheduledDaysInMonth = remember(store.scheduledClasses.toList(), currentMonthName) {
        store.scheduledClasses
            .filter { it.monthName.equals(currentMonthName, ignoreCase = true) }
            .map { it.dayOfMonth }
            .toSet()
    }
    val dayClasses = remember(store.scheduledClasses.toList(), currentMonthName, selectedDay) {
        store.scheduledClasses.filter {
            it.monthName.equals(currentMonthName, ignoreCase = true) && it.dayOfMonth == selectedDay
        }
    }
    val primaryClass = dayClasses.firstOrNull() ?: store.scheduledClasses.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkillCircleColors.CreamBg)
    ) {
        WhiteTopBar(
            title = "Time Table",
            onLeadingClick = { store.navigateBack() },
            trailing = {
                Box {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (showCustomizePopover) SkillCircleColors.BronzeBar else Color.Transparent,
                        modifier = Modifier.clickable { showCustomizePopover = !showCustomizePopover }
                    ) {
                        Text(
                            text = "•••",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (showCustomizePopover) Color.White else SkillCircleColors.BronzeBar,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showCustomizePopover,
                        onDismissRequest = { showCustomizePopover = false },
                        modifier = Modifier.background(Color.White).width(210.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .clickable {
                                    showCustomizePopover = false
                                    showCustomizeEditor = true
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = "Customize meeting",
                                fontSize = 15.sp,
                                textDecoration = TextDecoration.Underline,
                                color = SkillCircleColors.EspressoButton,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.Top) {
                                ExclamationHexIcon(size = 18.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Customize your meeting in a day .",
                                    fontSize = 12.sp,
                                    color = SkillCircleColors.InkBlack
                                )
                            }
                        }
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp)
        ) {
            Text(
                text = "Classes Scheduled for Today",
                fontSize = 21.sp,
                fontWeight = FontWeight.Medium,
                color = SkillCircleColors.InkBlack
            )

            Spacer(Modifier.height(18.dp))

            SkillCircleCalendarCard(
                monthIndex = selectedMonthIdx,
                year = selectedYear,
                selectedDay = selectedDay,
                highlightedDays = scheduledDaysInMonth,
                backgroundColor = Color.White,
                selectedIsCoralGradient = true,
                showYearInTitle = false,
                mondayFirst = true,
                onPreviousMonth = {
                    val m = selectedMonthIdx
                    selectedMonthIdx = if (m == 0) 11 else m - 1
                    if (m == 0) selectedYear -= 1
                },
                onNextMonth = {
                    val m = selectedMonthIdx
                    selectedMonthIdx = (m + 1) % 12
                    if (m == 11) selectedYear += 1
                },
                onDayClick = { selectedDay = it }
            )

            Spacer(Modifier.height(22.dp))

            Text("Time", fontSize = 20.sp, color = SkillCircleColors.InkBlack)
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = dayClasses.firstOrNull()?.timingLabel ?: "4:00 - 6:00 pm",
                    fontSize = 19.sp,
                    color = Color(0xFF4F4B41),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                )
            }

            Spacer(Modifier.height(20.dp))

            Text("Meeting", fontSize = 20.sp, color = SkillCircleColors.InkBlack)
            Spacer(Modifier.height(10.dp))
            EspressoButton(
                text = "Join",
                onClick = { activeMeetingDialog = primaryClass },
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp,
                fontSize = 18
            )
        }
    }

    if (activeMeetingDialog != null) {
        val session = activeMeetingDialog!!
        var micMuted by remember { mutableStateOf(false) }
        var camOff by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { activeMeetingDialog = null },
            containerColor = SkillCircleColors.CreamLight,
            title = { Text("Live SkillCircle Session", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Partner: ${session.partnerName}", fontWeight = FontWeight.SemiBold)
                    Text("Topic: ${session.topic}", fontSize = 13.sp)
                    Text("Time: ${session.dayOfMonth} ${session.monthName} • ${session.timingLabel}", fontSize = 12.sp, color = SkillCircleColors.MutedGrayText)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (micMuted) SkillCircleColors.BadgeRed else SkillCircleColors.UnswapGreen,
                            modifier = Modifier.clickable { micMuted = !micMuted }
                        ) {
                            Text(
                                if (micMuted) "Mic Muted" else "Mic Live",
                                color = Color.White,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (camOff) SkillCircleColors.CharcoalCard else SkillCircleColors.EspressoButton,
                            modifier = Modifier.clickable { camOff = !camOff }
                        ) {
                            Text(
                                if (camOff) "Camera Off" else "Camera On",
                                color = Color.White,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeMeetingDialog = null }) {
                    Text("Leave Session", color = SkillCircleColors.BadgeRed, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showCustomizeEditor) {
        AlertDialog(
            onDismissRequest = { showCustomizeEditor = false },
            containerColor = SkillCircleColors.CreamLight,
            title = { Text("Customize Meeting ($selectedDay $currentMonthName)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedAuthField(
                        value = customTiming,
                        onValueChange = { customTiming = it },
                        placeholder = "Time slot (e.g. 5:00 - 6:30 pm)"
                    )
                    OutlinedAuthField(
                        value = customTopic,
                        onValueChange = { customTopic = it },
                        placeholder = "Session topic"
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    store.scheduledClasses.add(
                        0,
                        ScheduledClass(
                            id = "custom_${store.scheduledClasses.size + 1}",
                            monthName = currentMonthName,
                            dayOfMonth = selectedDay,
                            year = selectedYear,
                            timingLabel = customTiming.ifBlank { "4:00 - 6:00 pm" },
                            totalDays = 1,
                            gapDays = 0,
                            note = customTopic,
                            partnerName = "Robbie Harrison",
                            topic = customTopic.ifBlank { "Custom Skill Swap" }
                        )
                    )
                    showCustomizeEditor = false
                    store.showToast("Meeting updated for $selectedDay $currentMonthName")
                }) { Text("Save", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomizeEditor = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun PremiumScreen(store: SkillCircleStore) {
    val selectedPlan = SeedData.membershipPlans.find { it.id == store.selectedPlanId }
        ?: SeedData.membershipPlans[1]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkillCircleColors.CreamBg)
    ) {
        WhiteTopBar(
            title = "PREMIUM",
            titleColor = Color(0xFFC49222),
            leadingTint = Color(0xFFC49222),
            onLeadingClick = { store.navigateBack() },
            trailing = { UserAvatarImage(profile = store.userProfile, size = 40.dp) }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(214.dp)
                    .clip(CircleShape)
                    .background(SkillCircleColors.AcceptYellow),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(Res.drawable.premium_macbook),
                    contentDescription = "SkillCircle Premium",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Upgrade To Premium",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = SkillCircleColors.EspressoButton
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Unlock all the features with Premium",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = SkillCircleColors.MutedGrayText
            )

            Spacer(Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SeedData.membershipPlans.forEach { plan ->
                    val isSelected = plan.id == store.selectedPlanId
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        border = if (isSelected) BorderStroke(2.2.dp, SkillCircleColors.BorderYellow) else null,
                        shadowElevation = if (isSelected) 7.dp else 4.dp,
                        modifier = Modifier
                            .weight(if (isSelected) 1.32f else 1f)
                            .height(if (isSelected) 128.dp else 110.dp)
                            .clickable { store.selectedPlanId = plan.id }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (plan.saveBadge != null) {
                                Surface(
                                    shape = RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp),
                                    color = SkillCircleColors.AcceptYellow
                                ) {
                                    Text(
                                        text = plan.saveBadge,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SkillCircleColors.InkBlack,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                    )
                                }
                            } else {
                                Spacer(Modifier.height(10.dp))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${plan.months}",
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SkillCircleColors.InkBlack
                                )
                                Text(
                                    text = "Months",
                                    fontSize = 12.sp,
                                    color = if (isSelected) SkillCircleColors.InkBlack else SkillCircleColors.MutedGrayText
                                )
                            }
                            Text(
                                text = plan.pricePerMonth,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) Color(0xFFF0A500) else SkillCircleColors.InkBlack,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            val priceValue = selectedPlan.pricePerMonth.substringBefore("/")
            Button(
                onClick = { store.activatePremium(selectedPlan.id) },
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (store.isPremium) SkillCircleColors.UnswapGreen else SkillCircleColors.AcceptYellow,
                    contentColor = if (store.isPremium) Color.White else SkillCircleColors.InkBlack
                ),
                modifier = Modifier.fillMaxWidth(0.82f).height(46.dp)
            ) {
                Text(
                    text = if (store.isPremium) "Premium Active ✓" else "Get ${selectedPlan.months} Months / $priceValue",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "When will I be billed ?",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = SkillCircleColors.EspressoButton
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Billing for your subscription will occur automatically according to your selected billing cycle, ensuring uninterrupted access to our services",
                fontSize = 12.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF4F4C44),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 10.dp)
            )
        }
    }
}

@Composable
fun HistoryScreen(store: SkillCircleStore) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkillCircleColors.CreamBg)
    ) {
        WhiteTopBar(title = "History", onLeadingClick = { store.navigateBack() })
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(store.historyItems, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = SkillCircleColors.InkNavy)
                            Spacer(Modifier.height(3.dp))
                            Text(item.subtitle, fontSize = 12.sp, color = SkillCircleColors.MutedGrayText)
                            Spacer(Modifier.height(3.dp))
                            Text(item.dateLabel, fontSize = 11.sp, color = SkillCircleColors.BronzeBar)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SkillCircleColors.PastelYellow
                        ) {
                            Text(
                                item.statusLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PortfolioScreen(store: SkillCircleStore) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkillCircleColors.CreamBg)
    ) {
        WhiteTopBar(title = "Portfolio", onLeadingClick = { store.navigateBack() })
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!store.isPremium) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SkillCircleColors.CardYellow,
                    shadowElevation = 5.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("SkillCircle Portfolio Showcase", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Upgrade to SkillCircle Premium to publish verified project case studies, audio/design reels, and featured badges on your mentor card.",
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))
                        EspressoButton(
                            text = "Unlock with Premium",
                            onClick = { store.navigate(AppRoute.Premium) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    shadowElevation = 5.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("${store.userProfile.fullName}'s Portfolio", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.InkNavy)
                        Text(
                            "Skill: ${store.userProfile.skillOwned.ifBlank { "Multiplatform Builder & Mentor" }}",
                            fontSize = 14.sp,
                            color = SkillCircleColors.ExperienceGreen,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            store.userProfile.description.ifBlank { "Verified SkillCircle contributor sharing weekly hands-on workshops and design critiques." },
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PersonaliseCoachingScreen(store: SkillCircleStore) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkillCircleColors.CreamBg)
    ) {
        WhiteTopBar(title = "Personalise Coaching", onLeadingClick = { store.navigateBack() })
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!store.isPremium) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SkillCircleColors.CardYellow,
                    shadowElevation = 5.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("1-on-1 Personalised Coaching", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Get matched with top-rated mentors for structured weekly skill milestones, feedback reviews, and priority scheduling.",
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))
                        EspressoButton(
                            text = "Upgrade to Premium",
                            onClick = { store.navigate(AppRoute.Premium) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                store.mentors.take(3).forEach { mentor ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(mentor.avatar),
                                contentDescription = mentor.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(56.dp).clip(CircleShape)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mentor.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text("${mentor.role} • ${mentor.experienceYears}yr+", fontSize = 12.sp, color = SkillCircleColors.ExperienceGreen)
                            }
                            EspressoButton(
                                text = "Book",
                                onClick = { store.openChatWithMentor(mentor) },
                                height = 36.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BookmarksScreen(store: SkillCircleStore) {
    val savedMentors = store.mentors.filter { it.id in store.bookmarkedMentorIds }
    val savedCourses = store.courses.filter { it.id in store.bookmarkedCourseIds }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkillCircleColors.CreamBg)
    ) {
        WhiteTopBar(title = "Reference", onLeadingClick = { store.navigateBack() })
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (savedMentors.isEmpty() && savedCourses.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("No saved mentors or courses yet", fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Tap the bookmark ribbon on any course or mentor card to save it here.",
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                color = SkillCircleColors.MutedGrayText
                            )
                        }
                    }
                }
            }
            items(savedCourses, key = { it.id }) { course ->
                FreeLearningCourseCard(
                    course = course,
                    isBookmarked = true,
                    onClick = { store.selectedCourseModal = course },
                    onBookmark = { store.toggleCourseBookmark(course.id) }
                )
            }
            items(savedMentors, key = { it.id }) { mentor ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SkillCircleColors.CardYellow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { store.navigate(AppRoute.MentorProfile(mentor.id, mentor.role)) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(mentor.avatar),
                            contentDescription = mentor.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(52.dp).clip(CircleShape)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mentor.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("${mentor.role} • ${mentor.experienceYears}year+", fontSize = 12.sp)
                        }
                        BookmarkRibbonIcon(
                            filled = true,
                            modifier = Modifier.clickable { store.toggleMentorBookmark(mentor.id) }
                        )
                    }
                }
            }
        }
    }
}
