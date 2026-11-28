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
    LOCAL_MODE("Local Mode (Offline / Unconfigured)"),
    CONNECTING("Connecting to Supabase..."),
    CONNECTED("Connected to Supabase"),
    ERROR("Supabase Sync Error")
}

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

    fun ensureClient(): SupabaseClient? {
        if (!SupabaseConfig.isConfigured) {
            client = null
            activeUrl = ""
            activeKey = ""
            return null
        }
        val url = SupabaseConfig.url
        val key = SupabaseConfig.anonKey
        if (client != null && activeUrl == url && activeKey == key) {
            return client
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
        val c = ensureClient() ?: return null
        c.auth.awaitInitialization()
        return c.auth.currentUserOrNull()?.id
    }

    suspend fun signIn(emailInput: String, passwordInput: String): Result<String> = runCatching {
        val c = ensureClient() ?: error("Supabase is not configured")
        c.auth.signInWith(Email) {
            email = emailInput.trim()
            password = passwordInput
        }
        c.auth.currentUserOrNull()?.id ?: error("Signed in, but user session ID unavailable")
    }

    suspend fun signUp(
        emailInput: String,
        passwordInput: String,
        firstName: String,
        lastName: String
    ): Result<String?> = runCatching {
        val c = ensureClient() ?: error("Supabase is not configured")
        c.auth.signUpWith(Email) {
            email = emailInput.trim()
            password = passwordInput
            data = buildJsonObject {
                put("first_name", firstName.trim())
                put("last_name", lastName.trim())
            }
        }
        c.auth.currentUserOrNull()?.id
    }

    suspend fun resetPassword(emailInput: String): Result<Unit> = runCatching {
        val c = ensureClient() ?: error("Supabase is not configured")
        c.auth.resetPasswordForEmail(emailInput.trim())
    }

    suspend fun signOut(): Result<Unit> = runCatching {
        val c = ensureClient() ?: return@runCatching
        c.auth.signOut()
    }

    suspend fun fetchRemoteSnapshot(userId: String?): Result<RemoteSnapshot> = runCatching {
        val c = ensureClient() ?: error("Supabase is not configured")
        val mentors = runCatching {
            c.postgrest["mentors"].select().decodeList<MentorRow>()
        }.getOrDefault(emptyList())
        val courses = runCatching {
            c.postgrest["courses"].select().decodeList<CourseRow>()
        }.getOrDefault(emptyList())
        val communities = runCatching {
            c.postgrest["communities"].select().decodeList<CommunityRow>()
        }.getOrDefault(emptyList())

        if (userId == null) {
            return@runCatching RemoteSnapshot(
                mentors = mentors,
                courses = courses,
                communities = communities
            )
        }

        val profile = runCatching {
            c.postgrest["profiles"].select {
                filter { eq("id", userId) }
            }.decodeSingleOrNull<ProfileRow>()
        }.getOrNull()

        val memberships = runCatching {
            c.postgrest["community_members"].select {
                filter { eq("user_id", userId) }
            }.decodeList<CommunityMemberRow>()
        }.getOrDefault(emptyList())

        val swaps = runCatching {
            c.postgrest["swap_requests"].select {
                filter { eq("user_id", userId) }
            }.decodeList<SwapRequestRow>()
        }.getOrDefault(emptyList())

        val threads = runCatching {
            c.postgrest["chat_threads"].select {
                filter { eq("user_id", userId) }
            }.decodeList<ChatThreadRow>()
        }.getOrDefault(emptyList())

        val messages = runCatching {
            c.postgrest["chat_messages"].select {
                filter { eq("user_id", userId) }
            }.decodeList<ChatMessageRow>()
        }.getOrDefault(emptyList())

        val classes = runCatching {
            c.postgrest["scheduled_classes"].select {
                filter { eq("user_id", userId) }
            }.decodeList<ScheduledClassRow>()
        }.getOrDefault(emptyList())

        val bookmarks = runCatching {
            c.postgrest["bookmarks"].select {
                filter { eq("user_id", userId) }
            }.decodeList<BookmarkRow>()
        }.getOrDefault(emptyList())

        val history = runCatching {
            c.postgrest["history_logs"].select {
                filter { eq("user_id", userId) }
            }.decodeList<HistoryLogRow>()
        }.getOrDefault(emptyList())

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

    suspend fun upsertProfile(row: ProfileRow) {
        val c = ensureClient() ?: return
        runCatching {
            c.postgrest["profiles"].upsert(row)
        }
    }

    suspend fun uploadAvatar(userId: String, slot: Int, bytes: ByteArray): String? {
        val c = ensureClient() ?: return null
        return runCatching {
            val path = "$userId/avatar_$slot.jpg"
            c.storage.from("avatars").upload(path, bytes) {
                upsert = true
            }
            c.storage.from("avatars").publicUrl(path)
        }.getOrNull()
    }

    suspend fun upsertSwap(row: SwapRequestRow) {
        val c = ensureClient() ?: return
        runCatching { c.postgrest["swap_requests"].upsert(row) }
    }

    suspend fun deleteSwap(swapId: String) {
        val c = ensureClient() ?: return
        runCatching {
            c.postgrest["swap_requests"].delete {
                filter { eq("id", swapId) }
            }
        }
    }

    suspend fun setCommunityMembership(userId: String, communityId: String, joined: Boolean) {
        val c = ensureClient() ?: return
        runCatching {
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
    }

    suspend fun insertCommunity(row: CommunityRow) {
        val c = ensureClient() ?: return
        runCatching { c.postgrest["communities"].upsert(row) }
    }

    suspend fun setBookmark(userId: String, itemType: String, itemId: String, saved: Boolean) {
        val c = ensureClient() ?: return
        runCatching {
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
    }

    suspend fun upsertChatThread(row: ChatThreadRow) {
        val c = ensureClient() ?: return
        runCatching { c.postgrest["chat_threads"].upsert(row) }
    }

    suspend fun upsertChatMessage(row: ChatMessageRow) {
        val c = ensureClient() ?: return
        runCatching { c.postgrest["chat_messages"].upsert(row) }
    }

    suspend fun upsertScheduledClass(row: ScheduledClassRow) {
        val c = ensureClient() ?: return
        runCatching { c.postgrest["scheduled_classes"].upsert(row) }
    }

    suspend fun insertHistoryLog(row: HistoryLogRow) {
        val c = ensureClient() ?: return
        runCatching { c.postgrest["history_logs"].upsert(row) }
    }

    suspend fun subscribeToMessages(onChange: suspend (PostgresAction) -> Unit) {
        val c = ensureClient() ?: return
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
