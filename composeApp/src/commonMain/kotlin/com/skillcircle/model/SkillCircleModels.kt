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
    data class RequestSwap(val mentorId: String) : AppRoute
    data class Community(val initialCategory: String = "") : AppRoute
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
    val username: String = ""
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

enum class ScheduledClassStatus(val wireValue: String) {
    SCHEDULED("scheduled"),
    COMPLETED("completed"),
    CANCELLED("cancelled");

    companion object {
        fun fromWire(raw: String?): ScheduledClassStatus =
            when (raw?.trim()?.lowercase()) {
                "completed" -> COMPLETED
                "cancelled", "canceled" -> CANCELLED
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
    val completedAt: String? = null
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
    val level: String = "Intermediate"
)

data class UiNotification(
    val id: String,
    val title: String,
    val subtitle: String,
    val timeLabel: String,
    val isToday: Boolean,
    val unread: Boolean,
    val kind: String, // "swap", "accept", "clock", "star", "community", "wallet", "message"
    val threadId: String? = null,
    val swapTab: SwapTab? = null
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
    val joined: Boolean = false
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
    val resolved: Boolean = false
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
    return isSender && (newStatus == SwapStatus.ACCEPTED || newStatus == SwapStatus.DECLINED)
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

fun canAcceptOrDeclineSwap(
    currentUserId: String,
    swapSenderId: String,
    swapRecipientId: String?,
    status: SwapStatus
): Boolean =
    !swapRecipientId.isNullOrBlank() &&
        swapRecipientId == currentUserId &&
        swapSenderId != currentUserId &&
        (status == SwapStatus.PENDING || status == SwapStatus.SEEN)

fun canWithdrawPendingSwap(
    currentUserId: String,
    swapSenderId: String,
    status: SwapStatus
): Boolean =
    swapSenderId == currentUserId &&
        (status == SwapStatus.PENDING || status == SwapStatus.SEEN)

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
            (entry.status == SwapStatus.PENDING || entry.status == SwapStatus.SEEN) &&
                (entry.isSentByMe || entry.senderId?.trim()?.equals(uid, ignoreCase = true) == true)
        }
    ) {
        return SwapRequestGuard.ALREADY_PENDING
    }

    if (matchingSwaps.any { entry ->
            (entry.status == SwapStatus.PENDING || entry.status == SwapStatus.SEEN) &&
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

fun resolveScheduledClassStatus(rawStatus: String?, completedAt: String?): ScheduledClassStatus =
    if (!completedAt.isNullOrBlank()) {
        ScheduledClassStatus.COMPLETED
    } else {
        ScheduledClassStatus.fromWire(rawStatus)
    }

fun isActiveScheduledClass(cls: ScheduledClass): Boolean =
    cls.status == ScheduledClassStatus.SCHEDULED && cls.completedAt.isNullOrBlank()

fun extractCreditedClassIds(ledgerEntries: List<CreditLedgerEntry>): Set<String> =
    ledgerEntries
        .filter { it.entryType == CreditEntryType.CLASS_COMPLETED && it.referenceId.isNotBlank() }
        .mapTo(mutableSetOf()) { it.referenceId.trim() }

fun filterActiveScheduledClasses(
    syncedClasses: List<ScheduledClass>,
    creditedClassIds: Set<String> = emptySet(),
    completedClassIds: Set<String> = emptySet(),
    cancelledClassIds: Set<String> = emptySet()
): List<ScheduledClass> = syncedClasses.filter { cls ->
    isActiveScheduledClass(cls) &&
        cls.id !in creditedClassIds &&
        cls.id !in completedClassIds &&
        cls.id !in cancelledClassIds
}

enum class ClassCompletionGuard {
    ALLOW,
    IN_FLIGHT,
    ALREADY_COMPLETED,
    CANCELLED,
    AWAITING_PARTNER
}

fun evaluateClassCompletionGuard(
    scheduledClass: ScheduledClass,
    completedClassIds: Set<String>,
    cancelledClassIds: Set<String>,
    creditedClassIds: Set<String>,
    userConfirmedClassIds: Set<String>,
    inFlightClassIds: Set<String>
): ClassCompletionGuard = when {
    scheduledClass.id in inFlightClassIds -> ClassCompletionGuard.IN_FLIGHT
    scheduledClass.status == ScheduledClassStatus.CANCELLED ||
        scheduledClass.id in cancelledClassIds -> ClassCompletionGuard.CANCELLED
    !isActiveScheduledClass(scheduledClass) ||
        scheduledClass.id in completedClassIds ||
        scheduledClass.id in creditedClassIds -> ClassCompletionGuard.ALREADY_COMPLETED
    scheduledClass.partnerId != null &&
        scheduledClass.id in userConfirmedClassIds -> ClassCompletionGuard.AWAITING_PARTNER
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
