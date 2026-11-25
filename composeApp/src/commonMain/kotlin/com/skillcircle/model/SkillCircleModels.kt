package com.skillcircle.model

import androidx.compose.ui.graphics.ImageBitmap
import org.jetbrains.compose.resources.DrawableResource

enum class BottomTab {
    HOME,
    MESSAGES,
    SWAP,
    ACCOUNT
}

enum class SwapTab {
    SEND,
    RECEIVED
}

enum class SwapStatus(val label: String) {
    PENDING("Pending"),
    SEEN("Seen"),
    ACCEPTED("Accepted"),
    DECLINED("Declined")
}

sealed interface AppRoute {
    data object Splash : AppRoute
    data object Onboarding : AppRoute
    data object Login : AppRoute
    data object CreateAccount : AppRoute
    data class PersonalDob(val fromAccount: Boolean = false) : AppRoute
    data class PersonalCore(val fromAccount: Boolean = false) : AppRoute
    data class PersonalBio(val fromAccount: Boolean = false) : AppRoute
    data class UploadPictures(val fromAccount: Boolean = false) : AppRoute
    data object Home : AppRoute
    data class Search(val initialQuery: String = "", val showResultsImmediately: Boolean = false) : AppRoute
    data class MentorProfile(val mentorId: String, val searchContext: String = "Musician") : AppRoute
    data class Community(val initialCategory: String = "") : AppRoute
    data class Swap(val initialTab: SwapTab = SwapTab.SEND) : AppRoute
    data object Messages : AppRoute
    data class ChatThread(val threadId: String) : AppRoute
    data object Account : AppRoute
    data class ScheduleClass(val preselectedThreadId: String? = null) : AppRoute
    data object ScheduleRecipients : AppRoute
    data object TimeTable : AppRoute
    data object Premium : AppRoute
    data object History : AppRoute
    data object Portfolio : AppRoute
    data object PersonaliseCoaching : AppRoute
    data object Bookmarks : AppRoute
}

data class Mentor(
    val id: String,
    val name: String,
    val role: String,
    val rating: Float,
    val experienceYears: Int,
    val likesLabel: String,
    val swapsLabel: String,
    val reviewsCount: Int,
    val avatar: DrawableResource,
    val phone: String,
    val email: String,
    val linkedInUrl: String,
    val description: String,
    val achievements: List<String>,
    val categoryTags: List<String>
)

data class Course(
    val id: String,
    val title: String,
    val instructor: String,
    val studentsLabel: String,
    val durationLabel: String,
    val thumbnail: DrawableResource,
    val category: String,
    val summary: String,
    val lessons: List<String>
)

data class ExploreArticle(
    val id: String,
    val title: String,
    val excerpt: String,
    val fullBody: String,
    val authorName: String?,
    val authorAvatar: DrawableResource?,
    val coverImage: DrawableResource,
    val isFeatured: Boolean
)

data class CommunityGroup(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val memberCountLabel: String,
    val badgeCountLabel: String?,
    val memberAvatars: List<DrawableResource>,
    val joined: Boolean = false
)

data class SwapEntry(
    val id: String,
    val mentorId: String,
    val isSentByMe: Boolean,
    val status: SwapStatus,
    val note: String = "Skill swap request"
)

data class ChatMessage(
    val id: String,
    val senderIsMe: Boolean,
    val text: String,
    val timestamp: String,
    val isWelcomeBanner: Boolean = false,
    val isTypingIndicator: Boolean = false,
    val scheduleInviteState: ScheduleInviteState? = null
)

enum class ScheduleInviteState {
    PENDING_TAP,
    ACCEPTED
}

data class ChatThread(
    val id: String,
    val mentorId: String?,
    val title: String,
    val subtitlePreview: String,
    val timeLabel: String,
    val avatar: DrawableResource,
    val isOnline: Boolean,
    val hasUnread: Boolean,
    val messages: List<ChatMessage>
)

data class ScheduledClass(
    val id: String,
    val monthName: String,
    val dayOfMonth: Int,
    val year: Int,
    val timingLabel: String,
    val totalDays: Int,
    val gapDays: Int,
    val note: String,
    val partnerName: String,
    val topic: String
)

data class HistoryItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val dateLabel: String,
    val statusLabel: String
)

data class MembershipPlan(
    val id: String,
    val months: Int,
    val pricePerMonth: String,
    val saveBadge: String?
)

data class UserProfile(
    val firstName: String = "Supreeth",
    val lastName: String = "Thakur",
    val phone: String = "+91 98765 43210",
    val email: String = "supreeth@skillcircle.app",
    val password: String = "skillcircle123",
    val dobMonthIndex: Int = 4, // May (0-based)
    val dobYear: Int = 2003,
    val dobDay: Int = 6,
    val occupation: String = "",
    val skillOwned: String = "",
    val experienceYears: Int = 0,
    val location: String = "",
    val workLink: String = "",
    val description: String = "",
    val achievements: String = "",
    val primaryPhotoPresetIndex: Int = -1,
    val secondaryPhotoPresetIndex: Int = -1,
    val customPrimaryBitmap: ImageBitmap? = null,
    val customSecondaryBitmap: ImageBitmap? = null
) {
    val fullName: String
        get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "SkillCircle Member" }
}
