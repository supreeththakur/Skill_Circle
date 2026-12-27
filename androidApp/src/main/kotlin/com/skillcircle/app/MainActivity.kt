package com.skillcircle.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.skillcircle.SkillCircleApp
import com.skillcircle.model.PushNotificationTarget
import com.skillcircle.model.isAuthCallbackDeepLink
import com.skillcircle.model.parsePushNotificationTarget
import com.skillcircle.platform.AndroidAuthLinkBridge
import com.skillcircle.platform.AndroidNotificationBridge

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val effectiveGranted = granted && AndroidNotificationBridge.hasNotificationPermission(this)
        AndroidNotificationBridge.notifyPermissionChanged(effectiveGranted)
        if (effectiveGranted) {
            SkillCircleApplication.refreshFcmTokenIfConfigured(applicationContext)
        }
    }

    private val permissionRequester: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !AndroidNotificationBridge.hasNotificationPermission(this)
        ) {
            runCatching {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            AndroidNotificationBridge.refreshPermissionState(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AndroidNotificationBridge.ensureChannels(this)
        AndroidNotificationBridge.permissionRequester = permissionRequester
        handleNotificationIntent(intent)
        handleAuthDeepLinkIntent(intent)
        setContent {
            SkillCircleApp()
        }
    }

    override fun onResume() {
        super.onResume()
        AndroidNotificationBridge.refreshPermissionState(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
        handleAuthDeepLinkIntent(intent)
    }

    override fun onDestroy() {
        if (AndroidNotificationBridge.permissionRequester === permissionRequester) {
            AndroidNotificationBridge.permissionRequester = null
        }
        super.onDestroy()
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent == null) return
        val threadId = intent.getStringExtra(AndroidNotificationBridge.EXTRA_THREAD_ID)
        if (!threadId.isNullOrBlank()) {
            AndroidNotificationBridge.handleOpenThreadIntent(threadId)
            intent.removeExtra(AndroidNotificationBridge.EXTRA_THREAD_ID)
            return
        }
        val swapTab = intent.getStringExtra(AndroidNotificationBridge.EXTRA_SWAP_TAB)
        if (!swapTab.isNullOrBlank()) {
            AndroidNotificationBridge.handleOpenSwapIntent(swapTab)
            intent.removeExtra(AndroidNotificationBridge.EXTRA_SWAP_TAB)
            return
        }
        if (intent.getBooleanExtra(AndroidNotificationBridge.EXTRA_OPEN_TIMETABLE, false)) {
            AndroidNotificationBridge.handleOpenTimetableIntent()
            intent.removeExtra(AndroidNotificationBridge.EXTRA_OPEN_TIMETABLE)
            return
        }

        // Handle FCM system-tray notification taps whose data payload arrives as raw extras.
        val extras = intent.extras ?: return
        val dataMap = mutableMapOf<String, String?>()
        for (key in extras.keySet()) {
            val value = extras.getString(key)
            if (value != null) {
                dataMap[key] = value
            }
        }
        when (val target = parsePushNotificationTarget(dataMap)) {
            is PushNotificationTarget.ChatThread -> {
                AndroidNotificationBridge.handleOpenThreadIntent(target.threadId)
                clearPushRoutingExtras(intent)
            }
            is PushNotificationTarget.Swap -> {
                AndroidNotificationBridge.handleOpenSwapIntent(target.swapTab)
                clearPushRoutingExtras(intent)
            }
            is PushNotificationTarget.Timetable -> {
                AndroidNotificationBridge.handleOpenTimetableIntent()
                clearPushRoutingExtras(intent)
            }
            null -> Unit
        }
    }

    private fun clearPushRoutingExtras(intent: Intent) {
        listOf(
            "thread_id", "threadId",
            "swap_tab", "swapTab",
            "open_timetable", "openTimetable",
            "route", "screen",
            "type", "kind",
            "related_id", "relatedId",
            "reminder_id", "reminderId",
            "class_id", "classId"
        ).forEach { intent.removeExtra(it) }
    }

    private fun handleAuthDeepLinkIntent(intent: Intent?) {
        val deepLinkData = intent?.data?.toString()
        if (!deepLinkData.isNullOrBlank() && isAuthCallbackDeepLink(deepLinkData)) {
            AndroidAuthLinkBridge.handleIncomingUri(deepLinkData)
            intent.data = null
        }
    }
}
