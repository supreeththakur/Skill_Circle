package com.skillcircle.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skillcircle.backend.BackendStatus
import com.skillcircle.data.SeedData
import com.skillcircle.model.AdminReportItem
import com.skillcircle.model.AppLinks
import com.skillcircle.model.AppRoute
import com.skillcircle.model.CalendarDate
import com.skillcircle.model.ContactVisibility
import com.skillcircle.model.Course
import com.skillcircle.model.ExploreArticle
import com.skillcircle.model.MAX_BIO_LENGTH
import com.skillcircle.model.MAX_CLASS_TOPIC_LENGTH
import com.skillcircle.model.MAX_EMAIL_LENGTH
import com.skillcircle.model.MAX_PASSWORD_LENGTH
import com.skillcircle.model.MAX_REPORT_DETAILS_LENGTH
import com.skillcircle.model.MAX_REPORT_REASON_LENGTH
import com.skillcircle.model.MAX_REVIEW_LENGTH
import com.skillcircle.model.MAX_SWAP_NOTE_LENGTH
import com.skillcircle.model.MAX_WORK_LINK_LENGTH
import com.skillcircle.model.MONTH_NAMES
import com.skillcircle.model.REPORT_STATUS_DISMISSED
import com.skillcircle.model.REPORT_STATUS_OPEN
import com.skillcircle.model.REPORT_STATUS_REVIEWED
import com.skillcircle.model.SESSION_COMPLETION_TIMEOUT_HOURS
import com.skillcircle.model.ScheduledClass
import com.skillcircle.model.ScheduledClassStatus
import com.skillcircle.model.SwapStatus
import com.skillcircle.model.SwapTab
import com.skillcircle.model.UiNotification
import com.skillcircle.model.isProminentNotificationKind
import com.skillcircle.model.WEEKLY_CREDITS_ALLOWANCE
import com.skillcircle.model.canCancelScheduledClass
import com.skillcircle.model.canReportNoShowClass
import com.skillcircle.model.canRescheduleScheduledClass
import com.skillcircle.model.currentWeekDates
import com.skillcircle.model.datesWithTimetableClassesInWeek
import com.skillcircle.model.daysInGregorianMonth
import com.skillcircle.model.filterAdminReportsByStatus
import com.skillcircle.model.filterClassesForTimetableDate
import com.skillcircle.model.formatCompletionTimeoutLabel
import com.skillcircle.model.formatEnrollmentCountLabel
import com.skillcircle.model.formatReviewCountLabel
import com.skillcircle.model.formatStartTimeDisplay
import com.skillcircle.model.formatTimeRange12
import com.skillcircle.model.formatWeekHeader
import com.skillcircle.model.isActiveScheduledClass
import com.skillcircle.model.isClassCompletionTimedOut
import com.skillcircle.model.isCreditEarnedStatus
import com.skillcircle.model.isCreditSpentStatus
import com.skillcircle.model.isReportOpen
import com.skillcircle.model.normalizeReportStatus
import com.skillcircle.model.parseStartTimeMinutes
import com.skillcircle.model.resolveCompletenessSetupRoute
import com.skillcircle.model.resolveScheduledClassDate
import com.skillcircle.model.resolveSessionReasonSummary
import com.skillcircle.model.validateEmailChange
import com.skillcircle.model.validateFutureScheduleProposal
import com.skillcircle.model.validatePasswordChange
import com.skillcircle.model.validateTextLength
import com.skillcircle.model.validateUsernameFull
import com.skillcircle.model.validateWorkLink
import com.skillcircle.platform.PlatformBackHandler
import com.skillcircle.platform.currentEpochMillis
import com.skillcircle.platform.currentLocalDate
import com.skillcircle.platform.currentTimeMinutesOfDay
import com.skillcircle.platform.currentTimezoneLabel
import com.skillcircle.platform.usesNativeAppleChrome
import com.skillcircle.state.SkillCircleStore
import com.skillcircle.theme.SkillCircleColors
import com.skillcircle.ui.components.DarkGlassCard
import com.skillcircle.ui.components.FloatingAdminTabBar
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
import com.skillcircle.ui.components.SkillCircleCalendarCard
import com.skillcircle.ui.components.SkillCircleTimePickerControls
import com.skillcircle.ui.components.UserAvatarImage
import com.skillcircle.ui.components.initialsFromName
import com.skillcircle.ui.icons.CalendarIcon
import com.skillcircle.ui.icons.ChatBubbleOutlineIcon
import com.skillcircle.ui.icons.CheckIcon
import com.skillcircle.ui.icons.ChevronRightIcon
import com.skillcircle.ui.icons.ClockHistoryIcon
import com.skillcircle.ui.icons.HelpCircleIcon
import com.skillcircle.ui.icons.LockIcon
import com.skillcircle.ui.icons.LogOutIcon
import com.skillcircle.ui.icons.MailIcon
import com.skillcircle.ui.icons.MoreDotsIcon
import com.skillcircle.ui.icons.PersonNavIcon
import com.skillcircle.ui.icons.PlusIcon
import com.skillcircle.ui.icons.SettingsSunIcon
import com.skillcircle.ui.icons.ShieldCheckIcon
import com.skillcircle.ui.icons.SingleStarIcon
import com.skillcircle.ui.icons.SkillCircleLogoMark
import com.skillcircle.ui.icons.StarRatingRow
import com.skillcircle.ui.icons.SwapArrowsIcon
import com.skillcircle.ui.icons.TrendingUpIcon
import com.skillcircle.ui.icons.UsersGroupIcon
import com.skillcircle.ui.icons.WalletCardIcon

// ==================== 11_TIMETABLE ====================

private fun sessionStatusColors(status: ScheduledClassStatus): Pair<Color, Color> = when (status) {
    ScheduledClassStatus.SCHEDULED -> SkillCircleColors.TagBlueBg to SkillCircleColors.TagBlueText
    ScheduledClassStatus.RESCHEDULED -> SkillCircleColors.TagPeachBg to SkillCircleColors.TagPeachText
    ScheduledClassStatus.COMPLETED -> SkillCircleColors.TagMintBg to SkillCircleColors.TagMintText
    ScheduledClassStatus.CANCELLED -> Color(0xFFFFE5E5) to Color(0xFFB42318)
    ScheduledClassStatus.NO_SHOW -> SkillCircleColors.Base to SkillCircleColors.Secondary
}

private fun sessionCompletionNote(cls: ScheduledClass, nowMs: Long): String? {
    if (!isActiveScheduledClass(cls) || cls.partnerId.isNullOrBlank()) return null
    return when {
        cls.userConfirmedCompletion -> {
            val timeoutLabel = formatCompletionTimeoutLabel(cls.firstConfirmedAt, nowMs)
            when {
                isClassCompletionTimedOut(cls.firstConfirmedAt, nowMs) ->
                    "You confirmed · ${SESSION_COMPLETION_TIMEOUT_HOURS}h passed — tap to finalize"
                timeoutLabel != null ->
                    "You confirmed · Waiting on partner (auto-confirms in $timeoutLabel)"
                else ->
                    "You confirmed · Waiting on partner (auto-confirms after ${SESSION_COMPLETION_TIMEOUT_HOURS}h)"
            }
        }
        cls.partnerConfirmedCompletion -> {
            val timeoutLabel = formatCompletionTimeoutLabel(cls.firstConfirmedAt, nowMs)
            if (timeoutLabel != null) {
                "Partner confirmed · Confirm within $timeoutLabel"
            } else {
                "Partner confirmed · Confirm to release credit"
            }
        }
        else -> null
    }
}

@Composable
fun TimeTableScreen(
    store: SkillCircleStore,
    modifier: Modifier = Modifier
) {
    val today = remember { currentLocalDate() }
    val weekDates = remember(today) { currentWeekDates(today) }
    var selectedDayIdx by remember(today) { mutableIntStateOf(today.dayOfWeekMonday0()) }
    val selectedDate = weekDates.getOrElse(selectedDayIdx) { today }
    var statusFilter by remember { mutableStateOf<ScheduledClassStatus?>(null) }
    var joinDialogClass by remember { mutableStateOf<ScheduledClass?>(null) }
    var rescheduleDialogClass by remember { mutableStateOf<ScheduledClass?>(null) }
    var cancelDialogClass by remember { mutableStateOf<ScheduledClass?>(null) }
    var noShowDialogClass by remember { mutableStateOf<ScheduledClass?>(null) }

    LaunchedEffect(Unit) {
        store.onTimeTableViewed()
    }

    val allClasses = store.allScheduledClasses.toList()
    val nowMs = store.clockNowMs.takeIf { it > 0L } ?: currentEpochMillis()
    val weekDatesWithClasses = remember(allClasses, weekDates, statusFilter) {
        datesWithTimetableClassesInWeek(
            classes = allClasses,
            weekDates = weekDates,
            statusFilter = statusFilter
        )
    }
    val dayClasses = remember(allClasses, selectedDate, statusFilter) {
        filterClassesForTimetableDate(
            classes = allClasses,
            selectedDate = selectedDate,
            statusFilter = statusFilter
        )
    }
    val weekHeader = remember(weekDates) { formatWeekHeader(weekDates) }
    val fullDayTitle = remember(selectedDate, today.year) {
        selectedDate.formatFullDayTitle(referenceYear = today.year)
    }
    val isSelectedDatePast = selectedDate < today

    LazyColumn(
        state = store.listStateFor("timetable"),
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header: Timetable + "+" button + subtitle
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Timetable",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Ink,
                        letterSpacing = (-0.6).sp
                    )
                    GlassIconButton(onClick = { store.navigate(AppRoute.ScheduleClass()) }) {
                        PlusIcon(tint = SkillCircleColors.Ink, size = 19.dp)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = weekHeader,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = SkillCircleColors.Secondary
                )
            }
        }

        // Week Strip Glass Card
        item {
            GlassCard(
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    weekDates.forEachIndexed { idx, date ->
                        val selected = idx == selectedDayIdx
                        val hasDot = date in weekDatesWithClasses
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (selected) SkillCircleColors.Ink else Color.Transparent)
                                .clickable { selectedDayIdx = idx }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = date.shortDayName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (selected) Color.White.copy(alpha = 0.72f) else SkillCircleColors.Secondary
                            )
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = "${date.dayOfMonth}",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else SkillCircleColors.Ink
                            )
                            Spacer(Modifier.height(4.dp))
                            if (hasDot && !selected) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(SkillCircleColors.Accent)
                                )
                            } else {
                                Spacer(Modifier.height(5.dp))
                            }
                        }
                    }
                }
            }
        }

        // Lifecycle status filter strip (synced identically on both accounts)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassChip(
                    label = "All",
                    selected = statusFilter == null,
                    onClick = { statusFilter = null }
                )
                ScheduledClassStatus.entries.forEach { st ->
                    GlassChip(
                        label = st.label,
                        selected = statusFilter == st,
                        onClick = { statusFilter = st }
                    )
                }
            }
        }

        // Day Title
        item {
            Text(
                text = fullDayTitle,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = SkillCircleColors.Ink
            )
        }

        // Timeline Class Rows
        if (dayClasses.isEmpty()) {
            item {
                GlassCard(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (statusFilter != null) {
                                "No ${statusFilter?.label?.lowercase()} classes"
                            } else if (isSelectedDatePast) {
                                "No classes on this day"
                            } else {
                                "No scheduled classes"
                            },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = SkillCircleColors.Ink
                        )
                        Text(
                            text = if (statusFilter != null) {
                                "Try selecting All to view every session on $fullDayTitle."
                            } else if (isSelectedDatePast) {
                                "There are no sessions recorded for $fullDayTitle."
                            } else {
                                "You have no classes scheduled for $fullDayTitle. Tap + to schedule a new session."
                            },
                            fontSize = 13.sp,
                            color = SkillCircleColors.Secondary
                        )
                    }
                }
            }
        }
        itemsIndexed(dayClasses, key = { _, cls -> cls.id }) { _, cls ->
            val active = isActiveScheduledClass(cls)
            val (tagBg, tagFg) = sessionStatusColors(cls.status)
            val startHour = formatStartTimeDisplay(cls.timingLabel)
            val reasonText = resolveSessionReasonSummary(cls)
            val completionNote = sessionCompletionNote(cls, nowMs)
            val canFinalizeTimeout = active &&
                cls.userConfirmedCompletion &&
                isClassCompletionTimedOut(cls.firstConfirmedAt, nowMs)
            val waitingForPartner = active && cls.userConfirmedCompletion && !canFinalizeTimeout

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = startHour,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = SkillCircleColors.Secondary,
                    modifier = Modifier.width(68.dp).padding(top = 14.dp)
                )
                GlassCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(16.dp),
                    onClick = {
                        if (active) joinDialogClass = cls
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassTag(
                                text = cls.status.label,
                                backgroundColor = tagBg,
                                textColor = tagFg
                            )
                            if (active && !waitingForPartner) {
                                val ctaLabel = when {
                                    canFinalizeTimeout -> "Finalize"
                                    cls.partnerConfirmedCompletion -> "Confirm done"
                                    else -> "Complete"
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(SkillCircleColors.Ink)
                                        .clickable { store.rateSheetClass = cls }
                                        .padding(horizontal = 14.dp, vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = ctaLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                            } else if (waitingForPartner) {
                                GlassTag(
                                    text = "Pending",
                                    backgroundColor = SkillCircleColors.Base,
                                    textColor = SkillCircleColors.Secondary
                                )
                            }
                        }

                        Text(
                            text = cls.topic,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = SkillCircleColors.Ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "with ${cls.partnerName}",
                            fontSize = 13.sp,
                            color = SkillCircleColors.Secondary
                        )
                        Text(
                            text = cls.timingLabel,
                            fontSize = 12.sp,
                            color = SkillCircleColors.Faint
                        )
                        if (completionNote != null) {
                            Text(
                                text = completionNote,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = SkillCircleColors.TagBlueText
                            )
                        }
                        if (reasonText != null) {
                            Text(
                                text = reasonText,
                                fontSize = 12.sp,
                                color = SkillCircleColors.Secondary
                            )
                        }
                        if (active) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (canRescheduleScheduledClass(cls)) {
                                    GlassChip(
                                        label = "Reschedule",
                                        selected = false,
                                        onClick = { rescheduleDialogClass = cls }
                                    )
                                }
                                if (canCancelScheduledClass(cls)) {
                                    GlassChip(
                                        label = "Cancel",
                                        selected = false,
                                        onClick = { cancelDialogClass = cls }
                                    )
                                }
                                if (canReportNoShowClass(cls)) {
                                    GlassChip(
                                        label = "No-show",
                                        selected = false,
                                        onClick = { noShowDialogClass = cls }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    joinDialogClass?.let { cls ->
        JoinClassGlassDialog(
            scheduledClass = cls,
            statusNote = sessionCompletionNote(cls, nowMs),
            reasonNote = resolveSessionReasonSummary(cls),
            onMarkCompleted = {
                joinDialogClass = null
                store.rateSheetClass = cls
            },
            onReschedule = if (canRescheduleScheduledClass(cls)) {
                {
                    joinDialogClass = null
                    rescheduleDialogClass = cls
                }
            } else null,
            onCancel = if (canCancelScheduledClass(cls)) {
                {
                    joinDialogClass = null
                    cancelDialogClass = cls
                }
            } else null,
            onReportNoShow = if (canReportNoShowClass(cls)) {
                {
                    joinDialogClass = null
                    noShowDialogClass = cls
                }
            } else null,
            onDismiss = { joinDialogClass = null }
        )
    }

    rescheduleDialogClass?.let { cls ->
        RescheduleClassDialog(
            scheduledClass = cls,
            onConfirm = { monthName, dayOfMonth, year, timingLabel, reason ->
                rescheduleDialogClass = null
                store.rescheduleScheduledClass(
                    scheduledClass = cls,
                    monthName = monthName,
                    dayOfMonth = dayOfMonth,
                    year = year,
                    timingLabel = timingLabel,
                    reason = reason
                )
            },
            onDismiss = { rescheduleDialogClass = null }
        )
    }

    cancelDialogClass?.let { cls ->
        CancelClassDialog(
            scheduledClass = cls,
            onConfirm = { reason ->
                cancelDialogClass = null
                store.cancelScheduledClass(cls, reason)
            },
            onDismiss = { cancelDialogClass = null }
        )
    }

    noShowDialogClass?.let { cls ->
        NoShowClassDialog(
            scheduledClass = cls,
            onConfirm = { reason ->
                noShowDialogClass = null
                store.reportNoShowClass(cls, reason)
            },
            onDismiss = { noShowDialogClass = null }
        )
    }
}

@Composable
private fun RescheduleClassDialog(
    scheduledClass: ScheduledClass,
    onConfirm: (monthName: String, dayOfMonth: Int, year: Int, timingLabel: String, reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    PlatformBackHandler(enabled = true) { onDismiss() }
    val today = remember { currentLocalDate() }
    val initialDate = remember(scheduledClass.id) {
        val current = resolveScheduledClassDate(scheduledClass)
        if (current != null && current >= today) current else today.plusDays(1)
    }
    var monthIndex by remember(scheduledClass.id) { mutableIntStateOf(initialDate.month - 1) }
    var year by remember(scheduledClass.id) { mutableIntStateOf(initialDate.year) }
    var day by remember(scheduledClass.id) { mutableIntStateOf(initialDate.dayOfMonth) }
    val initialMinutes = remember(scheduledClass.id) {
        val parsed = parseStartTimeMinutes(scheduledClass.timingLabel)
        if (parsed in 0..1439) parsed else 16 * 60
    }
    var hour24 by remember(scheduledClass.id) { mutableIntStateOf(initialMinutes / 60) }
    var minute by remember(scheduledClass.id) { mutableIntStateOf(initialMinutes % 60) }
    var reason by remember(scheduledClass.id) { mutableStateOf("") }
    var errorText by remember(scheduledClass.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SkillCircleColors.Base,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = "Reschedule class",
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = SkillCircleColors.Ink
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${scheduledClass.topic} with ${scheduledClass.partnerName}",
                    fontSize = 13.sp,
                    color = SkillCircleColors.Secondary
                )
                SkillCircleCalendarCard(
                    monthIndex = monthIndex,
                    year = year,
                    selectedDay = day,
                    showYearInTitle = true,
                    minDate = today,
                    onPreviousMonth = {
                        if (monthIndex == 0) {
                            monthIndex = 11
                            year -= 1
                        } else {
                            monthIndex -= 1
                        }
                        day = day.coerceAtMost(daysInGregorianMonth(year, monthIndex + 1))
                    },
                    onNextMonth = {
                        if (monthIndex == 11) {
                            monthIndex = 0
                            year += 1
                        } else {
                            monthIndex += 1
                        }
                        day = day.coerceAtMost(daysInGregorianMonth(year, monthIndex + 1))
                    },
                    onDayClick = {
                        day = it
                        errorText = null
                    }
                )
                SkillCircleTimePickerControls(
                    hour24 = hour24,
                    minute = minute,
                    onTimeChange = { h, m ->
                        hour24 = h
                        minute = m
                        errorText = null
                    }
                )
                GlassTextField(
                    value = reason,
                    onValueChange = { if (it.length <= MAX_REPORT_REASON_LENGTH) reason = it },
                    placeholder = "Reason for rescheduling (optional)",
                    singleLine = false,
                    height = 76.dp,
                    shape = RoundedCornerShape(16.dp)
                )
                Text(
                    text = "Your partner will be notified. Any pending completion confirmation resets.",
                    fontSize = 11.sp,
                    color = SkillCircleColors.Faint
                )
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        fontSize = 12.sp,
                        color = Color(0xFFB42318),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            PrimaryButton(
                text = "Save new time",
                height = 44.dp,
                fontSize = 14,
                onClick = {
                    val targetDate = CalendarDate(year, monthIndex + 1, day)
                    val timing = formatTimeRange12(hour24, minute, durationMinutes = 60)
                    val err = validateFutureScheduleProposal(
                        date = targetDate,
                        timingLabel = timing,
                        today = currentLocalDate(),
                        nowMinutesOfDay = currentTimeMinutesOfDay()
                    )
                    if (err != null) {
                        errorText = err
                    } else {
                        onConfirm(MONTH_NAMES[monthIndex], day, year, timing, reason.trim())
                    }
                },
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

@Composable
private fun CancelClassDialog(
    scheduledClass: ScheduledClass,
    onConfirm: (reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    PlatformBackHandler(enabled = true) { onDismiss() }
    var reason by remember(scheduledClass.id) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SkillCircleColors.Base,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = "Cancel class",
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = SkillCircleColors.Ink
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Cancel \"${scheduledClass.topic}\" with ${scheduledClass.partnerName}?",
                    fontSize = 14.sp,
                    color = SkillCircleColors.Ink
                )
                GlassTextField(
                    value = reason,
                    onValueChange = { if (it.length <= MAX_REPORT_REASON_LENGTH) reason = it },
                    placeholder = "Reason for cancelling (optional)",
                    singleLine = false,
                    height = 84.dp,
                    shape = RoundedCornerShape(16.dp)
                )
                Text(
                    text = "Your partner will be notified with your reason. No credit moves.",
                    fontSize = 12.sp,
                    color = SkillCircleColors.Faint
                )
            }
        },
        confirmButton = {
            PrimaryButton(
                text = "Cancel class",
                height = 44.dp,
                fontSize = 14,
                onClick = { onConfirm(reason.trim()) },
                modifier = Modifier.width(146.dp)
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Keep class", color = SkillCircleColors.Secondary, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun NoShowClassDialog(
    scheduledClass: ScheduledClass,
    onConfirm: (reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    PlatformBackHandler(enabled = true) { onDismiss() }
    var reason by remember(scheduledClass.id) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SkillCircleColors.Base,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = "Report no-show",
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = SkillCircleColors.Ink
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Mark \"${scheduledClass.topic}\" with ${scheduledClass.partnerName} as a no-show?",
                    fontSize = 14.sp,
                    color = SkillCircleColors.Ink
                )
                GlassTextField(
                    value = reason,
                    onValueChange = { if (it.length <= MAX_REPORT_REASON_LENGTH) reason = it },
                    placeholder = "Details / reason (optional)",
                    singleLine = false,
                    height = 84.dp,
                    shape = RoundedCornerShape(16.dp)
                )
                Text(
                    text = "Your partner will be notified and no credit will move.",
                    fontSize = 12.sp,
                    color = SkillCircleColors.Faint
                )
            }
        },
        confirmButton = {
            PrimaryButton(
                text = "Mark no-show",
                height = 44.dp,
                fontSize = 14,
                onClick = { onConfirm(reason.trim()) },
                modifier = Modifier.width(146.dp)
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Back", color = SkillCircleColors.Secondary, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

// ==================== 12_RATE_CLASS BOTTOM SHEET ====================

@Composable
fun RateClassSheet(
    scheduledClass: ScheduledClass?,
    balanceAfter: Int,
    onSubmit: (ScheduledClass, Int, Set<String>, String) -> Unit,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = scheduledClass != null,
        enter = fadeIn() + slideInVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            initialOffsetY = { it }
        ),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { it })
    ) {
        if (scheduledClass != null) {
            var stars by remember(scheduledClass.id) { mutableIntStateOf(4) }
            val chosenTags = remember(scheduledClass.id) { mutableStateListOf("Patient") }
            var review by remember(scheduledClass.id) { mutableStateOf("") }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    ),
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFFFBFBFB).copy(alpha = 0.96f),
                                    Color(0xFFF3F2EF).copy(alpha = 0.98f)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            Color.White,
                            RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Handle pill
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFC8C8CE))
                    )
                    Spacer(Modifier.height(20.dp))

                    // Dark check circle
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(SkillCircleColors.Ink),
                        contentAlignment = Alignment.Center
                    ) {
                        CheckIcon(tint = Color.White, size = 24.dp)
                    }
                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = if (scheduledClass.partnerId != null) {
                            "Confirm completion"
                        } else {
                            "Class completed"
                        },
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Ink
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (scheduledClass.partnerId != null) {
                            if (scheduledClass.partnerConfirmedCompletion) {
                                "Your partner confirmed — +1 credit unlocks on submit."
                            } else {
                                "1 credit moves once both confirm or after ${SESSION_COMPLETION_TIMEOUT_HOURS}h."
                            }
                        } else {
                            "1 credit moved for ${scheduledClass.partnerName.substringBefore(" ")}. Balance: $balanceAfter"
                        },
                        fontSize = 14.sp,
                        color = SkillCircleColors.Secondary
                    )
                    Spacer(Modifier.height(20.dp))

                    Text(
                        text = "How was ${scheduledClass.topic}?",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Ink
                    )
                    Spacer(Modifier.height(12.dp))

                    // Interactive 5 stars
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (i in 1..5) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { stars = i }
                                    .padding(2.dp)
                            ) {
                                SingleStarIcon(
                                    filled = i <= stars,
                                    tint = if (i <= stars) SkillCircleColors.Accent else SkillCircleColors.Secondary,
                                    size = 32.dp
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))

                    // Quick feedback chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SeedData.quickRateTags.take(3).forEach { tag ->
                            val isSelected = tag in chosenTags
                            GlassChip(
                                label = tag,
                                selected = isSelected,
                                onClick = {
                                    if (isSelected) chosenTags.remove(tag) else chosenTags.add(tag)
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))

                    GlassTextField(
                        value = review,
                        onValueChange = { if (it.length <= MAX_REVIEW_LENGTH) review = it },
                        placeholder = "Write a short review (optional)",
                        singleLine = false,
                        height = 84.dp,
                        shape = RoundedCornerShape(18.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${review.length}/$MAX_REVIEW_LENGTH",
                        fontSize = 11.sp,
                        color = SkillCircleColors.Faint
                    )
                    Spacer(Modifier.height(14.dp))

                    PrimaryButton(
                        text = "Submit review",
                        onClick = { onSubmit(scheduledClass, stars, chosenTags.toSet(), review) }
                    )
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
}

// ==================== 13_WALLET ====================

@Composable
fun WalletScreen(
    store: SkillCircleStore,
    modifier: Modifier = Modifier
) {
    var filterTab by remember { mutableStateOf("All") }

    val filteredHistory = remember(filterTab, store.historyItems.toList()) {
        val base = store.historyItems.toList()
        when (filterTab) {
            "Earned" -> base.filter { isCreditEarnedStatus(it.statusLabel) }
            "Spent" -> base.filter { isCreditSpentStatus(it.statusLabel) }
            else -> base
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        GlassTopBar(title = "Wallet", onBack = { store.navigateBack() })

        LazyColumn(
            state = store.listStateFor("wallet"),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Big dark hero card
            item {
                DarkGlassCard(cornerRadius = 28.dp, contentPadding = PaddingValues(22.dp)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Available balance",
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
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${store.timeCredits}",
                                fontSize = 58.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                letterSpacing = (-1.5).sp,
                                lineHeight = 60.sp,
                                modifier = Modifier.testTag("wallet_balance_value")
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "credits",
                                fontSize = 17.sp,
                                color = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        val rollout = store.weeklyRollout
                        if (store.timeCredits == 0) {
                            Text(
                                text = "Credits exhausted",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFFFB59C)
                            )
                            Spacer(Modifier.height(2.dp))
                        }
                        Text(
                            text = "Refills every Sunday · Next in ${rollout.countdownLabel}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }
            }

            // Earned / Spent 2-card grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Column {
                            Text("Earned", fontSize = 14.sp, color = SkillCircleColors.Secondary)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "+${store.earnedCredits}",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = SkillCircleColors.Success,
                                modifier = Modifier.testTag("wallet_earned_value")
                            )
                        }
                    }
                    GlassCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Column {
                            Text("Spent", fontSize = 14.sp, color = SkillCircleColors.Secondary)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "-${store.spentCredits}",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = SkillCircleColors.Accent,
                                modifier = Modifier.testTag("wallet_spent_value")
                            )
                        }
                    }
                }
            }

            // Weekly Credits Rollout Countdown Card
            item(key = "weekly_rollout") {
                val rollout = store.weeklyRollout
                val isExhausted = store.timeCredits <= 0
                GlassCard(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sunday credits rollout",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = SkillCircleColors.Ink
                            )
                            Text(
                                text = "In ${rollout.countdownLabel}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isExhausted) SkillCircleColors.Accent else SkillCircleColors.Success
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.72f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(rollout.progressFraction)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(if (isExhausted) SkillCircleColors.Accent else SkillCircleColors.Ink)
                            )
                        }
                        Text(
                            text = if (isExhausted) {
                                "Credits exhausted — refills every Sunday (next in ${rollout.countdownLabel}), or teach 1 hr to earn +1 credit now."
                            } else {
                                "Refills every Sunday up to $WEEKLY_CREDITS_ALLOWANCE free credits. Next refill in ${rollout.countdownLabel}."
                            },
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = if (isExhausted) SkillCircleColors.Accent else SkillCircleColors.Secondary
                        )
                    }
                }
            }

            // History header + filter chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "History",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Ink
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All", "Earned", "Spent").forEach { f ->
                            GlassChip(
                                label = f,
                                selected = filterTab == f,
                                onClick = { filterTab = f },
                                modifier = Modifier.testTag("wallet_filter_${f.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Grouped ledger glass card (strictly backed by server credit_ledger when synced)
            item {
                val ledgerRows = store.creditLedger.toList()
                val filteredLedger = remember(filterTab, ledgerRows) {
                    when (filterTab) {
                        "Earned" -> ledgerRows.filter { it.amount > 0 }
                        "Spent" -> ledgerRows.filter { it.amount < 0 }
                        else -> ledgerRows
                    }
                }
                GlassCard(
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Column {
                        if (ledgerRows.isNotEmpty()) {
                            filteredLedger.forEachIndexed { idx, entry ->
                                val isEarned = entry.amount > 0
                                val isSpent = entry.amount < 0
                                WalletHistoryRow(
                                    isCredit = isEarned,
                                    isSpent = isSpent,
                                    title = entry.title.ifBlank { entry.entryType.name },
                                    subtitle = listOf(entry.subtitle, entry.dateLabel)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" · "),
                                    amountText = if (isEarned) "+${entry.amount}" else "${entry.amount}"
                                )
                                if (idx < filteredLedger.lastIndex) {
                                    HorizontalDivider(color = SkillCircleColors.Hairline)
                                }
                            }
                        } else {
                            filteredHistory.forEach { item ->
                                WalletHistoryRow(
                                    isCredit = false,
                                    isSpent = false,
                                    title = item.title,
                                    subtitle = "${item.subtitle} · ${item.dateLabel}",
                                    amountText = item.statusLabel
                                )
                                HorizontalDivider(color = SkillCircleColors.Hairline)
                            }
                            if (filterTab != "Spent" && !store.hasSyncedCreditLedger && store.currentUserId == null) {
                                WalletHistoryRow(
                                    isCredit = true,
                                    isSpent = false,
                                    title = "Starter credits",
                                    subtitle = "Welcome to SkillCircle",
                                    amountText = "+${store.starterCredits}"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletHistoryRow(
    isCredit: Boolean,
    isSpent: Boolean,
    title: String,
    subtitle: String,
    amountText: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isCredit -> SkillCircleColors.TagMintBg
                        isSpent -> SkillCircleColors.TagPeachBg
                        else -> SkillCircleColors.TagBlueBg
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isCredit) {
                TrendingUpIcon(tint = SkillCircleColors.Ink, size = 18.dp)
            } else {
                SwapArrowsIcon(tint = SkillCircleColors.Ink, size = 18.dp)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = SkillCircleColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = SkillCircleColors.Secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = amountText,
            fontSize = if (isCredit || isSpent) 16.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            color = when {
                isCredit -> SkillCircleColors.Success
                isSpent -> SkillCircleColors.Accent
                else -> SkillCircleColors.Secondary
            }
        )
    }
}

// ==================== 14_NOTIFICATIONS ====================

@Composable
fun NotificationsScreen(
    store: SkillCircleStore,
    modifier: Modifier = Modifier
) {
    // Only show real persisted notifications from backend (#34, #70).
    // Never generate fake notifications client-side.
    val combinedNotifications = store.notifications.toList()

    val todayItems = combinedNotifications.filter { it.isToday }
    val earlierItems = combinedNotifications.filterNot { it.isToday }
    val onNotificationClick: (UiNotification) -> Unit = { notif ->
        store.markNotificationRead(notif.id)
        when (notif.kind) {
            "message" -> {
                val targetThread = notif.threadId
                if (!targetThread.isNullOrBlank()) {
                    store.markThreadRead(targetThread)
                    store.navigate(AppRoute.ChatThread(targetThread))
                } else {
                    store.navigate(AppRoute.Messages)
                }
            }
            "swap", "accept" -> {
                val targetTab = notif.swapTab ?: if (notif.kind == "accept") SwapTab.SEND else SwapTab.RECEIVED
                store.onSwapTabViewed(targetTab)
                store.navigate(AppRoute.Swap(targetTab))
            }
            "clock", "class_reminder" -> store.navigate(AppRoute.TimeTable)
            "community", "workshop" -> store.navigate(AppRoute.Community())
            "wallet" -> store.navigate(AppRoute.Wallet)
            else -> store.navigate(AppRoute.History)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        GlassTopBar(title = "Notifications", onBack = { store.navigateBack() })

        LazyColumn(
            state = store.listStateFor("notifications"),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (store.notificationsEnabled && !store.hasNotificationPermission) {
                item(key = "notification_permission_banner") {
                    GlassCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Notifications are turned off",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SkillCircleColors.Ink
                            )
                            Text(
                                text = if (store.notificationPermissionDenied) {
                                    "Allow SkillCircle in device settings to get chat messages, swap updates, and class reminders when the app is closed."
                                } else {
                                    "Turn on notifications to get chat messages, swap updates, and class reminders when the app is closed."
                                },
                                fontSize = 13.sp,
                                color = SkillCircleColors.Secondary
                            )
                            SecondaryButton(
                                text = if (store.notificationPermissionDenied) "Open settings" else "Enable notifications",
                                height = 38.dp,
                                onClick = {
                                    store.requestNotificationPermissionIfNeeded(
                                        force = true,
                                        openSettingsIfDenied = true
                                    )
                                },
                                modifier = Modifier.width(180.dp)
                            )
                        }
                    }
                }
            }

            store.notificationsError?.let { err ->
                item(key = "notifications_error") {
                    GlassCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Could not load notifications",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SkillCircleColors.Ink
                            )
                            Text(
                                text = err,
                                fontSize = 13.sp,
                                color = SkillCircleColors.Secondary
                            )
                            SecondaryButton(
                                text = "Retry",
                                height = 40.dp,
                                onClick = { store.refreshNotifications() },
                                modifier = Modifier.width(120.dp)
                            )
                        }
                    }
                }
            }

            if (store.isLoadingNotifications && combinedNotifications.isEmpty()) {
                item(key = "notifications_loading") {
                    GlassCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Loading notifications…",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = SkillCircleColors.Secondary
                            )
                        }
                    }
                }
            } else if (combinedNotifications.isEmpty() && store.notificationsError == null) {
                item {
                    GlassCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "You're all caught up",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SkillCircleColors.Ink
                            )
                            Text(
                                text = "Swap updates, chat messages, class reminders, and credit alerts will appear here.",
                                fontSize = 13.sp,
                                color = SkillCircleColors.Secondary
                            )
                            Spacer(Modifier.height(4.dp))
                            SecondaryButton(
                                text = "Refresh",
                                height = 38.dp,
                                onClick = { store.refreshNotifications() },
                                modifier = Modifier.width(120.dp)
                            )
                        }
                    }
                }
            } else {
                item {
                    val unreadCount = store.unreadNotificationsCount
                    val sectionLabel = buildString {
                        append(if (todayItems.isNotEmpty()) "Recent" else "Notifications")
                        if (unreadCount > 0) {
                            append(" · ")
                            append(unreadCount)
                            append(" unread")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sectionLabel,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SkillCircleColors.Secondary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Refresh",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = SkillCircleColors.Secondary,
                                modifier = Modifier.clickable { store.refreshNotifications() }
                            )
                            if (unreadCount > 0) {
                                Text(
                                    text = "Mark all read",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SkillCircleColors.Accent,
                                    modifier = Modifier.clickable { store.markAllNotificationsRead() }
                                )
                            }
                        }
                    }
                }

                items(todayItems, key = { it.id }) { notif ->
                    NotificationGlassCard(
                        item = notif,
                        onClick = { onNotificationClick(notif) }
                    )
                }
            }

            if (earlierItems.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Earlier",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Secondary
                    )
                }
                items(earlierItems, key = { it.id }) { notif ->
                    NotificationGlassCard(
                        item = notif,
                        onClick = { onNotificationClick(notif) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationGlassCard(
    item: UiNotification,
    onClick: () -> Unit
) {
    val darkBadge = item.unread && isProminentNotificationKind(item.kind)
    GlassCard(
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (darkBadge) SkillCircleColors.Ink else Color.White.copy(alpha = 0.85f))
                    .border(
                        width = if (darkBadge) 0.dp else 0.8.dp,
                        color = Color.White,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                val tint = if (darkBadge) Color.White else SkillCircleColors.Ink
                when (item.kind) {
                    "message" -> ChatBubbleOutlineIcon(tint = tint, size = 18.dp)
                    "swap" -> SwapArrowsIcon(tint = tint, size = 18.dp)
                    "accept" -> CheckIcon(tint = tint, size = 18.dp)
                    "clock", "class_reminder" -> ClockHistoryIcon(tint = tint, size = 18.dp)
                    "star" -> SingleStarIcon(filled = false, tint = tint, size = 18.dp)
                    "community", "workshop" -> UsersGroupIcon(tint = tint, size = 18.dp)
                    else -> WalletCardIcon(tint = tint, size = 18.dp)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SkillCircleColors.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.subtitle,
                    fontSize = 13.sp,
                    color = SkillCircleColors.Secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = item.timeLabel,
                    fontSize = 12.sp,
                    color = SkillCircleColors.Faint
                )
                Spacer(Modifier.height(6.dp))
                if (item.unread) {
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

// ==================== 16_ACCOUNT ====================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountScreen(
    store: SkillCircleStore,
    modifier: Modifier = Modifier
) {
    val uid = store.currentUserId
    LaunchedEffect(uid) {
        if (uid != null) {
            store.loadReviewsFor(uid)
        }
    }
    val myReviews = remember(uid, store.reviewsRevision) {
        if (uid != null) store.reviewsFor(uid) else emptyList()
    }
    val myDisplayedRating = remember(uid, store.reviewsRevision, store.profileRating) {
        if (uid != null) store.realRatingFor(uid, store.profileRating) else 0f
    }
    val skillsSummary = store.parsedTeachSkills()
        .joinToString(" · ") { it.name }
        .ifBlank { store.userProfile.skillOwned.ifBlank { "Add your skills" } }

    LazyColumn(
        state = store.listStateFor("account"),
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row: "Account" + sun/settings icon button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Account",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = SkillCircleColors.Ink,
                    letterSpacing = (-0.6).sp
                )
                GlassIconButton(onClick = { store.navigate(AppRoute.Settings) }) {
                    SettingsSunIcon(tint = SkillCircleColors.Ink, size = 19.dp)
                }
            }
        }

        // Profile summary card
        item {
            GlassCard(
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(18.dp),
                onClick = { store.navigate(AppRoute.PersonalBio(fromAccount = true)) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatarImage(profile = store.userProfile, size = 56.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = store.userProfile.fullName,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = SkillCircleColors.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (store.userProfile.username.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "@${store.userProfile.username}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SkillCircleColors.Accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = skillsSummary,
                            fontSize = 14.sp,
                            color = SkillCircleColors.Secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Free: ${store.myAvailabilitySummary()}",
                            fontSize = 12.sp,
                            color = SkillCircleColors.Faint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    ChevronRightIcon(tint = SkillCircleColors.Secondary, size = 18.dp)
                }
            }
        }

        // Profile completeness card (#64)
        item(key = "account_profile_completeness") {
            val comp = store.profileCompleteness
            ProfileCompletenessCard(
                completeness = comp,
                title = "Profile completeness",
                actionLabel = if (!comp.isMatchable) "Finish setup" else null,
                onActionClick = if (!comp.isMatchable) {
                    { store.openFinishSetup(fromAccount = true) }
                } else {
                    null
                },
                onMissingItemClick = { item ->
                    store.navigate(resolveCompletenessSetupRoute(item, fromAccount = true))
                }
            )
        }

        // Prompt already-created accounts without a username to set one quickly
        if (store.userProfile.username.isBlank()) {
            item(key = "add_username_prompt") {
                var usernameDraft by remember { mutableStateOf("") }
                GlassCard(
                    cornerRadius = 24.dp,
                    strong = true,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Add your username",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = SkillCircleColors.Ink
                        )
                        Text(
                            text = "Pick a unique @username so people can find your profile quickly in Explore.",
                            fontSize = 13.sp,
                            color = SkillCircleColors.Secondary
                        )
                        GlassTextField(
                            value = usernameDraft,
                            onValueChange = { raw ->
                                usernameDraft = raw.replace(" ", "").removePrefix("@").lowercase().take(24)
                            },
                            placeholder = "Username (e.g. aarav_dev)",
                            leading = {
                                Text(
                                    text = "@",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SkillCircleColors.Secondary
                                )
                            }
                        )
                        val usernameDraftError = if (usernameDraft.isNotBlank()) validateUsernameFull(usernameDraft) else null
                        if (usernameDraftError != null) {
                            Text(
                                text = usernameDraftError,
                                fontSize = 12.sp,
                                color = SkillCircleColors.Accent
                            )
                        }
                        PrimaryButton(
                            text = if (store.isSavingUsername) "Checking..." else "Save username",
                            height = 44.dp,
                            fontSize = 14,
                            enabled = !store.isSavingUsername,
                            onClick = { store.updateUsername(usernameDraft) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // 3 Stat Cards: Credits / Swaps / Rating
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AccountStatGlassCard(
                    value = "${store.timeCredits}",
                    label = "Credits",
                    onClick = { store.navigate(AppRoute.Wallet) },
                    modifier = Modifier.weight(1f)
                )
                AccountStatGlassCard(
                    value = "${store.swapsCount.coerceAtLeast(store.swaps.size)}",
                    label = "Swaps",
                    onClick = { store.navigate(AppRoute.Swap()) },
                    modifier = Modifier.weight(1f)
                )
                AccountStatGlassCard(
                    value = if (myDisplayedRating > 0f) "$myDisplayedRating" else "—",
                    label = if (myReviews.isNotEmpty()) "Rating (${myReviews.size})" else "Rating",
                    onClick = { store.navigate(AppRoute.History) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Recent real reviews card (#60)
        item(key = "account_reviews_card") {
            GlassCard(
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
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
                            text = formatReviewCountLabel(myReviews.size),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = SkillCircleColors.Secondary
                        )
                    }
                    if (myReviews.isEmpty()) {
                        Text(
                            text = "No reviews yet. Reviews from your completed sessions will appear here.",
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = SkillCircleColors.Secondary
                        )
                    } else {
                        if (myDisplayedRating > 0f) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StarRatingRow(rating = myDisplayedRating, starSize = 14.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "$myDisplayedRating average",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SkillCircleColors.Ink
                                )
                            }
                        }
                        myReviews.take(3).forEach { rev ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    GlassAvatar(
                                        initials = initialsFromName(rev.reviewerName),
                                        size = 32.dp,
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
                                        StarRatingRow(rating = rev.stars.toFloat(), starSize = 12.dp)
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
                }
            }
        }

        // Grouped Settings Card
        item {
            GlassCard(
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)
            ) {
                Column {
                    AccountMenuRow(
                        label = "Personal details",
                        icon = { PersonNavIcon(tint = SkillCircleColors.Ink, size = 19.dp) },
                        onClick = { store.navigate(AppRoute.PersonalBio(fromAccount = true)) }
                    )
                    HorizontalDivider(color = SkillCircleColors.Hairline)
                    AccountMenuRow(
                        label = "My skills",
                        icon = { ChatBubbleOutlineIcon(tint = SkillCircleColors.Ink, size = 19.dp) },
                        onClick = { store.navigate(AppRoute.PersonalCore(fromAccount = true)) }
                    )
                    HorizontalDivider(color = SkillCircleColors.Hairline)
                    AccountMenuRow(
                        label = "Availability",
                        icon = { CalendarIcon(tint = SkillCircleColors.Ink, size = 19.dp) },
                        onClick = { store.navigate(AppRoute.PersonalAvailability(fromAccount = true)) }
                    )
                    HorizontalDivider(color = SkillCircleColors.Hairline)
                    AccountMenuRow(
                        label = "Timetable",
                        icon = { CalendarIcon(tint = SkillCircleColors.Ink, size = 19.dp) },
                        onClick = { store.navigate(AppRoute.TimeTable) }
                    )
                    HorizontalDivider(color = SkillCircleColors.Hairline)
                    AccountMenuRow(
                        label = "Wallet",
                        icon = { WalletCardIcon(tint = SkillCircleColors.Ink, size = 19.dp) },
                        onClick = { store.navigate(AppRoute.Wallet) }
                    )
                    HorizontalDivider(color = SkillCircleColors.Hairline)
                    AccountMenuRow(
                        label = "History",
                        icon = { ClockHistoryIcon(tint = SkillCircleColors.Ink, size = 19.dp) },
                        onClick = { store.navigate(AppRoute.History) }
                    )
                    HorizontalDivider(color = SkillCircleColors.Hairline)
                    AccountMenuRow(
                        label = "Account settings",
                        icon = { SettingsSunIcon(tint = SkillCircleColors.Ink, size = 19.dp) },
                        onClick = { store.navigate(AppRoute.Settings) }
                    )
                    HorizontalDivider(color = SkillCircleColors.Hairline)
                    AccountMenuRow(
                        label = "Privacy and safety",
                        icon = { ShieldCheckIcon(tint = SkillCircleColors.Ink, size = 19.dp) },
                        onClick = { store.openExternalLink(AppLinks.PRIVACY_POLICY_URL) }
                    )
                    HorizontalDivider(color = SkillCircleColors.Hairline)
                    AccountMenuRow(
                        label = "Help and feedback",
                        icon = { HelpCircleIcon(tint = SkillCircleColors.Ink, size = 19.dp) },
                        onClick = { store.showHelpDialog = true }
                    )
                    if (store.isAdmin) {
                        HorizontalDivider(color = SkillCircleColors.Hairline)
                        AccountMenuRow(
                            label = "Admin dashboard",
                            icon = { UsersGroupIcon(tint = SkillCircleColors.Accent, size = 19.dp) },
                            onClick = { store.navigate(AppRoute.Admin) }
                        )
                    }
                }
            }
        }

        // Log out card
        item {
            GlassCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                onClick = { store.logout() },
                modifier = Modifier.testTag("account_logout_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LogOutIcon(tint = SkillCircleColors.Accent, size = 20.dp)
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = "Log out",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SkillCircleColors.Accent
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountStatGlassCard(
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Column {
            Text(
                text = value,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = SkillCircleColors.Ink
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                color = SkillCircleColors.Secondary
            )
        }
    }
}

@Composable
private fun AccountMenuRow(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = SkillCircleColors.Ink,
            modifier = Modifier.weight(1f)
        )
        ChevronRightIcon(tint = SkillCircleColors.Faint, size = 16.dp)
    }
}

// ==================== 17_ADMIN ====================

@Composable
fun AdminScreen(
    store: SkillCircleStore,
    modifier: Modifier = Modifier
) {
    val selectedTab = store.adminSelectedTab // 0: Overview, 1: Users, 2: Reports, 3: Skills

    if (!store.isAdmin) {
        Column(modifier = modifier.fillMaxSize()) {
            GlassTopBar(title = "Admin", onBack = { store.navigateBack() })
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                GlassCard {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Admin access only",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = SkillCircleColors.Ink
                        )
                        Text(
                            text = "This dashboard is restricted to accounts with Admin privileges.",
                            fontSize = 14.sp,
                            color = SkillCircleColors.Secondary
                        )
                        PrimaryButton(
                            text = "Back to Home",
                            onClick = { store.replaceRoot(AppRoute.Home) }
                        )
                    }
                }
            }
        }
        return
    }

    LaunchedEffect(store.isAdmin, store.currentUserId) {
        if (store.isAdmin) {
            store.refreshAdminReports()
        }
    }

    var reportStatusFilter by remember { mutableStateOf(REPORT_STATUS_OPEN) }
    var activeReportToResolve by remember { mutableStateOf<AdminReportItem?>(null) }
    var contentSection by remember { mutableStateOf(0) } // 0: Skills, 1: Courses, 2: Articles
    var showCourseEditor by remember { mutableStateOf(false) }
    var editingCourse by remember { mutableStateOf<Course?>(null) }
    var courseToDelete by remember { mutableStateOf<Course?>(null) }
    var showArticleEditor by remember { mutableStateOf(false) }
    var editingArticle by remember { mutableStateOf<ExploreArticle?>(null) }
    var articleToDelete by remember { mutableStateOf<ExploreArticle?>(null) }

    val openReportsList = filterAdminReportsByStatus(store.adminReports, REPORT_STATUS_OPEN)
    val reviewedReportsList = filterAdminReportsByStatus(store.adminReports, REPORT_STATUS_REVIEWED)
    val dismissedReportsList = filterAdminReportsByStatus(store.adminReports, REPORT_STATUS_DISMISSED)
    val openReports = openReportsList.size
    val filteredAdminReports = filterAdminReportsByStatus(store.adminReports, reportStatusFilter)

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 124.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Admin top bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SkillCircleLogoMark(size = 26.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "SkillCircle",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SkillCircleColors.Ink
                    )
                    Spacer(Modifier.width(10.dp))
                    GlassTag(text = "Admin", dark = true)
                    Spacer(Modifier.weight(1f))
                    GlassIconButton(onClick = { store.navigateBack() }) {
                        MoreDotsIcon(tint = SkillCircleColors.Ink, size = 18.dp)
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    item {
                        Column {
                            Text(
                                text = "Overview",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = SkillCircleColors.Ink,
                                letterSpacing = (-0.6).sp
                            )
                            Text(
                                text = currentLocalDate().formatMonthYearHeader(),
                                fontSize = 14.sp,
                                color = SkillCircleColors.Secondary
                            )
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                DarkGlassCard(
                                    modifier = Modifier.weight(1f),
                                    cornerRadius = 24.dp,
                                    contentPadding = PaddingValues(18.dp)
                                ) {
                                    Column {
                                        Text("${store.mentors.size + store.directoryUsers.size}", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        Spacer(Modifier.height(4.dp))
                                        Text("Profiles", fontSize = 13.sp, color = Color.White.copy(alpha = 0.72f))
                                    }
                                }
                                GlassCard(
                                    modifier = Modifier.weight(1f),
                                    cornerRadius = 24.dp,
                                    contentPadding = PaddingValues(18.dp)
                                ) {
                                    Column {
                                        Text("${store.swaps.size}", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                                        Spacer(Modifier.height(4.dp))
                                        Text("Swaps loaded", fontSize = 13.sp, color = SkillCircleColors.Secondary)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                GlassCard(
                                    modifier = Modifier.weight(1f),
                                    cornerRadius = 24.dp,
                                    contentPadding = PaddingValues(18.dp)
                                ) {
                                    Column {
                                        Text("${store.scheduledClasses.size}", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                                        Spacer(Modifier.height(4.dp))
                                        Text("Classes", fontSize = 13.sp, color = SkillCircleColors.Secondary)
                                    }
                                }
                                GlassCard(
                                    modifier = Modifier.weight(1f),
                                    cornerRadius = 24.dp,
                                    contentPadding = PaddingValues(18.dp)
                                ) {
                                    Column {
                                        Text("$openReports", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                                        Spacer(Modifier.height(4.dp))
                                        Text("Open reports", fontSize = 13.sp, color = SkillCircleColors.Secondary)
                                    }
                                }
                            }
                        }
                    }

                    // Classes per month bar chart
                    item {
                        val maxVal = (SeedData.adminMonthlyClasses.maxOrNull() ?: 124).toFloat()
                        GlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(18.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text(
                                    text = "Classes per month (sample data)",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SkillCircleColors.Ink
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(128.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    SeedData.adminMonthlyClasses.forEachIndexed { idx, count ->
                                        val isLast = idx == SeedData.adminMonthlyClasses.lastIndex
                                        val frac = (count / maxVal).coerceIn(0.18f, 1f)
                                        Box(
                                            modifier = Modifier
                                                .width(15.dp)
                                                .fillMaxHeight(frac)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    if (isLast) SkillCircleColors.Accent
                                                    else if (idx >= SeedData.adminMonthlyClasses.lastIndex - 1) SkillCircleColors.Ink
                                                    else Color(0xFF28282D)
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Reports",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = SkillCircleColors.Ink
                            )
                            Text(
                                text = "See all",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = SkillCircleColors.Secondary,
                                modifier = Modifier.clickable { store.adminSelectedTab = 2 }
                            )
                        }
                    }

                    if (store.isLoadingAdminReports && store.adminReports.isEmpty()) {
                        item {
                            GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
                                Text("Loading moderation reports...", fontSize = 14.sp, color = SkillCircleColors.Secondary)
                            }
                        }
                    } else if (!store.adminReportsError.isNullOrBlank() && store.adminReports.isEmpty()) {
                        item {
                            GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Could not load reports", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                                    Text(store.adminReportsError.orEmpty(), fontSize = 13.sp, color = SkillCircleColors.Secondary)
                                    SecondaryButton(text = "Retry", height = 40.dp, onClick = { store.refreshAdminReports() }, modifier = Modifier.width(120.dp))
                                }
                            }
                        }
                    } else if (openReportsList.isEmpty()) {
                        item {
                            GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
                                Text("No open reports right now.", fontSize = 14.sp, color = SkillCircleColors.Secondary)
                            }
                        }
                    } else {
                        items(openReportsList.take(5), key = { it.id }) { report ->
                            AdminReportGlassRow(
                                report = report,
                                onReview = { activeReportToResolve = report }
                            )
                        }
                    }
                }

                1 -> {
                    item {
                        Text(
                            text = "Members",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = SkillCircleColors.Ink
                        )
                    }
                    items(store.mentors, key = { it.id }) { mentor ->
                        GlassCard(
                            cornerRadius = 22.dp,
                            contentPadding = PaddingValues(16.dp),
                            onClick = { store.navigate(AppRoute.MentorProfile(mentor.id, mentor.role)) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GlassAvatar(initials = initialsFromName(mentor.name), size = 44.dp, toneSeed = mentor.id)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mentor.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                                    Text("${mentor.role} · ${mentor.swapsLabel}", fontSize = 13.sp, color = SkillCircleColors.Secondary)
                                }
                                GlassTag(text = "Active", backgroundColor = SkillCircleColors.TagMintBg, textColor = SkillCircleColors.TagMintText)
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Reports",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = SkillCircleColors.Ink
                            )
                            TextButton(
                                enabled = !store.isLoadingAdminReports,
                                onClick = { store.refreshAdminReports() }
                            ) {
                                Text(
                                    text = if (store.isLoadingAdminReports) "Refreshing..." else "Refresh",
                                    color = SkillCircleColors.Accent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassChip(
                                label = "Open ($openReports)",
                                selected = reportStatusFilter == REPORT_STATUS_OPEN,
                                onClick = { reportStatusFilter = REPORT_STATUS_OPEN }
                            )
                            GlassChip(
                                label = "Reviewed (${reviewedReportsList.size})",
                                selected = reportStatusFilter == REPORT_STATUS_REVIEWED,
                                onClick = { reportStatusFilter = REPORT_STATUS_REVIEWED }
                            )
                            GlassChip(
                                label = "Dismissed (${dismissedReportsList.size})",
                                selected = reportStatusFilter == REPORT_STATUS_DISMISSED,
                                onClick = { reportStatusFilter = REPORT_STATUS_DISMISSED }
                            )
                            GlassChip(
                                label = "All (${store.adminReports.size})",
                                selected = reportStatusFilter == "all",
                                onClick = { reportStatusFilter = "all" }
                            )
                        }
                    }
                    if (!store.adminReportsError.isNullOrBlank()) {
                        item {
                            GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Could not load reports", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                                    Text(store.adminReportsError.orEmpty(), fontSize = 13.sp, color = SkillCircleColors.Secondary)
                                    SecondaryButton(text = "Retry", height = 40.dp, onClick = { store.refreshAdminReports() }, modifier = Modifier.width(120.dp))
                                }
                            }
                        }
                    }
                    if (store.isLoadingAdminReports && store.adminReports.isEmpty()) {
                        item {
                            GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
                                Text("Loading moderation queue...", fontSize = 14.sp, color = SkillCircleColors.Secondary)
                            }
                        }
                    } else if (filteredAdminReports.isEmpty() && store.adminReportsError.isNullOrBlank()) {
                        item {
                            GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
                                Text(
                                    text = when (reportStatusFilter) {
                                        REPORT_STATUS_OPEN -> "No open reports right now."
                                        REPORT_STATUS_REVIEWED -> "No reviewed reports yet."
                                        REPORT_STATUS_DISMISSED -> "No dismissed reports yet."
                                        else -> "No reports found."
                                    },
                                    fontSize = 14.sp,
                                    color = SkillCircleColors.Secondary
                                )
                            }
                        }
                    } else {
                        items(filteredAdminReports, key = { it.id }) { report ->
                            AdminReportGlassRow(
                                report = report,
                                onReview = { activeReportToResolve = report }
                            )
                        }
                    }
                }

                else -> {
                    item {
                        Text(
                            text = when (contentSection) {
                                1 -> "Courses"
                                2 -> "Articles"
                                else -> "Top skills"
                            },
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = SkillCircleColors.Ink
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassChip(
                                label = "Skills",
                                selected = contentSection == 0,
                                onClick = { contentSection = 0 }
                            )
                            GlassChip(
                                label = "Courses (${store.courses.size})",
                                selected = contentSection == 1,
                                onClick = { contentSection = 1 }
                            )
                            GlassChip(
                                label = "Articles (${store.articles.size})",
                                selected = contentSection == 2,
                                onClick = { contentSection = 2 }
                            )
                        }
                    }

                    when (contentSection) {
                        1 -> {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Editable without app release",
                                        fontSize = 13.sp,
                                        color = SkillCircleColors.Secondary
                                    )
                                    PrimaryButton(
                                        text = "+ New course",
                                        height = 38.dp,
                                        fontSize = 13,
                                        onClick = {
                                            editingCourse = null
                                            showCourseEditor = true
                                        },
                                        modifier = Modifier.width(136.dp)
                                    )
                                }
                            }
                            if (store.courses.isEmpty()) {
                                item {
                                    GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
                                        Text("No courses yet. Tap + New course to add one.", fontSize = 14.sp, color = SkillCircleColors.Secondary)
                                    }
                                }
                            } else {
                                items(store.courses, key = { "admin_course_${it.id}" }) { course ->
                                    GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp)) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = course.title,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SkillCircleColors.Ink,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                GlassTag(
                                                    text = if (course.isPublished) "Live" else "Draft",
                                                    backgroundColor = if (course.isPublished) SkillCircleColors.TagMintBg else SkillCircleColors.TagPeachBg,
                                                    textColor = if (course.isPublished) SkillCircleColors.TagMintText else SkillCircleColors.TagPeachText
                                                )
                                            }
                                            Text(
                                                text = "${course.category} · ${course.instructor} · ${course.lessons.size} lessons · ${formatEnrollmentCountLabel(course.enrolledCount)}",
                                                fontSize = 12.sp,
                                                color = SkillCircleColors.Secondary
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                TextButton(onClick = {
                                                    editingCourse = course
                                                    showCourseEditor = true
                                                }) {
                                                    Text("Edit", color = SkillCircleColors.Accent, fontWeight = FontWeight.SemiBold)
                                                }
                                                TextButton(onClick = { courseToDelete = course }) {
                                                    Text("Delete", color = SkillCircleColors.Secondary)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Editable without app release",
                                        fontSize = 13.sp,
                                        color = SkillCircleColors.Secondary
                                    )
                                    PrimaryButton(
                                        text = "+ New article",
                                        height = 38.dp,
                                        fontSize = 13,
                                        onClick = {
                                            editingArticle = null
                                            showArticleEditor = true
                                        },
                                        modifier = Modifier.width(136.dp)
                                    )
                                }
                            }
                            if (store.articles.isEmpty()) {
                                item {
                                    GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
                                        Text("No articles yet. Tap + New article to add one.", fontSize = 14.sp, color = SkillCircleColors.Secondary)
                                    }
                                }
                            } else {
                                items(store.articles, key = { "admin_article_${it.id}" }) { article ->
                                    GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp)) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = article.title,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SkillCircleColors.Ink,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                GlassTag(
                                                    text = if (article.isPublished) "Live" else "Draft",
                                                    backgroundColor = if (article.isPublished) SkillCircleColors.TagMintBg else SkillCircleColors.TagPeachBg,
                                                    textColor = if (article.isPublished) SkillCircleColors.TagMintText else SkillCircleColors.TagPeachText
                                                )
                                            }
                                            Text(
                                                text = listOfNotNull(
                                                    article.authorName,
                                                    if (article.isFeatured) "Featured" else null
                                                ).joinToString(" · ").ifEmpty { "Editorial" },
                                                fontSize = 12.sp,
                                                color = SkillCircleColors.Secondary
                                            )
                                            Text(
                                                text = article.excerpt,
                                                fontSize = 12.sp,
                                                color = SkillCircleColors.Secondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                TextButton(onClick = {
                                                    editingArticle = article
                                                    showArticleEditor = true
                                                }) {
                                                    Text("Edit", color = SkillCircleColors.Accent, fontWeight = FontWeight.SemiBold)
                                                }
                                                TextButton(onClick = { articleToDelete = article }) {
                                                    Text("Delete", color = SkillCircleColors.Secondary)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            items(SeedData.exploreCategories.drop(1)) { skillCat ->
                                val count = store.mentors.count { m ->
                                    m.role.contains(skillCat, true) || m.categoryTags.any { it.contains(skillCat, true) }
                                }
                                GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(skillCat, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                                        Text(
                                            text = "$count active mentors",
                                            fontSize = 13.sp,
                                            color = SkillCircleColors.Secondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!usesNativeAppleChrome) {
            FloatingAdminTabBar(
                selectedIndex = selectedTab,
                onSelectIndex = { store.adminSelectedTab = it },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    activeReportToResolve?.let { targetReport ->
        var resolutionNote by remember(targetReport.id) { mutableStateOf(targetReport.resolutionNote) }
        AlertDialog(
            onDismissRequest = { activeReportToResolve = null },
            containerColor = SkillCircleColors.Base,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text(
                    text = "Review report: ${targetReport.name}",
                    fontWeight = FontWeight.Bold,
                    color = SkillCircleColors.Ink
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Reason: ${targetReport.reason}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SkillCircleColors.Ink
                    )
                    if (targetReport.details.isNotBlank()) {
                        Text(
                            text = targetReport.details,
                            fontSize = 13.sp,
                            color = SkillCircleColors.Secondary
                        )
                    }
                    GlassTextField(
                        value = resolutionNote,
                        onValueChange = { if (it.length <= MAX_REPORT_DETAILS_LENGTH) resolutionNote = it },
                        placeholder = "Optional resolution note...",
                        height = 72.dp,
                        singleLine = false
                    )
                }
            },
            confirmButton = {
                PrimaryButton(
                    text = "Mark reviewed",
                    height = 42.dp,
                    fontSize = 14,
                    onClick = {
                        store.resolveAdminReport(
                            reportId = targetReport.id,
                            status = REPORT_STATUS_REVIEWED,
                            note = resolutionNote
                        )
                        activeReportToResolve = null
                    },
                    modifier = Modifier.width(142.dp)
                )
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            store.resolveAdminReport(
                                reportId = targetReport.id,
                                status = REPORT_STATUS_DISMISSED,
                                note = resolutionNote
                            )
                            activeReportToResolve = null
                        }
                    ) {
                        Text("Dismiss", color = SkillCircleColors.Accent)
                    }
                    TextButton(onClick = { activeReportToResolve = null }) {
                        Text("Cancel", color = SkillCircleColors.Secondary)
                    }
                }
            }
        )
    }

    if (showCourseEditor) {
        AdminCourseEditorDialog(
            existing = editingCourse,
            isSaving = store.isSavingContentItem,
            onSave = { title, instructor, category, duration, thumbKey, summary, lessonsText, isPublished ->
                store.saveAdminCourse(
                    existingId = editingCourse?.id,
                    title = title,
                    instructor = instructor,
                    category = category,
                    durationLabel = duration,
                    thumbnailKey = thumbKey,
                    summary = summary,
                    lessonsText = lessonsText,
                    isPublished = isPublished,
                    onDone = { ok -> if (ok) { showCourseEditor = false; editingCourse = null } }
                )
            },
            onDismiss = { showCourseEditor = false; editingCourse = null }
        )
    }

    courseToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { courseToDelete = null },
            containerColor = SkillCircleColors.Base,
            shape = RoundedCornerShape(26.dp),
            title = { Text("Delete course?", fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink) },
            text = {
                Text(
                    text = "This permanently removes \"${target.title}\" and learner progress for it.",
                    fontSize = 14.sp,
                    color = SkillCircleColors.Secondary
                )
            },
            confirmButton = {
                PrimaryButton(
                    text = "Delete",
                    height = 42.dp,
                    fontSize = 14,
                    enabled = !store.isSavingContentItem,
                    onClick = {
                        store.deleteAdminCourse(target.id) { ok -> if (ok) courseToDelete = null }
                    },
                    modifier = Modifier.width(108.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = { courseToDelete = null }) {
                    Text("Cancel", color = SkillCircleColors.Secondary)
                }
            }
        )
    }

    if (showArticleEditor) {
        AdminArticleEditorDialog(
            existing = editingArticle,
            isSaving = store.isSavingContentItem,
            onSave = { title, author, excerpt, body, coverKey, isFeatured, isPublished ->
                store.saveAdminArticle(
                    existingId = editingArticle?.id,
                    title = title,
                    authorName = author,
                    excerpt = excerpt,
                    fullBody = body,
                    coverKey = coverKey,
                    isFeatured = isFeatured,
                    isPublished = isPublished,
                    onDone = { ok -> if (ok) { showArticleEditor = false; editingArticle = null } }
                )
            },
            onDismiss = { showArticleEditor = false; editingArticle = null }
        )
    }

    articleToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { articleToDelete = null },
            containerColor = SkillCircleColors.Base,
            shape = RoundedCornerShape(26.dp),
            title = { Text("Delete article?", fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink) },
            text = {
                Text(
                    text = "This permanently removes \"${target.title}\".",
                    fontSize = 14.sp,
                    color = SkillCircleColors.Secondary
                )
            },
            confirmButton = {
                PrimaryButton(
                    text = "Delete",
                    height = 42.dp,
                    fontSize = 14,
                    enabled = !store.isSavingContentItem,
                    onClick = {
                        store.deleteAdminArticle(target.id) { ok -> if (ok) articleToDelete = null }
                    },
                    modifier = Modifier.width(108.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = { articleToDelete = null }) {
                    Text("Cancel", color = SkillCircleColors.Secondary)
                }
            }
        )
    }
}

@Composable
private fun AdminCourseEditorDialog(
    existing: Course?,
    isSaving: Boolean,
    onSave: (String, String, String, String, String, String, String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var instructor by remember(existing?.id) { mutableStateOf(existing?.instructor.orEmpty()) }
    var category by remember(existing?.id) { mutableStateOf(existing?.category.orEmpty()) }
    var duration by remember(existing?.id) { mutableStateOf(existing?.durationLabel.orEmpty()) }
    var thumbnailKey by remember(existing?.id) { mutableStateOf(existing?.thumbnailKey ?: "course_ux_designer") }
    var summary by remember(existing?.id) { mutableStateOf(existing?.summary.orEmpty()) }
    var lessonsText by remember(existing?.id) { mutableStateOf(existing?.lessons?.joinToString("\n").orEmpty()) }
    var isPublished by remember(existing?.id) { mutableStateOf(existing?.isPublished ?: true) }
    val coverOptions = listOf("course_ux_designer" to "Design", "article_books" to "Books", "article_internships" to "Tech")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SkillCircleColors.Base,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = if (existing == null) "New course" else "Edit course",
                fontWeight = FontWeight.Bold,
                color = SkillCircleColors.Ink
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassTextField(value = title, onValueChange = { title = it }, placeholder = "Course title")
                GlassTextField(value = instructor, onValueChange = { instructor = it }, placeholder = "Instructor name")
                GlassTextField(value = category, onValueChange = { category = it }, placeholder = "Category (e.g. Design)")
                GlassTextField(value = duration, onValueChange = { duration = it }, placeholder = "Duration (e.g. 2 h 30m)")
                Text("Cover image", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SkillCircleColors.Secondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    coverOptions.forEach { (key, label) ->
                        GlassChip(
                            label = label,
                            selected = thumbnailKey == key,
                            onClick = { thumbnailKey = key }
                        )
                    }
                }
                GlassTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    placeholder = "Course summary",
                    height = 72.dp,
                    singleLine = false
                )
                GlassTextField(
                    value = lessonsText,
                    onValueChange = { lessonsText = it },
                    placeholder = "Lessons (one per line)",
                    height = 96.dp,
                    singleLine = false
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Published", fontSize = 14.sp, color = SkillCircleColors.Ink)
                    Switch(
                        checked = isPublished,
                        onCheckedChange = { isPublished = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = SkillCircleColors.Accent)
                    )
                }
            }
        },
        confirmButton = {
            PrimaryButton(
                text = if (isSaving) "Saving..." else "Save",
                height = 42.dp,
                fontSize = 14,
                enabled = !isSaving,
                onClick = { onSave(title, instructor, category, duration, thumbnailKey, summary, lessonsText, isPublished) },
                modifier = Modifier.width(108.dp)
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SkillCircleColors.Secondary)
            }
        }
    )
}

@Composable
private fun AdminArticleEditorDialog(
    existing: ExploreArticle?,
    isSaving: Boolean,
    onSave: (String, String, String, String, String, Boolean, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var author by remember(existing?.id) { mutableStateOf(existing?.authorName.orEmpty()) }
    var excerpt by remember(existing?.id) { mutableStateOf(existing?.excerpt.orEmpty()) }
    var body by remember(existing?.id) { mutableStateOf(existing?.fullBody.orEmpty()) }
    var coverKey by remember(existing?.id) { mutableStateOf(existing?.coverKey ?: "article_books") }
    var isFeatured by remember(existing?.id) { mutableStateOf(existing?.isFeatured ?: false) }
    var isPublished by remember(existing?.id) { mutableStateOf(existing?.isPublished ?: true) }
    val coverOptions = listOf("article_books" to "Books", "article_internships" to "Tech", "course_ux_designer" to "Design")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SkillCircleColors.Base,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = if (existing == null) "New article" else "Edit article",
                fontWeight = FontWeight.Bold,
                color = SkillCircleColors.Ink
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassTextField(value = title, onValueChange = { title = it }, placeholder = "Article title")
                GlassTextField(value = author, onValueChange = { author = it }, placeholder = "Author (optional)")
                Text("Cover image", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SkillCircleColors.Secondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    coverOptions.forEach { (key, label) ->
                        GlassChip(
                            label = label,
                            selected = coverKey == key,
                            onClick = { coverKey = key }
                        )
                    }
                }
                GlassTextField(
                    value = excerpt,
                    onValueChange = { excerpt = it },
                    placeholder = "Short excerpt",
                    height = 68.dp,
                    singleLine = false
                )
                GlassTextField(
                    value = body,
                    onValueChange = { body = it },
                    placeholder = "Full article body",
                    height = 120.dp,
                    singleLine = false
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Featured", fontSize = 14.sp, color = SkillCircleColors.Ink)
                    Switch(
                        checked = isFeatured,
                        onCheckedChange = { isFeatured = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = SkillCircleColors.Accent)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Published", fontSize = 14.sp, color = SkillCircleColors.Ink)
                    Switch(
                        checked = isPublished,
                        onCheckedChange = { isPublished = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = SkillCircleColors.Accent)
                    )
                }
            }
        },
        confirmButton = {
            PrimaryButton(
                text = if (isSaving) "Saving..." else "Save",
                height = 42.dp,
                fontSize = 14,
                enabled = !isSaving,
                onClick = { onSave(title, author, excerpt, body, coverKey, isFeatured, isPublished) },
                modifier = Modifier.width(108.dp)
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SkillCircleColors.Secondary)
            }
        }
    )
}

@Composable
private fun AdminReportGlassRow(
    report: AdminReportItem,
    onReview: () -> Unit
) {
    val status = normalizeReportStatus(report.status)
    val isOpen = isReportOpen(status) && !report.resolved
    val statusLabel = when {
        isOpen -> "Open"
        status == REPORT_STATUS_DISMISSED -> "Dismissed"
        else -> "Reviewed"
    }
    val createdDate = report.createdAt.take(10).takeIf { it.length == 10 }
    GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassAvatar(initials = report.initials, size = 44.dp, toneSeed = report.name)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(report.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                    Spacer(Modifier.height(2.dp))
                    Text(report.reason, fontSize = 13.sp, color = SkillCircleColors.Secondary)
                    if (createdDate != null) {
                        Text(createdDate, fontSize = 11.sp, color = SkillCircleColors.Faint)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            when {
                                isOpen -> SkillCircleColors.Ink
                                status == REPORT_STATUS_DISMISSED -> SkillCircleColors.Secondary
                                else -> SkillCircleColors.Success
                            }
                        )
                        .clickable(enabled = isOpen, onClick = onReview)
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isOpen) "Review" else statusLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
            if (report.details.isNotBlank()) {
                Text(
                    text = report.details,
                    fontSize = 13.sp,
                    color = SkillCircleColors.Ink.copy(alpha = 0.85f)
                )
            }
            if (report.resolutionNote.isNotBlank()) {
                Text(
                    text = "Note: ${report.resolutionNote}",
                    fontSize = 12.sp,
                    color = SkillCircleColors.Secondary
                )
            }
        }
    }
}

// ==================== SECONDARY LIQUID GLASS SCREENS ====================

@Composable
fun ScheduleClassScreen(
    store: SkillCircleStore,
    @Suppress("UNUSED_PARAMETER") preselectedThreadId: String? = null,
    modifier: Modifier = Modifier
) {
    val monthNames = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    val today = remember { currentLocalDate() }
    val timezoneLabel = remember { currentTimezoneLabel() }

    LaunchedEffect(Unit) {
        val maxDay = daysInGregorianMonth(store.draftYear, store.draftMonthIndex.coerceIn(0, 11) + 1)
        val currentDraft = CalendarDate(
            year = store.draftYear,
            month = store.draftMonthIndex.coerceIn(0, 11) + 1,
            dayOfMonth = store.draftDayOfMonth.coerceIn(1, maxDay)
        )
        if (!currentDraft.isValid() || currentDraft < today) {
            val tomorrow = today.plusDays(1)
            store.draftYear = tomorrow.year
            store.draftMonthIndex = tomorrow.month - 1
            store.draftDayOfMonth = tomorrow.dayOfMonth
        }
    }

    val initialMinutes = remember { parseStartTimeMinutes(store.draftSelectedTiming).takeIf { it in 0..1439 } ?: (16 * 60) }
    var selectedHour24 by remember { mutableStateOf(initialMinutes / 60) }
    var selectedMinute by remember { mutableStateOf((initialMinutes % 60 / 15) * 15) }
    var showAddMeetingDialog by remember { mutableStateOf(false) }
    var meetingTopic by remember { mutableStateOf("") }
    var meetingHour24 by remember { mutableStateOf(17) }
    var meetingMinute by remember { mutableStateOf(0) }

    val draftMaxDay = daysInGregorianMonth(store.draftYear, store.draftMonthIndex.coerceIn(0, 11) + 1)
    val draftDate = CalendarDate(
        year = store.draftYear,
        month = store.draftMonthIndex.coerceIn(0, 11) + 1,
        dayOfMonth = store.draftDayOfMonth.coerceIn(1, draftMaxDay)
    )
    val draftValidationError = validateFutureScheduleProposal(
        date = draftDate,
        timingLabel = store.draftSelectedTiming,
        today = currentLocalDate(),
        nowMinutesOfDay = currentTimeMinutesOfDay()
    )

    Column(modifier = modifier.fillMaxSize()) {
        GlassTopBar(title = "Schedule class", onBack = { store.navigateBack() })

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Session cadence",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.Secondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(7, 14, 30).forEach { days ->
                            GlassChip(
                                label = "$days days",
                                selected = store.draftTotalDays == days,
                                onClick = { store.draftTotalDays = days }
                            )
                        }
                    }
                    Text(
                        text = "Preferred time ($timezoneLabel)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.Secondary
                    )
                    SkillCircleTimePickerControls(
                        hour24 = selectedHour24,
                        minute = selectedMinute,
                        onTimeChange = { h, m ->
                            selectedHour24 = h
                            selectedMinute = m
                            store.draftSelectedTiming = formatTimeRange12(h, m)
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(
                            Triple(16, 0, "4:00 - 5:00 pm"),
                            Triple(18, 0, "6:00 - 7:00 pm")
                        ).forEach { (h, m, slot) ->
                            GlassChip(
                                label = slot,
                                selected = selectedHour24 == h && selectedMinute == m,
                                onClick = {
                                    selectedHour24 = h
                                    selectedMinute = m
                                    store.draftSelectedTiming = slot
                                }
                            )
                        }
                    }
                    if (draftValidationError != null) {
                        Text(
                            text = draftValidationError,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = SkillCircleColors.Accent
                        )
                    }
                }
            }

            SkillCircleCalendarCard(
                monthIndex = store.draftMonthIndex,
                year = store.draftYear,
                selectedDay = store.draftDayOfMonth,
                showYearInTitle = true,
                minDate = today,
                onPreviousMonth = {
                    val nextMonth = if (store.draftMonthIndex == 0) 11 else store.draftMonthIndex - 1
                    val nextYear = if (store.draftMonthIndex == 0) store.draftYear - 1 else store.draftYear
                    val maxDay = daysInGregorianMonth(nextYear, nextMonth + 1)
                    store.draftMonthIndex = nextMonth
                    store.draftYear = nextYear
                    var clampedDay = store.draftDayOfMonth.coerceIn(1, maxDay)
                    if (nextYear == today.year && nextMonth == today.month - 1 && clampedDay < today.dayOfMonth) {
                        clampedDay = today.dayOfMonth
                    }
                    store.draftDayOfMonth = clampedDay
                },
                onNextMonth = {
                    val nextMonth = if (store.draftMonthIndex == 11) 0 else store.draftMonthIndex + 1
                    val nextYear = if (store.draftMonthIndex == 11) store.draftYear + 1 else store.draftYear
                    val maxDay = daysInGregorianMonth(nextYear, nextMonth + 1)
                    store.draftMonthIndex = nextMonth
                    store.draftYear = nextYear
                    store.draftDayOfMonth = store.draftDayOfMonth.coerceIn(1, maxDay)
                },
                onDayClick = { day -> store.draftDayOfMonth = day }
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                GlassTextField(
                    value = store.draftNote,
                    onValueChange = { if (it.length <= MAX_SWAP_NOTE_LENGTH) store.draftNote = it },
                    placeholder = "Session note for your swap partner...",
                    singleLine = false,
                    height = 88.dp,
                    shape = RoundedCornerShape(20.dp),
                    inputTestTag = "schedule_note_input"
                )
                Text(
                    text = "${store.draftNote.length}/$MAX_SWAP_NOTE_LENGTH",
                    fontSize = 11.sp,
                    color = SkillCircleColors.Faint
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton(
                    text = "Quick add",
                    onClick = {
                        meetingHour24 = selectedHour24
                        meetingMinute = selectedMinute
                        showAddMeetingDialog = true
                    },
                    modifier = Modifier.weight(1f).testTag("schedule_quick_add_button")
                )
                PrimaryButton(
                    text = "Choose partner",
                    enabled = draftValidationError == null,
                    onClick = {
                        val err = validateFutureScheduleProposal(
                            date = draftDate,
                            timingLabel = store.draftSelectedTiming,
                            today = currentLocalDate(),
                            nowMinutesOfDay = currentTimeMinutesOfDay()
                        )
                        if (err != null) {
                            store.showToast(err)
                            return@PrimaryButton
                        }
                        store.navigate(AppRoute.ScheduleRecipients)
                    },
                    modifier = Modifier.weight(1.25f)
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showAddMeetingDialog) {
        PlatformBackHandler(enabled = true) { showAddMeetingDialog = false }
        val meetingTiming = formatTimeRange12(meetingHour24, meetingMinute)
        val meetingError = validateFutureScheduleProposal(
            date = draftDate,
            timingLabel = meetingTiming,
            today = currentLocalDate(),
            nowMinutesOfDay = currentTimeMinutesOfDay()
        )
        AlertDialog(
            onDismissRequest = { showAddMeetingDialog = false },
            containerColor = SkillCircleColors.Base,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Quick class", fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${draftDate.shortDayName}, ${draftDate.dayOfMonth} ${draftDate.shortMonthName} ${draftDate.year} ($timezoneLabel)",
                        fontSize = 13.sp,
                        color = SkillCircleColors.Secondary
                    )
                    GlassTextField(
                        value = meetingTopic,
                        onValueChange = { if (it.length <= MAX_CLASS_TOPIC_LENGTH) meetingTopic = it },
                        placeholder = "Skill topic",
                        inputTestTag = "schedule_quick_topic_input"
                    )
                    SkillCircleTimePickerControls(
                        hour24 = meetingHour24,
                        minute = meetingMinute,
                        onTimeChange = { h, m ->
                            meetingHour24 = h
                            meetingMinute = m
                        }
                    )
                    if (meetingError != null) {
                        Text(
                            text = meetingError,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = SkillCircleColors.Accent
                        )
                    }
                }
            },
            confirmButton = {
                PrimaryButton(
                    text = "Save",
                    height = 42.dp,
                    fontSize = 14,
                    enabled = meetingError == null,
                    onClick = {
                        store.addCustomScheduledClass(
                            monthName = monthNames[draftDate.month - 1],
                            dayOfMonth = draftDate.dayOfMonth,
                            year = draftDate.year,
                            timingLabel = meetingTiming,
                            topic = meetingTopic,
                            onSuccess = {
                                showAddMeetingDialog = false
                                store.navigate(AppRoute.TimeTable)
                            }
                        )
                    },
                    modifier = Modifier.width(100.dp).testTag("schedule_quick_save_button")
                )
            },
            dismissButton = {
                TextButton(onClick = { showAddMeetingDialog = false }) {
                    Text("Cancel", color = SkillCircleColors.Secondary)
                }
            }
        )
    }
}

@Composable
fun ScheduleRecipientsScreen(
    store: SkillCircleStore,
    modifier: Modifier = Modifier
) {
    val visibleThreads = remember(store.threads.toList(), store.blockedUserIds.toList(), store.currentUserId) {
        store.visibleThreads
    }

    Column(modifier = modifier.fillMaxSize()) {
        GlassTopBar(title = "Select partner", onBack = { store.navigateBack() })

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(visibleThreads, key = { it.id }) { thread ->
                val isSelected = thread.id in store.selectedRecipientThreadIds
                GlassCard(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(16.dp),
                    onClick = { store.toggleScheduleRecipient(thread.id) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassAvatar(initials = initialsFromName(thread.title), size = 44.dp, toneSeed = thread.id)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(thread.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                            Text(thread.subtitlePreview, fontSize = 13.sp, color = SkillCircleColors.Secondary, maxLines = 1)
                        }
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) SkillCircleColors.Ink else Color.White.copy(alpha = 0.7f))
                                .border(1.dp, SkillCircleColors.Hairline, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) CheckIcon(tint = Color.White, size = 14.dp)
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            PrimaryButton(
                text = "Send class invite",
                onClick = { store.sendScheduledClassToRecipients() }
            )
        }
    }
}

@Composable
fun HistoryScreen(
    store: SkillCircleStore,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        GlassTopBar(title = "History", onBack = { store.navigateBack() })

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(store.historyItems, key = { it.id }) { item ->
                GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                            Spacer(Modifier.height(3.dp))
                            Text("${item.subtitle} · ${item.dateLabel}", fontSize = 13.sp, color = SkillCircleColors.Secondary)
                        }
                        Spacer(Modifier.width(10.dp))
                        GlassTag(
                            text = item.statusLabel,
                            backgroundColor = if (item.statusLabel.equals("Completed", true) || item.statusLabel.equals("Earned", true)) {
                                SkillCircleColors.TagMintBg
                            } else {
                                SkillCircleColors.TagBlueBg
                            },
                            textColor = SkillCircleColors.Ink
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BookmarksScreen(
    store: SkillCircleStore,
    modifier: Modifier = Modifier
) {
    val savedMentors = store.mentors.filter { it.id in store.bookmarkedMentorIds && !store.isUserBlocked(it.id) }
    val savedCourses = store.courses.filter { it.id in store.bookmarkedCourseIds }

    Column(modifier = modifier.fillMaxSize()) {
        GlassTopBar(title = "Saved", onBack = { store.navigateBack() })

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (savedMentors.isEmpty() && savedCourses.isEmpty()) {
                item {
                    GlassCard {
                        Text(
                            text = "Bookmark profiles or learning guides in Explore to find them quickly here.",
                            fontSize = 14.sp,
                            color = SkillCircleColors.Secondary
                        )
                    }
                }
            } else {
                items(savedMentors, key = { it.id }) { m ->
                    GlassCard(
                        cornerRadius = 22.dp,
                        onClick = { store.navigate(AppRoute.MentorProfile(m.id, m.role)) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GlassAvatar(initials = initialsFromName(m.name), size = 44.dp, toneSeed = m.id)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                                Text(m.role, fontSize = 13.sp, color = SkillCircleColors.Secondary)
                            }
                            ChevronRightIcon(tint = SkillCircleColors.Faint, size = 16.dp)
                        }
                    }
                }
                items(savedCourses, key = { it.id }) { c ->
                    @Suppress("UNUSED_VARIABLE")
                    val progressRev = store.courseProgressRevision
                    val progress = store.courseProgressFor(c)
                    GlassCard(
                        cornerRadius = 22.dp,
                        onClick = { store.selectedCourseModal = c }
                    ) {
                        Text(c.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                        Text(
                            text = "${c.instructor} · ${c.durationLabel} · ${progress.statusLabel}",
                            fontSize = 13.sp,
                            color = SkillCircleColors.Secondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PortfolioScreen(
    store: SkillCircleStore,
    modifier: Modifier = Modifier
) {
    var link by remember { mutableStateOf(store.userProfile.workLink) }
    var bio by remember { mutableStateOf(store.userProfile.description) }

    Column(modifier = modifier.fillMaxSize()) {
        GlassTopBar(title = "Portfolio", onBack = { store.navigateBack() })

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GlassTextField(
                value = link,
                onValueChange = { if (it.length <= MAX_WORK_LINK_LENGTH) link = it },
                placeholder = "Portfolio or social URL"
            )
            GlassTextField(
                value = bio,
                onValueChange = { if (it.length <= MAX_BIO_LENGTH) bio = it },
                placeholder = "About your craft...",
                singleLine = false,
                height = 120.dp,
                shape = RoundedCornerShape(20.dp)
            )
            Text(
                text = "${bio.length}/$MAX_BIO_LENGTH",
                fontSize = 11.sp,
                color = SkillCircleColors.Faint
            )
            PrimaryButton(
                text = "Save",
                onClick = {
                    val err = validateWorkLink(link)
                        ?: validateTextLength(bio, "Bio", MAX_BIO_LENGTH, required = false)
                    if (err != null) {
                        store.showToast(err)
                        return@PrimaryButton
                    }
                    store.updateProfile(
                        successMessage = "Portfolio updated",
                        onSuccess = { store.navigateBack() }
                    ) { copy(workLink = link.trim(), description = bio.trim()) }
                }
            )
        }
    }
}

@Composable
fun PersonaliseCoachingScreen(
    store: SkillCircleStore,
    modifier: Modifier = Modifier
) {
    var onlineOnly by remember { mutableStateOf(store.preferredSwapMode == "Online") }

    Column(modifier = modifier.fillMaxSize()) {
        GlassTopBar(title = "Preferences", onBack = { store.navigateBack() })

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Online swaps preferred", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = SkillCircleColors.Ink)
                            Text("Prioritize remote video sessions", fontSize = 13.sp, color = SkillCircleColors.Secondary)
                        }
                        Switch(
                            checked = onlineOnly,
                            onCheckedChange = {
                                onlineOnly = it
                                store.updatePreferredSwapMode(if (it) "Online" else "Both")
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = SkillCircleColors.Ink)
                        )
                    }
                    HorizontalDivider(color = SkillCircleColors.Hairline)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Class reminders", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = SkillCircleColors.Ink)
                            Text("Alert 1 hour before scheduled swaps", fontSize = 13.sp, color = SkillCircleColors.Secondary)
                        }
                        Switch(
                            checked = store.notificationsEnabled,
                            onCheckedChange = { store.updateNotificationsEnabled(it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = SkillCircleColors.Ink)
                        )
                    }
                    HorizontalDivider(color = SkillCircleColors.Hairline)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { store.showLanguageDialog = true }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Language", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = SkillCircleColors.Ink)
                        Text(store.selectedLanguage, fontSize = 14.sp, color = SkillCircleColors.Accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

// ==================== ACCOUNT SETTINGS & PRIVACY (#55, #69) ====================

@Composable
fun SettingsScreen(
    store: SkillCircleStore,
    modifier: Modifier = Modifier
) {
    var newEmail by remember { mutableStateOf("") }
    var confirmEmail by remember { mutableStateOf("") }
    var emailError by remember { mutableStateOf<String?>(null) }
    var showEmailConfirmDialog by remember { mutableStateOf(false) }

    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var showPasswordConfirmDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        GlassTopBar(title = "Account settings", onBack = { store.navigateBack() })

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile Completeness (#64)
            ProfileCompletenessCard(
                completeness = store.profileCompleteness,
                title = "Profile completeness",
                onMissingItemClick = { item ->
                    store.navigate(resolveCompletenessSetupRoute(item, fromAccount = true))
                }
            )

            // Notifications & Account Sync (#69)
            GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Preferences & sync",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Ink
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Chat & swap notifications", fontSize = 14.sp, color = SkillCircleColors.Ink)
                        Switch(
                            checked = store.notificationsEnabled,
                            onCheckedChange = { store.updateNotificationsEnabled(it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = SkillCircleColors.Ink)
                        )
                    }
                    if (store.notificationsEnabled && !store.hasNotificationPermission) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Device notifications are off",
                                fontSize = 12.sp,
                                color = SkillCircleColors.Secondary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (store.notificationPermissionDenied) "Open settings" else "Enable",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SkillCircleColors.Accent,
                                modifier = Modifier.clickable {
                                    store.requestNotificationPermissionIfNeeded(
                                        force = true,
                                        openSettingsIfDenied = true
                                    )
                                }
                            )
                        }
                    }
                    HorizontalDivider(color = SkillCircleColors.Hairline)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { store.refreshAccountSync() },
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
            }

            // Contact Visibility (#69)
            GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Contact visibility",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Ink
                    )
                    Text(
                        text = "Control who can view your phone number and email address.",
                        fontSize = 13.sp,
                        color = SkillCircleColors.Secondary
                    )
                    ContactVisibility.entries.forEach { option ->
                        val selected = store.contactVisibility == option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) SkillCircleColors.Ink else Color.White.copy(alpha = 0.72f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) SkillCircleColors.Ink else SkillCircleColors.Hairline,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { store.updateContactVisibility(option) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = option.label,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Color.White else SkillCircleColors.Ink
                                )
                                Text(
                                    text = option.description,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    color = if (selected) Color.White.copy(alpha = 0.8f) else SkillCircleColors.Secondary
                                )
                            }
                            if (selected) {
                                Spacer(Modifier.width(10.dp))
                                CheckIcon(tint = Color.White, size = 16.dp)
                            }
                        }
                    }
                }
            }

            // Change Email (#69)
            GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MailIcon(tint = SkillCircleColors.Ink, size = 18.dp)
                        Text("Change email", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                    }
                    if (store.userProfile.email.isNotBlank()) {
                        Text(
                            text = "Current: ${store.userProfile.email}",
                            fontSize = 12.sp,
                            color = SkillCircleColors.Secondary
                        )
                    }
                    GlassTextField(
                        value = newEmail,
                        onValueChange = {
                            if (it.length <= MAX_EMAIL_LENGTH) {
                                newEmail = it
                                emailError = null
                            }
                        },
                        placeholder = "New email address",
                        height = 48.dp
                    )
                    GlassTextField(
                        value = confirmEmail,
                        onValueChange = {
                            if (it.length <= MAX_EMAIL_LENGTH) {
                                confirmEmail = it
                                emailError = null
                            }
                        },
                        placeholder = "Confirm new email address",
                        height = 48.dp
                    )
                    if (!emailError.isNullOrBlank()) {
                        Text(
                            text = emailError.orEmpty(),
                            fontSize = 12.sp,
                            color = SkillCircleColors.Accent
                        )
                    }
                    SecondaryButton(
                        text = if (store.isUpdatingEmail) "Sending confirmation..." else "Update email",
                        height = 44.dp,
                        enabled = !store.isUpdatingEmail,
                        onClick = {
                            val err = validateEmailChange(store.userProfile.email, newEmail, confirmEmail)
                            if (err != null) {
                                emailError = err
                            } else {
                                showEmailConfirmDialog = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Change Password (#69)
            GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LockIcon(tint = SkillCircleColors.Ink, size = 18.dp)
                        Text("Change password", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                    }
                    GlassTextField(
                        value = newPassword,
                        onValueChange = {
                            if (it.length <= MAX_PASSWORD_LENGTH) {
                                newPassword = it
                                passwordError = null
                            }
                        },
                        placeholder = "New password (8+ chars, letter & number)",
                        isPassword = true,
                        height = 48.dp
                    )
                    GlassTextField(
                        value = confirmPassword,
                        onValueChange = {
                            if (it.length <= MAX_PASSWORD_LENGTH) {
                                confirmPassword = it
                                passwordError = null
                            }
                        },
                        placeholder = "Confirm new password",
                        isPassword = true,
                        height = 48.dp
                    )
                    if (!passwordError.isNullOrBlank()) {
                        Text(
                            text = passwordError.orEmpty(),
                            fontSize = 12.sp,
                            color = SkillCircleColors.Accent
                        )
                    }
                    SecondaryButton(
                        text = if (store.isUpdatingPassword) "Updating password..." else "Update password",
                        height = 44.dp,
                        enabled = !store.isUpdatingPassword,
                        onClick = {
                            val err = validatePasswordChange(newPassword, confirmPassword)
                            if (err != null) {
                                passwordError = err
                            } else {
                                showPasswordConfirmDialog = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Blocked users (#61)
            GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (store.blockedUsers.isEmpty()) {
                            "Blocked users"
                        } else {
                            "Blocked users (${store.blockedUsers.size})"
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Ink
                    )
                    Text(
                        text = "Blocked members are hidden from Explore, Search, Swaps, and Chat.",
                        fontSize = 13.sp,
                        color = SkillCircleColors.Secondary
                    )
                    if (store.blockedUsers.isEmpty()) {
                        Text(
                            text = "You haven't blocked anyone yet.",
                            fontSize = 13.sp,
                            color = SkillCircleColors.Faint
                        )
                    } else {
                        store.blockedUsers.forEachIndexed { idx, blocked ->
                            if (idx > 0) {
                                HorizontalDivider(color = SkillCircleColors.Hairline)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GlassAvatar(
                                    initials = initialsFromName(blocked.name),
                                    size = 38.dp,
                                    toneSeed = blocked.userId
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = blocked.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SkillCircleColors.Ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (blocked.username.isNotBlank()) {
                                        Text(
                                            text = "@${blocked.username}",
                                            fontSize = 12.sp,
                                            color = SkillCircleColors.Secondary
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                TextButton(onClick = { store.unblockUser(blocked.userId) }) {
                                    Text(
                                        text = "Unblock",
                                        color = SkillCircleColors.Accent,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Legal links (#55, #69)
            GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
                Column {
                    AccountMenuRow(
                        label = "Privacy policy",
                        icon = { ShieldCheckIcon(tint = SkillCircleColors.Ink, size = 19.dp) },
                        onClick = { store.openExternalLink(AppLinks.PRIVACY_POLICY_URL) }
                    )
                    HorizontalDivider(color = SkillCircleColors.Hairline)
                    AccountMenuRow(
                        label = "Terms of service",
                        icon = { HelpCircleIcon(tint = SkillCircleColors.Ink, size = 19.dp) },
                        onClick = { store.openExternalLink(AppLinks.TERMS_OF_SERVICE_URL) }
                    )
                }
            }

            // Delete account (#55, #69)
            GlassCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(18.dp),
                onClick = {
                    if (!store.isDeletingAccount) {
                        store.showDeleteAccountConfirm = true
                    }
                }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (store.isDeletingAccount) "Deleting account..." else "Delete account",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkillCircleColors.Accent
                    )
                    Text(
                        text = "Permanently remove your sign-in account, profile, uploaded photos, swaps, chats, and saved data.",
                        fontSize = 13.sp,
                        color = SkillCircleColors.Secondary
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showEmailConfirmDialog) {
        val pendingEmail = newEmail.trim()
        AlertDialog(
            onDismissRequest = { if (!store.isUpdatingEmail) showEmailConfirmDialog = false },
            containerColor = SkillCircleColors.Base,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text("Confirm email change", fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
            },
            text = {
                Text(
                    text = "We will send a confirmation link to $pendingEmail. Your sign-in email updates after you open that link.",
                    fontSize = 14.sp,
                    color = SkillCircleColors.Secondary
                )
            },
            confirmButton = {
                PrimaryButton(
                    text = if (store.isUpdatingEmail) "Sending..." else "Send link",
                    height = 42.dp,
                    fontSize = 14,
                    enabled = !store.isUpdatingEmail,
                    onClick = {
                        store.changeAccountEmail(newEmail, confirmEmail) { ok ->
                            if (ok) {
                                newEmail = ""
                                confirmEmail = ""
                                emailError = null
                            }
                            showEmailConfirmDialog = false
                        }
                    },
                    modifier = Modifier.width(132.dp)
                )
            },
            dismissButton = {
                TextButton(
                    enabled = !store.isUpdatingEmail,
                    onClick = { showEmailConfirmDialog = false }
                ) {
                    Text("Cancel", color = SkillCircleColors.Secondary)
                }
            }
        )
    }

    if (showPasswordConfirmDialog) {
        AlertDialog(
            onDismissRequest = { if (!store.isUpdatingPassword) showPasswordConfirmDialog = false },
            containerColor = SkillCircleColors.Base,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text("Confirm password change", fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
            },
            text = {
                Text(
                    text = "Your account password will be updated immediately for future sign-ins.",
                    fontSize = 14.sp,
                    color = SkillCircleColors.Secondary
                )
            },
            confirmButton = {
                PrimaryButton(
                    text = if (store.isUpdatingPassword) "Updating..." else "Update",
                    height = 42.dp,
                    fontSize = 14,
                    enabled = !store.isUpdatingPassword,
                    onClick = {
                        store.changeAccountPassword(newPassword, confirmPassword) { ok ->
                            if (ok) {
                                newPassword = ""
                                confirmPassword = ""
                                passwordError = null
                            }
                            showPasswordConfirmDialog = false
                        }
                    },
                    modifier = Modifier.width(124.dp)
                )
            },
            dismissButton = {
                TextButton(
                    enabled = !store.isUpdatingPassword,
                    onClick = { showPasswordConfirmDialog = false }
                ) {
                    Text("Cancel", color = SkillCircleColors.Secondary)
                }
            }
        )
    }
}
