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
import com.skillcircle.model.isAuthCallbackDeepLink
import com.skillcircle.platform.AndroidAuthLinkBridge
import com.skillcircle.platform.AndroidNotificationBridge

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission result handled dynamically by NotificationManager checks */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AndroidNotificationBridge.ensureChannels(this)
        AndroidNotificationBridge.permissionRequester = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !AndroidNotificationBridge.hasNotificationPermission(this)
            ) {
                runCatching {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
        handleNotificationIntent(intent)
        handleAuthDeepLinkIntent(intent)
        setContent {
            SkillCircleApp()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
        handleAuthDeepLinkIntent(intent)
    }

    override fun onDestroy() {
        if (AndroidNotificationBridge.permissionRequester != null) {
            AndroidNotificationBridge.permissionRequester = null
        }
        super.onDestroy()
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val threadId = intent?.getStringExtra(AndroidNotificationBridge.EXTRA_THREAD_ID)
        if (!threadId.isNullOrBlank()) {
            AndroidNotificationBridge.handleOpenThreadIntent(threadId)
            intent.removeExtra(AndroidNotificationBridge.EXTRA_THREAD_ID)
        }
        val swapTab = intent?.getStringExtra(AndroidNotificationBridge.EXTRA_SWAP_TAB)
        if (!swapTab.isNullOrBlank()) {
            AndroidNotificationBridge.handleOpenSwapIntent(swapTab)
            intent.removeExtra(AndroidNotificationBridge.EXTRA_SWAP_TAB)
        }
    }

    private fun handleAuthDeepLinkIntent(intent: Intent?) {
        val deepLinkData = intent?.data?.toString()
        if (!deepLinkData.isNullOrBlank() && isAuthCallbackDeepLink(deepLinkData)) {
            AndroidAuthLinkBridge.handleIncomingUri(deepLinkData)
            intent.data = null
        }
    }
}
