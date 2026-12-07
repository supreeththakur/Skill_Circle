package com.skillcircle

import com.skillcircle.backend.AppStorageSessionManager
import com.skillcircle.backend.MemberDirectoryRow
import com.skillcircle.backend.ProfileRow
import com.skillcircle.backend.SupabaseConfig
import com.skillcircle.data.SeedData
import com.skillcircle.model.HistoryItem
import com.skillcircle.model.UserProfile
import com.skillcircle.model.WEEKLY_CYCLE_MILLIS
import com.skillcircle.model.calculateTimeCreditSummary
import com.skillcircle.model.calculateWeeklyRolloutStatus
import com.skillcircle.model.computeElapsedWeeks
import com.skillcircle.model.isValidUsername
import com.skillcircle.model.normalizeUsername
import com.skillcircle.model.sanitizePublicCopy
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SkillCircleTest {
    private val tolerantJson = Json { ignoreUnknownKeys = true }

    @Test
    fun seedDataCoversAllCommunityCategories() {
        val cats = SeedData.communityCategories.toSet()
        val groupCats = SeedData.communities.map { it.category }.toSet()
        assertTrue(cats.all { it in groupCats }, "Every community category should have seeded groups")
    }

    @Test
    fun seedMentorsHaveRequiredDetails() {
        assertTrue(SeedData.mentors.size >= 8)
        SeedData.mentors.forEach { mentor ->
            assertTrue(mentor.name.isNotBlank())
            assertTrue(mentor.achievements.isNotEmpty())
            assertTrue(mentor.experienceYears > 0)
            assertTrue(mentor.effectiveUsername.isNotBlank())
        }
    }

    @Test
    fun userProfileFullNameFormatsCleanly() {
        val p = UserProfile(firstName = "Supreeth", lastName = "Thakur", username = "supreeth_t")
        assertEquals("Supreeth Thakur", p.fullName)
        assertEquals("supreeth_t", p.username)
        val blank = UserProfile(firstName = "", lastName = "")
        assertEquals("SkillCircle Member", blank.fullName)
    }

    @Test
    fun usernameNormalizationAndValidationWorkCleanly() {
        assertEquals("aarav_dev", normalizeUsername("  @Aarav_Dev "))
        assertTrue(isValidUsername("@aarav_dev.01"))
        assertFalse(isValidUsername("ab"))
        assertFalse(isValidUsername("bad user name"))
        assertFalse(isValidUsername("bad@handle"))
    }

    @Test
    fun pendingOrAcceptedSwapsDoNotDrainStarterCreditsToZero() {
        val history = listOf(
            HistoryItem("1", "Swap Request Sent", "Music", "Just now", "Sent"),
            HistoryItem("2", "Swap Request Sent", "Design", "Just now", "Sent"),
            HistoryItem("3", "Swap Accepted", "Coding", "Just now", "Accepted"),
            HistoryItem("4", "Swap Request Sent", "Fitness", "Just now", "Sent"),
            HistoryItem("5", "Swap Request Sent", "Dance", "Just now", "Sent"),
            HistoryItem("6", "Swap Request Sent", "Photo", "Just now", "Sent"),
            HistoryItem("7", "Scheduled Class", "Guitar", "Today", "Scheduled")
        )
        val summary = calculateTimeCreditSummary(starterCredits = 5, historyItems = history)
        assertEquals(5, summary.earned)
        assertEquals(0, summary.spent)
        assertEquals(5, summary.balance)

        val afterActualClasses = calculateTimeCreditSummary(
            starterCredits = 5,
            historyItems = history + listOf(
                HistoryItem("8", "Taught Kotlin", "Swap", "Now", "Earned"),
                HistoryItem("9", "Workshop", "Host", "Now", "Spent")
            )
        )
        assertEquals(6, afterActualClasses.earned)
        assertEquals(1, afterActualClasses.spent)
        assertEquals(5, afterActualClasses.balance)
    }

    @Test
    fun profileAndDirectoryRowsSerializeUsernameCleanly() {
        val row = ProfileRow(
            id = "user-123",
            username = "supreeth_t",
            firstName = "Supreeth",
            lastName = "Thakur",
            email = "supreeth@skillcircle.app",
            occupation = "Coder"
        )
        val json = Json.encodeToString(row)
        assertTrue(json.contains("\"username\":\"supreeth_t\""))
        assertTrue(json.contains("\"first_name\":\"Supreeth\""))
        val decoded = Json.decodeFromString<ProfileRow>(json)
        assertEquals(row, decoded)

        val dir = MemberDirectoryRow(
            id = "user-123",
            username = "supreeth_t",
            firstName = "Supreeth",
            lastName = "Thakur",
            occupation = "Coder"
        )
        val dirJson = tolerantJson.decodeFromString<MemberDirectoryRow>(
            Json.encodeToString(dir)
        )
        assertEquals(dir, dirJson)
    }

    @Test
    fun appStorageSessionManagerPersistsAndClearsSession() {
        runBlocking {
            AppStorageSessionManager.clearAllAuthCache()
            val sampleSession = UserSession(
                accessToken = "access-token-123",
                refreshToken = "refresh-token-456",
                expiresIn = 3600L,
                tokenType = "bearer",
                user = UserInfo(aud = "authenticated", id = "uid-abc-999")
            )
            AppStorageSessionManager.saveSession(sampleSession)
            val loaded = AppStorageSessionManager.loadSessionOrNull()
            assertEquals("access-token-123", loaded?.accessToken)
            assertEquals("uid-abc-999", AppStorageSessionManager.persistedUserId())

            AppStorageSessionManager.clearAllAuthCache()
            assertNull(AppStorageSessionManager.loadSessionOrNull())
        }
    }

    @Test
    fun supabaseDefaultConfigIsPresent() {
        assertEquals("https://cgpwsrpackhjgeqcpclo.supabase.co", SupabaseConfig.url)
        assertTrue(SupabaseConfig.isConfigured)
    }

    @Test
    fun weeklyCreditRolloutCalculatesCountdownAndElapsedWeeks() {
        val start = 1_700_000_000_000L
        val midWeek = calculateWeeklyRolloutStatus(
            cycleStartMs = start,
            nowMs = start + (3L * 24L * 60L * 60L * 1000L)
        )
        assertEquals(4, midWeek.remainingDays)
        assertTrue(midWeek.countdownLabel.contains("4 days"))
        assertEquals(0, computeElapsedWeeks(start, start + (6L * 24L * 60L * 60L * 1000L)))
        assertEquals(1, computeElapsedWeeks(start, start + WEEKLY_CYCLE_MILLIS))
        assertEquals(2, computeElapsedWeeks(start, start + 2L * WEEKLY_CYCLE_MILLIS + 10_000L))
    }

    @Test
    fun publicCopySanitizerRemovesInternalTechTerms() {
        val cleaned = sanitizePublicCopy("Kotlin Multiplatform & Swift using Compose Multiplatform and Supabase")
        assertFalse(cleaned.contains("Kotlin", ignoreCase = true))
        assertFalse(cleaned.contains("Compose", ignoreCase = true))
        assertFalse(cleaned.contains("Supabase", ignoreCase = true))
    }
}
