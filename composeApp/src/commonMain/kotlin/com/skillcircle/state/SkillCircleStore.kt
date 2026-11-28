package com.skillcircle.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import com.skillcircle.backend.BackendStatus
import com.skillcircle.backend.ChatMessageRow
import com.skillcircle.backend.ChatThreadRow
import com.skillcircle.backend.CommunityRow
import com.skillcircle.backend.HistoryLogRow
import com.skillcircle.backend.ProfileRow
import com.skillcircle.backend.RemoteSnapshot
import com.skillcircle.backend.ScheduledClassRow
import com.skillcircle.backend.SupabaseBackend
import com.skillcircle.backend.SupabaseConfig
import com.skillcircle.backend.SwapRequestRow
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
import com.skillcircle.resources.Res
import com.skillcircle.resources.article_books
import com.skillcircle.resources.article_internships
import com.skillcircle.resources.avatar_designer_6
import com.skillcircle.resources.avatar_designer_7
import com.skillcircle.resources.avatar_designer_8
import com.skillcircle.resources.avatar_elvin
import com.skillcircle.resources.avatar_group_1
import com.skillcircle.resources.avatar_group_2
import com.skillcircle.resources.avatar_group_3
import com.skillcircle.resources.avatar_james
import com.skillcircle.resources.avatar_jessamine
import com.skillcircle.resources.avatar_marcus
import com.skillcircle.resources.avatar_neha
import com.skillcircle.resources.avatar_robbie
import com.skillcircle.resources.avatar_teams_sc
import com.skillcircle.resources.course_ux_designer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource

@Stable
class SkillCircleStore {

    private val backendScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val supabase = SupabaseBackend()
    private var realtimeJob: Job? = null

    var backendStatus by mutableStateOf(
        if (SupabaseConfig.isConfigured) BackendStatus.CONNECTING else BackendStatus.LOCAL_MODE
    )
    var currentUserId by mutableStateOf<String?>(null)
    var primaryPhotoBytes by mutableStateOf<ByteArray?>(null)
    var secondaryPhotoBytes by mutableStateOf<ByteArray?>(null)
    var remoteAvatarUrl by mutableStateOf(AppStorage.getString("remote_avatar_url", ""))
    var remoteSecondaryAvatarUrl by mutableStateOf(AppStorage.getString("remote_avatar_url_2", ""))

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

    val mentors = mutableStateListOf<Mentor>().apply { addAll(SeedData.mentors) }
    val courses = mutableStateListOf<Course>().apply { addAll(SeedData.courses) }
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

    init {
        if (SupabaseConfig.isConfigured) {
            restoreSupabaseSession()
        }
    }

    private fun restoreSupabaseSession() {
        backendScope.launch {
            backendStatus = BackendStatus.CONNECTING
            val uid = runCatching { supabase.currentUserId() }.getOrNull()
            currentUserId = uid
            if (uid != null) {
                isLoggedIn = true
                AppStorage.putBoolean("logged_in", true)
            }
            syncFromSupabase(uid)
        }
    }

    fun configureSupabase(url: String, anonKey: String) {
        SupabaseConfig.saveCredentials(url, anonKey)
        supabase.resetClient()
        if (!SupabaseConfig.isConfigured) {
            backendStatus = BackendStatus.LOCAL_MODE
            currentUserId = null
            realtimeJob?.cancel()
            showToast("Cleared Supabase config (Local Mode)")
            return
        }
        backendStatus = BackendStatus.CONNECTING
        restoreSupabaseSession()
        showToast("Connecting to Supabase...")
    }

    private fun syncFromSupabase(userId: String?) {
        if (!SupabaseConfig.isConfigured) {
            backendStatus = BackendStatus.LOCAL_MODE
            return
        }
        backendScope.launch {
            val res = supabase.fetchRemoteSnapshot(userId)
            res.onSuccess { snapshot ->
                applySnapshot(snapshot)
                backendStatus = BackendStatus.CONNECTED
                startRealtimeSync()
            }.onFailure { err ->
                backendStatus = BackendStatus.ERROR
                showToast("Supabase sync: ${err.message ?: "check URL/key & schema"}")
            }
        }
    }

    private fun startRealtimeSync() {
        val uid = currentUserId ?: return
        realtimeJob?.cancel()
        realtimeJob = backendScope.launch {
            supabase.subscribeToMessages {
                supabase.fetchRemoteSnapshot(uid).onSuccess { snapshot ->
                    applySnapshot(snapshot)
                }
            }
        }
    }

    private fun applySnapshot(snapshot: RemoteSnapshot) {
        if (snapshot.mentors.isNotEmpty()) {
            mentors.clear()
            mentors.addAll(
                snapshot.mentors.map { m ->
                    Mentor(
                        id = m.id,
                        name = m.name,
                        role = m.role,
                        rating = m.rating,
                        experienceYears = m.experienceYears,
                        likesLabel = m.likesLabel,
                        swapsLabel = m.swapsLabel,
                        reviewsCount = m.reviewsCount,
                        avatar = drawableForKey(m.avatarKey),
                        phone = m.phone,
                        email = m.email,
                        linkedInUrl = m.linkedinUrl,
                        description = m.description,
                        achievements = m.achievements,
                        categoryTags = m.categoryTags
                    )
                }
            )
        }
        if (snapshot.courses.isNotEmpty()) {
            courses.clear()
            courses.addAll(
                snapshot.courses.map { c ->
                    Course(
                        id = c.id,
                        title = c.title,
                        instructor = c.instructor,
                        studentsLabel = c.studentsLabel,
                        durationLabel = c.durationLabel,
                        thumbnail = drawableForKey(c.thumbnailKey),
                        category = c.category,
                        summary = c.summary,
                        lessons = c.lessons
                    )
                }
            )
        }
        if (snapshot.communities.isNotEmpty()) {
            communities.clear()
            communities.addAll(
                snapshot.communities.map { g ->
                    CommunityGroup(
                        id = g.id,
                        name = g.name,
                        category = g.category,
                        description = g.description,
                        memberCountLabel = g.memberCountLabel,
                        badgeCountLabel = g.badgeCountLabel,
                        memberAvatars = listOf(
                            Res.drawable.avatar_group_1,
                            Res.drawable.avatar_group_2,
                            Res.drawable.avatar_group_3
                        ),
                        joined = g.id in snapshot.joinedCommunityIds
                    )
                }
            )
        }
        val remoteProfile = snapshot.profile
        if (remoteProfile != null) {
            userProfile = userProfile.copy(
                firstName = remoteProfile.firstName.ifBlank { userProfile.firstName },
                lastName = remoteProfile.lastName.ifBlank { userProfile.lastName },
                phone = remoteProfile.phone.ifBlank { userProfile.phone },
                email = remoteProfile.email.ifBlank { userProfile.email },
                dobDay = remoteProfile.dobDay,
                dobMonthIndex = remoteProfile.dobMonth,
                dobYear = remoteProfile.dobYear,
                occupation = remoteProfile.occupation,
                skillOwned = remoteProfile.skillOwned,
                experienceYears = remoteProfile.experienceYears,
                location = remoteProfile.location,
                workLink = remoteProfile.workLink,
                description = remoteProfile.description,
                achievements = remoteProfile.achievements
            )
            persistUserProfile(userProfile)
            remoteAvatarUrl = remoteProfile.avatarUrl
            remoteSecondaryAvatarUrl = remoteProfile.secondaryAvatarUrl
            isPremium = remoteProfile.isPremium
            selectedPlanId = remoteProfile.selectedPlanId
            swapsCount = remoteProfile.swapsCount
            likesCount = remoteProfile.likesCount
            selectedLanguage = remoteProfile.language
        }
        if (snapshot.swaps.isNotEmpty()) {
            swaps.clear()
            swaps.addAll(
                snapshot.swaps.map { s ->
                    SwapEntry(
                        id = s.id,
                        mentorId = s.mentorId,
                        isSentByMe = s.isSentByMe,
                        status = runCatching { SwapStatus.valueOf(s.status) }.getOrDefault(SwapStatus.PENDING),
                        note = s.note
                    )
                }
            )
        }
        if (snapshot.threads.isNotEmpty()) {
            val grouped = snapshot.messages.groupBy { it.threadId }
            threads.clear()
            threads.addAll(
                snapshot.threads.map { t ->
                    val msgs = grouped[t.id].orEmpty().map { m ->
                        ChatMessage(
                            id = m.id,
                            senderIsMe = m.senderIsMe,
                            text = m.body,
                            timestamp = m.timestampLabel,
                            isWelcomeBanner = m.isWelcomeBanner,
                            scheduleInviteState = m.scheduleInviteState?.let {
                                runCatching { ScheduleInviteState.valueOf(it) }.getOrNull()
                            }
                        )
                    }
                    ChatThread(
                        id = t.id,
                        mentorId = t.mentorId,
                        title = t.title,
                        subtitlePreview = t.subtitlePreview,
                        timeLabel = t.timeLabel,
                        avatar = drawableForKey(t.avatarKey),
                        isOnline = t.isOnline,
                        hasUnread = t.hasUnread,
                        messages = msgs
                    )
                }
            )
        }
        if (snapshot.scheduledClasses.isNotEmpty()) {
            scheduledClasses.clear()
            scheduledClasses.addAll(
                snapshot.scheduledClasses.map { sc ->
                    ScheduledClass(
                        id = sc.id,
                        monthName = sc.monthName,
                        dayOfMonth = sc.dayOfMonth,
                        year = sc.year,
                        timingLabel = sc.timingLabel,
                        totalDays = sc.totalDays,
                        gapDays = sc.gapDays,
                        note = sc.note,
                        partnerName = sc.partnerName,
                        topic = sc.topic
                    )
                }
            )
        }
        if (snapshot.bookmarks.isNotEmpty()) {
            bookmarkedMentorIds.clear()
            bookmarkedCourseIds.clear()
            snapshot.bookmarks.forEach { b ->
                if (b.itemType == "mentor") bookmarkedMentorIds.add(b.itemId)
                else if (b.itemType == "course") bookmarkedCourseIds.add(b.itemId)
            }
        }
        if (snapshot.historyLogs.isNotEmpty()) {
            historyItems.clear()
            historyItems.addAll(
                snapshot.historyLogs.map { h ->
                    HistoryItem(h.id, h.title, h.subtitle, h.dateLabel, h.statusLabel)
                }
            )
        }
    }

    private fun drawableForKey(key: String): DrawableResource = when (key) {
        "avatar_james" -> Res.drawable.avatar_james
        "avatar_robbie" -> Res.drawable.avatar_robbie
        "avatar_elvin" -> Res.drawable.avatar_elvin
        "avatar_neha" -> Res.drawable.avatar_neha
        "avatar_jessamine" -> Res.drawable.avatar_jessamine
        "avatar_marcus" -> Res.drawable.avatar_marcus
        "avatar_designer_6" -> Res.drawable.avatar_designer_6
        "avatar_designer_7" -> Res.drawable.avatar_designer_7
        "avatar_designer_8" -> Res.drawable.avatar_designer_8
        "avatar_teams_sc" -> Res.drawable.avatar_teams_sc
        "course_ux_designer" -> Res.drawable.course_ux_designer
        "article_books" -> Res.drawable.article_books
        "article_internships" -> Res.drawable.article_internships
        else -> Res.drawable.avatar_robbie
    }

    private fun keyForDrawable(res: DrawableResource): String = when (res) {
        Res.drawable.avatar_james -> "avatar_james"
        Res.drawable.avatar_robbie -> "avatar_robbie"
        Res.drawable.avatar_elvin -> "avatar_elvin"
        Res.drawable.avatar_neha -> "avatar_neha"
        Res.drawable.avatar_jessamine -> "avatar_jessamine"
        Res.drawable.avatar_marcus -> "avatar_marcus"
        Res.drawable.avatar_designer_6 -> "avatar_designer_6"
        Res.drawable.avatar_designer_7 -> "avatar_designer_7"
        Res.drawable.avatar_designer_8 -> "avatar_designer_8"
        Res.drawable.avatar_teams_sc -> "avatar_teams_sc"
        else -> "avatar_robbie"
    }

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

    private fun syncProfileToBackend() {
        val uid = currentUserId ?: return
        if (!SupabaseConfig.isConfigured) return
        val p = userProfile
        backendScope.launch {
            supabase.upsertProfile(
                ProfileRow(
                    id = uid,
                    firstName = p.firstName,
                    lastName = p.lastName,
                    phone = p.phone,
                    email = p.email,
                    dobDay = p.dobDay,
                    dobMonth = p.dobMonthIndex,
                    dobYear = p.dobYear,
                    occupation = p.occupation,
                    skillOwned = p.skillOwned,
                    experienceYears = p.experienceYears,
                    location = p.location,
                    workLink = p.workLink,
                    description = p.description,
                    achievements = p.achievements,
                    avatarUrl = remoteAvatarUrl,
                    secondaryAvatarUrl = remoteSecondaryAvatarUrl,
                    isPremium = isPremium,
                    selectedPlanId = selectedPlanId,
                    swapsCount = swapsCount,
                    likesCount = likesCount,
                    language = selectedLanguage
                )
            )
        }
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
        val cleaned = identifier.trim()
        if (cleaned.contains("@")) {
            updateProfile { copy(email = cleaned) }
        }
        if (SupabaseConfig.isConfigured && cleaned.contains("@") && password != "oauth") {
            backendStatus = BackendStatus.CONNECTING
            backendScope.launch {
                val res = supabase.signIn(cleaned, password)
                res.onSuccess { uid ->
                    currentUserId = uid
                    isLoggedIn = true
                    AppStorage.putBoolean("logged_in", true)
                    AppStorage.putBoolean("remember_pw", rememberPassword)
                    syncFromSupabase(uid)
                    replaceRoot(AppRoute.Home)
                    showToast("Signed in with Supabase!")
                }.onFailure { err ->
                    backendStatus = BackendStatus.ERROR
                    showToast("Login failed: ${err.message ?: "check credentials"}")
                }
            }
            return
        }
        isLoggedIn = true
        AppStorage.putBoolean("logged_in", true)
        AppStorage.putBoolean("remember_pw", rememberPassword)
        replaceRoot(AppRoute.Home)
        showToast("Welcome back to SkillCircle!")
    }

    fun sendPasswordReset(email: String) {
        if (!SupabaseConfig.isConfigured) {
            showToast("Reset link sent to $email")
            return
        }
        backendScope.launch {
            supabase.resetPassword(email)
                .onSuccess { showToast("Password reset email sent to $email") }
                .onFailure { showToast("Reset error: ${it.message}") }
        }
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
        if (SupabaseConfig.isConfigured) {
            backendStatus = BackendStatus.CONNECTING
            backendScope.launch {
                val res = supabase.signUp(
                    emailInput = userProfile.email,
                    passwordInput = userProfile.password,
                    firstName = userProfile.firstName,
                    lastName = userProfile.lastName
                )
                res.onSuccess { uid ->
                    currentUserId = uid
                    backendStatus = BackendStatus.CONNECTED
                }.onFailure { err ->
                    backendStatus = BackendStatus.ERROR
                    showToast("Signup sync note: ${err.message}")
                }
            }
        }
        navigate(AppRoute.PersonalDob(fromAccount = false))
    }

    fun completeOnboardingSetup() {
        isLoggedIn = true
        AppStorage.putBoolean("logged_in", true)
        if (SupabaseConfig.isConfigured && currentUserId != null) {
            val uid = currentUserId!!
            backendScope.launch {
                primaryPhotoBytes?.let { bytes ->
                    supabase.uploadAvatar(uid, 1, bytes)?.let { url ->
                        remoteAvatarUrl = url
                        AppStorage.putString("remote_avatar_url", url)
                    }
                }
                secondaryPhotoBytes?.let { bytes ->
                    supabase.uploadAvatar(uid, 2, bytes)?.let { url ->
                        remoteSecondaryAvatarUrl = url
                        AppStorage.putString("remote_avatar_url_2", url)
                    }
                }
                syncProfileToBackend()
            }
        }
        replaceRoot(AppRoute.Home)
        showToast("Your SkillCircle profile is ready!")
    }

    fun logout() {
        isDrawerOpen = false
        isLoggedIn = false
        realtimeJob?.cancel()
        currentUserId = null
        AppStorage.putBoolean("logged_in", false)
        if (SupabaseConfig.isConfigured) {
            backendScope.launch { supabase.signOut() }
        }
        replaceRoot(AppRoute.Onboarding)
        showToast("Logged out of SkillCircle")
    }

    fun updateProfile(transform: UserProfile.() -> UserProfile) {
        val updated = userProfile.transform()
        userProfile = updated
        persistUserProfile(updated)
        syncProfileToBackend()
    }

    fun setPrimaryCustomPhoto(bitmap: ImageBitmap?, presetIndex: Int, rawBytes: ByteArray? = null) {
        primaryPhotoBytes = rawBytes
        updateProfile {
            copy(
                customPrimaryBitmap = bitmap,
                primaryPhotoPresetIndex = presetIndex
            )
        }
        val uid = currentUserId
        if (uid != null && rawBytes != null && SupabaseConfig.isConfigured) {
            backendScope.launch {
                supabase.uploadAvatar(uid, 1, rawBytes)?.let { url ->
                    remoteAvatarUrl = url
                    AppStorage.putString("remote_avatar_url", url)
                    syncProfileToBackend()
                }
            }
        }
    }

    fun setSecondaryCustomPhoto(bitmap: ImageBitmap?, presetIndex: Int, rawBytes: ByteArray? = null) {
        secondaryPhotoBytes = rawBytes
        updateProfile {
            copy(
                customSecondaryBitmap = bitmap,
                secondaryPhotoPresetIndex = presetIndex
            )
        }
        val uid = currentUserId
        if (uid != null && rawBytes != null && SupabaseConfig.isConfigured) {
            backendScope.launch {
                supabase.uploadAvatar(uid, 2, rawBytes)?.let { url ->
                    remoteSecondaryAvatarUrl = url
                    AppStorage.putString("remote_avatar_url_2", url)
                    syncProfileToBackend()
                }
            }
        }
    }

    fun getMentor(id: String): Mentor? = mentors.find { it.id == id }

    fun isMentorBookmarked(id: String): Boolean = id in bookmarkedMentorIds

    fun toggleMentorBookmark(id: String) {
        val saved = if (id in bookmarkedMentorIds) {
            bookmarkedMentorIds.remove(id)
            showToast("Removed from saved profiles")
            false
        } else {
            bookmarkedMentorIds.add(id)
            likesCount += 1
            AppStorage.putInt("likes_count", likesCount)
            showToast("Saved to Reference")
            true
        }
        val uid = currentUserId
        if (uid != null && SupabaseConfig.isConfigured) {
            backendScope.launch {
                supabase.setBookmark(uid, "mentor", id, saved)
                syncProfileToBackend()
            }
        }
    }

    fun isCourseBookmarked(id: String): Boolean = id in bookmarkedCourseIds

    fun toggleCourseBookmark(id: String) {
        val saved = if (id in bookmarkedCourseIds) {
            bookmarkedCourseIds.remove(id)
            showToast("Course removed from Reference")
            false
        } else {
            bookmarkedCourseIds.add(id)
            showToast("Course saved to Reference")
            true
        }
        val uid = currentUserId
        if (uid != null && SupabaseConfig.isConfigured) {
            backendScope.launch {
                supabase.setBookmark(uid, "course", id, saved)
            }
        }
    }

    fun hasSentSwapTo(mentorId: String): Boolean =
        swaps.any { it.isSentByMe && it.mentorId == mentorId && it.status != SwapStatus.DECLINED }

    fun toggleSendSwap(mentorId: String) {
        val existingIdx = swaps.indexOfFirst { it.isSentByMe && it.mentorId == mentorId }
        val uid = currentUserId
        if (existingIdx >= 0) {
            val removed = swaps.removeAt(existingIdx)
            if (uid != null && SupabaseConfig.isConfigured) {
                backendScope.launch { supabase.deleteSwap(removed.id) }
            }
            showToast("Swap request withdrawn")
        } else {
            val newEntry = SwapEntry(
                id = "swap_send_${mentorId}_${swaps.size}",
                mentorId = mentorId,
                isSentByMe = true,
                status = SwapStatus.SEEN
            )
            swaps.add(0, newEntry)
            swapsCount += 1
            AppStorage.putInt("swaps_count", swapsCount)
            val m = getMentor(mentorId)
            val hist = if (m != null) {
                HistoryItem(
                    id = "hist_${historyItems.size + 1}",
                    title = "Swap Request Sent to ${m.name}",
                    subtitle = "${m.role} • ${m.experienceYears}year+ experience",
                    dateLabel = "Just now",
                    statusLabel = "Sent"
                ).also { historyItems.add(0, it) }
            } else null

            if (uid != null && SupabaseConfig.isConfigured) {
                backendScope.launch {
                    supabase.upsertSwap(
                        SwapRequestRow(
                            id = newEntry.id,
                            userId = uid,
                            mentorId = mentorId,
                            isSentByMe = true,
                            status = newEntry.status.name,
                            note = newEntry.note
                        )
                    )
                    if (hist != null) {
                        supabase.insertHistoryLog(
                            HistoryLogRow(hist.id, uid, hist.title, hist.subtitle, hist.dateLabel, hist.statusLabel)
                        )
                    }
                    syncProfileToBackend()
                }
            }
            showToast("Swap request sent!")
        }
    }

    fun unswap(swapId: String) {
        swaps.removeAll { it.id == swapId }
        val uid = currentUserId
        if (uid != null && SupabaseConfig.isConfigured) {
            backendScope.launch { supabase.deleteSwap(swapId) }
        }
        showToast("Unswapped successfully")
    }

    fun acceptReceivedSwap(swapId: String) {
        val idx = swaps.indexOfFirst { it.id == swapId }
        if (idx >= 0) {
            val entry = swaps[idx]
            val updated = entry.copy(status = SwapStatus.ACCEPTED)
            swaps[idx] = updated
            swapsCount += 1
            AppStorage.putInt("swaps_count", swapsCount)
            val mentor = getMentor(entry.mentorId)
            val uid = currentUserId
            if (uid != null && SupabaseConfig.isConfigured) {
                backendScope.launch {
                    supabase.upsertSwap(
                        SwapRequestRow(updated.id, uid, updated.mentorId, updated.isSentByMe, updated.status.name, updated.note)
                    )
                    syncProfileToBackend()
                }
            }
            if (mentor != null) {
                ensureThreadForMentor(mentor)
                val hist = HistoryItem(
                    id = "hist_${historyItems.size + 1}",
                    title = "Swap Accepted with ${mentor.name}",
                    subtitle = "${mentor.role} • Ready to message & schedule",
                    dateLabel = "Just now",
                    statusLabel = "Accepted"
                )
                historyItems.add(0, hist)
                if (uid != null && SupabaseConfig.isConfigured) {
                    backendScope.launch {
                        supabase.insertHistoryLog(
                            HistoryLogRow(hist.id, uid, hist.title, hist.subtitle, hist.dateLabel, hist.statusLabel)
                        )
                    }
                }
                showToast("Accepted swap with ${mentor.name}!")
            }
        }
    }

    fun declineReceivedSwap(swapId: String) {
        swaps.removeAll { it.id == swapId }
        val uid = currentUserId
        if (uid != null && SupabaseConfig.isConfigured) {
            backendScope.launch { supabase.deleteSwap(swapId) }
        }
        showToast("Swap request deleted")
    }

    fun toggleJoinCommunity(communityId: String) {
        val idx = communities.indexOfFirst { it.id == communityId }
        if (idx >= 0) {
            val cur = communities[idx]
            val next = cur.copy(joined = !cur.joined)
            communities[idx] = next
            val uid = currentUserId
            if (uid != null && SupabaseConfig.isConfigured) {
                backendScope.launch {
                    supabase.setCommunityMembership(uid, communityId, next.joined)
                }
            }
            showToast(if (next.joined) "Join request sent to ${cur.name}" else "Left ${cur.name}")
        }
    }

    fun createCommunity(name: String, category: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val group = CommunityGroup(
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
        communities.add(0, group)
        val uid = currentUserId
        if (uid != null && SupabaseConfig.isConfigured) {
            backendScope.launch {
                supabase.insertCommunity(
                    CommunityRow(group.id, group.name, group.category, group.description, group.memberCountLabel, group.badgeCountLabel, uid)
                )
                supabase.setCommunityMembership(uid, group.id, true)
            }
        }
        showToast("Community \"$trimmed\" created!")
    }

    fun ensureThreadForMentor(mentor: Mentor): String {
        val existing = threads.find { it.mentorId == mentor.id }
        if (existing != null) return existing.id
        val newId = "thread_${mentor.id}"
        val now = currentTimestampLabel()
        val welcomeMsg = ChatMessage(
            id = "welcome_$newId",
            senderIsMe = false,
            text = "Welcome to SkillCircle! You and ${mentor.name} are now connected to swap skills and schedule classes.",
            timestamp = now,
            isWelcomeBanner = true
        )
        val newThread = ChatThread(
            id = newId,
            mentorId = mentor.id,
            title = mentor.name,
            subtitlePreview = "Start swapping ${mentor.role} skills...",
            timeLabel = now,
            avatar = mentor.avatar,
            isOnline = true,
            hasUnread = false,
            messages = listOf(welcomeMsg)
        )
        threads.add(0, newThread)
        val uid = currentUserId
        if (uid != null && SupabaseConfig.isConfigured) {
            backendScope.launch {
                supabase.upsertChatThread(
                    ChatThreadRow(
                        id = newId,
                        userId = uid,
                        mentorId = mentor.id,
                        title = newThread.title,
                        subtitlePreview = newThread.subtitlePreview,
                        timeLabel = now,
                        avatarKey = keyForDrawable(mentor.avatar),
                        isOnline = true,
                        hasUnread = false
                    )
                )
                supabase.upsertChatMessage(
                    ChatMessageRow(welcomeMsg.id, newId, uid, false, welcomeMsg.text, now, true, null)
                )
            }
        }
        return newId
    }

    fun openChatWithMentor(mentor: Mentor) {
        val threadId = ensureThreadForMentor(mentor)
        navigate(AppRoute.ChatThread(threadId))
    }

    fun markThreadRead(threadId: String) {
        val idx = threads.indexOfFirst { it.id == threadId }
        if (idx >= 0 && threads[idx].hasUnread) {
            val updated = threads[idx].copy(hasUnread = false)
            threads[idx] = updated
            val uid = currentUserId
            if (uid != null && SupabaseConfig.isConfigured) {
                backendScope.launch {
                    supabase.upsertChatThread(
                        ChatThreadRow(
                            id = updated.id,
                            userId = uid,
                            mentorId = updated.mentorId,
                            title = updated.title,
                            subtitlePreview = updated.subtitlePreview,
                            timeLabel = updated.timeLabel,
                            avatarKey = keyForDrawable(updated.avatar),
                            isOnline = updated.isOnline,
                            hasUnread = false
                        )
                    )
                }
            }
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
        val updated = thread.copy(
            messages = nextMessages,
            subtitlePreview = trimmed,
            timeLabel = now,
            hasUnread = false
        )
        threads[idx] = updated
        val uid = currentUserId
        if (uid != null && SupabaseConfig.isConfigured) {
            backendScope.launch {
                supabase.upsertChatThread(
                    ChatThreadRow(
                        id = updated.id,
                        userId = uid,
                        mentorId = updated.mentorId,
                        title = updated.title,
                        subtitlePreview = updated.subtitlePreview,
                        timeLabel = now,
                        avatarKey = keyForDrawable(updated.avatar),
                        isOnline = updated.isOnline,
                        hasUnread = false
                    )
                )
                supabase.upsertChatMessage(
                    ChatMessageRow(outgoing.id, updated.id, uid, true, outgoing.text, now, false, null)
                )
                if (autoReply != null) {
                    supabase.upsertChatMessage(
                        ChatMessageRow(autoReply.id, updated.id, uid, false, autoReply.text, now, false, null)
                    )
                }
            }
        }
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
        val updated = thread.copy(
            messages = thread.messages + invite,
            subtitlePreview = "Sent a class schedule invite",
            timeLabel = now
        )
        threads[idx] = updated
        val uid = currentUserId
        if (uid != null && SupabaseConfig.isConfigured) {
            backendScope.launch {
                supabase.upsertChatThread(
                    ChatThreadRow(updated.id, uid, updated.mentorId, updated.title, updated.subtitlePreview, now, keyForDrawable(updated.avatar), updated.isOnline, updated.hasUnread)
                )
                supabase.upsertChatMessage(
                    ChatMessageRow(invite.id, updated.id, uid, true, invite.text, now, false, ScheduleInviteState.PENDING_TAP.name)
                )
            }
        }
    }

    fun acceptScheduleInviteInThread(threadId: String, messageId: String) {
        val idx = threads.indexOfFirst { it.id == threadId }
        if (idx < 0) return
        val thread = threads[idx]
        val now = currentTimestampLabel()
        val confirmMsg = ChatMessage(
            id = "accepted_confirm_${thread.messages.size + 1}_$now",
            senderIsMe = false,
            text = "Let's find a mutually convenient time to schedule our class and make the most of our shared skills!",
            timestamp = now,
            scheduleInviteState = ScheduleInviteState.ACCEPTED
        )
        val updatedMessages = thread.messages.map {
            if (it.id == messageId) it.copy(scheduleInviteState = ScheduleInviteState.ACCEPTED) else it
        } + confirmMsg
        val updatedThread = thread.copy(
            messages = updatedMessages,
            subtitlePreview = "Class schedule accepted!",
            timeLabel = now
        )
        threads[idx] = updatedThread
        val monthNames = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        val newClass = ScheduledClass(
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
        scheduledClasses.add(0, newClass)
        val uid = currentUserId
        if (uid != null && SupabaseConfig.isConfigured) {
            backendScope.launch {
                supabase.upsertChatMessage(
                    ChatMessageRow(confirmMsg.id, thread.id, uid, false, confirmMsg.text, now, false, ScheduleInviteState.ACCEPTED.name)
                )
                supabase.upsertScheduledClass(
                    ScheduledClassRow(newClass.id, uid, newClass.monthName, newClass.dayOfMonth, newClass.year, newClass.timingLabel, newClass.totalDays, newClass.gapDays, newClass.note, newClass.partnerName, newClass.topic)
                )
            }
        }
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
        val uid = currentUserId
        recipients.forEach { tid ->
            val t = threads.find { it.id == tid }
            val newClass = ScheduledClass(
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
            scheduledClasses.add(0, newClass)
            if (uid != null && SupabaseConfig.isConfigured) {
                backendScope.launch {
                    supabase.upsertScheduledClass(
                        ScheduledClassRow(newClass.id, uid, newClass.monthName, newClass.dayOfMonth, newClass.year, newClass.timingLabel, newClass.totalDays, newClass.gapDays, newClass.note, newClass.partnerName, newClass.topic)
                    )
                }
            }
            sendScheduleInviteMessage(tid)
        }
        val hist = HistoryItem(
            id = "hist_${historyItems.size + 1}",
            title = "Scheduled Class on $draftDayOfMonth $mName",
            subtitle = "$draftSelectedTiming • ${recipients.size} recipient(s)",
            dateLabel = "Just now",
            statusLabel = "Scheduled"
        )
        historyItems.add(0, hist)
        if (uid != null && SupabaseConfig.isConfigured) {
            backendScope.launch {
                supabase.insertHistoryLog(
                    HistoryLogRow(hist.id, uid, hist.title, hist.subtitle, hist.dateLabel, hist.statusLabel)
                )
            }
        }
        showToast("Class invite sent to ${recipients.size} recipient(s)!")
        replaceRoot(AppRoute.Home)
        navigate(AppRoute.TimeTable)
    }

    fun activatePremium(planId: String) {
        selectedPlanId = planId
        isPremium = true
        AppStorage.putString("selected_plan", planId)
        AppStorage.putBoolean("is_premium", true)
        syncProfileToBackend()
        showToast("SkillCircle Premium unlocked!")
    }

    fun updateLanguage(language: String) {
        selectedLanguage = language
        AppStorage.putString("language", language)
        syncProfileToBackend()
        showLanguageDialog = false
        showToast("Language set to $language")
    }
}
