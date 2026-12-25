package com.skillcircle

import com.skillcircle.model.CalendarDate
import com.skillcircle.model.ContactVisibility
import com.skillcircle.model.ScheduledClass
import com.skillcircle.model.ScheduledClassStatus
import com.skillcircle.model.TeachSkillEntry
import com.skillcircle.model.UserReview
import com.skillcircle.model.WorkshopItem
import com.skillcircle.model.WorkshopJoinGuard
import com.skillcircle.model.calculateProfileCompleteness
import com.skillcircle.model.computeAverageRating
import com.skillcircle.model.computeReciprocalMatch
import com.skillcircle.model.escapeSqlLikePattern
import com.skillcircle.model.evaluateWorkshopJoinGuard
import com.skillcircle.model.hasScheduleConflict
import com.skillcircle.model.isFutureScheduledSlot
import com.skillcircle.model.normalizeSearchPage
import com.skillcircle.model.parseAuthDeepLink
import com.skillcircle.model.validateCommunityName
import com.skillcircle.model.validateDobAgeRange
import com.skillcircle.model.validateEmail
import com.skillcircle.model.validateFutureScheduleProposal
import com.skillcircle.model.validateOnboardingCompleteness
import com.skillcircle.model.validatePasswordStrength
import com.skillcircle.model.validatePhone
import com.skillcircle.model.validateTextLength
import com.skillcircle.model.validateUsernameFull
import com.skillcircle.model.validateWorkLink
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
        assertEquals("guitar", escapeSqlLikePattern("guitar"))
        val (lim, off) = normalizeSearchPage(500, -10)
        assertEquals(50, lim)
        assertEquals(0, off)
    }

    @Test
    fun validatorsCoverBoundaryAndInvalidInputs() {
        assertNull(validateEmail("student@college.edu"))
        assertNotNull(validateEmail("not-an-email"))
        assertNotNull(validateEmail(""))

        assertNull(validatePasswordStrength("SwapPass123"))
        assertNotNull(validatePasswordStrength("short1"))
        assertNotNull(validatePasswordStrength("onlyletters"))
        assertNotNull(validatePasswordStrength("12345678"))

        assertNull(validatePhone("+91 98765 43210"))
        assertNull(validatePhone("", required = false))
        assertNotNull(validatePhone("123"))

        assertNull(validateUsernameFull("@aarav_dev"))
        assertNotNull(validateUsernameFull("admin"))
        assertNotNull(validateUsernameFull("a..b"))
        assertNotNull(validateUsernameFull("ab"))

        val today = CalendarDate(2026, 12, 25)
        assertNull(validateDobAgeRange(CalendarDate(2003, 5, 6), today))
        assertNotNull(validateDobAgeRange(CalendarDate(2020, 1, 1), today))
        assertNotNull(validateDobAgeRange(CalendarDate(2028, 1, 1), today))

        assertNull(validateWorkLink("https://skillcircle.app/portfolio"))
        assertNotNull(validateWorkLink("javascript:alert(1)"))

        assertNull(validateTextLength("Short bio", "Bio", 20, required = true))
        assertNotNull(validateTextLength("", "Bio", 20, required = true))
        assertNotNull(validateTextLength("a".repeat(25), "Bio", 20))

        assertNull(validateCommunityName("Guitar Circle", listOf("Piano Club")))
        assertNotNull(validateCommunityName("piano club", listOf("Piano Club")))
        assertNotNull(validateCommunityName("ab", emptyList()))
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
        val open = WorkshopItem("w1", "Guitar Jam", "Host", "Sat", "Online", filledSeats = 5, totalSeats = 10, joined = false)
        val full = open.copy(filledSeats = 10)
        val joined = open.copy(joined = true)

        assertEquals(WorkshopJoinGuard.ALLOW_JOIN, evaluateWorkshopJoinGuard(open, availableCredits = 2))
        assertEquals(WorkshopJoinGuard.INSUFFICIENT_CREDITS, evaluateWorkshopJoinGuard(open, availableCredits = 0))
        assertEquals(WorkshopJoinGuard.ALREADY_FULL, evaluateWorkshopJoinGuard(full, availableCredits = 5))
        assertEquals(WorkshopJoinGuard.ALLOW_LEAVE, evaluateWorkshopJoinGuard(joined, availableCredits = 0))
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
        assertTrue(comp.isMatchable)

        val reviews = listOf(
            UserReview("r1", "s1", "u1", "u2", "Alice", stars = 5),
            UserReview("r2", "s2", "u3", "u2", "Bob", stars = 4)
        )
        assertEquals(4.5f, computeAverageRating(reviews))
        assertEquals(0f, computeAverageRating(emptyList()))
    }

    @Test
    fun authDeepLinkAndContactVisibilityParseCleanly() {
        val recovery = parseAuthDeepLink("skillcircle://auth/callback#type=recovery&access_token=at1&refresh_token=rt1")
        assertEquals("recovery", recovery.kind)
        assertEquals("at1", recovery.accessToken)
        assertEquals("rt1", recovery.refreshToken)

        val expired = parseAuthDeepLink("skillcircle://auth/callback?error=access_denied&error_code=otp_expired")
        assertEquals("error", expired.kind)
        assertNotNull(expired.errorMessage)

        assertEquals(ContactVisibility.ACCEPTED_SWAPS, ContactVisibility.fromWire("unknown"))
        assertEquals(ContactVisibility.NOBODY, ContactVisibility.fromWire("nobody"))
        assertEquals(ContactVisibility.EVERYONE, ContactVisibility.fromWire("everyone"))
    }
}
