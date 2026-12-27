package com.skillcircle.backend

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NotificationRow(
    val id: String,
    @SerialName("recipient_id") val recipientId: String,
    val type: String = "info",
    val title: String,
    val body: String = "",
    @SerialName("related_id") val relatedId: String? = null,
    @SerialName("is_read") val isRead: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class ReviewRow(
    val id: String,
    @SerialName("session_id") val sessionId: String,
    @SerialName("reviewer_id") val reviewerId: String,
    @SerialName("reviewee_id") val revieweeId: String,
    @SerialName("reviewer_name") val reviewerName: String = "",
    val stars: Int,
    val tags: List<String> = emptyList(),
    @SerialName("review_text") val reviewText: String = "",
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class ReportRow(
    val id: String,
    @SerialName("reporter_id") val reporterId: String,
    @SerialName("reported_user_id") val reportedUserId: String? = null,
    @SerialName("reported_name") val reportedName: String = "",
    val reason: String,
    val details: String = "",
    val status: String = "open",
    @SerialName("resolution_note") val resolutionNote: String = "",
    @SerialName("resolved_by") val resolvedBy: String? = null,
    @SerialName("resolved_at") val resolvedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class BlockRow(
    @SerialName("blocker_id") val blockerId: String,
    @SerialName("blocked_user_id") val blockedUserId: String,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class BlockedUserRow(
    @SerialName("blocked_user_id") val blockedUserId: String,
    val username: String = "",
    @SerialName("first_name") val firstName: String = "",
    @SerialName("last_name") val lastName: String = "",
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class AvailabilityRow(
    @SerialName("user_id") val userId: String,
    @SerialName("day_of_week") val dayOfWeek: Int,
    @SerialName("start_hour") val startHour: Int = 17,
    @SerialName("end_hour") val endHour: Int = 19,
    val mode: String = "Both"
)

@Serializable
data class BookedSlotRow(
    @SerialName("slot_start_at") val slotStartAt: String? = null,
    @SerialName("slot_date") val slotDate: String? = null,
    @SerialName("start_minute") val startMinute: Int? = null
)

@Serializable
data class SkillTaxonomyRow(
    val id: String,
    val name: String,
    val category: String,
    @SerialName("is_custom") val isCustom: Boolean = false,
    val status: String = "approved"
)

@Serializable
data class UserSkillRow(
    @SerialName("user_id") val userId: String,
    @SerialName("skill_id") val skillId: String,
    val kind: String, // "teach" or "want"
    val level: String = "Intermediate"
)

@Serializable
data class StructuredSkillEntry(
    @SerialName("skill_id") val skillId: String = "",
    val name: String,
    val category: String = "",
    val level: String = "Intermediate"
)

@Serializable
data class CommunityPostRow(
    val id: String,
    @SerialName("community_id") val communityId: String,
    @SerialName("author_id") val authorId: String,
    @SerialName("author_name") val authorName: String = "",
    val body: String,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class CommunityPostCommentRow(
    val id: String,
    @SerialName("post_id") val postId: String,
    @SerialName("community_id") val communityId: String,
    @SerialName("author_id") val authorId: String,
    @SerialName("author_name") val authorName: String = "",
    val body: String,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class CommunityMemberDetailRow(
    @SerialName("user_id") val userId: String,
    val username: String = "",
    @SerialName("first_name") val firstName: String = "",
    @SerialName("last_name") val lastName: String = "",
    val occupation: String = "",
    @SerialName("avatar_url") val avatarUrl: String = "",
    val status: String = "joined",
    @SerialName("joined_at") val joinedAt: String? = null,
    @SerialName("is_creator") val isCreator: Boolean = false
)

@Serializable
data class CommunityPreviewRow(
    @SerialName("community_id") val communityId: String,
    @SerialName("member_count") val memberCount: Int = 0,
    @SerialName("post_count") val postCount: Int = 0,
    @SerialName("comment_count") val commentCount: Int = 0,
    @SerialName("workshop_count") val workshopCount: Int = 0,
    @SerialName("is_member") val isMember: Boolean = false
)

@Serializable
data class WorkshopRow(
    val id: String,
    val title: String,
    @SerialName("host_id") val hostId: String? = null,
    @SerialName("host_name") val hostName: String = "",
    @SerialName("community_id") val communityId: String? = null,
    @SerialName("date_time_label") val dateTimeLabel: String = "",
    val location: String = "",
    @SerialName("filled_seats") val filledSeats: Int = 0,
    @SerialName("total_seats") val totalSeats: Int = 20,
    @SerialName("waitlist_count") val waitlistCount: Int = 0,
    @SerialName("credit_cost") val creditCost: Int = 1,
    @SerialName("tone_index") val toneIndex: Int = 0,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class WorkshopAttendeeRow(
    @SerialName("workshop_id") val workshopId: String,
    @SerialName("user_id") val userId: String,
    val status: String = "JOINED", // JOINED, WAITLISTED, LEFT
    @SerialName("waitlisted_at") val waitlistedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class WorkshopAttendeeDetailRow(
    @SerialName("user_id") val userId: String,
    val username: String = "",
    @SerialName("first_name") val firstName: String = "",
    @SerialName("last_name") val lastName: String = "",
    val occupation: String = "",
    @SerialName("avatar_url") val avatarUrl: String = "",
    val status: String = "JOINED",
    @SerialName("waitlist_position") val waitlistPosition: Int? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class DeviceTokenRow(
    val id: String,
    @SerialName("user_id") val userId: String,
    val platform: String, // "android" or "ios"
    val token: String,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class ArticleRow(
    val id: String,
    val title: String,
    val excerpt: String,
    @SerialName("full_body") val fullBody: String,
    @SerialName("author_name") val authorName: String? = null,
    @SerialName("cover_key") val coverKey: String = "article_books",
    @SerialName("is_featured") val isFeatured: Boolean = false,
    @SerialName("is_published") val isPublished: Boolean = true
)

@Serializable
data class CourseProgressRow(
    @SerialName("user_id") val userId: String,
    @SerialName("course_id") val courseId: String,
    val enrolled: Boolean = true,
    @SerialName("completed_lessons") val completedLessons: List<Int> = emptyList()
)

@Serializable
data class CourseEnrollmentCountRow(
    @SerialName("course_id") val courseId: String,
    @SerialName("enrolled_count") val enrolledCount: Int = 0
)
