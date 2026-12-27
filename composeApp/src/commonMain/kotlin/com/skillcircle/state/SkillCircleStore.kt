package com.skillcircle.state

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import com.skillcircle.backend.ArticleRow
import com.skillcircle.backend.BackendStatus
import com.skillcircle.backend.ChatMessageRow
import com.skillcircle.backend.ChatThreadRow
import com.skillcircle.backend.ClassCompletionRow
import com.skillcircle.backend.CommunityPostCommentRow
import com.skillcircle.backend.CommunityPostRow
import com.skillcircle.backend.CommunityRow
import com.skillcircle.backend.CourseRow
import com.skillcircle.backend.CreditLedgerRow
import com.skillcircle.backend.HistoryLogRow
import com.skillcircle.backend.MemberDirectoryRow
import com.skillcircle.backend.MentorContactRow
import com.skillcircle.backend.MentorRow
import com.skillcircle.backend.NotificationRow
import com.skillcircle.backend.ProfileRow
import com.skillcircle.backend.ProfileUpdatePayload
import com.skillcircle.backend.RemoteSnapshot
import com.skillcircle.backend.ReportRow
import com.skillcircle.backend.ReviewRow
import com.skillcircle.backend.ScheduledClassRow
import com.skillcircle.backend.SkillTaxonomyRow
import com.skillcircle.backend.StructuredSkillEntry
import com.skillcircle.backend.SupabaseBackend
import com.skillcircle.backend.SupabaseConfig
import com.skillcircle.backend.SwapRequestRow
import com.skillcircle.backend.UserSkillRow
import com.skillcircle.backend.WorkshopRow
import com.skillcircle.data.SeedData
import com.skillcircle.model.AdminReportItem
import com.skillcircle.model.AppRoute
import com.skillcircle.model.AvailabilitySlot
import com.skillcircle.model.BackDismissalTarget
import com.skillcircle.model.BlockedUserItem
import com.skillcircle.model.BookedSlot
import com.skillcircle.model.BottomTab
import com.skillcircle.model.REPORT_STATUS_DISMISSED
import com.skillcircle.model.REPORT_STATUS_OPEN
import com.skillcircle.model.REPORT_STATUS_REVIEWED
import com.skillcircle.model.filterBlockedSwaps
import com.skillcircle.model.filterBlockedThreads
import com.skillcircle.model.formatBlockedUserDisplayName
import com.skillcircle.model.isPartnerBlocked
import com.skillcircle.model.isReportOpen
import com.skillcircle.model.normalizeReportStatus
import com.skillcircle.model.validateReportSubmission
import com.skillcircle.model.DEFAULT_AVAILABILITY_END_HOUR
import com.skillcircle.model.DEFAULT_AVAILABILITY_START_HOUR
import com.skillcircle.model.DEFAULT_SWAP_EXPIRY_MILLIS
import com.skillcircle.model.DOUBLE_BOOKING_ERROR_MESSAGE
import com.skillcircle.model.buildAvailabilitySlots
import com.skillcircle.model.findBookedSwapConflict
import com.skillcircle.model.formatAvailabilitySummary
import com.skillcircle.model.isDoubleBookingError
import com.skillcircle.model.normalizeAvailabilityMode
import com.skillcircle.model.parseIsoLocalDate
import com.skillcircle.model.validateAvailabilityTimeRange
import com.skillcircle.model.resolveBackDismissalTarget
import com.skillcircle.model.CalendarDate
import com.skillcircle.model.CatalogSource
import com.skillcircle.model.ChatMessage
import com.skillcircle.model.ChatThread
import com.skillcircle.model.ClassCompletionGuard
import com.skillcircle.model.CommunityComment
import com.skillcircle.model.CommunityGroup
import com.skillcircle.model.CommunityMemberItem
import com.skillcircle.model.CommunityPost
import com.skillcircle.model.CommunityPreview
import com.skillcircle.model.canDeleteCommunityContent
import com.skillcircle.model.canPostInCommunity
import com.skillcircle.model.filterBlockedCommunityComments
import com.skillcircle.model.filterBlockedCommunityPosts
import com.skillcircle.model.formatCommunityMemberDisplayName
import com.skillcircle.model.validateCommunityCommentBody
import com.skillcircle.model.validateCommunityPostBody
import com.skillcircle.model.ContactVisibility
import com.skillcircle.model.Course
import com.skillcircle.model.CourseProgressSummary
import com.skillcircle.model.computeCourseProgress
import com.skillcircle.model.computeClassReminderPlans
import com.skillcircle.model.normalizeCompletedLessonIndices
import com.skillcircle.model.parseLessonsText
import com.skillcircle.model.resolveOfflineArticlesFallback
import com.skillcircle.model.slugifyContentId
import com.skillcircle.model.validateArticleDraft
import com.skillcircle.model.validateCourseDraft
import com.skillcircle.model.CreditEntryType
import com.skillcircle.model.CreditLedgerEntry
import com.skillcircle.model.ExploreArticle
import com.skillcircle.model.ExploreFilterState
import com.skillcircle.model.HistoryItem
import com.skillcircle.model.MAX_BIO_LENGTH
import com.skillcircle.model.MAX_CLASS_TOPIC_LENGTH
import com.skillcircle.model.MAX_LOCATION_LENGTH
import com.skillcircle.model.MAX_MESSAGE_LENGTH
import com.skillcircle.model.MAX_NAME_LENGTH
import com.skillcircle.model.MAX_POST_LENGTH
import com.skillcircle.model.MAX_PROFILE_SKILLS_LENGTH
import com.skillcircle.model.MAX_REPORT_REASON_LENGTH
import com.skillcircle.model.MAX_REVIEW_LENGTH
import com.skillcircle.model.MAX_SKILL_NAME_LENGTH
import com.skillcircle.model.MAX_SWAP_NOTE_LENGTH
import com.skillcircle.model.MAX_WORKSHOP_LOCATION_LENGTH
import com.skillcircle.model.MAX_WORKSHOP_TITLE_LENGTH
import com.skillcircle.model.Mentor
import com.skillcircle.model.ProfileCompleteness
import com.skillcircle.model.ReciprocalMatchResult
import com.skillcircle.model.ScheduleInviteAcceptGuard
import com.skillcircle.model.ScheduleInviteState
import com.skillcircle.model.ScheduleProposal
import com.skillcircle.model.ScheduledClass
import com.skillcircle.model.ScheduledClassStatus
import com.skillcircle.model.SessionVerificationResult
import com.skillcircle.model.SWAP_REQUEST_CREDIT_COST
import com.skillcircle.model.SwapEntry
import com.skillcircle.model.SwapRequestGuard
import com.skillcircle.model.SwapStatus
import com.skillcircle.model.SwapTab
import com.skillcircle.model.SKILL_KIND_TEACH
import com.skillcircle.model.SKILL_KIND_WANT
import com.skillcircle.model.SkillCatalogOption
import com.skillcircle.model.StructuredSkillMatchInput
import com.skillcircle.model.TeachSkillEntry
import com.skillcircle.model.TimeCreditSummary
import com.skillcircle.model.UiNotification
import com.skillcircle.model.UserProfile
import com.skillcircle.model.UserReview
import com.skillcircle.model.WEEKLY_CREDITS_ALLOWANCE
import com.skillcircle.model.WEEKLY_CYCLE_MILLIS
import com.skillcircle.model.WeeklyRolloutStatus
import com.skillcircle.model.WorkshopAction
import com.skillcircle.model.WorkshopAttendeeItem
import com.skillcircle.model.WorkshopItem
import com.skillcircle.model.WorkshopJoinGuard
import com.skillcircle.model.calculateProfileCompleteness
import com.skillcircle.model.calculateTimeCreditSummary
import com.skillcircle.model.calculateWeeklyRolloutStatus
import com.skillcircle.model.resolveDisplayedRating
import com.skillcircle.model.computeStructuredReciprocalMatch
import com.skillcircle.model.normalizeSkillCategory
import com.skillcircle.model.normalizeSkillLevel
import com.skillcircle.model.parseDeclaredTeachSkillLevels
import com.skillcircle.model.parseTeachSkillEntries
import com.skillcircle.model.parseWantSkillList
import com.skillcircle.model.rankReciprocalMatches
import com.skillcircle.model.slugifySkillId
import com.skillcircle.model.evaluateWorkshopJoinGuard
import com.skillcircle.model.hasMoreSearchPages
import com.skillcircle.model.hasScheduleConflict
import com.skillcircle.model.normalizeSearchPage
import com.skillcircle.model.DEFAULT_ALLOW_REMEMBERED_EMAIL_POLICY
import com.skillcircle.model.DEFAULT_DRAFT_GAP_DAYS
import com.skillcircle.model.DEFAULT_DRAFT_TIMING
import com.skillcircle.model.DEFAULT_DRAFT_TOTAL_DAYS
import com.skillcircle.model.DEFAULT_LANGUAGE
import com.skillcircle.model.DEFAULT_NOTIFICATIONS_ENABLED
import com.skillcircle.model.DEFAULT_PREFERRED_SWAP_MODE
import com.skillcircle.model.DEFAULT_REMEMBER_ME_ENABLED
import com.skillcircle.model.AuthDeepLinkErrorKind
import com.skillcircle.model.PENDING_AUTH_EMAIL_STORAGE_KEY
import com.skillcircle.model.PUSH_TOKEN_STORAGE_KEY
import com.skillcircle.model.PUSH_TOKEN_USER_STORAGE_KEY
import com.skillcircle.model.authDeepLinkErrorMessage
import com.skillcircle.model.authDeepLinkFingerprint
import com.skillcircle.model.classifyAuthDeepLinkError
import com.skillcircle.model.isAuthCallbackDeepLink
import com.skillcircle.model.mapBackendNotificationToUi
import com.skillcircle.model.resolveUnreadNotificationBadgeCount
import com.skillcircle.model.parseAuthDeepLink
import com.skillcircle.model.validateAuthDeepLinkAccount
import com.skillcircle.model.resetUserScopedCommunities
import com.skillcircle.model.resetUserScopedWorkshops
import com.skillcircle.model.resolveRememberedEmailForSave
import com.skillcircle.model.resolveRememberedEmailOnLogout
import com.skillcircle.model.resolvePushTokenSyncPlan
import com.skillcircle.model.resolveWorkshopAction
import com.skillcircle.model.resolveWorkshopAfterToggle
import com.skillcircle.model.resolveWorkshopAfterWaitlistToggle
import com.skillcircle.model.rollbackNotificationReadState
import com.skillcircle.model.validateCommunityName
import com.skillcircle.model.validateEmail
import com.skillcircle.model.validateEmailChange
import com.skillcircle.model.validatePasswordChange
import com.skillcircle.model.validateFutureScheduleProposal
import com.skillcircle.model.resolveCompletenessSetupRoute
import com.skillcircle.model.resolveOnboardingStepRoute
import com.skillcircle.model.shouldShowFinishSetupPrompt
import com.skillcircle.model.validateOnboardingCompleteness
import com.skillcircle.model.validatePasswordStrength
import com.skillcircle.model.validatePhone
import com.skillcircle.model.validateProfileDob
import com.skillcircle.model.validateProfileUpdate
import com.skillcircle.model.validateTextLength
import com.skillcircle.model.validateUsernameFull
import com.skillcircle.model.validateWorkLink
import com.skillcircle.model.workshopJoinGuardMessage
import com.skillcircle.platform.currentTimeMinutesOfDay
import com.skillcircle.platform.openExternalUrl
import com.skillcircle.model.canAcceptOrDeclineSwap
import com.skillcircle.model.canCounterProposeSwap
import com.skillcircle.model.canSendChatMessage
import com.skillcircle.model.canWithdrawPendingSwap
import com.skillcircle.model.isSwapExpired
import com.skillcircle.model.resolveEffectiveSwapStatus
import com.skillcircle.model.canonicalDirectThreadId
import com.skillcircle.model.classCompletionIdempotencyKey
import com.skillcircle.model.deduplicateCatalogItems
import com.skillcircle.model.evaluateClassCompletionGuard
import com.skillcircle.model.evaluateScheduleInviteAcceptGuard
import com.skillcircle.model.evaluateSwapRequestGuard
import com.skillcircle.model.extractCreditedClassIds
import com.skillcircle.model.filterActiveScheduledClasses
import com.skillcircle.model.findSwapEntryByPartnerId
import com.skillcircle.model.formatEpochMillisAsIsoUtc
import com.skillcircle.model.formatSwapNote
import com.skillcircle.model.isActiveScheduledClass
import com.skillcircle.model.isCatalogSourceReadOnly
import com.skillcircle.model.isClassCompletionTimedOut
import com.skillcircle.model.isChatThreadParticipant
import com.skillcircle.model.isDuplicateUsernameError
import com.skillcircle.model.isExactUsernameQuery
import com.skillcircle.model.isSelfSwapTarget
import com.skillcircle.model.isUuid
import com.skillcircle.model.offlineCatalogBannerMessage
import com.skillcircle.model.offlineCatalogBannerTitle
import com.skillcircle.model.parseIsoInstantToEpochMillis
import com.skillcircle.model.validateFutureInstantTimestamp
import com.skillcircle.model.resolveOfflineCatalogFallback
import com.skillcircle.model.rollbackBookmarkIds
import com.skillcircle.model.rollbackChatMessage
import com.skillcircle.model.rollbackCommunityMembership
import com.skillcircle.model.rollbackScheduledClass
import com.skillcircle.model.rollbackSwapInsertion
import com.skillcircle.model.rollbackSwapRemoval
import com.skillcircle.model.rollbackSwapStatus
import com.skillcircle.model.swapRequestGuardMessage
import com.skillcircle.model.isValidUsername
import com.skillcircle.model.normalizeTrustedRoles
import com.skillcircle.model.normalizeUsername
import com.skillcircle.model.parseSwapSummary
import com.skillcircle.model.resolveHasAdminRole
import com.skillcircle.model.resolvePostSplashRoute
import com.skillcircle.model.resolveScheduledClassDateFromParts
import com.skillcircle.model.resolveScheduledClassStatus
import com.skillcircle.model.resolveSessionRestoreDecision
import com.skillcircle.model.shouldDisplayMemberInExplore
import com.skillcircle.model.resolveBottomTabBackStack
import com.skillcircle.model.resolveMentorById
import com.skillcircle.model.resolveThreadById
import com.skillcircle.model.resolveBottomTabRoute
import com.skillcircle.model.resolveChatRecipientId
import com.skillcircle.model.resolveMessageSenderIsMe
import com.skillcircle.model.resolveScheduledClassPartnerName
import com.skillcircle.model.scheduleInviteAcceptGuardMessage
import com.skillcircle.model.resolveSwapIsSentByMe
import com.skillcircle.model.resolveSwapPartnerId
import com.skillcircle.model.resolveSwapPartnerName
import com.skillcircle.model.resolveThreadDisplayTitle
import com.skillcircle.model.resolveThreadPartnerId
import com.skillcircle.model.resolveThreadUnreadForUser
import com.skillcircle.model.sanitizePublicCopy
import com.skillcircle.model.shouldNotifyIncomingSwap
import com.skillcircle.model.validateAvatarUploadBytes
import com.skillcircle.model.shouldNotifySwapStatusUpdate
import com.skillcircle.platform.AppStorage
import com.skillcircle.platform.cancelLocalClassReminder
import com.skillcircle.platform.cancelSystemNotificationForSwaps
import com.skillcircle.platform.cancelSystemNotificationForThread
import com.skillcircle.platform.currentEpochMillis
import com.skillcircle.platform.currentLocalDate
import com.skillcircle.platform.currentPushToken
import com.skillcircle.platform.epochMillisToLocalDateTime
import com.skillcircle.platform.hasSystemNotificationPermission
import com.skillcircle.platform.localDateTimeToEpochMillis
import com.skillcircle.platform.openSystemNotificationSettings
import com.skillcircle.platform.currentSundayWindowBoundsMs
import com.skillcircle.platform.currentTimestampLabel
import com.skillcircle.platform.isAppInForeground
import com.skillcircle.platform.pushTokenPlatformName
import com.skillcircle.platform.refreshPushToken
import com.skillcircle.platform.requestNotificationPermission
import com.skillcircle.platform.scheduleLocalClassReminder
import com.skillcircle.platform.showSystemNotification
import com.skillcircle.platform.triggerSelectionHaptic
import com.skillcircle.platform.updateAppBadgeCount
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
import io.github.jan.supabase.realtime.PostgresAction
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource

enum class NavTransitionKind {
    TAB,
    PUSH,
    POP,
    REPLACE
}

@Stable
class SkillCircleStore {

    private val storeExceptionHandler = CoroutineExceptionHandler { _, err ->
        lastBackendError = friendlyBackendError(err)
        backendStatus = BackendStatus.ERROR
        isAuthBusy = false
    }
    private val backendScope = CoroutineScope(SupervisorJob() + Dispatchers.Main + storeExceptionHandler)
    private val supabase = SupabaseBackend()
    private var realtimeJob: Job? = null
    private var chatFallbackPollJob: Job? = null
    private var pendingSignOutJob: Job? = null
    private var activeRealtimeUid: String? = null
    private val knownMessageIds = mutableSetOf<String>()
    private val inFlightMessageIds = mutableSetOf<String>()
    private val pendingThreadCreations = mutableMapOf<String, Job>()
    private val pendingClassSyncJobs = mutableMapOf<String, Job>()
    private val completedClassIds = mutableSetOf<String>()
    private val cancelledClassIds = mutableSetOf<String>()
    private val noShowClassIds = mutableSetOf<String>()
    private val userConfirmedClassIds = mutableSetOf<String>()
    private val partnerConfirmedClassIds = mutableSetOf<String>()
    private val firstConfirmedAtByClassId = mutableMapOf<String, String>()
    private val inFlightClassCompletionIds = mutableSetOf<String>()
    private var scheduledClassesMutationSeq = 0L
    private val pendingWorkshopIds = mutableSetOf<String>()
    private var inFlightRefillWeekKey: String? = null
    private var completedRefillWeekKey: String? = null
    private val knownSwapIds = mutableSetOf<String>()
    private val knownSwapStatuses = mutableMapOf<String, SwapStatus>()
    private val inFlightSwapTargetIds = mutableSetOf<String>()
    private val inFlightSwapMutationIds = mutableSetOf<String>()
    private val inFlightBookmarkKeys = mutableSetOf<String>()
    private val inFlightCommunityIds = mutableSetOf<String>()
    private var inFlightInviteAcceptanceIds by mutableStateOf<Set<String>>(emptySet())
    private var profileMutationSeq = 0L
    private var inFlightProfileSyncCount = 0
    private var snapshotSyncSeq = 0L
    private var hasHydratedInitialChat = false
    private var hasHydratedInitialSwaps = false
    private var notificationsMutationSeq = 0L
    private var pendingOpenThreadId: String? = null
    private var pendingOpenSwapTab: SwapTab? = null
    private var pendingOpenTimetable: Boolean = false
    private val scheduledReminderIds = mutableSetOf<String>()
    private var inFlightPushTokenKey: String? = null
    private var directorySearchJob: Job? = null
    private var directorySearchSeq = 0L
    private val listStates = mutableMapOf<String, LazyListState>()
    private val scrollStates = mutableMapOf<String, ScrollState>()

    fun listStateFor(key: String): LazyListState =
        listStates.getOrPut(key) { LazyListState() }

    fun scrollStateFor(key: String): ScrollState =
        scrollStates.getOrPut(key) { ScrollState(0) }

    var backendStatus by mutableStateOf(BackendStatus.CONNECTING)
    var lastBackendError by mutableStateOf<String?>(null)
    var catalogSource by mutableStateOf(CatalogSource.EMPTY)
        private set
    val isCatalogReadOnly: Boolean
        get() = isCatalogSourceReadOnly(catalogSource)
    val offlineCatalogTitle: String
        get() = offlineCatalogBannerTitle(catalogSource)
    val offlineCatalogMessage: String
        get() = offlineCatalogBannerMessage(catalogSource)
    var isAuthBusy by mutableStateOf(false)
    var isSavingUsername by mutableStateOf(false)
    var currentUserId by mutableStateOf<String?>(null)
    var isSessionRestorePending by mutableStateOf(true)
    private var unauthenticatedSplashRoute by mutableStateOf<AppRoute>(AppRoute.Onboarding)
    private var pendingExpiredSessionNotice = false
    private var splashMinDelayElapsed = false
    var primaryPhotoBytes by mutableStateOf<ByteArray?>(null)
    var secondaryPhotoBytes by mutableStateOf<ByteArray?>(null)
    var remoteAvatarUrl by mutableStateOf("")
    var remoteSecondaryAvatarUrl by mutableStateOf("")

    private val backStack = mutableStateListOf<AppRoute>(AppRoute.Splash)
    val currentRoute: AppRoute
        get() = backStack.lastOrNull() ?: AppRoute.Onboarding

    val previousRoute: AppRoute?
        get() = if (backStack.size >= 2) backStack[backStack.lastIndex - 1] else null

    val backStackDepth: Int
        get() = backStack.size

    val canNavigateBack: Boolean
        get() = backStack.size > 1

    var navTransitionKind by mutableStateOf(NavTransitionKind.REPLACE)
    var adminSelectedTab by mutableStateOf(0)
    var lastBottomTabIndex by mutableStateOf(0)
    var tabSlideDirection by mutableStateOf(1)

    var isDrawerOpen by mutableStateOf(false)
    var toastMessage by mutableStateOf<String?>(null)

    var isLoggedIn by mutableStateOf(false)
    var allowRememberedEmailPolicy by mutableStateOf(DEFAULT_ALLOW_REMEMBERED_EMAIL_POLICY)
    var rememberPassword by mutableStateOf(AppStorage.getBoolean("remember_pw", DEFAULT_REMEMBER_ME_ENABLED))
    var notificationsEnabled by mutableStateOf(AppStorage.getBoolean("notifications_enabled", DEFAULT_NOTIFICATIONS_ENABLED))
    var hasNotificationPermission by mutableStateOf(hasSystemNotificationPermission())
        private set
    var notificationPermissionDenied by mutableStateOf(AppStorage.getBoolean("notif_perm_denied_v1", false))
        private set
    private var hasPromptedNotificationPermission by mutableStateOf(AppStorage.getBoolean("notif_perm_prompted_v1", false))
    var rememberedEmail by mutableStateOf(
        resolveRememberedEmailForSave(
            rememberMeEnabled = AppStorage.getBoolean("remember_pw", DEFAULT_REMEMBER_ME_ENABLED),
            email = AppStorage.getString("remembered_email", ""),
            allowRememberedEmailPolicy = DEFAULT_ALLOW_REMEMBERED_EMAIL_POLICY
        )
    )
    var selectedLanguage by mutableStateOf(DEFAULT_LANGUAGE)

    var swapsCount by mutableStateOf(0)
        private set
    var likesCount by mutableStateOf(0)
        private set
    var profileRating by mutableStateOf(0f)
        private set

    var userProfile by mutableStateOf(UserProfile())

    val mentors = mutableStateListOf<Mentor>()
    val directoryUsers = mutableStateListOf<Mentor>()
    var isSearchingDirectory by mutableStateOf(false)
    var directorySearchQuery by mutableStateOf("")
        private set
    var directoryPageOffset by mutableStateOf(0)
        private set
    var hasMoreDirectoryResults by mutableStateOf(false)
        private set
    var isLoadingMoreDirectory by mutableStateOf(false)
        private set
    val courses = mutableStateListOf<Course>()
    val articles = mutableStateListOf<ExploreArticle>()
    val enrolledCourseIds = mutableStateListOf<String>()
    val courseEnrollmentCounts = mutableMapOf<String, Int>()
    var isSavingContentItem by mutableStateOf(false)

    val communities = mutableStateListOf<CommunityGroup>()
    val swaps = mutableStateListOf<SwapEntry>()
    val threads = mutableStateListOf<ChatThread>()
    val scheduledClasses = mutableStateListOf<ScheduledClass>()
    val allScheduledClasses = mutableStateListOf<ScheduledClass>()
    val historyItems = mutableStateListOf<HistoryItem>()

    val bookmarkedMentorIds = mutableStateListOf<String>()
    val bookmarkedCourseIds = mutableStateListOf<String>()

    // Schedule builder draft state (defaults to tomorrow — never a hardcoded past date #31)
    private val initialDraftDate = currentLocalDate().plusDays(1)
    var draftTotalDays by mutableStateOf(30)
    var draftGapDays by mutableStateOf(1)
    var draftSelectedTiming by mutableStateOf("4:00 - 6:00 pm")
    var draftNote by mutableStateOf(
        "Kindly consider accepting the proposed time for the class, as it aligns with my availability and would be convenient for both of us."
    )
    var draftMonthIndex by mutableStateOf(initialDraftDate.month - 1) // 0-based
    var draftDayOfMonth by mutableStateOf(initialDraftDate.dayOfMonth)
    var draftYear by mutableStateOf(initialDraftDate.year)
    val selectedRecipientThreadIds = mutableStateListOf<String>()

    // Active modal sheets / dialogs
    var selectedCourseModal by mutableStateOf<Course?>(null)
    var selectedArticleModal by mutableStateOf<ExploreArticle?>(null)
    var showLanguageDialog by mutableStateOf(false)
    var showSettingsDialog by mutableStateOf(false)
    var showHelpDialog by mutableStateOf(false)
    var showPolicyDialog by mutableStateOf(false)
    var rateSheetClass by mutableStateOf<ScheduledClass?>(null)

    // Filter state for Search/Swap (#62)
    var minExperienceFilter by mutableStateOf(0)
    var minRatingFilter by mutableStateOf(0f)
    var exploreFilter by mutableStateOf(ExploreFilterState())

    // Contact visibility & account recovery (#44, #55, #69)
    var contactVisibility by mutableStateOf(ContactVisibility.ACCEPTED_SWAPS)
    var showPasswordResetModal by mutableStateOf(false)
    var showDeleteAccountConfirm by mutableStateOf(false)
    var isDeletingAccount by mutableStateOf(false)
    var isUpdatingEmail by mutableStateOf(false)
    var isUpdatingPassword by mutableStateOf(false)
    var contactRevision by mutableStateOf(0)
    private val contactCache = mutableMapOf<String, MentorContactRow?>()
    private val contactLoadingIds = mutableSetOf<String>()
    private val contactFailedIds = mutableSetOf<String>()
    private val consumedAuthLinkFingerprints = mutableSetOf<String>()

    // Blocked users, reviews, posts, taxonomy, course progress (#60, #61, #63, #65, #67)
    val blockedUserIds = mutableStateListOf<String>()
    val blockedUsers = mutableStateListOf<BlockedUserItem>()
    val reviewsByUserId = mutableMapOf<String, List<UserReview>>()
    val availabilityByUserId = mutableMapOf<String, List<AvailabilitySlot>>()
    val bookedSlotsByUserId = mutableMapOf<String, List<BookedSlot>>()
    val communityPostsById = mutableMapOf<String, List<CommunityPost>>()
    val communityCommentsByPostId = mutableMapOf<String, List<CommunityComment>>()
    val communityMembersById = mutableMapOf<String, List<CommunityMemberItem>>()
    val communityPreviewsById = mutableMapOf<String, CommunityPreview>()
    val skillTaxonomy = mutableStateListOf<SkillTaxonomyRow>().apply { addAll(SeedData.defaultSkillTaxonomy) }
    val myUserSkills = mutableStateListOf<UserSkillRow>()
    var hasLoadedUserSkills by mutableStateOf(false)
    var hasLoadedProfileSnapshot by mutableStateOf(false)
    var userSkillsRevision by mutableStateOf(0)
    val completedCourseLessons = mutableMapOf<String, Set<Int>>()
    var reportTargetMentor by mutableStateOf<Mentor?>(null)
    var isSubmittingReport by mutableStateOf(false)
    var reportSubmissionError by mutableStateOf<String?>(null)
    var reportSubmittedTargetName by mutableStateOf<String?>(null)
    var reportSubmittedReason by mutableStateOf<String?>(null)

    // Time credits (authoritative server ledger), Sunday rollout countdown & onboarding skill state
    var starterCredits by mutableStateOf(WEEKLY_CREDITS_ALLOWANCE)
    val creditLedger = mutableStateListOf<CreditLedgerEntry>()
    var hasSyncedCreditLedger by mutableStateOf(false)
    var weekStartSundayMs by mutableLongStateOf(0L)
    var nextSundayRefillMs by mutableLongStateOf(0L)
    var lastRefillSundayMs by mutableLongStateOf(0L)
    var clockNowMs by mutableLongStateOf(currentEpochMillis())
    private val creditSummary: TimeCreditSummary
        get() = calculateTimeCreditSummary(
            ledgerEntries = creditLedger,
            fallbackStarterCredits = if (hasSyncedCreditLedger || currentUserId != null) 0 else starterCredits
        )
    val earnedCredits: Int
        get() = creditSummary.earned
    val spentCredits: Int
        get() = creditSummary.spent
    val timeCredits: Int
        get() = creditSummary.balance
    val earnedThisWeek: Int
        get() = creditLedger
            .distinctBy { it.idempotencyKey.ifBlank { it.id } }
            .filter { it.entryType == CreditEntryType.CLASS_COMPLETED && it.amount > 0 }
            .sumOf { it.amount }
    val weeklyRollout: WeeklyRolloutStatus
        get() = calculateWeeklyRolloutStatus(weekStartSundayMs, nextSundayRefillMs, clockNowMs)

    val freeDays = mutableStateListOf<Int>()
    val myAvailabilitySlots = mutableStateListOf<AvailabilitySlot>()
    var defaultAvailabilityStartHour by mutableStateOf(DEFAULT_AVAILABILITY_START_HOUR)
    var defaultAvailabilityEndHour by mutableStateOf(DEFAULT_AVAILABILITY_END_HOUR)
    var preferredSwapMode by mutableStateOf("Both")
    val workshops = mutableStateListOf<WorkshopItem>().apply { addAll(SeedData.defaultWorkshops) }
    val workshopAttendees = mutableStateListOf<WorkshopAttendeeItem>()
    var workshopAttendeesWorkshopId by mutableStateOf<String?>(null)
    var isLoadingWorkshopAttendees by mutableStateOf(false)
    var workshopAttendeesError by mutableStateOf<String?>(null)
    val notifications = mutableStateListOf<UiNotification>()
    val adminReports = mutableStateListOf<AdminReportItem>()
    var isLoadingAdminReports by mutableStateOf(false)
    var adminReportsError by mutableStateOf<String?>(null)
    var hasSyncedNotifications by mutableStateOf(false)
    var serverUnreadNotificationsCount by mutableStateOf<Int?>(null)
        private set
    var isLoadingNotifications by mutableStateOf(false)
        private set
    var notificationsError by mutableStateOf<String?>(null)
        private set
    var reviewsRevision by mutableStateOf(0)
    var availabilityRevision by mutableStateOf(0)
    var bookedSlotsRevision by mutableStateOf(0)
    var postsRevision by mutableStateOf(0)
    var communityMembersRevision by mutableStateOf(0)
    var communityPreviewRevision by mutableStateOf(0)
    var isLoadingCommunityDetail by mutableStateOf(false)
    var courseProgressRevision by mutableStateOf(0)

    val profileCompleteness: ProfileCompleteness
        get() = calculateProfileCompleteness(
            fullName = userProfile.fullName,
            teachSkills = parsedTeachSkills(),
            wantSkills = parsedWantSkills(),
            freeDays = freeDays.toList(),
            bio = userProfile.description
        )

    val showFinishSetupPrompt: Boolean
        get() = shouldShowFinishSetupPrompt(
            isLoggedIn = isLoggedIn,
            hasLoadedProfile = hasLoadedProfileSnapshot,
            completeness = profileCompleteness
        )

    fun openFinishSetup(fromAccount: Boolean = true) {
        val comp = profileCompleteness
        val missing = comp.requiredMissingItems.firstOrNull() ?: comp.missingItems.firstOrNull()
        val targetRoute = if (missing != null) {
            resolveCompletenessSetupRoute(missing, fromAccount = fromAccount)
        } else {
            AppRoute.PersonalCore(fromAccount = fromAccount)
        }
        navigate(targetRoute)
    }

    var backendRoles by mutableStateOf<Set<String>>(emptySet())
        private set
    var backendIsAdmin by mutableStateOf(false)
        private set

    val isAdmin: Boolean
        get() = resolveHasAdminRole(
            currentUserId = currentUserId,
            backendRoles = backendRoles,
            rpcIsAdmin = backendIsAdmin
        )

    val visibleSwaps: List<SwapEntry>
        get() = filterBlockedSwaps(swaps, blockedUserIds.toSet(), currentUserId)

    val visibleThreads: List<ChatThread>
        get() = filterBlockedThreads(threads, blockedUserIds.toSet(), currentUserId)

    val unreadNotificationsCount: Int
        get() = resolveUnreadNotificationBadgeCount(
            serverUnreadCount = serverUnreadNotificationsCount,
            loadedNotifications = notifications
        )

    val unreadMessagesCount: Int
        get() = visibleThreads.count { it.hasUnread }

    val pendingReceivedSwapsCount: Int
        get() {
            val uid = currentUserId
            return visibleSwaps.count { entry ->
                when (entry.status) {
                    SwapStatus.PENDING, SwapStatus.SEEN -> !entry.isSentByMe
                    SwapStatus.COUNTER_PROPOSED -> uid != null && canAcceptOrDeclineSwap(
                        currentUserId = uid,
                        swapSenderId = entry.senderId ?: if (entry.isSentByMe) uid else entry.mentorId,
                        swapRecipientId = entry.recipientId,
                        status = entry.status,
                        counterProposedBy = entry.counterProposedBy
                    )
                    else -> false
                }
            }
        }

    val hasScheduledClassDot: Boolean
        get() = scheduledClasses.isNotEmpty()

    init {
        initWeeklyRolloutState(null)
        hydrateCachedCatalogOnly()
        restoreSupabaseSession()
    }

    private fun mapCreditLedgerRow(row: CreditLedgerRow): CreditLedgerEntry {
        val type = runCatching { CreditEntryType.valueOf(row.entryType.uppercase()) }
            .getOrDefault(CreditEntryType.CLASS_COMPLETED)
        return CreditLedgerEntry(
            id = row.id,
            entryType = type,
            amount = row.amount,
            idempotencyKey = row.idempotencyKey,
            referenceId = row.referenceId,
            title = row.title,
            subtitle = row.subtitle,
            dateLabel = row.dateLabel,
            createdAt = row.createdAt
        )
    }

    private fun initWeeklyRolloutState(uid: String?) {
        val now = currentEpochMillis()
        val (sundayStart, nextSunday) = currentSundayWindowBoundsMs()
        clockNowMs = now
        weekStartSundayMs = sundayStart
        nextSundayRefillMs = nextSunday
        lastRefillSundayMs = sundayStart
    }

    private fun finalizeTimedOutCompletionsAndSync(uid: String) {
        backendScope.launch {
            val finalizedCount = supabase.finalizeTimedOutClassCompletions()
            if (finalizedCount > 0 && currentUserId == uid) {
                refreshScheduledClasses(uid)
                refreshWalletFromServer(uid)
                refreshNotifications(uid)
            }
        }
    }

    fun onTimeTableViewed() {
        val uid = currentUserId ?: return
        clockNowMs = currentEpochMillis()
        finalizeTimedOutCompletionsAndSync(uid)
        dispatchDueClassRemindersAndRefresh(uid)
        refreshScheduledClasses(uid)
    }

    private fun refreshScheduledClasses(uid: String) {
        val startedAtSeq = scheduledClassesMutationSeq
        backendScope.launch {
            val classes = runCatching { supabase.fetchScheduledClasses(uid) }.getOrNull() ?: return@launch
            val completions = runCatching { supabase.fetchClassCompletions(uid) }.getOrNull()
            val confirmed = completions
                ?.filter { it.userId == uid }
                ?.mapTo(mutableSetOf()) { it.classId }
                ?: userConfirmedClassIds.toSet()
            val ledger = runCatching { supabase.fetchCreditLedger(uid) }.getOrNull()
            if (currentUserId != uid || startedAtSeq != scheduledClassesMutationSeq) return@launch
            if (ledger != null) {
                creditLedger.clear()
                creditLedger.addAll(ledger.map(::mapCreditLedgerRow))
                hasSyncedCreditLedger = true
            }
            applyScheduledClassRows(
                rows = classes,
                creditedClassIds = extractCreditedClassIds(creditLedger),
                confirmedClassIds = confirmed,
                completionRows = completions
            )
        }
    }

    private fun applyScheduledClassRows(
        rows: List<ScheduledClassRow>,
        creditedClassIds: Set<String>,
        confirmedClassIds: Set<String>,
        completionRows: List<ClassCompletionRow>? = null
    ) {
        val previousPending = scheduledClasses.filter { it.id in pendingClassSyncJobs }
        val prevPartnerConfirmed = partnerConfirmedClassIds.toSet()
        val prevFirstConfirmed = firstConfirmedAtByClassId.toMap()
        completedClassIds.clear()
        cancelledClassIds.clear()
        noShowClassIds.clear()
        userConfirmedClassIds.clear()
        userConfirmedClassIds.addAll(confirmedClassIds)
        partnerConfirmedClassIds.clear()
        firstConfirmedAtByClassId.clear()

        val uid = currentUserId
        if (completionRows != null) {
            completionRows.forEach { row ->
                if (uid != null && row.userId != uid) {
                    partnerConfirmedClassIds.add(row.classId)
                }
                val ts = row.confirmedAt?.trim().orEmpty()
                if (ts.isNotEmpty()) {
                    val existing = firstConfirmedAtByClassId[row.classId]
                    if (existing == null || ts < existing) {
                        firstConfirmedAtByClassId[row.classId] = ts
                    }
                }
            }
        } else {
            partnerConfirmedClassIds.addAll(prevPartnerConfirmed)
            firstConfirmedAtByClassId.putAll(prevFirstConfirmed)
        }

        val mapped = rows.map { sc ->
            val resolvedStatus = resolveScheduledClassStatus(sc.status, sc.completedAt)
            if (resolvedStatus == ScheduledClassStatus.COMPLETED || sc.id in creditedClassIds) {
                completedClassIds.add(sc.id)
            } else if (resolvedStatus == ScheduledClassStatus.CANCELLED) {
                cancelledClassIds.add(sc.id)
            } else if (resolvedStatus == ScheduledClassStatus.NO_SHOW) {
                noShowClassIds.add(sc.id)
            }
            val otherUserId = when {
                uid != null && sc.userId == uid -> sc.partnerId
                uid != null && sc.partnerId == uid -> sc.userId
                else -> sc.partnerId
            }
            val otherMentorName = otherUserId?.let { getMentor(it)?.name }
            val threadTitle = otherUserId?.let { other ->
                threads.firstOrNull { it.peerId == other || it.creatorId == other || it.mentorId == other }?.title
            }
            val displayPartnerName = resolveScheduledClassPartnerName(
                currentUserId = uid,
                classUserId = sc.userId,
                classPartnerId = sc.partnerId,
                storedPartnerName = sc.partnerName,
                resolvedOtherUserName = otherMentorName,
                fallbackThreadTitle = threadTitle
            )
            val resolvedDate = resolveScheduledClassDateFromParts(
                year = sc.year,
                monthName = sc.monthName,
                dayOfMonth = sc.dayOfMonth,
                isoDate = sc.classDate
            )
            ScheduledClass(
                id = sc.id,
                monthName = resolvedDate?.monthName ?: sc.monthName,
                dayOfMonth = resolvedDate?.dayOfMonth ?: sc.dayOfMonth,
                year = resolvedDate?.year ?: sc.year,
                timingLabel = sc.timingLabel,
                totalDays = sc.totalDays,
                gapDays = sc.gapDays,
                note = sc.note,
                partnerName = displayPartnerName,
                topic = sc.topic,
                userId = sc.userId,
                partnerId = sc.partnerId,
                sourceInviteMessageId = sc.sourceInviteMessageId,
                status = if (sc.id in creditedClassIds) ScheduledClassStatus.COMPLETED else resolvedStatus,
                completedAt = sc.completedAt,
                classDate = resolvedDate?.toIsoDateString() ?: sc.classDate,
                rescheduleReason = sc.rescheduleReason,
                cancelReason = sc.cancelReason,
                noShowReason = sc.noShowReason,
                rescheduledBy = sc.rescheduledBy,
                cancelledBy = sc.cancelledBy,
                noShowReportedBy = sc.noShowReportedBy,
                userConfirmedCompletion = sc.id in userConfirmedClassIds,
                partnerConfirmedCompletion = sc.id in partnerConfirmedClassIds,
                firstConfirmedAt = firstConfirmedAtByClassId[sc.id]
            )
        }
        completedClassIds.addAll(creditedClassIds)

        val allMerged = mapped.toMutableList()
        val mappedIds = allMerged.mapTo(mutableSetOf()) { it.id }
        previousPending.forEach { pending ->
            if (pending.id !in mappedIds &&
                pending.id !in completedClassIds &&
                pending.id !in cancelledClassIds &&
                pending.id !in noShowClassIds &&
                pending.id !in creditedClassIds &&
                isActiveScheduledClass(pending)
            ) {
                allMerged.add(0, pending)
            }
        }
        allScheduledClasses.clear()
        allScheduledClasses.addAll(allMerged.distinctBy { it.id })

        val active = filterActiveScheduledClasses(
            syncedClasses = allMerged,
            creditedClassIds = creditedClassIds,
            completedClassIds = completedClassIds,
            cancelledClassIds = cancelledClassIds,
            noShowClassIds = noShowClassIds
        )

        scheduledClasses.clear()
        scheduledClasses.addAll(active.distinctBy { it.id })
        syncLocalClassReminders()

        rateSheetClass?.let { openCls ->
            if (openCls.id in completedClassIds || openCls.id in cancelledClassIds || openCls.id in noShowClassIds) {
                rateSheetClass = null
            }
        }

        if (pendingOpenTimetable) {
            pendingOpenTimetable = false
            openNotificationRoute(AppRoute.TimeTable)
        }
    }

    private fun refreshWalletFromServer(uid: String) {
        backendScope.launch {
            runCatching { supabase.fetchCreditLedger(uid) }
                .onSuccess { rows ->
                    if (currentUserId == uid) {
                        creditLedger.clear()
                        creditLedger.addAll(rows.map(::mapCreditLedgerRow))
                        hasSyncedCreditLedger = true
                    }
                }
            runCatching { supabase.fetchHistoryLogs(uid) }
                .onSuccess { rows ->
                    if (currentUserId == uid) {
                        historyItems.clear()
                        historyItems.addAll(
                            rows.map { h ->
                                HistoryItem(h.id, h.title, h.subtitle, h.dateLabel, h.statusLabel)
                            }
                        )
                    }
                }
        }
    }

    fun checkWeeklyRolloutRefill(uid: String? = currentUserId) {
        val now = currentEpochMillis()
        val (sundayStart, nextSunday) = currentSundayWindowBoundsMs()
        clockNowMs = now
        weekStartSundayMs = sundayStart
        nextSundayRefillMs = nextSunday
        lastRefillSundayMs = sundayStart

        // Sunday refill is strictly server-controlled and idempotent across reinstalls & devices.
        if (uid == null || !isLoggedIn) return
        val weekKey = "$uid:$sundayStart"
        if (inFlightRefillWeekKey == weekKey || completedRefillWeekKey == weekKey) return

        inFlightRefillWeekKey = weekKey
        backendScope.launch {
            try {
                supabase.claimWeeklyCreditRefill()
                    .onSuccess { result ->
                        if (currentUserId != uid) return@onSuccess
                        completedRefillWeekKey = weekKey
                        refreshWalletFromServer(uid)
                        if (result.applied && result.amountAdded > 0) {
                            refreshNotifications(uid)
                        }
                    }
            } finally {
                if (inFlightRefillWeekKey == weekKey) {
                    inFlightRefillWeekKey = null
                }
            }
        }
    }

    private fun nextRemoteId(prefix: String, uid: String): String {
        val seq = AppStorage.getInt("sb_row_seq", 100) + 1
        AppStorage.putInt("sb_row_seq", seq)
        return "${prefix}_${uid.take(8)}_${currentEpochMillis()}_$seq"
    }

    fun onSystemNotificationPermissionChanged(granted: Boolean) {
        hasNotificationPermission = granted
        if (granted) {
            notificationPermissionDenied = false
            AppStorage.putBoolean("notif_perm_denied_v1", false)
            if (isLoggedIn && notificationsEnabled) {
                refreshPushToken()
                syncCurrentPushToken(currentUserId)
                syncLocalClassReminders()
            }
        } else {
            if (hasPromptedNotificationPermission) {
                notificationPermissionDenied = true
                AppStorage.putBoolean("notif_perm_denied_v1", true)
            }
            cancelAllLocalClassReminders()
        }
    }

    fun requestNotificationPermissionIfNeeded(force: Boolean = false, openSettingsIfDenied: Boolean = false) {
        val granted = hasSystemNotificationPermission()
        hasNotificationPermission = granted
        if (granted) {
            notificationPermissionDenied = false
            AppStorage.putBoolean("notif_perm_denied_v1", false)
            if (isLoggedIn && notificationsEnabled) {
                refreshPushToken()
                syncCurrentPushToken(currentUserId)
                syncLocalClassReminders()
            }
            return
        }
        if (notificationPermissionDenied) {
            if (openSettingsIfDenied) {
                openNotificationSettings()
            } else if (force) {
                showToast("Notifications are disabled in system settings. Enable them to get alerts.")
            }
            return
        }
        if (!force && hasPromptedNotificationPermission) return
        hasPromptedNotificationPermission = true
        AppStorage.putBoolean("notif_perm_prompted_v1", true)
        requestNotificationPermission()
    }

    fun openNotificationSettings() {
        if (!openSystemNotificationSettings()) {
            showToast("Open Settings → Apps → SkillCircle → Notifications to enable alerts.")
        }
    }

    private fun cancelAllLocalClassReminders() {
        val idsToCancel = (scheduledReminderIds + scheduledClasses.map { it.id }).toSet()
        idsToCancel.forEach { cancelLocalClassReminder(it) }
        scheduledReminderIds.clear()
    }

    private fun syncLocalClassReminders() {
        if (!isLoggedIn || !notificationsEnabled || !hasSystemNotificationPermission()) {
            cancelAllLocalClassReminders()
            return
        }
        val plans = computeClassReminderPlans(
            classes = scheduledClasses.toList(),
            nowEpochMs = currentEpochMillis(),
            toEpochMillis = ::localDateTimeToEpochMillis
        )
        val nextIds = plans.mapTo(mutableSetOf()) { it.id }
        val staleIds = scheduledReminderIds.filter { it !in nextIds }
        staleIds.forEach { cancelLocalClassReminder(it) }
        scheduledReminderIds.clear()
        scheduledReminderIds.addAll(nextIds)
        plans.forEach { plan ->
            scheduleLocalClassReminder(
                id = plan.id,
                title = plan.title,
                body = plan.body,
                triggerAtEpochMs = plan.triggerAtEpochMs
            )
        }
    }

    fun updateNotificationsEnabled(enabled: Boolean) {
        notificationsEnabled = enabled
        AppStorage.putBoolean("notifications_enabled", enabled)
        if (enabled) {
            requestNotificationPermissionIfNeeded(force = true, openSettingsIfDenied = false)
            if (hasSystemNotificationPermission()) {
                refreshPushToken()
                syncCurrentPushToken(currentUserId)
                syncLocalClassReminders()
            }
        } else {
            cancelAllLocalClassReminders()
            val uid = currentUserId
            val tokenToRemove = resolveActivePushTokenForRemoval()
            clearPushTokenTracking()
            if (!uid.isNullOrBlank() && tokenToRemove.isNotBlank()) {
                backendScope.launch {
                    runCatching { supabase.deleteDeviceToken(uid, tokenToRemove) }
                }
            }
        }
    }

    private fun openNotificationRoute(route: AppRoute) {
        if (currentRoute == AppRoute.Splash) {
            replaceRoot(AppRoute.Home)
        }
        navigate(route)
    }

    fun handleNotificationThreadOpen(threadId: String) {
        val cleaned = threadId.trim()
        if (cleaned.isEmpty()) return
        if (!isLoggedIn || currentUserId == null) {
            pendingOpenThreadId = cleaned
            return
        }
        val exists = threads.any { it.id == cleaned }
        if (exists) {
            pendingOpenThreadId = null
            markThreadRead(cleaned)
            openNotificationRoute(AppRoute.ChatThread(cleaned))
        } else {
            pendingOpenThreadId = cleaned
            currentUserId?.let { refreshChatMessages(it, notifyNewMessages = false) }
        }
    }

    fun handleNotificationSwapOpen(rawTab: String) {
        val targetTab = runCatching { SwapTab.valueOf(rawTab.trim().uppercase()) }.getOrDefault(SwapTab.RECEIVED)
        cancelSystemNotificationForSwaps()
        if (!isLoggedIn || currentUserId == null) {
            pendingOpenSwapTab = targetTab
            return
        }
        pendingOpenSwapTab = null
        markSwapNotificationsRead()
        openNotificationRoute(AppRoute.Swap(targetTab))
    }

    fun handleNotificationTimetableOpen() {
        if (!isLoggedIn || currentUserId == null) {
            pendingOpenTimetable = true
            return
        }
        pendingOpenTimetable = false
        openNotificationRoute(AppRoute.TimeTable)
    }

    fun onSwapTabViewed(tab: SwapTab) {
        currentUserId?.let { expireLocalSwapsAndSync(it) }
        cancelSystemNotificationForSwaps()
        val matchedIds = notifications
            .filter { (it.kind == "swap" || it.kind == "accept") && (it.swapTab == null || it.swapTab == tab) && it.unread }
            .map { it.id }
        persistNotificationsRead(matchedIds)
    }

    private fun markSwapNotificationsRead() {
        val matchedIds = notifications
            .filter { (it.kind == "swap" || it.kind == "accept") && it.unread }
            .map { it.id }
        persistNotificationsRead(matchedIds)
    }

    private fun syncBadgeCount() {
        updateAppBadgeCount(unreadNotificationsCount)
    }

    fun onAppForegroundChanged(inForeground: Boolean) {
        val uid = currentUserId ?: return
        if (inForeground && isLoggedIn) {
            hasNotificationPermission = hasSystemNotificationPermission()
            backendScope.launch {
                val verification = runCatching { supabase.verifySession() }
                    .getOrDefault(SessionVerificationResult.RefreshFailed)
                if (currentUserId != uid || !isLoggedIn) return@launch
                if (verification !is SessionVerificationResult.Active) {
                    handleInvalidatedSession(
                        prevUid = uid,
                        destinationRoute = AppRoute.Login,
                        showExpiredNotice = true
                    )
                    return@launch
                }
                refreshChatMessages(uid, notifyNewMessages = hasHydratedInitialChat)
                expireLocalSwapsAndSync(uid)
                refreshSwaps(uid, notifyChanges = hasHydratedInitialSwaps)
                finalizeTimedOutCompletionsAndSync(uid)
                dispatchDueClassRemindersAndRefresh(uid)
                refreshScheduledClasses(uid)
                refreshNotifications(uid)
                startRealtimeSync(uid)
                if (notificationsEnabled && hasNotificationPermission) {
                    refreshPushToken()
                    syncCurrentPushToken(uid)
                    syncLocalClassReminders()
                }
                val activeRoute = currentRoute
                if (activeRoute is AppRoute.ChatThread) {
                    markThreadRead(activeRoute.threadId)
                } else if (activeRoute == AppRoute.Swap(SwapTab.RECEIVED)) {
                    onSwapTabViewed(SwapTab.RECEIVED)
                }
            }
        }
    }

    private fun friendlyBackendError(err: Throwable): String {
        val msg = (err.message ?: err.toString()).trim()
        return when {
            msg.contains("cannot accept their own schedule invite", ignoreCase = true) ->
                "You cannot accept your own schedule invite. Wait for your partner to confirm."
            msg.contains("Only the invite recipient can accept", ignoreCase = true) ->
                "Only the invite recipient can accept this schedule invite."
            msg.contains("Schedule invites require a distinct recipient", ignoreCase = true) ->
                "Schedule invites can only be sent in a chat with another member."
            msg.contains("Schedule invites must start as PENDING_TAP", ignoreCase = true) ||
                msg.contains("Schedule invite acceptance fields are backend controlled", ignoreCase = true) ||
                msg.contains("accept_schedule_invite", ignoreCase = true) ->
                "Schedule invite acceptance must be completed by the recipient."
            msg.contains("swap_requests_no_self_request", ignoreCase = true) ||
                msg.contains("cannot send a swap request to yourself", ignoreCase = true) ->
                "You cannot send a swap request to yourself."
            msg.contains("Workshop is full", ignoreCase = true) ->
                "This workshop is full. You can join the waitlist instead."
            msg.contains("still has open seats", ignoreCase = true) ->
                "A seat is open! Tap Join to claim your spot."
            msg.contains("Hosts cannot join", ignoreCase = true) ->
                "You're hosting this workshop."
            msg.contains("Only the workshop host", ignoreCase = true) ->
                "Only the workshop host can view the attendee list."
            msg.contains("Workshop not found", ignoreCase = true) ->
                "This workshop is no longer available."
            msg.contains("Insufficient time credits", ignoreCase = true) ->
                "You don't have enough time credits to join this workshop."
            isDuplicateUsernameError(msg) ->
                "That username is already taken. Please choose another."
            msg.contains("idx_communities_name_unique", ignoreCase = true) ||
                msg.contains("communities_name", ignoreCase = true) ->
                "A community with that name already exists."
            msg.contains("idx_swap_requests_unique_pending", ignoreCase = true) ||
                msg.contains("23505", ignoreCase = true) ||
                msg.contains("duplicate key", ignoreCase = true) ->
                "A pending swap request already exists for this member."
            msg.contains("reserved", ignoreCase = true) && msg.contains("username", ignoreCase = true) ->
                "That username is reserved. Please choose another."
            msg.contains("date of birth", ignoreCase = true) ||
                msg.contains("at least 13 years old", ignoreCase = true) ->
                "Please enter a valid date of birth (ages 13–100)."
            msg.contains("profiles_text_lengths_check", ignoreCase = true) ->
                "One or more profile fields exceed the allowed character limit."
            msg.contains("PGRST", ignoreCase = true) ||
                msg.contains("schema cache", ignoreCase = true) ||
                msg.contains("supabase", ignoreCase = true) ->
                "Unable to sync right now. Please try again shortly."
            msg.contains("Invalid login credentials", ignoreCase = true) ->
                "Incorrect email or password."
            msg.contains("already registered", ignoreCase = true) ->
                "An account with this email already exists."
            msg.length > 140 ->
                "Connection error. Please try again."
            else -> msg.ifBlank { "Something went wrong. Please try again." }
        }
    }

    private fun reportBackendError(action: String, err: Throwable) {
        val friendly = friendlyBackendError(err)
        lastBackendError = friendly
        backendStatus = BackendStatus.ERROR
        showToast("$action couldn't finish: $friendly")
    }

    fun setRememberPasswordEnabled(enabled: Boolean) {
        val allowed = enabled && allowRememberedEmailPolicy
        rememberPassword = allowed
        AppStorage.putBoolean("remember_pw", allowed)
        if (!allowed) {
            rememberedEmail = ""
            AppStorage.putString("remembered_email", "")
        }
    }

    fun prefillLoginEmail(): String =
        resolveRememberedEmailForSave(
            rememberMeEnabled = rememberPassword,
            email = rememberedEmail,
            allowRememberedEmailPolicy = allowRememberedEmailPolicy
        )

    private fun applyRememberedEmailPolicyOnSessionEnd(forceClear: Boolean = false) {
        val outcome = resolveRememberedEmailOnLogout(
            rememberMeEnabled = if (forceClear) false else rememberPassword,
            currentEmail = rememberedEmail,
            allowRememberedEmailPolicy = if (forceClear) false else allowRememberedEmailPolicy
        )
        rememberPassword = outcome.rememberMeEnabled
        rememberedEmail = outcome.rememberedEmail
        AppStorage.putBoolean("remember_pw", outcome.rememberMeEnabled)
        AppStorage.putString("remembered_email", outcome.rememberedEmail)
    }

    private fun clearUserSessionData(
        resetRememberedEmail: Boolean = false,
        forceClearRememberedEmail: Boolean = false
    ) {
        threads.forEach { cancelSystemNotificationForThread(it.id) }
        cancelAllLocalClassReminders()
        cancelSystemNotificationForSwaps()
        realtimeJob?.cancel()
        chatFallbackPollJob?.cancel()
        chatFallbackPollJob = null
        activeRealtimeUid = null
        pendingThreadCreations.values.forEach { it.cancel() }
        pendingThreadCreations.clear()
        pendingClassSyncJobs.values.forEach { it.cancel() }
        pendingClassSyncJobs.clear()
        completedClassIds.clear()
        cancelledClassIds.clear()
        noShowClassIds.clear()
        userConfirmedClassIds.clear()
        partnerConfirmedClassIds.clear()
        firstConfirmedAtByClassId.clear()
        inFlightClassCompletionIds.clear()
        scheduledClassesMutationSeq = 0L
        pendingWorkshopIds.clear()
        inFlightRefillWeekKey = null
        completedRefillWeekKey = null
        inFlightMessageIds.clear()
        knownMessageIds.clear()
        knownSwapIds.clear()
        knownSwapStatuses.clear()
        inFlightSwapTargetIds.clear()
        inFlightSwapMutationIds.clear()
        inFlightBookmarkKeys.clear()
        inFlightCommunityIds.clear()
        inFlightInviteAcceptanceIds = emptySet()
        isSavingUsername = false
        isAuthBusy = false
        isSearchingDirectory = false
        isLoadingMoreDirectory = false
        directorySearchQuery = ""
        directoryPageOffset = 0
        hasMoreDirectoryResults = false
        lastBackendError = null
        pendingExpiredSessionNotice = false
        isDrawerOpen = false
        toastMessage = null
        profileMutationSeq = 0L
        inFlightProfileSyncCount = 0
        snapshotSyncSeq += 1
        hasHydratedInitialChat = false
        hasHydratedInitialSwaps = false
        pendingOpenThreadId = null
        pendingOpenSwapTab = null
        pendingOpenTimetable = false
        clearPushTokenTracking()
        directorySearchSeq += 1
        directorySearchJob?.cancel()
        directorySearchJob = null
        listStates.clear()
        scrollStates.clear()
        lastBottomTabIndex = 0
        tabSlideDirection = 1
        currentUserId = null
        isLoggedIn = false
        selectedLanguage = DEFAULT_LANGUAGE
        notificationsEnabled = DEFAULT_NOTIFICATIONS_ENABLED
        AppStorage.putBoolean("notifications_enabled", DEFAULT_NOTIFICATIONS_ENABLED)
        swapsCount = 0
        likesCount = 0
        profileRating = 0f
        remoteAvatarUrl = ""
        remoteSecondaryAvatarUrl = ""
        primaryPhotoBytes = null
        secondaryPhotoBytes = null
        userProfile = UserProfile()
        swaps.clear()
        threads.clear()
        scheduledClasses.clear()
        allScheduledClasses.clear()
        historyItems.clear()
        starterCredits = WEEKLY_CREDITS_ALLOWANCE
        creditLedger.clear()
        hasSyncedCreditLedger = false
        initWeeklyRolloutState(null)
        bookmarkedMentorIds.clear()
        bookmarkedCourseIds.clear()
        selectedRecipientThreadIds.clear()
        notifications.clear()
        hasSyncedNotifications = false
        serverUnreadNotificationsCount = null
        isLoadingNotifications = false
        notificationsError = null
        notificationsMutationSeq = 0L
        directoryUsers.clear()
        blockedUserIds.clear()
        blockedUsers.clear()
        reviewsByUserId.clear()
        availabilityByUserId.clear()
        bookedSlotsByUserId.clear()
        communityPostsById.clear()
        communityCommentsByPostId.clear()
        communityMembersById.clear()
        communityPreviewsById.clear()
        completedCourseLessons.clear()
        enrolledCourseIds.clear()
        courseEnrollmentCounts.clear()
        isSavingContentItem = false
        myUserSkills.clear()
        hasLoadedUserSkills = false
        hasLoadedProfileSnapshot = false
        skillTaxonomy.clear()
        skillTaxonomy.addAll(SeedData.defaultSkillTaxonomy)
        reviewsRevision += 1
        availabilityRevision += 1
        bookedSlotsRevision += 1
        postsRevision += 1
        communityMembersRevision += 1
        communityPreviewRevision += 1
        isLoadingCommunityDetail = false
        courseProgressRevision += 1
        userSkillsRevision += 1
        reportTargetMentor = null
        isSubmittingReport = false
        reportSubmissionError = null
        reportSubmittedTargetName = null
        reportSubmittedReason = null
        // Reset user-scoped preferences & filters so the next account starts clean (#35)
        freeDays.clear()
        myAvailabilitySlots.clear()
        defaultAvailabilityStartHour = DEFAULT_AVAILABILITY_START_HOUR
        defaultAvailabilityEndHour = DEFAULT_AVAILABILITY_END_HOUR
        preferredSwapMode = DEFAULT_PREFERRED_SWAP_MODE
        contactVisibility = ContactVisibility.ACCEPTED_SWAPS
        minExperienceFilter = 0
        minRatingFilter = 0f
        exploreFilter = ExploreFilterState()
        val tomorrow = currentLocalDate().plusDays(1)
        draftTotalDays = DEFAULT_DRAFT_TOTAL_DAYS
        draftGapDays = DEFAULT_DRAFT_GAP_DAYS
        draftMonthIndex = tomorrow.month - 1
        draftDayOfMonth = tomorrow.dayOfMonth
        draftYear = tomorrow.year
        draftSelectedTiming = DEFAULT_DRAFT_TIMING
        draftNote = ""
        selectedCourseModal = null
        selectedArticleModal = null
        showLanguageDialog = false
        showSettingsDialog = false
        showHelpDialog = false
        showPolicyDialog = false
        showPasswordResetModal = false
        showDeleteAccountConfirm = false
        isDeletingAccount = false
        isUpdatingEmail = false
        isUpdatingPassword = false
        contactCache.clear()
        contactLoadingIds.clear()
        contactFailedIds.clear()
        contactRevision += 1
        adminReports.clear()
        isLoadingAdminReports = false
        adminReportsError = null
        val resetCommunities = resetUserScopedCommunities(communities.toList())
        communities.clear()
        communities.addAll(resetCommunities)
        val resetWorkshops = resetUserScopedWorkshops(workshops.toList(), SeedData.defaultWorkshops)
        workshops.clear()
        workshops.addAll(resetWorkshops)
        workshopAttendees.clear()
        workshopAttendeesWorkshopId = null
        isLoadingWorkshopAttendees = false
        workshopAttendeesError = null
        if (catalogSource == CatalogSource.REMOTE) {
            catalogSource = if (mentors.isNotEmpty() || courses.isNotEmpty() || communities.isNotEmpty()) {
                CatalogSource.CACHED
            } else {
                CatalogSource.EMPTY
            }
        }
        backendRoles = emptySet()
        backendIsAdmin = false
        adminSelectedTab = 0
        rateSheetClass = null
        if (resetRememberedEmail) {
            applyRememberedEmailPolicyOnSessionEnd(forceClear = forceClearRememberedEmail)
        }
        updateAppBadgeCount(0)
    }

    private fun handleInvalidatedSession(
        prevUid: String?,
        destinationRoute: AppRoute,
        showExpiredNotice: Boolean
    ) {
        clearUserSessionData(resetRememberedEmail = true, forceClearRememberedEmail = false)
        supabase.clearAuthCache(clearLocalPreferences = true)
        prevUid?.let { AppStorage.putString("cached_username_$it", "") }
        unauthenticatedSplashRoute = destinationRoute
        backendStatus = BackendStatus.DISCONNECTED
        if (showExpiredNotice) {
            lastBackendError = "Your session expired. Please sign in again."
        }
        val activeRoute = currentRoute
        if (activeRoute != AppRoute.Splash &&
            activeRoute != AppRoute.Onboarding &&
            activeRoute != AppRoute.Login &&
            activeRoute != AppRoute.CreateAccount
        ) {
            pendingExpiredSessionNotice = false
            replaceRoot(AppRoute.Login)
            if (showExpiredNotice) {
                showToast("Session expired. Please sign in again.")
            }
        } else if (activeRoute == AppRoute.Splash && showExpiredNotice) {
            unauthenticatedSplashRoute = AppRoute.Login
            pendingExpiredSessionNotice = true
        }
    }

    private fun restoreSupabaseSession() {
        backendScope.launch {
            backendStatus = BackendStatus.CONNECTING
            lastBackendError = null
            val hadPersistedState = supabase.hasPersistedSession() || supabase.hasStaleAuthFlag()
            val prevUid = currentUserId
                ?: supabase.persistedUserId()
                ?: AppStorage.getString("cached_uid", "").ifBlank { null }
            val verification = runCatching { supabase.verifySession() }
                .getOrDefault(SessionVerificationResult.RefreshFailed)
            val decision = resolveSessionRestoreDecision(
                result = verification,
                hadPriorPersistedState = hadPersistedState
            )
            if (decision.isAuthenticated && decision.userId != null) {
                val uid = decision.userId
                currentUserId = uid
                isLoggedIn = true
                unauthenticatedSplashRoute = AppRoute.Onboarding
                pendingExpiredSessionNotice = false
                AppStorage.putBoolean("logged_in", true)
                AppStorage.putString("cached_uid", uid)
                supabase.loadCachedProfile(uid)?.let { applyCachedProfile(it) }
                initWeeklyRolloutState(uid)
                hydrateUsernameFromLocalAndAuth(uid)
                syncFromSupabase(uid, quietOnFailure = true)
            } else {
                handleInvalidatedSession(
                    prevUid = prevUid,
                    destinationRoute = decision.destinationRoute,
                    showExpiredNotice = decision.showExpiredNotice
                )
                initWeeklyRolloutState(null)
                syncFromSupabase(null, quietOnFailure = true)
            }
            isSessionRestorePending = false
            maybeAdvanceFromSplash()
        }
    }

    private fun hydrateUsernameFromLocalAndAuth(uid: String) {
        val authHandle = normalizeUsername(supabase.currentAuthMetadataUsername())
        val cachedHandle = normalizeUsername(AppStorage.getString("cached_username_$uid", ""))
        val pendingHandle = normalizeUsername(AppStorage.getString("pending_signup_username", ""))
        val resolved = listOf(userProfile.username, authHandle, cachedHandle, pendingHandle)
            .map { normalizeUsername(it) }
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
        if (resolved.isNotBlank() && userProfile.username != resolved) {
            userProfile = userProfile.copy(username = resolved)
            AppStorage.putString("cached_username_$uid", resolved)
        }
    }

    fun retryBackendSync() {
        backendStatus = BackendStatus.CONNECTING
        lastBackendError = null
        restoreSupabaseSession()
    }

    fun refreshAccountSync() {
        backendStatus = BackendStatus.CONNECTING
        lastBackendError = null
        restoreSupabaseSession()
        showToast("Syncing your SkillCircle account...")
    }

    private fun syncFromSupabase(userId: String?, quietOnFailure: Boolean = false) {
        val startedAtProfileSeq = profileMutationSeq
        val syncSeq = ++snapshotSyncSeq
        backendScope.launch {
            val res = supabase.fetchRemoteSnapshot(userId)
            res.onSuccess { snapshot ->
                if (syncSeq != snapshotSyncSeq || userId != currentUserId) return@onSuccess
                applySnapshot(
                    snapshot = snapshot,
                    hasAuthenticatedUser = userId != null,
                    skipProfileUpdate = inFlightProfileSyncCount > 0 && profileMutationSeq != startedAtProfileSeq
                )
                checkWeeklyRolloutRefill(userId)
                lastBackendError = null
                backendStatus = if (userId != null) BackendStatus.CONNECTED else BackendStatus.DISCONNECTED
                if (userId != null) {
                    finalizeTimedOutCompletionsAndSync(userId)
                    startRealtimeSync(userId)
                    refreshSecondaryFeatures(userId)
                }
            }.onFailure { err ->
                if (syncSeq != snapshotSyncSeq || userId != currentUserId) return@onFailure
                if (userId != null && currentUserId == userId && supabase.isAuthRejectionError(err)) {
                    val recheck = runCatching { supabase.verifySession() }
                        .getOrDefault(SessionVerificationResult.ExpiredOrRevoked)
                    if (recheck !is SessionVerificationResult.Active) {
                        handleInvalidatedSession(
                            prevUid = userId,
                            destinationRoute = AppRoute.Login,
                            showExpiredNotice = true
                        )
                        applyOfflineCatalogFallback(clearDirectoryUsers = true)
                        return@onFailure
                    }
                }
                applyOfflineCatalogFallback(clearDirectoryUsers = userId == null)
                val fallbackNotice = offlineCatalogMessage.ifBlank { friendlyBackendError(err) }
                if (quietOnFailure) {
                    lastBackendError = fallbackNotice
                    backendStatus = BackendStatus.ERROR
                } else {
                    reportBackendError("Account sync", err)
                    lastBackendError = fallbackNotice
                }
            }
        }
    }

    private fun startRealtimeSync(uid: String) {
        if (activeRealtimeUid == uid && realtimeJob?.isActive == true) {
            return
        }
        activeRealtimeUid = uid
        hasNotificationPermission = hasSystemNotificationPermission()
        if (notificationsEnabled && hasNotificationPermission) {
            refreshPushToken()
            syncCurrentPushToken(uid)
        }
        realtimeJob?.cancel()
        realtimeJob = backendScope.launch {
            supabase.subscribeToChat(
                onMessageChange = { action ->
                    val row = supabase.decodeMessageAction(action)
                    if (row != null) {
                        handleRealtimeMessageRow(uid, row)
                        if (row.scheduleInviteState == ScheduleInviteState.ACCEPTED.name) {
                            refreshScheduledClasses(uid)
                        }
                    } else {
                        refreshChatMessages(uid, notifyNewMessages = hasHydratedInitialChat)
                    }
                },
                onThreadChange = { action ->
                    val row = supabase.decodeThreadAction(action)
                    if (row != null && (row.userId == uid || row.peerId == uid)) {
                        handleRealtimeThreadRow(uid, row)
                    }
                },
                onSwapChange = { action ->
                    handleRealtimeSwapAction(uid, action)
                },
                onScheduledClassChange = { action ->
                    val row = supabase.decodeScheduledClassAction(action)
                    if (row == null || row.userId == uid || row.partnerId == uid) {
                        refreshScheduledClasses(uid)
                    }
                },
                onNotificationChange = { action ->
                    val row = supabase.decodeNotificationAction(action)
                    if (row == null || row.recipientId == uid) {
                        refreshNotifications(uid)
                    }
                },
                onSubscribed = {
                    refreshChatMessages(uid, notifyNewMessages = hasHydratedInitialChat)
                    refreshSwaps(uid, notifyChanges = hasHydratedInitialSwaps)
                    refreshScheduledClasses(uid)
                    refreshNotifications(uid)
                }
            )
        }
        chatFallbackPollJob?.cancel()
        chatFallbackPollJob = backendScope.launch {
            while (currentUserId == uid && isLoggedIn) {
                delay(15_000L)
                if (currentUserId == uid && isLoggedIn) {
                    refreshChatMessages(uid, notifyNewMessages = hasHydratedInitialChat)
                    refreshSwaps(uid, notifyChanges = hasHydratedInitialSwaps)
                    refreshScheduledClasses(uid)
                    refreshNotifications(uid)
                }
            }
        }
    }

    private fun expireLocalSwapsAndSync(uid: String) {
        val nowMs = currentEpochMillis()
        var changedLocally = false
        for (i in swaps.indices) {
            val entry = swaps[i]
            val effectiveStatus = resolveEffectiveSwapStatus(entry.status, entry.expiresAt, nowMs)
            if (effectiveStatus != entry.status) {
                swaps[i] = entry.copy(status = effectiveStatus)
                knownSwapStatuses[entry.id] = effectiveStatus
                changedLocally = true
            }
        }
        if (changedLocally) {
            if (pendingReceivedSwapsCount == 0) {
                cancelSystemNotificationForSwaps()
            }
            syncBadgeCount()
        }
        backendScope.launch {
            val expiredCount = supabase.expireStaleSwapRequests()
            if (expiredCount > 0 && currentUserId == uid) {
                refreshSwaps(uid, notifyChanges = hasHydratedInitialSwaps)
            }
        }
    }

    private fun refreshSwaps(uid: String, notifyChanges: Boolean) {
        backendScope.launch {
            runCatching { supabase.fetchSwapRequests(uid) }
                .onSuccess { rows ->
                    if (currentUserId == uid) {
                        applySwapRows(uid, rows, notifyChanges = notifyChanges)
                    }
                }
        }
    }

    private fun mapSwapRow(uid: String, row: SwapRequestRow): SwapEntry {
        val senderId = row.effectiveSenderId
        val isSentByMe = resolveSwapIsSentByMe(uid, senderId, row.recipientId, row.isSentByMe)
        val partnerId = resolveSwapPartnerId(uid, senderId, row.recipientId, row.mentorId)
        val rawStatus = runCatching { SwapStatus.valueOf(row.status) }.getOrDefault(SwapStatus.PENDING)
        val status = resolveEffectiveSwapStatus(rawStatus, row.expiresAt, currentEpochMillis())
        val resolvedNote = row.note.ifBlank {
            formatSwapNote(row.teachSkill, row.learnSkill, row.proposedTime, row.mode, row.message)
        }
        return SwapEntry(
            id = row.id,
            mentorId = partnerId,
            isSentByMe = isSentByMe,
            status = status,
            note = resolvedNote,
            senderId = senderId,
            recipientId = row.recipientId,
            senderName = row.senderName,
            recipientName = row.recipientName,
            teachSkill = row.teachSkill,
            learnSkill = row.learnSkill,
            proposedTime = row.proposedTime,
            mode = row.mode,
            message = row.message,
            proposedStartAt = row.proposedStartAt,
            expiresAt = row.expiresAt,
            counterProposedTime = row.counterProposedTime,
            counterProposedStartAt = row.counterProposedStartAt,
            counterMessage = row.counterMessage,
            counterProposedBy = row.counterProposedBy,
            createdAt = row.createdAt,
            updatedAt = row.updatedAt
        )
    }

    private fun handleRealtimeSwapAction(uid: String, action: PostgresAction) {
        when (action) {
            is PostgresAction.Delete -> {
                val deletedId = supabase.decodeDeletedSwapId(action)
                if (!deletedId.isNullOrBlank()) {
                    val existing = swaps.firstOrNull { it.id == deletedId }
                    swaps.removeAll { it.id == deletedId }
                    knownSwapIds.remove(deletedId)
                    knownSwapStatuses.remove(deletedId)
                    if (existing != null && pendingReceivedSwapsCount == 0) {
                        cancelSystemNotificationForSwaps()
                    }
                    syncBadgeCount()
                } else {
                    refreshSwaps(uid, notifyChanges = hasHydratedInitialSwaps)
                }
            }
            else -> {
                val row = supabase.decodeSwapAction(action)
                if (row != null) {
                    handleRealtimeSwapRow(uid, row)
                } else {
                    refreshSwaps(uid, notifyChanges = hasHydratedInitialSwaps)
                }
            }
        }
    }

    private fun handleRealtimeSwapRow(uid: String, row: SwapRequestRow) {
        val senderId = row.effectiveSenderId
        val isRelevant = senderId == uid ||
            row.userId == uid ||
            row.recipientId == uid ||
            (row.recipientId.isNullOrBlank() && row.mentorId == uid)
        if (!isRelevant) return

        val mapped = mapSwapRow(uid, row)
        val isBrandNew = knownSwapIds.add(mapped.id)
        val previousStatus = knownSwapStatuses.put(mapped.id, mapped.status)
        val existingIdx = swaps.indexOfFirst { it.id == mapped.id }
        if (existingIdx >= 0) {
            swaps.removeAt(existingIdx)
        }
        swaps.add(0, mapped)

        if (shouldNotifyIncomingSwap(uid, senderId, row.recipientId, mapped.status, isBrandNew)) {
            notifyIncomingSwap(uid, row, mapped)
        } else if (shouldNotifySwapStatusUpdate(uid, senderId, row.recipientId, previousStatus, mapped.status)) {
            notifySwapStatusChanged(uid, row, mapped)
            if (mapped.status == SwapStatus.ACCEPTED) {
                refreshChatMessages(uid, notifyNewMessages = hasHydratedInitialChat)
            }
        }
        if (pendingReceivedSwapsCount == 0) {
            cancelSystemNotificationForSwaps()
        }
        syncBadgeCount()
    }

    private fun applySwapRows(uid: String, rows: List<SwapRequestRow>, notifyChanges: Boolean) {
        val newlyIncoming = mutableListOf<Pair<SwapRequestRow, SwapEntry>>()
        val statusChanged = mutableListOf<Pair<SwapRequestRow, SwapEntry>>()
        val mapped = rows
            .filter { row ->
                row.effectiveSenderId == uid ||
                    row.userId == uid ||
                    row.recipientId == uid ||
                    (row.recipientId.isNullOrBlank() && row.mentorId == uid)
            }
            .map { row ->
                val senderId = row.effectiveSenderId
                val entry = mapSwapRow(uid, row)
                val isBrandNew = knownSwapIds.add(entry.id)
                val previousStatus = knownSwapStatuses.put(entry.id, entry.status)
                if (notifyChanges && hasHydratedInitialSwaps) {
                    if (shouldNotifyIncomingSwap(uid, senderId, row.recipientId, entry.status, isBrandNew)) {
                        newlyIncoming.add(row to entry)
                    } else if (shouldNotifySwapStatusUpdate(uid, senderId, row.recipientId, previousStatus, entry.status)) {
                        statusChanged.add(row to entry)
                    }
                }
                entry
            }

        swaps.clear()
        swaps.addAll(mapped.distinctBy { it.id })
        hasHydratedInitialSwaps = true

        newlyIncoming.forEach { (row, entry) ->
            notifyIncomingSwap(uid, row, entry)
        }
        statusChanged.forEach { (row, entry) ->
            notifySwapStatusChanged(uid, row, entry)
        }
        if (pendingReceivedSwapsCount == 0) {
            cancelSystemNotificationForSwaps()
        }
        syncBadgeCount()

        pendingOpenSwapTab?.let { pendingTab ->
            pendingOpenSwapTab = null
            markSwapNotificationsRead()
            openNotificationRoute(AppRoute.Swap(pendingTab))
        }
    }

    private fun notifyIncomingSwap(uid: String, row: SwapRequestRow, entry: SwapEntry) {
        if (isUserBlocked(entry.mentorId)) return
        val partnerName = resolveSwapPartnerName(
            currentUserId = uid,
            swapUserId = row.effectiveSenderId,
            swapRecipientId = row.recipientId,
            senderName = row.senderName,
            recipientName = row.recipientName,
            resolvedMentorName = getMentor(entry.mentorId)?.name
        )
        val summary = parseSwapSummary(entry.note)
        val viewingReceived = isAppInForeground() && currentRoute == AppRoute.Swap(SwapTab.RECEIVED)
        refreshNotifications(uid)
        if (notificationsEnabled && !viewingReceived) {
            showSystemNotification(
                id = entry.id,
                title = "New swap request",
                body = "$partnerName: $summary",
                threadId = null,
                swapTab = SwapTab.RECEIVED.name
            )
        }
    }

    private fun notifySwapStatusChanged(uid: String, row: SwapRequestRow, entry: SwapEntry) {
        if (isUserBlocked(entry.mentorId)) return
        val partnerName = resolveSwapPartnerName(
            currentUserId = uid,
            swapUserId = row.effectiveSenderId,
            swapRecipientId = row.recipientId,
            senderName = row.senderName,
            recipientName = row.recipientName,
            resolvedMentorName = getMentor(entry.mentorId)?.name
        )
        val title = when (entry.status) {
            SwapStatus.ACCEPTED -> "$partnerName accepted your swap"
            SwapStatus.DECLINED -> "$partnerName declined your swap"
            SwapStatus.COUNTER_PROPOSED -> "$partnerName proposed a new time"
            SwapStatus.EXPIRED -> "Swap request expired"
            else -> "$partnerName updated your swap"
        }
        val body = if (entry.status == SwapStatus.COUNTER_PROPOSED && !entry.counterProposedTime.isNullOrBlank()) {
            entry.counterProposedTime
        } else {
            parseSwapSummary(entry.note)
        }
        val targetTab = if (entry.isSentByMe) SwapTab.SEND else SwapTab.RECEIVED
        val viewingTarget = isAppInForeground() && currentRoute == AppRoute.Swap(targetTab)
        refreshNotifications(uid)
        if (notificationsEnabled && !viewingTarget) {
            showSystemNotification(
                id = "${entry.id}_${entry.status.name}",
                title = title,
                body = body,
                threadId = null,
                swapTab = targetTab.name
            )
        }
    }

    private fun refreshChatMessages(uid: String, notifyNewMessages: Boolean) {
        backendScope.launch {
            supabase.fetchChatSnapshot(uid).onSuccess { (threadRows, messageRows) ->
                if (currentUserId == uid) {
                    applyChatRows(uid, threadRows, messageRows, notifyNewMessages = notifyNewMessages)
                }
            }
        }
    }

    private fun handleRealtimeThreadRow(uid: String, row: ChatThreadRow) {
        if (!isChatThreadParticipant(uid, row.userId, row.peerId)) return
        val partnerId = resolveThreadPartnerId(uid, row.userId, row.peerId, row.mentorId)
        val partnerMentor = partnerId?.let { getMentor(it) }
        val displayTitle = resolveThreadDisplayTitle(
            currentUserId = uid,
            threadUserId = row.userId,
            threadPeerId = row.peerId,
            creatorName = row.creatorName,
            peerName = row.peerName,
            fallbackTitle = row.title,
            resolvedPartnerName = partnerMentor?.name
        )
        val effectiveUnread = resolveThreadUnreadForUser(
            currentUserId = uid,
            threadUserId = row.userId,
            threadPeerId = row.peerId,
            hasUnread = row.hasUnread,
            userUnread = row.userUnread,
            peerUnread = row.peerUnread
        )
        val existingIdx = threads.indexOfFirst { it.id == row.id }
        val viewingThisThread = isAppInForeground() && currentRoute == AppRoute.ChatThread(row.id)
        if (existingIdx >= 0) {
            val existing = threads[existingIdx]
            threads[existingIdx] = existing.copy(
                mentorId = partnerId ?: existing.mentorId,
                title = displayTitle.ifBlank { existing.title },
                subtitlePreview = row.subtitlePreview.ifBlank { existing.subtitlePreview },
                timeLabel = row.timeLabel.ifBlank { existing.timeLabel },
                isOnline = row.isOnline,
                hasUnread = if (viewingThisThread) false else effectiveUnread,
                creatorId = row.userId,
                peerId = row.peerId,
                creatorName = row.creatorName.ifBlank { existing.creatorName },
                peerName = row.peerName.ifBlank { existing.peerName },
                updatedAt = row.updatedAt ?: existing.updatedAt
            )
            syncBadgeCount()
        } else {
            refreshChatMessages(uid, notifyNewMessages = hasHydratedInitialChat)
        }
    }

    private fun mapChatMessageRow(uid: String, row: ChatMessageRow): ChatMessage {
        val senderIsMe = resolveMessageSenderIsMe(
            currentUserId = uid,
            messageSenderId = row.senderId,
            messageUserId = row.userId,
            legacySenderIsMe = row.senderIsMe,
            isWelcomeBanner = row.isWelcomeBanner
        )
        val proposal = if (
            !row.scheduleMonthName.isNullOrBlank() &&
            row.scheduleDayOfMonth != null &&
            row.scheduleYear != null &&
            !row.scheduleTimingLabel.isNullOrBlank()
        ) {
            ScheduleProposal(
                monthName = row.scheduleMonthName,
                dayOfMonth = row.scheduleDayOfMonth,
                year = row.scheduleYear,
                timingLabel = row.scheduleTimingLabel,
                totalDays = row.scheduleTotalDays ?: 1,
                gapDays = row.scheduleGapDays ?: 0,
                note = row.scheduleNote.orEmpty(),
                topic = row.scheduleTopic.orEmpty().ifBlank { "SkillCircle 1-on-1 Session" }
            )
        } else {
            null
        }
        return ChatMessage(
            id = row.id,
            senderIsMe = senderIsMe,
            text = row.body,
            timestamp = row.timestampLabel,
            isWelcomeBanner = row.isWelcomeBanner,
            scheduleInviteState = row.scheduleInviteState?.let {
                runCatching { ScheduleInviteState.valueOf(it) }.getOrNull()
            },
            scheduleInviteAcceptedBy = row.scheduleInviteAcceptedBy,
            scheduleInviteAcceptedAt = row.scheduleInviteAcceptedAt,
            scheduledClassId = row.scheduledClassId,
            scheduleProposal = proposal,
            senderId = row.senderId,
            recipientId = row.recipientId,
            senderName = row.senderName,
            createdAt = row.createdAt
        )
    }

    private fun handleRealtimeMessageRow(uid: String, row: ChatMessageRow) {
        val existingIdx = threads.indexOfFirst { it.id == row.threadId }
        if (existingIdx < 0) {
            // New conversation created by another user — fetch threads & messages so it appears immediately
            refreshChatMessages(uid, notifyNewMessages = hasHydratedInitialChat)
            return
        }
        val thread = threads[existingIdx]
        val threadCreatorId = thread.creatorId ?: uid
        if (!isChatThreadParticipant(uid, threadCreatorId, thread.peerId)) return
        val mapped = mapChatMessageRow(uid, row)
        val senderIsMe = mapped.senderIsMe
        val isBrandNew = knownMessageIds.add(mapped.id)
        val msgIdx = thread.messages.indexOfFirst { it.id == mapped.id }
        val nextMessages = if (msgIdx >= 0) {
            thread.messages.toMutableList().apply { set(msgIdx, mapped) }
        } else {
            (thread.messages + mapped).sortedWith(
                compareBy<ChatMessage> { it.createdAt.orEmpty().ifBlank { "9999" } }
                    .thenBy { it.id }
            )
        }
        val viewingThisThread = isAppInForeground() && currentRoute == AppRoute.ChatThread(thread.id)
        val partnerIdForBlock = resolveThreadPartnerId(
            currentUserId = uid,
            threadUserId = threadCreatorId,
            threadPeerId = thread.peerId,
            threadMentorId = thread.mentorId
        )
        val isBlockedPartner = isPartnerBlocked(partnerIdForBlock, blockedUserIds.toSet()) ||
            isPartnerBlocked(thread.mentorId, blockedUserIds.toSet())
        val shouldMarkUnread = !isBlockedPartner && isBrandNew && !senderIsMe && !mapped.isWelcomeBanner && !viewingThisThread
        val updatedThread = thread.copy(
            messages = nextMessages,
            subtitlePreview = if (!mapped.isWelcomeBanner) mapped.text else thread.subtitlePreview,
            timeLabel = mapped.timestamp.ifBlank { thread.timeLabel },
            hasUnread = when {
                isBlockedPartner -> false
                viewingThisThread -> false
                shouldMarkUnread -> true
                else -> thread.hasUnread
            }
        )
        threads.removeAt(existingIdx)
        threads.add(0, updatedThread)

        if (!isBlockedPartner && isBrandNew && !senderIsMe && !mapped.isWelcomeBanner) {
            val senderLabel = mapped.senderName.ifBlank { updatedThread.title }.ifBlank { "SkillCircle" }
            notifyIncomingMessage(
                threadId = updatedThread.id,
                senderName = senderLabel,
                body = mapped.text,
                timestampLabel = mapped.timestamp,
                messageId = mapped.id
            )
        } else if (viewingThisThread && thread.hasUnread) {
            markThreadRead(updatedThread.id)
        }
        syncBadgeCount()
    }

    private fun notifyIncomingMessage(
        threadId: String,
        senderName: String,
        body: String,
        timestampLabel: String,
        messageId: String
    ) {
        val viewingThisThread = isAppInForeground() && currentRoute == AppRoute.ChatThread(threadId)
        if (viewingThisThread) {
            markThreadRead(threadId)
            return
        }
        currentUserId?.let { refreshNotifications(it) }
        if (notificationsEnabled) {
            showSystemNotification(
                id = messageId,
                title = senderName,
                body = body,
                threadId = threadId
            )
        }
    }

    private fun applyChatRows(
        uid: String,
        threadRows: List<ChatThreadRow>,
        messageRows: List<ChatMessageRow>,
        notifyNewMessages: Boolean
    ) {
        val previousThreadsById = threads.associateBy { it.id }
        val participantThreads = threadRows.filter { isChatThreadParticipant(uid, it.userId, it.peerId) }
        val grouped = messageRows.groupBy { it.threadId }
        val newlyIncoming = mutableListOf<Triple<ChatThread, ChatMessage, String>>()
        val mappedThreads = participantThreads.map { t ->
            val partnerId = resolveThreadPartnerId(uid, t.userId, t.peerId, t.mentorId)
            val partnerMentor = partnerId?.let { getMentor(it) }
            val displayTitle = resolveThreadDisplayTitle(
                currentUserId = uid,
                threadUserId = t.userId,
                threadPeerId = t.peerId,
                creatorName = t.creatorName,
                peerName = t.peerName,
                fallbackTitle = t.title,
                resolvedPartnerName = partnerMentor?.name
            )
            val remoteMsgs = grouped[t.id].orEmpty()
                .sortedWith(
                    compareBy<ChatMessageRow> { it.createdAt.orEmpty().ifBlank { "9999" } }
                        .thenBy { it.id }
                )
                .map { m -> mapChatMessageRow(uid, m) }
            val remoteIds = remoteMsgs.mapTo(mutableSetOf()) { it.id }
            val optimisticMsgs = previousThreadsById[t.id]?.messages
                .orEmpty()
                .filter { it.id in inFlightMessageIds && it.id !in remoteIds }
            val msgs = if (optimisticMsgs.isEmpty()) remoteMsgs else remoteMsgs + optimisticMsgs
            val effectiveUnread = resolveThreadUnreadForUser(
                currentUserId = uid,
                threadUserId = t.userId,
                threadPeerId = t.peerId,
                hasUnread = t.hasUnread,
                userUnread = t.userUnread,
                peerUnread = t.peerUnread
            )
            val viewingThisThread = isAppInForeground() && currentRoute == AppRoute.ChatThread(t.id)
            val chatThread = ChatThread(
                id = t.id,
                mentorId = partnerId,
                title = displayTitle,
                subtitlePreview = if (optimisticMsgs.isNotEmpty()) previousThreadsById[t.id]?.subtitlePreview ?: t.subtitlePreview else t.subtitlePreview,
                timeLabel = if (optimisticMsgs.isNotEmpty()) previousThreadsById[t.id]?.timeLabel ?: t.timeLabel else t.timeLabel,
                avatar = partnerMentor?.avatar ?: drawableForKey(t.avatarKey),
                isOnline = t.isOnline,
                hasUnread = if (viewingThisThread) false else effectiveUnread,
                messages = msgs,
                creatorId = t.userId,
                peerId = t.peerId,
                creatorName = t.creatorName,
                peerName = t.peerName,
                updatedAt = t.updatedAt
            )
            remoteMsgs.forEach { msg ->
                val isNew = knownMessageIds.add(msg.id)
                val isBlockedPartner = isPartnerBlocked(partnerId, blockedUserIds.toSet())
                if (!isBlockedPartner && notifyNewMessages && hasHydratedInitialChat && isNew && !msg.senderIsMe && !msg.isWelcomeBanner) {
                    val senderLabel = msg.senderName.ifBlank { displayTitle }.ifBlank { "SkillCircle" }
                    newlyIncoming.add(Triple(chatThread, msg, senderLabel))
                }
            }
            chatThread
        }.toMutableList()

        // Preserve newly created local threads whose backend insert is still in flight
        val mappedThreadIds = mappedThreads.mapTo(mutableSetOf()) { it.id }
        previousThreadsById.values.forEach { prev ->
            if (prev.id !in mappedThreadIds && prev.id in pendingThreadCreations) {
                mappedThreads.add(0, prev)
            }
        }

        threads.clear()
        threads.addAll(mappedThreads.distinctBy { it.id })
        hasHydratedInitialChat = true
        val validThreadIds = threads.mapTo(mutableSetOf()) { it.id }
        selectedRecipientThreadIds.removeAll { it !in validThreadIds }

        newlyIncoming.forEach { (thread, msg, senderLabel) ->
            notifyIncomingMessage(
                threadId = thread.id,
                senderName = senderLabel,
                body = msg.text,
                timestampLabel = msg.timestamp,
                messageId = msg.id
            )
        }
        syncBadgeCount()

        pendingOpenThreadId?.let { pendingId ->
            if (threads.any { it.id == pendingId }) {
                pendingOpenThreadId = null
                markThreadRead(pendingId)
                openNotificationRoute(AppRoute.ChatThread(pendingId))
            }
        }
    }

    private fun applyCachedProfile(remoteProfile: ProfileRow) {
        val resolvedHandle = normalizeUsername(remoteProfile.username)
            .ifBlank { normalizeUsername(userProfile.username) }
        userProfile = userProfile.copy(
            firstName = remoteProfile.firstName,
            lastName = remoteProfile.lastName,
            username = resolvedHandle,
            phone = remoteProfile.phone,
            email = remoteProfile.email,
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
        remoteAvatarUrl = remoteProfile.avatarUrl
        remoteSecondaryAvatarUrl = remoteProfile.secondaryAvatarUrl
        swapsCount = remoteProfile.swapsCount
        likesCount = remoteProfile.likesCount
        profileRating = remoteProfile.rating
        selectedLanguage = remoteProfile.language
        preferredSwapMode = remoteProfile.preferredSwapMode.ifBlank { "Both" }
        contactVisibility = ContactVisibility.fromWire(remoteProfile.contactVisibility)
        freeDays.clear()
        freeDays.addAll(remoteProfile.freeDays.filter { it in 0..6 }.distinct())
        if (myAvailabilitySlots.isEmpty() && freeDays.isNotEmpty()) {
            myAvailabilitySlots.addAll(
                buildAvailabilitySlots(
                    freeDays = freeDays.toList(),
                    mode = preferredSwapMode,
                    defaultStartHour = defaultAvailabilityStartHour,
                    defaultEndHour = defaultAvailabilityEndHour
                )
            )
            availabilityRevision += 1
        }
    }

    private fun mapMentorRow(m: MentorRow): Mentor = Mentor(
        id = m.id,
        name = m.name,
        role = m.role,
        rating = m.rating,
        experienceYears = m.experienceYears,
        likesLabel = m.likesLabel,
        swapsLabel = m.swapsLabel,
        reviewsCount = m.reviewsCount,
        avatar = drawableForKey(m.avatarKey),
        phone = "",
        email = "",
        linkedInUrl = m.linkedinUrl,
        description = sanitizePublicCopy(m.description),
        achievements = m.achievements.map { sanitizePublicCopy(it) },
        categoryTags = m.categoryTags.map { tag ->
            when (tag) {
                "Kotlin", "Android", "iOS" -> "Mobile"
                else -> sanitizePublicCopy(tag)
            }
        }.distinct(),
        username = m.username.ifBlank { m.id },
        language = "",
        preferredMode = "",
        freeDays = emptyList()
    )

    private fun mapCourseRow(c: CourseRow): Course = Course(
        id = c.id,
        title = sanitizePublicCopy(c.title),
        instructor = c.instructor,
        studentsLabel = c.studentsLabel,
        durationLabel = c.durationLabel,
        thumbnail = contentDrawableForKey(c.thumbnailKey, fallback = Res.drawable.course_ux_designer),
        category = c.category,
        summary = sanitizePublicCopy(c.summary),
        lessons = c.lessons.map { sanitizePublicCopy(it) },
        isPublished = c.isPublished,
        enrolledCount = courseEnrollmentCounts[c.id] ?: 0,
        thumbnailKey = c.thumbnailKey.ifBlank { "course_ux_designer" }
    )

    private fun mapArticleRow(a: ArticleRow): ExploreArticle = ExploreArticle(
        id = a.id,
        title = sanitizePublicCopy(a.title),
        excerpt = sanitizePublicCopy(a.excerpt),
        fullBody = sanitizePublicCopy(a.fullBody),
        authorName = a.authorName?.takeIf { it.isNotBlank() },
        authorAvatar = null,
        coverImage = contentDrawableForKey(a.coverKey, fallback = Res.drawable.article_books),
        isFeatured = a.isFeatured,
        coverKey = a.coverKey,
        isPublished = a.isPublished
    )

    private fun contentDrawableForKey(key: String, fallback: DrawableResource): DrawableResource = when (key) {
        "course_ux_designer" -> Res.drawable.course_ux_designer
        "article_books" -> Res.drawable.article_books
        "article_internships" -> Res.drawable.article_internships
        else -> fallback
    }

    private fun mapCommunityRow(g: CommunityRow, joinedIds: Set<String>): CommunityGroup = CommunityGroup(
        id = g.id,
        name = g.name,
        category = g.category,
        description = sanitizePublicCopy(g.description),
        memberCountLabel = g.memberCountLabel,
        badgeCountLabel = g.badgeCountLabel,
        memberAvatars = listOf(
            Res.drawable.avatar_group_1,
            Res.drawable.avatar_group_2,
            Res.drawable.avatar_group_3
        ),
        joined = g.id in joinedIds,
        createdBy = g.createdBy
    )

    private fun hydrateCachedCatalogOnly() {
        val cached = supabase.loadCachedPublicCatalog() ?: return
        val cachedMentors = deduplicateCatalogItems(cached.mentors.map(::mapMentorRow)) { it.id }
        val cachedCourses = deduplicateCatalogItems(cached.courses.map(::mapCourseRow)) { it.id }
        val cachedArticles = deduplicateCatalogItems(cached.articles.map(::mapArticleRow)) { it.id }
        val cachedCommunities = deduplicateCatalogItems(
            cached.communities.map { mapCommunityRow(it, emptySet()) }
        ) { it.id }
        if (cachedMentors.isNotEmpty() || cachedCourses.isNotEmpty() || cachedCommunities.isNotEmpty() || cachedArticles.isNotEmpty()) {
            mentors.clear()
            mentors.addAll(cachedMentors)
            courses.clear()
            courses.addAll(cachedCourses)
            articles.clear()
            articles.addAll(cachedArticles)
            communities.clear()
            communities.addAll(cachedCommunities)
            catalogSource = CatalogSource.CACHED
        }
    }

    private fun applyOfflineCatalogFallback(clearDirectoryUsers: Boolean) {
        if (clearDirectoryUsers) {
            directoryUsers.clear()
        }
        val hasExistingCatalog = mentors.isNotEmpty() || courses.isNotEmpty() || communities.isNotEmpty()
        if (catalogSource == CatalogSource.REMOTE && hasExistingCatalog) {
            if (clearDirectoryUsers) {
                for (i in communities.indices) {
                    if (communities[i].joined) {
                        communities[i] = communities[i].copy(joined = false)
                    }
                }
            }
            catalogSource = CatalogSource.CACHED
            return
        }

        val cached = supabase.loadCachedPublicCatalog()
        val cachedMentors = deduplicateCatalogItems(
            cached?.mentors.orEmpty().map(::mapMentorRow)
        ) { it.id }
        val cachedCourses = deduplicateCatalogItems(
            cached?.courses.orEmpty().map(::mapCourseRow)
        ) { it.id }
        val cachedCommunities = deduplicateCatalogItems(
            cached?.communities.orEmpty().map { mapCommunityRow(it, emptySet()) }
        ) { it.id }

        val seedMentors = deduplicateCatalogItems(SeedData.mentors) { it.id }
        val seedCourses = deduplicateCatalogItems(SeedData.courses) { it.id }
        val seedCommunities = deduplicateCatalogItems(
            SeedData.communities.map { it.copy(joined = false) }
        ) { it.id }

        val resolved = resolveOfflineCatalogFallback(
            cachedMentors = cachedMentors,
            cachedCourses = cachedCourses,
            cachedCommunities = cachedCommunities,
            seedMentors = seedMentors,
            seedCourses = seedCourses,
            seedCommunities = seedCommunities
        )

        val cachedArticles = deduplicateCatalogItems(
            cached?.articles.orEmpty().map(::mapArticleRow)
        ) { it.id }
        val (resolvedArticles, _) = resolveOfflineArticlesFallback(
            cachedArticles = cachedArticles,
            seedArticles = deduplicateCatalogItems(SeedData.articles) { it.id }
        )

        mentors.clear()
        mentors.addAll(resolved.mentors)
        courses.clear()
        courses.addAll(resolved.courses)
        articles.clear()
        articles.addAll(resolvedArticles)
        communities.clear()
        communities.addAll(resolved.communities)
        catalogSource = resolved.source
    }

    private fun applySnapshot(
        snapshot: RemoteSnapshot,
        hasAuthenticatedUser: Boolean,
        skipProfileUpdate: Boolean = false
    ) {
        val mappedMentors = deduplicateCatalogItems(
            snapshot.mentors.map(::mapMentorRow)
        ) { it.id }
        mentors.clear()
        mentors.addAll(mappedMentors)

        val mentorIds = mappedMentors.mapTo(mutableSetOf()) { it.id }
        val authUid = if (hasAuthenticatedUser) (currentUserId ?: snapshot.profile?.id) else null
        directorySearchSeq += 1
        directorySearchJob?.cancel()
        directorySearchJob = null
        isSearchingDirectory = false
        directoryUsers.clear()
        directorySearchQuery = ""
        directoryPageOffset = snapshot.members.size
        hasMoreDirectoryResults = hasMoreSearchPages(snapshot.members.size, 25)
        isLoadingMoreDirectory = false
        if (snapshot.members.isNotEmpty()) {
            directoryUsers.addAll(
                deduplicateCatalogItems(
                    snapshot.members
                        .filter {
                            it.id !in mentorIds &&
                                (it.username.isNotBlank() || it.firstName.isNotBlank()) &&
                                shouldDisplayMemberInExplore(
                                    memberId = it.id,
                                    memberUsername = it.username,
                                    rawQuery = "",
                                    currentUserId = authUid
                                )
                        }
                        .map { memberRowToMentor(it) }
                ) { it.id }
            )
        }

        courseEnrollmentCounts.clear()
        courseEnrollmentCounts.putAll(snapshot.courseEnrollmentCounts)

        courses.clear()
        courses.addAll(
            deduplicateCatalogItems(snapshot.courses.map(::mapCourseRow)) { it.id }
        )

        articles.clear()
        articles.addAll(
            deduplicateCatalogItems(snapshot.articles.map(::mapArticleRow)) { it.id }
        )

        val joinedCommunityIds = if (hasAuthenticatedUser) snapshot.joinedCommunityIds else emptySet()
        communities.clear()
        communities.addAll(
            deduplicateCatalogItems(
                snapshot.communities.map { mapCommunityRow(it, joinedCommunityIds) }
            ) { it.id }
        )
        if (snapshot.skillTaxonomy.isNotEmpty()) {
            applyRemoteSkillTaxonomy(snapshot.skillTaxonomy)
        }
        catalogSource = CatalogSource.REMOTE

        if (!hasAuthenticatedUser) {
            backendRoles = emptySet()
            backendIsAdmin = false
            swaps.clear()
            threads.clear()
            scheduledClasses.clear()
            allScheduledClasses.clear()
            historyItems.clear()
            creditLedger.clear()
            hasSyncedCreditLedger = false
            bookmarkedMentorIds.clear()
            bookmarkedCourseIds.clear()
            selectedRecipientThreadIds.clear()
            notifications.clear()
            hasSyncedNotifications = false
            serverUnreadNotificationsCount = null
            isLoadingNotifications = false
            notificationsError = null
            notificationsMutationSeq = 0L
            blockedUserIds.clear()
            blockedUsers.clear()
            reviewsByUserId.clear()
            availabilityByUserId.clear()
            bookedSlotsByUserId.clear()
            communityPostsById.clear()
            communityCommentsByPostId.clear()
            communityMembersById.clear()
            communityPreviewsById.clear()
            postsRevision += 1
            communityMembersRevision += 1
            communityPreviewRevision += 1
            isLoadingCommunityDetail = false
            completedCourseLessons.clear()
            enrolledCourseIds.clear()
            courseProgressRevision += 1
            myUserSkills.clear()
            hasLoadedUserSkills = false
            hasLoadedProfileSnapshot = false
            userSkillsRevision += 1
            adminReports.clear()
            isLoadingAdminReports = false
            adminReportsError = null
            reportTargetMentor = null
            isSubmittingReport = false
            reportSubmissionError = null
            reportSubmittedTargetName = null
            reportSubmittedReason = null
            freeDays.clear()
            myAvailabilitySlots.clear()
            defaultAvailabilityStartHour = DEFAULT_AVAILABILITY_START_HOUR
            defaultAvailabilityEndHour = DEFAULT_AVAILABILITY_END_HOUR
            availabilityRevision += 1
            bookedSlotsRevision += 1
            preferredSwapMode = DEFAULT_PREFERRED_SWAP_MODE
            contactVisibility = ContactVisibility.ACCEPTED_SWAPS
            minExperienceFilter = 0
            minRatingFilter = 0f
            exploreFilter = ExploreFilterState()
            rateSheetClass = null
            if (snapshot.workshops.isNotEmpty()) {
                workshops.clear()
                workshops.addAll(
                    snapshot.workshops.map { w ->
                        WorkshopItem(
                            id = w.id,
                            title = w.title,
                            host = w.hostName,
                            dateTime = w.dateTimeLabel,
                            location = w.location,
                            filledSeats = w.filledSeats.coerceIn(0, w.totalSeats.coerceAtLeast(1)),
                            totalSeats = w.totalSeats.coerceAtLeast(1),
                            toneIndex = w.toneIndex,
                            joined = false,
                            waitlisted = false,
                            waitlistCount = w.waitlistCount.coerceAtLeast(0),
                            creditCost = w.creditCost.coerceAtLeast(0),
                            hostId = w.hostId,
                            communityId = w.communityId
                        )
                    }
                )
            } else {
                val resetWorkshops = resetUserScopedWorkshops(workshops.toList(), SeedData.defaultWorkshops)
                workshops.clear()
                workshops.addAll(resetWorkshops)
            }
            return
        }

        backendRoles = normalizeTrustedRoles(snapshot.userRoles)
        backendIsAdmin = snapshot.isBackendAdmin

        val remoteProfile = snapshot.profile
        if (remoteProfile != null && !skipProfileUpdate) {
            applyCachedProfile(remoteProfile)
            val uid = currentUserId ?: remoteProfile.id
            hydrateUsernameFromLocalAndAuth(uid)
            val effectiveUsername = normalizeUsername(userProfile.username)
            if (effectiveUsername.isNotBlank() && remoteProfile.username.isBlank()) {
                syncProfileToBackend(
                    previousProfile = userProfile.copy(username = ""),
                    usernameToCommit = effectiveUsername
                )
            } else {
                supabase.cacheProfile(remoteProfile.copy(username = effectiveUsername))
            }
        } else if (remoteProfile == null) {
            currentUserId?.let { hydrateUsernameFromLocalAndAuth(it) }
        }

        val availUid = currentUserId ?: remoteProfile?.id.orEmpty()
        val remoteSlots = snapshot.availability
            .map { r ->
                AvailabilitySlot(
                    dayOfWeek = r.dayOfWeek,
                    startHour = r.startHour,
                    endHour = r.endHour,
                    mode = normalizeAvailabilityMode(r.mode)
                )
            }
            .filter { it.isValid() }
            .distinctBy { it.dayOfWeek }
            .sortedBy { it.dayOfWeek }
        if (remoteSlots.isNotEmpty()) {
            myAvailabilitySlots.clear()
            myAvailabilitySlots.addAll(remoteSlots)
            defaultAvailabilityStartHour = remoteSlots.first().startHour
            defaultAvailabilityEndHour = remoteSlots.first().endHour
            freeDays.clear()
            freeDays.addAll(remoteSlots.map { it.dayOfWeek })
            val firstMode = remoteSlots.first().mode
            if (preferredSwapMode.isBlank() || preferredSwapMode == DEFAULT_PREFERRED_SWAP_MODE) {
                preferredSwapMode = firstMode
            }
        } else if (freeDays.isNotEmpty()) {
            myAvailabilitySlots.clear()
            myAvailabilitySlots.addAll(
                buildAvailabilitySlots(
                    freeDays = freeDays.toList(),
                    mode = preferredSwapMode,
                    defaultStartHour = defaultAvailabilityStartHour,
                    defaultEndHour = defaultAvailabilityEndHour
                )
            )
        } else {
            myAvailabilitySlots.clear()
        }
        if (availUid.isNotBlank()) {
            availabilityByUserId[availUid] = myAvailabilitySlots.toList()
        }
        availabilityRevision += 1

        if (snapshot.userSkillsLoaded) {
            myUserSkills.clear()
            myUserSkills.addAll(
                snapshot.userSkills.distinctBy { "${it.skillId.lowercase()}|${it.kind.lowercase()}" }
            )
            hasLoadedUserSkills = true
            userSkillsRevision += 1
        }

        completedCourseLessons.clear()
        enrolledCourseIds.clear()
        snapshot.courseProgressRows.forEach { row ->
            completedCourseLessons[row.courseId] = row.completedLessons.toSet()
            if (row.enrolled) {
                enrolledCourseIds.add(row.courseId)
            }
        }
        courseProgressRevision += 1

        applySwapRows(
            uid = currentUserId ?: remoteProfile?.id.orEmpty(),
            rows = snapshot.swaps,
            notifyChanges = hasHydratedInitialSwaps
        )

        applyChatRows(
            uid = currentUserId ?: remoteProfile?.id.orEmpty(),
            threadRows = snapshot.threads,
            messageRows = snapshot.messages,
            notifyNewMessages = hasHydratedInitialChat
        )

        creditLedger.clear()
        creditLedger.addAll(snapshot.creditLedger.distinctBy { it.id }.map(::mapCreditLedgerRow))
        hasSyncedCreditLedger = true

        applyScheduledClassRows(
            rows = snapshot.scheduledClasses,
            creditedClassIds = extractCreditedClassIds(creditLedger),
            confirmedClassIds = snapshot.confirmedClassIds,
            completionRows = snapshot.classCompletions
        )

        val nextMentorBookmarks = snapshot.bookmarks
            .filter { it.itemType == "mentor" && it.itemId.isNotBlank() }
            .map { it.itemId }
            .distinct()
        val nextCourseBookmarks = snapshot.bookmarks
            .filter { it.itemType == "course" && it.itemId.isNotBlank() }
            .map { it.itemId }
            .distinct()
        bookmarkedMentorIds.clear()
        bookmarkedMentorIds.addAll(nextMentorBookmarks)
        bookmarkedCourseIds.clear()
        bookmarkedCourseIds.addAll(nextCourseBookmarks)

        historyItems.clear()
        historyItems.addAll(
            snapshot.historyLogs
                .distinctBy { it.id }
                .map { h ->
                    HistoryItem(h.id, h.title, h.subtitle, h.dateLabel, h.statusLabel)
                }
        )

        val joinedWorkshops = snapshot.joinedWorkshopIds
        val waitlistedWorkshops = snapshot.waitlistedWorkshopIds
        if (snapshot.workshops.isNotEmpty()) {
            workshops.clear()
            workshops.addAll(
                snapshot.workshops.map { w ->
                    val isJoined = w.id in joinedWorkshops
                    WorkshopItem(
                        id = w.id,
                        title = w.title,
                        host = w.hostName,
                        dateTime = w.dateTimeLabel,
                        location = w.location,
                        filledSeats = w.filledSeats.coerceIn(0, w.totalSeats.coerceAtLeast(1)),
                        totalSeats = w.totalSeats.coerceAtLeast(1),
                        toneIndex = w.toneIndex,
                        joined = isJoined,
                        waitlisted = !isJoined && w.id in waitlistedWorkshops,
                        waitlistCount = w.waitlistCount.coerceAtLeast(0),
                        creditCost = w.creditCost.coerceAtLeast(0),
                        hostId = w.hostId,
                        communityId = w.communityId
                    )
                }
            )
        } else {
            for (i in workshops.indices) {
                val w = workshops[i]
                val shouldBeJoined = w.id in joinedWorkshops
                val shouldBeWaitlisted = !shouldBeJoined && w.id in waitlistedWorkshops
                if (w.joined != shouldBeJoined || w.waitlisted != shouldBeWaitlisted) {
                    workshops[i] = w.copy(joined = shouldBeJoined, waitlisted = shouldBeWaitlisted)
                }
            }
        }
        hasLoadedProfileSnapshot = true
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

    private fun currentProfileRow(uid: String): ProfileRow {
        val p = userProfile
        return ProfileRow(
            id = uid,
            username = normalizeUsername(p.username),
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
            swapsCount = swapsCount,
            likesCount = likesCount,
            rating = profileRating,
            language = selectedLanguage,
            preferredSwapMode = preferredSwapMode,
            freeDays = freeDays.toList(),
            contactVisibility = contactVisibility.wireValue
        )
    }

    private fun currentProfileUpdatePayload(uid: String): ProfileUpdatePayload {
        val p = userProfile
        return ProfileUpdatePayload(
            id = uid,
            username = normalizeUsername(p.username),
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
            language = selectedLanguage,
            preferredSwapMode = preferredSwapMode,
            freeDays = freeDays.toList(),
            contactVisibility = contactVisibility.wireValue
        )
    }

    private fun syncProfileToBackend(
        previousProfile: UserProfile = userProfile,
        previousLanguage: String = selectedLanguage,
        previousAvatarUrl: String = remoteAvatarUrl,
        previousSecondaryAvatarUrl: String = remoteSecondaryAvatarUrl,
        previousContactVisibility: ContactVisibility = contactVisibility,
        usernameToCommit: String? = null,
        seq: Long = ++profileMutationSeq,
        successMessage: String? = null,
        onSuccess: (() -> Unit)? = null,
        onFailure: ((Throwable) -> Unit)? = null
    ) {
        val uid = currentUserId ?: return
        val payload = currentProfileUpdatePayload(uid)
        inFlightProfileSyncCount += 1
        backendScope.launch {
            try {
                supabase.upsertProfile(payload)
                    .onSuccess {
                        if (currentUserId != uid) return@onSuccess
                        if (seq == profileMutationSeq) {
                            supabase.cacheProfile(currentProfileRow(uid))
                            backendStatus = BackendStatus.CONNECTED
                            lastBackendError = null
                        }
                        val handle = usernameToCommit?.let(::normalizeUsername).orEmpty()
                        if (handle.isNotBlank()) {
                            AppStorage.putString("cached_username_$uid", handle)
                            AppStorage.putString("pending_signup_username", "")
                            supabase.updateAuthUserMetadata(username = handle)
                        }
                        successMessage?.let { showToast(it) }
                        onSuccess?.invoke()
                    }
                    .onFailure { err ->
                        if (currentUserId != uid) return@onFailure
                        if (seq == profileMutationSeq) {
                            userProfile = previousProfile
                            selectedLanguage = previousLanguage
                            remoteAvatarUrl = previousAvatarUrl
                            remoteSecondaryAvatarUrl = previousSecondaryAvatarUrl
                            contactVisibility = previousContactVisibility
                        }
                        reportBackendError("Profile sync", err)
                        onFailure?.invoke(err)
                    }
            } finally {
                inFlightProfileSyncCount = (inFlightProfileSyncCount - 1).coerceAtLeast(0)
            }
        }
    }

    private fun refreshProfileStats(uid: String) {
        backendScope.launch {
            runCatching { supabase.fetchProfile(uid) }
                .onSuccess { remoteProfile ->
                    if (currentUserId == uid && remoteProfile != null) {
                        swapsCount = remoteProfile.swapsCount
                        likesCount = remoteProfile.likesCount
                        profileRating = remoteProfile.rating
                        supabase.cacheProfile(remoteProfile)
                    }
                }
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
        if (route == AppRoute.Admin && !isAdmin) {
            showToast("Admin access is restricted.")
            return
        }
        if (backStack.lastOrNull() != route) {
            navTransitionKind = NavTransitionKind.PUSH
            backStack.add(route)
        }
        if (route == AppRoute.Notifications) {
            currentUserId?.let { uid ->
                dispatchDueClassRemindersAndRefresh(uid)
                refreshNotifications(uid, showLoading = true)
            }
        }
    }

    fun replaceRoot(route: AppRoute) {
        isDrawerOpen = false
        navTransitionKind = NavTransitionKind.REPLACE
        backStack.clear()
        backStack.add(route)
    }

    val hasActiveModalOrDialog: Boolean
        get() = rateSheetClass != null ||
            selectedCourseModal != null ||
            selectedArticleModal != null ||
            reportTargetMentor != null ||
            showPasswordResetModal ||
            showDeleteAccountConfirm ||
            showLanguageDialog ||
            showSettingsDialog ||
            showHelpDialog ||
            showPolicyDialog

    val hasActiveOverlay: Boolean
        get() = hasActiveModalOrDialog || isDrawerOpen

    fun currentBackDismissalTarget(): BackDismissalTarget =
        resolveBackDismissalTarget(
            hasRateSheet = rateSheetClass != null,
            hasCourseModal = selectedCourseModal != null,
            hasArticleModal = selectedArticleModal != null,
            hasReportDialog = reportTargetMentor != null,
            hasPasswordResetModal = showPasswordResetModal,
            hasDeleteAccountDialog = showDeleteAccountConfirm,
            hasLanguageDialog = showLanguageDialog,
            hasSettingsDialog = showSettingsDialog,
            hasHelpDialog = showHelpDialog,
            hasPolicyDialog = showPolicyDialog,
            isDrawerOpen = isDrawerOpen,
            canNavigateBack = canNavigateBack
        )

    fun handleBackPress(): Boolean = when (currentBackDismissalTarget()) {
        BackDismissalTarget.RATE_SHEET -> {
            rateSheetClass = null
            true
        }
        BackDismissalTarget.COURSE_MODAL -> {
            selectedCourseModal = null
            true
        }
        BackDismissalTarget.ARTICLE_MODAL -> {
            selectedArticleModal = null
            true
        }
        BackDismissalTarget.REPORT_DIALOG -> {
            dismissReportDialog()
            true
        }
        BackDismissalTarget.PASSWORD_RESET_MODAL -> {
            showPasswordResetModal = false
            true
        }
        BackDismissalTarget.DELETE_ACCOUNT_DIALOG -> {
            showDeleteAccountConfirm = false
            true
        }
        BackDismissalTarget.LANGUAGE_DIALOG -> {
            showLanguageDialog = false
            true
        }
        BackDismissalTarget.SETTINGS_DIALOG -> {
            showSettingsDialog = false
            true
        }
        BackDismissalTarget.HELP_DIALOG -> {
            showHelpDialog = false
            true
        }
        BackDismissalTarget.POLICY_DIALOG -> {
            showPolicyDialog = false
            true
        }
        BackDismissalTarget.DRAWER -> {
            isDrawerOpen = false
            true
        }
        BackDismissalTarget.ROUTE_BACK -> navigateBack()
        BackDismissalTarget.NONE -> false
    }

    fun navigateBack(): Boolean {
        if (isDrawerOpen) {
            isDrawerOpen = false
            return true
        }
        return if (backStack.size > 1) {
            navTransitionKind = NavTransitionKind.POP
            backStack.removeAt(backStack.lastIndex)
            true
        } else {
            false
        }
    }

    fun selectBottomTab(tab: BottomTab) {
        isDrawerOpen = false
        val target = resolveBottomTabRoute(tab)
        val nextStack = resolveBottomTabBackStack(tab, backStack) ?: return
        val changedRoute = currentRoute != target
        val nextIdx = tab.ordinal
        tabSlideDirection = if (tab == BottomTab.HOME) {
            -1
        } else if (nextIdx >= lastBottomTabIndex) {
            1
        } else {
            -1
        }
        lastBottomTabIndex = nextIdx
        if (changedRoute) {
            triggerSelectionHaptic()
        }
        navTransitionKind = NavTransitionKind.TAB
        backStack.clear()
        backStack.addAll(nextStack)
    }

    private fun maybeAdvanceFromSplash() {
        if (currentRoute == AppRoute.Splash && splashMinDelayElapsed) {
            val target = resolvePostSplashRoute(
                isSessionRestorePending = isSessionRestorePending,
                isLoggedIn = isLoggedIn,
                currentUserId = currentUserId,
                unauthenticatedRoute = unauthenticatedSplashRoute
            ) ?: return
            replaceRoot(target)
            if (target == AppRoute.Login && pendingExpiredSessionNotice) {
                pendingExpiredSessionNotice = false
                showToast("Session expired. Please sign in again.")
            }
        }
    }

    fun finishSplash(fromTap: Boolean = false) {
        splashMinDelayElapsed = true
        maybeAdvanceFromSplash()
    }

    fun completeLogin(identifier: String, password: String) {
        val cleaned = identifier.trim()
        validateEmail(cleaned)?.let {
            showToast(it)
            return
        }
        if (password.isBlank()) {
            showToast("Enter your account password.")
            return
        }
        if (isAuthBusy) return
        isAuthBusy = true
        backendStatus = BackendStatus.CONNECTING
        val previousUid = currentUserId
        val savedRememberFlag = rememberPassword && allowRememberedEmailPolicy
        val emailToSave = resolveRememberedEmailForSave(
            rememberMeEnabled = rememberPassword,
            email = cleaned,
            allowRememberedEmailPolicy = allowRememberedEmailPolicy
        )
        backendScope.launch {
            pendingSignOutJob?.join()
            val res = supabase.signIn(cleaned, password)
            isAuthBusy = false
            res.onSuccess { uid ->
                if (previousUid != null || currentUserId != null ||
                    swaps.isNotEmpty() || threads.isNotEmpty() ||
                    freeDays.isNotEmpty() || workshops.any { it.joined || it.waitlisted }
                ) {
                    clearUserSessionData()
                }
                currentUserId = uid
                isLoggedIn = true
                unauthenticatedSplashRoute = AppRoute.Onboarding
                pendingExpiredSessionNotice = false
                backendRoles = emptySet()
                backendIsAdmin = false
                adminSelectedTab = 0
                lastBackendError = null
                rememberPassword = savedRememberFlag
                rememberedEmail = emailToSave
                AppStorage.putBoolean("logged_in", true)
                AppStorage.putString("cached_uid", uid)
                AppStorage.putBoolean("remember_pw", savedRememberFlag)
                AppStorage.putString("remembered_email", emailToSave)
                initWeeklyRolloutState(uid)
                hydrateUsernameFromLocalAndAuth(uid)
                updateProfile { copy(email = cleaned) }
                syncFromSupabase(uid)
                replaceRoot(AppRoute.Home)
                showToast("Signed in!")
            }.onFailure { err ->
                reportBackendError("Login", err)
            }
        }
    }

    fun sendPasswordReset(email: String) {
        val cleaned = email.trim()
        validateEmail(cleaned)?.let {
            showToast(it)
            return
        }
        backendScope.launch {
            supabase.resetPassword(cleaned)
                .onSuccess {
                    AppStorage.putString(PENDING_AUTH_EMAIL_STORAGE_KEY, cleaned.lowercase())
                    showToast("Password reset email sent to $cleaned")
                }
                .onFailure { reportBackendError("Reset password", it) }
        }
    }

    fun beginRegistration(
        firstName: String,
        lastName: String,
        username: String,
        phone: String,
        email: String,
        password: String
    ) {
        val cleanedEmail = email.trim()
        val cleanedFirst = firstName.trim()
        val cleanedLast = lastName.trim()
        val cleanedUsername = normalizeUsername(username)
        val cleanedPhone = phone.trim()
        validateTextLength(cleanedFirst, "First name", MAX_NAME_LENGTH, required = true)?.let {
            showToast(it)
            return
        }
        validateTextLength(cleanedLast, "Last name", MAX_NAME_LENGTH, required = false)?.let {
            showToast(it)
            return
        }
        validateEmail(cleanedEmail)?.let {
            showToast(it)
            return
        }
        validatePhone(cleanedPhone, required = false)?.let {
            showToast(it)
            return
        }
        validateUsernameFull(cleanedUsername)?.let {
            showToast(it)
            return
        }
        validatePasswordStrength(password)?.let {
            showToast(it)
            return
        }
        if (isAuthBusy) return
        isAuthBusy = true
        backendStatus = BackendStatus.CONNECTING
        AppStorage.putString("pending_signup_username", cleanedUsername)
        userProfile = userProfile.copy(
            firstName = cleanedFirst,
            lastName = cleanedLast,
            username = cleanedUsername,
            phone = cleanedPhone,
            email = cleanedEmail,
            password = password
        )
        backendScope.launch {
            pendingSignOutJob?.join()
            val pendingProfile = userProfile
            val res = supabase.signUp(
                emailInput = cleanedEmail,
                passwordInput = password,
                firstName = cleanedFirst,
                lastName = cleanedLast,
                username = cleanedUsername
            )
            isAuthBusy = false
            res.onSuccess { outcome ->
                lastBackendError = null
                if (outcome.hasActiveSession && outcome.userId != null) {
                    if (currentUserId != null || swaps.isNotEmpty() || threads.isNotEmpty() ||
                        freeDays.isNotEmpty() || workshops.any { it.joined || it.waitlisted }
                    ) {
                        clearUserSessionData()
                        userProfile = pendingProfile
                    }
                    currentUserId = outcome.userId
                    isLoggedIn = true
                    backendStatus = BackendStatus.CONNECTED
                    AppStorage.putBoolean("logged_in", true)
                    AppStorage.putString("cached_uid", outcome.userId)
                    initWeeklyRolloutState(outcome.userId)
                    val row = currentProfileRow(outcome.userId)
                    val payload = currentProfileUpdatePayload(outcome.userId)
                    supabase.upsertProfile(payload)
                        .onSuccess {
                            supabase.cacheProfile(row)
                            AppStorage.putString("cached_username_${outcome.userId}", cleanedUsername)
                            AppStorage.putString("pending_signup_username", "")
                        }
                        .onFailure { err ->
                            AppStorage.putString("cached_username_${outcome.userId}", "")
                            AppStorage.putString("pending_signup_username", "")
                            userProfile = userProfile.copy(username = "")
                            reportBackendError("Profile setup", err)
                        }
                    syncFromSupabase(outcome.userId)
                    navigate(AppRoute.PersonalDob(fromAccount = false))
                } else {
                    backendStatus = BackendStatus.DISCONNECTED
                    val emailToRemember = resolveRememberedEmailForSave(
                        rememberMeEnabled = rememberPassword,
                        email = outcome.email,
                        allowRememberedEmailPolicy = allowRememberedEmailPolicy
                    )
                    rememberedEmail = emailToRemember
                    AppStorage.putString("remembered_email", emailToRemember)
                    AppStorage.putString(PENDING_AUTH_EMAIL_STORAGE_KEY, outcome.email.trim().lowercase())
                    showToast("Confirmation email sent to ${outcome.email}. Verify your email, then log in.")
                    navigate(AppRoute.Login)
                }
            }.onFailure { err ->
                reportBackendError("Signup", err)
            }
        }
    }

    fun updateUsername(rawUsername: String): Boolean {
        val clean = normalizeUsername(rawUsername)
        validateUsernameFull(clean)?.let {
            showToast(it)
            return false
        }
        val uid = currentUserId
        if (uid == null) {
            userProfile = userProfile.copy(username = clean)
            AppStorage.putString("pending_signup_username", clean)
            showToast("Username @$clean will be confirmed when you sign in.")
            return true
        }
        if (isSavingUsername) return false
        isSavingUsername = true
        val seq = ++profileMutationSeq
        val payload = currentProfileUpdatePayload(uid).copy(username = clean)
        inFlightProfileSyncCount += 1
        backendScope.launch {
            try {
                val availabilityResult = supabase.checkUsernameAvailability(clean, uid)
                val available = availabilityResult.getOrElse { err ->
                    if (currentUserId == uid) {
                        reportBackendError("Username save", err)
                    }
                    return@launch
                }
                if (!available) {
                    if (currentUserId == uid) {
                        val msg = "That username is already taken. Please choose another."
                        lastBackendError = msg
                        showToast(msg)
                    }
                    return@launch
                }
                supabase.upsertProfile(payload)
                    .onSuccess {
                        if (currentUserId != uid) return@onSuccess
                        userProfile = userProfile.copy(username = clean)
                        AppStorage.putString("cached_username_$uid", clean)
                        AppStorage.putString("pending_signup_username", "")
                        if (seq == profileMutationSeq) {
                            supabase.cacheProfile(currentProfileRow(uid))
                            backendStatus = BackendStatus.CONNECTED
                            lastBackendError = null
                        }
                        supabase.updateAuthUserMetadata(username = clean)
                        showToast("Username @$clean saved!")
                    }
                    .onFailure { err ->
                        if (currentUserId != uid) return@onFailure
                        reportBackendError("Username save", err)
                    }
            } finally {
                inFlightProfileSyncCount = (inFlightProfileSyncCount - 1).coerceAtLeast(0)
                isSavingUsername = false
            }
        }
        return true
    }

    fun searchDirectoryByQuery(rawQuery: String, pageSize: Int = 25) {
        val clean = rawQuery.trim()
        val (safeLimit, _) = normalizeSearchPage(pageSize, 0)
        val seq = ++directorySearchSeq
        directorySearchQuery = clean
        directoryPageOffset = 0
        hasMoreDirectoryResults = false
        isLoadingMoreDirectory = false
        directorySearchJob?.cancel()
        directorySearchJob = backendScope.launch {
            isSearchingDirectory = true
            try {
                val found = supabase.searchMembers(clean, limit = safeLimit, offset = 0)
                if (seq != directorySearchSeq) return@launch
                val mapped = mapDirectoryRows(found, rawQuery)
                directoryUsers.clear()
                directoryUsers.addAll(mapped)
                directoryPageOffset = found.size
                hasMoreDirectoryResults = hasMoreSearchPages(found.size, safeLimit)
            } finally {
                if (seq == directorySearchSeq) {
                    isSearchingDirectory = false
                }
            }
        }
    }

    fun loadMoreDirectoryResults(pageSize: Int = 25) {
        if (isSearchingDirectory || isLoadingMoreDirectory || !hasMoreDirectoryResults) return
        val seq = directorySearchSeq
        val activeQuery = directorySearchQuery
        val (safeLimit, nextOffset) = normalizeSearchPage(pageSize, directoryPageOffset)
        isLoadingMoreDirectory = true
        backendScope.launch {
            try {
                val found = supabase.searchMembers(activeQuery, limit = safeLimit, offset = nextOffset)
                if (seq != directorySearchSeq || directorySearchQuery != activeQuery) return@launch
                val existingIds = directoryUsers.mapTo(mutableSetOf()) { it.id }
                val mapped = mapDirectoryRows(found, activeQuery)
                    .filter { it.id !in existingIds }
                directoryUsers.addAll(mapped)
                directoryPageOffset = nextOffset + found.size
                hasMoreDirectoryResults = hasMoreSearchPages(found.size, safeLimit)
            } finally {
                if (seq == directorySearchSeq) {
                    isLoadingMoreDirectory = false
                }
            }
        }
    }

    private fun mapDirectoryRows(found: List<MemberDirectoryRow>, rawQuery: String): List<Mentor> {
        val mentorIds = mentors.mapTo(mutableSetOf()) { it.id }
        val uid = currentUserId
        val ownHandle = normalizeUsername(userProfile.username)
        val mapped = found
            .filter { it.id !in mentorIds }
            .filterNot { isUserBlocked(it.id) }
            .filter { it.username.isNotBlank() || it.firstName.isNotBlank() }
            .filter { member ->
                shouldDisplayMemberInExplore(
                    memberId = member.id,
                    memberUsername = member.username,
                    rawQuery = rawQuery,
                    currentUserId = uid
                )
            }
            .map { memberRowToMentor(it) }
            .toMutableList()
        // Include the signed-in user's own account only when searching their exact complete username
        if (uid != null &&
            isExactUsernameQuery(rawQuery, ownHandle) &&
            mapped.none { it.id == uid } &&
            uid !in mentorIds
        ) {
            mapped.add(
                memberRowToMentor(
                    MemberDirectoryRow(
                        id = uid,
                        username = ownHandle,
                        firstName = userProfile.firstName,
                        lastName = userProfile.lastName,
                        occupation = userProfile.occupation,
                        skillOwned = userProfile.skillOwned,
                        experienceYears = userProfile.experienceYears,
                        location = userProfile.location,
                        workLink = userProfile.workLink,
                        description = userProfile.description,
                        achievements = userProfile.achievements,
                        avatarUrl = remoteAvatarUrl,
                        swapsCount = swapsCount,
                        likesCount = likesCount,
                        language = selectedLanguage,
                        preferredSwapMode = preferredSwapMode,
                        freeDays = freeDays.toList(),
                        rating = realRatingFor(uid, profileRating),
                        reviewsCount = reviewsFor(uid).size,
                        teachSkills = parsedTeachSkills().map { entry ->
                            StructuredSkillEntry(
                                skillId = entry.skillId,
                                name = entry.name,
                                category = entry.category,
                                level = entry.level
                            )
                        },
                        wantSkills = parsedWantSkillEntries().map { entry ->
                            StructuredSkillEntry(
                                skillId = entry.skillId,
                                name = entry.name,
                                category = entry.category,
                                level = entry.level
                            )
                        }
                    )
                )
            )
        }
        return mapped
    }

    private fun memberRowToMentor(m: MemberDirectoryRow): Mentor {
        val handle = normalizeUsername(m.username)
        val fullName = listOf(m.firstName.trim(), m.lastName.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" ")
            .ifBlank { if (handle.isNotBlank()) "@$handle" else "SkillCircle Member" }
        val hasStructuredTeach = m.teachSkills.isNotEmpty()
        val hasStructuredWant = m.wantSkills.isNotEmpty()
        val useStructured = hasStructuredTeach || hasStructuredWant
        val skills = if (useStructured) {
            m.teachSkills.map { it.name.trim() }.filter { it.isNotEmpty() }
        } else {
            parseTeachSkillEntries(m.skillOwned, SeedData.skillLevels).map { it.name }
        }
        val skillLevels = if (useStructured) {
            buildMap {
                m.teachSkills.forEach { entry ->
                    val lvl = normalizeSkillLevel(entry.level)
                    if (entry.name.isNotBlank()) put(entry.name.trim().lowercase(), lvl)
                    if (entry.skillId.isNotBlank()) put(entry.skillId.trim().lowercase(), lvl)
                }
            }
        } else {
            parseDeclaredTeachSkillLevels(m.skillOwned, SeedData.skillLevels)
        }
        val wants = if (useStructured) {
            m.wantSkills.map { it.name.trim() }.filter { it.isNotEmpty() }
        } else {
            parseWantSkillList(m.achievements)
        }
        val wantLevels = if (useStructured) {
            buildMap {
                m.wantSkills.forEach { entry ->
                    val lvl = normalizeSkillLevel(entry.level, fallback = "Beginner")
                    if (entry.name.isNotBlank()) put(entry.name.trim().lowercase(), lvl)
                    if (entry.skillId.isNotBlank()) put(entry.skillId.trim().lowercase(), lvl)
                }
            }
        } else {
            emptyMap()
        }
        val teachCategories = if (useStructured) {
            m.teachSkills.map { it.category.trim() }.filter { it.isNotEmpty() }.toSet()
        } else {
            emptySet()
        }
        val teachIds = if (useStructured) {
            m.teachSkills.map { it.skillId.trim() }.filter { it.isNotEmpty() }.toSet()
        } else {
            emptySet()
        }
        val wantIds = if (useStructured) {
            m.wantSkills.map { it.skillId.trim() }.filter { it.isNotEmpty() }.toSet()
        } else {
            emptySet()
        }
        val tags = (skills + wants + teachCategories).distinct().ifEmpty { listOf(m.occupation.ifBlank { "Skill Swap" }) }
        val presetKeys = listOf("avatar_robbie", "avatar_james", "avatar_neha", "avatar_elvin", "avatar_jessamine", "avatar_marcus")
        val avatarKey = presetKeys[(m.id.hashCode() and 0x7fffffff) % presetKeys.size]
        val descFallback = if (handle.isNotBlank()) {
            "Member @$handle ready to swap skills on SkillCircle."
        } else {
            "SkillCircle member ready to swap skills."
        }
        return Mentor(
            id = m.id,
            name = fullName,
            role = m.occupation.ifBlank { skills.firstOrNull() ?: "SkillCircle Member" },
            rating = m.rating.coerceIn(0f, 5f),
            experienceYears = m.experienceYears.coerceAtLeast(0),
            likesLabel = m.likesCount.toString(),
            swapsLabel = "${m.swapsCount}",
            reviewsCount = m.reviewsCount.coerceAtLeast(0),
            avatar = drawableForKey(avatarKey),
            phone = "",
            email = "",
            linkedInUrl = m.workLink,
            description = sanitizePublicCopy(m.description).ifBlank { descFallback },
            achievements = wants,
            categoryTags = tags,
            username = handle,
            language = m.language.trim(),
            preferredMode = m.preferredSwapMode.trim(),
            freeDays = m.freeDays.filter { it in 0..6 }.distinct(),
            teachSkills = skills,
            wantSkills = wants,
            teachSkillLevels = skillLevels,
            wantSkillLevels = wantLevels,
            teachSkillCategories = teachCategories,
            teachSkillIds = teachIds,
            wantSkillIds = wantIds,
            structuredTeachSkills = if (useStructured) {
                m.teachSkills.map {
                    StructuredSkillMatchInput(
                        skillId = it.skillId.trim(),
                        name = it.name.trim(),
                        category = it.category.trim(),
                        level = normalizeSkillLevel(it.level)
                    )
                }
            } else {
                emptyList()
            },
            structuredWantSkills = if (useStructured) {
                m.wantSkills.map {
                    StructuredSkillMatchInput(
                        skillId = it.skillId.trim(),
                        name = it.name.trim(),
                        category = it.category.trim(),
                        level = normalizeSkillLevel(it.level, fallback = "Beginner")
                    )
                }
            } else {
                emptyList()
            }
        )
    }

    fun completeOnboardingSetup() {
        val uid = currentUserId
        if (uid == null) {
            showToast("Please sign in to complete setup")
            replaceRoot(AppRoute.Login)
            return
        }
        val teachSkills = parsedTeachSkills()
        val wantSkills = parsedWantSkills()
        val selectedFreeDays = freeDays.toList()
        val profileErr = validateTextLength(userProfile.firstName, "First name", MAX_NAME_LENGTH, required = false)
            ?: validateTextLength(userProfile.lastName, "Last name", MAX_NAME_LENGTH, required = false)
            ?: userProfile.username.takeIf { it.isNotBlank() }?.let { validateUsernameFull(it) }
            ?: validatePhone(userProfile.phone, required = false)
            ?: validateProfileDob(userProfile.dobYear, userProfile.dobMonthIndex, userProfile.dobDay, currentLocalDate())
            ?: validateTextLength(userProfile.location, "Location", MAX_LOCATION_LENGTH, required = false)
            ?: validateTextLength(userProfile.description, "Bio", MAX_BIO_LENGTH, required = false)
            ?: validateWorkLink(userProfile.workLink)
            ?: validateOnboardingCompleteness(
                teachSkills = teachSkills,
                wantSkills = wantSkills,
                freeDays = selectedFreeDays
            )
        if (profileErr != null) {
            showToast(profileErr)
            resolveOnboardingStepRoute(teachSkills, wantSkills, selectedFreeDays)?.let { missingRoute ->
                navigate(missingRoute)
            }
            return
        }
        if (isAuthBusy) return
        isAuthBusy = true
        backendScope.launch {
            val previousAvatarUrl = remoteAvatarUrl
            val previousSecondaryAvatarUrl = remoteSecondaryAvatarUrl
            var failed = false
            primaryPhotoBytes?.let { bytes ->
                supabase.uploadAvatar(uid, 1, bytes)
                    .onSuccess { url -> remoteAvatarUrl = url }
                    .onFailure {
                        failed = true
                        remoteAvatarUrl = previousAvatarUrl
                        reportBackendError("Avatar upload", it)
                    }
            }
            if (!failed) {
                secondaryPhotoBytes?.let { bytes ->
                    supabase.uploadAvatar(uid, 2, bytes)
                        .onSuccess { url -> remoteSecondaryAvatarUrl = url }
                        .onFailure {
                            failed = true
                            remoteSecondaryAvatarUrl = previousSecondaryAvatarUrl
                            reportBackendError("Avatar upload", it)
                        }
                }
            }
            if (failed) {
                isAuthBusy = false
                return@launch
            }
            val row = currentProfileRow(uid)
            val payload = currentProfileUpdatePayload(uid)
            val saveRes = supabase.upsertProfile(payload)
            isAuthBusy = false
            saveRes.onSuccess {
                supabase.cacheProfile(row)
                isLoggedIn = true
                AppStorage.putBoolean("logged_in", true)
                AppStorage.putString("cached_uid", uid)
                if (row.username.isNotBlank()) {
                    AppStorage.putString("cached_username_$uid", row.username)
                }
                syncFromSupabase(uid)
                replaceRoot(AppRoute.Home)
                showToast("Your SkillCircle profile is saved!")
            }.onFailure { err ->
                remoteAvatarUrl = previousAvatarUrl
                remoteSecondaryAvatarUrl = previousSecondaryAvatarUrl
                reportBackendError("Profile save", err)
            }
        }
    }

    fun logout() {
        val prevUid = currentUserId
        val tokenToRemove = resolveActivePushTokenForRemoval()
        clearUserSessionData(resetRememberedEmail = true, forceClearRememberedEmail = false)
        supabase.clearAuthCache(clearLocalPreferences = true)
        prevUid?.let { AppStorage.putString("cached_username_$it", "") }
        unauthenticatedSplashRoute = AppRoute.Onboarding
        pendingExpiredSessionNotice = false
        backendStatus = BackendStatus.DISCONNECTED
        val priorSignOut = pendingSignOutJob
        pendingSignOutJob = backendScope.launch {
            priorSignOut?.join()
            if (!prevUid.isNullOrBlank() && tokenToRemove.isNotBlank()) {
                runCatching { supabase.deleteDeviceToken(prevUid, tokenToRemove) }
            }
            supabase.disconnectRealtime()
            supabase.signOut()
        }
        replaceRoot(AppRoute.Onboarding)
        showToast("Logged out")
    }

    fun updateProfile(
        successMessage: String? = null,
        onSuccess: (() -> Unit)? = null,
        transform: UserProfile.() -> UserProfile
    ) {
        val previousProfile = userProfile
        val previousLanguage = selectedLanguage
        val previousAvatarUrl = remoteAvatarUrl
        val previousSecondaryAvatarUrl = remoteSecondaryAvatarUrl
        val updatedRaw = userProfile.transform()
        val cleanedHandle = normalizeUsername(updatedRaw.username)
        val updated = if (updatedRaw.username != cleanedHandle) updatedRaw.copy(username = cleanedHandle) else updatedRaw
        validateProfileUpdate(previousProfile, updated, currentLocalDate())?.let {
            showToast(it)
            return
        }
        val usernameChanged = cleanedHandle != previousProfile.username && cleanedHandle.isNotBlank()
        userProfile = updated
        if (currentUserId == null) {
            successMessage?.let { showToast(it) }
            onSuccess?.invoke()
            return
        }
        syncProfileToBackend(
            previousProfile = previousProfile,
            previousLanguage = previousLanguage,
            previousAvatarUrl = previousAvatarUrl,
            previousSecondaryAvatarUrl = previousSecondaryAvatarUrl,
            usernameToCommit = if (usernameChanged) cleanedHandle else null,
            successMessage = successMessage,
            onSuccess = onSuccess
        )
    }

    fun setPrimaryCustomPhoto(bitmap: ImageBitmap?, presetIndex: Int, rawBytes: ByteArray? = null): Boolean {
        if (rawBytes != null) {
            val validationError = validateAvatarUploadBytes(rawBytes)
            if (validationError != null) {
                showToast(validationError)
                return false
            }
        }
        val uid = currentUserId
        if (uid == null) {
            primaryPhotoBytes = rawBytes
            userProfile = userProfile.copy(
                customPrimaryBitmap = bitmap,
                primaryPhotoPresetIndex = presetIndex
            )
            return true
        }
        if (rawBytes == null) {
            primaryPhotoBytes = null
            updateProfile {
                copy(
                    customPrimaryBitmap = bitmap,
                    primaryPhotoPresetIndex = presetIndex
                )
            }
            return true
        }
        val previousProfile = userProfile
        val previousBytes = primaryPhotoBytes
        val previousRemoteUrl = remoteAvatarUrl
        val seq = ++profileMutationSeq
        primaryPhotoBytes = rawBytes
        userProfile = userProfile.copy(
            customPrimaryBitmap = bitmap,
            primaryPhotoPresetIndex = presetIndex
        )
        inFlightProfileSyncCount += 1
        backendScope.launch {
            try {
                supabase.uploadAvatar(uid, 1, rawBytes)
                    .onSuccess { url ->
                        if (currentUserId != uid) return@onSuccess
                        remoteAvatarUrl = url
                        syncProfileToBackend(
                            previousProfile = previousProfile,
                            previousAvatarUrl = previousRemoteUrl,
                            seq = seq,
                            onFailure = {
                                if (seq == profileMutationSeq) {
                                    primaryPhotoBytes = previousBytes
                                }
                            }
                        )
                    }
                    .onFailure {
                        if (currentUserId != uid) return@onFailure
                        if (seq == profileMutationSeq) {
                            primaryPhotoBytes = previousBytes
                            remoteAvatarUrl = previousRemoteUrl
                            userProfile = previousProfile
                        }
                        reportBackendError("Avatar upload", it)
                    }
            } finally {
                inFlightProfileSyncCount = (inFlightProfileSyncCount - 1).coerceAtLeast(0)
            }
        }
        return true
    }

    fun setSecondaryCustomPhoto(bitmap: ImageBitmap?, presetIndex: Int, rawBytes: ByteArray? = null): Boolean {
        if (rawBytes != null) {
            val validationError = validateAvatarUploadBytes(rawBytes)
            if (validationError != null) {
                showToast(validationError)
                return false
            }
        }
        val uid = currentUserId
        if (uid == null) {
            secondaryPhotoBytes = rawBytes
            userProfile = userProfile.copy(
                customSecondaryBitmap = bitmap,
                secondaryPhotoPresetIndex = presetIndex
            )
            return true
        }
        if (rawBytes == null) {
            secondaryPhotoBytes = null
            updateProfile {
                copy(
                    customSecondaryBitmap = bitmap,
                    secondaryPhotoPresetIndex = presetIndex
                )
            }
            return true
        }
        val previousProfile = userProfile
        val previousBytes = secondaryPhotoBytes
        val previousRemoteUrl = remoteSecondaryAvatarUrl
        val seq = ++profileMutationSeq
        secondaryPhotoBytes = rawBytes
        userProfile = userProfile.copy(
            customSecondaryBitmap = bitmap,
            secondaryPhotoPresetIndex = presetIndex
        )
        inFlightProfileSyncCount += 1
        backendScope.launch {
            try {
                supabase.uploadAvatar(uid, 2, rawBytes)
                    .onSuccess { url ->
                        if (currentUserId != uid) return@onSuccess
                        remoteSecondaryAvatarUrl = url
                        syncProfileToBackend(
                            previousProfile = previousProfile,
                            previousSecondaryAvatarUrl = previousRemoteUrl,
                            seq = seq,
                            onFailure = {
                                if (seq == profileMutationSeq) {
                                    secondaryPhotoBytes = previousBytes
                                }
                            }
                        )
                    }
                    .onFailure {
                        if (currentUserId != uid) return@onFailure
                        if (seq == profileMutationSeq) {
                            secondaryPhotoBytes = previousBytes
                            remoteSecondaryAvatarUrl = previousRemoteUrl
                            userProfile = previousProfile
                        }
                        reportBackendError("Avatar upload", it)
                    }
            } finally {
                inFlightProfileSyncCount = (inFlightProfileSyncCount - 1).coerceAtLeast(0)
            }
        }
        return true
    }

    private fun requireSignedInUser(): String? {
        val uid = currentUserId
        if (uid == null) {
            showToast("Please sign in first")
        }
        return uid
    }

    fun getMentor(id: String): Mentor? =
        resolveMentorById(mentors, directoryUsers, id)

    fun isMentorBookmarked(id: String): Boolean = id in bookmarkedMentorIds

    fun toggleMentorBookmark(id: String) {
        val uid = requireSignedInUser() ?: return
        if (isCatalogReadOnly) {
            showToast("Offline catalog is read-only. Reconnect to save profiles.")
            return
        }
        val lockKey = "mentor:$id"
        if (!inFlightBookmarkKeys.add(lockKey)) return
        val wasSaved = id in bookmarkedMentorIds
        val saved = !wasSaved
        if (saved) {
            bookmarkedMentorIds.add(id)
        } else {
            bookmarkedMentorIds.remove(id)
        }
        backendScope.launch {
            try {
                supabase.setBookmark(uid, "mentor", id, saved)
                    .onSuccess {
                        if (currentUserId != uid) return@onSuccess
                        showToast(if (saved) "Saved to Reference" else "Removed from saved profiles")
                    }
                    .onFailure {
                        if (currentUserId != uid) return@onFailure
                        val rolledBack = rollbackBookmarkIds(bookmarkedMentorIds, id, wasSaved)
                        bookmarkedMentorIds.clear()
                        bookmarkedMentorIds.addAll(rolledBack)
                        reportBackendError("Bookmark save", it)
                    }
            } finally {
                inFlightBookmarkKeys.remove(lockKey)
            }
        }
    }

    fun isCourseBookmarked(id: String): Boolean = id in bookmarkedCourseIds

    fun toggleCourseBookmark(id: String) {
        val uid = requireSignedInUser() ?: return
        if (isCatalogReadOnly) {
            showToast("Offline catalog is read-only. Reconnect to save courses.")
            return
        }
        val lockKey = "course:$id"
        if (!inFlightBookmarkKeys.add(lockKey)) return
        val wasSaved = id in bookmarkedCourseIds
        val saved = !wasSaved
        if (saved) {
            bookmarkedCourseIds.add(id)
        } else {
            bookmarkedCourseIds.remove(id)
        }
        backendScope.launch {
            try {
                supabase.setBookmark(uid, "course", id, saved)
                    .onSuccess {
                        if (currentUserId != uid) return@onSuccess
                        showToast(if (saved) "Course saved to Reference" else "Course removed from Reference")
                    }
                    .onFailure {
                        if (currentUserId != uid) return@onFailure
                        val rolledBack = rollbackBookmarkIds(bookmarkedCourseIds, id, wasSaved)
                        bookmarkedCourseIds.clear()
                        bookmarkedCourseIds.addAll(rolledBack)
                        reportBackendError("Bookmark save", it)
                    }
            } finally {
                inFlightBookmarkKeys.remove(lockKey)
            }
        }
    }

    fun isSelfProfile(mentorId: String): Boolean =
        isSelfSwapTarget(currentUserId, mentorId)

    fun swapRequestGuardFor(mentorId: String): SwapRequestGuard {
        val uid = currentUserId ?: return if (timeCredits < SWAP_REQUEST_CREDIT_COST) {
            SwapRequestGuard.INSUFFICIENT_CREDITS
        } else {
            SwapRequestGuard.ALLOW
        }
        return evaluateSwapRequestGuard(
            currentUserId = uid,
            targetMentorId = mentorId,
            targetRecipientId = mentorId.takeIf { isUuid(it) },
            existingSwaps = swaps,
            availableCredits = timeCredits,
            inFlightTargetIds = inFlightSwapTargetIds
        )
    }

    fun hasSentSwapTo(mentorId: String): Boolean =
        swaps.any { it.isSentByMe && it.mentorId == mentorId && it.status != SwapStatus.DECLINED }

    fun toggleSendSwap(mentorId: String) {
        val uid = requireSignedInUser() ?: return
        if (isCatalogReadOnly) {
            showToast("Offline catalog is read-only. Reconnect to update swap requests.")
            return
        }
        val existingIdx = swaps.indexOfFirst {
            it.isSentByMe &&
                it.mentorId == mentorId &&
                (it.status == SwapStatus.PENDING || it.status == SwapStatus.SEEN)
        }
        if (existingIdx >= 0) {
            val removed = swaps[existingIdx]
            val effectiveSenderId = removed.senderId ?: uid
            if (!canWithdrawPendingSwap(uid, effectiveSenderId, removed.status)) {
                showToast("Only pending requests you sent can be withdrawn")
                return
            }
            if (!inFlightSwapMutationIds.add(removed.id)) return
            swaps.removeAt(existingIdx)
            knownSwapIds.remove(removed.id)
            knownSwapStatuses.remove(removed.id)
            syncBadgeCount()
            backendScope.launch {
                try {
                    supabase.deleteSwap(removed.id)
                        .onSuccess {
                            if (currentUserId != uid) return@onSuccess
                            showToast("Swap request withdrawn")
                        }
                        .onFailure {
                            if (currentUserId != uid) return@onFailure
                            val restored = rollbackSwapRemoval(swaps, removed, existingIdx)
                            swaps.clear()
                            swaps.addAll(restored)
                            knownSwapIds.add(removed.id)
                            knownSwapStatuses[removed.id] = removed.status
                            syncBadgeCount()
                            reportBackendError("Withdraw swap", it)
                        }
                } finally {
                    inFlightSwapMutationIds.remove(removed.id)
                }
            }
        } else {
            if (isUserBlocked(mentorId)) {
                showToast("Unblock this user before sending a swap request.")
                return
            }
            val recipientId = mentorId.takeIf { isUuid(it) && !it.equals(uid, ignoreCase = true) }
            val guard = evaluateSwapRequestGuard(
                currentUserId = uid,
                targetMentorId = mentorId,
                targetRecipientId = recipientId,
                existingSwaps = swaps,
                availableCredits = timeCredits,
                inFlightTargetIds = inFlightSwapTargetIds
            )
            if (guard != SwapRequestGuard.ALLOW) {
                swapRequestGuardMessage(guard, weeklyRollout.countdownLabel)?.let { showToast(it) }
                return
            }
            val targetKey = mentorId.trim().lowercase()
            inFlightSwapTargetIds.add(targetKey)
            val m = getMentor(mentorId)
            val myDisplayName = userProfile.fullName
            val recipientDisplayName = m?.name.orEmpty()
            val teachSkill = parsedTeachSkills().firstOrNull()?.name
                ?: userProfile.skillOwned.trim()
            val learnSkill = m?.role.orEmpty()
            val mode = preferredSwapMode
            val expiresAtIso = formatEpochMillisAsIsoUtc(currentEpochMillis() + DEFAULT_SWAP_EXPIRY_MILLIS)
            val noteText = formatSwapNote(teachSkill, learnSkill, "", mode, "")
            val newEntry = SwapEntry(
                id = nextRemoteId("swap", uid),
                mentorId = mentorId,
                isSentByMe = true,
                status = SwapStatus.PENDING,
                note = noteText,
                senderId = uid,
                recipientId = recipientId,
                senderName = myDisplayName,
                recipientName = recipientDisplayName,
                teachSkill = teachSkill,
                learnSkill = learnSkill,
                proposedTime = "",
                mode = mode,
                message = "",
                expiresAt = expiresAtIso
            )
            knownSwapIds.add(newEntry.id)
            knownSwapStatuses[newEntry.id] = newEntry.status
            swaps.add(0, newEntry)
            syncBadgeCount()

            backendScope.launch {
                try {
                    val res = supabase.upsertSwap(
                        SwapRequestRow(
                            id = newEntry.id,
                            userId = uid,
                            senderId = uid,
                            recipientId = recipientId,
                            mentorId = mentorId,
                            senderName = myDisplayName,
                            recipientName = recipientDisplayName,
                            teachSkill = teachSkill,
                            learnSkill = learnSkill,
                            proposedTime = "",
                            mode = mode,
                            message = "",
                            expiresAt = expiresAtIso,
                            isSentByMe = true,
                            status = newEntry.status.name,
                            note = newEntry.note
                        )
                    )
                    res.onSuccess {
                        if (currentUserId != uid) return@onSuccess
                        if (m != null) {
                            val hist = HistoryItem(
                                id = nextRemoteId("hist", uid),
                                title = "Swap Request Sent to ${m.name}",
                                subtitle = "${m.role} • ${m.experienceYears}year+ experience",
                                dateLabel = "Just now",
                                statusLabel = "Sent"
                            )
                            historyItems.add(0, hist)
                            supabase.insertHistoryLog(
                                HistoryLogRow(hist.id, uid, hist.title, hist.subtitle, hist.dateLabel, hist.statusLabel)
                            ).onFailure {
                                historyItems.removeAll { h -> h.id == hist.id }
                                reportBackendError("History sync", it)
                            }
                        }
                        showToast("Swap request sent!")
                    }.onFailure {
                        if (currentUserId != uid) return@onFailure
                        val rolledBack = rollbackSwapInsertion(swaps, newEntry.id)
                        swaps.clear()
                        swaps.addAll(rolledBack)
                        knownSwapIds.remove(newEntry.id)
                        knownSwapStatuses.remove(newEntry.id)
                        syncBadgeCount()
                        reportBackendError("Swap request", it)
                    }
                } finally {
                    inFlightSwapTargetIds.remove(targetKey)
                }
            }
        }
    }

    fun unswap(swapId: String) {
        val uid = requireSignedInUser() ?: return
        val idx = swaps.indexOfFirst { it.id == swapId }
        if (idx < 0) return
        val entry = swaps[idx]
        val effectiveSenderId = entry.senderId ?: if (entry.isSentByMe) uid else entry.mentorId
        if (!canWithdrawPendingSwap(uid, effectiveSenderId, entry.status)) {
            showToast("Only pending requests you sent can be withdrawn")
            return
        }
        if (!inFlightSwapMutationIds.add(swapId)) return
        swaps.removeAt(idx)
        knownSwapIds.remove(swapId)
        knownSwapStatuses.remove(swapId)
        syncBadgeCount()
        backendScope.launch {
            try {
                supabase.deleteSwap(swapId)
                    .onSuccess {
                        if (currentUserId != uid) return@onSuccess
                        if (pendingReceivedSwapsCount == 0) {
                            cancelSystemNotificationForSwaps()
                        }
                        showToast("Swap request withdrawn")
                    }
                    .onFailure {
                        if (currentUserId != uid) return@onFailure
                        val restored = rollbackSwapRemoval(swaps, entry, idx)
                        swaps.clear()
                        swaps.addAll(restored)
                        knownSwapIds.add(entry.id)
                        knownSwapStatuses[entry.id] = entry.status
                        syncBadgeCount()
                        reportBackendError("Withdraw swap", it)
                    }
            } finally {
                inFlightSwapMutationIds.remove(swapId)
            }
        }
    }

    private fun swapPartnerMentor(entry: SwapEntry): Mentor {
        getMentor(entry.mentorId)?.let { return it }
        val partnerName = entry.partnerDisplayName()
        val presetKeys = listOf("avatar_robbie", "avatar_james", "avatar_neha", "avatar_elvin", "avatar_jessamine", "avatar_marcus")
        val avatarKey = presetKeys[(entry.mentorId.hashCode() and 0x7fffffff) % presetKeys.size]
        val skillPart = entry.note.substringBefore(" |").substringBefore(" •").substringBefore("↔").trim()
        return Mentor(
            id = entry.mentorId,
            name = partnerName,
            role = skillPart.ifBlank { "SkillCircle Member" },
            rating = 0f,
            experienceYears = 0,
            likesLabel = "0",
            swapsLabel = "0",
            reviewsCount = 0,
            avatar = drawableForKey(avatarKey),
            phone = "",
            email = "",
            linkedInUrl = "",
            description = "SkillCircle member ready to swap skills.",
            achievements = emptyList(),
            categoryTags = listOf(skillPart.ifBlank { "Skill Swap" })
        )
    }

    fun swapPartnerMentorById(partnerId: String): Mentor? =
        findSwapEntryByPartnerId(swaps, partnerId)?.let { swapPartnerMentor(it) }

    fun openChatWithSwapPartner(entry: SwapEntry) {
        if (entry.mentorId.isBlank()) {
            showToast("Member not found")
            return
        }
        if (isUserBlocked(entry.mentorId)) {
            showToast("Unblock this user before messaging them.")
            return
        }
        openChatWithMentor(swapPartnerMentor(entry))
    }

    fun acceptReceivedSwap(swapId: String) {
        val uid = requireSignedInUser() ?: return
        val idx = swaps.indexOfFirst { it.id == swapId }
        if (idx >= 0) {
            val entry = swaps[idx]
            if (isSwapExpired(entry.status, entry.expiresAt, currentEpochMillis())) {
                expireLocalSwapsAndSync(uid)
                showToast("This swap request has expired.")
                return
            }
            val effectiveSenderId = entry.senderId ?: if (entry.isSentByMe) uid else entry.mentorId
            if (!canAcceptOrDeclineSwap(uid, effectiveSenderId, entry.recipientId, entry.status, entry.counterProposedBy)) {
                showToast("Only the other participant can accept this swap request")
                return
            }
            if (!inFlightSwapMutationIds.add(swapId)) return
            val updated = entry.copy(status = SwapStatus.ACCEPTED)
            knownSwapStatuses[updated.id] = SwapStatus.ACCEPTED
            swaps[idx] = updated
            syncBadgeCount()
            val mentor = swapPartnerMentor(updated)
            backendScope.launch {
                try {
                    supabase.updateSwapStatus(updated.id, SwapStatus.ACCEPTED.name)
                        .onSuccess {
                            if (currentUserId != uid) return@onSuccess
                            refreshProfileStats(uid)
                            if (pendingReceivedSwapsCount == 0) {
                                cancelSystemNotificationForSwaps()
                            }
                            ensureThreadForMentor(mentor)
                            val hist = HistoryItem(
                                id = nextRemoteId("hist", uid),
                                title = "Swap Accepted with ${mentor.name}",
                                subtitle = "${mentor.role} • Ready to message & schedule",
                                dateLabel = "Just now",
                                statusLabel = "Accepted"
                            )
                            historyItems.add(0, hist)
                            supabase.insertHistoryLog(
                                HistoryLogRow(hist.id, uid, hist.title, hist.subtitle, hist.dateLabel, hist.statusLabel)
                            ).onFailure {
                                historyItems.removeAll { h -> h.id == hist.id }
                                reportBackendError("History sync", it)
                            }
                            showToast("Accepted swap with ${mentor.name}!")
                        }
                        .onFailure {
                            if (currentUserId != uid) return@onFailure
                            val rolledBack = rollbackSwapStatus(swaps, entry)
                            swaps.clear()
                            swaps.addAll(rolledBack)
                            knownSwapStatuses[entry.id] = entry.status
                            syncBadgeCount()
                            reportBackendError("Accept swap", it)
                        }
                } finally {
                    inFlightSwapMutationIds.remove(swapId)
                }
            }
        }
    }

    fun declineReceivedSwap(swapId: String) {
        val uid = requireSignedInUser() ?: return
        val idx = swaps.indexOfFirst { it.id == swapId }
        if (idx < 0) return
        val entry = swaps[idx]
        if (isSwapExpired(entry.status, entry.expiresAt, currentEpochMillis())) {
            expireLocalSwapsAndSync(uid)
            showToast("This swap request has expired.")
            return
        }
        val effectiveSenderId = entry.senderId ?: if (entry.isSentByMe) uid else entry.mentorId
        if (!canAcceptOrDeclineSwap(uid, effectiveSenderId, entry.recipientId, entry.status, entry.counterProposedBy)) {
            showToast("Only the other participant can decline this swap request")
            return
        }
        if (!inFlightSwapMutationIds.add(swapId)) return
        val updated = entry.copy(status = SwapStatus.DECLINED)
        knownSwapStatuses[updated.id] = SwapStatus.DECLINED
        swaps[idx] = updated
        syncBadgeCount()
        val partner = swapPartnerMentor(updated)
        backendScope.launch {
            try {
                val res = supabase.updateSwapStatus(updated.id, SwapStatus.DECLINED.name)
                res.onSuccess {
                    if (currentUserId != uid) return@onSuccess
                    if (pendingReceivedSwapsCount == 0) {
                        cancelSystemNotificationForSwaps()
                    }
                    val hist = HistoryItem(
                        id = nextRemoteId("hist", uid),
                        title = "Swap Declined with ${partner.name}",
                        subtitle = "${partner.role} • Request declined",
                        dateLabel = "Just now",
                        statusLabel = "Declined"
                    )
                    historyItems.add(0, hist)
                    supabase.insertHistoryLog(
                        HistoryLogRow(hist.id, uid, hist.title, hist.subtitle, hist.dateLabel, hist.statusLabel)
                    ).onFailure {
                        historyItems.removeAll { h -> h.id == hist.id }
                        reportBackendError("History sync", it)
                    }
                    showToast("Swap request declined")
                }.onFailure {
                    if (currentUserId != uid) return@onFailure
                    val rolledBack = rollbackSwapStatus(swaps, entry)
                    swaps.clear()
                    swaps.addAll(rolledBack)
                    knownSwapStatuses[entry.id] = entry.status
                    syncBadgeCount()
                    reportBackendError("Decline swap", it)
                }
            } finally {
                inFlightSwapMutationIds.remove(swapId)
            }
        }
    }

    fun toggleJoinCommunity(communityId: String) {
        val uid = requireSignedInUser() ?: return
        if (isCatalogReadOnly) {
            showToast("Offline catalog is read-only. Reconnect to join communities.")
            return
        }
        if (!inFlightCommunityIds.add(communityId)) return
        val idx = communities.indexOfFirst { it.id == communityId }
        if (idx < 0) {
            inFlightCommunityIds.remove(communityId)
            return
        }
        val cur = communities[idx]
        val next = cur.copy(joined = !cur.joined)
        communities[idx] = next
        backendScope.launch {
            try {
                supabase.setCommunityMembership(uid, communityId, next.joined)
                    .onSuccess {
                        if (currentUserId != uid) return@onSuccess
                        if (next.joined) {
                            loadCommunityDetail(communityId)
                        } else {
                            clearCommunityPrivateCache(communityId)
                            refreshCommunityPreview(communityId)
                        }
                        showToast(if (next.joined) "Joined ${cur.name}" else "Left ${cur.name}")
                    }
                    .onFailure {
                        if (currentUserId != uid) return@onFailure
                        val rolledBack = rollbackCommunityMembership(communities, cur)
                        communities.clear()
                        communities.addAll(rolledBack)
                        reportBackendError("Community update", it)
                    }
            } finally {
                inFlightCommunityIds.remove(communityId)
            }
        }
    }

    fun createCommunity(name: String, category: String): Boolean {
        val uid = requireSignedInUser() ?: return false
        if (isCatalogReadOnly) {
            showToast("Offline catalog is read-only. Reconnect to create communities.")
            return false
        }
        val trimmed = name.trim()
        validateCommunityName(trimmed, communities.map { it.name })?.let {
            showToast(it)
            return false
        }
        val group = CommunityGroup(
            id = nextRemoteId("comm", uid),
            name = trimmed,
            category = category.uppercase(),
            description = "A SkillCircle collaboration space created to learn and swap $category skills together.",
            memberCountLabel = "1+",
            badgeCountLabel = "New",
            memberAvatars = listOf(
                Res.drawable.avatar_group_1,
                Res.drawable.avatar_group_2,
                Res.drawable.avatar_group_3
            ),
            joined = true,
            createdBy = uid
        )
        communities.add(0, group)
        backendScope.launch {
            val insertRes = supabase.insertCommunity(
                CommunityRow(group.id, group.name, group.category, group.description, group.memberCountLabel, group.badgeCountLabel, uid)
            )
            insertRes.onSuccess {
                if (currentUserId != uid) return@onSuccess
                supabase.setCommunityMembership(uid, group.id, true)
                    .onSuccess {
                        if (currentUserId != uid) return@onSuccess
                        showToast("Community \"$trimmed\" created!")
                    }
                    .onFailure { err ->
                        if (currentUserId != uid) return@onFailure
                        val curIdx = communities.indexOfFirst { it.id == group.id }
                        if (curIdx >= 0) {
                            communities[curIdx] = communities[curIdx].copy(joined = false)
                        }
                        reportBackendError("Community membership", err)
                    }
            }.onFailure { err ->
                if (currentUserId != uid) return@onFailure
                communities.removeAll { it.id == group.id }
                reportBackendError("Create community", err)
            }
        }
        return true
    }

    fun ensureThreadForMentor(mentor: Mentor): String {
        val uid = requireSignedInUser() ?: return ""
        if (mentor.id.isBlank()) {
            showToast("Member not found")
            return ""
        }
        if (isUserBlocked(mentor.id)) {
            showToast("Unblock this user before messaging them.")
            return ""
        }
        val isDirectUser = isUuid(mentor.id) && mentor.id != uid
        val peerId = if (isDirectUser) mentor.id else null
        val canonicalId = if (isDirectUser) {
            canonicalDirectThreadId(uid, mentor.id)
        } else {
            "thread_${uid.take(8)}_${mentor.id}"
        }
        val existing = threads.find {
            it.id == canonicalId ||
                it.mentorId == mentor.id ||
                (isDirectUser && (it.peerId == mentor.id || it.creatorId == mentor.id))
        }
        if (existing != null) return existing.id

        val now = currentTimestampLabel()
        val myDisplayName = userProfile.fullName
        val welcomeMsg = ChatMessage(
            id = nextRemoteId("welcome", uid),
            senderIsMe = false,
            text = "Welcome to SkillCircle! You and ${mentor.name} are now connected to swap skills and schedule classes.",
            timestamp = now,
            isWelcomeBanner = true,
            senderId = uid,
            recipientId = peerId,
            senderName = "SkillCircle"
        )
        knownMessageIds.add(welcomeMsg.id)
        inFlightMessageIds.add(welcomeMsg.id)
        val newThread = ChatThread(
            id = canonicalId,
            mentorId = mentor.id,
            title = mentor.name,
            subtitlePreview = "Start swapping ${mentor.role} skills...",
            timeLabel = now,
            avatar = mentor.avatar,
            isOnline = true,
            hasUnread = false,
            messages = listOf(welcomeMsg),
            creatorId = uid,
            peerId = peerId,
            creatorName = myDisplayName,
            peerName = mentor.name
        )
        threads.add(0, newThread)
        val createJob = backendScope.launch {
            try {
                val threadResult = supabase.ensureChatThread(
                    ChatThreadRow(
                        id = canonicalId,
                        userId = uid,
                        peerId = peerId,
                        mentorId = mentor.id,
                        title = newThread.title,
                        creatorName = myDisplayName,
                        peerName = mentor.name,
                        subtitlePreview = newThread.subtitlePreview,
                        timeLabel = now,
                        avatarKey = keyForDrawable(mentor.avatar),
                        isOnline = true,
                        hasUnread = false,
                        userUnread = false,
                        peerUnread = false
                    )
                )
                threadResult.onFailure { reportBackendError("Chat thread sync", it) }
                if (threadResult.isSuccess) {
                    supabase.upsertChatMessage(
                        ChatMessageRow(
                            id = welcomeMsg.id,
                            threadId = canonicalId,
                            userId = uid,
                            senderId = uid,
                            recipientId = peerId,
                            senderName = "SkillCircle",
                            senderIsMe = false,
                            body = welcomeMsg.text,
                            timestampLabel = now,
                            isWelcomeBanner = true,
                            scheduleInviteState = null
                        )
                    ).onFailure { err ->
                        val curIdx = threads.indexOfFirst { t -> t.id == canonicalId }
                        if (curIdx >= 0) {
                            val cur = threads[curIdx]
                            threads[curIdx] = cur.copy(
                                messages = cur.messages.filterNot { m -> m.id == welcomeMsg.id }
                            )
                        }
                        knownMessageIds.remove(welcomeMsg.id)
                        reportBackendError("Chat message sync", err)
                    }
                } else {
                    threads.removeAll { it.id == canonicalId }
                    knownMessageIds.remove(welcomeMsg.id)
                }
            } finally {
                inFlightMessageIds.remove(welcomeMsg.id)
                pendingThreadCreations.remove(canonicalId)
            }
        }
        pendingThreadCreations[canonicalId] = createJob
        return canonicalId
    }

    fun openChatWithMentor(mentor: Mentor) {
        val threadId = ensureThreadForMentor(mentor)
        if (threadId.isNotEmpty()) {
            navigate(AppRoute.ChatThread(threadId))
        }
    }

    fun markThreadRead(threadId: String) {
        cancelSystemNotificationForThread(threadId)
        val uid = currentUserId ?: return
        val idx = threads.indexOfFirst { it.id == threadId }
        val unreadNotifIds = notifications
            .filter { it.threadId == threadId && it.unread }
            .mapTo(mutableSetOf()) { it.id }
        if (idx >= 0) {
            val thread = threads[idx]
            if (thread.hasUnread) {
                val previousUnread = thread.hasUnread
                threads[idx] = thread.copy(hasUnread = false)
                syncBadgeCount()
                backendScope.launch {
                    supabase.markThreadRead(
                        threadId = thread.id,
                        userId = uid,
                        threadCreatorId = thread.creatorId,
                        threadPeerId = thread.peerId
                    ).onFailure { err ->
                        if (currentUserId != uid) return@onFailure
                        val curIdx = threads.indexOfFirst { t -> t.id == thread.id }
                        if (curIdx >= 0) {
                            threads[curIdx] = threads[curIdx].copy(hasUnread = previousUnread)
                        }
                        for (i in notifications.indices) {
                            if (notifications[i].id in unreadNotifIds) {
                                notifications[i] = notifications[i].copy(unread = true)
                            }
                        }
                        syncBadgeCount()
                        reportBackendError("Mark read", err)
                    }
                }
            }
        }
        if (unreadNotifIds.isNotEmpty()) {
            persistNotificationsRead(unreadNotifIds)
        }
    }

    fun markAllThreadsRead() {
        val uid = requireSignedInUser() ?: return
        val previousUnreadById = threads.associate { it.id to it.hasUnread }
        threads.indices.forEach { i ->
            cancelSystemNotificationForThread(threads[i].id)
            threads[i] = threads[i].copy(hasUnread = false)
        }
        syncBadgeCount()
        backendScope.launch {
            supabase.markAllThreadsRead(uid)
                .onSuccess {
                    if (currentUserId != uid) return@onSuccess
                    showToast("All messages marked as read")
                }
                .onFailure { err ->
                    if (currentUserId != uid) return@onFailure
                    for (i in threads.indices) {
                        val prev = previousUnreadById[threads[i].id]
                        if (prev != null) {
                            threads[i] = threads[i].copy(hasUnread = prev)
                        }
                    }
                    syncBadgeCount()
                    reportBackendError("Mark all read", err)
                }
        }
    }

    fun sendChatMessage(threadId: String, text: String) {
        val uid = requireSignedInUser() ?: return
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        validateTextLength(trimmed, "Message", MAX_MESSAGE_LENGTH, required = true)?.let {
            showToast(it)
            return
        }
        val cleanThreadId = threadId.trim()
        if (cleanThreadId.isEmpty()) {
            showToast("Conversation not found")
            return
        }
        val idx = threads.indexOfFirst { it.id == cleanThreadId }
        if (idx < 0) {
            showToast("Conversation not found")
            return
        }
        val thread = threads[idx]
        val creatorId = thread.creatorId ?: uid
        val peerId = thread.peerId
        if (!canSendChatMessage(uid, creatorId, peerId, uid)) {
            showToast("Only thread participants can send messages")
            return
        }
        val recipientId = resolveChatRecipientId(uid, creatorId, peerId, thread.mentorId)
        if (isPartnerBlocked(recipientId, blockedUserIds.toSet()) || isPartnerBlocked(thread.mentorId, blockedUserIds.toSet())) {
            showToast("Unblock this user before sending messages.")
            return
        }
        val myDisplayName = userProfile.fullName
        val now = currentTimestampLabel()
        val outgoing = ChatMessage(
            id = nextRemoteId("msg", uid),
            senderIsMe = true,
            text = trimmed,
            timestamp = now,
            senderId = uid,
            recipientId = recipientId,
            senderName = myDisplayName
        )
        knownMessageIds.add(outgoing.id)
        inFlightMessageIds.add(outgoing.id)
        val updated = thread.copy(
            messages = thread.messages + outgoing,
            subtitlePreview = trimmed,
            timeLabel = now,
            hasUnread = false
        )
        threads.removeAt(idx)
        threads.add(0, updated)
        syncBadgeCount()
        backendScope.launch {
            try {
                // Ensure the thread row exists before inserting to avoid FK/RLS races
                pendingThreadCreations[updated.id]?.join()
                val msgResult = supabase.upsertChatMessage(
                    ChatMessageRow(
                        id = outgoing.id,
                        threadId = updated.id,
                        userId = uid,
                        senderId = uid,
                        recipientId = recipientId,
                        senderName = myDisplayName,
                        senderIsMe = true,
                        body = outgoing.text,
                        timestampLabel = now,
                        isWelcomeBanner = false,
                        scheduleInviteState = null
                    )
                )
                msgResult.onSuccess {
                    supabase.updateChatThreadAfterMessage(
                        threadId = updated.id,
                        senderId = uid,
                        threadCreatorId = creatorId,
                        threadPeerId = peerId,
                        preview = updated.subtitlePreview,
                        timeLabel = now
                    ).onFailure { reportBackendError("Chat thread update", it) }
                }.onFailure { err ->
                    if (currentUserId != uid) return@onFailure
                    knownMessageIds.remove(outgoing.id)
                    val curIdx = threads.indexOfFirst { t -> t.id == updated.id }
                    if (curIdx >= 0) {
                        threads[curIdx] = rollbackChatMessage(
                            thread = threads[curIdx],
                            messageId = outgoing.id,
                            fallbackPreview = thread.subtitlePreview,
                            fallbackTimeLabel = thread.timeLabel,
                            fallbackHasUnread = thread.hasUnread
                        )
                    }
                    syncBadgeCount()
                    reportBackendError("Send message", err)
                }
            } finally {
                inFlightMessageIds.remove(outgoing.id)
            }
        }
    }

    fun isInviteAcceptanceInFlight(messageId: String): Boolean =
        messageId in inFlightInviteAcceptanceIds

    fun canAcceptScheduleInvite(threadId: String, message: ChatMessage): Boolean {
        val uid = currentUserId ?: return false
        val thread = resolveThreadById(threads, threadId) ?: return false
        return evaluateScheduleInviteAcceptGuard(
            currentUserId = uid,
            message = message,
            threadCreatorId = thread.creatorId ?: uid,
            threadPeerId = thread.peerId,
            inFlightMessageIds = inFlightInviteAcceptanceIds
        ) == ScheduleInviteAcceptGuard.ALLOW
    }

    fun sendScheduleInviteMessage(
        threadId: String,
        scheduleProposal: ScheduleProposal? = null,
        onResult: ((Boolean) -> Unit)? = null
    ) {
        val uid = requireSignedInUser() ?: run {
            onResult?.invoke(false)
            return
        }
        val cleanThreadId = threadId.trim()
        if (cleanThreadId.isEmpty()) {
            showToast("Conversation not found")
            onResult?.invoke(false)
            return
        }
        val idx = threads.indexOfFirst { it.id == cleanThreadId }
        if (idx < 0) {
            showToast("Conversation not found")
            onResult?.invoke(false)
            return
        }
        val thread = threads[idx]
        val creatorId = thread.creatorId ?: uid
        val peerId = thread.peerId
        if (!canSendChatMessage(uid, creatorId, peerId, uid)) {
            showToast("Only thread participants can send invites")
            onResult?.invoke(false)
            return
        }
        val recipientId = resolveChatRecipientId(uid, creatorId, peerId, thread.mentorId)
        if (isPartnerBlocked(recipientId, blockedUserIds.toSet()) || isPartnerBlocked(thread.mentorId, blockedUserIds.toSet())) {
            showToast("Unblock this user before sending messages.")
            return
        }
        if (recipientId.isNullOrBlank()) {
            showToast("Schedule invites can only be sent in a chat with another member")
            onResult?.invoke(false)
            return
        }
        scheduleProposal?.note?.let { note ->
            validateTextLength(note, "Session note", MAX_SWAP_NOTE_LENGTH, required = false)?.let {
                showToast(it)
                onResult?.invoke(false)
                return
            }
        }
        val myDisplayName = userProfile.fullName
        val now = currentTimestampLabel()
        val invite = ChatMessage(
            id = nextRemoteId("invite", uid),
            senderIsMe = true,
            text = scheduleProposal?.note?.takeIf { it.isNotBlank() }
                ?: "Let's find a mutually convenient time to schedule our class and make the most of our shared skills!",
            timestamp = now,
            scheduleInviteState = ScheduleInviteState.PENDING_TAP,
            scheduleProposal = scheduleProposal,
            senderId = uid,
            recipientId = recipientId,
            senderName = myDisplayName
        )
        knownMessageIds.add(invite.id)
        inFlightMessageIds.add(invite.id)
        val updated = thread.copy(
            messages = thread.messages + invite,
            subtitlePreview = "Sent a class schedule invite",
            timeLabel = now
        )
        threads[idx] = updated
        backendScope.launch {
            try {
                pendingThreadCreations[updated.id]?.join()
                val res = supabase.upsertChatMessage(
                    ChatMessageRow(
                        id = invite.id,
                        threadId = updated.id,
                        userId = uid,
                        senderId = uid,
                        recipientId = recipientId,
                        senderName = myDisplayName,
                        senderIsMe = true,
                        body = invite.text,
                        timestampLabel = now,
                        isWelcomeBanner = false,
                        scheduleInviteState = ScheduleInviteState.PENDING_TAP.name,
                        scheduleMonthName = scheduleProposal?.monthName,
                        scheduleDayOfMonth = scheduleProposal?.dayOfMonth,
                        scheduleYear = scheduleProposal?.year,
                        scheduleTimingLabel = scheduleProposal?.timingLabel,
                        scheduleTotalDays = scheduleProposal?.totalDays,
                        scheduleGapDays = scheduleProposal?.gapDays,
                        scheduleNote = scheduleProposal?.note,
                        scheduleTopic = scheduleProposal?.topic
                    )
                )
                res.onSuccess {
                    if (currentUserId != uid) return@onSuccess
                    supabase.updateChatThreadAfterMessage(
                        threadId = updated.id,
                        senderId = uid,
                        threadCreatorId = creatorId,
                        threadPeerId = peerId,
                        preview = updated.subtitlePreview,
                        timeLabel = now
                    ).onFailure { reportBackendError("Schedule invite thread", it) }
                    onResult?.invoke(true)
                }.onFailure { err ->
                    if (currentUserId != uid) return@onFailure
                    knownMessageIds.remove(invite.id)
                    val curIdx = threads.indexOfFirst { t -> t.id == updated.id }
                    if (curIdx >= 0) {
                        threads[curIdx] = rollbackChatMessage(
                            thread = threads[curIdx],
                            messageId = invite.id,
                            fallbackPreview = thread.subtitlePreview,
                            fallbackTimeLabel = thread.timeLabel,
                            fallbackHasUnread = thread.hasUnread
                        )
                    }
                    reportBackendError("Schedule invite", err)
                    onResult?.invoke(false)
                }
            } finally {
                inFlightMessageIds.remove(invite.id)
            }
        }
    }

    fun acceptScheduleInviteInThread(threadId: String, messageId: String) {
        val uid = requireSignedInUser() ?: return
        val idx = threads.indexOfFirst { it.id == threadId }
        if (idx < 0) return
        val thread = threads[idx]
        val invite = thread.messages.firstOrNull { it.id == messageId } ?: return
        val creatorId = thread.creatorId ?: uid
        val peerId = thread.peerId
        val guard = evaluateScheduleInviteAcceptGuard(
            currentUserId = uid,
            message = invite,
            threadCreatorId = creatorId,
            threadPeerId = peerId,
            inFlightMessageIds = inFlightInviteAcceptanceIds
        )
        if (guard != ScheduleInviteAcceptGuard.ALLOW) {
            scheduleInviteAcceptGuardMessage(guard)?.let { showToast(it) }
            return
        }

        val proposal = invite.scheduleProposal
        val monthNames = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        val fallbackMonth = proposal?.monthName ?: monthNames[draftMonthIndex.coerceIn(0, 11)]
        val fallbackDay = proposal?.dayOfMonth ?: draftDayOfMonth
        val fallbackYear = proposal?.year ?: draftYear
        val fallbackTiming = proposal?.timingLabel ?: draftSelectedTiming
        val fallbackTotalDays = proposal?.totalDays ?: draftTotalDays
        val fallbackGapDays = proposal?.gapDays ?: draftGapDays
        val fallbackNote = proposal?.note?.ifBlank { draftNote } ?: draftNote
        val fallbackTopic = proposal?.topic ?: "SkillCircle 1-on-1 Session"
        val now = currentTimestampLabel()

        inFlightInviteAcceptanceIds = inFlightInviteAcceptanceIds + messageId
        backendScope.launch {
            try {
                pendingThreadCreations[thread.id]?.join()
                val res = supabase.acceptScheduleInvite(
                    messageId = messageId,
                    monthName = fallbackMonth,
                    dayOfMonth = fallbackDay,
                    year = fallbackYear,
                    timingLabel = fallbackTiming,
                    totalDays = fallbackTotalDays,
                    gapDays = fallbackGapDays,
                    note = fallbackNote,
                    partnerName = userProfile.fullName,
                    topic = fallbackTopic
                )
                res.onSuccess { rpcResult ->
                    val acceptedActorId = rpcResult.acceptedBy?.takeIf { it.isNotBlank() } ?: uid
                    val acceptedAt = rpcResult.acceptedAt?.takeIf { it.isNotBlank() }
                    val classId = rpcResult.scheduledClassId ?: rpcResult.scheduledClass?.id
                    val curIdx = threads.indexOfFirst { t -> t.id == thread.id }
                    if (curIdx >= 0) {
                        val cur = threads[curIdx]
                        threads[curIdx] = cur.copy(
                            messages = cur.messages.map { m ->
                                if (m.id == messageId) {
                                    m.copy(
                                        scheduleInviteState = ScheduleInviteState.ACCEPTED,
                                        scheduleInviteAcceptedBy = acceptedActorId,
                                        scheduleInviteAcceptedAt = acceptedAt,
                                        scheduledClassId = classId
                                    )
                                } else {
                                    m
                                }
                            },
                            subtitlePreview = "Class schedule accepted!",
                            timeLabel = now,
                            hasUnread = false
                        )
                    }
                    rpcResult.scheduledClass?.let { row ->
                        val resolvedStatus = resolveScheduledClassStatus(row.status, row.completedAt)
                        val otherUserId = if (row.userId == uid) row.partnerId else row.userId
                        val otherName = otherUserId?.let { getMentor(it)?.name }
                        val resolvedDate = resolveScheduledClassDateFromParts(
                            year = row.year,
                            monthName = row.monthName,
                            dayOfMonth = row.dayOfMonth,
                            isoDate = row.classDate
                        )
                        val mappedClass = ScheduledClass(
                            id = row.id,
                            monthName = resolvedDate?.monthName ?: row.monthName,
                            dayOfMonth = resolvedDate?.dayOfMonth ?: row.dayOfMonth,
                            year = resolvedDate?.year ?: row.year,
                            timingLabel = row.timingLabel,
                            totalDays = row.totalDays,
                            gapDays = row.gapDays,
                            note = row.note,
                            partnerName = resolveScheduledClassPartnerName(
                                currentUserId = uid,
                                classUserId = row.userId,
                                classPartnerId = row.partnerId,
                                storedPartnerName = row.partnerName,
                                resolvedOtherUserName = otherName,
                                fallbackThreadTitle = thread.title
                            ),
                            topic = row.topic,
                            userId = row.userId,
                            partnerId = row.partnerId,
                            sourceInviteMessageId = row.sourceInviteMessageId ?: messageId,
                            status = resolvedStatus,
                            completedAt = row.completedAt,
                            classDate = resolvedDate?.toIsoDateString() ?: row.classDate
                        )
                        if (isActiveScheduledClass(mappedClass) &&
                            mappedClass.id !in completedClassIds &&
                            mappedClass.id !in cancelledClassIds &&
                            mappedClass.id !in noShowClassIds
                        ) {
                            val existingClassIdx = scheduledClasses.indexOfFirst { it.id == mappedClass.id }
                            if (existingClassIdx >= 0) {
                                scheduledClasses[existingClassIdx] = mappedClass
                            } else {
                                scheduledClasses.add(0, mappedClass)
                            }
                            val allIdx = allScheduledClasses.indexOfFirst { it.id == mappedClass.id }
                            if (allIdx >= 0) {
                                allScheduledClasses[allIdx] = mappedClass
                            } else {
                                allScheduledClasses.add(0, mappedClass)
                            }
                            syncLocalClassReminders()
                        }
                    }
                    if (notificationsEnabled) {
                        requestNotificationPermissionIfNeeded(force = false)
                    }
                    refreshScheduledClasses(uid)
                    showToast(
                        if (rpcResult.alreadyAccepted) {
                            "This schedule invite was already accepted"
                        } else {
                            "Class confirmed & added to Time Table!"
                        }
                    )
                }.onFailure { err ->
                    reportBackendError("Accept schedule invite", err)
                }
            } finally {
                inFlightInviteAcceptanceIds = inFlightInviteAcceptanceIds - messageId
            }
        }
    }

    fun addCustomScheduledClass(
        monthName: String,
        dayOfMonth: Int,
        year: Int,
        timingLabel: String,
        topic: String,
        partnerName: String = "SkillCircle Session",
        onSuccess: (() -> Unit)? = null
    ) {
        val uid = requireSignedInUser() ?: return
        val resolvedDate = resolveScheduledClassDateFromParts(
            year = year,
            monthName = monthName,
            dayOfMonth = dayOfMonth
        )
        if (resolvedDate == null) {
            showToast("Please choose a valid class date.")
            return
        }
        val cleanTiming = timingLabel.ifBlank { "4:00 - 6:00 pm" }
        validateTextLength(topic, "Topic", MAX_CLASS_TOPIC_LENGTH, required = false)?.let {
            showToast(it)
            return
        }
        validateFutureScheduleProposal(resolvedDate, cleanTiming, currentLocalDate(), currentTimeMinutesOfDay())?.let {
            showToast(it)
            return
        }
        if (hasScheduleConflict(scheduledClasses, resolvedDate, cleanTiming)) {
            showToast(DOUBLE_BOOKING_ERROR_MESSAGE)
            return
        }
        val newClass = ScheduledClass(
            id = nextRemoteId("custom", uid),
            monthName = resolvedDate?.monthName ?: monthName,
            dayOfMonth = resolvedDate?.dayOfMonth ?: dayOfMonth,
            year = resolvedDate?.year ?: year,
            timingLabel = timingLabel.ifBlank { "4:00 - 6:00 pm" },
            totalDays = 1,
            gapDays = 0,
            note = topic,
            partnerName = partnerName,
            topic = topic.ifBlank { "Custom Skill Swap" },
            classDate = resolvedDate?.toIsoDateString()
        )
        scheduledClasses.add(0, newClass)
        allScheduledClasses.add(0, newClass)
        syncLocalClassReminders()
        val syncJob = backendScope.launch {
            try {
                supabase.upsertScheduledClass(
                    ScheduledClassRow(
                        id = newClass.id,
                        userId = uid,
                        partnerId = newClass.partnerId,
                        monthName = newClass.monthName,
                        dayOfMonth = newClass.dayOfMonth,
                        year = newClass.year,
                        timingLabel = newClass.timingLabel,
                        totalDays = newClass.totalDays,
                        gapDays = newClass.gapDays,
                        note = newClass.note,
                        partnerName = newClass.partnerName,
                        topic = newClass.topic,
                        classDate = newClass.classDate
                    )
                ).onSuccess {
                    if (currentUserId != uid) return@onSuccess
                    scheduledClassesMutationSeq += 1
                    syncLocalClassReminders()
                    if (notificationsEnabled) {
                        requestNotificationPermissionIfNeeded(force = false)
                    }
                    showToast("Meeting saved for $dayOfMonth $monthName")
                    onSuccess?.invoke()
                }.onFailure { err ->
                    if (currentUserId != uid) return@onFailure
                    scheduledClassesMutationSeq += 1
                    val rolledBack = rollbackScheduledClass(scheduledClasses, newClass.id)
                    scheduledClasses.clear()
                    scheduledClasses.addAll(rolledBack)
                    allScheduledClasses.removeAll { it.id == newClass.id }
                    cancelLocalClassReminder(newClass.id)
                    scheduledReminderIds.remove(newClass.id)
                    if (isDoubleBookingError(err)) {
                        showToast(DOUBLE_BOOKING_ERROR_MESSAGE)
                    } else {
                        reportBackendError("Save class", err)
                    }
                }
            } finally {
                pendingClassSyncJobs.remove(newClass.id)
            }
        }
        pendingClassSyncJobs[newClass.id] = syncJob
    }

    fun toggleScheduleRecipient(threadId: String) {
        if (threadId in selectedRecipientThreadIds) {
            selectedRecipientThreadIds.remove(threadId)
        } else {
            selectedRecipientThreadIds.add(threadId)
        }
    }

    fun sendScheduledClassToRecipients() {
        val uid = requireSignedInUser() ?: return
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
        val resolvedDraftDate = resolveScheduledClassDateFromParts(
            year = draftYear,
            monthName = mName,
            dayOfMonth = draftDayOfMonth
        )
        if (resolvedDraftDate == null) {
            showToast("Please choose a valid class date.")
            return
        }
        validateTextLength(draftNote, "Session note", MAX_SWAP_NOTE_LENGTH, required = false)?.let {
            showToast(it)
            return
        }
        validateFutureScheduleProposal(
            date = resolvedDraftDate,
            timingLabel = draftSelectedTiming,
            today = currentLocalDate(),
            nowMinutesOfDay = currentTimeMinutesOfDay()
        )?.let {
            showToast(it)
            return
        }
        val proposal = ScheduleProposal(
            monthName = resolvedDraftDate.monthName,
            dayOfMonth = resolvedDraftDate.dayOfMonth,
            year = resolvedDraftDate.year,
            timingLabel = draftSelectedTiming,
            totalDays = draftTotalDays,
            gapDays = draftGapDays,
            note = draftNote,
            topic = "Scheduled Class • $draftTotalDays days (${draftGapDays}d gap)"
        )
        val validRecipients = recipients.filter { tid ->
            val t = threads.find { it.id == tid }
            val partnerUid = t?.let { thread ->
                resolveChatRecipientId(uid, thread.creatorId ?: uid, thread.peerId, thread.mentorId)
            }
            !partnerUid.isNullOrBlank()
        }
        if (validRecipients.isEmpty()) {
            showToast("Schedule invites can only be sent to another SkillCircle member")
            return
        }
        var remaining = validRecipients.size
        var successCount = 0
        validRecipients.forEach { tid ->
            sendScheduleInviteMessage(tid, proposal) { succeeded ->
                if (succeeded) successCount += 1
                remaining -= 1
                if (remaining == 0 && currentUserId == uid && successCount > 0) {
                    val hist = HistoryItem(
                        id = nextRemoteId("hist", uid),
                        title = "Sent class invite for $draftDayOfMonth $mName",
                        subtitle = "$draftSelectedTiming • $successCount recipient(s)",
                        dateLabel = "Just now",
                        statusLabel = "Invited"
                    )
                    historyItems.add(0, hist)
                    backendScope.launch {
                        supabase.insertHistoryLog(
                            HistoryLogRow(hist.id, uid, hist.title, hist.subtitle, hist.dateLabel, hist.statusLabel)
                        ).onFailure {
                            historyItems.removeAll { h -> h.id == hist.id }
                            reportBackendError("History sync", it)
                        }
                    }
                    showToast("Class invite sent to $successCount recipient(s). Waiting for confirmation.")
                    replaceRoot(AppRoute.Home)
                    navigate(AppRoute.TimeTable)
                }
            }
        }
    }

    fun updateLanguage(language: String) {
        val previousLanguage = selectedLanguage
        val previousProfile = userProfile
        val previousAvatarUrl = remoteAvatarUrl
        val previousSecondaryAvatarUrl = remoteSecondaryAvatarUrl
        selectedLanguage = language
        showLanguageDialog = false
        if (currentUserId != null) {
            syncProfileToBackend(
                previousProfile = previousProfile,
                previousLanguage = previousLanguage,
                previousAvatarUrl = previousAvatarUrl,
                previousSecondaryAvatarUrl = previousSecondaryAvatarUrl,
                successMessage = "Language set to $language"
            )
        } else {
            showToast("Language set to $language")
        }
    }

    private fun applyRemoteSkillTaxonomy(remote: List<SkillTaxonomyRow>) {
        if (remote.isEmpty()) return
        val merged = linkedMapOf<String, SkillTaxonomyRow>()
        remote.forEach { row ->
            if (row.id.isNotBlank() && row.name.isNotBlank()) {
                merged[row.id.lowercase()] = row
            }
        }
        skillTaxonomy.forEach { existing ->
            val key = existing.id.lowercase()
            if (key !in merged && existing.isCustom) {
                merged[key] = existing
            }
        }
        skillTaxonomy.clear()
        skillTaxonomy.addAll(
            merged.values.sortedWith(
                compareBy<SkillTaxonomyRow> { it.category.lowercase() }.thenBy { it.name.lowercase() }
            )
        )
        userSkillsRevision += 1
    }

    fun availableSkillCatalogOptions(): List<SkillCatalogOption> =
        skillTaxonomy
            .map { SkillCatalogOption(id = it.id, name = it.name, category = it.category, isCustom = it.isCustom) }
            .sortedWith(compareBy<SkillCatalogOption> { it.category.lowercase() }.thenBy { it.name.lowercase() })

    private fun resolveTaxonomySkill(skillId: String = "", name: String = ""): SkillTaxonomyRow? {
        val cleanId = skillId.trim()
        if (cleanId.isNotEmpty()) {
            skillTaxonomy.firstOrNull { it.id.equals(cleanId, ignoreCase = true) }?.let { return it }
        }
        val cleanName = name.trim()
        if (cleanName.isNotEmpty()) {
            skillTaxonomy.firstOrNull { it.name.equals(cleanName, ignoreCase = true) }?.let { return it }
            skillTaxonomy.firstOrNull { it.id.equals(cleanName, ignoreCase = true) }?.let { return it }
        }
        return null
    }

    private fun structuredEntriesForKind(kind: String): List<TeachSkillEntry> {
        val normalizedKind = if (kind.equals(SKILL_KIND_WANT, ignoreCase = true)) SKILL_KIND_WANT else SKILL_KIND_TEACH
        val fallbackLevel = if (normalizedKind == SKILL_KIND_WANT) "Beginner" else "Intermediate"
        return myUserSkills
            .filter { it.kind.equals(normalizedKind, ignoreCase = true) }
            .map { row ->
                val tax = resolveTaxonomySkill(skillId = row.skillId)
                TeachSkillEntry(
                    name = tax?.name ?: row.skillId,
                    level = normalizeSkillLevel(row.level, fallback = fallbackLevel),
                    skillId = row.skillId,
                    category = tax?.category ?: "Other"
                )
            }
            .sortedWith(compareBy<TeachSkillEntry> { it.category.lowercase() }.thenBy { it.name.lowercase() })
    }

    private fun mirrorUserSkillsToProfileLocally() {
        val teachText = structuredEntriesForKind(SKILL_KIND_TEACH)
            .joinToString(", ") { "${it.name} (${it.level})" }
        val wantText = structuredEntriesForKind(SKILL_KIND_WANT)
            .joinToString(", ") { "${it.name} (${it.level})" }
        val firstTeach = structuredEntriesForKind(SKILL_KIND_TEACH).firstOrNull()?.name.orEmpty()
        userProfile = userProfile.copy(
            skillOwned = teachText,
            achievements = wantText,
            occupation = userProfile.occupation.ifBlank { firstTeach }
        )
    }

    private fun addStructuredUserSkill(
        kind: String,
        name: String,
        level: String,
        skillId: String = "",
        category: String = "Other"
    ): Boolean {
        val normalizedKind = if (kind.equals(SKILL_KIND_WANT, ignoreCase = true)) SKILL_KIND_WANT else SKILL_KIND_TEACH
        val defaultLevel = if (normalizedKind == SKILL_KIND_WANT) "Beginner" else "Intermediate"
        val cleaned = name.trim()
        validateTextLength(cleaned, "Skill name", MAX_SKILL_NAME_LENGTH, required = true)?.let {
            showToast(it)
            return false
        }
        val normalizedLevel = normalizeSkillLevel(level, fallback = defaultLevel)
        val normalizedCategory = normalizeSkillCategory(category)
        val matchedTax = resolveTaxonomySkill(skillId = skillId, name = cleaned)
        val uid = currentUserId

        val previousSkills = myUserSkills.toList()
        val previousProfile = userProfile
        val previousLoaded = hasLoadedUserSkills

        val resolvedTax = matchedTax ?: SkillTaxonomyRow(
            id = skillId.trim().ifBlank { "custom_${slugifySkillId(cleaned)}" },
            name = cleaned,
            category = normalizedCategory,
            isCustom = true,
            status = "pending"
        )
        if (matchedTax == null && skillTaxonomy.none { it.id.equals(resolvedTax.id, ignoreCase = true) || it.name.equals(resolvedTax.name, ignoreCase = true) }) {
            skillTaxonomy.add(resolvedTax)
        }

        val optimisticRow = UserSkillRow(
            userId = uid.orEmpty(),
            skillId = resolvedTax.id,
            kind = normalizedKind,
            level = normalizedLevel
        )
        myUserSkills.removeAll {
            it.skillId.equals(optimisticRow.skillId, ignoreCase = true) &&
                it.kind.equals(normalizedKind, ignoreCase = true)
        }
        myUserSkills.add(optimisticRow)
        hasLoadedUserSkills = true
        userSkillsRevision += 1
        mirrorUserSkillsToProfileLocally()

        if (uid != null) {
            backendScope.launch {
                val finalSkillRow = if (matchedTax != null) {
                    Result.success(matchedTax)
                } else {
                    supabase.suggestSkill(cleaned, normalizedCategory)
                }
                finalSkillRow.onSuccess { canonical ->
                    if (skillTaxonomy.none { it.id.equals(canonical.id, ignoreCase = true) }) {
                        skillTaxonomy.add(canonical)
                    } else {
                        val idx = skillTaxonomy.indexOfFirst { it.id.equals(canonical.id, ignoreCase = true) }
                        if (idx >= 0) skillTaxonomy[idx] = canonical
                    }
                    if (!canonical.id.equals(optimisticRow.skillId, ignoreCase = true)) {
                        skillTaxonomy.removeAll { it.id.equals(optimisticRow.skillId, ignoreCase = true) && it.isCustom }
                        myUserSkills.removeAll {
                            it.skillId.equals(optimisticRow.skillId, ignoreCase = true) &&
                                it.kind.equals(normalizedKind, ignoreCase = true)
                        }
                        myUserSkills.removeAll {
                            it.skillId.equals(canonical.id, ignoreCase = true) &&
                                it.kind.equals(normalizedKind, ignoreCase = true)
                        }
                        myUserSkills.add(
                            UserSkillRow(
                                userId = uid,
                                skillId = canonical.id,
                                kind = normalizedKind,
                                level = normalizedLevel
                            )
                        )
                        userSkillsRevision += 1
                        mirrorUserSkillsToProfileLocally()
                    }
                    supabase.upsertUserSkill(
                        UserSkillRow(
                            userId = uid,
                            skillId = canonical.id,
                            kind = normalizedKind,
                            level = normalizedLevel
                        )
                    ).onFailure { err ->
                        myUserSkills.clear()
                        myUserSkills.addAll(previousSkills)
                        hasLoadedUserSkills = previousLoaded
                        userProfile = previousProfile
                        userSkillsRevision += 1
                        reportBackendError("Saving skill", err)
                    }
                }.onFailure { err ->
                    myUserSkills.clear()
                    myUserSkills.addAll(previousSkills)
                    hasLoadedUserSkills = previousLoaded
                    userProfile = previousProfile
                    userSkillsRevision += 1
                    reportBackendError("Suggesting skill", err)
                }
            }
        }
        return true
    }

    private fun removeStructuredUserSkill(kind: String, name: String, skillId: String = "") {
        val normalizedKind = if (kind.equals(SKILL_KIND_WANT, ignoreCase = true)) SKILL_KIND_WANT else SKILL_KIND_TEACH
        val resolvedId = skillId.trim().ifBlank {
            resolveTaxonomySkill(name = name)?.id.orEmpty()
        }
        val previousSkills = myUserSkills.toList()
        val previousProfile = userProfile
        val removedRows = myUserSkills.filter { row ->
            row.kind.equals(normalizedKind, ignoreCase = true) && (
                (resolvedId.isNotEmpty() && row.skillId.equals(resolvedId, ignoreCase = true)) ||
                    (resolveTaxonomySkill(skillId = row.skillId)?.name.equals(name.trim(), ignoreCase = true))
                )
        }
        myUserSkills.removeAll(removedRows.toSet())
        hasLoadedUserSkills = true
        userSkillsRevision += 1
        mirrorUserSkillsToProfileLocally()

        val uid = currentUserId ?: return
        val idsToDelete = removedRows.map { it.skillId }.ifEmpty { listOfNotNull(resolvedId.takeIf { it.isNotEmpty() }) }
        if (idsToDelete.isEmpty()) return
        backendScope.launch {
            var failedError: Throwable? = null
            idsToDelete.forEach { targetId ->
                supabase.deleteUserSkill(uid, targetId, normalizedKind).onFailure { err ->
                    if (failedError == null) failedError = err
                }
            }
            if (failedError != null) {
                myUserSkills.clear()
                myUserSkills.addAll(previousSkills)
                userProfile = previousProfile
                userSkillsRevision += 1
                reportBackendError("Removing skill", failedError!!)
            }
        }
    }

    fun updateSkillLevel(kind: String, skillId: String, name: String, newLevel: String) {
        addStructuredUserSkill(
            kind = kind,
            name = name,
            level = newLevel,
            skillId = skillId
        )
    }

    fun parsedTeachSkills(): List<TeachSkillEntry> =
        if (hasLoadedUserSkills) {
            structuredEntriesForKind(SKILL_KIND_TEACH)
        } else {
            parseTeachSkillEntries(userProfile.skillOwned, SeedData.skillLevels).map { entry ->
                val tax = resolveTaxonomySkill(name = entry.name)
                entry.copy(skillId = tax?.id.orEmpty(), category = tax?.category.orEmpty())
            }
        }

    fun addTeachSkill(name: String, level: String, skillId: String = "", category: String = "Other"): Boolean =
        addStructuredUserSkill(
            kind = SKILL_KIND_TEACH,
            name = name,
            level = level,
            skillId = skillId,
            category = category
        )

    fun removeTeachSkill(name: String, skillId: String = "") {
        removeStructuredUserSkill(SKILL_KIND_TEACH, name = name, skillId = skillId)
    }

    fun parsedWantSkillEntries(): List<TeachSkillEntry> =
        if (hasLoadedUserSkills) {
            structuredEntriesForKind(SKILL_KIND_WANT)
        } else {
            parseWantSkillList(userProfile.achievements).map { raw ->
                val parsed = parseTeachSkillEntries(raw, SeedData.skillLevels).firstOrNull()
                val name = parsed?.name ?: raw
                val tax = resolveTaxonomySkill(name = name)
                TeachSkillEntry(
                    name = name,
                    level = parsed?.level ?: "Beginner",
                    skillId = tax?.id.orEmpty(),
                    category = tax?.category.orEmpty()
                )
            }
        }

    fun parsedWantSkills(): List<String> =
        parsedWantSkillEntries().map { it.name }

    fun addWantSkill(name: String, level: String = "Beginner", skillId: String = "", category: String = "Other"): Boolean =
        addStructuredUserSkill(
            kind = SKILL_KIND_WANT,
            name = name,
            level = level,
            skillId = skillId,
            category = category
        )

    fun removeWantSkill(name: String, skillId: String = "") {
        removeStructuredUserSkill(SKILL_KIND_WANT, name = name, skillId = skillId)
    }

    fun toggleWantSkill(
        skill: String,
        level: String = "Beginner",
        skillId: String = "",
        category: String = "Other"
    ): Boolean {
        val cleaned = skill.trim()
        if (cleaned.isEmpty()) return false
        val current = parsedWantSkillEntries()
        val existing = current.firstOrNull {
            (skillId.isNotBlank() && it.skillId.equals(skillId, ignoreCase = true)) ||
                it.name.equals(cleaned, ignoreCase = true)
        }
        return if (existing != null) {
            removeWantSkill(name = existing.name, skillId = existing.skillId)
            true
        } else {
            addWantSkill(name = cleaned, level = level, skillId = skillId, category = category)
        }
    }

    fun myAvailabilitySummary(): String =
        formatAvailabilitySummary(
            slots = myAvailabilitySlots.toList(),
            fallbackFreeDays = freeDays.toList(),
            preferredMode = preferredSwapMode
        )

    private fun persistAvailabilityChange(
        previousDays: List<Int>,
        previousSlots: List<AvailabilitySlot>,
        previousMode: String,
        previousStartHour: Int,
        previousEndHour: Int,
        successMessage: String? = null
    ) {
        val uid = currentUserId ?: return
        val nextDays = freeDays.toList()
        val nextSlots = myAvailabilitySlots.toList()
        val nextMode = preferredSwapMode
        availabilityByUserId[uid] = nextSlots
        availabilityRevision += 1
        backendScope.launch {
            val saveRes = supabase.saveAvailabilitySlots(uid, nextSlots, nextMode)
            saveRes.onSuccess {
                if (currentUserId != uid) return@onSuccess
                syncProfileToBackend(
                    previousProfile = userProfile,
                    previousLanguage = selectedLanguage,
                    successMessage = successMessage
                )
            }.onFailure { err ->
                if (currentUserId != uid) return@onFailure
                freeDays.clear()
                freeDays.addAll(previousDays)
                myAvailabilitySlots.clear()
                myAvailabilitySlots.addAll(previousSlots)
                preferredSwapMode = previousMode
                defaultAvailabilityStartHour = previousStartHour
                defaultAvailabilityEndHour = previousEndHour
                availabilityByUserId[uid] = previousSlots
                availabilityRevision += 1
                reportBackendError("Availability", err)
            }
        }
    }

    fun toggleFreeDay(dayIdx: Int) {
        if (dayIdx !in 0..6) return
        val prevDays = freeDays.toList()
        val prevSlots = myAvailabilitySlots.toList()
        val prevMode = preferredSwapMode
        val prevStart = defaultAvailabilityStartHour
        val prevEnd = defaultAvailabilityEndHour
        if (dayIdx in freeDays) {
            freeDays.remove(dayIdx)
            myAvailabilitySlots.removeAll { it.dayOfWeek == dayIdx }
        } else {
            freeDays.add(dayIdx)
            val added = AvailabilitySlot(
                dayOfWeek = dayIdx,
                startHour = defaultAvailabilityStartHour,
                endHour = defaultAvailabilityEndHour,
                mode = normalizeAvailabilityMode(preferredSwapMode)
            )
            myAvailabilitySlots.removeAll { it.dayOfWeek == dayIdx }
            myAvailabilitySlots.add(added)
            myAvailabilitySlots.sortBy { it.dayOfWeek }
        }
        persistAvailabilityChange(prevDays, prevSlots, prevMode, prevStart, prevEnd)
    }

    fun updateAvailabilityTimeRange(startHour: Int, endHour: Int, showSavedToast: Boolean = true) {
        validateAvailabilityTimeRange(startHour, endHour)?.let {
            showToast(it)
            return
        }
        val prevDays = freeDays.toList()
        val prevSlots = myAvailabilitySlots.toList()
        val prevMode = preferredSwapMode
        val prevStart = defaultAvailabilityStartHour
        val prevEnd = defaultAvailabilityEndHour
        defaultAvailabilityStartHour = startHour
        defaultAvailabilityEndHour = endHour
        val updated = buildAvailabilitySlots(
            freeDays = freeDays.toList(),
            mode = preferredSwapMode,
            existingSlots = emptyList(),
            defaultStartHour = startHour,
            defaultEndHour = endHour
        )
        myAvailabilitySlots.clear()
        myAvailabilitySlots.addAll(updated)
        if (currentUserId == null) {
            availabilityRevision += 1
            return
        }
        persistAvailabilityChange(
            previousDays = prevDays,
            previousSlots = prevSlots,
            previousMode = prevMode,
            previousStartHour = prevStart,
            previousEndHour = prevEnd,
            successMessage = if (showSavedToast && freeDays.isNotEmpty()) "Availability updated" else null
        )
    }

    fun updatePreferredSwapMode(mode: String) {
        val cleanMode = normalizeAvailabilityMode(mode)
        val prevDays = freeDays.toList()
        val prevSlots = myAvailabilitySlots.toList()
        val prevMode = preferredSwapMode
        val prevStart = defaultAvailabilityStartHour
        val prevEnd = defaultAvailabilityEndHour
        preferredSwapMode = cleanMode
        val updated = myAvailabilitySlots.map { it.copy(mode = cleanMode) }
        myAvailabilitySlots.clear()
        myAvailabilitySlots.addAll(updated)
        persistAvailabilityChange(prevDays, prevSlots, prevMode, prevStart, prevEnd)
    }

    fun sendSwapProposal(
        mentorId: String,
        learnSkill: String,
        teachSkill: String,
        proposedTime: String,
        mode: String,
        message: String,
        proposedStartAt: String? = null,
        proposedDate: CalendarDate? = null,
        proposedHour24: Int? = null,
        proposedMinute: Int? = null
    ) {
        val uid = requireSignedInUser() ?: return
        if (isCatalogReadOnly) {
            showToast("Offline catalog is read-only. Reconnect to send swap requests.")
            return
        }
        val cleanMentorId = mentorId.trim()
        if (isUserBlocked(cleanMentorId)) {
            showToast("Unblock this user before sending a swap request.")
            return
        }
        val mentor = getMentor(cleanMentorId) ?: swapPartnerMentorById(cleanMentorId)
        if (cleanMentorId.isEmpty() || mentor == null) {
            showToast("Member not found. Cannot send swap request.")
            return
        }
        val recipientId = cleanMentorId.takeIf { isUuid(it) && !it.equals(uid, ignoreCase = true) }
        val guard = evaluateSwapRequestGuard(
            currentUserId = uid,
            targetMentorId = cleanMentorId,
            targetRecipientId = recipientId,
            existingSwaps = swaps,
            availableCredits = timeCredits,
            inFlightTargetIds = inFlightSwapTargetIds
        )
        if (guard != SwapRequestGuard.ALLOW) {
            swapRequestGuardMessage(guard, weeklyRollout.countdownLabel)?.let { showToast(it) }
            return
        }
        val cleanTeach = teachSkill.trim()
        val cleanLearn = learnSkill.trim()
        val cleanTime = proposedTime.trim()
        val cleanMode = mode.trim()
        val cleanMessage = message.trim()
        if (cleanTime.isEmpty() && proposedStartAt.isNullOrBlank()) {
            showToast("Please choose a future date and time.")
            return
        }
        val normalizedStartAt = if (!proposedStartAt.isNullOrBlank()) {
            validateFutureInstantTimestamp(proposedStartAt, currentEpochMillis())?.let {
                showToast(it)
                return
            }
            parseIsoInstantToEpochMillis(proposedStartAt)?.let { formatEpochMillisAsIsoUtc(it) }
        } else {
            null
        }
        val proposedEpochMs = normalizedStartAt?.let(::parseIsoInstantToEpochMillis)
        if (proposedDate != null && proposedHour24 != null && proposedMinute != null) {
            findBookedSwapConflict(
                date = proposedDate,
                hour24 = proposedHour24,
                minute = proposedMinute,
                slotEpochMs = proposedEpochMs,
                myClasses = scheduledClasses,
                mySwaps = swaps,
                recipientBookedSlots = bookedSlotsFor(cleanMentorId)
            )?.let { conflictMessage ->
                showToast(conflictMessage)
                return
            }
        }
        validateTextLength(cleanMessage, "Message", MAX_SWAP_NOTE_LENGTH, required = false)?.let {
            showToast(it)
            return
        }
        val targetKey = cleanMentorId.lowercase()
        inFlightSwapTargetIds.add(targetKey)
        val myDisplayName = userProfile.fullName
        val recipientDisplayName = mentor.name
        val expiresAtIso = formatEpochMillisAsIsoUtc(currentEpochMillis() + DEFAULT_SWAP_EXPIRY_MILLIS)
        val noteText = formatSwapNote(cleanTeach, cleanLearn, cleanTime, cleanMode, cleanMessage)
        val newEntry = SwapEntry(
            id = nextRemoteId("swap", uid),
            mentorId = cleanMentorId,
            isSentByMe = true,
            status = SwapStatus.PENDING,
            note = noteText,
            senderId = uid,
            recipientId = recipientId,
            senderName = myDisplayName,
            recipientName = recipientDisplayName,
            teachSkill = cleanTeach,
            learnSkill = cleanLearn,
            proposedTime = cleanTime,
            mode = cleanMode,
            message = cleanMessage,
            proposedStartAt = normalizedStartAt,
            expiresAt = expiresAtIso
        )
        knownSwapIds.add(newEntry.id)
        knownSwapStatuses[newEntry.id] = newEntry.status
        swaps.add(0, newEntry)
        syncBadgeCount()
        backendScope.launch {
            try {
                val res = supabase.upsertSwap(
                    SwapRequestRow(
                        id = newEntry.id,
                        userId = uid,
                        senderId = uid,
                        recipientId = recipientId,
                        mentorId = cleanMentorId,
                        senderName = myDisplayName,
                        recipientName = recipientDisplayName,
                        teachSkill = cleanTeach,
                        learnSkill = cleanLearn,
                        proposedTime = cleanTime,
                        mode = cleanMode,
                        message = cleanMessage,
                        proposedStartAt = normalizedStartAt,
                        expiresAt = expiresAtIso,
                        isSentByMe = true,
                        status = newEntry.status.name,
                        note = newEntry.note
                    )
                )
                res.onSuccess {
                    if (currentUserId != uid) return@onSuccess
                    val hist = HistoryItem(
                        id = nextRemoteId("hist", uid),
                        title = "Requested: $cleanLearn",
                        subtitle = "${mentor?.name ?: "Mentor"} • $cleanTime ($cleanMode)",
                        dateLabel = "Just now",
                        statusLabel = "Sent"
                    )
                    historyItems.add(0, hist)
                    supabase.insertHistoryLog(
                        HistoryLogRow(hist.id, uid, hist.title, hist.subtitle, hist.dateLabel, hist.statusLabel)
                    ).onFailure {
                        historyItems.removeAll { h -> h.id == hist.id }
                        reportBackendError("History sync", it)
                    }
                    showToast("Swap request sent! Credits update only when a class completes.")
                    replaceRoot(AppRoute.Home)
                    navigate(AppRoute.Swap(SwapTab.SEND))
                }.onFailure {
                    if (currentUserId != uid) return@onFailure
                    val rolledBack = rollbackSwapInsertion(swaps, newEntry.id)
                    swaps.clear()
                    swaps.addAll(rolledBack)
                    knownSwapIds.remove(newEntry.id)
                    knownSwapStatuses.remove(newEntry.id)
                    syncBadgeCount()
                    if (isDoubleBookingError(it)) {
                        showToast(DOUBLE_BOOKING_ERROR_MESSAGE)
                        loadBookedSlotsFor(cleanMentorId)
                    } else {
                        reportBackendError("Swap request", it)
                    }
                }
            } finally {
                inFlightSwapTargetIds.remove(targetKey)
            }
        }
    }

    fun cancelScheduledClass(
        scheduledClass: ScheduledClass,
        reason: String = ""
    ) {
        val uid = requireSignedInUser() ?: return
        if (scheduledClass.id in completedClassIds || scheduledClass.status == ScheduledClassStatus.COMPLETED) {
            showToast("Completed classes cannot be cancelled.")
            return
        }
        if (scheduledClass.id in noShowClassIds || scheduledClass.status == ScheduledClassStatus.NO_SHOW) {
            showToast("No-show classes cannot be cancelled.")
            return
        }
        validateTextLength(reason, "Reason", MAX_REPORT_REASON_LENGTH, required = false)?.let {
            showToast(it)
            return
        }
        if (scheduledClass.id in cancelledClassIds || scheduledClass.status == ScheduledClassStatus.CANCELLED) {
            scheduledClasses.removeAll { it.id == scheduledClass.id }
            return
        }
        backendScope.launch {
            pendingClassSyncJobs[scheduledClass.id]?.join()
            supabase.cancelScheduledClass(scheduledClass.id, reason)
                .onSuccess { result ->
                    if (currentUserId != uid) return@onSuccess
                    cancelledClassIds.add(scheduledClass.id)
                    userConfirmedClassIds.remove(scheduledClass.id)
                    partnerConfirmedClassIds.remove(scheduledClass.id)
                    firstConfirmedAtByClassId.remove(scheduledClass.id)
                    scheduledClasses.removeAll { it.id == scheduledClass.id }
                    cancelLocalClassReminder(scheduledClass.id)
                    scheduledReminderIds.remove(scheduledClass.id)
                    val allIdx = allScheduledClasses.indexOfFirst { it.id == scheduledClass.id }
                    if (allIdx >= 0) {
                        allScheduledClasses[allIdx] = allScheduledClasses[allIdx].copy(
                            status = ScheduledClassStatus.CANCELLED,
                            cancelReason = result.cancelReason.ifBlank { reason.trim() },
                            cancelledBy = uid,
                            userConfirmedCompletion = false,
                            partnerConfirmedCompletion = false,
                            firstConfirmedAt = null
                        )
                    }
                    if (rateSheetClass?.id == scheduledClass.id) rateSheetClass = null
                    scheduledClassesMutationSeq += 1
                    refreshScheduledClasses(uid)
                    refreshNotifications(uid)
                    showToast("Class cancelled.")
                }
                .onFailure { err ->
                    refreshScheduledClasses(uid)
                    reportBackendError("Cancel class", err)
                }
        }
    }

    fun reportNoShowClass(
        scheduledClass: ScheduledClass,
        reason: String = ""
    ) {
        val uid = requireSignedInUser() ?: return
        if (scheduledClass.partnerId.isNullOrBlank()) {
            showToast("No-show can only be reported on peer sessions.")
            return
        }
        if (scheduledClass.id in completedClassIds || scheduledClass.status == ScheduledClassStatus.COMPLETED) {
            showToast("Completed classes cannot be marked as no-show.")
            return
        }
        if (scheduledClass.id in cancelledClassIds || scheduledClass.status == ScheduledClassStatus.CANCELLED) {
            showToast("Cancelled classes cannot be marked as no-show.")
            return
        }
        if (scheduledClass.id in noShowClassIds || scheduledClass.status == ScheduledClassStatus.NO_SHOW) {
            scheduledClasses.removeAll { it.id == scheduledClass.id }
            return
        }
        validateTextLength(reason, "Reason", MAX_REPORT_REASON_LENGTH, required = false)?.let {
            showToast(it)
            return
        }
        backendScope.launch {
            pendingClassSyncJobs[scheduledClass.id]?.join()
            supabase.reportNoShowClass(scheduledClass.id, reason)
                .onSuccess { result ->
                    if (currentUserId != uid) return@onSuccess
                    noShowClassIds.add(scheduledClass.id)
                    userConfirmedClassIds.remove(scheduledClass.id)
                    partnerConfirmedClassIds.remove(scheduledClass.id)
                    firstConfirmedAtByClassId.remove(scheduledClass.id)
                    scheduledClasses.removeAll { it.id == scheduledClass.id }
                    cancelLocalClassReminder(scheduledClass.id)
                    scheduledReminderIds.remove(scheduledClass.id)
                    val allIdx = allScheduledClasses.indexOfFirst { it.id == scheduledClass.id }
                    if (allIdx >= 0) {
                        allScheduledClasses[allIdx] = allScheduledClasses[allIdx].copy(
                            status = ScheduledClassStatus.NO_SHOW,
                            noShowReason = result.noShowReason.ifBlank { reason.trim() },
                            noShowReportedBy = uid,
                            userConfirmedCompletion = false,
                            partnerConfirmedCompletion = false,
                            firstConfirmedAt = null
                        )
                    }
                    if (rateSheetClass?.id == scheduledClass.id) rateSheetClass = null
                    scheduledClassesMutationSeq += 1
                    refreshScheduledClasses(uid)
                    refreshNotifications(uid)
                    showToast("No-show reported. No credit moved.")
                }
                .onFailure { err ->
                    refreshScheduledClasses(uid)
                    reportBackendError("Report no-show", err)
                }
        }
    }

    fun completeClassWithRating(
        scheduledClass: ScheduledClass,
        stars: Int,
        tags: Set<String>,
        review: String
    ) {
        val uid = requireSignedInUser() ?: return
        validateTextLength(review, "Review", MAX_REVIEW_LENGTH, required = false)?.let {
            showToast(it)
            return
        }
        val firstConfirmed = firstConfirmedAtByClassId[scheduledClass.id] ?: scheduledClass.firstConfirmedAt
        val nowMs = currentEpochMillis()
        clockNowMs = nowMs
        val guard = evaluateClassCompletionGuard(
            scheduledClass = scheduledClass,
            completedClassIds = completedClassIds,
            cancelledClassIds = cancelledClassIds,
            creditedClassIds = extractCreditedClassIds(creditLedger),
            userConfirmedClassIds = userConfirmedClassIds,
            inFlightClassIds = inFlightClassCompletionIds,
            noShowClassIds = noShowClassIds,
            firstConfirmedAtIso = firstConfirmed,
            nowEpochMillis = nowMs
        )
        rateSheetClass = null
        when (guard) {
            ClassCompletionGuard.IN_FLIGHT -> return
            ClassCompletionGuard.CANCELLED -> {
                scheduledClasses.removeAll { it.id == scheduledClass.id }
                showToast("Cancelled classes cannot be completed.")
                return
            }
            ClassCompletionGuard.NO_SHOW -> {
                scheduledClasses.removeAll { it.id == scheduledClass.id }
                showToast("No-show classes cannot be completed.")
                return
            }
            ClassCompletionGuard.ALREADY_COMPLETED -> {
                completedClassIds.add(scheduledClass.id)
                scheduledClasses.removeAll { it.id == scheduledClass.id }
                showToast("This class completion was already confirmed.")
                return
            }
            ClassCompletionGuard.AWAITING_PARTNER -> {
                showToast("Waiting for your partner to confirm (auto-confirms after 48h).")
                return
            }
            ClassCompletionGuard.ALLOW -> Unit
        }
        val idempotencyKey = classCompletionIdempotencyKey(scheduledClass.id, uid)
        inFlightClassCompletionIds.add(scheduledClass.id)
        backendScope.launch {
            try {
                pendingClassSyncJobs[scheduledClass.id]?.join()
                supabase.confirmClassCompletion(
                    classId = scheduledClass.id,
                    stars = stars.coerceIn(1, 5),
                    tags = tags.toList(),
                    review = review,
                    idempotencyKey = idempotencyKey
                ).onSuccess { result ->
                    if (currentUserId != uid) return@onSuccess
                    val serverStatus = result.classStatus?.trim()?.lowercase()
                    when {
                        serverStatus == ScheduledClassStatus.CANCELLED.wireValue -> {
                            cancelledClassIds.add(scheduledClass.id)
                            scheduledClasses.removeAll { it.id == scheduledClass.id }
                            cancelLocalClassReminder(scheduledClass.id)
                            scheduledReminderIds.remove(scheduledClass.id)
                            showToast("Cancelled classes cannot be completed.")
                        }
                        serverStatus == ScheduledClassStatus.NO_SHOW.wireValue -> {
                            noShowClassIds.add(scheduledClass.id)
                            scheduledClasses.removeAll { it.id == scheduledClass.id }
                            cancelLocalClassReminder(scheduledClass.id)
                            scheduledReminderIds.remove(scheduledClass.id)
                            showToast("No-show classes cannot be completed.")
                        }
                        result.awaitingPartnerConfirmation -> {
                            userConfirmedClassIds.add(scheduledClass.id)
                            val confirmTs = firstConfirmedAtByClassId[scheduledClass.id]
                                ?: formatEpochMillisAsIsoUtc(currentEpochMillis())
                            firstConfirmedAtByClassId[scheduledClass.id] = confirmTs
                            val allIdx = allScheduledClasses.indexOfFirst { it.id == scheduledClass.id }
                            if (allIdx >= 0) {
                                allScheduledClasses[allIdx] = allScheduledClasses[allIdx].copy(
                                    userConfirmedCompletion = true,
                                    firstConfirmedAt = confirmTs
                                )
                            }
                            val activeIdx = scheduledClasses.indexOfFirst { it.id == scheduledClass.id }
                            if (activeIdx >= 0) {
                                scheduledClasses[activeIdx] = scheduledClasses[activeIdx].copy(
                                    userConfirmedCompletion = true,
                                    firstConfirmedAt = confirmTs
                                )
                            }
                            refreshNotifications(uid)
                            scheduledClass.partnerId?.let { loadReviewsFor(it) }
                            showToast(
                                if (result.duplicate) {
                                    "Waiting for your partner to confirm (auto-confirms after 48h)."
                                } else {
                                    "Rating saved! Credit unlocks once both confirm or after 48h."
                                }
                            )
                        }
                        result.duplicate -> {
                            completedClassIds.add(scheduledClass.id)
                            scheduledClasses.removeAll { it.id == scheduledClass.id }
                            cancelLocalClassReminder(scheduledClass.id)
                            scheduledReminderIds.remove(scheduledClass.id)
                            showToast("This class completion was already confirmed.")
                        }
                        result.applied -> {
                            completedClassIds.add(scheduledClass.id)
                            scheduledClasses.removeAll { it.id == scheduledClass.id }
                            cancelLocalClassReminder(scheduledClass.id)
                            scheduledReminderIds.remove(scheduledClass.id)
                            refreshProfileStats(uid)
                            loadReviewsFor(uid)
                            scheduledClass.partnerId?.let { loadReviewsFor(it) }
                            refreshNotifications(uid)
                            showToast("Thanks for rating! +${result.amountAdded} credit added.")
                        }
                        else -> {
                            if (serverStatus == ScheduledClassStatus.COMPLETED.wireValue) {
                                completedClassIds.add(scheduledClass.id)
                                refreshProfileStats(uid)
                                loadReviewsFor(uid)
                                scheduledClass.partnerId?.let { loadReviewsFor(it) }
                            }
                            scheduledClasses.removeAll { it.id == scheduledClass.id }
                            cancelLocalClassReminder(scheduledClass.id)
                            scheduledReminderIds.remove(scheduledClass.id)
                            showToast("Thanks for rating!")
                        }
                    }
                    scheduledClassesMutationSeq += 1
                    refreshWalletFromServer(uid)
                    refreshScheduledClasses(uid)
                }.onFailure { err ->
                    refreshScheduledClasses(uid)
                    reportBackendError("Complete class", err)
                }
            } finally {
                inFlightClassCompletionIds.remove(scheduledClass.id)
            }
        }
    }

    private fun refreshWorkshops(uid: String) {
        backendScope.launch {
            val remoteWorkshops = supabase.fetchWorkshops()
            if (currentUserId != uid || remoteWorkshops.isEmpty()) return@launch
            val joinedSet = runCatching { supabase.fetchJoinedWorkshopIds(uid) }
                .getOrElse { workshops.filter { w -> w.joined }.mapTo(mutableSetOf()) { w -> w.id } }
            val waitlistedSet = runCatching { supabase.fetchWaitlistedWorkshopIds(uid) }
                .getOrElse { workshops.filter { w -> w.waitlisted }.mapTo(mutableSetOf()) { w -> w.id } }
            if (currentUserId != uid) return@launch
            workshops.clear()
            workshops.addAll(
                remoteWorkshops.map { w ->
                    val isJoined = w.id in joinedSet
                    WorkshopItem(
                        id = w.id,
                        title = w.title,
                        host = w.hostName,
                        dateTime = w.dateTimeLabel,
                        location = w.location,
                        filledSeats = w.filledSeats.coerceIn(0, w.totalSeats.coerceAtLeast(1)),
                        totalSeats = w.totalSeats.coerceAtLeast(1),
                        toneIndex = w.toneIndex,
                        joined = isJoined,
                        waitlisted = !isJoined && w.id in waitlistedSet,
                        waitlistCount = w.waitlistCount.coerceAtLeast(0),
                        creditCost = w.creditCost.coerceAtLeast(0),
                        hostId = w.hostId,
                        communityId = w.communityId
                    )
                }
            )
        }
    }

    fun toggleJoinWorkshop(workshopId: String) {
        val uid = requireSignedInUser() ?: return
        if (isCatalogReadOnly) {
            showToast("Offline catalog is read-only. Reconnect to join workshops.")
            return
        }
        val idx = workshops.indexOfFirst { it.id == workshopId }
        if (idx < 0) return
        val w = workshops[idx]
        val action = resolveWorkshopAction(w, timeCredits, uid)
        when (action) {
            WorkshopAction.HOST_MANAGE -> {
                showToast("You're hosting this workshop.")
                return
            }
            WorkshopAction.JOIN_WAITLIST -> {
                toggleWorkshopWaitlist(workshopId, join = true)
                return
            }
            WorkshopAction.LEAVE_WAITLIST -> {
                toggleWorkshopWaitlist(workshopId, join = false)
                return
            }
            WorkshopAction.INSUFFICIENT_CREDITS -> {
                workshopJoinGuardMessage(WorkshopJoinGuard.INSUFFICIENT_CREDITS, w.creditCost)?.let { showToast(it) }
                return
            }
            WorkshopAction.JOIN, WorkshopAction.LEAVE -> Unit
        }
        if (!pendingWorkshopIds.add(workshopId)) return
        val joining = action == WorkshopAction.JOIN
        backendScope.launch {
            try {
                val rpcResult = if (joining) {
                    supabase.joinWorkshopCredit(
                        workshopId = w.id,
                        title = "Workshop: ${w.title}",
                        subtitle = "${w.host} · ${w.dateTime}"
                    )
                } else {
                    supabase.leaveWorkshopCredit(
                        workshopId = w.id,
                        title = "Workshop: ${w.title}"
                    )
                }
                rpcResult.onSuccess { result ->
                    if (currentUserId != uid) return@onSuccess
                    val curIdx = workshops.indexOfFirst { it.id == workshopId }
                    if (curIdx >= 0) {
                        workshops[curIdx] = resolveWorkshopAfterToggle(
                            current = workshops[curIdx],
                            joining = joining,
                            applied = result.applied,
                            duplicate = result.duplicate,
                            serverFilledSeats = result.filledSeats,
                            serverTotalSeats = result.totalSeats,
                            serverWaitlistCount = result.waitlistCount
                        )
                    }
                    refreshWalletFromServer(uid)
                    refreshNotifications(uid)
                    if (result.filledSeats == null) {
                        refreshWorkshops(uid)
                    }
                    when {
                        joining && result.applied -> showToast("Joined workshop: ${w.title}")
                        joining && result.duplicate -> showToast("Already joined: ${w.title}")
                        !joining && result.applied -> {
                            val notified = result.waitlistedNotified ?: 0
                            if (notified > 0) {
                                showToast("Left ${w.title} · Waitlist notified")
                            } else {
                                showToast("Left ${w.title}")
                            }
                        }
                        !joining && result.duplicate -> showToast("You're not registered for ${w.title}")
                    }
                }.onFailure { err ->
                    refreshWalletFromServer(uid)
                    refreshWorkshops(uid)
                    reportBackendError(if (joining) "Join workshop" else "Leave workshop", err)
                }
            } finally {
                pendingWorkshopIds.remove(workshopId)
            }
        }
    }

    fun toggleWorkshopWaitlist(workshopId: String, join: Boolean) {
        val uid = requireSignedInUser() ?: return
        if (isCatalogReadOnly) {
            showToast("Offline catalog is read-only. Reconnect to update waitlist.")
            return
        }
        if (!pendingWorkshopIds.add(workshopId)) return
        val idx = workshops.indexOfFirst { it.id == workshopId }
        if (idx < 0) {
            pendingWorkshopIds.remove(workshopId)
            return
        }
        val w = workshops[idx]
        backendScope.launch {
            try {
                val rpcResult = if (join) {
                    supabase.joinWorkshopWaitlist(w.id)
                } else {
                    supabase.leaveWorkshopWaitlist(w.id)
                }
                rpcResult.onSuccess { result ->
                    if (currentUserId != uid) return@onSuccess
                    val curIdx = workshops.indexOfFirst { it.id == workshopId }
                    if (curIdx >= 0) {
                        workshops[curIdx] = resolveWorkshopAfterWaitlistToggle(
                            current = workshops[curIdx],
                            waitlisted = result.waitlisted,
                            serverFilledSeats = result.filledSeats,
                            serverTotalSeats = result.totalSeats,
                            serverWaitlistCount = result.waitlistCount
                        )
                    }
                    when {
                        join && result.waitlisted -> {
                            val posLabel = result.waitlistPosition?.let { " (#$it)" }.orEmpty()
                            showToast("Added to waitlist$posLabel for ${w.title}")
                        }
                        !join && !result.waitlisted -> showToast("Removed from waitlist for ${w.title}")
                    }
                }.onFailure { err ->
                    refreshWorkshops(uid)
                    reportBackendError(if (join) "Join waitlist" else "Leave waitlist", err)
                }
            } finally {
                pendingWorkshopIds.remove(workshopId)
            }
        }
    }

    fun loadWorkshopAttendees(workshopId: String) {
        val uid = requireSignedInUser() ?: return
        if (isCatalogReadOnly) {
            workshopAttendeesWorkshopId = workshopId
            workshopAttendees.clear()
            workshopAttendeesError = "Reconnect to view live attendees."
            isLoadingWorkshopAttendees = false
            return
        }
        workshopAttendeesWorkshopId = workshopId
        workshopAttendees.clear()
        workshopAttendeesError = null
        isLoadingWorkshopAttendees = true
        backendScope.launch {
            supabase.fetchWorkshopAttendees(workshopId)
                .onSuccess { rows ->
                    if (currentUserId != uid || workshopAttendeesWorkshopId != workshopId) return@onSuccess
                    workshopAttendees.clear()
                    workshopAttendees.addAll(
                        rows.map { row ->
                            val fullName = listOf(row.firstName, row.lastName)
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                                .joinToString(" ")
                                .ifBlank { row.username.ifBlank { "Member" } }
                            WorkshopAttendeeItem(
                                userId = row.userId,
                                name = fullName,
                                username = row.username,
                                occupation = row.occupation,
                                avatarUrl = row.avatarUrl,
                                status = row.status,
                                waitlistPosition = row.waitlistPosition,
                                updatedAt = row.updatedAt.orEmpty()
                            )
                        }
                    )
                    isLoadingWorkshopAttendees = false
                }
                .onFailure { err ->
                    if (currentUserId != uid || workshopAttendeesWorkshopId != workshopId) return@onFailure
                    workshopAttendeesError = err.message ?: "Unable to load attendees."
                    isLoadingWorkshopAttendees = false
                    reportBackendError("Load attendees", err)
                }
        }
    }

    fun clearWorkshopAttendees() {
        workshopAttendeesWorkshopId = null
        workshopAttendees.clear()
        workshopAttendeesError = null
        isLoadingWorkshopAttendees = false
    }

    private fun persistNotificationsRead(ids: Collection<String>) {
        val targetIds = ids.filter { it.isNotBlank() }.toSet()
        if (targetIds.isEmpty()) return
        val previousUnreadById = notifications
            .filter { it.id in targetIds }
            .associate { it.id to it.unread }
        val newlyReadCount = previousUnreadById.values.count { it }
        if (newlyReadCount == 0) return
        val previousServerCount = serverUnreadNotificationsCount
        notificationsMutationSeq += 1
        for (i in notifications.indices) {
            val n = notifications[i]
            if (n.id in targetIds && n.unread) {
                notifications[i] = n.copy(unread = false)
            }
        }
        serverUnreadNotificationsCount = previousServerCount?.let { (it - newlyReadCount).coerceAtLeast(0) }
        syncBadgeCount()
        val uid = currentUserId ?: return
        backendScope.launch {
            supabase.markNotificationsRead(targetIds, uid)
                .onSuccess {
                    if (currentUserId != uid) return@onSuccess
                    refreshUnreadNotificationCount(uid)
                }
                .onFailure { err ->
                    if (currentUserId != uid) return@onFailure
                    val restored = rollbackNotificationReadState(notifications.toList(), previousUnreadById)
                    notifications.clear()
                    notifications.addAll(restored)
                    serverUnreadNotificationsCount = previousServerCount
                    syncBadgeCount()
                    reportBackendError("Mark notification read", err)
                }
        }
    }

    fun markAllNotificationsRead() {
        val uid = currentUserId
        if (uid == null) {
            showToast("Sign in to manage notifications.")
            return
        }
        cancelSystemNotificationForSwaps()
        val previousUnreadById = notifications.associate { it.id to it.unread }
        val previousServerCount = serverUnreadNotificationsCount
        notificationsMutationSeq += 1
        for (i in notifications.indices) {
            if (notifications[i].unread) {
                notifications[i] = notifications[i].copy(unread = false)
            }
        }
        serverUnreadNotificationsCount = 0
        syncBadgeCount()
        backendScope.launch {
            supabase.markAllNotificationsRead(uid)
                .onSuccess {
                    if (currentUserId != uid) return@onSuccess
                    refreshUnreadNotificationCount(uid)
                    showToast("All notifications marked read")
                }
                .onFailure { err ->
                    if (currentUserId != uid) return@onFailure
                    val restored = rollbackNotificationReadState(notifications.toList(), previousUnreadById)
                    notifications.clear()
                    notifications.addAll(restored)
                    serverUnreadNotificationsCount = previousServerCount
                    syncBadgeCount()
                    reportBackendError("Mark notifications read", err)
                }
        }
    }

    fun markNotificationRead(notificationId: String) {
        val idx = notifications.indexOfFirst { it.id == notificationId }
        if (idx >= 0 && notifications[idx].unread) {
            persistNotificationsRead(listOf(notificationId))
        }
    }

    fun refreshNotifications() {
        val uid = currentUserId ?: return
        dispatchDueClassRemindersAndRefresh(uid)
        refreshNotifications(uid, showLoading = true)
    }

    private fun dispatchDueClassRemindersAndRefresh(uid: String) {
        backendScope.launch {
            val dispatched = supabase.dispatchDueClassReminders(60)
            if (dispatched > 0 && currentUserId == uid) {
                refreshNotifications(uid)
            }
        }
    }

    private fun refreshUnreadNotificationCount(uid: String) {
        val startedSeq = notificationsMutationSeq
        backendScope.launch {
            supabase.fetchUnreadNotificationCount(uid)
                .onSuccess { count ->
                    if (currentUserId != uid || notificationsMutationSeq != startedSeq) return@onSuccess
                    serverUnreadNotificationsCount = count.coerceAtLeast(0)
                    syncBadgeCount()
                }
        }
    }

    private fun refreshNotifications(uid: String, showLoading: Boolean = false) {
        val startedSeq = notificationsMutationSeq
        if (showLoading || !hasSyncedNotifications) {
            isLoadingNotifications = true
            notificationsError = null
        }
        backendScope.launch {
            val listResult = supabase.fetchNotificationsResult(uid)
            val countResult = supabase.fetchUnreadNotificationCount(uid)
            listResult
                .onSuccess { remoteNotifs ->
                    if (currentUserId != uid || notificationsMutationSeq != startedSeq) return@onSuccess
                    val today = currentLocalDate()
                    val currentSwaps = swaps.toList()
                    notifications.clear()
                    notifications.addAll(
                        remoteNotifs.map { row ->
                            mapBackendNotificationToUi(
                                id = row.id,
                                type = row.type,
                                title = row.title,
                                body = row.body,
                                relatedId = row.relatedId,
                                isRead = row.isRead,
                                createdAt = row.createdAt,
                                today = today,
                                toLocalDateTime = ::epochMillisToLocalDateTime,
                                swaps = currentSwaps
                            )
                        }
                    )
                    serverUnreadNotificationsCount = countResult.getOrNull()?.coerceAtLeast(0)
                        ?: remoteNotifs.count { !it.isRead }
                    hasSyncedNotifications = true
                    isLoadingNotifications = false
                    notificationsError = null
                    syncBadgeCount()
                }
                .onFailure { err ->
                    if (currentUserId != uid || notificationsMutationSeq != startedSeq) return@onFailure
                    isLoadingNotifications = false
                    notificationsError = friendlyBackendError(err)
                }
        }
    }

    private fun mapReportRowToAdminItem(r: ReportRow): AdminReportItem {
        val normalizedStatus = normalizeReportStatus(r.status)
        val displayName = r.reportedName.ifBlank { "Member" }
        val initials = displayName.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "US" }
        return AdminReportItem(
            id = r.id,
            initials = initials,
            name = displayName,
            reason = r.reason,
            resolved = !isReportOpen(normalizedStatus),
            details = r.details,
            status = normalizedStatus,
            resolutionNote = r.resolutionNote,
            reportedUserId = r.reportedUserId,
            reporterId = r.reporterId,
            resolvedBy = r.resolvedBy,
            resolvedAt = r.resolvedAt,
            createdAt = r.createdAt.orEmpty()
        )
    }

    fun refreshAdminReports() {
        val uid = currentUserId ?: return
        if (!isAdmin) return
        if (isLoadingAdminReports) return
        isLoadingAdminReports = true
        adminReportsError = null
        backendScope.launch {
            try {
                supabase.fetchAdminReports()
                    .onSuccess { reports ->
                        if (currentUserId != uid) return@onSuccess
                        adminReports.clear()
                        adminReports.addAll(reports.map(::mapReportRowToAdminItem))
                        adminReportsError = null
                    }
                    .onFailure { err ->
                        if (currentUserId != uid) return@onFailure
                        adminReportsError = friendlyBackendError(err)
                    }
            } finally {
                if (currentUserId == uid) {
                    isLoadingAdminReports = false
                }
            }
        }
    }

    fun resolveAdminReport(
        reportId: String,
        status: String = REPORT_STATUS_REVIEWED,
        note: String = ""
    ) {
        if (!isAdmin) {
            showToast("Admin access is restricted.")
            return
        }
        val cleanStatus = normalizeReportStatus(status)
        val cleanNote = note.trim()
        val idx = adminReports.indexOfFirst { it.id == reportId }
        if (idx >= 0) {
            val prev = adminReports[idx]
            adminReports[idx] = prev.copy(
                resolved = !isReportOpen(cleanStatus),
                status = cleanStatus,
                resolutionNote = cleanNote
            )
            backendScope.launch {
                supabase.resolveReport(reportId, status = cleanStatus, note = cleanNote)
                    .onSuccess { updatedRow ->
                        val cur = adminReports.indexOfFirst { r -> r.id == reportId }
                        if (cur >= 0) {
                            adminReports[cur] = mapReportRowToAdminItem(updatedRow)
                        }
                        val label = if (cleanStatus == REPORT_STATUS_DISMISSED) "dismissed" else "reviewed"
                        showToast("Report marked $label.")
                    }
                    .onFailure {
                        val cur = adminReports.indexOfFirst { r -> r.id == reportId }
                        if (cur >= 0) adminReports[cur] = prev
                        reportBackendError("Resolve report", it)
                    }
            }
        }
    }

    // ==================== NEW FEATURE ACTIONS (#31, #44, #55–#71) ====================

    private fun refreshBlockedUsers(uid: String) {
        backendScope.launch {
            supabase.fetchBlockedUsers(uid)
                .onSuccess { rows ->
                    if (currentUserId != uid) return@onSuccess
                    val existingNames = blockedUsers.associateBy { it.userId }
                    val mapped = rows.map { row ->
                        val fallback = existingNames[row.blockedUserId]?.name
                            ?.takeIf { it.isNotBlank() && !it.startsWith("Blocked member") }
                            ?: getMentor(row.blockedUserId)?.name
                            ?: swapPartnerMentorById(row.blockedUserId)?.name
                            ?: threads.firstOrNull { it.mentorId == row.blockedUserId || it.peerId == row.blockedUserId }?.title
                            .orEmpty()
                        BlockedUserItem(
                            userId = row.blockedUserId,
                            name = formatBlockedUserDisplayName(
                                userId = row.blockedUserId,
                                firstName = row.firstName,
                                lastName = row.lastName,
                                username = row.username,
                                fallbackName = fallback
                            ),
                            username = normalizeUsername(row.username),
                            createdAt = row.createdAt.orEmpty()
                        )
                    }
                    blockedUsers.clear()
                    blockedUsers.addAll(mapped.distinctBy { it.userId })
                    blockedUserIds.clear()
                    blockedUserIds.addAll(mapped.map { it.userId }.distinct())
                    syncBadgeCount()
                }
        }
    }

    private fun refreshSecondaryFeatures(uid: String) {
        dispatchDueClassRemindersAndRefresh(uid)
        refreshNotifications(uid)
        refreshBlockedUsers(uid)
        refreshWorkshops(uid)
        backendScope.launch {
            val rows = supabase.fetchCourseProgressRows(uid)
            val counts = supabase.fetchCourseEnrollmentCounts()
            if (currentUserId == uid) {
                completedCourseLessons.clear()
                enrolledCourseIds.clear()
                rows.forEach { row ->
                    completedCourseLessons[row.courseId] = row.completedLessons.toSet()
                    if (row.enrolled) {
                        enrolledCourseIds.add(row.courseId)
                    }
                }
                if (counts.isNotEmpty()) {
                    courseEnrollmentCounts.clear()
                    courseEnrollmentCounts.putAll(counts)
                    for (i in courses.indices) {
                        val c = courses[i]
                        courses[i] = c.copy(enrolledCount = counts[c.id] ?: 0)
                    }
                }
                courseProgressRevision += 1
            }
        }
        backendScope.launch {
            val taxonomy = supabase.fetchSkillTaxonomy()
            if (taxonomy.isNotEmpty()) {
                applyRemoteSkillTaxonomy(taxonomy)
            }
            if (currentUserId == uid && !hasLoadedUserSkills) {
                supabase.fetchUserSkillsResult(uid).onSuccess { rows ->
                    if (currentUserId == uid) {
                        myUserSkills.clear()
                        myUserSkills.addAll(rows.distinctBy { "${it.skillId.lowercase()}|${it.kind.lowercase()}" })
                        hasLoadedUserSkills = true
                        userSkillsRevision += 1
                    }
                }
            }
        }
        expireLocalSwapsAndSync(uid)
        if (isAdmin) {
            refreshAdminReports()
        }
    }

    fun computeMatchFor(mentor: Mentor): ReciprocalMatchResult {
        val myTeach = parsedTeachSkills().map { entry ->
            StructuredSkillMatchInput(
                skillId = entry.skillId,
                name = entry.name,
                category = entry.category,
                level = entry.level
            )
        }
        val myWant = parsedWantSkillEntries().map { entry ->
            StructuredSkillMatchInput(
                skillId = entry.skillId,
                name = entry.name,
                category = entry.category,
                level = entry.level
            )
        }
        val candTeach = mentor.structuredTeachSkills.ifEmpty {
            val candTeachSource = mentor.teachSkills.ifEmpty { listOf(mentor.role) + mentor.categoryTags.take(2) }
            candTeachSource.map { skillName ->
                val key = skillName.trim().lowercase()
                val tax = resolveTaxonomySkill(name = skillName)
                StructuredSkillMatchInput(
                    skillId = tax?.id.orEmpty(),
                    name = skillName,
                    category = tax?.category.orEmpty(),
                    level = mentor.teachSkillLevels[key].orEmpty()
                )
            }
        }
        val candWant = mentor.structuredWantSkills.ifEmpty {
            mentor.wantSkills.map { skillName ->
                val key = skillName.trim().lowercase()
                val tax = resolveTaxonomySkill(name = skillName)
                StructuredSkillMatchInput(
                    skillId = tax?.id.orEmpty(),
                    name = skillName,
                    category = tax?.category.orEmpty(),
                    level = mentor.wantSkillLevels[key].orEmpty()
                )
            }
        }
        return computeStructuredReciprocalMatch(
            myTeachSkills = myTeach,
            myWantSkills = myWant,
            myLanguage = selectedLanguage,
            myMode = preferredSwapMode,
            myFreeDays = freeDays.toSet(),
            candidateTeachSkills = candTeach,
            candidateWantSkills = candWant,
            candidateLanguage = mentor.language,
            candidateMode = mentor.preferredMode,
            candidateFreeDays = mentor.freeDays.toSet(),
            myExperienceYears = userProfile.experienceYears,
            candidateExperienceYears = mentor.experienceYears
        )
    }

    fun rankedMatchCandidates(candidates: List<Mentor>): List<Pair<Mentor, ReciprocalMatchResult>> =
        rankReciprocalMatches(
            candidates = candidates.filterNot { isUserBlocked(it.id) },
            currentUserId = currentUserId,
            matchFor = ::computeMatchFor
        )

    fun loadAvailabilityFor(userId: String) {
        if (userId == currentUserId) {
            availabilityByUserId[userId] = myAvailabilitySlots.toList()
            availabilityRevision += 1
            return
        }
        if (!isUuid(userId)) return
        backendScope.launch {
            val rows = supabase.fetchAvailability(userId)
            val slots = rows
                .map { r ->
                    AvailabilitySlot(
                        dayOfWeek = r.dayOfWeek,
                        startHour = r.startHour,
                        endHour = r.endHour,
                        mode = normalizeAvailabilityMode(r.mode)
                    )
                }
                .filter { it.isValid() }
                .distinctBy { it.dayOfWeek }
                .sortedBy { it.dayOfWeek }
            availabilityByUserId[userId] = slots
            availabilityRevision += 1
        }
    }

    fun availabilityFor(userId: String): List<AvailabilitySlot> =
        if (userId == currentUserId) myAvailabilitySlots.toList()
        else availabilityByUserId[userId].orEmpty()

    fun loadBookedSlotsFor(userId: String) {
        if (!isUuid(userId)) return
        val nowMs = currentEpochMillis()
        val fromIso = formatEpochMillisAsIsoUtc(nowMs)
        val toIso = formatEpochMillisAsIsoUtc(nowMs + 21L * 24L * 60L * 60L * 1000L)
        backendScope.launch {
            val rows = supabase.fetchBookedSlots(userId, fromIso, toIso)
            val mapped = rows.map { r ->
                BookedSlot(
                    startEpochMs = parseIsoInstantToEpochMillis(r.slotStartAt),
                    date = parseIsoLocalDate(r.slotDate),
                    startMinutesOfDay = r.startMinute
                )
            }
            bookedSlotsByUserId[userId] = mapped
            bookedSlotsRevision += 1
        }
    }

    fun bookedSlotsFor(userId: String): List<BookedSlot> =
        bookedSlotsByUserId[userId].orEmpty()

    fun loadReviewsFor(userId: String) {
        if (!isUuid(userId)) return
        backendScope.launch {
            val rows = supabase.fetchReviewsForUser(userId)
            reviewsByUserId[userId] = rows.map { r ->
                UserReview(
                    id = r.id,
                    sessionId = r.sessionId,
                    reviewerId = r.reviewerId,
                    revieweeId = r.revieweeId,
                    reviewerName = r.reviewerName.ifBlank { "SkillCircle Member" },
                    stars = r.stars,
                    tags = r.tags,
                    reviewText = r.reviewText,
                    createdAt = r.createdAt.orEmpty()
                )
            }
            reviewsRevision += 1
        }
    }

    fun reviewsFor(userId: String): List<UserReview> = reviewsByUserId[userId].orEmpty()

    fun realRatingFor(userId: String, fallback: Float = 0f): Float =
        resolveDisplayedRating(reviewsByUserId[userId], fallback)

    fun openReportDialog(target: Mentor) {
        reportSubmissionError = null
        reportSubmittedTargetName = null
        reportSubmittedReason = null
        isSubmittingReport = false
        reportTargetMentor = target
    }

    fun dismissReportDialog() {
        if (isSubmittingReport) return
        reportTargetMentor = null
        reportSubmissionError = null
        reportSubmittedTargetName = null
        reportSubmittedReason = null
    }

    fun submitUserReport(target: Mentor, reason: String, details: String) {
        val uid = requireSignedInUser() ?: return
        if (isSubmittingReport) return
        if (isUuid(target.id) && target.id == uid) {
            reportSubmissionError = "You cannot report your own profile."
            showToast("You cannot report your own profile.")
            return
        }
        val cleanReason = reason.trim()
        val cleanDetails = details.trim()
        validateReportSubmission(cleanReason, cleanDetails)?.let { msg ->
            reportSubmissionError = msg
            showToast(msg)
            return
        }
        val row = ReportRow(
            id = nextRemoteId("rpt", uid),
            reporterId = uid,
            reportedUserId = target.id.takeIf { isUuid(it) },
            reportedName = target.name,
            reason = cleanReason,
            details = cleanDetails
        )
        isSubmittingReport = true
        reportSubmissionError = null
        backendScope.launch {
            try {
                supabase.submitReport(row)
                    .onSuccess {
                        if (currentUserId != uid) return@onSuccess
                        reportSubmittedTargetName = target.name
                        reportSubmittedReason = cleanReason
                        showToast("Report submitted to moderation team.")
                        if (isAdmin) {
                            refreshAdminReports()
                        }
                    }
                    .onFailure { err ->
                        if (currentUserId != uid) return@onFailure
                        reportSubmissionError = friendlyBackendError(err)
                        reportBackendError("Submit report", err)
                    }
            } finally {
                if (currentUserId == uid) {
                    isSubmittingReport = false
                }
            }
        }
    }

    fun blockUser(targetId: String, targetName: String, navigateBackOnSuccess: Boolean = true) {
        val uid = requireSignedInUser() ?: return
        if (!isUuid(targetId) || targetId == uid) {
            showToast("Cannot block this profile.")
            return
        }
        val prevIds = blockedUserIds.toList()
        val prevUsers = blockedUsers.toList()
        val cleanName = targetName.trim().ifBlank { "Blocked member (${targetId.take(8)})" }
        val username = getMentor(targetId)?.effectiveUsername.orEmpty()
        if (targetId !in blockedUserIds) blockedUserIds.add(targetId)
        val existingIdx = blockedUsers.indexOfFirst { it.userId == targetId }
        val item = BlockedUserItem(
            userId = targetId,
            name = cleanName,
            username = username
        )
        if (existingIdx >= 0) {
            blockedUsers[existingIdx] = item
        } else {
            blockedUsers.add(0, item)
        }
        val blockedThreadIds = threads
            .filter {
                val p = resolveThreadPartnerId(uid, it.creatorId ?: uid, it.peerId, it.mentorId)
                p == targetId || it.mentorId == targetId
            }
            .mapTo(mutableSetOf()) { it.id }
        selectedRecipientThreadIds.removeAll { it in blockedThreadIds }
        blockedThreadIds.forEach { cancelSystemNotificationForThread(it) }
        syncBadgeCount()
        backendScope.launch {
            supabase.setUserBlocked(uid, targetId, blocked = true)
                .onSuccess {
                    if (currentUserId != uid) return@onSuccess
                    showToast("$cleanName blocked.")
                    if (navigateBackOnSuccess) {
                        navigateBack()
                    }
                }
                .onFailure {
                    if (currentUserId != uid) return@onFailure
                    blockedUserIds.clear()
                    blockedUserIds.addAll(prevIds)
                    blockedUsers.clear()
                    blockedUsers.addAll(prevUsers)
                    syncBadgeCount()
                    reportBackendError("Block user", it)
                }
        }
    }

    fun unblockUser(targetId: String) {
        val uid = requireSignedInUser() ?: return
        val prevIds = blockedUserIds.toList()
        val prevUsers = blockedUsers.toList()
        val unblockedName = blockedUsers.firstOrNull { it.userId == targetId }?.name
            ?: getMentor(targetId)?.name
            ?: "Member"
        blockedUserIds.remove(targetId)
        blockedUsers.removeAll { it.userId == targetId }
        syncBadgeCount()
        backendScope.launch {
            supabase.setUserBlocked(uid, targetId, blocked = false)
                .onSuccess {
                    if (currentUserId != uid) return@onSuccess
                    showToast("$unblockedName unblocked.")
                }
                .onFailure {
                    if (currentUserId != uid) return@onFailure
                    blockedUserIds.clear()
                    blockedUserIds.addAll(prevIds)
                    blockedUsers.clear()
                    blockedUsers.addAll(prevUsers)
                    syncBadgeCount()
                    reportBackendError("Unblock user", it)
                }
        }
    }

    fun isUserBlocked(userId: String): Boolean = userId in blockedUserIds

    private fun clearCommunityPrivateCache(communityId: String) {
        val removedPostIds = communityPostsById.remove(communityId).orEmpty().map { it.id }.toSet()
        removedPostIds.forEach { communityCommentsByPostId.remove(it) }
        val staleCommentKeys = communityCommentsByPostId.entries
            .filter { (_, list) -> list.any { it.communityId == communityId } }
            .map { it.key }
        staleCommentKeys.forEach { communityCommentsByPostId.remove(it) }
        communityMembersById.remove(communityId)
        postsRevision += 1
        communityMembersRevision += 1
    }

    fun refreshCommunityPreview(communityId: String) {
        val expectedUid = currentUserId
        backendScope.launch {
            val preview = supabase.fetchCommunityPreview(communityId) ?: return@launch
            if (currentUserId != expectedUid) return@launch
            communityPreviewsById[communityId] = CommunityPreview(
                communityId = preview.communityId,
                memberCount = preview.memberCount,
                postCount = preview.postCount,
                commentCount = preview.commentCount,
                workshopCount = preview.workshopCount,
                isMember = preview.isMember
            )
            communityPreviewRevision += 1
        }
    }

    fun loadCommunityDetail(communityId: String) {
        val uid = currentUserId
        val isJoined = communities.firstOrNull { it.id == communityId }?.joined == true
        isLoadingCommunityDetail = true
        if (uid != null) {
            refreshWorkshops(uid)
        }
        backendScope.launch {
            try {
                val preview = supabase.fetchCommunityPreview(communityId)
                if (currentUserId == uid && preview != null) {
                    communityPreviewsById[communityId] = CommunityPreview(
                        communityId = preview.communityId,
                        memberCount = preview.memberCount,
                        postCount = preview.postCount,
                        commentCount = preview.commentCount,
                        workshopCount = preview.workshopCount,
                        isMember = preview.isMember
                    )
                    communityPreviewRevision += 1
                }
                val serverJoined = preview?.isMember ?: isJoined
                if (uid != null && serverJoined) {
                    loadCommunityPostsAndCommentsNow(uid, communityId)
                    val memberRows = supabase.fetchCommunityMembers(communityId)
                    if (currentUserId == uid) {
                        communityMembersById[communityId] = memberRows.map { m ->
                            CommunityMemberItem(
                                userId = m.userId,
                                name = formatCommunityMemberDisplayName(
                                    firstName = m.firstName,
                                    lastName = m.lastName,
                                    username = m.username,
                                    userId = m.userId
                                ),
                                username = normalizeUsername(m.username),
                                occupation = m.occupation,
                                avatarUrl = m.avatarUrl,
                                isCreator = m.isCreator,
                                joinedAt = m.joinedAt.orEmpty()
                            )
                        }
                        communityMembersRevision += 1
                    }
                } else if (currentUserId == uid) {
                    clearCommunityPrivateCache(communityId)
                }
            } finally {
                if (currentUserId == uid) {
                    isLoadingCommunityDetail = false
                }
            }
        }
    }

    private suspend fun loadCommunityPostsAndCommentsNow(uid: String, communityId: String) {
        val rows = supabase.fetchCommunityPosts(communityId)
        val commentRows = supabase.fetchCommunityComments(communityId)
        if (currentUserId != uid) return
        val commentsByPost = commentRows
            .map { c ->
                CommunityComment(
                    id = c.id,
                    postId = c.postId,
                    communityId = c.communityId,
                    authorId = c.authorId,
                    authorName = c.authorName.ifBlank { "Member" },
                    body = c.body,
                    createdAt = c.createdAt.orEmpty()
                )
            }
            .groupBy { it.postId }
        val prevPostIds = communityPostsById[communityId].orEmpty().map { it.id }.toSet()
        prevPostIds.forEach { communityCommentsByPostId.remove(it) }
        commentsByPost.forEach { (postId, list) ->
            communityCommentsByPostId[postId] = list
        }
        communityPostsById[communityId] = rows.map { p ->
            CommunityPost(
                id = p.id,
                communityId = p.communityId,
                authorId = p.authorId,
                authorName = p.authorName.ifBlank { "Member" },
                body = p.body,
                createdAt = p.createdAt.orEmpty(),
                comments = commentsByPost[p.id].orEmpty()
            )
        }
        postsRevision += 1
    }

    fun loadCommunityPosts(communityId: String) {
        val uid = currentUserId ?: return
        backendScope.launch {
            loadCommunityPostsAndCommentsNow(uid, communityId)
        }
    }

    fun postsForCommunity(communityId: String): List<CommunityPost> =
        filterBlockedCommunityPosts(
            posts = communityPostsById[communityId].orEmpty(),
            blockedUserIds = blockedUserIds.toSet()
        )

    fun commentsForPost(postId: String): List<CommunityComment> =
        filterBlockedCommunityComments(
            comments = communityCommentsByPostId[postId].orEmpty(),
            blockedUserIds = blockedUserIds.toSet()
        )

    fun membersForCommunity(communityId: String): List<CommunityMemberItem> =
        communityMembersById[communityId].orEmpty()

    fun previewForCommunity(communityId: String): CommunityPreview? =
        communityPreviewsById[communityId]

    fun createCommunityPost(
        communityId: String,
        body: String,
        onPublished: (() -> Unit)? = null
    ): Boolean {
        val uid = requireSignedInUser() ?: return false
        val group = communities.firstOrNull { it.id == communityId }
        if (!canPostInCommunity(isSignedIn = true, isMember = group?.joined == true, isCatalogReadOnly = isCatalogReadOnly)) {
            showToast(
                if (isCatalogReadOnly) "Offline catalog is read-only. Reconnect to post."
                else "Join this group to publish posts."
            )
            return false
        }
        val clean = body.trim()
        validateCommunityPostBody(clean)?.let {
            showToast(it)
            return false
        }
        val row = CommunityPostRow(
            id = nextRemoteId("post", uid),
            communityId = communityId,
            authorId = uid,
            authorName = userProfile.fullName,
            body = clean
        )
        backendScope.launch {
            supabase.createCommunityPost(row)
                .onSuccess {
                    if (currentUserId != uid) return@onSuccess
                    loadCommunityPostsAndCommentsNow(uid, communityId)
                    refreshCommunityPreview(communityId)
                    onPublished?.invoke()
                    showToast("Post published")
                }
                .onFailure { reportBackendError("Publish post", it) }
        }
        return true
    }

    fun deleteCommunityPost(communityId: String, postId: String) {
        val uid = requireSignedInUser() ?: return
        if (isCatalogReadOnly) {
            showToast("Offline catalog is read-only. Reconnect to delete posts.")
            return
        }
        val group = communities.firstOrNull { it.id == communityId }
        val post = communityPostsById[communityId].orEmpty().firstOrNull { it.id == postId }
        if (post != null && !canDeleteCommunityContent(uid, post.authorId, group?.createdBy)) {
            showToast("You can only delete your own posts.")
            return
        }
        backendScope.launch {
            supabase.deleteCommunityPost(postId)
                .onSuccess {
                    if (currentUserId != uid) return@onSuccess
                    communityCommentsByPostId.remove(postId)
                    communityPostsById[communityId] = communityPostsById[communityId].orEmpty().filterNot { it.id == postId }
                    postsRevision += 1
                    refreshCommunityPreview(communityId)
                    showToast("Post deleted")
                }
                .onFailure { reportBackendError("Delete post", it) }
        }
    }

    fun createCommunityComment(
        communityId: String,
        postId: String,
        body: String,
        onPublished: (() -> Unit)? = null
    ): Boolean {
        val uid = requireSignedInUser() ?: return false
        val group = communities.firstOrNull { it.id == communityId }
        if (!canPostInCommunity(isSignedIn = true, isMember = group?.joined == true, isCatalogReadOnly = isCatalogReadOnly)) {
            showToast(
                if (isCatalogReadOnly) "Offline catalog is read-only. Reconnect to comment."
                else "Join this group to comment on posts."
            )
            return false
        }
        val clean = body.trim()
        validateCommunityCommentBody(clean)?.let {
            showToast(it)
            return false
        }
        val row = CommunityPostCommentRow(
            id = nextRemoteId("cmt", uid),
            postId = postId,
            communityId = communityId,
            authorId = uid,
            authorName = userProfile.fullName,
            body = clean
        )
        backendScope.launch {
            supabase.createCommunityComment(row)
                .onSuccess {
                    if (currentUserId != uid) return@onSuccess
                    loadCommunityPostsAndCommentsNow(uid, communityId)
                    refreshCommunityPreview(communityId)
                    onPublished?.invoke()
                    showToast("Comment added")
                }
                .onFailure { reportBackendError("Add comment", it) }
        }
        return true
    }

    fun deleteCommunityComment(communityId: String, postId: String, commentId: String) {
        val uid = requireSignedInUser() ?: return
        if (isCatalogReadOnly) {
            showToast("Offline catalog is read-only. Reconnect to delete comments.")
            return
        }
        val group = communities.firstOrNull { it.id == communityId }
        val comment = communityCommentsByPostId[postId].orEmpty().firstOrNull { it.id == commentId }
        if (comment != null && !canDeleteCommunityContent(uid, comment.authorId, group?.createdBy)) {
            showToast("You can only delete your own comments.")
            return
        }
        backendScope.launch {
            supabase.deleteCommunityComment(commentId)
                .onSuccess {
                    if (currentUserId != uid) return@onSuccess
                    val updated = communityCommentsByPostId[postId].orEmpty().filterNot { it.id == commentId }
                    communityCommentsByPostId[postId] = updated
                    communityPostsById[communityId] = communityPostsById[communityId].orEmpty().map { p ->
                        if (p.id == postId) p.copy(comments = updated) else p
                    }
                    postsRevision += 1
                    refreshCommunityPreview(communityId)
                    showToast("Comment deleted")
                }
                .onFailure { reportBackendError("Delete comment", it) }
        }
    }

    fun linkWorkshopToCommunity(
        workshopId: String,
        communityId: String?,
        onDone: (() -> Unit)? = null
    ) {
        val uid = requireSignedInUser() ?: return
        if (isCatalogReadOnly) {
            showToast("Offline catalog is read-only. Reconnect to update workshops.")
            return
        }
        val idx = workshops.indexOfFirst { it.id == workshopId }
        if (idx < 0) return
        val prevWorkshop = workshops[idx]
        val prevCommunityId = prevWorkshop.communityId
        backendScope.launch {
            supabase.linkWorkshopToCommunity(workshopId, communityId)
                .onSuccess {
                    if (currentUserId != uid) return@onSuccess
                    val curIdx = workshops.indexOfFirst { it.id == workshopId }
                    if (curIdx >= 0) {
                        workshops[curIdx] = workshops[curIdx].copy(communityId = communityId?.takeIf { it.isNotBlank() })
                    }
                    prevCommunityId?.takeIf { it.isNotBlank() }?.let { refreshCommunityPreview(it) }
                    communityId?.takeIf { it.isNotBlank() }?.let { refreshCommunityPreview(it) }
                    onDone?.invoke()
                    showToast(if (communityId.isNullOrBlank()) "Workshop unlinked from group" else "Workshop linked to group")
                }
                .onFailure { reportBackendError("Link workshop", it) }
        }
    }

    fun createWorkshop(
        title: String,
        dateTimeLabel: String,
        location: String,
        totalSeats: Int,
        creditCost: Int = 1,
        communityId: String? = null,
        onCreated: (() -> Unit)? = null
    ) {
        val uid = requireSignedInUser() ?: return
        if (isCatalogReadOnly) {
            showToast("Offline catalog is read-only. Reconnect to create workshops.")
            return
        }
        val cleanTitle = title.trim()
        if (cleanTitle.length < 3) {
            showToast("Workshop title must be at least 3 characters.")
            return
        }
        validateTextLength(cleanTitle, "Workshop title", MAX_WORKSHOP_TITLE_LENGTH, required = true)?.let {
            showToast(it)
            return
        }
        if (totalSeats !in 1..500) {
            showToast("Seats must be between 1 and 500.")
            return
        }
        if (creditCost !in 0..5) {
            showToast("Credit cost must be between 0 and 5.")
            return
        }
        val cleanLocation = location.trim().ifBlank { "Online" }
        validateTextLength(cleanLocation, "Location", MAX_WORKSHOP_LOCATION_LENGTH, required = false)?.let {
            showToast(it)
            return
        }
        val row = WorkshopRow(
            id = nextRemoteId("ws", uid),
            title = cleanTitle,
            hostId = uid,
            hostName = "by ${userProfile.fullName.ifBlank { "Host" }}",
            communityId = communityId,
            dateTimeLabel = dateTimeLabel.trim().ifBlank { "TBD" },
            location = cleanLocation,
            filledSeats = 0,
            totalSeats = totalSeats,
            waitlistCount = 0,
            creditCost = creditCost,
            toneIndex = workshops.size % 3
        )
        backendScope.launch {
            supabase.createWorkshop(row)
                .onSuccess {
                    if (currentUserId != uid) return@onSuccess
                    workshops.add(
                        0,
                        WorkshopItem(
                            id = row.id,
                            title = row.title,
                            host = row.hostName,
                            dateTime = row.dateTimeLabel,
                            location = row.location,
                            filledSeats = 0,
                            totalSeats = row.totalSeats,
                            toneIndex = row.toneIndex,
                            joined = false,
                            waitlisted = false,
                            waitlistCount = 0,
                            creditCost = row.creditCost,
                            hostId = uid,
                            communityId = communityId
                        )
                    )
                    communityId?.takeIf { it.isNotBlank() }?.let { refreshCommunityPreview(it) }
                    onCreated?.invoke()
                    showToast("Workshop created!")
                }
                .onFailure { reportBackendError("Create workshop", it) }
        }
    }

    fun counterProposeSwap(
        swapId: String,
        newTimeLabel: String,
        message: String = "",
        counterStartAtIso: String? = null
    ) {
        val uid = requireSignedInUser() ?: return
        if (isCatalogReadOnly) {
            showToast("Offline catalog is read-only. Reconnect to counter-propose.")
            return
        }
        val existingIdx = swaps.indexOfFirst { it.id == swapId }
        if (existingIdx < 0) {
            showToast("Swap request not found.")
            return
        }
        val existing = swaps[existingIdx]
        val nowMs = currentEpochMillis()
        if (isSwapExpired(existing.status, existing.expiresAt, nowMs)) {
            expireLocalSwapsAndSync(uid)
            showToast("This swap request has expired.")
            return
        }
        val effectiveSenderId = existing.senderId ?: if (existing.isSentByMe) uid else existing.mentorId
        if (!canCounterProposeSwap(uid, effectiveSenderId, existing.recipientId, existing.status, existing.counterProposedBy)) {
            showToast("Only the other participant can counter-propose a new time.")
            return
        }
        val cleanTime = newTimeLabel.trim()
        if (cleanTime.isEmpty() && counterStartAtIso.isNullOrBlank()) {
            showToast("Please choose a future proposed time.")
            return
        }
        val normalizedStartAt = if (!counterStartAtIso.isNullOrBlank()) {
            validateFutureInstantTimestamp(counterStartAtIso, nowMs)?.let {
                showToast(it)
                return
            }
            parseIsoInstantToEpochMillis(counterStartAtIso)?.let { formatEpochMillisAsIsoUtc(it) }
        } else {
            null
        }
        val cleanMessage = message.trim()
        validateTextLength(cleanMessage, "Message", MAX_SWAP_NOTE_LENGTH, required = false)?.let {
            showToast(it)
            return
        }
        if (!inFlightSwapMutationIds.add(swapId)) return
        val newExpiresAt = formatEpochMillisAsIsoUtc(nowMs + DEFAULT_SWAP_EXPIRY_MILLIS)
        backendScope.launch {
            try {
                supabase.counterProposeSwap(
                    swapId = swapId,
                    counterTime = cleanTime,
                    counterStartAtIso = normalizedStartAt,
                    counterMessage = cleanMessage
                )
                    .onSuccess {
                        if (currentUserId != uid) return@onSuccess
                        val idx = swaps.indexOfFirst { it.id == swapId }
                        if (idx >= 0) {
                            swaps[idx] = swaps[idx].copy(
                                status = SwapStatus.COUNTER_PROPOSED,
                                counterProposedTime = cleanTime,
                                counterProposedStartAt = normalizedStartAt,
                                counterMessage = cleanMessage,
                                counterProposedBy = uid,
                                expiresAt = newExpiresAt
                            )
                        }
                        knownSwapStatuses[swapId] = SwapStatus.COUNTER_PROPOSED
                        if (pendingReceivedSwapsCount == 0) {
                            cancelSystemNotificationForSwaps()
                        }
                        syncBadgeCount()
                        showToast("Counter-proposal sent!")
                    }
                    .onFailure {
                        if (currentUserId != uid) return@onFailure
                        if (isDoubleBookingError(it)) {
                            showToast(DOUBLE_BOOKING_ERROR_MESSAGE)
                        } else {
                            reportBackendError("Counter-propose", it)
                        }
                    }
            } finally {
                inFlightSwapMutationIds.remove(swapId)
            }
        }
    }

    fun rescheduleScheduledClass(
        scheduledClass: ScheduledClass,
        monthName: String,
        dayOfMonth: Int,
        year: Int,
        timingLabel: String,
        reason: String
    ) {
        val uid = requireSignedInUser() ?: return
        if (!isActiveScheduledClass(scheduledClass) ||
            scheduledClass.id in completedClassIds ||
            scheduledClass.id in cancelledClassIds ||
            scheduledClass.id in noShowClassIds
        ) {
            showToast("Completed, cancelled, or no-show classes cannot be rescheduled.")
            return
        }
        val targetDate = resolveScheduledClassDateFromParts(year, monthName, dayOfMonth)
        if (targetDate == null) {
            showToast("Please choose a valid date.")
            return
        }
        validateTextLength(reason, "Reason", MAX_REPORT_REASON_LENGTH, required = false)?.let {
            showToast(it)
            return
        }
        validateFutureScheduleProposal(targetDate, timingLabel, currentLocalDate(), currentTimeMinutesOfDay())?.let {
            showToast(it)
            return
        }
        if (hasScheduleConflict(scheduledClasses.filter { it.id != scheduledClass.id }, targetDate, timingLabel)) {
            showToast(DOUBLE_BOOKING_ERROR_MESSAGE)
            return
        }
        backendScope.launch {
            pendingClassSyncJobs[scheduledClass.id]?.join()
            supabase.rescheduleScheduledClass(
                classId = scheduledClass.id,
                monthName = monthName,
                dayOfMonth = dayOfMonth,
                year = year,
                timingLabel = timingLabel,
                reason = reason
            ).onSuccess {
                if (currentUserId != uid) return@onSuccess
                userConfirmedClassIds.remove(scheduledClass.id)
                partnerConfirmedClassIds.remove(scheduledClass.id)
                firstConfirmedAtByClassId.remove(scheduledClass.id)
                scheduledClassesMutationSeq += 1
                refreshScheduledClasses(uid)
                refreshNotifications(uid)
                showToast("Class rescheduled to $dayOfMonth $monthName.")
            }.onFailure {
                if (isDoubleBookingError(it)) {
                    showToast(DOUBLE_BOOKING_ERROR_MESSAGE)
                } else {
                    reportBackendError("Reschedule class", it)
                }
            }
        }
    }

    fun isCourseEnrolled(courseId: String): Boolean = courseId in enrolledCourseIds

    fun courseProgressFor(course: Course): CourseProgressSummary = computeCourseProgress(
        totalLessons = course.lessons.size,
        completedLessons = completedCourseLessons[course.id].orEmpty(),
        enrolled = course.id in enrolledCourseIds
    )

    private fun updateCourseEnrollmentCountLocal(courseId: String, delta: Int) {
        val next = ((courseEnrollmentCounts[courseId] ?: 0) + delta).coerceAtLeast(0)
        courseEnrollmentCounts[courseId] = next
        val idx = courses.indexOfFirst { it.id == courseId }
        if (idx >= 0) {
            courses[idx] = courses[idx].copy(enrolledCount = next)
        }
        val active = selectedCourseModal
        if (active != null && active.id == courseId) {
            selectedCourseModal = active.copy(enrolledCount = next)
        }
    }

    fun toggleCourseEnrollment(courseId: String) {
        val uid = currentUserId
        if (uid == null) {
            showToast("Sign in to enroll and track your progress.")
            return
        }
        if (isCatalogReadOnly) {
            showToast("Offline catalog is read-only. Reconnect to update enrollment.")
            return
        }
        val wasEnrolled = courseId in enrolledCourseIds
        val targetEnrolled = !wasEnrolled
        val currentLessons = completedCourseLessons[courseId].orEmpty()
        if (targetEnrolled) {
            if (courseId !in enrolledCourseIds) enrolledCourseIds.add(courseId)
            updateCourseEnrollmentCountLocal(courseId, +1)
        } else {
            enrolledCourseIds.remove(courseId)
            updateCourseEnrollmentCountLocal(courseId, -1)
        }
        courseProgressRevision += 1
        backendScope.launch {
            supabase.saveCourseProgress(uid, courseId, currentLessons, enrolled = targetEnrolled)
                .onSuccess {
                    showToast(if (targetEnrolled) "Enrolled in course." else "Unenrolled. Your completed lessons are saved.")
                }
                .onFailure { err ->
                    if (wasEnrolled) {
                        if (courseId !in enrolledCourseIds) enrolledCourseIds.add(courseId)
                        updateCourseEnrollmentCountLocal(courseId, +1)
                    } else {
                        enrolledCourseIds.remove(courseId)
                        updateCourseEnrollmentCountLocal(courseId, -1)
                    }
                    courseProgressRevision += 1
                    reportBackendError("Update enrollment", err)
                }
        }
    }

    fun toggleCourseLessonComplete(courseId: String, lessonIndex: Int) {
        val uid = currentUserId
        if (uid == null) {
            showToast("Sign in to track lesson progress.")
            return
        }
        if (isCatalogReadOnly) {
            showToast("Offline catalog is read-only. Reconnect to save progress.")
            return
        }
        val course = courses.firstOrNull { it.id == courseId } ?: selectedCourseModal?.takeIf { it.id == courseId }
        val totalLessons = course?.lessons?.size ?: (lessonIndex + 1)
        if (lessonIndex !in 0 until totalLessons) return
        val prevLessons = completedCourseLessons[courseId].orEmpty()
        val wasEnrolled = courseId in enrolledCourseIds
        val nextSet = prevLessons.toMutableSet()
        val markingDone = lessonIndex !in nextSet
        if (markingDone) nextSet.add(lessonIndex) else nextSet.remove(lessonIndex)
        val cleanNext = normalizeCompletedLessonIndices(nextSet, totalLessons).toSet()

        completedCourseLessons[courseId] = cleanNext
        if (markingDone && !wasEnrolled) {
            enrolledCourseIds.add(courseId)
            updateCourseEnrollmentCountLocal(courseId, +1)
        }
        courseProgressRevision += 1
        backendScope.launch {
            supabase.saveCourseProgress(uid, courseId, cleanNext, enrolled = true)
                .onSuccess {
                    if (course != null && cleanNext.size == totalLessons) {
                        showToast("Course completed! Great work.")
                    }
                }
                .onFailure { err ->
                    completedCourseLessons[courseId] = prevLessons
                    if (markingDone && !wasEnrolled) {
                        enrolledCourseIds.remove(courseId)
                        updateCourseEnrollmentCountLocal(courseId, -1)
                    }
                    courseProgressRevision += 1
                    reportBackendError("Save lesson progress", err)
                }
        }
    }

    private fun refreshPublicCatalogCacheFromStore() {
        supabase.cachePublicCatalog(
            mentors = mentors.map { m ->
                MentorRow(
                    id = m.id,
                    name = m.name,
                    role = m.role,
                    rating = m.rating,
                    experienceYears = m.experienceYears,
                    likesLabel = m.likesLabel,
                    swapsLabel = m.swapsLabel,
                    reviewsCount = m.reviewsCount,
                    avatarKey = keyForDrawable(m.avatar),
                    linkedinUrl = m.linkedInUrl,
                    description = m.description,
                    achievements = m.achievements,
                    categoryTags = m.categoryTags,
                    username = m.username
                )
            },
            courses = courses.filter { it.isPublished }.map { c ->
                CourseRow(
                    id = c.id,
                    title = c.title,
                    instructor = c.instructor,
                    studentsLabel = c.studentsLabel,
                    durationLabel = c.durationLabel,
                    thumbnailKey = c.thumbnailKey.ifBlank { courseThumbnailKeyForDrawable(c.thumbnail) },
                    category = c.category,
                    summary = c.summary,
                    lessons = c.lessons,
                    isPublished = c.isPublished
                )
            },
            communities = communities.map { g ->
                CommunityRow(
                    id = g.id,
                    name = g.name,
                    category = g.category,
                    description = g.description,
                    memberCountLabel = g.memberCountLabel,
                    badgeCountLabel = g.badgeCountLabel,
                    createdBy = g.createdBy
                )
            },
            articles = articles.filter { it.isPublished }.map { a ->
                ArticleRow(
                    id = a.id,
                    title = a.title,
                    excerpt = a.excerpt,
                    fullBody = a.fullBody,
                    authorName = a.authorName,
                    coverKey = a.coverKey,
                    isFeatured = a.isFeatured,
                    isPublished = a.isPublished
                )
            }
        )
    }

    private fun courseThumbnailKeyForDrawable(res: DrawableResource): String = when (res) {
        Res.drawable.article_books -> "article_books"
        Res.drawable.article_internships -> "article_internships"
        else -> "course_ux_designer"
    }

    fun saveAdminCourse(
        existingId: String?,
        title: String,
        instructor: String,
        category: String,
        durationLabel: String,
        thumbnailKey: String,
        summary: String,
        lessonsText: String,
        isPublished: Boolean,
        onDone: (Boolean) -> Unit = {}
    ) {
        if (!isAdmin) {
            showToast("Admin access is restricted.")
            onDone(false)
            return
        }
        val lessons = parseLessonsText(lessonsText)
        validateCourseDraft(title, instructor, category, durationLabel, summary, lessons)?.let { err ->
            showToast(err)
            onDone(false)
            return
        }
        val id = existingId?.trim()?.takeIf { it.isNotEmpty() } ?: slugifyContentId(title, "course")
        val row = CourseRow(
            id = id,
            title = title.trim(),
            instructor = instructor.trim(),
            studentsLabel = "",
            durationLabel = durationLabel.trim(),
            thumbnailKey = thumbnailKey.trim().ifBlank { "course_ux_designer" },
            category = category.trim(),
            summary = summary.trim(),
            lessons = lessons,
            isPublished = isPublished
        )
        isSavingContentItem = true
        backendScope.launch {
            supabase.upsertCourse(row)
                .onSuccess { saved ->
                    val mapped = mapCourseRow(saved)
                    val idx = courses.indexOfFirst { it.id == saved.id }
                    if (idx >= 0) courses[idx] = mapped else courses.add(0, mapped)
                    refreshPublicCatalogCacheFromStore()
                    showToast(if (existingId == null) "Course created." else "Course updated.")
                    onDone(true)
                }
                .onFailure { err ->
                    reportBackendError("Save course", err)
                    onDone(false)
                }
            isSavingContentItem = false
        }
    }

    fun deleteAdminCourse(courseId: String, onDone: (Boolean) -> Unit = {}) {
        if (!isAdmin) {
            showToast("Admin access is restricted.")
            onDone(false)
            return
        }
        isSavingContentItem = true
        backendScope.launch {
            supabase.deleteCourse(courseId)
                .onSuccess {
                    courses.removeAll { it.id == courseId }
                    enrolledCourseIds.remove(courseId)
                    completedCourseLessons.remove(courseId)
                    if (selectedCourseModal?.id == courseId) selectedCourseModal = null
                    courseProgressRevision += 1
                    refreshPublicCatalogCacheFromStore()
                    showToast("Course deleted.")
                    onDone(true)
                }
                .onFailure { err ->
                    reportBackendError("Delete course", err)
                    onDone(false)
                }
            isSavingContentItem = false
        }
    }

    fun saveAdminArticle(
        existingId: String?,
        title: String,
        authorName: String,
        excerpt: String,
        fullBody: String,
        coverKey: String,
        isFeatured: Boolean,
        isPublished: Boolean,
        onDone: (Boolean) -> Unit = {}
    ) {
        if (!isAdmin) {
            showToast("Admin access is restricted.")
            onDone(false)
            return
        }
        validateArticleDraft(title, excerpt, fullBody)?.let { err ->
            showToast(err)
            onDone(false)
            return
        }
        val id = existingId?.trim()?.takeIf { it.isNotEmpty() } ?: slugifyContentId(title, "article")
        val row = ArticleRow(
            id = id,
            title = title.trim(),
            excerpt = excerpt.trim(),
            fullBody = fullBody.trim(),
            authorName = authorName.trim().takeIf { it.isNotEmpty() },
            coverKey = coverKey.trim().ifBlank { "article_books" },
            isFeatured = isFeatured,
            isPublished = isPublished
        )
        isSavingContentItem = true
        backendScope.launch {
            supabase.upsertArticle(row)
                .onSuccess { saved ->
                    val mapped = mapArticleRow(saved)
                    val idx = articles.indexOfFirst { it.id == saved.id }
                    if (idx >= 0) articles[idx] = mapped else articles.add(0, mapped)
                    refreshPublicCatalogCacheFromStore()
                    showToast(if (existingId == null) "Article created." else "Article updated.")
                    onDone(true)
                }
                .onFailure { err ->
                    reportBackendError("Save article", err)
                    onDone(false)
                }
            isSavingContentItem = false
        }
    }

    fun deleteAdminArticle(articleId: String, onDone: (Boolean) -> Unit = {}) {
        if (!isAdmin) {
            showToast("Admin access is restricted.")
            onDone(false)
            return
        }
        isSavingContentItem = true
        backendScope.launch {
            supabase.deleteArticle(articleId)
                .onSuccess {
                    articles.removeAll { it.id == articleId }
                    if (selectedArticleModal?.id == articleId) selectedArticleModal = null
                    refreshPublicCatalogCacheFromStore()
                    showToast("Article deleted.")
                    onDone(true)
                }
                .onFailure { err ->
                    reportBackendError("Delete article", err)
                    onDone(false)
                }
            isSavingContentItem = false
        }
    }

    fun hasAcceptedSwapWith(mentorId: String): Boolean {
        val cleaned = mentorId.trim()
        if (cleaned.isEmpty()) return false
        return swaps.any { swap ->
            swap.status == SwapStatus.ACCEPTED &&
                (swap.mentorId.equals(cleaned, ignoreCase = true) ||
                    swap.senderId?.equals(cleaned, ignoreCase = true) == true ||
                    swap.recipientId?.equals(cleaned, ignoreCase = true) == true)
        }
    }

    fun contactFor(mentorId: String): MentorContactRow? {
        val cleaned = mentorId.trim()
        if (cleaned.isEmpty()) return null
        if (currentUserId != null && currentUserId == cleaned) {
            return MentorContactRow(
                mentorId = cleaned,
                phone = userProfile.phone,
                email = userProfile.email
            )
        }
        return contactCache[cleaned]
    }

    fun hasLoadedContact(mentorId: String): Boolean {
        val cleaned = mentorId.trim()
        if (cleaned.isEmpty()) return false
        if (currentUserId != null && currentUserId == cleaned) return true
        return cleaned in contactCache
    }

    fun isContactLoading(mentorId: String): Boolean =
        mentorId.trim() in contactLoadingIds

    fun hasContactLoadError(mentorId: String): Boolean =
        mentorId.trim() in contactFailedIds

    fun loadContactFor(mentorId: String, force: Boolean = false) {
        val cleaned = mentorId.trim()
        if (cleaned.isEmpty()) return
        val uid = currentUserId ?: return
        if (!isLoggedIn || isUserBlocked(cleaned) || uid == cleaned) return
        if (!force && cleaned in contactCache) return
        if (cleaned in contactLoadingIds) return
        contactLoadingIds.add(cleaned)
        contactFailedIds.remove(cleaned)
        contactRevision += 1
        backendScope.launch {
            try {
                val result = supabase.fetchAcceptedMentorContact(cleaned)
                if (currentUserId != uid) return@launch
                result
                    .onSuccess { row ->
                        contactCache[cleaned] = row
                        contactFailedIds.remove(cleaned)
                    }
                    .onFailure {
                        contactCache.remove(cleaned)
                        contactFailedIds.add(cleaned)
                    }
            } finally {
                contactLoadingIds.remove(cleaned)
                if (currentUserId == uid) {
                    contactRevision += 1
                }
            }
        }
    }

    fun updateContactVisibility(visibility: ContactVisibility) {
        val previous = contactVisibility
        if (previous == visibility) return
        if (currentUserId == null || !isLoggedIn) {
            showToast("Sign in to update contact visibility.")
            return
        }
        contactVisibility = visibility
        syncProfileToBackend(
            previousProfile = userProfile,
            previousLanguage = selectedLanguage,
            previousContactVisibility = previous,
            successMessage = "Contact visibility updated: ${visibility.label}"
        )
    }

    fun changeAccountEmail(
        newEmail: String,
        confirmEmail: String = newEmail,
        onDone: (Boolean) -> Unit = {}
    ) {
        if (isUpdatingEmail) return
        validateEmailChange(userProfile.email, newEmail, confirmEmail)?.let {
            showToast(it)
            onDone(false)
            return
        }
        val uid = requireSignedInUser() ?: run {
            onDone(false)
            return
        }
        val cleanedEmail = newEmail.trim()
        isUpdatingEmail = true
        backendScope.launch {
            try {
                supabase.updateAccountEmail(cleanedEmail)
                    .onSuccess {
                        if (currentUserId == uid) {
                            showToast("Confirmation email sent to $cleanedEmail. Open the link to confirm.")
                        }
                        onDone(true)
                    }
                    .onFailure {
                        reportBackendError("Change email", it)
                        onDone(false)
                    }
            } finally {
                isUpdatingEmail = false
            }
        }
    }

    fun changeAccountPassword(
        newPassword: String,
        confirmPassword: String = newPassword,
        onDone: (Boolean) -> Unit = {}
    ) {
        if (isUpdatingPassword) return
        validatePasswordChange(newPassword, confirmPassword)?.let {
            showToast(it)
            onDone(false)
            return
        }
        requireSignedInUser() ?: run {
            onDone(false)
            return
        }
        isUpdatingPassword = true
        backendScope.launch {
            try {
                supabase.updateAccountPassword(newPassword)
                    .onSuccess {
                        showPasswordResetModal = false
                        showToast("Password updated successfully.")
                        onDone(true)
                    }
                    .onFailure {
                        reportBackendError("Change password", it)
                        onDone(false)
                    }
            } finally {
                isUpdatingPassword = false
            }
        }
    }

    fun deleteAccount(onDone: (Boolean) -> Unit = {}) {
        if (isDeletingAccount) return
        val uid = requireSignedInUser() ?: run {
            onDone(false)
            return
        }
        isDeletingAccount = true
        backendScope.launch {
            supabase.deleteMyAccount()
                .onSuccess {
                    clearUserSessionData(resetRememberedEmail = true, forceClearRememberedEmail = true)
                    supabase.clearAuthCache(clearRememberedEmail = true, clearLocalPreferences = true)
                    AppStorage.putString("cached_username_$uid", "")
                    unauthenticatedSplashRoute = AppRoute.Onboarding
                    pendingExpiredSessionNotice = false
                    backendStatus = BackendStatus.DISCONNECTED
                    supabase.disconnectRealtime()
                    supabase.signOut()
                    replaceRoot(AppRoute.Onboarding)
                    showToast("Account permanently deleted.")
                    onDone(true)
                }
                .onFailure {
                    isDeletingAccount = false
                    reportBackendError("Delete account", it)
                    onDone(false)
                }
        }
    }

    fun openExternalLink(url: String) {
        if (!openExternalUrl(url)) {
            showToast("Could not open link: $url")
        }
    }

    fun handleAuthDeepLink(rawUri: String) {
        if (!isAuthCallbackDeepLink(rawUri)) return
        val parsed = parseAuthDeepLink(rawUri)
        when (parsed.kind) {
            "error" -> {
                showToast(parsed.errorMessage ?: authDeepLinkErrorMessage(AuthDeepLinkErrorKind.EXPIRED))
            }
            "recovery", "signup" -> {
                val fingerprint = authDeepLinkFingerprint(parsed)
                if (fingerprint != null && fingerprint in consumedAuthLinkFingerprints) {
                    showToast(authDeepLinkErrorMessage(AuthDeepLinkErrorKind.REUSED))
                    return
                }
                val at = parsed.accessToken
                val rt = parsed.refreshToken
                val code = parsed.code
                val hasTokenPair = !at.isNullOrBlank() && !rt.isNullOrBlank()
                val hasCode = !code.isNullOrBlank()

                if (!hasTokenPair && !hasCode) {
                    if (parsed.kind == "recovery") {
                        showToast("Invalid password reset link. Please request a new one.")
                    } else if (!at.isNullOrBlank() || !rt.isNullOrBlank()) {
                        showToast("Invalid verification link. Please request a new one.")
                    } else {
                        showToast("Email verified! Please sign in.")
                        navigate(AppRoute.Login)
                    }
                    return
                }

                val activeUidSnapshot = currentUserId
                val expectedEmailSnapshot = AppStorage.getString(PENDING_AUTH_EMAIL_STORAGE_KEY, "")
                    .trim()
                    .takeIf { it.isNotEmpty() }

                backendScope.launch {
                    val verifyResult = if (hasTokenPair) {
                        supabase.verifyAuthLinkTokens(at!!, rt!!)
                    } else {
                        supabase.verifyAuthLinkCode(code!!)
                    }
                    verifyResult
                        .onSuccess { verified ->
                            val accountMismatchError = validateAuthDeepLinkAccount(
                                activeUserId = currentUserId ?: activeUidSnapshot,
                                expectedEmail = expectedEmailSnapshot,
                                linkUserId = verified.userId,
                                linkUserEmail = verified.email
                            )
                            if (accountMismatchError != null) {
                                showToast(accountMismatchError)
                                return@onSuccess
                            }

                            val commitResult = supabase.commitVerifiedAuthSession(verified)
                            if (commitResult.isFailure) {
                                val errKind = classifyAuthDeepLinkError(null, commitResult.exceptionOrNull()?.message)
                                showToast(authDeepLinkErrorMessage(errKind))
                                return@onSuccess
                            }

                            fingerprint?.let { consumedAuthLinkFingerprints.add(it) }
                            AppStorage.putString(PENDING_AUTH_EMAIL_STORAGE_KEY, "")
                            AppStorage.putBoolean("logged_in", true)
                            AppStorage.putString("cached_uid", verified.userId)
                            currentUserId = verified.userId
                            isLoggedIn = true
                            pendingExpiredSessionNotice = false
                            unauthenticatedSplashRoute = AppRoute.Onboarding

                            when {
                                parsed.kind == "recovery" -> {
                                    showPasswordResetModal = true
                                    showToast("Enter your new password.")
                                }
                                parsed.rawType == "email_change" -> {
                                    if (!verified.email.isNullOrBlank()) {
                                        userProfile = userProfile.copy(email = verified.email)
                                    }
                                    syncFromSupabase(verified.userId)
                                    showToast("Email address updated!")
                                }
                                else -> {
                                    initWeeklyRolloutState(verified.userId)
                                    hydrateUsernameFromLocalAndAuth(verified.userId)
                                    if (!verified.email.isNullOrBlank()) {
                                        userProfile = userProfile.copy(email = verified.email)
                                    }
                                    syncFromSupabase(verified.userId)
                                    replaceRoot(AppRoute.Home)
                                    showToast("Email verified! Welcome to SkillCircle.")
                                }
                            }
                        }
                        .onFailure { err ->
                            val errKind = classifyAuthDeepLinkError(null, err.message)
                            if (errKind == AuthDeepLinkErrorKind.EXPIRED || errKind == AuthDeepLinkErrorKind.REUSED) {
                                fingerprint?.let { consumedAuthLinkFingerprints.add(it) }
                            }
                            showToast(authDeepLinkErrorMessage(errKind))
                        }
                }
            }
            else -> {
                showToast("Invalid authentication link. Please request a new one.")
            }
        }
    }

    private fun resolveActivePushTokenForRemoval(): String =
        currentPushToken()?.trim().orEmpty()
            .ifBlank { AppStorage.getString(PUSH_TOKEN_STORAGE_KEY, "").trim() }

    private fun clearPushTokenTracking() {
        inFlightPushTokenKey = null
        AppStorage.putString(PUSH_TOKEN_STORAGE_KEY, "")
        AppStorage.putString(PUSH_TOKEN_USER_STORAGE_KEY, "")
    }

    fun syncCurrentPushToken(uid: String? = currentUserId) {
        if (uid.isNullOrBlank() || currentUserId != uid || !isLoggedIn || !notificationsEnabled) return
        val token = currentPushToken()?.trim().orEmpty()
        if (token.isNotEmpty()) {
            registerPushToken(token, pushTokenPlatformName())
        }
    }

    fun registerPushToken(token: String, platform: String = pushTokenPlatformName()) {
        val uid = currentUserId ?: return
        if (!isLoggedIn) return
        val cleanedToken = token.trim()
        val cleanedPlatform = platform.trim().lowercase()
        val plan = resolvePushTokenSyncPlan(
            currentUserId = uid,
            newToken = cleanedToken,
            platform = cleanedPlatform,
            notificationsEnabled = notificationsEnabled,
            lastUploadedUserId = AppStorage.getString(PUSH_TOKEN_USER_STORAGE_KEY, ""),
            lastUploadedToken = AppStorage.getString(PUSH_TOKEN_STORAGE_KEY, "")
        )
        if (!plan.shouldUpsert) return
        val syncKey = "$uid|$cleanedToken"
        if (inFlightPushTokenKey == syncKey) return
        inFlightPushTokenKey = syncKey
        backendScope.launch {
            try {
                if (currentUserId != uid || !isLoggedIn || !notificationsEnabled) return@launch
                plan.tokenToDeleteForRotation?.let { oldToken ->
                    runCatching { supabase.deleteDeviceToken(uid, oldToken) }
                }
                supabase.upsertDeviceToken(uid, cleanedToken, cleanedPlatform)
                    .onSuccess {
                        if (currentUserId == uid && isLoggedIn && notificationsEnabled) {
                            AppStorage.putString(PUSH_TOKEN_USER_STORAGE_KEY, uid)
                            AppStorage.putString(PUSH_TOKEN_STORAGE_KEY, cleanedToken)
                        }
                    }
            } finally {
                if (inFlightPushTokenKey == syncKey) {
                    inFlightPushTokenKey = null
                }
            }
        }
    }
}
