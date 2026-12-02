package com.skillcircle

import com.skillcircle.backend.ProfileRow
import com.skillcircle.backend.SupabaseConfig
import com.skillcircle.data.SeedData
import com.skillcircle.model.UserProfile
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SkillCircleTest {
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
        }
    }

    @Test
    fun userProfileFullNameFormatsCleanly() {
        val p = UserProfile(firstName = "Supreeth", lastName = "Thakur")
        assertEquals("Supreeth Thakur", p.fullName)
        val blank = UserProfile(firstName = "", lastName = "")
        assertEquals("SkillCircle Member", blank.fullName)
    }

    @Test
    fun profileRowSerializesCleanlyForSupabase() {
        val row = ProfileRow(
            id = "user-123",
            firstName = "Supreeth",
            lastName = "Thakur",
            email = "supreeth@skillcircle.app",
            occupation = "Coder"
        )
        val json = Json.encodeToString(row)
        assertTrue(json.contains("\"first_name\":\"Supreeth\""))
        val decoded = Json.decodeFromString<ProfileRow>(json)
        assertEquals(row, decoded)
    }

    @Test
    fun supabaseDefaultConfigIsPresent() {
        assertEquals("https://cgpwsrpackhjgeqcpclo.supabase.co", SupabaseConfig.url)
        assertTrue(SupabaseConfig.isConfigured)
    }
}
