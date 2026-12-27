package com.skillcircle.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.skillcircle.platform.AndroidContextHolder
import com.skillcircle.platform.AndroidNotificationBridge

/**
 * Displays a local notification before a scheduled SkillCircle class starts (#71).
 */
class ClassReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AndroidContextHolder.init(context)
        if (!SkillCircleMessagingService.areInAppNotificationsEnabled(context)) return
        if (!AndroidNotificationBridge.hasNotificationPermission(context)) return

        val id = intent.getStringExtra("reminder_id") ?: "class_reminder"
        val title = intent.getStringExtra("reminder_title") ?: "Upcoming SkillCircle class"
        val body = intent.getStringExtra("reminder_body") ?: "Your scheduled session is starting soon."
        AndroidNotificationBridge.showNotification(
            id = id,
            title = title,
            body = body,
            threadId = null,
            swapTab = null,
            openTimetable = true
        )
    }
}
