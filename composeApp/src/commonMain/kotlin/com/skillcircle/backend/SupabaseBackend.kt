package com.skillcircle.backend

import com.skillcircle.model.AppLinks
import com.skillcircle.model.AvailabilitySlot
import com.skillcircle.model.AvatarImageFormat
import com.skillcircle.model.normalizeAvailabilityMode
import com.skillcircle.model.PENDING_AUTH_EMAIL_STORAGE_KEY
import com.skillcircle.model.PUSH_TOKEN_STORAGE_KEY
import com.skillcircle.model.PUSH_TOKEN_USER_STORAGE_KEY
import com.skillcircle.model.SessionVerificationResult
import com.skillcircle.model.avatarStoragePath
import com.skillcircle.model.deduplicateCatalogItems
import com.skillcircle.model.extractRolesForUser
import com.skillcircle.model.formatEpochMillisAsIsoUtc
import com.skillcircle.model.DEFAULT_NOTIFICATIONS_ENABLED
import com.skillcircle.model.isAuthRejectionMessage
import com.skillcircle.model.isAuthRejectionStatusCode
import com.skillcircle.model.isClientAllowedHistoryStatus
import com.skillcircle.model.isDuplicateUsernameError
import com.skillcircle.model.isSelfSwapTarget
import com.skillcircle.model.matchesMemberSearchLiterally
import com.skillcircle.model.normalizeSearchPage
import com.skillcircle.model.normalizeSkillCategory
import com.skillcircle.model.normalizeSkillLevel
import com.skillcircle.model.normalizeTrustedRoles
import com.skillcircle.model.normalizeUsername
import com.skillcircle.model.SKILL_KIND_TEACH
import com.skillcircle.model.SKILL_KIND_WANT
import com.skillcircle.model.requireValidAvatarUpload
import com.skillcircle.model.resolveAccountDeletionErrorMessage
import com.skillcircle.model.resolveHasAdminRole
import com.skillcircle.platform.AppStorage
import com.skillcircle.platform.currentEpochMillis
import com.skillcircle.platform.loadSecureToken
import com.skillcircle.platform.removeSecureToken
import com.skillcircle.platform.saveSecureToken
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.NoSessionFoundException
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

enum class BackendStatus(val label: String) {
    DISCONNECTED("Offline"),
    CONNECTING("Syncing..."),
    CONNECTED("Synced"),
    ERROR("Sync paused")
}

data class SignUpOutcome(
    val userId: String?,
    val hasActiveSession: Boolean,
    val email: String
)

data class VerifiedAuthLinkSession(
    val userId: String,
    val email: String?,
    val session: UserSession
)

data class RemoteSnapshot(
    val profile: ProfileRow? = null,
    val mentors: List<MentorRow> = emptyList(),
    val courses: List<CourseRow> = emptyList(),
    val articles: List<ArticleRow> = emptyList(),
    val courseEnrollmentCounts: Map<String, Int> = emptyMap(),
    val courseProgressRows: List<CourseProgressRow> = emptyList(),
    val communities: List<CommunityRow> = emptyList(),
    val joinedCommunityIds: Set<String> = emptySet(),
    val swaps: List<SwapRequestRow> = emptyList(),
    val threads: List<ChatThreadRow> = emptyList(),
    val messages: List<ChatMessageRow> = emptyList(),
    val scheduledClasses: List<ScheduledClassRow> = emptyList(),
    val confirmedClassIds: Set<String> = emptySet(),
    val classCompletions: List<ClassCompletionRow> = emptyList(),
    val bookmarks: List<BookmarkRow> = emptyList(),
    val historyLogs: List<HistoryLogRow> = emptyList(),
    val creditLedger: List<CreditLedgerRow> = emptyList(),
    val joinedWorkshopIds: Set<String> = emptySet(),
    val waitlistedWorkshopIds: Set<String> = emptySet(),
    val workshops: List<WorkshopRow> = emptyList(),
    val members: List<MemberDirectoryRow> = emptyList(),
    val availability: List<AvailabilityRow> = emptyList(),
    val skillTaxonomy: List<SkillTaxonomyRow> = emptyList(),
    val userSkills: List<UserSkillRow> = emptyList(),
    val userSkillsLoaded: Boolean = false,
    val userRoles: Set<String> = emptySet(),
    val isBackendAdmin: Boolean = false
)

private val backendJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

/**
 * Persistent Supabase Auth session store backed by platform AppStorage
 * (SharedPreferences / NSUserDefaults / localStorage) so users stay logged in across restarts.
 */
internal object AppStorageSessionManager : SessionManager {
    private const val SESSION_STORAGE_KEY = "sb_auth_session_v1"

    override suspend fun saveSession(session: UserSession) {
        runCatching {
            val encoded = backendJson.encodeToString(UserSession.serializer(), session)
            saveSecureToken(SESSION_STORAGE_KEY, encoded)
            val uid = session.user?.id
            if (!uid.isNullOrBlank()) {
                AppStorage.putString("cached_uid", uid)
            }
        }
    }

    override suspend fun loadSession(): UserSession =
        loadStoredSessionSync() ?: throw NoSessionFoundException()

    override suspend fun loadSessionOrNull(): UserSession? = loadStoredSessionSync()

    override suspend fun deleteSession() {
        clearAllAuthCache()
    }

    fun loadStoredSessionSync(): UserSession? {
        val raw = loadSecureToken(SESSION_STORAGE_KEY).orEmpty()
        if (raw.isBlank()) return null
        return runCatching {
            backendJson.decodeFromString(UserSession.serializer(), raw)
        }.getOrNull()
    }

    fun hasStoredSession(): Boolean {
        val session = loadStoredSessionSync() ?: return false
        return (session.accessToken.isNotBlank() || session.refreshToken.isNotBlank()) &&
            !session.user?.id.isNullOrBlank()
    }

    fun persistedUserId(): String? =
        loadStoredSessionSync()?.user?.id?.takeIf { it.isNotBlank() }

    fun clearAllAuthCache(
        clearRememberedEmail: Boolean = false,
        clearLocalPreferences: Boolean = false
    ) {
        val sessionUid = loadStoredSessionSync()?.user?.id.orEmpty()
        val cachedUid = AppStorage.getString("cached_uid", "")
        removeSecureToken(SESSION_STORAGE_KEY)
        AppStorage.putString("cached_uid", "")
        AppStorage.putString("cached_profile_json", "")
        AppStorage.putBoolean("logged_in", false)
        AppStorage.putString("pending_signup_username", "")
        AppStorage.putString(PENDING_AUTH_EMAIL_STORAGE_KEY, "")
        if (sessionUid.isNotBlank()) {
            AppStorage.putString("cached_username_$sessionUid", "")
        }
        if (cachedUid.isNotBlank() && cachedUid != sessionUid) {
            AppStorage.putString("cached_username_$cachedUid", "")
        }
        if (clearLocalPreferences) {
            AppStorage.putBoolean("notifications_enabled", DEFAULT_NOTIFICATIONS_ENABLED)
            AppStorage.putInt("sb_row_seq", 100)
            AppStorage.putString(PUSH_TOKEN_STORAGE_KEY, "")
            AppStorage.putString(PUSH_TOKEN_USER_STORAGE_KEY, "")
        }
        if (clearRememberedEmail) {
            AppStorage.putBoolean("remember_pw", false)
            AppStorage.putString("remembered_email", "")
        }
    }
}

private const val AUTH_VERIFY_TIMEOUT_MS = 4500L
private const val PUBLIC_CATALOG_CACHE_KEY = "cached_public_catalog_v1"

class SupabaseBackend {
    private var client: SupabaseClient? = null
    private var activeUrl: String = ""
    private var activeKey: String = ""

    fun ensureClient(): SupabaseClient {
        if (!SupabaseConfig.isConfigured) {
            error("Account sync is unavailable.")
        }
        val url = SupabaseConfig.url
        val key = SupabaseConfig.anonKey
        val cached = client
        if (cached != null && activeUrl == url && activeKey == key) {
            return cached
        }
        val created = createSupabaseClient(
            supabaseUrl = url,
            supabaseKey = key
        ) {
            install(Auth) {
                sessionManager = AppStorageSessionManager
                autoLoadFromStorage = true
                autoSaveToStorage = true
                alwaysAutoRefresh = true
            }
            install(Postgrest)
            install(Realtime)
            install(Storage)
        }
        client = created
        activeUrl = url
        activeKey = key
        return created
    }

    fun resetClient() {
        client = null
        activeUrl = ""
        activeKey = ""
    }

    fun hasPersistedSession(): Boolean = AppStorageSessionManager.hasStoredSession()

    fun hasStaleAuthFlag(): Boolean =
        AppStorage.getBoolean("logged_in", false) ||
            AppStorage.getString("cached_uid", "").isNotBlank() ||
            AppStorage.getString("cached_profile_json", "").isNotBlank()

    fun clearAuthCache(
        clearRememberedEmail: Boolean = false,
        clearLocalPreferences: Boolean = false
    ) {
        AppStorageSessionManager.clearAllAuthCache(
            clearRememberedEmail = clearRememberedEmail,
            clearLocalPreferences = clearLocalPreferences
        )
    }

    fun isAuthRejectionError(err: Throwable): Boolean =
        (err is RestException && isAuthRejectionStatusCode(err.statusCode)) ||
            isAuthRejectionMessage(err.message)

    fun persistedUserId(): String? = AppStorageSessionManager.persistedUserId()

    fun cacheProfile(row: ProfileRow) {
        runCatching {
            AppStorage.putString("cached_profile_json", backendJson.encodeToString(ProfileRow.serializer(), row))
        }
    }

    fun loadCachedProfile(expectedUid: String? = null): ProfileRow? {
        if (!hasPersistedSession()) return null
        val raw = AppStorage.getString("cached_profile_json", "")
        if (raw.isBlank()) return null
        val row = runCatching { backendJson.decodeFromString(ProfileRow.serializer(), raw) }.getOrNull()
        return if (row != null && (expectedUid == null || row.id == expectedUid)) row else null
    }

    fun cachePublicCatalog(
        mentors: List<MentorRow>,
        courses: List<CourseRow>,
        communities: List<CommunityRow>,
        articles: List<ArticleRow> = emptyList(),
        cachedAtEpochMs: Long = currentEpochMillis()
    ) {
        val cleanMentors = deduplicateCatalogItems(mentors) { it.id }
        val cleanCourses = deduplicateCatalogItems(courses) { it.id }
        val cleanCommunities = deduplicateCatalogItems(communities) { it.id }
        val cleanArticles = deduplicateCatalogItems(articles.filter { it.isPublished }) { it.id }
        if (cleanMentors.isEmpty() && cleanCourses.isEmpty() && cleanCommunities.isEmpty() && cleanArticles.isEmpty()) return
        val payload = CachedPublicCatalog(
            mentors = cleanMentors,
            courses = cleanCourses,
            communities = cleanCommunities,
            articles = cleanArticles,
            cachedAtEpochMs = cachedAtEpochMs
        )
        runCatching {
            AppStorage.putString(
                PUBLIC_CATALOG_CACHE_KEY,
                backendJson.encodeToString(CachedPublicCatalog.serializer(), payload)
            )
        }
    }

    fun loadCachedPublicCatalog(): CachedPublicCatalog? {
        val raw = AppStorage.getString(PUBLIC_CATALOG_CACHE_KEY, "")
        if (raw.isBlank()) return null
        val decoded = runCatching {
            backendJson.decodeFromString(CachedPublicCatalog.serializer(), raw)
        }.getOrNull() ?: return null
        val cleanMentors = deduplicateCatalogItems(decoded.mentors) { it.id }
        val cleanCourses = deduplicateCatalogItems(decoded.courses) { it.id }
        val cleanCommunities = deduplicateCatalogItems(decoded.communities) { it.id }
        val cleanArticles = deduplicateCatalogItems(decoded.articles) { it.id }
        if (cleanMentors.isEmpty() && cleanCourses.isEmpty() && cleanCommunities.isEmpty() && cleanArticles.isEmpty()) {
            return null
        }
        return decoded.copy(
            mentors = cleanMentors,
            courses = cleanCourses,
            communities = cleanCommunities,
            articles = cleanArticles
        )
    }

    fun clearCachedPublicCatalog() {
        AppStorage.putString(PUBLIC_CATALOG_CACHE_KEY, "")
    }

    suspend fun verifySession(): SessionVerificationResult {
        if (!AppStorageSessionManager.hasStoredSession()) {
            val hadStaleState = hasStaleAuthFlag()
            if (hadStaleState) {
                clearAuthCache()
            }
            return if (hadStaleState) {
                SessionVerificationResult.ExpiredOrRevoked
            } else {
                SessionVerificationResult.NoSession
            }
        }

        val c = runCatching { ensureClient() }.getOrNull() ?: run {
            clearAuthCache()
            return SessionVerificationResult.RefreshFailed
        }

        val initialized = withTimeoutOrNull(AUTH_VERIFY_TIMEOUT_MS) {
            runCatching { c.auth.awaitInitialization() }.isSuccess
        } ?: false

        if (!initialized) {
            invalidateLocalSession()
            return SessionVerificationResult.RefreshFailed
        }

        return when (c.auth.sessionStatus.value) {
            is SessionStatus.NotAuthenticated -> {
                invalidateLocalSession()
                SessionVerificationResult.ExpiredOrRevoked
            }

            is SessionStatus.RefreshFailure -> {
                invalidateLocalSession()
                SessionVerificationResult.RefreshFailed
            }

            is SessionStatus.Authenticated -> {
                // Confirm token validity directly with Supabase Auth so revoked or expired tokens
                // cannot keep the user logged in from cached storage.
                val validatedUserResult = withTimeoutOrNull(AUTH_VERIFY_TIMEOUT_MS) {
                    runCatching { c.auth.retrieveUserForCurrentSession(updateSession = true) }
                }
                val validatedUid = validatedUserResult?.getOrNull()?.id
                if (!validatedUid.isNullOrBlank()) {
                    AppStorage.putString("cached_uid", validatedUid)
                    return SessionVerificationResult.Active(validatedUid)
                }

                val validationError = validatedUserResult?.exceptionOrNull()
                val shouldAttemptRefresh = validationError is RestException &&
                    (validationError.statusCode == 400 ||
                        validationError.statusCode == 401 ||
                        validationError.statusCode == 403 ||
                        isAuthRejectionMessage(validationError.message))
                if (shouldAttemptRefresh) {
                    val refreshResult = withTimeoutOrNull(AUTH_VERIFY_TIMEOUT_MS) {
                        runCatching { c.auth.refreshCurrentSession() }
                    }
                    if (refreshResult?.isSuccess == true) {
                        val refreshedUid = c.auth.currentUserOrNull()?.id
                            ?: c.auth.currentSessionOrNull()?.user?.id
                        if (!refreshedUid.isNullOrBlank()) {
                            AppStorage.putString("cached_uid", refreshedUid)
                            return SessionVerificationResult.Active(refreshedUid)
                        }
                    }
                    invalidateLocalSession()
                    return SessionVerificationResult.ExpiredOrRevoked
                }

                invalidateLocalSession()
                SessionVerificationResult.RefreshFailed
            }

            else -> {
                invalidateLocalSession()
                SessionVerificationResult.RefreshFailed
            }
        }
    }

    private suspend fun invalidateLocalSession() {
        val existing = client
        clearAuthCache()
        if (existing != null) {
            runCatching { existing.realtime.removeAllChannels() }
        }
        resetClient()
    }

    suspend fun currentUserId(): String? = when (val result = verifySession()) {
        is SessionVerificationResult.Active -> result.userId
        else -> null
    }

    fun currentAuthMetadataUsername(): String {
        val meta = runCatching { ensureClient().auth.currentUserOrNull()?.userMetadata }.getOrNull()
        val raw = meta?.get("username")?.jsonPrimitive?.contentOrNull.orEmpty()
        return normalizeUsername(raw)
    }

    suspend fun updateAuthUserMetadata(
        firstName: String? = null,
        lastName: String? = null,
        username: String? = null
    ): Result<Unit> = runCatching {
        val c = ensureClient()
        c.auth.updateUser {
            data {
                if (firstName != null) put("first_name", firstName.trim())
                if (lastName != null) put("last_name", lastName.trim())
                if (username != null) put("username", normalizeUsername(username))
            }
        }
    }

    suspend fun signIn(emailInput: String, passwordInput: String): Result<String> = runCatching {
        val c = ensureClient()
        c.auth.signInWith(Email) {
            email = emailInput.trim()
            password = passwordInput
        }
        val uid = c.auth.currentUserOrNull()?.id ?: c.auth.currentSessionOrNull()?.user?.id
            ?: error("Signed in, but user session ID is unavailable")
        AppStorage.putString("cached_uid", uid)
        uid
    }

    suspend fun signUp(
        emailInput: String,
        passwordInput: String,
        firstName: String,
        lastName: String,
        username: String
    ): Result<SignUpOutcome> = runCatching {
        val c = ensureClient()
        val cleanedEmail = emailInput.trim()
        val cleanedUsername = normalizeUsername(username)
        val createdUser = c.auth.signUpWith(Email, redirectUrl = AppLinks.AUTH_REDIRECT_URL) {
            email = cleanedEmail
            password = passwordInput
            data = buildJsonObject {
                put("first_name", firstName.trim())
                put("last_name", lastName.trim())
                if (cleanedUsername.isNotBlank()) {
                    put("username", cleanedUsername)
                }
            }
        }
        val sessionUid = c.auth.currentUserOrNull()?.id ?: c.auth.currentSessionOrNull()?.user?.id
        if (!sessionUid.isNullOrBlank()) {
            AppStorage.putString("cached_uid", sessionUid)
        }
        SignUpOutcome(
            userId = sessionUid ?: createdUser?.id,
            hasActiveSession = sessionUid != null,
            email = cleanedEmail
        )
    }

    suspend fun resetPassword(emailInput: String): Result<Unit> = runCatching {
        val c = ensureClient()
        c.auth.resetPasswordForEmail(
            email = emailInput.trim(),
            redirectUrl = AppLinks.AUTH_REDIRECT_URL
        )
    }

    suspend fun signOut(): Result<Unit> = runCatching {
        AppStorageSessionManager.clearAllAuthCache()
        try {
            val c = ensureClient()
            c.auth.signOut()
        } finally {
            resetClient()
        }
    }

    suspend fun fetchPublicMentors(): List<MentorRow> = fetchPublicMentors(ensureClient())

    private suspend fun fetchPublicMentors(c: SupabaseClient): List<MentorRow> {
        val safeColumns = Columns.list(*PUBLIC_MENTOR_COLUMNS.toTypedArray())
        return runCatching {
            c.postgrest["mentors_public"].select(columns = safeColumns).decodeList<MentorRow>()
        }.recoverCatching { err ->
            if (isMissingRelationError(err)) {
                c.postgrest["mentors"].select(columns = safeColumns).decodeList<MentorRow>()
            } else {
                throw err
            }
        }.getOrThrow()
    }

    /**
     * Fetches private mentor contact details exclusively via the authenticated
     * `get_mentor_contact` RPC, which enforces an accepted swap or explicit consent.
     * Unauthenticated callers fail closed without exposing contact columns.
     */
    suspend fun fetchAcceptedMentorContact(mentorId: String): Result<MentorContactRow?> = runCatching {
        val cleaned = mentorId.trim()
        require(cleaned.isNotEmpty()) { "mentorId must not be blank" }
        val c = ensureClient()
        require(c.auth.currentUserOrNull() != null) {
            "Sign in with an accepted swap to view mentor contact details"
        }
        c.postgrest.rpc(
            "get_mentor_contact",
            buildJsonObject { put("p_mentor_id", cleaned) }
        ).decodeList<MentorContactRow>().firstOrNull()
    }

    suspend fun fetchRemoteSnapshot(userId: String?): Result<RemoteSnapshot> = runCatching {
        val c = ensureClient()
        val mentors = deduplicateCatalogItems(fetchPublicMentors(c)) { it.id }
        val courses = deduplicateCatalogItems(
            c.postgrest["courses"].select().decodeList<CourseRow>()
        ) { it.id }
        val articles = deduplicateCatalogItems(
            runCatching { fetchArticles() }.getOrDefault(emptyList())
        ) { it.id }
        val courseEnrollmentCounts = runCatching { fetchCourseEnrollmentCounts() }.getOrDefault(emptyMap())
        val communities = deduplicateCatalogItems(
            c.postgrest["communities"].select().decodeList<CommunityRow>()
        ) { it.id }
        val members = deduplicateCatalogItems(
            runCatching { searchMembers("") }.getOrDefault(emptyList())
        ) { it.id }
        val skillTaxonomy = deduplicateCatalogItems(
            runCatching { fetchSkillTaxonomy() }.getOrDefault(emptyList())
        ) { it.id }
        val workshops = deduplicateCatalogItems(
            runCatching { fetchWorkshops() }.getOrDefault(emptyList())
        ) { it.id }

        val snapshot = if (userId == null) {
            RemoteSnapshot(
                mentors = mentors,
                courses = courses,
                articles = articles,
                courseEnrollmentCounts = courseEnrollmentCounts,
                communities = communities,
                workshops = workshops,
                members = members,
                skillTaxonomy = skillTaxonomy
            )
        } else {
            val profile = fetchProfile(userId)

            val memberships = c.postgrest["community_members"].select {
                filter { eq("user_id", userId) }
            }.decodeList<CommunityMemberRow>()

            val swaps = fetchSwapRequests(userId)

            val threads = fetchChatThreads(userId)
            val messages = fetchChatMessages(userId, threads.map { it.id })

            val classes = fetchScheduledClasses(userId)
            val classCompletions = runCatching { fetchClassCompletions(userId) }.getOrDefault(emptyList())
            val confirmedClassIds = classCompletions
                .filter { it.userId == userId }
                .mapTo(mutableSetOf()) { it.classId }

            val bookmarks = c.postgrest["bookmarks"].select {
                filter { eq("user_id", userId) }
            }.decodeList<BookmarkRow>()

            val history = fetchHistoryLogs(userId)
            val creditLedger = runCatching { fetchCreditLedger(userId) }.getOrDefault(emptyList())
            val joinedWorkshops = runCatching { fetchJoinedWorkshopIds(userId) }.getOrDefault(emptySet())
            val waitlistedWorkshops = runCatching { fetchWaitlistedWorkshopIds(userId) }.getOrDefault(emptySet())
            val availability = runCatching { fetchAvailability(userId) }.getOrDefault(emptyList())
            val courseProgressRows = runCatching { fetchCourseProgressRows(userId) }.getOrDefault(emptyList())
            val userSkillsResult = fetchUserSkillsResult(userId)
            val userSkills = userSkillsResult.getOrDefault(emptyList())
            val userSkillsLoaded = userSkillsResult.isSuccess
            val (userRoles, isBackendAdmin) = fetchUserRoleStatus(userId)

            RemoteSnapshot(
                profile = profile,
                mentors = mentors,
                courses = courses,
                articles = articles,
                courseEnrollmentCounts = courseEnrollmentCounts,
                courseProgressRows = courseProgressRows,
                communities = communities,
                joinedCommunityIds = memberships.map { it.communityId }.toSet(),
                swaps = swaps,
                threads = threads,
                messages = messages,
                scheduledClasses = classes,
                confirmedClassIds = confirmedClassIds,
                classCompletions = classCompletions,
                bookmarks = bookmarks,
                historyLogs = history,
                creditLedger = creditLedger,
                joinedWorkshopIds = joinedWorkshops,
                waitlistedWorkshopIds = waitlistedWorkshops,
                workshops = workshops,
                members = members,
                availability = availability,
                skillTaxonomy = skillTaxonomy,
                userSkills = userSkills,
                userSkillsLoaded = userSkillsLoaded,
                userRoles = userRoles,
                isBackendAdmin = isBackendAdmin
            )
        }
        cachePublicCatalog(
            mentors = snapshot.mentors,
            courses = snapshot.courses.filter { it.isPublished },
            communities = snapshot.communities,
            articles = snapshot.articles.filter { it.isPublished }
        )
        snapshot
    }

    /**
     * Fetches the authenticated user's authoritative role status from the backend.
     * Calls `get_current_user_roles()` (which checks `public.user_roles` and server-controlled
     * JWT `app_metadata`), falls back to reading `public.user_roles` directly, and fails closed
     * (`false`) on any error. Never reads `user_metadata`, email text, or editable profile fields.
     */
    suspend fun fetchUserRoleStatus(userId: String): Pair<Set<String>, Boolean> {
        val c = runCatching { ensureClient() }.getOrNull() ?: return emptySet<String>() to false
        val viaRpc = runCatching {
            c.postgrest.rpc("get_current_user_roles").decodeAs<AdminRoleRpcResult>()
        }.getOrNull()
        if (viaRpc != null) {
            val normalizedRoles = normalizeTrustedRoles(viaRpc.roles)
            val resolvedAdmin = resolveHasAdminRole(
                currentUserId = userId,
                backendRoles = normalizedRoles,
                rpcIsAdmin = viaRpc.isAdmin
            )
            return normalizedRoles to resolvedAdmin
        }

        val tableRoles = runCatching {
            c.postgrest["user_roles"].select {
                filter { eq("user_id", userId) }
            }.decodeList<UserRoleRow>()
        }.getOrNull() ?: return emptySet<String>() to false

        val normalizedRoles = extractRolesForUser(
            currentUserId = userId,
            roleAssignments = tableRoles.map { it.userId to it.role }
        )
        val resolvedAdmin = resolveHasAdminRole(
            currentUserId = userId,
            backendRoles = normalizedRoles
        )
        return normalizedRoles to resolvedAdmin
    }

    suspend fun fetchProfile(userId: String): ProfileRow? {
        val c = ensureClient()
        return c.postgrest["profiles"].select {
            filter { eq("id", userId) }
        }.decodeSingleOrNull<ProfileRow>()
    }

    suspend fun upsertProfile(payload: ProfileUpdatePayload): Result<Unit> = runCatching {
        val c = ensureClient()
        val payloadJson = sanitizeProfileWritePayload(
            backendJson.encodeToJsonElement(ProfileUpdatePayload.serializer(), payload).jsonObject
        )
        runCatching {
            c.postgrest["profiles"].upsert(payloadJson) {
                onConflict = "id"
            }
        }.recoverCatching { err ->
            val msg = err.message.orEmpty()
            if (!isDuplicateUsernameError(msg) &&
                msg.contains("username", ignoreCase = true) &&
                (msg.contains("PGRST204") || msg.contains("column", ignoreCase = true) || msg.contains("42703"))
            ) {
                val legacyPayload: JsonObject = buildJsonObject {
                    payloadJson.forEach { (k, v) ->
                        if (k != "username") put(k, v)
                    }
                }
                c.postgrest["profiles"].upsert(legacyPayload) {
                    onConflict = "id"
                }
            } else {
                throw err
            }
        }.getOrThrow()
    }

    /**
     * Checks with the backend whether [username] is currently unused by another member.
     * Fails with [Result.failure] on network/RPC error so callers never treat an offline
     * check as confirmed available. Authoritative uniqueness is still enforced by the
     * unique index on `public.profiles` during [upsertProfile].
     */
    suspend fun checkUsernameAvailability(
        username: String,
        currentUserId: String?
    ): Result<Boolean> = runCatching {
        val clean = normalizeUsername(username)
        require(clean.isNotBlank()) { "Username must not be blank." }
        val c = ensureClient()
        val matches = c.postgrest.rpc(
            "search_members",
            buildJsonObject { put("search_query", clean) }
        ).decodeList<MemberDirectoryRow>()
        matches.none { row ->
            normalizeUsername(row.username) == clean &&
                (currentUserId.isNullOrBlank() || !row.id.equals(currentUserId, ignoreCase = true))
        }
    }

    suspend fun searchMembers(
        query: String,
        limit: Int = 25,
        offset: Int = 0
    ): List<MemberDirectoryRow> {
        val c = runCatching { ensureClient() }.getOrNull() ?: return emptyList()
        val cleaned = query.trim()
        val (safeLimit, safeOffset) = normalizeSearchPage(limit, offset)
        return runCatching {
            c.postgrest.rpc(
                "search_members",
                buildJsonObject {
                    put("search_query", cleaned)
                    put("page_limit", safeLimit)
                    put("page_offset", safeOffset)
                }
            ).decodeList<MemberDirectoryRow>()
        }.getOrElse { err ->
            if (err is CancellationException) throw err
            // Backward-compatibility retry only for older 1-arg RPC signature; never fall back to raw profiles table.
            if (!isMissingFunctionError(err)) return emptyList()
            val stripped = cleaned.trimStart('@')
            val legacyQuery = if (stripped.isEmpty()) cleaned else stripped
            val legacyRows = runCatching {
                c.postgrest.rpc(
                    "search_members",
                    buildJsonObject { put("search_query", legacyQuery) }
                ).decodeList<MemberDirectoryRow>()
            }.onFailure { legacyErr ->
                if (legacyErr is CancellationException) throw legacyErr
            }.getOrDefault(emptyList())
            val filtered = legacyRows.filter { row ->
                matchesMemberSearchLiterally(
                    username = row.username,
                    firstName = row.firstName,
                    lastName = row.lastName,
                    occupation = row.occupation,
                    skillOwned = row.skillOwned,
                    rawQuery = cleaned,
                    skillNames = row.teachSkills.map { it.name },
                    skillCategories = row.teachSkills.map { it.category }
                )
            }
            if (safeOffset >= filtered.size) emptyList()
            else filtered.drop(safeOffset).take(safeLimit)
        }
    }

    suspend fun uploadAvatar(userId: String, slot: Int, bytes: ByteArray): Result<String> = runCatching {
        val cleanUserId = userId.trim()
        require(cleanUserId.isNotEmpty()) { "Missing user ID for avatar upload." }
        require(slot in 1..2) { "Invalid avatar slot." }
        val format = requireValidAvatarUpload(bytes)
        val c = ensureClient()
        val path = avatarStoragePath(cleanUserId, slot, format)
        val mimeContentType = when (format) {
            AvatarImageFormat.JPEG -> ContentType.Image.JPEG
            AvatarImageFormat.PNG -> ContentType.Image.PNG
            AvatarImageFormat.WEBP -> ContentType("image", "webp")
        }
        c.storage.from("avatars").upload(path, bytes) {
            upsert = true
            contentType = mimeContentType
        }
        c.storage.from("avatars").publicUrl(path)
    }

    suspend fun fetchSwapRequests(userId: String): List<SwapRequestRow> {
        val c = ensureClient()
        val fetched = runCatching {
            c.postgrest["swap_requests"].select {
                filter {
                    or {
                        eq("sender_id", userId)
                        eq("user_id", userId)
                        eq("recipient_id", userId)
                    }
                }
            }.decodeList<SwapRequestRow>()
        }.recoverCatching { err ->
            if (isMissingColumnError(err)) {
                runCatching {
                    c.postgrest["swap_requests"].select {
                        filter {
                            or {
                                eq("user_id", userId)
                                eq("recipient_id", userId)
                            }
                        }
                    }.decodeList<SwapRequestRow>()
                }.recoverCatching { legacyErr ->
                    if (isMissingColumnError(legacyErr)) {
                        c.postgrest["swap_requests"].select {
                            filter { eq("user_id", userId) }
                        }.decodeList<SwapRequestRow>()
                    } else {
                        throw legacyErr
                    }
                }.getOrThrow()
            } else {
                throw err
            }
        }.getOrThrow()
        return fetched.sortedWith(
            compareByDescending<SwapRequestRow> { it.updatedAt ?: it.createdAt.orEmpty() }
                .thenBy { it.id }
        )
    }

    suspend fun upsertSwap(row: SwapRequestRow): Result<Unit> = runCatching {
        val normalized = row.copy(senderId = row.effectiveSenderId)
        if (isSelfSwapTarget(normalized.effectiveSenderId, normalized.mentorId, normalized.recipientId) ||
            isSelfSwapTarget(normalized.userId, normalized.mentorId, normalized.recipientId)
        ) {
            throw IllegalArgumentException("You cannot send a swap request to yourself")
        }
        val c = ensureClient()
        val fullJson = backendJson.encodeToJsonElement(SwapRequestRow.serializer(), normalized).jsonObject
        val payload = encodeWithoutNulls(fullJson)
        runCatching {
            c.postgrest["swap_requests"].upsert(payload)
        }.recoverCatching { err ->
            if (isMissingColumnError(err)) {
                val noTimestampPayload = encodeWithoutNulls(
                    fullJson,
                    dropKeys = setOf(
                        "proposed_start_at",
                        "expires_at",
                        "counter_proposed_time",
                        "counter_proposed_start_at",
                        "counter_message",
                        "counter_proposed_by"
                    )
                )
                runCatching {
                    c.postgrest["swap_requests"].upsert(noTimestampPayload)
                }.recoverCatching { missingMidErr ->
                    if (isMissingColumnError(missingMidErr)) {
                        val intermediatePayload = encodeWithoutNulls(
                            fullJson,
                            dropKeys = setOf(
                                "sender_id",
                                "teach_skill",
                                "learn_skill",
                                "proposed_time",
                                "mode",
                                "message",
                                "proposed_start_at",
                                "expires_at",
                                "counter_proposed_time",
                                "counter_proposed_start_at",
                                "counter_message",
                                "counter_proposed_by"
                            )
                        )
                        runCatching {
                            c.postgrest["swap_requests"].upsert(intermediatePayload)
                        }.recoverCatching { legacyErr ->
                            if (isMissingColumnError(legacyErr)) {
                                val legacyPayload = encodeWithoutNulls(
                                    fullJson,
                                    dropKeys = setOf(
                                        "sender_id",
                                        "recipient_id",
                                        "sender_name",
                                        "recipient_name",
                                        "teach_skill",
                                        "learn_skill",
                                        "proposed_time",
                                        "mode",
                                        "message",
                                        "proposed_start_at",
                                        "expires_at",
                                        "counter_proposed_time",
                                        "counter_proposed_start_at",
                                        "counter_message",
                                        "counter_proposed_by",
                                        "created_at",
                                        "updated_at"
                                    )
                                )
                                c.postgrest["swap_requests"].upsert(legacyPayload)
                            } else {
                                throw legacyErr
                            }
                        }.getOrThrow()
                    } else {
                        throw missingMidErr
                    }
                }.getOrThrow()
            } else {
                throw err
            }
        }.getOrThrow()
    }

    suspend fun updateSwapStatus(swapId: String, status: String): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest["swap_requests"].update({
            set("status", status)
        }) {
            filter { eq("id", swapId) }
        }
    }

    suspend fun deleteSwap(swapId: String): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest["swap_requests"].delete {
            filter { eq("id", swapId) }
        }
    }

    fun decodeSwapAction(action: PostgresAction): SwapRequestRow? = when (action) {
        is PostgresAction.Insert -> runCatching {
            backendJson.decodeFromJsonElement(SwapRequestRow.serializer(), action.record)
        }.getOrNull()
        is PostgresAction.Update -> runCatching {
            backendJson.decodeFromJsonElement(SwapRequestRow.serializer(), action.record)
        }.getOrNull()
        else -> null
    }

    fun decodeDeletedSwapId(action: PostgresAction): String? = when (action) {
        is PostgresAction.Delete -> action.oldRecord["id"]?.jsonPrimitive?.contentOrNull
        else -> null
    }

    suspend fun setCommunityMembership(userId: String, communityId: String, joined: Boolean): Result<Unit> =
        runCatching {
            val c = ensureClient()
            if (joined) {
                c.postgrest["community_members"].upsert(
                    CommunityMemberRow(communityId = communityId, userId = userId, status = "joined")
                )
            } else {
                c.postgrest["community_members"].delete {
                    filter {
                        eq("community_id", communityId)
                        eq("user_id", userId)
                    }
                }
            }
        }

    suspend fun insertCommunity(row: CommunityRow): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest["communities"].insert(row)
    }

    suspend fun setBookmark(userId: String, itemType: String, itemId: String, saved: Boolean): Result<Unit> =
        runCatching {
            val c = ensureClient()
            if (saved) {
                c.postgrest["bookmarks"].upsert(
                    BookmarkRow(userId = userId, itemType = itemType, itemId = itemId)
                )
            } else {
                c.postgrest["bookmarks"].delete {
                    filter {
                        eq("user_id", userId)
                        eq("item_type", itemType)
                        eq("item_id", itemId)
                    }
                }
            }
        }

    private fun isMissingRelationError(err: Throwable): Boolean {
        val msg = err.message.orEmpty()
        return msg.contains("PGRST205", ignoreCase = true) ||
            msg.contains("42P01", ignoreCase = true) ||
            msg.contains("does not exist", ignoreCase = true) ||
            (msg.contains("relation", ignoreCase = true) && msg.contains("not found", ignoreCase = true)) ||
            (msg.contains("table", ignoreCase = true) && msg.contains("schema cache", ignoreCase = true))
    }

    private fun isMissingColumnError(err: Throwable): Boolean {
        val msg = err.message.orEmpty()
        return msg.contains("PGRST204", ignoreCase = true) ||
            msg.contains("42703", ignoreCase = true) ||
            msg.contains("does not exist", ignoreCase = true) ||
            (msg.contains("column", ignoreCase = true) && msg.contains("schema cache", ignoreCase = true))
    }

    private fun isMissingFunctionError(err: Throwable): Boolean {
        val msg = err.message.orEmpty()
        return msg.contains("PGRST202", ignoreCase = true) ||
            msg.contains("42883", ignoreCase = true) ||
            (msg.contains("function", ignoreCase = true) &&
                (msg.contains("not found", ignoreCase = true) ||
                    msg.contains("does not exist", ignoreCase = true) ||
                    msg.contains("schema cache", ignoreCase = true)))
    }

    private fun encodeWithoutNulls(jsonObject: JsonObject, dropKeys: Set<String> = emptySet()): JsonObject =
        buildJsonObject {
            jsonObject.forEach { (k, v) ->
                if (k !in dropKeys && v !is JsonNull) {
                    put(k, v)
                }
            }
        }

    suspend fun fetchChatThreads(userId: String): List<ChatThreadRow> {
        val c = ensureClient()
        val fetched = runCatching {
            c.postgrest["chat_threads"].select {
                filter {
                    or {
                        eq("user_id", userId)
                        eq("peer_id", userId)
                    }
                }
            }.decodeList<ChatThreadRow>()
        }.recoverCatching { err ->
            if (isMissingColumnError(err)) {
                c.postgrest["chat_threads"].select {
                    filter { eq("user_id", userId) }
                }.decodeList<ChatThreadRow>()
            } else {
                throw err
            }
        }.getOrThrow()
        return fetched.sortedByDescending { it.updatedAt.orEmpty() }
    }

    suspend fun fetchChatMessages(userId: String, threadIds: List<String>): List<ChatMessageRow> {
        val c = ensureClient()
        val fetched = if (threadIds.isNotEmpty()) {
            runCatching {
                c.postgrest["chat_messages"].select {
                    filter { isIn("thread_id", threadIds) }
                }.decodeList<ChatMessageRow>()
            }.recoverCatching { err ->
                if (isMissingColumnError(err)) {
                    c.postgrest["chat_messages"].select {
                        filter { eq("user_id", userId) }
                    }.decodeList<ChatMessageRow>()
                } else {
                    throw err
                }
            }.getOrThrow()
        } else {
            runCatching {
                c.postgrest["chat_messages"].select {
                    filter {
                        or {
                            eq("user_id", userId)
                            eq("sender_id", userId)
                            eq("recipient_id", userId)
                        }
                    }
                }.decodeList<ChatMessageRow>()
            }.recoverCatching { err ->
                if (isMissingColumnError(err)) {
                    c.postgrest["chat_messages"].select {
                        filter { eq("user_id", userId) }
                    }.decodeList<ChatMessageRow>()
                } else {
                    throw err
                }
            }.getOrThrow()
        }
        return fetched.sortedWith(
            compareBy<ChatMessageRow> { it.createdAt.orEmpty().ifBlank { "9999" } }
                .thenBy { it.id }
        )
    }

    suspend fun fetchChatSnapshot(userId: String): Result<Pair<List<ChatThreadRow>, List<ChatMessageRow>>> =
        runCatching {
            val threads = fetchChatThreads(userId)
            val messages = fetchChatMessages(userId, threads.map { it.id })
            threads to messages
        }

    suspend fun ensureChatThread(row: ChatThreadRow): Result<Unit> = runCatching {
        val c = ensureClient()
        val fullJson = backendJson.encodeToJsonElement(ChatThreadRow.serializer(), row).jsonObject
        val payload = encodeWithoutNulls(fullJson)
        runCatching {
            c.postgrest["chat_threads"].upsert(payload) {
                onConflict = "id"
                ignoreDuplicates = true
            }
        }.recoverCatching { err ->
            if (isMissingColumnError(err)) {
                val legacyPayload = encodeWithoutNulls(
                    fullJson,
                    dropKeys = setOf("peer_id", "creator_name", "peer_name", "user_unread", "peer_unread")
                )
                c.postgrest["chat_threads"].upsert(legacyPayload) {
                    onConflict = "id"
                    ignoreDuplicates = true
                }
            } else {
                throw err
            }
        }.getOrThrow()
    }

    suspend fun upsertChatThread(row: ChatThreadRow): Result<Unit> = ensureChatThread(row)

    suspend fun updateChatThreadAfterMessage(
        threadId: String,
        senderId: String,
        threadCreatorId: String?,
        threadPeerId: String?,
        preview: String,
        timeLabel: String
    ): Result<Unit> = runCatching {
        val c = ensureClient()
        val isCreatorSending = threadCreatorId == null || senderId == threadCreatorId
        val nextUserUnread = if (threadPeerId == null) false else !isCreatorSending
        val nextPeerUnread = if (threadPeerId == null) false else isCreatorSending
        val nextHasUnread = threadPeerId != null
        runCatching {
            c.postgrest["chat_threads"].update({
                set("subtitle_preview", preview)
                set("time_label", timeLabel)
                set("user_unread", nextUserUnread)
                set("peer_unread", nextPeerUnread)
                set("has_unread", nextHasUnread)
            }) {
                filter { eq("id", threadId) }
            }
        }.recoverCatching { err ->
            if (isMissingColumnError(err)) {
                c.postgrest["chat_threads"].update({
                    set("subtitle_preview", preview)
                    set("time_label", timeLabel)
                    set("has_unread", false)
                }) {
                    filter { eq("id", threadId) }
                }
            } else {
                throw err
            }
        }.getOrThrow()
    }

    suspend fun markThreadRead(
        threadId: String,
        userId: String,
        threadCreatorId: String?,
        threadPeerId: String?
    ): Result<Unit> = runCatching {
        val c = ensureClient()
        runCatching {
            c.postgrest["chat_threads"].update({
                if (threadPeerId == null) {
                    set("user_unread", false)
                    set("has_unread", false)
                } else if (userId == threadCreatorId) {
                    set("user_unread", false)
                } else if (userId == threadPeerId) {
                    set("peer_unread", false)
                } else {
                    set("has_unread", false)
                }
            }) {
                filter { eq("id", threadId) }
            }
        }.recoverCatching { err ->
            if (isMissingColumnError(err)) {
                c.postgrest["chat_threads"].update({
                    set("has_unread", false)
                }) {
                    filter { eq("id", threadId) }
                }
            } else {
                throw err
            }
        }.getOrThrow()
    }

    suspend fun markAllThreadsRead(userId: String): Result<Unit> = runCatching {
        val c = ensureClient()
        runCatching {
            c.postgrest["chat_threads"].update({
                set("user_unread", false)
            }) {
                filter { eq("user_id", userId) }
            }
            c.postgrest["chat_threads"].update({
                set("has_unread", false)
            }) {
                filter {
                    eq("user_id", userId)
                    exact("peer_id", null)
                }
            }
            c.postgrest["chat_threads"].update({
                set("peer_unread", false)
            }) {
                filter { eq("peer_id", userId) }
            }
        }.recoverCatching { err ->
            if (isMissingColumnError(err)) {
                c.postgrest["chat_threads"].update({
                    set("has_unread", false)
                }) {
                    filter { eq("user_id", userId) }
                }
            } else {
                throw err
            }
        }.getOrThrow()
    }

    suspend fun acceptScheduleInvite(
        messageId: String,
        monthName: String? = null,
        dayOfMonth: Int? = null,
        year: Int? = null,
        timingLabel: String? = null,
        totalDays: Int? = null,
        gapDays: Int? = null,
        note: String? = null,
        partnerName: String? = null,
        topic: String? = null
    ): Result<AcceptScheduleInviteRpcResult> = runCatching {
        val c = ensureClient()
        c.postgrest.rpc(
            "accept_schedule_invite",
            buildJsonObject {
                put("p_message_id", messageId.trim())
                monthName?.takeIf { it.isNotBlank() }?.let { put("p_month_name", it.trim()) }
                dayOfMonth?.let { put("p_day_of_month", it) }
                year?.let { put("p_year", it) }
                timingLabel?.takeIf { it.isNotBlank() }?.let { put("p_timing_label", it.trim()) }
                totalDays?.let { put("p_total_days", it) }
                gapDays?.let { put("p_gap_days", it) }
                note?.takeIf { it.isNotBlank() }?.let { put("p_note", it.trim()) }
                partnerName?.takeIf { it.isNotBlank() }?.let { put("p_partner_name", it.trim()) }
                topic?.takeIf { it.isNotBlank() }?.let { put("p_topic", it.trim()) }
            }
        ).decodeAs<AcceptScheduleInviteRpcResult>()
    }

    suspend fun upsertChatMessage(row: ChatMessageRow): Result<Unit> = runCatching {
        val c = ensureClient()
        val fullJson = backendJson.encodeToJsonElement(ChatMessageRow.serializer(), row).jsonObject
        val payload = encodeWithoutNulls(
            fullJson,
            dropKeys = setOf("schedule_invite_accepted_by", "schedule_invite_accepted_at", "scheduled_class_id")
        )
        runCatching {
            c.postgrest["chat_messages"].upsert(payload) {
                onConflict = "id"
                ignoreDuplicates = true
            }
        }.recoverCatching { err ->
            if (isMissingColumnError(err)) {
                val noScheduleMetaPayload = encodeWithoutNulls(
                    fullJson,
                    dropKeys = setOf(
                        "schedule_invite_accepted_by",
                        "schedule_invite_accepted_at",
                        "scheduled_class_id",
                        "schedule_month_name",
                        "schedule_day_of_month",
                        "schedule_year",
                        "schedule_timing_label",
                        "schedule_total_days",
                        "schedule_gap_days",
                        "schedule_note",
                        "schedule_topic"
                    )
                )
                runCatching {
                    c.postgrest["chat_messages"].upsert(noScheduleMetaPayload) {
                        onConflict = "id"
                        ignoreDuplicates = true
                    }
                }.recoverCatching { legacyErr ->
                    if (isMissingColumnError(legacyErr)) {
                        val legacyPayload = encodeWithoutNulls(
                            noScheduleMetaPayload,
                            dropKeys = setOf("sender_id", "recipient_id", "sender_name")
                        )
                        c.postgrest["chat_messages"].upsert(legacyPayload) {
                            onConflict = "id"
                            ignoreDuplicates = true
                        }
                    } else {
                        throw legacyErr
                    }
                }.getOrThrow()
            } else {
                throw err
            }
        }.getOrThrow()
    }

    fun decodeMessageAction(action: PostgresAction): ChatMessageRow? = when (action) {
        is PostgresAction.Insert -> runCatching {
            backendJson.decodeFromJsonElement(ChatMessageRow.serializer(), action.record)
        }.getOrNull()
        is PostgresAction.Update -> runCatching {
            backendJson.decodeFromJsonElement(ChatMessageRow.serializer(), action.record)
        }.getOrNull()
        else -> null
    }

    fun decodeThreadAction(action: PostgresAction): ChatThreadRow? = when (action) {
        is PostgresAction.Insert -> runCatching {
            backendJson.decodeFromJsonElement(ChatThreadRow.serializer(), action.record)
        }.getOrNull()
        is PostgresAction.Update -> runCatching {
            backendJson.decodeFromJsonElement(ChatThreadRow.serializer(), action.record)
        }.getOrNull()
        else -> null
    }

    fun decodeScheduledClassAction(action: PostgresAction): ScheduledClassRow? = when (action) {
        is PostgresAction.Insert -> runCatching {
            backendJson.decodeFromJsonElement(ScheduledClassRow.serializer(), action.record)
        }.getOrNull()
        is PostgresAction.Update -> runCatching {
            backendJson.decodeFromJsonElement(ScheduledClassRow.serializer(), action.record)
        }.getOrNull()
        else -> null
    }

    suspend fun fetchScheduledClasses(userId: String): List<ScheduledClassRow> {
        val c = ensureClient()
        return runCatching {
            c.postgrest["scheduled_classes"].select {
                filter {
                    or {
                        eq("user_id", userId)
                        eq("partner_id", userId)
                    }
                }
            }.decodeList<ScheduledClassRow>()
        }.recoverCatching { err ->
            if (isMissingColumnError(err)) {
                c.postgrest["scheduled_classes"].select {
                    filter { eq("user_id", userId) }
                }.decodeList<ScheduledClassRow>()
            } else {
                throw err
            }
        }.getOrThrow()
    }

    suspend fun upsertScheduledClass(row: ScheduledClassRow): Result<Unit> = runCatching {
        val c = ensureClient()
        val normalized = row.copy(status = "scheduled")
        val fullJson = backendJson.encodeToJsonElement(ScheduledClassRow.serializer(), normalized).jsonObject
        val payload = encodeWithoutNulls(
            fullJson,
            dropKeys = setOf(
                "completed_at",
                "source_invite_message_id",
                "reschedule_reason",
                "cancel_reason",
                "rescheduled_by",
                "cancelled_by",
                "no_show_reason",
                "no_show_reported_by"
            )
        )
        runCatching {
            c.postgrest["scheduled_classes"].upsert(payload) {
                onConflict = "id"
                ignoreDuplicates = true
            }
        }.recoverCatching { err ->
            if (isMissingColumnError(err)) {
                val noClassDatePayload = encodeWithoutNulls(
                    fullJson,
                    dropKeys = setOf(
                        "completed_at",
                        "source_invite_message_id",
                        "class_date",
                        "reschedule_reason",
                        "cancel_reason",
                        "rescheduled_by",
                        "cancelled_by",
                        "no_show_reason",
                        "no_show_reported_by"
                    )
                )
                runCatching {
                    c.postgrest["scheduled_classes"].upsert(noClassDatePayload) {
                        onConflict = "id"
                        ignoreDuplicates = true
                    }
                }.recoverCatching { statusErr ->
                    if (isMissingColumnError(statusErr)) {
                        val noStatusPayload = encodeWithoutNulls(
                            fullJson,
                            dropKeys = setOf(
                                "status",
                                "completed_at",
                                "source_invite_message_id",
                                "class_date",
                                "reschedule_reason",
                                "cancel_reason",
                                "rescheduled_by",
                                "cancelled_by",
                                "no_show_reason",
                                "no_show_reported_by"
                            )
                        )
                        runCatching {
                            c.postgrest["scheduled_classes"].upsert(noStatusPayload) {
                                onConflict = "id"
                                ignoreDuplicates = true
                            }
                        }.recoverCatching { legacyErr ->
                            if (isMissingColumnError(legacyErr)) {
                                val legacyPayload = encodeWithoutNulls(
                                    fullJson,
                                    dropKeys = setOf(
                                        "partner_id",
                                        "status",
                                        "completed_at",
                                        "source_invite_message_id",
                                        "class_date",
                                        "reschedule_reason",
                                        "cancel_reason",
                                        "rescheduled_by",
                                        "cancelled_by",
                                        "no_show_reason",
                                        "no_show_reported_by"
                                    )
                                )
                                c.postgrest["scheduled_classes"].upsert(legacyPayload) {
                                    onConflict = "id"
                                    ignoreDuplicates = true
                                }
                            } else {
                                throw legacyErr
                            }
                        }.getOrThrow()
                    } else {
                        throw statusErr
                    }
                }.getOrThrow()
            } else {
                throw err
            }
        }.getOrThrow()
    }

    suspend fun fetchClassCompletions(userId: String): List<ClassCompletionRow> {
        val c = ensureClient()
        return runCatching {
            c.postgrest["class_completions"].select {
                filter {
                    or {
                        eq("user_id", userId)
                        eq("partner_user_id", userId)
                    }
                }
            }.decodeList<ClassCompletionRow>()
        }.recoverCatching {
            c.postgrest["class_completions"].select {
                filter { eq("user_id", userId) }
            }.decodeList<ClassCompletionRow>()
        }.getOrThrow()
    }

    suspend fun fetchUserConfirmedClassIds(userId: String): Set<String> =
        fetchClassCompletions(userId)
            .filter { it.userId == userId }
            .mapTo(mutableSetOf()) { it.classId }

    suspend fun cancelScheduledClass(
        classId: String,
        reason: String = ""
    ): Result<CancelClassRpcResult> = runCatching {
        val c = ensureClient()
        c.postgrest.rpc(
            "cancel_scheduled_class",
            buildJsonObject {
                put("p_class_id", classId.trim())
                put("p_reason", reason.trim())
            }
        ).decodeAs<CancelClassRpcResult>()
    }

    suspend fun reportNoShowClass(
        classId: String,
        reason: String = ""
    ): Result<NoShowClassRpcResult> = runCatching {
        val c = ensureClient()
        c.postgrest.rpc(
            "report_no_show_class",
            buildJsonObject {
                put("p_class_id", classId.trim())
                put("p_reason", reason.trim())
            }
        ).decodeAs<NoShowClassRpcResult>()
    }

    suspend fun finalizeTimedOutClassCompletions(): Int {
        val c = runCatching { ensureClient() }.getOrNull() ?: return 0
        return runCatching {
            c.postgrest.rpc("finalize_timed_out_class_completions").decodeAs<Int>()
        }.getOrDefault(0)
    }

    suspend fun fetchHistoryLogs(userId: String): List<HistoryLogRow> {
        val c = ensureClient()
        return c.postgrest["history_logs"].select {
            filter { eq("user_id", userId) }
        }.decodeList<HistoryLogRow>()
    }

    suspend fun fetchCreditLedger(userId: String): List<CreditLedgerRow> {
        val c = ensureClient()
        return c.postgrest["credit_ledger"].select {
            filter { eq("user_id", userId) }
        }.decodeList<CreditLedgerRow>()
            .sortedByDescending { it.createdAt.orEmpty() }
    }

    suspend fun fetchJoinedWorkshopIds(userId: String): Set<String> {
        val c = ensureClient()
        return c.postgrest["workshop_registrations"].select {
            filter {
                eq("user_id", userId)
                eq("status", "JOINED")
            }
        }.decodeList<WorkshopRegistrationRow>()
            .mapTo(mutableSetOf()) { it.workshopId }
    }

    suspend fun fetchWaitlistedWorkshopIds(userId: String): Set<String> {
        val c = ensureClient()
        return c.postgrest["workshop_attendees"].select {
            filter {
                eq("user_id", userId)
                eq("status", "WAITLISTED")
            }
        }.decodeList<WorkshopAttendeeRow>()
            .mapTo(mutableSetOf()) { it.workshopId }
    }

    suspend fun joinWorkshopWaitlist(workshopId: String): Result<WorkshopWaitlistRpcResult> = runCatching {
        val c = ensureClient()
        c.postgrest.rpc(
            "join_workshop_waitlist",
            buildJsonObject { put("p_workshop_id", workshopId.trim()) }
        ).decodeAs<WorkshopWaitlistRpcResult>()
    }

    suspend fun leaveWorkshopWaitlist(workshopId: String): Result<WorkshopWaitlistRpcResult> = runCatching {
        val c = ensureClient()
        c.postgrest.rpc(
            "leave_workshop_waitlist",
            buildJsonObject { put("p_workshop_id", workshopId.trim()) }
        ).decodeAs<WorkshopWaitlistRpcResult>()
    }

    suspend fun fetchWorkshopAttendees(workshopId: String): Result<List<WorkshopAttendeeDetailRow>> = runCatching {
        val c = ensureClient()
        c.postgrest.rpc(
            "get_workshop_attendees",
            buildJsonObject { put("p_workshop_id", workshopId.trim()) }
        ).decodeList<WorkshopAttendeeDetailRow>()
    }

    suspend fun insertHistoryLog(row: HistoryLogRow): Result<Unit> = runCatching {
        require(isClientAllowedHistoryStatus(row.statusLabel)) {
            "Credit history entries can only be created by trusted backend logic"
        }
        val c = ensureClient()
        c.postgrest["history_logs"].insert(row)
    }

    suspend fun claimWeeklyCreditRefill(): Result<CreditRpcResult> = runCatching {
        val c = ensureClient()
        c.postgrest.rpc("claim_weekly_credit_refill").decodeAs<CreditRpcResult>()
    }

    suspend fun confirmClassCompletion(
        classId: String,
        stars: Int,
        tags: List<String>,
        review: String,
        idempotencyKey: String
    ): Result<CreditRpcResult> = runCatching {
        val c = ensureClient()
        c.postgrest.rpc(
            "confirm_class_completion",
            buildJsonObject {
                put("p_class_id", classId.trim())
                put("p_stars", stars)
                put("p_tags", buildJsonArray {
                    tags.forEach { add(it) }
                })
                put("p_review", review.trim())
                put("p_idempotency_key", idempotencyKey)
            }
        ).decodeAs<CreditRpcResult>()
    }

    suspend fun joinWorkshopCredit(
        workshopId: String,
        title: String,
        subtitle: String
    ): Result<CreditRpcResult> = runCatching {
        val c = ensureClient()
        c.postgrest.rpc(
            "join_workshop_credit",
            buildJsonObject {
                put("p_workshop_id", workshopId.trim())
                put("p_title", title.trim())
                put("p_subtitle", subtitle.trim())
            }
        ).decodeAs<CreditRpcResult>()
    }

    suspend fun leaveWorkshopCredit(
        workshopId: String,
        title: String
    ): Result<CreditRpcResult> = runCatching {
        val c = ensureClient()
        c.postgrest.rpc(
            "leave_workshop_credit",
            buildJsonObject {
                put("p_workshop_id", workshopId.trim())
                put("p_title", title.trim())
            }
        ).decodeAs<CreditRpcResult>()
    }

    suspend fun subscribeToChat(
        onMessageChange: suspend (PostgresAction) -> Unit,
        onThreadChange: suspend (PostgresAction) -> Unit,
        onSwapChange: suspend (PostgresAction) -> Unit = {},
        onScheduledClassChange: suspend (PostgresAction) -> Unit = {},
        onNotificationChange: suspend (PostgresAction) -> Unit = {},
        onSubscribed: suspend () -> Unit = {}
    ) {
        var backoffMs = 2_000L
        val channelId = "skillcircle-chat"
        while (currentCoroutineContext().isActive) {
            try {
                val c = ensureClient()
                withTimeoutOrNull(4500L) {
                    runCatching { c.auth.awaitInitialization() }
                }
                runCatching {
                    c.realtime.subscriptions[channelId]?.let { existing ->
                        c.realtime.removeChannel(existing)
                    }
                }
                val channel = c.realtime.channel(channelId)
                val messageFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                    table = "chat_messages"
                }
                val threadFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                    table = "chat_threads"
                }
                val swapFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                    table = "swap_requests"
                }
                val classFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                    table = "scheduled_classes"
                }
                val notificationFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                    table = "notifications"
                }
                coroutineScope {
                    val msgJob = launch {
                        messageFlow.collect { action ->
                            runCatching { onMessageChange(action) }
                        }
                    }
                    val threadJob = launch {
                        threadFlow.collect { action ->
                            runCatching { onThreadChange(action) }
                        }
                    }
                    val swapJob = launch {
                        swapFlow.collect { action ->
                            runCatching { onSwapChange(action) }
                        }
                    }
                    val classJob = launch {
                        classFlow.collect { action ->
                            runCatching { onScheduledClassChange(action) }
                        }
                    }
                    val notificationJob = launch {
                        notificationFlow.collect { action ->
                            runCatching { onNotificationChange(action) }
                        }
                    }
                    channel.subscribe(blockUntilSubscribed = true)
                    backoffMs = 2_000L
                    runCatching { onSubscribed() }
                    joinAll(msgJob, threadJob, swapJob, classJob, notificationJob)
                }
            } catch (err: Throwable) {
                if (err is CancellationException) throw err
            }
            if (currentCoroutineContext().isActive) {
                delay(backoffMs)
                backoffMs = (backoffMs * 2L).coerceAtMost(15_000L)
            }
        }
    }

    suspend fun disconnectRealtime() {
        runCatching {
            client?.realtime?.removeAllChannels()
        }
    }

    // ==================== PERSISTENT NOTIFICATIONS (#34, #70) ====================

    fun decodeNotificationAction(action: PostgresAction): NotificationRow? = when (action) {
        is PostgresAction.Insert -> runCatching {
            backendJson.decodeFromJsonElement(NotificationRow.serializer(), action.record)
        }.getOrNull()
        is PostgresAction.Update -> runCatching {
            backendJson.decodeFromJsonElement(NotificationRow.serializer(), action.record)
        }.getOrNull()
        else -> null
    }

    suspend fun fetchNotificationsResult(userId: String): Result<List<NotificationRow>> = runCatching {
        val c = ensureClient()
        c.postgrest["notifications"].select {
            filter { eq("recipient_id", userId) }
        }.decodeList<NotificationRow>()
            .sortedByDescending { it.createdAt.orEmpty() }
    }

    suspend fun fetchNotifications(userId: String): List<NotificationRow> =
        fetchNotificationsResult(userId).getOrDefault(emptyList())

    suspend fun markAllNotificationsRead(userId: String): Result<Unit> = runCatching {
        val c = ensureClient()
        runCatching {
            c.postgrest.rpc("mark_all_notifications_read")
        }.getOrElse {
            c.postgrest["notifications"].update(
                buildJsonObject { put("is_read", true) }
            ) {
                filter {
                    eq("recipient_id", userId)
                    eq("is_read", false)
                }
            }
        }
    }

    suspend fun markNotificationRead(notificationId: String, userId: String): Result<Unit> = runCatching {
        val c = ensureClient()
        runCatching {
            c.postgrest.rpc(
                "mark_notification_read",
                buildJsonObject { put("p_notification_id", notificationId.trim()) }
            )
        }.getOrElse {
            c.postgrest["notifications"].update(
                buildJsonObject { put("is_read", true) }
            ) {
                filter {
                    eq("id", notificationId)
                    eq("recipient_id", userId)
                }
            }
        }
    }

    suspend fun fetchUnreadNotificationCount(userId: String): Result<Int> = runCatching {
        val c = ensureClient()
        runCatching {
            c.postgrest.rpc("get_unread_notification_count").decodeAs<Int>()
        }.getOrElse {
            c.postgrest["notifications"].select {
                filter {
                    eq("recipient_id", userId)
                    eq("is_read", false)
                }
            }.decodeList<NotificationRow>().size
        }
    }

    suspend fun dispatchDueClassReminders(windowMinutes: Int = 60): Int = runCatching {
        val c = ensureClient()
        c.postgrest.rpc(
            "dispatch_due_class_reminders",
            buildJsonObject { put("p_window_minutes", windowMinutes.coerceIn(5, 1440)) }
        ).decodeAs<Int>()
    }.getOrDefault(0)

    suspend fun markNotificationsRead(notificationIds: Collection<String>, userId: String): Result<Unit> = runCatching {
        val ids = notificationIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (ids.isEmpty()) return@runCatching
        val c = ensureClient()
        c.postgrest["notifications"].update(
            buildJsonObject { put("is_read", true) }
        ) {
            filter {
                isIn("id", ids)
                eq("recipient_id", userId)
            }
        }
    }

    // ==================== DEVICE TOKENS (#47, #71) ====================

    suspend fun upsertDeviceToken(userId: String, token: String, platform: String): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest["device_tokens"].upsert(
            buildJsonObject {
                put("user_id", userId)
                put("token", token.trim())
                put("platform", platform.trim().lowercase())
                put("updated_at", formatEpochMillisAsIsoUtc(currentEpochMillis()))
            }
        ) {
            onConflict = "user_id,token"
        }
    }

    suspend fun deleteDeviceToken(userId: String, token: String): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest["device_tokens"].delete {
            filter {
                eq("user_id", userId)
                eq("token", token.trim())
            }
        }
    }

    // ==================== REVIEWS (#60) ====================

    suspend fun fetchReviewsForUser(revieweeId: String): List<ReviewRow> {
        val c = runCatching { ensureClient() }.getOrNull() ?: return emptyList()
        return runCatching {
            c.postgrest["reviews"].select {
                filter { eq("reviewee_id", revieweeId) }
            }.decodeList<ReviewRow>()
                .sortedByDescending { it.createdAt.orEmpty() }
        }.getOrDefault(emptyList())
    }

    suspend fun submitReview(row: ReviewRow): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest["reviews"].insert(row)
    }

    // ==================== REPORTS & BLOCKS (#61) ====================

    suspend fun submitReport(row: ReportRow): Result<Unit> = runCatching {
        val c = ensureClient()
        val payload = encodeWithoutNulls(
            backendJson.encodeToJsonElement(ReportRow.serializer(), row).jsonObject,
            dropKeys = setOf("created_at", "resolved_by", "resolved_at")
        )
        c.postgrest["reports"].insert(payload)
    }

    suspend fun fetchAdminReports(): Result<List<ReportRow>> = runCatching {
        val c = ensureClient()
        c.postgrest["reports"].select().decodeList<ReportRow>()
            .sortedByDescending { it.createdAt.orEmpty() }
    }

    suspend fun resolveReport(reportId: String, status: String = "reviewed", note: String = ""): Result<ReportRow> = runCatching {
        val c = ensureClient()
        val cleanStatus = status.trim().lowercase()
        require(cleanStatus == "reviewed" || cleanStatus == "dismissed" || cleanStatus == "open") {
            "Invalid report status."
        }
        val updated = c.postgrest["reports"].update(
            buildJsonObject {
                put("status", cleanStatus)
                put("resolution_note", note.trim())
            }
        ) {
            filter { eq("id", reportId) }
            select()
        }.decodeList<ReportRow>()
        updated.firstOrNull() ?: error("Report could not be updated. Check admin permissions.")
    }

    suspend fun fetchBlockedUserIds(userId: String): Set<String> {
        val c = runCatching { ensureClient() }.getOrNull() ?: return emptySet()
        return runCatching {
            c.postgrest["blocks"].select {
                filter { eq("blocker_id", userId) }
            }.decodeList<BlockRow>()
                .map { it.blockedUserId }
                .toSet()
        }.getOrDefault(emptySet())
    }

    suspend fun fetchBlockedUsers(userId: String): Result<List<BlockedUserRow>> = runCatching {
        val c = ensureClient()
        runCatching {
            c.postgrest.rpc("get_my_blocked_users").decodeList<BlockedUserRow>()
        }.getOrElse {
            c.postgrest["blocks"].select {
                filter { eq("blocker_id", userId) }
            }.decodeList<BlockRow>()
                .map {
                    BlockedUserRow(
                        blockedUserId = it.blockedUserId,
                        createdAt = it.createdAt
                    )
                }
        }
    }

    suspend fun setUserBlocked(blockerId: String, targetUserId: String, blocked: Boolean): Result<Unit> = runCatching {
        val c = ensureClient()
        if (blocked) {
            val payload = buildJsonObject {
                put("blocker_id", blockerId)
                put("blocked_user_id", targetUserId)
            }
            c.postgrest["blocks"].upsert(payload) {
                onConflict = "blocker_id,blocked_user_id"
                ignoreDuplicates = true
            }
        } else {
            c.postgrest["blocks"].delete {
                filter {
                    eq("blocker_id", blockerId)
                    eq("blocked_user_id", targetUserId)
                }
            }
        }
    }

    // ==================== AVAILABILITY (#57) ====================

    suspend fun fetchAvailability(userId: String): List<AvailabilityRow> {
        val c = runCatching { ensureClient() }.getOrNull() ?: return emptyList()
        return runCatching {
            c.postgrest["user_availability"].select {
                filter { eq("user_id", userId) }
            }.decodeList<AvailabilityRow>()
        }.getOrDefault(emptyList())
    }

    suspend fun saveAvailability(
        userId: String,
        freeDays: List<Int>,
        mode: String
    ): Result<Unit> = saveAvailabilitySlots(
        userId = userId,
        slots = freeDays.distinct().filter { it in 0..6 }.map { day ->
            AvailabilitySlot(dayOfWeek = day, startHour = 17, endHour = 19, mode = mode)
        },
        defaultMode = mode
    )

    suspend fun saveAvailabilitySlots(
        userId: String,
        slots: List<AvailabilitySlot>,
        defaultMode: String
    ): Result<Unit> = runCatching {
        val c = ensureClient()
        val fallbackMode = normalizeAvailabilityMode(defaultMode)
        val rows = slots
            .filter { it.isValid() }
            .distinctBy { it.dayOfWeek }
            .sortedBy { it.dayOfWeek }
            .map { slot ->
                AvailabilityRow(
                    userId = userId,
                    dayOfWeek = slot.dayOfWeek,
                    startHour = slot.startHour,
                    endHour = slot.endHour,
                    mode = normalizeAvailabilityMode(slot.mode.ifBlank { fallbackMode })
                )
            }
        if (rows.isNotEmpty()) {
            c.postgrest["user_availability"].upsert(rows) {
                onConflict = "user_id,day_of_week"
            }
        }
        val activeDays = rows.map { it.dayOfWeek }.toSet()
        val removedDays = (0..6).filter { it !in activeDays }
        if (removedDays.isNotEmpty()) {
            c.postgrest["user_availability"].delete {
                filter {
                    eq("user_id", userId)
                    isIn("day_of_week", removedDays)
                }
            }
        }
    }

    suspend fun fetchBookedSlots(
        userId: String,
        fromIsoUtc: String,
        toIsoUtc: String
    ): List<BookedSlotRow> {
        val c = runCatching { ensureClient() }.getOrNull() ?: return emptyList()
        return runCatching {
            c.postgrest.rpc(
                "get_booked_slots",
                buildJsonObject {
                    put("p_user_id", userId)
                    put("p_from", fromIsoUtc)
                    put("p_to", toIsoUtc)
                }
            ).decodeList<BookedSlotRow>()
        }.getOrDefault(emptyList())
    }

    // ==================== SWAP EXPIRY & COUNTER-PROPOSE (#58) ====================

    suspend fun expireStaleSwapRequests(): Int {
        val c = runCatching { ensureClient() }.getOrNull() ?: return 0
        return runCatching {
            c.postgrest.rpc("expire_stale_swap_requests").decodeAs<Int>()
        }.getOrDefault(0)
    }

    suspend fun counterProposeSwap(
        swapId: String,
        counterTime: String,
        counterStartAtIso: String? = null,
        counterMessage: String = ""
    ): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest.rpc(
            "counter_propose_swap",
            buildJsonObject {
                put("p_swap_id", swapId)
                put("p_counter_time", counterTime.trim())
                if (!counterStartAtIso.isNullOrBlank()) {
                    put("p_counter_start_at", counterStartAtIso.trim())
                }
                put("p_counter_message", counterMessage.trim())
            }
        )
    }

    // ==================== CLASS RESCHEDULE (#59) ====================

    suspend fun rescheduleScheduledClass(
        classId: String,
        monthName: String,
        dayOfMonth: Int,
        year: Int,
        timingLabel: String,
        reason: String
    ): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest.rpc(
            "request_reschedule_class",
            buildJsonObject {
                put("p_class_id", classId)
                put("p_month_name", monthName)
                put("p_day_of_month", dayOfMonth)
                put("p_year", year)
                put("p_timing_label", timingLabel)
                put("p_reason", reason.trim())
            }
        )
    }

    // ==================== COMMUNITY POSTS, COMMENTS, MEMBERS & PREVIEW (#65) ====================

    suspend fun fetchCommunityPosts(communityId: String): List<CommunityPostRow> {
        val c = runCatching { ensureClient() }.getOrNull() ?: return emptyList()
        return runCatching {
            c.postgrest["community_posts"].select {
                filter { eq("community_id", communityId) }
            }.decodeList<CommunityPostRow>()
                .sortedByDescending { it.createdAt.orEmpty() }
        }.getOrDefault(emptyList())
    }

    suspend fun createCommunityPost(row: CommunityPostRow): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest["community_posts"].insert(row)
    }

    suspend fun deleteCommunityPost(postId: String): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest["community_posts"].delete {
            filter { eq("id", postId) }
        }
    }

    suspend fun fetchCommunityComments(communityId: String): List<CommunityPostCommentRow> {
        val c = runCatching { ensureClient() }.getOrNull() ?: return emptyList()
        return runCatching {
            c.postgrest["community_post_comments"].select {
                filter { eq("community_id", communityId) }
            }.decodeList<CommunityPostCommentRow>()
                .sortedBy { it.createdAt.orEmpty() }
        }.getOrDefault(emptyList())
    }

    suspend fun createCommunityComment(row: CommunityPostCommentRow): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest["community_post_comments"].insert(row)
    }

    suspend fun deleteCommunityComment(commentId: String): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest["community_post_comments"].delete {
            filter { eq("id", commentId) }
        }
    }

    suspend fun fetchCommunityMembers(communityId: String): List<CommunityMemberDetailRow> {
        val c = runCatching { ensureClient() }.getOrNull() ?: return emptyList()
        return runCatching {
            c.postgrest.rpc(
                "get_community_members",
                buildJsonObject { put("p_community_id", communityId) }
            ).decodeList<CommunityMemberDetailRow>()
        }.getOrDefault(emptyList())
    }

    suspend fun fetchCommunityPreview(communityId: String): CommunityPreviewRow? {
        val c = runCatching { ensureClient() }.getOrNull() ?: return null
        return runCatching {
            c.postgrest.rpc(
                "get_community_preview",
                buildJsonObject { put("p_community_id", communityId) }
            ).decodeList<CommunityPreviewRow>().firstOrNull()
        }.getOrNull()
    }

    // ==================== WORKSHOPS (#66) ====================

    suspend fun fetchWorkshops(): List<WorkshopRow> {
        val c = runCatching { ensureClient() }.getOrNull() ?: return emptyList()
        return runCatching {
            c.postgrest["workshops"].select().decodeList<WorkshopRow>()
        }.getOrDefault(emptyList())
    }

    suspend fun createWorkshop(row: WorkshopRow): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest["workshops"].insert(row)
    }

    suspend fun linkWorkshopToCommunity(workshopId: String, communityId: String?): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest.rpc(
            "link_workshop_to_community",
            buildJsonObject {
                put("p_workshop_id", workshopId.trim())
                if (communityId.isNullOrBlank()) {
                    put("p_community_id", JsonNull)
                } else {
                    put("p_community_id", communityId.trim())
                }
            }
        )
    }

    // ==================== ARTICLES, COURSES & PROGRESS (#67) ====================

    suspend fun fetchCourses(): List<CourseRow> {
        val c = runCatching { ensureClient() }.getOrNull() ?: return emptyList()
        return runCatching {
            c.postgrest["courses"].select().decodeList<CourseRow>()
        }.getOrDefault(emptyList())
    }

    suspend fun fetchArticles(): List<ArticleRow> {
        val c = runCatching { ensureClient() }.getOrNull() ?: return emptyList()
        return runCatching {
            c.postgrest["articles"].select().decodeList<ArticleRow>()
        }.getOrDefault(emptyList())
    }

    suspend fun fetchCourseEnrollmentCounts(): Map<String, Int> {
        val c = runCatching { ensureClient() }.getOrNull() ?: return emptyMap()
        return runCatching {
            c.postgrest.rpc("get_course_enrollment_counts")
                .decodeList<CourseEnrollmentCountRow>()
                .associate { it.courseId to it.enrolledCount.coerceAtLeast(0) }
        }.getOrDefault(emptyMap())
    }

    suspend fun fetchCourseProgressRows(userId: String): List<CourseProgressRow> {
        val c = runCatching { ensureClient() }.getOrNull() ?: return emptyList()
        return runCatching {
            c.postgrest["course_progress"].select {
                filter { eq("user_id", userId) }
            }.decodeList<CourseProgressRow>()
        }.getOrDefault(emptyList())
    }

    suspend fun fetchCourseProgress(userId: String): Map<String, Set<Int>> =
        fetchCourseProgressRows(userId)
            .associate { it.courseId to it.completedLessons.toSet() }

    suspend fun saveCourseProgress(
        userId: String,
        courseId: String,
        lessons: Set<Int>,
        enrolled: Boolean = true
    ): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest["course_progress"].upsert(
            CourseProgressRow(
                userId = userId,
                courseId = courseId,
                enrolled = enrolled,
                completedLessons = lessons.filter { it >= 0 }.distinct().sorted()
            )
        ) {
            onConflict = "user_id,course_id"
        }
    }

    suspend fun upsertCourse(row: CourseRow): Result<CourseRow> = runCatching {
        val c = ensureClient()
        val clean = row.copy(
            id = row.id.trim(),
            title = row.title.trim(),
            instructor = row.instructor.trim(),
            studentsLabel = row.studentsLabel.trim(),
            durationLabel = row.durationLabel.trim(),
            thumbnailKey = row.thumbnailKey.trim().ifBlank { "course_ux_designer" },
            category = row.category.trim(),
            summary = row.summary.trim(),
            lessons = row.lessons.map { it.trim() }.filter { it.isNotEmpty() }
        )
        c.postgrest["courses"].upsert(clean) {
            onConflict = "id"
        }
        clean
    }

    suspend fun deleteCourse(courseId: String): Result<Unit> = runCatching {
        val c = ensureClient()
        val cleanId = courseId.trim()
        require(cleanId.isNotEmpty()) { "Invalid course ID." }
        c.postgrest["courses"].delete {
            filter { eq("id", cleanId) }
        }
    }

    suspend fun upsertArticle(row: ArticleRow): Result<ArticleRow> = runCatching {
        val c = ensureClient()
        val clean = row.copy(
            id = row.id.trim(),
            title = row.title.trim(),
            excerpt = row.excerpt.trim(),
            fullBody = row.fullBody.trim(),
            authorName = row.authorName?.trim()?.takeIf { it.isNotEmpty() },
            coverKey = row.coverKey.trim().ifBlank { "article_books" }
        )
        c.postgrest["articles"].upsert(clean) {
            onConflict = "id"
        }
        clean
    }

    suspend fun deleteArticle(articleId: String): Result<Unit> = runCatching {
        val c = ensureClient()
        val cleanId = articleId.trim()
        require(cleanId.isNotEmpty()) { "Invalid article ID." }
        c.postgrest["articles"].delete {
            filter { eq("id", cleanId) }
        }
    }

    // ==================== SKILL TAXONOMY (#63) ====================

    suspend fun fetchSkillTaxonomy(): List<SkillTaxonomyRow> {
        val c = runCatching { ensureClient() }.getOrNull() ?: return emptyList()
        return runCatching {
            c.postgrest["skills"].select().decodeList<SkillTaxonomyRow>()
        }.getOrDefault(emptyList())
    }

    suspend fun fetchUserSkillsResult(userId: String): Result<List<UserSkillRow>> = runCatching {
        val c = ensureClient()
        c.postgrest["user_skills"].select {
            filter { eq("user_id", userId) }
        }.decodeList<UserSkillRow>()
    }

    suspend fun fetchUserSkills(userId: String): List<UserSkillRow> =
        fetchUserSkillsResult(userId).getOrDefault(emptyList())

    suspend fun suggestSkill(name: String, category: String): Result<SkillTaxonomyRow> = runCatching {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Skill name is required." }
        val cleanCategory = normalizeSkillCategory(category)
        val c = ensureClient()
        c.postgrest.rpc(
            "suggest_skill",
            buildJsonObject {
                put("p_name", cleanName)
                put("p_category", cleanCategory)
            }
        ).decodeList<SkillTaxonomyRow>().firstOrNull()
            ?: throw IllegalStateException("Could not save custom skill suggestion.")
    }

    suspend fun upsertUserSkill(row: UserSkillRow): Result<Unit> = runCatching {
        val c = ensureClient()
        val normalizedKind = if (row.kind.equals(SKILL_KIND_WANT, ignoreCase = true)) {
            SKILL_KIND_WANT
        } else {
            SKILL_KIND_TEACH
        }
        val normalizedLevel = normalizeSkillLevel(
            row.level,
            fallback = if (normalizedKind == SKILL_KIND_WANT) "Beginner" else "Intermediate"
        )
        c.postgrest["user_skills"].upsert(
            row.copy(kind = normalizedKind, level = normalizedLevel)
        )
    }

    suspend fun deleteUserSkill(userId: String, skillId: String, kind: String): Result<Unit> = runCatching {
        val c = ensureClient()
        val normalizedKind = if (kind.equals(SKILL_KIND_WANT, ignoreCase = true)) {
            SKILL_KIND_WANT
        } else {
            SKILL_KIND_TEACH
        }
        c.postgrest["user_skills"].delete {
            filter {
                eq("user_id", userId)
                eq("skill_id", skillId)
                eq("kind", normalizedKind)
            }
        }
    }

    // ==================== ACCOUNT SETTINGS & DELETION (#44, #55, #69) ====================

    suspend fun updateAccountEmail(newEmail: String): Result<Unit> = runCatching {
        val c = ensureClient()
        c.auth.updateUser(redirectUrl = AppLinks.AUTH_REDIRECT_URL) {
            email = newEmail.trim()
        }
    }

    suspend fun updateAccountPassword(newPassword: String): Result<Unit> = runCatching {
        val c = ensureClient()
        c.auth.updateUser {
            password = newPassword
        }
    }

    suspend fun deleteMyAccountData(): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest.rpc("delete_my_account_data")
    }

    /**
     * Permanently deletes the caller's uploaded avatars, public schema data, and
     * Supabase Auth user account via the `delete-account` Edge Function (#55).
     * Fails closed if the service is unavailable so the app never claims deletion
     * succeeded while the auth account still exists.
     */
    suspend fun deleteMyAccount(): Result<Unit> = runCatching {
        val c = ensureClient()
        val verifyResult = runCatching { c.auth.retrieveUserForCurrentSession(updateSession = true) }
        if (verifyResult.isFailure) {
            runCatching { c.auth.refreshCurrentSession() }
        }
        val accessToken = c.auth.currentSessionOrNull()?.accessToken
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Session expired. Please sign in again to delete your account.")
        val endpoint = "${SupabaseConfig.url.trimEnd('/')}/functions/v1/delete-account"
        val http = HttpClient()
        val (statusCode, responseBody) = try {
            val response = http.post(endpoint) {
                header(HttpHeaders.Authorization, "Bearer $accessToken")
                header("apikey", SupabaseConfig.anonKey)
                header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                setBody("{}")
            }
            response.status.value to runCatching { response.bodyAsText() }.getOrDefault("")
        } finally {
            http.close()
        }
        if (statusCode !in 200..299) {
            throw IllegalStateException(
                resolveAccountDeletionErrorMessage(
                    httpStatus = statusCode,
                    responseBody = responseBody
                )
            )
        }
    }

    /**
     * Validates access/refresh tokens against Supabase Auth without mutating the active session.
     * Call [commitVerifiedAuthSession] only after checking that the account matches expectations.
     */
    suspend fun verifyAuthLinkTokens(
        accessToken: String,
        refreshToken: String
    ): Result<VerifiedAuthLinkSession> = runCatching {
        val c = ensureClient()
        val user = c.auth.retrieveUser(accessToken)
        require(user.id.isNotBlank()) { "Invalid or expired verification link." }
        val session = UserSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            expiresIn = 3600L,
            tokenType = "bearer",
            user = user
        )
        VerifiedAuthLinkSession(
            userId = user.id,
            email = user.email,
            session = session
        )
    }

    /**
     * Exchanges a PKCE auth code without persisting or overwriting the active session.
     * Call [commitVerifiedAuthSession] only after checking that the account matches expectations.
     */
    suspend fun verifyAuthLinkCode(code: String): Result<VerifiedAuthLinkSession> = runCatching {
        val c = ensureClient()
        val session = c.auth.exchangeCodeForSession(code = code, saveSession = false)
        val user = session.user ?: c.auth.retrieveUser(session.accessToken)
        require(user.id.isNotBlank()) { "Invalid or expired verification link." }
        VerifiedAuthLinkSession(
            userId = user.id,
            email = user.email,
            session = session.copy(user = user)
        )
    }

    suspend fun commitVerifiedAuthSession(verified: VerifiedAuthLinkSession): Result<Unit> = runCatching {
        val c = ensureClient()
        c.auth.importSession(verified.session)
        AppStorage.putString("cached_uid", verified.userId)
    }
}
