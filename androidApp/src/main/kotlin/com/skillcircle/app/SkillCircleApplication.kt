package com.skillcircle.app

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.skillcircle.platform.AndroidContextHolder
import com.skillcircle.platform.AndroidNotificationBridge
import com.skillcircle.platform.AndroidPushTokenBridge

class SkillCircleApplication : Application(), Application.ActivityLifecycleCallbacks {
    private var startedActivities = 0

    override fun onCreate() {
        super.onCreate()
        AndroidContextHolder.init(this)
        AndroidNotificationBridge.ensureChannels(this)
        AndroidPushTokenBridge.onRefreshTokenRequested = {
            refreshFcmTokenIfConfigured(applicationContext)
        }
        refreshFcmTokenIfConfigured(this)
        registerActivityLifecycleCallbacks(this)
    }

    override fun onActivityStarted(activity: Activity) {
        startedActivities += 1
        AndroidNotificationBridge.setAppForeground(true)
    }

    override fun onActivityStopped(activity: Activity) {
        startedActivities = (startedActivities - 1).coerceAtLeast(0)
        AndroidNotificationBridge.setAppForeground(startedActivities > 0)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit

    companion object {
        /**
         * Safely fetches the active FCM registration token when Firebase is configured
         * via androidApp/google-services.json; no-ops gracefully when unconfigured.
         */
        fun refreshFcmTokenIfConfigured(context: Context) {
            runCatching {
                if (FirebaseApp.getApps(context).isEmpty()) return
                FirebaseMessaging.getInstance().token
                    .addOnSuccessListener { token ->
                        AndroidPushTokenBridge.handleNewToken(token)
                    }
            }
        }
    }
}
