package com.skillcircle.backend

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject

val PROTECTED_PROFILE_COLUMNS: Set<String> = setOf(
    "is_premium",
    "selected_plan_id",
    "swaps_count",
    "likes_count",
    "rating",
    "created_at",
    "updated_at"
)

fun sanitizeProfileWritePayload(payload: JsonObject): JsonObject = buildJsonObject {
    payload.forEach { (key, value) ->
        if (key !in PROTECTED_PROFILE_COLUMNS) {
            put(key, value)
        }
    }
}

@Serializable
data class ProfileRow(
    val id: String,
    @SerialName("username") val username: String = "",
    @SerialName("first_name") val firstName: String = "",
    @SerialName("last_name") val lastName: String = "",
    val phone: String = "",
    val email: String = "",
    @SerialName("dob_day") val dobDay: Int = 6,
    @SerialName("dob_month") val dobMonth: Int = 4,
    @SerialName("dob_year") val dobYear: Int = 2003,
    val occupation: String = "",
    @SerialName("skill_owned") val skillOwned: String = "",
    @SerialName("experience_years") val experienceYears: Int = 0,
    val location: String = "",
    @SerialName("work_link") val workLink: String = "",
    val description: String = "",
    val achievements: String = "",
    @SerialName("avatar_url") val avatarUrl: String = "",
    @SerialName("secondary_avatar_url") val secondaryAvatarUrl: String = "",
    @SerialName("is_premium") val isPremium: Boolean = false,
    @SerialName("selected_plan_id") val selectedPlanId: String = "plan_3m",
    @SerialName("swaps_count") val swapsCount: Int = 0,
    @SerialName("likes_count") val likesCount: Int = 0,
    val rating: Float = 0f,
    val language: String = "English",
    @SerialName("preferred_swap_mode") val preferredSwapMode: String = "Both",
    @SerialName("free_days") val freeDays: List<Int> = emptyList(),
    @SerialName("contact_visibility") val contactVisibility: String = "accepted_swaps"
)

/**
 * Public, client-editable subset of `public.profiles`.
 * Backend-controlled fields (`is_premium`, `selected_plan_id`, `swaps_count`,
 * `likes_count`, `rating`) are intentionally excluded so clients never send them.
 */
@Serializable
data class ProfileUpdatePayload(
    val id: String,
    @SerialName("username") val username: String = "",
    @SerialName("first_name") val firstName: String = "",
    @SerialName("last_name") val lastName: String = "",
    val phone: String = "",
    val email: String = "",
    @SerialName("dob_day") val dobDay: Int = 6,
    @SerialName("dob_month") val dobMonth: Int = 4,
    @SerialName("dob_year") val dobYear: Int = 2003,
    val occupation: String = "",
    @SerialName("skill_owned") val skillOwned: String = "",
    @SerialName("experience_years") val experienceYears: Int = 0,
    val location: String = "",
    @SerialName("work_link") val workLink: String = "",
    val description: String = "",
    val achievements: String = "",
    @SerialName("avatar_url") val avatarUrl: String = "",
    @SerialName("secondary_avatar_url") val secondaryAvatarUrl: String = "",
    val language: String = "English",
    @SerialName("preferred_swap_mode") val preferredSwapMode: String = "Both",
    @SerialName("free_days") val freeDays: List<Int> = emptyList(),
    @SerialName("contact_visibility") val contactVisibility: String = "accepted_swaps"
) {
    companion object {
        fun fromProfileRow(row: ProfileRow): ProfileUpdatePayload = ProfileUpdatePayload(
            id = row.id,
            username = row.username,
            firstName = row.firstName,
            lastName = row.lastName,
            phone = row.phone,
            email = row.email,
            dobDay = row.dobDay,
            dobMonth = row.dobMonth,
            dobYear = row.dobYear,
            occupation = row.occupation,
            skillOwned = row.skillOwned,
            experienceYears = row.experienceYears,
            location = row.location,
            workLink = row.workLink,
            description = row.description,
            achievements = row.achievements,
            avatarUrl = row.avatarUrl,
            secondaryAvatarUrl = row.secondaryAvatarUrl,
            language = row.language,
            preferredSwapMode = row.preferredSwapMode,
            freeDays = row.freeDays,
            contactVisibility = row.contactVisibility
        )
    }
}

@Serializable
data class MemberDirectoryRow(
    val id: String,
    val username: String = "",
    @SerialName("first_name") val firstName: String = "",
    @SerialName("last_name") val lastName: String = "",
    val occupation: String = "",
    @SerialName("skill_owned") val skillOwned: String = "",
    @SerialName("experience_years") val experienceYears: Int = 0,
    val location: String = "",
    @SerialName("work_link") val workLink: String = "",
    val description: String = "",
    val achievements: String = "",
    @SerialName("avatar_url") val avatarUrl: String = "",
    @SerialName("swaps_count") val swapsCount: Int = 0,
    @SerialName("likes_count") val likesCount: Int = 0,
    val language: String = "",
    @SerialName("preferred_swap_mode") val preferredSwapMode: String = "",
    @SerialName("free_days") val freeDays: List<Int> = emptyList(),
    val rating: Float = 0f,
    @SerialName("reviews_count") val reviewsCount: Int = 0,
    @SerialName("teach_skills") val teachSkills: List<StructuredSkillEntry> = emptyList(),
    @SerialName("want_skills") val wantSkills: List<StructuredSkillEntry> = emptyList()
)

val PUBLIC_MENTOR_COLUMNS: List<String> = listOf(
    "id",
    "name",
    "role",
    "rating",
    "experience_years",
    "likes_label",
    "swaps_label",
    "reviews_count",
    "avatar_key",
    "linkedin_url",
    "description",
    "achievements",
    "category_tags"
)

val PRIVATE_MENTOR_CONTACT_COLUMNS: Set<String> = setOf("phone", "email")

/**
 * Public catalog mentor DTO backed by `public.mentors_public`.
 * Private contact details (`phone`, `email`) are intentionally excluded so
 * anonymous/public reads can never expose or deserialize them.
 */
@Serializable
data class MentorRow(
    val id: String,
    val name: String,
    val role: String,
    val rating: Float = 0f,
    @SerialName("experience_years") val experienceYears: Int = 0,
    @SerialName("likes_label") val likesLabel: String = "0",
    @SerialName("swaps_label") val swapsLabel: String = "0",
    @SerialName("reviews_count") val reviewsCount: Int = 0,
    @SerialName("avatar_key") val avatarKey: String = "avatar_robbie",
    @SerialName("linkedin_url") val linkedinUrl: String = "",
    val description: String = "",
    val achievements: List<String> = emptyList(),
    @SerialName("category_tags") val categoryTags: List<String> = emptyList(),
    val username: String = ""
)

/**
 * Private contact details returned exclusively by `get_mentor_contact(p_mentor_id)`
 * for authenticated users with an accepted swap or explicit consent.
 */
@Serializable
data class MentorContactRow(
    @SerialName("mentor_id") val mentorId: String,
    val phone: String = "",
    val email: String = ""
)

@Serializable
data class CourseRow(
    val id: String,
    val title: String,
    val instructor: String,
    @SerialName("students_label") val studentsLabel: String = "",
    @SerialName("duration_label") val durationLabel: String,
    @SerialName("thumbnail_key") val thumbnailKey: String = "course_ux_designer",
    val category: String,
    val summary: String,
    val lessons: List<String> = emptyList(),
    @SerialName("is_published") val isPublished: Boolean = true
)

@Serializable
data class CommunityRow(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    @SerialName("member_count_label") val memberCountLabel: String = "10+",
    @SerialName("badge_count_label") val badgeCountLabel: String? = null,
    @SerialName("created_by") val createdBy: String? = null
)

/**
 * Public-only catalog snapshot cached locally for offline viewing.
 * Excludes all private user data (profiles, contacts, memberships, swaps, messages, bookmarks).
 */
@Serializable
data class CachedPublicCatalog(
    val mentors: List<MentorRow> = emptyList(),
    val courses: List<CourseRow> = emptyList(),
    val communities: List<CommunityRow> = emptyList(),
    val articles: List<ArticleRow> = emptyList(),
    @SerialName("cached_at_epoch_ms") val cachedAtEpochMs: Long = 0L
)

@Serializable
data class CommunityMemberRow(
    @SerialName("community_id") val communityId: String,
    @SerialName("user_id") val userId: String,
    val status: String = "joined"
)

@Serializable
data class SwapRequestRow(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("sender_id") val senderId: String? = null,
    @SerialName("recipient_id") val recipientId: String? = null,
    @SerialName("mentor_id") val mentorId: String,
    @SerialName("sender_name") val senderName: String = "",
    @SerialName("recipient_name") val recipientName: String = "",
    @SerialName("teach_skill") val teachSkill: String = "",
    @SerialName("learn_skill") val learnSkill: String = "",
    @SerialName("proposed_time") val proposedTime: String = "",
    val mode: String = "",
    val message: String = "",
    @SerialName("proposed_start_at") val proposedStartAt: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("counter_proposed_time") val counterProposedTime: String? = null,
    @SerialName("counter_proposed_start_at") val counterProposedStartAt: String? = null,
    @SerialName("counter_message") val counterMessage: String = "",
    @SerialName("counter_proposed_by") val counterProposedBy: String? = null,
    @SerialName("is_sent_by_me") val isSentByMe: Boolean = true,
    val status: String = "PENDING",
    val note: String = "Skill swap request",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
) {
    val effectiveSenderId: String
        get() = senderId?.takeIf { it.isNotBlank() } ?: userId
}

@Serializable
data class ChatThreadRow(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("peer_id") val peerId: String? = null,
    @SerialName("mentor_id") val mentorId: String? = null,
    val title: String,
    @SerialName("creator_name") val creatorName: String = "",
    @SerialName("peer_name") val peerName: String = "",
    @SerialName("subtitle_preview") val subtitlePreview: String = "",
    @SerialName("time_label") val timeLabel: String = "",
    @SerialName("avatar_key") val avatarKey: String = "avatar_robbie",
    @SerialName("is_online") val isOnline: Boolean = true,
    @SerialName("has_unread") val hasUnread: Boolean = false,
    @SerialName("user_unread") val userUnread: Boolean = false,
    @SerialName("peer_unread") val peerUnread: Boolean = false,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class ChatMessageRow(
    val id: String,
    @SerialName("thread_id") val threadId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("sender_id") val senderId: String? = null,
    @SerialName("recipient_id") val recipientId: String? = null,
    @SerialName("sender_name") val senderName: String = "",
    @SerialName("sender_is_me") val senderIsMe: Boolean,
    val body: String,
    @SerialName("timestamp_label") val timestampLabel: String,
    @SerialName("is_welcome_banner") val isWelcomeBanner: Boolean = false,
    @SerialName("schedule_invite_state") val scheduleInviteState: String? = null,
    @SerialName("schedule_invite_accepted_by") val scheduleInviteAcceptedBy: String? = null,
    @SerialName("schedule_invite_accepted_at") val scheduleInviteAcceptedAt: String? = null,
    @SerialName("scheduled_class_id") val scheduledClassId: String? = null,
    @SerialName("schedule_month_name") val scheduleMonthName: String? = null,
    @SerialName("schedule_day_of_month") val scheduleDayOfMonth: Int? = null,
    @SerialName("schedule_year") val scheduleYear: Int? = null,
    @SerialName("schedule_timing_label") val scheduleTimingLabel: String? = null,
    @SerialName("schedule_total_days") val scheduleTotalDays: Int? = null,
    @SerialName("schedule_gap_days") val scheduleGapDays: Int? = null,
    @SerialName("schedule_note") val scheduleNote: String? = null,
    @SerialName("schedule_topic") val scheduleTopic: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class ScheduledClassRow(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("partner_id") val partnerId: String? = null,
    @SerialName("month_name") val monthName: String,
    @SerialName("day_of_month") val dayOfMonth: Int,
    val year: Int,
    @SerialName("timing_label") val timingLabel: String,
    @SerialName("total_days") val totalDays: Int = 30,
    @SerialName("gap_days") val gapDays: Int = 1,
    val note: String = "",
    @SerialName("partner_name") val partnerName: String,
    val topic: String,
    val status: String = "scheduled",
    @SerialName("completed_at") val completedAt: String? = null,
    @SerialName("source_invite_message_id") val sourceInviteMessageId: String? = null,
    @SerialName("class_date") val classDate: String? = null,
    @SerialName("reschedule_reason") val rescheduleReason: String = "",
    @SerialName("cancel_reason") val cancelReason: String = "",
    @SerialName("rescheduled_by") val rescheduledBy: String? = null,
    @SerialName("cancelled_by") val cancelledBy: String? = null,
    @SerialName("no_show_reason") val noShowReason: String = "",
    @SerialName("no_show_reported_by") val noShowReportedBy: String? = null
)

@Serializable
data class AcceptScheduleInviteRpcResult(
    val accepted: Boolean = false,
    @SerialName("already_accepted") val alreadyAccepted: Boolean = false,
    @SerialName("message_id") val messageId: String = "",
    @SerialName("thread_id") val threadId: String = "",
    @SerialName("schedule_invite_state") val scheduleInviteState: String = "",
    @SerialName("accepted_by") val acceptedBy: String? = null,
    @SerialName("accepted_at") val acceptedAt: String? = null,
    @SerialName("scheduled_class_id") val scheduledClassId: String? = null,
    @SerialName("scheduled_class") val scheduledClass: ScheduledClassRow? = null
)

@Serializable
data class BookmarkRow(
    @SerialName("user_id") val userId: String,
    @SerialName("item_type") val itemType: String,
    @SerialName("item_id") val itemId: String
)

@Serializable
data class HistoryLogRow(
    val id: String,
    @SerialName("user_id") val userId: String,
    val title: String,
    val subtitle: String,
    @SerialName("date_label") val dateLabel: String,
    @SerialName("status_label") val statusLabel: String
)

@Serializable
data class CreditLedgerRow(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("entry_type") val entryType: String,
    val amount: Int,
    @SerialName("idempotency_key") val idempotencyKey: String,
    @SerialName("reference_id") val referenceId: String = "",
    val title: String = "",
    val subtitle: String = "",
    @SerialName("date_label") val dateLabel: String = "",
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class WorkshopRegistrationRow(
    @SerialName("workshop_id") val workshopId: String,
    @SerialName("user_id") val userId: String,
    val status: String = "LEFT",
    @SerialName("join_count") val joinCount: Int = 1
)

@Serializable
data class ClassCompletionRow(
    @SerialName("class_id") val classId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("partner_user_id") val partnerUserId: String? = null,
    @SerialName("confirmed_at") val confirmedAt: String? = null
)

@Serializable
data class CancelClassRpcResult(
    val id: String = "",
    val status: String = "cancelled",
    val changed: Boolean = false,
    @SerialName("cancel_reason") val cancelReason: String = ""
)

@Serializable
data class NoShowClassRpcResult(
    val id: String = "",
    val status: String = "no_show",
    val changed: Boolean = false,
    @SerialName("no_show_reason") val noShowReason: String = ""
)

@Serializable
data class UserRoleRow(
    @SerialName("user_id") val userId: String,
    val role: String,
    @SerialName("granted_at") val grantedAt: String? = null
)

@Serializable
data class AdminRoleRpcResult(
    @SerialName("is_admin") val isAdmin: Boolean = false,
    val roles: List<String> = emptyList()
)

@Serializable
data class CreditRpcResult(
    val applied: Boolean = false,
    val duplicate: Boolean = false,
    @SerialName("amount_added") val amountAdded: Int = 0,
    @SerialName("awaiting_partner_confirmation") val awaitingPartnerConfirmation: Boolean = false,
    val earned: Int = 0,
    val spent: Int = 0,
    val balance: Int = 0,
    @SerialName("week_start") val weekStart: String? = null,
    @SerialName("next_refill_at") val nextRefillAt: String? = null,
    @SerialName("class_status") val classStatus: String? = null,
    @SerialName("confirmation_timeout_at") val confirmationTimeoutAt: String? = null,
    @SerialName("filled_seats") val filledSeats: Int? = null,
    @SerialName("total_seats") val totalSeats: Int? = null,
    val waitlisted: Boolean? = null,
    @SerialName("waitlist_count") val waitlistCount: Int? = null,
    @SerialName("waitlisted_notified") val waitlistedNotified: Int? = null
)

@Serializable
data class WorkshopWaitlistRpcResult(
    val applied: Boolean = false,
    val duplicate: Boolean = false,
    val waitlisted: Boolean = false,
    @SerialName("filled_seats") val filledSeats: Int? = null,
    @SerialName("total_seats") val totalSeats: Int? = null,
    @SerialName("waitlist_count") val waitlistCount: Int? = null,
    @SerialName("waitlist_position") val waitlistPosition: Int? = null
)
