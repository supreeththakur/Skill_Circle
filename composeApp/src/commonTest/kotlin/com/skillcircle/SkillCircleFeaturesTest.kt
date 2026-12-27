package com.skillcircle

import com.skillcircle.backend.AppStorageSessionManager
import com.skillcircle.backend.ArticleRow
import com.skillcircle.backend.CommunityMemberDetailRow
import com.skillcircle.backend.CommunityPostCommentRow
import com.skillcircle.backend.CommunityPreviewRow
import com.skillcircle.backend.CourseProgressRow
import com.skillcircle.backend.MemberDirectoryRow
import com.skillcircle.backend.MentorRow
import com.skillcircle.backend.ProfileRow
import com.skillcircle.backend.ReviewRow
import com.skillcircle.backend.SkillTaxonomyRow
import com.skillcircle.backend.StructuredSkillEntry
import com.skillcircle.backend.SupabaseBackend
import com.skillcircle.backend.UserSkillRow
import com.skillcircle.model.AdminReportItem
import com.skillcircle.model.AppLinks
import com.skillcircle.model.AvailabilitySlot
import com.skillcircle.model.ChatThread
import com.skillcircle.model.DEFAULT_SWAP_EXPIRY_MILLIS
import com.skillcircle.model.ExploreFilterChipKind
import com.skillcircle.model.ExploreFilterState
import com.skillcircle.model.ExploreSortOption
import com.skillcircle.model.computeCourseProgress
import com.skillcircle.model.formatEnrollmentCountLabel
import com.skillcircle.model.normalizeCompletedLessonIndices
import com.skillcircle.model.parseLessonsText
import com.skillcircle.model.resolveOfflineArticlesFallback
import com.skillcircle.model.slugifyContentId
import com.skillcircle.model.validateArticleDraft
import com.skillcircle.model.validateCourseDraft
import com.skillcircle.model.MAX_REPORT_DETAILS_LENGTH
import com.skillcircle.model.MAX_REPORT_REASON_LENGTH
import com.skillcircle.model.REPORT_REASONS
import com.skillcircle.model.REPORT_STATUS_DISMISSED
import com.skillcircle.model.REPORT_STATUS_OPEN
import com.skillcircle.model.REPORT_STATUS_REVIEWED
import com.skillcircle.model.availableExploreLanguages
import com.skillcircle.model.emptyExploreMessage
import com.skillcircle.model.filterAdminReportsByStatus
import com.skillcircle.model.filterAndSortExploreMentors
import com.skillcircle.model.filterBlockedSwaps
import com.skillcircle.model.filterBlockedThreads
import com.skillcircle.model.formatBlockedUserDisplayName
import com.skillcircle.model.isPartnerBlocked
import com.skillcircle.model.isReportOpen
import com.skillcircle.model.matchesExploreAvailabilityDay
import com.skillcircle.model.matchesExploreCategory
import com.skillcircle.model.matchesExploreLanguage
import com.skillcircle.model.matchesExploreLevel
import com.skillcircle.model.matchesExploreMode
import com.skillcircle.model.normalizeReportStatus
import com.skillcircle.model.validateReportSubmission
import com.skillcircle.model.canAcceptOrDeclineSwap
import com.skillcircle.model.canCounterProposeSwap
import com.skillcircle.model.canWithdrawPendingSwap
import com.skillcircle.model.evaluateSwapRequestGuard
import com.skillcircle.model.extractSwapMessage
import com.skillcircle.model.formatSwapExpiryLabel
import com.skillcircle.model.isSwapExpired
import com.skillcircle.model.resolveEffectiveSwapStatus
import com.skillcircle.model.shouldNotifySwapStatusUpdate
import com.skillcircle.model.SwapRequestGuard
import com.skillcircle.model.AuthDeepLinkErrorKind
import com.skillcircle.model.BackDismissalTarget
import com.skillcircle.model.BookedSlot
import com.skillcircle.model.CalendarDate
import com.skillcircle.model.DOUBLE_BOOKING_ERROR_MESSAGE
import com.skillcircle.model.buildAvailabilitySlots
import com.skillcircle.model.findBookedSwapConflict
import com.skillcircle.model.formatAvailabilitySummary
import com.skillcircle.model.generateProposedSwapSlots
import com.skillcircle.model.isDoubleBookingError
import com.skillcircle.model.isSlotBooked
import com.skillcircle.model.validateAvailabilityTimeRange
import com.skillcircle.model.CommunityComment
import com.skillcircle.model.CommunityGroup
import com.skillcircle.model.CommunityPost
import com.skillcircle.model.MAX_COMMENT_LENGTH
import com.skillcircle.model.MAX_POST_LENGTH
import com.skillcircle.model.canDeleteCommunityContent
import com.skillcircle.model.canPostInCommunity
import com.skillcircle.model.filterBlockedCommunityComments
import com.skillcircle.model.filterBlockedCommunityPosts
import com.skillcircle.model.formatCommunityMemberDisplayName
import com.skillcircle.model.formatMemberCountSummary
import com.skillcircle.model.linkableWorkshopsForCommunity
import com.skillcircle.model.validateCommunityCommentBody
import com.skillcircle.model.validateCommunityPostBody
import com.skillcircle.model.workshopsForCommunity
import com.skillcircle.model.ContactVisibility
import com.skillcircle.model.canDisplayPeerContact
import com.skillcircle.model.validateEmailChange
import com.skillcircle.model.validatePasswordChange
import com.skillcircle.model.PENDING_AUTH_EMAIL_STORAGE_KEY
import com.skillcircle.model.PUSH_TOKEN_STORAGE_KEY
import com.skillcircle.model.PUSH_TOKEN_USER_STORAGE_KEY
import com.skillcircle.model.DEFAULT_DRAFT_GAP_DAYS
import com.skillcircle.model.DEFAULT_DRAFT_TIMING
import com.skillcircle.model.DEFAULT_DRAFT_TOTAL_DAYS
import com.skillcircle.model.DEFAULT_LANGUAGE
import com.skillcircle.model.DEFAULT_NOTIFICATIONS_ENABLED
import com.skillcircle.model.DEFAULT_PREFERRED_SWAP_MODE
import com.skillcircle.model.DEFAULT_REMEMBER_ME_ENABLED
import com.skillcircle.model.MAX_BIO_LENGTH
import com.skillcircle.model.MAX_COMMUNITY_NAME_LENGTH
import com.skillcircle.model.MAX_LOCATION_LENGTH
import com.skillcircle.model.MAX_MESSAGE_LENGTH
import com.skillcircle.model.MAX_NAME_LENGTH
import com.skillcircle.model.MAX_PASSWORD_LENGTH
import com.skillcircle.model.MAX_PROFILE_SKILLS_LENGTH
import com.skillcircle.model.MAX_SKILL_NAME_LENGTH
import com.skillcircle.model.MAX_SWAP_NOTE_LENGTH
import com.skillcircle.model.RESERVED_USERNAMES
import com.skillcircle.model.ScheduledClass
import com.skillcircle.model.ScheduledClassStatus
import com.skillcircle.model.ClassCompletionGuard
import com.skillcircle.model.SESSION_COMPLETION_TIMEOUT_MILLIS
import com.skillcircle.model.canCancelScheduledClass
import com.skillcircle.model.canReportNoShowClass
import com.skillcircle.model.canRescheduleScheduledClass
import com.skillcircle.model.datesWithTimetableClassesInWeek
import com.skillcircle.model.evaluateClassCompletionGuard
import com.skillcircle.model.filterClassesForTimetableDate
import com.skillcircle.model.formatCompletionTimeoutLabel
import com.skillcircle.model.isActiveScheduledClass
import com.skillcircle.model.isClassCompletionTimedOut
import com.skillcircle.model.isTerminalScheduledClass
import com.skillcircle.model.resolveSessionReasonSummary
import com.skillcircle.model.SwapEntry
import com.skillcircle.model.SwapStatus
import com.skillcircle.model.SwapTab
import com.skillcircle.model.TeachSkillEntry
import com.skillcircle.model.UserProfile
import com.skillcircle.model.UserReview
import com.skillcircle.backend.WorkshopAttendeeDetailRow
import com.skillcircle.backend.WorkshopRow
import com.skillcircle.backend.WorkshopWaitlistRpcResult
import com.skillcircle.model.WorkshopAction
import com.skillcircle.model.WorkshopItem
import com.skillcircle.model.WorkshopJoinGuard
import com.skillcircle.model.authDeepLinkErrorMessage
import com.skillcircle.model.authDeepLinkFingerprint
import com.skillcircle.model.calculateProfileCompleteness
import com.skillcircle.model.classifyAuthDeepLinkError
import com.skillcircle.model.AppRoute
import com.skillcircle.model.COMPLETENESS_ITEM_AVAILABILITY
import com.skillcircle.model.COMPLETENESS_ITEM_BIO
import com.skillcircle.model.COMPLETENESS_ITEM_LEARN_SKILL
import com.skillcircle.model.COMPLETENESS_ITEM_NAME
import com.skillcircle.model.COMPLETENESS_ITEM_TEACH_SKILL
import com.skillcircle.model.DEFAULT_SKILL_LEVELS
import com.skillcircle.model.Mentor
import com.skillcircle.model.missingOnboardingRequirements
import com.skillcircle.model.resolveCompletenessSetupRoute
import com.skillcircle.model.resolveOnboardingStepRoute
import com.skillcircle.model.shouldShowFinishSetupPrompt
import com.skillcircle.model.SKILL_KIND_TEACH
import com.skillcircle.model.SKILL_KIND_WANT
import com.skillcircle.model.SkillCatalogOption
import com.skillcircle.model.StructuredSkillMatchInput
import com.skillcircle.model.computeAverageRating
import com.skillcircle.model.computeReciprocalMatch
import com.skillcircle.model.computeStructuredReciprocalMatch
import com.skillcircle.model.filterSkillCatalog
import com.skillcircle.model.formatReviewCountLabel
import com.skillcircle.model.hasExactSkillCatalogMatch
import com.skillcircle.model.normalizeSkillCategory
import com.skillcircle.model.normalizeSkillLevel
import com.skillcircle.model.parseDeclaredTeachSkillLevels
import com.skillcircle.model.parseTeachSkillEntries
import com.skillcircle.model.parseWantSkillList
import com.skillcircle.model.rankReciprocalMatches
import com.skillcircle.model.slugifySkillId
import com.skillcircle.resources.Res
import com.skillcircle.resources.avatar_james
import com.skillcircle.model.defaultFutureSwapDateTime
import com.skillcircle.model.dobBounds
import com.skillcircle.model.escapeSqlLikePattern
import com.skillcircle.model.evaluateWorkshopJoinGuard
import com.skillcircle.model.formatEpochMillisAsIsoUtc
import com.skillcircle.model.formatTime12
import com.skillcircle.model.formatTimeRange12
import com.skillcircle.model.formatNotificationTimestamp
import com.skillcircle.model.hasMoreSearchPages
import com.skillcircle.model.hasScheduleConflict
import com.skillcircle.model.isAllowedExternalWebUrl
import com.skillcircle.model.isAuthCallbackDeepLink
import com.skillcircle.model.isFutureScheduledSlot
import com.skillcircle.model.isUserScopedStorageKey
import com.skillcircle.model.isProminentNotificationKind
import com.skillcircle.model.CLASS_REMINDER_LEAD_TIME_MS
import com.skillcircle.model.PushNotificationTarget
import com.skillcircle.model.computeClassReminderPlan
import com.skillcircle.model.computeClassReminderPlans
import com.skillcircle.model.mapBackendNotificationToUi
import com.skillcircle.model.parsePushNotificationTarget
import com.skillcircle.model.resolveUnreadNotificationBadgeCount
import com.skillcircle.model.matchesMemberSearchLiterally
import com.skillcircle.model.normalizeSearchPage
import com.skillcircle.model.parseAuthDeepLink
import com.skillcircle.model.parseIsoInstantToEpochMillis
import com.skillcircle.model.validateAuthDeepLinkAccount
import com.skillcircle.model.resetUserScopedCommunities
import com.skillcircle.model.resetUserScopedWorkshops
import com.skillcircle.model.resolveAccountDeletionErrorMessage
import com.skillcircle.model.resolveBackDismissalTarget
import com.skillcircle.model.resolveDisplayedRating
import com.skillcircle.model.resolveNotificationSwapTab
import com.skillcircle.model.resolvePushTokenSyncPlan
import com.skillcircle.model.resolveRememberedEmailForSave
import com.skillcircle.model.resolveRememberedEmailOnLogout
import com.skillcircle.model.formatWorkshopCostLabel
import com.skillcircle.model.resolveSwapDisplayTime
import com.skillcircle.model.resolveWorkshopAction
import com.skillcircle.model.resolveWorkshopAfterToggle
import com.skillcircle.model.resolveWorkshopAfterWaitlistToggle
import com.skillcircle.model.rollbackNotificationReadState
import com.skillcircle.model.validateCommunityName
import com.skillcircle.model.validateDobAgeRange
import com.skillcircle.model.validateEmail
import com.skillcircle.model.validateFutureDateTime
import com.skillcircle.model.validateFutureInstantTimestamp
import com.skillcircle.model.validateFutureScheduleProposal
import com.skillcircle.model.validateOnboardingCompleteness
import com.skillcircle.model.validatePasswordStrength
import com.skillcircle.model.validatePhone
import com.skillcircle.model.validateProfileDob
import com.skillcircle.model.validateProfileUpdate
import com.skillcircle.model.validateTextLength
import com.skillcircle.model.validateUsernameFull
import com.skillcircle.model.validateWorkLink
import com.skillcircle.model.workshopJoinGuardMessage
import com.skillcircle.platform.AppStorage
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SkillCircleFeaturesTest {

    @Test
    fun sqlLikeEscapingNeutralizesWildcards() {
        assertEquals("100\\%\\_test\\\\path", escapeSqlLikePattern("100%_test\\path"))
        assertEquals("\\\\\\%", escapeSqlLikePattern("\\%"))
        assertEquals("\\\\\\_", escapeSqlLikePattern("\\_"))
        assertEquals("guitar", escapeSqlLikePattern("guitar"))
        val (lim, off) = normalizeSearchPage(500, -10)
        assertEquals(50, lim)
        assertEquals(0, off)
        assertEquals(1 to 0, normalizeSearchPage(0, 0))
        assertEquals(1 to 25, normalizeSearchPage(-5, 25))
        assertTrue(hasMoreSearchPages(25, 25))
        assertFalse(hasMoreSearchPages(24, 25))
        assertTrue(hasMoreSearchPages(50, 500))
        assertFalse(hasMoreSearchPages(49, 500))
    }

    @Test
    fun literalMemberSearchAndPublicFieldsExcludeWildcardsAndContacts() {
        assertTrue(
            matchesMemberSearchLiterally("a_b_user", "Alice", "Dev", "Coder", "Rust", "a_b")
        )
        assertFalse(
            matchesMemberSearchLiterally("axbuser", "Axb", "Dev", "Coder", "Chess", "a_b")
        )
        assertTrue(
            matchesMemberSearchLiterally("pct", "Pat", "Lee", "Coach", "100% Acoustic", "%")
        )
        assertFalse(
            matchesMemberSearchLiterally("plain", "Plain", "User", "Teacher", "Piano", "%")
        )
        assertTrue(
            matchesMemberSearchLiterally("esc", "Eve", "Ray", "Design\\Art", "C\\_Test", "\\_")
        )
        assertFalse(
            matchesMemberSearchLiterally("plain", "Plain", "User", "Teacher", "Piano", "\\")
        )
        assertFalse(
            matchesMemberSearchLiterally("alice_dev", "Alice", "Dev", "Teacher", "Piano", "@")
        )
        assertTrue(
            matchesMemberSearchLiterally("alice_dev", "Alice", "Dev", "Teacher", "Piano", "@alice_d")
        )
        assertTrue(
            matchesMemberSearchLiterally("alice_dev", "Alice", "Dev", "Teacher", "Piano", "   ")
        )

        val descriptor = MemberDirectoryRow.serializer().descriptor
        val fields = (0 until descriptor.elementsCount).map { descriptor.getElementName(it).lowercase() }.toSet()
        assertFalse("email" in fields)
        assertFalse("phone" in fields)
        assertTrue("username" in fields)
    }

    @Test
    fun validatorsCoverBoundaryAndInvalidInputs() {
        // Email: valid, empty, too long, missing TLD, bad dots, bad domain labels
        assertNull(validateEmail("student@college.edu"))
        assertNull(validateEmail("first.last+tag@sub.example.co.in"))
        assertNotNull(validateEmail("not-an-email"))
        assertNotNull(validateEmail("user@"))
        assertNotNull(validateEmail("user@domain"))
        assertNotNull(validateEmail("@domain.com"))
        assertNotNull(validateEmail(".user@domain.com"))
        assertNotNull(validateEmail("user.@domain.com"))
        assertNotNull(validateEmail("user..name@domain.com"))
        assertNotNull(validateEmail("user@-domain.com"))
        assertNotNull(validateEmail("user@domain-.com"))
        assertNotNull(validateEmail("user@domain..com"))
        assertNotNull(validateEmail("a".repeat(250) + "@b.com"))
        assertNotNull(validateEmail(""))
        assertNotNull(validateEmail("   "))

        // Password strength: 8..128 chars with at least one letter and one digit
        assertNull(validatePasswordStrength("SwapPass123"))
        assertNull(validatePasswordStrength("a1" + "b".repeat(6))) // exact min 8
        assertNull(validatePasswordStrength("a1" + "b".repeat(MAX_PASSWORD_LENGTH - 2))) // exact max 128
        assertNotNull(validatePasswordStrength("short1")) // 6 chars (old weak rule)
        assertNotNull(validatePasswordStrength("abc1234")) // 7 chars
        assertNotNull(validatePasswordStrength("a1" + "b".repeat(MAX_PASSWORD_LENGTH - 1))) // 129 chars
        assertNotNull(validatePasswordStrength("onlyletters"))
        assertNotNull(validatePasswordStrength("12345678"))
        assertNotNull(validatePasswordStrength(""))

        // Phone: optional when not required, 7..15 digits, rejects letters/too short/too long
        assertNull(validatePhone("+91 98765 43210"))
        assertNull(validatePhone("1234567")) // exact min 7 digits
        assertNull(validatePhone("+123456789012345")) // exact max 15 digits
        assertNull(validatePhone("", required = false))
        assertNotNull(validatePhone("", required = true))
        assertNotNull(validatePhone("123"))
        assertNotNull(validatePhone("123456")) // 6 digits
        assertNotNull(validatePhone("+1234567890123456")) // 16 digits
        assertNotNull(validatePhone("987-abc-3210"))

        // Username: 3..24 chars, reserved words, dot rules
        assertNull(validateUsernameFull("@aarav_dev"))
        assertNull(validateUsernameFull("abc")) // exact min 3
        assertNull(validateUsernameFull("a".repeat(24))) // exact max 24
        assertNotNull(validateUsernameFull("a".repeat(25)))
        RESERVED_USERNAMES.forEach { reserved ->
            assertNotNull(validateUsernameFull(reserved), "Expected reserved username '$reserved' to be rejected")
            assertNotNull(validateUsernameFull("@${reserved.uppercase()}"))
        }
        assertNotNull(validateUsernameFull(".alice"))
        assertNotNull(validateUsernameFull("alice."))
        assertNotNull(validateUsernameFull("a..b"))
        assertNotNull(validateUsernameFull("ab"))
        assertNotNull(validateUsernameFull(""))

        // DOB age range & bounds (13..100 years inclusive)
        val today = CalendarDate(2026, 12, 25)
        val (minDob, maxDob) = dobBounds(today)
        assertEquals(CalendarDate(1926, 12, 25), minDob)
        assertEquals(CalendarDate(2013, 12, 25), maxDob)
        assertNull(validateDobAgeRange(CalendarDate(2003, 5, 6), today))
        assertNull(validateDobAgeRange(minDob, today)) // exact 100
        assertNull(validateDobAgeRange(maxDob, today)) // exact 13
        assertNotNull(validateDobAgeRange(CalendarDate(1926, 12, 24), today)) // 100 + 1 day too old
        assertNotNull(validateDobAgeRange(CalendarDate(2013, 12, 26), today)) // 1 day under 13
        assertNotNull(validateDobAgeRange(CalendarDate(2020, 1, 1), today))
        assertNotNull(validateDobAgeRange(CalendarDate(2028, 1, 1), today))
        assertNotNull(validateDobAgeRange(CalendarDate(1900, 1, 1), today))
        assertNotNull(validateDobAgeRange(CalendarDate(2003, 2, 30), today))
        assertNull(validateProfileDob(2003, 4, 6, today)) // 0-based May
        assertNotNull(validateProfileDob(2003, 12, 6, today)) // invalid 0-based month

        // Leap-year DOB bounds on Feb 29
        val leapToday = CalendarDate(2024, 2, 29)
        val (leapMin, leapMax) = dobBounds(leapToday)
        assertNull(validateDobAgeRange(leapMin, leapToday))
        assertNull(validateDobAgeRange(leapMax, leapToday))

        assertNull(validateWorkLink("https://skillcircle.app/portfolio"))
        assertNotNull(validateWorkLink("javascript:alert(1)"))
        assertNotNull(validateWorkLink("https://skillcircle.app/" + "a".repeat(250)))

        // Text length limits: empty, exact limit, too long
        assertNull(validateTextLength("Short bio", "Bio", MAX_BIO_LENGTH, required = true))
        assertNull(validateTextLength("a".repeat(MAX_BIO_LENGTH), "Bio", MAX_BIO_LENGTH, required = true))
        assertNotNull(validateTextLength("a".repeat(MAX_BIO_LENGTH + 1), "Bio", MAX_BIO_LENGTH))
        assertNull(validateTextLength("a".repeat(MAX_LOCATION_LENGTH), "Location", MAX_LOCATION_LENGTH))
        assertNotNull(validateTextLength("a".repeat(MAX_LOCATION_LENGTH + 1), "Location", MAX_LOCATION_LENGTH))
        assertNull(validateTextLength("a".repeat(MAX_SKILL_NAME_LENGTH), "Skill name", MAX_SKILL_NAME_LENGTH, required = true))
        assertNotNull(validateTextLength("a".repeat(MAX_SKILL_NAME_LENGTH + 1), "Skill name", MAX_SKILL_NAME_LENGTH, required = true))
        assertNotNull(validateTextLength("   ", "Skill name", MAX_SKILL_NAME_LENGTH, required = true))
        assertNull(validateTextLength("a".repeat(MAX_MESSAGE_LENGTH), "Message", MAX_MESSAGE_LENGTH, required = true))
        assertNotNull(validateTextLength("a".repeat(MAX_MESSAGE_LENGTH + 1), "Message", MAX_MESSAGE_LENGTH, required = true))
        assertNull(validateTextLength("a".repeat(MAX_SWAP_NOTE_LENGTH), "Session note", MAX_SWAP_NOTE_LENGTH))
        assertNotNull(validateTextLength("a".repeat(MAX_SWAP_NOTE_LENGTH + 1), "Session note", MAX_SWAP_NOTE_LENGTH))
        assertNotNull(validateTextLength("", "Bio", 20, required = true))
        assertNotNull(validateTextLength("a".repeat(25), "Bio", 20))

        // Community name: min 3, max 60, case-insensitive/trimmed duplicate
        assertNull(validateCommunityName("Guitar Circle", listOf("Piano Club")))
        assertNull(validateCommunityName("abc", emptyList())) // exact min 3
        assertNull(validateCommunityName("a".repeat(MAX_COMMUNITY_NAME_LENGTH), emptyList())) // exact max 60
        assertNotNull(validateCommunityName("a".repeat(MAX_COMMUNITY_NAME_LENGTH + 1), emptyList()))
        assertNotNull(validateCommunityName("piano club", listOf("Piano Club")))
        assertNotNull(validateCommunityName("  Piano Club  ", listOf("piano club")))
        assertNotNull(validateCommunityName("ab", emptyList()))
        assertNotNull(validateCommunityName("   ", emptyList()))

        // Profile update guard blocks bad data while allowing unchanged legacy fields
        val base = UserProfile(firstName = "Aarav", lastName = "Shah", username = "aarav_dev", email = "aarav@example.com")
        assertNull(validateProfileUpdate(base, base.copy(description = "Hello"), today))
        assertNotNull(validateProfileUpdate(base, base.copy(firstName = "x".repeat(MAX_NAME_LENGTH + 1)), today))
        assertNotNull(validateProfileUpdate(base, base.copy(email = "bad@email"), today))
        assertNotNull(validateProfileUpdate(base, base.copy(phone = "123"), today))
        assertNotNull(validateProfileUpdate(base, base.copy(username = "admin"), today))
        assertNotNull(validateProfileUpdate(base, base.copy(location = "x".repeat(MAX_LOCATION_LENGTH + 1)), today))
        assertNotNull(validateProfileUpdate(base, base.copy(description = "x".repeat(MAX_BIO_LENGTH + 1)), today))
        assertNotNull(validateProfileUpdate(base, base.copy(skillOwned = "x".repeat(MAX_PROFILE_SKILLS_LENGTH + 1)), today))
        assertNotNull(validateProfileUpdate(base, base.copy(achievements = "x".repeat(MAX_PROFILE_SKILLS_LENGTH + 1)), today))
        assertNotNull(validateProfileUpdate(base, base.copy(workLink = "ftp://example.com"), today))
        assertNotNull(validateProfileUpdate(base, base.copy(dobYear = 2020), today))
        assertNotNull(validateProfileUpdate(base, base.copy(dobYear = 1900), today))
    }

    @Test
    fun reciprocalMatchingRanksMutualPartnerFirst() {
        val mutual = computeReciprocalMatch(
            myTeachSkills = listOf("Guitar"),
            myWantSkills = listOf("Python"),
            myLanguage = "English",
            myMode = "Online",
            myFreeDays = setOf(0, 2),
            candidateTeachSkills = listOf("Python"),
            candidateWantSkills = listOf("Guitar"),
            candidateLanguage = "English",
            candidateMode = "Online",
            candidateFreeDays = setOf(2, 4)
        )
        val oneWay = computeReciprocalMatch(
            myTeachSkills = listOf("Guitar"),
            myWantSkills = listOf("Python"),
            myLanguage = "English",
            myMode = "Online",
            myFreeDays = setOf(0),
            candidateTeachSkills = listOf("Python"),
            candidateWantSkills = listOf("Cooking")
        )
        val none = computeReciprocalMatch(
            myTeachSkills = listOf("Guitar"),
            myWantSkills = listOf("Python"),
            myLanguage = "English",
            myMode = "Online",
            myFreeDays = setOf(0),
            candidateTeachSkills = listOf("Pottery"),
            candidateWantSkills = listOf("Tennis")
        )

        assertTrue(mutual.isReciprocal)
        assertTrue(mutual.score > oneWay.score)
        assertTrue(oneWay.score > none.score)
        assertEquals(0, none.score)
        assertTrue(mutual.reason.contains("Python") && mutual.reason.contains("Guitar"))
    }

    @Test
    fun workshopJoinGuardBlocksFullAndZeroBalance() {
        val open = WorkshopItem("w1", "Guitar Jam", "Host", "Sat", "Online", filledSeats = 5, totalSeats = 10, joined = false, creditCost = 1)
        val multiCredit = open.copy(creditCost = 2)
        val free = open.copy(creditCost = 0)
        val full = open.copy(filledSeats = 10)
        val overfilled = open.copy(filledSeats = 12)
        val zeroSeats = open.copy(filledSeats = 0, totalSeats = 0)
        val joined = full.copy(joined = true)

        assertEquals(WorkshopJoinGuard.ALLOW_JOIN, evaluateWorkshopJoinGuard(open, availableCredits = 2, creditCost = open.creditCost))
        assertEquals(WorkshopJoinGuard.ALLOW_JOIN, evaluateWorkshopJoinGuard(free, availableCredits = 0, creditCost = free.creditCost))
        assertEquals(WorkshopJoinGuard.INSUFFICIENT_CREDITS, evaluateWorkshopJoinGuard(open, availableCredits = 0, creditCost = open.creditCost))
        assertEquals(WorkshopJoinGuard.INSUFFICIENT_CREDITS, evaluateWorkshopJoinGuard(multiCredit, availableCredits = 1, creditCost = multiCredit.creditCost))
        assertEquals(WorkshopJoinGuard.ALREADY_FULL, evaluateWorkshopJoinGuard(full, availableCredits = 5, creditCost = full.creditCost))
        assertEquals(WorkshopJoinGuard.ALREADY_FULL, evaluateWorkshopJoinGuard(overfilled, availableCredits = 5, creditCost = overfilled.creditCost))
        assertEquals(WorkshopJoinGuard.ALREADY_FULL, evaluateWorkshopJoinGuard(zeroSeats, availableCredits = 5, creditCost = zeroSeats.creditCost))
        assertEquals(WorkshopJoinGuard.ALLOW_LEAVE, evaluateWorkshopJoinGuard(joined, availableCredits = 0, creditCost = joined.creditCost))

        assertEquals("This workshop is full. No seats are currently available.", workshopJoinGuardMessage(WorkshopJoinGuard.ALREADY_FULL))
        assertEquals("You need at least 1 time credit to join this workshop.", workshopJoinGuardMessage(WorkshopJoinGuard.INSUFFICIENT_CREDITS, creditCost = 1))
        assertEquals("You need at least 2 time credits to join this workshop.", workshopJoinGuardMessage(WorkshopJoinGuard.INSUFFICIENT_CREDITS, creditCost = 2))
        assertNull(workshopJoinGuardMessage(WorkshopJoinGuard.ALLOW_JOIN))
        assertNull(workshopJoinGuardMessage(WorkshopJoinGuard.ALLOW_LEAVE))
    }

    @Test
    fun workshopToggleResolutionHandlesAtomicServerResults() {
        val open = WorkshopItem("w1", "Guitar Jam", "Host", "Sat", "Online", filledSeats = 5, totalSeats = 10, joined = false)

        val joined = resolveWorkshopAfterToggle(open, joining = true, applied = true, duplicate = false, serverFilledSeats = 6, serverTotalSeats = 10)
        assertTrue(joined.joined)
        assertEquals(6, joined.filledSeats)

        // Duplicate join must not double-increment seats
        val dupJoin = resolveWorkshopAfterToggle(joined, joining = true, applied = false, duplicate = true, serverFilledSeats = 6, serverTotalSeats = 10)
        assertTrue(dupJoin.joined)
        assertEquals(6, dupJoin.filledSeats)

        // Unconfirmed no-op result must not flip joined state or mutate seats
        val rejected = resolveWorkshopAfterToggle(open, joining = true, applied = false, duplicate = false)
        assertFalse(rejected.joined)
        assertEquals(5, rejected.filledSeats)

        // Leave restores seat from server count
        val left = resolveWorkshopAfterToggle(joined, joining = false, applied = true, duplicate = false, serverFilledSeats = 5, serverTotalSeats = 10)
        assertFalse(left.joined)
        assertEquals(5, left.filledSeats)

        // Fallback when server omits filled_seats still clamps safely
        val clampedLeave = resolveWorkshopAfterToggle(open.copy(joined = true, filledSeats = 0), joining = false, applied = true, duplicate = false)
        assertFalse(clampedLeave.joined)
        assertEquals(0, clampedLeave.filledSeats)
        val clampedJoin = resolveWorkshopAfterToggle(open.copy(filledSeats = 10), joining = true, applied = true, duplicate = false)
        assertTrue(clampedJoin.joined)
        assertEquals(10, clampedJoin.filledSeats)
    }

    @Test
    fun futureScheduleValidationAndDoubleBookingWork() {
        val today = CalendarDate(2026, 12, 25)
        val yesterday = CalendarDate(2026, 12, 24)
        val tomorrow = CalendarDate(2026, 12, 26)

        assertFalse(isFutureScheduledSlot(yesterday, "5:00 - 6:00 pm", today))
        assertTrue(isFutureScheduledSlot(tomorrow, "10:00 - 11:00 am", today))
        assertFalse(isFutureScheduledSlot(today, "9:00 - 10:00 am", today, nowMinutesOfDay = 12 * 60))
        assertTrue(isFutureScheduledSlot(today, "5:00 - 6:00 pm", today, nowMinutesOfDay = 12 * 60))
        assertNotNull(validateFutureScheduleProposal(yesterday, "5:00 pm", today))
        assertNull(validateFutureScheduleProposal(tomorrow, "5:00 pm", today))

        val existing = listOf(
            ScheduledClass(
                id = "c1",
                monthName = "December",
                dayOfMonth = 26,
                year = 2026,
                timingLabel = "5:00 - 6:00 pm",
                totalDays = 1,
                gapDays = 0,
                note = "",
                partnerName = "Bob",
                topic = "Guitar",
                status = ScheduledClassStatus.SCHEDULED
            )
        )
        assertTrue(hasScheduleConflict(existing, tomorrow, "5:00 - 6:00 pm"))
        assertFalse(hasScheduleConflict(existing, tomorrow, "7:00 - 8:00 pm"))
    }

    @Test
    fun onboardingCompletenessAndReviewsCalculateAccurately() {
        assertNotNull(validateOnboardingCompleteness(emptyList(), listOf("Piano"), listOf(0)))
        assertNotNull(validateOnboardingCompleteness(listOf(TeachSkillEntry("Guitar")), emptyList(), listOf(0)))
        assertNotNull(validateOnboardingCompleteness(listOf(TeachSkillEntry("Guitar")), listOf("Piano"), emptyList()))
        assertNull(validateOnboardingCompleteness(listOf(TeachSkillEntry("Guitar")), listOf("Piano"), listOf(0)))

        val comp = calculateProfileCompleteness("Aarav Shah", listOf(TeachSkillEntry("Guitar")), listOf("Piano"), listOf(0), "Friendly musician teaching acoustic chords.")
        assertEquals(5, comp.completedSteps)
        assertEquals(100, comp.percent)
        assertTrue(comp.isMatchable)
        assertTrue(comp.isComplete)
        assertTrue(comp.requiredMissingItems.isEmpty())

        // Missing availability must mark profile unmatchable
        val missingAvailability = calculateProfileCompleteness("Aarav Shah", listOf(TeachSkillEntry("Guitar")), listOf("Piano"), emptyList(), "Friendly musician teaching acoustic chords.")
        assertEquals(4, missingAvailability.completedSteps)
        assertEquals(80, missingAvailability.percent)
        assertFalse(missingAvailability.isMatchable)
        assertFalse(missingAvailability.isComplete)
        assertEquals(listOf(COMPLETENESS_ITEM_AVAILABILITY), missingAvailability.requiredMissingItems)

        // Missing teach or learn skill must also mark profile unmatchable
        val missingTeach = calculateProfileCompleteness("Aarav Shah", emptyList(), listOf("Piano"), listOf(0), "Friendly musician teaching acoustic chords.")
        assertFalse(missingTeach.isMatchable)
        assertEquals(listOf(COMPLETENESS_ITEM_TEACH_SKILL), missingTeach.requiredMissingItems)

        val missingLearn = calculateProfileCompleteness("Aarav Shah", listOf(TeachSkillEntry("Guitar")), emptyList(), listOf(0), "Friendly musician teaching acoustic chords.")
        assertFalse(missingLearn.isMatchable)
        assertEquals(listOf(COMPLETENESS_ITEM_LEARN_SKILL), missingLearn.requiredMissingItems)

        // Optional-only items missing (name, bio) still leave profile matchable
        val optionalMissing = calculateProfileCompleteness("", listOf(TeachSkillEntry("Guitar")), listOf("Piano"), listOf(0), "hi")
        assertEquals(3, optionalMissing.completedSteps)
        assertEquals(60, optionalMissing.percent)
        assertTrue(optionalMissing.isMatchable)
        assertFalse(optionalMissing.isComplete)
        assertTrue(optionalMissing.requiredMissingItems.isEmpty())
        assertEquals(listOf(COMPLETENESS_ITEM_NAME, COMPLETENESS_ITEM_BIO), optionalMissing.missingItems)

        // Required missing list and step/route resolution
        assertEquals(
            listOf(COMPLETENESS_ITEM_TEACH_SKILL, COMPLETENESS_ITEM_LEARN_SKILL, COMPLETENESS_ITEM_AVAILABILITY),
            missingOnboardingRequirements(emptyList(), emptyList(), emptyList())
        )
        assertEquals(
            listOf(COMPLETENESS_ITEM_AVAILABILITY),
            missingOnboardingRequirements(listOf(TeachSkillEntry("Guitar")), listOf("Piano"), emptyList())
        )
        assertTrue(missingOnboardingRequirements(listOf(TeachSkillEntry("Guitar")), listOf("Piano"), listOf(1)).isEmpty())

        assertEquals(AppRoute.PersonalCore(fromAccount = false), resolveOnboardingStepRoute(emptyList(), listOf("Piano"), listOf(0)))
        assertEquals(AppRoute.PersonalCore(fromAccount = false), resolveOnboardingStepRoute(listOf(TeachSkillEntry("Guitar")), emptyList(), listOf(0)))
        assertEquals(AppRoute.PersonalAvailability(fromAccount = false), resolveOnboardingStepRoute(listOf(TeachSkillEntry("Guitar")), listOf("Piano"), emptyList()))
        assertNull(resolveOnboardingStepRoute(listOf(TeachSkillEntry("Guitar")), listOf("Piano"), listOf(0)))

        assertEquals(AppRoute.PersonalCore(fromAccount = true), resolveCompletenessSetupRoute(COMPLETENESS_ITEM_TEACH_SKILL, fromAccount = true))
        assertEquals(AppRoute.PersonalCore(fromAccount = false), resolveCompletenessSetupRoute(COMPLETENESS_ITEM_LEARN_SKILL, fromAccount = false))
        assertEquals(AppRoute.PersonalAvailability(fromAccount = true), resolveCompletenessSetupRoute(COMPLETENESS_ITEM_AVAILABILITY, fromAccount = true))
        assertEquals(AppRoute.PersonalBio(fromAccount = true), resolveCompletenessSetupRoute(COMPLETENESS_ITEM_NAME, fromAccount = true))
        assertEquals(AppRoute.PersonalBio(fromAccount = false), resolveCompletenessSetupRoute(COMPLETENESS_ITEM_BIO, fromAccount = false))

        // Finish setup prompt must wait until logged in & profile loaded, and hide when matchable
        assertFalse(shouldShowFinishSetupPrompt(isLoggedIn = false, hasLoadedProfile = true, completeness = missingAvailability))
        assertFalse(shouldShowFinishSetupPrompt(isLoggedIn = true, hasLoadedProfile = false, completeness = missingAvailability))
        assertFalse(shouldShowFinishSetupPrompt(isLoggedIn = true, hasLoadedProfile = true, completeness = optionalMissing))
        assertFalse(shouldShowFinishSetupPrompt(isLoggedIn = true, hasLoadedProfile = true, completeness = comp))
        assertTrue(shouldShowFinishSetupPrompt(isLoggedIn = true, hasLoadedProfile = true, completeness = missingAvailability))
        assertTrue(shouldShowFinishSetupPrompt(isLoggedIn = true, hasLoadedProfile = true, completeness = missingTeach))
        assertTrue(shouldShowFinishSetupPrompt(isLoggedIn = true, hasLoadedProfile = true, completeness = missingLearn))

        val reviews = listOf(
            UserReview("r1", "s1", "u1", "u2", "Alice", stars = 5),
            UserReview("r2", "s2", "u3", "u2", "Bob", stars = 4)
        )
        assertEquals(4.5f, computeAverageRating(reviews))
        assertEquals(0f, computeAverageRating(emptyList()))
        // Matches Postgres round(avg(stars)::numeric, 1) (5 + 5 + 4) / 3 = 4.666... -> 4.7
        val roundedReviews = listOf(
            UserReview("r1", "s1", "u1", "u2", "Alice", stars = 5),
            UserReview("r2", "s2", "u3", "u2", "Bob", stars = 5),
            UserReview("r3", "s3", "u4", "u2", "Cara", stars = 4)
        )
        assertEquals(4.7f, computeAverageRating(roundedReviews))
        assertEquals("No reviews yet", formatReviewCountLabel(0))
        assertEquals("1 review", formatReviewCountLabel(1))
        assertEquals("3 reviews", formatReviewCountLabel(3))

        // Once reviews are loaded for a user, empty reviews must return 0f (never a stale fallback)
        assertEquals(4.5f, resolveDisplayedRating(loadedReviews = reviews, fallbackRating = 4.9f))
        assertEquals(0f, resolveDisplayedRating(loadedReviews = emptyList(), fallbackRating = 4.8f))
        assertEquals(4.2f, resolveDisplayedRating(loadedReviews = null, fallbackRating = 4.2f))
        assertEquals(5.0f, resolveDisplayedRating(loadedReviews = null, fallbackRating = 6.0f))
        assertEquals(0f, resolveDisplayedRating(loadedReviews = null, fallbackRating = -1.0f))

        // MentorRow defaults must not fabricate ratings or experience years
        val defaultMentorRow = MentorRow(id = "u_new", name = "New Member", role = "Guitar")
        assertEquals(0f, defaultMentorRow.rating)
        assertEquals(0, defaultMentorRow.experienceYears)
        assertEquals(0, defaultMentorRow.reviewsCount)
    }

    @Test
    fun reciprocalMatchDoesNotFabricateWantSkillsWhenEmpty() {
        val noDeclaredWants = computeReciprocalMatch(
            myTeachSkills = listOf("Guitar"),
            myWantSkills = listOf("Python"),
            myLanguage = "English",
            myMode = "Online",
            myFreeDays = setOf(0),
            candidateTeachSkills = listOf("Guitar", "Audio"),
            candidateWantSkills = emptyList()
        )
        assertFalse(noDeclaredWants.isReciprocal)
        assertTrue(noDeclaredWants.wantsWhatITeach.isEmpty())
        assertEquals(0, noDeclaredWants.score)
    }

    @Test
    fun reciprocalMatchUsesTwoWayOverlapLevelLanguageModeAndAvailability() {
        val fullFit = computeReciprocalMatch(
            myTeachSkills = listOf("Guitar"),
            myWantSkills = listOf("Python"),
            myLanguage = "English",
            myMode = "Online",
            myFreeDays = setOf(0, 2, 4),
            candidateTeachSkills = listOf("Python"),
            candidateWantSkills = listOf("Guitar"),
            candidateLanguage = "English",
            candidateMode = "Online",
            candidateFreeDays = setOf(0, 2),
            myTeachSkillLevels = mapOf("guitar" to "Intermediate"),
            candidateTeachSkillLevels = mapOf("python" to "Intermediate")
        )
        val levelGap = computeReciprocalMatch(
            myTeachSkills = listOf("Guitar"),
            myWantSkills = listOf("Python"),
            myLanguage = "English",
            myMode = "Online",
            myFreeDays = setOf(0, 2, 4),
            candidateTeachSkills = listOf("Python"),
            candidateWantSkills = listOf("Guitar"),
            candidateLanguage = "English",
            candidateMode = "Online",
            candidateFreeDays = setOf(0, 2),
            myTeachSkillLevels = mapOf("guitar" to "Beginner"),
            candidateTeachSkillLevels = mapOf("python" to "Advanced")
        )
        val diffLang = computeReciprocalMatch(
            myTeachSkills = listOf("Guitar"),
            myWantSkills = listOf("Python"),
            myLanguage = "English",
            myMode = "Online",
            myFreeDays = setOf(0, 2, 4),
            candidateTeachSkills = listOf("Python"),
            candidateWantSkills = listOf("Guitar"),
            candidateLanguage = "Spanish",
            candidateMode = "Online",
            candidateFreeDays = setOf(0, 2),
            myTeachSkillLevels = mapOf("guitar" to "Intermediate"),
            candidateTeachSkillLevels = mapOf("python" to "Intermediate")
        )
        val diffMode = computeReciprocalMatch(
            myTeachSkills = listOf("Guitar"),
            myWantSkills = listOf("Python"),
            myLanguage = "English",
            myMode = "Online",
            myFreeDays = setOf(0, 2, 4),
            candidateTeachSkills = listOf("Python"),
            candidateWantSkills = listOf("Guitar"),
            candidateLanguage = "English",
            candidateMode = "In person",
            candidateFreeDays = setOf(0, 2),
            myTeachSkillLevels = mapOf("guitar" to "Intermediate"),
            candidateTeachSkillLevels = mapOf("python" to "Intermediate")
        )
        val noDayOverlap = computeReciprocalMatch(
            myTeachSkills = listOf("Guitar"),
            myWantSkills = listOf("Python"),
            myLanguage = "English",
            myMode = "Online",
            myFreeDays = setOf(0, 2, 4),
            candidateTeachSkills = listOf("Python"),
            candidateWantSkills = listOf("Guitar"),
            candidateLanguage = "English",
            candidateMode = "Online",
            candidateFreeDays = setOf(5, 6),
            myTeachSkillLevels = mapOf("guitar" to "Intermediate"),
            candidateTeachSkillLevels = mapOf("python" to "Intermediate")
        )
        val unknownCandidateMeta = computeReciprocalMatch(
            myTeachSkills = listOf("Guitar"),
            myWantSkills = listOf("Python"),
            myLanguage = "English",
            myMode = "Both",
            myFreeDays = setOf(0, 2),
            candidateTeachSkills = listOf("Python"),
            candidateWantSkills = listOf("Guitar")
        )

        assertTrue(fullFit.isReciprocal)
        assertEquals("Teaches Python, wants Guitar", fullFit.reason)
        assertEquals(6, fullFit.levelScore)
        assertTrue(fullFit.languageMatched)
        assertTrue(fullFit.modeMatched)
        assertEquals(2, fullFit.overlappingDaysCount)

        assertTrue(fullFit.score > levelGap.score)
        assertTrue(fullFit.score > diffLang.score)
        assertTrue(fullFit.score > diffMode.score)
        assertTrue(fullFit.score > noDayOverlap.score)

        // Blank candidate metadata must not earn fabricated bonus points
        assertEquals(0, unknownCandidateMeta.levelScore)
        assertFalse(unknownCandidateMeta.languageMatched)
        assertFalse(unknownCandidateMeta.modeMatched)
        assertEquals(0, unknownCandidateMeta.overlappingDaysCount)
        assertEquals(76, unknownCandidateMeta.score)
    }

    @Test
    fun skillMatchingAvoidsSubstringFalsePositivesAndParsesLevels() {
        val raw = "Guitar (Advanced), Python, Drums (Beginner)"
        val entries = parseTeachSkillEntries(raw, DEFAULT_SKILL_LEVELS)
        assertEquals(listOf("Guitar", "Python", "Drums"), entries.map { it.name })
        assertEquals(listOf("Advanced", "Intermediate", "Beginner"), entries.map { it.level })

        // Only explicitly annotated skills get declared levels (no fabricated Intermediate)
        val declaredLevels = parseDeclaredTeachSkillLevels(raw, DEFAULT_SKILL_LEVELS)
        assertEquals("Advanced", declaredLevels["guitar"])
        assertEquals("Beginner", declaredLevels["drums"])
        assertNull(declaredLevels["python"])

        assertEquals(listOf("Python", "Piano"), parseWantSkillList(" Python , , Piano "))

        val javaVsJs = computeReciprocalMatch(
            myTeachSkills = listOf("Java"),
            myWantSkills = listOf("Art"),
            myLanguage = "English",
            myMode = "Online",
            myFreeDays = setOf(0),
            candidateTeachSkills = listOf("Dart"),
            candidateWantSkills = listOf("JavaScript")
        )
        assertEquals(0, javaVsJs.score)
        assertFalse(javaVsJs.isReciprocal)

        val phraseMatch = computeReciprocalMatch(
            myTeachSkills = listOf("Guitar"),
            myWantSkills = listOf("Python"),
            myLanguage = "English",
            myMode = "Online",
            myFreeDays = setOf(0),
            candidateTeachSkills = listOf("Python Programming"),
            candidateWantSkills = listOf("Acoustic Guitar")
        )
        assertTrue(phraseMatch.isReciprocal)
        assertEquals("Teaches Python Programming, wants Acoustic Guitar", phraseMatch.reason)
    }

    @Test
    fun twoAccountReciprocalRankingPlacesEachPartnerFirst() {
        fun makeMember(
            id: String,
            name: String,
            teachRaw: String,
            wantRaw: String,
            rating: Float = 0f,
            language: String = "English",
            mode: String = "Online",
            freeDays: List<Int> = listOf(0, 2)
        ): Mentor {
            val teachEntries = parseTeachSkillEntries(teachRaw)
            val wants = parseWantSkillList(wantRaw)
            return Mentor(
                id = id,
                name = name,
                role = teachEntries.firstOrNull()?.name ?: "Member",
                rating = rating,
                experienceYears = 0,
                likesLabel = "0",
                swapsLabel = "0",
                reviewsCount = 0,
                avatar = Res.drawable.avatar_james,
                phone = "",
                email = "",
                linkedInUrl = "",
                description = "",
                achievements = wants,
                categoryTags = teachEntries.map { it.name },
                username = id,
                language = language,
                preferredMode = mode,
                freeDays = freeDays,
                teachSkills = teachEntries.map { it.name },
                wantSkills = wants,
                teachSkillLevels = parseDeclaredTeachSkillLevels(teachRaw)
            )
        }

        val accountA = makeMember("acc_a", "Account A", "Guitar (Intermediate)", "Python", rating = 4.2f)
        val accountB = makeMember("acc_b", "Account B", "Python (Intermediate)", "Guitar", rating = 4.0f)
        val oneWayForA = makeMember("acc_c", "Account C", "Python (Intermediate)", "Cooking", rating = 5.0f)
        val oneWayForB = makeMember("acc_d", "Account D", "Guitar (Intermediate)", "Photography", rating = 5.0f)
        val unrelated = makeMember("acc_e", "Account E", "Pottery (Advanced)", "Chess", rating = 5.0f)

        val allUsers = listOf(unrelated, oneWayForA, oneWayForB, accountA, accountB)

        val rankedForA = rankReciprocalMatches(
            candidates = allUsers,
            currentUserId = accountA.id
        ) { cand ->
            computeReciprocalMatch(
                myTeachSkills = accountA.teachSkills,
                myWantSkills = accountA.wantSkills,
                myLanguage = accountA.language,
                myMode = accountA.preferredMode,
                myFreeDays = accountA.freeDays.toSet(),
                candidateTeachSkills = cand.teachSkills,
                candidateWantSkills = cand.wantSkills,
                candidateLanguage = cand.language,
                candidateMode = cand.preferredMode,
                candidateFreeDays = cand.freeDays.toSet(),
                myTeachSkillLevels = accountA.teachSkillLevels,
                candidateTeachSkillLevels = cand.teachSkillLevels
            )
        }
        assertEquals(accountB.id, rankedForA.first().first.id)
        assertTrue(rankedForA.first().second.isReciprocal)
        assertEquals("Teaches Python, wants Guitar", rankedForA.first().second.reason)
        assertTrue(rankedForA.none { it.first.id == accountA.id })
        assertTrue(rankedForA.first().second.score > rankedForA[1].second.score)

        val rankedForB = rankReciprocalMatches(
            candidates = allUsers,
            currentUserId = accountB.id
        ) { cand ->
            computeReciprocalMatch(
                myTeachSkills = accountB.teachSkills,
                myWantSkills = accountB.wantSkills,
                myLanguage = accountB.language,
                myMode = accountB.preferredMode,
                myFreeDays = accountB.freeDays.toSet(),
                candidateTeachSkills = cand.teachSkills,
                candidateWantSkills = cand.wantSkills,
                candidateLanguage = cand.language,
                candidateMode = cand.preferredMode,
                candidateFreeDays = cand.freeDays.toSet(),
                myTeachSkillLevels = accountB.teachSkillLevels,
                candidateTeachSkillLevels = cand.teachSkillLevels
            )
        }
        assertEquals(accountA.id, rankedForB.first().first.id)
        assertTrue(rankedForB.first().second.isReciprocal)
        assertEquals("Teaches Guitar, wants Python", rankedForB.first().second.reason)
        assertTrue(rankedForB.none { it.first.id == accountB.id })
        assertTrue(rankedForB.first().second.score > rankedForB[1].second.score)
    }

    @Test
    fun memberDirectoryRowDeserializesMatchingMetadataWithSafeDefaults() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val fullRow = json.decodeFromString<MemberDirectoryRow>(
            """
            {
              "id": "u_full",
              "username": "bob_py",
              "skill_owned": "Python (Intermediate)",
              "achievements": "Guitar",
              "language": "Hindi",
              "preferred_swap_mode": "Online",
              "free_days": [0, 2, 4],
              "rating": 4.7,
              "reviews_count": 3
            }
            """.trimIndent()
        )
        assertEquals("Hindi", fullRow.language)
        assertEquals("Online", fullRow.preferredSwapMode)
        assertEquals(listOf(0, 2, 4), fullRow.freeDays)
        assertEquals(4.7f, fullRow.rating)
        assertEquals(3, fullRow.reviewsCount)

        val legacyRow = json.decodeFromString<MemberDirectoryRow>(
            """{"id":"u_legacy","username":"legacy_user","skill_owned":"Guitar","achievements":"Python"}"""
        )
        assertEquals("", legacyRow.language)
        assertEquals("", legacyRow.preferredSwapMode)
        assertTrue(legacyRow.freeDays.isEmpty())
        assertEquals(0f, legacyRow.rating)
        assertEquals(0, legacyRow.reviewsCount)

        val longReview = "a".repeat(600)
        val reviewRow = json.decodeFromString<ReviewRow>(
            """
            {
              "id": "rev_1",
              "session_id": "cls_1",
              "reviewer_id": "u1",
              "reviewee_id": "u2",
              "reviewer_name": "Alice",
              "stars": 5,
              "tags": ["Patient", "Clear"],
              "review_text": "$longReview",
              "created_at": "2026-12-27T10:00:00Z"
            }
            """.trimIndent()
        )
        assertEquals("cls_1", reviewRow.sessionId)
        assertEquals(5, reviewRow.stars)
        assertEquals(listOf("Patient", "Clear"), reviewRow.tags)
        assertEquals(600, reviewRow.reviewText.length)
    }

    @Test
    fun authDeepLinkAndContactVisibilityParseCleanly() {
        val recovery = parseAuthDeepLink("skillcircle://auth/callback#type=recovery&access_token=at1&refresh_token=rt1")
        assertEquals("recovery", recovery.kind)
        assertEquals("recovery", recovery.rawType)
        assertEquals("at1", recovery.accessToken)
        assertEquals("rt1", recovery.refreshToken)
        assertEquals("token:at1", authDeepLinkFingerprint(recovery))

        val pkceRecovery = parseAuthDeepLink("skillcircle://auth/callback?type=recovery&code=pkce_123")
        assertEquals("recovery", pkceRecovery.kind)
        assertEquals("pkce_123", pkceRecovery.code)
        assertEquals("code:pkce_123", authDeepLinkFingerprint(pkceRecovery))

        val emailChange = parseAuthDeepLink("skillcircle://auth/callback#type=email_change&access_token=at2&refresh_token=rt2")
        assertEquals("signup", emailChange.kind)
        assertEquals("email_change", emailChange.rawType)

        val expired = parseAuthDeepLink("skillcircle://auth/callback?error=access_denied&error_code=otp_expired")
        assertEquals("error", expired.kind)
        assertEquals(AuthDeepLinkErrorKind.EXPIRED, expired.errorKind)
        assertNotNull(expired.errorMessage)
        assertTrue(expired.errorMessage!!.contains("expired", ignoreCase = true))

        val reused = parseAuthDeepLink(
            "skillcircle://auth/callback?error=access_denied&error_code=flow_state_not_found&error_description=Email+link+was+already+used%21"
        )
        assertEquals("error", reused.kind)
        assertEquals(AuthDeepLinkErrorKind.REUSED, reused.errorKind)
        assertTrue(reused.errorMessage!!.contains("already used", ignoreCase = true))

        val percentEncoded = parseAuthDeepLink(
            "skillcircle://auth/callback?error=server_error&error_description=Code+A%2BB%2F1%3D2"
        )
        assertEquals("error", percentEncoded.kind)
        assertEquals("Code A+B/1=2", percentEncoded.errorMessage)

        assertTrue(isAuthCallbackDeepLink(AppLinks.AUTH_REDIRECT_URL))
        assertTrue(isAuthCallbackDeepLink("SKILLCIRCLE://AUTH/callback?code=abc"))
        assertTrue(isAuthCallbackDeepLink("skillcircle://auth/callback/"))
        assertFalse(isAuthCallbackDeepLink("skillcircle://auth/callbackevil"))
        assertFalse(isAuthCallbackDeepLink("skillcircle://other/callback"))
        assertFalse(isAuthCallbackDeepLink("skillcircle://auth@evil.com/callback"))
        assertFalse(isAuthCallbackDeepLink("https://evil.com/auth/callback"))
        assertEquals("unknown", parseAuthDeepLink("https://evil.com/auth/callback#type=recovery&access_token=x").kind)
        assertNull(authDeepLinkFingerprint(parseAuthDeepLink("skillcircle://auth/callback")))

        // Account matching guards prevent logging into or resetting the wrong account.
        assertNull(
            validateAuthDeepLinkAccount(
                activeUserId = "user-a",
                expectedEmail = null,
                linkUserId = "user-a",
                linkUserEmail = "alice@example.com"
            )
        )
        assertNull(
            validateAuthDeepLinkAccount(
                activeUserId = null,
                expectedEmail = "alice@example.com",
                linkUserId = "user-a",
                linkUserEmail = "ALICE@example.com"
            )
        )
        assertNotNull(
            validateAuthDeepLinkAccount(
                activeUserId = "user-a",
                expectedEmail = null,
                linkUserId = "user-b",
                linkUserEmail = "bob@example.com"
            )
        )
        assertNotNull(
            validateAuthDeepLinkAccount(
                activeUserId = null,
                expectedEmail = "alice@example.com",
                linkUserId = "user-b",
                linkUserEmail = "bob@example.com"
            )
        )
        assertNotNull(
            validateAuthDeepLinkAccount(
                activeUserId = null,
                expectedEmail = null,
                linkUserId = "",
                linkUserEmail = "alice@example.com"
            )
        )

        assertEquals(AuthDeepLinkErrorKind.EXPIRED, classifyAuthDeepLinkError(null, "JWT expired"))
        assertEquals(AuthDeepLinkErrorKind.REUSED, classifyAuthDeepLinkError(null, "bad_code_verifier"))
        assertEquals(AuthDeepLinkErrorKind.WRONG_ACCOUNT, classifyAuthDeepLinkError(null, "different account"))
        assertTrue(authDeepLinkErrorMessage(AuthDeepLinkErrorKind.EXPIRED).contains("expired", ignoreCase = true))
        assertTrue(authDeepLinkErrorMessage(AuthDeepLinkErrorKind.REUSED).contains("already used", ignoreCase = true))
        assertTrue(authDeepLinkErrorMessage(AuthDeepLinkErrorKind.WRONG_ACCOUNT).contains("different account", ignoreCase = true))

        assertTrue(isUserScopedStorageKey(PENDING_AUTH_EMAIL_STORAGE_KEY))

        assertEquals(ContactVisibility.ACCEPTED_SWAPS, ContactVisibility.fromWire("unknown"))
        assertEquals(ContactVisibility.NOBODY, ContactVisibility.fromWire("nobody"))
        assertEquals(ContactVisibility.EVERYONE, ContactVisibility.fromWire("everyone"))
    }

    @Test
    fun isoInstantParsingFormattingAndTimezoneConversionWork() {
        val utcMs = parseIsoInstantToEpochMillis("2026-12-26T11:30:00Z")
        assertNotNull(utcMs)
        assertEquals("2026-12-26T11:30:00Z", formatEpochMillisAsIsoUtc(utcMs))

        // Equivalent offsets resolve to the exact same instant
        assertEquals(utcMs, parseIsoInstantToEpochMillis("2026-12-26T17:00:00+05:30"))
        assertEquals(utcMs, parseIsoInstantToEpochMillis("2026-12-26T06:30:00-05:00"))
        assertEquals(utcMs, parseIsoInstantToEpochMillis("2026-12-26 11:30:00+00"))
        assertEquals(utcMs, parseIsoInstantToEpochMillis("2026-12-26T17:00:00+0530"))
        assertEquals(utcMs + 450L, parseIsoInstantToEpochMillis("2026-12-26T11:30:00.45Z"))

        // Missing timezone, invalid calendar date, or legacy label are rejected
        assertNull(parseIsoInstantToEpochMillis("2026-12-26T17:00:00"))
        assertNull(parseIsoInstantToEpochMillis("2026-02-30T10:00:00Z"))
        assertNull(parseIsoInstantToEpochMillis("Sat, 28 Nov · 11:00 am"))
        assertNull(parseIsoInstantToEpochMillis(""))

        // Recipient timezone conversion uses fixed offset converter (pure KMP math)
        fun fixedOffsetConverter(offsetMinutes: Int): (Long) -> Pair<CalendarDate, Int> = { ms ->
            val shifted = ms + offsetMinutes * 60_000L
            val daySize = 86_400_000L
            val rawQ = shifted / daySize
            val rawR = shifted % daySize
            val day = if (rawR != 0L && (shifted xor daySize) < 0L) rawQ - 1L else rawQ
            val mod = if (rawR < 0L) rawR + daySize else rawR
            val mins = (mod / 60_000L).toInt()
            CalendarDate.fromEpochDay(day) to mins
        }

        val istLabel = resolveSwapDisplayTime(
            proposedStartAt = "2026-12-26T11:30:00Z",
            fallbackProposedTime = "legacy",
            timezoneLabel = "Asia/Kolkata",
            toLocalDateTime = fixedOffsetConverter(330)
        )
        val estLabel = resolveSwapDisplayTime(
            proposedStartAt = "2026-12-26T11:30:00Z",
            fallbackProposedTime = "legacy",
            timezoneLabel = "America/New_York",
            toLocalDateTime = fixedOffsetConverter(-300)
        )
        assertEquals("Sat, 26 Dec 2026 · 5:00 pm (Asia/Kolkata)", istLabel)
        assertEquals("Sat, 26 Dec 2026 · 6:30 am (America/New_York)", estLabel)

        // Crossing midnight back to previous day in recipient timezone
        val prevDayEst = resolveSwapDisplayTime(
            proposedStartAt = "2026-12-26T01:00:00Z",
            fallbackProposedTime = "legacy",
            timezoneLabel = "America/New_York",
            toLocalDateTime = fixedOffsetConverter(-300)
        )
        assertEquals("Fri, 25 Dec 2026 · 8:00 pm (America/New_York)", prevDayEst)

        // Legacy row without timestamp falls back gracefully
        assertEquals(
            "Sat, 28 Nov · 11:00 am",
            resolveSwapDisplayTime(null, "Sat, 28 Nov · 11:00 am", "UTC", fixedOffsetConverter(0))
        )
    }

    @Test
    fun structuredSwapExpiryCounterProposeAndLegacyNotes() {
        val alice = "11111111-1111-4111-8111-111111111111"
        val bob = "22222222-2222-4222-8222-222222222222"
        val charlie = "33333333-3333-4333-8333-333333333333"
        val nowMs = parseIsoInstantToEpochMillis("2026-12-27T12:00:00Z")!!
        val futureExpiry = formatEpochMillisAsIsoUtc(nowMs + DEFAULT_SWAP_EXPIRY_MILLIS)
        val pastExpiry = formatEpochMillisAsIsoUtc(nowMs - 60_000L)

        // Expiry detection & automatic status resolution
        assertFalse(isSwapExpired(SwapStatus.PENDING, futureExpiry, nowMs))
        assertTrue(isSwapExpired(SwapStatus.PENDING, pastExpiry, nowMs))
        assertTrue(isSwapExpired(SwapStatus.SEEN, pastExpiry, nowMs))
        assertTrue(isSwapExpired(SwapStatus.COUNTER_PROPOSED, pastExpiry, nowMs))
        assertFalse(isSwapExpired(SwapStatus.ACCEPTED, pastExpiry, nowMs))
        assertFalse(isSwapExpired(SwapStatus.DECLINED, pastExpiry, nowMs))
        assertFalse(isSwapExpired(SwapStatus.PENDING, null, nowMs))
        assertEquals(SwapStatus.EXPIRED, resolveEffectiveSwapStatus(SwapStatus.PENDING, pastExpiry, nowMs))
        assertEquals(SwapStatus.EXPIRED, resolveEffectiveSwapStatus(SwapStatus.COUNTER_PROPOSED, pastExpiry, nowMs))
        assertEquals(SwapStatus.PENDING, resolveEffectiveSwapStatus(SwapStatus.PENDING, futureExpiry, nowMs))
        assertEquals("Expires in 3d 0h", formatSwapExpiryLabel(SwapStatus.PENDING, futureExpiry, nowMs))
        assertEquals("Expired", formatSwapExpiryLabel(SwapStatus.COUNTER_PROPOSED, pastExpiry, nowMs))
        assertNull(formatSwapExpiryLabel(SwapStatus.ACCEPTED, futureExpiry, nowMs))

        // Counter-proposal turn permissions
        assertTrue(canCounterProposeSwap(bob, alice, bob, SwapStatus.PENDING))
        assertFalse(canCounterProposeSwap(alice, alice, bob, SwapStatus.PENDING))
        assertFalse(canCounterProposeSwap(charlie, alice, bob, SwapStatus.PENDING))
        assertTrue(canAcceptOrDeclineSwap(alice, alice, bob, SwapStatus.COUNTER_PROPOSED, counterProposedBy = bob))
        assertTrue(canCounterProposeSwap(alice, alice, bob, SwapStatus.COUNTER_PROPOSED, counterProposedBy = bob))
        assertFalse(canAcceptOrDeclineSwap(bob, alice, bob, SwapStatus.COUNTER_PROPOSED, counterProposedBy = bob))
        assertFalse(canCounterProposeSwap(bob, alice, bob, SwapStatus.COUNTER_PROPOSED, counterProposedBy = bob))
        assertFalse(canAcceptOrDeclineSwap(charlie, alice, bob, SwapStatus.COUNTER_PROPOSED, counterProposedBy = bob))
        // Legacy COUNTER_PROPOSED row with null counterProposedBy assumes recipient sent the counter
        assertTrue(canAcceptOrDeclineSwap(alice, alice, bob, SwapStatus.COUNTER_PROPOSED, counterProposedBy = null))
        assertFalse(canAcceptOrDeclineSwap(bob, alice, bob, SwapStatus.COUNTER_PROPOSED, counterProposedBy = null))
        // Expired swaps cannot be accepted, declined, or counter-proposed
        assertFalse(canAcceptOrDeclineSwap(bob, alice, bob, SwapStatus.EXPIRED))
        assertFalse(canCounterProposeSwap(bob, alice, bob, SwapStatus.EXPIRED))
        // Sender can still withdraw while counter-proposed
        assertTrue(canWithdrawPendingSwap(alice, alice, SwapStatus.COUNTER_PROPOSED))

        // Guard: active COUNTER_PROPOSED blocks duplicate; EXPIRED allows fresh request
        val counterSwap = SwapEntry(
            id = "s_counter",
            mentorId = bob,
            isSentByMe = true,
            status = SwapStatus.COUNTER_PROPOSED,
            senderId = alice,
            recipientId = bob,
            counterProposedBy = bob
        )
        assertEquals(
            SwapRequestGuard.ALREADY_PENDING,
            evaluateSwapRequestGuard(alice, bob, bob, listOf(counterSwap), availableCredits = 3)
        )
        assertEquals(
            SwapRequestGuard.ALLOW,
            evaluateSwapRequestGuard(alice, bob, bob, listOf(counterSwap.copy(status = SwapStatus.EXPIRED)), availableCredits = 3)
        )

        // Notifications cover counter-propose, counter acceptance, and expiry
        assertTrue(shouldNotifySwapStatusUpdate(alice, alice, bob, SwapStatus.PENDING, SwapStatus.COUNTER_PROPOSED))
        assertTrue(shouldNotifySwapStatusUpdate(bob, alice, bob, SwapStatus.COUNTER_PROPOSED, SwapStatus.ACCEPTED))
        assertTrue(shouldNotifySwapStatusUpdate(alice, alice, bob, SwapStatus.PENDING, SwapStatus.EXPIRED))
        assertTrue(shouldNotifySwapStatusUpdate(bob, alice, bob, SwapStatus.PENDING, SwapStatus.EXPIRED))

        // Legacy note text proposals extract cleanly without crashing
        val structured = SwapEntry(
            id = "s1",
            mentorId = bob,
            isSentByMe = true,
            status = SwapStatus.PENDING,
            message = "Structured msg",
            note = "Guitar ↔ Python • Fri 6 pm • Online | Legacy msg"
        )
        assertEquals("Structured msg", extractSwapMessage(structured))

        val legacyPipe = SwapEntry(
            id = "s2",
            mentorId = bob,
            isSentByMe = true,
            status = SwapStatus.PENDING,
            note = "Guitar ↔ Python • Fri 6 pm • Online | See you Friday!"
        )
        assertEquals("See you Friday!", extractSwapMessage(legacyPipe))

        val legacyPlain = SwapEntry(
            id = "s3",
            mentorId = bob,
            isSentByMe = true,
            status = SwapStatus.PENDING,
            note = "Free Sunday afternoon for guitar"
        )
        assertEquals("Free Sunday afternoon for guitar", extractSwapMessage(legacyPlain))

        val legacyDefault = SwapEntry(
            id = "s4",
            mentorId = bob,
            isSentByMe = true,
            status = SwapStatus.PENDING,
            note = "Skill swap request"
        )
        assertEquals("", extractSwapMessage(legacyDefault))

        val emptyNote = SwapEntry(
            id = "s5",
            mentorId = bob,
            isSentByMe = true,
            status = SwapStatus.PENDING,
            note = ""
        )
        assertEquals("", extractSwapMessage(emptyNote))
    }

    @Test
    fun futureDateTimeAndTimestampValidationBlockPastTimes() {
        val today = CalendarDate(2026, 12, 25)
        val yesterday = CalendarDate(2026, 12, 24)
        val tomorrow = CalendarDate(2026, 12, 26)
        val nowMins = 14 * 60 + 30 // 2:30 pm

        assertNotNull(validateFutureDateTime(yesterday, 18, 0, today, nowMins))
        assertNotNull(validateFutureDateTime(today, 14, 30, today, nowMins))
        assertNotNull(validateFutureDateTime(today, 10, 0, today, nowMins))
        assertNull(validateFutureDateTime(today, 14, 45, today, nowMins))
        assertNull(validateFutureDateTime(tomorrow, 9, 0, today, nowMins))

        val nowMs = parseIsoInstantToEpochMillis("2026-12-25T18:24:00Z")!!
        assertNotNull(validateFutureInstantTimestamp("2023-07-31T17:00:00Z", nowMs))
        assertNotNull(validateFutureInstantTimestamp("2026-12-25T18:24:00Z", nowMs))
        assertNotNull(validateFutureInstantTimestamp("2026-12-25T19:00:00", nowMs))
        assertNotNull(validateFutureInstantTimestamp("", nowMs))
        assertNull(validateFutureInstantTimestamp("2026-12-26T11:30:00Z", nowMs))

        val (defaultDate, defaultH, defaultM) = defaultFutureSwapDateTime(today, preferredFreeDays = listOf(0)) // Monday
        assertTrue(defaultDate > today)
        assertEquals(0, defaultDate.dayOfWeekMonday0())
        assertEquals(17, defaultH)
        assertEquals(0, defaultM)

        assertEquals("12:00 am", formatTime12(0, 0))
        assertEquals("12:15 pm", formatTime12(12, 15))
        assertEquals("5:30 pm", formatTime12(17, 30))
        assertEquals("11:30 am - 12:30 pm", formatTimeRange12(11, 30))
        assertEquals("5:00 pm - 6:00 pm", formatTimeRange12(17, 0))
    }

    @Test
    fun notificationMappingTimestampSwapTabAndRollbackWork() {
        fun utcConverter(ms: Long): Pair<CalendarDate, Int> {
            val daySize = 86_400_000L
            val rawQ = ms / daySize
            val rawR = ms % daySize
            val day = if (rawR != 0L && (ms xor daySize) < 0L) rawQ - 1L else rawQ
            val mod = if (rawR < 0L) rawR + daySize else rawR
            return CalendarDate.fromEpochDay(day) to (mod / 60_000L).toInt()
        }

        val today = CalendarDate(2026, 12, 26)
        val (todayLabel, isToday) = formatNotificationTimestamp("2026-12-26T09:15:00Z", today, ::utcConverter)
        assertEquals("9:15 am", todayLabel)
        assertTrue(isToday)

        val (olderLabel, isOlderToday) = formatNotificationTimestamp("2026-12-20T18:00:00Z", today, ::utcConverter)
        assertEquals("20 Dec", olderLabel)
        assertFalse(isOlderToday)

        val (badLabel, isBadToday) = formatNotificationTimestamp("not-a-timestamp", today, ::utcConverter)
        assertEquals("not-a-time", badLabel)
        assertTrue(isBadToday)

        val swaps = listOf(
            SwapEntry(id = "sw_sent", mentorId = "bob", isSentByMe = true, status = SwapStatus.ACCEPTED),
            SwapEntry(id = "sw_recv", mentorId = "alice", isSentByMe = false, status = SwapStatus.PENDING)
        )
        assertEquals(SwapTab.SEND, resolveNotificationSwapTab("accept", "sw_sent", swaps))
        assertEquals(SwapTab.SEND, resolveNotificationSwapTab("accept", null, swaps))
        assertEquals(SwapTab.SEND, resolveNotificationSwapTab("swap", "sw_sent", swaps))
        assertEquals(SwapTab.RECEIVED, resolveNotificationSwapTab("swap", "sw_recv", swaps))
        assertEquals(SwapTab.RECEIVED, resolveNotificationSwapTab("swap", "unknown_swap", swaps))
        assertNull(resolveNotificationSwapTab("message", "thr_1", swaps))

        val unreadMsg = mapBackendNotificationToUi(
            id = "ntf_msg_1",
            type = "message",
            title = "Bob",
            body = "Hey!",
            relatedId = "thr_1",
            isRead = false,
            createdAt = "2026-12-26T10:30:00Z",
            today = today,
            toLocalDateTime = ::utcConverter,
            swaps = swaps
        )
        assertTrue(unreadMsg.unread)
        assertEquals("thr_1", unreadMsg.threadId)
        assertNull(unreadMsg.swapTab)
        assertEquals("10:30 am", unreadMsg.timeLabel)
        assertTrue(unreadMsg.isToday)

        val readSwap = mapBackendNotificationToUi(
            id = "ntf_sw_1",
            type = "accept",
            title = "Bob accepted",
            body = "Guitar",
            relatedId = "sw_sent",
            isRead = true,
            createdAt = "2026-12-22T14:00:00Z",
            today = today,
            toLocalDateTime = ::utcConverter,
            swaps = swaps
        )
        assertFalse(readSwap.unread)
        assertEquals(SwapTab.SEND, readSwap.swapTab)
        assertNull(readSwap.threadId)
        assertEquals("22 Dec", readSwap.timeLabel)
        assertFalse(readSwap.isToday)

        // Rollback restores only items that were previously unread
        val optimisticRead = listOf(unreadMsg.copy(unread = false), readSwap)
        val rolledBack = rollbackNotificationReadState(
            current = optimisticRead,
            previousUnreadById = mapOf("ntf_msg_1" to true, "ntf_sw_1" to false)
        )
        assertTrue(rolledBack.first { it.id == "ntf_msg_1" }.unread)
        assertFalse(rolledBack.first { it.id == "ntf_sw_1" }.unread)
    }

    @Test
    fun rememberedEmailPolicyClearsEmailUnlessEnabledAndAllowed() {
        assertFalse(DEFAULT_REMEMBER_ME_ENABLED)
        assertTrue(DEFAULT_NOTIFICATIONS_ENABLED)
        assertEquals("Both", DEFAULT_PREFERRED_SWAP_MODE)
        assertEquals("English", DEFAULT_LANGUAGE)
        assertEquals(30, DEFAULT_DRAFT_TOTAL_DAYS)
        assertEquals(1, DEFAULT_DRAFT_GAP_DAYS)
        assertEquals("4:00 - 6:00 pm", DEFAULT_DRAFT_TIMING)

        // Remember me disabled -> email cleared on logout & save
        val off = resolveRememberedEmailOnLogout(
            rememberMeEnabled = false,
            currentEmail = "alice@example.com",
            allowRememberedEmailPolicy = true
        )
        assertFalse(off.rememberMeEnabled)
        assertEquals("", off.rememberedEmail)
        assertEquals("", resolveRememberedEmailForSave(false, "alice@example.com", true))

        // Remember me enabled + policy allows -> trimmed email retained
        val allowed = resolveRememberedEmailOnLogout(
            rememberMeEnabled = true,
            currentEmail = "  alice@example.com  ",
            allowRememberedEmailPolicy = true
        )
        assertTrue(allowed.rememberMeEnabled)
        assertEquals("alice@example.com", allowed.rememberedEmail)
        assertEquals("alice@example.com", resolveRememberedEmailForSave(true, "  alice@example.com ", true))

        // Remember me enabled + policy forbids -> email cleared & flag disabled
        val blocked = resolveRememberedEmailOnLogout(
            rememberMeEnabled = true,
            currentEmail = "alice@example.com",
            allowRememberedEmailPolicy = false
        )
        assertFalse(blocked.rememberMeEnabled)
        assertEquals("", blocked.rememberedEmail)
        assertEquals("", resolveRememberedEmailForSave(true, "alice@example.com", false))
    }

    @Test
    fun logoutResetsWorkshopsAndCommunitiesJoinedState() {
        val defaultWorkshops = listOf(
            WorkshopItem("ws_photo", "Photography", "Karthik", "Sat", "Online", filledSeats = 12, totalSeats = 20),
            WorkshopItem("ws_english", "English", "Priya", "Sun", "Online", filledSeats = 8, totalSeats = 15)
        )
        val userAWorkshops = listOf(
            WorkshopItem(
                id = "ws_photo",
                title = "Photography",
                host = "Karthik",
                dateTime = "Sat",
                location = "Online",
                filledSeats = 15,
                totalSeats = 20,
                joined = true,
                waitlisted = false,
                hostId = "user-a"
            ),
            WorkshopItem(
                id = "ws_private_a",
                title = "User A Workshop",
                host = "Alice",
                dateTime = "Mon",
                location = "Room 1",
                filledSeats = 1,
                totalSeats = 10,
                joined = true,
                waitlisted = true,
                hostId = "user-a"
            )
        )

        val reset = resetUserScopedWorkshops(userAWorkshops, defaultWorkshops)
        assertEquals(listOf("ws_photo", "ws_english"), reset.map { it.id })
        assertTrue(reset.none { it.joined || it.waitlisted })
        assertEquals(12, reset.first { it.id == "ws_photo" }.filledSeats)
        assertNull(reset.first { it.id == "ws_photo" }.hostId)

        val fallbackReset = resetUserScopedWorkshops(userAWorkshops, emptyList())
        assertTrue(fallbackReset.none { it.joined || it.waitlisted })

        val communities = listOf(
            CommunityGroup("c1", "Design", "DESIGN", "Desc", "10+", null, emptyList(), joined = true),
            CommunityGroup("c2", "Music", "MUSIC", "Desc", "5+", null, emptyList(), joined = false)
        )
        val resetCommunities = resetUserScopedCommunities(communities)
        assertEquals(listOf("c1", "c2"), resetCommunities.map { it.id })
        assertTrue(resetCommunities.none { it.joined })
    }

    @Test
    fun accountSwitchOnSameDeviceClearsAllUserScopedStorage() {
        assertTrue(isUserScopedStorageKey("logged_in"))
        assertTrue(isUserScopedStorageKey("cached_uid"))
        assertTrue(isUserScopedStorageKey("cached_profile_json"))
        assertTrue(isUserScopedStorageKey("pending_signup_username"))
        assertTrue(isUserScopedStorageKey("notifications_enabled"))
        assertTrue(isUserScopedStorageKey("sb_row_seq"))
        assertTrue(isUserScopedStorageKey("cached_username_user-a"))
        assertTrue(isUserScopedStorageKey("weekly_refill_123"))
        assertFalse(isUserScopedStorageKey("cached_public_catalog_v1"))
        assertFalse(isUserScopedStorageKey("supabase_url"))

        val backend = SupabaseBackend()
        val userA = "11111111-1111-1111-1111-111111111111"
        val userB = "22222222-2222-2222-2222-222222222222"

        runBlocking {
            // User A logs in and customizes local preferences
            AppStorageSessionManager.saveSession(
                UserSession(
                    accessToken = "token-a",
                    refreshToken = "refresh-a",
                    expiresIn = 3600L,
                    tokenType = "bearer",
                    user = UserInfo(aud = "authenticated", id = userA)
                )
            )
            AppStorage.putBoolean("logged_in", true)
            AppStorage.putString("cached_uid", userA)
            AppStorage.putString("cached_username_$userA", "alice_a")
            AppStorage.putString("pending_signup_username", "alice_pending")
            AppStorage.putString(PENDING_AUTH_EMAIL_STORAGE_KEY, "alice@example.com")
            AppStorage.putBoolean("notifications_enabled", false)
            AppStorage.putInt("sb_row_seq", 245)
            AppStorage.putBoolean("remember_pw", true)
            AppStorage.putString("remembered_email", "alice@example.com")
            backend.cacheProfile(
                ProfileRow(
                    id = userA,
                    username = "alice_a",
                    firstName = "Alice",
                    email = "alice@example.com",
                    preferredSwapMode = "Online",
                    freeDays = listOf(1, 3)
                )
            )

            // Logout with Remember me enabled & policy allowing email retention
            backend.clearAuthCache(clearRememberedEmail = false, clearLocalPreferences = true)
            assertNull(AppStorageSessionManager.loadSessionOrNull())
            assertFalse(AppStorage.getBoolean("logged_in", false))
            assertEquals("", AppStorage.getString("cached_uid", ""))
            assertEquals("", AppStorage.getString("cached_profile_json", ""))
            assertEquals("", AppStorage.getString("cached_username_$userA", ""))
            assertEquals("", AppStorage.getString("pending_signup_username", ""))
            assertEquals("", AppStorage.getString(PENDING_AUTH_EMAIL_STORAGE_KEY, ""))
            assertTrue(AppStorage.getBoolean("notifications_enabled", false))
            assertEquals(100, AppStorage.getInt("sb_row_seq", 0))
            assertEquals("alice@example.com", AppStorage.getString("remembered_email", ""))

            // Full clear (Remember me off / policy disallows / account deleted) clears email too
            backend.clearAuthCache(clearRememberedEmail = true, clearLocalPreferences = true)
            assertFalse(AppStorage.getBoolean("remember_pw", true))
            assertEquals("", AppStorage.getString("remembered_email", ""))

            // User B logs in on the same device and sees no User A data
            AppStorageSessionManager.saveSession(
                UserSession(
                    accessToken = "token-b",
                    refreshToken = "refresh-b",
                    expiresIn = 3600L,
                    tokenType = "bearer",
                    user = UserInfo(aud = "authenticated", id = userB)
                )
            )
            AppStorage.putBoolean("logged_in", true)
            assertEquals(userB, AppStorageSessionManager.persistedUserId())
            assertNull(backend.loadCachedProfile(userA))
            assertNull(backend.loadCachedProfile(userB))
            assertEquals("", AppStorage.getString("cached_username_$userA", ""))
            assertEquals("", AppStorage.getString("remembered_email", ""))
            assertTrue(AppStorage.getBoolean("notifications_enabled", false))

            // Cleanup
            backend.clearAuthCache(clearRememberedEmail = true, clearLocalPreferences = true)
        }
    }

    @Test
    fun pushTokenSyncPlanHandlesUploadRotationReinstallLogoutAndOptOut() {
        assertTrue(isUserScopedStorageKey(PUSH_TOKEN_STORAGE_KEY))
        assertTrue(isUserScopedStorageKey(PUSH_TOKEN_USER_STORAGE_KEY))

        // Signed out or disabled -> never upload
        val signedOut = resolvePushTokenSyncPlan(
            currentUserId = null,
            newToken = "apns-token-1",
            platform = "ios",
            notificationsEnabled = true,
            lastUploadedUserId = "",
            lastUploadedToken = ""
        )
        assertFalse(signedOut.shouldUpsert)
        assertNull(signedOut.tokenToDeleteForRotation)

        val disabled = resolvePushTokenSyncPlan(
            currentUserId = "user-a",
            newToken = "apns-token-1",
            platform = "ios",
            notificationsEnabled = false,
            lastUploadedUserId = "",
            lastUploadedToken = ""
        )
        assertFalse(disabled.shouldUpsert)

        // First upload / reinstall (empty tracking keys) -> upsert without deleting old token
        val firstUpload = resolvePushTokenSyncPlan(
            currentUserId = "user-a",
            newToken = "  apns-token-1  ",
            platform = "iOS",
            notificationsEnabled = true,
            lastUploadedUserId = "",
            lastUploadedToken = ""
        )
        assertTrue(firstUpload.shouldUpsert)
        assertNull(firstUpload.tokenToDeleteForRotation)

        // Same user and same token -> skip duplicate upload
        val unchanged = resolvePushTokenSyncPlan(
            currentUserId = "user-a",
            newToken = "apns-token-1",
            platform = "ios",
            notificationsEnabled = true,
            lastUploadedUserId = "user-a",
            lastUploadedToken = "apns-token-1"
        )
        assertFalse(unchanged.shouldUpsert)
        assertNull(unchanged.tokenToDeleteForRotation)

        // Token rotated for same user -> delete old token and upload new token
        val rotated = resolvePushTokenSyncPlan(
            currentUserId = "user-a",
            newToken = "apns-token-2",
            platform = "ios",
            notificationsEnabled = true,
            lastUploadedUserId = "user-a",
            lastUploadedToken = "apns-token-1"
        )
        assertTrue(rotated.shouldUpsert)
        assertEquals("apns-token-1", rotated.tokenToDeleteForRotation)

        // Account switch on same device -> upload for user B without deleting user A's row via rotation path
        val switchedAccount = resolvePushTokenSyncPlan(
            currentUserId = "user-b",
            newToken = "apns-token-2",
            platform = "ios",
            notificationsEnabled = true,
            lastUploadedUserId = "user-a",
            lastUploadedToken = "apns-token-2"
        )
        assertTrue(switchedAccount.shouldUpsert)
        assertNull(switchedAccount.tokenToDeleteForRotation)
    }

    @Test
    fun resolveBackDismissalTargetFollowsAndroidPriorityOrder() {
        var hasRateSheet = true
        var hasCourseModal = true
        var hasArticleModal = true
        var hasReportDialog = true
        var hasPasswordResetModal = true
        var hasDeleteAccountDialog = true
        var hasLanguageDialog = true
        var hasSettingsDialog = true
        var hasHelpDialog = true
        var hasPolicyDialog = true
        var isDrawerOpen = true
        var canNavigateBack = true

        fun next() = resolveBackDismissalTarget(
            hasRateSheet = hasRateSheet,
            hasCourseModal = hasCourseModal,
            hasArticleModal = hasArticleModal,
            hasReportDialog = hasReportDialog,
            hasPasswordResetModal = hasPasswordResetModal,
            hasDeleteAccountDialog = hasDeleteAccountDialog,
            hasLanguageDialog = hasLanguageDialog,
            hasSettingsDialog = hasSettingsDialog,
            hasHelpDialog = hasHelpDialog,
            hasPolicyDialog = hasPolicyDialog,
            isDrawerOpen = isDrawerOpen,
            canNavigateBack = canNavigateBack
        )

        assertEquals(BackDismissalTarget.RATE_SHEET, next()); hasRateSheet = false
        assertEquals(BackDismissalTarget.COURSE_MODAL, next()); hasCourseModal = false
        assertEquals(BackDismissalTarget.ARTICLE_MODAL, next()); hasArticleModal = false
        assertEquals(BackDismissalTarget.REPORT_DIALOG, next()); hasReportDialog = false
        assertEquals(BackDismissalTarget.PASSWORD_RESET_MODAL, next()); hasPasswordResetModal = false
        assertEquals(BackDismissalTarget.DELETE_ACCOUNT_DIALOG, next()); hasDeleteAccountDialog = false
        assertEquals(BackDismissalTarget.LANGUAGE_DIALOG, next()); hasLanguageDialog = false
        assertEquals(BackDismissalTarget.SETTINGS_DIALOG, next()); hasSettingsDialog = false
        assertEquals(BackDismissalTarget.HELP_DIALOG, next()); hasHelpDialog = false
        assertEquals(BackDismissalTarget.POLICY_DIALOG, next()); hasPolicyDialog = false
        assertEquals(BackDismissalTarget.DRAWER, next()); isDrawerOpen = false
        assertEquals(BackDismissalTarget.ROUTE_BACK, next()); canNavigateBack = false
        assertEquals(BackDismissalTarget.NONE, next())
    }

    @Test
    fun clearAuthCacheClearsPushTokenTrackingKeys() {
        val backend = SupabaseBackend()
        AppStorage.putString(PUSH_TOKEN_STORAGE_KEY, "apns-token-logout")
        AppStorage.putString(PUSH_TOKEN_USER_STORAGE_KEY, "user-a")
        try {
            backend.clearAuthCache(clearLocalPreferences = true)
            assertEquals("", AppStorage.getString(PUSH_TOKEN_STORAGE_KEY, ""))
            assertEquals("", AppStorage.getString(PUSH_TOKEN_USER_STORAGE_KEY, ""))
        } finally {
            AppStorage.putString(PUSH_TOKEN_STORAGE_KEY, "")
            AppStorage.putString(PUSH_TOKEN_USER_STORAGE_KEY, "")
        }
    }

    @Test
    fun legalLinksAreValidExternalHttpsUrls() {
        assertEquals("https://skillcircle.app/privacy", AppLinks.PRIVACY_POLICY_URL)
        assertEquals("https://skillcircle.app/terms", AppLinks.TERMS_OF_SERVICE_URL)
        assertTrue(isAllowedExternalWebUrl(AppLinks.PRIVACY_POLICY_URL))
        assertTrue(isAllowedExternalWebUrl(AppLinks.TERMS_OF_SERVICE_URL))
        assertTrue(isAllowedExternalWebUrl("http://example.com/policy"))
        assertFalse(isAllowedExternalWebUrl(""))
        assertFalse(isAllowedExternalWebUrl("   "))
        assertFalse(isAllowedExternalWebUrl("javascript:alert(1)"))
        assertFalse(isAllowedExternalWebUrl("file:///etc/passwd"))
        assertFalse(isAllowedExternalWebUrl("skillcircle://auth/callback"))
        assertFalse(isAllowedExternalWebUrl("https://skillcircle.app/privacy policy"))
        assertFalse(isAllowedExternalWebUrl("https://skillcircle.app/privacy\nfoo"))
    }

    @Test
    fun accountDeletionErrorMessagesAreActionable() {
        assertTrue(
            resolveAccountDeletionErrorMessage(404, "{\"error\":\"Not found\"}")
                .contains("unavailable", ignoreCase = true)
        )
        assertTrue(
            resolveAccountDeletionErrorMessage(401, "")
                .contains("sign in", ignoreCase = true)
        )
        assertEquals(
            "Failed to remove avatar objects: permission denied",
            resolveAccountDeletionErrorMessage(
                500,
                "{\"error\":\"Failed to remove avatar objects: permission denied\"}"
            )
        )
        assertEquals(
            "Could not delete your account right now. Please try again.",
            resolveAccountDeletionErrorMessage(500, "unexpected non-json body")
        )
    }

    @Test
    fun availabilitySummaryAndTimeRangeValidationWork() {
        assertNull(validateAvailabilityTimeRange(17, 19))
        assertNotNull(validateAvailabilityTimeRange(19, 17))
        assertNotNull(validateAvailabilityTimeRange(17, 17))
        assertNotNull(validateAvailabilityTimeRange(-1, 12))
        assertNotNull(validateAvailabilityTimeRange(12, 25))

        val sameRange = listOf(
            AvailabilitySlot(dayOfWeek = 0, startHour = 17, endHour = 19, mode = "Online"),
            AvailabilitySlot(dayOfWeek = 2, startHour = 17, endHour = 19, mode = "Online")
        )
        assertEquals(
            "Mon, Wed · 5:00 pm – 7:00 pm · Online",
            formatAvailabilitySummary(sameRange)
        )

        val mixedRange = listOf(
            AvailabilitySlot(dayOfWeek = 0, startHour = 9, endHour = 11, mode = "Online"),
            AvailabilitySlot(dayOfWeek = 4, startHour = 18, endHour = 20, mode = "In person")
        )
        assertEquals(
            "Mon · 9:00 am – 11:00 am, Fri · 6:00 pm – 8:00 pm · Online",
            formatAvailabilitySummary(mixedRange)
        )

        assertEquals(
            "Tue, Thu · Both",
            formatAvailabilitySummary(emptyList(), fallbackFreeDays = listOf(3, 1), preferredMode = "Both")
        )
        assertEquals(
            "Flexible / ask in chat",
            formatAvailabilitySummary(emptyList(), fallbackFreeDays = emptyList(), preferredMode = "Online")
        )

        val rebuilt = buildAvailabilitySlots(
            freeDays = listOf(4, 0, 0, 9),
            mode = "Online",
            existingSlots = listOf(AvailabilitySlot(dayOfWeek = 0, startHour = 10, endHour = 12, mode = "Online")),
            defaultStartHour = 18,
            defaultEndHour = 20
        )
        assertEquals(2, rebuilt.size)
        assertEquals(10, rebuilt[0].startHour)
        assertEquals(12, rebuilt[0].endHour)
        assertEquals(18, rebuilt[1].startHour)
        assertEquals(20, rebuilt[1].endHour)
    }

    @Test
    fun proposedSwapSlotsComeFromRecipientAvailabilityAndFlagBookedSlots() {
        // 2026-12-27 is Sunday (dayOfWeekMonday0 == 6); next Monday is 2026-12-28 (dayOfWeekMonday0 == 0)
        val today = CalendarDate(2026, 12, 27)
        val recipientSlots = listOf(
            AvailabilitySlot(dayOfWeek = 0, startHour = 18, endHour = 20, mode = "Online"),
            AvailabilitySlot(dayOfWeek = 2, startHour = 9, endHour = 11, mode = "Online")
        )
        val booked = listOf(
            BookedSlot(date = CalendarDate(2026, 12, 28), startMinutesOfDay = 18 * 60)
        )
        val slots = generateProposedSwapSlots(
            today = today,
            nowMinutesOfDay = 12 * 60,
            recipientSlots = recipientSlots,
            bookedSlots = booked,
            daysAhead = 7,
            maxSlots = 4
        )
        assertEquals(4, slots.size)
        assertEquals(CalendarDate(2026, 12, 28), slots[0].date)
        assertEquals(18, slots[0].hour24)
        assertTrue(slots[0].isBooked)
        assertEquals(CalendarDate(2026, 12, 28), slots[1].date)
        assertEquals(19, slots[1].hour24)
        assertFalse(slots[1].isBooked)
        assertEquals(CalendarDate(2026, 12, 30), slots[2].date)
        assertEquals(9, slots[2].hour24)
        assertFalse(slots[2].isBooked)

        assertTrue(
            isSlotBooked(
                date = CalendarDate(2026, 12, 28),
                hour24 = 18,
                minute = 30,
                bookedSlots = booked
            )
        )
        assertFalse(
            isSlotBooked(
                date = CalendarDate(2026, 12, 28),
                hour24 = 19,
                minute = 30,
                bookedSlots = booked
            )
        )
    }

    @Test
    fun doubleBookingConflictChecksBlockSameSlotAcrossClassesSwapsAndRecipient() {
        val targetDate = CalendarDate(2026, 12, 29)
        val myClass = ScheduledClass(
            id = "cls_1",
            monthName = "December",
            dayOfMonth = 29,
            year = 2026,
            timingLabel = "5:00 - 6:00 pm",
            totalDays = 1,
            gapDays = 0,
            note = "",
            partnerName = "Bob",
            topic = "Guitar",
            status = ScheduledClassStatus.SCHEDULED
        )
        val classConflict = findBookedSwapConflict(
            date = targetDate,
            hour24 = 17,
            minute = 0,
            slotEpochMs = null,
            myClasses = listOf(myClass),
            mySwaps = emptyList()
        )
        assertNotNull(classConflict)

        val cancelledClass = myClass.copy(status = ScheduledClassStatus.CANCELLED)
        assertNull(
            findBookedSwapConflict(
                date = targetDate,
                hour24 = 17,
                minute = 0,
                slotEpochMs = null,
                myClasses = listOf(cancelledClass),
                mySwaps = emptyList()
            )
        )

        val swapIso = "2026-12-29T18:00:00Z"
        val swapEpoch = parseIsoInstantToEpochMillis(swapIso)!!
        val mySwap = SwapEntry(
            id = "sw_1",
            mentorId = "u_bob",
            isSentByMe = true,
            status = SwapStatus.PENDING,
            note = "Swap",
            proposedStartAt = swapIso
        )
        assertNotNull(
            findBookedSwapConflict(
                date = targetDate,
                hour24 = 18,
                minute = 0,
                slotEpochMs = swapEpoch,
                myClasses = emptyList(),
                mySwaps = listOf(mySwap)
            )
        )
        assertNull(
            findBookedSwapConflict(
                date = targetDate,
                hour24 = 20,
                minute = 0,
                slotEpochMs = swapEpoch + 2L * 60L * 60L * 1000L,
                myClasses = emptyList(),
                mySwaps = listOf(mySwap)
            )
        )

        val recipientConflict = findBookedSwapConflict(
            date = targetDate,
            hour24 = 19,
            minute = 0,
            slotEpochMs = swapEpoch + 60L * 60L * 1000L,
            myClasses = emptyList(),
            mySwaps = emptyList(),
            recipientBookedSlots = listOf(BookedSlot(startEpochMs = swapEpoch + 60L * 60L * 1000L))
        )
        assertEquals(DOUBLE_BOOKING_ERROR_MESSAGE, recipientConflict)
        assertTrue(isDoubleBookingError(IllegalStateException(DOUBLE_BOOKING_ERROR_MESSAGE)))
        assertFalse(isDoubleBookingError(IllegalStateException("Network timeout")))
    }

    @Test
    fun sessionLifecycleStatusesGuardsTimeoutAndTimetableFiltersWork() {
        // Wire parsing and labels for all 5 statuses
        assertEquals(ScheduledClassStatus.SCHEDULED, ScheduledClassStatus.fromWire("scheduled"))
        assertEquals(ScheduledClassStatus.RESCHEDULED, ScheduledClassStatus.fromWire("rescheduled"))
        assertEquals(ScheduledClassStatus.CANCELLED, ScheduledClassStatus.fromWire("cancelled"))
        assertEquals(ScheduledClassStatus.CANCELLED, ScheduledClassStatus.fromWire("canceled"))
        assertEquals(ScheduledClassStatus.COMPLETED, ScheduledClassStatus.fromWire("completed"))
        assertEquals(ScheduledClassStatus.NO_SHOW, ScheduledClassStatus.fromWire("no_show"))
        assertEquals(ScheduledClassStatus.NO_SHOW, ScheduledClassStatus.fromWire("no-show"))
        assertEquals("No-show", ScheduledClassStatus.NO_SHOW.label)
        assertEquals("Rescheduled", ScheduledClassStatus.RESCHEDULED.label)

        val baseTimeMs = 1_798_200_000_000L
        val firstConfirmIso = formatEpochMillisAsIsoUtc(baseTimeMs)
        val beforeTimeoutMs = baseTimeMs + SESSION_COMPLETION_TIMEOUT_MILLIS - 30L * 60L * 1000L
        val afterTimeoutMs = baseTimeMs + SESSION_COMPLETION_TIMEOUT_MILLIS + 1_000L

        assertFalse(isClassCompletionTimedOut(firstConfirmIso, beforeTimeoutMs))
        assertTrue(isClassCompletionTimedOut(firstConfirmIso, afterTimeoutMs))
        assertFalse(isClassCompletionTimedOut(null, afterTimeoutMs))
        assertEquals("Ready to auto-confirm", formatCompletionTimeoutLabel(firstConfirmIso, afterTimeoutMs))
        assertEquals("30m", formatCompletionTimeoutLabel(firstConfirmIso, beforeTimeoutMs))

        val day = CalendarDate(2026, 12, 28)
        val otherDay = CalendarDate(2026, 12, 29)
        val week = listOf(day, otherDay)

        val scheduled = ScheduledClass(
            id = "cls_sched",
            monthName = "December",
            dayOfMonth = 28,
            year = 2026,
            timingLabel = "10:00 - 11:00 am",
            totalDays = 1,
            gapDays = 0,
            note = "",
            partnerName = "Bob",
            topic = "Guitar",
            userId = "u1",
            partnerId = "u2",
            status = ScheduledClassStatus.SCHEDULED,
            classDate = "2026-12-28"
        )
        val rescheduled = scheduled.copy(
            id = "cls_resched",
            timingLabel = "2:00 - 3:00 pm",
            status = ScheduledClassStatus.RESCHEDULED,
            rescheduleReason = "Flight delayed",
            userConfirmedCompletion = true,
            firstConfirmedAt = firstConfirmIso
        )
        val cancelled = scheduled.copy(
            id = "cls_cancel",
            timingLabel = "4:00 - 5:00 pm",
            status = ScheduledClassStatus.CANCELLED,
            cancelReason = "Sick day"
        )
        val noShow = scheduled.copy(
            id = "cls_noshow",
            timingLabel = "6:00 - 7:00 pm",
            status = ScheduledClassStatus.NO_SHOW,
            noShowReason = "Did not join call"
        )
        val completed = scheduled.copy(
            id = "cls_done",
            dayOfMonth = 29,
            classDate = "2026-12-29",
            status = ScheduledClassStatus.COMPLETED,
            completedAt = firstConfirmIso
        )
        val solo = scheduled.copy(
            id = "cls_solo",
            partnerId = null
        )

        // Action permissions across lifecycle states
        assertTrue(isActiveScheduledClass(scheduled))
        assertTrue(isActiveScheduledClass(rescheduled))
        assertTrue(isTerminalScheduledClass(cancelled))
        assertTrue(isTerminalScheduledClass(noShow))
        assertTrue(isTerminalScheduledClass(completed))
        assertTrue(canRescheduleScheduledClass(scheduled))
        assertTrue(canRescheduleScheduledClass(rescheduled))
        assertFalse(canRescheduleScheduledClass(cancelled))
        assertFalse(canRescheduleScheduledClass(noShow))
        assertFalse(canRescheduleScheduledClass(completed))
        assertTrue(canCancelScheduledClass(scheduled))
        assertTrue(canCancelScheduledClass(rescheduled))
        assertFalse(canCancelScheduledClass(noShow))
        assertTrue(canReportNoShowClass(scheduled))
        assertTrue(canReportNoShowClass(rescheduled))
        assertFalse(canReportNoShowClass(solo))
        assertFalse(canReportNoShowClass(completed))
        assertFalse(canReportNoShowClass(cancelled))

        // Reason summaries
        assertEquals("Reschedule reason: Flight delayed", resolveSessionReasonSummary(rescheduled))
        assertEquals("Cancel reason: Sick day", resolveSessionReasonSummary(cancelled))
        assertEquals("No-show reason: Did not join call", resolveSessionReasonSummary(noShow))
        assertNull(resolveSessionReasonSummary(scheduled))

        // Completion guard: no-show blocked, waiting before timeout, allowed after timeout
        assertEquals(
            ClassCompletionGuard.NO_SHOW,
            evaluateClassCompletionGuard(
                scheduledClass = noShow,
                completedClassIds = emptySet(),
                cancelledClassIds = emptySet(),
                creditedClassIds = emptySet(),
                userConfirmedClassIds = emptySet(),
                inFlightClassIds = emptySet(),
                noShowClassIds = setOf(noShow.id)
            )
        )
        assertEquals(
            ClassCompletionGuard.AWAITING_PARTNER,
            evaluateClassCompletionGuard(
                scheduledClass = rescheduled,
                completedClassIds = emptySet(),
                cancelledClassIds = emptySet(),
                creditedClassIds = emptySet(),
                userConfirmedClassIds = setOf(rescheduled.id),
                inFlightClassIds = emptySet(),
                firstConfirmedAtIso = firstConfirmIso,
                nowEpochMillis = beforeTimeoutMs
            )
        )
        assertEquals(
            ClassCompletionGuard.ALLOW,
            evaluateClassCompletionGuard(
                scheduledClass = rescheduled,
                completedClassIds = emptySet(),
                cancelledClassIds = emptySet(),
                creditedClassIds = emptySet(),
                userConfirmedClassIds = setOf(rescheduled.id),
                inFlightClassIds = emptySet(),
                firstConfirmedAtIso = firstConfirmIso,
                nowEpochMillis = afterTimeoutMs
            )
        )

        // Timetable filters preserve all 5 statuses chronologically for shared view
        val all = listOf(noShow, cancelled, rescheduled, scheduled, completed)
        assertEquals(
            listOf("cls_sched", "cls_resched", "cls_cancel", "cls_noshow"),
            filterClassesForTimetableDate(all, day, statusFilter = null).map { it.id }
        )
        assertEquals(
            listOf("cls_resched"),
            filterClassesForTimetableDate(all, day, statusFilter = ScheduledClassStatus.RESCHEDULED).map { it.id }
        )
        assertEquals(
            listOf("cls_noshow"),
            filterClassesForTimetableDate(all, day, statusFilter = ScheduledClassStatus.NO_SHOW).map { it.id }
        )
        assertEquals(setOf(day, otherDay), datesWithTimetableClassesInWeek(all, week, statusFilter = null))
        assertEquals(setOf(otherDay), datesWithTimetableClassesInWeek(all, week, statusFilter = ScheduledClassStatus.COMPLETED))
    }

    @Test
    fun reportValidationAndAdminModerationQueueFiltering() {
        assertTrue(REPORT_REASONS.contains("Spam or scam"))
        assertTrue(REPORT_REASONS.contains("Harassment"))
        assertTrue(REPORT_REASONS.contains("Other"))

        // Reason validation
        assertNotNull(validateReportSubmission("", ""))
        assertNotNull(validateReportSubmission("Hi", ""))
        assertNotNull(validateReportSubmission("a".repeat(MAX_REPORT_REASON_LENGTH + 1), ""))
        assertNotNull(validateReportSubmission("Other", ""))
        assertNotNull(validateReportSubmission("Other", "no"))
        assertNotNull(validateReportSubmission("Spam or scam", "x".repeat(MAX_REPORT_DETAILS_LENGTH + 1)))
        assertNull(validateReportSubmission("Spam or scam", ""))
        assertNull(validateReportSubmission("Other", "Repeated scam links in chat"))

        // Status normalization
        assertEquals(REPORT_STATUS_OPEN, normalizeReportStatus("open"))
        assertEquals(REPORT_STATUS_OPEN, normalizeReportStatus("unknown"))
        assertEquals(REPORT_STATUS_REVIEWED, normalizeReportStatus("REVIEWED"))
        assertEquals(REPORT_STATUS_DISMISSED, normalizeReportStatus(" Dismissed "))
        assertTrue(isReportOpen("open"))
        assertFalse(isReportOpen("reviewed"))
        assertFalse(isReportOpen("dismissed"))

        // Queue filtering
        val rOpen = AdminReportItem(
            id = "rpt_1",
            initials = "AB",
            name = "Alice B",
            reason = "Spam or scam",
            resolved = false,
            details = "Sent phishing link",
            status = REPORT_STATUS_OPEN,
            createdAt = "2026-12-27T10:00:00Z"
        )
        val rReviewed = AdminReportItem(
            id = "rpt_2",
            initials = "CD",
            name = "Charlie D",
            reason = "Harassment",
            resolved = true,
            status = REPORT_STATUS_REVIEWED,
            resolutionNote = "Warned user"
        )
        val rDismissed = AdminReportItem(
            id = "rpt_3",
            initials = "EF",
            name = "Eve F",
            reason = "No-show",
            resolved = true,
            status = REPORT_STATUS_DISMISSED,
            resolutionNote = "Verified rescheduled"
        )
        val all = listOf(rOpen, rReviewed, rDismissed)

        assertEquals(listOf("rpt_1"), filterAdminReportsByStatus(all, REPORT_STATUS_OPEN).map { it.id })
        assertEquals(listOf("rpt_2"), filterAdminReportsByStatus(all, REPORT_STATUS_REVIEWED).map { it.id })
        assertEquals(listOf("rpt_3"), filterAdminReportsByStatus(all, REPORT_STATUS_DISMISSED).map { it.id })
        assertEquals(listOf("rpt_1", "rpt_2", "rpt_3"), filterAdminReportsByStatus(all, "all").map { it.id })
    }

    @Test
    fun blockingFiltersSwapsThreadsAndFormatsNames() {
        val me = "11111111-1111-1111-1111-111111111111"
        val bob = "22222222-2222-2222-2222-222222222222"
        val charlie = "33333333-3333-3333-3333-333333333333"
        val blocked = setOf(bob)

        assertTrue(isPartnerBlocked(bob, blocked))
        assertFalse(isPartnerBlocked(charlie, blocked))
        assertFalse(isPartnerBlocked(null, blocked))

        val swaps = listOf(
            SwapEntry(
                id = "sw_bob_in",
                mentorId = bob,
                isSentByMe = false,
                status = SwapStatus.PENDING,
                senderId = bob,
                recipientId = me
            ),
            SwapEntry(
                id = "sw_bob_out",
                mentorId = bob,
                isSentByMe = true,
                status = SwapStatus.PENDING,
                senderId = me,
                recipientId = bob
            ),
            SwapEntry(
                id = "sw_charlie",
                mentorId = charlie,
                isSentByMe = false,
                status = SwapStatus.ACCEPTED,
                senderId = charlie,
                recipientId = me
            )
        )
        assertEquals(listOf("sw_charlie"), filterBlockedSwaps(swaps, blocked, me).map { it.id })
        assertEquals(listOf("sw_bob_in", "sw_bob_out", "sw_charlie"), filterBlockedSwaps(swaps, emptySet(), me).map { it.id })

        val threads = listOf(
            ChatThread(
                id = "th_bob",
                mentorId = bob,
                title = "Bob",
                subtitlePreview = "Hi",
                timeLabel = "10:00",
                avatar = Res.drawable.avatar_james,
                isOnline = true,
                hasUnread = true,
                messages = emptyList(),
                creatorId = bob,
                peerId = me
            ),
            ChatThread(
                id = "th_charlie",
                mentorId = charlie,
                title = "Charlie",
                subtitlePreview = "Hello",
                timeLabel = "11:00",
                avatar = Res.drawable.avatar_james,
                isOnline = true,
                hasUnread = false,
                messages = emptyList(),
                creatorId = me,
                peerId = charlie
            )
        )
        assertEquals(listOf("th_charlie"), filterBlockedThreads(threads, blocked, me).map { it.id })
        assertEquals(listOf("th_bob", "th_charlie"), filterBlockedThreads(threads, emptySet(), me).map { it.id })

        // Display name resolution priority
        assertEquals("Bob Jones", formatBlockedUserDisplayName(bob, "Bob", "Jones", "bobj", "Fallback"))
        assertEquals("Fallback Name", formatBlockedUserDisplayName(bob, "", "", "bobj", "Fallback Name"))
        assertEquals("@bobj", formatBlockedUserDisplayName(bob, "", "", "@bobj", ""))
        assertEquals("Blocked member (22222222)", formatBlockedUserDisplayName(bob, "", "", "", ""))
    }

    @Test
    fun exploreFiltersByModeLevelLanguageAvailabilityCategoryAndSorts() {
        val me = "11111111-1111-1111-1111-111111111111"
        val blockedId = "99999999-9999-9999-9999-999999999999"

        val aarav = Mentor(
            id = "u_aarav",
            name = "Aarav Rao",
            role = "Software Engineer",
            rating = 4.9f,
            experienceYears = 2,
            likesLabel = "10",
            swapsLabel = "5",
            reviewsCount = 8,
            avatar = Res.drawable.avatar_james,
            phone = "",
            email = "",
            linkedInUrl = "",
            description = "Teaches Kotlin and Python",
            achievements = emptyList(),
            categoryTags = listOf("Kotlin", "Python"),
            username = "aarav_dev",
            language = "English",
            preferredMode = "Online",
            freeDays = listOf(0, 2, 5),
            teachSkills = listOf("Kotlin", "Python"),
            teachSkillLevels = mapOf("kotlin" to "Advanced")
        )
        val maya = Mentor(
            id = "u_maya",
            name = "Maya Lin",
            role = "Chef",
            rating = 4.9f,
            experienceYears = 7,
            likesLabel = "20",
            swapsLabel = "12",
            reviewsCount = 20,
            avatar = Res.drawable.avatar_james,
            phone = "",
            email = "",
            linkedInUrl = "",
            description = "I build delicious home recipes",
            achievements = emptyList(),
            categoryTags = listOf("Baking"),
            username = "maya_chef",
            language = "Hindi",
            preferredMode = "In person",
            freeDays = listOf(5, 6),
            teachSkills = listOf("South Indian Cooking")
        )
        val carlos = Mentor(
            id = "u_carlos",
            name = "Carlos Diaz",
            role = "Musician",
            rating = 0f,
            experienceYears = 5,
            likesLabel = "5",
            swapsLabel = "2",
            reviewsCount = 0,
            avatar = Res.drawable.avatar_james,
            phone = "",
            email = "",
            linkedInUrl = "",
            description = "Acoustic guitar and songwriting",
            achievements = emptyList(),
            categoryTags = listOf("Guitar"),
            username = "carlos_music",
            language = "Spanish",
            preferredMode = "Both",
            freeDays = listOf(1, 5),
            teachSkills = listOf("Guitar", "Spanish")
        )
        val blankMeta = Mentor(
            id = "u_blank",
            name = "Blank Meta",
            role = "Artist",
            rating = 3.5f,
            experienceYears = 0,
            likesLabel = "0",
            swapsLabel = "0",
            reviewsCount = 1,
            avatar = Res.drawable.avatar_james,
            phone = "",
            email = "",
            linkedInUrl = "",
            description = "",
            achievements = emptyList(),
            categoryTags = emptyList(),
            username = "blank_meta"
        )
        val blocked = carlos.copy(id = blockedId, name = "Blocked User", username = "blocked_user")
        val self = aarav.copy(id = me, name = "Me", username = "my_handle")
        val all = listOf(aarav, maya, carlos, blankMeta, blocked, self)

        // Default state has no active filters and uses BEST_MATCH
        val defaults = ExploreFilterState()
        assertEquals(ExploreSortOption.BEST_MATCH, defaults.sortBy)
        assertEquals(0, defaults.activeFilterCount)
        assertTrue(defaults.activeFilters().isEmpty())

        // Mode filter: Both matches Online & In person; blank matches only All
        assertTrue(matchesExploreMode(carlos, "Online"))
        assertTrue(matchesExploreMode(carlos, "In person"))
        assertTrue(matchesExploreMode(aarav, "Online"))
        assertFalse(matchesExploreMode(aarav, "In person"))
        assertFalse(matchesExploreMode(blankMeta, "Online"))
        assertTrue(matchesExploreMode(blankMeta, "All"))

        // Level filter: declared teachSkillLevels overrides inferred experienceYears
        assertTrue(matchesExploreLevel(aarav, "Advanced"))
        assertFalse(matchesExploreLevel(aarav, "Beginner"))
        assertTrue(matchesExploreLevel(maya, "Intermediate")) // 7 yrs, no declared map
        assertFalse(matchesExploreLevel(blankMeta, "Beginner")) // 0 yrs, no declared map

        // Language filter: case-insensitive exact match
        assertTrue(matchesExploreLanguage(aarav, "english"))
        assertFalse(matchesExploreLanguage(aarav, "Hindi"))
        assertFalse(matchesExploreLanguage(blankMeta, "English"))

        // Availability day filter
        assertTrue(matchesExploreAvailabilityDay(aarav, 0))
        assertFalse(matchesExploreAvailabilityDay(aarav, 1))
        assertTrue(matchesExploreAvailabilityDay(blankMeta, null))
        assertFalse(matchesExploreAvailabilityDay(blankMeta, 0))

        // Category filter: matches synonyms & avoids substring false positives ("build" != "ui")
        assertTrue(matchesExploreCategory(aarav, "Coding"))
        assertTrue(matchesExploreCategory(maya, "Cooking"))
        assertFalse(matchesExploreCategory(maya, "Design"))
        assertTrue(matchesExploreCategory(carlos, "Music"))
        assertTrue(matchesExploreCategory(carlos, "Languages"))

        // Combined filters exclude blocked user and current user unless exact @username search
        val combined = ExploreFilterState(
            category = "Music",
            mode = "Online",
            level = "Intermediate",
            language = "Spanish",
            availabilityDay = 5
        )
        assertEquals(5, combined.activeFilterCount)
        assertEquals(
            listOf("u_carlos"),
            filterAndSortExploreMentors(
                candidates = all,
                rawQuery = "",
                filter = combined,
                currentUserId = me,
                blockedUserIds = setOf(blockedId)
            ).map { it.id }
        )

        // Exact @username self search still works even with active filters
        assertEquals(
            listOf(me),
            filterAndSortExploreMentors(
                candidates = all,
                rawQuery = "@my_handle",
                filter = combined,
                currentUserId = me,
                blockedUserIds = setOf(blockedId)
            ).map { it.id }
        )

        // Sorting: BEST_MATCH, HIGHEST_RATED (tie-breaks by reviewsCount), MOST_EXPERIENCED
        val matchScores = mapOf("u_aarav" to 50, "u_maya" to 90, "u_carlos" to 70, "u_blank" to 10)
        assertEquals(
            listOf("u_maya", "u_carlos", "u_aarav", "u_blank"),
            filterAndSortExploreMentors(
                candidates = all,
                rawQuery = "",
                filter = ExploreFilterState(sortBy = ExploreSortOption.BEST_MATCH),
                currentUserId = me,
                blockedUserIds = setOf(blockedId),
                matchScoreFor = { matchScores[it.id] ?: 0 }
            ).map { it.id }
        )
        assertEquals(
            listOf("u_maya", "u_aarav", "u_blank", "u_carlos"),
            filterAndSortExploreMentors(
                candidates = all,
                rawQuery = "",
                filter = ExploreFilterState(sortBy = ExploreSortOption.HIGHEST_RATED),
                currentUserId = me,
                blockedUserIds = setOf(blockedId),
                matchScoreFor = { matchScores[it.id] ?: 0 }
            ).map { it.id }
        )
        assertEquals(
            listOf("u_maya", "u_carlos", "u_aarav", "u_blank"),
            filterAndSortExploreMentors(
                candidates = all,
                rawQuery = "",
                filter = ExploreFilterState(sortBy = ExploreSortOption.MOST_EXPERIENCED),
                currentUserId = me,
                blockedUserIds = setOf(blockedId),
                matchScoreFor = { matchScores[it.id] ?: 0 }
            ).map { it.id }
        )

        // Removing one filter & resetFilters preserve sortBy
        val withSort = combined.copy(sortBy = ExploreSortOption.HIGHEST_RATED)
        val withoutMode = withSort.withoutFilter(ExploreFilterChipKind.MODE)
        assertEquals("All", withoutMode.mode)
        assertEquals(4, withoutMode.activeFilterCount)
        assertEquals(ExploreSortOption.HIGHEST_RATED, withoutMode.sortBy)
        val reset = withSort.resetFilters()
        assertEquals(0, reset.activeFilterCount)
        assertEquals(ExploreSortOption.HIGHEST_RATED, reset.sortBy)

        // Empty state message suggests removing a specific filter
        val msg = emptyExploreMessage(combined, "")
        assertTrue(msg.contains("removing one filter", ignoreCase = true))
        assertTrue(msg.contains("Music"))
        assertTrue(emptyExploreMessage(ExploreFilterState(), "harpsichord").contains("clearing your search", ignoreCase = true))

        // Language options include base languages + candidate languages without duplicates
        val langs = availableExploreLanguages(listOf("English", "Hindi"), all)
        assertEquals(listOf("All", "English", "Hindi", "Spanish"), langs)
    }

    @Test
    fun structuredSkillTaxonomyFilteringMatchingAndDeserialization() {
        val catalog = listOf(
            SkillCatalogOption("guitar", "Guitar", "Music"),
            SkillCatalogOption("python", "Python Basics", "Coding"),
            SkillCatalogOption("ui_ux", "UI/UX Design", "Design"),
            SkillCatalogOption("cooking", "Home Cooking", "Cooking"),
            SkillCatalogOption("custom_sitar", "Sitar", "Music", isCustom = true)
        )

        // Category & query filtering
        assertEquals(
            listOf("guitar", "custom_sitar"),
            filterSkillCatalog(catalog, "", "Music").map { it.id }
        )
        assertEquals(
            listOf("python"),
            filterSkillCatalog(catalog, "coding", "All").map { it.id }
        )
        assertTrue(hasExactSkillCatalogMatch(catalog, "  guitar  "))
        assertTrue(hasExactSkillCatalogMatch(catalog, "ui_ux"))
        assertFalse(hasExactSkillCatalogMatch(catalog, "Tabla"))

        // Slug/category/level normalization
        assertEquals("sitar_tabla", slugifySkillId("  Sitar & Tabla! "))
        assertEquals("Music", normalizeSkillCategory("music"))
        assertEquals("Other", normalizeSkillCategory("unknown-bucket"))
        assertEquals("Advanced", normalizeSkillLevel("advanced"))
        assertEquals("Beginner", normalizeSkillLevel("invalid", fallback = "Beginner"))

        // Canonical skillId matching handles spelling variants without text parsing
        val match = computeStructuredReciprocalMatch(
            myTeachSkills = listOf(StructuredSkillMatchInput(skillId = "guitar", name = "Acoustic Guitar", category = "Music", level = "Intermediate")),
            myWantSkills = listOf(StructuredSkillMatchInput(skillId = "python", name = "Py", category = "Coding", level = "Beginner")),
            myLanguage = "English",
            myMode = "Online",
            myFreeDays = setOf(0, 2),
            candidateTeachSkills = listOf(StructuredSkillMatchInput(skillId = "python", name = "Python Basics", category = "Coding", level = "Intermediate")),
            candidateWantSkills = listOf(StructuredSkillMatchInput(skillId = "guitar", name = "Guitar", category = "Music", level = "Beginner")),
            candidateLanguage = "English",
            candidateMode = "Online",
            candidateFreeDays = setOf(2, 4)
        )
        assertTrue(match.isReciprocal)
        assertEquals(listOf("Python Basics"), match.teachesWhatIWant)
        assertEquals(listOf("Guitar"), match.wantsWhatITeach)
        assertEquals(6, match.levelScore)
        assertEquals(92, match.score)

        // Explore category filter prefers structured teachSkillCategories
        val chef = Mentor(
            id = "u_chef",
            name = "Chef",
            role = "Member",
            rating = 4.5f,
            experienceYears = 2,
            likesLabel = "0",
            swapsLabel = "0",
            reviewsCount = 0,
            avatar = Res.drawable.avatar_james,
            phone = "",
            email = "",
            linkedInUrl = "",
            description = "",
            achievements = emptyList(),
            categoryTags = emptyList(),
            teachSkillCategories = setOf("Cooking")
        )
        assertTrue(matchesExploreCategory(chef, "Cooking"))
        assertFalse(matchesExploreCategory(chef, "Music"))

        // Literal member search fallback checks structured skill names & categories before skillOwned
        assertTrue(
            matchesMemberSearchLiterally(
                username = "chef_b",
                firstName = "Bob",
                lastName = "Chef",
                occupation = "Member",
                skillOwned = "LegacyOnlyText",
                rawQuery = "Cooking",
                skillNames = listOf("South Indian Cooking"),
                skillCategories = listOf("Cooking")
            )
        )
        assertFalse(
            matchesMemberSearchLiterally(
                username = "chef_b",
                firstName = "Bob",
                lastName = "Chef",
                occupation = "Member",
                skillOwned = "LegacyOnlyText",
                rawQuery = "LegacyOnlyText",
                skillNames = listOf("South Indian Cooking"),
                skillCategories = listOf("Cooking")
            )
        )

        // DTO deserialization with structured teach_skills & want_skills JSONB
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val row = json.decodeFromString<MemberDirectoryRow>(
            """
            {
              "id": "u_struct",
              "username": "maya_s",
              "teach_skills": [{"skill_id":"python","name":"Python Basics","category":"Coding","level":"Advanced"}],
              "want_skills": [{"skill_id":"guitar","name":"Guitar","category":"Music","level":"Beginner"}]
            }
            """.trimIndent()
        )
        assertEquals(listOf(StructuredSkillEntry("python", "Python Basics", "Coding", "Advanced")), row.teachSkills)
        assertEquals(listOf(StructuredSkillEntry("guitar", "Guitar", "Music", "Beginner")), row.wantSkills)

        val taxRow = json.decodeFromString<SkillTaxonomyRow>("""{"id":"guitar","name":"Guitar","category":"Music"}""")
        assertFalse(taxRow.isCustom)
        assertEquals("approved", taxRow.status)

        val userSkillRow = UserSkillRow(userId = "u1", skillId = "guitar", kind = SKILL_KIND_TEACH, level = "Advanced")
        assertEquals("teach", userSkillRow.kind)
        assertEquals("want", SKILL_KIND_WANT)
    }

    @Test
    fun communityPostsCommentsMembersPreviewAndWorkshopLinking() {
        val alice = "11111111-1111-1111-1111-111111111111"
        val bob = "22222222-2222-2222-2222-222222222222"
        val charlie = "33333333-3333-3333-3333-333333333333"

        // Post & comment validation
        assertNull(validateCommunityPostBody("Hello everyone!"))
        assertNull(validateCommunityPostBody("a".repeat(MAX_POST_LENGTH)))
        assertNotNull(validateCommunityPostBody("   "))
        assertNotNull(validateCommunityPostBody("a".repeat(MAX_POST_LENGTH + 1)))

        assertNull(validateCommunityCommentBody("Great tip!"))
        assertNull(validateCommunityCommentBody("c".repeat(MAX_COMMENT_LENGTH)))
        assertNotNull(validateCommunityCommentBody(""))
        assertNotNull(validateCommunityCommentBody("c".repeat(MAX_COMMENT_LENGTH + 1)))

        // Member-only posting guard
        assertTrue(canPostInCommunity(isSignedIn = true, isMember = true, isCatalogReadOnly = false))
        assertFalse(canPostInCommunity(isSignedIn = true, isMember = false, isCatalogReadOnly = false))
        assertFalse(canPostInCommunity(isSignedIn = false, isMember = true, isCatalogReadOnly = false))
        assertFalse(canPostInCommunity(isSignedIn = true, isMember = true, isCatalogReadOnly = true))

        // Delete permission: author or group creator only
        assertTrue(canDeleteCommunityContent(currentUserId = bob, authorId = bob, communityCreatorId = alice))
        assertTrue(canDeleteCommunityContent(currentUserId = alice, authorId = bob, communityCreatorId = alice))
        assertFalse(canDeleteCommunityContent(currentUserId = charlie, authorId = bob, communityCreatorId = alice))
        assertFalse(canDeleteCommunityContent(currentUserId = null, authorId = bob, communityCreatorId = alice))

        // Member display name & summary formatting
        assertEquals("Alice Creator", formatCommunityMemberDisplayName("Alice", "Creator", "alice_c", alice))
        assertEquals("@bob_m", formatCommunityMemberDisplayName("", "", "@bob_m", bob))
        assertEquals("Member (333333)", formatCommunityMemberDisplayName("", "", "", charlie))
        assertEquals("1 member", formatMemberCountSummary(1, "10+"))
        assertEquals("14 members", formatMemberCountSummary(14, "10+"))
        assertEquals("10+ members", formatMemberCountSummary(0, "10+"))

        // Workshop linking & filtering
        val ws1 = WorkshopItem("w1", "Jam", "Alice", "Sat", "Online", 2, 10, hostId = alice, communityId = "comm_a")
        val ws2 = WorkshopItem("w2", "Theory", "Alice", "Sun", "Online", 1, 10, hostId = alice, communityId = null)
        val ws3 = WorkshopItem("w3", "Design", "Bob", "Mon", "Online", 0, 10, hostId = bob, communityId = "comm_b")
        assertEquals(listOf("w1"), workshopsForCommunity(listOf(ws1, ws2, ws3), "comm_a").map { it.id })
        assertEquals(listOf("w2"), linkableWorkshopsForCommunity(listOf(ws1, ws2, ws3), alice, "comm_a").map { it.id })
        assertTrue(linkableWorkshopsForCommunity(listOf(ws1, ws2, ws3), null, "comm_a").isEmpty())

        // Blocking filters community posts & comments
        val posts = listOf(
            CommunityPost("p1", "comm_a", alice, "Alice", "Welcome"),
            CommunityPost("p2", "comm_a", bob, "Bob", "Blocked post")
        )
        assertEquals(listOf("p1"), filterBlockedCommunityPosts(posts, setOf(bob)).map { it.id })
        val comments = listOf(
            CommunityComment("c1", "p1", "comm_a", alice, "Alice", "Hi"),
            CommunityComment("c2", "p1", "comm_a", bob, "Bob", "Blocked reply")
        )
        assertEquals(listOf("c1"), filterBlockedCommunityComments(comments, setOf(bob)).map { it.id })

        // DTO JSON deserialization
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val commentRow = json.decodeFromString<CommunityPostCommentRow>(
            """{"id":"c1","post_id":"p1","community_id":"comm_a","author_id":"$alice","author_name":"Alice","body":"Nice!"}"""
        )
        assertEquals("p1", commentRow.postId)
        assertEquals("comm_a", commentRow.communityId)
        assertEquals("Nice!", commentRow.body)

        val memberRow = json.decodeFromString<CommunityMemberDetailRow>(
            """{"user_id":"$alice","username":"alice_c","first_name":"Alice","last_name":"C","occupation":"Musician","is_creator":true}"""
        )
        assertTrue(memberRow.isCreator)
        assertEquals("alice_c", memberRow.username)

        val previewRow = json.decodeFromString<CommunityPreviewRow>(
            """{"community_id":"comm_a","member_count":5,"post_count":3,"comment_count":7,"workshop_count":2,"is_member":false}"""
        )
        assertEquals(5, previewRow.memberCount)
        assertEquals(3, previewRow.postCount)
        assertEquals(7, previewRow.commentCount)
        assertEquals(2, previewRow.workshopCount)
        assertFalse(previewRow.isMember)
    }

    @Test
    fun workshopWaitlistActionsHostModeDtosAndNotificationMapping() {
        val hostId = "11111111-1111-1111-1111-111111111111"
        val userId = "22222222-2222-2222-2222-222222222222"
        val openPaid = WorkshopItem(
            id = "ws_1",
            title = "Design Lab",
            host = "by Host",
            dateTime = "Sat 4 pm",
            location = "Online",
            filledSeats = 1,
            totalSeats = 2,
            creditCost = 2,
            hostId = hostId
        )
        val full = openPaid.copy(filledSeats = 2, waitlistCount = 1)
        val joined = full.copy(joined = true)
        val waitlistedOnFull = full.copy(waitlisted = true)
        val waitlistedSeatOpened = openPaid.copy(waitlisted = true)

        assertEquals(WorkshopAction.HOST_MANAGE, resolveWorkshopAction(openPaid, availableCredits = 5, currentUserId = hostId))
        assertEquals(WorkshopAction.JOIN, resolveWorkshopAction(openPaid, availableCredits = 2, currentUserId = userId))
        assertEquals(WorkshopAction.INSUFFICIENT_CREDITS, resolveWorkshopAction(openPaid, availableCredits = 1, currentUserId = userId))
        assertEquals(WorkshopAction.JOIN_WAITLIST, resolveWorkshopAction(full, availableCredits = 0, currentUserId = userId))
        assertEquals(WorkshopAction.LEAVE, resolveWorkshopAction(joined, availableCredits = 0, currentUserId = userId))
        assertEquals(WorkshopAction.LEAVE_WAITLIST, resolveWorkshopAction(waitlistedOnFull, availableCredits = 5, currentUserId = userId))
        assertEquals(WorkshopAction.JOIN, resolveWorkshopAction(waitlistedSeatOpened, availableCredits = 2, currentUserId = userId))
        assertEquals(WorkshopAction.INSUFFICIENT_CREDITS, resolveWorkshopAction(waitlistedSeatOpened, availableCredits = 1, currentUserId = userId))

        assertEquals("Free", formatWorkshopCostLabel(0))
        assertEquals("1 credit", formatWorkshopCostLabel(1))
        assertEquals("3 credits", formatWorkshopCostLabel(3))

        val afterWaitlist = resolveWorkshopAfterWaitlistToggle(full, waitlisted = true, serverFilledSeats = 2, serverTotalSeats = 2, serverWaitlistCount = 2)
        assertTrue(afterWaitlist.waitlisted)
        assertEquals(2, afterWaitlist.waitlistCount)
        val afterJoinFromWaitlist = resolveWorkshopAfterToggle(
            current = afterWaitlist.copy(filledSeats = 1),
            joining = true,
            applied = true,
            duplicate = false,
            serverFilledSeats = 2,
            serverTotalSeats = 2,
            serverWaitlistCount = 1
        )
        assertTrue(afterJoinFromWaitlist.joined)
        assertFalse(afterJoinFromWaitlist.waitlisted)
        assertEquals(1, afterJoinFromWaitlist.waitlistCount)

        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val wsRow = json.decodeFromString<WorkshopRow>(
            """{"id":"ws_1","title":"Design Lab","host_id":"$hostId","host_name":"by Host","filled_seats":2,"total_seats":2,"waitlist_count":3,"credit_cost":2}"""
        )
        assertEquals(3, wsRow.waitlistCount)
        assertEquals(2, wsRow.creditCost)

        val attRow = json.decodeFromString<WorkshopAttendeeDetailRow>(
            """{"user_id":"$userId","username":"bob","first_name":"Bob","last_name":"W","status":"WAITLISTED","waitlist_position":1}"""
        )
        assertEquals("WAITLISTED", attRow.status)
        assertEquals(1, attRow.waitlistPosition)

        val rpcRow = json.decodeFromString<WorkshopWaitlistRpcResult>(
            """{"applied":true,"duplicate":false,"waitlisted":true,"filled_seats":2,"total_seats":2,"waitlist_count":1,"waitlist_position":1}"""
        )
        assertTrue(rpcRow.waitlisted)
        assertEquals(1, rpcRow.waitlistPosition)

        val notif = mapBackendNotificationToUi(
            id = "ntf_ws_1",
            type = "workshop",
            title = "Seat opened: Design Lab",
            body = "A seat just freed up.",
            relatedId = "ws_1",
            isRead = false,
            createdAt = null,
            today = CalendarDate(2026, 12, 27),
            toLocalDateTime = { Pair(CalendarDate(2026, 12, 27), 600) },
            swaps = emptyList()
        )
        assertEquals("workshop", notif.kind)
        assertEquals("ws_1", notif.relatedId)
    }

    @Test
    fun coursesAndArticlesProgressValidationAndFallback() {
        // Normalization drops out-of-range/duplicate indices and sorts
        assertEquals(listOf(0, 2, 3), normalizeCompletedLessonIndices(listOf(-1, 3, 2, 2, 0, 9), totalLessons = 4))
        assertEquals(emptyList<Int>(), normalizeCompletedLessonIndices(listOf(0, 1), totalLessons = 0))

        // Progress calculation across all states
        val notEnrolled = computeCourseProgress(totalLessons = 4, completedLessons = emptySet(), enrolled = false)
        assertEquals(0, notEnrolled.completedCount)
        assertEquals(0, notEnrolled.percent)
        assertEquals("Not enrolled", notEnrolled.statusLabel)
        assertFalse(notEnrolled.isCompleted)

        val enrolledZero = computeCourseProgress(totalLessons = 4, completedLessons = emptySet(), enrolled = true)
        assertEquals("Enrolled · 0 / 4 lessons done", enrolledZero.statusLabel)

        val half = computeCourseProgress(totalLessons = 4, completedLessons = setOf(0, 2, 99), enrolled = true)
        assertEquals(2, half.completedCount)
        assertEquals(50, half.percent)
        assertEquals(0.5f, half.fraction)
        assertEquals("2 / 4 lessons done (50%)", half.statusLabel)
        assertFalse(half.isCompleted)

        val done = computeCourseProgress(totalLessons = 3, completedLessons = setOf(0, 1, 2), enrolled = true)
        assertTrue(done.isCompleted)
        assertEquals(100, done.percent)
        assertEquals("Completed (3/3)", done.statusLabel)

        // Honest enrollment label
        assertEquals("Self-paced", formatEnrollmentCountLabel(0))
        assertEquals("1 enrolled", formatEnrollmentCountLabel(1))
        assertEquals("12 enrolled", formatEnrollmentCountLabel(12))

        // Admin CMS helpers & validation
        assertEquals(listOf("1. Intro", "2. Practice"), parseLessonsText(" 1. Intro \n\n  2. Practice \n "))
        assertEquals("ui_ux_design_guide", slugifyContentId("UI/UX Design Guide!", "course"))
        assertEquals("course_item", slugifyContentId("!", "course"))
        assertNotNull(validateCourseDraft("A", "Inst", "Design", "1 h", "Long enough summary", listOf("L1")))
        assertNotNull(validateCourseDraft("Valid", "", "Design", "1 h", "Long enough summary", listOf("L1")))
        assertNotNull(validateCourseDraft("Valid", "Inst", "Design", "1 h", "Too short", listOf("L1")))
        assertNotNull(validateCourseDraft("Valid", "Inst", "Design", "1 h", "Long enough summary", emptyList()))
        assertNull(validateCourseDraft("Valid", "Inst", "Design", "1 h", "Long enough summary", listOf("Lesson 1")))

        assertNotNull(validateArticleDraft("A", "Valid excerpt text", "Valid body text that is long enough."))
        assertNotNull(validateArticleDraft("Title", "Short", "Valid body text that is long enough."))
        assertNotNull(validateArticleDraft("Title", "Valid excerpt text", "Too short"))
        assertNull(validateArticleDraft("Title", "Valid excerpt text", "Valid body text that is long enough."))

        // Offline article fallback preference: cache > seed > empty
        val (fromCache, srcCache) = resolveOfflineArticlesFallback(listOf("c1"), listOf("s1"))
        assertEquals(listOf("c1"), fromCache)
        assertEquals(com.skillcircle.model.CatalogSource.CACHED, srcCache)
        val (fromSeed, srcSeed) = resolveOfflineArticlesFallback(emptyList<String>(), listOf("s1"))
        assertEquals(listOf("s1"), fromSeed)
        assertEquals(com.skillcircle.model.CatalogSource.SEED_FALLBACK, srcSeed)
        val (fromEmpty, srcEmpty) = resolveOfflineArticlesFallback(emptyList<String>(), emptyList())
        assertTrue(fromEmpty.isEmpty())
        assertEquals(com.skillcircle.model.CatalogSource.EMPTY, srcEmpty)

        // DTO JSON deserialization defaults remain backwards compatible
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val article = json.decodeFromString<ArticleRow>(
            """{"id":"a1","title":"Guide","excerpt":"Short excerpt","full_body":"Long body content here.","is_featured":true}"""
        )
        assertEquals("article_books", article.coverKey)
        assertTrue(article.isPublished)

        val progressRow = json.decodeFromString<CourseProgressRow>(
            """{"user_id":"u1","course_id":"c1","completed_lessons":[0,2]}"""
        )
        assertTrue(progressRow.enrolled)
        assertEquals(listOf(0, 2), progressRow.completedLessons)
    }

    @Test
    fun accountSettingsEmailPasswordAndContactVisibilityRulesWork() {
        // Every ContactVisibility option has a non-blank label & description
        ContactVisibility.entries.forEach { option ->
            assertTrue(option.label.isNotBlank())
            assertTrue(option.description.isNotBlank())
            assertEquals(option, ContactVisibility.fromWire(option.wireValue))
        }

        // Peer contact visibility mirrors server-side get_mentor_contact() rules
        assertTrue(canDisplayPeerContact(ContactVisibility.NOBODY, hasAcceptedSwap = false, isSelf = true, isBlocked = false))
        assertFalse(canDisplayPeerContact(ContactVisibility.EVERYONE, hasAcceptedSwap = true, isSelf = false, isBlocked = true))
        assertFalse(canDisplayPeerContact(ContactVisibility.ACCEPTED_SWAPS, hasAcceptedSwap = false, isSelf = false, isBlocked = false))
        assertTrue(canDisplayPeerContact(ContactVisibility.ACCEPTED_SWAPS, hasAcceptedSwap = true, isSelf = false, isBlocked = false))
        assertFalse(canDisplayPeerContact(ContactVisibility.NOBODY, hasAcceptedSwap = true, isSelf = false, isBlocked = false))
        assertTrue(canDisplayPeerContact(ContactVisibility.EVERYONE, hasAcceptedSwap = false, isSelf = false, isBlocked = false))

        // Email change validation with confirmation
        assertNotNull(validateEmailChange("old@example.com", "bad-email", "bad-email"))
        assertNotNull(validateEmailChange("old@example.com", "new@example.com", ""))
        assertNotNull(validateEmailChange("old@example.com", "new@example.com", "other@example.com"))
        assertNotNull(validateEmailChange("old@example.com", "OLD@example.com", "old@example.com"))
        assertNull(validateEmailChange("old@example.com", "new@example.com", "NEW@example.com"))

        // Password change validation with confirmation
        assertNotNull(validatePasswordChange("short1", "short1"))
        assertNotNull(validatePasswordChange("NoDigitsHere", "NoDigitsHere"))
        assertNotNull(validatePasswordChange("StrongPass1", ""))
        assertNotNull(validatePasswordChange("StrongPass1", "StrongPass2"))
        assertNull(validatePasswordChange("StrongPass1", "StrongPass1"))
    }

    @Test
    fun serverNotificationBadgeAndClassReminderKindRulesWork() {
        val today = CalendarDate(2026, 12, 27)
        val utcConverter: (Long) -> Pair<CalendarDate, Int> = { ms ->
            val daySize = 86_400_000L
            val day = ms / daySize
            val mod = (ms % daySize).coerceAtLeast(0L)
            CalendarDate.fromEpochDay(day) to (mod / 60_000L).toInt()
        }
        val reminder = mapBackendNotificationToUi(
            id = "ntf_rem_1",
            type = "class_reminder",
            title = "Upcoming class: Coroutines",
            body = "27 Dec · 17:00 - 18:00",
            relatedId = "cls_1",
            isRead = false,
            createdAt = "2026-12-27T16:30:00Z",
            today = today,
            toLocalDateTime = utcConverter,
            swaps = emptyList()
        )
        val readWallet = mapBackendNotificationToUi(
            id = "ntf_wal_1",
            type = "wallet",
            title = "Spent 2 time credits",
            body = "Design Systems Lab",
            relatedId = "ws_1",
            isRead = true,
            createdAt = "2026-12-27T10:00:00Z",
            today = today,
            toLocalDateTime = utcConverter,
            swaps = emptyList()
        )

        // Authoritative server count takes precedence over local list length; falls back to loaded rows
        assertEquals(7, resolveUnreadNotificationBadgeCount(serverUnreadCount = 7, loadedNotifications = listOf(reminder, readWallet)))
        assertEquals(0, resolveUnreadNotificationBadgeCount(serverUnreadCount = -3, loadedNotifications = listOf(reminder)))
        assertEquals(1, resolveUnreadNotificationBadgeCount(serverUnreadCount = null, loadedNotifications = listOf(reminder, readWallet)))

        // Prominent unread badge styling covers swap, accept, message, class_reminder, and wallet
        assertTrue(isProminentNotificationKind("swap"))
        assertTrue(isProminentNotificationKind("accept"))
        assertTrue(isProminentNotificationKind("message"))
        assertTrue(isProminentNotificationKind("class_reminder"))
        assertTrue(isProminentNotificationKind("wallet"))
        assertFalse(isProminentNotificationKind("info"))
        assertFalse(isProminentNotificationKind("star"))
    }

    @Test
    fun pushNotificationPayloadRoutingCoversChatSwapAndTimetable() {
        assertEquals(
            PushNotificationTarget.ChatThread("thr_123"),
            parsePushNotificationTarget(mapOf("thread_id" to " thr_123 "))
        )
        assertEquals(
            PushNotificationTarget.ChatThread("thr_456"),
            parsePushNotificationTarget(mapOf("threadId" to "thr_456"))
        )
        assertEquals(
            PushNotificationTarget.ChatThread("thr_rel"),
            parsePushNotificationTarget(mapOf("type" to "message", "related_id" to "thr_rel"))
        )
        assertEquals(
            PushNotificationTarget.Swap("RECEIVED"),
            parsePushNotificationTarget(mapOf("swap_tab" to "received"))
        )
        assertEquals(
            PushNotificationTarget.Swap("SEND"),
            parsePushNotificationTarget(mapOf("type" to "accept"))
        )
        assertEquals(
            PushNotificationTarget.Swap("RECEIVED"),
            parsePushNotificationTarget(mapOf("type" to "swap"))
        )
        assertEquals(
            PushNotificationTarget.Timetable,
            parsePushNotificationTarget(mapOf("open_timetable" to "true"))
        )
        assertEquals(
            PushNotificationTarget.Timetable,
            parsePushNotificationTarget(mapOf("type" to "class_reminder", "related_id" to "cls_1"))
        )
        assertEquals(
            PushNotificationTarget.Timetable,
            parsePushNotificationTarget(mapOf("route" to "timetable"))
        )
        assertEquals(
            PushNotificationTarget.Timetable,
            parsePushNotificationTarget(mapOf("reminder_id" to "cls_99"))
        )
        assertNull(parsePushNotificationTarget(emptyMap()))
        assertNull(parsePushNotificationTarget(mapOf("type" to "wallet", "related_id" to "ws_1")))
        assertNull(parsePushNotificationTarget(mapOf("thread_id" to "   ")))
    }

    @Test
    fun classReminderPlanningSchedulesActiveFutureClassesAndSkipsOthers() {
        val toEpochMs: (CalendarDate, Int, Int) -> Long = { date, hour, minute ->
            date.toEpochDay() * 86_400_000L + hour * 3_600_000L + minute * 60_000L
        }
        val nowMs = toEpochMs(CalendarDate(2026, 12, 27), 12, 0)

        val futureClassLater = ScheduledClass(
            id = "cls_later",
            monthName = "December",
            dayOfMonth = 27,
            year = 2026,
            timingLabel = "6:00 - 7:00 pm",
            totalDays = 1,
            gapDays = 0,
            note = "",
            partnerName = "Maya",
            topic = "Kotlin Flows",
            classDate = "2026-12-27"
        )
        val futureClassEarlier = ScheduledClass(
            id = "cls_earlier",
            monthName = "December",
            dayOfMonth = 27,
            year = 2026,
            timingLabel = "15:30 - 16:30",
            totalDays = 1,
            gapDays = 0,
            note = "",
            partnerName = "SkillCircle Session",
            topic = "Compose Layout",
            classDate = "2026-12-27"
        )
        val withinLeadWindow = ScheduledClass(
            id = "cls_soon",
            monthName = "December",
            dayOfMonth = 27,
            year = 2026,
            timingLabel = "12:45 - 13:45",
            totalDays = 1,
            gapDays = 0,
            note = "",
            partnerName = "Alex",
            topic = "SQL",
            classDate = "2026-12-27"
        )
        val cancelledClass = futureClassLater.copy(id = "cls_cancelled", status = ScheduledClassStatus.CANCELLED)
        val completedClass = futureClassLater.copy(id = "cls_done", status = ScheduledClassStatus.COMPLETED)
        val invalidTimeClass = futureClassLater.copy(id = "cls_bad_time", timingLabel = "TBD")

        val singlePlan = computeClassReminderPlan(futureClassLater, nowMs, CLASS_REMINDER_LEAD_TIME_MS, toEpochMs)
        assertNotNull(singlePlan)
        assertEquals(toEpochMs(CalendarDate(2026, 12, 27), 17, 0), singlePlan.triggerAtEpochMs)
        assertTrue(singlePlan.title.contains("Kotlin Flows"))
        assertTrue(singlePlan.body.contains("Maya"))

        assertNull(computeClassReminderPlan(withinLeadWindow, nowMs, CLASS_REMINDER_LEAD_TIME_MS, toEpochMs))
        assertNull(computeClassReminderPlan(cancelledClass, nowMs, CLASS_REMINDER_LEAD_TIME_MS, toEpochMs))
        assertNull(computeClassReminderPlan(completedClass, nowMs, CLASS_REMINDER_LEAD_TIME_MS, toEpochMs))
        assertNull(computeClassReminderPlan(invalidTimeClass, nowMs, CLASS_REMINDER_LEAD_TIME_MS, toEpochMs))

        val plans = computeClassReminderPlans(
            classes = listOf(futureClassLater, futureClassEarlier, futureClassLater, withinLeadWindow, cancelledClass, completedClass, invalidTimeClass),
            nowEpochMs = nowMs,
            leadTimeMs = CLASS_REMINDER_LEAD_TIME_MS,
            toEpochMillis = toEpochMs
        )
        assertEquals(listOf("cls_earlier", "cls_later"), plans.map { it.id })
        assertFalse(plans.first().body.contains("SkillCircle Session"))
    }
}
