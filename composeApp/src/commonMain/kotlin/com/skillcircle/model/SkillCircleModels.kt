package com.skillcircle.model

import androidx.compose.ui.graphics.ImageBitmap
import org.jetbrains.compose.resources.DrawableResource

enum class BottomTab {
    HOME,
    EXPLORE,
    SWAP,
    MESSAGES,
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
    DECLINED("Declined"),
    COUNTER_PROPOSED("Counter proposed"),
    EXPIRED("Expired")
}

sealed interface AppRoute {
    data object Splash : AppRoute
    data object Onboarding : AppRoute
    data object Login : AppRoute
    data object CreateAccount : AppRoute
    data class PersonalDob(val fromAccount: Boolean = false) : AppRoute
    data class PersonalCore(val fromAccount: Boolean = false) : AppRoute
    data class PersonalAvailability(val fromAccount: Boolean = false) : AppRoute
    data class PersonalBio(val fromAccount: Boolean = false) : AppRoute
    data class UploadPictures(val fromAccount: Boolean = false) : AppRoute
    data object Home : AppRoute
    data class Search(val initialQuery: String = "", val showResultsImmediately: Boolean = false) : AppRoute
    data class MentorProfile(val mentorId: String, val searchContext: String = "Musician") : AppRoute
    data class RequestSwap(val mentorId: String) : AppRoute
    data class Community(val initialCategory: String = "") : AppRoute
    data class CommunityDetail(val communityId: String) : AppRoute
    data class Swap(val initialTab: SwapTab = SwapTab.RECEIVED) : AppRoute
    data object Messages : AppRoute
    data class ChatThread(val threadId: String) : AppRoute
    data object Account : AppRoute
    data class ScheduleClass(val preselectedThreadId: String? = null) : AppRoute
    data object ScheduleRecipients : AppRoute
    data object TimeTable : AppRoute
    data object Wallet : AppRoute
    data object Notifications : AppRoute
    data object Admin : AppRoute
    data object History : AppRoute
    data object Portfolio : AppRoute
    data object PersonaliseCoaching : AppRoute
    data object Bookmarks : AppRoute
    data object Settings : AppRoute
}

fun resolveBottomTabRoute(tab: BottomTab): AppRoute = when (tab) {
    BottomTab.HOME -> AppRoute.Home
    BottomTab.EXPLORE -> AppRoute.Search()
    BottomTab.SWAP -> AppRoute.Swap(SwapTab.RECEIVED)
    BottomTab.MESSAGES -> AppRoute.Messages
    BottomTab.ACCOUNT -> AppRoute.Account
}

/**
 * Resolves the navigation back stack for a bottom tab selection.
 * Selecting Home always resets the stack to [AppRoute.Home] regardless of the current route
 * or stack depth. Returns null when the stack is already at the exact target state.
 */
fun resolveBottomTabBackStack(tab: BottomTab, currentBackStack: List<AppRoute>): List<AppRoute>? {
    val target = resolveBottomTabRoute(tab)
    val desired = if (target == AppRoute.Home) {
        listOf(AppRoute.Home)
    } else {
        listOf(AppRoute.Home, target)
    }
    return if (currentBackStack == desired) null else desired
}

/**
 * Exact mentor lookup by ID across loaded mentors and directory users.
 * Never falls back to another mentor when [mentorId] is blank or missing.
 */
fun resolveMentorById(
    mentors: List<Mentor>,
    directoryUsers: List<Mentor>,
    mentorId: String
): Mentor? {
    val cleaned = mentorId.trim()
    if (cleaned.isEmpty()) return null
    return mentors.find { it.id == cleaned } ?: directoryUsers.find { it.id == cleaned }
}

/**
 * Exact swap-entry lookup by partner ID.
 * Never matches blank IDs or substitutes another swap partner.
 */
fun findSwapEntryByPartnerId(
    swaps: List<SwapEntry>,
    partnerId: String
): SwapEntry? {
    val cleaned = partnerId.trim()
    if (cleaned.isEmpty()) return null
    return swaps.firstOrNull { it.mentorId == cleaned }
}

/**
 * Exact chat-thread lookup by ID.
 * Never falls back to the first thread when [threadId] is blank, missing, or unknown.
 */
fun resolveThreadById(
    threads: List<ChatThread>,
    threadId: String
): ChatThread? {
    val cleaned = threadId.trim()
    if (cleaned.isEmpty()) return null
    return threads.find { it.id == cleaned }
}

sealed interface SessionVerificationResult {
    data class Active(val userId: String) : SessionVerificationResult
    data object NoSession : SessionVerificationResult
    data object ExpiredOrRevoked : SessionVerificationResult
    data object RefreshFailed : SessionVerificationResult
}

data class SessionRestoreDecision(
    val isAuthenticated: Boolean,
    val userId: String?,
    val shouldClearCache: Boolean,
    val destinationRoute: AppRoute,
    val showExpiredNotice: Boolean
)

/**
 * Resolves startup/resume auth routing strictly from a fresh auth verification result.
 * Saved `logged_in` flags or cached user IDs never bypass verification or allow entering Home.
 */
fun resolveSessionRestoreDecision(
    result: SessionVerificationResult,
    hadPriorPersistedState: Boolean
): SessionRestoreDecision = when (result) {
    is SessionVerificationResult.Active -> {
        val verifiedUid = result.userId.trim()
        if (verifiedUid.isNotEmpty()) {
            SessionRestoreDecision(
                isAuthenticated = true,
                userId = verifiedUid,
                shouldClearCache = false,
                destinationRoute = AppRoute.Home,
                showExpiredNotice = false
            )
        } else {
            SessionRestoreDecision(
                isAuthenticated = false,
                userId = null,
                shouldClearCache = true,
                destinationRoute = if (hadPriorPersistedState) AppRoute.Login else AppRoute.Onboarding,
                showExpiredNotice = hadPriorPersistedState
            )
        }
    }

    SessionVerificationResult.NoSession -> SessionRestoreDecision(
        isAuthenticated = false,
        userId = null,
        shouldClearCache = true,
        destinationRoute = if (hadPriorPersistedState) AppRoute.Login else AppRoute.Onboarding,
        showExpiredNotice = hadPriorPersistedState
    )

    SessionVerificationResult.ExpiredOrRevoked,
    SessionVerificationResult.RefreshFailed -> SessionRestoreDecision(
        isAuthenticated = false,
        userId = null,
        shouldClearCache = true,
        destinationRoute = AppRoute.Login,
        showExpiredNotice = true
    )
}

fun isAuthRejectionStatusCode(statusCode: Int): Boolean =
    statusCode == 401

fun isAuthRejectionMessage(message: String?): Boolean {
    if (message.isNullOrBlank()) return false
    return message.contains("JWT expired", ignoreCase = true) ||
        message.contains("invalid JWT", ignoreCase = true) ||
        message.contains("invalid_jwt", ignoreCase = true) ||
        message.contains("PGRST301", ignoreCase = true) ||
        message.contains("invalid_grant", ignoreCase = true) ||
        message.contains("refresh_token_not_found", ignoreCase = true) ||
        message.contains("Invalid Refresh Token", ignoreCase = true) ||
        message.contains("session_not_found", ignoreCase = true) ||
        message.contains("User from sub claim in JWT does not exist", ignoreCase = true)
}

/**
 * Resolves the splash destination strictly after fresh session verification has completed.
 * Returns null while verification is still pending so tapping Splash cannot bypass auth.
 */
fun resolvePostSplashRoute(
    isSessionRestorePending: Boolean,
    isLoggedIn: Boolean,
    currentUserId: String?,
    unauthenticatedRoute: AppRoute = AppRoute.Onboarding
): AppRoute? {
    if (isSessionRestorePending) return null
    return if (isLoggedIn && !currentUserId.isNullOrBlank()) AppRoute.Home else unauthenticatedRoute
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
    val categoryTags: List<String>,
    val username: String = "",
    val language: String = "",
    val preferredMode: String = "",
    val freeDays: List<Int> = emptyList(),
    val teachSkills: List<String> = emptyList(),
    val wantSkills: List<String> = emptyList(),
    val teachSkillLevels: Map<String, String> = emptyMap(),
    val wantSkillLevels: Map<String, String> = emptyMap(),
    val teachSkillCategories: Set<String> = emptySet(),
    val teachSkillIds: Set<String> = emptySet(),
    val wantSkillIds: Set<String> = emptySet(),
    val structuredTeachSkills: List<StructuredSkillMatchInput> = emptyList(),
    val structuredWantSkills: List<StructuredSkillMatchInput> = emptyList()
) {
    val effectiveUsername: String
        get() = normalizeUsername(username)
}

data class Course(
    val id: String,
    val title: String,
    val instructor: String,
    val studentsLabel: String,
    val durationLabel: String,
    val thumbnail: DrawableResource,
    val category: String,
    val summary: String,
    val lessons: List<String>,
    val isPublished: Boolean = true,
    val enrolledCount: Int = 0,
    val thumbnailKey: String = "course_ux_designer"
)

data class ExploreArticle(
    val id: String,
    val title: String,
    val excerpt: String,
    val fullBody: String,
    val authorName: String?,
    val authorAvatar: DrawableResource?,
    val coverImage: DrawableResource,
    val isFeatured: Boolean,
    val coverKey: String = "article_books",
    val isPublished: Boolean = true
)

data class CommunityGroup(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val memberCountLabel: String,
    val badgeCountLabel: String?,
    val memberAvatars: List<DrawableResource>,
    val joined: Boolean = false,
    val createdBy: String? = null
)

data class SwapEntry(
    val id: String,
    val mentorId: String,
    val isSentByMe: Boolean,
    val status: SwapStatus,
    val note: String = "Skill swap request",
    val senderId: String? = null,
    val recipientId: String? = null,
    val senderName: String = "",
    val recipientName: String = "",
    val teachSkill: String = "",
    val learnSkill: String = "",
    val proposedTime: String = "",
    val mode: String = "",
    val message: String = "",
    val proposedStartAt: String? = null,
    val expiresAt: String? = null,
    val counterProposedTime: String? = null,
    val counterProposedStartAt: String? = null,
    val counterMessage: String = "",
    val counterProposedBy: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null
) {
    fun partnerDisplayName(resolvedMentorName: String? = null): String {
        if (!resolvedMentorName.isNullOrBlank()) return resolvedMentorName
        return if (isSentByMe) {
            recipientName.ifBlank { senderName.ifBlank { "SkillCircle Member" } }
        } else {
            senderName.ifBlank { recipientName.ifBlank { "SkillCircle Member" } }
        }
    }
}

data class ScheduleProposal(
    val monthName: String,
    val dayOfMonth: Int,
    val year: Int,
    val timingLabel: String,
    val totalDays: Int = 1,
    val gapDays: Int = 0,
    val note: String = "",
    val topic: String = "SkillCircle 1-on-1 Session"
)

data class ChatMessage(
    val id: String,
    val senderIsMe: Boolean,
    val text: String,
    val timestamp: String,
    val isWelcomeBanner: Boolean = false,
    val isTypingIndicator: Boolean = false,
    val scheduleInviteState: ScheduleInviteState? = null,
    val scheduleInviteAcceptedBy: String? = null,
    val scheduleInviteAcceptedAt: String? = null,
    val scheduledClassId: String? = null,
    val scheduleProposal: ScheduleProposal? = null,
    val senderId: String? = null,
    val recipientId: String? = null,
    val senderName: String = "",
    val createdAt: String? = null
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
    val messages: List<ChatMessage>,
    val creatorId: String? = null,
    val peerId: String? = null,
    val creatorName: String = "",
    val peerName: String = "",
    val updatedAt: String? = null
)

enum class ScheduledClassStatus(val wireValue: String, val label: String) {
    SCHEDULED("scheduled", "Scheduled"),
    RESCHEDULED("rescheduled", "Rescheduled"),
    COMPLETED("completed", "Completed"),
    CANCELLED("cancelled", "Cancelled"),
    NO_SHOW("no_show", "No-show");

    companion object {
        fun fromWire(raw: String?): ScheduledClassStatus =
            when (raw?.trim()?.lowercase()) {
                "rescheduled" -> RESCHEDULED
                "completed" -> COMPLETED
                "cancelled", "canceled" -> CANCELLED
                "no_show", "no-show", "noshow" -> NO_SHOW
                else -> SCHEDULED
            }
    }
}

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
    val topic: String,
    val userId: String? = null,
    val partnerId: String? = null,
    val sourceInviteMessageId: String? = null,
    val status: ScheduledClassStatus = ScheduledClassStatus.SCHEDULED,
    val completedAt: String? = null,
    val classDate: String? = null,
    val rescheduleReason: String = "",
    val cancelReason: String = "",
    val noShowReason: String = "",
    val rescheduledBy: String? = null,
    val cancelledBy: String? = null,
    val noShowReportedBy: String? = null,
    val userConfirmedCompletion: Boolean = false,
    val partnerConfirmedCompletion: Boolean = false,
    val firstConfirmedAt: String? = null
)

data class HistoryItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val dateLabel: String,
    val statusLabel: String
)

data class UserProfile(
    val firstName: String = "",
    val lastName: String = "",
    val username: String = "",
    val phone: String = "",
    val email: String = "",
    val password: String = "",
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

    val initials: String
        get() {
            val parts = listOf(firstName.trim(), lastName.trim()).filter { it.isNotEmpty() }
            return when {
                parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
                parts.size == 1 && parts[0].length >= 2 -> parts[0].take(2).uppercase()
                parts.size == 1 -> parts[0].first().uppercaseChar().toString()
                else -> "SC"
            }
        }
}

// UI-only models supporting Liquid Glass screens (time credits, no money)
data class TeachSkillEntry(
    val name: String,
    val level: String = "Intermediate",
    val skillId: String = "",
    val category: String = ""
)

data class SkillCatalogOption(
    val id: String,
    val name: String,
    val category: String,
    val isCustom: Boolean = false
)

data class StructuredSkillMatchInput(
    val skillId: String = "",
    val name: String,
    val category: String = "",
    val level: String = ""
)

data class UiNotification(
    val id: String,
    val title: String,
    val subtitle: String,
    val timeLabel: String,
    val isToday: Boolean,
    val unread: Boolean,
    val kind: String, // "swap", "accept", "clock", "star", "community", "workshop", "wallet", "message"
    val threadId: String? = null,
    val swapTab: SwapTab? = null,
    val relatedId: String? = null,
    val createdAt: String? = null
)

data class WorkshopItem(
    val id: String,
    val title: String,
    val host: String,
    val dateTime: String,
    val location: String,
    val filledSeats: Int,
    val totalSeats: Int,
    val toneIndex: Int = 0,
    val joined: Boolean = false,
    val waitlisted: Boolean = false,
    val waitlistCount: Int = 0,
    val creditCost: Int = 1,
    val hostId: String? = null,
    val communityId: String? = null
)

data class WorkshopAttendeeItem(
    val userId: String,
    val name: String,
    val username: String = "",
    val occupation: String = "",
    val avatarUrl: String = "",
    val status: String = "JOINED", // "JOINED" or "WAITLISTED"
    val waitlistPosition: Int? = null,
    val updatedAt: String = ""
)

const val ROLE_USER = "user"
const val ROLE_ADMIN = "admin"

/**
 * Normalizes and filters role strings returned from the service-role managed `public.user_roles`
 * table, accepting only exact canonical role names.
 */
fun normalizeTrustedRoles(rawRoles: Collection<String>): Set<String> =
    rawRoles
        .map { it.trim().lowercase() }
        .filter { it == ROLE_USER || it == ROLE_ADMIN }
        .toSet()

/**
 * Extracts validated role assignments belonging strictly to [currentUserId].
 */
fun extractRolesForUser(
    currentUserId: String?,
    roleAssignments: List<Pair<String, String>>
): Set<String> {
    if (currentUserId.isNullOrBlank()) return emptySet()
    return normalizeTrustedRoles(
        roleAssignments
            .filter { (uid, _) -> uid == currentUserId }
            .map { (_, role) -> role }
    )
}

/**
 * Determines whether the authenticated user has admin privileges strictly from trusted
 * backend-controlled role sources (`public.user_roles`, server RPC, or JWT `app_metadata`).
 * User-editable profile fields (such as `occupation`), `user_metadata`, and email text
 * are never accepted.
 */
fun resolveHasAdminRole(
    currentUserId: String?,
    backendRoles: Set<String> = emptySet(),
    rpcIsAdmin: Boolean = false,
    appMetadataRole: String? = null,
    appMetadataRoles: Collection<String> = emptyList()
): Boolean {
    if (currentUserId.isNullOrBlank()) return false
    if (rpcIsAdmin) return true
    if (backendRoles.any { it.trim().equals(ROLE_ADMIN, ignoreCase = true) }) return true
    if (appMetadataRole?.trim()?.equals(ROLE_ADMIN, ignoreCase = true) == true) return true
    return appMetadataRoles.any { it.trim().equals(ROLE_ADMIN, ignoreCase = true) }
}

data class AdminReportItem(
    val id: String,
    val initials: String,
    val name: String,
    val reason: String,
    val resolved: Boolean = false,
    val details: String = "",
    val status: String = if (resolved) REPORT_STATUS_REVIEWED else REPORT_STATUS_OPEN,
    val resolutionNote: String = "",
    val reportedUserId: String? = null,
    val reporterId: String = "",
    val resolvedBy: String? = null,
    val resolvedAt: String? = null,
    val createdAt: String = ""
)

data class BlockedUserItem(
    val userId: String,
    val name: String,
    val username: String = "",
    val createdAt: String = ""
)

fun normalizeUsername(raw: String): String =
    raw.trim().removePrefix("@").lowercase()

fun sanitizePublicCopy(raw: String): String =
    raw.replace("Kotlin Multiplatform & Swift", "Mobile Software")
        .replace("Kotlin Multiplatform", "Modern Mobile")
        .replace("Compose Multiplatform", "Modern Mobile Frameworks")
        .replace("Jetpack Compose", "Modern UI Systems")
        .replace("Compose UI", "Modern UI")
        .replace("Kotlin & Compose", "Modern Mobile UI")
        .replace("Kotlin Mobile Development", "Mobile Development")
        .replace("Android & iOS KMP apps", "mobile apps")
        .replace("Android, iOS, and Web", "mobile and web")
        .replace("iPhone, Android & Web", "mobile & web")
        .replace("Supabase", "SkillCircle Cloud")
        .trim()

fun isValidUsername(raw: String): Boolean {
    val clean = normalizeUsername(raw)
    if (clean.length !in 3..24) return false
    return clean.all { it in 'a'..'z' || it in '0'..'9' || it == '_' || it == '.' }
}

fun isExactUsernameQuery(rawQuery: String, username: String): Boolean {
    val cleanQuery = normalizeUsername(rawQuery)
    val cleanUsername = normalizeUsername(username)
    return cleanQuery.isNotEmpty() && cleanUsername.isNotEmpty() && cleanQuery == cleanUsername
}

fun shouldDisplayMemberInExplore(
    memberId: String,
    memberUsername: String,
    rawQuery: String,
    currentUserId: String?
): Boolean {
    val isCurrentUser = !currentUserId.isNullOrBlank() && memberId == currentUserId
    if (!isCurrentUser) return true
    return isExactUsernameQuery(rawQuery, memberUsername)
}

fun isUuid(raw: String): Boolean {
    val clean = raw.trim()
    if (clean.length != 36) return false
    for (i in clean.indices) {
        val c = clean[i]
        when (i) {
            8, 13, 18, 23 -> if (c != '-') return false
            else -> if (c !in '0'..'9' && c !in 'a'..'f' && c !in 'A'..'F') return false
        }
    }
    return true
}

fun canonicalDirectThreadId(userA: String, userB: String): String {
    val sorted = listOf(userA.trim().lowercase(), userB.trim().lowercase()).sorted()
    return "dm_${sorted[0]}_${sorted[1]}"
}

fun resolveThreadPartnerId(
    currentUserId: String,
    threadUserId: String,
    threadPeerId: String?,
    threadMentorId: String?
): String? = when {
    threadPeerId != null && threadPeerId == currentUserId -> threadUserId
    threadPeerId != null && threadUserId == currentUserId -> threadPeerId
    else -> threadMentorId
}

fun resolveThreadDisplayTitle(
    currentUserId: String,
    threadUserId: String,
    threadPeerId: String?,
    creatorName: String,
    peerName: String,
    fallbackTitle: String,
    resolvedPartnerName: String? = null
): String {
    if (!resolvedPartnerName.isNullOrBlank()) return resolvedPartnerName
    return when {
        threadPeerId != null && threadPeerId == currentUserId ->
            creatorName.ifBlank { fallbackTitle }
        threadPeerId != null && threadUserId == currentUserId ->
            peerName.ifBlank { fallbackTitle }
        else -> fallbackTitle.ifBlank { peerName }
    }
}

fun resolveThreadUnreadForUser(
    currentUserId: String,
    threadUserId: String,
    threadPeerId: String?,
    hasUnread: Boolean,
    userUnread: Boolean,
    peerUnread: Boolean
): Boolean = when {
    threadPeerId == null -> hasUnread
    currentUserId == threadUserId -> userUnread
    currentUserId == threadPeerId -> peerUnread
    else -> hasUnread
}

fun resolveMessageSenderIsMe(
    currentUserId: String,
    messageSenderId: String?,
    messageUserId: String,
    legacySenderIsMe: Boolean,
    isWelcomeBanner: Boolean
): Boolean {
    if (isWelcomeBanner) return false
    if (!messageSenderId.isNullOrBlank()) return messageSenderId == currentUserId
    return if (messageUserId == currentUserId) legacySenderIsMe else false
}

fun isChatThreadParticipant(
    currentUserId: String,
    threadUserId: String,
    threadPeerId: String?
): Boolean {
    if (currentUserId.isBlank()) return false
    return currentUserId == threadUserId || (!threadPeerId.isNullOrBlank() && currentUserId == threadPeerId)
}

fun canSendChatMessage(
    currentUserId: String,
    threadUserId: String,
    threadPeerId: String?,
    messageSenderId: String
): Boolean =
    currentUserId.isNotBlank() &&
        messageSenderId == currentUserId &&
        isChatThreadParticipant(currentUserId, threadUserId, threadPeerId)

fun resolveChatRecipientId(
    senderId: String,
    threadUserId: String,
    threadPeerId: String?,
    fallbackMentorId: String? = null
): String? {
    if (!threadPeerId.isNullOrBlank() && threadPeerId != threadUserId) {
        return when (senderId) {
            threadUserId -> threadPeerId
            threadPeerId -> threadUserId
            else -> null
        }
    }
    return fallbackMentorId?.takeIf { isUuid(it) && it != senderId }
}

enum class ScheduleInviteAcceptGuard {
    ALLOW,
    NOT_AN_INVITE,
    IN_FLIGHT,
    ALREADY_ACCEPTED,
    SELF_ACCEPT,
    NOT_RECIPIENT
}

fun isScheduleInviteSender(
    currentUserId: String,
    message: ChatMessage
): Boolean {
    val sender = message.senderId?.trim()?.takeIf { it.isNotEmpty() }
    return if (sender != null) {
        sender.equals(currentUserId.trim(), ignoreCase = true)
    } else {
        message.senderIsMe
    }
}

fun evaluateScheduleInviteAcceptGuard(
    currentUserId: String,
    message: ChatMessage,
    threadCreatorId: String,
    threadPeerId: String?,
    inFlightMessageIds: Set<String> = emptySet()
): ScheduleInviteAcceptGuard {
    val uid = currentUserId.trim()
    if (message.scheduleInviteState == null) return ScheduleInviteAcceptGuard.NOT_AN_INVITE
    if (message.id in inFlightMessageIds) return ScheduleInviteAcceptGuard.IN_FLIGHT
    if (message.scheduleInviteState == ScheduleInviteState.ACCEPTED ||
        !message.scheduleInviteAcceptedBy.isNullOrBlank() ||
        !message.scheduleInviteAcceptedAt.isNullOrBlank()
    ) {
        return ScheduleInviteAcceptGuard.ALREADY_ACCEPTED
    }
    if (uid.isEmpty() || !isChatThreadParticipant(uid, threadCreatorId, threadPeerId)) {
        return ScheduleInviteAcceptGuard.NOT_RECIPIENT
    }
    if (isScheduleInviteSender(uid, message)) {
        return ScheduleInviteAcceptGuard.SELF_ACCEPT
    }
    val senderId = message.senderId?.trim()?.takeIf { it.isNotEmpty() }
    val explicitRecipient = message.recipientId?.trim()?.takeIf { it.isNotEmpty() }
    val resolvedRecipient = explicitRecipient ?: senderId?.let {
        resolveChatRecipientId(
            senderId = it,
            threadUserId = threadCreatorId,
            threadPeerId = threadPeerId
        )
    }
    if (resolvedRecipient.isNullOrBlank() || !resolvedRecipient.equals(uid, ignoreCase = true)) {
        return ScheduleInviteAcceptGuard.NOT_RECIPIENT
    }
    if (senderId != null && !threadPeerId.isNullOrBlank()) {
        val threadExpectedRecipient = resolveChatRecipientId(
            senderId = senderId,
            threadUserId = threadCreatorId,
            threadPeerId = threadPeerId
        )
        if (threadExpectedRecipient.isNullOrBlank() || !threadExpectedRecipient.equals(uid, ignoreCase = true)) {
            return ScheduleInviteAcceptGuard.NOT_RECIPIENT
        }
    }
    return ScheduleInviteAcceptGuard.ALLOW
}

fun canAcceptScheduleInvite(
    currentUserId: String,
    message: ChatMessage,
    threadCreatorId: String,
    threadPeerId: String?,
    inFlightMessageIds: Set<String> = emptySet()
): Boolean =
    evaluateScheduleInviteAcceptGuard(
        currentUserId = currentUserId,
        message = message,
        threadCreatorId = threadCreatorId,
        threadPeerId = threadPeerId,
        inFlightMessageIds = inFlightMessageIds
    ) == ScheduleInviteAcceptGuard.ALLOW

fun scheduleInviteAcceptGuardMessage(guard: ScheduleInviteAcceptGuard): String? = when (guard) {
    ScheduleInviteAcceptGuard.ALLOW -> null
    ScheduleInviteAcceptGuard.NOT_AN_INVITE -> "This message is not a schedule invite"
    ScheduleInviteAcceptGuard.IN_FLIGHT -> "Accepting schedule invite..."
    ScheduleInviteAcceptGuard.ALREADY_ACCEPTED -> "This schedule invite has already been accepted"
    ScheduleInviteAcceptGuard.SELF_ACCEPT -> "You cannot accept your own schedule invite. Wait for your partner to confirm."
    ScheduleInviteAcceptGuard.NOT_RECIPIENT -> "Only the invite recipient can accept this schedule invite"
}

fun formatScheduleProposalSummary(proposal: ScheduleProposal?): String? {
    if (proposal == null) return null
    val date = "${proposal.dayOfMonth} ${proposal.monthName} ${proposal.year}".trim()
    return listOf(date, proposal.timingLabel.trim())
        .filter { it.isNotEmpty() }
        .joinToString(" · ")
        .ifBlank { null }
}

fun resolveScheduleInviteAcceptanceLabel(
    currentUserId: String,
    message: ChatMessage,
    partnerName: String
): String {
    val actorId = message.scheduleInviteAcceptedBy?.trim().orEmpty()
    val actorLabel = when {
        actorId.isNotEmpty() && actorId.equals(currentUserId.trim(), ignoreCase = true) -> "Accepted by you"
        actorId.isNotEmpty() -> "Accepted by ${partnerName.ifBlank { "partner" }}"
        else -> "Accepted"
    }
    val timeLabel = message.scheduleInviteAcceptedAt
        ?.substringAfter('T', "")
        ?.take(5)
        ?.takeIf { it.length == 5 }
        ?: message.timestamp.takeIf { it.isNotBlank() }
    return if (timeLabel != null) "$actorLabel · $timeLabel" else actorLabel
}

fun resolveScheduledClassPartnerName(
    currentUserId: String?,
    classUserId: String?,
    classPartnerId: String?,
    storedPartnerName: String,
    resolvedOtherUserName: String? = null,
    fallbackThreadTitle: String? = null
): String {
    if (!resolvedOtherUserName.isNullOrBlank()) return resolvedOtherUserName
    val uid = currentUserId?.trim().orEmpty()
    if (uid.isNotEmpty() &&
        !classUserId.isNullOrBlank() &&
        !classPartnerId.isNullOrBlank() &&
        classPartnerId.equals(uid, ignoreCase = true) &&
        !classUserId.equals(uid, ignoreCase = true)
    ) {
        return fallbackThreadTitle?.takeIf { it.isNotBlank() } ?: "SkillCircle Partner"
    }
    return storedPartnerName.ifBlank { fallbackThreadTitle.orEmpty().ifBlank { "SkillCircle Partner" } }
}

fun resolveSwapIsSentByMe(
    currentUserId: String,
    swapUserId: String,
    swapRecipientId: String?,
    legacyIsSentByMe: Boolean
): Boolean = when {
    !swapRecipientId.isNullOrBlank() -> swapUserId == currentUserId
    swapUserId == currentUserId -> legacyIsSentByMe
    else -> false
}

fun resolveSwapPartnerId(
    currentUserId: String,
    swapUserId: String,
    swapRecipientId: String?,
    swapMentorId: String
): String = when {
    !swapRecipientId.isNullOrBlank() && swapRecipientId == currentUserId -> swapUserId
    !swapRecipientId.isNullOrBlank() && swapUserId == currentUserId -> swapRecipientId
    else -> swapMentorId
}

fun resolveSwapPartnerName(
    currentUserId: String,
    swapUserId: String,
    swapRecipientId: String?,
    senderName: String,
    recipientName: String,
    resolvedMentorName: String? = null
): String {
    if (!resolvedMentorName.isNullOrBlank()) return resolvedMentorName
    return when {
        !swapRecipientId.isNullOrBlank() && swapRecipientId == currentUserId ->
            senderName.ifBlank { recipientName.ifBlank { "SkillCircle Member" } }
        !swapRecipientId.isNullOrBlank() && swapUserId == currentUserId ->
            recipientName.ifBlank { senderName.ifBlank { "SkillCircle Member" } }
        else -> recipientName.ifBlank { senderName.ifBlank { "SkillCircle Member" } }
    }
}

fun shouldNotifyIncomingSwap(
    currentUserId: String,
    swapUserId: String,
    swapRecipientId: String?,
    status: SwapStatus,
    isBrandNew: Boolean
): Boolean {
    if (!isBrandNew) return false
    val isRecipient = !swapRecipientId.isNullOrBlank() &&
        swapRecipientId == currentUserId &&
        swapUserId != currentUserId
    return isRecipient && (status == SwapStatus.PENDING || status == SwapStatus.SEEN)
}

fun shouldNotifySwapStatusUpdate(
    currentUserId: String,
    swapUserId: String,
    swapRecipientId: String?,
    previousStatus: SwapStatus?,
    newStatus: SwapStatus
): Boolean {
    if (previousStatus == null || previousStatus == newStatus) return false
    val isSender = swapUserId == currentUserId &&
        !swapRecipientId.isNullOrBlank() &&
        swapRecipientId != currentUserId
    val isRecipient = !swapRecipientId.isNullOrBlank() &&
        swapRecipientId == currentUserId &&
        swapUserId != currentUserId
    return when (newStatus) {
        SwapStatus.ACCEPTED, SwapStatus.DECLINED ->
            isSender || (isRecipient && previousStatus == SwapStatus.COUNTER_PROPOSED)
        SwapStatus.COUNTER_PROPOSED ->
            isSender || isRecipient
        SwapStatus.EXPIRED ->
            isSender || isRecipient
        else -> false
    }
}

fun formatSwapNote(
    teachSkill: String,
    learnSkill: String,
    proposedTime: String,
    mode: String,
    message: String = ""
): String {
    val pairPart = listOf(teachSkill.trim(), learnSkill.trim())
        .filter { it.isNotEmpty() }
        .joinToString(" ↔ ")
    val head = listOf(pairPart, proposedTime.trim(), mode.trim())
        .filter { it.isNotEmpty() }
        .joinToString(" • ")
        .ifBlank { "Skill swap request" }
    val cleanMsg = message.trim()
    return if (cleanMsg.isNotEmpty()) "$head | $cleanMsg" else head
}

const val DEFAULT_SWAP_EXPIRY_MILLIS = 72L * 60L * 60L * 1000L

fun isSwapExpired(
    status: SwapStatus,
    expiresAt: String?,
    nowEpochMillis: Long
): Boolean {
    if (status !in setOf(SwapStatus.PENDING, SwapStatus.SEEN, SwapStatus.COUNTER_PROPOSED)) {
        return false
    }
    val expMs = parseIsoInstantToEpochMillis(expiresAt) ?: return false
    return expMs <= nowEpochMillis
}

fun resolveEffectiveSwapStatus(
    status: SwapStatus,
    expiresAt: String?,
    nowEpochMillis: Long
): SwapStatus =
    if (isSwapExpired(status, expiresAt, nowEpochMillis)) SwapStatus.EXPIRED else status

fun formatSwapExpiryLabel(
    status: SwapStatus,
    expiresAt: String?,
    nowEpochMillis: Long
): String? {
    if (status !in setOf(SwapStatus.PENDING, SwapStatus.SEEN, SwapStatus.COUNTER_PROPOSED)) {
        return null
    }
    val expMs = parseIsoInstantToEpochMillis(expiresAt) ?: return null
    val remainingMs = expMs - nowEpochMillis
    if (remainingMs <= 0L) return "Expired"
    val totalMinutes = remainingMs / 60_000L
    val days = totalMinutes / (24L * 60L)
    val hours = (totalMinutes % (24L * 60L)) / 60L
    val minutes = totalMinutes % 60L
    return when {
        days > 0L -> "Expires in ${days}d ${hours}h"
        hours > 0L -> "Expires in ${hours}h ${minutes}m"
        else -> "Expires in ${maxOf(1L, minutes)}m"
    }
}

fun extractSwapMessage(entry: SwapEntry): String {
    if (entry.message.isNotBlank()) return entry.message.trim()
    val pipeIdx = entry.note.indexOf('|')
    if (pipeIdx >= 0) return entry.note.substring(pipeIdx + 1).trim()
    val trimmed = entry.note.trim()
    return if (
        trimmed.isNotEmpty() &&
        !trimmed.contains("↔") &&
        !trimmed.equals("Skill swap request", ignoreCase = true)
    ) {
        trimmed
    } else {
        ""
    }
}

fun canAcceptOrDeclineSwap(
    currentUserId: String,
    swapSenderId: String,
    swapRecipientId: String?,
    status: SwapStatus,
    counterProposedBy: String? = null
): Boolean {
    val uid = currentUserId.trim()
    if (uid.isEmpty()) return false
    return when (status) {
        SwapStatus.PENDING, SwapStatus.SEEN ->
            !swapRecipientId.isNullOrBlank() &&
                swapRecipientId == uid &&
                swapSenderId != uid
        SwapStatus.COUNTER_PROPOSED -> {
            val isParticipant = swapSenderId == uid ||
                (!swapRecipientId.isNullOrBlank() && swapRecipientId == uid)
            if (!isParticipant) return false
            val counterAuthor = counterProposedBy?.takeIf { it.isNotBlank() } ?: swapRecipientId
            counterAuthor != uid
        }
        else -> false
    }
}

fun canCounterProposeSwap(
    currentUserId: String,
    swapSenderId: String,
    swapRecipientId: String?,
    status: SwapStatus,
    counterProposedBy: String? = null
): Boolean = canAcceptOrDeclineSwap(
    currentUserId = currentUserId,
    swapSenderId = swapSenderId,
    swapRecipientId = swapRecipientId,
    status = status,
    counterProposedBy = counterProposedBy
)

fun canWithdrawPendingSwap(
    currentUserId: String,
    swapSenderId: String,
    status: SwapStatus
): Boolean =
    swapSenderId == currentUserId &&
        (status == SwapStatus.PENDING || status == SwapStatus.SEEN || status == SwapStatus.COUNTER_PROPOSED)

const val SWAP_REQUEST_CREDIT_COST = 1

enum class SwapRequestGuard {
    ALLOW,
    SELF_REQUEST,
    IN_FLIGHT,
    ALREADY_PENDING,
    INCOMING_PENDING,
    ALREADY_ACCEPTED,
    INSUFFICIENT_CREDITS
}

fun isSelfSwapTarget(
    currentUserId: String?,
    targetMentorId: String,
    targetRecipientId: String? = null
): Boolean {
    val uid = currentUserId?.trim().orEmpty()
    if (uid.isEmpty()) return false
    val mentor = targetMentorId.trim()
    val recipient = targetRecipientId?.trim().orEmpty()
    return mentor.equals(uid, ignoreCase = true) ||
        (recipient.isNotEmpty() && recipient.equals(uid, ignoreCase = true))
}

fun evaluateSwapRequestGuard(
    currentUserId: String,
    targetMentorId: String,
    targetRecipientId: String? = null,
    existingSwaps: List<SwapEntry>,
    availableCredits: Int,
    inFlightTargetIds: Set<String> = emptySet(),
    requiredCredits: Int = SWAP_REQUEST_CREDIT_COST
): SwapRequestGuard {
    val uid = currentUserId.trim()
    val normalizedTarget = targetMentorId.trim().lowercase()
    val normalizedRecipient = targetRecipientId?.trim()?.lowercase().orEmpty()

    if (isSelfSwapTarget(uid, targetMentorId, targetRecipientId)) {
        return SwapRequestGuard.SELF_REQUEST
    }

    val normalizedInFlight = inFlightTargetIds.map { it.trim().lowercase() }.toSet()
    if (normalizedTarget in normalizedInFlight ||
        (normalizedRecipient.isNotEmpty() && normalizedRecipient in normalizedInFlight)
    ) {
        return SwapRequestGuard.IN_FLIGHT
    }

    val matchingSwaps = existingSwaps.filter { entry ->
        val candidates = listOfNotNull(entry.mentorId, entry.recipientId, entry.senderId)
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() && !it.equals(uid, ignoreCase = true) }
        normalizedTarget in candidates ||
            (normalizedRecipient.isNotEmpty() && normalizedRecipient in candidates)
    }

    if (matchingSwaps.any { it.status == SwapStatus.ACCEPTED }) {
        return SwapRequestGuard.ALREADY_ACCEPTED
    }

    if (matchingSwaps.any { entry ->
            (entry.status == SwapStatus.PENDING ||
                entry.status == SwapStatus.SEEN ||
                entry.status == SwapStatus.COUNTER_PROPOSED) &&
                (entry.isSentByMe || entry.senderId?.trim()?.equals(uid, ignoreCase = true) == true)
        }
    ) {
        return SwapRequestGuard.ALREADY_PENDING
    }

    if (matchingSwaps.any { entry ->
            (entry.status == SwapStatus.PENDING ||
                entry.status == SwapStatus.SEEN ||
                entry.status == SwapStatus.COUNTER_PROPOSED) &&
                !entry.isSentByMe &&
                entry.senderId?.trim()?.equals(uid, ignoreCase = true) != true
        }
    ) {
        return SwapRequestGuard.INCOMING_PENDING
    }

    if (availableCredits < requiredCredits) {
        return SwapRequestGuard.INSUFFICIENT_CREDITS
    }

    return SwapRequestGuard.ALLOW
}

fun swapRequestGuardMessage(
    guard: SwapRequestGuard,
    countdownLabel: String = ""
): String? = when (guard) {
    SwapRequestGuard.ALLOW -> null
    SwapRequestGuard.SELF_REQUEST -> "You cannot send a swap request to yourself"
    SwapRequestGuard.IN_FLIGHT -> "Swap request is already being sent"
    SwapRequestGuard.ALREADY_PENDING -> "You already have a pending swap request with this member"
    SwapRequestGuard.INCOMING_PENDING -> "This member already sent you a swap request. Check your Received tab."
    SwapRequestGuard.ALREADY_ACCEPTED -> "You already have an accepted swap with this member"
    SwapRequestGuard.INSUFFICIENT_CREDITS -> if (countdownLabel.isNotBlank()) {
        "You need at least 1 time credit to send a swap request · Refills Sunday in $countdownLabel"
    } else {
        "You need at least 1 time credit to send a swap request"
    }
}

fun parseSwapSummary(note: String): String {
    val clean = note.substringBefore(" |").trim()
    return clean.ifBlank { "Skill swap request" }
}

enum class CreditEntryType {
    STARTER,
    WEEKLY_REFILL,
    CLASS_COMPLETED,
    WORKSHOP_JOINED,
    WORKSHOP_REFUND
}

data class CreditLedgerEntry(
    val id: String,
    val entryType: CreditEntryType,
    val amount: Int,
    val idempotencyKey: String,
    val referenceId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val dateLabel: String = "",
    val createdAt: String? = null
)

data class TimeCreditSummary(
    val earned: Int,
    val spent: Int,
    val balance: Int
)

fun isCreditEarnedStatus(statusLabel: String): Boolean =
    statusLabel.equals("Earned", ignoreCase = true) ||
        statusLabel.equals("Completed", ignoreCase = true) ||
        statusLabel.equals("Taught", ignoreCase = true)

fun isCreditSpentStatus(statusLabel: String): Boolean =
    statusLabel.equals("Spent", ignoreCase = true) ||
        statusLabel.equals("Learned", ignoreCase = true)

/**
 * Status labels that affect or represent time credits are strictly server-only.
 * Clients must never insert these directly into `history_logs`.
 */
fun isRestrictedCreditHistoryStatus(statusLabel: String): Boolean {
    val clean = statusLabel.trim()
    return isCreditEarnedStatus(clean) ||
        isCreditSpentStatus(clean) ||
        clean.equals("Refill", ignoreCase = true) ||
        clean.equals("Refilled", ignoreCase = true) ||
        clean.equals("Refund", ignoreCase = true) ||
        clean.equals("Refunded", ignoreCase = true) ||
        clean.equals("Credit", ignoreCase = true)
}

fun isClientAllowedHistoryStatus(statusLabel: String): Boolean =
    !isRestrictedCreditHistoryStatus(statusLabel)

fun classCompletionIdempotencyKey(classId: String, userId: String): String =
    "class_complete:${classId.trim()}:${userId.trim().lowercase()}"

fun weeklyRefillIdempotencyKey(weekStartDate: String, userId: String): String =
    "weekly_refill:${weekStartDate.trim()}:${userId.trim().lowercase()}"

const val SESSION_COMPLETION_TIMEOUT_HOURS = 48L
const val SESSION_COMPLETION_TIMEOUT_MILLIS = SESSION_COMPLETION_TIMEOUT_HOURS * 60L * 60L * 1000L

fun resolveScheduledClassStatus(rawStatus: String?, completedAt: String?): ScheduledClassStatus =
    if (!completedAt.isNullOrBlank()) {
        ScheduledClassStatus.COMPLETED
    } else {
        ScheduledClassStatus.fromWire(rawStatus)
    }

fun isActiveScheduledClass(cls: ScheduledClass): Boolean =
    (cls.status == ScheduledClassStatus.SCHEDULED || cls.status == ScheduledClassStatus.RESCHEDULED) &&
        cls.completedAt.isNullOrBlank()

fun isTerminalScheduledClass(cls: ScheduledClass): Boolean = !isActiveScheduledClass(cls)

fun canRescheduleScheduledClass(cls: ScheduledClass): Boolean = isActiveScheduledClass(cls)

fun canCancelScheduledClass(cls: ScheduledClass): Boolean = isActiveScheduledClass(cls)

fun canReportNoShowClass(cls: ScheduledClass): Boolean =
    !cls.partnerId.isNullOrBlank() && isActiveScheduledClass(cls)

fun isClassCompletionTimedOut(
    firstConfirmedAtIso: String?,
    nowEpochMillis: Long,
    timeoutMillis: Long = SESSION_COMPLETION_TIMEOUT_MILLIS
): Boolean {
    val confirmedMs = parseIsoInstantToEpochMillis(firstConfirmedAtIso) ?: return false
    return (nowEpochMillis - confirmedMs) >= timeoutMillis
}

fun formatCompletionTimeoutLabel(
    firstConfirmedAtIso: String?,
    nowEpochMillis: Long,
    timeoutMillis: Long = SESSION_COMPLETION_TIMEOUT_MILLIS
): String? {
    val confirmedMs = parseIsoInstantToEpochMillis(firstConfirmedAtIso) ?: return null
    val remainingMs = (confirmedMs + timeoutMillis) - nowEpochMillis
    if (remainingMs <= 0L) return "Ready to auto-confirm"
    val totalMinutes = remainingMs / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours >= 24L -> {
            val days = hours / 24L
            val remHours = hours % 24L
            "${days}d ${remHours}h"
        }
        hours > 0L -> "${hours}h ${minutes}m"
        else -> "${maxOf(1L, minutes)}m"
    }
}

fun resolveSessionReasonSummary(cls: ScheduledClass): String? = when (cls.status) {
    ScheduledClassStatus.RESCHEDULED ->
        cls.rescheduleReason.trim().takeIf { it.isNotEmpty() }?.let { "Reschedule reason: $it" }
    ScheduledClassStatus.CANCELLED ->
        cls.cancelReason.trim().takeIf { it.isNotEmpty() }?.let { "Cancel reason: $it" }
    ScheduledClassStatus.NO_SHOW ->
        cls.noShowReason.trim().takeIf { it.isNotEmpty() }?.let { "No-show reason: $it" }
    else -> null
}

fun extractCreditedClassIds(ledgerEntries: List<CreditLedgerEntry>): Set<String> =
    ledgerEntries
        .filter { it.entryType == CreditEntryType.CLASS_COMPLETED && it.referenceId.isNotBlank() }
        .mapTo(mutableSetOf()) { it.referenceId.trim() }

fun filterActiveScheduledClasses(
    syncedClasses: List<ScheduledClass>,
    creditedClassIds: Set<String> = emptySet(),
    completedClassIds: Set<String> = emptySet(),
    cancelledClassIds: Set<String> = emptySet(),
    noShowClassIds: Set<String> = emptySet()
): List<ScheduledClass> = syncedClasses.filter { cls ->
    isActiveScheduledClass(cls) &&
        cls.id !in creditedClassIds &&
        cls.id !in completedClassIds &&
        cls.id !in cancelledClassIds &&
        cls.id !in noShowClassIds
}

fun filterClassesForTimetableDate(
    classes: List<ScheduledClass>,
    selectedDate: CalendarDate,
    statusFilter: ScheduledClassStatus? = null
): List<ScheduledClass> = classes
    .filter { cls ->
        val clsDate = resolveScheduledClassDate(cls) ?: return@filter false
        if (clsDate != selectedDate) return@filter false
        if (statusFilter != null && cls.status != statusFilter) return@filter false
        true
    }
    .sortedWith(
        compareBy<ScheduledClass> { parseStartTimeMinutes(it.timingLabel) }
            .thenBy { it.topic.lowercase() }
            .thenBy { it.id }
    )

fun datesWithTimetableClassesInWeek(
    classes: List<ScheduledClass>,
    weekDates: List<CalendarDate>,
    statusFilter: ScheduledClassStatus? = null
): Set<CalendarDate> {
    if (weekDates.isEmpty()) return emptySet()
    val weekSet = weekDates.toSet()
    return classes
        .filter { cls -> statusFilter == null || cls.status == statusFilter }
        .mapNotNull { resolveScheduledClassDate(it) }
        .filter { it in weekSet }
        .toSet()
}

enum class ClassCompletionGuard {
    ALLOW,
    IN_FLIGHT,
    ALREADY_COMPLETED,
    CANCELLED,
    NO_SHOW,
    AWAITING_PARTNER
}

fun evaluateClassCompletionGuard(
    scheduledClass: ScheduledClass,
    completedClassIds: Set<String>,
    cancelledClassIds: Set<String>,
    creditedClassIds: Set<String>,
    userConfirmedClassIds: Set<String>,
    inFlightClassIds: Set<String>,
    noShowClassIds: Set<String> = emptySet(),
    firstConfirmedAtIso: String? = scheduledClass.firstConfirmedAt,
    nowEpochMillis: Long? = null
): ClassCompletionGuard = when {
    scheduledClass.id in inFlightClassIds -> ClassCompletionGuard.IN_FLIGHT
    scheduledClass.status == ScheduledClassStatus.CANCELLED ||
        scheduledClass.id in cancelledClassIds -> ClassCompletionGuard.CANCELLED
    scheduledClass.status == ScheduledClassStatus.NO_SHOW ||
        scheduledClass.id in noShowClassIds -> ClassCompletionGuard.NO_SHOW
    !isActiveScheduledClass(scheduledClass) ||
        scheduledClass.id in completedClassIds ||
        scheduledClass.id in creditedClassIds -> ClassCompletionGuard.ALREADY_COMPLETED
    scheduledClass.partnerId != null &&
        scheduledClass.id in userConfirmedClassIds -> {
        if (nowEpochMillis != null && isClassCompletionTimedOut(firstConfirmedAtIso, nowEpochMillis)) {
            ClassCompletionGuard.ALLOW
        } else {
            ClassCompletionGuard.AWAITING_PARTNER
        }
    }
    else -> ClassCompletionGuard.ALLOW
}

/**
 * Computes wallet totals exclusively from trusted server-issued [CreditLedgerEntry] rows.
 * Arbitrary `history_logs` status labels are never trusted for credit calculations.
 * Duplicate entries sharing the same idempotency key are counted only once.
 */
fun calculateTimeCreditSummary(
    ledgerEntries: List<CreditLedgerEntry>,
    fallbackStarterCredits: Int = 0
): TimeCreditSummary {
    if (ledgerEntries.isEmpty()) {
        val starter = maxOf(0, fallbackStarterCredits)
        return TimeCreditSummary(earned = starter, spent = 0, balance = starter)
    }
    val uniqueEntries = ledgerEntries.distinctBy { it.idempotencyKey.ifBlank { it.id } }
    val earned = uniqueEntries.filter { it.amount > 0 }.sumOf { it.amount }
    val spent = uniqueEntries.filter { it.amount < 0 }.sumOf { -it.amount }
    return TimeCreditSummary(
        earned = earned,
        spent = spent,
        balance = maxOf(0, earned - spent)
    )
}

const val WEEKLY_CREDITS_ALLOWANCE = 5
const val MILLIS_PER_HOUR = 60L * 60L * 1000L
const val MILLIS_PER_DAY = 24L * MILLIS_PER_HOUR
const val WEEKLY_CYCLE_MILLIS = 7L * MILLIS_PER_DAY

data class WeeklyRolloutStatus(
    val cycleStartMs: Long,
    val nextRefillMs: Long,
    val remainingDays: Int,
    val remainingHours: Int,
    val countdownLabel: String,
    val progressFraction: Float
)

fun computeElapsedWeeks(cycleStartMs: Long, nowMs: Long): Int {
    if (cycleStartMs <= 0L || nowMs <= cycleStartMs) return 0
    return ((nowMs - cycleStartMs) / WEEKLY_CYCLE_MILLIS).toInt().coerceAtLeast(0)
}

fun shouldTriggerSundayRefill(lastRefillSundayMs: Long, currentSundayStartMs: Long): Boolean =
    lastRefillSundayMs > 0L && currentSundayStartMs > lastRefillSundayMs

fun calculateWeeklyRolloutStatus(
    weekStartSundayMs: Long,
    nextSundayMs: Long,
    nowMs: Long
): WeeklyRolloutStatus {
    val safeStart = if (weekStartSundayMs > 0L) weekStartSundayMs else nowMs
    val safeNext = if (nextSundayMs > safeStart) nextSundayMs else safeStart + WEEKLY_CYCLE_MILLIS
    val remainingMs = (safeNext - nowMs).coerceAtLeast(0L)
    val spanMs = (safeNext - safeStart).coerceAtLeast(MILLIS_PER_DAY)
    val totalHours = ((remainingMs + MILLIS_PER_HOUR - 1L) / MILLIS_PER_HOUR).toInt().coerceAtLeast(0)
    val days = totalHours / 24
    val hours = totalHours % 24
    val label = when {
        remainingMs <= 0L -> "today"
        days >= 2 -> if (hours > 0) "$days days ${hours}h" else "$days days"
        days == 1 -> if (hours > 0) "1 day ${hours}h" else "1 day"
        hours >= 1 -> "$hours hrs"
        else -> "under 1 hr"
    }
    val progress = ((spanMs - remainingMs).toFloat() / spanMs.toFloat()).coerceIn(0.05f, 1f)
    return WeeklyRolloutStatus(
        cycleStartMs = safeStart,
        nextRefillMs = safeNext,
        remainingDays = days,
        remainingHours = hours,
        countdownLabel = label,
        progressFraction = progress
    )
}

const val MAX_AVATAR_DIMENSION_PX = 1024
const val MAX_AVATAR_SOURCE_BYTES = 15 * 1024 * 1024 // 15 MB raw input cap
const val MAX_AVATAR_UPLOAD_BYTES = 2 * 1024 * 1024 // 2 MB final uploaded file cap
const val AVATAR_INITIAL_JPEG_QUALITY = 85

val ALLOWED_AVATAR_UPLOAD_MIME_TYPES: Set<String> = setOf(
    "image/jpeg",
    "image/png",
    "image/webp"
)

val ALLOWED_AVATAR_SOURCE_MIME_TYPES: Set<String> = setOf(
    "image/jpeg",
    "image/jpg",
    "image/png",
    "image/webp",
    "image/heif",
    "image/heic"
)

enum class AvatarImageFormat(val mimeType: String, val extension: String) {
    JPEG("image/jpeg", "jpg"),
    PNG("image/png", "png"),
    WEBP("image/webp", "webp")
}

fun isAllowedAvatarSourceMimeType(mimeType: String?): Boolean {
    val normalized = mimeType?.trim()?.lowercase()?.substringBefore(';')?.trim().orEmpty()
    return normalized in ALLOWED_AVATAR_SOURCE_MIME_TYPES
}

fun detectAvatarImageFormat(bytes: ByteArray): AvatarImageFormat? {
    if (bytes.size >= 3 &&
        bytes[0] == 0xFF.toByte() &&
        bytes[1] == 0xD8.toByte() &&
        bytes[2] == 0xFF.toByte()
    ) {
        return AvatarImageFormat.JPEG
    }
    if (bytes.size >= 8 &&
        bytes[0] == 0x89.toByte() &&
        bytes[1] == 0x50.toByte() &&
        bytes[2] == 0x4E.toByte() &&
        bytes[3] == 0x47.toByte() &&
        bytes[4] == 0x0D.toByte() &&
        bytes[5] == 0x0A.toByte() &&
        bytes[6] == 0x1A.toByte() &&
        bytes[7] == 0x0A.toByte()
    ) {
        return AvatarImageFormat.PNG
    }
    if (bytes.size >= 12 &&
        bytes[0] == 'R'.code.toByte() &&
        bytes[1] == 'I'.code.toByte() &&
        bytes[2] == 'F'.code.toByte() &&
        bytes[3] == 'F'.code.toByte() &&
        bytes[8] == 'W'.code.toByte() &&
        bytes[9] == 'E'.code.toByte() &&
        bytes[10] == 'B'.code.toByte() &&
        bytes[11] == 'P'.code.toByte()
    ) {
        return AvatarImageFormat.WEBP
    }
    return null
}

fun validateAvatarSourceSize(sizeBytes: Long): String? = when {
    sizeBytes <= 0L -> "Selected file is empty."
    sizeBytes > MAX_AVATAR_SOURCE_BYTES.toLong() ->
        "Image is too large (max ${MAX_AVATAR_SOURCE_BYTES / (1024 * 1024)} MB). Please choose a smaller photo."
    else -> null
}

fun validateAvatarUploadBytes(bytes: ByteArray): String? {
    if (bytes.isEmpty()) return "Selected image is empty."
    if (bytes.size > MAX_AVATAR_UPLOAD_BYTES) {
        return "Profile image must be ${MAX_AVATAR_UPLOAD_BYTES / (1024 * 1024)} MB or smaller."
    }
    if (detectAvatarImageFormat(bytes) == null) {
        return "Only JPEG, PNG, and WebP profile images are allowed."
    }
    return null
}

fun requireValidAvatarUpload(bytes: ByteArray): AvatarImageFormat {
    validateAvatarUploadBytes(bytes)?.let { message ->
        throw IllegalArgumentException(message)
    }
    return detectAvatarImageFormat(bytes)
        ?: throw IllegalArgumentException("Only JPEG, PNG, and WebP profile images are allowed.")
}

fun avatarStoragePath(userId: String, slot: Int, format: AvatarImageFormat): String =
    "${userId.trim()}/avatar_$slot.${format.extension}"

fun calculateAvatarSampleSize(
    width: Int,
    height: Int,
    maxDimensionPx: Int = MAX_AVATAR_DIMENSION_PX
): Int {
    if (width <= 0 || height <= 0 || maxDimensionPx <= 0) return 1
    var sampleSize = 1
    val maxSide = maxOf(width, height)
    while ((maxSide / sampleSize) > maxDimensionPx * 2 && sampleSize < (1 shl 29)) {
        sampleSize *= 2
    }
    return sampleSize
}

fun calculateAvatarTargetDimensions(
    width: Int,
    height: Int,
    maxDimensionPx: Int = MAX_AVATAR_DIMENSION_PX
): Pair<Int, Int> {
    if (width <= 0 || height <= 0 || maxDimensionPx <= 0) return 0 to 0
    val maxSide = maxOf(width, height)
    if (maxSide <= maxDimensionPx) return width to height
    val scale = maxDimensionPx.toDouble() / maxSide.toDouble()
    val targetW = (width * scale).toInt().coerceIn(1, maxDimensionPx)
    val targetH = (height * scale).toInt().coerceIn(1, maxDimensionPx)
    return targetW to targetH
}

fun isDuplicateUsernameError(message: String?): Boolean {
    if (message.isNullOrBlank()) return false
    return message.contains("idx_profiles_username_unique", ignoreCase = true) ||
        message.contains("username is already taken", ignoreCase = true) ||
        (message.contains("username", ignoreCase = true) && (
            message.contains("23505", ignoreCase = true) ||
                message.contains("duplicate key", ignoreCase = true) ||
                message.contains("unique constraint", ignoreCase = true) ||
                message.contains("already exists", ignoreCase = true) ||
                message.contains("already taken", ignoreCase = true)
            ))
}

fun rollbackBookmarkIds(
    currentIds: List<String>,
    itemId: String,
    wasSaved: Boolean
): List<String> = if (wasSaved) {
    if (itemId in currentIds) currentIds else currentIds + itemId
} else {
    currentIds.filterNot { it == itemId }
}

fun rollbackCommunityMembership(
    communities: List<CommunityGroup>,
    previous: CommunityGroup
): List<CommunityGroup> = communities.map { group ->
    if (group.id == previous.id) previous else group
}

fun rollbackSwapInsertion(
    swaps: List<SwapEntry>,
    swapId: String
): List<SwapEntry> = swaps.filterNot { it.id == swapId }

fun rollbackSwapRemoval(
    swaps: List<SwapEntry>,
    removed: SwapEntry,
    originalIndex: Int
): List<SwapEntry> {
    if (swaps.any { it.id == removed.id }) return swaps
    val safeIndex = originalIndex.coerceIn(0, swaps.size)
    return swaps.toMutableList().apply { add(safeIndex, removed) }
}

fun rollbackSwapStatus(
    swaps: List<SwapEntry>,
    previous: SwapEntry
): List<SwapEntry> = swaps.map { entry ->
    if (entry.id == previous.id) previous else entry
}

fun rollbackChatMessage(
    thread: ChatThread,
    messageId: String,
    fallbackPreview: String,
    fallbackTimeLabel: String,
    fallbackHasUnread: Boolean
): ChatThread {
    val remaining = thread.messages.filterNot { it.id == messageId }
    val lastNonWelcome = remaining.lastOrNull { !it.isWelcomeBanner }
    return thread.copy(
        messages = remaining,
        subtitlePreview = lastNonWelcome?.text ?: fallbackPreview,
        timeLabel = lastNonWelcome?.timestamp ?: fallbackTimeLabel,
        hasUnread = fallbackHasUnread
    )
}

fun rollbackScheduledClass(
    classes: List<ScheduledClass>,
    classId: String
): List<ScheduledClass> = classes.filterNot { it.id == classId }

enum class CatalogSource {
    EMPTY,
    REMOTE,
    CACHED,
    SEED_FALLBACK
}

data class ResolvedCatalog<M, C, G>(
    val mentors: List<M>,
    val courses: List<C>,
    val communities: List<G>,
    val source: CatalogSource
)

fun isCatalogSourceReadOnly(source: CatalogSource): Boolean =
    source != CatalogSource.REMOTE

fun offlineCatalogBannerTitle(source: CatalogSource): String = when (source) {
    CatalogSource.CACHED -> "Offline · Cached catalog"
    CatalogSource.SEED_FALLBACK -> "Offline · Sample catalog"
    CatalogSource.EMPTY -> "Offline · Catalog unavailable"
    CatalogSource.REMOTE -> ""
}

fun offlineCatalogBannerMessage(source: CatalogSource): String = when (source) {
    CatalogSource.CACHED -> "Showing your last synced catalog (read-only). Reconnect and tap Retry to refresh."
    CatalogSource.SEED_FALLBACK -> "Showing the sample catalog (read-only). Reconnect and tap Retry to load live listings."
    CatalogSource.EMPTY -> "Connect to the internet and tap Retry to load mentors, courses, and communities."
    CatalogSource.REMOTE -> ""
}

fun <T> deduplicateCatalogItems(
    items: List<T>,
    keySelector: (T) -> String
): List<T> = items
    .filter { keySelector(it).trim().isNotEmpty() }
    .distinctBy { keySelector(it).trim() }

fun <M, C, G> resolveOfflineCatalogFallback(
    cachedMentors: List<M>,
    cachedCourses: List<C>,
    cachedCommunities: List<G>,
    seedMentors: List<M>,
    seedCourses: List<C>,
    seedCommunities: List<G>
): ResolvedCatalog<M, C, G> {
    val hasCached = cachedMentors.isNotEmpty() || cachedCourses.isNotEmpty() || cachedCommunities.isNotEmpty()
    if (hasCached) {
        return ResolvedCatalog(
            mentors = cachedMentors,
            courses = cachedCourses,
            communities = cachedCommunities,
            source = CatalogSource.CACHED
        )
    }
    val hasSeed = seedMentors.isNotEmpty() || seedCourses.isNotEmpty() || seedCommunities.isNotEmpty()
    return ResolvedCatalog(
        mentors = seedMentors,
        courses = seedCourses,
        communities = seedCommunities,
        source = if (hasSeed) CatalogSource.SEED_FALLBACK else CatalogSource.EMPTY
    )
}

val MONTH_NAMES: List<String> = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
)

val WEEKDAY_SHORT_NAMES_MON_FIRST: List<String> = listOf(
    "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"
)

val WEEKDAY_FULL_NAMES_MON_FIRST: List<String> = listOf(
    "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
)

fun isGregorianLeapYear(year: Int): Boolean =
    (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

fun daysInGregorianMonth(year: Int, month1Based: Int): Int = when (month1Based) {
    1, 3, 5, 7, 8, 10, 12 -> 31
    4, 6, 9, 11 -> 30
    2 -> if (isGregorianLeapYear(year)) 29 else 28
    else -> 0
}

fun monthNameToNumber(monthName: String?): Int? {
    val clean = monthName?.trim()?.lowercase().orEmpty()
    if (clean.isEmpty()) return null
    val exactIdx = MONTH_NAMES.indexOfFirst { it.lowercase() == clean }
    if (exactIdx >= 0) return exactIdx + 1
    if (clean.length >= 3) {
        val prefix = clean.take(3)
        val prefixIdx = MONTH_NAMES.indexOfFirst { it.lowercase().startsWith(prefix) }
        if (prefixIdx >= 0) return prefixIdx + 1
    }
    return null
}

private fun padTwoDigits(value: Int): String = if (value < 10) "0$value" else "$value"
private fun padFourDigits(value: Int): String = when {
    value < 10 -> "000$value"
    value < 100 -> "00$value"
    value < 1000 -> "0$value"
    else -> "$value"
}

/**
 * Timezone-free Gregorian calendar date (month is 1..12, dayOfMonth is 1..31).
 */
data class CalendarDate(
    val year: Int,
    val month: Int,
    val dayOfMonth: Int
) : Comparable<CalendarDate> {
    val monthName: String
        get() = MONTH_NAMES.getOrElse(month - 1) { "January" }

    val shortMonthName: String
        get() = monthName.take(3)

    fun isValid(): Boolean =
        year in 1900..2200 &&
            month in 1..12 &&
            dayOfMonth in 1..daysInGregorianMonth(year, month)

    fun toIsoDateString(): String =
        "${padFourDigits(year)}-${padTwoDigits(month)}-${padTwoDigits(dayOfMonth)}"

    /**
     * Converts this Gregorian date to days since 1970-01-01 (Howard Hinnant's civil algorithm).
     */
    fun toEpochDay(): Long {
        val y = year.toLong() - if (month <= 2) 1L else 0L
        val era = (if (y >= 0L) y else y - 399L) / 400L
        val yoe = y - era * 400L
        val m = month.toLong()
        val doy = (153L * (m + if (m > 2L) -3L else 9L) + 2L) / 5L + dayOfMonth.toLong() - 1L
        val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
        return era * 146097L + doe - 719468L
    }

    fun plusDays(days: Int): CalendarDate = fromEpochDay(toEpochDay() + days.toLong())

    /**
     * Returns weekday index where Monday = 0, Tuesday = 1, ..., Sunday = 6.
     */
    fun dayOfWeekMonday0(): Int =
        (((toEpochDay() + 3L) % 7L) + 7L).toInt() % 7

    val shortDayName: String
        get() = WEEKDAY_SHORT_NAMES_MON_FIRST[dayOfWeekMonday0()]

    val fullDayName: String
        get() = WEEKDAY_FULL_NAMES_MON_FIRST[dayOfWeekMonday0()]

    fun formatFullDayTitle(referenceYear: Int? = null): String =
        if (referenceYear != null && year != referenceYear) {
            "$fullDayName, $dayOfMonth $monthName $year"
        } else {
            "$fullDayName, $dayOfMonth $monthName"
        }

    fun formatMonthYearHeader(): String = "$monthName $year"

    override fun compareTo(other: CalendarDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return dayOfMonth.compareTo(other.dayOfMonth)
    }

    companion object {
        fun fromEpochDay(epochDay: Long): CalendarDate {
            val z = epochDay + 719468L
            val era = (if (z >= 0L) z else z - 146096L) / 146097L
            val doe = z - era * 146097L
            val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
            val y = yoe + era * 400L
            val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
            val mp = (5L * doy + 2L) / 153L
            val d = doy - (153L * mp + 2L) / 5L + 1L
            val m = mp + if (mp < 10L) 3L else -9L
            val finalYear = y + if (m <= 2L) 1L else 0L
            return CalendarDate(
                year = finalYear.toInt(),
                month = m.toInt(),
                dayOfMonth = d.toInt()
            )
        }
    }
}

/**
 * Parses an ISO date ("YYYY-MM-DD") or ISO timestamp prefix ("YYYY-MM-DDT...") into a validated [CalendarDate].
 */
fun parseIsoLocalDate(raw: String?): CalendarDate? {
    val clean = raw?.trim().orEmpty()
    if (clean.length < 10) return null
    val datePart = clean.take(10)
    if (datePart[4] != '-' || datePart[7] != '-') return null
    val year = datePart.substring(0, 4).toIntOrNull() ?: return null
    val month = datePart.substring(5, 7).toIntOrNull() ?: return null
    val day = datePart.substring(8, 10).toIntOrNull() ?: return null
    return CalendarDate(year, month, day).takeIf { it.isValid() }
}

/**
 * Returns the 7 dates (Monday through Sunday) for the calendar week containing [anchor].
 */
fun currentWeekDates(anchor: CalendarDate): List<CalendarDate> {
    val monday = anchor.plusDays(-anchor.dayOfWeekMonday0())
    return List(7) { offset -> monday.plusDays(offset) }
}

/**
 * Formats the header for a week strip (e.g., "December 2026", "Nov – Dec 2026", or "Dec 2026 – Jan 2027").
 */
fun formatWeekHeader(weekDates: List<CalendarDate>): String {
    if (weekDates.isEmpty()) return ""
    val first = weekDates.first()
    val last = weekDates.last()
    return when {
        first.year == last.year && first.month == last.month -> first.formatMonthYearHeader()
        first.year == last.year -> "${first.shortMonthName} – ${last.shortMonthName} ${last.year}"
        else -> "${first.shortMonthName} ${first.year} – ${last.shortMonthName} ${last.year}"
    }
}

fun resolveScheduledClassDateFromParts(
    year: Int,
    monthName: String?,
    dayOfMonth: Int,
    isoDate: String? = null
): CalendarDate? =
    parseIsoLocalDate(isoDate)
        ?: monthNameToNumber(monthName)?.let { month ->
            CalendarDate(year = year, month = month, dayOfMonth = dayOfMonth)
                .takeIf { it.isValid() }
        }

fun resolveScheduledClassDate(cls: ScheduledClass): CalendarDate? =
    resolveScheduledClassDateFromParts(
        year = cls.year,
        monthName = cls.monthName,
        dayOfMonth = cls.dayOfMonth,
        isoDate = cls.classDate
    )

fun parseStartTimeMinutes(timingLabel: String): Int {
    val trimmed = timingLabel.trim()
    val startPart = trimmed.substringBefore("-").trim()
    val endPart = if (trimmed.contains("-")) trimmed.substringAfter("-").trim() else ""
    val lowerStart = startPart.lowercase()
    val lowerEnd = endPart.lowercase()
    val hasStartAm = lowerStart.contains("am")
    val hasStartPm = lowerStart.contains("pm")
    val is24Hour = !hasStartAm && !hasStartPm && !lowerEnd.contains("am") && !lowerEnd.contains("pm")
    val numericPart = lowerStart.replace("am", "").replace("pm", "").trim()
    val hourRaw = numericPart.substringBefore(":").trim().toIntOrNull() ?: return 24 * 60
    val minute = if (numericPart.contains(":")) {
        numericPart.substringAfter(":").trim().take(2).toIntOrNull()?.coerceIn(0, 59) ?: 0
    } else {
        0
    }
    if (is24Hour && hourRaw in 0..23) {
        return hourRaw * 60 + minute
    }
    val useAm = hasStartAm || (!hasStartPm && lowerEnd.contains("am") && hourRaw < 12)
    val hour24 = when {
        useAm -> if (hourRaw == 12) 0 else hourRaw.coerceIn(0, 11)
        hourRaw == 12 -> 12
        hourRaw in 1..11 -> hourRaw + 12
        else -> hourRaw.coerceIn(0, 23)
    }
    return hour24 * 60 + minute
}

fun formatStartTimeDisplay(timingLabel: String): String {
    val trimmed = timingLabel.trim()
    val startPart = trimmed.substringBefore("-").trim()
    if (startPart.isEmpty()) return ""
    val lowerStart = startPart.lowercase()
    if (lowerStart.contains("am") || lowerStart.contains("pm")) return startPart
    val lowerEnd = if (trimmed.contains("-")) trimmed.substringAfter("-").trim().lowercase() else ""
    val hourRaw = startPart.substringBefore(":").trim().toIntOrNull()
    val suffix = when {
        hourRaw != null && hourRaw > 12 -> return startPart // already 24h
        lowerEnd.contains("am") -> "am"
        lowerEnd.contains("pm") -> "pm"
        else -> "pm"
    }
    return "$startPart $suffix"
}

enum class PastClassPolicy {
    /** Keeps past uncompleted scheduled classes on their own past date (for review/completion). */
    INCLUDE_ALL,
    /** Hides scheduled classes whose real date is strictly before today. */
    EXCLUDE_PAST
}

fun isPastScheduledClass(cls: ScheduledClass, today: CalendarDate): Boolean {
    val date = resolveScheduledClassDate(cls) ?: return false
    return date < today
}

/**
 * Filters scheduled classes to active classes matching [selectedDate] strictly by real calendar date,
 * applying [pastPolicy] relative to [today], sorted chronologically by start time.
 * Never falls back to seed classes when the list is empty.
 */
fun filterScheduledClassesForDate(
    classes: List<ScheduledClass>,
    selectedDate: CalendarDate,
    today: CalendarDate,
    pastPolicy: PastClassPolicy = PastClassPolicy.INCLUDE_ALL
): List<ScheduledClass> =
    filterActiveScheduledClasses(classes)
        .filter { cls ->
            val clsDate = resolveScheduledClassDate(cls) ?: return@filter false
            if (clsDate != selectedDate) return@filter false
            if (pastPolicy == PastClassPolicy.EXCLUDE_PAST && clsDate < today) return@filter false
            true
        }
        .sortedWith(
            compareBy<ScheduledClass> { parseStartTimeMinutes(it.timingLabel) }
                .thenBy { it.topic.lowercase() }
                .thenBy { it.id }
        )

/**
 * Returns the subset of dates in [weekDates] that have at least one active matching class
 * under the same [pastPolicy] rule used by [filterScheduledClassesForDate].
 */
fun datesWithScheduledClassesInWeek(
    classes: List<ScheduledClass>,
    weekDates: List<CalendarDate>,
    today: CalendarDate,
    pastPolicy: PastClassPolicy = PastClassPolicy.INCLUDE_ALL
): Set<CalendarDate> {
    if (weekDates.isEmpty()) return emptySet()
    val weekSet = weekDates.toSet()
    return filterActiveScheduledClasses(classes)
        .mapNotNull { resolveScheduledClassDate(it) }
        .filter { date ->
            date in weekSet && (pastPolicy != PastClassPolicy.EXCLUDE_PAST || date >= today)
        }
        .toSet()
}

/**
 * Selects the earliest upcoming active scheduled class on or after [today].
 * Past classes (date < today), completed, cancelled, and undated classes are excluded.
 */
fun selectNextUpcomingClass(
    classes: List<ScheduledClass>,
    today: CalendarDate
): ScheduledClass? =
    filterActiveScheduledClasses(classes)
        .mapNotNull { cls ->
            val date = resolveScheduledClassDate(cls) ?: return@mapNotNull null
            if (date < today) return@mapNotNull null
            cls to date
        }
        .sortedWith(
            compareBy<Pair<ScheduledClass, CalendarDate>> { it.second }
                .thenBy { parseStartTimeMinutes(it.first.timingLabel) }
                .thenBy { it.first.id }
        )
        .firstOrNull()
        ?.first

/**
 * Deterministic back-dismissal target shared by Android and iOS (#50).
 * Matches the documented priority order: rate sheet, course modal, article modal,
 * dialogs, drawer, then route back. (No call screen exists in this repository.)
 */
enum class BackDismissalTarget {
    RATE_SHEET,
    COURSE_MODAL,
    ARTICLE_MODAL,
    REPORT_DIALOG,
    PASSWORD_RESET_MODAL,
    DELETE_ACCOUNT_DIALOG,
    LANGUAGE_DIALOG,
    SETTINGS_DIALOG,
    HELP_DIALOG,
    POLICY_DIALOG,
    DRAWER,
    ROUTE_BACK,
    NONE
}

fun resolveBackDismissalTarget(
    hasRateSheet: Boolean,
    hasCourseModal: Boolean,
    hasArticleModal: Boolean,
    hasReportDialog: Boolean,
    hasPasswordResetModal: Boolean,
    hasDeleteAccountDialog: Boolean,
    hasLanguageDialog: Boolean,
    hasSettingsDialog: Boolean,
    hasHelpDialog: Boolean,
    hasPolicyDialog: Boolean,
    isDrawerOpen: Boolean,
    canNavigateBack: Boolean
): BackDismissalTarget = when {
    hasRateSheet -> BackDismissalTarget.RATE_SHEET
    hasCourseModal -> BackDismissalTarget.COURSE_MODAL
    hasArticleModal -> BackDismissalTarget.ARTICLE_MODAL
    hasReportDialog -> BackDismissalTarget.REPORT_DIALOG
    hasPasswordResetModal -> BackDismissalTarget.PASSWORD_RESET_MODAL
    hasDeleteAccountDialog -> BackDismissalTarget.DELETE_ACCOUNT_DIALOG
    hasLanguageDialog -> BackDismissalTarget.LANGUAGE_DIALOG
    hasSettingsDialog -> BackDismissalTarget.SETTINGS_DIALOG
    hasHelpDialog -> BackDismissalTarget.HELP_DIALOG
    hasPolicyDialog -> BackDismissalTarget.POLICY_DIALOG
    isDrawerOpen -> BackDismissalTarget.DRAWER
    canNavigateBack -> BackDismissalTarget.ROUTE_BACK
    else -> BackDismissalTarget.NONE
}
