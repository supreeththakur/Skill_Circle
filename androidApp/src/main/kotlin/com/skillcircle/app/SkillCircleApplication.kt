package com.skillcircle.app

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.skillcircle.platform.AndroidContextHolder
import com.skillcircle.platform.AndroidNotificationBridge

class SkillCircleApplication : Application(), Application.ActivityLifecycleCallbacks {
    private var startedActivities = 0

    override fun onCreate() {
        super.onCreate()
        AndroidContextHolder.init(this)
        AndroidNotificationBridge.ensureChannels(this)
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
}
