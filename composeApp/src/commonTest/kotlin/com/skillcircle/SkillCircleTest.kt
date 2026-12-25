package com.skillcircle

import com.skillcircle.backend.AcceptScheduleInviteRpcResult
import com.skillcircle.backend.AdminRoleRpcResult
import com.skillcircle.backend.AppStorageSessionManager
import com.skillcircle.backend.CachedPublicCatalog
import com.skillcircle.backend.CancelClassRpcResult
import com.skillcircle.backend.ChatMessageRow
import com.skillcircle.backend.ChatThreadRow
import com.skillcircle.backend.ClassCompletionRow
import com.skillcircle.backend.CommunityRow
import com.skillcircle.backend.CourseRow
import com.skillcircle.backend.CreditLedgerRow
import com.skillcircle.backend.CreditRpcResult
import com.skillcircle.backend.HistoryLogRow
import com.skillcircle.backend.MemberDirectoryRow
import com.skillcircle.backend.MentorContactRow
import com.skillcircle.backend.MentorRow
import com.skillcircle.backend.PRIVATE_MENTOR_CONTACT_COLUMNS
import com.skillcircle.backend.PROTECTED_PROFILE_COLUMNS
import com.skillcircle.backend.PUBLIC_MENTOR_COLUMNS
import com.skillcircle.backend.ProfileRow
import com.skillcircle.backend.ProfileUpdatePayload
import com.skillcircle.backend.ScheduledClassRow
import com.skillcircle.backend.sanitizeProfileWritePayload
import com.skillcircle.backend.SupabaseBackend
import com.skillcircle.backend.SupabaseConfig
import com.skillcircle.backend.SwapRequestRow
import com.skillcircle.backend.UserRoleRow
import com.skillcircle.backend.WorkshopRegistrationRow
import com.skillcircle.data.SeedData
import com.skillcircle.model.AppRoute
import com.skillcircle.model.AvatarImageFormat
import com.skillcircle.model.BottomTab
import com.skillcircle.model.CalendarDate
import com.skillcircle.model.CatalogSource
import com.skillcircle.model.PastClassPolicy
import com.skillcircle.model.currentWeekDates
import com.skillcircle.model.datesWithScheduledClassesInWeek
import com.skillcircle.model.filterScheduledClassesForDate
import com.skillcircle.model.findSwapEntryByPartnerId
import com.skillcircle.model.formatStartTimeDisplay
import com.skillcircle.model.formatWeekHeader
import com.skillcircle.model.isPastScheduledClass
import com.skillcircle.model.parseIsoLocalDate
import com.skillcircle.model.parseStartTimeMinutes
import com.skillcircle.model.resolveScheduledClassDate
import com.skillcircle.model.selectNextUpcomingClass
import com.skillcircle.platform.currentLocalDate
import com.skillcircle.model.CommunityGroup
import com.skillcircle.model.Course
import com.skillcircle.model.MAX_AVATAR_DIMENSION_PX
import com.skillcircle.model.Mentor
import com.skillcircle.model.MAX_AVATAR_SOURCE_BYTES
import com.skillcircle.model.MAX_AVATAR_UPLOAD_BYTES
import com.skillcircle.model.avatarStoragePath
import com.skillcircle.model.calculateAvatarSampleSize
import com.skillcircle.model.calculateAvatarTargetDimensions
import com.skillcircle.model.detectAvatarImageFormat
import com.skillcircle.model.isAllowedAvatarSourceMimeType
import com.skillcircle.model.requireValidAvatarUpload
import com.skillcircle.model.validateAvatarSourceSize
import com.skillcircle.model.validateAvatarUploadBytes
import com.skillcircle.model.ChatMessage
import com.skillcircle.model.ChatThread
import com.skillcircle.model.ClassCompletionGuard
import com.skillcircle.model.CreditEntryType
import com.skillcircle.model.CreditLedgerEntry
import com.skillcircle.model.ScheduleInviteAcceptGuard
import com.skillcircle.model.ScheduleInviteState
import com.skillcircle.model.ScheduleProposal
import com.skillcircle.model.ScheduledClass
import com.skillcircle.model.ScheduledClassStatus
import com.skillcircle.model.SessionVerificationResult
import com.skillcircle.model.SwapEntry
import com.skillcircle.model.SwapRequestGuard
import com.skillcircle.model.SwapStatus
import com.skillcircle.model.SwapTab
import com.skillcircle.model.UserProfile
import com.skillcircle.model.WEEKLY_CYCLE_MILLIS
import com.skillcircle.model.calculateTimeCreditSummary
import com.skillcircle.model.calculateWeeklyRolloutStatus
import com.skillcircle.model.canAcceptOrDeclineSwap
import com.skillcircle.model.canAcceptScheduleInvite
import com.skillcircle.model.canSendChatMessage
import com.skillcircle.model.canWithdrawPendingSwap
import com.skillcircle.model.canonicalDirectThreadId
import com.skillcircle.model.classCompletionIdempotencyKey
import com.skillcircle.model.deduplicateCatalogItems
import com.skillcircle.model.evaluateClassCompletionGuard
import com.skillcircle.model.evaluateScheduleInviteAcceptGuard
import com.skillcircle.model.evaluateSwapRequestGuard
import com.skillcircle.model.extractCreditedClassIds
import com.skillcircle.model.extractRolesForUser
import com.skillcircle.model.filterActiveScheduledClasses
import com.skillcircle.model.formatScheduleProposalSummary
import com.skillcircle.model.formatSwapNote
import com.skillcircle.model.isActiveScheduledClass
import com.skillcircle.model.isAuthRejectionMessage
import com.skillcircle.model.isAuthRejectionStatusCode
import com.skillcircle.model.isCatalogSourceReadOnly
import com.skillcircle.model.isChatThreadParticipant
import com.skillcircle.model.isClientAllowedHistoryStatus
import com.skillcircle.model.isDuplicateUsernameError
import com.skillcircle.model.isExactUsernameQuery
import com.skillcircle.model.isRestrictedCreditHistoryStatus
import com.skillcircle.model.isScheduleInviteSender
import com.skillcircle.model.isSelfSwapTarget
import com.skillcircle.model.isUuid
import com.skillcircle.model.isValidUsername
import com.skillcircle.model.normalizeTrustedRoles
import com.skillcircle.model.normalizeUsername
import com.skillcircle.model.offlineCatalogBannerMessage
import com.skillcircle.model.offlineCatalogBannerTitle
import com.skillcircle.model.parseSwapSummary
import com.skillcircle.model.resolveBottomTabBackStack
import com.skillcircle.model.resolveMentorById
import com.skillcircle.model.resolveThreadById
import com.skillcircle.model.resolveChatRecipientId
import com.skillcircle.model.resolveHasAdminRole
import com.skillcircle.model.resolveMessageSenderIsMe
import com.skillcircle.model.resolveOfflineCatalogFallback
import com.skillcircle.model.resolvePostSplashRoute
import com.skillcircle.model.resolveScheduleInviteAcceptanceLabel
import com.skillcircle.model.resolveScheduledClassPartnerName
import com.skillcircle.model.resolveScheduledClassStatus
import com.skillcircle.model.resolveSessionRestoreDecision
import com.skillcircle.model.resolveSwapIsSentByMe
import com.skillcircle.model.resolveSwapPartnerId
import com.skillcircle.model.resolveSwapPartnerName
import com.skillcircle.model.resolveThreadDisplayTitle
import com.skillcircle.model.resolveThreadPartnerId
import com.skillcircle.model.resolveThreadUnreadForUser
import com.skillcircle.model.rollbackBookmarkIds
import com.skillcircle.model.rollbackChatMessage
import com.skillcircle.model.rollbackCommunityMembership
import com.skillcircle.model.rollbackScheduledClass
import com.skillcircle.model.rollbackSwapInsertion
import com.skillcircle.model.rollbackSwapRemoval
import com.skillcircle.model.rollbackSwapStatus
import com.skillcircle.model.sanitizePublicCopy
import com.skillcircle.model.scheduleInviteAcceptGuardMessage
import com.skillcircle.model.shouldDisplayMemberInExplore
import com.skillcircle.model.shouldNotifyIncomingSwap
import com.skillcircle.model.shouldNotifySwapStatusUpdate
import com.skillcircle.model.shouldTriggerSundayRefill
import com.skillcircle.model.swapRequestGuardMessage
import com.skillcircle.model.weeklyRefillIdempotencyKey
import com.skillcircle.platform.AppStorage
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
    fun exploreHidesCurrentUserUnlessCompleteUsernameIsSearched() {
        val currentUid = "11111111-1111-1111-1111-111111111111"
        val otherUid = "22222222-2222-2222-2222-222222222222"

        assertTrue(isExactUsernameQuery("supreeth_t", "supreeth_t"))
        assertTrue(isExactUsernameQuery("  @Supreeth_T  ", "supreeth_t"))
        assertFalse(isExactUsernameQuery("supreeth", "supreeth_t"))
        assertFalse(isExactUsernameQuery("", "supreeth_t"))
        assertFalse(isExactUsernameQuery("@", "supreeth_t"))
        assertFalse(isExactUsernameQuery("supreeth_t", ""))

        // Current user hidden on empty feed, partial username, full name, or skill queries
        assertFalse(shouldDisplayMemberInExplore(currentUid, "supreeth_t", "", currentUid))
        assertFalse(shouldDisplayMemberInExplore(currentUid, "supreeth_t", "   ", currentUid))
        assertFalse(shouldDisplayMemberInExplore(currentUid, "supreeth_t", "@", currentUid))
        assertFalse(shouldDisplayMemberInExplore(currentUid, "supreeth_t", "sup", currentUid))
        assertFalse(shouldDisplayMemberInExplore(currentUid, "supreeth_t", "@supreeth", currentUid))
        assertFalse(shouldDisplayMemberInExplore(currentUid, "supreeth_t", "Supreeth Thakur", currentUid))
        assertFalse(shouldDisplayMemberInExplore(currentUid, "supreeth_t", "Coder", currentUid))
        assertFalse(shouldDisplayMemberInExplore(currentUid, "", "", currentUid))
        assertFalse(shouldDisplayMemberInExplore(currentUid, "", "Supreeth", currentUid))

        // Current user shown only on exact complete username match
        assertTrue(shouldDisplayMemberInExplore(currentUid, "supreeth_t", "supreeth_t", currentUid))
        assertTrue(shouldDisplayMemberInExplore(currentUid, "supreeth_t", "@supreeth_t", currentUid))
        assertTrue(shouldDisplayMemberInExplore(currentUid, "supreeth_t", "  @SUPREETH_T ", currentUid))

        // Other users remain discoverable for any query
        assertTrue(shouldDisplayMemberInExplore(otherUid, "aarav_dev", "", currentUid))
        assertTrue(shouldDisplayMemberInExplore(otherUid, "aarav_dev", "aar", currentUid))
        assertTrue(shouldDisplayMemberInExplore(otherUid, "aarav_dev", "Aarav", currentUid))
        assertTrue(shouldDisplayMemberInExplore(otherUid, "aarav_dev", "aarav_dev", currentUid))

        // Logged-out viewers have no hidden current user
        assertTrue(shouldDisplayMemberInExplore(currentUid, "supreeth_t", "", null))
    }

    @Test
    fun creditBalanceUsesOnlyTrustedLedgerAndDeduplicatesByIdempotencyKey() {
        val alice = "11111111-1111-1111-1111-111111111111"
        val starter = CreditLedgerEntry(
            id = "starter_$alice",
            entryType = CreditEntryType.STARTER,
            amount = 5,
            idempotencyKey = "starter:$alice",
            title = "Starter credits"
        )
        // Initial starter-only ledger
        val initial = calculateTimeCreditSummary(listOf(starter))
        assertEquals(5, initial.earned)
        assertEquals(0, initial.spent)
        assertEquals(5, initial.balance)

        // Duplicate class completion & weekly refill rows sharing the same idempotency key never double-count
        val classKey = classCompletionIdempotencyKey("class_42", alice)
        val refillKey = weeklyRefillIdempotencyKey("2026-12-20", alice)
        val entries = listOf(
            starter,
            CreditLedgerEntry("c1", CreditEntryType.CLASS_COMPLETED, 1, classKey, "class_42", "Taught Guitar"),
            CreditLedgerEntry("c2", CreditEntryType.CLASS_COMPLETED, 1, classKey, "class_42", "Taught Guitar"),
            CreditLedgerEntry("w1", CreditEntryType.WORKSHOP_JOINED, -1, "workshop_join:ws_1:$alice:1", "ws_1", "Workshop"),
            CreditLedgerEntry("r1", CreditEntryType.WEEKLY_REFILL, 2, refillKey, "2026-12-20", "Sunday credits refill"),
            CreditLedgerEntry("r2", CreditEntryType.WEEKLY_REFILL, 2, refillKey, "2026-12-20", "Sunday credits refill")
        )
        val after = calculateTimeCreditSummary(entries)
        assertEquals(8, after.earned)
        assertEquals(1, after.spent)
        assertEquals(7, after.balance)

        // Empty synced ledger without fallback returns 0
        val emptySynced = calculateTimeCreditSummary(emptyList(), fallbackStarterCredits = 0)
        assertEquals(0, emptySynced.earned)
        assertEquals(0, emptySynced.spent)
        assertEquals(0, emptySynced.balance)
    }

    @Test
    fun forgedHistoryInsertIsRejectedAndCreditStatusLabelsAreBlocked() {
        val restrictedLabels = listOf(
            "Earned", "earned", "  EARNED  ",
            "Completed", "completed",
            "Taught", "taught",
            "Spent", "spent",
            "Learned", "learned",
            "Refill", "Refilled",
            "Refund", "Refunded",
            "Credit"
        )
        restrictedLabels.forEach { label ->
            assertTrue(isRestrictedCreditHistoryStatus(label), "Expected restricted: '$label'")
            assertFalse(isClientAllowedHistoryStatus(label), "Expected blocked: '$label'")
        }

        val allowedLabels = listOf("Sent", "Seen", "Accepted", "Declined", "Scheduled", "Active")
        allowedLabels.forEach { label ->
            assertFalse(isRestrictedCreditHistoryStatus(label), "Expected allowed: '$label'")
            assertTrue(isClientAllowedHistoryStatus(label), "Expected allowed: '$label'")
        }

        // Direct client insert of forged credit history rows must fail immediately
        val backend = SupabaseBackend()
        val forgedStatuses = listOf("Earned", "Completed", "Taught", "Spent", "Learned")
        runBlocking {
            forgedStatuses.forEach { status ->
                val result = backend.insertHistoryLog(
                    HistoryLogRow(
                        id = "forged_$status",
                        userId = "11111111-1111-1111-1111-111111111111",
                        title = "Forged credit",
                        subtitle = "Exploit attempt",
                        dateLabel = "Now",
                        statusLabel = status
                    )
                )
                assertTrue(result.isFailure, "Forged history insert with status '$status' must fail")
                assertTrue(
                    result.exceptionOrNull() is IllegalArgumentException,
                    "Expected client guard IllegalArgumentException for '$status', got ${result.exceptionOrNull()}"
                )
            }
        }
    }

    @Test
    fun creditIdempotencyKeysAndDtosSerializeCleanly() {
        val aliceUpper = "11111111-1111-1111-1111-111111111111".uppercase()
        val aliceLower = aliceUpper.lowercase()
        assertEquals(
            "class_complete:cls_1:$aliceLower",
            classCompletionIdempotencyKey("  cls_1 ", aliceUpper)
        )
        assertEquals(
            "weekly_refill:2026-12-20:$aliceLower",
            weeklyRefillIdempotencyKey(" 2026-12-20 ", aliceUpper)
        )

        val ledgerRow = CreditLedgerRow(
            id = "cls_1_11111111",
            userId = aliceLower,
            entryType = "CLASS_COMPLETED",
            amount = 1,
            idempotencyKey = classCompletionIdempotencyKey("cls_1", aliceLower),
            referenceId = "cls_1",
            title = "Completed: Guitar",
            subtitle = "Bob · 5★",
            dateLabel = "Just now",
            createdAt = "2026-12-25T10:00:00Z"
        )
        val encodedLedger = Json.encodeToString(ledgerRow)
        assertTrue(encodedLedger.contains("\"entry_type\":\"CLASS_COMPLETED\""))
        assertTrue(encodedLedger.contains("\"idempotency_key\":\"class_complete:cls_1:$aliceLower\""))
        assertEquals(ledgerRow, tolerantJson.decodeFromString<CreditLedgerRow>(encodedLedger))

        val rpcJson = """
            {"applied":false,"duplicate":true,"amount_added":0,"awaiting_partner_confirmation":false,"earned":5,"spent":1,"balance":4,"week_start":"2026-12-20","next_refill_at":"2026-12-27T00:00:00+00:00"}
        """.trimIndent()
        val rpc = tolerantJson.decodeFromString<CreditRpcResult>(rpcJson)
        assertFalse(rpc.applied)
        assertTrue(rpc.duplicate)
        assertEquals(4, rpc.balance)
        assertEquals("2026-12-20", rpc.weekStart)

        val regRow = WorkshopRegistrationRow(
            workshopId = "ws_photography",
            userId = aliceLower,
            status = "JOINED",
            joinCount = 2
        )
        assertEquals(regRow, tolerantJson.decodeFromString<WorkshopRegistrationRow>(Json.encodeToString(regRow)))

        val legacyClassJson = """
            {"id":"c1","user_id":"$aliceLower","month_name":"July","day_of_month":1,"year":2026,"timing_label":"4:00 - 6:00 pm","partner_name":"Bob","topic":"Guitar"}
        """.trimIndent()
        val decodedClass = tolerantJson.decodeFromString<ScheduledClassRow>(legacyClassJson)
        assertNull(decodedClass.partnerId)
        assertNull(decodedClass.completedAt)
        assertEquals("scheduled", decodedClass.status)

        val statusClassRow = ScheduledClassRow(
            id = "c2",
            userId = aliceLower,
            partnerId = "22222222-2222-2222-2222-222222222222",
            monthName = "July",
            dayOfMonth = 2,
            year = 2026,
            timingLabel = "5:00 - 6:00 pm",
            partnerName = "Bob",
            topic = "Piano",
            status = "completed",
            completedAt = "2026-12-25T12:00:00Z"
        )
        val encodedStatusClass = Json.encodeToString(statusClassRow)
        assertTrue(encodedStatusClass.contains("\"status\":\"completed\""))
        assertEquals(statusClassRow, tolerantJson.decodeFromString<ScheduledClassRow>(encodedStatusClass))

        val classRpcJson = """
            {"applied":true,"duplicate":false,"amount_added":1,"awaiting_partner_confirmation":false,"earned":6,"spent":0,"balance":6,"class_status":"completed"}
        """.trimIndent()
        val classRpc = tolerantJson.decodeFromString<CreditRpcResult>(classRpcJson)
        assertEquals("completed", classRpc.classStatus)

        val completionRow = ClassCompletionRow(classId = "c2", userId = aliceLower)
        assertEquals(completionRow, tolerantJson.decodeFromString<ClassCompletionRow>(Json.encodeToString(completionRow)))

        val cancelRpc = tolerantJson.decodeFromString<CancelClassRpcResult>(
            """{"id":"c3","status":"cancelled","changed":true}"""
        )
        assertEquals("c3", cancelRpc.id)
        assertEquals("cancelled", cancelRpc.status)
        assertTrue(cancelRpc.changed)
    }

    @Test
    fun completedAndCancelledClassesDoNotReturnAfterSyncAndSecondCompletionIsBlocked() {
        val alice = "11111111-1111-1111-1111-111111111111"
        val bob = "22222222-2222-2222-2222-222222222222"

        // Status resolution handles explicit statuses and legacy completed_at rows
        assertEquals(ScheduledClassStatus.SCHEDULED, resolveScheduledClassStatus("scheduled", null))
        assertEquals(ScheduledClassStatus.SCHEDULED, resolveScheduledClassStatus(null, null))
        assertEquals(ScheduledClassStatus.COMPLETED, resolveScheduledClassStatus("completed", "2026-12-25T12:00:00Z"))
        assertEquals(ScheduledClassStatus.COMPLETED, resolveScheduledClassStatus("scheduled", "2026-12-25T12:00:00Z"))
        assertEquals(ScheduledClassStatus.CANCELLED, resolveScheduledClassStatus("cancelled", null))
        assertEquals(ScheduledClassStatus.CANCELLED, resolveScheduledClassStatus("canceled", null))

        val starter = CreditLedgerEntry(
            id = "starter_$alice",
            entryType = CreditEntryType.STARTER,
            amount = 5,
            idempotencyKey = "starter:$alice",
            title = "Starter credits"
        )
        val scheduledSolo = ScheduledClass(
            id = "cls_solo_1",
            monthName = "December",
            dayOfMonth = 25,
            year = 2026,
            timingLabel = "4:00 - 5:00 pm",
            totalDays = 1,
            gapDays = 0,
            note = "",
            partnerName = "Robbie Harrison",
            topic = "Guitar Basics",
            status = ScheduledClassStatus.SCHEDULED
        )
        val cancelledClass = scheduledSolo.copy(
            id = "cls_cancelled_1",
            topic = "Cancelled Lesson",
            status = ScheduledClassStatus.CANCELLED
        )
        val peerClass = scheduledSolo.copy(
            id = "cls_peer_1",
            partnerId = bob,
            topic = "Peer Python Swap",
            status = ScheduledClassStatus.SCHEDULED
        )

        // Before completion: scheduled solo & peer classes are active; cancelled is hidden
        assertTrue(isActiveScheduledClass(scheduledSolo))
        assertFalse(isActiveScheduledClass(cancelledClass))
        val initialActive = filterActiveScheduledClasses(listOf(scheduledSolo, cancelledClass, peerClass))
        assertEquals(listOf("cls_solo_1", "cls_peer_1"), initialActive.map { it.id })

        // First completion attempt on active solo class is allowed
        assertEquals(
            ClassCompletionGuard.ALLOW,
            evaluateClassCompletionGuard(
                scheduledClass = scheduledSolo,
                completedClassIds = emptySet(),
                cancelledClassIds = setOf(cancelledClass.id),
                creditedClassIds = emptySet(),
                userConfirmedClassIds = emptySet(),
                inFlightClassIds = emptySet()
            )
        )
        // Concurrent double-tap while first RPC is in flight is blocked
        assertEquals(
            ClassCompletionGuard.IN_FLIGHT,
            evaluateClassCompletionGuard(
                scheduledClass = scheduledSolo,
                completedClassIds = emptySet(),
                cancelledClassIds = setOf(cancelledClass.id),
                creditedClassIds = emptySet(),
                userConfirmedClassIds = emptySet(),
                inFlightClassIds = setOf(scheduledSolo.id)
            )
        )
        // Attempting to complete a cancelled class is blocked
        assertEquals(
            ClassCompletionGuard.CANCELLED,
            evaluateClassCompletionGuard(
                scheduledClass = cancelledClass,
                completedClassIds = emptySet(),
                cancelledClassIds = setOf(cancelledClass.id),
                creditedClassIds = emptySet(),
                userConfirmedClassIds = emptySet(),
                inFlightClassIds = emptySet()
            )
        )

        // Peer class: Alice confirms first -> waits for Bob, duplicate tap blocked
        assertEquals(
            ClassCompletionGuard.AWAITING_PARTNER,
            evaluateClassCompletionGuard(
                scheduledClass = peerClass,
                completedClassIds = emptySet(),
                cancelledClassIds = setOf(cancelledClass.id),
                creditedClassIds = emptySet(),
                userConfirmedClassIds = setOf(peerClass.id),
                inFlightClassIds = emptySet()
            )
        )

        // Simulate backend atomic transaction: status -> completed + unique credit ledger row
        val completedSoloFromServer = scheduledSolo.copy(
            status = ScheduledClassStatus.COMPLETED,
            completedAt = "2026-12-25T13:00:00Z"
        )
        val soloCreditEvent = CreditLedgerEntry(
            id = "cls_${scheduledSolo.id}_${alice.take(8)}",
            entryType = CreditEntryType.CLASS_COMPLETED,
            amount = 1,
            idempotencyKey = classCompletionIdempotencyKey(scheduledSolo.id, alice),
            referenceId = scheduledSolo.id,
            title = "Completed: ${scheduledSolo.topic}"
        )
        val ledgerAfterSync = listOf(starter, soloCreditEvent, soloCreditEvent)
        val creditedIds = extractCreditedClassIds(ledgerAfterSync)
        assertEquals(setOf("cls_solo_1"), creditedIds)
        val summary = calculateTimeCreditSummary(ledgerAfterSync)
        assertEquals(6, summary.earned)
        assertEquals(6, summary.balance)

        // Simulated sync & restart: completed solo class does NOT return
        val afterRestart = filterActiveScheduledClasses(
            syncedClasses = listOf(completedSoloFromServer, cancelledClass, peerClass),
            creditedClassIds = creditedIds
        )
        assertEquals(listOf("cls_peer_1"), afterRestart.map { it.id })

        // Even if a stale cache/row still reports status=scheduled, the credit event prevents resurrection
        val afterStaleSync = filterActiveScheduledClasses(
            syncedClasses = listOf(scheduledSolo, cancelledClass, peerClass),
            creditedClassIds = creditedIds
        )
        assertEquals(listOf("cls_peer_1"), afterStaleSync.map { it.id })

        // Second completion attempt after sync/restart is blocked both via server status and credit event
        assertEquals(
            ClassCompletionGuard.ALREADY_COMPLETED,
            evaluateClassCompletionGuard(
                scheduledClass = completedSoloFromServer,
                completedClassIds = setOf(completedSoloFromServer.id),
                cancelledClassIds = setOf(cancelledClass.id),
                creditedClassIds = creditedIds,
                userConfirmedClassIds = emptySet(),
                inFlightClassIds = emptySet()
            )
        )
        assertEquals(
            ClassCompletionGuard.ALREADY_COMPLETED,
            evaluateClassCompletionGuard(
                scheduledClass = scheduledSolo,
                completedClassIds = emptySet(),
                cancelledClassIds = emptySet(),
                creditedClassIds = creditedIds,
                userConfirmedClassIds = emptySet(),
                inFlightClassIds = emptySet()
            )
        )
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
    fun sundayRolloutCalculatesCountdownAndRefillBoundary() {
        val sundayStart = 1_700_000_000_000L
        val nextSunday = sundayStart + WEEKLY_CYCLE_MILLIS
        val status = calculateWeeklyRolloutStatus(
            weekStartSundayMs = sundayStart,
            nextSundayMs = nextSunday,
            nowMs = sundayStart + (3L * 24L * 60L * 60L * 1000L)
        )
        assertEquals(4, status.remainingDays)
        assertTrue(status.countdownLabel.contains("4 days"))
        assertFalse(shouldTriggerSundayRefill(sundayStart, sundayStart))
        assertTrue(shouldTriggerSundayRefill(sundayStart, nextSunday))
    }

    @Test
    fun publicCopySanitizerRemovesInternalTechTerms() {
        val cleaned = sanitizePublicCopy("Kotlin Multiplatform & Swift using Compose Multiplatform and Supabase")
        assertFalse(cleaned.contains("Kotlin", ignoreCase = true))
        assertFalse(cleaned.contains("Compose", ignoreCase = true))
        assertFalse(cleaned.contains("Supabase", ignoreCase = true))
    }

    @Test
    fun canonicalDirectThreadIdIsSymmetricForBothUsers() {
        val userA = "11111111-1111-1111-1111-111111111111"
        val userB = "22222222-2222-2222-2222-222222222222"
        assertTrue(isUuid(userA))
        assertTrue(isUuid(userB.uppercase()))
        assertFalse(isUuid("robbie_harrison"))
        assertEquals(
            canonicalDirectThreadId(userA, userB),
            canonicalDirectThreadId(userB.uppercase(), userA)
        )
        assertEquals("dm_${userA}_${userB}", canonicalDirectThreadId(userB, userA))
    }

    @Test
    fun peerToPeerChatResolvesPartnerTitleUnreadAndSenderPerParticipant() {
        val alice = "11111111-1111-1111-1111-111111111111"
        val bob = "22222222-2222-2222-2222-222222222222"

        // Partner ID resolves correctly from either side
        assertEquals(bob, resolveThreadPartnerId(alice, alice, bob, bob))
        assertEquals(alice, resolveThreadPartnerId(bob, alice, bob, bob))
        assertEquals("robbie_harrison", resolveThreadPartnerId(alice, alice, null, "robbie_harrison"))

        // Display title never shows the user's own name
        assertEquals(
            "Bob",
            resolveThreadDisplayTitle(alice, alice, bob, "Alice", "Bob", "Bob")
        )
        assertEquals(
            "Alice",
            resolveThreadDisplayTitle(bob, alice, bob, "Alice", "Bob", "Bob")
        )

        // Unread state is tracked independently per participant
        assertFalse(resolveThreadUnreadForUser(alice, alice, bob, hasUnread = true, userUnread = false, peerUnread = true))
        assertTrue(resolveThreadUnreadForUser(bob, alice, bob, hasUnread = true, userUnread = false, peerUnread = true))

        // Sender side resolves from sender_id instead of legacy sender_is_me flag
        assertTrue(resolveMessageSenderIsMe(alice, alice, alice, legacySenderIsMe = true, isWelcomeBanner = false))
        assertFalse(resolveMessageSenderIsMe(bob, alice, alice, legacySenderIsMe = true, isWelcomeBanner = false))
        assertFalse(resolveMessageSenderIsMe(alice, alice, alice, legacySenderIsMe = true, isWelcomeBanner = true))
        // Legacy fallback when sender_id is null
        assertTrue(resolveMessageSenderIsMe(alice, null, alice, legacySenderIsMe = true, isWelcomeBanner = false))
        assertFalse(resolveMessageSenderIsMe(bob, null, alice, legacySenderIsMe = true, isWelcomeBanner = false))
    }

    @Test
    fun chatDtosDecodeBothNewAndLegacyPayloads() {
        val legacyThread = """
            {"id":"t1","user_id":"11111111-1111-1111-1111-111111111111","mentor_id":"robbie_harrison","title":"Robbie","subtitle_preview":"Hi","time_label":"10:00","avatar_key":"avatar_robbie","is_online":true,"has_unread":true}
        """.trimIndent()
        val decodedThread = tolerantJson.decodeFromString<ChatThreadRow>(legacyThread)
        assertNull(decodedThread.peerId)
        assertTrue(decodedThread.hasUnread)
        assertFalse(decodedThread.peerUnread)

        val newMsg = ChatMessageRow(
            id = "m1",
            threadId = "dm_1_2",
            userId = "11111111-1111-1111-1111-111111111111",
            senderId = "11111111-1111-1111-1111-111111111111",
            recipientId = "22222222-2222-2222-2222-222222222222",
            senderName = "Alice",
            senderIsMe = true,
            body = "Hey Bob!",
            timestampLabel = "10:05"
        )
        val encoded = Json.encodeToString(newMsg)
        assertTrue(encoded.contains("\"sender_id\":\"11111111-1111-1111-1111-111111111111\""))
        assertTrue(encoded.contains("\"recipient_id\":\"22222222-2222-2222-2222-222222222222\""))
        assertTrue(encoded.contains("\"sender_name\":\"Alice\""))
        val decodedMsg = tolerantJson.decodeFromString<ChatMessageRow>(encoded)
        assertEquals(newMsg, decodedMsg)
    }

    @Test
    fun selectingHomeTabAlwaysResetsBackStackToHome() {
        // Already at clean Home root -> no-op
        assertNull(resolveBottomTabBackStack(BottomTab.HOME, listOf(AppRoute.Home)))

        // Sub-routes that visually keep Home tab highlighted still navigate back to Home
        assertEquals(
            listOf(AppRoute.Home),
            resolveBottomTabBackStack(BottomTab.HOME, listOf(AppRoute.Home, AppRoute.Community()))
        )
        assertEquals(
            listOf(AppRoute.Home),
            resolveBottomTabBackStack(BottomTab.HOME, listOf(AppRoute.Home, AppRoute.TimeTable))
        )
        assertEquals(
            listOf(AppRoute.Home),
            resolveBottomTabBackStack(BottomTab.HOME, listOf(AppRoute.Home, AppRoute.Account, AppRoute.TimeTable))
        )

        // Deep stacks, other tabs, and duplicate Home entries reset cleanly to [Home]
        assertEquals(
            listOf(AppRoute.Home),
            resolveBottomTabBackStack(BottomTab.HOME, listOf(AppRoute.Home, AppRoute.Account))
        )
        assertEquals(
            listOf(AppRoute.Home),
            resolveBottomTabBackStack(BottomTab.HOME, listOf(AppRoute.Home, AppRoute.Messages, AppRoute.ChatThread("t1")))
        )
        assertEquals(
            listOf(AppRoute.Home),
            resolveBottomTabBackStack(BottomTab.HOME, listOf(AppRoute.Home, AppRoute.Account, AppRoute.Home))
        )
        assertEquals(
            listOf(AppRoute.Home),
            resolveBottomTabBackStack(BottomTab.HOME, listOf(AppRoute.Admin))
        )

        // Sub-state routes for Explore and Swaps reset to their default tab root
        assertEquals(
            listOf(AppRoute.Home, AppRoute.Search()),
            resolveBottomTabBackStack(
                BottomTab.EXPLORE,
                listOf(AppRoute.Home, AppRoute.Search(initialQuery = "guitar", showResultsImmediately = true))
            )
        )
        assertNull(resolveBottomTabBackStack(BottomTab.EXPLORE, listOf(AppRoute.Home, AppRoute.Search())))
        assertEquals(
            listOf(AppRoute.Home, AppRoute.Swap(SwapTab.RECEIVED)),
            resolveBottomTabBackStack(BottomTab.SWAP, listOf(AppRoute.Home, AppRoute.Swap(SwapTab.SEND)))
        )
        assertNull(resolveBottomTabBackStack(BottomTab.SWAP, listOf(AppRoute.Home, AppRoute.Swap(SwapTab.RECEIVED))))
    }

    @Test
    fun peerToPeerSwapResolvesDirectionPartnerAndNotificationsPerParticipant() {
        val alice = "11111111-1111-1111-1111-111111111111"
        val bob = "22222222-2222-2222-2222-222222222222"

        // Direction resolves from sender/recipient IDs rather than sender-written flag
        assertTrue(resolveSwapIsSentByMe(alice, alice, bob, legacyIsSentByMe = true))
        assertFalse(resolveSwapIsSentByMe(bob, alice, bob, legacyIsSentByMe = true))
        // Legacy fallback when recipient_id is null
        assertTrue(resolveSwapIsSentByMe(alice, alice, null, legacyIsSentByMe = true))
        assertFalse(resolveSwapIsSentByMe(bob, alice, null, legacyIsSentByMe = true))

        // Partner ID and display name show the OTHER participant on each device
        assertEquals(bob, resolveSwapPartnerId(alice, alice, bob, bob))
        assertEquals(alice, resolveSwapPartnerId(bob, alice, bob, bob))
        assertEquals("robbie_harrison", resolveSwapPartnerId(alice, alice, null, "robbie_harrison"))
        assertEquals("Bob", resolveSwapPartnerName(alice, alice, bob, "Alice", "Bob"))
        assertEquals("Alice", resolveSwapPartnerName(bob, alice, bob, "Alice", "Bob"))
        assertEquals("Dr. Bob", resolveSwapPartnerName(alice, alice, bob, "Alice", "Bob", resolvedMentorName = "Dr. Bob"))

        // Instant notifications fire for the recipient on new pending/seen swaps, never self
        assertTrue(shouldNotifyIncomingSwap(bob, alice, bob, SwapStatus.PENDING, isBrandNew = true))
        assertTrue(shouldNotifyIncomingSwap(bob, alice, bob, SwapStatus.SEEN, isBrandNew = true))
        assertFalse(shouldNotifyIncomingSwap(bob, alice, bob, SwapStatus.PENDING, isBrandNew = false))
        assertFalse(shouldNotifyIncomingSwap(bob, alice, bob, SwapStatus.ACCEPTED, isBrandNew = true))
        assertFalse(shouldNotifyIncomingSwap(alice, alice, bob, SwapStatus.PENDING, isBrandNew = true))
        assertFalse(shouldNotifyIncomingSwap(bob, alice, null, SwapStatus.PENDING, isBrandNew = true))

        // Sender receives instant notification when recipient accepts or declines
        assertTrue(shouldNotifySwapStatusUpdate(alice, alice, bob, SwapStatus.PENDING, SwapStatus.ACCEPTED))
        assertTrue(shouldNotifySwapStatusUpdate(alice, alice, bob, SwapStatus.PENDING, SwapStatus.DECLINED))
        assertFalse(shouldNotifySwapStatusUpdate(alice, alice, bob, SwapStatus.PENDING, SwapStatus.PENDING))
        assertFalse(shouldNotifySwapStatusUpdate(alice, alice, bob, null, SwapStatus.ACCEPTED))
        assertFalse(shouldNotifySwapStatusUpdate(bob, alice, bob, SwapStatus.PENDING, SwapStatus.ACCEPTED))

        // Note summary strips private message body after pipe
        assertEquals(
            "Guitar ↔ UI/UX • Fri 6 pm • Online",
            parseSwapSummary("Guitar ↔ UI/UX • Fri 6 pm • Online | Hey would love to learn!")
        )
        assertEquals("Skill swap request", parseSwapSummary("   "))

        val entry = SwapEntry(
            id = "swap_1",
            mentorId = alice,
            isSentByMe = false,
            status = SwapStatus.PENDING,
            senderId = alice,
            recipientId = bob,
            senderName = "Alice",
            recipientName = "Bob"
        )
        assertEquals("Alice", entry.partnerDisplayName())
        assertEquals("Alice Verified", entry.partnerDisplayName("Alice Verified"))
    }

    @Test
    fun swapRequestDtoDecodesBothNewAndLegacyPayloads() {
        val legacySwap = """
            {"id":"s1","user_id":"11111111-1111-1111-1111-111111111111","mentor_id":"robbie_harrison","is_sent_by_me":true,"status":"PENDING","note":"Guitar swap"}
        """.trimIndent()
        val decodedLegacy = tolerantJson.decodeFromString<SwapRequestRow>(legacySwap)
        assertNull(decodedLegacy.recipientId)
        assertEquals("", decodedLegacy.senderName)
        assertEquals("PENDING", decodedLegacy.status)

        val peerSwap = SwapRequestRow(
            id = "s2",
            userId = "11111111-1111-1111-1111-111111111111",
            senderId = "11111111-1111-1111-1111-111111111111",
            recipientId = "22222222-2222-2222-2222-222222222222",
            mentorId = "22222222-2222-2222-2222-222222222222",
            senderName = "Alice",
            recipientName = "Bob",
            teachSkill = "Python",
            learnSkill = "Piano",
            proposedTime = "Sat 5 pm",
            mode = "Online",
            message = "Excited to swap!",
            isSentByMe = true,
            status = "PENDING",
            note = formatSwapNote("Python", "Piano", "Sat 5 pm", "Online", "Excited to swap!")
        )
        val encoded = Json.encodeToString(peerSwap)
        assertTrue(encoded.contains("\"sender_id\":\"11111111-1111-1111-1111-111111111111\""))
        assertTrue(encoded.contains("\"recipient_id\":\"22222222-2222-2222-2222-222222222222\""))
        assertTrue(encoded.contains("\"teach_skill\":\"Python\""))
        assertTrue(encoded.contains("\"learn_skill\":\"Piano\""))
        assertTrue(encoded.contains("\"proposed_time\":\"Sat 5 pm\""))
        assertTrue(encoded.contains("\"mode\":\"Online\""))
        assertTrue(encoded.contains("\"message\":\"Excited to swap!\""))
        assertTrue(encoded.contains("\"sender_name\":\"Alice\""))
        assertTrue(encoded.contains("\"recipient_name\":\"Bob\""))
        val decodedPeer = tolerantJson.decodeFromString<SwapRequestRow>(encoded)
        assertEquals(peerSwap, decodedPeer)
        assertEquals("11111111-1111-1111-1111-111111111111", decodedLegacy.effectiveSenderId)
        assertEquals("", decodedLegacy.teachSkill)
    }

    @Test
    fun swapLifecyclePermissionsAndTwoAccountFlowMatchRls() {
        val alice = "11111111-1111-1111-1111-111111111111"
        val bob = "22222222-2222-2222-2222-222222222222"
        val charlie = "33333333-3333-3333-3333-333333333333"

        // Pending request: only recipient (Bob) can accept or decline
        assertFalse(canAcceptOrDeclineSwap(alice, alice, bob, SwapStatus.PENDING))
        assertTrue(canAcceptOrDeclineSwap(bob, alice, bob, SwapStatus.PENDING))
        assertTrue(canAcceptOrDeclineSwap(bob, alice, bob, SwapStatus.SEEN))
        assertFalse(canAcceptOrDeclineSwap(charlie, alice, bob, SwapStatus.PENDING))
        // Once accepted or declined, even recipient cannot re-transition
        assertFalse(canAcceptOrDeclineSwap(bob, alice, bob, SwapStatus.ACCEPTED))
        assertFalse(canAcceptOrDeclineSwap(bob, alice, bob, SwapStatus.DECLINED))

        // Pending request: only sender (Alice) can withdraw
        assertTrue(canWithdrawPendingSwap(alice, alice, SwapStatus.PENDING))
        assertTrue(canWithdrawPendingSwap(alice, alice, SwapStatus.SEEN))
        assertFalse(canWithdrawPendingSwap(bob, alice, SwapStatus.PENDING))
        assertFalse(canWithdrawPendingSwap(charlie, alice, SwapStatus.PENDING))
        assertFalse(canWithdrawPendingSwap(alice, alice, SwapStatus.ACCEPTED))
        assertFalse(canWithdrawPendingSwap(alice, alice, SwapStatus.DECLINED))

        // Two-account accept & decline status notification flow
        assertTrue(shouldNotifyIncomingSwap(bob, alice, bob, SwapStatus.PENDING, isBrandNew = true))
        assertTrue(shouldNotifySwapStatusUpdate(alice, alice, bob, SwapStatus.PENDING, SwapStatus.ACCEPTED))
        assertTrue(shouldNotifySwapStatusUpdate(alice, alice, bob, SwapStatus.PENDING, SwapStatus.DECLINED))

        // Structured note formatting round-trip
        assertEquals(
            "Python ↔ Guitar • Fri 6 pm • Online | See you then",
            formatSwapNote("Python", "Guitar", "Fri 6 pm", "Online", "See you then")
        )
        assertEquals(
            "Python ↔ Guitar • Fri 6 pm • Online",
            formatSwapNote("Python", "Guitar", "Fri 6 pm", "Online", "   ")
        )
        assertEquals("Skill swap request", formatSwapNote("", "", "", "", ""))
    }

    @Test
    fun chatParticipantAuthorizationAndTwoAccountFlowMatchRls() {
        val alice = "11111111-1111-1111-1111-111111111111"
        val bob = "22222222-2222-2222-2222-222222222222"
        val charlie = "33333333-3333-3333-3333-333333333333"

        val threadId = canonicalDirectThreadId(alice, bob)
        assertEquals(threadId, canonicalDirectThreadId(bob, alice))

        // Only thread participants (Alice & Bob) can read; non-participant (Charlie) cannot
        assertTrue(isChatThreadParticipant(alice, alice, bob))
        assertTrue(isChatThreadParticipant(bob, alice, bob))
        assertFalse(isChatThreadParticipant(charlie, alice, bob))
        assertFalse(isChatThreadParticipant("", alice, bob))

        // Solo/catalog mentor thread (peer_id = null) is visible only to its creator
        assertTrue(isChatThreadParticipant(alice, alice, null))
        assertFalse(isChatThreadParticipant(bob, alice, null))
        assertFalse(isChatThreadParticipant(charlie, alice, null))

        // Insert authorization: participants may send only as themselves; non-participants & spoofing rejected
        assertTrue(canSendChatMessage(alice, alice, bob, alice))
        assertTrue(canSendChatMessage(bob, alice, bob, bob))
        assertFalse(canSendChatMessage(bob, alice, bob, alice))
        assertFalse(canSendChatMessage(alice, alice, bob, bob))
        assertFalse(canSendChatMessage(charlie, alice, bob, charlie))
        assertFalse(canSendChatMessage(charlie, alice, bob, alice))
        assertTrue(canSendChatMessage(alice, alice, null, alice))
        assertFalse(canSendChatMessage(bob, alice, null, bob))

        // Recipient resolution is always the other thread participant
        assertEquals(bob, resolveChatRecipientId(alice, alice, bob))
        assertEquals(alice, resolveChatRecipientId(bob, alice, bob))
        assertNull(resolveChatRecipientId(charlie, alice, bob))
        assertNull(resolveChatRecipientId(alice, alice, null, fallbackMentorId = "robbie_harrison"))
        assertEquals(bob, resolveChatRecipientId(alice, alice, null, fallbackMentorId = bob))
        assertNull(resolveChatRecipientId(alice, alice, null, fallbackMentorId = alice))

        // Bidirectional two-account message flow (Alice -> Bob, Bob -> Alice)
        val msgFromAlice = ChatMessageRow(
            id = "m_alice_1",
            threadId = threadId,
            userId = alice,
            senderId = alice,
            recipientId = resolveChatRecipientId(alice, alice, bob),
            senderName = "Alice",
            senderIsMe = true,
            body = "Hi Bob, ready for our guitar swap?",
            timestampLabel = "10:00",
            createdAt = "2026-12-25T10:00:00Z"
        )
        val msgFromBob = ChatMessageRow(
            id = "m_bob_1",
            threadId = threadId,
            userId = bob,
            senderId = bob,
            recipientId = resolveChatRecipientId(bob, alice, bob),
            senderName = "Bob",
            senderIsMe = true,
            body = "Yes! See you at 6 pm.",
            timestampLabel = "10:01",
            createdAt = "2026-12-25T10:01:00Z"
        )

        // Required schema fields serialize cleanly
        val encodedAlice = Json.encodeToString(msgFromAlice)
        assertTrue(encodedAlice.contains("\"thread_id\":\"$threadId\""))
        assertTrue(encodedAlice.contains("\"sender_id\":\"$alice\""))
        assertTrue(encodedAlice.contains("\"body\":\"Hi Bob, ready for our guitar swap?\""))
        assertTrue(encodedAlice.contains("\"created_at\":\"2026-12-25T10:00:00Z\""))

        // Sender side resolves accurately on BOTH devices despite sender_is_me = true in DB
        assertTrue(resolveMessageSenderIsMe(alice, msgFromAlice.senderId, msgFromAlice.userId, msgFromAlice.senderIsMe, false))
        assertFalse(resolveMessageSenderIsMe(bob, msgFromAlice.senderId, msgFromAlice.userId, msgFromAlice.senderIsMe, false))
        assertFalse(resolveMessageSenderIsMe(alice, msgFromBob.senderId, msgFromBob.userId, msgFromBob.senderIsMe, false))
        assertTrue(resolveMessageSenderIsMe(bob, msgFromBob.senderId, msgFromBob.userId, msgFromBob.senderIsMe, false))
    }

    @Test
    fun adminAccessRequiresTrustedBackendRoleAndRejectsNormalAccountOrProfileSpoofing() {
        val alice = "11111111-1111-1111-1111-111111111111"
        val bob = "22222222-2222-2222-2222-222222222222"

        // Normal account with admin-like email and editable occupation set to "Admin" gets NO admin access
        val spoofedProfile = UserProfile(
            firstName = "Alice",
            lastName = "Tester",
            username = "alice_t",
            email = "admin.alice@skillcircle.app",
            occupation = "Admin"
        )
        assertEquals("Admin", spoofedProfile.occupation)
        assertTrue(spoofedProfile.email.contains("admin"))
        assertFalse(resolveHasAdminRole(currentUserId = alice))
        assertFalse(resolveHasAdminRole(currentUserId = alice, backendRoles = setOf("user")))
        assertFalse(resolveHasAdminRole(currentUserId = alice, rpcIsAdmin = false))
        assertFalse(resolveHasAdminRole(currentUserId = alice, appMetadataRole = "user"))
        assertFalse(resolveHasAdminRole(currentUserId = alice, appMetadataRoles = listOf("user")))

        // Non-exact or unknown role strings are never accepted as admin
        assertEquals(
            setOf("user"),
            normalizeTrustedRoles(listOf("USER", "super_admin", "admin_candidate", "not_admin", "owner", ""))
        )
        assertFalse(resolveHasAdminRole(currentUserId = alice, backendRoles = setOf("super_admin", "not_admin")))
        assertFalse(resolveHasAdminRole(currentUserId = alice, appMetadataRole = "super_admin"))
        assertFalse(resolveHasAdminRole(currentUserId = alice, appMetadataRoles = listOf("admin_candidate")))

        // Role rows belonging to a different user are ignored
        val bobAdminRows = listOf(bob to "admin", alice to "user")
        val aliceRoles = extractRolesForUser(currentUserId = alice, roleAssignments = bobAdminRows)
        assertEquals(setOf("user"), aliceRoles)
        assertFalse(resolveHasAdminRole(currentUserId = alice, backendRoles = aliceRoles))

        // Logged-out viewers fail closed even if stale role values are passed
        assertFalse(resolveHasAdminRole(currentUserId = null, backendRoles = setOf("admin"), rpcIsAdmin = true))
        assertFalse(resolveHasAdminRole(currentUserId = "   ", backendRoles = setOf("admin"), rpcIsAdmin = true))
        assertTrue(extractRolesForUser(currentUserId = null, roleAssignments = listOf(alice to "admin")).isEmpty())

        // Trusted backend sources grant admin strictly when exact 'admin' role or server RPC is true
        val adminRolesForAlice = extractRolesForUser(
            currentUserId = alice,
            roleAssignments = listOf(alice to "  ADMIN ", alice to "user")
        )
        assertEquals(setOf("admin", "user"), adminRolesForAlice)
        assertTrue(resolveHasAdminRole(currentUserId = alice, backendRoles = adminRolesForAlice))
        assertTrue(resolveHasAdminRole(currentUserId = alice, rpcIsAdmin = true))
        assertTrue(resolveHasAdminRole(currentUserId = alice, appMetadataRole = "admin"))
        assertTrue(resolveHasAdminRole(currentUserId = alice, appMetadataRoles = listOf("user", "admin")))

        // DTO serialization round-trips cleanly
        val roleRow = UserRoleRow(userId = alice, role = "admin", grantedAt = "2026-12-25T12:00:00Z")
        val encodedRoleRow = Json.encodeToString(roleRow)
        assertTrue(encodedRoleRow.contains("\"user_id\":\"$alice\""))
        assertTrue(encodedRoleRow.contains("\"role\":\"admin\""))
        assertEquals(roleRow, tolerantJson.decodeFromString<UserRoleRow>(encodedRoleRow))

        val normalRpc = tolerantJson.decodeFromString<AdminRoleRpcResult>("""{"is_admin":false,"roles":["user"]}""")
        assertFalse(normalRpc.isAdmin)
        assertEquals(listOf("user"), normalRpc.roles)

        val adminRpc = tolerantJson.decodeFromString<AdminRoleRpcResult>("""{"is_admin":true,"roles":["admin"]}""")
        assertTrue(adminRpc.isAdmin)
        assertEquals(listOf("admin"), adminRpc.roles)
    }

    @Test
    fun profileWritePayloadExcludesBackendControlledFieldsAndKeepsPublicEdits() {
        val defaultRow = ProfileRow(id = "user-default")
        assertFalse(defaultRow.isPremium)
        assertEquals("plan_3m", defaultRow.selectedPlanId)
        assertEquals(0, defaultRow.swapsCount)
        assertEquals(0, defaultRow.likesCount)
        assertEquals(0f, defaultRow.rating)

        val spoofedRow = ProfileRow(
            id = "user-123",
            username = "alice_dev",
            firstName = "Alice",
            lastName = "Updated",
            phone = "555-0100",
            email = "alice@skillcircle.app",
            dobDay = 12,
            dobMonth = 7,
            dobYear = 1999,
            occupation = "Designer",
            skillOwned = "Figma",
            experienceYears = 4,
            location = "Berlin",
            workLink = "https://example.com/alice",
            description = "Product designer",
            achievements = "Guitar",
            avatarUrl = "https://cdn.example.com/a1.jpg",
            secondaryAvatarUrl = "https://cdn.example.com/a2.jpg",
            isPremium = true,
            selectedPlanId = "plan_12m",
            swapsCount = 9999,
            likesCount = 9999,
            rating = 5.0f,
            language = "Spanish"
        )

        val payload = ProfileUpdatePayload.fromProfileRow(spoofedRow)
        val encoded = Json { encodeDefaults = true }.encodeToJsonElement(
            ProfileUpdatePayload.serializer(),
            payload
        ) as kotlinx.serialization.json.JsonObject

        // All backend-controlled fields must be absent from the client write payload
        for (protectedCol in PROTECTED_PROFILE_COLUMNS) {
            assertFalse(encoded.containsKey(protectedCol), "Write payload must omit $protectedCol")
        }

        // Public editable profile fields are still included for normal profile updates
        assertEquals("user-123", encoded["id"]?.let { (it as kotlinx.serialization.json.JsonPrimitive).content })
        assertEquals("alice_dev", encoded["username"]?.let { (it as kotlinx.serialization.json.JsonPrimitive).content })
        assertEquals("Alice", encoded["first_name"]?.let { (it as kotlinx.serialization.json.JsonPrimitive).content })
        assertEquals("Updated", encoded["last_name"]?.let { (it as kotlinx.serialization.json.JsonPrimitive).content })
        assertEquals("Designer", encoded["occupation"]?.let { (it as kotlinx.serialization.json.JsonPrimitive).content })
        assertEquals("Figma", encoded["skill_owned"]?.let { (it as kotlinx.serialization.json.JsonPrimitive).content })
        assertEquals("Berlin", encoded["location"]?.let { (it as kotlinx.serialization.json.JsonPrimitive).content })
        assertEquals("Spanish", encoded["language"]?.let { (it as kotlinx.serialization.json.JsonPrimitive).content })

        // Even a raw JSON object containing injected trusted keys has them stripped before write
        val injectedJson = Json.encodeToJsonElement(ProfileRow.serializer(), spoofedRow) as kotlinx.serialization.json.JsonObject
        assertTrue(injectedJson.containsKey("is_premium"))
        assertTrue(injectedJson.containsKey("selected_plan_id"))
        assertTrue(injectedJson.containsKey("swaps_count"))
        assertTrue(injectedJson.containsKey("likes_count"))
        assertTrue(injectedJson.containsKey("rating"))

        val sanitized = sanitizeProfileWritePayload(injectedJson)
        for (protectedCol in PROTECTED_PROFILE_COLUMNS) {
            assertFalse(sanitized.containsKey(protectedCol), "Sanitized payload must strip $protectedCol")
        }
        assertEquals("Alice", sanitized["first_name"]?.let { (it as kotlinx.serialization.json.JsonPrimitive).content })
        assertEquals("Berlin", sanitized["location"]?.let { (it as kotlinx.serialization.json.JsonPrimitive).content })
    }

    @Test
    fun savedLoginFlagAndCachedUidCannotBypassFreshAuthCheckOrExposeCachedProfile() {
        val backend = SupabaseBackend()
        val staleUid = "11111111-1111-1111-1111-111111111111"

        runBlocking {
            AppStorageSessionManager.clearAllAuthCache()
            AppStorage.putBoolean("logged_in", true)
            AppStorage.putString("cached_uid", staleUid)
            AppStorage.putString("cached_username_$staleUid", "alice_stale")
            AppStorage.putString("pending_signup_username", "alice_pending")
            backend.cacheProfile(
                ProfileRow(
                    id = staleUid,
                    username = "alice_stale",
                    firstName = "Alice",
                    lastName = "Private",
                    email = "alice@example.com"
                )
            )

            // Saved flags/cached UID without a real stored session do not count as a persisted session
            assertFalse(backend.hasPersistedSession())
            assertNull(backend.persistedUserId())
            assertNull(backend.loadCachedProfile(staleUid))
            assertTrue(backend.hasStaleAuthFlag())

            // Verification rejects stale flags, clears all private cached data, and returns no active user
            val result = backend.verifySession()
            assertEquals(SessionVerificationResult.ExpiredOrRevoked, result)
            assertNull(backend.currentUserId())
            assertFalse(AppStorage.getBoolean("logged_in", false))
            assertEquals("", AppStorage.getString("cached_uid", ""))
            assertEquals("", AppStorage.getString("cached_profile_json", ""))
            assertEquals("", AppStorage.getString("cached_username_$staleUid", ""))
            assertEquals("", AppStorage.getString("pending_signup_username", ""))
            assertNull(backend.loadCachedProfile(staleUid))

            // deleteSession also clears private cached data & logged_in flag
            val storedSession = UserSession(
                accessToken = "expired-access-token",
                refreshToken = "revoked-refresh-token",
                expiresIn = 3600L,
                tokenType = "bearer",
                user = UserInfo(aud = "authenticated", id = staleUid)
            )
            AppStorageSessionManager.saveSession(storedSession)
            AppStorage.putBoolean("logged_in", true)
            backend.cacheProfile(ProfileRow(id = staleUid, firstName = "Alice"))
            assertTrue(backend.hasPersistedSession())
            assertEquals(staleUid, backend.persistedUserId())
            assertEquals("Alice", backend.loadCachedProfile(staleUid)?.firstName)

            AppStorageSessionManager.deleteSession()
            assertFalse(backend.hasPersistedSession())
            assertNull(backend.persistedUserId())
            assertNull(backend.loadCachedProfile(staleUid))
            assertFalse(AppStorage.getBoolean("logged_in", false))
            assertEquals("", AppStorage.getString("cached_uid", ""))
            assertEquals("", AppStorage.getString("cached_profile_json", ""))

            // Blank-token session payload is not treated as a persisted session
            AppStorageSessionManager.saveSession(
                UserSession(
                    accessToken = "",
                    refreshToken = "",
                    expiresIn = 0L,
                    tokenType = "bearer",
                    user = UserInfo(aud = "authenticated", id = staleUid)
                )
            )
            assertFalse(backend.hasPersistedSession())
            AppStorageSessionManager.clearAllAuthCache()
        }
    }

    @Test
    fun expiredOrFailedSessionRestoreRoutesToLoginAndBlocksSplashBypass() {
        val verifiedUid = "22222222-2222-2222-2222-222222222222"

        // Pending restore never routes to Home even if caller tries to advance from Splash
        assertNull(
            resolvePostSplashRoute(
                isSessionRestorePending = true,
                isLoggedIn = true,
                currentUserId = verifiedUid
            )
        )
        assertNull(
            resolvePostSplashRoute(
                isSessionRestorePending = true,
                isLoggedIn = false,
                currentUserId = null
            )
        )

        // Fresh install with no prior session goes to Onboarding
        val freshDecision = resolveSessionRestoreDecision(
            result = SessionVerificationResult.NoSession,
            hadPriorPersistedState = false
        )
        assertFalse(freshDecision.isAuthenticated)
        assertNull(freshDecision.userId)
        assertTrue(freshDecision.shouldClearCache)
        assertEquals(AppRoute.Onboarding, freshDecision.destinationRoute)
        assertFalse(freshDecision.showExpiredNotice)
        assertEquals(
            AppRoute.Onboarding,
            resolvePostSplashRoute(
                isSessionRestorePending = false,
                isLoggedIn = freshDecision.isAuthenticated,
                currentUserId = freshDecision.userId,
                unauthenticatedRoute = freshDecision.destinationRoute
            )
        )

        // Expired/revoked session clears cache and returns to Login
        val expiredDecision = resolveSessionRestoreDecision(
            result = SessionVerificationResult.ExpiredOrRevoked,
            hadPriorPersistedState = true
        )
        assertFalse(expiredDecision.isAuthenticated)
        assertNull(expiredDecision.userId)
        assertTrue(expiredDecision.shouldClearCache)
        assertEquals(AppRoute.Login, expiredDecision.destinationRoute)
        assertTrue(expiredDecision.showExpiredNotice)
        assertEquals(
            AppRoute.Login,
            resolvePostSplashRoute(
                isSessionRestorePending = false,
                isLoggedIn = expiredDecision.isAuthenticated,
                currentUserId = expiredDecision.userId,
                unauthenticatedRoute = expiredDecision.destinationRoute
            )
        )

        // Auth refresh failure clears cache and returns to Login
        val refreshFailedDecision = resolveSessionRestoreDecision(
            result = SessionVerificationResult.RefreshFailed,
            hadPriorPersistedState = true
        )
        assertFalse(refreshFailedDecision.isAuthenticated)
        assertNull(refreshFailedDecision.userId)
        assertTrue(refreshFailedDecision.shouldClearCache)
        assertEquals(AppRoute.Login, refreshFailedDecision.destinationRoute)
        assertTrue(refreshFailedDecision.showExpiredNotice)

        // Stale logged_in flag with NoSession clears cache and returns to Login
        val staleFlagDecision = resolveSessionRestoreDecision(
            result = SessionVerificationResult.NoSession,
            hadPriorPersistedState = true
        )
        assertFalse(staleFlagDecision.isAuthenticated)
        assertNull(staleFlagDecision.userId)
        assertTrue(staleFlagDecision.shouldClearCache)
        assertEquals(AppRoute.Login, staleFlagDecision.destinationRoute)
        assertTrue(staleFlagDecision.showExpiredNotice)

        // Verified active session with non-blank user ID enters Home
        val activeDecision = resolveSessionRestoreDecision(
            result = SessionVerificationResult.Active(verifiedUid),
            hadPriorPersistedState = true
        )
        assertTrue(activeDecision.isAuthenticated)
        assertEquals(verifiedUid, activeDecision.userId)
        assertFalse(activeDecision.shouldClearCache)
        assertEquals(AppRoute.Home, activeDecision.destinationRoute)
        assertFalse(activeDecision.showExpiredNotice)
        assertEquals(
            AppRoute.Home,
            resolvePostSplashRoute(
                isSessionRestorePending = false,
                isLoggedIn = activeDecision.isAuthenticated,
                currentUserId = activeDecision.userId,
                unauthenticatedRoute = activeDecision.destinationRoute
            )
        )

        // Active result with blank user ID fails closed
        val blankActiveDecision = resolveSessionRestoreDecision(
            result = SessionVerificationResult.Active("   "),
            hadPriorPersistedState = true
        )
        assertFalse(blankActiveDecision.isAuthenticated)
        assertNull(blankActiveDecision.userId)
        assertTrue(blankActiveDecision.shouldClearCache)
        assertEquals(AppRoute.Login, blankActiveDecision.destinationRoute)

        // Auth rejection helpers identify 401 and expired/revoked JWT messages without flagging unrelated errors
        assertTrue(isAuthRejectionStatusCode(401))
        assertFalse(isAuthRejectionStatusCode(403))
        assertFalse(isAuthRejectionStatusCode(500))
        assertTrue(isAuthRejectionMessage("JWT expired"))
        assertTrue(isAuthRejectionMessage("Invalid Refresh Token: Refresh Token Not Found"))
        assertTrue(isAuthRejectionMessage("PGRST301"))
        assertFalse(isAuthRejectionMessage("Network timeout"))
        val backend = SupabaseBackend()
        assertTrue(backend.isAuthRejectionError(IllegalStateException("JWT expired")))
        assertFalse(backend.isAuthRejectionError(IllegalStateException("Temporary DNS failure")))
    }

    @Test
    fun selfDuplicateAcceptedAndZeroCreditSwapRequestsAreBlocked() {
        val alice = "11111111-1111-1111-1111-111111111111"
        val bob = "22222222-2222-2222-2222-222222222222"
        val charlie = "33333333-3333-3333-3333-333333333333"

        // Self-target detection handles direct mentorId, uppercase UUID, and recipientId
        assertTrue(isSelfSwapTarget(alice, alice))
        assertTrue(isSelfSwapTarget(alice, alice.uppercase()))
        assertTrue(isSelfSwapTarget(alice, "robbie_harrison", alice.uppercase()))
        assertFalse(isSelfSwapTarget(alice, bob, bob))
        assertFalse(isSelfSwapTarget(alice, "robbie_harrison", null))
        assertFalse(isSelfSwapTarget(null, alice))

        // Normal request with credits and no existing swap is allowed
        assertEquals(
            SwapRequestGuard.ALLOW,
            evaluateSwapRequestGuard(
                currentUserId = alice,
                targetMentorId = bob,
                targetRecipientId = bob,
                existingSwaps = emptyList(),
                availableCredits = 1
            )
        )
        assertNull(swapRequestGuardMessage(SwapRequestGuard.ALLOW))

        // Self request is blocked (even if credits are zero)
        assertEquals(
            SwapRequestGuard.SELF_REQUEST,
            evaluateSwapRequestGuard(
                currentUserId = alice,
                targetMentorId = alice.uppercase(),
                targetRecipientId = alice,
                existingSwaps = emptyList(),
                availableCredits = 0
            )
        )
        assertTrue(swapRequestGuardMessage(SwapRequestGuard.SELF_REQUEST).orEmpty().contains("yourself"))

        // Concurrent in-flight request to the same member is blocked
        assertEquals(
            SwapRequestGuard.IN_FLIGHT,
            evaluateSwapRequestGuard(
                currentUserId = alice,
                targetMentorId = bob.uppercase(),
                targetRecipientId = bob,
                existingSwaps = emptyList(),
                availableCredits = 5,
                inFlightTargetIds = setOf(bob)
            )
        )

        // Existing outgoing PENDING or SEEN request blocks duplicates
        val pendingOutgoing = SwapEntry(
            id = "s_pending",
            mentorId = bob,
            isSentByMe = true,
            status = SwapStatus.PENDING,
            senderId = alice,
            recipientId = bob
        )
        assertEquals(
            SwapRequestGuard.ALREADY_PENDING,
            evaluateSwapRequestGuard(alice, bob.uppercase(), bob, listOf(pendingOutgoing), availableCredits = 5)
        )
        assertEquals(
            SwapRequestGuard.ALREADY_PENDING,
            evaluateSwapRequestGuard(
                alice,
                bob,
                bob,
                listOf(pendingOutgoing.copy(status = SwapStatus.SEEN)),
                availableCredits = 0
            )
        )
        // Other mentors are unaffected by a pending request to Bob
        assertEquals(
            SwapRequestGuard.ALLOW,
            evaluateSwapRequestGuard(alice, charlie, charlie, listOf(pendingOutgoing), availableCredits = 5)
        )

        // Existing incoming PENDING/SEEN request blocks sending a reverse duplicate
        val pendingIncoming = SwapEntry(
            id = "s_incoming",
            mentorId = bob,
            isSentByMe = false,
            status = SwapStatus.PENDING,
            senderId = bob,
            recipientId = alice
        )
        assertEquals(
            SwapRequestGuard.INCOMING_PENDING,
            evaluateSwapRequestGuard(alice, bob, bob, listOf(pendingIncoming), availableCredits = 5)
        )

        // Existing ACCEPTED swap blocks duplicate requests to prevent inflated swaps count
        val acceptedSwap = pendingOutgoing.copy(id = "s_accepted", status = SwapStatus.ACCEPTED)
        assertEquals(
            SwapRequestGuard.ALREADY_ACCEPTED,
            evaluateSwapRequestGuard(alice, bob, bob, listOf(acceptedSwap), availableCredits = 5)
        )
        assertTrue(swapRequestGuardMessage(SwapRequestGuard.ALREADY_ACCEPTED).orEmpty().contains("accepted"))

        // Legacy catalog mentor duplicate check works when recipientId is null
        val catalogPending = SwapEntry(
            id = "s_cat",
            mentorId = "robbie_harrison",
            isSentByMe = true,
            status = SwapStatus.PENDING,
            senderId = alice,
            recipientId = null
        )
        assertEquals(
            SwapRequestGuard.ALREADY_PENDING,
            evaluateSwapRequestGuard(alice, "robbie_harrison", null, listOf(catalogPending), availableCredits = 5)
        )

        // Declined request allows sending a fresh swap request
        val declinedSwap = pendingOutgoing.copy(id = "s_declined", status = SwapStatus.DECLINED)
        assertEquals(
            SwapRequestGuard.ALLOW,
            evaluateSwapRequestGuard(alice, bob, bob, listOf(declinedSwap), availableCredits = 2)
        )

        // Zero or negative credits block new requests with a clear product message
        assertEquals(
            SwapRequestGuard.INSUFFICIENT_CREDITS,
            evaluateSwapRequestGuard(alice, bob, bob, emptyList(), availableCredits = 0)
        )
        assertEquals(
            SwapRequestGuard.INSUFFICIENT_CREDITS,
            evaluateSwapRequestGuard(alice, bob, bob, emptyList(), availableCredits = -1)
        )
        val zeroCreditMsg = swapRequestGuardMessage(SwapRequestGuard.INSUFFICIENT_CREDITS, countdownLabel = "2 days 4h").orEmpty()
        assertTrue(zeroCreditMsg.contains("1 time credit"))
        assertTrue(zeroCreditMsg.contains("2 days 4h"))

        // Backend upsertSwap also rejects self-requests before hitting the network
        val backend = SupabaseBackend()
        runBlocking {
            val selfByMentor = backend.upsertSwap(
                SwapRequestRow(
                    id = "swap_self_1",
                    userId = alice,
                    senderId = alice,
                    recipientId = null,
                    mentorId = alice.uppercase(),
                    isSentByMe = true,
                    status = "PENDING",
                    note = "Self swap"
                )
            )
            assertTrue(selfByMentor.isFailure, "Self swap via mentorId must fail")
            assertTrue(selfByMentor.exceptionOrNull() is IllegalArgumentException)

            val selfByRecipient = backend.upsertSwap(
                SwapRequestRow(
                    id = "swap_self_2",
                    userId = alice,
                    senderId = alice,
                    recipientId = alice.uppercase(),
                    mentorId = "robbie_harrison",
                    isSentByMe = true,
                    status = "PENDING",
                    note = "Self swap"
                )
            )
            assertTrue(selfByRecipient.isFailure, "Self swap via recipientId must fail")
            assertTrue(selfByRecipient.exceptionOrNull() is IllegalArgumentException)
        }
    }

    @Test
    fun scheduleInviteAcceptanceGuardsAndSharedRowSerialization() {
        val alice = "11111111-1111-4111-8111-111111111111"
        val bob = "22222222-2222-4222-8222-222222222222"
        val charlie = "33333333-3333-4333-8333-333333333333"

        val pendingInvite = ChatMessage(
            id = "invite_alice_1",
            senderIsMe = true,
            text = "Let's schedule our guitar class",
            timestamp = "12:05",
            scheduleInviteState = ScheduleInviteState.PENDING_TAP,
            scheduleProposal = ScheduleProposal(
                monthName = "July",
                dayOfMonth = 31,
                year = 2026,
                timingLabel = "4:00 - 6:00 pm",
                totalDays = 10,
                gapDays = 2,
                note = "Bring acoustic guitar",
                topic = "Guitar basics"
            ),
            senderId = alice,
            recipientId = bob,
            senderName = "Alice"
        )

        // Sender cannot accept own invite
        assertTrue(isScheduleInviteSender(alice, pendingInvite))
        assertFalse(isScheduleInviteSender(bob, pendingInvite))
        assertEquals(
            ScheduleInviteAcceptGuard.SELF_ACCEPT,
            evaluateScheduleInviteAcceptGuard(alice, pendingInvite, alice, bob)
        )
        assertFalse(canAcceptScheduleInvite(alice, pendingInvite, alice, bob))
        assertTrue(
            scheduleInviteAcceptGuardMessage(ScheduleInviteAcceptGuard.SELF_ACCEPT)
                .orEmpty()
                .contains("cannot accept your own")
        )

        // Legacy senderIsMe = true without senderId still blocks self-accept
        val legacyOwnInvite = pendingInvite.copy(senderId = null, recipientId = null, senderIsMe = true)
        assertEquals(
            ScheduleInviteAcceptGuard.SELF_ACCEPT,
            evaluateScheduleInviteAcceptGuard(alice, legacyOwnInvite, alice, null)
        )

        // Non-participant and wrong recipient cannot accept
        assertEquals(
            ScheduleInviteAcceptGuard.NOT_RECIPIENT,
            evaluateScheduleInviteAcceptGuard(charlie, pendingInvite, alice, bob)
        )
        val noPeerInvite = pendingInvite.copy(recipientId = null)
        assertEquals(
            ScheduleInviteAcceptGuard.NOT_RECIPIENT,
            evaluateScheduleInviteAcceptGuard(bob, noPeerInvite, alice, null)
        )

        // Real recipient can accept when invite is pending and not in-flight
        val bobViewInvite = pendingInvite.copy(senderIsMe = false)
        assertEquals(
            ScheduleInviteAcceptGuard.ALLOW,
            evaluateScheduleInviteAcceptGuard(bob, bobViewInvite, alice, bob)
        )
        assertTrue(canAcceptScheduleInvite(bob, bobViewInvite, alice, bob))

        // In-flight guard blocks duplicate taps
        assertEquals(
            ScheduleInviteAcceptGuard.IN_FLIGHT,
            evaluateScheduleInviteAcceptGuard(bob, bobViewInvite, alice, bob, setOf(bobViewInvite.id))
        )

        // Non-invite message rejected
        val plainMsg = pendingInvite.copy(scheduleInviteState = null)
        assertEquals(
            ScheduleInviteAcceptGuard.NOT_AN_INVITE,
            evaluateScheduleInviteAcceptGuard(bob, plainMsg, alice, bob)
        )

        // Accepted invite (state, actor, or timestamp) cannot be re-accepted
        val acceptedInvite = bobViewInvite.copy(
            scheduleInviteState = ScheduleInviteState.ACCEPTED,
            scheduleInviteAcceptedBy = bob,
            scheduleInviteAcceptedAt = "2026-12-25T14:30:00Z",
            scheduledClassId = "sched_inv_invite_alice_1"
        )
        assertEquals(
            ScheduleInviteAcceptGuard.ALREADY_ACCEPTED,
            evaluateScheduleInviteAcceptGuard(bob, acceptedInvite, alice, bob)
        )
        assertEquals(
            ScheduleInviteAcceptGuard.ALREADY_ACCEPTED,
            evaluateScheduleInviteAcceptGuard(
                bob,
                bobViewInvite.copy(scheduleInviteAcceptedBy = bob),
                alice,
                bob
            )
        )
        assertEquals(
            ScheduleInviteAcceptGuard.ALREADY_ACCEPTED,
            evaluateScheduleInviteAcceptGuard(
                bob,
                bobViewInvite.copy(scheduleInviteAcceptedAt = "2026-12-25T14:30:00Z"),
                alice,
                bob
            )
        )

        // Acceptance label shows real actor and timestamp for each user
        assertEquals(
            "Accepted by you · 14:30",
            resolveScheduleInviteAcceptanceLabel(bob, acceptedInvite, "Alice")
        )
        assertEquals(
            "Accepted by Bob · 14:30",
            resolveScheduleInviteAcceptanceLabel(alice, acceptedInvite, "Bob")
        )
        assertEquals(
            "31 July 2026 · 4:00 - 6:00 pm",
            formatScheduleProposalSummary(pendingInvite.scheduleProposal)
        )

        // Shared scheduled class displays the other participant's name for both users
        assertEquals(
            "Bob",
            resolveScheduledClassPartnerName(
                currentUserId = alice,
                classUserId = alice,
                classPartnerId = bob,
                storedPartnerName = "Bob",
                fallbackThreadTitle = "Bob"
            )
        )
        assertEquals(
            "Alice",
            resolveScheduledClassPartnerName(
                currentUserId = bob,
                classUserId = alice,
                classPartnerId = bob,
                storedPartnerName = "Bob",
                fallbackThreadTitle = "Alice"
            )
        )

        // Serialization round-trip for updated ChatMessageRow and AcceptScheduleInviteRpcResult
        val inviteRow = ChatMessageRow(
            id = "invite_alice_1",
            threadId = "dm_test",
            userId = alice,
            senderId = alice,
            recipientId = bob,
            senderName = "Alice",
            senderIsMe = true,
            body = "Let's schedule our guitar class",
            timestampLabel = "12:05",
            scheduleInviteState = "ACCEPTED",
            scheduleInviteAcceptedBy = bob,
            scheduleInviteAcceptedAt = "2026-12-25T14:30:00Z",
            scheduledClassId = "sched_inv_invite_alice_1",
            scheduleMonthName = "July",
            scheduleDayOfMonth = 31,
            scheduleYear = 2026,
            scheduleTimingLabel = "4:00 - 6:00 pm",
            scheduleTotalDays = 10,
            scheduleGapDays = 2,
            scheduleNote = "Bring acoustic guitar",
            scheduleTopic = "Guitar basics"
        )
        val encodedInvite = tolerantJson.encodeToString(ChatMessageRow.serializer(), inviteRow)
        val decodedInvite = tolerantJson.decodeFromString<ChatMessageRow>(encodedInvite)
        assertEquals(inviteRow, decodedInvite)

        val rpcJson = """
            {
              "accepted": true,
              "already_accepted": false,
              "message_id": "invite_alice_1",
              "thread_id": "dm_test",
              "schedule_invite_state": "ACCEPTED",
              "accepted_by": "$bob",
              "accepted_at": "2026-12-25T14:30:00Z",
              "scheduled_class_id": "sched_inv_invite_alice_1",
              "scheduled_class": {
                "id": "sched_inv_invite_alice_1",
                "user_id": "$alice",
                "partner_id": "$bob",
                "month_name": "July",
                "day_of_month": 31,
                "year": 2026,
                "timing_label": "4:00 - 6:00 pm",
                "total_days": 10,
                "gap_days": 2,
                "note": "Bring acoustic guitar",
                "partner_name": "Bob",
                "topic": "Guitar basics",
                "status": "scheduled",
                "source_invite_message_id": "invite_alice_1"
              }
            }
        """.trimIndent()
        val decodedRpc = tolerantJson.decodeFromString<AcceptScheduleInviteRpcResult>(rpcJson)
        assertTrue(decodedRpc.accepted)
        assertFalse(decodedRpc.alreadyAccepted)
        assertEquals(bob, decodedRpc.acceptedBy)
        assertEquals("2026-12-25T14:30:00Z", decodedRpc.acceptedAt)
        assertEquals("sched_inv_invite_alice_1", decodedRpc.scheduledClassId)
        assertEquals(alice, decodedRpc.scheduledClass?.userId)
        assertEquals(bob, decodedRpc.scheduledClass?.partnerId)
        assertEquals("invite_alice_1", decodedRpc.scheduledClass?.sourceInviteMessageId)
    }

    @Test
    fun publicMentorDataExcludesContactDetailsAndContactDtoRoundTrips() {
        // Public mentor query column list must never request private contact columns
        val lowerColumns = PUBLIC_MENTOR_COLUMNS.map { it.lowercase() }.toSet()
        PRIVATE_MENTOR_CONTACT_COLUMNS.forEach { contactCol ->
            assertFalse(
                contactCol.lowercase() in lowerColumns,
                "PUBLIC_MENTOR_COLUMNS must not include $contactCol"
            )
        }
        assertTrue("id" in lowerColumns)
        assertTrue("name" in lowerColumns)
        assertTrue("role" in lowerColumns)
        assertTrue("description" in lowerColumns)

        // MentorRow must ignore legacy phone/email fields on decode and never emit them on encode
        val legacyMentorJson = """
            {
              "id": "james_smith",
              "name": "James Smith",
              "role": "Musician",
              "rating": 4.6,
              "experience_years": 5,
              "likes_label": "5K+",
              "swaps_label": "60+",
              "reviews_count": 128,
              "avatar_key": "avatar_james",
              "phone": "030-29843-74598",
              "email": "james.smith@skillcircle.app",
              "linkedin_url": "https://www.linkedin.com/feed/",
              "description": "Musician bio",
              "achievements": ["Album 1"],
              "category_tags": ["Musician"]
            }
        """.trimIndent()
        val decodedMentor = tolerantJson.decodeFromString<MentorRow>(legacyMentorJson)
        assertEquals("james_smith", decodedMentor.id)
        assertEquals("James Smith", decodedMentor.name)

        val reencodedMentor = tolerantJson.encodeToString(MentorRow.serializer(), decodedMentor)
        assertFalse(reencodedMentor.contains("030-29843-74598"))
        assertFalse(reencodedMentor.contains("james.smith@skillcircle.app"))
        assertFalse(reencodedMentor.contains("\"phone\""))
        assertFalse(reencodedMentor.contains("\"email\""))

        // Seeded public mentor catalog must not contain phone numbers or emails
        SeedData.mentors.forEach { mentor ->
            assertTrue(mentor.phone.isEmpty(), "Seed mentor ${mentor.id} must not expose phone")
            assertTrue(mentor.email.isEmpty(), "Seed mentor ${mentor.id} must not expose email")
        }

        // Accepted-swap contact DTO serializes cleanly
        val contact = MentorContactRow(
            mentorId = "james_smith",
            phone = "030-29843-74598",
            email = "james.smith@skillcircle.app"
        )
        val encodedContact = tolerantJson.encodeToString(MentorContactRow.serializer(), contact)
        val decodedContact = tolerantJson.decodeFromString<MentorContactRow>(encodedContact)
        assertEquals(contact, decodedContact)

        // Blank mentorId must fail closed before network access
        val backend = SupabaseBackend()
        runBlocking {
            val blankResult = backend.fetchAcceptedMentorContact("   ")
            assertTrue(blankResult.isFailure)
            assertTrue(blankResult.exceptionOrNull() is IllegalArgumentException)
        }
    }

    @Test
    fun avatarImageValidationRejectsOversizedAndNonImageFiles() {
        val jpegHeader = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10)
        val pngHeader = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D
        )
        val webpHeader = "RIFF1234WEBP".encodeToByteArray()

        // Valid format detection & storage paths use matching extension
        assertEquals(AvatarImageFormat.JPEG, detectAvatarImageFormat(jpegHeader))
        assertEquals(AvatarImageFormat.PNG, detectAvatarImageFormat(pngHeader))
        assertEquals(AvatarImageFormat.WEBP, detectAvatarImageFormat(webpHeader))
        assertEquals("uid-1/avatar_1.jpg", avatarStoragePath("uid-1", 1, AvatarImageFormat.JPEG))
        assertEquals("uid-1/avatar_1.png", avatarStoragePath("uid-1", 1, AvatarImageFormat.PNG))
        assertEquals("uid-1/avatar_2.webp", avatarStoragePath("uid-1", 2, AvatarImageFormat.WEBP))

        // Allowed source MIME types exclude SVG, PDF, HTML, and non-images
        assertTrue(isAllowedAvatarSourceMimeType("image/jpeg"))
        assertTrue(isAllowedAvatarSourceMimeType("image/JPG"))
        assertTrue(isAllowedAvatarSourceMimeType("image/png; charset=binary"))
        assertTrue(isAllowedAvatarSourceMimeType("image/webp"))
        assertTrue(isAllowedAvatarSourceMimeType("image/heic"))
        assertFalse(isAllowedAvatarSourceMimeType("image/svg+xml"))
        assertFalse(isAllowedAvatarSourceMimeType("application/pdf"))
        assertFalse(isAllowedAvatarSourceMimeType("text/plain"))
        assertFalse(isAllowedAvatarSourceMimeType(null))

        // Valid upload bytes pass
        assertNull(validateAvatarUploadBytes(jpegHeader))
        assertNull(validateAvatarUploadBytes(pngHeader))
        assertNull(validateAvatarUploadBytes(webpHeader))
        assertEquals(AvatarImageFormat.PNG, requireValidAvatarUpload(pngHeader))

        // Non-image content (plain text, HTML, SVG, PDF, empty) rejected
        val nonImages = listOf(
            ByteArray(0),
            "not an image".encodeToByteArray(),
            "<svg xmlns='http://www.w3.org/2000/svg'></svg>".encodeToByteArray(),
            "<html><body>hi</body></html>".encodeToByteArray(),
            "%PDF-1.7 fake".encodeToByteArray(),
            "GIF89a".encodeToByteArray()
        )
        nonImages.forEach { payload ->
            assertNull(detectAvatarImageFormat(payload))
            assertTrue(validateAvatarUploadBytes(payload) != null)
        }

        // Source and upload size limits enforced
        assertTrue(validateAvatarSourceSize(0L) != null)
        assertNull(validateAvatarSourceSize(MAX_AVATAR_SOURCE_BYTES.toLong()))
        assertTrue(validateAvatarSourceSize(MAX_AVATAR_SOURCE_BYTES.toLong() + 1L) != null)

        val oversizedJpeg = ByteArray(MAX_AVATAR_UPLOAD_BYTES + 1).apply {
            this[0] = 0xFF.toByte()
            this[1] = 0xD8.toByte()
            this[2] = 0xFF.toByte()
        }
        assertTrue(validateAvatarUploadBytes(oversizedJpeg)?.contains("2 MB") == true)

        // Direct uploadAvatar calls fail closed before network access on invalid/oversized payloads
        val backend = SupabaseBackend()
        runBlocking {
            val emptyRes = backend.uploadAvatar("uid-1", 1, ByteArray(0))
            assertTrue(emptyRes.isFailure)
            assertTrue(emptyRes.exceptionOrNull() is IllegalArgumentException)

            val nonImgRes = backend.uploadAvatar("uid-1", 1, "%PDF-1.7 fake".encodeToByteArray())
            assertTrue(nonImgRes.isFailure)
            assertTrue(nonImgRes.exceptionOrNull() is IllegalArgumentException)

            val oversizedRes = backend.uploadAvatar("uid-1", 1, oversizedJpeg)
            assertTrue(oversizedRes.isFailure)
            assertTrue(oversizedRes.exceptionOrNull() is IllegalArgumentException)

            val badSlotRes = backend.uploadAvatar("uid-1", 3, jpegHeader)
            assertTrue(badSlotRes.isFailure)
            assertTrue(badSlotRes.exceptionOrNull() is IllegalArgumentException)

            val blankUidRes = backend.uploadAvatar("   ", 1, jpegHeader)
            assertTrue(blankUidRes.isFailure)
            assertTrue(blankUidRes.exceptionOrNull() is IllegalArgumentException)
        }
    }

    @Test
    fun avatarDownsamplingHandlesVeryLargeImagesWithoutCrash() {
        val veryLargeCases = listOf(
            12_000 to 12_000,
            20_000 to 15_000,
            65_536 to 65_536,
            10_000 to 500,
            500 to 10_000,
            4_000 to 3_000
        )
        veryLargeCases.forEach { (w, h) ->
            val sampleSize = calculateAvatarSampleSize(w, h, MAX_AVATAR_DIMENSION_PX)
            assertTrue(sampleSize >= 1 && (sampleSize and (sampleSize - 1)) == 0, "Expected power-of-2 sampleSize, got $sampleSize")
            assertTrue(
                maxOf(w / sampleSize, h / sampleSize) <= MAX_AVATAR_DIMENSION_PX * 2,
                "Decoded size for ${w}x${h} with sampleSize=$sampleSize should be bounded"
            )
            val (targetW, targetH) = calculateAvatarTargetDimensions(w, h, MAX_AVATAR_DIMENSION_PX)
            assertTrue(targetW in 1..MAX_AVATAR_DIMENSION_PX)
            assertTrue(targetH in 1..MAX_AVATAR_DIMENSION_PX)
            assertEquals(MAX_AVATAR_DIMENSION_PX, maxOf(targetW, targetH))
        }

        // Smaller images are never upscaled
        assertEquals(1, calculateAvatarSampleSize(512, 384, MAX_AVATAR_DIMENSION_PX))
        assertEquals(512 to 384, calculateAvatarTargetDimensions(512, 384, MAX_AVATAR_DIMENSION_PX))
        assertEquals(1024 to 1024, calculateAvatarTargetDimensions(1024, 1024, MAX_AVATAR_DIMENSION_PX))

        // Invalid dimensions handled safely without crash
        assertEquals(1, calculateAvatarSampleSize(0, -10))
        assertEquals(0 to 0, calculateAvatarTargetDimensions(0, -10))
    }

    @Test
    fun duplicateUsernameErrorsAreDetectedAndDistinguishedFromSwapDuplicates() {
        assertTrue(isDuplicateUsernameError("duplicate key value violates unique constraint \"idx_profiles_username_unique\""))
        assertTrue(isDuplicateUsernameError("SQLSTATE 23505 on column username"))
        assertTrue(isDuplicateUsernameError("unique constraint failed for username"))
        assertTrue(isDuplicateUsernameError("That username is already taken. Please choose another."))
        assertTrue(isDuplicateUsernameError("username already exists"))

        assertFalse(isDuplicateUsernameError(null))
        assertFalse(isDuplicateUsernameError(""))
        assertFalse(isDuplicateUsernameError("duplicate key value violates unique constraint \"idx_swap_requests_unique_pending\""))
        assertFalse(isDuplicateUsernameError("ERROR 23505: duplicate key value"))

        val backend = SupabaseBackend()
        runBlocking {
            val blankCheck = backend.checkUsernameAvailability("   ", "11111111-1111-4111-8111-111111111111")
            assertTrue(blankCheck.isFailure)
            assertTrue(blankCheck.exceptionOrNull() is IllegalArgumentException)
        }
    }

    @Test
    fun rollbackHelpersRestoreStateAcrossAllActionCategories() {
        // Bookmarks
        assertEquals(listOf("m1"), rollbackBookmarkIds(listOf("m1", "m2"), "m2", wasSaved = false))
        assertEquals(listOf("m1", "m2"), rollbackBookmarkIds(listOf("m1"), "m2", wasSaved = true))
        assertEquals(listOf("m1"), rollbackBookmarkIds(listOf("m1"), "m1", wasSaved = true))

        // Communities
        val baseGroup = SeedData.communities.first().copy(id = "c1", joined = false)
        val optimisticJoined = listOf(baseGroup.copy(joined = true))
        assertEquals(listOf(baseGroup), rollbackCommunityMembership(optimisticJoined, baseGroup))

        // Swaps: send insertion, withdraw removal at original index, status transition
        val swapA = SwapEntry(id = "s1", mentorId = "m1", isSentByMe = true, status = SwapStatus.PENDING)
        val swapB = SwapEntry(id = "s2", mentorId = "m2", isSentByMe = false, status = SwapStatus.PENDING)
        val swapNew = SwapEntry(id = "s_new", mentorId = "m3", isSentByMe = true, status = SwapStatus.PENDING)
        assertEquals(listOf(swapA, swapB), rollbackSwapInsertion(listOf(swapNew, swapA, swapB), swapNew.id))
        assertEquals(listOf(swapA, swapB), rollbackSwapRemoval(listOf(swapA), swapB, originalIndex = 1))
        assertEquals(listOf(swapA, swapB), rollbackSwapRemoval(listOf(swapA, swapB), swapB, originalIndex = 1))
        val acceptedOptimistic = listOf(swapA, swapB.copy(status = SwapStatus.ACCEPTED))
        assertEquals(listOf(swapA, swapB), rollbackSwapStatus(acceptedOptimistic, swapB))

        // Chat message rollback restores preview, timeLabel, and unread flag
        val welcome = ChatMessage(
            id = "w1",
            senderIsMe = false,
            text = "Welcome",
            timestamp = "09:00",
            isWelcomeBanner = true
        )
        val incoming = ChatMessage(
            id = "m1",
            senderIsMe = false,
            text = "Hey there!",
            timestamp = "10:00"
        )
        val failedOutgoing = ChatMessage(
            id = "m_fail",
            senderIsMe = true,
            text = "Unsent reply",
            timestamp = "10:05"
        )
        val threadWithFailure = ChatThread(
            id = "t1",
            mentorId = "m1",
            title = "Alex",
            subtitlePreview = "Unsent reply",
            timeLabel = "10:05",
            avatar = SeedData.mentors.first().avatar,
            isOnline = true,
            hasUnread = false,
            messages = listOf(welcome, incoming, failedOutgoing)
        )
        val rolledBackThread = rollbackChatMessage(
            thread = threadWithFailure,
            messageId = failedOutgoing.id,
            fallbackPreview = "Fallback",
            fallbackTimeLabel = "09:00",
            fallbackHasUnread = true
        )
        assertEquals(listOf(welcome, incoming), rolledBackThread.messages)
        assertEquals("Hey there!", rolledBackThread.subtitlePreview)
        assertEquals("10:00", rolledBackThread.timeLabel)
        assertTrue(rolledBackThread.hasUnread)

        // When only welcome banner remains, fallback preview/time are restored
        val welcomeOnlyFailure = threadWithFailure.copy(messages = listOf(welcome, failedOutgoing))
        val rolledBackWelcome = rollbackChatMessage(
            thread = welcomeOnlyFailure,
            messageId = failedOutgoing.id,
            fallbackPreview = "Start swapping skills...",
            fallbackTimeLabel = "09:00",
            fallbackHasUnread = false
        )
        assertEquals(listOf(welcome), rolledBackWelcome.messages)
        assertEquals("Start swapping skills...", rolledBackWelcome.subtitlePreview)
        assertEquals("09:00", rolledBackWelcome.timeLabel)
        assertFalse(rolledBackWelcome.hasUnread)

        // Scheduled classes
        val cls1 = ScheduledClass(
            id = "cls_1",
            monthName = "July",
            dayOfMonth = 10,
            year = 2026,
            timingLabel = "4:00 - 5:00 pm",
            totalDays = 1,
            gapDays = 0,
            note = "Guitar",
            partnerName = "Bob",
            topic = "Guitar"
        )
        val clsNew = cls1.copy(id = "cls_unsaved", topic = "Unsaved class")
        assertEquals(listOf(cls1), rollbackScheduledClass(listOf(clsNew, cls1), clsNew.id))
    }

    @Test
    fun offlineFailureRollbackMatchesServerStateAfterReconnect() {
        // Authoritative server state prior to going offline
        val serverProfile = UserProfile(
            firstName = "Alice",
            lastName = "Verma",
            username = "alice_v",
            workLink = "https://alice.dev",
            description = "Product designer"
        )
        val serverLanguage = "English"
        val serverBookmarks = listOf("mentor_1")
        val initialCommunity = SeedData.communities.first().copy(id = "comm_1", joined = false)
        val serverCommunities = listOf(initialCommunity)
        val existingSwap = SwapEntry(
            id = "swap_1",
            mentorId = "mentor_2",
            isSentByMe = true,
            status = SwapStatus.PENDING
        )
        val serverSwaps = listOf(existingSwap)
        val serverThread = ChatThread(
            id = "dm_1",
            mentorId = "mentor_2",
            title = "Bob",
            subtitlePreview = "Ready to swap?",
            timeLabel = "10:15",
            avatar = SeedData.mentors.first().avatar,
            isOnline = true,
            hasUnread = true,
            messages = listOf(
                ChatMessage(id = "msg_1", senderIsMe = false, text = "Ready to swap?", timestamp = "10:15")
            )
        )
        val serverClass = ScheduledClass(
            id = "cls_1",
            monthName = "August",
            dayOfMonth = 12,
            year = 2026,
            timingLabel = "5:00 - 6:00 pm",
            totalDays = 1,
            gapDays = 0,
            note = "Design critique",
            partnerName = "Bob",
            topic = "Design critique"
        )
        val serverClasses = listOf(serverClass)

        // Local client state starts in sync with server
        var localProfile = serverProfile
        var localLanguage = serverLanguage
        var localBookmarks = serverBookmarks
        var localCommunities = serverCommunities
        var localSwaps = serverSwaps
        var localThread = serverThread
        var localClasses = serverClasses
        val successToasts = mutableListOf<String>()

        // Simulate offline mode: every backend request fails
        val offlineError = Result.failure<Unit>(RuntimeException("Network offline"))

        // 1. Username save fails availability/upsert -> never mutates local username or shows saved
        val pendingUsername = "taken_handle"
        assertTrue(isValidUsername(pendingUsername))
        if (offlineError.isSuccess) {
            localProfile = localProfile.copy(username = pendingUsername)
            successToasts.add("Username @$pendingUsername saved!")
        }

        // 2. Profile & language update fail -> roll back to previous values
        val prevProfile = localProfile
        val prevLang = localLanguage
        localProfile = localProfile.copy(description = "Offline edit")
        localLanguage = "Spanish"
        if (offlineError.isFailure) {
            localProfile = prevProfile
            localLanguage = prevLang
        }

        // 3. Bookmark toggle fails -> roll back
        val wasBookmarked = "mentor_2" in localBookmarks
        localBookmarks = localBookmarks + "mentor_2"
        if (offlineError.isFailure) {
            localBookmarks = rollbackBookmarkIds(localBookmarks, "mentor_2", wasBookmarked)
        }

        // 4. Community join fails -> roll back
        val prevCommunity = localCommunities.first()
        localCommunities = localCommunities.map { it.copy(joined = true) }
        if (offlineError.isFailure) {
            localCommunities = rollbackCommunityMembership(localCommunities, prevCommunity)
        }

        // 5. Swap send fails -> roll back
        val offlineSwap = SwapEntry(id = "swap_offline", mentorId = "mentor_3", isSentByMe = true, status = SwapStatus.PENDING)
        localSwaps = listOf(offlineSwap) + localSwaps
        if (offlineError.isFailure) {
            localSwaps = rollbackSwapInsertion(localSwaps, offlineSwap.id)
        }

        // 6. Chat send fails -> roll back message, preview, timeLabel, unread flag
        val offlineMsg = ChatMessage(id = "msg_offline", senderIsMe = true, text = "Offline hello", timestamp = "10:20")
        localThread = localThread.copy(
            messages = localThread.messages + offlineMsg,
            subtitlePreview = offlineMsg.text,
            timeLabel = offlineMsg.timestamp,
            hasUnread = false
        )
        if (offlineError.isFailure) {
            localThread = rollbackChatMessage(
                thread = localThread,
                messageId = offlineMsg.id,
                fallbackPreview = serverThread.subtitlePreview,
                fallbackTimeLabel = serverThread.timeLabel,
                fallbackHasUnread = serverThread.hasUnread
            )
        }

        // 7. Schedule save fails -> roll back
        val offlineClass = serverClass.copy(id = "cls_offline", topic = "Offline meeting")
        localClasses = listOf(offlineClass) + localClasses
        if (offlineError.isFailure) {
            localClasses = rollbackScheduledClass(localClasses, offlineClass.id)
        }

        // Immediately after failures AND after simulated reconnect sync, local matches server with zero false success toasts
        assertTrue(successToasts.isEmpty())
        assertEquals(serverProfile, localProfile)
        assertEquals(serverLanguage, localLanguage)
        assertEquals(serverBookmarks, localBookmarks)
        assertEquals(serverCommunities, localCommunities)
        assertEquals(serverSwaps, localSwaps)
        assertEquals(serverThread, localThread)
        assertEquals(serverClasses, localClasses)
    }

    @Test
    fun offlineCatalogFallbackChoosesCachedThenSeedThenEmpty() {
        val cachedMentor = SeedData.mentors.first().copy(id = "cached_mentor_1", name = "Cached Mentor")
        val cachedCourse = SeedData.courses.first().copy(id = "cached_course_1", title = "Cached Course")
        val cachedGroup = SeedData.communities.first().copy(id = "cached_group_1", joined = false)

        val seedMentors = SeedData.mentors
        val seedCourses = SeedData.courses
        val seedGroups = SeedData.communities.map { it.copy(joined = false) }

        // Prefers last synced cached catalog without mixing in seed entries
        val fromCache = resolveOfflineCatalogFallback(
            cachedMentors = listOf(cachedMentor),
            cachedCourses = listOf(cachedCourse),
            cachedCommunities = listOf(cachedGroup),
            seedMentors = seedMentors,
            seedCourses = seedCourses,
            seedCommunities = seedGroups
        )
        assertEquals(CatalogSource.CACHED, fromCache.source)
        assertEquals(listOf("cached_mentor_1"), fromCache.mentors.map { it.id })
        assertEquals(listOf("cached_course_1"), fromCache.courses.map { it.id })
        assertEquals(listOf("cached_group_1"), fromCache.communities.map { it.id })
        assertTrue(isCatalogSourceReadOnly(fromCache.source))
        assertTrue(offlineCatalogBannerTitle(fromCache.source).contains("Offline"))
        assertTrue(offlineCatalogBannerMessage(fromCache.source).contains("read-only"))

        // Partial cached snapshot remains faithful instead of inventing mixed seed rows
        val partialCache = resolveOfflineCatalogFallback(
            cachedMentors = listOf(cachedMentor),
            cachedCourses = emptyList(),
            cachedCommunities = emptyList(),
            seedMentors = seedMentors,
            seedCourses = seedCourses,
            seedCommunities = seedGroups
        )
        assertEquals(CatalogSource.CACHED, partialCache.source)
        assertEquals(listOf("cached_mentor_1"), partialCache.mentors.map { it.id })
        assertTrue(partialCache.courses.isEmpty())
        assertTrue(partialCache.communities.isEmpty())

        // Fresh install offline (no cache) falls back to read-only seed catalog
        val fromSeed = resolveOfflineCatalogFallback(
            cachedMentors = emptyList(),
            cachedCourses = emptyList(),
            cachedCommunities = emptyList(),
            seedMentors = seedMentors,
            seedCourses = seedCourses,
            seedCommunities = seedGroups
        )
        assertEquals(CatalogSource.SEED_FALLBACK, fromSeed.source)
        assertEquals(seedMentors.size, fromSeed.mentors.size)
        assertEquals(seedCourses.size, fromSeed.courses.size)
        assertEquals(seedGroups.size, fromSeed.communities.size)
        assertTrue(fromSeed.communities.none { it.joined })
        assertTrue(isCatalogSourceReadOnly(fromSeed.source))
        assertTrue(offlineCatalogBannerMessage(fromSeed.source).contains("read-only"))

        // Both empty produces clear offline empty state
        val emptyState = resolveOfflineCatalogFallback(
            cachedMentors = emptyList<Mentor>(),
            cachedCourses = emptyList<Course>(),
            cachedCommunities = emptyList<CommunityGroup>(),
            seedMentors = emptyList<Mentor>(),
            seedCourses = emptyList<Course>(),
            seedCommunities = emptyList<CommunityGroup>()
        )
        assertEquals(CatalogSource.EMPTY, emptyState.source)
        assertTrue(isCatalogSourceReadOnly(emptyState.source))
        assertTrue(offlineCatalogBannerTitle(emptyState.source).contains("Offline"))

        // Remote catalog is writable and hides offline banners
        assertFalse(isCatalogSourceReadOnly(CatalogSource.REMOTE))
        assertEquals("", offlineCatalogBannerTitle(CatalogSource.REMOTE))
        assertEquals("", offlineCatalogBannerMessage(CatalogSource.REMOTE))
    }

    @Test
    fun publicCatalogCachePersistsAcrossAuthClearExcludesPrivateDataAndDeduplicates() {
        val backend = SupabaseBackend()
        backend.clearCachedPublicCatalog()
        AppStorageSessionManager.clearAllAuthCache()

        val mentorA = MentorRow(id = "m_1", name = "Mentor A", role = "Musician")
        val mentorADup = MentorRow(id = " m_1 ", name = "Mentor A Duplicate", role = "Musician")
        val mentorBlank = MentorRow(id = "   ", name = "Invalid", role = "Coder")
        val courseA = CourseRow(
            id = "c_1",
            title = "Guitar Basics",
            instructor = "Mentor A",
            studentsLabel = "100 students",
            durationLabel = "2 h",
            category = "Music",
            summary = "Learn guitar fundamentals"
        )
        val groupA = CommunityRow(
            id = "g_1",
            name = "Chord Circle",
            category = "MUSICIAN",
            description = "Acoustic sessions"
        )

        // Cache stores deduplicated public rows only
        backend.cachePublicCatalog(
            mentors = listOf(mentorA, mentorADup, mentorBlank),
            courses = listOf(courseA, courseA),
            communities = listOf(groupA, groupA),
            cachedAtEpochMs = 1_766_660_000_000L
        )

        // Serialized payload excludes private contact fields and membership flags
        val rawJson = AppStorage.getString("cached_public_catalog_v1", "")
        assertTrue(rawJson.isNotBlank())
        assertFalse(rawJson.contains("\"phone\""))
        assertFalse(rawJson.contains("\"email\""))
        assertFalse(rawJson.contains("\"joined\""))
        assertFalse(rawJson.contains("\"swaps\""))
        assertFalse(rawJson.contains("\"messages\""))

        // Verify DTO round-trip
        val decoded = tolerantJson.decodeFromString<CachedPublicCatalog>(rawJson)
        assertEquals(listOf("m_1"), decoded.mentors.map { it.id })
        assertEquals(listOf("c_1"), decoded.courses.map { it.id })
        assertEquals(listOf("g_1"), decoded.communities.map { it.id })

        // Clearing auth/private session cache preserves public catalog cache
        runBlocking {
            AppStorageSessionManager.saveSession(
                UserSession(
                    accessToken = "tok-offline",
                    refreshToken = "ref-offline",
                    expiresIn = 3600L,
                    tokenType = "bearer",
                    user = UserInfo(aud = "authenticated", id = "uid-offline")
                )
            )
        }
        AppStorageSessionManager.clearAllAuthCache()
        assertNull(AppStorageSessionManager.loadStoredSessionSync())

        val reloaded = backend.loadCachedPublicCatalog()
        assertEquals(listOf("m_1"), reloaded?.mentors?.map { it.id })
        assertEquals(listOf("c_1"), reloaded?.courses?.map { it.id })
        assertEquals(listOf("g_1"), reloaded?.communities?.map { it.id })
        assertEquals(1_766_660_000_000L, reloaded?.cachedAtEpochMs)

        // Empty writes never overwrite a valid existing cache
        backend.cachePublicCatalog(emptyList(), emptyList(), emptyList())
        assertEquals(listOf("m_1"), backend.loadCachedPublicCatalog()?.mentors?.map { it.id })

        // Corrupt JSON fails safely to null so caller falls back to SeedData
        AppStorage.putString("cached_public_catalog_v1", "{not valid json")
        assertNull(backend.loadCachedPublicCatalog())

        // Clean up test storage
        backend.clearCachedPublicCatalog()
    }

    @Test
    fun syncRecoveryDeduplicatesCatalogAndClearsStalePrivateFlags() {
        val dupMentors = deduplicateCatalogItems(
            listOf(
                SeedData.mentors[0],
                SeedData.mentors[0].copy(name = "Duplicate Entry"),
                SeedData.mentors[1],
                SeedData.mentors[1].copy(id = "  ")
            )
        ) { it.id }
        assertEquals(listOf(SeedData.mentors[0].id, SeedData.mentors[1].id), dupMentors.map { it.id })
        assertEquals(SeedData.mentors[0].name, dupMentors.first().name)

        // Offline seed fallback starts with joined = false and read-only source
        val fallback = resolveOfflineCatalogFallback(
            cachedMentors = emptyList(),
            cachedCourses = emptyList(),
            cachedCommunities = emptyList(),
            seedMentors = SeedData.mentors,
            seedCourses = SeedData.courses,
            seedCommunities = SeedData.communities.map { it.copy(joined = false) }
        )
        assertEquals(CatalogSource.SEED_FALLBACK, fallback.source)
        assertTrue(isCatalogSourceReadOnly(fallback.source))
        assertTrue(fallback.communities.none { it.joined })
    }

    @Test
    fun calendarDateGeneratesCurrentWeekAndHandlesBoundaries() {
        val today = currentLocalDate()
        assertTrue(today.isValid(), "Device local date must be valid: $today")

        // Known Friday: 25 Dec 2026
        val christmas2026 = CalendarDate(2026, 12, 25)
        assertTrue(christmas2026.isValid())
        assertEquals("2026-12-25", christmas2026.toIsoDateString())
        assertEquals(4, christmas2026.dayOfWeekMonday0()) // Friday
        assertEquals("Friday, 25 December", christmas2026.formatFullDayTitle(referenceYear = 2026))
        val decWeek = currentWeekDates(christmas2026)
        assertEquals(7, decWeek.size)
        assertEquals(CalendarDate(2026, 12, 21), decWeek.first())
        assertEquals(CalendarDate(2026, 12, 27), decWeek.last())
        assertEquals("December 2026", formatWeekHeader(decWeek))

        // Cross-month week (Nov -> Dec 2026)
        val crossMonthWeek = currentWeekDates(CalendarDate(2026, 12, 1))
        assertEquals(CalendarDate(2026, 11, 30), crossMonthWeek.first())
        assertEquals(CalendarDate(2026, 12, 6), crossMonthWeek.last())
        assertEquals("Nov – Dec 2026", formatWeekHeader(crossMonthWeek))

        // Cross-year week (Dec 2026 -> Jan 2027)
        val crossYearWeek = currentWeekDates(CalendarDate(2026, 12, 30))
        assertEquals(CalendarDate(2026, 12, 28), crossYearWeek.first())
        assertEquals(CalendarDate(2027, 1, 3), crossYearWeek.last())
        assertEquals("Dec 2026 – Jan 2027", formatWeekHeader(crossYearWeek))
        assertEquals(
            "Friday, 1 January 2027",
            CalendarDate(2027, 1, 1).formatFullDayTitle(referenceYear = 2026)
        )

        // Leap year & epoch day round-trip
        assertTrue(CalendarDate(2024, 2, 29).isValid())
        assertTrue(CalendarDate(2000, 2, 29).isValid())
        assertFalse(CalendarDate(1900, 2, 29).isValid())
        assertFalse(CalendarDate(2026, 2, 29).isValid())
        assertEquals(CalendarDate(2024, 2, 29), CalendarDate(2024, 2, 28).plusDays(1))
        assertEquals(CalendarDate(2024, 3, 1), CalendarDate(2024, 2, 29).plusDays(1))
        assertEquals(CalendarDate(2026, 12, 31), CalendarDate(2027, 1, 1).plusDays(-1))

        // ISO parsing accepts date and timestamp prefix, rejects invalid values
        assertEquals(CalendarDate(2026, 12, 25), parseIsoLocalDate("2026-12-25"))
        assertEquals(CalendarDate(2026, 12, 25), parseIsoLocalDate("2026-12-25T14:30:00Z"))
        assertNull(parseIsoLocalDate("2026-02-29"))
        assertNull(parseIsoLocalDate("2026-13-01"))
        assertNull(parseIsoLocalDate("not-a-date"))
        assertNull(parseIsoLocalDate(null))
    }

    @Test
    fun scheduledClassDateStoresIsoDateAndResolvesLegacyFields() {
        val withDate = ScheduledClassRow(
            id = "cls_iso",
            userId = "11111111-1111-1111-1111-111111111111",
            monthName = "December",
            dayOfMonth = 25,
            year = 2026,
            timingLabel = "4:00 - 6:00 pm",
            partnerName = "Bob",
            topic = "Guitar",
            classDate = "2026-12-25"
        )
        val encoded = Json.encodeToString(withDate)
        assertTrue(encoded.contains("\"class_date\":\"2026-12-25\""))
        assertEquals(withDate, tolerantJson.decodeFromString<ScheduledClassRow>(encoded))

        val legacyJson = """
            {"id":"cls_leg","user_id":"11111111-1111-1111-1111-111111111111","month_name":"December","day_of_month":26,"year":2026,"timing_label":"9:00 - 11:00 am","partner_name":"Bob","topic":"Piano"}
        """.trimIndent()
        val decodedLegacy = tolerantJson.decodeFromString<ScheduledClassRow>(legacyJson)
        assertNull(decodedLegacy.classDate)

        // classDate takes precedence over stale legacy columns
        val overridden = ScheduledClass(
            id = "cls_override",
            monthName = "July",
            dayOfMonth = 1,
            year = 2023,
            timingLabel = "9:00 - 11:00 am",
            totalDays = 1,
            gapDays = 0,
            note = "",
            partnerName = "Bob",
            topic = "Guitar",
            classDate = "2026-12-25"
        )
        assertEquals(CalendarDate(2026, 12, 25), resolveScheduledClassDate(overridden))

        // Legacy class without classDate resolves from monthName/day/year
        val legacy = overridden.copy(classDate = null, monthName = "December", dayOfMonth = 26, year = 2026)
        assertEquals(CalendarDate(2026, 12, 26), resolveScheduledClassDate(legacy))

        // Invalid date resolves to null safely
        val invalid = overridden.copy(classDate = null, monthName = "February", dayOfMonth = 30, year = 2026)
        assertNull(resolveScheduledClassDate(invalid))
    }

    @Test
    fun timetableFiltersByRealDateHandlesPastClassesAndReturnsEmptyState() {
        val today = CalendarDate(2026, 12, 25) // Friday
        val week = currentWeekDates(today)
        val mon = CalendarDate(2026, 12, 21)
        val tue = CalendarDate(2026, 12, 22)
        val sat = CalendarDate(2026, 12, 26)
        val sun = CalendarDate(2026, 12, 27)

        // New user with zero classes always sees empty state (no seed fallback)
        assertTrue(filterScheduledClassesForDate(emptyList(), today, today).isEmpty())
        assertTrue(datesWithScheduledClassesInWeek(emptyList(), week, today).isEmpty())
        assertNull(selectNextUpcomingClass(emptyList(), today))

        val pastOld = ScheduledClass(
            id = "old_2023",
            monthName = "July",
            dayOfMonth = 1,
            year = 2023,
            timingLabel = "4:00 - 6:00 pm",
            totalDays = 1,
            gapDays = 0,
            note = "",
            partnerName = "Robbie",
            topic = "Old Session",
            classDate = "2023-07-01"
        )
        val pastThisWeek = pastOld.copy(
            id = "mon_past",
            monthName = "December",
            dayOfMonth = 21,
            year = 2026,
            topic = "Monday Lesson",
            classDate = "2026-12-21"
        )
        val todayAfternoon = pastOld.copy(
            id = "fri_pm",
            monthName = "December",
            dayOfMonth = 25,
            year = 2026,
            timingLabel = "4:00 - 6:00 pm",
            topic = "Afternoon Swap",
            classDate = "2026-12-25"
        )
        val todayMorning = pastOld.copy(
            id = "fri_am",
            monthName = "December",
            dayOfMonth = 25,
            year = 2026,
            timingLabel = "9:00 - 11:00 am",
            topic = "Morning Practice",
            classDate = "2026-12-25"
        )
        val satFuture = pastOld.copy(
            id = "sat_future",
            monthName = "December",
            dayOfMonth = 26,
            year = 2026,
            timingLabel = "11:30 am - 1:30 pm",
            topic = "Weekend Jam",
            classDate = "2026-12-26"
        )
        val satCompleted = satFuture.copy(
            id = "sat_done",
            status = ScheduledClassStatus.COMPLETED,
            completedAt = "2026-12-25T10:00:00Z"
        )
        val invalidDateCls = pastOld.copy(
            id = "bad_date",
            monthName = "Nope",
            dayOfMonth = 99,
            year = 2026,
            classDate = null
        )

        val all = listOf(pastOld, pastThisWeek, todayAfternoon, todayMorning, satFuture, satCompleted, invalidDateCls)

        // Filtering by day returns only matching active classes, sorted chronologically
        assertEquals(listOf("fri_am", "fri_pm"), filterScheduledClassesForDate(all, today, today).map { it.id })
        assertEquals(listOf("sat_future"), filterScheduledClassesForDate(all, sat, today).map { it.id })
        assertTrue(filterScheduledClassesForDate(all, tue, today).isEmpty())
        assertTrue(filterScheduledClassesForDate(all, sun, today).isEmpty())

        // Past class rule: INCLUDE_ALL shows on its own past date; EXCLUDE_PAST hides it
        assertTrue(isPastScheduledClass(pastThisWeek, today))
        assertFalse(isPastScheduledClass(todayMorning, today))
        assertFalse(isPastScheduledClass(satFuture, today))
        assertEquals(
            listOf("mon_past"),
            filterScheduledClassesForDate(all, mon, today, PastClassPolicy.INCLUDE_ALL).map { it.id }
        )
        assertTrue(
            filterScheduledClassesForDate(all, mon, today, PastClassPolicy.EXCLUDE_PAST).isEmpty()
        )

        // Week dots match active class rules
        assertEquals(
            setOf(mon, today, sat),
            datesWithScheduledClassesInWeek(all, week, today, PastClassPolicy.INCLUDE_ALL)
        )
        assertEquals(
            setOf(today, sat),
            datesWithScheduledClassesInWeek(all, week, today, PastClassPolicy.EXCLUDE_PAST)
        )

        // Home "Next class" skips past/completed/invalid classes and selects earliest upcoming
        assertEquals("fri_am", selectNextUpcomingClass(all, today)?.id)
        assertEquals("sat_future", selectNextUpcomingClass(listOf(pastOld, pastThisWeek, satFuture, satCompleted), today)?.id)
        assertNull(selectNextUpcomingClass(listOf(pastOld, pastThisWeek, satCompleted, invalidDateCls), today))

        // Time formatting & sort order handle AM/PM ranges properly
        assertEquals("9:00 am", formatStartTimeDisplay("9:00 - 11:00 am"))
        assertEquals("4:00 pm", formatStartTimeDisplay("4:00 - 6:00 pm"))
        assertEquals("11:30 am", formatStartTimeDisplay("11:30 am - 1:30 pm"))
        assertEquals("14:30", formatStartTimeDisplay("14:30 - 15:30"))
        assertTrue(parseStartTimeMinutes("9:00 - 11:00 am") < parseStartTimeMinutes("11:30 am - 1:30 pm"))
        assertTrue(parseStartTimeMinutes("11:30 am - 1:30 pm") < parseStartTimeMinutes("4:00 - 6:00 pm"))
    }

    @Test
    fun missingOrInvalidMentorAndThreadIdsNeverFallBack() {
        val sampleMentor = SeedData.mentors.first()
        val blankIdMentor = sampleMentor.copy(id = "")
        val directoryMentor = sampleMentor.copy(id = "dir_user_2", name = "Directory User")
        val mentors = listOf(blankIdMentor, sampleMentor)
        val directory = listOf(directoryMentor)

        assertNull(resolveMentorById(mentors, directory, ""))
        assertNull(resolveMentorById(mentors, directory, "   "))
        assertNull(resolveMentorById(mentors, directory, "missing_mentor_id"))
        assertEquals(sampleMentor.id, resolveMentorById(mentors, directory, sampleMentor.id)?.id)
        assertEquals(directoryMentor.id, resolveMentorById(mentors, directory, " dir_user_2 ")?.id)

        val blankSwap = SwapEntry(id = "s0", mentorId = "", isSentByMe = false, status = SwapStatus.PENDING)
        val validSwap = SwapEntry(id = "s1", mentorId = "partner_1", isSentByMe = true, status = SwapStatus.PENDING)
        val swaps = listOf(blankSwap, validSwap)

        assertNull(findSwapEntryByPartnerId(swaps, ""))
        assertNull(findSwapEntryByPartnerId(swaps, "   "))
        assertNull(findSwapEntryByPartnerId(swaps, "unknown_partner"))
        assertEquals("s1", findSwapEntryByPartnerId(swaps, "partner_1")?.id)
        assertEquals("s1", findSwapEntryByPartnerId(swaps, " partner_1 ")?.id)

        val blankThread = ChatThread(
            id = "",
            mentorId = "m0",
            title = "Blank",
            subtitlePreview = "",
            timeLabel = "Now",
            avatar = sampleMentor.avatar,
            isOnline = false,
            hasUnread = false,
            messages = emptyList()
        )
        val validThread = blankThread.copy(id = "dm_a_b", mentorId = sampleMentor.id, title = sampleMentor.name)
        val threads = listOf(blankThread, validThread)

        assertNull(resolveThreadById(threads, ""))
        assertNull(resolveThreadById(threads, "   "))
        assertNull(resolveThreadById(threads, "thread_teams_sc"))
        assertNull(resolveThreadById(threads, "missing_thread_id"))
        assertEquals("dm_a_b", resolveThreadById(threads, "dm_a_b")?.id)
        assertEquals("dm_a_b", resolveThreadById(threads, " dm_a_b ")?.id)
    }
}
