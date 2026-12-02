package com.skillcircle.backend

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

enum class BackendStatus(val label: String) {
    DISCONNECTED("Supabase Not Connected"),
    CONNECTING("Connecting to Supabase..."),
    CONNECTED("Connected to Supabase"),
    ERROR("Supabase Error")
}

data class SignUpOutcome(
    val userId: String?,
    val hasActiveSession: Boolean,
    val email: String
)

data class RemoteSnapshot(
    val profile: ProfileRow? = null,
    val mentors: List<MentorRow> = emptyList(),
    val courses: List<CourseRow> = emptyList(),
    val communities: List<CommunityRow> = emptyList(),
    val joinedCommunityIds: Set<String> = emptySet(),
    val swaps: List<SwapRequestRow> = emptyList(),
    val threads: List<ChatThreadRow> = emptyList(),
    val messages: List<ChatMessageRow> = emptyList(),
    val scheduledClasses: List<ScheduledClassRow> = emptyList(),
    val bookmarks: List<BookmarkRow> = emptyList(),
    val historyLogs: List<HistoryLogRow> = emptyList()
)

class SupabaseBackend {
    private var client: SupabaseClient? = null
    private var activeUrl: String = ""
    private var activeKey: String = ""

    fun ensureClient(): SupabaseClient {
        if (!SupabaseConfig.isConfigured) {
            error("Supabase URL and publishable key are required.")
        }
        val url = SupabaseConfig.url
        val key = SupabaseConfig.anonKey
        if (client != null && activeUrl == url && activeKey == key) {
            return client!!
        }
        val created = createSupabaseClient(
            supabaseUrl = url,
            supabaseKey = key
        ) {
            install(Auth)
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

    suspend fun currentUserId(): String? {
        val c = ensureClient()
        c.auth.awaitInitialization()
        return c.auth.currentUserOrNull()?.id
    }

    suspend fun signIn(emailInput: String, passwordInput: String): Result<String> = runCatching {
        val c = ensureClient()
        c.auth.signInWith(Email) {
            email = emailInput.trim()
            password = passwordInput
        }
        c.auth.currentUserOrNull()?.id ?: error("Signed in, but user session ID is unavailable")
    }

    suspend fun signUp(
        emailInput: String,
        passwordInput: String,
        firstName: String,
        lastName: String
    ): Result<SignUpOutcome> = runCatching {
        val c = ensureClient()
        val cleanedEmail = emailInput.trim()
        val createdUser = c.auth.signUpWith(Email) {
            email = cleanedEmail
            password = passwordInput
            data = buildJsonObject {
                put("first_name", firstName.trim())
                put("last_name", lastName.trim())
            }
        }
        val sessionUid = c.auth.currentUserOrNull()?.id
        SignUpOutcome(
            userId = sessionUid ?: createdUser?.id,
            hasActiveSession = sessionUid != null,
            email = cleanedEmail
        )
    }

    suspend fun resetPassword(emailInput: String): Result<Unit> = runCatching {
        val c = ensureClient()
        c.auth.resetPasswordForEmail(emailInput.trim())
    }

    suspend fun signOut(): Result<Unit> = runCatching {
        val c = ensureClient()
        c.auth.signOut()
    }

    suspend fun fetchRemoteSnapshot(userId: String?): Result<RemoteSnapshot> = runCatching {
        val c = ensureClient()
        val mentors = c.postgrest["mentors"].select().decodeList<MentorRow>()
        val courses = c.postgrest["courses"].select().decodeList<CourseRow>()
        val communities = c.postgrest["communities"].select().decodeList<CommunityRow>()

        if (userId == null) {
            return@runCatching RemoteSnapshot(
                mentors = mentors,
                courses = courses,
                communities = communities
            )
        }

        val profile = c.postgrest["profiles"].select {
            filter { eq("id", userId) }
        }.decodeSingleOrNull<ProfileRow>()

        val memberships = c.postgrest["community_members"].select {
            filter { eq("user_id", userId) }
        }.decodeList<CommunityMemberRow>()

        val swaps = c.postgrest["swap_requests"].select {
            filter { eq("user_id", userId) }
        }.decodeList<SwapRequestRow>()

        val threads = c.postgrest["chat_threads"].select {
            filter { eq("user_id", userId) }
        }.decodeList<ChatThreadRow>()

        val messages = c.postgrest["chat_messages"].select {
            filter { eq("user_id", userId) }
        }.decodeList<ChatMessageRow>()

        val classes = c.postgrest["scheduled_classes"].select {
            filter { eq("user_id", userId) }
        }.decodeList<ScheduledClassRow>()

        val bookmarks = c.postgrest["bookmarks"].select {
            filter { eq("user_id", userId) }
        }.decodeList<BookmarkRow>()

        val history = c.postgrest["history_logs"].select {
            filter { eq("user_id", userId) }
        }.decodeList<HistoryLogRow>()

        RemoteSnapshot(
            profile = profile,
            mentors = mentors,
            courses = courses,
            communities = communities,
            joinedCommunityIds = memberships.map { it.communityId }.toSet(),
            swaps = swaps,
            threads = threads,
            messages = messages,
            scheduledClasses = classes,
            bookmarks = bookmarks,
            historyLogs = history
        )
    }

    suspend fun upsertProfile(row: ProfileRow): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest["profiles"].upsert(row)
    }

    suspend fun uploadAvatar(userId: String, slot: Int, bytes: ByteArray): Result<String> = runCatching {
        val c = ensureClient()
        val path = "$userId/avatar_$slot.jpg"
        c.storage.from("avatars").upload(path, bytes) {
            upsert = true
        }
        c.storage.from("avatars").publicUrl(path)
    }

    suspend fun upsertSwap(row: SwapRequestRow): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest["swap_requests"].upsert(row)
    }

    suspend fun deleteSwap(swapId: String): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest["swap_requests"].delete {
            filter { eq("id", swapId) }
        }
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
        c.postgrest["communities"].upsert(row)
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

    suspend fun upsertChatThread(row: ChatThreadRow): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest["chat_threads"].upsert(row)
    }

    suspend fun markAllThreadsRead(userId: String): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest["chat_threads"].update({
            set("has_unread", false)
        }) {
            filter { eq("user_id", userId) }
        }
    }

    suspend fun upsertChatMessage(row: ChatMessageRow): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest["chat_messages"].upsert(row)
    }

    suspend fun upsertScheduledClass(row: ScheduledClassRow): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest["scheduled_classes"].upsert(row)
    }

    suspend fun insertHistoryLog(row: HistoryLogRow): Result<Unit> = runCatching {
        val c = ensureClient()
        c.postgrest["history_logs"].upsert(row)
    }

    suspend fun subscribeToMessages(onChange: suspend (PostgresAction) -> Unit) {
        val c = ensureClient()
        val channel = c.realtime.channel("skillcircle-messages")
        val flow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "chat_messages"
        }
        runCatching {
            channel.subscribe()
            flow.collect { action -> onChange(action) }
        }
    }
}
