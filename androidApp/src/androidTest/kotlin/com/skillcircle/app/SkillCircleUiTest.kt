package com.skillcircle.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.skillcircle.data.SeedData
import com.skillcircle.model.AppRoute
import com.skillcircle.model.ChatMessage
import com.skillcircle.model.ChatThread
import com.skillcircle.model.CreditEntryType
import com.skillcircle.model.CreditLedgerEntry
import com.skillcircle.model.ScheduledClass
import com.skillcircle.model.SwapEntry
import com.skillcircle.model.SwapStatus
import com.skillcircle.platform.AndroidContextHolder
import com.skillcircle.platform.AppStorage
import com.skillcircle.state.SkillCircleStore
import com.skillcircle.theme.SkillCircleTheme
import com.skillcircle.ui.screens.AccountScreen
import com.skillcircle.ui.screens.ChatThreadScreen
import com.skillcircle.ui.screens.CreateAccountScreen
import com.skillcircle.ui.screens.LoginScreen
import com.skillcircle.ui.screens.RequestSwapScreen
import com.skillcircle.ui.screens.ScheduleClassScreen
import com.skillcircle.ui.screens.SearchExploreScreen
import com.skillcircle.ui.screens.WalletScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Automated Android Compose UI tests covering the 8 core SkillCircle flows (#43):
 * login, registration, search, swap request, chat send, schedule, wallet, and logout,
 * plus invalid-route safety checks.
 *
 * Tests run deterministically without live backend credentials by seeding
 * [SkillCircleStore] state directly in memory.
 */
@RunWith(AndroidJUnit4::class)
class SkillCircleUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testUserId = "11111111-1111-1111-1111-111111111111"
    private val peerUserId = "22222222-2222-2222-2222-222222222222"

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        AndroidContextHolder.init(context)
        AppStorage.clearAll()
    }

    private fun newStore(block: SkillCircleStore.() -> Unit = {}): SkillCircleStore {
        lateinit var created: SkillCircleStore
        composeRule.runOnUiThread {
            created = SkillCircleStore().apply(block)
        }
        return created
    }

    private fun seedStarterCredits(store: SkillCircleStore) {
        store.creditLedger.clear()
        store.creditLedger.add(
            CreditLedgerEntry(
                id = "starter_$testUserId",
                entryType = CreditEntryType.STARTER,
                amount = 5,
                idempotencyKey = "starter:$testUserId",
                title = "Starter credits",
                subtitle = "Welcome bonus",
                dateLabel = "Today"
            )
        )
        store.hasSyncedCreditLedger = true
    }

    @Test
    fun loginFlow_validatesEmptyAndInvalidEmail() {
        val store = newStore()
        composeRule.setContent {
            SkillCircleTheme {
                LoginScreen(store)
            }
        }

        composeRule.onNodeWithText("Welcome back").assertIsDisplayed()
        composeRule.onNodeWithTag("login_submit_button").assertIsDisplayed().performClick()
        composeRule.runOnIdle {
            assertEquals("Please enter email and password", store.toastMessage)
        }

        composeRule.onNodeWithTag("login_email_input").performTextInput("not-an-email")
        composeRule.onNodeWithTag("login_password_input").performTextInput("SwapPass123")
        composeRule.onNodeWithTag("login_submit_button").performClick()
        composeRule.runOnIdle {
            assertEquals("Enter a valid email address (e.g. name@example.com).", store.toastMessage)
        }
    }

    @Test
    fun registrationFlow_enforcesReservedUsernameAndWeakPassword() {
        val store = newStore()
        composeRule.setContent {
            SkillCircleTheme {
                CreateAccountScreen(store)
            }
        }

        composeRule.onNodeWithText("Create account").assertIsDisplayed()
        composeRule.onNodeWithTag("register_first_name_input").performScrollTo().performTextInput("Aarav")
        composeRule.onNodeWithTag("register_last_name_input").performScrollTo().performTextInput("Shah")
        composeRule.onNodeWithTag("register_username_input").performScrollTo().performTextInput("admin")
        composeRule.onNodeWithTag("register_email_input").performScrollTo().performTextInput("aarav@college.edu")
        composeRule.onNodeWithTag("register_password_input").performScrollTo().performTextInput("short")

        composeRule.onNodeWithText("That username is reserved. Please choose another.")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Password must be at least 8 characters.")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithTag("register_continue_button").performScrollTo().performClick()
        composeRule.runOnIdle {
            assertEquals("That username is reserved. Please choose another.", store.toastMessage)
            assertFalse(store.isLoggedIn)
        }
    }

    @Test
    fun searchFlow_filtersMembersByQueryAndNeutralizesWildcards() {
        val store = newStore {
            currentUserId = testUserId
            isLoggedIn = true
            mentors.clear()
            mentors.addAll(SeedData.mentors)
        }
        composeRule.setContent {
            SkillCircleTheme {
                SearchExploreScreen(store)
            }
        }

        composeRule.onNodeWithText("Explore").assertIsDisplayed()
        composeRule.onNodeWithText("James Smith").assertIsDisplayed()
        composeRule.onNodeWithText("Robbie Harrison").assertIsDisplayed()

        composeRule.onNodeWithTag("search_query_input").performTextInput("Robbie")
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("James Smith").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText("Robbie Harrison").assertIsDisplayed()

        // Wildcard literal '%' must not match regular mentors.
        composeRule.onNodeWithTag("search_query_input").performTextClearance()
        composeRule.onNodeWithTag("search_query_input").performTextInput("%")
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Robbie Harrison").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText("No matching skill partners found").assertIsDisplayed()
    }

    @Test
    fun swapRequestFlow_blocksZeroCreditsAndShowsDetailsWithCredits() {
        val mentor = SeedData.mentors.first()
        val store = newStore {
            currentUserId = testUserId
            isLoggedIn = true
            mentors.clear()
            mentors.add(mentor)
            creditLedger.clear()
            hasSyncedCreditLedger = true
        }
        composeRule.setContent {
            SkillCircleTheme {
                RequestSwapScreen(store = store, mentorId = mentor.id)
            }
        }

        composeRule.onNodeWithText("Request a swap").assertIsDisplayed()
        composeRule.onNodeWithText(mentor.name).assertIsDisplayed()
        composeRule.onNodeWithText("Cost: 1 credit for 1 hour").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("swap_send_button")
            .assertIsNotEnabled()
            .assertTextEquals("No time credits left")

        composeRule.runOnUiThread {
            seedStarterCredits(store)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("swap_send_button")
            .assertIsEnabled()
            .assertTextEquals("Send request")
            .performClick()

        // Offline/un-synced catalog stays read-only and never corrupts swap state.
        composeRule.runOnIdle {
            assertEquals("Offline catalog is read-only. Reconnect to send swap requests.", store.toastMessage)
            assertTrue(store.swaps.isEmpty())
        }
    }

    @Test
    fun swapRequestFlow_invalidMentorShowsNotFound() {
        val store = newStore {
            currentUserId = testUserId
            isLoggedIn = true
            mentors.clear()
            mentors.addAll(SeedData.mentors)
        }
        composeRule.setContent {
            SkillCircleTheme {
                RequestSwapScreen(store = store, mentorId = "does_not_exist")
            }
        }

        composeRule.onNodeWithText("Member not found").assertIsDisplayed()
    }

    @Test
    fun chatSendFlow_updatesThreadOptimisticallyAndClearsComposer() {
        val threadId = "dm_${testUserId}_$peerUserId"
        val mentor = SeedData.mentors.first()
        val store = newStore {
            currentUserId = testUserId
            isLoggedIn = true
            userProfile = userProfile.copy(firstName = "Alice", lastName = "Tester")
            threads.clear()
            threads.add(
                ChatThread(
                    id = threadId,
                    mentorId = peerUserId,
                    title = mentor.name,
                    subtitlePreview = "Welcome",
                    timeLabel = "10:00",
                    avatar = mentor.avatar,
                    isOnline = true,
                    hasUnread = false,
                    messages = listOf(
                        ChatMessage(
                            id = "m_initial",
                            senderIsMe = false,
                            text = "Ready to swap guitar tips?",
                            timestamp = "10:00",
                            senderId = peerUserId,
                            recipientId = testUserId,
                            senderName = mentor.name
                        )
                    ),
                    creatorId = testUserId,
                    peerId = peerUserId,
                    creatorName = "Alice Tester",
                    peerName = mentor.name
                )
            )
        }
        composeRule.setContent {
            SkillCircleTheme {
                ChatThreadScreen(store = store, threadId = threadId)
            }
        }

        val outgoing = "Yes, let us meet tomorrow at 5 pm!"
        composeRule.onNodeWithText(mentor.name).assertIsDisplayed()
        composeRule.onNodeWithText("Ready to swap guitar tips?").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_message_input").performTextInput(outgoing)
        composeRule.onNodeWithTag("chat_send_button").performClick()

        composeRule.waitUntil(timeoutMillis = 2_000) {
            store.threads.firstOrNull()?.messages?.any { it.text == outgoing } == true
        }
        composeRule.onNodeWithText(outgoing).assertIsDisplayed()
    }

    @Test
    fun chatFlow_invalidThreadShowsNotFound() {
        val mentor = SeedData.mentors.first()
        val store = newStore {
            currentUserId = testUserId
            isLoggedIn = true
            threads.clear()
            threads.add(
                ChatThread(
                    id = "valid_thread",
                    mentorId = peerUserId,
                    title = mentor.name,
                    subtitlePreview = "Private",
                    timeLabel = "09:00",
                    avatar = mentor.avatar,
                    isOnline = true,
                    hasUnread = false,
                    messages = emptyList(),
                    creatorId = testUserId,
                    peerId = peerUserId
                )
            )
        }
        composeRule.setContent {
            SkillCircleTheme {
                ChatThreadScreen(store = store, threadId = "missing_thread")
            }
        }

        composeRule.onNodeWithText("Conversation not found").assertIsDisplayed()
        composeRule.onAllNodesWithText(mentor.name).fetchSemanticsNodes().let {
            assertTrue("Missing thread must not fall back to another conversation", it.isEmpty())
        }
    }

    @Test
    fun scheduleFlow_quickAddQueuesFutureClass() {
        val store = newStore {
            currentUserId = testUserId
            isLoggedIn = true
            scheduledClasses.clear()
        }
        composeRule.setContent {
            SkillCircleTheme {
                ScheduleClassScreen(store = store)
            }
        }

        composeRule.onNodeWithText("Schedule class").assertIsDisplayed()
        composeRule.onNodeWithText("7 days").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("schedule_quick_add_button")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()

        composeRule.onNodeWithText("Quick class").assertIsDisplayed()
        composeRule.onNodeWithTag("schedule_quick_topic_input")
            .performTextInput("Acoustic Guitar Basics")
        composeRule.onNodeWithTag("schedule_quick_save_button").performClick()

        // Queued synchronously in local schedule state; backend confirmation handles navigation.
        composeRule.waitUntil(timeoutMillis = 2_000) {
            store.scheduledClasses.any { it.topic == "Acoustic Guitar Basics" }
        }
        assertTrue(store.scheduledClasses.any { it.topic == "Acoustic Guitar Basics" })
    }

    @Test
    fun walletFlow_displaysTrustedLedgerTotalsAndFiltersEntries() {
        val store = newStore {
            currentUserId = testUserId
            isLoggedIn = true
            creditLedger.clear()
            creditLedger.addAll(
                listOf(
                    CreditLedgerEntry(
                        id = "starter_$testUserId",
                        entryType = CreditEntryType.STARTER,
                        amount = 5,
                        idempotencyKey = "starter:$testUserId",
                        title = "Starter credits",
                        subtitle = "Welcome bonus",
                        dateLabel = "Mon"
                    ),
                    CreditLedgerEntry(
                        id = "class_1",
                        entryType = CreditEntryType.CLASS_COMPLETED,
                        amount = 1,
                        idempotencyKey = "class_complete:c1:$testUserId",
                        referenceId = "c1",
                        title = "Taught Guitar Session",
                        subtitle = "Robbie Harrison",
                        dateLabel = "Tue"
                    ),
                    CreditLedgerEntry(
                        id = "ws_1",
                        entryType = CreditEntryType.WORKSHOP_JOINED,
                        amount = -1,
                        idempotencyKey = "workshop_join:ws1:$testUserId:1",
                        referenceId = "ws1",
                        title = "Joined Photography Workshop",
                        subtitle = "Karthik",
                        dateLabel = "Wed"
                    )
                )
            )
            hasSyncedCreditLedger = true
        }
        composeRule.setContent {
            SkillCircleTheme {
                WalletScreen(store = store)
            }
        }

        composeRule.onNodeWithText("Wallet").assertIsDisplayed()
        composeRule.onNodeWithTag("wallet_balance_value").assertTextEquals("5")
        composeRule.onNodeWithTag("wallet_earned_value").assertTextEquals("+6")
        composeRule.onNodeWithTag("wallet_spent_value").assertTextEquals("-1")

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Taught Guitar Session"))
        composeRule.onNodeWithText("Taught Guitar Session").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Joined Photography Workshop"))
        composeRule.onNodeWithText("Joined Photography Workshop").assertIsDisplayed()

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("wallet_filter_earned"))
        composeRule.onNodeWithTag("wallet_filter_earned").performClick()
        composeRule.waitUntil(timeoutMillis = 2_000) {
            composeRule.onAllNodesWithText("Joined Photography Workshop").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Taught Guitar Session"))
        composeRule.onNodeWithText("Taught Guitar Session").assertIsDisplayed()

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("wallet_filter_spent"))
        composeRule.onNodeWithTag("wallet_filter_spent").performClick()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Joined Photography Workshop"))
        composeRule.onNodeWithText("Joined Photography Workshop").assertIsDisplayed()
    }

    @Test
    fun logoutFlow_clearsUserSessionStateAndReturnsToOnboarding() {
        val mentor = SeedData.mentors.first()
        val store = newStore {
            currentUserId = testUserId
            isLoggedIn = true
            userProfile = userProfile.copy(firstName = "Alice", lastName = "Tester", username = "alice_t")
            swaps.add(
                SwapEntry(
                    id = "sw_1",
                    mentorId = peerUserId,
                    isSentByMe = true,
                    status = SwapStatus.PENDING
                )
            )
            threads.add(
                ChatThread(
                    id = "thr_1",
                    mentorId = peerUserId,
                    title = mentor.name,
                    subtitlePreview = "Hi",
                    timeLabel = "10:00",
                    avatar = mentor.avatar,
                    isOnline = true,
                    hasUnread = true,
                    messages = emptyList()
                )
            )
            scheduledClasses.add(
                ScheduledClass(
                    id = "cls_1",
                    monthName = "December",
                    dayOfMonth = 30,
                    year = 2026,
                    timingLabel = "5:00 - 6:00 pm",
                    totalDays = 1,
                    gapDays = 0,
                    note = "",
                    partnerName = mentor.name,
                    topic = "Guitar"
                )
            )
            seedStarterCredits(this)
        }
        composeRule.setContent {
            SkillCircleTheme {
                AccountScreen(store = store)
            }
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("account_logout_card"))
        composeRule.onNodeWithTag("account_logout_card").assertIsDisplayed().performClick()

        composeRule.runOnIdle {
            assertFalse(store.isLoggedIn)
            assertNull(store.currentUserId)
            assertTrue(store.swaps.isEmpty())
            assertTrue(store.threads.isEmpty())
            assertTrue(store.scheduledClasses.isEmpty())
            assertTrue(store.creditLedger.isEmpty())
            assertEquals(AppRoute.Onboarding, store.currentRoute)
            assertEquals("Logged out", store.toastMessage)
        }
    }
}
