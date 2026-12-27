package com.skillcircle.app

import android.content.Context
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.skillcircle.model.DEFAULT_NOTIFICATIONS_ENABLED
import com.skillcircle.model.PushNotificationTarget
import com.skillcircle.model.parsePushNotificationTarget
import com.skillcircle.platform.AndroidContextHolder
import com.skillcircle.platform.AndroidNotificationBridge
import com.skillcircle.platform.AndroidPushTokenBridge

/**
 * Receives Firebase Cloud Messaging tokens and background/data push alerts for
 * chat messages, swap updates, and class reminders (#71).
 */
class SkillCircleMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        AndroidContextHolder.init(applicationContext)
        AndroidPushTokenBridge.handleNewToken(token)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        AndroidContextHolder.init(applicationContext)
        if (!areInAppNotificationsEnabled(applicationContext)) return

        val data = remoteMessage.data
        val notification = remoteMessage.notification
        val title = notification?.title?.takeIf { it.isNotBlank() }
            ?: data["title"]?.takeIf { it.isNotBlank() }
            ?: "SkillCircle"
        val body = notification?.body?.takeIf { it.isNotBlank() }
            ?: data["body"]?.takeIf { it.isNotBlank() }
            ?: data["message"]?.takeIf { it.isNotBlank() }
            ?: return

        val target = parsePushNotificationTarget(data)
        val id = remoteMessage.messageId?.takeIf { it.isNotBlank() }
            ?: data["notification_id"]?.takeIf { it.isNotBlank() }
            ?: data["related_id"]?.takeIf { it.isNotBlank() }
            ?: data["reminder_id"]?.takeIf { it.isNotBlank() }
            ?: System.currentTimeMillis().toString()

        when (target) {
            is PushNotificationTarget.ChatThread -> AndroidNotificationBridge.showNotification(
                id = id,
                title = title,
                body = body,
                threadId = target.threadId,
                swapTab = null,
                openTimetable = false
            )
            is PushNotificationTarget.Swap -> AndroidNotificationBridge.showNotification(
                id = id,
                title = title,
                body = body,
                threadId = null,
                swapTab = target.swapTab,
                openTimetable = false
            )
            is PushNotificationTarget.Timetable -> AndroidNotificationBridge.showNotification(
                id = id,
                title = title,
                body = body,
                threadId = null,
                swapTab = null,
                openTimetable = true
            )
            null -> AndroidNotificationBridge.showNotification(
                id = id,
                title = title,
                body = body,
                threadId = null,
                swapTab = null,
                openTimetable = false
            )
        }
    }

    companion object {
        fun areInAppNotificationsEnabled(context: Context): Boolean =
            context.getSharedPreferences("skillcircle_prefs", Context.MODE_PRIVATE)
                .getBoolean("notifications_enabled", DEFAULT_NOTIFICATIONS_ENABLED)
    }
}
