package com.skillcircle.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import com.skillcircle.data.SeedData
import com.skillcircle.model.AppRoute
import com.skillcircle.model.BottomTab
import com.skillcircle.model.ChatMessage
import com.skillcircle.model.ChatThread
import com.skillcircle.model.CommunityGroup
import com.skillcircle.model.Course
import com.skillcircle.model.ExploreArticle
import com.skillcircle.model.HistoryItem
import com.skillcircle.model.Mentor
import com.skillcircle.model.ScheduleInviteState
import com.skillcircle.model.ScheduledClass
import com.skillcircle.model.SwapEntry
import com.skillcircle.model.SwapStatus
import com.skillcircle.model.SwapTab
import com.skillcircle.model.UserProfile
import com.skillcircle.platform.AppStorage
import com.skillcircle.platform.currentTimestampLabel

@Stable
class SkillCircleStore {

    private val backStack = mutableStateListOf<AppRoute>(AppRoute.Splash)
    val currentRoute: AppRoute
        get() = backStack.lastOrNull() ?: AppRoute.Home

    val canNavigateBack: Boolean
        get() = backStack.size > 1

    var isDrawerOpen by mutableStateOf(false)
    var toastMessage by mutableStateOf<String?>(null)

    var isLoggedIn by mutableStateOf(AppStorage.getBoolean("logged_in", false))
    var rememberPassword by mutableStateOf(AppStorage.getBoolean("remember_pw", true))
    var isPremium by mutableStateOf(AppStorage.getBoolean("is_premium", false))
    var selectedPlanId by mutableStateOf(AppStorage.getString("selected_plan", "plan_3m"))
    var selectedLanguage by mutableStateOf(AppStorage.getString("language", "English"))

    var swapsCount by mutableStateOf(AppStorage.getInt("swaps_count", 9))
    var likesCount by mutableStateOf(AppStorage.getInt("likes_count", 15))

    var userProfile by mutableStateOf(loadUserProfile())

    val mentors = SeedData.mentors
    val courses = SeedData.courses
    val articles = SeedData.articles

    val communities = mutableStateListOf<CommunityGroup>().apply {
        addAll(SeedData.communities)
    }
    val swaps = mutableStateListOf<SwapEntry>().apply {
        addAll(SeedData.initialSwaps)
    }
    val threads = mutableStateListOf<ChatThread>().apply {
        addAll(SeedData.initialThreads)
    }
    val scheduledClasses = mutableStateListOf<ScheduledClass>().apply {
        addAll(SeedData.initialScheduledClasses)
    }
    val historyItems = mutableStateListOf<HistoryItem>().apply {
        addAll(SeedData.initialHistory)
    }

    val bookmarkedMentorIds = mutableStateListOf<String>()
    val bookmarkedCourseIds = mutableStateListOf<String>()

    // Schedule builder draft state
    var draftTotalDays by mutableStateOf(30)
    var draftGapDays by mutableStateOf(1)
    var draftSelectedTiming by mutableStateOf("4:00 - 6:00 pm")
    var draftNote by mutableStateOf(
        "Kindly consider accepting the proposed time for the class, as it aligns with my availability and would be convenient for both of us."
    )
    var draftMonthIndex by mutableStateOf(6) // July (0-based)
    var draftDayOfMonth by mutableStateOf(31)
    var draftYear by mutableStateOf(2023)
    val selectedRecipientThreadIds = mutableStateListOf("thread_robbie")

    // Active modal sheets / dialogs
    var selectedCourseModal by mutableStateOf<Course?>(null)
    var selectedArticleModal by mutableStateOf<ExploreArticle?>(null)
    var showLanguageDialog by mutableStateOf(false)
    var showSettingsDialog by mutableStateOf(false)
    var showHelpDialog by mutableStateOf(false)
    var showPolicyDialog by mutableStateOf(false)
    var activeCallThreadName by mutableStateOf<String?>(null)

    // Filter state for Search/Swap
    var minExperienceFilter by mutableStateOf(0)
    var minRatingFilter by mutableStateOf(0f)

    val unreadMessagesCount: Int
        get() = threads.count { it.hasUnread }

    val pendingReceivedSwapsCount: Int
        get() = swaps.count { !it.isSentByMe && (it.status == SwapStatus.PENDING || it.status == SwapStatus.SEEN) }

    val hasScheduledClassDot: Boolean
        get() = scheduledClasses.isNotEmpty()

    private fun loadUserProfile(): UserProfile {
        return UserProfile(
            firstName = AppStorage.getString("user_first", "Supreeth"),
            lastName = AppStorage.getString("user_last", "Thakur"),
            phone = AppStorage.getString("user_phone", "+91 98765 43210"),
            email = AppStorage.getString("user_email", "supreeth@skillcircle.app"),
            dobDay = AppStorage.getInt("user_dob_day", 6),
            dobMonthIndex = AppStorage.getInt("user_dob_month", 4),
            dobYear = AppStorage.getInt("user_dob_year", 2003),
            occupation = AppStorage.getString("user_occ", ""),
            skillOwned = AppStorage.getString("user_skill", ""),
            experienceYears = AppStorage.getInt("user_exp", 0),
            location = AppStorage.getString("user_loc", ""),
            workLink = AppStorage.getString("user_link", ""),
            description = AppStorage.getString("user_desc", ""),
            achievements = AppStorage.getString("user_ach", ""),
            primaryPhotoPresetIndex = AppStorage.getInt("user_photo_1", -1),
            secondaryPhotoPresetIndex = AppStorage.getInt("user_photo_2", -1)
        )
    }

    private fun persistUserProfile(p: UserProfile) {
        AppStorage.putString("user_first", p.firstName)
        AppStorage.putString("user_last", p.lastName)
        AppStorage.putString("user_phone", p.phone)
        AppStorage.putString("user_email", p.email)
        AppStorage.putInt("user_dob_day", p.dobDay)
        AppStorage.putInt("user_dob_month", p.dobMonthIndex)
        AppStorage.putInt("user_dob_year", p.dobYear)
        AppStorage.putString("user_occ", p.occupation)
        AppStorage.putString("user_skill", p.skillOwned)
        AppStorage.putInt("user_exp", p.experienceYears)
        AppStorage.putString("user_loc", p.location)
        AppStorage.putString("user_link", p.workLink)
        AppStorage.putString("user_desc", p.description)
        AppStorage.putString("user_ach", p.achievements)
        AppStorage.putInt("user_photo_1", p.primaryPhotoPresetIndex)
        AppStorage.putInt("user_photo_2", p.secondaryPhotoPresetIndex)
    }

    fun showToast(message: String) {
        toastMessage = message
    }

    fun dismissToast() {
        toastMessage = null
    }

    fun navigate(route: AppRoute) {
        isDrawerOpen = false
        if (backStack.lastOrNull() != route) {
            backStack.add(route)
        }
    }

    fun replaceRoot(route: AppRoute) {
        isDrawerOpen = false
        backStack.clear()
        backStack.add(route)
    }

    fun navigateBack(): Boolean {
        if (isDrawerOpen) {
            isDrawerOpen = false
            return true
        }
        return if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
            true
        } else {
            false
        }
    }

    fun selectBottomTab(tab: BottomTab) {
        isDrawerOpen = false
        val target = when (tab) {
            BottomTab.HOME -> AppRoute.Home
            BottomTab.MESSAGES -> AppRoute.Messages
            BottomTab.SWAP -> AppRoute.Swap(SwapTab.SEND)
            BottomTab.ACCOUNT -> AppRoute.Account
        }
        if (currentRoute == target) return
        backStack.clear()
        backStack.add(AppRoute.Home)
        if (target != AppRoute.Home) {
            backStack.add(target)
        }
    }

    fun finishSplash() {
        if (currentRoute == AppRoute.Splash) {
            replaceRoot(if (isLoggedIn) AppRoute.Home else AppRoute.Onboarding)
        }
    }

    fun completeLogin(identifier: String, password: String) {
        if (identifier.isNotBlank()) {
            val cleaned = identifier.trim()
            if (cleaned.contains("@")) {
                updateProfile { copy(email = cleaned) }
            }
        }
        isLoggedIn = true
        AppStorage.putBoolean("logged_in", true)
        AppStorage.putBoolean("remember_pw", rememberPassword)
        replaceRoot(AppRoute.Home)
        showToast("Welcome back to SkillCircle!")
    }

    fun beginRegistration(
        firstName: String,
        lastName: String,
        phone: String,
        email: String,
        password: String
    ) {
        updateProfile {
            copy(
                firstName = firstName.trim().ifBlank { "Supreeth" },
                lastName = lastName.trim().ifBlank { "Thakur" },
                phone = phone.trim().ifBlank { this.phone },
                email = email.trim().ifBlank { this.email },
                password = password.ifBlank { this.password }
            )
        }
        navigate(AppRoute.PersonalDob(fromAccount = false))
    }

    fun completeOnboardingSetup() {
        isLoggedIn = true
        AppStorage.putBoolean("logged_in", true)
        replaceRoot(AppRoute.Home)
        showToast("Your SkillCircle profile is ready!")
    }

    fun logout() {
        isDrawerOpen = false
        isLoggedIn = false
        AppStorage.putBoolean("logged_in", false)
        replaceRoot(AppRoute.Onboarding)
        showToast("Logged out of SkillCircle")
    }

    fun updateProfile(transform: UserProfile.() -> UserProfile) {
        val updated = userProfile.transform()
        userProfile = updated
        persistUserProfile(updated)
    }

    fun setPrimaryCustomPhoto(bitmap: ImageBitmap?, presetIndex: Int) {
        updateProfile {
            copy(
                customPrimaryBitmap = bitmap,
                primaryPhotoPresetIndex = presetIndex
            )
        }
    }

    fun setSecondaryCustomPhoto(bitmap: ImageBitmap?, presetIndex: Int) {
        updateProfile {
            copy(
                customSecondaryBitmap = bitmap,
                secondaryPhotoPresetIndex = presetIndex
            )
        }
    }

    fun getMentor(id: String): Mentor? = mentors.find { it.id == id }

    fun isMentorBookmarked(id: String): Boolean = id in bookmarkedMentorIds

    fun toggleMentorBookmark(id: String) {
        if (id in bookmarkedMentorIds) {
            bookmarkedMentorIds.remove(id)
            showToast("Removed from saved profiles")
        } else {
            bookmarkedMentorIds.add(id)
            likesCount += 1
            AppStorage.putInt("likes_count", likesCount)
            showToast("Saved to Reference")
        }
    }

    fun isCourseBookmarked(id: String): Boolean = id in bookmarkedCourseIds

    fun toggleCourseBookmark(id: String) {
        if (id in bookmarkedCourseIds) {
            bookmarkedCourseIds.remove(id)
            showToast("Course removed from Reference")
        } else {
            bookmarkedCourseIds.add(id)
            showToast("Course saved to Reference")
        }
    }

    fun hasSentSwapTo(mentorId: String): Boolean =
        swaps.any { it.isSentByMe && it.mentorId == mentorId && it.status != SwapStatus.DECLINED }

    fun toggleSendSwap(mentorId: String) {
        val existingIdx = swaps.indexOfFirst { it.isSentByMe && it.mentorId == mentorId }
        if (existingIdx >= 0) {
            swaps.removeAt(existingIdx)
            showToast("Swap request withdrawn")
        } else {
            swaps.add(
                0,
                SwapEntry(
                    id = "swap_send_${mentorId}_${swaps.size}",
                    mentorId = mentorId,
                    isSentByMe = true,
                    status = SwapStatus.SEEN
                )
            )
            swapsCount += 1
            AppStorage.putInt("swaps_count", swapsCount)
            val m = getMentor(mentorId)
            if (m != null) {
                historyItems.add(
                    0,
                    HistoryItem(
                        id = "hist_${historyItems.size + 1}",
                        title = "Swap Request Sent to ${m.name}",
                        subtitle = "${m.role} • ${m.experienceYears}year+ experience",
                        dateLabel = "Just now",
                        statusLabel = "Sent"
                    )
                )
            }
            showToast("Swap request sent!")
        }
    }

    fun unswap(swapId: String) {
        swaps.removeAll { it.id == swapId }
        showToast("Unswapped successfully")
    }

    fun acceptReceivedSwap(swapId: String) {
        val idx = swaps.indexOfFirst { it.id == swapId }
        if (idx >= 0) {
            val entry = swaps[idx]
            swaps[idx] = entry.copy(status = SwapStatus.ACCEPTED)
            swapsCount += 1
            AppStorage.putInt("swaps_count", swapsCount)
            val mentor = getMentor(entry.mentorId)
            if (mentor != null) {
                ensureThreadForMentor(mentor)
                historyItems.add(
                    0,
                    HistoryItem(
                        id = "hist_${historyItems.size + 1}",
                        title = "Swap Accepted with ${mentor.name}",
                        subtitle = "${mentor.role} • Ready to message & schedule",
                        dateLabel = "Just now",
                        statusLabel = "Accepted"
                    )
                )
                showToast("Accepted swap with ${mentor.name}!")
            }
        }
    }

    fun declineReceivedSwap(swapId: String) {
        swaps.removeAll { it.id == swapId }
        showToast("Swap request deleted")
    }

    fun toggleJoinCommunity(communityId: String) {
        val idx = communities.indexOfFirst { it.id == communityId }
        if (idx >= 0) {
            val cur = communities[idx]
            val next = cur.copy(joined = !cur.joined)
            communities[idx] = next
            showToast(if (next.joined) "Join request sent to ${cur.name}" else "Left ${cur.name}")
        }
    }

    fun createCommunity(name: String, category: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        communities.add(
            0,
            CommunityGroup(
                id = "custom_${communities.size + 1}",
                name = trimmed,
                category = category.uppercase(),
                description = "A new SkillCircle collaboration space created to learn and swap $category skills together.",
                memberCountLabel = "12+",
                badgeCountLabel = "New",
                memberAvatars = listOf(
                    SeedData.mentors[1].avatar,
                    SeedData.mentors[0].avatar,
                    SeedData.mentors[3].avatar
                ),
                joined = true
            )
        )
        showToast("Community \"$trimmed\" created!")
    }

    fun ensureThreadForMentor(mentor: Mentor): String {
        val existing = threads.find { it.mentorId == mentor.id }
        if (existing != null) return existing.id
        val newId = "thread_${mentor.id}"
        threads.add(
            0,
            ChatThread(
                id = newId,
                mentorId = mentor.id,
                title = mentor.name,
                subtitlePreview = "Start swapping ${mentor.role} skills...",
                timeLabel = currentTimestampLabel(),
                avatar = mentor.avatar,
                isOnline = true,
                hasUnread = false,
                messages = listOf(
                    ChatMessage(
                        id = "welcome_$newId",
                        senderIsMe = false,
                        text = "Welcome to SkillCircle! You and ${mentor.name} are now connected to swap skills and schedule classes.",
                        timestamp = currentTimestampLabel(),
                        isWelcomeBanner = true
                    )
                )
            )
        )
        return newId
    }

    fun openChatWithMentor(mentor: Mentor) {
        val threadId = ensureThreadForMentor(mentor)
        navigate(AppRoute.ChatThread(threadId))
    }

    fun markThreadRead(threadId: String) {
        val idx = threads.indexOfFirst { it.id == threadId }
        if (idx >= 0 && threads[idx].hasUnread) {
            threads[idx] = threads[idx].copy(hasUnread = false)
        }
    }

    fun sendChatMessage(threadId: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val idx = threads.indexOfFirst { it.id == threadId }
        if (idx < 0) return
        val thread = threads[idx]
        val now = currentTimestampLabel()
        val outgoing = ChatMessage(
            id = "msg_${thread.messages.size + 1}_$now",
            senderIsMe = true,
            text = trimmed,
            timestamp = now
        )
        val autoReply = if (thread.mentorId != null) {
            ChatMessage(
                id = "reply_${thread.messages.size + 2}_$now",
                senderIsMe = false,
                text = "Sounds great! Let's lock in a class slot on the Time Table whenever you're ready.",
                timestamp = now
            )
        } else null

        val nextMessages = if (autoReply != null) {
            thread.messages + outgoing + autoReply
        } else {
            thread.messages + outgoing
        }
        threads[idx] = thread.copy(
            messages = nextMessages,
            subtitlePreview = trimmed,
            timeLabel = now,
            hasUnread = false
        )
    }

    fun sendScheduleInviteMessage(threadId: String) {
        val idx = threads.indexOfFirst { it.id == threadId }
        if (idx < 0) return
        val thread = threads[idx]
        val now = currentTimestampLabel()
        val invite = ChatMessage(
            id = "invite_${thread.messages.size + 1}_$now",
            senderIsMe = true,
            text = "Let's find a mutually convenient time to schedule our class and make the most of our shared skills!",
            timestamp = now,
            scheduleInviteState = ScheduleInviteState.PENDING_TAP
        )
        threads[idx] = thread.copy(
            messages = thread.messages + invite,
            subtitlePreview = "Sent a class schedule invite",
            timeLabel = now
        )
    }

    fun acceptScheduleInviteInThread(threadId: String, messageId: String) {
        val idx = threads.indexOfFirst { it.id == threadId }
        if (idx < 0) return
        val thread = threads[idx]
        val now = currentTimestampLabel()
        val updatedMessages = thread.messages.map {
            if (it.id == messageId) it.copy(scheduleInviteState = ScheduleInviteState.ACCEPTED) else it
        } + ChatMessage(
            id = "accepted_confirm_${thread.messages.size + 1}_$now",
            senderIsMe = false,
            text = "Let's find a mutually convenient time to schedule our class and make the most of our shared skills!",
            timestamp = now,
            scheduleInviteState = ScheduleInviteState.ACCEPTED
        )
        threads[idx] = thread.copy(
            messages = updatedMessages,
            subtitlePreview = "Class schedule accepted!",
            timeLabel = now
        )
        val monthNames = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        scheduledClasses.add(
            0,
            ScheduledClass(
                id = "class_${scheduledClasses.size + 1}",
                monthName = monthNames[draftMonthIndex.coerceIn(0, 11)],
                dayOfMonth = draftDayOfMonth,
                year = draftYear,
                timingLabel = draftSelectedTiming,
                totalDays = draftTotalDays,
                gapDays = draftGapDays,
                note = draftNote,
                partnerName = thread.title,
                topic = "SkillCircle 1-on-1 Session"
            )
        )
        showToast("Class confirmed & added to Time Table!")
    }

    fun toggleScheduleRecipient(threadId: String) {
        if (threadId in selectedRecipientThreadIds) {
            selectedRecipientThreadIds.remove(threadId)
        } else {
            selectedRecipientThreadIds.add(threadId)
        }
    }

    fun sendScheduledClassToRecipients() {
        val recipients = selectedRecipientThreadIds.toList()
        if (recipients.isEmpty()) {
            showToast("Select at least 1 recipient")
            return
        }
        val monthNames = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        val mName = monthNames[draftMonthIndex.coerceIn(0, 11)]
        recipients.forEach { tid ->
            val t = threads.find { it.id == tid }
            scheduledClasses.add(
                0,
                ScheduledClass(
                    id = "sched_${scheduledClasses.size + 1}_$tid",
                    monthName = mName,
                    dayOfMonth = draftDayOfMonth,
                    year = draftYear,
                    timingLabel = draftSelectedTiming,
                    totalDays = draftTotalDays,
                    gapDays = draftGapDays,
                    note = draftNote,
                    partnerName = t?.title ?: "SkillCircle Partner",
                    topic = "Scheduled Class • $draftTotalDays days (${draftGapDays}d gap)"
                )
            )
            sendScheduleInviteMessage(tid)
        }
        historyItems.add(
            0,
            HistoryItem(
                id = "hist_${historyItems.size + 1}",
                title = "Scheduled Class on $draftDayOfMonth $mName",
                subtitle = "$draftSelectedTiming • ${recipients.size} recipient(s)",
                dateLabel = "Just now",
                statusLabel = "Scheduled"
            )
        )
        showToast("Class invite sent to ${recipients.size} recipient(s)!")
        replaceRoot(AppRoute.Home)
        navigate(AppRoute.TimeTable)
    }

    fun activatePremium(planId: String) {
        selectedPlanId = planId
        isPremium = true
        AppStorage.putString("selected_plan", planId)
        AppStorage.putBoolean("is_premium", true)
        showToast("SkillCircle Premium unlocked!")
    }

    fun updateLanguage(language: String) {
        selectedLanguage = language
        AppStorage.putString("language", language)
        showLanguageDialog = false
        showToast("Language set to $language")
    }
}
