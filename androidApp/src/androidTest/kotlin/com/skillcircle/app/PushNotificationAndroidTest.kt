package com.skillcircle.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.skillcircle.platform.AndroidNotificationBridge
import com.skillcircle.platform.AndroidPushTokenBridge
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Verifies Android manifest FCM / reminder registrations and notification/token bridges (#71).
 */
@RunWith(AndroidJUnit4::class)
class PushNotificationAndroidTest {

    @Before
    fun setUp() {
        AndroidNotificationBridge.onOpenThreadCallback = null
        AndroidNotificationBridge.onOpenSwapCallback = null
        AndroidNotificationBridge.onOpenTimetableCallback = null
        AndroidNotificationBridge.consumePendingThreadId()
        AndroidNotificationBridge.consumePendingSwapTab()
        AndroidNotificationBridge.consumePendingTimetable()
        AndroidPushTokenBridge.onTokenReceived = null
    }

    @After
    fun tearDown() {
        AndroidNotificationBridge.onOpenThreadCallback = null
        AndroidNotificationBridge.onOpenSwapCallback = null
        AndroidNotificationBridge.onOpenTimetableCallback = null
        AndroidNotificationBridge.consumePendingThreadId()
        AndroidNotificationBridge.consumePendingSwapTab()
        AndroidNotificationBridge.consumePendingTimetable()
        AndroidPushTokenBridge.onTokenReceived = null
    }

    @Test
    fun manifestDeclaresPostNotificationsMessagingServiceAndClassReminderReceiver() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val pm = context.packageManager

        val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        }
        assertTrue(
            pkgInfo.requestedPermissions?.contains(Manifest.permission.POST_NOTIFICATIONS) == true
        )

        val fcmIntent = Intent("com.google.firebase.MESSAGING_EVENT").setPackage(context.packageName)
        val services = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentServices(fcmIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentServices(fcmIntent, 0)
        }
        assertTrue(services.any { it.serviceInfo.name == SkillCircleMessagingService::class.java.name })

        val reminderIntent = Intent("com.skillcircle.app.CLASS_REMINDER").setPackage(context.packageName)
        val receivers = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryBroadcastReceivers(reminderIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryBroadcastReceivers(reminderIntent, 0)
        }
        assertTrue(receivers.any { it.activityInfo.name == ClassReminderReceiver::class.java.name })
    }

    @Test
    fun notificationBridgeBuffersAndDispatchesThreadSwapAndTimetableTaps() {
        AndroidNotificationBridge.handleOpenThreadIntent("thr_1")
        AndroidNotificationBridge.handleOpenSwapIntent("SEND")
        AndroidNotificationBridge.handleOpenTimetableIntent()

        assertEquals("thr_1", AndroidNotificationBridge.consumePendingThreadId())
        assertEquals("SEND", AndroidNotificationBridge.consumePendingSwapTab())
        assertTrue(AndroidNotificationBridge.consumePendingTimetable())
        assertNull(AndroidNotificationBridge.consumePendingThreadId())
        assertNull(AndroidNotificationBridge.consumePendingSwapTab())
        assertFalse(AndroidNotificationBridge.consumePendingTimetable())

        val threads = mutableListOf<String>()
        val swaps = mutableListOf<String>()
        var timetableOpens = 0
        AndroidNotificationBridge.onOpenThreadCallback = { threads.add(it) }
        AndroidNotificationBridge.onOpenSwapCallback = { swaps.add(it) }
        AndroidNotificationBridge.onOpenTimetableCallback = { timetableOpens += 1 }

        AndroidNotificationBridge.handleOpenThreadIntent("thr_live")
        AndroidNotificationBridge.handleOpenSwapIntent("RECEIVED")
        AndroidNotificationBridge.handleOpenTimetableIntent()

        assertEquals(listOf("thr_live"), threads)
        assertEquals(listOf("RECEIVED"), swaps)
        assertEquals(1, timetableOpens)
    }

    @Test
    fun pushTokenBridgeForwardsNonBlankTokensAndRespectsNotificationPreference() {
        val tokens = mutableListOf<String>()
        AndroidPushTokenBridge.onTokenReceived = { tokens.add(it) }

        AndroidPushTokenBridge.handleNewToken("   ")
        assertTrue(tokens.isEmpty())

        AndroidPushTokenBridge.handleNewToken(" fcm_token_abc ")
        assertEquals(listOf("fcm_token_abc"), tokens)
        assertEquals("fcm_token_abc", AndroidPushTokenBridge.currentToken())

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("skillcircle_prefs", Context.MODE_PRIVATE)
        val hadPrev = prefs.contains("notifications_enabled")
        val prev = prefs.getBoolean("notifications_enabled", true)
        try {
            prefs.edit().putBoolean("notifications_enabled", false).commit()
            assertFalse(SkillCircleMessagingService.areInAppNotificationsEnabled(context))
            prefs.edit().putBoolean("notifications_enabled", true).commit()
            assertTrue(SkillCircleMessagingService.areInAppNotificationsEnabled(context))
        } finally {
            prefs.edit().apply {
                if (hadPrev) putBoolean("notifications_enabled", prev) else remove("notifications_enabled")
            }.commit()
        }
    }
}
